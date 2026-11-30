package knowledge

import (
	"context"
	"crypto/hmac"
	"errors"
	"net/http"
)

// Recording content types for this slice. Another container needs a contract patch.
var recordingMedia = map[string]struct{}{
	"audio/mp4":   {},
	"audio/x-m4a": {},
	"audio/aac":   {},
}

type recordingJobView struct {
	JobID       string      `json:"job_id"`
	PackID      string      `json:"pack_id"`
	MaterialID  string      `json:"material_id"`
	Source      string      `json:"source"`
	Status      string      `json:"status"`
	NotesReady  bool        `json:"notes_ready"`
	Retryable   bool        `json:"retryable"`
	Progress    *string     `json:"progress_message,omitempty"`
	FailureCode *string     `json:"failure_code"`
	FailureText *string     `json:"failure_message"`
	Account     accountView `json:"account"`
	NextStep    string      `json:"next_step"`
}

// RecordingUploadURL issues a presigned PUT for an in-app recording.
// It does not accept camera, file, or paste_note, and it does not set has_first_pack.
func (s *Service) RecordingUploadURL(ctx context.Context, accessToken string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	var body uploadBody
	if decErr := decodeObject(raw, &body); decErr != nil {
		return Result{Err: decErr}
	}
	if body.PackID == "" || body.Source == "" || body.ContentType == "" || body.ByteSize < 1 {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	if body.Source != sourceRecording {
		return Result{Err: codeErr("VALIDATION_INVALID_SOURCE")}
	}
	if _, ok := recordingMedia[body.ContentType]; !ok {
		return Result{Err: codeErr("VALIDATION_UNSUPPORTED_MEDIA")}
	}
	if body.ByteSize > s.maxBytes {
		return Result{Err: tooLarge(s.maxBytes)}
	}
	if body.Filename != nil && !validFilename(*body.Filename) {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	owner, err := s.store.FindPack(ctx, body.PackID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if owner == nil || owner.UserID != account.UserID {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	item := material{
		ID:          newID("rec_"),
		PackID:      body.PackID,
		UserID:      account.UserID,
		Source:      sourceRecording,
		ContentType: body.ContentType,
		ByteSize:    body.ByteSize,
		ObjectKey:   "r/" + account.UserID + "/" + newID("obj_"),
	}
	if body.Filename != nil {
		item.Filename = *body.Filename
	}
	uploadURL, headers, expiresIn, err := s.blobs.PresignPut(ctx, item.ObjectKey, item.ContentType)
	if err != nil || uploadURL == "" || expiresIn < 1 {
		return Result{Err: codeErr("INTERNAL")}
	}
	if err := s.store.InsertRecordingMaterial(ctx, item); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	fresh, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	return s.marshal(http.StatusOK, uploadView{
		MaterialID: item.ID,
		PackID:     item.PackID,
		Source:     item.Source,
		UploadURL:  uploadURL,
		Method:     http.MethodPut,
		Headers:    headers,
		ExpiresIn:  expiresIn,
		Account:    accountOf(fresh),
		NextStep:   fresh.NextStep,
	})
}

// CreateRecordingNotes accepts one recording and starts note generation.
// The 202 body stays accepted. Generation does not enter the import queue.
func (s *Service) CreateRecordingNotes(ctx context.Context, accessToken, idemKey string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	if !validIdempotencyKey(idemKey) {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	canon, err := canonicalJSON(raw)
	if err != nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	hash := bodyHash(canon)
	s.mu.Lock()
	defer s.mu.Unlock()
	if result, done := s.replayRecording(ctx, accessToken, account.UserID, idemKey, hash); done {
		return result
	}
	var body importBody
	if decErr := decodeObject(raw, &body); decErr != nil {
		return s.rememberRecording(ctx, account.UserID, idemKey, hash, Result{Err: decErr}, "")
	}
	if body.PackID == "" || body.MaterialID == "" {
		return s.rememberRecording(ctx, account.UserID, idemKey, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")}, "")
	}
	rec, err := s.store.FindRecordingMaterial(ctx, body.MaterialID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if rec == nil {
		if rejected := s.ownedImportOnRecording(ctx, account.UserID, body.MaterialID); rejected != nil {
			if rejected.Code == "INTERNAL" {
				return Result{Err: rejected}
			}
			return s.rememberRecording(ctx, account.UserID, idemKey, hash, Result{Err: rejected}, "")
		}
		return s.rememberRecording(ctx, account.UserID, idemKey, hash, Result{Err: codeErr("NOT_FOUND")}, "")
	}
	if rec.UserID != account.UserID || rec.PackID != body.PackID {
		return s.rememberRecording(ctx, account.UserID, idemKey, hash, Result{Err: codeErr("NOT_FOUND")}, "")
	}
	if rec.Source != sourceRecording {
		return s.rememberRecording(ctx, account.UserID, idemKey, hash, Result{Err: codeErr("VALIDATION_INVALID_SOURCE")}, "")
	}
	size, found, err := s.blobs.Stat(ctx, rec.ObjectKey)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if !found || size != rec.ByteSize {
		return s.rememberRecording(ctx, account.UserID, idemKey, hash, Result{Err: codeErr("VALIDATION_MATERIAL_NOT_UPLOADED")}, "")
	}
	item := job{
		ID:         newID("rjob_"),
		PackID:     rec.PackID,
		MaterialID: rec.ID,
		UserID:     account.UserID,
		Source:     sourceRecording,
		Status:     statusAccepted,
	}
	if err := s.store.AcceptRecordingJob(ctx, item); err != nil {
		if errors.Is(err, errConflict) {
			return s.rememberRecording(ctx, account.UserID, idemKey, hash, Result{Err: codeErr("CONFLICT")}, "")
		}
		if errors.Is(err, errNotFound) {
			return s.rememberRecording(ctx, account.UserID, idemKey, hash, Result{Err: codeErr("NOT_FOUND")}, "")
		}
		return Result{Err: codeErr("INTERNAL")}
	}
	result := s.recordingJobResult(ctx, accessToken, &item, http.StatusAccepted)
	if result.Err != nil {
		_ = s.store.DeleteRecordingJob(ctx, item.ID)
		return result
	}
	remembered := s.rememberRecording(ctx, account.UserID, idemKey, hash, result, item.ID)
	if remembered.Err == nil && !s.holdRecording.Load() {
		jobID := item.ID
		go func() {
			// The job row keeps the outcome. A start error leaves it accepted
			// for the client to keep polling; the error text can carry a store
			// address, so it is not logged.
			_ = s.ProcessRecording(context.Background(), jobID)
		}()
	}
	return remembered
}

// RecordingJob returns one recording-notes job. Import job ids are not found.
// The read does not change status and does not run import generation.
func (s *Service) RecordingJob(ctx context.Context, accessToken, jobID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	if jobID == "" {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	item, err := s.store.FindRecordingJob(ctx, jobID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if item == nil || item.UserID != account.UserID {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	return s.recordingJobResult(ctx, accessToken, item, http.StatusOK)
}

// ProcessRecording moves one accepted recording job to notes_ready, or to a
// retryable failure when the object cannot be read. It does not run import
// generation and does not set has_first_pack. Content-insufficiency is not
// decided here; a test hook may supply a failure code, and only the exact
// code notesContentInsufficient is meaningful to the client.
func (s *Service) ProcessRecording(ctx context.Context, jobID string) error {
	if err := ctx.Err(); err != nil {
		return err
	}
	s.mu.Lock()
	item, settled, err := s.store.ClaimRecordingJob(ctx, jobID)
	decide := s.recordingDecide
	s.mu.Unlock()
	if err != nil || item == nil || settled {
		return err
	}
	mat, err := s.store.FindRecordingMaterial(ctx, item.MaterialID)
	if err != nil {
		return err
	}
	if mat == nil || mat.Source != sourceRecording {
		return s.finishRecording(ctx, item.ID, statusFailedTerminal, "", msgRecordingUnread)
	}
	body, found, readErr := s.blobs.Read(ctx, mat.ObjectKey)
	if readErr != nil || !found || len(body) == 0 || int64(len(body)) != mat.ByteSize {
		return s.finishRecording(ctx, item.ID, statusFailedRetryable, "", msgRecordingRetryable)
	}
	if decide != nil {
		if status, code, message, ok := decide(body); ok && recordingOutcome(status) {
			if status == statusNotesReady {
				code, message = "", ""
			}
			if code == notesContentInsufficient && status != statusFailedTerminal {
				code = ""
			}
			return s.finishRecording(ctx, item.ID, status, code, message)
		}
	}
	return s.finishRecording(ctx, item.ID, statusNotesReady, "", "")
}

// TestingHoldRecording keeps note generation from starting until ProcessRecording is called.
func (s *Service) TestingHoldRecording(hold bool) {
	if s == nil {
		return
	}
	s.holdRecording.Store(hold)
}

// TestingSetRecordingDecision installs a test-only outcome for ProcessRecording.
// Production leaves it unset. The hook is not an HTTP route.
func (s *Service) TestingSetRecordingDecision(decide func([]byte) (status, code, message string, ok bool)) {
	s.mu.Lock()
	s.recordingDecide = decide
	s.mu.Unlock()
}

// TestingRecordingJobCount returns how many recording jobs the learner has.
func (s *Service) TestingRecordingJobCount(ctx context.Context, userID string) (int, error) {
	s.mu.Lock()
	defer s.mu.Unlock()
	return s.store.CountRecordingJobs(ctx, userID)
}

func (s *Service) finishRecording(ctx context.Context, id, status, code, message string) error {
	s.mu.Lock()
	defer s.mu.Unlock()
	err := s.store.SettleRecordingJob(ctx, id, status, code, message)
	if errors.Is(err, errConflict) || errors.Is(err, errNotFound) {
		return nil
	}
	return err
}

func recordingOutcome(status string) bool {
	switch status {
	case statusNotesReady, statusFailedRetryable, statusFailedTerminal:
		return true
	default:
		return false
	}
}

func (s *Service) ownedRecordingOnImport(ctx context.Context, userID, materialID string) *Error {
	rec, err := s.store.FindRecordingMaterial(ctx, materialID)
	if err != nil {
		return codeErr("INTERNAL")
	}
	if rec != nil && rec.UserID == userID {
		return codeErr("VALIDATION_INVALID_SOURCE")
	}
	return nil
}

func (s *Service) ownedImportOnRecording(ctx context.Context, userID, materialID string) *Error {
	mat, err := s.store.FindMaterial(ctx, materialID)
	if err != nil {
		return codeErr("INTERNAL")
	}
	if mat != nil && mat.UserID == userID {
		return codeErr("VALIDATION_INVALID_SOURCE")
	}
	return nil
}

func (s *Service) replayRecording(ctx context.Context, accessToken, userID, key string, hash [32]byte) (Result, bool) {
	row, err := s.store.FindRecordingIdempotency(ctx, userID, key, s.now())
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}, true
	}
	if row == nil {
		return Result{}, false
	}
	if !hmac.Equal(row.Hash[:], hash[:]) {
		return Result{Err: codeErr("IDEMPOTENCY_KEY_MISMATCH")}, true
	}
	if row.ErrCode != "" {
		return Result{Err: &Error{Code: row.ErrCode, Message: messages[row.ErrCode], Details: row.ErrDetails}}, true
	}
	item, err := s.store.FindRecordingJob(ctx, row.JobID)
	if err != nil || item == nil || item.UserID != userID {
		return Result{Err: codeErr("INTERNAL")}, true
	}
	return s.recordingJobResult(ctx, accessToken, item, http.StatusAccepted), true
}

func (s *Service) rememberRecording(ctx context.Context, userID, key string, hash [32]byte, result Result, jobID string) Result {
	if result.Err != nil && (result.Err.Code == "INTERNAL" || result.Err.Code == "IDEMPOTENCY_KEY_MISMATCH") {
		return result
	}
	row := idemRow{Hash: hash, JobID: jobID, Expires: s.now().Add(s.idemTTL)}
	if result.Err != nil {
		row.ErrCode = result.Err.Code
		row.ErrDetails = result.Err.Details
	}
	if err := s.store.SaveRecordingIdempotency(ctx, userID, key, row); err != nil {
		if result.Err != nil {
			return result
		}
		if jobID != "" {
			_ = s.store.DeleteRecordingJob(ctx, jobID)
		}
		return Result{Err: codeErr("INTERNAL")}
	}
	return result
}

func (s *Service) recordingJobResult(ctx context.Context, accessToken string, item *job, status int) Result {
	fresh, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	return s.marshal(status, recordingJobView{
		JobID:       item.ID,
		PackID:      item.PackID,
		MaterialID:  item.MaterialID,
		Source:      sourceRecording,
		Status:      item.Status,
		NotesReady:  item.Status == statusNotesReady,
		Retryable:   item.Status == statusFailedRetryable,
		Progress:    progressPtr(item.ProgressMessage),
		FailureCode: textPtr(item.Status, item.FailureCode),
		FailureText: textPtr(item.Status, item.FailureMessage),
		Account:     accountOf(fresh),
		NextStep:    fresh.NextStep,
	})
}
