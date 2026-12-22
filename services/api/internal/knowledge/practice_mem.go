package knowledge

import (
	"context"
	"time"
)

func practiceQuotaKey(userID, day string) string { return userID + "\n" + day }

func (m *memoryStore) ListPracticeCards(_ context.Context, packID, nodeID string) ([]practiceCard, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	out := make([]practiceCard, 0)
	for _, card := range m.pcards {
		if card.PackID != packID {
			continue
		}
		if nodeID != "" && card.NodeID != nodeID {
			continue
		}
		out = append(out, card)
	}
	sortPracticeCards(out)
	return clonePracticeCards(out), nil
}

func sortPracticeCards(cards []practiceCard) {
	for i := 1; i < len(cards); i++ {
		item := cards[i]
		j := i
		for j > 0 && (cards[j-1].Position > item.Position || (cards[j-1].Position == item.Position && cards[j-1].ID > item.ID)) {
			cards[j] = cards[j-1]
			j--
		}
		cards[j] = item
	}
}

func (m *memoryStore) FindPracticeGen(_ context.Context, jobID string) (*practiceGenJob, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	return clonePracticeGen(m.pgens[jobID]), nil
}

func (m *memoryStore) ActivePracticeGen(_ context.Context, packID string) (*practiceGenJob, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	for _, job := range m.pgens {
		if job != nil && job.PackID == packID && !job.Background && (job.Status == "accepted" || job.Status == "running") {
			return clonePracticeGen(job), nil
		}
	}
	return nil, nil
}

func (m *memoryStore) ActivePracticeGenAny(_ context.Context, packID string) (*practiceGenJob, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	for _, job := range m.pgens {
		if job != nil && job.PackID == packID && (job.Status == "accepted" || job.Status == "running") {
			return clonePracticeGen(job), nil
		}
	}
	return nil, nil
}

func (m *memoryStore) LatestSucceededPracticeGen(_ context.Context, packID string) (*practiceGenJob, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	var best *practiceGenJob
	for _, job := range m.pgens {
		if job == nil || job.PackID != packID || job.Status != "succeeded" {
			continue
		}
		if best == nil || job.CreatedAt.After(best.CreatedAt) || (job.CreatedAt.Equal(best.CreatedAt) && job.ID > best.ID) {
			best = job
		}
	}
	return clonePracticeGen(best), nil
}

func (m *memoryStore) SavePracticeGen(_ context.Context, job practiceGenJob, cards []practiceCard, idem *practiceIdem) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	if _, ok := m.pgens[job.ID]; ok {
		return errConflict
	}
	for _, card := range cards {
		for _, existing := range m.pcards {
			if existing.ID == card.ID {
				return errConflict
			}
		}
	}
	stored := job
	if stored.Counts == nil {
		stored.Counts = []practiceNodeCount{}
	}
	m.pgens[job.ID] = &stored
	m.pcards = append(m.pcards, clonePracticeCards(cards)...)
	nodes := m.maps[job.PackID]
	for _, count := range job.Counts {
		for i := range nodes {
			if nodes[i].ID == count.NodeID {
				nodes[i].PracticeCardCount = count.PracticeCardCount
			}
		}
	}
	m.maps[job.PackID] = nodes
	return m.savePracticeIdemLocked(idem)
}

func (m *memoryStore) UpdatePracticeGen(_ context.Context, job practiceGenJob) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	if m.pgens[job.ID] == nil {
		return errNotFound
	}
	if !practiceGenActive(m.pgens[job.ID].Status) {
		return errPracticeGenClosed
	}
	stored := job
	if stored.Counts == nil {
		stored.Counts = []practiceNodeCount{}
	}
	m.pgens[job.ID] = clonePracticeGen(&stored)
	m.applyPracticeNodeCountsLocked(job)
	return nil
}

func (m *memoryStore) AppendPracticeCards(_ context.Context, job practiceGenJob, cards []practiceCard) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	if m.pgens[job.ID] == nil {
		return errNotFound
	}
	if !practiceGenActive(m.pgens[job.ID].Status) {
		return errPracticeGenClosed
	}
	for _, card := range cards {
		for _, existing := range m.pcards {
			if existing.ID == card.ID {
				return errConflict
			}
		}
	}
	stored := job
	if stored.Counts == nil {
		stored.Counts = []practiceNodeCount{}
	}
	m.pgens[job.ID] = clonePracticeGen(&stored)
	m.pcards = append(m.pcards, clonePracticeCards(cards)...)
	m.applyPracticeNodeCountsLocked(job)
	return nil
}

