package knowledge

import (
	"encoding/json"
	"fmt"
	"strings"
)

type stepCourseParseResult struct {
	Content stepCourseContent
	OK      bool
	Stage   string // empty_return | json_parse | validation
	Detail  string
	Excerpt string
}

func parseAndValidateStepCourseDetailed(raw string) stepCourseParseResult {
	raw = strings.TrimSpace(raw)
	if raw == "" {
		return stepCourseParseResult{Stage: "empty_return"}
	}
	excerpt := clipPracticeLogText(raw, 500)
	if strings.HasPrefix(raw, "```") {
		raw = strings.TrimPrefix(raw, "```json")
		raw = strings.TrimPrefix(raw, "```")
		if i := strings.LastIndex(raw, "```"); i >= 0 {
			raw = raw[:i]
		}
		raw = strings.TrimSpace(raw)
	}
	var content stepCourseContent
	if err := json.Unmarshal([]byte(raw), &content); err != nil {
		start := strings.Index(raw, "{")
		end := strings.LastIndex(raw, "}")
		if start < 0 || end <= start {
			return stepCourseParseResult{Stage: "json_parse", Detail: err.Error(), Excerpt: excerpt}
		}
		if err := json.Unmarshal([]byte(raw[start:end+1]), &content); err != nil {
			return stepCourseParseResult{Stage: "json_parse", Detail: err.Error(), Excerpt: excerpt}
		}
	}
	if strings.TrimSpace(content.SkipReason) != "" {
		content.CourseTitle = ""
		content.Steps = nil
		return stepCourseParseResult{Content: content, OK: true}
	}
	if item, ok := validateStepCourseSelfCheckDetail(content); !ok {
		return stepCourseParseResult{Stage: "validation", Detail: item, Excerpt: excerpt}
	}
	return stepCourseParseResult{Content: content, OK: true}
}

func validateStepCourseSelfCheckDetail(c stepCourseContent) (string, bool) {
	if len(c.Steps) == 0 {
		return "steps_empty", false
	}
	questionCount := 0
	for i, step := range c.Steps {
		if step.Index != i+1 {
			return fmt.Sprintf("step_index_not_sequential:%d", i+1), false
		}
		if strings.TrimSpace(step.Title) == "" || strings.TrimSpace(step.Explain.Lead) == "" {
			return fmt.Sprintf("step_missing_title_or_lead:%d", i+1), false
		}
		if strings.TrimSpace(step.Followups.ExplainMore.Lead) == "" || strings.TrimSpace(step.Followups.MoreDetails.Lead) == "" {
			return fmt.Sprintf("step_missing_followups:%d", i+1), false
		}
		for qi, q := range step.Questions {
			questionCount++
			if len(q.Choices) != 4 || len(q.CorrectOptionIDs) != 1 || strings.TrimSpace(q.Explanation) == "" {
				return fmt.Sprintf("question_shape_invalid:step_%d_q_%d", i+1, qi), false
			}
			ids := map[string]bool{}
			for _, ch := range q.Choices {
				ids[ch.OptionID] = true
			}
			for _, want := range []string{"a", "b", "c", "d"} {
				if !ids[want] {
					return fmt.Sprintf("question_option_ids_invalid:step_%d_q_%d", i+1, qi), false
				}
			}
			correct := q.CorrectOptionIDs[0]
			if !ids[correct] {
				return fmt.Sprintf("question_correct_id_missing:step_%d_q_%d", i+1, qi), false
			}
			mode := strings.TrimSpace(q.Hint.Mode)
			if mode != "remove_option" && mode != "first_letter" {
				return fmt.Sprintf("question_hint_mode_invalid:step_%d_q_%d", i+1, qi), false
			}
			if mode == "remove_option" {
				if q.Hint.RemoveOptionID == "" || q.Hint.RemoveOptionID == correct || !ids[q.Hint.RemoveOptionID] {
					return fmt.Sprintf("question_hint_remove_invalid:step_%d_q_%d", i+1, qi), false
				}
			}
			if mode == "first_letter" && strings.TrimSpace(q.Hint.AnswerFirstLetter) == "" {
				return fmt.Sprintf("question_hint_letter_empty:step_%d_q_%d", i+1, qi), false
			}
		}
	}
	if questionCount < 1 {
		return "questions_empty", false
	}
	return "", true
}
