package knowledge

import (
	"context"
	"encoding/json"
	"errors"
	"sort"
	"strings"
	"time"
	"unicode/utf8"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
	"strconv"
)

const (
	msgRetryable = "地图暂时没有生成，可以用同一份材料再试一次"
	msgTerminal  = "这份材料已经无法读取，请重新上传"
)

// SetRuntime installs the airuntime entry used by ProcessImport.
// It does not mark a job map_ready. API and worker install the provider from env.
func (s *Service) SetRuntime(rt *airuntime.Runtime) {
	s.runtime = rt
}

// SetStagingImportFail turns on the paste-note failure trigger. The worker
// enables it only when QLUTCH_ENV is staging. It does not mark a job map_ready.
func (s *Service) SetStagingImportFail(enabled bool) {
	if s == nil {
		return
	}
	s.stagingImportFail.Store(enabled)
}

func (s *Service) stagingImportStatus(contentType string, body []byte) (string, string, bool) {
	if s == nil || !s.stagingImportFail.Load() || contentType != "text/plain" {
		return "", "", false
	}
	switch strings.TrimSpace(string(body)) {
	case "无法完成挖掘":
		return statusFailedRetryable, msgRetryable, true
	case "材料无法读取":
		return statusFailedTerminal, msgTerminal, true
	default:
		return "", "", false
	}
}

// ProcessQueued reads the import payload enqueued by acceptance.
// The payload is a job id. Material bytes are not in the queue.
func (s *Service) ProcessQueued(ctx context.Context, payload []byte) error {
	var queued queuedJob
	if err := decodeQueued(payload, &queued); err != nil || queued.JobID == "" {
		return nil
	}
	return s.ProcessImport(ctx, queued.JobID)
}

// ProcessImport moves one accepted job through S01.
// The map is committed before status becomes map_ready. S02 runs only after that.
func (s *Service) ProcessImport(ctx context.Context, jobID string) error {
	if err := ctx.Err(); err != nil {
		return err
	}
	if s.runtime == nil {
		return errors.New("airuntime missing")
	}
	item, settled, err := s.store.ClaimJob(ctx, jobID)
	if err != nil || item == nil {
		return err
	}
	if !settled {
		s.noteThinking(ctx, item.ID, thinkingBrowse)
	}
	if settled {
		if item.Status != statusMapReady {
			return nil
		}
		if !s.isAIChatJob(item) {
			if err := s.identity.CompleteFirstPack(ctx, item.UserID); err != nil {
				return err
			}
		}
		return s.ensurePrefetch(ctx, item)
	}
	mat, err := s.store.FindMaterial(ctx, item.MaterialID)
	if err != nil {
		return err
	}
	if mat == nil {
		return s.settleUnread(ctx, item, nil, nil, true)
	}
	body, found, readErr := s.blobs.Read(ctx, mat.ObjectKey)
	if readErr != nil {
		return s.settleUnread(ctx, item, mat, nil, false)
	}
	if !found || len(body) == 0 || int64(len(body)) != mat.ByteSize {
		return s.settleUnread(ctx, item, mat, body, true)
	}
	if status, message, ok := s.stagingImportStatus(mat.ContentType, body); ok {
		return s.store.FailJob(ctx, item.ID, status, message)
	}
	mode := s.learningModeOf(item)
	ctx, _ = s.withImportSettings(ctx, item.ID)
	var out airuntime.S01Output
	var source map[string]string
	if mode != "" {
		out, source, err = s.runS01LearningPack(ctx, item, mat, body, mode)
	} else {
		out, err = s.runtime.RunS01(ctx, airuntime.S01Input{
			ContentType:  mat.ContentType,
			Body:         body,
			URL:          s.s01ImageURL(ctx, *mat),
			PackID:       item.PackID,
			JobID:        item.ID,
			LearningMode: mode,
		})
	}
	if err != nil {
		if errors.Is(err, airuntime.ErrLedger) {
			return err
		}
		return s.store.FailJob(ctx, item.ID, statusFailedRetryable, msgRetryable)
	}
	nodes := pruneMapNodes(flattenMap(out.Map, item))
	if source == nil {
		source = map[string]string{}
		for _, title := range mapTreeTitles(out.Map) {
			source[title] = mat.ID
		}
	}
	assignMaterialSources(nodes, source)
	if !enterableNodes(nodes) {
		return s.store.FailJob(ctx, item.ID, statusFailedRetryable, msgRetryable)
	}
	if err := s.store.CommitMapReady(ctx, item.ID, item.UserID, nodes); err != nil {
		return err
	}
	s.noteOutlineThinking(ctx, item.ID, nodes)
	if !s.isAIChatJob(item) {
		if err := s.identity.CompleteFirstPack(ctx, item.UserID); err != nil {
			return err
		}
	}
	return s.runPrefetch(ctx, item, nodes)
}

