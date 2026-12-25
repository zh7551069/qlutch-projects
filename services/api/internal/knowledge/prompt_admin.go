package knowledge

import (
	"context"
	"encoding/json"
	"net/http"
	"strings"
	"time"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
)

type promptStore interface {
	ListPromptTemplates(ctx context.Context) ([]promptTemplate, error)
	UpsertPromptTemplate(ctx context.Context, item promptTemplate) error
	FindPromptBody(ctx context.Context, kind, key string) (string, bool, error)
	FindPromptTemplate(ctx context.Context, kind, key string) (promptTemplate, bool, error)
	GetPromptTemplate(ctx context.Context, id string) (promptTemplate, bool, error)
	NextPromptVersionNo(ctx context.Context, templateID string) (int, error)
	InsertPromptVersion(ctx context.Context, ver promptTemplateVersion) error
	ListPromptVersions(ctx context.Context, templateID string) ([]promptTemplateVersion, error)
	GetPromptVersion(ctx context.Context, templateID string, versionNo int) (promptTemplateVersion, bool, error)
	SyncPromptNaturalTitles(ctx context.Context) error
}

type promptTemplateDTO struct {
	ID               string    `json:"id"`
	Kind             string    `json:"kind"`
	Key              string    `json:"key"`
	Title            string    `json:"title"`
	Body             string    `json:"body"`
	BodySource       string    `json:"bodySource"`
	UsageStatus      string    `json:"usageStatus"`
	CurrentVersionNo int       `json:"currentVersionNo"`
	UpdatedAt        time.Time `json:"updatedAt"`
}

// InstallPromptLookups wires A35 prompt_templates into airuntime scene/learning lookups.
// Legacy rows still go through EffectiveS0x so old seeds keep today's defaults.
// Managed rows (saved in admin) are returned as-is and are never silently replaced.
func InstallPromptLookups(store promptStore) {
	if store == nil {
		return
	}
	airuntime.SetGlobalPromptLookup(func(scene string) (string, bool) {
		item, ok, err := store.FindPromptTemplate(context.Background(), "scene", scene)
		if err != nil || !ok || strings.TrimSpace(item.Body) == "" {
			return "", false
		}
		if item.BodySource == bodySourceManaged {
			// A managed row whose body is still the pre-replacement S03 default is shown as the new default.
			if scene == airuntime.SceneS03 && strings.TrimSpace(item.Body) == airuntime.PreReplacementCurrentDefaultS03Prompt() {
				return airuntime.DefaultS03Prompt, true
			}
			return item.Body, true
		}
		switch scene {
		case airuntime.SceneS01:
			return airuntime.EffectiveS01Prompt(item.Body), true
		case airuntime.SceneS02:
			return airuntime.EffectiveS02Prompt(item.Body), true
		case airuntime.SceneS03:
			return airuntime.EffectiveS03Prompt(item.Body), true
		case airuntime.SceneS04:
			return airuntime.EffectiveS04Prompt(item.Body), true
		default:
			return item.Body, true
		}
	})
	airuntime.SetLearningPromptLookup(func(mode string) (string, bool) {
		item, ok, err := store.FindPromptTemplate(context.Background(), "learning_mode", mode)
		if err != nil || !ok || strings.TrimSpace(item.Body) == "" {
			return "", false
		}
		return item.Body, true
	})
}

