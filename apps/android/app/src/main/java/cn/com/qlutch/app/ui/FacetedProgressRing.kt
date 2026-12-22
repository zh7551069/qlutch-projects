package cn.com.qlutch.app.ui

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.R
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Faceted progress ring. [size] is the outer square in logical pixels and is
 * already converted by the caller. [progress] is an integer percent from 0 to 100.
 * The center percentage is overlaid text, not part of the ring drawing.
 */
@Composable
internal fun FacetedProgressRing(
    size: Dp,
    progress: Int,
    modifier: Modifier = Modifier,
    showsLabel: Boolean = true,
    label: String = "",
    labelColor: Color = Color(
        FacetedProgressRingMath.LABEL_RED,
        FacetedProgressRingMath.LABEL_GREEN,
        FacetedProgressRingMath.LABEL_BLUE,
    ),
    labelFontSize: TextUnit = TextUnit.Unspecified,
) {
    val box = if (size.value.isFinite()) size.coerceAtLeast(0.dp) else 0.dp
    val shown = FacetedProgressRingMath.centerLabel(progress, showsLabel, label)
    val fontSize = if (labelFontSize == TextUnit.Unspecified) {
        (box.value * FacetedProgressRingMath.LABEL_FRACTION.toFloat()).sp
    } else {
        labelFontSize
    }
    val labelFamily = remember {
        FontFamily(Font(R.font.noto_sans_sc_semibold, FontWeight.SemiBold))
    }
    Box(
        Modifier
            .requiredSize(box)
            .then(modifier)
            .clearAndSetSemantics {
                if (showsLabel) {
                    contentDescription = FacetedProgressRingMath.accessibilityLabel(progress)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        // 按 (progress, 像素尺寸) 缓存整环位图：知识地图一屏多个环、滚动时不再每帧重算三维投影与逐面 Path。
        Canvas(Modifier.matchParentSize()) {
            val drawSize = this.size
            val px = ceil(drawSize.width).toInt()
            if (px <= 0) return@Canvas
            val image = FacetedRingBitmapCache.bitmap(progress, px) {
                FacetedProgressRingMath.project(progress, box.toPx())
            } ?: return@Canvas
            drawImage(
                image = image,
                dstSize = IntSize(drawSize.width.roundToInt(), drawSize.height.roundToInt()),
                filterQuality = FilterQuality.Medium,
            )
        }
        if (shown != null) {
            Text(
                text = shown,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                style = TextStyle(
                    color = labelColor,
                    fontFamily = labelFamily,
                    fontSize = fontSize,
                    textAlign = TextAlign.Center,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                modifier = Modifier.offset(y = box * 0.008f),
            )
        }
    }
}

private data class FacetedRingKey(val progress: Int, val px: Int)

/**
 * The faceted ring is a pure function of (progress, side px). Rendering it into an
 * ARGB bitmap once and drawing that bitmap keeps scrolling smooth when the map has
 * many nodes: every frame costs one textured draw instead of re-projecting dozens
 * of polygons and allocating a Path per face.
 */
private object FacetedRingBitmapCache {
    private val cache = object : android.util.LruCache<FacetedRingKey, ImageBitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: FacetedRingKey, value: ImageBitmap): Int =
            runCatching { value.asAndroidBitmap().allocationByteCount }.getOrDefault(1)
    }

    fun bitmap(progress: Int, px: Int, project: () -> FacetedRingModel): ImageBitmap? {
        if (px <= 0) return null
        val clamped = FacetedProgressRingMath.clampProgress(progress)
        val key = FacetedRingKey(clamped, px)
        cache.get(key)?.let { return it }
        val built = runCatching { build(project(), px) }.getOrNull() ?: return null
        cache.put(key, built)
        return built
    }

    private fun build(model: FacetedRingModel, px: Int): ImageBitmap {
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val path = android.graphics.Path()
        for (face in model.faces) {
            if (face.points.size < 3) continue
            path.reset()
            path.moveTo(face.points[0].x, face.points[0].y)
            for (index in 1 until face.points.size) {
                path.lineTo(face.points[index].x, face.points[index].y)
            }
            path.close()
            paint.color = face.argb
            canvas.drawPath(path, paint)
        }
        return bitmap.asImageBitmap()
    }
}
