package cn.com.qlutch.app.chat.course
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.Animatable
import android.graphics.drawable.AnimatedImageDrawable
import android.widget.ImageView
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import cn.com.qlutch.app.R
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import cn.com.qlutch.app.ui.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import cn.com.qlutch.app.ui.HeaderBackChevron
import cn.com.qlutch.app.ui.PackMoreDots
import cn.com.qlutch.app.ui.PACK_DOTS_DOT
import cn.com.qlutch.app.ui.PACK_DOTS_PITCH
import cn.com.qlutch.app.ui.PACK_DOTS_BOX

private val ThemeFallback = Color(0xFF6C5CE7)
private fun themeColor(state: CourseLogic.State): Color = runCatching {
    Color(android.graphics.Color.parseColor(state.accentColor.ifBlank { "#6C5CE7" }))
}.getOrDefault(ThemeFallback)
private val Theme get() = ThemeFallback
private val ContentBg: Color
    get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color(0xFFFFFFFE)
private val Ink = Color(0xFF0F172A)
private val Muted = Color(0xFF64748B)
private val Lavender = Color(0xFFF4F0FF)
private val WrongFill = Color(0xFFFCC4CD)
private val WrongText = Color(0xFFB23A52)
private val CorrectFill = Color(0xFFD8F8EF)
private val CorrectStroke = Color(0xFF00BFA6)
private val CorrectText = Color(0xFF007D68)
private val pageGrayLight = Color(0xFFF3F4F8)
private val PageGray: Color
    get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else pageGrayLight
private val CardLine = Color(0xFFE6E7E9)

internal object CoursePhosphorBold {
    const val ARROW_ARC_LEFT = "M236,184a12,12,0,0,1-24,0A84,84,0,0,0,68.6,124.6L53.11,140H88a12,12,0,0,1,0,24H24a12,12,0,0,1-12-12V88a12,12,0,0,1,24,0v35.16l15.66-15.55A108,108,0,0,1,236,184Z"
    const val ARROW_ARC_RIGHT = "M244,88v64a12,12,0,0,1-12,12H168a12,12,0,0,1,0-24h34.9l-15.48-15.37A84,84,0,0,0,44,184a12,12,0,0,1-24,0,108,108,0,0,1,184.37-76.37L220,123.16V88a12,12,0,0,1,24,0Z"
}

@Composable
internal fun CourseFlow(
    state: CourseLogic.State,
    scale: Float,
    onChange: (CourseLogic.State) -> Unit,
    onClose: () -> Unit,
    accessToken: String = "",
    packId: String = "",
    nodeId: String = "",
    fromChatEntry: Boolean = true,
    onDeleted: () -> Unit = onClose,
    onFinishedGoHome: () -> Unit = onClose,
) {
    var streakReminder by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<cn.com.qlutch.app.ui.StreakSnapshot?>(null) }
    androidx.compose.runtime.LaunchedEffect(state.courseFinished) {
        // courseFinished is set only after the last-screen Continue / 我明白了 tap.
        if (!state.courseFinished) return@LaunchedEffect
        val roundId = state.courseId
        val got = withContext(kotlinx.coroutines.Dispatchers.IO) {
            cn.com.qlutch.app.ui.StreakRemote.get(accessToken, roundId = roundId)
        }
        val snap = got?.snapshot
        if (cn.com.qlutch.app.ui.StreakCalendarLayout.shouldShowReminder(snap, roundId)) {
            streakReminder = snap
        } else {
            onFinishedGoHome()
        }
    }
    streakReminder?.let { snap ->
        cn.com.qlutch.app.ui.StreakReminderPage(
            streakCount = snap.streakCount,
            tier = snap.pendingUpgradeTier.ifBlank { snap.currentTier },
            weekDays = cn.com.qlutch.app.ui.StreakCalendarLayout.utcWeekDays(snap.days, snap.practiceDay),
            practiceDay = snap.practiceDay,
            onContinue = {
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                    cn.com.qlutch.app.ui.StreakRemote.ackUpgrade(accessToken, state.courseId)
                }
                onFinishedGoHome()
            },
            onShare = {},
        )
        return
    }

    LaunchedEffect(state.screen, packId, nodeId, accessToken) {
        when (state.screen) {
            CourseLogic.Screen.OutlineGenerating -> {
                if (accessToken.isNotBlank() && packId.isNotBlank() && state.content == null) {
                    // 上次失败后 loadError 非空，点被隐藏。聊天页再次进入并重新请求时先清掉，请求期间重新播放动效。
                    // loadError 不在 LaunchedEffect 的 key 里，清空不会取消或重发请求。
                    if (state.loadError.isNotBlank()) {
                        onChange(state.copy(loadError = ""))
                    }
                    val result = withContext(kotlinx.coroutines.Dispatchers.IO) {
                        CourseRemote.ensure(accessToken, packId, nodeId)
                    }
                    if (result.ok && result.content != null) {
                        onChange(
                            CourseLogic.bindContent(
                                state = state,
                                courseId = result.courseId,
                                nodeId = result.nodeId,
                                content = result.content!!,
                                accentColor = result.accentColor,
                                deletedOriginalIndexes = result.deletedStepIndexes,
                                learnedExplains = result.learnedExplains,
                                practicedQuestions = result.practicedQuestions,
                                answerResults = result.answerResults,
                                courseXp = result.courseXp,
                                combo = result.combo,
                                maxCombo = result.maxCombo,
                                yellowHearts = result.yellowHearts,
                                hintRemaining = result.hintRemaining,
                                hintInventory = result.hintInventory,
                                blocksByStep = result.blocksByStep,
                            )
                        )
                    } else {
                        onChange(CourseLogic.bindLoadError(state, result.message))
                        // 生成失败：用已有顶部胶囊提示，大纲页的标题和黑点不改，保留返回。
                        cn.com.qlutch.app.ui.showCapsule(cn.com.qlutch.app.chat.AiChatLogic.FAIL_GENERATE)
                        delay(1200)
                    }
                }
                // 没有登录或知识包时不展示样例大纲，停在大纲生成中，保留返回。
            }
            CourseLogic.Screen.CourseLoading -> { delay(700); onChange(CourseLogic.afterCourseLoaded(state)) }
            else -> Unit
        }
    }
    val purple = state.screen !in setOf(CourseLogic.Screen.OutlineGenerating, CourseLogic.Screen.OutlineDone, CourseLogic.Screen.CourseLoading)
    Box(Modifier.fillMaxSize().background(if (purple) themeColor(state) else PageGray)) {
        when (state.screen) {
            CourseLogic.Screen.OutlineGenerating, CourseLogic.Screen.OutlineDone ->
                OutlineScreen(
                    state = state,
                    scale = scale,
                    onClose = onClose,
                    onChange = onChange,
                    accessToken = accessToken,
                    packId = packId,
                    fromChatEntry = fromChatEntry,
                    onDeleted = onDeleted,
                    onStart = {},
                )
            else -> LessonScreen(state, scale, onClose, { onChange(it) }, accessToken, packId)
        }
        // 课程页在 Dialog 独立窗口里，Activity 的 TopToastHost 被挡住；这里放同一个已有 TopToastHost，胶囊才能显示在课程页上。
        cn.com.qlutch.app.ui.TopToastHost()
        cn.com.qlutch.app.shell.ShareFlowHost()
    }
}

