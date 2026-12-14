package cn.com.qlutch.app.ui

import kotlin.math.abs
import kotlin.math.min

internal enum class TopToastKind {
    Success,
    Error,
    Warning,
}

internal enum class TopToastMode {
    Auto,
    Manual,
}

/**
 * Where the bar rests.
 * [TopBar] is the Bridge frame: under a 56-tall bar, then 8.
 * [StatusBar] is a page with no top bar (login / register). The bar sits 8
 * below the status inset so it does not land on the wordmark.
 */
internal enum class TopToastAnchor {
    TopBar,
    StatusBar,
}

internal data class TopToastSignal(
    val kind: TopToastKind,
    val message: String,
    val mode: TopToastMode = TopToastMode.Auto,
)

internal data class TopToastNotice(
    val id: Long,
    val kind: TopToastKind,
    val message: String,
    val mode: TopToastMode,
    val shownAtMs: Long,
)

internal data class TopToastFrame(
    val translationDesign: Float,
    val alpha: Float,
    val settled: Boolean,
)

/**
 * D04 top toast, locked to the 2026-12-09 22:54 Bridge for color, radius,
 * motion, and the 3 second hold.
 * Design pixels are converted once by [topToastScale]. Callers pass that
 * factor through; [topToastPx] does not read the screen again.
 *
 * [BAR_WIDTH] is the maximum card on the 390 canvas (16 each side). The card
 * hugs its copy and stays centered; it reaches this width only when the line wraps.
 *
 * The shipped Noto Sans SC subset has no weight 700. The card uses ExtraBold
 * (800), which is the bold Chinese face already in the app.
 */
internal object TopToastLogic {
    const val DESIGN_WIDTH = 390f
    const val MAX_CONTENT = 430f
    const val BAR_WIDTH = 358f
    const val SIDE_INSET = 16f
    const val RADIUS = 16f
    const val PAD_TOP = 12f
    const val PAD_BOTTOM = 12f
    const val PAD_START = 14f
    const val PAD_END = 12f
    const val ICON_GAP = 10f
    const val BADGE = 22f
    const val BADGE_RADIUS = 11f
    const val GLYPH = 14f
    const val CLOSE = 16f
    const val FONT = 14f
    const val LINE = 17f
    const val TOP_BAR = 56f
    const val TOP_GAP = 8f
    const val REST_Y = 64f
    const val ONE_LINE = 46f
    const val APPEAR_MS = 240L
    const val REDUCE_FADE_MS = 190L
    const val HOLD_MS = 3_000L
    const val SHADOW_Y = 8f
    const val SHADOW_BLUR = 28f
    const val SHADOW_ALPHA = 0.12f
    const val BEZIER_X1 = 0.2
    const val BEZIER_Y1 = 0.8
    const val BEZIER_X2 = 0.2
    const val BEZIER_Y2 = 1.0
    const val CHECK_STROKE = 2.4f
    const val X_STROKE = 1.09f
    const val WARNING_STROKE = 0.45f
    const val CLOSE_STROKE = 1.5f
    const val SUCCESS_BADGE = 0xFF00BFA6.toInt()
    const val ERROR_BADGE = 0xFFE53935.toInt()
    const val WARNING_BADGE = 0xFFFFC93C.toInt()
    const val INK = 0xFF20244A.toInt()
    const val SHADOW = 0xFF0F172A.toInt()
    const val LOGIN_SUCCESS = "登录成功"
    const val UNAVAILABLE = "服务暂时不可用"
    const val AUTH_EXPIRED_COPY = "登录已失效"
    const val CODE_NOT_FOUND = "AUTH_ACCOUNT_NOT_FOUND"
    const val CODE_EXISTS = "AUTH_ACCOUNT_EXISTS"
    const val CODE_OTP_INVALID = "AUTH_OTP_INVALID"
    const val CODE_OTP_EXPIRED = "AUTH_OTP_EXPIRED"
    const val CODE_OTP_MAX = "AUTH_OTP_MAX_ATTEMPTS"
    const val CODE_RATE = "RATE_LIMITED"
    const val CODE_AUTH_EXPIRED = "AUTH_EXPIRED"