func (s *Service) settleUnread(ctx context.Context, item *job, mat *material, body []byte, terminal bool) error {
	in := airuntime.S01Input{PackID: item.PackID, JobID: item.ID}
	if mat != nil {
		in.ContentType = mat.ContentType
		in.Body = body
	}
	if mat != nil {
		if err := s.runtime.FailS01(ctx, in); err != nil && !errors.Is(err, airuntime.ErrSubclassRequired) {
			return err
		}
	}
	status := statusFailedRetryable
	message := msgRetryable
	if terminal {
		status = statusFailedTerminal
		message = msgTerminal
	}
	return s.store.FailJob(ctx, item.ID, status, message)
}

func (s *Service) ensurePrefetch(ctx context.Context, item *job) error {
	count, err := s.store.CountPrefetch(ctx, item.ID)
	if err != nil {
		return err
	}
	if count > 0 {
		msg := item.ProgressMessage
		if msg == "" {
			msg = "cards=" + strconv.Itoa(count) + "|latest="
		}
		if !strings.Contains(msg, "complete=1") {
			msg = msg + "|complete=1"
			_ = s.store.UpdateJobProgress(ctx, item.ID, msg)
		}
		return nil
	}
	nodes, err := s.store.MapNodes(ctx, item.PackID)
	if err != nil {
		return err
	}
	return s.runPrefetch(ctx, item, filterJob(nodes, item.ID))
}

func (s *Service) runPrefetch(ctx context.Context, item *job, nodes []mapNode) error {
	selected := selectPoints(nodes)
	if len(selected) == 0 {
		return s.markCardsComplete(ctx, item.ID, 0, "")
	}
	total := 0
	var latest string
	mode := s.learningModeOf(item)
	ctx, target := s.withImportSettings(ctx, item.ID)
	for _, node := range selected {
		if target != nil && *target > 0 && total >= *target {
			break
		}
		materials, _ := s.practiceMaterialsForNode(ctx, item.PackID, node.MaterialID)
		title := strings.TrimSpace(node.Title)
		if title != "" {
			s.noteThinking(ctx, item.ID, "正在为「"+title+"」生成题卡…")
		} else {
			s.noteThinking(ctx, item.ID, "正在准备生成题卡…")
		}
		out, err := s.runtime.RunS02(ctx, airuntime.S02Input{
			Nodes:         []airuntime.NodeRef{{ID: node.ID, Title: node.Title}},
			PackID:        item.PackID,
			JobID:         item.ID,
			LearningMode:  mode,
			Materials:     materials,
			QuestionLimit: prefetchLimit(target, total),
		})
		if err != nil {
			// Prefetch does not gate map_ready. A failed S02 leaves the map enterable.
			return s.markCardsComplete(ctx, item.ID, total, latest)
		}
		rows := make([]prefetchRow, 0, len(out.Questions))
		for i, question := range out.Questions {
			if question.Stem == "" {
				continue
			}
			nodeID := question.NodeID
			if nodeID == "" {
				nodeID = node.ID
			}
			rows = append(rows, prefetchRow{
				ID:       newID("pre_"),
				PackID:   item.PackID,
				JobID:    item.ID,
				NodeID:   nodeID,
				Stem:     question.Stem,
				Position: total + i,
			})
			latest = question.Stem
		}
		if len(rows) == 0 {
			if title != "" {
				s.replaceThinkingTail(ctx, item.ID, "「"+title+"」没有找到可出题的内容，已跳过")
			} else {
				s.replaceThinkingTail(ctx, item.ID, "有知识点没有找到可出题的内容，已跳过")
			}
			continue
		}
		_ = s.store.InsertPrefetch(ctx, rows)
		if title != "" {
			s.replaceThinkingTail(ctx, item.ID, "已为「"+title+"」生成 "+strconv.Itoa(len(rows))+" 张题卡")
		} else {
			s.replaceThinkingTail(ctx, item.ID, "已为这个知识点生成题卡")
		}
		total += len(rows)
		msg := "cards=" + strconv.Itoa(total) + "|latest=" + latest
		_ = s.store.UpdateJobProgress(ctx, item.ID, msg)
	}
	s.trimImportPrefetch(ctx, item.ID)
	if n, err := s.store.CountPrefetch(ctx, item.ID); err == nil {
		total = n
	}
	return s.markCardsComplete(ctx, item.ID, total, latest)
}

