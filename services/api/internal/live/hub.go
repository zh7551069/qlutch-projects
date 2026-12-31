package live

import "sync"

type subscriber struct {
	ch chan Event
}

type Hub struct {
	mu   sync.Mutex
	subs map[string]map[*subscriber]struct{}
}

func NewHub() *Hub {
	return &Hub{subs: map[string]map[*subscriber]struct{}{}}
}

func (h *Hub) Subscribe(roomID string) (<-chan Event, func()) {
	sub := &subscriber{ch: make(chan Event, 16)}
	h.mu.Lock()
	if h.subs[roomID] == nil {
		h.subs[roomID] = map[*subscriber]struct{}{}
	}
	h.subs[roomID][sub] = struct{}{}
	h.mu.Unlock()
	unsub := func() {
		h.mu.Lock()
		if set := h.subs[roomID]; set != nil {
			delete(set, sub)
			if len(set) == 0 {
				delete(h.subs, roomID)
			}
		}
		h.mu.Unlock()
		close(sub.ch)
	}
	return sub.ch, unsub
}

func (h *Hub) Publish(roomID string, ev Event) {
	h.mu.Lock()
	set := h.subs[roomID]
	list := make([]*subscriber, 0, len(set))
	for s := range set {
		list = append(list, s)
	}
	h.mu.Unlock()
	for _, s := range list {
		select {
		case s.ch <- ev:
		default:
		}
	}
}
