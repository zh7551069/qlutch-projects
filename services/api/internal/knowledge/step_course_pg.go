package knowledge

import (
	"context"
	"encoding/json"
	"errors"
	"time"

	"github.com/jackc/pgx/v5"
)

func emptyJSONArray() json.RawMessage { return json.RawMessage("[]") }
func emptyJSONObject() json.RawMessage { return json.RawMessage("{}") }

func (p *postgresStore) FindStepCourse(ctx context.Context, userID, packID, nodeID string) (*stepCourseRow, error) {
	row := stepCourseRow{}
	var deletedAt *time.Time
	err := p.pool.QueryRow(ctx, `
SELECT course_id, user_id, pack_id, node_id, course_title, content_json,
       COALESCE(ask_log_json, '[]'::jsonb),
       COALESCE(accent_color, ''),
       COALESCE(deleted_step_indexes, '[]'::jsonb),
       COALESCE(progress_json, '{}'::jsonb),
       COALESCE(answer_results_json, '{}'::jsonb),
       deleted_at, created_at, updated_at
FROM `+p.pcourses+` WHERE user_id = $1 AND pack_id = $2 AND node_id = $3`, userID, packID, nodeID).
		Scan(&row.ID, &row.UserID, &row.PackID, &row.NodeID, &row.CourseTitle, &row.ContentJSON,
			&row.AskLogJSON, &row.AccentColor, &row.DeletedStepIndexes, &row.ProgressJSON, &row.AnswerResultsJSON,
			&deletedAt, &row.CreatedAt, &row.UpdatedAt)
	if err != nil {
		if errors.Is(err, pgx.ErrNoRows) {
			return nil, nil
		}
		return nil, err
	}
	row.DeletedAt = deletedAt
	return &row, nil
}

func (p *postgresStore) FindStepCourseByID(ctx context.Context, courseID string) (*stepCourseRow, error) {
	row := stepCourseRow{}
	var deletedAt *time.Time
	err := p.pool.QueryRow(ctx, `
SELECT course_id, user_id, pack_id, node_id, course_title, content_json,
       COALESCE(ask_log_json, '[]'::jsonb),
       COALESCE(accent_color, ''),
       COALESCE(deleted_step_indexes, '[]'::jsonb),
       COALESCE(progress_json, '{}'::jsonb),
       COALESCE(answer_results_json, '{}'::jsonb),
       deleted_at, created_at, updated_at
FROM `+p.pcourses+` WHERE course_id = $1`, courseID).
		Scan(&row.ID, &row.UserID, &row.PackID, &row.NodeID, &row.CourseTitle, &row.ContentJSON,
			&row.AskLogJSON, &row.AccentColor, &row.DeletedStepIndexes, &row.ProgressJSON, &row.AnswerResultsJSON,
			&deletedAt, &row.CreatedAt, &row.UpdatedAt)
	if err != nil {
		if errors.Is(err, pgx.ErrNoRows) {
			return nil, nil
		}
		return nil, err
	}
	row.DeletedAt = deletedAt
	return &row, nil
}

func (p *postgresStore) UpsertStepCourse(ctx context.Context, row stepCourseRow) error {
	ask := row.AskLogJSON
	if len(ask) == 0 {
		ask = emptyJSONArray()
	}
	deleted := row.DeletedStepIndexes
	if len(deleted) == 0 {
		deleted = emptyJSONArray()
	}
	progress := row.ProgressJSON
	if len(progress) == 0 {
		progress = emptyJSONObject()
	}
	answers := row.AnswerResultsJSON
	if len(answers) == 0 {
		answers = emptyJSONObject()
	}
	_, err := p.pool.Exec(ctx, `
INSERT INTO `+p.pcourses+`
(course_id, user_id, pack_id, node_id, course_title, content_json, ask_log_json,
 accent_color, deleted_step_indexes, progress_json, answer_results_json, deleted_at, created_at, updated_at)
VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13,$14)
ON CONFLICT (user_id, pack_id, node_id) DO UPDATE SET
  course_id = EXCLUDED.course_id,
  course_title = EXCLUDED.course_title,
  content_json = EXCLUDED.content_json,
  ask_log_json = EXCLUDED.ask_log_json,
  accent_color = EXCLUDED.accent_color,
  deleted_step_indexes = EXCLUDED.deleted_step_indexes,
  progress_json = EXCLUDED.progress_json,
  answer_results_json = EXCLUDED.answer_results_json,
  deleted_at = EXCLUDED.deleted_at,
  updated_at = EXCLUDED.updated_at
`, row.ID, row.UserID, row.PackID, row.NodeID, row.CourseTitle, []byte(row.ContentJSON), []byte(ask),
		row.AccentColor, []byte(deleted), []byte(progress), []byte(answers), row.DeletedAt, row.CreatedAt, row.UpdatedAt)
	return err
}

