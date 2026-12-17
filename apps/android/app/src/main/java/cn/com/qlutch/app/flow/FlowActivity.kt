package cn.com.qlutch.app.flow

import cn.com.qlutch.app.chat.AiChatActivity

import android.Manifest
import java.io.File
import androidx.core.content.FileProvider
import android.net.Uri
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.graphics.drawable.Animatable
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import android.view.ViewTreeObserver
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import cn.com.qlutch.app.ApiConfig
import cn.com.qlutch.app.MainActivity
import cn.com.qlutch.app.R
import cn.com.qlutch.app.ui.AlipayMark
import cn.com.qlutch.app.ui.BackButton
import cn.com.qlutch.app.ui.BackOnlyTopBar
import cn.com.qlutch.app.ui.ChoiceRow
import cn.com.qlutch.app.ui.ClosedChannel
import cn.com.qlutch.app.ui.QlutchSurface
import cn.com.qlutch.app.ui.TopToastAnchor
import cn.com.qlutch.app.ui.TopToastCenter
import cn.com.qlutch.app.ui.authLogoClearanceDp
import cn.com.qlutch.app.ui.topToastScale
import cn.com.qlutch.app.ui.TopToastKind
import cn.com.qlutch.app.ui.TopToastSignal
import cn.com.qlutch.app.ui.authToast
import cn.com.qlutch.app.ui.loginSuccessToast
import cn.com.qlutch.app.ui.showCapsule
import cn.com.qlutch.app.ui.transportToast
import cn.com.qlutch.app.ui.userFacingMessage
import cn.com.qlutch.app.ui.FlagMark
import cn.com.qlutch.app.ui.FlowTopBar
import cn.com.qlutch.app.ui.FooterNote
import cn.com.qlutch.app.ui.HairlineLabel
import cn.com.qlutch.app.ui.ImportChip
import cn.com.qlutch.app.ui.LanguageChip
import cn.com.qlutch.app.ui.LineField
import cn.com.qlutch.app.ui.NotesField
import cn.com.qlutch.app.splash.ReduceMotion
import cn.com.qlutch.app.ui.OptionSheet
import cn.com.qlutch.app.ui.PublicSheet
import cn.com.qlutch.app.ui.OtpCells
import cn.com.qlutch.app.ui.PermissionCheck
import cn.com.qlutch.app.ui.PhoneField
import cn.com.qlutch.app.ui.PrimaryButton
import cn.com.qlutch.app.ui.PromptRow
import cn.com.qlutch.app.ui.QlutchTone
import cn.com.qlutch.app.ui.ScreenTitle
import cn.com.qlutch.app.ui.SecondaryButton
import cn.com.qlutch.app.ui.SheetRow
import cn.com.qlutch.app.ui.WaitMeter
import cn.com.qlutch.app.ui.WeChatMark
import cn.com.qlutch.app.ui.qlutchMedium
import cn.com.qlutch.app.ui.qlutchText
import cn.com.qlutch.app.welcome.WelcomeType
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.compose.material3.Text
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import cn.com.qlutch.app.media.PhotoQualityCompressor
import cn.com.qlutch.app.chat.AiChatLogic
import androidx.compose.ui.unit.sp

class FlowActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ApiConfig.install(applicationContext)
        enableEdgeToEdge()
        val purpose = intent.getStringExtra(EXTRA_PURPOSE) ?: FlowLogic.PURPOSE_REGISTER
        val notice = intent.getStringExtra(EXTRA_NOTICE).orEmpty()
        setContent {
            QlutchSurface {
            NewUserFlow(
                purpose = purpose,
                initialError = notice,
                api = HttpIdentityApi(),
                onHome = { token ->
                    startActivity(Intent(this, MainActivity::class.java).putExtra(MainActivity.EXTRA_ACCESS, token))
                    finish()
                },
                onLeave = { finish() },
            )
            }
        }
    }

    companion object {
        const val EXTRA_PURPOSE = "purpose"
        const val EXTRA_NOTICE = "auth_notice"

        fun intent(context: android.content.Context, purpose: String): Intent {
            return Intent(context, FlowActivity::class.java).putExtra(EXTRA_PURPOSE, purpose)
        }
    }
}

