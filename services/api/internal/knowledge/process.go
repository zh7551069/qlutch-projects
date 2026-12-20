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
	var out airuntime.S01Output
	if mode != "" {
		out, err = s.runS01LearningPack(ctx, item, mat, body, mode)
	} else {
		out, err = s.runtime.RunS01(ctx, airuntime.S01Input{
			ContentType:  mat.ContentType,
			Body:         body,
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
	if !enterableNodes(nodes) {
		return s.store.FailJob(ctx, item.ID, statusFailedRetryable, msgRetryable)
	}
	if err := s.store.CommitMapReady(ctx, item.ID, item.UserID, nodes); err != nil {
		return err
	}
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
	materials, _ := s.practiceMaterials(ctx, item.PackID)
	for _, node := range selected {
		out, err := s.runtime.RunS02(ctx, airuntime.S02Input{
			Nodes:        []airuntime.NodeRef{{ID: node.ID, Title: node.Title}},
			PackID:       item.PackID,
			JobID:        item.ID,
			LearningMode: mode,
			Materials:    materials,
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
			continue
		}
		_ = s.store.InsertPrefetch(ctx, rows)
		total += len(rows)
		msg := "cards=" + strconv.Itoa(total) + "|latest=" + latest
		_ = s.store.UpdateJobProgress(ctx, item.ID, msg)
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

func selectPoints(nodes []mapNode) []airuntime.NodeRef {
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
	var out []airuntime.NodeRef
	for _, point := range points {
		if len(out) == 2 {
			break
		}
		out = append(out, airuntime.NodeRef{ID: point.ID, Title: point.Title})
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

func (s *Service) runS01LearningPack(ctx context.Context, item *job, primary *material, primaryBody []byte, mode string) (airuntime.S01Output, error) {
	materials, err := s.store.ListMaterials(ctx, item.PackID)
	if err != nil {
		return airuntime.S01Output{}, err
	}
	if len(materials) == 0 {
		materials = []material{*primary}
	}
	var merged airuntime.MapTree
	var anyOK bool
	var notReady int
	for _, m := range materials {
		body := primaryBody
		if m.ID != primary.ID {
			b, found, readErr := readMaterialBody(ctx, s.blobs, m)
			if readErr != nil || !found || len(b) == 0 || int64(len(b)) != m.ByteSize {
				notReady++
				continue
			}
			body = b
		}
		if body == nil {
			notReady++
			continue
		}
		out, runErr := s.runtime.RunS01(ctx, airuntime.S01Input{
			ContentType:  m.ContentType,
			Body:         body,
			PackID:       item.PackID,
			JobID:        item.ID,
			LearningMode: mode,
		})
		if runErr != nil {
			if errors.Is(runErr, airuntime.ErrLedger) {
				return airuntime.S01Output{}, runErr
			}
			continue
		}
		merged = mergeLearningMaps(merged, out.Map)
		anyOK = true
	}
	if notReady > 0 {
		return airuntime.S01Output{}, errors.New("materials not ready")
	}
	if !anyOK {
		return s.runtime.RunS01(ctx, airuntime.S01Input{
			ContentType:  primary.ContentType,
			Body:         primaryBody,
			PackID:       item.PackID,
			JobID:        item.ID,
			LearningMode: mode,
		})
	}
	return airuntime.S01Output{Map: merged}, nil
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
		return b
	}
	if len(b.Catalogs) == 0 {
		return a
	}
	out := a
	out.Catalogs = append(append([]airuntime.Catalog{}, a.Catalogs...), b.Catalogs...)
	return out
}
