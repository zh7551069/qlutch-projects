package knowledge

import (
	"context"
	"encoding/json"
	"fmt"
	"strings"
	"time"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
)

type stepCourseRow struct {
	ID                 string
	UserID             string
	PackID             string
	NodeID             string
	CourseTitle        string
	ContentJSON        json.RawMessage
	AskLogJSON         json.RawMessage
	AccentColor        string
	DeletedStepIndexes json.RawMessage
	ProgressJSON       json.RawMessage
	AnswerResultsJSON  json.RawMessage
	DeletedAt          *time.Time
	CreatedAt          time.Time
	UpdatedAt          time.Time
}

// stepCourseProgress is persisted course progress (learned explains + practiced questions).
type stepCourseProgress struct {
	LearnedExplains    []string `json:"learned_explains"`    // "step:<originalIndex>"
	PracticedQuestions  []string `json:"practiced_questions"` // "step:<originalIndex>:q:<qIndex>"
	CourseXP           int      `json:"course_xp"`
	Combo              int      `json:"combo"`
	MaxCombo           int      `json:"max_combo"`
	YellowHearts       int      `json:"yellow_hearts"`
	YellowDropped      int      `json:"yellow_dropped"`
}

// stepCourseAnswerResult records per-question outcome for flip-back rules.
type stepCourseAnswerResult struct {
	Correct       bool     `json:"correct"`
	SelectedID    string   `json:"selected_id,omitempty"`
	WrongIDs      []string `json:"wrong_ids,omitempty"`
	ShowedAnswer  bool     `json:"showed_answer,omitempty"`
	HintUsed      int      `json:"hint_used,omitempty"`
	EverWrong     bool     `json:"ever_wrong,omitempty"`
	SettledCorrect bool    `json:"settled_correct,omitempty"`
}

type stepCourseContent struct {
	CourseTitle string           `json:"course_title"`
	Steps       []stepCourseStep `json:"steps"`
	SkipReason  string           `json:"skip_reason,omitempty"`
}

type stepCourseStep struct {
	Index     int                  `json:"index"`
	Title     string               `json:"title"`
	Explain   stepCourseExplain    `json:"explain"`
	Questions []stepCourseQuestion `json:"questions"`
	Followups stepCourseFollowups  `json:"followups"`
}

type stepCourseExplain struct {
	Lead      string               `json:"lead"`
	ListTitle string               `json:"list_title"`
	Items     []stepCourseListItem `json:"items"`
	Closing   string               `json:"closing"`
	// Blocks is the new ordered content-block model (v0.1.3). Absent on legacy courses.
	Blocks    []stepCourseBlock    `json:"blocks,omitempty"`
}

// stepCourseBlock is one display block inside a step explain, in appearance order.
type stepCourseBlock struct {
	Type       string                    `json:"type"` // knowledge_point | case | process | other
	Text       string                    `json:"text,omitempty"`
	Title      string                    `json:"title,omitempty"`
	Underlines []stepCourseUnderlineSpan `json:"underlines,omitempty"`
	Items      []stepCourseListItem      `json:"items,omitempty"`
}

type stepCourseUnderlineSpan struct {
	Text string `json:"text"`
}

type stepCourseListItem struct {
	Index int    `json:"index"`
	Title string `json:"title"`
	Body  string `json:"body"`
}

type stepCourseQuestion struct {
	Hard             bool               `json:"hard"`
	Question         string             `json:"question"`
	Choices          []stepCourseChoice `json:"choices"`
	CorrectOptionIDs []string           `json:"correct_option_ids"`
	Hint             stepCourseHint     `json:"hint"`
	Explanation      string             `json:"explanation"`
}

type stepCourseChoice struct {
	OptionID string `json:"option_id"`
	Text     string `json:"text"`
}

type stepCourseHint struct {
	Mode              string `json:"mode"`
	RemoveOptionID    string `json:"remove_option_id"`
	AnswerFirstLetter string `json:"answer_first_letter"`
	Text              string `json:"text"`
}

type stepCourseFollowups struct {
	ExplainMore stepCourseFollowup `json:"explain_more"`
	MoreDetails stepCourseFollowup `json:"more_details"`
}

type stepCourseFollowup struct {
	Lead    string                   `json:"lead"`
	Bullets []stepCourseFollowBullet `json:"bullets"`
}

type stepCourseFollowBullet struct {
	Lead string `json:"lead"`
	Text string `json:"text"`
}

type stepCourseAskReply struct {
	Lead    string                   `json:"lead"`
	Bullets []stepCourseFollowBullet `json:"bullets"`
}

