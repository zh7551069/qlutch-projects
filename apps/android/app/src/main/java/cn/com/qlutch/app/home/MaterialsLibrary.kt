package cn.com.qlutch.app.home

import androidx.compose.foundation.verticalScroll

import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.FontWeight
import cn.com.qlutch.app.ui.PackActionMenu
import cn.com.qlutch.app.ui.PackMenuAction
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.window.Popup
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.ApiConfig
import cn.com.qlutch.app.chat.AiChatActivity
import cn.com.qlutch.app.shell.ShareFlowCenter
import cn.com.qlutch.app.shell.SharePackRequest
import cn.com.qlutch.app.ui.PublicConfirmDialog
import cn.com.qlutch.app.ui.TopToastCenter
import cn.com.qlutch.app.ui.TopToastKind
import dev.qlutch.contract.KnowledgeMaterialItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI

internal data class LibraryCard(val id: String, val title: String, val starred: Boolean)
internal data class LibraryDeck(val id: String, val title: String, val parent: String)
internal data class LibraryLesson(val id: String, val title: String, val nodeId: String)
internal data class LibraryCardDetail(val id: String, val type: String, val stem: String, val options: List<Pair<String, String>>, val correct: List<String>)

internal object MaterialsLibraryRemote {
    /** 带登录会话：bearer 换成当前有效 access token；401 AUTH_EXPIRED 时用 refresh_token 刷新并重试一次（口径同 wireRequest）。 */
    fun request(method: String, path: String, token: String, body: String? = null): Pair<Int, String> {
        val effective = cn.com.qlutch.app.AuthSession.bearerFor(token)
        val first = once(method, path, effective, body)
        if (!(first.first == 401 && cn.com.qlutch.app.parseApiProblem(first.first, first.second).code == "AUTH_EXPIRED")) return first
        val fresh = cn.com.qlutch.app.AuthSession.refresh(effective)
        if (fresh == null) {
            // 刷新被服务端拒绝（会话已清）→ 交回原 401 走登录失效；仅传输失败（会话仍在）→ 当作网络异常。
            return if (cn.com.qlutch.app.AuthSession.hasSession()) (0 to "") else first
        }
        return once(method, path, fresh, body)
    }

    private fun once(method: String, path: String, token: String, body: String?): Pair<Int, String> {
        val connection = URI(ApiConfig.BASE_URL.trimEnd('/') + path).toURL().openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = method
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.connectTimeout = 12000
            connection.readTimeout = 20000
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            val stream = if (code >= 400) connection.errorStream else connection.inputStream
            code to (stream?.bufferedReader()?.use { it.readText() }.orEmpty())
        } catch (_: Exception) {
            0 to ""
        } finally {
            connection.disconnect()
        }
    }
    fun ok(code: Int) = code in 200..299
}


internal class NoteFooterBridge {
    var recordState by mutableStateOf("idle")
    var recordSeconds by androidx.compose.runtime.mutableIntStateOf(0)
    var onMic: () -> Unit = {}
    var onStudy: () -> Unit = {}
    var onPolish: () -> Unit = {}
    var onPause: () -> Unit = {}
    var onResume: () -> Unit = {}
    var onDiscard: () -> Unit = {}
    var onGenerate: () -> Unit = {}

    fun clearActions() {
        onMic = {}
        onStudy = {}
        onPolish = {}
        onPause = {}
        onResume = {}
        onDiscard = {}
        onGenerate = {}
    }
}

