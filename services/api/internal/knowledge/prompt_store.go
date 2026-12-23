package knowledge

import (
	"context"
	"errors"
	"fmt"
	"time"

	"github.com/jackc/pgx/v5"
)

const (
	bodySourceLegacy  = "legacy"
	bodySourceManaged = "managed"
)

type promptTemplate struct {
	ID         string    `json:"id"`
	Kind       string    `json:"kind"`
	Key        string    `json:"key"`
	Title      string    `json:"title"`
	Body       string    `json:"body"`
	BodySource string    `json:"bodySource"`
	UpdatedAt  time.Time `json:"updatedAt"`
}

type promptTemplateVersion struct {
	VersionID               string    `json:"versionId"`
	TemplateID              string    `json:"templateId"`
	VersionNo               int       `json:"versionNo"`
	Title                   string    `json:"title"`
	Body                    string    `json:"body"`
	Source                  string    `json:"source"`
	RolledBackFromVersionNo *int      `json:"rolledBackFromVersionNo,omitempty"`
	CreatedAt               time.Time `json:"createdAt"`
}

func (p *postgresStore) ListPromptTemplates(ctx context.Context) ([]promptTemplate, error) {
	rows, err := p.pool.Query(ctx, `SELECT template_id, kind, template_key, title, body, COALESCE(NULLIF(body_source, ''), 'legacy'), updated_at FROM `+p.prompts+` ORDER BY kind, template_key`)
	if err != nil {
		return nil, err
	}
	defer rows.Close()
	out := make([]promptTemplate, 0)
	for rows.Next() {
		var item promptTemplate
		if err := rows.Scan(&item.ID, &item.Kind, &item.Key, &item.Title, &item.Body, &item.BodySource, &item.UpdatedAt); err != nil {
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
	if item.BodySource == "" {
		item.BodySource = bodySourceLegacy
	}
	_, err := p.pool.Exec(ctx, `
INSERT INTO `+p.prompts+` (template_id, kind, template_key, title, body, body_source, updated_at)
VALUES ($1, $2, $3, $4, $5, $6, now())
ON CONFLICT (template_id) DO UPDATE SET
  kind = EXCLUDED.kind,
  template_key = EXCLUDED.template_key,
  title = EXCLUDED.title,
  body = EXCLUDED.body,
  body_source = EXCLUDED.body_source,
  updated_at = now()`, item.ID, item.Kind, item.Key, item.Title, item.Body, item.BodySource)
	return mapWriteErr(err)
}

func (p *postgresStore) FindPromptBody(ctx context.Context, kind, key string) (string, bool, error) {
	item, ok, err := p.FindPromptTemplate(ctx, kind, key)
	if err != nil || !ok {
		return "", false, err
	}
	return item.Body, item.Body != "", nil
}

func (p *postgresStore) FindPromptTemplate(ctx context.Context, kind, key string) (promptTemplate, bool, error) {
	var item promptTemplate
	err := p.pool.QueryRow(ctx, `SELECT template_id, kind, template_key, title, body, COALESCE(NULLIF(body_source, ''), 'legacy'), updated_at FROM `+p.prompts+` WHERE kind = $1 AND template_key = $2`, kind, key).
		Scan(&item.ID, &item.Kind, &item.Key, &item.Title, &item.Body, &item.BodySource, &item.UpdatedAt)
	if errors.Is(err, pgx.ErrNoRows) {
		return promptTemplate{}, false, nil
	}
	if err != nil {
		return promptTemplate{}, false, err
	}
	return item, true, nil
}

func (p *postgresStore) GetPromptTemplate(ctx context.Context, id string) (promptTemplate, bool, error) {
	var item promptTemplate
	err := p.pool.QueryRow(ctx, `SELECT template_id, kind, template_key, title, body, COALESCE(NULLIF(body_source, ''), 'legacy'), updated_at FROM `+p.prompts+` WHERE template_id = $1`, id).
		Scan(&item.ID, &item.Kind, &item.Key, &item.Title, &item.Body, &item.BodySource, &item.UpdatedAt)
	if errors.Is(err, pgx.ErrNoRows) {
		return promptTemplate{}, false, nil
	}
	if err != nil {
		return promptTemplate{}, false, err
	}
	return item, true, nil
}

func (p *postgresStore) NextPromptVersionNo(ctx context.Context, templateID string) (int, error) {
	var n int
	err := p.pool.QueryRow(ctx, `SELECT COALESCE(MAX(version_no), 0) FROM `+p.promptVers+` WHERE template_id = $1`, templateID).Scan(&n)
	if err != nil {
		return 0, err
	}
	return n + 1, nil
}

func (p *postgresStore) InsertPromptVersion(ctx context.Context, ver promptTemplateVersion) error {
	if ver.VersionID == "" || ver.TemplateID == "" || ver.VersionNo <= 0 || ver.Title == "" || ver.Body == "" || ver.Source == "" {
		return errNotFound
	}
	_, err := p.pool.Exec(ctx, `
INSERT INTO `+p.promptVers+` (version_id, template_id, version_no, title, body, source, rolled_back_from_version_no, created_at)
VALUES ($1, $2, $3, $4, $5, $6, $7, now())`,
		ver.VersionID, ver.TemplateID, ver.VersionNo, ver.Title, ver.Body, ver.Source, ver.RolledBackFromVersionNo)
	return mapWriteErr(err)
}

func (p *postgresStore) ListPromptVersions(ctx context.Context, templateID string) ([]promptTemplateVersion, error) {
	rows, err := p.pool.Query(ctx, `
SELECT version_id, template_id, version_no, title, body, source, rolled_back_from_version_no, created_at
FROM `+p.promptVers+` WHERE template_id = $1 ORDER BY version_no DESC`, templateID)
	if err != nil {
		return nil, err
	}
	defer rows.Close()
	out := make([]promptTemplateVersion, 0)
	for rows.Next() {
		var ver promptTemplateVersion
		if err := rows.Scan(&ver.VersionID, &ver.TemplateID, &ver.VersionNo, &ver.Title, &ver.Body, &ver.Source, &ver.RolledBackFromVersionNo, &ver.CreatedAt); err != nil {
			return nil, err
		}
		out = append(out, ver)
	}
	return out, rows.Err()
}

func (p *postgresStore) GetPromptVersion(ctx context.Context, templateID string, versionNo int) (promptTemplateVersion, bool, error) {
	var ver promptTemplateVersion
	err := p.pool.QueryRow(ctx, `
SELECT version_id, template_id, version_no, title, body, source, rolled_back_from_version_no, created_at
FROM `+p.promptVers+` WHERE template_id = $1 AND version_no = $2`, templateID, versionNo).
		Scan(&ver.VersionID, &ver.TemplateID, &ver.VersionNo, &ver.Title, &ver.Body, &ver.Source, &ver.RolledBackFromVersionNo, &ver.CreatedAt)
	if errors.Is(err, pgx.ErrNoRows) {
		return promptTemplateVersion{}, false, nil
	}
	if err != nil {
		return promptTemplateVersion{}, false, err
	}
	return ver, true, nil
}

func (p *postgresStore) SyncPromptNaturalTitles(ctx context.Context) error {
	rows, err := p.ListPromptTemplates(ctx)
	if err != nil {
		return err
	}
	for _, item := range rows {
		want := DesiredSeedTitle(item.Kind, item.Key)
		if item.Title == want {
			continue
		}
		if shouldAutoRenameTitle(item) {
			if _, err := p.pool.Exec(ctx, `UPDATE `+p.prompts+` SET title = $1 WHERE template_id = $2`, want, item.ID); err != nil {
				return err
			}
		}
	}
	return nil
}

func shouldAutoRenameTitle(item promptTemplate) bool {
	switch item.Title {
	case item.Key + " 场景模板", item.Key, "记忆模式", "笔记", "逐步讲解", "模板 " + item.Key:
		return true
	default:
		return false
	}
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
	if item.BodySource == "" {
		item.BodySource = bodySourceLegacy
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
	item, ok, err := m.FindPromptTemplate(context.Background(), kind, key)
	if err != nil || !ok {
		return "", false, err
	}
	return item.Body, item.Body != "", nil
}

func (m *memoryStore) FindPromptTemplate(_ context.Context, kind, key string) (promptTemplate, bool, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	for _, item := range m.prompts {
		if item.Kind == kind && item.Key == key {
			return item, true, nil
		}
	}
	return promptTemplate{}, false, nil
}

func (m *memoryStore) GetPromptTemplate(_ context.Context, id string) (promptTemplate, bool, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	item, ok := m.prompts[id]
	if !ok {
		return promptTemplate{}, false, nil
	}
	return item, true, nil
}

func (m *memoryStore) NextPromptVersionNo(_ context.Context, templateID string) (int, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	max := 0
	for _, ver := range m.promptVers {
		if ver.TemplateID == templateID && ver.VersionNo > max {
			max = ver.VersionNo
		}
	}
	return max + 1, nil
}

func (m *memoryStore) InsertPromptVersion(_ context.Context, ver promptTemplateVersion) error {
	if ver.VersionID == "" || ver.TemplateID == "" || ver.VersionNo <= 0 || ver.Title == "" || ver.Body == "" || ver.Source == "" {
		return errNotFound
	}
	m.mu.Lock()
	defer m.mu.Unlock()
	if m.promptVers == nil {
		m.promptVers = map[string]promptTemplateVersion{}
	}
	ver.CreatedAt = time.Now().UTC()
	m.promptVers[ver.VersionID] = ver
	return nil
}

func (m *memoryStore) ListPromptVersions(_ context.Context, templateID string) ([]promptTemplateVersion, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	out := make([]promptTemplateVersion, 0)
	for _, ver := range m.promptVers {
		if ver.TemplateID == templateID {
			out = append(out, ver)
		}
	}
	for i := 0; i < len(out); i++ {
		for j := i + 1; j < len(out); j++ {
			if out[j].VersionNo > out[i].VersionNo {
				out[i], out[j] = out[j], out[i]
			}
		}
	}
	return out, nil
}

func (m *memoryStore) GetPromptVersion(_ context.Context, templateID string, versionNo int) (promptTemplateVersion, bool, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	for _, ver := range m.promptVers {
		if ver.TemplateID == templateID && ver.VersionNo == versionNo {
			return ver, true, nil
		}
	}
	return promptTemplateVersion{}, false, nil
}

func (m *memoryStore) SyncPromptNaturalTitles(_ context.Context) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	for id, item := range m.prompts {
		want := DesiredSeedTitle(item.Kind, item.Key)
		if shouldAutoRenameTitle(item) && item.Title != want {
			item.Title = want
			m.prompts[id] = item
		}
	}
	return nil
}

func newPromptVersionID(templateID string, versionNo int) string {
	return fmt.Sprintf("%s-v%d", templateID, versionNo)
}

func (m *memoryStore) GetPracticeRewardSetting(_ context.Context, key string) ([]byte, bool, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	if m.rewardSettings == nil {
		return nil, false, nil
	}
	v, ok := m.rewardSettings[key]
	if !ok {
		return nil, false, nil
	}
	out := append([]byte(nil), v...)
	return out, true, nil
}

func (m *memoryStore) UpsertPracticeRewardSetting(_ context.Context, key string, value []byte) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	if m.rewardSettings == nil {
		m.rewardSettings = map[string][]byte{}
	}
	m.rewardSettings[key] = append([]byte(nil), value...)
	return nil
}

