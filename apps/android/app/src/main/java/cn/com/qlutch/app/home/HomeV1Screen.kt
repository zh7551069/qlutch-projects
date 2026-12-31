package cn.com.qlutch.app.home

import cn.com.qlutch.app.chat.AiChatActivity
import cn.com.qlutch.app.chat.LocalChatSessions

import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import cn.com.qlutch.app.ui.PublicTone
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import cn.com.qlutch.app.ApiConfig
import cn.com.qlutch.app.R
import cn.com.qlutch.app.flow.ApiOutcome
import cn.com.qlutch.app.flow.FlowLogic
import cn.com.qlutch.app.flow.HttpIdentityApi
import cn.com.qlutch.app.flow.WaitScreen
import cn.com.qlutch.app.shell.PendingToast
import cn.com.qlutch.app.shell.ShellCopy
import cn.com.qlutch.app.ui.ActionButton
import cn.com.qlutch.app.ui.ActionButtonType
import cn.com.qlutch.app.ui.ChallengeCard
import cn.com.qlutch.app.ui.ChallengeFriendCard
import cn.com.qlutch.app.ui.ChallengeMode
import cn.com.qlutch.app.ui.CircleIconButton
import cn.com.qlutch.app.ui.CircleIconKind
import cn.com.qlutch.app.ui.CircleIconMark
import cn.com.qlutch.app.ui.PhosphorIcon
import cn.com.qlutch.app.ui.ResourceChip
import cn.com.qlutch.app.ui.ResourceChipKind
import cn.com.qlutch.app.ui.showCapsule
import cn.com.qlutch.app.ui.FacetedProgressRing
import cn.com.qlutch.app.ui.FacetedProgressRingMath
import cn.com.qlutch.app.ui.PublicIcon
import cn.com.qlutch.app.ui.drawPhosphor
import cn.com.qlutch.app.ui.PublicIconMark
import cn.com.qlutch.app.ui.PublicRaster
import cn.com.qlutch.app.ui.PublicRasterImage
import cn.com.qlutch.app.ui.PublicSidebar
import cn.com.qlutch.app.ui.SearchCapsule
import cn.com.qlutch.app.ui.SidebarEntry
import cn.com.qlutch.app.shell.WalletCoinsCenter

/**
 * New home for Bridge frame 859:2, excluding the bottom tab.
 * Bands stack in a column. Horizontal rows clip; each card keeps its design width.
 * Scale is computed once from the screen width and passed down.
 */

private val ink: Color
    @androidx.compose.runtime.Composable get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else Color(0xFF121727)
private val inkSoft: Color
    @androidx.compose.runtime.Composable get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else Color(0xFF131723)
private val meta: Color
    @androidx.compose.runtime.Composable get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.muted else Color(0xFF3C434C)
private val seeAll: Color
    @androidx.compose.runtime.Composable get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else Color(0xFF161925)
private val placeholder: Color
    @androidx.compose.runtime.Composable get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.muted else Color(0xFF6A7483)
private val paper: Color
    @androidx.compose.runtime.Composable get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color(0xFFFFFFFF)
private val cardShadow = Color(0xFF121727)
private val lime = Color(0xFFA3E636)
private val indigo = Color(0xFF818CF8)
private val blush = Color(0xFFFEE6F6)
private val progressTrack = Color(0xFFECEAFF)
private val progressFill = Color(0xFF7C3AF1)
private val badgePurple = Color(0xFF7B3BEA)
private val fabGround = Color(0xFF10172A)
private val hairline = Color(0xFFE5E8ED)
private val dotInk = Color(0xFF121729)
private val liveTitleInk: Color
    @androidx.compose.runtime.Composable get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else Color(0xFF10152B)
private val liveMetaInk: Color
    @androidx.compose.runtime.Composable get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.muted else Color(0xFF6C7580)
private val liveDot = Color(0xFF17A34C)
private val regular = FontFamily(Font(R.font.noto_sans_sc_regular))
private val medium = FontFamily(Font(R.font.noto_sans_sc_medium, FontWeight.Medium))
private val semi = FontFamily(Font(R.font.noto_sans_sc_semibold, FontWeight.SemiBold))

private const val SEE_ALL = "查看全部只留入口，落地页不在本包"
private const val LEARN_NOTE = "我想学入口已留，搜索结果页不在本包"
private const val SEARCH_NOTE = "搜索入口已留，结果页不在本包"
private const val JOIN_NOTE = "加入游戏只留入口，对局不在本包"
private const val PACK_MENU_NOTE = "知识包操作只留入口，管理面板不在本包"

private data class V1Slide(val title: String, val meta: String, val image: String, val id: String = "", val percent: Int = 0, val kind: String = "pack", val courseId: String = "", val nodeId: String = "", val sessionId: String = "")

private data class V1Pack(val id: String, val title: String, val meta: String, val bar: Color, val progressPercent: Int)

private val pageLight = Color(0xFFF2F5F7)

