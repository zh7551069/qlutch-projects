package knowledge

import (
	"bytes"
	"context"
	"encoding/json"
	"errors"
	"log/slog"
	"os"
	"path/filepath"
	"strings"
	"testing"
	"unicode/utf8"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
)

func TestParseAndValidateStepCourseDetailedStages(t *testing.T) {
	empty := parseAndValidateStepCourseDetailed("")
	if empty.OK || empty.Stage != "empty_return" {
		t.Fatalf("empty: %+v", empty)
	}

	badJSON := parseAndValidateStepCourseDetailed("not-json")
	if badJSON.OK || badJSON.Stage != "json_parse" || badJSON.Excerpt == "" {
		t.Fatalf("json: %+v", badJSON)
	}

	noSteps := parseAndValidateStepCourseDetailed("{\"course_title\":\"x\",\"steps\":[]}")
	if noSteps.OK || noSteps.Stage != "validation" || noSteps.Detail == "" {
		t.Fatalf("validation: %+v", noSteps)
	}

	_, ok := parseAndValidateStepCourse("")
	if ok {
		t.Fatal("wrapper empty should fail")
	}
}

func attrMap(attrs []any) map[string]any {
	out := map[string]any{}
	for i := 0; i+1 < len(attrs); i += 2 {
		key, _ := attrs[i].(string)
		out[key] = attrs[i+1]
	}
	return out
}

func withTempFailureDir(t *testing.T) string {
	t.Helper()
	dir := t.TempDir()
	prev := stepCourseFailureLogDir
	stepCourseFailureLogDir = dir
	t.Cleanup(func() { stepCourseFailureLogDir = prev })
	return dir
}

func readOnlyFailureFile(t *testing.T, dir string) (string, string) {
	t.Helper()
	entries, err := os.ReadDir(dir)
	if err != nil {
		t.Fatal(err)
	}
	var files []string
	for _, e := range entries {
		if !e.IsDir() {
			files = append(files, e.Name())
		}
	}
	if len(files) != 1 {
		t.Fatalf("failure files = %v", files)
	}
	body, err := os.ReadFile(filepath.Join(dir, files[0]))
	if err != nil {
		t.Fatal(err)
	}
	return files[0], string(body)
}

func decodeHints(t *testing.T, attrs map[string]any) []stepCourseHintLog {
	t.Helper()
	raw, _ := attrs["hints"].(string)
	var hints []stepCourseHintLog
	if err := json.Unmarshal([]byte(raw), &hints); err != nil {
		t.Fatalf("hints %q: %v", raw, err)
	}
	return hints
}

func longStringHintReturn() string {
	middle := strings.Repeat("中间内容保留换行\\n", 40)
	return "{\n  \"course_title\": \"失败课\",\n  \"steps\": [\n    {\n      \"index\": 1,\n      \"title\": \"一步\",\n      \"questions\": [\n        {\"question\": \"题干\", \"hint\": \"先看第二个选项\"}\n      ]\n    }\n  ],\n  \"pad\": \"" + middle + "\"\n}"
}

