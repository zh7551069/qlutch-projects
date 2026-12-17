package knowledge

import (
	"testing"

	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

func TestSessionViewIncludesCorrectIDsBeforePass(t *testing.T) {
	s := &Service{}
	card := buildPracticeCard("pack", "node", "标题", "标题", 1, "single_choice")
	if len(card.CorrectIDs) == 0 {
		t.Fatal("fixture card missing correct ids")
	}
	session := &practiceSession{
		ID: "sess", PackID: "pack", NodeID: "node", Status: "active",
		Cards: []practiceCard{card},
	}
	session.ensureRuntime()
	view, err := s.sessionViewWithQuota(identity.AccountSnapshot{}, session, practiceQuota{})
	if err != nil {
		t.Fatalf("sessionViewWithQuota: %v", err)
	}
	if len(view.Cards) != 1 {
		t.Fatalf("cards=%d", len(view.Cards))
	}
	out := view.Cards[0]
	if out.Passed {
		t.Fatal("unanswered card should not be passed")
	}
	if len(out.CorrectIDs) == 0 {
		t.Fatal("unanswered card missing correct_option_ids")
	}
	if len(out.CorrectIDs) != len(card.CorrectIDs) {
		t.Fatalf("correct ids=%v want %v", out.CorrectIDs, card.CorrectIDs)
	}
}
