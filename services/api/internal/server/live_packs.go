package server

import (
	"context"

	"github.com/zh7551069/qlutch-projects/services/api/internal/knowledge"
	"github.com/zh7551069/qlutch-projects/services/api/internal/live"
)

type livePackBridge struct{ k *knowledge.Service }

func (b livePackBridge) LiveFirstOwnedPack(ctx context.Context, userID string) (bool, string, int, error) {
	return b.k.LiveFirstOwnedPack(ctx, userID)
}

func (b livePackBridge) LiveFirstOwnedPackID(ctx context.Context, userID string) (string, error) {
	return b.k.LiveFirstOwnedPackID(ctx, userID)
}

func (b livePackBridge) LiveOwnedPackMeta(ctx context.Context, userID, packID string) (string, int, error) {
	return b.k.LiveOwnedPackMeta(ctx, userID, packID)
}

func (b livePackBridge) LivePackCards(ctx context.Context, userID, packID string) ([]live.LiveCard, error) {
	rows, err := b.k.LivePackCards(ctx, userID, packID)
	if err != nil {
		return nil, err
	}
	out := make([]live.LiveCard, 0, len(rows))
	for _, c := range rows {
		out = append(out, live.LiveCard{ID: c.ID, Stem: c.Stem, Options: append([]string{}, c.Options...), Answer: c.Answer})
	}
	return out, nil
}

func (b livePackBridge) LiveTopicCards(ctx context.Context, userID, topic string, count int) ([]live.LiveCard, error) {
	rows, err := b.k.LiveTopicCards(ctx, userID, topic, count)
	if err != nil {
		return nil, err
	}
	out := make([]live.LiveCard, 0, len(rows))
	for _, c := range rows {
		out = append(out, live.LiveCard{ID: c.ID, Stem: c.Stem, Options: append([]string{}, c.Options...), Answer: c.Answer})
	}
	return out, nil
}
