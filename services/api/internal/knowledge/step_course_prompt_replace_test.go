package knowledge

import (
	"context"
	"encoding/json"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
	"time"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

func TestS03InventoryUpgradeRewritesPreReplacementCurrentDefault(t *testing.T) {
	ctx := context.Background()
	for _, source := range []string{bodySourceLegacy, bodySourceManaged} {
		store := newMemoryStore()
		if err := store.UpsertPromptTemplate(ctx, promptTemplate{
			ID: "scene-S03", Kind: "scene", Key: "S03", Title: "AI 生成分步课程",
			Body: airuntime.PreReplacementCurrentDefaultS03Prompt(), BodySource: source,
		}); err != nil {
			t.Fatal(err)
		}
		svc := &Service{store: store, now: func() time.Time { return time.Now().UTC() }}
		svc.maybeUpgradeS03Inventory(ctx)
		got, ok, err := store.FindPromptTemplate(ctx, "scene", "S03")
		if err != nil || !ok {
			t.Fatalf("find: %v ok=%v", err, ok)
		}
		if got.Body != airuntime.DefaultS03Prompt {
			t.Fatalf("source %s: inventory was not upgraded to the new default", source)
		}
		if msg := svc.s03InventoryMismatch(ctx); msg != "" {
			t.Fatalf("upgraded inventory reported mismatch: %s", msg)
		}
	}
}

func TestS03InventoryUpgradeLeavesCustomBody(t *testing.T) {
	ctx := context.Background()
	store := newMemoryStore()
	custom := "管理员自己写的分步课程提示词"
	if err := store.UpsertPromptTemplate(ctx, promptTemplate{
		ID: "scene-S03", Kind: "scene", Key: "S03", Title: "AI 生成分步课程",
		Body: custom, BodySource: bodySourceManaged,
	}); err != nil {
		t.Fatal(err)
	}
	svc := &Service{store: store, now: func() time.Time { return time.Now().UTC() }}
	svc.maybeUpgradeS03Inventory(ctx)
	got, _, _ := store.FindPromptTemplate(ctx, "scene", "S03")
	if got.Body != custom {
		t.Fatalf("custom inventory changed: %q", got.Body)
	}
	if effectiveAdminBody(got) != custom {
		t.Fatal("custom managed body should still be displayed")
	}
}

func TestS03AdminDisplayShowsNewDefaultForPreReplacementBody(t *testing.T) {
	old := airuntime.PreReplacementCurrentDefaultS03Prompt()
	for _, source := range []string{bodySourceLegacy, bodySourceManaged} {
		item := promptTemplate{ID: "scene-S03", Kind: "scene", Key: "S03", Body: old, BodySource: source}
		if effectiveAdminBody(item) != airuntime.DefaultS03Prompt {
			t.Fatalf("source %s: admin display did not show the new default", source)
		}
	}
	custom := promptTemplate{ID: "scene-S03", Kind: "scene", Key: "S03", Body: "自定义正文", BodySource: bodySourceManaged}
	if effectiveAdminBody(custom) != "自定义正文" {
		t.Fatal("custom managed body was rewritten for display")
	}
}

func TestS03AdminReadUpgradesPreReplacementInventory(t *testing.T) {
	ctx := context.Background()
	store := newMemoryStore()
	if err := store.UpsertPromptTemplate(ctx, promptTemplate{
		ID: "scene-S03", Kind: "scene", Key: "S03", Title: "AI 生成分步课程",
		Body: airuntime.PreReplacementCurrentDefaultS03Prompt(), BodySource: bodySourceManaged,
	}); err != nil {
		t.Fatal(err)
	}
	upgradeS03InventoryOnAdminRead(ctx, store)
	got, _, _ := store.FindPromptTemplate(ctx, "scene", "S03")
	if got.Body != airuntime.DefaultS03Prompt {
		t.Fatal("admin read did not upgrade the pre-replacement default")
	}

	custom := "另一份自定义提示词"
	if err := store.UpsertPromptTemplate(ctx, promptTemplate{
		ID: "scene-S03", Kind: "scene", Key: "S03", Title: "AI 生成分步课程",
		Body: custom, BodySource: bodySourceManaged,
	}); err != nil {
		t.Fatal(err)
	}
	upgradeS03InventoryOnAdminRead(ctx, store)
	got, _, _ = store.FindPromptTemplate(ctx, "scene", "S03")
	if got.Body != custom {
		t.Fatal("admin read changed a custom body")
	}
}

func TestS03AdminListUpgradesAndShowsNewDefault(t *testing.T) {
	ctx := context.Background()
	store := newMemoryStore()
	if err := store.UpsertPromptTemplate(ctx, promptTemplate{
		ID: "scene-S03", Kind: "scene", Key: "S03", Title: "AI 生成分步课程",
		Body: airuntime.PreReplacementCurrentDefaultS03Prompt(), BodySource: bodySourceManaged,
	}); err != nil {
		t.Fatal(err)
	}
	mux := http.NewServeMux()
	MountPromptAdmin(mux, store)
	req := httptest.NewRequest(http.MethodGet, "/v1/admin/prompt-templates", nil)
	rec := httptest.NewRecorder()
	mux.ServeHTTP(rec, req)
	if rec.Code != 200 {
		t.Fatalf("status %d body=%s", rec.Code, rec.Body.String())
	}
	var listed struct {
		Items []promptTemplateDTO `json:"items"`
	}
	if err := json.Unmarshal(rec.Body.Bytes(), &listed); err != nil {
		t.Fatal(err)
	}
	if len(listed.Items) != 1 || listed.Items[0].Body != strings.TrimSpace(airuntime.DefaultS03Prompt) {
		t.Fatalf("admin list did not show the new default: %+v", listed.Items)
	}
	got, _, _ := store.FindPromptTemplate(ctx, "scene", "S03")
	if got.Body != airuntime.DefaultS03Prompt {
		t.Fatal("admin list did not rewrite the stored pre-replacement default")
	}
}

func TestStepCoursePersistsElevenBlockTypes(t *testing.T) {
	types := []string{
		"objective", "knowledge_point", "definition", "cause", "case", "process",
		"worked_example", "comparison", "misconception", "analogy", "summary",
	}
	var blocks []map[string]any
	for _, typ := range types {
		block := map[string]any{"type": typ, "text": typ + " 正文", "title": typ}
		if typ == "knowledge_point" {
			block["underlines"] = []map[string]string{{"text": "knowledge_point"}}
		}
		if typ == "process" {
			block["items"] = []map[string]any{{"index": 1, "title": "步骤名", "body": "步骤说明"}}
		}
		if typ == "comparison" {
			block["items"] = []map[string]any{
				{"title": "一边", "body": "说明"},
				{"title": "另一边", "body": "说明"},
			}
			block["text"] = "差别"
		}
		blocks = append(blocks, block)
	}
	rawObj := map[string]any{
		"course_title": "课",
		"steps": []any{map[string]any{
			"index": 1, "title": "步骤",
			"explain": map[string]any{
				"lead": "引导句", "list_title": "", "items": []any{}, "closing": "", "blocks": blocks,
			},
			"questions": []any{map[string]any{
				"hard": false, "question": "题干？",
				"choices": []any{
					map[string]any{"option_id": "a", "text": "A"},
					map[string]any{"option_id": "b", "text": "B"},
					map[string]any{"option_id": "c", "text": "C"},
					map[string]any{"option_id": "d", "text": "D"},
				},
				"correct_option_ids": []any{"b"},
				"hint":               map[string]any{"mode": "remove_option", "remove_option_id": "a", "answer_first_letter": "", "text": "方向"},
				"explanation":        "因为材料",
			}},
			"followups": map[string]any{
				"explain_more": map[string]any{"lead": "再讲", "bullets": []any{}},
				"more_details": map[string]any{"lead": "细节", "bullets": []any{}},
			},
		}},
		"skip_reason": "",
	}
	raw, err := json.Marshal(rawObj)
	if err != nil {
		t.Fatal(err)
	}
	parsed, ok := parseAndValidateStepCourse(string(raw))
	if !ok {
		t.Fatal("course with 11 block types was rejected")
	}
	if len(parsed.Steps[0].Explain.Blocks) != 11 {
		t.Fatalf("blocks %d", len(parsed.Steps[0].Explain.Blocks))
	}
	stored, err := json.Marshal(parsed)
	if err != nil {
		t.Fatal(err)
	}
	store := newMemoryStore()
	row := stepCourseRow{
		ID: "crs_types", UserID: "u1", PackID: "p1", NodeID: "",
		CourseTitle: "课", ContentJSON: stored, AskLogJSON: json.RawMessage("[]"),
	}
	if err := store.UpsertStepCourse(context.Background(), row); err != nil {
		t.Fatal(err)
	}
	got, err := store.FindStepCourse(context.Background(), "u1", "p1", "")
	if err != nil || got == nil {
		t.Fatalf("find stored course: %v", err)
	}
	var back stepCourseContent
	if err := json.Unmarshal(got.ContentJSON, &back); err != nil {
		t.Fatal(err)
	}
	if len(back.Steps[0].Explain.Blocks) != 11 {
		t.Fatalf("stored blocks %d", len(back.Steps[0].Explain.Blocks))
	}
	for i, typ := range types {
		if back.Steps[0].Explain.Blocks[i].Type != typ {
			t.Fatalf("block %d type %s, want %s", i, back.Steps[0].Explain.Blocks[i].Type, typ)
		}
	}
	cmp := back.Steps[0].Explain.Blocks[7]
	if cmp.Type != "comparison" || len(cmp.Items) != 2 || cmp.Items[0].Title != "一边" || cmp.Text != "差别" {
		t.Fatalf("comparison not preserved: %+v", cmp)
	}
}

type countingS03Provider struct {
	calls    int
	template string
	response string
}

func (p *countingS03Provider) Complete(_ context.Context, req airuntime.ProviderRequest) (airuntime.ProviderResponse, error) {
	p.calls++
	p.template = req.TemplateVersion
	return airuntime.ProviderResponse{Text: p.response, RawText: p.response}, nil
}

func loginCourseTestUser(t *testing.T) (*identity.Service, string, string) {
	t.Helper()
	ident, err := identity.New(identity.Options{
		Sender:               identity.DiscardSender{},
		CaptchaCode:          func() (string, error) { return "7K3M", nil },
		AcceptStagingFixture: true,
	})
	if err != nil {
		t.Fatal(err)
	}
	phone := "13800018881"
	chRaw, _ := json.Marshal(map[string]string{"region_code": "+86", "phone_national": phone, "purpose": "register"})
	ch := ident.Challenge(context.Background(), chRaw)
	if ch.Err != nil {
		t.Fatalf("challenge: %+v", ch.Err)
	}
	var cap struct {
		CaptchaID string `json:"captcha_id"`
	}
	if err := json.Unmarshal(ch.Body, &cap); err != nil {
		t.Fatal(err)
	}
	sendRaw, _ := json.Marshal(map[string]string{
		"region_code": "+86", "phone_national": phone, "purpose": "register",
		"captcha_id": cap.CaptchaID, "captcha_answer": "7K3M",
	})
	sent := ident.Send(context.Background(), "course-prompt-send", sendRaw, "127.0.0.1")
	if sent.Err != nil {
		t.Fatalf("send: %+v", sent.Err)
	}
	verRaw, _ := json.Marshal(map[string]string{
		"region_code": "+86", "phone_national": phone, "purpose": "register",
		"code": identity.StagingFixtureCode(),
	})
	ver := ident.Verify(context.Background(), verRaw, "127.0.0.1")
	if ver.Err != nil {
		t.Fatalf("verify: %+v", ver.Err)
	}
	var sess struct {
		AccessToken string `json:"access_token"`
		Account     struct {
			UserID string `json:"user_id"`
		} `json:"account"`
	}
	if err := json.Unmarshal(ver.Body, &sess); err != nil {
		t.Fatal(err)
	}
	if sess.AccessToken == "" || sess.Account.UserID == "" {
		t.Fatalf("login body %s", ver.Body)
	}
	return ident, sess.AccessToken, sess.Account.UserID
}

func TestExistingStepCourseIsReturnedWithoutRegeneration(t *testing.T) {
	ctx := context.Background()
	ident, token, userID := loginCourseTestUser(t)
	store := newMemoryStore()
	provider := &countingS03Provider{response: `{"course_title":"新课","steps":[],"skip_reason":""}`}
	rt := airuntime.New()
	rt.SetProvider(provider)
	svc, err := New(Options{Identity: ident, Store: store, Runtime: rt})
	if err != nil {
		t.Fatal(err)
	}
	packID, err := svc.CreateOwnedPack(ctx, userID)
	if err != nil {
		t.Fatal(err)
	}
	stored := `{"course_title":"已落库课程","steps":[{"index":1,"title":"旧步骤","explain":{"lead":"旧引导","list_title":"","items":[],"closing":""},"questions":[],"followups":{"explain_more":{"lead":"a","bullets":[]},"more_details":{"lead":"b","bullets":[]}}}],"skip_reason":""}`
	if err := store.UpsertStepCourse(ctx, stepCourseRow{
		ID: "crs_existing", UserID: userID, PackID: packID, NodeID: "",
		CourseTitle: "已落库课程", ContentJSON: json.RawMessage(stored), AskLogJSON: json.RawMessage("[]"),
	}); err != nil {
		t.Fatal(err)
	}
	res := svc.EnsureStepCourse(ctx, token, packID, "")
	if res.Err != nil || res.Status != 200 {
		t.Fatalf("ensure status %d err %+v", res.Status, res.Err)
	}
	if provider.calls != 0 {
		t.Fatalf("existing course regenerated, calls=%d", provider.calls)
	}
	var dto struct {
		CourseTitle string `json:"course_title"`
		Content     struct {
			CourseTitle string `json:"course_title"`
		} `json:"content"`
	}
	if err := json.Unmarshal(res.Body, &dto); err != nil {
		t.Fatal(err)
	}
	if dto.CourseTitle != "已落库课程" || dto.Content.CourseTitle != "已落库课程" {
		t.Fatalf("returned %+v", dto)
	}
}

func TestExplicitRegenerateUsesNewDefaultS03Prompt(t *testing.T) {
	ctx := context.Background()
	ident, token, userID := loginCourseTestUser(t)
	store := newMemoryStore()
	courseJSON := `{"course_title":"重生课程","steps":[{"index":1,"title":"步骤","explain":{"lead":"引导句","list_title":"","items":[],"closing":"","blocks":[{"type":"objective","text":"目标"},{"type":"summary","text":"小结"}]},"questions":[{"hard":false,"question":"题干？","choices":[{"option_id":"a","text":"A"},{"option_id":"b","text":"B"},{"option_id":"c","text":"C"},{"option_id":"d","text":"D"}],"correct_option_ids":["b"],"hint":{"mode":"remove_option","remove_option_id":"a","answer_first_letter":"","text":"方向"},"explanation":"因为材料"}],"followups":{"explain_more":{"lead":"再讲","bullets":[]},"more_details":{"lead":"细节","bullets":[]}}}],"skip_reason":""}`
	provider := &countingS03Provider{response: courseJSON}
	rt := airuntime.New()
	rt.SetProvider(provider)
	blobs := NewMemoryBlobs()
	svc, err := New(Options{Identity: ident, Store: store, Runtime: rt, Blobs: blobs})
	if err != nil {
		t.Fatal(err)
	}
	packID, err := svc.CreateOwnedPack(ctx, userID)
	if err != nil {
		t.Fatal(err)
	}
	blobs.Put("mat/regen.txt", []byte("材料正文：光合作用把光能转成化学能。"))
	if err := store.InsertMaterial(ctx, material{ID: "mat_regen", PackID: packID, UserID: userID, ContentType: "text/plain", ObjectKey: "mat/regen.txt"}); err != nil {
		t.Fatal(err)
	}
	if err := store.UpsertStepCourse(ctx, stepCourseRow{
		ID: "crs_regen", UserID: userID, PackID: packID, NodeID: "",
		CourseTitle: "旧课", ContentJSON: json.RawMessage(`{"course_title":"旧课","steps":[]}`), AskLogJSON: json.RawMessage("[]"),
	}); err != nil {
		t.Fatal(err)
	}
	res := svc.RegenerateStepCourse(ctx, token, packID, "crs_regen")
	if res.Err != nil || res.Status != 200 {
		t.Fatalf("regen status %d err %+v body %s", res.Status, res.Err, res.Body)
	}
	if provider.calls != 1 {
		t.Fatalf("regen calls %d", provider.calls)
	}
	if provider.template != airuntime.DefaultS03Prompt {
		t.Fatal("explicit regenerate did not use the new DefaultS03Prompt")
	}
	if !strings.Contains(string(res.Body), "objective") || !strings.Contains(string(res.Body), "summary") {
		t.Fatalf("regenerated blocks missing: %s", res.Body)
	}
}
