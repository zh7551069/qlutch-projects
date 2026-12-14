package cn.com.qlutch.app.shell

/**
 * Live home copy and local transitions. Experience stays 0 until scoring is locked.
 * Preview coins, cooldown, and the score chip number are not account values.
 */
internal object LiveHomeRules {
    const val experience = 0
    const val onlineDemo = "1,284 位网友在线"
    const val startChallenge = "发起线上挑战"
    const val acceptInvite = "接受邀约"
    const val emptyStudyTitle = "和好友一起学"
    const val emptyStudySub = "一起学习，一起进步"
    const val createGroup = "创建学习组"
    const val demoGroupName = "数学"
    const val demoGroupSub = "还没有消息"
    const val league = "新芽联赛"
    const val leagueRemain = "剩余 6 天"
    const val boardTitle = "好友战绩榜"
    const val week = "周"
    const val allTime = "全时"

    fun experienceText(): String = "$experience 经验"

    /** No egg-count field. The chip stays, and the number stays empty. */
    fun eggText(): String = ""

    /** No cooldown field on the current paths. Never fall back to the picture "2". */
    fun cooldownText(): String = ""

    /** Null when GET /v1/home failed. Never substitute the picture 796. */
    fun coinsText(coins: Long?): String = if (coins == null || coins < 0) "" else coins.toString()

    /** No score field. The slot stays, and the picture 160 is not shown as a score. */
    fun scoreText(): String = ""

    fun nextOpponent(current: Opponent): Opponent = when (current) {
        Opponent.Zhou -> Opponent.Zhe
        Opponent.Zhe -> Opponent.Zhou
    }

    fun opponentName(opponent: Opponent): String = when (opponent) {
        Opponent.Zhou -> "小周"
        Opponent.Zhe -> "阿哲"
    }

    fun opponentArt(opponent: Opponent): String = when (opponent) {
        Opponent.Zhou -> LiveArt.zhou
        Opponent.Zhe -> LiveArt.zhe
    }

    fun board(span: BoardSpan): List<BoardRow> = when (span) {
        BoardSpan.Week -> listOf(
            BoardRow("我", self = true, ranked = true),
            BoardRow("林小夏", self = false, ranked = true),
            BoardRow("小周", self = false, ranked = true),
            BoardRow("陈默", self = false, ranked = false),
        )
        BoardSpan.All -> listOf(
            BoardRow("林小夏", self = false, ranked = true),
            BoardRow("我", self = true, ranked = true),
            BoardRow("小周", self = false, ranked = true),
            BoardRow("阿哲", self = false, ranked = false),
        )
    }

    fun rankArt(index: Int): String? = when (index) {
        0 -> LiveArt.rank1
        1 -> LiveArt.rank2
        2 -> LiveArt.rank3
        else -> null
    }

    fun portrait(name: String): String = when (name) {
        "我" -> LiveArt.self
        "林小夏" -> LiveArt.lin
        "小周" -> LiveArt.zhou
        "阿哲" -> LiveArt.zhe
        "陈默" -> LiveArt.chen
        "苏秋" -> LiveArt.su
        "何南" -> LiveArt.he
        "阿南" -> LiveArt.anan
        else -> LiveArt.self
    }

    val recommends = listOf(
        Recommend("陈默", "注册 4 年", LiveArt.chen),
        Recommend("苏秋", "注册 8 个月", LiveArt.su),
        Recommend("何南", "注册 2 年", LiveArt.he),
    )

    val events = listOf(
        LiveEvent("我", "昨天", "升到 6 级！", "6"),
        LiveEvent("我", "昨天", "连续学习 2 天！", ""),
        LiveEvent("我", "", "升到 5 级！", "5"),
        LiveEvent("阿哲", "10 天前", "连续学习 1 天！", ""),
    )

    /** Local like count on the expanded card. It is not an account write. */
    fun localLikeCount(expanded: Boolean): String = if (expanded) "1" else ""
}

internal enum class Opponent { Zhou, Zhe }

internal enum class BoardSpan { Week, All }

internal data class BoardRow(val name: String, val self: Boolean, val ranked: Boolean)

internal data class Recommend(val name: String, val since: String, val art: String)

internal data class LiveEvent(val name: String, val whenLabel: String, val title: String, val mark: String)

internal object LiveArt {
    const val wordmark = "636d2bdaa114446d3b8f51b09ea76e1872269d8b"
    const val egg = "df051326c2faddcc9feffddec310493205e87b5c"
    const val coin = "39c2e44eaa789c72289aea0e185702ddc750a606"
    const val torch = "73c9951962f3f4335ad03efce038de51a15cf233"
    const val live = "bf95226a365a1b8d5e995f5a7b2bbff831ed46c1"
    const val star = "6b99d480b9c9b29896062819aadabcd898cb9164"
    const val self = "2be5578652c8c9496c3c44d32b79a33e87edec8b"
    const val zhou = "377cadc1b63b9396a44dbb00b55a27be37eab6ae"
    const val zhe = "7881ab09ac0eb4f57c609ab06eb12d9aec8471a9"
    const val anan = "605ec41399513b3b98e3255dddff3823ae1739b2"
    const val chen = "05e19c94ff5550cf74ac87a40b2eae0d3f095d4a"
    const val su = "8d1153936716928e4c37be011f46b67f6ee8c710"
    const val he = "88d5ef02c41d56becdc2ba8e62ca102763c76c0a"
    const val lin = "82c82dca7b404c6e1fbaecac3b03c1d5474d7ca7"
    const val rank1 = "b97583abc5b790e1d92603f5c8ac32b4dff564cf"
    const val rank2 = "75cbf8b3364b2701a0feba03deb1e4789b2bc61c"
    const val rank3 = "324f25ebe1da59023e4673fd8fbd5fd999c27084"
    const val league = "db5b031e4f6b4f50374a9fdcbc3edd2837e6d38d"
    val reactions = listOf(
        "fe0353d1bbba4b1d56d5f01414a80bdeb0f1a8a7",
        "26f21c5dae331c69acabbe21ada586210ebf6f1b",
        "902136a9e18a3143e2e1f7e61f2384610e0af77e",
        "6cb7e852d4a6234c2523a0aa3545ed509c7d7f72",
        "00b65c912a50ffa97169fafb4f40c9290ee2b985",
        "2cba1926614370295675e6cf4627f8d82f96ba6e",
    )
}