@Composable
internal fun MaterialsLibraryPane(
    scale: Float,
    accessToken: String,
    packId: String,
    packTitle: String,
    notes: List<KnowledgeMaterialItem>,
    imports: List<KnowledgeMaterialItem>,
    cards: List<Pair<String, String>>,
    onOpenPack: (String) -> Unit = {},
    onOpenCourse: (String) -> Unit = {},
    onStudy: () -> Unit = {},
    onCardsListOpen: (Boolean) -> Unit = {},
    onNoteDetailOpen: (Boolean) -> Unit = {},
    noteFooter: NoteFooterBridge? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var starred by remember { mutableStateOf<List<LibraryCard>>(emptyList()) }
    var subdecks by remember { mutableStateOf<List<LibraryDeck>>(emptyList()) }
    var lessons by remember { mutableStateOf<List<LibraryLesson>>(emptyList()) }
    var loadFailed by remember { mutableStateOf(false) }
    var menuCard by remember { mutableStateOf<LibraryCard?>(null) }
    var menuDeck by remember { mutableStateOf<LibraryDeck?>(null) }
    var deckEdit by remember { mutableStateOf<LibraryDeck?>(null) }
    var deckEditName by remember { mutableStateOf("") }
    var deckMove by remember { mutableStateOf<LibraryDeck?>(null) }
    var screen by remember { mutableStateOf("home") }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var edit by remember { mutableStateOf<LibraryCardDetail?>(null) }
    var editStem by remember { mutableStateOf("") }
    var editOptions by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var editCorrect by remember { mutableStateOf<List<String>>(emptyList()) }
    var editMode by remember { mutableStateOf("text") }
    var note by remember { mutableStateOf<KnowledgeMaterialItem?>(null) }
    var noteText by remember { mutableStateOf("") }
    var confirmDeleteNote by remember { mutableStateOf(false) }
    var noteMenu by remember { mutableStateOf(false) }
    var confirmExitEdit by remember { mutableStateOf(false) }
    var decks by remember { mutableStateOf<List<LibraryDeck>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var magic by remember { mutableStateOf(false) }
    var importStart by remember { mutableStateOf("import") }
    var importOpen by remember { mutableStateOf(false) }
    var subdeckReturn by remember { mutableStateOf(false) }
    var paste by remember { mutableStateOf(false) }
    var pasteText by remember { mutableStateOf("") }
    var subdeckName by remember { mutableStateOf("") }
    var subdeckColour by remember { mutableStateOf(0) }
    var extraNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var parentId by remember { mutableStateOf(packId) }
    var parentTitle by remember { mutableStateOf(packTitle) }
    var deckPickFailed by remember { mutableStateOf(false) }
    var micAsk by remember { mutableStateOf(false) }
    var micDenied by remember { mutableStateOf(false) }
    val footerBridge = noteFooter ?: remember { NoteFooterBridge() }
    var recordState by footerBridge::recordState
    var recordSeconds by footerBridge::recordSeconds
    LaunchedEffect(recordState) {
        while (recordState == "recording") {
            kotlinx.coroutines.delay(1000)
            if (recordState == "recording") recordSeconds += 1
        }
    }
    val micPermission = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { granted ->
        context.getSharedPreferences("qlutch_note_mic", 0).edit().putBoolean("asked", true).apply()
        if (granted && NoteRecorder.start(context)) { recordSeconds = 0; recordState = "recording" }
    }

    var practiceCardTotal by remember { mutableStateOf(0) }
    var liveCards by remember(packId) { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var liveNotes by remember(packId) { mutableStateOf<List<KnowledgeMaterialItem>>(emptyList()) }
    var liveImports by remember(packId) { mutableStateOf<List<KnowledgeMaterialItem>>(emptyList()) }
    var firstLoadPending by remember(packId) { mutableStateOf(true) }
    fun reload() {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                listOf(
                    MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/$packId/starred-cards", accessToken),
                    MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/$packId/subdecks", accessToken),
                    MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/$packId/step-courses", accessToken),
                    MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/$packId/practice-cards", accessToken),
                    MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/$packId/materials", accessToken),
                )
            }
            if (result.any { !MaterialsLibraryRemote.ok(it.first) }) {
                loadFailed = true
                firstLoadPending = false
                return@launch
            }
            loadFailed = false
            starred = parseCards(result[0].second)
            subdecks = parseDecks(result[1].second)
            lessons = parseLessons(result[2].second)
            val paged = withContext(Dispatchers.IO) { loadRemainingPracticeCards(packId, accessToken, result[3].second) }
            liveCards = paged.first
            practiceCardTotal = parsePracticeCardTotal(result[3].second)
            if (paged.second) loadFailed = true
            val materials = parseMaterials(result[4].second)
            liveNotes = materials.filter { it.source == "paste_note" }
            liveImports = materials.filter { it.source != "paste_note" }
            firstLoadPending = false
        }
    }
    LaunchedEffect(packId) { reload() }
    androidx.lifecycle.compose.LifecycleResumeEffect(packId) {
        reload()
        onPauseOrDispose { }
    }

    val cardItems = liveCards.reversed().map { LibraryCard(it.first, it.second.ifBlank { "未命名" }, starred.any { s -> s.id == it.first }) }
    val empty = cardItems.isEmpty() && liveNotes.isEmpty() && liveImports.isEmpty() && lessons.isEmpty() && subdecks.isEmpty() && starred.isEmpty()


    var answers by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var noteBodies by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var deckQuery by remember { mutableStateOf("") }
    var pageScreen by remember { mutableStateOf("home") }
    LaunchedEffect(screen) { if (screen == "home" || screen == "cards" || screen == "note") pageScreen = screen }
    LaunchedEffect(pageScreen) { onCardsListOpen(pageScreen == "cards") }
    DisposableEffect(Unit) {
        onDispose {
            onCardsListOpen(false)
            onNoteDetailOpen(false)
            footerBridge.clearActions()
        }
    }

    fun openCardMenuAction(card: LibraryCard, index: Int) {
        when (index) {
            0 -> scope.launch {
                val method = if (card.starred) "DELETE" else "PUT"
                val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request(method, "/v1/knowledge/packs/$packId/practice-cards/" + card.id + "/star", accessToken) }
                menuCard = null
                if (MaterialsLibraryRemote.ok(res.first)) reload()
            }
            1 -> {
                menuCard = null
                scope.launch {
                    val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/$packId/practice-cards/" + card.id, accessToken) }
                    if (!MaterialsLibraryRemote.ok(res.first)) return@launch
                    val detail = parseDetail(res.second)
                    edit = detail
                    editStem = detail.stem
                    editOptions = detail.options
                    editCorrect = detail.correct
                    editMode = "text"
                    screen = "edit"
                }
            }
            2 -> { menuCard = null; ShareFlowCenter.openPackShare(SharePackRequest(packTitle, "", packId, materialsClose = true)) }
            3 -> {
                selected = setOf(card.id)
                menuCard = null
                screen = "move"
                scope.launch {
                    val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("GET", "/v1/knowledge/deck-targets", accessToken) }
                    decks = if (MaterialsLibraryRemote.ok(res.first)) parseDecks(res.second) else emptyList()
                }
            }
            4 -> { selected = setOf(card.id); menuCard = null; screen = "delete" }
        }
    }
    LaunchedEffect(cardItems.map { it.id }, starred.map { it.id }) {
        val ids = (cardItems.map { it.id } + starred.map { it.id }).distinct()
        if (ids.isEmpty()) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            ids.mapNotNull { id ->
                val res = MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/$packId/practice-cards/$id", accessToken)
                if (!MaterialsLibraryRemote.ok(res.first)) null else {
                    val detail = parseDetail(res.second)
                    val answer = detail.options.filter { it.first in detail.correct }.joinToString(" / ") { it.second }
                    id to answer
                }
            }.toMap()
        }
        answers = loaded
    }
    LaunchedEffect(liveNotes.map { it.material_id }) {
        if (liveNotes.isEmpty()) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            liveNotes.mapNotNull { item ->
                val res = MaterialsLibraryRemote.request("GET", "/v1/knowledge/materials/" + item.material_id + "/text", accessToken)
                if (!MaterialsLibraryRemote.ok(res.first)) null else item.material_id to JSONObject(res.second).optString("text")
            }.toMap()
        }
        noteBodies = loaded
    }


    fun bindFooterActions() {
        footerBridge.onMic = {
            val granted = androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (granted) {
                if (NoteRecorder.start(context)) { recordSeconds = 0; recordState = "recording" }
            } else {
                val asked = context.getSharedPreferences("qlutch_note_mic", 0).getBoolean("asked", false)
                micDenied = asked
                micAsk = true
            }
        }
        footerBridge.onStudy = { onOpenCourse("") }
        footerBridge.onPolish = {
            val id = note?.material_id
            if (id != null) {
                scope.launch {
                    val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("POST", "/v1/knowledge/materials/$id/polish", accessToken, "{}") }
                    if (MaterialsLibraryRemote.ok(res.first)) noteText = JSONObject(res.second).optString("text", noteText)
                    else TopToastCenter.show("AI润色失败，请重试", TopToastKind.Error)
                }
            }
        }
        footerBridge.onResume = {
            NoteRecorder.resume()
            recordState = "recording"
        }
        footerBridge.onDiscard = {
            NoteRecorder.discard()
            recordSeconds = 0
            recordState = "idle"
        }
        footerBridge.onPause = {
            NoteRecorder.pause()
            recordState = "paused"
        }
        footerBridge.onGenerate = {
            val noteId = note?.material_id
            if (noteId != null) {
                NoteRecorder.stop()
                val file = NoteRecorder.file
                if (file != null) {
                    scope.launch {
                        val summary = withContext(Dispatchers.IO) {
                            val recId = uploadRecording(accessToken, packId, file) ?: return@withContext null
                            val body = JSONObject().put("recording_material_id", recId).toString()
                            val res = MaterialsLibraryRemote.request("POST", "/v1/knowledge/materials/" + noteId + "/recording-summaries", accessToken, body)
                            if (MaterialsLibraryRemote.ok(res.first)) JSONObject(res.second).optString("text") else null
                        }
                        if (summary.isNullOrBlank()) TopToastCenter.show("生成笔记失败，请重试", TopToastKind.Error)
                        else {
                            noteText = summary
                            recordState = "idle"
                            NoteRecorder.discard()
                        }
                    }
                }
            }
        }
    }
    SideEffect { bindFooterActions() }

    Column(
        Modifier.fillMaxWidth().padding(start = bridgeDp(16f, scale), end = bridgeDp(16f, scale), top = bridgeDp(16f, scale), bottom = if (pageScreen == "note") bridgeDp(12f, scale) else bridgeDp(128f, scale)),
        verticalArrangement = Arrangement.spacedBy(bridgeDp(12f, scale)),
    ) {
        if (firstLoadPending) {
            MaterialsLibrarySkeleton(scale)
        } else if (loadFailed) Text("加载失败", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF0F172A)), fontSize = bridgeSp(14f, scale))
        if (!firstLoadPending && (screen == "delete" || screen == "move")) {
            cardItems.forEach { card ->
                val on = card.id in selected
                BridgeCardFace(card.title, answers[card.id], scale, selected = on, onToggle = {
                    selected = if (on) selected - card.id else selected + card.id
                })
            }
        } else if (!firstLoadPending) when (pageScreen) {
            "cards" -> {
                Row(Modifier.fillMaxWidth().statusBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
                    BridgeCircleButton(scale, "back", 46f, elevated = false) { screen = "home" }
                    Spacer(Modifier.width(bridgeDp(8f, scale)))
                    Text("题卡", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF081024)), fontSize = bridgeSp(25f, scale), fontWeight = FontWeight.Bold)
                }
                Row(
                    Modifier.fillMaxWidth().height(bridgeDp(50f, scale)).bridgeCard(scale, 25f).padding(horizontal = bridgeDp(16f, scale)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BridgeImage("search", Modifier.size(bridgeDp(22f, scale)))
                    Spacer(Modifier.width(bridgeDp(10f, scale)))
                    BasicTextField(
                        query,
                        { query = it },
                        modifier = Modifier.weight(1f),
                        textStyle = androidx.compose.ui.text.TextStyle(color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF101628)), fontSize = bridgeSp(16f, scale)),
                        decorationBox = { inner ->
                            if (query.isBlank()) Text("搜索题卡…", color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF69778B)), fontSize = bridgeSp(16f, scale))
                            inner()
                        },
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("题卡 (" + (if (practiceCardTotal > 0) practiceCardTotal else cardItems.size) + ")", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF101628)), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.Bold)
                    BridgeImage("sort", Modifier.size(bridgeDp(18f, scale)))
                }
                cardItems.filter { query.isBlank() || it.title.contains(query) }.forEach { card ->
                    BridgeCardFace(
                        card.title,
                        answers[card.id],
                        scale,
                        onMore = { menuCard = card },
                        menuExpanded = menuCard?.id == card.id,
                        onDismissMenu = { menuCard = null },
                        menuContent = {
                            BridgeMenu(
                                scale,
                                listOf(
                                    (if (card.starred) "取消收藏" else "收藏") to (if (card.starred) "card-star-filled" else "card-star-outline"),
                                    "编辑" to "card-edit",
                                    "分享" to "card-share",
                                    "移动" to "card-move",
                                    "删除" to "card-delete",
                                ),
                            ) { index -> openCardMenuAction(card, index) }
                        },
                    )
                }
            }
            "note" -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    BridgeCircleButton(scale, "back", 42f, elevated = false) { screen = "home"; note = null; onNoteDetailOpen(false) }
                    Row(horizontalArrangement = Arrangement.spacedBy(bridgeDp(10f, scale))) {
                        BridgeCircleButton(scale, "share-arrow", 42f) { ShareFlowCenter.openPackShare(SharePackRequest(packTitle, "", packId, materialsClose = true)) }
                        Box {
                            BridgeCircleButton(scale, "more", 42f, elevated = false) { noteMenu = true }
                            if (noteMenu) {
                                val density = LocalDensity.current
                                val gapY = with(density) { bridgeDp(8f, scale).roundToPx() }
                                Popup(
                                    popupPositionProvider = remember(gapY) { cn.com.qlutch.app.ui.PackMenuPositionProvider(gapX = 0, gapY = gapY) },
                                    onDismissRequest = { noteMenu = false },
                                    properties = androidx.compose.ui.window.PopupProperties(focusable = true),
                                ) {
                                    BridgeMenu(scale, listOf("删除" to "trash")) {
                                        noteMenu = false
                                        confirmDeleteNote = true
                                    }
                                }
                            }
                        }
                    }
                }
                Text(note?.filename?.takeIf { it.isNotBlank() } ?: packTitle, color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF040A1B)), fontSize = bridgeSp(25f, scale), fontWeight = FontWeight.Bold)
                Text(noteText, color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF060A16)), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.Medium)
            }
            else -> {
                if (loadFailed && empty) {
                    Text("加载失败")
                } else if (!empty) {
                    BridgeShareCard(scale) { ShareFlowCenter.openPackShare(SharePackRequest(packTitle, "", packId, materialsClose = true)) }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(bridgeDp(8f, scale))) {
                        BridgeShortcut("添加导入", "ill-import", scale, 161f, 126f) { importStart = "import"; importOpen = true }
                        BridgeShortcut("添加笔记", "ill-notes", scale, 161f, 126f) { importStart = "notes"; importOpen = true }
                        BridgeShortcut("添加课程", "ill-lesson", scale, 161f, 126f) {
                            context.startActivity(AiChatActivity.intent(context).putExtra(AiChatActivity.EXTRA_PACK_ID, packId).putExtra(AiChatActivity.EXTRA_SELECT_STEP, true).putExtra(AiChatActivity.EXTRA_SHOW_REGEN, lessons.isNotEmpty()).putExtra(AiChatActivity.EXTRA_COURSE_ID, lessons.firstOrNull()?.id.orEmpty()))
                        }
                        BridgeShortcut("添加子卡组", null, scale, 161f, 126f) { screen = "subdeck" }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(bridgeDp(17f, scale))) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(bridgeDp(14f, scale))) {
                            BridgeShortcut("添加导入", "ill-import-empty", scale, 173f, 138f) { importStart = "import"; importOpen = true }
                            BridgeShortcut("添加 PDF", "ill-pdf", scale, 173f, 138f) { importStart = "pdf"; importOpen = true }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(bridgeDp(14f, scale))) {
                            BridgeShortcut("添加笔记", "ill-notes-empty", scale, 173f, 138f) { importStart = "notes"; importOpen = true }
                            BridgeShortcut("添加课程", "ill-lesson", scale, 173f, 138f) {
                                context.startActivity(AiChatActivity.intent(context).putExtra(AiChatActivity.EXTRA_PACK_ID, packId).putExtra(AiChatActivity.EXTRA_SELECT_STEP, true).putExtra(AiChatActivity.EXTRA_SHOW_REGEN, false))
                            }
                        }
                    }
                }
                if (!empty) {
                    if (subdecks.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            BridgeSectionTitle("子卡组 (" + subdecks.size + ")", scale)
                            Box(Modifier.size(bridgeDp(18f, scale)).clickable { screen = "subdeck" }, contentAlignment = Alignment.Center) {
                                BridgeImage("plus", Modifier.size(bridgeDp(18f, scale)))
                            }
                        }
                        subdecks.forEach { deck ->
                            Row(
                                Modifier.fillMaxWidth().height(bridgeDp(55f, scale)).bridgeCard(scale, 22f).padding(horizontal = bridgeDp(14f, scale)),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BridgeImage("subdeck-cap", Modifier.width(bridgeDp(20f, scale)).height(bridgeDp(28f, scale)))
                                Spacer(Modifier.width(bridgeDp(12f, scale)))
                                Text(deck.title, modifier = Modifier.weight(1f).clickable { onOpenPack(deck.id) }, color = cn.com.qlutch.app.ui.qlutchInk(BridgeInk), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.Bold)
                                Box(Modifier.size(bridgeDp(24f, scale)).clickable { menuDeck = deck }, contentAlignment = Alignment.Center) {
                                    BridgeImage("more", Modifier.size(bridgeDp(18f, scale)))
                                }
                            }
                        }
                    }
                    if (starred.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BridgeTitleFilledStar(scale)
                            Spacer(Modifier.width(bridgeDp(6f, scale)))
                            BridgeSectionTitle("收藏题卡 (" + starred.size + ")", scale)
                        }
                        starred.forEach { card -> BridgeCardFace(
                        card.title,
                        answers[card.id],
                        scale,
                        onMore = { menuCard = card },
                        menuExpanded = menuCard?.id == card.id,
                        onDismissMenu = { menuCard = null },
                        menuContent = {
                            BridgeMenu(
                                scale,
                                listOf(
                                    (if (card.starred) "取消收藏" else "收藏") to (if (card.starred) "card-star-filled" else "card-star-outline"),
                                    "编辑" to "card-edit",
                                    "分享" to "card-share",
                                    "移动" to "card-move",
                                    "删除" to "card-delete",
                                ),
                            ) { index -> openCardMenuAction(card, index) }
                        },
                    ) }
                        Row(
                            Modifier.fillMaxWidth().height(bridgeDp(50f, scale)).bridgeCard(scale, 25f).clickable { onStudy() },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BridgeImage("gamepad", Modifier.size(bridgeDp(26f, scale)))
                            Spacer(Modifier.width(bridgeDp(8f, scale)))
                            Text("学习收藏题卡", color = cn.com.qlutch.app.ui.qlutchInk(BridgeInk), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.Bold)
                        }
                    }
                    if (cardItems.isNotEmpty()) {
                        BridgeSectionTitle("题卡 (" + (if (practiceCardTotal > 0) practiceCardTotal else cardItems.size) + ")", scale)
                        cardItems.take(3).forEach { card -> BridgeCardFace(
                        card.title,
                        answers[card.id],
                        scale,
                        onMore = { menuCard = card },
                        menuExpanded = menuCard?.id == card.id,
                        onDismissMenu = { menuCard = null },
                        menuContent = {
                            BridgeMenu(
                                scale,
                                listOf(
                                    (if (card.starred) "取消收藏" else "收藏") to (if (card.starred) "card-star-filled" else "card-star-outline"),
                                    "编辑" to "card-edit",
                                    "分享" to "card-share",
                                    "移动" to "card-move",
                                    "删除" to "card-delete",
                                ),
                            ) { index -> openCardMenuAction(card, index) }
                        },
                    ) }
                        if (cardItems.size > 3) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Row(
                                    Modifier.height(bridgeDp(40f, scale)).bridgeCard(scale, 20f).clickable { screen = "cards" }.padding(horizontal = bridgeDp(22f, scale)),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("查看全部", color = cn.com.qlutch.app.ui.qlutchInk(BridgeInk), fontSize = bridgeSp(14f, scale), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    if (liveNotes.isNotEmpty()) {
                        BridgeSectionTitle("笔记 (" + liveNotes.size + ")", scale)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(bridgeDp(8f, scale))) {
                            liveNotes.forEach { item ->
                                Column(
                                    Modifier.width(bridgeDp(234f, scale)).height(bridgeDp(168f, scale)).bridgeCard(scale, 22f).clickable {
                                        note = item
                                        screen = "note"
                                        bindFooterActions()
                                        onNoteDetailOpen(true)
                                        scope.launch {
                                            val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("GET", "/v1/knowledge/materials/" + item.material_id + "/text", accessToken) }
                                            if (MaterialsLibraryRemote.ok(res.first)) noteText = JSONObject(res.second).optString("text")
                                            else { noteText = ""; TopToastCenter.show("加载失败", TopToastKind.Error) }
                                        }
                                    }.padding(bridgeDp(13f, scale)),
                                ) {
                                    Text(item.filename?.takeIf { it.isNotBlank() } ?: "未命名", color = cn.com.qlutch.app.ui.qlutchInk(BridgeInk), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.Bold, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(bridgeDp(8f, scale)))
                                    Text(noteBodies[item.material_id].orEmpty(), color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF4F6077)), fontSize = bridgeSp(12f, scale), maxLines = 4, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    if (liveImports.isNotEmpty()) {
                        BridgeSectionTitle("导入 (" + liveImports.size + ")", scale)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(bridgeDp(9f, scale))) {
                            liveImports.forEach { item ->
                                Column(
                                    Modifier.width(bridgeDp(233f, scale)).height(bridgeDp(175f, scale)).bridgeCard(scale, 22f).clickable { importStart = "import"; importOpen = true }.padding(bridgeDp(12f, scale)),
                                ) {
                                    ImportThumb(item, accessToken, scale)
                                    Spacer(Modifier.height(bridgeDp(10f, scale)))
                                    Text(item.filename?.takeIf { it.isNotBlank() } ?: item.content_type, color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF1F242E)), fontSize = bridgeSp(16f, scale), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    if (lessons.isNotEmpty()) {
                        BridgeSectionTitle("课程 (" + lessons.size + ")", scale)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(bridgeDp(9f, scale))) {
                            lessons.forEach { lesson ->
                                Column(
                                    Modifier.width(bridgeDp(233f, scale)).height(bridgeDp(206f, scale)).bridgeCard(scale, 22f).clickable { onOpenCourse(lesson.nodeId) }.padding(bridgeDp(12f, scale)),
                                ) {
                                    BridgeImage("lesson-cover", Modifier.fillMaxWidth().height(bridgeDp(118f, scale)).clip(RoundedCornerShape(bridgeDp(16f, scale))))
                                    Spacer(Modifier.height(bridgeDp(10f, scale)))
                                    Text(lesson.title.ifBlank { "未命名" }, color = cn.com.qlutch.app.ui.qlutchInk(BridgeInk), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.Bold, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }


    menuDeck?.let { deck ->
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            PackActionMenu(scale = scale) { action ->
                when (action) {
                    PackMenuAction.Edit -> { deckEdit = deck; deckEditName = deck.title; menuDeck = null }
                    PackMenuAction.Share -> { menuDeck = null; ShareFlowCenter.openPackShare(SharePackRequest(deck.title, "", deck.id, materialsClose = true)) }
                    PackMenuAction.Move -> { deckMove = deck; menuDeck = null }
                    PackMenuAction.Duplicate -> {
                        menuDeck = null
                        scope.launch {
                            val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs/" + deck.id + "/copies", accessToken, "{}") }
                            if (MaterialsLibraryRemote.ok(res.first)) reload() else TopToastCenter.show("复制失败", TopToastKind.Error)
                        }
                    }
                    PackMenuAction.Archive -> {
                        menuDeck = null
                        scope.launch {
                            val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs/" + deck.id + "/archive", accessToken, "{}") }
                            if (MaterialsLibraryRemote.ok(res.first)) reload() else TopToastCenter.show("归档失败", TopToastKind.Error)
                        }
                    }
                }
            }
        }
    }

    val sheetShown = screen == "edit" || screen == "move-target" || screen == "pick-parent" || screen == "subdeck" || importOpen || deckEdit != null || deckMove != null
    if (sheetShown) {
        Dialog(onDismissRequest = {}, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            val sheetTop = when {
                screen == "edit" -> 134f
                screen == "delete" || screen == "move" -> 0f
                importOpen -> 0f
                else -> 40f
            }
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)), contentAlignment = Alignment.BottomCenter) {
                if (importOpen) {
                    // 导入弹框自带遮罩内定位与内容自适应容器，直接挂在遮罩 Box 上，不走下方共享滚动容器。
                    LaunchedEffect(importOpen) {
                        val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("GET", "/v1/knowledge/deck-targets", accessToken) }
                        if (MaterialsLibraryRemote.ok(res.first)) decks = parseDecks(res.second)
                    }
                    MaterialsImportFlow(
                        accessToken = accessToken,
                        packId = packId,
                        packTitle = packTitle,
                        start = importStart,
                        decks = decks,
                        onNewSubdeck = { importOpen = false; subdeckReturn = true; screen = "subdeck" },
                        onClose = { importOpen = false; ImportDraft.sources = emptyList(); ImportDraft.resumeSave = false; ImportDraft.targetId = ""; ImportDraft.targetTitle = "" },
                        onSubmitted = { importOpen = false; reload() },
                    )
                } else Column(
                    Modifier.fillMaxSize().padding(top = bridgeDp(sheetTop, scale)).then(if (screen == "delete" || screen == "move") Modifier else Modifier.clip(RoundedCornerShape(topStart = bridgeDp(28f, scale), topEnd = bridgeDp(28f, scale))).background(if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color.White)).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(bridgeDp(12f, scale)),
                ) {
            if (screen == "edit") {
                val current = edit
                val dirty = current != null && (editStem != current.stem || editOptions != current.options || editCorrect != current.correct) && editStem.isNotBlank() && editOptions.all { it.second.isNotBlank() }
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = bridgeDp(28f, scale), topEnd = bridgeDp(28f, scale))).background(if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color.White).padding(bridgeDp(16f, scale)),
                    verticalArrangement = Arrangement.spacedBy(bridgeDp(14f, scale)),
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        BridgeCircleButton(scale, "back", 46f, elevated = false) {
                            val changed = current != null && (editStem != current.stem || editOptions != current.options || editCorrect != current.correct)
                            if (changed) confirmExitEdit = true else screen = "home"
                        }
                        Text("编辑题卡", modifier = Modifier.weight(1f), color = cn.com.qlutch.app.ui.qlutchInk(Color.Black), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        Box(
                            Modifier.size(bridgeDp(40f, scale)).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface()).clickable(enabled = dirty) {
                                val saved = edit ?: return@clickable
                                scope.launch {
                                    val payload = JSONObject().put("card_type", saved.type).put("stem", editStem)
                                        .put("options", JSONArray().also { arr -> editOptions.forEach { arr.put(JSONObject().put("option_id", it.first).put("text", it.second)) } })
                                        .put("correct_option_ids", JSONArray(editCorrect))
                                    val res = withContext(Dispatchers.IO) {
                                        MaterialsLibraryRemote.request("PUT", "/v1/knowledge/packs/$packId/practice-cards/" + saved.id, accessToken, payload.toString())
                                    }
                                    if (MaterialsLibraryRemote.ok(res.first)) {
                                        screen = "home"
                                        reload()
                                        answers = emptyMap()
                                        val ids = (cardItems.map { it.id } + starred.map { it.id }).distinct()
                                        if (ids.isNotEmpty()) {
                                            val loaded = withContext(Dispatchers.IO) {
                                                ids.mapNotNull { id ->
                                                    val detailRes = MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/$packId/practice-cards/$id", accessToken)
                                                    if (!MaterialsLibraryRemote.ok(detailRes.first)) null else {
                                                        val detail = parseDetail(detailRes.second)
                                                        val answer = detail.options.filter { it.first in detail.correct }.joinToString(" / ") { it.second }
                                                        id to answer
                                                    }
                                                }.toMap()
                                            }
                                            answers = loaded
                                        }
                                    }
                                }
                            },
                            contentAlignment = Alignment.Center,
                        ) {
                            BridgeImage("check", Modifier.size(bridgeDp(18f, scale)).alpha(if (dirty) 1f else 0.35f))
                        }
                    }
                    if (current?.type == "single_choice") {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = bridgeDp(20f, scale)).height(bridgeDp(50f, scale)).clip(RoundedCornerShape(bridgeDp(25f, scale))).background(cn.com.qlutch.app.ui.qlutchSurface(Color(0xFFF1F4F9))).padding(bridgeDp(5f, scale)),
                        ) {
                            listOf("text" to "文本题", "choice" to "选择题").forEach { (mode, label) ->
                                val on = editMode == mode
                                Box(
                                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(bridgeDp(20f, scale))).background(if (on) cn.com.qlutch.app.ui.qlutchSurface(Color.White) else Color.Transparent).clickable { editMode = mode },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(label, color = if (on) cn.com.qlutch.app.ui.qlutchInk(Color(0xFF161E2E)) else Color(0xFF738094), fontSize = bridgeSp(14f, scale), fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                                }
                            }
                        }
                    }
                    Text("正面", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF0F2034)), fontSize = bridgeSp(13f, scale), fontWeight = FontWeight.SemiBold)
                    BasicTextField(editStem, { editStem = it }, textStyle = androidx.compose.ui.text.TextStyle(color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF080C16)), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.Medium), modifier = Modifier.fillMaxWidth().padding(vertical = bridgeDp(8f, scale)))
                    Box(Modifier.fillMaxWidth().height(bridgeDp(1f, scale)).background(cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE8EBEF))))
                    Text("背面", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF0F2034)), fontSize = bridgeSp(13f, scale), fontWeight = FontWeight.SemiBold)
                    if (current?.type == "single_choice" && editMode == "text") {
                        val correctId = editCorrect.firstOrNull()
                        val back = editOptions.firstOrNull { it.first == correctId }?.second ?: ""
                        BasicTextField(back, { value ->
                            editOptions = editOptions.map { if (it.first == correctId) it.first to value else it }
                        }, textStyle = androidx.compose.ui.text.TextStyle(color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF080C16)), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.Medium), modifier = Modifier.fillMaxWidth().padding(vertical = bridgeDp(8f, scale)))
                    } else if (current?.type == "true_false") {
                        Row(
                            Modifier.fillMaxWidth().height(bridgeDp(48f, scale)).clip(RoundedCornerShape(bridgeDp(12f, scale))).border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE0E5F0)), RoundedCornerShape(bridgeDp(12f, scale))).padding(bridgeDp(2f, scale)),
                        ) {
                            editOptions.forEach { option ->
                                val on = option.first in editCorrect
                                Box(
                                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(bridgeDp(10f, scale))).background(if (on) Color(0xFFDBE8FC) else Color.Transparent).clickable { editCorrect = listOf(option.first) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(option.second, color = if (on) Color(0xFF2959D6) else cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF59667A)), fontSize = bridgeSp(16f, scale), fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium)
                                }
                            }
                        }
                    } else if (current?.type == "multiple_choice") {
                        val apply = editOptions.filter { it.first in editCorrect }
                        val deny = editOptions.filter { it.first !in editCorrect }
                        Box(Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(bridgeDp(16f, scale))).background(cn.com.qlutch.app.ui.qlutchSurface(Color(0xFFEDF0F7))).padding(horizontal = bridgeDp(16f, scale), vertical = bridgeDp(6f, scale))) {
                            Text("适用 (" + apply.size + ")", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF1A2133)), fontSize = bridgeSp(14f, scale), fontWeight = FontWeight.SemiBold)
                        }
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bridgeDp(18f, scale))).border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE5EBF2)), RoundedCornerShape(bridgeDp(18f, scale)))) {
                            apply.forEach { option ->
                                Row(Modifier.fillMaxWidth().padding(horizontal = bridgeDp(14f, scale), vertical = bridgeDp(12f, scale)), verticalAlignment = Alignment.CenterVertically) {
                                    BasicTextField(option.second, { value -> editOptions = editOptions.map { if (it.first == option.first) it.first to value else it } }, modifier = Modifier.weight(1f), textStyle = androidx.compose.ui.text.TextStyle(color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF292E3D)), fontSize = bridgeSp(15f, scale)))
                                    BridgeImage("minus", Modifier.size(bridgeDp(22f, scale)).clickable(enabled = editOptions.size > 2) {
                                        editOptions = editOptions.filter { it.first != option.first }
                                        editCorrect = editCorrect.filter { it != option.first }
                                    })
                                }
                            }
                        }
                        val canAdd = editStem.isNotBlank() && editOptions.all { it.second.isNotBlank() }
                        Box(
                            Modifier.fillMaxWidth().height(bridgeDp(50f, scale)).clip(RoundedCornerShape(bridgeDp(25f, scale))).background(if (canAdd) cn.com.qlutch.app.ui.qlutchSurface() else cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE5EBF2))).border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE0E5F0)), RoundedCornerShape(bridgeDp(25f, scale))).clickable(enabled = canAdd) {
                                editOptions = editOptions + (("opt_" + (editOptions.size + 1)) to "")
                            },
                            contentAlignment = Alignment.Center,
                        ) { Text("添加选项", color = if (canAdd) cn.com.qlutch.app.ui.qlutchInk(Color(0xFF141A29)) else Color(0xFF738094), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.SemiBold) }
                        Box(Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(bridgeDp(16f, scale))).background(cn.com.qlutch.app.ui.qlutchSurface(Color(0xFFEDF0F7))).padding(horizontal = bridgeDp(16f, scale), vertical = bridgeDp(6f, scale))) {
                            Text("不适用 (" + deny.size + ")", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF1A2133)), fontSize = bridgeSp(14f, scale), fontWeight = FontWeight.SemiBold)
                        }
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bridgeDp(18f, scale))).border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE5EBF2)), RoundedCornerShape(bridgeDp(18f, scale)))) {
                            deny.forEach { option ->
                                Row(Modifier.fillMaxWidth().padding(horizontal = bridgeDp(14f, scale), vertical = bridgeDp(12f, scale)), verticalAlignment = Alignment.CenterVertically) {
                                    BasicTextField(option.second, { value -> editOptions = editOptions.map { if (it.first == option.first) it.first to value else it } }, modifier = Modifier.weight(1f), textStyle = androidx.compose.ui.text.TextStyle(color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF292E3D)), fontSize = bridgeSp(15f, scale)))
                                    BridgeImage("minus", Modifier.size(bridgeDp(22f, scale)).clickable(enabled = editOptions.size > 2) {
                                        editOptions = editOptions.filter { it.first != option.first }
                                    })
                                }
                            }
                        }
                    } else {
                        val correctId = editCorrect.firstOrNull()
                        val back = editOptions.firstOrNull { it.first == correctId }?.second ?: ""
                        if (current?.type == "single_choice") {
                            Box(Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(bridgeDp(17f, scale))).background(cn.com.qlutch.app.ui.qlutchSurface(Color(0xFFEDF0F7))).padding(horizontal = bridgeDp(16f, scale), vertical = bridgeDp(6f, scale))) {
                                Text(editOptions.size.toString() + " 个选项", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF1A2133)), fontSize = bridgeSp(14f, scale), fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bridgeDp(18f, scale))).border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE5EBF2)), RoundedCornerShape(bridgeDp(18f, scale)))) {
                            editOptions.forEach { option ->
                                val on = option.first in editCorrect
                                Row(
                                    Modifier.fillMaxWidth().background(if (on) Color(0xFFDFF6E8) else cn.com.qlutch.app.ui.qlutchSurface()).padding(horizontal = bridgeDp(14f, scale), vertical = bridgeDp(12f, scale)),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    BasicTextField(option.second, { value -> editOptions = editOptions.map { if (it.first == option.first) it.first to value else it } }, modifier = Modifier.weight(1f), textStyle = androidx.compose.ui.text.TextStyle(color = if (on) Color(0xFF387A57) else cn.com.qlutch.app.ui.qlutchInk(Color(0xFF2E3342)), fontSize = bridgeSp(15f, scale)))
                                    if (on) BridgeImage("check-circle", Modifier.size(bridgeDp(22f, scale)))
                                    else BridgeImage("minus", Modifier.size(bridgeDp(22f, scale)).clickable(enabled = editOptions.size > 2) {
                                        editOptions = editOptions.filter { it.first != option.first }
                                        editCorrect = editCorrect.filter { it != option.first }
                                    })
                                }
                            }
                        }
                        val canAdd = editStem.isNotBlank() && editOptions.all { it.second.isNotBlank() }
                        Box(
                            Modifier.fillMaxWidth().height(bridgeDp(50f, scale)).clip(RoundedCornerShape(bridgeDp(25f, scale))).border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE0E5F0)), RoundedCornerShape(bridgeDp(25f, scale))).clickable(enabled = canAdd) {
                                editOptions = editOptions + (("opt_" + (editOptions.size + 1)) to "")
                            },
                            contentAlignment = Alignment.Center,
                        ) { Text("添加选项", color = if (canAdd) cn.com.qlutch.app.ui.qlutchInk(Color(0xFF141A29)) else Color(0xFFB0B4BA), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.SemiBold) }
                        if (back.isBlank()) Spacer(Modifier.height(0.dp))
                    }
                }
            }
            if (screen == "move-target") {
                BridgeSheetHeaderCloseEndCircle("选择卡组", scale, insetFromEdge = true) { screen = "home"; selected = emptySet() }
                Text("正在移动 " + selected.size + " 张", modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF5C6878)), fontSize = bridgeSp(13f, scale), fontWeight = FontWeight.Medium)
                Row(
                    Modifier.padding(start = bridgeDp(15f, scale), end = bridgeDp(16f, scale)).fillMaxWidth().height(bridgeDp(55f, scale)).clip(RoundedCornerShape(bridgeDp(27.5f, scale))).background(cn.com.qlutch.app.ui.qlutchSurface()).border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFECEDF0)), RoundedCornerShape(bridgeDp(27.5f, scale))).padding(start = bridgeDp(20f, scale), end = bridgeDp(16f, scale)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BridgeImage("search-move-target", Modifier.size(bridgeDp(26f, scale)))
                    Spacer(Modifier.width(bridgeDp(11f, scale)))
                    BasicTextField(deckQuery, { deckQuery = it }, modifier = Modifier.weight(1f), textStyle = androidx.compose.ui.text.TextStyle(fontSize = bridgeSp(16f, scale), color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF000007))), decorationBox = { inner ->
                        if (deckQuery.isBlank()) Text("搜索我的卡组", color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF4E6078)), fontSize = bridgeSp(16f, scale))
                        inner()
                    })
                }
                decks.filter { it.id != packId && (deckQuery.isBlank() || it.title.contains(deckQuery)) }.forEach { deck ->
                    Row(
                        Modifier.padding(start = bridgeDp(24f, scale)).fillMaxWidth().height(bridgeDp(40f, scale)).clickable {
                            scope.launch {
                                val payload = JSONObject().put("card_ids", JSONArray(selected.toList())).put("target_pack_id", deck.id)
                                val res = withContext(Dispatchers.IO) {
                                    MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs/$packId/practice-cards/moves", accessToken, payload.toString())
                                }
                                if (MaterialsLibraryRemote.ok(res.first)) { screen = "home"; selected = emptySet(); reload() }
                            }
                        },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (deck.parent.isNotBlank()) {
                            Text("子", color = Color(0xFF3F6212), fontSize = bridgeSp(13f, scale), fontWeight = FontWeight.Bold)
                        } else {
                            Box(Modifier.size(bridgeDp(16f, scale)).clip(RoundedCornerShape(bridgeDp(4f, scale))).background(Color(0xFFFB933C)))
                        }
                        Spacer(Modifier.width(bridgeDp(16f, scale)))
                        Text(deck.title, color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF000006)), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (screen == "pick-parent") {
                // P7：标题和关闭一起距弹层顶 19，标题行高 42，间隔 6，搜索框顶为 67。
                Column(
                    Modifier.fillMaxWidth().padding(top = bridgeDp(19f, scale)),
                    verticalArrangement = Arrangement.spacedBy(bridgeDp(6f, scale)),
                ) {
                    MaterialsSheetHeaderCloseEnd("选择卡组", scale, contentEndInset = 16f) { screen = "subdeck" }
                    Row(
                        Modifier.fillMaxWidth().height(bridgeDp(55f, scale)).clip(RoundedCornerShape(bridgeDp(27.5f, scale))).background(cn.com.qlutch.app.ui.qlutchSurface()).border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFECEDF0)), RoundedCornerShape(bridgeDp(27.5f, scale))).padding(horizontal = bridgeDp(16f, scale)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BridgeImage("search", Modifier.size(bridgeDp(26f, scale)))
                        Spacer(Modifier.width(bridgeDp(10f, scale)))
                        BasicTextField(deckQuery, { deckQuery = it }, modifier = Modifier.weight(1f), textStyle = androidx.compose.ui.text.TextStyle(fontSize = bridgeSp(16f, scale), color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF121726))), decorationBox = { inner ->
                            if (deckQuery.isBlank()) Text("搜索我的卡组", color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF6B798D)), fontSize = bridgeSp(16f, scale))
                            inner()
                        })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BridgeImage("folder-plus", Modifier.size(bridgeDp(18f, scale)))
                    Spacer(Modifier.width(bridgeDp(12f, scale)))
                    Text("我的卡组", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF000007)), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.Bold)
                }
                if (deckPickFailed) Text("加载失败", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF0F172A)), fontSize = bridgeSp(14f, scale))
                else decks.filter { deckQuery.isBlank() || it.title.contains(deckQuery) }.forEach { deck ->
                    Row(
                        Modifier.fillMaxWidth().height(bridgeDp(40f, scale)).clickable {
                            parentId = deck.id
                            parentTitle = deck.title
                            screen = "subdeck"
                        },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (deck.parent.isNotBlank()) {
                            Text("子", color = Color(0xFF3F6212), fontSize = bridgeSp(13f, scale), fontWeight = FontWeight.Bold)
                        } else {
                            Box(Modifier.size(bridgeDp(16f, scale)).clip(RoundedCornerShape(bridgeDp(4f, scale))).background(Color(0xFFFB933C)))
                        }
                        Spacer(Modifier.width(bridgeDp(16f, scale)))
                        Text(deck.title, color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF000006)), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (screen == "subdeck") {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = bridgeDp(28f, scale), topEnd = bridgeDp(28f, scale))).background(if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color.White).padding(bridgeDp(16f, scale)),
                    verticalArrangement = Arrangement.spacedBy(bridgeDp(12f, scale)),
                ) {
                    MaterialsSheetHeaderCloseEnd("添加子卡组", scale, contentEndInset = -1f, contentTopOffset = 7f) { screen = "home" }
                    Row(
                        Modifier.fillMaxWidth().height(bridgeDp(40f, scale)).clip(RoundedCornerShape(bridgeDp(20f, scale))).border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFDBE0E8)), RoundedCornerShape(bridgeDp(20f, scale))).clickable {
                            screen = "pick-parent"
                            scope.launch {
                                val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("GET", "/v1/knowledge/catalog/mine", accessToken) }
                                if (MaterialsLibraryRemote.ok(res.first)) {
                                    decks = parseDecks(res.second)
                                    deckPickFailed = false
                                } else {
                                    decks = emptyList()
                                    deckPickFailed = true
                                }
                            }
                        }.padding(horizontal = bridgeDp(16f, scale)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("位于：", color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF737A8C)), fontSize = bridgeSp(15f, scale))
                        Spacer(Modifier.width(bridgeDp(8f, scale)))
                        Box(Modifier.size(bridgeDp(16f, scale)).clip(RoundedCornerShape(bridgeDp(4f, scale))).background(Color(0xFFFA943D)))
                        Spacer(Modifier.width(bridgeDp(8f, scale)))
                        Text(parentTitle, modifier = Modifier.weight(1f), color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF121726)), fontSize = bridgeSp(15f, scale), fontWeight = FontWeight.SemiBold, maxLines = 1)
                        BridgeImage("caret-down", Modifier.size(bridgeDp(16f, scale)))
                    }
                    Text("卡组名称", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF1F2433)), fontSize = bridgeSp(14f, scale), fontWeight = FontWeight.SemiBold)
                    BasicTextField(
                        subdeckName,
                        { subdeckName = it },
                        modifier = Modifier.fillMaxWidth().height(bridgeDp(48f, scale)).clip(RoundedCornerShape(bridgeDp(24f, scale))).border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE0E3E8)), RoundedCornerShape(bridgeDp(24f, scale))).padding(horizontal = bridgeDp(20f, scale), vertical = bridgeDp(12f, scale)),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = bridgeSp(16f, scale), color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF121726))),
                        decorationBox = { inner ->
                            if (subdeckName.isBlank()) Text("例如：酶", color = Color(0xFF9EA6B2), fontSize = bridgeSp(16f, scale))
                            inner()
                        },
                    )
                    extraNames.forEachIndexed { index, value ->
                        BasicTextField(
                            value,
                            { next -> extraNames = extraNames.toMutableList().also { it[index] = next } },
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = bridgeSp(16f, scale), color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF121726))),
                            modifier = Modifier.fillMaxWidth().height(bridgeDp(48f, scale)).clip(RoundedCornerShape(bridgeDp(24f, scale))).border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE0E3E8)), RoundedCornerShape(bridgeDp(24f, scale))).padding(horizontal = bridgeDp(20f, scale), vertical = bridgeDp(12f, scale)),
                            decorationBox = { inner ->
                                if (value.isBlank()) Text("例如：酶", color = Color(0xFF9EA6B2), fontSize = bridgeSp(16f, scale))
                                inner()
                            },
                        )
                    }
                    val anotherOn = subdeckName.isNotBlank() && extraNames.all { it.isNotBlank() }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        BridgeImage("plus", Modifier.size(bridgeDp(14f, scale)))
                        Spacer(Modifier.width(bridgeDp(4f, scale)))
                        Text("再添加一个", color = if (anotherOn) cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF627088)) else Color(0xFFB0B4BA), fontSize = bridgeSp(15f, scale), fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(enabled = anotherOn) { extraNames = extraNames + "" })
                    }
                    Text("颜色", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF1F2433)), fontSize = bridgeSp(14f, scale), fontWeight = FontWeight.SemiBold)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(bridgeDp(8f, scale))) {
                        listOf(0xFFFB933C, 0xFFFBBF23, 0xFFA3E636, 0xFF2DD4C0, 0xFF38BDF8, 0xFF818CF8, 0xFFC085FD, 0xFFF472B6).forEachIndexed { index, swatch ->
                            Box(Modifier.size(bridgeDp(56f, scale)).clickable { subdeckColour = index }, contentAlignment = Alignment.Center) {
                                if (subdeckColour == index) {
                                    Box(Modifier.size(bridgeDp(56f, scale)).border(bridgeDp(3f, scale), Color(swatch), CircleShape))
                                    Box(Modifier.size(bridgeDp(48f, scale)).border(bridgeDp(3f, scale), Color.White, CircleShape))
                                }
                                Box(Modifier.size(bridgeDp(40f, scale)).clip(CircleShape).background(Color(swatch)))
                            }
                        }
                    }
                    val canAdd = subdeckName.isNotBlank() && extraNames.all { it.isNotBlank() }
                    BridgePrimaryButton("添加卡组", scale, enabled = canAdd, color = Color(0xFF66758F)) {
                        scope.launch {
                            val payload = JSONObject().put("title", subdeckName.trim()).put("parent_pack_id", parentId)
                            val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs", accessToken, payload.toString()) }
                            if (MaterialsLibraryRemote.ok(res.first)) {
                                var extraOk = true
                                for (name in extraNames) {
                                    val extraPayload = JSONObject().put("title", name.trim()).put("parent_pack_id", parentId)
                                    val extraRes = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs", accessToken, extraPayload.toString()) }
                                    if (!MaterialsLibraryRemote.ok(extraRes.first)) extraOk = false
                                }
                                if (!extraOk) {
                                    reload()
                                    return@launch
                                }
                                val created = JSONObject(res.second).optString("pack_id")
                                val createdTitle = subdeckName.trim()
                                subdeckName = ""
                                extraNames = emptyList()
                                screen = "home"
                                reload()
                                if (subdeckReturn) {
                                    subdeckReturn = false
                                    if (created.isNotBlank()) {
                                        ImportDraft.targetId = created
                                        ImportDraft.targetTitle = createdTitle
                                    }
                                    ImportDraft.resumeSave = true
                                    importStart = "import"
                                    importOpen = true
                                }
                            }
                        }
                    }
                }
            }
    deckEdit?.let { deck ->
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = bridgeDp(28f, scale), topEnd = bridgeDp(28f, scale))).background(if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color.White).padding(bridgeDp(16f, scale)), verticalArrangement = Arrangement.spacedBy(bridgeDp(12f, scale))) {
            BridgeSheetHeader("编辑", scale, { deckEdit = null })
            BasicTextField(deckEditName, { deckEditName = it }, textStyle = androidx.compose.ui.text.TextStyle(fontSize = bridgeSp(16f, scale), color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF121726))), modifier = Modifier.fillMaxWidth().height(bridgeDp(48f, scale)).border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE0E3E8)), RoundedCornerShape(bridgeDp(24f, scale))).padding(horizontal = bridgeDp(20f, scale), vertical = bridgeDp(12f, scale)))
            Box(Modifier.fillMaxWidth().height(bridgeDp(50f, scale)).clip(RoundedCornerShape(bridgeDp(25f, scale))).background(if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color(0xFF0B1220)).then(if (cn.com.qlutch.app.ui.qlutchDarkActive()) Modifier.border(bridgeDp(2f, scale), cn.com.qlutch.app.ui.QlutchDarkTheme.primaryStroke, RoundedCornerShape(bridgeDp(25f, scale))) else Modifier).clickable {
                scope.launch {
                    val body = JSONObject().put("title", deckEditName.trim()).toString()
                    val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("PATCH", "/v1/knowledge/packs/" + deck.id, accessToken, body) }
                    if (MaterialsLibraryRemote.ok(res.first)) { deckEdit = null; reload() }
                }
            }, contentAlignment = Alignment.Center) {
                Text("保存", color = if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else Color.White, fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.SemiBold)
            }
        }
    }
    deckMove?.let { deck ->
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = bridgeDp(28f, scale), topEnd = bridgeDp(28f, scale))).background(if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color.White).padding(bridgeDp(16f, scale)),
            verticalArrangement = Arrangement.spacedBy(bridgeDp(10f, scale)),
        ) {
            BridgeSheetHeader("选择卡组", scale, { deckMove = null })
            decks.filter { it.id != deck.id }.forEach { target ->
                Row(
                    Modifier.fillMaxWidth().height(bridgeDp(40f, scale)).clickable {
                        scope.launch {
                            val body = JSONObject().put("target_pack_id", target.id).toString()
                            val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs/" + deck.id + "/moves", accessToken, body) }
                            if (MaterialsLibraryRemote.ok(res.first)) { deckMove = null; reload() }
                        }
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(bridgeDp(16f, scale)).clip(RoundedCornerShape(bridgeDp(4f, scale))).background(Color(0xFFFB933C)))
                    Spacer(Modifier.width(bridgeDp(16f, scale)))
                    Text(target.title, color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF000006)), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
                }
            }
        }
    }
    if (screen == "delete" || screen == "move") {
        Popup(
            popupPositionProvider = MaterialsBottomSheetPosition,
            onDismissRequest = {},
            properties = androidx.compose.ui.window.PopupProperties(
                focusable = false,
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
                clippingEnabled = false,
            ),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
            if (screen == "move") {
                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().heightIn(min = bridgeDp(245f, scale)).clip(RoundedCornerShape(topStart = bridgeDp(28f, scale), topEnd = bridgeDp(28f, scale))).background(if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color.White).padding(bridgeDp(16f, scale)),
                    verticalArrangement = Arrangement.spacedBy(bridgeDp(14f, scale)),
                ) {
                    BridgeSheetHeaderCloseEnd("移动题卡", scale) { screen = "home"; selected = emptySet() }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("已选 " + selected.size.toString(), color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF596770)), fontSize = bridgeSp(14f, scale), fontWeight = FontWeight.Medium)
                        Text("全选", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF0F1729)), fontSize = bridgeSp(14f, scale), fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { selected = cardItems.map { it.id }.toSet() })
                    }
                    BridgePrimaryButton("移动", scale, enabled = selected.isNotEmpty(), color = Color(0xFF0B1220), leading = { BridgeMoveButtonGlyph(scale) }) {
                        screen = "move-target"
                        scope.launch {
                            val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("GET", "/v1/knowledge/deck-targets", accessToken) }
                            decks = if (MaterialsLibraryRemote.ok(res.first)) parseDecks(res.second) else emptyList()
                        }
                    }
                }
            }
            if (screen == "delete") {
                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().heightIn(min = bridgeDp(245f, scale)).clip(RoundedCornerShape(topStart = bridgeDp(28f, scale), topEnd = bridgeDp(28f, scale))).background(if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color.White).padding(bridgeDp(16f, scale)),
                    verticalArrangement = Arrangement.spacedBy(bridgeDp(14f, scale)),
                ) {
                    BridgeSheetHeaderCloseEnd("删除题卡", scale) { screen = "home"; selected = emptySet() }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("已选 " + selected.size.toString(), color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF596770)), fontSize = bridgeSp(14f, scale), fontWeight = FontWeight.Medium)
                        Text("全选", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF0F1729)), fontSize = bridgeSp(14f, scale), fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { selected = cardItems.map { it.id }.toSet() })
                    }
                    BridgePrimaryButton("删除", scale, enabled = selected.isNotEmpty(), color = Color(0xFFDB2626), icon = "trash") {
                        scope.launch {
                            val payload = JSONObject().put("card_ids", JSONArray(selected.toList()))
                            val res = withContext(Dispatchers.IO) {
                                MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs/$packId/practice-cards/deletes", accessToken, payload.toString())
                            }
                            if (MaterialsLibraryRemote.ok(res.first)) { screen = "home"; selected = emptySet(); reload() }
                        }
                    }
                }
            }
            }
        }
    }
    DisposableEffect(packId) {
        onDispose { ImportResultCenter.leftPage = true }
    }
    if (confirmExitEdit) {
        PublicConfirmDialog(title = "", message = "退出后，已修改内容不会保留", topLabel = "依然退出", bottomLabel = "返回修改", onTop = { confirmExitEdit = false; screen = "home" }, onBottom = { confirmExitEdit = false }, onDismiss = { confirmExitEdit = false }, scale = scale)
    }
    if (confirmDeleteNote) {
        PublicConfirmDialog(title = "", message = "删除笔记后，不可恢复", topLabel = "返回", bottomLabel = "确认删除", onTop = { confirmDeleteNote = false }, onBottom = {
            confirmDeleteNote = false
            val id = note?.material_id ?: return@PublicConfirmDialog
            scope.launch {
                val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("DELETE", "/v1/knowledge/materials/$id", accessToken) }
                if (MaterialsLibraryRemote.ok(res.first)) { screen = "home"; note = null; onNoteDetailOpen(false); reload() }
            }
        }, onDismiss = { confirmDeleteNote = false }, scale = scale)
    }
    if (micAsk && !micDenied) {
        PublicConfirmDialog(title = "", message = "Qlutch 需要使用麦克风来录制音频。", topLabel = "继续", bottomLabel = "暂不", onTop = {
            micAsk = false
            micPermission.launch(android.Manifest.permission.RECORD_AUDIO)
        }, onBottom = { micAsk = false }, onDismiss = { micAsk = false }, scale = scale)
    }
    if (micAsk && micDenied) {
        PublicConfirmDialog(title = "", message = "需要麦克风权限才能录音。可以到系统设置里打开。", topLabel = "去设置打开", bottomLabel = "暂不", onTop = {
            micAsk = false
            val intent = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            intent.data = android.net.Uri.fromParts("package", context.packageName, null)
            context.startActivity(intent)
        }, onBottom = { micAsk = false }, onDismiss = { micAsk = false }, scale = scale)
    }
}


