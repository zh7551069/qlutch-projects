package cn.com.qlutch.app.home

/**
 * Manuscript figures for the school card and the locked board.
 * These numbers are the Bridge sample. They are not an account settlement.
 */
object SchoolBoard {
    const val pending = "功能待开放"
    const val title = "学校排行榜"
    const val school = "星河大学"
    const val subtitle = "看看你排第几"
    const val count = "850"
    const val classmates = "位同学"
    const val onQlutch = "850 位同学在 Qlutch"
    const val popularTitle = "星河大学最受欢迎知识包"
    const val seeAll = "查看全部"
    const val unlockLead = "邀请好友，解锁你的"
    const val unlockTail = "学校排行榜"
    const val ghost = "???"
    const val invite = "邀请解锁"
    const val coinUnlock = "用 200 金币解锁"
    const val you = "你"
    const val youRank = "?"
    const val youExperience = "674 经验"
    const val back = "返回"

    const val barChapter = 0xFF6C5CE7.toInt()
    const val barVocab = 0xFFD2E433.toInt()
    const val page = 0xFFF2F5F7.toInt()
    const val ink = 0xFF0F172A.toInt()
    const val muted = 0xFF7C848F.toInt()
    const val white = 0xFFFFFFFF.toInt()
    const val blurWash = 0xFFF6F7F9.toInt()
    const val xpWash = 0xFFEDE9FE.toInt()
    const val xpInk = 0xFF5B4BDB.toInt()
    const val youRankInk = 0xFF8B85B3.toInt()
    const val ghostPlate = 0xFFE6E8ED.toInt()
    const val ghostMark = 0xFFB8BDC7.toInt()
    const val buttonLine = 0xFFE2E5EB.toInt()
    const val shieldLight = 0xFF2A3348.toInt()
    const val shieldDark = 0xFF0F172A.toInt()
    const val shieldRim = 0xFFEEF2FF.toInt()
    const val starLight = 0xFFF8E08E.toInt()
    const val starDark = 0xFFE6B84C.toInt()
    const val starGlint = 0xFFFFF6C8.toInt()
    const val goldOuter = 0xFFF4C430.toInt()
    const val goldInner = 0xFFFFE58A.toInt()
    const val silverOuter = 0xFFC5CCD6.toInt()
    const val silverInner = 0xFFE8EDF3.toInt()
    const val bronzeOuter = 0xFFD4924A.toInt()
    const val bronzeInner = 0xFFF0C08A.toInt()

    const val avatarZhe = "742500dca9c0576cf9cc83fb6cdced388988a72e"
    const val avatarRankZhe = "e17c2591e37268fb0bd34331750705bac3d4aab3"
    const val avatarSouth = "0f8d3bb4fbd71c5ec3af480a4ec0aa5f6e19fc9e"
    const val coin = "39c2e44eaa789c72289aea0e185702ddc750a606"

    val packs = listOf(
        PopularPack("第 5 章", "40 张卡片", "小林", barChapter, HomeArt.avatarLin),
        PopularPack("英语词汇", "48 张卡片", "阿哲", barVocab, avatarZhe),
    )

    val ranks = listOf(
        BlurredRank("阿哲", "1250 经验", avatarRankZhe, goldOuter, goldInner),
        BlurredRank("小周", "986 经验", avatarZhe, silverOuter, silverInner),
        BlurredRank("小林", "812 经验", HomeArt.avatarZhou, bronzeOuter, bronzeInner),
        BlurredRank("小阅", "740 经验", HomeArt.avatarLin, null, null),
        BlurredRank("阿南", "701 经验", avatarSouth, null, null),
        BlurredRank("林夏", "688 经验", avatarRankZhe, null, null),
    )

    const val youAvatar = "f6e3537bc60f2c3496ebba88a5c7294ee1bdc27a"

    val visibleCopy = listOf(
        pending,
        title,
        school,
        subtitle,
        count,
        classmates,
        onQlutch,
        popularTitle,
        seeAll,
        unlockLead,
        unlockTail,
        ghost,
        invite,
        coinUnlock,
        you,
        youRank,
        youExperience,
        back,
    ) + packs.flatMap { listOf(it.title, it.cards, it.author) } +
        ranks.flatMap { listOf(it.name, it.experience) }

    fun hidesChrome(open: Boolean): Boolean = open

    fun channel(red: Int, green: Int, blue: Int): Int = (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
}

data class PopularPack(
    val title: String,
    val cards: String,
    val author: String,
    val bar: Int,
    val avatar: String,
)

data class BlurredRank(
    val name: String,
    val experience: String,
    val avatar: String,
    val medalOuter: Int?,
    val medalInner: Int?,
)
