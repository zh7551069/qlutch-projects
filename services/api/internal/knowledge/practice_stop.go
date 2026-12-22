package knowledge

import (
	"context"
	"errors"
	"log/slog"
	"net/http"
	"time"
)

// practiceGenMaxRuntime: a generation job still running this long after it was
// created is stopped by the server. Cards already saved are kept.
const practiceGenMaxRuntime = 10 * time.Minute

const practiceGenWatchInterval = 15 * time.Second

// errPracticeGenClosed is returned by runner writes when the job is no longer
// accepted/running (stopped by the user or by the timeout).
var errPracticeGenClosed = errors.New("practice generation job is no longer running")

func practiceGenActive(status string) bool {
	return status == "accepted" || status == "running"
}

func (s *Service) practiceGenExpired(job practiceGenJob) bool {
	if job.Background {
		// Background batches are silent and have no 10-minute limit.
		return false
	}
	if job.CreatedAt.IsZero() {
		return false
	}
	return !s.now().Before(job.CreatedAt.Add(practiceGenMaxRuntime))
}

// stopPracticeGenJob ends an active job and keeps saved cards: succeeded when the
// pack has practice cards, failed_retryable otherwise, so clients land on the
// existing map or retry state. Returns the job as stored afterwards.
func (s *Service) stopPracticeGenJob(ctx context.Context, job practiceGenJob, reason string) (*practiceGenJob, error) {
	s.mu.Lock()
	current, err := s.store.FindPracticeGen(ctx, job.ID)
	if err != nil {
		s.mu.Unlock()
		return nil, err
	}
	if current == nil {
		s.mu.Unlock()
		return nil, nil
	}
	if practiceGenActive(current.Status) {
		cards, listErr := s.store.ListPracticeCards(ctx, current.PackID, "")
		if listErr != nil {
			s.mu.Unlock()
			return nil, listErr
		}
		next := *current
		if len(cards) > 0 {
			next.Status = "succeeded"
			next.FailureCode = ""
			next.FailureMessage = ""
		} else {
			next.Status = "failed_retryable"
			next.FailureCode = "INTERNAL"
			next.FailureMessage = "生成失败"
		}
		if _, finishErr := s.store.FinishPracticeGenIfActive(ctx, next); finishErr != nil {
			s.mu.Unlock()
			return nil, finishErr
		}
		slog.Info("practice card generation stopped", "job_id", job.ID, "pack_id", current.PackID, "reason", reason, "status", next.Status, "cards", len(cards))
		current, err = s.store.FindPracticeGen(ctx, job.ID)
		if err != nil {
			s.mu.Unlock()
			return nil, err
		}
	}
	s.mu.Unlock()
	if cancel, ok := s.practiceCancels.Load(job.ID); ok {
		cancel.(context.CancelFunc)()
	}
	return current, nil
}

// CancelPracticeGeneration is the user stop. Idempotent: a finished job is returned as is.
func (s *Service) CancelPracticeGeneration(ctx context.Context, accessToken, jobID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	job, err := s.store.FindPracticeGen(ctx, jobID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if job == nil || job.UserID != account.UserID {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	stopped, err := s.stopPracticeGenJob(ctx, *job, "user")
	if err != nil || stopped == nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.marshal(http.StatusOK, s.practiceGenerationView(ctx, *stopped, account))
}

// expirePracticeGenerationIfNeeded stops an active job that passed the limit.
func (s *Service) expirePracticeGenerationIfNeeded(job *practiceGenJob) *practiceGenJob {
	if job == nil || !practiceGenActive(job.Status) || !s.practiceGenExpired(*job) {
		return job
	}
	stopped, err := s.stopPracticeGenJob(context.Background(), *job, "timeout")
	if err != nil || stopped == nil {
		return job
	}
	return stopped
}

func (s *Service) startPracticeGenerationWatchdog() {
	go func() {
		ticker := time.NewTicker(practiceGenWatchInterval)
		defer ticker.Stop()
		for range ticker.C {
			s.stopExpiredPracticeGenerations()
		}
	}()
}

// stopExpiredPracticeGenerations runs without any client polling, so a job whose
// page was left still stops after the limit. Background batches have no limit
// and are resumed here if the process restarted while they were running.
func (s *Service) stopExpiredPracticeGenerations() {
	jobs, err := s.store.ListActivePracticeGens(context.Background())
	if err != nil {
		return
	}
	for _, job := range jobs {
		if s.practiceGenExpired(job) {
			_, _ = s.stopPracticeGenJob(context.Background(), job, "timeout")
			continue
		}
		if job.Background {
			if _, running := s.practiceRuns.Load(job.ID); !running {
				copied := job
				go s.resumePracticeGeneration(copied)
			}
		}
	}
}

// practiceRunContext is cancelled by a stop and expires at the job deadline.
// Background jobs have no deadline and only end by cancellation.
func (s *Service) practiceRunContext(job practiceGenJob) (context.Context, context.CancelFunc) {
	// Use the remaining duration on the service clock, so a fixed test clock
	// does not make the wall-clock deadline look already passed.
	var ctx context.Context
	var cancel context.CancelFunc
	if job.Background || job.CreatedAt.IsZero() {
		ctx, cancel = context.WithCancel(context.Background())
	} else {
		remaining := job.CreatedAt.Add(practiceGenMaxRuntime).Sub(s.now())
		if remaining < 0 {
			remaining = 0
		}
		ctx, cancel = context.WithTimeout(context.Background(), remaining)
	}
	s.practiceCancels.Store(job.ID, cancel)
	return ctx, func() {
		s.practiceCancels.Delete(job.ID)
		cancel()
	}
}

// runnerStopped handles a runner exit caused by stop, timeout or a closed job.
func (s *Service) runnerStopped(ctx context.Context, job practiceGenJob) {
	current, err := s.store.FindPracticeGen(context.Background(), job.ID)
	if err != nil || current == nil || !practiceGenActive(current.Status) {
		return
	}
	if s.practiceGenExpired(*current) || errors.Is(ctx.Err(), context.DeadlineExceeded) {
		_, _ = s.stopPracticeGenJob(context.Background(), *current, "timeout")
	}
}
