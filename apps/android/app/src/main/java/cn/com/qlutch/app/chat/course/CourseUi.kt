package cn.com.qlutch.app.chat.course

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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

private val Theme = Color(0xFF6C5CE7)
private val ContentBg = Color(0xFFFFFFFE)
private val Ink = Color(0xFF0F172A)
private val Muted = Color(0xFF64748B)
private val Lavender = Color(0xFFF4F0FF)
private val WrongFill = Color(0xFFFCC4CD)
private val WrongText = Color(0xFFB23A52)
private val CorrectFill = Color(0xFFD8F8EF)
private val CorrectStroke = Color(0xFF00BFA6)
private val PageGray = Color(0xFFF3F4F8)
private val CardLine = Color(0xFFE6E7E9)

internal object CoursePhosphorBold {
    const val ARROW_ARC_LEFT = "M236,184a12,12,0,0,1-24,0A84,84,0,0,0,68.6,124.6L53.11,140H88a12,12,0,0,1,0,24H24a12,12,0,0,1-12-12V88a12,12,0,0,1,24,0v35.16l15.66-15.55A108,108,0,0,1,236,184Z"
    const val ARROW_ARC_RIGHT = "M244,88v64a12,12,0,0,1-12,12H168a12,12,0,0,1,0-24h34.9l-15.48-15.37A84,84,0,0,0,44,184a12,12,0,0,1-24,0,108,108,0,0,1,184.37-76.37L220,123.16V88a12,12,0,0,1,24,0Z"
}

@Composable
internal fun CourseFlow(courseTitle: String, scale: Float, onClose: () -> Unit) {
    var state by remember(courseTitle) { mutableStateOf(CourseLogic.initial(courseTitle)) }
    LaunchedEffect(state.screen) {
        when (state.screen) {
            CourseLogic.Screen.OutlineGenerating -> { delay(900); state = CourseLogic.afterOutlineReady(state) }
            CourseLogic.Screen.CourseLoading -> { delay(700); state = CourseLogic.afterCourseLoaded(state) }
            else -> Unit
        }
    }
    val purple = state.screen != CourseLogic.Screen.OutlineGenerating && state.screen != CourseLogic.Screen.OutlineDone
    Box(Modifier.fillMaxSize().background(if (purple) Theme else PageGray)) {
        when (state.screen) {
            CourseLogic.Screen.OutlineGenerating, CourseLogic.Screen.OutlineDone ->
                OutlineScreen(state, scale, onClose) { state = CourseLogic.startCourse(state) }
            else -> LessonScreen(state, scale, onClose) { state = it }
        }
    }
}

@Composable
private fun OutlineScreen(state: CourseLogic.State, scale: Float, onClose: () -> Unit, onStart: () -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    Column(Modifier.fillMaxSize().background(Color.White).statusBarsPadding().navigationBarsPadding().padding(horizontal = d(16f))) {
        Row(Modifier.fillMaxWidth().padding(vertical = d(8f)), verticalAlignment = Alignment.CenterVertically) {
            CircleIconButton(onClick = onClose, scale = scale, diameter = 36f, iconSize = 18f) { CircleIconMark(CircleIconKind.Back) }
            Text("课程内容", Modifier.weight(1f), color = Ink, fontSize = (17f * scale).sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            CircleIconButton(onClick = {}, scale = scale, diameter = 36f, iconSize = 18f) { CircleIconMark(CircleIconKind.More) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(state.courseTitle, color = Ink, fontSize = (26f * scale).sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f, fill = false))
            Spacer(Modifier.width(d(8f)))
            CircleIconButton(onClick = {}, scale = scale, diameter = 28f, iconSize = 16f, showEdge = false, style = CircleIconStyle.Ghost) { CircleIconMark(CircleIconKind.Edit, tint = Muted) }
        }
        if (state.screen == CourseLogic.Screen.OutlineGenerating) {
            Spacer(Modifier.height(d(12f)))
            Box(Modifier.size(d(8f)).clip(CircleShape).background(Ink))
            Spacer(Modifier.weight(1f))
        } else {
            Spacer(Modifier.height(d(16f)))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(d(10f))) {
                CourseLogic.outlineSteps.forEach { step ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(d(14f))).background(Color.White)
                            .border(d(1f), CardLine, RoundedCornerShape(d(14f))).padding(horizontal = d(14f), vertical = d(14f)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("第 " + step.index + " 步", color = Theme, fontSize = (13f * scale).sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(d(4f)))
                            Text(step.title, color = Ink, fontSize = (16f * scale).sp, fontWeight = FontWeight.SemiBold)
                        }
                        Canvas(Modifier.size(d(18f))) { drawPhosphor(PhosphorIcon.CaretRight, Muted) }
                    }
                }
                Spacer(Modifier.height(d(8f)))
                ActionButton(type = ActionButtonType.Secondary, label = "重新生成", onClick = {}, scale = scale, widthPx = null, modifier = Modifier.fillMaxWidth())
            }
            ActionButton(type = ActionButtonType.Primary, label = "开始课程 (" + CourseLogic.outlineSteps.size + " 个步骤)", onClick = onStart, scale = scale, widthPx = null, modifier = Modifier.fillMaxWidth().padding(vertical = d(12f)))
        }
    }
}

