package knowledge

import (
	"context"
	"errors"

	"encoding/json"
	"github.com/jackc/pgx/v5"
	"strings"
	"time"
)

type libraryStore interface {
	SetPackParent(ctx context.Context, packID, parentID string) error
	PackParent(ctx context.Context, packID string) (string, error)
	ListSubdecks(ctx context.Context, userID, parentID string) ([]pack, error)
	StarCard(ctx context.Context, userID, packID, cardID string) error
	UnstarCard(ctx context.Context, userID, packID, cardID string) error
	ListStarredCards(ctx context.Context, userID, packID string) ([]practiceCard, error)
	FindPracticeCard(ctx context.Context, packID, cardID string) (*practiceCard, error)
	UpdatePracticeCard(ctx context.Context, card practiceCard) error
	MovePracticeCards(ctx context.Context, packID, targetPackID string, cardIDs []string) error
	DeleteStarsForCards(ctx context.Context, packID string, cardIDs []string) error
	SaveMaterialText(ctx context.Context, materialID, body string) error
	LoadMaterialText(ctx context.Context, materialID string) (string, bool, error)
	DeleteMaterial(ctx context.Context, materialID string) error
	UpdateMaterialSize(ctx context.Context, materialID string, size int64) error
	SaveImportSettings(ctx context.Context, jobID string, target *int, instruction string, keep bool) error
	LoadImportSettings(ctx context.Context, jobID string) (target *int, instruction string, keep bool, found bool, err error)
	TrimPrefetch(ctx context.Context, jobID string, keep int) error
	ListUserPacks(ctx context.Context, userID string) ([]pack, error)
	AppendThinking(ctx context.Context, jobID, step string) error
	SaveThinking(ctx context.Context, jobID string, steps []string) error
	LoadThinking(ctx context.Context, jobID string) ([]string, error)
	CountPackCards(ctx context.Context, packID string) (int, error)
}

func (m *memoryStore) libraryInit() {
	if m.parents == nil {
		m.parents = map[string]string{}
	}
	if m.stars == nil {
		m.stars = map[string]starRow{}
	}
	if m.noteTexts == nil {
		m.noteTexts = map[string]string{}
	}
	if m.thinking == nil {
		m.thinking = map[string][]string{}
	}
	if m.importSettings == nil {
		m.importSettings = map[string]importSetting{}
	}
}

type starRow struct {
	UserID string
	PackID string
	CardID string
}

type importSetting struct {
	Target      *int
	Instruction string
	Keep        bool
}

func (m *memoryStore) SetPackParent(_ context.Context, packID, parentID string) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.libraryInit()
	m.parents[packID] = parentID
	return nil
}

func (m *memoryStore) PackParent(_ context.Context, packID string) (string, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.libraryInit()
	return m.parents[packID], nil
}

func (m *memoryStore) ListSubdecks(_ context.Context, userID, parentID string) ([]pack, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.libraryInit()
	out := make([]pack, 0)
	for id, parent := range m.parents {
		if parent != parentID {
			continue
		}
		item := m.packs[id]
		if item == nil || item.UserID != userID {
			continue
		}
		out = append(out, *clonePack(item))
	}
	return out, nil
}

func starKey(userID, cardID string) string { return userID + "\x00" + cardID }

func (m *memoryStore) StarCard(_ context.Context, userID, packID, cardID string) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.libraryInit()
	m.stars[starKey(userID, cardID)] = starRow{UserID: userID, PackID: packID, CardID: cardID}
	return nil
}

func (m *memoryStore) UnstarCard(_ context.Context, userID, packID, cardID string) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.libraryInit()
	delete(m.stars, starKey(userID, cardID))
	return nil
}

func (m *memoryStore) ListStarredCards(_ context.Context, userID, packID string) ([]practiceCard, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.libraryInit()
	out := make([]practiceCard, 0)
	for _, star := range m.stars {
		if star.UserID != userID || star.PackID != packID {
			continue
		}
		for _, card := range m.pcards {
			if card.ID == star.CardID && card.PackID == packID {
				out = append(out, card)
			}
		}
	}
	return out, nil
}

func (m *memoryStore) FindPracticeCard(_ context.Context, packID, cardID string) (*practiceCard, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	for i := range m.pcards {
		if m.pcards[i].PackID == packID && m.pcards[i].ID == cardID {
			copied := m.pcards[i]
			return &copied, nil
		}
	}
	return nil, nil
}

