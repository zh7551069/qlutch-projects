package knowledge

import (
	"context"
	"encoding/json"
	"fmt"
	"testing"
)

func TestPracticeCardListCursorReturnsLaterPages(t *testing.T) {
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
	for i := 0; i < 55; i++ {
		cards = append(cards, practiceCard{
			ID:       fmt.Sprintf("card_%03d", i),
			PackID:   packID,
			NodeID:   "pt",
			Position: i,
			Type:     "single_choice",
			Stem:     fmt.Sprintf("stem %d", i),
			Title:    fmt.Sprintf("title %d", i),
		})
	}
	if err := know.store.SavePracticeGen(ctx, practiceGenJob{ID: "pgn_cursor", PackID: packID, UserID: userID, Status: "succeeded"}, cards, nil); err != nil {
		t.Fatal(err)
	}

	type page struct {
		Items []struct {
			CardID string `json:"card_id"`
		} `json:"items"`
		Total      int    `json:"total"`
		NextCursor string `json:"next_cursor"`
		HasMore    bool   `json:"has_more"`
	}
	read := func(cursor string) (Result, page) {
		res := know.PackPracticeCards(ctx, token, packID, 50, cursor, "")
		var p page
		if res.Err == nil {
			if err := json.Unmarshal(res.Body, &p); err != nil {
				t.Fatal(err)
			}
		}
		return res, p
	}

	res, first := read("")
	if res.Err != nil {
		t.Fatalf("first page err = %+v", res.Err)
	}
	if len(first.Items) != 50 || first.Total != 55 || !first.HasMore || first.NextCursor != "card_049" {
		t.Fatalf("first page = items %d total %d more %v next %q", len(first.Items), first.Total, first.HasMore, first.NextCursor)
	}
	if first.Items[0].CardID != "card_000" || first.Items[49].CardID != "card_049" {
		t.Fatalf("first page order = %s .. %s", first.Items[0].CardID, first.Items[49].CardID)
	}

	res, second := read(first.NextCursor)
	if res.Err != nil {
		t.Fatalf("second page err = %+v", res.Err)
	}
	if len(second.Items) != 5 || second.Total != 55 || second.HasMore || second.NextCursor != "" {
		t.Fatalf("second page = items %d total %d more %v next %q", len(second.Items), second.Total, second.HasMore, second.NextCursor)
	}
	if second.Items[0].CardID != "card_050" || second.Items[4].CardID != "card_054" {
		t.Fatalf("second page order = %s .. %s", second.Items[0].CardID, second.Items[4].CardID)
	}

	res, _ = read("card_missing")
	if res.Err == nil || res.Err.Code != "VALIDATION_MISSING_FIELD" {
		t.Fatalf("unknown cursor err = %+v", res.Err)
	}
}
