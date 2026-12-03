package dev.qlutch.app.home

import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.qlutch.app.ApiConfig
import dev.qlutch.app.R
import dev.qlutch.app.encodeQuery
import dev.qlutch.app.parseApiProblem
import dev.qlutch.app.ui.ClosedToast
import dev.qlutch.app.wireRequest
import dev.qlutch.contract.KnowledgeMapNode
import dev.qlutch.contract.KnowledgeMaterialItem
import dev.qlutch.contract.KnowledgePackLeaderboardEntry
import dev.qlutch.contract.QlutchClient
import dev.qlutch.contract.parseKnowledgePackDetail
import dev.qlutch.contract.parseKnowledgePackMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val page = Color(0xFFF6F8FF)
private val ink = Color(0xFF0F172A)
private val slate = Color(0xFF64748B)
private val muted = Color(0xFF9298BC)
private val brand = Color(0xFF6C5CE7)
private val line = Color(0xFFE4E8F5)
private val ring = Color(0xFFE2E3E7)
private val cover = Color(0xFFEFEBFF)
private val scrim = Color(0x73000000)
private val regular = FontFamily(Font(R.font.noto_sans_sc_regular))
private val medium = FontFamily(Font(R.font.noto_sans_sc_medium, FontWeight.Medium))
private val semi = FontFamily(Font(R.font.noto_sans_sc_semibold, FontWeight.SemiBold))
private val bold = FontFamily(Font(R.font.noto_sans_sc_extrabold, FontWeight.ExtraBold))

private data class PackSnapshot(
    val title: String = "",
    val owned: Boolean = false,
    val nodes: List<PackNodeView> = emptyList(),
    val materials: List<KnowledgeMaterialItem> = emptyList(),
    val cards: List<Pair<String, String>> = emptyList(),
    val board: List<KnowledgePackLeaderboardEntry> = emptyList(),
    val missing: Boolean = false,
    val failure: String = "",
    val authMessage: String? = null,
)

