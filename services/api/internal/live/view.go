package live

import (
	"time"
)

func (s *Service) viewLocked(r *room, viewer string) *RoomView {
	now := s.now()
	vs := s.viewerOf(r, viewer)
	eff := vs.Stage
	if r.phase == PhaseAborted || r.aborted {
		eff = PhaseAborted
	}
	qIdx := vs.QIndex
	players := make([]Player, 0, len(r.joinOrder))
	for _, id := range r.joinOrder {
		if p := r.players[id]; p != nil {
			cp := *p
			if ans := r.answersByQ[qIdx]; ans != nil {
				if ch, ok := ans[id]; ok && (eff == PhaseReveal || eff == PhaseLeaderboard || eff == PhaseResults || eff == PhaseProgress) {
					v := ch
					cp.Choice = &v
					if qIdx >= 0 && qIdx < len(r.questions) {
						okCorrect := ch == r.questions[qIdx].Answer
						cp.Correct = &okCorrect
					}
					if atMap := r.answerAtByQ[qIdx]; atMap != nil {
						if at, ok := atMap[id]; ok {
							start := vs.QStarted
							if id != viewer {
								if ov := r.viewers[id]; ov != nil && !ov.QStarted.IsZero() && ov.QIndex == qIdx {
									start = ov.QStarted
								}
							}
							if start.IsZero() {
								start = now.Add(-30 * time.Second)
							}
							cp.QTimeMs = at.Sub(start).Milliseconds()
							if cp.QTimeMs < 0 {
								cp.QTimeMs = 0
							}
						}
					}
				}
			}
			players = append(players, cp)
		}
	}
	view := &RoomView{
		RoomID: r.id, Code: r.code, Phase: eff, Config: r.cfg, Players: players, HostUserID: r.host,
		QuestionIndex: qIdx + 1, QuestionTotal: len(r.questions), ServerTimeMS: now.UnixMilli(),
		InviteURL: "qlutch://live/join?code=" + r.code, LeaveNotices: append([]LeaveNotice{}, r.leave...), ViewerUserID: viewer, EventSeq: r.seq,
	}
	if !vs.Deadline.IsZero() && (eff == PhaseQuestion || eff == PhasePowerUp || eff == PhaseBet) {
		view.DeadlineMS = vs.Deadline.UnixMilli()
	}
	if eff == PhaseQuestion || eff == PhaseReveal {
		if qIdx >= 0 && qIdx < len(r.questions) {
			q := r.questions[qIdx]
			opts := append([]string{}, q.Options...)
			view.Question = &PublicQuestion{Index: qIdx + 1, Stem: q.Stem, Options: opts}
			if eff == PhaseReveal {
				a := q.Answer
				view.RevealAnswer = &a
			}
		}
		view.GreyedOptions = s.greyedForViewerLocked(r, viewer, qIdx)
		for chooser, kind := range r.activePower {
			if kind != PowerMovingTarget || r.powerTarget[chooser] != viewer {
				continue
			}
			atQ, ok := r.powerAtQ[chooser]
			if ok && atQ != qIdx {
				continue
			}
			view.ShuffleSeed = int64(qIdx+1)*1_000_003 + int64(len(r.id))
			break
		}
	}
	if by, ok := r.qXP[qIdx]; ok {
		view.QuestionXP = by[viewer]
	}
	if eff == PhaseQuestion {
		view.AnswerMarkers = s.answerMarkersForQuestionLocked(r, qIdx)
	}
	if eff == PhaseLeaderboard || eff == PhasePowerUp || eff == PhaseBet {
		view.Leaderboard = s.leaderboardLocked(r)
	}
	if eff == PhasePowerUp {
		dl := vs.Deadline
		if dl.IsZero() {
			dl = now.Add(18 * time.Second)
		}
		selected := map[string]PowerUpKind{}
		if k, ok := r.powerSelected[viewer]; ok {
			selected[viewer] = k
		}
		view.PowerUp = &PowerUpView{DeadlineMS: dl.UnixMilli(), Selected: selected}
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
		dl := vs.Deadline
		if dl.IsZero() {
			dl = now.Add(15 * time.Second)
		}
		selected := map[string]Bet{}
		if b, ok := r.betSelected[viewer]; ok {
			selected[viewer] = b
		}
		view.Bet = &BetView{DeadlineMS: dl.UnixMilli(), DefaultAmount: 50, MinAmount: 10, MaxAmount: 100, Step: 10, TargetUserID: target, TargetName: name, TargetRank: rank, Selected: selected}
		view.DeadlineMS = dl.UnixMilli()
	}
	if eff == PhaseProgress {
		view.Progress = s.progressLocked(r)
	}
	if eff == PhaseResults {
		view.Results = s.resultsLocked(r, viewer)
	}
	if r.phase == PhaseAborted || r.aborted {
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

func (s *Service) answerMarkersForQuestionLocked(r *room, qIdx int) []AnswerMarker {
	atMap := r.answerAtByQ[qIdx]
	if len(atMap) == 0 {
		return nil
	}
	out := make([]AnswerMarker, 0, len(atMap))
	for _, id := range r.joinOrder {
		at, ok := atMap[id]
		if !ok {
			continue
		}
		p := r.players[id]
		if p == nil {
			continue
		}
		start := at.Add(-time.Millisecond) // fallback
		if ov := r.viewers[id]; ov != nil && ov.QIndex == qIdx && !ov.QStarted.IsZero() {
			start = ov.QStarted
		}
		ms := at.Sub(start).Milliseconds()
		if ms < 0 {
			ms = 0
		}
		out = append(out, AnswerMarker{UserID: id, Name: p.Name, Avatar: p.Avatar, TimeMs: ms})
	}
	return out
}

func (s *Service) greyedForViewerLocked(r *room, viewer string, qIdx int) []int {
	if r.activePower[viewer] != PowerFiftyFifty {
		return nil
	}
	if r.powerAtQ[viewer] != qIdx {
		return nil
	}
	if qIdx < 0 || qIdx >= len(r.questions) {
		return nil
	}
	q := r.questions[qIdx]
	wrong := make([]int, 0, 3)
	for i := range q.Options {
		if i != q.Answer {
			wrong = append(wrong, i)
		}
	}
	if len(wrong) <= 2 {
		return wrong
	}
	return wrong[:2]
}

func (s *Service) viewerCanAdvance(r *room, viewer string, eff Phase) bool {
	switch eff {
	case PhaseReveal, PhaseLeaderboard, PhaseProgress:
		return true
	case PhasePowerUp, PhaseBet:
		// Selection or Advance/timer continues; show no mandatory next on power/bet pick screens.
		return true
	default:
		return false
	}
}
