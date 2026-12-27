package knowledge

import (
	"context"
	"crypto/rand"
	"encoding/json"
	"math/big"
	"net/http"
	"os"
	"strings"

	"github.com/zh7551069/qlutch-projects/services/api/internal/identity"
)

// 商城（本切片新增）。价格默认用确认标价，可用 QLUTCH_SHOP_CONFIG 覆盖（后台配置）。

type shopSKU struct {
	SKUID    string `json:"sku_id"`
	Product  string `json:"product"`
	Quantity int    `json:"quantity"`
	Price    *int   `json:"price"`
	Listed   bool   `json:"listed"`
}

type shopChest struct {
	ID        string `json:"id"`
	PrizeKind string `json:"prize_kind"`
	PrizeItem string `json:"prize_item,omitempty"`
	PrizeQty  int    `json:"prize_qty"`
	Opened    bool   `json:"opened,omitempty"`
}

type shopQuestState struct {
	Claimed bool `json:"claimed,omitempty"`
}

type shopQuestDef struct {
	ID     string
	Title  string
	Reward int
	Target int
	Action string
}

func shopInt(v int) *int { return &v }

func defaultShopSKUs() []shopSKU {
	return []shopSKU{
		{SKUID: "hint_5", Product: "hint", Quantity: 5, Price: shopInt(75), Listed: true},
		{SKUID: "hint_10", Product: "hint", Quantity: 10, Price: shopInt(125), Listed: true},
		{SKUID: "blue_heart_5", Product: "blue_heart", Quantity: 5, Price: shopInt(1000), Listed: true},
		{SKUID: "blue_heart_10", Product: "blue_heart", Quantity: 10, Price: shopInt(1800), Listed: true},
		{SKUID: "freeze_1", Product: "freeze", Quantity: 1, Price: shopInt(200), Listed: true},
		{SKUID: "freeze_5", Product: "freeze", Quantity: 5, Price: shopInt(800), Listed: true},
		{SKUID: "repair_1", Product: "repair", Quantity: 1, Price: shopInt(300), Listed: true},
		{SKUID: "repair_5", Product: "repair", Quantity: 5, Price: shopInt(1000), Listed: true},
		{SKUID: "egg_common_1", Product: "egg_common", Quantity: 1, Price: shopInt(1500), Listed: true},
		{SKUID: "egg_rare_1", Product: "egg_rare", Quantity: 1, Price: shopInt(10000), Listed: true},
		{SKUID: "essence_common_10", Product: "essence_common", Quantity: 10, Price: shopInt(50), Listed: true},
		{SKUID: "essence_common_30", Product: "essence_common", Quantity: 30, Price: shopInt(125), Listed: true},
		{SKUID: "essence_rare_10", Product: "essence_rare", Quantity: 10, Price: shopInt(100), Listed: true},
		{SKUID: "essence_rare_30", Product: "essence_rare", Quantity: 30, Price: shopInt(250), Listed: true},
		{SKUID: "essence_legendary_10", Product: "essence_legendary", Quantity: 10, Price: shopInt(400), Listed: true},
		{SKUID: "essence_legendary_30", Product: "essence_legendary", Quantity: 30, Price: shopInt(1000), Listed: true},
		// 传说精华 ×75 只出现在金币不足弹层，确认口径没有给价格，不补价格。
		{SKUID: "essence_legendary_75", Product: "essence_legendary", Quantity: 75, Price: nil, Listed: false},
		{SKUID: "monster_slot_1", Product: "monster_slot", Quantity: 1, Price: shopInt(500), Listed: true},
	}
}

type shopConfig struct {
	SKUs          []shopSKU
	ChestPrice    int
	DarkModePrice int
	Quests        []shopQuestDef
	CoinPrize     int
}

type shopConfigJSON struct {
	Prices        map[string]int  `json:"prices"`
	Listed        map[string]bool `json:"listed"`
	ChestPrice    *int            `json:"chest_price"`
	DarkModePrice *int            `json:"dark_mode_price"`
	QuestRewards  map[string]int  `json:"quest_rewards"`
	CoinPrize     *int            `json:"chest_coin_prize"`
}

