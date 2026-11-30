package knowledge

import (
	"context"
	"encoding/json"
	"errors"
	"time"

	"github.com/jackc/pgx/v5"
)

func (p *postgresStore) InsertRecordingMaterial(ctx context.Context, item material) error {
	_, err := p.pool.Exec(ctx, `INSERT INTO `+p.recMats+` (material_id, pack_id, user_id, source, content_type, byte_size, filename, object_key) VALUES ($1, $2, $3, $4, $5, $6, $7, $8)`,
		item.ID, item.PackID, item.UserID, item.Source, item.ContentType, item.ByteSize, nullString(item.Filename), item.ObjectKey)
	return mapWriteErr(err)
}

func (p *postgresStore) FindRecordingMaterial(ctx context.Context, id string) (*material, error) {
	var item material
	var filename *string
	err := p.pool.QueryRow(ctx, `SELECT material_id, pack_id, user_id, source, content_type, byte_size, filename, object_key FROM `+p.recMats+` WHERE material_id = $1`, id).
		Scan(&item.ID, &item.PackID, &item.UserID, &item.Source, &item.ContentType, &item.ByteSize, &filename, &item.ObjectKey)
	if errors.Is(err, pgx.ErrNoRows) {
		return nil, nil
	}
	if err != nil {
		return nil, err
	}
	if filename != nil {
		item.Filename = *filename
	}
	return &item, nil
}

func (p *postgresStore) AcceptRecordingJob(ctx context.Context, item job) error {
	tx, err := p.pool.Begin(ctx)
	if err != nil {
		return err
	}
	defer func() { _ = tx.Rollback(ctx) }()
	var owner string
	err = tx.QueryRow(ctx, `SELECT user_id FROM `+p.packs+` WHERE pack_id = $1 FOR UPDATE`, item.PackID).Scan(&owner)
	if errors.Is(err, pgx.ErrNoRows) {
		return errNotFound
	}
	if err != nil {
		return err
	}
	if owner != item.UserID {
		return errNotFound
	}
	var materialOwner, materialPack, source string
	err = tx.QueryRow(ctx, `SELECT user_id, pack_id, source FROM `+p.recMats+` WHERE material_id = $1`, item.MaterialID).Scan(&materialOwner, &materialPack, &source)
	if errors.Is(err, pgx.ErrNoRows) {
		return errNotFound
	}
	if err != nil {
		return err
	}
	if materialOwner != item.UserID || materialPack != item.PackID || source != sourceRecording {
		return errNotFound
	}
	var blocked int
	err = tx.QueryRow(ctx, `SELECT count(*) FROM `+p.recJobs+` WHERE material_id = $1 AND status = 'failed_terminal'`, item.MaterialID).Scan(&blocked)
	if err != nil {
		return err
	}
	if blocked > 0 {
		return errConflict
	}
	var active int
	err = tx.QueryRow(ctx, `SELECT count(*) FROM `+p.recJobs+` WHERE pack_id = $1 AND status IN ('accepted', 'running')`, item.PackID).Scan(&active)
	if err != nil {
		return err
	}
	if active > 0 {
		return errConflict
	}
	_, err = tx.Exec(ctx, `INSERT INTO `+p.recJobs+` (job_id, pack_id, material_id, user_id, source, status) VALUES ($1, $2, $3, $4, $5, $6)`,
		item.ID, item.PackID, item.MaterialID, item.UserID, item.Source, item.Status)
	if err != nil {
		return mapWriteErr(err)
	}
	return tx.Commit(ctx)
}

func (p *postgresStore) DeleteRecordingJob(ctx context.Context, id string) error {
	_, err := p.pool.Exec(ctx, `DELETE FROM `+p.recJobs+` WHERE job_id = $1 AND status = 'accepted'`, id)
	return err
}

func (p *postgresStore) FindRecordingJob(ctx context.Context, id string) (*job, error) {
	row := p.pool.QueryRow(ctx, `SELECT job_id, pack_id, material_id, user_id, source, status, progress_message, failure_code, failure_message FROM `+p.recJobs+` WHERE job_id = $1`, id)
	return scanJob(row)
}

