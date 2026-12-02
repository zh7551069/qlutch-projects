package engage

import (
	"context"
	_ "embed"
	"encoding/json"
	"errors"
	"regexp"
	"time"

	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgxpool"
)

//go:embed schema.sql
var schemaSQL string

var schemaName = regexp.MustCompile(`^[a-z][a-z0-9_]{0,62}$`)

type postgresStore struct {
	pool    *pgxpool.Pool
	records string
}

// OpenPostgres migrates engage tables into schema. An empty schema uses public.
func OpenPostgres(ctx context.Context, pool *pgxpool.Pool, schema string) (Store, error) {
	if pool == nil {
		return nil, errors.New("engage store unavailable")
	}
	if schema == "" {
		schema = "public"
	}
	if !schemaName.MatchString(schema) {
		return nil, errors.New("engage store unavailable")
	}
	ident := pgx.Identifier{schema}.Sanitize()
	store := &postgresStore{pool: pool, records: ident + ".engage_records"}
	tx, err := pool.Begin(ctx)
	if err != nil {
		return nil, errors.New("engage store unavailable")
	}
	defer func() { _ = tx.Rollback(ctx) }()
	if _, err := tx.Exec(ctx, "CREATE SCHEMA IF NOT EXISTS "+ident); err != nil {
		return nil, errors.New("engage store unavailable")
	}
	if _, err := tx.Exec(ctx, "SET LOCAL search_path TO "+ident); err != nil {
		return nil, errors.New("engage store unavailable")
	}
	if _, err := tx.Exec(ctx, schemaSQL); err != nil {
		return nil, errors.New("engage store unavailable")
	}
	if err := tx.Commit(ctx); err != nil {
		return nil, errors.New("engage store unavailable")
	}
	return store, nil
}

func (p *postgresStore) put(ctx context.Context, kind, id, userID string, value any) error {
	raw, err := json.Marshal(value)
	if err != nil {
		return err
	}
	_, err = p.pool.Exec(ctx, `INSERT INTO `+p.records+` (kind, id, user_id, payload) VALUES ($1, $2, $3, $4)
		ON CONFLICT (kind, id) DO UPDATE SET user_id = EXCLUDED.user_id, payload = EXCLUDED.payload`, kind, id, userID, raw)
	return err
}

func (p *postgresStore) get(ctx context.Context, kind, id string, dest any) (bool, error) {
	var raw []byte
	err := p.pool.QueryRow(ctx, `SELECT payload FROM `+p.records+` WHERE kind = $1 AND id = $2`, kind, id).Scan(&raw)
	if errors.Is(err, pgx.ErrNoRows) {
		return false, nil
	}
	if err != nil {
		return false, err
	}
	return true, json.Unmarshal(raw, dest)
}

func (p *postgresStore) list(ctx context.Context, kind, userID string, dest any) error {
	rows, err := p.pool.Query(ctx, `SELECT payload FROM `+p.records+` WHERE kind = $1 AND user_id = $2`, kind, userID)
	if err != nil {
		return err
	}
	defer rows.Close()
	collected := make([]json.RawMessage, 0)
	for rows.Next() {
		var raw []byte
		if err := rows.Scan(&raw); err != nil {
			return err
		}
		collected = append(collected, raw)
	}
	if err := rows.Err(); err != nil {
		return err
	}
	blob, err := json.Marshal(collected)
	if err != nil {
		return err
	}
	return json.Unmarshal(blob, dest)
}

func (p *postgresStore) SaveProfile(ctx context.Context, item profile) error {
	return p.put(ctx, "profile", item.PackID, item.UserID, item)
}

func (p *postgresStore) Profile(ctx context.Context, packID string) (*profile, error) {
	var item profile
	ok, err := p.get(ctx, "profile", packID, &item)
	if err != nil || !ok {
		return nil, err
	}
	return &item, nil
}

func (p *postgresStore) SaveDirectory(ctx context.Context, official bool, item directoryPack) error {
	kind := "public"
	if official {
		kind = "official"
	}
	return p.put(ctx, kind, item.PackID, "", item)
}

