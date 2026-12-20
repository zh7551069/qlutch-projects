package airuntime

import (
	"strings"
	"testing"
)

func TestParseQuestionsDetailedReportsReason(t *testing.T) {
	_, _, err := parseQuestionsDetailed(`{"questions":[`)
	if err == nil {
		t.Fatal("expected error")
	}
	out, _, err := parseQuestionsDetailed(`{"questions":[{"stem":"题干","card_type":"single_choice","options":[{"option_id":"a","text":"1"},{"option_id":"b","text":"2"},{"option_id":"c","text":"3"},{"option_id":"d","text":"4"}],"correct_option_ids":["a"]}]}`)
	if err != nil || len(out) != 1 || out[0].Stem != "题干" {
		t.Fatalf("out=%+v err=%v", out, err)
	}
}

func TestClipDetailEndsKeepsTail(t *testing.T) {
	body := strings.Repeat("头", 400) + "中间分隔" + strings.Repeat("尾", 400)
	got := clipDetailEnds(body)
	if !strings.Contains(got, "头") || !strings.Contains(got, "尾") || !strings.Contains(got, "…") {
		t.Fatalf("got %q", got)
	}
}

func TestIsUnusableResponse(t *testing.T) {
	err := withProviderDetail(errParse, "questions unusable: boom")
	if !IsUnusableResponse(err) {
		t.Fatal(err)
	}
	if IsUnusableResponse(ErrProviderNotConfigured) {
		t.Fatal("should not match")
	}
}
