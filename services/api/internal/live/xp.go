package live

import (
	"context"
	"log"
	"strconv"
	"time"
)

const xpCreditAttempts = 3

// xpCredit tracks durable settlement separately for every round and player.
// Protected by Service.mu.
type xpCredit struct {
	roomID   string
	userID   string
	round    int
	amount   int
	credited bool
	err      error
}

func (r *room) currentRound() int {
	if r.round < 1 {
		return 1
	}
	return r.round
}

func xpCreditKey(roomID string, round int, userID string) string {
	return roomID + ":round:" + strconv.Itoa(round) + ":" + userID
}

func (s *Service) enterResultsLocked(r *room) {
	if r.aborted || r.phase == PhaseAborted {
		r.phase = PhaseResults
		return
	}
	var awards []*xpCredit
	round := r.currentRound()
	if !r.raceXPSettled {
		for id, p := range r.players {
			s.totals[id] += p.RaceXP
			if p.RaceXP > 0 && s.xp != nil {
				c := &xpCredit{roomID: r.id, userID: id, round: round, amount: p.RaceXP}
				if s.xpCredits == nil {
					s.xpCredits = map[string]*xpCredit{}
				}
				s.xpCredits[xpCreditKey(r.id, round, id)] = c
				awards = append(awards, c)
			}
		}
		// Prevents a repeated finish from adding the same round to memory twice.
		// Durable success is recorded per award in xpCredit.credited.
		r.raceXPSettled = true
	}
	r.phase = PhaseResults
	if len(awards) > 0 {
		xp := s.xp
		s.xpWrites.Add(1)
		go func() {
			defer s.xpWrites.Done()
			for _, c := range awards {
				s.writeXPCredit(xp, c)
			}
		}()
	}
}


func (s *Service) enterResultsForViewerLocked(r *room, uid string) {
	vs := s.viewerOf(r, uid)
	vs.Stage = PhaseResults
	vs.Deadline = time.Time{}
	if r.aborted || r.phase == PhaseAborted {
		return
	}
	if r.xpSettledUsers == nil {
		r.xpSettledUsers = map[string]bool{}
	}
	p := r.players[uid]
	if p == nil || r.xpSettledUsers[uid] {
		s.maybeFinishRoomResultsLocked(r)
		return
	}
	r.xpSettledUsers[uid] = true
	round := r.currentRound()
	s.totals[uid] += p.RaceXP
	var awards []*xpCredit
	if p.RaceXP > 0 && s.xp != nil {
		c := &xpCredit{roomID: r.id, userID: uid, round: round, amount: p.RaceXP}
		if s.xpCredits == nil {
			s.xpCredits = map[string]*xpCredit{}
		}
		s.xpCredits[xpCreditKey(r.id, round, uid)] = c
		awards = append(awards, c)
	}
	if len(awards) > 0 {
		xp := s.xp
		s.xpWrites.Add(1)
		go func() {
			defer s.xpWrites.Done()
			for _, c := range awards {
				s.writeXPCredit(xp, c)
			}
		}()
	}
	s.maybeFinishRoomResultsLocked(r)
}

func (s *Service) maybeFinishRoomResultsLocked(r *room) {
	allDone := true
	for id, p := range r.players {
		if p == nil || !p.Online {
			continue
		}
		vs := r.viewers[id]
		if vs == nil || vs.Stage != PhaseResults {
			allDone = false
			break
		}
	}
	if allDone {
		r.phase = PhaseResults
		r.raceXPSettled = true
	}
}

func (s *Service) writeXPCredit(xp XPSettler, c *xpCredit) {
	var err error
	for attempt := 1; attempt <= xpCreditAttempts; attempt++ {
		ctx, cancel := context.WithTimeout(context.Background(), 5*time.Second)
		err = xp.AwardLiveRaceXP(ctx, c.userID, c.amount, c.roomID, c.round)
		cancel()
		if err == nil {
			s.mu.Lock()
			c.credited = true
			c.err = nil
			s.mu.Unlock()
			return
		}
		log.Printf("live XP credit failed: room=%s round=%d user=%s amount=%d attempt=%d/%d: %v",
			c.roomID, c.round, c.userID, c.amount, attempt, xpCreditAttempts, err)
		if attempt < xpCreditAttempts {
			time.Sleep(time.Duration(attempt) * 100 * time.Millisecond)
		}
	}
	s.mu.Lock()
	c.credited = false
	c.err = err
	s.mu.Unlock()
	log.Printf("live XP not credited after retries: room=%s round=%d user=%s amount=%d: %v",
		c.roomID, c.round, c.userID, c.amount, err)
}

// retryFailedXPCreditsLocked retries durable writes that previously failed.
// Each pending award keeps the room, round and amount captured when that round ended.
func (s *Service) retryFailedXPCreditsLocked(roomID string) {
	if s.xp == nil {
		return
	}
	var pending []*xpCredit
	for _, c := range s.xpCredits {
		if c.roomID == roomID && !c.credited && c.err != nil {
			c.err = nil // mark as in flight so concurrent requests do not duplicate work
			pending = append(pending, c)
		}
	}
	if len(pending) == 0 {
		return
	}
	xp := s.xp
	s.xpWrites.Add(1)
	go func() {
		defer s.xpWrites.Done()
		for _, c := range pending {
			s.writeXPCredit(xp, c)
		}
	}()
}
