package dev.qlutch.app.shell

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import android.graphics.BitmapFactory
import dev.qlutch.app.home.HomeArt
import dev.qlutch.app.home.PackNodeView
import dev.qlutch.app.home.PackPageLogic
import dev.qlutch.app.ui.SearchCapsule
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

// C 契约 · 开始学习流程（v0.1.0-C · 2026-12-08）。三入口四层弹层；
// 未定义终点一律 toast「功能待开发」。尺寸基准 390×844：卡宽 358、左右 16、
// 贴底、圆角 32；出现与展开 300ms；出现与展开轻档震动。

internal fun learnFlowHaptics(haptics: androidx.compose.ui.hapticfeedback.HapticFeedback) {
    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
}

internal enum class LearnMode {
    Memory,
    Tutor,
    Live,
}

/// 弹层容器：贴底浮动卡。出现即轻震动（契约第 2 节各行「带震动」）。
@Composable
internal fun LearnFlowCard(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(Unit) { learnFlowHaptics(haptics) }
    val widthDp = LocalConfiguration.current.screenWidthDp.toFloat().coerceAtLeast(1f)
    val scale = widthDp / 390f
    Box(Modifier.fillMaxSize()) {
        ShellScrim(onDismiss)
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .width((358f * scale).dp)
                .shadow(18.dp, RoundedCornerShape(32.dp))
                .clip(RoundedCornerShape(32.dp))
                .background(ShellTone.white)
                .animateContentSize(tween(300))
                .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

/// 高弹层容器（弹层B/C）：顶部 80、贴底、圆角 32。
@Composable
internal fun TallFlowCard(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(Unit) { learnFlowHaptics(haptics) }
    val widthDp = LocalConfiguration.current.screenWidthDp.toFloat().coerceAtLeast(1f)
    val scale = widthDp / 390f
    Box(Modifier.fillMaxSize()) {
        ShellScrim(onDismiss)
        Column(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = (80f * scale).dp)
                .width((358f * scale).dp)
                .fillMaxHeight()
                .shadow(18.dp, RoundedCornerShape(32.dp))
                .clip(RoundedCornerShape(32.dp))
                .background(ShellTone.white)
                .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

/// 学习方式行组：弹层A 与 弹层D 共用。展开时「更多学习方式」替换为练习模式锁定行。
@Composable
internal fun LearnModeRows(
    mode: LearnMode,
    expanded: Boolean,
    onMode: (LearnMode) -> Unit,
    onExpand: () -> Unit,
    onStart: () -> Unit,
    onLiveRow: () -> Unit,
    onParked: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LearnModeRow(ShellCopy.memory, ShellCopy.memorySub, ShellArt.memory, mode == LearnMode.Memory) {
            onMode(LearnMode.Memory)
        }
        LearnModeRow(ShellCopy.tutor, ShellCopy.tutorSub, ShellArt.tutor, mode == LearnMode.Tutor) {
            onMode(LearnMode.Tutor)
        }
        LearnModeRow(ShellCopy.live, ShellCopy.liveSub, HomeArt.fabGamepad, mode == LearnMode.Live) {
            onMode(LearnMode.Live)
            onLiveRow()
        }
        if (expanded) {
            LockedPracticeRow(onParked)
        } else {
            MoreModesRow(onExpand)
        }
        Box(Modifier.padding(top = 4.dp)) {
            ShellPrimaryButton(ShellCopy.start, onStart)
        }
    }
}

@Composable
private fun LearnModeRow(title: String, subtitle: String, art: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        rememberQuietClick(onClick)
            .fillMaxWidth()
            .height(75.dp)
            .clip(shape)
            .background(if (selected) ShellTone.mint else ShellTone.white)
            .border(if (selected) 2.dp else 1.5.dp, if (selected) ShellTone.mintLine else ShellTone.line, shape)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ShellImage(art, Modifier.size(48.dp))
        Column {
            Text(title, color = ShellTone.ink, fontFamily = shellBold, fontSize = 17.sp)
            Text(subtitle, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
        }
    }
}

@Composable
private fun MoreModesRow(onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        rememberQuietClick(onClick)
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(ShellTone.white)
            .border(1.5.dp, ShellTone.line, shape),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        Text(ShellCopy.moreModes, color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp)
        ChevronDownIcon(Modifier.size(width = 13.dp, height = 7.dp))
    }
}

@Composable
private fun LockedPracticeRow(onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        rememberQuietClick(onClick)
            .fillMaxWidth()
            .height(79.dp)
            .clip(shape)
            .background(ShellTone.chip)
            .border(1.5.dp, ShellTone.line, shape)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ShellImage(ShellArt.practice, Modifier.size(52.dp))
        Column {
            Text(ShellCopy.practice, color = ShellTone.ink, fontFamily = shellBold, fontSize = 17.sp)
            Text(ShellCopy.practiceSub, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
        }
    }
}

/// 弹层A 学习方式选择（无头）。
@Composable
internal fun LearnModeSheet(
    mode: LearnMode,
    expanded: Boolean,
    onMode: (LearnMode) -> Unit,
    onExpand: () -> Unit,
    onStart: () -> Unit,
    onLiveRow: () -> Unit,
    onParked: () -> Unit,
    onDismiss: () -> Unit,
) {
    LearnFlowCard(onDismiss = onDismiss) {
        LearnModeRows(mode, expanded, onMode, onExpand, onStart, onLiveRow, onParked)
    }
}

/// 弹层D 知识点学习方式选择（Learn 头）。idle = 待开始（浅底嫩芽）；否则进行中（嫩芽 + 光晕）。
@Composable
internal fun NodeModeSheet(
    nodeTitle: String,
    idle: Boolean,
    mode: LearnMode,
    expanded: Boolean,
    onMode: (LearnMode) -> Unit,
    onExpand: () -> Unit,
    onStart: () -> Unit,
    onLiveRow: () -> Unit,
    onParked: () -> Unit,
    onDismiss: () -> Unit,
) {
    LearnFlowCard(onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(ShellCopy.learnTitle, color = ShellTone.ink, fontFamily = shellBold, fontSize = 40.sp)
            Box(contentAlignment = Alignment.Center) {
                if (idle) {
                    ShellImage(ShellArt.sproutIdle, Modifier.size(96.dp))
                } else {
                    ShellImage(ShellArt.halo, Modifier.size(width = 132.dp, height = 60.dp))
                    ShellImage(ShellArt.sproutActive, Modifier.size(96.dp))
                }
            }
            Text(nodeTitle, color = ShellTone.ink, fontFamily = shellBold, fontSize = 20.sp, textAlign = TextAlign.Center, maxLines = 2)
        }
        LearnModeRows(mode, expanded, onMode, onExpand, onStart, onLiveRow, onParked)
    }
}

internal data class PackPickItem(
    val id: String,
    val title: String,
    val barHex: String,
    val cardCount: Int,
)

/// 弹层B 选择知识包。数据 = GET /v1/knowledge/catalog/mine；包级进度无接口，进度环空心（契约第 6 节开放项）。
@Composable
internal fun PackPickSheet(
    packs: List<PackPickItem>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onStart: () -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val widthDp = LocalConfiguration.current.screenWidthDp.toFloat().coerceAtLeast(1f)
    val scale = widthDp / 390f
    val filtered = packs.filter { LearnFlowLogic.matches(it.title, query) }
    TallFlowCard(onDismiss = onDismiss) {
        Box(Modifier.fillMaxWidth().height(44.dp)) {
            Text(ShellCopy.pickPack, color = ShellTone.ink, fontFamily = shellBold, fontSize = 18.sp, modifier = Modifier.align(Alignment.Center))
            FlowCircleButton(onDismiss, close = true, modifier = Modifier.align(Alignment.CenterEnd))
        }
        SearchCapsule(text = query, onChange = { query = it }, onClear = { query = "" }, placeholder = ShellCopy.searchPack, scale = scale)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            filtered.forEach { item ->
                PackPickCard(item, item.id == selectedId) { onSelect(item.id) }
            }
        }
        ShellPrimaryButton(ShellCopy.start, onStart)
    }
}

