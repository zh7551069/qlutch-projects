package knowledge

import "testing"

func TestClassifyPracticePoint(t *testing.T) {
	cases := []struct {
		title string
		kind  string
	}{
		{"系统管理-组织架-信息.md", "skip_filename"},
		{"docs/guide.pdf", "skip_filename"},
		{"示例：登录流程", "skip_placeholder"},
		{"<系统名称>配置", "skip_placeholder"},
		{"db", "eligible"},
		{"内存", "eligible"},
		{"Plan & Execute", "eligible"},
		{"Agent Platform & Agent Runtime", "eligible"},
		{"shell, readfile, web-search, code interpreter", "eligible"},
		{"上下文投毒", "eligible"},
		{"面向普通员工", "eligible"},
		{"Skill / MCP / CLI", "eligible"},
		{"gateway / governance", "eligible"},
		{"TCP/IP", "eligible"},
		{"I/O", "eligible"},
		{"docs/uploads/guide.pdf", "skip_filename"},
		{"./notes/readme", "skip_filename"},
		{"C:\\docs\\a", "skip_filename"},
	}
	for _, tc := range cases {
		got := classifyPracticePoint(tc.title)
		if got.Kind != tc.kind {
			t.Fatalf("%q: kind=%s want %s (%s)", tc.title, got.Kind, tc.kind, got.Reason)
		}
	}
	if classifyPracticePoint("Plan & Execute").Hint != "structure_focus" {
		t.Fatal("expected structure_focus for Plan & Execute")
	}
	if classifyPracticePoint("shell, readfile, web-search, code interpreter").Hint != "structure_focus" {
		t.Fatal("expected structure_focus for tool list")
	}
	if classifyPracticePoint("db").Hint != "" {
		t.Fatal("short real title should not force structure_focus")
	}
}

func TestPracticeNodeContextOf(t *testing.T) {
	nodes := []mapNode{
		{ID: "cat", Kind: "catalog", Title: "Agent"},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "Runtime"},
		{ID: "a", ParentID: "ch", Kind: "point", Title: "内存"},
		{ID: "b", ParentID: "ch", Kind: "point", Title: "db"},
		{ID: "c", ParentID: "ch", Kind: "point", Title: "文件"},
	}
	ctx := practiceNodeContextOf(nodes, nodes[3])
	if ctx.ParentTitle != "Runtime" {
		t.Fatalf("parent=%q", ctx.ParentTitle)
	}
	if len(ctx.SiblingTitles) != 2 {
		t.Fatalf("siblings=%v", ctx.SiblingTitles)
	}
}
