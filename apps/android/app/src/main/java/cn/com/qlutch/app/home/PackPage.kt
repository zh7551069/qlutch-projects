package cn.com.qlutch.app.home

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.semantics.Role
import cn.com.qlutch.app.ui.drawPhosphor
import cn.com.qlutch.app.ui.PhosphorIcon
import cn.com.qlutch.app.ui.PACK_DOTS_PITCH
import cn.com.qlutch.app.ui.PACK_DOTS_DOT
import cn.com.qlutch.app.ui.PACK_DOTS_BOX
import cn.com.qlutch.app.ui.PackMoreDots
import cn.com.qlutch.app.ui.PackMenuPositionProvider
import cn.com.qlutch.app.ui.PackMenuAction
import cn.com.qlutch.app.ui.PackActionMenu
import cn.com.qlutch.app.ui.PublicCapsuleTabs
import cn.com.qlutch.app.ui.PublicCapsuleTab
import cn.com.qlutch.app.ui.PublicKnowledgeMap

import cn.com.qlutch.app.chat.AiChatActivity

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.ApiConfig
import cn.com.qlutch.app.R
import cn.com.qlutch.app.encodeQuery
import cn.com.qlutch.app.parseApiProblem
import cn.com.qlutch.app.shell.LearnFlowLogic
import cn.com.qlutch.app.shell.LearnFlowNodeEntry
import cn.com.qlutch.app.shell.LearnMode
import cn.com.qlutch.app.shell.NodeModeSheet
import cn.com.qlutch.app.shell.PendingToast
import cn.com.qlutch.app.shell.PointPickItem
import cn.com.qlutch.app.shell.PointPickSheet
import cn.com.qlutch.app.shell.ShellCopy
import cn.com.qlutch.app.shell.learnFlowHaptics
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import cn.com.qlutch.app.ui.ActionButton
import cn.com.qlutch.app.ui.SkeletonBlock
import cn.com.qlutch.app.ui.ActionButtonType
import cn.com.qlutch.app.ui.CircleIconButton
import cn.com.qlutch.app.ui.HeaderBackChevron
import cn.com.qlutch.app.ui.CircleIconKind
import cn.com.qlutch.app.ui.CircleIconMark
import cn.com.qlutch.app.ui.ClosedToast
import cn.com.qlutch.app.ui.FacetedProgressRing
import cn.com.qlutch.app.ui.PublicTone
import cn.com.qlutch.app.ui.publicContentScale
import cn.com.qlutch.app.wireRequest
import dev.qlutch.contract.KnowledgeMapNode
import dev.qlutch.contract.KnowledgeMaterialItem
import dev.qlutch.contract.KnowledgePackLeaderboardEntry
import dev.qlutch.contract.QlutchClient
import dev.qlutch.contract.parseKnowledgePackDetail
import dev.qlutch.contract.parseKnowledgePackMap
import androidx.compose.runtime.rememberCoroutineScope
import cn.com.qlutch.app.ui.TopToastCenter
import cn.com.qlutch.app.ui.TopToastKind
import dev.qlutch.contract.PracticeSession
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.mutableFloatStateOf

private val pageBgLight = Color(0xFFF9FAFC)
private val pageBg: Color
    get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else pageBgLight
private val titleInk: Color
    @androidx.compose.runtime.Composable get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else Color(0xFF0A1018)
private val cardInk: Color
    @androidx.compose.runtime.Composable get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else Color(0xFF111111)
private val tabMuted: Color
    @androidx.compose.runtime.Composable get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.muted else Color(0xFF5D6977)
private val meta: Color
    @androidx.compose.runtime.Composable get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.muted else Color(0xFF6B7280)
private val sheetSub: Color
    @androidx.compose.runtime.Composable get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.muted else Color(0xFF6B7581)
private val sheetInk: Color
    @androidx.compose.runtime.Composable get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else Color(0xFF0F172A)
private val hairline = Color(0xFFE7E8EA)
private val youGreen = Color(0xFF166534)
private val youWash = Color(0xFFE6F9ED)
private val hintLine = Color(0xFFB8E5C7)
private val rowLine = Color(0xFFE1E8F0)
private val liveLine = Color(0xFFD1D5DB)
private val gold = Color(0xFFF5C451)
private val goldInk = Color(0xFF8A5A00)
private val scrim = Color(0x4D000000)
private val well = Color(0xFFF1F4F9)
private val ink: Color
    @androidx.compose.runtime.Composable get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else Color(0xFF0F172A)
private val regular = FontFamily(Font(R.font.noto_sans_sc_regular))
private val medium = FontFamily(Font(R.font.noto_sans_sc_medium, FontWeight.Medium))
private val semi = FontFamily(Font(R.font.noto_sans_sc_semibold, FontWeight.SemiBold))

private enum class Glyph { Back, Share, More, Search, Plus, Chevron }

private data class PackSnapshot(
    val title: String = "",
    val owned: Boolean = false,
    val nodes: List<PackNodeView> = emptyList(),
    val materials: List<KnowledgeMaterialItem> = emptyList(),
    val cards: List<Pair<String, String>> = emptyList(),
    val board: List<KnowledgePackLeaderboardEntry> = emptyList(),
    val missing: Boolean = false,
    val failure: String = "",
    val authMessage: String? = null,
)

private fun d(px: Float, scale: Float): Dp = (px * scale).dp

