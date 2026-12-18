package cn.com.qlutch.app.ui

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
import androidx.compose.ui.layout.ContentScale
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
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke

private val titleInk = Color(0xFF0F172A)
private val tabMuted = Color(0xFF64748B)
private val well = Color(0xFFF1F4F9)
private val regular = FontFamily(Font(R.font.noto_sans_sc_regular))
private val semi = FontFamily(Font(R.font.noto_sans_sc_semibold, FontWeight.SemiBold))

private fun d(px: Float, scale: Float): Dp = (px * scale).dp

@Composable
internal fun PublicKnowledgeMap(
    nodes: List<PackNodeView>,
    scale: Float,
    showAdd: Boolean = true,
    onOpen: (PackNodeView) -> Unit,
    onAdd: () -> Unit = {},
    footer: (@Composable () -> Unit)? = null,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = d(16f, scale), end = d(16f, scale), top = d(24f, scale), bottom = d(24f, scale)),
        verticalArrangement = Arrangement.spacedBy(d(26f, scale)),
    ) {
        nodes.forEachIndexed { index, node ->
            MapPathNode(scale, node, PackPageLogic.pathIndent(index), PackPageLogic.nodeTitleGap(index), onOpen)
        }
        if (showAdd) {
            MapAddPoint(scale, PackPageLogic.pathIndent(nodes.size), onAdd)
        }
        footer?.invoke()
    }
}

@Composable
private fun MapPathNode(scale: Float, node: PackNodeView, indent: Int, titleGap: Float, onOpen: (PackNodeView) -> Unit) {
    val face = PackPageLogic.pathFace(node.crystal, node.isCurrent)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = d(indent.toFloat(), scale))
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
private fun MapNodeArt(scale: Float, face: PathFace, percent: Int?, rippling: Boolean = false) {
    val side = d(68.4f, scale)
    Box(Modifier.size(side), contentAlignment = Alignment.Center) {
        when (face) {
            PathFace.DONE -> MapDetailImage("check", Modifier.size(side))
            PathFace.SPROUT, PathFace.SPROUT_MUTED, PathFace.PROGRESS -> {
                if (rippling) {
                    MapRippleHalo(scale, Modifier.align(Alignment.BottomCenter))
                }
                FacetedProgressRing(
                    size = side,
                    progress = percent ?: 0,
                    showsLabel = true,
                )
            }
        }
    }
}

/** 进行中节点：环下方浅绿椭圆由内向外荡漾。 */
@Composable
private fun MapRippleHalo(scale: Float, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "map-ripple")
    val phase = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "map-ripple-phase",
    )
    val width = d(95f, scale)
    val height = d(40f, scale)
    Canvas(modifier.width(width).height(height)) {
        val w = size.width
        val h = size.height
        val baseColor = Color(0xFF8BE0A8)
        for (i in 0..2) {
            val local = (phase.value + i / 3f) % 1f
            val alpha = (1f - local) * 0.45f
            val rx = w * (0.18f + 0.42f * local)
            val ry = h * (0.18f + 0.42f * local)
            drawOval(
                color = baseColor.copy(alpha = alpha),
                topLeft = Offset((w - rx * 2f) / 2f, (h - ry * 2f) / 2f + h * 0.08f),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = (1.6f * scale).coerceAtLeast(1f)),
            )
        }
    }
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
        MapDetailImage("plus-node", Modifier.size(d(68.4f, scale)))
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
