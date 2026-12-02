package engage

import (
	"context"
	"encoding/json"
	"errors"
	"sync"
	"time"

	qlutchapi "github.com/zh7551069/qlutch-projects/packages/contracts/gen/go"

	"github.com/zh7551069/qlutch-projects/services/api/internal/home"
	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
	"github.com/zh7551069/qlutch-projects/services/api/internal/knowledge"
)

// Options configures the qh-9 submission service.
type Options struct {
	Identity  *identity.Service
	Knowledge *knowledge.Service
	Home      *home.Service
	Blobs     knowledge.Blobs
	Store     Store
	Now       func() time.Time
}

// Service serves catalog reads and the confirmed submissions.
type Service struct {
	mu       sync.Mutex
	identity *identity.Service
	know     *knowledge.Service
	home     *home.Service
	blobs    knowledge.Blobs
	store    Store
	now      func() time.Time
	giftUnit int64
}

// Result is an HTTP result. Body is omitted when Err is set.
type Result struct {
	Status int
	Body   []byte
	Err    *Error
}

// New builds the service. A nil store uses process memory.
func New(opts Options) (*Service, error) {
	if opts.Identity == nil || opts.Knowledge == nil || opts.Home == nil || opts.Blobs == nil {
		return nil, errors.New("engage dependencies missing")
	}
	store := opts.Store
	if store == nil {
		store = newMemoryStore()
	}
	now := opts.Now
	if now == nil {
		now = time.Now
	}
	return &Service{
		identity: opts.Identity,
		know:     opts.Knowledge,
		home:     opts.Home,
		blobs:    opts.Blobs,
		store:    store,
		now:      now,
	}, nil
}

// UseStore swaps persistence before the process serves traffic.
func (s *Service) UseStore(store Store) {
	if s == nil || store == nil {
		return
	}
	s.mu.Lock()
	s.store = store
	s.mu.Unlock()
}

// TestingSetGiftUnit sets the unreleased coin price used only by tests.
// The product price is not locked, so the serving default stays 0.
func (s *Service) TestingSetGiftUnit(coins int64) {
	if s == nil || coins < 0 {
		return
	}
	s.mu.Lock()
	s.giftUnit = coins
	s.mu.Unlock()
}

// DirectorySeed is a test-only public or official catalog row. It is not an HTTP body.
type DirectorySeed struct {
	PackID    string
	Title     string
	Color     string
	CardCount int
	Badges    []string
	LevelID   string
	SubjectID string
	SchoolID  string
}

// TestingSeedDirectory inserts one public or official catalog row. It is not an HTTP route.
func (s *Service) TestingSeedDirectory(official bool, item DirectorySeed) error {
	if s == nil || item.PackID == "" || !validColor(item.Color) || item.CardCount < 0 {
		return errors.New("catalog row incomplete")
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	return s.store.SaveDirectory(context.Background(), official, directoryPack{
		PackID: item.PackID, Title: item.Title, Color: item.Color, CardCount: item.CardCount,
		Badges: item.Badges, LevelID: item.LevelID, SubjectID: item.SubjectID, SchoolID: item.SchoolID,
	})
}

func (s *Service) account(ctx context.Context, accessToken string) (identity.AccountSnapshot, *Error) {
	account, err := s.identity.AccountFromAccess(ctx, accessToken)
	if err != nil {
		mapped := &Error{Code: err.Code, Message: err.Message, Details: err.Details}
		if mapped.Message == "" {
			mapped.Message = messages[err.Code]
		}
		if mapped.Message == "" {
			mapped.Code = "INTERNAL"
			mapped.Message = messages["INTERNAL"]
		}
		return identity.AccountSnapshot{}, mapped
	}
	return account, nil
}

func (s *Service) clock() time.Time {
	now := s.now
	if now == nil {
		now = time.Now
	}
	return now().UTC()
}

func (s *Service) marshal(status int, body any) Result {
	raw, err := json.Marshal(body)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return Result{Status: status, Body: raw}
}

func (s *Service) replay(ctx context.Context, userID, op, key string, raw []byte) (Result, [32]byte, bool) {
	var zero [32]byte
	if !validKey(key) {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}, zero, true
	}
	canon, err := canonicalJSON(raw)
	if err != nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}, zero, true
	}
	hash := bodyHash(canon)
	row, findErr := s.store.FindIdempotency(ctx, userID, op, key, s.clock())
	if findErr != nil {
		return Result{Err: codeErr("INTERNAL")}, zero, true
	}
	if row == nil {
		return Result{}, hash, false
	}
	if row.Hash != hash {
		return Result{Err: codeErr("IDEMPOTENCY_KEY_MISMATCH")}, hash, true
	}
	if row.ErrCode != "" {
		return Result{Err: codeErr(row.ErrCode)}, hash, true
	}
	return Result{Status: row.Status, Body: append([]byte(nil), row.Body...)}, hash, true
}

