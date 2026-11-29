package home

import (
	"encoding/json"
	"log/slog"
	"net/http"

	"github.com/zh7551069/qlutch-projects/services/api/internal/middleware"
)

// Handler serves GET /v1/home.
type Handler struct {
	svc *Service
	log *slog.Logger
}

// Mount attaches the home aggregate route.
func Mount(mux *http.ServeMux, svc *Service) {
	h := &Handler{svc: svc, log: slog.Default()}
	mux.HandleFunc("GET /v1/home", h.get)
}

func (h *Handler) get(w http.ResponseWriter, r *http.Request) {
	body, err := h.svc.Read(r.Context(), bearerToken(r))
	id := currentID(w, r)
	result := "ok"
	if err != nil {
		result = err.Code
		writeError(w, id, err)
	} else {
		raw, marshalErr := json.Marshal(body)
		if marshalErr != nil {
			result = "INTERNAL"
			writeError(w, id, codeErr("INTERNAL"))
		} else {
			writeJSON(w, http.StatusOK, raw)
		}
	}
	if h.log != nil {
		h.log.Info("home", "path", r.URL.Path, "result", result)
	}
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
	payload.Error.Details = err.Details
	payload.RequestID = requestID
	raw, marshalErr := json.Marshal(payload)
	if marshalErr != nil {
		raw = []byte(`{"error":{"code":"INTERNAL","message":"服务暂时不可用"},"request_id":` + jsonString(requestID) + `}`)
		writeJSON(w, http.StatusInternalServerError, raw)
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

func bearerToken(r *http.Request) string {
	const scheme = "Bearer "
	header := r.Header.Get("Authorization")
	if len(header) < len(scheme) || header[:len(scheme)] != scheme {
		return ""
	}
	token := header[len(scheme):]
	for len(token) > 0 && (token[0] == ' ' || token[0] == '\t') {
		token = token[1:]
	}
	return token
}

func currentID(w http.ResponseWriter, r *http.Request) string {
	if id := w.Header().Get("X-Request-Id"); id != "" {
		return id
	}
	if id, ok := middleware.RequestIDFrom(r.Context()); ok {
		w.Header().Set("X-Request-Id", id)
		return id
	}
	return ""
}

func jsonString(value string) string {
	raw, err := json.Marshal(value)
	if err != nil {
		return `""`
	}
	return string(raw)
}
