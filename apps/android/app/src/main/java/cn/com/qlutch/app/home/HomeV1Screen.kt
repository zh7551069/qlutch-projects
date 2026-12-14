package cn.com.qlutch.app.home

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
import androidx.compose.ui.graphics.Color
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
import cn.com.qlutch.app.ui.ActionButton
import cn.com.qlutch.app.ui.ActionButtonType
import cn.com.qlutch.app.ui.CircleIconButton
import cn.com.qlutch.app.ui.CircleIconKind
import cn.com.qlutch.app.ui.CircleIconMark
import cn.com.qlutch.app.ui.PhosphorIcon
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

/**
 * New home for Bridge frame 859:2, excluding the bottom tab.
 * Bands stack in a column. Horizontal rows clip; each card keeps its design width.
 * Scale is computed once from the screen width and passed down.
 */

private val page = Color(0xFFF2F5F7)
private val ink = Color(0xFF121727)
private val inkSoft = Color(0xFF131723)
private val meta = Color(0xFF3C434C)
private val seeAll = Color(0xFF161925)
private val placeholder = Color(0xFF6A7483)
private val paper = Color(0xFFFFFFFF)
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
private val liveTitleInk = Color(0xFF10152B)
private val liveMetaInk = Color(0xFF6C7580)
private val liveDot = Color(0xFF17A34C)
private val regular = FontFamily(Font(R.font.noto_sans_sc_regular))
private val medium = FontFamily(Font(R.font.noto_sans_sc_medium, FontWeight.Medium))
private val semi = FontFamily(Font(R.font.noto_sans_sc_semibold, FontWeight.SemiBold))

private const val SEE_ALL = "查看全部只留入口，落地页不在本包"
private const val LEARN_NOTE = "我想学入口已留，搜索结果页不在本包"
private const val SEARCH_NOTE = "搜索入口已留，结果页不在本包"
private const val JOIN_NOTE = "加入游戏只留入口，对局不在本包"

private data class V1Slide(val title: String, val meta: String, val image: String, val id: String = "")

private data class V1Pack(val id: String, val title: String, val meta: String, val bar: Color, val progressPercent: Int)

