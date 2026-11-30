package server

import (
	"context"
	"net/http"
	"strings"
	"testing"

	qlutchapi "github.com/zh7551069/qlutch-projects/packages/contracts/gen/go"
)

func TestRecordingNotesStayApartFromImports(t *testing.T) {
	h := newKnowledge(t)
	h.know.TestingHoldRecording(true)
	access, _, userID := h.register(t, "13800071001")
	h.onboard(t, access)
	pack := h.createPack(t, access).Body.Pack_id

	rejected := h.upload(t, access, pack, "recording", "audio/mp4", 4, "clip.m4a")
	if rejected.StatusCode != http.StatusBadRequest || mustCode(t, rejected.StatusCode, rejected.Raw, rejected.RequestID) != "VALIDATION_INVALID_SOURCE" {
		t.Fatalf("import upload accepted recording: %d %s", rejected.StatusCode, rejected.Raw)
	}

	upload := h.recordingUpload(t, access, pack, "audio/mp4", 4, "clip.m4a")
	if upload.StatusCode != http.StatusOK || upload.Body.Source != qlutchapi.RecordingSourceRecording || upload.Body.Upload_method != "PUT" || upload.Body.Account.Has_first_pack {
		t.Fatalf("recording upload = %d %+v", upload.StatusCode, upload.Body)
	}
	if strings.Contains(string(upload.Raw), "object_key") || strings.Contains(upload.Body.Upload_url, "clip.m4a") {
		t.Fatalf("upload leaked material: %s", upload.Raw)
	}
	wav := h.recordingUpload(t, access, pack, "audio/wav", 4, "")
	if wav.StatusCode != http.StatusBadRequest || mustCode(t, wav.StatusCode, wav.Raw, wav.RequestID) != "VALIDATION_UNSUPPORTED_MEDIA" {
		t.Fatalf("wav = %d %s", wav.StatusCode, wav.Raw)
	}
	badSource := h.raw(t, http.MethodPost, "/v1/knowledge/recordings/upload-url", `{"pack_id":"`+pack+`","source":"file","content_type":"audio/mp4","byte_size":4}`, "", access)
	if badSource.StatusCode != http.StatusBadRequest || !strings.Contains(badSource.Body.String(), "VALIDATION_INVALID_SOURCE") {
		t.Fatalf("file source = %d %s", badSource.StatusCode, badSource.Body.String())
	}

	early := h.recordingNotes(t, access, "rec-early", pack, upload.Body.Material_id)
	if early.StatusCode != http.StatusUnprocessableEntity || mustCode(t, early.StatusCode, early.Raw, early.RequestID) != "VALIDATION_MATERIAL_NOT_UPLOADED" {
		t.Fatalf("early = %d %s", early.StatusCode, early.Raw)
	}
	key := strings.TrimPrefix(upload.Body.Upload_url, "http://127.0.0.1/upload/")
	h.blobs.Put(key, []byte("abcd"))

	pasted := h.upload(t, access, pack, "paste_note", "text/plain", 4, "")
	h.blobs.Complete(pasted.Body.Upload_url, 4)
	wrong := h.recordingNotes(t, access, "rec-paste", pack, pasted.Body.Material_id)
	if wrong.StatusCode != http.StatusBadRequest || mustCode(t, wrong.StatusCode, wrong.Raw, wrong.RequestID) != "VALIDATION_INVALID_SOURCE" {
		t.Fatalf("paste on recording = %d %s", wrong.StatusCode, wrong.Raw)
	}

	imported := h.importJob(t, access, "import-beside", pack, pasted.Body.Material_id)
	if imported.StatusCode != http.StatusAccepted {
		t.Fatalf("import beside recording = %d %s", imported.StatusCode, imported.Raw)
	}
	notes := h.recordingNotes(t, access, "rec-1", pack, upload.Body.Material_id)
	if notes.StatusCode != http.StatusAccepted || notes.Body.Status != qlutchapi.RecordingNotesJobStatusAccepted || notes.Body.Notes_ready || notes.Body.Retryable || notes.Body.Account.Has_first_pack || notes.Body.Source != qlutchapi.RecordingSourceRecording {
		t.Fatalf("notes = %d %+v %s", notes.StatusCode, notes.Body, notes.Raw)
	}
	if strings.Contains(string(notes.Raw), "map_ready") || strings.Contains(string(notes.Raw), key) {
		t.Fatalf("notes leaked import success or object: %s", notes.Raw)
	}
	if len(h.queue.Items()) != 1 || strings.Contains(string(h.queue.Items()[0]), notes.Body.Job_id) {
		t.Fatalf("recording joined the import queue: %q", h.queue.Items())
	}
	replay := h.recordingNotes(t, access, "rec-1", pack, upload.Body.Material_id)
	if replay.StatusCode != http.StatusAccepted || replay.Body.Job_id != notes.Body.Job_id {
		t.Fatalf("replay = %+v", replay.Body)
	}
	mismatch := h.recordingNotes(t, access, "rec-1", pack, pasted.Body.Material_id)
	if mismatch.StatusCode != http.StatusConflict || mustCode(t, mismatch.StatusCode, mismatch.Raw, mismatch.RequestID) != "IDEMPOTENCY_KEY_MISMATCH" {
		t.Fatalf("mismatch = %d %s", mismatch.StatusCode, mismatch.Raw)
	}
	if n, err := h.know.TestingJobCount(context.Background(), userID); err != nil || n != 1 {
		t.Fatalf("import jobs = %d %v", n, err)
	}
	if n, err := h.know.TestingRecordingJobCount(context.Background(), userID); err != nil || n != 1 {
		t.Fatalf("recording jobs = %d %v", n, err)
	}
	crossImport := h.job(t, access, notes.Body.Job_id)
	if crossImport.StatusCode != http.StatusNotFound {
		t.Fatalf("import query saw a recording job: %d %s", crossImport.StatusCode, crossImport.Raw)
	}
	crossNotes := h.recordingJob(t, access, imported.Body.Job_id)
	if crossNotes.StatusCode != http.StatusNotFound {
		t.Fatalf("recording query saw an import job: %d %s", crossNotes.StatusCode, crossNotes.Raw)
	}
	busy := h.recordingNotes(t, access, "rec-2", pack, upload.Body.Material_id)
	if busy.StatusCode != http.StatusConflict || mustCode(t, busy.StatusCode, busy.Raw, busy.RequestID) != "CONFLICT" {
		t.Fatalf("second active = %d %s", busy.StatusCode, busy.Raw)
	}

	if err := h.know.ProcessRecording(context.Background(), notes.Body.Job_id); err != nil {
		t.Fatal(err)
	}
	ready := h.recordingJob(t, access, notes.Body.Job_id)
	if ready.StatusCode != http.StatusOK || ready.Body.Status != qlutchapi.RecordingNotesJobStatusNotesReady || !ready.Body.Notes_ready || ready.Body.Retryable || ready.Body.Failure_code != nil || ready.Body.Account.Has_first_pack {
		t.Fatalf("ready = %+v %s", ready.Body, ready.Raw)
	}
	if strings.Contains(string(ready.Raw), "map_ready") {
		t.Fatalf("ready leaked map_ready: %s", ready.Raw)
	}
	if h.onboarding(t, access).Body.Account.Has_first_pack || h.onboarding(t, access).Body.Next_step != qlutchapi.NextStepNEEDFIRSTPACK {
		t.Fatal("recording notes opened the first-pack gate")
	}
	importStill := h.job(t, access, imported.Body.Job_id)
	if importStill.Body.Status != qlutchapi.JobStatusAccepted || importStill.Body.Map_ready {
		t.Fatalf("import moved = %+v", importStill.Body)
	}

	asImport := h.importJob(t, access, "import-recording-material", pack, upload.Body.Material_id)
	if asImport.StatusCode != http.StatusBadRequest || mustCode(t, asImport.StatusCode, asImport.Raw, asImport.RequestID) != "VALIDATION_INVALID_SOURCE" {
		t.Fatalf("import of recording = %d %s", asImport.StatusCode, asImport.Raw)
	}
}

