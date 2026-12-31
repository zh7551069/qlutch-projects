package live

func (s *Service) Tick(roomID string) {
	s.mu.Lock()
	defer s.mu.Unlock()
	r := s.rooms[roomID]
	if r == nil || !s.raceActiveLocked(r) {
		return
	}
	now := s.now()
	changed := false
	for id, p := range r.players {
		if p == nil || !p.Online {
			continue
		}
		if s.tickViewerLocked(r, id, now) {
			changed = true
		}
	}
	if changed {
		r.seq++
		s.hub.Publish(r.id, Event{Seq: r.seq, Type: "room", Room: s.viewLocked(r, r.host)})
	}
}