@Composable
private fun NewUserFlow(
    purpose: String,
    api: IdentityApi,
    onHome: (String) -> Unit,
    onLeave: () -> Unit,
    initialError: String = "",
) {
    val aiChatContext = LocalContext.current
    var place by remember { mutableStateOf(FlowPlace(FlowRoute.AUTH)) }
    var backStack by remember { mutableStateOf(listOf<FlowPlace>()) }
    var mode by remember { mutableStateOf(purpose) }
    var region by remember { mutableStateOf(FlowLogic.REGION_MAINLAND) }
    var locale by remember { mutableStateOf(FlowLogic.LOCALE_HANS) }
    var phone by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf<String?>(null) }
    var nickname by remember { mutableStateOf("") }
    var avatarCenter by remember { mutableIntStateOf(0) }
    var avatarChosen by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf("") }
    var notes by remember {
        mutableStateOf("光合作用：绿色植物利用光能，把二氧化碳和水变成有机物，并放出氧气。\n这是本章要掌握的核心过程。")
    }
    var contacts by remember { mutableStateOf(false) }
    var notices by remember { mutableStateOf(true) }
    var permissionsSeen by remember { mutableStateOf(false) }
    var bearer by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    LaunchedEffect(initialError) {
        if (initialError.isNotBlank()) {
            TopToastCenter.show(TopToastSignal(TopToastKind.Error, userFacingMessage("", initialError)))
        }
    }
    var busy by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf("") }
    var captcha by remember { mutableStateOf<CaptchaGate?>(null) }
    // 图形验证 challenge 请求进行中：发起请求的「继续」/「没有收到验证码」按钮文案左侧显示 loading。
    var captchaLoading by remember { mutableStateOf(false) }
    LaunchedEffect(place.route) {
        if (place.route != FlowRoute.AUTH && sheet == "environment") sheet = ""
        TopToastCenter.anchor = if (place.route == FlowRoute.AUTH) TopToastAnchor.StatusBar else TopToastAnchor.TopBar
    }
    DisposableEffect(Unit) {
        onDispose { TopToastCenter.anchor = TopToastAnchor.TopBar }
    }
    var search by remember { mutableStateOf("") }
    var jobId by remember { mutableStateOf("") }
    var packId by remember { mutableStateOf("") }
    var materialId by remember { mutableStateOf("") }
    var waitGeneration by remember { mutableIntStateOf(0) }

    fun push(next: FlowPlace) {
        backStack = backStack + place
        place = next
        error = ""
    }

    fun go(next: FlowPlace) {
        place = next
        error = ""
    }

    fun resetWaitSession() {
        jobId = ""
        packId = ""
        materialId = ""
        waitGeneration += 1
    }

    fun back() {
        if (place.route == FlowRoute.WAIT) {
            resetWaitSession()
            error = ""
        }
        if (backStack.isEmpty()) {
            onLeave()
        } else {
            place = backStack.last()
            backStack = backStack.dropLast(1)
        }
    }

    fun openHome() {
        onHome(bearer)
    }

    fun afterSession(nextStep: String) {
        val next = FlowLogic.placeAfterSession(nextStep, permissionsSeen)
        if (next.route == FlowRoute.HOME) {
            openHome()
        } else {
            backStack = emptyList()
            go(next)
        }
    }

    fun advanceOnboarding(state: dev.qlutch.contract.OnboardingState) {
        selected = ""
        if (state.next_step != FlowLogic.NEXT_ONBOARDING || state.current_step_id == null) {
            afterSession(state.next_step)
            return
        }
        push(FlowLogic.placeForOnboarding(state.current_step_id))
    }

    fun openWait(source: FlowRoute, job: dev.qlutch.contract.KnowledgeJob) {
        jobId = job.job_id
        packId = job.pack_id
        materialId = job.material_id
        waitGeneration += 1
        error = ""
        push(FlowPlace(FlowRoute.WAIT, stepIndex = 7, waitSource = source))
    }

    fun present(outcome: ApiOutcome<*>) {
        when (outcome) {
            is ApiOutcome.Ok -> Unit
            is ApiOutcome.Err -> authToast(outcome.code, outcome.message)?.let { TopToastCenter.show(it) }
            is ApiOutcome.Transport -> TopToastCenter.show(transportToast())
        }
    }

    fun showFailure(outcome: ApiOutcome<*>) {
        busy = false
        error = when (outcome) {
            is ApiOutcome.Err -> outcome.code
            is ApiOutcome.Transport -> outcome.reason
            is ApiOutcome.Ok -> ""
        }
    }

    fun submitMaterial(source: String, contentType: String, bytes: ByteArray, filename: String?, waitSource: FlowRoute) {
        if (busy || bytes.isEmpty()) return
        busy = true
        error = ""
        Thread {
            val pack = api.createPack(bearer)
            if (pack !is ApiOutcome.Ok) {
                runOnUi { showFailure(pack) }
                return@Thread
            }
            val upload = api.createUploadUrl(bearer, pack.value.pack_id, source, contentType, bytes.size.toLong(), filename)
            if (upload !is ApiOutcome.Ok) {
                runOnUi { showFailure(upload) }
                return@Thread
            }
            val put = api.putMaterial(upload.value.upload_url, upload.value.upload_method, upload.value.upload_headers, bytes)
            if (put !is ApiOutcome.Ok) {
                runOnUi { showFailure(put) }
                return@Thread
            }
            val job = api.createImport(FlowLogic.newIdempotencyKey(), bearer, upload.value.pack_id, upload.value.material_id)
            runOnUi {
                busy = false
                when (job) {
                    is ApiOutcome.Ok -> openWait(waitSource, job.value)
                    is ApiOutcome.Err -> error = job.code
                    is ApiOutcome.Transport -> error = job.reason
                }
            }
        }.start()
    }

    fun applySkip(nextStep: String) {
        if (nextStep == FlowLogic.NEXT_ONBOARDING) {
            Thread {
                val state = api.onboarding(bearer)
                runOnUi {
                    busy = false
                    when (state) {
                        is ApiOutcome.Ok -> {
                            backStack = emptyList()
                            go(FlowLogic.placeForOnboarding(state.value.current_step_id))
                        }
                        is ApiOutcome.Err -> error = state.code
                        is ApiOutcome.Transport -> error = state.reason
                    }
                }
            }.start()
            return
        }
        busy = false
        afterSession(nextStep)
    }

    fun retryImport() {
        if (busy || packId.isEmpty() || materialId.isEmpty()) return
        busy = true
        error = ""
        Thread {
            val job = api.createImport(FlowLogic.newIdempotencyKey(), bearer, packId, materialId)
            runOnUi {
                busy = false
                when (job) {
                    is ApiOutcome.Ok -> {
                        jobId = job.value.job_id
                        packId = job.value.pack_id
                        materialId = job.value.material_id
                        waitGeneration += 1
                        error = ""
                    }
                    is ApiOutcome.Err -> error = job.code
                    is ApiOutcome.Transport -> error = job.reason
                }
            }
        }.start()
    }

    fun skipFirstPack() {
        if (busy) return
        busy = true
        error = ""
        Thread {
            val outcome = api.skipFirstPack(FlowLogic.newIdempotencyKey(), bearer)
            runOnUi {
                when (outcome) {
                    is ApiOutcome.Ok -> applySkip(outcome.value.next_step)
                    is ApiOutcome.Err -> {
                        busy = false
                        error = outcome.code
                    }
                    is ApiOutcome.Transport -> {
                        busy = false
                        error = outcome.reason
                    }
                }
            }
        }.start()
    }

    val toastAnchor = if (place.route == FlowRoute.AUTH) TopToastAnchor.StatusBar else TopToastAnchor.TopBar
    if (TopToastCenter.anchor != toastAnchor) TopToastCenter.anchor = toastAnchor

    @Composable
    fun showCaptcha() {
        val gate = captcha ?: return
        CaptchaSheet(
            api = api,
            region = region,
            phone = phone,
            purpose = gate.purpose,
            locale = locale,
            onDismiss = { captcha = null },
            onSuccess = { response ->
                captcha = null
                hint = response.destination_hint
                code = ""
                error = ""
                if (gate.pushOtp) push(FlowPlace(FlowRoute.OTP))
            },
            onAccountMissing = {
                captcha = null
                push(FlowPlace(FlowRoute.NO_ACCOUNT))
            },
            onAccountExists = {
                captcha = null
                mode = FlowLogic.PURPOSE_LOGIN
            },
            onLoadingChange = { captchaLoading = it },
        )
    }

    Board(
        overlay = {
            if (sheet == "region") {
                OptionSheet(
                    title = "选择国家或地区",
                    searchHint = "搜索国家或区号",
                    query = search,
                    onQuery = { search = it },
                    onClose = { sheet = "" },
                ) {
                    FlowLogic.filterRegions(search).forEach { choice ->
                        SheetRow(
                            title = choice.name,
                            subtitle = choice.code,
                            selected = choice.code == region,
                            leading = { FlagMark(choice.code == FlowLogic.REGION_HONG_KONG, large = true) },
                            onClick = {
                                region = choice.code
                                sheet = ""
                            },
                        )
                    }
                }
            }
            if (sheet == "language") {
                OptionSheet(
                    title = "选择语言",
                    searchHint = "搜索语言",
                    query = search,
                    onQuery = { search = it },
                    onClose = { sheet = "" },
                ) {
                    FlowLogic.filterLanguages(search).forEach { choice ->
                        SheetRow(
                            title = choice.label,
                            subtitle = null,
                            selected = choice.locale == locale,
                            onClick = {
                                locale = choice.locale
                                sheet = ""
                            },
                        )
                    }
                }
            }
            if (sheet == "environment" && place.route == FlowRoute.AUTH) {
                val context = LocalContext.current
                val reduce = remember { ReduceMotion.isEnabled(context) }
                val current = ApiConfig.environment
                PublicSheet(
                    onDismiss = { sheet = "" },
                    reduceMotion = reduce,
                    onClose = { sheet = "" },
                    title = {
                        Text(
                            "选择环境",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            style = qlutchText(17, QlutchTone.ink, WelcomeType.notoSemiBold, FontWeight.SemiBold),
                        )
                    },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf(ApiConfig.TEST, ApiConfig.PROD).forEach { id ->
                            ChoiceRow(
                                label = ApiConfig.label(id),
                                selected = id == current,
                                onClick = {
                                    if (id != current) {
                                        ApiConfig.select(id)
                                        bearer = ""
                                    }
                                    sheet = ""
                                },
                            )
                        }
                    }
                }
            }
            showCaptcha()
        },
    ) {
        when (place.route) {
            FlowRoute.AUTH -> AuthScreen(
                mode = mode,
                region = region,
                locale = locale,
                phone = phone,
                error = error,
                busy = busy,
                captchaLoading = captchaLoading,
                onMode = { mode = it },
                onPhone = { phone = FlowLogic.phoneDigits(it) },
                onRegionSheet = { search = ""; sheet = "region" },
                onLanguageSheet = { search = ""; sheet = "language" },
                onEnvironmentTaps = { sheet = "environment" },
                onClosed = { showCapsule(FlowLogic.TOAST_CLOSED) },
                onContinue = {
                    if (!FlowLogic.phoneContinueEnabled(phone) || busy || captcha != null) return@AuthScreen
                    captcha = CaptchaGate(mode, pushOtp = true)
                },
            )
            FlowRoute.OTP -> OtpScreen(
                code = code,
                line = FlowLogic.sentToLine(hint, region, phone),
                error = error,
                busy = busy,
                captchaLoading = captchaLoading,
                onBack = { back() },
                onCode = { code = FlowLogic.phoneDigits(it).take(6) },
                onContinue = {
                    if (!FlowLogic.otpContinueEnabled(code) || busy) return@OtpScreen
                    busy = true
                    error = ""
                    Thread {
                        val outcome = api.verify(FlowLogic.newIdempotencyKey(), region, phone, mode, code, locale)
                        runOnUi {
                            busy = false
                            when (outcome) {
                                is ApiOutcome.Ok -> {
                                    TopToastCenter.show(loginSuccessToast())
                                    bearer = outcome.value.access_token
                                    // 落盘登录会话（access 15 分钟 + refresh 30 天）：关掉 App 再开直接进首页，access 过期可自动刷新。
                                    cn.com.qlutch.app.AuthSession.save(
                                        outcome.value.access_token,
                                        outcome.value.refresh_token,
                                        outcome.value.expires_in,
                                    )
                                    if (outcome.value.next_step == FlowLogic.NEXT_ONBOARDING) {
                                        Thread {
                                            val state = api.onboarding(outcome.value.access_token)
                                            runOnUi {
                                                val step = (state as? ApiOutcome.Ok)?.value?.current_step_id
                                                backStack = emptyList()
                                                go(FlowLogic.placeForOnboarding(step))
                                            }
                                        }.start()
                                    } else {
                                        afterSession(outcome.value.next_step)
                                    }
                                }
                                is ApiOutcome.Err -> {
                                    if (outcome.code == "AUTH_OTP_INVALID" || outcome.code == "AUTH_OTP_EXPIRED" || outcome.code == "AUTH_OTP_MAX_ATTEMPTS") {
                                        code = ""
                                    }
                                    present(outcome)
                                }
                                is ApiOutcome.Transport -> present(outcome)
                            }
                        }
                    }.start()
                },
                onResend = {
                    if (busy || captcha != null) return@OtpScreen
                    captcha = CaptchaGate(mode, pushOtp = false)
                },
            )
            FlowRoute.NO_ACCOUNT -> NoAccountScreen(
                region = region,
                phone = phone,
                busy = busy,
                error = error,
                onCreate = {
                    if (busy || captcha != null) return@NoAccountScreen
                    mode = FlowLogic.PURPOSE_REGISTER
                    captcha = CaptchaGate(FlowLogic.PURPOSE_REGISTER, pushOtp = true)
                },
                onOther = {
                    mode = FlowLogic.PURPOSE_LOGIN
                    go(FlowPlace(FlowRoute.AUTH))
                },
            )
            FlowRoute.NICKNAME -> NicknameScreen(
                nickname = nickname,
                error = error,
                busy = busy,
                onBack = { back() },
                onNickname = { nickname = it },
                onContinue = {
                    if (!FlowLogic.nicknameContinueEnabled(nickname) || busy) return@NicknameScreen
                    busy = true
                    Thread {
                        val outcome = api.writeOnboarding(bearer, "nickname", nickname.trim(), null)
                        runOnUi {
                            busy = false
                            when (outcome) {
                                is ApiOutcome.Ok -> advanceOnboarding(outcome.value)
                                is ApiOutcome.Err -> present(outcome)
                                is ApiOutcome.Transport -> present(outcome)
                            }
                        }
                    }.start()
                },
            )
            FlowRoute.AVATAR -> AvatarScreen(
                center = avatarCenter,
                chosen = avatarChosen,
                error = error,
                busy = busy,
                onCenter = { avatarCenter = it },
                onChoose = { avatarChosen = true },
                onBack = { back() },
                onContinue = {
                    if (!FlowLogic.avatarContinueEnabled(avatarChosen) || busy) return@AvatarScreen
                    val slug = FlowLogic.avatarSlug(FlowLogic.zooFaceLabel(avatarCenter)) ?: return@AvatarScreen
                    busy = true
                    Thread {
                        val outcome = api.writeOnboarding(bearer, "avatar", null, slug)
                        runOnUi {
                            busy = false
                            when (outcome) {
                                is ApiOutcome.Ok -> advanceOnboarding(outcome.value)
                                is ApiOutcome.Err -> present(outcome)
                                is ApiOutcome.Transport -> present(outcome)
                            }
                        }
                    }.start()
                },
            )
            FlowRoute.QUESTION -> {
                val step = FlowLogic.question(place.stepIndex)
                QuestionScreen(
                    step = step,
                    selected = selected,
                    error = error,
                    busy = busy,
                    onBack = { back() },
                    onSelect = { label ->
                        selected = label
                        if (step.finishLabel == null && !busy) {
                            busy = true
                            Thread {
                                val outcome = api.writeOnboarding(bearer, step.stepId, null, FlowLogic.answerKey(label))
                                runOnUi {
                                    busy = false
                                    when (outcome) {
                                        is ApiOutcome.Ok -> advanceOnboarding(outcome.value)
                                        is ApiOutcome.Err -> present(outcome)
                                        is ApiOutcome.Transport -> present(outcome)
                                    }
                                }
                            }.start()
                        }
                    },
                    onFinish = {
                        if (selected.isEmpty() || busy) return@QuestionScreen
                        busy = true
                        Thread {
                            val outcome = api.writeOnboarding(bearer, step.stepId, null, FlowLogic.answerKey(selected))
                            runOnUi {
                                busy = false
                                when (outcome) {
                                    is ApiOutcome.Ok -> advanceOnboarding(outcome.value)
                                    is ApiOutcome.Err -> present(outcome)
                                    is ApiOutcome.Transport -> present(outcome)
                                }
                            }
                        }.start()
                    },
                )
            }
            FlowRoute.PERMISSIONS_CONTACTS -> PermissionContactsScreen(
                contacts = contacts,
                notices = notices,
                onContacts = { contacts = it },
                onNotices = { notices = it },
                onBack = { back() },
                onContinue = {
                    push(FlowPlace(FlowRoute.PERMISSIONS_LOCATION, stepIndex = 7))
                },
                onSkip = { push(FlowPlace(FlowRoute.PERMISSIONS_LOCATION, stepIndex = 7)) },
            )
            FlowRoute.PERMISSIONS_LOCATION -> PermissionLocationScreen(
                onBack = { back() },
                onContinue = {
                    permissionsSeen = true
                    push(FlowPlace(FlowRoute.PACK, stepIndex = 7))
                },
                onSkip = {
                    permissionsSeen = true
                    push(FlowPlace(FlowRoute.PACK, stepIndex = 7))
                },
            )
            FlowRoute.PACK -> PackScreen(
                error = error,
                busy = busy,
                onBack = { back() },
                onPhotosConfirmed = { paths ->
                    // Photo path: already locally compressed in PackScreen. No wait page / auto first-pack job.
                    if (paths.isEmpty()) return@PackScreen
                    aiChatContext.startActivity(
                        AiChatActivity.intent(aiChatContext, fromFlow = true, photoPaths = paths)
                    )
                },
                onMore = { push(FlowPlace(FlowRoute.MORE, stepIndex = 7)) },
            )
            FlowRoute.MORE -> MoreScreen(
                onBack = { back() },
                onUpload = { bytes, type, name ->
                    submitMaterial("file", type, bytes, name, FlowRoute.MORE)
                },
                onClosed = { showCapsule(FlowLogic.TOAST_CLOSED) },
                onPaste = { push(FlowPlace(FlowRoute.PASTE, stepIndex = 7)) },
                error = error,
                busy = busy,
                onNoMaterial = { skipFirstPack() },
            )
            FlowRoute.PASTE -> PasteScreen(
                notes = notes,
                error = error,
                busy = busy,
                onNotes = { notes = it },
                onBack = { back() },
                onContinue = {
                    if (!FlowLogic.notesContinueEnabled(notes)) return@PasteScreen
                    submitMaterial(
                        "paste_note",
                        "text/plain",
                        notes.toByteArray(Charsets.UTF_8),
                        null,
                        FlowRoute.PASTE,
                    )
                },
            )
            FlowRoute.WAIT -> WaitScreen(
                jobId = jobId,
                generation = waitGeneration,
                error = error,
                busy = busy,
                onBack = { back() },
                onPoll = { api.getJob(bearer, jobId) },
                onReady = {
                    if (place.route == FlowRoute.WAIT) openHome()
                },
                onPollError = { code ->
                    if (place.route == FlowRoute.WAIT) error = FlowLogic.sourcePageError(code)
                },
                onRetry = { retryImport() },
            )
            FlowRoute.HOME -> Unit
        }
    }
}