@Composable
internal fun PackPage(accessToken: String, packId: String, onLeave: () -> Unit, onAuthExpired: (String) -> Unit = {}) {
    var tab by remember { mutableStateOf(PackTab.MAP) }
    var mode by remember { mutableStateOf(MapMode.PROGRESS) }
    var menu by remember { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    var sheetPacks by remember { mutableStateOf<List<KnownPack>>(emptyList()) }
    var recording by remember { mutableStateOf<KnownPack?>(null) }
    var reading by remember { mutableStateOf<KnowledgeMaterialItem?>(null) }
    var practice by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf(false) }
    var snap by remember { mutableStateOf(PackSnapshot()) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(packId, accessToken) {
        val loaded = withContext(Dispatchers.IO) {
            runCatching { loadPack(accessToken, packId) }.getOrElse {
                PackSnapshot(failure = PackPageLogic.LOAD_FAILED)
            }
        }
        val expired = loaded.authMessage
        if (!expired.isNullOrEmpty()) {
            onAuthExpired(expired)
            return@LaunchedEffect
        }
        snap = loaded
        if (loaded.missing || loaded.failure.isNotEmpty()) return@LaunchedEffect
        val generated = withContext(Dispatchers.IO) {
            runCatching { PracticeRemote.generate(accessToken, packId) }.getOrDefault(false)
        }
        if (!generated) return@LaunchedEffect
        val refreshed = withContext(Dispatchers.IO) {
            runCatching { loadPack(accessToken, packId) }.getOrNull()
        } ?: return@LaunchedEffect
        val again = refreshed.authMessage
        if (!again.isNullOrEmpty()) onAuthExpired(again) else snap = refreshed
    }
    LaunchedEffect(toast) {
        if (toast) {
            kotlinx.coroutines.delay(1600)
            toast = false
        }
    }
    val current = PackPageLogic.currentNode(snap.nodes)
    val label = PackPageLogic.buttonLabel(current)
    val openImport = {
        sheetPacks = PackPageLogic.sheetPacks(packId, snap.title)
        menu = false
        importing = true
    }
    val blocked = when {
        snap.missing -> PackPageLogic.NOT_FOUND
        snap.failure.isNotEmpty() -> snap.failure
        else -> ""
    }
    Box(Modifier.fillMaxSize().background(page)) {
        if (blocked.isNotEmpty()) {
            Column(Modifier.fillMaxSize().statusBarsPadding().padding(16.dp)) {
                CircleButton(onLeave)
                Text(blocked, color = ink, fontFamily = semi, fontSize = 16.sp, modifier = Modifier.padding(top = 24.dp))
            }
        } else {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                NavRow(onBack = onLeave, onShare = { toast = true }, onMore = { toast = true })
                Header(snap.title, snap.owned)
                Tabs(tab) { next ->
                    if (next == PackTab.MAP && tab == PackTab.MAP) {
                        mode = if (mode == MapMode.PROGRESS) MapMode.LIST else MapMode.PROGRESS
                    }
                    tab = next
                    menu = false
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (tab) {
                        PackTab.MAP -> MapBody(snap.nodes, mode, listState) { toast = true }
                        PackTab.MATERIALS -> MaterialsBody(
                            snap.materials,
                            snap.cards,
                            onGenerate = { toast = true },
                            onOpen = { reading = it },
                            onImport = openImport,
                            onNote = { toast = true },
                            onShare = { toast = true },
                        )
                        PackTab.LEADERBOARD -> BoardBody(snap.board, onPk = { toast = true }, onShare = { toast = true })
                    }
                }
                if (mode == MapMode.LIST && tab == PackTab.MAP) {
                    Box(Modifier.fillMaxWidth().padding(bottom = 4.dp), contentAlignment = Alignment.Center) {
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(22.dp))
                                .shadow(8.dp, RoundedCornerShape(22.dp))
                                .background(Color.White)
                                .clickable {
                                    val index = snap.nodes.filter { it.kind == "point" }.indexOfFirst { it.isCurrent }
                                    if (index >= 0) {
                                        scope.launch { listState.animateScrollToItem(index) }
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("↑", color = ink, fontFamily = semi, fontSize = 14.sp)
                            Text(PackPageLogic.BACK_CURRENT, color = ink, fontFamily = semi, fontSize = 14.sp)
                        }
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp)
                        .height(50.dp)
                        .clip(RoundedCornerShape(25.dp))
                        .background(brand)
                        .clickable { practice = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, color = Color.White, fontFamily = semi, fontSize = 16.sp)
                }
            }
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 96.dp)
                    .size(56.dp)
                    .shadow(8.dp, CircleShape, ambientColor = brand, spotColor = brand)
                    .clip(CircleShape)
                    .background(brand)
                    .clickable { menu = !menu },
                contentAlignment = Alignment.Center,
            ) { Text("+", color = Color.White, fontFamily = semi, fontSize = 24.sp) }
        }
        if (menu) {
            Box(Modifier.fillMaxSize().background(Color(0x73000000)).clickable { menu = false })
            Column(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 164.dp)
                    .width(200.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White),
            ) {
                MenuRow(PackPageLogic.ICON_IMPORT, PackPageLogic.ADD_IMPORT, openImport)
                MenuRow(PackPageLogic.ICON_NOTE, PackPageLogic.ADD_NOTE) { menu = false; toast = true }
                MenuRow(PackPageLogic.ICON_SHARE, PackPageLogic.SHARE) { menu = false; toast = true }
            }
        }
        if (toast) Box(Modifier.align(Alignment.TopCenter).padding(top = 72.dp)) { ClosedToast(true) }
        val openRecording = recording
        if (openRecording != null) {
            RecordPage(
                accessToken = accessToken,
                packId = openRecording.id,
                packTitle = openRecording.title,
                onLeave = { recording = null },
                onToast = { toast = true },
            )
        } else if (importing) {
            ImportSheetHost(
                accessToken = accessToken,
                entry = ImportEntry.Plus,
                knownPacks = sheetPacks,
                onDismiss = { importing = false },
                onToast = { toast = true },
                onOpenRecording = { id, title ->
                    recording = KnownPack(id, title)
                    importing = false
                },
                appendPackId = packId,
                includeRecording = true,
            )
        }
        val openReading = reading
        if (openReading != null) {
            ReadingLayer(accessToken, openReading, onLeave = { reading = null })
        }
        if (practice) {
            PracticeFlow(accessToken, packId, snap.nodes, onLeave = { practice = false })
        }
    }
}

@Composable
private fun NavRow(onBack: () -> Unit, onShare: () -> Unit, onMore: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleButton(onBack)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircleButton(onShare, ringed = false) { Text("⇪", color = ink, fontSize = 16.sp) }
            CircleButton(onMore, ringed = false) { Text("⋮", color = ink, fontSize = 18.sp) }
        }
    }
}

@Composable
internal fun CircleButton(onClick: () -> Unit, ringed: Boolean = true, icon: @Composable () -> Unit = { Text("‹", color = ink, fontSize = 22.sp) }) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.White)
            .then(if (ringed) Modifier else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (ringed) Box(Modifier.matchParentSize().clip(CircleShape).background(Color.White).padding(0.dp))
        icon()
    }
}

