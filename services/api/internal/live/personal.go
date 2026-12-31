package live

import "time"

func (s *Service) viewerOf(r *room, uid string) *viewerRace {
	if r.viewers == nil {
		r.viewers = map[string]*viewerRace{}
	}
	v := r.viewers[uid]
	if v == nil {
		v = &viewerRace{QIndex: r.qIndex, Stage: r.phase}
		r.viewers[uid] = v
	}
	return v
}

func (s *Service) ensureAnswerMaps(r *room, qIdx int) {
	if r.answersByQ == nil {
		r.answersByQ = map[int]map[string]int{}
	}
	if r.answerAtByQ == nil {
		r.answerAtByQ = map[int]map[string]time.Time{}
	}
	if r.answersByQ[qIdx] == nil {
		r.answersByQ[qIdx] = map[string]int{}
	}
	if r.answerAtByQ[qIdx] == nil {
		r.answerAtByQ[qIdx] = map[string]time.Time{}
	}
}

func (s *Service) raceActiveLocked(r *room) bool {
	if r == nil || r.aborted {
		return false
	}
	switch r.phase {
	case PhaseLobby, PhaseAborted:
		return false
	default:
		return len(r.questions) > 0
	}
}

func (s *Service) initViewersForRaceLocked(r *room) {
	now := s.now()
	r.viewers = map[string]*viewerRace{}
	r.answersByQ = map[int]map[string]int{0: {}}
	r.answerAtByQ = map[int]map[string]time.Time{0: {}}
	r.powerAtQ = map[string]int{}
	r.xpSettledUsers = map[string]bool{}
	r.interstitialStep = map[string]int{}
	for id, p := range r.players {
		if p == nil || !p.Online {
			continue
		}
		r.viewers[id] = &viewerRace{
			QIndex:   0,
			Stage:    PhaseQuestion,
			Deadline: now.Add(30 * time.Second),
			QStarted: now,
		}
	}
	r.phase = PhaseQuestion
	r.qIndex = 0
	r.questionStarted = now
	r.deadline = now.Add(30 * time.Second)
	r.answers = r.answersByQ[0]
	r.answerAt = r.answerAtByQ[0]
	r.powerSelected = map[string]PowerUpKind{}
	r.activePower = map[string]PowerUpKind{}
	r.powerTarget = map[string]string{}
	r.betSelected = map[string]Bet{}
}

func (s *Service) enterQuestionForViewerLocked(r *room, uid string, qIdx int) {
	vs := s.viewerOf(r, uid)
	now := s.now()
	vs.QIndex = qIdx
	vs.Stage = PhaseQuestion
	vs.QStarted = now
	vs.Deadline = now.Add(30 * time.Second)
	s.ensureAnswerMaps(r, qIdx)
	if r.phase != PhaseAborted && r.phase != PhaseResults {
		r.phase = PhaseQuestion
	}
	// Legacy room fields track this viewer's question for single-player debug paths.
	r.qIndex = qIdx
	r.questionStarted = now
	r.deadline = vs.Deadline
	r.answers = r.answersByQ[qIdx]
	r.answerAt = r.answerAtByQ[qIdx]
}

func (s *Service) revealForViewerLocked(r *room, uid string) {
	vs := s.viewerOf(r, uid)
	if vs.Stage != PhaseQuestion {
		return
	}
	qIdx := vs.QIndex
	if qIdx < 0 || qIdx >= len(r.questions) {
		return
	}
	q := r.questions[qIdx]
	s.ensureAnswerMaps(r, qIdx)
	start := vs.QStarted
	if start.IsZero() {
		start = vs.Deadline.Add(-30 * time.Second)
	}
	if r.qXP == nil {
		r.qXP = map[int]map[string]int{}
	}
	if r.qXP[qIdx] == nil {
		r.qXP[qIdx] = map[string]int{}
	}
	if _, ok := r.qXP[qIdx][uid]; !ok {
		p := r.players[uid]
		choice, answered := r.answersByQ[qIdx][uid]
		correct := answered && choice == q.Answer
		xp := 0
		if correct && p != nil {
			at := r.answerAtByQ[qIdx][uid]
			xp = xpForCorrect(at.Sub(start))
			p.RaceXP += xp
			if r.correctCardIDs == nil {
				r.correctCardIDs = map[string]struct{}{}
			}
			r.correctCardIDs[q.CardID] = struct{}{}
		}
		r.qXP[qIdx][uid] = xp
		var chPtr *int
		if answered {
			ch := choice
			chPtr = &ch
		}
		timeMs := int64(0)
		if answered {
			timeMs = r.answerAtByQ[qIdx][uid].Sub(start).Milliseconds()
			if timeMs < 0 {
				timeMs = 0
			}
		}
		if r.reviews == nil {
			r.reviews = map[string][]AnswerReview{}
		}
		r.reviews[uid] = append(r.reviews[uid], AnswerReview{
			Index: qIdx + 1, Stem: q.Stem, Options: append([]string{}, q.Options...),
			YourChoice: chPtr, CorrectIndex: q.Answer, Correct: correct, XP: xp, TimeMs: timeMs,
		})
	}
	s.settleBetForViewerLocked(r, uid, qIdx)
	// Clear effects that applied TO this viewer on this question (e.g. Moving Target
	// stored under the chooser). Do not clear when the chooser reveals early.
	s.clearPowersAppliedToViewerLocked(r, uid, qIdx)
	vs.Stage = PhaseReveal
	vs.Deadline = time.Time{}
}

