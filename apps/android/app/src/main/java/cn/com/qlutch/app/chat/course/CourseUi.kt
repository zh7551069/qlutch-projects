package cn.com.qlutch.app.chat.course
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers

import android.graphics.BitmapFactory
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
import androidx.compose.foundation.layout.*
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
import cn.com.qlutch.app.ui.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val ThemeFallback = Color(0xFF6C5CE7)
private fun themeColor(state: CourseLogic.State): Color = runCatching {
    Color(android.graphics.Color.parseColor(state.accentColor.ifBlank { "#6C5CE7" }))
}.getOrDefault(ThemeFallback)
private val Theme get() = ThemeFallback
private val ContentBg = Color(0xFFFFFFFE)
private val Ink = Color(0xFF0F172A)
private val Muted = Color(0xFF64748B)
private val Lavender = Color(0xFFF4F0FF)
private val WrongFill = Color(0xFFFCC4CD)
private val WrongText = Color(0xFFB23A52)
private val CorrectFill = Color(0xFFD8F8EF)
private val CorrectStroke = Color(0xFF00BFA6)
private val CorrectText = Color(0xFF007D68)
private val PageGray = Color(0xFFF3F4F8)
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
) {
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
    val purple = state.screen !in setOf(CourseLogic.Screen.OutlineGenerating, CourseLogic.Screen.OutlineDone, CourseLogic.Screen.CourseLoading, CourseLogic.Screen.AskFollowup, CourseLogic.Screen.AskInput)
    Box(Modifier.fillMaxSize().background(if (purple) themeColor(state) else PageGray)) {
        when (state.screen) {
            CourseLogic.Screen.OutlineGenerating, CourseLogic.Screen.OutlineDone ->
                OutlineScreen(state, scale, onClose) { onChange(CourseLogic.startCourse(state)) }
            else -> LessonScreen(state, scale, onClose, { onChange(it) }, accessToken, packId)
        }
        // 课程页在 Dialog 独立窗口里，Activity 的 TopToastHost 被挡住；这里放同一个已有 TopToastHost，胶囊才能显示在课程页上。
        cn.com.qlutch.app.ui.TopToastHost()
    }
}

