package airuntime

import (
	"strings"
	"testing"
)

func TestEffectivePromptsKeepConfirmedDraft(t *testing.T) {
	s02 := EffectiveS02Prompt("模板 S02。只根据节点标题输出 JSON，题干数量有限。不要输出材料正文。")
	if s02 != DefaultS02Prompt || !strings.Contains(s02, "card_type") || !strings.Contains(s02, "题干不标注题型") {
		t.Fatal("legacy S02 seed was not replaced by current default")
	}
	if !strings.Contains(s02, "option_id") || strings.Contains(s02, `"options":[{"id":`) {
		t.Fatal("S02 output schema must use option_id, not id")
	}
	if !strings.Contains(s02, "输出前自检") {
		t.Fatal("S02 self-check section missing")
	}
	custom := "自定义出题提示，输出 card_type。"
	if EffectiveS02Prompt(custom) != custom {
		t.Fatal("custom S02 prompt was overwritten")
	}
	legacyS01 := "模板 S01。只根据这一次给出的单个片段输出 JSON，不要输出其它文字。标题保持简短。"
	s01 := EffectiveS01Prompt(legacyS01)
	if s01 != DefaultS01Prompt {
		t.Fatalf("legacy S01 seed was not replaced: %q", s01[:80])
	}
	if !strings.Contains(s01, "不遗漏") || !strings.Contains(s01, "不乱加") || !strings.Contains(s01, "PDF") {
		t.Fatalf("S01 coverage constraints missing: %q", s01)
	}
	customS01 := "自定义地图提示"
	got := EffectiveS01Prompt(customS01)
	if !strings.Contains(got, customS01) || !strings.Contains(got, "不要把文件名") {
		t.Fatalf("custom S01 should keep body and append constraints: %q", got)
	}
}

func TestS01PromptSplitsCompoundPointsBySubtopic(t *testing.T) {
	if !strings.Contains(DefaultS01Prompt, "【point 粒度】") {
		t.Fatal("S01 prompt missing point granularity section")
	}
	for _, rule := range []string{"只讲一件可以独立考查的事", "按子话题拆成多个 point", "只保留一个子话题", "禁止枚举式标题", "不超过 24 个字"} {
		if !strings.Contains(DefaultS01Prompt, rule) {
			t.Fatalf("S01 prompt missing granularity rule %q", rule)
		}
	}
	for _, rule := range []string{"按子话题拆成多个 point", "只保留一个子话题", "不超过 24 个字"} {
		if !strings.Contains(DefaultS01Constraints, rule) {
			t.Fatalf("S01 constraints missing granularity rule %q", rule)
		}
	}

	// 已存有旧约束（含「不要把文件名…」）但缺粒度规则的模板要补上粒度段。
	oldConstrained := "自定义地图提示，不要把文件名、路径、目录清单当知识点。"
	got := EffectiveS01Prompt(oldConstrained)
	if !strings.Contains(got, oldConstrained) || !strings.Contains(got, "按子话题拆成多个 point") {
		t.Fatalf("old constrained S01 should get granularity rules appended: %q", got)
	}
	// 已有粒度规则的模板原样返回，不重复追加。
	withGranularity := got
	if again := EffectiveS01Prompt(withGranularity); again != withGranularity {
		t.Fatalf("granularity rules appended twice: %q", again)
	}
}

func TestS01PromptReadsDiagramStructure(t *testing.T) {
	if !strings.Contains(DefaultS01Prompt, "【图片与图表】") {
		t.Fatal("S01 prompt missing image/diagram section")
	}
	for _, rule := range []string{"分组框", "连线", "箭头", "不要猜", "架构图"} {
		if !strings.Contains(DefaultS01Prompt, rule) {
			t.Fatalf("S01 prompt missing diagram rule %q", rule)
		}
	}
	for _, rule := range []string{"版式也是知识", "连线", "箭头", "不要猜"} {
		if !strings.Contains(DefaultS01Constraints, rule) {
			t.Fatalf("S01 constraints missing diagram rule %q", rule)
		}
	}
	// 旧约束模板补的 DefaultS01Supplement 也要带图片规则。
	oldConstrained := "自定义地图提示，不要把文件名、路径、目录清单当知识点。"
	if got := EffectiveS01Prompt(oldConstrained); !strings.Contains(got, "图片中的版式也是知识") {
		t.Fatalf("old constrained S01 missing diagram rules: %q", got)
	}
}

func TestS01PromptOrdersByMaterialAndKeepsSentencesWhole(t *testing.T) {
	for _, rule := range []string{"按材料出现的先后顺序排列", "不要把同一句话从中间截断", "不要按字数硬切"} {
		if !strings.Contains(DefaultS01Prompt, rule) {
			t.Fatalf("S01 prompt missing order/whole-sentence rule %q", rule)
		}
		if !strings.Contains(DefaultS01Constraints, rule) {
			t.Fatalf("S01 constraints missing order/whole-sentence rule %q", rule)
		}
		if !strings.Contains(DefaultS01Supplement, rule) {
			t.Fatalf("S01 supplement missing order/whole-sentence rule %q", rule)
		}
	}
}

func TestS02PromptRequiresOriginalMaterialEvidence(t *testing.T) {
	for _, rule := range []string{"严格以材料原文为依据", "不得引入原文没有的新名词", "材料中隐含", "引用材料原文关键句", "判断题的错误说法只能改动原文", "题干不得泄露答案", "题干里不得出现正确选项的文字", "题干的前提必须与材料一致", "没有写明原因或机制时", "题干的前提是否与材料一致"} {
		if !strings.Contains(DefaultS02Prompt, rule) {
			t.Fatalf("S02 prompt missing original-material rule %q", rule)
		}
	}
}
