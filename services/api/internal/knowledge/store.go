package knowledge

import (
	"encoding/json"
	"context"
	"errors"
	"time"
)

var (
	errConflict = errors.New("conflict")
	errNotFound = errors.New("not found")
	// ErrInsufficientCoins is returned when a coin spend exceeds the economy wallet.
	ErrInsufficientCoins = errors.New("insufficient coins")
	errStorage           = errors.New("object storage unavailable")
	errQueue             = errors.New("queue unavailable")
	errQuota             = errors.New("quota")
)

type pack struct {
	ID        string
	UserID    string
	Title     string
	CreatedAt time.Time
}

type material struct {
	ID          string
	PackID      string
	UserID      string
	Source      string
	ContentType string
	ByteSize    int64
	Filename    string
	ObjectKey   string
	CreatedAt   time.Time
}

type job struct {
	ID              string
	PackID          string
	MaterialID      string
	UserID          string
	Source          string
	Status          string
	ProgressMessage string
	LearningMode    string
	FailureCode     string
	FailureMessage  string
}

type mapNode struct {
	ID                string
	PackID            string
	JobID             string
	ParentID          string
	Kind              string
	Title             string
	Position          int
	CrystalState      string
	PracticeCardCount int
	// MaterialID records which uploaded material produced this node so S02 can
	// send only that material to the model instead of the whole pack.
	MaterialID string
}

type prefetchRow struct {
	ID       string
	PackID   string
	JobID    string
	NodeID   string
	Stem     string
	Position int
}

type idemRow struct {
	Hash       [32]byte
	JobID      string
	ErrCode    string
	ErrDetails map[string]any
	Expires    time.Time
}

