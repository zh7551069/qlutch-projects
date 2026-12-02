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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.qlutch.app.home.HomeArt
import dev.qlutch.app.home.HomeDockMetrics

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
private data class DemoDeck(val title: String, val sheets: String, val bar: Color, val packId: String?)

private val mineDecks = listOf(
    DemoDeck("金字塔原理", "71 张", ShellTone.greenBar, null),
    DemoDeck("Agent as Tool Architecture", "105 张", ShellTone.brand, null),
)

private val officialDecks = listOf(
    DemoDeck("AP 生物", "4,185 张", Color(0xFF3CB44B), null),
    DemoDeck("IB 生物", "7,772 张", Color(0xFF2F6BFF), null),
    DemoDeck("Highers 生物", "1,645 张", Color(0xFF7C5CFF), null),
    DemoDeck("海洋生物", "1,109 张", Color(0xFF1AA6B7), null),
)

private val scienceChips = listOf("生物", "化学", "物理", "数学", "计算机")
private val levels = listOf("AP 课程", "大学", "其他")
private val subjects = listOf("会计", "古代史", "阿拉伯语", "艺术与设计", "孟加拉语", "生物", "商业", "化学", "中文")

private val packPlusRows = listOf(
    ShellCopy.cardCreate to ShellCopy.cardCreateSub,
    ShellCopy.noteCreate to ShellCopy.noteCreateSub,
    ShellCopy.packCreate to ShellCopy.packCreateSub,
)

@Composable
internal fun PackHomePage(bottomInset: Dp, onLive: () -> Unit, onOpenPack: (String) -> Unit) {
    var tab by rememberSaveable { mutableStateOf(PackTab.Mine) }
    var overlay by rememberSaveable { mutableStateOf(PackOverlay.None) }
    var query by rememberSaveable { mutableStateOf("") }
    var keyboard by rememberSaveable { mutableStateOf(true) }
    var level by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf("") }
    var official by rememberSaveable { mutableStateOf(false) }
    var editName by rememberSaveable { mutableStateOf("金字塔原理") }
    var editColor by rememberSaveable { mutableStateOf(0) }
    var copyName by rememberSaveable { mutableStateOf("「金字塔原理」副本") }
    var notice by rememberSaveable { mutableStateOf(false) }
    val dock = HomeDockMetrics.footerHeight + bottomInset
    val categories = publicGroups()

    fun pending() {
        notice = true
    }

    fun open(next: PackOverlay) {
        notice = false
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
                Header(if (official && tab == PackTab.Public) "生物" else ShellCopy.packTitle, onLive) {
                    if (tab == PackTab.Mine) {
                        keyboard = true
                        open(PackOverlay.Search)
                    } else {
                        pending()
                    }
                }
            }
            Tabs(tab) { next ->
                tab = next
                if (next == PackTab.Public) open(PackOverlay.None)
            }
            if (tab == PackTab.Mine) {
                val shown = mineDecks.filter { query.isBlank() || overlay != PackOverlay.Search || it.title.contains(query, ignoreCase = true) }
                shown.forEach { deck ->
                    DeckRow(deck, onOpen = {
                        val id = deck.packId
                        if (!id.isNullOrEmpty()) onOpenPack(id) else pending()
                    }, onMore = { open(PackOverlay.Menu) })
                }
            } else if (official) {
                OfficialBody(
                    onLevel = { open(PackOverlay.Level) },
                    onSubject = { open(PackOverlay.Subject) },
                    onSchool = { open(PackOverlay.School) },
                )
            } else {
                FilterRow(
                    level = level.ifBlank { "水平" },
                    subject = subject.ifBlank { "科目" },
                    onLevel = { open(PackOverlay.Level) },
                    onSubject = { open(PackOverlay.Subject) },
                    onSchool = { open(PackOverlay.School) },
                )
                categories.forEach { (title, chips) ->
                    Text(title, color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp, modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp))
                    Row(Modifier.padding(horizontal = 16.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        chips.forEach { chip ->
                            Box(
                                Modifier.clip(RoundedCornerShape(16.dp)).background(ShellTone.white).border(1.5.dp, ShellTone.line, RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                            ) { Text(chip, color = ShellTone.ink, fontFamily = shellSemi, fontSize = 14.sp) }
                        }
                    }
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
                    PlusMenu(packPlusRows) { pending() }
                }
            }
        }
        if (overlay == PackOverlay.Edit) {
            EditSheet(editName, editColor, { editName = it }, { editColor = it }, onSave = { pending() }, onDismiss = { open(PackOverlay.None) })
        }
        if (overlay == PackOverlay.Share) {
            PackShareSheet(onPending = { pending() }, onDismiss = { open(PackOverlay.None) })
        }
        if (overlay == PackOverlay.Move) {
            MoveSheet(onPending = { pending() }, onDismiss = { open(PackOverlay.None) })
        }
        if (overlay == PackOverlay.Copy) {
            CopySheet(copyName, { copyName = it }, onCopy = { pending() }, onDismiss = { open(PackOverlay.None) })
        }
        if (overlay == PackOverlay.Archive) {
            ArchiveSheet(onArchive = { pending() }, onDismiss = { open(PackOverlay.None) })
        }
        if (overlay == PackOverlay.Level) {
            OptionSheet("水平", levels, level, onPick = { level = it }, onDismiss = { open(PackOverlay.None) })
        }
        if (overlay == PackOverlay.Subject) {
            OptionSheet("科目", subjects, subject, onPick = { picked ->
                subject = picked
                official = picked == "生物"
            }, onDismiss = { open(PackOverlay.None) })
        }
        if (overlay == PackOverlay.School) {
            SchoolSheet(onDismiss = { open(PackOverlay.None) })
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
        if (notice) {
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = dock + 16.dp)) { PendingToast() }
        }
    }
}

