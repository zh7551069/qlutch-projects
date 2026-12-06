package dev.qlutch.app.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import dev.qlutch.app.ui.KnowledgePack
import dev.qlutch.app.ui.PackLayout
import dev.qlutch.app.ui.PackOwner
import dev.qlutch.app.ui.ProgressRing
import dev.qlutch.app.ui.ProgressRingProgress
import dev.qlutch.app.ui.knowledgePackMeta

internal const val PACK_BAR_DEFAULT = "#6C5CE7"

/**
 * Design-pixel ring specs at width 390. Callers convert diameter and stroke
 * once, then pass the logical pixels into [ProgressRing].
 */
internal object PackRingSpec {
    const val homeDiameter = 28f
    const val homeStroke = 3.1f
    val homeTrack = Color(0xFFE2E3E7)
    val homeProgress = Color(0xFF6C5CE7)
    const val mineDiameter = 36f
    const val mineStroke = 3.4f
    val mineTrack = Color(0xFFE4E8F5)
    val mineProgress = Color(0xFF00BFA6)
}

/** Subtitle for card-my-pack. The count is exam points, not practice sheets. */
internal fun examPointLabel(count: Long): String = knowledgePackMeta(count)

internal fun packBarColor(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(Color(0xFF6C5CE7))

/**
 * Shared「我的知识包」row. The row is [KnowledgePack]. The hollow ring is
 * optional: the old homepage leaves it unset, and pack-home passes the green spec.
 */
@Composable
internal fun MyPackCard(
    title: String,
    pointsLabel: String,
    bar: Color,
    progressPercent: Int,
    onOpen: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
    scale: Float = 1f,
    ringDiameter: Dp? = null,
    ringStroke: Dp? = null,
    ringTrack: Color? = null,
    ringProgress: Color? = null,
) {
    val diameter = ringDiameter
    val stroke = ringStroke
    val track = ringTrack
    val progress = ringProgress
    KnowledgePack(
        layout = PackLayout.ListRow,
        owner = PackOwner.Mine,
        title = title,
        meta = pointsLabel,
        accent = bar,
        onOpen = onOpen,
        onMenu = onMenu,
        progressPercent = progressPercent,
        progressRing = if (diameter != null && stroke != null && track != null && progress != null) {
            { percent ->
                ProgressRing(
                    progress = ProgressRingProgress.percent(percent),
                    diameter = diameter,
                    strokeWidth = stroke,
                    trackColor = track,
                    progressColor = progress,
                )
            }
        } else {
            null
        },
        modifier = modifier,
        scale = scale,
    )
}
