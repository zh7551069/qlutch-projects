package knowledge

import (
	"path/filepath"
	"strings"
)

// practicePointClass decides whether a map point should call the model.
// It never deletes or rewrites map nodes.
type practicePointClass struct {
	Kind   string // eligible | skip_filename | skip_placeholder
	Hint   string // "" | structure_focus
	Reason string
}

// classifyPracticePoint applies explicit title rules.
// Short real labels such as "db", "内存", "Plan & Execute" stay eligible.
// Group titles and tool lists stay eligible (optional structure_focus hint).
func classifyPracticePoint(title string) practicePointClass {
	title = strings.TrimSpace(title)
	if title == "" {
		return practicePointClass{Kind: "skip_placeholder", Reason: "empty title"}
	}
	lower := strings.ToLower(title)
	if strings.Contains(title, "<") && strings.Contains(title, ">") {
		return practicePointClass{Kind: "skip_placeholder", Reason: "placeholder markers"}
	}
	if strings.HasPrefix(title, "示例：") || strings.HasPrefix(title, "示例:") {
		return practicePointClass{Kind: "skip_placeholder", Reason: "example marker"}
	}
	if looksLikeFilenameTitle(title, lower) {
		return practicePointClass{Kind: "skip_filename", Reason: "filename or path"}
	}
	hint := ""
	if looksLikeStructureTitle(title) {
		hint = "structure_focus"
	}
	return practicePointClass{Kind: "eligible", Hint: hint}
}

func looksLikeFilenameTitle(title, lower string) bool {
	if strings.ContainsAny(title, "/\\") {
		return true
	}
	exts := []string{".md", ".pdf", ".docx", ".doc", ".pptx", ".ppt", ".txt", ".xlsx", ".csv"}
	for _, ext := range exts {
		if strings.HasSuffix(lower, ext) {
			return true
		}
	}
	base := filepath.Base(strings.ReplaceAll(title, "\\", "/"))
	for _, ext := range exts {
		if strings.HasSuffix(strings.ToLower(base), ext) {
			return true
		}
	}
	return false
}

func looksLikeStructureTitle(title string) bool {
	if strings.Count(title, ",") >= 2 || strings.Count(title, "，") >= 2 {
		return true
	}
	if strings.Contains(title, "&") || strings.Contains(title, "＆") {
		return true
	}
	return false
}

type practiceNodeContext struct {
	ParentTitle   string
	SiblingTitles []string
}

func practiceNodeContextOf(nodes []mapNode, node mapNode) practiceNodeContext {
	var parentTitle string
	if node.ParentID != "" {
		for _, item := range nodes {
			if item.ID == node.ParentID {
				parentTitle = strings.TrimSpace(item.Title)
				break
			}
		}
	}
	var siblings []string
	for _, item := range nodes {
		if item.ID == node.ID {
			continue
		}
		if item.ParentID == node.ParentID && item.Kind == node.Kind {
			title := strings.TrimSpace(item.Title)
			if title == "" {
				continue
			}
			siblings = append(siblings, title)
		}
	}
	return practiceNodeContext{ParentTitle: parentTitle, SiblingTitles: siblings}
}

func clipPracticeLogText(text string, maxRunes int) string {
	text = strings.Join(strings.Fields(text), " ")
	if maxRunes <= 0 {
		maxRunes = 500
	}
	runes := []rune(text)
	if len(runes) <= maxRunes {
		return text
	}
	keep := maxRunes / 2
	if keep < 80 {
		keep = 80
	}
	return string(runes[:keep]) + " … " + string(runes[len(runes)-keep:])
}
