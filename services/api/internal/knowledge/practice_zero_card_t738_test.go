package knowledge

import (
	"testing"

	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

func TestDedupePracticeCardsAcrossPointsKeepOne(t *testing.T) {
	seen := map[string]bool{"shared stem": true}
	cards := []practiceCard{
		{ID: "1", Stem: "Shared Stem"},
		{ID: "2", Stem: "Shared Stem"},
	}
	kept, discards := dedupePracticeCardsAcrossPoints(cards, seen)
	if len(kept) != 1 || kept[0].ID != "1" {
		t.Fatalf("kept=%+v", kept)
	}
	if len(discards) != 1 || discards[0].Reason != "cross_point_dup" {
		t.Fatalf("discards=%+v", discards)
	}
}

func TestDedupePracticeCardsAcrossPointsKeepsUnique(t *testing.T) {
	seen := map[string]bool{"old": true}
	cards := []practiceCard{{ID: "1", Stem: "Brand new stem"}}
	kept, discards := dedupePracticeCardsAcrossPoints(cards, seen)
	if len(kept) != 1 || len(discards) != 0 {
		t.Fatalf("kept=%v discards=%v", kept, discards)
	}
	if !seen["brand new stem"] {
		t.Fatal("missing stem in seen")
	}
}

func TestGeneratePracticeCardsSkipsFilenameWithoutModel(t *testing.T) {
	ident, err := identity.New(identity.Options{})
	if err != nil {
		t.Fatal(err)
	}
	know, err := New(Options{Identity: ident})
	if err != nil {
		t.Fatal(err)
	}
	batch, err := know.generatePracticeCards(nil, "pack", mapNode{ID: "pt", Title: "readme.md", Kind: "point"}, "job", "", 0, nil)
	if err != nil {
		t.Fatal(err)
	}
	if batch.ClassKind != "skip_filename" || len(batch.Cards) != 0 || batch.SkipReason == "" {
		t.Fatalf("batch=%+v", batch)
	}
}
