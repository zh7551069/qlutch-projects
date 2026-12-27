package knowledge

import (
	"context"
	"strconv"
	"strings"
)

const thinkingBrowse = "正在通览照片，识别大纲章节…"

func (s *Service) noteThinking(ctx context.Context, jobID, step string) {
	lib, ok := s.library()
	if !ok {
		return
	}
	_ = lib.AppendThinking(ctx, jobID, step)
}

func (s *Service) replaceThinkingTail(ctx context.Context, jobID, step string) {
	lib, ok := s.library()
	if !ok {
		return
	}
	steps, err := lib.LoadThinking(ctx, jobID)
	if err != nil {
		return
	}
	if len(steps) > 0 && strings.HasPrefix(steps[len(steps)-1], "正在为「") {
		steps[len(steps)-1] = step
	} else {
		steps = append(steps, step)
	}
	_ = lib.SaveThinking(ctx, jobID, steps)
}

func (s *Service) noteOutlineThinking(ctx context.Context, jobID string, nodes []mapNode) {
	lib, ok := s.library()
	if !ok {
		return
	}
	steps, _ := lib.LoadThinking(ctx, jobID)
	steps = dropProgressThinking(steps)
	if len(steps) == 0 {
		steps = []string{thinkingBrowse}
	}
	for _, step := range outlineThinkingSteps(nodes) {
		if len(steps) == 0 || steps[len(steps)-1] != step {
			steps = append(steps, step)
		}
	}
	_ = lib.SaveThinking(ctx, jobID, steps)
}

func outlineThinkingSteps(nodes []mapNode) []string {
	chapters := make([]string, 0)
	points := 0
	for _, node := range nodes {
		switch node.Kind {
		case "chapter":
			if title := strings.TrimSpace(node.Title); title != "" {
				chapters = append(chapters, title)
			}
		case "point":
			points++
		}
	}
	steps := []string{"已通览照片"}
	if len(chapters) > 0 {
		steps = append(steps, "已识别 "+strconv.Itoa(len(chapters))+" 个章节："+chapterSummary(chapters))
	}
	if points > 0 {
		steps = append(steps, "已整理 "+strconv.Itoa(points)+" 个知识点")
	}
	return steps
}

func chapterSummary(chapters []string) string {
	names := make([]string, 0, len(chapters))
	for _, chapter := range chapters {
		if title := strings.TrimSpace(chapter); title != "" {
			names = append(names, title)
		}
	}
	if len(names) == 0 {
		return ""
	}
	head := names
	if len(head) > 3 {
		head = head[:3]
	}
	summary := strings.Join(head, "、")
	if len(names) > 3 {
		summary += " 等"
	}
	return summary
}

func dropProgressThinking(steps []string) []string {
	out := make([]string, 0, len(steps))
	for _, step := range steps {
		step = strings.TrimSpace(step)
		if step == "" || isProgressThinking(step) {
			continue
		}
		out = append(out, step)
	}
	return out
}

func isProgressThinking(step string) bool {
	if strings.HasPrefix(step, "cards=") {
		return true
	}
	if strings.HasPrefix(step, "正在生成题卡，已生成 ") && strings.HasSuffix(step, " 张") {
		return true
	}
	if strings.HasPrefix(step, "已生成 ") && strings.HasSuffix(step, " 张题卡") {
		return true
	}
	return false
}

func (s *Service) thinkingStepsForJob(ctx context.Context, item *job) []string {
	lib, ok := s.library()
	if !ok || item == nil {
		return nil
	}
	stored, err := lib.LoadThinking(ctx, item.ID)
	if err != nil {
		stored = nil
	}
	steps := dropProgressThinking(stored)
	if len(steps) == 1 && steps[0] == "正在准备生成题卡…" {
		steps = nil
	}
	if len(steps) > 0 {
		return steps
	}
	if item.Status == statusAccepted || item.Status == statusRunning {
		return []string{thinkingBrowse}
	}
	if item.Status != statusMapReady {
		return steps
	}
	nodes, err := s.store.MapNodes(ctx, item.PackID)
	if err != nil {
		nodes = nil
	}
	steps = append([]string{thinkingBrowse}, outlineThinkingSteps(nodes)...)
	if strings.Contains(item.ProgressMessage, "complete=1") {
		return steps
	}
	points := 0
	chapters := 0
	for _, node := range nodes {
		if node.Kind == "point" {
			points++
		}
		if node.Kind == "chapter" {
			chapters++
		}
	}
	if points > 0 || chapters > 0 {
		steps = append(steps, "正在准备生成题卡…")
	} else {
		steps = append(steps, "正在整理知识点…")
	}
	return steps
}
