package knowledge

// Fixed 30-monster catalog. Bonus by number: odd -> xp_bonus, even -> streak_xp.
// Asset keys match deliverable filenames under pets/color and pets/silhouette.

type monsterBonusKind string

const (
	monsterBonusXP     monsterBonusKind = "xp_bonus"
	monsterBonusStreak monsterBonusKind = "streak_xp"
)

type monsterDef struct {
	ID        int              `json:"id"`
	NameZH    string           `json:"name_zh"`
	AssetKey  string           `json:"asset_key"`
	BonusKind monsterBonusKind `json:"bonus_kind"`
	BonusText string           `json:"bonus_text"`
}

type ownedMonster struct {
	ID        int              `json:"id"`
	BonusKind monsterBonusKind `json:"bonus_kind"`
	Level     int              `json:"level"`
	OwnedAt   string           `json:"owned_at,omitempty"`
}

func monsterCatalog() []monsterDef {
	names := []struct {
		key  string
		name string
	}{
		{"01-xiaoshizi", "小狮仔"},
		{"02-xiaohuzi", "小虎仔"},
		{"03-xiongmaotuanzi", "熊猫团子"},
		{"04-xiaoxiangbao", "小象宝"},
		{"05-changjingzai", "长颈仔"},
		{"06-xiaobanma", "小斑马"},
		{"07-qiqi", "企企"},
		{"08-xiaohouzi", "小猴子"},
		{"09-hehema", "河河马"},
		{"10-huolieniao", "火烈鸟"},
		{"11-xiaobaitu", "小白兔"},
		{"12-xiaochihu", "小赤狐"},
		{"13-zongxiongzai", "棕熊仔"},
		{"14-xiaohuanxiong", "小浣熊"},
		{"15-xiaociwei", "小刺猬"},
		{"16-kejiquan", "柯基犬"},
		{"17-xiaojumao", "小橘猫"},
		{"18-xiaomianyang", "小绵羊"},
		{"19-meihualu", "梅花鹿"},
		{"20-fenzhuzai", "粉猪仔"},
		{"21-kaolazai", "考拉仔"},
		{"22-xiaodaiishu", "小袋鼠"},
		{"23-xiaomaotouying", "小猫头鹰"},
		{"24-xiaohuangya", "小黄鸭"},
		{"25-caihongying", "彩虹鹦"},
		{"26-xiaohaitun", "小海豚"},
		{"27-xiaohaigui", "小海龟"},
		{"28-xiaohaibao", "小海豹"},
		{"29-xiaoxujing", "小须鲸"},
		{"30-xiaozhangyu", "小章鱼"},
	}
	out := make([]monsterDef, 0, len(names))
	for i, n := range names {
		id := i + 1
		kind := monsterBonusXP
		text := "+2% XP 加成"
		if id%2 == 0 {
			kind = monsterBonusStreak
			text = "+2% 连胜 XP"
		}
		out = append(out, monsterDef{
			ID:        id,
			NameZH:    n.name,
			AssetKey:  n.key,
			BonusKind: kind,
			BonusText: text,
		})
	}
	return out
}

func monsterByID(id int) (monsterDef, bool) {
	for _, m := range monsterCatalog() {
		if m.ID == id {
			return m, true
		}
	}
	return monsterDef{}, false
}