@Composable
internal fun PackPage(
    accessToken: String,
    packId: String,
    onLeave: () -> Unit,
    onAuthExpired: (String) -> Unit = {},
    autoOpenPointPick: Boolean = false,
    onAutoOpenPointPickConsumed: () -> Unit = {},
    autoStartPractice: Boolean = false,
    onAutoStartPracticeConsumed: () -> Unit = {},
    onPointPickBack: (() -> Unit)? = null,
    onGoHome: () -> Unit = {},
    onOpenPack: (String) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(PackTab.PATH) }
    var importing by remember { mutableStateOf(false) }
    var moreMenuOpen by remember { mutableStateOf(false) }
    var cardsListOpen by remember { mutableStateOf(false) }
    var noteDetailOpen by remember { mutableStateOf(false) }
    val noteFooter = remember(packId) { NoteFooterBridge() }
    var savedNoteScroll by remember { mutableIntStateOf(0) }
    var restoreNoteScroll by remember { mutableStateOf(false) }
    var noteFooterHeightPx by remember { mutableIntStateOf(0) }
    var currentNodeTop by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    var currentNodeBottom by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    var learnBarTop by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    var knowledge by remember { mutableStateOf(false) }
    var sheetPacks by remember { mutableStateOf<List<KnownPack>>(emptyList()) }
    var practice by remember { mutableStateOf(false) }
    var beginExpanded by remember { mutableStateOf(false) }
    var learnMode by remember { mutableStateOf(LearnMode.Memory) }
    var showTutorCourse by remember { mutableStateOf(false) }
    var tutorCourseState by remember { mutableStateOf<cn.com.qlutch.app.chat.course.CourseLogic.State?>(null) }
    var tutorNodeId by remember { mutableStateOf("") }
    LaunchedEffect(cn.com.qlutch.app.home.ImportResultCenter.quizPackId) {
        val quiz = cn.com.qlutch.app.home.ImportResultCenter.quizPackId
        if (quiz.isNotBlank() && quiz == packId) {
            tutorNodeId = ""
            showTutorCourse = true
            cn.com.qlutch.app.home.ImportResultCenter.quizPackId = ""
        }
    }
    var tutorNodeTitle by remember { mutableStateOf("") }
    var nodeBegin by remember { mutableStateOf(false) }
    var nodeProgress by remember { mutableStateOf<Int?>(null) }
    var nodeIdle by remember { mutableStateOf(true) }
    var nodeTitle by remember { mutableStateOf("") }
    var learnNodeId by remember { mutableStateOf("") }
    var pointPick by remember { mutableStateOf(false) }
    var cardsExpanded by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    var snap by remember { mutableStateOf(PackSnapshot()) }
    // t599u：开局请求在知识包页完成；失败留在本页用公共 toast 提示，成功才打开刷题流程。
    var openedSession by remember { mutableStateOf<PracticeSession?>(null) }
    var starting by remember { mutableStateOf(false) }
    var startGeneration by remember { mutableIntStateOf(0) }
    val startScope = rememberCoroutineScope()

    fun beginPractice() {
        if (starting || practice) return
        val currentNode = snap.nodes.firstOrNull { it.kind == "point" && it.isCurrent }
        val nodeId = currentNode?.id
        if (nodeId.isNullOrEmpty()) {
            TopToastCenter.show(PracticeRules.NO_CURRENT, TopToastKind.Error)
            return
        }
        if (!currentNode.cardGeneration.isNullOrEmpty()) {
            TopToastCenter.show(PackPageLogic.TOAST_CARDS_GENERATING, TopToastKind.Error)
            return
        }
        val generation = startGeneration + 1
        startGeneration = generation
        starting = true
        val startedAt = SystemClock.elapsedRealtime()
        startScope.launch {
            val started = withContext(Dispatchers.IO) { PracticeRemote.start(accessToken, packId, nodeId) }
            when (started) {
                is PracticeResult.Failed -> {
                    if (generation == startGeneration) starting = false
                    val text = started.message.ifBlank { "服务暂时不可用" }
                    TopToastCenter.show(text, TopToastKind.Error)
                }
                is PracticeResult.Ready -> {
                    val remain = PracticeRules.LOADING_HOLD_MS - (SystemClock.elapsedRealtime() - startedAt)
                    if (remain > 0) delay(remain)
                    if (generation != startGeneration) return@launch
                    openedSession = started.value
                    practice = true
                    starting = false
                }
            }
        }
    }
    val hapticsEarly = LocalHapticFeedback.current
    LaunchedEffect(autoOpenPointPick, packId) {
        if (!autoOpenPointPick) return@LaunchedEffect
        pointPick = true
        learnFlowHaptics(hapticsEarly)
        onAutoOpenPointPickConsumed()
    }
    LaunchedEffect(autoStartPractice, ready, packId) {
        if (!autoStartPractice || !ready) return@LaunchedEffect
        onAutoStartPracticeConsumed()
        beginPractice()
    }
    LaunchedEffect(packId, accessToken) {
        val loaded = withContext(Dispatchers.IO) {
            runCatching { loadPack(accessToken, packId) }.getOrElse {
                PackSnapshot(failure = PackPageLogic.LOAD_FAILED)
            }
        }
        val expired = loaded.authMessage
        if (!expired.isNullOrEmpty()) {
            onAuthExpired(expired)
            return@LaunchedEffect
        }
        snap = loaded
        if (loaded.missing || loaded.failure.isNotEmpty()) return@LaunchedEffect
        ready = true
        val generated = withContext(Dispatchers.IO) {
            runCatching { PracticeRemote.generate(accessToken, packId) }.getOrDefault(false)
        }
        if (!generated) return@LaunchedEffect
        val refreshed = withContext(Dispatchers.IO) {
            runCatching { loadPack(accessToken, packId) }.getOrNull()
        } ?: return@LaunchedEffect
        val again = refreshed.authMessage
        if (!again.isNullOrEmpty()) onAuthExpired(again) else snap = refreshed
    }
    // 有节点在等待/正在生成题卡时静默轮询地图，直到后台生成完成，图标动效随之消失。
    val hasGeneratingCards = snap.nodes.any { !it.cardGeneration.isNullOrEmpty() }
    LaunchedEffect(hasGeneratingCards, packId, accessToken) {
        if (!hasGeneratingCards) return@LaunchedEffect
        while (true) {
            delay(4000)
            val refreshed = withContext(Dispatchers.IO) {
                runCatching { loadPack(accessToken, packId) }.getOrNull()
            } ?: continue
            if (refreshed.authMessage.isNullOrEmpty() && refreshed.failure.isEmpty() && !refreshed.missing) {
                snap = refreshed
                if (refreshed.nodes.none { !it.cardGeneration.isNullOrEmpty() }) break
            }
        }
    }
    val openImport = {
        sheetPacks = PackPageLogic.sheetPacks(packId, snap.title)
        knowledge = false
        importing = true
    }
    val ping = { cn.com.qlutch.app.ui.showCapsule(PackPageLogic.TOAST_CLOSED) }
    val showDev = { cn.com.qlutch.app.ui.showCapsule(ShellCopy.pendingDev) }
    val haptics = LocalHapticFeedback.current
    val startPointPick = {
        learnFlowHaptics(haptics)
        pointPick = true
    }
    val openNodeBegin: (PackNodeView) -> Unit = openNodeBegin@{ node ->
        if (!node.cardGeneration.isNullOrEmpty()) {
            cn.com.qlutch.app.ui.showCapsule(PackPageLogic.TOAST_CARDS_GENERATING)
            return@openNodeBegin
        }
        beginExpanded = false
        learnMode = LearnMode.Memory
        when (LearnFlowLogic.nodeEntry(crystal = node.crystal, isCurrent = node.isCurrent)) {
            LearnFlowNodeEntry.START -> {
                nodeIdle = true
                nodeProgress = node.progress
                nodeTitle = node.title
                learnNodeId = node.id
                learnFlowHaptics(haptics)
                nodeBegin = true
            }
            LearnFlowNodeEntry.RESUME -> {
                nodeIdle = false
                nodeProgress = node.progress
                nodeTitle = node.title
                learnNodeId = node.id
                learnFlowHaptics(haptics)
                nodeBegin = true
            }
            LearnFlowNodeEntry.PARKED -> showDev()
        }
    }
    BackHandler(enabled = knowledge || importing || nodeBegin || pointPick) {
        knowledge = false
        importing = false
        nodeBegin = false
        pointPick = false
    }
    val blocked = when {
        snap.missing -> PackPageLogic.NOT_FOUND
        snap.failure.isNotEmpty() -> snap.failure
        else -> ""
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(pageBg)) {
        val scale = publicContentScale(maxWidth.value)
        if (blocked.isNotEmpty()) {
            Column(Modifier.fillMaxSize().statusBarsPadding().padding(d(16f, scale))) {
                CircleButton(onLeave)
                Text(blocked, color = titleInk, fontFamily = semi, fontSize = (16f * scale).sp, modifier = Modifier.padding(top = d(24f, scale)))
            }
        } else if (!ready) {
            PackDetailSkeleton(scale, onLeave)
        } else {
            val points = snap.nodes.filter { it.kind == "point" }
            val notes = snap.materials.filter { it.source == PackPageLogic.NOTE_SOURCE }
            val imports = snap.materials.filter { it.source != PackPageLogic.NOTE_SOURCE }
            val friends = snap.board.filter { !it.is_self }
            val selfXp = PackPageLogic.selfExperience(snap.board.map { it.is_self to it.experience })
            val selfRank = snap.board.firstOrNull { it.is_self }?.rank ?: 0L
            val scroll = rememberScrollState()
            LaunchedEffect(noteDetailOpen) {
                if (noteDetailOpen) {
                    scroll.scrollTo(0)
                } else if (restoreNoteScroll) {
                    restoreNoteScroll = false
                    scroll.scrollTo(savedNoteScroll)
                }
            }
            var navBottomInRoot by remember { mutableFloatStateOf(0f) }
            var titleBottomInRoot by remember { mutableFloatStateOf(Float.MAX_VALUE) }
            var tabsBottomInRoot by remember { mutableFloatStateOf(Float.MAX_VALUE) }
            val stickyTitle = titleBottomInRoot <= navBottomInRoot + 1f
            val stickyTabs = tabsBottomInRoot <= navBottomInRoot + 1f
            Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                val densityForFooter = LocalDensity.current
                val measuredFooter = with(densityForFooter) { noteFooterHeightPx.toDp() }
                val estimatedFooter = bridgeDp(12f, scale) + bridgeDp(50f, scale) + bridgeDp(69f, scale)
                val footerInset = if (noteFooterHeightPx > 0) measuredFooter else estimatedFooter
                Column(
                    Modifier
                        .fillMaxSize()
                        .then(
                            if (noteDetailOpen) Modifier.padding(bottom = footerInset).clipToBounds() else Modifier,
                        )
                        .verticalScroll(scroll)
                        .padding(bottom = if (noteDetailOpen) bridgeDp(12f, scale) else d(128f, scale)),
                ) {
                    if (!cardsListOpen && !noteDetailOpen) {
                        Spacer(Modifier.height(d(48f, scale)))
                        DetailTitle(
                            scale,
                            snap.title,
                            modifier = Modifier.onGloballyPositioned { coords ->
                                titleBottomInRoot = coords.positionInRoot().y + coords.size.height
                            },
                        )
                        if (snap.owned) OwnerChip(scale)
                        DetailTabs(
                            scale,
                            tab,
                            modifier = Modifier.onGloballyPositioned { coords ->
                                tabsBottomInRoot = coords.positionInRoot().y + coords.size.height
                            },
                        ) { tab = it }
                    }
                    when (tab) {
                        PackTab.PATH -> PublicKnowledgeMap(
                            nodes = points,
                            scale = scale,
                            showAdd = true,
                            onOpen = openNodeBegin,
                            onAdd = { knowledge = true },
                            onCurrentNodeBounds = { top, bottom ->
                                currentNodeTop = top
                                currentNodeBottom = bottom
                            },
                        )
                        PackTab.MATERIALS -> MaterialsLibraryPane(
                            scale = scale,
                            accessToken = accessToken,
                            packId = packId,
                            packTitle = snap.title,
                            notes = notes,
                            imports = imports,
                            cards = snap.cards,
                            onOpenPack = onOpenPack,
                            onStudy = { startPointPick() },
                            onOpenCourse = { node ->
                                tutorNodeId = node
                                showTutorCourse = true
                            },
                            onCardsListOpen = { cardsListOpen = it },
                            onNoteDetailOpen = { open ->
                                if (open && !noteDetailOpen) {
                                    savedNoteScroll = scroll.value
                                    noteDetailOpen = true
                                } else if (!open && noteDetailOpen) {
                                    noteDetailOpen = false
                                    restoreNoteScroll = true
                                }
                            },
                            noteFooter = noteFooter,
                        )
                        PackTab.BOARD -> BoardList(scale, ready, friends, selfXp, selfRank, ping, snap.title, snap.cards.size, packId, nestedScroll = true)
                    }
                }
                if (!cardsListOpen && !noteDetailOpen) Column(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(pageBg, pageBg.copy(alpha = 0f)))),
                ) {
                    DetailNav(
                        scale = scale,
                        tab = tab,
                        onBack = onLeave,
                        onShare = {
                            cn.com.qlutch.app.shell.ShareFlowCenter.openPackShare(
                                cn.com.qlutch.app.shell.SharePackRequest(
                                    title = snap.title,
                                    sheets = PackPageLogic.counted(PackPageLogic.CARDS, snap.cards.size),
                                    packId = packId,
                                ),
                            )
                        },
                        onMore = { moreMenuOpen = true },
                        onSearch = ping,
                        stickyTitle = if (stickyTitle) snap.title else null,
                        moreMenu = {
                            if (moreMenuOpen) {
                                val density = LocalDensity.current
                                val gapX = with(density) { d(3.5f, scale).roundToPx() }
                                val gapY = with(density) { d(6f, scale).roundToPx() }
                                Popup(
                                    popupPositionProvider = remember(gapX, gapY) { PackMenuPositionProvider(gapX, gapY) },
                                    onDismissRequest = { moreMenuOpen = false },
                                    properties = PopupProperties(focusable = true),
                                ) {
                                    PackActionMenu(scale = scale) { action ->
                                        moreMenuOpen = false
                                        when (action) {
                                            PackMenuAction.Share -> cn.com.qlutch.app.shell.ShareFlowCenter.openPackShare(
                                                cn.com.qlutch.app.shell.SharePackRequest(
                                                    title = snap.title,
                                                    sheets = PackPageLogic.counted(PackPageLogic.CARDS, snap.cards.size),
                                                    packId = packId,
                                                ),
                                            )
                                            else -> ping()
                                        }
                                    }
                                }
                            }
                        },
                        modifier = Modifier.onGloballyPositioned { coords ->
                            navBottomInRoot = coords.positionInRoot().y + coords.size.height
                        },
                    )
                    if (stickyTabs) {
                        StickyCapsuleTabs(scale, tab) { tab = it }
                    }
                }
                val currentBelow = currentNodeTop > learnBarTop - 1f
                val currentCovered = currentNodeBottom < navBottomInRoot + 1f || currentBelow
                if (noteDetailOpen && tab == PackTab.MATERIALS) {
                    NoteFooter(
                        scale = scale,
                        bridge = noteFooter,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .onSizeChanged { noteFooterHeightPx = it.height },
                    )
                } else if (!noteDetailOpen) {
                LearnBar(
                    scale = scale,
                    onStart = startPointPick,
                    onAdd = { knowledge = true },
                    showAdd = !cardsListOpen,
                    showCurrentStep = !cardsListOpen && currentCovered && points.any { it.isCurrent },
                    currentStepPointsDown = currentBelow,
                    onCurrentStep = {
                        // 滚到进行中节点：把节点顶对齐到粘性页头下方。
                        val target = (scroll.value + (currentNodeTop - navBottomInRoot - 12f * scale)).toInt().coerceAtLeast(0)
                        scope.launch { scroll.animateScrollTo(target) }
                    },
                    onBarTopInRoot = { learnBarTop = it },
                )
                }
            }
        }
        if (knowledge) {
            KnowledgeSheet(scale, onDismiss = { knowledge = false }, onImport = openImport, onClosed = ping)
        }
        if (importing) {
            ImportSheetHost(
                accessToken = accessToken,
                entry = ImportEntry.Plus,
                knownPacks = sheetPacks,
                onDismiss = { importing = false },
                onToast = { cn.com.qlutch.app.ui.showCapsule(it) },
                onOpenRecording = { _, _ -> },
                appendPackId = packId,
            )
        }
        AnimatedVisibility(
            visible = nodeBegin,
            enter = slideInVertically(tween(300)) { it } + fadeIn(tween(300)),
            exit = slideOutVertically(tween(300)) { it } + fadeOut(tween(200)),
        ) {
            NodeModeSheet(
                nodeTitle = nodeTitle,
                idle = nodeIdle,
                progressPercent = nodeProgress,
                mode = learnMode,
                expanded = beginExpanded,
                onMode = { learnMode = it },
                onExpand = {
                    beginExpanded = true
                    learnFlowHaptics(haptics)
                },
                onStart = {
                    if (learnMode == LearnMode.Memory) {
                        nodeBegin = false
                        beginPractice()
                    } else if (learnMode == LearnMode.Tutor) {
                        val node = snap.nodes.firstOrNull { it.id == learnNodeId } ?: snap.nodes.firstOrNull { it.isCurrent }
                        if (node == null) {
                            showDev()
                        } else {
                            nodeBegin = false
                            tutorNodeId = node.id
                            tutorNodeTitle = node.title.ifBlank { nodeTitle }
                            if (tutorCourseState == null) {
                                tutorCourseState = cn.com.qlutch.app.chat.course.CourseLogic.initial(tutorNodeTitle)
                            }
                            showTutorCourse = true
                        }
                    } else {
                        showDev()
                    }
                },
                onLiveRow = { showDev() },
                onParked = { showDev() },
                onDismiss = { nodeBegin = false },
            )
        }
        AnimatedVisibility(
            visible = pointPick,
            enter = slideInVertically(tween(300)) { it } + fadeIn(tween(300)),
            exit = slideOutVertically(tween(300)) { it } + fadeOut(tween(200)),
        ) {
            PointPickSheet(
                next = snap.nodes.firstOrNull { it.kind == "point" && it.isCurrent }?.let {
                    PointPickItem(it.id, it.title, it.cardCount, it.progress)
                },
                allCards = snap.cards.size,
                dueCount = 0,
                // t584u：继续学习「接下来」的「开始学习」直接进答题页，不再先弹弹层D。
                onNext = { item ->
                    pointPick = false
                    val node = snap.nodes.firstOrNull { it.id == item.id }
                    if (node != null) {
                        beginPractice()
                    } else {
                        showDev()
                    }
                },
                onParked = { showDev() },
                onBack = {
                    pointPick = false
                    onPointPickBack?.invoke()
                },
                onDismiss = { pointPick = false },
            )
        }
        val opened = openedSession
        if (practice && opened != null) {
            PracticeFlow(accessToken, packId, snap.nodes, opened, packTitle = snap.title, packCardCount = snap.cards.size, onLeave = {
                practice = false
                openedSession = null
                scope.launch {
                    val refreshed = withContext(Dispatchers.IO) {
                        runCatching { loadPack(accessToken, packId) }.getOrNull()
                    }
                    if (refreshed != null && refreshed.failure.isEmpty() && !refreshed.missing) {
                        snap = refreshed
                        ready = true
                    }
                }
            })
        }
        if (starting && !practice) {
            
            PracticeLoadingCover(onLeave = {
                startGeneration += 1
                starting = false
            })
        }
        if (showTutorCourse) {
            androidx.compose.ui.window.Dialog(
                onDismissRequest = { showTutorCourse = false },
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
            ) {
                val current = tutorCourseState ?: cn.com.qlutch.app.chat.course.CourseLogic.initial(tutorNodeTitle)
                cn.com.qlutch.app.chat.course.CourseFlow(
                    state = current,
                    scale = scale,
                    onChange = { tutorCourseState = it },
                    onClose = { showTutorCourse = false },
                    accessToken = accessToken,
                    packId = packId,
                    nodeId = tutorNodeId,
                    fromChatEntry = false,
                    onFinishedGoHome = {
                        showTutorCourse = false
                        onGoHome()
                    },
                    onDeleted = {
                        showTutorCourse = false
                        tutorCourseState = null
                    },
                )
            }
        }
    }
}

