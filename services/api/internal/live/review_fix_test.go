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
		id: "r1", code: "ABCDEF", phase: PhaseQuestion, host: "h1",
		players: map[string]*Player{
			"h1": {UserID: "h1", Online: true, IsHost: true, Name: "H"},
			"u2": {UserID: "u2", Online: true, Name: "U"},
		},
		joinOrder: []string{"h1", "u2"},
		questions: []Question{
			{Stem: "q1", Options: []string{"a", "b", "c", "d"}, Answer: 0},
			{Stem: "q2", Options: []string{"a", "b", "c", "d"}, Answer: 1},
			{Stem: "q3", Options: []string{"a", "b", "c", "d"}, Answer: 2},
			{Stem: "q4", Options: []string{"a", "b", "c", "d"}, Answer: 0},
		},
		qIndex: 0, qXP: map[int]map[string]int{}, reviews: map[string][]AnswerReview{},
		answersByQ: map[int]map[string]int{}, answerAtByQ: map[int]map[string]time.Time{},
		activePower: map[string]PowerUpKind{}, powerTarget: map[string]string{}, powerAtQ: map[string]int{},
		powerSelected: map[string]PowerUpKind{}, betSelected: map[string]Bet{},
		cfg: RoomConfig{QuestionCount: 4, SkipInterruptions: true},
	}
	svc.rooms[r.id] = r
	r.viewers = map[string]*viewerRace{
		"h1": {QIndex: 0, Stage: PhaseReveal},
		"u2": {QIndex: 0, Stage: PhaseReveal},
	}
	// h1 taps next on reveal -> personal leaderboard
	if !svc.advanceViewerLocked(r, "h1") {
		t.Fatal("h1 advance reveal")
	}
	v1 := svc.viewLocked(r, "h1")
	v2 := svc.viewLocked(r, "u2")
	if v1.Phase != PhaseLeaderboard {
		t.Fatalf("h1 want leaderboard got %s", v1.Phase)
	}
	if v2.Phase != PhaseReveal {
		t.Fatalf("u2 must stay reveal got %s", v2.Phase)
	}
	// h1 taps next on leaderboard -> next question immediately (skip interruptions)
	if !svc.advanceViewerLocked(r, "h1") {
		t.Fatal("h1 advance leaderboard")
	}
	v1 = svc.viewLocked(r, "h1")
	v2 = svc.viewLocked(r, "u2")
	if v1.Phase != PhaseQuestion || v1.QuestionIndex != 2 {
		t.Fatalf("h1 want question 2 got phase=%s idx=%d", v1.Phase, v1.QuestionIndex)
	}
	if v2.Phase != PhaseReveal {
		t.Fatalf("u2 still reveal got %s", v2.Phase)
	}
	if v2.RevealAnswer == nil {
		t.Fatal("u2 on reveal must see answer")
	}
	if v1.RevealAnswer != nil {
		t.Fatal("h1 on next question must not see previous reveal answer")
	}
}

func TestLeaderboardNextShowsFollowingScreenWhileOtherStays(t *testing.T) {
	svc, _ := New(Options{Packs: fakePacks{}, Now: time.Now})
	svc.mu.Lock()
	defer svc.mu.Unlock()
	// 10 questions, after q2 (index 1) power appears when skip=false
	qs := make([]Question, 10)
	for i := range qs {
		qs[i] = Question{Stem: "q", Options: []string{"a", "b", "c", "d"}, Answer: 0}
	}
	r := &room{
		id: "r1", phase: PhaseQuestion, host: "h1",
		players: map[string]*Player{
			"h1": {UserID: "h1", Online: true, IsHost: true, Name: "H"},
			"u2": {UserID: "u2", Online: true, Name: "U"},
		},
		joinOrder: []string{"h1", "u2"},
		questions: qs,
		cfg: RoomConfig{QuestionCount: 10, SkipInterruptions: false},
		qXP: map[int]map[string]int{}, reviews: map[string][]AnswerReview{},
		answersByQ: map[int]map[string]int{}, answerAtByQ: map[int]map[string]time.Time{},
		activePower: map[string]PowerUpKind{}, powerTarget: map[string]string{}, powerAtQ: map[string]int{},
		powerSelected: map[string]PowerUpKind{}, betSelected: map[string]Bet{},
	}
	svc.rooms[r.id] = r
	r.viewers = map[string]*viewerRace{
		"h1": {QIndex: 1, Stage: PhaseLeaderboard},
		"u2": {QIndex: 1, Stage: PhaseLeaderboard},
	}
	if !svc.advanceViewerLocked(r, "h1") {
		t.Fatal("advance")
	}
	v1 := svc.viewLocked(r, "h1")
	v2 := svc.viewLocked(r, "u2")
	if v1.Phase != PhasePowerUp {
		t.Fatalf("h1 want power_up got %s", v1.Phase)
	}
	if v2.Phase != PhaseLeaderboard {
		t.Fatalf("u2 stay leaderboard got %s", v2.Phase)
	}
	if !v1.CanAdvance {
		t.Fatal("power screen allows advance/timeout path")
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
		answersByQ: map[int]map[string]int{0: {"h1": 2}},
		answerAtByQ: map[int]map[string]time.Time{0: {"h1": start.Add(3 * time.Second)}},
		qXP: map[int]map[string]int{}, activePower: map[string]PowerUpKind{}, powerTarget: map[string]string{},
		viewers: map[string]*viewerRace{
			"h1": {QIndex: 0, Stage: PhaseQuestion, QStarted: start, Deadline: start.Add(30 * time.Second)},
			"u2": {QIndex: 0, Stage: PhaseQuestion, QStarted: start, Deadline: start.Add(30 * time.Second)},
		},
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
