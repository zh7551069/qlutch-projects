package knowledge

import (
	"context"
	"encoding/json"
	"net/http"
	"strings"
	"time"

)

// GetStreak returns the read-only streak payload for the reminder page and calendar sheet.
// Optional query: month=YYYY-MM (defaults to current UTC month), round_id=... for pending upgrade match.
func (s *Service) GetStreak(ctx context.Context, accessToken string, month, roundID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	day := s.practiceDay()
	wallet, err := s.loadWallet(ctx, account.UserID, day, account)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	settleMissedStreakDays(wallet, day)
	if err := s.store.SaveEconomyWallet(ctx, *wallet); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if month == "" {
		month = day[:7]
	}
	monthOnly, err := monthDaysUTC(month)
	if err != nil {
		return Result{Err: codeErr("INVALID_ARGUMENT")}
	}
	days := monthOnly
	// Prepend leading previous-month pad days (Sunday-start) with actual wallet state.
	if len(monthOnly) > 0 {
		first, perr := time.ParseInLocation("2006-01-02", monthOnly[0], time.UTC)
		if perr == nil {
			pad := int(first.Weekday())
			padded := make([]string, 0, len(monthOnly)+pad)
			for i := pad; i > 0; i-- {
				padded = append(padded, first.AddDate(0, 0, -i).Format("2006-01-02"))
			}
			padded = append(padded, monthOnly...)
			days = padded
		}
	}
	outDays := make([]map[string]any, 0, len(days))
	for _, d := range days {
		rec, ok := wallet.DailyStreak[d]
		kind := streakKindNone
		tier := ""
		q := 0
		if ok {
			kind = rec.Kind
			if kind == "" {
				kind = streakKindNone
			}
			tier = rec.Tier
			q = rec.Questions
		}
		// Days before feature / without record: none (grey number). Do not invent fire/ice.
		item := map[string]any{
			"day":       d,
			"kind":      kind,
			"tier":      tier,
			"questions": q,
		}
		outDays = append(outDays, item)
	}

	pendingTier := wallet.PendingUpgradeTier
	pendingRound := wallet.PendingUpgradeRoundID
	if roundID != "" && pendingRound != "" && pendingRound != roundID {
		pendingTier = ""
	}

	questionsToday := 0
	tierToday := ""
	if wallet.QuestionsDay == day {
		questionsToday = wallet.QuestionsToday
		tierToday = wallet.StreakTier
	}
	nextTier, nextMin := nextStreakTier(tierToday)
	toNext := 0
	progress := 0.0
	showCard := questionsToday >= 2
	if showCard {
		toNext = questionsToNextTier(tierToday, questionsToday)
		progress = upgradeProgress(tierToday, questionsToday)
	}

	upgradeCard := map[string]any{
		"visible":         showCard,
		"current_tier":    tierToday,
		"next_tier":       nextTier,
		"next_tier_min":   nextMin,
		"questions_today": questionsToday,
		"questions_to_next": toNext,
		"progress":        progress,
		"is_max":          tierToday == "onyx",
	}

	resp := map[string]any{
		"practice_day":              day,
		"streak_count":              displayStreakCount(wallet),
		"current_tier":              tierToday,
		"questions_today":           questionsToday,
		"freeze_inventory":          wallet.FreezeInventory,
		"repair_inventory":          wallet.RepairInventory,
		"pending_upgrade_tier":      pendingTier,
		"pending_upgrade_round_id":  pendingRound,
		"streak_broken_pending":     wallet.StreakBrokenPending,
		"month":                     month,
		"days":                      outDays,
		"upgrade_card":              upgradeCard,
		"account":                   accountOf(account),
		"next_step":                 account.NextStep,
	}
	return s.marshal(http.StatusOK, resp)
}

// AckStreakUpgrade clears the pending upgrade after the reminder page has been shown.
func (s *Service) AckStreakUpgrade(ctx context.Context, accessToken string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	var body struct {
		RoundID string `json:"round_id"`
	}
	if len(raw) > 0 {
		_ = json.Unmarshal(raw, &body)
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	day := s.practiceDay()
	wallet, err := s.loadWallet(ctx, account.UserID, day, account)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	ackPendingUpgrade(wallet, body.RoundID)
	if err := s.store.SaveEconomyWallet(ctx, *wallet); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.marshal(http.StatusOK, map[string]any{
		"ok": true,
		"pending_upgrade_tier": wallet.PendingUpgradeTier,
		"account": accountOf(account),
		"next_step": account.NextStep,
	})
}

// UseStreakRepair applies a repair item to a missed day.
func (s *Service) UseStreakRepair(ctx context.Context, accessToken string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	var body struct {
		Day string `json:"day"`
	}
	if err := json.Unmarshal(raw, &body); err != nil || strings.TrimSpace(body.Day) == "" {
		return Result{Err: codeErr("INVALID_ARGUMENT")}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	today := s.practiceDay()
	wallet, err := s.loadWallet(ctx, account.UserID, today, account)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	ok, reason := applyStreakRepair(wallet, body.Day, today)
	if !ok {
		if reason == "no_inventory" {
			return Result{Err: codeErr("STREAK_REPAIR_EMPTY")}
		}
		return Result{Err: codeErr("INVALID_ARGUMENT")}
	}
	if err := s.store.SaveEconomyWallet(ctx, *wallet); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	month := body.Day
	if len(month) >= 7 {
		month = month[:7]
	}
	return s.marshal(http.StatusOK, map[string]any{
		"ok": true,
		"day": body.Day,
		"repair_inventory": wallet.RepairInventory,
		"streak_count": displayStreakCount(wallet),
		"freeze_inventory": wallet.FreezeInventory,
		"account": accountOf(account),
		"next_step": account.NextStep,
	})
}