func (m *memoryStore) UpdatePracticeCard(_ context.Context, card practiceCard) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	for i := range m.pcards {
		if m.pcards[i].PackID == card.PackID && m.pcards[i].ID == card.ID {
			m.pcards[i].Type = card.Type
			m.pcards[i].Stem = card.Stem
			m.pcards[i].Options = card.Options
			m.pcards[i].CorrectIDs = card.CorrectIDs
			m.pcards[i].Title = card.Title
			return nil
		}
	}
	return errNotFound
}

func (m *memoryStore) MovePracticeCards(_ context.Context, packID, targetPackID string, cardIDs []string) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	want := map[string]bool{}
	for _, id := range cardIDs {
		want[id] = true
	}
	for i := range m.pcards {
		if m.pcards[i].PackID == packID && want[m.pcards[i].ID] {
			m.pcards[i].PackID = targetPackID
		}
	}
	m.libraryInit()
	for key, star := range m.stars {
		if star.PackID == packID && want[star.CardID] {
			star.PackID = targetPackID
			m.stars[key] = star
		}
	}
	return nil
}

func (m *memoryStore) DeleteStarsForCards(_ context.Context, packID string, cardIDs []string) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.libraryInit()
	want := map[string]bool{}
	for _, id := range cardIDs {
		want[id] = true
	}
	for key, star := range m.stars {
		if star.PackID == packID && want[star.CardID] {
			delete(m.stars, key)
		}
	}
	return nil
}

func (m *memoryStore) SaveMaterialText(_ context.Context, materialID, body string) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.libraryInit()
	m.noteTexts[materialID] = body
	return nil
}

func (m *memoryStore) LoadMaterialText(_ context.Context, materialID string) (string, bool, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.libraryInit()
	body, ok := m.noteTexts[materialID]
	return body, ok, nil
}

func (m *memoryStore) DeleteMaterial(_ context.Context, materialID string) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	for id, item := range m.jobs {
		if item.MaterialID == materialID {
			delete(m.jobs, id)
		}
	}
	delete(m.materials, materialID)
	m.libraryInit()
	delete(m.noteTexts, materialID)
	return nil
}

func (m *memoryStore) UpdateMaterialSize(_ context.Context, materialID string, size int64) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	if item := m.materials[materialID]; item != nil {
		item.ByteSize = size
	}
	return nil
}

func (m *memoryStore) SaveImportSettings(_ context.Context, jobID string, target *int, instruction string, keep bool) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.libraryInit()
	m.importSettings[jobID] = importSetting{Target: target, Instruction: instruction, Keep: keep}
	return nil
}

func (m *memoryStore) AppendThinking(_ context.Context, jobID, step string) error {
	step = strings.TrimSpace(step)
	if step == "" {
		return nil
	}
	m.mu.Lock()
	defer m.mu.Unlock()
	m.libraryInit()
	steps := m.thinking[jobID]
	if len(steps) == 0 || steps[len(steps)-1] != step {
		m.thinking[jobID] = append(steps, step)
	}
	return nil
}

func (m *memoryStore) SaveThinking(_ context.Context, jobID string, steps []string) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.libraryInit()
	clean := make([]string, 0, len(steps))
	for _, step := range steps {
		step = strings.TrimSpace(step)
		if step != "" {
			clean = append(clean, step)
		}
	}
	m.thinking[jobID] = clean
	return nil
}

func (m *memoryStore) LoadThinking(_ context.Context, jobID string) ([]string, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.libraryInit()
	return append([]string(nil), m.thinking[jobID]...), nil
}

func (m *memoryStore) CountPackCards(_ context.Context, packID string) (int, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	n := 0
	for _, card := range m.pcards {
		if card.PackID == packID {
			n++
		}
	}
	return n, nil
}

func (p *postgresStore) table(name string) string {
	prefix := strings.TrimSuffix(p.packs, ".knowledge_packs")
	return prefix + "." + name
}

func (p *postgresStore) SetPackParent(ctx context.Context, packID, parentID string) error {
	_, err := p.pool.Exec(ctx, `UPDATE `+p.packs+` SET parent_pack_id = $2 WHERE pack_id = $1`, packID, parentID)
	return err
}