func defaultShopQuests() []shopQuestDef {
	return []shopQuestDef{
		{ID: "streak_5", Title: "连续学习 5 天", Reward: 400, Target: 5, Action: "study_today"},
		{ID: "live_win", Title: "赢得一场直播对局", Reward: 150, Target: 1, Action: "live"},
		{ID: "follow_3", Title: "关注 3 位好友", Reward: 100, Target: 3, Action: "find_friends"},
		// 下面三张任务卡没有画在分层稿上。标题、奖励和目标取 Gizmo 参考截图 daily-request-02、03、04。按钮文字不是标题。中文标题没有确认来源，不翻译。
		{ID: "share_deck", Title: "Share decks with 3 people", Reward: 50, Target: 3, Action: "share_deck"},
		{ID: "quiz_10", Title: "Answer 10 questions", Reward: 50, Target: 10, Action: "start_quiz"},
		{ID: "study_today", Title: "Get a 10-day streak", Reward: 800, Target: 10, Action: "study_today"},
	}
}

func loadShopConfig() shopConfig {
	cfg := shopConfig{SKUs: defaultShopSKUs(), ChestPrice: 1000, DarkModePrice: 75, Quests: defaultShopQuests(), CoinPrize: 47}
	raw := strings.TrimSpace(os.Getenv("QLUTCH_SHOP_CONFIG"))
	if raw == "" {
		return cfg
	}
	var over shopConfigJSON
	if err := json.Unmarshal([]byte(raw), &over); err != nil {
		return cfg
	}
	for i := range cfg.SKUs {
		if p, ok := over.Prices[cfg.SKUs[i].SKUID]; ok && p >= 0 {
			cfg.SKUs[i].Price = shopInt(p)
		}
		if l, ok := over.Listed[cfg.SKUs[i].SKUID]; ok {
			cfg.SKUs[i].Listed = l
		}
	}
	if over.ChestPrice != nil && *over.ChestPrice >= 0 {
		cfg.ChestPrice = *over.ChestPrice
	}
	if over.DarkModePrice != nil && *over.DarkModePrice >= 0 {
		cfg.DarkModePrice = *over.DarkModePrice
	}
	if over.CoinPrize != nil && *over.CoinPrize >= 0 {
		cfg.CoinPrize = *over.CoinPrize
	}
	for i := range cfg.Quests {
		if r, ok := over.QuestRewards[cfg.Quests[i].ID]; ok && r >= 0 {
			cfg.Quests[i].Reward = r
		}
	}
	return cfg
}

func shopResetDay(wallet *economyWallet, day string) {
	if wallet.ShopQuestDay == day {
		return
	}
	wallet.ShopQuestDay = day
	wallet.ShopQuests = map[string]shopQuestState{}
	wallet.ShopFollows = nil
	wallet.ShopShares = 0
}

func shopQuestProgress(wallet *economyWallet, def shopQuestDef, day string) int {
	switch def.ID {
	case "streak_5":
		return displayStreakCount(wallet)
	case "study_today":
		// 10 天连胜卡的进度是连胜天数，不是今天是否已学习。超过目标时由调用方截到目标。
		return displayStreakCount(wallet)
	case "live_win":
		// 直播对局没有对局和胜负记录，保持未完成。
		return 0
	case "follow_3":
		return len(wallet.ShopFollows)
	case "share_deck":
		return wallet.ShopShares
	case "quiz_10":
		if wallet.QuestionsDay == day {
			return wallet.QuestionsToday
		}
		return 0
	}
	return 0
}

func (s *Service) shopQuests(wallet *economyWallet, cfg shopConfig, day string) []map[string]any {
	out := make([]map[string]any, 0, len(cfg.Quests))
	for _, def := range cfg.Quests {
		progress := shopQuestProgress(wallet, def, day)
		if progress > def.Target {
			progress = def.Target
		}
		state := wallet.ShopQuests[def.ID]
		status := "incomplete"
		if state.Claimed {
			status = "claimed"
		} else if progress >= def.Target {
			status = "claimable"
		}
		out = append(out, map[string]any{
			"quest_id":     def.ID,
			"title":        def.Title,
			"progress":     progress,
			"target":       def.Target,
			"reward_coins": def.Reward,
			"status":       status,
			"action":       def.Action,
		})
	}
	return out
}