@Composable
private fun MaterialsLibrarySkeleton(scale: Float) {
    Column(verticalArrangement = Arrangement.spacedBy(bridgeDp(12f, scale))) {
        cn.com.qlutch.app.ui.SkeletonBlock(Modifier.fillMaxWidth().height(bridgeDp(72f, scale)), cornerRadius = 22f * scale)
        Row(horizontalArrangement = Arrangement.spacedBy(bridgeDp(8f, scale))) {
            repeat(3) {
                cn.com.qlutch.app.ui.SkeletonBlock(Modifier.width(bridgeDp(161f, scale)).height(bridgeDp(126f, scale)), cornerRadius = 22f * scale)
            }
        }
        cn.com.qlutch.app.ui.SkeletonBlock(Modifier.width(bridgeDp(120f, scale)).height(bridgeDp(18f, scale)), cornerRadius = 6f * scale)
        repeat(3) {
            cn.com.qlutch.app.ui.SkeletonBlock(Modifier.fillMaxWidth().height(bridgeDp(89f, scale)), cornerRadius = 22f * scale)
        }
    }
}

/** 第一页之后，has_more 为 true 时带上一页的 next_cursor 继续取，按接口顺序拼接并按 card_id 去重。返回拼接结果和后续页是否失败。后续页失败时保留已经拿到的题卡。 */
private fun loadRemainingPracticeCards(packId: String, accessToken: String, firstRaw: String): Pair<List<Pair<String, String>>, Boolean> {
    val collected = parsePracticeCards(firstRaw).toMutableList()
    val seen = collected.map { it.first }.toMutableSet()
    var page = runCatching { JSONObject(firstRaw) }.getOrNull()
    var cursor = page?.optString("next_cursor").orEmpty()
    var more = page?.optBoolean("has_more", false) ?: false
    var guard = 0
    while (more && cursor.isNotEmpty() && guard < 200) {
        guard += 1
        val requested = cursor
        val encoded = java.net.URLEncoder.encode(requested, "UTF-8").replace("+", "%20")
        val res = MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/$packId/practice-cards?limit=50&cursor=$encoded", accessToken)
        if (!MaterialsLibraryRemote.ok(res.first)) return collected to true
        for (item in parsePracticeCards(res.second)) {
            if (seen.add(item.first)) collected.add(item)
        }
        page = runCatching { JSONObject(res.second) }.getOrNull() ?: return collected to true
        more = page.optBoolean("has_more", false)
        cursor = page.optString("next_cursor")
        if (cursor == requested) break
    }
    return collected to false
}