private fun runOnUi(block: () -> Unit) {
    android.os.Handler(android.os.Looper.getMainLooper()).post(block)
}

@Composable
private fun Board(
    overlay: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(QlutchTone.page),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 390.dp)
                .fillMaxWidth()
                .fillMaxHeight()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            content()
        }
        // Cover the page. A sheet kept in the column is measured at 0 height after AuthScreen.fillMaxSize().
        overlay()
    }
}

/**
 * Keeps the register/login column at least as tall as the viewport, and taller when the
 * keyboard leaves less room than the natural content. The 50dp channels are measured with
 * an unbounded height, so a short viewport scrolls instead of squashing them.
 */
@Composable
private fun AuthBody(
    minHeight: Dp,
    top: @Composable () -> Unit,
    bottom: @Composable () -> Unit,
) {
    SubcomposeLayout(Modifier.fillMaxWidth()) { constraints ->
        val width = constraints.maxWidth
        val loose = Constraints(
            minWidth = width,
            maxWidth = width,
            minHeight = 0,
            maxHeight = Constraints.Infinity,
        )
        val topPlaceable = subcompose("top", top).first().measure(loose)
        val bottomPlaceable = subcompose("bottom", bottom).first().measure(loose)
        val gap = (minHeight.roundToPx() - topPlaceable.height - bottomPlaceable.height).coerceAtLeast(0)
        val height = topPlaceable.height + gap + bottomPlaceable.height
        layout(width, height) {
            topPlaceable.place(0, 0)
            bottomPlaceable.place(0, topPlaceable.height + gap)
        }
    }
}