@Composable
private fun DetailNav(
    scale: Float,
    tab: PackTab,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onMore: () -> Unit,
    onSearch: () -> Unit = {},
    stickyTitle: String? = null,
    moreMenu: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = d(15.17f, scale), vertical = d(4f, scale)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NavCircle(scale, Glyph.Back, onBack)
        if (!stickyTitle.isNullOrBlank()) {
            Text(
                stickyTitle,
                color = titleInk,
                fontFamily = semi,
                fontSize = (16f * scale).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = d(8f, scale)),
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(d(6.2f, scale)), verticalAlignment = Alignment.CenterVertically) {
            NavCircle(scale, Glyph.Share, onShare)
            if (tab == PackTab.MATERIALS) NavCircle(scale, Glyph.Search, onSearch)
            Box {
                // 复用知识包首页卡片右上角三点：圆点颗粒，而非细线 Phosphor ⋮。
                Box(
                    Modifier
                        .size(d(40f, scale))
                        .clip(CircleShape)
                        .background(cn.com.qlutch.app.ui.qlutchSurface())
                        .clickable(onClick = onMore),
                    contentAlignment = Alignment.Center,
                ) {
                    PackMoreDots(
                        tint = titleInk,
                        dot = d(PACK_DOTS_DOT, scale),
                        pitch = d(PACK_DOTS_PITCH, scale),
                        modifier = Modifier.size(d(PACK_DOTS_BOX, scale)),
                    )
                }
                moreMenu?.invoke()
            }
        }
    }
}

