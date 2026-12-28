package cn.com.qlutch.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.R
import cn.com.qlutch.app.home.PackNodeView
import cn.com.qlutch.app.home.PackPageLogic
import cn.com.qlutch.app.home.PathFace
import cn.com.qlutch.app.home.decodePackBitmap

private val titleInk = Color(0xFF0F172A)
private val tabMuted = Color(0xFF64748B)
private val well = Color(0xFFF1F4F9)
private val regular = FontFamily(Font(R.font.noto_sans_sc_regular))
private val semi = FontFamily(Font(R.font.noto_sans_sc_semibold, FontWeight.SemiBold))

/** 知识地图节点素材画布边长（check / plus-node 铺满）。 */
internal const val MAP_NODE_SIDE = 68.4f
/**
 * 立体进度环盒边长：渲染外径 ≈ 盒 × 60.3/70；要与 [MAP_NODE_SIDE] 视觉等大，
 * 故盒 = 68.4 × 70 / 60.3 ≈ 79.4。
 */
internal const val MAP_RING_BOX = 79.4f

private fun d(px: Float, scale: Float): Dp = (px * scale).dp

@Composable
internal fun PublicKnowledgeMap(
    nodes: List<PackNodeView>,
    scale: Float,
    showAdd: Boolean = true,
    onOpen: (PackNodeView) -> Unit,
    onAdd: () -> Unit = {},
    footer: (@Composable () -> Unit)? = null,
    /** 进行中节点在根坐标中的 top/bottom，供详情页判断是否被遮挡。 */
    onCurrentNodeBounds: ((topInRoot: Float, bottomInRoot: Float) -> Unit)? = null,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = d(16f, scale), end = d(16f, scale), top = d(24f, scale), bottom = d(24f, scale)),
        verticalArrangement = Arrangement.spacedBy(d(26f, scale)),
    ) {
        nodes.forEachIndexed { index, node ->
            key(node.id) {
                MapPathNode(
                    scale = scale,
                    node = node,
                    indent = PackPageLogic.pathIndent(index),
                    titleGap = PackPageLogic.nodeTitleGap(index),
                    onOpen = onOpen,
                    onBounds = if (node.isCurrent) onCurrentNodeBounds else null,
                )
            }
        }
        if (showAdd) {
            MapAddPoint(scale, PackPageLogic.pathIndent(nodes.size), onAdd)
        }
        footer?.invoke()
    }
}

@Composable
private fun MapPathNode(
    scale: Float,
    node: PackNodeView,
    indent: Int,
    titleGap: Float,
    onOpen: (PackNodeView) -> Unit,
    onBounds: ((Float, Float) -> Unit)?,
) {
    val face = PackPageLogic.pathFace(node.crystal, node.isCurrent)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = d(indent.toFloat(), scale))
            .then(
                if (onBounds != null) {
                    Modifier.onGloballyPositioned { coords ->
                        val top = coords.positionInRoot().y
                        onBounds(top, top + coords.size.height)
                    }
                } else {
                    Modifier
                },
            )
            .clickable { onOpen(node) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MapNodeArt(scale, face, node.progress, rippling = node.isCurrent, pulsing = !node.cardGeneration.isNullOrEmpty())
        Column(Modifier.padding(start = d(titleGap, scale)).weight(1f)) {
            Text(node.title, color = qlutchInk(titleInk), fontFamily = semi, fontSize = (14f * scale).sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                PackPageLogic.questionLine(node.cardCount),
                color = qlutchMuted(tabMuted),
                fontFamily = regular,
                fontSize = (12f * scale).sp,
                modifier = Modifier.padding(top = d(4f, scale)),
            )
        }
    }
}

@Composable
internal fun MapNodeArt(scale: Float, face: PathFace, percent: Int?, rippling: Boolean = false, pulsing: Boolean = false) {
    val imageSide = d(MAP_NODE_SIDE, scale)
    val ringSide = d(MAP_RING_BOX, scale)
    val boxSide = if (face == PathFace.DONE) imageSide else ringSide
    val pulseAlpha = if (pulsing) {
        val transition = rememberInfiniteTransition(label = "card-generating")
        transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 650, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "card-generating-alpha",
        ).value
    } else {
        1f
    }
    // 只为生成中的节点建图层；普通节点不再各占一个 graphicsLayer。
    val artModifier = if (pulsing) {
        Modifier.size(boxSide).graphicsLayer { alpha = pulseAlpha }
    } else {
        Modifier.size(boxSide)
    }
    Box(artModifier, contentAlignment = Alignment.Center) {
        when (face) {
            PathFace.DONE -> MapDetailImage("check", Modifier.size(imageSide))
            PathFace.SPROUT, PathFace.SPROUT_MUTED, PathFace.PROGRESS -> {
                if (rippling) {
                    MapRippleHalo(
                        scale,
                        Modifier
                            .align(Alignment.Center)
                            .offset(y = d(MAP_RIPPLE_DROP, scale)),
                    )
                }
                FacetedProgressRing(
                    size = ringSide,
                    progress = percent ?: 0,
                    showsLabel = true,
                )
            }
        }
    }
}

/**
 * 进行中节点：环下方浅绿波纹由内向外荡漾。
 * 形态按验收附件 1：尖顶 / 左右尖角 / 下半两个折角 / 尖底的扁六边带（非椭圆），
 * 带宽约 6.2（环径 68.4 的约 9%），最大外带宽约为环径 1.3 倍，左右尖角处相邻带净间距约 13.8（约两个带宽）。
 * 画布比节点盒大，向下偏 [MAP_RIPPLE_DROP]，让波纹落在环下方。
 */