@Composable
private fun AuthScreen(
    mode: String,
    region: String,
    locale: String,
    phone: String,
    error: String,
    busy: Boolean,
    captchaLoading: Boolean,
    onMode: (String) -> Unit,
    onPhone: (String) -> Unit,
    onRegionSheet: () -> Unit,
    onLanguageSheet: () -> Unit,
    onEnvironmentTaps: () -> Unit,
    onClosed: () -> Unit,
    onContinue: () -> Unit,
) {
    val login = mode == FlowLogic.PURPOSE_LOGIN
    val openEnvironment = rememberUpdatedState(onEnvironmentTaps)
    val toastRevision = TopToastCenter.revision
    val toastUp = toastRevision >= 0 && TopToastCenter.current != null && TopToastCenter.anchor == TopToastAnchor.StatusBar
    val toastScale = topToastScale(LocalConfiguration.current.screenWidthDp.toFloat())
    val logoClearance = authLogoClearanceDp(toastUp, TopToastCenter.laidOutHeightDesign, toastScale)
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                val gate = EnvironmentTapGate()
                val slop = viewConfiguration.touchSlop
                val slopSq = slop * slop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val origin = down.position
                    var swiped = false
                    var upAt: Long? = null
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null) {
                            swiped = true
                            break
                        }
                        val delta = change.position - origin
                        if (delta.x * delta.x + delta.y * delta.y > slopSq) swiped = true
                        if (!change.pressed) {
                            upAt = change.uptimeMillis
                            break
                        }
                    }
                    val finishedAt = upAt
                    if (swiped || finishedAt == null) gate.reset()
                    else if (gate.lightTap(finishedAt)) openEnvironment.value()
                }
            },
    ) {
        val viewport = maxHeight
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AuthBody(viewport, {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = (48f + logoClearance).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(R.drawable.flow_wordmark_small),
                contentDescription = "Qlutch",
                modifier = Modifier.width(111.dp).height(28.dp),
                contentScale = ContentScale.Fit,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "把课件或教材上传给AI，挖掘知识点生成题卡，每天完成一组题卡或与好友PK抢答题卡，强化知识点记忆",
                modifier = Modifier.widthIn(max = 358.dp).fillMaxWidth(),
                style = qlutchText(13, QlutchTone.footer, WelcomeType.notoRegular, FontWeight.Normal),
            )
            Spacer(Modifier.height(20.dp))
            ScreenTitle("开始吧！")
            Spacer(Modifier.height(32.dp))
            AuthModeTabs(login = login, onMode = onMode)
            Spacer(Modifier.height(36.dp))
            Text(
                if (login) "用手机号登录" else "用手机号注册",
                style = qlutchText(16, QlutchTone.ink, WelcomeType.notoSemiBold, FontWeight.SemiBold, TextAlign.Start),
            )
            Spacer(Modifier.height(16.dp))
            PhoneField(
                region = region,
                hongKong = region == FlowLogic.REGION_HONG_KONG,
                number = phone,
                onRegion = onRegionSheet,
                onNumber = onPhone,
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton("继续", enabled = FlowLogic.phoneContinueEnabled(phone) && !busy, loading = captchaLoading, onClick = onContinue)
        }
            }, {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HairlineLabel("其他方式")
            ClosedChannel("使用微信登录", { WeChatMark() }, onClosed)
            ClosedChannel("使用支付宝登录", { AlipayMark() }, onClosed)
            Spacer(Modifier.height(8.dp))
            LanguageChip(if (locale == FlowLogic.LOCALE_HANT) "繁体中文" else "简体中文", onLanguageSheet)
        }
            })
        }
    }
}

/**
 * Selected plate slides. 220ms and FastOutSlowIn are an unlocked default;
 * the product did not lock a duration or easing.
 */
@Composable
private fun AuthModeTabs(login: Boolean, onMode: (String) -> Unit) {
    var registerW by remember { mutableIntStateOf(0) }
    var loginW by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val targetX = if (login) with(density) { registerW.toDp() } else 0.dp
    val targetW = if (login) with(density) { loginW.toDp() } else with(density) { registerW.toDp() }
    val x by animateDpAsState(targetX, animationSpec = tween(220, easing = FastOutSlowInEasing), label = "authTabX")
    val w by animateDpAsState(targetW, animationSpec = tween(220, easing = FastOutSlowInEasing), label = "authTabW")
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(QlutchTone.line)
            .padding(4.dp),
    ) {
        Box {
            if (registerW > 0 && loginW > 0) {
                Box(
                    Modifier
                        .offset(x = x)
                        .width(w)
                        .height(40.dp)
                        .shadow(1.dp, RoundedCornerShape(20.dp), clip = false)
                        .clip(RoundedCornerShape(20.dp))
                        .background(QlutchTone.white),
                )
            }
            Row {
                TabChip("注册", !login, onWidth = { registerW = it }) { onMode(FlowLogic.PURPOSE_REGISTER) }
                TabChip("登录", login, onWidth = { loginW = it }) { onMode(FlowLogic.PURPOSE_LOGIN) }
            }
        }
    }
}

@Composable
private fun TabChip(label: String, selected: Boolean, onWidth: (Int) -> Unit, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(40.dp)
            .onGloballyPositioned { onWidth(it.size.width) }
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = qlutchText(
                16,
                if (selected) QlutchTone.ink else QlutchTone.slate,
                WelcomeType.notoSemiBold,
                FontWeight.SemiBold,
            ),
        )
    }
}

private data class CaptchaGate(val purpose: String, val pushOtp: Boolean)

/**
 * 键盘量：窗口几何与 IME inset 交叉校验，只取一份，再减去窗口已经被压缩的高度。
 *
 * FlowActivity 是 adjustNothing，并且 enableEdgeToEdge。窗口不缩小，
 * getWindowVisibleDisplayFrame 在这种全屏下也不让出键盘，raw 只剩导航条。
 * 旧算法只在 raw 大于导航条时才抬，压缩时又直接归零，所以 IME inset 读了也不用，
 * 弹框停在屏幕底，被键盘盖住。
 *
 * 华为/HarmonyOS 的坑：adjustNothing 不生效，窗口已经被 framework 压上去，
 * IME inset 仍非零。两者相加会再抬一整个键盘。这里用「相对静止高度少了多少」
 * 扣掉已经压缩的部分，静止高度未知时，只有缺口大到像键盘才当压缩。
 * 状态栏那种小缺口不当压缩，否则抬升会再次变成 0。
 */
internal data class KeyboardMetrics(val overlapPx: Int, val visible: Boolean)