func (m *memoryStore) applyPracticeNodeCountsLocked(job practiceGenJob) {
	nodes := m.maps[job.PackID]
	for _, count := range job.Counts {
		for i := range nodes {
			if nodes[i].ID == count.NodeID {
				nodes[i].PracticeCardCount = count.PracticeCardCount
			}
		}
	}
	m.maps[job.PackID] = nodes
}

func (m *memoryStore) ListPracticeSessionsForPack(_ context.Context, userID, packID string) ([]practiceSession, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	out := make([]practiceSession, 0)
	for _, session := range m.psessions {
		if session == nil || session.UserID != userID || session.PackID != packID {
			continue
		}
		cloned := clonePracticeSession(session)
		if cloned == nil {
			continue
		}
		out = append(out, *cloned)
	}
	return out, nil
}

func (m *memoryStore) ActivePracticeSession(_ context.Context, userID string) (*practiceSession, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	for _, session := range m.psessions {
		if session != nil && session.UserID == userID && session.Status != "completed" {
			return clonePracticeSession(session), nil
		}
	}
	return nil, nil
}

func (m *memoryStore) FindPracticeSession(_ context.Context, sessionID string) (*practiceSession, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	return clonePracticeSession(m.psessions[sessionID]), nil
}

func (m *memoryStore) PracticeQuota(_ context.Context, userID, day string) (practiceQuota, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	return m.pquota[practiceQuotaKey(userID, day)], nil
}

func (m *memoryStore) FocusEnds(_ context.Context, userID string) (*time.Time, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	ends, ok := m.pfocus[userID]
	if !ok {
		return nil, nil
	}
	copied := ends
	return &copied, nil
}

func (m *memoryStore) CreatePracticeSession(_ context.Context, session practiceSession, day string, limit int, idem *practiceIdem) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	for _, existing := range m.psessions {
		if existing != nil && existing.UserID == session.UserID && existing.Status != "completed" {
			return errConflict
		}
	}
	// 开局不记 practice_used。day、limit 仍留给解答和提示的 SavePracticeSession。
	_ = day
	_ = limit
	if session.Hints == nil {
		session.Hints = map[string]string{}
	}
	if session.Solutions == nil {
		session.Solutions = map[string]string{}
	}
	m.psessions[session.ID] = clonePracticeSession(&session)
	return m.savePracticeIdemLocked(idem)
}

func (m *memoryStore) SavePracticeSession(_ context.Context, session practiceSession, day string, limit int, delta practiceQuota, focusEnds *time.Time, crystal string, idem *practiceIdem) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	return m.savePracticeSessionLocked(session, day, limit, delta, focusEnds, crystal, idem)
}

func (m *memoryStore) savePracticeSessionLocked(session practiceSession, day string, limit int, delta practiceQuota, focusEnds *time.Time, crystal string, idem *practiceIdem) error {
	if m.psessions[session.ID] == nil {
		return errNotFound
	}
	key := practiceQuotaKey(session.UserID, day)
	quota := m.pquota[key]
	if delta.Hint > 0 && quota.Hint+delta.Hint > limit {
		return errQuota
	}
	if delta.Solution > 0 && quota.Solution+delta.Solution > limit {
		return errQuota
	}
	if delta.Practice > 0 && quota.Practice+delta.Practice > limit {
		return errQuota
	}
	quota.Practice += delta.Practice
	quota.Hint += delta.Hint
	quota.Solution += delta.Solution
	m.pquota[key] = quota
	if focusEnds != nil {
		m.pfocus[session.UserID] = *focusEnds
	}
	if crystal != "" {
		nodes := m.maps[session.PackID]
		for i := range nodes {
			if nodes[i].ID == session.NodeID {
				nodes[i].CrystalState = crystal
			}
		}
		m.maps[session.PackID] = nodes
	}
	if session.Hints == nil {
		session.Hints = map[string]string{}
	}
	if session.Solutions == nil {
		session.Solutions = map[string]string{}
	}
	m.psessions[session.ID] = clonePracticeSession(&session)
	return m.savePracticeIdemLocked(idem)
}

func (m *memoryStore) FindPracticeIdem(_ context.Context, userID, op, key string, now time.Time) (*practiceIdem, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	row := m.pidem[idemKey(userID, op, key)]
	if row == nil {
		return nil, nil
	}
	if !row.Expires.After(now) {
		delete(m.pidem, idemKey(userID, op, key))
		return nil, nil
	}
	copied := *row
	copied.Body = append([]byte(nil), row.Body...)
	return &copied, nil
}

func (m *memoryStore) SavePracticeIdem(_ context.Context, userID, op, key string, row practiceIdem) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	row.UserID = userID
	row.Op = op
	row.Key = key
	return m.savePracticeIdemLocked(&row)
}

