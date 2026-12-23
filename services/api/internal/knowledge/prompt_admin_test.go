package knowledge

import (
	"bytes"
	"context"
	"encoding/json"
	"net/http"
	"net/http/httptest"
	"testing"
	"time"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
)

func TestPromptAdminSaveVersionsAndRollback(t *testing.T) {
	store := newMemoryStore()
	ctx := context.Background()
	now := time.Now().UTC()
	if err := store.UpsertPromptTemplate(ctx, promptTemplate{
		ID: "scene-S02", Kind: "scene", Key: "S02",
		Title: "S02 场景模板", Body: "模板 S02。只根据节点标题输出 JSON。",
		BodySource: bodySourceLegacy, UpdatedAt: now,
	}); err != nil {
		t.Fatal(err)
	}
	_ = store.SyncPromptNaturalTitles(ctx)

	mux := http.NewServeMux()
	MountPromptAdmin(mux, store)

	req := httptest.NewRequest(http.MethodGet, "/v1/admin/prompt-templates", nil)
	rec := httptest.NewRecorder()
	mux.ServeHTTP(rec, req)
	if rec.Code != 200 {
		t.Fatalf("list status %d", rec.Code)
	}
	var listed struct {
		Items []promptTemplateDTO `json:"items"`
	}
	if err := json.Unmarshal(rec.Body.Bytes(), &listed); err != nil {
		t.Fatal(err)
	}
	if len(listed.Items) != 1 {
		t.Fatalf("want 1 item, got %d", len(listed.Items))
	}
	item := listed.Items[0]
	if item.Title != "AI 生成题卡" {
		t.Fatalf("title=%q", item.Title)
	}
	if item.BodySource != bodySourceLegacy {
		t.Fatalf("bodySource=%q", item.BodySource)
	}
	if item.Body != airuntime.DefaultS02Prompt {
		t.Fatal("list should expose effective default body for legacy seed")
	}

	payload := map[string]string{"title": "AI 生成题卡", "body": "自定义出题提示词正文"}
	raw, _ := json.Marshal(payload)
	req = httptest.NewRequest(http.MethodPut, "/v1/admin/prompt-templates/scene-S02", bytes.NewReader(raw))
	rec = httptest.NewRecorder()
	mux.ServeHTTP(rec, req)
	if rec.Code != 200 {
		t.Fatalf("save status %d body=%s", rec.Code, rec.Body.String())
	}
	var saved promptTemplateDTO
	if err := json.Unmarshal(rec.Body.Bytes(), &saved); err != nil {
		t.Fatal(err)
	}
	if saved.BodySource != bodySourceManaged || saved.CurrentVersionNo != 1 || saved.Body != "自定义出题提示词正文" {
		t.Fatalf("saved=%+v", saved)
	}

	gotManaged := resolveLookupBody(t, store, "S02")
	if gotManaged != "自定义出题提示词正文" {
		t.Fatalf("managed lookup got %q", gotManaged)
	}

	payload = map[string]string{"title": "AI 生成题卡", "body": "第二版出题提示词"}
	raw, _ = json.Marshal(payload)
	req = httptest.NewRequest(http.MethodPut, "/v1/admin/prompt-templates/scene-S02", bytes.NewReader(raw))
	rec = httptest.NewRecorder()
	mux.ServeHTTP(rec, req)
	if rec.Code != 200 {
		t.Fatalf("save2 status %d", rec.Code)
	}

	req = httptest.NewRequest(http.MethodGet, "/v1/admin/prompt-templates/scene-S02/versions", nil)
	rec = httptest.NewRecorder()
	mux.ServeHTTP(rec, req)
	var vers struct {
		Items []promptTemplateVersion `json:"items"`
	}
	if err := json.Unmarshal(rec.Body.Bytes(), &vers); err != nil {
		t.Fatal(err)
	}
	if len(vers.Items) != 2 || vers.Items[0].VersionNo != 2 {
		t.Fatalf("versions=%+v", vers.Items)
	}

	rb, _ := json.Marshal(map[string]int{"versionNo": 1})
	req = httptest.NewRequest(http.MethodPost, "/v1/admin/prompt-templates/scene-S02/rollback", bytes.NewReader(rb))
	rec = httptest.NewRecorder()
	mux.ServeHTTP(rec, req)
	if rec.Code != 200 {
		t.Fatalf("rollback status %d body=%s", rec.Code, rec.Body.String())
	}
	var rolled promptTemplateDTO
	if err := json.Unmarshal(rec.Body.Bytes(), &rolled); err != nil {
		t.Fatal(err)
	}
	if rolled.CurrentVersionNo != 3 || rolled.Body != "自定义出题提示词正文" {
		t.Fatalf("rolled=%+v", rolled)
	}
	req = httptest.NewRequest(http.MethodGet, "/v1/admin/prompt-templates/scene-S02/versions", nil)
	rec = httptest.NewRecorder()
	mux.ServeHTTP(rec, req)
	_ = json.Unmarshal(rec.Body.Bytes(), &vers)
	if len(vers.Items) != 3 || vers.Items[0].Source != "rollback" || vers.Items[0].RolledBackFromVersionNo == nil || *vers.Items[0].RolledBackFromVersionNo != 1 {
		t.Fatalf("after rollback versions=%+v", vers.Items)
	}
	if resolveLookupBody(t, store, "S02") != "自定义出题提示词正文" {
		t.Fatal("after rollback lookup should use rolled body")
	}
}

func TestInstallPromptLookupsLegacyUsesDefault(t *testing.T) {
	store := newMemoryStore()
	ctx := context.Background()
	if err := store.UpsertPromptTemplate(ctx, promptTemplate{
		ID: "scene-S02", Kind: "scene", Key: "S02",
		Title: "S02 场景模板", Body: "模板 S02。只根据节点标题输出 JSON。",
		BodySource: bodySourceLegacy,
	}); err != nil {
		t.Fatal(err)
	}
	if resolveLookupBody(t, store, "S02") != airuntime.DefaultS02Prompt {
		t.Fatal("legacy effective should be default")
	}
	if err := store.UpsertPromptTemplate(ctx, promptTemplate{
		ID: "scene-S02", Kind: "scene", Key: "S02",
		Title: "AI 生成题卡", Body: "只根据节点标题——但这是人工保存的正文",
		BodySource: bodySourceManaged,
	}); err != nil {
		t.Fatal(err)
	}
	got := resolveLookupBody(t, store, "S02")
	if got != "只根据节点标题——但这是人工保存的正文" {
		t.Fatalf("managed body rewritten: %q", got)
	}
}

func resolveLookupBody(t *testing.T, store promptStore, scene string) string {
	t.Helper()
	item, ok, err := store.FindPromptTemplate(context.Background(), "scene", scene)
	if err != nil || !ok {
		t.Fatalf("find: %v ok=%v", err, ok)
	}
	if item.BodySource == bodySourceManaged {
		return item.Body
	}
	switch scene {
	case "S02":
		return airuntime.EffectiveS02Prompt(item.Body)
	case "S01":
		return airuntime.EffectiveS01Prompt(item.Body)
	default:
		return item.Body
	}
}

func TestNaturalDisplayTitle(t *testing.T) {
	if NaturalDisplayTitle("scene", "S02", "S02 场景模板") != "AI 生成题卡" {
		t.Fatal("S02 title")
	}
	if NaturalDisplayTitle("learning_mode", "memory", "记忆模式") != "记忆模式补充要求" {
		t.Fatal("memory title")
	}
	if PromptUsageStatus("scene", "S03") != "unused" {
		t.Fatal("S03 unused")
	}
}
