package knowledge

import (
	"sort"
	"time"
)

const (
	streakKindNone   = "none"
	streakKindStreak = "streak"
	streakKindFreeze = "freeze"
	streakKindRepair = "repair"
)

// streakTierLadder is ascending min-question thresholds (Gizmo).
var streakTierLadder = []struct {
	Name string
	Min  int
}{
	{"basic", 2},
	{"gold", 10},
	{"sapphire", 20},
	{"ruby", 30},
	{"emerald", 40},
	{"amethyst", 50},
	{"pearl", 75},
	{"diamond", 125},
	{"onyx", 250},
}

// previousPracticeDay returns the UTC calendar day before day (YYYY-MM-DD).
func previousPracticeDay(day string) (string, error) {
	t, err := time.ParseInLocation("2006-01-02", day, time.UTC)
	if err != nil {
		return "", err
	}
	return t.AddDate(0, 0, -1).Format("2006-01-02"), nil
}

func nextPracticeDay(day string) (string, error) {
	t, err := time.ParseInLocation("2006-01-02", day, time.UTC)
	if err != nil {
		return "", err
	}
	return t.AddDate(0, 0, 1).Format("2006-01-02"), nil
}

// lastContinuousStreakDay is the latest day that still counts toward the current streak
// (streak / freeze / repair). Empty when none. When DailyStreak is empty, falls back to CheckInRewardDay.
func lastContinuousStreakDay(wallet *economyWallet) string {
	if wallet == nil {
		return ""
	}
	if len(wallet.DailyStreak) == 0 {
		return wallet.CheckInRewardDay
	}
	days := make([]string, 0, len(wallet.DailyStreak))
	for d, rec := range wallet.DailyStreak {
		if rec.Kind == streakKindStreak || rec.Kind == streakKindFreeze || rec.Kind == streakKindRepair {
			days = append(days, d)
		}
	}
	if len(days) == 0 {
		return wallet.CheckInRewardDay
	}
	sort.Strings(days)
	return days[len(days)-1]
}

func nextCheckInStreakCount(prevContinuousDay, today string, current int) int {
	yesterday, err := previousPracticeDay(today)
	continues := err == nil && prevContinuousDay != "" && prevContinuousDay == yesterday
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
	name := ""
	for _, t := range streakTierLadder {
		if count >= t.Min {
			name = t.Name
		}
	}
	return name
}

func streakTierIndex(name string) int {
	if name == "" {
		return -1
	}
	for i, t := range streakTierLadder {
		if t.Name == name {
			return i
		}
	}
	return -1
}

func streakTierMin(name string) int {
	for _, t := range streakTierLadder {
		if t.Name == name {
			return t.Min
		}
	}
	return 0
}

func nextStreakTier(name string) (next string, min int) {
	idx := streakTierIndex(name)
	if idx < 0 {
		if len(streakTierLadder) == 0 {
			return "", 0
		}
		return streakTierLadder[0].Name, streakTierLadder[0].Min
	}
	if idx+1 >= len(streakTierLadder) {
		return "", 0
	}
	t := streakTierLadder[idx+1]
	return t.Name, t.Min
}

func ensureDailyStreakMap(wallet *economyWallet) {
	if wallet.DailyStreak == nil {
		wallet.DailyStreak = map[string]streakDayRecord{}
	}
}

func upsertStreakDay(wallet *economyWallet, day string, questions int, tier, kind string) {
	ensureDailyStreakMap(wallet)
	wallet.DailyStreak[day] = streakDayRecord{
		Questions: questions,
		Tier:      tier,
		Kind:      kind,
	}
}

func recordPendingUpgrade(wallet *economyWallet, prevTier, newTier, roundID string) {
	if newTier == "" || streakTierIndex(newTier) <= streakTierIndex(prevTier) {
		return
	}
	if wallet.PendingUpgradeRoundID != "" && wallet.PendingUpgradeRoundID != roundID {
		// Different round: replace with this round's upgrade.
		wallet.PendingUpgradeTier = newTier
		wallet.PendingUpgradeRoundID = roundID
		return
	}
	wallet.PendingUpgradeRoundID = roundID
	if streakTierIndex(newTier) > streakTierIndex(wallet.PendingUpgradeTier) {
		wallet.PendingUpgradeTier = newTier
	}
}