@Composable
internal fun HomeV1Screen(
    accessToken: String,
    bottomInset: Dp,
    onDrawerChange: (Boolean) -> Unit,
    onImportChange: (Boolean) -> Unit,
    onSchoolChange: (Boolean) -> Unit,
    onBeginLearn: () -> Unit,
    onOpenStreakCalendar: () -> Unit = {},
    onOpenShop: () -> Unit = {},
    onOpenLive: () -> Unit = {},
    onOpenPack: (String) -> Unit,
    onContinuePractice: (String) -> Unit = onOpenPack,
    onContinueCourse: (packId: String, courseId: String, nodeId: String) -> Unit = { _, _, _ -> },
    onOpenChatSession: (String) -> Unit = {},
    onOpenSettings: () -> Unit,
    onAuthExpired: (String) -> Unit,
    pendingImport: ImportEntry? = null,
    onPendingImportConsumed: () -> Unit = {},
    showFab: Boolean = true,
    onRecordingChange: (Boolean) -> Unit = {},
    expandResetToken: Int = 0,
) {
    val context = LocalContext.current
    val screen = LocalConfiguration.current.screenWidthDp.toFloat()
    val scale = HomeV1Spec.scale(screen)
    val d = { px: Float -> (px * scale).dp }
    // 切 tab 回来页面会被重建：先用进程内缓存同步回填上次快照（不再弹骨架屏），同时在后台照常发请求静态刷新。
    val cachedHome = remember(accessToken) { HomeV1Cache.peek(accessToken) }
    var view by remember { mutableStateOf(cachedHome?.first ?: HomeRules.unavailable()) }
    // 仅首次加载（无缓存）时盖骨架屏；拿到第一次结果（Ready/Down）后撤掉，之后回前台刷新、切 tab 回来都不再盖。
    var initialLoading by remember { mutableStateOf(cachedHome == null) }
    var knownPacks by remember { mutableStateOf(cachedHome?.second ?: emptyList<KnownPack>()) }
    var schoolName by remember { mutableStateOf("") }
    var reload by remember { mutableIntStateOf(0) }
    var drawer by remember { mutableStateOf(false) }
    var schoolOpen by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
        fun flash(text: String) {
            notice = text
            cn.com.qlutch.app.ui.showCapsule(text)
        }
    var importEntry by remember { mutableStateOf<ImportEntry?>(null) }
    var recording by remember { mutableStateOf<KnownPack?>(null) }
    var mining by remember { mutableStateOf<MiningJobV1?>(null) }
    var miningError by remember { mutableStateOf("") }
    var miningBusy by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var expandContinue by remember { mutableStateOf(false) }
    var expandChallenge by remember { mutableStateOf(false) }
    var expandHot by remember { mutableStateOf(false) }
    var expandTalks by remember { mutableStateOf(false) }
    LaunchedEffect(expandResetToken) {
        if (expandResetToken == 0) return@LaunchedEffect
        expandContinue = false
        expandChallenge = false
        expandHot = false
        expandTalks = false
    }
    // 外部（首页右下「选择课程」弹框选了来源）请求打开导入弹层：落到已有的 ImportSheetHost 入口。
    LaunchedEffect(pendingImport) {
        val request = pendingImport ?: return@LaunchedEffect
        importEntry = request
        onPendingImportConsumed()
    }
    // 录音页打开时上报壳层，让提到壳层的首页圆钮隐藏（不再盖在录音页上）。
    LaunchedEffect(recording != null) { onRecordingChange(recording != null) }
    DisposableEffect(Unit) { onDispose { onRecordingChange(false) } }
    LaunchedEffect(drawer) { onDrawerChange(drawer) }
    LaunchedEffect(importEntry != null || mining != null) { onImportChange(importEntry != null || mining != null) }
    LaunchedEffect(schoolOpen) { onSchoolChange(schoolOpen) }
    DisposableEffect(Unit) { onDispose { onDrawerChange(false); onImportChange(false); onSchoolChange(false) } }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) reload += 1
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(accessToken) { reload += 1 }
    DisposableEffect(accessToken, reload) {
        if (reload == 0) return@DisposableEffect onDispose {}
        val requested = reload
        var current = true
        val worker = Thread {
            val next = loadHomeV1(accessToken)
            val saved = SavedSchool.read(context, accessToken)
            Handler(Looper.getMainLooper()).post {
                if (!current || requested != reload) return@post
                when (next) {
                    is HomeV1Fetch.Expired -> onAuthExpired(next.message)
                    is HomeV1Fetch.Ready -> {
                        view = next.presentation
                        knownPacks = next.packs
                        HomeV1Cache.store(accessToken, next.presentation, next.packs)
                    }
                    is HomeV1Fetch.Down -> {
                        // 刷新失败：已有内容（缓存或刚展示的数据）不动；仅首次加载时落到不可用占位，并存下结果避免下次进入又弹骨架。
                        if (initialLoading) {
                            view = next.presentation
                            HomeV1Cache.store(accessToken, next.presentation, emptyList())
                        }
                    }
                }
                schoolName = saved
                initialLoading = false
            }
        }
        worker.start()
        onDispose {
            current = false
            worker.interrupt()
        }
    }
    val continues = continueSlides(view)
    val localSessions = remember(accessToken, reload) { LocalChatSessions.list(context, cn.com.qlutch.app.AuthSession.storageKey().ifBlank { accessToken }) }
    val talks = if (localSessions.isNotEmpty()) {
        localSessions.map {
            V1Slide(it.title.ifBlank { "对话" }, "对话", HomeV1Art.chat, sessionId = it.id)
        }
    } else {
        talkSlides(view)
    }
    val packs = packRows(view)
    val walletRevision = WalletCoinsCenter.revision
    // 只响应本页仍在组合期间发生的同步。再次进入时不重放上一次商城余额。
    var seenWalletRevision by remember { mutableIntStateOf(walletRevision) }
    LaunchedEffect(walletRevision, accessToken) {
        if (walletRevision == seenWalletRevision) return@LaunchedEffect
        seenWalletRevision = walletRevision
        val synced = WalletCoinsCenter.coins
        if (walletRevision > 0 && WalletCoinsCenter.token == accessToken && synced != null) {
            view = view.copy(origin = HomeRules.ORIGIN_SERVER, coins = synced.toString())
            HomeV1Cache.updateCoins(accessToken, synced.toInt())
        }
    }
    val coins = if (view.origin == HomeRules.ORIGIN_SERVER && view.coins != HomeRules.PLACEHOLDER) view.coins else HomeV1Spec.COIN_PLACEHOLDER
    val streak = remember(accessToken) { SavedStreak.read(context, accessToken) }
    val homePage = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else pageLight
    // 侧边栏在首页列的状态栏留白里，遮罩盖不到状态栏。打开时状态栏仍用壳层色，不跟首页深色。
    val statusBand = if (drawer) androidx.compose.ui.res.colorResource(cn.com.qlutch.app.R.color.page_background) else homePage
    Box(Modifier.fillMaxSize().background(homePage).drawStatusBarBand(statusBand)) {
        val scroll = rememberScrollState()
        Box(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                Modifier
                    .width(d(HomeV1Spec.WIDTH))
                    .heightIn(min = d(HomeV1Spec.FAB_TOP_IN_CONTENT + HomeV1Spec.FAB_SIZE + 17f + 81.6f) + bottomInset),
            ) {
            val personalEmpty = HomeV1Spec.personalEmpty(continues.size, packs.size, talks.size)
            Column(
                Modifier.width(d(HomeV1Spec.WIDTH)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // 顶部资源芯片栏（含左上角打开侧边栏按钮）固定悬浮在顶部（见外层 Box 末尾），这里只留占位高度。
                Spacer(Modifier.height(d(75f)))
                Gap(9f, scale)
                HeroBand(scale)
                Gap(19.2f, scale)
                LearnBand(scale, query, { query = it }, { flash(LEARN_NOTE)}) { importEntry = ImportEntry.Plus }
                QuickBand(scale) { importEntry = it }
                if (personalEmpty) {
                    Gap(HomeV1Spec.LIVE_GAP, scale)
                    LiveEntry(scale) { flash(JOIN_NOTE)}
                    Gap(HomeV1Spec.LIVE_SEARCH_GAP, scale)
                    SearchEntry(scale) { flash(SEARCH_NOTE)}
                } else {
                    if (continues.isNotEmpty()) {
                        Gap(22f, scale)
                        SectionBand("接着学", scale) { expandContinue = true }
                        Gap(13f, scale)
                        if (expandContinue) {
                            Column(
                                Modifier.fillMaxWidth().padding(horizontal = d(HomeV1Spec.PAD)),
                                verticalArrangement = Arrangement.spacedBy(d(HomeV1Spec.CONTINUE_GAP)),
                            ) {
                                continues.forEach { slide ->
                                    ContinueSlideCard(
                                        slide,
                                        scale,
                                        fillWidth = true,
                                        onClick = {
                                            when {
                                                slide.kind == "course" && slide.courseId.isNotEmpty() ->
                                                    onContinueCourse(slide.id, slide.courseId, slide.nodeId)
                                                slide.id.isNotEmpty() -> onContinuePractice(slide.id)
                                                else -> flash(SEE_ALL)
                                            }
                                        },
                                    )
                                }
                            }
                        } else {
                            SlideBand(HomeV1Spec.CONTINUE_ROW_H, HomeV1Spec.CONTINUE_GAP, scale, continues.size) { index ->
                                val slide = continues[index]
                                ContinueSlideCard(
                                    slide,
                                    scale,
                                    onClick = {
                                        when {
                                            slide.kind == "course" && slide.courseId.isNotEmpty() ->
                                                onContinueCourse(slide.id, slide.courseId, slide.nodeId)
                                            slide.id.isNotEmpty() -> onContinuePractice(slide.id)
                                            else -> flash(SEE_ALL)
                                        }
                                    },
                                )
                            }
                        }
                    }
                    Gap(if (continues.isEmpty()) 22f else 20f, scale)
                    SectionBand("好友挑战", scale) { expandChallenge = true }
                    // 行内上下留阴影出血（10/16），此处 Gap 扣掉出血 → 标题到卡片、卡片到下一节的可见间距仍为 20。
                    Gap(HomeV1Spec.CHALLENGE_SLIDE_TOP_GAP, scale)
                    // 两张卡横滑（同高 161，参考图）：① 主动向好友发起挑战（公共组件 ChallengeFriendCard）② 好友发来的挑战邀请（ChallengeCard Online，左上角紫色角标）。
                    if (expandChallenge) {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = d(HomeV1Spec.PAD)),
                            verticalArrangement = Arrangement.spacedBy(d(HomeV1Spec.CHALLENGE_SLIDE_GAP)),
                        ) {
                            ChallengeFriendCard(
                                name = "Winston Young",
                                school = "King George V School (KGV)",
                                packName = "金字塔原理",
                                online = true,
                                ctaLabel = "开打",
                                onCta = { flash(JOIN_NOTE) },
                                onWave = { flash(JOIN_NOTE) },
                                scale = scale,
                                matchParentWidth = true,
                                avatar = { HomeV1Asset(HomeV1Art.squirrel, Modifier.fillMaxSize(), crop = true) },
                            )
                            ChallengeCard(
                                name = "Kin-Ho",
                                packName = "金字塔原理",
                                onCta = { flash(JOIN_NOTE) },
                                mode = ChallengeMode.Online,
                                progressValue = HomeV1Spec.PROGRESS_FILL / HomeV1Spec.CHALLENGE_W,
                                badgeLabel = "挑战者",
                                scale = scale,
                                heightPx = HomeV1Spec.CHALLENGE_INVITE_H,
                                bottomPadPx = HomeV1Spec.CHALLENGE_INVITE_BOTTOM,
                                matchParentWidth = true,
                                avatar = { HomeV1Asset(HomeV1Art.squirrel, Modifier.fillMaxSize(), crop = true) },
                            )
                        }
                    } else {
                        SlideBand(
                            HomeV1Spec.CHALLENGE_SLIDE_ROW_H,
                            HomeV1Spec.CHALLENGE_SLIDE_GAP,
                            scale,
                            2,
                            bleedTop = HomeV1Spec.CHALLENGE_SHADOW_BLEED_TOP,
                            bleedBottom = HomeV1Spec.CHALLENGE_SHADOW_BLEED_BOTTOM,
                        ) { index ->
                            if (index == 0) {
                                ChallengeFriendCard(
                                    name = "Winston Young",
                                    school = "King George V School (KGV)",
                                    packName = "金字塔原理",
                                    online = true,
                                    ctaLabel = "开打",
                                    onCta = { flash(JOIN_NOTE) },
                                    onWave = { flash(JOIN_NOTE) },
                                    scale = scale,
                                    avatar = { HomeV1Asset(HomeV1Art.squirrel, Modifier.fillMaxSize(), crop = true) },
                                )
                            } else {
                                ChallengeCard(
                                    name = "Kin-Ho",
                                    packName = "金字塔原理",
                                    onCta = { flash(JOIN_NOTE) },
                                    mode = ChallengeMode.Online,
                                    progressValue = HomeV1Spec.PROGRESS_FILL / HomeV1Spec.CHALLENGE_W,
                                    badgeLabel = "挑战者",
                                    scale = scale,
                                    heightPx = HomeV1Spec.CHALLENGE_INVITE_H,
                                    bottomPadPx = HomeV1Spec.CHALLENGE_INVITE_BOTTOM,
                                    avatar = { HomeV1Asset(HomeV1Art.squirrel, Modifier.fillMaxSize(), crop = true) },
                                )
                            }
                        }
                    }
                    Gap(HomeV1Spec.CHALLENGE_SLIDE_BOTTOM_GAP, scale)
                    SectionBand("学校排行榜", scale, trailing = false) {}
                    Gap(22f, scale)
                    SchoolBand(scale) {
                        if (schoolName.isNotEmpty()) schoolOpen = true else flash(SchoolBoard.pending)
                    }
                    Gap(34f, scale)
                    SectionBand("英皇书院的热门卡组", scale) { expandHot = true }
                    Gap(18f, scale)
                    if (expandHot) {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = d(HomeV1Spec.PAD)),
                            verticalArrangement = Arrangement.spacedBy(d(HomeV1Spec.HOT_GAP)),
                        ) {
                            HotCard("第 5 部分", "40 张卡片", "soki", HomeV1Art.hotFace, blush, 16.1f, scale, fillWidth = true)
                            HotCard(HomeV1Spec.HOT_CLIPPED_TITLE, HomeV1Spec.HOT_CLIPPED_META, "", HomeV1Art.hotFace2, lime, 16.1f, scale, fillWidth = true)
                        }
                    } else {
                        SlideBand(HomeV1Spec.HOT_ROW_H, HomeV1Spec.HOT_GAP, scale, 2) { index ->
                            if (index == 0) {
                                HotCard("第 5 部分", "40 张卡片", "soki", HomeV1Art.hotFace, blush, 16.1f, scale)
                            } else {
                                HotCard(HomeV1Spec.HOT_CLIPPED_TITLE, HomeV1Spec.HOT_CLIPPED_META, "", HomeV1Art.hotFace2, lime, 16.1f, scale)
                            }
                        }
                    }
                    if (packs.isNotEmpty()) {
                        Gap(15f, scale)
                        MineHeader(scale) { importEntry = ImportEntry.PackPlus }
                        Gap(16f, scale)
                        packs.forEachIndexed { index, pack ->
                            if (index > 0) Gap(12.4f, scale)
                            MineCard(pack, scale, onOpen = { if (pack.id.isNotEmpty()) onOpenPack(pack.id) else flash(SEE_ALL) }, onMenuAction = { flash(PACK_MENU_NOTE) })
                        }
                    }
                    if (talks.isNotEmpty()) {
                        Gap(35f, scale)
                        SectionBand("最近聊天", scale) { expandTalks = true }
                        Gap(11f, scale)
                        if (expandTalks) {
                            Column(
                                Modifier.fillMaxWidth().padding(horizontal = d(HomeV1Spec.PAD)),
                                verticalArrangement = Arrangement.spacedBy(d(HomeV1Spec.RECENT_GAP)),
                            ) {
                                talks.forEach { slide ->
                                    MediaCard(
                                        HomeV1Spec.RECENT_CARD_W,
                                        HomeV1Spec.RECENT_CARD_H,
                                        16f, 49.2f, 48.6f, 8f, 6f, slide, scale,
                                        fillWidth = true,
                                        onClick = {
                                            if (slide.sessionId.isNotEmpty()) onOpenChatSession(slide.sessionId)
                                            else flash(SEE_ALL)
                                        },
                                    )
                                }
                            }
                        } else {
                            SlideBand(HomeV1Spec.RECENT_ROW_H, HomeV1Spec.RECENT_GAP, scale, talks.size) { index ->
                                val slide = talks[index]
                                MediaCard(
                                    HomeV1Spec.RECENT_CARD_W,
                                    HomeV1Spec.RECENT_CARD_H,
                                    16f, 49.2f, 48.6f, 8f, 6f, slide, scale,
                                    onClick = {
                                        if (slide.sessionId.isNotEmpty()) onOpenChatSession(slide.sessionId)
                                        else flash(SEE_ALL)
                                    },
                                )
                            }
                        }
                    }
                    Gap(17f, scale)
                    SearchEntry(scale) { flash(SEARCH_NOTE)}
                }
                Spacer(Modifier.height(d(17f + 81.6f) + bottomInset))
            }
            }
        }
        // 顶部资源芯片栏（含左上角打开侧边栏按钮）固定在顶部，不随页面滚动而消失；背景为渐变透明（顶部实色→底部透明）。
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .width(d(HomeV1Spec.WIDTH))
                .background(Brush.verticalGradient(listOf(if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else pageLight, (if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else pageLight).copy(alpha = 0f))))
                .padding(bottom = d(10f)),
        ) {
            TopBand(scale, coins, streak, onMenu = { drawer = true }, onOpenStreakCalendar = onOpenStreakCalendar, onOpenShop = onOpenShop, onOpenLive = onOpenLive)
        }
        // 悬浮球固定右下角，不随内容滚动；悬在底部 Tab 上方留白处。
        // 壳层用 HomeV1FloatingButton 把圆钮画在底部 Tab 渐变遮罩之上时传 showFab = false，页面内不再重复画。
        if (showFab) {
            FabButton(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = d(24.24f), bottom = HomeDockMetrics.aboveFooter() + bottomInset),
                scale,
                onBeginLearn,
            )
        }
        if (initialLoading) {
            HomeV1Skeleton(scale, bottomInset)
        }
        if (drawer) {
            PublicSidebar(
                accountName = view.userLabel,
                onSearch = { flash(SEARCH_NOTE)},
                onClose = { drawer = false },
                scale = scale,
                avatar = { HomeAsset(HomeArt.sidebarAvatar, Modifier.fillMaxSize(), crop = true) },
                wordmark = { PublicRasterImage(PublicRaster.Wordmark, Modifier.fillMaxSize()) },
                items = listOf(
                    SidebarEntry(
                        "邀请好友来Qlutch",
                        "每邀请一位好友得 1,000 金币",
                        { cn.com.qlutch.app.shell.ShareFlowCenter.openInvite(); drawer = false },
                        {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(cn.com.qlutch.app.ui.qlutchSurface(PublicTone.ghost)),
                                contentAlignment = Alignment.Center,
                            ) {
                                PublicIconMark(PublicIcon.Share, Modifier.size(d(20f)))
                            }
                        },
                    ),
                    SidebarEntry(
                        "设置",
                        null,
                        { drawer = false; onOpenSettings() },
                        {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(cn.com.qlutch.app.ui.qlutchSurface(PublicTone.ghost)),
                                contentAlignment = Alignment.Center,
                            ) {
                                PublicIconMark(PublicIcon.Settings, Modifier.size(d(20f)))
                            }
                        },
                    ),
                ),
                historyTitle = "最近对话",
                history = localSessions.map { session ->
                    SidebarEntry(
                        session.title.ifBlank { "对话" },
                        "对话",
                        {
                            drawer = false
                            onOpenChatSession(session.id)
                        },
                        { PublicRasterImage(PublicRaster.HistChat, Modifier.fillMaxSize()) },
                    )
                },
            )
        }
        val openRecording = recording
        if (openRecording != null) {
            RecordPage(
                accessToken = accessToken,
                packId = openRecording.id,
                packTitle = openRecording.title,
                onLeave = { recording = null },
                onToast = { flash(it)},
            )
        } else if (importEntry != null) {
            ImportSheetHost(
                accessToken = accessToken,
                entry = importEntry ?: ImportEntry.Plus,
                knownPacks = knownPacks,
                onDismiss = { importEntry = null },
                onToast = { flash(it)},
                onOpenRecording = { id, title ->
                    recording = KnownPack(id, title)
                    importEntry = null
                },
                onOpenAiChat = { paths ->
                    expandContinue = false
                    expandChallenge = false
                    expandHot = false
                    expandTalks = false
                    context.startActivity(AiChatActivity.intent(context, photoPaths = paths))
                },
                onOpenMining = { jobId, packId, materialId ->
                    importEntry = null
                    miningError = ""
                    miningBusy = false
                    mining = MiningJobV1(jobId, packId, materialId, 0)
                },
            )
        }
        val digging = mining
        if (digging != null) {
            Box(Modifier.fillMaxSize().background(if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else pageLight).drawStatusBarBand(androidx.compose.ui.res.colorResource(cn.com.qlutch.app.R.color.page_background))) {
                WaitScreen(
                    jobId = digging.jobId,
                    generation = digging.generation,
                    error = miningError,
                    busy = miningBusy,
                    onBack = {
                        mining = null
                        miningError = ""
                        reload += 1
                    },
                    onPoll = { HttpIdentityApi().getJob(accessToken, digging.jobId) },
                    onReady = {
                        mining = null
                        miningError = ""
                        reload += 1
                    },
                    onPollError = { miningError = it },
                    onRetry = {
                        retryMiningV1(accessToken, digging) { next, busy, error ->
                            miningBusy = busy
                            miningError = error
                            if (next != null) mining = next
                        }
                    },
                )
            }
        }
        if (schoolOpen && schoolName.isNotEmpty()) {
            SchoolLockedPage(
                schoolName = schoolName,
                onBack = { schoolOpen = false },
                onPending = { flash(SchoolBoard.pending)},
            )
        }
        if (notice.isNotEmpty()) {
            Box(Modifier.align(Alignment.Center).clickable { flash("")}) {
                PendingToast(notice)
            }
        }
    }
}

