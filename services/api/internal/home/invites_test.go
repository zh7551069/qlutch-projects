package home

import (
	"testing"
	"time"
)

func TestRemainingSecondsFloorsAgainstServerTime(t *testing.T) {
	base := time.Date(2026, 11, 29, 0, 0, 0, 0, time.UTC)
	expires := base.Add(inviteWindow)
	cases := []struct {
		elapsed time.Duration
		want    int64
	}{
		{0, 10},
		{2500 * time.Millisecond, 7},
		{9*time.Second + 200*time.Millisecond, 0},
		{10 * time.Second, 0},
		{11 * time.Second, 0},
	}
	for _, tc := range cases {
		if got := remainingSeconds(expires, base.Add(tc.elapsed)); got != tc.want {
			t.Fatalf("elapsed %s = %d, want %d", tc.elapsed, got, tc.want)
		}
	}
}

func TestInviteClockStartsOnFirstInclusionAndRelaysAfterTimeout(t *testing.T) {
	ledger := newLedger()
	start := time.Date(2026, 11, 29, 8, 0, 0, 0, time.UTC)
	if err := ledger.seed(InviteOffer{
		ChallengeID:   "chg_pyramid",
		InitiatorID:   "usr_anan",
		InitiatorName: "阿南",
		PackID:        "pack_pyramid",
		Title:         "金字塔原理",
		RelayOrder:    []string{"user-a", "user-b"},
	}); err != nil {
		t.Fatal(err)
	}

	first := ledger.present("user-a", start)
	if len(first) != 1 || first[0].Remaining_seconds != 10 {
		t.Fatalf("first = %+v", first)
	}
	if first[0].Presented_at != start.Format(time.RFC3339Nano) {
		t.Fatalf("presented_at = %s", first[0].Presented_at)
	}
	expires, err := time.Parse(time.RFC3339Nano, first[0].Expires_at)
	if err != nil || !expires.Equal(start.Add(inviteWindow)) {
		t.Fatalf("expires_at = %s err %v", first[0].Expires_at, err)
	}
	if len(ledger.present("user-c", start)) != 0 || len(ledger.snapshotRelays()) != 0 {
		t.Fatal("a stranger started a window or a relay")
	}

	mid := ledger.present("user-a", start.Add(2500*time.Millisecond))
	if len(mid) != 1 || mid[0].Remaining_seconds != 7 || mid[0].Presented_at != first[0].Presented_at || mid[0].Expires_at != first[0].Expires_at {
		t.Fatalf("mid = %+v", mid)
	}
	if len(ledger.snapshotRelays()) != 0 {
		t.Fatal("relay ran before the window ended")
	}

	// Less than one second remains, so the floored value is already zero.
	early := ledger.present("user-a", start.Add(9*time.Second+200*time.Millisecond))
	if len(early) != 0 {
		t.Fatalf("sub-second card still listed: %+v", early)
	}
	relays := ledger.snapshotRelays()
	if len(relays) != 1 || relays[0].FromUserID != "user-a" || relays[0].ToUserID != "user-b" || relays[0].ChallengeID != "chg_pyramid" {
		t.Fatalf("relays = %+v", relays)
	}

	// The next learner's 10 seconds start on their own read, not at the relay.
	next := ledger.present("user-b", start.Add(13*time.Second))
	if len(next) != 1 || next[0].Remaining_seconds != 10 || next[0].Presented_at == first[0].Presented_at {
		t.Fatalf("next = %+v", next)
	}
	nextAt, err := time.Parse(time.RFC3339Nano, next[0].Presented_at)
	if err != nil || !nextAt.Equal(start.Add(13*time.Second)) {
		t.Fatalf("next presented_at = %s err %v", next[0].Presented_at, err)
	}
	if again := ledger.present("user-a", start.Add(13*time.Second)); len(again) != 0 {
		t.Fatalf("original viewer still has the card: %+v", again)
	}
	if len(ledger.snapshotRelays()) != 1 {
		t.Fatal("relay was recorded twice")
	}
}

func TestInviteRelayRunsWhenTheNextReaderArrivesAfterTimeout(t *testing.T) {
	ledger := newLedger()
	start := time.Date(2026, 11, 29, 9, 0, 0, 0, time.UTC)
	if err := ledger.seed(InviteOffer{
		ChallengeID:   "chg_next",
		InitiatorID:   "usr_anan",
		InitiatorName: "阿南",
		PackID:        "pack_pyramid",
		Title:         "金字塔原理",
		RelayOrder:    []string{"user-a", "user-b"},
	}); err != nil {
		t.Fatal(err)
	}
	if len(ledger.present("user-a", start)) != 1 {
		t.Fatal("missing first card")
	}
	// user-a never reads again. user-b's read is what makes the server close the window.
	next := ledger.present("user-b", start.Add(inviteWindow))
	if len(next) != 1 || next[0].Remaining_seconds != 10 {
		t.Fatalf("next = %+v", next)
	}
	relays := ledger.snapshotRelays()
	if len(relays) != 1 || relays[0].FromUserID != "user-a" || relays[0].ToUserID != "user-b" {
		t.Fatalf("relays = %+v", relays)
	}
	if len(ledger.present("user-a", start.Add(inviteWindow))) != 0 {
		t.Fatal("timed-out card came back")
	}
}

func TestInviteRelayIsRecordedWhenNobodyIsLeft(t *testing.T) {
	ledger := newLedger()
	start := time.Date(2026, 11, 29, 10, 0, 0, 0, time.UTC)
	if err := ledger.seed(InviteOffer{
		ChallengeID:   "chg_last",
		InitiatorID:   "usr_anan",
		InitiatorName: "阿南",
		PackID:        "pack_pyramid",
		Title:         "金字塔原理",
		RelayOrder:    []string{"user-a"},
	}); err != nil {
		t.Fatal(err)
	}
	if len(ledger.present("user-a", start)) != 1 {
		t.Fatal("missing card")
	}
	if len(ledger.present("user-a", start.Add(inviteWindow))) != 0 {
		t.Fatal("expired card stayed")
	}
	relays := ledger.snapshotRelays()
	if len(relays) != 1 || relays[0].FromUserID != "user-a" || relays[0].ToUserID != "" {
		t.Fatalf("relays = %+v", relays)
	}
	if len(ledger.present("user-b", start.Add(inviteWindow))) != 0 {
		t.Fatal("exhausted invite was offered again")
	}
}

func TestInviteSeedRejectsIncompleteOffers(t *testing.T) {
	ledger := newLedger()
	if err := ledger.seed(InviteOffer{ChallengeID: "chg", RelayOrder: []string{"user-a"}}); err == nil {
		t.Fatal("incomplete offer accepted")
	}
	offer := InviteOffer{
		ChallengeID:   "chg",
		InitiatorID:   "usr",
		InitiatorName: "阿南",
		PackID:        "pack",
		Title:         "金字塔原理",
		RelayOrder:    []string{"user-a", "user-a"},
	}
	if err := ledger.seed(offer); err == nil {
		t.Fatal("duplicate target accepted")
	}
	offer.RelayOrder = []string{"user-a"}
	if err := ledger.seed(offer); err != nil {
		t.Fatal(err)
	}
	if err := ledger.seed(offer); err == nil {
		t.Fatal("duplicate challenge accepted")
	}
}