func TestStepCourseFailureLogStringHintParseFailure(t *testing.T) {
	dir := withTempFailureDir(t)
	raw := longStringHintReturn()
	if utf8.RuneCountInString(raw) <= 500 {
		t.Fatalf("fixture too short: %d", utf8.RuneCountInString(raw))
	}
	parsed := parseAndValidateStepCourseDetailed(raw)
	if parsed.OK || parsed.Stage != "json_parse" {
		t.Fatalf("parsed %+v", parsed)
	}
	if !strings.Contains(parsed.Detail, "hint") {
		t.Fatalf("detail %q", parsed.Detail)
	}
	attrs := attrMap(stepCourseFailureAttrs(parsed.Stage, "pack_d539c16b92e67cfcc0f7f737bbc5f15c", "", 12, parsed.Detail, parsed.Excerpt, raw, "", true))
	name, body := readOnlyFailureFile(t, dir)
	if body != raw {
		t.Fatal("saved return differs from model return")
	}
	if !strings.Contains(body, "先看第二个选项") || !strings.Contains(body, "\n") {
		t.Fatal("saved return lost hint or newlines")
	}
	if !strings.HasSuffix(name, "-pack_d539c16b92e67cfcc0f7f737bbc5f15c-pack.txt") {
		t.Fatalf("file name %s", name)
	}
	if attrs["raw_len"] != utf8.RuneCountInString(raw) {
		t.Fatalf("raw_len %v", attrs["raw_len"])
	}
	if attrs["raw_complete"] != true {
		t.Fatalf("raw_complete %v", attrs["raw_complete"])
	}
	path, _ := attrs["raw_file"].(string)
	if filepath.Base(path) != name {
		t.Fatalf("raw_file %q name %q", path, name)
	}
	if _, ok := attrs["raw_file_error"]; ok {
		t.Fatal("unexpected raw_file_error")
	}
	if _, ok := attrs["raw"]; ok {
		t.Fatal("complete raw should stay in the file")
	}
	if attrs["stage"] != "json_parse" || attrs["raw_excerpt"] == "" || attrs["validation_item"] == "" {
		t.Fatalf("existing fields %+v", attrs)
	}
	hints := decodeHints(t, attrs)
	if len(hints) != 1 || hints[0].Type != "string" || hints[0].Raw != "\"先看第二个选项\"" || hints[0].StepIndex != 0 || hints[0].QuestionIndex != 0 {
		t.Fatalf("hints %+v", hints)
	}
	if attrs["hints_scan_complete"] != true {
		t.Fatalf("scan %v", attrs["hints_scan_complete"])
	}
}

func TestStepCourseFailureLogSyntaxErrorKeepsEarlierHints(t *testing.T) {
	dir := withTempFailureDir(t)
	raw := "{\"course_title\":\"坏\",\"steps\":[{\"questions\":[{\"hint\":\"已经读到\"},{\"hint\":"
	parsed := parseAndValidateStepCourseDetailed(raw)
	if parsed.OK || parsed.Stage != "json_parse" {
		t.Fatalf("parsed %+v", parsed)
	}
	attrs := attrMap(stepCourseFailureAttrs(parsed.Stage, "pack_syntax", "node_1", 3, parsed.Detail, parsed.Excerpt, raw, "", true))
	name, body := readOnlyFailureFile(t, dir)
	if body != raw {
		t.Fatal("syntax failure return was changed")
	}
	if !strings.Contains(name, "-pack_syntax-node_1.txt") {
		t.Fatalf("file name %s", name)
	}
	hints := decodeHints(t, attrs)
	if len(hints) != 1 || hints[0].Type != "string" || hints[0].Raw != "\"已经读到\"" {
		t.Fatalf("hints %+v", hints)
	}
	if attrs["hints_scan_complete"] != false {
		t.Fatalf("scan %v", attrs["hints_scan_complete"])
	}
}

func TestStepCourseFailureLogValidationFailureRecordsObjectHint(t *testing.T) {
	dir := withTempFailureDir(t)
	raw := "{\"course_title\":\"x\",\"steps\":[{\"index\":1,\"title\":\"\",\"explain\":{\"lead\":\"\"},\"questions\":[{\"hint\":{\"mode\":\"remove_option\",\"text\":\"对象提示\"}}]}]}"
	parsed := parseAndValidateStepCourseDetailed(raw)
	if parsed.OK || parsed.Stage != "validation" {
		t.Fatalf("parsed %+v", parsed)
	}
	attrs := attrMap(stepCourseFailureAttrs(parsed.Stage, "pack_obj", "", 4, parsed.Detail, parsed.Excerpt, raw, "", true))
	_, body := readOnlyFailureFile(t, dir)
	if body != raw {
		t.Fatal("validation return was changed")
	}
	hints := decodeHints(t, attrs)
	if len(hints) != 1 || hints[0].Type != "object" || !strings.Contains(hints[0].Raw, "对象提示") || !strings.HasPrefix(hints[0].Raw, "{") {
		t.Fatalf("hints %+v", hints)
	}
	if attrs["hints_scan_complete"] != true {
		t.Fatalf("scan %v", attrs["hints_scan_complete"])
	}
}

