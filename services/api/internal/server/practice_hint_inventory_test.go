package server

import (
	"context"
	"encoding/json"
	"fmt"
	"net/http"
	"testing"

	"github.com/zh7551069/qlutch-projects/services/api/internal/knowledge"
)

func TestPracticeHintUsesDailyBeforeInventory(t *testing.T) {
	h := newKnowledge(t)
	access, _, userID := h.register(t, "13800091301")
	h.onboard(t, access)
	packID := h.createPack(t, access).Body.Pack_id
	points := []knowledge.SeedNode{
		{ID: "cat", Kind: "catalog", Title: "提示顺序", Position: 0},
		{ID: "ch", ParentID: "cat", Kind: "chapter", Title: "章", Position: 1},
	}
	for i, title := range []string{"甲", "乙", "丙", "丁", "戊", "己", "庚", "辛"} {
		points = append(points, knowledge.SeedNode{ID: "pt-" + title, ParentID: "ch", Kind: "point", Title: title, Position: i + 2, Crystal: "unlearned"})
	}
	if err := h.know.TestingSeedMap(context.Background(), packID, points); err != nil {
		t.Fatal(err)
	}
	if err := h.know.TestingSetEconomyCoins(context.Background(), userID, 200); err != nil {
		t.Fatal(err)
	}
	buy := h.raw(t, http.MethodPost, "/v1/economy/shop/purchases", `{"sku_id":"hint_5"}`, "hint-order-buy", access)
	if buy.StatusCode != http.StatusOK {
		t.Fatalf("buy hint = %d %s", buy.StatusCode, buy.Body.String())
	}

	gen := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-card-generations", "{}", "hint-order-gen", access)
	if gen.StatusCode != http.StatusAccepted {
		t.Fatalf("gen = %d %s", gen.StatusCode, gen.Body.String())
	}
	waitPracticeGeneration(t, h, access, gen)

	titles := []string{"甲", "乙", "丙", "丁", "戊", "己", "庚", "辛"}
	var (
		sessionID string
		inventory int
		remaining int
		live      practiceSessionSnap
	)

	startAt := func(title, key string) practiceSessionSnap {
		t.Helper()
		st := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+packID+"/practice-sessions", `{"node_id":"pt-`+title+`"}`, key, access)
		if st.StatusCode != http.StatusCreated {
			t.Fatalf("start %s = %d %s", title, st.StatusCode, st.Body.String())
		}
		return decodeSession(t, st.Body.Bytes())
	}

	live = startAt(titles[0], "hint-order-start-0")
	sessionID = live.ID
	inventory = live.HintInventory
	remaining = live.HintRemaining
	if inventory < 5 || remaining != 5 {
		t.Fatalf("open session remaining=%d inventory=%d", remaining, inventory)
	}

	type hintBody struct {
		Remaining int `json:"hint_remaining_today"`
		Inventory int `json:"hint_inventory"`
	}
	useHint := func(sessID, cardID, key string) hintBody {
		t.Helper()
		res := h.raw(t, http.MethodPost, "/v1/knowledge/practice-sessions/"+sessID+"/hints", `{"card_id":"`+cardID+`"}`, key, access)
		if res.StatusCode != http.StatusOK {
			t.Fatalf("hint %s = %d %s", key, res.StatusCode, res.Body.String())
		}
		var body hintBody
		if err := json.Unmarshal(res.Body.Bytes(), &body); err != nil {
			t.Fatal(err)
		}
		return body
	}

	first := useHint(sessionID, live.Cards[0].ID, "hint-order-first")
	if first.Remaining != 4 || first.Inventory != inventory {
		t.Fatalf("first hint should burn daily only: %+v inventoryWant=%d", first, inventory)
	}
	remaining = first.Remaining
	inventory = first.Inventory

	titleIdx := 0
	cardIdx := 1
	for remaining > 0 {
		if cardIdx >= len(live.Cards) {
			finishSession(t, h, access, live)
			titleIdx++
			if titleIdx >= len(titles) {
				t.Fatal("ran out of points while burning daily")
			}
			live = startAt(titles[titleIdx], fmt.Sprintf("hint-order-start-%d", titleIdx))
			sessionID = live.ID
			cardIdx = 0
		}
		body := useHint(sessionID, live.Cards[cardIdx].ID, "hint-order-daily-"+live.Cards[cardIdx].ID)
		if body.Inventory != inventory {
			t.Fatalf("daily burn changed inventory: before=%d after=%d", inventory, body.Inventory)
		}
		remaining = body.Remaining
		cardIdx++
	}

	if cardIdx >= len(live.Cards) {
		finishSession(t, h, access, live)
		titleIdx++
		live = startAt(titles[titleIdx], fmt.Sprintf("hint-order-inv-%d", titleIdx))
		sessionID = live.ID
		cardIdx = 0
		inventory = live.HintInventory
	}
	before := inventory
	inv := useHint(sessionID, live.Cards[cardIdx].ID, "hint-order-inventory")
	if inv.Remaining != 0 {
		t.Fatalf("inventory path must keep daily at 0, got %d", inv.Remaining)
	}
	if inv.Inventory != before-1 {
		t.Fatalf("inventory should drop 1: before=%d after=%d", before, inv.Inventory)
	}
}
