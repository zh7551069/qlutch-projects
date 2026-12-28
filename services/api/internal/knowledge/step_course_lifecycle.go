package knowledge

import (
	"context"
	"encoding/json"
	"fmt"
	"strings"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

func (s *Service) DeleteStepCourse(ctx context.Context, accessToken, packID, courseID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	packID = strings.TrimSpace(packID)
	courseID = strings.TrimSpace(courseID)
	if packID == "" || courseID == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	found, err := s.findStepCourseByID(ctx, account.UserID, packID, courseID)
	if err != nil || found == nil {
		return Result{Err: codeErr("COURSE_NOT_FOUND")}
	}
	now := s.now()
	if err := s.store.SoftDeleteStepCourse(ctx, found.ID, now, now); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	body, _ := json.Marshal(map[string]any{"ok": true, "course_id": courseID})
	return Result{Status: 200, Body: body}
}

func (s *Service) RegenerateStepCourse(ctx context.Context, accessToken, packID, courseID string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	packID = strings.TrimSpace(packID)
	courseID = strings.TrimSpace(courseID)
	if packID == "" || courseID == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	s.maybeUpgradeS03Inventory(ctx)
	mismatch := s.s03InventoryMismatch(ctx)
	found, err := s.findStepCourseByID(ctx, account.UserID, packID, courseID)
	if err != nil || found == nil {
		return Result{Err: codeErr("COURSE_NOT_FOUND")}
	}
	pack, err := s.store.FindPack(ctx, packID)
	if err != nil || pack == nil || pack.UserID != account.UserID {
		return Result{Err: codeErr("PACK_NOT_FOUND")}
	}
	content, genErr := s.generateStepCourse(ctx, pack, found.NodeID)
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
	accent := found.AccentColor
	if !isCourseAccent(accent) {
		if picked, e := pickCourseAccent(); e == nil {
			accent = picked
		} else {
			accent = "#6C5CE7"
		}
	}
	row := stepCourseRow{
		ID:                 found.ID,
		UserID:             found.UserID,
		PackID:             found.PackID,
		NodeID:             found.NodeID,
		CourseTitle:        content.CourseTitle,
		ContentJSON:        raw,
		AskLogJSON:         json.RawMessage("[]"),
		AccentColor:        accent,
		DeletedStepIndexes: json.RawMessage("[]"),
		ProgressJSON:       json.RawMessage("{}"),
		AnswerResultsJSON:  json.RawMessage("{}"),
		DeletedAt:          nil,
		CreatedAt:          found.CreatedAt,
		UpdatedAt:          now,
	}
	if err := s.store.UpsertStepCourse(ctx, row); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	stored, err := s.store.FindStepCourse(ctx, account.UserID, packID, found.NodeID)
	if err != nil || stored == nil {
		return Result{Status: 200, Body: s.stepCourseDTO(ctx, account, &row, mismatch)}
	}
	return Result{Status: 200, Body: s.stepCourseDTO(ctx, account, stored, mismatch)}
}

func (s *Service) SaveStepCourseDeletedSteps(ctx context.Context, accessToken, packID, courseID string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	found, err := s.findStepCourseByID(ctx, account.UserID, strings.TrimSpace(packID), strings.TrimSpace(courseID))
	if err != nil || found == nil {
		return Result{Err: codeErr("COURSE_NOT_FOUND")}
	}
	var req struct {
		DeletedStepIndexes []int `json:"deleted_step_indexes"`
	}
	if err := json.Unmarshal(raw, &req); err != nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	indexes := req.DeletedStepIndexes
	if indexes == nil {
		indexes = []int{}
	}
	payload, _ := json.Marshal(indexes)
	now := s.now()
	if err := s.store.UpdateStepCourseMeta(ctx, found.ID, found.AccentColor, payload, found.ProgressJSON, found.AnswerResultsJSON, found.DeletedAt, now); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	found.DeletedStepIndexes = payload
	found.UpdatedAt = now
	return Result{Status: 200, Body: s.stepCourseDTO(ctx, account, found)}
}

func (s *Service) SaveStepCourseProgress(ctx context.Context, accessToken, packID, courseID string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	found, err := s.findStepCourseByID(ctx, account.UserID, strings.TrimSpace(packID), strings.TrimSpace(courseID))
	if err != nil || found == nil {
		return Result{Err: codeErr("COURSE_NOT_FOUND")}
	}
	var progress stepCourseProgress
	if err := json.Unmarshal(raw, &progress); err != nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	if progress.LearnedExplains == nil {
		progress.LearnedExplains = []string{}
	}
	if progress.PracticedQuestions == nil {
		progress.PracticedQuestions = []string{}
	}
	payload, _ := json.Marshal(progress)
	now := s.now()
	if err := s.store.UpdateStepCourseMeta(ctx, found.ID, found.AccentColor, found.DeletedStepIndexes, payload, found.AnswerResultsJSON, found.DeletedAt, now); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	found.ProgressJSON = payload
	found.UpdatedAt = now
	return Result{Status: 200, Body: s.stepCourseDTO(ctx, account, found)}
}

func (s *Service) AnswerStepCourseQuestion(ctx context.Context, accessToken, packID, courseID string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	found, err := s.findStepCourseByID(ctx, account.UserID, strings.TrimSpace(packID), strings.TrimSpace(courseID))
	if err != nil || found == nil {
		return Result{Err: codeErr("COURSE_NOT_FOUND")}
	}
	var req struct {
		StepIndex     int    `json:"step_index"`
		QuestionIndex int    `json:"question_index"`
		SelectedID    string `json:"selected_id"`
		ShowAnswer    bool   `json:"show_answer"`
	}
	if err := json.Unmarshal(raw, &req); err != nil || req.StepIndex < 1 || req.QuestionIndex < 0 {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	var content stepCourseContent
	if err := json.Unmarshal(found.ContentJSON, &content); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	step := findStep(content.Steps, req.StepIndex)
	if step == nil || req.QuestionIndex >= len(step.Questions) {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	q := step.Questions[req.QuestionIndex]
	key := fmt.Sprintf("step:%d:q:%d", req.StepIndex, req.QuestionIndex)
	results := map[string]stepCourseAnswerResult{}
	if len(found.AnswerResultsJSON) > 0 {
		_ = json.Unmarshal(found.AnswerResultsJSON, &results)
	}
	prev := results[key]
	if prev.SettledCorrect {
		body, _ := json.Marshal(map[string]any{
			"already_settled": true,
			"correct":         true,
			"answer_results":  results,
		})
		return Result{Status: 200, Body: body}
	}

	day := s.practiceDay()
	wallet, werr := s.loadWallet(ctx, account.UserID, day, account)
	if werr != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	progress := stepCourseProgress{}
	if len(found.ProgressJSON) > 0 {
		_ = json.Unmarshal(found.ProgressJSON, &progress)
	}

	correctIDs := map[string]bool{}
	for _, id := range q.CorrectOptionIDs {
		correctIDs[id] = true
	}
	isCorrect := !req.ShowAnswer && correctIDs[req.SelectedID]
	cfg := practiceRewardConfig()

	out := map[string]any{
		"correct":              isCorrect,
		"show_answer":          req.ShowAnswer,
		"xp_delta":             0,
		"coins_delta":          0,
		"combo":                progress.Combo,
		"max_combo":            progress.MaxCombo,
		"focus_remaining":      wallet.Focus,
		"yellow_heart_count":   progress.YellowHearts,
		"hint_remaining_today": s.hintRemainingToday(ctx, account.UserID),
		"hint_inventory":       s.hintInventoryOf(ctx, account.UserID, account),
		"check_in":             false,
		"egg_dropped":          false,
		"focus_exhausted":      false,
		"course_xp":            progress.CourseXP,
	}

	if req.ShowAnswer {
		prev.ShowedAnswer = true
		prev.EverWrong = true
		progress.Combo = 0
		markPracticed(&progress, key)
	} else if isCorrect {
		isRetry := prev.EverWrong || prev.ShowedAnswer
		xp := cfg.XPFirstCorrect
		source := "course.first_correct_xp"
		if isRetry {
			xp = cfg.XPRetryCorrect
			source = "course.retry_correct_xp"
		}
		if prev.HintUsed == 0 {
			progress.Combo++
			if progress.Combo > progress.MaxCombo {
				progress.MaxCombo = progress.Combo
			}
			xp = comboMultiplied(xp, progress.Combo)
		} else {
			progress.Combo = 0
		}
		progress.CourseXP += xp
		_ = s.applyLedger(ctx, wallet, ledgerEntry{
			UserID: wallet.UserID, Asset: "xp", Delta: xp, Source: source,
			DedupeKey: found.ID + ":" + key + ":xp", RefType: "step_course", RefID: found.ID,
		})
		out["xp_delta"] = xp
		coins := 0
		if !isRetry {
			coins = cfg.CoinsFirstCorrect
			_ = s.applyLedger(ctx, wallet, ledgerEntry{
				UserID: wallet.UserID, Asset: "coins", Delta: coins, Source: "course.first_correct_coins",
				DedupeKey: found.ID + ":" + key + ":coins", RefType: "step_course", RefID: found.ID,
			})
		}
		out["coins_delta"] = coins
		if s.maybeDropYellowCourse(&progress, wallet) {
			_ = s.applyLedger(ctx, wallet, ledgerEntry{
				UserID: wallet.UserID, Asset: "yellow_heart", Delta: 1, Source: "course.yellow_drop",
				DedupeKey: found.ID + ":" + key + ":yellow", RefType: "step_course", RefID: found.ID,
			})
			out["yellow_dropped"] = true
		}
		prev.Correct = true
		prev.SettledCorrect = true
		prev.SelectedID = req.SelectedID
		markPracticed(&progress, key)
		if noteQuestionForStreak(wallet, day, found.ID) {
			out["check_in"] = true
		}
		if noteAnsweredForCatch(wallet, day, found.ID) {
			out["egg_dropped"] = true
		} else {
			noteHatchProgress(wallet, found.ID)
		}
	} else {
		prev.EverWrong = true
		prev.WrongIDs = appendUnique(prev.WrongIDs, req.SelectedID)
		prev.SelectedID = req.SelectedID
		progress.Combo = 0
		markPracticed(&progress, key)
		if heartErr := s.consumeCourseHeart(ctx, &progress, wallet, found.ID, key); heartErr != nil {
			if heartErr.Code == "PRACTICE_FOCUS_COOLDOWN" {
				out["focus_exhausted"] = true
			} else {
				return Result{Err: heartErr}
			}
		}
		if noteQuestionForStreak(wallet, day, found.ID) {
			out["check_in"] = true
		}
		if noteAnsweredForCatch(wallet, day, found.ID) {
			out["egg_dropped"] = true
		} else {
			noteHatchProgress(wallet, found.ID)
		}
	}

	results[key] = prev
	answersRaw, _ := json.Marshal(results)
	progressRaw, _ := json.Marshal(progress)
	now := s.now()
	if err := s.store.UpdateStepCourseMeta(ctx, found.ID, found.AccentColor, found.DeletedStepIndexes, progressRaw, answersRaw, found.DeletedAt, now); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if err := s.commitEconomy(ctx, wallet, nil, day, 0, practiceQuota{}, nil, "", nil); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}

	out["combo"] = progress.Combo
	out["max_combo"] = progress.MaxCombo
	out["course_xp"] = progress.CourseXP
	out["focus_remaining"] = wallet.Focus
	out["yellow_heart_count"] = progress.YellowHearts
	out["hint_remaining_today"] = s.hintRemainingToday(ctx, account.UserID)
	out["hint_inventory"] = s.hintInventoryOf(ctx, account.UserID, account)
	if isCorrect {
		out["streak_day_count"] = streakDayCountForAnswerResponse(wallet, day)
		practiceDay := s.practiceDay()
		out["practice_day"] = practiceDay
		out["streak_day_text_shown"] = streakDayTextShown(wallet, practiceDay)
	}
	out["answer_results"] = results
	out["progress"] = progress
	body, _ := json.Marshal(out)
	return Result{Status: 200, Body: body}
}

func (s *Service) HintStepCourseQuestion(ctx context.Context, accessToken, packID, courseID string, raw []byte) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	found, err := s.findStepCourseByID(ctx, account.UserID, strings.TrimSpace(packID), strings.TrimSpace(courseID))
	if err != nil || found == nil {
		return Result{Err: codeErr("COURSE_NOT_FOUND")}
	}
	var req struct {
		StepIndex     int `json:"step_index"`
		QuestionIndex int `json:"question_index"`
	}
	if err := json.Unmarshal(raw, &req); err != nil || req.StepIndex < 1 || req.QuestionIndex < 0 {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	var content stepCourseContent
	if err := json.Unmarshal(found.ContentJSON, &content); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	step := findStep(content.Steps, req.StepIndex)
	if step == nil || req.QuestionIndex >= len(step.Questions) {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	q := step.Questions[req.QuestionIndex]
	dedupe := fmt.Sprintf("%s:%s:step:%d:q:%d:hint", packID, courseID, req.StepIndex, req.QuestionIndex)
	if herr := s.consumeCourseHintQuota(ctx, account.UserID, account, dedupe); herr != nil {
		return Result{Err: herr}
	}
	key := fmt.Sprintf("step:%d:q:%d", req.StepIndex, req.QuestionIndex)
	results := map[string]stepCourseAnswerResult{}
	if len(found.AnswerResultsJSON) > 0 {
		_ = json.Unmarshal(found.AnswerResultsJSON, &results)
	}
	prev := results[key]
	prev.HintUsed++
	results[key] = prev
	answersRaw, _ := json.Marshal(results)
	now := s.now()
	if err := s.store.UpdateStepCourseMeta(ctx, found.ID, found.AccentColor, found.DeletedStepIndexes, found.ProgressJSON, answersRaw, found.DeletedAt, now); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}

	body, _ := json.Marshal(map[string]any{
		"hint": map[string]any{
			"mode":                q.Hint.Mode,
			"remove_option_id":    q.Hint.RemoveOptionID,
			"answer_first_letter": q.Hint.AnswerFirstLetter,
			"text":                q.Hint.Text,
		},
		"hint_remaining_today": s.hintRemainingToday(ctx, account.UserID),
		"hint_inventory":       s.hintInventoryOf(ctx, account.UserID, account),
		"answer_results":       results,
	})
	return Result{Status: 200, Body: body}
}

func markPracticed(p *stepCourseProgress, key string) {
	for _, existing := range p.PracticedQuestions {
		if existing == key {
			return
		}
	}
	p.PracticedQuestions = append(p.PracticedQuestions, key)
}

func appendUnique(list []string, id string) []string {
	for _, x := range list {
		if x == id {
			return list
		}
	}
	return append(list, id)
}

func (s *Service) hintRemainingToday(ctx context.Context, userID string) int {
	quota, err := s.store.PracticeQuota(ctx, userID, s.practiceDay())
	if err != nil {
		return 0
	}
	return hintRemaining(quota.Hint)
}

func (s *Service) hintInventoryOf(ctx context.Context, userID string, account identity.AccountSnapshot) int {
	day := s.practiceDay()
	wallet, err := s.loadWallet(ctx, userID, day, account)
	if err != nil {
		return 0
	}
	return wallet.HintInventory
}

func (s *Service) consumeCourseHintQuota(ctx context.Context, userID string, account identity.AccountSnapshot, dedupeKey string) *Error {
	day := s.practiceDay()
	quota, err := s.store.PracticeQuota(ctx, userID, day)
	if err != nil {
		return codeErr("INTERNAL")
	}
	wallet, werr := s.loadWallet(ctx, userID, day, account)
	if werr != nil {
		return codeErr("INTERNAL")
	}
	remainingToday := hintRemaining(quota.Hint)
	switch {
	case remainingToday > 0:
		if err := s.commitEconomy(ctx, wallet, nil, day, 0, practiceQuota{Hint: 1}, nil, "", nil); err != nil {
			return codeErr("INTERNAL")
		}
	case wallet.HintInventory > 0:
		if err := s.applyLedger(ctx, wallet, ledgerEntry{
			UserID: wallet.UserID, Asset: "hint_inventory", Delta: -1, Source: "course.hint_use",
			DedupeKey: dedupeKey, RefType: "course_hint", RefID: dedupeKey,
		}); err != nil {
			return codeErr("INTERNAL")
		}
		if err := s.commitEconomy(ctx, wallet, nil, day, 0, practiceQuota{}, nil, "", nil); err != nil {
			return codeErr("INTERNAL")
		}
	default:
		return codeErr("PRACTICE_HINT_EXHAUSTED")
	}
	return nil
}

func (s *Service) maybeDropYellowCourse(progress *stepCourseProgress, wallet *economyWallet) bool {
	session := &practiceSession{ID: "course", YellowHearts: progress.YellowHearts, YellowDropped: progress.YellowDropped}
	ok := s.maybeDropYellow(session, wallet)
	if ok {
		progress.YellowHearts = session.YellowHearts
		progress.YellowDropped = session.YellowDropped
	}
	return ok
}

func (s *Service) consumeCourseHeart(ctx context.Context, progress *stepCourseProgress, wallet *economyWallet, courseID, key string) *Error {
	if progress.YellowHearts > 0 {
		progress.YellowHearts--
		_ = s.applyLedger(ctx, wallet, ledgerEntry{
			UserID: wallet.UserID, Asset: "yellow_heart", Delta: -1, Source: "course.wrong_focus",
			DedupeKey: courseID + ":" + key + ":yellow_heart", RefType: "step_course", RefID: courseID,
		})
		return nil
	}
	if wallet.Focus <= 0 {
		return codeErr("PRACTICE_FOCUS_COOLDOWN")
	}
	_ = s.applyLedger(ctx, wallet, ledgerEntry{
		UserID: wallet.UserID, Asset: "focus", Delta: -1, Source: "course.wrong_focus",
		DedupeKey: courseID + ":" + key + ":focus", RefType: "step_course", RefID: courseID,
	})
	return nil
}

func (s *Service) maybeUpgradeS03Inventory(ctx context.Context) {
	item, ok, err := s.store.FindPromptTemplate(ctx, "scene", airuntime.SceneS03)
	if err != nil || !ok {
		return
	}
	body := strings.TrimSpace(item.Body)
	if body == "" || strings.Contains(body, airuntime.LegacyS03Marker()) || body == airuntime.PreviousDefaultS03Prompt() || body == airuntime.PreReplacementCurrentDefaultS03Prompt() {
		if body != "" && body != airuntime.DefaultS03Prompt {
			verNo, verr := s.store.NextPromptVersionNo(ctx, item.ID)
			if verr == nil {
				_ = s.store.InsertPromptVersion(ctx, promptTemplateVersion{
					VersionID:  newPromptVersionID(item.ID, verNo),
					TemplateID: item.ID,
					VersionNo:  verNo,
					Title:      item.Title + " (pre-blocks upgrade)",
					Body:       body,
					Source:     "step_course_blocks_upgrade",
					CreatedAt:  s.now(),
				})
			}
		}
		item.Body = airuntime.DefaultS03Prompt
		item.BodySource = "default"
		_ = s.store.UpsertPromptTemplate(ctx, item)
	}
}

func (s *Service) s03InventoryMismatch(ctx context.Context) string {
	item, ok, err := s.store.FindPromptTemplate(ctx, "scene", airuntime.SceneS03)
	if err != nil || !ok {
		return ""
	}
	body := strings.TrimSpace(item.Body)
	if body == "" || strings.Contains(body, airuntime.LegacyS03Marker()) || body == airuntime.PreviousDefaultS03Prompt() || body == airuntime.PreReplacementCurrentDefaultS03Prompt() || body == strings.TrimSpace(airuntime.DefaultS03Prompt) {
		return ""
	}
	return "S03 inventory body differs from previous default; left unchanged; generation still uses upgraded DefaultS03Prompt"
}