@Composable
private fun OutlineScreen(
    state: CourseLogic.State,
    scale: Float,
    onClose: () -> Unit,
    onChange: (CourseLogic.State) -> Unit,
    accessToken: String,
    packId: String,
    @Suppress("UNUSED_PARAMETER") fromChatEntry: Boolean,
    onDeleted: () -> Unit,
    onStart: () -> Unit,
) {
    val d = { px: Float -> designDp(px, scale) }
    val scope = rememberCoroutineScope()
    var regenerating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var starting by remember { mutableStateOf(false) }
    val visible = CourseLogic.outlineVisibleSteps(state)
    val hidden = CourseLogic.remainingHiddenCount(state)
    val canStart = CourseLogic.canStartCourse(state) && !starting && !regenerating && !deleting
    Box(Modifier.fillMaxSize().background(if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color.White)) {
        if (state.screen == CourseLogic.Screen.OutlineGenerating) {
        // 生成中页面与 5bccd908 一致。
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = d(16f))) {
            val generating = state.screen == CourseLogic.Screen.OutlineGenerating
            Row(Modifier.fillMaxWidth().padding(vertical = d(8f)), verticalAlignment = Alignment.CenterVertically) {
                if (generating) {
                    CircleIconButton(onClick = onClose, scale = scale, diameter = 36f, iconSize = 18f, showEdge = false) {
                        HeaderBackChevron(Modifier.fillMaxSize(), scale = scale, box = 18f)
                    }
                } else {
                    CircleIconButton(onClick = onClose, scale = scale, diameter = 36f, iconSize = 18f) {
                        CircleIconMark(CircleIconKind.Close, Modifier.fillMaxSize())
                    }
                }
                Text(if (generating) "课程内容" else "课程", Modifier.weight(1f), color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = (17f * scale).sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                CircleIconButton(
                    onClick = {
                        if (!generating) onChange(state.copy(showMoreMenu = !state.showMoreMenu, showDeleteConfirm = false))
                    },
                    scale = scale,
                    diameter = 36f,
                    iconSize = 18f,
                    showEdge = false,
                ) {
                    PackMoreDots(
                        tint = cn.com.qlutch.app.ui.qlutchInk(Ink),
                        dot = d(PACK_DOTS_DOT),
                        pitch = d(PACK_DOTS_PITCH),
                        modifier = Modifier.size(d(PACK_DOTS_BOX)),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(state.courseTitle, color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = (26f * scale).sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f, fill = false))
                Spacer(Modifier.width(d(8f)))
                if (state.screen == CourseLogic.Screen.OutlineGenerating) {
                    // 生成中与 5bccd908 一致：标题旁铅笔空点按，不进入编辑。
                    CircleIconButton(onClick = {}, scale = scale, diameter = 28f, iconSize = 16f, showEdge = false, style = CircleIconStyle.Ghost) {
                        CircleIconMark(CircleIconKind.Edit, Modifier.fillMaxSize(), tint = cn.com.qlutch.app.ui.qlutchMuted(Muted))
                    }
                } else {
                    CircleIconButton(
                        onClick = {
                            if (state.editingOutline) onChange(state.copy(editingOutline = false))
                            else onChange(CourseLogic.toggleEditOutline(state))
                        },
                        scale = scale,
                        diameter = 28f,
                        iconSize = 16f,
                        showEdge = false,
                        style = CircleIconStyle.Ghost,
                    ) {
                        CircleIconMark(
                            if (state.editingOutline) CircleIconKind.Close else CircleIconKind.Edit,
                            Modifier.fillMaxSize(),
                            tint = cn.com.qlutch.app.ui.qlutchMuted(Muted),
                        )
                    }
                }
            }
            if (state.screen == CourseLogic.Screen.OutlineGenerating) {
                Spacer(Modifier.height(d(12f)))
                if (state.loadError.isBlank()) PublicMorphLoading(scale = scale) else Spacer(Modifier.size(d(16f)))
                Spacer(Modifier.weight(1f))
            }
        }
        } else {
        // 章节页（OutlineDone）：课程标题和铅笔放进滚动内容，向上滑进固定页头一带时按 Bridge 帧 02 变淡为 rgb(217,219,224)。
        val outlineScroll = rememberScrollState()
        val titleFade = (outlineScroll.value / (72f * scale * androidx.compose.ui.platform.LocalDensity.current.density)).coerceIn(0f, 1f)
        val titleColor = androidx.compose.ui.graphics.lerp(cn.com.qlutch.app.ui.qlutchInk(Ink), Color(0xFFD9DBE0), titleFade)
        Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Column(Modifier.fillMaxSize().padding(horizontal = d(16f))) {
                Column(
                    Modifier.weight(1f).verticalScroll(outlineScroll),
                    verticalArrangement = Arrangement.spacedBy(d(10f)),
                ) {
                    Spacer(Modifier.height(d(52f)))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(state.courseTitle, color = titleColor, fontSize = (26f * scale).sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f, fill = false))
                        Spacer(Modifier.width(d(8f)))
                        CircleIconButton(
                            onClick = {
                                if (state.editingOutline) onChange(state.copy(editingOutline = false))
                                else onChange(CourseLogic.toggleEditOutline(state))
                            },
                            scale = scale,
                            diameter = 28f,
                            iconSize = 16f,
                            showEdge = false,
                            style = CircleIconStyle.Ghost,
                        ) {
                            CircleIconMark(
                                if (state.editingOutline) CircleIconKind.Close else CircleIconKind.Edit,
                                Modifier.fillMaxSize(),
                                tint = cn.com.qlutch.app.ui.qlutchMuted(Muted),
                            )
                        }
                    }
                    Spacer(Modifier.height(d(6f)))
                    visible.forEach { step ->
                        val checked = step.originalIndex !in state.uncheckedOriginalIndexes
                        val borderColor = if (state.editingOutline) themeColor(state) else cn.com.qlutch.app.ui.qlutchBorder(CardLine)
                        val borderW = if (state.editingOutline) 2f else 1f
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(d(14f)))
                                .background(cn.com.qlutch.app.ui.qlutchSurface())
                                .border(d(borderW), borderColor, RoundedCornerShape(d(14f)))
                                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                                    if (state.editingOutline) {
                                        onChange(CourseLogic.toggleStepChecked(state, step.originalIndex))
                                    } else {
                                        onChange(CourseLogic.openStepFromOutline(state, step.originalIndex))
                                    }
                                }
                                .padding(horizontal = d(14f), vertical = d(14f)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("步骤 " + step.index, color = themeColor(state), fontSize = (13f * scale).sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(d(4f)))
                                Text(step.title, color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = (16f * scale).sp, fontWeight = FontWeight.SemiBold)
                            }
                            if (state.editingOutline) {
                                Box(
                                    Modifier
                                        .size(d(22f))
                                        .clip(RoundedCornerShape(d(6f)))
                                        .background(if (checked) themeColor(state) else cn.com.qlutch.app.ui.qlutchSurface())
                                        .border(d(1.5f), if (checked) themeColor(state) else cn.com.qlutch.app.ui.qlutchBorder(CardLine), RoundedCornerShape(d(6f))),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (checked) {
                                        Text("✓", color = Color.White, fontSize = (13f * scale).sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            } else {
                                val caretMuted = cn.com.qlutch.app.ui.qlutchMuted(Muted)
                                Canvas(Modifier.size(d(18f))) { drawPhosphor(PhosphorIcon.CaretRight, caretMuted) }
                            }
                        }
                    }
                    if (hidden > 0) {
                        ActionButton(
                            type = ActionButtonType.Secondary,
                            label = "还有 " + hidden + " 步",
                            onClick = { onChange(CourseLogic.expandOutline(state)) },
                            scale = scale,
                            widthPx = null,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height(d(8f)))
                    ActionButton(
                        type = ActionButtonType.Secondary,
                        label = "重新生成",
                        onClick = {
                            if (regenerating || accessToken.isBlank() || packId.isBlank() || state.courseId.isBlank()) return@ActionButton
                            regenerating = true
                            scope.launch {
                                val keepAccent = state.accentColor
                                onChange(state.copy(screen = CourseLogic.Screen.OutlineGenerating, loadError = "", content = null, outlineExpanded = false, editingOutline = false, showMoreMenu = false))
                                val result = withContext(Dispatchers.IO) {
                                    CourseRemote.regenerate(accessToken, packId, state.courseId)
                                }
                                regenerating = false
                                if (result.ok && result.content != null) {
                                    onChange(
                                        CourseLogic.bindContent(
                                            state = state.copy(screen = CourseLogic.Screen.OutlineGenerating, loadError = ""),
                                            courseId = result.courseId.ifBlank { state.courseId },
                                            nodeId = result.nodeId.ifBlank { state.nodeId },
                                            content = result.content!!,
                                            accentColor = keepAccent.ifBlank { result.accentColor },
                                            deletedOriginalIndexes = emptySet(),
                                            learnedExplains = emptySet(),
                                            practicedQuestions = emptySet(),
                                            answerResults = emptyMap(),
                                            courseXp = 0,
                                            combo = 0,
                                            maxCombo = 0,
                                            yellowHearts = result.yellowHearts,
                                            hintRemaining = result.hintRemaining,
                                            hintInventory = result.hintInventory,
                                            blocksByStep = result.blocksByStep,
                                        ),
                                    )
                                } else {
                                    onChange(CourseLogic.bindLoadError(state.copy(screen = CourseLogic.Screen.OutlineGenerating, content = null), result.message.ifBlank { "生成失败，请重试" }))
                                    cn.com.qlutch.app.ui.showCapsule(cn.com.qlutch.app.chat.AiChatLogic.FAIL_GENERATE)
                                }
                            }
                        },
                        scale = scale,
                        widthPx = null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                ActionButton(
                    type = ActionButtonType.Primary,
                    label = "开始课程",
                    onClick = {
                        if (!canStart) return@ActionButton
                        starting = true
                        scope.launch {
                            var next = state
                            if (state.editingOutline && state.uncheckedOriginalIndexes.isNotEmpty()) {
                                val committed = CourseLogic.commitOutlineDeletes(state)
                                val saved = withContext(Dispatchers.IO) {
                                    CourseRemote.saveDeletedSteps(accessToken, packId, state.courseId, committed.deletedOriginalIndexes)
                                }
                                if (!saved.ok) {
                                    starting = false
                                    cn.com.qlutch.app.ui.showCapsule("保存失败，请稍后再试")
                                    return@launch
                                }
                                next = committed
                                onChange(next)
                            } else if (state.editingOutline) {
                                next = state.copy(editingOutline = false)
                            }
                            starting = false
                            onChange(CourseLogic.startCourse(next))
                        }
                    },
                    scale = scale,
                    widthPx = null,
                    enabled = canStart,
                    modifier = Modifier.fillMaxWidth().padding(vertical = d(12f)),
                )
            }
            Column(Modifier.fillMaxWidth().background(if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color.White).padding(horizontal = d(16f))) {
            Row(Modifier.fillMaxWidth().padding(vertical = d(8f)), verticalAlignment = Alignment.CenterVertically) {
                CircleIconButton(onClick = onClose, scale = scale, diameter = 36f, iconSize = 18f) {
                    CircleIconMark(CircleIconKind.Close, Modifier.fillMaxSize())
                }
                Text("课程", Modifier.weight(1f), color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = (17f * scale).sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                CircleIconButton(
                    onClick = {
                        onChange(state.copy(showMoreMenu = !state.showMoreMenu, showDeleteConfirm = false))
                    },
                    scale = scale,
                    diameter = 36f,
                    iconSize = 18f,
                    showEdge = false,
                ) {
                    PackMoreDots(
                        tint = cn.com.qlutch.app.ui.qlutchInk(Ink),
                        dot = designDp(PACK_DOTS_DOT, scale),
                        pitch = designDp(PACK_DOTS_PITCH, scale),
                        modifier = Modifier.size(designDp(PACK_DOTS_BOX, scale)),
                    )
                }
            }
            }
        }
        }
        if (state.showMoreMenu && state.screen != CourseLogic.Screen.OutlineGenerating) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0x66000000))
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                        onChange(state.copy(showMoreMenu = false))
                    },
            ) {
                Column(
                    Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = d(52f), end = d(16f))
                        .clip(RoundedCornerShape(d(14f)))
                        .background(cn.com.qlutch.app.ui.qlutchSurface())
                        .border(d(1f), cn.com.qlutch.app.ui.qlutchBorder(CardLine), RoundedCornerShape(d(14f)))
                        .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {},
                ) {
                    Row(
                        Modifier
                            .widthIn(min = d(160f))
                            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                                onChange(state.copy(showMoreMenu = false, showDeleteConfirm = true))
                            }
                            .padding(horizontal = d(16f), vertical = d(14f)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("删除会话", color = Color(0xFFE11D48), fontSize = (15f * scale).sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Canvas(Modifier.size(d(18f))) { drawPhosphor(PhosphorIcon.Trash, Color(0xFFE11D48)) }
                    }
                }
            }
        }
        if (state.showDeleteConfirm && state.screen != CourseLogic.Screen.OutlineGenerating) {
            Dialog(onDismissRequest = { onChange(state.copy(showDeleteConfirm = false)) }) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(d(20f)))
                        .background(cn.com.qlutch.app.ui.qlutchSurface())
                        .padding(d(20f)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("删除这个会话？课程内容会一起删除，删除后无法恢复。", color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = (15f * scale).sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(d(16f)))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(d(10f))) {
                        ActionButton(
                            type = ActionButtonType.Secondary,
                            label = "取消",
                            onClick = { onChange(state.copy(showDeleteConfirm = false)) },
                            scale = scale,
                            widthPx = null,
                            modifier = Modifier.weight(1f),
                        )
                        ActionButton(
                            type = ActionButtonType.Primary,
                            label = "删除",
                            onClick = {
                                if (deleting || accessToken.isBlank() || packId.isBlank() || state.courseId.isBlank()) return@ActionButton
                                deleting = true
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        CourseRemote.delete(accessToken, packId, state.courseId)
                                    }
                                    deleting = false
                                    if (result.ok) {
                                        onChange(state.copy(showDeleteConfirm = false, showMoreMenu = false))
                                        onDeleted()
                                    } else {
                                        onChange(state.copy(showDeleteConfirm = false))
                                        cn.com.qlutch.app.ui.showCapsule(result.message.ifBlank { "删除失败" })
                                    }
                                }
                            },
                            scale = scale,
                            widthPx = null,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
