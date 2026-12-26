package cn.com.qlutch.app.home

import dev.qlutch.contract.ConversationItem
import dev.qlutch.contract.FriendPkItem
import dev.qlutch.contract.FriendsRecentItem
import dev.qlutch.contract.HomeSnapshot
import dev.qlutch.contract.KnowledgePackSummary
import dev.qlutch.contract.OnlineChallengeItem
import dev.qlutch.contract.StudyContinueItem
import java.time.Instant
import java.time.format.DateTimeParseException

/**
 * Home shell rules shared by the three apps. Hide 「线上挑战」 only when that
 * list is empty. 「向好友发起 PK」 keeps its title and empty copy. Countdown
 * fill comes from server remaining_seconds over a 10 second window. A card
 * whose remaining seconds are already zero, or whose expires_at is not after
 * server_time, is not drawn. The device clock is not consulted.
 *
 * Bridge sample numbers are only used by [bridgeFrames], and those frames
 * carry a banner that they are not an account settlement.
 */
object HomeRules {
    const val ORIGIN_SERVER = "server"
    const val ORIGIN_UNAVAILABLE = "unavailable"
    const val ORIGIN_BRIDGE = "bridge"
    const val INVITE_WINDOW_SECONDS = 10
    const val FLOAT_PERIOD_MS = 4000
    const val FLOAT_AMPLITUDE_PX = 20
    const val CANVAS_WIDTH = 1920f
    const val CANVAS_HEIGHT = 1080f
    /** Bridge board width for 接着练 / 线上挑战. Sizes scale with the phone width. */
    const val BOARD_WIDTH = 382f
    const val STUDY_SLOT_WIDTH = 358f
    const val CONTINUE_SHIFT_PX = 198
    const val TRACK_PX = 358f
    const val FILL_DEFAULT = 232.7f / TRACK_PX
    const val FILL_MID = 179f / TRACK_PX
    const val PLACEHOLDER = "占位"
    const val BANNER_UNAVAILABLE = "占位：首页接口不可用，这些数字不是账户结算"
    const val BANNER_BRIDGE = "稿面对照，不是账户结算"
    const val EMPTY_CONTINUE = "还没有进行中的练习"
    const val EMPTY_PK = "还没有好友，邀请后就可以一起 PK"
    const val EMPTY_RECENT = "好友还没有最近练习"
    const val EMPTY_PACKS = "还没有知识包，先导入一份教材"
    const val EMPTY_TALKS = "还没有对话"
    const val TITLE_ONLINE = "线上挑战"
    const val TITLE_PK = "向好友发起 PK"
    const val CTA_PREVIEW = "接受邀约"

    /** Home "+" circle and the bottom search chip. Each glyph is half its parent. */
    const val ADD_PARENT = 40f
    const val SEARCH_PARENT = 44f
    const val GLYPH_PARENT_FRACTION = 0.5f

    fun glyphHeight(parent: Float): Float = parent * GLYPH_PARENT_FRACTION

    /** Design pixels on the 382-wide Bridge board, scaled to the phone width. */
    fun boardUnit(screenWidthDp: Float, designPx: Float): Float {
        return designPx * screenWidthDp / BOARD_WIDTH
    }

    fun inviteFill(remainingSeconds: Int): Float {
        val left = remainingSeconds.coerceAtLeast(0)
        return (1f - left.toFloat() / INVITE_WINDOW_SECONDS).coerceIn(0f, 1f)
    }

    fun inviteVisible(remainingSeconds: Int, expiresAt: String, serverTime: String): Boolean {
        if (remainingSeconds <= 0) return false
        val expires = parseInstant(expiresAt) ?: return true
        val server = parseInstant(serverTime) ?: return true
        return expires.isAfter(server)
    }

    /**
     * Vertical offset of the whole character layer. Each half of the 4s loop
     * uses CSS ease-in-out, cubic-bezier(0.42, 0, 0.58, 1): rest at 0% and
     * 100%, peak translateY(-amplitude) at 50%. [amplitudePx] is canvas pixels
     * unless the caller passes [floatAmplitudeForSlot].
     */
    fun floatOffsetPx(elapsedMs: Long, amplitudePx: Float = FLOAT_AMPLITUDE_PX.toFloat()): Float {
        val period = FLOAT_PERIOD_MS.toLong()
        var elapsed = elapsedMs % period
        if (elapsed < 0) elapsed += period
        val half = period / 2
        val rising = elapsed <= half
        val u = if (rising) elapsed.toDouble() / half else (elapsed - half).toDouble() / half
        val eased = easeInOut(u)
        val progress = if (rising) eased else 1.0 - eased
        return (-amplitudePx * progress).toFloat()
    }

