package knowledge

import "testing"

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

