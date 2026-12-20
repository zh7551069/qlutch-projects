package knowledge

import "context"

// practiceTrimGroup holds the cards of one knowledge point, in generation order.
type practiceTrimGroup struct {
	nodeID string
	cards  []practiceCard
}

// selectPracticeCardsToDrop decides which cards to drop so the pack total is at
// most cap. fresh marks cards generated in this run; cards that already existed
// are dropped last.
//
//   - cap >= number of points that have cards: every such point keeps at least
//     one card; extra cards are removed from the point that currently has the
//     most cards.
//   - cap < number of points that have cards: full coverage is impossible. The
//     first cap points (generation order, points with pre-existing cards first)
//     keep one card each and the other points lose their cards.
func selectPracticeCardsToDrop(groups []practiceTrimGroup, cap int, fresh map[string]bool) []string {
	if cap <= 0 {
		return nil
	}
	total := 0
	covered := 0
	for _, g := range groups {
		total += len(g.cards)
		if len(g.cards) > 0 {
			covered++
		}
	}
	if total <= cap {
		return nil
	}
	var drop []string
	work := make([][]practiceCard, len(groups))
	for i, g := range groups {
		work[i] = append([]practiceCard(nil), g.cards...)
	}
	removeAt := func(i, j int) {
		drop = append(drop, work[i][j].ID)
		work[i] = append(work[i][:j], work[i][j+1:]...)
		total--
	}
	// Index of the card to drop within a point: the last fresh card, else the last card.
	dropIndex := func(cards []practiceCard) int {
		for j := len(cards) - 1; j >= 0; j-- {
			if fresh[cards[j].ID] {
				return j
			}
		}
		return len(cards) - 1
	}
	hasExisting := func(cards []practiceCard) bool {
		for _, c := range cards {
			if !fresh[c.ID] {
				return true
			}
		}
		return false
	}

	if cap >= covered {
		for total > cap {
			best := -1
			for i := range work {
				if len(work[i]) < 2 {
					continue
				}
				if best == -1 || len(work[i]) > len(work[best]) {
					best = i
				}
			}
			if best == -1 {
				break
			}
			removeAt(best, dropIndex(work[best]))
		}
		return drop
	}

	// Not enough room for one card per covered point.
	order := make([]int, 0, len(work))
	for i := range work {
		if len(work[i]) > 0 && hasExisting(work[i]) {
			order = append(order, i)
		}
	}
	for i := range work {
		if len(work[i]) > 0 && !hasExisting(work[i]) {
			order = append(order, i)
		}
	}
	keep := map[int]bool{}
	for k, i := range order {
		if k < cap {
			keep[i] = true
		}
	}
	for i := range work {
		if len(work[i]) == 0 {
			continue
		}
		if !keep[i] {
			for len(work[i]) > 0 {
				removeAt(i, dropIndex(work[i]))
			}
			continue
		}
		for len(work[i]) > 1 {
			removeAt(i, dropIndex(work[i]))
		}
	}
	return drop
}

// trimPracticePackToCap reloads the pack cards after every point was generated
// and deletes cards beyond the manual cap. It returns the updated counts.
func (s *Service) trimPracticePackToCap(ctx context.Context, job practiceGenJob, targets []mapNode, fresh map[string]bool) ([]practiceNodeCount, int, error) {
	groups := make([]practiceTrimGroup, 0, len(targets))
	for _, node := range targets {
		cards, err := s.store.ListPracticeCards(ctx, job.PackID, node.ID)
		if err != nil {
			return nil, 0, err
		}
		groups = append(groups, practiceTrimGroup{nodeID: node.ID, cards: cards})
	}
	drop := selectPracticeCardsToDrop(groups, job.TargetCards, fresh)
	if len(drop) > 0 {
		s.mu.Lock()
		err := s.store.DeletePracticeCards(ctx, job.PackID, drop)
		s.mu.Unlock()
		if err != nil {
			return nil, 0, err
		}
	}
	dropped := map[string]bool{}
	for _, id := range drop {
		dropped[id] = true
	}
	counts := make([]practiceNodeCount, 0, len(groups))
	saved := 0
	for _, g := range groups {
		kept := 0
		for _, c := range g.cards {
			if !dropped[c.ID] {
				kept++
			}
		}
		saved += kept
		counts = append(counts, practiceNodeCount{NodeID: g.nodeID, ExamPointCount: kept, PracticeCardCount: kept})
	}
	return counts, saved, nil
}
