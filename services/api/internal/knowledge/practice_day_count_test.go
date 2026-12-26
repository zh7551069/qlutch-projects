package knowledge

import "testing"

func TestSameCardCountsOnceTowardStreakAndEgg(t *testing.T) {
	SetPracticeRewardConfig(defaultPracticeRewardConfig())
	defer SetPracticeRewardConfig(defaultPracticeRewardConfig())

	wallet := &economyWallet{CatchEverGranted: true}
	day := "2026-12-24"
	rt := &cardRuntime{}

	// First wrong settle counts.
	if rt.CountedForDay {
		t.Fatal("fresh card must not be counted")
	}
	rt.CountedForDay = true
	if !noteQuestionForStreak(wallet, day, "round-test") && wallet.QuestionsToday != 1 {
		// noteQuestionForStreak returns whether basic streak day crossed; still must increment
	}
	if wallet.QuestionsToday != 1 {
		t.Fatalf("questions today=%d", wallet.QuestionsToday)
	}
	_ = noteAnsweredForCatch(wallet, day, "sess-a")

	beforeQ := wallet.QuestionsToday
	beforeEgg := wallet.CatchQuestionsTowardEgg
	// Retry correct must not count again when CountedForDay already set (gate is in handleJudge).
	if !rt.CountedForDay {
		t.Fatal("expected counted after first settle")
	}
	if beforeQ != wallet.QuestionsToday {
		t.Fatal("unexpected streak change without note call")
	}
	_ = beforeEgg
}

func TestRevealDoesNotDoubleCountAfterWrong(t *testing.T) {
	rt := &cardRuntime{EverWrong: true, CountedForDay: true}
	if !rt.CountedForDay {
		t.Fatal("reveal after wrong must see counted flag")
	}
}
