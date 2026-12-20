package airuntime

import (
	"strings"
	"testing"
)

func TestDefaultS02PromptHasParentSiblingAndNameOnlyRules(t *testing.T) {
	if !strings.Contains(DefaultS02Prompt, "上级节点") || !strings.Contains(DefaultS02Prompt, "兄弟节点") {
		t.Fatal("missing parent/sibling input")
	}
	if !strings.Contains(DefaultS02Prompt, "材料里只有名字时") {
		t.Fatal("missing name-only exam rule")
	}
	if !strings.Contains(DefaultS02Prompt, "不要编造材料和图结构之外的事实") {
		t.Fatal("missing no-external-facts rule")
	}
}

func TestParseQuestionsDetailedSkipReason(t *testing.T) {
	qs, skip, err := parseQuestionsDetailed(`{"questions":[],"skip_reason":"only a filename"}`)
	if err != nil {
		t.Fatal(err)
	}
	if len(qs) != 0 || skip != "only a filename" {
		t.Fatalf("qs=%v skip=%q", qs, skip)
	}
}

func TestS02UserTextIncludesParentAndSiblings(t *testing.T) {
	got := s02UserText(ProviderRequest{
		NodeTitle:     "db",
		ParentTitle:   "Runtime",
		SiblingTitles: []string{"内存", "文件"},
	})
	if !strings.Contains(got, "知识点：db") || !strings.Contains(got, "上级节点：Runtime") {
		t.Fatalf("got=%q", got)
	}
	if !strings.Contains(got, "兄弟节点：内存、文件") {
		t.Fatalf("siblings missing: %q", got)
	}
}
