package dev.qlutch.app.ui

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
import androidx.compose.ui.graphics.Path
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
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.qlutch.app.R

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
        Canvas(Modifier.matchParentSize()) {
            val model = FacetedProgressRingMath.project(progress, size.minDimension)
            for (face in model.faces) {
                if (face.points.size < 3) continue
                val path = Path()
                path.moveTo(face.points[0].x, face.points[0].y)
                for (index in 1 until face.points.size) {
                    path.lineTo(face.points[index].x, face.points[index].y)
                }
                path.close()
                drawPath(path, Color(face.argb))
            }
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
