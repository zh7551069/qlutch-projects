package cn.com.qlutch.app.chat

import cn.com.qlutch.app.chat.course.CourseFlow

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.platform.LocalView
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import android.graphics.Rect
import android.view.ViewTreeObserver
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import cn.com.qlutch.app.ApiConfig
import cn.com.qlutch.app.AuthSession
import cn.com.qlutch.app.flow.ApiOutcome
import cn.com.qlutch.app.flow.HttpIdentityApi
import cn.com.qlutch.app.home.PackNodeView
import cn.com.qlutch.app.ui.ActionButton
import cn.com.qlutch.app.ui.PublicConfirmDialog
import cn.com.qlutch.app.ui.SearchCapsule
import cn.com.qlutch.app.ui.SearchCapsuleHeight
import cn.com.qlutch.app.ui.PublicMorphLoading
import cn.com.qlutch.app.ui.ActionButtonType
import cn.com.qlutch.app.ui.CircleIconButton
import cn.com.qlutch.app.ui.ResourceChip
import cn.com.qlutch.app.ui.ResourceChipKind
import cn.com.qlutch.app.ui.TopToastCenter
import cn.com.qlutch.app.ui.TopToastKind
import cn.com.qlutch.app.live.LiveEntryMode
import cn.com.qlutch.app.live.LiveHost
import cn.com.qlutch.app.live.LiveRules
import cn.com.qlutch.app.live.PackGateResult
import cn.com.qlutch.app.shell.ShellRemote
import cn.com.qlutch.app.ui.HeaderBackChevron
import cn.com.qlutch.app.ui.designDp
import cn.com.qlutch.app.ui.PackMoreDots
import cn.com.qlutch.app.ui.PACK_DOTS_PITCH
import cn.com.qlutch.app.ui.PACK_DOTS_DOT
import cn.com.qlutch.app.ui.PACK_DOTS_BOX
import cn.com.qlutch.app.ui.CircleIconMark
import cn.com.qlutch.app.ui.CircleIconKind
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.gestures.detectTransformGestures
import cn.com.qlutch.app.ui.PackMenuPositionProvider
import cn.com.qlutch.app.ui.PublicIcon
import cn.com.qlutch.app.ui.PublicIconMark
import cn.com.qlutch.app.ui.PublicKnowledgeMap
import cn.com.qlutch.app.ui.PublicSheet
import cn.com.qlutch.app.ui.PublicTone
import cn.com.qlutch.app.ui.QlutchSurface
import cn.com.qlutch.app.ui.publicContentScale
import cn.com.qlutch.app.ui.showCapsule
import cn.com.qlutch.app.wireRequest
import dev.qlutch.contract.PracticeCardGenerationJob
import dev.qlutch.contract.parseKnowledgePackMap
import dev.qlutch.contract.parsePracticeCardGenerationJob
import java.io.File
import java.util.UUID
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import cn.com.qlutch.app.R
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.launch
import kotlin.concurrent.thread

private val PageBgLight = Color(0xFFF6F8FF)
private val PageBg: Color
    get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else PageBgLight
private val Ink = Color(0xFF0F172A)
private val Muted = Color(0xFF64748B)
private val CardLine = Color(0xFFE4E8F5)
private val SelectedFill = Color(0xFFE4FAF5)
private val SelectedStroke = Color(0xFF00BFA6)
private val NoteMuted = Color(0xFF5B6185)

class AiChatActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 状态栏区域改成当前聊天背景。不改导航栏。
        // Android 15 以下窗口默认适配系统栏；setDecorFitsSystemWindows(false) 会连导航栏一起铺开。
        // 这些系统只把状态栏涂成页面背景，窗口仍停在导航栏上方。
        // Android 15 起目标版本已强制边到边，状态栏颜色不再生效，才让内容铺到状态栏下。
        if (android.os.Build.VERSION.SDK_INT >= 35) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.isStatusBarContrastEnforced = false
        } else if (android.os.Build.VERSION.SDK_INT >= 29) {
            window.isStatusBarContrastEnforced = false
        }
        val fromFlow = intent.getBooleanExtra(EXTRA_FROM_FLOW, false)
        val paths = intent.getStringArrayListExtra(EXTRA_PHOTO_PATHS).orEmpty()
        val sessionId = intent.getStringExtra(EXTRA_SESSION_ID).orEmpty()
        val lessonPackId = intent.getStringExtra(EXTRA_PACK_ID).orEmpty()
        val selectStep = intent.getBooleanExtra(EXTRA_SELECT_STEP, false)
        val showRegen = intent.getBooleanExtra(EXTRA_SHOW_REGEN, false)
        val lessonCourseId = intent.getStringExtra(EXTRA_COURSE_ID).orEmpty()
        setContent {
            QlutchSurface {
                val dark = cn.com.qlutch.app.ui.qlutchDarkActive()
                val view = LocalView.current
                SideEffect {
                    val window = (view.context as ComponentActivity).window
                    // Dark theme: light status bar icons. Off: restore dark icons. Do not change navigation bar.
                    WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !dark
                    if (android.os.Build.VERSION.SDK_INT < 35) {
                        window.statusBarColor = PageBg.toArgb()
                    }
                }
                AiChatScreen(
                    fromFlow = fromFlow,
                    photoPaths = paths,
                    initialSessionId = sessionId,
                    lessonPackId = lessonPackId,
                    selectStepCourse = selectStep,
                    openRegenConfirm = showRegen,
                    lessonCourseId = lessonCourseId,
                    onBack = { finish() },
                    onDeletedHome = {
                        setResult(RESULT_OK, Intent().putExtra(EXTRA_DELETE_HOME, true))
                        finish()
                    },
                    onGoHome = {
                        // 注册路径进入首页：清掉下面的注册流程（FlowActivity），返回键不会再回到注册拍照。
                        val home = Intent(this, cn.com.qlutch.app.MainActivity::class.java)
                            .putExtra(cn.com.qlutch.app.MainActivity.EXTRA_ACCESS, AuthSession.storageKey())
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        startActivity(home)
                        finish()
                    },
                    onOpenPack = { packId ->
                        val open = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("qlutch://pack/$packId"))
                        open.setPackage(packageName)
                        startActivity(open)
                        finish()
                    },
                )
            }
        }
    }

    companion object {
        const val EXTRA_FROM_FLOW = "from_flow"
        const val EXTRA_DELETE_HOME = "delete_home"
        const val EXTRA_PHOTO_PATHS = "photo_paths"
        const val EXTRA_SESSION_ID = "session_id"
        const val EXTRA_PACK_ID = "pack_id"
        const val EXTRA_SELECT_STEP = "select_step"
        const val EXTRA_SHOW_REGEN = "show_regen"
        const val EXTRA_COURSE_ID = "course_id"
        fun intent(
            context: Context,
            fromFlow: Boolean = false,
            photoPaths: List<String> = emptyList(),
            sessionId: String = "",
        ): Intent =
            Intent(context, AiChatActivity::class.java)
                .putExtra(EXTRA_FROM_FLOW, fromFlow)
                .putStringArrayListExtra(EXTRA_PHOTO_PATHS, ArrayList(photoPaths.take(5)))
                .putExtra(EXTRA_SESSION_ID, sessionId)
    }
}

