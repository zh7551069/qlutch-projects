package knowledge

import (
	"context"
	"encoding/json"
	"sort"
	"strconv"
	"time"
)

const homePackLimit = 20

// HomePack is one owned pack for GET /v1/home. ExamPointCount is the number
// of map points already stored. It is not a manuscript sample.
type HomePack struct {
	ID             string
	Title          string
	ExamPointCount int
	MapReady       bool
}

const (
	homeContinueKindPack   = "pack"
	homeContinueKindCourse = "course"
)

// HomeContinue is one continue row. Kind is pack or course. Progress is 0-100.
// Pack rows omit progress <= 0. Course rows include progress 0 when not deleted.
type HomeContinue struct {
	Kind      string
	PackID    string
	CourseID  string
	NodeID    string
	Title     string
	Activity  string
	Progress  int
	Crystal   string
	ResumeID  string
	CreatedAt time.Time
}

// LearnerHomePacks reads the learner's packs and continue-practice rows.
// knowledge_packs keep ListPacks order and the first homePackLimit rows.
// study_continue merges practiced packs with undeleted step courses, sorts by
// created_at descending, then takes homePackLimit.
func (s *Service) LearnerHomePacks(ctx context.Context, userID string) ([]HomePack, []HomeContinue, error) {
	packs := []HomePack{}
	continues := []HomeContinue{}
	if s == nil || userID == "" {
		return packs, continues, nil
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	rows, err := s.store.ListPacks(ctx, userID)
	if err != nil {
		return nil, nil, err
	}
	session, err := s.store.ActivePracticeSession(ctx, userID)
	if err != nil {
		return nil, nil, err
	}
	packRows := rows
	if len(packRows) > homePackLimit {
		packRows = packRows[:homePackLimit]
	}
	for _, row := range packRows {
		nodes, err := s.store.MapNodes(ctx, row.ID)
		if err != nil {
			return nil, nil, err
		}
		title := packTitleWithOverride(row.Title, nodes)
		points := 0
		for _, node := range nodes {
			if node.Kind == "point" {
				points++
			}
		}
		packs = append(packs, HomePack{
			ID:             row.ID,
			Title:          title,
			ExamPointCount: points,
			MapReady:       enterableNodes(nodes),
		})
	}

	merged := make([]HomeContinue, 0)
	for _, row := range rows {
		nodes, err := s.store.MapNodes(ctx, row.ID)
		if err != nil {
			return nil, nil, err
		}
		title := packTitleWithOverride(row.Title, nodes)
		if item, ok := continueFrom(row.ID, title, nodes, session, row.CreatedAt); ok {
			merged = append(merged, item)
		}
	}
	courses, err := s.store.ListStepCoursesByUser(ctx, userID)
	if err != nil {
		return nil, nil, err
	}
	for _, course := range courses {
		item, ok := continueFromCourse(course)
		if !ok {
			continue
		}
		merged = append(merged, item)
	}
	sort.SliceStable(merged, func(i, j int) bool {
		if merged[i].CreatedAt.Equal(merged[j].CreatedAt) {
			if merged[i].CourseID != merged[j].CourseID {
				return merged[i].CourseID > merged[j].CourseID
			}
			return merged[i].PackID > merged[j].PackID
		}
		return merged[i].CreatedAt.After(merged[j].CreatedAt)
	})
	if len(merged) > homePackLimit {
		merged = merged[:homePackLimit]
	}
	return packs, merged, nil
}

func continueFrom(packID, title string, nodes []mapNode, session *practiceSession, createdAt time.Time) (HomeContinue, bool) {
	points := make([]mapNode, 0)
	for _, node := range nodes {
		if node.Kind == "point" {
			points = append(points, node)
		}
	}
	if len(points) == 0 {
		return HomeContinue{}, false
	}
	sum := 0
	for _, point := range points {
		sum += crystalWeight(crystalOrUnlearned(point))
	}
	percent := sum / len(points)
	current := currentPointID(nodes)
	crystal := ""
	if current != "" {
		for _, point := range points {
			if point.ID == current {
				crystal = crystalOrUnlearned(point)
				break
			}
		}
	} else if percent == 100 {
		crystal = crystalMastered
	}
	resume := ""
	if session != nil && session.PackID == packID && session.Status != "completed" && len(session.Cards) > 0 && len(session.Answers) > 0 {
		resume = session.ID
		if session.Crystal != "" {
			crystal = session.Crystal
		}
	}
	if percent <= 0 {
		return HomeContinue{}, false
	}
	if percent > 100 {
		percent = 100
	}
	return HomeContinue{
		Kind:      homeContinueKindPack,
		PackID:    packID,
		Title:     title,
		Activity:  "\u5237\u9898\u5361\u7ec3\u4e60",
		Progress:  percent,
		Crystal:   crystal,
		ResumeID:  resume,
		CreatedAt: createdAt,
	}, true
}

func continueFromCourse(row stepCourseRow) (HomeContinue, bool) {
	if row.DeletedAt != nil {
		return HomeContinue{}, false
	}
	title := row.CourseTitle
	if title == "" {
		title = "\u5206\u6b65\u8bfe\u7a0b"
	}
	percent := stepCourseProgressPercent(row.ContentJSON, row.ProgressJSON, row.DeletedStepIndexes)
	if percent < 0 {
		percent = 0
	}
	if percent > 100 {
		percent = 100
	}
	return HomeContinue{
		Kind:      homeContinueKindCourse,
		PackID:    row.PackID,
		CourseID:  row.ID,
		NodeID:    row.NodeID,
		Title:     title,
		Activity:  "\u5206\u6b65\u8bfe\u7a0b\u5b66\u4e60",
		Progress:  percent,
		CreatedAt: row.CreatedAt,
	}, true
}

func stepCourseProgressPercent(contentJSON, progressJSON, deletedJSON json.RawMessage) int {
	var content stepCourseContent
	if len(contentJSON) > 0 {
		_ = json.Unmarshal(contentJSON, &content)
	}
	var progress stepCourseProgress
	if len(progressJSON) > 0 {
		_ = json.Unmarshal(progressJSON, &progress)
	}
	deleted := map[int]struct{}{}
	if len(deletedJSON) > 0 {
		var indexes []int
		if json.Unmarshal(deletedJSON, &indexes) == nil {
			for _, idx := range indexes {
				deleted[idx] = struct{}{}
			}
		}
	}
	learned := map[string]struct{}{}
	for _, key := range progress.LearnedExplains {
		learned[key] = struct{}{}
	}
	practiced := map[string]struct{}{}
	for _, key := range progress.PracticedQuestions {
		practiced[key] = struct{}{}
	}
	total := 0
	done := 0
	for _, step := range content.Steps {
		if _, skip := deleted[step.Index]; skip {
			continue
		}
		total++
		explainKey := "step:" + strconv.Itoa(step.Index)
		if _, ok := learned[explainKey]; ok {
			done++
		}
		for qi := range step.Questions {
			total++
			qKey := "step:" + strconv.Itoa(step.Index) + ":q:" + strconv.Itoa(qi)
			if _, ok := practiced[qKey]; ok {
				done++
			}
		}
	}
	if total == 0 {
		return 0
	}
	return (done * 100) / total
}

func crystalWeight(state string) int {
	switch state {
	case crystalMastered:
		return 100
	case crystalHalfCleared:
		return 50
	case crystalDusty:
		return 25
	default:
		return 0
	}
}

func chapterOf(nodes []mapNode, pointID string) string {
	if pointID == "" {
		return ""
	}
	parent := ""
	for _, node := range nodes {
		if node.ID == pointID {
			parent = node.ParentID
			break
		}
	}
	if parent == "" {
		return ""
	}
	for _, node := range nodes {
		if node.ID == parent && node.Kind == "chapter" {
			return node.Title
		}
	}
	return ""
}
