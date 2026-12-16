package cn.com.qlutch.app.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import cn.com.qlutch.app.splash.ReduceMotion

/** 选择课程弹框里「+」弹出的学习来源（附件 2 六项；英文按语义译为中文，PDF / PowerPoint / YouTube 为专有名词保留）。 */
internal enum class LessonSource(val label: String) {
    Pdf("PDF"),
    PowerPoint("PowerPoint"),
    YouTube("YouTube"),
    Notes("笔记"),
    Photo("照片"),
    Equation("公式"),
}

private val LessonPdfRed = Color(0xFFEE4444)
private val LessonPptOrange = Color(0xFFF97216)
private val LessonInk = Color(0xFF0F172A)
private val LessonHint = Color(0xFF657487)
private val LessonCardLine = Color(0xFFE8EDF5)
private val LessonMenuLine = Color(0xFFEDEEF2)

/**
 * 首页右下角圆形按钮（开始学习）点开后的「选择课程」弹框（附件 1）：
 * - 复用公共 [PublicSheet]（圆角 32 顶、遮罩、右上关闭圆钮、标题居中）与 [SearchCapsule]（Size52 搜索胶囊，占位「搜索」）；
 * - 「我想学…」白卡：圆角 24 + 描边，输入想学的内容；左下方「+」点开附件 2 的来源 pop 弹框；
 *   输入框有内容时右下方自动出现发送消息按钮（深色圆钮 + ↑）；
 * - 来源 pop 弹框复用 [PackMenuPositionProvider]（alignEnd = false：左缘对齐 +，位于 + 正下方）与 PackActionMenu 同款白卡（r16 / 行高 46 / 1px 分隔线）。
 * 英文按语义译为中文：Pick a lesson → 选择课程，Search → 搜索，I want to study... → 我想学…，Notes → 笔记，Photo → 照片，Equation → 公式。
 */
