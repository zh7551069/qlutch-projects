package cn.com.qlutch.app.shell

/**
 * Me home copy, local switches, and the three read-only fills.
 * Writes stay closed. Experience stays 0 until scoring is locked.
 */
internal object MeHomeRules {
    const val pending = "功能待开放"
    const val experience = 0
    const val deletePhrase = "删除我的账号"
    const val deleteRed = 139
    const val deleteGreen = 147
    const val deleteBlue = 176

    val tabs = listOf("动态", "数据", "知识包", "学校")

    /** 动态 tab 底部动态记录占位数据（01 稿 4 条；mark=盾牌数字，空=火焰）。 */
    val moments = listOf(
        Moment("林小夏", "昨天", "升到 6 级！", "6"),
        Moment("林小夏", "昨天", "连续学习 2 天！", ""),
        Moment("阿哲", "10 天前", "连续学习 1 天！", ""),
        Moment("苏秋", "5 天前", "升到 5 级！", "5"),
    )

    internal data class Moment(val name: String, val whenLabel: String, val title: String, val mark: String)
    val avatarSlugs = listOf(
        "lion", "tiger", "panda", "elephant", "giraffe",
        "zebra", "penguin", "monkey", "hippo", "flamingo",
    )
    val avatarLabels = listOf(
        "狮子", "老虎", "熊猫", "大象", "长颈鹿",
        "斑马", "企鹅", "猴子", "河马", "火烈鸟",
    )

    fun experienceText(): String = "$experience 经验"

    fun coinsText(coins: Long?): String = if (coins == null || coins < 0) "" else coins.toString()

    /** 关注 / 正在关注数：无后端读，按约定默认 0。 */
    const val followers = 0
    const val following = 0

    /**
     * 头部学校行（02/03/05 稿「星河中学 · 十年级（15-16 岁）」）：无学校时不显示（04 稿无学校态只有关注行）。
     * 年级选项自带年龄区间（如「十年级（15-16 岁）」），未选年级时退回年龄字段。
     */
    fun headerSchoolLine(school: String = "", grade: String = "", age: String = ""): String {
        val s = school.trim()
        if (s.isEmpty()) return ""
        val g = grade.trim()
        if (g.isNotEmpty()) return "$s · $g"
        val a = age.trim()
        if (a.isNotEmpty()) return "$s · $a 岁"
        return s
    }

    /** 头部关注行（02-05 稿「1 位关注者 · 2 个正在关注」）：始终显示，数值默认 0。 */
    fun headerFollowLine(): String = "$followers 位关注者 · $following 个正在关注"

    /**
     * A completed onboarding answer, as a slug or as one of the ten Chinese names.
     * Anything else, including a pending step, is not an avatar.
     */
    fun knownAvatarSlug(answer: String?): String? {
        val raw = answer?.trim().orEmpty()
        if (raw.isEmpty()) return null
        if (raw in avatarSlugs) return raw
        val index = avatarLabels.indexOf(raw)
        return if (index >= 0) avatarSlugs[index] else null
    }

    /**
     * Stable face for an account that has no onboarding avatar.
     * The same account id always maps to the same one of the ten zoo faces.
     */
    fun assignedAvatar(accountId: String): String = avatarSlugs[stableAvatarIndex(accountId)]

    /**
     * Existing onboarding avatar wins, including a Chinese name such as 熊猫.
     * With no onboarding avatar, the account id picks one of the ten faces.
     * Before that id is loaded, [remembered] is the face stored for this login
     * so a return visit does not flash a different animal.
     */
    fun displayedAvatar(stored: String?, accountId: String, remembered: String?): String {
        knownAvatarSlug(stored)?.let { return it }
        if (accountId.isNotBlank()) return assignedAvatar(accountId)
        knownAvatarSlug(remembered)?.let { return it }
        return assignedAvatar("qlutch-me")
    }

    fun stableAvatarIndex(accountId: String): Int {
        val basis = accountId.trim().ifEmpty { "qlutch-me" }
        var hash = 0
        for (ch in basis) hash = hash * 31 + ch.code
        val size = avatarSlugs.size
        val mod = hash % size
        return if (mod < 0) mod + size else mod
    }

    fun profile(nickname: String?, steps: List<StepFill>): ProfileFill {
        val name = nickname?.trim().orEmpty()
        val avatar = steps.firstOrNull { it.stepId == "avatar" && it.status == "completed" }?.answer
        val age = steps.firstOrNull { it.stepId == "age" && it.status == "completed" }?.answer?.trim().orEmpty()
        return ProfileFill(
            nickname = name,
            avatarSlug = knownAvatarSlug(avatar),
            age = age,
        )
    }

    fun keptLocale(raw: String?): String = if (raw == "zh-Hans" || raw == "zh-Hant") raw else ""

    fun keptRegion(raw: String?): String = if (raw == "+86" || raw == "+852") raw else ""