@Composable
private fun NavCircle(scale: Float, glyph: Glyph, onClick: () -> Unit) {
    if (glyph == Glyph.Back) {
        CircleIconButton(
            onClick = onClick,
            scale = scale,
            showEdge = false,
            icon = { HeaderBackChevron(Modifier.fillMaxSize(), scale = scale) },
        )
        return
    }
    val kind = when (glyph) {
        Glyph.Back -> CircleIconKind.Back
        Glyph.Share -> CircleIconKind.Share
        Glyph.Search -> CircleIconKind.Search
        Glyph.More -> CircleIconKind.More
        Glyph.Plus, Glyph.Chevron -> CircleIconKind.Back
    }
    CircleIconButton(
        onClick = onClick,
        scale = scale,
        icon = { CircleIconMark(kind, Modifier.fillMaxSize()) },
    )
}

@Composable
private fun DetailTitle(scale: Float, title: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(start = d(16f, scale), end = d(16f, scale), top = d(28f, scale)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DetailImage("chip", Modifier.size(d(26.93f, scale), d(26.62f, scale)).clip(RoundedCornerShape(d(6f, scale))))
        Text(
            title,
            color = titleInk,
            fontFamily = semi,
            fontSize = (20f * scale).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = d(12f, scale)).weight(1f),
        )
    }
}

