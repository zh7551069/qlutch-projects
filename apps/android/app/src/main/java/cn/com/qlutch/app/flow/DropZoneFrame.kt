package cn.com.qlutch.app.flow

/**
 * P04 drop zone, layers 34:143 and 43:170.
 * Bridge HTML is 358×190, radius 24, gap 16, and no fill. The export omits the
 * stroke. The locked stroke sits inside that frame: 1.5, #E1E8F0, dash 6/6.
 * A centered stroke is inset by half its width so the outer edge stays on the
 * 358×190 outline and a rounded clip cannot cut it.
 */
internal object DropZoneFrame {
    const val WIDTH_DP = 358
    const val HEIGHT_DP = 190
    const val RADIUS_DP = 24.0
    const val STROKE_DP = 1.5
    const val DASH_ON_DP = 6.0
    const val DASH_OFF_DP = 6.0
    const val COLOR = 0xFFE1E8F0

    fun centerlineInsetDp(strokeDp: Double = STROKE_DP): Double = strokeDp / 2.0

    fun centerlineRadiusDp(
        outerRadiusDp: Double = RADIUS_DP,
        strokeDp: Double = STROKE_DP,
    ): Double = (outerRadiusDp - centerlineInsetDp(strokeDp)).coerceAtLeast(0.0)
}
