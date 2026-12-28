package knowledge

import (
	"context"
	"encoding/json"
	"regexp"
	"strconv"
	"strings"
)

var courseVersionSuffix = regexp.MustCompile(`_V(\d+)$`)

func courseVersionBase(name string) string {
	trimmed := strings.TrimSpace(name)
	if trimmed == "" {
		trimmed = "未命名知识包"
	}
	base := strings.TrimSpace(courseVersionSuffix.ReplaceAllString(trimmed, ""))
	if base == "" {
		return trimmed
	}
	return base
}

func nextCourseVersionName(current string, existing []string) string {
	base := courseVersionBase(current)
	maxN := 0
	for _, raw := range existing {
		name := strings.TrimSpace(raw)
		if courseVersionBase(name) != base {
			continue
		}
		match := courseVersionSuffix.FindStringSubmatch(name)
		n := 0
		if len(match) > 1 {
			n, _ = strconv.Atoi(match[1])
		}
		if n > maxN {
			maxN = n
		}
	}
	return base + "_V" + strconv.Itoa(maxN+1)
}

func (s *Service) EnsureStepCourseNewVersion(ctx context.Context, accessToken, packID, requestedTitle string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	packID = strings.TrimSpace(packID)
	if packID == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	pack, err := s.store.FindPack(ctx, packID)
	if err != nil || pack == nil || pack.UserID != account.UserID {
		return Result{Err: codeErr("PACK_NOT_FOUND")}
	}
	rows, err := s.store.ListStepCoursesByUser(ctx, account.UserID)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	names := make([]string, 0)
	base := strings.TrimSpace(pack.Title)
	hasLive := false
	for _, row := range rows {
		if row.PackID != packID || row.DeletedAt != nil {
			continue
		}
		hasLive = true
		if title := strings.TrimSpace(row.CourseTitle); title != "" {
			names = append(names, title)
			if row.NodeID == "" && base == strings.TrimSpace(pack.Title) {
				base = title
			}
		}
	}
	if !hasLive {
		return s.EnsureStepCourse(ctx, accessToken, packID, "")
	}
	content, genErr := s.generateStepCourse(ctx, pack, "")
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
	title := strings.TrimSpace(requestedTitle)
	if title == "" {
		title = nextCourseVersionName(base, names)
	}
	content.CourseTitle = title
	raw, err := json.Marshal(content)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	now := s.now()
	accent, accentErr := pickCourseAccent()
	if accentErr != nil || accent == "" {
		accent = "#6C5CE7"
	}
	courseID := newID("crs_")
	row := stepCourseRow{
		ID:                 courseID,
		UserID:             account.UserID,
		PackID:             packID,
		NodeID:             "ver_" + courseID,
		CourseTitle:        title,
		ContentJSON:        raw,
		AskLogJSON:         json.RawMessage("[]"),
		AccentColor:        accent,
		DeletedStepIndexes: json.RawMessage("[]"),
		ProgressJSON:       json.RawMessage("{}"),
		AnswerResultsJSON:  json.RawMessage("{}"),
		CreatedAt:          now,
		UpdatedAt:          now,
	}
	if err := s.store.UpsertStepCourse(ctx, row); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return Result{Status: 200, Body: s.stepCourseDTO(ctx, account, &row)}
}