func (p *postgresStore) PackParent(ctx context.Context, packID string) (string, error) {
	var parent string
	err := p.pool.QueryRow(ctx, `SELECT COALESCE(parent_pack_id, '') FROM `+p.packs+` WHERE pack_id = $1`, packID).Scan(&parent)
	return parent, err
}

func (p *postgresStore) ListSubdecks(ctx context.Context, userID, parentID string) ([]pack, error) {
	rows, err := p.pool.Query(ctx, `SELECT pack_id, user_id, COALESCE(title, ''), created_at FROM `+p.packs+` WHERE user_id = $1 AND parent_pack_id = $2 ORDER BY created_at, pack_id`, userID, parentID)
	if err != nil {
		return nil, err
	}
	defer rows.Close()
	out := make([]pack, 0)
	for rows.Next() {
		var item pack
		if err := rows.Scan(&item.ID, &item.UserID, &item.Title, &item.CreatedAt); err != nil {
			return nil, err
		}
		out = append(out, item)
	}
	return out, rows.Err()
}

func (p *postgresStore) StarCard(ctx context.Context, userID, packID, cardID string) error {
	_, err := p.pool.Exec(ctx, `INSERT INTO `+p.table("knowledge_practice_card_stars")+` (user_id, pack_id, card_id) VALUES ($1, $2, $3) ON CONFLICT (user_id, card_id) DO UPDATE SET pack_id = EXCLUDED.pack_id`, userID, packID, cardID)
	return err
}

func (p *postgresStore) UnstarCard(ctx context.Context, userID, packID, cardID string) error {
	_, err := p.pool.Exec(ctx, `DELETE FROM `+p.table("knowledge_practice_card_stars")+` WHERE user_id = $1 AND pack_id = $2 AND card_id = $3`, userID, packID, cardID)
	return err
}

func (p *postgresStore) ListStarredCards(ctx context.Context, userID, packID string) ([]practiceCard, error) {
	rows, err := p.pool.Query(ctx, `SELECT c.card_id, c.pack_id, c.node_id, c.position, c.card_type, c.type_label, c.stem, c.options, c.correct_option_ids, COALESCE(c.explanation, '')
FROM `+p.pcards+` c JOIN `+p.table("knowledge_practice_card_stars")+` s ON s.card_id = c.card_id AND s.pack_id = c.pack_id
WHERE s.user_id = $1 AND s.pack_id = $2 ORDER BY s.created_at, c.card_id`, userID, packID)
	if err != nil {
		return nil, err
	}
	defer rows.Close()
	out := make([]practiceCard, 0)
	for rows.Next() {
		var card practiceCard
		var options, correct []byte
		if err := rows.Scan(&card.ID, &card.PackID, &card.NodeID, &card.Position, &card.Type, &card.TypeLabel, &card.Stem, &options, &correct, &card.Explanation); err != nil {
			return nil, err
		}
		_ = json.Unmarshal(options, &card.Options)
		_ = json.Unmarshal(correct, &card.CorrectIDs)
		card.Title = card.Stem
		out = append(out, card)
	}
	return out, rows.Err()
}

func (p *postgresStore) FindPracticeCard(ctx context.Context, packID, cardID string) (*practiceCard, error) {
	row := p.pool.QueryRow(ctx, `SELECT card_id, pack_id, node_id, position, card_type, type_label, stem, options, correct_option_ids, COALESCE(explanation, '') FROM `+p.pcards+` WHERE pack_id = $1 AND card_id = $2`, packID, cardID)
	var card practiceCard
	var options, correct []byte
	if err := row.Scan(&card.ID, &card.PackID, &card.NodeID, &card.Position, &card.Type, &card.TypeLabel, &card.Stem, &options, &correct, &card.Explanation); err != nil {
		return nil, nil
	}
	_ = json.Unmarshal(options, &card.Options)
	_ = json.Unmarshal(correct, &card.CorrectIDs)
	card.Title = card.Stem
	return &card, nil
}

func (p *postgresStore) UpdatePracticeCard(ctx context.Context, card practiceCard) error {
	options, err := json.Marshal(card.Options)
	if err != nil {
		return err
	}
	correct, err := json.Marshal(card.CorrectIDs)
	if err != nil {
		return err
	}
	tag, err := p.pool.Exec(ctx, `UPDATE `+p.pcards+` SET card_type = $3, stem = $4, options = $5::jsonb, correct_option_ids = $6::jsonb WHERE pack_id = $1 AND card_id = $2`, card.PackID, card.ID, card.Type, card.Stem, string(options), string(correct))
	if err != nil {
		return err
	}
	if tag.RowsAffected() == 0 {
		return errNotFound
	}
	return nil
}

