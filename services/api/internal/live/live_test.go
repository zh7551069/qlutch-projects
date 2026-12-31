package live

import (
	"context"
	"testing"
	"time"
)

type fakePacks struct{}

func (fakePacks) LiveFirstOwnedPack(ctx context.Context, userID string) (bool, string, int, error) {
	return true, "AI Agent Value Proposition", 40, nil
}
func (fakePacks) LiveFirstOwnedPackID(ctx context.Context, userID string) (string, error) {
	return "pack-first-" + userID, nil
}
func (fakePacks) LiveOwnedPackMeta(ctx context.Context, userID, packID string) (string, int, error) {
	return "AI Agent Value Proposition", 40, nil
}

func (fakePacks) LivePackCards(ctx context.Context, userID, packID string) ([]LiveCard, error) {
	out := make([]LiveCard, 0, 10)
	for i := 0; i < 10; i++ {
		out = append(out, LiveCard{ID: "c" + itoa(i+1), Stem: "实卡题干 " + itoa(i+1) + "：价值主张要点是？", Options: []string{"抓住客户价值", "只背术语", "忽略场景", "跳过验证"}, Answer: 0})
	}
	return out, nil
}

func (fakePacks) LiveTopicCards(ctx context.Context, userID, topic string, count int) ([]LiveCard, error) {
	if count < 5 { count = 5 }
	out := make([]LiveCard, 0, count)
	for i := 0; i < count; i++ {
		out = append(out, LiveCard{ID: "t" + itoa(i+1), Stem: "关于「" + topic + "」的判断 " + itoa(i+1), Options: []string{"准确说法", "偏题说法", "过时说法", "相反说法"}, Answer: 0})
	}
	return out, nil
}


type emptyPacks struct{}

func (emptyPacks) LiveFirstOwnedPack(ctx context.Context, userID string) (bool, string, int, error) {
	return false, "", 0, nil
}
func (emptyPacks) LiveFirstOwnedPackID(ctx context.Context, userID string) (string, error) {
	return "", nil
}
func (emptyPacks) LiveOwnedPackMeta(ctx context.Context, userID, packID string) (string, int, error) {
	return "", 0, errNoPack{}
}

func (emptyPacks) LivePackCards(ctx context.Context, userID, packID string) ([]LiveCard, error) {
	return nil, errNoPack{}
}

func (emptyPacks) LiveTopicCards(ctx context.Context, userID, topic string, count int) ([]LiveCard, error) {
	return nil, errNoPack{}
}


type errNoPack struct{}

func (errNoPack) Error() string { return "LIVE_NO_PACK" }

func TestXPBands(t *testing.T) {
	if xpForCorrect(3*time.Second) != 40 || xpForCorrect(7*time.Second) != 30 || xpForCorrect(15*time.Second) != 20 || xpForCorrect(31*time.Second) != 0 {
		t.Fatal("xp bands")
	}
}

func TestPowerAndBetSchedule(t *testing.T) {
	if !powerAfterReveal(1, 10, false) {
		t.Fatal("after q2")
	}
	if powerAfterReveal(8, 10, false) {
		t.Fatal("before last should prefer bet")
	}
	if !betBeforeLast(8, 10, false) {
		t.Fatal("bet before last")
	}
	if powerAfterReveal(1, 10, true) || betBeforeLast(8, 10, true) {
		t.Fatal("skip")
	}
}

func TestNoPackGate(t *testing.T) {
	svc, err := New(Options{Packs: emptyPacks{}, Now: time.Now})
	if err != nil {
		t.Fatal(err)
	}
	_, e := svc.resolvePack(context.Background(), "u1", "", "", 10, false)
	if e == nil || e.Code != "LIVE_NO_PACK" {
		t.Fatalf("got %#v", e)
	}
}

func TestAbortDoesNotSettleAndRound2KeepsTotal(t *testing.T) {
	svc, err := New(Options{Packs: fakePacks{}, Now: time.Now})
	if err != nil {
		t.Fatal(err)
	}
	svc.mu.Lock()
	defer svc.mu.Unlock()
	r := &room{id: "r1", code: "ABCDEF", cfg: RoomConfig{PackTitle: "T", QuestionCount: 5, PackCardTotal: 40}, host: "h1", phase: PhaseProgress, players: map[string]*Player{"h1": {UserID: "h1", Name: "h", Online: true, IsHost: true, RaceXP: 40}}, joinOrder: []string{"h1"}, answers: map[string]int{}, answerAt: map[string]time.Time{}, powerSelected: map[string]PowerUpKind{}, activePower: map[string]PowerUpKind{}, powerTarget: map[string]string{}, betSelected: map[string]Bet{}, correctCardIDs: map[string]struct{}{}, qXP: map[int]map[string]int{}, reviews: map[string][]AnswerReview{}, aborted: true}
	before := svc.totals["h1"]
	svc.enterResultsLocked(r)
	if svc.totals["h1"] != before {
		t.Fatal("aborted settled")
	}
	r.aborted = false
	r.raceXPSettled = false
	r.players["h1"].RaceXP = 40
	svc.enterResultsLocked(r)
	if svc.totals["h1"] != before+40 {
		t.Fatal("normal settle")
	}
	total := svc.totals["h1"]
	r.players["h1"].RaceXP = 0
	if svc.totals["h1"] != total {
		t.Fatal("round2 must keep total")
	}
}

func TestGreyFiftyFifty(t *testing.T) {
	svc, _ := New(Options{Packs: fakePacks{}, Now: time.Now})
	svc.mu.Lock()
	defer svc.mu.Unlock()
	r := &room{questions: []Question{{Options: []string{"a", "b", "c", "d"}, Answer: 1}}, qIndex: 0, activePower: map[string]PowerUpKind{"u": PowerFiftyFifty}, players: map[string]*Player{"u": {UserID: "u", Online: true}}}
	g := svc.greyedLocked(r, "u")
	if len(g) != 2 {
		t.Fatalf("grey %v", g)
	}
	for _, i := range g {
		if i == 1 {
			t.Fatal("correct greyed")
		}
	}
}