@Composable
internal fun AiChatScreen(
    fromFlow: Boolean,
    photoPaths: List<String>,
    onBack: () -> Unit,
    onDeletedHome: () -> Unit,
    onOpenPack: (String) -> Unit,
    onGoHome: () -> Unit = onDeletedHome,
    initialSessionId: String = "",
    lessonPackId: String = "",
    selectStepCourse: Boolean = false,
    openRegenConfirm: Boolean = false,
    lessonCourseId: String = "",
) {
    val leaveScope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val sessionUserId = AuthSession.storageKey().ifBlank { AuthSession.currentAccess() }
    // 保存面板「保存」成功后为 true；跨配置变更保留。
    var savedSuccessfully by rememberSaveable { mutableStateOf(false) }
    val firstPackMarked = remember { AtomicBoolean(false) }
    var leaving by remember { mutableStateOf(false) }

    suspend fun ensureFirstPackMarked() {
        if (!AiChatLogic.shouldMarkFirstPackDone(fromFlow, savedSuccessfully)) return
        if (firstPackMarked.get()) return
        val ok = withContext(Dispatchers.IO) { markFirstPackDone() }
        if (ok) firstPackMarked.set(true)
    }

    fun leave(toHome: Boolean) {
        if (!toHome) {
            onBack()
            return
        }
        if (leaving) return
        leaving = true
        leaveScope.launch {
            // 保存成功时的标记若失败，离开首页前再试一次，保证再次打开 App 按已完成进入首页。
            ensureFirstPackMarked()
            onGoHome()
        }
    }

    BackHandler(enabled = fromFlow) {
        leave(AiChatLogic.backGoesHome(fromFlow, savedSuccessfully))
    }
    var state by remember {
        mutableStateOf(
            AiChatLogic.State(
                title = "Qlutch AI",
                packId = lessonPackId,
                mode = if (selectStepCourse) AiChatLogic.LearningMode.StepByStep else AiChatLogic.LearningMode.Memory,
            ),
        )
    }
    var showDelete by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    var racingOpen by remember { mutableStateOf(false) }
    var showGear by remember { mutableStateOf(false) }
    var previewPath by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }
    var mapNodes by remember { mutableStateOf<List<PackNodeView>>(emptyList()) }
    var saving by remember { mutableStateOf(false) }
    var recognizing by remember { mutableStateOf(initialSessionId.isBlank() && lessonPackId.isBlank()) }
    var lessonFailToasted by remember { mutableStateOf(false) }
    var composerThinking by remember { mutableStateOf(false) }
    var retrying by remember { mutableStateOf(false) }
    // 题卡生成的开始时间（服务端 created_at）与用户是否点了停止。
    var practiceStartedAtMs by remember { mutableStateOf<Long?>(null) }
    var generationShownAtMs by remember { mutableStateOf<Long?>(null) }
    var stopRequested by remember { mutableStateOf(false) }
    var stopping by remember { mutableStateOf(false) }
    var showCourse by remember { mutableStateOf(false) }
    var courseTitle by remember { mutableStateOf("") }
    // 课程进度保存在聊天页：关闭课程只收起界面，再点「开始课程」从原进度继续；聊天页不显示进度。
        var courseState by remember { mutableStateOf<cn.com.qlutch.app.chat.course.CourseLogic.State?>(null) }
    var chatSessionId by remember { mutableStateOf(initialSessionId) }
    var importSessionKey by remember { mutableStateOf("") }
    var restoredFromSession by remember { mutableStateOf(false) }
    var storedCourseProgress by remember { mutableStateOf(0) }
    var shownPhotoPaths by remember { mutableStateOf(photoPaths) }
    var showRegenConfirm by remember { mutableStateOf(openRegenConfirm) }
    var regenerating by remember { mutableStateOf(false) }
    var courseRefs by remember { mutableStateOf<List<LocalChatSessions.SessionCourseRef>>(emptyList()) }
    var activeCourseId by remember { mutableStateOf(lessonCourseId) }
    var activeCoursePackId by remember { mutableStateOf("") }
    var versionNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var pendingCourseDisplayTitle by remember { mutableStateOf("") }
    var headerHeightPx by remember { mutableStateOf(0) }
    var suppressSessionPersist by remember { mutableStateOf(initialSessionId.isNotBlank()) }
    LaunchedEffect(initialSessionId) {
        if (initialSessionId.isBlank() || restoredFromSession) return@LaunchedEffect
        val stored = LocalChatSessions.get(context, sessionUserId, initialSessionId) ?: return@LaunchedEffect
        chatSessionId = stored.id
        importSessionKey = stored.importKey
        storedCourseProgress = stored.courseProgress.coerceIn(0, 100)
        val restored = LocalChatSessions.decodeState(stored.snapshotJson)
        if (restored != null) {
            state = restored
            recognizing = false
            if (stored.courseTitle.isNotBlank()) courseTitle = stored.courseTitle
            storedCourseProgress = stored.courseProgress.coerceIn(0, 100)
            if (stored.hasCourseCard && stored.courseId.isNotBlank()) {
                state = AiChatLogic.withCourseCard(state, stored.courseId)
            }
        } else if (stored.title.isNotBlank()) {
            state = state.copy(
                title = stored.title,
                packId = stored.packId,
                phase = AiChatLogic.Phase.Landing,
                landingPinned = true,
            )
            recognizing = false
        } else {
            recognizing = false
        }
        val copies = LocalChatSessions.sessionPhotoPaths(context, stored.id)
        if (copies.isNotEmpty()) {
            shownPhotoPaths = copies
        } else if (photoPaths.isNotEmpty()) {
            shownPhotoPaths = LocalChatSessions.copyPhotosForSession(context, stored.id, photoPaths).ifEmpty { photoPaths }
        }
        courseRefs = LocalChatSessions.loadCourseRefs(context, stored.id)
        courseRefs.forEach { ref -> state = AiChatLogic.withCourseCard(state, ref.courseId) }
        versionNames = LocalChatSessions.loadVersionNames(context, stored.id)
        if (stored.courseId.isNotBlank()) activeCourseId = stored.courseId
        restoredFromSession = true
    }
    LaunchedEffect(restoredFromSession, state.phase, state.packId) {
        if (!restoredFromSession) return@LaunchedEffect
        if (state.phase != AiChatLogic.Phase.MapReady || state.packId.isBlank()) return@LaunchedEffect
        val bearer = AuthSession.currentAccess()
        if (bearer.isBlank()) return@LaunchedEffect
        mapNodes = withContext(Dispatchers.IO) { loadMapNodes(bearer, state.packId) }
    }
    // 课程准备时写入知识包的标题；记忆模式保存复用该包时用来判断面板名称是否改过。
    var preparedPackTitle by remember { mutableStateOf("") }
    LaunchedEffect(state, chatSessionId, restoredFromSession) {
        if (chatSessionId.isBlank()) return@LaunchedEffect
        if (initialSessionId.isNotBlank() && !restoredFromSession) return@LaunchedEffect
        if (suppressSessionPersist) {
            suppressSessionPersist = false
            return@LaunchedEffect
        }
        LocalChatSessions.saveSnapshot(
            context = context,
            userId = sessionUserId,
            sessionId = chatSessionId,
            snapshotJson = LocalChatSessions.encodeState(state),
            title = LocalChatSessions.listTitle(
                recognizedTitle = state.packName,
                packName = preparedPackTitle,
                courseName = courseState?.content?.courseTitle?.takeIf { it.isNotBlank() } ?: courseTitle,
                courseMode = state.mode == AiChatLogic.LearningMode.StepByStep,
            ),
            packId = state.packId,
            touchActivity = true,
        )
    }
    // 照片导入后还没有知识包时，点「开始课程」先建包并上传材料。准备期间「开始课程」和三张模式卡片都不可点。
    var preparingCourse by remember { mutableStateOf(false) }
    // 已 PUT 成功的照片：本地路径 → material_id。部分成功时 firstMaterialId 保持为空，重试只补没记录的照片。
    var uploadedPhotos by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    LaunchedEffect(
        courseState?.courseId,
        chatSessionId,
        courseState?.learnedExplains,
        courseState?.practicedQuestions,
        courseState?.deletedOriginalIndexes,
        courseState?.content,
    ) {
        val cid = courseState?.courseId.orEmpty()
        if (cid.isBlank() || chatSessionId.isBlank()) return@LaunchedEffect
        if (courseState?.content == null) return@LaunchedEffect
        val frac = courseState?.let {
            cn.com.qlutch.app.chat.course.CourseLogicExt.progressFraction(
                it.content?.steps.orEmpty(), it.deletedOriginalIndexes, it.learnedExplains, it.practicedQuestions,
            )
        } ?: 0f
        val pct = (frac * 100f).toInt().coerceIn(0, 100)
        storedCourseProgress = pct
        val courseName = courseState?.content?.courseTitle?.takeIf { it.isNotBlank() } ?: courseTitle
        val title = LocalChatSessions.listTitle(
            recognizedTitle = state.packName,
            packName = preparedPackTitle,
            courseName = courseName,
            courseMode = state.mode == AiChatLogic.LearningMode.StepByStep,
        )
        LocalChatSessions.attachCourseCard(
            context = context,
            userId = sessionUserId,
            sessionId = chatSessionId,
            courseId = cid,
            courseTitle = courseName,
            progress = pct,
        )
        state = AiChatLogic.withCourseCard(state, cid)
        LocalChatSessions.updateTitle(context, sessionUserId, chatSessionId, title)
        val packForCourse = activeCoursePackId.ifBlank { state.packId }
        val display = pendingCourseDisplayTitle.ifBlank {
            courseRefs.firstOrNull { it.courseId == cid }?.title?.ifBlank { courseName } ?: courseName
        }
        if (courseRefs.none { it.courseId == cid }) {
            val nextRefs = courseRefs + LocalChatSessions.SessionCourseRef(cid, packForCourse, display)
            courseRefs = nextRefs
            LocalChatSessions.saveCourseRefs(context, chatSessionId, nextRefs)
        }
        if (pendingCourseDisplayTitle.isNotBlank()) pendingCourseDisplayTitle = ""
        if (activeCourseId.isBlank()) activeCourseId = cid
    }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.phase) {
        while (state.phase == AiChatLogic.Phase.GeneratingCards) {
            nowMs = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000)
        }
    }

    fun runSave() {
        if (saving) return
        saving = true
        val name = state.packName.ifBlank { "未命名知识包" }
        val existingPack = state.packId
        val existingMaterial = state.firstMaterialId
        val done = uploadedPhotos
        val knownTitle = preparedPackTitle
        val progress = UploadProgress(done)
        thread {
            val result = saveAndImport(
                photoPaths = shownPhotoPaths,
                packName = name,
                existingPackId = existingPack,
                existingMaterialId = existingMaterial,
                uploaded = done,
                existingPackTitle = knownTitle,
                progress = progress,
            )
            Handler(Looper.getMainLooper()).post {
                saving = false
                uploadedPhotos = progress.uploaded
                // 标题已写回（即使之后上传或建作业失败），比较用的当前标题更新为写回后的名称。
                progress.writtenTitle?.let { preparedPackTitle = it }
                if (result == null) {
                    state = AiChatLogic.onFailed(state.copy(packName = name))
                } else {
                    savedSuccessfully = true
                    if (AiChatLogic.shouldMarkFirstPackDone(fromFlow, true)) {
                        thread {
                            if (markFirstPackDone()) firstPackMarked.set(true)
                        }
                    }
                    state = AiChatLogic.onSaved(
                        state.copy(packName = name),
                        jobId = result.jobId,
                        packId = result.packId,
                        firstMaterialId = result.materialId,
                        photoCount = shownPhotoPaths.size,
                    )
                    showGear = false
                }
            }
        }
    }

    fun runRecognize(fromRetry: Boolean = false) {
        if (fromRetry) {
            if (retrying) return
            retrying = true
        }
        recognizing = true
        state = if (fromRetry) {
            AiChatLogic.onRetry(state)
        } else {
            AiChatLogic.beginTitleRecognition(state)
        }
        thread {
            val prepared = preparePackAndRecognize(photoPaths)
            Handler(Looper.getMainLooper()).post {
                recognizing = false
                if (fromRetry) retrying = false
                if (prepared == null) {
                    showCapsule(AiChatLogic.RECOGNIZE_FAIL)
                    state = AiChatLogic.onFailed(state)
                } else {
                    state = AiChatLogic.afterFirstThought(state, packName = prepared.title)
                }
            }
        }
    }

    fun runRetryImport() {
        if (retrying) return
        if (!AiChatLogic.canRetryExistingJob(state)) {
            runRecognize(fromRetry = true)
            return
        }
        retrying = true
        val mapReady = state.importMapReady
        state = AiChatLogic.onRetry(state)
        if (mapReady) {
            retrying = false
            return
        }
        val packId = state.packId
        val materialId = state.firstMaterialId
        thread {
            val jobId = retryImport(packId, materialId)
            Handler(Looper.getMainLooper()).post {
                retrying = false
                if (jobId == null) {
                    state = AiChatLogic.onFailed(state)
                } else {
                    state = state.copy(jobId = jobId, phase = AiChatLogic.Phase.GeneratingCards)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (initialSessionId.isNotBlank()) return@LaunchedEffect
        if (lessonPackId.isNotBlank()) {
            recognizing = false
            state = AiChatLogic.afterFirstThought(state, packName = state.packName)
            return@LaunchedEffect
        }
        runRecognize(fromRetry = false)
    }

    LaunchedEffect(state.retryCards.size, lessonPackId) {
        if (lessonPackId.isBlank() || state.retryCards.isEmpty() || lessonFailToasted) return@LaunchedEffect
        lessonFailToasted = true
        showCapsule("生成失败")
    }


    fun rememberVersions(extra: String) {
        val base = state.packName.ifBlank { courseTitle }.ifBlank { "未命名知识包" }
        val merged = (versionNames + listOf(base, extra)).filter { it.isNotBlank() }.distinct()
        versionNames = merged
        if (chatSessionId.isNotBlank()) LocalChatSessions.saveVersionNames(context, chatSessionId, merged)
    }

    fun regenerateMemory(newVersion: Boolean) {
        if (regenerating || saving) return
        regenerating = true
        val photos = shownPhotoPaths.ifEmpty { photoPaths }
        val base = state.packName.ifBlank { "未命名知识包" }
        val existingPack = state.packId
        val existingMaterial = state.firstMaterialId
        val done = uploadedPhotos
        val knownTitle = preparedPackTitle
        val names = versionNames + listOf(base, preparedPackTitle) + courseRefs.map { it.title }
        val nextName = if (newVersion) AiChatLogic.nextVersionName(base, names) else base
        thread {
            val result = if (newVersion) {
                saveAndImport(
                    photoPaths = photos,
                    packName = nextName,
                    existingPackId = "",
                    existingMaterialId = "",
                    uploaded = emptyMap(),
                )
            } else {
                saveAndImport(
                    photoPaths = photos,
                    packName = base,
                    existingPackId = existingPack,
                    existingMaterialId = existingMaterial,
                    uploaded = done,
                    existingPackTitle = knownTitle,
                )
            }
            Handler(Looper.getMainLooper()).post {
                regenerating = false
                if (result == null) {
                    // 失败不把原来的内容先删掉。
                    showCapsule(AiChatLogic.FAIL_GENERATE)
                } else {
                    if (newVersion) {
                        rememberVersions(nextName)
                        state = state.copy(packName = nextName)
                    }
                    uploadedPhotos = if (newVersion) emptyMap() else uploadedPhotos
                    mapNodes = emptyList()
                    state = AiChatLogic.onSaved(
                        state.copy(packName = if (newVersion) nextName else base),
                        jobId = result.jobId,
                        packId = result.packId,
                        firstMaterialId = result.materialId,
                        photoCount = photos.size,
                    )
                }
            }
        }
    }

    fun regenerateCourse(newVersion: Boolean) {
        if (regenerating || preparingCourse) return
        regenerating = true
        val photos = shownPhotoPaths.ifEmpty { photoPaths }
        val base = courseTitle.ifBlank { state.packName }.ifBlank { "未命名知识包" }
        val names = versionNames + listOf(base, state.packName) + courseRefs.map { it.title }
        val oldCourseId = activeCourseId.ifBlank { courseState?.courseId.orEmpty() }.ifBlank {
            courseRefs.lastOrNull()?.courseId.orEmpty()
        }
        val oldPackId = activeCoursePackId.ifBlank { state.packId }.ifBlank { lessonPackId }
        val lessonFail = if (lessonPackId.isNotBlank()) "生成失败" else AiChatLogic.FAIL_GENERATE
        if (!newVersion) {
            if (oldCourseId.isBlank() || oldPackId.isBlank()) {
                regenerating = false
                showCapsule(lessonFail)
                return
            }
            thread {
                val bearer = AuthSession.currentAccess()
                val result = if (bearer.isBlank()) null else cn.com.qlutch.app.chat.course.CourseRemote.regenerate(bearer, oldPackId, oldCourseId)
                Handler(Looper.getMainLooper()).post {
                    regenerating = false
                    if (result == null || !result.ok || result.content == null) {
                        showCapsule(lessonFail)
                    } else {
                        courseState = cn.com.qlutch.app.chat.course.CourseLogic.bindContent(
                            state = courseState ?: cn.com.qlutch.app.chat.course.CourseLogic.initial(base),
                            courseId = result.courseId.ifBlank { oldCourseId },
                            nodeId = result.nodeId,
                            content = result.content!!,
                            accentColor = result.accentColor,
                        )
                        activeCourseId = result.courseId.ifBlank { oldCourseId }
                        activeCoursePackId = oldPackId
                        if (lessonPackId.isNotBlank()) onBack() else showCourse = true
                    }
                }
            }
            return
        }
        val nextName = AiChatLogic.nextVersionName(base, names)
        thread {
            val bearer = AuthSession.currentAccess()
            val prepared = if (lessonPackId.isNotBlank()) {
                CoursePackResult(lessonPackId, emptyMap(), true, "")
            } else {
                prepareCoursePack(photos, nextName, "", emptyMap())
            }
            val ensured = if (prepared.allUploaded && prepared.packId.isNotBlank() && bearer.isNotBlank()) {
                if (lessonPackId.isNotBlank()) {
                    cn.com.qlutch.app.chat.course.CourseRemote.ensureNewVersion(bearer, prepared.packId, nextName)
                } else {
                    cn.com.qlutch.app.chat.course.CourseRemote.ensure(bearer, prepared.packId, "")
                }
            } else null
            Handler(Looper.getMainLooper()).post {
                regenerating = false
                if (ensured == null || !ensured.ok || ensured.courseId.isBlank()) {
                    showCapsule(lessonFail)
                } else if (lessonPackId.isNotBlank()) {
                    onBack()
                } else {
                    rememberVersions(nextName)
                    pendingCourseDisplayTitle = nextName
                    val ref = LocalChatSessions.SessionCourseRef(ensured.courseId, prepared.packId, nextName)
                    val nextRefs = courseRefs.filterNot { it.courseId == ref.courseId } + ref
                    courseRefs = nextRefs
                    if (chatSessionId.isNotBlank()) LocalChatSessions.saveCourseRefs(context, chatSessionId, nextRefs)
                    state = AiChatLogic.withCourseCard(state, ensured.courseId)
                    activeCourseId = ensured.courseId
                    activeCoursePackId = prepared.packId
                    courseState = if (ensured.content != null) {
                        cn.com.qlutch.app.chat.course.CourseLogic.bindContent(
                            state = cn.com.qlutch.app.chat.course.CourseLogic.initial(nextName),
                            courseId = ensured.courseId,
                            nodeId = ensured.nodeId,
                            content = ensured.content!!,
                            accentColor = ensured.accentColor,
                        )
                    } else {
                        cn.com.qlutch.app.chat.course.CourseLogic.initial(nextName)
                    }
                    showCourse = true
                }
            }
        }
    }

    LaunchedEffect(state.phase, state.jobId) {
        if (state.phase != AiChatLogic.Phase.GeneratingCards || state.jobId.isBlank()) return@LaunchedEffect
        // New generation attempt: restart the elapsed clock and clear an earlier stop.
        practiceStartedAtMs = null
        generationShownAtMs = System.currentTimeMillis()
        stopRequested = false
        stopping = false
        val jobId = state.jobId
        val packId = state.packId
        if (!state.importMapReady) {
            while (true) {
                kotlinx.coroutines.delay(1200)
                val polled = withContext(Dispatchers.IO) {
                    val bearer = AuthSession.currentAccess()
                    if (bearer.isBlank()) null to null
                    else bearer to HttpIdentityApi().getJob(bearer, jobId)
                }
                val bearer = polled.first
                val job = polled.second
                if (bearer.isNullOrBlank()) {
                    state = AiChatLogic.onFailed(state)
                    return@LaunchedEffect
                }
                if (job == null) continue
                when (job) {
                    is ApiOutcome.Ok -> {
                        if (job.value.status.contains("failed")) {
                            state = AiChatLogic.onFailed(state)
                            return@LaunchedEffect
                        }
                        if (AiChatLogic.isImportMapReady(job.value.map_ready, job.value.status)) {
                            state = state.copy(importMapReady = true)
                            val outline = withContext(Dispatchers.IO) { loadMapOutline(bearer, packId) }
                            state = AiChatLogic.onMapLoaded(state, outline.chapters, outline.points)
                            break
                        }
                    }
                    else -> {
                    }
                }
            }
        }
        var practiceJobId = state.practiceJobId
        if (practiceJobId.isBlank()) {
            val started = withContext(Dispatchers.IO) {
                val bearer = AuthSession.currentAccess()
                val targetCards = if (state.gear.targetCardsOn) {
                    state.gear.targetCards.toIntOrNull()?.takeIf { n -> n > 0 }
                } else {
                    null
                }
                if (bearer.isBlank()) null else startPracticeGeneration(bearer, packId, targetCards)
            }
            if (started == null) {
                state = AiChatLogic.onFailed(state)
                return@LaunchedEffect
            }
            practiceStartedAtMs = started.createdAtMs
            if (AiChatLogic.isPracticeFailed(started.job.status)) {
                state = AiChatLogic.onFailed(state)
                return@LaunchedEffect
            }
            if (AiChatLogic.shouldShowMap(started.job.status)) {
                val bearer = AuthSession.currentAccess()
                mapNodes = withContext(Dispatchers.IO) { loadMapNodes(bearer, packId) }
                state = AiChatLogic.onMapReady(state)
                return@LaunchedEffect
            }
            practiceJobId = started.job.job_id
            state = state.copy(practiceJobId = practiceJobId)
            state = aiChatPracticeJobState(state, started.job)
            if (stopRequested && !AiChatLogic.shouldShowMap(started.job.status)) {
                val stopped = withContext(Dispatchers.IO) {
                    val bearer = AuthSession.currentAccess()
                    if (bearer.isBlank()) null else cancelPracticeGeneration(bearer, practiceJobId)
                }
                if (stopped != null) {
                    if (AiChatLogic.shouldShowMap(stopped.status)) {
                        mapNodes = withContext(Dispatchers.IO) { loadMapNodes(AuthSession.currentAccess(), packId) }
                        state = AiChatLogic.onMapReady(state)
                    } else {
                        state = AiChatLogic.onFailed(state)
                    }
                    return@LaunchedEffect
                }
            }
        }
        while (true) {
            kotlinx.coroutines.delay(1200)
            val polled = withContext(Dispatchers.IO) {
                val bearer = AuthSession.currentAccess()
                if (bearer.isBlank()) null to null
                else bearer to getPracticeGenerationPoll(bearer, practiceJobId)
            }
            val bearer = polled.first
            val poll = polled.second
            if (bearer.isNullOrBlank()) {
                state = AiChatLogic.onFailed(state)
                return@LaunchedEffect
            }
            if (poll == null) continue
            if (poll.createdAtMs != null) practiceStartedAtMs = poll.createdAtMs
            var job = poll.job
            state = aiChatPracticeJobState(state, job)
            if (stopRequested && !AiChatLogic.shouldShowMap(job.status) && !AiChatLogic.isPracticeFailed(job.status)) {
                val stopped = withContext(Dispatchers.IO) { cancelPracticeGeneration(bearer, practiceJobId) }
                if (stopped == null) continue
                job = stopped
                stopRequested = false
            }
            when {
                AiChatLogic.shouldShowMap(job.status) -> {
                    mapNodes = withContext(Dispatchers.IO) { loadMapNodes(bearer, job.pack_id) }
                    state = AiChatLogic.onMapReady(state)
                    return@LaunchedEffect
                }
                AiChatLogic.isPracticeFailed(job.status) -> {
                    state = AiChatLogic.onFailed(state)
                    return@LaunchedEffect
                }
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(PageBg).statusBarsPadding()) {
        val scale = publicContentScale(maxWidth.value)
        val headerDensity = LocalDensity.current
        Column(
            Modifier
                .fillMaxSize()
                .padding(bottom = chatKeyboardBottomPadding())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(with(headerDensity) { headerHeightPx.toDp() }))


            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // User-sent photos sit on the right. The horizontalScroll viewport fills the
                // width, so the scrolling Row is at least viewport-wide and arranges items to the end.
                if (shownPhotoPaths.isNotEmpty()) {
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val viewportWidth = maxWidth
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .widthIn(min = viewportWidth),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        ) {
                            shownPhotoPaths.take(5).forEach { path ->
                                val bmp = remember(path) {
                                    runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
                                }
                                Box(
                                    Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(cn.com.qlutch.app.ui.qlutchSurface())
                                        .clickable { previewPath = path },
                                ) {
                                    if (bmp != null) {
                                        Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                    }
                                    Box(
                                        Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(4.dp)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.92f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        PublicIconMark(PublicIcon.Search, Modifier.size(12.dp), PublicTone.ink)
                                    }
                                }
                            }
                        }
                    }
                }

                val titlePending = AiChatLogic.titleSummaryPending(state, recognizing)
                AiChatAvatarHeader(
                    waiting = titlePending && !AiChatLogic.showLandingBlock(state),
                    scale = scale,
                )

                // Rows follow the order they appeared (state.timeline): history stays in place,
                // a retry card is appended at the end, and content after a retry goes below it.
                state.timeline.forEach { entry ->
                    when (entry.kind) {
                        AiChatLogic.TimelineKind.CourseCard -> {
                            val cardRef = courseRefs.firstOrNull { it.courseId == entry.id }
                            SessionCourseCard(
                                title = cardRef?.title?.takeIf { it.isNotBlank() }
                                    ?: courseTitle.ifBlank { state.packName }.ifBlank { "分步课程" },
                                progress = run {
                                    val st = courseState
                                    if (st?.content != null) {
                                        val frac = cn.com.qlutch.app.chat.course.CourseLogicExt.progressFraction(
                                            st.content?.steps.orEmpty(),
                                            st.deletedOriginalIndexes,
                                            st.learnedExplains,
                                            st.practicedQuestions,
                                        )
                                        (frac * 100f).toInt().coerceIn(0, 100)
                                    } else {
                                        storedCourseProgress.coerceIn(0, 100)
                                    }
                                },
                                scale = scale,
                                onOpen = {
                                    val ref = courseRefs.firstOrNull { it.courseId == entry.id }
                                    val pack = ref?.packId?.ifBlank { state.packId } ?: state.packId
                                    if (activeCourseId.isNotBlank() && activeCourseId != entry.id) {
                                        courseState = null
                                    }
                                    activeCourseId = entry.id
                                    activeCoursePackId = pack
                                    showCourse = true
                                },
                                onShare = { },
                            )
                        }
                        AiChatLogic.TimelineKind.Landing -> if (AiChatLogic.showLandingBlock(state)) {
                            val interactive = AiChatLogic.landingInteractive(state)
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ModeCard(
                            title = "记忆模式",
                            subtitle = "生成题卡",
                            iconRes = R.drawable.ai_chat_mode_memory,
                            selected = state.mode == AiChatLogic.LearningMode.Memory,
                            scale = scale,
                            enabled = interactive && !preparingCourse,
                        ) {
                            state = state.copy(mode = AiChatLogic.LearningMode.Memory)
                        }
                        ModeCard(
                            title = "笔记",
                            subtitle = "生成笔记",
                            iconRes = R.drawable.ai_chat_mode_notes,
                            selected = state.mode == AiChatLogic.LearningMode.Notes,
                            scale = scale,
                            enabled = interactive && !preparingCourse,
                        ) {
                            state = state.copy(mode = AiChatLogic.LearningMode.Notes)
                            showCapsule(AiChatLogic.TOAST_CLOSED)
                        }
                        ModeCard(
                            title = "分步课程",
                            subtitle = state.packName.ifBlank { null },
                            iconRes = R.drawable.ai_chat_mode_step,
                            selected = state.mode == AiChatLogic.LearningMode.StepByStep,
                            scale = scale,
                            enabled = interactive && !preparingCourse,
                        ) {
                            state = state.copy(mode = AiChatLogic.LearningMode.StepByStep)
                        }
                        if (interactive) {
                            AiChatLogic.primaryLabel(
                                state.mode,
                                memoryGenerated = AiChatLogic.memoryGenerated(state),
                                courseGenerated = AiChatLogic.courseGenerated(state, courseRefs.isNotEmpty()),
                            )?.let { label ->
                                ActionButton(
                                    type = ActionButtonType.Primary,
                                    label = label,
                                    loading = (preparingCourse && state.mode == AiChatLogic.LearningMode.StepByStep) || regenerating,
                                    onClick = {
                                        if (label == "重新生成") {
                                            showRegenConfirm = true
                                            return@ActionButton
                                        }
                                        fun rememberSessionOnStart(sessionMode: String) {
                                            // 从列表恢复的会话若没有 importKey，沿用已有 chatSessionId，不另建。
                                            if (chatSessionId.isNotBlank() && importSessionKey.isBlank()) return
                                            if (importSessionKey.isBlank()) {
                                                importSessionKey = "imp_" + System.currentTimeMillis()
                                            }
                                            val title = LocalChatSessions.listTitle(
                                                recognizedTitle = state.packName,
                                                packName = preparedPackTitle,
                                                courseName = courseState?.content?.courseTitle?.takeIf { it.isNotBlank() } ?: courseTitle,
                                                courseMode = sessionMode == "course",
                                            )
                                            val created = LocalChatSessions.ensureForImport(
                                                context = context,
                                                userId = sessionUserId,
                                                importKey = importSessionKey,
                                                mode = sessionMode,
                                                title = title,
                                                packId = state.packId,
                                            )
                                            if (created != null) {
                                                chatSessionId = created.id
                                                val copies = LocalChatSessions.copyPhotosForSession(context, created.id, shownPhotoPaths.ifEmpty { photoPaths })
                                                if (copies.isNotEmpty()) shownPhotoPaths = copies
                                            }
                                        }
                                        when {
                                            AiChatLogic.notesOrStepToast(state.mode) -> {
                                                showCapsule(AiChatLogic.TOAST_CLOSED)
                                            }
                                            state.mode == AiChatLogic.LearningMode.StepByStep -> {
                                                rememberSessionOnStart("course")
                                                courseTitle = state.packName.ifBlank { state.title }
                                                if (lessonPackId.isNotBlank()) {
                                                    if (!preparingCourse) {
                                                        preparingCourse = true
                                                        thread {
                                                            val bearer = AuthSession.currentAccess()
                                                            val ensured = if (bearer.isBlank()) null else cn.com.qlutch.app.chat.course.CourseRemote.ensure(bearer, lessonPackId, "")
                                                            Handler(Looper.getMainLooper()).post {
                                                                preparingCourse = false
                                                                if (ensured == null || !ensured.ok || ensured.courseId.isBlank()) {
                                                                    showCapsule("生成失败")
                                                                } else {
                                                                    onBack()
                                                                }
                                                            }
                                                        }
                                                    }
                                                } else if (state.packId.isNotBlank() && state.firstMaterialId.isNotBlank()) {
                                                    // 已有知识包且材料已全部上传：保持原来的进入方式。
                                                    showCourse = true
                                                } else if (!preparingCourse && !saving) {
                                                    // 还没有知识包，或已建出知识包但材料没传完：先准备，成功后再打开课程。
                                                    // 不创建记忆模式导入作业，不改聊天页阶段，不标记首包引导。
                                                    preparingCourse = true
                                                    val name = state.packName.ifBlank { "未命名知识包" }
                                                    val existingPack = state.packId
                                                    val done = uploadedPhotos
                                                    thread {
                                                        val prepared = prepareCoursePack(shownPhotoPaths, name, existingPack, done)
                                                        Handler(Looper.getMainLooper()).post {
                                                            preparingCourse = false
                                                            uploadedPhotos = prepared.uploaded
                                                            if (prepared.packId.isNotBlank()) {
                                                                state = state.copy(packId = prepared.packId)
                                                                if (existingPack.isBlank()) preparedPackTitle = name
                                                            }
                                                            // 只有这次需要上传的照片全部成功，才写入 firstMaterialId。
                                                            if (prepared.allUploaded && prepared.firstMaterialId.isNotBlank()) {
                                                                state = state.copy(firstMaterialId = prepared.firstMaterialId)
                                                                showCourse = true
                                                            } else {
                                                                showCapsule(AiChatLogic.FAIL_GENERATE)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            else -> {
                                                rememberSessionOnStart("memory")
                                                state = AiChatLogic.onStartMemory(state)
                                            }
                                        }
                                    },
                                    scale = scale,
                                    widthPx = null,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        if (AiChatLogic.titleSummaryPending(state, recognizing) && AiChatLogic.showLandingBlock(state)) {
                            PublicMorphLoading(scale = scale)
                        } else if (state.packName.isNotBlank()) {
                            ShareNoteRow(state.packName, scale)
                        }
                            }
                        }

                        AiChatLogic.TimelineKind.Generation -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (state.phase == AiChatLogic.Phase.GeneratingCards) {
                        AiChatAvatarHeader(waiting = false, scale = scale)
                        Text(
                            "我们来学习 " + state.packName + "！",
                            color = cn.com.qlutch.app.ui.qlutchInk(Ink),
                            fontSize = (16f * scale).sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        // 思考过程卡：外层白色圆角卡片，内嵌灰色圆角框承载动态主标题、思考明细与题卡数量。
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(cn.com.qlutch.app.ui.qlutchSurface())
                                .border(1.dp, cn.com.qlutch.app.ui.qlutchBorder(CardLine), RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ai_chat_file),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    "正在生成题卡",
                                    color = cn.com.qlutch.app.ui.qlutchInk(Ink),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                                Spacer(Modifier.weight(1f))
                                val startedAt = practiceStartedAtMs ?: generationShownAtMs
                                if (startedAt != null) {
                                    val elapsed = ((nowMs - startedAt) / 1000L).coerceAtLeast(0L)
                                    Text(
                                        AiChatLogic.elapsedLabel(elapsed),
                                        color = cn.com.qlutch.app.ui.qlutchMuted(Muted),
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                    )
                                }
                                Text(
                                    if (stopping) "停止中…" else "停止",
                                    color = if (stopping) cn.com.qlutch.app.ui.qlutchMuted(Muted) else cn.com.qlutch.app.ui.qlutchInk(Ink),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(1.dp, cn.com.qlutch.app.ui.qlutchBorder(CardLine), RoundedCornerShape(14.dp))
                                        .clickable(enabled = !stopping) {
                                            stopRequested = true
                                            stopping = true
                                        }
                                        .padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(cn.com.qlutch.app.ui.qlutchSurface(Color(0xFFF2F4FA)))
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    AiChatLogic.thinkingHeadline(state),
                                    color = cn.com.qlutch.app.ui.qlutchInk(Ink),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 20.sp,
                                )
                                AiChatLogic.thinkingDetails(state).forEach { step ->
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text("✓", color = cn.com.qlutch.app.ui.qlutchMuted(Muted), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            step.text,
                                            color = cn.com.qlutch.app.ui.qlutchMuted(Muted),
                                            fontSize = 13.sp,
                                            lineHeight = 19.sp,
                                        )
                                    }
                                }
                                if (state.generatedCount > 0 || state.latestCardTitle.isNotBlank()) {
                                    Text(AiChatLogic.progressLabel(state.generatedCount, state.failedCount), color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    if (state.latestCardTitle.isNotBlank()) {
                                        Text("最近生成：" + state.latestCardTitle, color = cn.com.qlutch.app.ui.qlutchMuted(Muted), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                            }
                            if (state.phase == AiChatLogic.Phase.MapReady) {
                        Text(
                            "我们来学习 " + state.packName + "！",
                            color = cn.com.qlutch.app.ui.qlutchInk(Ink),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        val backgroundGenerating = mapNodes.count { !it.cardGeneration.isNullOrEmpty() }
                        if (backgroundGenerating > 0) {
                            Text(
                                "其余 " + backgroundGenerating + " 个知识点正在后台继续生成题卡，可先查看知识包",
                                color = cn.com.qlutch.app.ui.qlutchMuted(Muted),
                                fontSize = 13.sp,
                            )
                        }
                        PublicKnowledgeMap(nodes = mapNodes, scale = scale, showAdd = false, onOpen = {})
                        ActionButton(
                            type = ActionButtonType.Primary,
                            label = "查看知识包",
                            onClick = { onOpenPack(state.packId) },
                            scale = scale,
                            widthPx = null,
                            modifier = Modifier.fillMaxWidth(),
                        )
                            }
                        }

                        AiChatLogic.TimelineKind.Retry -> if (lessonPackId.isBlank()) state.retryCards.firstOrNull { it.id == entry.id }?.let { card ->
                        val enabled = card.enabled && !retrying
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (card.enabled) cn.com.qlutch.app.ui.qlutchSurface() else Color(0xFFF3F4F6))
                                .border(1.dp, cn.com.qlutch.app.ui.qlutchBorder(CardLine), RoundedCornerShape(14.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                AiChatLogic.FAIL_GENERATE,
                                color = if (card.enabled) cn.com.qlutch.app.ui.qlutchInk(Ink) else Muted,
                                fontSize = 15.sp,
                            )
                            ActionButton(
                                type = ActionButtonType.Primary,
                                label = if (card.enabled && retrying) "重试中…" else "重试",
                                onClick = { if (card.enabled) runRetryImport() },
                                enabled = enabled,
                                loading = card.enabled && retrying,
                                scale = scale,
                                widthPx = null,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        }

                        AiChatLogic.TimelineKind.Bubble -> state.bubbles.firstOrNull { it.id == entry.id }?.let { bubble ->
                        val align = if (bubble.fromUser) Alignment.End else Alignment.Start
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = align) {
                            if (AiChatLogic.showsAiMarker(bubble.fromUser)) {
                                AiChatAvatarHeader(waiting = false, scale = scale)
                                Spacer(Modifier.height(8.dp))
                            }
                            if (bubble.thinking) {
                                PublicMorphLoading(scale = scale)
                            } else {
                                Text(
                                    bubble.text,
                                    modifier = Modifier
                                        .background(
                                            if (bubble.fromUser) Ink else cn.com.qlutch.app.ui.qlutchSurface(),
                                            RoundedCornerShape(12.dp),
                                        )
                                        .padding(12.dp),
                                    color = if (bubble.fromUser) Color.White else cn.com.qlutch.app.ui.qlutchInk(Ink),
                                )
                            }
                        }
                        }
                    }
                }
            }

            Box(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                SearchCapsule(
                    text = draft,
                    onChange = { draft = it },
                    onClear = { draft = "" },
                    placeholder = "我想学...",
                    showClear = false,
                    scale = 1f,
                    height = SearchCapsuleHeight.Size44,
                    submitState = draft.isNotBlank(),
                    fillWidth = true,
                    modifier = Modifier.fillMaxWidth(),
                    onSubmit = {
                        val text = draft.trim()
                        if (text.isEmpty() || composerThinking) return@SearchCapsule
                        draft = ""
                        val thinkingId = UUID.randomUUID().toString()
                        state = AiChatLogic.appendBubbles(
                            state,
                            AiChatLogic.ChatBubble(UUID.randomUUID().toString(), true, text),
                            AiChatLogic.ChatBubble(thinkingId, false, "", thinking = true),
                        )
                        composerThinking = true
                        thread {
                            val reply = requestAiReply(text, state.packId)
                            Handler(Looper.getMainLooper()).post {
                                composerThinking = false
                                state = AiChatLogic.replaceBubble(
                                    state,
                                    thinkingId,
                                    AiChatLogic.ChatBubble(
                                        UUID.randomUUID().toString(),
                                        false,
                                        reply ?: AiChatLogic.FAIL_GENERATE,
                                    ),
                                )
                            }
                        }
                    },
                )
            }
        }

        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(PageBg, PageBg.copy(alpha = 0f))))
                .onSizeChanged { headerHeightPx = it.height }
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            CircleIconButton(
                onClick = { leave(AiChatLogic.backGoesHome(fromFlow, savedSuccessfully)) },
                scale = scale,
                showEdge = false,
                modifier = Modifier.align(Alignment.CenterStart),
            ) {
                HeaderBackChevron(
                    Modifier.fillMaxSize(),
                    tint = cn.com.qlutch.app.ui.qlutchInk(PublicTone.ink),
                    scale = scale,
                )
            }
            Text(
                "聊天",
                modifier = Modifier.align(Alignment.Center),
                color = cn.com.qlutch.app.ui.qlutchInk(Ink),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
            Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically) {
                ResourceChip(ResourceChipKind.Live, "Live", onClick = {
                    Thread {
                        val mine = ShellRemote().mine(AuthSession.currentAccess())
                        val count = if (mine.ok) mine.value.orEmpty().size else -1
                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                            when (LiveRules.hasOwnedPack(if (count < 0) null else count, catalogReady = count >= 0)) {
                                PackGateResult.Ok -> racingOpen = true
                                PackGateResult.None, PackGateResult.NotReady -> TopToastCenter.show(LiveRules.NO_PACK, TopToastKind.Warning)
                            }
                        }
                    }.start()
                }, scale = scale)
                Spacer(Modifier.size(8.dp))
                Box(
                    Modifier
                        .size(designDp(40f, scale))
                        .clip(CircleShape)
                        .background(cn.com.qlutch.app.ui.qlutchSurface())
                        .clickable(onClick = { showMore = true }),
                    contentAlignment = Alignment.Center,
                ) {
                    PackMoreDots(
                        tint = cn.com.qlutch.app.ui.qlutchInk(Ink),
                        dot = designDp(PACK_DOTS_DOT, scale),
                        pitch = designDp(PACK_DOTS_PITCH, scale),
                        modifier = Modifier.size(designDp(PACK_DOTS_BOX, scale)),
                    )
                }
                if (racingOpen) {
                    LiveHost(accessToken = AuthSession.currentAccess(), mode = LiveEntryMode.Host, onClose = { racingOpen = false }, onAuthExpired = { })
        }
        if (showMore) {
                    val density = LocalDensity.current
                    val gapX = with(density) { 0.dp.roundToPx() }
                    val gapY = with(density) { 8.dp.roundToPx() }
                    Popup(
                        popupPositionProvider = remember(gapX, gapY) { PackMenuPositionProvider(gapX, gapY) },
                        onDismissRequest = { showMore = false },
                        properties = PopupProperties(focusable = true),
                    ) {
                        AiChatMoreMenu(scale = scale) {
                            showMore = false
                            showDelete = true
                        }
                    }
                }
            }
        }
        if (state.phase == AiChatLogic.Phase.SaveSheet) {
            // Bridge「保存题卡到知识包」：头部一行，左 40 关闭、中间魔杖 + 标题、右 40 设置；底部只留通栏「保存」。
            // 不传 title / onClose，公共 PublicSheet 不画默认头（默认关闭在右侧），头部在内容里自己画。
            PublicSheet(
                onDismiss = { state = AiChatLogic.onCancelSave(state) },
                footer = {
                    ActionButton(
                        type = ActionButtonType.Primary,
                        label = if (saving) "保存中…" else "保存",
                        onClick = { runSave() },
                        enabled = !saving,
                        loading = saving,
                        scale = scale,
                        widthPx = null,
                        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                    )
                },
            ) {
                SaveSheetHeader(
                    scale = scale,
                    onClose = { state = AiChatLogic.onCancelSave(state) },
                    onSettings = { showGear = true },
                )
                Spacer(Modifier.height(14.dp))
                Column(
                    Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        "新知识包名称",
                        color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF324150)),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    SaveNameField(
                        value = state.packName,
                        onValueChange = { state = state.copy(packName = it) },
                        onClear = { state = state.copy(packName = "") },
                    )
                }
                Spacer(Modifier.height(48.dp))
            }
        }

        if (showGear) {
            PublicSheet(
                onDismiss = { showGear = false },
                onClose = { showGear = false },
                title = {
                    Text("保存到知识包", color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                },
                footer = {
                    ActionButton(
                        type = ActionButtonType.Primary,
                        label = if (saving) "保存中…" else "保存",
                        onClick = { runSave() },
                        enabled = !saving,
                        loading = saving,
                        scale = scale,
                        widthPx = null,
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    )
                },
            ) {
                Text("新知识包名称", color = cn.com.qlutch.app.ui.qlutchMuted(Muted), fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                SaveNameField(
                    value = state.packName,
                    onValueChange = { state = state.copy(packName = it) },
                    onClear = { state = state.copy(packName = "") },
                )
                Spacer(Modifier.height(16.dp))
                GearSwitchRow(
                    label = "目标题卡数",
                    on = state.gear.targetCardsOn,
                    onChange = { state = state.copy(gear = state.gear.copy(targetCardsOn = it)) },
                )
                if (state.gear.targetCardsOn) {
                    Spacer(Modifier.height(8.dp))
                    SaveNameField(
                        value = state.gear.targetCards,
                        onValueChange = {
                            state = state.copy(gear = state.gear.copy(targetCards = it.filter { ch -> ch.isDigit() }))
                        },
                        onClear = { state = state.copy(gear = state.gear.copy(targetCards = "")) },
                        placeholder = "输入数字",
                    )
                }
                Spacer(Modifier.height(12.dp))
                GearSwitchRow(
                    label = "给 AI 添加说明",
                    on = state.gear.aiNoteOn,
                    onChange = { state = state.copy(gear = state.gear.copy(aiNoteOn = it)) },
                )
                if (state.gear.aiNoteOn) {
                    Spacer(Modifier.height(8.dp))
                    TextField(
                        value = state.gear.aiNote,
                        onValueChange = { state = state.copy(gear = state.gear.copy(aiNote = it)) },
                        modifier = Modifier.fillMaxWidth().height(96.dp),
                        placeholder = { Text("可填写希望关注的主题等补充说明", color = cn.com.qlutch.app.ui.qlutchMuted(Muted)) },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = cn.com.qlutch.app.ui.qlutchSurface(),
                            unfocusedContainerColor = cn.com.qlutch.app.ui.qlutchSurface(),
                            focusedIndicatorColor = CardLine,
                            unfocusedIndicatorColor = CardLine,
                        ),
                    )
                }
                Spacer(Modifier.height(12.dp))
                GearSwitchRow(
                    label = "保留原文",
                    on = state.gear.keepOriginal,
                    onChange = { state = state.copy(gear = state.gear.copy(keepOriginal = it)) },
                )
            }
        }


        if (showRegenConfirm) {
            PublicConfirmDialog(
                title = "重新生成",
                message = "确认将覆盖老版，不可恢复",
                topLabel = "生成新版",
                bottomLabel = "确认覆盖",
                onTop = {
                    showRegenConfirm = false
                    if (state.mode == AiChatLogic.LearningMode.StepByStep) regenerateCourse(true) else regenerateMemory(true)
                },
                onBottom = {
                    showRegenConfirm = false
                    if (state.mode == AiChatLogic.LearningMode.StepByStep) regenerateCourse(false) else regenerateMemory(false)
                },
                onDismiss = { showRegenConfirm = false },
                scale = scale,
            )
        }

        if (showDelete) {
            Dialog(onDismissRequest = { showDelete = false }) {
                Column(
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(cn.com.qlutch.app.ui.qlutchSurface())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(AiChatLogic.DELETE_CONFIRM, color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = 16.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ActionButton(
                            type = ActionButtonType.Secondary,
                            label = "取消",
                            onClick = { showDelete = false },
                            scale = scale,
                            hugWidth = true,
                            widthPx = null,
                        )
                        ActionButton(
                            type = ActionButtonType.Primary,
                            label = "删除",
                            onClick = {
                                showDelete = false
                                if (chatSessionId.isNotBlank()) {
                                    LocalChatSessions.remove(context, sessionUserId, chatSessionId)
                                }
                                if (AiChatLogic.deleteGoesHome(fromFlow)) leave(true) else onDeletedHome()
                            },
                            scale = scale,
                            hugWidth = true,
                            widthPx = null,
                        )
                    }
                }
            }
        }


        previewPath?.let { path ->
            val bmp = remember(path) {
                runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
            }
            var zoom by remember(path) { mutableFloatStateOf(1f) }
            var offset by remember(path) { mutableStateOf(Offset.Zero) }
            Dialog(
                onDismissRequest = { previewPath = null },
                properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
            ) {
                val previewView = LocalView.current
                SideEffect {
                    val dialogWindow = generateSequence(previewView.parent) { (it as? android.view.View)?.parent }
                        .filterIsInstance<androidx.compose.ui.window.DialogWindowProvider>()
                        .firstOrNull()
                        ?.window
                        ?: (previewView.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
                    if (dialogWindow != null) {
                        dialogWindow.statusBarColor = android.graphics.Color.TRANSPARENT
                        if (android.os.Build.VERSION.SDK_INT >= 29) {
                            dialogWindow.isStatusBarContrastEnforced = false
                        }
                        // 黑底预览：浅色状态栏图标。只改这个弹层窗口，关闭后聊天页窗口保持原图标颜色。
                        WindowCompat.getInsetsController(dialogWindow, previewView).isAppearanceLightStatusBars = false
                    }
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.Center)
                                .graphicsLayer(
                                    scaleX = zoom,
                                    scaleY = zoom,
                                    translationX = offset.x,
                                    translationY = offset.y,
                                )
                                .pointerInput(path) {
                                    detectTransformGestures { _, pan, gestureZoom, _ ->
                                        zoom = (zoom * gestureZoom).coerceIn(1f, 5f)
                                        if (zoom > 1f) {
                                            offset += pan
                                        } else {
                                            offset = Offset.Zero
                                        }
                                    }
                                },
                            contentScale = ContentScale.FillWidth,
                        )
                    }
                    CircleIconButton(
                        onClick = { previewPath = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(16.dp),
                        scale = scale,
                    ) {
                        CircleIconMark(CircleIconKind.Close, Modifier.fillMaxSize())
                    }
                }
            }
        }

        if (showCourse) {
            Dialog(
                onDismissRequest = { showCourse = false },
                properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
            ) {
                val current = courseState ?: cn.com.qlutch.app.chat.course.CourseLogic.initial(courseTitle)
                val context = androidx.compose.ui.platform.LocalContext.current
                CourseFlow(
                    state = current,
                    scale = scale,
                    onChange = { courseState = it },
                    onClose = { showCourse = false },
                    accessToken = AuthSession.currentAccess(),
                    packId = activeCoursePackId.ifBlank { state.packId },
                    nodeId = "",
                    fromChatEntry = true,
                    onFinishedGoHome = {
                        showCourse = false
                        // Last screen / reminder continue returns to the first bottom tab, home.
                        // Registration chat sits above FlowActivity, so finishing chat alone would not reach home.
                        val home = android.content.Intent(context, cn.com.qlutch.app.MainActivity::class.java)
                            .putExtra(cn.com.qlutch.app.MainActivity.EXTRA_ACCESS, AuthSession.storageKey())
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        context.startActivity(home)
                        (context as? android.app.Activity)?.finish()
                    },
                    onDeleted = {
                        showCourse = false
                        courseState = null
                        state = AiChatLogic.clearCourseSession(state)
                        if (chatSessionId.isNotBlank()) {
                            LocalChatSessions.remove(context, sessionUserId, chatSessionId)
                            chatSessionId = ""
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun AiChatAvatarHeader(waiting: Boolean, scale: Float) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Image(
                painter = painterResource(R.drawable.ai_chat_avatar),
                contentDescription = null,
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Fit,
            )
            Text("Qlutch AI", color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        if (waiting) {
            PublicMorphLoading(scale = scale, modifier = Modifier.padding(start = 7.dp))
        }
    }
}

@Composable
private fun AiChatMoreMenu(scale: Float, onDelete: () -> Unit) {
    val shape = RoundedCornerShape((16f * scale).dp)
    Column(
        Modifier
            .width((210f * scale).dp)
            .clip(shape)
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .border(1.dp, cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFEDEEF2)), shape),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height((44f * scale).dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onDelete,
                )
                .padding(horizontal = (16f * scale).dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("删除聊天", color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = (16f * scale).sp, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ShareNoteRow(packName: String, scale: Float) {
    // Bridge recognition-note：16 文件图标（svgs/1in8idd + k20kr7 + cmmim5）+ 间距 6；文字 15 rgb(15,23,42)，材料名 semibold。
    val name = packName.trim().ifBlank { "这份材料" }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy((6f * scale).dp),
        verticalAlignment = Alignment.Top,
    ) {
        Image(
            painter = painterResource(R.drawable.ai_chat_file),
            contentDescription = null,
            modifier = Modifier.padding(top = (2f * scale).dp).size((16f * scale).dp),
        )
        Text(
            buildAnnotatedString {
                append("看起来你分享了关于 ")
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(name) }
                append(" 的幻灯片！")
            },
            color = cn.com.qlutch.app.ui.qlutchInk(Ink),
            fontSize = (15f * scale).sp,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SaveNameField(
    value: String,
    onValueChange: (String) -> Unit,
    onClear: () -> Unit,
    placeholder: String = "新知识包名称",
) {
    // Bridge：高 48、圆角 24、底 rgb(250,250,250)、无描边；左 16 右 8；清空钮 24 圆、描边 rgb(15,23,42) 1.5。
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(cn.com.qlutch.app.ui.qlutchSurface(Color(0xFFFAFAFA)))
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            textStyle = TextStyle(color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = 15.sp),
            singleLine = true,
            decorationBox = { inner ->
                if (value.isEmpty()) Text(placeholder, color = cn.com.qlutch.app.ui.qlutchMuted(Muted), fontSize = 15.sp)
                inner()
            },
        )
        if (value.isNotEmpty()) {
            CircleIconButton(
                onClick = onClear,
                scale = 1f,
                diameter = 24f,
                iconSize = 12f,
            ) {
                CircleIconMark(CircleIconKind.Close, Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun SaveSheetHeader(
    scale: Float,
    onClose: () -> Unit,
    onSettings: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(40.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        CircleIconButton(onClick = onClose, scale = scale) {
            CircleIconMark(CircleIconKind.Close, Modifier.fillMaxSize())
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(R.drawable.ai_chat_wand),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            }
            Text("保存题卡到", color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        CircleIconButton(onClick = onSettings, scale = scale) {
            CircleIconMark(CircleIconKind.Settings, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun GearSwitchRow(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = 15.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = on,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Ink, checkedThumbColor = Color.White),
        )
    }
}

@Composable
private fun ModeCard(
    title: String,
    subtitle: String?,
    iconRes: Int,
    selected: Boolean,
    scale: Float,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape((22f * scale).dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height((76f * scale).dp)
            .clip(shape)
            .background(if (selected) SelectedFill else cn.com.qlutch.app.ui.qlutchSurface())
            .border(
                width = if (selected) (2f * scale).dp else (1.5f * scale).dp,
                color = if (selected) SelectedStroke else CardLine,
                shape = shape,
            )
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = (14f * scale).dp, vertical = (12f * scale).dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((14f * scale).dp),
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size((48f * scale).dp),
            contentScale = ContentScale.Fit,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy((2f * scale).dp)) {
            Text(
                title,
                color = if (selected) Color(0xFF20244A) else cn.com.qlutch.app.ui.qlutchInk(Color(0xFF20244A)),
                fontSize = (17f * scale).sp,
                fontWeight = FontWeight.Bold,
                lineHeight = (24f * scale).sp,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = if (selected) NoteMuted else cn.com.qlutch.app.ui.qlutchMuted(NoteMuted), fontSize = (13f * scale).sp)
            }
        }
    }
}

private data class PreparedPack(val title: String)

private data class SaveResult(
    val jobId: String,
    val packId: String,
    val materialId: String,
    val uploaded: Map<String, String> = emptyMap(),
)

private fun preparePackAndRecognize(photoPaths: List<String>): PreparedPack? {
    val bearer = AuthSession.currentAccess()
    if (bearer.isBlank()) return null
    val api = HttpIdentityApi()
    val images = photoPaths.mapNotNull { path ->
        val f = File(path)
        if (!f.exists()) null else f.readBytes().takeIf { it.isNotEmpty() }?.let { "image/jpeg" to it }
    }
    if (images.isEmpty()) return null
    val recognized = api.recognizeTitle(bearer, images)
    if (recognized !is ApiOutcome.Ok) return null
    val title = recognized.value.trim()
    if (title.isEmpty()) return null
    return PreparedPack(title = title)
}

/** 保存失败时也能把已 PUT 成功的照片带回界面，下次保存或开始课程不重复上传。 */
private class UploadProgress(var uploaded: Map<String, String>) {
    /** 本次保存成功写回知识包的标题；没写回则为 null。 */
    var writtenTitle: String? = null
}

private data class UploadOutcome(
    val uploaded: Map<String, String>,
    val allUploaded: Boolean,
    val firstMaterialId: String,
)

/**
 * 按顺序上传还没传成功的照片，跳过 [uploaded] 里已记录的本地路径。
 * 读不到的照片与原保存导入一样跳过；任一上传失败即停止，allUploaded 为 false。
 * firstMaterialId 为列表中第一张已成功照片的 material_id；调用方只在 allUploaded 为 true 时写入状态。
 */
private fun uploadMissingPhotos(
    api: HttpIdentityApi,
    bearer: String,
    packId: String,
    photoPaths: List<String>,
    uploaded: Map<String, String>,
): UploadOutcome {
    val done = uploaded.toMutableMap()
    var all = photoPaths.isNotEmpty()
    for (path in photoPaths) {
        if (done.containsKey(path)) continue
        val f = File(path)
        val bytes = if (f.exists()) f.readBytes().takeIf { it.isNotEmpty() } else null
        if (bytes == null) continue
        val upload = api.createUploadUrl(bearer, packId, "camera", "image/jpeg", bytes.size.toLong(), f.name)
        if (upload !is ApiOutcome.Ok) {
            all = false
            break
        }
        val put = api.putMaterial(
            upload.value.upload_url,
            upload.value.upload_method,
            upload.value.upload_headers,
            bytes,
        )
        if (put !is ApiOutcome.Ok) {
            all = false
            break
        }
        done[path] = upload.value.material_id
    }
    val first = photoPaths.firstNotNullOfOrNull { done[it] }.orEmpty()
    return UploadOutcome(done, all && first.isNotEmpty(), first)
}

private data class CoursePackResult(
    val packId: String,
    val uploaded: Map<String, String>,
    val allUploaded: Boolean,
    val firstMaterialId: String,
)

/**
 * 分步课程入口：还没有知识包时建包并写入标题，再上传照片；已有 [existingPackId] 时复用，只补没传成功的照片。
 * 不创建记忆模式导入作业。失败时若知识包已建出仍返回 packId，便于重试复用。
 */
private fun prepareCoursePack(
    photoPaths: List<String>,
    packName: String,
    existingPackId: String,
    uploaded: Map<String, String>,
): CoursePackResult {
    val bearer = AuthSession.currentAccess()
    if (bearer.isBlank()) return CoursePackResult(existingPackId, uploaded, false, "")
    val api = HttpIdentityApi()
    var packId = existingPackId
    if (packId.isBlank()) {
        val pack = api.createPack(bearer, packName)
        if (pack !is ApiOutcome.Ok) return CoursePackResult("", uploaded, false, "")
        packId = pack.value.pack_id
    }
    val outcome = uploadMissingPhotos(api, bearer, packId, photoPaths, uploaded)
    return CoursePackResult(packId, outcome.uploaded, outcome.allUploaded, outcome.firstMaterialId)
}

private fun saveAndImport(
    photoPaths: List<String>,
    packName: String,
    existingPackId: String = "",
    existingMaterialId: String = "",
    uploaded: Map<String, String> = emptyMap(),
    existingPackTitle: String = "",
    progress: UploadProgress? = null,
): SaveResult? {
    val bearer = AuthSession.currentAccess()
    if (bearer.isBlank()) return null
    val api = HttpIdentityApi()
    val packId: String
    val materialId: String
    var uploadedNow = uploaded
    if (existingPackId.isNotBlank() && existingMaterialId.isNotBlank()) {
        packId = existingPackId
        materialId = existingMaterialId
    } else if (existingPackId.isNotBlank()) {
        // 课程准备已建出知识包但材料没传完：复用该包，只补没传成功的照片，不另建知识包。
        packId = existingPackId
        if (packName != existingPackTitle) {
            // 保存面板改了名称：写回这个知识包；没改则保持原标题。
            if (api.setPackTitle(bearer, packId, packName) !is ApiOutcome.Ok) return null
            progress?.writtenTitle = packName
        }
        val outcome = uploadMissingPhotos(api, bearer, packId, photoPaths, uploaded)
        uploadedNow = outcome.uploaded
        progress?.uploaded = uploadedNow
        if (!outcome.allUploaded) return null
        materialId = outcome.firstMaterialId
    } else {
        val pack = api.createPack(bearer, packName)
        if (pack !is ApiOutcome.Ok) return null
        packId = pack.value.pack_id
        val outcome = uploadMissingPhotos(api, bearer, packId, photoPaths, emptyMap())
        uploadedNow = outcome.uploaded
        progress?.uploaded = uploadedNow
        if (!outcome.allUploaded) return null
        materialId = outcome.firstMaterialId
    }
    val job = api.createImport(
        UUID.randomUUID().toString(),
        bearer,
        packId,
        materialId,
        learningMode = "memory",
    )
    if (job !is ApiOutcome.Ok) return null
    return SaveResult(job.value.job_id, job.value.pack_id, materialId, uploadedNow)
}

/** 复用「跳过首包」接口：只把账号首包步骤记为完成（has_first_pack=true），不建包、不建作业；幂等。 */
private fun markFirstPackDone(): Boolean {
    val bearer = AuthSession.currentAccess()
    if (bearer.isBlank()) return false
    return HttpIdentityApi().skipFirstPack(UUID.randomUUID().toString(), bearer) is ApiOutcome.Ok
}

private fun retryImport(packId: String, materialId: String): String? {
    val bearer = AuthSession.currentAccess()
    if (bearer.isBlank()) return null
    val job = HttpIdentityApi().createImport(
        UUID.randomUUID().toString(),
        bearer,
        packId,
        materialId,
        learningMode = "memory",
    )
    return (job as? ApiOutcome.Ok)?.value?.job_id
}

private fun requestAiReply(message: String, packId: String): String? {
    val bearer = AuthSession.currentAccess()
    if (bearer.isBlank()) return null
    return when (val outcome = HttpIdentityApi().aiChatReply(bearer, message, packId)) {
        is ApiOutcome.Ok -> outcome.value
        else -> null
    }
}

private fun startPracticeGeneration(bearer: String, packId: String, targetCards: Int? = null): PracticeJobPoll? {
    val body = if (targetCards != null && targetCards > 0) {
        org.json.JSONObject().put("target_cards", targetCards).toString()
    } else {
        "{}"
    }
    while (true) {
        val raw = wireRequest(
            ApiConfig.BASE_URL,
            "POST",
            "/v1/knowledge/packs/$packId/practice-card-generations",
            bearer,
            body,
            UUID.randomUUID().toString(),
        )
        if (raw == null) {
            Thread.sleep(500)
            continue
        }
        if (raw.status == 409) {
            val activeId = conflictPracticeJobId(raw.text)
            if (activeId.isNotBlank()) {
                getPracticeGenerationPoll(bearer, activeId)?.let { return it }
                Thread.sleep(500)
                continue
            }
            return null
        }
        if (raw.status != 200 && raw.status != 202) return null
        return parsePracticeJobPoll(raw.text)
    }
}

private fun conflictPracticeJobId(text: String): String {
    val root = runCatching { org.json.JSONObject(text) }.getOrNull() ?: return ""
    return root.optJSONObject("error")?.optJSONObject("details")?.optString("job_id").orEmpty()
}

private fun getPracticeGenerationPoll(bearer: String, jobId: String): PracticeJobPoll? {
    val raw = wireRequest(
        ApiConfig.BASE_URL,
        "GET",
        "/v1/knowledge/practice-card-generation-jobs/$jobId",
        bearer,
    ) ?: return null
    if (raw.status != 200) return null
    return parsePracticeJobPoll(raw.text)
}

private data class PracticeJobPoll(val job: PracticeCardGenerationJob, val createdAtMs: Long?)

private fun parsePracticeJobPoll(text: String): PracticeJobPoll? {
    val job = runCatching { parsePracticeCardGenerationJob(text) }.getOrNull() ?: return null
    val created = runCatching { org.json.JSONObject(text).optString("created_at") }.getOrNull()
    return PracticeJobPoll(job, AiChatLogic.parseCreatedAtMs(created))
}

/** 用户手动停止：服务端停掉生成，已保存的题卡保留。 */
private fun cancelPracticeGeneration(bearer: String, jobId: String): PracticeCardGenerationJob? {
    val raw = wireRequest(
        ApiConfig.BASE_URL,
        "POST",
        "/v1/knowledge/practice-card-generation-jobs/$jobId/cancel",
        bearer,
        "{}",
    ) ?: return null
    if (raw.status != 200) return null
    return runCatching { parsePracticeCardGenerationJob(raw.text) }.getOrNull()
}

private data class ChatMapOutline(val chapters: List<String>, val points: Map<String, String>)

private fun loadMapOutline(bearer: String, packId: String): ChatMapOutline {
    val raw = wireRequest(ApiConfig.BASE_URL, "GET", "/v1/knowledge/packs/$packId/map", bearer)
        ?: return ChatMapOutline(emptyList(), emptyMap())
    if (raw.status != 200) return ChatMapOutline(emptyList(), emptyMap())
    val map = runCatching { parseKnowledgePackMap(raw.text) }.getOrNull()
        ?: return ChatMapOutline(emptyList(), emptyMap())
    val sorted = map.nodes.sortedBy { it.position }
    val chapters = sorted.filter { it.kind == "chapter" }.map { it.title }.filter { it.isNotBlank() }
    val points = linkedMapOf<String, String>()
    sorted.filter { it.kind == "point" }.forEach { points[it.node_id] = it.title }
    return ChatMapOutline(chapters, points)
}

private fun aiChatPracticeJobState(state: AiChatLogic.State, job: PracticeCardGenerationJob): AiChatLogic.State =
    AiChatLogic.onPracticeJob(
        state,
        message = job.progress_message,
        nodeCounts = job.node_counts.map { it.node_id to it.practice_card_count.toInt() },
        currentNodeTitle = job.current_node_title.orEmpty(),
        nodeIndex = job.node_index?.toInt() ?: 0,
        nodeTotal = job.node_total?.toInt() ?: 0,
    )

private fun loadMapNodes(bearer: String, packId: String): List<PackNodeView> {
    val raw = wireRequest(ApiConfig.BASE_URL, "GET", "/v1/knowledge/packs/$packId/map", bearer) ?: return emptyList()
    if (raw.status != 200) return emptyList()
    val map = runCatching { parseKnowledgePackMap(raw.text) }.getOrNull() ?: return emptyList()
    // 与知识包详情一致：知识地图只显示知识点，目录和章节不显示（否则会显示成「0% 0 题」）。
    return map.nodes.filter { it.kind == "point" }.map {
        PackNodeView(
            id = it.node_id,
            kind = it.kind,
            title = it.title,
            position = it.position.toInt(),
            crystal = it.crystal_state,
            cardCount = it.practice_card_count?.toInt() ?: 0,
            isCurrent = it.is_current == true,
            parentId = it.parent_id.orEmpty(),
            progress = it.progress_percent?.toInt(),
            cardGeneration = it.card_generation_status,
        )
    }
}


@Composable
private fun SessionCourseCard(
    title: String,
    progress: Int,
    scale: Float,
    onOpen: () -> Unit,
    onShare: () -> Unit,
) {
    val shape = RoundedCornerShape((20f * scale).dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .clickable(onClick = onOpen)
            .padding(horizontal = (14f * scale).dp, vertical = (12f * scale).dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((12f * scale).dp),
    ) {
        cn.com.qlutch.app.ui.FacetedProgressRing(size = (52f * scale).dp, progress = progress, showsLabel = true)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy((2f * scale).dp)) {
            Text("分步课程", color = Color(0xFF8B90B2), fontSize = (13f * scale).sp)
            Text(title, color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF20244A)), fontSize = (16f * scale).sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        CircleIconButton(onClick = onShare, scale = scale) {
            CircleIconMark(CircleIconKind.Share, Modifier.fillMaxSize())
        }
    }
}

/**
 * Bottom inset that clears the keyboard and the candidate bar above it.
 * Uses the larger of the IME inset and the visible-frame coverage, then removes
 * any height the window has already given up. Does not add a fixed candidate height.
 */
internal fun chatKeyboardVisible(imeBottom: Int, navBottom: Int, frameCovered: Int): Boolean {
    val nav = navBottom.coerceAtLeast(0)
    return imeBottom > nav + 1 || frameCovered > nav + 1
}

internal fun chatKeyboardBottomPx(
    viewHeight: Int,
    restHeight: Int,
    imeBottom: Int,
    navBottom: Int,
    frameCovered: Int,
): Int {
    if (!chatKeyboardVisible(imeBottom, navBottom, frameCovered)) return 0
    val nav = navBottom.coerceAtLeast(0)
    val frame = if (frameCovered > nav + 1) frameCovered else 0
    val ime = if (imeBottom > nav + 1) imeBottom else 0
    val coverage = maxOf(frame, ime)
    val shrink = if (restHeight > 0) (restHeight - viewHeight).coerceAtLeast(0) else 0
    return (coverage - shrink).coerceAtLeast(0)
}

internal fun chatKeyboardRestHeight(
    current: Int,
    viewHeight: Int,
    navBottom: Int,
    visible: Boolean,
): Int {
    if (visible || viewHeight <= 0) return current
    return maxOf(current, viewHeight)
}

@Composable
private fun chatKeyboardBottomPadding(): androidx.compose.ui.unit.Dp {
    val view = LocalView.current
    val density = LocalDensity.current
    val imeBottom = WindowInsets.ime.getBottom(density)
    val navBottom = WindowInsets.navigationBars.getBottom(density)
    val rest = remember { intArrayOf(0) }
    var bottomPx by remember { mutableStateOf(0) }
    DisposableEffect(view, imeBottom, navBottom) {
        fun update() {
            val frame = Rect()
            view.getWindowVisibleDisplayFrame(frame)
            val loc = IntArray(2)
            view.getLocationOnScreen(loc)
            val covered = (loc[1] + view.height - frame.bottom).coerceAtLeast(0)
            val visible = chatKeyboardVisible(imeBottom, navBottom, covered)
            rest[0] = chatKeyboardRestHeight(rest[0], view.height, navBottom, visible)
            bottomPx = chatKeyboardBottomPx(view.height, rest[0], imeBottom, navBottom, covered)
        }
        val observer = ViewTreeObserver.OnGlobalLayoutListener { update() }
        view.viewTreeObserver.addOnGlobalLayoutListener(observer)
        update()
        onDispose { view.viewTreeObserver.removeOnGlobalLayoutListener(observer) }
    }
    return with(density) { bottomPx.toDp() }
}