internal fun keyboardVisible(imeBottom: Int, navBottom: Int, rawCovered: Int): Boolean {
    val nav = navBottom.coerceAtLeast(0)
    return imeBottom > nav + 1 || rawCovered > nav + 1
}

/** One keyboard reading. Visible-frame overlap and the IME inset are the same coverage, never a sum. */
internal fun keyboardCoveragePx(imeBottom: Int, navBottom: Int, rawCovered: Int): Int {
    val nav = navBottom.coerceAtLeast(0)
    val frame = if (rawCovered > nav + 1) rawCovered else 0
    val inset = if (imeBottom > nav + 1) imeBottom else 0
    return when {
        frame > 0 && inset > 0 -> if (frame * 4 >= inset * 3) frame else maxOf(frame, inset)
        frame > 0 -> frame
        else -> inset
    }
}

/**
 * Resting view height, recorded only while the keyboard is hidden and the view
 * is not already missing a keyboard-sized band. Never adopt a compressed height
 * as the rest, or the next inset would be added on top of it.
 */
internal fun keyboardRestHeight(
    current: Int,
    viewHeight: Int,
    screenHeight: Int,
    navBottom: Int,
    visible: Boolean,
): Int {
    if (visible || viewHeight <= 0) return current
    val missing = (screenHeight - viewHeight).coerceAtLeast(0)
    if (missing > navBottom.coerceAtLeast(0) + 80) return current
    return maxOf(current, viewHeight)
}

internal fun keyboardShrinkPx(
    viewHeight: Int,
    screenHeight: Int,
    restHeight: Int,
    navBottom: Int,
    coverage: Int,
): Int {
    if (viewHeight <= 0 || coverage <= 0) return 0
    if (restHeight > 0) return (restHeight - viewHeight).coerceAtLeast(0)
    val missing = (screenHeight - viewHeight).coerceAtLeast(0)
    if (missing > navBottom.coerceAtLeast(0) + 80 && missing + 48 >= coverage) return missing
    return 0
}

internal fun keyboardOverlapPx(
    viewHeight: Int,
    screenHeight: Int,
    restHeight: Int,
    imeBottom: Int,
    navBottom: Int,
    rawCovered: Int,
): Int {
    if (!keyboardVisible(imeBottom, navBottom, rawCovered)) return 0
    val coverage = keyboardCoveragePx(imeBottom, navBottom, rawCovered)
    val shrink = keyboardShrinkPx(viewHeight, screenHeight, restHeight, navBottom, coverage)
    val remain = (coverage - shrink).coerceAtLeast(0)
    if (shrink > 0 && remain <= navBottom.coerceAtLeast(0) + 48) return 0
    return remain
}

@Composable
internal fun rememberKeyboardMetrics(): KeyboardMetrics {
    val view = LocalView.current
    val density = LocalDensity.current
    // Composition reads the insets, so an already-open keyboard and a later
    // inset change both recompute. adjustNothing does not relayout the window,
    // and a global-layout listener alone never sees that keyboard.
    val imeBottom = WindowInsets.ime.getBottom(density)
    val navBottom = WindowInsets.navigationBars.getBottom(density)
    val rest = remember { intArrayOf(0) }
    var metrics by remember { mutableStateOf(KeyboardMetrics(0, false)) }
    DisposableEffect(view, imeBottom, navBottom) {
        fun update() {
            val frame = Rect()
            view.getWindowVisibleDisplayFrame(frame)
            val loc = IntArray(2)
            view.getLocationOnScreen(loc)
            val raw = (loc[1] + view.height - frame.bottom).coerceAtLeast(0)
            val screenH = view.resources.displayMetrics.heightPixels
            val visible = keyboardVisible(imeBottom, navBottom, raw)
            rest[0] = keyboardRestHeight(rest[0], view.height, screenH, navBottom, visible)
            val overlap = keyboardOverlapPx(view.height, screenH, rest[0], imeBottom, navBottom, raw)
            metrics = KeyboardMetrics(overlap, visible)
        }
        val observer = ViewTreeObserver.OnGlobalLayoutListener { update() }
        view.viewTreeObserver.addOnGlobalLayoutListener(observer)
        update()
        onDispose { view.viewTreeObserver.removeOnGlobalLayoutListener(observer) }
    }
    return metrics
}

@Composable
private fun OtpScreen(
    code: String,
    line: String,
    error: String,
    busy: Boolean,
    captchaLoading: Boolean,
    onBack: () -> Unit,
    onCode: (String) -> Unit,
    onContinue: () -> Unit,
    onResend: () -> Unit,
) {
    // 键盘态：外层 Board 已用 WindowInsets.safeDrawing 让出键盘（safeDrawing 含 IME）。
    // 这里再加 rememberKeyboardMetrics 的底部留白会抬两次，中间区域被压扁，
    // 插画和「查看你的短信」被滚出，验证码格子被「继续」盖住。
    // 图形验证码弹层在 overlay 里，不在这层 Board 内边距中，仍由它自己避让键盘。
    // 顶部留白在键盘出现时从 88 收到 24，让图标、标题、输入框、按钮尽量整组可见。
    val kb = rememberKeyboardMetrics()
    val topPad by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (kb.visible) 24.dp else 88.dp,
        animationSpec = androidx.compose.animation.core.tween(200),
        label = "otpTopPad",
    )
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) { BackButton(onBack) }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = topPad, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // 图标宽约屏宽 1/5，高按素材比例自适应；与输入框之间由 spacedBy(20) 保持间距。
            Image(
                painter = painterResource(R.drawable.flow_sms_send),
                contentDescription = null,
                modifier = Modifier.width((LocalConfiguration.current.screenWidthDp / 5f).dp),
                contentScale = ContentScale.Fit,
            )
            ScreenTitle("查看你的短信")
            // The cells are paint only. The editor covers them so a tap lands on a
            // real numeric field, and entering the page focuses that field.
            Box(Modifier.size(width = 328.dp, height = 56.dp)) {
                OtpCells(code)
                OtpCaptureField(code, onCode, Modifier.matchParentSize())
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(line, style = qlutchText(14, QlutchTone.slate, WelcomeType.notoRegular, FontWeight.Normal))
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PrimaryButton("继续", enabled = FlowLogic.otpContinueEnabled(code) && !busy, loading = busy, onClick = onContinue)
            SecondaryButton("没有收到验证码", enabled = !busy, loading = captchaLoading, onClick = onResend)
        }
    }
}

/**
 * Transparent numeric field laid over the six cells. Register and login share
 * [OtpScreen]. The field is the top child, so a tap on a cell hits it and
 * [BasicTextField] shows the IME. Entering the page focuses it once it has a
 * real rect: a 1dp field under the cells never took the tap, and this IME
 * ignores an editor whose visible rect is empty.
 */
@Composable
private fun OtpCaptureField(
    code: String,
    onCode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val view = LocalView.current
    val alive = remember { booleanArrayOf(true) }
    var laidOut by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        onDispose { alive[0] = false }
    }
    fun focusAndShow() {
        runCatching { focusRequester.requestFocus() }
        keyboard?.show()
        // 0, not SHOW_IMPLICIT: after the keyboard is dismissed, implicit shows are dropped.
        showOtpIme(view) { alive[0] }
    }
    LaunchedEffect(laidOut) {
        if (!laidOut) return@LaunchedEffect
        withFrameNanos { }
        focusAndShow()
    }
    BasicTextField(
        value = code,
        onValueChange = onCode,
        singleLine = true,
        textStyle = TextStyle(color = Color.Transparent),
        cursorBrush = SolidColor(Color.Transparent),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
            .focusRequester(focusRequester)
            .onGloballyPositioned { coordinates ->
                if (coordinates.size.width > 0 && coordinates.size.height > 0) laidOut = true
            }
            .onFocusChanged { state ->
                if (state.isFocused) {
                    keyboard?.show()
                    showOtpIme(view) { alive[0] }
                }
            },
    )
}

