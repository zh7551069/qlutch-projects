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

func TestS01PromptUsesOutlineChapterLevelPoints(t *testing.T) {
	for _, rule := range []string{
		"【前置步骤：通览全部材料，识别大纲章节】",
		"多张照片可能属于同一个章节或小节",
		"一个章节或小节对应一个 point",
		"不要把章节或小节内部的并列要点、条目、属性行",
		"只有当材料并列介绍多个各自有独立标题/独立主题的章节或小节时",
		"不超过 24 个字",
	} {
		if !strings.Contains(DefaultS01Prompt, rule) {
			t.Fatalf("S01 prompt missing outline/chapter-level rule %q", rule)
		}
	}
	for _, rule := range []string{
		"先通览全部材料，识别内容大纲章节",
		"一个章节或小节一个 point",
		"不要把章节或小节内部的并列要点",
		"不超过 24 个字",
	} {
		if !strings.Contains(DefaultS01Constraints, rule) {
			t.Fatalf("S01 constraints missing outline/chapter-level rule %q", rule)
		}
	}

	// 已存有旧约束（含「不要把文件名…」）但缺大纲规则的模板要补上大纲/章节级规则。
	oldConstrained := "自定义地图提示，不要把文件名、路径、目录清单当知识点。"
	got := EffectiveS01Prompt(oldConstrained)
	if !strings.Contains(got, oldConstrained) || !strings.Contains(got, "一个章节或小节一个 point") {
		t.Fatalf("old constrained S01 should get outline rules appended: %q", got)
	}
	// 已有大纲规则的模板原样返回，不重复追加。
	withOutline := got
	if again := EffectiveS01Prompt(withOutline); again != withOutline {
		t.Fatalf("outline rules appended twice: %q", again)
	}
	// 上一版默认正文（按子话题拆 point）要被新默认替换，不再沿用旧的碎拆规则。
	oldDefault := "模板 S01。根据这一次给出的材料片段输出知识地图 JSON，不要输出其它文字。对象形状：{\"catalogs\":[]}。\n- 只有材料用顿号、分号或斜杠并列列出多个各自能独立成题的子话题时，才按子话题拆成多个 point。"
	if repl := EffectiveS01Prompt(oldDefault); repl != DefaultS01Prompt {
		t.Fatalf("old default S01 body was not replaced")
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

func TestS02PromptSplitsChapterContentIntoPoints(t *testing.T) {
	for _, rule := range []string{"知识点可能是一个章节或小节", "每个小点出一题", "不能因为标题像章节名就跳过", "是否把它内部的可考小点都拆开覆盖了"} {
		if !strings.Contains(DefaultS02Prompt, rule) {
			t.Fatalf("S02 prompt missing chapter-split rule %q", rule)
		}
	}
	if strings.Contains(DefaultS02Prompt, "知识点只是目录、章节名、页码") {
		t.Fatal("S02 must not skip chapter/section title nodes")
	}
}

func TestEffectiveS03S04Prompt(t *testing.T) {
	if EffectiveS03Prompt("") != DefaultS03Prompt { t.Fatal("empty S03") }
	if EffectiveS03Prompt(legacyS03Marker) != DefaultS03Prompt { t.Fatal("legacy S03") }
	if EffectiveS03Prompt(previousDefaultS03Prompt) != DefaultS03Prompt { t.Fatal("previous default S03") }
	if EffectiveS04Prompt(legacyS04Marker) != DefaultS04Prompt { t.Fatal("legacy S04") }
	custom := "custom S03 body"
	if EffectiveS03Prompt(custom) != custom { t.Fatal("custom S03") }
	if !strings.Contains(DefaultS03Prompt, "explain.blocks") {
		t.Fatal("upgraded S03 must mention explain.blocks")
	}
	if PreviousDefaultS03Prompt() == "" || LegacyS03Marker() == "" {
		t.Fatal("export helpers")
	}
}
