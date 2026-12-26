package knowledge

import (
	"context"
	"encoding/json"
	"sort"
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

func (m *memoryStore) FindStepCourseByID(_ context.Context, courseID string) (*stepCourseRow, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	for _, row := range m.stepCourses {
		if row.ID == courseID {
			cp := row
			return &cp, nil
		}
	}
	return nil, nil
}

func (m *memoryStore) UpsertStepCourse(_ context.Context, row stepCourseRow) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	if m.stepCourses == nil {
		m.stepCourses = map[string]stepCourseRow{}
	}
	if len(row.AskLogJSON) == 0 {
		row.AskLogJSON = json.RawMessage("[]")
	}
	if len(row.DeletedStepIndexes) == 0 {
		row.DeletedStepIndexes = json.RawMessage("[]")
	}
	if len(row.ProgressJSON) == 0 {
		row.ProgressJSON = json.RawMessage("{}")
	}
	if len(row.AnswerResultsJSON) == 0 {
		row.AnswerResultsJSON = json.RawMessage("{}")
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

func (m *memoryStore) UpdateStepCourseMeta(_ context.Context, courseID string, accent string, deletedSteps, progress, answers json.RawMessage, deletedAt *time.Time, updatedAt time.Time) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	for k, row := range m.stepCourses {
		if row.ID == courseID {
			row.AccentColor = accent
			row.DeletedStepIndexes = deletedSteps
			row.ProgressJSON = progress
			row.AnswerResultsJSON = answers
			row.DeletedAt = deletedAt
			row.UpdatedAt = updatedAt
			m.stepCourses[k] = row
			return nil
		}
	}
	return nil
}

func (m *memoryStore) SoftDeleteStepCourse(_ context.Context, courseID string, deletedAt, updatedAt time.Time) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	for k, row := range m.stepCourses {
		if row.ID == courseID {
			row.DeletedAt = &deletedAt
			row.UpdatedAt = updatedAt
			row.ContentJSON = json.RawMessage("{}")
			row.AskLogJSON = json.RawMessage("[]")
			row.DeletedStepIndexes = json.RawMessage("[]")
			row.ProgressJSON = json.RawMessage("{}")
			row.AnswerResultsJSON = json.RawMessage("{}")
			m.stepCourses[k] = row
			return nil
		}
	}
	return nil
}

func (m *memoryStore) ListStepCoursesByUser(_ context.Context, userID string) ([]stepCourseRow, error) {
	m.mu.Lock()
	defer m.mu.Unlock()
	out := make([]stepCourseRow, 0)
	for _, row := range m.stepCourses {
		if row.UserID != userID || row.DeletedAt != nil {
			continue
		}
		out = append(out, row)
	}
	sort.Slice(out, func(i, j int) bool {
		if out[i].CreatedAt.Equal(out[j].CreatedAt) {
			return out[i].ID > out[j].ID
		}
		return out[i].CreatedAt.After(out[j].CreatedAt)
	})
	return out, nil
}