// SeedDefaultPromptTemplates inserts A35 defaults when the table is empty.
func SeedDefaultPromptTemplates(ctx context.Context, store promptStore) error {
	if store == nil {
		return nil
	}
	rows, err := store.ListPromptTemplates(ctx)
	if err != nil {
		return err
	}
	if len(rows) > 0 {
		_ = store.SyncPromptNaturalTitles(ctx)
		return nil
	}
	now := time.Now().UTC()
	defaults := []promptTemplate{
		{ID: "scene-S01", Kind: "scene", Key: "S01", Title: DesiredSeedTitle("scene", "S01"), Body: airuntime.DefaultS01Prompt, BodySource: bodySourceLegacy, UpdatedAt: now},
		{ID: "scene-S02", Kind: "scene", Key: "S02", Title: DesiredSeedTitle("scene", "S02"), Body: airuntime.DefaultS02Prompt, BodySource: bodySourceLegacy, UpdatedAt: now},
		{ID: "scene-S03", Kind: "scene", Key: "S03", Title: DesiredSeedTitle("scene", "S03"), Body: airuntime.DefaultS03Prompt, BodySource: bodySourceLegacy, UpdatedAt: now},
		{ID: "scene-S04", Kind: "scene", Key: "S04", Title: DesiredSeedTitle("scene", "S04"), Body: airuntime.DefaultS04Prompt, BodySource: bodySourceLegacy, UpdatedAt: now},
		{ID: "scene-S05", Kind: "scene", Key: "S05", Title: DesiredSeedTitle("scene", "S05"), Body: "模板 S05。按场景需要填写提示词。", BodySource: bodySourceLegacy, UpdatedAt: now},
		{ID: "scene-S06", Kind: "scene", Key: "S06", Title: DesiredSeedTitle("scene", "S06"), Body: "模板 S06。按场景需要填写提示词。", BodySource: bodySourceLegacy, UpdatedAt: now},
		{ID: "learn-memory", Kind: "learning_mode", Key: "memory", Title: DesiredSeedTitle("learning_mode", "memory"), Body: "记忆模式专用提示词：在地图与题卡生成时强调可背诵与回忆，保持输出结构化。", BodySource: bodySourceLegacy, UpdatedAt: now},
		{ID: "learn-notes", Kind: "learning_mode", Key: "notes", Title: DesiredSeedTitle("learning_mode", "notes"), Body: "笔记专用提示词：在地图与题卡生成时强调整理与摘要，保持输出结构化。", BodySource: bodySourceLegacy, UpdatedAt: now},
		{ID: "learn-step_by_step", Kind: "learning_mode", Key: "step_by_step", Title: DesiredSeedTitle("learning_mode", "step_by_step"), Body: "逐步讲解专用提示词：在地图与题卡生成时强调分步推导，保持输出结构化。", BodySource: bodySourceLegacy, UpdatedAt: now},
	}
	for _, item := range defaults {
		if err := store.UpsertPromptTemplate(ctx, item); err != nil {
			return err
		}
	}
	return nil
}

func effectiveAdminBody(item promptTemplate) string {
	if item.BodySource == bodySourceManaged {
		// A managed S03 row whose body is still the pre-replacement default is shown as the new default.
		if item.Kind == "scene" && item.Key == "S03" && strings.TrimSpace(item.Body) == airuntime.PreReplacementCurrentDefaultS03Prompt() {
			return airuntime.DefaultS03Prompt
		}
		return item.Body
	}
	switch item.Key {
	case "S01":
		return airuntime.EffectiveS01Prompt(item.Body)
	case "S02":
		return airuntime.EffectiveS02Prompt(item.Body)
	case "S03":
		return airuntime.EffectiveS03Prompt(item.Body)
	case "S04":
		return airuntime.EffectiveS04Prompt(item.Body)
	default:
		return item.Body
	}
}

func toPromptDTO(ctx context.Context, store promptStore, item promptTemplate) promptTemplateDTO {
	title := NaturalDisplayTitle(item.Kind, item.Key, item.Title)
	versionNo := 0
	if vers, err := store.ListPromptVersions(ctx, item.ID); err == nil && len(vers) > 0 {
		versionNo = vers[0].VersionNo
	}
	return promptTemplateDTO{
		ID:               item.ID,
		Kind:             item.Kind,
		Key:              item.Key,
		Title:            title,
		Body:             effectiveAdminBody(item),
		BodySource:       item.BodySource,
		UsageStatus:      PromptUsageStatus(item.Kind, item.Key),
		CurrentVersionNo: versionNo,
		UpdatedAt:        item.UpdatedAt,
	}
}

