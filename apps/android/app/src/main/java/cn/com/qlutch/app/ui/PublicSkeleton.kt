package cn.com.qlutch.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cn.com.qlutch.app.splash.ReduceMotion

internal object SkeletonTone {
    val base = Color(0xFFE6EAF2)
    val highlight = Color(0xFFF5F7FB)
}

/**
 * 首屏加载骨架屏的占位块：浅灰蓝底 + 一道斜向高光从左到右扫过（1.3s 线性循环）。
 * 系统开启「减弱动态效果」时高光不动，只留静止底色。
 * 尺寸由调用方的 modifier 决定（width/height/fillMaxWidth…）；圆角默认 8dp，可用 shape 覆盖（如 CircleShape）。
 */
@Composable
internal fun SkeletonBlock(
    modifier: Modifier = Modifier,
    cornerRadius: Float = 8f,
    shape: Shape? = null,
) {
    val context = LocalContext.current
    val reduce = remember { ReduceMotion.isEnabled(context) }
    val phase: Float = if (reduce) {
        0f
    } else {
        val sweep by rememberInfiniteTransition(label = "skeleton").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
            label = "skeletonSweep",
        )
        sweep
    }
    val resolved = shape ?: RoundedCornerShape(cornerRadius.dp)
    Box(
        modifier
            .clip(resolved)
            .drawBehind {
                if (reduce) {
                    drawRect(SkeletonTone.base)
                    return@drawBehind
                }
                val w = size.width.coerceAtLeast(1f)
                val h = size.height.coerceAtLeast(1f)
                val band = w + h
                val x = -band + phase * 3f * band
                drawRect(
                    Brush.linearGradient(
                        colors = listOf(SkeletonTone.base, SkeletonTone.highlight, SkeletonTone.base),
                        start = Offset(x, 0f),
                        end = Offset(x + band, h),
                    ),
                )
            },
    )
}
