package dev.qlutch.app.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.qlutch.app.ApiConfig
import dev.qlutch.app.home.HomeArt
import dev.qlutch.app.home.HomeDockMetrics
import dev.qlutch.app.home.MyPackCard
import dev.qlutch.app.home.PackRingSpec
import dev.qlutch.app.home.examPointLabel
import dev.qlutch.app.home.tabDesignDp
import dev.qlutch.app.relayFailure
import dev.qlutch.contract.CatalogFilters
import dev.qlutch.contract.CatalogPack
import dev.qlutch.contract.CatalogSchoolOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private enum class PackTab { Mine, Public }

private enum class PackOverlay {
    None,
    Search,
    Menu,
    Edit,
    Share,
    Move,
    Copy,
    Archive,
    Plus,
    Level,
    Subject,
    School,
}

/**
 * Demo rows carry no pack_id. A real id, if one is ever supplied by a later
 * read, is the only value that may open PackPage. This page does not read
 * GET /v1/home knowledge_packs and does not POST /v1/knowledge/packs.
 */
private data class DemoDeck(
    val title: String,
    val sheets: String,
    val points: String,
    val bar: Color,
    val packId: String,
    val progress: Int,
    val badges: List<String> = emptyList(),
)

private fun deckOf(pack: CatalogPack) = DemoDeck(
    pack.title,
    ShellRules.sheetCount(pack.card_count),
    examPointLabel(pack.exam_point_count),
    ShellRules.barColor(pack.color),
    pack.pack_id,
    0,
    pack.badges.orEmpty(),
)

private val packPlusRows = listOf(
    ShellCopy.cardCreate to ShellCopy.cardCreateSub,
    ShellCopy.noteCreate to ShellCopy.noteCreateSub,
    ShellCopy.packCreate to ShellCopy.packCreateSub,
)