    fun floatAmplitudeForSlot(slotWidth: Float): Float = FLOAT_AMPLITUDE_PX * slotWidth / CANVAS_WIDTH

    fun studyPlacement(slotWidth: Float): StudyPlacement {
        val scale = slotWidth / CANVAS_WIDTH
        return StudyPlacement(
            slotWidth = slotWidth,
            slotHeight = CANVAS_HEIGHT * scale,
            characterX = 142f * scale,
            characterY = 166f * scale,
            characterW = 807f * scale,
            characterH = 784f * scale,
            letteringX = 1077f * scale,
            letteringY = 224f * scale,
            letteringW = 743f * scale,
            letteringH = 249f * scale,
            letteringInkBottom = 465f * scale,
            boardTop = 509f * scale,
        )
    }

    /** CSS ease-in-out. Solves cubic-bezier(0.42, 0, 0.58, 1) for y at x. */
    private fun easeInOut(x: Double): Double {
        if (x <= 0.0) return 0.0
        if (x >= 1.0) return 1.0
        var t = x
        repeat(8) {
            val xEst = cubicBezier(t, 0.42, 0.58)
            val dx = cubicBezierDerivative(t, 0.42, 0.58)
            if (dx == 0.0) return@repeat
            t = (t - (xEst - x) / dx).coerceIn(0.0, 1.0)
        }
        return cubicBezier(t, 0.0, 1.0)
    }

    private fun cubicBezier(t: Double, c1: Double, c2: Double): Double {
        val u = 1.0 - t
        return 3.0 * u * u * t * c1 + 3.0 * u * t * t * c2 + t * t * t
    }

    private fun cubicBezierDerivative(t: Double, c1: Double, c2: Double): Double {
        val u = 1.0 - t
        return 3.0 * u * u * c1 + 6.0 * u * t * (c2 - c1) + 3.0 * t * t * (1.0 - c2)
    }

    fun crystalArcColor(state: String?, percent: Int): String? {
        val resolved = when (state) {
            "unlearned", "dusty", "half_cleared", "mastered" -> state
            else -> when {
                percent <= 0 -> "unlearned"
                percent < 40 -> "dusty"
                percent < 100 -> "half_cleared"
                else -> "mastered"
            }
        }
        return when (resolved) {
            "dusty" -> "#8E84B8"
            "half_cleared" -> "#6C5CE7"
            "mastered" -> "#00BFA6"
            else -> null
        }
    }

    fun relativeLabel(lastIso: String, nowIso: String): String {
        val last = parseInstant(lastIso) ?: return "时间待定"
        val now = parseInstant(nowIso) ?: return "时间待定"
        val seconds = (now.epochSecond - last.epochSecond).coerceAtLeast(0)
        return when {
            seconds < 60 -> "刚刚"
            seconds < 3600 -> "${seconds / 60}分钟前"
            seconds < 86400 -> "${seconds / 3600}小时前"
            else -> "${seconds / 86400}天前"
        }
    }

    fun unavailable(): HomePresentation = HomePresentation(
        origin = ORIGIN_UNAVAILABLE,
        banner = BANNER_UNAVAILABLE,
        coins = PLACEHOLDER,
        practice = PLACEHOLDER,
        friends = PLACEHOLDER,
        showOnline = false,
        continueEmpty = EMPTY_CONTINUE,
        pkEmpty = EMPTY_PK,
        recentEmpty = EMPTY_RECENT,
        recentSeeAll = true,
        packsEmpty = EMPTY_PACKS,
        talksEmpty = EMPTY_TALKS,
        talksSeeAll = true,
        userLabel = "当前用户",
        frameId = "unavailable",
    )

