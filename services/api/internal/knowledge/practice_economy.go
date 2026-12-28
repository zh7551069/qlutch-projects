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

func applyFocusDay(wallet *economyWallet, day string, refill bool, now time.Time) {
	wallet.FocusDay = day
	wallet.FocusCap = focusDailyDefault
	if wallet.SignupDay == day {
		wallet.FocusCap = focusSignupDayDefault
	}
	if refill {
		wallet.Focus = wallet.FocusCap
		wallet.FocusUpdatedAt = now
	}
}

func (s *Service) regenFocus(wallet *economyWallet, day string) {
	if wallet == nil {
		return
	}
	now := s.now()
	if wallet.BlueRegenPaused && wallet.BlueHearts > 0 {
		if wallet.FocusDay != day {
			applyFocusDay(wallet, day, false, now)
		}
		wallet.Focus = 0
		return
	}
	if wallet.BlueRegenPaused {
		wallet.BlueRegenPaused = false
		wallet.Focus = 0
		if wallet.FocusDay != day {
			applyFocusDay(wallet, day, false, now)
		}
		wallet.FocusUpdatedAt = now
		return
	}
	if wallet.FocusDay != day {
		applyFocusDay(wallet, day, true, now)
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

// endBluePause starts the 10-minute regen clock from focus 0. Elapsed pause time is not converted into hearts.
func (s *Service) endBluePause(wallet *economyWallet, day string) {
	if wallet == nil {
		return
	}
	now := s.now()
	wallet.BlueRegenPaused = false
	wallet.Focus = 0
	if wallet.FocusDay != day {
		applyFocusDay(wallet, day, false, now)
	}
	wallet.FocusUpdatedAt = now
}

func (s *Service) focusNextRegenAt(wallet *economyWallet) *string {
	if wallet == nil || wallet.Focus >= wallet.FocusCap {
		return nil
	}
	if wallet.BlueRegenPaused && wallet.BlueHearts > 0 {
		return nil
	}
	next := wallet.FocusUpdatedAt.Add(time.Duration(focusRegenSecondsDefault) * time.Second).UTC().Format(time.RFC3339)
	return &next
}

func pendingLedger(wallet *economyWallet, source, dedupeKey string) bool {
	if wallet == nil {
		return false
	}
	for _, entry := range wallet.Pending {
		if entry.Source == source && entry.DedupeKey == dedupeKey {
			return true
		}
	}
	return false
}

func (s *Service) applyLedger(ctx context.Context, wallet *economyWallet, entry ledgerEntry) error {
	if wallet == nil {
		return nil
	}
	if pendingLedger(wallet, entry.Source, entry.DedupeKey) {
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
	entry.UserID = wallet.UserID
	wallet.Pending = append(wallet.Pending, entry)
	return nil
}

func prepareWalletWrite(stored *economyWallet, incoming economyWallet) (economyWallet, error) {
	storedVersion := 0
	if stored != nil {
		storedVersion = stored.Version
	}
	if incoming.Version != storedVersion {
		return economyWallet{}, errConflict
	}
	incoming.Version = storedVersion + 1
	incoming.Pending = nil
	return incoming, nil
}

func (s *Service) commitEconomy(ctx context.Context, wallet *economyWallet, session *practiceSession, day string, limit int, delta practiceQuota, focusEnds *time.Time, crystal string, idem *practiceIdem) error {
	if wallet == nil {
		return nil
	}
	entries := append([]ledgerEntry(nil), wallet.Pending...)
	wallet.Pending = nil
	version, err := s.store.CommitEconomy(ctx, *wallet, entries, session, day, limit, delta, focusEnds, crystal, idem)
	if err != nil {
		wallet.Pending = entries
		return err
	}
	wallet.Version = version
	return nil
}

func (s *Service) adjustEconomyCoins(ctx context.Context, userID string, delta int, source, dedupeKey string) (int, error) {
	if userID == "" || source == "" || dedupeKey == "" {
		return 0, errConflict
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	day := s.practiceDay()
	wallet, err := s.loadWallet(ctx, userID, day, identity.AccountSnapshot{})
	if err != nil {
		return 0, err
	}
	if pendingLedger(wallet, source, dedupeKey) {
		return wallet.Coins, nil
	}
	existing, err := s.store.FindLedgerByDedupe(ctx, userID, source, dedupeKey)
	if err != nil {
		return 0, err
	}
	if existing != nil {
		return wallet.Coins, nil
	}
	if delta < 0 && wallet.Coins < -delta {
		return wallet.Coins, ErrInsufficientCoins
	}
	if delta != 0 {
		if err := s.applyLedger(ctx, wallet, ledgerEntry{
			UserID: userID, Asset: "coins", Delta: delta, Source: source, DedupeKey: dedupeKey,
		}); err != nil {
			return 0, err
		}
	}
	if err := s.commitEconomy(ctx, wallet, nil, day, 0, practiceQuota{}, nil, "", nil); err != nil {
		return 0, err
	}
	return wallet.Coins, nil
}

// LearnerWalletCoins returns the economy wallet coin balance for a learner.
// Home uses the same wallet as GET /v1/economy/wallet and the shop snapshot.
func (s *Service) LearnerWalletCoins(ctx context.Context, userID string) (int, error) {
	s.mu.Lock()
	defer s.mu.Unlock()
	day := s.practiceDay()
	wallet, err := s.loadWallet(ctx, userID, day, identity.AccountSnapshot{})
	if err != nil {
		return 0, err
	}
	return wallet.Coins, nil
}

// SpendEconomyCoins deducts coins from the economy wallet. A repeat of dedupeKey does not deduct again.
func (s *Service) SpendEconomyCoins(ctx context.Context, userID string, amount int, source, dedupeKey string) (int, error) {
	if amount < 0 {
		return 0, errConflict
	}
	return s.adjustEconomyCoins(ctx, userID, -amount, source, dedupeKey)
}

// GrantEconomyCoins adds coins on the economy wallet. A repeat of dedupeKey does not grant again.
func (s *Service) GrantEconomyCoins(ctx context.Context, userID string, amount int, source, dedupeKey string) (int, error) {
	if amount < 0 {
		return 0, errConflict
	}
	return s.adjustEconomyCoins(ctx, userID, amount, source, dedupeKey)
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
	resp := map[string]any{
		"coins":                wallet.Coins,
		"xp_total":             wallet.XPTotal,
		"focus_remaining":      wallet.Focus,
		"focus_daily_cap":      wallet.FocusCap,
		"focus_next_regen_at":  s.focusNextRegenAt(wallet),
		"blue_heart_inventory": wallet.BlueHearts,
		"hint_inventory":       wallet.HintInventory,
		"account":              accountOf(account),
		"next_step":            account.NextStep,
		"catch_egg_state":      wallet.CatchEggState,
		"catch_egg_rarity":     wallet.CatchEggRarity,
		"catch_egg_progress":   wallet.CatchEggProgress,
		"catch_egg_need":       wallet.CatchEggNeed,
	}
	return s.marshal(http.StatusOK, resp)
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
