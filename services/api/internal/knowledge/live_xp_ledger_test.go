package knowledge

import (
	"context"
	"testing"

	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

func TestLiveRaceXPLedgerPerRound(t *testing.T) {
	ctx := context.Background()
	ident, err := identity.New(identity.Options{})
	if err != nil {
		t.Fatal(err)
	}
	store := newMemoryStore()
	svc, err := New(Options{Identity: ident, Store: store, DisablePracticeWatchdog: true})
	if err != nil {
		t.Fatal(err)
	}
	for _, a := range []struct{ round, amount int }{{1, 40}, {1, 40}, {2, 30}, {2, 30}} {
		if err := svc.AwardLiveRaceXP(ctx, "u1", a.amount, "live_room", a.round); err != nil {
			t.Fatal(err)
		}
	}
	for key, want := range map[string]int{
		"live:live_room:round:1:u1:xp": 40,
		"live:live_room:round:2:u1:xp": 30,
	} {
		entry, err := store.FindLedgerByDedupe(ctx, "u1", "live.race_finish_xp", key)
		if err != nil {
			t.Fatal(err)
		}
		if entry == nil || entry.Delta != want || entry.Asset != "xp" {
			t.Fatalf("%s = %+v, want %d XP", key, entry, want)
		}
	}
	if len(store.ledgers) != 2 {
		t.Fatalf("ledger entries = %d, want 2", len(store.ledgers))
	}
	if got := store.wallets["u1"].XPTotal; got != 70 {
		t.Fatalf("wallet XP = %d, want 70", got)
	}
}