@Composable
internal fun LessonPickSheet(
    onDismiss: () -> Unit,
    onSource: (LessonSource) -> Unit,
    onSend: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val reduce = remember { ReduceMotion.isEnabled(context) }
    // 用与 PublicSheet 同一个父级视口（maxWidth/maxHeight）算高度：高弹层 = 视口高 − 80 设计 px 顶部留白，
    // minHeight 与 heightCap 同值固定弹框高度，弹框圆角顶不会顶出屏幕上边界。
    BoxWithConstraints(modifier.fillMaxSize()) {
    val viewportW = maxWidth.value
    val viewportH = maxHeight.value
    val scale = publicContentScale(viewportW)
    val d = { px: Float -> designDp(px, scale) }
    val sheetHeight = tallFlowVisibleHeight(viewportW, viewportH).dp
    var query by remember { mutableStateOf("") }
    var goal by remember { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }
    val sheetShape = RoundedCornerShape(d(24f))
    PublicSheet(
        onDismiss = onDismiss,
        reduceMotion = reduce,
        onClose = onDismiss,
        // 与附件同款高弹层：顶部留 80 设计 px；高度固定不超过视口。
        minHeight = sheetHeight,
        heightCap = sheetHeight,
        title = {
            Text(
                "选择课程",
                style = publicText(18f * scale, PublicTone.ink, PublicBold, TextAlign.Center),
                maxLines = 1,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(d(18f))) {
            SearchCapsule(
                text = query,
                onChange = { query = it },
                onClear = { query = "" },
                placeholder = "搜索",
                scale = scale,
                widthPx = 350f,
                height = SearchCapsuleHeight.Size52,
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .dropShadow(
                        sheetShape,
                        androidx.compose.ui.graphics.shadow.Shadow(
                            radius = d(18f),
                            spread = 0.dp,
                            offset = DpOffset(0.dp, d(6f)),
                            color = Color(0xFF0F172A),
                            alpha = 0.06f,
                        ),
                    )
                    .clip(sheetShape)
                    .background(PublicTone.white)
                    .border(d(1f), LessonCardLine, sheetShape)
                    .padding(start = d(20f), end = d(20f), top = d(18f), bottom = d(8f)),
            ) {
                BasicTextField(
                    value = goal,
                    onValueChange = { goal = it.take(60) },
                    textStyle = publicText(17f * scale, PublicTone.ink, PublicRegular, TextAlign.Start, 24f * scale),
                    cursorBrush = SolidColor(PublicTone.ink),
                    modifier = Modifier.fillMaxWidth().heightIn(min = d(24f)),
                    decorationBox = { inner ->
                        Box {
                            if (goal.isEmpty()) {
                                Text(
                                    "我想学…",
                                    style = publicText(17f * scale, LessonHint, PublicRegular, TextAlign.Start, 24f * scale),
                                    maxLines = 1,
                                )
                            }
                            inner()
                        }
                    },
                )
                Spacer(Modifier.height(d(10f)))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 「+」按钮：同时是来源 pop 弹框的锚点（Popup 的 anchorBounds = 这个 44 盒）。
                    Box(
                        Modifier
                            .size(d(44f))
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = { menuOpen = true },
                            )
                            .semantics { contentDescription = "添加学习来源" },
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Canvas(Modifier.size(d(24f))) { drawPhosphor(PhosphorIcon.Plus, LessonInk) }
                        if (menuOpen) {
                            val density = LocalDensity.current
                            val gapX = with(density) { d(0f).roundToPx() }
                            val gapY = with(density) { d(4f).roundToPx() }
                            Popup(
                                popupPositionProvider = remember(gapX, gapY) { PackMenuPositionProvider(gapX, gapY, alignEnd = false) },
                                onDismissRequest = { menuOpen = false },
                                properties = PopupProperties(focusable = true),
                            ) {
                                LessonSourceMenu(scale = scale) { source ->
                                    menuOpen = false
                                    onSource(source)
                                }
                            }
                        }
                    }
                    // 输入框有内容时右下角自动出现发送消息按钮（深色圆钮 + 向上箭头）。
                    if (goal.isNotBlank()) {
                        Box(
                            Modifier
                                .size(d(44f))
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { onSend(goal.trim()) },
                                )
                                .semantics { contentDescription = "发送消息" },
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            Box(
                                Modifier.size(d(36f)).clip(CircleShape).background(LessonInk),
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(Modifier.size(d(18f))) {
                                    val stroke = size.minDimension * 0.115f
                                    val cx = size.width / 2f
                                    drawLine(Color.White, Offset(cx, size.height * 0.82f), Offset(cx, size.height * 0.2f), stroke, cap = StrokeCap.Round)
                                    drawLine(Color.White, Offset(size.width * 0.22f, size.height * 0.47f), Offset(cx, size.height * 0.2f), stroke, cap = StrokeCap.Round)
                                    drawLine(Color.White, Offset(size.width * 0.78f, size.height * 0.47f), Offset(cx, size.height * 0.2f), stroke, cap = StrokeCap.Round)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

/** 附件 2 的来源 pop 弹框：白卡 r16（与公共 ⋮ 弹框 PackActionMenu 同款阴影/分隔线），行高 46，右侧彩色来源图标。 */
@Composable
internal fun LessonSourceMenu(
    scale: Float = 1f,
    modifier: Modifier = Modifier,
    onPick: (LessonSource) -> Unit,
) {
    val d = { px: Float -> designDp(px, scale) }
    val shape = RoundedCornerShape(d(16f))
    Column(
        modifier
            .width(d(200f))
            .dropShadow(
                shape,
                androidx.compose.ui.graphics.shadow.Shadow(
                    radius = d(18f),
                    spread = 0.dp,
                    offset = DpOffset(0.dp, d(6f)),
                    color = Color(0xFF0F172A),
                    alpha = 0.16f,
                ),
            )
            .clip(shape)
            .background(PublicTone.white)
            .border(d(1f), LessonMenuLine, shape),
    ) {
        LessonSource.entries.forEachIndexed { index, source ->
            if (index > 0) {
                Box(Modifier.fillMaxWidth().height(d(1f)).background(LessonMenuLine))
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(d(46f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = { onPick(source) },
                    )
                    .padding(horizontal = d(16f)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    source.label,
                    style = publicText(17f * scale, LessonInk, PublicRegular, TextAlign.Start, 22f * scale),
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                LessonSourceIcon(source, scale)
            }
        }
    }
}

/** 六项来源的右侧小图标（24–26 设计 px 盒，线宽约 1.8）。 */
@Composable
private fun LessonSourceIcon(source: LessonSource, scale: Float) {
    val d = { px: Float -> designDp(px, scale) }
    when (source) {
        LessonSource.Pdf -> Column(
            Modifier.size(d(26f)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Canvas(Modifier.size(d(15f), d(13f))) {
                val color = LessonPdfRed
                val stroke = Stroke(width = size.minDimension * 0.16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val fold = Path().apply {
                    moveTo(size.width * 0.16f, size.height * 0.08f)
                    lineTo(size.width * 0.60f, size.height * 0.08f)
                    lineTo(size.width * 0.88f, size.height * 0.36f)
                    lineTo(size.width * 0.88f, size.height * 0.92f)
                    lineTo(size.width * 0.16f, size.height * 0.92f)
                    close()
                }
                drawPath(fold, color, style = stroke)
                drawPath(
                    Path().apply {
                        moveTo(size.width * 0.60f, size.height * 0.08f)
                        lineTo(size.width * 0.60f, size.height * 0.36f)
                        lineTo(size.width * 0.88f, size.height * 0.36f)
                    },
                    color,
                    style = stroke,
                )
            }
            Text(
                "PDF",
                color = LessonPdfRed,
                fontSize = (6.4f * scale).sp,
                lineHeight = (7f * scale).sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
        }
        LessonSource.PowerPoint -> Canvas(Modifier.size(d(26f))) {
            val color = LessonPptOrange
            val stroke = Stroke(width = size.minDimension * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(
                color,
                topLeft = Offset(size.width * 0.12f, size.height * 0.14f),
                size = Size(size.width * 0.76f, size.height * 0.48f),
                cornerRadius = CornerRadius(size.width * 0.09f),
                style = stroke,
            )
            drawLine(color, Offset(size.width * 0.5f, size.height * 0.62f), Offset(size.width * 0.5f, size.height * 0.78f), stroke.width, cap = StrokeCap.Round)
            drawLine(color, Offset(size.width * 0.5f, size.height * 0.78f), Offset(size.width * 0.28f, size.height * 0.93f), stroke.width, cap = StrokeCap.Round)
            drawLine(color, Offset(size.width * 0.5f, size.height * 0.78f), Offset(size.width * 0.72f, size.height * 0.93f), stroke.width, cap = StrokeCap.Round)
            drawLine(color, Offset(size.width * 0.34f, size.height * 0.42f), Offset(size.width * 0.66f, size.height * 0.42f), stroke.width, cap = StrokeCap.Round)
        }
        LessonSource.YouTube -> Canvas(Modifier.size(d(26f))) {
            val color = LessonPdfRed
            val stroke = Stroke(width = size.minDimension * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(
                color,
                topLeft = Offset(size.width * 0.08f, size.height * 0.2f),
                size = Size(size.width * 0.84f, size.height * 0.6f),
                cornerRadius = CornerRadius(size.width * 0.2f),
                style = stroke,
            )
            val play = Path().apply {
                moveTo(size.width * 0.41f, size.height * 0.36f)
                lineTo(size.width * 0.65f, size.height * 0.5f)
                lineTo(size.width * 0.41f, size.height * 0.64f)
                close()
            }
            drawPath(play, color, style = Stroke(width = size.minDimension * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        LessonSource.Notes -> Canvas(Modifier.size(d(26f))) {
            val color = LessonInk
            val stroke = Stroke(width = size.minDimension * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(
                color,
                topLeft = Offset(size.width * 0.18f, size.height * 0.2f),
                size = Size(size.width * 0.64f, size.height * 0.72f),
                cornerRadius = CornerRadius(size.width * 0.09f),
                style = stroke,
            )
            drawRoundRect(
                color,
                topLeft = Offset(size.width * 0.36f, size.height * 0.07f),
                size = Size(size.width * 0.28f, size.height * 0.2f),
                cornerRadius = CornerRadius(size.width * 0.06f),
                style = Stroke(width = size.minDimension * 0.085f),
            )
            drawLine(color, Offset(size.width * 0.32f, size.height * 0.5f), Offset(size.width * 0.68f, size.height * 0.5f), stroke.width, cap = StrokeCap.Round)
            drawLine(color, Offset(size.width * 0.32f, size.height * 0.68f), Offset(size.width * 0.6f, size.height * 0.68f), stroke.width, cap = StrokeCap.Round)
        }
        LessonSource.Photo -> Canvas(Modifier.size(d(26f))) {
            val color = LessonInk
            val stroke = Stroke(width = size.minDimension * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(
                color,
                topLeft = Offset(size.width * 0.1f, size.height * 0.1f),
                size = Size(size.width * 0.8f, size.height * 0.8f),
                cornerRadius = CornerRadius(size.width * 0.14f),
                style = stroke,
            )
            drawCircle(color, radius = size.width * 0.065f, center = Offset(size.width * 0.33f, size.height * 0.35f), style = Stroke(width = size.minDimension * 0.075f))
            drawPath(
                Path().apply {
                    moveTo(size.width * 0.2f, size.height * 0.74f)
                    lineTo(size.width * 0.44f, size.height * 0.52f)
                    lineTo(size.width * 0.58f, size.height * 0.64f)
                    lineTo(size.width * 0.68f, size.height * 0.56f)
                    lineTo(size.width * 0.82f, size.height * 0.7f)
                },
                color,
                style = stroke,
            )
        }
        LessonSource.Equation -> Canvas(Modifier.size(d(26f))) {
            val color = LessonInk
            val stroke = Stroke(width = size.minDimension * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(
                Path().apply {
                    moveTo(size.width * 0.2f, size.height * 0.17f)
                    lineTo(size.width * 0.82f, size.height * 0.17f)
                    lineTo(size.width * 0.5f, size.height * 0.5f)
                    lineTo(size.width * 0.82f, size.height * 0.83f)
                    lineTo(size.width * 0.2f, size.height * 0.83f)
                },
                color,
                style = stroke,
            )
        }
    }
}
