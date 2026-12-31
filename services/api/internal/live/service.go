package live

import (
	"context"
	"encoding/json"
	"strings"
	"sync"
	"time"

	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

type PackGate interface {
	LiveFirstOwnedPack(ctx context.Context, userID string) (has bool, title string, total int, err error)
	LiveFirstOwnedPackID(ctx context.Context, userID string) (string, error)
	LiveOwnedPackMeta(ctx context.Context, userID, packID string) (title string, total int, err error)
	LivePackCards(ctx context.Context, userID, packID string) ([]LiveCard, error)
	LiveTopicCards(ctx context.Context, userID, topic string, count int) ([]LiveCard, error)
}

type XPSettler interface {
	AwardLiveRaceXP(ctx context.Context, userID string, amount int, roomID string, round int) error
}

type Options struct {
	Identity   *identity.Service
	Packs      PackGate
	XP         XPSettler
	Now        func() time.Time
	MaxPlayers int
}

type Result struct {
	Status int
	Body   []byte
	Err    *Error
}

type Service struct {
	mu         sync.Mutex
	identity   *identity.Service
	know       PackGate
	xp         XPSettler
	now        func() time.Time
	rooms      map[string]*room
	byCode     map[string]string
	hub        *Hub
	maxPlayers int
	totals     map[string]int
	xpWrites   sync.WaitGroup
	xpCredits  map[string]*xpCredit
}

func New(opts Options) (*Service, error) {
	now := opts.Now
	if now == nil {
		now = time.Now
	}
	// MaxPlayers <= 0 means no player cap.
	max := opts.MaxPlayers
	return &Service{identity: opts.Identity, know: opts.Packs, xp: opts.XP, now: now, rooms: map[string]*room{}, byCode: map[string]string{}, hub: NewHub(), maxPlayers: max, totals: map[string]int{}}, nil
}

func (s *Service) Hub() *Hub { return s.hub }

func (s *Service) TotalXP(userID string) int {
	s.mu.Lock()
	defer s.mu.Unlock()
	return s.totals[userID]
}

func (s *Service) account(ctx context.Context, token string) (identity.AccountSnapshot, *Error) {
	if token == "" {
		return identity.AccountSnapshot{}, codeErr("AUTH_REQUIRED")
	}
	if s.identity == nil {
		return identity.AccountSnapshot{}, codeErr("INTERNAL")
	}
	account, err := s.identity.AccountFromAccess(ctx, token)
	if err != nil {
		return identity.AccountSnapshot{}, codeErr("AUTH_EXPIRED")
	}
	return account, nil
}

func (s *Service) CreateRoom(ctx context.Context, token string, raw []byte) Result {
	account, aerr := s.account(ctx, token)
	if aerr != nil {
		return Result{Err: aerr}
	}
	var body struct {
		PackID string "json:\"pack_id\""
	}
	_ = json.Unmarshal(raw, &body)
	cfg, cerr := s.resolvePack(ctx, account.UserID, body.PackID, "", 10, false)
	if cerr != nil {
		return Result{Err: cerr}
	}
	now := s.now()
	id := "live_" + randomHex(8)
	code := randomCode()
	r := &room{id: id, code: code, cfg: cfg, host: account.UserID, phase: PhaseLobby, players: map[string]*Player{}, answers: map[string]int{}, answerAt: map[string]time.Time{}, powerSelected: map[string]PowerUpKind{}, activePower: map[string]PowerUpKind{}, powerTarget: map[string]string{}, betSelected: map[string]Bet{}, created: now, correctCardIDs: map[string]struct{}{}, qXP: map[int]map[string]int{}, reviews: map[string][]AnswerReview{}}
	r.players[account.UserID] = &Player{UserID: account.UserID, Name: displayName(account), Online: true, IsHost: true, JoinedAt: now.UnixMilli()}
	r.joinOrder = []string{account.UserID}
	s.mu.Lock()
	s.rooms[id] = r
	s.byCode[code] = id
	view := s.viewLocked(r, account.UserID)
	s.mu.Unlock()
	return okJSON(view)
}

func (s *Service) Join(ctx context.Context, token string, raw []byte) Result {
	account, aerr := s.account(ctx, token)
	if aerr != nil {
		return Result{Err: aerr}
	}
	var body struct {
		Code string "json:\"code\""
	}
	if err := json.Unmarshal(raw, &body); err != nil || strings.TrimSpace(body.Code) == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	code := strings.ToUpper(strings.TrimSpace(body.Code))
	s.mu.Lock()
	defer s.mu.Unlock()
	id, ok := s.byCode[code]
	if !ok {
		return Result{Err: codeErr("LIVE_BAD_CODE")}
	}
	r := s.rooms[id]
	if r == nil {
		return Result{Err: codeErr("LIVE_BAD_CODE")}
	}
	if r.phase != PhaseLobby {
		return Result{Err: codeErr("LIVE_ALREADY_STARTED")}
	}
	if _, exists := r.players[account.UserID]; !exists {
		_ = s.maxPlayers // no player cap
		now := s.now()
		r.players[account.UserID] = &Player{UserID: account.UserID, Name: displayName(account), Online: true, JoinedAt: now.UnixMilli()}
		r.messages = append(r.messages, ChatMessage{ID: newID("m_"), UserID: account.UserID, Name: displayName(account), Kind: "system", Text: displayName(account) + " 加入了游戏", AtMS: now.UnixMilli()})
		r.joinOrder = append(r.joinOrder, account.UserID)
	} else {
		r.players[account.UserID].Online = true
		r.players[account.UserID].Name = displayName(account)
	}
	r.seq++
	view := s.viewLocked(r, account.UserID)
	s.hub.Publish(r.id, Event{Seq: r.seq, Type: "room", Room: view})
	return okJSON(view)
}
