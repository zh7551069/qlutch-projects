package knowledge

import (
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

// Handler serves the learner knowledge routes.
type Handler struct {
	svc *Service
	log *slog.Logger
}

// Mount attaches knowledge routes to mux.
func Mount(mux *http.ServeMux, svc *Service) {
	h := &Handler{svc: svc, log: slog.Default()}
	mux.HandleFunc("POST /v1/knowledge/packs", h.createPack)
	mux.HandleFunc("POST /v1/knowledge/packs/{pack_id}/title", h.setPackTitle)
	mux.HandleFunc("POST /v1/knowledge/recognize-title", h.recognizeTitle)
	mux.HandleFunc("POST /v1/knowledge/ai-chat/reply", h.aiChatReply)
	mux.HandleFunc("POST /v1/knowledge/packs/{pack_id}/step-courses", h.ensureStepCourse)
	mux.HandleFunc("POST /v1/knowledge/packs/{pack_id}/step-courses/{course_id}/asks", h.askStepCourse)
	mux.HandleFunc("DELETE /v1/knowledge/packs/{pack_id}/step-courses/{course_id}", h.deleteStepCourse)
	mux.HandleFunc("POST /v1/knowledge/packs/{pack_id}/step-courses/{course_id}/regenerate", h.regenerateStepCourse)
	mux.HandleFunc("PUT /v1/knowledge/packs/{pack_id}/step-courses/{course_id}/deleted-steps", h.saveStepCourseDeletedSteps)
	mux.HandleFunc("PUT /v1/knowledge/packs/{pack_id}/step-courses/{course_id}/progress", h.saveStepCourseProgress)
	mux.HandleFunc("POST /v1/knowledge/packs/{pack_id}/step-courses/{course_id}/answers", h.answerStepCourseQuestion)
	mux.HandleFunc("POST /v1/knowledge/packs/{pack_id}/step-courses/{course_id}/hints", h.hintStepCourseQuestion)
	mux.HandleFunc("POST /v1/knowledge/materials/upload-url", h.uploadURL)
	mux.HandleFunc("POST /v1/knowledge/imports", h.importJob)
	mux.HandleFunc("GET /v1/knowledge/jobs/{id}", h.job)
	mux.HandleFunc("POST /v1/knowledge/first-pack/skip", h.skip)
	mux.HandleFunc("POST /v1/knowledge/recordings/upload-url", h.recordingUploadURL)
	mux.HandleFunc("POST /v1/knowledge/recordings", h.recordingNotes)
	mux.HandleFunc("GET /v1/knowledge/recording-jobs/{id}", h.recordingJob)
	mux.HandleFunc("GET /v1/knowledge/packs/{pack_id}", h.packDetail)
	mux.HandleFunc("GET /v1/knowledge/packs/{pack_id}/map", h.packMap)
	mux.HandleFunc("GET /v1/knowledge/packs/{pack_id}/materials", h.packMaterials)
	mux.HandleFunc("GET /v1/knowledge/materials/{material_id}/read-url", h.materialReadURL)
	mux.HandleFunc("GET /v1/knowledge/packs/{pack_id}/practice-cards", h.packPracticeCards)
	mux.HandleFunc("PUT /v1/knowledge/packs/{pack_id}/practice-cards/{card_id}/star", h.starCard)
	mux.HandleFunc("DELETE /v1/knowledge/packs/{pack_id}/practice-cards/{card_id}/star", h.unstarCard)
	mux.HandleFunc("GET /v1/knowledge/packs/{pack_id}/starred-cards", h.starredCards)
	mux.HandleFunc("GET /v1/knowledge/packs/{pack_id}/practice-cards/{card_id}", h.getPracticeCard)
	mux.HandleFunc("PUT /v1/knowledge/packs/{pack_id}/practice-cards/{card_id}", h.putPracticeCard)
	mux.HandleFunc("POST /v1/knowledge/packs/{pack_id}/practice-cards/deletes", h.deletePracticeCards)
	mux.HandleFunc("POST /v1/knowledge/packs/{pack_id}/practice-cards/moves", h.movePracticeCards)
	mux.HandleFunc("DELETE /v1/knowledge/materials/{material_id}", h.deleteMaterial)
	mux.HandleFunc("POST /v1/knowledge/materials/{material_id}/polish", h.polishMaterial)
	mux.HandleFunc("POST /v1/knowledge/materials/{material_id}/recording-summaries", h.recordingSummary)
	mux.HandleFunc("GET /v1/knowledge/materials/{material_id}/text", h.materialText)
	mux.HandleFunc("GET /v1/knowledge/packs/{pack_id}/subdecks", h.subdecks)
	mux.HandleFunc("GET /v1/knowledge/deck-targets", h.deckTargets)
	mux.HandleFunc("GET /v1/knowledge/packs/{pack_id}/step-courses", h.listStepCourses)
	mux.HandleFunc("GET /v1/knowledge/packs/{pack_id}/leaderboard", h.packLeaderboard)
	mux.HandleFunc("POST /v1/knowledge/packs/{pack_id}/practice-card-generations", h.createPracticeGeneration)
	mux.HandleFunc("GET /v1/knowledge/practice-card-generation-jobs/{job_id}", h.practiceGeneration)
	mux.HandleFunc("POST /v1/knowledge/practice-card-generation-jobs/{job_id}/cancel", h.cancelPracticeGeneration)
	mux.HandleFunc("POST /v1/knowledge/packs/{pack_id}/practice-sessions", h.createPracticeSession)
	mux.HandleFunc("GET /v1/knowledge/packs/{pack_id}/practice-sessions/active", h.activePracticeSession)
	mux.HandleFunc("GET /v1/knowledge/practice-sessions/{session_id}", h.practiceSession)
	mux.HandleFunc("POST /v1/knowledge/practice-sessions/{session_id}/answers", h.submitPracticeAnswer)
	mux.HandleFunc("POST /v1/knowledge/practice-sessions/{session_id}/hints", h.practiceHint)
	mux.HandleFunc("POST /v1/knowledge/practice-sessions/{session_id}/solutions", h.practiceSolution)
	mux.HandleFunc("POST /v1/knowledge/practice-sessions/{session_id}/solution-followups", h.practiceFollowup)
	mux.HandleFunc("GET /v1/knowledge/practice-sessions/{session_id}/result", h.practiceResult)
	mux.HandleFunc("POST /v1/knowledge/practice-sessions/{session_id}/focus-skips", h.practiceFocusSkip)
	mux.HandleFunc("GET /v1/economy/wallet", h.economyWallet)
	mux.HandleFunc("GET /v1/economy/streak", h.economyStreak)
	mux.HandleFunc("POST /v1/economy/streak/ack-upgrade", h.economyStreakAckUpgrade)
	mux.HandleFunc("POST /v1/economy/streak/repair", h.economyStreakRepair)
	mux.HandleFunc("GET /v1/economy/monsters", h.economyMonsters)
	mux.HandleFunc("POST /v1/economy/egg/hatch", h.economyEggHatch)
	mux.HandleFunc("POST /v1/economy/reward-day-text-shown", h.confirmRewardDayTextShown)
	mux.HandleFunc("POST /v1/economy/shop/hint-packs", h.shopHintPacks)
	mux.HandleFunc("POST /v1/economy/shop/blue-hearts", h.shopBlueHearts)
	mux.HandleFunc("POST /v1/economy/shop/unlimited", h.shopUnlimited)
	mux.HandleFunc("GET /v1/economy/shop", h.shopHome)
	mux.HandleFunc("POST /v1/economy/shop/purchases", h.shopPurchase)
	mux.HandleFunc("POST /v1/economy/shop/chests/purchases", h.shopChestPurchase)
	mux.HandleFunc("POST /v1/economy/shop/chests/open", h.shopChestOpen)
	mux.HandleFunc("POST /v1/economy/shop/dark-mode/purchase", h.shopDarkModePurchase)
	mux.HandleFunc("PUT /v1/economy/shop/dark-mode", h.shopDarkModeSet)
	mux.HandleFunc("POST /v1/economy/shop/quests/follows", h.shopFollow)
	mux.HandleFunc("POST /v1/economy/shop/quests/claim-all", h.shopClaimAll)
	mux.HandleFunc("POST /v1/economy/shop/quests/{quest_id}/claim", h.shopClaim)
}

func (h *Handler) createPack(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.CreatePack(r.Context(), bearerToken(r), raw))
}