@Composable
private fun LessonScreen(state: CourseLogic.State, scale: Float, onClose: () -> Unit, onChange: (CourseLogic.State) -> Unit, accessToken: String, packId: String) {
    val d = { px: Float -> designDp(px, scale) }
    val context = LocalContext.current
    fun assetBmp(path: String) = runCatching { context.assets.open(path).use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull()
    val xpBmp = remember { assetBmp("practice/icons/xp-badge.png") }
    val keyBmp = remember { assetBmp("practice/icons/key.png") }
    val heartBmp = remember { assetBmp("practice/icons/red-heart.png") }
    val pendingAnswerKey = remember { mutableStateOf<String?>(null) }
    val hintBmp = remember { assetBmp("practice/icons/key.png") }
    val answerBmp = remember { assetBmp("practice/icons/answer.png") }
    val explainBmp = remember { assetBmp("practice/icons/explain.png") }
    LaunchedEffect(accessToken) {
        while (true) {
            val day = cn.com.qlutch.app.ui.RewardDayTextPending.pendingDay(context, accessToken)
            if (day.isNotEmpty()) {
                val ok = withContext(Dispatchers.IO) {
                    CourseRemote.confirmRewardDayTextShown(accessToken, day)
                }
                if (ok) cn.com.qlutch.app.ui.RewardDayTextPending.clear(context, accessToken, day)
            }
            delay(3000)
        }
    }
    if (state.screen == CourseLogic.Screen.CourseLoading) {
        Box(
            Modifier
                .fillMaxSize()
                .background(QlutchTone.page)
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            PublicReadingLoadingPage(loadingText = "加载中", onBack = onClose)
        }
        return
    }
    Box(Modifier.fillMaxSize()) {
        if (CourseLogic.isConversation(state.screen)) {
            ConversationScreen(state, scale, onClose, onChange, accessToken, packId)
        } else if (state.screen == CourseLogic.Screen.StepExplain) {
            // 讲解页：奖励胶囊随内容滚动。滚到固定页头下用知识包详情首页渐变；真正滑到底才出追问按钮并隐藏奖励。
            val explainScroll = rememberScrollState()
            // 真正滑到底：内容可以滚动，并且滚动位置停在底部。不满一屏保持首屏。
            val explainRawAtBottom = explainScroll.maxValue > 0 && explainScroll.maxValue - explainScroll.value <= 1f
            var explainAtBottom by remember(state.stepIndex) { mutableStateOf(false) }
            val explainScrollInProgress = explainScroll.isScrollInProgress
            LaunchedEffect(explainRawAtBottom, explainScrollInProgress) {
                if (explainRawAtBottom) {
                    explainAtBottom = true
                } else if (explainScrollInProgress) {
                    explainAtBottom = false
                }
            }
            // 内容一旦滚离顶部，页头用知识包详情首页那种 #F9FAFC 到透明的渐变。
            val explainUnderHeader = explainScroll.value > 0
            val explainChipsShown = explainAtBottom
            // 输入框只由消息按钮或底部「提个问题」打开，不跟滑到底绑定。
            var explainAskOpen by remember(state.stepIndex) { mutableStateOf(false) }
            val explainAskScope = rememberCoroutineScope()
            val explainKeyboard = LocalSoftwareKeyboardController.current
            val explainFocus = LocalFocusManager.current
            val askFocus = remember { FocusRequester() }
            fun closeExplainAsk() {
                explainKeyboard?.hide()
                explainFocus.clearFocus()
                explainAskOpen = false
                onChange(state.copy(askDraft = ""))
            }
            fun openExplainAsk() {
                explainAskOpen = true
            }
            fun sendExplainAsk() {
                val q = state.askDraft.trim()
                if (q.isEmpty()) return
                explainKeyboard?.hide()
                if (accessToken.isBlank() || packId.isBlank() || state.courseId.isBlank()) {
                    onChange(CourseLogic.bindAskReply(state, q, "", emptyList()).copy(askReplied = false))
                    return
                }
                explainAskScope.launch {
                    val result = withContext(Dispatchers.IO) {
                        CourseRemote.ask(accessToken, packId, state.courseId, state.stepIndex, q)
                    }
                    if (result.ok) {
                        onChange(CourseLogic.bindAskReply(state, q, result.lead, result.bullets))
                    } else {
                        onChange(CourseLogic.bindAskReply(state, q, "暂时没法回答，请稍后再试。", emptyList()))
                    }
                }
            }
            val density = androidx.compose.ui.platform.LocalDensity.current
            var topBarPx by remember { mutableStateOf(0) }
            val topBarDp = with(density) { topBarPx.toDp() }
            val pageHeaderBg = Color(0xFFF9FAFC)
            Box(Modifier.fillMaxSize().background(themeColor(state))) {
                Column(Modifier.fillMaxSize()) {
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                        val viewport = maxHeight
                        Column(Modifier.fillMaxSize().verticalScroll(explainScroll)) {
                            Spacer(Modifier.height(topBarDp))
                            if (!explainAtBottom) {
                                CourseStatsCapsule(
                                    state.keys,
                                    state.hearts,
                                    state.xp,
                                    CourseLogic.progressFraction(state),
                                    xpBmp,
                                    keyBmp,
                                    heartBmp,
                                    scale,
                                    Modifier.padding(horizontal = d(16f), vertical = d(12f)),
                                )
                            } else {
                                Spacer(Modifier.height(d(12f)))
                            }
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = (viewport - topBarDp).coerceAtLeast(0.dp))
                                    .clip(RoundedCornerShape(topStart = d(22f), topEnd = d(22f)))
                                    .background(ContentBg),
                            ) {
                                StepExplainBody(
                                    state, scale, onChange,
                                    showAskChips = explainChipsShown,
                                    onOpenAsk = { openExplainAsk() },
                                )
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth().background(ContentBg)) {
                        if (explainAskOpen) {
                            LaunchedEffect(Unit) { runCatching { askFocus.requestFocus() } }
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .imePadding()
                                    .padding(horizontal = d(16f), vertical = d(12f)),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(d(8f)),
                            ) {
                                BasicTextField(
                                    value = state.askDraft,
                                    onValueChange = { onChange(state.copy(askDraft = it)) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .focusRequester(askFocus)
                                        .clip(RoundedCornerShape(d(27f)))
                                        .background(cn.com.qlutch.app.ui.qlutchSurface())
                                        .border(d(1.5f), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE4E8F5)), RoundedCornerShape(d(27f)))
                                        .padding(horizontal = d(20f), vertical = d(14f)),
                                    textStyle = TextStyle(color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = (14f * scale).sp),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(onSend = { sendExplainAsk() }),
                                    decorationBox = { inner ->
                                        if (state.askDraft.isEmpty()) Text("提个问题…", color = cn.com.qlutch.app.ui.qlutchMuted(Muted), fontSize = (14f * scale).sp)
                                        inner()
                                    },
                                )
                                CircleIconButton(onClick = { closeExplainAsk() }, scale = scale, diameter = 46f, iconSize = 22f) {
                                    CircleIconMark(CircleIconKind.Close, Modifier.fillMaxSize())
                                }
                            }
                        } else {
                            CourseBottomBar(
                                state, scale, onChange, accessToken, packId,
                                onExplainAskOpen = { openExplainAsk() },
                            )
                        }
                    }
                }
                if (explainUnderHeader) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(d(118f))
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(pageHeaderBg, pageHeaderBg.copy(alpha = 0f)),
                                ),
                            ),
                    )
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .onSizeChanged { topBarPx = it.height }
                        .statusBarsPadding(),
                ) {
                    CourseTopBar(
                        CourseLogic.displayStep(state),
                        scale,
                        onClose,
                        onStepClick = { onChange(state.copy(showStepPicker = true)) },
                        onShare = {
                            cn.com.qlutch.app.shell.ShareFlowCenter.openPackShare(
                            cn.com.qlutch.app.shell.SharePackRequest(title = state.courseTitle, sheets = "", packId = packId),
                        )
                    },
                        scrolledUnder = explainUnderHeader,
                    )
                }
            }
        } else {
            // 练习题卡：奖励胶囊在主题色区域、白色内容区上方。
            Column(Modifier.fillMaxSize().background(themeColor(state)).statusBarsPadding()) {
                CourseTopBar(
                    CourseLogic.displayStep(state),
                    scale,
                    onClose,
                    onStepClick = { onChange(state.copy(showStepPicker = true)) },
                    onShare = {
                        cn.com.qlutch.app.shell.ShareFlowCenter.openPackShare(
                            cn.com.qlutch.app.shell.SharePackRequest(title = state.courseTitle, sheets = "", packId = packId),
                        )
                    },
                )
                CourseStatsCapsule(
                    state.keys,
                    state.hearts,
                    state.xp,
                    CourseLogic.progressFraction(state),
                    xpBmp,
                    keyBmp,
                    heartBmp,
                    scale,
                    Modifier.padding(horizontal = d(16f), vertical = d(12f)),
                )
                Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(topStart = d(22f), topEnd = d(22f))).background(ContentBg)) {
                    QuizBody(state, scale, hintBmp, answerBmp, explainBmp, accessToken, packId, onChange, pendingAnswerKey)
                }
                Box(Modifier.fillMaxWidth().background(ContentBg)) {
                    CourseBottomBar(state, scale, onChange, accessToken, packId)
                }
            }
        }
        if (state.showStepPicker) {
            CourseStepPickerSheet(state, scale, onChange)
        }
        if (state.screen == CourseLogic.Screen.QuizCorrectReward) {
            if (state.rewardAwaitingSettlement) {
                // 结算成功前不出小鸡或小蓝鲸，也不提前关掉答对奖励屏。
            } else if (!state.rewardSettlementReady) {
                LaunchedEffect(state.rewardAwaitingSettlement, state.rewardSettlementReady) {
                    delay(600)
                    onChange(CourseLogic.dismissReward(state))
                }
            } else {
                val practiceDay = state.rewardPracticeDay
                val dayTextAlreadyShown = state.rewardStreakDayTextShown ||
                    cn.com.qlutch.app.ui.RewardDayTextPending.has(context, accessToken, practiceDay)
                val spec = cn.com.qlutch.app.ui.PublicRewardCardFactory.fromPracticeSignals(
                    combo = state.rewardCombo,
                    yellowDropped = state.rewardYellowDropped,
                    checkIn = state.rewardShowCheckIn,
                    eggDropped = state.rewardShowEgg,
                    xpDelta = state.lastXpGain,
                    coinsDelta = state.lastCoinsGain,
                    streakDayCount = state.rewardStreakDayCount,
                    dayTextAlreadyShown = dayTextAlreadyShown,
                )
                if (spec != null) {
                    val isCheckInCard = !state.rewardShowEgg &&
                        !cn.com.qlutch.app.ui.PublicRewardCardFactory.comboBreakpoint(state.rewardCombo)
                    if (isCheckInCard && practiceDay.isNotEmpty()) {
                        if (!dayTextAlreadyShown) {
                            cn.com.qlutch.app.ui.RewardDayTextPending.save(context, accessToken, practiceDay)
                        }
                        LaunchedEffect(practiceDay, accessToken, state.rewardCombo, state.rewardShowEgg) {
                            val ok = withContext(Dispatchers.IO) {
                                CourseRemote.confirmRewardDayTextShown(accessToken, practiceDay)
                            }
                            if (ok) cn.com.qlutch.app.ui.RewardDayTextPending.clear(context, accessToken, practiceDay)
                        }
                    }
                    cn.com.qlutch.app.ui.PublicRewardCardOverlay(
                        spec = spec,
                        reduceMotion = false,
                        onFinished = { onChange(CourseLogic.dismissReward(state)) },
                    )
                } else {
                    LaunchedEffect(Unit) {
                        delay(600)
                        onChange(CourseLogic.dismissReward(state))
                    }
                }
            }
        }
        if (state.focusExhausted) {
            cn.com.qlutch.app.home.CourseFocusSheet(
                reduceMotion = false,
                onClose = { onChange(state.copy(focusExhausted = false)) },
                onSkip = { onChange(state.copy(focusExhausted = false)) },
                onVip = { onChange(state.copy(focusExhausted = false)) },
            )
        }
    }
}


