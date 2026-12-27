package knowledge

import (
	"context"
	"crypto/hmac"
	"crypto/rand"
	"encoding/base64"
	"encoding/hex"
	"encoding/json"
	"errors"
	"net/http"
	"strings"
	"sync"
	"sync/atomic"
	"time"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

// Options configures the knowledge service.
// Nil Store, Blobs, and Queue use in-process stand-ins. Production passes PostgreSQL,
// an S3-compatible Blobs, and the worker queue.
type Options struct {
	Identity       *identity.Service
	Store          Store
	Blobs          Blobs
	Queue          Enqueuer
	Now            func() time.Time
	MaxBytes       int64
	IdempotencyTTL time.Duration
	Runtime        *airuntime.Runtime
	// DisablePracticeWatchdog skips the practice-card watchdog. The worker
	// imports queue only needs the API surface for ProcessQueued; letting its
	// watchdog resume background card jobs started by the API process would run
	// the same job in two processes and duplicate cards.
	DisablePracticeWatchdog bool
}

// Service is the learner knowledge API.
type Service struct {
	mu                sync.Mutex
	identity          *identity.Service
	store             Store
	blobs             Blobs
	queue             Enqueuer
	now               func() time.Time
	maxBytes          int64
	idemTTL           time.Duration
	runtime           *airuntime.Runtime
	stagingImportFail atomic.Bool
	holdRecording     atomic.Bool
	recordingDecide   func([]byte) (status, code, message string, ok bool)
	onPackCreated     func(ctx context.Context, userID, packID string) error
	learningModes     sync.Map
	practiceRuns      sync.Map
	practiceCancels   sync.Map
	practiceWatchdog  bool
	// practiceGenCurrent maps packID -> nodeID of the point whose cards are
	// being generated right now (drives the map node generating status).
	practiceGenCurrent sync.Map
}

// New builds a knowledge service. Identity is required.
func New(opts Options) (*Service, error) {
	if opts.Identity == nil {
		return nil, errors.New("knowledge identity missing")
	}
	store := opts.Store
	if store == nil {
		store = newMemoryStore()
	}
	blobs := opts.Blobs
	if blobs == nil {
		blobs = NewMemoryBlobs()
	}
	queue := opts.Queue
	if queue == nil {
		queue = NewMemoryQueue()
	}
	now := opts.Now
	if now == nil {
		now = time.Now
	}
	maxBytes := opts.MaxBytes
	if maxBytes <= 0 {
		maxBytes = DefaultMaxBytes
	}
	idemTTL := opts.IdempotencyTTL
	if idemTTL <= 0 {
		idemTTL = DefaultIdempotencyTTL
	}
	svc := &Service{
		identity: opts.Identity,
		store:    store,
		blobs:    blobs,
		queue:    queue,
		now:      now,
		maxBytes: maxBytes,
		idemTTL:  idemTTL,
		runtime:  opts.Runtime,
	}
	svc.practiceWatchdog = !opts.DisablePracticeWatchdog
	if svc.practiceWatchdog {
		svc.startPracticeGenerationWatchdog()
	}
	return svc, nil
}

// SetOnPackCreated stores a color (or any other side effect) after an empty pack is inserted.
// The hook runs without the knowledge lock. Copy uses CreateOwnedPack and does not call it.
func (s *Service) SetOnPackCreated(fn func(ctx context.Context, userID, packID string) error) {
	if s == nil {
		return
	}
	s.mu.Lock()
	s.onPackCreated = fn
	s.mu.Unlock()
}

// ObjectStore is the blob backend. Chat attachments presign through it and do not create knowledge materials.
func (s *Service) ObjectStore() Blobs {
	if s == nil {
		return nil
	}
	return s.blobs
}

// CreatePack creates an empty pack. It does not set has_first_pack.
func (s *Service) CreatePack(ctx context.Context, accessToken string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	raw = optionalObject(raw)
	if _, err := canonicalJSON(raw); err != nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	var body packBody
	if decErr := decodeObject(raw, &body); decErr != nil {
		return Result{Err: decErr}
	}
	s.mu.Lock()
	item := pack{ID: newID("pack_"), UserID: account.UserID, Title: strings.TrimSpace(body.Title)}
	insertErr := s.store.InsertPack(ctx, item)
	if insertErr == nil && strings.TrimSpace(body.ParentPackID) != "" {
		if lib, ok := s.store.(libraryStore); ok {
			parent, parentErr := s.store.FindPack(ctx, strings.TrimSpace(body.ParentPackID))
			if parentErr != nil || parent == nil || parent.UserID != account.UserID {
				insertErr = errNotFound
			} else if err := lib.SetPackParent(ctx, item.ID, parent.ID); err != nil {
				insertErr = err
			}
		}
	}
	hook := s.onPackCreated
	s.mu.Unlock()
	if insertErr != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if hook != nil {
		if err := hook(ctx, account.UserID, item.ID); err != nil {
			return Result{Err: codeErr("INTERNAL")}
		}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	fresh, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	return s.marshal(http.StatusCreated, packView{PackID: item.ID, Account: accountOf(fresh), NextStep: fresh.NextStep})
}

// UploadURL issues a presigned PUT. It does not set has_first_pack and does not return the object key as its own field.
func (s *Service) UploadURL(ctx context.Context, accessToken string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	var body uploadBody
	if decErr := decodeObject(raw, &body); decErr != nil {
		return Result{Err: decErr}
	}
	if body.PackID == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	if mediaErr := mediaError(body.Source, body.ContentType); mediaErr != nil {
		return Result{Err: mediaErr}
	}
	if body.ByteSize < 1 {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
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
		ID:          newID("mat_"),
		PackID:      body.PackID,
		UserID:      account.UserID,
		Source:      body.Source,
		ContentType: body.ContentType,
		ByteSize:    body.ByteSize,
		ObjectKey:   "m/" + account.UserID + "/" + newID("obj_"),
	}
	if body.Filename != nil {
		item.Filename = *body.Filename
	}
	uploadURL, headers, expiresIn, err := s.blobs.PresignPut(ctx, item.ObjectKey, item.ContentType)
	if err != nil || uploadURL == "" || expiresIn < 1 {
		return Result{Err: codeErr("INTERNAL")}
	}
	if err := s.store.InsertMaterial(ctx, item); err != nil {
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

// Import accepts an uploaded material and enqueues it. Status stays accepted.
// It does not set has_first_pack and does not run map generation.
func (s *Service) Import(ctx context.Context, accessToken, idemKey string, raw []byte) Result {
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
	if result, done := s.replay(ctx, accessToken, account.UserID, opImport, idemKey, hash); done {
		return result
	}
	var body importBody
	if decErr := decodeObject(raw, &body); decErr != nil {
		return s.remember(ctx, account.UserID, opImport, idemKey, hash, Result{Err: decErr}, "")
	}
	if body.PackID == "" || body.MaterialID == "" {
		return s.remember(ctx, account.UserID, opImport, idemKey, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")}, "")
	}
	mat, err := s.store.FindMaterial(ctx, body.MaterialID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if mat == nil || mat.UserID != account.UserID || mat.PackID != body.PackID {
		if mat == nil {
			if rejected := s.ownedRecordingOnImport(ctx, account.UserID, body.MaterialID); rejected != nil {
				if rejected.Code == "INTERNAL" {
					return Result{Err: rejected}
				}
				return s.remember(ctx, account.UserID, opImport, idemKey, hash, Result{Err: rejected}, "")
			}
		}
		return s.remember(ctx, account.UserID, opImport, idemKey, hash, Result{Err: codeErr("NOT_FOUND")}, "")
	}
	size, found, err := s.blobs.Stat(ctx, mat.ObjectKey)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if !found || size != mat.ByteSize {
		return s.remember(ctx, account.UserID, opImport, idemKey, hash, Result{Err: codeErr("VALIDATION_MATERIAL_NOT_UPLOADED")}, "")
	}
	item := job{
		ID:           newID("job_"),
		PackID:       mat.PackID,
		MaterialID:   mat.ID,
		UserID:       account.UserID,
		Source:       mat.Source,
		Status:       statusAccepted,
		LearningMode: normalizeLearningMode(body.LearningMode),
	}
	if item.LearningMode != "" {
		s.SetJobLearningMode(item.ID, item.LearningMode)
	}
	if err := s.store.AcceptJob(ctx, item); err != nil {
		if errors.Is(err, errConflict) {
			return s.remember(ctx, account.UserID, opImport, idemKey, hash, Result{Err: codeErr("CONFLICT")}, "")
		}
		if errors.Is(err, errNotFound) {
			return s.remember(ctx, account.UserID, opImport, idemKey, hash, Result{Err: codeErr("NOT_FOUND")}, "")
		}
		return Result{Err: codeErr("INTERNAL")}
	}
	if lib, ok := s.store.(libraryStore); ok && (body.TargetCards != nil || body.AIInstruction != "" || body.KeepOriginal) {
		if err := lib.SaveImportSettings(ctx, item.ID, body.TargetCards, body.AIInstruction, body.KeepOriginal); err != nil {
			_ = s.store.DeleteJob(ctx, item.ID)
			return s.remember(ctx, account.UserID, opImport, idemKey, hash, Result{Err: codeErr("INTERNAL")}, "")
		}
	}
	payload, err := json.Marshal(queuedJob{JobID: item.ID})
	if err != nil {
		_ = s.store.DeleteJob(ctx, item.ID)
		return Result{Err: codeErr("INTERNAL")}
	}
	if err := s.queue.Enqueue(ctx, payload); err != nil {
		_ = s.store.DeleteJob(ctx, item.ID)
		return Result{Err: codeErr("INTERNAL")}
	}
	result := s.jobResult(ctx, accessToken, &item, http.StatusAccepted)
	if result.Err != nil {
		_ = s.store.DeleteJob(ctx, item.ID)
		return result
	}
	return s.remember(ctx, account.UserID, opImport, idemKey, hash, result, item.ID)
}

// Job returns the current job. It does not change status.
func (s *Service) Job(ctx context.Context, accessToken, jobID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	if jobID == "" {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	item, err := s.store.FindJob(ctx, jobID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if item == nil || item.UserID != account.UserID {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	return s.jobResult(ctx, accessToken, item, http.StatusOK)
}

// Skip records that the learner has no material. It does not create a pack or a job.
func (s *Service) Skip(ctx context.Context, accessToken, idemKey string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	if !validIdempotencyKey(idemKey) {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	raw = optionalObject(raw)
	canon, err := canonicalJSON(raw)
	if err != nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	hash := bodyHash(canon)
	s.mu.Lock()
	defer s.mu.Unlock()
	if result, done := s.replay(ctx, accessToken, account.UserID, opSkip, idemKey, hash); done {
		return result
	}
	if decErr := decodeObject(raw, &skipBody{}); decErr != nil {
		return s.remember(ctx, account.UserID, opSkip, idemKey, hash, Result{Err: decErr}, "")
	}
	if err := s.store.RecordSkip(ctx, account.UserID, s.now()); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if err := s.identity.CompleteFirstPack(ctx, account.UserID); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	result := s.skipResult(ctx, accessToken)
	if result.Err != nil {
		return result
	}
	return s.remember(ctx, account.UserID, opSkip, idemKey, hash, result, "")
}

// TestingSetJobStatus moves a job for tests. It is not an HTTP route.
// map_ready is the import write point for has_first_pack. Other statuses do not clear it.
// Import acceptance does not call this.
func (s *Service) TestingSetJobStatus(ctx context.Context, jobID, status string) error {
	if !knownStatus(status) || jobID == "" {
		return errors.New("status")
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	item, err := s.store.UpdateJobStatus(ctx, jobID, status)
	if err != nil {
		return err
	}
	if status != statusMapReady {
		return nil
	}
	return s.identity.CompleteFirstPack(ctx, item.UserID)
}

// TestingJobCount returns how many import jobs the learner has.
func (s *Service) TestingJobCount(ctx context.Context, userID string) (int, error) {
	s.mu.Lock()
	defer s.mu.Unlock()
	return s.store.CountJobs(ctx, userID)
}

// TestingSkipRecorded reports whether the skip row is stored.
func (s *Service) TestingSkipRecorded(ctx context.Context, userID string) (bool, error) {
	s.mu.Lock()
	defer s.mu.Unlock()
	return s.store.SkipRecorded(ctx, userID)
}

func (s *Service) replay(ctx context.Context, accessToken, userID, op, key string, hash [32]byte) (Result, bool) {
	row, err := s.store.FindIdempotency(ctx, userID, op, key, s.now())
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
	if op == opSkip {
		return s.skipResult(ctx, accessToken), true
	}
	item, err := s.store.FindJob(ctx, row.JobID)
	if err != nil || item == nil || item.UserID != userID {
		return Result{Err: codeErr("INTERNAL")}, true
	}
	return s.jobResult(ctx, accessToken, item, http.StatusAccepted), true
}

func (s *Service) remember(ctx context.Context, userID, op, key string, hash [32]byte, result Result, jobID string) Result {
	if result.Err != nil && (result.Err.Code == "INTERNAL" || result.Err.Code == "IDEMPOTENCY_KEY_MISMATCH") {
		return result
	}
	row := idemRow{Hash: hash, JobID: jobID, Expires: s.now().Add(s.idemTTL)}
	if result.Err != nil {
		row.ErrCode = result.Err.Code
		row.ErrDetails = result.Err.Details
	}
	if err := s.store.SaveIdempotency(ctx, userID, op, key, row); err != nil {
		if result.Err != nil {
			return result
		}
		if jobID != "" {
			_ = s.store.DeleteJob(ctx, jobID)
		}
		return Result{Err: codeErr("INTERNAL")}
	}
	return result
}

func (s *Service) jobResult(ctx context.Context, accessToken string, item *job, status int) Result {
	fresh, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	view := jobView{
		JobID:       item.ID,
		PackID:      item.PackID,
		MaterialID:  item.MaterialID,
		Source:      item.Source,
		Status:      item.Status,
		MapReady:    item.Status == statusMapReady,
		Retryable:   item.Status == statusFailedRetryable,
		Progress:    progressPtr(item.ProgressMessage),
		FailureCode: textPtr(item.Status, item.FailureCode),
		FailureText: textPtr(item.Status, item.FailureMessage),
		Account:     accountOf(fresh),
		NextStep:    fresh.NextStep,
	}
	if lib, ok := s.store.(libraryStore); ok {
		if steps, err := lib.LoadThinking(ctx, item.ID); err == nil {
			if len(steps) == 0 && item.ProgressMessage != "" {
				steps = []string{thinkingSentence(item.ProgressMessage)}
			}
			for i, step := range steps {
				steps[i] = thinkingSentence(step)
			}
			if len(steps) == 0 && (item.Status == "running" || item.Status == "accepted") {
				steps = []string{"正在通览照片，识别大纲章节…"}
			}
			view.ThinkingSteps = steps
		}
		if item.Status == statusMapReady && strings.Contains(item.ProgressMessage, "complete=1") {
			n, err := s.store.CountPrefetch(ctx, item.ID)
			if err == nil {
				view.CardCount = &n
			}
		}
	}
	return s.marshal(status, view)
}

func (s *Service) skipResult(ctx context.Context, accessToken string) Result {
	fresh, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	return s.marshal(http.StatusOK, skipView{Account: accountOf(fresh), NextStep: fresh.NextStep})
}

func (s *Service) marshal(status int, body any) Result {
	payload, err := json.Marshal(body)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return Result{Status: status, Body: payload}
}

func fromIdentity(err *identity.Error) *Error {
	if err == nil {
		return nil
	}
	return &Error{Code: err.Code, Message: err.Message, Details: err.Details}
}

func newID(prefix string) string {
	buf := make([]byte, 16)
	if _, err := rand.Read(buf); err != nil {
		return prefix + "unknown"
	}
	return prefix + hex.EncodeToString(buf)
}

// Result is an HTTP result.
type Result struct {
	Status int
	Body   []byte
	Err    *Error
}

func (s *Service) SetJobLearningMode(jobID, mode string) {
	if s == nil || jobID == "" || mode == "" {
		return
	}
	s.learningModes.Store(jobID, mode)
}

func (s *Service) learningModeFor(jobID string) string {
	if s == nil || jobID == "" {
		return ""
	}
	if v, ok := s.learningModes.Load(jobID); ok {
		if mode, _ := v.(string); mode != "" {
			return mode
		}
	}
	return ""
}

func (s *Service) learningModeOf(item *job) string {
	if item == nil {
		return ""
	}
	if item.LearningMode != "" {
		return item.LearningMode
	}
	return s.learningModeFor(item.ID)
}

func (s *Service) isAIChatJob(item *job) bool {
	return s.learningModeOf(item) != ""
}

func normalizeLearningMode(raw string) string {
	switch raw {
	case "memory", "notes", "step_by_step":
		return raw
	default:
		return ""
	}
}

func (s *Service) ListPromptTemplates(ctx context.Context) ([]promptTemplate, error) {
	if s == nil || s.store == nil {
		return nil, errNotFound
	}
	return s.store.ListPromptTemplates(ctx)
}

func (s *Service) UpsertPromptTemplate(ctx context.Context, item promptTemplate) error {
	if s == nil || s.store == nil {
		return errNotFound
	}
	return s.store.UpsertPromptTemplate(ctx, item)
}

func (s *Service) FindPromptBody(ctx context.Context, kind, key string) (string, bool, error) {
	if s == nil || s.store == nil {
		return "", false, errNotFound
	}
	return s.store.FindPromptBody(ctx, kind, key)
}

func (s *Service) FindPromptTemplate(ctx context.Context, kind, key string) (promptTemplate, bool, error) {
	if s == nil || s.store == nil {
		return promptTemplate{}, false, errNotFound
	}
	return s.store.FindPromptTemplate(ctx, kind, key)
}

func (s *Service) GetPromptTemplate(ctx context.Context, id string) (promptTemplate, bool, error) {
	if s == nil || s.store == nil {
		return promptTemplate{}, false, errNotFound
	}
	return s.store.GetPromptTemplate(ctx, id)
}


func (s *Service) GetPracticeRewardSetting(ctx context.Context, key string) ([]byte, bool, error) {
	if s == nil || s.store == nil {
		return nil, false, nil
	}
	return s.store.GetPracticeRewardSetting(ctx, key)
}

func (s *Service) UpsertPracticeRewardSetting(ctx context.Context, key string, value []byte) error {
	if s == nil || s.store == nil {
		return nil
	}
	return s.store.UpsertPracticeRewardSetting(ctx, key, value)
}

func (s *Service) NextPromptVersionNo(ctx context.Context, templateID string) (int, error) {
	if s == nil || s.store == nil {
		return 0, errNotFound
	}
	return s.store.NextPromptVersionNo(ctx, templateID)
}

func (s *Service) InsertPromptVersion(ctx context.Context, ver promptTemplateVersion) error {
	if s == nil || s.store == nil {
		return errNotFound
	}
	return s.store.InsertPromptVersion(ctx, ver)
}

func (s *Service) ListPromptVersions(ctx context.Context, templateID string) ([]promptTemplateVersion, error) {
	if s == nil || s.store == nil {
		return nil, errNotFound
	}
	return s.store.ListPromptVersions(ctx, templateID)
}

func (s *Service) GetPromptVersion(ctx context.Context, templateID string, versionNo int) (promptTemplateVersion, bool, error) {
	if s == nil || s.store == nil {
		return promptTemplateVersion{}, false, errNotFound
	}
	return s.store.GetPromptVersion(ctx, templateID, versionNo)
}

func (s *Service) SyncPromptNaturalTitles(ctx context.Context) error {
	if s == nil || s.store == nil {
		return errNotFound
	}
	return s.store.SyncPromptNaturalTitles(ctx)
}

// SetPackTitle stores the learner-edited knowledge pack name.
func (s *Service) SetPackTitle(ctx context.Context, accessToken, packID string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	var body packTitleBody
	if err := decodeObject(raw, &body); err != nil {
		return Result{Err: err}
	}
	title := strings.TrimSpace(body.Title)
	if title == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	item, err := s.store.FindPack(ctx, packID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if item == nil || item.UserID != account.UserID {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	if err := s.store.UpdatePackTitle(ctx, packID, title); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	fresh, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	return s.marshal(http.StatusOK, packView{PackID: packID, Account: accountOf(fresh), NextStep: fresh.NextStep})
}

// RecognizeTitle runs real OCR/title summary from inline image bytes (preferred)
// or from already-uploaded pack materials. Inline images do not create a knowledge pack
// and do not start an import/map job.
func (s *Service) RecognizeTitle(ctx context.Context, accessToken string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	var body recognizeTitleBody
	if err := decodeObjectWithLimit(raw, &body, maxRecognizeTitleBodyBytes); err != nil {
		return Result{Err: err}
	}
	if s.runtime == nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	fresh, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	accountView := accountOf(fresh)
	if len(body.Images) > 0 {
		var title string
		for _, img := range body.Images {
			data := strings.TrimSpace(img.DataBase64)
			if data == "" {
				continue
			}
			bytes, err := decodeBase64Payload(data)
			if err != nil || len(bytes) == 0 {
				continue
			}
			ct := strings.TrimSpace(img.ContentType)
			if ct == "" {
				ct = "image/jpeg"
			}
			for attempt := 0; attempt < 2; attempt++ {
				got, sumErr := s.runtime.SummarizePackTitle(ctx, ct, bytes)
				if sumErr != nil {
					continue
				}
				got = strings.TrimSpace(got)
				if got != "" {
					title = got
					break
				}
			}
			if title != "" {
				break
			}
		}
		if title == "" {
			return Result{Err: codeErr("INTERNAL")}
		}
		return s.marshal(http.StatusOK, recognizeTitleView{
			Title: title, PackID: "", Account: accountView, NextStep: fresh.NextStep,
		})
	}
	if strings.TrimSpace(body.PackID) == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	item, err := s.store.FindPack(ctx, body.PackID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if item == nil || item.UserID != account.UserID {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	materials, err := s.store.ListMaterials(ctx, body.PackID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if len(materials) == 0 {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	var title string
	for _, m := range materials {
		b, found, readErr := readMaterialBody(ctx, s.blobs, m)
		if readErr != nil || !found || len(b) == 0 {
			continue
		}
		for attempt := 0; attempt < 2; attempt++ {
			got, sumErr := s.runtime.SummarizePackTitle(ctx, m.ContentType, b)
			if sumErr != nil {
				continue
			}
			got = strings.TrimSpace(got)
			if got != "" {
				title = got
				break
			}
		}
		if title != "" {
			break
		}
	}
	if title == "" {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.marshal(http.StatusOK, recognizeTitleView{
		Title: title, PackID: body.PackID, Account: accountView, NextStep: fresh.NextStep,
	})
}

// AiChatReply returns a real AI text reply for the "我想学..." composer.
func (s *Service) AiChatReply(ctx context.Context, accessToken string, raw []byte) Result {
	if _, authErr := s.identity.AccountFromAccess(ctx, accessToken); authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	var body aiChatReplyBody
	if err := decodeObject(raw, &body); err != nil {
		return Result{Err: err}
	}
	msg := strings.TrimSpace(body.Message)
	if msg == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	if s.runtime == nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	reply, err := s.runtime.ChatReply(ctx, msg)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	reply = strings.TrimSpace(reply)
	if reply == "" {
		return Result{Err: codeErr("INTERNAL")}
	}
	fresh, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	return s.marshal(http.StatusOK, aiChatReplyView{Reply: reply, Account: accountOf(fresh), NextStep: fresh.NextStep})
}

func decodeBase64Payload(raw string) ([]byte, error) {
	if i := strings.Index(raw, ","); i >= 0 && strings.Contains(strings.ToLower(raw[:i]), "base64") {
		raw = raw[i+1:]
	}
	return base64.StdEncoding.DecodeString(raw)
}
