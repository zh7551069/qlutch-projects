package engage

import (
	"context"
	"crypto/rand"
	"encoding/hex"
	"encoding/json"
	"io"
	"log/slog"
	"net/http"
	"strconv"
	"strings"

	"github.com/zh7551069/qlutch-projects/services/api/internal/middleware"
)

// Mount attaches the qh-9 routes.
func Mount(mux *http.ServeMux, svc *Service) {
	h := &handler{svc: svc, log: slog.Default()}
	mux.HandleFunc("GET /v1/knowledge/catalog/mine", h.mine)
	mux.HandleFunc("GET /v1/knowledge/catalog/public", h.public)
	mux.HandleFunc("GET /v1/knowledge/catalog/official", h.official)
	mux.HandleFunc("GET /v1/knowledge/catalog/filters", h.filters)
	mux.HandleFunc("PATCH /v1/knowledge/packs/{pack_id}", h.updatePack)
	mux.HandleFunc("POST /v1/knowledge/packs/{pack_id}/shares", h.sharePack)
	mux.HandleFunc("POST /v1/knowledge/pack-shares", h.sharePacks)
	mux.HandleFunc("POST /v1/knowledge/packs/{pack_id}/moves", h.movePack)
	mux.HandleFunc("POST /v1/knowledge/packs/{pack_id}/copies", h.copyPack)
	mux.HandleFunc("POST /v1/knowledge/packs/{pack_id}/archive", h.archivePack)
	mux.HandleFunc("POST /v1/social/study-groups", h.group)
	mux.HandleFunc("GET /v1/social/invite-link", h.inviteLink)
	mux.HandleFunc("POST /v1/social/invites", h.invite)
	mux.HandleFunc("POST /v1/social/greetings", h.greet)
	mux.HandleFunc("GET /v1/chats", h.chats)
	mux.HandleFunc("GET /v1/chats/{conversation_id}/messages", h.messages)
	mux.HandleFunc("POST /v1/chats/{conversation_id}/messages", h.send)
	mux.HandleFunc("POST /v1/chats/{conversation_id}/quizzes", h.quiz)
	mux.HandleFunc("POST /v1/chats/{conversation_id}/pack-shares", h.chatShare)
	mux.HandleFunc("POST /v1/chats/{conversation_id}/attachments/upload-url", h.upload)
	mux.HandleFunc("POST /v1/chats/{conversation_id}/attachments", h.attach)
	mux.HandleFunc("POST /v1/chats/{conversation_id}/daily-quizzes", h.daily)
	mux.HandleFunc("POST /v1/chats/{conversation_id}/gifts", h.gift)
}

type handler struct {
	svc *Service
	log *slog.Logger
}

func (h *handler) mine(w http.ResponseWriter, r *http.Request) {
	limit, cursor, err := pageQuery(r)
	if err != nil {
		h.finish(w, r, Result{Err: err})
		return
	}
	h.finish(w, r, h.svc.ListMine(r.Context(), bearerToken(r), limit, cursor))
}

func (h *handler) public(w http.ResponseWriter, r *http.Request) {
	limit, cursor, err := pageQuery(r)
	if err != nil {
		h.finish(w, r, Result{Err: err})
		return
	}
	level, lerr := optionalQuery(r, "level_id")
	subject, serr := optionalQuery(r, "subject_id")
	school, herr := optionalQuery(r, "school_id")
	if lerr != nil || serr != nil || herr != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.ListPublic(r.Context(), bearerToken(r), level, subject, school, limit, cursor))
}

func (h *handler) official(w http.ResponseWriter, r *http.Request) {
	limit, cursor, err := pageQuery(r)
	if err != nil {
		h.finish(w, r, Result{Err: err})
		return
	}
	h.finish(w, r, h.svc.ListOfficial(r.Context(), bearerToken(r), limit, cursor))
}

func (h *handler) filters(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.Filters(r.Context(), bearerToken(r)))
}

func (h *handler) updatePack(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.UpdatePack(r.Context(), bearerToken(r), r.Header.Get("Idempotency-Key"), r.PathValue("pack_id"), raw))
}

func (h *handler) sharePack(w http.ResponseWriter, r *http.Request) {
	h.writePack(w, r, h.svc.SharePack)
}

func (h *handler) movePack(w http.ResponseWriter, r *http.Request) {
	h.writePack(w, r, h.svc.MovePack)
}

func (h *handler) copyPack(w http.ResponseWriter, r *http.Request) {
	h.writePack(w, r, h.svc.CopyPack)
}

func (h *handler) archivePack(w http.ResponseWriter, r *http.Request) {
	h.writePack(w, r, h.svc.ArchivePack)
}

func (h *handler) writePack(w http.ResponseWriter, r *http.Request, fn func(ctx context.Context, token, key, packID string, raw []byte) Result) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, fn(r.Context(), bearerToken(r), r.Header.Get("Idempotency-Key"), r.PathValue("pack_id"), raw))
}

func (h *handler) group(w http.ResponseWriter, r *http.Request) {
	h.write(w, r, h.svc.CreateGroup)
}

