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
