package knowledge

import (
	"context"
	"encoding/json"
	"time"
)

func (m *memoryStore) FindStepCourse(_ context.Context, userID, packID, nodeID string) (*stepCourseRow, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	if m.stepCourses == nil {
		return nil, nil
	}
	key := userID + "|" + packID + "|" + nodeID
	row, ok := m.stepCourses[key]
	if !ok {
		return nil, nil
	}
	cp := row
	return &cp, nil
}

func (m *memoryStore) UpsertStepCourse(_ context.Context, row stepCourseRow) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	if m.stepCourses == nil {
		m.stepCourses = map[string]stepCourseRow{}
	}
	key := row.UserID + "|" + row.PackID + "|" + row.NodeID
	m.stepCourses[key] = row
	return nil
}

func (m *memoryStore) UpdateStepCourseAskLog(_ context.Context, courseID string, askLog json.RawMessage, updatedAt time.Time) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	for k, row := range m.stepCourses {
		if row.ID == courseID {
			row.AskLogJSON = askLog
			row.UpdatedAt = updatedAt
			m.stepCourses[k] = row
			return nil
		}
	}
	return nil
}