    fun localeLabel(locale: String): String = when (locale) {
        "zh-Hans" -> "简体中文"
        "zh-Hant" -> "繁体中文"
        else -> ""
    }

    fun localeCanApply(code: String?): Boolean = code == "zh-Hans" || code == "zh-Hant"

    /** The confirm control never submits, even when the phrase matches. */
    fun deleteCanSubmit(typed: String): Boolean = false

    fun hidesDock(place: MePlace): Boolean = when (place) {
        MePlace.Root, MePlace.Notice, MePlace.Edit -> false
        else -> true
    }

    fun showsPlus(place: MePlace): Boolean = place == MePlace.Root

    fun typeScale(size: TypeSize): Float = when (size) {
        TypeSize.Small -> 0.9f
        TypeSize.Default -> 1f
        TypeSize.Large -> 1.12f
        TypeSize.Extra -> 1.28f
    }

    fun typeLabel(size: TypeSize): String = when (size) {
        TypeSize.Small -> "小"
        TypeSize.Default -> "默认"
        TypeSize.Large -> "大"
        TypeSize.Extra -> "特大"
    }

    val typeSizes = listOf(TypeSize.Small, TypeSize.Default, TypeSize.Large, TypeSize.Extra)

    /** Demo pack rows. They carry no pack id and must not open PackPage. */
    val demoPacks = listOf(
        DemoPack("力学基础", "71 张知识卡"),
        DemoPack("细胞与代谢", "105 张知识卡"),
        DemoPack("英语词汇", "48 张知识卡"),
        DemoPack("阅读第一节", "12 张知识卡"),
    )

    fun demoPackOpensPage(pack: DemoPack): Boolean = false

    /** No school read. The school tab stays on the empty frame. */
    fun schoolHasAccountData(): Boolean = false

    val countries = listOf(
        "阿富汗", "阿尔巴尼亚", "阿尔及利亚", "安道尔", "安哥拉", "阿根廷", "亚美尼亚",
        "澳大利亚", "奥地利", "阿塞拜疆", "巴哈马", "巴林", "孟加拉国", "比利时", "巴西",
        "加拿大", "中国", "中国香港", "中国澳门", "中国台湾", "法国", "德国", "日本", "韩国", "美国", "英国",
    )

    val schools = listOf(
        SchoolDemo("星河中学", "示例路 128 号", "849 位同学", "星"),
        SchoolDemo("临江中学", "临江路 56 号", "326 位同学", "临"),
        SchoolDemo("云启书院", "云启街 8 号", "210 位同学", "云"),
        SchoolDemo("示例大学", "学府大道 1 号", "1,024 位同学", "示"),
        SchoolDemo("江湾中学", "江湾路 18 号", "157 位同学", "江"),
        SchoolDemo("南岸小学", "南岸街 3 号", "88 位同学", "南"),
    )

    val grades = listOf(
        "七年级（12-13 岁）",
        "八年级（13-14 岁）",
        "九年级（14-15 岁）",
        "十年级（15-16 岁）",
        "十一年级（16-17 岁）",
        "十二年级（17-18 岁）",
        "其他",
    )

    /** Bridge demo rows. Only zh-Hans and zh-Hant can be applied, and neither is written. */
    val languages = listOf(
        LanguageRow("简体中文", "", "zh-Hans"),
        LanguageRow("繁体中文", "", "zh-Hant"),
        LanguageRow("英语（英国）", "English (UK)", null),
        LanguageRow("英语（澳大利亚）", "English (Australia)", null),
        LanguageRow("英语（加拿大）", "English (Canada)", null),
        LanguageRow("英语（美国）", "English (US)", null),
        LanguageRow("南非荷兰语", "Afrikaans", null),
        LanguageRow("印度尼西亚语", "Bahasa Indonesia", null),
        LanguageRow("马来语", "Bahasa Melayu", null),
        LanguageRow("西班牙语", "Español", null),
        LanguageRow("法语", "Français", null),
        LanguageRow("德语", "Deutsch", null),
        LanguageRow("日语", "日本語", null),
        LanguageRow("韩语", "한국어", null),
        LanguageRow("葡萄牙语", "Português", null),
        LanguageRow("意大利语", "Italiano", null),
        LanguageRow("荷兰语", "Nederlands", null),
        LanguageRow("阿拉伯语", "العربية", null),
    )

    fun filterLanguages(query: String): List<LanguageRow> {
        val needle = query.trim()
        if (needle.isEmpty()) return languages
        return languages.filter { it.title.contains(needle) || it.subtitle.contains(needle) }
    }

    /** 16 稿语言行旗帜 emoji（按行标题）。 */
    fun languageFlag(title: String): String = languageFlags[title] ?: "🌐"

