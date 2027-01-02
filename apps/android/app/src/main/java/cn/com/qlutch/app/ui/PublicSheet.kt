package cn.com.qlutch.app.ui

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import kotlin.math.min
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.border

/**
 * Full-screen scrim and bottom sheet from「01 遮罩与底部半弹」.
 * Page width is read once: scale = min(contentWidth, 430) / 390.
 * Design pixels on this shell are multiplied by that scale and nothing else.
 * Scrim fill stays #0F172A at 40%. Appear only changes the scrim layer opacity.
 */
internal object PublicSheetSpec {
    const val SCRIM_MS = 200
    const val SHEET_MS = 240
    const val SETTLE_MS = 240L
    const val CANVAS_HEIGHT = 844f
    const val WIDTH = 390f
    const val RADIUS = 32f
    const val PAD_TOP = 16f
    const val PAD_X = 20f
    const val PAD_BOTTOM = 24f
    const val HEADER = 44f
    const val CLOSE = 40f
    const val CLOSE_LEFT = 310f
    const val CLOSE_TOP = 4f
    const val SCRIM = 0x660F172A
    const val SHADOW_Y = -6f
    const val SHADOW_BLUR = 20f
    const val SHADOW_ALPHA = 0.14f
    const val HAIRLINE_BLUR = 4f
    const val HAIRLINE_SPREAD = 1f
    const val HAIRLINE_ALPHA = 0.09f
    const val EASE_X1 = 0.25f
    const val EASE_Y1 = 0.1f
    const val EASE_X2 = 0.25f
    const val EASE_Y2 = 1f
    const val SHEET_X1 = 0.2f
    const val SHEET_Y1 = 0.8f
    const val SHEET_X2 = 0.2f
    const val SHEET_Y2 = 1f
}

internal fun cubicBezierEase(t: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
    val clamped = if (t < 0f) 0f else if (t > 1f) 1f else t
    if (clamped <= 0f) return 0f
    if (clamped >= 1f) return 1f
    var lo = 0f
    var hi = 1f
    var u = clamped
    repeat(24) {
        u = (lo + hi) / 2f
        val x = sampleBezier(u, x1, x2)
        if (x < clamped) lo = u else hi = u
    }
    return sampleBezier((lo + hi) / 2f, y1, y2)
}

private fun sampleBezier(u: Float, p1: Float, p2: Float): Float {
    val inv = 1f - u
    return 3f * inv * inv * u * p1 + 3f * inv * u * u * p2 + u * u * u
}

/** Layer opacity of the scrim. The fill stays 40% navy. Reduced motion is already at rest. */
internal fun publicScrimLayerAlpha(elapsedMs: Long, reduceMotion: Boolean): Float {
    if (reduceMotion || elapsedMs >= PublicSheetSpec.SCRIM_MS) return 1f
    if (elapsedMs <= 0L) return 0f
    return cubicBezierEase(
        elapsedMs.toFloat() / PublicSheetSpec.SCRIM_MS,
        PublicSheetSpec.EASE_X1,
        PublicSheetSpec.EASE_Y1,
        PublicSheetSpec.EASE_X2,
        PublicSheetSpec.EASE_Y2,
    )
}

/** 1 = translated down by the sheet's own height, 0 = resting on the bottom edge. */
internal fun publicSheetTravel(elapsedMs: Long, reduceMotion: Boolean): Float {
    if (reduceMotion || elapsedMs >= PublicSheetSpec.SHEET_MS) return 0f
    if (elapsedMs <= 0L) return 1f
    val eased = cubicBezierEase(
        elapsedMs.toFloat() / PublicSheetSpec.SHEET_MS,
        PublicSheetSpec.SHEET_X1,
        PublicSheetSpec.SHEET_Y1,
        PublicSheetSpec.SHEET_X2,
        PublicSheetSpec.SHEET_Y2,
    )
    return 1f - eased
}

internal fun publicSheetMaxHeight(contentWidthDp: Float, viewportHeightDp: Float): Float {
    val canvas = PublicSheetSpec.CANVAS_HEIGHT * publicContentScale(contentWidthDp)
    val viewport = if (viewportHeightDp.isFinite() && viewportHeightDp > 0f) viewportHeightDp else canvas
    return min(canvas, viewport)
}

/**
 * TallFlowCard visible height: viewport minus top inset 80×(width/390).
 * Kept for callers that still align to the old top-inset tall card.
 */
internal fun tallFlowVisibleHeight(contentWidthDp: Float, viewportHeightDp: Float): Float {
    val width = if (contentWidthDp.isFinite() && contentWidthDp > 0f) contentWidthDp else PublicSheetSpec.WIDTH
    val scale = width / PublicSheetSpec.WIDTH
    val viewport = if (viewportHeightDp.isFinite() && viewportHeightDp > 0f) viewportHeightDp else 0f
    return (viewport - 80f * scale).coerceAtLeast(0f)
}