func TestStepCourseFailureLogMissingHint(t *testing.T) {
	dir := withTempFailureDir(t)
	raw := "{\"course_title\":\"x\",\"steps\":[{\"index\":1,\"title\":\"\",\"explain\":{\"lead\":\"\"},\"questions\":[{\"question\":\"没有提示\"}]}]}"
	parsed := parseAndValidateStepCourseDetailed(raw)
	if parsed.OK || parsed.Stage != "validation" {
		t.Fatalf("parsed %+v", parsed)
	}
	attrs := attrMap(stepCourseFailureAttrs(parsed.Stage, "pack_missing", "", 4, parsed.Detail, parsed.Excerpt, raw, "", true))
	_, body := readOnlyFailureFile(t, dir)
	if body != raw {
		t.Fatal("missing-hint return was changed")
	}
	hints := decodeHints(t, attrs)
	if len(hints) != 1 || hints[0].Type != "missing" || hints[0].Raw != "" {
		t.Fatalf("hints %+v", hints)
	}
}

func TestStepCourseFailureLogEmptyReturnWritesNoFile(t *testing.T) {
	dir := withTempFailureDir(t)
	raw := "   \n"
	parsed := parseAndValidateStepCourseDetailed(raw)
	if parsed.OK || parsed.Stage != "empty_return" {
		t.Fatalf("parsed %+v", parsed)
	}
	attrs := attrMap(stepCourseFailureAttrs(parsed.Stage, "pack_empty", "", 1, parsed.Detail, parsed.Excerpt, raw, "", false))
	entries, err := os.ReadDir(dir)
	if err != nil {
		t.Fatal(err)
	}
	if len(entries) != 0 {
		t.Fatalf("empty return wrote %v", entries)
	}
	if attrs["raw_len"] != 0 || attrs["raw_file"] != "" || attrs["raw_complete"] != false {
		t.Fatalf("empty attrs %+v", attrs)
	}
}

func TestStepCourseFailureLogModelErrorWritesNoFile(t *testing.T) {
	dir := withTempFailureDir(t)
	attrs := attrMap(stepCourseFailureAttrs("model_error", "pack_model", "", 8, "", "", "", "provider down", false))
	entries, err := os.ReadDir(dir)
	if err != nil {
		t.Fatal(err)
	}
	if len(entries) != 0 {
		t.Fatalf("model error wrote %v", entries)
	}
	if attrs["error"] != "provider down" || attrs["stage"] != "model_error" {
		t.Fatalf("model attrs %+v", attrs)
	}
	if attrs["raw_file"] != "" || attrs["raw_complete"] != false || attrs["raw_len"] != 0 {
		t.Fatalf("model raw fields %+v", attrs)
	}
}

func TestStepCourseFailureLogFileWriteFailureKeepsFullRaw(t *testing.T) {
	dir := t.TempDir()
	blocker := filepath.Join(dir, "not-a-dir")
	if err := os.WriteFile(blocker, []byte("x"), 0o644); err != nil {
		t.Fatal(err)
	}
	prev := stepCourseFailureLogDir
	stepCourseFailureLogDir = filepath.Join(blocker, "step-course-failures")
	t.Cleanup(func() { stepCourseFailureLogDir = prev })

	raw := longStringHintReturn()
	parsed := parseAndValidateStepCourseDetailed(raw)
	if parsed.OK || parsed.Stage != "json_parse" {
		t.Fatalf("parsed %+v", parsed)
	}
	attrs := attrMap(stepCourseFailureAttrs(parsed.Stage, "pack_write", "", 5, parsed.Detail, parsed.Excerpt, raw, "", true))
	if attrs["raw_complete"] != false || attrs["raw_file"] != "" {
		t.Fatalf("write failure attrs %+v", attrs)
	}
	if attrs["raw_file_error"] == nil || attrs["raw_file_error"] == "" {
		t.Fatalf("missing raw_file_error %+v", attrs)
	}
	if attrs["raw"] != raw {
		t.Fatal("fallback log did not keep the complete return")
	}
	hints := decodeHints(t, attrs)
	if len(hints) != 1 || hints[0].Type != "string" {
		t.Fatalf("hints %+v", hints)
	}
}

