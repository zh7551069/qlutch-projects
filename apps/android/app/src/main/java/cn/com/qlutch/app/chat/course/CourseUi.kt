package cn.com.qlutch.app.chat.course

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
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
internal fun CourseFlow(
    state: CourseLogic.State,
    scale: Float,
    onChange: (CourseLogic.State) -> Unit,
    onClose: () -> Unit,
) {
    LaunchedEffect(state.screen) {
        when (state.screen) {
            CourseLogic.Screen.OutlineGenerating -> { delay(900); onChange(CourseLogic.afterOutlineReady(state)) }
            CourseLogic.Screen.CourseLoading -> { delay(700); onChange(CourseLogic.afterCourseLoaded(state)) }
            else -> Unit
        }
    }
    val purple = state.screen !in setOf(CourseLogic.Screen.OutlineGenerating, CourseLogic.Screen.OutlineDone, CourseLogic.Screen.CourseLoading, CourseLogic.Screen.AskFollowup, CourseLogic.Screen.AskInput)
    Box(Modifier.fillMaxSize().background(if (purple) Theme else PageGray)) {
        when (state.screen) {
            CourseLogic.Screen.OutlineGenerating, CourseLogic.Screen.OutlineDone ->
                OutlineScreen(state, scale, onClose) { onChange(CourseLogic.startCourse(state)) }
            else -> LessonScreen(state, scale, onClose) { onChange(it) }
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
    val squirrelBmp = remember { assetBmp("course/squirrel-body-transparent.png") }
    if (state.screen == CourseLogic.Screen.CourseLoading) {
        CourseLoadingScreen(scale, squirrelBmp, onClose)
        return
    }
    val mock = CourseLogic.frameMock(state.screen)
    Box(Modifier.fillMaxSize()) {
        if (CourseLogic.isConversation(state.screen)) {
            ConversationScreen(state, scale, onClose, onChange)
        } else {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                CourseTopBar(CourseLogic.displayStep(state), scale, onClose)
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(topStart = d(22f), topEnd = d(22f))).background(ContentBg)) {
                    Column(Modifier.fillMaxSize()) {
                        CourseStatsCapsule(mock.keys, mock.hearts, mock.xp, xpBmp, keyBmp, heartBmp, scale, Modifier.padding(horizontal = d(16f), vertical = d(12f)))
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            when (state.screen) {
                                CourseLogic.Screen.StepExplain -> StepExplainBody(scale)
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
            CircleIconButton(onClick = onBack, scale = scale, diameter = 36f, iconSize = 18f) { CircleIconMark(CircleIconKind.Back) }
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

/** deliver-v9 帧 11/12 浅色顶栏：关闭、白底描边「第 5 步」、分享。 */
@Composable
private fun LightTopBar(stepIndex: Int, scale: Float, onClose: () -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    Row(Modifier.fillMaxWidth().padding(horizontal = d(12f), vertical = d(4f)), verticalAlignment = Alignment.CenterVertically) {
        CircleIconButton(onClick = onClose, scale = scale, diameter = 36f, iconSize = 18f) { CircleIconMark(CircleIconKind.Close) }
        Spacer(Modifier.weight(1f))
        Row(Modifier.clip(RoundedCornerShape(999.dp)).background(Color.White).border(d(1f), Color(0xFFE4E8F5), RoundedCornerShape(999.dp)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = {}).padding(horizontal = d(12f), vertical = d(8f)), verticalAlignment = Alignment.CenterVertically) {
            Text("第 " + stepIndex + " 步", color = Color(0xFF20244A), fontSize = (13f * scale).sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(d(6f)))
            Canvas(Modifier.size(d(12f))) { drawPhosphor(PhosphorIcon.CaretDown, Color(0xFF5B6185)) }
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
        Text(CourseLogic.xpLabel(xp), color = Ink, fontSize = (14f * scale).sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun StepExplainBody(scale: Float) {
    val d = { px: Float -> designDp(px, scale) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = d(16f)), verticalArrangement = Arrangement.spacedBy(d(12f))) {
        Text("整个流程有 4 个真实阶段：", color = Ink, fontSize = (14f * scale).sp)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(d(16f))).background(Lavender).padding(start = d(14f), end = d(14f), top = d(14f), bottom = d(16f))) {
            Text("Badcase 自动化修复四阶段", color = Ink, fontSize = (16f * scale).sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(d(10f)))
            CourseLogic.stageItems.forEachIndexed { i, item ->
                val last = i == CourseLogic.stageItems.lastIndex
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
        Text(CourseLogic.stageClosing, color = Ink, fontSize = (14f * scale).sp, lineHeight = (22f * scale).sp)
        Row(horizontalArrangement = Arrangement.spacedBy(d(8f))) {
            listOf("讲解", "提问", "更多细节").forEach { label -> ConversationChip(label, scale) }
        }
        Spacer(Modifier.height(d(24f)))
    }
}

@Composable
private fun ConversationChip(label: String, scale: Float, onClick: (() -> Unit)? = null) {
    val d = { px: Float -> designDp(px, scale) }
    var m = Modifier.clip(RoundedCornerShape(999.dp)).background(Color.White).border(d(1f), Color(0xFFE4E8F5), RoundedCornerShape(999.dp))
    if (onClick != null) m = m.clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = onClick)
    Text(label, color = Color(0xFF5B6185), fontSize = (13f * scale).sp, fontWeight = FontWeight.Medium, modifier = m.padding(horizontal = d(12f), vertical = d(8f)))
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
        }
        Spacer(Modifier.height(d(8f)))
        Text(text, color = Ink, fontSize = (14f * scale).sp, lineHeight = (22f * scale).sp)
    }
}

/** deliver-v9 帧 11 / 12：浅色顶栏下的追问会话。 */
@Composable
private fun ConversationScreen(state: CourseLogic.State, scale: Float, onClose: () -> Unit, onChange: (CourseLogic.State) -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    val input = state.screen == CourseLogic.Screen.AskInput
    val focus = remember { FocusRequester() }
    Column(Modifier.fillMaxSize().background(ContentBg).statusBarsPadding().then(if (input) Modifier.imePadding() else Modifier)) {
        LightTopBar(CourseLogic.displayStep(state), scale, onClose)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = d(16f), end = d(16f), top = d(10f)), verticalArrangement = Arrangement.spacedBy(d(12f))) {
            Text(CourseLogic.conversationIntro, color = Ink, fontSize = (14f * scale).sp, lineHeight = (22f * scale).sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    CourseLogic.conversationUser, color = Ink, fontSize = (14f * scale).sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.widthIn(max = d(280f)).clip(RoundedCornerShape(topStart = d(16f), topEnd = d(16f), bottomEnd = d(4f), bottomStart = d(16f))).background(Color(0xFFEFEBFF)).padding(horizontal = d(14f), vertical = d(10f)),
                )
            }
            Column(Modifier.fillMaxWidth().padding(top = d(2f))) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(8f))) {
                    Image(painterResource(R.drawable.ai_chat_avatar), null, Modifier.size(d(24f)).clip(CircleShape), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                    Text("Qlutch AI", color = Ink, fontSize = (14f * scale).sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(d(8f)))
                Text(CourseLogic.conversationReplyLead, color = Ink, fontSize = (14f * scale).sp, lineHeight = (22f * scale).sp)
                Spacer(Modifier.height(d(14f)))
                CourseLogic.conversationBullets.forEach { (lead, rest) ->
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
                CircleIconButton(onClick = { onChange(CourseLogic.closeAskInput(state)) }, scale = scale, diameter = 36f, iconSize = 16f) { CircleIconMark(CircleIconKind.Close, tint = Muted) }
            }
        } else {
            CourseBottomBar(state, scale, onChange)
        }
    }
}

@Composable
private fun QuizBody(state: CourseLogic.State, scale: Float, hintBmp: androidx.compose.ui.graphics.ImageBitmap?, answerBmp: androidx.compose.ui.graphics.ImageBitmap?, explainBmp: androidx.compose.ui.graphics.ImageBitmap?, onChange: (CourseLogic.State) -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    val mock = CourseLogic.frameMock(state.screen)
    val explained = state.screen == CourseLogic.Screen.QuizExplained
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = d(16f)), verticalArrangement = Arrangement.spacedBy(d(12f))) {
        if (mock.hard) {
            Text("⚠ " + CourseLogic.hardLabel, color = Color(0xFF8A5A00), fontSize = (12f * scale).sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clip(RoundedCornerShape(d(8f))).background(Color(0xFFF5E6C8)).padding(horizontal = d(8f), vertical = d(4f)))
        }
        Text(mock.question, color = Ink, fontSize = (16f * scale).sp, fontWeight = FontWeight.SemiBold)
        mock.choices.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(d(10f))) {
                row.forEach { choice ->
                    val wrong = state.screen == CourseLogic.Screen.QuizWrong && choice.id == mock.wrongChoiceId
                    val correctHighlight = choice.correct && state.screen in setOf(CourseLogic.Screen.QuizCorrectReward, CourseLogic.Screen.QuizExplained, CourseLogic.Screen.ShowAnswer, CourseLogic.Screen.ExplainWhy)
                    val bg = when { wrong -> WrongFill; correctHighlight -> CorrectFill; else -> Color.White }
                    val border = when { wrong -> WrongFill; correctHighlight -> CorrectStroke; else -> CardLine }
                    val textColor = if (wrong) WrongText else Ink
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(d(14f))).background(bg).border(d(1.5f), border, RoundedCornerShape(d(14f)))
                        .clickable(enabled = state.screen == CourseLogic.Screen.Quiz || state.screen == CourseLogic.Screen.Hint, indication = null, interactionSource = remember { MutableInteractionSource() }) { onChange(CourseLogic.selectChoice(state, choice.id)) }
                        .padding(d(14f)), contentAlignment = Alignment.Center) { Text(choice.text, color = textColor, fontSize = (14f * scale).sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (explained) {
            AiExplainBlock(CourseLogic.explainedBody, scale)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(CourseLogic.moreDetailPrompt, color = Color(0xFF5B6185), fontSize = (13f * scale).sp, fontWeight = FontWeight.Medium, modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(Color.White).border(d(1f), Color(0xFFE4E8F5), RoundedCornerShape(999.dp)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onChange(CourseLogic.openAskInput(state)) }.padding(horizontal = d(12f), vertical = d(8f)))
            }
        }
        if (state.screen == CourseLogic.Screen.ExplainWhy) AiExplainBlock(CourseLogic.channelsExplainBody, scale)
        if (CourseLogic.showsQuizTools(state.screen)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(d(8f))) {
                QuizTool("提示", hintBmp, scale, Modifier.weight(1f), active = state.screen == CourseLogic.Screen.Hint, muted = state.screen == CourseLogic.Screen.QuizWrong) { onChange(CourseLogic.openHint(state)) }
                QuizTool("显示答案", answerBmp, scale, Modifier.weight(1f), active = state.screen == CourseLogic.Screen.ShowAnswer) { onChange(CourseLogic.openShowAnswer(state)) }
                QuizTool("讲解", explainBmp, scale, Modifier.weight(1f), active = state.screen == CourseLogic.Screen.ExplainWhy) { onChange(CourseLogic.openExplainWhy(state)) }
            }
        }
        Spacer(Modifier.height(d(80f)))
    }
}