@Composable
private fun OutlineScreen(state: CourseLogic.State, scale: Float, onClose: () -> Unit, onStart: () -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    Column(Modifier.fillMaxSize().background(Color.White).statusBarsPadding().navigationBarsPadding().padding(horizontal = d(16f))) {
        Row(Modifier.fillMaxWidth().padding(vertical = d(8f)), verticalAlignment = Alignment.CenterVertically) {
            CircleIconButton(onClick = onClose, scale = scale, diameter = 36f, iconSize = 18f) { CircleIconMark(CircleIconKind.Back, Modifier.fillMaxSize()) }
            Text("课程内容", Modifier.weight(1f), color = Ink, fontSize = (17f * scale).sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            CircleIconButton(onClick = {}, scale = scale, diameter = 36f, iconSize = 18f) { CircleIconMark(CircleIconKind.More, Modifier.fillMaxSize()) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(state.courseTitle, color = Ink, fontSize = (26f * scale).sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f, fill = false))
            Spacer(Modifier.width(d(8f)))
            CircleIconButton(onClick = {}, scale = scale, diameter = 28f, iconSize = 16f, showEdge = false, style = CircleIconStyle.Ghost) { CircleIconMark(CircleIconKind.Edit, Modifier.fillMaxSize(), tint = Muted) }
        }
        if (state.screen == CourseLogic.Screen.OutlineGenerating) {
            Spacer(Modifier.height(d(12f)))
            if (state.loadError.isBlank()) {
                // 生成中：原位置的 loading 动效。失败后（loadError 非空）不显示这个点，位置仍占住。
                OutlineLoadingDot(scale)
            } else {
                Spacer(Modifier.size(d(16f)))
            }
            Spacer(Modifier.weight(1f))
        } else {
            Spacer(Modifier.height(d(16f)))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(d(10f))) {
                CourseLogic.outlineStepsFor(state).forEach { step ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(d(14f))).background(Color.White)
                            .border(d(1f), CardLine, RoundedCornerShape(d(14f))).padding(horizontal = d(14f), vertical = d(14f)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("步骤 " + step.index, color = themeColor(state), fontSize = (13f * scale).sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(d(4f)))
                            Text(step.title, color = Ink, fontSize = (16f * scale).sp, fontWeight = FontWeight.SemiBold)
                        }
                        Canvas(Modifier.size(d(18f))) { drawPhosphor(PhosphorIcon.CaretRight, Muted) }
                    }
                }
                Spacer(Modifier.height(d(8f)))
                ActionButton(type = ActionButtonType.Secondary, label = "重新生成", onClick = {}, scale = scale, widthPx = null, modifier = Modifier.fillMaxWidth())
            }
            ActionButton(type = ActionButtonType.Primary, label = "开始课程", onClick = onStart, scale = scale, widthPx = null, modifier = Modifier.fillMaxWidth().padding(vertical = d(12f)))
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
    val hintBmp = remember { assetBmp("practice/icons/key.png") }
    val answerBmp = remember { assetBmp("practice/icons/answer.png") }
    val explainBmp = remember { assetBmp("practice/icons/explain.png") }
    val chickBmp = remember { assetBmp("practice/chick.png") }
    val squirrelBmp = remember { assetBmp("course/squirrel-body-transparent.png") }
    if (state.screen == CourseLogic.Screen.CourseLoading) {
        CourseLoadingScreen(scale, squirrelBmp, onClose)
        return
    }
    Box(Modifier.fillMaxSize()) {
        if (CourseLogic.isConversation(state.screen)) {
            ConversationScreen(state, scale, onClose, onChange, accessToken, packId)
        } else {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                CourseTopBar(CourseLogic.displayStep(state), scale, onClose)
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(topStart = d(22f), topEnd = d(22f))).background(ContentBg)) {
                    Column(Modifier.fillMaxSize()) {
                        CourseStatsCapsule(state.keys, state.hearts, state.xp, xpBmp, keyBmp, heartBmp, scale, Modifier.padding(horizontal = d(16f), vertical = d(12f)))
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            when (state.screen) {
                                CourseLogic.Screen.StepExplain -> StepExplainBody(state, scale, onChange)
                                else -> QuizBody(state, scale, hintBmp, answerBmp, explainBmp, onChange)
                            }
                        }
                        CourseBottomBar(state, scale, onChange)
                    }
                }
            }
        }
        if (state.screen == CourseLogic.Screen.QuizCorrectReward) {
            Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onChange(CourseLogic.dismissReward(state)) }, contentAlignment = Alignment.Center) {
                Column(Modifier.clip(RoundedCornerShape(d(20f))).background(Color.White).padding(horizontal = d(28f), vertical = d(24f)), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (chickBmp != null) Image(chickBmp, null, Modifier.size(d(72f)))
                    Spacer(Modifier.height(d(8f)))
                    Text("正确", color = Ink, fontSize = (22f * scale).sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(d(8f)))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (xpBmp != null) Image(xpBmp, null, Modifier.size(d(22f)))
                        Spacer(Modifier.width(d(4f)))
                        Text("+ " + state.lastXpGain, color = Ink, fontSize = (16f * scale).sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/** deliver-v9 帧 05：浅底，返回、「课程内容」、「加载中」、松鼠、转圈、加载条。 */
@Composable
private fun CourseLoadingScreen(scale: Float, squirrel: androidx.compose.ui.graphics.ImageBitmap?, onBack: () -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    Column(Modifier.fillMaxSize().background(ContentBg).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = d(12f), vertical = d(8f))) {
            CircleIconButton(onClick = onBack, scale = scale, diameter = 36f, iconSize = 18f) { CircleIconMark(CircleIconKind.Back, Modifier.fillMaxSize()) }
        }
        Spacer(Modifier.height(d(72f)))
        Text("课程内容", Modifier.fillMaxWidth(), color = Color(0xFF5B6185), fontSize = (16f * scale).sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(d(6f)))
        Text("加载中", Modifier.fillMaxWidth(), color = Ink, fontSize = (28f * scale).sp, fontWeight = FontWeight.Bold, letterSpacing = (1f * scale).sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(d(28f)))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (squirrel != null) Image(squirrel, null, Modifier.size(d(140f)), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
            else Spacer(Modifier.size(d(140f)))
        }
        Spacer(Modifier.height(d(28f)))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            LoadingSpinner(color = Theme, size = d(36f), strokeWidth = d(3f))
        }
        Spacer(Modifier.height(d(12f)))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.width(d(220f)).height(d(8f)).clip(RoundedCornerShape(d(4f))).background(Color(0xFFE4E8F5))) {
                Box(Modifier.fillMaxWidth(0.72f).fillMaxHeight().clip(RoundedCornerShape(d(3f))).background(Brush.horizontalGradient(listOf(Color(0xFF8B5CF6), Color(0xFF6C5CE7)))))
            }
        }
    }
}