@Composable
private fun OwnerChip(scale: Float) {
    Row(
        Modifier
            .padding(start = d(16f, scale), top = d(12f, scale))
            .height(d(42.1f, scale))
            .clip(RoundedCornerShape(d(21.05f, scale)))
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .border(d(0.93f, scale), cn.com.qlutch.app.ui.qlutchBorder(hairline), RoundedCornerShape(d(21.05f, scale)))
            .padding(start = d(8f, scale), end = d(12f, scale)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DetailImage("avatar", Modifier.size(d(26.31f, scale)).clip(CircleShape))
        Text(
            PackPageLogic.OWNED,
            color = titleInk,
            fontFamily = semi,
            fontSize = (14f * scale).sp,
            modifier = Modifier.padding(start = d(9f, scale)),
        )
    }
}

@Composable
private fun DetailTabs(scale: Float, selected: PackTab, modifier: Modifier = Modifier, onSelect: (PackTab) -> Unit) {
    val tabs = listOf(
        PackTab.PATH to PackPageLogic.TAB_PATH,
        PackTab.MATERIALS to PackPageLogic.TAB_MATERIALS,
        PackTab.BOARD to PackPageLogic.TAB_BOARD,
    )
    Column(modifier.padding(top = d(22f, scale))) {
        Row(Modifier.fillMaxWidth().padding(horizontal = d(16f, scale))) {
            tabs.forEach { (kind, label) ->
                val on = kind == selected
                Text(
                    label,
                    color = if (on) titleInk else tabMuted,
                    fontFamily = if (on) semi else regular,
                    fontSize = (17f * scale).sp,
                    modifier = Modifier.width(d(104.5f, scale)).clickable { onSelect(kind) },
                )
            }
        }
        Box(
            Modifier
                .padding(start = d(16f, scale), end = d(16f, scale), top = d(16f, scale))
                .fillMaxWidth()
                .height(d(0.62f, scale))
                .background(hairline),
        )
    }
}

@Composable
private fun StickyCapsuleTabs(scale: Float, selected: PackTab, onSelect: (PackTab) -> Unit) {
    PublicCapsuleTabs(
        tabs = listOf(
            PublicCapsuleTab(PackTab.PATH.name, PackPageLogic.TAB_PATH),
            PublicCapsuleTab(PackTab.MATERIALS.name, PackPageLogic.TAB_MATERIALS),
            PublicCapsuleTab(PackTab.BOARD.name, PackPageLogic.TAB_BOARD),
        ),
        selectedId = selected.name,
        scale = scale,
        onSelect = { id ->
            PackTab.entries.firstOrNull { it.name == id }?.let(onSelect)
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PathList(scale: Float, points: List<PackNodeView>, onOpen: (PackNodeView) -> Unit, onAdd: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = d(16f, scale), end = d(16f, scale), top = d(24f, scale), bottom = d(128f, scale)),
        verticalArrangement = Arrangement.spacedBy(d(26f, scale)),
    ) {
        points.forEachIndexed { index, node ->
            PathNode(scale, node, PackPageLogic.pathIndent(index), PackPageLogic.nodeTitleGap(index), onOpen)
        }
        AddPointNode(scale, PackPageLogic.pathIndent(points.size), onAdd)
    }
}

@Composable
private fun PathNode(scale: Float, node: PackNodeView, indent: Int, titleGap: Float, onOpen: (PackNodeView) -> Unit) {
    val face = PackPageLogic.pathFace(node.crystal, node.isCurrent)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = d(indent.toFloat(), scale))
            .clickable { onOpen(node) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NodeArt(scale, face, node.progress, pulsing = !node.cardGeneration.isNullOrEmpty())
        Column(Modifier.padding(start = d(titleGap, scale)).weight(1f)) {
            Text(node.title, color = titleInk, fontFamily = semi, fontSize = (14f * scale).sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                PackPageLogic.questionLine(node.cardCount),
                color = tabMuted,
                fontFamily = regular,
                fontSize = (12f * scale).sp,
                modifier = Modifier.padding(top = d(4f, scale)),
            )
        }
    }
}

@Composable
private fun NodeArt(scale: Float, face: PathFace, percent: Int?, pulsing: Boolean = false) {
    val side = d(68.4f, scale)
    val pulseAlpha = if (pulsing) {
        val transition = rememberInfiniteTransition(label = "cardGenerating")
        val alpha by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 650, easing = LinearEasing), RepeatMode.Reverse),
            label = "cardGeneratingAlpha",
        )
        alpha
    } else 1f
    Box(Modifier.size(side).graphicsLayer { alpha = pulseAlpha }, contentAlignment = Alignment.Center) {
        when (face) {
            PathFace.DONE -> DetailImage("check", Modifier.size(side))
            PathFace.SPROUT -> {
                DetailImage("ripple", Modifier.width(d(95f, scale)).height(d(40f, scale)).align(Alignment.BottomCenter))
                DetailImage("sprout", Modifier.size(side))
            }
            PathFace.SPROUT_MUTED -> DetailImage("sprout-muted", Modifier.size(side))
            PathFace.PROGRESS -> FacetedProgressRing(
                size = side,
                progress = percent ?: 0,
                showsLabel = percent != null,
            )
        }
    }
}

@Composable
private fun AddPointNode(scale: Float, indent: Int, onAdd: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = d(indent.toFloat(), scale))
            .clickable(onClick = onAdd),
        verticalAlignment = Alignment.Top,
    ) {
        DetailImage("plus-node", Modifier.size(d(68.4f, scale)))
        Text(
            PackPageLogic.ADD_POINT,
            color = titleInk,
            fontFamily = semi,
            fontSize = (14f * scale).sp,
            modifier = Modifier.padding(
                start = d(PackPageLogic.addPointTitleGap(), scale),
                top = d(PackPageLogic.addPointTitleTopInset(), scale),
            ),
        )
    }
}

@Composable
private fun BoxScope.LearnBar(
    scale: Float,
    onStart: () -> Unit,
    onAdd: () -> Unit,
    showAdd: Boolean = true,
    showCurrentStep: Boolean = false,
    currentStepPointsDown: Boolean = false,
    onCurrentStep: () -> Unit = {},
    onBarTopInRoot: (Float) -> Unit = {},
) {
    Column(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to Color.White.copy(alpha = 0f),
                        0.35f to Color.White.copy(alpha = 0.92f),
                        1f to Color.White,
                    ),
                ),
            )
            .padding(start = d(16f, scale), end = d(16f, scale), top = d(20f, scale), bottom = d(28f, scale))
            .onGloballyPositioned { coords ->
                onBarTopInRoot(coords.positionInRoot().y)
            },
        verticalArrangement = Arrangement.spacedBy(d(12f, scale)),
    ) {
        // 当前进度用公共 ActionButton；箭头永远指向进行中节点（下方→ArrowDown，上方→ArrowUp）。
        Box(
            Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            if (showCurrentStep) {
                ActionButton(
                    type = ActionButtonType.Secondary,
                    label = PackPageLogic.CURRENT_STEP,
                    onClick = onCurrentStep,
                    modifier = Modifier.shadow(d(6f, scale), RoundedCornerShape(999.dp)),
                    scale = scale,
                    showEdge = true,
                    iconSize = 18f,
                    heightPx = 44f,
                    hugWidth = true,
                    icon = {
                        val arrowInk = titleInk
                        Canvas(
                            Modifier
                                .size(d(18f, scale))
                                .graphicsLayer { if (currentStepPointsDown) rotationZ = 180f },
                        ) {
                            drawPhosphor(PhosphorIcon.ArrowUp, arrowInk)
                        }
                    },
                )
            }
            if (showAdd) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .size(d(63.76f, scale))
                    .shadow(d(8f, scale), CircleShape)
                    .clip(CircleShape)
                    .background(if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.page else titleInk)
                    .then(if (cn.com.qlutch.app.ui.qlutchDarkActive()) Modifier.border(d(2f, scale), cn.com.qlutch.app.ui.QlutchDarkTheme.primaryStroke, CircleShape) else Modifier)
                    .clickable(onClick = onAdd),
                contentAlignment = Alignment.Center,
            ) {
                GlyphMark(Glyph.Plus, Color.White, Modifier.size(d(23.83f, scale)))
            }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(d(50.45f, scale))
                .clip(RoundedCornerShape(d(25.22f, scale)))
                .background(if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.page else titleInk)
                .then(if (cn.com.qlutch.app.ui.qlutchDarkActive()) Modifier.border(d(2f, scale), cn.com.qlutch.app.ui.QlutchDarkTheme.primaryStroke, RoundedCornerShape(d(25.22f, scale))) else Modifier)
                .clickable(onClick = onStart),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DetailImage("deck", Modifier.size(d(25.38f, scale), d(16.71f, scale)))
            Text(
                PackPageLogic.START,
                color = if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else Color.White,
                fontFamily = semi,
                fontSize = (14f * scale).sp,
                modifier = Modifier.padding(start = d(8f, scale)),
            )
        }
    }
}