type stepCourseAskEntry struct {
	StepIndex int                `json:"step_index"`
	Question  string             `json:"question"`
	Reply     stepCourseAskReply `json:"reply"`
	At        time.Time          `json:"at"`
}

func (s *Service) EnsureStepCourse(ctx context.Context, accessToken, packID, nodeID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	packID = strings.TrimSpace(packID)
	nodeID = strings.TrimSpace(nodeID)
	if packID == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	pack, err := s.store.FindPack(ctx, packID)
	if err != nil || pack == nil || pack.UserID != account.UserID {
		return Result{Err: codeErr("PACK_NOT_FOUND")}
	}
	s.maybeUpgradeS03Inventory(ctx)
	var promptMismatch string
	if mismatch := s.s03InventoryMismatch(ctx); mismatch != "" {
		promptMismatch = mismatch
	}
	if existing, err := s.store.FindStepCourse(ctx, account.UserID, packID, nodeID); err == nil && existing != nil && existing.DeletedAt == nil {
		body := s.stepCourseDTO(existing, promptMismatch)
		return Result{Status: 200, Body: body}
	}
	content, genErr := s.generateStepCourse(ctx, pack, nodeID)
	if genErr != nil {
		return Result{Err: genErr}
	}
	if strings.TrimSpace(content.SkipReason) != "" || len(content.Steps) == 0 {
		insuff, _ := json.Marshal(map[string]any{
			"code":        "COURSE_MATERIAL_INSUFFICIENT",
			"message":     strings.TrimSpace(content.SkipReason),
			"skip_reason": strings.TrimSpace(content.SkipReason),
		})
		return Result{Status: 422, Body: insuff}
	}
	for i := range content.Steps {
		for j := range content.Steps[i].Questions {
			content.Steps[i].Questions[j].Hard = false
		}
	}
	raw, err := json.Marshal(content)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	now := s.now()
	accent, accentErr := pickCourseAccent()
	if accentErr != nil || accent == "" {
		accent = "#6C5CE7"
	}
	// Soft-deleted row on the same (user,pack,node) is overwritten by Upsert.
	row := stepCourseRow{
		ID:                 newID("crs_"),
		UserID:             account.UserID,
		PackID:             packID,
		NodeID:             nodeID,
		CourseTitle:        content.CourseTitle,
		ContentJSON:        raw,
		AskLogJSON:         json.RawMessage("[]"),
		AccentColor:        accent,
		DeletedStepIndexes: json.RawMessage("[]"),
		ProgressJSON:       json.RawMessage("{}"),
		AnswerResultsJSON:  json.RawMessage("{}"),
		DeletedAt:          nil,
		CreatedAt:          now,
		UpdatedAt:          now,
	}
	if err := s.store.UpsertStepCourse(ctx, row); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	stored, err := s.store.FindStepCourse(ctx, account.UserID, packID, nodeID)
	if err != nil || stored == nil {
		return Result{Status: 200, Body: s.stepCourseDTO(&row, promptMismatch)}
	}
	return Result{Status: 200, Body: s.stepCourseDTO(stored, promptMismatch)}
}