@Composable
private fun LessonScreen(state: CourseLogic.State, scale: Float, onClose: () -> Unit, onChange: (CourseLogic.State) -> Unit) {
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
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            CourseTopBar(state.stepIndex, scale, onClose)
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(topStart = d(22f), topEnd = d(22f))).background(ContentBg)) {
                Column(Modifier.fillMaxSize()) {
                    CourseStatsCapsule(state.keys, state.hearts, state.xp, xpBmp, keyBmp, heartBmp, scale, Modifier.padding(horizontal = d(16f), vertical = d(12f)))
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (state.screen) {
                            CourseLogic.Screen.CourseLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("加载课程…", color = Muted, fontSize = (15f * scale).sp) }
                            CourseLogic.Screen.StepExplain -> StepExplainBody(scale)
                            CourseLogic.Screen.AskInput -> AskInputBody(state, scale, onChange)
                            else -> QuizBody(state, scale, hintBmp, answerBmp, explainBmp, onChange)
                        }
                    }
                    CourseBottomBar(state, scale, onChange)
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

@Composable
private fun CourseTopBar(stepIndex: Int, scale: Float, onClose: () -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    Row(Modifier.fillMaxWidth().padding(horizontal = d(12f), vertical = d(8f)), verticalAlignment = Alignment.CenterVertically) {
        CircleIconButton(onClick = onClose, scale = scale, diameter = 36f, iconSize = 18f) { CircleIconMark(CircleIconKind.Close) }
        Spacer(Modifier.weight(1f))
        Row(Modifier.clip(RoundedCornerShape(999.dp)).background(Color.White.copy(alpha = 0.22f)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = {}).padding(horizontal = d(14f), vertical = d(8f)), verticalAlignment = Alignment.CenterVertically) {
            Text("第 " + stepIndex + " 步", color = Color.White, fontSize = (14f * scale).sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(d(4f)))
            Canvas(Modifier.size(d(14f))) { drawPhosphor(PhosphorIcon.CaretDown, Color.White) }
        }
        Spacer(Modifier.weight(1f))
        CircleIconButton(onClick = {}, scale = scale, diameter = 36f, iconSize = 18f) { CircleIconMark(CircleIconKind.Share) }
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
        Text("" + xp, color = Ink, fontSize = (14f * scale).sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun StepExplainBody(scale: Float) {
    val d = { px: Float -> designDp(px, scale) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = d(16f)), verticalArrangement = Arrangement.spacedBy(d(12f))) {
        Text("整个流程有 4 个真实阶段：", color = Ink, fontSize = (16f * scale).sp, fontWeight = FontWeight.SemiBold)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(d(16f))).background(Lavender).padding(d(14f)), verticalArrangement = Arrangement.spacedBy(d(12f))) {
            Text("Badcase 自动化修复四阶段", color = Ink, fontSize = (15f * scale).sp, fontWeight = FontWeight.Bold)
            CourseLogic.stageItems.forEach { item ->
                Row(horizontalArrangement = Arrangement.spacedBy(d(8f))) {
                    Text("" + item.index + ".", color = Theme, fontWeight = FontWeight.Bold, fontSize = (14f * scale).sp)
                    Column {
                        Text(item.title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = (14f * scale).sp)
                        Text(item.body, color = Muted, fontSize = (13f * scale).sp)
                    }
                }
            }
        }
        Text("流程通过 ADS 跑通，ADS 用 PPL 编排全流程自动化任务，并提供发布、环境、测试与监控能力。", color = Ink, fontSize = (14f * scale).sp)
        Row(horizontalArrangement = Arrangement.spacedBy(d(8f))) {
            listOf("讲解", "提问", "更多细节").forEach { label ->
                Text(label, color = Theme, fontSize = (13f * scale).sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clip(RoundedCornerShape(999.dp)).border(d(1f), Theme.copy(alpha = 0.35f), RoundedCornerShape(999.dp)).padding(horizontal = d(12f), vertical = d(8f)))
            }
        }
        Spacer(Modifier.height(d(24f)))
    }
}

