package knowledge

import (
	"context"
	"encoding/json"
	"strings"
	"testing"
	"time"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
)

func TestParseStepCourseBlocksAndLegacy(t *testing.T) {
	legacy := `{"course_title":"t","steps":[{"index":1,"title":"s","explain":{"lead":"L","list_title":"","items":[],"closing":""},"questions":[{"hard":false,"question":"Q?","choices":[{"option_id":"a","text":"A"},{"option_id":"b","text":"B"},{"option_id":"c","text":"C"},{"option_id":"d","text":"D"}],"correct_option_ids":["a"],"hint":{"mode":"first_letter","remove_option_id":"","answer_first_letter":"A","text":"h"},"explanation":"e"}],"followups":{"explain_more":{"lead":"em","bullets":[]},"more_details":{"lead":"md","bullets":[]}}}],"skip_reason":""}`
	c, ok := parseAndValidateStepCourse(legacy)
	if !ok {
		t.Fatal("legacy parse")
	}
	if len(c.Steps[0].Explain.Blocks) != 0 {
		t.Fatal("legacy must have empty blocks")
	}
	withBlocks := strings.Replace(legacy, `"closing":""`, `"closing":"","blocks":[{"type":"knowledge_point","text":"有失败样本","underlines":[{"text":"失败样本"}]},{"type":"case","title":"案例","text":"例子"},{"type":"weird_future","text":"未知类型正文"}]`, 1)
	c2, ok := parseAndValidateStepCourse(withBlocks)
	if !ok {
		t.Fatal("blocks parse")
	}
	if len(c2.Steps[0].Explain.Blocks) != 3 {
		t.Fatalf("blocks %d", len(c2.Steps[0].Explain.Blocks))
	}
	if c2.Steps[0].Explain.Blocks[0].Type != "knowledge_point" || len(c2.Steps[0].Explain.Blocks[0].Underlines) != 1 {
		t.Fatalf("%+v", c2.Steps[0].Explain.Blocks[0])
	}
}

func TestStepCourseMetaPersistAndSoftDelete(t *testing.T) {
	store := newMemoryStoreForCourseTest()
	now := time.Date(2026, 12, 25, 2, 0, 0, 0, time.Local)
	raw, _ := json.Marshal(map[string]any{
		"course_title": "旧课",
		"steps":        []any{},
	})
	row := stepCourseRow{
		ID: "crs_meta1", UserID: "u1", PackID: "p1", NodeID: "",
		CourseTitle: "旧课", ContentJSON: raw, AskLogJSON: json.RawMessage("[]"),
		AccentColor: "#FFC93C", DeletedStepIndexes: json.RawMessage("[3]"),
		ProgressJSON: json.RawMessage(`{"learned_explains":["step:1"],"course_xp":10}`),
		AnswerResultsJSON: json.RawMessage(`{"step:1:q:0":{"correct":true,"settled_correct":true}}`),
		CreatedAt: now, UpdatedAt: now,
	}
	if err := store.UpsertStepCourse(context.Background(), row); err != nil {
		t.Fatal(err)
	}
	got, err := store.FindStepCourse(context.Background(), "u1", "p1", "")
	if err != nil || got == nil || got.AccentColor != "#FFC93C" {
		t.Fatalf("got %+v err %v", got, err)
	}
	// regenerate-style clear, keep accent
	row.DeletedStepIndexes = json.RawMessage("[]")
	row.ProgressJSON = json.RawMessage("{}")
	row.AnswerResultsJSON = json.RawMessage("{}")
	if err := store.UpsertStepCourse(context.Background(), row); err != nil {
		t.Fatal(err)
	}
	got, _ = store.FindStepCourse(context.Background(), "u1", "p1", "")
	if got.AccentColor != "#FFC93C" || string(got.ProgressJSON) != "{}" || string(got.DeletedStepIndexes) != "[]" {
		t.Fatalf("cleared %+v", got)
	}
	if err := store.SoftDeleteStepCourse(context.Background(), "crs_meta1", now, now); err != nil {
		t.Fatal(err)
	}
	got, _ = store.FindStepCourse(context.Background(), "u1", "p1", "")
	if got == nil || got.DeletedAt == nil {
		t.Fatal("expected soft delete")
	}
	if string(got.ContentJSON) != "{}" {
		t.Fatalf("content should be cleared, got %s", got.ContentJSON)
	}
}

func TestS03PromptUpgradeHelpers(t *testing.T) {
	if airuntime.PreviousDefaultS03Prompt() == "" {
		t.Fatal("previous empty")
	}
	if !strings.Contains(airuntime.DefaultS03Prompt, "explain.blocks") {
		t.Fatal("new default missing blocks")
	}
	if airuntime.EffectiveS03Prompt(airuntime.PreviousDefaultS03Prompt()) != airuntime.DefaultS03Prompt {
		t.Fatal("previous should map to new")
	}
	custom := "custom inventory body for S03"
	if airuntime.EffectiveS03Prompt(custom) != custom {
		t.Fatal("custom should remain for admin display")
	}
}

func newMemoryStoreForCourseTest() *memoryStore {
	return &memoryStore{}
}
