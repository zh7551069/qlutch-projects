package knowledge

import (
	"bytes"
	"context"
	"encoding/json"
	"io"
	"net/http"
	"strings"
	"time"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
)

func (s *Service) library() (libraryStore, bool) {
	lib, ok := s.store.(libraryStore)
	return lib, ok
}

func (h *Handler) starCard(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.StarCard(r.Context(), bearerToken(r), r.PathValue("pack_id"), r.PathValue("card_id"), true))
}
func (h *Handler) unstarCard(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.StarCard(r.Context(), bearerToken(r), r.PathValue("pack_id"), r.PathValue("card_id"), false))
}
func (h *Handler) starredCards(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.StarredCards(r.Context(), bearerToken(r), r.PathValue("pack_id")))
}
func (h *Handler) getPracticeCard(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.GetPracticeCard(r.Context(), bearerToken(r), r.PathValue("pack_id"), r.PathValue("card_id")))
}
func (h *Handler) putPracticeCard(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.SavePracticeCard(r.Context(), bearerToken(r), r.PathValue("pack_id"), r.PathValue("card_id"), raw))
}
func (h *Handler) deletePracticeCards(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.DeletePracticeCardsPublic(r.Context(), bearerToken(r), r.PathValue("pack_id"), raw))
}
func (h *Handler) movePracticeCards(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.MovePracticeCards(r.Context(), bearerToken(r), r.PathValue("pack_id"), raw))
}
func (h *Handler) deleteMaterial(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.DeleteNote(r.Context(), bearerToken(r), r.PathValue("material_id")))
}
func (h *Handler) polishMaterial(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.PolishNote(r.Context(), bearerToken(r), r.PathValue("material_id")))
}
func (h *Handler) recordingSummary(w http.ResponseWriter, r *http.Request) {
	raw, err := readBody(r)
	if err != nil {
		h.finish(w, r, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
		return
	}
	h.finish(w, r, h.svc.AppendRecordingSummary(r.Context(), bearerToken(r), r.PathValue("material_id"), raw))
}
func (h *Handler) subdecks(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.Subdecks(r.Context(), bearerToken(r), r.PathValue("pack_id")))
}
func (h *Handler) listStepCourses(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.ListPackStepCourses(r.Context(), bearerToken(r), r.PathValue("pack_id")))
}
func (h *Handler) materialText(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.MaterialText(r.Context(), bearerToken(r), r.PathValue("material_id")))
}

type cardEditBody struct {
	CardType         string           `json:"card_type"`
	Stem             string           `json:"stem"`
	Options          []practiceOption `json:"options"`
	CorrectOptionIDs []string         `json:"correct_option_ids"`
}

type cardIDsBody struct {
	CardIDs      []string `json:"card_ids"`
	TargetPackID string   `json:"target_pack_id"`
}

type recordingSummaryBody struct {
	RecordingMaterialID string `json:"recording_material_id"`
}

func cardView(card practiceCard) map[string]any {
	return map[string]any{
		"card_id":            card.ID,
		"pack_id":            card.PackID,
		"card_type":          card.Type,
		"stem":               card.Stem,
		"options":            card.Options,
		"correct_option_ids": card.CorrectIDs,
		"title":              card.Title,
	}
}

func (s *Service) StarCard(ctx context.Context, token, packID, cardID string, star bool) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, token)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	lib, ok := s.library()
	if !ok {
		return Result{Err: codeErr("INTERNAL")}
	}
	if _, err := s.ownedPack(ctx, account, packID); err != nil {
		return Result{Err: err}
	}
	card, err := lib.FindPracticeCard(ctx, packID, cardID)
	if err != nil || card == nil {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	if star {
		err = lib.StarCard(ctx, account.UserID, packID, cardID)
	} else {
		err = lib.UnstarCard(ctx, account.UserID, packID, cardID)
	}
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.marshal(http.StatusOK, map[string]any{"card_id": cardID, "starred": star})
}

