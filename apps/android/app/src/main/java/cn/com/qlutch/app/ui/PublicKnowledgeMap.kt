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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlin.math.cos
import kotlin.math.sin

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
            MapPathNode(
                scale = scale,
                node = node,
                indent = PackPageLogic.pathIndent(index),
                titleGap = PackPageLogic.nodeTitleGap(index),
                onOpen = onOpen,
                onBounds = if (node.isCurrent) onCurrentNodeBounds else null,
            )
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
        MapNodeArt(scale, face, node.progress, rippling = node.isCurrent)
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
internal fun MapNodeArt(scale: Float, face: PathFace, percent: Int?, rippling: Boolean = false) {
    val imageSide = d(MAP_NODE_SIDE, scale)
    val ringSide = d(MAP_RING_BOX, scale)
    val boxSide = if (face == PathFace.DONE) imageSide else ringSide
    Box(Modifier.size(boxSide), contentAlignment = Alignment.Center) {
        when (face) {
            PathFace.DONE -> MapDetailImage("check", Modifier.size(imageSide))
            PathFace.SPROUT, PathFace.SPROUT_MUTED, PathFace.PROGRESS -> {
                if (rippling) {
                    MapRippleHalo(scale, Modifier.align(Alignment.BottomCenter))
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
 * 进行中节点：环下方浅绿六边波纹由内向外荡漾。
 * 粗细 / 间距对齐验收附件 1（厚带宽、带间分明的淡薄荷绿六边形）。
 */
@Composable
internal fun MapRippleHalo(scale: Float, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "map-ripple")
    val phase = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "map-ripple-phase",
    )
    val width = d(110f, scale)
    val height = d(52f, scale)
    Canvas(modifier.width(width).height(height)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f + h * 0.06f
        val baseColor = Color(0xFF8BE0A8)
        val stroke = (4.2f * scale).coerceAtLeast(3f)
        for (i in 0..2) {
            val local = (phase.value + i / 3f) % 1f
            val alpha = (1f - local) * 0.55f
            val rx = w * (0.22f + 0.36f * local)
            val ry = h * (0.28f + 0.36f * local)
            val path = roundedHexPath(cx, cy, rx, ry)
            drawPath(
                path = path,
                color = baseColor.copy(alpha = alpha),
                style = Stroke(width = stroke * (1f - 0.18f * local)),
            )
        }
    }
}

/** 扁六边形路径（对齐立体环外轮廓的分面感）。 */
private fun roundedHexPath(cx: Float, cy: Float, rx: Float, ry: Float): Path {
    val path = Path()
    val n = 6
    for (i in 0 until n) {
        val angle = Math.toRadians((-90.0 + i * 60.0))
        val x = cx + rx * cos(angle).toFloat()
        val y = cy + ry * sin(angle).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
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
private fun MapDetailImage(name: String, modifier: Modifier) {
    val context = LocalContext.current
    val bitmap = remember(name) {
        runCatching { context.assets.open("pack-detail-v1/$name.png").use { decodePackBitmap(it) } }.getOrNull()
    }
    if (bitmap != null) {
        Image(bitmap, contentDescription = null, modifier = modifier, contentScale = ContentScale.Fit)
    } else {
        Box(modifier.clip(RoundedCornerShape(8.dp)).background(well))
    }
}
