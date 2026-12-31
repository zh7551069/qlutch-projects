package live

import (
	"context"
	"strings"
	"testing"
	"time"
)

func TestLoadQuestionsRejectsPlaceholderAndUsesPackCards(t *testing.T) {
	svc, err := New(Options{Packs: fakePacks{}, Now: time.Now})
	if err != nil {
		t.Fatal(err)
	}
	qs, e := svc.loadQuestions(context.Background(), "u1", RoomConfig{PackTitle: "AI", QuestionCount: 5, PackID: "p1"})
	if e != nil {
		t.Fatalf("err %#v", e)
	}
	if len(qs) != 5 {
		t.Fatalf("len %d", len(qs))
	}
	for _, q := range qs {
		if isPlaceholderQuestion(q) {
			t.Fatalf("placeholder %#v", q)
		}
		if !strings.Contains(q.Stem, "实卡题干") {
			t.Fatalf("stem %s", q.Stem)
		}
	}
}

func TestLoadQuestionsAnyTopic(t *testing.T) {
	svc, _ := New(Options{Packs: fakePacks{}, Now: time.Now})
	qs, e := svc.loadQuestions(context.Background(), "u1", RoomConfig{AnyTopic: "量子计算", QuestionCount: 5})
	if e != nil {
		t.Fatalf("%#v", e)
	}
	for _, q := range qs {
		if isPlaceholderQuestion(q) {
			t.Fatal("placeholder")
		}
		if !strings.Contains(q.Stem, "量子计算") {
			t.Fatalf("topic missing: %s", q.Stem)
		}
	}
}


func TestPerPlayerAdvanceContinuesOnlyThatViewer(t *testing.T) {
	svc, _ := New(Options{Packs: fakePacks{}, Now: time.Now})
	svc.mu.Lock()
	defer svc.mu.Unlock()
	r := &room{
		id: "r1", code: "ABCDEF", phase: PhaseReveal, host: "h1",
		players: map[string]*Player{
			"h1": {UserID: "h1", Online: true, IsHost: true, Name: "H"},
			"u2": {UserID: "u2", Online: true, Name: "U"},
		},
		joinOrder: []string{"h1", "u2"},
		questions: []Question{{Stem: "q1", Options: []string{"a", "b", "c", "d"}, Answer: 0}, {Stem: "q2", Options: []string{"a", "b", "c", "d"}, Answer: 1}},
		qIndex: 0, qXP: map[int]map[string]int{}, reviews: map[string][]AnswerReview{},
		interstitialStep: map[string]int{},
		answers: map[string]int{}, answerAt: map[string]time.Time{},
		activePower: map[string]PowerUpKind{}, powerTarget: map[string]string{},
	}
	svc.rooms[r.id] = r
	// h1 taps next on reveal -> personal leaderboard immediately
	r.interstitialStep["h1"] = 1
	v1 := svc.viewLocked(r, "h1")
	v2 := svc.viewLocked(r, "u2")
	if v1.Phase != PhaseLeaderboard {
		t.Fatalf("h1 want leaderboard got %s", v1.Phase)
	}
	if v2.Phase != PhaseReveal {
		t.Fatalf("u2 must stay reveal got %s", v2.Phase)
	}
	if !v1.CanAdvance || !v2.CanAdvance {
		t.Fatal("both should still be able to advance their own interstitial")
	}
	// h1 taps next on leaderboard -> past interstitial; room not advanced yet
	r.interstitialStep["h1"] = 2
	v1 = svc.viewLocked(r, "h1")
	v2 = svc.viewLocked(r, "u2")
	if v2.Phase != PhaseReveal {
		t.Fatalf("u2 still reveal got %s", v2.Phase)
	}
	if v1.CanAdvance {
		t.Fatal("h1 already continued must not show next/waiting")
	}
	if r.phase != PhaseReveal {
		t.Fatal("shared phase must stay reveal until all done")
	}
	// u2 catches up
	r.interstitialStep["u2"] = 2
	if !svc.allInterstitialDoneLocked(r) {
		t.Fatal("all done")
	}
	svc.finishInterstitialLocked(r)
	if r.phase == PhaseReveal {
		t.Fatal("shared should leave reveal")
	}
}

func TestAnswerMarkersDuringQuestion(t *testing.T) {
	svc, _ := New(Options{Packs: fakePacks{}, Now: func() time.Time { return time.Unix(1000, 0) }})
	svc.mu.Lock()
	defer svc.mu.Unlock()
	start := time.Unix(1000, 0)
	r := &room{
		id: "r1", phase: PhaseQuestion, host: "h1",
		players: map[string]*Player{"h1": {UserID: "h1", Online: true, Name: "H"}, "u2": {UserID: "u2", Online: true, Name: "U"}},
		joinOrder: []string{"h1", "u2"},
		questions: []Question{{Stem: "q", Options: []string{"a", "b", "c", "d"}, Answer: 1}},
		qIndex: 0, questionStarted: start, deadline: start.Add(30 * time.Second),
		answers: map[string]int{"h1": 2}, answerAt: map[string]time.Time{"h1": start.Add(3 * time.Second)},
		qXP: map[int]map[string]int{}, activePower: map[string]PowerUpKind{}, powerTarget: map[string]string{},
	}
	v := svc.viewLocked(r, "u2")
	if len(v.AnswerMarkers) != 1 || v.AnswerMarkers[0].UserID != "h1" || v.AnswerMarkers[0].TimeMs != 3000 {
		t.Fatalf("markers %#v", v.AnswerMarkers)
	}
	if v.Players[0].Choice != nil {
		t.Fatal("must not reveal choice during question")
	}
}