@Composable
private fun CourseTopBar(stepIndex: Int, scale: Float, onClose: () -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    Row(Modifier.fillMaxWidth().padding(horizontal = d(12f), vertical = d(8f)), verticalAlignment = Alignment.CenterVertically) {
        CircleIconButton(onClick = onClose, scale = scale, diameter = 36f, iconSize = 18f) { CircleIconMark(CircleIconKind.Close, Modifier.fillMaxSize()) }
        Spacer(Modifier.weight(1f))
        Row(Modifier.clip(RoundedCornerShape(999.dp)).background(Color.White).border(d(1f), Color(0xFFE4E8F5), RoundedCornerShape(999.dp)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = {}).padding(horizontal = d(14f), vertical = d(8f)), verticalAlignment = Alignment.CenterVertically) {
            CourseStrokeIcon(CourseFramePaths.STACK, Color(0xFF5B6185), 14f, 14f, scale)
            Spacer(Modifier.width(d(6f)))
            Text("第 " + stepIndex + " 步", color = Color(0xFF20244A), fontSize = (14f * scale).sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(d(4f)))
            Canvas(Modifier.size(d(14f))) { drawPhosphor(PhosphorIcon.CaretDown, Color(0xFF5B6185)) }
        }
        Spacer(Modifier.weight(1f))
        CircleIconButton(onClick = {}, scale = scale, diameter = 36f, iconSize = 18f) { CircleIconMark(CircleIconKind.Share, Modifier.fillMaxSize()) }
    }
}

/** deliver-v9 帧 11/12 浅色顶栏：关闭、白底描边「第 5 步」、分享。 */
@Composable
private fun LightTopBar(stepIndex: Int, scale: Float, onClose: () -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    Row(Modifier.fillMaxWidth().padding(horizontal = d(12f), vertical = d(4f)), verticalAlignment = Alignment.CenterVertically) {
        CircleIconButton(onClick = onClose, scale = scale, diameter = 36f, iconSize = 18f) { CircleIconMark(CircleIconKind.Close, Modifier.fillMaxSize()) }
        Spacer(Modifier.weight(1f))
        Row(Modifier.clip(RoundedCornerShape(999.dp)).background(Color.White).border(d(1f), Color(0xFFE4E8F5), RoundedCornerShape(999.dp)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = {}).padding(horizontal = d(12f), vertical = d(8f)), verticalAlignment = Alignment.CenterVertically) {
            CourseStrokeIcon(CourseFramePaths.STACK, Color(0xFF5B6185), 14f, 14f, scale)
            Spacer(Modifier.width(d(6f)))
            Text("第 " + stepIndex + " 步", color = Color(0xFF20244A), fontSize = (13f * scale).sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(d(6f)))
            Canvas(Modifier.size(d(12f))) { drawPhosphor(PhosphorIcon.CaretDown, Color(0xFF5B6185)) }
        }
        Spacer(Modifier.weight(1f))
        CircleIconButton(onClick = {}, scale = scale, diameter = 36f, iconSize = 18f) { CircleIconMark(CircleIconKind.Share, Modifier.fillMaxSize()) }
    }
}

