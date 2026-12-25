package knowledge

import (
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"os"
	"path/filepath"
	"strings"
	"time"
	"unicode/utf8"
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

func normalizeStepCourseCardType(raw string) string {
	switch strings.TrimSpace(raw) {
	case "", "single_choice", "single":
		return "single_choice"
	case "multiple_choice", "multi":
		return "multiple_choice"
	case "true_false", "truefalse", "judge":
		return "true_false"
	default:
		return strings.TrimSpace(raw)
	}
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
			if strings.TrimSpace(q.Explanation) == "" {
				return fmt.Sprintf("question_shape_invalid:step_%d_q_%d", i+1, qi), false
			}
			cardType := normalizeStepCourseCardType(q.CardType)
			ids := map[string]bool{}
			for _, ch := range q.Choices {
				ids[ch.OptionID] = true
			}
			switch cardType {
			case "single_choice":
				if len(q.Choices) != 4 || len(q.CorrectOptionIDs) != 1 {
					return fmt.Sprintf("question_shape_invalid:step_%d_q_%d", i+1, qi), false
				}
				for _, want := range []string{"a", "b", "c", "d"} {
					if !ids[want] {
						return fmt.Sprintf("question_option_ids_invalid:step_%d_q_%d", i+1, qi), false
					}
				}
			case "multiple_choice":
				if len(q.Choices) != 4 || len(q.CorrectOptionIDs) < 2 || len(q.CorrectOptionIDs) > 3 {
					return fmt.Sprintf("question_shape_invalid:step_%d_q_%d", i+1, qi), false
				}
				for _, want := range []string{"a", "b", "c", "d"} {
					if !ids[want] {
						return fmt.Sprintf("question_option_ids_invalid:step_%d_q_%d", i+1, qi), false
					}
				}
			case "true_false":
				if len(q.Choices) != 2 || len(q.CorrectOptionIDs) != 1 {
					return fmt.Sprintf("question_shape_invalid:step_%d_q_%d", i+1, qi), false
				}
				if !ids["a"] || !ids["b"] {
					return fmt.Sprintf("question_option_ids_invalid:step_%d_q_%d", i+1, qi), false
				}
				texts := map[string]string{}
				for _, ch := range q.Choices {
					texts[ch.OptionID] = strings.TrimSpace(ch.Text)
				}
				if texts["a"] != "正确" || texts["b"] != "错误" {
					return fmt.Sprintf("question_true_false_labels_invalid:step_%d_q_%d", i+1, qi), false
				}
			default:
				return fmt.Sprintf("question_card_type_invalid:step_%d_q_%d", i+1, qi), false
			}
			for _, correct := range q.CorrectOptionIDs {
				if !ids[correct] {
					return fmt.Sprintf("question_correct_id_missing:step_%d_q_%d", i+1, qi), false
				}
			}
			mode := strings.TrimSpace(q.Hint.Mode)
			if mode != "remove_option" && mode != "first_letter" {
				return fmt.Sprintf("question_hint_mode_invalid:step_%d_q_%d", i+1, qi), false
			}
			if mode == "remove_option" {
				correctSet := map[string]bool{}
				for _, id := range q.CorrectOptionIDs {
					correctSet[id] = true
				}
				if q.Hint.RemoveOptionID == "" || correctSet[q.Hint.RemoveOptionID] || !ids[q.Hint.RemoveOptionID] {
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
	last := c.Steps[len(c.Steps)-1]
	if len(last.Questions) < 1 {
		return "last_step_questions_empty", false
	}
	return "", true
}

// stepCourseFailureLogDir is the production directory for complete failed
// model returns. Tests may point it at a temp directory. The production
// default stays /opt/qlutch/log/step-course-failures.
var stepCourseFailureLogDir = "/opt/qlutch/log/step-course-failures"

type stepCourseHintLog struct {
	StepIndex     int    `json:"step_index"`
	QuestionIndex int    `json:"question_index"`
	Type          string `json:"type"`
	Raw           string `json:"raw"`
}

func stepCourseRawLen(raw string) int {
	return utf8.RuneCountInString(raw)
}

func stepCourseFailureNodeName(nodeID string) string {
	nodeID = strings.TrimSpace(nodeID)
	if nodeID == "" {
		return "pack"
	}
	return stepCourseFailureSafeName(nodeID)
}

func stepCourseFailureSafeName(name string) string {
	name = strings.TrimSpace(name)
	if name == "" {
		return "unknown"
	}
	replacer := strings.NewReplacer("/", "_", "\\", "_", ":", "_", "..", "_")
	return replacer.Replace(name)
}

func saveStepCourseFailureRaw(raw, packID, nodeID string) (string, error) {
	dir := stepCourseFailureLogDir
	if err := os.MkdirAll(dir, 0o755); err != nil {
		return "", err
	}
	stamp := time.Now().UTC().Format("20060102T150405.000Z")
	base := stamp + "-" + stepCourseFailureSafeName(packID) + "-" + stepCourseFailureNodeName(nodeID)
	var last error
	for i := 0; i < 100; i++ {
		name := base + ".txt"
		if i > 0 {
			name = fmt.Sprintf("%s-%d.txt", base, i+1)
		}
		path := filepath.Join(dir, name)
		f, err := os.OpenFile(path, os.O_WRONLY|os.O_CREATE|os.O_EXCL, 0o644)
		if err != nil {
			if os.IsExist(err) {
				last = err
				continue
			}
			return "", err
		}
		n, werr := io.WriteString(f, raw)
		cerr := f.Close()
		if werr != nil || n != len(raw) || cerr != nil {
			_ = os.Remove(path)
			if werr != nil {
				return "", werr
			}
			if cerr != nil {
				return "", cerr
			}
			return "", io.ErrShortWrite
		}
		return path, nil
	}
	if last == nil {
		last = errors.New("step course failure file name exhausted")
	}
	return "", last
}

func stripStepCourseFence(raw string) string {
	raw = strings.TrimSpace(raw)
	if strings.HasPrefix(raw, "```") {
		raw = strings.TrimPrefix(raw, "```json")
		raw = strings.TrimPrefix(raw, "```")
		if i := strings.LastIndex(raw, "```"); i >= 0 {
			raw = raw[:i]
		}
		raw = strings.TrimSpace(raw)
	}
	return raw
}

func extractStepCourseHints(raw string) ([]stepCourseHintLog, bool) {
	src := stripStepCourseFence(raw)
	if src == "" {
		return []stepCourseHintLog{}, true
	}
	dec := json.NewDecoder(strings.NewReader(src))
	dec.UseNumber()
	hints := []stepCourseHintLog{}
	tok, err := dec.Token()
	if err != nil {
		return hints, false
	}
	delim, ok := tok.(json.Delim)
	if !ok || delim != '{' {
		return hints, false
	}
	for {
		tok, err = dec.Token()
		if err != nil {
			return hints, false
		}
		if d, ok := tok.(json.Delim); ok && d == '}' {
			break
		}
		key, ok := tok.(string)
		if !ok {
			return hints, false
		}
		if key == "steps" {
			more, complete := readStepCourseSteps(dec, src, &hints)
			if !complete {
				return hints, false
			}
			_ = more
			continue
		}
		if err := skipJSONValue(dec); err != nil {
			return hints, false
		}
	}
	if _, err := dec.Token(); err != io.EOF {
		return hints, false
	}
	return hints, true
}

func readStepCourseSteps(dec *json.Decoder, src string, hints *[]stepCourseHintLog) (bool, bool) {
	tok, err := dec.Token()
	if err != nil {
		return false, false
	}
	d, ok := tok.(json.Delim)
	if !ok || d != '[' {
		// steps is present but not an array: skip the value already consumed if it was a scalar.
		if ok && (d == '{') {
			if err := skipJSONContainer(dec, d); err != nil {
				return false, false
			}
		}
		return true, true
	}
	stepIndex := 0
	for {
		tok, err = dec.Token()
		if err != nil {
			return false, false
		}
		if d, ok := tok.(json.Delim); ok && d == ']' {
			return true, true
		}
		if d, ok := tok.(json.Delim); ok && d == '{' {
			if !readStepCourseStepObject(dec, src, stepIndex, hints) {
				return false, false
			}
		} else if d, ok := tok.(json.Delim); ok && d == '[' {
			if err := skipJSONContainer(dec, d); err != nil {
				return false, false
			}
		}
		stepIndex++
	}
}

func readStepCourseStepObject(dec *json.Decoder, src string, stepIndex int, hints *[]stepCourseHintLog) bool {
	for {
		tok, err := dec.Token()
		if err != nil {
			return false
		}
		if d, ok := tok.(json.Delim); ok && d == '}' {
			return true
		}
		key, ok := tok.(string)
		if !ok {
			return false
		}
		if key == "questions" {
			if !readStepCourseQuestions(dec, src, stepIndex, hints) {
				return false
			}
			continue
		}
		if err := skipJSONValue(dec); err != nil {
			return false
		}
	}
}

func readStepCourseQuestions(dec *json.Decoder, src string, stepIndex int, hints *[]stepCourseHintLog) bool {
	tok, err := dec.Token()
	if err != nil {
		return false
	}
	d, ok := tok.(json.Delim)
	if !ok || d != '[' {
		if ok && d == '{' {
			if err := skipJSONContainer(dec, d); err != nil {
				return false
			}
		}
		return true
	}
	questionIndex := 0
	for {
		tok, err = dec.Token()
		if err != nil {
			return false
		}
		if d, ok := tok.(json.Delim); ok && d == ']' {
			return true
		}
		if d, ok := tok.(json.Delim); ok && d == '{' {
			if !readStepCourseQuestionObject(dec, src, stepIndex, questionIndex, hints) {
				return false
			}
		} else if d, ok := tok.(json.Delim); ok && d == '[' {
			if err := skipJSONContainer(dec, d); err != nil {
				return false
			}
		}
		questionIndex++
	}
}

func readStepCourseQuestionObject(dec *json.Decoder, src string, stepIndex, questionIndex int, hints *[]stepCourseHintLog) bool {
	found := false
	for {
		tok, err := dec.Token()
		if err != nil {
			return false
		}
		if d, ok := tok.(json.Delim); ok && d == '}' {
			if !found {
				*hints = append(*hints, stepCourseHintLog{
					StepIndex:     stepIndex,
					QuestionIndex: questionIndex,
					Type:          "missing",
				})
			}
			return true
		}
		key, ok := tok.(string)
		if !ok {
			return false
		}
		if key == "hint" {
			typ, raw, err := readJSONValueRaw(dec, src)
			if err != nil {
				return false
			}
			found = true
			*hints = append(*hints, stepCourseHintLog{
				StepIndex:     stepIndex,
				QuestionIndex: questionIndex,
				Type:          typ,
				Raw:           raw,
			})
			continue
		}
		if err := skipJSONValue(dec); err != nil {
			return false
		}
	}
}

func readJSONValueRaw(dec *json.Decoder, src string) (string, string, error) {
	start := dec.InputOffset()
	tok, err := dec.Token()
	if err != nil {
		return "", "", err
	}
	typ := ""
	switch t := tok.(type) {
	case json.Delim:
		if t != '{' && t != '[' {
			return "", "", fmt.Errorf("unexpected delimiter %q", t)
		}
		if err := skipJSONContainer(dec, t); err != nil {
			return "", "", err
		}
		if t == '{' {
			typ = "object"
		} else {
			typ = "array"
		}
	case string:
		typ = "string"
	case json.Number:
		typ = "number"
	case bool:
		typ = "boolean"
	case nil:
		typ = "null"
	default:
		typ = "unknown"
	}
	end := dec.InputOffset()
	return typ, jsonValueSlice(src, start, end), nil
}

func jsonValueSlice(src string, start, end int64) string {
	if start < 0 {
		start = 0
	}
	if end > int64(len(src)) {
		end = int64(len(src))
	}
	if start > end {
		return ""
	}
	s := src[start:end]
	i := 0
	for i < len(s) {
		c := s[i]
		if c == ' ' || c == '\n' || c == '\r' || c == '\t' || c == ':' || c == ',' {
			i++
			continue
		}
		break
	}
	return strings.TrimSpace(s[i:])
}

func skipJSONValue(dec *json.Decoder) error {
	tok, err := dec.Token()
	if err != nil {
		return err
	}
	if d, ok := tok.(json.Delim); ok {
		if d == '{' || d == '[' {
			return skipJSONContainer(dec, d)
		}
		return fmt.Errorf("unexpected delimiter %q", d)
	}
	return nil
}

func skipJSONContainer(dec *json.Decoder, open json.Delim) error {
	depth := 1
	for depth > 0 {
		tok, err := dec.Token()
		if err != nil {
			return err
		}
		d, ok := tok.(json.Delim)
		if !ok {
			continue
		}
		if d == '{' || d == '[' {
			depth++
		}
		if d == '}' || d == ']' {
			depth--
		}
	}
	_ = open
	return nil
}

func stepCourseFailureAttrs(stage, packID, nodeID string, durationMs int64, detail, excerpt, raw, modelErr string, saveFile bool) []any {
	attrs := []any{
		"stage", stage,
		"pack_id", packID,
		"node_id", nodeID,
		"duration_ms", durationMs,
	}
	if modelErr != "" {
		attrs = []any{
			"stage", stage,
			"error", modelErr,
			"pack_id", packID,
			"node_id", nodeID,
			"duration_ms", durationMs,
		}
	}
	if detail != "" {
		attrs = append(attrs, "validation_item", detail)
	}
	if excerpt != "" {
		attrs = append(attrs, "raw_excerpt", excerpt)
	}

	hints := []stepCourseHintLog{}
	scanComplete := false
	rawLen := 0
	if stage != "model_error" {
		rawLen = stepCourseRawLen(raw)
		if stage == "empty_return" {
			rawLen = 0
			scanComplete = true
		} else {
			hints, scanComplete = extractStepCourseHints(raw)
		}
	}
	hintJSON, err := json.Marshal(hints)
	if err != nil {
		hintJSON = []byte("[]")
	}

	rawFile := ""
	rawComplete := false
	var fileErr error
	if saveFile {
		rawFile, fileErr = saveStepCourseFailureRaw(raw, packID, nodeID)
		rawComplete = fileErr == nil
		if fileErr != nil {
			rawFile = ""
		}
	}
	attrs = append(attrs,
		"raw_len", rawLen,
		"raw_file", rawFile,
		"raw_complete", rawComplete,
		"hints", string(hintJSON),
		"hints_scan_complete", scanComplete,
	)
	if fileErr != nil {
		attrs = append(attrs, "raw_file_error", fileErr.Error(), "raw", raw)
	}
	return attrs
}