/** Screen-relative height cap (default 80% of viewport). */
internal fun publicSheetScreenCapHeight(viewportHeightDp: Float, fraction: Float = 0.8f): Float {
    val viewport = if (viewportHeightDp.isFinite() && viewportHeightDp > 0f) viewportHeightDp else 0f
    val frac = if (fraction.isFinite() && fraction > 0f) fraction else 0.8f
    return (viewport * frac).coerceAtLeast(0f)
}

/**
 * Clamp sheet height. Optional [heightCapDp] caps the ceiling (e.g. 80% screen for PackPick).
 * Optional [minHeightDp] floors the sheet but never raises max above the ceiling.
 */
internal fun publicSheetClampHeight(
    contentWidthDp: Float,
    viewportHeightDp: Float,
    minHeightDp: Float?,
    heightCapDp: Float? = null,
): Pair<Float?, Float> {
    val baseMax = publicSheetMaxHeight(contentWidthDp, viewportHeightDp)
    val viewport = if (viewportHeightDp.isFinite() && viewportHeightDp > 0f) viewportHeightDp else baseMax
    val ceiling = if (heightCapDp != null && heightCapDp.isFinite() && heightCapDp > 0f) {
        min(baseMax, min(heightCapDp, viewport))
    } else {
        baseMax
    }
    if (minHeightDp == null || !minHeightDp.isFinite() || minHeightDp <= 0f) {
        return null to ceiling
    }
    val minH = minHeightDp.coerceAtMost(ceiling)
    return minH to ceiling.coerceAtLeast(minH)
}

@Composable
internal fun PublicScrim(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissEnabled: Boolean = true,
    reduceMotion: Boolean = false,
) {
    val elapsed = rememberPublicSheetClock(reduceMotion)
    val layer = publicScrimLayerAlpha(elapsed, reduceMotion)
    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer { alpha = layer }
            .background(if (qlutchDarkActive()) QlutchDarkTheme.scrim.copy(alpha = 0.4f) else Color(PublicSheetSpec.SCRIM))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (dismissEnabled) onDismiss() },
            ),
    )
}

@Composable
internal fun PublicSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissOnScrim: Boolean = true,
    reduceMotion: Boolean = false,
    onClose: (() -> Unit)? = null,
    /** 仅学习材料入口分享弹框使用统一关闭样式；默认关闭保持原样。 */
    useMaterialsClose: Boolean = false,
    title: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    bottomInset: Dp = 0.dp,
    /** Optional floor so a short body can keep a taller sheet; never raises max above [heightCap]/ceiling. */
    minHeight: Dp? = null,
    /** Optional ceiling (e.g. 80% screen). Caps below the normal canvas max. Named heightCap to avoid shadowing BoxWithConstraints.maxHeight. */
    heightCap: Dp? = null,
    /** Optional horizontal padding override for full-bleed content (e.g. section bars to the sheet edges). Null keeps the design PAD_X. */
    horizontalPadding: Dp? = null,
    content: @Composable () -> Unit,
) {
    val elapsed = rememberPublicSheetClock(reduceMotion)
    val travel = publicSheetTravel(elapsed, reduceMotion)
    val scrim = publicScrimLayerAlpha(elapsed, reduceMotion)
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
        val scale = publicContentScale(maxWidth.value)
        val (minSheet, maxSheet) = publicSheetClampHeight(
            maxWidth.value,
            maxHeight.value,
            minHeight?.value,
            heightCap?.value,
        )
        val shape = RoundedCornerShape(
            topStart = designDp(PublicSheetSpec.RADIUS, scale),
            topEnd = designDp(PublicSheetSpec.RADIUS, scale),
            bottomEnd = 0.dp,
            bottomStart = 0.dp,
        )
        val showHeader = title != null || onClose != null
        val hPad = horizontalPadding ?: designDp(PublicSheetSpec.PAD_X, scale)
        val expandBody = minSheet != null
        // With a footer, the body must yield space to it even when no minHeight is set.
        // weight(fill = false) caps the scroll body at the space left after header and footer,
        // but lets it shrink to its content, so a short sheet still hugs its content.
        val reserveFooter = !expandBody && footer != null
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = scrim }
                .background(if (qlutchDarkActive()) QlutchDarkTheme.scrim.copy(alpha = 0.4f) else Color(PublicSheetSpec.SCRIM))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { if (dismissOnScrim) onDismiss() },
                ),
        )
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomInset)
                .width(designDp(PublicSheetSpec.WIDTH, scale))
                .then(
                    if (minSheet != null) Modifier.heightIn(min = minSheet.dp, max = maxSheet.dp)
                    else Modifier.heightIn(max = maxSheet.dp),
                )
                .sheetTravel(travel)
                .sheetShadows(shape, scale)
                .clip(shape)
                .background(qlutchSurface())
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(
                    start = hPad,
                    end = hPad,
                    top = designDp(PublicSheetSpec.PAD_TOP, scale),
                    bottom = designDp(PublicSheetSpec.PAD_BOTTOM, scale),
                ),
        ) {
            if (showHeader) {
                PublicSheetHeader(scale, onClose, title, hPad, useMaterialsClose)
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .then(
                        when {
                            expandBody -> Modifier.weight(1f, fill = true)
                            reserveFooter -> Modifier.weight(1f, fill = false)
                            else -> Modifier
                        },
                    )
                    .verticalScroll(rememberScrollState()),
            ) {
                content()
            }
            if (footer != null) {
                footer()
            }
        }
    }
}