@Composable
internal fun CourseStatsCapsule(keys: Int, hearts: Int, xp: Int, xpBmp: androidx.compose.ui.graphics.ImageBitmap?, keyBmp: androidx.compose.ui.graphics.ImageBitmap?, heartBmp: androidx.compose.ui.graphics.ImageBitmap?, scale: Float, modifier: Modifier = Modifier) {
    val d = { px: Float -> designDp(px, scale) }
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(999.dp)).background(Color.White).padding(horizontal = d(14f), vertical = d(8f)), verticalAlignment = Alignment.CenterVertically) {
        if (keyBmp != null) Image(keyBmp, null, Modifier.size(d(18f)))
        Spacer(Modifier.width(d(4f)))
        Text("" + keys, color = Ink, fontSize = (14f * scale).sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(d(12f)))
        if (heartBmp != null) Image(heartBmp, null, Modifier.size(d(18f)))
        Spacer(Modifier.width(d(4f)))
        Text("" + hearts, color = Ink, fontSize = (14f * scale).sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.weight(1f))
        if (xpBmp != null) Image(xpBmp, null, Modifier.size(d(20f)))
        Spacer(Modifier.width(d(4f)))
        Text(CourseLogic.xpLabel(xp), color = Ink, fontSize = (14f * scale).sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun StepExplainBody(state: CourseLogic.State, scale: Float, onChange: (CourseLogic.State) -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = d(16f)), verticalArrangement = Arrangement.spacedBy(d(12f))) {
        Text(CourseLogic.stageLead(state), color = Ink, fontSize = (14f * scale).sp)
        if (CourseLogic.stageItemsFor(state).isNotEmpty()) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(d(16f))).background(Lavender).padding(start = d(14f), end = d(14f), top = d(14f), bottom = d(16f))) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(6f))) {
                CourseStrokeIcon(CourseFramePaths.DOC, Theme, 14f, 14f, scale)
                Text(CourseLogic.stageListTitleFor(state), color = Theme, fontSize = (16f * scale).sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(d(10f)))
            CourseLogic.stageItemsFor(state).forEachIndexed { i, item ->
                val last = i == CourseLogic.stageItemsFor(state).lastIndex
                Row(horizontalArrangement = Arrangement.spacedBy(d(10f)), modifier = Modifier.height(IntrinsicSize.Min)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(d(24f)).fillMaxHeight()) {
                        Box(Modifier.size(d(24f)).clip(CircleShape).background(Theme), contentAlignment = Alignment.Center) {
                            Text("" + item.index, color = Color.White, fontSize = (12f * scale).sp, fontWeight = FontWeight.Bold)
                        }
                        if (!last) Box(Modifier.width(d(2f)).weight(1f).background(Color(0xFFD9D4F7)))
                    }
                    Column(Modifier.weight(1f).padding(top = d(1f), bottom = if (last) 0.dp else d(14f))) {
                        Text(item.title, color = Ink, fontWeight = FontWeight.Bold, fontSize = (14f * scale).sp, textDecoration = TextDecoration.Underline)
                        Spacer(Modifier.height(d(4f)))
                        Text(item.body, color = Ink, fontSize = (13f * scale).sp, lineHeight = (20f * scale).sp)
                    }
                }
            }
        }
        if (CourseLogic.stageClosingFor(state).isNotBlank()) Text(CourseLogic.stageClosingFor(state), color = Ink, fontSize = (14f * scale).sp, lineHeight = (22f * scale).sp)
        Row(horizontalArrangement = Arrangement.spacedBy(d(8f))) {
            ConversationChip("讲解", scale)
            ConversationChip("提问", scale) { onChange(CourseLogic.openAskInput(state)) }
            ConversationChip("更多细节", scale)
        }
        Spacer(Modifier.height(d(24f)))
    }
}