@Composable
private fun Header(title: String, owned: Boolean) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PackAsset(PackPageLogic.MARK, Modifier.size(32.dp))
            Text(title, color = ink, fontFamily = bold, fontSize = 24.sp)
        }
        if (owned) {
            Row(
                Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White).padding(start = 10.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(brand))
                Text(PackPageLogic.OWNED, color = slate, fontFamily = regular, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun Tabs(selected: PackTab, onSelect: (PackTab) -> Unit) {
    Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        TabChip(PackPageLogic.TAB_MAP, selected == PackTab.MAP) { onSelect(PackTab.MAP) }
        TabChip(PackPageLogic.TAB_MATERIALS, selected == PackTab.MATERIALS) { onSelect(PackTab.MATERIALS) }
        TabChip(PackPageLogic.TAB_BOARD, selected == PackTab.LEADERBOARD) { onSelect(PackTab.LEADERBOARD) }
    }
}

@Composable
private fun TabChip(label: String, active: Boolean, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, color = if (active) ink else muted, fontFamily = if (active) semi else regular, fontSize = 15.sp)
        Box(Modifier.width(if (active) 64.dp else 24.dp).height(2.dp).background(if (active) brand else Color.Transparent))
    }
}

@Composable
private fun MapBody(nodes: List<PackNodeView>, mode: MapMode, state: LazyListState, onManual: () -> Unit) {
    LazyColumn(state = state, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        itemsIndexed(nodes.filter { it.kind == "point" }, key = { index, node -> "point:$index:${node.id}" }) { index, node ->
            NodeRow(node.title, PackPageLogic.cardLine(node.cardCount), PackPageLogic.gemAsset(node.crystal), PackPageLogic.pad(mode, index), PackPageLogic.gemSize(mode, node.isCurrent), node.isCurrent && mode == MapMode.PROGRESS, node.crystal == "mastered" || node.isCurrent)
        }
        item("manual") {
            val index = nodes.count { it.kind == "point" }
            NodeRow(PackPageLogic.MANUAL_TITLE, PackPageLogic.MANUAL_META, PackPageLogic.GEM_MANUAL, PackPageLogic.pad(mode, index), 56, false, false, onClick = onManual)
        }
    }
}

@Composable
private fun NodeRow(title: String, meta: String, asset: String, pad: Int, gem: Int, glow: Boolean, strong: Boolean, onClick: (() -> Unit)? = null) {
        Row(
        Modifier.fillMaxWidth().padding(start = pad.dp).clickable(enabled = onClick != null) { onClick?.invoke() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(gem.dp), contentAlignment = Alignment.Center) {
            if (glow) Box(Modifier.size(gem.dp).clip(CircleShape).background(brand.copy(alpha = 0.18f)))
            PackAsset(asset, Modifier.size(if (glow) (gem - 16).dp else gem.dp))
        }
        Column {
            Text(title, color = if (strong) ink else slate, fontFamily = if (glow) semi else medium, fontSize = if (glow) 16.sp else 15.sp)
            Text(meta, color = muted, fontFamily = regular, fontSize = 13.sp)
        }
    }
}