func (s *Service) StarredCards(ctx context.Context, token, packID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, token)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	lib, ok := s.library()
	if !ok {
		return Result{Err: codeErr("INTERNAL")}
	}
	if _, err := s.ownedPack(ctx, account, packID); err != nil {
		return Result{Err: err}
	}
	cards, err := lib.ListStarredCards(ctx, account.UserID, packID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	items := make([]map[string]any, 0, len(cards))
	for _, card := range cards {
		items = append(items, map[string]any{"card_id": card.ID, "pack_id": card.PackID, "title": card.Title, "starred": true})
	}
	return s.marshal(http.StatusOK, map[string]any{"items": items})
}

func (s *Service) GetPracticeCard(ctx context.Context, token, packID, cardID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, token)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	lib, ok := s.library()
	if !ok {
		return Result{Err: codeErr("INTERNAL")}
	}
	if _, err := s.ownedPack(ctx, account, packID); err != nil {
		return Result{Err: err}
	}
	card, err := lib.FindPracticeCard(ctx, packID, cardID)
	if err != nil || card == nil {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	return s.marshal(http.StatusOK, cardView(*card))
}

func (s *Service) SavePracticeCard(ctx context.Context, token, packID, cardID string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, token)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	lib, ok := s.library()
	if !ok {
		return Result{Err: codeErr("INTERNAL")}
	}
	if _, err := s.ownedPack(ctx, account, packID); err != nil {
		return Result{Err: err}
	}
	var body cardEditBody
	if decErr := decodeObject(raw, &body); decErr != nil {
		return Result{Err: decErr}
	}
	if strings.TrimSpace(body.Stem) == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	card, err := lib.FindPracticeCard(ctx, packID, cardID)
	if err != nil || card == nil {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	card.Type = body.CardType
	card.Stem = body.Stem
	card.Options = body.Options
	card.CorrectIDs = body.CorrectOptionIDs
	card.Title = body.Stem
	if err := lib.UpdatePracticeCard(ctx, *card); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.marshal(http.StatusOK, cardView(*card))
}

func (s *Service) DeletePracticeCardsPublic(ctx context.Context, token, packID string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, token)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	lib, ok := s.library()
	if !ok {
		return Result{Err: codeErr("INTERNAL")}
	}
	if _, err := s.ownedPack(ctx, account, packID); err != nil {
		return Result{Err: err}
	}
	var body cardIDsBody
	if decErr := decodeObject(raw, &body); decErr != nil {
		return Result{Err: decErr}
	}
	if len(body.CardIDs) == 0 {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	if err := s.store.DeletePracticeCards(ctx, packID, body.CardIDs); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if err := lib.DeleteStarsForCards(ctx, packID, body.CardIDs); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.marshal(http.StatusOK, map[string]any{"deleted": body.CardIDs})
}

func (s *Service) MovePracticeCards(ctx context.Context, token, packID string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, token)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	lib, ok := s.library()
	if !ok {
		return Result{Err: codeErr("INTERNAL")}
	}
	if _, err := s.ownedPack(ctx, account, packID); err != nil {
		return Result{Err: err}
	}
	var body cardIDsBody
	if decErr := decodeObject(raw, &body); decErr != nil {
		return Result{Err: decErr}
	}
	if len(body.CardIDs) == 0 || body.TargetPackID == "" || body.TargetPackID == packID {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	if _, err := s.ownedPack(ctx, account, body.TargetPackID); err != nil {
		return Result{Err: err}
	}
	if err := lib.MovePracticeCards(ctx, packID, body.TargetPackID, body.CardIDs); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.marshal(http.StatusOK, map[string]any{"moved": body.CardIDs, "target_pack_id": body.TargetPackID})
}

func (s *Service) ownedNote(ctx context.Context, userID, materialID string) (*material, *Error) {
	mat, err := s.store.FindMaterial(ctx, materialID)
	if err != nil {
		return nil, codeErr("INTERNAL")
	}
	if mat == nil || mat.UserID != userID || mat.Source != "paste_note" {
		return nil, codeErr("NOT_FOUND")
	}
	return mat, nil
}