@Composable
private fun MaterialsList(
    scale: Float,
    notes: List<KnowledgeMaterialItem>,
    imports: List<KnowledgeMaterialItem>,
    cards: List<Pair<String, String>>,
    expanded: Boolean,
    onExpand: () -> Unit,
    onImport: () -> Unit,
    onNote: () -> Unit,
    onCards: () -> Unit,
    onHighlight: () -> Unit,
    onEarn: () -> Unit,
    nestedScroll: Boolean = false,
) {
    val base = Modifier
        .fillMaxWidth()
        .padding(start = d(16f, scale), end = d(16f, scale), top = d(16f, scale), bottom = if (nestedScroll) d(24f, scale) else d(128f, scale))
    Column(
        (if (nestedScroll) base else base.fillMaxSize().verticalScroll(rememberScrollState())),
        verticalArrangement = Arrangement.spacedBy(d(14f, scale)),
    ) {
        EarnCard(scale, onEarn)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(d(8f, scale))) {
            ActionTile(scale, "tile-import", PackPageLogic.ADD_IMPORT, Modifier.weight(1f), onImport)
            ActionTile(scale, "tile-note", PackPageLogic.ADD_NOTE, Modifier.weight(1f), onNote)
        }
        if (cards.isNotEmpty()) {
            SectionHead(scale, PackPageLogic.counted(PackPageLogic.CARDS, cards.size), onCards)
            HighlightBar(scale, onHighlight)
            val shown = PackPageLogic.visibleCardCount(cards.size, expanded)
            cards.take(shown).forEach { card ->
                val title = card.second.ifBlank { PackPageLogic.UNNAMED }
                Text(
                    title,
                    color = cardInk,
                    fontFamily = regular,
                    fontSize = (12f * scale).sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(d(1f, scale), RoundedCornerShape(d(16f, scale)))
                        .clip(RoundedCornerShape(d(16f, scale)))
                        .background(cn.com.qlutch.app.ui.qlutchSurface())
                        .padding(d(16f, scale)),
                )
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    PackPageLogic.VIEW_ALL,
                    color = cardInk,
                    fontFamily = medium,
                    fontSize = (13f * scale).sp,
                    modifier = Modifier
                        .height(d(32.55f, scale))
                        .clip(RoundedCornerShape(d(16.3f, scale)))
                        .background(cn.com.qlutch.app.ui.qlutchSurface())
                        .border(d(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE8E9EB)), RoundedCornerShape(d(16.3f, scale)))
                        .clickable(onClick = onExpand)
                        .padding(horizontal = d(18f, scale), vertical = d(7f, scale)),
                )
            }
        }
        if (notes.isNotEmpty()) {
            SectionHead(scale, PackPageLogic.counted(PackPageLogic.NOTES, notes.size), onNote)
            notes.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(d(8f, scale))) {
                    row.forEach { item ->
                        NoteCard(scale, item.filename?.takeIf { it.isNotBlank() } ?: PackPageLogic.UNNAMED, Modifier.weight(1f))
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        if (imports.isNotEmpty()) {
            SectionHead(scale, PackPageLogic.counted(PackPageLogic.IMPORTS, imports.size), onImport)
            imports.forEach { item ->
                ImportCard(scale, item.filename?.takeIf { it.isNotBlank() } ?: item.content_type)
            }
        }
    }
}

@Composable
private fun EarnCard(scale: Float, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(d(98f, scale))
            .shadow(d(2f, scale), RoundedCornerShape(d(16f, scale)))
            .clip(RoundedCornerShape(d(16f, scale)))
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .clickable(onClick = onClick)
            .padding(horizontal = d(16f, scale)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DetailImage("coin", Modifier.size(d(36f, scale)))
        Column(Modifier.padding(start = d(12f, scale)).weight(1f)) {
            Text(PackPageLogic.EARN_TITLE, color = cardInk, fontFamily = medium, fontSize = (14f * scale).sp)
            Text(PackPageLogic.EARN_SUB, color = meta, fontFamily = regular, fontSize = (12f * scale).sp, modifier = Modifier.padding(top = d(4f, scale)))
        }
        GlyphMark(Glyph.Share, titleInk, Modifier.size(d(16f, scale)))
    }
}

@Composable
private fun ActionTile(scale: Float, art: String, label: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .height(d(96f, scale))
            .shadow(d(2f, scale), RoundedCornerShape(d(16f, scale)))
            .clip(RoundedCornerShape(d(16f, scale)))
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        DetailImage(art, Modifier.size(d(40f, scale)))
        Text(label, color = cardInk, fontFamily = medium, fontSize = (13f * scale).sp, modifier = Modifier.padding(top = d(8f, scale)))
    }
}

@Composable
private fun SectionHead(scale: Float, title: String, onPlus: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = d(4f, scale)), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = cardInk, fontFamily = semi, fontSize = (14f * scale).sp, modifier = Modifier.weight(1f))
        Box(Modifier.size(d(24f, scale)).clickable(onClick = onPlus), contentAlignment = Alignment.Center) {
            GlyphMark(Glyph.Plus, cardInk, Modifier.size(d(12.38f, scale)))
        }
    }
}

@Composable
private fun HighlightBar(scale: Float, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(d(39.62f, scale))
            .clip(RoundedCornerShape(d(20f, scale)))
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .border(d(1f, scale), hintLine, RoundedCornerShape(d(20f, scale)))
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DetailImage("wand", Modifier.size(d(22.29f, scale)))
        Text(PackPageLogic.HIGHLIGHT, color = meta, fontFamily = regular, fontSize = (12f * scale).sp, modifier = Modifier.padding(start = d(8f, scale)))
    }
}

@Composable
private fun NoteCard(scale: Float, title: String, modifier: Modifier) {
    Column(
        modifier
            .height(d(124f, scale))
            .shadow(d(1f, scale), RoundedCornerShape(d(16f, scale)))
            .clip(RoundedCornerShape(d(16f, scale)))
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .padding(d(12f, scale)),
    ) {
        Text(title, color = cardInk, fontFamily = semi, fontSize = (14f * scale).sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ImportCard(scale: Float, title: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(d(1f, scale), RoundedCornerShape(d(16f, scale)))
            .clip(RoundedCornerShape(d(16f, scale)))
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .padding(d(12f, scale)),
    ) {
        Box(
            Modifier.fillMaxWidth().height(d(110f, scale)).clip(RoundedCornerShape(d(12f, scale))).background(cn.com.qlutch.app.ui.qlutchSurface(well)),
            contentAlignment = Alignment.Center,
        ) {
            DetailImage("doc", Modifier.size(d(66f, scale), d(90f, scale)))
        }
        Text(title, color = cardInk, fontFamily = semi, fontSize = (12f * scale).sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = d(8f, scale)))
    }
}

@Composable
private fun BoardList(
    scale: Float,
    ready: Boolean,
    friends: List<KnowledgePackLeaderboardEntry>,
    selfXp: Long,
    selfRank: Long,
    onClosed: () -> Unit,
    packTitle: String,
    cardCount: Int,
    packId: String,
    nestedScroll: Boolean = false,
) {
    val showEmpty = ready && friends.isEmpty()
    val base = Modifier
        .fillMaxWidth()
        .padding(start = d(16f, scale), end = d(16f, scale), top = d(16f, scale), bottom = if (nestedScroll) d(24f, scale) else d(128f, scale))
    Column(
        (if (nestedScroll) base else base.fillMaxSize().verticalScroll(rememberScrollState())),
        verticalArrangement = Arrangement.spacedBy(d(12f, scale)),
    ) {
        LiveCard(scale, onClosed)
        RankRow(scale, PackPageLogic.YOU, PackPageLogic.xpLine(selfXp), selfRank, you = true)
        if (friends.isNotEmpty()) {
            friends.forEach { friend ->
                RankRow(scale, friend.display_name, PackPageLogic.xpLine(friend.experience), friend.rank, you = false)
            }
        } else if (showEmpty) {
            Column(
                Modifier.fillMaxWidth().padding(top = d(36f, scale)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(d(96.57f, scale)), contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxSize().clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface(well)))
                    DetailImage("telescope", Modifier.size(d(57.57f, scale)))
                }
                Text(PackPageLogic.EMPTY_TITLE, color = cardInk, fontFamily = semi, fontSize = (18f * scale).sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = d(16f, scale)))
                Text(PackPageLogic.EMPTY_BODY, color = meta, fontFamily = regular, fontSize = (14f * scale).sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = d(6f, scale)))
            }
            SharePackButton(scale) {
                cn.com.qlutch.app.shell.ShareFlowCenter.openPackShare(
                    cn.com.qlutch.app.shell.SharePackRequest(
                        title = packTitle,
                        sheets = "$cardCount 张卡片",
                        packId = packId,
                    )
                )
            }
        }
    }
}

