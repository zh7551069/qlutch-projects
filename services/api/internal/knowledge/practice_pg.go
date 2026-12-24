package knowledge

import (
	"context"
	"encoding/json"
	"errors"
	"time"

	"github.com/jackc/pgx/v5"
)

func (p *postgresStore) ListPracticeCards(ctx context.Context, packID, nodeID string) ([]practiceCard, error) {
	query := `SELECT card_id, pack_id, node_id, position, card_type, type_label, stem, options, correct_option_ids, explanation FROM ` + p.pcards + ` WHERE pack_id = $1`
	args := []any{packID}
	if nodeID != "" {
		query += ` AND node_id = $2`
		args = append(args, nodeID)
	}
	query += ` ORDER BY position, card_id`
	rows, err := p.pool.Query(ctx, query, args...)
	if err != nil {
		return nil, err
	}
	defer rows.Close()
	out := make([]practiceCard, 0)
	for rows.Next() {
		card, err := scanPracticeCard(rows)
		if err != nil {
			return nil, err
		}
		out = append(out, card)
	}
	return out, rows.Err()
}

type practiceCardScanner interface {
	Scan(dest ...any) error
}

func scanPracticeCard(row practiceCardScanner) (practiceCard, error) {
	var card practiceCard
	var options, correct []byte
	if err := row.Scan(&card.ID, &card.PackID, &card.NodeID, &card.Position, &card.Type, &card.TypeLabel, &card.Stem, &options, &correct, &card.Explanation); err != nil {
		return practiceCard{}, err
	}
	if err := json.Unmarshal(options, &card.Options); err != nil {
		return practiceCard{}, err
	}
	if err := json.Unmarshal(correct, &card.CorrectIDs); err != nil {
		return practiceCard{}, err
	}
	return card, nil
}

const practiceGenColumns = `job_id, pack_id, user_id, status, node_filter, node_counts, failure_code, failure_message, progress_message, background, created_at`

func (p *postgresStore) FindPracticeGen(ctx context.Context, jobID string) (*practiceGenJob, error) {
	row := p.pool.QueryRow(ctx, `SELECT `+practiceGenColumns+` FROM `+p.pgens+` WHERE job_id = $1`, jobID)
	return scanPracticeGen(row)
}

func (p *postgresStore) ActivePracticeGen(ctx context.Context, packID string) (*practiceGenJob, error) {
	row := p.pool.QueryRow(ctx, `SELECT `+practiceGenColumns+` FROM `+p.pgens+` WHERE pack_id = $1 AND status IN ('accepted', 'running') AND background = FALSE ORDER BY created_at LIMIT 1`, packID)
	job, err := scanPracticeGen(row)
	if err != nil {
		return nil, err
	}
	return job, nil
}

func (p *postgresStore) ActivePracticeGenAny(ctx context.Context, packID string) (*practiceGenJob, error) {
	row := p.pool.QueryRow(ctx, `SELECT `+practiceGenColumns+` FROM `+p.pgens+` WHERE pack_id = $1 AND status IN ('accepted', 'running') ORDER BY created_at LIMIT 1`, packID)
	job, err := scanPracticeGen(row)
	if err != nil {
		return nil, err
	}
	return job, nil
}

func (p *postgresStore) LatestSucceededPracticeGen(ctx context.Context, packID string) (*practiceGenJob, error) {
	row := p.pool.QueryRow(ctx, `SELECT `+practiceGenColumns+` FROM `+p.pgens+` WHERE pack_id = $1 AND status = 'succeeded' ORDER BY created_at DESC, job_id DESC LIMIT 1`, packID)
	return scanPracticeGen(row)
}