@Composable
internal fun PackHomePage(
    bottomInset: Dp,
    accessToken: String,
    onLive: () -> Unit,
    onOpenPack: (String) -> Unit,
    onAuthExpired: (String) -> Unit = {},
) {
    var tab by rememberSaveable { mutableStateOf(PackTab.Mine) }
    var overlay by rememberSaveable { mutableStateOf(PackOverlay.None) }
    var query by rememberSaveable { mutableStateOf("") }
    var keyboard by rememberSaveable { mutableStateOf(true) }
    var level by rememberSaveable { mutableStateOf("") }
    var levelId by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf("") }
    var subjectId by rememberSaveable { mutableStateOf("") }
    var schoolId by rememberSaveable { mutableStateOf("") }
    var editName by rememberSaveable { mutableStateOf("") }
    var editColor by rememberSaveable { mutableStateOf(0) }
    var copyName by rememberSaveable { mutableStateOf("") }
    var selectedId by rememberSaveable { mutableStateOf("") }
    var allowEdit by rememberSaveable { mutableStateOf(false) }
    var notice by rememberSaveable { mutableStateOf("") }
        fun flash(text: String) {
            notice = text
            dev.qlutch.app.ui.showCapsule(text)
        }
    var mine by remember { mutableStateOf<List<DemoDeck>>(emptyList()) }
    var publicRows by remember { mutableStateOf<List<DemoDeck>>(emptyList()) }
    var officialRows by remember { mutableStateOf<List<DemoDeck>>(emptyList()) }
    var filters by remember { mutableStateOf<CatalogFilters?>(null) }
    var writeKey by rememberSaveable { mutableStateOf("") }
    val remote = remember { ShellRemote(ApiConfig.BASE_URL) }
    val scope = rememberCoroutineScope()
    val dock = HomeDockMetrics.footerHeight() + bottomInset

    fun reload() {
        if (accessToken.isEmpty()) return
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                Triple(
                    remote.mine(accessToken),
                    remote.public(accessToken, levelId, subjectId, schoolId),
                    remote.official(accessToken),
                )
            }
            val filterLoad = withContext(Dispatchers.IO) { remote.filters(accessToken) }
            if (loaded.first.ok) mine = loaded.first.value.orEmpty().map(::deckOf)
            else relayFailure(loaded.first.code, loaded.first.message, onAuthExpired) { flash(it)}
            if (loaded.second.ok) publicRows = loaded.second.value.orEmpty().map(::deckOf)
            else relayFailure(loaded.second.code, loaded.second.message, onAuthExpired) { flash(it)}
            if (loaded.third.ok) officialRows = loaded.third.value.orEmpty().map(::deckOf)
            else relayFailure(loaded.third.code, loaded.third.message, onAuthExpired) { flash(it)}
            if (filterLoad.ok) filters = filterLoad.value
            else if (filterLoad.code == "AUTH_EXPIRED") onAuthExpired(filterLoad.message.ifBlank { "登录已失效" })
        }
    }

    LaunchedEffect(accessToken, levelId, subjectId, schoolId) { reload() }

    fun notStarted() {
        flash(ShellCopy.notStarted)
    }

    fun selected(): DemoDeck? = mine.firstOrNull { it.packId == selectedId }

    fun submit(path: String, json: String, onOk: () -> Unit) {
        val key = writeKey.ifBlank { remote.freshKey().also { writeKey = it } }
        scope.launch {
            val result = withContext(Dispatchers.IO) { remote.post(path, key, accessToken, json) }
            if (result.ok) {
                writeKey = ""
                flash("")
                onOk()
                reload()
            } else {
                relayFailure(result.code, result.message, onAuthExpired) { flash(it)}
            }
        }
    }

    fun open(next: PackOverlay) {
        flash("")
        overlay = next
    }

    Box(Modifier.fillMaxSize().background(ShellTone.page)) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = dock + if (tab == PackTab.Mine) 80.dp else 24.dp),
        ) {
            if (overlay == PackOverlay.Search && tab == PackTab.Mine) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { ShellSearchField(query, "搜索我的知识包…", { query = it }) }
                    Text("取消", color = ShellTone.brand, fontFamily = shellSemi, fontSize = 15.sp, modifier = rememberQuietClick { query = ""; open(PackOverlay.None) }.padding(start = 12.dp))
                }
            } else {
                Header(if (subject == "生物" && tab == PackTab.Public) "生物" else ShellCopy.packTitle, onLive) {
                    if (tab == PackTab.Mine) {
                        keyboard = true
                        open(PackOverlay.Search)
                    } else {
                        flash(ShellCopy.pending)
                    }
                }
            }
            Tabs(tab) { next ->
                tab = next
                if (next == PackTab.Public) open(PackOverlay.None)
            }
            if (tab == PackTab.Mine) {
                val contentWidth = LocalConfiguration.current.screenWidthDp.toFloat()
                val ringDiameter = tabDesignDp(PackRingSpec.mineDiameter, contentWidth).dp
                val ringStroke = tabDesignDp(PackRingSpec.mineStroke, contentWidth).dp
                val shown = mine.filter { query.isBlank() || overlay != PackOverlay.Search || it.title.contains(query, ignoreCase = true) }
                shown.forEach { deck ->
                    MyPackCard(
                        title = deck.title,
                        pointsLabel = deck.points,
                        bar = deck.bar,
                        progressPercent = deck.progress,
                        onOpen = { if (ShellRules.canOpenPack(deck.packId)) onOpenPack(deck.packId) },
                        onMenu = {
                        selectedId = deck.packId
                        editName = deck.title
                        editColor = ShellRules.swatches.indexOfFirst { ShellRules.barColor(it) == deck.bar }.let { if (it < 0) 1 else it }
                        copyName = ShellRules.copyTitle(deck.title)
                        open(PackOverlay.Menu)
                    },
                        ringDiameter = ringDiameter,
                        ringStroke = ringStroke,
                        ringTrack = PackRingSpec.mineTrack,
                        ringProgress = PackRingSpec.mineProgress,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                    )
                }
            } else {
                FilterRow(
                    level = level.ifBlank { "水平" },
                    subject = subject.ifBlank { "科目" },
                    onLevel = { open(PackOverlay.Level) },
                    onSubject = { open(PackOverlay.Subject) },
                    onSchool = { open(PackOverlay.School) },
                )
                publicRows.forEach { deck ->
                    DeckRow(deck, onOpen = {
                        if (ShellRules.canOpenPack(deck.packId)) onOpenPack(deck.packId)
                    }, onMore = {})
                }
                if (subject.isNotBlank()) {
                    OfficialBody(
                        rows = officialRows.filter { deck ->
                            deck.badges.isEmpty() || deck.badges.any { it == subject }
                        },
                        onLevel = { open(PackOverlay.Level) },
                        onSubject = { open(PackOverlay.Subject) },
                        onSchool = { open(PackOverlay.School) },
                        onOpen = { id -> if (ShellRules.canOpenPack(id)) onOpenPack(id) },
                    )
                }
            }
        }
        if (tab == PackTab.Mine && overlay != PackOverlay.Search) {
            Box(Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = dock + 12.dp)) {
                PageFab { open(PackOverlay.Plus) }
            }
        }
        if (overlay == PackOverlay.Menu) {
            Box(Modifier.fillMaxSize()) {
                ShellScrim { open(PackOverlay.None) }
                Box(Modifier.padding(start = 158.dp, top = 200.dp)) {
                    ShellActionMenu(listOf("编辑", "分享", "移动", "复制", "归档")) { item ->
                        open(when (item) {
                            "编辑" -> PackOverlay.Edit
                            "分享" -> PackOverlay.Share
                            "移动" -> PackOverlay.Move
                            "复制" -> PackOverlay.Copy
                            else -> PackOverlay.Archive
                        })
                    }
                }
            }
        }
        if (overlay == PackOverlay.Plus) {
            Box(Modifier.fillMaxSize()) {
                Box(rememberQuietClick { open(PackOverlay.None) }.fillMaxSize().padding(bottom = dock).background(ShellTone.dim))
                Box(Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = dock + 76.dp)) {
                    PlusMenu(packPlusRows) { notStarted() }
                }
            }
        }
        if (overlay == PackOverlay.Edit) {
            EditSheet(editName, editColor, { editName = it }, { editColor = it }, onSave = {
                val id = selectedId
                if (!ShellRules.canOpenPack(id)) return@EditSheet
                val body = JSONObject().put("title", editName).put("color", ShellRules.colorHex(editColor)).toString()
                scope.launch {
                    val key = writeKey.ifBlank { remote.freshKey().also { writeKey = it } }
                    val result = withContext(Dispatchers.IO) { remote.patch("/v1/knowledge/packs/$id", key, accessToken, body) }
                    if (result.ok) {
                        writeKey = ""
                        open(PackOverlay.None)
                        reload()
                    } else relayFailure(result.code, result.message, onAuthExpired) { flash(it)}
                }
            }, onDismiss = { open(PackOverlay.None) })
        }
        if (overlay == PackOverlay.Share) {
            PackShareSheet(allowEdit, { allowEdit = it }, onShare = {
                val id = selectedId
                if (!ShellRules.canOpenPack(id)) return@PackShareSheet
                val permission = if (allowEdit) "edit" else "view"
                submit("/v1/knowledge/packs/$id/shares", JSONObject().put("permission", permission).toString()) { open(PackOverlay.None) }
            }, onDismiss = { open(PackOverlay.None) })
        }
        if (overlay == PackOverlay.Move) {
            MoveSheet(mine.filter { it.packId != selectedId }, onPick = { target ->
                submit("/v1/knowledge/packs/$selectedId/moves", JSONObject().put("target_pack_id", target).toString()) { open(PackOverlay.None) }
            }, onDismiss = { open(PackOverlay.None) })
        }
        if (overlay == PackOverlay.Copy) {
            CopySheet(copyName, { copyName = it }, onCopy = {
                submit("/v1/knowledge/packs/$selectedId/copies", "{}") { open(PackOverlay.None) }
            }, onDismiss = { open(PackOverlay.None) })
        }
        if (overlay == PackOverlay.Archive) {
            ArchiveSheet(onArchive = {
                submit("/v1/knowledge/packs/$selectedId/archive", "{}") { open(PackOverlay.None) }
            }, onDismiss = { open(PackOverlay.None) })
        }
        if (overlay == PackOverlay.Level) {
            OptionSheet("水平", filters?.levels.orEmpty().map { it.label }, level, onPick = { picked ->
                level = picked
                levelId = filters?.levels.orEmpty().firstOrNull { it.label == picked }?.id.orEmpty()
            }, onDismiss = { open(PackOverlay.None) })
        }
        if (overlay == PackOverlay.Subject) {
            OptionSheet("科目", filters?.subjects.orEmpty().map { it.label }, subject, onPick = { picked ->
                subject = picked
                subjectId = filters?.subjects.orEmpty().firstOrNull { it.label == picked }?.id.orEmpty()
            }, onDismiss = { open(PackOverlay.None) })
        }
        if (overlay == PackOverlay.School) {
            SchoolSheet(filters?.schools.orEmpty(), onPick = { school ->
                schoolId = school.id
            }, onDismiss = { open(PackOverlay.None) })
        }
        if (overlay == PackOverlay.Search && tab == PackTab.Mine && keyboard) {
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = dock)) {
                ShellKeyboard(
                    onInsert = { query += it },
                    onDelete = { if (query.isNotEmpty()) query = query.dropLast(1) },
                    onDone = { keyboard = false },
                )
            }
        }
        if (notice.isNotEmpty()) {
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = dock + 16.dp)) { PendingToast(notice) }
        }
    }
}