private fun showOtpIme(view: android.view.View, stillThere: () -> Boolean) {
    val imm = view.context.getSystemService(InputMethodManager::class.java) ?: return
    view.post {
        // The Compose view outlives this page. Drop a show posted after the user left.
        if (!stillThere() || !view.isAttachedToWindow) return@post
        imm.showSoftInput(view, 0)
    }
}

@Composable
private fun NoAccountScreen(
    region: String,
    phone: String,
    busy: Boolean,
    error: String,
    onCreate: () -> Unit,
    onOther: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("该手机号还没有账号", style = qlutchText(22, QlutchTone.ink, WelcomeType.notoExtraBold, FontWeight.Bold))
            Text(
                "用 $region ${FlowLogic.formatPhone(region, phone)} 创建账号，\n或换一种方式登录。",
                style = qlutchText(16, QlutchTone.ink, WelcomeType.notoRegular, FontWeight.Normal),
            )
        }
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PrimaryButton("创建账号", enabled = !busy, onClick = onCreate)
            SecondaryButton("用其他方式登录", onClick = onOther)
        }
    }
}

@Composable
private fun NicknameScreen(
    nickname: String,
    error: String,
    busy: Boolean,
    onBack: () -> Unit,
    onNickname: (String) -> Unit,
    onContinue: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        FlowTopBar(1, onBack)
        PromptRow("先给自己起个昵称")
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            LineField(nickname, onNickname, "")
            PrimaryButton("继续", enabled = FlowLogic.nicknameContinueEnabled(nickname) && !busy, onClick = onContinue)
        }
    }
}

@Composable
private fun AvatarScreen(
    center: Int,
    chosen: Boolean,
    error: String,
    busy: Boolean,
    onCenter: (Int) -> Unit,
    onChoose: () -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        FlowTopBar(2, onBack)
        PromptRow("先选一个头像", "让好友一眼认出你")
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ZooSwiper(center, onCenter, onChoose)
            Spacer(Modifier.height(16.dp))
            Text(
                FlowLogic.zooFaceLabel(center),
                style = qlutchText(16, QlutchTone.ink, WelcomeType.notoSemiBold, FontWeight.SemiBold),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "左右滑动切换",
                style = qlutchText(13, QlutchTone.slate, WelcomeType.notoRegular, FontWeight.Normal),
            )
            Spacer(Modifier.height(6.dp))
            ZooDots(center)
        }
        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 34.dp)) {
            PrimaryButton(
                "继续",
                enabled = FlowLogic.avatarContinueEnabled(chosen) && !busy,
                container = 0xFF6C5CE7,
                onClick = onContinue,
            )
        }
    }
}

@Composable
private fun ZooSwiper(center: Int, onCenter: (Int) -> Unit, onChoose: () -> Unit) {
    val density = LocalDensity.current
    val stridePx = with(density) { AvatarMotion.STRIDE_DP.dp.toPx() }
    var offsetPx by remember { mutableFloatStateOf(0f) }
    val tokens = remember { intArrayOf(0) }
    val scope = rememberCoroutineScope()
    Box(
        Modifier
            .fillMaxWidth()
            .height((AvatarMotion.IMAGE_SELECTED_DP + AvatarMotion.RING_DP * 2f).dp)
            .pointerInput(center, stridePx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    tokens[0] += 1
                    var total = offsetPx
                    var lastX = down.position.x
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            val landed = AvatarMotion.settleIndex(center, FlowLogic.ZOO_FACE_COUNT, total, stridePx)
                            val target = when {
                                landed > center -> -stridePx
                                landed < center -> stridePx
                                else -> 0f
                            }
                            val token = tokens[0]
                            scope.launch {
                                animateSettle(total, target, token, tokens) { offsetPx = it }
                                if (token != tokens[0]) return@launch
                                if (landed != center) onCenter(landed)
                                onChoose()
                                offsetPx = 0f
                            }
                            break
                        }
                        val dx = change.position.x - lastX
                        lastX = change.position.x
                        total = AvatarMotion.clampDrag(center, FlowLogic.ZOO_FACE_COUNT, total + dx, stridePx)
                        offsetPx = total
                        change.consume()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val drag = offsetPx
        val first = (center - 2).coerceAtLeast(0)
        val last = (center + 2).coerceAtMost(FlowLogic.ZOO_FACE_COUNT - 1)
        for (index in first..last) {
            val distance = (index - center) * stridePx + drag
            val prominence = AvatarMotion.prominence(distance, stridePx)
            key(index) {
                Box(
                    Modifier.fillMaxSize().zIndex(prominence),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.offset { IntOffset(distance.roundToInt(), 0) }) {
                        ZooFace(index, prominence)
                    }
                }
            }
        }
    }
}

private suspend fun animateSettle(
    from: Float,
    to: Float,
    token: Int,
    tokens: IntArray,
    write: (Float) -> Unit,
) {
    if (from == to) {
        write(to)
        return
    }
    val start = withFrameNanos { it }
    val durationNanos = 220_000_000L
    while (true) {
        val now = withFrameNanos { it }
        if (token != tokens[0]) return
        val t = ((now - start).toFloat() / durationNanos.toFloat()).coerceIn(0f, 1f)
        val eased = 1f - (1f - t) * (1f - t)
        write(from + (to - from) * eased)
        if (t >= 1f) return
    }
}

@Composable
private fun ZooFace(index: Int, prominence: Float) {
    val image = AvatarMotion.imageDp(prominence).dp
    val ring = AvatarMotion.ringDp(prominence).dp
    Box(
        Modifier
            .alpha(AvatarMotion.alpha(prominence))
            .shadow(
                (8f * prominence).dp,
                CircleShape,
                ambientColor = Color(0x1F0F172A),
                spotColor = Color(0x1F0F172A),
            )
            .clip(CircleShape)
            .background(QlutchTone.white)
            .padding(ring),
    ) {
        Image(
            painter = painterResource(zooDrawable(index)),
            contentDescription = FlowLogic.zooFaceLabel(index),
            modifier = Modifier.size(image).clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
private fun ZooDots(center: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(FlowLogic.ZOO_FACE_COUNT) { index ->
            val active = index == center
            Box(
                Modifier
                    .size(if (active) 8.dp else 6.dp)
                    .clip(CircleShape)
                    .background(QlutchTone.brand.copy(alpha = if (active) 1f else 0.35f)),
            )
        }
    }
}

private fun zooDrawable(index: Int): Int {
    return when (index) {
        0 -> R.drawable.flow_zoo_0
        1 -> R.drawable.flow_zoo_1
        2 -> R.drawable.flow_zoo_2
        3 -> R.drawable.flow_zoo_3
        4 -> R.drawable.flow_zoo_4
        5 -> R.drawable.flow_zoo_5
        6 -> R.drawable.flow_zoo_6
        7 -> R.drawable.flow_zoo_7
        8 -> R.drawable.flow_zoo_8
        else -> R.drawable.flow_zoo_9
    }
}

@Composable
private fun QuestionScreen(
    step: QuestionStep,
    selected: String,
    error: String,
    busy: Boolean,
    onBack: () -> Unit,
    onSelect: (String) -> Unit,
    onFinish: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        FlowTopBar(FlowLogic.profileProgress(step.index), onBack)
        PromptRow(step.title)
        Spacer(Modifier.height(152.dp))
        Column(
            Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            step.choices.forEach { label ->
                ChoiceRow(label, selected = label == selected, onClick = { if (!busy) onSelect(label) })
            }
        }
        Spacer(Modifier.weight(1f))
        if (step.finishLabel != null) {
            Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 34.dp)) {
                PrimaryButton(step.finishLabel, enabled = selected.isNotEmpty() && !busy, onClick = onFinish)
            }
        }
    }
}

private class PermissionRequests {
    private val names = ArrayList<String>()

    fun busy(): Boolean = names.isNotEmpty()

    /** First permission to show, or null when nothing was checked or all are already granted. */
    fun start(requested: List<String>): String? {
        if (names.isNotEmpty() || requested.isEmpty()) return null
        names.addAll(requested)
        return names.first()
    }

    /** Next permission after the system dialog returns, or null when the queue is done. */
    fun onResult(): String? {
        if (names.isNotEmpty()) names.removeAt(0)
        return names.firstOrNull()
    }
}

