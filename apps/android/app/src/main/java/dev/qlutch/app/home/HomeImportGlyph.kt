package dev.qlutch.app.home

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.qlutch.app.ui.PublicTone

/**
 * Home-import marks taken from design/bridge-export/home-20261130/svgs.
 * Numbers are design pixels inside the icon slot. The slot is already
 * multiplied by the page scale, so this file does not scale again.
 *
 * The plus is 1loa4ef: stroke 1.45833 on a 14 canvas, fitted into a
 * 13.12 by 13.13 box at offset 3.44 inside the 20 slot. Other circle
 * buttons keep the public plus stroke.
 */
internal data class SlotPoint(val x: Float, val y: Float)

internal sealed class GlyphOp {
    data class Move(val x: Float, val y: Float) : GlyphOp()
    data class Line(val x: Float, val y: Float) : GlyphOp()
    data class Cubic(
        val c1x: Float,
        val c1y: Float,
        val c2x: Float,
        val c2y: Float,
        val x: Float,
        val y: Float,
    ) : GlyphOp()
    data object Close : GlyphOp()
}

internal data class GlyphCircle(val cx: Float, val cy: Float, val r: Float)

internal data class GlyphPiece(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val viewWidth: Float,
    val viewHeight: Float,
    val stroke: Float,
    val ops: List<GlyphOp> = emptyList(),
    val circle: GlyphCircle? = null,
) {
    fun slotPoint(x: Float, y: Float): SlotPoint = SlotPoint(
        left + x / viewWidth * width,
        top + y / viewHeight * height,
    )

    fun strokeInSlot(): Float = stroke * ((width / viewWidth) + (height / viewHeight)) / 2f
}

internal data class HomeImportPlus(
    val slot: Float = 20f,
    val canvas: Float = 14f,
    val stroke: Float = 1.45833f,
    val displayWidth: Float = 13.12f,
    val displayHeight: Float = 13.13f,
    val offset: Float = 3.44f,
    val verticalX: Float = 6.5625f,
    val verticalStart: Float = 0.729156f,
    val verticalEnd: Float = 12.3958f,
    val horizontalY: Float = 6.56249f,
    val horizontalStart: Float = 0.729166f,
    val horizontalEnd: Float = 12.3958f,
) {
    fun mapX(viewX: Float): Float = offset + viewX * displayWidth / canvas

    fun mapY(viewY: Float): Float = offset + viewY * displayHeight / canvas

    fun strokeInSlot(): Float = stroke * ((displayWidth / canvas) + (displayHeight / canvas)) / 2f
}

internal object HomeImportGlyph {
    const val quickSlot = 18f
    val plus = HomeImportPlus()

    val file: List<GlyphPiece> = listOf(
        piece(1.08f, 10.08f, 15.83f, 6.83f, 16f, 7f, 2.33333f, trayPath()),
        piece(4.08f, 1.08f, 9.83f, 6.08f, 10f, 7f, 2.33333f, arrowUpPath()),
        piece(7.83f, 1.08f, 2.33f, 11.33f, 3f, 12f, 2.33333f, stemPath()),
    )

    val photo: List<GlyphPiece> = listOf(
        piece(1.9f, 4.6f, 14.2f, 10.6f, 15f, 11f, 1.6f, cameraBodyPath()),
        piece(5.95f, 2.8f, 6.1f, 3.4f, 7f, 4f, 1.6f, cameraTopPath()),
        piece(
            6.04f,
            6.94f,
            5.92f,
            5.92f,
            6f,
            6f,
            1.6f,
            circle = GlyphCircle(2.96f, 2.96f, 2.16f),
        ),
    )

    /** Down chevron. The 16 box sits at (0, 0) of the 18 slot, so the graphic offset is already in slot space. */
    val more: List<GlyphPiece> = listOf(
        piece(3.2f, 5.4f, 9.6f, 5.6f, 10f, 6f, 1.6f, chevronDownPath()),
    )
}

internal enum class HomeQuickIcon { File, Photo, More }

@Composable
internal fun HomeImportPlusMark(modifier: Modifier = Modifier, tint: Color = PublicTone.navy) {
    Canvas(modifier) { drawHomePlus(HomeImportGlyph.plus, tint) }
}

@Composable
internal fun HomeQuickIconMark(kind: HomeQuickIcon, modifier: Modifier = Modifier, tint: Color = PublicTone.navy) {
    val pieces = when (kind) {
        HomeQuickIcon.File -> HomeImportGlyph.file
        HomeQuickIcon.Photo -> HomeImportGlyph.photo
        HomeQuickIcon.More -> HomeImportGlyph.more
    }
    Canvas(modifier) { drawHomeGlyph(pieces, HomeImportGlyph.quickSlot, tint) }
}

private fun DrawScope.drawHomePlus(spec: HomeImportPlus, tint: Color) {
    val unit = size.minDimension / spec.slot
    val stroke = spec.strokeInSlot() * unit
    drawLine(
        tint,
        Offset(spec.mapX(spec.verticalX) * unit, spec.mapY(spec.verticalStart) * unit),
        Offset(spec.mapX(spec.verticalX) * unit, spec.mapY(spec.verticalEnd) * unit),
        stroke,
        StrokeCap.Round,
    )
    drawLine(
        tint,
        Offset(spec.mapX(spec.horizontalStart) * unit, spec.mapY(spec.horizontalY) * unit),
        Offset(spec.mapX(spec.horizontalEnd) * unit, spec.mapY(spec.horizontalY) * unit),
        stroke,
        StrokeCap.Round,
    )
}

