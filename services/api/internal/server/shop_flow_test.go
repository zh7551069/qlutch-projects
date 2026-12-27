package server

import (
	"encoding/json"
	"net/http"
	"testing"
)

type shopResp struct {
	Coins             int              `json:"coins"`
	ChestCount        int              `json:"chest_count"`
	ChestPrice        int              `json:"chest_price"`
	DarkModePrice     int              `json:"dark_mode_price"`
	DarkModePurchased bool             `json:"dark_mode_purchased"`
	DarkModeEnabled   bool             `json:"dark_mode_enabled"`
	ClaimedCoins      int              `json:"claimed_coins"`
	SKUs              []map[string]any `json:"skus"`
	Quests            []struct {
		ID       string `json:"quest_id"`
		Status   string `json:"status"`
		Progress int    `json:"progress"`
		Reward   int    `json:"reward_coins"`
	} `json:"quests"`
	Prize *struct {
		Kind     string `json:"kind"`
		Item     string `json:"item"`
		Quantity int    `json:"quantity"`
	} `json:"prize"`
}

func decodeShop(t *testing.T, body []byte) shopResp {
	t.Helper()
	var out shopResp
	if err := json.Unmarshal(body, &out); err != nil {
		t.Fatalf("decode shop: %v %s", err, body)
	}
	return out
}

func questStatus(s shopResp, id string) (string, int) {
	for _, q := range s.Quests {
		if q.ID == id {
			return q.Status, q.Progress
		}
	}
	return "", -1
}

func TestShopReadPurchaseAndFailures(t *testing.T) {
	h := newKnowledge(t)
	access, _, userID := h.register(t, "13800091201")

	if res := h.raw(t, http.MethodGet, "/v1/economy/shop", "", "", ""); res.StatusCode != http.StatusUnauthorized {
		t.Fatalf("shop without login = %d", res.StatusCode)
	}
	res := h.raw(t, http.MethodGet, "/v1/economy/shop", "", "", access)
	if res.StatusCode != http.StatusOK {
		t.Fatalf("shop = %d %s", res.StatusCode, res.Body.String())
	}
	shop := decodeShop(t, res.Body.Bytes())
	if shop.ChestPrice != 1000 || shop.DarkModePrice != 75 || shop.ChestCount != 0 || shop.DarkModePurchased {
		t.Fatalf("defaults %+v", shop)
	}
	prices := map[string]float64{}
	for _, sku := range shop.SKUs {
		if p, ok := sku["price"].(float64); ok {
			prices[sku["sku_id"].(string)] = p
		}
	}
	want := map[string]float64{"hint_5": 75, "hint_10": 125, "blue_heart_5": 1000, "blue_heart_10": 1800, "freeze_1": 200, "freeze_5": 800, "repair_1": 300, "repair_5": 1000, "egg_common_1": 1500, "egg_rare_1": 10000, "essence_common_10": 50, "essence_common_30": 125, "essence_rare_10": 100, "essence_rare_30": 250, "essence_legendary_10": 400, "essence_legendary_30": 1000, "monster_slot_1": 500}
	for id, p := range want {
		if prices[id] != p {
			t.Fatalf("price %s = %v want %v", id, prices[id], p)
		}
	}
	if status, _ := questStatus(shop, "live_win"); status != "incomplete" {
		t.Fatalf("live quest must stay incomplete, got %s", status)
	}

	if err := h.know.TestingSetEconomyCoins(t.Context(), userID, 100); err != nil {
		t.Fatal(err)
	}
	buy := h.raw(t, http.MethodPost, "/v1/economy/shop/purchases", `{"sku_id":"hint_5"}`, "k-hint", access)
	if buy.StatusCode != http.StatusOK {
		t.Fatalf("buy hint = %d %s", buy.StatusCode, buy.Body.String())
	}
	shop = decodeShop(t, buy.Body.Bytes())
	if shop.Coins != 25 {
		t.Fatalf("coins after hint = %d", shop.Coins)
	}
	again := h.raw(t, http.MethodPost, "/v1/economy/shop/purchases", `{"sku_id":"hint_5"}`, "k-hint", access)
	if again.StatusCode != http.StatusOK || decodeShop(t, again.Body.Bytes()).Coins != 25 {
		t.Fatalf("idempotent replay charged again: %d %s", again.StatusCode, again.Body.String())
	}
	wallet := h.raw(t, http.MethodGet, "/v1/economy/wallet", "", "", access)
	var w struct {
		Hints int `json:"hint_inventory"`
		Coins int `json:"coins"`
	}
	_ = json.Unmarshal(wallet.Body.Bytes(), &w)
	if w.Hints < 5 || w.Coins != 25 {
		t.Fatalf("wallet after purchase %+v", w)
	}
	poor := h.raw(t, http.MethodPost, "/v1/economy/shop/purchases", `{"sku_id":"blue_heart_5"}`, "k-poor", access)
	if poor.StatusCode != http.StatusConflict {
		t.Fatalf("insufficient purchase = %d %s", poor.StatusCode, poor.Body.String())
	}
	after := decodeShop(t, h.raw(t, http.MethodGet, "/v1/economy/shop", "", "", access).Body.Bytes())
	if after.Coins != 25 {
		t.Fatalf("failed purchase changed coins %d", after.Coins)
	}
	stub := h.raw(t, http.MethodPost, "/v1/economy/shop/hint-packs", "{}", "k-stub", access)
	if stub.StatusCode == http.StatusOK {
		t.Fatalf("stub must not succeed")
	}
}

