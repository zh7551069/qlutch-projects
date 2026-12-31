package knowledge

import (
	"context"
	"errors"
	"strconv"

	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

// LiveFirstOwnedPack reports whether the learner owns at least one pack for Live entry.
func (s *Service) LiveFirstOwnedPack(ctx context.Context, userID string) (bool, string, int, error) {
	if s == nil || userID == "" {
		return false, "", 0, nil
	}
	rows, err := s.store.ListPacks(ctx, userID)
	if err != nil {
		return false, "", 0, err
	}
	if len(rows) == 0 {
		return false, "", 0, nil
	}
	src, err := s.OwnedCatalogSource(ctx, userID, rows[0].ID)
	if err != nil {
		return true, rows[0].Title, 0, nil
	}
	return true, src.Title, src.CardCount, nil
}

// LiveOwnedPackMeta returns title/card count for an owned pack, or LIVE_NO_PACK.
func (s *Service) LiveOwnedPackMeta(ctx context.Context, userID, packID string) (string, int, error) {
	if s == nil || userID == "" || packID == "" {
		return "", 0, errors.New("LIVE_NO_PACK")
	}
	src, err := s.OwnedCatalogSource(ctx, userID, packID)
	if err != nil || src.PackID == "" {
		return "", 0, errors.New("LIVE_NO_PACK")
	}
	return src.Title, src.CardCount, nil
}

// AwardLiveRaceXP credits durable wallet XP for a finished Live race (P43).
// Aborted races must not call this. Each round in a room has its own dedupe key,
// so retries of one round are safe while later rounds still receive their XP.
func (s *Service) AwardLiveRaceXP(ctx context.Context, userID string, amount int, roomID string, round int) error {
	if round < 1 {
		return errors.New("live XP round must be positive")
	}
	if s == nil || userID == "" || roomID == "" || amount <= 0 {
		return nil
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	day := s.practiceDay()
	wallet, err := s.loadWallet(ctx, userID, day, identity.AccountSnapshot{})
	if err != nil {
		return err
	}
	source := "live.race_finish_xp"
	dedupe := "live:" + roomID + ":round:" + strconv.Itoa(round) + ":" + userID + ":xp"
	if pendingLedger(wallet, source, dedupe) {
		return nil
	}
	existing, err := s.store.FindLedgerByDedupe(ctx, userID, source, dedupe)
	if err != nil {
		return err
	}
	if existing != nil {
		return nil
	}
	if err := s.applyLedger(ctx, wallet, ledgerEntry{
		UserID: userID, Asset: "xp", Delta: amount, Source: source, DedupeKey: dedupe,
		RefType: "live_room", RefID: roomID,
	}); err != nil {
		return err
	}
	return s.commitEconomy(ctx, wallet, nil, day, 0, practiceQuota{}, nil, "", nil)
}