func (p *postgresStore) MovePracticeCards(ctx context.Context, packID, targetPackID string, cardIDs []string) error {
	if len(cardIDs) == 0 {
		return nil
	}
	_, err := p.pool.Exec(ctx, `UPDATE `+p.pcards+` SET pack_id = $3 WHERE pack_id = $1 AND card_id = ANY($2)`, packID, cardIDs, targetPackID)
	if err != nil {
		return err
	}
	_, err = p.pool.Exec(ctx, `UPDATE `+p.table("knowledge_practice_card_stars")+` SET pack_id = $3 WHERE pack_id = $1 AND card_id = ANY($2)`, packID, cardIDs, targetPackID)
	return err
}

func (p *postgresStore) DeleteStarsForCards(ctx context.Context, packID string, cardIDs []string) error {
	if len(cardIDs) == 0 {
		return nil
	}
	_, err := p.pool.Exec(ctx, `DELETE FROM `+p.table("knowledge_practice_card_stars")+` WHERE pack_id = $1 AND card_id = ANY($2)`, packID, cardIDs)
	return err
}

func (p *postgresStore) SaveMaterialText(ctx context.Context, materialID, body string) error {
	_, err := p.pool.Exec(ctx, `INSERT INTO `+p.table("knowledge_material_texts")+` (material_id, body, updated_at) VALUES ($1, $2, now()) ON CONFLICT (material_id) DO UPDATE SET body = EXCLUDED.body, updated_at = now()`, materialID, body)
	return err
}

func (p *postgresStore) LoadMaterialText(ctx context.Context, materialID string) (string, bool, error) {
	var body string
	err := p.pool.QueryRow(ctx, `SELECT body FROM `+p.table("knowledge_material_texts")+` WHERE material_id = $1`, materialID).Scan(&body)
	if err != nil {
		return "", false, nil
	}
	return body, true, nil
}

func (p *postgresStore) DeleteMaterial(ctx context.Context, materialID string) error {
	if _, err := p.pool.Exec(ctx, `DELETE FROM `+p.jobs+` WHERE material_id = $1`, materialID); err != nil {
		return err
	}
	if _, err := p.pool.Exec(ctx, `DELETE FROM `+p.table("knowledge_material_texts")+` WHERE material_id = $1`, materialID); err != nil {
		return err
	}
	_, err := p.pool.Exec(ctx, `DELETE FROM `+p.materials+` WHERE material_id = $1`, materialID)
	return err
}

func (p *postgresStore) UpdateMaterialSize(ctx context.Context, materialID string, size int64) error {
	_, err := p.pool.Exec(ctx, `UPDATE `+p.materials+` SET byte_size = $2 WHERE material_id = $1`, materialID, size)
	return err
}

func (p *postgresStore) SaveImportSettings(ctx context.Context, jobID string, target *int, instruction string, keep bool) error {
	_, err := p.pool.Exec(ctx, `INSERT INTO `+p.table("knowledge_import_settings")+` (job_id, target_cards, ai_instruction, keep_original) VALUES ($1, $2, $3, $4) ON CONFLICT (job_id) DO UPDATE SET target_cards = EXCLUDED.target_cards, ai_instruction = EXCLUDED.ai_instruction, keep_original = EXCLUDED.keep_original`, jobID, target, instruction, keep)
	return err
}

func (p *postgresStore) AppendThinking(ctx context.Context, jobID, step string) error {
	step = strings.TrimSpace(step)
	if step == "" {
		return nil
	}
	steps, err := p.LoadThinking(ctx, jobID)
	if err != nil {
		return err
	}
	if len(steps) > 0 && steps[len(steps)-1] == step {
		return nil
	}
	steps = append(steps, step)
	raw, err := json.Marshal(steps)
	if err != nil {
		return err
	}
	_, err = p.pool.Exec(ctx, `INSERT INTO `+p.table("knowledge_job_thinking")+` (job_id, thinking_steps) VALUES ($1, $2::jsonb) ON CONFLICT (job_id) DO UPDATE SET thinking_steps = EXCLUDED.thinking_steps`, jobID, string(raw))
	return err
}

