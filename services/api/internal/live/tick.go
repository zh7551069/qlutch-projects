package live

import "time"

func (s *Service) Tick(roomID string) {
	s.mu.Lock()
	defer s.mu.Unlock()
	r := s.rooms[roomID]
	if r == nil {
		return
	}
	now := s.now()
	changed := false
	switch r.phase {
	case PhaseQuestion:
		if now.After(r.deadline) {
			s.revealLocked(r)
			changed = true
		}
	case PhasePowerUp:
		if now.After(r.deadline) {
			s.applyPowerDefaultsLocked(r)
			s.nextQuestionOrBetLocked(r)
			changed = true
		}
	case PhaseBet:
		if now.After(r.deadline) {
			s.applyBetDefaultsLocked(r)
			r.qIndex++
			s.enterQuestionLocked(r)
			changed = true
		}
	}
	if changed {
		r.seq++
		s.hub.Publish(r.id, Event{Seq: r.seq, Type: "room", Room: s.viewLocked(r, r.host)})
	}
	_ = time.Time{}
}