    const val CHECK_PATH = "M1.2 3.53333L3.53333 5.86667L8.2 1.2"
    const val X_PATH = "M9.54223 8.61419C9.66551 8.73747 9.73477 8.90468 9.73477 9.07903C9.73477 9.25338 9.66551 9.42059 9.54223 9.54387C9.41895 9.66716 9.25174 9.73642 9.07739 9.73642C8.90304 9.73642 8.73583 9.66716 8.61254 9.54387L5.14043 6.07067L1.66723 9.54278C1.54395 9.66606 1.37674 9.73532 1.20239 9.73532C1.02804 9.73532 0.860827 9.66606 0.737543 9.54278C0.614258 9.41949 0.544998 9.25229 0.544998 9.07794C0.544998 8.90359 0.614258 8.73638 0.737543 8.61309L4.21075 5.14098L0.738636 1.66778C0.615352 1.5445 0.546092 1.37729 0.546092 1.20294C0.546092 1.02859 0.615352 0.861376 0.738636 0.738091C0.86192 0.614807 1.02913 0.545547 1.20348 0.545547C1.37783 0.545547 1.54504 0.614807 1.66832 0.738091L5.14043 4.2113L8.61364 0.737544C8.73692 0.61426 8.90413 0.545 9.07848 0.545C9.25283 0.545 9.42004 0.61426 9.54332 0.737544C9.66661 0.860829 9.73587 1.02804 9.73587 1.20239C9.73587 1.37674 9.66661 1.54395 9.54332 1.66723L6.07012 5.14098L9.54223 8.61419Z"
    const val WARNING_PATH = "M12.7087 9.30876L7.92626 1.00337C7.78774 0.76647 7.58961 0.569968 7.35157 0.43341C7.11354 0.296853 6.84389 0.225 6.56947 0.225C6.29504 0.225 6.0254 0.296853 5.78736 0.43341C5.54932 0.569968 5.35119 0.76647 5.21267 1.00337L0.430248 9.30876C0.295837 9.53865 0.224998 9.80016 0.224998 10.0665C0.224998 10.3328 0.295837 10.5943 0.430248 10.8242C0.567234 11.0622 0.765093 11.2596 1.00353 11.396C1.24196 11.5323 1.51238 11.6028 1.78704 11.6002H11.3519C11.6264 11.6026 11.8966 11.532 12.1348 11.3957C12.373 11.2593 12.5707 11.0621 12.7076 10.8242C12.8422 10.5944 12.9132 10.3329 12.9134 10.0666C12.9136 9.8003 12.8429 9.53875 12.7087 9.30876ZM11.5712 10.1674C11.5489 10.2053 11.5169 10.2364 11.4784 10.2576C11.4399 10.2788 11.3964 10.2892 11.3524 10.2877H1.78704C1.74313 10.2892 1.69961 10.2788 1.66111 10.2576C1.6226 10.2364 1.59054 10.2053 1.56829 10.1674C1.54943 10.1367 1.53944 10.1014 1.53944 10.0654C1.53944 10.0294 1.54943 9.99405 1.56829 9.96337L6.35072 1.65798C6.3744 1.62153 6.40681 1.59157 6.44502 1.57083C6.48322 1.5501 6.526 1.53923 6.56947 1.53923C6.61294 1.53923 6.65572 1.5501 6.69392 1.57083C6.73212 1.59157 6.76454 1.62153 6.78822 1.65798L11.5701 9.96337C11.5891 9.99394 11.5993 10.0292 11.5995 10.0652C11.5997 10.1012 11.5899 10.1366 11.5712 10.1674ZM5.91322 6.56892V4.81892C5.91322 4.64487 5.98236 4.47795 6.10543 4.35488C6.2285 4.23181 6.39542 4.16267 6.56947 4.16267C6.74352 4.16267 6.91043 4.23181 7.03351 4.35488C7.15658 4.47795 7.22572 4.64487 7.22572 4.81892V6.56892C7.22572 6.74297 7.15658 6.90989 7.03351 7.03296C6.91043 7.15603 6.74352 7.22517 6.56947 7.22517C6.39542 7.22517 6.2285 7.15603 6.10543 7.03296C5.98236 6.90989 5.91322 6.74297 5.91322 6.56892ZM7.44447 8.75642C7.44447 8.92948 7.39315 9.09865 7.297 9.24254C7.20086 9.38643 7.0642 9.49859 6.90432 9.56481C6.74443 9.63104 6.5685 9.64837 6.39876 9.6146C6.22903 9.58084 6.07312 9.49751 5.95075 9.37514C5.82838 9.25276 5.74504 9.09685 5.71128 8.92712C5.67752 8.75739 5.69485 8.58146 5.76107 8.42157C5.8273 8.26168 5.93945 8.12503 6.08334 8.02888C6.22724 7.93274 6.39641 7.88142 6.56947 7.88142C6.80153 7.88142 7.02409 7.9736 7.18819 8.1377C7.35228 8.30179 7.44447 8.52435 7.44447 8.75642Z"
    const val CLOSE_A_PATH = "M0.75 0.75L8.75 8.75"
    const val CLOSE_B_PATH = "M8.75 0.75L0.75 8.75"
}


