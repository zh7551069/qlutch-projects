package knowledge

import (
	"context"
	"sync"
	"sync/atomic"
	"testing"
	"time"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

// blockingPracticeProvider answers the first call, then blocks later calls until
// the context ends or release is closed.
type blockingPracticeProvider struct {
	calls   atomic.Int32
	entered chan struct{}
	release chan struct{}
	once    sync.Once
}

func (p *blockingPracticeProvider) Complete(ctx context.Context, req airuntime.ProviderRequest) (airuntime.ProviderResponse, error) {
	if req.SceneCode != airuntime.SceneS02 {
		return airuntime.ProviderResponse{Map: airuntime.MapTree{Catalogs: []airuntime.Catalog{{
			Title: "目录", Chapters: []airuntime.Chapter{{Title: "章节", Points: []airuntime.Point{{Title: "考点"}}}},
		}}}}, nil
	}
	n := p.calls.Add(1)
	stem := "第" + string(rune('0'+n)) + "个知识点的题目是什么？"
	if n >= 2 {
		p.once.Do(func() { close(p.entered) })
		select {
		case <-ctx.Done():
			return airuntime.ProviderResponse{}, ctx.Err()
		case <-p.release:
		}
	}
	return airuntime.ProviderResponse{Tokens: 1, Questions: []airuntime.Question{{
		CardType: "single_choice", Stem: stem,
		Options: []airuntime.QuestionOption{
			{ID: "a", Text: "甲"}, {ID: "b", Text: "乙"}, {ID: "c", Text: "丙"}, {ID: "d", Text: "丁"},
		},
		CorrectIDs: []string{"a"}, Explanation: "解析。",
	}}}, nil
}

type stopFixture struct {
	svc    *Service
	packID string
	job    practiceGenJob
	prov   *blockingPracticeProvider
}

func newStopFixture(t *testing.T, points int, createdAt time.Time) *stopFixture {
	t.Helper()
	ctx := context.Background()
	ident, err := identity.New(identity.Options{})
	if err != nil {
		t.Fatal(err)
	}
	know, err := New(Options{Identity: ident})
	if err != nil {
		t.Fatal(err)
	}
	prov := &blockingPracticeProvider{entered: make(chan struct{}), release: make(chan struct{})}
	rt := airuntime.New()
	rt.SetRecorder(airuntime.NewMemoryRecorder())
	rt.SetProvider(prov)
	know.SetRuntime(rt)
	packID, err := know.CreateOwnedPack(ctx, "usr_stop")
	if err != nil {
		t.Fatal(err)
	}
	seeds := []SeedNode{{ID: "cat", Kind: "catalog", Title: "目录", Position: 0}, {ID: "ch", ParentID: "cat", Kind: "chapter", Title: "章", Position: 1}}
	for i := 0; i < points; i++ {
		seeds = append(seeds, SeedNode{ID: "pt" + string(rune('a'+i)), ParentID: "ch", Kind: "point", Title: "知识点" + string(rune('A'+i)), Position: 2 + i})
	}
	if err := know.TestingSeedMap(ctx, packID, seeds); err != nil {
		t.Fatal(err)
	}
	key := "materials/" + packID
	know.blobs.(interface{ Put(string, []byte) }).Put(key, []byte("材料正文：知识点内容。"))
	if err := know.store.InsertMaterial(ctx, material{ID: "mat_" + packID, PackID: packID, UserID: "usr_stop", Source: "camera", ContentType: "text/plain", ObjectKey: key}); err != nil {
		t.Fatal(err)
	}
	job := practiceGenJob{ID: "pgn_" + packID, PackID: packID, UserID: "usr_stop", Status: "running", Counts: []practiceNodeCount{}, CreatedAt: createdAt}
	if err := know.store.SavePracticeGen(ctx, job, nil, nil); err != nil {
		t.Fatal(err)
	}
	return &stopFixture{svc: know, packID: packID, job: job, prov: prov}
}

func (f *stopFixture) start(t *testing.T) {
	nodes, err := f.svc.store.MapNodes(context.Background(), f.packID)
	if err != nil {
		t.Fatal(err)
	}
	targets, terr := practiceTargets(nodes, nil)
	if terr != nil {
		t.Fatal(terr)
	}
	f.svc.startPracticeGeneration(f.job, targets, "")
}

func (f *stopFixture) waitStatus(t *testing.T, want string) *practiceGenJob {
	t.Helper()
	deadline := time.Now().Add(5 * time.Second)
	for time.Now().Before(deadline) {
		job, err := f.svc.store.FindPracticeGen(context.Background(), f.job.ID)
		if err != nil {
			t.Fatal(err)
		}
		if job != nil && job.Status == want {
			return job
		}
		time.Sleep(20 * time.Millisecond)
	}
	job, _ := f.svc.store.FindPracticeGen(context.Background(), f.job.ID)
	t.Fatalf("status did not become %s, job = %+v", want, job)
	return nil
}

func (f *stopFixture) cardCount(t *testing.T) int {
	cards, err := f.svc.store.ListPracticeCards(context.Background(), f.packID, "")
	if err != nil {
		t.Fatal(err)
	}
	return len(cards)
}

func TestPracticeGenerationStopKeepsSavedCards(t *testing.T) {
	f := newStopFixture(t, 3, time.Now())
	f.start(t)
	<-f.prov.entered
	if got := f.cardCount(t); got != 1 {
		t.Fatalf("cards before stop = %d", got)
	}
	stopped, err := f.svc.stopPracticeGenJob(context.Background(), f.job, "user")
	if err != nil || stopped == nil {
		t.Fatalf("stop err=%v job=%v", err, stopped)
	}
	if stopped.Status != "succeeded" {
		t.Fatalf("status after stop = %s", stopped.Status)
	}
	close(f.prov.release)
	time.Sleep(300 * time.Millisecond)
	job, _ := f.svc.store.FindPracticeGen(context.Background(), f.job.ID)
	if job.Status != "succeeded" {
		t.Fatalf("runner overwrote stopped job: %s", job.Status)
	}
	if got := f.cardCount(t); got != 1 {
		t.Fatalf("cards after stop = %d, want 1", got)
	}
	// Late runner writes are rejected.
	if err := f.svc.store.AppendPracticeCards(context.Background(), practiceGenJob{ID: f.job.ID, PackID: f.packID, Status: "running"}, nil); err != errPracticeGenClosed {
		t.Fatalf("append after stop err = %v", err)
	}
	if err := f.svc.store.UpdatePracticeGen(context.Background(), practiceGenJob{ID: f.job.ID, PackID: f.packID, Status: "running"}); err != errPracticeGenClosed {
		t.Fatalf("update after stop err = %v", err)
	}
}

func TestPracticeGenerationStopWithoutCardsIsRetryable(t *testing.T) {
	f := newStopFixture(t, 2, time.Now())
	stopped, err := f.svc.stopPracticeGenJob(context.Background(), f.job, "user")
	if err != nil || stopped == nil || stopped.Status != "failed_retryable" {
		t.Fatalf("stop = %+v err=%v", stopped, err)
	}
	again, err := f.svc.stopPracticeGenJob(context.Background(), f.job, "user")
	if err != nil || again.Status != "failed_retryable" {
		t.Fatalf("second stop = %+v err=%v", again, err)
	}
}

func TestPracticeGenerationTimeoutStopsWithoutPolling(t *testing.T) {
	f := newStopFixture(t, 3, time.Now().Add(-11*time.Minute))
	f.start(t)
	f.waitStatus(t, "failed_retryable")
	if got := f.prov.calls.Load(); got != 0 {
		t.Fatalf("model calls after timeout = %d, want 0", got)
	}
}

func TestPracticeGenerationWatchdogKeepsSavedCards(t *testing.T) {
	ctx := context.Background()
	f := newStopFixture(t, 3, time.Now())
	f.start(t)
	<-f.prov.entered
	if got := f.cardCount(t); got != 1 {
		t.Fatalf("cards = %d", got)
	}
	// Age the stored job past the limit; the watchdog runs without client polling.
	ms := f.svc.store.(*memoryStore)
	ms.mu.Lock()
	ms.pgens[f.job.ID].CreatedAt = time.Now().Add(-11 * time.Minute)
	ms.mu.Unlock()
	f.svc.stopExpiredPracticeGenerations()
	job, _ := f.svc.store.FindPracticeGen(ctx, f.job.ID)
	if job.Status != "succeeded" {
		t.Fatalf("status = %s", job.Status)
	}
	close(f.prov.release)
	time.Sleep(300 * time.Millisecond)
	job, _ = f.svc.store.FindPracticeGen(ctx, f.job.ID)
	if job.Status != "succeeded" {
		t.Fatalf("runner overwrote timed-out job: %s", job.Status)
	}
	if got := f.cardCount(t); got != 1 {
		t.Fatalf("cards after timeout = %d, want 1", got)
	}
}

func TestPracticeGenerationWatchdogStopsExpiredJob(t *testing.T) {
	f := newStopFixture(t, 2, time.Now().Add(-10*time.Minute-time.Second))
	f.svc.stopExpiredPracticeGenerations()
	job, _ := f.svc.store.FindPracticeGen(context.Background(), f.job.ID)
	if job.Status != "failed_retryable" {
		t.Fatalf("status = %s", job.Status)
	}
	fresh := newStopFixture(t, 2, time.Now())
	fresh.svc.stopExpiredPracticeGenerations()
	job, _ = fresh.svc.store.FindPracticeGen(context.Background(), fresh.job.ID)
	if job.Status != "running" {
		t.Fatalf("fresh job status = %s", job.Status)
	}
}
