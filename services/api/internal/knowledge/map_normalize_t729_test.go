package knowledge

import (
	"testing"

	"github.com/zh7551069/qlutch-projects/services/airuntime"
)

func TestNormalizeMergedMapDedupesAndFoldsLabels(t *testing.T) {
	tree := airuntime.MapTree{Catalogs: []airuntime.Catalog{
		{Title: "Agent", Chapters: []airuntime.Chapter{{
			Title: "架构模块",
			Points: []airuntime.Point{
				{Title: "Agent 架构模块"},
				{Title: "LLM"},
				{Title: "DB"},
				{Title: "Agent 架构模块"},
			},
		}}},
		{Title: "Agent", Chapters: []airuntime.Chapter{{
			Title:  "架构模块",
			Points: []airuntime.Point{{Title: "OSS"}, {Title: "redis"}},
		}}},
	}}
	out := normalizeMergedMap(tree)
	if len(out.Catalogs) != 1 || len(out.Catalogs[0].Chapters) != 1 {
		t.Fatalf("tree = %+v", out)
	}
	points := out.Catalogs[0].Chapters[0].Points
	if len(points) != 1 || points[0].Title != "Agent 架构模块" {
		t.Fatalf("points = %+v", points)
	}
}

func TestPracticeProgressMessageIncludesFailed(t *testing.T) {
	if got := practiceProgressMessage(12, 0, "题干"); got != "cards=12|latest=题干" {
		t.Fatalf("got %q", got)
	}
	if got := practiceProgressMessage(12, 2, "题干"); got != "cards=12|failed=2|latest=题干" {
		t.Fatalf("got %q", got)
	}
}

func TestNormalizePracticeStem(t *testing.T) {
	if normalizePracticeStem("  A  B ") != "a b" {
		t.Fatal(normalizePracticeStem("  A  B "))
	}
}