func shopUnopened(wallet *economyWallet) int {
	n := 0
	for _, c := range wallet.ShopChests {
		if !c.Opened {
			n++
		}
	}
	return n
}

func (s *Service) shopView(wallet *economyWallet, cfg shopConfig, day string) map[string]any {
	skus := make([]shopSKU, 0, len(cfg.SKUs))
	skus = append(skus, cfg.SKUs...)
	return map[string]any{
		"coins":               wallet.Coins,
		"quests":              s.shopQuests(wallet, cfg, day),
		"chest_count":         shopUnopened(wallet),
		"chest_price":         cfg.ChestPrice,
		"skus":                skus,
		"dark_mode_price":     cfg.DarkModePrice,
		"dark_mode_purchased": wallet.DarkModePurchased,
		"dark_mode_enabled":   wallet.DarkModePurchased && wallet.DarkModeEnabled,
	}
}

func (s *Service) shopAccount(ctx context.Context, token string) (identity.AccountSnapshot, *economyWallet, string, *Error) {
	account, authErr := s.identity.AccountFromAccess(ctx, token)
	if authErr != nil {
		return account, nil, "", fromIdentity(authErr)
	}
	day := s.practiceDay()
	wallet, err := s.loadWallet(ctx, account.UserID, day, account)
	if err != nil {
		return account, nil, "", codeErr("INTERNAL")
	}
	shopResetDay(wallet, day)
	return account, wallet, day, nil
}

// GetShop serves GET /v1/economy/shop.
func (s *Service) GetShop(ctx context.Context, token string) Result {
	s.mu.Lock()
	defer s.mu.Unlock()
	_, wallet, day, err := s.shopAccount(ctx, token)
	if err != nil {
		return Result{Err: err}
	}
	if saveErr := s.store.SaveEconomyWallet(ctx, *wallet); saveErr != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.marshal(http.StatusOK, s.shopView(wallet, loadShopConfig(), day))
}

func shopBody(raw []byte, dest any) *Error {
	if len(strings.TrimSpace(string(raw))) == 0 {
		return nil
	}
	if err := json.Unmarshal(raw, dest); err != nil {
		return codeErr("VALIDATION_MISSING_FIELD")
	}
	return nil
}

func grantShopItem(wallet *economyWallet, product string, qty int) {
	if qty <= 0 {
		return
	}
	switch product {
	case "hint":
		wallet.HintInventory += qty
	case "blue_heart":
		wallet.BlueHearts += qty
	case "freeze":
		wallet.FreezeInventory += qty
	case "repair":
		wallet.RepairInventory += qty
	case "egg_common":
		wallet.ShopEggCommon += qty
	case "egg_rare":
		wallet.ShopEggRare += qty
	case "essence_common":
		wallet.EssenceCommon += qty
	case "essence_rare":
		wallet.EssenceRare += qty
	case "essence_legendary":
		wallet.EssenceLegendary += qty
	case "monster_slot":
		if wallet.EquipSlots <= 0 {
			wallet.EquipSlots = defaultEquipSlots
		}
		wallet.EquipSlots += qty
	}
}

func shopReplay(wallet *economyWallet, scope, key string) (json.RawMessage, bool) {
	if key == "" || wallet.ShopIdem == nil {
		return nil, false
	}
	raw, ok := wallet.ShopIdem[scope+":"+key]
	return raw, ok
}

func shopRemember(wallet *economyWallet, scope, key string, body map[string]any) {
	if key == "" {
		return
	}
	if wallet.ShopIdem == nil {
		wallet.ShopIdem = map[string]json.RawMessage{}
	}
	raw, err := json.Marshal(body)
	if err != nil {
		return
	}
	wallet.ShopIdem[scope+":"+key] = raw
	if len(wallet.ShopIdem) > 60 {
		for k := range wallet.ShopIdem {
			if k != scope+":"+key {
				delete(wallet.ShopIdem, k)
				break
			}
		}
	}
}