func (s *Service) markCardsComplete(ctx context.Context, jobID string, total int, latest string) error {
	msg := "cards=" + strconv.Itoa(total) + "|latest=" + latest + "|complete=1"
	return s.store.UpdateJobProgress(ctx, jobID, msg)
}

func (s *Service) TestingMapEnterable(ctx context.Context, packID string) (bool, error) {
	nodes, err := s.store.MapNodes(ctx, packID)
	if err != nil {
		return false, err
	}
	return enterableNodes(nodes), nil
}

// TestingPrefetchCount returns stored S02 stems for a job. It is not an HTTP route.
func (s *Service) TestingPrefetchCount(ctx context.Context, jobID string) (int, error) {
	return s.store.CountPrefetch(ctx, jobID)
}

// TestingMaterialKey returns the server-side object key. It is not an HTTP route.
func (s *Service) TestingMaterialKey(ctx context.Context, materialID string) (string, error) {
	mat, err := s.store.FindMaterial(ctx, materialID)
	if err != nil || mat == nil {
		return "", err
	}
	return mat.ObjectKey, nil
}

func decodeQueued(payload []byte, dest *queuedJob) error {
	if len(payload) == 0 || len(payload) > maxBodyBytes {
		return errors.New("payload")
	}
	return json.Unmarshal(payload, dest)
}

func flattenMap(tree airuntime.MapTree, item *job) []mapNode {
	var nodes []mapNode
	position := 0
	for _, catalog := range tree.Catalogs {
		catalogID := newID("node_")
		nodes = append(nodes, mapNode{
			ID: catalogID, PackID: item.PackID, JobID: item.ID,
			Kind: "catalog", Title: strings.TrimSpace(catalog.Title), Position: position,
		})
		position++
		for _, chapter := range catalog.Chapters {
			chapterID := newID("node_")
			nodes = append(nodes, mapNode{
				ID: chapterID, PackID: item.PackID, JobID: item.ID, ParentID: catalogID,
				Kind: "chapter", Title: strings.TrimSpace(chapter.Title), Position: position,
			})
			position++
			for _, point := range chapter.Points {
				nodes = append(nodes, mapNode{
					ID: newID("node_"), PackID: item.PackID, JobID: item.ID, ParentID: chapterID,
					Kind: "point", Title: strings.TrimSpace(point.Title), Position: position,
				})
				position++
			}
		}
	}
	return nodes
}

func badNodeTitle(title string) bool {
	title = strings.TrimSpace(title)
	if title == "" || strings.ContainsAny(title, "\r\n") {
		return true
	}
	return utf8.RuneCountInString(title) > 80
}

func pruneMapNodes(nodes []mapNode) []mapNode {
	children := map[string][]mapNode{}
	for _, node := range nodes {
		switch node.Kind {
		case "catalog", "chapter", "point":
			children[node.ParentID] = append(children[node.ParentID], node)
		}
	}
	keep := map[string]bool{}
	for _, node := range nodes {
		if node.Kind != "catalog" || badNodeTitle(node.Title) {
			continue
		}
		for _, chapter := range children[node.ID] {
			if chapter.Kind != "chapter" || badNodeTitle(chapter.Title) {
				continue
			}
			for _, point := range children[chapter.ID] {
				if point.Kind != "point" || badNodeTitle(point.Title) {
					continue
				}
				keep[node.ID] = true
				keep[chapter.ID] = true
				keep[point.ID] = true
			}
		}
	}
	out := make([]mapNode, 0, len(keep))
	for _, node := range nodes {
		if keep[node.ID] {
			out = append(out, node)
		}
	}
	return out
}

