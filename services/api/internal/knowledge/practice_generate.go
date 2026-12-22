package knowledge

import (
	"context"
	"fmt"
	"strings"
	"unicode"
	"unicode/utf8"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
)

const practiceStemMaxRunes = 60

type practiceDiscard struct {
	Stem   string
	Reason string // invalid | too_long | answer_in_stem | same_point_dup | cross_point_dup | classified_skip
}

type practiceBatchResult struct {
	Cards         []practiceCard
	FailedBatches int
	SkipReason    string
	RawExcerpt    string
	Discards      []practiceDiscard
	ClassKind     string
	ClassReason   string
}

// generatePracticeCards asks the model for cards on one knowledge point.
// packBudget 0 means no manual cap; the model decides from material.
// A positive packBudget is how many cards the whole pack may still hold
// (target_cards minus cards that already existed). It is passed to the model as
// the pack-wide ceiling and is never split into a per-point quota. The per-point
// cut here only stops one point from exceeding the whole pack budget; the pack
// total is trimmed afterwards by trimPracticePackToCap.
func (s *Service) generatePracticeCards(ctx context.Context, packID string, node mapNode, jobID, learningMode string, packBudget int, allNodes []mapNode) (practiceBatchResult, error) {
	class := classifyPracticePoint(node.Title)
	if class.Kind != "eligible" {
		return practiceBatchResult{
			ClassKind:   class.Kind,
			ClassReason: class.Reason,
			Discards:    []practiceDiscard{{Stem: node.Title, Reason: "classified_skip"}},
			SkipReason:  class.Reason,
		}, nil
	}
	if s.runtime == nil {
		return practiceBatchResult{}, airuntime.ErrProviderNotConfigured
	}
	materials, err := s.practiceMaterialsForNode(ctx, packID, node.MaterialID)
	if err != nil {
		return practiceBatchResult{}, fmt.Errorf("load materials: %w", err)
	}
	if len(materials) == 0 {
		return practiceBatchResult{}, errNotFound
	}
	questionLimit := packBudget
	if questionLimit < 0 {
		questionLimit = 0
	}
	materials = compactPracticeMaterials(materials)
	nodeCtx := practiceNodeContextOf(allNodes, node)
	ref := airuntime.NodeRef{
		ID:            node.ID,
		Title:         node.Title,
		ParentTitle:   nodeCtx.ParentTitle,
		SiblingTitles: append([]string(nil), nodeCtx.SiblingTitles...),
	}
	var out airuntime.S02Output
	var runErr error
	for attempt := 0; attempt < 2; attempt++ {
		out, runErr = s.runtime.RunS02(ctx, airuntime.S02Input{
			Nodes:         []airuntime.NodeRef{ref},
			PackID:        packID,
			JobID:         jobID,
			LearningMode:  learningMode,
			Materials:     materials,
			Practice:      true,
			QuestionLimit: questionLimit,
		})
		if runErr == nil {
			break
		}
		if !airuntime.IsUnusableResponse(runErr) {
			return practiceBatchResult{}, runErr
		}
	}
	result := practiceBatchResult{
		ClassKind:   class.Kind,
		ClassReason: class.Reason,
		SkipReason:  out.SkipReason,
		RawExcerpt:  clipPracticeLogText(out.RawText, 500),
	}
	if runErr != nil {
		if airuntime.IsUnusableResponse(runErr) {
			result.FailedBatches = 1
			if result.RawExcerpt == "" {
				result.RawExcerpt = clipPracticeLogText(runErr.Error(), 500)
			}
			if result.SkipReason == "" {
				result.SkipReason = "unusable provider response"
			}
			return result, nil
		}
		return practiceBatchResult{}, runErr
	}
	if result.RawExcerpt == "" && out.RawText != "" {
		result.RawExcerpt = clipPracticeLogText(out.RawText, 500)
	}
	var cards []practiceCard
	seenStem := map[string]bool{}
	for _, question := range out.Questions {
		stem := strings.TrimSpace(question.Stem)
		if stem == "" {
			result.Discards = append(result.Discards, practiceDiscard{Stem: stem, Reason: "invalid"})
			continue
		}
		if utf8.RuneCountInString(stem) > practiceStemMaxRunes {
			result.Discards = append(result.Discards, practiceDiscard{Stem: stem, Reason: "too_long"})
			continue
		}
		card, ok := practiceCardFromQuestion(packID, node.ID, len(cards), question)
		if !ok {
			result.Discards = append(result.Discards, practiceDiscard{Stem: stem, Reason: "invalid"})
			continue
		}
		if practiceStemLeaksAnswer(card) {
			result.Discards = append(result.Discards, practiceDiscard{Stem: stem, Reason: "answer_in_stem"})
			continue
		}
		stemKey := normalizePracticeStem(card.Stem)
		if stemKey == "" {
			result.Discards = append(result.Discards, practiceDiscard{Stem: stem, Reason: "invalid"})
			continue
		}
		if seenStem[stemKey] {
			result.Discards = append(result.Discards, practiceDiscard{Stem: stem, Reason: "same_point_dup"})
			continue
		}
		seenStem[stemKey] = true
		cards = append(cards, card)
		if questionLimit > 0 && len(cards) >= questionLimit {
			break
		}
	}
	result.Cards = cards
	return result, nil
}

