package engage

import (
	"context"
	"net/http"
	"sort"
	"strings"

	qlutchapi "github.com/zh7551069/qlutch-projects/packages/contracts/gen/go"
)

func (s *Service) ListMine(ctx context.Context, accessToken string, limit int, cursor string) Result {
	account, authErr := s.account(ctx, accessToken)
	if authErr != nil {
		return Result{Err: authErr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	sources, err := s.know.ListCatalogSources(ctx, account.UserID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	sort.SliceStable(sources, func(i, j int) bool {
		if sources[i].CreatedAt.Equal(sources[j].CreatedAt) {
			return sources[i].PackID > sources[j].PackID
		}
		return sources[i].CreatedAt.After(sources[j].CreatedAt)
	})
	rows := make([]qlutchapi.CatalogPack, 0)
	for _, source := range sources {
		item, projErr := s.project(ctx, account.UserID, source)
		if projErr != nil {
			if projErr.Code == "NOT_FOUND" {
				continue
			}
			return Result{Err: projErr}
		}
		rows = append(rows, item)
	}
	page, next, bad := pageIDs(rows, limit, cursor, func(item qlutchapi.CatalogPack) string { return item.Pack_id })
	if bad {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	if page == nil {
		page = []qlutchapi.CatalogPack{}
	}
	return s.marshal(http.StatusOK, qlutchapi.CatalogPackList{Items: page, Next_cursor: next})
}

func (s *Service) ListPublic(ctx context.Context, accessToken, levelID, subjectID, schoolID string, limit int, cursor string) Result {
	if _, authErr := s.account(ctx, accessToken); authErr != nil {
		return Result{Err: authErr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	return s.listDirectory(ctx, false, levelID, subjectID, schoolID, limit, cursor)
}

func (s *Service) ListOfficial(ctx context.Context, accessToken string, limit int, cursor string) Result {
	if _, authErr := s.account(ctx, accessToken); authErr != nil {
		return Result{Err: authErr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	return s.listDirectory(ctx, true, "", "", "", limit, cursor)
}

func (s *Service) listDirectory(ctx context.Context, official bool, levelID, subjectID, schoolID string, limit int, cursor string) Result {
	rows, err := s.store.ListDirectory(ctx, official)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	sort.Slice(rows, func(i, j int) bool { return rows[i].PackID < rows[j].PackID })
	items := make([]qlutchapi.CatalogPack, 0)
	for _, row := range rows {
		if !official && !directoryMatches(row, levelID, subjectID, schoolID) {
			continue
		}
		if !validColor(row.Color) || row.CardCount < 0 || row.PackID == "" {
			continue
		}
		item := qlutchapi.CatalogPack{
			Pack_id:          row.PackID,
			Title:            row.Title,
			Color:            row.Color,
			Card_count:       int64(row.CardCount),
			Exam_point_count: 0,
		}
		if len(row.Badges) > 0 {
			item.Badges = append([]string(nil), row.Badges...)
		}
		items = append(items, item)
	}
	page, next, bad := pageIDs(items, limit, cursor, func(item qlutchapi.CatalogPack) string { return item.Pack_id })
	if bad {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	if page == nil {
		page = []qlutchapi.CatalogPack{}
	}
	return s.marshal(http.StatusOK, qlutchapi.CatalogPackList{Items: page, Next_cursor: next})
}

func directoryMatches(row directoryPack, levelID, subjectID, schoolID string) bool {
	if levelID != "" && row.LevelID != levelID {
		return false
	}
	if subjectID != "" && row.SubjectID != subjectID {
		return false
	}
	if schoolID != "" && row.SchoolID != schoolID {
		return false
	}
	return true
}

// RememberCreatedPackColor stores one brand solid on the existing profile row.
// Packs created before this hook have no profile and keep the #6C5CE7 fallback.
func (s *Service) RememberCreatedPackColor(ctx context.Context, userID, packID string) error {
	if s == nil || userID == "" || packID == "" {
		return errPackColor
	}
	color, err := pickPackAccent()
	if err != nil {
		return err
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	return s.store.SaveProfile(ctx, profile{
		PackID: packID,
		UserID: userID,
		Color:  color,
	})
}

func (s *Service) Filters(ctx context.Context, accessToken string) Result {
	if _, authErr := s.account(ctx, accessToken); authErr != nil {
		return Result{Err: authErr}
	}
	return s.marshal(http.StatusOK, filters())
}

type updateBody struct {
	Title string `json:"title"`
	Color string `json:"color"`
}

func (s *Service) UpdatePack(ctx context.Context, accessToken, key, packID string, raw []byte) Result {
	account, authErr := s.account(ctx, accessToken)
	if authErr != nil {
		return Result{Err: authErr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	replay, hash, done := s.replay(ctx, account.UserID, "pack-update", key, raw)
	if done {
		return replay
	}
	var body updateBody
	if err := decodeObject(raw, &body); err != nil {
		return s.remember(ctx, account.UserID, "pack-update", key, hash, Result{Err: err})
	}
	body.Title = strings.TrimSpace(body.Title)
	if body.Title == "" || !validColor(body.Color) {
		return s.remember(ctx, account.UserID, "pack-update", key, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
	}
	current, err := s.owned(ctx, account.UserID, packID)
	if err != nil {
		return s.remember(ctx, account.UserID, "pack-update", key, hash, Result{Err: err})
	}
	moved := ""
	if existing, readErr := s.store.Profile(ctx, packID); readErr != nil {
		return Result{Err: codeErr("INTERNAL")}
	} else if existing != nil {
		moved = existing.MovedTo
	}
	if saveErr := s.store.SaveProfile(ctx, profile{
		PackID: packID, UserID: account.UserID, Title: body.Title, Color: body.Color, MovedTo: moved,
	}); saveErr != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	current.Title = body.Title
	current.Color = body.Color
	return s.remember(ctx, account.UserID, "pack-update", key, hash, s.marshal(http.StatusOK, current))
}

type shareBody struct {
	Permission string `json:"permission"`
}

func (s *Service) SharePack(ctx context.Context, accessToken, key, packID string, raw []byte) Result {
	account, authErr := s.account(ctx, accessToken)
	if authErr != nil {
		return Result{Err: authErr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	replay, hash, done := s.replay(ctx, account.UserID, "pack-share", key, raw)
	if done {
		return replay
	}
	var body shareBody
	if err := decodeObject(raw, &body); err != nil {
		return s.remember(ctx, account.UserID, "pack-share", key, hash, Result{Err: err})
	}
	if body.Permission != string(qlutchapi.PackPermissionView) && body.Permission != string(qlutchapi.PackPermissionEdit) {
		return s.remember(ctx, account.UserID, "pack-share", key, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
	}
	if _, err := s.owned(ctx, account.UserID, packID); err != nil {
		return s.remember(ctx, account.UserID, "pack-share", key, hash, Result{Err: err})
	}
	shareID := newID("share_")
	if err := s.store.SavePackShare(ctx, packShare{ID: shareID, UserID: account.UserID, PackID: packID, Permission: body.Permission}); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if s.know != nil {
		s.know.RecordShopShare(ctx, account.UserID)
	}
	return s.remember(ctx, account.UserID, "pack-share", key, hash, s.marshal(http.StatusCreated, qlutchapi.KnowledgePackShare{
		Share_id: shareID, Pack_id: packID, Permission: qlutchapi.PackPermission(body.Permission),
	}))
}

type multiShareBody struct {
	PackIDs    []string `json:"pack_ids"`
	Permission string   `json:"permission"`
}

// SharePacks serves POST /v1/knowledge/pack-shares. 一次为全部 pack_ids 记下分享；任一卡组不可分享时整体失败，不写一部分。
func (s *Service) SharePacks(ctx context.Context, accessToken, key string, raw []byte) Result {
	account, authErr := s.account(ctx, accessToken)
	if authErr != nil {
		return Result{Err: authErr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	replay, hash, done := s.replay(ctx, account.UserID, "pack-shares", key, raw)
	if done {
		return replay
	}
	var body multiShareBody
	if err := decodeObject(raw, &body); err != nil {
		return s.remember(ctx, account.UserID, "pack-shares", key, hash, Result{Err: err})
	}
	if body.Permission != string(qlutchapi.PackPermissionView) && body.Permission != string(qlutchapi.PackPermissionEdit) {
		return s.remember(ctx, account.UserID, "pack-shares", key, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
	}
	ids := []string{}
	seen := map[string]bool{}
	for _, id := range body.PackIDs {
		id = strings.TrimSpace(id)
		if id == "" || seen[id] {
			continue
		}
		seen[id] = true
		ids = append(ids, id)
	}
	if len(ids) == 0 {
		return s.remember(ctx, account.UserID, "pack-shares", key, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
	}
	for _, id := range ids {
		if _, err := s.owned(ctx, account.UserID, id); err != nil {
			return s.remember(ctx, account.UserID, "pack-shares", key, hash, Result{Err: err})
		}
	}
	shares := []map[string]any{}
	for _, id := range ids {
		shareID := newID("share_")
		if err := s.store.SavePackShare(ctx, packShare{ID: shareID, UserID: account.UserID, PackID: id, Permission: body.Permission}); err != nil {
			return Result{Err: codeErr("INTERNAL")}
		}
		shares = append(shares, map[string]any{"share_id": shareID, "pack_id": id, "permission": body.Permission})
	}
	if s.know != nil {
		s.know.RecordShopShare(ctx, account.UserID)
	}
	return s.remember(ctx, account.UserID, "pack-shares", key, hash, s.marshal(http.StatusCreated, map[string]any{"shares": shares}))
}

type moveBody struct {
	Target string `json:"target_pack_id"`
}

func (s *Service) MovePack(ctx context.Context, accessToken, key, packID string, raw []byte) Result {
	account, authErr := s.account(ctx, accessToken)
	if authErr != nil {
		return Result{Err: authErr}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	replay, hash, done := s.replay(ctx, account.UserID, "pack-move", key, raw)
	if done {
		return replay
	}
	var body moveBody
	if err := decodeObject(raw, &body); err != nil {
		return s.remember(ctx, account.UserID, "pack-move", key, hash, Result{Err: err})
	}
	if body.Target == "" {
		return s.remember(ctx, account.UserID, "pack-move", key, hash, Result{Err: codeErr("VALIDATION_MISSING_FIELD")})
	}
	if body.Target == packID {
		return s.remember(ctx, account.UserID, "pack-move", key, hash, Result{Err: codeErr("CONFLICT")})
	}
	current, err := s.owned(ctx, account.UserID, packID)
	if err != nil {
		return s.remember(ctx, account.UserID, "pack-move", key, hash, Result{Err: err})
	}
	if _, err := s.owned(ctx, account.UserID, body.Target); err != nil {
		return s.remember(ctx, account.UserID, "pack-move", key, hash, Result{Err: err})
	}
	if saveErr := s.store.SaveProfile(ctx, profile{
		PackID: packID, UserID: account.UserID, Title: current.Title, Color: current.Color, MovedTo: body.Target,
	}); saveErr != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.remember(ctx, account.UserID, "pack-move", key, hash, s.marshal(http.StatusOK, qlutchapi.KnowledgePackMove{
		Pack_id: packID, Target_pack_id: body.Target,
	}))
}

func (s *Service) CopyPack(ctx context.Context, accessToken, key, packID string, raw []byte) Result {
	account, authErr := s.account(ctx, accessToken)
	if authErr != nil {
		return Result{Err: authErr}
	}
	raw = optionalObject(raw)
	s.mu.Lock()
	defer s.mu.Unlock()
	replay, hash, done := s.replay(ctx, account.UserID, "pack-copy", key, raw)
	if done {
		return replay
	}
	if err := decodeObject(raw, &struct{}{}); err != nil {
		return s.remember(ctx, account.UserID, "pack-copy", key, hash, Result{Err: err})
	}
	current, err := s.owned(ctx, account.UserID, packID)
	if err != nil {
		return s.remember(ctx, account.UserID, "pack-copy", key, hash, Result{Err: err})
	}
	created, createErr := s.know.CreateOwnedPack(ctx, account.UserID)
	if createErr != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	title := copyTitle(current.Title)
	if saveErr := s.store.SaveProfile(ctx, profile{
		PackID: created, UserID: account.UserID, Title: title, Color: current.Color,
	}); saveErr != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.remember(ctx, account.UserID, "pack-copy", key, hash, s.marshal(http.StatusCreated, qlutchapi.CatalogPack{
		Pack_id: created, Title: title, Color: current.Color, Card_count: 0, Exam_point_count: 0,
	}))
}

func (s *Service) ArchivePack(ctx context.Context, accessToken, key, packID string, raw []byte) Result {
	account, authErr := s.account(ctx, accessToken)
	if authErr != nil {
		return Result{Err: authErr}
	}
	raw = optionalObject(raw)
	s.mu.Lock()
	defer s.mu.Unlock()
	replay, hash, done := s.replay(ctx, account.UserID, "pack-archive", key, raw)
	if done {
		return replay
	}
	if err := decodeObject(raw, &struct{}{}); err != nil {
		return s.remember(ctx, account.UserID, "pack-archive", key, hash, Result{Err: err})
	}
	current, err := s.owned(ctx, account.UserID, packID)
	if err != nil {
		return s.remember(ctx, account.UserID, "pack-archive", key, hash, Result{Err: err})
	}
	if saveErr := s.store.SaveProfile(ctx, profile{
		PackID: packID, UserID: account.UserID, Title: current.Title, Color: current.Color, Archived: true,
	}); saveErr != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.remember(ctx, account.UserID, "pack-archive", key, hash, s.marshal(http.StatusOK, qlutchapi.KnowledgePackArchive{
		Pack_id: packID, Archived: true,
	}))
}