    fun fromSnapshot(snapshot: HomeSnapshot): HomePresentation {
        val invites = snapshot.online_challenges.items
            .filter { inviteVisible(it.remaining_seconds.toInt(), it.expires_at, snapshot.server_time) }
            .map { it.toCard() }
        val continues = snapshot.study_continue.items.map { it.toCard() }
        val pk = snapshot.friend_pk.items.map { it.toCard() }
        val recent = snapshot.friends_recent.items.map { it.toCard() }
        val progress = snapshot.study_continue.items.associate { item ->
            item.pack_id to item.progress_percent.toInt().coerceIn(0, 100)
        }
        val packs = snapshot.knowledge_packs.items.map { it.toCard(progress[it.pack_id] ?: 0) }
        val talks = snapshot.conversations.items.map { it.toCard(snapshot.server_time) }
        return HomePresentation(
            origin = ORIGIN_SERVER,
            banner = "",
            coins = snapshot.wallet.coins.toString(),
            practice = "还可练 ${snapshot.practice.remaining_today}",
            friends = "${snapshot.social.friend_count} 好友",
            continues = continues,
            continueEmpty = if (continues.isEmpty()) EMPTY_CONTINUE else null,
            showOnline = invites.isNotEmpty(),
            invites = invites,
            pk = pk,
            pkEmpty = if (pk.isEmpty()) EMPTY_PK else null,
            recent = recent,
            recentEmpty = if (recent.isEmpty()) EMPTY_RECENT else null,
            recentSeeAll = recent.isEmpty(),
            packs = packs,
            packsEmpty = if (packs.isEmpty()) EMPTY_PACKS else null,
            talks = talks,
            talksEmpty = if (talks.isEmpty()) EMPTY_TALKS else null,
            talksSeeAll = talks.isEmpty(),
            userLabel = "当前用户",
            frameId = "server",
        )
    }

    fun bridgeFrames(): List<HomePresentation> {
        val populated = populatedBridge(FILL_DEFAULT, showOnline = true, shift = 0, id = "default")
        val empty = unavailable().copy(
            origin = ORIGIN_BRIDGE,
            banner = BANNER_BRIDGE,
            coins = "1280",
            practice = "还可练 3",
            friends = "0 好友",
            frameId = "empty",
        )
        val sidebar = populated.copy(drawer = true, frameId = "sidebar", userLabel = "小树")
        val mid = populated.copy(
            frameId = "invite-50",
            invites = listOf(sampleInvite(FILL_MID)),
        )
        val full = populated.copy(
            frameId = "invite-100",
            invites = listOf(sampleInvite(1f)),
        )
        val gone = populated.copy(frameId = "invite-gone", showOnline = false, invites = emptyList())
        val shifted = populated.copy(frameId = "continue-second", continueOffset = CONTINUE_SHIFT_PX)
        return listOf(populated, empty, sidebar, mid, full, gone, shifted)
    }

    private fun populatedBridge(fill: Float, showOnline: Boolean, shift: Int, id: String): HomePresentation {
        return HomePresentation(
            origin = ORIGIN_BRIDGE,
            banner = BANNER_BRIDGE,
            coins = "1280",
            practice = "还可练 3",
            friends = "1 好友",
            continues = listOf(
                ContinueCard("量子力学入门", "练习 · 力学", 55, "half_cleared", HomeArt.crystalQuantum),
                ContinueCard("英语词汇", "练习 · 词汇", 20, "dusty", HomeArt.crystalVocab),
            ),
            showOnline = showOnline,
            invites = if (showOnline) listOf(sampleInvite(fill)) else emptyList(),
            pk = listOf(
                PkCard("小林", "英语词汇", HomeArt.avatarLin),
                PkCard("小周", "量子力学入门", HomeArt.avatarZhou),
            ),
            recent = listOf(RecentCard("碳水化合物与脂质", "小周", 55, HomeArt.avatarZhou)),
            packs = listOf(PackCard("pack_bridge", "量子力学入门", "18 考点", true, PACK_BAR_DEFAULT, 0)),
            talks = listOf(TalkCard("讲解「量子力学入门」", "2天前", HomeArt.chat)),
            continueOffset = shift,
            userLabel = "小树",
            frameId = id,
        )
    }

    private fun sampleInvite(fill: Float) = InviteCard("阿南", "金字塔原理", fill, HomeArt.avatarAnan)

    private fun parseInstant(value: String): Instant? {
        return try {
            Instant.parse(value)
        } catch (_: DateTimeParseException) {
            null
        }
    }
}

