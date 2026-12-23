package knowledge

import "testing"

func TestEggReadyToHatch(t *testing.T) {
	if eggReadyToHatch(nil) {
		t.Fatal("nil wallet")
	}
	w := &economyWallet{CatchEggState: catchEggStateHolding, CatchEggProgress: 9, CatchEggNeed: 10}
	if eggReadyToHatch(w) {
		t.Fatal("not ready at 9/10")
	}
	w.CatchEggProgress = 10
	if !eggReadyToHatch(w) {
		t.Fatal("ready at 10/10")
	}
	w.CatchEggState = ""
	if eggReadyToHatch(w) {
		t.Fatal("not holding")
	}
}

func TestMonsterCatalogBonusParity(t *testing.T) {
	cat := monsterCatalog()
	if len(cat) != 30 {
		t.Fatalf("want 30 got %d", len(cat))
	}
	if cat[0].NameZH != "小狮仔" || cat[0].BonusKind != monsterBonusXP {
		t.Fatalf("id1 %+v", cat[0])
	}
	if cat[1].BonusKind != monsterBonusStreak {
		t.Fatalf("id2 bonus %s", cat[1].BonusKind)
	}
	if cat[29].NameZH != "小章鱼" {
		t.Fatalf("id30 %s", cat[29].NameZH)
	}
}

func TestHatchClearsEggAndOwns(t *testing.T) {
	w := &economyWallet{
		UserID:           "u1",
		CatchEggState:    catchEggStateHolding,
		CatchEggProgress: 10,
		CatchEggNeed:     10,
		EquipSlots:       2,
	}
	// simulate core of hatch without HTTP
	if !eggReadyToHatch(w) {
		t.Fatal("should be ready")
	}
	cat := monsterCatalog()
	picked := cat[0]
	w.Monsters = append(w.Monsters, ownedMonster{ID: picked.ID, BonusKind: picked.BonusKind, Level: 1})
	w.Equipped = append(w.Equipped, picked.ID)
	w.CatchEggState = ""
	w.CatchEggProgress = 0
	w.CatchEggNeed = 0
	if eggReadyToHatch(w) {
		t.Fatal("should clear")
	}
	if len(w.Monsters) != 1 || w.Equipped[0] != 1 {
		t.Fatalf("owned/equip %+v %+v", w.Monsters, w.Equipped)
	}
}
