package knowledge

import "testing"

func TestFreezeGrantedOnFirstStreakStart(t *testing.T) {
	w := &economyWallet{}
	noteQuestionForStreak(w, "2026-12-20", "r1")
	if w.FreezeInventory != 0 {
		t.Fatalf("before basic: freeze=%d", w.FreezeInventory)
	}
	if !noteQuestionForStreak(w, "2026-12-20", "r1") {
		t.Fatal("expected streak day at 2")
	}
	if w.FreezeInventory != 1 || !w.EverStartedStreak {
		t.Fatalf("first start freeze = %+v", w)
	}
	// same day more questions: no more freeze
	noteQuestionForStreak(w, "2026-12-20", "r1")
	if w.FreezeInventory != 1 {
		t.Fatalf("same day freeze changed: %d", w.FreezeInventory)
	}
}

func TestFreezeGrantedOnRestartAfterBreak(t *testing.T) {
	w := &economyWallet{}
	noteQuestionForStreak(w, "2026-12-18", "r1")
	noteQuestionForStreak(w, "2026-12-18", "r1") // start, freeze=1
	if w.FreezeInventory != 1 {
		t.Fatalf("start freeze=%d", w.FreezeInventory)
	}
	// Miss 19th with freeze -> auto freeze day, inventory 0
	settleMissedStreakDays(w, "2026-12-20")
	if w.FreezeInventory != 0 {
		t.Fatalf("after auto freeze inv=%d", w.FreezeInventory)
	}
	rec := w.DailyStreak["2026-12-19"]
	if rec.Kind != streakKindFreeze {
		t.Fatalf("19th kind=%q", rec.Kind)
	}
	// Miss 21st with no freeze -> break
	settleMissedStreakDays(w, "2026-12-22")
	if !w.StreakBrokenPending {
		t.Fatal("expected broken pending")
	}
	pre := w.CheckInStreakCount
	if pre <= 0 {
		t.Fatalf("pre-break count=%d", pre)
	}
	// Restart on 22nd
	noteQuestionForStreak(w, "2026-12-22", "r2")
	earned := noteQuestionForStreak(w, "2026-12-22", "r2")
	if !earned {
		t.Fatal("restart should earn streak day")
	}
	if w.FreezeInventory != 1 {
		t.Fatalf("restart freeze=%d", w.FreezeInventory)
	}
	if w.StreakBrokenPending {
		t.Fatal("broken pending should clear")
	}
	if w.CheckInStreakCount != 1 {
		t.Fatalf("restart count=%d", w.CheckInStreakCount)
	}
}

func TestNoFreezeOnContinuingStreakDays(t *testing.T) {
	w := &economyWallet{}
	noteQuestionForStreak(w, "2026-12-18", "r1")
	noteQuestionForStreak(w, "2026-12-18", "r1")
	if w.FreezeInventory != 1 {
		t.Fatalf("start=%d", w.FreezeInventory)
	}
	noteQuestionForStreak(w, "2026-12-19", "r2")
	noteQuestionForStreak(w, "2026-12-19", "r2")
	if w.FreezeInventory != 1 {
		t.Fatalf("continue day freeze=%d want 1", w.FreezeInventory)
	}
	if w.CheckInStreakCount != 2 {
		t.Fatalf("count=%d", w.CheckInStreakCount)
	}
}

func TestPendingUpgradeHighestTierInRound(t *testing.T) {
	w := &economyWallet{}
	for i := 0; i < 10; i++ {
		noteQuestionForStreak(w, "2026-12-20", "round-a")
	}
	if w.PendingUpgradeTier != "gold" || w.PendingUpgradeRoundID != "round-a" {
		t.Fatalf("pending=%q/%q", w.PendingUpgradeTier, w.PendingUpgradeRoundID)
	}
	for i := 0; i < 10; i++ {
		noteQuestionForStreak(w, "2026-12-20", "round-a")
	}
	if w.PendingUpgradeTier != "sapphire" {
		t.Fatalf("highest=%q", w.PendingUpgradeTier)
	}
	ackPendingUpgrade(w, "round-a")
	if w.PendingUpgradeTier != "" {
		t.Fatalf("ack left %q", w.PendingUpgradeTier)
	}
}

