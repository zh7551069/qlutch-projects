package cn.com.qlutch.app.home

/**
 * 开蛋进度：每次点击 +1/3，封顶 1；回退满 1 秒空闲后每秒减 1/3。
 * 破碎档次按进度边界，不跟点击次数。
 */
object EggHatchRules {
    const val STEP = 1f / 3f
    const val IDLE_BEFORE_RETREAT_MS = 1000L
    const val RETREAT_PER_SECOND = 1f / 3f

    enum class CrackTier { Intact, Light, Heavy, Heaviest, Broken }

    fun clamp(progress: Float): Float = progress.coerceIn(0f, 1f)

    fun afterTap(progress: Float): Float = clamp(progress + STEP)

    fun tier(progress: Float): CrackTier = when {
        progress <= 0f -> CrackTier.Intact
        progress <= STEP -> CrackTier.Light
        progress <= STEP * 2f -> CrackTier.Heavy
        progress < 1f -> CrackTier.Heaviest
        else -> CrackTier.Broken
    }

    fun eggAsset(tier: CrackTier): String = when (tier) {
        CrackTier.Intact -> "practice/egg/egg-intact.png"
        CrackTier.Light -> "practice/egg/egg-crack-1.png"
        CrackTier.Heavy -> "practice/egg/egg-crack-2.png"
        CrackTier.Heaviest, CrackTier.Broken -> "practice/egg/egg-crack-3.png"
    }

    /** 点击推进时该播的换档/破开音；null 表示档次未变（现行规则下几乎不出现）。 */
    fun advanceSound(from: CrackTier, to: CrackTier): String? = when {
        to == CrackTier.Broken -> "egg-break-100"
        from == to -> "egg-tap" // 保留；现行 +1/3 跨档时不走这里
        to == CrackTier.Light -> "egg-crack-1-light"
        to == CrackTier.Heavy -> "egg-crack-2-heavy"
        to == CrackTier.Heaviest -> "egg-crack-3-heaviest"
        else -> "egg-tap"
    }

    fun stepbackSound(from: CrackTier, to: CrackTier): String? = when {
        from == CrackTier.Heaviest && to == CrackTier.Heavy -> "egg-stepback-3to2"
        from == CrackTier.Heavy && to == CrackTier.Light -> "egg-stepback-2to1"
        from == CrackTier.Light && to == CrackTier.Intact -> "egg-stepback-1to0"
        else -> null
    }
}

data class MonsterItem(
    val id: Int,
    val nameZh: String,
    val assetKey: String,
    val bonusKind: String,
    val bonusText: String,
    val rarity: String = "common",
    val owned: Boolean = false,
    val level: Int = 1,
)

object MonsterCatalog {
    private val names = listOf(
        "01-xiaoshizi" to "小狮仔",
        "02-xiaohuzi" to "小虎仔",
        "03-xiongmaotuanzi" to "熊猫团子",
        "04-xiaoxiangbao" to "小象宝",
        "05-changjingzai" to "长颈仔",
        "06-xiaobanma" to "小斑马",
        "07-qiqi" to "企企",
        "08-xiaohouzi" to "小猴子",
        "09-hehema" to "河河马",
        "10-huolieniao" to "火烈鸟",
        "11-xiaobaitu" to "小白兔",
        "12-xiaochihu" to "小赤狐",
        "13-zongxiongzai" to "棕熊仔",
        "14-xiaohuanxiong" to "小浣熊",
        "15-xiaociwei" to "小刺猬",
        "16-kejiquan" to "柯基犬",
        "17-xiaojumao" to "小橘猫",
        "18-xiaomianyang" to "小绵羊",
        "19-meihualu" to "梅花鹿",
        "20-fenzhuzai" to "粉猪仔",
        "21-kaolazai" to "考拉仔",
        "22-xiaodaiishu" to "小袋鼠",
        "23-xiaomaotouying" to "小猫头鹰",
        "24-xiaohuangya" to "小黄鸭",
        "25-caihongying" to "彩虹鹦",
        "26-xiaohaitun" to "小海豚",
        "27-xiaohaigui" to "小海龟",
        "28-xiaohaibao" to "小海豹",
        "29-xiaoxujing" to "小须鲸",
        "30-xiaozhangyu" to "小章鱼",
    )

    fun all(): List<MonsterItem> = names.mapIndexed { i, (key, name) ->
        val id = i + 1
        val streak = id % 2 == 0
        MonsterItem(
            id = id,
            nameZh = name,
            assetKey = key,
            bonusKind = if (streak) "streak_xp" else "xp_bonus",
            bonusText = if (streak) "+2% 连胜 XP" else "+2% XP 加成",
        )
    }

    fun colorPath(assetKey: String) = "public/pets/color/$assetKey.png"
    fun silhouettePath(assetKey: String) = "public/pets/silhouette/$assetKey-sil.png"
}
