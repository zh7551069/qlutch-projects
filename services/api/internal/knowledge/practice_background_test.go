package knowledge

import (
	"context"
	"testing"
	"time"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

func newPracticeGenTestService(t *testing.T) *Service {
	t.Helper()
	ident, err := identity.New(identity.Options{})
	if err != nil {
		t.Fatal(err)
	}
	know, err := New(Options{Identity: ident})
	if err != nil {
		t.Fatal(err)
	}
	rt := airuntime.New()
	rt.SetRecorder(airuntime.NewMemoryRecorder())
	rt.SetProvider(&fourCardsProvider{})
	know.SetRuntime(rt)
	return know
}

func TestForegroundBatchStopsAfterThreePointsAndBackgroundFinishesRest(t *testing.T) {
	ctx := context.Background()
	know := newPracticeGenTestService(t)
	packID, targets := seedPracticePack(t, know, "usr_bg_flow", 5)
	job := practiceGenJob{ID: "pgn_bg_fg", PackID: packID, UserID: "usr_bg_flow", Status: "running", Counts: []practiceNodeCount{}, CreatedAt: time.Now()}
	if err := know.store.SavePracticeGen(ctx, job, nil, nil); err != nil {
		t.Fatal(err)
	}
	know.runPracticeGeneration(job, targets, "")

	fg, err := know.store.FindPracticeGen(ctx, job.ID)
	if err != nil || fg == nil {
		t.Fatalf("fg job err=%v", err)
	}
	if fg.Status != "succeeded" {
		t.Fatalf("foreground status = %s", fg.Status)
	}
	if len(fg.Counts) != 3 {
		t.Fatalf("foreground counts = %d, want 3 (%+v)", len(fg.Counts), fg.Counts)
	}
	fgCards, _ := know.store.ListPracticeCards(ctx, packID, "")
	if len(fgCards) != 12 {
		t.Fatalf("foreground cards = %d, want 12", len(fgCards))
	}

	deadline := time.Now().Add(3 * time.Second)
	for {
		cards, _ := know.store.ListPracticeCards(ctx, packID, "")
		if len(cards) >= 20 {
			break
		}
		if time.Now().After(deadline) {
			t.Fatalf("background did not finish: cards=%d", len(cards))
		}
		time.Sleep(10 * time.Millisecond)
	}
	ms := know.store.(*memoryStore)
	ms.mu.Lock()
	var bg *practiceGenJob
	for _, j := range ms.pgens {
		if j != nil && j.Background {
			bg = clonePracticeGen(j)
		}
	}
	ms.mu.Unlock()
	if bg == nil {
		t.Fatal("no background job was created")
	}
	if bg.PackID != packID || bg.Status != "succeeded" {
		t.Fatalf("background job = %+v", bg)
	}
	for _, node := range targets {
		cards, _ := know.store.ListPracticeCards(ctx, packID, node.ID)
		if len(cards) != 4 {
			t.Fatalf("point %s cards = %d, want 4", node.ID, len(cards))
		}
	}
}

func TestBackgroundJobIgnoresTenMinuteLimit(t *testing.T) {
	ctx := context.Background()
	know := newPracticeGenTestService(t)
	packID, targets := seedPracticePack(t, know, "usr_bg_old", 2)
	job := practiceGenJob{
		ID: "pgn_bg_old", PackID: packID, UserID: "usr_bg_old", Status: "running",
		Background: true, Counts: []practiceNodeCount{}, CreatedAt: time.Now().Add(-11 * time.Minute),
	}
	if err := know.store.SavePracticeGen(ctx, job, nil, nil); err != nil {
		t.Fatal(err)
	}
	if know.practiceGenExpired(job) {
		t.Fatal("background job must not expire at the 10-minute limit")
	}
	know.runPracticeGeneration(job, targets, "")
	got := perPoint(t, know, packID, targets)
	if got[0] != 4 || got[1] != 4 {
		t.Fatalf("background cards = %v, want [4 4]", got)
	}
	stored, _ := know.store.FindPracticeGen(ctx, job.ID)
	if stored.Status != "succeeded" {
		t.Fatalf("background status = %s", stored.Status)
	}
}

func TestActivePracticeGenIgnoresBackgroundJobs(t *testing.T) {
	ms := newMemoryStore()
	ms.pgens["j-bg"] = &practiceGenJob{ID: "j-bg", PackID: "pack", Status: "running", Background: true}
	got, err := ms.ActivePracticeGen(context.Background(), "pack")
	if err != nil || got != nil {
		t.Fatalf("foreground active = %+v err=%v", got, err)
	}
	any, err := ms.ActivePracticeGenAny(context.Background(), "pack")
	if err != nil || any == nil || any.ID != "j-bg" {
		t.Fatalf("any active = %+v err=%v", any, err)
	}
	ms.pgens["j-fg"] = &practiceGenJob{ID: "j-fg", PackID: "pack2", Status: "running"}
	got, _ = ms.ActivePracticeGen(context.Background(), "pack2")
	if got == nil || got.ID != "j-fg" {
		t.Fatalf("foreground active for pack2 = %+v", got)
	}
}

func TestPracticeCardGenerationStatus(t *testing.T) {
	active := &practiceGenJob{ID: "j", Status: "running"}
	cases := []struct {
		name       string
		active     *practiceGenJob
		generating string
		nodeID     string
		count      int
		want       string
	}{
		{"no job", nil, "", "n1", 0, ""},
		{"has cards", active, "n1", "n1", 3, ""},
		{"generating", active, "n1", "n1", 0, "generating"},
		{"waiting", active, "n1", "n2", 0, "waiting"},
		{"other node filter", &practiceGenJob{NodeFilter: "n2"}, "", "n1", 0, ""},
		{"same node filter", &practiceGenJob{NodeFilter: "n1"}, "", "n1", 0, "waiting"},
	}
	for _, c := range cases {
		if got := practiceCardGenerationStatus(c.active, c.generating, c.nodeID, c.count); got != c.want {
			t.Fatalf("%s: got %q want %q", c.name, got, c.want)
		}
	}
}