func (h *handler) inviteLink(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.InviteLink(r.Context(), bearerToken(r)))
}

func (h *handler) invite(w http.ResponseWriter, r *http.Request) {
	h.write(w, r, h.svc.Invite)
}

func (h *handler) greet(w http.ResponseWriter, r *http.Request) {
	h.write(w, r, h.svc.Greet)
}

func (h *handler) chats(w http.ResponseWriter, r *http.Request) {
	limit, cursor, err := pageQuery(r)
	if err != nil {
		h.finish(w, r, Result{Err: err})
		return
	}
	h.finish(w, r, h.svc.ListChats(r.Context(), bearerToken(r), limit, cursor))
}

func (h *handler) messages(w http.ResponseWriter, r *http.Request) {
	limit, cursor, err := pageQuery(r)
	if err != nil {
		h.finish(w, r, Result{Err: err})
		return
	}
	h.finish(w, r, h.svc.ListMessages(r.Context(), bearerToken(r), r.PathValue("conversation_id"), limit, cursor))
}

func (h *handler) send(w http.ResponseWriter, r *http.Request) {
	h.writeChat(w, r, h.svc.SendMessage)
}

func (h *handler) quiz(w http.ResponseWriter, r *http.Request) {
	h.writeChat(w, r, h.svc.CreateQuiz)
}

func (h *handler) chatShare(w http.ResponseWriter, r *http.Request) {
	h.writeChat(w, r, h.svc.SharePackInChat)
}

func (h *handler) upload(w http.ResponseWriter, r *http.Request) {
	h.writeChat(w, r, h.svc.AttachmentUpload)
}

func (h *handler) attach(w http.ResponseWriter, r *http.Request) {
	h.writeChat(w, r, h.svc.Attach)
}

func (h *handler) daily(w http.ResponseWriter, r *http.Request) {
	h.writeChat(w, r, h.svc.DailyQuiz)
}

func (h *handler) gift(w http.ResponseWriter, r *http.Request) {
	h.writeChat(w, r, h.svc.Gift)
}

func (h *handler) write(w http.ResponseWriter, r *http.Request, fn func(ctx context.Context, token, key string, raw []byte) Result) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, fn(r.Context(), bearerToken(r), r.Header.Get("Idempotency-Key"), raw))
}

func (h *handler) writeChat(w http.ResponseWriter, r *http.Request, fn func(ctx context.Context, token, key, conversationID string, raw []byte) Result) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, fn(r.Context(), bearerToken(r), r.Header.Get("Idempotency-Key"), r.PathValue("conversation_id"), raw))
}

func (h *handler) finish(w http.ResponseWriter, r *http.Request, result Result) {
	id := currentID(w, r)
	code := "ok"
	if result.Err != nil {
		code = result.Err.Code
		writeError(w, id, result.Err)
	} else {
		writeJSON(w, result.Status, result.Body)
	}
	if h.log != nil {
		h.log.Info("engage", "path", r.URL.Path, "result", code)
	}
}

func pageQuery(r *http.Request) (int, string, *Error) {
	limit := 50
	query := r.URL.Query()
	if _, ok := query["limit"]; ok {
		n, err := strconv.Atoi(query.Get("limit"))
		if err != nil || n < 1 || n > 50 {
			return 0, "", codeErr("VALIDATION_MISSING_FIELD")
		}
		limit = n
	}
	cursor := ""
	if _, ok := query["cursor"]; ok {
		cursor = query.Get("cursor")
		if cursor == "" {
			return 0, "", codeErr("VALIDATION_MISSING_FIELD")
		}
	}
	return limit, cursor, nil
}

func optionalQuery(r *http.Request, name string) (string, *Error) {
	query := r.URL.Query()
	if _, ok := query[name]; !ok {
		return "", nil
	}
	value := query.Get(name)
	if value == "" {
		return "", codeErr("VALIDATION_MISSING_FIELD")
	}
	return value, nil
}

func writeError(w http.ResponseWriter, requestID string, err *Error) {
	payload := struct {
		Error struct {
			Code    string         `json:"code"`
			Message string         `json:"message"`
			Details map[string]any `json:"details,omitempty"`
		} `json:"error"`
		RequestID string `json:"request_id"`
	}{}
	payload.Error.Code = err.Code
	payload.Error.Message = err.Message
	if payload.Error.Message == "" {
		payload.Error.Message = messages[err.Code]
	}
	payload.Error.Details = err.Details
	payload.RequestID = requestID
	raw, marshalErr := json.Marshal(payload)
	if marshalErr != nil {
		w.WriteHeader(http.StatusInternalServerError)
		return
	}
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
	return io.ReadAll(io.LimitReader(r.Body, maxBodyBytes+1))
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
	buf := make([]byte, 16)
	if _, err := rand.Read(buf); err != nil {
		w.Header().Set("X-Request-Id", "req_unknown")
		return "req_unknown"
	}
	id := "req_" + hex.EncodeToString(buf)
	w.Header().Set("X-Request-Id", id)
	return id
}

func (h *handler) sharePacks(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.SharePacks(r.Context(), bearerToken(r), r.Header.Get("Idempotency-Key"), raw))
}