@Composable
internal fun HomeV1Screen(
    accessToken: String,
    bottomInset: Dp,
    onDrawerChange: (Boolean) -> Unit,
    onImportChange: (Boolean) -> Unit,
    onSchoolChange: (Boolean) -> Unit,
    onBeginLearn: () -> Unit,
    onOpenPack: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onAuthExpired: (String) -> Unit,
) {
    val context = LocalContext.current
    val screen = LocalConfiguration.current.screenWidthDp.toFloat()
    val scale = HomeV1Spec.scale(screen)
    val d = { px: Float -> (px * scale).dp }
    var view by remember { mutableStateOf(HomeRules.unavailable()) }
    var knownPacks by remember { mutableStateOf<List<KnownPack>>(emptyList()) }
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
                    }
                    is HomeV1Fetch.Down -> view = next.presentation
                }
                schoolName = saved
            }
        }
        worker.start()
        onDispose {
            current = false
            worker.interrupt()
        }
    }
    val continues = continueSlides(view)
    val talks = talkSlides(view)
    val packs = packRows(view)
    val coins = if (view.origin == HomeRules.ORIGIN_SERVER && view.coins != HomeRules.PLACEHOLDER) view.coins else HomeV1Spec.COIN_PLACEHOLDER
    Box(Modifier.fillMaxSize().background(page)) {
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
                TopBand(scale, coins) { drawer = true }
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
                        SectionBand("接着学", scale) { flash(SEE_ALL)}
                        Gap(13f, scale)
                        SlideBand(HomeV1Spec.CONTINUE_ROW_H, HomeV1Spec.CONTINUE_GAP, scale, continues.size) { index ->
                            val slide = continues[index]
                            MediaCard(HomeV1Spec.CONTINUE_CARD_W, HomeV1Spec.CONTINUE_CARD_H, 16f, 50.5f, 50.5f, 8f, 6f, slide, scale)
                        }
                    }
                    Gap(if (continues.isEmpty()) 22f else 20f, scale)
                    SectionBand("好友挑战", scale, trailing = false) {}
                    Gap(20f, scale)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(d(HomeV1Spec.CHALLENGE_ROW_H)),
                        contentAlignment = Alignment.TopStart,
                    ) {
                        ChallengeBand(scale) { flash(JOIN_NOTE)}
                    }
                    Gap(20f, scale)
                    SectionBand("学校排行榜", scale, trailing = false) {}
                    Gap(22f, scale)
                    SchoolBand(scale) {
                        if (schoolName.isNotEmpty()) schoolOpen = true else flash(SchoolBoard.pending)
                    }
                    Gap(34f, scale)
                    SectionBand("英皇书院的热门卡组", scale) { flash(SEE_ALL)}
                    Gap(18f, scale)
                    SlideBand(HomeV1Spec.HOT_ROW_H, HomeV1Spec.HOT_GAP, scale, 2) { index ->
                        if (index == 0) {
                            HotCard("第 5 部分", "40 张卡片", "soki", HomeV1Art.hotFace, blush, 16.1f, scale)
                        } else {
                            HotCard(HomeV1Spec.HOT_CLIPPED_TITLE, HomeV1Spec.HOT_CLIPPED_META, "", HomeV1Art.hotFace2, lime, 16.1f, scale)
                        }
                    }
                    if (packs.isNotEmpty()) {
                        Gap(15f, scale)
                        MineHeader(scale) { importEntry = ImportEntry.PackPlus }
                        Gap(16f, scale)
                        packs.forEachIndexed { index, pack ->
                            if (index > 0) Gap(12.4f, scale)
                            MineCard(pack, scale) { if (pack.id.isNotEmpty()) onOpenPack(pack.id) else flash(SEE_ALL)}
                        }
                    }
                    if (talks.isNotEmpty()) {
                        Gap(35f, scale)
                        SectionBand("最近聊天", scale) { flash(SEE_ALL)}
                        Gap(11f, scale)
                        SlideBand(HomeV1Spec.RECENT_ROW_H, HomeV1Spec.RECENT_GAP, scale, talks.size) { index ->
                            val slide = talks[index]
                            MediaCard(HomeV1Spec.RECENT_CARD_W, HomeV1Spec.RECENT_CARD_H, 16f, 49.2f, 48.6f, 8f, 6f, slide, scale)
                        }
                    }
                    Gap(17f, scale)
                    SearchEntry(scale) { flash(SEARCH_NOTE)}
                }
                Spacer(Modifier.height(d(17f + 81.6f) + bottomInset))
            }
            }
        }
        // 悬浮球固定右下角，不随内容滚动；悬在底部 Tab 上方留白处。
        FabButton(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = d(24.24f), bottom = HomeDockMetrics.aboveFooter() + bottomInset),
            scale,
            onBeginLearn,
        )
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
                                    .background(PublicTone.ghost),
                                contentAlignment = Alignment.Center,
                            ) {
                                PublicIconMark(PublicIcon.Share, Modifier.size(d(18f)))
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
                                    .background(PublicTone.ghost),
                                contentAlignment = Alignment.Center,
                            ) {
                                PublicIconMark(PublicIcon.Settings, Modifier.size(d(18f)))
                            }
                        },
                    ),
                ),
                historyTitle = "最近对话",
                history = listOf(
                    SidebarEntry("金字塔几何入门", "对话", { flash("功能待开发"); drawer = false }, { PublicRasterImage(PublicRaster.HistChat, Modifier.fillMaxSize()) }),
                    SidebarEntry("人工智能导论笔记", "对话", { flash("功能待开发"); drawer = false }, { PublicRasterImage(PublicRaster.HistChat, Modifier.fillMaxSize()) }),
                    SidebarEntry("考试复习与学科笔记", "对话", { flash("功能待开发"); drawer = false }, { PublicRasterImage(PublicRaster.HistChat, Modifier.fillMaxSize()) }),
                    SidebarEntry("批判性思维方法", "对话", { flash("功能待开发"); drawer = false }, { PublicRasterImage(PublicRaster.HistChat, Modifier.fillMaxSize()) }),
                    SidebarEntry("金字塔原理", "对话", { flash("功能待开发"); drawer = false }, { PublicRasterImage(PublicRaster.HistChat, Modifier.fillMaxSize()) }),
                    SidebarEntry(
                        "错题复习",
                        "逐步讲解",
                        { flash("功能待开发"); drawer = false },
                        { FacetedProgressRing(size = d(36f), progress = 62, showsLabel = true) },
                    ),
                    SidebarEntry("学期学习计划整理", "对话", { flash("功能待开发"); drawer = false }, { PublicRasterImage(PublicRaster.HistChat, Modifier.fillMaxSize()) }),
                ),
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
            Box(Modifier.fillMaxSize().background(page)) {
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
private fun TopBand(scale: Float, coins: String, onMenu: () -> Unit) {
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
            icon = { CircleIconMark(CircleIconKind.Menu, Modifier.fillMaxSize()) },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(d(8f)), verticalAlignment = Alignment.CenterVertically) {
            StatChip(coins, HomeV1Art.coin, 28f, 23f, scale)
            StatChip(HomeV1Spec.STREAK_PLACEHOLDER, HomeV1Art.flame, 19f, 22f, scale)
            StatChip(HomeV1Spec.LIVE_LABEL, HomeV1Art.joystick, 28f, 28f, scale, crop = true)
        }
    }
}

