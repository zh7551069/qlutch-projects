package airuntime

import (
	"strings"
	"testing"
)

func TestDefaultS03PromptHasElevenBlockTypes(t *testing.T) {
	if !strings.HasPrefix(DefaultS03Prompt, "你是分步课程的授课老师。") {
		t.Fatal("DefaultS03Prompt is not the confirmed content-area prompt")
	}
	if !strings.HasSuffix(strings.TrimSpace(DefaultS03Prompt), "只输出了一个 JSON 对象。") {
		t.Fatal("DefaultS03Prompt does not end with the confirmed closing line")
	}
	for _, typ := range []string{
		"objective", "knowledge_point", "definition", "cause", "case", "process",
		"worked_example", "comparison", "misconception", "analogy", "summary",
	} {
		if !strings.Contains(DefaultS03Prompt, `"type": "`+typ+`"`) {
			t.Fatalf("DefaultS03Prompt missing block type %s", typ)
		}
	}
	if PreReplacementCurrentDefaultS03Prompt() == "" || PreReplacementCurrentDefaultS03Prompt() == DefaultS03Prompt {
		t.Fatal("pre-replacement current default must be kept and differ from the new default")
	}
	if !strings.Contains(PreReplacementCurrentDefaultS03Prompt(), "你是 Qlutch 的 AI私教课程老师。") {
		t.Fatal("pre-replacement current default body was not preserved")
	}
}

func TestEffectiveS03PromptUpgradesPreReplacementCurrentDefault(t *testing.T) {
	if EffectiveS03Prompt(PreReplacementCurrentDefaultS03Prompt()) != DefaultS03Prompt {
		t.Fatal("stored pre-replacement current default should become the new default")
	}
	if EffectiveS03Prompt("  "+PreReplacementCurrentDefaultS03Prompt()+"\n") != DefaultS03Prompt {
		t.Fatal("trimmed pre-replacement current default should become the new default")
	}
	if EffectiveS03Prompt(PreviousDefaultS03Prompt()) != DefaultS03Prompt {
		t.Fatal("previous default should still become the new default")
	}
	custom := "custom S03 body that is not a default"
	if EffectiveS03Prompt(custom) != custom {
		t.Fatal("custom inventory body must stay unchanged")
	}
	if EffectiveS03Prompt(DefaultS03Prompt) != strings.TrimSpace(DefaultS03Prompt) {
		t.Fatal("new default stays the new default")
	}
}

func TestDefaultS03PromptHintIsObjectExample(t *testing.T) {
	if strings.Contains(DefaultS03Prompt, `"questions": [],`) {
		t.Fatal("DefaultS03Prompt output example still has empty questions")
	}
	if strings.Contains(DefaultS03Prompt, "- hint 只给方向，不直接给答案。mode 只能是 remove_option 或 first_letter。") {
		t.Fatal("DefaultS03Prompt still uses the hint sentence that does not say hint is an object")
	}
	for _, want := range []string{
		"hint 是对象，不是字符串",
		"hint 对象有四个字段：mode、remove_option_id、answer_first_letter、text",
		"mode 放在 hint 里面，不要写在题目上",
		"mode 只能是 remove_option 或 first_letter",
		"7. 每道题的 hint 是对象，不是字符串。hint 里的 mode 只能是 remove_option 或 first_letter，mode 不写在题目上。",
		"8. 每道题带 card_type",
		"最后一步必须至少有一道练习题",
		"10. 课程标题、步骤、讲解、题目和追问都能在材料中找到依据。",
		"12. 只输出了一个 JSON 对象。",
	} {
		if !strings.Contains(DefaultS03Prompt, want) {
			t.Fatalf("DefaultS03Prompt missing %q", want)
		}
	}
	example := `      "questions": [
        {
          "hard": false,
          "card_type": "single_choice",
          "question": "题干",
          "choices": [
            {"option_id": "a", "text": "选项A"},
            {"option_id": "b", "text": "选项B"},
            {"option_id": "c", "text": "选项C"},
            {"option_id": "d", "text": "选项D"}
          ],
          "correct_option_ids": ["b"],
          "hint": {
            "mode": "remove_option",
            "remove_option_id": "a",
            "answer_first_letter": "",
            "text": "方向提示"
          },
          "explanation": "讲解文字"
        }
      ],`
	if !strings.Contains(DefaultS03Prompt, example) {
		t.Fatal("DefaultS03Prompt output example does not contain the hint object question")
	}
	if !strings.Contains(example, `"hint": {`) || strings.Contains(example, `"hint": "`) {
		t.Fatal("question example hint must be an object")
	}
}