internal fun topToastScale(contentWidth: Float): Float {
    val safe = if (contentWidth.isFinite() && contentWidth > 0f) contentWidth else TopToastLogic.DESIGN_WIDTH
    return min(safe, TopToastLogic.MAX_CONTENT) / TopToastLogic.DESIGN_WIDTH
}

internal fun topToastPx(designPx: Float, scale: Float): Float = designPx * scale

/** Widest the card may be: the 358 design bar, scaled once. Shorter copy stays narrower. */
internal fun topToastBarMax(scale: Float): Float = topToastPx(TopToastLogic.BAR_WIDTH, scale)

/**
 * Widest the message itself may be before it wraps. Padding, the badge, the
 * gap, and the manual close are reserved so the card stays inside [topToastBarMax].
 */
internal fun topToastTextMax(scale: Float, manual: Boolean): Float {
    var reserved = TopToastLogic.PAD_START + TopToastLogic.PAD_END + TopToastLogic.BADGE + TopToastLogic.ICON_GAP
    if (manual) reserved += TopToastLogic.ICON_GAP + TopToastLogic.CLOSE
    return topToastPx((TopToastLogic.BAR_WIDTH - reserved).coerceAtLeast(0f), scale)
}

/** Design px of chrome above the 8 gap. Status-bar pages have no 56 bar. */
internal fun topToastChrome(anchor: TopToastAnchor): Float =
    if (anchor == TopToastAnchor.TopBar) TopToastLogic.TOP_BAR else 0f

/**
 * Extra dp the login column adds while a toast is up, so the wordmark starts
 * at or below the toast's bottom edge. [logoTopDp] is the page's own top
 * padding, which is not scaled. Returns 0 when no toast is showing.
 */
internal fun authLogoClearanceDp(
    toastVisible: Boolean,
    toastHeightDesign: Float,
    scale: Float,
    logoTopDp: Float = 48f,
): Float {
    if (!toastVisible) return 0f
    val height = if (toastHeightDesign.isFinite() && toastHeightDesign > 0f) {
        toastHeightDesign
    } else {
        TopToastLogic.ONE_LINE
    }
    val bottom = topToastPx(TopToastLogic.TOP_GAP + height, scale)
    return (bottom - logoTopDp).coerceAtLeast(0f)
}

internal fun topToastHideAt(shownAtMs: Long, reduceMotion: Boolean): Long {
    val appear = if (reduceMotion) TopToastLogic.REDUCE_FADE_MS else TopToastLogic.APPEAR_MS
    return shownAtMs + appear + TopToastLogic.HOLD_MS
}

internal fun topToastFrame(elapsedMs: Long, heightDesign: Float, reduceMotion: Boolean): TopToastFrame {
    val height = if (heightDesign.isFinite() && heightDesign > 0f) heightDesign else TopToastLogic.ONE_LINE
    val elapsed = elapsedMs.coerceAtLeast(0L)
    if (reduceMotion) {
        val t = (elapsed.toFloat() / TopToastLogic.REDUCE_FADE_MS.toFloat()).coerceIn(0f, 1f)
        return TopToastFrame(0f, t, elapsed >= TopToastLogic.REDUCE_FADE_MS)
    }
    val raw = (elapsed.toFloat() / TopToastLogic.APPEAR_MS.toFloat()).coerceIn(0f, 1f)
    val eased = unitBezier(
        TopToastLogic.BEZIER_X1,
        TopToastLogic.BEZIER_Y1,
        TopToastLogic.BEZIER_X2,
        TopToastLogic.BEZIER_Y2,
        raw.toDouble(),
    ).toFloat()
    val travel = height + TopToastLogic.TOP_GAP
    return TopToastFrame(-travel * (1f - eased), eased, raw >= 1f)
}

