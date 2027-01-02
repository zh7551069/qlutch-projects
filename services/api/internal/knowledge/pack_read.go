package knowledge

import (
	"context"
	"net/http"
	"strings"
	"time"

	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

type packDetailView struct {
	PackID    string      `json:"pack_id"`
	Title     string      `json:"title"`
	MapReady  bool        `json:"map_ready"`
	OwnedByMe bool        `json:"owned_by_me"`
	Account   accountView `json:"account"`
	NextStep  string      `json:"next_step"`
}

type mapNodeView struct {
	NodeID            string `json:"node_id"`
	ParentID          string `json:"parent_id,omitempty"`
	Kind              string `json:"kind"`
	Title             string `json:"title"`
	Position          int    `json:"position"`
	CrystalState      string `json:"crystal_state,omitempty"`
	PracticeCardCount *int   `json:"practice_card_count,omitempty"`
	IsCurrent         *bool  `json:"is_current,omitempty"`
	ProgressPercent   *int   `json:"progress_percent,omitempty"`
	// CardGenerationStatus is "waiting" (queued) or "generating" (being
	// generated now) while a practice card generation covers this point and it
	// still has no cards. Omitted otherwise; practice_card_count stays 0.
	CardGenerationStatus string `json:"card_generation_status,omitempty"`
}

type packMapView struct {
	PackID    string        `json:"pack_id"`
	CurrentID string        `json:"current_node_id,omitempty"`
	Nodes     []mapNodeView `json:"nodes"`
	Account   accountView   `json:"account"`
	NextStep  string        `json:"next_step"`
}

type materialItemView struct {
	MaterialID  string `json:"material_id"`
	PackID      string `json:"pack_id"`
	Source      string `json:"source"`
	ContentType string `json:"content_type"`
	ByteSize    int64  `json:"byte_size"`
	Filename    string `json:"filename,omitempty"`
	CreatedAt   string `json:"created_at"`
}

type materialListView struct {
	Items      []materialItemView `json:"items"`
	NextCursor string             `json:"next_cursor"`
	HasMore    bool               `json:"has_more"`
	Account    accountView        `json:"account"`
	NextStep   string             `json:"next_step"`
}

type readURLView struct {
	MaterialID  string      `json:"material_id"`
	PackID      string      `json:"pack_id"`
	ContentType string      `json:"content_type"`
	ByteSize    int64       `json:"byte_size,omitempty"`
	Filename    string      `json:"filename,omitempty"`
	ReadURL     string      `json:"read_url"`
	ReadMethod  string      `json:"read_method"`
	ExpiresIn   int64       `json:"expires_in"`
	Account     accountView `json:"account"`
	NextStep    string      `json:"next_step"`
}

type practiceListItem struct {
	CardID   string `json:"card_id"`
	PackID   string `json:"pack_id"`
	NodeID   string `json:"node_id"`
	Position int    `json:"position"`
	Title    string `json:"title,omitempty"`
}

type practiceListView struct {
	Items      []practiceListItem `json:"items"`
	Total      int                `json:"total"`
	NextCursor string             `json:"next_cursor"`
	HasMore    bool               `json:"has_more"`
	Account    accountView        `json:"account"`
	NextStep   string             `json:"next_step"`
}

type leaderEntryView struct {
	UserID      string `json:"user_id"`
	DisplayName string `json:"display_name"`
	IsSelf      bool   `json:"is_self"`
	Rank        int    `json:"rank"`
	Experience  int    `json:"experience"`
}

type leaderListView struct {
	PackID     string            `json:"pack_id"`
	Items      []leaderEntryView `json:"items"`
	NextCursor string            `json:"next_cursor"`
	HasMore    bool              `json:"has_more"`
	Account    accountView       `json:"account"`
	NextStep   string            `json:"next_step"`
}

// SeedNode is a test-only map row. It is not an HTTP body.
type SeedNode struct {
	ID                string
	ParentID          string
	Kind              string
	Title             string
	Crystal           string
	Position          int
	PracticeCardCount int
}

// PackDetail reads the signed-in learner's pack header.
func (s *Service) PackDetail(ctx context.Context, accessToken, packID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	if _, err := s.ownedPack(ctx, account, packID); err != nil {
		return Result{Err: err}
	}
	nodes, err := s.store.MapNodes(ctx, packID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	override := ""
	if pack, err := s.store.FindPack(ctx, packID); err == nil && pack != nil {
		override = pack.Title
	}
	return s.marshal(http.StatusOK, packDetailView{
		PackID:    packID,
		Title:     packTitleWithOverride(override, nodes),
		MapReady:  enterableNodes(nodes),
		OwnedByMe: true,
		Account:   accountOf(account),
		NextStep:  account.NextStep,
	})
}

// PackMap reads every node. Progress and list views share this response.
func (s *Service) PackMap(ctx context.Context, accessToken, packID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	if _, err := s.ownedPack(ctx, account, packID); err != nil {
		return Result{Err: err}
	}
	nodes, err := s.store.MapNodes(ctx, packID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	sortMapNodes(nodes)
	current := currentPointID(nodes)
	cards, err := s.store.ListPracticeCards(ctx, packID, "")
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	sessions, err := s.store.ListPracticeSessionsForPack(ctx, account.UserID, packID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	cardIDs := map[string][]string{}
	for _, card := range cards {
		cardIDs[card.NodeID] = append(cardIDs[card.NodeID], card.ID)
	}
	sessionsByNode := map[string][]practiceSession{}
	for _, session := range sessions {
		sessionsByNode[session.NodeID] = append(sessionsByNode[session.NodeID], session)
	}
	activeGen, genErr := s.store.ActivePracticeGenAny(ctx, packID)
	if genErr != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	generatingNode := s.practiceGeneratingNode(packID)
	view := packMapView{
		PackID:    packID,
		CurrentID: current,
		Nodes:     make([]mapNodeView, 0, len(nodes)),
		Account:   accountOf(account),
		NextStep:  account.NextStep,
	}
	for _, node := range nodes {
		item := mapNodeView{
			NodeID:   node.ID,
			ParentID: node.ParentID,
			Kind:     node.Kind,
			Title:    node.Title,
			Position: node.Position,
		}
		if node.Kind == "point" {
			state := crystalOrUnlearned(node)
			count, progress := nodeProgressPercent(node.Kind, state, cardIDs[node.ID], sessionsByNode[node.ID])
			currentFlag := node.ID == current && current != ""
			item.CrystalState = state
			item.PracticeCardCount = &count
			item.IsCurrent = &currentFlag
			item.ProgressPercent = progress
			item.CardGenerationStatus = practiceCardGenerationStatus(activeGen, generatingNode, node.ID, count)
		}
		view.Nodes = append(view.Nodes, item)
	}
	return s.marshal(http.StatusOK, view)
}

// practiceCardGenerationStatus returns "" or "waiting"/"generating" for a
// point node while a card generation job covers it and it still has no cards.
func practiceCardGenerationStatus(active *practiceGenJob, generatingNode, nodeID string, count int) string {
	if active == nil || count != 0 {
		return ""
	}
	if active.NodeFilter != "" && active.NodeFilter != nodeID {
		return ""
	}
	if generatingNode == nodeID {
		return "generating"
	}
	return "waiting"
}

// PackMaterials lists A4 import materials only. Recording rows stay on their own tables.
func (s *Service) PackMaterials(ctx context.Context, accessToken, packID string, limit int, cursor string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	if _, err := s.ownedPack(ctx, account, packID); err != nil {
		return Result{Err: err}
	}
	rows, err := s.store.ListMaterials(ctx, packID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	page, next, more, bad := materialPage(rows, limit, cursor)
	if bad {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	items := make([]materialItemView, 0, len(page))
	for _, row := range page {
		item := materialItemView{
			MaterialID:  row.ID,
			PackID:      row.PackID,
			Source:      row.Source,
			ContentType: row.ContentType,
			ByteSize:    row.ByteSize,
			Filename:    row.Filename,
			CreatedAt:   row.CreatedAt.UTC().Format(time.RFC3339),
		}
		items = append(items, item)
	}
	return s.marshal(http.StatusOK, materialListView{
		Items:      items,
		NextCursor: next,
		HasMore:    more,
		Account:    accountOf(account),
		NextStep:   account.NextStep,
	})
}

// MaterialReadURL signs a short GET for the learner's own import material.
// It does not write knowledge_usage_ledger and does not consult practice quota.
func (s *Service) MaterialReadURL(ctx context.Context, accessToken, materialID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	if materialID == "" {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	mat, err := s.store.FindMaterial(ctx, materialID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if mat == nil || mat.UserID != account.UserID {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	if _, err := s.ownedPack(ctx, account, mat.PackID); err != nil {
		return Result{Err: err}
	}
	_, found, statErr := s.blobs.Stat(ctx, mat.ObjectKey)
	if statErr != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if !found {
		return Result{Err: codeErr("NOT_FOUND")}
	}
	readURL, expires, signErr := s.blobs.PresignGet(ctx, mat.ObjectKey)
	if signErr != nil || readURL == "" || expires < 1 {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.marshal(http.StatusOK, readURLView{
		MaterialID:  mat.ID,
		PackID:      mat.PackID,
		ContentType: mat.ContentType,
		ByteSize:    mat.ByteSize,
		Filename:    mat.Filename,
		ReadURL:     readURL,
		ReadMethod:  http.MethodGet,
		ExpiresIn:   expires,
		Account:     accountOf(account),
		NextStep:    account.NextStep,
	})
}

// PackPracticeCards is a read-only list. There is no practice-card table, so items stay empty.
// Each item title is that stored practice card stem. Prefetch stems are not returned.
func (s *Service) PackPracticeCards(ctx context.Context, accessToken, packID string, limit int, cursor, nodeID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	if limit < 1 {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	// A non-empty cursor continues after the card whose id is the cursor. practiceCardPage rejects an unknown cursor.
	// nodeID selects cards for one point. Each item title is that card stored stem. Options and answers are not returned.
	if strings.Contains(nodeID, "\n") {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	if _, err := s.ownedPack(ctx, account, packID); err != nil {
		return Result{Err: err}
	}
	cards, err := s.store.ListPracticeCards(ctx, packID, nodeID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	page, next, more, bad := practiceCardPage(cards, limit, cursor)
	if bad {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	items := make([]practiceListItem, 0, len(page))
	for _, card := range page {
		items = append(items, practiceListItem{
			CardID:   card.ID,
			PackID:   card.PackID,
			NodeID:   card.NodeID,
			Position: card.Position,
			Title:    card.Stem,
		})
	}
	return s.marshal(http.StatusOK, practiceListView{
		Items:      items,
		Total:      len(cards),
		NextCursor: next,
		HasMore:    more,
		Account:    accountOf(account),
		NextStep:   account.NextStep,
	})
}

func practiceCardPage(items []practiceCard, limit int, cursor string) ([]practiceCard, string, bool, bool) {
	if limit < 1 {
		return nil, "", false, true
	}
	start := 0
	if cursor != "" {
		found := false
		for i, item := range items {
			if item.ID == cursor {
				start = i + 1
				found = true
				break
			}
		}
		if !found {
			return nil, "", false, true
		}
	}
	end := start + limit
	more := end < len(items)
	if end > len(items) {
		end = len(items)
	}
	page := append([]practiceCard(nil), items[start:end]...)
	next := ""
	if more && len(page) > 0 {
		next = page[len(page)-1].ID
	}
	return page, next, more, false
}

// PackLeaderboard returns a read-only experience list. Scoring is unlocked, so every
// experience value is 0. Coins and the usage ledger are not consulted.
func (s *Service) PackLeaderboard(ctx context.Context, accessToken, packID string, limit int, cursor string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	if limit < 1 {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	name, nameErr := s.identity.LearnerDisplayName(ctx, account.UserID)
	if nameErr != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if name == "" {
		name = "我"
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	if _, err := s.ownedPack(ctx, account, packID); err != nil {
		return Result{Err: err}
	}
	view := leaderListView{
		PackID:     packID,
		Items:      []leaderEntryView{},
		NextCursor: "",
		HasMore:    false,
		Account:    accountOf(account),
		NextStep:   account.NextStep,
	}
	if cursor != "" {
		if cursor != account.UserID {
			return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
		}
		return s.marshal(http.StatusOK, view)
	}
	view.Items = []leaderEntryView{{
		UserID:      account.UserID,
		DisplayName: name,
		IsSelf:      true,
		Rank:        1,
		Experience:  0,
	}}
	return s.marshal(http.StatusOK, view)
}

// TestingSeedMap replaces the in-memory map for a pack. It is not an HTTP route.
func (s *Service) TestingSeedMap(ctx context.Context, packID string, seeds []SeedNode) error {
	if err := ctx.Err(); err != nil {
		return err
	}
	mem, ok := s.store.(*memoryStore)
	if !ok {
		return errStorage
	}
	nodes := make([]mapNode, 0, len(seeds))
	for _, seed := range seeds {
		nodes = append(nodes, mapNode{
			ID:                seed.ID,
			PackID:            packID,
			JobID:             "seed",
			ParentID:          seed.ParentID,
			Kind:              seed.Kind,
			Title:             seed.Title,
			Position:          seed.Position,
			CrystalState:      seed.Crystal,
			PracticeCardCount: seed.PracticeCardCount,
		})
	}
	mem.mu.Lock()
	mem.maps[packID] = nodes
	mem.mu.Unlock()
	_ = s.ensureSeedMaterial(ctx, packID, seeds)
	return nil
}

func (s *Service) ensureSeedMaterial(ctx context.Context, packID string, seeds []SeedNode) error {
	existing, err := s.store.ListMaterials(ctx, packID)
	if err != nil || len(existing) > 0 {
		return err
	}
	item, err := s.store.FindPack(ctx, packID)
	if err != nil || item == nil {
		return err
	}
	var b strings.Builder
	for _, seed := range seeds {
		if seed.Kind == "point" && strings.TrimSpace(seed.Title) != "" {
			b.WriteString(seed.Title)
			b.WriteString("：这是该知识点在材料中的对应说明。\n")
		}
	}
	body := []byte(strings.TrimSpace(b.String()))
	if len(body) == 0 {
		body = []byte("种子材料")
	}
	mat := material{
		ID: newID("mat_"), PackID: packID, UserID: item.UserID,
		Source: "paste_note", ContentType: "text/plain", ByteSize: int64(len(body)),
		Filename: "seed.txt", ObjectKey: "seed/" + packID,
	}
	if err := s.store.InsertMaterial(ctx, mat); err != nil {
		return err
	}
	if putter, ok := s.blobs.(interface{ Put(string, []byte) }); ok {
		putter.Put(mat.ObjectKey, body)
	}
	return nil
}

func (s *Service) ownedPack(ctx context.Context, account identity.AccountSnapshot, packID string) (*pack, *Error) {
	if packID == "" {
		return nil, codeErr("NOT_FOUND")
	}
	item, err := s.store.FindPack(ctx, packID)
	if err != nil {
		return nil, codeErr("INTERNAL")
	}
	if item == nil || item.UserID != account.UserID {
		return nil, codeErr("NOT_FOUND")
	}
	return item, nil
}

func packTitle(nodes []mapNode) string {
	return packTitleWithOverride("", nodes)
}

func packTitleWithOverride(override string, nodes []mapNode) string {
	if strings.TrimSpace(override) != "" {
		return strings.TrimSpace(override)
	}
	sorted := cloneNodes(nodes)
	sortMapNodes(sorted)
	for _, node := range sorted {
		if node.Kind == "catalog" {
			return node.Title
		}
	}
	return ""
}

func materialPage(items []material, limit int, cursor string) ([]material, string, bool, bool) {
	if limit < 1 {
		return nil, "", false, true
	}
	start := 0
	if cursor != "" {
		found := false
		for i, item := range items {
			if item.ID == cursor {
				start = i + 1
				found = true
				break
			}
		}
		if !found {
			return nil, "", false, true
		}
	}
	if start > len(items) {
		start = len(items)
	}
	end := start + limit
	more := end < len(items)
	if end > len(items) {
		end = len(items)
	}
	page := append([]material(nil), items[start:end]...)
	next := ""
	if more && len(page) > 0 {
		next = page[len(page)-1].ID
	}
	return page, next, more, false
}
