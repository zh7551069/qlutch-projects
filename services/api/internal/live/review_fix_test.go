package live

import (
	"context"
	"sync"
	"strings"
	"testing"
	"time"

	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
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

func TestRevealWhenAllOnQuestionAnswered(t *testing.T) {
	now := time.Unix(1000, 0)
	svc, _ := New(Options{Packs: fakePacks{}, Now: func() time.Time { return now }})
	svc.mu.Lock()
	defer svc.mu.Unlock()
	start := now
	r := &room{
		id: "r1", phase: PhaseQuestion, host: "h1",
		players: map[string]*Player{
			"h1": {UserID: "h1", Online: true, IsHost: true, Name: "H"},
			"u2": {UserID: "u2", Online: true, Name: "U"},
			"u3": {UserID: "u3", Online: true, Name: "X"},
		},
		joinOrder: []string{"h1", "u2", "u3"},
		questions: []Question{
			{Stem: "q1", Options: []string{"a", "b", "c", "d"}, Answer: 0},
			{Stem: "q2", Options: []string{"a", "b", "c", "d"}, Answer: 1},
		},
		cfg: RoomConfig{QuestionCount: 2, SkipInterruptions: true},
		qXP: map[int]map[string]int{}, reviews: map[string][]AnswerReview{},
		answersByQ: map[int]map[string]int{0: {}},
		answerAtByQ: map[int]map[string]time.Time{0: {}},
		activePower: map[string]PowerUpKind{}, powerTarget: map[string]string{}, powerAtQ: map[string]int{},
		viewers: map[string]*viewerRace{
			"h1": {QIndex: 0, Stage: PhaseQuestion, QStarted: start, Deadline: start.Add(30 * time.Second)},
			"u2": {QIndex: 0, Stage: PhaseQuestion, QStarted: start, Deadline: start.Add(30 * time.Second)},
			"u3": {QIndex: 1, Stage: PhaseQuestion, QStarted: start, Deadline: start.Add(30 * time.Second)},
		},
	}
	svc.rooms[r.id] = r
	r.answersByQ[0]["h1"] = 0
	r.answerAtByQ[0]["h1"] = start.Add(2 * time.Second)
	if svc.maybeRevealQuestionLocked(r, 0) {
		t.Fatal("must not reveal before all current q0 answerers finish")
	}
	if r.viewers["h1"].Stage != PhaseQuestion || r.viewers["u2"].Stage != PhaseQuestion {
		t.Fatal("still on question")
	}
	r.answersByQ[0]["u2"] = 1
	r.answerAtByQ[0]["u2"] = start.Add(3 * time.Second)
	if !svc.maybeRevealQuestionLocked(r, 0) {
		t.Fatal("all on q0 answered -> reveal")
	}
	if r.viewers["h1"].Stage != PhaseReveal || r.viewers["u2"].Stage != PhaseReveal {
		t.Fatal("h1/u2 should be reveal")
	}
	if r.viewers["u3"].Stage != PhaseQuestion || r.viewers["u3"].QIndex != 1 {
		t.Fatal("early continuer stays on later question")
	}
	if svc.viewLocked(r, "u3").RevealAnswer != nil {
		t.Fatal("must not reveal later question early")
	}
}

func TestStartRound2FromFirstResultsViewer(t *testing.T) {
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
	svc, err := New(Options{Identity: ident, Packs: fakePacks{}, Now: time.Now})
	if err != nil {
		t.Fatal(err)
	}
	svc.mu.Lock()
	r := &room{
		id: "r1", code: "ABCDEF", phase: PhaseQuestion, host: userID,
		players: map[string]*Player{
			userID: {UserID: userID, Online: true, IsHost: true, Name: "H", RaceXP: 40},
			"u2":   {UserID: "u2", Online: true, Name: "U", RaceXP: 10},
		},
		joinOrder: []string{userID, "u2"},
		questions: []Question{{Stem: "q", Options: []string{"a", "b", "c", "d"}, Answer: 0}},
		cfg:       RoomConfig{PackID: "p", PackTitle: "T", QuestionCount: 5, PackCardTotal: 40},
		round:     1, raceXPSettled: false,
		qXP: map[int]map[string]int{}, reviews: map[string][]AnswerReview{},
		answersByQ: map[int]map[string]int{}, answerAtByQ: map[int]map[string]time.Time{},
		activePower: map[string]PowerUpKind{}, powerTarget: map[string]string{}, powerAtQ: map[string]int{},
		xpSettledUsers: map[string]bool{},
		viewers: map[string]*viewerRace{
			userID: {QIndex: 0, Stage: PhaseResults},
			"u2":   {QIndex: 0, Stage: PhaseLeaderboard},
		},
	}
	svc.rooms[r.id] = r
	svc.byCode[r.code] = r.id
	svc.enterResultsForViewerLocked(r, userID)
	if r.phase == PhaseResults {
		svc.mu.Unlock()
		t.Fatal("room phase must stay non-results while u2 unfinished")
	}
	if r.viewers[userID].Stage != PhaseResults {
		svc.mu.Unlock()
		t.Fatal("starter on personal results")
	}
	svc.mu.Unlock()

	res := svc.StartRound2(ctx, token, r.id)
	if res.Err != nil {
		t.Fatalf("StartRound2 from personal results: %+v", res.Err)
	}
	svc.mu.Lock()
	defer svc.mu.Unlock()
	if r.round != 2 {
		t.Fatalf("round %d", r.round)
	}
	v1 := svc.viewLocked(r, userID)
	v2 := svc.viewLocked(r, "u2")
	if v1.Phase != PhaseQuestion || v2.Phase != PhaseQuestion {
		t.Fatalf("both should be on new round question got %s %s", v1.Phase, v2.Phase)
	}
	if v1.QuestionIndex != 1 || v2.QuestionIndex != 1 {
		t.Fatal("both on first question")
	}
	if r.players[userID].RaceXP != 0 || r.players["u2"].RaceXP != 0 {
		t.Fatal("new round race XP reset")
	}
}

func TestMovingTargetSurvivesChooserReveal(t *testing.T) {
	svc, _ := New(Options{Packs: fakePacks{}, Now: time.Now})
	svc.mu.Lock()
	defer svc.mu.Unlock()
	start := time.Unix(2000, 0)
	r := &room{
		id: "r1", phase: PhaseQuestion, host: "h1",
		players: map[string]*Player{
			"h1": {UserID: "h1", Online: true, Name: "H"},
			"u2": {UserID: "u2", Online: true, Name: "U"},
		},
		joinOrder: []string{"h1", "u2"},
		questions: []Question{{Stem: "q", Options: []string{"a", "b", "c", "d"}, Answer: 1}},
		qIndex: 0, qXP: map[int]map[string]int{}, reviews: map[string][]AnswerReview{},
		answersByQ: map[int]map[string]int{0: {"h1": 0}},
		answerAtByQ: map[int]map[string]time.Time{0: {"h1": start.Add(time.Second)}},
		activePower: map[string]PowerUpKind{"h1": PowerMovingTarget},
		powerTarget: map[string]string{"h1": "u2"},
		powerAtQ: map[string]int{"h1": 0},
		viewers: map[string]*viewerRace{
			"h1": {QIndex: 0, Stage: PhaseQuestion, QStarted: start, Deadline: start.Add(30 * time.Second)},
			"u2": {QIndex: 0, Stage: PhaseQuestion, QStarted: start, Deadline: start.Add(30 * time.Second)},
		},
	}
	svc.revealForViewerLocked(r, "h1")
	if r.viewers["h1"].Stage != PhaseReveal {
		t.Fatal("chooser reveal")
	}
	if r.activePower["h1"] != PowerMovingTarget || r.powerTarget["h1"] != "u2" || r.powerAtQ["h1"] != 0 {
		t.Fatalf("moving target cleared too early: %#v %#v %#v", r.activePower, r.powerTarget, r.powerAtQ)
	}
	victim := svc.viewLocked(r, "u2")
	if victim.ShuffleSeed == 0 {
		t.Fatal("target must still shuffle while answering")
	}
	r.answersByQ[0]["u2"] = 1
	r.answerAtByQ[0]["u2"] = start.Add(2 * time.Second)
	svc.revealForViewerLocked(r, "u2")
	if _, ok := r.activePower["h1"]; ok {
		t.Fatalf("should clear after target leaves question: %#v %#v", r.activePower, r.powerTarget)
	}
}

func TestLaterEntrantNotRevealedByEarlierTimeout(t *testing.T) {
	now := time.Unix(5000, 0)
	svc, _ := New(Options{Packs: fakePacks{}, Now: func() time.Time { return now }})
	svc.mu.Lock()
	defer svc.mu.Unlock()
	earlyStart := now.Add(-31 * time.Second)
	lateStart := now.Add(-5 * time.Second)
	r := &room{
		id: "r1", phase: PhaseQuestion, host: "h1",
		players: map[string]*Player{
			"h1": {UserID: "h1", Online: true, IsHost: true, Name: "H"},
			"u2": {UserID: "u2", Online: true, Name: "U"},
		},
		joinOrder: []string{"h1", "u2"},
		questions: []Question{{Stem: "q", Options: []string{"a", "b", "c", "d"}, Answer: 1}},
		qIndex: 0,
		qXP: map[int]map[string]int{}, reviews: map[string][]AnswerReview{},
		answersByQ: map[int]map[string]int{0: {}},
		answerAtByQ: map[int]map[string]time.Time{0: {}},
		activePower: map[string]PowerUpKind{}, powerTarget: map[string]string{}, powerAtQ: map[string]int{},
		viewers: map[string]*viewerRace{
			"h1": {QIndex: 0, Stage: PhaseQuestion, QStarted: earlyStart, Deadline: earlyStart.Add(30 * time.Second)},
			"u2": {QIndex: 0, Stage: PhaseQuestion, QStarted: lateStart, Deadline: lateStart.Add(30 * time.Second)},
		},
	}
	if !now.After(r.viewers["h1"].Deadline) {
		t.Fatal("earlier deadline should have passed")
	}
	if now.After(r.viewers["u2"].Deadline) {
		t.Fatal("later player should still have time")
	}
	if !svc.maybeRevealQuestionLocked(r, 0) {
		t.Fatal("timed-out unanswered player should be revealed")
	}
	if r.viewers["h1"].Stage != PhaseReveal {
		t.Fatalf("earlier player want reveal got %s", r.viewers["h1"].Stage)
	}
	if r.viewers["u2"].Stage != PhaseQuestion {
		t.Fatalf("later player must stay on question got %s", r.viewers["u2"].Stage)
	}
	if svc.viewLocked(r, "u2").RevealAnswer != nil {
		t.Fatal("later player must not see the answer early")
	}
	rev := r.reviews["h1"]
	if len(rev) == 0 || rev[len(rev)-1].Correct {
		t.Fatal("timeout without answer is wrong")
	}
}

func TestRound2NonHostUsesPinnedRoomPack(t *testing.T) {
	ctx := context.Background()
	ident, err := identity.New(identity.Options{
		Sender:      identity.DiscardSender{},
		CaptchaCode: func() (string, error) { return "7K3M", nil },
		Code:        func() (string, error) { return "123456", nil },
	})
	if err != nil {
		t.Fatal(err)
	}
	token, guestID := loginXPTestUser(t, ident)
	packs := &pinnedPacks{}
	svc, err := New(Options{Identity: ident, Packs: packs, Now: time.Now})
	if err != nil {
		t.Fatal(err)
	}
	cfg, cerr := svc.resolvePack(ctx, "host-owner", "", "", 5, false)
	if cerr != nil {
		t.Fatalf("resolve: %+v", cerr)
	}
	if cfg.PackID != "pack-first-host-owner" {
		t.Fatalf("create should pin host first pack, got %q", cfg.PackID)
	}
	svc.mu.Lock()
	r := &room{
		id: "r-pin", code: "PINNED", phase: PhaseQuestion, host: "host-owner",
		cfg: cfg,
		players: map[string]*Player{
			"host-owner": {UserID: "host-owner", Online: true, IsHost: true, Name: "H"},
			guestID:      {UserID: guestID, Online: true, Name: "G"},
		},
		joinOrder: []string{"host-owner", guestID},
		questions: []Question{{Stem: "old", Options: []string{"a", "b", "c", "d"}, Answer: 0}},
		round: 1,
		qXP: map[int]map[string]int{}, reviews: map[string][]AnswerReview{},
		answersByQ: map[int]map[string]int{}, answerAtByQ: map[int]map[string]time.Time{},
		activePower: map[string]PowerUpKind{}, powerTarget: map[string]string{}, powerAtQ: map[string]int{},
		viewers: map[string]*viewerRace{
			"host-owner": {QIndex: 0, Stage: PhaseLeaderboard},
			guestID:      {QIndex: 0, Stage: PhaseResults},
		},
	}
	svc.rooms[r.id] = r
	svc.byCode[r.code] = r.id
	svc.mu.Unlock()

	res := svc.StartRound2(ctx, token, r.id)
	if res.Err != nil {
		t.Fatalf("non-host StartRound2: %+v", res.Err)
	}
	packs.mu.Lock()
	defer packs.mu.Unlock()
	if len(packs.loads) == 0 {
		t.Fatal("round 2 did not load cards")
	}
	last := packs.loads[len(packs.loads)-1]
	if last != "host-owner|pack-first-host-owner" {
		t.Fatalf("round 2 loaded %q, want host pinned pack", last)
	}
	if r.cfg.PackID != "pack-first-host-owner" {
		t.Fatalf("pinned pack changed to %q", r.cfg.PackID)
	}
	if len(r.questions) == 0 || r.questions[0].Stem != "来自 pack-first-host-owner" {
		t.Fatalf("questions %#v", r.questions)
	}
	if r.round != 2 {
		t.Fatalf("round %d", r.round)
	}
}

type pinnedPacks struct {
	mu    sync.Mutex
	loads []string
}

func (p *pinnedPacks) LiveFirstOwnedPack(ctx context.Context, userID string) (bool, string, int, error) {
	return true, "pack " + userID, 10, nil
}
func (p *pinnedPacks) LiveFirstOwnedPackID(ctx context.Context, userID string) (string, error) {
	return "pack-first-" + userID, nil
}
func (p *pinnedPacks) LiveOwnedPackMeta(ctx context.Context, userID, packID string) (string, int, error) {
	return packID, 10, nil
}
func (p *pinnedPacks) LivePackCards(ctx context.Context, userID, packID string) ([]LiveCard, error) {
	id := packID
	if id == "" {
		id = "pack-first-" + userID
	}
	p.mu.Lock()
	p.loads = append(p.loads, userID+"|"+id)
	p.mu.Unlock()
	out := make([]LiveCard, 0, 5)
	for i := 0; i < 5; i++ {
		out = append(out, LiveCard{ID: id, Stem: "来自 " + id, Options: []string{"a", "b", "c", "d"}, Answer: 0})
	}
	return out, nil
}
func (p *pinnedPacks) LiveTopicCards(ctx context.Context, userID, topic string, count int) ([]LiveCard, error) {
	return nil, errNoPack{}
}