@Composable
private fun PackPickCard(item: PackPickItem, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        rememberQuietClick(onClick)
            .fillMaxWidth()
            .height(92.dp)
            .clip(shape)
            .background(ShellRules.barColor(item.barHex))
            .border(if (selected) 2.dp else 1.5.dp, if (selected) ShellTone.brand else ShellTone.line, shape)
            .padding(start = 26.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(item.title, color = ShellTone.ink, fontFamily = shellBold, fontSize = 17.sp, maxLines = 1)
            Text(LearnFlowLogic.cardLine(item.cardCount), color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
        }
        LearnFlowRing()
    }
}

/// 进度环：契约定稿复用 progress-ring 资产，百分比数据驱动；无数据时空心。
@Composable
internal fun LearnFlowRing(percent: Int? = null, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val ring = remember { runCatching { context.assets.open("pack-detail-v1/progress-ring.png").use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull() }
    Box(modifier.size(64.dp), contentAlignment = Alignment.Center) {
        if (ring != null) {
            Image(ring, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        } else {
            Box(Modifier.fillMaxSize().border(6.dp, ShellTone.line, CircleShape))
        }
        PackPageLogic.ringLabel(percent)?.let { label ->
            Text(label, color = ShellTone.brand, fontFamily = shellBold, fontSize = 14.sp)
        }
    }
}

internal data class PointPickItem(
    val id: String,
    val title: String,
    val cardCount: Int,
    val progress: Int?,
)

/// 弹层C 选择知识点（标题「继续学习」）。接下来 = 当前节点；间隔重复本轮占位（契约第 2 节 #9/#10）。
@Composable
internal fun PointPickSheet(
    next: PointPickItem?,
    allCards: Int,
    dueCount: Int,
    onNext: (PointPickItem) -> Unit,
    onStart: () -> Unit,
    onParked: () -> Unit,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val widthDp = LocalConfiguration.current.screenWidthDp.toFloat().coerceAtLeast(1f)
    val scale = widthDp / 390f
    TallFlowCard(onDismiss = onDismiss) {
        Box(Modifier.fillMaxWidth().height(44.dp)) {
            Text(ShellCopy.continueLearn, color = ShellTone.ink, fontFamily = shellBold, fontSize = 18.sp, modifier = Modifier.align(Alignment.Center))
            FlowCircleButton(onBack, close = false, modifier = Modifier.align(Alignment.CenterStart))
            FlowCircleButton(onDismiss, close = true, modifier = Modifier.align(Alignment.CenterEnd))
        }
        SearchCapsule(text = query, onChange = { query = it }, onClear = { query = "" }, placeholder = ShellCopy.searchPack, scale = scale)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (next != null && LearnFlowLogic.matches(next.title, query)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NextUpGlyph(Modifier.size(width = 14.dp, height = 11.dp))
                Text(ShellCopy.nextUp, color = ShellTone.ink, fontFamily = shellBold, fontSize = 15.sp)
            }
                NextPointCard(next) { onNext(next) }
            }
            Text(ShellCopy.spacedRepeat, color = ShellTone.ink, fontFamily = shellBold, fontSize = 15.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                item {
                    RepeatCard(ShellCopy.dueReviews, dueCount) { onParked() }
                }
                item {
                    RepeatCard(ShellCopy.allCards, allCards) { onParked() }
                }
            }
        }
        ShellPrimaryButton(ShellCopy.start, onStart)
    }
}

