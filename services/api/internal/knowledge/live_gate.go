package knowledge

import (
	"context"
	"errors"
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