func TestRecordingInsufficientCodeIsExactAndOtherFailuresAreNot(t *testing.T) {
	h := newKnowledge(t)
	h.know.TestingHoldRecording(true)
	access, _, _ := h.register(t, "13800071002")
	h.onboard(t, access)
	pack := h.createPack(t, access).Body.Pack_id

	upload := h.recordingUpload(t, access, pack, "audio/mp4", 4, "")
	key := strings.TrimPrefix(upload.Body.Upload_url, "http://127.0.0.1/upload/")
	h.blobs.Complete(upload.Body.Upload_url, 4)
	notes := h.recordingNotes(t, access, "rec-unread", pack, upload.Body.Material_id)
	if notes.StatusCode != http.StatusAccepted {
		t.Fatalf("accepted unread = %d %s", notes.StatusCode, notes.Raw)
	}
	if err := h.know.ProcessRecording(context.Background(), notes.Body.Job_id); err != nil {
		t.Fatal(err)
	}
	failed := h.recordingJob(t, access, notes.Body.Job_id)
	if failed.Body.Status != qlutchapi.RecordingNotesJobStatusFailedRetryable || !failed.Body.Retryable || failed.Body.Notes_ready || (failed.Body.Failure_code != nil && *failed.Body.Failure_code == "NOTES_CONTENT_INSUFFICIENT") {
		t.Fatalf("unread = %+v", failed.Body)
	}

	h.blobs.Put(key, []byte("abcd"))
	h.know.TestingSetRecordingDecision(func([]byte) (string, string, string, bool) {
		return "failed_terminal", "NOTES_CONTENT_INSUFFICIENT", "short", true
	})
	again := h.recordingNotes(t, access, "rec-short", pack, upload.Body.Material_id)
	if again.StatusCode != http.StatusAccepted {
		t.Fatalf("short accept = %d %s", again.StatusCode, again.Raw)
	}
	if err := h.know.ProcessRecording(context.Background(), again.Body.Job_id); err != nil {
		t.Fatal(err)
	}
	short := h.recordingJob(t, access, again.Body.Job_id)
	if short.Body.Status != qlutchapi.RecordingNotesJobStatusFailedTerminal || short.Body.Retryable || short.Body.Notes_ready || short.Body.Failure_code == nil || *short.Body.Failure_code != "NOTES_CONTENT_INSUFFICIENT" || short.Body.Account.Has_first_pack {
		t.Fatalf("short = %+v", short.Body)
	}
	blocked := h.recordingNotes(t, access, "rec-short-again", pack, upload.Body.Material_id)
	if blocked.StatusCode != http.StatusConflict {
		t.Fatalf("terminal resubmit = %d %s", blocked.StatusCode, blocked.Raw)
	}
}