func (s *Service) AskStepCourse(ctx context.Context, accessToken, packID, courseID string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	packID = strings.TrimSpace(packID)
	courseID = strings.TrimSpace(courseID)
	if packID == "" || courseID == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	var req struct {
		StepIndex int    `json:"step_index"`
		Question  string `json:"question"`
	}
	if err := json.Unmarshal(raw, &req); err != nil || strings.TrimSpace(req.Question) == "" || req.StepIndex < 1 {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	found, err := s.findStepCourseByID(ctx, account.UserID, packID, courseID)
	if err != nil || found == nil {
		return Result{Err: codeErr("COURSE_NOT_FOUND")}
	}
	var content stepCourseContent
	if err := json.Unmarshal(found.ContentJSON, &content); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	step := findStep(content.Steps, req.StepIndex)
	if step == nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	var earlier []stepCourseAskEntry
	if len(found.AskLogJSON) > 0 {
		_ = json.Unmarshal(found.AskLogJSON, &earlier)
	}
	materials, matErr := s.practiceMaterialsForNode(ctx, packID, "")
	if matErr != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	userText := buildS04UserText(content, *step, strings.TrimSpace(req.Question), materials, earlier)
	replyText, err := s.runtimeAskS04(ctx, userText, materials)
	if err != nil {
		return Result{Err: codeErr("COURSE_ASK_FAILED")}
	}
	reply, ok := parseStepCourseAskReply(replyText)
	if !ok {
		return Result{Err: codeErr("COURSE_ASK_FAILED")}
	}
	var log []stepCourseAskEntry
	if len(found.AskLogJSON) > 0 {
		_ = json.Unmarshal(found.AskLogJSON, &log)
	}
	log = append(log, stepCourseAskEntry{StepIndex: req.StepIndex, Question: strings.TrimSpace(req.Question), Reply: reply, At: s.now()})
	logRaw, _ := json.Marshal(log)
	_ = s.store.UpdateStepCourseAskLog(ctx, found.ID, logRaw, s.now())
	askBody, _ := json.Marshal(map[string]any{"lead": reply.Lead, "bullets": reply.Bullets})
	return Result{Status: 200, Body: askBody}
}

func (s *Service) findStepCourseByID(ctx context.Context, userID, packID, courseID string) (*stepCourseRow, error) {
	row, err := s.store.FindStepCourseByID(ctx, courseID)
	if err != nil {
		return nil, err
	}
	if row == nil || row.UserID != userID || row.PackID != packID || row.DeletedAt != nil {
		return nil, nil
	}
	return row, nil
}

func (s *Service) stepCourseDTO(row *stepCourseRow, promptMismatch ...string) []byte {
	var content any
	_ = json.Unmarshal(row.ContentJSON, &content)
	var askLog any
	if len(row.AskLogJSON) > 0 {
		_ = json.Unmarshal(row.AskLogJSON, &askLog)
	}
	if askLog == nil {
		askLog = []any{}
	}
	var deletedSteps any = []any{}
	if len(row.DeletedStepIndexes) > 0 {
		_ = json.Unmarshal(row.DeletedStepIndexes, &deletedSteps)
	}
	var progress any = map[string]any{}
	if len(row.ProgressJSON) > 0 {
		_ = json.Unmarshal(row.ProgressJSON, &progress)
	}
	var answers any = map[string]any{}
	if len(row.AnswerResultsJSON) > 0 {
		_ = json.Unmarshal(row.AnswerResultsJSON, &answers)
	}
	out := map[string]any{
		"course_id":             row.ID,
		"pack_id":               row.PackID,
		"node_id":               row.NodeID,
		"course_title":          row.CourseTitle,
		"content":               content,
		"ask_log":               askLog,
		"accent_color":          row.AccentColor,
		"deleted_step_indexes":  deletedSteps,
		"progress":              progress,
		"answer_results":        answers,
		"created_at":            row.CreatedAt.UTC().Format(time.RFC3339Nano),
		"updated_at":            row.UpdatedAt.UTC().Format(time.RFC3339Nano),
	}
	if len(promptMismatch) > 0 && promptMismatch[0] != "" {
		out["s03_prompt_mismatch"] = promptMismatch[0]
	}
	body, _ := json.Marshal(out)
	return body
}

func (s *Service) generateStepCourse(ctx context.Context, pack *pack, nodeID string) (stepCourseContent, *Error) {
	if s.runtime == nil {
		return stepCourseContent{}, codeErr("COURSE_RUNTIME_UNAVAILABLE")
	}
	userText, materials, buildErr := s.buildS03UserText(ctx, pack, nodeID)
	if buildErr != nil {
		return stepCourseContent{}, buildErr
	}
	nodeTitle := ""
	if nodeID != "" {
		nodes, _ := s.store.MapNodes(ctx, pack.ID)
		for _, n := range nodes {
			if n.ID == nodeID {
				nodeTitle = n.Title
				break
			}
		}
	}
	raw, err := s.runtime.RunS03Course(ctx, airuntime.S03CourseInput{
		PackID:       pack.ID,
		NodeTitle:    nodeTitle,
		MaterialName: pack.Title,
		UserText:     userText,
		Materials:    materials,
	})
	if err != nil {
		return stepCourseContent{}, codeErr("COURSE_GENERATE_FAILED")
	}
	content, ok := parseAndValidateStepCourse(raw)
	if !ok {
		return stepCourseContent{}, codeErr("COURSE_GENERATE_FAILED")
	}
	return content, nil
}

func (s *Service) runtimeAskS04(ctx context.Context, userText string, materials []airuntime.S02Material) (string, error) {
	if s.runtime == nil {
		return "", errCourseRuntime
	}
	return s.runtime.AskS04Followup(ctx, airuntime.AskS04Input{UserText: userText, Materials: materials})
}

var errCourseRuntime = errString("course runtime unavailable")

type errString string

func (e errString) Error() string { return string(e) }

// buildS03UserText builds the S03 user text (pack name, node restriction, text
// materials) and returns the imported materials so images reach the model as
// signed URLs or bytes, the same way practice generation passes them.
// A node course uses the pack's imported materials and is limited to that node
// by the restriction text; it is never generated from the node title alone.
func (s *Service) buildS03UserText(ctx context.Context, pack *pack, nodeID string) (string, []airuntime.S02Material, *Error) {
	var b strings.Builder
	name := strings.TrimSpace(pack.Title)
	if name != "" {
		b.WriteString("材料名称：")
		b.WriteString(name)
		b.WriteByte('\n')
	}
	if nodeID != "" {
		nodes, _ := s.store.MapNodes(ctx, pack.ID)
		title := ""
		for _, n := range nodes {
			if n.ID == nodeID {
				title = n.Title
				break
			}
		}
		if strings.TrimSpace(title) == "" {
			return "", nil, codeErr("COURSE_MATERIAL_INSUFFICIENT")
		}
		b.WriteString("限定知识点：")
		b.WriteString(title)
		b.WriteByte('\n')
		b.WriteString("只讲解与该知识点相关的材料内容，不要扩成整包课程。")
		b.WriteByte('\n')
	}
	// 知识点课程同样使用知识包全部已导入材料，由上面的限定文字约束只讲该知识点。
	mats, err := s.practiceMaterialsForNode(ctx, pack.ID, "")
	if err != nil {
		return "", nil, codeErr("INTERNAL")
	}
	usable := make([]airuntime.S02Material, 0, len(mats))
	images := 0
	var texts []string
	for _, sm := range mats {
		if strings.HasPrefix(sm.ContentType, "image/") {
			if len(sm.Body) == 0 && strings.TrimSpace(sm.URL) == "" {
				continue
			}
			images++
			usable = append(usable, sm)
			continue
		}
		if len(sm.Body) == 0 {
			continue
		}
		usable = append(usable, sm)
		if !strings.HasPrefix(sm.ContentType, "audio/") {
			texts = append(texts, string(sm.Body))
		}
	}
	if images == 0 && len(texts) == 0 && !hasAudio(usable) {
		return "", nil, codeErr("COURSE_MATERIAL_INSUFFICIENT")
	}
	b.WriteString("导入材料：")
	b.WriteByte('\n')
	if images > 0 {
		b.WriteString(fmt.Sprintf("图片材料见下方附图，共 %d 张，按上传顺序排列。", images))
		b.WriteByte('\n')
	}
	for _, txt := range texts {
		b.WriteString(txt)
		b.WriteString("\n\n")
	}
	return b.String(), usable, nil
}

func hasAudio(mats []airuntime.S02Material) bool {
	for _, m := range mats {
		if strings.HasPrefix(m.ContentType, "audio/") && len(m.Body) > 0 {
			return true
		}
	}
	return false
}

// buildS04UserText assembles the prompt B input: imported materials, the
// current step (title, explanation, list, questions), earlier follow-up
// questions and replies, and the user's current question. Images are attached
// by the provider; the text only notes how many images follow.
func buildS04UserText(content stepCourseContent, step stepCourseStep, question string, materials []airuntime.S02Material, earlier []stepCourseAskEntry) string {
	var b strings.Builder
	b.WriteString("导入材料：\n")
	images := 0
	wroteText := false
	for _, m := range materials {
		if strings.HasPrefix(m.ContentType, "image/") {
			if len(m.Body) > 0 || strings.TrimSpace(m.URL) != "" {
				images++
			}
			continue
		}
		if len(m.Body) == 0 || strings.HasPrefix(m.ContentType, "audio/") {
			continue
		}
		b.Write(m.Body)
		b.WriteString("\n\n")
		wroteText = true
	}
	if images > 0 {
		b.WriteString(fmt.Sprintf("图片材料见下方附图，共 %d 张，按上传顺序排列。\n", images))
	}
	if images == 0 && !wroteText {
		b.WriteString("（无可用文字材料）\n")
	}
	b.WriteString("课程标题：")
	b.WriteString(content.CourseTitle)
	b.WriteByte('\n')
	b.WriteString("当前步骤：")
	b.WriteString(step.Title)
	b.WriteByte('\n')
	b.WriteString("步骤讲解：")
	b.WriteString(step.Explain.Lead)
	b.WriteByte('\n')
	if strings.TrimSpace(step.Explain.ListTitle) != "" || len(step.Explain.Items) > 0 {
		if strings.TrimSpace(step.Explain.ListTitle) != "" {
			b.WriteString("列表：")
			b.WriteString(step.Explain.ListTitle)
			b.WriteByte('\n')
		}
		for _, it := range step.Explain.Items {
			b.WriteString(fmt.Sprintf("%d. %s：%s\n", it.Index, it.Title, it.Body))
		}
	}
	if step.Explain.Closing != "" {
		b.WriteString(step.Explain.Closing)
		b.WriteByte('\n')
	}
	for i, q := range step.Questions {
		b.WriteString(fmt.Sprintf("当前题目 %d：%s\n", i+1, q.Question))
		for _, c := range q.Choices {
			b.WriteString(c.OptionID + ". " + c.Text + "\n")
		}
	}
	if len(earlier) > 0 {
		b.WriteString("此前的追问和回复：\n")
		for _, e := range earlier {
			b.WriteString(fmt.Sprintf("（第 %d 步）问：%s\n答：%s", e.StepIndex, e.Question, e.Reply.Lead))
			for _, bl := range e.Reply.Bullets {
				b.WriteString(" " + bl.Lead + bl.Text)
			}
			b.WriteByte('\n')
		}
	}
	b.WriteString("用户这次的问题：")
	b.WriteString(question)
	return b.String()
}

func findStep(steps []stepCourseStep, index int) *stepCourseStep {
	for i := range steps {
		if steps[i].Index == index {
			return &steps[i]
		}
	}
	return nil
}

func parseAndValidateStepCourse(raw string) (stepCourseContent, bool) {
	raw = strings.TrimSpace(raw)
	if raw == "" {
		return stepCourseContent{}, false
	}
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
			return stepCourseContent{}, false
		}
		if err := json.Unmarshal([]byte(raw[start:end+1]), &content); err != nil {
			return stepCourseContent{}, false
		}
	}
	if strings.TrimSpace(content.SkipReason) != "" {
		content.CourseTitle = ""
		content.Steps = nil
		return content, true
	}
	if !validateStepCourseSelfCheck(content) {
		return stepCourseContent{}, false
	}
	return content, true
}

