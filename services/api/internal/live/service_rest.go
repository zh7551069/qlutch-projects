package live

import (
	"strings"
	"context"
	"encoding/json"
	"time"
)

func (s *Service) Get(ctx context.Context, token, roomID string) Result {
	account, aerr := s.account(ctx, token)
	if aerr != nil {
		return Result{Err: aerr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	r := s.rooms[roomID]
	if r == nil {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	if _, ok := r.players[account.UserID]; !ok {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	return okJSON(s.viewLocked(r, account.UserID))
}

func (s *Service) UpdateConfig(ctx context.Context, token, roomID string, raw []byte) Result {
	account, aerr := s.account(ctx, token)
	if aerr != nil {
		return Result{Err: aerr}
	}
	var body struct {
		PackID            string "json:\"pack_id\""
		PackTitle         string "json:\"pack_title\""
		QuestionCount     int    "json:\"question_count\""
		SkipInterruptions bool   "json:\"skip_interruptions\""
		AnyTopic          string "json:\"any_topic\""
	}
	if err := json.Unmarshal(raw, &body); err != nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	r := s.rooms[roomID]
	if r == nil {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	if r.host != account.UserID || r.phase != PhaseLobby {
		return Result{Err: codeErr("LIVE_NOT_HOST")}
	}
	n := body.QuestionCount
	if n == 0 {
		n = r.cfg.QuestionCount
	}
	packID := body.PackID
	// Lobby edits often omit pack_id. Keep the pack already pinned on this room
	// unless the host explicitly selects another pack or switches to any-topic.
	if packID == "" && strings.TrimSpace(body.AnyTopic) == "" && strings.TrimSpace(r.cfg.AnyTopic) == "" && r.cfg.PackID != "" {
		packID = r.cfg.PackID
	}
	cfg, cerr := s.resolvePack(ctx, account.UserID, packID, body.AnyTopic, n, body.SkipInterruptions)
	if cerr != nil {
		return Result{Err: cerr}
	}
	if body.PackTitle != "" {
		cfg.PackTitle = body.PackTitle
	}
	r.cfg = cfg
	r.seq++
	view := s.viewLocked(r, account.UserID)
	s.hub.Publish(r.id, Event{Seq: r.seq, Type: "room", Room: view})
	return okJSON(view)
}

func (s *Service) Start(ctx context.Context, token, roomID string) Result {
	account, aerr := s.account(ctx, token)
	if aerr != nil {
		return Result{Err: aerr}
	}
	s.mu.Lock()
	r := s.rooms[roomID]
	if r == nil {
		s.mu.Unlock()
		return Result{Err: codeErr("NOT_FOUND")}
	}
	if r.host != account.UserID {
		s.mu.Unlock()
		return Result{Err: codeErr("LIVE_NOT_HOST")}
	}
	if r.phase != PhaseLobby {
		s.mu.Unlock()
		return Result{Err: codeErr("CONFLICT")}
	}
	onlineOthers := 0
	for id, p := range r.players {
		if id != r.host && p.Online {
			onlineOthers++
		}
	}
	if onlineOthers < 1 {
		s.mu.Unlock()
		return Result{Err: codeErr("LIVE_NEED_OPPONENT")}
	}
	cfg := r.cfg
	hostID := r.host
	s.mu.Unlock()
	cfg, perr := s.pinRoomPack(ctx, hostID, cfg)
	if perr != nil {
		return Result{Err: perr}
	}
	questions, qerr := s.loadQuestions(ctx, hostID, cfg)
	if qerr != nil {
		return Result{Err: qerr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	r = s.rooms[roomID]
	if r == nil || r.phase != PhaseLobby || r.host != account.UserID {
		return Result{Err: codeErr("CONFLICT")}
	}
	r.cfg = cfg
	r.questions = questions
	r.qIndex = 0
	for _, p := range r.players {
		p.RaceXP = 0
	}
	r.raceXPSettled = false
	r.aborted = false
	r.correctCardIDs = map[string]struct{}{}
	r.qXP = map[int]map[string]int{}
	r.reviews = map[string][]AnswerReview{}
	r.activePower = map[string]PowerUpKind{}
	r.powerTarget = map[string]string{}
	s.enterQuestionLocked(r)
	r.seq++
	view := s.viewLocked(r, account.UserID)
	s.hub.Publish(r.id, Event{Seq: r.seq, Type: "room", Room: view})
	return okJSON(view)
}

func (s *Service) Answer(ctx context.Context, token, roomID string, raw []byte) Result {
	account, aerr := s.account(ctx, token)
	if aerr != nil {
		return Result{Err: aerr}
	}
	var body struct {
		Choice int `json:"choice"`
	}
	if err := json.Unmarshal(raw, &body); err != nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	r := s.rooms[roomID]
	if r == nil || !s.raceActiveLocked(r) {
		return Result{Err: codeErr("CONFLICT")}
	}
	p := r.players[account.UserID]
	if p == nil || !p.Online {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	vs := s.viewerOf(r, account.UserID)
	if vs.Stage != PhaseQuestion {
		return Result{Err: codeErr("CONFLICT")}
	}
	qIdx := vs.QIndex
	s.ensureAnswerMaps(r, qIdx)
	if _, answered := r.answersByQ[qIdx][account.UserID]; answered {
		return Result{Err: codeErr("CONFLICT")}
	}
	if qIdx < 0 || qIdx >= len(r.questions) {
		return Result{Err: codeErr("CONFLICT")}
	}
	q := r.questions[qIdx]
	if body.Choice < 0 || body.Choice >= len(q.Options) {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	for _, g := range s.greyedForViewerLocked(r, account.UserID, qIdx) {
		if g == body.Choice {
			return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
		}
	}
	now := s.now()
	r.answersByQ[qIdx][account.UserID] = body.Choice
	r.answerAtByQ[qIdx][account.UserID] = now
	// Keep legacy maps pointed at this question for debug.
	r.answers = r.answersByQ[qIdx]
	r.answerAt = r.answerAtByQ[qIdx]
	s.settleBetsWaitingOnTargetLocked(r, account.UserID, qIdx)
	s.maybeRevealQuestionLocked(r, qIdx)
	r.seq++
	view := s.viewLocked(r, account.UserID)
	s.hub.Publish(r.id, Event{Seq: r.seq, Type: "room", Room: view})
	return okJSON(view)
}

func (s *Service) Advance(ctx context.Context, token, roomID string) Result {
	account, aerr := s.account(ctx, token)
	if aerr != nil {
		return Result{Err: aerr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	r := s.rooms[roomID]
	if r == nil {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	if _, ok := r.players[account.UserID]; !ok {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	if !s.advanceViewerLocked(r, account.UserID) {
		return Result{Err: codeErr("CONFLICT")}
	}
	r.seq++
	view := s.viewLocked(r, account.UserID)
	s.hub.Publish(r.id, Event{Seq: r.seq, Type: "room", Room: view})
	return okJSON(view)
}

func (s *Service) SelectPower(ctx context.Context, token, roomID string, raw []byte) Result {
	account, aerr := s.account(ctx, token)
	if aerr != nil {
		return Result{Err: aerr}
	}
	var body struct {
		Kind PowerUpKind `json:"kind"`
	}
	if err := json.Unmarshal(raw, &body); err != nil || (body.Kind != PowerFiftyFifty && body.Kind != PowerMovingTarget) {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	r := s.rooms[roomID]
	if r == nil {
		return Result{Err: codeErr("CONFLICT")}
	}
	vs := s.viewerOf(r, account.UserID)
	if vs.Stage != PhasePowerUp {
		return Result{Err: codeErr("CONFLICT")}
	}
	if r.powerSelected == nil {
		r.powerSelected = map[string]PowerUpKind{}
	}
	r.powerSelected[account.UserID] = body.Kind
	// Selecting completes this viewer's power phase immediately; do not wipe others.
	s.finishPowerForViewerLocked(r, account.UserID)
	r.seq++
	view := s.viewLocked(r, account.UserID)
	s.hub.Publish(r.id, Event{Seq: r.seq, Type: "room", Room: view})
	return okJSON(view)
}

func (s *Service) SelectBet(ctx context.Context, token, roomID string, raw []byte) Result {
	account, aerr := s.account(ctx, token)
	if aerr != nil {
		return Result{Err: aerr}
	}
	var body struct {
		Amount  int   `json:"amount"`
		Correct *bool `json:"predict_correct"`
	}
	if err := json.Unmarshal(raw, &body); err != nil || body.Correct == nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	body.Amount = clampBet(body.Amount)
	s.mu.Lock()
	defer s.mu.Unlock()
	r := s.rooms[roomID]
	if r == nil {
		return Result{Err: codeErr("CONFLICT")}
	}
	vs := s.viewerOf(r, account.UserID)
	if vs.Stage != PhaseBet {
		return Result{Err: codeErr("CONFLICT")}
	}
	target := s.betTargetLocked(r, account.UserID)
	if r.betSelected == nil {
		r.betSelected = map[string]Bet{}
	}
	r.betSelected[account.UserID] = Bet{Amount: body.Amount, Correct: body.Correct, TargetID: target}
	s.finishBetForViewerLocked(r, account.UserID)
	r.seq++
	view := s.viewLocked(r, account.UserID)
	s.hub.Publish(r.id, Event{Seq: r.seq, Type: "room", Room: view})
	return okJSON(view)
}

func (s *Service) Leave(ctx context.Context, token, roomID string) Result {
	account, aerr := s.account(ctx, token)
	if aerr != nil {
		return Result{Err: aerr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	r := s.rooms[roomID]
	if r == nil {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	p := r.players[account.UserID]
	if p == nil {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	p.Online = false
	now := s.now()
	r.leave = append(r.leave, LeaveNotice{Name: p.Name, AtMS: now.UnixMilli(), Text: p.Name + " 离开了游戏"})
	online := 0
	for _, pl := range r.players {
		if pl.Online {
			online++
		}
	}
	if r.phase != PhaseLobby && r.phase != PhaseResults && r.phase != PhaseAborted && online < 2 {
		r.phase = PhaseAborted
		r.aborted = true
		r.deadline = time.Time{}
	}
	r.seq++
	view := s.viewLocked(r, account.UserID)
	s.hub.Publish(r.id, Event{Seq: r.seq, Type: "room", Room: view})
	return okJSON(view)
}

func (s *Service) StartRound2(ctx context.Context, token, roomID string) Result {
	account, aerr := s.account(ctx, token)
	if aerr != nil {
		return Result{Err: aerr}
	}
	s.mu.Lock()
	r := s.rooms[roomID]
	if r == nil {
		s.mu.Unlock()
		return Result{Err: codeErr("CONFLICT")}
	}
	p := r.players[account.UserID]
	if p == nil || !p.Online {
		s.mu.Unlock()
		return Result{Err: codeErr("CONFLICT")}
	}
	// Any player on personal results may start round 2; also allow when the
	// shared room is already on results (legacy/all-finished path).
	vs := s.viewerOf(r, account.UserID)
	if vs.Stage != PhaseResults && r.phase != PhaseResults {
		s.mu.Unlock()
		return Result{Err: codeErr("CONFLICT")}
	}
	if vs.Stage != PhaseResults {
		vs.Stage = PhaseResults
	}
	onlineOthers := 0
	for id, p := range r.players {
		if id != account.UserID && p.Online {
			onlineOthers++
		}
	}
	if onlineOthers < 1 {
		s.mu.Unlock()
		return Result{Err: codeErr("LIVE_NEED_OPPONENT")}
	}
	s.retryFailedXPCreditsLocked(r.id)
	for _, p := range r.players {
		p.RaceXP = 0
		p.Choice = nil
		p.Correct = nil
	}
	cfg := r.cfg
	hostID := r.host
	s.mu.Unlock()
	cfg, perr := s.pinRoomPack(ctx, hostID, cfg)
	if perr != nil {
		return Result{Err: perr}
	}
	// Draw from the pack pinned on this room, owned by the host, even if a non-host starts round 2.
	questions, qerr := s.loadQuestions(ctx, hostID, cfg)
	if qerr != nil {
		return Result{Err: qerr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	r = s.rooms[roomID]
	if r == nil {
		return Result{Err: codeErr("CONFLICT")}
	}
	r.cfg = cfg
	// Starter must still be on results; another starter may have reset the room.
	vs = s.viewerOf(r, account.UserID)
	if vs.Stage != PhaseResults && r.phase != PhaseResults {
		return Result{Err: codeErr("CONFLICT")}
	}
	if vs.Stage != PhaseResults {
		vs.Stage = PhaseResults
	}
	r.questions = questions
	r.qIndex = 0
	r.round = r.currentRound() + 1
	r.raceXPSettled = false
	r.aborted = false
	r.correctCardIDs = map[string]struct{}{}
	r.qXP = map[int]map[string]int{}
	r.reviews = map[string][]AnswerReview{}
	r.activePower = map[string]PowerUpKind{}
	r.powerTarget = map[string]string{}
	r.powerAtQ = map[string]int{}
	r.betSelected = map[string]Bet{}
	r.powerSelected = map[string]PowerUpKind{}
	r.interstitialStep = map[string]int{}
	r.xpSettledUsers = map[string]bool{}
	// Resets every online player onto the new round's first question.
	s.enterQuestionLocked(r)
	r.seq++
	view := s.viewLocked(r, account.UserID)
	s.hub.Publish(r.id, Event{Seq: r.seq, Type: "room", Room: view})
	return okJSON(view)
}


func (s *Service) ReturnToLobby(ctx context.Context, token, roomID string) Result {
	account, aerr := s.account(ctx, token)
	if aerr != nil {
		return Result{Err: aerr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	r := s.rooms[roomID]
	if r == nil {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	if _, ok := r.players[account.UserID]; !ok {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	if r.phase != PhaseAborted {
		return Result{Err: codeErr("CONFLICT")}
	}
	// Return to the same Live lobby without exiting the racing flow.
	r.phase = PhaseLobby
	r.aborted = false
	r.questions = nil
	r.qIndex = 0
	r.deadline = time.Time{}
	r.questionStarted = time.Time{}
	r.answers = map[string]int{}
	r.answerAt = map[string]time.Time{}
	r.powerSelected = map[string]PowerUpKind{}
	r.activePower = map[string]PowerUpKind{}
	r.powerTarget = map[string]string{}
	r.betSelected = map[string]Bet{}
	r.interstitialStep = map[string]int{}
	r.viewers = map[string]*viewerRace{}
	r.answersByQ = map[int]map[string]int{}
	r.answerAtByQ = map[int]map[string]time.Time{}
	r.powerAtQ = map[string]int{}
	r.xpSettledUsers = map[string]bool{}
	r.correctCardIDs = map[string]struct{}{}
	r.qXP = map[int]map[string]int{}
	r.reviews = map[string][]AnswerReview{}
	r.raceXPSettled = false
	for _, p := range r.players {
		p.RaceXP = 0
		p.Choice = nil
		p.Correct = nil
		p.QTimeMs = 0
	}
	r.seq++
	view := s.viewLocked(r, account.UserID)
	s.hub.Publish(r.id, Event{Seq: r.seq, Type: "room", Room: view})
	return okJSON(view)
}
