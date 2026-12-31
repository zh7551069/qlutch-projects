package live

import (
	"time"
)

func (s *Service) viewLocked(r *room, viewer string) *RoomView {
	now := s.now()
	eff := s.viewerEffectivePhase(r, viewer)
	players := make([]Player, 0, len(r.joinOrder))
	for _, id := range r.joinOrder {
		if p := r.players[id]; p != nil {
			cp := *p
			if ch, ok := r.answers[id]; ok && (eff == PhaseReveal || eff == PhaseLeaderboard || eff == PhaseResults || eff == PhaseProgress) {
				v := ch
				cp.Choice = &v
				okCorrect := ch == r.questions[r.qIndex].Answer
				if eff != PhaseQuestion {
					cp.Correct = &okCorrect
				}
				if at, ok := r.answerAt[id]; ok {
					start := r.questionStarted
					if start.IsZero() {
						start = r.deadline.Add(-30 * time.Second)
					}
					cp.QTimeMs = at.Sub(start).Milliseconds()
					if cp.QTimeMs < 0 {
						cp.QTimeMs = 0
					}
				}
			}
			players = append(players, cp)
		}
	}
	view := &RoomView{
		RoomID: r.id, Code: r.code, Phase: eff, Config: r.cfg, Players: players, HostUserID: r.host,
		QuestionIndex: r.qIndex + 1, QuestionTotal: len(r.questions), ServerTimeMS: now.UnixMilli(),
		InviteURL: "qlutch://live/join?code=" + r.code, LeaveNotices: append([]LeaveNotice{}, r.leave...), ViewerUserID: viewer, EventSeq: r.seq,
	}
	if !r.deadline.IsZero() && (eff == PhaseQuestion || eff == PhasePowerUp || eff == PhaseBet) {
		view.DeadlineMS = r.deadline.UnixMilli()
	}
	if eff == PhaseQuestion || eff == PhaseReveal {
		if r.qIndex >= 0 && r.qIndex < len(r.questions) {
			q := r.questions[r.qIndex]
			opts := append([]string{}, q.Options...)
			view.Question = &PublicQuestion{Index: r.qIndex + 1, Stem: q.Stem, Options: opts}
			if eff == PhaseReveal {
				a := q.Answer
				view.RevealAnswer = &a
			}
		}
		view.GreyedOptions = s.greyedLocked(r, viewer)
		for chooser, kind := range r.activePower {
			if kind == PowerMovingTarget && r.powerTarget[chooser] == viewer {
				view.ShuffleSeed = int64(r.qIndex+1)*1_000_003 + int64(len(r.id))
				break
			}
		}
	}
	if by, ok := r.qXP[r.qIndex]; ok {
		view.QuestionXP = by[viewer]
	}
	if eff == PhaseQuestion {
		view.AnswerMarkers = s.answerMarkersLocked(r)
	}
	if eff == PhaseLeaderboard || eff == PhasePowerUp || eff == PhaseBet {
		view.Leaderboard = s.leaderboardLocked(r)
	}
	if eff == PhasePowerUp {
		dl := r.deadline
		if dl.IsZero() {
			dl = now.Add(18 * time.Second)
		}
		view.PowerUp = &PowerUpView{DeadlineMS: dl.UnixMilli(), Selected: copyPower(r.powerSelected)}
		view.DeadlineMS = dl.UnixMilli()
	}
	if eff == PhaseBet {
		target := s.betTargetLocked(r, viewer)
		name := target
		rank := 0
		for _, row := range s.leaderboardLocked(r) {
			if row.UserID == target {
				name = row.Name
				rank = row.Rank
			}
		}
		dl := r.deadline
		if dl.IsZero() {
			dl = now.Add(15 * time.Second)
		}
		view.Bet = &BetView{DeadlineMS: dl.UnixMilli(), DefaultAmount: 50, MinAmount: 10, MaxAmount: 100, Step: 10, TargetUserID: target, TargetName: name, TargetRank: rank, Selected: copyBet(r.betSelected)}
		view.DeadlineMS = dl.UnixMilli()
	}
	if eff == PhaseProgress {
		view.Progress = s.progressLocked(r)
	}
	if eff == PhaseResults {
		view.Results = s.resultsLocked(r, viewer)
	}
	if r.phase == PhaseAborted {
		view.Phase = PhaseAborted
		view.AbortMessage = "只剩你一人，本次竞速已结束"
	}
	if len(r.messages) > 0 {
		view.Messages = append([]ChatMessage{}, r.messages...)
	}
	if len(r.reactions) > 0 {
		n := len(r.reactions)
		start := 0
		if n > 30 {
			start = n - 30
		}
		view.Reactions = append([]ReactionEvent{}, r.reactions[start:]...)
	}
	view.CanAdvance = s.viewerCanAdvance(r, viewer, eff)
	return view
}

func (s *Service) answerMarkersLocked(r *room) []AnswerMarker {
	if len(r.answerAt) == 0 {
		return nil
	}
	start := r.questionStarted
	if start.IsZero() {
		start = r.deadline.Add(-30 * time.Second)
	}
	out := make([]AnswerMarker, 0, len(r.answerAt))
	for _, id := range r.joinOrder {
		at, ok := r.answerAt[id]
		if !ok {
			continue
		}
		p := r.players[id]
		if p == nil {
			continue
		}
		ms := at.Sub(start).Milliseconds()
		if ms < 0 {
			ms = 0
		}
		out = append(out, AnswerMarker{UserID: id, Name: p.Name, Avatar: p.Avatar, TimeMs: ms})
	}
	return out
}

func (s *Service) viewerEffectivePhase(r *room, viewer string) Phase {
	if r.phase != PhaseReveal {
		return r.phase
	}
	step := 0
	if r.interstitialStep != nil {
		step = r.interstitialStep[viewer]
	}
	last := len(r.questions) > 0 && r.qIndex >= len(r.questions)-1
	switch {
	case step <= 0:
		return PhaseReveal
	case step == 1 && !last:
		return PhaseLeaderboard
	default:
		// Personal interstitial finished. Hold silently until every online
		// player catches up; do not open shared power/bet early (that would
		// wipe picks when finishInterstitial runs) and do not pull the
		// viewer back to reveal.
		if last {
			return PhaseProgress
		}
		return PhaseLeaderboard
	}
}

func (s *Service) viewerCanAdvance(r *room, viewer string, eff Phase) bool {
	switch r.phase {
	case PhaseReveal:
		step := 0
		if r.interstitialStep != nil {
			step = r.interstitialStep[viewer]
		}
		last := len(r.questions) > 0 && r.qIndex >= len(r.questions)-1
		if step == 0 {
			return true
		}
		if step == 1 && !last {
			return true
		}
		return false
	case PhaseLeaderboard, PhaseProgress:
		return true
	default:
		return false
	}
}

func copyPower(in map[string]PowerUpKind) map[string]PowerUpKind {
	out := map[string]PowerUpKind{}
	for k, v := range in {
		out[k] = v
	}
	return out
}

func copyBet(in map[string]Bet) map[string]Bet {
	out := map[string]Bet{}
	for k, v := range in {
		out[k] = v
	}
	return out
}
