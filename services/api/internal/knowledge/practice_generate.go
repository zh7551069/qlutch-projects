package knowledge

import (
	"context"
	"fmt"
	"strings"
	"unicode/utf8"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
)

const practiceQuestionLimit = 3

func practiceNodeQuestionLimit(remaining int) int {
	if remaining <= 0 {
		return practiceQuestionLimit
	}
	if remaining < practiceQuestionLimit {
		return remaining
	}
	return practiceQuestionLimit
}

func (s *Service) generatePracticeCards(ctx context.Context, packID string, node mapNode, jobID, learningMode string, questionLimit int) ([]practiceCard, error) {
	if s.runtime == nil {
		return nil, airuntime.ErrProviderNotConfigured
	}
	if questionLimit <= 0 {
		return nil, nil
	}
	materials, err := s.practiceMaterials(ctx, packID)
	if err != nil {
		return nil, fmt.Errorf("load materials: %w", err)
	}
	if len(materials) == 0 {
		return nil, errNotFound
	}
	batches := practiceMaterialBatches(materials)
	cards := make([]practiceCard, 0, questionLimit)
	for batchIndex, batch := range batches {
		if len(cards) >= questionLimit {
			break
		}
		out, runErr := s.runtime.RunS02(ctx, airuntime.S02Input{
			Nodes:         []airuntime.NodeRef{{ID: node.ID, Title: node.Title}},
			PackID:        packID,
			JobID:         jobID,
			LearningMode:  learningMode,
			Materials:     []airuntime.S02Material{batch},
			Practice:      true,
			QuestionLimit: questionLimit - len(cards),
		})
		if runErr != nil {
			return nil, fmt.Errorf("batch %d %s: %w", batchIndex, batch.ContentType, runErr)
		}
		for _, question := range out.Questions {
			card, ok := practiceCardFromQuestion(packID, node.ID, len(cards), question)
			if !ok {
				continue
			}
			cards = append(cards, card)
			if len(cards) >= questionLimit {
				break
			}
		}
	}
	return cards, nil
}

func practiceMaterialBatches(materials []airuntime.S02Material) []airuntime.S02Material {
	var text []byte
	var media []airuntime.S02Material
	for _, item := range materials {
		if item.ContentType == "text/plain" || item.ContentType == "" {
			if len(text) > 0 {
				text = append(text, '\n')
			}
			text = append(text, item.Body...)
			continue
		}
		media = append(media, item)
	}
	var out []airuntime.S02Material
	if len(text) > 0 {
		out = append(out, airuntime.S02Material{ContentType: "text/plain", Body: text})
	}
	return append(out, media...)
}

func (s *Service) practiceMaterials(ctx context.Context, packID string) ([]airuntime.S02Material, error) {
	rows, err := s.store.ListMaterials(ctx, packID)
	if err != nil {
		return nil, err
	}
	out := make([]airuntime.S02Material, 0, len(rows))
	for _, item := range rows {
		body, found, readErr := s.blobs.Read(ctx, item.ObjectKey)
		if readErr != nil || !found || len(body) == 0 {
			continue
		}
		out = append(out, airuntime.S02Material{ContentType: item.ContentType, Body: body})
	}
	return out, nil
}

func (s *Service) packLearningMode(ctx context.Context, packID string) string {
	nodes, err := s.store.MapNodes(ctx, packID)
	if err != nil || len(nodes) == 0 {
		return ""
	}
	jobID := nodes[0].JobID
	if jobID == "" || jobID == "seed" {
		return ""
	}
	item, err := s.store.FindJob(ctx, jobID)
	if err != nil || item == nil {
		return ""
	}
	return s.learningModeOf(item)
}

func practiceCardFromQuestion(packID, nodeID string, position int, question airuntime.Question) (practiceCard, bool) {
	stem := strings.TrimSpace(question.Stem)
	if stem == "" || stemHasTypeLabel(stem) {
		return practiceCard{}, false
	}
	kind := strings.TrimSpace(question.CardType)
	if kind == "" {
		kind = "single_choice"
	}
	label := typeLabelOf(kind)
	if label == "" {
		return practiceCard{}, false
	}
	options := make([]practiceOption, 0, len(question.Options))
	seen := map[string]bool{}
	for _, option := range question.Options {
		id := strings.TrimSpace(option.ID)
		text := strings.TrimSpace(option.Text)
		if id == "" || text == "" || seen[id] {
			return practiceCard{}, false
		}
		seen[id] = true
		options = append(options, practiceOption{ID: id, Text: text})
	}
	if !validPracticeOptions(kind, options, question.CorrectIDs) {
		return practiceCard{}, false
	}
	return practiceCard{
		ID:          newID("card_"),
		PackID:      packID,
		NodeID:      nodeID,
		Position:    position,
		Type:        kind,
		TypeLabel:   label,
		Stem:        stem,
		Options:     options,
		CorrectIDs:  append([]string(nil), question.CorrectIDs...),
		Explanation: strings.TrimSpace(question.Explanation),
		Title:       "考点",
	}, true
}

func typeLabelOf(kind string) string {
	switch kind {
	case "single_choice":
		return "单选题"
	case "multiple_choice":
		return "多选题"
	case "true_false":
		return "判断题"
	default:
		return ""
	}
}

func stemHasTypeLabel(stem string) bool {
	for _, mark := range []string{"单选题", "多选题", "判断题", "单选：", "多选：", "判断："} {
		if strings.Contains(stem, mark) {
			return true
		}
	}
	return strings.Contains(stem, "多选") && utf8.RuneCountInString(stem) < 80
}

func validPracticeOptions(kind string, options []practiceOption, correct []string) bool {
	if len(correct) == 0 {
		return false
	}
	ids := map[string]bool{}
	for _, option := range options {
		ids[option.ID] = true
	}
	seen := map[string]bool{}
	for _, id := range correct {
		if !ids[id] || seen[id] {
			return false
		}
		seen[id] = true
	}
	switch kind {
	case "single_choice":
		return len(options) == 4 && len(correct) == 1
	case "multiple_choice":
		return len(options) == 4 && len(correct) >= 2 && len(correct) <= 3
	case "true_false":
		if len(options) != 2 || len(correct) != 1 {
			return false
		}
		return (options[0].Text == "正确" && options[1].Text == "错误") || (options[0].ID == "opt_right" && options[1].ID == "opt_wrong")
	default:
		return false
	}
}
