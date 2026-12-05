package dev.qlutch.app.home

import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import kotlin.math.min
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.qlutch.app.ApiConfig
import dev.qlutch.app.flow.ApiOutcome
import dev.qlutch.app.flow.FlowLogic
import dev.qlutch.app.flow.HttpIdentityApi
import dev.qlutch.app.flow.WaitScreen
import dev.qlutch.app.shell.PendingToast
import dev.qlutch.app.ui.ActionButton
import dev.qlutch.app.ui.ActionButtonType
import dev.qlutch.app.ui.ChallengeCard
import dev.qlutch.app.ui.CircleIconButton
import dev.qlutch.app.ui.CircleIconStyle
import dev.qlutch.app.ui.ContinueLearnCard
import dev.qlutch.app.ui.ContinueTone
import dev.qlutch.app.ui.ListRowKind
import dev.qlutch.app.ui.PublicIcon
import dev.qlutch.app.ui.PublicIconMark
import dev.qlutch.app.ui.PublicListRow
import dev.qlutch.app.ui.PublicRaster
import dev.qlutch.app.ui.PublicRasterImage
import dev.qlutch.app.ui.PublicSidebar
import dev.qlutch.app.ui.RecentTalkCard
import dev.qlutch.app.ui.ResourceChip
import dev.qlutch.app.ui.ResourceChipKind
import dev.qlutch.app.ui.SearchCapsule
import dev.qlutch.app.ui.sidebarSafeExtra
import dev.qlutch.app.ui.SectionHeader
import dev.qlutch.app.ui.SectionTrailing
import dev.qlutch.app.ui.SidebarEntry
import dev.qlutch.app.ui.TalkTone
import dev.qlutch.app.ui.designDp
import dev.qlutch.app.ui.publicContentScale
import dev.qlutch.app.splash.ReduceMotion
import kotlinx.coroutines.isActive

private val page = Color(0xFFF2F5F7)
private val ink = Color(0xFF0F172A)
private val muted = Color(0xFF7C848F)
private val slate = Color(0xFF64748B)
private val paper = Color(0xFFFFFFFF)
internal val tabSelectedMark = Color(0xFF6C5CE7)
private val brand = tabSelectedMark
private val badge = Color(0xFF7C38E8)
private val inviteTrack = Color(0xFFEEE9FE)
private val line = Color(0xFFE1E8F0)
private val ringTrack = Color(0xFFF1F5F9)
internal val tabShadow = Color(0xFF0F172A).copy(alpha = 0.08f)

internal object HomeDockMetrics {
    val fabGap = 12.dp
    val fabSize = 56.dp

    @Composable
    fun footerHeight(): Dp = tabDesignDp(TabBarSpec.frameHeight, LocalConfiguration.current.screenWidthDp.toFloat()).dp

    @Composable
    fun aboveFooter(): Dp = footerHeight() + fabGap

    @Composable
    fun clearance(): Dp = aboveFooter() + fabSize
}

internal enum class TabKind {
    Home,
    Practice,
    Center,
    Friends,
    Profile,
}

internal fun Modifier.bridgeDropShadow(shape: Shape, blur: Dp, offsetY: Dp): Modifier = dropShadow(
    shape = shape,
    shadow = Shadow(
        radius = blur,
        spread = 0.dp,
        offset = DpOffset(0.dp, offsetY),
        color = tabShadow,
    ),
)

