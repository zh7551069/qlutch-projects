package cn.com.qlutch.app.home

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.view.WindowManager
import cn.com.qlutch.app.ui.FacetedProgressRing
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import cn.com.qlutch.app.R
import cn.com.qlutch.app.ui.PublicRewardCardSpec
import cn.com.qlutch.app.ui.PublicRewardCardOverlay
import cn.com.qlutch.app.ui.PublicRewardCardFactory
import cn.com.qlutch.app.ui.RewardDayTextPending
import cn.com.qlutch.app.ui.PublicQuestionCardBody
import cn.com.qlutch.app.ui.PublicQuestionOptionUi
import cn.com.qlutch.app.ui.PublicQuestionToolUi
import cn.com.qlutch.app.ui.PublicQuestionToolsLayout
import cn.com.qlutch.app.ui.PublicQuestionTone
import cn.com.qlutch.app.ui.ActionButtonType
import cn.com.qlutch.app.ui.ActionButton
import cn.com.qlutch.app.splash.ReduceMotion
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import cn.com.qlutch.app.ui.PublicIcon
import cn.com.qlutch.app.ui.PublicIconMark
import cn.com.qlutch.app.ui.PublicSheet
import cn.com.qlutch.app.ui.PackMoreDots
import cn.com.qlutch.app.ui.PACK_DOTS_BOX
import cn.com.qlutch.app.ui.PACK_DOTS_DOT
import cn.com.qlutch.app.ui.PACK_DOTS_PITCH
import cn.com.qlutch.app.ui.PackMenuPositionProvider
import cn.com.qlutch.app.ui.publicSheetScreenCapHeight
import cn.com.qlutch.app.ui.CircleIconButton
import cn.com.qlutch.app.ui.CircleIconMark
import cn.com.qlutch.app.ui.CircleIconKind
import cn.com.qlutch.app.ui.PhosphorIcon
import cn.com.qlutch.app.ui.drawPhosphor
import androidx.compose.ui.text.style.TextOverflow
import cn.com.qlutch.app.ui.TopToastCenter
import cn.com.qlutch.app.ui.TopToastKind
import dev.qlutch.contract.PracticeAnswerResponse
import dev.qlutch.contract.PracticeOptionVerdict
import dev.qlutch.contract.PracticeSession
import dev.qlutch.contract.PracticeSessionCard
import dev.qlutch.contract.PracticeSessionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min
import android.graphics.ImageDecoder
import android.graphics.drawable.Animatable
import android.graphics.drawable.AnimatedImageDrawable
import android.widget.ImageView
import androidx.compose.ui.viewinterop.AndroidView
import cn.com.qlutch.app.ui.HeaderBackChevron

private const val PracticeFocusCooldownCode = "PRACTICE_FOCUS_COOLDOWN"
private const val PracticeActionMismatchCode = "PRACTICE_ACTION_MISMATCH"
private val paperLight = Color(0xFFF6F8FF)
private val paper: Color
    get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else paperLight
private val ink = Color(0xFF20244A)
private val muted = Color(0xFF9298BC)
private val brand = Color(0xFF6C5CE7)
private val brandSoft = Color(0xFFE4DEFF)
private val correctBg = Color(0xFFD9F7EF)
private val wrongBg = Color(0xFFFFE8E8)
private val optionBg = Color(0xFFF3F1FA)
private val loadBgLight = Color(0xFFF2F5F7)
private val loadBg: Color
    get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else loadBgLight
private val semi = FontFamily(Font(R.font.noto_sans_sc_semibold, FontWeight.SemiBold))
private val extrabold = FontFamily(Font(R.font.noto_sans_sc_extrabold, FontWeight.ExtraBold))
private val medium = FontFamily(Font(R.font.noto_sans_sc_medium, FontWeight.Medium))
private val regular = FontFamily(Font(R.font.noto_sans_sc_regular))
private val greenNew = Color(0xFF00BFA6)

private data class AnsweredPracticeRow(
    val cardId: String,
    val stem: String,
    val answerText: String,
)

private enum class PracticePhase { Loading, Failed, Question, Result, Solution, MonsterEgg, StreakReminder }

