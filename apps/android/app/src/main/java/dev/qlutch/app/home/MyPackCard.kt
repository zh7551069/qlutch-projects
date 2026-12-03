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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.qlutch.app.R

internal const val PACK_BAR_DEFAULT = "#6C5CE7"

private val cardShape = RoundedCornerShape(22.dp)
private val cardInk = Color(0xFF000000)
private val cardMeta = Color(0xFF64748B)
private val cardLine = Color(0xFFE1E8F0)
private val ringTrack = Color(0xFFE2E8F0)
private val cardRegular = FontFamily(Font(R.font.noto_sans_sc_regular))
private val cardSemi = FontFamily(Font(R.font.noto_sans_sc_semibold, FontWeight.SemiBold))

/** Subtitle for card-my-pack. The count is exam points, not practice sheets. */
internal fun examPointLabel(count: Long): String = "$count 考点"

internal fun packBarColor(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(Color(0xFF6C5CE7))

/**
 * Shared「我的知识包」card. Geometry is the 2026-12-03 card-my-pack export:
 * 22 radius, full-height 16-wide bar, 16/13 type, 11/16/8 padding, menu, ring.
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
                    Modifier.width(28.dp),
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
                    ProgressRing(progressPercent, bar, Modifier.size(28.dp))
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

@Composable
private fun ProgressRing(percent: Int, color: Color, modifier: Modifier) {
    val clamped = percent.coerceIn(0, 100)
    Canvas(modifier) {
        val stroke = 2.5.dp.toPx()
        val outer = size.minDimension * (23.7f / 28f)
        val diameter = (outer - stroke).coerceAtLeast(1f)
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val arc = Size(diameter, diameter)
        if (clamped >= 100) {
            drawArc(color, 0f, 360f, false, topLeft, arc, style = Stroke(stroke, cap = StrokeCap.Butt))
        } else {
            drawArc(ringTrack, 0f, 360f, false, topLeft, arc, style = Stroke(stroke, cap = StrokeCap.Butt))
            if (clamped > 0) {
                drawArc(color, -90f, clamped / 100f * 360f, false, topLeft, arc, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
    }
}