@Composable
private fun Gap(px: Float, scale: Float) {
    Spacer(Modifier.height((px * scale).dp).fillMaxWidth())
}

@Composable
private fun TopBand(scale: Float, coins: String, streak: Int, onMenu: () -> Unit, onOpenStreakCalendar: () -> Unit, onOpenShop: () -> Unit, onOpenLive: () -> Unit) {
    val d = { px: Float -> (px * scale).dp }
    Row(
        Modifier
            .fillMaxWidth()
            .height(d(75f))
            .padding(start = d(HomeV1Spec.PAD), end = d(HomeV1Spec.PAD), top = d(7.9f)),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        CircleIconButton(
            onClick = onMenu,
            scale = scale,
            showEdge = cn.com.qlutch.app.shell.DarkModeCenter.active,
            icon = { ChatHeaderAlignedCircleMark(CircleIconKind.Menu, Modifier.fillMaxSize()) },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(d(8f)), verticalAlignment = Alignment.CenterVertically) {
            ResourceChip(ResourceChipKind.Coins, coins, onClick = onOpenShop, scale = scale)
            ResourceChip(
                if (streak > 0) ResourceChipKind.Streak else ResourceChipKind.StreakZero,
                streak.toString(),
                onClick = onOpenStreakCalendar,
                scale = scale,
            )
            ResourceChip(ResourceChipKind.Live, HomeV1Spec.LIVE_LABEL, onClick = onOpenLive, scale = scale)
        }
    }
}