    val languageFlags = mapOf(
        "简体中文" to "🇨🇳", "繁体中文" to "🇨🇳",
        "英语（英国）" to "🇬🇧", "英语（澳大利亚）" to "🇦🇺", "英语（加拿大）" to "🇨🇦",
        "英语（美国）" to "🇺🇸", "南非荷兰语" to "🇿🇦", "印度尼西亚语" to "🇮🇩",
        "马来语" to "🇲🇾", "西班牙语" to "🇪🇸", "法语" to "🇫🇷", "德语" to "🇩🇪",
        "日语" to "🇯🇵", "韩语" to "🇰🇷", "葡萄牙语" to "🇵🇹", "意大利语" to "🇮🇹",
        "荷兰语" to "🇳🇱", "阿拉伯语" to "🇸🇦",
    )

    fun filterCountries(query: String): List<String> {
        val needle = query.trim()
        if (needle.isEmpty()) return countries
        return countries.filter { it.contains(needle) }
    }

    /** 12 稿国家行旗帜 emoji（与 [countries] 同序）。 */
    fun countryFlag(name: String): String = countryFlags[name] ?: "🌐"

    val countryFlags = mapOf(
        "阿富汗" to "🇦🇫", "阿尔巴尼亚" to "🇦🇱", "阿尔及利亚" to "🇩🇿", "安道尔" to "🇦🇩",
        "安哥拉" to "🇦🇴", "阿根廷" to "🇦🇷", "亚美尼亚" to "🇦🇲", "澳大利亚" to "🇦🇺",
        "奥地利" to "🇦🇹", "阿塞拜疆" to "🇦🇿", "巴哈马" to "🇧🇸", "巴林" to "🇧🇭",
        "孟加拉国" to "🇧🇩", "比利时" to "🇧🇪", "巴西" to "🇧🇷", "加拿大" to "🇨🇦",
        "中国" to "🇨🇳", "中国香港" to "🇭🇰", "中国澳门" to "🇲🇴", "中国台湾" to "🇹🇼",
        "法国" to "🇫🇷", "德国" to "🇩🇪", "日本" to "🇯🇵", "韩国" to "🇰🇷",
        "美国" to "🇺🇸", "英国" to "🇬🇧",
    )

    fun filterSchools(query: String): List<SchoolDemo> {
        val needle = query.trim()
        if (needle.isEmpty()) return schools
        return schools.filter { it.name.contains(needle) || it.address.contains(needle) }
    }

    val favorites = listOf(
        Favorite("龙", "30 天"),
        Favorite("海豚", "2 天"),
        Favorite("小鸡", "1 天"),
    )

    val badges = listOf(
        Badge("最长连续学习", "2 天"),
        Badge("知识卡", "29 张"),
        Badge("皇冠", "0 枚"),
    )
}

internal enum class MeTab { Activity, Data, Packs, School }

internal enum class MePlace {
    Root,
    Notice,
    Edit,
    Settings,
    Contact,
    Account,
    Creator,
    Security,
    SecurityBound,
    Delete,
    Shop,
}

internal enum class MeSheet {
    None,
    Avatar,
    Name,
    Age,
    Country,
    School,
    Grade,
    Language,
    Type,
    Phone,
    AddEmail,
    EditEmail,
    EmailSent,
    AddPassword,
    ChangePassword,
    ForgotPassword,
    Delete,
}

internal enum class TypeSize { Small, Default, Large, Extra }

internal data class ProfileFill(val nickname: String, val avatarSlug: String?, val age: String)

internal data class StepFill(val stepId: String, val status: String, val answer: String?)

internal data class DemoPack(val title: String, val cards: String)

internal data class SchoolDemo(val name: String, val address: String, val classmates: String, val mark: String)

internal data class LanguageRow(val title: String, val subtitle: String, val code: String?)

internal data class Favorite(val name: String, val days: String)

internal data class Badge(val name: String, val detail: String)

/**
 * 我的首页固定顶栏「昵称 ↔ 小头像 + 昵称」交叉淡入淡出（参考附件 4d1edb02）：
 * 页面上滑到大头像顶缘被固定顶栏遮挡（scroll > 头像顶缘 − 顶栏底缘）开始淡入小头像+昵称，
 * 继续上滑 [FADE_RANGE_DP] 后完全切换；滑回露出头像时反向淡出恢复。
 */
internal object MeCompactHeader {
    /** 过渡区间（滚动设计 dp）。 */
    const val FADE_RANGE_DP = 16f

    /** 进度：0 = 未遮挡（纯昵称），1 = 头像被顶栏遮挡（小头像 + 昵称）。 */
    fun alpha(scrollPx: Float, avatarTopPx: Float, barBottomPx: Float, fadeRangePx: Float): Float {
        val start = avatarTopPx - barBottomPx
        if (fadeRangePx <= 0f) return if (scrollPx > start) 1f else 0f
        return ((scrollPx - start) / fadeRangePx).coerceIn(0f, 1f)
    }
}

internal data class ShellAccount(
    val coins: Long?,
    val userId: String,
    val nickname: String,
    val avatarSlug: String?,
    val age: String,
    val locale: String,
    val regionCode: String,
    val authMessage: String? = null,
) {
    companion object {
        fun empty() = ShellAccount(null, "", "", null, "", "", "")
    }
}