func (s *Service) noteBody(ctx context.Context, mat *material) (string, error) {
	lib, ok := s.library()
	if ok {
		if body, found, err := lib.LoadMaterialText(ctx, mat.ID); err != nil {
			return "", err
		} else if found {
			return body, nil
		}
	}
	body, found, err := s.blobs.Read(ctx, mat.ObjectKey)
	if err != nil || !found {
		return "", errStorage
	}
	return string(body), nil
}

func (s *Service) saveNoteBody(ctx context.Context, mat *material, text string) error {
	lib, ok := s.library()
	if !ok {
		return errStorage
	}
	if err := s.putBlob(ctx, mat.ObjectKey, mat.ContentType, []byte(text)); err != nil {
		return err
	}
	if err := lib.SaveMaterialText(ctx, mat.ID, text); err != nil {
		return err
	}
	return lib.UpdateMaterialSize(ctx, mat.ID, int64(len([]byte(text))))
}

func (s *Service) putBlob(ctx context.Context, key, contentType string, body []byte) error {
	if m, ok := s.blobs.(*MemoryBlobs); ok {
		m.Put(key, body)
		return nil
	}
	if contentType == "" {
		contentType = "text/plain"
	}
	uploadURL, headers, _, err := s.blobs.PresignPut(ctx, key, contentType)
	if err != nil || uploadURL == "" {
		return errStorage
	}
	req, err := http.NewRequestWithContext(ctx, http.MethodPut, uploadURL, bytes.NewReader(body))
	if err != nil {
		return errStorage
	}
	for k, v := range headers {
		req.Header.Set(k, v)
	}
	resp, err := http.DefaultClient.Do(req)
	if err != nil {
		return errStorage
	}
	defer resp.Body.Close()
	_, _ = io.Copy(io.Discard, resp.Body)
	if resp.StatusCode < 200 || resp.StatusCode >= 300 {
		return errStorage
	}
	return nil
}

func (s *Service) MaterialText(ctx context.Context, token, materialID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, token)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	mat, noteErr := s.ownedNote(ctx, account.UserID, materialID)
	if noteErr != nil {
		return Result{Err: noteErr}
	}
	text, err := s.noteBody(ctx, mat)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.marshal(http.StatusOK, map[string]any{"material_id": mat.ID, "text": text})
}

func (s *Service) DeleteNote(ctx context.Context, token, materialID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, token)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	lib, ok := s.library()
	if !ok {
		return Result{Err: codeErr("INTERNAL")}
	}
	mat, noteErr := s.ownedNote(ctx, account.UserID, materialID)
	if noteErr != nil {
		return Result{Err: noteErr}
	}
	if err := lib.DeleteMaterial(ctx, mat.ID); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if m, ok := s.blobs.(*MemoryBlobs); ok {
		m.Remove(mat.ObjectKey)
	}
	return s.marshal(http.StatusOK, map[string]any{"material_id": mat.ID, "deleted": true})
}

func (s *Service) PolishNote(ctx context.Context, token, materialID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, token)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	mat, noteErr := s.ownedNote(ctx, account.UserID, materialID)
	if noteErr != nil {
		return Result{Err: noteErr}
	}
	original, err := s.noteBody(ctx, mat)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if s.runtime == nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	polished, err := s.runtime.ChatReply(ctx, "请润色下面的学习笔记，只返回润色后的全文，不要解释：\n"+original)
	if err != nil || strings.TrimSpace(polished) == "" {
		return Result{Err: codeErr("INTERNAL")}
	}
	if err := s.saveNoteBody(ctx, mat, polished); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.marshal(http.StatusOK, map[string]any{"material_id": mat.ID, "text": polished})
}