/** Legacy study slot: design width 358, then this page's scale once. */
@Composable
private fun HeroBand(scale: Float) {
    StudyFloat(slotWidth = HomeRules.STUDY_SLOT_WIDTH * scale)
}

@Composable
private fun LearnBand(
    scale: Float,
    query: String,
    onQuery: (String) -> Unit,
    onDone: () -> Unit,
    onPlus: () -> Unit,
) {
    val d = { px: Float -> (px * scale).dp }
    Row(
        Modifier
            .fillMaxWidth()
            .height(d(77f))
            .padding(horizontal = d(HomeV1Spec.PAD)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(HomeV1Spec.LEARN_GAP)),
    ) {
        CircleIconButton(
            onClick = onPlus,
            scale = scale,
            showEdge = cn.com.qlutch.app.shell.DarkModeCenter.active,
            icon = { ChatHeaderAlignedCircleMark(CircleIconKind.Plus, Modifier.fillMaxSize()) },
        )
        SearchCapsule(
            text = query,
            placeholder = "我想学…",
            onChange = onQuery,
            onClear = { onQuery("") },
            showClear = query.isNotEmpty(),
            onDone = onDone,
            scale = scale,
            widthPx = HomeV1Spec.learnCapsuleWidth(),
            showEdge = false,
        )
    }
}

