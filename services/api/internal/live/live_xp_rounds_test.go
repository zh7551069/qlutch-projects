package live

import (
	"context"
	"encoding/json"
	"errors"
	"sync"
	"testing"
	"time"

	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
	"github.com/zh7551069/qlutch-projects/services/api/internal/knowledge"
)

func loginXPTestUser(t *testing.T, ident *identity.Service) (string, string) {
	t.Helper()
	ctx := context.Background()
	encode := func(v map[string]string) []byte {
		b, err := json.Marshal(v)
		if err != nil {
			t.Fatal(err)
		}
		return b
	}
	ch := ident.Challenge(ctx, encode(map[string]string{"region_code": "+86", "phone_national": "13800018882", "purpose": "register"}))
	if ch.Err != nil {
		t.Fatalf("challenge: %+v", ch.Err)
	}
	var captcha struct {
		ID string "json:\"captcha_id\""
	}
	if err := json.Unmarshal(ch.Body, &captcha); err != nil {
		t.Fatal(err)
	}
	sent := ident.Send(ctx, "live-xp-send", encode(map[string]string{
		"region_code": "+86", "phone_national": "13800018882", "purpose": "register",
		"captcha_id": captcha.ID, "captcha_answer": "7K3M",
	}), "127.0.0.1")
	if sent.Err != nil {
		t.Fatalf("send: %+v", sent.Err)
	}
	ver := ident.Verify(ctx, encode(map[string]string{
		"region_code": "+86", "phone_national": "13800018882", "purpose": "register", "code": "123456",
	}), "127.0.0.1")
	if ver.Err != nil {
		t.Fatalf("verify: %+v", ver.Err)
	}
	var sess struct {
		AccessToken string "json:\"access_token\""
		Account     struct {
			UserID string "json:\"user_id\""
		} "json:\"account\""
	}
	if err := json.Unmarshal(ver.Body, &sess); err != nil {
		t.Fatal(err)
	}
	if sess.AccessToken == "" || sess.Account.UserID == "" {
		t.Fatal("missing test session")
	}
	return sess.AccessToken, sess.Account.UserID
}

func xpTestRoom(id, userID string) *room {
	return &room{
		id: id, code: "ABCDEF", cfg: RoomConfig{PackTitle: "T", QuestionCount: 5, PackCardTotal: 40},
		host: userID, phase: PhaseProgress,
		players: map[string]*Player{
			userID:  {UserID: userID, Name: "host", Online: true, IsHost: true, RaceXP: 40},
			"guest": {UserID: "guest", Name: "guest", Online: true, RaceXP: 20},
		},
		joinOrder: []string{userID, "guest"},
		answers:   map[string]int{}, answerAt: map[string]time.Time{},
		powerSelected: map[string]PowerUpKind{}, activePower: map[string]PowerUpKind{},
		powerTarget: map[string]string{}, betSelected: map[string]Bet{},
		correctCardIDs: map[string]struct{}{}, qXP: map[int]map[string]int{},
		reviews: map[string][]AnswerReview{},
	}
}

func finishXPTestRound(s *Service, r *room) {
	s.mu.Lock()
	s.enterResultsLocked(r)
	s.mu.Unlock()
	s.xpWrites.Wait()
}