func maybeGrantFreezeOnStreakStart(wallet *economyWallet, restarting bool) {
	if !wallet.EverStartedStreak {
		wallet.FreezeInventory++
		wallet.EverStartedStreak = true
		wallet.StreakBrokenPending = false
		return
	}
	if restarting {
		wallet.FreezeInventory++
		wallet.StreakBrokenPending = false
	}
}

// settleMissedStreakDays applies freeze or break for each UTC day after the last continuous
// streak day up to (but not including) today. Call before reading streak or noting a question.
func settleMissedStreakDays(wallet *economyWallet, today string) {
	if wallet == nil || today == "" {
		return
	}
	last := lastContinuousStreakDay(wallet)
	if last == "" {
		wallet.StreakSettledThrough = today
		return
	}
	start, err := nextPracticeDay(last)
	if err != nil {
		return
	}
	// Also resume from prior settlement cursor when it is after last.
	if wallet.StreakSettledThrough != "" && wallet.StreakSettledThrough > start {
		n, err2 := nextPracticeDay(wallet.StreakSettledThrough)
		if err2 == nil {
			start = n
		}
	}
	for d := start; d < today; {
		rec, ok := wallet.DailyStreak[d]
		if ok && (rec.Kind == streakKindStreak || rec.Kind == streakKindFreeze || rec.Kind == streakKindRepair) {
			// Already continuous; advance.
		} else if wallet.FreezeInventory > 0 {
			wallet.FreezeInventory--
			upsertStreakDay(wallet, d, 0, "", streakKindFreeze)
			wallet.CheckInStreakCount++
			wallet.CheckInRewardDay = d
		} else {
			// Break: do not zero CheckInStreakCount (title keeps pre-break days until restart).
			wallet.StreakBrokenPending = true
			ensureDailyStreakMap(wallet)
			if !ok {
				wallet.DailyStreak[d] = streakDayRecord{Kind: streakKindNone}
			}
			// Stop auto-freeze; remaining gap days stay none until repair/restart.
			wallet.StreakSettledThrough = today
			return
		}
		wallet.StreakSettledThrough = d
		n, err := nextPracticeDay(d)
		if err != nil {
			return
		}
		d = n
	}
	wallet.StreakSettledThrough = today
}