@Composable
private fun QuizTool(label: String, icon: androidx.compose.ui.graphics.ImageBitmap?, scale: Float, modifier: Modifier, active: Boolean = false, muted: Boolean = false, onClick: () -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    Row(modifier.height(d(44f)).clip(RoundedCornerShape(999.dp)).alpha(if (muted) 0.4f else 1f).background(if (active) Color(0xFFEFEBFF) else Color.White).border(d(1.5f), if (active) Theme else CardLine, RoundedCornerShape(999.dp)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, role = Role.Button, onClick = onClick).padding(horizontal = d(10f)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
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
            CircleIconButton(onClick = { onChange(CourseLogic.undo(state)) }, scale = scale, diameter = 36f, iconSize = 18f) { BoldArrowIcon(left = true) }
        } else Spacer(Modifier.size(d(36f)))
        if (CourseLogic.showsContinue(state.screen)) {
            Spacer(Modifier.width(d(12f)))
            ActionButton(
                type = ActionButtonType.Primary, label = "继续", scale = scale, widthPx = null, modifier = Modifier.weight(1f),
                onClick = {
                    when (state.screen) {
                        CourseLogic.Screen.StepExplain -> onChange(CourseLogic.continueFromExplain(state))
                        CourseLogic.Screen.QuizExplained -> onChange(CourseLogic.openAskFollowup(state))
                        else -> Unit // 帧 11「继续」的点按结果未定义
                    }
                },
            )
            Spacer(Modifier.width(d(12f)))
            if (state.screen == CourseLogic.Screen.StepExplain) {
                CircleIconButton(onClick = { onChange(CourseLogic.openAskInput(state)) }, scale = scale, diameter = 36f, iconSize = 18f) { Canvas(Modifier.fillMaxSize()) { drawPhosphor(PhosphorIcon.ChatCircle, Color.Black) } }
            } else {
                Box(Modifier.size(d(36f)).clip(RoundedCornerShape(d(10f))).border(d(1.5f), CardLine, RoundedCornerShape(d(10f))).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onChange(CourseLogic.openAskFollowup(state)) })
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
            scale(scaleX = s, scaleY = s) {
                drawPath(path = vectorPath, color = Color.Black)
            }
        }
    }
}