func shopDedupe(key string) string {
	if key != "" {
		return key
	}
	return newID("shop_")
}

// PurchaseShopSKU serves POST /v1/economy/shop/purchases.
func (s *Service) PurchaseShopSKU(ctx context.Context, token, key string, raw []byte) Result {
	var body struct {
		SKUID string `json:"sku_id"`
	}
	if err := shopBody(raw, &body); err != nil {
		return Result{Err: err}
	}
	if strings.TrimSpace(body.SKUID) == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	_, wallet, day, aerr := s.shopAccount(ctx, token)
	if aerr != nil {
		return Result{Err: aerr}
	}
	if prev, ok := shopReplay(wallet, "purchase", key); ok {
		return Result{Status: http.StatusOK, Body: prev}
	}
	cfg := loadShopConfig()
	var sku *shopSKU
	for i := range cfg.SKUs {
		if cfg.SKUs[i].SKUID == body.SKUID {
			sku = &cfg.SKUs[i]
		}
	}
	if sku == nil || !sku.Listed || sku.Price == nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	if wallet.Coins < *sku.Price {
		return Result{Err: codeErr("WALLET_INSUFFICIENT_COINS")}
	}
	if *sku.Price > 0 {
		if err := s.applyLedger(ctx, wallet, ledgerEntry{Asset: "coins", Delta: -*sku.Price, Source: "shop_purchase", DedupeKey: shopDedupe(key)}); err != nil {
			return Result{Err: codeErr("INTERNAL")}
		}
	}
	grantShopItem(wallet, sku.Product, sku.Quantity)
	resp := s.shopView(wallet, cfg, day)
	resp["sku_id"] = sku.SKUID
	shopRemember(wallet, "purchase", key, resp)
	if err := s.commitEconomy(ctx, wallet, nil, day, 0, practiceQuota{}, nil, "", nil); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.marshal(http.StatusOK, resp)
}

func randomIndex(n int) int {
	if n <= 1 {
		return 0
	}
	v, err := rand.Int(rand.Reader, big.NewInt(int64(n)))
	if err != nil {
		return 0
	}
	return int(v.Int64())
}

// pickChestPrize 在购买宝箱时确定奖品。默认商城里所有商品都可以是奖品，金币也是奖品。
// 概率没有口径，这里等概率抽取，不作为产品概率。
func pickChestPrize(cfg shopConfig) shopChest {
	pool := []shopSKU{}
	for _, sku := range cfg.SKUs {
		if sku.Listed {
			pool = append(pool, sku)
		}
	}
	idx := randomIndex(len(pool) + 1)
	chest := shopChest{ID: newID("chest_")}
	if idx == len(pool) {
		chest.PrizeKind = "coins"
		chest.PrizeQty = cfg.CoinPrize
		return chest
	}
	chest.PrizeKind = "item"
	chest.PrizeItem = pool[idx].Product
	chest.PrizeQty = pool[idx].Quantity
	return chest
}

// PurchaseShopChest serves POST /v1/economy/shop/chests/purchases.
func (s *Service) PurchaseShopChest(ctx context.Context, token, key string, raw []byte) Result {
	s.mu.Lock()
	defer s.mu.Unlock()
	_, wallet, day, aerr := s.shopAccount(ctx, token)
	if aerr != nil {
		return Result{Err: aerr}
	}
	if prev, ok := shopReplay(wallet, "chest_purchase", key); ok {
		return Result{Status: http.StatusOK, Body: prev}
	}
	cfg := loadShopConfig()
	if wallet.Coins < cfg.ChestPrice {
		return Result{Err: codeErr("WALLET_INSUFFICIENT_COINS")}
	}
	if cfg.ChestPrice > 0 {
		if err := s.applyLedger(ctx, wallet, ledgerEntry{Asset: "coins", Delta: -cfg.ChestPrice, Source: "shop_chest_purchase", DedupeKey: shopDedupe(key)}); err != nil {
			return Result{Err: codeErr("INTERNAL")}
		}
	}
	wallet.ShopChests = append(wallet.ShopChests, pickChestPrize(cfg))
	resp := s.shopView(wallet, cfg, day)
	shopRemember(wallet, "chest_purchase", key, resp)
	if err := s.commitEconomy(ctx, wallet, nil, day, 0, practiceQuota{}, nil, "", nil); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.marshal(http.StatusOK, resp)
}

