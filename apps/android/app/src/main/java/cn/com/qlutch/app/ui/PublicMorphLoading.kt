package cn.com.qlutch.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path

/**
 * 圆与正五边形来回变形的等待 loading。约 1.5 秒一轮，变成五边形时顺时针摆约 65°，
 * 五边形阶段缩到 0.76。外层 16 设计像素，按调用方传入的内容宽/390 scale 只换算一次。
 * 用帧时间驱动，不受系统动画时长缩放影响。
 */
private val MorphInk = Color(0xFF0F172A)
private const val MORPH_PERIOD_MS = 1500
private const val MORPH_SWING_DEG = 65f
private const val MORPH_PENTAGON_SCALE = 0.76f
private const val MORPH_SAMPLES = 180

/** 正五边形（外接圆半径 1，一个顶点朝上）在方向 angle 上的边界半径。 */
private fun morphPentagonRadius(angle: Float): Float {
    val sector = (2.0 * Math.PI / 5.0).toFloat()
    var a = angle + (Math.PI / 2.0).toFloat()
    a = ((a % sector) + sector) % sector
    val local = a - sector / 2f
    return kotlin.math.cos(sector / 2f) / kotlin.math.cos(local)
}

@Composable
internal fun PublicMorphLoading(
    scale: Float,
    modifier: Modifier = Modifier,
    color: Color = qlutchInk(MorphInk),
) {
    var elapsedMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            elapsedMs = (now - start) / 1_000_000L
        }
    }
    val phase = (elapsedMs % MORPH_PERIOD_MS).toFloat() / MORPH_PERIOD_MS
    // 0 → 圆，0.5 → 五边形，1 → 圆，平滑往返。
    val morph = (1f - kotlin.math.cos(2.0 * Math.PI * phase).toFloat()) / 2f
    Canvas(modifier.size(designDp(16f, scale))) {
        val circleR = size.minDimension / 2f
        val shapeScale = 1f - (1f - MORPH_PENTAGON_SCALE) * morph
        // 屏幕坐标 y 向下，角度增大即顺时针。
        val rotation = Math.toRadians((MORPH_SWING_DEG * morph).toDouble()).toFloat()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val path = Path()
        for (i in 0 until MORPH_SAMPLES) {
            val theta = (2.0 * Math.PI * i / MORPH_SAMPLES).toFloat()
            val pent = morphPentagonRadius(theta - rotation) * circleR
            val r = (circleR * (1f - morph) + pent * morph) * shapeScale
            val x = cx + r * kotlin.math.cos(theta)
            val y = cy + r * kotlin.math.sin(theta)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color)
    }
}