func scanPracticeGen(row practiceCardScanner) (*practiceGenJob, error) {
	var job practiceGenJob
	var counts []byte
	var failureCode, failureMessage, progress *string
	err := row.Scan(&job.ID, &job.PackID, &job.UserID, &job.Status, &job.NodeFilter, &counts, &failureCode, &failureMessage, &progress, &job.Background, &job.CreatedAt)
	if errors.Is(err, pgx.ErrNoRows) {
		return nil, nil
	}
	if err != nil {
		return nil, err
	}
	if len(counts) > 0 {
		if err := json.Unmarshal(counts, &job.Counts); err != nil {
			return nil, err
		}
	}
	if failureCode != nil {
		job.FailureCode = *failureCode
	}
	if failureMessage != nil {
		job.FailureMessage = *failureMessage
	}
	if progress != nil {
		job.ProgressMessage = *progress
	}
	return &job, nil
}

func (p *postgresStore) SavePracticeGen(ctx context.Context, job practiceGenJob, cards []practiceCard, idem *practiceIdem) error {
	tx, err := p.pool.Begin(ctx)
	if err != nil {
		return err
	}
	defer func() { _ = tx.Rollback(ctx) }()
	counts, err := json.Marshal(job.Counts)
	if err != nil {
		return err
	}
	if job.Counts == nil {
		counts = []byte("[]")
	}
	if _, err := tx.Exec(ctx, `INSERT INTO `+p.pgens+` (job_id, pack_id, user_id, status, node_filter, node_counts, failure_code, failure_message, progress_message, background, created_at) VALUES ($1, $2, $3, $4, $5, $6::jsonb, $7, $8, $9, $10, $11)`,
		job.ID, job.PackID, job.UserID, job.Status, job.NodeFilter, string(counts), nullString(job.FailureCode), nullString(job.FailureMessage), nullString(job.ProgressMessage), job.Background, job.CreatedAt); err != nil {
		return mapWriteErr(err)
	}
	if err := insertPracticeCards(ctx, tx, p.pcards, cards); err != nil {
		return err
	}
	if err := updatePracticeNodeCounts(ctx, tx, p.nodes, job); err != nil {
		return err
	}
	if err := insertPracticeIdem(ctx, tx, p.pidem, idem); err != nil {
		return err
	}
	return tx.Commit(ctx)
}

func (p *postgresStore) UpdatePracticeGen(ctx context.Context, job practiceGenJob) error {
	counts, err := json.Marshal(job.Counts)
	if err != nil {
		return err
	}
	if job.Counts == nil {
		counts = []byte("[]")
	}
	tag, err := p.pool.Exec(ctx, `UPDATE `+p.pgens+` SET status = $2, node_counts = $3::jsonb, failure_code = $4, failure_message = $5, progress_message = $6 WHERE job_id = $1 AND status IN ('accepted', 'running')`,
		job.ID, job.Status, string(counts), nullString(job.FailureCode), nullString(job.FailureMessage), nullString(job.ProgressMessage))
	if err != nil {
		return err
	}
	if tag.RowsAffected() != 1 {
		var exists bool
		if qerr := p.pool.QueryRow(ctx, `SELECT EXISTS (SELECT 1 FROM `+p.pgens+` WHERE job_id = $1)`, job.ID).Scan(&exists); qerr == nil && exists {
			return errPracticeGenClosed
		}
		return errNotFound
	}
	return updatePracticeNodeCountsPool(ctx, p, job)
}

// FinishPracticeGenIfActive writes a terminal status only while the job is still active.
func (p *postgresStore) FinishPracticeGenIfActive(ctx context.Context, job practiceGenJob) (bool, error) {
	counts, err := json.Marshal(job.Counts)
	if err != nil {
		return false, err
	}
	if job.Counts == nil {
		counts = []byte("[]")
	}
	tag, err := p.pool.Exec(ctx, `UPDATE `+p.pgens+` SET status = $2, node_counts = $3::jsonb, failure_code = $4, failure_message = $5, progress_message = $6 WHERE job_id = $1 AND status IN ('accepted', 'running')`,
		job.ID, job.Status, string(counts), nullString(job.FailureCode), nullString(job.FailureMessage), nullString(job.ProgressMessage))
	if err != nil {
		return false, err
	}
	return tag.RowsAffected() == 1, nil
}