data class HomePresentation(
    val origin: String,
    val banner: String,
    val coins: String,
    val practice: String,
    val friends: String,
    val continues: List<ContinueCard> = emptyList(),
    val continueEmpty: String? = null,
    val showOnline: Boolean = false,
    val invites: List<InviteCard> = emptyList(),
    val pk: List<PkCard> = emptyList(),
    val pkEmpty: String? = null,
    val recent: List<RecentCard> = emptyList(),
    val recentEmpty: String? = null,
    val recentSeeAll: Boolean = false,
    val packs: List<PackCard> = emptyList(),
    val packsEmpty: String? = null,
    val talks: List<TalkCard> = emptyList(),
    val talksEmpty: String? = null,
    val talksSeeAll: Boolean = false,
    val continueOffset: Int = 0,
    val drawer: Boolean = false,
    val userLabel: String = "当前用户",
    val frameId: String = "",
)

data class ContinueCard(
    val title: String,
    val activity: String,
    val percent: Int,
    val state: String?,
    val image: String,
    /** 来源知识包 id：选择课程弹框「继续学」卡片点击后据此打开对应知识包。 */
    val packId: String = "",
    /** pack or course */
    val kind: String = "pack",
    val courseId: String = "",
    val nodeId: String = "",
)

data class InviteCard(
    val name: String,
    val title: String,
    val fill: Float,
    val avatar: String,
)

data class PkCard(val name: String, val title: String, val avatar: String)

data class RecentCard(val title: String, val name: String, val percent: Int, val avatar: String)

data class PackCard(
    val packId: String,
    val title: String,
    val points: String,
    val mapReady: Boolean,
    val colorHex: String,
    val progressPercent: Int,
)

data class TalkCard(val title: String, val whenLabel: String, val image: String, val sessionId: String = "")

data class StudyPlacement(
    val slotWidth: Float,
    val slotHeight: Float,
    val characterX: Float,
    val characterY: Float,
    val characterW: Float,
    val characterH: Float,
    val letteringX: Float,
    val letteringY: Float,
    val letteringW: Float,
    val letteringH: Float,
    val letteringInkBottom: Float,
    val boardTop: Float,
) {
    val letteringGapAboveBoard: Float get() = boardTop - letteringInkBottom
}

private fun StudyContinueItem.toCard() = ContinueCard(
    title,
    activity_label ?: "",
    progress_percent.toInt().coerceIn(0, 100),
    crystal_state,
    HomeArt.crystalQuantum,
    pack_id,
    kind = item_kind.ifBlank { "pack" },
    courseId = course_id.orEmpty(),
    nodeId = node_id.orEmpty(),
)

private fun OnlineChallengeItem.toCard() = InviteCard(
    initiator.display_name,
    title,
    HomeRules.inviteFill(remaining_seconds.toInt()),
    HomeArt.avatarAnan,
)

private fun FriendPkItem.toCard() = PkCard(peer.display_name, title, HomeArt.avatarLin)

private fun FriendsRecentItem.toCard() = RecentCard(
    title,
    peer.display_name,
    (progress_percent ?: 0L).toInt().coerceIn(0, 100),
    HomeArt.avatarZhou,
)

private fun KnowledgePackSummary.toCard(progress: Int) = PackCard(
    pack_id,
    title.ifBlank { "未命名知识包" },
    examPointLabel(exam_point_count),
    map_ready,
    PACK_BAR_DEFAULT,
    progress.coerceIn(0, 100),
)

private fun ConversationItem.toCard(nowIso: String) = TalkCard(
    title,
    HomeRules.relativeLabel(last_activity_at, nowIso),
    HomeArt.chat,
)

/**
 * Shared bottom tab, design width 390.
 * [tabDesignDp] is the only conversion: design px × min(contentWidth, 430) / 390.
 *
 * The white disc stays centered on the island. Side icons are placed by the
 * tight alpha bounds of each cutout (alpha > 16 on the locked 1024² PNG), so
 * the four gaps between visible edges match and the two side margins match.
 * The center edge is the 56 disc, not the book glyph inside it.
 *
 * The selected mark sits [markGap] below the lowest of those bottoms (the disc
 * bottom counts for the center). Every state uses that same y.
 */