@Composable
private fun Header(title: String, onLive: () -> Unit, onSearch: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = ShellTone.ink, fontFamily = shellBold, fontSize = 26.sp, modifier = Modifier.weight(1f))
        CooldownChip()
        Spacer(Modifier.size(8.dp))
        LiveChip("Live", HomeArt.fabGamepad, onLive)
        Spacer(Modifier.size(8.dp))
        IconButton("⌕", onSearch)
    }
}

@Composable
private fun Tabs(tab: PackTab, onPick: (PackTab) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        TabLabel(ShellCopy.mineTab, tab == PackTab.Mine) { onPick(PackTab.Mine) }
        Spacer(Modifier.size(20.dp))
        TabLabel(ShellCopy.publicTab, tab == PackTab.Public) { onPick(PackTab.Public) }
    }
}

@Composable
private fun TabLabel(label: String, on: Boolean, onClick: () -> Unit) {
    Column(rememberQuietClick(onClick).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = if (on) ShellTone.ink else ShellTone.muted, fontFamily = shellBold, fontSize = 16.sp)
        Box(Modifier.padding(top = 6.dp).height(3.dp).width(if (on) 28.dp else 0.dp).clip(RoundedCornerShape(1.5.dp)).background(ShellTone.brand))
    }
}

@Composable
private fun DeckRow(deck: DemoDeck, onOpen: () -> Unit, onMore: () -> Unit) {
    Row(
        rememberQuietClick(onOpen)
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .fillMaxWidth()
            .height(94.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(ShellTone.white),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.padding(vertical = 24.dp).width(6.dp).height(46.dp).clip(RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp)).background(deck.bar))
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(deck.title, color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(deck.sheets, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
        }
        Box(rememberQuietClick(onMore).size(40.dp), contentAlignment = Alignment.Center) {
            Text("⋯", color = ShellTone.muted, fontSize = 20.sp)
        }
    }
}