@Composable
// t599u：开局请求在知识包页完成，成功后把已拿到的 session 传进来，这里不再 POST 开局，直接进答题。
internal fun PracticeFlow(
    accessToken: String,
    packId: String,
    nodes: List<PackNodeView>,
    opened: PracticeSession,
    onLeave: () -> Unit,
    packTitle: String = "",
    packCardCount: Int = 0,
) {
    KeepPracticeWindowStill()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reduceMotion = remember { ReduceMotion.isEnabled(context) }
    val current = PracticeRules.trail(nodes, nodes.firstOrNull { it.kind == "point" && it.isCurrent }?.id.orEmpty())
    val nodeId = nodes.firstOrNull { it.kind == "point" && it.isCurrent }?.id
    // 知识包主题色：详情接口不带 color，取已有目录接口 catalog/mine 里该包的 color；取不到用服务端默认 #6C5CE7。
    var packThemeHex by remember(packId) { mutableStateOf("") }
    LaunchedEffect(packId, accessToken) {
        val hex = withContext(Dispatchers.IO) {
            val remote = cn.com.qlutch.app.shell.ShellRemote()
            listOf(
                runCatching { remote.mine(accessToken) }.getOrNull(),
                runCatching { remote.official(accessToken) }.getOrNull(),
                runCatching { remote.public(accessToken, "", "", "") }.getOrNull(),
            ).firstNotNullOfOrNull { loaded -> loaded?.value?.firstOrNull { it.pack_id == packId }?.color }
        }
        if (!hex.isNullOrBlank()) packThemeHex = hex
    }
    val packTheme = cn.com.qlutch.app.shell.ShellRules.barColor(packThemeHex.ifBlank { "#6C5CE7" })
    var settingsOpen by remember { mutableStateOf(false) }
    var phase by remember { mutableStateOf(PracticePhase.Question) }
    var streakReminderSnap by remember { mutableStateOf<cn.com.qlutch.app.ui.StreakSnapshot?>(null) }
    var failure by remember { mutableStateOf("") }
    var session by remember { mutableStateOf<PracticeSession?>(opened) }
    val openedIndex = opened.cards.indexOfFirst { it.card_id == opened.current_card_id }.coerceAtLeast(0)
    var cardIndex by remember { mutableIntStateOf(openedIndex) }
    var answerCursor by remember { mutableIntStateOf(openedIndex) }
    var browseIndex by remember { mutableStateOf<Int?>(null) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var judged by remember { mutableStateOf<PracticeAnswerResponse?>(null) }
    var hints by remember { mutableStateOf(mapOf<String, String>()) }
    var eliminated by remember {
        mutableStateOf(opened.cards.mapNotNull { card -> card.eliminated_option_ids?.let { card.card_id to it.toSet() } }.toMap())
    }
    var hintLeft by remember { mutableIntStateOf(opened.hint_remaining_today.toInt()) }
    var hintInventory by remember { mutableIntStateOf((opened.hint_inventory ?: 0L).toInt()) }
    var solutionLeft by remember { mutableIntStateOf(opened.solution_remaining_today.toInt()) }
    var yellowHearts by remember { mutableIntStateOf((opened.yellow_heart_count ?: 0L).toInt()) }
    var blueHearts by remember { mutableIntStateOf((opened.blue_heart_inventory ?: 0L).toInt()) }
    var focusLeft by remember { mutableIntStateOf(opened.focus_remaining.toInt()) }
    var xpTotalChip by remember { mutableIntStateOf(0) }
    var coinsChip by remember { mutableIntStateOf(0) }
    // 连对数：开局取会话值，之后每次答题/看答案/翻题回包的 combo 写回这里（session 本身不会更新）。
    var comboNow by remember { mutableIntStateOf(opened.combo.toInt()) }
    // 本轮最高连对数：只增不减，答题页倍数「永远显示最高倍数」。
    var maxComboShown by remember { mutableIntStateOf(maxOf(opened.max_combo, opened.combo).toInt()) }
    // Hide options initially：本轮设置，默认关（保持新题直接显示选项的既有行为）。
    var hideOptionsInitially by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<PracticeSessionResult?>(null) }
    var solutionText by remember { mutableStateOf("") }
    var solutionCard by remember { mutableStateOf("") }
    var followup by remember { mutableStateOf("") }
    var focusOpen by remember { mutableStateOf(false) }
    var hintShopOpen by remember { mutableStateOf(false) }
    var rewardSpec by remember { mutableStateOf<PublicRewardCardSpec?>(null) }
    var sessionEggDropped by remember { mutableStateOf(false) }
    var eggRemaining by remember { mutableIntStateOf(10) }
    var rewardOpen by remember { mutableStateOf(false) }
    var progressAnswered by remember { mutableIntStateOf(opened.answered_count.toInt()) }
    var pendingAfterReward by remember { mutableStateOf<(() -> Unit)?>(null) }
    var cardFlipDir by remember { mutableIntStateOf(0) }
    var cardFlipTick by remember { mutableIntStateOf(0) }
    var coverUnder by remember { mutableStateOf<PracticeCoverSnap?>(null) }
    var lastXpDelta by remember { mutableIntStateOf(0) }
    var sessionXpEarned by remember { mutableIntStateOf(opened.experience.toInt()) }
    var lastCoinsDelta by remember { mutableIntStateOf(0) }
    var lastStreakDayCount by remember { mutableStateOf<Int?>(null) }
    var lastPracticeDay by remember { mutableStateOf("") }
    var lastStreakDayTextShown by remember { mutableStateOf(false) }
    var motion by remember { mutableStateOf<PracticeMotionKind?>(null) }
    var successHeld by remember { mutableStateOf(false) }
    var elapsed by remember { mutableLongStateOf(PracticeRules.activeElapsedBase(opened.elapsed_ms)) }
    var ticking by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    // 多选连点：本地判定即时反馈，judge 请求按点击顺序串行发送，避免等回包才能点下一项。
    val judgeGate = remember { Mutex() }
    val judgePending = remember { java.util.concurrent.atomic.AtomicInteger(0) }
    var rememberedWrong by remember { mutableStateOf(opened.cards.filter { it.needs_recall == true }.map { it.card_id }.toSet()) }
    var showOptions by remember {
        val card = opened.cards.getOrNull(openedIndex)
        val wrong = opened.cards.filter { it.needs_recall == true }.map { it.card_id }.toSet()
        mutableStateOf(card == null || !(card.needs_recall == true || card.card_id in wrong))
    }
    var answeredRows by remember {
        var rows = listOf<AnsweredPracticeRow>()
        opened.cards.forEach { card ->
            val prior = card.selected_option_ids.orEmpty()
            if (prior.isNotEmpty() || card.correct != null) {
                rows = upsertAnswered(rows, card, prior, card.correct_option_ids, nodes.firstOrNull { it.id == opened.node_id }?.title.orEmpty())
            }
        }
        mutableStateOf(rows)
    }
    var solutionFromResult by remember { mutableStateOf(false) }
    val nodeTitle = nodes.firstOrNull { it.kind == "point" && it.isCurrent }?.title
        ?: nodes.firstOrNull { it.id == nodeId }?.title.orEmpty()
    var glyph by remember { mutableIntStateOf(0) }
    var icons by remember { mutableStateOf(PracticeIcons()) }
    LaunchedEffect(Unit) {
        icons = withContext(Dispatchers.IO) { loadPracticeIcons(context) }
    }

    fun syncTopBar(live: PracticeSession, answer: PracticeAnswerResponse? = null) {
        hintLeft = (answer?.hint_remaining_today ?: live.hint_remaining_today).toInt()
        hintInventory = (answer?.hint_inventory ?: live.hint_inventory ?: 0L).toInt()
        solutionLeft = live.solution_remaining_today.toInt()
        focusLeft = (answer?.focus_remaining ?: live.focus_remaining).toInt()
        yellowHearts = (answer?.yellow_heart_count ?: live.yellow_heart_count ?: 0L).toInt()
        blueHearts = (answer?.blue_heart_inventory ?: live.blue_heart_inventory ?: 0L).toInt()
        // 顶栏显示用户累计：优先答题回包 experience/xp_total 与 wallet.coins；勿用 experience_delta（翻题会归零）。
        if (answer != null) {
            val xp = answer.xp_total ?: answer.experience
            xpTotalChip = xp.toInt()
            answer.wallet?.let { coinsChip = it.coins.toInt() }
            comboNow = answer.combo.toInt()
            maxComboShown = maxOf(maxComboShown, answer.max_combo.toInt(), answer.combo.toInt())
        }
    }

    fun runAfterReward(block: () -> Unit) {
        if (rewardOpen) {
            pendingAfterReward = block
        } else {
            block()
        }
    }

    fun applyLocalProgress(answerCount: Long?) {
        if (answerCount != null) {
            progressAnswered = answerCount.toInt()
        }
    }

    fun applyCardGate(card: PracticeSessionCard) {
        val needs = card.needs_recall == true || card.card_id in rememberedWrong
        // 后续题目：Hide options initially 打开时初始隐藏选项；关闭时沿用 needs_recall 规则。
        showOptions = if (hideOptionsInitially) false else !needs
        selected = emptySet()
        judged = null
    }

    /** 幂等开局（同知识点 200 返回原会话）拉回服务端真值，把卡片定位到 current_card_id。 */
    fun resyncAfterMismatch() {
        val live = session ?: return
        val pointId = nodeId ?: return
        scope.launch {
            val response = withContext(Dispatchers.IO) {
                PracticeRemote.start(accessToken, packId, pointId)
            }
            if (response !is PracticeResult.Ready) return@launch
            val fresh = response.value
            if (fresh.session_id != live.session_id || fresh.status == "completed") return@launch
            session = fresh
            progressAnswered = fresh.answered_count.toInt()
            syncTopBar(fresh)
            val idx = fresh.cards.indexOfFirst { it.card_id == fresh.current_card_id }.takeIf { it >= 0 } ?: 0
            cardIndex = idx
            answerCursor = idx
            browseIndex = null
            applyCardGate(fresh.cards[idx])
        }
    }

    fun noteAnswerFailure(code: String, message: String) {
        if (phase != PracticePhase.Question) return
        if (code == PracticeFocusCooldownCode) {
            focusOpen = true
            return
        }
        if (code == PracticeActionMismatchCode) {
            // 状态错配（判对后残留的停留态/按钮、重进会话后的漂移）：不弹提示，
            // 按服务端真值重定位当前卡，解除「这一题不能用这个按钮」的流程阻塞。
            resyncAfterMismatch()
            return
        }
        TopToastCenter.show(message, TopToastKind.Error)
    }

    fun celebrateIfPassed(done: dev.qlutch.contract.PracticeSessionResult?) {
        if (!PracticeRules.knowledgePointPassed(done?.crystal_state)) {
            if (motion == PracticeMotionKind.Success) motion = null
            return
        }
        PracticeSound.play(context, "success")
        successHeld = false
        motion = PracticeMotionKind.Success
    }

    LaunchedEffect(Unit) { PracticeSound.ensure(context) }
    LaunchedEffect(accessToken) {
        while (true) {
            val day = RewardDayTextPending.pendingDay(context, accessToken)
            if (day.isNotEmpty()) {
                val ok = withContext(Dispatchers.IO) { PracticeRemote.confirmRewardDayTextShown(accessToken, day) }
                if (ok) RewardDayTextPending.clear(context, accessToken, day)
            }
            delay(3000)
        }
    }
    LaunchedEffect(accessToken) {
        val loaded = withContext(Dispatchers.IO) { PracticeRemote.wallet(accessToken) }
        if (loaded is PracticeResult.Ready) {
            coinsChip = loaded.value.coins.toInt()
            xpTotalChip = loaded.value.xpTotal.toInt()
        }
    }
    LaunchedEffect(phase) {
        if (phase != PracticePhase.Loading) return@LaunchedEffect
        while (true) {
            delay(420)
            glyph = (glyph + 1) % 3
        }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> ticking = false
                Lifecycle.Event.ON_START -> ticking = true
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(phase, ticking, session?.session_id) {
        if (phase != PracticePhase.Question || !ticking) return@LaunchedEffect
        while (true) {
            delay(1000)
            elapsed += 1000
        }
    }

    val browsing = browseIndex != null && browseIndex != answerCursor
    Box(Modifier.fillMaxSize().background(if (phase == PracticePhase.Loading) loadBg else paper)) {
        when (phase) {
            PracticePhase.Loading -> LoadingPage(glyph = glyph, onLeave = onLeave)
            PracticePhase.Failed -> FailedPage(failure, onLeave)
            PracticePhase.Question -> {
                val live = session
                val displayIndex = browseIndex ?: cardIndex
                val card = live?.cards?.getOrNull(displayIndex)
                // 判对后服务端已收走本题并自动前进：四个辅助按钮不再可用（点了必然 MISMATCH）。
                val cardSettled = judged?.card_id == card?.card_id &&
                    judged?.auto_advance == true && judged?.stay_on_card != true
                if (live == null || card == null) {
                    FailedPage(failure.ifBlank { "服务暂时不可用" }, onLeave)
                } else {
                    QuestionPage(
                        trail = current.ifBlank { PracticeRules.trail(nodes, live.node_id) },
                        pointTitle = nodeTitle,
                        packTitle = packTitle,
                        themeColor = packTheme,
                        onSettings = { settingsOpen = true },
                        session = live,
                        card = card,
                        selected = selected,
                        judged = judged?.takeIf { it.card_id == card.card_id && !browsing },
                        hint = hints[card.card_id],
                        eliminatedIds = eliminated[card.card_id].orEmpty(),
                        hintLeft = hintLeft,
                        hintInventory = hintInventory,
                        focusLeft = focusLeft,
                        yellowHearts = yellowHearts,
                        blueHearts = blueHearts,
                        coins = coinsChip, xpTotal = xpTotalChip,
                        combo = maxComboShown,
                        icons = icons,
                        showOptions = showOptions || browsing,
                        browsing = browsing,
                        canBrowsePrev = displayIndex > 0,
                        canBrowseNext = displayIndex < live.cards.lastIndex,
                        stay = judged?.card_id == card.card_id && judged?.stay_on_card == true && !browsing,
                        answeredCount = progressAnswered,
                        flipDir = cardFlipDir,
                        flipTick = cardFlipTick,
                        coverUnder = coverUnder,
                        reduceMotion = reduceMotion,
                        onCoverSettled = { coverUnder = null },
                        onClose = onLeave,
                        onToggle = { id ->
                            if (busy || browsing || !showOptions) return@QuestionPage
                            if (id in eliminated[card.card_id].orEmpty()) return@QuestionPage
                            val currentJudged = judged
                            val verdictsNow = if (currentJudged?.card_id == card.card_id) currentJudged.option_verdicts else card.option_verdicts.orEmpty()
                            if (verdictsNow.any { it.option_id == id && it.selected }) return@QuestionPage
                            val multi = card.type == "multiple_choice"
                            val stayNow = currentJudged?.card_id == card.card_id && currentJudged.stay_on_card == true
                            // 多选错选后仍停留，但每一项都要立刻出对错，不能当成「这题不能点」。
                            if (stayNow && !multi) return@QuestionPage
                            if (judged?.card_id == card.card_id && judged?.auto_advance == true) return@QuestionPage
                            val correctIds = card.correct_option_ids
                            val wrongSettledNow = (currentJudged?.card_id == card.card_id && currentJudged.correct == false) ||
                                card.card_id in rememberedWrong ||
                                (currentJudged?.card_id == card.card_id && currentJudged.option_verdicts.any { it.selected && it.is_correct == false })
                            val local = PracticeRules.evaluateOptionClick(
                                cardType = card.type,
                                correctIds = correctIds,
                                previouslySelected = selected,
                                previouslyWrongSettled = wrongSettledNow,
                                clickedId = id,
                            )
                            // 多选：本地判定即时生效，不因上一次 judge 请求未回包而阻塞下一次点击。
                            val queueJudge = multi && local != null
                            val cardId = card.card_id
                            if (queueJudge) judgePending.incrementAndGet() else busy = true
                            if (local != null) {
                                // 实时判定：立刻显示对错并播音，不等待服务端回包。
                                selected = local.selectedIds.toSet()
                                judged = PracticeAnswerResponse(
                                    session_id = live.session_id,
                                    card_id = cardId,
                                    correct = local.optionCorrect,
                                    card_complete = local.cardComplete,
                                    stay_on_card = local.stayOnCard,
                                    auto_advance = local.autoAdvance,
                                    requeued = !local.optionCorrect,
                                    selected_option_ids = local.selectedIds,
                                    correct_option_ids = local.correctIds,
                                    option_verdicts = local.verdicts.map { (oid, ok) ->
                                        PracticeOptionVerdict(oid, selected = true, is_correct = ok)
                                    },
                                    is_last = card.is_last,
                                    action = "judge",
                                    focus_remaining = live.focus_remaining,
                                    focus_daily_cap = live.focus_daily_cap,
                                    focus_next_regen_at = null,
                                    yellow_heart_count = live.yellow_heart_count,
                                    blue_heart_inventory = live.blue_heart_inventory,
                                    hint_inventory = live.hint_inventory,
                                    hint_remaining_today = live.hint_remaining_today,
                                    session_free_hints_remaining = live.session_free_hints_remaining,
                                    combo = live.combo,
                                    max_combo = live.max_combo,
                                    combo_hit_3 = false,
                                    streak_day_count = null,
                                    xp_total = null,
                                    experience = live.experience,
                                    experience_delta = 0L,
                                    coins_delta = 0L,
                                    answered_count = progressAnswered.toLong(),
                                    total_count = live.total_count,
                                    progress_numerator = null,
                                    progress_denominator = null,
                                    current_card_id = live.current_card_id,
                                    session_status = live.status,
                                    elapsed_ms = elapsed,
                                    wallet = null,
                                    result = null,
                                    account = live.account,
                                    next_step = live.next_step,
                                )
                                if (local.optionCorrect) {
                                    val allCorrectPicked = local.selectedIds.count { it in local.correctIds.toSet() } >= local.correctIds.size
                                    if (card.type == "multiple_choice" && !allCorrectPicked) {
                                        PracticeSound.play(context, "multi_partial")
                                    } else {
                                        PracticeSound.play(context, "correct")
                                    }
                                } else {
                                    PracticeSound.play(context, "wrong")
                                    PracticeSound.vibrateWrong(context)
                                    rememberedWrong = rememberedWrong + cardId
                                }
                                if (local.progressAdvances) {
                                    progressAnswered = (progressAnswered + 1).coerceAtMost(live.total_count.toInt())
                                }
                            }
                            scope.launch {
                                val response = if (queueJudge) {
                                    judgeGate.withLock {
                                        withContext(Dispatchers.IO) {
                                            PracticeRemote.judge(accessToken, live.session_id, cardId, id)
                                        }
                                    }
                                } else {
                                    withContext(Dispatchers.IO) {
                                        PracticeRemote.judge(accessToken, live.session_id, cardId, id)
                                    }
                                }
                                if (queueJudge) {
                                    if (judgePending.decrementAndGet() > 0) {
                                        // 还有后续点击在排队：保留本地乐观选择，等最后一次回包统一落定。
                                        if (response is PracticeResult.Failed) {
                                            noteAnswerFailure(response.code, response.message)
                                        }
                                        return@launch
                                    }
                                } else {
                                    busy = false
                                }
                                if (response is PracticeResult.Failed) {
                                    noteAnswerFailure(response.code, response.message)
                                    return@launch
                                }
                                val ready = response as PracticeResult.Ready
                                val answer = ready.value
                                val rewards = ready.rewards
                                val prevYellow = yellowHearts
                                // 服务端回包纠正展示与记账；对错音效已在本地播过时不再重复。
                                judged = answer
                                syncTopBar(live, answer)
                                applyLocalProgress(answer.answered_count)
                                if (answer.requeued == true || !answer.correct) rememberedWrong = rememberedWrong + cardId
                                selected = answer.selected_option_ids.orEmpty().toSet()
                                answeredRows = upsertAnswered(
                                    answeredRows,
                                    card,
                                    answer.selected_option_ids.orEmpty(),
                                    answer.correct_option_ids,
                                    nodeTitle,
                                )
                                elapsed = PracticeRules.mergeActiveElapsed(elapsed, answer.elapsed_ms)
                                lastXpDelta = answer.experience_delta.toInt()
                                if (answer.experience_delta > 0L) sessionXpEarned += answer.experience_delta.toInt()
                                lastCoinsDelta = answer.coins_delta.toInt()
                                val incomingStreak = rewards.streakDayCount ?: answer.streak_day_count?.toInt()
                                if (incomingStreak != null) {
                                    lastStreakDayCount = incomingStreak
                                }
                                if (rewards.practiceDay.isNotEmpty()) {
                                    lastPracticeDay = rewards.practiceDay
                                }
                                lastStreakDayTextShown = rewards.streakDayTextShown
                                if (local == null) {
                                    val optionOk = answer.option_verdicts.firstOrNull { it.option_id == id }?.is_correct == true
                                    if (optionOk || answer.correct) {
                                        val correctSet = answer.correct_option_ids.orEmpty().toSet()
                                        val selectedCorrectCount = answer.selected_option_ids.orEmpty().count { it in correctSet }
                                        val allCorrectPicked = correctSet.isNotEmpty() && selectedCorrectCount >= correctSet.size
                                        if (card.type == "multiple_choice" && optionOk && !allCorrectPicked) {
                                            PracticeSound.play(context, "multi_partial")
                                        } else {
                                            PracticeSound.play(context, "correct")
                                        }
                                    } else {
                                        PracticeSound.play(context, "wrong")
                                        PracticeSound.vibrateWrong(context)
                                    }
                                }
                                val eggDropped = rewards.eggDropped
                                if (eggDropped) {
                                    sessionEggDropped = true
                                    eggRemaining = 10
                                }
                                if (answer.correct) {
                                    val combo = answer.combo.toInt()
                                    if (PublicRewardCardFactory.comboBreakpoint(combo)) PracticeSound.play(context, "combo")
                                    val yellowDropped = rewards.yellowDropped || (answer.yellow_heart_count ?: 0L).toInt() > prevYellow
                                    val practiceDay = rewards.practiceDay.ifEmpty { lastPracticeDay }
                                    val dayTextAlreadyShown = rewards.streakDayTextShown ||
                                        RewardDayTextPending.has(context, accessToken, practiceDay)
                                    val spec = PublicRewardCardFactory.fromPracticeSignals(
                                        combo = combo,
                                        yellowDropped = yellowDropped,
                                        checkIn = rewards.checkIn,
                                        eggDropped = eggDropped,
                                        xpDelta = lastXpDelta,
                                        coinsDelta = lastCoinsDelta,
                                        streakDayCount = lastStreakDayCount,
                                        dayTextAlreadyShown = dayTextAlreadyShown,
                                    )
                                    if (spec != null) {
                                        rewardSpec = spec
                                        rewardOpen = true
                                        motion = null
                                        val isCheckInCard = !eggDropped && !PublicRewardCardFactory.comboBreakpoint(combo)
                                        if (isCheckInCard && practiceDay.isNotEmpty()) {
                                            if (!dayTextAlreadyShown) {
                                                RewardDayTextPending.save(context, accessToken, practiceDay)
                                            }
                                            scope.launch {
                                                val ok = withContext(Dispatchers.IO) {
                                                    PracticeRemote.confirmRewardDayTextShown(accessToken, practiceDay)
                                                }
                                                if (ok) RewardDayTextPending.clear(context, accessToken, practiceDay)
                                            }
                                        }
                                    }
                                }
                                focusOpen = answer.session_status == "focus_exhausted"
                                fun goNextOrResult() {
                                    if (answer.session_status == "completed") {
                                        // result assigned below before calling
                                        if (!focusOpen) phase = PracticePhase.Result
                                        return
                                    }
                                    if (answer.auto_advance == true && answer.stay_on_card != true) {
                                        val nextId = answer.current_card_id
                                        val nextIndex = live.cards.indexOfFirst { it.card_id == nextId }.takeIf { it >= 0 }
                                            ?: (cardIndex + 1).coerceAtMost(live.cards.lastIndex)
                                        val coverFromIndex = browseIndex ?: cardIndex
                                        val coverFromCard = live.cards.getOrNull(coverFromIndex)
                                        if (!reduceMotion && coverFromCard != null) {
                                            coverUnder = PracticeCoverSnap(
                                                card = coverFromCard,
                                                trail = current.ifBlank { PracticeRules.trail(nodes, live.node_id) },
                                                pointTitle = nodeTitle,
                                                hint = hints[coverFromCard.card_id],
                                                showOptions = showOptions || (browseIndex != null && browseIndex != answerCursor),
                                                browsing = browseIndex != null && browseIndex != answerCursor,
                                                judged = judged?.takeIf { it.card_id == coverFromCard.card_id },
                                                eliminatedIds = eliminated[coverFromCard.card_id].orEmpty(),
                                            )
                                        } else {
                                            coverUnder = null
                                        }
                                        cardFlipDir = 1
                                        cardFlipTick += 1
                                        cardIndex = nextIndex
                                        answerCursor = nextIndex
                                        browseIndex = null
                                        applyCardGate(live.cards[nextIndex])
                                    }
                                }
                                if (answer.session_status == "completed") {
                                    result = answer.result ?: withContext(Dispatchers.IO) {
                                        (PracticeRemote.result(accessToken, live.session_id) as? PracticeResult.Ready)?.value
                                    }
                                    if (!PracticeRules.knowledgePointPassed(result?.crystal_state)) {
                                        if (motion == PracticeMotionKind.Success) motion = null
                                    }
                                    runAfterReward {
                                        if (!focusOpen) phase = PracticePhase.Result
                                    }
                                    return@launch
                                }
                                if (answer.auto_advance == true && answer.stay_on_card != true) {
                                    val advanceBlock = {
                                        val nextId = answer.current_card_id
                                        val nextIndex = live.cards.indexOfFirst { it.card_id == nextId }.takeIf { it >= 0 }
                                            ?: (cardIndex + 1).coerceAtMost(live.cards.lastIndex)
                                        val coverFromIndex = browseIndex ?: cardIndex
                                        val coverFromCard = live.cards.getOrNull(coverFromIndex)
                                        if (!reduceMotion && coverFromCard != null) {
                                            coverUnder = PracticeCoverSnap(
                                                card = coverFromCard,
                                                trail = current.ifBlank { PracticeRules.trail(nodes, live.node_id) },
                                                pointTitle = nodeTitle,
                                                hint = hints[coverFromCard.card_id],
                                                showOptions = showOptions || (browseIndex != null && browseIndex != answerCursor),
                                                browsing = browseIndex != null && browseIndex != answerCursor,
                                                judged = judged?.takeIf { it.card_id == coverFromCard.card_id },
                                                eliminatedIds = eliminated[coverFromCard.card_id].orEmpty(),
                                            )
                                        } else {
                                            coverUnder = null
                                        }
                                        cardFlipDir = 1
                                        cardFlipTick += 1
                                        cardIndex = nextIndex
                                        answerCursor = nextIndex
                                        browseIndex = null
                                        applyCardGate(live.cards[nextIndex])
                                    }
                                    if (rewardOpen) {
                                        runAfterReward(advanceBlock)
                                    } else {
                                        delay(if (reduceMotion) 160 else 480)
                                        advanceBlock()
                                    }
                                }
                            }
                        },
                        onAdvance = {
                            val currentJudged = judged
                            if (busy || browsing || judgePending.get() > 0 || currentJudged == null || currentJudged.card_id != card.card_id) return@QuestionPage
                            if (currentJudged.stay_on_card != true) return@QuestionPage
                            busy = true
                            val cardId = card.card_id
                            scope.launch {
                                val response = withContext(Dispatchers.IO) {
                                    PracticeRemote.advance(accessToken, live.session_id, cardId)
                                }
                                busy = false
                                if (response is PracticeResult.Failed) {
                                    noteAnswerFailure(response.code, response.message)
                                    return@launch
                                }
                                val answer = (response as PracticeResult.Ready).value
                                elapsed = PracticeRules.mergeActiveElapsed(elapsed, answer.elapsed_ms)
                                syncTopBar(live, answer)
                                if (answer.session_status == "completed") {
                                    result = answer.result ?: withContext(Dispatchers.IO) {
                                        (PracticeRemote.result(accessToken, live.session_id) as? PracticeResult.Ready)?.value
                                    }
                                    if (!PracticeRules.knowledgePointPassed(result?.crystal_state)) {
                                        if (motion == PracticeMotionKind.Success) motion = null
                                    }
                                    phase = PracticePhase.Result
                                    return@launch
                                }
                                val nextId = answer.current_card_id
                                val nextIndex = live.cards.indexOfFirst { it.card_id == nextId }.takeIf { it >= 0 }
                                    ?: (cardIndex + 1).coerceAtMost(live.cards.lastIndex)
                                val coverFromIndex = browseIndex ?: cardIndex
                                val coverFromCard = live.cards.getOrNull(coverFromIndex)
                                if (!reduceMotion && coverFromCard != null) {
                                    coverUnder = PracticeCoverSnap(
                                        card = coverFromCard,
                                        trail = current.ifBlank { PracticeRules.trail(nodes, live.node_id) },
                                        pointTitle = nodeTitle,
                                        hint = hints[coverFromCard.card_id],
                                        showOptions = showOptions || (browseIndex != null && browseIndex != answerCursor),
                                        browsing = browseIndex != null && browseIndex != answerCursor,
                                        judged = judged?.takeIf { it.card_id == coverFromCard.card_id },
                                        eliminatedIds = eliminated[coverFromCard.card_id].orEmpty(),
                                    )
                                } else {
                                    coverUnder = null
                                }
                                cardFlipDir = 1
                                cardFlipTick += 1
                                cardIndex = nextIndex
                                answerCursor = nextIndex
                                browseIndex = null
                                applyCardGate(live.cards[nextIndex])
                            }
                        },
                        onShowOptions = { showOptions = true },
                        onBrowsePrev = {
                            val coverFromIndex = browseIndex ?: cardIndex
                            val coverFromCard = live.cards.getOrNull(coverFromIndex)
                            if (!reduceMotion && coverFromCard != null) {
                                coverUnder = PracticeCoverSnap(
                                    card = coverFromCard,
                                    trail = current.ifBlank { PracticeRules.trail(nodes, live.node_id) },
                                    pointTitle = nodeTitle,
                                    hint = hints[coverFromCard.card_id],
                                    showOptions = showOptions || (browseIndex != null && browseIndex != answerCursor),
                                    browsing = browseIndex != null && browseIndex != answerCursor,
                                    judged = judged?.takeIf { it.card_id == coverFromCard.card_id },
                                    eliminatedIds = eliminated[coverFromCard.card_id].orEmpty(),
                                )
                            } else {
                                coverUnder = null
                            }
                            cardFlipDir = -1
                            cardFlipTick += 1
                            val idx = (browseIndex ?: answerCursor) - 1
                            if (idx >= 0) browseIndex = idx
                        },
                        onBrowseNext = {
                            val coverFromIndex = browseIndex ?: cardIndex
                            val coverFromCard = live.cards.getOrNull(coverFromIndex)
                            if (!reduceMotion && coverFromCard != null) {
                                coverUnder = PracticeCoverSnap(
                                    card = coverFromCard,
                                    trail = current.ifBlank { PracticeRules.trail(nodes, live.node_id) },
                                    pointTitle = nodeTitle,
                                    hint = hints[coverFromCard.card_id],
                                    showOptions = showOptions || (browseIndex != null && browseIndex != answerCursor),
                                    browsing = browseIndex != null && browseIndex != answerCursor,
                                    judged = judged?.takeIf { it.card_id == coverFromCard.card_id },
                                    eliminatedIds = eliminated[coverFromCard.card_id].orEmpty(),
                                )
                            } else {
                                coverUnder = null
                            }
                            cardFlipDir = 1
                            cardFlipTick += 1
                            val idx = (browseIndex ?: answerCursor) + 1
                            if (idx <= live.cards.lastIndex) {
                                if (idx == answerCursor) browseIndex = null else browseIndex = idx
                            }
                        },
                        onHint = {
                            if (browsing || cardSettled) return@QuestionPage
                            scope.launch {
                                when (val response = withContext(Dispatchers.IO) { PracticeRemote.hint(accessToken, live.session_id, card.card_id) }) {
                                    is PracticeResult.Failed -> {
                                        val msg = response.message
                                        if (msg.contains("提示") || msg.contains("HINT") || msg.contains("用尽") || msg.contains("不足")) {
                                            hintShopOpen = true
                                        } else {
                                            TopToastCenter.show(msg, TopToastKind.Error)
                                        }
                                    }
                                    is PracticeResult.Ready -> {
                                        PracticeSound.play(context, "hint_reveal")
                                        hints = hints + (card.card_id to response.value.hint_text)
                                        hintLeft = response.value.hint_remaining_today.toInt()
                                        hintInventory = (response.value.hint_inventory ?: 0L).toInt()
                                        // 服务端有排除结果就用服务端；旧后端（未部署）不返回时，客户端用题卡正确答案自行置灰一个错误选项。
                                        val serverElim = response.value.eliminated_option_ids.orEmpty()
                                        val elimIds = if (serverElim.isNotEmpty()) {
                                            serverElim.toSet()
                                        } else {
                                            eliminated[card.card_id].orEmpty() + PracticeRules.hintFallbackElimination(
                                                optionIds = card.options.map { it.option_id },
                                                correctIds = card.correct_option_ids.orEmpty(),
                                                already = eliminated[card.card_id].orEmpty(),
                                            )
                                        }
                                        if (elimIds.isNotEmpty()) eliminated = eliminated + (card.card_id to elimIds)
                                    }
                                }
                            }
                        },
                        onReveal = {
                            if (browsing || busy || cardSettled || judgePending.get() > 0) return@QuestionPage
                            busy = true
                            scope.launch {
                                val response = withContext(Dispatchers.IO) {
                                    PracticeRemote.reveal(accessToken, live.session_id, card.card_id)
                                }
                                busy = false
                                if (response is PracticeResult.Failed) {
                                    noteAnswerFailure(response.code, response.message)
                                    return@launch
                                }
                                val ready = response as PracticeResult.Ready
                                val answer = ready.value
                                // 点「答案」也可能让今日蛋出现；记下本轮获蛋，完成后进入今日蛋页。不出奖励卡。
                                if (ready.rewards.eggDropped) {
                                    sessionEggDropped = true
                                    eggRemaining = 10
                                }
                                judged = answer
                                rememberedWrong = rememberedWrong + card.card_id
                                selected = answer.selected_option_ids.orEmpty().toSet()
                                answeredRows = upsertAnswered(
                                    answeredRows,
                                    card,
                                    answer.selected_option_ids.orEmpty(),
                                    answer.correct_option_ids,
                                    nodeTitle,
                                )
                                syncTopBar(live, answer)
                                                            }
                        },
                        onSolution = {
                            if (browsing || cardSettled) return@QuestionPage
                            scope.launch {
                                when (val response = withContext(Dispatchers.IO) { PracticeRemote.solution(accessToken, live.session_id, card.card_id) }) {
                                    is PracticeResult.Failed -> TopToastCenter.show(response.message, TopToastKind.Error)
                                    is PracticeResult.Ready -> {
                                        solutionCard = card.card_id
                                        solutionText = response.value.body
                                        solutionLeft = response.value.solution_remaining_today.toInt()
                                        phase = PracticePhase.Solution
                                    }
                                }
                            }
                        },
                        onAskFriend = {
                            if (!cardSettled) TopToastCenter.show("即将开放", TopToastKind.Warning)
                        },
                    )
                }
            }
            PracticePhase.MonsterEgg -> MonsterEggPage(
                remainingQuestions = eggRemaining,
                holdingEgg = true,
                onClose = {
                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                        val roundId = session?.session_id.orEmpty()
                        val got = withContext(kotlinx.coroutines.Dispatchers.IO) {
                            cn.com.qlutch.app.ui.StreakRemote.get(accessToken, roundId = roundId)
                        }
                        val snap = got?.snapshot
                        if (cn.com.qlutch.app.ui.StreakCalendarLayout.shouldShowReminder(snap, roundId)) {
                            streakReminderSnap = snap
                            phase = PracticePhase.StreakReminder
                        } else {
                            onLeave()
                        }
                    }
                },
                onContinue = {
                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                        val roundId = session?.session_id.orEmpty()
                        val got = withContext(kotlinx.coroutines.Dispatchers.IO) {
                            cn.com.qlutch.app.ui.StreakRemote.get(accessToken, roundId = roundId)
                        }
                        val snap = got?.snapshot
                        if (cn.com.qlutch.app.ui.StreakCalendarLayout.shouldShowReminder(snap, roundId)) {
                            streakReminderSnap = snap
                            phase = PracticePhase.StreakReminder
                        } else {
                            onLeave()
                        }
                    }
                },
            )
            PracticePhase.StreakReminder -> {
                val snap = streakReminderSnap
                if (snap == null) {
                    onLeave()
                } else {
                    cn.com.qlutch.app.ui.StreakReminderPage(
                        streakCount = snap.streakCount,
                        tier = snap.pendingUpgradeTier.ifBlank { snap.currentTier },
                        weekDays = cn.com.qlutch.app.ui.StreakCalendarLayout.utcWeekDays(snap.days, snap.practiceDay),
                        practiceDay = snap.practiceDay,
                        onContinue = {
                            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                cn.com.qlutch.app.ui.StreakRemote.ackUpgrade(accessToken, session?.session_id.orEmpty())
                            }
                            onLeave()
                        },
                        onShare = {},
                    )
                }
            }
            PracticePhase.Result -> ResultPage(
                result = result,
                sessionXpEarned = sessionXpEarned,
                maxCombo = (result?.max_combo ?: session?.max_combo ?: 0L).toInt(),
                nodeTitle = nodeTitle,
                answeredRows = answeredRows,
                accessToken = accessToken,
                reduceMotion = reduceMotion,
                icons = icons,
                onClose = {
                    // Path 18 / AC27: close leaves original way; if this round dropped egg, monster egg first. Close does not decide reminder.
                    if (sessionEggDropped) {
                        phase = PracticePhase.MonsterEgg
                    } else {
                        onLeave()
                    }
                },
                onContinue = {
                    if (sessionEggDropped) {
                        phase = PracticePhase.MonsterEgg
                    } else {
                        // Reminder only after Continue, and only when this round upgraded.
                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                            val roundId = session?.session_id.orEmpty()
                            val got = withContext(kotlinx.coroutines.Dispatchers.IO) {
                                cn.com.qlutch.app.ui.StreakRemote.get(accessToken, roundId = roundId)
                            }
                            val snap = got?.snapshot
                            if (cn.com.qlutch.app.ui.StreakCalendarLayout.shouldShowReminder(snap, roundId)) {
                                streakReminderSnap = snap
                                phase = PracticePhase.StreakReminder
                            } else {
                                onLeave()
                            }
                        }
                    }
                },
                onPendingMode = { TopToastCenter.show("即将开放", TopToastKind.Warning) },
                onStartSuccessCelebration = { celebrateIfPassed(result) },
                onExplain = { row ->
                    val live = session ?: return@ResultPage
                    scope.launch {
                        when (val response = withContext(Dispatchers.IO) {
                            PracticeRemote.solution(accessToken, live.session_id, row.cardId)
                        }) {
                            is PracticeResult.Failed -> {
                                val card = live.cards.firstOrNull { it.card_id == row.cardId }
                                val correctIds = card?.correct_option_ids.orEmpty()
                                val fromCard = card?.options
                                    ?.filter { correctIds.contains(it.option_id) }
                                    ?.map { it.text }
                                    .orEmpty()
                                val texts = fromCard.ifEmpty {
                                    row.answerText.split(" · ").map { it.trim() }.filter { it.isNotEmpty() }
                                }
                                if (texts.isNotEmpty()) {
                                    solutionCard = row.cardId
                                    solutionText = PracticeRules.solutionBody(texts)
                                    solutionFromResult = true
                                    phase = PracticePhase.Solution
                                } else {
                                    TopToastCenter.show(response.message, TopToastKind.Error)
                                }
                            }
                            is PracticeResult.Ready -> {
                                solutionCard = row.cardId
                                solutionText = response.value.body
                                solutionLeft = response.value.solution_remaining_today.toInt()
                                solutionFromResult = true
                                phase = PracticePhase.Solution
                            }
                        }
                    }
                },
            )
            PracticePhase.Solution -> SolutionPage(
                title = nodeTitle,
                body = solutionText,
                answered = session?.answered_count?.toInt() ?: 0,
                total = session?.total_count?.toInt() ?: 0,
                hintLeft = hintLeft,
                hintInventory = hintInventory,
                focusLeft = focusLeft,
                blueHearts = blueHearts,
                coins = coinsChip, xpTotal = xpTotalChip,
                icons = icons,
                onAsk = { question ->
                    val live = session ?: return@SolutionPage
                    scope.launch {
                        when (val response = withContext(Dispatchers.IO) {
                            PracticeRemote.followup(accessToken, live.session_id, solutionCard, question)
                        }) {
                            is PracticeResult.Failed -> TopToastCenter.show(response.message, TopToastKind.Error)
                            is PracticeResult.Ready -> solutionText = response.value.body
                        }
                    }
                },
                onPending = { TopToastCenter.show(PracticeRules.ASK_FRIEND_TOAST, TopToastKind.Warning) },
                onBack = {
                    phase = if (solutionFromResult) PracticePhase.Result else PracticePhase.Question
                    solutionFromResult = false
                },
            )
        }
        if (settingsOpen) {
            QuizSettingsSheet(
                reduceMotion = reduceMotion,
                allCards = packCardCount,
                dueCards = 0,
                hideOptionsInitially = hideOptionsInitially,
                onHideOptionsInitially = { hide ->
                    hideOptionsInitially = hide
                    // 打开：当前未作答的题立刻进入先隐藏选项；关掉：立刻显示选项。
                    if (hide) {
                        if (judged == null) showOptions = false
                    } else {
                        showOptions = true
                    }
                },
                onShare = {
                    settingsOpen = false
                    cn.com.qlutch.app.shell.ShareFlowCenter.openPackShare(
                        cn.com.qlutch.app.shell.SharePackRequest(
                            title = packTitle,
                            sheets = PackPageLogic.counted(PackPageLogic.CARDS, packCardCount),
                            packId = packId,
                        ),
                    )
                },
                onClose = { settingsOpen = false },
            )
        }
        if (focusOpen) {
            FocusSheet(
                reduceMotion = reduceMotion,
                onClose = { focusOpen = false },
                onSkip = {
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            PracticeRemote.focusSkip(accessToken, session?.session_id.orEmpty(), "coins")
                        }
                        // 未接通支付：只展示，不真扣款
                        TopToastCenter.show("支付未接通，未扣款", TopToastKind.Warning)
                    }
                },
                onVip = {
                    TopToastCenter.show("Unlimited 未接通，未开通", TopToastKind.Warning)
                },
            )
        }
        if (hintShopOpen) {
            HintShopSheet(
                reduceMotion = reduceMotion,
                onClose = { hintShopOpen = false },
                onBuyPack = {
                    TopToastCenter.show("支付未接通，未扣款", TopToastKind.Warning)
                    hintShopOpen = false
                },
                onUnlimited = {
                    TopToastCenter.show("Unlimited 未接通，未开通", TopToastKind.Warning)
                    hintShopOpen = false
                },
            )
        }
        if (motion == PracticeMotionKind.Success && phase == PracticePhase.Result) {
            PracticeMotionOverlay(
                kind = PracticeMotionKind.Success,
                fullBleed = true,
                holdLastFrame = true,
                startAtEnd = successHeld,
                onFinished = { successHeld = true },
            )
        } else if (motion != null && motion != PracticeMotionKind.Success) {
            PracticeMotionOverlay(kind = motion, onFinished = { motion = null })
        }
        val activeReward = rewardSpec
        if (rewardOpen && activeReward != null) {
            PublicRewardCardOverlay(
                spec = activeReward,
                reduceMotion = reduceMotion,
                onFinished = {
                    rewardOpen = false
                    rewardSpec = null
                    lastStreakDayCount = null
                    val pending = pendingAfterReward
                    pendingAfterReward = null
                    pending?.invoke()
                },
            )
        }
    }
}