@Composable
private fun PublicSheetHeader(
    scale: Float,
    onClose: (() -> Unit)?,
    title: (@Composable () -> Unit)?,
    horizontalPadding: Dp,
    useMaterialsClose: Boolean = false,
) {
    // 默认关闭：距弹层右边缘 PAD_X。学习材料统一关闭：42 圆放在稿面 x=331。
    val closeAbsLeft = if (useMaterialsClose) 331f else (PublicSheetSpec.WIDTH - PublicSheetSpec.PAD_X - PublicSheetSpec.CLOSE)
    val closeLeft = designDp(closeAbsLeft, scale) - horizontalPadding
    Box(
        Modifier
            .fillMaxWidth()
            .height(designDp(PublicSheetSpec.HEADER, scale)),
    ) {
        if (title != null) {
            Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                title()
            }
        }
        if (onClose != null) {
            if (useMaterialsClose) {
                MaterialsUnifiedCloseButton(
                    scale = scale,
                    onClick = onClose,
                    modifier = Modifier.offset(
                        x = closeLeft,
                        y = designDp(PublicSheetSpec.CLOSE_TOP, scale),
                    ),
                )
            } else {
                CircleIconButton(
                    onClick = onClose,
                    modifier = Modifier.offset(
                        x = closeLeft,
                        y = designDp(PublicSheetSpec.CLOSE_TOP, scale),
                    ),
                    scale = scale,
                    icon = { CircleIconMark(CircleIconKind.Close, Modifier.fillMaxSize()) },
                )
            }
        }
    }
}

@Composable
private fun rememberPublicSheetClock(reduceMotion: Boolean): Long {
    var elapsed by remember(reduceMotion) {
        mutableLongStateOf(if (reduceMotion) PublicSheetSpec.SETTLE_MS else 0L)
    }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            elapsed = PublicSheetSpec.SETTLE_MS
            return@LaunchedEffect
        }
        val origin = SystemClock.uptimeMillis()
        while (true) {
            val next = SystemClock.uptimeMillis() - origin
            if (next >= PublicSheetSpec.SETTLE_MS) {
                elapsed = PublicSheetSpec.SETTLE_MS
                break
            }
            elapsed = next
            withFrameNanos { }
        }
    }
    return elapsed
}

private fun Modifier.sheetTravel(travel: Float): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height) {
        placeable.placeWithLayer(0, 0) {
            translationY = placeable.height * travel
            alpha = 1f
        }
    }
}

private fun Modifier.sheetShadows(shape: Shape, scale: Float): Modifier = this
    .dropShadow(
        shape,
        Shadow(
            radius = designDp(PublicSheetSpec.SHADOW_BLUR, scale),
            spread = 0.dp,
            offset = DpOffset(0.dp, designDp(PublicSheetSpec.SHADOW_Y, scale)),
            color = PublicTone.navy,
            alpha = PublicSheetSpec.SHADOW_ALPHA,
        ),
    )
    .dropShadow(
        shape,
        Shadow(
            radius = designDp(PublicSheetSpec.HAIRLINE_BLUR, scale),
            spread = designDp(PublicSheetSpec.HAIRLINE_SPREAD, scale),
            offset = DpOffset(0.dp, 0.dp),
            color = PublicTone.navy,
            alpha = PublicSheetSpec.HAIRLINE_ALPHA,
        ),
    )

/**
 * 添加表情半屏弹框（复用 PublicSheet）：横排可选表情，点选回传 [onPick]。
 * [reactions] 为可选项（先只配已有表情）。
 */
@Composable
internal fun MomentReactionSheet(
    reactions: List<PublicRaster>,
    onDismiss: () -> Unit,
    onPick: (PublicRaster) -> Unit,
    scale: Float = 1f,
) {
    val d = { px: Float -> designDp(px, scale) }
    PublicSheet(
        onDismiss = onDismiss,
        title = { Text("添加表情", style = publicText(16f * scale, qlutchInk(PublicTone.ink), PublicBold)) },
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = d(16f), vertical = d(8f)),
            horizontalArrangement = Arrangement.spacedBy(d(12f)),
        ) {
            reactions.forEach { asset ->
                Box(
                    Modifier
                        .size(d(48f))
                        .clip(RoundedCornerShape(d(24f)))
                        .background(qlutchSurface())
                        .border(d(1.5f), qlutchBorder(PublicTone.line), RoundedCornerShape(d(24f)))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onPick(asset) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    PublicRasterImage(asset, Modifier.size(d(32f)))
                }
            }
        }
    }
}