func (s *Service) remember(ctx context.Context, userID, op, key string, hash [32]byte, result Result) Result {
	row := idemRow{Hash: hash, Expires: s.clock().Add(24 * time.Hour)}
	if result.Err != nil {
		row.ErrCode = result.Err.Code
		row.Status = statusOf(result.Err.Code)
	} else {
		row.Status = result.Status
		row.Body = append([]byte(nil), result.Body...)
	}
	if err := s.store.SaveIdempotency(ctx, userID, op, key, row); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return result
}

func (s *Service) owned(ctx context.Context, userID, packID string) (qlutchapi.CatalogPack, *Error) {
	source, err := s.know.OwnedCatalogSource(ctx, userID, packID)
	if err != nil {
		if knowledge.IsNotFound(err) {
			return qlutchapi.CatalogPack{}, codeErr("NOT_FOUND")
		}
		return qlutchapi.CatalogPack{}, codeErr("INTERNAL")
	}
	return s.project(ctx, userID, source)
}

func (s *Service) project(ctx context.Context, userID string, source knowledge.CatalogSource) (qlutchapi.CatalogPack, *Error) {
	profile, err := s.store.Profile(ctx, source.PackID)
	if err != nil {
		return qlutchapi.CatalogPack{}, codeErr("INTERNAL")
	}
	title := source.Title
	color := defaultColor
	if profile != nil && profile.UserID == userID {
		if profile.Archived {
			return qlutchapi.CatalogPack{}, codeErr("NOT_FOUND")
		}
		if profile.Title != "" {
			title = profile.Title
		}
		if validColor(profile.Color) {
			color = profile.Color
		}
	}
	count := source.CardCount
	if count < 0 {
		count = 0
	}
	return qlutchapi.CatalogPack{
		Pack_id:    source.PackID,
		Title:      title,
		Color:      color,
		Card_count: int64(count),
	}, nil
}

func pageIDs[T any](items []T, limit int, cursor string, id func(T) string) ([]T, string, bool) {
	if limit < 1 || limit > 50 {
		return nil, "", true
	}
	start := 0
	if cursor != "" {
		found := false
		for i, item := range items {
			if id(item) == cursor {
				start = i + 1
				found = true
				break
			}
		}
		if !found {
			return nil, "", true
		}
	}
	end := start + limit
	more := end < len(items)
	if end > len(items) {
		end = len(items)
	}
	out := append([]T(nil), items[start:end]...)
	next := ""
	if more && len(out) > 0 {
		next = id(out[len(out)-1])
	}
	return out, next, false
}

func failHome(err *home.Error) Result {
	if err == nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	mapped := &Error{Code: err.Code, Message: err.Message, Details: err.Details}
	if mapped.Message == "" {
		mapped.Message = messages[err.Code]
	}
	if mapped.Message == "" {
		mapped.Code = "INTERNAL"
		mapped.Message = messages["INTERNAL"]
	}
	return Result{Err: mapped}
}