@Composable
internal fun PracticeLoadingCover(onLeave: () -> Unit) {
    var glyph by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(420)
            glyph = (glyph + 1) % 3
        }
    }
    Box(Modifier.fillMaxSize().background(loadBg)) {
        LoadingPage(glyph = glyph, onLeave = onLeave)
    }
}

@Composable
private fun LoadingPage(
    glyph: Int,
    onLeave: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().padding(16.dp)) {
        val scale = min(maxWidth.value, 430f) / 390f
        // 看书 GIF 宽占屏宽 1/2，高按 540:960 自适应；动画与下方「加载中」作为一组在屏幕居中。
        val screenW = LocalConfiguration.current.screenWidthDp.toFloat()
        val squirrelW = screenW * 0.5f
        val squirrelH = squirrelW * (960f / 540f)
        CircleButton(onLeave)
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            ReadingLoadingGif(
                modifier = Modifier.width(squirrelW.dp).height(squirrelH.dp),
            )
            Spacer(Modifier.height((28f * scale).dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
                PracticeRules.LOADING.forEachIndexed { index, char ->
                    val active = index == glyph
                    Text(
                        char.toString(),
                        color = cn.com.qlutch.app.ui.qlutchInk(ink),
                        fontFamily = semi,
                        fontSize = if (active) (28f * scale * 1.28f).sp else (28f * scale).sp,
                        modifier = Modifier.graphicsLayer {
                            scaleX = if (active) 1.2f else 1f
                            scaleY = if (active) 1.2f else 1f
                        },
                    )
                }
            }
        }
    }
}