func (h *Handler) uploadURL(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.UploadURL(r.Context(), bearerToken(r), raw))
}

func (h *Handler) importJob(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.Import(r.Context(), bearerToken(r), r.Header.Get("Idempotency-Key"), raw))
}

func (h *Handler) job(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.Job(r.Context(), bearerToken(r), r.PathValue("id")))
}

func (h *Handler) recordingUploadURL(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.RecordingUploadURL(r.Context(), bearerToken(r), raw))
}

func (h *Handler) recordingNotes(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.CreateRecordingNotes(r.Context(), bearerToken(r), r.Header.Get("Idempotency-Key"), raw))
}

func (h *Handler) recordingJob(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.RecordingJob(r.Context(), bearerToken(r), r.PathValue("id")))
}

func (h *Handler) packDetail(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.PackDetail(r.Context(), bearerToken(r), r.PathValue("pack_id")))
}

func (h *Handler) packMap(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.PackMap(r.Context(), bearerToken(r), r.PathValue("pack_id")))
}

func (h *Handler) packMaterials(w http.ResponseWriter, r *http.Request) {
	limit, cursor, qerr := pageQuery(r)
	if qerr != nil {
		h.finish(w, r, Result{Err: qerr})
		return
	}
	h.finish(w, r, h.svc.PackMaterials(r.Context(), bearerToken(r), r.PathValue("pack_id"), limit, cursor))
}

