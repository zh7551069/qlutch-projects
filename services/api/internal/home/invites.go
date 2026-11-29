package home

import (
	"errors"
	"sync"
	"time"

	qlutchapi "github.com/zh7551069/qlutch-projects/packages/contracts/gen/go"
)

const inviteWindow = 10 * time.Second

// InviteOffer is a fixture, not a production write. No learner route creates
// online-challenge cards yet, so tests seed one offer and the homepage read
// runs the real present-and-relay loop against it.
//
// RelayOrder is an unlocked target order: the card is shown to one learner at
// a time, front to back. It is not a product rule for who should be chosen.
type InviteOffer struct {
	ChallengeID   string
	InitiatorID   string
	InitiatorName string
	PackID        string
	Title         string
	RelayOrder    []string
}

// InviteRelay is one timeout handoff the server recorded.
// ToUserID is empty when the fixture queue has nobody left.
type InviteRelay struct {
	ChallengeID string
	FromUserID  string
	ToUserID    string
	At          time.Time
}

type presentation struct {
	userID      string
	presentedAt time.Time
	expiresAt   time.Time
	relayed     bool
}

type storedOffer struct {
	challengeID   string
	initiatorID   string
	initiatorName string
	packID        string
	title         string
	relayOrder    []string
	views         []*presentation
}

type ledger struct {
	mu     sync.Mutex
	offers []*storedOffer
	relays []InviteRelay
}

func newLedger() *ledger {
	return &ledger{}
}

func (l *ledger) seed(in InviteOffer) error {
	if in.ChallengeID == "" || in.InitiatorID == "" || in.InitiatorName == "" || in.PackID == "" || in.Title == "" || len(in.RelayOrder) == 0 {
		return errors.New("invite offer incomplete")
	}
	seen := map[string]bool{}
	for _, id := range in.RelayOrder {
		if id == "" || seen[id] {
			return errors.New("invite offer incomplete")
		}
		seen[id] = true
	}
	l.mu.Lock()
	defer l.mu.Unlock()
	for _, existing := range l.offers {
		if existing.challengeID == in.ChallengeID {
			return errors.New("invite offer exists")
		}
	}
	l.offers = append(l.offers, &storedOffer{
		challengeID:   in.ChallengeID,
		initiatorID:   in.InitiatorID,
		initiatorName: in.InitiatorName,
		packID:        in.PackID,
		title:         in.Title,
		relayOrder:    append([]string(nil), in.RelayOrder...),
	})
	return nil
}

func (l *ledger) snapshotRelays() []InviteRelay {
	l.mu.Lock()
	defer l.mu.Unlock()
	out := make([]InviteRelay, len(l.relays))
	copy(out, l.relays)
	return out
}

// present closes expired windows, records those relays, then returns the
// cards that belong in this user's successful snapshot. The 10 second window
// starts only when this call includes the card, not when a previous holder
// timed out.
func (l *ledger) present(userID string, now time.Time) []qlutchapi.OnlineChallengeItem {
	l.mu.Lock()
	defer l.mu.Unlock()
	l.expire(now)
	items := make([]qlutchapi.OnlineChallengeItem, 0)
	if userID == "" {
		return items
	}
	for _, offer := range l.offers {
		if view := offer.open(userID); view != nil {
			left := remainingSeconds(view.expiresAt, now)
			if left <= 0 {
				l.relay(offer, view, now)
				continue
			}
			items = append(items, offer.item(view, left))
			continue
		}
		if offer.seen(userID) || offer.current() != userID {
			continue
		}
		view := &presentation{
			userID:      userID,
			presentedAt: now,
			expiresAt:   now.Add(inviteWindow),
		}
		offer.views = append(offer.views, view)
		left := remainingSeconds(view.expiresAt, now)
		if left <= 0 {
			l.relay(offer, view, now)
			continue
		}
		items = append(items, offer.item(view, left))
	}
	return items
}

func (l *ledger) expire(now time.Time) {
	for _, offer := range l.offers {
		for _, view := range offer.views {
			if view.relayed {
				continue
			}
			if remainingSeconds(view.expiresAt, now) <= 0 {
				l.relay(offer, view, now)
			}
		}
	}
}

func (l *ledger) relay(offer *storedOffer, view *presentation, now time.Time) {
	if view == nil || view.relayed {
		return
	}
	view.relayed = true
	next := ""
	for _, candidate := range offer.relayOrder {
		if !offer.seen(candidate) {
			next = candidate
			break
		}
	}
	l.relays = append(l.relays, InviteRelay{
		ChallengeID: offer.challengeID,
		FromUserID:  view.userID,
		ToUserID:    next,
		At:          now,
	})
}

func (o *storedOffer) open(userID string) *presentation {
	for _, view := range o.views {
		if view.userID == userID && !view.relayed {
			return view
		}
	}
	return nil
}

func (o *storedOffer) seen(userID string) bool {
	for _, view := range o.views {
		if view.userID == userID {
			return true
		}
	}
	return false
}

func (o *storedOffer) current() string {
	for _, candidate := range o.relayOrder {
		if !o.seen(candidate) {
			return candidate
		}
	}
	return ""
}

func (o *storedOffer) item(view *presentation, left int64) qlutchapi.OnlineChallengeItem {
	return qlutchapi.OnlineChallengeItem{
		Challenge_id: o.challengeID,
		Initiator: qlutchapi.PersonSummary{
			User_id:      o.initiatorID,
			Display_name: o.initiatorName,
		},
		Pack_id:           o.packID,
		Title:             o.title,
		Remaining_seconds: left,
		Presented_at:      view.presentedAt.UTC().Format(time.RFC3339Nano),
		Expires_at:        view.expiresAt.UTC().Format(time.RFC3339Nano),
	}
}

// remainingSeconds is the whole seconds from now until expires, floored, and
// never negative. Less than one second left is already zero.
func remainingSeconds(expires, now time.Time) int64 {
	if !expires.After(now) {
		return 0
	}
	return int64(expires.Sub(now) / time.Second)
}