// enterableNodes reports whether nodes contain at least one complete
// catalog → chapter → point path with valid titles. Bad sibling titles are
// skipped (aligned with airuntime.mapEnterable), not an immediate false.
func enterableNodes(nodes []mapNode) bool {
	children := map[string][]mapNode{}
	var catalogs []mapNode
	for _, node := range nodes {
		if badNodeTitle(node.Title) {
			continue
		}
		switch node.Kind {
		case "catalog":
			catalogs = append(catalogs, node)
		case "chapter", "point":
		default:
			continue
		}
		children[node.ParentID] = append(children[node.ParentID], node)
	}
	for _, catalog := range catalogs {
		for _, chapter := range children[catalog.ID] {
			if chapter.Kind != "chapter" || badNodeTitle(chapter.Title) {
				continue
			}
			for _, point := range children[chapter.ID] {
				if point.Kind == "point" && !badNodeTitle(point.Title) {
					return true
				}
			}
		}
	}
	return false
}

func selectPoints(nodes []mapNode) []mapNode {
	var points []mapNode
	for _, node := range nodes {
		if node.Kind == "point" {
			points = append(points, node)
		}
	}
	sort.Slice(points, func(i, j int) bool {
		if points[i].Position == points[j].Position {
			return points[i].ID < points[j].ID
		}
		return points[i].Position < points[j].Position
	})
	var out []mapNode
	for _, point := range points {
		if len(out) == 2 {
			break
		}
		out = append(out, point)
	}
	return out
}

func filterJob(nodes []mapNode, jobID string) []mapNode {
	var out []mapNode
	for _, node := range nodes {
		if node.JobID == jobID {
			out = append(out, node)
		}
	}
	return out
}

// orderMaterialsForMap returns materials oldest first so the merged map follows
// the order the learner captured or uploaded them. ListMaterials is newest
// first (for the material list), which would otherwise reverse the map.
func orderMaterialsForMap(materials []material) []material {
	out := append([]material(nil), materials...)
	sort.SliceStable(out, func(i, j int) bool {
		if out[i].CreatedAt.Equal(out[j].CreatedAt) {
			return out[i].ID < out[j].ID
		}
		return out[i].CreatedAt.Before(out[j].CreatedAt)
	})
	return out
}

// s01ImageURL returns a signed GET URL for an image material, or "" for other
// media / presign failure (the provider then falls back to base64 bytes).
func (s *Service) s01ImageURL(ctx context.Context, m material) string {
	if !strings.HasPrefix(m.ContentType, "image/") {
		return ""
	}
	u, _, err := s.blobs.PresignGet(ctx, m.ObjectKey)
	if err != nil {
		return ""
	}
	return u
}

func mapTreeTitles(tree airuntime.MapTree) []string {
	var titles []string
	for _, catalog := range tree.Catalogs {
		if t := strings.TrimSpace(catalog.Title); t != "" {
			titles = append(titles, t)
		}
		for _, chapter := range catalog.Chapters {
			if t := strings.TrimSpace(chapter.Title); t != "" {
				titles = append(titles, t)
			}
			for _, point := range chapter.Points {
				if t := strings.TrimSpace(point.Title); t != "" {
					titles = append(titles, t)
				}
			}
		}
	}
	return titles
}

// assignMaterialSources tags each node with the material that produced its title.
func assignMaterialSources(nodes []mapNode, source map[string]string) {
	for i := range nodes {
		if id := source[strings.TrimSpace(nodes[i].Title)]; id != "" {
			nodes[i].MaterialID = id
		}
	}
}