func (p *postgresStore) ListActivePracticeGens(ctx context.Context) ([]practiceGenJob, error) {
	rows, err := p.pool.Query(ctx, `SELECT `+practiceGenColumns+` FROM `+p.pgens+` WHERE status IN ('accepted', 'running') ORDER BY created_at`)
	if err != nil {
		return nil, err
	}
	defer rows.Close()
	out := make([]practiceGenJob, 0)
	for rows.Next() {
		job, err := scanPracticeGen(rows)
		if err != nil {
			return nil, err
		}
		if job != nil {
			out = append(out, *job)
		}
	}
	return out, rows.Err()
}

func (p *postgresStore) AppendPracticeCards(ctx context.Context, job practiceGenJob, cards []practiceCard) error {
	tx, err := p.pool.Begin(ctx)
	if err != nil {
		return err
	}
	defer func() { _ = tx.Rollback(ctx) }()
	if err := insertPracticeCards(ctx, tx, p.pcards, cards); err != nil {
		return err
	}
	counts, err := json.Marshal(job.Counts)
	if err != nil {
		return err
	}
	if job.Counts == nil {
		counts = []byte("[]")
	}
	var currentStatus string
	if err := tx.QueryRow(ctx, `SELECT status FROM `+p.pgens+` WHERE job_id = $1 FOR UPDATE`, job.ID).Scan(&currentStatus); err != nil {
		if errors.Is(err, pgx.ErrNoRows) {
			return errNotFound
		}
		return err
	}
	if currentStatus != "accepted" && currentStatus != "running" {
		return errPracticeGenClosed
	}
	tag, err := tx.Exec(ctx, `UPDATE `+p.pgens+` SET status = $2, node_counts = $3::jsonb, failure_code = $4, failure_message = $5, progress_message = $6 WHERE job_id = $1`,
		job.ID, job.Status, string(counts), nullString(job.FailureCode), nullString(job.FailureMessage), nullString(job.ProgressMessage))
	if err != nil {
		return err
	}
	if tag.RowsAffected() != 1 {
		return errNotFound
	}
	if err := updatePracticeNodeCounts(ctx, tx, p.nodes, job); err != nil {
		return err
	}
	return tx.Commit(ctx)
}

func insertPracticeCards(ctx context.Context, tx pgx.Tx, table string, cards []practiceCard) error {
	for _, card := range cards {
		options, err := json.Marshal(card.Options)
		if err != nil {
			return err
		}
		correct, err := json.Marshal(card.CorrectIDs)
		if err != nil {
			return err
		}
		if _, err := tx.Exec(ctx, `INSERT INTO `+table+` (card_id, pack_id, node_id, position, card_type, type_label, stem, options, correct_option_ids, explanation) VALUES ($1, $2, $3, $4, $5, $6, $7, $8::jsonb, $9::jsonb, $10)`,
			card.ID, card.PackID, card.NodeID, card.Position, card.Type, card.TypeLabel, card.Stem, string(options), string(correct), card.Explanation); err != nil {
			return mapWriteErr(err)
		}
	}
	return nil
}

func updatePracticeNodeCounts(ctx context.Context, tx pgx.Tx, table string, job practiceGenJob) error {
	for _, count := range job.Counts {
		if _, err := tx.Exec(ctx, `UPDATE `+table+` SET practice_card_count = $1 WHERE pack_id = $2 AND node_id = $3`, count.PracticeCardCount, job.PackID, count.NodeID); err != nil {
			return err
		}
	}
	return nil
}

func updatePracticeNodeCountsPool(ctx context.Context, p *postgresStore, job practiceGenJob) error {
	for _, count := range job.Counts {
		if _, err := p.pool.Exec(ctx, `UPDATE `+p.nodes+` SET practice_card_count = $1 WHERE pack_id = $2 AND node_id = $3`, count.PracticeCardCount, job.PackID, count.NodeID); err != nil {
			return err
		}
	}
	return nil
}

func (p *postgresStore) ListPracticeSessionsForPack(ctx context.Context, userID, packID string) ([]practiceSession, error) {
	rows, err := p.pool.Query(ctx, `SELECT payload FROM `+p.psessions+` WHERE user_id = $1 AND pack_id = $2`, userID, packID)
	if err != nil {
		return nil, err
	}
	defer rows.Close()
	out := make([]practiceSession, 0)
	for rows.Next() {
		session, err := scanPracticeSession(rows)
		if err != nil {
			return nil, err
		}
		if session == nil {
			continue
		}
		out = append(out, *session)
	}
	return out, rows.Err()
}

