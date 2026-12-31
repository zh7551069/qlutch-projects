package live

import (
	"context"
	"crypto/rand"
	"encoding/hex"
	"encoding/json"
	"strings"
	"time"

	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

func (s *Service) resolvePack(ctx context.Context, userID, packID, anyTopic string, count int, skip bool) (RoomConfig, *Error) {
	count = clampQuestions(count)
	cfg := RoomConfig{QuestionCount: count, SkipInterruptions: skip, AnyTopic: strings.TrimSpace(anyTopic)}
	if cfg.AnyTopic != "" {
		cfg.PackTitle = cfg.AnyTopic
		cfg.PackCardTotal = count
		return cfg, nil
	}
	if s.know == nil {
		return RoomConfig{}, codeErr("LIVE_NO_PACK")
	}
	// Prefer explicit pack; otherwise require at least one owned pack via catalog mine projection helpers.
	if packID == "" {
		// No pack id: still require HasFirstPack-like ownership through knowledge catalog.
		ok, title, total, err := s.firstOwnedPack(ctx, userID)
		if err != nil {
			return RoomConfig{}, err
		}
		if !ok {
			return RoomConfig{}, codeErr("LIVE_NO_PACK")
		}
		id, idErr := s.know.LiveFirstOwnedPackID(ctx, userID)
		if idErr != nil {
			return RoomConfig{}, codeErr("INTERNAL")
		}
		cfg.PackID = id
		cfg.PackTitle = title
		cfg.PackCardTotal = total
		return cfg, nil
	}
	title, total, err := s.ownedPackMeta(ctx, userID, packID)
	if err != nil {
		return RoomConfig{}, err
	}
	cfg.PackID = packID
	cfg.PackTitle = title
	cfg.PackCardTotal = total
	return cfg, nil
}

func (s *Service) resolvePackLocked(ctx context.Context, userID, packID, anyTopic string, count int, skip bool) (RoomConfig, *Error) {
	return s.resolvePack(ctx, userID, packID, anyTopic, count, skip)
}

func (s *Service) firstOwnedPack(ctx context.Context, userID string) (bool, string, int, *Error) {
	if s.know == nil {
		return false, "", 0, codeErr("LIVE_NO_PACK")
	}
	has, title, total, err := s.know.LiveFirstOwnedPack(ctx, userID)
	if err != nil {
		return false, "", 0, codeErr("INTERNAL")
	}
	return has, title, total, nil
}

func (s *Service) ownedPackMeta(ctx context.Context, userID, packID string) (string, int, *Error) {
	title, total, err := s.know.LiveOwnedPackMeta(ctx, userID, packID)
	if err != nil {
		if err.Error() == "LIVE_NO_PACK" {
			return "", 0, codeErr("LIVE_NO_PACK")
		}
		return "", 0, codeErr("INTERNAL")
	}
	return title, total, nil
}

func (s *Service) buildQuestions(cfg RoomConfig) []Question {
	// Placeholder builder retained only for legacy tests; Start/StartRound2 must call loadQuestions.
	n := clampQuestions(cfg.QuestionCount)
	out := make([]Question, 0, n)
	topic := cfg.PackTitle
	if topic == "" {
		topic = "Qlutch Live"
	}
	for i := 0; i < n; i++ {
		stem := topic + " · 第 " + itoa(i+1) + " 题"
		opts := []string{"选项 A", "选项 B", "选项 C", "选项 D"}
		ans := i % 4
		out = append(out, Question{Index: i, Stem: stem, Options: opts, Answer: ans, CardID: "live_card_" + itoa(i+1)})
	}
	return out
}

func itoa(n int) string {
	if n == 0 {
		return "0"
	}
	var b [16]byte
	i := len(b)
	for n > 0 {
		i--
		b[i] = byte('0' + n%10)
		n /= 10
	}
	return string(b[i:])
}

func (s *Service) enterQuestionLocked(r *room) {
	// Shared race start / legacy entry: put every online player on question 0.
	s.initViewersForRaceLocked(r)
}

func (s *Service) allAnsweredOrTimedOutLocked(r *room, now time.Time) bool {
	if now.After(r.deadline) {
		return true
	}
	need := 0
	got := 0
	for _, p := range r.players {
		if p.Online {
			need++
			if _, ok := r.answers[p.UserID]; ok {
				got++
			}
		}
	}
	return need > 0 && got >= need
}

func (s *Service) revealLocked(r *room) {
	now := s.now()
	q := r.questions[r.qIndex]
	start := r.questionStarted
	if start.IsZero() {
		start = r.deadline.Add(-30 * time.Second)
	}
	if r.qXP[r.qIndex] == nil {
		r.qXP[r.qIndex] = map[string]int{}
	}
	for id, p := range r.players {
		if !p.Online {
			continue
		}
		choice, answered := r.answers[id]
		correct := answered && choice == q.Answer
		xp := 0
		if correct {
			at := r.answerAt[id]
			xp = xpForCorrect(at.Sub(start))
			p.RaceXP += xp
			r.correctCardIDs[q.CardID] = struct{}{}
		}
		r.qXP[r.qIndex][id] = xp
		ch := choice
		var chPtr *int
		if answered {
			chPtr = &ch
		}
		timeMs := int64(0)
		if answered {
			timeMs = r.answerAt[id].Sub(start).Milliseconds()
			if timeMs < 0 {
				timeMs = 0
			}
		}
		rev := AnswerReview{Index: r.qIndex + 1, Stem: q.Stem, Options: append([]string{}, q.Options...), YourChoice: chPtr, CorrectIndex: q.Answer, Correct: correct, XP: xp, TimeMs: timeMs}
		r.reviews[id] = append(r.reviews[id], rev)
		// settle bets against this question if any pending from previous bet phase stored on players - applied in applyBetDefaults when entering question; settle here for selected bets targeting this reveal? Bets predict next question; settled at reveal of that next question.
	}
	s.settleBetsForQuestionLocked(r)
	_ = now
	r.phase = PhaseReveal
	r.deadline = time.Time{}
	r.interstitialStep = map[string]int{}
}

func (s *Service) settleBetsForQuestionLocked(r *room) {
	if len(r.betSelected) == 0 {
		return
	}
	q := r.questions[r.qIndex]
	for uid, bet := range r.betSelected {
		p := r.players[uid]
		if p == nil || bet.Correct == nil || bet.TargetID == "" {
			continue
		}
		tChoice, ok := r.answers[bet.TargetID]
		targetCorrect := ok && tChoice == q.Answer
		hit := (*bet.Correct && targetCorrect) || (!*bet.Correct && !targetCorrect)
		if hit {
			p.RaceXP += bet.Amount
		} else {
			p.RaceXP -= bet.Amount
			if p.RaceXP < 0 {
				p.RaceXP = 0
			}
		}
	}
	r.betSelected = map[string]Bet{}
}

func (s *Service) afterRevealLocked(r *room) {
	last := r.qIndex >= len(r.questions)-1
	if last {
		s.enterProgressLocked(r)
		return
	}
	r.phase = PhaseLeaderboard
	r.interstitialStep = map[string]int{}
}

func (s *Service) afterLeaderboardLocked(r *room) {
	if betBeforeLast(r.qIndex, len(r.questions), r.cfg.SkipInterruptions) {
		r.phase = PhaseBet
		r.deadline = s.now().Add(15 * time.Second)
		r.betSelected = map[string]Bet{}
		return
	}
	if powerAfterReveal(r.qIndex, len(r.questions), r.cfg.SkipInterruptions) {
		r.phase = PhasePowerUp
		r.deadline = s.now().Add(18 * time.Second)
		r.powerSelected = map[string]PowerUpKind{}
		return
	}
	r.qIndex++
	s.enterQuestionLocked(r)
}

func (s *Service) applyPowerDefaultsLocked(r *room) {
	for id, p := range r.players {
		if !p.Online {
			continue
		}
		kind, ok := r.powerSelected[id]
		if !ok {
			kind = PowerFiftyFifty
		}
		r.activePower[id] = kind
		r.powerTarget[id] = s.powerTargetLocked(r, id, kind)
	}
}

func (s *Service) applyBetDefaultsLocked(r *room) {
	// unanswered bets do not settle
}

func (s *Service) nextQuestionOrBetLocked(r *room) {
	if betBeforeLast(r.qIndex, len(r.questions), r.cfg.SkipInterruptions) {
		r.phase = PhaseBet
		r.deadline = s.now().Add(15 * time.Second)
		return
	}
	r.qIndex++
	s.enterQuestionLocked(r)
}

func (s *Service) enterProgressLocked(r *room) {
	r.phase = PhaseProgress
	r.deadline = time.Time{}
}

func (s *Service) leaderboardLocked(r *room) []LeaderRow {
	rows := make([]LeaderRow, 0, len(r.players))
	joinIndex := map[string]int{}
	totalTime := map[string]int64{}
	for i, id := range r.joinOrder {
		joinIndex[id] = i
	}
	for id, p := range r.players {
		rows = append(rows, LeaderRow{UserID: id, Name: p.Name, RaceXP: p.RaceXP})
		var sum int64
		for _, at := range r.answerAt {
			_ = at
		}
		for qi, m := range r.qXP {
			_ = qi
			_ = m
		}
		// approximate cumulative answer time from reviews length * choice presence
		sum = int64(len(r.reviews[id]))
		totalTime[id] = sum
	}
	sortLeaders(rows, joinIndex, totalTime)
	return rows
}

func (s *Service) betTargetLocked(r *room, viewer string) string {
	rows := s.leaderboardLocked(r)
	if len(rows) == 0 {
		return ""
	}
	online := 0
	var only string
	for id, p := range r.players {
		if p.Online && id != viewer {
			online++
			only = id
		}
	}
	if online == 1 {
		return only
	}
	if rows[0].UserID != viewer {
		return rows[0].UserID
	}
	if len(rows) > 1 {
		return rows[1].UserID
	}
	return ""
}

func (s *Service) powerTargetLocked(r *room, viewer string, kind PowerUpKind) string {
	if kind == PowerFiftyFifty {
		return viewer
	}
	return s.betTargetLocked(r, viewer)
}

func (s *Service) greyedLocked(r *room, viewer string) []int {
	qIdx := r.qIndex
	if vs := r.viewers[viewer]; vs != nil {
		qIdx = vs.QIndex
	}
	return s.greyedForViewerLocked(r, viewer, qIdx)
}

func (s *Service) progressLocked(r *room) *TeamProgress {
	online := 0
	for _, p := range r.players {
		if p.Online {
			online++
		}
	}
	totalSlots := online * len(r.questions)
	correctSlots := 0
	for _, byUser := range r.qXP {
		for uid, xp := range byUser {
			if r.players[uid] != nil && xp > 0 {
				correctSlots++
			}
		}
	}
	show := r.cfg.AnyTopic == ""
	remaining := 0
	if show {
		remaining = r.cfg.PackCardTotal - len(r.correctCardIDs)
		if remaining < 0 {
			remaining = 0
		}
	}
	return &TeamProgress{Percent: roundPercent(correctSlots, totalSlots), Remaining: remaining, ShowRemaining: show}
}

func (s *Service) resultsLocked(r *room, viewer string) *ResultsView {
	rows := s.leaderboardLocked(r)
	ans := append([]AnswerReview{}, r.reviews[viewer]...)
	correct, wrong := 0, 0
	for _, a := range ans {
		if a.Correct {
			correct++
		} else {
			wrong++
		}
	}
	return &ResultsView{Rows: rows, YourAnswers: ans, CorrectCount: correct, WrongCount: wrong}
}

func displayName(account identity.AccountSnapshot) string {
	if len(account.UserID) > 8 {
		return account.UserID[:8]
	}
	if account.UserID != "" {
		return account.UserID
	}
	return "player"
}

func randomHex(n int) string {
	b := make([]byte, n)
	_, _ = rand.Read(b)
	return hex.EncodeToString(b)
}

func randomCode() string {
	const alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
	b := make([]byte, 6)
	_, _ = rand.Read(b)
	out := make([]byte, 6)
	for i := range out {
		out[i] = alphabet[int(b[i])%len(alphabet)]
	}
	return string(out)
}

func okJSON(v any) Result {
	raw, err := json.Marshal(v)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return Result{Status: 200, Body: raw}
}

func (s *Service) pinRoomPack(ctx context.Context, hostID string, cfg RoomConfig) (RoomConfig, *Error) {
	if strings.TrimSpace(cfg.AnyTopic) != "" || strings.TrimSpace(cfg.PackID) != "" {
		return cfg, nil
	}
	if s.know == nil {
		return cfg, codeErr("LIVE_NO_PACK")
	}
	id, err := s.know.LiveFirstOwnedPackID(ctx, hostID)
	if err != nil {
		return cfg, codeErr("INTERNAL")
	}
	if id == "" {
		return cfg, codeErr("LIVE_NO_PACK")
	}
	cfg.PackID = id
	return cfg, nil
}
