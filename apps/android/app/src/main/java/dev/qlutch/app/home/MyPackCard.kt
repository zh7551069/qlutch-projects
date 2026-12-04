package dev.qlutch.app.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.qlutch.app.R
import dev.qlutch.app.ui.ProgressRing
import dev.qlutch.app.ui.ProgressRingProgress

internal const val PACK_BAR_DEFAULT = "#6C5CE7"

private val cardShape = RoundedCornerShape(22.dp)
private val cardInk = Color(0xFF000000)
private val cardMeta = Color(0xFF64748B)
private val cardLine = Color(0xFFE1E8F0)
private val cardRegular = FontFamily(Font(R.font.noto_sans_sc_regular))
private val cardSemi = FontFamily(Font(R.font.noto_sans_sc_semibold, FontWeight.SemiBold))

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
internal fun examPointLabel(count: Long): String = "$count 考点"

internal fun packBarColor(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(Color(0xFF6C5CE7))

/**
 * Shared「我的知识包」card. Geometry is the 2026-12-03 card-my-pack export:
 * 22 radius, full-height 16-wide bar, 16/13 type, 11/16/8 padding, menu, ring.
 * The ring size and colors come from the caller. Home and pack-home pass
 * different specs.
 */
@Composable
internal fun MyPackCard(
    title: String,
    pointsLabel: String,
    bar: Color,
    progressPercent: Int,
    onOpen: () -> Unit,
    onMenu: () -> Unit,
    ringDiameter: Dp,
    ringStroke: Dp,
    ringTrack: Color,
    ringProgress: Color,
    modifier: Modifier = Modifier,
) {
    val openSource = remember { MutableInteractionSource() }
    val menuSource = remember { MutableInteractionSource() }
    Layout(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(Color.White)
            .border(1.dp, cardLine, cardShape)
            .clickable(interactionSource = openSource, indication = null, onClick = onOpen),
        content = {
            Box(Modifier.background(bar))
            Row(
                Modifier.padding(start = 16.dp, top = 11.dp, end = 8.dp, bottom = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        title,
                        color = cardInk,
                        fontFamily = cardSemi,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(pointsLabel, color = cardMeta, fontFamily = cardRegular, fontSize = 13.sp)
                }
                Column(
                    Modifier.width(maxOf(ringDiameter, 20.dp)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        Modifier
                            .size(20.dp)
                            .clickable(interactionSource = menuSource, indication = null, onClick = onMenu)
                            .semantics { contentDescription = "更多" },
                        contentAlignment = Alignment.Center,
                    ) {
                        MenuDots(Modifier.size(20.dp))
                    }
                    ProgressRing(
                        progress = ProgressRingProgress.percent(progressPercent),
                        diameter = ringDiameter,
                        strokeWidth = ringStroke,
                        trackColor = ringTrack,
                        progressColor = ringProgress,
                    )
                }
            }
        },
    ) { measurables, constraints ->
        val barWidth = 16.dp.roundToPx()
        val bodyWidth = (constraints.maxWidth - barWidth).coerceAtLeast(0)
        val body = measurables[1].measure(Constraints(bodyWidth, bodyWidth, 0, constraints.maxHeight))
        val stripe = measurables[0].measure(Constraints.fixed(barWidth, body.height))
        layout(constraints.maxWidth, body.height) {
            stripe.place(0, 0)
            body.place(barWidth, 0)
        }
    }
}

@Composable
private fun MenuDots(modifier: Modifier) {
    Canvas(modifier) {
        val radius = size.minDimension * (2.33f / 20f) / 2f
        val cx = size.width / 2f
        listOf(5f, 10f, 15f).forEach { mark ->
            drawCircle(cardInk, radius, Offset(cx, mark / 20f * size.height))
        }
    }
}