func (p *postgresStore) ActivePracticeSession(ctx context.Context, userID string) (*practiceSession, error) {
	row := p.pool.QueryRow(ctx, `SELECT payload FROM `+p.psessions+` WHERE user_id = $1 AND status <> 'completed' ORDER BY session_id LIMIT 1`, userID)
	return scanPracticeSession(row)
}

func (p *postgresStore) FindPracticeSession(ctx context.Context, sessionID string) (*practiceSession, error) {
	row := p.pool.QueryRow(ctx, `SELECT payload FROM `+p.psessions+` WHERE session_id = $1`, sessionID)
	return scanPracticeSession(row)
}

func scanPracticeSession(row practiceCardScanner) (*practiceSession, error) {
	var payload []byte
	err := row.Scan(&payload)
	if errors.Is(err, pgx.ErrNoRows) {
		return nil, nil
	}
	if err != nil {
		return nil, err
	}
	var session practiceSession
	if err := json.Unmarshal(payload, &session); err != nil {
		return nil, err
	}
	if session.Hints == nil {
		session.Hints = map[string]string{}
	}
	if session.Solutions == nil {
		session.Solutions = map[string]string{}
	}
	return &session, nil
}

func (p *postgresStore) PracticeQuota(ctx context.Context, userID, day string) (practiceQuota, error) {
	var quota practiceQuota
	err := p.pool.QueryRow(ctx, `SELECT practice_used, hint_used, solution_used FROM `+p.pquota+` WHERE user_id = $1 AND day_key = $2`, userID, day).Scan(&quota.Practice, &quota.Hint, &quota.Solution)
	if errors.Is(err, pgx.ErrNoRows) {
		return practiceQuota{}, nil
	}
	return quota, err
}

func (p *postgresStore) FocusEnds(ctx context.Context, userID string) (*time.Time, error) {
	var ends time.Time
	err := p.pool.QueryRow(ctx, `SELECT ends_at FROM `+p.pfocus+` WHERE user_id = $1`, userID).Scan(&ends)
	if errors.Is(err, pgx.ErrNoRows) {
		return nil, nil
	}
	if err != nil {
		return nil, err
	}
	return &ends, nil
}

func (p *postgresStore) CreatePracticeSession(ctx context.Context, session practiceSession, day string, limit int, idem *practiceIdem) error {
	tx, err := p.pool.Begin(ctx)
	if err != nil {
		return err
	}
	defer func() { _ = tx.Rollback(ctx) }()
	var existing string
	err = tx.QueryRow(ctx, `SELECT session_id FROM `+p.psessions+` WHERE user_id = $1 AND status <> 'completed' FOR UPDATE`, session.UserID).Scan(&existing)
	if err == nil {
		return errConflict
	}
	if !errors.Is(err, pgx.ErrNoRows) {
		return err
	}
	// 开局不增加 practice_used。解答日限额仍在 SavePracticeSession 里按 practiceDailyLimit 扣。
	_ = day
	_ = limit
	if err := upsertPracticeSession(ctx, tx, p.psessions, session); err != nil {
		return err
	}
	if err := insertPracticeIdem(ctx, tx, p.pidem, idem); err != nil {
		return err
	}
	return tx.Commit(ctx)
}

func (p *postgresStore) SavePracticeSession(ctx context.Context, session practiceSession, day string, limit int, delta practiceQuota, focusEnds *time.Time, crystal string, idem *practiceIdem) error {
	tx, err := p.pool.Begin(ctx)
	if err != nil {
		return err
	}
	defer func() { _ = tx.Rollback(ctx) }()
	if err := p.savePracticeSessionTx(ctx, tx, session, day, limit, delta, focusEnds, crystal, idem); err != nil {
		return err
	}
	return tx.Commit(ctx)
}