// OpenShopChest serves POST /v1/economy/shop/chests/open. Called once when the user taps 打开.
func (s *Service) OpenShopChest(ctx context.Context, token, key string, raw []byte) Result {
	s.mu.Lock()
	defer s.mu.Unlock()
	_, wallet, day, aerr := s.shopAccount(ctx, token)
	if aerr != nil {
		return Result{Err: aerr}
	}
	if prev, ok := shopReplay(wallet, "chest_open", key); ok {
		return Result{Status: http.StatusOK, Body: prev}
	}
	cfg := loadShopConfig()
	idx := -1
	for i := range wallet.ShopChests {
		if !wallet.ShopChests[i].Opened {
			idx = i
			break
		}
	}
	if idx < 0 {
		return Result{Err: codeErr("SHOP_NO_CHEST")}
	}
	chest := &wallet.ShopChests[idx]
	chest.Opened = true
	if chest.PrizeKind == "coins" {
		if chest.PrizeQty > 0 {
			if err := s.applyLedger(ctx, wallet, ledgerEntry{Asset: "coins", Delta: chest.PrizeQty, Source: "shop_chest_prize", DedupeKey: chest.ID}); err != nil {
				return Result{Err: codeErr("INTERNAL")}
			}
		}
	} else {
		grantShopItem(wallet, chest.PrizeItem, chest.PrizeQty)
	}
	resp := s.shopView(wallet, cfg, day)
	resp["prize"] = map[string]any{
		"chest_id": chest.ID,
		"kind":     chest.PrizeKind,
		"item":     chest.PrizeItem,
		"quantity": chest.PrizeQty,
	}
	shopRemember(wallet, "chest_open", key, resp)
	if err := s.commitEconomy(ctx, wallet, nil, day, 0, practiceQuota{}, nil, "", nil); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.marshal(http.StatusOK, resp)
}

// PurchaseDarkMode serves POST /v1/economy/shop/dark-mode/purchase.
func (s *Service) PurchaseDarkMode(ctx context.Context, token, key string, raw []byte) Result {
	s.mu.Lock()
	defer s.mu.Unlock()
	_, wallet, day, aerr := s.shopAccount(ctx, token)
	if aerr != nil {
		return Result{Err: aerr}
	}
	cfg := loadShopConfig()
	if wallet.DarkModePurchased {
		return s.marshal(http.StatusOK, s.shopView(wallet, cfg, day))
	}
	if wallet.Coins < cfg.DarkModePrice {
		return Result{Err: codeErr("WALLET_INSUFFICIENT_COINS")}
	}
	if cfg.DarkModePrice > 0 {
		if err := s.applyLedger(ctx, wallet, ledgerEntry{Asset: "coins", Delta: -cfg.DarkModePrice, Source: "shop_dark_mode", DedupeKey: shopDedupe(key)}); err != nil {
			return Result{Err: codeErr("INTERNAL")}
		}
	}
	wallet.DarkModePurchased = true
	if err := s.commitEconomy(ctx, wallet, nil, day, 0, practiceQuota{}, nil, "", nil); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.marshal(http.StatusOK, s.shopView(wallet, cfg, day))
}

