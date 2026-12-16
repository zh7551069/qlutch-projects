package cn.com.qlutch.app.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import cn.com.qlutch.app.ui.KnowledgePack
import cn.com.qlutch.app.ui.PackLayout
import cn.com.qlutch.app.ui.PackMenuAction
import cn.com.qlutch.app.ui.PackOwner
import cn.com.qlutch.app.ui.knowledgePackMeta

internal const val PACK_BAR_DEFAULT = "#6C5CE7"

/**
 * Hollow-ring specs at width 390. [ProgressRing] still owns this geometry.
 * Knowledge-pack rows do not pass these into the card.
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
 * Shared「我的知识包」row. Forwards to [KnowledgePack] ListRow + Mine.
 * The faceted ring is drawn inside that card from [progressPercent].
 */
@Composable
internal fun MyPackCard(
    title: String,
    pointsLabel: String,
    bar: Color,
    progressPercent: Int,
    onOpen: () -> Unit,
    onMenuAction: (PackMenuAction) -> Unit = {},
    modifier: Modifier = Modifier,
    cornerRadius: Float? = null,
    scale: Float = 1f,
) {
    KnowledgePack(
        layout = PackLayout.ListRow,
        owner = PackOwner.Mine,
        title = title,
        meta = pointsLabel,
        accent = bar,
        onOpen = onOpen,
        onMenuAction = onMenuAction,
        progressPercent = progressPercent,
        modifier = modifier,
        cornerRadius = cornerRadius,
        scale = scale,
    )
}