func TestUpgradeFromEmptyToBasic(t *testing.T) {
	w := &economyWallet{}
	noteQuestionForStreak(w, "2026-12-20", "r")
	noteQuestionForStreak(w, "2026-12-20", "r")
	if w.PendingUpgradeTier != "basic" {
		t.Fatalf("pending=%q", w.PendingUpgradeTier)
	}
}

func TestQuestionsToNextAndOnyx(t *testing.T) {
	if questionsToNextTier("gold", 12) != 8 {
		t.Fatalf("gold 12 -> %d", questionsToNextTier("gold", 12))
	}
	if questionsToNextTier("onyx", 250) != 0 {
		t.Fatalf("onyx to next should be 0")
	}
	next, _ := nextStreakTier("onyx")
	if next != "" {
		t.Fatalf("onyx next=%q", next)
	}
}

func TestRepairRequiresInventory(t *testing.T) {
	w := &economyWallet{RepairInventory: 0, CheckInStreakCount: 3}
	ensureDailyStreakMap(w)
	w.DailyStreak["2026-12-18"] = streakDayRecord{Kind: streakKindStreak, Tier: "basic", Questions: 3}
	w.CheckInRewardDay = "2026-12-18"
	settleMissedStreakDays(w, "2026-12-20")
	ok, reason := applyStreakRepair(w, "2026-12-19", "2026-12-20")
	if ok || reason != "no_inventory" {
		t.Fatalf("ok=%v reason=%s", ok, reason)
	}
	w.RepairInventory = 1
	ok, reason = applyStreakRepair(w, "2026-12-19", "2026-12-20")
	if !ok {
		t.Fatalf("repair failed: %s", reason)
	}
	if w.DailyStreak["2026-12-19"].Kind != streakKindRepair || w.RepairInventory != 0 {
		t.Fatalf("repair record=%+v inv=%d", w.DailyStreak["2026-12-19"], w.RepairInventory)
	}
}

func TestBreakKeepsPreBreakCount(t *testing.T) {
	w := &economyWallet{}
	noteQuestionForStreak(w, "2026-12-18", "r")
	noteQuestionForStreak(w, "2026-12-18", "r")
	// consume the free freeze on 19, then break on 20
	settleMissedStreakDays(w, "2026-12-20") // uses freeze for 19
	settleMissedStreakDays(w, "2026-12-21") // break on 20
	if !w.StreakBrokenPending {
		t.Fatal("expected break")
	}
	if displayStreakCount(w) <= 0 {
		t.Fatalf("display count zeroed: %d", displayStreakCount(w))
	}
}


func TestUpgradeProgressUsesNextThreshold(t *testing.T) {
	// gold min=10, sapphire min=20 -> progress is questions/20, not (q-10)/10
	p := upgradeProgress("gold", 12)
	if p < 0.59 || p > 0.61 {
		t.Fatalf("progress=%v want ~0.6", p)
	}
}

func TestRepairRecountsContiguousSegment(t *testing.T) {
	w := &economyWallet{RepairInventory: 1, CheckInStreakCount: 3}
	ensureDailyStreakMap(w)
	w.DailyStreak["2026-12-17"] = streakDayRecord{Kind: streakKindStreak, Tier: "basic", Questions: 3}
	w.DailyStreak["2026-12-18"] = streakDayRecord{Kind: streakKindStreak, Tier: "basic", Questions: 3}
	w.CheckInRewardDay = "2026-12-18"
	w.CheckInStreakCount = 2
	settleMissedStreakDays(w, "2026-12-20") // freeze or break 19
	// Force a broken gap on 19 without freeze
	w.FreezeInventory = 0
	w.DailyStreak["2026-12-19"] = streakDayRecord{Kind: streakKindNone}
	w.StreakBrokenPending = true
	w.RepairInventory = 1
	ok, reason := applyStreakRepair(w, "2026-12-19", "2026-12-20")
	if !ok {
		t.Fatalf("repair failed: %s", reason)
	}
	if w.CheckInStreakCount < 3 {
		t.Fatalf("recount=%d want >=3", w.CheckInStreakCount)
	}
	if w.DailyStreak["2026-12-19"].Kind != streakKindRepair {
		t.Fatalf("kind=%s", w.DailyStreak["2026-12-19"].Kind)
	}
}