@Composable
private fun StatChip(value: String, image: String, iconW: Float, iconH: Float, scale: Float, crop: Boolean = false) {
    val d = { px: Float -> (px * scale).dp }
    val shape = RoundedCornerShape(d(20.1f))
    Row(
        Modifier
            .height(d(40.2f))
            .shadow(d(6f), shape, ambientColor = cardShadow.copy(alpha = 0.10f), spotColor = cardShadow.copy(alpha = 0.10f))
            .clip(shape)
            .background(paper)
            .padding(start = d(10f), end = d(14f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(6f)),
    ) {
        HomeV1Asset(image, Modifier.size(d(iconW), d(iconH)), crop)
        Text(value, style = v1Type(16f, scale, ink, semi), maxLines = 1)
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
            icon = { CircleIconMark(CircleIconKind.Plus, Modifier.fillMaxSize()) },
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
    card: @Composable (Int) -> Unit,
) {
    val d = { px: Float -> (px * scale).dp }
    Row(
        Modifier
            .fillMaxWidth()
            .height(d(rowHeight))
            .clipToBounds()
            .horizontalScroll(rememberScrollState())
            .padding(start = d(HomeV1Spec.PAD)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(gap)),
    ) {
        for (index in 0 until count) card(index)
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
) {
    val d = { px: Float -> (px * scale).dp }
    val shape = RoundedCornerShape(d(16f))
    Row(
        Modifier
            .width(d(widthPx))
            .height(d(heightPx))
            .then(cardPlate(shape, scale))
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
private fun ChallengeBand(scale: Float, onJoin: () -> Unit) {
    val d = { px: Float -> (px * scale).dp }
    val shape = RoundedCornerShape(d(16f))
    Box(
        Modifier
            .padding(start = d(HomeV1Spec.PAD))
            .width(d(HomeV1Spec.CHALLENGE_W))
            .height(d(HomeV1Spec.CHALLENGE_H))
            .shadow(d(8f), shape, ambientColor = cardShadow.copy(alpha = 0.10f), spotColor = cardShadow.copy(alpha = 0.10f))
            .clip(shape)
            .background(paper),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(
                    start = d(HomeV1Spec.PAD),
                    end = d(HomeV1Spec.PAD),
                    top = d(HomeV1Spec.CHALLENGE_PAD_TOP),
                    bottom = d(11.96f),
                ),
            verticalArrangement = Arrangement.spacedBy(d(12f)),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(d(9.3f)),
            ) {
                HomeV1Asset(
                    HomeV1Art.squirrel,
                    Modifier.size(d(HomeV1Spec.AVATAR)).clip(CircleShape),
                    crop = true,
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(d(2f))) {
                    Text("Kin-Ho", style = v1Type(16f, scale, ink, semi), maxLines = 1)
                    Text("金字塔原理", style = v1Type(14f, scale, meta, regular), maxLines = 1)
                }
            }
            ActionButton(
                type = ActionButtonType.Secondary,
                label = "加入游戏",
                onClick = onJoin,
                icon = { HomeV1Asset(HomeV1Art.joystick, Modifier.fillMaxSize(), crop = true) },
                scale = scale,
                widthPx = HomeV1Spec.CHALLENGE_W - HomeV1Spec.PAD * 2f,
                showEdge = true,
                iconSize = 24f,
                heightPx = 40.24f,
            )
        }
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(d(HomeV1Spec.PROGRESS_H))
                .background(progressTrack),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(HomeV1Spec.PROGRESS_FILL / HomeV1Spec.CHALLENGE_W)
                    .background(progressFill),
            )
        }
        ChallengerBadge(
            Modifier.offset(x = d(8.04f)),
            scale,
        )
    }
}

@Composable
private fun ChallengerBadge(modifier: Modifier, scale: Float) {
    val d = { px: Float -> (px * scale).dp }
    Box(modifier.size(d(HomeV1Spec.BADGE_W), d(HomeV1Spec.BADGE_H))) {
        Canvas(Modifier.fillMaxSize()) {
            val path = v1DesignPath(HOME_V1_BADGE_PATH, size.width / HomeV1Spec.BADGE_W, size.height / HomeV1Spec.BADGE_H)
            drawPath(path, badgePurple)
        }
        Row(
            Modifier.padding(start = d(10f), end = d(10f), top = d(3.56f)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(d(6f)),
        ) {
            Box(Modifier.size(d(6f)).clip(CircleShape).background(Color.White))
            Text("挑战者", style = v1Type(11f, scale, Color.White, semi), maxLines = 1)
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
private fun HotCard(title: String, metaText: String, author: String, face: String, bar: Color, barWidth: Float, scale: Float) {
    val d = { px: Float -> (px * scale).dp }
    val shape = RoundedCornerShape(d(16f))
    Box(
        Modifier
            .width(d(HomeV1Spec.HOT_CARD_W))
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
private fun MineCard(pack: V1Pack, scale: Float, onOpen: () -> Unit) {
    val d = { px: Float -> (px * scale).dp }
    val shape = RoundedCornerShape(d(16f))
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = d(HomeV1Spec.PAD))
            .height(d(76.1f))
            .then(cardPlate(shape, scale))
            .quietClick(onOpen),
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .padding(start = d(22f), end = d(14f)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(d(8f)),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(d(5f))) {
                Text(pack.title, style = v1Type(16f, scale, ink, semi), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(pack.meta, style = v1Type(14f, scale, meta, regular), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(
                Modifier.fillMaxHeight().padding(top = d(4f), bottom = d(2f)),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                MenuDots(Modifier.size(d(HomeV1Spec.OVERFLOW_SLOT)))
                FacetedProgressRing(
                    size = d(FacetedProgressRingMath.HOME_DESIGN_DIAMETER),
                    progress = pack.progressPercent,
                )
            }
        }
        Box(Modifier.align(Alignment.CenterStart).width(d(16.4f)).fillMaxHeight().background(pack.bar))
    }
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
    Canvas(modifier) { drawPhosphor(PhosphorIcon.Plus, dotInk) }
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
    view.continues.map { V1Slide(it.title, it.activity, HomeV1Art.cover) }

private fun talkSlides(view: HomePresentation): List<V1Slide> =
    view.talks.map { V1Slide(it.title, it.whenLabel, HomeV1Art.chat) }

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