/** 进入答题加载：播放看书 GIF（与 P04 同源 raw/reading_2s），离开组合即停。 */
@Composable
private fun ReadingLoadingGif(modifier: Modifier) {
    val context = LocalContext.current
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            ImageView(ctx).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                adjustViewBounds = true
                contentDescription = "小松鼠看书"
                val source = ImageDecoder.createSource(context.resources, R.raw.reading_2s)
                val drawable = ImageDecoder.decodeDrawable(source)
                if (drawable is AnimatedImageDrawable) {
                    drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                }
                setImageDrawable(drawable)
                (drawable as? Animatable)?.start()
            }
        },
        onRelease = { view ->
            (view.drawable as? Animatable)?.stop()
        },
    )
}

@Composable
private fun FailedPage(message: String, onLeave: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(16.dp)) {
        CircleButton(onLeave)
        Text(message, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = semi, fontSize = 18.sp, modifier = Modifier.padding(top = 28.dp))
    }
}

/** 练习页在 MainActivity 里。默认软键盘会把整窗往上推，顶栏离开屏幕。这里改成不平移，由解答页自己让出键盘。 */
@Composable
private fun KeepPracticeWindowStill() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        val previous = window?.attributes?.softInputMode
        if (window != null && previous != null) {
            window.setSoftInputMode(
                previous and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST.inv() or
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING,
            )
        }
        onDispose {
            if (window != null && previous != null) window.setSoftInputMode(previous)
        }
    }
}

private fun android.content.Context.findActivity(): android.app.Activity? {
    var current: android.content.Context = this
    while (current is android.content.ContextWrapper) {
        if (current is android.app.Activity) return current
        current = current.baseContext
    }
    return null
}

private data class PracticeCoverSnap(
    val card: PracticeSessionCard,
    val trail: String,
    val pointTitle: String,
    val hint: String?,
    val showOptions: Boolean,
    val browsing: Boolean,
    val judged: PracticeAnswerResponse?,
    val eliminatedIds: Set<String>,
)