@Composable
fun HomeScreen(
    accessToken: String,
    bottomInset: Dp = 0.dp,
    onDrawerChange: (Boolean) -> Unit = {},
    onImportChange: (Boolean) -> Unit = {},
    onSchoolChange: (Boolean) -> Unit = {},
    onBeginLearn: () -> Unit = {},
    onOpenPack: (String) -> Unit = {},
    onAuthExpired: (String) -> Unit = {},
) {
    val context = LocalContext.current
    var live by remember { mutableStateOf(HomeRules.unavailable()) }
    var reload by remember { mutableIntStateOf(0) }
    var drawer by remember { mutableStateOf(false) }
    var schoolOpen by remember { mutableStateOf(false) }
    var schoolName by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("") }
    var importEntry by remember { mutableStateOf<ImportEntry?>(null) }
    var knownPacks by remember { mutableStateOf<List<KnownPack>>(emptyList()) }
    var recording by remember { mutableStateOf<KnownPack?>(null) }
    var mining by remember { mutableStateOf<MiningJob?>(null) }
    var miningError by remember { mutableStateOf("") }
    var miningBusy by remember { mutableStateOf(false) }
    val view = live
    LaunchedEffect(view.frameId) { drawer = view.drawer }
    LaunchedEffect(drawer) { onDrawerChange(drawer) }
    LaunchedEffect(importEntry != null || mining != null) { onImportChange(importEntry != null || mining != null) }
    LaunchedEffect(schoolOpen) { onSchoolChange(schoolOpen) }
    DisposableEffect(Unit) { onDispose { onDrawerChange(false); onImportChange(false); onSchoolChange(false) } }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) reload += 1
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(accessToken) { reload += 1 }
    DisposableEffect(accessToken, reload) {
        if (reload == 0) return@DisposableEffect onDispose {}
        val requested = reload
        var current = true
        val worker = Thread {
            val next = loadHome(accessToken)
            val saved = SavedSchool.read(context, accessToken)
            Handler(Looper.getMainLooper()).post {
                if (!current || requested != reload) return@post
                when (next) {
                    is HomeFetch.Expired -> onAuthExpired(next.message)
                    is HomeFetch.Ready -> {
                        live = next.presentation
                        knownPacks = next.packs
                    }
                    is HomeFetch.Down -> live = next.presentation
                }
                schoolName = saved
            }
        }
        worker.start()
        onDispose {
            current = false
            worker.interrupt()
        }
    }
    Box(Modifier.fillMaxSize().background(page)) {
        HomeColumn(
            view,
            notice,
            drawer,
            bottomInset,
            onOpenMenu = { drawer = true },
            onEntry = { notice = it },
            onImport = { importEntry = it },
            schoolName = schoolName,
            onOpenSchool = {
                schoolOpen = true
                onSchoolChange(true)
            },
            onPending = { notice = SchoolBoard.pending },
            onOpenPack = onOpenPack,
        )
        if (!drawer && !schoolOpen) {
            HomeDock(bottomInset, { notice = it }, onBeginLearn)
        }
        if (drawer) {
            val density = LocalDensity.current
            val statusTopPx = WindowInsets.statusBars.getTop(density)
            val navBottomPx = WindowInsets.navigationBars.getBottom(density)
            Popup(properties = PopupProperties(focusable = true)) {
                Sidebar(
                    view.userLabel,
                    statusTopPx = statusTopPx,
                    navBottomPx = navBottomPx,
                    onClose = { drawer = false },
                    onEntry = { notice = it },
                )
            }
        }
        val openRecording = recording
        if (openRecording != null) {
            RecordPage(
                accessToken = accessToken,
                packId = openRecording.id,
                packTitle = openRecording.title,
                onLeave = { recording = null },
                onToast = { notice = it },
            )
        } else if (importEntry != null) {
            ImportSheetHost(
                accessToken = accessToken,
                entry = importEntry ?: ImportEntry.Plus,
                knownPacks = knownPacks,
                onDismiss = { importEntry = null },
                onToast = { notice = it },
                onOpenRecording = { id, title ->
                    recording = KnownPack(id, title)
                    importEntry = null
                },
                onOpenMining = { jobId, packId, materialId ->
                    importEntry = null
                    miningError = ""
                    miningBusy = false
                    mining = MiningJob(jobId, packId, materialId, 0)
                },
            )
        }
        val digging = mining
        if (digging != null) {
            Box(Modifier.fillMaxSize().background(page)) {
                WaitScreen(
                    jobId = digging.jobId,
                    generation = digging.generation,
                    error = miningError,
                    busy = miningBusy,
                    onBack = {
                        mining = null
                        miningError = ""
                        reload += 1
                    },
                    onPoll = { HttpIdentityApi(ApiConfig.BASE_URL).getJob(accessToken, digging.jobId) },
                    onReady = {
                        mining = null
                        miningError = ""
                        reload += 1
                    },
                    onPollError = { miningError = it },
                    onRetry = { retryMining(accessToken, digging) { next, busy, error ->
                        miningBusy = busy
                        miningError = error
                        if (next != null) mining = next
                    } },
                )
            }
        }
        if (schoolOpen && schoolName.isNotEmpty()) {
            SchoolLockedPage(
                schoolName = schoolName,
                onBack = {
                    schoolOpen = false
                    onSchoolChange(false)
                },
                onPending = { notice = SchoolBoard.pending },
            )
        }
        if (notice == SchoolBoard.pending) {
            Box(Modifier.align(Alignment.Center).clickable { notice = "" }) {
                PendingToast(SchoolBoard.pending)
            }
        }
    }
}