func (h *knowledgeHarness) recordingUpload(t *testing.T, access, pack, content string, size int64, filename string) qlutchapi.APIResponse[qlutchapi.RecordingUploadUrlResponse] {
	t.Helper()
	body := qlutchapi.RecordingUploadUrlRequest{
		Pack_id:      pack,
		Source:       qlutchapi.RecordingSourceRecording,
		Content_type: content,
		Byte_size:    size,
	}
	if filename != "" {
		body.Filename = &filename
	}
	res, err := h.client.CreateKnowledgeRecordingUploadUrl(context.Background(), body, qlutchapi.CallMeta{Bearer: access})
	if err != nil {
		t.Fatal(err)
	}
	return res
}

func (h *knowledgeHarness) recordingNotes(t *testing.T, access, key, pack, material string) qlutchapi.APIResponse[qlutchapi.RecordingNotesJob] {
	t.Helper()
	res, err := h.client.CreateKnowledgeRecordingNotes(context.Background(), key, qlutchapi.RecordingNotesRequest{Pack_id: pack, Material_id: material}, qlutchapi.CallMeta{Bearer: access})
	if err != nil {
		t.Fatal(err)
	}
	return res
}

func (h *knowledgeHarness) recordingJob(t *testing.T, access, id string) qlutchapi.APIResponse[qlutchapi.RecordingNotesJob] {
	t.Helper()
	res, err := h.client.GetKnowledgeRecordingJob(context.Background(), id, qlutchapi.CallMeta{Bearer: access})
	if err != nil {
		t.Fatal(err)
	}
	return res
}
