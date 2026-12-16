package cn.com.qlutch.app.flow

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import cn.com.qlutch.app.ui.PhosphorIcon
import cn.com.qlutch.app.ui.drawPhosphor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import cn.com.qlutch.app.splash.ReduceMotion
import cn.com.qlutch.app.ui.ActionButton
import cn.com.qlutch.app.ui.ActionButtonType
import cn.com.qlutch.app.ui.PublicSheet
import cn.com.qlutch.app.ui.QlutchTone
import cn.com.qlutch.app.ui.publicContentScale
import cn.com.qlutch.app.ui.qlutchText
import cn.com.qlutch.app.welcome.WelcomeType
import dev.qlutch.contract.OtpSendResponse

private val captchaField = Color(0xFFF2F5F7)
private val captchaPlaceholder = Color(0xFF8794A6)
private val captchaError = Color(0xFFDC2626)
private val captchaMedium = FontFamily(Font(R.font.noto_sans_sc_medium, FontWeight.Medium))

/**
 * RATE_LIMITED 的等待提示：服务端在 details.retry_after_seconds 给出剩余秒数。
 * 不足 1 分钟给「N 秒后重试」，1 分钟以上向上取整给「N 分钟后再试」；没给秒数时退回服务端文案。
 */
internal fun rateLimitedLine(seconds: Int, serverMessage: String = ""): String {
    val wait = seconds.coerceAtLeast(0)
    return when {
        wait in 1 until 60 -> "操作过于频繁，请 $wait 秒后重试"
        wait >= 60 -> "操作过于频繁，请 ${(wait + 59) / 60} 分钟后再试"
        serverMessage.isNotBlank() -> serverMessage
        else -> "操作过于频繁，请稍后再试"
    }
}

/**
 * Failure copy sits under the field. The wording is an unlocked default:
 * the server message when it sent one, otherwise a short local line.
 */
internal fun captchaFailureLine(code: String, serverMessage: String, retryAfterSeconds: Int = 0): String {
    if (code == "RATE_LIMITED") return rateLimitedLine(retryAfterSeconds, serverMessage)
    if (serverMessage.isNotBlank()) return serverMessage
    return when (code) {
        "AUTH_CAPTCHA_INVALID" -> "图形验证不正确"
        "AUTH_CAPTCHA_EXPIRED" -> "图形验证已失效"
        "AUTH_CAPTCHA_MAX_ATTEMPTS" -> "图形验证次数已用尽"
        "VALIDATION_CAPTCHA_REQUIRED" -> "请先完成图形验证"
        else -> "没有通过验证"
    }
}