@Composable
private fun PracticeQuestionCoverFace(
    snap: PracticeCoverSnap,
    scale: Float,
    d: (Float) -> androidx.compose.ui.unit.Dp,
    spx: (Float) -> androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier,
) {
    val card = snap.card
    val cardShape = RoundedCornerShape(d(24f))
    val typeLabel = when {
        card.type == "multiple_choice" -> "多选题"
        !card.type_label.isNullOrBlank() -> card.type_label
        card.type == "true_false" -> "判断题"
        else -> "单选题"
    }
    val hinted = !snap.hint.isNullOrBlank()
    val shownVerdicts = if (snap.judged?.card_id == card.card_id) snap.judged.option_verdicts else card.option_verdicts.orEmpty()
    Column(
        modifier
            .dropShadow(
                cardShape,
                Shadow(
                    radius = d(24f),
                    spread = 0.dp,
                    offset = DpOffset(0.dp, d(8f)),
                    color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF20244A)),
                    alpha = 0.06f,
                ),
            )
            .clip(cardShape)
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .padding(d(16f)),
        verticalArrangement = Arrangement.spacedBy(if (hinted) d(4f) else d(12f)),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(8f))) {
            // 题卡状态标签组件：新题→New、重做→Retry；翻看、阅题是答题过程阶段，没有对应学习状态，保持原文字。
            val badge = when {
                snap.browsing -> "翻看"
                !snap.showOptions -> "阅题"
                snap.judged?.card_id == card.card_id && snap.judged.correct == false -> "重做"
                else -> "新题"
            }
            val badgeStatus = cardStatusForExistingBadge(badge)
            if (badgeStatus != null) CardStatusLabel(badgeStatus, scale) else Text(badge, color = greenNew, fontFamily = semi, fontSize = spx(13f))
            Spacer(Modifier.weight(1f))
            PackMoreDots(
                tint = cn.com.qlutch.app.ui.qlutchInk(ink),
                dot = d(PACK_DOTS_DOT),
                pitch = d(PACK_DOTS_PITCH),
                modifier = Modifier.size(d(PACK_DOTS_BOX)),
            )
        }
        Text(PracticeRules.displayStem(card.stem, snap.pointTitle), color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = semi, fontSize = spx(20f))
        if (!snap.hint.isNullOrBlank()) Text(snap.hint, color = cn.com.qlutch.app.ui.qlutchMuted(muted), fontFamily = regular, fontSize = spx(14f))
        if (!snap.showOptions && !snap.browsing) {
            val thinkShape = RoundedCornerShape(d(24f))
            Column(
                Modifier.fillMaxWidth().clip(thinkShape).background(cn.com.qlutch.app.ui.qlutchSurface()).border(d(1f), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE4E8F5)), thinkShape),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(start = d(24f), end = d(24f), top = d(24f), bottom = d(8f)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(d(14f)),
                ) {
                    RecallThinkMark(d(48f))
                    Text("先想出答案，再看选项", color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = regular, fontSize = spx(16f))
                }
                Box(Modifier.fillMaxWidth().height(d(56f)), contentAlignment = Alignment.Center) {
                    Text("显示选项", color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = semi, fontSize = spx(16f))
                }
            }
        } else {
            card.options.forEachIndexed { index, option ->
                val verdict = shownVerdicts.firstOrNull { it.option_id == option.option_id }
                val elim = option.option_id in snap.eliminatedIds
                val letterCorrect = verdict?.is_correct == true && (verdict.selected == true || snap.judged?.action == "reveal")
                val letterWrong = verdict?.selected == true && verdict.is_correct == false
                val bg = when {
                    elim -> Color(0xFFF3F4F8)
                    letterCorrect -> correctBg
                    letterWrong -> wrongBg
                    else -> optionBg
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = d(64f))
                        .clip(RoundedCornerShape(d(16f)))
                        .background(bg)
                        .padding(horizontal = d(16f), vertical = d(14f))
                        .then(if (elim) Modifier.graphicsLayer { alpha = 0.45f } else Modifier),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(12f)),
                ) {
                    Text(
                        ('A' + index).toString(),
                        color = when {
                            letterCorrect -> Color(0xFF10B981)
                            letterWrong -> Color(0xFFEF4444)
                            else -> ink
                        },
                        fontFamily = semi,
                        fontSize = spx(15f),
                    )
                    Text(
                        PracticeRules.displayOption(option.text, snap.pointTitle),
                        color = when {
                            letterCorrect -> Color(0xFF10B981)
                            letterWrong -> Color(0xFFEF4444)
                            else -> ink
                        },
                        fontFamily = regular,
                        fontSize = spx(14f),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuestionPage(
    trail: String,
    pointTitle: String,
    packTitle: String,
    themeColor: Color,
    onSettings: () -> Unit,
    session: PracticeSession,
    card: PracticeSessionCard,
    selected: Set<String>,
    judged: PracticeAnswerResponse?,
    hint: String?,
    eliminatedIds: Set<String>,
    hintLeft: Int,
    hintInventory: Int,
    focusLeft: Int,
    yellowHearts: Int,
    blueHearts: Int,
    coins: Int,
    xpTotal: Int,
    combo: Int,
    icons: PracticeIcons,
    showOptions: Boolean,
    browsing: Boolean,
    canBrowsePrev: Boolean,
    canBrowseNext: Boolean,
    stay: Boolean,
    answeredCount: Int,
    flipDir: Int,
    flipTick: Int,
    coverUnder: PracticeCoverSnap?,
    reduceMotion: Boolean,
    onCoverSettled: () -> Unit,
    onClose: () -> Unit,
    onToggle: (String) -> Unit,
    onAdvance: () -> Unit,
    onShowOptions: () -> Unit,
    onBrowsePrev: () -> Unit,
    onBrowseNext: () -> Unit,
    onHint: () -> Unit,
    onReveal: () -> Unit,
    onSolution: () -> Unit,
    onAskFriend: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding()) {
        val scale = min(maxWidth.value, 430f) / 390f
        fun d(v: Float) = (v * scale).dp
        fun spx(v: Float) = (v * scale).sp
                var flipProgress by remember(flipTick) { mutableFloatStateOf(0f) }
        // 封面显隐只看翻卡是否结束，不在组合期读 flipProgress，避免翻卡每帧重组整张题卡。
        var flipSettled by remember(flipTick) { mutableStateOf(flipTick == 0 || reduceMotion) }
        LaunchedEffect(flipTick, reduceMotion) {
            if (flipTick == 0) {
                flipProgress = 1f
                flipSettled = true
                onCoverSettled()
                return@LaunchedEffect
            }
            if (reduceMotion) {
                flipProgress = 1f
                flipSettled = true
                onCoverSettled()
                return@LaunchedEffect
            }
            flipSettled = false
            flipProgress = 0f
            animateByClock(280L) { flipProgress = it }
            flipSettled = true
            onCoverSettled()
        }

val typeLabel = when {
            card.type == "multiple_choice" -> "多选题"
            !card.type_label.isNullOrBlank() -> card.type_label
            card.type == "true_false" -> "判断题"
            else -> "单选题"
        }
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().height(d(48f)), contentAlignment = Alignment.Center) {
                CircleButton(onClose, close = true, size = d(36f), modifier = Modifier.align(Alignment.CenterStart).padding(start = d(16f)))
                // 页头中间：题型徽章（卡包主题色）+ 知识包主标题 + 下拉箭头（附件1）。箭头暂无交互口径，只展示。
                Row(
                    Modifier.align(Alignment.Center).padding(horizontal = d(64f)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(6f)),
                ) {
                    Text(
                        typeLabel,
                        color = Color.White,
                        fontFamily = semi,
                        fontSize = spx(11f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(d(6f)))
                            .background(themeColor)
                            .padding(horizontal = d(8f), vertical = d(3f)),
                    )
                    Text(
                        packTitle.ifBlank { PracticeRules.DISPLAY },
                        color = cn.com.qlutch.app.ui.qlutchInk(ink),
                        fontFamily = semi,
                        fontSize = spx(15f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    val caretInk = cn.com.qlutch.app.ui.qlutchInk(ink)
                    Canvas(Modifier.size(d(14f))) { drawPhosphor(PhosphorIcon.CaretDown, caretInk) }
                }
                CircleIconButton(
                    onClick = onSettings,
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = d(16f)),
                    diameter = 36f,
                    scale = scale,
                    icon = { CircleIconMark(CircleIconKind.Settings, Modifier.fillMaxSize()) },
                )
            }
            val answered = answeredCount
            val total = session.total_count.toInt()
            Row(
                Modifier.fillMaxWidth().padding(start = d(24f), end = d(24f), top = d(4f)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(d(10f)),
            ) {
                val fraction = PracticeRules.progressFraction(answered, total)
                Box(Modifier.weight(1f).height(d(6f)).clip(RoundedCornerShape(99.dp)).background(Color(0xFFE4E8F5))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(themeColor))
                }
                Text(PracticeRules.progress(answered, total), color = cn.com.qlutch.app.ui.qlutchMuted(muted), fontFamily = semi, fontSize = spx(12f))
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = d(24f)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(d(12f)),
            ) {
                TopStat(icons.key, (hintLeft + hintInventory).toString(), d(22f), spx(16f))
                TopStat(icons.redHeart, focusLeft.toString(), d(22f), spx(16f))
                if (blueHearts > 0) TopStat(icons.blueHeart, blueHearts.toString(), d(22f), spx(16f))
                if (yellowHearts > 0) TopStat(icons.yellowHeart, yellowHearts.toString(), d(22f), spx(16f))
                Spacer(Modifier.weight(1f))
                val mul = PublicRewardCardFactory.comboMultiplierLabel(combo)
                if (mul != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(d(4f)),
                    ) {
                        val targetBmp = rememberTargetBadge(LocalContext.current)
                        if (targetBmp != null) {
                            Image(targetBmp, contentDescription = null, modifier = Modifier.size(d(22f)), contentScale = ContentScale.Fit)
                        }
                        Text(mul, color = Color(0xFFFF6B35), fontFamily = semi, fontSize = spx(13f))
                    }
                }
                TopStat(icons.coin, coins.toString(), d(22f), spx(16f))
                TopStat(icons.xp, xpTotal.toString(), d(22f), spx(16f))
            }
            val hinted = !hint.isNullOrBlank()
            // 题卡后方背景：知识包主题色，直角（验收：不要圆角）。
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(top = d(10f))
                    .background(themeColor)
                    .clipToBounds(),
            ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(horizontal = d(20f), vertical = if (hinted) d(4f) else d(14f)),
            ) {
                val cardShape = RoundedCornerShape(d(24f))
                val under = coverUnder
                val showCover = under != null && !flipSettled && flipTick > 0 && !reduceMotion
                Box(Modifier.fillMaxWidth()) {
                if (showCover && under != null) {
                    PracticeQuestionCoverFace(
                        snap = under,
                        scale = scale,
                        d = { d(it) },
                        spx = { spx(it) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            // 在图层阶段读 flipProgress，翻卡逐帧只重绘图层，不重组题卡内容。
                            val progress = flipProgress
                            val enterAngle = if (flipDir < 0) 135f else 45f
                            val flipRotation = enterAngle + (90f - enterAngle) * progress
                            rotationY = 90f - flipRotation
                            translationX = (1f - progress) * (if (flipDir < 0) -64f else 64f) * density
                            cameraDistance = 16f * density
                        }
                        .dropShadow(
                            cardShape,
                            Shadow(
                                radius = d(24f),
                                spread = 0.dp,
                                offset = DpOffset(0.dp, d(8f)),
                                color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF20244A)),
                                alpha = 0.06f,
                            ),
                        )
                        .clip(cardShape)
                        .background(cn.com.qlutch.app.ui.qlutchSurface())
                        .padding(d(16f)),
                    verticalArrangement = Arrangement.spacedBy(if (hinted) d(4f) else d(12f)),
                ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(8f))) {
                    // 题卡状态标签组件：新题→New、重做→Retry；翻看、阅题是答题过程阶段，没有对应学习状态，保持原文字。
                    val badge = when {
                        browsing -> "翻看"
                        !showOptions -> "阅题"
                        card.card_id.let { id -> judged?.card_id == id && judged?.correct == false } -> "重做"
                        else -> "新题"
                    }
                    var cardMenuOpen by remember(card.card_id) { mutableStateOf(false) }
                    val badgeStatus = cardStatusForExistingBadge(badge)
                    if (badgeStatus != null) CardStatusLabel(badgeStatus, scale) else Text(badge, color = greenNew, fontFamily = semi, fontSize = spx(13f))
                    Spacer(Modifier.weight(1f))
                    Box {
                        Box(
                            Modifier
                                .size(d(28f))
                                .clip(CircleShape)
                                .clickable { cardMenuOpen = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            PackMoreDots(
                                tint = cn.com.qlutch.app.ui.qlutchInk(ink),
                                dot = d(PACK_DOTS_DOT),
                                pitch = d(PACK_DOTS_PITCH),
                                modifier = Modifier.size(d(PACK_DOTS_BOX)),
                            )
                        }
                        if (cardMenuOpen) {
                            Popup(
                                popupPositionProvider = remember { PackMenuPositionProvider(gapX = 0, gapY = 8) },
                                onDismissRequest = { cardMenuOpen = false },
                                properties = PopupProperties(focusable = true),
                            ) {
                                QuizCardActionMenu(scale = scale) { cardMenuOpen = false }
                            }
                        }
                    }
                }
                if (!showOptions && !browsing) {
                    Text(PracticeRules.displayStem(card.stem, pointTitle), color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = semi, fontSize = spx(20f))
                    if (!hint.isNullOrBlank()) Text(hint, color = cn.com.qlutch.app.ui.qlutchMuted(muted), fontFamily = regular, fontSize = spx(14f))
                    val thinkShape = RoundedCornerShape(d(24f))
                    Column(
                        Modifier.fillMaxWidth().clip(thinkShape).background(cn.com.qlutch.app.ui.qlutchSurface()).border(d(1f), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE4E8F5)), thinkShape),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(start = d(24f), end = d(24f), top = d(24f), bottom = d(8f)),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(d(14f)),
                        ) {
                            RecallThinkMark(d(48f))
                            Text("先想出答案，再看选项", color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = regular, fontSize = spx(16f))
                        }
                        Box(
                            Modifier.fillMaxWidth().height(d(56f)).clickable(onClick = onShowOptions),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("显示选项", color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = semi, fontSize = spx(16f))
                        }
                    }
                } else {
                    val shownVerdicts = if (judged?.card_id == card.card_id) judged.option_verdicts else card.option_verdicts.orEmpty()
                    val isTrueFalse = card.type == "true_false"
                    val revealMode = judged?.action == "reveal"
                    val userChose = selected.isNotEmpty() || (judged?.action == "judge" && shownVerdicts.any { it.selected })
                    val trueFalseCenter = isTrueFalse && (revealMode || !userChose)
                    val questionOptions = card.options.mapIndexed { index, option ->
                        val verdict = shownVerdicts.firstOrNull { it.option_id == option.option_id }
                        val eliminatedOpt = option.option_id in eliminatedIds
                        val bg = when {
                            eliminatedOpt -> Color(0xFFE8EAF2)
                            verdict?.is_correct == true && (verdict.selected || revealMode || !isTrueFalse) -> PublicQuestionTone.correctBg
                            verdict?.selected == true && verdict.is_correct == false -> PublicQuestionTone.wrongBg
                            option.option_id in selected -> PublicQuestionTone.brandSoft
                            else -> PublicQuestionTone.optionBg
                        }
                        val picked = verdict?.selected == true
                        val stayLocked = card.type != "multiple_choice" && judged?.card_id == card.card_id && judged.stay_on_card == true
                        val clickableOpt = !browsing && !eliminatedOpt && !picked && !stayLocked
                        val letterCorrect = verdict?.is_correct == true && (verdict.selected || revealMode)
                        val letterWrong = verdict?.selected == true && verdict.is_correct == false
                        val labelColor = when {
                            letterCorrect -> PublicQuestionTone.correct
                            letterWrong -> PublicQuestionTone.wrong
                            else -> PublicQuestionTone.ink
                        }
                        val label = PracticeRules.displayOption(option.text, pointTitle)
                        PublicQuestionOptionUi(
                            id = option.option_id,
                            text = label,
                            letter = if (isTrueFalse) null else ('A' + index),
                            background = bg,
                            contentColor = labelColor,
                            enabled = clickableOpt,
                            alpha = if (eliminatedOpt) 0.45f else 1f,
                            showCorrectMark = !eliminatedOpt && letterCorrect,
                            showWrongMark = !eliminatedOpt && letterWrong,
                            isTrueFalse = isTrueFalse,
                            trueFalseCenter = trueFalseCenter,
                            trueFalseIsTrue = label == "正确" || option.text.contains("正确"),
                        )
                    }
                    val questionTools = if (showOptions) {
                        listOf(
                            PublicQuestionToolUi(id = "hint", label = "提示", icon = icons.key),
                            PublicQuestionToolUi(id = "answer", label = "答案", icon = icons.answer),
                            PublicQuestionToolUi(id = "solution", label = "解答", icon = icons.explain),
                            PublicQuestionToolUi(id = "askFriend", label = "求助好友", icon = icons.askFriend),
                        )
                    } else emptyList()
                    PublicQuestionCardBody(
                        stem = PracticeRules.displayStem(card.stem, pointTitle),
                        options = questionOptions,
                        tools = questionTools,
                        scale = scale,
                        hintText = hint,
                        toolsLayout = PublicQuestionToolsLayout.TwoByTwo,
                        compact = hinted,
                        onOptionClick = { onToggle(it) },
                        onToolClick = { id ->
                            when (id) {
                                "hint" -> onHint()
                                "answer" -> onReveal()
                                "solution" -> onSolution()
                                "askFriend" -> onAskFriend()
                            }
                        },
                    )
                }
                }
                } // Box cover
            }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = d(24f), vertical = if (hinted) d(8f) else d(16f)),
                horizontalArrangement = Arrangement.spacedBy(d(12f)),
            ) {
                SoftNav("上一题", enabled = canBrowsePrev, scale = scale, leading = true, modifier = Modifier.weight(1f), onClick = onBrowsePrev)
                OutlineNav("下一题", enabled = (stay && !browsing) || canBrowseNext, scale = scale, trailing = true, modifier = Modifier.weight(1f)) {
                    when {
                        stay && !browsing -> onAdvance()
                        canBrowseNext -> onBrowseNext()
                    }
                }
            }
        }
    }
}