func saveManagedPrompt(ctx context.Context, store promptStore, id, title, body, source string, rolledBackFrom *int) (promptTemplateDTO, error) {
	existing, ok, err := store.GetPromptTemplate(ctx, id)
	if err != nil {
		return promptTemplateDTO{}, err
	}
	if !ok {
		return promptTemplateDTO{}, errNotFound
	}
	if strings.TrimSpace(title) == "" {
		title = NaturalDisplayTitle(existing.Kind, existing.Key, existing.Title)
	}
	if strings.TrimSpace(body) == "" {
		return promptTemplateDTO{}, errNotFound
	}
	next, err := store.NextPromptVersionNo(ctx, id)
	if err != nil {
		return promptTemplateDTO{}, err
	}
	item := promptTemplate{
		ID:         id,
		Kind:       existing.Kind,
		Key:        existing.Key,
		Title:      title,
		Body:       body,
		BodySource: bodySourceManaged,
		UpdatedAt:  time.Now().UTC(),
	}
	if err := store.UpsertPromptTemplate(ctx, item); err != nil {
		return promptTemplateDTO{}, err
	}
	ver := promptTemplateVersion{
		VersionID:               newPromptVersionID(id, next),
		TemplateID:              id,
		VersionNo:               next,
		Title:                   title,
		Body:                    body,
		Source:                  source,
		RolledBackFromVersionNo: rolledBackFrom,
	}
	if err := store.InsertPromptVersion(ctx, ver); err != nil {
		return promptTemplateDTO{}, err
	}
	return toPromptDTO(ctx, store, item), nil
}

// upgradeS03InventoryOnAdminRead rewrites an S03 inventory body that is still the
// pre-replacement current default (including a managed row) to the new DefaultS03Prompt.
// Custom bodies are left unchanged.
func upgradeS03InventoryOnAdminRead(ctx context.Context, store promptStore) {
	item, ok, err := store.FindPromptTemplate(ctx, "scene", airuntime.SceneS03)
	if err != nil || !ok {
		return
	}
	body := strings.TrimSpace(item.Body)
	if body != airuntime.PreReplacementCurrentDefaultS03Prompt() {
		return
	}
	verNo, verr := store.NextPromptVersionNo(ctx, item.ID)
	if verr == nil {
		_ = store.InsertPromptVersion(ctx, promptTemplateVersion{
			VersionID:  newPromptVersionID(item.ID, verNo),
			TemplateID: item.ID,
			VersionNo:  verNo,
			Title:      item.Title + " (pre-replacement default upgrade)",
			Body:       body,
			Source:     "step_course_prompt_replace_upgrade",
			CreatedAt:  time.Now().UTC(),
		})
	}
	item.Body = airuntime.DefaultS03Prompt
	item.BodySource = "default"
	item.UpdatedAt = time.Now().UTC()
	_ = store.UpsertPromptTemplate(ctx, item)
}