func (h *Handler) materialReadURL(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.MaterialReadURL(r.Context(), bearerToken(r), r.PathValue("material_id")))
}

func (h *Handler) packPracticeCards(w http.ResponseWriter, r *http.Request) {
	limit, cursor, qerr := pageQuery(r)
	if qerr != nil {
		h.finish(w, r, Result{Err: qerr})
		return
	}
	nodeID, qerr := optionalQuery(r, "node_id")
	if qerr != nil {
		h.finish(w, r, Result{Err: qerr})
		return
	}
	h.finish(w, r, h.svc.PackPracticeCards(r.Context(), bearerToken(r), r.PathValue("pack_id"), limit, cursor, nodeID))
}

func (h *Handler) createPracticeGeneration(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.CreatePracticeGeneration(r.Context(), bearerToken(r), r.Header.Get("Idempotency-Key"), r.PathValue("pack_id"), raw))
}

func (h *Handler) practiceGeneration(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.PracticeGeneration(r.Context(), bearerToken(r), r.PathValue("job_id")))
}

func (h *Handler) cancelPracticeGeneration(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.CancelPracticeGeneration(r.Context(), bearerToken(r), r.PathValue("job_id")))
}

func (h *Handler) createPracticeSession(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.CreatePracticeSession(r.Context(), bearerToken(r), r.Header.Get("Idempotency-Key"), r.PathValue("pack_id"), raw))
}

func (h *Handler) activePracticeSession(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.ActivePracticeSession(r.Context(), bearerToken(r), r.PathValue("pack_id")))
}

func (h *Handler) practiceSession(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.PracticeSession(r.Context(), bearerToken(r), r.PathValue("session_id")))
}

func (h *Handler) submitPracticeAnswer(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.SubmitPracticeAnswer(r.Context(), bearerToken(r), r.Header.Get("Idempotency-Key"), r.PathValue("session_id"), raw))
}

func (h *Handler) practiceHint(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.CreatePracticeHint(r.Context(), bearerToken(r), r.Header.Get("Idempotency-Key"), r.PathValue("session_id"), raw))
}

func (h *Handler) practiceSolution(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.CreatePracticeSolution(r.Context(), bearerToken(r), r.Header.Get("Idempotency-Key"), r.PathValue("session_id"), raw))
}

