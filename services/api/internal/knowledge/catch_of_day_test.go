package knowledge

import "testing"

func TestCatchOfDayFirstEggAfterOneAnswer(t *testing.T) {
	w := &economyWallet{}
	if !noteAnsweredForCatch(w, "2026-12-23", "sess-1") {
		t.Fatal("first account egg should drop after 1 answered")
	}
	if w.CatchEggState != catchEggStateHolding || !w.CatchEverGranted || w.CatchEggGrantedDay != "2026-12-23" {
		t.Fatalf("wallet egg state = %+v", w)
	}
	if noteAnsweredForCatch(w, "2026-12-23", "sess-1") {
		t.Fatal("holding egg must block another drop")
	}
}

func TestCatchOfDayLaterNeedsConfiguredCount(t *testing.T) {
	SetPracticeRewardConfig(defaultPracticeRewardConfig())
	w := &economyWallet{CatchEverGranted: true}
	for i := 0; i < 4; i++ {
		if noteAnsweredForCatch(w, "2026-12-23", "sess-2") {
			t.Fatalf("dropped early at %d", i+1)
		}
	}
	if !noteAnsweredForCatch(w, "2026-12-23", "sess-2") {
		t.Fatal("expected drop on 5th answered")
	}
}

func TestCatchOfDayDailyCapAndProgressReset(t *testing.T) {
	w := &economyWallet{CatchEverGranted: true, CatchEggGrantedDay: "2026-12-22"}
	// Simulate prior day progress leftover
	w.CatchProgressDay = "2026-12-22"
	w.CatchQuestionsTowardEgg = 4
	if noteAnsweredForCatch(w, "2026-12-23", "sess-3") {
		t.Fatal("new day should reset progress; 1 answer is not enough")
	}
	if w.CatchQuestionsTowardEgg != 1 || w.CatchProgressDay != "2026-12-23" {
		t.Fatalf("progress reset failed: day=%s n=%d", w.CatchProgressDay, w.CatchQuestionsTowardEgg)
	}
}
