package knowledge

import (
	"context"
	"errors"
	"time"
)

// IsNotFound reports a missing pack. Callers must not treat another learner's pack as forbidden.
func IsNotFound(err error) bool {
	return errors.Is(err, errNotFound)
}

// CatalogSource is the owned-pack row the catalog can project.
// CardCount is the sum of stored practice card counts.
// ExamPointCount is the number of map nodes whose kind is point.
type CatalogSource struct {
	PackID         string
	Title          string
	CardCount      int
	ExamPointCount int
	CreatedAt      time.Time
}

// ListCatalogSources returns the learner's packs in stable id order.
func (s *Service) ListCatalogSources(ctx context.Context, userID string) ([]CatalogSource, error) {
	if s == nil || userID == "" {
		return nil, errNotFound
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	rows, err := s.store.ListPacks(ctx, userID)
	if err != nil {
		return nil, err
	}
	out := make([]CatalogSource, 0, len(rows))
	for _, row := range rows {
		item, err := s.catalogSourceLocked(ctx, row.ID)
		if err != nil {
			return nil, err
		}
		out = append(out, item)
	}
	return out, nil
}

// OwnedCatalogSource returns one pack the learner owns.
func (s *Service) OwnedCatalogSource(ctx context.Context, userID, packID string) (CatalogSource, error) {
	if s == nil || userID == "" || packID == "" {
		return CatalogSource{}, errNotFound
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	item, err := s.store.FindPack(ctx, packID)
	if err != nil {
		return CatalogSource{}, err
	}
	if item == nil || item.UserID != userID {
		return CatalogSource{}, errNotFound
	}
	return s.catalogSourceLocked(ctx, packID)
}

// CreateOwnedPack inserts an empty pack for a copy. It does not set has_first_pack
// and it is not the empty-body POST /v1/knowledge/packs route.
func (s *Service) CreateOwnedPack(ctx context.Context, userID string) (string, error) {
	if s == nil || userID == "" {
		return "", errNotFound
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	item := pack{ID: newID("pack_"), UserID: userID}
	if err := s.store.InsertPack(ctx, item); err != nil {
		return "", err
	}
	return item.ID, nil
}

func (s *Service) catalogSourceLocked(ctx context.Context, packID string) (CatalogSource, error) {
	nodes, err := s.store.MapNodes(ctx, packID)
	if err != nil {
		return CatalogSource{}, err
	}
	override := ""
	created := time.Time{}
	if pack, err := s.store.FindPack(ctx, packID); err == nil && pack != nil {
		override = pack.Title
		created = pack.CreatedAt
	}
	count := 0
	points := 0
	for _, node := range nodes {
		if node.Kind == "point" {
			points++
		}
		if node.PracticeCardCount > 0 {
			count += node.PracticeCardCount
		}
	}
	return CatalogSource{PackID: packID, Title: packTitleWithOverride(override, nodes), CardCount: count, ExamPointCount: points, CreatedAt: created}, nil
}