@Composable
private fun NextPointCard(item: PointPickItem, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        rememberQuietClick(onClick)
            .fillMaxWidth()
            .height(92.dp)
            .clip(shape)
            .background(ShellTone.white)
            .border(2.dp, ShellTone.mintLine, shape)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LearnFlowRing(item.progress)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(item.title, color = ShellTone.ink, fontFamily = shellBold, fontSize = 17.sp, maxLines = 1)
            Text(LearnFlowLogic.cardLine(item.cardCount), color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
        }
    }
}

@Composable
private fun RepeatCard(title: String, count: Int, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        rememberQuietClick(onClick)
            .width(236.dp)
            .height(92.dp)
            .clip(shape)
            .background(ShellTone.white)
            .border(1.5.dp, ShellTone.line, shape)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HexRefreshIcon(Modifier.size(56.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp)
            Text(LearnFlowLogic.cardLine(count), color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
        }
    }
}

/// 「间隔重复」卡图标：无切图，按契约第 5 节矢量绘制（六边形 + 刷新箭头）。
@Composable
internal fun HexRefreshIcon(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f
        val hex = Path()
        for (index in 0..5) {
            val angle = Math.toRadians(60.0 * index - 90.0)
            val point = Offset(center.x + radius * cos(angle).toFloat(), center.y + radius * sin(angle).toFloat())
            if (index == 0) hex.moveTo(point.x, point.y) else hex.lineTo(point.x, point.y)
        }
        hex.close()
        drawPath(hex, Color(0xFF4A7DF2))
        val arcRadius = radius * 0.55f
        // DrawScope 坐标是物理像素：线宽必须用 dp.toPx()，否则 3x 屏上比稿件细三倍。
        val arcWidth = 5.dp.toPx()
        drawArc(
            color = Color.White,
            startAngle = 150f,
            sweepAngle = 240f,
            useCenter = false,
            style = Stroke(width = arcWidth, cap = StrokeCap.Round),
        )
        // 箭头：弧线两端（150° 与 30°）各补一个 V 形。
        val endAngle = Math.toRadians(30.0)
        val tip = Offset(center.x + arcRadius * cos(endAngle).toFloat(), center.y + arcRadius * sin(endAngle).toFloat())
        val arrowLen = radius * 0.18f
        for (delta in listOf(-35.0, 35.0)) {
            val wing = Math.toRadians(30.0 + delta)
            drawLine(
                Color.White,
                start = tip,
                end = Offset(tip.x - arrowLen * cos(wing).toFloat(), tip.y + arrowLen * sin(wing).toFloat()),
                strokeWidth = arcWidth,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun FlowCircleButton(onClick: () -> Unit, close: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(ShellTone.white)
            .border(1.5.dp, ShellTone.line, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (close) {
            CircleCloseGlyph(Modifier.size(11.dp))
        } else {
            CircleBackGlyph(Modifier.size(width = 7.dp, height = 12.dp))
        }
    }
}

/// 弹层线性图标：按 figma-to-code 导出的 SVG（svgs/432f49 等）矢量绘制，
/// 线宽 1.5、圆头、墨色（#20244A）。
@Composable
private fun ChevronDownIcon(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.0577f, size.height * 0.1071f)
            lineTo(size.width * 0.5f, size.height * 0.8929f)
            lineTo(size.width * 0.9038f, size.height * 0.1071f)
        }
        val strokePx = 1.5.dp.toPx()
        drawPath(path, ShellTone.ink, style = Stroke(strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun CircleCloseGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val from = Offset(size.width * 0.0682f, size.height * 0.0682f)
        val to = Offset(size.width * 0.9318f, size.height * 0.9318f)
        val strokePx = 1.5.dp.toPx()
        drawLine(ShellTone.ink, from, to, strokeWidth = strokePx, cap = StrokeCap.Round)
        drawLine(ShellTone.ink, Offset(to.x, from.y), Offset(from.x, to.y), strokeWidth = strokePx, cap = StrokeCap.Round)
    }
}

@Composable
private fun CircleBackGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.8036f, size.height * 0.0625f)
            lineTo(size.width * 0.1071f, size.height * 0.4688f)
            lineTo(size.width * 0.8036f, size.height * 0.875f)
        }
        drawPath(path, ShellTone.ink, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/// 「接下来」进入箭头（svgs/1i8qvdj，14×11）：逐段转录稿件 fill 路径。
@Composable
private fun NextUpGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width / 14f
        val h = size.height / 11f
        val path = Path()
        fun mv(x: Float, y: Float) = path.moveTo(x * w, y * h)
        fun ln(x: Float, y: Float) = path.lineTo(x * w, y * h)
        fun cur(c1x: Float, c1y: Float, c2x: Float, c2y: Float, x: Float, y: Float) =
            path.cubicTo(c1x * w, c1y * h, c2x * w, c2y * h, x * w, y * h)
        mv(13.8421f, 7.38128f)
        ln(10.6114f, 10.6122f)
        cur(10.5104f, 10.7132f, 10.3733f, 10.77f, 10.2305f, 10.77f)
        cur(10.0876f, 10.77f, 9.95054f, 10.7132f, 9.84951f, 10.6122f)
        cur(9.74848f, 10.5112f, 9.69172f, 10.3741f, 9.69172f, 10.2312f)
        cur(9.69172f, 10.0883f, 9.74848f, 9.95128f, 9.84951f, 9.85024f)
        ln(12.1615f, 7.53879f)
        ln(6.99979f, 7.53879f)
        cur(5.14393f, 7.53683f, 3.36465f, 6.79867f, 2.05236f, 5.48628f)
        cur(0.740065f, 4.1739f, 0.00195982f, 2.39448f, 0f, 0.538485f)
        cur(0f, 0.39567f, 0.0567289f, 0.258704f, 0.157707f, 0.157719f)
        cur(0.258685f, 0.0567332f, 0.395641f, 0f, 0.538445f, 0f)
        cur(0.68125f, 0f, 0.818205f, 0.0567332f, 0.919183f, 0.157719f)
        cur(1.02016f, 0.258704f, 1.07689f, 0.39567f, 1.07689f, 0.538485f)
        cur(1.07867f, 2.1089f, 1.70326f, 3.61449f, 2.81363f, 4.72495f)
        cur(3.92401f, 5.8354f, 5.42949f, 6.46004f, 6.99979f, 6.46182f)
        ln(12.1615f, 6.46182f)
        ln(9.84951f, 4.15037f)
        cur(9.74848f, 4.04933f, 9.69172f, 3.91229f, 9.69172f, 3.7694f)
        cur(9.69172f, 3.6265f, 9.74848f, 3.48946f, 9.84951f, 3.38842f)
        cur(9.95054f, 3.28738f, 10.0876f, 3.23061f, 10.2305f, 3.23061f)
        cur(10.3733f, 3.23061f, 10.5104f, 3.28738f, 10.6114f, 3.38842f)
        ln(13.8421f, 6.61933f)
        cur(13.8921f, 6.66934f, 13.9319f, 6.72873f, 13.959f, 6.7941f)
        cur(13.9861f, 6.85947f, 14f, 6.92954f, 14f, 7.00031f)
        cur(14f, 7.07107f, 13.9861f, 7.14114f, 13.959f, 7.20651f)
        cur(13.9319f, 7.27188f, 13.8921f, 7.33127f, 13.8421f, 7.38128f)
        path.close()
        drawPath(path, ShellTone.ink)
    }
}
