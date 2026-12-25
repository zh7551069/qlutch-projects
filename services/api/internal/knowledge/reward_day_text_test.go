package knowledge

import (
	"context"
	"encoding/json"
	"testing"
	"time"
)

func TestStreakDayTextShown(t *testing.T) {
	day := "2026-12-25"
	if streakDayTextShown(nil, day) {
		t.Fatal("nil wallet")
	}
	if streakDayTextShown(&economyWallet{}, day) {
		t.Fatal("empty day field")
	}
	if !streakDayTextShown(&economyWallet{StreakDayTextShownDay: day}, day) {
		t.Fatal("same day should be shown")
	}
	if streakDayTextShown(&economyWallet{StreakDayTextShownDay: "2026-12-24"}, day) {
		t.Fatal("other day should not count")
	}
}

func TestLateConfirmDoesNotRewindNewerDay(t *testing.T) {
	d := "2026-12-25"
	next := "2026-12-26"
	stored := recordStreakDayTextShownDay("", d)
	if stored != d {
		t.Fatalf("confirm D stored = %s", stored)
	}
	stored = recordStreakDayTextShownDay(stored, next)
	if stored != next {
		t.Fatalf("confirm D+1 stored = %s", stored)
	}
	stored = recordStreakDayTextShownDay(stored, d)
	if stored != next {
		t.Fatalf("late confirm D rewound stored day to %s", stored)
	}
	if !streakDayTextShown(&economyWallet{StreakDayTextShownDay: stored}, next) {
		t.Fatal("D+1 should stay shown")
	}

	// Late confirm of D when D+1 is not yet recorded stays on D and does not mark D+1 shown.
	onlyD := recordStreakDayTextShownDay("", d)
	onlyD = recordStreakDayTextShownDay(onlyD, d)
	if onlyD != d {
		t.Fatalf("late D stored = %s", onlyD)
	}
	if streakDayTextShown(&economyWallet{StreakDayTextShownDay: onlyD}, next) {
		t.Fatal("late confirm of D must not make D+1 look shown")
	}
}

func TestCourseCorrectResponseUsesUTCPracticeDay(t *testing.T) {
	ctx := context.Background()
	ident, token, userID := loginCourseTestUser(t)
	store := newMemoryStore()
	// 18:00 UTC is 02:00 next calendar day in Asia/Shanghai, so local day != UTC day.
	fixed := time.Date(2026, 12, 25, 18, 0, 0, 0, time.UTC)
	svc, err := New(Options{Identity: ident, Store: store, Now: func() time.Time { return fixed }})
	if err != nil {
		t.Fatal(err)
	}
	localDay := fixed.In(time.Local).Format("2006-01-02")
	utcDay := svc.practiceDay()
	if localDay == utcDay {
		t.Fatalf("test needs local day and UTC day to differ, both %s (local zone %s)", localDay, time.Local)
	}
	packID, err := svc.CreateOwnedPack(ctx, userID)
	if err != nil {
		t.Fatal(err)
	}
	content, _ := json.Marshal(map[string]any{
		"course_title": "练习日",
		"steps": []any{
			map[string]any{
				"index": 1,
				"title": "一步",
				"questions": []any{
					map[string]any{
						"question": "1+1",
						"choices": []any{
							map[string]any{"option_id": "a", "text": "2"},
							map[string]any{"option_id": "b", "text": "3"},
						},
						"correct_option_ids": []string{"a"},
					},
				},
			},
		},
	})
	row := stepCourseRow{
		ID: "crs_practice_day", UserID: userID, PackID: packID,
		CourseTitle: "练习日", ContentJSON: content,
		AskLogJSON: json.RawMessage("[]"), ProgressJSON: json.RawMessage("{}"),
		AnswerResultsJSON: json.RawMessage("{}"),
		CreatedAt: fixed, UpdatedAt: fixed,
	}
	if err := store.UpsertStepCourse(ctx, row); err != nil {
		t.Fatal(err)
	}
	if err := store.SaveEconomyWallet(ctx, economyWallet{
		UserID: userID,
		StreakDayTextShownDay: utcDay,
	}); err != nil {
		t.Fatal(err)
	}
	raw, _ := json.Marshal(map[string]any{
		"step_index": 1,
		"question_index": 0,
		"selected_id": "a",
	})
	res := svc.AnswerStepCourseQuestion(ctx, token, packID, row.ID, raw)
	if res.Err != nil {
		t.Fatalf("answer: %+v", res.Err)
	}
	var body map[string]any
	if err := json.Unmarshal(res.Body, &body); err != nil {
		t.Fatal(err)
	}
	if body["correct"] != true {
		t.Fatalf("expected correct, body %s", res.Body)
	}
	if body["practice_day"] != utcDay {
		t.Fatalf("practice_day = %v, want UTC practiceDay %s (local day %s)", body["practice_day"], utcDay, localDay)
	}
	if body["streak_day_text_shown"] != true {
		t.Fatalf("streak_day_text_shown = %v, want true for UTC day %s", body["streak_day_text_shown"], utcDay)
	}
}

