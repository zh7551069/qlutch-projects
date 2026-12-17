package knowledge

import "strings"
import "testing"

func TestDisplayOptionDropsRepeatedPointName(t *testing.T) {
	title := "1.1.1 数据库系统概述"
	cases := []struct {
		in, want string
	}{
		{"「" + title + "」属于「" + title + "」要记住的范围", "属于要记住的范围"},
		{"「" + title + "」可以整段忽略", "可以整段忽略"},
		{"考查「" + title + "」时要看清「" + title + "」", "考查时要看清"},
		{"「" + title + "」和本知识点相反", "和本知识点相反"},
		{"要掌握「" + title + "」里的「" + title + "」", "要掌握的内容"},
		{"「" + title + "」和「" + title + "」无关", "和本知识点无关"},
		{"可以跳过「" + title + "」", "可以跳过"},
		{"「" + title + "」不是这个知识点的内容", "不是这个知识点的内容"},
		{"正确", "正确"},
		{"错误", "错误"},
	}
	for _, item := range cases {
		got := displayOptionText(item.in, title)
		if got != item.want {
			t.Fatalf("displayOptionText(%q) = %q, want %q", item.in, got, item.want)
		}
		if strings.Contains(got, title) {
			t.Fatalf("option still contains the point name: %q", got)
		}
	}
	kept := "波粒二象性、光电效应"
	if got := displayOptionText("要掌握「"+kept+"」里的「波粒二象性」", kept); got != "要掌握里的「波粒二象性」" {
		t.Fatalf("clause was dropped: %q", got)
	}
	if got := displayOptionText("「"+kept+"」和「波粒二象性」无关", kept); got != "和「波粒二象性」无关" {
		t.Fatalf("clause was dropped: %q", got)
	}
	stems := map[string]string{
		"多选题：关于「" + title + "」的「" + title + "」，哪些说法站得住？": "多选题：关于「" + title + "」，哪些说法站得住？",
		"关于「" + title + "」，哪一项是在考查「" + title + "」？":      "关于「" + title + "」，哪一项是在考查这个知识点？",
		"「" + title + "」是「" + title + "」里需要掌握的内容。":       "「" + title + "」是需要掌握的内容。",
		"「" + title + "」和「" + title + "」毫无关系。":           "「" + title + "」和本知识点毫无关系。",
	}
	for in, want := range stems {
		if got := displayStemText(in, title); got != want {
			t.Fatalf("displayStemText(%q) = %q, want %q", in, got, want)
		}
	}
	split := "波粒二象性、光电效应"
	distinct := "多选题：关于「" + split + "」的「波粒二象性」，哪些说法站得住？"
	if got := displayStemText(distinct, split); got != distinct {
		t.Fatalf("distinct clause stem changed: %q", got)
	}
	built := buildPracticeCards("pack", "node", title)
	seen := map[string]bool{}
	for _, card := range built {
		seen[card.Stem] = true
		if strings.Count(card.Stem, title) != 1 {
			t.Fatalf("generated stem repeats the point name: %q", card.Stem)
		}
	}
	for _, want := range []string{
		"关于「" + title + "」，哪一项是在考查这个知识点？",
		"多选题：关于「" + title + "」，哪些说法站得住？",
		"「" + title + "」是需要掌握的内容。",
	} {
		if !seen[want] {
			t.Fatalf("missing generated stem %q in %v", want, seen)
		}
	}
	odd := buildPracticeCard("pack", "node", title, title, 1, "true_false")
	if odd.Stem != "「"+title+"」和本知识点毫无关系。" {
		t.Fatalf("odd true/false stem = %q", odd.Stem)
	}
	cards := buildPracticeCards("pack", "node", title)
	for _, card := range cards {
		if card.Type == "true_false" {
			if card.Options[0].Text != "正确" || card.Options[1].Text != "错误" {
				t.Fatalf("true/false options changed: %+v", card.Options)
			}
			continue
		}
		for _, opt := range card.Options {
			if strings.Contains(opt.Text, title) {
				t.Fatalf("new card option still contains the point name: %q", opt.Text)
			}
		}
		if len(card.CorrectIDs) == 0 {
			t.Fatal("correct ids were cleared")
		}
	}
}