func (h *Handler) practiceFollowup(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.CreatePracticeFollowup(r.Context(), bearerToken(r), r.Header.Get("Idempotency-Key"), r.PathValue("session_id"), raw))
}

func (h *Handler) practiceResult(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.PracticeResult(r.Context(), bearerToken(r), r.PathValue("session_id")))
}

func (h *Handler) practiceFocusSkip(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.CreatePracticeFocusSkip(r.Context(), bearerToken(r), r.PathValue("session_id"), raw))
}

func (h *Handler) packLeaderboard(w http.ResponseWriter, r *http.Request) {
	limit, cursor, qerr := pageQuery(r)
	if qerr != nil {
		h.finish(w, r, Result{Err: qerr})
		return
	}
	h.finish(w, r, h.svc.PackLeaderboard(r.Context(), bearerToken(r), r.PathValue("pack_id"), limit, cursor))
}

func pageQuery(r *http.Request) (int, string, *Error) {
	limit := 50
	query := r.URL.Query()
	if _, ok := query["limit"]; ok {
		raw := query.Get("limit")
		n, err := strconv.Atoi(raw)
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

func (h *Handler) skip(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.Skip(r.Context(), bearerToken(r), r.Header.Get("Idempotency-Key"), raw))
}

func (h *Handler) finish(w http.ResponseWriter, r *http.Request, result Result) {
	id := currentID(w, r)
	resultCode := "ok"
	if result.Err != nil {
		resultCode = result.Err.Code
		writeError(w, id, result.Err)
	} else {
		writeJSON(w, result.Status, result.Body)
	}
	if h.log != nil {
		h.log.Info("knowledge", "path", r.URL.Path, "result", resultCode)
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

func readBody(r *http.Request) ([]byte, error) {
	return readBodyWithLimit(r, maxBodyBytes)
}

func readBodyWithLimit(r *http.Request, limit int) ([]byte, error) {
	defer func() { _ = r.Body.Close() }()
	return io.ReadAll(io.LimitReader(r.Body, int64(limit)+1))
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
		w.Header().Set("X-Request-Id", "unknown")
		return "unknown"
	}
	id := hex.EncodeToString(buf)
	w.Header().Set("X-Request-Id", id)
	return id
}

func jsonString(value string) string {
	raw, err := json.Marshal(value)
	if err != nil {
		return `""`
	}
	return string(raw)
}

func (h *Handler) economyMonsters(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.GetMonsters(r.Context(), bearerToken(r)))
}

func (h *Handler) economyEggHatch(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.HatchEgg(r.Context(), bearerToken(r)))
}

func (h *Handler) confirmRewardDayTextShown(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		return
	}
	h.finish(w, r, h.svc.ConfirmRewardDayTextShown(r.Context(), bearerToken(r), raw))
}

func (h *Handler) economyStreak(w http.ResponseWriter, r *http.Request) {
	month := r.URL.Query().Get("month")
	roundID := r.URL.Query().Get("round_id")
	h.finish(w, r, h.svc.GetStreak(r.Context(), bearerToken(r), month, roundID))
}

func (h *Handler) economyStreakAckUpgrade(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		return
	}
	h.finish(w, r, h.svc.AckStreakUpgrade(r.Context(), bearerToken(r), raw))
}

func (h *Handler) economyStreakRepair(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		return
	}
	h.finish(w, r, h.svc.UseStreakRepair(r.Context(), bearerToken(r), raw))
}

func (h *Handler) economyWallet(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.GetWallet(r.Context(), bearerToken(r)))
}

func (h *Handler) shopHintPacks(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		return
	}
	h.finish(w, r, h.svc.ShopStub(r.Context(), bearerToken(r), raw))
}

func (h *Handler) shopBlueHearts(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		return
	}
	h.finish(w, r, h.svc.ShopStub(r.Context(), bearerToken(r), raw))
}

func (h *Handler) shopUnlimited(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		return
	}
	h.finish(w, r, h.svc.ShopStub(r.Context(), bearerToken(r), raw))
}

func (h *Handler) setPackTitle(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.SetPackTitle(r.Context(), bearerToken(r), r.PathValue("pack_id"), raw))
}