func (p *postgresStore) savePracticeSessionTx(ctx context.Context, tx pgx.Tx, session practiceSession, day string, limit int, delta practiceQuota, focusEnds *time.Time, crystal string, idem *practiceIdem) error {
	var status string
	err := tx.QueryRow(ctx, `SELECT status FROM `+p.psessions+` WHERE session_id = $1 FOR UPDATE`, session.ID).Scan(&status)
	if errors.Is(err, pgx.ErrNoRows) {
		return errNotFound
	}
	if err != nil {
		return err
	}
	if delta.Practice != 0 || delta.Hint != 0 || delta.Solution != 0 {
		if err := bumpPracticeQuota(ctx, tx, p.pquota, session.UserID, day, limit, delta); err != nil {
			return err
		}
	}
	if focusEnds != nil {
		if _, err := tx.Exec(ctx, `INSERT INTO `+p.pfocus+` (user_id, ends_at) VALUES ($1, $2) ON CONFLICT (user_id) DO UPDATE SET ends_at = EXCLUDED.ends_at`, session.UserID, *focusEnds); err != nil {
			return err
		}
	}
	if crystal != "" {
		if _, err := tx.Exec(ctx, `UPDATE `+p.nodes+` SET crystal_state = $1 WHERE pack_id = $2 AND node_id = $3`, crystal, session.PackID, session.NodeID); err != nil {
			return err
		}
	}
	if err := upsertPracticeSession(ctx, tx, p.psessions, session); err != nil {
		return err
	}
	return insertPracticeIdem(ctx, tx, p.pidem, idem)
}

func upsertPracticeSession(ctx context.Context, tx pgx.Tx, table string, session practiceSession) error {
	if session.Hints == nil {
		session.Hints = map[string]string{}
	}
	if session.Solutions == nil {
		session.Solutions = map[string]string{}
	}
	payload, err := json.Marshal(session)
	if err != nil {
		return err
	}
	_, err = tx.Exec(ctx, `INSERT INTO `+table+` (session_id, user_id, pack_id, node_id, status, payload) VALUES ($1, $2, $3, $4, $5, $6::jsonb)
		ON CONFLICT (session_id) DO UPDATE SET status = EXCLUDED.status, payload = EXCLUDED.payload`,
		session.ID, session.UserID, session.PackID, session.NodeID, session.Status, string(payload))
	return mapWriteErr(err)
}

func bumpPracticeQuota(ctx context.Context, tx pgx.Tx, table, userID, day string, limit int, delta practiceQuota) error {
	var quota practiceQuota
	err := tx.QueryRow(ctx, `SELECT practice_used, hint_used, solution_used FROM `+table+` WHERE user_id = $1 AND day_key = $2 FOR UPDATE`, userID, day).Scan(&quota.Practice, &quota.Hint, &quota.Solution)
	if errors.Is(err, pgx.ErrNoRows) {
		quota = practiceQuota{}
		err = nil
	}
	if err != nil {
		return err
	}
	if delta.Practice > 0 && quota.Practice+delta.Practice > limit {
		return errQuota
	}
	if delta.Hint > 0 && quota.Hint+delta.Hint > limit {
		return errQuota
	}
	if delta.Solution > 0 && quota.Solution+delta.Solution > limit {
		return errQuota
	}
	quota.Practice += delta.Practice
	quota.Hint += delta.Hint
	quota.Solution += delta.Solution
	_, err = tx.Exec(ctx, `INSERT INTO `+table+` (user_id, day_key, practice_used, hint_used, solution_used) VALUES ($1, $2, $3, $4, $5)
		ON CONFLICT (user_id, day_key) DO UPDATE SET practice_used = EXCLUDED.practice_used, hint_used = EXCLUDED.hint_used, solution_used = EXCLUDED.solution_used`,
		userID, day, quota.Practice, quota.Hint, quota.Solution)
	return err
}