func (p *postgresStore) SaveThinking(ctx context.Context, jobID string, steps []string) error {
	clean := make([]string, 0, len(steps))
	for _, step := range steps {
		step = strings.TrimSpace(step)
		if step != "" {
			clean = append(clean, step)
		}
	}
	raw, err := json.Marshal(clean)
	if err != nil {
		return err
	}
	_, err = p.pool.Exec(ctx, `INSERT INTO `+p.table("knowledge_job_thinking")+` (job_id, thinking_steps) VALUES ($1, $2::jsonb) ON CONFLICT (job_id) DO UPDATE SET thinking_steps = EXCLUDED.thinking_steps`, jobID, string(raw))
	return err
}

func (p *postgresStore) LoadThinking(ctx context.Context, jobID string) ([]string, error) {
	var raw []byte
	err := p.pool.QueryRow(ctx, `SELECT thinking_steps FROM `+p.table("knowledge_job_thinking")+` WHERE job_id = $1`, jobID).Scan(&raw)
	if err != nil {
		return []string{}, nil
	}
	var steps []string
	_ = json.Unmarshal(raw, &steps)
	if steps == nil {
		steps = []string{}
	}
	return steps, nil
}

func (p *postgresStore) CountPackCards(ctx context.Context, packID string) (int, error) {
	var n int
	err := p.pool.QueryRow(ctx, `SELECT COUNT(*) FROM `+p.pcards+` WHERE pack_id = $1`, packID).Scan(&n)
	return n, err
}

var _ = time.Now

func (m *memoryStore) LoadImportSettings(_ context.Context, jobID string) (*int, string, bool, bool, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	m.libraryInit()
	item, ok := m.importSettings[jobID]
	if !ok {
		return nil, "", false, false, nil
	}
	return item.Target, item.Instruction, item.Keep, true, nil
}

func (m *memoryStore) TrimPrefetch(_ context.Context, jobID string, keep int) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	if keep < 0 {
		keep = 0
	}
	kept := 0
	out := make([]prefetchRow, 0, len(m.prefetches))
	for _, row := range m.prefetches {
		if row.JobID == jobID {
			if kept >= keep {
				continue
			}
			kept++
		}
		out = append(out, row)
	}
	m.prefetches = out
	return nil
}

func (m *memoryStore) ListUserPacks(_ context.Context, userID string) ([]pack, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	out := make([]pack, 0)
	for _, item := range m.packs {
		if item.UserID == userID {
			out = append(out, *item)
		}
	}
	return out, nil
}

func (p *postgresStore) LoadImportSettings(ctx context.Context, jobID string) (*int, string, bool, bool, error) {
	var target *int
	var instruction string
	var keep bool
	err := p.pool.QueryRow(ctx, `SELECT target_cards, COALESCE(ai_instruction, ''), keep_original FROM `+p.table("knowledge_import_settings")+` WHERE job_id = $1`, jobID).Scan(&target, &instruction, &keep)
	if err != nil {
		if errors.Is(err, pgx.ErrNoRows) {
			return nil, "", false, false, nil
		}
		return nil, "", false, false, err
	}
	return target, instruction, keep, true, nil
}

func (p *postgresStore) TrimPrefetch(ctx context.Context, jobID string, keep int) error {
	if keep < 0 {
		keep = 0
	}
	_, err := p.pool.Exec(ctx, `DELETE FROM `+p.prefetch+` WHERE job_id = $1 AND prefetch_id NOT IN (SELECT prefetch_id FROM `+p.prefetch+` WHERE job_id = $1 ORDER BY position, prefetch_id LIMIT $2)`, jobID, keep)
	return err
}

func (p *postgresStore) ListUserPacks(ctx context.Context, userID string) ([]pack, error) {
	rows, err := p.pool.Query(ctx, `SELECT pack_id, user_id, COALESCE(title, ''), created_at FROM `+p.packs+` WHERE user_id = $1 ORDER BY created_at, pack_id`, userID)
	if err != nil {
		return nil, err
	}
	defer rows.Close()
	out := make([]pack, 0)
	for rows.Next() {
		var item pack
		if err := rows.Scan(&item.ID, &item.UserID, &item.Title, &item.CreatedAt); err != nil {
			return nil, err
		}
		out = append(out, item)
	}
	return out, rows.Err()
}