@Composable
private fun FilterRow(level: String, subject: String, onLevel: () -> Unit, onSubject: () -> Unit, onSchool: () -> Unit) {
    Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(level, onLevel)
        FilterChip(subject, onSubject)
        FilterChip("学校", onSchool)
    }
}

@Composable
private fun OfficialBody(
    rows: List<DemoDeck>,
    onLevel: () -> Unit,
    onSubject: () -> Unit,
    onSchool: () -> Unit,
    onOpen: (String) -> Unit,
) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        Text("官方知识包", color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp, modifier = Modifier.padding(bottom = 8.dp))
        rows.forEach { deck ->
            Column(
                rememberQuietClick { onOpen(deck.packId) }.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(20.dp)).background(ShellTone.white).padding(16.dp),
            ) {
                Text(deck.title, color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(deck.sheets, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                if (deck.badges.isNotEmpty()) {
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        deck.badges.forEach { Badge(it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Badge(text: String) {
    Text(text, color = ShellTone.brand, fontFamily = shellSemi, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(ShellTone.mint).padding(horizontal = 8.dp, vertical = 4.dp))
}

@Composable
private fun EditSheet(name: String, color: Int, onName: (String) -> Unit, onColor: (Int) -> Unit, onSave: () -> Unit, onDismiss: () -> Unit) {
    val swatches = listOf(ShellTone.greenBar, ShellTone.brand, Color(0xFF2F6BFF), Color(0xFFFF8A3D), Color(0xFFE255A1), Color(0xFF20244A))
    ShellSheet(tall = false, onDismiss = onDismiss) {
        SheetTitle("编辑知识包", onDismiss)
        Text("知识包名称", color = ShellTone.muted, fontFamily = shellSemi, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        ShellSearchField(name, "知识包名称", onName)
        Text("颜色", color = ShellTone.muted, fontFamily = shellSemi, fontSize = 13.sp, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            swatches.forEachIndexed { index, tint ->
                Box(
                    rememberQuietClick { onColor(index) }
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(tint)
                        .border(if (color == index) 2.dp else 0.dp, ShellTone.ink, CircleShape),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        ShellPrimaryButton("保存", onSave)
    }
}

@Composable
private fun PackShareSheet(allowEdit: Boolean, onAllow: (Boolean) -> Unit, onShare: () -> Unit, onDismiss: () -> Unit) {
    ShellSheet(tall = true, onDismiss = onDismiss) {
        SheetTitle("分享知识包", onDismiss)
        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("分享时允许编辑", color = ShellTone.ink, fontFamily = shellSemi, fontSize = 15.sp, modifier = Modifier.weight(1f))
            ShellToggle(allowEdit, onAllow)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("复制链接", "显示二维码", "发消息", "分享到…").forEach { label ->
                Text(label, color = ShellTone.brand, fontFamily = shellSemi, fontSize = 13.sp, modifier = rememberQuietClick(onShare))
            }
        }
        Spacer(Modifier.height(12.dp))
        ShellSearchField("", "搜索好友或群组", {})
        Text("好友", color = ShellTone.muted, fontFamily = shellSemi, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
    }
}

@Composable
private fun SharePerson(name: String, sub: String, onShare: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(ShellTone.chip), contentAlignment = Alignment.Center) {
            Text(name.take(1), color = ShellTone.ink, fontFamily = shellBold)
        }
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(name, color = ShellTone.ink, fontFamily = shellBold, fontSize = 15.sp)
            if (sub.isNotEmpty()) Text(sub, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 12.sp)
        }
        Text("分享", color = ShellTone.brand, fontFamily = shellSemi, fontSize = 14.sp, modifier = rememberQuietClick(onShare))
    }
}

@Composable
private fun MoveSheet(rows: List<DemoDeck>, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    ShellSheet(tall = true, onDismiss = onDismiss) {
        SheetTitle("选择知识包", onDismiss)
        ShellSearchField(query, "搜索我的知识包", { query = it })
        Spacer(Modifier.height(8.dp))
        rows.filter { query.isBlank() || it.title.contains(query, ignoreCase = true) }.forEach { deck ->
            Text(
                deck.title,
                color = ShellTone.ink,
                fontFamily = shellSemi,
                fontSize = 16.sp,
                modifier = rememberQuietClick { onPick(deck.packId) }.fillMaxWidth().padding(vertical = 14.dp),
            )
        }
    }
}

@Composable
private fun CopySheet(name: String, onName: (String) -> Unit, onCopy: () -> Unit, onDismiss: () -> Unit) {
    ShellSheet(tall = false, onDismiss = onDismiss) {
        SheetTitle("复制知识包", onDismiss)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("在：", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 15.sp)
            Text(ShellCopy.mineTab, color = ShellTone.ink, fontFamily = shellBold, fontSize = 15.sp)
        }
        Text("知识包名称", color = ShellTone.muted, fontFamily = shellSemi, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp, bottom = 8.dp))
        ShellSearchField(name, "知识包名称", onName)
        Spacer(Modifier.height(16.dp))
        ShellPrimaryButton("复制知识包", onCopy)
    }
}

@Composable
private fun ArchiveSheet(onArchive: () -> Unit, onDismiss: () -> Unit) {
    ShellSheet(tall = false, onDismiss = onDismiss) {
        Text("归档「金字塔原理」？", color = ShellTone.ink, fontFamily = shellBold, fontSize = 18.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Text("之后不会再给你抽这组题", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 14.sp, modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp), textAlign = TextAlign.Center)
        ShellPrimaryButton("归档", onArchive)
    }
}

@Composable
private fun OptionSheet(title: String, options: List<String>, picked: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    ShellSheet(tall = true, onDismiss = onDismiss) {
        SheetTitle(title, onDismiss)
        ShellSearchField(query, "搜索", { query = it })
        Column {
            options.filter { query.isBlank() || it.contains(query) }.forEach { option ->
                ChoiceRow(option, option == picked) { onPick(option) }
            }
        }
    }
}

@Composable
private fun SchoolSheet(schools: List<CatalogSchoolOption>, onPick: (CatalogSchoolOption) -> Unit, onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val rows = schools.filter { row ->
        query.isBlank() || row.name.contains(query, ignoreCase = true) || (row.street?.contains(query, ignoreCase = true) == true)
    }
    val tints = listOf(Color(0xFF8B1E3F), Color(0xFF1F7A4D), Color(0xFF8C1D2C), Color(0xFF1B4F9C), Color(0xFFE23B2F), Color(0xFF1A3F73))
    ShellSheet(tall = true, onDismiss = onDismiss) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(ShellCopy.schoolTitle, color = ShellTone.ink, fontFamily = shellBold, fontSize = 20.sp, modifier = Modifier.weight(1f))
            Box(rememberQuietClick(onDismiss).size(32.dp), contentAlignment = Alignment.Center) {
                Text("×", color = ShellTone.ink, fontSize = 22.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        ShellSearchField(query, ShellCopy.schoolSearch, { query = it })
        Spacer(Modifier.height(8.dp))
        Column {
            rows.forEachIndexed { index, row ->
                Row(
                    rememberQuietClick { onPick(row) }.fillMaxWidth().padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(tints[index % tints.size]), contentAlignment = Alignment.Center) {
                        Text(row.name.take(1), color = ShellTone.white, fontFamily = shellBold, fontSize = 18.sp)
                    }
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(row.name, color = ShellTone.ink, fontFamily = shellBold, fontSize = 15.sp)
                        val street = row.street
                        if (!street.isNullOrEmpty()) {
                            Text(street, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
                        }
                        val mates = classmateLabel(row.classmate_count?.toInt())
                        if (mates != null) {
                            Text(mates, color = ShellTone.classmate, fontFamily = shellSemi, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}
