package knowledge

// NaturalDisplayTitle returns the human-facing title for a prompt key.
// Internal keys (S01/S02/…) stay as database keys; the admin UI must not
// use those codes as the primary title.
func NaturalDisplayTitle(kind, key, storedTitle string) string {
	switch kind {
	case "scene":
		switch key {
		case "S01":
			return "导入资料生成知识地图"
		case "S02":
			return "AI 生成题卡"
		case "S03":
			return "AI 生成分步课程"
		case "S04":
			return "分步课程内追问"
		case "S05", "S06":
			return "未使用（" + key + "）"
		}
	case "learning_mode":
		switch key {
		case "memory":
			return "记忆模式补充要求"
		case "notes":
			return "笔记（暂未开放）"
		case "step_by_step":
			return "逐步讲解（暂未开放）"
		}
	}
	if storedTitle != "" {
		return storedTitle
	}
	return key
}

// PromptUsageStatus classifies whether a template is wired into generation.
func PromptUsageStatus(kind, key string) string {
	switch kind {
	case "scene":
		switch key {
		case "S01", "S02", "S03", "S04":
			return "active"
		default:
			return "unused"
		}
	case "learning_mode":
		switch key {
		case "memory":
			return "active"
		case "notes", "step_by_step":
			return "not_open"
		default:
			return "unused"
		}
	default:
		return "unused"
	}
}

// DesiredSeedTitle is the title written for fresh seeds and title sync.
func DesiredSeedTitle(kind, key string) string {
	return NaturalDisplayTitle(kind, key, key)
}
