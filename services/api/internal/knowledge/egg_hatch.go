package knowledge

import (
	"context"
	"math/rand"
	"net/http"
	"time"
)

const (
	defaultEquipSlots    = 2
)

func eggReadyToHatch(wallet *economyWallet) bool {
	if wallet == nil || wallet.CatchEggState != catchEggStateHolding {
		return false
	}
	need := wallet.CatchEggNeed
	if need <= 0 {
		need = 10
	}
	return wallet.CatchEggProgress >= need
}

// HatchEgg consumes the held ready egg, adds a monster to the dex, auto-equips if a slot is free.
// When all 30 are owned, returns a random owned one with duplicate=true and no essence this round.
func (s *Service) HatchEgg(ctx context.Context, accessToken string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	day := s.practiceDay()
	wallet, err := s.loadWallet(ctx, account.UserID, day, account)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	shopEgg := false
	if !eggReadyToHatch(wallet) {
		// 商店蛋和今日蛋共用孵化。今日蛋未就绪时，孵化一枚商店蛋，不改今日蛋的 catch 状态。
		if wallet.ShopEggCommon > 0 {
			wallet.ShopEggCommon--
			shopEgg = true
		} else if wallet.ShopEggRare > 0 {
			wallet.ShopEggRare--
			shopEgg = true
		} else {
			return Result{Err: codeErr("EGG_NOT_READY")}
		}
	}
	if wallet.EquipSlots <= 0 {
		wallet.EquipSlots = defaultEquipSlots
	}
	owned := map[int]ownedMonster{}
	for _, m := range wallet.Monsters {
		owned[m.ID] = m
	}
	catalog := monsterCatalog()
	var missing []monsterDef
	for _, def := range catalog {
		if _, ok := owned[def.ID]; !ok {
			missing = append(missing, def)
		}
	}
	rng := rand.New(rand.NewSource(time.Now().UnixNano()))
	duplicate := false
	var picked monsterDef
	if len(missing) == 0 {
		duplicate = true
		picked = catalog[rng.Intn(len(catalog))]
	} else {
		picked = missing[rng.Intn(len(missing))]
		now := s.now().UTC().Format(time.RFC3339)
		entry := ownedMonster{
			ID:        picked.ID,
			BonusKind: picked.BonusKind,
			Level:     1,
			OwnedAt:   now,
		}
		wallet.Monsters = append(wallet.Monsters, entry)
		owned[picked.ID] = entry
		// Auto-equip into first empty slot.
		if len(wallet.Equipped) < wallet.EquipSlots {
			already := false
			for _, id := range wallet.Equipped {
				if id == picked.ID {
					already = true
					break
				}
			}
			if !already {
				wallet.Equipped = append(wallet.Equipped, picked.ID)
			}
		}
	}
	// Clear egg — no longer blocks new eggs.
	if !shopEgg {
		wallet.CatchEggState = ""
		wallet.CatchEggRarity = ""
		wallet.CatchEggProgress = 0
		wallet.CatchEggNeed = 0
		wallet.CatchHatchSkipSession = ""
	}
	if err := s.store.SaveEconomyWallet(ctx, *wallet); err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	return s.marshal(http.StatusOK, map[string]any{
		"monster": map[string]any{
			"id":         picked.ID,
			"name_zh":    picked.NameZH,
			"asset_key":  picked.AssetKey,
			"bonus_kind": picked.BonusKind,
			"bonus_text": picked.BonusText,
			"rarity":     "common",
			"level":      1,
		},
		"duplicate":      duplicate,
		"essence_granted": 0, // this round never grants essence
		"equipped":       append([]int(nil), wallet.Equipped...),
		"owned_count":    len(wallet.Monsters),
		"catalog_total":  len(catalog),
		"feed_inventory": wallet.FeedInventory,
		"equip_slots":    wallet.EquipSlots,
	})
}

func (s *Service) GetMonsters(ctx context.Context, accessToken string) Result {
	account, authErr := s.identity.AccountFromAccess(ctx, accessToken)
	if authErr != nil {
		return Result{Err: fromIdentity(authErr)}
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	day := s.practiceDay()
	wallet, err := s.loadWallet(ctx, account.UserID, day, account)
	if err != nil {
		return Result{Err: codeErr("INTERNAL")}
	}
	if wallet.EquipSlots <= 0 {
		wallet.EquipSlots = defaultEquipSlots
	}
	owned := map[int]ownedMonster{}
	for _, m := range wallet.Monsters {
		owned[m.ID] = m
	}
	catalog := monsterCatalog()
	items := make([]map[string]any, 0, len(catalog))
	for _, def := range catalog {
		item := map[string]any{
			"id":         def.ID,
			"name_zh":    def.NameZH,
			"asset_key":  def.AssetKey,
			"bonus_kind": def.BonusKind,
			"bonus_text": def.BonusText,
			"rarity":     "common",
			"owned":      false,
		}
		if om, ok := owned[def.ID]; ok {
			item["owned"] = true
			item["level"] = om.Level
			if om.Level <= 0 {
				item["level"] = 1
			}
			item["bonus_kind"] = om.BonusKind
			if om.BonusKind == monsterBonusStreak {
				item["bonus_text"] = "+2% 连胜 XP"
			} else {
				item["bonus_text"] = "+2% XP 加成"
			}
		}
		items = append(items, item)
	}
	equipped := make([]map[string]any, 0, len(wallet.Equipped))
	for _, id := range wallet.Equipped {
		if def, ok := monsterByID(id); ok {
			level := 1
			bonusKind := def.BonusKind
			if om, ok := owned[id]; ok {
				if om.Level > 0 {
					level = om.Level
				}
				bonusKind = om.BonusKind
			}
			bonusText := "+2% XP 加成"
			if bonusKind == monsterBonusStreak {
				bonusText = "+2% 连胜 XP"
			}
			equipped = append(equipped, map[string]any{
				"id":         id,
				"name_zh":    def.NameZH,
				"asset_key":  def.AssetKey,
				"bonus_kind": bonusKind,
				"bonus_text": bonusText,
				"rarity":     "common",
				"level":      level,
			})
		}
	}
	ready := eggReadyToHatch(wallet)
	need := wallet.CatchEggNeed
	if need <= 0 {
		need = 10
	}
	return s.marshal(http.StatusOK, map[string]any{
		"items":            items,
		"equipped":         equipped,
		"equip_slots":      wallet.EquipSlots,
		"feed_inventory":   wallet.FeedInventory,
		"owned_count":      len(wallet.Monsters),
		"catalog_total":    len(catalog),
		"egg_holding":      wallet.CatchEggState == catchEggStateHolding,
		"egg_ready":        ready,
		"egg_progress":     wallet.CatchEggProgress,
		"egg_need":         need,
		"egg_rarity":       wallet.CatchEggRarity,
	})
}