func (p *postgresStore) ClaimRecordingJob(ctx context.Context, id string) (*job, bool, error) {
	row := p.pool.QueryRow(ctx, `UPDATE `+p.recJobs+` SET status = 'running', progress_message = $2, updated_at = now() WHERE job_id = $1 AND status = 'accepted' RETURNING job_id, pack_id, material_id, user_id, source, status, progress_message, failure_code, failure_message`, id, "正在生成学习笔记")
	item, err := scanJob(row)
	if err != nil {
		return nil, false, err
	}
	if item != nil {
		return item, false, nil
	}
	item, err = p.FindRecordingJob(ctx, id)
	if err != nil || item == nil {
		return nil, false, err
	}
	switch item.Status {
	case statusRunning:
		return item, false, nil
	case statusNotesReady, statusFailedRetryable, statusFailedTerminal:
		return item, true, nil
	default:
		return nil, false, errStorage
	}
}

func (p *postgresStore) SettleRecordingJob(ctx context.Context, id, status, code, message string) error {
	if !recordingOutcome(status) {
		return errConflict
	}
	var failureCode any
	var failureMessage any
	if status != statusNotesReady {
		if code != "" {
			failureCode = code
		}
		if message != "" {
			failureMessage = message
		}
	}
	tag, err := p.pool.Exec(ctx, `UPDATE `+p.recJobs+` SET status = $2, progress_message = NULL, failure_code = $3, failure_message = $4, updated_at = now() WHERE job_id = $1 AND status = 'running'`, id, status, failureCode, failureMessage)
	if err != nil {
		return err
	}
	if tag.RowsAffected() != 1 {
		return errConflict
	}
	return nil
}

func (p *postgresStore) CountRecordingJobs(ctx context.Context, userID string) (int, error) {
	var n int
	err := p.pool.QueryRow(ctx, `SELECT count(*) FROM `+p.recJobs+` WHERE user_id = $1`, userID).Scan(&n)
	return n, err
}

func (p *postgresStore) SaveRecordingIdempotency(ctx context.Context, userID, key string, row idemRow) error {
	var details []byte
	var err error
	if row.ErrDetails != nil {
		details, err = json.Marshal(row.ErrDetails)
		if err != nil {
			return err
		}
	}
	var jobID any
	if row.JobID != "" {
		jobID = row.JobID
	}
	var errCode any
	if row.ErrCode != "" {
		errCode = row.ErrCode
	}
	_, err = p.pool.Exec(ctx, `INSERT INTO `+p.recIdem+` (user_id, op, idem_key, body_hash, job_id, err_code, err_details, expires_at) VALUES ($1, 'notes', $2, $3, $4, $5, $6, $7)`,
		userID, key, row.Hash[:], jobID, errCode, details, row.Expires)
	return err
}

func (p *postgresStore) FindRecordingIdempotency(ctx context.Context, userID, key string, now time.Time) (*idemRow, error) {
	var hash []byte
	var jobID, errCode *string
	var details []byte
	var expires time.Time
	err := p.pool.QueryRow(ctx, `SELECT body_hash, job_id, err_code, err_details, expires_at FROM `+p.recIdem+` WHERE user_id = $1 AND op = 'notes' AND idem_key = $2`, userID, key).
		Scan(&hash, &jobID, &errCode, &details, &expires)
	if errors.Is(err, pgx.ErrNoRows) {
		return nil, nil
	}
	if err != nil {
		return nil, err
	}
	if !expires.After(now) {
		_, _ = p.pool.Exec(ctx, `DELETE FROM `+p.recIdem+` WHERE user_id = $1 AND op = 'notes' AND idem_key = $2`, userID, key)
		return nil, nil
	}
	if len(hash) != 32 {
		return nil, errors.New("idempotency hash")
	}
	row := &idemRow{Expires: expires}
	copy(row.Hash[:], hash)
	if jobID != nil {
		row.JobID = *jobID
	}
	if errCode != nil {
		row.ErrCode = *errCode
	}
	if len(details) > 0 {
		if err := json.Unmarshal(details, &row.ErrDetails); err != nil {
			return nil, err
		}
	}
	return row, nil
}