func (s *Service) runS01LearningPack(ctx context.Context, item *job, primary *material, primaryBody []byte, mode string) (airuntime.S01Output, map[string]string, error) {
	materials, err := s.store.ListMaterials(ctx, item.PackID)
	if err != nil {
		return airuntime.S01Output{}, nil, err
	}
	if len(materials) == 0 {
		materials = []material{*primary}
	}
	// 按材料上传先后排序：地图的 catalog/chapter/point 顺序要与材料页序一致。
	materials = orderMaterialsForMap(materials)
	// 多份材料（如 AI 聊天一次传的几张照片）先通览全部照片识别大纲章节，
	// 再按章节/小节生成地图：一次 S01 带上全部材料，跨照片的同一章节/小节
	// 合并成一个节点，不按照片边界切碎。
	if len(materials) > 1 {
		inputs := make([]airuntime.S02Material, 0, len(materials))
		for _, m := range materials {
			body := primaryBody
			if m.ID != primary.ID {
				b, found, readErr := readMaterialBody(ctx, s.blobs, m)
				if readErr != nil || !found || len(b) == 0 || int64(len(b)) != m.ByteSize {
					return airuntime.S01Output{}, nil, errors.New("materials not ready")
				}
				body = b
			}
			if body == nil {
				return airuntime.S01Output{}, nil, errors.New("materials not ready")
			}
			inputs = append(inputs, airuntime.S02Material{
				ContentType: m.ContentType,
				Body:        body,
				URL:         s.s01ImageURL(ctx, m),
			})
		}
		var out airuntime.S01Output
		var runErr error
		for attempt := 0; attempt < 2; attempt++ {
			out, runErr = s.runtime.RunS01(ctx, airuntime.S01Input{
				ContentType:  primary.ContentType,
				Body:         primaryBody,
				Materials:    inputs,
				PackID:       item.PackID,
				JobID:        item.ID,
				LearningMode: mode,
			})
			if runErr == nil || errors.Is(runErr, airuntime.ErrLedger) {
				break
			}
		}
		if runErr != nil {
			return airuntime.S01Output{}, nil, runErr
		}
		// 大纲节点来自全部照片，无法归到单张素材；留空让题卡生成读到整包材料，
		// 这样跨多张照片的章节/小节都能拿到完整内容。
		return out, map[string]string{}, nil
	}
	body := primaryBody
	if body == nil {
		return airuntime.S01Output{}, nil, errors.New("materials not ready")
	}
	var out airuntime.S01Output
	var runErr error
	for attempt := 0; attempt < 2; attempt++ {
		out, runErr = s.runtime.RunS01(ctx, airuntime.S01Input{
			ContentType:  primary.ContentType,
			Body:         body,
			URL:          s.s01ImageURL(ctx, *primary),
			PackID:       item.PackID,
			JobID:        item.ID,
			LearningMode: mode,
		})
		if runErr == nil || errors.Is(runErr, airuntime.ErrLedger) {
			break
		}
	}
	if runErr != nil {
		return airuntime.S01Output{}, nil, runErr
	}
	source := map[string]string{}
	for _, title := range mapTreeTitles(out.Map) {
		source[title] = primary.ID
	}
	return out, source, nil
}

func readMaterialBody(ctx context.Context, blobs Blobs, m material) ([]byte, bool, error) {
	var lastErr error
	for attempt := 0; attempt < 5; attempt++ {
		b, found, err := blobs.Read(ctx, m.ObjectKey)
		if err != nil {
			lastErr = err
		} else if found && len(b) > 0 && int64(len(b)) == m.ByteSize {
			return b, true, nil
		}
		select {
		case <-ctx.Done():
			return nil, false, ctx.Err()
		case <-time.After(200 * time.Millisecond):
		}
	}
	if lastErr != nil {
		return nil, false, lastErr
	}
	return nil, false, nil
}

func mergeLearningMaps(a, b airuntime.MapTree) airuntime.MapTree {
	if len(a.Catalogs) == 0 {
		return normalizeMergedMap(b)
	}
	if len(b.Catalogs) == 0 {
		return normalizeMergedMap(a)
	}
	out := a
	out.Catalogs = append(append([]airuntime.Catalog{}, a.Catalogs...), b.Catalogs...)
	return normalizeMergedMap(out)
}

