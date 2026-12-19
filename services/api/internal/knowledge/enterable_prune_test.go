package knowledge

import (
	"strings"
	"testing"
)

func TestPruneMapNodesKeepsCompletePathDespiteBadSibling(t *testing.T) {
	long := strings.Repeat("超", 81)
	nodes := []mapNode{
		{ID: "c1", Kind: "catalog", Title: "好目录"},
		{ID: "h1", Kind: "chapter", ParentID: "c1", Title: "好章节"},
		{ID: "p1", Kind: "point", ParentID: "h1", Title: "好知识点"},
		{ID: "c2", Kind: "catalog", Title: ""},
		{ID: "h2", Kind: "chapter", ParentID: "c2", Title: "坏章节"},
		{ID: "p2", Kind: "point", ParentID: "h2", Title: "坏点"},
		{ID: "c3", Kind: "catalog", Title: "夹带超长"},
		{ID: "h3", Kind: "chapter", ParentID: "c3", Title: long},
		{ID: "p3", Kind: "point", ParentID: "h3", Title: "点"},
		{ID: "c4", Kind: "catalog", Title: "另一目录"},
		{ID: "h4", Kind: "chapter", ParentID: "c4", Title: "章"},
		{ID: "p4", Kind: "point", ParentID: "h4", Title: "有换行\n不行"},
	}
	pruned := pruneMapNodes(nodes)
	if !enterableNodes(pruned) {
		t.Fatal("expected pruned map with one complete path to be enterable")
	}
	if len(pruned) != 3 {
		t.Fatalf("pruned len = %d want 3", len(pruned))
	}
	for _, n := range pruned {
		if n.ID != "c1" && n.ID != "h1" && n.ID != "p1" {
			t.Fatalf("unexpected kept node %s", n.ID)
		}
		if badNodeTitle(n.Title) {
			t.Fatalf("kept bad title %q", n.Title)
		}
	}
	// Unpruned mixed list: enterableNodes must skip bad siblings, not hard-fail.
	if !enterableNodes(nodes) {
		t.Fatal("enterableNodes should skip bad titles when a complete path remains")
	}
}

func TestPruneMapNodesEmptyWhenNoCompletePath(t *testing.T) {
	nodes := []mapNode{
		{ID: "c1", Kind: "catalog", Title: ""},
		{ID: "h1", Kind: "chapter", ParentID: "c1", Title: "章"},
		{ID: "p1", Kind: "point", ParentID: "h1", Title: "点"},
		{ID: "c2", Kind: "catalog", Title: "目录"},
		{ID: "h2", Kind: "chapter", ParentID: "c2", Title: "章"},
		// no point
	}
	pruned := pruneMapNodes(nodes)
	if len(pruned) != 0 {
		t.Fatalf("pruned len = %d want 0", len(pruned))
	}
	if enterableNodes(pruned) {
		t.Fatal("empty pruned map must not be enterable")
	}
	if enterableNodes(nodes) {
		t.Fatal("nodes without a complete valid path must not be enterable")
	}
}