func (p *postgresStore) FindPracticeIdem(ctx context.Context, userID, op, key string, now time.Time) (*practiceIdem, error) {
	var hash []byte
	var status int
	var response []byte
	var expires time.Time
	err := p.pool.QueryRow(ctx, `SELECT body_hash, status_code, response, expires_at FROM `+p.pidem+` WHERE user_id = $1 AND op = $2 AND idem_key = $3`, userID, op, key).Scan(&hash, &status, &response, &expires)
	if errors.Is(err, pgx.ErrNoRows) {
		return nil, nil
	}
	if err != nil {
		return nil, err
	}
	if !expires.After(now) {
		_, _ = p.pool.Exec(ctx, `DELETE FROM `+p.pidem+` WHERE user_id = $1 AND op = $2 AND idem_key = $3`, userID, op, key)
		return nil, nil
	}
	if len(hash) != 32 {
		return nil, errors.New("idempotency hash")
	}
	row := &practiceIdem{Status: status, Body: response, Expires: expires, UserID: userID, Op: op, Key: key}
	copy(row.Hash[:], hash)
	return row, nil
}

func (p *postgresStore) SavePracticeIdem(ctx context.Context, userID, op, key string, row practiceIdem) error {
	row.UserID = userID
	row.Op = op
	row.Key = key
	_, err := p.pool.Exec(ctx, `INSERT INTO `+p.pidem+` (user_id, op, idem_key, body_hash, status_code, response, expires_at) VALUES ($1, $2, $3, $4, $5, $6::jsonb, $7)`,
		userID, op, key, row.Hash[:], row.Status, string(emptyJSON(row.Body)), row.Expires)
	return mapWriteErr(err)
}

func insertPracticeIdem(ctx context.Context, tx pgx.Tx, table string, row *practiceIdem) error {
	if row == nil {
		return nil
	}
	_, err := tx.Exec(ctx, `INSERT INTO `+table+` (user_id, op, idem_key, body_hash, status_code, response, expires_at) VALUES ($1, $2, $3, $4, $5, $6::jsonb, $7)`,
		row.UserID, row.Op, row.Key, row.Hash[:], row.Status, string(emptyJSON(row.Body)), row.Expires)
	return mapWriteErr(err)
}

func emptyJSON(body []byte) []byte {
	if len(body) == 0 {
		return []byte("{}")
	}
	return body
}

func (p *postgresStore) GetEconomyWallet(ctx context.Context, userID string) (*economyWallet, error) {
	row := p.pool.QueryRow(ctx, `SELECT payload FROM knowledge_economy_wallets WHERE user_id = $1`, userID)
	var payload []byte
	err := row.Scan(&payload)
	if err != nil {
		if errors.Is(err, pgx.ErrNoRows) {
			return nil, nil
		}
		return nil, err
	}
	var wallet economyWallet
	if err := json.Unmarshal(payload, &wallet); err != nil {
		return nil, err
	}
	return &wallet, nil
}

func (p *postgresStore) SaveEconomyWallet(ctx context.Context, wallet economyWallet) error {
	_, err := p.CommitEconomy(ctx, wallet, nil, nil, "", 0, practiceQuota{}, nil, "", nil)
	return err
}