func (s *Service) AppendRecordingSummary(ctx context.Context, token, materialID string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, token)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	mat, noteErr := s.ownedNote(ctx, account.UserID, materialID)
	if noteErr != nil {
		return Result{Err: noteErr}
	}
	var body recordingSummaryBody
	if decErr := decodeObject(raw, &body); decErr != nil {
		return Result{Err: decErr}
	}
	if body.RecordingMaterialID == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	rec, err := s.store.FindRecordingMaterial(ctx, body.RecordingMaterialID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if rec == nil || rec.UserID != account.UserID {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	audio, found, readErr := s.blobs.Read(ctx, rec.ObjectKey)
	if readErr != nil || !found || len(audio) == 0 {
		return Result{Err: codeErr("INTERNAL")}
	}
	if s.runtime == nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	transcript, err := transcribeAudio(ctx, s.runtime, rec.ContentType, audio)
	if err != nil || strings.TrimSpace(transcript) == "" {
		return Result{Err: codeErr("INTERNAL")}
	}
	summary, err := s.runtime.ChatReply(ctx, "请把下面的录音文字整理成学习笔记摘要，只返回摘要：\n"+transcript)
	if err != nil || strings.TrimSpace(summary) == "" {
		return Result{Err: codeErr("INTERNAL")}
	}
	original, err := s.noteBody(ctx, mat)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	next := strings.TrimRight(original, "\n") + "\n\n" + strings.TrimSpace(summary)
	if err := s.saveNoteBody(ctx, mat, next); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.marshal(http.StatusOK, map[string]any{"material_id": mat.ID, "text": next})
}

func transcribeAudio(ctx context.Context, runtime *airuntime.Runtime, contentType string, audio []byte) (string, error) {
	res, err := runtime.Call(ctx, airuntime.LedgerEntry{
		SceneCode: airuntime.SceneS01,
		Subclass:  airuntime.SubclassASR,
		Media:     contentType,
		Fragments: [][]byte{audio},
	})
	if err != nil {
		return "", err
	}
	if strings.TrimSpace(res.RawText) != "" {
		return res.RawText, nil
	}
	return "", errStorage
}

func (s *Service) Subdecks(ctx context.Context, token, packID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, token)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	lib, ok := s.library()
	if !ok {
		return Result{Err: codeErr("INTERNAL")}
	}
	if _, err := s.ownedPack(ctx, account, packID); err != nil {
		return Result{Err: err}
	}
	items, err := lib.ListSubdecks(ctx, account.UserID, packID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	out := make([]map[string]any, 0, len(items))
	for _, item := range items {
		out = append(out, map[string]any{"pack_id": item.ID, "title": item.Title, "parent_pack_id": packID})
	}
	return s.marshal(http.StatusOK, map[string]any{"items": out})
}

func (s *Service) ListPackStepCourses(ctx context.Context, token, packID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, token)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	if _, err := s.ownedPack(ctx, account, packID); err != nil {
		return Result{Err: err}
	}
	rows, err := s.store.ListStepCoursesByUser(ctx, account.UserID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	out := make([]map[string]any, 0)
	for _, row := range rows {
		if row.PackID != packID || row.DeletedAt != nil {
			continue
		}
		out = append(out, map[string]any{"course_id": row.ID, "course_title": row.CourseTitle, "node_id": row.NodeID})
	}
	return s.marshal(http.StatusOK, map[string]any{"items": out})
}

var _ = json.Marshal
var _ = time.Now


func (h *Handler) deckTargets(w http.ResponseWriter, r *http.Request) {
	h.finish(w, r, h.svc.DeckTargets(r.Context(), bearerToken(r)))
}

func (s *Service) DeckTargets(ctx context.Context, token string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, token)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	lib, ok := s.library()
	if !ok {
		return Result{Err: codeErr("INTERNAL")}
	}
	items, err := lib.ListUserPacks(ctx, account.UserID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	out := make([]map[string]any, 0, len(items))
	for _, item := range items {
		parent, _ := lib.PackParent(ctx, item.ID)
		out = append(out, map[string]any{"pack_id": item.ID, "title": item.Title, "parent_pack_id": parent})
	}
	return s.marshal(http.StatusOK, map[string]any{"items": out})
}
