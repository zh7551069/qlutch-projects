package knowledge

import (
	"context"
	"testing"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

func TestPracticeStemLeaksAnswer(t *testing.T) {
	leak := practiceCard{
		Type: "single_choice",
		Stem: "与AI Agent沙箱相比，传统工作负载中哪项特征体现了‘应用代码相对稳定’？",
		Options: []practiceOption{
			{ID: "a", Text: "变更节奏按发布推进"},
			{ID: "b", Text: "访问目标可预期"},
			{ID: "c", Text: "服务间调用可建模"},
			{ID: "d", Text: "应用代码相对稳定"},
		},
		CorrectIDs: []string{"d"},
	}
	if !practiceStemLeaksAnswer(leak) {
		t.Fatal("answer-in-stem leak was not detected")
	}

	clean := practiceCard{
		Type: "single_choice",
		Stem: "传统工作负载中，以下哪项属于其特征？",
		Options: []practiceOption{
			{ID: "a", Text: "调用关系动态"},
			{ID: "b", Text: "访问目标未知"},
			{ID: "c", Text: "工具调用动态"},
			{ID: "d", Text: "应用代码相对稳定"},
		},
		CorrectIDs: []string{"d"},
	}
	if practiceStemLeaksAnswer(clean) {
		t.Fatal("clean card was flagged")
	}

	// 只有正确项泄漏才拦；干扰项文字出现在题干不算（如题干的普通用词）。
	distractorShared := practiceCard{
		Type: "single_choice",
		Stem: "关于网关，以下哪项说法正确？",
		Options: []practiceOption{
			{ID: "a", Text: "客户端自愿走网关"},
			{ID: "b", Text: "网关不做审计"},
			{ID: "c", Text: "网关不转发请求"},
			{ID: "d", Text: "无关选项"},
		},
		CorrectIDs: []string{"a"},
	}
	if practiceStemLeaksAnswer(distractorShared) {
		t.Fatal("shared phrasing with a distractor must not be flagged")
	}

	// 过短的正确项（<4 字）不拦，避免「网关」「对象」这类词造成误杀。
	shortAnswer := practiceCard{
		Type: "single_choice",
		Stem: "关于网关，以下哪项说法正确？",
		Options: []practiceOption{
			{ID: "a", Text: "网关"},
			{ID: "b", Text: "数据库"},
			{ID: "c", Text: "缓存"},
			{ID: "d", Text: "队列"},
		},
		CorrectIDs: []string{"a"},
	}
	if practiceStemLeaksAnswer(shortAnswer) {
		t.Fatal("short option must not be flagged")
	}

	// 判断题不检查（选项固定为 正确/错误）。
	tf := practiceCard{
		Type: "true_false",
		Stem: "正确的说法是：应用代码相对稳定。",
		Options: []practiceOption{
			{ID: "opt_right", Text: "正确"},
			{ID: "opt_wrong", Text: "错误"},
		},
		CorrectIDs: []string{"opt_right"},
	}
	if practiceStemLeaksAnswer(tf) {
		t.Fatal("true/false must not be checked")
	}
}

type answerLeakFixtureProvider struct{}

func (p *answerLeakFixtureProvider) Complete(_ context.Context, req airuntime.ProviderRequest) (airuntime.ProviderResponse, error) {
	if req.SceneCode != airuntime.SceneS02 {
		return airuntime.ProviderResponse{Map: airuntime.MapTree{Catalogs: []airuntime.Catalog{{
			Title: "目录", Chapters: []airuntime.Chapter{{Title: "章节", Points: []airuntime.Point{{Title: "考点"}}}},
		}}}}, nil
	}
	return airuntime.ProviderResponse{Tokens: 1, Questions: []airuntime.Question{{
		CardType: "single_choice",
		Stem:     "与AI Agent沙箱相比，传统工作负载中哪项特征体现了‘应用代码相对稳定’？",
		Options: []airuntime.QuestionOption{
			{ID: "a", Text: "变更节奏按发布推进"}, {ID: "b", Text: "访问目标可预期"},
			{ID: "c", Text: "服务间调用可建模"}, {ID: "d", Text: "应用代码相对稳定"},
		},
		CorrectIDs:  []string{"d"},
		Explanation: "材料写明应用代码相对稳定。",
	}}}, nil
}

func TestGeneratePracticeCardsDiscardsAnswerInStem(t *testing.T) {
	ctx := context.Background()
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
	rt.SetProvider(&answerLeakFixtureProvider{})
	know.SetRuntime(rt)

	packID, err := know.CreateOwnedPack(ctx, "usr_answer_leak")
	if err != nil {
		t.Fatal(err)
	}
	if err := know.TestingSeedMap(ctx, packID, []SeedNode{
		{ID: "cat", Kind: "catalog", Title: "传统工作负载", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "特点", Position: 1},
		{ID: "pt", ParentID: "ch", Kind: "point", Title: "应用代码相对稳定", Position: 2},
	}); err != nil {
		t.Fatal(err)
	}
	nodes := []mapNode{
		{ID: "cat", Kind: "catalog", Title: "传统工作负载", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "特点", Position: 1},
		{ID: "pt", ParentID: "ch", Kind: "point", Title: "应用代码相对稳定", Position: 2},
	}
	batch, err := know.generatePracticeCards(ctx, packID, mapNode{ID: "pt", Title: "应用代码相对稳定", ParentID: "ch", Kind: "point"}, "pgn_leak", "", 0, nodes)
	if err != nil {
		t.Fatal(err)
	}
	if len(batch.Cards) != 0 {
		t.Fatalf("answer-in-stem card was kept: %+v", batch.Cards)
	}
	if len(batch.Discards) != 1 || batch.Discards[0].Reason != "answer_in_stem" {
		t.Fatalf("discards = %+v", batch.Discards)
	}
}