func validateStepCourseSelfCheck(c stepCourseContent) bool {
	if len(c.Steps) == 0 {
		return false
	}
	questionCount := 0
	for i, step := range c.Steps {
		if step.Index != i+1 {
			return false
		}
		if strings.TrimSpace(step.Title) == "" || strings.TrimSpace(step.Explain.Lead) == "" {
			return false
		}
		if strings.TrimSpace(step.Followups.ExplainMore.Lead) == "" || strings.TrimSpace(step.Followups.MoreDetails.Lead) == "" {
			return false
		}
		for _, q := range step.Questions {
			questionCount++
			if len(q.Choices) != 4 || len(q.CorrectOptionIDs) != 1 || strings.TrimSpace(q.Explanation) == "" {
				return false
			}
			ids := map[string]bool{}
			for _, ch := range q.Choices {
				ids[ch.OptionID] = true
			}
			for _, want := range []string{"a", "b", "c", "d"} {
				if !ids[want] {
					return false
				}
			}
			correct := q.CorrectOptionIDs[0]
			if !ids[correct] {
				return false
			}
			mode := strings.TrimSpace(q.Hint.Mode)
			if mode != "remove_option" && mode != "first_letter" {
				return false
			}
			if mode == "remove_option" {
				if q.Hint.RemoveOptionID == "" || q.Hint.RemoveOptionID == correct || !ids[q.Hint.RemoveOptionID] {
					return false
				}
			}
			if mode == "first_letter" && strings.TrimSpace(q.Hint.AnswerFirstLetter) == "" {
				return false
			}
		}
	}
	return questionCount >= 1
}

func parseStepCourseAskReply(raw string) (stepCourseAskReply, bool) {
	raw = strings.TrimSpace(raw)
	if strings.HasPrefix(raw, "```") {
		raw = strings.TrimPrefix(raw, "```json")
		raw = strings.TrimPrefix(raw, "```")
		if i := strings.LastIndex(raw, "```"); i >= 0 {
			raw = raw[:i]
		}
		raw = strings.TrimSpace(raw)
	}
	var reply stepCourseAskReply
	if err := json.Unmarshal([]byte(raw), &reply); err != nil {
		start := strings.Index(raw, "{")
		end := strings.LastIndex(raw, "}")
		if start < 0 || end <= start {
			return stepCourseAskReply{}, false
		}
		if err := json.Unmarshal([]byte(raw[start:end+1]), &reply); err != nil {
			return stepCourseAskReply{}, false
		}
	}
	if strings.TrimSpace(reply.Lead) == "" {
		return stepCourseAskReply{}, false
	}
	return reply, true
}