func TestStepCourseFailureLogOtherHintTypes(t *testing.T) {
	raw := "{\"steps\":[{\"questions\":[{\"hint\":[1]},{\"hint\":3},{\"hint\":true},{\"hint\":null},{\"hint\":{\"mode\":\"first_letter\"}}]}]}"
	hints, complete := extractStepCourseHints(raw)
	if !complete {
		t.Fatal("scan stopped")
	}
	want := []string{"array", "number", "boolean", "null", "object"}
	if len(hints) != len(want) {
		t.Fatalf("hints %+v", hints)
	}
	for i, typ := range want {
		if hints[i].Type != typ || hints[i].QuestionIndex != i {
			t.Fatalf("hint %d %+v", i, hints[i])
		}
	}
}

func TestStepCourseFailureLogFenceDoesNotChangeSavedRaw(t *testing.T) {
	dir := withTempFailureDir(t)
	inner := "{\"steps\":[{\"questions\":[{\"hint\":\"围栏里的提示\"}]}]}"
	fence := strings.Repeat(string(rune(96)), 3)
	raw := fence + "json\n" + inner + "\n" + fence
	hints, complete := extractStepCourseHints(raw)
	if !complete || len(hints) != 1 || hints[0].Raw != "\"围栏里的提示\"" {
		t.Fatalf("hints %+v complete %v", hints, complete)
	}
	path, err := saveStepCourseFailureRaw(raw, "pack_fence", "")
	if err != nil {
		t.Fatal(err)
	}
	body, err := os.ReadFile(path)
	if err != nil {
		t.Fatal(err)
	}
	if string(body) != raw {
		t.Fatal("fence was stripped from saved return")
	}
	_ = dir
}

type failureLogProvider struct {
	response string
	err      error
}

func (p *failureLogProvider) Complete(_ context.Context, _ airuntime.ProviderRequest) (airuntime.ProviderResponse, error) {
	if p.err != nil {
		return airuntime.ProviderResponse{}, p.err
	}
	return airuntime.ProviderResponse{Text: p.response, RawText: p.response}, nil
}

type failureLogEnv struct {
	svc    *Service
	store  *memoryStore
	token  string
	userID string
	packID string
}

func setupFailureLogService(t *testing.T, provider *failureLogProvider) failureLogEnv {
	t.Helper()
	ctx := context.Background()
	ident, token, userID := loginCourseTestUser(t)
	store := newMemoryStore()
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
	blobs.Put("mat/fail-log.txt", []byte("材料正文：光合作用把光能转成化学能。"))
	if err := store.InsertMaterial(ctx, material{ID: "mat_fail_log", PackID: packID, UserID: userID, ContentType: "text/plain", ObjectKey: "mat/fail-log.txt"}); err != nil {
		t.Fatal(err)
	}
	return failureLogEnv{svc: svc, store: store, token: token, userID: userID, packID: packID}
}

func captureStepCourseLogs(t *testing.T) *bytes.Buffer {
	t.Helper()
	var buf bytes.Buffer
	prev := slog.Default()
	slog.SetDefault(slog.New(slog.NewTextHandler(&buf, nil)))
	t.Cleanup(func() { slog.SetDefault(prev) })
	return &buf
}

func assertGenerateFailed(t *testing.T, res Result) {
	t.Helper()
	if res.Err == nil || res.Err.Code != "COURSE_GENERATE_FAILED" || res.Err.Message != "课程生成失败" {
		t.Fatalf("client error %+v status %d", res.Err, res.Status)
	}
}

func TestEnsureStepCourseFailureSavesCompleteReturn(t *testing.T) {
	dir := withTempFailureDir(t)
	logs := captureStepCourseLogs(t)
	raw := longStringHintReturn()
	env := setupFailureLogService(t, &failureLogProvider{response: raw})
	res := env.svc.EnsureStepCourse(context.Background(), env.token, env.packID, "")
	assertGenerateFailed(t, res)
	_, body := readOnlyFailureFile(t, dir)
	if body != strings.TrimSpace(raw) {
		t.Fatal("ensure failure file differs from model return")
	}
	line := logs.String()
	if !strings.Contains(line, "step course generation failed") || !strings.Contains(line, "raw_file=") || !strings.Contains(line, "raw_complete=true") || !strings.Contains(line, "先看第二个选项") {
		t.Fatalf("log %s", line)
	}
	if !strings.Contains(line, env.packID) || !strings.Contains(line, "stage=json_parse") {
		t.Fatalf("log missing stage or pack: %s", line)
	}
}