@Composable
private fun CourseTopBar(stepIndex: Int, scale: Float, onClose: () -> Unit, onStepClick: () -> Unit = {}, onShare: () -> Unit = {}, scrolledUnder: Boolean = false) {
    val d = { px: Float -> designDp(px, scale) }
    Row(Modifier.fillMaxWidth().padding(horizontal = d(12f), vertical = d(8f)), verticalAlignment = Alignment.CenterVertically) {
        CircleIconButton(onClick = onClose, scale = scale, diameter = 36f, iconSize = 18f) { CircleIconMark(CircleIconKind.Close, Modifier.fillMaxSize()) }
        Spacer(Modifier.weight(1f))
        Row(
            Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(if (scrolledUnder) Color(0xFFF1F2F5) else cn.com.qlutch.app.ui.qlutchSurface())
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = onStepClick)
                .padding(horizontal = d(12f), vertical = d(8f)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(d(6f)),
        ) {
            val stepTint = if (scrolledUnder) Ink else cn.com.qlutch.app.ui.qlutchInk(Ink)
            Box(Modifier.size(d(16f))) { CourseFilledIcon(CourseFramePaths.ROUTE, stepTint) }
            Text("步骤 " + stepIndex, color = stepTint, fontSize = (14f * scale).sp, fontWeight = FontWeight.SemiBold)
            Canvas(Modifier.size(d(14f))) { drawPhosphor(PhosphorIcon.CaretDown, stepTint) }
        }
        Spacer(Modifier.weight(1f))
        CircleIconButton(onClick = onShare, scale = scale, diameter = 36f, iconSize = 18f) { CircleIconMark(CircleIconKind.Share, Modifier.fillMaxSize()) }
    }
}
@Composable
private fun LightTopBar(stepIndex: Int, scale: Float, onClose: () -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    Row(Modifier.fillMaxWidth().padding(horizontal = d(12f), vertical = d(4f)), verticalAlignment = Alignment.CenterVertically) {
        CircleIconButton(onClick = onClose, scale = scale, diameter = 36f, iconSize = 18f) { CircleIconMark(CircleIconKind.Close, Modifier.fillMaxSize()) }
        Spacer(Modifier.weight(1f))
        Row(Modifier.clip(RoundedCornerShape(999.dp)).background(cn.com.qlutch.app.ui.qlutchSurface()).border(d(1f), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE4E8F5)), RoundedCornerShape(999.dp)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = {}).padding(horizontal = d(12f), vertical = d(8f)), verticalAlignment = Alignment.CenterVertically) {
            CourseStrokeIcon(CourseFramePaths.STACK, Color(0xFF5B6185), 14f, 14f, scale)
            Spacer(Modifier.width(d(6f)))
            Text("第 " + stepIndex + " 步", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF20244A)), fontSize = (13f * scale).sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(d(6f)))
            Canvas(Modifier.size(d(12f))) { drawPhosphor(PhosphorIcon.CaretDown, Color(0xFF5B6185)) }
        }
        Spacer(Modifier.weight(1f))
        CircleIconButton(onClick = {}, scale = scale, diameter = 36f, iconSize = 18f) { CircleIconMark(CircleIconKind.Share, Modifier.fillMaxSize()) }
    }
}