private data class MiningJob(val jobId: String, val packId: String, val materialId: String, val generation: Int)

private fun retryMining(accessToken: String, current: MiningJob, onResult: (MiningJob?, Boolean, String) -> Unit) {
    onResult(null, true, "")
    Thread {
        val job = HttpIdentityApi(ApiConfig.BASE_URL).createImport(
            FlowLogic.newIdempotencyKey(),
            accessToken,
            current.packId,
            current.materialId,
        )
        val next = when (job) {
            is ApiOutcome.Ok -> current.copy(
                jobId = job.value.job_id,
                packId = job.value.pack_id,
                materialId = job.value.material_id,
                generation = current.generation + 1,
            )
            else -> null
        }
        val error = when (job) {
            is ApiOutcome.Err -> job.code
            is ApiOutcome.Transport -> job.reason
            else -> ""
        }
        Handler(Looper.getMainLooper()).post { onResult(next, false, error) }
    }.start()
}

private sealed class HomeFetch {
    data class Ready(val presentation: HomePresentation, val packs: List<KnownPack>) : HomeFetch()
    data class Expired(val message: String) : HomeFetch()
    data class Down(val presentation: HomePresentation) : HomeFetch()
}

private fun loadHome(accessToken: String): HomeFetch {
    if (accessToken.isEmpty()) return HomeFetch.Down(HomeRules.unavailable())
    val raw = dev.qlutch.app.wireRequest(ApiConfig.BASE_URL, "GET", "/v1/home", accessToken)
        ?: return HomeFetch.Down(HomeRules.unavailable())
    if (raw.status != 200) {
        val problem = dev.qlutch.app.parseApiProblem(raw.status, raw.text)
        if (problem.authExpired) return HomeFetch.Expired(problem.displayMessage)
        return HomeFetch.Down(HomeRules.unavailable())
    }
    return try {
        val body = dev.qlutch.contract.parseHomeSnapshot(raw.text)
        val packs = body.knowledge_packs.items.map { item ->
            KnownPack(item.pack_id, item.title.ifBlank { "未命名知识包" })
        }
        HomeFetch.Ready(HomeRules.fromSnapshot(body), packs)
    } catch (_: Exception) {
        HomeFetch.Down(HomeRules.unavailable())
    }
}