func compactPracticeMaterials(materials []airuntime.S02Material) []airuntime.S02Material {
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
		if len(item.Body) == 0 && strings.TrimSpace(item.URL) == "" {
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

func normalizePracticeStem(stem string) string {
	return strings.ToLower(strings.Join(strings.Fields(strings.TrimSpace(stem)), " "))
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

// practiceMaterialsForNode returns the materials relevant to one map node:
// the material that produced its title when known, otherwise every material
// in the pack. Images are passed as signed object-storage URLs so the model
// provider fetches them directly; text materials keep their bytes.
func (s *Service) practiceMaterialsForNode(ctx context.Context, packID, materialID string) ([]airuntime.S02Material, error) {
	rows, err := s.store.ListMaterials(ctx, packID)
	if err != nil {
		return nil, err
	}
	if materialID = strings.TrimSpace(materialID); materialID != "" {
		filtered := make([]material, 0, 1)
		for _, item := range rows {
			if item.ID == materialID {
				filtered = append(filtered, item)
			}
		}
		if len(filtered) > 0 {
			rows = filtered
		}
	}
	// 章节/小节节点可能跨多张照片：按上传先后把材料交给模型，顺序与地图一致。
	rows = orderMaterialsForMap(rows)
	out := make([]airuntime.S02Material, 0, len(rows))
	for _, item := range rows {
		if strings.HasPrefix(item.ContentType, "image/") {
			if u, _, signErr := s.blobs.PresignGet(ctx, item.ObjectKey); signErr == nil && u != "" {
				out = append(out, airuntime.S02Material{ContentType: item.ContentType, URL: u})
				continue
			}
		}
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

// practiceStemLeaksAnswer reports whether a multiple/single choice stem already
// gives away a correct option: the correct option text is quoted or repeated in
// the question (e.g. 题干「哪项体现了『应用代码相对稳定』」 while option D is
// 「应用代码相对稳定」). Options shorter than 4 runes are ignored because short
// words may be ordinary phrasing. True/false cards are not checked: their
// options are fixed 正确/错误.
func practiceStemLeaksAnswer(card practiceCard) bool {
	if card.Type == "true_false" {
		return false
	}
	stem := normalizeAnswerText(card.Stem)
	if stem == "" {
		return false
	}
	correct := make(map[string]bool, len(card.CorrectIDs))
	for _, id := range card.CorrectIDs {
		correct[id] = true
	}
	for _, option := range card.Options {
		if !correct[option.ID] {
			continue
		}
		answer := normalizeAnswerText(option.Text)
		if utf8.RuneCountInString(answer) < 4 {
			continue
		}
		if strings.Contains(stem, answer) {
			return true
		}
	}
	return false
}

// normalizeAnswerText drops spaces, punctuation and quotes so a quoted answer in
// the stem still matches the option text.
func normalizeAnswerText(raw string) string {
	var b strings.Builder
	for _, r := range strings.ToLower(raw) {
		if unicode.IsLetter(r) || unicode.IsDigit(r) {
			b.WriteRune(r)
		}
	}
	return b.String()
}

// dedupePracticeCardsAcrossPoints drops stems already used by earlier points.
// If every valid card would be dropped only as a cross-point duplicate, it keeps
// the first of those cards. Invalid cards must not be passed in.
func dedupePracticeCardsAcrossPoints(cards []practiceCard, seenStem map[string]bool) ([]practiceCard, []practiceDiscard) {
	var kept []practiceCard
	var discards []practiceDiscard
	var crossDropped []practiceCard
	for _, card := range cards {
		key := normalizePracticeStem(card.Stem)
		if key == "" {
			discards = append(discards, practiceDiscard{Stem: card.Stem, Reason: "invalid"})
			continue
		}
		if seenStem[key] {
			crossDropped = append(crossDropped, card)
			discards = append(discards, practiceDiscard{Stem: card.Stem, Reason: "cross_point_dup"})
			continue
		}
		seenStem[key] = true
		kept = append(kept, card)
	}
	if len(kept) == 0 && len(crossDropped) > 0 {
		keep := crossDropped[0]
		key := normalizePracticeStem(keep.Stem)
		seenStem[key] = true
		kept = append(kept, keep)
		for i := range discards {
			if discards[i].Reason == "cross_point_dup" && normalizePracticeStem(discards[i].Stem) == key {
				discards = append(discards[:i], discards[i+1:]...)
				break
			}
		}
	}
	return kept, discards
}