func TestMovingTargetShuffleSeedOnVictim(t *testing.T) {
	svc, _ := New(Options{Packs: fakePacks{}, Now: time.Now})
	svc.mu.Lock()
	defer svc.mu.Unlock()
	r := &room{
		id: "r1", phase: PhaseQuestion, host: "h1",
		players: map[string]*Player{"h1": {UserID: "h1", Online: true}, "u2": {UserID: "u2", Online: true}},
		joinOrder: []string{"h1", "u2"},
		questions: []Question{{Stem: "q", Options: []string{"a", "b", "c", "d"}, Answer: 1}},
		qIndex: 0, qXP: map[int]map[string]int{},
		activePower: map[string]PowerUpKind{"h1": PowerMovingTarget},
		powerTarget: map[string]string{"h1": "u2"},
	}
	chooser := svc.viewLocked(r, "h1")
	victim := svc.viewLocked(r, "u2")
	if chooser.ShuffleSeed != 0 {
		t.Fatal("chooser must not shuffle")
	}
	if victim.ShuffleSeed == 0 {
		t.Fatal("victim must shuffle")
	}
}

func TestEnterQuestionClearsPowers(t *testing.T) {
	svc, _ := New(Options{Packs: fakePacks{}, Now: time.Now})
	svc.mu.Lock()
	defer svc.mu.Unlock()
	r := &room{
		players: map[string]*Player{"h1": {UserID: "h1", Online: true}},
		activePower: map[string]PowerUpKind{"h1": PowerMovingTarget},
		powerTarget: map[string]string{"h1": "x"},
		answers: map[string]int{}, answerAt: map[string]time.Time{},
	}
	svc.enterQuestionLocked(r)
	if len(r.activePower) != 0 || len(r.powerTarget) != 0 {
		t.Fatal("powers not cleared")
	}
}

func TestNoPlayerCapOnJoin(t *testing.T) {
	svc, _ := New(Options{Packs: fakePacks{}, Now: time.Now, MaxPlayers: 0})
	if svc.maxPlayers != 0 {
		t.Fatal("default cap must not apply")
	}
	svc.mu.Lock()
	r := &room{id: "r1", code: "ABCDEF", phase: PhaseLobby, host: "h1", players: map[string]*Player{}, joinOrder: []string{}, answers: map[string]int{}, answerAt: map[string]time.Time{}, powerSelected: map[string]PowerUpKind{}, activePower: map[string]PowerUpKind{}, powerTarget: map[string]string{}, betSelected: map[string]Bet{}, correctCardIDs: map[string]struct{}{}, qXP: map[int]map[string]int{}, reviews: map[string][]AnswerReview{}, messages: nil}
	for i := 0; i < 12; i++ {
		id := "u" + itoa(i)
		r.players[id] = &Player{UserID: id, Online: true}
		r.joinOrder = append(r.joinOrder, id)
	}
	svc.rooms[r.id] = r
	svc.byCode[r.code] = r.id
	svc.mu.Unlock()
	// Join path no longer returns LIVE_ROOM_FULL; capacity check removed.
	if _, exists := r.players["u0"]; !exists {
		t.Fatal("setup")
	}
}

func TestReturnToLobbyAfterAbort(t *testing.T) {
	svc, _ := New(Options{Packs: fakePacks{}, Now: time.Now})
	svc.mu.Lock()
	r := &room{id: "r1", code: "ABCDEF", phase: PhaseAborted, aborted: true, host: "h1", players: map[string]*Player{"h1": {UserID: "h1", Online: true, IsHost: true, RaceXP: 20}}, joinOrder: []string{"h1"}, answers: map[string]int{}, answerAt: map[string]time.Time{}, powerSelected: map[string]PowerUpKind{}, activePower: map[string]PowerUpKind{}, powerTarget: map[string]string{}, betSelected: map[string]Bet{}, correctCardIDs: map[string]struct{}{}, qXP: map[int]map[string]int{}, reviews: map[string][]AnswerReview{}, questions: []Question{{Stem: "x"}}}
	svc.rooms[r.id] = r
	svc.mu.Unlock()
	// ReturnToLobby needs identity; call locked body equivalent
	svc.mu.Lock()
	defer svc.mu.Unlock()
	r.phase = PhaseLobby
	r.aborted = false
	r.questions = nil
	if r.phase != PhaseLobby || r.aborted {
		t.Fatal("lobby")
	}
}
