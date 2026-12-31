package cn.com.qlutch.app

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import cn.com.qlutch.app.flow.FlowActivity
import cn.com.qlutch.app.flow.FlowLogic
import cn.com.qlutch.app.home.BridgeTab
import cn.com.qlutch.app.home.HomeArt
import cn.com.qlutch.app.home.HomeV1Cache
import cn.com.qlutch.app.home.HomeV1FloatingButton
import cn.com.qlutch.app.home.ImportEntry
import cn.com.qlutch.app.home.PackLink
import cn.com.qlutch.app.home.PackPage
import cn.com.qlutch.app.home.HomeV1Screen
import cn.com.qlutch.app.chat.course.CourseFlow
import cn.com.qlutch.app.chat.course.CourseLogic
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import cn.com.qlutch.app.home.TabBarSpec
import cn.com.qlutch.app.home.TabCenterBump
import cn.com.qlutch.app.home.TabKind
import cn.com.qlutch.app.home.bridgeDropShadow
import cn.com.qlutch.app.home.tabDesignDp
import cn.com.qlutch.app.home.tabSelectedMark
import cn.com.qlutch.app.shell.FriendsPage
import cn.com.qlutch.app.shell.ShareFlowCenter
import cn.com.qlutch.app.shell.ShareFlowHost
import cn.com.qlutch.app.shell.LearnFlowLogic
import cn.com.qlutch.app.shell.LearnMode
import cn.com.qlutch.app.shell.LearnModeSheet
import cn.com.qlutch.app.shell.LiveHomePage
import cn.com.qlutch.app.live.LiveEntryMode
import cn.com.qlutch.app.live.LiveHost
import cn.com.qlutch.app.live.LiveRules
import cn.com.qlutch.app.live.PackGateResult
import cn.com.qlutch.app.ui.TopToastCenter
import cn.com.qlutch.app.ui.TopToastKind
import cn.com.qlutch.app.shell.MeHomePage
import cn.com.qlutch.app.shell.PackHomePage
import cn.com.qlutch.app.shell.PackPickItem
import cn.com.qlutch.app.shell.PendingToast
import cn.com.qlutch.app.shell.PackPickSheet
import cn.com.qlutch.app.shell.ShellCopy
import cn.com.qlutch.app.shell.ShellRemote
import cn.com.qlutch.app.shell.ShellTone
import cn.com.qlutch.app.shell.learnFlowHaptics
import cn.com.qlutch.app.ui.LessonPickSheet
import cn.com.qlutch.app.ui.LessonSource
import cn.com.qlutch.app.ui.StudyResumeLogic
import cn.com.qlutch.app.ui.QlutchTone
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import dev.qlutch.contract.CatalogPack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ApiConfig.install(applicationContext)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                scrim = android.graphics.Color.TRANSPARENT,
                darkScrim = android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                scrim = android.graphics.Color.TRANSPARENT,
                darkScrim = android.graphics.Color.TRANSPARENT,
            ),
        )
        if (Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
        }
        // 入口带进来的 token；没有（如从最近任务/桌面图标重新拉起）则用落盘会话的存储 key（已登录直接进首页）。
        val accessToken = intent.getStringExtra(EXTRA_ACCESS).orEmpty().ifEmpty { cn.com.qlutch.app.AuthSession.storageKey() }
        PackLink.offer(intent)
        if (accessToken.isEmpty() && PackLink.packId != null) {
            startActivity(Intent(this, cn.com.qlutch.app.splash.SplashActivity::class.java))
            finish()
            return
        }
        setContent {
            MaterialTheme {
                cn.com.qlutch.app.ui.QlutchSurface {
                    Shell(accessToken)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        PackLink.offer(intent)
    }

    companion object {
        const val EXTRA_ACCESS = "access_token"
    }
}

@Composable
private fun Shell(accessToken: String) {
    val dark = cn.com.qlutch.app.ui.qlutchDarkActive()
    val activity = LocalContext.current as ComponentActivity
    androidx.compose.runtime.SideEffect {
        val style = if (dark) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(
                scrim = android.graphics.Color.TRANSPARENT,
                darkScrim = android.graphics.Color.TRANSPARENT,
            )
        }
        activity.enableEdgeToEdge(
            statusBarStyle = style,
            navigationBarStyle = SystemBarStyle.light(
                scrim = android.graphics.Color.TRANSPARENT,
                darkScrim = android.graphics.Color.TRANSPARENT,
            ),
        )
    }
    var selected by remember { mutableStateOf(0) }
    var racingOpen by remember { mutableStateOf(false) }
    var racingMode by remember { mutableStateOf(LiveEntryMode.Host) }
    var racingInitialCode by remember { mutableStateOf("") }
    val liveJoin = PackLink.liveJoinCode
    LaunchedEffect(liveJoin, accessToken) {
        val code = liveJoin
        if (code.isNullOrBlank() || accessToken.isEmpty()) return@LaunchedEffect
        racingMode = LiveEntryMode.Join
        racingInitialCode = code
        racingOpen = true
        PackLink.clearLiveJoin()
    }
    val openRacingFromHome: () -> Unit = {
        val packs = cn.com.qlutch.app.home.HomeV1Cache.peek(accessToken)?.second?.size ?: -1
        when (LiveRules.hasOwnedPack(if (packs < 0) null else packs, catalogReady = packs >= 0)) {
            PackGateResult.Ok -> { racingMode = LiveEntryMode.Host; racingOpen = true }
            PackGateResult.None -> TopToastCenter.show(LiveRules.NO_PACK, TopToastKind.Warning)
            PackGateResult.NotReady -> TopToastCenter.show(LiveRules.NO_PACK, TopToastKind.Warning)
        }
    }
    val openRacingFromPack: () -> Unit = {
        Thread {
            val mine = cn.com.qlutch.app.shell.ShellRemote().mine(accessToken)
            val count = if (mine.ok) mine.value.orEmpty().size else -1
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                when (LiveRules.hasOwnedPack(if (count < 0) null else count, catalogReady = count >= 0)) {
                    PackGateResult.Ok -> { racingMode = LiveEntryMode.Host; racingOpen = true }
                    PackGateResult.None -> TopToastCenter.show(LiveRules.NO_PACK, TopToastKind.Warning)
                    PackGateResult.NotReady -> TopToastCenter.show(LiveRules.NO_PACK, TopToastKind.Warning)
                }
            }
        }.start()
    }
    var homeDrawer by remember { mutableStateOf(false) }
    var openMeSettingsToken by remember { mutableStateOf(0) }
    var homeImport by remember { mutableStateOf(false) }
    var homeSchool by remember { mutableStateOf(false) }
    var homeRecording by remember { mutableStateOf(false) }
    var beginOpen by remember { mutableStateOf(false) }
    // 首页右下圆形按钮（开始学习）→「选择课程」弹框；选定来源后落到已有的 ImportSheetHost 入口。
    var lessonPickOpen by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<ImportEntry?>(null) }
    var beginExpanded by remember { mutableStateOf(false) }
    var packPickOpen by remember { mutableStateOf(false) }
    var selectedPackId by remember { mutableStateOf<String?>(null) }
    var catalogPacks by remember { mutableStateOf<List<CatalogPack>>(emptyList()) }
    var learnMode by remember { mutableStateOf(LearnMode.Memory) }
    var streakCalendarOpen by remember { mutableStateOf(false) }
    var streakSnapshot by remember { mutableStateOf<cn.com.qlutch.app.ui.StreakSnapshot?>(null) }
    // 首页顶部金币、连胜日历左上角冰晶进入的商城。shopFromCalendar 为真时，返回回到仍打开的连胜日历。
    var shopOpen by remember { mutableStateOf(false) }
    var shopFromCalendar by remember { mutableStateOf(false) }
    // 从这两个入口的商城进入设置：设置画在「我的」里，返回时回到商城和原来的 Tab。
    var shopSettingsOpen by remember { mutableStateOf(false) }
    var shopSettingsToken by remember { mutableStateOf(0) }
    var shopReturnTab by remember { mutableStateOf(0) }
    var openPointPickOnArrive by remember { mutableStateOf(false) }
    var autoStartPractice by remember { mutableStateOf(false) }
    var returnToPackPick by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val remote = remember { ShellRemote() }
    LaunchedEffect(accessToken) {
        if (accessToken.isEmpty()) return@LaunchedEffect
        val res = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { cn.com.qlutch.app.shell.ShopRemote.load(accessToken) }
        if (res.ok && res.snapshot != null) cn.com.qlutch.app.shell.DarkModeCenter.apply(res.snapshot)
    }
    fun showDevNotice() { cn.com.qlutch.app.ui.showCapsule(ShellCopy.pendingDev) }
    var openedPack by remember { mutableStateOf<String?>(null) }
    var openedCoursePackId by remember { mutableStateOf<String?>(null) }
    var homeExpandReset by remember { mutableStateOf(0) }
    LaunchedEffect(openedPack, openedCoursePackId, selected) {
        if (!openedPack.isNullOrEmpty() || !openedCoursePackId.isNullOrEmpty() || selected != 0) {
            homeExpandReset += 1
        }
    }
    var openedCourseNodeId by remember { mutableStateOf("") }
    var homeCourseState by remember { mutableStateOf(CourseLogic.State(courseTitle = "", screen = CourseLogic.Screen.OutlineGenerating)) }
    var hideDock by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val onAuthExpired: (String) -> Unit = { message ->
        if (!leaving) {
            leaving = true
            // 刷新也失败（或没有 refresh_token）才会走到这里：清掉落盘会话，回登录页。
            cn.com.qlutch.app.AuthSession.clear()
            cn.com.qlutch.app.shell.DarkModeCenter.clear()
            val text = message.ifBlank { "登录已失效" }
            context.startActivity(
                FlowActivity.intent(context, FlowLogic.PURPOSE_LOGIN)
                    .putExtra(FlowActivity.EXTRA_NOTICE, text)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            )
            (context as? Activity)?.finish()
        }
    }
    val openPack: (String) -> Unit = { id ->
        if (id.isNotEmpty()) {
            // 普通进详情不得沿用「接着学」残留的 autoStart，否则会直接进答题页。
            autoStartPractice = false
            openPointPickOnArrive = false
            returnToPackPick = false
            openedPack = id
        }
    }
    // 退出登录：本地会话立即清空（[cn.com.qlutch.app.AuthSession.logout] 后台再尽力 revoke 服务端会话），回登录页。
    val onLogout: () -> Unit = {
        if (!leaving) {
            leaving = true
            cn.com.qlutch.app.AuthSession.logout()
            cn.com.qlutch.app.shell.DarkModeCenter.clear()
            context.startActivity(
                FlowActivity.intent(context, FlowLogic.PURPOSE_LOGIN)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            )
            (context as? Activity)?.finish()
        }
    }
    val linked = PackLink.packId
    LaunchedEffect(homeDrawer, homeImport, homeSchool, selected) {
        if (homeDrawer || homeImport || homeSchool || selected != 0) {
            beginOpen = false
            packPickOpen = false
            lessonPickOpen = false
        }
        if (selected != 4) hideDock = false
    }
    // 选择学习方式在点「开始学习」时卸掉。mine 挂在那张弹层上会被取消；
    // 主线程上的 HttpURLConnection 还会抛 NetworkOnMainThreadException，被 wireRequest 吞掉。
    // 所以在选择知识包打开后再拉，并且离开主线程。
    LaunchedEffect(packPickOpen, accessToken) {
        if (!LearnFlowLogic.loadsMyPacks(packPickOpen, accessToken)) return@LaunchedEffect
        val load = withContext(Dispatchers.IO) { remote.mine(accessToken) }
        val applied = LearnFlowLogic.applyMineCatalog(load.ok, load.value, { it.pack_id }, selectedPackId)
            ?: return@LaunchedEffect
        catalogPacks = applied.rows
        selectedPackId = applied.selectedId
    }
    val density = LocalDensity.current
    val threeButton = WindowInsets.tappableElement.getBottom(density) > 0
    val bottomInset = if (threeButton) {
        with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    } else {
        0.dp
    }
    ShareFlowCenter.accessToken = accessToken
    Box(Modifier.fillMaxSize().background(colorResource(R.color.page_background))) {
        if (!linked.isNullOrEmpty() && accessToken.isNotEmpty()) {
            PackPage(
                accessToken,
                linked,
                onLeave = { PackLink.clear() },
                onGoHome = {
                    PackLink.clear()
                    selected = 0
                },
                onAuthExpired = onAuthExpired,
            )
        } else if (!openedCoursePackId.isNullOrEmpty() && accessToken.isNotEmpty()) {
            Dialog(
                onDismissRequest = {
                    openedCoursePackId = null
                    openedCourseNodeId = ""
                    homeCourseState = CourseLogic.State(courseTitle = "", screen = CourseLogic.Screen.OutlineGenerating)
                },
                properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
            ) {
                CourseFlow(
                    state = homeCourseState,
                    scale = 1f,
                    onChange = { homeCourseState = it },
                    onClose = {
                        openedCoursePackId = null
                        openedCourseNodeId = ""
                        homeCourseState = CourseLogic.State(courseTitle = "", screen = CourseLogic.Screen.OutlineGenerating)
                    },
                    accessToken = accessToken,
                    packId = openedCoursePackId.orEmpty(),
                    nodeId = openedCourseNodeId,
                    fromChatEntry = false,
                    onDeleted = {
                        openedCoursePackId = null
                        openedCourseNodeId = ""
                        homeCourseState = CourseLogic.State(courseTitle = "", screen = CourseLogic.Screen.OutlineGenerating)
                    },
                    onFinishedGoHome = {
                        openedCoursePackId = null
                        openedCourseNodeId = ""
                        homeCourseState = CourseLogic.State(courseTitle = "", screen = CourseLogic.Screen.OutlineGenerating)
                        selected = 0
                    },
                )
            }
        }
        // 深链知识包详情画在前面。linked 显示期间不要再画首页或其他 Tab，否则会盖住详情。
        if (linked.isNullOrEmpty()) {
            if (!openedPack.isNullOrEmpty() && accessToken.isNotEmpty()) {
                PackPage(
                    accessToken = accessToken,
                    packId = openedPack.orEmpty(),
                    onLeave = {
                        openedPack = null
                        openPointPickOnArrive = false
                        autoStartPractice = false
                        returnToPackPick = false
                    },
                    onGoHome = {
                        openedPack = null
                        selected = 0
                    },
                    onAuthExpired = onAuthExpired,
                    autoOpenPointPick = openPointPickOnArrive,
                    onAutoOpenPointPickConsumed = { openPointPickOnArrive = false },
                    autoStartPractice = autoStartPractice,
                    onAutoStartPracticeConsumed = { autoStartPractice = false },
                    onOpenPack = { id -> openedPack = id },
                    onPointPickBack = if (returnToPackPick) {
                        {
                            openedPack = null
                            packPickOpen = true
                            returnToPackPick = false
                        }
                    } else {
                        null
                    },
                )
            } else if (selected == 0) {
                Column(Modifier.fillMaxSize().statusBarsPadding()) {
                    HomeV1Screen(
                        accessToken = accessToken,
                        expandResetToken = homeExpandReset,
                        bottomInset = bottomInset,
                        onDrawerChange = { homeDrawer = it },
                        onImportChange = { homeImport = it },
                        onSchoolChange = { homeSchool = it },
                        onBeginLearn = { if (!homeDrawer && !homeImport && !homeSchool) { learnFlowHaptics(haptics); beginOpen = true } },
                        onOpenStreakCalendar = { streakCalendarOpen = true },
                        onOpenLive = { openRacingFromHome() },
                    onOpenShop = { shopFromCalendar = false; shopOpen = true },
                        onOpenPack = openPack,
                        onContinuePractice = { id ->
                            if (id.isNotEmpty()) {
                                autoStartPractice = true
                                openedPack = id
                            }
                        },
                        onContinueCourse = { packId, courseId, nodeId ->
                            if (packId.isNotEmpty() && courseId.isNotEmpty()) {
                                openedCoursePackId = packId
                                openedCourseNodeId = nodeId
                                homeCourseState = CourseLogic.State(courseTitle = "", screen = CourseLogic.Screen.OutlineGenerating)
                            }
                        },
                        onOpenChatSession = { sessionId ->
                            if (sessionId.isNotEmpty()) {
                                homeExpandReset += 1
                                context.startActivity(
                                    cn.com.qlutch.app.chat.AiChatActivity.intent(
                                        context,
                                        sessionId = sessionId,
                                    )
                                )
                            }
                        },
                        onOpenSettings = {
                            selected = 4
                            openMeSettingsToken += 1
                        },
                        onAuthExpired = onAuthExpired,
                        pendingImport = pendingImport,
                        onPendingImportConsumed = { pendingImport = null },
                        // 首页圆钮提到壳层、画在底部 Tab 渐变遮罩之上，这里不再重复画页面内悬浮球。
                        showFab = false,
                        onRecordingChange = { homeRecording = it },
                    )
                }
            } else if (selected == 1) {
                LiveHomePage(accessToken, bottomInset, onAuthExpired)
            } else if (selected == 4) {
                MeHomePage(
                    accessToken = accessToken,
                    bottomInset = bottomInset,
                    shopSettingsToken = shopSettingsToken,
                    onShopSettingsBack = {
                        shopSettingsToken = 0
                        shopSettingsOpen = false
                        selected = shopReturnTab
                        shopOpen = true
                    },
                    versionName = BuildConfig.VERSION_NAME,
                    versionCode = BuildConfig.VERSION_CODE.toString(),
                    onDockHidden = { hideDock = it },
                    onAuthExpired = onAuthExpired,
                    onLogout = onLogout,
                    openSettingsToken = openMeSettingsToken,
                    onBackToHome = { selected = 0 },
                    onOpenLive = { selected = 1 },
                )
            } else if (selected == 2) {
                PackHomePage(bottomInset, accessToken, onLive = { openRacingFromPack() }, onOpenPack = openPack, onAuthExpired = onAuthExpired)
            } else if (selected == 3) {
                FriendsPage(bottomInset, accessToken, onLive = { selected = 1 }, onAuthExpired = onAuthExpired)
            }
        }
        

AnimatedVisibility(
            modifier = Modifier.zIndex(3f),
            visible = beginOpen && selected == 0 && !homeSchool && linked.isNullOrEmpty() && openedPack.isNullOrEmpty(),
            enter = slideInVertically(tween(300)) { it } + fadeIn(tween(300)),
            exit = slideOutVertically(tween(300)) { it } + fadeOut(tween(200)),
        ) {
            LearnModeSheet(
                expanded = beginExpanded,
                mode = learnMode,
                // 点选「AI私教」仅选中，不直接弹选择课程；需再点下方「开始学习」才弹（见 onStart）。
                onMode = { learnMode = it },
                onExpand = {
                    beginExpanded = true
                    learnFlowHaptics(haptics)
                },
                onStart = {
                    when (learnMode) {
                        LearnMode.Memory -> {
                            beginOpen = false
                            packPickOpen = true
                            learnFlowHaptics(haptics)
                        }
                        LearnMode.Tutor -> {
                            beginOpen = false
                            lessonPickOpen = true
                        }
                        else -> showDevNotice()
                    }
                },
                onLiveRow = { selected = 1 },
                onParked = { showDevNotice() },
                onDismiss = { beginOpen = false },
            )
        }
        AnimatedVisibility(
            modifier = Modifier.zIndex(3f),
            visible = packPickOpen && selected == 0 && !homeSchool && linked.isNullOrEmpty() && openedPack.isNullOrEmpty(),
            enter = slideInVertically(tween(300)) { it } + fadeIn(tween(300)),
            exit = slideOutVertically(tween(300)) { it } + fadeOut(tween(200)),
        ) {
            PackPickSheet(
                packs = catalogPacks.map { PackPickItem(it.pack_id, it.title, it.color, it.card_count.toInt()) },
                selectedId = selectedPackId,
                onSelect = { selectedPackId = it },
                onStart = {
                    val id = LearnFlowLogic.resolveStartPackId(
                        selectedPackId,
                        catalogPacks.firstOrNull()?.pack_id,
                    )
                    if (id.isNullOrEmpty()) {
                        showDevNotice()
                    } else {
                        packPickOpen = false
                        returnToPackPick = true
                        openPointPickOnArrive = true
                        openedPack = id
                        learnFlowHaptics(haptics)
                    }
                },
                onDismiss = { packPickOpen = false },
            )
        }
        if (!homeDrawer && !homeImport && !homeSchool && linked.isNullOrEmpty() && openedPack.isNullOrEmpty() && !hideDock && !shopOpen && !racingOpen) {
            TabFooter(selected, bottomInset) { selected = it }
        }
        if (racingOpen) {
            Box(Modifier.fillMaxSize().zIndex(20f)) {
                LiveHost(accessToken = accessToken, mode = racingMode, initialCode = racingInitialCode, onClose = { racingOpen = false; racingInitialCode = "" }, onAuthExpired = onAuthExpired)
            }
        }
        // 首页右下角圆钮：画在底部 Tab（含渐变透明遮罩）之上，不再被遮罩盖住一部分；
        // 抽屉 / 导入、录音、学校页 / 二级弹层打开时不显示。
        if (selected == 0 && !homeDrawer && !homeImport && !homeSchool && !homeRecording && linked.isNullOrEmpty() && openedPack.isNullOrEmpty()) {
            HomeV1FloatingButton(
                bottomInset = bottomInset,
                onClick = { if (!homeDrawer && !homeImport && !homeSchool) { learnFlowHaptics(haptics); beginOpen = true } },
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
        // 「选择课程」弹框（附件 1）：搜索 + 「我想学…」卡；点「+」弹出来源 pop 弹框（附件 2）。
        if (lessonPickOpen && selected == 0 && !homeSchool && linked.isNullOrEmpty() && openedPack.isNullOrEmpty()) {
            // 「继续学」= 首页快照「接着学」里进行中的条目（HomeV1Cache 为首页最近一次加载结果）；
            // 离线演示 / 快照不可用时用 demo 示例数据（覆盖多种卡片类型），服务端快照为空则不显示。
            val resume = remember(lessonPickOpen, accessToken) {
                StudyResumeLogic.resume(HomeV1Cache.peek(accessToken)?.first)
            }
            LessonPickSheet(
                resume = resume,
                onDismiss = { lessonPickOpen = false },
                onSource = { source ->
                    when (source) {
                        LessonSource.Pdf, LessonSource.PowerPoint -> { lessonPickOpen = false; pendingImport = ImportEntry.File }
                        LessonSource.Photo -> { lessonPickOpen = false; pendingImport = ImportEntry.Photo }
                        LessonSource.Notes -> { lessonPickOpen = false; pendingImport = ImportEntry.Note }
                        LessonSource.YouTube -> { lessonPickOpen = false; pendingImport = ImportEntry.Video }
                        // 公式解析暂无对应导入链路：同其它占位入口一样提示「功能待开发」。
                        LessonSource.Equation -> showDevNotice()
                    }
                },
                onSend = { showDevNotice() },
                // 点「继续学」卡片：收起弹框，打开对应知识包详情。
                onResume = { item ->
                    lessonPickOpen = false
                    if (item.packId.isNotEmpty()) openPack(item.packId)
                },
            )
        }
        ShareFlowHost()
        cn.com.qlutch.app.home.ImportResultHost { coursePack ->
            if (openedPack.isNullOrEmpty()) {
                openedCoursePackId = coursePack
                openedCourseNodeId = ""
                cn.com.qlutch.app.home.ImportResultCenter.quizPackId = ""
            }
        }
        // 连胜日历画在底部 Tab 和右下角圆钮之后，弹框盖住这两处；zIndex 高于其它壳层弹层。
        Box(Modifier.zIndex(10f)) {
            if (streakCalendarOpen && !shopSettingsOpen) {
                LaunchedEffect(accessToken, streakCalendarOpen) {
                    if (!streakCalendarOpen) return@LaunchedEffect
                    val key = cn.com.qlutch.app.ui.StreakLocalCache.userKeyFromToken(accessToken)
                    val cached = cn.com.qlutch.app.ui.StreakLocalCache.load(context, key)
                    if (cached != null) streakSnapshot = cached
                    val remote = withContext(Dispatchers.IO) { cn.com.qlutch.app.ui.StreakRemote.get(accessToken) }
                    if (remote != null) {
                        cn.com.qlutch.app.ui.StreakLocalCache.save(context, key, remote.raw)
                        streakSnapshot = remote.snapshot
                    } else if (cached == null) {
                        cn.com.qlutch.app.ui.showCapsule("网络异常，请重试")
                        streakCalendarOpen = false
                    }
                }
                streakSnapshot?.let { snap ->
                    cn.com.qlutch.app.ui.StreakCalendarSheet(
                        snapshot = snap,
                        onDismiss = { streakCalendarOpen = false; streakSnapshot = null },
                        onShare = {},
                        onOpenShop = { shopFromCalendar = true; shopOpen = true },
                        onGoLearn = {
                            streakCalendarOpen = false
                            streakSnapshot = null
                            selected = 0
                            beginOpen = true
                        },
                        onTapMissedDay = { day ->
                            scope.launch {
                                if ((streakSnapshot?.repairInventory ?: 0) <= 0) {
                                    cn.com.qlutch.app.ui.TopToastCenter.show("修复道具库存为0，请到商城购买", cn.com.qlutch.app.ui.TopToastKind.Warning)
                                    return@launch
                                }
                                val (ok, reason) = withContext(Dispatchers.IO) { cn.com.qlutch.app.ui.StreakRemote.repair(accessToken, day) }
                                when {
                                    ok -> {
                                        val refreshed = withContext(Dispatchers.IO) { cn.com.qlutch.app.ui.StreakRemote.get(accessToken) }
                                        if (refreshed != null) {
                                            val cacheKey = cn.com.qlutch.app.ui.StreakLocalCache.userKeyFromToken(accessToken)
                                            cn.com.qlutch.app.ui.StreakLocalCache.save(context, cacheKey, refreshed.raw)
                                            streakSnapshot = refreshed.snapshot
                                        }
                                    }
                                    reason == "empty" -> cn.com.qlutch.app.ui.TopToastCenter.show("修复道具库存为0，请到商城购买", cn.com.qlutch.app.ui.TopToastKind.Warning)
                                    else -> cn.com.qlutch.app.ui.TopToastCenter.show("网络异常、请重试", cn.com.qlutch.app.ui.TopToastKind.Warning)
                                }
                            }
                        },
                    )
                }
            }
        }
        // 新入口的商城画在连胜日历（zIndex 10）之上；从冰晶进入时日历保持打开，返回后仍看到日历。
        if (shopOpen) {
            Box(
                Modifier.fillMaxSize().zIndex(11f).clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            ) {
                cn.com.qlutch.app.shell.ShopFlow(
                    accessToken = accessToken,
                    onBack = { shopOpen = false },
                    onOpenSettings = {
                        shopOpen = false
                        shopSettingsOpen = true
                        shopReturnTab = selected
                        selected = 4
                        shopSettingsToken += 1
                    },
                    onOpenLive = {
                        shopOpen = false
                        if (shopFromCalendar) {
                            streakCalendarOpen = false
                            streakSnapshot = null
                        }
                        selected = 1
                    },
                    onAuthExpired = onAuthExpired,
                )
            }
        }
    }
}

@Composable
private fun BoxScope.TabFooter(selected: Int, bottomInset: Dp, onSelect: (Int) -> Unit) {
    val contentWidth = LocalConfiguration.current.screenWidthDp.toFloat()
    val px = { design: Float -> tabDesignDp(design, contentWidth).dp }
    val island = RoundedCornerShape(px(TabBarSpec.islandRadius))
    // 底部 tab 下的渐变遮罩（与顶部 header 渐变方向相反：上透明 → 下页面底色）：
    // tab 悬空处不再割裂，内容（文字/卡片）滚到 tab 下方时先渐隐进页面底色；首页 #F2F5F7，其余 tab 为 ShellTone.page。
    val page = if (selected == 0) QlutchTone.page else ShellTone.page
    val fade = px(TabBarSpec.FOOTER_FADE)
    val total = fade + px(TabBarSpec.frameHeight) + bottomInset
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(total)
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to page.copy(alpha = 0f),
                        (fade / total).coerceIn(0f, 0.95f) to page,
                        1f to page,
                    ),
                ),
            ),
    ) {
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = bottomInset)
                .height(px(TabBarSpec.frameHeight)),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.width(px(TabBarSpec.frameWidth)).height(px(TabBarSpec.frameHeight))) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = px(TabBarSpec.islandX))
                        .padding(top = px(TabBarSpec.islandY), bottom = px(TabBarSpec.componentBottom)),
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .bridgeDropShadow(island, px(TabBarSpec.islandShadowRadius), px(TabBarSpec.islandShadowY))
                            .background(cn.com.qlutch.app.ui.qlutchSurface(), island),
                    )
                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                        BridgeTab("首页", HomeArt.tabHome, selected == 0, TabKind.Home, { onSelect(0) }, contentWidth)
                        BridgeTab("Live", HomeArt.tabPractice, selected == 1, TabKind.Practice, { onSelect(1) }, contentWidth)
                        BridgeTab("知识包", HomeArt.tabPk, selected == 2, TabKind.Center, { onSelect(2) }, contentWidth)
                        BridgeTab("好友", HomeArt.tabFriends, selected == 3, TabKind.Friends, { onSelect(3) }, contentWidth)
                        BridgeTab("我的", HomeArt.tabMe, selected == 4, TabKind.Profile, { onSelect(4) }, contentWidth)
                    }
                }
                Box(Modifier.align(Alignment.TopCenter).zIndex(1f)) {
                    TabCenterBump(contentWidth, selected == 2) { onSelect(2) }
                }
                Box(
                    Modifier
                        .zIndex(2f)
                        .align(Alignment.BottomStart)
                        .offset(x = px(TabBarSpec.markLeftFor(selected)), y = -px(TabBarSpec.markBottomInset()))
                        .size(px(TabBarSpec.markWidth), px(TabBarSpec.markHeight))
                        .background(tabSelectedMark, RoundedCornerShape(px(TabBarSpec.markRadius))),
                )
            }
        }
    }
}