// normalizeMergedMap merges same-titled catalogs/chapters, drops duplicate point
// titles, and folds short diagram box labels into a parent point in the same
// chapter so architecture-diagram tags do not become separate practice targets.
// Folded labels are not stored as their own points; pack materials still reach
// the surviving parent point during practice generation.
func normalizeMergedMap(tree airuntime.MapTree) airuntime.MapTree {
	type chapterAcc struct {
		title  string
		points []string
	}
	type catalogAcc struct {
		title    string
		chapters []chapterAcc
	}
	var catalogs []catalogAcc
	catalogIndex := map[string]int{}
	for _, catalog := range tree.Catalogs {
		ct := strings.TrimSpace(catalog.Title)
		if ct == "" {
			continue
		}
		ci, ok := catalogIndex[ct]
		if !ok {
			ci = len(catalogs)
			catalogIndex[ct] = ci
			catalogs = append(catalogs, catalogAcc{title: ct})
		}
		chapterIndex := map[string]int{}
		for i, ch := range catalogs[ci].chapters {
			chapterIndex[ch.title] = i
		}
		for _, chapter := range catalog.Chapters {
			ht := strings.TrimSpace(chapter.Title)
			if ht == "" {
				continue
			}
			hi, ok := chapterIndex[ht]
			if !ok {
				hi = len(catalogs[ci].chapters)
				chapterIndex[ht] = hi
				catalogs[ci].chapters = append(catalogs[ci].chapters, chapterAcc{title: ht})
			}
			seenPoint := map[string]bool{}
			for _, p := range catalogs[ci].chapters[hi].points {
				seenPoint[normalizePointTitle(p)] = true
			}
			for _, point := range chapter.Points {
				pt := strings.TrimSpace(point.Title)
				key := normalizePointTitle(pt)
				if pt == "" || key == "" || seenPoint[key] {
					continue
				}
				seenPoint[key] = true
				catalogs[ci].chapters[hi].points = append(catalogs[ci].chapters[hi].points, pt)
			}
		}
	}
	seenGlobal := map[string]bool{}
	out := airuntime.MapTree{}
	for _, catalog := range catalogs {
		c := airuntime.Catalog{Title: catalog.title}
		for _, chapter := range catalog.chapters {
			points := foldBoxLabelPoints(chapter.title, chapter.points)
			kept := make([]airuntime.Point, 0, len(points))
			for _, title := range points {
				key := normalizePointTitle(title)
				if key == "" || seenGlobal[key] {
					continue
				}
				seenGlobal[key] = true
				kept = append(kept, airuntime.Point{Title: title})
			}
			if len(kept) == 0 {
				continue
			}
			c.Chapters = append(c.Chapters, airuntime.Chapter{Title: chapter.title, Points: kept})
		}
		if len(c.Chapters) > 0 {
			out.Catalogs = append(out.Catalogs, c)
		}
	}
	return out
}

func normalizePointTitle(title string) string {
	return strings.ToLower(strings.Join(strings.Fields(strings.TrimSpace(title)), " "))
}

func foldBoxLabelPoints(chapterTitle string, points []string) []string {
	if len(points) <= 1 {
		return points
	}
	longest := 0
	for _, title := range points {
		n := utf8.RuneCountInString(title)
		if n > longest {
			longest = n
		}
	}
	keep := make([]string, 0, len(points))
	folded := false
	for _, title := range points {
		if shouldFoldBoxLabel(chapterTitle, title, points, longest) {
			folded = true
			continue
		}
		keep = append(keep, title)
	}
	if len(keep) > 0 {
		return keep
	}
	if folded {
		parent := strings.TrimSpace(chapterTitle)
		if parent != "" {
			return []string{parent}
		}
	}
	return points
}

func shouldFoldBoxLabel(chapterTitle, title string, siblings []string, longestSibling int) bool {
	title = strings.TrimSpace(title)
	n := utf8.RuneCountInString(title)
	if n == 0 || n > 12 {
		return false
	}
	if strings.ContainsAny(title, "。；;！!？?，,") {
		return false
	}
	// Only fold short labels when the chapter has a longer substantive point.
	if longestSibling <= n {
		return false
	}
	normChapter := normalizePointTitle(chapterTitle)
	normTitle := normalizePointTitle(title)
	if normTitle != "" && strings.Contains(normChapter, normTitle) && normChapter != normTitle {
		return true
	}
	for _, sibling := range siblings {
		sib := strings.TrimSpace(sibling)
		if sib == "" || normalizePointTitle(sib) == normTitle {
			continue
		}
		if utf8.RuneCountInString(sib) <= n {
			continue
		}
		if strings.Contains(normalizePointTitle(sib), normTitle) {
			return true
		}
	}
	// Short mostly-ASCII diagram tags (LLM, DB, OSS, redis) beside a longer module point.
	if n <= 8 && isMostlyASCIIWord(title) && longestSibling >= 10 {
		return true
	}
	return false
}

func isMostlyASCIIWord(title string) bool {
	letters := 0
	for _, r := range title {
		if (r >= 'a' && r <= 'z') || (r >= 'A' && r <= 'Z') || (r >= '0' && r <= '9') || r == '_' || r == '-' {
			letters++
			continue
		}
		if r == ' ' {
			continue
		}
		return false
	}
	return letters > 0
}
