package cn.com.qlutch.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp

/**
 * Hollow progress ring. [diameter] and [strokeWidth] are already logical pixels.
 * The ring does not scale them by page width, and it does not use a view scale
 * to fake a size. Partial arcs start at 12 o'clock and grow clockwise.
 */
@Composable
internal fun ProgressRing(
    progress: ProgressRingProgress,
    diameter: Dp,
    strokeWidth: Dp,
    trackColor: Color,
    progressColor: Color,
    modifier: Modifier = Modifier,
) {
    val arc = progress.arc()
    Canvas(Modifier.requiredSize(diameter).then(modifier)) {
        val side = size.minDimension
        val layout = ProgressRingMath.layout(side, strokeWidth.toPx())
        if (layout.side <= 0f || layout.stroke <= 0f || layout.radius <= 0f) return@Canvas
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            color = trackColor,
            radius = layout.radius,
            center = center,
            style = Stroke(width = layout.stroke, cap = StrokeCap.Butt),
        )
        if (!arc.drawsProgress) return@Canvas
        if (arc.cap == ProgressRingCap.Butt) {
            drawCircle(
                color = progressColor,
                radius = layout.radius,
                center = center,
                style = Stroke(width = layout.stroke, cap = StrokeCap.Butt),
            )
        } else {
            val diameterPx = layout.radius * 2f
            drawArc(
                color = progressColor,
                startAngle = ProgressRingMath.START_DEGREES,
                sweepAngle = arc.sweepDegrees.toFloat(),
                useCenter = false,
                topLeft = Offset(center.x - layout.radius, center.y - layout.radius),
                size = Size(diameterPx, diameterPx),
                style = Stroke(width = layout.stroke, cap = StrokeCap.Round),
            )
        }
    }
}

internal enum class ProgressRingCap { Round, Butt }

internal data class ProgressRingArc(
    val fraction: Double,
    val drawsProgress: Boolean,
    val cap: ProgressRingCap,
) {
    val sweepDegrees: Double get() = fraction * 360.0
}

internal data class ProgressRingLayout(
    val side: Float,
    val stroke: Float,
    val radius: Float,
) {
    val width: Float get() = side
    val height: Float get() = side
}

/**
 * Percent and fraction stay separate. A value of 1 is 1% on the percent entry
 * and a full ring on the fraction entry. Nothing here guesses the unit.
 *
 * [layout] takes one diameter and one stroke, both already in the same pixel
 * unit, and always returns a square. It does not apply a page-width factor.
 */
internal object ProgressRingMath {
    const val START_DEGREES = -90f

    private val empty = ProgressRingArc(0.0, drawsProgress = false, cap = ProgressRingCap.Round)
    private val full = ProgressRingArc(1.0, drawsProgress = true, cap = ProgressRingCap.Butt)

    fun percent(value: Double): ProgressRingArc {
        if (value.isNaN()) return empty
        return fromUnit(value.coerceIn(0.0, 100.0) / 100.0)
    }

    fun fraction(value: Double): ProgressRingArc {
        if (value.isNaN()) return empty
        return fromUnit(value.coerceIn(0.0, 1.0))
    }

    fun layout(diameter: Float, stroke: Float): ProgressRingLayout {
        val side = if (diameter.isFinite()) diameter.coerceAtLeast(0f) else 0f
        val line = if (stroke.isFinite()) stroke.coerceAtLeast(0f) else 0f
        val radius = ((side - line) / 2f).coerceAtLeast(0f)
        return ProgressRingLayout(side, line, radius)
    }

    private fun fromUnit(unit: Double): ProgressRingArc {
        if (!unit.isFinite() || unit <= 0.0) return empty
        if (unit >= 1.0) return full
        return ProgressRingArc(unit, drawsProgress = true, cap = ProgressRingCap.Round)
    }
}

/**
 * One call carries one entry point. Build it with [percent] or [fraction].
 */
internal class ProgressRingProgress private constructor(
    val kind: Kind,
    val value: Double,
) {
    fun arc(): ProgressRingArc = when (kind) {
        Kind.Percent -> ProgressRingMath.percent(value)
        Kind.Fraction -> ProgressRingMath.fraction(value)
    }

    enum class Kind { Percent, Fraction }

    companion object {
        fun percent(value: Int): ProgressRingProgress = percent(value.toDouble())

        fun percent(value: Double): ProgressRingProgress = ProgressRingProgress(Kind.Percent, value)

        fun fraction(value: Double): ProgressRingProgress = ProgressRingProgress(Kind.Fraction, value)
    }
}
