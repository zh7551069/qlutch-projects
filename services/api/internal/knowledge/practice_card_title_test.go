package knowledge

import (
	"context"
	"encoding/json"
	"fmt"
	"testing"
)

func TestPracticeCardListTitleIsStem(t *testing.T) {
	ctx := context.Background()
	ident, token, userID := loginCourseTestUser(t)
	know, err := New(Options{Identity: ident})
	if err != nil {
		t.Fatal(err)
	}
	packID, err := know.CreateOwnedPack(ctx, userID)
	if err != nil {
		t.Fatal(err)
	}
	cards := make([]practiceCard, 0, 55)
	stems := map[string]string{}
	for i := 0; i < 55; i++ {
		id := fmt.Sprintf("card_%03d", i)
		stem := fmt.Sprintf("题干 %d", i)
		stems[id] = stem
		cards = append(cards, practiceCard{
			ID:       id,
			PackID:   packID,
			NodeID:   "pt",
			Position: i,
			Type:     "single_choice",
			Stem:     stem,
			Title:    "考点",
		})
	}
	if err := know.store.SavePracticeGen(ctx, practiceGenJob{ID: "pgn_title", PackID: packID, UserID: userID, Status: "succeeded"}, cards, nil); err != nil {
		t.Fatal(err)
	}

	type page struct {
		Items []struct {
			CardID string `json:"card_id"`
			Title  string `json:"title"`
		} `json:"items"`
		NextCursor string `json:"next_cursor"`
		HasMore    bool   `json:"has_more"`
	}
	read := func(cursor string) page {
		res := know.PackPracticeCards(ctx, token, packID, 50, cursor, "")
		if res.Err != nil {
			t.Fatalf("list err = %+v", res.Err)
		}
		var p page
		if err := json.Unmarshal(res.Body, &p); err != nil {
			t.Fatal(err)
		}
		return p
	}
	check := func(label string, p page) {
		for _, item := range p.Items {
			if item.Title != stems[item.CardID] {
				t.Fatalf("%s %s title = %q, want stem %q", label, item.CardID, item.Title, stems[item.CardID])
			}
		}
	}

	first := read("")
	if len(first.Items) != 50 || !first.HasMore || first.NextCursor == "" {
		t.Fatalf("first page = items %d more %v next %q", len(first.Items), first.HasMore, first.NextCursor)
	}
	check("first page", first)

	second := read(first.NextCursor)
	if len(second.Items) != 5 || second.HasMore {
		t.Fatalf("second page = items %d more %v", len(second.Items), second.HasMore)
	}
	check("second page", second)

	edited := "修改后的题干"
	body, err := json.Marshal(map[string]any{
		"card_type":          "single_choice",
		"stem":               edited,
		"options":            []map[string]string{{"option_id": "a", "text": "A"}, {"option_id": "b", "text": "B"}},
		"correct_option_ids": []string{"a"},
	})
	if err != nil {
		t.Fatal(err)
	}
	saved := know.SavePracticeCard(ctx, token, packID, "card_052", body)
	if saved.Err != nil {
		t.Fatalf("edit err = %+v", saved.Err)
	}
	stems["card_052"] = edited

	first = read("")
	check("first page after edit", first)
	second = read(first.NextCursor)
	check("second page after edit", second)
	found := false
	for _, item := range second.Items {
		if item.CardID == "card_052" {
			found = true
			if item.Title != edited {
				t.Fatalf("edited title = %q, want %q", item.Title, edited)
			}
		}
	}
	if !found {
		t.Fatal("edited card missing from later page")
	}
}
