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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
            Popup(properties = PopupProperties(focusable = true)) {
                Sidebar(view.userLabel, onClose = { drawer = false }, onEntry = { notice = it })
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
        WantRow(onEntry, onImport)
        QuickRow(onImport)
        SectionTitle("接着练", true) { onEntry("查看全部只留入口，落地页不在本包") }
        if (view.continueEmpty != null) {
            EmptyCopy(view.continueEmpty)
        } else {
            Row(
                Modifier.horizontalScroll(continueScroll),
                horizontalArrangement = Arrangement.spacedBy(HomeRules.boardUnit(LocalConfiguration.current.screenWidthDp.toFloat(), 8f).dp),
            ) {
                view.continues.forEach { card ->
                    ContinueCardView(card)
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
            val contentWidth = LocalConfiguration.current.screenWidthDp.toFloat()
            val ringDiameter = tabDesignDp(PackRingSpec.homeDiameter, contentWidth).dp
            val ringStroke = tabDesignDp(PackRingSpec.homeStroke, contentWidth).dp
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
                        ringDiameter = ringDiameter,
                        ringStroke = ringStroke,
                        ringTrack = PackRingSpec.homeTrack,
                        ringProgress = PackRingSpec.homeProgress,
                        modifier = Modifier.padding(end = 16.dp),
                    )
                }
            }
        }
        SectionTitle("最近对话", view.talksSeeAll) { onEntry("查看全部只留入口，落地页不在本包") }
        if (view.talksEmpty != null) EmptyCopy(view.talksEmpty) else {
            view.talks.forEach { TalkCardView(it) { onEntry("对话入口已留，讲题页不在本包") } }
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
    Row(Modifier.fillMaxWidth().padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(paper).clickable(onClick = onOpenMenu), contentAlignment = Alignment.Center) {
            MenuMark()
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(HomeArt.coin, view.coins)
            Chip(null, view.practice)
            Chip(null, view.friends)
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
private fun StudyFloat() {
    BoxWithConstraints(Modifier.width(HomeRules.STUDY_SLOT_WIDTH.dp).background(page)) {
        val slotWidth = min(maxWidth.value, HomeRules.STUDY_SLOT_WIDTH)
        val place = HomeRules.studyPlacement(slotWidth)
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
private fun WantRow(onEntry: (String) -> Unit, onImport: (ImportEntry) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(end = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(HomeRules.ADD_PARENT.dp).clip(CircleShape).background(paper).clickable { onImport(ImportEntry.Plus) },
            contentAlignment = Alignment.Center,
        ) {
            AddMark(Modifier.size(HomeRules.glyphHeight(HomeRules.ADD_PARENT).dp))
        }
        Box(Modifier.weight(1f).height(50.dp).clip(RoundedCornerShape(25.dp)).background(paper).clickable { onEntry("我想学入口已留，搜索结果页不在本包") }, contentAlignment = Alignment.CenterStart) {
            Text("我想学…", color = muted, fontSize = 15.sp, modifier = Modifier.padding(start = 16.dp))
        }
    }
}

@Composable
private fun QuickRow(onImport: (ImportEntry) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(end = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("文件" to ImportEntry.File, "照片" to ImportEntry.Photo, "更多" to ImportEntry.More).forEach { (label, entry) ->
            Row(
                Modifier.weight(1f).clip(RoundedCornerShape(25.dp)).background(paper).clickable { onImport(entry) }.padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(label, color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, seeAll: Boolean, onSeeAll: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(end = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        if (seeAll) Text("查看全部", color = muted, fontSize = 14.sp, modifier = Modifier.clickable(onClick = onSeeAll))
    }
}

@Composable
private fun PackHeader(onPlus: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(end = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("我的知识包", color = ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text("+", color = ink, fontSize = 20.sp, modifier = Modifier.clickable(onClick = onPlus))
    }
}

@Composable
private fun EmptyCopy(text: String) {
    Text(text, color = muted, fontSize = 14.sp, modifier = Modifier.padding(end = 16.dp))
}

@Composable
private fun ContinueCardView(card: ContinueCard) {
    val screen = LocalConfiguration.current.screenWidthDp.toFloat()
    fun unit(px: Float) = HomeRules.boardUnit(screen, px).dp
    Row(
        Modifier
            .width(unit(294f))
            .height(unit(84f))
            .clip(RoundedCornerShape(unit(22f)))
            .background(cardColor())
            .padding(start = unit(12f), end = unit(16f), top = unit(12f), bottom = unit(12f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(unit(12f)),
    ) {
        CrystalMark(card.percent, card.state, card.image, unit(48f))
        Column(verticalArrangement = Arrangement.spacedBy(unit(4f))) {
            Text(card.title, color = ink, fontSize = unit(14f).value.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            if (card.activity.isNotEmpty()) Text(card.activity, color = muted, fontSize = unit(12f).value.sp, maxLines = 1)
        }
    }
}

@Composable
private fun cardColor() = paper

@Composable
private fun InviteCardView(card: InviteCard, onAccept: () -> Unit) {
    val screen = LocalConfiguration.current.screenWidthDp.toFloat()
    fun unit(px: Float) = HomeRules.boardUnit(screen, px).dp
    val shape = RoundedCornerShape(unit(26f))
    val nameInk = Color(0xFF131925)
    val packInk = Color(0xFF37424B)
    val hairline = Color(0xFFE5E7EB)
    val buttonLine = Color(0xFFE3E7EC)
    Box(
        Modifier
            .width(unit(294f))
            .height(unit(144f))
            .dropShadow(
                shape = shape,
                shadow = Shadow(
                    radius = unit(12f),
                    spread = 0.dp,
                    offset = DpOffset(0.dp, unit(4f)),
                    color = Color(0xFF1A1F2E).copy(alpha = 0.06f),
                ),
            )
            .clip(shape)
            .background(paper)
            .border(unit(1f), hairline, shape),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(start = unit(16f), end = unit(16f), top = unit(24f), bottom = unit(16f)),
            verticalArrangement = Arrangement.spacedBy(unit(12f)),
        ) {
            Row(
                Modifier.fillMaxWidth().height(unit(50f)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(unit(12f)),
            ) {
                HomeAsset(card.avatar, Modifier.size(unit(50f)).clip(RoundedCornerShape(unit(24f))), crop = true)
                Column(verticalArrangement = Arrangement.spacedBy(unit(3f))) {
                    Text(card.name, color = nameInk, fontSize = unit(16f).value.sp, fontWeight = FontWeight.Bold, lineHeight = unit(22f).value.sp)
                    Text(card.title, color = packInk, fontSize = unit(14f).value.sp, lineHeight = unit(20f).value.sp)
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(unit(40f))
                    .clip(RoundedCornerShape(unit(20f)))
                    .background(paper)
                    .border(unit(2f), buttonLine, RoundedCornerShape(unit(20f)))
                    .clickable(onClick = onAccept),
                horizontalArrangement = Arrangement.spacedBy(unit(7f), Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HomeAsset(HomeArt.joystick, Modifier.size(unit(32f)))
                Text(HomeRules.CTA_PREVIEW, color = nameInk, fontSize = unit(16f).value.sp, fontWeight = FontWeight.Bold, lineHeight = unit(22f).value.sp)
            }
        }
        Row(
            Modifier
                .align(Alignment.TopStart)
                .offset(x = unit(8f))
                .height(unit(20f))
                .clip(RoundedCornerShape(bottomStart = unit(16f), bottomEnd = unit(16f)))
                .background(badge)
                .padding(horizontal = unit(12f)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(unit(6f)),
        ) {
            Box(Modifier.size(unit(6f)).clip(CircleShape).background(paper))
            Text("邀请挑战", color = paper, fontSize = unit(12f).value.sp, fontWeight = FontWeight.Bold, lineHeight = unit(16f).value.sp)
        }
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(unit(4f)).background(inviteTrack)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(card.fill.coerceIn(0f, 1f)).background(badge))
        }
    }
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
private fun TalkCardView(card: TalkCard, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(end = 16.dp).clip(RoundedCornerShape(22.dp)).background(paper).clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HomeAsset(card.image, Modifier.size(40.dp))
        Column {
            Text(card.title, color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(card.whenLabel, color = muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun CrystalMark(percent: Int, state: String?, image: String, box: Dp) {
    val context = LocalContext.current
    val bitmap = remember(image) { decodeAsset(context, image) }
    val colorHex = HomeRules.crystalArcColor(state, percent)
    val clamped = percent.coerceIn(0, 100)
    Box(Modifier.size(box).clip(RoundedCornerShape(box * 14f / 48f))) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.16f
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            val progress = colorHex?.let { Color(android.graphics.Color.parseColor(it)) }
            if (clamped <= 0 || progress == null) {
                drawArc(ringTrack, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
            } else if (clamped >= 100) {
                drawArc(progress, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
            } else {
                drawArc(ringTrack, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
                drawArc(progress, -90f, clamped / 100f * 360f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
            if (bitmap != null && bitmap.width > 0 && bitmap.height > 0) {
                // The Bridge PNG bakes a ring around the gem. Crop to the gem
                // so the drawn progress arc is the only ring.
                val srcLeft = (bitmap.width * 0.37f).toInt()
                val srcTop = (bitmap.height * 0.28f).toInt()
                val srcWidth = (bitmap.width * 0.26f).toInt().coerceAtLeast(1)
                val srcHeight = (bitmap.height * 0.44f).toInt().coerceAtLeast(1)
                val hole = (size.minDimension - stroke * 2.6f).coerceAtLeast(1f)
                val dstH = hole * 0.78f
                val dstW = dstH * srcWidth / srcHeight.toFloat()
                drawImage(
                    bitmap,
                    srcOffset = IntOffset(srcLeft, srcTop),
                    srcSize = IntSize(srcWidth, srcHeight),
                    dstOffset = IntOffset(((size.width - dstW) / 2f).toInt(), ((size.height - dstH) / 2f).toInt()),
                    dstSize = IntSize(dstW.toInt().coerceAtLeast(1), dstH.toInt().coerceAtLeast(1)),
                )
            }
        }
    }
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
private fun Sidebar(userLabel: String, onClose: () -> Unit, onEntry: (String) -> Unit) {
    Row(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .width(300.dp)
                .fillMaxHeight()
                .shadow(8.dp)
                .background(paper)
                .statusBarsPadding()
                .padding(start = 20.dp, end = 16.dp, top = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HomeAsset(HomeArt.wordmark, Modifier.width(126.dp).height(32.dp))
            SidebarRow("邀请好友", "把 Qlutch 推荐给同学或同事") { onEntry("邀请好友只留入口，分享链路不在本包"); onClose() }
            SidebarRow("设置", null) { onEntry("设置入口已留，设置页不在本包"); onClose() }
            Text("历史", color = ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            SidebarRow("错题复习", "逐步讲解") { onEntry("错题复习入口已留"); onClose() }
            SidebarRow("最近对话", "对话") { onEntry("最近对话入口已留"); onClose() }
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.clip(RoundedCornerShape(25.dp)).background(paper).padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HomeAsset(HomeArt.sidebarAvatar, Modifier.size(48.dp).clip(CircleShape), crop = true)
                Text(userLabel, color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Box(Modifier.weight(1f).fillMaxHeight().background(Color(0x660F172A)).clickable(onClick = onClose))
    }
}

@Composable
private fun SidebarRow(title: String, subtitle: String?, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp)) {
        Text(title, color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        if (subtitle != null) Text(subtitle, color = muted, fontSize = 12.sp)
    }
}
