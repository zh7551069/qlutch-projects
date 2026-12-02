package knowledge

import (
	"context"
	"net/http"
	"time"

	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

// TestingSetClock replaces the clock used by practice quota days and focus cooldown.
func (s *Service) TestingSetClock(now func() time.Time) {
	if s == nil || now == nil {
		return
	}
	s.mu.Lock()
	s.now = now
	s.mu.Unlock()
}

type genBody struct {
	NodeID *string `json:"node_id"`
}

type sessionBody struct {
	NodeID string `json:"node_id"`
}

type answerBody struct {
	CardID   string   `json:"card_id"`
	Selected []string `json:"selected_option_ids"`
	Action   string   `json:"action"`
}

type cardRefBody struct {
	CardID string `json:"card_id"`
}

type followupBody struct {
	CardID   string `json:"card_id"`
	Question string `json:"question"`
}

type focusSkipBody struct {
	Method string `json:"method"`
}

func (s *Service) CreatePracticeGeneration(ctx context.Context, accessToken, idemKey, packID string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	if !validIdempotencyKey(idemKey) {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	canon, err := canonicalJSON(raw)
	if err != nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	var body genBody
	if decErr := decodeObject(raw, &body); decErr != nil {
		return Result{Err: decErr}
	}
	if body.NodeID != nil && *body.NodeID == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	hash := bodyHash(canon)
	s.mu.Lock()
	defer s.mu.Unlock()
	if replay, ok := s.replayPractice(ctx, account.UserID, opPracticeGen, idemKey, hash); ok {
		return replay
	}
	if _, err := s.ownedPack(ctx, account, packID); err != nil {
		return Result{Err: err}
	}
	nodes, err := s.store.MapNodes(ctx, packID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if !enterableNodes(nodes) {
		return Result{Err: codeErr("PRACTICE_MAP_NOT_READY")}
	}
	targets, targetErr := practiceTargets(nodes, body.NodeID)
	if targetErr != nil {
		return Result{Err: targetErr}
	}
	active, err := s.store.ActivePracticeGen(ctx, packID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if active != nil {
		return Result{Err: &Error{Code: "CONFLICT", Message: "已有进行中的题卡生成"}}
	}
	var fresh []practiceCard
	counts := make([]practiceNodeCount, 0, len(targets))
	for _, node := range targets {
		existing, err := s.store.ListPracticeCards(ctx, packID, node.ID)
		if err != nil {
			return Result{Err: codeErr("INTERNAL")}
		}
		if len(existing) == 0 {
			built := buildPracticeCards(packID, node.ID, node.Title)
			fresh = append(fresh, built...)
			counts = append(counts, practiceNodeCount{NodeID: node.ID, ExamPointCount: len(built), PracticeCardCount: len(built)})
			continue
		}
		counts = append(counts, practiceNodeCount{NodeID: node.ID, ExamPointCount: len(existing), PracticeCardCount: len(existing)})
	}
	filter := ""
	if body.NodeID != nil {
		filter = *body.NodeID
	}
	if len(fresh) == 0 {
		latest, err := s.store.LatestSucceededPracticeGen(ctx, packID)
		if err != nil {
			return Result{Err: codeErr("INTERNAL")}
		}
		if latest != nil {
			result := s.marshal(http.StatusOK, generationView(*latest, account))
			return s.rememberPractice(ctx, account.UserID, opPracticeGen, idemKey, hash, result)
		}
	}
	status := http.StatusAccepted
	if len(fresh) == 0 {
		status = http.StatusOK
	}
	job := practiceGenJob{
		ID:         newID("pgn_"),
		PackID:     packID,
		UserID:     account.UserID,
		Status:     "succeeded",
		NodeFilter: filter,
		Counts:     counts,
		CreatedAt:  s.now(),
	}
	result := s.marshal(status, generationView(job, account))
	if result.Err != nil {
		return result
	}
	idem := s.practiceIdem(account.UserID, opPracticeGen, idemKey, hash, result)
	if err := s.store.SavePracticeGen(ctx, job, fresh, idem); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return result
}

func (s *Service) PracticeGeneration(ctx context.Context, accessToken, jobID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	job, err := s.store.FindPracticeGen(ctx, jobID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if job == nil || job.UserID != account.UserID {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	return s.marshal(http.StatusOK, generationView(*job, account))
}

func (s *Service) CreatePracticeSession(ctx context.Context, accessToken, idemKey, packID string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	if !validIdempotencyKey(idemKey) {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	canon, err := canonicalJSON(raw)
	if err != nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	var body sessionBody
	if decErr := decodeObject(raw, &body); decErr != nil {
		return Result{Err: decErr}
	}
	if body.NodeID == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	hash := bodyHash(canon)
	s.mu.Lock()
	defer s.mu.Unlock()
	if replay, ok := s.replayPractice(ctx, account.UserID, opPracticeStart, idemKey, hash); ok {
		return replay
	}
	if _, err := s.ownedPack(ctx, account, packID); err != nil {
		return Result{Err: err}
	}
	nodes, err := s.store.MapNodes(ctx, packID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	day := s.practiceDay()
	active, err := s.store.ActivePracticeSession(ctx, account.UserID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if active != nil {
		if active.PackID == packID && active.NodeID == body.NodeID {
			s.touchElapsed(active)
			result := s.sessionResult(ctx, account, active, day, http.StatusOK)
			return s.rememberPractice(ctx, account.UserID, opPracticeStart, idemKey, hash, result)
		}
		return Result{Err: &Error{Code: "CONFLICT", Message: "还有一组练习没做完"}}
	}
	current := currentPointID(nodes)
	if current == "" {
		return Result{Err: codeErr("PRACTICE_NO_CURRENT_NODE")}
	}
	if body.NodeID != current {
		return Result{Err: codeErr("PRACTICE_NODE_NOT_CURRENT")}
	}
	cards, err := s.store.ListPracticeCards(ctx, packID, body.NodeID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if len(cards) == 0 {
		return Result{Err: codeErr("PRACTICE_NO_CARDS")}
	}
	if locked, err := s.focusLocked(ctx, account.UserID); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	} else if locked {
		return Result{Err: codeErr("PRACTICE_FOCUS_COOLDOWN")}
	}
	quota, err := s.store.PracticeQuota(ctx, account.UserID, day)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if quota.Practice >= practiceDailyLimit {
		return Result{Err: codeErr("PRACTICE_QUOTA_EXHAUSTED")}
	}
	session := practiceSession{
		ID:        newID("psn_"),
		UserID:    account.UserID,
		PackID:    packID,
		NodeID:    body.NodeID,
		Status:    "in_progress",
		Focus:     practiceFocusStart,
		StartedAt: s.now(),
		Cards:     cards,
		Hints:     map[string]string{},
		Solutions: map[string]string{},
	}
	quota.Practice++
	result := s.sessionResultWithQuota(ctx, account, &session, quota, http.StatusCreated)
	if result.Err != nil {
		return result
	}
	idem := s.practiceIdem(account.UserID, opPracticeStart, idemKey, hash, result)
	if err := s.store.CreatePracticeSession(ctx, session, day, practiceDailyLimit, idem); err != nil {
		if err == errQuota {
			return Result{Err: codeErr("PRACTICE_QUOTA_EXHAUSTED")}
		}
		if err == errConflict {
			return Result{Err: &Error{Code: "CONFLICT", Message: "还有一组练习没做完"}}
		}
		return Result{Err: codeErr("INTERNAL")}
	}
	return result
}

func (s *Service) ActivePracticeSession(ctx context.Context, accessToken, packID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	if _, err := s.ownedPack(ctx, account, packID); err != nil {
		return Result{Err: err}
	}
	active, err := s.store.ActivePracticeSession(ctx, account.UserID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	view := activeSessionView{PackID: packID, Account: accountOf(account), NextStep: account.NextStep}
	if active != nil && active.PackID == packID {
		s.touchElapsed(active)
		session, err := s.sessionView(ctx, account, active, s.practiceDay())
		if err != nil {
			return Result{Err: codeErr("INTERNAL")}
		}
		view.Session = &session
	}
	return s.marshal(http.StatusOK, view)
}

func (s *Service) PracticeSession(ctx context.Context, accessToken, sessionID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	session, err := s.ownedSession(ctx, account, sessionID)
	if err != nil {
		return Result{Err: err}
	}
	s.touchElapsed(session)
	return s.sessionResult(ctx, account, session, s.practiceDay(), http.StatusOK)
}

func (s *Service) SubmitPracticeAnswer(ctx context.Context, accessToken, idemKey, sessionID string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	if !validIdempotencyKey(idemKey) {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	canon, err := canonicalJSON(raw)
	if err != nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	var body answerBody
	if decErr := decodeObject(raw, &body); decErr != nil {
		return Result{Err: decErr}
	}
	hash := bodyHash(canon)
	s.mu.Lock()
	defer s.mu.Unlock()
	if replay, ok := s.replayPractice(ctx, account.UserID, opPracticeAnswer, idemKey, hash); ok {
		return replay
	}
	session, ownErr := s.ownedSession(ctx, account, sessionID)
	if ownErr != nil {
		return Result{Err: ownErr}
	}
	if session.Status == "completed" {
		return Result{Err: codeErr("PRACTICE_SESSION_NOT_ACTIVE")}
	}
	if session.Status == "focus_exhausted" {
		locked, err := s.focusLocked(ctx, account.UserID)
		if err != nil {
			return Result{Err: codeErr("INTERNAL")}
		}
		if locked {
			return Result{Err: codeErr("PRACTICE_FOCUS_COOLDOWN")}
		}
		session.Status = "in_progress"
	}
	s.touchElapsed(session)
	current, ok := session.currentCard()
	if !ok || current.ID != body.CardID {
		return Result{Err: codeErr("PRACTICE_CARD_NOT_CURRENT")}
	}
	if _, done := session.answerFor(current.ID); done {
		return Result{Err: codeErr("PRACTICE_CARD_NOT_CURRENT")}
	}
	if selectionErr := validateSelection(current, body.Selected); selectionErr != nil {
		return Result{Err: selectionErr}
	}
	last := current.Position == session.Cards[len(session.Cards)-1].Position
	if (body.Action == "next" && last) || (body.Action == "submit" && !last) || (body.Action != "next" && body.Action != "submit") {
		return Result{Err: codeErr("PRACTICE_ACTION_MISMATCH")}
	}
	correct, verdicts := gradePracticeCard(current, body.Selected)
	var cooldown *time.Time
	if correct {
		session.Combo++
		if session.Combo > session.MaxCombo {
			session.MaxCombo = session.Combo
		}
	} else {
		session.Combo = 0
		if session.Focus > 0 {
			session.Focus--
		}
		if session.Focus == 0 {
			ends := s.now().Add(practiceFocusCooldown)
			cooldown = &ends
			session.CooldownEnds = &ends
			session.Status = "focus_exhausted"
		}
	}
	session.Answers = append(session.Answers, practiceAnswer{
		CardID: current.ID, Selected: append([]string(nil), body.Selected...), Correct: correct,
		CorrectIDs: append([]string(nil), current.CorrectIDs...), Verdicts: verdicts,
	})
	var crystal string
	if last {
		session.Status = "completed"
		session.CheckIn = true
		crystal = crystalHalfCleared
		if sessionCorrectCount(session) == len(session.Cards) {
			crystal = crystalMastered
		}
		session.Crystal = crystal
	}
	day := s.practiceDay()
	response := s.answerView(account, session, current, body, correct, verdicts, last)
	result := s.marshal(http.StatusOK, response)
	if result.Err != nil {
		return result
	}
	idem := s.practiceIdem(account.UserID, opPracticeAnswer, idemKey, hash, result)
	if err := s.store.SavePracticeSession(ctx, *session, day, practiceDailyLimit, practiceQuota{}, cooldown, crystal, idem); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return result
}

func (s *Service) CreatePracticeHint(ctx context.Context, accessToken, idemKey, sessionID string, raw []byte) Result {
	return s.withPracticeCard(ctx, accessToken, idemKey, opPracticeHint, sessionID, raw, func(account identity.AccountSnapshot, session *practiceSession, card practiceCard) Result {
		if text, ok := session.Hints[card.ID]; ok {
			quota, err := s.store.PracticeQuota(ctx, account.UserID, s.practiceDay())
			if err != nil {
				return Result{Err: codeErr("INTERNAL")}
			}
			return s.marshal(http.StatusOK, hintView(card.ID, text, practiceRemaining(quota.Hint), account))
		}
		quota, err := s.store.PracticeQuota(ctx, account.UserID, s.practiceDay())
		if err != nil {
			return Result{Err: codeErr("INTERNAL")}
		}
		if quota.Hint >= practiceDailyLimit {
			return Result{Err: codeErr("PRACTICE_HINT_EXHAUSTED")}
		}
		text := practiceHintText(card)
		if session.Hints == nil {
			session.Hints = map[string]string{}
		}
		session.Hints[card.ID] = text
		quota.Hint++
		result := s.marshal(http.StatusOK, hintView(card.ID, text, practiceRemaining(quota.Hint), account))
		if result.Err != nil {
			return result
		}
		if err := s.store.SavePracticeSession(ctx, *session, s.practiceDay(), practiceDailyLimit, practiceQuota{Hint: 1}, nil, "", nil); err != nil {
			if err == errQuota {
				return Result{Err: codeErr("PRACTICE_HINT_EXHAUSTED")}
			}
			return Result{Err: codeErr("INTERNAL")}
		}
		return result
	})
}

func (s *Service) CreatePracticeSolution(ctx context.Context, accessToken, idemKey, sessionID string, raw []byte) Result {
	return s.withPracticeCard(ctx, accessToken, idemKey, opPracticeSolution, sessionID, raw, func(account identity.AccountSnapshot, session *practiceSession, card practiceCard) Result {
		if text, ok := session.Solutions[card.ID]; ok {
			quota, err := s.store.PracticeQuota(ctx, account.UserID, s.practiceDay())
			if err != nil {
				return Result{Err: codeErr("INTERNAL")}
			}
			return s.marshal(http.StatusOK, solutionView(card.ID, text, practiceRemaining(quota.Solution), account))
		}
		quota, err := s.store.PracticeQuota(ctx, account.UserID, s.practiceDay())
		if err != nil {
			return Result{Err: codeErr("INTERNAL")}
		}
		if quota.Solution >= practiceDailyLimit {
			return Result{Err: codeErr("PRACTICE_SOLUTION_EXHAUSTED")}
		}
		text := practiceSolutionText(card)
		if session.Solutions == nil {
			session.Solutions = map[string]string{}
		}
		session.Solutions[card.ID] = text
		quota.Solution++
		result := s.marshal(http.StatusOK, solutionView(card.ID, text, practiceRemaining(quota.Solution), account))
		if result.Err != nil {
			return result
		}
		if err := s.store.SavePracticeSession(ctx, *session, s.practiceDay(), practiceDailyLimit, practiceQuota{Solution: 1}, nil, "", nil); err != nil {
			if err == errQuota {
				return Result{Err: codeErr("PRACTICE_SOLUTION_EXHAUSTED")}
			}
			return Result{Err: codeErr("INTERNAL")}
		}
		return result
	})
}

func (s *Service) CreatePracticeFollowup(ctx context.Context, accessToken, idemKey, sessionID string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	if !validIdempotencyKey(idemKey) {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	canon, err := canonicalJSON(raw)
	if err != nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	var body followupBody
	if decErr := decodeObject(raw, &body); decErr != nil {
		return Result{Err: decErr}
	}
	if body.CardID == "" || body.Question == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	hash := bodyHash(canon)
	s.mu.Lock()
	defer s.mu.Unlock()
	if replay, ok := s.replayPractice(ctx, account.UserID, opPracticeFollowup, idemKey, hash); ok {
		return replay
	}
	session, ownErr := s.ownedSession(ctx, account, sessionID)
	if ownErr != nil {
		return Result{Err: ownErr}
	}
	card, ok := session.cardByID(body.CardID)
	if !ok {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	previous, ok := session.Solutions[card.ID]
	if !ok {
		return Result{Err: &Error{Code: "CONFLICT", Message: "请先进入完整解答"}}
	}
	text := practiceFollowupText(previous, body.Question)
	session.Solutions[card.ID] = text
	quota, err := s.store.PracticeQuota(ctx, account.UserID, s.practiceDay())
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	result := s.marshal(http.StatusOK, solutionView(card.ID, text, practiceRemaining(quota.Solution), account))
	if result.Err != nil {
		return result
	}
	idem := s.practiceIdem(account.UserID, opPracticeFollowup, idemKey, hash, result)
	if err := s.store.SavePracticeSession(ctx, *session, s.practiceDay(), practiceDailyLimit, practiceQuota{}, nil, "", idem); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return result
}

func (s *Service) PracticeResult(ctx context.Context, accessToken, sessionID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	session, err := s.ownedSession(ctx, account, sessionID)
	if err != nil {
		return Result{Err: err}
	}
	if session.Status != "completed" {
		return Result{Err: codeErr("PRACTICE_SESSION_NOT_COMPLETED")}
	}
	s.touchElapsed(session)
	return s.marshal(http.StatusOK, s.resultView(account, session))
}

func (s *Service) CreatePracticeFocusSkip(ctx context.Context, accessToken, sessionID string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	if _, err := canonicalJSON(raw); err != nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	var body focusSkipBody
	if decErr := decodeObject(raw, &body); decErr != nil {
		return Result{Err: decErr}
	}
	if body.Method != "coins" && body.Method != "vip" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	if _, err := s.ownedSession(ctx, account, sessionID); err != nil {
		return Result{Err: err}
	}
	return Result{Err: codeErr("FEATURE_NOT_STARTED")}
}

func (s *Service) withPracticeCard(ctx context.Context, accessToken, idemKey, op, sessionID string, raw []byte, fn func(identity.AccountSnapshot, *practiceSession, practiceCard) Result) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	if !validIdempotencyKey(idemKey) {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	canon, err := canonicalJSON(raw)
	if err != nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	var body cardRefBody
	if decErr := decodeObject(raw, &body); decErr != nil {
		return Result{Err: decErr}
	}
	if body.CardID == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	hash := bodyHash(canon)
	s.mu.Lock()
	defer s.mu.Unlock()
	if replay, ok := s.replayPractice(ctx, account.UserID, op, idemKey, hash); ok {
		return replay
	}
	session, ownErr := s.ownedSession(ctx, account, sessionID)
	if ownErr != nil {
		return Result{Err: ownErr}
	}
	if session.Status == "completed" {
		return Result{Err: codeErr("PRACTICE_SESSION_NOT_ACTIVE")}
	}
	card, ok := session.cardByID(body.CardID)
	if !ok {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	result := fn(account, session, card)
	if result.Err != nil {
		return result
	}
	return s.rememberPractice(ctx, account.UserID, op, idemKey, hash, result)
}

func (s *Service) replayPractice(ctx context.Context, userID, op, key string, hash [32]byte) (Result, bool) {
	row, err := s.store.FindPracticeIdem(ctx, userID, op, key, s.now())
	if err != nil || row == nil {
		return Result{}, false
	}
	if row.Hash != hash {
		return Result{Err: codeErr("IDEMPOTENCY_KEY_MISMATCH")}, true
	}
	return Result{Status: row.Status, Body: append([]byte(nil), row.Body...)}, true
}

func (s *Service) rememberPractice(ctx context.Context, userID, op, key string, hash [32]byte, result Result) Result {
	if result.Err != nil {
		return result
	}
	idem := s.practiceIdem(userID, op, key, hash, result)
	if idem == nil {
		return result
	}
	if err := s.store.SavePracticeIdem(ctx, userID, op, key, *idem); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return result
}

func (s *Service) practiceIdem(userID, op, key string, hash [32]byte, result Result) *practiceIdem {
	if result.Err != nil || len(result.Body) == 0 {
		return nil
	}
	return &practiceIdem{
		Hash: hash, Status: result.Status, Body: append([]byte(nil), result.Body...),
		Expires: s.now().Add(s.idemTTL), UserID: userID, Op: op, Key: key,
	}
}

func (s *Service) ownedSession(ctx context.Context, account identity.AccountSnapshot, sessionID string) (*practiceSession, *Error) {
	if sessionID == "" {
		return nil, codeErr("NOT_FOUND")
	}
	session, err := s.store.FindPracticeSession(ctx, sessionID)
	if err != nil {
		return nil, codeErr("INTERNAL")
	}
	if session == nil || session.UserID != account.UserID {
		return nil, codeErr("NOT_FOUND")
	}
	return session, nil
}

func (s *Service) focusLocked(ctx context.Context, userID string) (bool, error) {
	ends, err := s.store.FocusEnds(ctx, userID)
	if err != nil || ends == nil {
		return false, err
	}
	return ends.After(s.now()), nil
}

func (s *Service) practiceDay() string {
	return s.now().UTC().Format("2006-01-02")
}

func (s *Service) touchElapsed(session *practiceSession) {
	if session.StartedAt.IsZero() {
		session.StartedAt = s.now()
	}
	ms := s.now().Sub(session.StartedAt).Milliseconds()
	if ms < session.ElapsedMs {
		ms = session.ElapsedMs
	}
	if ms < 0 {
		ms = 0
	}
	session.ElapsedMs = ms
}

func (s *Service) sessionResult(ctx context.Context, account identity.AccountSnapshot, session *practiceSession, day string, status int) Result {
	quota, err := s.store.PracticeQuota(ctx, account.UserID, day)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.sessionResultWithQuota(ctx, account, session, quota, status)
}

func (s *Service) sessionResultWithQuota(ctx context.Context, account identity.AccountSnapshot, session *practiceSession, quota practiceQuota, status int) Result {
	view, err := s.sessionViewWithQuota(account, session, quota)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	_ = ctx
	return s.marshal(status, view)
}

func practiceTargets(nodes []mapNode, nodeID *string) ([]mapNode, *Error) {
	if nodeID == nil {
		var points []mapNode
		for _, node := range nodes {
			if node.Kind == "point" {
				points = append(points, node)
			}
		}
		if len(points) == 0 {
			return nil, codeErr("PRACTICE_NO_CARDS")
		}
		return points, nil
	}
	for _, node := range nodes {
		if node.ID != *nodeID {
			continue
		}
		if node.Kind != "point" {
			return nil, codeErr("VALIDATION_MISSING_FIELD")
		}
		return []mapNode{node}, nil
	}
	return nil, codeErr("NOT_FOUND")
}

func validateSelection(card practiceCard, selected []string) *Error {
	if len(selected) == 0 {
		return codeErr("PRACTICE_SELECTION_REQUIRED")
	}
	seen := map[string]bool{}
	known := map[string]bool{}
	for _, opt := range card.Options {
		known[opt.ID] = true
	}
	for _, id := range selected {
		if id == "" || !known[id] || seen[id] {
			return codeErr("PRACTICE_SELECTION_REQUIRED")
		}
		seen[id] = true
	}
	if card.Type != "multiple_choice" && len(selected) != 1 {
		return codeErr("PRACTICE_SELECTION_REQUIRED")
	}
	return nil
}

func sessionCorrectCount(session *practiceSession) int {
	n := 0
	for _, answer := range session.Answers {
		if answer.Correct {
			n++
		}
	}
	return n
}

type countView struct {
	NodeID            string `json:"node_id"`
	ExamPointCount    int    `json:"exam_point_count"`
	PracticeCardCount int    `json:"practice_card_count"`
}

type generationViewBody struct {
	JobID          string      `json:"job_id"`
	PackID         string      `json:"pack_id"`
	Status         string      `json:"status"`
	NodeCounts     []countView `json:"node_counts"`
	FailureCode    *string     `json:"failure_code"`
	FailureMessage *string     `json:"failure_message"`
	Account        accountView `json:"account"`
	NextStep       string      `json:"next_step"`
}

func generationView(job practiceGenJob, account identity.AccountSnapshot) generationViewBody {
	counts := make([]countView, 0, len(job.Counts))
	for _, count := range job.Counts {
		counts = append(counts, countView{NodeID: count.NodeID, ExamPointCount: count.ExamPointCount, PracticeCardCount: count.PracticeCardCount})
	}
	if counts == nil {
		counts = []countView{}
	}
	return generationViewBody{
		JobID: job.ID, PackID: job.PackID, Status: job.Status, NodeCounts: counts,
		Account: accountOf(account), NextStep: account.NextStep,
	}
}

type optionView struct {
	ID   string `json:"option_id"`
	Text string `json:"text"`
}

type verdictView struct {
	OptionID  string `json:"option_id"`
	Selected  bool   `json:"selected"`
	IsCorrect bool   `json:"is_correct"`
}

type sessionCardView struct {
	CardID     string        `json:"card_id"`
	NodeID     string        `json:"node_id"`
	Position   int           `json:"position"`
	Type       string        `json:"type"`
	TypeLabel  string        `json:"type_label,omitempty"`
	Stem       string        `json:"stem"`
	Options    []optionView  `json:"options"`
	IsLast     bool          `json:"is_last"`
	Selected   []string      `json:"selected_option_ids,omitempty"`
	Correct    *bool         `json:"correct,omitempty"`
	CorrectIDs []string      `json:"correct_option_ids,omitempty"`
	Verdicts   []verdictView `json:"option_verdicts,omitempty"`
}

type walletView struct {
	Coins int `json:"coins"`
}

type sessionView struct {
	SessionID         string            `json:"session_id"`
	PackID            string            `json:"pack_id"`
	NodeID            string            `json:"node_id"`
	Status            string            `json:"status"`
	ModeLabel         string            `json:"mode_label"`
	Focus             int               `json:"focus_remaining"`
	Combo             int               `json:"combo"`
	MaxCombo          int               `json:"max_combo"`
	ElapsedMs         int64             `json:"elapsed_ms"`
	Answered          int               `json:"answered_count"`
	Total             int               `json:"total_count"`
	CurrentCardID     string            `json:"current_card_id"`
	HintRemaining     int               `json:"hint_remaining_today"`
	SolutionRemaining int               `json:"solution_remaining_today"`
	PracticeRemaining int               `json:"practice_remaining_today"`
	Experience        int               `json:"experience"`
	Cards             []sessionCardView `json:"cards"`
	CooldownEnds      *string           `json:"focus_cooldown_ends_at,omitempty"`
	Wallet            walletView        `json:"wallet"`
	Account           accountView       `json:"account"`
	NextStep          string            `json:"next_step"`
}

type activeSessionView struct {
	PackID   string       `json:"pack_id"`
	Session  *sessionView `json:"session"`
	Account  accountView  `json:"account"`
	NextStep string       `json:"next_step"`
}

func (s *Service) sessionView(ctx context.Context, account identity.AccountSnapshot, session *practiceSession, day string) (sessionView, error) {
	quota, err := s.store.PracticeQuota(ctx, account.UserID, day)
	if err != nil {
		return sessionView{}, err
	}
	return s.sessionViewWithQuota(account, session, quota)
}

func (s *Service) sessionViewWithQuota(account identity.AccountSnapshot, session *practiceSession, quota practiceQuota) (sessionView, error) {
	cards := make([]sessionCardView, 0, len(session.Cards))
	last := len(session.Cards) - 1
	for i, card := range session.Cards {
		view := sessionCardView{
			CardID: card.ID, NodeID: card.NodeID, Position: card.Position, Type: card.Type,
			TypeLabel: card.TypeLabel, Stem: card.Stem, IsLast: i == last,
			Options: make([]optionView, 0, len(card.Options)),
		}
		for _, opt := range card.Options {
			view.Options = append(view.Options, optionView{ID: opt.ID, Text: opt.Text})
		}
		if answer, ok := session.answerFor(card.ID); ok {
			view.Selected = append([]string(nil), answer.Selected...)
			flag := answer.Correct
			view.Correct = &flag
			view.CorrectIDs = append([]string(nil), answer.CorrectIDs...)
			view.Verdicts = make([]verdictView, 0, len(answer.Verdicts))
			for _, verdict := range answer.Verdicts {
				view.Verdicts = append(view.Verdicts, verdictView{OptionID: verdict.OptionID, Selected: verdict.Selected, IsCorrect: verdict.IsCorrect})
			}
		}
		cards = append(cards, view)
	}
	current, _ := session.currentCard()
	view := sessionView{
		SessionID: session.ID, PackID: session.PackID, NodeID: session.NodeID, Status: session.Status,
		ModeLabel: practiceModeLabel, Focus: session.Focus, Combo: session.Combo, MaxCombo: session.MaxCombo,
		ElapsedMs: session.ElapsedMs, Answered: len(session.Answers), Total: len(session.Cards),
		CurrentCardID: current.ID, HintRemaining: practiceRemaining(quota.Hint),
		SolutionRemaining: practiceRemaining(quota.Solution), PracticeRemaining: practiceRemaining(quota.Practice),
		Experience: 0, Cards: cards, Wallet: walletView{Coins: 0}, Account: accountOf(account), NextStep: account.NextStep,
	}
	if session.Status == "focus_exhausted" && session.CooldownEnds != nil {
		text := session.CooldownEnds.UTC().Format(time.RFC3339)
		view.CooldownEnds = &text
	}
	return view, nil
}

type resultViewBody struct {
	SessionID   string      `json:"session_id"`
	PackID      string      `json:"pack_id"`
	NodeID      string      `json:"node_id"`
	Correct     int         `json:"correct_count"`
	Wrong       int         `json:"wrong_count"`
	Total       int         `json:"total_count"`
	ElapsedMs   int64       `json:"elapsed_ms"`
	CoinsEarned int         `json:"coins_earned"`
	Experience  int         `json:"experience"`
	MaxCombo    int         `json:"max_combo"`
	Crystal     string      `json:"crystal_state"`
	CheckIn     bool        `json:"check_in_feedback"`
	Account     accountView `json:"account"`
	NextStep    string      `json:"next_step"`
}

func (s *Service) resultView(account identity.AccountSnapshot, session *practiceSession) resultViewBody {
	correct := sessionCorrectCount(session)
	total := len(session.Cards)
	crystal := session.Crystal
	if crystal != crystalHalfCleared && crystal != crystalMastered {
		crystal = crystalHalfCleared
	}
	return resultViewBody{
		SessionID: session.ID, PackID: session.PackID, NodeID: session.NodeID,
		Correct: correct, Wrong: total - correct, Total: total, ElapsedMs: session.ElapsedMs,
		CoinsEarned: session.CoinsEarned, Experience: 0, MaxCombo: session.MaxCombo,
		Crystal: crystal, CheckIn: session.CheckIn, Account: accountOf(account), NextStep: account.NextStep,
	}
}

type answerViewBody struct {
	SessionID  string          `json:"session_id"`
	CardID     string          `json:"card_id"`
	Correct    bool            `json:"correct"`
	Selected   []string        `json:"selected_option_ids"`
	CorrectIDs []string        `json:"correct_option_ids"`
	Verdicts   []verdictView   `json:"option_verdicts"`
	IsLast     bool            `json:"is_last"`
	Action     string          `json:"action"`
	Focus      int             `json:"focus_remaining"`
	Combo      int             `json:"combo"`
	MaxCombo   int             `json:"max_combo"`
	ComboHit3  bool            `json:"combo_hit_3"`
	Experience int             `json:"experience"`
	Delta      int             `json:"experience_delta"`
	CoinsDelta int             `json:"coins_delta"`
	Answered   int             `json:"answered_count"`
	Total      int             `json:"total_count"`
	Status     string          `json:"session_status"`
	ElapsedMs  int64           `json:"elapsed_ms"`
	Result     *resultViewBody `json:"result,omitempty"`
	Account    accountView     `json:"account"`
	NextStep   string          `json:"next_step"`
}

func (s *Service) answerView(account identity.AccountSnapshot, session *practiceSession, card practiceCard, body answerBody, correct bool, verdicts []practiceVerdict, last bool) answerViewBody {
	viewVerdicts := make([]verdictView, 0, len(verdicts))
	for _, verdict := range verdicts {
		viewVerdicts = append(viewVerdicts, verdictView{OptionID: verdict.OptionID, Selected: verdict.Selected, IsCorrect: verdict.IsCorrect})
	}
	view := answerViewBody{
		SessionID: session.ID, CardID: card.ID, Correct: correct,
		Selected: append([]string(nil), body.Selected...), CorrectIDs: append([]string(nil), card.CorrectIDs...),
		Verdicts: viewVerdicts, IsLast: last, Action: body.Action, Focus: session.Focus, Combo: session.Combo,
		MaxCombo: session.MaxCombo, ComboHit3: correct && session.Combo == 3, Experience: 0, Delta: 0, CoinsDelta: 0,
		Answered: len(session.Answers), Total: len(session.Cards), Status: session.Status, ElapsedMs: session.ElapsedMs,
		Account: accountOf(account), NextStep: account.NextStep,
	}
	if last && session.Status == "completed" {
		result := s.resultView(account, session)
		view.Result = &result
	}
	return view
}

type hintViewBody struct {
	CardID    string      `json:"card_id"`
	HintText  string      `json:"hint_text"`
	Remaining int         `json:"hint_remaining_today"`
	Account   accountView `json:"account"`
	NextStep  string      `json:"next_step"`
}

func hintView(cardID, text string, remaining int, account identity.AccountSnapshot) hintViewBody {
	return hintViewBody{CardID: cardID, HintText: text, Remaining: remaining, Account: accountOf(account), NextStep: account.NextStep}
}

type solutionViewBody struct {
	CardID      string      `json:"card_id"`
	Attribution string      `json:"attribution"`
	Body        string      `json:"body"`
	Remaining   int         `json:"solution_remaining_today"`
	Account     accountView `json:"account"`
	NextStep    string      `json:"next_step"`
}

func solutionView(cardID, text string, remaining int, account identity.AccountSnapshot) solutionViewBody {
	return solutionViewBody{CardID: cardID, Attribution: "Qlutch", Body: text, Remaining: remaining, Account: accountOf(account), NextStep: account.NextStep}
}