@Composable
private fun ConversationChip(label: String, scale: Float, onClick: (() -> Unit)? = null) {
    val d = { px: Float -> designDp(px, scale) }
    var m = Modifier.clip(RoundedCornerShape(999.dp)).background(Color.White).border(d(1f), Color(0xFFE4E8F5), RoundedCornerShape(999.dp))
    if (onClick != null) m = m.clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = onClick)
    val iconColor = Color(0xFF5B6185)
    Row(m.padding(horizontal = d(12f), vertical = d(8f)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(5f))) {
        when (label) {
            "更多细节" -> CourseStrokeIcon(CourseFramePaths.LINES, iconColor, 14f, 14f, scale)
            "讲解" -> CourseStrokeIcon(CourseFramePaths.BUBBLE_SQUARE, Color(0xFF20244A), 14f, 14f, scale)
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
            Text("Qlutch AI", color = Ink, fontSize = (14f * scale).sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            CourseCopyIcon(scale)
        }
        Spacer(Modifier.height(d(8f)))
        val checkId = "course-check"
        Text(
            buildAnnotatedString { append(text); append(" "); appendInlineContent(checkId, "✓") },
            color = Ink, fontSize = (14f * scale).sp, lineHeight = (22f * scale).sp,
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
    Column(Modifier.fillMaxSize().background(ContentBg).statusBarsPadding().then(if (input) Modifier.imePadding() else Modifier)) {
        LightTopBar(CourseLogic.displayStep(state), scale, onClose)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = d(16f), end = d(16f), top = d(10f)), verticalArrangement = Arrangement.spacedBy(d(12f))) {
            Text(CourseLogic.conversationIntro, color = Ink, fontSize = (14f * scale).sp, lineHeight = (22f * scale).sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    if (state.askUser.isBlank()) CourseLogic.conversationUser else state.askUser, color = Ink, fontSize = (14f * scale).sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.widthIn(max = d(280f)).clip(RoundedCornerShape(topStart = d(16f), topEnd = d(16f), bottomEnd = d(4f), bottomStart = d(16f))).background(Color(0xFFEFEBFF)).padding(horizontal = d(14f), vertical = d(10f)),
                )
            }
            Column(Modifier.fillMaxWidth().padding(top = d(2f))) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(8f))) {
                    Image(painterResource(R.drawable.ai_chat_avatar), null, Modifier.size(d(24f)).clip(CircleShape), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                    Text("Qlutch AI", color = Ink, fontSize = (14f * scale).sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    CourseCopyIcon(scale)
                }
                Spacer(Modifier.height(d(8f)))
                Text(if (state.askReplied) state.askLead else CourseLogic.conversationReplyLead, color = Ink, fontSize = (14f * scale).sp, lineHeight = (22f * scale).sp)
                Spacer(Modifier.height(d(14f)))
                val bullets = if (state.askReplied) state.askBullets else CourseLogic.conversationBullets
                bullets.forEach { (lead, rest) ->
                    Row(Modifier.padding(start = d(6f))) {
                        Text("•  ", color = Ink, fontSize = (14f * scale).sp, lineHeight = (22f * scale).sp)
                        Text(buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(lead) }; append(rest) }, color = Ink, fontSize = (14f * scale).sp, lineHeight = (22f * scale).sp)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(d(8f))) {
                ConversationChip("讲解", scale)
                ConversationChip("提问", scale) { onChange(CourseLogic.openAskInput(state)) }
                ConversationChip("更多细节", scale)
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
                Box(Modifier.weight(1f).clip(RoundedCornerShape(d(22f))).background(Color.White).border(d(1f), Color(0xFFE4E8F5), RoundedCornerShape(d(22f))).padding(horizontal = d(14f), vertical = d(10f))) {
                    BasicTextField(
                        value = state.askDraft,
                        onValueChange = { onChange(state.copy(askDraft = it)) },
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                        textStyle = TextStyle(color = Ink, fontSize = (14f * scale).sp),
                        singleLine = true,
                        decorationBox = { inner ->
                            if (state.askDraft.isEmpty()) Text(CourseLogic.askPlaceholder, color = Color(0xFF9298BC), fontSize = (14f * scale).sp)
                            inner()
                        },
                    )
                }
                CircleIconButton(onClick = { if (state.askDraft.isBlank()) onChange(CourseLogic.closeAskInput(state)) else sendAsk() }, scale = scale, diameter = 36f, iconSize = 16f) { CircleIconMark(CircleIconKind.Close, Modifier.fillMaxSize(), tint = Muted) }
            }
        } else {
            CourseBottomBar(state, scale, onChange)
        }
    }
}

