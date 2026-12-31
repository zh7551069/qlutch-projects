package live

import (
	"crypto/rand"
	"encoding/hex"
	"encoding/json"
	"io"
	"log/slog"
	"net/http"
	"strings"
	"time"

	"github.com/zh7551069/qlutch-projects/services/api/internal/middleware"
)

func Mount(mux *http.ServeMux, svc *Service) {
	if svc == nil {
		return
	}
	h := &handler{svc: svc, log: slog.Default()}
	mux.HandleFunc("POST /v1/live/rooms", h.create)
	mux.HandleFunc("POST /v1/live/rooms/join", h.join)
	mux.HandleFunc("GET /v1/live/rooms/{room_id}", h.get)
	mux.HandleFunc("PATCH /v1/live/rooms/{room_id}", h.patch)
	mux.HandleFunc("POST /v1/live/rooms/{room_id}/start", h.start)
	mux.HandleFunc("POST /v1/live/rooms/{room_id}/answer", h.answer)
	mux.HandleFunc("POST /v1/live/rooms/{room_id}/advance", h.advance)
	mux.HandleFunc("POST /v1/live/rooms/{room_id}/power", h.power)
	mux.HandleFunc("POST /v1/live/rooms/{room_id}/bet", h.bet)
	mux.HandleFunc("POST /v1/live/rooms/{room_id}/leave", h.leave)
	mux.HandleFunc("POST /v1/live/rooms/{room_id}/round2", h.round2)
	mux.HandleFunc("POST /v1/live/rooms/{room_id}/return-lobby", h.returnLobby)
	mux.HandleFunc("POST /v1/live/rooms/{room_id}/messages", h.message)
	mux.HandleFunc("POST /v1/live/rooms/{room_id}/reactions", h.react)
	mux.HandleFunc("GET /v1/live/rooms/{room_id}/events", h.events)
}

type handler struct {
	svc *Service
	log *slog.Logger
}

func (h *handler) create(w http.ResponseWriter, r *http.Request) {
	raw, _ := readBody(r)
	h.finish(w, r, h.svc.CreateRoom(r.Context(), bearerToken(r), raw))
}
func (h *handler) join(w http.ResponseWriter, r *http.Request) {
	raw, _ := readBody(r)
	h.finish(w, r, h.svc.Join(r.Context(), bearerToken(r), raw))
}
func (h *handler) get(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.Get(r.Context(), bearerToken(r), r.PathValue("room_id")))
}
func (h *handler) patch(w http.ResponseWriter, r *http.Request) {
	raw, _ := readBody(r)
	h.finish(w, r, h.svc.UpdateConfig(r.Context(), bearerToken(r), r.PathValue("room_id"), raw))
}
func (h *handler) start(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.Start(r.Context(), bearerToken(r), r.PathValue("room_id")))
}
func (h *handler) answer(w http.ResponseWriter, r *http.Request) {
	raw, _ := readBody(r)
	h.finish(w, r, h.svc.Answer(r.Context(), bearerToken(r), r.PathValue("room_id"), raw))
}
func (h *handler) advance(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.Advance(r.Context(), bearerToken(r), r.PathValue("room_id")))
}
func (h *handler) power(w http.ResponseWriter, r *http.Request) {
	raw, _ := readBody(r)
	h.finish(w, r, h.svc.SelectPower(r.Context(), bearerToken(r), r.PathValue("room_id"), raw))
}
func (h *handler) bet(w http.ResponseWriter, r *http.Request) {
	raw, _ := readBody(r)
	h.finish(w, r, h.svc.SelectBet(r.Context(), bearerToken(r), r.PathValue("room_id"), raw))
}
func (h *handler) leave(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.Leave(r.Context(), bearerToken(r), r.PathValue("room_id")))
}
func (h *handler) round2(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.StartRound2(r.Context(), bearerToken(r), r.PathValue("room_id")))
}

func (h *handler) returnLobby(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.ReturnToLobby(r.Context(), bearerToken(r), r.PathValue("room_id")))
}

