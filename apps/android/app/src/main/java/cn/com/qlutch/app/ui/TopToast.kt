package cn.com.qlutch.app.ui

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.withFrameNanos
import cn.com.qlutch.app.R
import cn.com.qlutch.app.splash.ReduceMotion

/**
 * Process-wide toast. Login success starts a new activity; the notice stays
 * here so the next screen keeps the same clock.
 */
internal object TopToastCenter {
    private val board = TopToastBoard()
    private val main = Handler(Looper.getMainLooper())
    var revision by androidx.compose.runtime.mutableIntStateOf(0)
        private set
    var anchor by androidx.compose.runtime.mutableStateOf(TopToastAnchor.TopBar)
    var laidOutHeightDesign by androidx.compose.runtime.mutableFloatStateOf(TopToastLogic.ONE_LINE)
        private set
    val current: TopToastNotice?
        get() = board.current

    fun reportHeight(designPx: Float) {
        if (designPx.isFinite() && designPx > 0f && designPx != laidOutHeightDesign) {
            laidOutHeightDesign = designPx
        }
    }

    fun show(signal: TopToastSignal) {
        val run = {
            board.show(signal, SystemClock.elapsedRealtime())
            revision += 1
        }
        if (Looper.myLooper() == Looper.getMainLooper()) run() else main.post(run)
    }

    fun show(message: String, kind: TopToastKind, manual: Boolean = false) {
        val mode = if (manual) TopToastMode.Manual else TopToastMode.Auto
        show(TopToastSignal(kind, message, mode))
    }

    fun dismiss(id: Long) {
        val run = {
            board.dismiss(id)
            revision += 1
        }
        if (Looper.myLooper() == Looper.getMainLooper()) run() else main.post(run)
    }

    fun dismissIfDue(nowMs: Long, reduceMotion: Boolean) {
        val before = board.current?.id
        board.dismissIfDue(nowMs, reduceMotion)
        if (board.current?.id != before) revision += 1
    }
}

internal fun showCapsule(message: String) {
    val signal = capsuleToast(message) ?: return
    TopToastCenter.show(signal)
}

@Composable
internal fun QlutchSurface(content: @Composable () -> Unit) {
    // 临时整页反色，只用于已购买且开关打开时让整个应用变色。不是已确认的深色配色。
    val dark = cn.com.qlutch.app.shell.DarkModeCenter.active
    val invert = if (!dark) Modifier else Modifier.graphicsLayer {
        compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
        colorFilter = androidx.compose.ui.graphics.ColorFilter.colorMatrix(
            androidx.compose.ui.graphics.ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            ),
        )
    }
    Box(Modifier.fillMaxSize().then(invert)) {
        content()
        TopToastHost()
    }
}

@Composable
internal fun TopToastHost() {
    val revision = TopToastCenter.revision
    val notice = if (revision >= 0) TopToastCenter.current else null
    if (notice == null) return
    val context = LocalContext.current
    val reduce = remember(notice.id) { ReduceMotion.isEnabled(context) }
    val scale = topToastScale(LocalConfiguration.current.screenWidthDp.toFloat())
    val density = LocalDensity.current
    val topInset = with(density) {
        WindowInsets.safeDrawing.only(WindowInsetsSides.Top).getTop(this).toDp()
    }
    val chrome = topToastChrome(TopToastCenter.anchor)
    Box(
        Modifier
            .fillMaxSize()
            .padding(top = topInset + topToastPx(chrome, scale).dp)
            .clipToBounds(),
    ) {
        TopToastCard(
            notice = notice,
            scale = scale,
            reduceMotion = reduce,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = topToastPx(TopToastLogic.TOP_GAP, scale).dp),
        )
    }
}