@Composable
private fun AskInputBody(state: CourseLogic.State, scale: Float, onChange: (CourseLogic.State) -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = d(16f)), verticalArrangement = Arrangement.spacedBy(d(12f))) {
        Text(CourseLogic.explainBody, color = Ink, fontSize = (15f * scale).sp)
        Row(horizontalArrangement = Arrangement.spacedBy(d(8f))) {
            listOf("讲解", "提问", "更多细节").forEach { label ->
                Text(label, color = Theme, fontSize = (13f * scale).sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clip(RoundedCornerShape(999.dp)).border(d(1f), Theme.copy(alpha = 0.35f), RoundedCornerShape(999.dp)).padding(horizontal = d(12f), vertical = d(8f)))
            }
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(d(14f))).background(PageGray).padding(horizontal = d(10f), vertical = d(4f)), verticalAlignment = Alignment.CenterVertically) {
            TextField(value = state.askDraft, onValueChange = { onChange(state.copy(askDraft = it)) }, modifier = Modifier.weight(1f),
                placeholder = { Text("想问什么…", color = Muted) },
                colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, disabledContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent))
            CircleIconButton(onClick = { onChange(CourseLogic.closeAskInput(state)) }, scale = scale, diameter = 32f, iconSize = 16f, showEdge = false, style = CircleIconStyle.Ghost) { CircleIconMark(CircleIconKind.Close, tint = Muted) }
        }
    }
}

@Composable
private fun QuizBody(state: CourseLogic.State, scale: Float, hintBmp: androidx.compose.ui.graphics.ImageBitmap?, answerBmp: androidx.compose.ui.graphics.ImageBitmap?, explainBmp: androidx.compose.ui.graphics.ImageBitmap?, onChange: (CourseLogic.State) -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = d(16f)), verticalArrangement = Arrangement.spacedBy(d(12f))) {
        Text("⚠ " + CourseLogic.hardLabel, color = Color(0xFF8A5A00), fontSize = (12f * scale).sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clip(RoundedCornerShape(d(8f))).background(Color(0xFFF5E6C8)).padding(horizontal = d(8f), vertical = d(4f)))
        Text(CourseLogic.quizQuestion, color = Ink, fontSize = (17f * scale).sp, fontWeight = FontWeight.SemiBold)
        CourseLogic.quizChoices.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(d(10f))) {
                row.forEach { choice ->
                    val selected = state.selectedChoiceId == choice.id
                    val wrong = state.screen == CourseLogic.Screen.QuizWrong && selected
                    val correctHighlight = choice.correct && state.screen in setOf(CourseLogic.Screen.QuizCorrectReward, CourseLogic.Screen.QuizExplained, CourseLogic.Screen.ShowAnswer, CourseLogic.Screen.AskFollowup, CourseLogic.Screen.ExplainWhy)
                    val bg = when { wrong -> WrongFill; correctHighlight -> CorrectFill; else -> Color.White }
                    val border = when { wrong -> Color.Transparent; correctHighlight -> CorrectStroke; else -> CardLine }
                    val textColor = if (wrong) WrongText else Ink
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(d(14f))).background(bg).border(d(1.5f), border, RoundedCornerShape(d(14f)))
                        .clickable(enabled = state.screen == CourseLogic.Screen.Quiz || state.screen == CourseLogic.Screen.Hint, indication = null, interactionSource = remember { MutableInteractionSource() }) { onChange(CourseLogic.selectChoice(state, choice.id)) }
                        .padding(d(14f))) { Text(choice.text, color = textColor, fontSize = (14f * scale).sp) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        when (state.screen) {
            CourseLogic.Screen.Hint -> Text(CourseLogic.hintBody, color = Muted, fontSize = (14f * scale).sp)
            CourseLogic.Screen.ExplainWhy, CourseLogic.Screen.QuizExplained, CourseLogic.Screen.AskFollowup -> Text(CourseLogic.explainBody, color = Ink, fontSize = (14f * scale).sp)
            else -> Unit
        }
        if (state.screen == CourseLogic.Screen.AskFollowup) {
            Text(CourseLogic.followupReply, color = Ink, fontSize = (14f * scale).sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(CourseLogic.moreDetailPrompt, color = Theme, fontSize = (13f * scale).sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clip(RoundedCornerShape(999.dp)).border(d(1f), Theme.copy(alpha = 0.35f), RoundedCornerShape(999.dp)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onChange(CourseLogic.openAskInput(state)) }.padding(horizontal = d(12f), vertical = d(8f)))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(d(8f))) {
            QuizTool("提示", hintBmp, scale, Modifier.weight(1f)) { onChange(CourseLogic.openHint(state)) }
            QuizTool("显示答案", answerBmp, scale, Modifier.weight(1f)) { onChange(CourseLogic.openShowAnswer(state)) }
            QuizTool("讲解", explainBmp, scale, Modifier.weight(1f)) { onChange(CourseLogic.openExplainWhy(state)) }
        }
        Spacer(Modifier.height(d(80f)))
    }
}