func TestShopChestDarkModeAndQuests(t *testing.T) {
	h := newKnowledge(t)
	access, _, userID := h.register(t, "13800091202")
	if err := h.know.TestingSetEconomyCoins(t.Context(), userID, 5000); err != nil {
		t.Fatal(err)
	}
	open := h.raw(t, http.MethodPost, "/v1/economy/shop/chests/open", "{}", "o-none", access)
	if open.StatusCode != http.StatusConflict {
		t.Fatalf("open without chest = %d", open.StatusCode)
	}
	buy := h.raw(t, http.MethodPost, "/v1/economy/shop/chests/purchases", "{}", "c-1", access)
	if buy.StatusCode != http.StatusOK {
		t.Fatalf("buy chest = %d %s", buy.StatusCode, buy.Body.String())
	}
	shop := decodeShop(t, buy.Body.Bytes())
	if shop.ChestCount != 1 || shop.Coins != 4000 {
		t.Fatalf("after chest purchase %+v", shop)
	}
	opened := h.raw(t, http.MethodPost, "/v1/economy/shop/chests/open", "{}", "o-1", access)
	if opened.StatusCode != http.StatusOK {
		t.Fatalf("open chest = %d %s", opened.StatusCode, opened.Body.String())
	}
	shop = decodeShop(t, opened.Body.Bytes())
	if shop.ChestCount != 0 || shop.Prize == nil || shop.Prize.Quantity <= 0 {
		t.Fatalf("opened %+v prize %+v", shop, shop.Prize)
	}
	coinsAfter := shop.Coins
	replay := decodeShop(t, h.raw(t, http.MethodPost, "/v1/economy/shop/chests/open", "{}", "o-1", access).Body.Bytes())
	if replay.Coins != coinsAfter || replay.ChestCount != 0 {
		t.Fatalf("replayed open changed state %+v", replay)
	}
	if second := h.raw(t, http.MethodPost, "/v1/economy/shop/chests/open", "{}", "o-2", access); second.StatusCode != http.StatusConflict {
		t.Fatalf("second open = %d", second.StatusCode)
	}

	locked := h.raw(t, http.MethodPut, "/v1/economy/shop/dark-mode", `{"enabled":true}`, "", access)
	if locked.StatusCode != http.StatusConflict {
		t.Fatalf("dark mode before purchase = %d", locked.StatusCode)
	}
	dm := h.raw(t, http.MethodPost, "/v1/economy/shop/dark-mode/purchase", "{}", "d-1", access)
	shop = decodeShop(t, dm.Body.Bytes())
	if dm.StatusCode != http.StatusOK || !shop.DarkModePurchased || shop.Coins != coinsAfter-75 {
		t.Fatalf("dark purchase %d %+v", dm.StatusCode, shop)
	}
	dm2 := decodeShop(t, h.raw(t, http.MethodPost, "/v1/economy/shop/dark-mode/purchase", "{}", "d-2", access).Body.Bytes())
	if dm2.Coins != shop.Coins {
		t.Fatalf("dark mode charged twice %d -> %d", shop.Coins, dm2.Coins)
	}
	on := decodeShop(t, h.raw(t, http.MethodPut, "/v1/economy/shop/dark-mode", `{"enabled":true}`, "", access).Body.Bytes())
	if !on.DarkModeEnabled {
		t.Fatalf("enable %+v", on)
	}
	off := decodeShop(t, h.raw(t, http.MethodPut, "/v1/economy/shop/dark-mode", `{"enabled":false}`, "", access).Body.Bytes())
	if off.DarkModeEnabled {
		t.Fatalf("disable %+v", off)
	}

	for _, p := range []string{"fo-a", "fo-b", "fo-a"} {
		if r := h.raw(t, http.MethodPost, "/v1/economy/shop/quests/follows", `{"person_id":"`+p+`"}`, "", access); r.StatusCode != http.StatusOK {
			t.Fatalf("follow %s = %d %s", p, r.StatusCode, r.Body.String())
		}
	}
	shop = decodeShop(t, h.raw(t, http.MethodGet, "/v1/economy/shop", "", "", access).Body.Bytes())
	if status, progress := questStatus(shop, "follow_3"); status != "incomplete" || progress != 2 {
		t.Fatalf("follow progress %s %d", status, progress)
	}
	h.raw(t, http.MethodPost, "/v1/economy/shop/quests/follows", `{"person_id":"fo-c"}`, "", access)
	shop = decodeShop(t, h.raw(t, http.MethodGet, "/v1/economy/shop", "", "", access).Body.Bytes())
	if status, _ := questStatus(shop, "follow_3"); status != "claimable" {
		t.Fatalf("follow after 3 = %s", status)
	}
	before := shop.Coins
	claim := decodeShop(t, h.raw(t, http.MethodPost, "/v1/economy/shop/quests/follow_3/claim", "{}", "", access).Body.Bytes())
	if claim.ClaimedCoins != 100 || claim.Coins != before+100 {
		t.Fatalf("claim %+v", claim)
	}
	if status, _ := questStatus(claim, "follow_3"); status != "claimed" {
		t.Fatalf("claimed status %s", status)
	}
	dup := decodeShop(t, h.raw(t, http.MethodPost, "/v1/economy/shop/quests/follow_3/claim", "{}", "", access).Body.Bytes())
	if dup.ClaimedCoins != 0 || dup.Coins != claim.Coins {
		t.Fatalf("duplicate claim %+v", dup)
	}
	all := decodeShop(t, h.raw(t, http.MethodPost, "/v1/economy/shop/quests/claim-all", "{}", "", access).Body.Bytes())
	if all.Coins != claim.Coins {
		t.Fatalf("claim all repeated %+v", all)
	}
	live := h.raw(t, http.MethodPost, "/v1/economy/shop/quests/live_win/claim", "{}", "", access)
	liveShop := decodeShop(t, live.Body.Bytes())
	if liveShop.ClaimedCoins != 0 {
		t.Fatalf("live quest claimed %+v", liveShop)
	}
}

