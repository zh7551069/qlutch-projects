package live

import (
	"math"
	"sort"
	"time"
)

func xpForCorrect(elapsed time.Duration) int {
	ms := elapsed.Milliseconds()
	if ms < 0 {
		ms = 0
	}
	if ms <= 5000 {
		return 40
	}
	if ms <= 10000 {
		return 30
	}
	if ms <= 30000 {
		return 20
	}
	return 0
}

func clampBet(amount int) int {
	if amount < 10 {
		amount = 10
	}
	if amount > 100 {
		amount = 100
	}
	return (amount / 10) * 10
}

func clampQuestions(n int) int {
	if n < 5 {
		return 5
	}
	if n > 20 {
		return 20
	}
	return n
}

func sortLeaders(rows []LeaderRow, joinIndex map[string]int, totalTime map[string]int64) {
	sort.SliceStable(rows, func(i, j int) bool {
		if rows[i].RaceXP != rows[j].RaceXP {
			return rows[i].RaceXP > rows[j].RaceXP
		}
		ti, tj := totalTime[rows[i].UserID], totalTime[rows[j].UserID]
		if ti != tj {
			return ti < tj
		}
		return joinIndex[rows[i].UserID] < joinIndex[rows[j].UserID]
	})
	for i := range rows {
		rows[i].Rank = i + 1
	}
}

func roundPercent(correct, total int) int {
	if total <= 0 {
		return 0
	}
	return int(math.Round(float64(correct) * 100 / float64(total)))
}

// powerAfterReveal reports whether a power-up should appear after revealing question index (0-based),
// before moving to the next question. Bet takes the last-question-before slot instead.
func powerAfterReveal(qIndex, total int, skip bool) bool {
	if skip || total <= 0 {
		return false
	}
	// After questions 2,4,6... i.e. after indices 1,3,5...
	if (qIndex+1)%2 != 0 {
		return false
	}
	// If this interval is exactly before the last question, bet wins.
	nextIndex := qIndex + 1
	if nextIndex == total-1 {
		return false
	}
	if nextIndex >= total {
		return false
	}
	return true
}

func betBeforeLast(qIndex, total int, skip bool) bool {
	if skip || total <= 0 {
		return false
	}
	// After reveal of the second-to-last question (index total-2), before last question.
	return qIndex == total-2
}
