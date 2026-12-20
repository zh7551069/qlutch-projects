package knowledge

import (
	"context"
	"testing"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

type practiceFixtureProvider struct {
	last airuntime.ProviderRequest
}

func (p *practiceFixtureProvider) Complete(_ context.Context, req airuntime.ProviderRequest) (airuntime.ProviderResponse, error) {
	p.last = req
	if req.SceneCode != airuntime.SceneS02 {
		return airuntime.ProviderResponse{Map: airuntime.MapTree{Catalogs: []airuntime.Catalog{{
			Title: "目录", Chapters: []airuntime.Chapter{{Title: "章节", Points: []airuntime.Point{{Title: "考点"}}}},
		}}}}, nil
	}
	return airuntime.ProviderResponse{Tokens: 1, Questions: []airuntime.Question{{
		CardType: "single_choice", Stem: "光电效应说明光具有什么性质？",
		Options: []airuntime.QuestionOption{
			{ID: "a", Text: "粒子性"}, {ID: "b", Text: "只有波动性"}, {ID: "c", Text: "没有能量"}, {ID: "d", Text: "静止质量很大"},
		},
		CorrectIDs: []string{"a"}, Explanation: "材料写明光电效应体现粒子性。",
	}}}, nil
}

func TestPracticeGenerationUsesModelMaterialAndStoresExplanation(t *testing.T) {
	ctx := context.Background()
	ident, err := identity.New(identity.Options{})
	if err != nil {
		t.Fatal(err)
	}
	know, err := New(Options{Identity: ident})
	if err != nil {
		t.Fatal(err)
	}
	provider := &practiceFixtureProvider{}
	rt := airuntime.New()
	rt.SetRecorder(airuntime.NewMemoryRecorder())
	rt.SetProvider(provider)
	know.SetRuntime(rt)

	packID, err := know.CreateOwnedPack(ctx, "usr_practice_gen")
	if err != nil {
		t.Fatal(err)
	}
	if err := know.TestingSeedMap(ctx, packID, []SeedNode{
		{ID: "cat", Kind: "catalog", Title: "量子", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "光电", Position: 1},
		{ID: "pt", ParentID: "ch", Kind: "point", Title: "光电效应", Position: 2},
	}); err != nil {
		t.Fatal(err)
	}
	nodes := []mapNode{
		{ID: "cat", Kind: "catalog", Title: "量子", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "光电", Position: 1},
		{ID: "pt", ParentID: "ch", Kind: "point", Title: "光电效应", Position: 2},
	}
	batch, err := know.generatePracticeCards(ctx, packID, mapNode{ID: "pt", Title: "光电效应", ParentID: "ch", Kind: "point"}, "pgn_test", "", 0, nodes)
	cards, skipped := batch.Cards, batch.FailedBatches
	if skipped != 0 {
		t.Fatalf("skipped = %d", skipped)
	}
	if err != nil {
		t.Fatal(err)
	}
	if len(cards) != 1 || cards[0].Type != "single_choice" || cards[0].Explanation == "" || len(cards[0].Options) != 4 || cards[0].CorrectIDs[0] != "a" {
		t.Fatalf("cards = %+v", cards)
	}
	if provider.last.NodeTitle != "光电效应" {
		t.Fatalf("call = %+v", provider.last)
	}
	if provider.last.ParentTitle != "光电" {
		t.Fatalf("parent title missing: %+v", provider.last)
	}
	if len(provider.last.Materials) == 0 && len(provider.last.Fragment) == 0 {
		t.Fatalf("expected materials or fragment, call = %+v", provider.last)
	}
}

func TestPracticeCardRejectsTypeLabelInStem(t *testing.T) {
	_, ok := practiceCardFromQuestion("pack", "node", 0, airuntime.Question{
		CardType: "multiple_choice", Stem: "多选题：下列哪些说法正确？",
		Options: []airuntime.QuestionOption{
			{ID: "a", Text: "甲"}, {ID: "b", Text: "乙"}, {ID: "c", Text: "丙"}, {ID: "d", Text: "丁"},
		},
		CorrectIDs: []string{"a", "c"},
	})
	if ok {
		t.Fatal("stem with type label was kept")
	}
}

func TestSolutionPrefersStoredExplanation(t *testing.T) {
	got := practiceSolutionText(practiceCard{Explanation: "依据材料中的定义。", Options: []practiceOption{{ID: "a", Text: "定义"}}, CorrectIDs: []string{"a"}})
	if got != "依据材料中的定义。" {
		t.Fatalf("solution = %q", got)
	}
}

func TestPracticeGenerationHonorsPackRemainingFallback(t *testing.T) {
	ctx := context.Background()
	ident, err := identity.New(identity.Options{})
	if err != nil {
		t.Fatal(err)
	}
	know, err := New(Options{Identity: ident})
	if err != nil {
		t.Fatal(err)
	}
	provider := &practiceMultiCardProvider{}
	rt := airuntime.New()
	rt.SetRecorder(airuntime.NewMemoryRecorder())
	rt.SetProvider(provider)
	know.SetRuntime(rt)

	packID, err := know.CreateOwnedPack(ctx, "usr_practice_cap")
	if err != nil {
		t.Fatal(err)
	}
	if err := know.TestingSeedMap(ctx, packID, []SeedNode{
		{ID: "cat", Kind: "catalog", Title: "量子", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "光电", Position: 1},
		{ID: "pt", ParentID: "ch", Kind: "point", Title: "光电效应", Position: 2},
	}); err != nil {
		t.Fatal(err)
	}
	nodes := []mapNode{
		{ID: "cat", Kind: "catalog", Title: "量子", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "光电", Position: 1},
		{ID: "pt", ParentID: "ch", Kind: "point", Title: "光电效应", Position: 2},
	}
	batch, err := know.generatePracticeCards(ctx, packID, mapNode{ID: "pt", Title: "光电效应", ParentID: "ch", Kind: "point"}, "pgn_cap", "", 2, nodes)
	cards, skipped := batch.Cards, batch.FailedBatches
	if skipped != 0 {
		t.Fatalf("skipped = %d", skipped)
	}
	if err != nil {
		t.Fatal(err)
	}
	if len(cards) != 2 {
		t.Fatalf("expected fallback trim to pack remaining 2, got %d", len(cards))
	}
	if provider.last.QuestionLimit != 2 {
		t.Fatalf("model should receive remaining as 题量 hint, got %d", provider.last.QuestionLimit)
	}
}

type practiceMultiCardProvider struct {
	last airuntime.ProviderRequest
}

func (p *practiceMultiCardProvider) Complete(_ context.Context, req airuntime.ProviderRequest) (airuntime.ProviderResponse, error) {
	p.last = req
	mk := func(stem string) airuntime.Question {
		return airuntime.Question{
			CardType: "single_choice", Stem: stem,
			Options: []airuntime.QuestionOption{
				{ID: "a", Text: "粒子性"}, {ID: "b", Text: "只有波动性"}, {ID: "c", Text: "没有能量"}, {ID: "d", Text: "静止质量很大"},
			},
			CorrectIDs: []string{"a"}, Explanation: "材料写明光电效应体现粒子性。",
		}
	}
	return airuntime.ProviderResponse{Tokens: 1, Questions: []airuntime.Question{
		mk("光电效应说明光具有什么性质？"),
		mk("光电效应中电子逸出依赖什么？"),
		mk("哪一项描述了光电效应？"),
		mk("光电效应不能说明什么？"),
	}}, nil
}