internal object TabBarSpec {
    const val designWidth = 390f
    const val scaleCap = 430f
    const val frameWidth = 390f
    const val frameHeight = 81.6f
    const val islandWidth = 358f
    const val islandHeight = 54.4f
    const val islandX = 16f
    const val islandY = 14.4f
    const val islandRadius = 27.2f
    const val componentBottom = 12.8f
    const val islandShadowRadius = 20f
    const val islandShadowY = 6f
    const val bumpDiameter = 56f
    const val bumpY = 1.6f
    const val bumpShadowRadius = 10f
    const val bumpShadowY = 2f
    const val bumpIcon = 49.6f
    const val bumpIconTop = 8.8f
    /** 底部 tab 上方渐隐区高度（设计 px）：背景从透明渐变到当前页面底色，内容滚到悬空 tab 下方时渐隐，不再割裂。 */
    const val FOOTER_FADE = 32f
    const val markWidth = 16f
    const val markHeight = 2.4f
    const val markRadius = 1.2f
    const val markGap = 4f
    const val source = 1024f
    // 第 2 个（Live）为摇杆 3bca…（ink 528×774）：glyphSize/glyphY 按其 ink 反算，使可见 ink 高 = 第 1 个（首页）
    // 的可见 ink 高（(924−100)×38.13/1024 = 30.683）→ 40.59×774/1024 = 30.680，ink 顶缘 7.30+125×40.59/1024 = 12.255（= 首页 12.254）。
    val glyphSize = floatArrayOf(38.13f, 40.59f, 0f, 46.93f, 48.38f)
    val glyphY = floatArrayOf(8.53f, 7.30f, 0f, 4.53f, 3.41f)

    // Exclusive pixel bounds of opaque ink. Center is unused; the disc is the edge.
    val inkLeft = intArrayOf(82, 248, 0, 109, 173)
    val inkTop = intArrayOf(100, 125, 0, 184, 108)
    val inkRight = intArrayOf(943, 776, 0, 917, 852)
    val inkBottom = intArrayOf(924, 899, 0, 841, 917)

    /** 可见 ink 高度（island 设计 px）：第 1、2 个按同一高度对齐（摇杆 = 首页图标）。 */
    fun visibleHeight(index: Int): Float = (inkBottom[index] - inkTop[index]) * glyphSize[index] / source

    fun visibleWidth(index: Int): Float {
        if (index == 2) return bumpDiameter
        return (inkRight[index] - inkLeft[index]) * glyphSize[index] / source
    }

    private fun freeLeft(): Float =
        islandWidth / 2f - bumpDiameter / 2f - visibleWidth(0) - visibleWidth(1)

    private fun freeRight(): Float =
        islandWidth / 2f - bumpDiameter / 2f - visibleWidth(3) - visibleWidth(4)

    /** Island-relative inset from either inner edge to the outer visible ink. */
    fun sideMargin(): Float = (freeLeft() + freeRight()) / 6f

    fun gapLeft(): Float = (freeLeft() - sideMargin()) / 2f

    fun gapRight(): Float = (freeRight() - sideMargin()) / 2f

    /** Island-relative left of the visible edge. Index 2 is the white disc. */
    fun visibleLeft(index: Int): Float {
        val circleLeft = (islandWidth - bumpDiameter) / 2f
        return when (index) {
            0 -> sideMargin()
            1 -> sideMargin() + visibleWidth(0) + gapLeft()
            2 -> circleLeft
            3 -> circleLeft + bumpDiameter + gapRight()
            4 -> circleLeft + bumpDiameter + gapRight() + visibleWidth(3) + gapRight()
            else -> error("tab $index")
        }
    }

    /** Island-relative left of the cutout box. The transparent padding sits left of the ink. */
    fun imageLeft(index: Int): Float {
        require(index != 2)
        return visibleLeft(index) - inkLeft[index] * glyphSize[index] / source
    }

    /** Component-relative bottom of the visible edge. Index 2 is the disc bottom. */
    fun visibleBottom(index: Int): Float {
        if (index == 2) return bumpY + bumpDiameter
        return islandY + glyphY[index] + inkBottom[index] * glyphSize[index] / source
    }

    /** Component-relative center of the visible edge. */
    fun visibleCenter(index: Int): Float =
        islandX + visibleLeft(index) + visibleWidth(index) / 2f

    fun lowestVisibleBottom(): Float = (0..4).maxOf { visibleBottom(it) }

    /** Component-relative left of the 16-wide mark, centered on the visible icon. */
    fun markLeftFor(index: Int): Float = visibleCenter(index) - markWidth / 2f