func TestDurableXPCreditsEachRoundAndSkipsAborted(t *testing.T) {
	ctx := context.Background()
	ident, err := identity.New(identity.Options{
		Sender:      identity.DiscardSender{},
		CaptchaCode: func() (string, error) { return "7K3M", nil },
		Code:        func() (string, error) { return "123456", nil },
	})
	if err != nil {
		t.Fatal(err)
	}
	token, userID := loginXPTestUser(t, ident)
	know, err := knowledge.New(knowledge.Options{Identity: ident, DisablePracticeWatchdog: true})
	if err != nil {
		t.Fatal(err)
	}
	walletXP := func() int {
		t.Helper()
		res := know.GetWallet(ctx, token)
		if res.Err != nil {
			t.Fatalf("wallet: %+v", res.Err)
		}
		var body struct {
			XP int "json:\"xp_total\""
		}
		if err := json.Unmarshal(res.Body, &body); err != nil {
			t.Fatal(err)
		}
		return body.XP
	}
	svc, err := New(Options{Identity: ident, Packs: fakePacks{}, XP: know})
	if err != nil {
		t.Fatal(err)
	}
	r := xpTestRoom("live_rounds", userID)
	svc.rooms[r.id] = r

	finishXPTestRound(svc, r)
	r.phase = PhaseProgress
	finishXPTestRound(svc, r)
	if got := walletXP(); got != 40 {
		t.Fatalf("round 1 wallet XP = %d, want 40", got)
	}

	startNext := func() {
		t.Helper()
		if res := svc.StartRound2(ctx, token, r.id); res.Err != nil {
			t.Fatalf("start next round: %+v", res.Err)
		}
		for _, p := range r.players {
			if p.RaceXP != 0 {
				t.Fatalf("new round XP = %d, want 0", p.RaceXP)
			}
		}
	}
	startNext()
	if got := walletXP(); got != 40 {
		t.Fatalf("starting round 2 changed wallet XP to %d", got)
	}
	r.players[userID].RaceXP = 30
	r.players["guest"].RaceXP = 10
	finishXPTestRound(svc, r)
	if got := walletXP(); got != 70 {
		t.Fatalf("two rounds wallet XP = %d, want 70", got)
	}

	for _, retry := range []struct{ amount, round int }{{40, 1}, {30, 2}} {
		if err := know.AwardLiveRaceXP(ctx, userID, retry.amount, r.id, retry.round); err != nil {
			t.Fatal(err)
		}
	}
	if got := walletXP(); got != 70 {
		t.Fatalf("retry changed wallet XP to %d, want 70", got)
	}
	for round, amount := range map[int]int{1: 40, 2: 30} {
		c := svc.xpCredits[xpCreditKey(r.id, round, userID)]
		if c == nil || !c.credited || c.amount != amount {
			t.Fatalf("round %d credit = %+v", round, c)
		}
	}

	startNext()
	r.players[userID].RaceXP = 25
	if res := svc.Leave(ctx, token, r.id); res.Err != nil {
		t.Fatalf("leave: %+v", res.Err)
	}
	// Leaving as one of two players also leaves the remaining guest alone.
	if !r.aborted {
		t.Fatalf("round 3 phase = %s, want aborted", r.phase)
	}
	finishXPTestRound(svc, r)

	aborted := xpTestRoom("live_aborted", userID)
	aborted.aborted = true
	aborted.phase = PhaseAborted
	svc.rooms[aborted.id] = aborted
	finishXPTestRound(svc, aborted)

	if got := walletXP(); got != 70 {
		t.Fatalf("aborted rounds changed wallet XP to %d, want 70", got)
	}
	if got := svc.TotalXP(userID); got != 70 {
		t.Fatalf("total XP = %d, want 70", got)
	}
	if svc.xpCredits[xpCreditKey(r.id, 3, userID)] != nil || svc.xpCredits[xpCreditKey(aborted.id, 1, userID)] != nil {
		t.Fatal("aborted round created an XP credit")
	}
}

type flakyXPSettler struct {
	mu       sync.Mutex
	failures int
	calls    []int
	credited map[int]int
}

func (f *flakyXPSettler) AwardLiveRaceXP(_ context.Context, _ string, amount int, _ string, round int) error {
	f.mu.Lock()
	defer f.mu.Unlock()
	f.calls = append(f.calls, round)
	if f.failures > 0 {
		f.failures--
		return errors.New("ledger unavailable")
	}
	if _, exists := f.credited[round]; !exists {
		f.credited[round] = amount
	}
	return nil
}

func TestFailedDurableXPIsRetriedAndRemainsPending(t *testing.T) {
	f := &flakyXPSettler{failures: 1, credited: map[int]int{}}
	svc, err := New(Options{Packs: fakePacks{}, XP: f, Now: time.Now})
	if err != nil {
		t.Fatal(err)
	}
	r := xpTestRoom("live_retry", "h1")
	r.players["guest"].RaceXP = 0
	finishXPTestRound(svc, r)
	first := svc.xpCredits[xpCreditKey(r.id, 1, "h1")]
	if first == nil || !first.credited || len(f.calls) != 2 || f.credited[1] != 40 {
		t.Fatalf("transient failure: credit=%+v calls=%v ledger=%v", first, f.calls, f.credited)
	}

	r.round = 2
	r.raceXPSettled = false
	r.phase = PhaseProgress
	r.players["h1"].RaceXP = 30
	f.failures = xpCreditAttempts
	finishXPTestRound(svc, r)
	second := svc.xpCredits[xpCreditKey(r.id, 2, "h1")]
	if second == nil || second.credited || second.err == nil {
		t.Fatalf("failed write marked credited: %+v", second)
	}
	if _, ok := f.credited[2]; ok {
		t.Fatal("failed write reached ledger")
	}

	r.round = 3
	r.players["h1"].RaceXP = 0
	svc.mu.Lock()
	svc.retryFailedXPCreditsLocked(r.id)
	svc.mu.Unlock()
	svc.xpWrites.Wait()
	if !second.credited || second.err != nil || f.credited[2] != 30 || f.credited[1] != 40 {
		t.Fatalf("later retry: credit=%+v ledger=%v", second, f.credited)
	}
}