@Composable
private fun QuizTool(label: String, icon: androidx.compose.ui.graphics.ImageBitmap?, scale: Float, modifier: Modifier, onClick: () -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    Row(modifier.height(d(44f)).clip(RoundedCornerShape(999.dp)).background(Color.White).border(d(1f), CardLine, RoundedCornerShape(999.dp)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, role = Role.Button, onClick = onClick).padding(horizontal = d(10f)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (icon != null) Image(icon, null, Modifier.size(d(18f)))
        Spacer(Modifier.width(d(4f)))
        Text(label, color = Ink, fontSize = (13f * scale).sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun CourseBottomBar(state: CourseLogic.State, scale: Float, onChange: (CourseLogic.State) -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = d(16f), vertical = d(12f)), verticalAlignment = Alignment.CenterVertically) {
        if (CourseLogic.showsUndo(state.screen)) {
            CircleIconButton(onClick = { onChange(CourseLogic.undo(state)) }, scale = scale, diameter = 36f, iconSize = 18f) { BoldArrowIcon(left = true) }
        } else Spacer(Modifier.size(d(36f)))
        if (state.screen == CourseLogic.Screen.StepExplain) {
            Spacer(Modifier.width(d(12f)))
            ActionButton(type = ActionButtonType.Primary, label = "继续", onClick = { onChange(CourseLogic.continueFromExplain(state)) }, scale = scale, widthPx = null, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(d(12f)))
            CircleIconButton(onClick = { onChange(CourseLogic.openAskInput(state)) }, scale = scale, diameter = 36f, iconSize = 18f) { Canvas(Modifier.fillMaxSize()) { drawPhosphor(PhosphorIcon.ChatCircle, Color.Black) } }
        } else {
            Spacer(Modifier.weight(1f))
            when {
                CourseLogic.showsSquareTrail(state.screen) -> Box(Modifier.size(d(36f)).clip(RoundedCornerShape(d(10f))).border(d(1.5f), CardLine, RoundedCornerShape(d(10f))).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onChange(CourseLogic.openAskFollowup(state)) })
                CourseLogic.showsRedo(state.screen) -> CircleIconButton(onClick = { onChange(CourseLogic.redo(state)) }, scale = scale, diameter = 36f, iconSize = 18f) { BoldArrowIcon(left = false) }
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
            scale(scaleX = s, scaleY = s) {
                drawPath(path = vectorPath, color = Color.Black)
            }
        }
    }
}

