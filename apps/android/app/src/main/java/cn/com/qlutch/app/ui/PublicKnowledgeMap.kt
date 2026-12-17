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
        MapNodeArt(scale, face, node.progress)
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
private fun MapNodeArt(scale: Float, face: PathFace, percent: Int?) {
    val side = d(68.4f, scale)
    Box(Modifier.size(side), contentAlignment = Alignment.Center) {
        when (face) {
            PathFace.DONE -> MapDetailImage("check", Modifier.size(side))
            PathFace.SPROUT -> {
                MapDetailImage("ripple", Modifier.width(d(95f, scale)).height(d(40f, scale)).align(Alignment.BottomCenter))
                MapDetailImage("sprout", Modifier.size(side))
            }
            PathFace.SPROUT_MUTED -> MapDetailImage("sprout-muted", Modifier.size(side))
            PathFace.PROGRESS -> FacetedProgressRing(
                size = side,
                progress = percent ?: 0,
                showsLabel = percent != null,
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