    /**
     * Distance from the component bottom to the mark bottom. Same for every
     * slot, so the center disc cannot lift the mark.
     */
    fun markBottomInset(): Float = frameHeight - markTop(0) - markHeight

    fun markTop(index: Int): Float {
        require(index in 0..4)
        return lowestVisibleBottom() + markGap
    }

    /** Gap from the visible right of [left] to the visible left of [right]. */
    fun edgeGap(left: Int, right: Int): Float =
        visibleLeft(right) - (visibleLeft(left) + visibleWidth(left))
}

internal object TabIconLayout {
    const val pressDiameter = 53.6f

    fun imageCenterX(index: Int): Float =
        TabBarSpec.imageLeft(index) + TabBarSpec.glyphSize[index] / 2f

    fun imageCenterY(index: Int): Float =
        TabBarSpec.glyphY[index] + TabBarSpec.glyphSize[index] / 2f

    fun pressCircleLeft(index: Int): Float = imageCenterX(index) - pressDiameter / 2f

    fun pressCircleRight(index: Int): Float = imageCenterX(index) + pressDiameter / 2f

    fun pressCircleTop(index: Int): Float = imageCenterY(index) - pressDiameter / 2f
}

/**
 * The only design-pixel conversion for the shared bottom tab.
 * factor = min(contentWidth, 430) / 390. At 390 wide, 1 design pixel = 1 dp.
 * A non-positive width uses 390 so the first frame does not collapse.
 * Do not multiply the result by density or a font scale.
 */
internal fun tabScale(contentWidthDp: Float): Float {
    val safe = if (contentWidthDp.isFinite() && contentWidthDp > 0f) contentWidthDp else TabBarSpec.designWidth
    val capped = if (safe > TabBarSpec.scaleCap) TabBarSpec.scaleCap else safe
    return capped / TabBarSpec.designWidth
}

internal fun tabDesignDp(designPx: Float, contentWidthDp: Float): Float = designPx * tabScale(contentWidthDp)

object HomeArt {
    const val coin = "82df80522c20b06fd7988e3da2e4c2ec4d78f139"
    const val map = "a1a5b23c12d3a9077a13a2e4ad15888e99059b2e"
    const val character = "e2ca6590a03c2884b849e71577e903d5dbe1ac86"
    const val lettering = "f11531856037986e6a614d743e06c457965813d9"
    const val crystalQuantum = "8fda5b37ab4cea088a3bb278ff101b75efbcfa91"
    const val crystalVocab = "8e27e2bc92a59d61ae581f6988f90af1c493646c"
    const val avatarAnan = "f6e3537bc60f2c3496ebba88a5c7294ee1bdc27a"
    const val joystick = "3bca0c12ba8e9ac14cd1b9e2518ab589e3ad942a"
    const val avatarLin = "462e1707b824012d5a551e5295da2c21475360a9"
    const val avatarZhou = "8ba9bd54ced9c250776c8d22fedc215cf13d8231"
    const val pack = "eb337d8e347cf13157181645938a8b3f4affba08"
    const val chat = "81e5b41a6107990cdf25f88f3132f891cb630b8f"
    const val fabGamepad = "bf95226a365a1b8d5e995f5a7b2bbff831ed46c1"
    const val livePk = "acca67e209a08a73d66cb1e2a49bbda6db496dd9"
    const val wave = "46b9320985fcb6fcbbbf5ebec6fa4f2a72462157"
    const val pkChat = "7a451af7829688c7143ffb75b1d164f195866f96"
    const val tabHome = "8ea0508bbe1f6e1f0647d5777ed87cb5667e5d53"
    /** 底部 Tab 第二个（Live）：摇杆图标（3bca…，与首页/知识包卡的摇杆同一张；原刷题书本图标 acca… 已替换）。 */
    const val tabPractice = "3bca0c12ba8e9ac14cd1b9e2518ab589e3ad942a"
    const val tabPk = "49de48c16b816206a89237b46541430db82d6b7e"
    const val tabFriends = "c8db8e573889665fad2420d3a6588512bfea8498"
    const val tabMe = "464f6ee06cbf30d6aca59a0926319f0b390af797"
    const val sidebarAvatar = "0439dfd9f8b0a8991894aea6a213f010515d6eee"
    const val wordmark = "7866c0fdad9eb55d70e77d4196b111c998fb6d18"
}
