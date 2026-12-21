package knowledge

import (
	"context"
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

// HomeContinue is one 接着练 row. Progress is 0–100 from stored crystal
// states, or from the answers already saved on an in-progress practice
// session when that session is further along. Packs with no practice
// progress are omitted.
type HomeContinue struct {
	PackID   string
	Title    string
	Activity string
	Progress int
	Crystal  string
	ResumeID string
}

// LearnerHomePacks reads the learner's packs and any real continue-practice
// rows. An unknown user id returns empty slices. The lists are capped at
// homePackLimit and are never nil.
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
	if len(rows) > homePackLimit {
		rows = rows[:homePackLimit]
	}
	for _, row := range rows {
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
		if item, ok := continueFrom(row.ID, title, nodes, session); ok {
			continues = append(continues, item)
		}
	}
	return packs, continues, nil
}

func continueFrom(packID, title string, nodes []mapNode, session *practiceSession) (HomeContinue, bool) {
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
		// 与知识包详情页 progress_percent 同口径：按去重后的答对卡数计，
		// 答错重答的尝试不抬高进度。Answers 会对每次判定追加一条。
		sessionCards := make([]string, 0, len(session.Cards))
		for _, card := range session.Cards {
			sessionCards = append(sessionCards, card.ID)
		}
		sessionPercent := progressFloor(progressCorrectCount(sessionCards, session.Answers), len(session.Cards))
		if sessionPercent > percent {
			percent = sessionPercent
		}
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
	activity := ""
	chapter := chapterOf(nodes, current)
	if chapter == "" && current == "" {
		chapter = chapterOf(nodes, points[len(points)-1].ID)
	}
	if chapter != "" {
		activity = "练习 · " + chapter
	}
	return HomeContinue{
		PackID:   packID,
		Title:    title,
		Activity: activity,
		Progress: percent,
		Crystal:  crystal,
		ResumeID: resume,
	}, true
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