@Composable
private fun LiveCard(scale: Float, onStart: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(d(98f, scale))
            .shadow(d(2f, scale), RoundedCornerShape(d(16f, scale)))
            .clip(RoundedCornerShape(d(16f, scale)))
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .padding(horizontal = d(16f, scale)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DetailImage("gamepad", Modifier.size(d(37.14f, scale)))
        Column(Modifier.padding(start = d(12f, scale)).weight(1f)) {
            Text(PackPageLogic.LIVE_TITLE, color = cardInk, fontFamily = semi, fontSize = (14f * scale).sp)
            Text(PackPageLogic.LIVE_SUB, color = meta, fontFamily = regular, fontSize = (11f * scale).sp, modifier = Modifier.padding(top = d(2f, scale)))
        }
        Text(
            PackPageLogic.LIVE_START,
            color = cardInk,
            fontFamily = semi,
            fontSize = (12f * scale).sp,
            modifier = Modifier
                .height(d(27.86f, scale))
                .clip(RoundedCornerShape(d(14f, scale)))
                .background(cn.com.qlutch.app.ui.qlutchSurface())
                .border(d(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(liveLine), RoundedCornerShape(d(14f, scale)))
                .clickable(onClick = onStart)
                .padding(horizontal = d(16f, scale), vertical = d(5f, scale)),
        )
    }
}

@Composable
private fun RankRow(scale: Float, name: String, xp: String, rank: Long, you: Boolean) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(d(77.07f, scale))
            .clip(RoundedCornerShape(d(16f, scale)))
            .background(youWash)
            .padding(horizontal = d(8f, scale)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(d(40f, scale)).clip(CircleShape).background(gold), contentAlignment = Alignment.Center) {
            Text(if (rank > 0) rank.toString() else "–", color = goldInk, fontFamily = semi, fontSize = (14f * scale).sp)
        }
        if (you) {
            DetailImage("avatar", Modifier.padding(start = d(8f, scale)).size(d(26f, scale)).clip(CircleShape))
        } else {
            Box(
                Modifier.padding(start = d(8f, scale)).size(d(26f, scale)).clip(CircleShape).background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Text(name.take(1), color = youGreen, fontFamily = semi, fontSize = (12f * scale).sp)
            }
        }
        Text(
            name,
            color = youGreen,
            fontFamily = semi,
            fontSize = (14f * scale).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = d(8f, scale)).weight(1f),
        )
        Text(
            xp,
            color = Color.White,
            fontFamily = semi,
            fontSize = (12f * scale).sp,
            modifier = Modifier
                .clip(RoundedCornerShape(d(12f, scale)))
                .background(youGreen)
                .padding(horizontal = d(10f, scale), vertical = d(3f, scale)),
        )
    }
}

@Composable
private fun SharePackButton(scale: Float, onClick: () -> Unit) {
    ActionButton(
        type = ActionButtonType.Secondary,
        label = PackPageLogic.SHARE,
        onClick = onClick,
        modifier = Modifier.padding(vertical = d(8f, scale)),
        scale = scale,
        icon = { GlyphMark(Glyph.Share, cn.com.qlutch.app.ui.qlutchInk(PublicTone.ink), Modifier.fillMaxSize()) },
    )
}

@Composable
private fun KnowledgeSheet(scale: Float, onDismiss: () -> Unit, onImport: () -> Unit, onClosed: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(scrim).clickable(onClick = onDismiss))
        Column(
            Modifier
                .align(Alignment.Center)
                .padding(horizontal = d(16.1f, scale))
                .fillMaxWidth()
                .clip(RoundedCornerShape(d(30.95f, scale)))
                .background(cn.com.qlutch.app.ui.qlutchSurface())
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(d(16f, scale)),
            verticalArrangement = Arrangement.spacedBy(d(8f, scale)),
        ) {
            SheetRow(scale, "sheet-import", PackPageLogic.ROW_IMPORT, PackPageLogic.SUB_IMPORT, onImport)
            SheetRow(scale, "sheet-cards", PackPageLogic.ROW_CARDS, PackPageLogic.SUB_CARDS, onClosed)
            SheetRow(scale, "sheet-course", PackPageLogic.ROW_COURSE, PackPageLogic.SUB_COURSE, onClosed)
            SheetRow(scale, "sheet-notes", PackPageLogic.ROW_NOTES, PackPageLogic.SUB_NOTES, onClosed)
        }
    }
}

@Composable
private fun SheetRow(scale: Float, art: String, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = d(94.7f, scale))
            .clip(RoundedCornerShape(d(21.05f, scale)))
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .border(d(1.86f, scale), cn.com.qlutch.app.ui.qlutchBorder(rowLine), RoundedCornerShape(d(21.05f, scale)))
            .clickable(onClick = onClick)
            .padding(horizontal = d(16f, scale), vertical = d(12f, scale)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DetailImage(art, Modifier.size(d(40f, scale)))
        Column(Modifier.padding(start = d(12f, scale)).weight(1f)) {
            Text(title, color = sheetInk, fontFamily = semi, fontSize = (18f * scale).sp)
            Text(subtitle, color = sheetSub, fontFamily = regular, fontSize = (14f * scale).sp, maxLines = 2, modifier = Modifier.padding(top = d(2f, scale)))
        }
        GlyphMark(Glyph.Chevron, cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF64748B)), Modifier.size(d(8.36f, scale), d(15.17f, scale)))
    }
}

@Composable
private fun GlyphMark(kind: Glyph, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = minOf(w, h) * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            Glyph.Back -> {
                val path = Path().apply {
                    moveTo(w * 0.72f, h * 0.12f)
                    lineTo(w * 0.28f, h * 0.5f)
                    lineTo(w * 0.72f, h * 0.88f)
                }
                drawPath(path, color, style = stroke)
            }
            Glyph.Chevron -> {
                val path = Path().apply {
                    moveTo(w * 0.28f, h * 0.12f)
                    lineTo(w * 0.72f, h * 0.5f)
                    lineTo(w * 0.28f, h * 0.88f)
                }
                drawPath(path, color, style = stroke)
            }
            Glyph.Share -> {
                val box = Path().apply {
                    moveTo(w * 0.2f, h * 0.42f)
                    lineTo(w * 0.2f, h * 0.86f)
                    lineTo(w * 0.8f, h * 0.86f)
                    lineTo(w * 0.8f, h * 0.42f)
                }
                drawPath(box, color, style = stroke)
                val arrow = Path().apply {
                    moveTo(w * 0.5f, h * 0.62f)
                    lineTo(w * 0.5f, h * 0.12f)
                    moveTo(w * 0.32f, h * 0.3f)
                    lineTo(w * 0.5f, h * 0.12f)
                    lineTo(w * 0.68f, h * 0.3f)
                }
                drawPath(arrow, color, style = stroke)
            }
            Glyph.More -> {
                val r = minOf(w, h) * 0.12f
                listOf(0.18f, 0.5f, 0.82f).forEach { cx ->
                    drawCircle(color, r, androidx.compose.ui.geometry.Offset(w * cx, h * 0.5f))
                }
            }
            Glyph.Search -> {
                drawCircle(color, w * 0.32f, androidx.compose.ui.geometry.Offset(w * 0.42f, h * 0.42f), style = stroke)
                val handle = Path().apply {
                    moveTo(w * 0.64f, h * 0.64f)
                    lineTo(w * 0.88f, h * 0.88f)
                }
                drawPath(handle, color, style = stroke)
            }
            Glyph.Plus -> {
                val bar = Path().apply {
                    moveTo(w * 0.5f, h * 0.12f)
                    lineTo(w * 0.5f, h * 0.88f)
                    moveTo(w * 0.12f, h * 0.5f)
                    lineTo(w * 0.88f, h * 0.5f)
                }
                drawPath(bar, color, style = Stroke(width = minOf(w, h) * 0.12f, cap = StrokeCap.Round))
            }
        }
    }
}