// MountPromptAdmin registers A35 prompt template read/write/version routes.
// Note: these routes currently have no auth middleware (same as before this change).
func MountPromptAdmin(mux *http.ServeMux, store promptStore) {
	if mux == nil || store == nil {
		return
	}
	mux.HandleFunc("GET /v1/admin/prompt-templates", func(w http.ResponseWriter, r *http.Request) {
		upgradeS03InventoryOnAdminRead(r.Context(), store)
		items, err := store.ListPromptTemplates(r.Context())
		if err != nil {
			writeJSON(w, http.StatusInternalServerError, []byte(`{"error":{"code":"INTERNAL"}}`))
			return
		}
		out := make([]promptTemplateDTO, 0, len(items))
		for _, item := range items {
			out = append(out, toPromptDTO(r.Context(), store, item))
		}
		raw, _ := json.Marshal(map[string]any{"items": out})
		writeJSON(w, http.StatusOK, raw)
	})
	mux.HandleFunc("PUT /v1/admin/prompt-templates/{id}", func(w http.ResponseWriter, r *http.Request) {
		id := strings.TrimSpace(r.PathValue("id"))
		if id == "" {
			writeJSON(w, http.StatusNotFound, []byte(`{"error":{"code":"NOT_FOUND"}}`))
			return
		}
		var body struct {
			Title string `json:"title"`
			Body  string `json:"body"`
			Kind  string `json:"kind"`
			Key   string `json:"key"`
		}
		if err := json.NewDecoder(r.Body).Decode(&body); err != nil {
			writeJSON(w, http.StatusBadRequest, []byte(`{"error":{"code":"VALIDATION"}}`))
			return
		}
		dto, err := saveManagedPrompt(r.Context(), store, id, body.Title, body.Body, "save", nil)
		if err != nil {
			if err == errNotFound {
				writeJSON(w, http.StatusNotFound, []byte(`{"error":{"code":"NOT_FOUND"}}`))
				return
			}
			writeJSON(w, http.StatusInternalServerError, []byte(`{"error":{"code":"INTERNAL"}}`))
			return
		}
		raw, _ := json.Marshal(dto)
		writeJSON(w, http.StatusOK, raw)
	})
	mux.HandleFunc("GET /v1/admin/prompt-templates/{id}/versions", func(w http.ResponseWriter, r *http.Request) {
		id := strings.TrimSpace(r.PathValue("id"))
		if id == "" {
			writeJSON(w, http.StatusNotFound, []byte(`{"error":{"code":"NOT_FOUND"}}`))
			return
		}
		if _, ok, err := store.GetPromptTemplate(r.Context(), id); err != nil || !ok {
			writeJSON(w, http.StatusNotFound, []byte(`{"error":{"code":"NOT_FOUND"}}`))
			return
		}
		vers, err := store.ListPromptVersions(r.Context(), id)
		if err != nil {
			writeJSON(w, http.StatusInternalServerError, []byte(`{"error":{"code":"INTERNAL"}}`))
			return
		}
		raw, _ := json.Marshal(map[string]any{"items": vers})
		writeJSON(w, http.StatusOK, raw)
	})
	mux.HandleFunc("POST /v1/admin/prompt-templates/{id}/rollback", func(w http.ResponseWriter, r *http.Request) {
		id := strings.TrimSpace(r.PathValue("id"))
		if id == "" {
			writeJSON(w, http.StatusNotFound, []byte(`{"error":{"code":"NOT_FOUND"}}`))
			return
		}
		var body struct {
			VersionNo int `json:"versionNo"`
		}
		if err := json.NewDecoder(r.Body).Decode(&body); err != nil || body.VersionNo <= 0 {
			writeJSON(w, http.StatusBadRequest, []byte(`{"error":{"code":"VALIDATION"}}`))
			return
		}
		ver, ok, err := store.GetPromptVersion(r.Context(), id, body.VersionNo)
		if err != nil {
			writeJSON(w, http.StatusInternalServerError, []byte(`{"error":{"code":"INTERNAL"}}`))
			return
		}
		if !ok {
			writeJSON(w, http.StatusNotFound, []byte(`{"error":{"code":"NOT_FOUND"}}`))
			return
		}
		from := ver.VersionNo
		dto, err := saveManagedPrompt(r.Context(), store, id, ver.Title, ver.Body, "rollback", &from)
		if err != nil {
			if err == errNotFound {
				writeJSON(w, http.StatusNotFound, []byte(`{"error":{"code":"NOT_FOUND"}}`))
				return
			}
			writeJSON(w, http.StatusInternalServerError, []byte(`{"error":{"code":"INTERNAL"}}`))
			return
		}
		raw, _ := json.Marshal(dto)
		writeJSON(w, http.StatusOK, raw)
	})
}