func (p *postgresStore) CommitEconomy(ctx context.Context, wallet economyWallet, entries []ledgerEntry, session *practiceSession, day string, limit int, delta practiceQuota, focusEnds *time.Time, crystal string, idem *practiceIdem) (int, error) {
	tx, err := p.pool.Begin(ctx)
	if err != nil {
		return 0, err
	}
	defer func() { _ = tx.Rollback(ctx) }()
	var payload []byte
	err = tx.QueryRow(ctx, `SELECT payload FROM knowledge_economy_wallets WHERE user_id = $1 FOR UPDATE`, wallet.UserID).Scan(&payload)
	var stored *economyWallet
	if err == nil {
		var current economyWallet
		if uerr := json.Unmarshal(payload, &current); uerr != nil {
			return 0, uerr
		}
		stored = &current
	} else if !errors.Is(err, pgx.ErrNoRows) {
		return 0, err
	}
	bumped, err := prepareWalletWrite(stored, wallet)
	if err != nil {
		return 0, err
	}
	for _, entry := range entries {
		body, merr := json.Marshal(entry)
		if merr != nil {
			return 0, merr
		}
		tag, ierr := tx.Exec(ctx, `INSERT INTO knowledge_economy_ledger (entry_id, user_id, source, dedupe_key, payload) VALUES ($1,$2,$3,$4,$5::jsonb)
			ON CONFLICT (user_id, source, dedupe_key) DO NOTHING`, entry.EntryID, entry.UserID, entry.Source, entry.DedupeKey, string(body))
		if ierr != nil {
			return 0, ierr
		}
		if tag.RowsAffected() != 1 {
			return 0, errConflict
		}
	}
	body, err := json.Marshal(bumped)
	if err != nil {
		return 0, err
	}
	if stored == nil {
		if _, err := tx.Exec(ctx, `INSERT INTO knowledge_economy_wallets (user_id, payload) VALUES ($1, $2::jsonb)`, bumped.UserID, string(body)); err != nil {
			return 0, err
		}
	} else {
		tag, err := tx.Exec(ctx, `UPDATE knowledge_economy_wallets SET payload = $2::jsonb WHERE user_id = $1`, bumped.UserID, string(body))
		if err != nil {
			return 0, err
		}
		if tag.RowsAffected() != 1 {
			return 0, errConflict
		}
	}
	if session != nil {
		if err := p.savePracticeSessionTx(ctx, tx, *session, day, limit, delta, focusEnds, crystal, idem); err != nil {
			return 0, err
		}
	}
	if err := tx.Commit(ctx); err != nil {
		return 0, err
	}
	return bumped.Version, nil
}

func (p *postgresStore) FindLedgerByDedupe(ctx context.Context, userID, source, dedupeKey string) (*ledgerEntry, error) {
	row := p.pool.QueryRow(ctx, `SELECT payload FROM knowledge_economy_ledger WHERE user_id = $1 AND source = $2 AND dedupe_key = $3`, userID, source, dedupeKey)
	var payload []byte
	err := row.Scan(&payload)
	if err != nil {
		if errors.Is(err, pgx.ErrNoRows) {
			return nil, nil
		}
		return nil, err
	}
	var entry ledgerEntry
	if err := json.Unmarshal(payload, &entry); err != nil {
		return nil, err
	}
	return &entry, nil
}

func (p *postgresStore) SaveLedgerEntry(ctx context.Context, entry ledgerEntry) error {
	payload, err := json.Marshal(entry)
	if err != nil {
		return err
	}
	_, err = p.pool.Exec(ctx, `INSERT INTO knowledge_economy_ledger (entry_id, user_id, source, dedupe_key, payload) VALUES ($1,$2,$3,$4,$5::jsonb)
		ON CONFLICT (user_id, source, dedupe_key) DO NOTHING`, entry.EntryID, entry.UserID, entry.Source, entry.DedupeKey, string(payload))
	return err
}

func (p *postgresStore) DeletePracticeCards(ctx context.Context, packID string, cardIDs []string) error {
	if len(cardIDs) == 0 {
		return nil
	}
	_, err := p.pool.Exec(ctx, `DELETE FROM `+p.pcards+` WHERE pack_id = $1 AND card_id = ANY($2)`, packID, cardIDs)
	return err
}

func (p *postgresStore) GetPracticeRewardSetting(ctx context.Context, key string) ([]byte, bool, error) {
	row := p.pool.QueryRow(ctx, `SELECT setting_value FROM practice_reward_settings WHERE setting_key = $1`, key)
	var raw []byte
	err := row.Scan(&raw)
	if err != nil {
		if errors.Is(err, pgx.ErrNoRows) {
			return nil, false, nil
		}
		return nil, false, err
	}
	return raw, true, nil
}

func (p *postgresStore) UpsertPracticeRewardSetting(ctx context.Context, key string, value []byte) error {
	_, err := p.pool.Exec(ctx, `INSERT INTO practice_reward_settings (setting_key, setting_value, updated_at) VALUES ($1, $2::jsonb, now())
ON CONFLICT (setting_key) DO UPDATE SET setting_value = EXCLUDED.setting_value, updated_at = now()`, key, string(value))
	return err
}