func (s *Service) settleBetForViewerLocked(r *room, uid string, qIdx int) {
	if r.betSelected == nil {
		return
	}
	bet, ok := r.betSelected[uid]
	if !ok || bet.Correct == nil || bet.TargetID == "" {
		return
	}
	s.ensureAnswerMaps(r, qIdx)
	tChoice, answered := r.answersByQ[qIdx][bet.TargetID]
	if !answered {
		return
	}
	p := r.players[uid]
	if p == nil || qIdx < 0 || qIdx >= len(r.questions) {
		return
	}
	q := r.questions[qIdx]
	targetCorrect := tChoice == q.Answer
	hit := (*bet.Correct && targetCorrect) || (!*bet.Correct && !targetCorrect)
	if hit {
		p.RaceXP += bet.Amount
	} else {
		p.RaceXP -= bet.Amount
		if p.RaceXP < 0 {
			p.RaceXP = 0
		}
	}
	delete(r.betSelected, uid)
}

func (s *Service) settleBetsWaitingOnTargetLocked(r *room, targetID string, qIdx int) {
	if r.betSelected == nil {
		return
	}
	uids := make([]string, 0, len(r.betSelected))
	for uid, bet := range r.betSelected {
		if bet.TargetID == targetID {
			uids = append(uids, uid)
		}
	}
	for _, uid := range uids {
		s.settleBetForViewerLocked(r, uid, qIdx)
	}
}

func (s *Service) continueAfterLeaderboardForViewerLocked(r *room, uid string) {
	vs := s.viewerOf(r, uid)
	qIdx := vs.QIndex
	now := s.now()
	if betBeforeLast(qIdx, len(r.questions), r.cfg.SkipInterruptions) {
		vs.Stage = PhaseBet
		vs.Deadline = now.Add(15 * time.Second)
		return
	}
	if powerAfterReveal(qIdx, len(r.questions), r.cfg.SkipInterruptions) {
		vs.Stage = PhasePowerUp
		vs.Deadline = now.Add(18 * time.Second)
		return
	}
	s.enterQuestionForViewerLocked(r, uid, qIdx+1)
}

func (s *Service) applyPowerForViewerLocked(r *room, uid string) {
	if r.powerSelected == nil {
		r.powerSelected = map[string]PowerUpKind{}
	}
	if r.activePower == nil {
		r.activePower = map[string]PowerUpKind{}
	}
	if r.powerTarget == nil {
		r.powerTarget = map[string]string{}
	}
	if r.powerAtQ == nil {
		r.powerAtQ = map[string]int{}
	}
	kind, ok := r.powerSelected[uid]
	if !ok {
		kind = PowerFiftyFifty
	}
	r.activePower[uid] = kind
	r.powerTarget[uid] = s.powerTargetLocked(r, uid, kind)
	vs := s.viewerOf(r, uid)
	r.powerAtQ[uid] = vs.QIndex + 1
	delete(r.powerSelected, uid)
}

func (s *Service) finishPowerForViewerLocked(r *room, uid string) {
	vs := s.viewerOf(r, uid)
	if vs.Stage != PhasePowerUp {
		return
	}
	s.applyPowerForViewerLocked(r, uid)
	if betBeforeLast(vs.QIndex, len(r.questions), r.cfg.SkipInterruptions) {
		vs.Stage = PhaseBet
		vs.Deadline = s.now().Add(15 * time.Second)
		return
	}
	s.enterQuestionForViewerLocked(r, uid, vs.QIndex+1)
}

func (s *Service) finishBetForViewerLocked(r *room, uid string) {
	vs := s.viewerOf(r, uid)
	if vs.Stage != PhaseBet {
		return
	}
	s.enterQuestionForViewerLocked(r, uid, vs.QIndex+1)
}