private fun DrawScope.drawHomeGlyph(pieces: List<GlyphPiece>, slot: Float, tint: Color) {
    val unit = size.minDimension / slot
    for (piece in pieces) {
        val sx = piece.width / piece.viewWidth
        val sy = piece.height / piece.viewHeight
        fun mx(x: Float) = (piece.left + x * sx) * unit
        fun my(y: Float) = (piece.top + y * sy) * unit
        val stroke = Stroke(piece.strokeInSlot() * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val circle = piece.circle
        if (circle != null) {
            val rx = circle.r * sx * unit
            val ry = circle.r * sy * unit
            val cx = mx(circle.cx)
            val cy = my(circle.cy)
            drawOval(tint, Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f), style = stroke)
            continue
        }
        val path = Path()
        for (op in piece.ops) {
            when (op) {
                is GlyphOp.Move -> path.moveTo(mx(op.x), my(op.y))
                is GlyphOp.Line -> path.lineTo(mx(op.x), my(op.y))
                is GlyphOp.Cubic -> path.cubicTo(mx(op.c1x), my(op.c1y), mx(op.c2x), my(op.c2y), mx(op.x), my(op.y))
                GlyphOp.Close -> path.close()
            }
        }
        drawPath(path, tint, style = stroke)
    }
}

private fun piece(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    viewWidth: Float,
    viewHeight: Float,
    stroke: Float,
    ops: List<GlyphOp> = emptyList(),
    circle: GlyphCircle? = null,
) = GlyphPiece(left, top, width, height, viewWidth, viewHeight, stroke, ops, circle)

private class GlyphPath {
    private val ops = mutableListOf<GlyphOp>()
    fun move(x: Float, y: Float) = apply { ops += GlyphOp.Move(x, y) }
    fun line(x: Float, y: Float) = apply { ops += GlyphOp.Line(x, y) }
    fun cubic(c1x: Float, c1y: Float, c2x: Float, c2y: Float, x: Float, y: Float) = apply {
        ops += GlyphOp.Cubic(c1x, c1y, c2x, c2y, x, y)
    }
    fun close() = apply { ops += GlyphOp.Close }
    fun build(): List<GlyphOp> = ops.toList()
}

private fun trayPath() = GlyphPath()
    .move(14.6667f, 1.16666f)
    .line(14.6667f, 4.16666f)
    .cubic(14.6667f, 4.56448f, 14.5086f, 4.94601f, 14.2273f, 5.22732f)
    .cubic(13.946f, 5.50862f, 13.5645f, 5.66666f, 13.1667f, 5.66666f)
    .line(2.66667f, 5.66666f)
    .cubic(2.26884f, 5.66666f, 1.88731f, 5.50862f, 1.60601f, 5.22732f)
    .cubic(1.3247f, 4.94601f, 1.16667f, 4.56448f, 1.16667f, 4.16666f)
    .line(1.16667f, 1.16666f)
    .build()

private fun arrowUpPath() = GlyphPath()
    .move(8.66667f, 4.91666f)
    .line(4.91667f, 1.16666f)
    .line(1.16667f, 4.91666f)
    .build()

private fun stemPath() = GlyphPath()
    .move(1.16667f, 1.16666f)
    .line(1.16667f, 10.1667f)
    .build()

private fun cameraBodyPath() = GlyphPath()
    .move(2.6f, 0.799988f)
    .line(11.6f, 0.799988f)
    .cubic(12.5941f, 0.799988f, 13.4f, 1.60588f, 13.4f, 2.59999f)
    .line(13.4f, 7.99999f)
    .cubic(13.4f, 8.9941f, 12.5941f, 9.79999f, 11.6f, 9.79999f)
    .line(2.6f, 9.79999f)
    .cubic(1.60589f, 9.79999f, 0.800003f, 8.9941f, 0.800003f, 7.99999f)
    .line(0.800003f, 2.59999f)
    .cubic(0.800003f, 1.60588f, 1.60589f, 0.799988f, 2.6f, 0.799988f)
    .close()
    .build()

private fun cameraTopPath() = GlyphPath()
    .move(0.800201f, 2.60419f)
    .line(1.4302f, 1.16419f)
    .cubic(1.52267f, 1.03939f, 1.64587f, 0.940642f, 1.78781f, 0.877558f)
    .cubic(1.92975f, 0.814473f, 2.0856f, 0.789198f, 2.2402f, 0.80419f)
    .line(3.8602f, 0.80419f)
    .cubic(4.03278f, 0.807051f, 4.2009f, 0.859478f, 4.34451f, 0.955221f)
    .cubic(4.48813f, 1.05096f, 4.60118f, 1.18599f, 4.6702f, 1.34419f)
    .line(5.3002f, 2.60419f)
    .build()

private fun chevronDownPath() = GlyphPath()
    .move(0.799988f, 0.799988f)
    .line(4.79999f, 4.79999f)
    .line(8.79999f, 0.799988f)
    .build()
