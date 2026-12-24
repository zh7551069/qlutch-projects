package knowledge

import "time"

// previousPracticeDay returns the UTC calendar day before day (YYYY-MM-DD).
func previousPracticeDay(day string) (string, error) {
	t, err := time.ParseInLocation("2006-01-02", day, time.UTC)
	if err != nil {
		return "", err
	}
	return t.AddDate(0, 0, -1).Format("2006-01-02"), nil
}

// nextCheckInStreakCount updates continuous check-in days when today's check-in is first written.
// prevRewardDay is the wallet's check_in_reward_day BEFORE assigning today.
// current is the wallet's check_in_streak_count (0 when the JSON field is missing).
func nextCheckInStreakCount(prevRewardDay, today string, current int) int {
	yesterday, err := previousPracticeDay(today)
	continues := err == nil && prevRewardDay != "" && prevRewardDay == yesterday
	if current <= 0 {
		if continues {
			return 2
		}
		return 1
	}
	if continues {
		return current + 1
	}
	return 1
}

// streakTierName is the Gizmo daily question-count ladder. Empty means the day has not reached basic.
func streakTierName(count int) string {
	switch {
	case count >= 250:
		return "onyx"
	case count >= 125:
		return "diamond"
	case count >= 75:
		return "pearl"
	case count >= 50:
		return "amethyst"
	case count >= 40:
		return "emerald"
	case count >= 30:
		return "ruby"
	case count >= 20:
		return "sapphire"
	case count >= 10:
		return "gold"
	case count >= 2:
		return "basic"
	default:
		return ""
	}
}

// noteQuestionForStreak counts one answered question (correct, wrong, or reveal).
// The streak day is earned when today's count first reaches 2.
func noteQuestionForStreak(wallet *economyWallet, day string) bool {
	if wallet == nil {
		return false
	}
	if wallet.QuestionsDay != day {
		wallet.QuestionsDay = day
		wallet.QuestionsToday = 0
		wallet.StreakTier = ""
	}
	wallet.QuestionsToday++
	tier := streakTierName(wallet.QuestionsToday)
	crossedBasic := wallet.StreakTier == "" && tier != ""
	if tier != "" {
		wallet.StreakTier = tier
	}
	if !crossedBasic || wallet.CheckInRewardDay == day {
		return false
	}
	prev := wallet.CheckInRewardDay
	wallet.CheckInStreakCount = nextCheckInStreakCount(prev, day, wallet.CheckInStreakCount)
	wallet.CheckInRewardDay = day
	return true
}

// streakDayCountForAnswerResponse is the top-level streak_day_count when check_in or a combo tier card.
// If the saved count is still 0 but today's check-in day is already written, return 1 (chick).
func streakDayCountForAnswerResponse(wallet *economyWallet, day string) int {
	if wallet == nil {
		return 1
	}
	if wallet.CheckInStreakCount > 0 {
		return wallet.CheckInStreakCount
	}
	if wallet.CheckInRewardDay == day {
		return 1
	}
	return wallet.CheckInStreakCount
}