// Store keeps packs, material metadata, jobs, skip records, and idempotency keys.
// Material bytes are not stored here.
type Store interface {
	InsertPack(ctx context.Context, item pack) error
	UpdatePackTitle(ctx context.Context, packID, title string) error
	FindPack(ctx context.Context, id string) (*pack, error)
	ListPacks(ctx context.Context, userID string) ([]pack, error)
	InsertMaterial(ctx context.Context, item material) error
	FindMaterial(ctx context.Context, id string) (*material, error)
	AcceptJob(ctx context.Context, item job) error
	DeleteJob(ctx context.Context, id string) error
	FindJob(ctx context.Context, id string) (*job, error)
	UpdateJobStatus(ctx context.Context, id, status string) (*job, error)
	UpdateJobProgress(ctx context.Context, id, message string) error
	CountJobs(ctx context.Context, userID string) (int, error)
	RecordSkip(ctx context.Context, userID string, at time.Time) error
	SkipRecorded(ctx context.Context, userID string) (bool, error)
	SaveIdempotency(ctx context.Context, userID, op, key string, row idemRow) error
	FindIdempotency(ctx context.Context, userID, op, key string, now time.Time) (*idemRow, error)
	ClaimJob(ctx context.Context, id string) (item *job, settled bool, err error)
	FailJob(ctx context.Context, id, status, message string) error
	CommitMapReady(ctx context.Context, jobID, userID string, nodes []mapNode) error
	MapNodes(ctx context.Context, packID string) ([]mapNode, error)
	ListMaterials(ctx context.Context, packID string) ([]material, error)
	InsertPrefetch(ctx context.Context, rows []prefetchRow) error
	CountPrefetch(ctx context.Context, jobID string) (int, error)
	InsertRecordingMaterial(ctx context.Context, item material) error
	FindRecordingMaterial(ctx context.Context, id string) (*material, error)
	AcceptRecordingJob(ctx context.Context, item job) error
	DeleteRecordingJob(ctx context.Context, id string) error
	FindRecordingJob(ctx context.Context, id string) (*job, error)
	ClaimRecordingJob(ctx context.Context, id string) (item *job, settled bool, err error)
	SettleRecordingJob(ctx context.Context, id, status, code, message string) error
	CountRecordingJobs(ctx context.Context, userID string) (int, error)
	SaveRecordingIdempotency(ctx context.Context, userID, key string, row idemRow) error
	FindRecordingIdempotency(ctx context.Context, userID, key string, now time.Time) (*idemRow, error)
	ListPracticeCards(ctx context.Context, packID, nodeID string) ([]practiceCard, error)
	FindPracticeGen(ctx context.Context, jobID string) (*practiceGenJob, error)
	ActivePracticeGen(ctx context.Context, packID string) (*practiceGenJob, error)
	// ActivePracticeGenAny also returns a running background batch job.
	ActivePracticeGenAny(ctx context.Context, packID string) (*practiceGenJob, error)
	LatestSucceededPracticeGen(ctx context.Context, packID string) (*practiceGenJob, error)
	SavePracticeGen(ctx context.Context, job practiceGenJob, cards []practiceCard, idem *practiceIdem) error
	UpdatePracticeGen(ctx context.Context, job practiceGenJob) error
	AppendPracticeCards(ctx context.Context, job practiceGenJob, cards []practiceCard) error
	// FinishPracticeGenIfActive writes a terminal status only while the job is accepted/running.
	FinishPracticeGenIfActive(ctx context.Context, job practiceGenJob) (bool, error)
	ListActivePracticeGens(ctx context.Context) ([]practiceGenJob, error)
	DeletePracticeCards(ctx context.Context, packID string, cardIDs []string) error
	ActivePracticeSession(ctx context.Context, userID string) (*practiceSession, error)
	ListPracticeSessionsForPack(ctx context.Context, userID, packID string) ([]practiceSession, error)
	FindPracticeSession(ctx context.Context, sessionID string) (*practiceSession, error)
	PracticeQuota(ctx context.Context, userID, day string) (practiceQuota, error)
	FocusEnds(ctx context.Context, userID string) (*time.Time, error)
	CreatePracticeSession(ctx context.Context, session practiceSession, day string, limit int, idem *practiceIdem) error
	SavePracticeSession(ctx context.Context, session practiceSession, day string, limit int, delta practiceQuota, focusEnds *time.Time, crystal string, idem *practiceIdem) error
	FindPracticeIdem(ctx context.Context, userID, op, key string, now time.Time) (*practiceIdem, error)
	SavePracticeIdem(ctx context.Context, userID, op, key string, row practiceIdem) error
	GetEconomyWallet(ctx context.Context, userID string) (*economyWallet, error)
	SaveEconomyWallet(ctx context.Context, wallet economyWallet) error
	FindLedgerByDedupe(ctx context.Context, userID, source, dedupeKey string) (*ledgerEntry, error)
	SaveLedgerEntry(ctx context.Context, entry ledgerEntry) error
	// CommitEconomy writes ledger rows, the wallet, and an optional practice session in one transaction.
	// session may be nil. The returned int is the wallet version stored.
	CommitEconomy(ctx context.Context, wallet economyWallet, entries []ledgerEntry, session *practiceSession, day string, limit int, delta practiceQuota, focusEnds *time.Time, crystal string, idem *practiceIdem) (int, error)
	ListPromptTemplates(ctx context.Context) ([]promptTemplate, error)
	UpsertPromptTemplate(ctx context.Context, item promptTemplate) error
	FindPromptBody(ctx context.Context, kind, key string) (string, bool, error)
	FindPromptTemplate(ctx context.Context, kind, key string) (promptTemplate, bool, error)
	GetPromptTemplate(ctx context.Context, id string) (promptTemplate, bool, error)
	GetPracticeRewardSetting(ctx context.Context, key string) ([]byte, bool, error)
	UpsertPracticeRewardSetting(ctx context.Context, key string, value []byte) error
	NextPromptVersionNo(ctx context.Context, templateID string) (int, error)
	InsertPromptVersion(ctx context.Context, ver promptTemplateVersion) error
	ListPromptVersions(ctx context.Context, templateID string) ([]promptTemplateVersion, error)
	GetPromptVersion(ctx context.Context, templateID string, versionNo int) (promptTemplateVersion, bool, error)
	SyncPromptNaturalTitles(ctx context.Context) error
	FindStepCourse(ctx context.Context, userID, packID, nodeID string) (*stepCourseRow, error)
	FindStepCourseByID(ctx context.Context, courseID string) (*stepCourseRow, error)
	UpsertStepCourse(ctx context.Context, row stepCourseRow) error
	UpdateStepCourseAskLog(ctx context.Context, courseID string, askLog json.RawMessage, updatedAt time.Time) error
	UpdateStepCourseMeta(ctx context.Context, courseID string, accent string, deletedSteps, progress, answers json.RawMessage, deletedAt *time.Time, updatedAt time.Time) error
	SoftDeleteStepCourse(ctx context.Context, courseID string, deletedAt, updatedAt time.Time) error
	ListStepCoursesByUser(ctx context.Context, userID string) ([]stepCourseRow, error)
}

// Blobs is an S3-compatible object store. Implementations must not log secrets or object bytes.
type Blobs interface {
	PresignPut(ctx context.Context, objectKey, contentType string) (uploadURL string, headers map[string]string, expiresIn int64, err error)
	PresignGet(ctx context.Context, objectKey string) (readURL string, expiresIn int64, err error)
	Stat(ctx context.Context, objectKey string) (size int64, found bool, err error)
	Read(ctx context.Context, objectKey string) (body []byte, found bool, err error)
}

// Enqueuer accepts an opaque job payload. The payload is a job id, not material bytes.
type Enqueuer interface {
	Enqueue(ctx context.Context, payload []byte) error
}
