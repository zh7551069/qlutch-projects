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

// streakDayCountForAnswerResponse is the top-level streak_day_count when check_in or combo_hit_3.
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
