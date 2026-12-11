package knowledge

import (
	"context"
	"net/http"
	"time"

	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

func (s *Service) focusCapFor(account identity.AccountSnapshot, wallet *economyWallet, day string) int {
	if wallet != nil && wallet.SignupDay != "" && wallet.SignupDay == day {
		return focusSignupDayDefault
	}
	// First seen day becomes signup day for this wallet.
	if wallet != nil && wallet.SignupDay == "" {
		wallet.SignupDay = day
		return focusSignupDayDefault
	}
	_ = account
	return focusDailyDefault
}

func (s *Service) loadWallet(ctx context.Context, userID, day string, account identity.AccountSnapshot) (*economyWallet, error) {
	wallet, err := s.store.GetEconomyWallet(ctx, userID)
	if err != nil {
		return nil, err
	}
	if wallet == nil {
		cap := focusSignupDayDefault
		wallet = &economyWallet{
			UserID:         userID,
			Focus:          cap,
			FocusCap:       cap,
			FocusDay:       day,
			FocusUpdatedAt: s.now(),
			SignupDay:      day,
		}
	}
	s.regenFocus(wallet, day)
	wallet.FocusCap = s.focusCapFor(account, wallet, day)
	if wallet.Focus > wallet.FocusCap {
		wallet.Focus = wallet.FocusCap
	}
	return wallet, nil
}

func (s *Service) regenFocus(wallet *economyWallet, day string) {
	if wallet == nil {
		return
	}
	now := s.now()
	if wallet.FocusDay != day {
		wallet.FocusDay = day
		wallet.FocusCap = focusDailyDefault
		if wallet.SignupDay == day {
			wallet.FocusCap = focusSignupDayDefault
		}
		wallet.Focus = wallet.FocusCap
		wallet.FocusUpdatedAt = now
		return
	}
	if wallet.Focus >= wallet.FocusCap {
		wallet.FocusUpdatedAt = now
		return
	}
	elapsed := now.Sub(wallet.FocusUpdatedAt)
	step := time.Duration(focusRegenSecondsDefault) * time.Second
	if step <= 0 || elapsed < step {
		return
	}
	gained := int(elapsed / step)
	if gained <= 0 {
		return
	}
	wallet.Focus += gained
	if wallet.Focus > wallet.FocusCap {
		wallet.Focus = wallet.FocusCap
	}
	wallet.FocusUpdatedAt = wallet.FocusUpdatedAt.Add(time.Duration(gained) * step)
}

func (s *Service) focusNextRegenAt(wallet *economyWallet) *string {
	if wallet == nil || wallet.Focus >= wallet.FocusCap {
		return nil
	}
	next := wallet.FocusUpdatedAt.Add(time.Duration(focusRegenSecondsDefault) * time.Second).UTC().Format(time.RFC3339)
	return &next
}

func (s *Service) applyLedger(ctx context.Context, wallet *economyWallet, entry ledgerEntry) error {
	if wallet == nil {
		return nil
	}
	existing, err := s.store.FindLedgerByDedupe(ctx, wallet.UserID, entry.Source, entry.DedupeKey)
	if err != nil {
		return err
	}
	if existing != nil {
		return nil
	}
	switch entry.Asset {
	case "xp":
		if entry.Delta < 0 {
			entry.Delta = 0
		}
		wallet.XPTotal += entry.Delta
		entry.BalanceAfter = wallet.XPTotal
	case "coins":
		wallet.Coins += entry.Delta
		if wallet.Coins < 0 {
			wallet.Coins = 0
		}
		entry.BalanceAfter = wallet.Coins
	case "focus":
		wallet.Focus += entry.Delta
		if wallet.Focus < 0 {
			wallet.Focus = 0
		}
		entry.BalanceAfter = wallet.Focus
	case "blue_heart":
		wallet.BlueHearts += entry.Delta
		if wallet.BlueHearts < 0 {
			wallet.BlueHearts = 0
		}
		entry.BalanceAfter = wallet.BlueHearts
	case "hint_inventory":
		wallet.HintInventory += entry.Delta
		if wallet.HintInventory < 0 {
			wallet.HintInventory = 0
		}
		entry.BalanceAfter = wallet.HintInventory
	case "yellow_heart":
		entry.BalanceAfter = entry.Delta
	default:
		entry.BalanceAfter = 0
	}
	if entry.EntryID == "" {
		entry.EntryID = newID("led_")
	}
	if entry.CreatedAt.IsZero() {
		entry.CreatedAt = s.now()
	}
	return s.store.SaveLedgerEntry(ctx, entry)
}

func (s *Service) GetWallet(ctx context.Context, accessToken string) Result {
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
	if err := s.store.SaveEconomyWallet(ctx, *wallet); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.marshal(http.StatusOK, map[string]any{
		"coins":                wallet.Coins,
		"xp_total":             wallet.XPTotal,
		"focus_remaining":      wallet.Focus,
		"focus_daily_cap":      wallet.FocusCap,
		"focus_next_regen_at":  s.focusNextRegenAt(wallet),
		"blue_heart_inventory": wallet.BlueHearts,
		"hint_inventory":       wallet.HintInventory,
		"account":              accountOf(account),
		"next_step":            account.NextStep,
	})
}

func (s *Service) ShopStub(ctx context.Context, accessToken string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	if _, err := canonicalJSON(raw); err != nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	_ = account
	return Result{Err: codeErr("FEATURE_NOT_STARTED")}
}
