package knowledge

import "testing"

func TestOutlineThinkingUsesChatSentencesNotCardProgress(t *testing.T) {
	steps := outlineThinkingSteps([]mapNode{
		{Kind: "chapter", Title: "沙箱"},
		{Kind: "point", Title: "隔离"},
		{Kind: "point", Title: "权限"},
	})
	if len(steps) != 3 || steps[0] != "已通览照片" || steps[1] != "已识别 1 个章节：沙箱" || steps[2] != "已整理 2 个知识点" {
		t.Fatalf("outline steps = %#v", steps)
	}
	filtered := dropProgressThinking([]string{
		"cards=3|latest=题",
		"正在生成题卡，已生成 3 张",
		"已生成 3 张题卡",
		"正在整理知识点…",
	})
	if len(filtered) != 1 || filtered[0] != "正在整理知识点…" {
		t.Fatalf("filtered = %#v", filtered)
	}
}

func TestNextCourseVersionNameAddsSuffix(t *testing.T) {
	got := nextCourseVersionName("网络安全", []string{"网络安全"})
	if got != "网络安全_V1" {
		t.Fatalf("first version = %s", got)
	}
	got = nextCourseVersionName("网络安全_V1", []string{"网络安全", "网络安全_V1"})
	if got != "网络安全_V2" {
		t.Fatalf("second version = %s", got)
	}
}
