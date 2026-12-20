package knowledge

import (
	"context"
	"fmt"
	"testing"
	"time"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

func mkGroup(node string, n int, fresh map[string]bool) practiceTrimGroup {
	g := practiceTrimGroup{nodeID: node}
	for i := 0; i < n; i++ {
		id := fmt.Sprintf("%s-%d", node, i)
		g.cards = append(g.cards, practiceCard{ID: id, NodeID: node, Position: i})
		fresh[id] = true
	}
	return g
}

func keptPerGroup(groups []practiceTrimGroup, drop []string) []int {
	d := map[string]bool{}
	for _, id := range drop {
		d[id] = true
	}
	out := make([]int, len(groups))
	for i, g := range groups {
		for _, c := range g.cards {
			if !d[c.ID] {
				out[i]++
			}
		}
	}
	return out
}

func TestSelectPracticeCardsToDropKeepsCoverageAndTrimsLargest(t *testing.T) {
	fresh := map[string]bool{}
	groups := []practiceTrimGroup{mkGroup("a", 5, fresh), mkGroup("b", 1, fresh), mkGroup("c", 3, fresh), mkGroup("d", 0, fresh)}
	drop := selectPracticeCardsToDrop(groups, 5, fresh)
	kept := keptPerGroup(groups, drop)
	total := 0
	for i, k := range kept {
		total += k
		if len(groups[i].cards) > 0 && k == 0 {
			t.Fatalf("covered point lost its last card: %v", kept)
		}
	}
	if total != 5 {
		t.Fatalf("total kept = %d, want 5 (%v)", total, kept)
	}
	if kept[1] != 1 {
		t.Fatalf("single-card point trimmed: %v", kept)
	}
}

func TestSelectPracticeCardsToDropUnderPointCount(t *testing.T) {
	fresh := map[string]bool{}
	groups := []practiceTrimGroup{mkGroup("a", 3, fresh), mkGroup("b", 2, fresh), mkGroup("c", 1, fresh)}
	drop := selectPracticeCardsToDrop(groups, 2, fresh)
	kept := keptPerGroup(groups, drop)
	if kept[0] != 1 || kept[1] != 1 || kept[2] != 0 {
		t.Fatalf("kept = %v, want [1 1 0]", kept)
	}
}

func TestSelectPracticeCardsToDropNoTrimWhenUnderCap(t *testing.T) {
	fresh := map[string]bool{}
	groups := []practiceTrimGroup{mkGroup("a", 2, fresh), mkGroup("b", 1, fresh)}
	if drop := selectPracticeCardsToDrop(groups, 10, fresh); len(drop) != 0 {
		t.Fatalf("unexpected drop %v", drop)
	}
}

// fourCardsProvider returns 4 valid cards for every point and records the limits it saw.
type fourCardsProvider struct {
	limits []int
	calls  int
}

func (p *fourCardsProvider) Complete(_ context.Context, req airuntime.ProviderRequest) (airuntime.ProviderResponse, error) {
	if req.SceneCode != airuntime.SceneS02 {
		return airuntime.ProviderResponse{}, nil
	}
	p.calls++
	p.limits = append(p.limits, req.QuestionLimit)
	var qs []airuntime.Question
	for i := 0; i < 4; i++ {
		qs = append(qs, airuntime.Question{
			CardType: "single_choice", Stem: fmt.Sprintf("%s 第%d问考的是什么？", req.NodeTitle, i),
			Options: []airuntime.QuestionOption{
				{ID: "a", Text: "粒子性"}, {ID: "b", Text: "只有波动性"}, {ID: "c", Text: "没有能量"}, {ID: "d", Text: "静止质量很大"},
			},
			CorrectIDs: []string{"a"}, Explanation: "材料写明光电效应体现粒子性。",
		})
	}
	return airuntime.ProviderResponse{Tokens: 1, Questions: qs}, nil
}

func seedPracticePack(t *testing.T, know *Service, user string, points int) (string, []mapNode) {
	t.Helper()
	ctx := context.Background()
	packID, err := know.CreateOwnedPack(ctx, user)
	if err != nil {
		t.Fatal(err)
	}
	seeds := []SeedNode{
		{ID: "cat", Kind: "catalog", Title: "量子", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "光电", Position: 1},
	}
	for i := 0; i < points; i++ {
		seeds = append(seeds, SeedNode{ID: fmt.Sprintf("pt%d", i), ParentID: "ch", Kind: "point", Title: fmt.Sprintf("知识点%d", i), Position: 2 + i})
	}
	if err := know.TestingSeedMap(ctx, packID, seeds); err != nil {
		t.Fatal(err)
	}
	mem := know.store.(*memoryStore)
	if err := mem.InsertMaterial(ctx, material{ID: "mat_" + packID, PackID: packID, UserID: user, ContentType: "text/plain", ObjectKey: "k_" + packID, CreatedAt: time.Now()}); err != nil {
		t.Fatal(err)
	}
	know.blobs.(*MemoryBlobs).Put("k_"+packID, []byte("光电效应说明光具有粒子性。"))
	nodes, err := know.store.MapNodes(ctx, packID)
	if err != nil {
		t.Fatal(err)
	}
	targets, terr := practiceTargets(nodes, nil)
	if terr != nil {
		t.Fatal(terr)
	}
	return packID, targets
}

func runGen(t *testing.T, target, points int) (*Service, string, []mapNode, *fourCardsProvider, practiceGenJob) {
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
	provider := &fourCardsProvider{}
	rt := airuntime.New()
	rt.SetRecorder(airuntime.NewMemoryRecorder())
	rt.SetProvider(provider)
	know.SetRuntime(rt)
	packID, targets := seedPracticePack(t, know, "usr_trim", points)
	job := practiceGenJob{ID: "pgn_" + packID, PackID: packID, UserID: "usr_trim", Status: "running", Counts: []practiceNodeCount{}, TargetCards: target, CreatedAt: time.Now()}
	if err := know.store.SavePracticeGen(ctx, job, nil, nil); err != nil {
		t.Fatal(err)
	}
	know.runPracticeGeneration(job, targets, "")
	return know, packID, targets, provider, job
}

func perPoint(t *testing.T, know *Service, packID string, targets []mapNode) []int {
	t.Helper()
	out := make([]int, len(targets))
	for i, n := range targets {
		cards, err := know.store.ListPracticeCards(context.Background(), packID, n.ID)
		if err != nil {
			t.Fatal(err)
		}
		out[i] = len(cards)
	}
	return out
}

func TestPackGenerationNoCapKeepsEveryModelCard(t *testing.T) {
	know, packID, targets, provider, job := runGen(t, 0, 3)
	got := perPoint(t, know, packID, targets)
	for i, n := range got {
		if n != 4 {
			t.Fatalf("point %d has %d cards, want 4 (%v)", i, n, got)
		}
	}
	for _, l := range provider.limits {
		if l != 0 {
			t.Fatalf("no cap should pass limit 0, got %v", provider.limits)
		}
	}
	stored, _ := know.store.FindPracticeGen(context.Background(), job.ID)
	if stored.Status != "succeeded" {
		t.Fatalf("status = %s", stored.Status)
	}
}

func TestPackGenerationCapTrimsAtPackLevelAndKeepsCoverage(t *testing.T) {
	know, packID, targets, provider, _ := runGen(t, 6, 3)
	got := perPoint(t, know, packID, targets)
	total := 0
	for i, n := range got {
		total += n
		if n == 0 {
			t.Fatalf("point %d lost coverage: %v", i, got)
		}
	}
	if total != 6 {
		t.Fatalf("total = %d, want 6 (%v)", total, got)
	}
	if provider.calls != 3 {
		t.Fatalf("every point should be generated, calls = %d", provider.calls)
	}
	for _, l := range provider.limits {
		if l != 6 {
			t.Fatalf("model should see the pack-wide remaining cap 6, got %v", provider.limits)
		}
	}
}

func TestPackGenerationCapBelowPointCount(t *testing.T) {
	know, packID, targets, provider, _ := runGen(t, 2, 3)
	got := perPoint(t, know, packID, targets)
	total := 0
	for _, n := range got {
		total += n
	}
	if total != 2 {
		t.Fatalf("total = %d, want 2 (%v)", total, got)
	}
	if provider.calls != 3 {
		t.Fatalf("calls = %d, want 3", provider.calls)
	}
}
