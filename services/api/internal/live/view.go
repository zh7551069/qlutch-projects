package live

import (
	"time"
)

func (s *Service) viewLocked(r *room, viewer string) *RoomView {
	now := s.now()
	players := make([]Player, 0, len(r.joinOrder))
	for _, id := range r.joinOrder {
		if p := r.players[id]; p != nil {
			cp := *p
			if ch, ok := r.answers[id]; ok && (r.phase == PhaseReveal || r.phase == PhaseLeaderboard || r.phase == PhaseResults || r.phase == PhaseProgress) {
				v := ch
				cp.Choice = &v
				okCorrect := ch == r.questions[r.qIndex].Answer
				if r.phase != PhaseQuestion {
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
		RoomID: r.id, Code: r.code, Phase: r.phase, Config: r.cfg, Players: players, HostUserID: r.host,
		QuestionIndex: r.qIndex + 1, QuestionTotal: len(r.questions), ServerTimeMS: now.UnixMilli(),
		InviteURL: "qlutch://live/join?code=" + r.code, LeaveNotices: append([]LeaveNotice{}, r.leave...), ViewerUserID: viewer, EventSeq: r.seq,
	}
	if !r.deadline.IsZero() {
		view.DeadlineMS = r.deadline.UnixMilli()
	}
	if r.phase == PhaseQuestion || r.phase == PhaseReveal {
		if r.qIndex >= 0 && r.qIndex < len(r.questions) {
			q := r.questions[r.qIndex]
			opts := append([]string{}, q.Options...)
			view.Question = &PublicQuestion{Index: r.qIndex + 1, Stem: q.Stem, Options: opts}
			if r.phase == PhaseReveal {
				a := q.Answer
				view.RevealAnswer = &a
			}
		}
		view.GreyedOptions = s.greyedLocked(r, viewer)
		// Moving Target shuffles the TARGET player options, not the chooser.
		for chooser, kind := range r.activePower {
			if kind == PowerMovingTarget && r.powerTarget[chooser] == viewer {
				// Stable per-question seed; Android client refreshes order locally while connected.
				view.ShuffleSeed = int64(r.qIndex+1)*1_000_003 + int64(len(r.id))
				break
			}
		}
	}
	if r.phase == PhaseLeaderboard || r.phase == PhasePowerUp || r.phase == PhaseBet {
		view.Leaderboard = s.leaderboardLocked(r)
	}
	if r.phase == PhasePowerUp {
		view.PowerUp = &PowerUpView{DeadlineMS: r.deadline.UnixMilli(), Selected: copyPower(r.powerSelected)}
	}
	if r.phase == PhaseBet {
		target := s.betTargetLocked(r, viewer)
		name := target
		rank := 0
		for _, row := range s.leaderboardLocked(r) {
			if row.UserID == target {
				name = row.Name
				rank = row.Rank
			}
		}
		view.Bet = &BetView{DeadlineMS: r.deadline.UnixMilli(), DefaultAmount: 50, MinAmount: 10, MaxAmount: 100, Step: 10, TargetUserID: target, TargetName: name, TargetRank: rank, Selected: copyBet(r.betSelected)}
	}
	if r.phase == PhaseProgress {
		view.Progress = s.progressLocked(r)
	}
	if r.phase == PhaseResults {
		view.Results = s.resultsLocked(r, viewer)
	}
	if r.phase == PhaseAborted {
		view.AbortMessage = "只剩你一人，本次竞速已结束"
	}
	if len(r.messages) > 0 {
		view.Messages = append([]ChatMessage{}, r.messages...)
	}
	if len(r.reactions) > 0 {
		n := len(r.reactions)
		start := 0
		if n > 30 { start = n-30 }
		view.Reactions = append([]ReactionEvent{}, r.reactions[start:]...)
	}
	if r.phaseAck != nil {
		view.ViewerAcked = r.phaseAck[viewer]
	}
	if r.phase == PhaseReveal || r.phase == PhaseQuestion {
		if by, ok := r.qXP[r.qIndex]; ok {
			view.QuestionXP = by[viewer]
		}
	}
	return view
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
