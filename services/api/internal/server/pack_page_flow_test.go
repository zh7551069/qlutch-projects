package server

import (
	"context"
	"encoding/json"
	"net/http"
	"strings"
	"testing"

	"github.com/zh7551069/qlutch-projects/services/api/internal/knowledge"
)

func TestPackPageReadsOwnPackAndHidesOthers(t *testing.T) {
	h := newKnowledge(t)
	access, _, userID := h.register(t, "13800081001")
	h.onboard(t, access)
	created := h.createPack(t, access)
	packID := created.Body.Pack_id
	if err := h.know.TestingSeedMap(context.Background(), packID, []knowledge.SeedNode{
		{ID: "cat-1", Kind: "catalog", Title: "量子力学入门", Position: 0},
		{ID: "ch-1", ParentID: "cat-1", Kind: "chapter", Title: "第二章", Position: 1},
		{ID: "pt-master", ParentID: "ch-1", Kind: "point", Title: "波粒二象性", Position: 2, Crystal: "mastered"},
		{ID: "pt-z", ParentID: "ch-1", Kind: "point", Title: "后来的点", Position: 4, Crystal: "unlearned"},
		{ID: "pt-current", ParentID: "ch-1", Kind: "point", Title: "量子叠加", Position: 3, Crystal: "half_cleared", PracticeCardCount: 0},
	}); err != nil {
		t.Fatal(err)
	}

	detail := h.raw(t, http.MethodGet, "/v1/knowledge/packs/"+packID, "", "", access)
	if detail.StatusCode != http.StatusOK {
		t.Fatalf("detail = %d %s", detail.StatusCode, detail.Body)
	}
	var header struct {
		PackID    string `json:"pack_id"`
		Title     string `json:"title"`
		MapReady  bool   `json:"map_ready"`
		OwnedByMe bool   `json:"owned_by_me"`
	}
	if err := json.Unmarshal(detail.Body.Bytes(), &header); err != nil {
		t.Fatal(err)
	}
	if header.PackID != packID || header.Title != "量子力学入门" || !header.MapReady || !header.OwnedByMe {
		t.Fatalf("header = %+v", header)
	}
	if strings.Contains(detail.Body.String(), "他人") {
		t.Fatalf("detail leaked an other-pack state: %s", detail.Body)
	}

	mapped := h.raw(t, http.MethodGet, "/v1/knowledge/packs/"+packID+"/map", "", "", access)
	if mapped.StatusCode != http.StatusOK {
		t.Fatalf("map = %d %s", mapped.StatusCode, mapped.Body)
	}
	var body struct {
		Current *string `json:"current_node_id"`
		Nodes   []struct {
			ID       string `json:"node_id"`
			Kind     string `json:"kind"`
			Crystal  string `json:"crystal_state"`
			Cards    *int   `json:"practice_card_count"`
			Current  *bool  `json:"is_current"`
			Progress *int   `json:"progress_percent"`
			Position int    `json:"position"`
		} `json:"nodes"`
	}
	if err := json.Unmarshal(mapped.Body.Bytes(), &body); err != nil {
		t.Fatal(err)
	}
	if body.Current == nil || *body.Current != "pt-current" {
		t.Fatalf("current = %v", body.Current)
	}
	if len(body.Nodes) != 5 || body.Nodes[0].Position != 0 || body.Nodes[3].ID != "pt-current" || body.Nodes[4].ID != "pt-z" {
		t.Fatalf("order = %+v", body.Nodes)
	}
	var currentCount int
	for _, node := range body.Nodes {
		if node.Progress != nil {
			t.Fatalf("zero-card progress = %+v", node)
		}
		if node.Kind != "point" {
			if node.Crystal != "" || node.Current != nil || node.Cards != nil {
				t.Fatalf("structure node carried point fields: %+v", node)
			}
			continue
		}
		if node.Cards == nil || *node.Cards != 0 || node.Current == nil {
			t.Fatalf("point fields = %+v", node)
		}
		if *node.Current {
			currentCount++
			if node.ID != "pt-current" || node.Crystal != "half_cleared" {
				t.Fatalf("current point = %+v", node)
			}
		}
	}
	if currentCount != 1 {
		t.Fatalf("current flags = %d", currentCount)
	}

	board := h.raw(t, http.MethodGet, "/v1/knowledge/packs/"+packID+"/leaderboard", "", "", access)
	if board.StatusCode != http.StatusOK || strings.Contains(board.Body.String(), "coins") {
		t.Fatalf("board = %d %s", board.StatusCode, board.Body)
	}
	var rank struct {
		Items []struct {
			UserID     string `json:"user_id"`
			Name       string `json:"display_name"`
			Self       bool   `json:"is_self"`
			Rank       int    `json:"rank"`
			Experience int    `json:"experience"`
		} `json:"items"`
	}
	if err := json.Unmarshal(board.Body.Bytes(), &rank); err != nil {
		t.Fatal(err)
	}
	if len(rank.Items) != 1 || rank.Items[0].UserID != userID || !rank.Items[0].Self || rank.Items[0].Rank != 1 || rank.Items[0].Experience != 0 || rank.Items[0].Name != "小明" {
		t.Fatalf("rank = %+v", rank.Items)
	}

	cards := h.raw(t, http.MethodGet, "/v1/knowledge/packs/"+packID+"/practice-cards", "", "", access)
	if cards.StatusCode != http.StatusOK || strings.Contains(cards.Body.String(), "stem") || !strings.Contains(cards.Body.String(), `"items":[]`) {
		t.Fatalf("cards = %d %s", cards.StatusCode, cards.Body)
	}
	badLimit := h.raw(t, http.MethodGet, "/v1/knowledge/packs/"+packID+"/practice-cards?limit=0", "", "", access)
	if badLimit.StatusCode != http.StatusBadRequest || !strings.Contains(badLimit.Body.String(), "VALIDATION_MISSING_FIELD") {
		t.Fatalf("limit = %d %s", badLimit.StatusCode, badLimit.Body)
	}

	other, _, _ := h.register(t, "13800081002")
	hidden := h.raw(t, http.MethodGet, "/v1/knowledge/packs/"+packID, "", "", other)
	if hidden.StatusCode != http.StatusNotFound || !strings.Contains(hidden.Body.String(), "NOT_FOUND") || strings.Contains(hidden.Body.String(), "他人") {
		t.Fatalf("other pack = %d %s", hidden.StatusCode, hidden.Body)
	}
	hiddenMap := h.raw(t, http.MethodGet, "/v1/knowledge/packs/"+packID+"/map", "", "", other)
	if hiddenMap.StatusCode != http.StatusNotFound {
		t.Fatalf("other map = %d %s", hiddenMap.StatusCode, hiddenMap.Body)
	}

	upload := h.upload(t, access, packID, "paste_note", "text/plain", 8, "note.txt")
	if upload.StatusCode != http.StatusOK {
		t.Fatalf("upload = %d", upload.StatusCode)
	}
	h.blobs.Complete(upload.Body.Upload_url, 8)
	listed := h.raw(t, http.MethodGet, "/v1/knowledge/packs/"+packID+"/materials", "", "", access)
	if listed.StatusCode != http.StatusOK || !strings.Contains(listed.Body.String(), upload.Body.Material_id) || strings.Contains(listed.Body.String(), "object_key") {
		t.Fatalf("materials = %d %s", listed.StatusCode, listed.Body)
	}
	read := h.raw(t, http.MethodGet, "/v1/knowledge/materials/"+upload.Body.Material_id+"/read-url", "", "", access)
	if read.StatusCode != http.StatusOK || !strings.Contains(read.Body.String(), `"read_method":"GET"`) || strings.Contains(read.Body.String(), "object_key") {
		t.Fatalf("read = %d %s", read.StatusCode, read.Body)
	}
	otherRead := h.raw(t, http.MethodGet, "/v1/knowledge/materials/"+upload.Body.Material_id+"/read-url", "", "", other)
	if otherRead.StatusCode != http.StatusNotFound {
		t.Fatalf("other read = %d %s", otherRead.StatusCode, otherRead.Body)
	}
}