@Composable
private fun MaterialsBody(
    materials: List<KnowledgeMaterialItem>,
    cards: List<Pair<String, String>>,
    onGenerate: () -> Unit,
    onOpen: (KnowledgeMaterialItem) -> Unit,
    onImport: () -> Unit,
    onNote: () -> Unit,
    onShare: () -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(PackPageLogic.NOTES_TITLE, color = ink, fontFamily = semi, fontSize = 16.sp)
                Text(PackPageLogic.NOTES_BODY, color = slate, fontFamily = regular, fontSize = 13.sp)
                Box(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(25.dp)).background(Color.White).clickable(onClick = onGenerate), contentAlignment = Alignment.Center) {
                    Text(PackPageLogic.GENERATE_NOTES, color = ink, fontFamily = semi, fontSize = 16.sp)
                }
            }
        }
        item { Text("导入（${materials.size}）", color = ink, fontFamily = semi, fontSize = 16.sp) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                materials.forEach { item ->
                    Column(Modifier.width(140.dp).clickable { onOpen(item) }) {
                        Column(
                            Modifier.fillMaxWidth().height(176.dp).clip(RoundedCornerShape(16.dp)).background(cover).padding(horizontal = 12.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            PackAsset(PackPageLogic.COVER, Modifier.size(36.dp))
                            Text(item.filename ?: item.content_type, color = ink, fontFamily = bold, fontSize = 14.sp, maxLines = 2)
                        }
                        Text(item.filename ?: item.material_id, color = ink, fontFamily = semi, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
        }
        item { Text(PackPageLogic.PRIVACY, color = muted, fontFamily = regular, fontSize = 12.sp) }
        item {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White).clickable(onClick = onShare).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                PackAsset(PackPageLogic.ICON_SHARE, Modifier.size(36.dp))
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(PackPageLogic.SHARE, color = ink, fontFamily = semi, fontSize = 15.sp)
                    Text(PackPageLogic.SHARE_HINT, color = slate, fontFamily = regular, fontSize = 12.sp)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionTile(PackPageLogic.ICON_IMPORT, PackPageLogic.ADD_IMPORT, onImport)
                ActionTile(PackPageLogic.ICON_NOTE, PackPageLogic.ADD_NOTE, onNote)
            }
        }
        item { Text("刷题卡（${cards.size}）", color = ink, fontFamily = semi, fontSize = 16.sp) }
        item { Text(PackPageLogic.CARD_HINT, color = muted, fontFamily = regular, fontSize = 12.sp) }
        itemsIndexed(cards, key = { index, card -> "card:$index:${card.first}" }) { _, card ->
            Text(card.second.ifEmpty { card.first }, color = ink, fontFamily = medium, fontSize = 15.sp, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).padding(16.dp))
        }
    }
}

@Composable
private fun ActionTile(asset: String, label: String, onClick: () -> Unit) {
    Column(
        Modifier.width(150.dp).height(132.dp).clip(RoundedCornerShape(20.dp)).background(Color.White).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        PackAsset(asset, Modifier.size(48.dp))
        Spacer(Modifier.height(10.dp))
        Text(label, color = ink, fontFamily = semi, fontSize = 14.sp)
    }
}

@Composable
private fun BoardBody(items: List<KnowledgePackLeaderboardEntry>, onPk: () -> Unit, onShare: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(PackPageLogic.PK_TITLE, color = ink, fontFamily = semi, fontSize = 16.sp)
                Text(PackPageLogic.PK_HINT, color = slate, fontFamily = regular, fontSize = 13.sp)
                Box(Modifier.clip(RoundedCornerShape(22.dp)).background(brand).clickable(onClick = onPk).padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(PackPageLogic.PK_START, color = Color.White, fontFamily = semi, fontSize = 14.sp)
                }
            }
        }
        itemsIndexed(items, key = { _, item -> item.user_id }) { _, item ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${item.rank}", color = muted, fontFamily = semi, fontSize = 15.sp, modifier = Modifier.width(28.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (item.is_self) "我" else item.display_name, color = ink, fontFamily = semi, fontSize = 16.sp)
                }
                Text(PackPageLogic.experienceLine(item.experience.toInt()), color = slate, fontFamily = medium, fontSize = 14.sp)
            }
        }
        if (items.count { !it.is_self } == 0) {
            item {
                Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(PackPageLogic.INVITE_TITLE, color = ink, fontFamily = semi, fontSize = 16.sp)
                    Text(PackPageLogic.INVITE_BODY, color = slate, fontFamily = regular, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                    Text(PackPageLogic.SHARE, color = brand, fontFamily = semi, fontSize = 15.sp, modifier = Modifier.padding(top = 12.dp).clickable(onClick = onShare))
                }
            }
        }
    }
}

@Composable
private fun MenuRow(asset: String, label: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PackAsset(asset, Modifier.size(28.dp))
        Text(label, color = ink, fontFamily = medium, fontSize = 15.sp)
    }
}

@Composable
private fun ReadingLayer(accessToken: String, item: KnowledgeMaterialItem, onLeave: () -> Unit) {
    var pageNo by remember { mutableIntStateOf(1) }
    Column(Modifier.fillMaxSize().background(page).statusBarsPadding()) {
        NavRow(onBack = onLeave, onShare = {}, onMore = {})
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(item.filename ?: item.content_type, color = ink, fontFamily = bold, fontSize = 20.sp)
            Text("$pageNo", color = muted, fontFamily = medium, fontSize = 13.sp)
            Text(PackPageLogic.READING_QUOTA, color = slate, fontFamily = regular, fontSize = 13.sp)
            Text(PackPageLogic.PRIVACY, color = muted, fontFamily = regular, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(PackPageLogic.PREV_PAGE, color = ink, fontFamily = semi, fontSize = 15.sp, modifier = Modifier.clickable { if (pageNo > 1) pageNo -= 1 })
                Text(PackPageLogic.NEXT_PAGE, color = ink, fontFamily = semi, fontSize = 15.sp, modifier = Modifier.clickable { pageNo += 1 })
            }
        }
        LaunchedEffect(item.material_id) {
            // The read URL is requested so the layer is backed by the signed GET. Page turns stay on the client.
            loadRead(accessToken, item.material_id)
        }
    }
}