func (h *handler) message(w http.ResponseWriter, r *http.Request) {
	raw, _ := readBody(r)
	h.finish(w, r, h.svc.PostMessage(r.Context(), bearerToken(r), r.PathValue("room_id"), raw))
}
func (h *handler) react(w http.ResponseWriter, r *http.Request) {
	raw, _ := readBody(r)
	h.finish(w, r, h.svc.PostReaction(r.Context(), bearerToken(r), r.PathValue("room_id"), raw))
}

func (h *handler) events(w http.ResponseWriter, r *http.Request) {
	roomID := r.PathValue("room_id")
	token := bearerToken(r)
	if _, err := h.svc.account(r.Context(), token); err != nil {
		h.finish(w, r, Result{Err: err})
		return
	}
	flusher, ok := w.(http.Flusher)
	if !ok {
		h.finish(w, r, Result{Err: codeErr("INTERNAL")})
		return
	}
	w.Header().Set("Content-Type", "text/event-stream")
	w.Header().Set("Cache-Control", "no-cache")
	w.Header().Set("Connection", "keep-alive")
	ch, unsub := h.svc.Hub().Subscribe(roomID)
	defer unsub()
	ticker := time.NewTicker(2 * time.Second)
	defer ticker.Stop()
	for {
		select {
		case <-r.Context().Done():
			return
		case ev, ok := <-ch:
			if !ok {
				return
			}
			personalized := ev
			if res := h.svc.Get(r.Context(), token, roomID); res.Err == nil && len(res.Body) > 0 {
				var room RoomView
				if err := json.Unmarshal(res.Body, &room); err == nil && room.RoomID != "" {
					personalized.Room = &room
					personalized.Seq = room.EventSeq
				}
			}
			raw, _ := json.Marshal(personalized)
			_, _ = w.Write([]byte("data: "))
			_, _ = w.Write(raw)
			_, _ = w.Write([]byte("\n\n"))
			flusher.Flush()
		case <-ticker.C:
			h.svc.Tick(roomID)
			_, _ = w.Write([]byte(": ping\n\n"))
			flusher.Flush()
		}
	}
}

func (h *handler) finish(w http.ResponseWriter, r *http.Request, result Result) {
	id := currentID(w, r)
	if result.Err != nil {
		writeError(w, id, result.Err)
		return
	}
	writeJSON(w, result.Status, result.Body)
}

func writeError(w http.ResponseWriter, requestID string, err *Error) {
	payload := map[string]any{
		"error": map[string]any{
			"code":    err.Code,
			"message": err.Message,
		},
		"request_id": requestID,
	}
	if payload["error"].(map[string]any)["message"] == "" {
		payload["error"].(map[string]any)["message"] = messages[err.Code]
	}
	raw, _ := json.Marshal(payload)
	writeJSON(w, statusOf(err.Code), raw)
}

func writeJSON(w http.ResponseWriter, status int, body []byte) {
	w.Header().Set("Content-Type", "application/json; charset=utf-8")
	w.Header().Set("Cache-Control", "no-store")
	if status == 0 {
		status = http.StatusOK
	}
	w.WriteHeader(status)
	_, _ = w.Write(body)
}

func readBody(r *http.Request) ([]byte, error) {
	defer func() { _ = r.Body.Close() }()
	return io.ReadAll(io.LimitReader(r.Body, 1<<20))
}

func bearerToken(r *http.Request) string {
	const scheme = "Bearer "
	header := r.Header.Get("Authorization")
	if !strings.HasPrefix(header, scheme) {
		return ""
	}
	return strings.TrimSpace(strings.TrimPrefix(header, scheme))
}

func currentID(w http.ResponseWriter, r *http.Request) string {
	if id := w.Header().Get("X-Request-Id"); id != "" {
		return id
	}
	if id, ok := middleware.RequestIDFrom(r.Context()); ok {
		w.Header().Set("X-Request-Id", id)
		return id
	}
	buf := make([]byte, 8)
	_, _ = rand.Read(buf)
	id := "req_" + hex.EncodeToString(buf)
	w.Header().Set("X-Request-Id", id)
	return id
}