/** CSS cubic-bezier(x1, y1, x2, y2) sampled at x. */
internal fun unitBezier(x1: Double, y1: Double, x2: Double, y2: Double, x: Double): Double {
    if (x <= 0.0) return 0.0
    if (x >= 1.0) return 1.0
    val cx = 3.0 * x1
    val bx = 3.0 * (x2 - x1) - cx
    val ax = 1.0 - cx - bx
    val cy = 3.0 * y1
    val by = 3.0 * (y2 - y1) - cy
    val ay = 1.0 - cy - by
    fun sample(a: Double, b: Double, c: Double, t: Double) = ((a * t + b) * t + c) * t
    fun slope(a: Double, b: Double, c: Double, t: Double) = (3.0 * a * t + 2.0 * b) * t + c
    var guess = x
    repeat(8) {
        val dx = slope(ax, bx, cx, guess)
        if (abs(dx) < 1e-6) return@repeat
        guess -= (sample(ax, bx, cx, guess) - x) / dx
        if (guess < 0.0) guess = 0.0
        if (guess > 1.0) guess = 1.0
    }
    var lo = 0.0
    var hi = 1.0
    var t = x
    repeat(16) {
        val estimate = sample(ax, bx, cx, t)
        if (abs(estimate - x) < 1e-6) return sample(ay, by, cy, t)
        if (estimate < x) lo = t else hi = t
        t = (lo + hi) / 2.0
    }
    return sample(ay, by, cy, t)
}

internal fun isChineseCopy(text: String): Boolean {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return false
    if (trimmed.contains("AUTH_")) return false
    if (trimmed.contains("Exception") || trimmed.contains("Throwable")) return false
    return trimmed.any { it in '\u4e00'..'\u9fff' }
}

internal fun userFacingMessage(code: String, serverMessage: String): String {
    val text = serverMessage.trim()
    if (isChineseCopy(text)) return text
    if (code == TopToastLogic.CODE_AUTH_EXPIRED) return TopToastLogic.AUTH_EXPIRED_COPY
    return TopToastLogic.UNAVAILABLE
}

internal fun authToast(code: String, serverMessage: String): TopToastSignal? {
    if (code == TopToastLogic.CODE_NOT_FOUND || code == TopToastLogic.CODE_EXISTS) return null
    val kind = when (code) {
        TopToastLogic.CODE_OTP_INVALID,
        TopToastLogic.CODE_OTP_EXPIRED,
        TopToastLogic.CODE_OTP_MAX,
        TopToastLogic.CODE_RATE,
        -> TopToastKind.Warning
        else -> TopToastKind.Error
    }
    return TopToastSignal(kind, userFacingMessage(code, serverMessage))
}

internal fun transportToast(): TopToastSignal =
    TopToastSignal(TopToastKind.Error, TopToastLogic.UNAVAILABLE)

internal fun loginSuccessToast(): TopToastSignal =
    TopToastSignal(TopToastKind.Success, TopToastLogic.LOGIN_SUCCESS)

private val capsuleWarnings = setOf(
    "功能尚未开放",
    "功能待开放",
    "功能待开发",
    "功能待开始",
    "缺少必填字段",
    "找不到对应内容",
)

internal fun capsuleKind(message: String): TopToastKind {
    val text = message.trim()
    if (text in capsuleWarnings) return TopToastKind.Warning
    if (text.contains("入口已留") || text.contains("只留入口") || text.contains("不在本包")) {
        return TopToastKind.Warning
    }
    return TopToastKind.Error
}

internal fun capsuleToast(message: String): TopToastSignal? {
    val text = message.trim()
    if (text.isEmpty()) return null
    return TopToastSignal(capsuleKind(text), text)
}

/** One toast at a time. A new show replaces the previous one and restarts its clock. */
internal class TopToastBoard {
    var current: TopToastNotice? = null
        private set
    private var nextId = 0L

    fun show(signal: TopToastSignal, atMs: Long): TopToastNotice {
        nextId += 1
        val notice = TopToastNotice(nextId, signal.kind, signal.message, signal.mode, atMs)
        current = notice
        return notice
    }

    fun dismiss(id: Long) {
        if (current?.id == id) current = null
    }

    fun dismissIfDue(nowMs: Long, reduceMotion: Boolean) {
        val notice = current ?: return
        if (notice.mode == TopToastMode.Manual) return
        if (nowMs >= topToastHideAt(notice.shownAtMs, reduceMotion)) current = null
    }
}