@Composable
private fun PackAsset(name: String, modifier: Modifier) {
    val context = LocalContext.current
    val bitmap = remember(name) {
        runCatching {
            context.assets.open("pack/$name.png").use { decodePackBitmap(it) }
        }.getOrNull()
    }
    if (bitmap != null) Image(bitmap, contentDescription = null, modifier = modifier)
    else Box(modifier.clip(RoundedCornerShape(8.dp)).background(line))
}

private fun decodePackBitmap(stream: java.io.InputStream): androidx.compose.ui.graphics.ImageBitmap? {
    val bytes = stream.readBytes()
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    val edge = maxOf(bounds.outWidth, bounds.outHeight)
    var sample = 1
    while (edge / sample > 512 && sample < 16) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
}

private fun loadPack(accessToken: String, packId: String): PackSnapshot {
    val packPath = "/v1/knowledge/packs/${encodeQuery(packId)}"
    val detail = wireRequest(ApiConfig.BASE_URL, "GET", packPath, accessToken)
    val detailProblem = detail?.let { parseApiProblem(it.status, it.text) }
    val parsed = if (detail != null && detail.status == 200) {
        runCatching { parseKnowledgePackDetail(detail.text) }.getOrNull()
    } else {
        null
    }
    val decision = PackPageLogic.decidePackOpen(
        detail?.status,
        detailProblem?.code.orEmpty(),
        detailProblem?.displayMessage.orEmpty(),
        parsed != null,
        parsed?.owned_by_me == true,
    )
    when (decision.kind) {
        PackOpen.Missing -> return PackSnapshot(missing = true)
        PackOpen.AuthExpired -> return PackSnapshot(authMessage = decision.message)
        PackOpen.Failed -> return PackSnapshot(failure = decision.message)
        PackOpen.Ready -> Unit
    }
    val pack = parsed ?: return PackSnapshot(failure = PackPageLogic.LOAD_FAILED)
    val mapRaw = wireRequest(ApiConfig.BASE_URL, "GET", "$packPath/map", accessToken)
    val mapProblem = mapRaw?.let { parseApiProblem(it.status, it.text) }
    val map = if (mapRaw != null && mapRaw.status == 200) {
        runCatching { parseKnowledgePackMap(mapRaw.text) }.getOrNull()
    } else {
        null
    }
    val mapDecision = PackPageLogic.decidePackOpen(
        mapRaw?.status,
        mapProblem?.code.orEmpty(),
        mapProblem?.displayMessage.orEmpty(),
        map != null,
        true,
    )
    when (mapDecision.kind) {
        PackOpen.Missing -> return PackSnapshot(missing = true)
        PackOpen.AuthExpired -> return PackSnapshot(authMessage = mapDecision.message)
        PackOpen.Failed -> return PackSnapshot(failure = mapDecision.message)
        PackOpen.Ready -> Unit
    }
    val nodes = map?.nodes.orEmpty().map { it.toView() }
    val api = QlutchClient(ApiConfig.BASE_URL)
    val materials = runCatching { api.listKnowledgePackMaterials(packId, bearer = accessToken) }.getOrNull()?.body?.items.orEmpty()
    val cards = runCatching { api.listKnowledgePackPracticeCards(packId, bearer = accessToken) }.getOrNull()?.body?.items.orEmpty().map { it.card_id to (it.title ?: "") }
    val board = runCatching { api.getKnowledgePackLeaderboard(packId, bearer = accessToken) }.getOrNull()?.body?.items.orEmpty()
    return PackSnapshot(pack.title, pack.owned_by_me, nodes, materials, cards, board)
}

private fun KnowledgeMapNode.toView() = PackNodeView(
    id = node_id,
    kind = kind,
    title = title,
    position = position.toInt(),
    crystal = crystal_state,
    cardCount = practice_card_count?.toInt() ?: 0,
    isCurrent = is_current == true,
    parentId = parent_id.orEmpty(),
)

private fun loadRead(accessToken: String, materialId: String) {
    Thread {
        runCatching { QlutchClient(ApiConfig.BASE_URL).getKnowledgeMaterialReadUrl(materialId, bearer = accessToken) }
        Handler(Looper.getMainLooper())
    }.start()
}