private fun publicGroups(): List<Pair<String, List<String>>> = listOf(
    "科学" to scienceChips,
    "人文" to emptyList(),
)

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
            Text(deck.title, color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp)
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
private fun OfficialBody(onLevel: () -> Unit, onSubject: () -> Unit, onSchool: () -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        FilterRow("水平", "科目", onLevel, onSubject, onSchool)
        Text("官方知识包", color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp, modifier = Modifier.padding(bottom = 8.dp))
        officialDecks.forEach { deck ->
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(20.dp)).background(ShellTone.white).padding(16.dp)) {
                Text(deck.title, color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp)
                Text(deck.sheets, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Badge("官方")
                    Badge("生物")
                    if (deck.title == "AP 生物") Badge("ap-biology")
                    if (deck.title == "IB 生物") Badge("IB")
                    if (deck.title == "IB 生物" || deck.title == "Highers 生物") Badge("+1")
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
private fun PackShareSheet(onPending: () -> Unit, onDismiss: () -> Unit) {
    ShellSheet(tall = true, onDismiss = onDismiss) {
        SheetTitle("分享知识包", onDismiss)
        Text("金字塔原理", color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp)
        Text("71 张", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("分享时允许编辑", color = ShellTone.ink, fontFamily = shellSemi, fontSize = 15.sp, modifier = Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("复制链接", "显示二维码", "发消息", "分享到…").forEach { label ->
                Text(label, color = ShellTone.brand, fontFamily = shellSemi, fontSize = 13.sp, modifier = rememberQuietClick(onPending))
            }
        }
        Spacer(Modifier.height(12.dp))
        ShellSearchField("", "搜索好友或群组", {})
        Text("好友", color = ShellTone.muted, fontFamily = shellSemi, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
        listOf("林小夏" to "", "阿哲" to "").forEach { (name, _) ->
            SharePerson(name, "", onPending)
        }
        Text("通讯录", color = ShellTone.muted, fontFamily = shellSemi, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
        SharePerson("小周", "7 位共同好友", onPending)
        SharePerson("陈默", "", onPending)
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
private fun MoveSheet(onPending: () -> Unit, onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    ShellSheet(tall = true, onDismiss = onDismiss) {
        SheetTitle("选择知识包", onDismiss)
        ShellSearchField(query, "搜索我的知识包", { query = it })
        Spacer(Modifier.height(8.dp))
        Text(
            "Agent as Tool Architecture",
            color = ShellTone.ink,
            fontFamily = shellSemi,
            fontSize = 16.sp,
            modifier = rememberQuietClick(onPending).fillMaxWidth().padding(vertical = 14.dp),
        )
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
private fun SchoolSheet(onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val rows = schoolRows().filter { row ->
        query.isBlank() || row.name.contains(query, ignoreCase = true) || (row.street?.contains(query, ignoreCase = true) == true)
    }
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
            rows.forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(row.tint), contentAlignment = Alignment.Center) {
                        Text(row.mark, color = ShellTone.white, fontFamily = shellBold, fontSize = 18.sp)
                    }
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(row.name, color = ShellTone.ink, fontFamily = shellBold, fontSize = 15.sp)
                        val street = row.street
                        if (!street.isNullOrEmpty()) {
                            Text(street, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
                        }
                        val mates = classmateLabel(row.classmates)
                        if (mates != null) {
                            Text(mates, color = ShellTone.classmate, fontFamily = shellSemi, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}
