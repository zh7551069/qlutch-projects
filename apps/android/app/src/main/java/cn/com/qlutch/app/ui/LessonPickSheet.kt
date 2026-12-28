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
 * - 来源 pop 弹框复用 [PackMenuPositionProvider]（alignEnd = false：左缘对齐 +，位于 + 正下方）与 PackActionMenu 同款白卡（r16 / 行高 46 / 1px 分隔线）；
 * - 「继续学」（Jump back in）：有进行中的学习条目时显示小标题 + 公共卡片 [StudyResumeCard]（进度环 / 课程卡片两种左侧图形），
 *   卡片与搜索胶囊、我想学卡同宽（358，左右 16 设计 px 内边距，对齐原始截图）。
 * 英文按语义译为中文：Pick a lesson → 选择课程，Search → 搜索，I want to study... → 我想学…，Notes → 笔记，Photo → 照片，Equation → 公式，Jump back in → 继续学。
 */
@Composable
internal fun LessonPickSheet(
    onDismiss: () -> Unit,
    onSource: (LessonSource) -> Unit,
    onSend: (String) -> Unit = {},
    resume: List<StudyResumeItem> = emptyList(),
    onResume: (StudyResumeItem) -> Unit = {},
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
        // 内容左右 16 设计 px（原始截图：搜索胶囊 / 我想学卡 / 继续学卡片同宽 358、左缘对齐 16）。
        horizontalPadding = d(16f),
        title = {
            Text(
                "选择课程",
                style = publicText(18f * scale, qlutchInk(PublicTone.ink), PublicBold, TextAlign.Center),
                maxLines = 1,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        // 顶部留 16 设计 px：让搜索胶囊与上方标题/关闭圆钮之间保持间距，不贴在一起。
        Column(Modifier.padding(top = d(16f)), verticalArrangement = Arrangement.spacedBy(d(18f))) {
            SearchCapsule(
                text = query,
                onChange = { query = it },
                onClear = { query = "" },
                placeholder = "搜索",
                scale = scale,
                widthPx = 358f,
                height = SearchCapsuleHeight.Size52,
                submitState = true,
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
                    .background(qlutchSurface())
                    .border(d(1f), qlutchBorder(LessonCardLine), sheetShape)
                    // 右/下内边距同为 12：发送消息按钮（44 盒内右下对齐的 Ø36 圆钮）与消息框右边缘、下边缘间距相等。
                    .padding(start = d(20f), end = d(12f), top = d(18f), bottom = d(12f)),
            ) {
                BasicTextField(
                    value = goal,
                    onValueChange = { goal = it.take(60) },
                    textStyle = publicText(17f * scale, qlutchInk(PublicTone.ink), PublicRegular, TextAlign.Start, 24f * scale),
                    cursorBrush = SolidColor(qlutchInk(PublicTone.ink)),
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
                    // 线性 + 号墨迹 13.3×13.3 设计 px、描边 1.5、圆头、#0F172A；
                    // 墨迹左缘与「我想学…」输入文案左缘对齐（距卡片左 20 设计 px），同时底缘距卡片底同为 20 设计 px
                    // （44 盒内墨迹占 x 0..13.3 / y 22.7..36.0，中心 6.65 / 29.35；左右、底边距一致）。
                    Box(
                        Modifier
                            .size(d(44f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = { menuOpen = true },
                            )
                            .semantics { contentDescription = "添加学习来源" },
                    ) {
                        val plusInk = qlutchInk(LessonInk)
                        Canvas(Modifier.size(d(44f))) {
                            val k = size.width / 44f
                            val sw = 1.5f * k
                            val cx = 6.65f * k
                            val cy = 29.35f * k
                            val half = (13.3f - 1.5f) / 2f * k
                            drawLine(plusInk, Offset(cx - half, cy), Offset(cx + half, cy), sw, cap = StrokeCap.Round)
                            drawLine(plusInk, Offset(cx, cy - half), Offset(cx, cy + half), sw, cap = StrokeCap.Round)
                        }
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
                        // 外层 44 触控盒不裁圆：内层 Ø36 圆钮右下对齐会超出 44 圆形范围，裁圆会切掉圆钮右下角。
                        Box(
                            Modifier
                                .size(d(44f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { onSend(goal.trim()) },
                                )
                                .semantics { contentDescription = "发送消息" },
                            contentAlignment = Alignment.BottomEnd,
                        ) {
                            Box(
                                Modifier.size(d(36f)).clip(CircleShape).background(if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.page else LessonInk).then(if (cn.com.qlutch.app.ui.qlutchDarkActive()) Modifier.border(d(2f), cn.com.qlutch.app.ui.QlutchDarkTheme.primaryStroke, CircleShape) else Modifier),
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
            // 「继续学」（Jump back in）：原始截图实测 = 小标题 17 SemiBold（墨迹距我想学卡底 30、距首张卡片 16）、
            // 竖排公共卡片间距 12；外层 18 + 这里 6 = 24 设计 px（Noto 字体行盒内墨迹偏下 2px，实测对齐 364.9/395.6）。
            if (resume.isNotEmpty()) {
                Column(
                    Modifier.fillMaxWidth().padding(top = d(6f)),
                    verticalArrangement = Arrangement.spacedBy(d(12f)),
                ) {
                    Text(
                        StudyResumeLogic.TITLE,
                        style = publicText(17f * scale, qlutchInk(StudyInk), StudySemi, TextAlign.Start, 24f * scale),
                        maxLines = 1,
                    )
                    resume.forEach { item ->
                        StudyResumeCard(
                            art = item.art,
                            title = item.title,
                            subtitle = item.subtitle,
                            scale = scale,
                            onClick = { onResume(item) },
                        )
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
            .background(qlutchSurface())
            .border(d(1f), qlutchBorder(LessonMenuLine), shape),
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
                    style = publicText(17f * scale, qlutchInk(LessonInk), PublicRegular, TextAlign.Start, 22f * scale),
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                LessonSourceIcon(source, scale)
            }
        }
    }
}

/**
 * 六项来源的右侧线性图标：统一 24 设计 px 方盒、2 单位描边，图形外沿都占满 22×22（1..23），
 * 六项的宽高尺寸保持一致。PDF / YouTube 红 #EE4444、PowerPoint 橙 #F97216、其余 #0F172A。
 */
@Composable
private fun LessonSourceIcon(source: LessonSource, scale: Float) {
    val d = { px: Float -> designDp(px, scale) }
    val slot = Modifier.size(d(24f))
    if (source == LessonSource.Pdf) {
        Box(slot) {
            Canvas(Modifier.fillMaxSize()) {
                val u = size.minDimension / 24f
                val stroke = Stroke(width = 2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
                // 折角文件：外沿 1..23（22×22）。
                val page = Path().apply {
                    moveTo(2f * u, 2f * u)
                    lineTo(14f * u, 2f * u)
                    lineTo(22f * u, 10f * u)
                    lineTo(22f * u, 22f * u)
                    lineTo(2f * u, 22f * u)
                    close()
                }
                drawPath(page, LessonPdfRed, style = stroke)
                drawPath(
                    Path().apply {
                        moveTo(14f * u, 2f * u)
                        lineTo(14f * u, 10f * u)
                        lineTo(22f * u, 10f * u)
                    },
                    LessonPdfRed,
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
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = d(3.5f)),
            )
        }
        return
    }
    val sourceInk = qlutchInk(LessonInk)
    Canvas(slot) {
        val u = size.minDimension / 24f
        val sw = 2f * u
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (source) {
            LessonSource.PowerPoint -> {
                // 演示屏 + 支架，外沿 1..23（22×22）。
                drawRoundRect(
                    LessonPptOrange,
                    topLeft = Offset(2f * u, 2f * u),
                    size = Size(20f * u, 12f * u),
                    cornerRadius = CornerRadius(2.5f * u),
                    style = stroke,
                )
                drawLine(LessonPptOrange, Offset(12f * u, 14f * u), Offset(12f * u, 18.5f * u), sw, cap = StrokeCap.Round)
                drawLine(LessonPptOrange, Offset(12f * u, 18.5f * u), Offset(4f * u, 22f * u), sw, cap = StrokeCap.Round)
                drawLine(LessonPptOrange, Offset(12f * u, 18.5f * u), Offset(20f * u, 22f * u), sw, cap = StrokeCap.Round)
                drawLine(LessonPptOrange, Offset(8f * u, 8f * u), Offset(16f * u, 8f * u), sw, cap = StrokeCap.Round)
            }
            LessonSource.YouTube -> {
                // 圆角播放框，外沿 1..23（22×22）。
                drawRoundRect(
                    LessonPdfRed,
                    topLeft = Offset(2f * u, 2f * u),
                    size = Size(20f * u, 20f * u),
                    cornerRadius = CornerRadius(5.5f * u),
                    style = stroke,
                )
                val play = Path().apply {
                    moveTo(9.4f * u, 7.1f * u)
                    lineTo(16.4f * u, 12f * u)
                    lineTo(9.4f * u, 16.9f * u)
                    close()
                }
                drawPath(play, LessonPdfRed, style = Stroke(width = 2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            LessonSource.Notes -> {
                // 剪贴板，外沿 1..23（22×22）。
                drawRoundRect(
                    sourceInk,
                    topLeft = Offset(2f * u, 4f * u),
                    size = Size(20f * u, 18f * u),
                    cornerRadius = CornerRadius(2.5f * u),
                    style = stroke,
                )
                drawRoundRect(
                    sourceInk,
                    topLeft = Offset(7f * u, 2f * u),
                    size = Size(10f * u, 4f * u),
                    cornerRadius = CornerRadius(1.2f * u),
                    style = Stroke(width = sw),
                )
                drawLine(sourceInk, Offset(6.5f * u, 11.5f * u), Offset(17.5f * u, 11.5f * u), sw, cap = StrokeCap.Round)
                drawLine(sourceInk, Offset(6.5f * u, 16f * u), Offset(15f * u, 16f * u), sw, cap = StrokeCap.Round)
            }
            LessonSource.Photo -> {
                // 相片框 + 太阳 + 山线，外沿 1..23（22×22）。
                drawRoundRect(
                    sourceInk,
                    topLeft = Offset(2f * u, 2f * u),
                    size = Size(20f * u, 20f * u),
                    cornerRadius = CornerRadius(3f * u),
                    style = stroke,
                )
                drawCircle(sourceInk, radius = 1.8f * u, center = Offset(8.2f * u, 8.2f * u), style = Stroke(width = sw))
                drawPath(
                    Path().apply {
                        moveTo(4.5f * u, 19f * u)
                        lineTo(9.5f * u, 13f * u)
                        lineTo(13f * u, 16.5f * u)
                        lineTo(15.5f * u, 14f * u)
                        lineTo(19.5f * u, 18.5f * u)
                    },
                    sourceInk,
                    style = stroke,
                )
            }
            LessonSource.Equation -> {
                // Σ 公式，外沿 1..23（22×22）。
                drawPath(
                    Path().apply {
                        moveTo(22f * u, 2f * u)
                        lineTo(2f * u, 2f * u)
                        lineTo(12.5f * u, 12f * u)
                        lineTo(2f * u, 22f * u)
                        lineTo(22f * u, 22f * u)
                    },
                    sourceInk,
                    style = stroke,
                )
            }
            else -> Unit
        }
    }
}