@Composable
private fun HomeColumn(
    view: HomePresentation,
    notice: String,
    drawer: Boolean,
    bottomInset: Dp,
    onOpenMenu: () -> Unit,
    onEntry: (String) -> Unit,
    onImport: (ImportEntry) -> Unit,
    schoolName: String,
    onOpenSchool: () -> Unit,
    onPending: () -> Unit,
    onOpenPack: (String) -> Unit,
) {
    val scroll = rememberScrollState()
    val continueScroll = rememberScrollState()
    val density = LocalDensity.current
    LaunchedEffect(view.frameId, view.continueOffset) {
        continueScroll.scrollTo(with(density) { view.continueOffset.dp.roundToPx() })
    }
    val bottomPad = if (drawer) 16.dp else HomeDockMetrics.clearance() + bottomInset + 20.dp
    val importScale = publicContentScale(LocalConfiguration.current.screenWidthDp.toFloat())
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(scroll)
            .padding(start = 16.dp, top = 16.dp, bottom = bottomPad),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (view.banner.isNotEmpty()) {
            Text(view.banner, color = brand, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(end = 16.dp))
        }
        TopBar(view, onOpenMenu)
        StudyFloat()
        WantRow(onEntry, onImport, importScale)
        QuickRow(onImport, importScale)
        SectionTitle("接着练", true) { onEntry("查看全部只留入口，落地页不在本包") }
        if (view.continueEmpty != null) {
            EmptyCopy(view.continueEmpty)
        } else {
            Row(
                Modifier.horizontalScroll(continueScroll),
                horizontalArrangement = Arrangement.spacedBy(HomeRules.boardUnit(LocalConfiguration.current.screenWidthDp.toFloat(), 8f).dp),
            ) {
                view.continues.forEachIndexed { index, card ->
                    ContinueCardView(card, ContinueTone.entries[index % ContinueTone.entries.size])
                }
                Spacer(Modifier.width(16.dp))
            }
        }
        if (view.showOnline) {
            Text(HomeRules.TITLE_ONLINE, color = ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            view.invites.forEach { InviteCardView(it) { onEntry("接受邀约只留入口，应战不在本包") } }
        }
        if (schoolName.isNotEmpty()) {
            SchoolHomeBlock(schoolName, onOpenSchool)
        }
        SectionTitle(HomeRules.TITLE_PK, true) { onEntry("查看全部只留入口，落地页不在本包") }
        if (view.pkEmpty != null) {
            EmptyCopy(view.pkEmpty)
        } else {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                view.pk.forEach { PkCardView(it, onEntry) }
                Spacer(Modifier.width(16.dp))
            }
        }
        SectionTitle("好友最近在练", view.recentSeeAll) { onEntry("查看全部只留入口，落地页不在本包") }
        if (view.recentEmpty != null) EmptyCopy(view.recentEmpty) else {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                view.recent.forEach { RecentCardView(it) }
                Spacer(Modifier.width(16.dp))
            }
        }
        PackHeader { onImport(ImportEntry.PackPlus) }
        if (view.packsEmpty != null) EmptyCopy(view.packsEmpty) else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                view.packs.forEach { pack ->
                    val open = {
                        if (pack.packId.isNotEmpty()) onOpenPack(pack.packId)
                    }
                    MyPackCard(
                        title = pack.title,
                        pointsLabel = pack.points,
                        bar = packBarColor(pack.colorHex),
                        progressPercent = pack.progressPercent,
                        onOpen = open,
                        onMenu = open,
                        modifier = Modifier.padding(end = 16.dp),
                        scale = tabScale(LocalConfiguration.current.screenWidthDp.toFloat()),
                    )
                }
            }
        }
        SectionTitle("最近对话", view.talksSeeAll) { onEntry("查看全部只留入口，落地页不在本包") }
        if (view.talksEmpty != null) EmptyCopy(view.talksEmpty) else {
            view.talks.forEachIndexed { index, card ->
                TalkCardView(card, if (index % 2 == 0) TalkTone.Lavender else TalkTone.Teal) {
                    onEntry("对话入口已留，讲题页不在本包")
                }
            }
        }
        if (notice.isNotEmpty()) {
            Text(notice, color = slate, fontSize = 12.sp, modifier = Modifier.padding(end = 16.dp))
        }
    }
}

@Composable
private fun BoxScope.HomeDock(bottomInset: Dp, onEntry: (String) -> Unit, onBeginLearn: () -> Unit) {
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = HomeDockMetrics.aboveFooter() + bottomInset)
            .fillMaxWidth()
            .height(HomeDockMetrics.fabSize),
    ) {
        Row(
            Modifier
                .align(Alignment.Center)
                .height(HomeRules.SEARCH_PARENT.dp)
                .clip(RoundedCornerShape(25.dp))
                .background(paper)
                .clickable { onEntry("搜索入口已留，结果页不在本包") }
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SearchMark()
            Text("搜索知识包", color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp)
                .size(56.dp)
                .shadow(8.dp, CircleShape)
                .clip(CircleShape)
                .background(ink)
                .clickable(onClick = onBeginLearn)
                .semantics { contentDescription = "开始学习" },
            contentAlignment = Alignment.Center,
        ) {
            HomeAsset(HomeArt.fabGamepad, Modifier.size(40.dp))
        }
    }
}

@Composable
private fun TopBar(view: HomePresentation, onOpenMenu: () -> Unit) {
    val scale = tabScale(LocalConfiguration.current.screenWidthDp.toFloat())
    Row(Modifier.fillMaxWidth().padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        CircleIconButton(onClick = onOpenMenu, scale = scale, icon = { PublicIconMark(PublicIcon.Menu, Modifier.fillMaxSize()) })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ResourceChip(ResourceChipKind.Coins, view.coins, onClick = {}, scale = scale, icon = { HomeAsset(HomeArt.coin, Modifier.fillMaxSize()) })
            Chip(null, view.practice)
            ResourceChip(ResourceChipKind.Friends, view.friends, onClick = {}, scale = scale)
        }
    }
}

