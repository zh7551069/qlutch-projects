package knowledge

import "testing"

func TestStreakTierName(t *testing.T) {
	if streakTierName(1) != "" || streakTierName(2) != "basic" || streakTierName(10) != "gold" || streakTierName(250) != "onyx" {
		t.Fatalf("tiers = %q %q %q %q", streakTierName(1), streakTierName(2), streakTierName(10), streakTierName(250))
	}
}

func TestNoteQuestionForStreakEarnsADayAtTwoCorrect(t *testing.T) {
	wallet := &economyWallet{}
	if noteQuestionForStreak(wallet, "2026-12-18", "round-test") {
		t.Fatal("first correct is not a streak day")
	}
	if !noteQuestionForStreak(wallet, "2026-12-18", "round-test") || wallet.CheckInStreakCount != 1 || wallet.StreakTier != "basic" {
		t.Fatalf("second correct = %+v", wallet)
	}
	if noteQuestionForStreak(wallet, "2026-12-18", "round-test") {
		t.Fatal("same day must not earn another streak day")
	}
	if wallet.StreakTier != "basic" || wallet.QuestionsToday != 3 {
		t.Fatalf("count = %+v", wallet)
	}
}

func TestNextCheckInStreakCount(t *testing.T) {
	cases := []struct {
		name    string
		prevDay string
		today   string
		current int
		want    int
	}{
		{"first ever", "", "2026-12-16", 0, 1},
		{"gap after old day", "2026-12-10", "2026-12-16", 0, 1},
		{"legacy zero + yesterday -> 2", "2026-12-15", "2026-12-16", 0, 2},
		{"continue from 1", "2026-12-15", "2026-12-16", 1, 2},
		{"continue from 5", "2026-12-15", "2026-12-16", 5, 6},
		{"break from 5", "2026-12-10", "2026-12-16", 5, 1},
		{"prev equals today is not continue", "2026-12-16", "2026-12-16", 3, 1},
	}
	for _, tc := range cases {
		t.Run(tc.name, func(t *testing.T) {
			got := nextCheckInStreakCount(tc.prevDay, tc.today, tc.current)
			if got != tc.want {
				t.Fatalf("got %d want %d", got, tc.want)
			}
		})
	}
}

func TestStreakDayCountForAnswerResponse(t *testing.T) {
	day := "2026-12-16"
	if got := streakDayCountForAnswerResponse(&economyWallet{CheckInStreakCount: 3, CheckInRewardDay: day}, day); got != 3 {
		t.Fatalf("saved 3 => %d", got)
	}
	if got := streakDayCountForAnswerResponse(&economyWallet{CheckInStreakCount: 0, CheckInRewardDay: day}, day); got != 1 {
		t.Fatalf("zero+today => %d", got)
	}
	if got := streakDayCountForAnswerResponse(&economyWallet{CheckInStreakCount: 0, CheckInRewardDay: "2026-12-15"}, day); got != 0 {
		t.Fatalf("zero+not today => %d", got)
	}
	if got := streakDayCountForAnswerResponse(nil, day); got != 1 {
		t.Fatalf("nil => %d", got)
	}
}