func (h *Handler) recognizeTitle(w http.ResponseWriter, r *http.Request) {
	raw, err := readBodyWithLimit(r, maxRecognizeTitleBodyBytes)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.RecognizeTitle(r.Context(), bearerToken(r), raw))
}

func (h *Handler) aiChatReply(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.AiChatReply(r.Context(), bearerToken(r), raw))
}

func (h *Handler) ensureStepCourse(w http.ResponseWriter, r *http.Request) {
	var req struct {
		NodeID      string `json:"node_id"`
		NewVersion  bool   `json:"new_version"`
		CourseTitle string `json:"course_title"`
	}
	raw, err := readBody(r)
	if err == nil && len(raw) > 0 {
		_ = json.Unmarshal(raw, &req)
	}
	if req.NewVersion {
		h.finish(w, r, h.svc.EnsureStepCourseNewVersion(r.Context(), bearerToken(r), r.PathValue("pack_id"), req.CourseTitle))
		return
	}
	h.finish(w, r, h.svc.EnsureStepCourse(r.Context(), bearerToken(r), r.PathValue("pack_id"), req.NodeID))
}

func (h *Handler) askStepCourse(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.AskStepCourse(r.Context(), bearerToken(r), r.PathValue("pack_id"), r.PathValue("course_id"), raw))
}

func (h *Handler) deleteStepCourse(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.DeleteStepCourse(r.Context(), bearerToken(r), r.PathValue("pack_id"), r.PathValue("course_id")))
}

func (h *Handler) regenerateStepCourse(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.RegenerateStepCourse(r.Context(), bearerToken(r), r.PathValue("pack_id"), r.PathValue("course_id")))
}

func (h *Handler) saveStepCourseDeletedSteps(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.SaveStepCourseDeletedSteps(r.Context(), bearerToken(r), r.PathValue("pack_id"), r.PathValue("course_id"), raw))
}

func (h *Handler) saveStepCourseProgress(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.SaveStepCourseProgress(r.Context(), bearerToken(r), r.PathValue("pack_id"), r.PathValue("course_id"), raw))
}

func (h *Handler) answerStepCourseQuestion(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.AnswerStepCourseQuestion(r.Context(), bearerToken(r), r.PathValue("pack_id"), r.PathValue("course_id"), raw))
}

func (h *Handler) hintStepCourseQuestion(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.HintStepCourseQuestion(r.Context(), bearerToken(r), r.PathValue("pack_id"), r.PathValue("course_id"), raw))
}


func (h *Handler) shopHome(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.GetShop(r.Context(), bearerToken(r)))
}

func (h *Handler) shopPurchase(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.PurchaseShopSKU(r.Context(), bearerToken(r), r.Header.Get("Idempotency-Key"), raw))
}

func (h *Handler) shopChestPurchase(w http.ResponseWriter, r *http.Request) {
	raw, _ := readBody(r)
	h.finish(w, r, h.svc.PurchaseShopChest(r.Context(), bearerToken(r), r.Header.Get("Idempotency-Key"), raw))
}

func (h *Handler) shopChestOpen(w http.ResponseWriter, r *http.Request) {
	raw, _ := readBody(r)
	h.finish(w, r, h.svc.OpenShopChest(r.Context(), bearerToken(r), r.Header.Get("Idempotency-Key"), raw))
}

func (h *Handler) shopDarkModePurchase(w http.ResponseWriter, r *http.Request) {
	raw, _ := readBody(r)
	h.finish(w, r, h.svc.PurchaseDarkMode(r.Context(), bearerToken(r), r.Header.Get("Idempotency-Key"), raw))
}

func (h *Handler) shopDarkModeSet(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.SetDarkMode(r.Context(), bearerToken(r), raw))
}

func (h *Handler) shopFollow(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.RecordShopFollow(r.Context(), bearerToken(r), raw))
}

func (h *Handler) shopClaimAll(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.ClaimAllShopQuests(r.Context(), bearerToken(r)))
}

func (h *Handler) shopClaim(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.ClaimShopQuest(r.Context(), bearerToken(r), r.PathValue("quest_id")))
}