/**
 * 波纹节奏按 2026-12-18 验收视频逐帧（30fps）：
 * 新生带间隔约 35.7 帧（1.19s）；一段从出现到消失约 80 帧（2.67s）。
 * 同时通常 2 段，旧带未消失时新生一段，交接处短暂 3 段。
 * 用 3 个相位槽、槽周期 3×1.19s=3.57s，每段只在自身寿命 2.67s 内可见。
 * 扩散在寿命内近似匀速。透明度先在约前 14% 升到满，保持到约一半寿命，再渐隐，末端仍有余量后收尽。
 * 形态/线宽 6.2 保持附件对齐。
 */
@Composable
internal fun MapRippleHalo(scale: Float, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "map-ripple")
    val phase = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = MAP_RIPPLE_PERIOD_MS, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "map-ripple-phase",
    )
    val width = d(MAP_RIPPLE_W, scale)
    val height = d(MAP_RIPPLE_H, scale)
    Canvas(
        modifier
            .wrapContentSize(align = Alignment.Center, unbounded = true)
            .width(width)
            .height(height),
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h * MAP_RIPPLE_CENTER_Y
        val unit = w / MAP_RIPPLE_W
        val stroke = 6.2f * unit
        val bands = MAP_RIPPLE_BANDS
        for (i in 0 until bands) {
            val raw = (phase.value + i.toFloat() / bands) % 1f
            if (raw >= MAP_RIPPLE_VISIBLE) continue
            val age = (raw / MAP_RIPPLE_VISIBLE).coerceIn(0f, 1f)
            // 视频里左尖角随时间近似匀速外移。
            val local = age
            val rx = (4f + 40f * local) * unit
            val ry = (1.5f + 17.5f * local) * unit
            val alpha = rippleAlpha(age)
            if (alpha < 0.02f) continue
            drawPath(
                path = rippleBandPath(cx, cy, rx, ry),
                color = Color(0xFF8BE0A8).copy(alpha = alpha),
                style = Stroke(width = stroke, join = StrokeJoin.Round),
            )
        }
    }
}

/** 3 个相位槽 × 新生间隔 1.19s。 */
internal const val MAP_RIPPLE_PERIOD_MS = 3570
internal const val MAP_RIPPLE_BANDS = 3
/** 单段寿命 2.67s / 槽周期 3.57s。 */
internal const val MAP_RIPPLE_VISIBLE = 0.748f

private fun rippleAlpha(age: Float): Float {
    val rel = when {
        age <= 0f -> 0f
        age < 0.14f -> age / 0.14f
        age < 0.48f -> 1f
        age < 0.93f -> 1f - (age - 0.48f) / (0.93f - 0.48f) * (1f - 0.26f)
        age < 1f -> 0.26f * (1f - (age - 0.93f) / 0.07f)
        else -> 0f
    }
    return (0.92f * rel).coerceIn(0f, 0.92f)
}
internal const val MAP_RIPPLE_W = 110f
internal const val MAP_RIPPLE_H = 64f
/** 波纹带左右尖角所在的画布纵向比例。 */
private const val MAP_RIPPLE_CENTER_Y = 0.42f
/** 画布中心相对节点盒中心向下的偏移，使左右尖角落在环底附近。 */
internal const val MAP_RIPPLE_DROP = 38f

/**
 * 附件 1 波纹带轮廓：顶点在上、左右尖角、下半两侧折角、底尖。
 * 折角位于左右尖角与底尖之间，横向约 0.72·rx，纵向约 0.70·ry。
 */
private fun rippleBandPath(cx: Float, cy: Float, rx: Float, ry: Float): Path {
    val path = Path()
    path.moveTo(cx, cy - ry)
    path.lineTo(cx + rx, cy)
    path.lineTo(cx + 0.72f * rx, cy + 0.70f * ry)
    path.lineTo(cx, cy + ry)
    path.lineTo(cx - 0.72f * rx, cy + 0.70f * ry)
    path.lineTo(cx - rx, cy)
    path.close()
    return path
}

@Composable
private fun MapAddPoint(scale: Float, indent: Int, onAdd: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = d(indent.toFloat(), scale))
            .clickable(onClick = onAdd),
        verticalAlignment = Alignment.Top,
    ) {
        MapDetailImage("plus-node", Modifier.size(d(MAP_NODE_SIDE, scale)))
        Text(
            PackPageLogic.ADD_POINT,
            color = qlutchInk(titleInk),
            fontFamily = semi,
            fontSize = (14f * scale).sp,
            modifier = Modifier.padding(
                start = d(PackPageLogic.addPointTitleGap(), scale),
                top = d(PackPageLogic.addPointTitleTopInset(), scale),
            ),
        )
    }
}

/** 节点素材（check / plus-node）解码一次给整张地图复用，避免每个节点各解一份位图。 */
private val mapDetailBitmaps = mutableMapOf<String, ImageBitmap?>()

@Composable
private fun MapDetailImage(name: String, modifier: Modifier) {
    val context = LocalContext.current
    val bitmap = remember(name) {
        if (mapDetailBitmaps.containsKey(name)) {
            mapDetailBitmaps[name]
        } else {
            val decoded = runCatching {
                context.assets.open("pack-detail-v1/$name.png").use { decodePackBitmap(it) }
            }.getOrNull()
            mapDetailBitmaps[name] = decoded
            decoded
        }
    }
    if (bitmap != null) {
        Image(bitmap, contentDescription = null, modifier = modifier, contentScale = ContentScale.Fit)
    } else {
        Box(modifier.clip(RoundedCornerShape(8.dp)).background(cn.com.qlutch.app.ui.qlutchSurface(well)))
    }
}