@Composable
private fun PermissionContactsScreen(
    contacts: Boolean,
    notices: Boolean,
    onContacts: (Boolean) -> Unit,
    onNotices: (Boolean) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
) {
    val context = LocalContext.current
    val requests = remember { PermissionRequests() }
    val launchNext = remember { arrayOfNulls<(String) -> Unit>(1) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        val next = requests.onResult()
        if (next == null) {
            onContinue()
        } else {
            val launch = launchNext[0]
            if (launch != null) {
                android.os.Handler(android.os.Looper.getMainLooper()).post { launch(next) }
            }
        }
    }
    launchNext[0] = { permission -> launcher.launch(permission) }
    Column(Modifier.fillMaxSize()) {
        BackOnlyTopBar(onBack)
        PromptRow("先开几个权限", "开了学习更顺手，跳过也没问题")
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(R.drawable.flow_perm_contacts),
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().height(186.dp),
                    contentScale = ContentScale.Fit,
                )
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(QlutchTone.white),
                ) {
                    PermissionLine("开启通讯录", "帮你找到也在用的同学", contacts) { onContacts(!contacts) }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(QlutchTone.line))
                    PermissionLine("开启消息通知", "到点提醒你学习，别把计划忘了", notices) { onNotices(!notices) }
                }
            }
        }
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PrimaryButton("开启授权") {
                if (requests.busy()) return@PrimaryButton
                val missing = FlowLogic.runtimePermissions(contacts, notices, Build.VERSION.SDK_INT).filter {
                    ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
                }
                val first = requests.start(missing)
                if (first == null) onContinue() else launcher.launch(first)
            }
            SecondaryButton("跳过", onClick = onSkip)
        }
    }
}

@Composable
private fun PermissionLine(title: String, body: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(100.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(QlutchTone.slot),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (title.contains("通讯录")) "人" else "铃", style = qlutchText(14, QlutchTone.ink, WelcomeType.notoSemiBold, FontWeight.SemiBold))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = qlutchText(16, QlutchTone.ink, WelcomeType.notoSemiBold, FontWeight.SemiBold, TextAlign.Start, 22))
            Text(body, style = qlutchText(13, QlutchTone.slate, qlutchMedium, FontWeight.Medium, TextAlign.Start, 18))
        }
        PermissionCheck(checked, onToggle)
    }
}

@Composable
private fun PermissionLocationScreen(onBack: () -> Unit, onContinue: () -> Unit, onSkip: () -> Unit) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        onContinue()
    }
    Column(Modifier.fillMaxSize()) {
        BackOnlyTopBar(onBack)
        PromptRow("找附近的学校或同学", "开一下定位就能看到，跳过也没问题")
        Column(
            Modifier.weight(1f).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(R.drawable.flow_perm_location),
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().height(186.dp),
                    contentScale = ContentScale.Fit,
                )
                Text(
                    "定位只用来找附近的学校或同学",
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    style = qlutchText(
                        FlowLogic.LOCATION_CAPTION_SP,
                        Color.Black,
                        WelcomeType.notoSemiBold,
                        FontWeight.SemiBold,
                        TextAlign.Center,
                        22,
                    ),
                )
            }
        }
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PrimaryButton("开启定位") {
                val missing = FlowLogic.locationPermissions().filter {
                    ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
                }
                if (missing.isEmpty()) onContinue() else launcher.launch(missing.toTypedArray())
            }
            SecondaryButton("跳过", onClick = onSkip)
        }
    }
}

private fun DrawScope.drawDropZoneDash() {
    val strokePx = DropZoneFrame.STROKE_DP.dp.toPx()
    val inset = strokePx / 2f
    val radius = DropZoneFrame.centerlineRadiusDp().dp.toPx()
    drawRoundRect(
        color = Color(DropZoneFrame.COLOR),
        topLeft = Offset(inset, inset),
        size = Size(size.width - strokePx, size.height - strokePx),
        cornerRadius = CornerRadius(radius, radius),
        style = Stroke(
            width = strokePx,
            cap = StrokeCap.Butt,
            pathEffect = PathEffect.dashPathEffect(
                floatArrayOf(
                    DropZoneFrame.DASH_ON_DP.dp.toPx(),
                    DropZoneFrame.DASH_OFF_DP.dp.toPx(),
                ),
                0f,
            ),
        ),
    )
}

private fun Modifier.dropZoneDash(): Modifier = this.drawBehind { drawDropZoneDash() }

private data class PackShot(
    val id: Int,
    val bytes: ByteArray,
    val preview: ImageBitmap,
)