@Composable
private fun TopToastCard(
    notice: TopToastNotice,
    scale: Float,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    var heightPx by remember(notice.id) { mutableIntStateOf(0) }
    var now by remember(notice.id) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(notice.id, reduceMotion) {
        val appear = if (reduceMotion) TopToastLogic.REDUCE_FADE_MS else TopToastLogic.APPEAR_MS
        while (true) {
            val clock = SystemClock.elapsedRealtime()
            now = clock
            val hideAt = topToastHideAt(notice.shownAtMs, reduceMotion)
            if (notice.mode == TopToastMode.Auto && clock >= hideAt) {
                TopToastCenter.dismissIfDue(clock, reduceMotion)
                return@LaunchedEffect
            }
            if (clock < notice.shownAtMs + appear) {
                withFrameNanos { }
            } else if (notice.mode == TopToastMode.Manual) {
                return@LaunchedEffect
            } else {
                kotlinx.coroutines.delay((hideAt - clock).coerceAtLeast(1L))
            }
        }
    }
    val heightDesign = if (heightPx > 0) heightPx / (scale * density.density) else TopToastLogic.ONE_LINE
    val frame = topToastFrame(now - notice.shownAtMs, heightDesign, reduceMotion)
    val translationPx = topToastPx(frame.translationDesign, scale) * density.density
    val shape = RoundedCornerShape(topToastPx(TopToastLogic.RADIUS, scale).dp)
    val ink = Color(TopToastLogic.INK)
    Row(
        modifier
            .widthIn(max = topToastBarMax(scale).dp)
            .onSizeChanged {
                heightPx = it.height
                val design = it.height / (scale * density.density)
                TopToastCenter.reportHeight(design)
            }
            .graphicsLayer {
                translationY = translationPx
                alpha = frame.alpha
            }
            .dropShadow(
                shape,
                Shadow(
                    radius = topToastPx(TopToastLogic.SHADOW_BLUR, scale).dp,
                    color = Color(TopToastLogic.SHADOW),
                    offset = DpOffset(0.dp, topToastPx(TopToastLogic.SHADOW_Y, scale).dp),
                    alpha = TopToastLogic.SHADOW_ALPHA,
                ),
            )
            .background(Color.White, shape)
            .clip(shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .padding(
                start = topToastPx(TopToastLogic.PAD_START, scale).dp,
                end = topToastPx(TopToastLogic.PAD_END, scale).dp,
                top = topToastPx(TopToastLogic.PAD_TOP, scale).dp,
                bottom = topToastPx(TopToastLogic.PAD_BOTTOM, scale).dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TopToastBadge(notice.kind, scale)
        Text(
            notice.message,
            modifier = Modifier
                .padding(start = topToastPx(TopToastLogic.ICON_GAP, scale).dp)
                .widthIn(max = topToastTextMax(scale, notice.mode == TopToastMode.Manual).dp)
                .semantics { contentDescription = notice.message },
            style = TextStyle(
                color = ink,
                fontFamily = FontFamily(Font(R.font.noto_sans_sc_extrabold, FontWeight.ExtraBold)),
                fontWeight = FontWeight.ExtraBold,
                fontSize = topToastPx(TopToastLogic.FONT, scale).sp,
                lineHeight = topToastPx(TopToastLogic.LINE, scale).sp,
                textAlign = TextAlign.Start,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
        if (notice.mode == TopToastMode.Manual) {
            Box(
                Modifier
                    .padding(start = topToastPx(TopToastLogic.ICON_GAP, scale).dp)
                    .size(topToastPx(TopToastLogic.CLOSE, scale).dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = frame.settled,
                        role = Role.Button,
                        onClick = { TopToastCenter.dismiss(notice.id) },
                    )
                    .semantics { contentDescription = "关闭" },
            ) {
                TopToastClose(scale)
            }
        }
    }
}

@Composable
private fun TopToastBadge(kind: TopToastKind, scale: Float) {
    val fill = when (kind) {
        TopToastKind.Success -> Color(TopToastLogic.SUCCESS_BADGE)
        TopToastKind.Error -> Color(TopToastLogic.ERROR_BADGE)
        TopToastKind.Warning -> Color(TopToastLogic.WARNING_BADGE)
    }
    val glyph = topToastPx(TopToastLogic.GLYPH, scale).dp
    Box(
        Modifier
            .size(topToastPx(TopToastLogic.BADGE, scale).dp)
            .clip(RoundedCornerShape(topToastPx(TopToastLogic.BADGE_RADIUS, scale).dp))
            .background(fill),
        contentAlignment = Alignment.Center,
    ) {
        // Bridge draws the path inside a 14 box that is centered in the 22 badge.
        // The left/top numbers are inside that box, not from the badge origin.
        Box(Modifier.size(glyph)) {
            when (kind) {
                TopToastKind.Success -> TopToastMark(
                    scale = scale,
                    data = TopToastLogic.CHECK_PATH,
                    viewWidth = 10f,
                    viewHeight = 8f,
                    left = 2.3f,
                    top = 3.76f,
                    width = 9.4f,
                    height = 7.07f,
                    stroke = TopToastLogic.CHECK_STROKE,
                    fill = false,
                    color = Color.White,
                )
                TopToastKind.Error -> TopToastMark(
                    scale = scale,
                    data = TopToastLogic.X_PATH,
                    viewWidth = 11f,
                    viewHeight = 11f,
                    left = 1.86f,
                    top = 1.86f,
                    width = 10.28f,
                    height = 10.28f,
                    stroke = TopToastLogic.X_STROKE,
                    fill = true,
                    color = Color.White,
                )
                TopToastKind.Warning -> TopToastMark(
                    scale = scale,
                    data = TopToastLogic.WARNING_PATH,
                    viewWidth = 14f,
                    viewHeight = 12f,
                    left = 0.43f,
                    top = 0.87f,
                    width = 13.14f,
                    height = 11.83f,
                    stroke = TopToastLogic.WARNING_STROKE,
                    fill = true,
                    color = Color(TopToastLogic.INK),
                )
            }
        }
    }
}

@Composable
private fun TopToastClose(scale: Float) {
    Box(Modifier.size(topToastPx(TopToastLogic.CLOSE, scale).dp)) {
        TopToastMark(
            scale = scale,
            data = TopToastLogic.CLOSE_A_PATH,
            viewWidth = 10f,
            viewHeight = 10f,
            left = 3.25f,
            top = 3.25f,
            width = 9.5f,
            height = 9.5f,
            stroke = TopToastLogic.CLOSE_STROKE,
            fill = false,
            color = Color(TopToastLogic.INK),
        )
        TopToastMark(
            scale = scale,
            data = TopToastLogic.CLOSE_B_PATH,
            viewWidth = 10f,
            viewHeight = 10f,
            left = 3.25f,
            top = 3.25f,
            width = 9.5f,
            height = 9.5f,
            stroke = TopToastLogic.CLOSE_STROKE,
            fill = false,
            color = Color(TopToastLogic.INK),
        )
    }
}

@Composable
private fun TopToastMark(
    scale: Float,
    data: String,
    viewWidth: Float,
    viewHeight: Float,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    stroke: Float,
    fill: Boolean,
    color: Color,
) {
    val path = remember(data) { PathParser().parsePathString(data).toPath() }
    Canvas(
        Modifier
            .offset(x = topToastPx(left, scale).dp, y = topToastPx(top, scale).dp)
            .size(width = topToastPx(width, scale).dp, height = topToastPx(height, scale).dp),
    ) {
        val sx = size.width / viewWidth
        val sy = size.height / viewHeight
        scale(sx, sy, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            if (fill) drawPath(path, color, style = Fill)
            drawPath(
                path,
                color,
                style = Stroke(
                    width = stroke,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}
