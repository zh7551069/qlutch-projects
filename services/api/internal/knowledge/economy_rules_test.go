package knowledge

import (
	"context"
	"testing"
	"time"
)

func TestRegenFocusPausesWhileBlueHeartsAreInControl(t *testing.T) {
	start := time.Date(2026, 12, 18, 8, 0, 0, 0, time.UTC)
	now := start
	s := &Service{now: func() time.Time { return now }}
	wallet := &economyWallet{
		Focus: 0, FocusCap: 10, FocusDay: "2026-12-18",
		FocusUpdatedAt: start.Add(-30 * time.Minute),
		BlueHearts:     2, BlueRegenPaused: true, SignupDay: "2026-12-01",
	}
	s.regenFocus(wallet, "2026-12-18")
	if wallet.Focus != 0 {
		t.Fatalf("paused regen granted %d", wallet.Focus)
	}
	now = start.Add(24 * time.Hour)
	s.regenFocus(wallet, "2026-12-19")
	if wallet.Focus != 0 || wallet.FocusCap != focusDailyDefault {
		t.Fatalf("day change during pause = %+v", wallet)
	}
	wallet.BlueHearts = 0
	s.endBluePause(wallet, "2026-12-19")
	s.regenFocus(wallet, "2026-12-19")
	if wallet.Focus != 0 || wallet.BlueRegenPaused {
		t.Fatalf("pause end granted early = %+v", wallet)
	}
	now = now.Add(time.Duration(focusRegenSecondsDefault) * time.Second)
	s.regenFocus(wallet, "2026-12-19")
	if wallet.Focus != 1 {
		t.Fatalf("regen after pause = %d", wallet.Focus)
	}
}

func TestRegenFocusContinuesWhenBlueHeartsWereBoughtAfterExhaustion(t *testing.T) {
	start := time.Date(2026, 12, 18, 8, 0, 0, 0, time.UTC)
	s := &Service{now: func() time.Time { return start }}
	wallet := &economyWallet{
		Focus: 0, FocusCap: 10, FocusDay: "2026-12-18",
		FocusUpdatedAt: start.Add(-20 * time.Minute),
		BlueHearts:     5, BlueRegenPaused: false,
	}
	s.regenFocus(wallet, "2026-12-18")
	if wallet.Focus != 2 {
		t.Fatalf("post-exhaust blue hearts must not pause regen, focus=%d", wallet.Focus)
	}
	if s.focusNextRegenAt(wallet) == nil {
		t.Fatal("regen time should be visible when not paused")
	}
	wallet.BlueRegenPaused = true
	wallet.BlueHearts = 1
	wallet.Focus = 0
	if s.focusNextRegenAt(wallet) != nil {
		t.Fatal("paused regen must not advertise a next heart")
	}
}

func TestCommitEconomyRollsMemoryBackWhenSessionIsMissing(t *testing.T) {
	store := newMemoryStore()
	wallet := economyWallet{UserID: "usr", Coins: 3, Version: 0}
	session := &practiceSession{ID: "missing", UserID: "usr"}
	if _, err := store.CommitEconomy(context.Background(), wallet, []ledgerEntry{{
		EntryID: "led", UserID: "usr", Asset: "coins", Delta: 1, Source: "quiz.first_correct_coins", DedupeKey: "k",
	}}, session, "2026-12-18", 5, practiceQuota{}, nil, "", nil); err == nil {
		t.Fatal("missing session should fail")
	}
	got, err := store.GetEconomyWallet(context.Background(), "usr")
	if err != nil {
		t.Fatal(err)
	}
	if got != nil {
		t.Fatalf("wallet saved on failed commit: %+v", got)
	}
	entry, err := store.FindLedgerByDedupe(context.Background(), "usr", "quiz.first_correct_coins", "k")
	if err != nil || entry != nil {
		t.Fatalf("ledger saved on failed commit: %v %+v", err, entry)
	}
}

func TestCommitEconomyRejectsStaleWalletVersion(t *testing.T) {
	store := newMemoryStore()
	store.psessions["psn"] = &practiceSession{ID: "psn", UserID: "usr", Hints: map[string]string{}, Solutions: map[string]string{}}
	wallet := economyWallet{UserID: "usr", Coins: 1}
	session := &practiceSession{ID: "psn", UserID: "usr", Hints: map[string]string{}, Solutions: map[string]string{}}
	version, err := store.CommitEconomy(context.Background(), wallet, nil, session, "2026-12-18", 5, practiceQuota{}, nil, "", nil)
	if err != nil || version != 1 {
		t.Fatalf("first commit = %d %v", version, err)
	}
	stale := wallet
	stale.Coins = 9
	if _, err := store.CommitEconomy(context.Background(), stale, nil, session, "2026-12-18", 5, practiceQuota{}, nil, "", nil); err != errConflict {
		t.Fatalf("stale write = %v", err)
	}
	got, err := store.GetEconomyWallet(context.Background(), "usr")
	if err != nil || got == nil || got.Coins != 1 || got.Version != 1 {
		t.Fatalf("wallet changed = %+v %v", got, err)
	}
}
