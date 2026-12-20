package server

import (
	"context"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
	"github.com/zh7551069/qlutch-projects/services/api/internal/knowledge"
)

type practiceCardProvider struct{}

func (practiceCardProvider) Complete(_ context.Context, req airuntime.ProviderRequest) (airuntime.ProviderResponse, error) {
	if req.SceneCode == airuntime.SceneS02 {
		return airuntime.ProviderResponse{Tokens: 1, Questions: fixturePracticeQuestions()}, nil
	}
	return airuntime.ProviderResponse{Tokens: 2, Map: airuntime.MapTree{Catalogs: []airuntime.Catalog{{
		Title: "目录", Chapters: []airuntime.Chapter{{Title: "章节", Points: []airuntime.Point{{Title: "考点"}}}},
	}}}}, nil
}

func fixturePracticeQuestions() []airuntime.Question {
	return []airuntime.Question{
		{
			CardType: "single_choice", Stem: "波函数描述的是哪一类状态？",
			Options: []airuntime.QuestionOption{
				{ID: "a", Text: "微观粒子的概率幅"}, {ID: "b", Text: "宏观物体的轨道"},
				{ID: "c", Text: "经典刚体的转速"}, {ID: "d", Text: "热机的效率"},
			},
			CorrectIDs: []string{"a"}, Explanation: "材料把波函数对应到概率幅。",
		},
		{
			CardType: "multiple_choice", Stem: "叠加态同时包含哪些特征？",
			Options: []airuntime.QuestionOption{
				{ID: "a", Text: "多种可能结果共存"}, {ID: "b", Text: "只能有一个经典轨道"},
				{ID: "c", Text: "测量前结果不确定"}, {ID: "d", Text: "与概率无关"},
			},
			CorrectIDs: []string{"a", "c"}, Explanation: "材料写明叠加与测量前不确定。",
		},
		{
			CardType: "true_false", Stem: "测量会从叠加态中得到一个确定结果。",
			Options:    []airuntime.QuestionOption{{ID: "opt_right", Text: "正确"}, {ID: "opt_wrong", Text: "错误"}},
			CorrectIDs: []string{"opt_right"}, Explanation: "材料写明测量得到确定结果。",
		},
	}
}

func installPracticeRuntime(know *knowledge.Service) {
	rt := airuntime.New()
	rt.SetRecorder(airuntime.NewMemoryRecorder())
	rt.SetProvider(practiceCardProvider{})
	know.SetRuntime(rt)
}