func (p *postgresStore) UpdateStepCourseAskLog(ctx context.Context, courseID string, askLog json.RawMessage, updatedAt time.Time) error {
	_, err := p.pool.Exec(ctx, `UPDATE `+p.pcourses+` SET ask_log_json = $2, updated_at = $3 WHERE course_id = $1`,
		courseID, []byte(askLog), updatedAt)
	return err
}

func (p *postgresStore) UpdateStepCourseMeta(ctx context.Context, courseID string, accent string, deletedSteps, progress, answers json.RawMessage, deletedAt *time.Time, updatedAt time.Time) error {
	if len(deletedSteps) == 0 {
		deletedSteps = emptyJSONArray()
	}
	if len(progress) == 0 {
		progress = emptyJSONObject()
	}
	if len(answers) == 0 {
		answers = emptyJSONObject()
	}
	_, err := p.pool.Exec(ctx, `UPDATE `+p.pcourses+` SET
  accent_color = $2,
  deleted_step_indexes = $3,
  progress_json = $4,
  answer_results_json = $5,
  deleted_at = $6,
  updated_at = $7
WHERE course_id = $1`, courseID, accent, []byte(deletedSteps), []byte(progress), []byte(answers), deletedAt, updatedAt)
	return err
}

func (p *postgresStore) SoftDeleteStepCourse(ctx context.Context, courseID string, deletedAt, updatedAt time.Time) error {
	_, err := p.pool.Exec(ctx, `UPDATE `+p.pcourses+` SET deleted_at = $2, updated_at = $3,
  content_json = '{}'::jsonb, ask_log_json = '[]'::jsonb,
  deleted_step_indexes = '[]'::jsonb, progress_json = '{}'::jsonb, answer_results_json = '{}'::jsonb
WHERE course_id = $1`, courseID, deletedAt, updatedAt)
	return err
}

func (p *postgresStore) ListStepCoursesByUser(ctx context.Context, userID string) ([]stepCourseRow, error) {
	rows, err := p.pool.Query(ctx, `SELECT course_id, user_id, pack_id, node_id, course_title, content_json,
		COALESCE(ask_log_json, '[]'::jsonb), COALESCE(accent_color, ''),
		COALESCE(deleted_step_indexes, '[]'::jsonb),
		COALESCE(progress_json, '{}'::jsonb),
		COALESCE(answer_results_json, '{}'::jsonb),
		deleted_at, created_at, updated_at
	FROM `+p.pcourses+` WHERE user_id = $1 AND deleted_at IS NULL ORDER BY created_at DESC, course_id DESC`, userID)
	if err != nil {
		return nil, err
	}
	defer rows.Close()
	out := make([]stepCourseRow, 0)
	for rows.Next() {
		var row stepCourseRow
		var deletedAt *time.Time
		if err := rows.Scan(&row.ID, &row.UserID, &row.PackID, &row.NodeID, &row.CourseTitle, &row.ContentJSON,
			&row.AskLogJSON, &row.AccentColor, &row.DeletedStepIndexes, &row.ProgressJSON, &row.AnswerResultsJSON,
			&deletedAt, &row.CreatedAt, &row.UpdatedAt); err != nil {
			return nil, err
		}
		row.DeletedAt = deletedAt
		out = append(out, row)
	}
	return out, rows.Err()
}