func TestShopMultiPackShareRecordsEveryPack(t *testing.T) {
	h := newKnowledge(t)
	access, _, userID := h.register(t, "13800091203")
	h.onboard(t, access)
	a, err := h.know.CreateOwnedPack(t.Context(), userID)
	if err != nil {
		t.Fatal(err)
	}
	b, err := h.know.CreateOwnedPack(t.Context(), userID)
	if err != nil {
		t.Fatal(err)
	}
	bad := h.raw(t, http.MethodPost, "/v1/knowledge/pack-shares", `{"pack_ids":["`+a+`","missing"],"permission":"view"}`, "s-bad", access)
	if bad.StatusCode < 400 {
		t.Fatalf("partial share accepted %d %s", bad.StatusCode, bad.Body.String())
	}
	ok := h.raw(t, http.MethodPost, "/v1/knowledge/pack-shares", `{"pack_ids":["`+a+`","`+b+`"],"permission":"edit"}`, "s-ok", access)
	if ok.StatusCode != http.StatusCreated {
		t.Fatalf("multi share = %d %s", ok.StatusCode, ok.Body.String())
	}
	var body struct {
		Shares []struct {
			PackID string `json:"pack_id"`
		} `json:"shares"`
	}
	_ = json.Unmarshal(ok.Body.Bytes(), &body)
	if len(body.Shares) != 2 {
		t.Fatalf("shares %+v", body)
	}
	shop := decodeShop(t, h.raw(t, http.MethodGet, "/v1/economy/shop", "", "", access).Body.Bytes())
	if _, progress := questStatus(shop, "share_deck"); progress != 1 {
		t.Fatalf("share progress %d", progress)
	}
	single := h.raw(t, http.MethodPost, "/v1/knowledge/packs/"+a+"/shares", `{"permission":"view"}`, "s-one", access)
	if single.StatusCode != http.StatusCreated {
		t.Fatalf("single share = %d %s", single.StatusCode, single.Body.String())
	}
	shop = decodeShop(t, h.raw(t, http.MethodGet, "/v1/economy/shop", "", "", access).Body.Bytes())
	if _, progress := questStatus(shop, "share_deck"); progress != 2 {
		t.Fatalf("share progress after single %d", progress)
	}
}
