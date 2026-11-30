package knowledge

import (
	"context"
	"time"
)

func (m *memoryStore) InsertRecordingMaterial(_ context.Context, item material) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	if _, ok := m.recMaterials[item.ID]; ok {
		return errConflict
	}
	if m.packs[item.PackID] == nil {
		return errNotFound
	}
	m.recMaterials[item.ID] = cloneMaterial(&item)
	return nil
}

func (m *memoryStore) FindRecordingMaterial(_ context.Context, id string) (*material, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	return cloneMaterial(m.recMaterials[id]), nil
}

func (m *memoryStore) AcceptRecordingJob(_ context.Context, item job) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	owner := m.packs[item.PackID]
	if owner == nil || owner.UserID != item.UserID {
		return errNotFound
	}
	mat := m.recMaterials[item.MaterialID]
	if mat == nil || mat.UserID != item.UserID || mat.PackID != item.PackID || mat.Source != sourceRecording {
		return errNotFound
	}
	for _, existing := range m.recJobs {
		if existing.MaterialID == item.MaterialID && existing.Status == statusFailedTerminal {
			return errConflict
		}
		if existing.PackID == item.PackID && activeStatus(existing.Status) {
			return errConflict
		}
	}
	if _, ok := m.recJobs[item.ID]; ok {
		return errConflict
	}
	m.recJobs[item.ID] = cloneJob(&item)
	return nil
}

func (m *memoryStore) DeleteRecordingJob(_ context.Context, id string) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	item := m.recJobs[id]
	if item != nil && item.Status == statusAccepted {
		delete(m.recJobs, id)
	}
	return nil
}

func (m *memoryStore) FindRecordingJob(_ context.Context, id string) (*job, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	return cloneJob(m.recJobs[id]), nil
}

func (m *memoryStore) ClaimRecordingJob(_ context.Context, id string) (*job, bool, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	item := m.recJobs[id]
	if item == nil {
		return nil, false, nil
	}
	switch item.Status {
	case statusAccepted:
		item.Status = statusRunning
		item.ProgressMessage = "正在生成学习笔记"
		return cloneJob(item), false, nil
	case statusRunning:
		return cloneJob(item), false, nil
	case statusNotesReady, statusFailedRetryable, statusFailedTerminal:
		return cloneJob(item), true, nil
	default:
		return nil, false, errStorage
	}
}

func (m *memoryStore) SettleRecordingJob(_ context.Context, id, status, code, message string) error {
	if !recordingOutcome(status) {
		return errConflict
	}
	m.mu.Lock()
	defer m.mu.Unlock()
	item := m.recJobs[id]
	if item == nil {
		return errNotFound
	}
	if item.Status != statusRunning {
		return errConflict
	}
	item.Status = status
	item.ProgressMessage = ""
	if status == statusNotesReady {
		item.FailureCode = ""
		item.FailureMessage = ""
		return nil
	}
	item.FailureCode = code
	item.FailureMessage = message
	return nil
}

func (m *memoryStore) CountRecordingJobs(_ context.Context, userID string) (int, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	n := 0
	for _, item := range m.recJobs {
		if item.UserID == userID {
			n++
		}
	}
	return n, nil
}

func (m *memoryStore) SaveRecordingIdempotency(ctx context.Context, userID, key string, row idemRow) error {
	return m.SaveIdempotency(ctx, userID, opNotes, key, row)
}

func (m *memoryStore) FindRecordingIdempotency(ctx context.Context, userID, key string, now time.Time) (*idemRow, error) {
	return m.FindIdempotency(ctx, userID, opNotes, key, now)
}