@Composable
internal fun CaptchaSheet(
    api: IdentityApi,
    region: String,
    phone: String,
    purpose: String,
    locale: String,
    onDismiss: () -> Unit,
    onSuccess: (OtpSendResponse) -> Unit,
    onAccountMissing: () -> Unit,
    onAccountExists: () -> Unit,
    onLoadingChange: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val reduce = remember { ReduceMotion.isEnabled(context) }
    val kb = rememberKeyboardMetrics()
    val keyboardPad = with(LocalDensity.current) { kb.overlapPx.toDp() }
    val scale = publicContentScale(LocalConfiguration.current.screenWidthDp.toFloat())
    var captchaId by remember { mutableStateOf("") }
    var image by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var answer by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    val focus = remember { FocusRequester() }
    // 图形验证 challenge 请求状态上报给页面，发起请求的按钮据此在文案左侧显示 loading。
    val loadingChange = rememberUpdatedState(onLoadingChange)
    LaunchedEffect(loading) { loadingChange.value(loading) }
    DisposableEffect(Unit) {
        onDispose { loadingChange.value(false) }
    }

    LaunchedEffect(reload) {
        loading = true
        val previous = captchaId.takeIf { it.isNotEmpty() }
        val outcome = withContext(Dispatchers.IO) {
            api.challenge(region, phone, purpose, previous)
        }
        loading = false
        when (outcome) {
            is ApiOutcome.Ok -> {
                captchaId = outcome.value.captcha_id
                image = decodeCaptcha(outcome.value.image_base64)
                answer = ""
                if (image == null) message = "图形验证加载失败，请换一张"
            }
            is ApiOutcome.Err -> message = captchaFailureLine(outcome.code, outcome.message, outcome.retryAfterSeconds)
            is ApiOutcome.Transport -> message = "网络异常，请重试"
        }
    }

    PublicSheet(
        onDismiss = { if (!busy) onDismiss() },
        reduceMotion = reduce,
        onClose = { if (!busy) onDismiss() },
        bottomInset = keyboardPad,
        title = {
            Text(
                "安全验证",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = qlutchText(17, QlutchTone.ink, WelcomeType.notoSemiBold, FontWeight.SemiBold),
            )
        },
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            "为避免频繁发送短信，请先完成图形验证",
            modifier = Modifier.fillMaxWidth(),
            style = qlutchText(14, QlutchTone.slate, WelcomeType.notoRegular, FontWeight.Normal, TextAlign.Center, 20),
        )
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(168.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .border(1.dp, QlutchTone.line, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                val bitmap = image
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "图形验证码",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .width(99.dp)
                    .height(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(captchaField)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = !busy && !loading,
                        onClick = {
                            message = ""
                            loading = true
                            reload += 1
                        },
                    )
                    .padding(start = 14.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                Canvas(Modifier.size(18.dp)) { drawPhosphor(PhosphorIcon.ArrowsClockwise, QlutchTone.ink) }
                Text(
                    "换一张",
                    style = TextStyle(
                        color = QlutchTone.ink,
                        fontFamily = captchaMedium,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                    ),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        BasicTextField(
            value = answer,
            onValueChange = { next ->
                answer = next.filter { it.isLetterOrDigit() }.take(8)
                if (message.isNotEmpty()) message = ""
            },
            singleLine = true,
            textStyle = qlutchText(16, QlutchTone.ink, WelcomeType.notoRegular, FontWeight.Normal, TextAlign.Start),
            cursorBrush = SolidColor(QlutchTone.ink),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(25.dp))
                .background(captchaField)
                .focusRequester(focus)
                .padding(horizontal = 20.dp),
            decorationBox = { inner ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                    if (answer.isEmpty()) {
                        Text(
                            "请输入图中字符",
                            style = qlutchText(16, captchaPlaceholder, WelcomeType.notoRegular, FontWeight.Normal, TextAlign.Start),
                        )
                    }
                    inner()
                }
            },
        )
        if (message.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                message,
                modifier = Modifier.fillMaxWidth(),
                style = qlutchText(13, captchaError, WelcomeType.notoRegular, FontWeight.Normal, TextAlign.Start),
            )
        }
        Spacer(Modifier.height(16.dp))
        ActionButton(
            ActionButtonType.Primary,
            "确认",
            onClick = {
                val id = captchaId
                val typed = answer.trim()
                if (typed.isEmpty()) {
                    message = "请输入图中字符"
                    return@ActionButton
                }
                if (id.isEmpty()) {
                    message = "请先换一张"
                    return@ActionButton
                }
                busy = true
                message = ""
                Thread {
                    val outcome = api.send(
                        FlowLogic.newIdempotencyKey(),
                        region,
                        phone,
                        purpose,
                        locale,
                        id,
                        typed,
                    )
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        busy = false
                        when (outcome) {
                            is ApiOutcome.Ok -> onSuccess(outcome.value)
                            is ApiOutcome.Err -> when (outcome.code) {
                                "AUTH_ACCOUNT_NOT_FOUND" -> onAccountMissing()
                                "AUTH_ACCOUNT_EXISTS" -> onAccountExists()
                                "RATE_LIMITED", "AUTH_CAPTCHA_EXPIRED", "AUTH_CAPTCHA_MAX_ATTEMPTS" -> {
                                    message = captchaFailureLine(outcome.code, outcome.message, outcome.retryAfterSeconds)
                                    loading = true
                                    reload += 1
                                }
                                else -> message = captchaFailureLine(outcome.code, outcome.message, outcome.retryAfterSeconds)
                            }
                            is ApiOutcome.Transport -> message = "网络异常，请重试"
                        }
                    }
                }.start()
            },
            enabled = !busy && !loading,
            loading = busy,
            scale = scale,
            widthPx = 350f,
            heightPx = 50f,
        )
    }

    LaunchedEffect(Unit) {
        try {
            focus.requestFocus()
        } catch (_: IllegalStateException) {
            // The field is not attached yet. The user can still tap it.
        }
    }
}

private fun decodeCaptcha(encoded: String): android.graphics.Bitmap? {
    val bytes = try {
        Base64.decode(encoded, Base64.DEFAULT)
    } catch (_: IllegalArgumentException) {
        return null
    }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
}