private fun answerLabelFor(card: PracticeSessionCard, selectedIds: Collection<String>, correctIds: Collection<String>? = null, pointTitle: String = ""): String {
    val ids = selectedIds.toList().ifEmpty { correctIds.orEmpty().toList() }
    return card.options.filter { it.option_id in ids }.joinToString(" · ") { PracticeRules.displayOption(it.text, pointTitle) }
}

private fun upsertAnswered(rows: List<AnsweredPracticeRow>, card: PracticeSessionCard, selectedIds: Collection<String>, correctIds: Collection<String>? = null, pointTitle: String = ""): List<AnsweredPracticeRow> {
    val row = AnsweredPracticeRow(
        cardId = card.card_id,
        stem = PracticeRules.displayStem(card.stem, pointTitle),
        answerText = answerLabelFor(card, selectedIds, correctIds, pointTitle),
    )
    return rows.filterNot { it.cardId == card.card_id } + row
}

@Composable
private fun ResultPage(
    result: PracticeSessionResult?,
    sessionXpEarned: Int,
    maxCombo: Int,
    nodeTitle: String,
    answeredRows: List<AnsweredPracticeRow>,
    accessToken: String,
    reduceMotion: Boolean,
    icons: PracticeIcons,
    onClose: () -> Unit,
    onContinue: () -> Unit,
    onPendingMode: () -> Unit,
    onStartSuccessCelebration: () -> Unit,
    onExplain: (AnsweredPracticeRow) -> Unit,
) {
    val context = LocalContext.current
    LaunchedEffect(result?.check_in_feedback) {
        if (result?.check_in_feedback == true) SavedStreak.mark(context, accessToken)
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(paper)) {
        val scale = min(maxWidth.value, 430f) / 390f
        fun d(v: Float) = (v * scale).dp
        fun spx(v: Float) = (v * scale).sp
        val titleInk = Color(0xFF1C1F33)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Box(Modifier.fillMaxWidth().height(d(48f))) {
                CircleButton(onClose, close = true, size = d(36f), modifier = Modifier.align(Alignment.CenterStart).padding(start = d(16f)))
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = d(24f)).padding(bottom = d(140f)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(d(8f)))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("答题", color = cn.com.qlutch.app.ui.qlutchInk(titleInk), fontFamily = extrabold, fontSize = spx(14f))
                        Text("完成", color = cn.com.qlutch.app.ui.qlutchInk(titleInk), fontFamily = extrabold, fontSize = spx(34f), modifier = Modifier.padding(top = d(2f)))
                    }
                    Row(Modifier.padding(top = d(12f)), horizontalArrangement = Arrangement.spacedBy(d(8f)), verticalAlignment = Alignment.CenterVertically) {
                        val mul = PublicRewardCardFactory.comboMultiplierLabel(maxCombo)
                        if (mul != null) {
                            // 完成页倍数：与同排经验、金币胶囊同形状、同内边距；底色取倍数橙色的浅色调。
                            ResultRewardChip(rememberTargetBadge(LocalContext.current), mul, Color(0xFFFFEDE4), Color(0xFFFF6B35), d(10f), spx(12f), d(18f))
                        }
                        ResultRewardChip(icons.xp, "+$sessionXpEarned XP", Color(0xFFDCFCE7), Color(0xFF18A34A), d(10f), spx(12f), d(18f))
                        ResultRewardChip(icons.coin, "+${result?.coins_earned ?: 0}", Color(0xFFFFF6DB), ink, d(10f), spx(12f), d(18f))
                    }
                    Spacer(Modifier.height(d(16f)))
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(d(22f))).background(cn.com.qlutch.app.ui.qlutchSurface()).padding(d(18f)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(d(10f)),
                    ) {
                        Text(nodeTitle.ifBlank { "知识点" }, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = semi, fontSize = spx(16f))
                        ResultAccuracyRing(
                            size = d(121f),
                            coinsEarned = result?.coins_earned ?: 0L,
                            totalCount = result?.total_count ?: 0L,
                            passed = PracticeRules.knowledgePointPassed(result?.crystal_state),
                            reduceMotion = reduceMotion,
                            onStartSuccessCelebration = onStartSuccessCelebration,
                        )
                        Text("知识点尽入脑海", color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF5A6082)), fontFamily = regular, fontSize = spx(13f))
                        if (result?.check_in_feedback == true) {
                            Text("今日打卡奖励已发放", color = greenNew, fontFamily = semi, fontSize = spx(13f))
                        }
                        ActionButton(type = ActionButtonType.Secondary, label = "来一轮艰难模式", onClick = onPendingMode, scale = scale, widthPx = 322f, heightPx = 48f, iconSize = 28f, icon = icons.modeHard?.let { bmp -> { Image(bmp, contentDescription = null, modifier = Modifier.size(d(28f)), contentScale = ContentScale.Fit) } }, modifier = Modifier.fillMaxWidth())
                        ActionButton(type = ActionButtonType.Secondary, label = "来一轮竞速模式", onClick = onPendingMode, scale = scale, widthPx = 322f, heightPx = 48f, iconSize = 28f, icon = icons.modeSpeed?.let { bmp -> { Image(bmp, contentDescription = null, modifier = Modifier.size(d(28f)), contentScale = ContentScale.Fit) } }, modifier = Modifier.fillMaxWidth())
                    }
                    if (answeredRows.isNotEmpty()) {
                        Spacer(Modifier.height(d(16f)))
                        Text("已作答", color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = semi, fontSize = spx(14f), modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(d(10f)))
                        Column(verticalArrangement = Arrangement.spacedBy(d(10f)), modifier = Modifier.fillMaxWidth()) {
                            answeredRows.forEach { row ->
                                Column(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(d(20f))).background(cn.com.qlutch.app.ui.qlutchSurface()).border(1.dp, cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE8EAF4)), RoundedCornerShape(d(20f))).padding(horizontal = d(12f), vertical = d(14f)),
                                    verticalArrangement = Arrangement.spacedBy(d(6f)),
                                ) {
                                    Text(row.stem, color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF2D3154)), fontFamily = regular, fontSize = spx(15f))
                                    if (row.answerText.isNotBlank()) {
                                        Text(row.answerText, color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF5A608C)), fontFamily = regular, fontSize = spx(14f))
                                    }
                                    ActionButton(
                                        type = ActionButtonType.Secondary,
                                        label = "讲解",
                                        onClick = { onExplain(row) },
                                        scale = scale,
                                        widthPx = null,
                                        heightPx = 40f,
                                        icon = icons.explain?.let { bmp -> { Image(bmp, contentDescription = null, modifier = Modifier.size(d(20f)), contentScale = ContentScale.Fit) } },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(d(24f)))
                }
                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Brush.verticalGradient(colorStops = arrayOf(0f to paper.copy(alpha = 0f), 0.35f to paper, 1f to paper))).padding(horizontal = d(24f)).padding(top = d(24f), bottom = d(16f)),
                    verticalArrangement = Arrangement.spacedBy(d(10f)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ActionButton(type = ActionButtonType.Secondary, label = "用这套卡组挑战好友", onClick = onPendingMode, scale = scale, widthPx = 358f, heightPx = 50f, iconSize = 22f, icon = icons.modeChallenge?.let { bmp -> { Image(bmp, contentDescription = null, modifier = Modifier.size(d(22f)), contentScale = ContentScale.Fit) } }, modifier = Modifier.fillMaxWidth())
                    ActionButton(type = ActionButtonType.Primary, label = PracticeRules.CONTINUE, onClick = onContinue, scale = scale, widthPx = 358f, heightPx = 50f, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun ResultRewardChip(
    icon: androidx.compose.ui.graphics.ImageBitmap?,
    label: String,
    background: Color,
    foreground: Color,
    pad: androidx.compose.ui.unit.Dp,
    textSize: androidx.compose.ui.unit.TextUnit,
    iconSize: androidx.compose.ui.unit.Dp,
) {
    Row(
        Modifier.clip(RoundedCornerShape(999.dp)).background(background).padding(horizontal = pad, vertical = pad * 0.6f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) {
            Image(icon, contentDescription = null, modifier = Modifier.size(iconSize), contentScale = ContentScale.Fit)
        }
        Text(label, color = foreground, fontFamily = semi, fontSize = textSize)
    }
}

@Composable
private fun SolutionPage(
    title: String,
    body: String,
    answered: Int,
    total: Int,
    hintLeft: Int,
    hintInventory: Int,
    focusLeft: Int,
    blueHearts: Int,
    coins: Int,
    xpTotal: Int,
    icons: PracticeIcons,
    onAsk: (String) -> Unit,
    onPending: () -> Unit,
    onBack: () -> Unit,
) {
    val storedTurns = remember { PracticeRules.layoutSolution(body).turns.size }
    val laid = PracticeRules.layoutSolution(body)
    val freshTurns = laid.turns.drop(storedTurns)
    val solutionScroll = rememberScrollState()
    var asking by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    val askFocus = remember { FocusRequester() }
    LaunchedEffect(asking) {
        if (asking) {
            solutionScroll.scrollTo(0)
            askFocus.requestFocus()
        }
    }
    fun sendDraft() {
        val question = draft.trim()
        if (question.isEmpty()) return
        onAsk(question)
        draft = ""
        asking = false
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(paper).statusBarsPadding()) {
        val scale = min(maxWidth.value, 430f) / 390f
        fun d(v: Float) = (v * scale).dp
        fun spx(v: Float) = (v * scale).sp
        Column(Modifier.fillMaxSize().imePadding()) {
            Box(Modifier.fillMaxWidth().height(d(48f))) {
                Box(
                    Modifier.align(Alignment.CenterStart).padding(start = d(16f)).size(d(36f)).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("×", color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = semi, fontSize = spx(22f))
                }
                Text(PracticeRules.DISPLAY, modifier = Modifier.align(Alignment.Center), color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = semi, fontSize = spx(16f))
            }
            Row(
                Modifier.fillMaxWidth().height(d(20f)).padding(horizontal = d(20f)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(d(8f)),
            ) {
                val fraction = PracticeRules.progressFraction(answered, total)
                Box(Modifier.weight(1f).height(d(6f)).clip(RoundedCornerShape(99.dp)).background(Color(0xFFE5E8F5))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(brand))
                }
                Text(PracticeRules.progress(answered, total), color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF5A6082)), fontFamily = medium, fontSize = spx(12f))
            }
            Row(
                Modifier.fillMaxWidth().height(d(40f)).padding(horizontal = d(20f)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(d(12f)), verticalAlignment = Alignment.CenterVertically) {
                    TopStat(icons.key, (hintLeft + hintInventory).toString(), d(22f), spx(13f))
                    TopStat(icons.redHeart, focusLeft.toString(), d(22f), spx(13f))
                    TopStat(icons.blueHeart, blueHearts.toString(), d(22f), spx(13f))
                }
                Spacer(Modifier.weight(1f))
                TopStat(icons.coin, coins.toString(), d(22f), spx(13f))
                TopStat(icons.xp, xpTotal.toString(), d(22f), spx(13f))
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().clipToBounds().verticalScroll(solutionScroll).padding(horizontal = d(20f)).padding(top = if (asking) 0.dp else d(8f), bottom = if (asking) d(4f) else d(12f)),
                verticalArrangement = Arrangement.spacedBy(if (asking) d(6f) else d(12f)),
            ) {
                if (!asking) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(8f))) {
                        if (icons.fox != null) {
                            Image(icons.fox, contentDescription = PracticeRules.SOLUTION_AUTHOR, modifier = Modifier.size(d(36f)).clip(CircleShape), contentScale = ContentScale.Fit)
                        } else {
                            Box(Modifier.size(d(36f)).clip(CircleShape).background(brandSoft))
                        }
                        Text(PracticeRules.SOLUTION_AUTHOR, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = semi, fontSize = spx(14f))
                    }
                }
                Text(title.ifBlank { PracticeRules.SOLUTION }, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = semi, fontSize = if (asking) spx(16f) else spx(20f))
                laid.paragraphs.forEach { paragraph ->
                    Text(paragraph, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = regular, fontSize = spx(15f), lineHeight = if (asking) spx(22f) else spx(28f))
                }
                if (!asking) {
                    Column(verticalArrangement = Arrangement.spacedBy(d(10f))) {
                        Text(PracticeRules.KEY_POINTS, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = semi, fontSize = spx(16f))
                        laid.points.forEach { point ->
                            Row(horizontalArrangement = Arrangement.spacedBy(d(8f)), verticalAlignment = Alignment.Top) {
                                Box(Modifier.padding(top = d(6f)).size(d(6f)).clip(CircleShape).background(brand))
                                Text(PracticeRules.displayOption(point, title), color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = regular, fontSize = spx(13f), modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                freshTurns.forEach { turn ->
                    val plain = turn.question == PracticeRules.PLAIN
                    Text(
                        if (plain) PracticeRules.PLAIN_BUBBLE else turn.question,
                        color = brand,
                        fontFamily = medium,
                        fontSize = spx(13f),
                        modifier = Modifier.align(Alignment.End).clip(RoundedCornerShape(d(16f))).background(Color(0xFFECE9FF)).padding(horizontal = d(14f), vertical = d(12f)),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(8f))) {
                        if (icons.fox != null) {
                            Image(icons.fox, contentDescription = null, modifier = Modifier.size(d(28f)).clip(CircleShape), contentScale = ContentScale.Fit)
                        }
                        Text(PracticeRules.SOLUTION_AUTHOR, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = semi, fontSize = spx(13f))
                    }
                    if (plain) Text(PracticeRules.PLAIN_TITLE, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = semi, fontSize = spx(15f))
                    if (turn.reply.isNotEmpty()) {
                        Text(turn.reply, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = regular, fontSize = spx(15f), lineHeight = spx(28f))
                    }
                }
            }
            if (asking) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = d(20f)).padding(bottom = d(8f)),
                    verticalArrangement = Arrangement.spacedBy(d(6f)),
                ) {
                    Text(PracticeRules.KEY_POINTS, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = semi, fontSize = spx(16f))
                    laid.points.forEach { point ->
                        Row(horizontalArrangement = Arrangement.spacedBy(d(8f)), verticalAlignment = Alignment.Top) {
                            Box(Modifier.padding(top = d(6f)).size(d(6f)).clip(CircleShape).background(brand))
                            Text(PracticeRules.displayOption(point, title), color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = regular, fontSize = spx(13f), modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = d(20f)), verticalArrangement = Arrangement.spacedBy(d(10f))) {
                Row(horizontalArrangement = Arrangement.spacedBy(d(10f))) {
                    ExplainAction(PracticeRules.PLAIN, ExplainGlyph.Plain, scale, Modifier.weight(1f)) { onAsk(PracticeRules.PLAIN) }
                    ExplainAction(PracticeRules.FOLLOW, ExplainGlyph.Follow, scale, Modifier.weight(1f), selected = asking) {
                        asking = true
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(d(10f))) {
                    ExplainAction(PracticeRules.DETAIL, ExplainGlyph.Detail, scale, Modifier.weight(1f), onClick = onPending)
                    ExplainAction(PracticeRules.SHARE, ExplainGlyph.Share, scale, Modifier.weight(1f), onClick = onPending)
                }
            }
            if (asking) {
                Row(
                    Modifier.fillMaxWidth().height(d(48f)).padding(horizontal = d(16f), vertical = d(6f)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(8f)),
                ) {
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        textStyle = TextStyle(color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = regular, fontSize = spx(13f)),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendDraft() }),
                        modifier = Modifier
                            .weight(1f)
                            .height(d(36f))
                            .focusRequester(askFocus)
                            .clip(RoundedCornerShape(d(18f)))
                            .background(cn.com.qlutch.app.ui.qlutchSurface())
                            .border(d(1f), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE0E5F2)), RoundedCornerShape(d(18f)))
                            .padding(horizontal = d(14f)),
                        decorationBox = { inner ->
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                                if (draft.isEmpty()) {
                                    Text(PracticeRules.ASK_PLACEHOLDER, color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF5A6082)), fontFamily = regular, fontSize = spx(13f))
                                }
                                inner()
                            }
                        },
                    )
                    Box(
                        Modifier.size(d(36f)).clip(RoundedCornerShape(d(18f))).background(Color(0xFF7C5CFC)).clickable(onClick = { sendDraft() }),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("↑", color = Color.White, fontFamily = medium, fontSize = spx(18f))
                    }
                    Box(
                        Modifier.size(d(36f)).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface()).border(d(1f), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE0E5F2)), CircleShape).clickable {
                            draft = ""
                            asking = false
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("×", color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = semi, fontSize = spx(14f))
                    }
                }
            }
            if (!asking) {
                Box(
                    Modifier.fillMaxWidth().padding(horizontal = d(20f), vertical = d(16f)).height(d(52f)).clip(RoundedCornerShape(d(18f))).background(brand).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(PracticeRules.CONTINUE, color = Color.White, fontFamily = semi, fontSize = spx(16f))
                }
            }
        }
    }
}