@Composable
private fun QuizBody(state: CourseLogic.State, scale: Float, hintBmp: androidx.compose.ui.graphics.ImageBitmap?, answerBmp: androidx.compose.ui.graphics.ImageBitmap?, explainBmp: androidx.compose.ui.graphics.ImageBitmap?, onChange: (CourseLogic.State) -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    val mock = CourseLogic.currentQuestion(state)
    val explained = state.screen == CourseLogic.Screen.QuizExplained
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = d(16f)), verticalArrangement = Arrangement.spacedBy(d(12f))) {
        if (mock.hard) {
            Text("⚠ " + CourseLogic.hardLabel, color = Color(0xFF8A5A00), fontSize = (12f * scale).sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clip(RoundedCornerShape(d(8f))).background(Color(0xFFF5E6C8)).padding(horizontal = d(8f), vertical = d(4f)))
        }
        Text(mock.question, color = Ink, fontSize = (16f * scale).sp, fontWeight = FontWeight.SemiBold)
        mock.choices.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(d(10f))) {
                row.forEach { choice ->
                    val wrong = choice.id in state.wrongChoiceIds
                    val correctHighlight = choice.correct && state.screen in setOf(CourseLogic.Screen.QuizCorrectReward, CourseLogic.Screen.QuizExplained, CourseLogic.Screen.ShowAnswer, CourseLogic.Screen.ExplainWhy)
                    val bg = when { wrong -> WrongFill; correctHighlight -> CorrectFill; else -> Color.White }
                    val border = when { wrong -> WrongFill; correctHighlight -> CorrectStroke; else -> CardLine }
                    val textColor = when { wrong -> WrongText; correctHighlight -> CorrectText; else -> Ink }
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(d(14f))).background(bg).border(d(1.5f), border, RoundedCornerShape(d(14f)))
                        .clickable(enabled = state.screen in setOf(CourseLogic.Screen.Quiz, CourseLogic.Screen.Hint, CourseLogic.Screen.QuizWrong, CourseLogic.Screen.ShowAnswer, CourseLogic.Screen.ExplainWhy), indication = null, interactionSource = remember { MutableInteractionSource() }) { onChange(CourseLogic.selectChoice(state, choice.id)) }
                        .padding(d(14f)), contentAlignment = Alignment.Center) { Text(choice.text, color = textColor, fontSize = (14f * scale).sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (explained) {
            AiExplainBlock(mock.explanation, scale)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(CourseLogic.moreDetailPrompt, color = Color(0xFF5B6185), fontSize = (13f * scale).sp, fontWeight = FontWeight.Medium, modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(Color.White).border(d(1f), Color(0xFFE4E8F5), RoundedCornerShape(999.dp)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onChange(CourseLogic.openAskInput(state)) }.padding(horizontal = d(12f), vertical = d(8f)))
            }
        }
        if (state.screen == CourseLogic.Screen.ExplainWhy) AiExplainBlock(mock.explanation, scale)
        if (state.screen == CourseLogic.Screen.Hint && state.hintLetter.isNotBlank()) {
            Text("正确答案首字母：" + state.hintLetter, color = Theme, fontSize = (14f * scale).sp, fontWeight = FontWeight.SemiBold)
        }
        if (CourseLogic.showsQuizTools(state.screen)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(d(8f))) {
                QuizTool("提示", hintBmp, scale, Modifier.weight(1f), active = state.screen == CourseLogic.Screen.Hint, muted = state.screen == CourseLogic.Screen.QuizWrong, enabled = state.screen != CourseLogic.Screen.QuizWrong) { onChange(CourseLogic.openHint(state)) }
                QuizTool("显示答案", answerBmp, scale, Modifier.weight(1f), active = state.screen == CourseLogic.Screen.ShowAnswer) { onChange(CourseLogic.openShowAnswer(state)) }
                QuizTool("讲解", explainBmp, scale, Modifier.weight(1f), active = state.screen == CourseLogic.Screen.ExplainWhy) { onChange(CourseLogic.openExplainWhy(state)) }
            }
        }
        Spacer(Modifier.height(d(80f)))
    }
}