func (s *Service) advanceViewerLocked(r *room, uid string) bool {
	vs := s.viewerOf(r, uid)
	switch vs.Stage {
	case PhaseQuestion:
		// Advance does not skip reveal/leaderboard by countdown; only finish the
		// question when the cohort is ready (all answered or 30s).
		return s.maybeRevealQuestionLocked(r, vs.QIndex)
	case PhaseReveal:
		last := len(r.questions) > 0 && vs.QIndex >= len(r.questions)-1
		if last {
			vs.Stage = PhaseProgress
		} else {
			vs.Stage = PhaseLeaderboard
		}
		vs.Deadline = time.Time{}
		return true
	case PhaseLeaderboard:
		s.continueAfterLeaderboardForViewerLocked(r, uid)
		return true
	case PhasePowerUp:
		s.finishPowerForViewerLocked(r, uid)
		return true
	case PhaseBet:
		s.finishBetForViewerLocked(r, uid)
		return true
	case PhaseProgress:
		s.enterResultsForViewerLocked(r, uid)
		return true
	default:
		return false
	}
}

func (s *Service) clearPowersAppliedToViewerLocked(r *room, uid string, qIdx int) {
	if r.powerAtQ == nil {
		return
	}
	choosers := make([]string, 0)
	for chooser, atQ := range r.powerAtQ {
		if atQ != qIdx {
			continue
		}
		if r.powerTarget[chooser] == uid {
			choosers = append(choosers, chooser)
		}
	}
	for _, chooser := range choosers {
		delete(r.activePower, chooser)
		delete(r.powerTarget, chooser)
		delete(r.powerAtQ, chooser)
	}
}

// onlineOnQuestionLocked returns online player ids currently answering qIdx.
func (s *Service) onlineOnQuestionLocked(r *room, qIdx int) []string {
	out := make([]string, 0)
	for id, p := range r.players {
		if p == nil || !p.Online {
			continue
		}
		vs := r.viewers[id]
		if vs == nil || vs.Stage != PhaseQuestion || vs.QIndex != qIdx {
			continue
		}
		out = append(out, id)
	}
	return out
}

func (s *Service) answeredQuestionLocked(r *room, qIdx int, uid string) bool {
	s.ensureAnswerMaps(r, qIdx)
	_, ok := r.answersByQ[qIdx][uid]
	return ok
}

func (s *Service) allOnQuestionAnsweredLocked(r *room, qIdx int, onQ []string) bool {
	if len(onQ) == 0 {
		return false
	}
	for _, id := range onQ {
		if !s.answeredQuestionLocked(r, qIdx, id) {
			return false
		}
	}
	return true
}

// maybeRevealQuestionLocked reveals players still answering qIdx.
// If every online player currently on that question has answered, reveal all of them.
// Otherwise reveal only a player whose own 30 seconds ended without an answer.
// A later entrant who has not answered and still has time stays on the question.
// Players already past this question are untouched. Result and leaderboard are not auto-advanced.
func (s *Service) maybeRevealQuestionLocked(r *room, qIdx int) bool {
	now := s.now()
	onQ := s.onlineOnQuestionLocked(r, qIdx)
	if len(onQ) == 0 {
		return false
	}
	changed := false
	revealOne := func(id string) {
		before := s.viewerOf(r, id).Stage
		s.revealForViewerLocked(r, id)
		if s.viewerOf(r, id).Stage != before {
			changed = true
		}
	}
	if s.allOnQuestionAnsweredLocked(r, qIdx, onQ) {
		for _, id := range onQ {
			revealOne(id)
		}
		return changed
	}
	for _, id := range onQ {
		if s.answeredQuestionLocked(r, qIdx, id) {
			continue
		}
		vs := r.viewers[id]
		if vs != nil && !vs.Deadline.IsZero() && now.After(vs.Deadline) {
			revealOne(id)
		}
	}
	// Timed-out players have left the question. If everyone still on it has answered,
	// reveal those who were waiting for the others to finish or time out.
	remain := s.onlineOnQuestionLocked(r, qIdx)
	if s.allOnQuestionAnsweredLocked(r, qIdx, remain) {
		for _, id := range remain {
			revealOne(id)
		}
	}
	return changed
}

func (s *Service) tickViewerLocked(r *room, uid string, now time.Time) bool {
	vs := r.viewers[uid]
	if vs == nil {
		return false
	}
	switch vs.Stage {
	case PhaseQuestion:
		// Cohort reveal: all on this question answered, or any 30s deadline passed.
		return s.maybeRevealQuestionLocked(r, vs.QIndex)
	case PhasePowerUp:
		if vs.Deadline.IsZero() || !now.After(vs.Deadline) {
			return false
		}
		s.finishPowerForViewerLocked(r, uid)
		return true
	case PhaseBet:
		if vs.Deadline.IsZero() || !now.After(vs.Deadline) {
			return false
		}
		s.finishBetForViewerLocked(r, uid)
		return true
	}
	return false
}