/** 答题页设置半屏。外壳用公共 PublicSheet，最高 90% 屏高可滚动；英文原文。Hide options 接到本会话 showOptions。 */
@Composable
private fun QuizSettingsSheet(
    reduceMotion: Boolean,
    allCards: Int,
    dueCards: Int,
    hideOptionsInitially: Boolean,
    onHideOptionsInitially: (Boolean) -> Unit,
    onShare: () -> Unit,
    onClose: () -> Unit,
) {
    var style by remember { mutableIntStateOf(1) }
    var hideOptions by remember(hideOptionsInitially) { mutableStateOf(hideOptionsInitially) }
    var lightning by remember { mutableStateOf(false) }
    var spelling by remember { mutableStateOf(true) }
    val styles = listOf("Mixed", "Multiple choice only", "Typing preferred", "Flashcards only")
    val groupInk = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF3F4A5A))
    val rowInk = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF1F2937))
    val radioInk = cn.com.qlutch.app.ui.qlutchInk(ink)
    val line = Color(0xFFE5E7EB)
    @Composable
    fun groupLabel(text: String) {
        Text(text, color = groupInk, fontFamily = semi, fontSize = 15.sp, modifier = Modifier.padding(top = 20.dp, bottom = 10.dp))
    }
    @Composable
    fun radio(selected: Boolean, enabled: Boolean) {
        Box(
            Modifier.size(22.dp).clip(CircleShape).border(1.5.dp, if (selected) radioInk else if (enabled) Color(0xFF9CA3AF) else cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE5E7EB)), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Box(Modifier.size(12.dp).clip(CircleShape).background(radioInk))
        }
    }
    @Composable
    fun choiceRow(label: String, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp)
                .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, color = if (enabled) rowInk else Color(0xFFB6BCC6), fontFamily = regular, fontSize = 16.sp, modifier = Modifier.weight(1f))
            radio(selected, enabled)
        }
    }
    @Composable
    fun toggleRow(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, color = rowInk, fontFamily = regular, fontSize = 16.sp, modifier = Modifier.weight(1f))
            cn.com.qlutch.app.shell.ShellToggle(on = on, onChange = onChange)
        }
    }
    @Composable
    fun divider() {
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(cn.com.qlutch.app.ui.qlutchBorder(line)))
    }
    val shape = RoundedCornerShape(16.dp)
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val cap = publicSheetScreenCapHeight(maxHeight.value, 0.9f).dp
    PublicSheet(
        onDismiss = onClose,
        reduceMotion = reduceMotion,
        onClose = onClose,
        heightCap = cap,
        title = {
            Text("Quiz Settings", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF1F2A44)), fontFamily = semi, fontSize = 18.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        },
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 8.dp)) {
            groupLabel("Preferred question style")
            Column(Modifier.fillMaxWidth().clip(shape).border(1.dp, cn.com.qlutch.app.ui.qlutchBorder(line), shape)) {
                styles.forEachIndexed { index, label ->
                    if (index > 0) divider()
                    choiceRow(label, selected = style == index) { style = index }
                }
            }
            groupLabel("Spaced repetition")
            Column(Modifier.fillMaxWidth().clip(shape).border(1.dp, cn.com.qlutch.app.ui.qlutchBorder(line), shape)) {
                choiceRow("All cards ($allCards)", selected = true) {}
                divider()
                choiceRow("Due cards ($dueCards)", selected = false, enabled = dueCards > 0) {}
            }
            groupLabel("Settings")
            Column(Modifier.fillMaxWidth().clip(shape).border(1.dp, cn.com.qlutch.app.ui.qlutchBorder(line), shape)) {
                toggleRow("Hide options initially", hideOptions) {
                    hideOptions = it
                    onHideOptionsInitially(it)
                }
                divider()
                toggleRow("Lightning rounds", lightning) { lightning = it }
                divider()
                toggleRow("Spelling mistakes allowed", spelling) { spelling = it }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 16.dp).height(52.dp).clip(RoundedCornerShape(999.dp))
                    .border(1.dp, cn.com.qlutch.app.ui.qlutchBorder(line), RoundedCornerShape(999.dp)).clickable(onClick = onShare),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                Canvas(Modifier.size(20.dp)) { drawPhosphor(PhosphorIcon.UploadSimple, radioInk) }
                Text("Share quiz", color = rowInk, fontFamily = semi, fontSize = 16.sp)
            }
        }
    }
    }
}

@Composable
internal fun CourseFocusSheet(reduceMotion: Boolean, onClose: () -> Unit, onSkip: () -> Unit, onVip: () -> Unit) {
    FocusSheet(reduceMotion, onClose, onSkip, onVip)
}

@Composable
private fun FocusSheet(reduceMotion: Boolean, onClose: () -> Unit, onSkip: () -> Unit, onVip: () -> Unit) {
    PublicSheet(onDismiss = onClose, reduceMotion = reduceMotion, onClose = onClose, title = {
        Text(PracticeRules.FOCUS_TITLE, color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF1F2A44)), fontFamily = semi, fontSize = 18.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    }) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("0", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF374151)), fontFamily = semi, fontSize = 15.sp)
            Text(PracticeRules.COOLDOWN, color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF5A6082)), fontFamily = regular, fontSize = 13.sp)
            Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFFE5E7EB))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(0.4f).clip(RoundedCornerShape(4.dp)).background(Color(0xFFF85A5A)))
            }
            Text("开通VIP，进入无限制专注心模式", color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF5A6082)), fontFamily = regular, fontSize = 12.sp)
            Box(
                Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(999.dp)).background(cn.com.qlutch.app.ui.qlutchSurface()).border(1.5.dp, cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE0E5F2)), RoundedCornerShape(999.dp)).clickable(onClick = onSkip),
                contentAlignment = Alignment.Center,
            ) {
                Text(PracticeRules.SKIP_COINS, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = semi, fontSize = 14.sp)
            }
            Box(
                Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(999.dp)).background(brand).clickable(onClick = onVip),
                contentAlignment = Alignment.Center,
            ) {
                Text(PracticeRules.OPEN_VIP, color = Color.White, fontFamily = semi, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun HintShopSheet(reduceMotion: Boolean, onClose: () -> Unit, onBuyPack: () -> Unit, onUnlimited: () -> Unit) {
    PublicSheet(onDismiss = onClose, reduceMotion = reduceMotion, onClose = onClose, title = {
        Text("补充提示", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF1F2A44)), fontFamily = semi, fontSize = 18.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    }) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("今日提示已用完或库存不足。可购买提示包，或开通 Unlimited。", color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF5A6082)), fontFamily = regular, fontSize = 13.sp)
            Box(
                Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(999.dp)).background(cn.com.qlutch.app.ui.qlutchSurface()).border(1.5.dp, cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE0E5F2)), RoundedCornerShape(999.dp)).clickable(onClick = onBuyPack),
                contentAlignment = Alignment.Center,
            ) {
                Text("购买提示包", color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = semi, fontSize = 14.sp)
            }
            Box(
                Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(999.dp)).background(brand).clickable(onClick = onUnlimited),
                contentAlignment = Alignment.Center,
            ) {
                Text(PracticeRules.OPEN_VIP, color = Color.White, fontFamily = semi, fontSize = 14.sp)
            }
        }
    }
}


@Composable
private fun ResultAccuracyRing(
    size: androidx.compose.ui.unit.Dp,
    coinsEarned: Long,
    totalCount: Long,
    passed: Boolean,
    reduceMotion: Boolean,
    onStartSuccessCelebration: () -> Unit,
) {
    val target = PracticeRules.firstTryRatePercent(coinsEarned, totalCount)
    val density = LocalDensity.current
    var shownProgress by remember(target) { mutableIntStateOf(if (reduceMotion) target else 0) }
    var rotationY by remember { mutableFloatStateOf(0f) }
    var ringAlpha by remember { mutableFloatStateOf(1f) }
    var celebrationStarted by remember { mutableStateOf(false) }
    // 全对时旋转到 180° 后，用紫底打勾图标接替立体进度环继续转完后半圈（同一角度、同一透明度）。
    var showCheck by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var checkIcon by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    LaunchedEffect(Unit) {
        checkIcon = withContext(Dispatchers.IO) {
            decodePracticeBitmap(context, "practice/icons/purple-check.png", 640)
        }
    }

    LaunchedEffect(target, passed, reduceMotion) {
        celebrationStarted = false
        showCheck = false
        rotationY = 0f
        ringAlpha = 1f
        if (reduceMotion) {
            shownProgress = target
        } else {
            shownProgress = 0
            animateByClock(1000L) { shownProgress = (target * it).toInt() }
            shownProgress = target
        }
        if (!passed) return@LaunchedEffect
        // 环：正面(0°) 透明度1 → 侧面(90°) 透明度0；随后紫勾：侧面(-90°) 透明度0 → 正面(0°) 透明度1。
        // 辉 2026-12-18：旋转速度加快一倍（每段 1000ms → 500ms）；彩纸在环透明度到 0 时开播。
        animateByClock(250L) { t ->
            rotationY = 90f * t
            ringAlpha = (1f - t).coerceIn(0f, 1f)
        }
        rotationY = 90f
        ringAlpha = 0f
        if (!celebrationStarted) {
            celebrationStarted = true
            onStartSuccessCelebration()
        }
        if (checkIcon == null) {
            checkIcon = withContext(Dispatchers.IO) {
                decodePracticeBitmap(context, "practice/icons/purple-check.png", 640)
            }
        }
        showCheck = checkIcon != null
        if (showCheck) {
            rotationY = -90f
            ringAlpha = 0f
            animateByClock(250L) { t ->
                rotationY = -90f + 90f * t
                ringAlpha = t.coerceIn(0f, 1f)
            }
            rotationY = 0f
            ringAlpha = 1f
        }
    }

    val spin = Modifier.graphicsLayer {
        this.rotationY = rotationY
        this.alpha = ringAlpha
        cameraDistance = 12f * density.density
    }
    val checkBitmap = checkIcon
    if (showCheck && checkBitmap != null) {
        Image(
            bitmap = checkBitmap,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(size).then(spin),
        )
    } else {
        FacetedProgressRing(
            size = size,
            progress = shownProgress,
            modifier = spin,
        )
    }
}

@Composable
private fun TopStat(icon: androidx.compose.ui.graphics.ImageBitmap?, value: String, iconSize: androidx.compose.ui.unit.Dp, textSize: androidx.compose.ui.unit.TextUnit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (icon != null) {
            Image(icon, contentDescription = null, modifier = Modifier.size(iconSize), contentScale = ContentScale.Fit)
        }
        Text(value, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = semi, fontSize = textSize)
    }
}

@Composable
private fun CircleButton(onClick: () -> Unit, close: Boolean = false, size: androidx.compose.ui.unit.Dp = 40.dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface()).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (close) {
            Text("×", color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = semi, fontSize = 18.sp)
        } else {
            HeaderBackChevron(Modifier.size(20.dp), box = 20f)
        }
    }
}

@Composable
private fun Tool(label: String, scale: Float, modifier: Modifier, icon: androidx.compose.ui.graphics.ImageBitmap?, onClick: () -> Unit) {
    Row(
        modifier
            .height((44f * scale).dp)
            .clip(RoundedCornerShape(999.dp))
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .border((1f * scale).dp, cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE4E8F5)), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy((6f * scale).dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Image(icon, contentDescription = null, modifier = Modifier.size((20f * scale).dp), contentScale = ContentScale.Fit)
        }
        Text(label, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = medium, fontSize = (13f * scale).sp)
    }
}