@Composable
private fun CourseStatsCapsule(
    keys: Int,
    hearts: Int,
    xp: Int,
    progress: Float,
    xpBmp: androidx.compose.ui.graphics.ImageBitmap?,
    keyBmp: androidx.compose.ui.graphics.ImageBitmap?,
    heartBmp: androidx.compose.ui.graphics.ImageBitmap?,
    scale: Float,
    modifier: Modifier = Modifier,
) {
    val d = { px: Float -> designDp(px, scale) }
    val frac = progress.coerceIn(0f, 1f)
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(d(18f)))
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .border(d(1f), cn.com.qlutch.app.ui.qlutchBorder(CardLine), RoundedCornerShape(d(18f)))
            .padding(horizontal = d(12f), vertical = d(10f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(10f)),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(4f))) {
            if (keyBmp != null) Image(keyBmp, null, Modifier.size(d(18f)))
            Text(keys.toString(), color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = (13f * scale).sp, fontWeight = FontWeight.SemiBold)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(4f))) {
            if (heartBmp != null) Image(heartBmp, null, Modifier.size(d(18f)))
            Text(hearts.toString(), color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = (13f * scale).sp, fontWeight = FontWeight.SemiBold)
        }
        Box(Modifier.weight(1f).height(d(6f)).clip(RoundedCornerShape(d(3f))).background(Color(0xFFE4E8F5))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(frac).clip(RoundedCornerShape(d(3f))).background(Color(0xFF6C5CE7)))
        }
        if (xpBmp != null) Image(xpBmp, null, Modifier.size(d(18f)))
        Text(
            CourseLogic.xpLabel(xp),
            color = if (xp > 0) Color(0xFF059669) else cn.com.qlutch.app.ui.qlutchMuted(Muted),
            fontSize = (13f * scale).sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
@Composable
private fun StepExplainBody(state: CourseLogic.State, scale: Float, onChange: (CourseLogic.State) -> Unit, showAskChips: Boolean = false, onOpenAsk: () -> Unit = {}) {
    val d = { px: Float -> designDp(px, scale) }
    val blocks = state.blocksByStep[state.stepIndex].orEmpty()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(d(12f))) {
        CourseExplainContent(
            stepTitle = CourseLogic.currentStep(state)?.title.orEmpty(),
            blocks = blocks,
            legacyLead = CourseLogic.stageLead(state),
            legacyListTitle = CourseLogic.stageListTitleFor(state),
            legacyItems = CourseLogic.stageItemsFor(state),
            legacyClosing = CourseLogic.stageClosingFor(state),
            scale = scale,
        )
        if (showAskChips) {
            Spacer(Modifier.height(d(8f)))
            Row(Modifier.fillMaxWidth().padding(horizontal = d(16f)), horizontalArrangement = Arrangement.spacedBy(d(8f))) {
                ConversationChip("讲得简单一点", scale) { onChange(CourseLogic.applyStepFollowup(state, moreDetails = false)) }
                ConversationChip("提个问题", scale) { onOpenAsk() }
                ConversationChip("更多细节", scale) { onChange(CourseLogic.applyStepFollowup(state, moreDetails = true)) }
            }
        }
        Spacer(Modifier.height(d(80f)))
    }
}


@Composable
private fun ConversationChip(label: String, scale: Float, onClick: (() -> Unit)? = null) {
    val d = { px: Float -> designDp(px, scale) }
    var m = Modifier.clip(RoundedCornerShape(999.dp)).background(cn.com.qlutch.app.ui.qlutchSurface()).border(d(1f), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE4E8F5)), RoundedCornerShape(999.dp))
    if (onClick != null) m = m.clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = onClick)
    val iconColor = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF5B6185))
    Row(m.padding(horizontal = d(12f), vertical = d(8f)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(5f))) {
        when (label) {
            "更多细节" -> CourseStrokeIcon(CourseFramePaths.LINES, iconColor, 14f, 14f, scale)
            "讲解" -> CourseStrokeIcon(CourseFramePaths.BUBBLE_SQUARE, cn.com.qlutch.app.ui.qlutchInk(Color(0xFF20244A)), 14f, 14f, scale)
            "提问" -> CourseStrokeIcon(CourseFramePaths.BUBBLE_SQUARE, iconColor, 14f, 14f, scale)
        }
        Text(label, color = iconColor, fontSize = (13f * scale).sp, fontWeight = FontWeight.Medium)
    }
}

/** deliver-v9 帧 10 / 15 的 Qlutch AI 讲解块。 */
@Composable
private fun AiExplainBlock(text: String, scale: Float) {
    val d = { px: Float -> designDp(px, scale) }
    val avatar = painterResource(R.drawable.ai_chat_avatar)
    Column(Modifier.fillMaxWidth().padding(top = d(2f))) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(8f))) {
            Image(avatar, null, Modifier.size(d(24f)).clip(CircleShape), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            Text("Qlutch AI", color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = (14f * scale).sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            CourseCopyIcon(scale)
        }
        Spacer(Modifier.height(d(8f)))
        val checkId = "course-check"
        Text(
            buildAnnotatedString { append(text); append(" "); appendInlineContent(checkId, "✓") },
            color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = (14f * scale).sp, lineHeight = (22f * scale).sp,
            inlineContent = mapOf(checkId to InlineTextContent(Placeholder((14f * scale).sp, (14f * scale).sp, PlaceholderVerticalAlign.TextCenter)) {
                CourseStrokeIcon(CourseFramePaths.CHECK, Color(0xFF00BFA6), 14f, 18f, scale)
            }),
        )
    }
}

/** deliver-v9 帧 11 / 12：浅色顶栏下的追问会话。 */
@Composable
private fun ConversationScreen(state: CourseLogic.State, scale: Float, onClose: () -> Unit, onChange: (CourseLogic.State) -> Unit, accessToken: String, packId: String) {
    val d = { px: Float -> designDp(px, scale) }
    val input = state.screen == CourseLogic.Screen.AskInput
    val focus = remember { FocusRequester() }
    val context = LocalContext.current
    fun assetBmp(path: String) = runCatching { context.assets.open(path).use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull()
    val xpBmp = remember { assetBmp("practice/icons/xp-badge.png") }
    val keyBmp = remember { assetBmp("practice/icons/key.png") }
    val heartBmp = remember { assetBmp("practice/icons/red-heart.png") }
    Column(Modifier.fillMaxSize().background(themeColor(state)).statusBarsPadding().then(if (input) Modifier.imePadding() else Modifier)) {
        CourseTopBar(
            CourseLogic.displayStep(state),
            scale,
            onClose,
            onStepClick = { onChange(state.copy(showStepPicker = true)) },
            onShare = {
                cn.com.qlutch.app.shell.ShareFlowCenter.openPackShare(
                    cn.com.qlutch.app.shell.SharePackRequest(title = state.courseTitle, sheets = "", packId = packId),
                )
            },
        )
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = d(22f), topEnd = d(22f)))
                .background(ContentBg),
        ) {
        CourseStatsCapsule(
            state.keys,
            state.hearts,
            state.xp,
            CourseLogic.progressFraction(state),
            xpBmp,
            keyBmp,
            heartBmp,
            scale,
            Modifier.padding(horizontal = d(16f), vertical = d(12f)),
        )
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = d(16f), end = d(16f), top = d(10f)), verticalArrangement = Arrangement.spacedBy(d(12f))) {
            Text(CourseLogic.conversationIntro, color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = (14f * scale).sp, lineHeight = (22f * scale).sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    if (state.askUser.isBlank()) CourseLogic.conversationUser else state.askUser, color = Ink, fontSize = (14f * scale).sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.widthIn(max = d(280f)).clip(RoundedCornerShape(topStart = d(16f), topEnd = d(16f), bottomEnd = d(4f), bottomStart = d(16f))).background(Color(0xFFEFEBFF)).padding(horizontal = d(14f), vertical = d(10f)),
                )
            }
            Column(Modifier.fillMaxWidth().padding(top = d(2f))) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(8f))) {
                    Image(painterResource(R.drawable.ai_chat_avatar), null, Modifier.size(d(24f)).clip(CircleShape), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                    Text("Qlutch AI", color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = (14f * scale).sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    CourseCopyIcon(scale)
                }
                Spacer(Modifier.height(d(8f)))
                Text(if (state.askReplied) state.askLead else CourseLogic.conversationReplyLead, color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = (14f * scale).sp, lineHeight = (22f * scale).sp)
                Spacer(Modifier.height(d(14f)))
                val bullets = if (state.askReplied) state.askBullets else CourseLogic.conversationBullets
                bullets.forEach { (lead, rest) ->
                    Row(Modifier.padding(start = d(6f))) {
                        Text("•  ", color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = (14f * scale).sp, lineHeight = (22f * scale).sp)
                        Text(buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(lead) }; append(rest) }, color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = (14f * scale).sp, lineHeight = (22f * scale).sp)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(d(8f))) {
                ConversationChip("讲得简单一点", scale) { onChange(CourseLogic.applyStepFollowup(state, moreDetails = false)) }
                ConversationChip("提个问题", scale) { onChange(CourseLogic.openAskInput(state)) }
                ConversationChip("更多细节", scale) { onChange(CourseLogic.applyStepFollowup(state, moreDetails = true)) }
            }
            Spacer(Modifier.height(d(12f)))
        }
        val scope = rememberCoroutineScope()
        fun sendAsk() {
            val q = state.askDraft.trim()
            if (q.isEmpty()) return
            if (accessToken.isBlank() || packId.isBlank() || state.courseId.isBlank()) {
                onChange(CourseLogic.bindAskReply(state, q, "", emptyList()).copy(askReplied = false))
                return
            }
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    CourseRemote.ask(accessToken, packId, state.courseId, state.stepIndex, q)
                }
                if (result.ok) {
                    onChange(CourseLogic.bindAskReply(state, q, result.lead, result.bullets))
                } else {
                    onChange(CourseLogic.bindAskReply(state, q, "暂时没法回答，请稍后再试。", emptyList()))
                }
            }
        }
        if (input) {
            LaunchedEffect(Unit) { focus.requestFocus() }
            Row(Modifier.fillMaxWidth().padding(start = d(12f), end = d(12f), top = d(8f), bottom = d(8f)).navigationBarsPadding(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(8f))) {
                Box(Modifier.weight(1f).clip(RoundedCornerShape(d(22f))).background(cn.com.qlutch.app.ui.qlutchSurface()).border(d(1f), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE4E8F5)), RoundedCornerShape(d(22f))).padding(horizontal = d(14f), vertical = d(10f))) {
                    BasicTextField(
                        value = state.askDraft,
                        onValueChange = { onChange(state.copy(askDraft = it)) },
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                        textStyle = TextStyle(color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = (14f * scale).sp),
                        singleLine = true,
                        decorationBox = { inner ->
                            if (state.askDraft.isEmpty()) Text(CourseLogic.askPlaceholder, color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF9298BC)), fontSize = (14f * scale).sp)
                            inner()
                        },
                    )
                }
                CircleIconButton(onClick = { if (state.askDraft.isBlank()) onChange(CourseLogic.closeAskInput(state)) else sendAsk() }, scale = scale, diameter = 36f, iconSize = 16f) { CircleIconMark(CircleIconKind.Close, Modifier.fillMaxSize(), tint = cn.com.qlutch.app.ui.qlutchMuted(Muted)) }
            }
        } else {
            CourseBottomBar(state, scale, onChange, accessToken, packId)
        }
    }
}
}