@Composable
private fun QuickBand(scale: Float, onImport: (ImportEntry) -> Unit) {
    val d = { px: Float -> (px * scale).dp }
    val width = HomeV1Spec.quickWidth()
    Row(
        Modifier
            .fillMaxWidth()
            .height(d(66f))
            .padding(horizontal = d(HomeV1Spec.PAD)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(HomeV1Spec.LEARN_GAP)),
    ) {
        listOf(
            Triple("文件", ImportEntry.File, HomeQuickIcon.File),
            Triple("照片", ImportEntry.Photo, HomeQuickIcon.Photo),
            Triple("更多", ImportEntry.More, HomeQuickIcon.More),
        ).forEach { (label, entry, icon) ->
            ActionButton(
                type = ActionButtonType.Secondary,
                label = label,
                onClick = { onImport(entry) },
                icon = { HomeQuickIconMark(icon, Modifier.fillMaxSize()) },
                scale = scale,
                widthPx = width,
                showEdge = false,
                iconSize = HomeV1Spec.QUICK_ICON,
                heightPx = HomeV1Spec.QUICK_HEIGHT,
            )
        }
    }
}

@Composable
private fun SectionBand(title: String, scale: Float, trailing: Boolean = true, onTrailing: () -> Unit) {
    val d = { px: Float -> (px * scale).dp }
    Row(
        Modifier
            .fillMaxWidth()
            .height(d(22f))
            .padding(horizontal = d(HomeV1Spec.PAD)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            title,
            style = v1Type(18f, scale, ink, semi),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailing) {
            Text(
                "查看全部",
                style = v1Type(15f, scale, seeAll, medium),
                modifier = Modifier.quietClick(onTrailing),
            )
        }
    }
}