func (m *memoryStore) savePracticeIdemLocked(row *practiceIdem) error {
	if row == nil {
		return nil
	}
	copied := *row
	copied.Body = append([]byte(nil), row.Body...)
	m.pidem[idemKey(row.UserID, row.Op, row.Key)] = &copied
	return nil
}

func clonePracticeGen(in *practiceGenJob) *practiceGenJob {
	if in == nil {
		return nil
	}
	out := *in
	if in.Counts != nil {
		out.Counts = append([]practiceNodeCount(nil), in.Counts...)
	}
	return &out
}

func cloneWallet(in *economyWallet) *economyWallet {
	if in == nil {
		return nil
	}
	out := *in
	out.Pending = nil
	return &out
}

func (m *memoryStore) GetEconomyWallet(_ context.Context, userID string) (*economyWallet, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	return cloneWallet(m.wallets[userID]), nil
}

func (m *memoryStore) SaveEconomyWallet(ctx context.Context, wallet economyWallet) error {
	_, err := m.CommitEconomy(ctx, wallet, nil, nil, "", 0, practiceQuota{}, nil, "", nil)
	return err
}

func (m *memoryStore) CommitEconomy(_ context.Context, wallet economyWallet, entries []ledgerEntry, session *practiceSession, day string, limit int, delta practiceQuota, focusEnds *time.Time, crystal string, idem *practiceIdem) (int, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	if session != nil && m.psessions[session.ID] == nil {
		return 0, errNotFound
	}
	if session != nil {
		quota := m.pquota[practiceQuotaKey(session.UserID, day)]
		if delta.Hint > 0 && quota.Hint+delta.Hint > limit {
			return 0, errQuota
		}
		if delta.Solution > 0 && quota.Solution+delta.Solution > limit {
			return 0, errQuota
		}
		if delta.Practice > 0 && quota.Practice+delta.Practice > limit {
			return 0, errQuota
		}
	}
	for _, entry := range entries {
		if m.ledgers[ledgerKey(entry.UserID, entry.Source, entry.DedupeKey)] != nil {
			return 0, errConflict
		}
	}
	bumped, err := prepareWalletWrite(m.wallets[wallet.UserID], wallet)
	if err != nil {
		return 0, err
	}
	if session != nil {
		if err := m.savePracticeSessionLocked(*session, day, limit, delta, focusEnds, crystal, idem); err != nil {
			return 0, err
		}
	}
	for _, entry := range entries {
		stored := entry
		m.ledgers[ledgerKey(entry.UserID, entry.Source, entry.DedupeKey)] = &stored
	}
	m.wallets[wallet.UserID] = cloneWallet(&bumped)
	return bumped.Version, nil
}

func ledgerKey(userID, source, dedupe string) string {
	return userID + "\n" + source + "\n" + dedupe
}

func (m *memoryStore) FindLedgerByDedupe(_ context.Context, userID, source, dedupeKey string) (*ledgerEntry, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	entry := m.ledgers[ledgerKey(userID, source, dedupeKey)]
	if entry == nil {
		return nil, nil
	}
	out := *entry
	return &out, nil
}

func (m *memoryStore) SaveLedgerEntry(_ context.Context, entry ledgerEntry) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	key := ledgerKey(entry.UserID, entry.Source, entry.DedupeKey)
	if m.ledgers[key] != nil {
		return nil
	}
	stored := entry
	m.ledgers[key] = &stored
	return nil
}

func (m *memoryStore) DeletePracticeCards(_ context.Context, packID string, cardIDs []string) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	drop := map[string]bool{}
	for _, id := range cardIDs {
		drop[id] = true
	}
	kept := m.pcards[:0]
	for _, card := range m.pcards {
		if card.PackID == packID && drop[card.ID] {
			continue
		}
		kept = append(kept, card)
	}
	m.pcards = kept
	return nil
}

func (m *memoryStore) FinishPracticeGenIfActive(_ context.Context, job practiceGenJob) (bool, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	existing := m.pgens[job.ID]
	if existing == nil || !practiceGenActive(existing.Status) {
		return false, nil
	}
	stored := job
	if stored.Counts == nil {
		stored.Counts = []practiceNodeCount{}
	}
	stored.CreatedAt = existing.CreatedAt
	m.pgens[job.ID] = clonePracticeGen(&stored)
	return true, nil
}

func (m *memoryStore) ListActivePracticeGens(_ context.Context) ([]practiceGenJob, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	out := make([]practiceGenJob, 0)
	for _, job := range m.pgens {
		if job != nil && practiceGenActive(job.Status) {
			out = append(out, *clonePracticeGen(job))
		}
	}
	return out, nil
}