@Composable
private fun PackScreen(
    error: String,
    busy: Boolean,
    onBack: () -> Unit,
    onPhotosConfirmed: (List<String>) -> Unit,
    onMore: () -> Unit,
) {
    val context = LocalContext.current
    var shots by remember { mutableStateOf<List<PackShot>>(emptyList()) }
    var shotSerial by remember { mutableStateOf(0) }
    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }

    fun acceptOriginal(bytes: ByteArray) {
        if (!PhotoQualityCompressor.canAddShot(shots.size)) return
        if (bytes.isEmpty()) return
        val gate = PhotoQualityCompressor.compressOrReject(bytes)
        if (!gate.ok) {
            if (gate.reason == PhotoQualityCompressor.Reason.BLURRY) {
                showCapsule(AiChatLogic.BLUR_TOAST)
            }
            return
        }
        val compressed = if (gate.bytes.isNotEmpty()) gate.bytes else bytes
        val bmp = android.graphics.BitmapFactory.decodeByteArray(compressed, 0, compressed.size) ?: return
        shotSerial += 1
        shots = shots + PackShot(shotSerial, compressed, bmp.asImageBitmap())
    }

    val capture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = pendingPhotoUri
        pendingPhotoUri = null
        if (!ok || uri == null) return@rememberLauncherForActivityResult
        val bytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull()
        runCatching {
            val name = uri.lastPathSegment ?: return@runCatching
            File(context.cacheDir, name).takeIf { it.exists() }?.delete()
        }
        if (bytes != null && bytes.isNotEmpty()) {
            val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            android.util.Log.i(
                "QlutchPackCapture",
                "fullres jpegBytes=" + bytes.size + " " + opts.outWidth + "x" + opts.outHeight,
            )
            acceptOriginal(bytes)
        }
    }
    fun launchFullResCamera() {
        if (!PhotoQualityCompressor.canAddShot(shots.size)) return
        val file = File(context.cacheDir, "pack_capture_" + System.currentTimeMillis() + ".jpg")
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        pendingPhotoUri = uri
        capture.launch(uri)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchFullResCamera()
    }
    val album = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull() ?: return@rememberLauncherForActivityResult
        acceptOriginal(bytes)
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        val uri = data?.data ?: data?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            ?: return@rememberLauncherForActivityResult
        val bytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull() ?: return@rememberLauncherForActivityResult
        acceptOriginal(bytes)
    }
    fun launchAlbum() {
        if (!PhotoQualityCompressor.canAddShot(shots.size)) return
        if (ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(context)) {
            album.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } else {
            val intent = android.content.Intent(android.content.Intent.ACTION_PICK).apply {
                setDataAndType(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*")
            }
            runCatching { gallery.launch(intent) }
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        BackOnlyTopBar(onBack)
        PromptRow("创建第一个知识包", "先把一份教材或课件交进来")
        Spacer(Modifier.weight(1f))
        if (shots.isEmpty()) {
            Column(
                Modifier
                    .width(358.dp)
                    .height(190.dp)
                    .dropZoneDash()
                    .clip(RoundedCornerShape(24.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            ) {
                Box(Modifier.size(64.dp).clip(CircleShape).background(QlutchTone.slot), contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(R.drawable.flow_icon_camera),
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                        contentScale = ContentScale.Fit,
                    )
                }
                Text("拍摄教材或课件", style = qlutchText(16, QlutchTone.ink, WelcomeType.notoSemiBold, FontWeight.SemiBold, lineSp = 22))
            }
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                shots.forEach { shot ->
                    Box(
                        Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(QlutchTone.slot),
                    ) {
                        Image(
                            bitmap = shot.preview,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .clickable(enabled = !busy) {
                                    shots = shots.filter { it.id != shot.id }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("×", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, bottom = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FooterNote("教材不用于训练模型")
            val packError = FlowLogic.sourcePageError(error)
            if (packError.isNotEmpty()) {
                Text(packError, style = qlutchText(13, QlutchTone.footer, WelcomeType.notoRegular, FontWeight.Normal))
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (shots.isNotEmpty()) {
                    PrimaryButton("确认上传", enabled = !busy) {
                        val paths = shots.mapIndexedNotNull { index, shot ->
                            runCatching {
                                val file = File(context.cacheDir, "ai-chat-flow-$index.jpg")
                                file.writeBytes(shot.bytes)
                                file.absolutePath
                            }.getOrNull()
                        }
                        if (paths.isNotEmpty()) onPhotosConfirmed(paths)
                    }
                }
                val canAdd = PhotoQualityCompressor.canAddShot(shots.size)
                PrimaryButton(
                    if (shots.isEmpty()) "拍照" else "继续拍照",
                    enabled = !busy && canAdd,
                ) {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                    if (granted) launchFullResCamera() else launcher.launch(Manifest.permission.CAMERA)
                }
                SecondaryButton(
                    "从相册选择",
                    enabled = !busy && canAdd,
                    onClick = { launchAlbum() },
                )
                SecondaryButton("更多导入方式", enabled = !busy, onClick = onMore)
            }
        }
    }
}

@Composable
private fun MoreScreen(
    error: String,
    busy: Boolean,
    onBack: () -> Unit,
    onUpload: (ByteArray, String, String?) -> Unit,
    onClosed: () -> Unit,
    onPaste: () -> Unit,
    onNoMaterial: () -> Unit,
) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@rememberLauncherForActivityResult
        val type = context.contentResolver.getType(uri) ?: "application/octet-stream"
        onUpload(bytes, type, null)
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            BackOnlyTopBar(onBack)
            PromptRow("用其他方式导入", "把教材或课件交进来")
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 16.dp, end = 16.dp, top = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    Modifier
                        .width(358.dp)
                        .height(190.dp)
                        .dropZoneDash()
                        .clickable { picker.launch("*/*") },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                ) {
                    Box(Modifier.size(64.dp).clip(CircleShape).background(QlutchTone.slot), contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(R.drawable.flow_icon_upload),
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            contentScale = ContentScale.Fit,
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("上传文件", style = qlutchText(16, QlutchTone.ink, WelcomeType.notoSemiBold, FontWeight.SemiBold))
                        Text("PDF、PPT、Word、图片或音频", style = qlutchText(13, QlutchTone.footer, WelcomeType.notoRegular, FontWeight.Normal))
                    }
                }
                HairlineLabel("或")
                Row(Modifier.width(358.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ImportChip("抖音", R.drawable.flow_icon_douyin, Modifier.weight(1f), shadowOffsetY = 0.dp, onClick = onClosed)
                    ImportChip("B站", R.drawable.flow_icon_bilibili, Modifier.weight(1f), onClick = onClosed)
                }
                ImportChip("粘贴笔记", R.drawable.flow_icon_paste, Modifier.width(358.dp), onClick = onPaste)
            }
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 34.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val shown = FlowLogic.sourcePageError(error)
                if (shown.isNotEmpty()) {
                    Text(shown, style = qlutchText(13, QlutchTone.footer, WelcomeType.notoRegular, FontWeight.Normal))
                }
                SecondaryButton("我没有材料", enabled = !busy, onClick = onNoMaterial)
            }
    }
}

@Composable
private fun PasteScreen(
    notes: String,
    error: String,
    busy: Boolean,
    onNotes: (String) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        BackOnlyTopBar(onBack)
        PromptRow("把笔记粘过来", "我会从里面挖掘知识点")
        Column(Modifier.weight(1f).padding(start = 16.dp, end = 16.dp, top = 24.dp)) {
            NotesField(notes, onNotes)
        }
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val shown = FlowLogic.sourcePageError(error)
            if (shown.isNotEmpty()) {
                Text(shown, style = qlutchText(13, QlutchTone.footer, WelcomeType.notoRegular, FontWeight.Normal))
            }
            PrimaryButton("继续", enabled = FlowLogic.notesContinueEnabled(notes) && !busy, onClick = onContinue)
        }
    }
}

@Composable
internal fun WaitScreen(
    jobId: String,
    generation: Int,
    error: String,
    busy: Boolean,
    onBack: () -> Unit,
    onPoll: () -> ApiOutcome<dev.qlutch.contract.KnowledgeJob>,
    onReady: () -> Unit,
    onPollError: (String) -> Unit,
    onRetry: () -> Unit,
) {
    var failed by remember(jobId, generation) { mutableStateOf(false) }
    var failureMessage by remember(jobId, generation) { mutableStateOf("") }
    var retryable by remember(jobId, generation) { mutableStateOf(false) }
    LaunchedEffect(jobId, generation) {
        if (jobId.isEmpty()) return@LaunchedEffect
        while (isActive) {
            val outcome = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { onPoll() }
            if (!isActive) return@LaunchedEffect
            when (outcome) {
                is ApiOutcome.Ok -> {
                    val status = outcome.value.status
                    val allow = FlowLogic.waitAllowsRetry(status, outcome.value.retryable)
                    val message = FlowLogic.waitFailureMessage(status, outcome.value.failure_message)
                    if (FlowLogic.waitReleasesHome(status)) {
                        onReady()
                        return@LaunchedEffect
                    }
                    if (FlowLogic.waitFailed(status)) {
                        failed = true
                        failureMessage = message
                        retryable = allow
                        return@LaunchedEffect
                    }
                    failed = false
                    failureMessage = ""
                    retryable = false
                }
                is ApiOutcome.Err -> onPollError(outcome.code)
                is ApiOutcome.Transport -> onPollError(outcome.reason)
            }
            delay(FlowLogic.JOB_POLL_INTERVAL_MILLIS)
        }
    }
    val shownError = FlowLogic.sourcePageError(error)
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        BackOnlyTopBar(onBack)
        if (failed) {
            PromptRow(FlowLogic.WAIT_FAIL_TITLE, failureMessage)
            Spacer(Modifier.weight(1f))
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 34.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (shownError.isNotEmpty()) {
                    Text(shownError, style = qlutchText(13, QlutchTone.footer, WelcomeType.notoRegular, FontWeight.Normal))
                }
                if (retryable) {
                    SecondaryButton("再试一次", enabled = !busy, onClick = onRetry)
                }
            }
        } else {
            PromptRow(FlowLogic.WAIT_TITLE, FlowLogic.WAIT_CAPTION)
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .width(358.dp)
                        .height(626.dp)
                        .clip(RoundedCornerShape(0.dp)),
                ) {
                    Image(
                        painter = painterResource(R.drawable.flow_reading_still),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                    )
                    ReadingGif(Modifier.fillMaxSize())
                }
                Text(
                    FlowLogic.WAIT_FOOTNOTE,
                    modifier = Modifier.width(358.dp),
                    style = qlutchText(16, QlutchTone.slate, WelcomeType.notoSemiBold, FontWeight.SemiBold, lineSp = 22),
                )
                WaitMeter(FlowLogic.waitMeterFraction())
                if (shownError.isNotEmpty()) {
                    Text(shownError, style = qlutchText(13, QlutchTone.footer, WelcomeType.notoRegular, FontWeight.Normal))
                }
            }
        }
    }
}

@Composable
private fun ReadingGif(modifier: Modifier) {
    val context = LocalContext.current
    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            ImageView(viewContext).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                val source = ImageDecoder.createSource(context.resources, R.raw.reading_2s)
                val drawable = ImageDecoder.decodeDrawable(source)
                if (drawable is AnimatedImageDrawable) {
                    drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                }
                setImageDrawable(drawable)
                (drawable as? Animatable)?.start()
            }
        },
        onRelease = { view ->
            (view.drawable as? Animatable)?.stop()
        },
    )
}