@Composable
private fun MineHeader(scale: Float, onPlus: () -> Unit) {
    val d = { px: Float -> (px * scale).dp }
    Row(
        Modifier
            .fillMaxWidth()
            .height(d(22f))
            .padding(horizontal = d(HomeV1Spec.PAD)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("我的卡组", style = v1Type(18f, scale, ink, semi))
        Box(Modifier.size(d(HomeV1Spec.DECK_PLUS)).quietClick(onPlus), contentAlignment = Alignment.Center) {
            PlusMark(Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun SlideBand(
    rowHeight: Float,
    gap: Float,
    scale: Float,
    count: Int,
    bleedTop: Float = 0f,
    bleedBottom: Float = 0f,
    card: @Composable (Int) -> Unit,
) {
    val d = { px: Float -> (px * scale).dp }
    // 横滑容器会按自身高度裁剪（clipToBounds + horizontalScroll 视口）：卡片外阴影要露出来，
    // 行高需 = 卡片高 + 上下出血，卡片仍居中对齐在 rowHeight 区域内。
    Row(
        Modifier
            .fillMaxWidth()
            .height(d(rowHeight + bleedTop + bleedBottom))
            .clipToBounds()
            .horizontalScroll(rememberScrollState())
            .padding(start = d(HomeV1Spec.PAD), top = d(bleedTop), bottom = d(bleedBottom)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(gap)),
    ) {
        for (index in 0 until count) card(index)
    }
}

/** 「接着学」卡片（参考附件）：白卡 291.3×82.6 r24，左侧立体进度环（公共 FacetedProgressRing，Ø58 盒 → 渲染≈50，带 % 标签），标题 16 + 副标 14。 */
@Composable
private fun ContinueSlideCard(slide: V1Slide, scale: Float, onClick: () -> Unit, fillWidth: Boolean = false) {
    val d = { px: Float -> (px * scale).dp }
    val shape = RoundedCornerShape(d(24f))
    val widthMod = if (fillWidth) Modifier.fillMaxWidth() else Modifier.width(d(HomeV1Spec.CONTINUE_CARD_W))
    Row(
        Modifier
            .then(widthMod)
            .height(d(HomeV1Spec.CONTINUE_CARD_H))
            .then(cardPlate(shape, scale))
            .clickable(onClick = onClick)
            .padding(start = d(12f), end = d(14f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(9.5f)),
    ) {
        FacetedProgressRing(size = d(HomeV1Spec.CONTINUE_RING), progress = slide.percent)
        if (slide.title.isNotEmpty() || slide.meta.isNotEmpty()) {
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(d(4f)),
            ) {
                if (slide.title.isNotEmpty()) {
                    Text(slide.title, style = v1Type(16f, scale, ink, semi), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (slide.meta.isNotEmpty()) {
                    Text(slide.meta, style = v1Type(14f, scale, meta, regular), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun MediaCard(
    widthPx: Float,
    heightPx: Float,
    padX: Float,
    imageW: Float,
    imageH: Float,
    imageRadius: Float,
    textGap: Float,
    slide: V1Slide,
    scale: Float,
    fillWidth: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val d = { px: Float -> (px * scale).dp }
    val shape = RoundedCornerShape(d(16f))
    val widthMod = if (fillWidth) Modifier.fillMaxWidth() else Modifier.width(d(widthPx))
    Row(
        Modifier
            .then(widthMod)
            .height(d(heightPx))
            .then(cardPlate(shape, scale))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = d(padX)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(14f)),
    ) {
        HomeV1Asset(slide.image, Modifier.size(d(imageW), d(imageH)).clip(RoundedCornerShape(d(imageRadius))))
        if (slide.title.isNotEmpty() || slide.meta.isNotEmpty()) {
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(d(textGap)),
            ) {
                if (slide.title.isNotEmpty()) {
                    Text(slide.title, style = v1Type(16f, scale, ink, semi), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (slide.meta.isNotEmpty()) {
                    Text(slide.meta, style = v1Type(14f, scale, meta, regular), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun SchoolBand(scale: Float, onClick: () -> Unit) {
    val d = { px: Float -> (px * scale).dp }
    val shape = RoundedCornerShape(d(16f))
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = d(HomeV1Spec.PAD))
            .height(d(90.1f))
            .then(cardPlate(shape, scale))
            .quietClick(onClick)
            .padding(horizontal = d(16f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(14f)),
    ) {
        HomeV1Asset(HomeV1Art.school, Modifier.size(d(36f), d(43f)).clip(RoundedCornerShape(d(4f))))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(d(5f))) {
            Text(HomeV1Spec.SCHOOL, style = v1Type(16f, scale, ink, semi), maxLines = 1)
            Text(HomeV1Spec.SCHOOL_SUB, style = v1Type(14f, scale, meta, regular), maxLines = 1)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(d(2f))) {
            Text(HomeV1Spec.SCHOOL_COUNT, style = v1Type(22f, scale, ink, semi, TextAlign.End), maxLines = 1)
            Text(HomeV1Spec.SCHOOL_UNIT, style = v1Type(12f, scale, placeholder, regular, TextAlign.End), maxLines = 1)
        }
    }
}

@Composable
private fun HotCard(title: String, metaText: String, author: String, face: String, bar: Color, barWidth: Float, scale: Float, fillWidth: Boolean = false) {
    val d = { px: Float -> (px * scale).dp }
    val shape = RoundedCornerShape(d(16f))
    val widthMod = if (fillWidth) Modifier.fillMaxWidth() else Modifier.width(d(HomeV1Spec.HOT_CARD_W))
    Box(
        Modifier
            .then(widthMod)
            .height(d(HomeV1Spec.HOT_CARD_H))
            .then(cardPlate(shape, scale)),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(start = d(22f), end = d(16f), top = d(18f), bottom = d(14f)),
            verticalArrangement = Arrangement.spacedBy(d(6f)),
        ) {
            Text(title, style = v1Type(16f, scale, ink, semi), maxLines = 1, overflow = TextOverflow.Clip)
            Text(metaText, style = v1Type(14f, scale, meta, regular), maxLines = 1, overflow = TextOverflow.Clip)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(8f))) {
                HomeV1Asset(face, Modifier.size(d(if (author.isEmpty()) 26f else 26.3f)).clip(CircleShape))
                if (author.isNotEmpty()) Text(author, style = v1Type(14f, scale, meta, regular), maxLines = 1)
            }
        }
        Box(Modifier.align(Alignment.CenterStart).width(d(barWidth)).fillMaxHeight().background(bar))
    }
}

@Composable
private fun MineCard(pack: V1Pack, scale: Float, onOpen: () -> Unit, onMenuAction: (cn.com.qlutch.app.ui.PackMenuAction) -> Unit = {}) {
    // 首页「我的知识包」卡片统一走公共组件 MyPackCard → KnowledgePack(ListRow, Mine)，
    // 与知识包首页同一套样式（白卡 r24 + 左侧色条 + 标题/副标 + ⋮/环列，右侧贴右 10）。
    MyPackCard(
        title = pack.title,
        pointsLabel = pack.meta,
        bar = pack.bar,
        progressPercent = pack.progressPercent,
        onOpen = onOpen,
        onMenuAction = onMenuAction,
        modifier = Modifier.padding(horizontal = (HomeV1Spec.PAD * scale).dp),
        // 首页卡片沿用原圆角 16（知识包首页保持公共组件默认 24）。
        cornerRadius = 16f,
        scale = scale,
    )
}

@Composable
private fun SearchEntry(scale: Float, onClick: () -> Unit) {
    val d = { px: Float -> (px * scale).dp }
    val shape = RoundedCornerShape(d(20.1f))
    Row(
        Modifier
            .width(d(256f))
            .height(d(40.2f))
            .then(cardPlate(shape, scale))
            .quietClick(onClick)
            .padding(start = d(16f), end = d(18f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(10f), Alignment.CenterHorizontally),
    ) {
        HomeV1Asset(HomeV1Art.globe, Modifier.size(d(22.9f), d(22.6f)).clip(RoundedCornerShape(d(11.45f))))
        Text("搜索 50 亿张闪卡", style = v1Type(15f, scale, inkSoft, medium), maxLines = 1)
    }
}

@Composable
/** 首页右下角圆钮（壳层悬浮用）：与页面内悬浮球同款，放在底部 Tab 渐变遮罩之上，不被遮挡。 */
internal fun HomeV1FloatingButton(
    bottomInset: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val screen = LocalConfiguration.current.screenWidthDp.toFloat()
    // 与页面内同一个屏幕宽度换算（页面本身只保留一处缩放调用）。
    val scale = cn.com.qlutch.app.ui.publicContentScale(screen)
    val d = { px: Float -> (px * scale).dp }
    FabButton(
        modifier.padding(end = d(24.24f), bottom = HomeDockMetrics.aboveFooter() + bottomInset),
        scale,
        onClick,
    )
}

@Composable
private fun FabButton(modifier: Modifier, scale: Float, onClick: () -> Unit) {
    val d = { px: Float -> (px * scale).dp }
    Box(
        modifier
            .size(d(HomeV1Spec.FAB_SIZE))
            .shadow(d(8f), CircleShape, ambientColor = cardShadow.copy(alpha = 0.18f), spotColor = cardShadow.copy(alpha = 0.18f))
            .clip(CircleShape)
            .background(fabGround)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "开始学习" },
        contentAlignment = Alignment.Center,
    ) {
        // 手柄素材 1024×1024，可见范围 x 108–915（宽 808）；正方形框边长 S，可见宽 = S × 808/1024。
        // S = 53.87 → 可见宽 ≈ 42.51 = 圆钮 63.76 × 2/3。
        HomeV1Asset(HomeV1Art.fab, Modifier.size(d(53.87f)))
    }
}

@Composable
private fun LiveEntry(scale: Float, onClick: () -> Unit) {
    val d = { px: Float -> (px * scale).dp }
    val shape = RoundedCornerShape(d(16f))
    Row(
        Modifier
            .padding(horizontal = d(16f))
            .width(d(358f))
            .shadow(d(10f), shape, ambientColor = cardShadow.copy(alpha = 0.10f), spotColor = cardShadow.copy(alpha = 0.10f))
            .clip(shape)
            .background(paper)
            .quietClick(onClick)
            .padding(horizontal = d(16f), vertical = d(12f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(12f)),
    ) {
        HomeV1Asset(HomeV1Art.joystick, Modifier.size(d(40f)), crop = true)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(d(6f))) {
            Text(HomeV1Spec.LIVE_TITLE, style = v1Type(17f, scale, liveTitleInk, semi, line = 22f), maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(6f))) {
                Box(Modifier.size(d(8f)).clip(CircleShape).background(liveDot))
                Text(HomeV1Spec.LIVE_PLAYERS, style = v1Type(14f, scale, liveMetaInk, medium, line = 18f), maxLines = 1)
            }
        }
    }
}

@Composable
private fun MenuDots(modifier: Modifier) {
    Canvas(modifier) { drawPhosphor(PhosphorIcon.DotsThreeVertical, dotInk) }
}

@Composable
private fun PlusMark(modifier: Modifier) {
    Canvas(modifier) { drawPhosphor(PhosphorIcon.Plus, if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else dotInk) }
}

@Composable
private fun cardPlate(shape: Shape, scale: Float): Modifier {
    val d = { px: Float -> (px * scale).dp }
    return Modifier
        .shadow(d(8f), shape, ambientColor = cardShadow.copy(alpha = 0.10f), spotColor = cardShadow.copy(alpha = 0.10f))
        .clip(shape)
        .background(paper)
}

@Composable
private fun Modifier.quietClick(onClick: () -> Unit): Modifier = clickable(
    interactionSource = remember { MutableInteractionSource() },
    indication = null,
    onClick = onClick,
)

private fun v1Type(size: Float, scale: Float, color: Color, family: FontFamily, align: TextAlign = TextAlign.Start, line: Float = size) = TextStyle(
    color = color,
    fontFamily = family,
    fontSize = (size * scale).sp,
    lineHeight = (line * scale).sp,
    textAlign = align,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

@Composable
internal fun HomeV1Asset(name: String, modifier: Modifier, crop: Boolean = false) {
    val context = LocalContext.current
    val bitmap = remember(name) { decodeHomeV1(context, name) }
    if (bitmap != null) {
        Image(bitmap, contentDescription = null, modifier = modifier, contentScale = if (crop) ContentScale.Crop else ContentScale.Fit)
    } else {
        Box(modifier.clip(RoundedCornerShape(8.dp)).background(progressTrack))
    }
}

private fun decodeHomeV1(context: android.content.Context, name: String): ImageBitmap? = try {
    context.assets.open("home-v1/$name.png").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
} catch (_: Exception) {
    null
}

private fun continueSlides(view: HomePresentation): List<V1Slide> =
    view.continues.map {
        V1Slide(
            it.title,
            it.activity,
            HomeV1Art.cover,
            id = it.packId,
            percent = it.percent,
            kind = it.kind,
            courseId = it.courseId,
            nodeId = it.nodeId,
        )
    }

private fun talkSlides(view: HomePresentation): List<V1Slide> =
    view.talks.map { V1Slide(it.title, it.whenLabel, HomeV1Art.chat, sessionId = it.sessionId) }

private fun packRows(view: HomePresentation): List<V1Pack> =
    view.packs.mapIndexed { index, pack ->
        V1Pack(pack.packId, pack.title, pack.points, if (index % 2 == 0) lime else indigo, pack.progressPercent)
    }

private data class MiningJobV1(val jobId: String, val packId: String, val materialId: String, val generation: Int)

private sealed class HomeV1Fetch {
    data class Ready(val presentation: HomePresentation, val packs: List<KnownPack>) : HomeV1Fetch()
    data class Expired(val message: String) : HomeV1Fetch()
    data class Down(val presentation: HomePresentation) : HomeV1Fetch()
}

private fun loadHomeV1(accessToken: String): HomeV1Fetch {
    if (accessToken.isEmpty()) return HomeV1Fetch.Down(HomeRules.unavailable())
    val raw = cn.com.qlutch.app.wireRequest(ApiConfig.BASE_URL, "GET", "/v1/home", accessToken)
        ?: return HomeV1Fetch.Down(HomeRules.unavailable())
    if (raw.status != 200) {
        val problem = cn.com.qlutch.app.parseApiProblem(raw.status, raw.text)
        if (problem.authExpired) return HomeV1Fetch.Expired(problem.displayMessage)
        return HomeV1Fetch.Down(HomeRules.unavailable())
    }
    return try {
        val body = dev.qlutch.contract.parseHomeSnapshot(raw.text)
        val packs = body.knowledge_packs.items.map { item ->
            KnownPack(item.pack_id, item.title.ifBlank { "未命名知识包" })
        }
        HomeV1Fetch.Ready(HomeRules.fromSnapshot(body), packs)
    } catch (_: Exception) {
        HomeV1Fetch.Down(HomeRules.unavailable())
    }
}

private fun retryMiningV1(accessToken: String, current: MiningJobV1, onResult: (MiningJobV1?, Boolean, String) -> Unit) {
    onResult(null, true, "")
    Thread {
        val job = HttpIdentityApi().createImport(
            FlowLogic.newIdempotencyKey(),
            accessToken,
            current.packId,
            current.materialId,
        )
        val next = when (job) {
            is ApiOutcome.Ok -> current.copy(
                jobId = job.value.job_id,
                packId = job.value.pack_id,
                materialId = job.value.material_id,
                generation = current.generation + 1,
            )
            else -> null
        }
        val error = when (job) {
            is ApiOutcome.Err -> job.code
            is ApiOutcome.Transport -> job.reason
            else -> ""
        }
        Handler(Looper.getMainLooper()).post { onResult(next, false, error) }
    }.start()
}

/**
 * 圆形按钮对齐聊天页头：只给首页菜单、导入区「+」和「我的」五个圆钮用。
 * 仍画原来的 Phosphor regular 轮廓，再沿轮廓描 0.35 设计点（20 盒），可见线宽从约 1.25 到 1.6。
 * 不改公共 CircleIconMark 的默认绘制。
 */
@Composable
private fun ChatHeaderAlignedCircleMark(
    kind: CircleIconKind,
    modifier: Modifier = Modifier,
    tint: Color = cn.com.qlutch.app.ui.qlutchInk(cn.com.qlutch.app.ui.PublicTone.ink),
) {
    Canvas(modifier) {
        val side = size.minDimension
        val iconScale = side / cn.com.qlutch.app.ui.PhosphorRegular.VIEW
        val path = cn.com.qlutch.app.ui.phosphorOutline(
            cn.com.qlutch.app.ui.PhosphorRegular.spec(cn.com.qlutch.app.ui.circleIconPhosphor(kind)),
            iconScale,
            iconScale,
        )
        val dx = (size.width - side) / 2f
        val dy = (size.height - side) / 2f
        val extra = side * (0.35f / 20f)
        translate(dx, dy) {
            drawPath(path, tint)
            drawPath(
                path,
                tint,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = extra,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                    join = androidx.compose.ui.graphics.StrokeJoin.Round,
                ),
            )
        }
    }
}