@Composable
private fun Chip(image: String?, label: String) {
    Row(
        Modifier.clip(RoundedCornerShape(25.dp)).background(paper).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (image != null) HomeAsset(image, Modifier.size(18.dp)) else Box(Modifier.size(18.dp).clip(CircleShape).background(inviteTrack))
        Text(label, color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun StudyFloat(slotWidth: Float = HomeRules.STUDY_SLOT_WIDTH) {
    BoxWithConstraints(Modifier.width(slotWidth.dp).background(page)) {
        val fitted = min(maxWidth.value, slotWidth)
        val place = HomeRules.studyPlacement(fitted)
        val dy = rememberStudyCharacterDy(place.slotWidth)
        Box(Modifier.size(place.slotWidth.dp, place.slotHeight.dp)) {
            HomeAsset(HomeArt.map, Modifier.size(place.slotWidth.dp, place.slotHeight.dp))
            HomeAsset(
                HomeArt.character,
                Modifier
                    .offset(x = place.characterX.dp, y = place.characterY.dp + dy)
                    .size(place.characterW.dp, place.characterH.dp),
            )
            HomeAsset(
                HomeArt.lettering,
                Modifier
                    .offset(x = place.letteringX.dp, y = place.letteringY.dp)
                    .size(place.letteringW.dp, place.letteringH.dp),
            )
        }
    }
}

@Composable
private fun rememberStudyCharacterDy(slotWidth: Float): Dp {
    val context = LocalContext.current
    var reduceMotion by remember { mutableStateOf(ReduceMotion.isEnabled(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reduceMotion = ReduceMotion.isEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var elapsed by remember { mutableLongStateOf(0L) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        val start = SystemClock.elapsedRealtime()
        while (isActive) {
            withFrameNanos {
                elapsed = SystemClock.elapsedRealtime() - start
            }
        }
    }
    if (reduceMotion) return 0.dp
    val amplitude = HomeRules.floatAmplitudeForSlot(slotWidth)
    return HomeRules.floatOffsetPx(elapsed, amplitude).dp
}

@Composable
private fun WantRow(onEntry: (String) -> Unit, onImport: (ImportEntry) -> Unit, scale: Float) {
    var query by remember { mutableStateOf("") }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(end = 16.dp)) {
        val contentDesign = homeImportContentDesign(maxWidth.value, scale)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(designDp(HOME_IMPORT_GAP_PX, scale)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircleIconButton(
                onClick = { onImport(ImportEntry.Plus) },
                scale = scale,
                showEdge = false,
                iconSize = 20f,
                icon = { HomeImportPlusMark(Modifier.fillMaxSize()) },
            )
            SearchCapsule(
                text = query,
                placeholder = "我想学…",
                onChange = { query = it },
                onClear = { query = "" },
                showClear = query.isNotEmpty(),
                onDone = { onEntry("我想学入口已留，搜索结果页不在本包") },
                scale = scale,
                widthPx = homeImportCapsuleWidthPx(contentDesign),
                showEdge = false,
            )
        }
    }
}

@Composable
private fun QuickRow(onImport: (ImportEntry) -> Unit, scale: Float) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(end = 16.dp)) {
        val widthPx = homeImportQuickWidthPx(homeImportContentDesign(maxWidth.value, scale))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(designDp(HOME_IMPORT_GAP_PX, scale)),
        ) {
            listOf(
                Triple("文件", ImportEntry.File, HomeQuickIcon.File),
                Triple("照片", ImportEntry.Photo, HomeQuickIcon.Photo),
                Triple("更多", ImportEntry.More, HomeQuickIcon.More),
            ).forEach { (label, entry, icon) ->
                ActionButton(
                    type = ActionButtonType.Secondary,
                    label = label,
                    onClick = { onImport(entry) },
                    icon = { HomeQuickIconMark(icon, Modifier.fillMaxSize()) },
                    scale = scale,
                    widthPx = widthPx,
                    showEdge = false,
                    iconSize = 18f,
                    heightPx = 42f,
                )
            }
        }
    }
}

/** Circle diameter on the home import row, in design pixels. */
internal const val HOME_IMPORT_CIRCLE_PX = 40f

/** Gap between the circle and the capsule, and between the quick entries. */
internal const val HOME_IMPORT_GAP_PX = 8f

internal fun homeImportContentDesign(rowWidthDp: Float, scale: Float): Float {
    if (!rowWidthDp.isFinite() || rowWidthDp <= 0f || !scale.isFinite() || scale <= 0f) return 0f
    return rowWidthDp / scale
}

/** Capsule design width: row content width minus the 40 circle and the gap. */
internal fun homeImportCapsuleWidthPx(contentWidthDesign: Float): Float =
    contentWidthDesign - HOME_IMPORT_CIRCLE_PX - HOME_IMPORT_GAP_PX

/** Equal design width for the three secondary quick entries, after two gaps. */
internal fun homeImportQuickWidthPx(contentWidthDesign: Float): Float =
    (contentWidthDesign - HOME_IMPORT_GAP_PX * 2f) / 3f

@Composable
private fun SectionTitle(title: String, seeAll: Boolean, onSeeAll: () -> Unit) {
    val scale = tabScale(LocalConfiguration.current.screenWidthDp.toFloat())
    SectionHeader(
        title = title,
        trailing = if (seeAll) SectionTrailing.ViewAll else SectionTrailing.None,
        onAction = onSeeAll,
        scale = scale,
    )
}

@Composable
private fun PackHeader(onPlus: () -> Unit) {
    val scale = tabScale(LocalConfiguration.current.screenWidthDp.toFloat())
    SectionHeader(title = "我的知识包", trailing = SectionTrailing.Plus, onAction = onPlus, scale = scale)
}

@Composable
private fun EmptyCopy(text: String) {
    Text(text, color = muted, fontSize = 14.sp, modifier = Modifier.padding(end = 16.dp))
}

@Composable
private fun ContinueCardView(card: ContinueCard, tone: ContinueTone) {
    val scale = tabScale(LocalConfiguration.current.screenWidthDp.toFloat())
    ContinueLearnCard(
        tone = tone,
        title = card.title,
        meta = card.activity,
        onClick = {},
        scale = scale,
    )
}

@Composable
private fun cardColor() = paper

@Composable
private fun InviteCardView(card: InviteCard, onAccept: () -> Unit) {
    val scale = tabScale(LocalConfiguration.current.screenWidthDp.toFloat())
    ChallengeCard(
        name = card.name,
        packName = card.title,
        onCta = onAccept,
        badge = true,
        badgeLabel = "邀请挑战",
        progress = true,
        progressValue = card.fill,
        scale = scale,
        avatar = { HomeAsset(card.avatar, Modifier.fillMaxSize(), crop = true) },
    )
}

@Composable
private fun PkCardView(card: PkCard, onEntry: (String) -> Unit) {
    Column(Modifier.width(300.dp).clip(RoundedCornerShape(22.dp)).background(cardColor()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeAsset(card.avatar, Modifier.size(48.dp).clip(CircleShape), crop = true)
            Column {
                Text(card.name, color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(card.title, color = muted, fontSize = 13.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .weight(1f)
                    .height(36.dp)
                    .border(1.dp, line, RoundedCornerShape(25.dp))
                    .clip(RoundedCornerShape(25.dp))
                    .clickable { onEntry("开始只留入口，对局页不在本包") },
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HomeAsset(HomeArt.livePk, Modifier.size(32.dp))
                Text("开始", color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            PkRound(HomeArt.wave, "打招呼") { onEntry("挥手只留入口") }
            PkRound(HomeArt.pkChat, "发消息") { onEntry("对话只留入口") }
        }
    }
}

@Composable
private fun PkRound(image: String, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(36.dp)
            .border(1.dp, line, CircleShape)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        HomeAsset(image, Modifier.size(26.dp))
    }
}

@Composable
private fun RecentCardView(card: RecentCard) {
    Column(Modifier.width(180.dp).clip(RoundedCornerShape(22.dp)).background(paper).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(card.title, color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HomeAsset(card.avatar, Modifier.size(28.dp).clip(CircleShape), crop = true)
            Text(card.name, color = slate, fontSize = 12.sp)
        }
    }
}

@Composable
private fun TalkCardView(card: TalkCard, tone: TalkTone, onClick: () -> Unit) {
    val scale = tabScale(LocalConfiguration.current.screenWidthDp.toFloat())
    RecentTalkCard(
        tone = tone,
        title = card.title,
        meta = card.whenLabel,
        onClick = onClick,
        illustration = if (tone == TalkTone.Teal) PublicRaster.ChatBubbles else PublicRaster.Pack,
        scale = scale,
    )
}

@Composable
private fun MenuMark() {
    Canvas(Modifier.size(14.dp, 10.dp)) {
        val y = listOf(1f, size.height / 2f, size.height - 1f)
        y.forEach { lineY ->
            drawLine(ink, Offset(0f, lineY), Offset(size.width, lineY), strokeWidth = 2f)
        }
    }
}

@Composable
private fun AddMark(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.12f
        val inset = stroke / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawLine(ink, Offset(inset, center.y), Offset(size.width - inset, center.y), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(ink, Offset(center.x, inset), Offset(center.x, size.height - inset), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
private fun SearchMark() {
    // Bridge icon-search is a 16-unit mark. Drawn at half the search chip so the
    // glyph height is 50% of that parent. Glass sits at (2.05, 2.05) sized 10.3
    // from an 11 viewBox; the handle sits at (10.05, 10.05) sized 4.3.
    Canvas(Modifier.size(HomeRules.glyphHeight(HomeRules.SEARCH_PARENT).dp)) {
        val unit = size.minDimension / 16f
        val circleScale = 10.3f / 11f
        val circleCenter = (2.05f + 5.15f * circleScale) * unit
        drawCircle(
            slate,
            radius = 4.4f * circleScale * unit,
            center = Offset(circleCenter, circleCenter),
            style = Stroke(width = 1.5f * circleScale * unit),
        )
        val handleScale = 4.3f / 5f
        val handleOrigin = 10.05f * unit
        drawLine(
            slate,
            Offset(handleOrigin + 0.75f * handleScale * unit, handleOrigin + 0.75f * handleScale * unit),
            Offset(handleOrigin + 3.55f * handleScale * unit, handleOrigin + 3.55f * handleScale * unit),
            strokeWidth = 1.5f * handleScale * unit,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun HomeTabIcon(name: String, modifier: Modifier = Modifier) {
    HomeAsset(name, modifier)
}

@Composable
internal fun BridgeTab(
    title: String,
    art: String,
    selected: Boolean,
    kind: TabKind,
    onClick: () -> Unit,
    contentWidthDp: Float,
    modifier: Modifier = Modifier,
) {
    if (kind == TabKind.Center) {
        // TabCenterBump draws the disc and owns the 知识包 control.
        Box(Modifier.clearAndSetSemantics {})
        return
    }
    val index = kind.ordinal
    val px = { design: Float -> tabDesignDp(design, contentWidthDp).dp }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier
            .offset(x = px(TabBarSpec.imageLeft(index)), y = px(TabBarSpec.glyphY[index]))
            .requiredSize(px(TabBarSpec.glyphSize[index]))
            .semantics {
                role = Role.Tab
                contentDescription = title
                this.selected = selected
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
    ) {
        if (pressed) {
            // One shared circle, centered on this cutout. The default ripple is
            // a rectangle and reads as a different gray block on each icon.
            Box(
                Modifier
                    .align(Alignment.Center)
                    .requiredSize(px(TabIconLayout.pressDiameter))
                    .background(line, CircleShape),
            )
        }
        HomeAsset(
            art,
            Modifier.requiredSize(px(TabBarSpec.glyphSize[index])),
        )
    }
}

@Composable
internal fun TabCenterBump(contentWidthDp: Float, selected: Boolean, onClick: () -> Unit) {
    val px = { design: Float -> tabDesignDp(design, contentWidthDp).dp }
    val diameter = px(TabBarSpec.bumpDiameter)
    val blur = px(TabBarSpec.bumpShadowRadius)
    val drop = px(TabBarSpec.bumpShadowY)
    // The blur spreads past the disc. The layer has to be larger than the disc
    // or the offscreen buffer clips the shadow before the island can erase it.
    val bleed = blur * 3 + drop
    Box(Modifier.offset(y = px(TabBarSpec.bumpY)).size(diameter)) {
        Box(
            Modifier
                .offset(x = -bleed, y = -bleed)
                .size(diameter + bleed * 2)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            Box(
                Modifier
                    .offset(x = bleed, y = bleed)
                    .size(diameter)
                    .bridgeDropShadow(CircleShape, blur, drop)
                    .background(Color.White, CircleShape),
            )
            Canvas(Modifier.fillMaxSize()) {
                val unit = px(1f).toPx()
                val bleedPx = bleed.toPx()
                val bumpLeft = (TabBarSpec.frameWidth - TabBarSpec.bumpDiameter) / 2f
                val left = (TabBarSpec.islandX - bumpLeft) * unit + bleedPx
                val top = (TabBarSpec.islandY - TabBarSpec.bumpY) * unit + bleedPx
                // Drop the disc shadow where it lands on the island. The part
                // that sticks out above the island stays, at the same blur.
                drawRoundRect(
                    color = Color.Black,
                    topLeft = Offset(left, top),
                    size = Size(TabBarSpec.islandWidth * unit, TabBarSpec.islandHeight * unit),
                    cornerRadius = CornerRadius(TabBarSpec.islandRadius * unit),
                    blendMode = BlendMode.DstOut,
                )
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Color.White, CircleShape)
                .then(Modifier.clickable(onClick = onClick))
                .semantics {
                    role = Role.Tab
                    contentDescription = "知识包"
                    this.selected = selected
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            HomeAsset(
                HomeArt.tabPk,
                Modifier
                    .padding(top = px(TabBarSpec.bumpIconTop))
                    .requiredSize(px(TabBarSpec.bumpIcon)),
            )
        }
    }
}

@Composable
internal fun HomeAsset(name: String, modifier: Modifier, crop: Boolean = false) {
    val context = LocalContext.current
    val bitmap = remember(name) { decodeAsset(context, name) }
    if (bitmap != null) {
        Image(bitmap, contentDescription = null, modifier = modifier, contentScale = if (crop) ContentScale.Crop else ContentScale.Fit)
    } else {
        Box(modifier.clip(RoundedCornerShape(8.dp)).background(inviteTrack))
    }
}

private fun decodeAsset(context: android.content.Context, name: String): ImageBitmap? {
    return try {
        context.assets.open("home/$name.png").use { stream ->
            BitmapFactory.decodeStream(stream)?.asImageBitmap()
        }
    } catch (_: Exception) {
        null
    }
}

@Composable
private fun Sidebar(
    userLabel: String,
    statusTopPx: Int,
    navBottomPx: Int,
    onClose: () -> Unit,
    onEntry: (String) -> Unit,
) {
    val scale = tabScale(LocalConfiguration.current.screenWidthDp.toFloat())
    val density = LocalDensity.current
    val view = LocalView.current
    var safeTop by remember { mutableStateOf(with(density) { statusTopPx.toDp() }) }
    var safeBottom by remember { mutableStateOf(with(density) { navBottomPx.toDp() }) }
    Box(
        Modifier.fillMaxSize().onGloballyPositioned {
            val pos = IntArray(2)
            view.getLocationOnScreen(pos)
            val topExtra = sidebarSafeExtra(statusTopPx, pos[1])
            val bottomGap = (view.rootView.height - (pos[1] + view.height)).coerceAtLeast(0)
            val bottomExtra = sidebarSafeExtra(navBottomPx, bottomGap)
            safeTop = with(density) { topExtra.toDp() }
            safeBottom = with(density) { bottomExtra.toDp() }
        },
    ) {
        PublicSidebar(
            accountName = userLabel,
            onSearch = { onEntry("搜索入口已留，结果页不在本包") },
            onClose = onClose,
            scale = scale,
            safeTop = safeTop,
            safeBottom = safeBottom,
            avatar = { HomeAsset(HomeArt.sidebarAvatar, Modifier.fillMaxSize(), crop = true) },
            wordmark = { PublicRasterImage(PublicRaster.Wordmark, Modifier.fillMaxSize()) },
            items = listOf(
                SidebarEntry("邀请好友", "把 Qlutch 推荐给同学或同事", { onEntry("邀请好友只留入口，分享链路不在本包"); onClose() }, { PublicIconMark(PublicIcon.People, Modifier.fillMaxSize()) }),
                SidebarEntry("设置", null, { onEntry("设置入口已留，设置页不在本包"); onClose() }, { PublicIconMark(PublicIcon.Settings, Modifier.fillMaxSize()) }),
            ),
            historyTitle = "历史",
            history = listOf(
                SidebarEntry("错题复习", "逐步讲解", { onEntry("错题复习入口已留"); onClose() }, { PublicIconMark(PublicIcon.Note, Modifier.fillMaxSize()) }),
                SidebarEntry("最近对话", "对话", { onEntry("最近对话入口已留"); onClose() }, { PublicIconMark(PublicIcon.Message, Modifier.fillMaxSize()) }),
            ),
        )
    }
}