@Composable
private fun QuizBody(
    state: CourseLogic.State,
    scale: Float,
    hintBmp: androidx.compose.ui.graphics.ImageBitmap?,
    answerBmp: androidx.compose.ui.graphics.ImageBitmap?,
    explainBmp: androidx.compose.ui.graphics.ImageBitmap?,
    accessToken: String,
    packId: String,
    onChange: (CourseLogic.State) -> Unit,
    pendingAnswerKey: androidx.compose.runtime.MutableState<String?>,
) {
    val d = { px: Float -> designDp(px, scale) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestState = rememberUpdatedState(state)
    val latestOnChange = rememberUpdatedState(onChange)
    val mock = CourseLogic.currentQuestion(state)
    val isTrueFalse = mock.cardType == "true_false"
    val multi = mock.cardType == "multiple_choice"
    val key = CourseLogicExt.questionKey(state.stepIndex, state.questionIndex)
    val multiSelected = state.answerResults[key]?.selectedId
        ?.split(",")
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?.toSet()
        .orEmpty()
    val visibleChoices = mock.choices.filter { it.id !in state.eliminatedOptionIds }
    val userChose = state.selectedChoiceId != null || multiSelected.isNotEmpty() || state.wrongChoiceIds.isNotEmpty()
    val trueFalseCenter = isTrueFalse && (state.screen == CourseLogic.Screen.ShowAnswer || !userChose)
    val options = visibleChoices.mapIndexed { index, choice ->
        val wrong = choice.id in state.wrongChoiceIds
        val multiPickedCorrect = multi && choice.id in multiSelected && choice.correct
        val correctHighlight = (choice.correct && state.screen in setOf(
            CourseLogic.Screen.QuizCorrectReward,
            CourseLogic.Screen.QuizExplained,
            CourseLogic.Screen.ShowAnswer,
            CourseLogic.Screen.ExplainWhy,
        )) || multiPickedCorrect
        val selected = if (multi) {
            choice.id in multiSelected || choice.id == state.selectedChoiceId
        } else {
            choice.id == state.selectedChoiceId && state.screen != CourseLogic.Screen.QuizWrong
        }
        val bg = when {
            wrong -> cn.com.qlutch.app.ui.PublicQuestionTone.wrongBg
            correctHighlight || (selected && state.screen == CourseLogic.Screen.QuizCorrectReward) -> cn.com.qlutch.app.ui.PublicQuestionTone.correctBg
            selected -> cn.com.qlutch.app.ui.PublicQuestionTone.brandSoft
            else -> cn.com.qlutch.app.ui.PublicQuestionTone.optionBg
        }
        val textColor = when {
            wrong -> cn.com.qlutch.app.ui.PublicQuestionTone.wrong
            correctHighlight -> cn.com.qlutch.app.ui.PublicQuestionTone.correct
            isTrueFalse -> cn.com.qlutch.app.ui.PublicQuestionTone.trueFalseInk
            else -> cn.com.qlutch.app.ui.PublicQuestionTone.ink
        }
        val clickable = state.screen in setOf(CourseLogic.Screen.Quiz, CourseLogic.Screen.Hint, CourseLogic.Screen.QuizWrong) && !wrong && !(multi && choice.id in multiSelected)
        cn.com.qlutch.app.ui.PublicQuestionOptionUi(
            id = choice.id,
            text = choice.text,
            letter = if (isTrueFalse) null else ('A' + index),
            background = bg,
            contentColor = textColor,
            enabled = clickable,
            showCorrectMark = correctHighlight,
            showWrongMark = wrong,
            isTrueFalse = isTrueFalse,
            trueFalseCenter = trueFalseCenter,
            trueFalseIsTrue = choice.text == "正确" || choice.id == "opt_right",
        )
    }
    val tools = if (CourseLogic.showsQuizTools(state.screen)) {
        listOf(
            cn.com.qlutch.app.ui.PublicQuestionToolUi(
                id = "hint",
                label = "提示",
                icon = hintBmp,
                active = state.screen == CourseLogic.Screen.Hint,
                muted = state.screen == CourseLogic.Screen.QuizWrong,
                enabled = state.screen != CourseLogic.Screen.QuizWrong,
            ),
            cn.com.qlutch.app.ui.PublicQuestionToolUi(
                id = "answer",
                label = "显示答案",
                icon = answerBmp,
                active = state.screen == CourseLogic.Screen.ShowAnswer,
            ),
            cn.com.qlutch.app.ui.PublicQuestionToolUi(
                id = "explain",
                label = "讲解",
                icon = explainBmp,
                active = state.screen == CourseLogic.Screen.ExplainWhy,
            ),
        )
    } else {
        emptyList()
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = d(16f), end = d(16f), top = d(24f)), verticalArrangement = Arrangement.spacedBy(d(12f))) {
        cn.com.qlutch.app.ui.PublicQuestionCardBody(
            stem = mock.question,
            options = options,
            tools = tools,
            scale = scale,
            toolsLayout = cn.com.qlutch.app.ui.PublicQuestionToolsLayout.SingleRow,
            typeBadge = CourseLogic.typeLabel(mock.cardType),
            typeBadgeColor = themeColor(state),
            onOptionClick = { choiceId ->
                val choice = mock.choices.firstOrNull { it.id == choiceId }
                if (choice != null) {
                    val answerKey = "step:" + state.stepIndex + ":q:" + state.questionIndex
                    if (pendingAnswerKey.value == answerKey) {
                        return@PublicQuestionCardBody
                    }
                    if (accessToken.isBlank() || packId.isBlank() || state.courseId.isBlank()) {
                        val next = CourseLogic.selectChoice(state, choice.id)
                        if (next != state) {
                            if (next.screen == CourseLogic.Screen.QuizCorrectReward) {
                                cn.com.qlutch.app.home.PracticeSound.play(context, "correct")
                            } else if (next.screen == CourseLogic.Screen.QuizWrong) {
                                cn.com.qlutch.app.home.PracticeSound.play(context, "wrong")
                                cn.com.qlutch.app.home.PracticeSound.vibrateWrong(context)
                            }
                        }
                        onChange(next.copy(rewardAwaitingSettlement = false, rewardSettlementReady = false))
                    } else {
                        val shown = CourseLogic.applyLocalAnswerFeedback(state, choice.id)
                        if (shown == state) return@PublicQuestionCardBody
                        val localCorrect = shown.screen == CourseLogic.Screen.QuizCorrectReward
                        val multiPartial = CourseLogic.isMultiPartialCorrect(state, shown)
                        when {
                            multiPartial -> cn.com.qlutch.app.home.PracticeSound.play(context, "multi_partial")
                            localCorrect -> cn.com.qlutch.app.home.PracticeSound.play(context, "correct")
                            shown.screen == CourseLogic.Screen.QuizWrong -> {
                                cn.com.qlutch.app.home.PracticeSound.play(context, "wrong")
                                cn.com.qlutch.app.home.PracticeSound.vibrateWrong(context)
                            }
                        }
                        onChange(
                            if (shown.screen == CourseLogic.Screen.QuizCorrectReward) {
                                shown.copy(rewardAwaitingSettlement = true, rewardSettlementReady = false)
                            } else {
                                shown.copy(rewardAwaitingSettlement = false, rewardSettlementReady = false)
                            },
                        )
                        if (!CourseLogic.shouldSettleAnswer(shown)) return@PublicQuestionCardBody
                        val sentStep = state.stepIndex
                        val sentQuestion = state.questionIndex
                        val sentCourse = state.courseId
                        val sentChoice = choice.id
                        pendingAnswerKey.value = answerKey
                        scope.launch {
                            try {
                                val result = withContext(Dispatchers.IO) {
                                    CourseRemote.answer(accessToken, packId, sentCourse, sentStep, sentQuestion, sentChoice, false)
                                }
                                if (!result.ok) {
                                    cn.com.qlutch.app.ui.showCapsule(result.message.ifBlank { "答题失败" })
                                    val failed = latestState.value
                                    latestOnChange.value(
                                        failed.copy(rewardAwaitingSettlement = false, rewardSettlementReady = false),
                                    )
                                    return@launch
                                }
                                val latest = latestState.value
                                val stillOnQuestion = latest.stepIndex == sentStep && latest.questionIndex == sentQuestion &&
                                    latest.screen in setOf(
                                        CourseLogic.Screen.Quiz,
                                        CourseLogic.Screen.QuizWrong,
                                        CourseLogic.Screen.QuizCorrectReward,
                                        CourseLogic.Screen.QuizExplained,
                                        CourseLogic.Screen.Hint,
                                        CourseLogic.Screen.ShowAnswer,
                                        CourseLogic.Screen.ExplainWhy,
                                    )
                                if (stillOnQuestion && localCorrect && cn.com.qlutch.app.ui.PublicRewardCardFactory.comboBreakpoint(result.combo)) {
                                    cn.com.qlutch.app.home.PracticeSound.play(context, "combo")
                                }
                                latestOnChange.value(
                                    CourseLogic.applyAnswerSettlement(
                                        latest = latest,
                                        stepIndex = sentStep,
                                        questionIndex = sentQuestion,
                                        selectedId = sentChoice,
                                        correct = localCorrect,
                                        xpDelta = result.xpDelta,
                                        coinsDelta = result.coinsDelta,
                                        combo = result.combo,
                                        maxCombo = result.maxCombo,
                                        courseXp = result.courseXp,
                                        focusRemaining = result.focusRemaining,
                                        yellowHearts = result.yellowHeartCount,
                                        hintRemaining = result.hintRemaining,
                                        hintInventory = result.hintInventory,
                                        checkIn = result.checkIn,
                                        eggDropped = result.eggDropped,
                                        focusExhausted = result.focusExhausted,
                                        yellowDropped = result.yellowDropped,
                                        streakDayCount = result.streakDayCount,
                                        practiceDay = result.practiceDay,
                                        streakDayTextShown = result.streakDayTextShown,
                                    ),
                                )
                            } finally {
                                if (pendingAnswerKey.value == answerKey) pendingAnswerKey.value = null
                            }
                        }
                    }
                }
            },
            onToolClick = { toolId ->
                when (toolId) {
                    "hint" -> {
                        if (accessToken.isBlank() || packId.isBlank() || state.courseId.isBlank()) {
                            onChange(CourseLogic.openHint(state))
                        } else {
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    CourseRemote.hint(accessToken, packId, state.courseId, state.stepIndex, state.questionIndex)
                                }
                                if (!result.ok) {
                                    cn.com.qlutch.app.ui.showCapsule(result.message.ifBlank { "提示失败" })
                                    return@launch
                                }
                                cn.com.qlutch.app.home.PracticeSound.play(context, "hint_reveal")
                                var next = state.copy(hintRemaining = result.hintRemaining, hintInventory = result.hintInventory, keys = result.hintRemaining + result.hintInventory, screen = CourseLogic.Screen.Hint)
                                if (result.removeOptionId.isNotBlank()) {
                                    next = next.copy(eliminatedOptionIds = next.eliminatedOptionIds + result.removeOptionId)
                                }
                                if (result.answerFirstLetter.isNotBlank()) {
                                    next = next.copy(hintLetter = result.answerFirstLetter)
                                }
                                onChange(next)
                            }
                        }
                    }
                    "answer" -> {
                        if (accessToken.isBlank() || packId.isBlank() || state.courseId.isBlank()) {
                            onChange(CourseLogic.openShowAnswer(state))
                        } else {
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    CourseRemote.answer(accessToken, packId, state.courseId, state.stepIndex, state.questionIndex, "", true)
                                }
                                if (!result.ok) {
                                    cn.com.qlutch.app.ui.showCapsule(result.message.ifBlank { "显示答案失败" })
                                    return@launch
                                }
                                onChange(
                                    CourseLogic.applyAnswerRemote(
                                        state = state,
                                        selectedId = mock.choices.firstOrNull { it.correct }?.id.orEmpty(),
                                        correct = true,
                                        xpDelta = result.xpDelta,
                                        coinsDelta = result.coinsDelta,
                                        combo = result.combo,
                                        maxCombo = result.maxCombo,
                                        courseXp = result.courseXp,
                                        focusRemaining = result.focusRemaining,
                                        yellowHearts = result.yellowHeartCount,
                                        hintRemaining = result.hintRemaining,
                                        hintInventory = result.hintInventory,
                                        checkIn = result.checkIn,
                                        eggDropped = result.eggDropped,
                                        focusExhausted = result.focusExhausted,
                                        alreadySettled = result.alreadySettled,
                                        showAnswer = true,
                                    ),
                                )
                            }
                        }
                    }
                    "explain" -> onChange(CourseLogic.openExplainWhy(state))
                }
            },
        )
        if (state.screen == CourseLogic.Screen.ExplainWhy) AiExplainBlock(mock.explanation, scale)
        if (state.screen == CourseLogic.Screen.Hint && state.hintLetter.isNotBlank()) {
            Text("正确答案首字母：" + state.hintLetter, color = Theme, fontSize = (14f * scale).sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(d(80f)))
    }
}
@Composable
private fun QuizTool(label: String, icon: androidx.compose.ui.graphics.ImageBitmap?, scale: Float, modifier: Modifier, active: Boolean = false, muted: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    Row(modifier.height(d(44f)).clip(RoundedCornerShape(999.dp)).alpha(if (muted) 0.4f else 1f).background(if (active) cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFEFEBFF)) else cn.com.qlutch.app.ui.qlutchSurface()).border(d(1.5f), if (active) Theme else CardLine, RoundedCornerShape(999.dp)).clickable(enabled = enabled, indication = null, interactionSource = remember { MutableInteractionSource() }, role = Role.Button, onClick = onClick).padding(horizontal = d(10f)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (icon != null) Image(icon, null, Modifier.size(d(18f)))
        Spacer(Modifier.width(d(4f)))
        Text(label, color = if (active) Theme else cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = (13f * scale).sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun CourseBottomBar(state: CourseLogic.State, scale: Float, onChange: (CourseLogic.State) -> Unit, accessToken: String = "", packId: String = "", onExplainAskOpen: (() -> Unit)? = null) {
    val d = { px: Float -> designDp(px, scale) }
    Row(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = d(16f), vertical = d(12f))
            .animateContentSize(animationSpec = tween(durationMillis = 240)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (CourseLogic.canPageBack(state)) {
            CircleIconButton(onClick = { onChange(CourseLogic.pageBack(state)) }, scale = scale, diameter = 36f, iconSize = 18f) { BoldArrowIcon(left = true) }
            if (CourseLogic.showsContinue(state.screen)) Spacer(Modifier.width(d(12f)))
        }
        if (CourseLogic.showsContinue(state.screen)) {
            ActionButton(
                type = ActionButtonType.Primary,
                label = if (state.screen == CourseLogic.Screen.StepExplain) "我明白了" else "继续",
                scale = scale, widthPx = null, modifier = Modifier.weight(1f),
                onClick = {
                    when (state.screen) {
                        CourseLogic.Screen.StepExplain -> run {
                    val next = CourseLogic.continueFromExplain(state)
                    onChange(next)
                    if (CourseLogic.stayedOnExplainWithoutQuestions(state, next)) {
                        cn.com.qlutch.app.ui.showCapsule("这一步没有练习题")
                    }
                    if (accessToken.isNotBlank() && packId.isNotBlank() && next.courseId.isNotBlank()) {
                        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                            CourseRemote.saveProgress(
                                accessToken,
                                packId,
                                next.courseId,
                                next.learnedExplains,
                                next.practicedQuestions,
                                next.courseXp,
                                next.combo,
                                next.maxCombo,
                                next.yellowHearts,
                            )
                        }
                    }
                }
                        CourseLogic.Screen.QuizExplained, CourseLogic.Screen.AskFollowup,
                        CourseLogic.Screen.Quiz, CourseLogic.Screen.Hint, CourseLogic.Screen.QuizWrong,
                        CourseLogic.Screen.ShowAnswer, CourseLogic.Screen.ExplainWhy ->
                            onChange(CourseLogic.continueOrSkipQuestion(state))
                        else -> Unit
                    }
                },
            )
            Spacer(Modifier.width(d(12f)))
            if (CourseLogic.canPageForward(state)) {
                CircleIconButton(onClick = { onChange(CourseLogic.pageForward(state)) }, scale = scale, diameter = 36f, iconSize = 18f) { BoldArrowIcon(left = false) }
            } else if (state.screen == CourseLogic.Screen.StepExplain) {
                CircleIconButton(
                    onClick = { if (onExplainAskOpen != null) onExplainAskOpen() else onChange(CourseLogic.openAskInput(state)) },
                    scale = scale,
                    diameter = 36f,
                    iconSize = 20f,
                ) { CourseFilledIcon(CourseFramePaths.BUBBLE_DOTS, cn.com.qlutch.app.ui.qlutchInk(Color(0xFF20244A))) }
            } else {
                CircleIconButton(onClick = { onChange(CourseLogic.openAskFollowup(state)) }, scale = scale, diameter = 36f, iconSize = 16f) { CourseStrokeIcon(CourseFramePaths.BUBBLE_SQUARE, cn.com.qlutch.app.ui.qlutchInk(Color(0xFF20244A)), 16f, 14f, scale) }
            }
        } else {
            Spacer(Modifier.weight(1f))
            if (CourseLogic.canPageForward(state)) {
                CircleIconButton(onClick = { onChange(CourseLogic.pageForward(state)) }, scale = scale, diameter = 36f, iconSize = 18f) { BoldArrowIcon(left = false) }
            } else {
                Spacer(Modifier.size(d(36f)))
            }
        }
    }
}

@Composable
private fun BoldArrowIcon(left: Boolean) {
    val pathData = if (left) CoursePhosphorBold.ARROW_ARC_LEFT else CoursePhosphorBold.ARROW_ARC_RIGHT
    val vectorPath = remember(pathData) { PathParser().parsePathString(pathData).toPath() }
    val arrowColor = cn.com.qlutch.app.ui.qlutchInk(Color.Black)
    Canvas(Modifier.fillMaxSize()) {
        val s = size.minDimension / 256f
        translate(left = (size.width - 256f * s) / 2f, top = (size.height - 256f * s) / 2f) {
            scale(scaleX = s, scaleY = s, pivot = Offset.Zero) {
                drawPath(path = vectorPath, color = arrowColor)
            }
        }
    }
}

/** deliver-v9 渲染源中的线性图标路径（256 视框，已转为绝对 M/L/C/Z）。 */
internal object CourseFramePaths {
    const val STACK = "M 128 40 L 224 88 L 128 136 L 32 88 L 128 40 Z M 32 128 L 128 176 L 224 128 M 32 168 L 128 216 L 224 168"
    const val BUBBLE_SQUARE = "M 48 56 L 208 56 C 216.837 56 224 63.1634 224 72 L 224 160 C 224 168.837 216.837 176 208 176 L 96 176 L 56 208 L 56 72 C 56 63.1634 63.1634 56 72 56 Z"
    const val BUBBLE_DOTS = "M 140 128 C 140 134.627 134.627 140 128 140 C 121.373 140 116 134.627 116 128 C 116 121.373 121.373 116 128 116 C 134.627 116 140 121.373 140 128 Z M 84 116 C 77.3726 116 72 121.373 72 128 C 72 134.627 77.3726 140 84 140 C 90.6274 140 96 134.627 96 128 C 96 121.373 90.6274 116 84 116 Z M 172 116 C 165.373 116 160 121.373 160 128 C 160 134.627 165.373 140 172 140 C 178.627 140 184 134.627 184 128 C 184 121.373 178.627 116 172 116 Z M 232 128 C 232.008 164.523 212.857 198.373 181.547 217.178 C 150.237 235.983 111.358 236.986 79.12 219.82 L 45.07 231.17 C 39.3201 233.088 32.9804 231.591 28.6945 227.305 C 24.4086 223.02 22.9125 216.68 24.83 210.93 L 36.18 176.88 C 15.8586 138.673 21.3199 91.8754 49.893 59.3747 C 78.466 26.874 124.179 15.4633 164.674 30.7234 C 205.169 45.9836 231.982 84.7251 232 128 Z M 216 128 C 215.989 91.0031 192.84 57.9635 158.069 45.3217 C 123.299 32.6799 84.3352 43.1359 60.5654 71.4867 C 36.7956 99.8375 33.2968 140.028 51.81 172.06 C 52.9568 174.045 53.1971 176.426 52.47 178.6 L 40 216 L 77.4 203.53 C 78.2146 203.252 79.0693 203.11 79.93 203.11 C 81.335 203.112 82.7146 203.485 83.93 204.19 C 111.158 219.944 144.725 219.965 171.974 204.246 C 199.222 188.526 216.007 159.457 216 128 Z"
    const val DOC = "M 64 40 L 154 40 L 192 78 L 192 216 C 192 220.418 188.418 224 184 224 L 64 224 C 59.5817 224 56 220.418 56 216 L 56 48 C 56 43.5817 59.5817 40 64 40 Z M 152 40 L 152 80 L 192 80"
    const val ROUTE = "M 207.06 156.24 C 198.71 156.24 190.60 159.02 184.01 164.13 C 177.40 169.24 172.69 176.39 170.59 184.47 H 56.47 C 46.49 184.47 36.91 180.50 29.85 173.44 C 22.79 166.38 18.82 156.81 18.82 146.82 C 18.82 136.84 22.79 127.26 29.85 120.20 C 36.91 113.14 46.49 109.18 56.47 109.18 H 169.41 C 181.89 109.18 193.86 104.22 202.69 95.39 C 211.51 86.57 216.47 74.60 216.47 62.12 C 216.47 49.64 211.51 37.67 202.69 28.84 C 193.86 20.02 181.89 15.06 169.41 15.06 H 56.47 C 53.97 15.06 51.58 16.05 49.82 17.82 C 48.05 19.58 47.06 21.97 47.06 24.47 C 47.06 26.97 48.05 29.36 49.82 31.13 C 51.58 32.89 53.97 33.88 56.47 33.88 H 169.41 C 176.90 33.88 184.08 36.86 189.38 42.15 C 194.67 47.45 197.65 54.63 197.65 62.12 C 197.65 69.61 194.67 76.79 189.38 82.08 C 184.08 87.38 176.90 90.35 169.41 90.35 H 56.47 C 41.49 90.35 27.13 96.30 16.54 106.89 C 5.95 117.48 0.00 131.85 0.00 146.82 C 0.00 161.80 5.95 176.16 16.54 186.76 C 27.13 197.34 41.49 203.29 56.47 203.29 H 170.59 C 172.35 210.11 175.98 216.30 181.08 221.15 C 186.18 226.01 192.54 229.33 199.44 230.75 C 206.33 232.18 213.49 231.63 220.09 229.19 C 226.70 226.75 232.48 222.51 236.80 216.94 C 241.11 211.38 243.78 204.72 244.49 197.71 C 245.21 190.71 243.95 183.64 240.85 177.32 C 237.75 171.00 232.94 165.67 226.97 161.94 C 221.00 158.22 214.10 156.24 207.06 156.24 Z M 207.06 212.71 C 203.34 212.71 199.70 211.60 196.60 209.53 C 193.51 207.47 191.09 204.53 189.67 201.09 C 188.24 197.65 187.87 193.86 188.60 190.21 C 189.32 186.56 191.12 183.20 193.75 180.57 C 196.38 177.94 199.74 176.15 203.39 175.42 C 207.04 174.69 210.82 175.07 214.26 176.49 C 217.70 177.92 220.64 180.33 222.71 183.42 C 224.78 186.52 225.88 190.16 225.88 193.88 C 225.88 198.87 223.90 203.66 220.37 207.19 C 216.84 210.72 212.05 212.71 207.06 212.71 Z"
    const val LINES = "M 64 64 L 192 64 M 64 128 L 192 128 M 64 192 L 144 192"
    const val COPY_BACK = "M 64 184 L 52 184 C 45.3726 184 40 178.627 40 172 L 40 44 C 40 37.3726 45.3726 32 52 32 L 180 32 C 186.627 32 192 37.3726 192 44 L 192 56"
    const val COPY_FRONT = "M 84 72 L 180 72 C 186.627 72 192 77.3726 192 84 L 192 200 C 192 206.627 186.627 212 180 212 L 84 212 C 77.3726 212 72 206.627 72 200 L 72 84 C 72 77.3726 77.3726 72 84 72 Z"
    const val CHECK = "M 48 136 L 96 184 L 208 72"
}

@Composable
private fun CourseStrokeIcon(pathData: String, color: Color, sizePx: Float, strokeUnits: Float, scale: Float, extraPath: String? = null) {
    val paths = remember(pathData, extraPath) { listOfNotNull(pathData, extraPath).map { PathParser().parsePathString(it).toPath() } }
    Canvas(Modifier.size(designDp(sizePx, scale))) {
        val s = size.minDimension / 256f
        translate(left = (size.width - 256f * s) / 2f, top = (size.height - 256f * s) / 2f) {
            scale(scaleX = s, scaleY = s, pivot = Offset.Zero) {
                paths.forEach { drawPath(it, color, style = Stroke(width = strokeUnits, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
            }
        }
    }
}

@Composable
private fun CourseFilledIcon(pathData: String, color: Color) {
    val p = remember(pathData) { PathParser().parsePathString(pathData).toPath() }
    Canvas(Modifier.fillMaxSize()) {
        val s = size.minDimension / 256f
        translate(left = (size.width - 256f * s) / 2f, top = (size.height - 256f * s) / 2f) {
            scale(scaleX = s, scaleY = s, pivot = Offset.Zero) { drawPath(p, color) }
        }
    }
}

@Composable
private fun CourseCopyIcon(scale: Float) {
    CourseStrokeIcon(CourseFramePaths.COPY_FRONT, cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF9298BC)), 14f, 14f, scale, extraPath = CourseFramePaths.COPY_BACK)
}

@Composable
private fun CourseStepPickerSheet(state: CourseLogic.State, scale: Float, onChange: (CourseLogic.State) -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    val steps = CourseLogic.outlineStepsFor(state)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                onChange(state.copy(showStepPicker = false))
            },
    ) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = d(22f), topEnd = d(22f)))
                .background(cn.com.qlutch.app.ui.qlutchSurface())
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {}
                .navigationBarsPadding()
                .padding(horizontal = d(16f), vertical = d(12f)),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("课程", Modifier.weight(1f), color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = (17f * scale).sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                CircleIconButton(onClick = { onChange(state.copy(showStepPicker = false)) }, scale = scale, diameter = 32f, iconSize = 16f) {
                    CircleIconMark(CircleIconKind.Close, Modifier.fillMaxSize())
                }
            }
            Text("课程", color = cn.com.qlutch.app.ui.qlutchMuted(Muted), fontSize = (12f * scale).sp, fontWeight = FontWeight.SemiBold)
            Text(state.courseTitle, color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = (16f * scale).sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(d(12f)))
            Column(verticalArrangement = Arrangement.spacedBy(d(8f)), modifier = Modifier.heightIn(max = d(420f)).verticalScroll(rememberScrollState())) {
                steps.forEach { step ->
                    val learned = CourseLogicExt.explainKey(step.originalIndex) in state.learnedExplains
                    val current = step.originalIndex == state.stepIndex
                    val bg = when {
                        learned -> Color(0xFFE8F8F2)
                        current -> Color(0xFFF1F3F9)
                        else -> cn.com.qlutch.app.ui.qlutchSurface()
                    }
                    val border = when {
                        learned -> Color(0xFF00BFA6)
                        current -> Color.Transparent
                        else -> cn.com.qlutch.app.ui.qlutchBorder(CardLine)
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(d(14f)))
                            .background(bg)
                            .border(d(1f), border, RoundedCornerShape(d(14f)))
                            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                                onChange(CourseLogic.jumpToStepFromPicker(state, step.originalIndex))
                            }
                            .padding(horizontal = d(14f), vertical = d(12f)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("步骤 " + step.index, color = themeColor(state), fontSize = (12f * scale).sp, fontWeight = FontWeight.SemiBold)
                            Text(step.title, color = if (learned || current) Ink else cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = (15f * scale).sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (learned) {
                            Text("✓", color = Color(0xFF00BFA6), fontSize = (16f * scale).sp, fontWeight = FontWeight.Bold)
                        } else if (!current) {
                            val caretMuted = cn.com.qlutch.app.ui.qlutchMuted(Muted)
                            Canvas(Modifier.size(d(16f))) { drawPhosphor(PhosphorIcon.CaretRight, caretMuted) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(d(12f)))
        }
    }
}