@Composable
private fun PendingRow(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = cn.com.qlutch.app.ui.qlutchInk(ink),
        fontFamily = semi,
        fontSize = 15.sp,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(cn.com.qlutch.app.ui.qlutchSurface()).clickable(onClick = onClick).padding(14.dp),
    )
}

@Composable
private fun SoftNav(label: String, enabled: Boolean, scale: Float, modifier: Modifier, leading: Boolean = false, onClick: () -> Unit) {
    // 附件1：白底浅描边胶囊，仅左右切换图标，无中文。
    Box(
        modifier
            .height((44f * scale).dp)
            .clip(RoundedCornerShape(999.dp))
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .border((1f * scale).dp, cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE6E8F0)), RoundedCornerShape(999.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (enabled) cn.com.qlutch.app.ui.qlutchInk(ink) else muted.copy(alpha = 0.45f)
        Canvas(Modifier.size((20f * scale).dp)) {
            drawSkipMark(previous = leading, color = tint)
        }
    }
}

@Composable
private fun OutlineNav(label: String, enabled: Boolean, scale: Float, modifier: Modifier, trailing: Boolean = false, onClick: () -> Unit) {
    // 附件1：右侧为向右三角 + 竖杠，与左侧竖杠 + 向左三角成对。
    Box(
        modifier
            .height((44f * scale).dp)
            .clip(RoundedCornerShape(999.dp))
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .border((1f * scale).dp, cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE6E8F0)), RoundedCornerShape(999.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (enabled) cn.com.qlutch.app.ui.qlutchInk(ink) else muted.copy(alpha = 0.45f)
        Canvas(Modifier.size((20f * scale).dp)) {
            drawSkipMark(previous = !trailing, color = tint)
        }
    }
}

@Composable
private fun FilledNav(label: String, enabled: Boolean, scale: Float, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height((52f * scale).dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (enabled) brand else muted.copy(alpha = 0.35f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontFamily = semi, fontSize = (16f * scale).sp)
    }
}

private data class PracticeIcons(
    val key: androidx.compose.ui.graphics.ImageBitmap? = null,
    val redHeart: androidx.compose.ui.graphics.ImageBitmap? = null,
    val blueHeart: androidx.compose.ui.graphics.ImageBitmap? = null,
    val yellowHeart: androidx.compose.ui.graphics.ImageBitmap? = null,
    val answer: androidx.compose.ui.graphics.ImageBitmap? = null,
    val explain: androidx.compose.ui.graphics.ImageBitmap? = null,
    val askFriend: androidx.compose.ui.graphics.ImageBitmap? = null,
    val fox: androidx.compose.ui.graphics.ImageBitmap? = null,
    val coin: androidx.compose.ui.graphics.ImageBitmap? = null,
    val xp: androidx.compose.ui.graphics.ImageBitmap? = null,
    val modeHard: androidx.compose.ui.graphics.ImageBitmap? = null,
    val modeSpeed: androidx.compose.ui.graphics.ImageBitmap? = null,
    val modeChallenge: androidx.compose.ui.graphics.ImageBitmap? = null,
)

/** 按经过时间推进，掉帧时跳到当前进度，不把每一步的等待叠加上去。 */
private suspend fun animateByClock(durationMs: Long, onFrame: (Float) -> Unit) {
    val start = withFrameNanos { it }
    while (true) {
        val now = withFrameNanos { it }
        val t = ((now - start) / 1_000_000.0 / durationMs.toDouble()).toFloat()
        if (t >= 1f) {
            onFrame(1f)
            return
        }
        onFrame(t.coerceAtLeast(0f))
    }
}

private fun decodePracticeBitmap(
    context: android.content.Context,
    path: String,
    maxSide: Int,
): androidx.compose.ui.graphics.ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.assets.open(path).use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    val side = maxOf(bounds.outWidth, bounds.outHeight)
    while (side / (sample * 2) >= maxSide) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    context.assets.open(path).use { BitmapFactory.decodeStream(it, null, opts)?.asImageBitmap() }
}.getOrNull()

private fun loadPracticeIcons(context: android.content.Context): PracticeIcons {
    fun one(name: String) = decodePracticeBitmap(context, "practice/icons/$name", 160)
    return PracticeIcons(
        one("key.png"),
        one("red-heart.png"),
        one("blue-heart.png"),
        one("yellow-heart.png"),
        one("answer.png"),
        one("explain.png"),
        one("ask-friend.png"),
        one("fox.png"),
        one("coin.png"),
        one("xp-badge.png"),
        one("mode-hard.png"),
        one("mode-speed.png"),
        one("mode-challenge.png"),
    )
}

/** 旧奔跑序列仍留在 assets 供回归校验；进入答题加载已改为 reading_2s.gif，勿在 UI 路径同步解码。 */
private fun loadRunFrames(context: android.content.Context): List<androidx.compose.ui.graphics.ImageBitmap> {
    val options = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
    val frames = (1..50).mapNotNull { index ->
        val name = "practice/run/frame-%02d.webp".format(index)
        runCatching {
            context.assets.open(name).use { BitmapFactory.decodeStream(it, null, options) }
        }.getOrNull()
    }
    val first = frames.firstOrNull() ?: return emptyList()
    if (!first.hasAlpha()) return emptyList()
    val corner = first.getPixel(0, 0)
    if (AndroidColor.alpha(corner) > 250 && AndroidColor.red(corner) < 8 && AndroidColor.green(corner) < 8 && AndroidColor.blue(corner) < 8) {
        return emptyList()
    }
    return cropRunToOpaque(frames).map { it.asImageBitmap() }
}

/** 奔跑帧画布约 540×960，松鼠不透明区域只有画布高度的一半。按整帧 205dp 摆，可见松鼠只有屏高的一成。裁到不透明区域后再按屏高 24% 画。 */
private fun cropRunToOpaque(frames: List<Bitmap>): List<Bitmap> {
    val width = frames.first().width
    val height = frames.first().height
    val pixels = IntArray(width * height)
    var left = width
    var top = height
    var right = 0
    var bottom = 0
    for (frame in frames) {
        if (frame.width != width || frame.height != height) return frames
        frame.getPixels(pixels, 0, width, 0, 0, width, height)
        var y = 0
        while (y < height) {
            val row = y * width
            var x = 0
            while (x < width) {
                if (AndroidColor.alpha(pixels[row + x]) > 16) {
                    if (x < left) left = x
                    if (y < top) top = y
                    if (x > right) right = x
                    if (y > bottom) bottom = y
                }
                x += 2
            }
            y += 2
        }
    }
    if (right <= left || bottom <= top) return frames
    left = (left - 2).coerceAtLeast(0)
    top = (top - 2).coerceAtLeast(0)
    right = (right + 3).coerceAtMost(width)
    bottom = (bottom + 3).coerceAtMost(height)
    val cropW = right - left
    val cropH = bottom - top
    if (cropW < 8 || cropH < 8) return frames
    return frames.map { Bitmap.createBitmap(it, left, top, cropW, cropH) }
}

private fun runSquirrelSize(screenHeightDp: Float, frame: androidx.compose.ui.graphics.ImageBitmap?): Pair<Float, Float> {
    val height = (screenHeightDp * 0.24f).coerceAtLeast(120f)
    val aspect = if (frame != null && frame.height > 0) frame.width.toFloat() / frame.height.toFloat() else 154f / 205f
    return height * aspect to height
}

@Composable
private fun RecallThinkMark(size: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(Color(0xFFEFEBFF)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size * (24f / 48f))) {
            val s = this.size.minDimension / 24f
            val stroke = Stroke(width = 2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val purple = Color(0xFF6C5CE7)
            fun map(x: Float, y: Float, left: Float, top: Float, w: Float, h: Float, vw: Float, vh: Float) =
                Offset((left + x / vw * w) * s, (top + y / vh * h) * s)
            val diamond = Path().apply {
                val a = map(1f, 5.2f, 2f, 5f, 20f, 10.4f, 20f, 11f)
                val b = map(10f, 1f, 2f, 5f, 20f, 10.4f, 20f, 11f)
                val c = map(19f, 5.2f, 2f, 5f, 20f, 10.4f, 20f, 11f)
                val dpt = map(10f, 9.4f, 2f, 5f, 20f, 10.4f, 20f, 11f)
                moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); lineTo(dpt.x, dpt.y); close()
            }
            drawPath(diamond, purple, style = stroke)
            val cap = Path().apply {
                fun c(x: Float, y: Float) = map(x, y, 6.5f, 12f, 11f, 7.3f, 11f, 8f)
                val a = c(1f, 1f)
                val b = c(1f, 4.2f)
                moveTo(a.x, a.y)
                lineTo(b.x, b.y)
                val c1 = c(1f, 5.4f)
                val c2 = c(3f, 6.3f)
                val mid = c(5.5f, 6.3f)
                cubicTo(c1.x, c1.y, c2.x, c2.y, mid.x, mid.y)
                val c3 = c(8f, 6.3f)
                val c4 = c(10f, 5.4f)
                val right = c(10f, 4.2f)
                cubicTo(c3.x, c3.y, c4.x, c4.y, right.x, right.y)
                val top = c(10f, 1f)
                lineTo(top.x, top.y)
            }
            drawPath(cap, purple, style = stroke)
            val tassel = Path().apply {
                val a = map(1.00018f, 1.00018f, 16.2f, 10.6f, 5.3f, 5.2f, 6f, 6f)
                val b = map(4.30018f, 4.20018f, 16.2f, 10.6f, 5.3f, 5.2f, 6f, 6f)
                moveTo(a.x, a.y)
                cubicTo(
                    map(1.40018f, 3.00018f, 16.2f, 10.6f, 5.3f, 5.2f, 6f, 6f).x,
                    map(1.40018f, 3.00018f, 16.2f, 10.6f, 5.3f, 5.2f, 6f, 6f).y,
                    map(2.80018f, 4.10018f, 16.2f, 10.6f, 5.3f, 5.2f, 6f, 6f).x,
                    map(2.80018f, 4.10018f, 16.2f, 10.6f, 5.3f, 5.2f, 6f, 6f).y,
                    b.x, b.y,
                )
            }
            drawPath(tassel, purple, style = stroke)
        }
    }
}

/** 附件1 底部左右切换：上一题为竖杠 + 向左三角，下一题为向右三角 + 竖杠。 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSkipMark(previous: Boolean, color: Color) {
    val w = size.width
    val h = size.height
    fun tri(points: List<Pair<Float, Float>>) {
        val p = Path().apply {
            moveTo(points[0].first * w, points[0].second * h)
            points.drop(1).forEach { lineTo(it.first * w, it.second * h) }
            close()
        }
        drawPath(p, color)
    }
    if (previous) {
        drawRoundRect(
            color,
            topLeft = Offset(0.08f * w, 0.18f * h),
            size = androidx.compose.ui.geometry.Size(0.12f * w, 0.64f * h),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(0.04f * w),
        )
        tri(listOf(0.28f to 0.5f, 0.90f to 0.16f, 0.90f to 0.84f))
    } else {
        tri(listOf(0.10f to 0.16f, 0.10f to 0.84f, 0.72f to 0.5f))
        drawRoundRect(
            color,
            topLeft = Offset(0.80f * w, 0.18f * h),
            size = androidx.compose.ui.geometry.Size(0.12f * w, 0.64f * h),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(0.04f * w),
        )
    }
}

@Composable
private fun QuizCardActionMenu(scale: Float, onPick: () -> Unit) {
    val d = { px: Float -> (px * scale).dp }
    val shape = RoundedCornerShape(d(16f))
    val rows = listOf(
        "Star card" to PhosphorIcon.Star,
        "Edit card" to PhosphorIcon.PencilSimple,
        "Delete card" to PhosphorIcon.Trash,
    )
    Column(
        Modifier
            .width(d(210f))
            .dropShadow(
                shape,
                Shadow(
                    radius = d(18f),
                    spread = 0.dp,
                    offset = DpOffset(0.dp, d(6f)),
                    color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF0F172A)),
                    alpha = 0.16f,
                ),
            )
            .clip(shape)
            .background(cn.com.qlutch.app.ui.qlutchSurface()),
    ) {
        rows.forEachIndexed { index, (label, icon) ->
            if (index > 0) Box(Modifier.fillMaxWidth().height(d(1f)).background(cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFEDEEF2))))
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(d(44f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onPick,
                    )
                    .padding(horizontal = d(16f)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontFamily = regular, fontSize = (16f * scale).sp, modifier = Modifier.weight(1f))
                val menuIconInk = cn.com.qlutch.app.ui.qlutchInk(ink)
                Canvas(Modifier.size(d(24f))) { drawPhosphor(icon, menuIconInk) }
            }
        }
    }
}

@Composable
private fun rememberTargetBadge(context: android.content.Context): androidx.compose.ui.graphics.ImageBitmap? {
    return remember {
        runCatching {
            context.assets.open("practice/target-badge.png").use { stream ->
                android.graphics.BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
    }
}

/** 结果标（附件 6/7）：白色圆底，内勾/叉约为圆径的 0.36，笔画细。 */
@Composable
private fun OptionVerdictMark(correct: Boolean, size: androidx.compose.ui.unit.Dp) {
    val fg = if (correct) Color(0xFF10B981) else Color(0xFFEF4444)
    Box(Modifier.size(size).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface()), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size * 0.375f)) {
            val strokeW = size.toPx() * 0.06f
            if (correct) {
                val w = this.size.width
                val h = this.size.height
                val path = Path().apply {
                    moveTo(w * 0.12f, h * 0.52f)
                    lineTo(w * 0.40f, h * 0.78f)
                    lineTo(w * 0.88f, h * 0.22f)
                }
                drawPath(path, fg, style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
            } else {
                val w = this.size.width
                val h = this.size.height
                val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                drawLine(fg, Offset(w * 0.18f, h * 0.18f), Offset(w * 0.82f, h * 0.82f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(fg, Offset(w * 0.82f, h * 0.18f), Offset(w * 0.18f, h * 0.82f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
        }
    }
}