// noteQuestionForStreak counts one answered question (correct, wrong, or reveal).
// The streak day is earned when today's count first reaches 2.
// roundID is the practice session id or step-course id; used for the reminder pending upgrade.
func noteQuestionForStreak(wallet *economyWallet, day, roundID string) bool {
	if wallet == nil {
		return false
	}
	settleMissedStreakDays(wallet, day)
	if wallet.QuestionsDay != day {
		wallet.QuestionsDay = day
		wallet.QuestionsToday = 0
		wallet.StreakTier = ""
	}
	prevTier := wallet.StreakTier
	wallet.QuestionsToday++
	tier := streakTierName(wallet.QuestionsToday)
	crossedBasic := prevTier == "" && tier != ""
	upgraded := streakTierIndex(tier) > streakTierIndex(prevTier)
	if tier != "" {
		wallet.StreakTier = tier
	}
	if upgraded {
		recordPendingUpgrade(wallet, prevTier, tier, roundID)
	}
	// Always refresh today's daily record questions/tier when we have activity.
	kind := streakKindNone
	if existing, ok := wallet.DailyStreak[day]; ok {
		kind = existing.Kind
	}
	if tier != "" {
		if kind == streakKindNone || kind == "" {
			kind = streakKindStreak
		}
	}
	upsertStreakDay(wallet, day, wallet.QuestionsToday, tier, kind)

	if !crossedBasic || wallet.CheckInRewardDay == day {
		// crossedBasic false, or already earned today: still may have upgraded mid-day.
		return false
	}

	prevContinuous := lastContinuousStreakDay(wallet)
	if prevContinuous == day {
		y, err := previousPracticeDay(day)
		if err == nil {
			if rec, ok := wallet.DailyStreak[y]; ok && (rec.Kind == streakKindStreak || rec.Kind == streakKindFreeze || rec.Kind == streakKindRepair) {
				prevContinuous = y
			} else if wallet.CheckInRewardDay != "" && wallet.CheckInRewardDay != day {
				prevContinuous = wallet.CheckInRewardDay
			} else {
				prevContinuous = ""
			}
		}
	}
	yest, yerr := previousPracticeDay(day)
	continues := yerr == nil && prevContinuous != "" && prevContinuous == yest
	restarting := wallet.StreakBrokenPending || (wallet.EverStartedStreak && !continues)
	_ = continues

	wallet.CheckInStreakCount = nextCheckInStreakCount(prevContinuous, day, wallet.CheckInStreakCount)
	wallet.CheckInRewardDay = day
	upsertStreakDay(wallet, day, wallet.QuestionsToday, tier, streakKindStreak)
	maybeGrantFreezeOnStreakStart(wallet, restarting)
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

func questionsToNextTier(tier string, questionsToday int) int {
	next, min := nextStreakTier(tier)
	if next == "" {
		return 0
	}
	if questionsToday >= min {
		return 0
	}
	return min - questionsToday
}

func upgradeProgress(tier string, questionsToday int) float64 {
	// Progress = today's question count / next-tier threshold (not gap within the tier band).
	nextMin := 0
	if tier == "" {
		nextMin = streakTierMin("basic")
	} else {
		next, min := nextStreakTier(tier)
		if next == "" {
			return 1
		}
		nextMin = min
	}
	if nextMin <= 0 {
		return 0
	}
	p := float64(questionsToday) / float64(nextMin)
	if p > 1 {
		return 1
	}
	if p < 0 {
		return 0
	}
	return p
}

// recountCheckInStreakCount walks the latest contiguous streak/freeze/repair segment
// ending at lastContinuousStreakDay and sets CheckInStreakCount to that length.
// Freeze and repair days each count as 1.
func recountCheckInStreakCount(wallet *economyWallet) {
	if wallet == nil {
		return
	}
	last := lastContinuousStreakDay(wallet)
	if last == "" {
		return
	}
	count := 0
	d := last
	for {
		rec, ok := wallet.DailyStreak[d]
		if !ok || (rec.Kind != streakKindStreak && rec.Kind != streakKindFreeze && rec.Kind != streakKindRepair) {
			break
		}
		count++
		prev, err := previousPracticeDay(d)
		if err != nil {
			break
		}
		d = prev
	}
	if count > 0 {
		wallet.CheckInStreakCount = count
		wallet.CheckInRewardDay = last
	}
}

// displayStreakCount is the title number: current streak days, keeping the pre-break
// count while broken and not yet restarted.
func displayStreakCount(wallet *economyWallet) int {
	if wallet == nil {
		return 0
	}
	return wallet.CheckInStreakCount
}

func ackPendingUpgrade(wallet *economyWallet, roundID string) {
	if wallet == nil {
		return
	}
	if roundID != "" && wallet.PendingUpgradeRoundID != "" && wallet.PendingUpgradeRoundID != roundID {
		return
	}
	wallet.PendingUpgradeTier = ""
	wallet.PendingUpgradeRoundID = ""
}

// applyStreakRepair marks a missed day as repaired and reconnects the streak when inventory allows.
// Returns ok=false with reason "no_inventory" or "invalid_day".
func applyStreakRepair(wallet *economyWallet, day, today string) (ok bool, reason string) {
	if wallet == nil || day == "" || day >= today {
		return false, "invalid_day"
	}
	settleMissedStreakDays(wallet, today)
	if wallet.RepairInventory <= 0 {
		return false, "no_inventory"
	}
	ensureDailyStreakMap(wallet)
	rec, okRec := wallet.DailyStreak[day]
	if okRec && (rec.Kind == streakKindStreak || rec.Kind == streakKindFreeze || rec.Kind == streakKindRepair) {
		return false, "invalid_day"
	}
	wallet.RepairInventory--
	tier := rec.Tier
	q := rec.Questions
	upsertStreakDay(wallet, day, q, tier, streakKindRepair)
	// Reconnect: recount title days from the reconnected contiguous segment.
	recountCheckInStreakCount(wallet)
	wallet.StreakBrokenPending = false
	return true, ""
}

func monthDaysUTC(month string) (days []string, err error) {
	t, err := time.ParseInLocation("2006-01", month, time.UTC)
	if err != nil {
		return nil, err
	}
	next := t.AddDate(0, 1, 0)
	for d := t; d.Before(next); d = d.AddDate(0, 0, 1) {
		days = append(days, d.Format("2006-01-02"))
	}
	return days, nil
}
