package knowledge

import (
	"context"
	"strconv"
	"strings"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
)

func (s *Service) importSettingsOf(ctx context.Context, jobID string) (target *int, hint string) {
	lib, ok := s.library()
	if !ok {
		return nil, ""
	}
	target, instruction, keep, found, err := lib.LoadImportSettings(ctx, jobID)
	if err != nil || !found {
		return nil, ""
	}
	parts := make([]string, 0, 3)
	if target != nil && *target > 0 {
		parts = append(parts, "目标卡片数："+strconv.Itoa(*target)+"。整次导入生成的题卡总数不要超过这个数量。")
	}
	if strings.TrimSpace(instruction) != "" {
		parts = append(parts, "给 AI 的说明："+strings.TrimSpace(instruction))
	}
	if keep {
		parts = append(parts, "保留原文：题卡尽量沿用材料原句，不要改写原有表述。")
	}
	return target, strings.Join(parts, "\\n")
}

func (s *Service) withImportSettings(ctx context.Context, jobID string) (context.Context, *int) {
	target, hint := s.importSettingsOf(ctx, jobID)
	return airuntime.WithImportHint(ctx, hint), target
}

func (s *Service) trimImportPrefetch(ctx context.Context, jobID string) {
	target, _ := s.importSettingsOf(ctx, jobID)
	if target == nil || *target <= 0 {
		return
	}
	lib, ok := s.library()
	if !ok {
		return
	}
	_ = lib.TrimPrefetch(ctx, jobID, *target)
}

func prefetchLimit(target *int, total int) int {
	if target == nil || *target <= 0 {
		return 0
	}
	remain := *target - total
	if remain < 1 {
		return 1
	}
	return remain
}