func TestRegenerateStepCourseFailureSavesCompleteReturn(t *testing.T) {
	dir := withTempFailureDir(t)
	logs := captureStepCourseLogs(t)
	raw := longStringHintReturn()
	env := setupFailureLogService(t, &failureLogProvider{response: raw})
	if err := env.store.UpsertStepCourse(context.Background(), stepCourseRow{
		ID: "crs_fail_log", UserID: env.userID, PackID: env.packID, NodeID: "",
		CourseTitle: "旧课", ContentJSON: json.RawMessage("{\"course_title\":\"旧课\",\"steps\":[]}"), AskLogJSON: json.RawMessage("[]"),
	}); err != nil {
		t.Fatal(err)
	}
	res := env.svc.RegenerateStepCourse(context.Background(), env.token, env.packID, "crs_fail_log")
	assertGenerateFailed(t, res)
	_, body := readOnlyFailureFile(t, dir)
	if body != strings.TrimSpace(raw) {
		t.Fatal("regenerate failure file differs from model return")
	}
	line := logs.String()
	if !strings.Contains(line, "raw_complete=true") || !strings.Contains(line, "先看第二个选项") {
		t.Fatalf("log %s", line)
	}
}

func TestEnsureStepCourseSuccessWritesNoFailureFile(t *testing.T) {
	dir := withTempFailureDir(t)
	course := "{\"course_title\":\"重生课程\",\"steps\":[{\"index\":1,\"title\":\"步骤\",\"explain\":{\"lead\":\"引导句\",\"list_title\":\"\",\"items\":[],\"closing\":\"\",\"blocks\":[{\"type\":\"objective\",\"text\":\"目标\"},{\"type\":\"summary\",\"text\":\"小结\"}]},\"questions\":[{\"hard\":false,\"question\":\"题干？\",\"choices\":[{\"option_id\":\"a\",\"text\":\"A\"},{\"option_id\":\"b\",\"text\":\"B\"},{\"option_id\":\"c\",\"text\":\"C\"},{\"option_id\":\"d\",\"text\":\"D\"}],\"correct_option_ids\":[\"b\"],\"hint\":{\"mode\":\"remove_option\",\"remove_option_id\":\"a\",\"answer_first_letter\":\"\",\"text\":\"方向\"},\"explanation\":\"因为材料\"}],\"followups\":{\"explain_more\":{\"lead\":\"再讲\",\"bullets\":[]},\"more_details\":{\"lead\":\"细节\",\"bullets\":[]}}}],\"skip_reason\":\"\"}"
	env := setupFailureLogService(t, &failureLogProvider{response: course})
	res := env.svc.EnsureStepCourse(context.Background(), env.token, env.packID, "")
	if res.Err != nil || res.Status != 200 {
		t.Fatalf("success status %d err %+v body %s", res.Status, res.Err, res.Body)
	}
	entries, err := os.ReadDir(dir)
	if err != nil {
		t.Fatal(err)
	}
	if len(entries) != 0 {
		t.Fatalf("success wrote failure files %v", entries)
	}
}

func TestEnsureStepCourseModelErrorWritesNoFailureFile(t *testing.T) {
	dir := withTempFailureDir(t)
	logs := captureStepCourseLogs(t)
	env := setupFailureLogService(t, &failureLogProvider{err: errors.New("provider down")})
	res := env.svc.EnsureStepCourse(context.Background(), env.token, env.packID, "")
	assertGenerateFailed(t, res)
	entries, err := os.ReadDir(dir)
	if err != nil {
		t.Fatal(err)
	}
	if len(entries) != 0 {
		t.Fatalf("model error wrote %v", entries)
	}
	line := logs.String()
	if !strings.Contains(line, "stage=model_error") || !strings.Contains(line, "provider down") || !strings.Contains(line, "raw_complete=false") {
		t.Fatalf("log %s", line)
	}
}

func TestStepCourseFailureLogProductionDirDefault(t *testing.T) {
	if stepCourseFailureLogDir != "/opt/qlutch/log/step-course-failures" {
		t.Fatalf("default dir %s", stepCourseFailureLogDir)
	}
}