private fun parsePracticeCardTotal(raw: String): Int {
    return runCatching { JSONObject(raw).optInt("total", 0) }.getOrDefault(0)
}

private fun parsePracticeCards(raw: String): List<Pair<String, String>> {
    val items = JSONObject(raw).optJSONArray("items") ?: return emptyList()
    return (0 until items.length()).map { i ->
        val o = items.getJSONObject(i)
        o.optString("card_id") to o.optString("title")
    }
}

private fun parseMaterials(raw: String): List<KnowledgeMaterialItem> {
    val items = JSONObject(raw).optJSONArray("items") ?: return emptyList()
    return (0 until items.length()).map { i ->
        val o = items.getJSONObject(i)
        KnowledgeMaterialItem(
            o.optString("material_id"),
            o.optString("pack_id"),
            o.optString("source"),
            o.optString("content_type"),
            o.optLong("byte_size"),
            o.optString("filename").ifBlank { null },
            o.optString("created_at"),
        )
    }
}

private fun parseCards(raw: String): List<LibraryCard> {
    val items = JSONObject(raw).optJSONArray("items") ?: return emptyList()
    return (0 until items.length()).map { i ->
        val o = items.getJSONObject(i)
        LibraryCard(o.optString("card_id"), o.optString("title").ifBlank { "未命名" }, true)
    }
}