func TestDefaultS03PromptFollowupBulletsAreObjectExample(t *testing.T) {
	for _, want := range []string{
		"- 每条回复有 lead（开头段，不能为空）和 bullets（要点列表）。",
		"- bullets 是数组。每一项是对象，不是字符串。对象有两个字段：lead 和 text。",
		"- 没有要点时 bullets 为空数组。",
		"9. 每一步的 followups.explain_more.bullets 和 followups.more_details.bullets 是数组。每一项是对象，不是字符串，对象有 lead 和 text。没有要点时 bullets 为空数组。两条回复的 lead 都非空。",
		"7. 每道题的 hint 是对象，不是字符串。hint 里的 mode 只能是 remove_option 或 first_letter，mode 不写在题目上。",
	} {
		if !strings.Contains(DefaultS03Prompt, want) {
			t.Fatalf("DefaultS03Prompt missing %q", want)
		}
	}
	if strings.Contains(DefaultS03Prompt, "- 每条有非空 lead，和 bullets 数组。") {
		t.Fatal("DefaultS03Prompt still uses the followup sentence that does not say each bullets item is an object")
	}
	example := `      "followups": {
        "explain_more": {"lead": "回复开头", "bullets": [{"lead": "要点", "text": "说明"}]},
        "more_details": {"lead": "回复开头", "bullets": [{"lead": "要点", "text": "说明"}]}
      }`
	if !strings.Contains(DefaultS03Prompt, example) {
		t.Fatal("DefaultS03Prompt output example does not contain object bullets for explain_more and more_details")
	}
	if strings.Contains(DefaultS03Prompt, `"explain_more": {"lead": "回复开头", "bullets": []}`) {
		t.Fatal("DefaultS03Prompt output example still has empty explain_more bullets")
	}
	if strings.Contains(DefaultS03Prompt, `"more_details": {"lead": "回复开头", "bullets": []}`) {
		t.Fatal("DefaultS03Prompt output example still has empty more_details bullets")
	}
}

func TestDefaultS03PromptUnderlinesAreObject(t *testing.T) {
	for _, want := range []string{
		"- knowledge_point：知识要点。text 是正文。underlines 是数组，只列出需要加下划线的片段，不要整段划线。underlines 的每一项是对象 {\"text\": \"...\"}，不是字符串。没有可划片段时 underlines 仍为空数组。underlines[].text 必须从该块 text 原样摘取，不要改写成另一种说法。",
		"3. 每块都有 type。knowledge_point 的 underlines 是数组，每一项是带 text 的对象，不是字符串。没有片段时 underlines 仍为空数组。underlines 只包含该块正文中的片段。underlines[].text 必须从该块 text 原样摘取，不要改写成另一种说法。",
		"7. 每道题的 hint 是对象，不是字符串。hint 里的 mode 只能是 remove_option 或 first_letter，mode 不写在题目上。",
		"9. 每一步的 followups.explain_more.bullets 和 followups.more_details.bullets 是数组。每一项是对象，不是字符串，对象有 lead 和 text。没有要点时 bullets 为空数组。两条回复的 lead 都非空。",
	} {
		if !strings.Contains(DefaultS03Prompt, want) {
			t.Fatalf("DefaultS03Prompt missing %q", want)
		}
	}
	if strings.Contains(DefaultS03Prompt, "- knowledge_point：知识要点。text 是正文。underlines 只列出需要加下划线的片段，不要整段划线。没有可划片段时 underlines 为 []。") {
		t.Fatal("DefaultS03Prompt still uses the underline sentence that does not say each item is an object")
	}
	example := "{\"type\": \"knowledge_point\", \"text\": \"知识要点正文\", \"underlines\": [{\"text\": \"要点片段\"}]}"
	if !strings.Contains(DefaultS03Prompt, example) {
		t.Fatal("DefaultS03Prompt output example does not keep object underlines")
	}
	if strings.Contains(DefaultS03Prompt, "\"underlines\": [\"") {
		t.Fatal("DefaultS03Prompt output example has string underlines")
	}
}