func (p *postgresStore) ListDirectory(ctx context.Context, official bool) ([]directoryPack, error) {
	kind := "public"
	if official {
		kind = "official"
	}
	var items []directoryPack
	if err := p.list(ctx, kind, "", &items); err != nil {
		return nil, err
	}
	if items == nil {
		items = []directoryPack{}
	}
	return items, nil
}

func (p *postgresStore) SaveGroup(ctx context.Context, item studyGroup) error {
	return p.put(ctx, "group", item.ID, item.UserID, item)
}

func (p *postgresStore) SaveConversation(ctx context.Context, item conversation) error {
	return p.put(ctx, "chat", item.ID, item.UserID, item)
}

func (p *postgresStore) Conversations(ctx context.Context, userID string) ([]conversation, error) {
	var items []conversation
	if err := p.list(ctx, "chat", userID, &items); err != nil {
		return nil, err
	}
	return items, nil
}

func (p *postgresStore) Conversation(ctx context.Context, id string) (*conversation, error) {
	var item conversation
	ok, err := p.get(ctx, "chat", id, &item)
	if err != nil || !ok {
		return nil, err
	}
	return &item, nil
}

func (p *postgresStore) SaveMessage(ctx context.Context, item message) error {
	return p.put(ctx, "message", item.ID, item.ConversationID, item)
}

func (p *postgresStore) Messages(ctx context.Context, conversationID string) ([]message, error) {
	var items []message
	if err := p.list(ctx, "message", conversationID, &items); err != nil {
		return nil, err
	}
	return items, nil
}

func (p *postgresStore) SavePackShare(ctx context.Context, item packShare) error {
	return p.put(ctx, "share", item.ID, item.UserID, item)
}

func (p *postgresStore) SaveChatPackShare(ctx context.Context, item chatPackShare) error {
	return p.put(ctx, "chatshare", item.ID, item.ConversationID, item)
}

func (p *postgresStore) SaveInvite(ctx context.Context, item socialInvite) error {
	return p.put(ctx, "invite", item.ID, item.UserID, item)
}

func (p *postgresStore) SaveGreeting(ctx context.Context, item greeting) error {
	return p.put(ctx, "greeting", item.ID, item.UserID, item)
}

func (p *postgresStore) SaveQuiz(ctx context.Context, item quiz) error {
	return p.put(ctx, "quiz", item.ID, item.ConversationID, item)
}

func (p *postgresStore) SaveAttachment(ctx context.Context, item attachment) error {
	return p.put(ctx, "file", item.ID, item.UserID, item)
}

func (p *postgresStore) Attachment(ctx context.Context, id string) (*attachment, error) {
	var item attachment
	ok, err := p.get(ctx, "file", id, &item)
	if err != nil || !ok {
		return nil, err
	}
	return &item, nil
}

func (p *postgresStore) SaveDaily(ctx context.Context, item dailyQuiz) error {
	return p.put(ctx, "daily", item.ConversationID, item.ConversationID, item)
}

func (p *postgresStore) SaveGift(ctx context.Context, item gift) error {
	return p.put(ctx, "gift", item.ID, item.ConversationID, item)
}

func (p *postgresStore) InviteLink(ctx context.Context, userID string) (*inviteLink, error) {
	var item inviteLink
	ok, err := p.get(ctx, "link", userID, &item)
	if err != nil || !ok {
		return nil, err
	}
	return &item, nil
}

func (p *postgresStore) SaveInviteLink(ctx context.Context, item inviteLink) error {
	return p.put(ctx, "link", item.UserID, item.UserID, item)
}

func (p *postgresStore) SaveIdempotency(ctx context.Context, userID, op, key string, row idemRow) error {
	return p.put(ctx, "idem", userID+"/"+op+"/"+key, userID, row)
}

func (p *postgresStore) FindIdempotency(ctx context.Context, userID, op, key string, now time.Time) (*idemRow, error) {
	var row idemRow
	ok, err := p.get(ctx, "idem", userID+"/"+op+"/"+key, &row)
	if err != nil || !ok || !row.Expires.After(now) {
		return nil, err
	}
	return &row, nil
}
