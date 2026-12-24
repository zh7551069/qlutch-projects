package main

import (
	"context"
	"errors"
	"log/slog"
	"net/http"
	"os"
	"os/signal"
	"syscall"
	"time"

	"github.com/jackc/pgx/v5/pgxpool"
	"github.com/redis/go-redis/v9"
	"github.com/zh7551069/qlutch-projects/services/airuntime"
	"github.com/zh7551069/qlutch-projects/services/api/internal/auth"
	"github.com/zh7551069/qlutch-projects/services/api/internal/config"
	"github.com/zh7551069/qlutch-projects/services/api/internal/engage"
	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
	"github.com/zh7551069/qlutch-projects/services/api/internal/knowledge"
	"github.com/zh7551069/qlutch-projects/services/api/internal/ready"
	"github.com/zh7551069/qlutch-projects/services/api/internal/server"
	"github.com/zh7551069/qlutch-projects/services/api/internal/telemetry"
)

func main() {
	log := slog.New(slog.NewTextHandler(os.Stdout, nil))
	if err := run(log); err != nil {
		log.Error("api stopped", "err", err.Error())
		os.Exit(1)
	}
}

func run(log *slog.Logger) error {
	cfg := config.Load()
	knowledge.LoadPracticeRewardConfigFromEnv()
	ctx, stop := signal.NotifyContext(context.Background(), os.Interrupt, syscall.SIGTERM)
	defer stop()

	shutdown, err := telemetry.Install(context.Background(), cfg.OTLPEndpoint, "qlutch-api")
	if err != nil {
		log.Warn("telemetry export disabled", "reason", "otlp exporter was not created")
		shutdown = func(context.Context) error { return nil }
	}
	defer func() {
		shutCtx, cancel := context.WithTimeout(context.Background(), 5*time.Second)
		defer cancel()
		_ = shutdown(shutCtx)
	}()

	pool, err := pgxpool.New(context.Background(), cfg.DatabaseURL)
	if err != nil {
		log.Error("database", "reason", "invalid database url")
		return errors.New("database url is invalid")
	}
	defer pool.Close()
	migCtx, migCancel := context.WithTimeout(context.Background(), 10*time.Second)
	store, err := identity.OpenPostgres(migCtx, pool, "")
	if err != nil {
		migCancel()
		log.Error("identity", "reason", "schema was not created")
		return errors.New("identity store unavailable")
	}
	knowledgeStore, err := knowledge.OpenPostgres(migCtx, pool, "")
	if err != nil {
		migCancel()
		log.Error("knowledge", "reason", "schema was not created")
		return errors.New("knowledge store unavailable")
	}
	knowledge.InstallPromptLookups(knowledgeStore)
	knowledge.LoadPracticeRewardConfigFromStore(context.Background(), knowledgeStore)
	engageStore, err := engage.OpenPostgres(migCtx, pool, "")
	migCancel()
	if err != nil {
		log.Error("engage", "reason", "schema was not created")
		return errors.New("engage store unavailable")
	}
	redis.SetLogger(quietRedisLog{})
	redisClient := redis.NewClient(&redis.Options{Addr: cfg.RedisAddr})
	defer func() { _ = redisClient.Close() }()
	checks := []ready.Pinger{
		ready.Postgres{Pool: pool},
		ready.Redis{Client: redisClient},
		ready.ObjectStore{
			Endpoint:  cfg.S3Endpoint,
			Region:    cfg.S3Region,
			Bucket:    cfg.S3Bucket,
			AccessKey: cfg.S3AccessKey,
			Secret:    cfg.S3SecretKey,
		},
	}

	rt := airuntime.New()
	airuntime.InstallFromEnv(rt)
	recorder, recErr := knowledge.NewUsageRecorder(pool, "")
	if recErr != nil {
		log.Error("ai runtime", "reason", "usage ledger unavailable")
		return errors.New("usage ledger unavailable")
	}
	rt.SetRecorder(recorder)
	log.Info("ai runtime", "status", rt.Status())
	staging := identity.StagingEnv(cfg.EnvName)
	reveal := identity.NewStagingReveal(cfg.EnvName, os.Getenv("QLUTCH_STAGING_OTP_TOKEN"))
	captchaTTL, err := identity.ParseCaptchaTTL(os.Getenv("QLUTCH_CAPTCHA_TTL"))
	if err != nil {
		return err
	}
	captchaAttempts, err := identity.ParseCaptchaAttempts(os.Getenv("QLUTCH_CAPTCHA_MAX_ATTEMPTS"))
	if err != nil {
		return err
	}
	learner, err := identity.New(identity.Options{
		Store:                store,
		RetainCode:           reveal != nil,
		AcceptStagingFixture: staging,
		CaptchaTTL:           captchaTTL,
		CaptchaMaxAttempts:   captchaAttempts,
	})
	if err != nil {
		return err
	}
	know, err := knowledge.New(knowledge.Options{
		Identity: learner,
		Store:    knowledgeStore,
		Blobs: knowledge.S3Store{
			Endpoint:  cfg.S3Endpoint,
			Region:    cfg.S3Region,
			Bucket:    cfg.S3Bucket,
			AccessKey: cfg.S3AccessKey,
			Secret:    cfg.S3SecretKey,
		},
		Queue:   knowledge.RedisQueue{Client: redisClient, Key: cfg.WorkerQueue},
		Runtime: rt,
	})
	if err != nil {
		return err
	}
	log.Info("identity", "learner", "otp-session", "sms", "mock", "store", "postgres", "internal", string(auth.DomainInternal))
	log.Info("staging otp reveal", "enabled", reveal != nil)
	log.Info("staging otp fixture", "enabled", staging)
	log.Info("knowledge", "store", "postgres", "blobs", "s3", "queue", cfg.WorkerQueue)

	public := server.NewWithKnowledge(checks, learner, know)
	public.Engage().UseStore(engageStore)
	public.SetStagingReveal(reveal)
	srv := &http.Server{
		Addr:              cfg.HTTPAddr,
		Handler:           public.Handler(cfg.CORSOrigins),
		ReadHeaderTimeout: 5 * time.Second,
	}
	errCh := make(chan error, 1)
	go func() {
		log.Info("api listening", "addr", cfg.HTTPAddr, "env", cfg.EnvName)
		if err := srv.ListenAndServe(); err != nil && !errors.Is(err, http.ErrServerClosed) {
			errCh <- err
			return
		}
		errCh <- nil
	}()

	select {
	case <-ctx.Done():
		shutCtx, cancel := context.WithTimeout(context.Background(), 5*time.Second)
		defer cancel()
		_ = srv.Shutdown(shutCtx)
		return <-errCh
	case err := <-errCh:
		return err
	}
}

type quietRedisLog struct{}

func (quietRedisLog) Printf(context.Context, string, ...interface{}) {}
