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
}

// InstallPromptLookups wires A35 prompt_templates into airuntime scene/learning lookups.
func InstallPromptLookups(store promptStore) {
	if store == nil {
		return
	}
	airuntime.SetGlobalPromptLookup(func(scene string) (string, bool) {
		body, ok, err := store.FindPromptBody(context.Background(), "scene", scene)
		if err != nil || !ok {
			return "", false
		}
		return body, true
	})
	airuntime.SetLearningPromptLookup(func(mode string) (string, bool) {
		body, ok, err := store.FindPromptBody(context.Background(), "learning_mode", mode)
		if err != nil || !ok {
			return "", false
		}
		return body, true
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
		return nil
	}
	now := time.Now().UTC()
	defaults := []promptTemplate{
		{ID: "scene-S01", Kind: "scene", Key: "S01", Title: "S01 场景模板", Body: "模板 S01。只根据这一次给出的单个片段输出 JSON，不要输出其它文字。对象形状：{\"catalogs\":[{\"title\":\"\",\"chapters\":[{\"title\":\"\",\"points\":[{\"title\":\"\"}]}]}]}。标题保持简短。", UpdatedAt: now},
		{ID: "scene-S02", Kind: "scene", Key: "S02", Title: "S02 场景模板", Body: "模板 S02。只根据节点标题输出 JSON，题干数量有限。不要输出材料正文。", UpdatedAt: now},
		{ID: "scene-S03", Kind: "scene", Key: "S03", Title: "S03 场景模板", Body: "模板 S03。按场景需要填写提示词。", UpdatedAt: now},
		{ID: "scene-S04", Kind: "scene", Key: "S04", Title: "S04 场景模板", Body: "模板 S04。按场景需要填写提示词。", UpdatedAt: now},
		{ID: "scene-S05", Kind: "scene", Key: "S05", Title: "S05 场景模板", Body: "模板 S05。按场景需要填写提示词。", UpdatedAt: now},
		{ID: "scene-S06", Kind: "scene", Key: "S06", Title: "S06 场景模板", Body: "模板 S06。按场景需要填写提示词。", UpdatedAt: now},
		{ID: "learn-memory", Kind: "learning_mode", Key: "memory", Title: "记忆模式", Body: "记忆模式专用提示词：在地图与题卡生成时强调可背诵与回忆，保持输出结构化。", UpdatedAt: now},
		{ID: "learn-notes", Kind: "learning_mode", Key: "notes", Title: "笔记", Body: "笔记专用提示词：在地图与题卡生成时强调整理与摘要，保持输出结构化。", UpdatedAt: now},
		{ID: "learn-step_by_step", Kind: "learning_mode", Key: "step_by_step", Title: "逐步讲解", Body: "逐步讲解专用提示词：在地图与题卡生成时强调分步推导，保持输出结构化。", UpdatedAt: now},
	}
	for _, item := range defaults {
		if err := store.UpsertPromptTemplate(ctx, item); err != nil {
			return err
		}
	}
	return nil
}

// MountPromptAdmin registers A35 prompt template read/write routes.
func MountPromptAdmin(mux *http.ServeMux, store promptStore) {
	if mux == nil || store == nil {
		return
	}
	mux.HandleFunc("GET /v1/admin/prompt-templates", func(w http.ResponseWriter, r *http.Request) {
		items, err := store.ListPromptTemplates(r.Context())
		if err != nil {
			writeJSON(w, http.StatusInternalServerError, []byte(`{"error":{"code":"INTERNAL"}}`))
			return
		}
		raw, _ := json.Marshal(map[string]any{"items": items})
		writeJSON(w, http.StatusOK, raw)
	})
	mux.HandleFunc("PUT /v1/admin/prompt-templates/{id}", func(w http.ResponseWriter, r *http.Request) {
		id := strings.TrimSpace(r.PathValue("id"))
		if id == "" {
			writeJSON(w, http.StatusNotFound, []byte(`{"error":{"code":"NOT_FOUND"}}`))
			return
		}
		var body promptTemplate
		if err := json.NewDecoder(r.Body).Decode(&body); err != nil {
			writeJSON(w, http.StatusBadRequest, []byte(`{"error":{"code":"VALIDATION"}}`))
			return
		}
		body.ID = id
		if body.Kind == "" || body.Key == "" || body.Body == "" {
			writeJSON(w, http.StatusBadRequest, []byte(`{"error":{"code":"VALIDATION"}}`))
			return
		}
		if body.Title == "" {
			body.Title = body.Key
		}
		if err := store.UpsertPromptTemplate(r.Context(), body); err != nil {
			writeJSON(w, http.StatusInternalServerError, []byte(`{"error":{"code":"INTERNAL"}}`))
			return
		}
		raw, _ := json.Marshal(body)
		writeJSON(w, http.StatusOK, raw)
	})
}
