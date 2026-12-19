package knowledge

import "time"

// Process defaults. A4-O2 is still open. These are not locked product numbers.
// See docs/contracts/knowledge-a4.md.
const (
	DefaultPresignSeconds int64 = 900
	DefaultMaxBytes       int64 = 32 << 20
	DefaultIdempotencyTTL       = 24 * time.Hour
)

const (
	maxIdempotencyKey = 200
	maxBodyBytes                 = 1 << 16
	maxRecognizeTitleBodyBytes = 12 << 20 // multi-image base64 for chat import
	maxFilenameRunes           = 255
)

const (
	statusAccepted           = "accepted"
	statusRunning            = "running"
	statusMapReady           = "map_ready"
	statusFailedRetryable    = "failed_retryable"
	statusFailedTerminal     = "failed_terminal"
	statusNotesReady         = "notes_ready"
	opImport                 = "import"
	opSkip                   = "skip"
	opNotes                  = "notes"
	sourceRecording          = "recording"
	notesContentInsufficient = "NOTES_CONTENT_INSUFFICIENT"
	msgRecordingRetryable    = "录音暂时没有生成，可以用同一份材料再试一次"
	msgRecordingUnread       = "这份录音已经无法读取，请再录一段"
)
