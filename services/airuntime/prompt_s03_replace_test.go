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
