package knowledge

import (
	"context"
	"encoding/json"
	"errors"
	"time"

	"github.com/jackc/pgx/v5"
)

func (p *postgresStore) FindStepCourse(ctx context.Context, userID, packID, nodeID string) (*stepCourseRow, error) {
	row := stepCourseRow{}
	err := p.pool.QueryRow(ctx, `
SELECT course_id, user_id, pack_id, node_id, course_title, content_json, COALESCE(ask_log_json, '[]'::jsonb), created_at, updated_at
FROM `+p.pcourses+` WHERE user_id = $1 AND pack_id = $2 AND node_id = $3`, userID, packID, nodeID).
		Scan(&row.ID, &row.UserID, &row.PackID, &row.NodeID, &row.CourseTitle, &row.ContentJSON, &row.AskLogJSON, &row.CreatedAt, &row.UpdatedAt)
	if err != nil {
		if errors.Is(err, pgx.ErrNoRows) {
			return nil, nil
		}
		return nil, err
	}
	return &row, nil
}

func (p *postgresStore) UpsertStepCourse(ctx context.Context, row stepCourseRow) error {
	ask := row.AskLogJSON
	if len(ask) == 0 {
		ask = json.RawMessage("[]")
	}
	_, err := p.pool.Exec(ctx, `
INSERT INTO `+p.pcourses+`
(course_id, user_id, pack_id, node_id, course_title, content_json, ask_log_json, created_at, updated_at)
VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9)
ON CONFLICT (user_id, pack_id, node_id) DO UPDATE SET
  course_id = EXCLUDED.course_id,
  course_title = EXCLUDED.course_title,
  content_json = EXCLUDED.content_json,
  ask_log_json = EXCLUDED.ask_log_json,
  updated_at = EXCLUDED.updated_at
`, row.ID, row.UserID, row.PackID, row.NodeID, row.CourseTitle, []byte(row.ContentJSON), []byte(ask), row.CreatedAt, row.UpdatedAt)
	return err
}

func (p *postgresStore) UpdateStepCourseAskLog(ctx context.Context, courseID string, askLog json.RawMessage, updatedAt time.Time) error {
	_, err := p.pool.Exec(ctx, `UPDATE `+p.pcourses+` SET ask_log_json = $2, updated_at = $3 WHERE course_id = $1`,
		courseID, []byte(askLog), updatedAt)
	return err
}