private fun parseDecks(raw: String): List<LibraryDeck> {
    val root = JSONObject(raw)
    val items = root.optJSONArray("items") ?: root.optJSONArray("packs") ?: return emptyList()
    return (0 until items.length()).map { i ->
        val o = items.getJSONObject(i)
        LibraryDeck(o.optString("pack_id"), o.optString("title").ifBlank { "未命名" }, o.optString("parent_pack_id"))
    }
}

private fun parseLessons(raw: String): List<LibraryLesson> {
    val items = JSONObject(raw).optJSONArray("items") ?: return emptyList()
    return (0 until items.length()).map { i ->
        val o = items.getJSONObject(i)
        LibraryLesson(o.optString("course_id"), o.optString("course_title"), o.optString("node_id"))
    }
}

private fun parseDetail(raw: String): LibraryCardDetail {
    val o = JSONObject(raw)
    val options = o.optJSONArray("options") ?: JSONArray()
    val correct = o.optJSONArray("correct_option_ids") ?: JSONArray()
    return LibraryCardDetail(
        id = o.optString("card_id"),
        type = o.optString("card_type"),
        stem = o.optString("stem"),
        options = (0 until options.length()).map { i -> val item = options.getJSONObject(i); item.optString("option_id") to item.optString("text") },
        correct = (0 until correct.length()).map { correct.optString(it) },
    )
}