@Composable
private fun QuizTool(label: String, icon: androidx.compose.ui.graphics.ImageBitmap?, scale: Float, modifier: Modifier, active: Boolean = false, muted: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    Row(modifier.height(d(44f)).clip(RoundedCornerShape(999.dp)).alpha(if (muted) 0.4f else 1f).background(if (active) Color(0xFFEFEBFF) else Color.White).border(d(1.5f), if (active) Theme else CardLine, RoundedCornerShape(999.dp)).clickable(enabled = enabled, indication = null, interactionSource = remember { MutableInteractionSource() }, role = Role.Button, onClick = onClick).padding(horizontal = d(10f)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (icon != null) Image(icon, null, Modifier.size(d(18f)))
        Spacer(Modifier.width(d(4f)))
        Text(label, color = if (active) Theme else Ink, fontSize = (13f * scale).sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun CourseBottomBar(state: CourseLogic.State, scale: Float, onChange: (CourseLogic.State) -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = d(16f), vertical = d(12f)), verticalAlignment = Alignment.CenterVertically) {
        if (CourseLogic.showsUndo(state.screen)) {
            CircleIconButton(onClick = { onChange(CourseLogic.pageBack(state)) }, scale = scale, diameter = 36f, iconSize = 18f) { BoldArrowIcon(left = true) }
        } else Spacer(Modifier.size(d(36f)))
        if (CourseLogic.showsContinue(state.screen)) {
            Spacer(Modifier.width(d(12f)))
            ActionButton(
                type = ActionButtonType.Primary,
                label = if (state.screen == CourseLogic.Screen.StepExplain) "我明白了" else "继续",
                scale = scale, widthPx = null, modifier = Modifier.weight(1f),
                onClick = {
                    when (state.screen) {
                        CourseLogic.Screen.StepExplain -> onChange(CourseLogic.continueFromExplain(state))
                        CourseLogic.Screen.QuizExplained, CourseLogic.Screen.AskFollowup -> onChange(CourseLogic.continueAfterQuestion(state))
                        else -> Unit
                    }
                },
            )
            Spacer(Modifier.width(d(12f)))
            if (state.screen == CourseLogic.Screen.StepExplain) {
                CircleIconButton(onClick = { onChange(CourseLogic.openAskInput(state)) }, scale = scale, diameter = 36f, iconSize = 20f) { CourseFilledIcon(CourseFramePaths.BUBBLE_DOTS, Color(0xFF20244A)) }
            } else {
                CircleIconButton(onClick = { onChange(CourseLogic.openAskFollowup(state)) }, scale = scale, diameter = 36f, iconSize = 16f) { CourseStrokeIcon(CourseFramePaths.BUBBLE_SQUARE, Color(0xFF20244A), 16f, 14f, scale) }
            }
        } else {
            Spacer(Modifier.weight(1f))
            when {
                CourseLogic.showsRedo(state.screen) -> CircleIconButton(onClick = { /* 重做点按结果未定义 */ }, scale = scale, diameter = 36f, iconSize = 18f) { BoldArrowIcon(left = false) }
                else -> Spacer(Modifier.size(d(36f)))
            }
        }
    }
}

@Composable
private fun BoldArrowIcon(left: Boolean) {
    val pathData = if (left) CoursePhosphorBold.ARROW_ARC_LEFT else CoursePhosphorBold.ARROW_ARC_RIGHT
    val vectorPath = remember(pathData) { PathParser().parsePathString(pathData).toPath() }
    Canvas(Modifier.fillMaxSize()) {
        val s = size.minDimension / 256f
        translate(left = (size.width - 256f * s) / 2f, top = (size.height - 256f * s) / 2f) {
            scale(scaleX = s, scaleY = s, pivot = Offset.Zero) {
                drawPath(path = vectorPath, color = Color.Black)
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
    CourseStrokeIcon(CourseFramePaths.COPY_FRONT, Color(0xFF9298BC), 14f, 14f, scale, extraPath = CourseFramePaths.COPY_BACK)
}

// 大纲生成中标题下方的 loading 动效参数：约 1.5 秒一轮，圆与正五边形来回变形，
// 变成五边形时顺时针摆约 65°，回到圆时逆时针摆回；五边形阶段缩到 0.76（密抽帧半径比）。
private const val OUTLINE_DOT_PERIOD_MS = 1500
private const val OUTLINE_DOT_SWING_DEG = 65f
private const val OUTLINE_DOT_PENTAGON_SCALE = 0.76f
private const val OUTLINE_DOT_SAMPLES = 180

/** 正五边形（外接圆半径 1，一个顶点朝上）在方向 angle 上的边界半径。 */
private fun pentagonRadius(angle: Float): Float {
    val sector = (2.0 * Math.PI / 5.0).toFloat()
    var a = angle + (Math.PI / 2.0).toFloat()
    a = ((a % sector) + sector) % sector
    val local = a - sector / 2f
    return kotlin.math.cos(sector / 2f) / kotlin.math.cos(local)
}

@Composable
private fun OutlineLoadingDot(scale: Float) {
    // 用帧时间驱动，不受系统动画时长缩放（减少动态效果）影响，始终播放。
    var elapsedMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            elapsedMs = (now - start) / 1_000_000L
        }
    }
    val phase = (elapsedMs % OUTLINE_DOT_PERIOD_MS).toFloat() / OUTLINE_DOT_PERIOD_MS
    // 0 → 圆，0.5 → 五边形，1 → 圆，平滑往返。
    val morph = (1f - kotlin.math.cos(2.0 * Math.PI * phase).toFloat()) / 2f
    Canvas(Modifier.size(designDp(16f, scale))) {
        val circleR = size.minDimension / 2f
        val shapeScale = 1f - (1f - OUTLINE_DOT_PENTAGON_SCALE) * morph
        // 屏幕坐标 y 向下，角度增大即顺时针。
        val rotation = Math.toRadians((OUTLINE_DOT_SWING_DEG * morph).toDouble()).toFloat()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val path = androidx.compose.ui.graphics.Path()
        for (i in 0 until OUTLINE_DOT_SAMPLES) {
            val theta = (2.0 * Math.PI * i / OUTLINE_DOT_SAMPLES).toFloat()
            val pent = pentagonRadius(theta - rotation) * circleR
            val r = (circleR * (1f - morph) + pent * morph) * shapeScale
            val x = cx + r * kotlin.math.cos(theta)
            val y = cy + r * kotlin.math.sin(theta)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, Ink)
    }
}
