package knowledge

import (
	"context"
	"errors"
	"time"

	"github.com/jackc/pgx/v5"
)

type promptTemplate struct {
	ID        string    `json:"id"`
	Kind      string    `json:"kind"`
	Key       string    `json:"key"`
	Title     string    `json:"title"`
	Body      string    `json:"body"`
	UpdatedAt time.Time `json:"updatedAt"`
}

func (p *postgresStore) ListPromptTemplates(ctx context.Context) ([]promptTemplate, error) {
	rows, err := p.pool.Query(ctx, `SELECT template_id, kind, template_key, title, body, updated_at FROM `+p.prompts+` ORDER BY kind, template_key`)
	if err != nil {
		return nil, err
	}
	defer rows.Close()
	out := make([]promptTemplate, 0)
	for rows.Next() {
		var item promptTemplate
		if err := rows.Scan(&item.ID, &item.Kind, &item.Key, &item.Title, &item.Body, &item.UpdatedAt); err != nil {
			return nil, err
		}
		out = append(out, item)
	}
	return out, rows.Err()
}

func (p *postgresStore) UpsertPromptTemplate(ctx context.Context, item promptTemplate) error {
	if item.ID == "" || item.Kind == "" || item.Key == "" || item.Body == "" || item.Title == "" {
		return errNotFound
	}
	_, err := p.pool.Exec(ctx, `
INSERT INTO `+p.prompts+` (template_id, kind, template_key, title, body, updated_at)
VALUES ($1, $2, $3, $4, $5, now())
ON CONFLICT (template_id) DO UPDATE SET
  kind = EXCLUDED.kind,
  template_key = EXCLUDED.template_key,
  title = EXCLUDED.title,
  body = EXCLUDED.body,
  updated_at = now()`, item.ID, item.Kind, item.Key, item.Title, item.Body)
	return mapWriteErr(err)
}

func (p *postgresStore) FindPromptBody(ctx context.Context, kind, key string) (string, bool, error) {
	var body string
	err := p.pool.QueryRow(ctx, `SELECT body FROM `+p.prompts+` WHERE kind = $1 AND template_key = $2`, kind, key).Scan(&body)
	if errors.Is(err, pgx.ErrNoRows) {
		return "", false, nil
	}
	if err != nil {
		return "", false, err
	}
	return body, body != "", nil
}

func (m *memoryStore) ListPromptTemplates(_ context.Context) ([]promptTemplate, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	out := make([]promptTemplate, 0, len(m.prompts))
	for _, item := range m.prompts {
		out = append(out, item)
	}
	return out, nil
}

func (m *memoryStore) UpsertPromptTemplate(_ context.Context, item promptTemplate) error {
	if item.ID == "" || item.Kind == "" || item.Key == "" || item.Body == "" || item.Title == "" {
		return errNotFound
	}
	m.mu.Lock()
	defer m.mu.Unlock()
	if m.prompts == nil {
		m.prompts = map[string]promptTemplate{}
	}
	item.UpdatedAt = time.Now().UTC()
	m.prompts[item.ID] = item
	return nil
}

func (m *memoryStore) FindPromptBody(_ context.Context, kind, key string) (string, bool, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	for _, item := range m.prompts {
		if item.Kind == kind && item.Key == key {
			return item.Body, item.Body != "", nil
		}
	}
	return "", false, nil
}