@Composable
private fun DetailImage(name: String, modifier: Modifier) {
    val context = LocalContext.current
    val bitmap = remember(name) {
        runCatching { context.assets.open("pack-detail-v1/$name.png").use { decodePackBitmap(it) } }.getOrNull()
    }
    if (bitmap != null) {
        Image(bitmap, contentDescription = null, modifier = modifier, contentScale = ContentScale.Fit)
    } else {
        Box(modifier.clip(RoundedCornerShape(8.dp)).background(cn.com.qlutch.app.ui.qlutchSurface(well)))
    }
}

@Composable
internal fun CircleButton(onClick: () -> Unit, close: Boolean = false) {
    if (close) {
        CircleIconButton(
            onClick = onClick,
            icon = { CircleIconMark(CircleIconKind.Close, Modifier.fillMaxSize()) },
        )
    } else {
        CircleIconButton(
            onClick = onClick,
            showEdge = false,
            icon = { HeaderBackChevron(Modifier.fillMaxSize()) },
        )
    }
}

internal fun decodePackBitmap(stream: java.io.InputStream): androidx.compose.ui.graphics.ImageBitmap? {
    val bytes = stream.readBytes()
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    val edge = maxOf(bounds.outWidth, bounds.outHeight)
    var sample = 1
    while (edge / sample > 512 && sample < 16) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
}



@Composable
private fun PackDetailSkeleton(scale: Float, onLeave: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = d(16f, scale))) {
        Row(Modifier.fillMaxWidth().height(d(48f, scale)), verticalAlignment = Alignment.CenterVertically) {
            CircleButton(onLeave)
            Spacer(Modifier.weight(1f))
            SkeletonBlock(Modifier.size(d(36f, scale)), shape = CircleShape)
            Spacer(Modifier.width(d(8f, scale)))
            SkeletonBlock(Modifier.size(d(36f, scale)), shape = CircleShape)
        }
        Spacer(Modifier.height(d(12f, scale)))
        SkeletonBlock(Modifier.width(d(180f, scale)).height(d(28f, scale)), cornerRadius = 8f * scale)
        Spacer(Modifier.height(d(10f, scale)))
        SkeletonBlock(Modifier.width(d(72f, scale)).height(d(22f, scale)), cornerRadius = 999f)
        Spacer(Modifier.height(d(16f, scale)))
        Row(horizontalArrangement = Arrangement.spacedBy(d(12f, scale))) {
            repeat(3) {
                SkeletonBlock(Modifier.width(d(72f, scale)).height(d(28f, scale)), cornerRadius = 999f)
            }
        }
        Spacer(Modifier.height(d(20f, scale)))
        repeat(5) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = d(10f, scale)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(d(12f, scale)),
            ) {
                SkeletonBlock(Modifier.size(d(52f, scale)), shape = CircleShape)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(d(8f, scale))) {
                    SkeletonBlock(Modifier.fillMaxWidth().height(d(16f, scale)), cornerRadius = 6f * scale)
                    SkeletonBlock(Modifier.width(d(120f, scale)).height(d(12f, scale)), cornerRadius = 6f * scale)
                }
            }
        }
    }
}

private fun loadPack(accessToken: String, packId: String): PackSnapshot {
    val packPath = "/v1/knowledge/packs/${encodeQuery(packId)}"
    val detail = wireRequest(ApiConfig.BASE_URL, "GET", packPath, accessToken)
    val detailProblem = detail?.let { parseApiProblem(it.status, it.text) }
    val parsed = if (detail != null && detail.status == 200) {
        runCatching { parseKnowledgePackDetail(detail.text) }.getOrNull()
    } else {
        null
    }
    val decision = PackPageLogic.decidePackOpen(
        detail?.status,
        detailProblem?.code.orEmpty(),
        detailProblem?.displayMessage.orEmpty(),
        parsed != null,
        parsed?.owned_by_me == true,
    )
    when (decision.kind) {
        PackOpen.Missing -> return PackSnapshot(missing = true)
        PackOpen.AuthExpired -> return PackSnapshot(authMessage = decision.message)
        PackOpen.Failed -> return PackSnapshot(failure = decision.message)
        PackOpen.Ready -> Unit
    }
    val pack = parsed ?: return PackSnapshot(failure = PackPageLogic.LOAD_FAILED)
    val mapRaw = wireRequest(ApiConfig.BASE_URL, "GET", "$packPath/map", accessToken)
    val mapProblem = mapRaw?.let { parseApiProblem(it.status, it.text) }
    val map = if (mapRaw != null && mapRaw.status == 200) {
        runCatching { parseKnowledgePackMap(mapRaw.text) }.getOrNull()
    } else {
        null
    }
    val mapDecision = PackPageLogic.decidePackOpen(
        mapRaw?.status,
        mapProblem?.code.orEmpty(),
        mapProblem?.displayMessage.orEmpty(),
        map != null,
        true,
    )
    when (mapDecision.kind) {
        PackOpen.Missing -> return PackSnapshot(missing = true)
        PackOpen.AuthExpired -> return PackSnapshot(authMessage = mapDecision.message)
        PackOpen.Failed -> return PackSnapshot(failure = mapDecision.message)
        PackOpen.Ready -> Unit
    }
    val nodes = map?.nodes.orEmpty().map { it.toView() }
    val api = QlutchClient(ApiConfig.BASE_URL)
    // 生成客户端不做会话管理：页面层 token 是冷启动快照，刷新轮换后已失效，先换成当前有效 access token（口径同 wireRequest）。
    val sessionBearer = cn.com.qlutch.app.AuthSession.bearerFor(accessToken)
    val materials = runCatching { api.listKnowledgePackMaterials(packId, bearer = sessionBearer) }.getOrNull()?.body?.items.orEmpty()
    val cards = runCatching { api.listKnowledgePackPracticeCards(packId, bearer = sessionBearer) }.getOrNull()?.body?.items.orEmpty().map { it.card_id to (it.title ?: "") }
    val board = runCatching { api.getKnowledgePackLeaderboard(packId, bearer = sessionBearer) }.getOrNull()?.body?.items.orEmpty()
    return PackSnapshot(pack.title, pack.owned_by_me, nodes, materials, cards, board)
}

private fun KnowledgeMapNode.toView() = PackNodeView(
    id = node_id,
    kind = kind,
    title = title,
    position = position.toInt(),
    crystal = crystal_state,
    cardCount = practice_card_count?.toInt() ?: 0,
    isCurrent = is_current == true,
    parentId = parent_id.orEmpty(),
    progress = progress_percent?.toInt(),
    cardGeneration = card_generation_status,
)