@Composable
private fun ImportThumb(item: KnowledgeMaterialItem, accessToken: String, scale: Float) {
    var bitmap by remember(item.material_id) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    LaunchedEffect(item.material_id) {
        bitmap = withContext(Dispatchers.IO) { loadImportThumb(accessToken, item) }
    }
    val image = bitmap
    if (image != null) {
        androidx.compose.foundation.Image(
            image,
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().height(bridgeDp(97f, scale)).clip(RoundedCornerShape(bridgeDp(16f, scale))),
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
        )
    } else {
        BridgeImage("import-cover", Modifier.fillMaxWidth().height(bridgeDp(97f, scale)).clip(RoundedCornerShape(bridgeDp(16f, scale))))
    }
}

private fun loadImportThumb(token: String, item: KnowledgeMaterialItem): androidx.compose.ui.graphics.ImageBitmap? {
    val meta = MaterialsLibraryRemote.request("GET", "/v1/knowledge/materials/" + item.material_id + "/read-url", token)
    if (!MaterialsLibraryRemote.ok(meta.first)) return null
    val url = JSONObject(meta.second).optString("read_url")
    if (url.isBlank()) return null
    val bytes = try {
        val connection = java.net.URI(url).toURL().openConnection() as java.net.HttpURLConnection
        connection.connectTimeout = 12000
        connection.readTimeout = 20000
        try {
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    } catch (_: Exception) {
        return null
    }
    val type = item.content_type.lowercase()
    if (type.startsWith("image/")) {
        val decoded = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        return decoded.asImageBitmap()
    }
    if (type.contains("pdf") || item.filename?.lowercase()?.endsWith(".pdf") == true) {
        return renderPdfThumb(bytes)
    }
    return null
}

private fun renderPdfThumb(bytes: ByteArray): androidx.compose.ui.graphics.ImageBitmap? {
    val file = java.io.File.createTempFile("import-thumb", ".pdf")
    return try {
        file.writeBytes(bytes)
        android.os.ParcelFileDescriptor.open(file, android.os.ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            android.graphics.pdf.PdfRenderer(fd).use { renderer ->
                if (renderer.pageCount < 1) return null
                renderer.openPage(0).use { page ->
                    val bitmap = android.graphics.Bitmap.createBitmap(page.width.coerceAtLeast(1), page.height.coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(android.graphics.Color.WHITE)
                    page.render(bitmap, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap.asImageBitmap()
                }
            }
        }
    } catch (_: Exception) {
        null
    } finally {
        file.delete()
    }
}

@Composable
internal fun NoteFooter(scale: Float, bridge: NoteFooterBridge, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val recordState = bridge.recordState
    val recordSeconds = bridge.recordSeconds
    val density = LocalDensity.current
    val navBottom = androidx.compose.foundation.layout.WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomPad = maxOf(bridgeDp(12f, scale), bridgeDp(69f, scale) - navBottom)
    val pageBg = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color(0xFFF9FAFC)
    Column(
        modifier
            .fillMaxWidth()
            .background(pageBg)
            .padding(start = bridgeDp(16f, scale), end = bridgeDp(16f, scale), top = bridgeDp(12f, scale), bottom = bottomPad),
        verticalArrangement = Arrangement.spacedBy(bridgeDp(12f, scale)),
    ) {
        if (recordState == "idle") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(bridgeDp(12f, scale))) {
                    if (recordState == "idle") {
                        Box(
                            Modifier.size(bridgeDp(50f, scale)).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface()).clickable { bridge.onMic() },
                            contentAlignment = Alignment.Center,
                        ) { BridgeImage("mic", Modifier.size(bridgeDp(24f, scale))) }
                    }
                    Row(
                        Modifier.weight(1f).height(bridgeDp(50f, scale)).clip(RoundedCornerShape(bridgeDp(25f, scale))).background(if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color(0xFF0F172A)).then(if (cn.com.qlutch.app.ui.qlutchDarkActive()) Modifier.border(bridgeDp(2f, scale), cn.com.qlutch.app.ui.QlutchDarkTheme.primaryStroke, RoundedCornerShape(bridgeDp(25f, scale))) else Modifier).clickable { bridge.onStudy() },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BridgeImage("study-gamepad", Modifier.size(bridgeDp(28f, scale)))
                        Spacer(Modifier.width(bridgeDp(8f, scale)))
                        Text("开始学习", color = if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else Color.White, fontSize = bridgeSp(18f, scale), fontWeight = FontWeight.Bold)
                    }
                    Box(
                        Modifier.size(bridgeDp(50f, scale)).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface()).clickable { bridge.onPolish() },
                        contentAlignment = Alignment.Center,
                    ) { BridgeImage("sparkle", Modifier.size(bridgeDp(26f, scale))) }
                }

        } else {
                if (recordState != "idle") {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(bridgeDp(16f, scale))).background(cn.com.qlutch.app.ui.qlutchSurface()).padding(bridgeDp(6f, scale)),
                    ) {
                        Column(
                            Modifier.fillMaxWidth().height(bridgeDp(108f, scale)).clip(RoundedCornerShape(bridgeDp(28f, scale))).background(Color(0xFF0F172A)).padding(bridgeDp(10f, scale)),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                if (recordState == "paused") {
                                    Box(Modifier.size(bridgeDp(40f, scale)).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface()).clickable { bridge.onResume() }, contentAlignment = Alignment.Center) { BridgeImage("mic", Modifier.size(bridgeDp(20f, scale))) }
                                    Spacer(Modifier.width(bridgeDp(10f, scale)))
                                    Box(Modifier.size(bridgeDp(40f, scale)).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface()).clickable { bridge.onDiscard() }, contentAlignment = Alignment.Center) {
                                        val trashBmp = remember {
                                            runCatching {
                                                context.assets.open("materials-bridge/trash.png").use { android.graphics.BitmapFactory.decodeStream(it)?.asImageBitmap() }
                                            }.getOrNull()
                                        }
                                        if (trashBmp != null) {
                                            androidx.compose.foundation.Image(
                                                trashBmp,
                                                contentDescription = null,
                                                modifier = Modifier.size(bridgeDp(20f, scale)),
                                                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFFDB2626)),
                                            )
                                        }
                                    }
                                } else {
                                    Box(Modifier.size(bridgeDp(40f, scale)).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface()).clickable { bridge.onPause() }, contentAlignment = Alignment.Center) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(bridgeDp(4f, scale))) {
                                            Box(Modifier.width(bridgeDp(3f, scale)).height(bridgeDp(14f, scale)).background(cn.com.qlutch.app.ui.qlutchInk(Color(0xFF0F172A))))
                                            Box(Modifier.width(bridgeDp(3f, scale)).height(bridgeDp(14f, scale)).background(cn.com.qlutch.app.ui.qlutchInk(Color(0xFF0F172A))))
                                        }
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                Row(horizontalArrangement = Arrangement.spacedBy(bridgeDp(3f, scale)), verticalAlignment = Alignment.CenterVertically) {
                                    listOf(8, 14, 6, 18, 10, 16, 7, 12, 5, 15, 9, 13).forEach { h ->
                                        Box(Modifier.width(bridgeDp(3f, scale)).height(bridgeDp(h.toFloat(), scale)).clip(RoundedCornerShape(bridgeDp(1.5f, scale))).background(Color(0xFFCBD5E1)))
                                    }
                                }
                                Spacer(Modifier.width(bridgeDp(8f, scale)))
                                Text(String.format("%02d:%02d", recordSeconds / 60, recordSeconds % 60), color = Color.White, fontSize = bridgeSp(14f, scale), fontWeight = FontWeight.Medium)
                            }
                            Box(
                                Modifier.fillMaxWidth().height(bridgeDp(46f, scale)).clip(RoundedCornerShape(bridgeDp(23f, scale))).background(if (recordState == "paused") { if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color.White } else Color(0xFFE5E7EB)).then(if (recordState == "paused" && cn.com.qlutch.app.ui.qlutchDarkActive()) Modifier.border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.QlutchDarkTheme.border, RoundedCornerShape(bridgeDp(23f, scale))) else Modifier).clickable(enabled = recordState == "paused") { bridge.onGenerate() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("生成笔记", color = if (recordState == "paused") cn.com.qlutch.app.ui.qlutchInk(Color(0xFF0F172A)) else Color(0xFFB0B4BA), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
        }
    }
}

private object MaterialsBottomSheetPosition : androidx.compose.ui.window.PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: androidx.compose.ui.unit.IntRect,
        windowSize: androidx.compose.ui.unit.IntSize,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        popupContentSize: androidx.compose.ui.unit.IntSize,
    ): androidx.compose.ui.unit.IntOffset = androidx.compose.ui.unit.IntOffset(
        0,
        windowSize.height - popupContentSize.height,
    )
}