// SetDarkMode serves PUT /v1/economy/shop/dark-mode.
func (s *Service) SetDarkMode(ctx context.Context, token string, raw []byte) Result {
	var body struct {
		Enabled *bool `json:"enabled"`
	}
	if err := shopBody(raw, &body); err != nil {
		return Result{Err: err}
	}
	if body.Enabled == nil {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	_, wallet, day, aerr := s.shopAccount(ctx, token)
	if aerr != nil {
		return Result{Err: aerr}
	}
	if *body.Enabled && !wallet.DarkModePurchased {
		return Result{Err: codeErr("SHOP_DARK_MODE_LOCKED")}
	}
	wallet.DarkModeEnabled = *body.Enabled
	if err := s.store.SaveEconomyWallet(ctx, *wallet); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.marshal(http.StatusOK, s.shopView(wallet, loadShopConfig(), day))
}

// RecordShopFollow serves POST /v1/economy/shop/quests/follows.
func (s *Service) RecordShopFollow(ctx context.Context, token string, raw []byte) Result {
	var body struct {
		PersonID string `json:"person_id"`
	}
	if err := shopBody(raw, &body); err != nil {
		return Result{Err: err}
	}
	person := strings.TrimSpace(body.PersonID)
	if person == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	_, wallet, day, aerr := s.shopAccount(ctx, token)
	if aerr != nil {
		return Result{Err: aerr}
	}
	seen := false
	for _, id := range wallet.ShopFollows {
		if id == person {
			seen = true
		}
	}
	if !seen {
		wallet.ShopFollows = append(wallet.ShopFollows, person)
	}
	if err := s.store.SaveEconomyWallet(ctx, *wallet); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.marshal(http.StatusOK, map[string]any{"follow_count": len(wallet.ShopFollows), "day": day})
}

// RecordShopShare counts one successful pack share toward the share-deck quest.
func (s *Service) RecordShopShare(ctx context.Context, userID string) {
	if s == nil || userID == "" {
		return
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	day := s.practiceDay()
	wallet, err := s.loadWallet(ctx, userID, day, identity.AccountSnapshot{})
	if err != nil {
		return
	}
	shopResetDay(wallet, day)
	wallet.ShopShares++
	_ = s.store.SaveEconomyWallet(ctx, *wallet)
}

func (s *Service) claimQuests(ctx context.Context, wallet *economyWallet, cfg shopConfig, day string, only string) (int, []string, error) {
	granted := 0
	claimed := []string{}
	for _, def := range cfg.Quests {
		if only != "" && def.ID != only {
			continue
		}
		state := wallet.ShopQuests[def.ID]
		if state.Claimed {
			continue
		}
		if shopQuestProgress(wallet, def, day) < def.Target {
			continue
		}
		if wallet.ShopQuests == nil {
			wallet.ShopQuests = map[string]shopQuestState{}
		}
		state.Claimed = true
		wallet.ShopQuests[def.ID] = state
		claimed = append(claimed, def.ID)
		if def.Reward > 0 {
			if err := s.applyLedger(ctx, wallet, ledgerEntry{Asset: "coins", Delta: def.Reward, Source: "shop_quest", DedupeKey: day + ":" + def.ID}); err != nil {
				return 0, nil, err
			}
			granted += def.Reward
		}
	}
	return granted, claimed, nil
}

func (s *Service) claimResult(ctx context.Context, token, only string) Result {
	s.mu.Lock()
	defer s.mu.Unlock()
	_, wallet, day, aerr := s.shopAccount(ctx, token)
	if aerr != nil {
		return Result{Err: aerr}
	}
	cfg := loadShopConfig()
	if only != "" {
		known := false
		for _, def := range cfg.Quests {
			if def.ID == only {
				known = true
			}
		}
		if !known {
			return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
		}
	}
	granted, claimed, err := s.claimQuests(ctx, wallet, cfg, day, only)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if err := s.commitEconomy(ctx, wallet, nil, day, 0, practiceQuota{}, nil, "", nil); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	resp := s.shopView(wallet, cfg, day)
	resp["claimed_coins"] = granted
	resp["claimed_quests"] = claimed
	return s.marshal(http.StatusOK, resp)
}

// ClaimShopQuest serves POST /v1/economy/shop/quests/{quest_id}/claim.
func (s *Service) ClaimShopQuest(ctx context.Context, token, questID string) Result {
	if strings.TrimSpace(questID) == "" {
		return Result{Err: codeErr("VALIDATION_MISSING_FIELD")}
	}
	return s.claimResult(ctx, token, questID)
}

// ClaimAllShopQuests serves POST /v1/economy/shop/quests/claim-all.
func (s *Service) ClaimAllShopQuests(ctx context.Context, token string) Result {
	return s.claimResult(ctx, token, "")
}
