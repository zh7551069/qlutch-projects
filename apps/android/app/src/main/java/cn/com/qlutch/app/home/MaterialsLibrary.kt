package cn.com.qlutch.app.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
    fun request(method: String, path: String, token: String, body: String? = null): Pair<Int, String> {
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
    var extraNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var parentId by remember { mutableStateOf(packId) }
    var parentTitle by remember { mutableStateOf(packTitle) }
    var deckPickFailed by remember { mutableStateOf(false) }
    var micAsk by remember { mutableStateOf(false) }
    var micDenied by remember { mutableStateOf(false) }
    var recordState by remember { mutableStateOf("idle") }
    val micPermission = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { granted ->
        context.getSharedPreferences("qlutch_note_mic", 0).edit().putBoolean("asked", true).apply()
        if (granted && NoteRecorder.start(context)) recordState = "recording"
    }

    fun reload() {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                Triple(
                    MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/$packId/starred-cards", accessToken),
                    MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/$packId/subdecks", accessToken),
                    MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/$packId/step-courses", accessToken),
                )
            }
            if (!MaterialsLibraryRemote.ok(result.first.first) || !MaterialsLibraryRemote.ok(result.second.first) || !MaterialsLibraryRemote.ok(result.third.first)) {
                loadFailed = true
                return@launch
            }
            loadFailed = false
            starred = parseCards(result.first.second)
            subdecks = parseDecks(result.second.second)
            lessons = parseLessons(result.third.second)
        }
    }
    LaunchedEffect(packId) { reload() }

    val cardItems = cards.reversed().map { LibraryCard(it.first, it.second.ifBlank { "未命名" }, starred.any { s -> s.id == it.first }) }
    val empty = cardItems.isEmpty() && notes.isEmpty() && imports.isEmpty() && lessons.isEmpty() && subdecks.isEmpty() && starred.isEmpty()

    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 128.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (loadFailed) Text("加载失败", color = Color(0xFF0F172A), fontSize = 14.sp)
        when (screen) {
            "cards" -> {
                Text("返回", modifier = Modifier.clickable { screen = "home" })
                BasicTextField(query, { query = it }, modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE8E9EB)).padding(8.dp))
                cardItems.filter { query.isBlank() || it.title.contains(query) }.forEach { card -> CardRow(card) { menuCard = card } }
            }

            "edit" -> {
                val current = edit
                val dirty = current != null && (editStem != current.stem || editOptions != current.options || editCorrect != current.correct) && editStem.isNotBlank() && editOptions.all { it.second.isNotBlank() }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("返回", modifier = Modifier.clickable {
                        val changed = current != null && (editStem != current.stem || editOptions != current.options || editCorrect != current.correct)
                        if (changed) confirmExitEdit = true else screen = "home"
                    })
                    Text("✓", color = if (dirty) Color(0xFF0F172A) else Color(0xFFB0B4BA), modifier = Modifier.clickable(enabled = dirty) {
                        val saved = edit ?: return@clickable
                        scope.launch {
                            val payload = JSONObject().put("card_type", saved.type).put("stem", editStem)
                                .put("options", JSONArray().also { arr -> editOptions.forEach { arr.put(JSONObject().put("option_id", it.first).put("text", it.second)) } })
                                .put("correct_option_ids", JSONArray(editCorrect))
                            val res = withContext(Dispatchers.IO) {
                                MaterialsLibraryRemote.request("PUT", "/v1/knowledge/packs/$packId/practice-cards/" + saved.id, accessToken, payload.toString())
                            }
                            if (MaterialsLibraryRemote.ok(res.first)) { screen = "home"; reload() }
                        }
                    })
                }
                Text("Edit card")
                if (current?.type == "single_choice") {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Card text", modifier = Modifier.clickable { editMode = "text" })
                        Text("Multiple choice", modifier = Modifier.clickable { editMode = "choice" })
                    }
                }
                Text("Front")
                BasicTextField(editStem, { editStem = it }, modifier = Modifier.fillMaxWidth().padding(8.dp))
                if (current?.type == "single_choice" && editMode == "text") {
                    Text("Back")
                    val correctId = editCorrect.firstOrNull()
                    val back = editOptions.firstOrNull { it.first == correctId }?.second ?: ""
                    BasicTextField(back, { value ->
                        editOptions = editOptions.map { if (it.first == correctId) it.first to value else it }
                    }, modifier = Modifier.fillMaxWidth().padding(8.dp))
                } else if (current?.type == "true_false") {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        editOptions.forEach { option ->
                            val on = option.first in editCorrect
                            Text(option.second + if (on) " ✓" else "", modifier = Modifier.clickable { editCorrect = listOf(option.first) }.padding(8.dp))
                        }
                    }
                } else {
                    if (current?.type == "multiple_choice") {
                        Text("Does apply")
                        editOptions.filter { it.first in editCorrect }.forEach { option ->
                            Row {
                                Text("−", modifier = Modifier.clickable(enabled = editOptions.size > 2) { editOptions = editOptions.filter { it.first != option.first }; editCorrect = editCorrect.filter { it != option.first } })
                                BasicTextField(option.second, { value -> editOptions = editOptions.map { if (it.first == option.first) it.first to value else it } }, modifier = Modifier.weight(1f).padding(6.dp))
                            }
                        }
                        Text("Doesn't apply")
                        editOptions.filter { it.first !in editCorrect }.forEach { option ->
                            Row {
                                Text("−", modifier = Modifier.clickable(enabled = editOptions.size > 2) { editOptions = editOptions.filter { it.first != option.first } })
                                BasicTextField(option.second, { value -> editOptions = editOptions.map { if (it.first == option.first) it.first to value else it } }, modifier = Modifier.weight(1f).padding(6.dp))
                            }
                        }
                    } else {
                        editOptions.forEach { option ->
                            Row {
                                Text("−", modifier = Modifier.clickable(enabled = editOptions.size > 2) {
                                    editOptions = editOptions.filter { it.first != option.first }
                                    editCorrect = editCorrect.filter { it != option.first }
                                })
                                BasicTextField(option.second, { value -> editOptions = editOptions.map { if (it.first == option.first) it.first to value else it } }, modifier = Modifier.weight(1f).padding(6.dp))
                                if (option.first in editCorrect) Text("✓")
                            }
                        }
                    }
                    val canAdd = editStem.isNotBlank() && editOptions.all { it.second.isNotBlank() }
                    Text("Add option", color = if (canAdd) Color(0xFF0F172A) else Color(0xFFB0B4BA), modifier = Modifier.clickable(enabled = canAdd) {
                        editOptions = editOptions + (("opt_" + (editOptions.size + 1)) to "")
                    })
                }
            }
            "move" -> {
                Text("返回", modifier = Modifier.clickable { screen = "home"; selected = emptySet() })
                Text("Move cards")
                decks.filter { it.id != packId }.forEach { deck ->
                    val mark = if (deck.parent.isNotBlank()) "子 " else ""
                    Text(mark + deck.title, modifier = Modifier.fillMaxWidth().clickable {
                        scope.launch {
                            val payload = JSONObject().put("card_ids", JSONArray(selected.toList())).put("target_pack_id", deck.id)
                            val res = withContext(Dispatchers.IO) {
                                MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs/$packId/practice-cards/moves", accessToken, payload.toString())
                            }
                            if (MaterialsLibraryRemote.ok(res.first)) { screen = "home"; selected = emptySet(); reload() }
                        }
                    }.padding(8.dp))
                }
            }
            "delete" -> {
                Text("返回", modifier = Modifier.clickable { screen = "home"; selected = emptySet() })
                Text("Delete cards")
                Text("Select all", modifier = Modifier.clickable { selected = cardItems.map { it.id }.toSet() })
                cardItems.forEach { card ->
                    val on = card.id in selected
                    Text((if (on) "✓ " else "") + card.title, modifier = Modifier.clickable {
                        selected = if (on) selected - card.id else selected + card.id
                    }.padding(6.dp))
                }
                Text("Delete", color = Color.Red, modifier = Modifier.clickable {
                    scope.launch {
                        val payload = JSONObject().put("card_ids", JSONArray(selected.toList()))
                        val res = withContext(Dispatchers.IO) {
                            MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs/$packId/practice-cards/deletes", accessToken, payload.toString())
                        }
                        if (MaterialsLibraryRemote.ok(res.first)) { screen = "home"; selected = emptySet(); reload() }
                    }
                })
            }
            "note" -> {
                Text("返回", modifier = Modifier.clickable { screen = "home"; note = null })
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Study", modifier = Modifier.clickable { onOpenCourse("") })
                    Text("分享", modifier = Modifier.clickable { ShareFlowCenter.openPackShare(SharePackRequest(packTitle, "", packId)) })
                    Text("更多", modifier = Modifier.clickable { confirmDeleteNote = true })
                }
                Text(noteText)
                if (recordState == "idle") {
                    Text("麦克风", modifier = Modifier.clickable {
                        val granted = androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            if (NoteRecorder.start(context)) recordState = "recording"
                        } else {
                            val asked = context.getSharedPreferences("qlutch_note_mic", 0).getBoolean("asked", false)
                            micDenied = asked
                            micAsk = true
                        }
                    })
                } else {
                    Row(Modifier.fillMaxWidth().height(108.dp).clip(RoundedCornerShape(28.dp)).background(Color(0xFF0F172A)).padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        if (recordState == "paused") {
                            Text("麦克风", color = Color.White, modifier = Modifier.clickable {
                                NoteRecorder.resume()
                                recordState = "recording"
                            })
                            Text("删除", color = Color.Red, modifier = Modifier.clickable {
                                NoteRecorder.discard()
                                recordState = "idle"
                            })
                        } else {
                            Text("暂停", color = Color.White, modifier = Modifier.clickable {
                                NoteRecorder.pause()
                                recordState = "paused"
                            })
                        }
                        Text("Generate notes", color = if (recordState == "paused") Color(0xFF0F172A) else Color(0xFFB0B4BA), modifier = Modifier.clickable(enabled = recordState == "paused") {
                            val noteId = note?.material_id ?: return@clickable
                            NoteRecorder.stop()
                            val file = NoteRecorder.file ?: return@clickable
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
                        })
                    }
                }
                Text("AI 润色", modifier = Modifier.clickable {
                    val id = note?.material_id ?: return@clickable
                    scope.launch {
                        val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("POST", "/v1/knowledge/materials/$id/polish", accessToken, "{}") }
                        if (MaterialsLibraryRemote.ok(res.first)) noteText = JSONObject(res.second).optString("text", noteText)
                        else TopToastCenter.show("AI润色失败，请重试", TopToastKind.Error)
                    }
                })
            }
            "pick-parent" -> {
                Text("返回", modifier = Modifier.clickable { screen = "subdeck" })
                Text("Select deck", fontSize = 17.sp, color = Color(0xFF101628))
                if (deckPickFailed) Text("加载失败")
                else decks.forEach { deck ->
                    val mark = if (deck.parent.isNotBlank()) "子 " else ""
                    Text(mark + deck.title, modifier = Modifier.fillMaxWidth().clickable {
                        parentId = deck.id
                        parentTitle = deck.title
                        screen = "subdeck"
                    }.padding(8.dp))
                }
            }
            "subdeck" -> {
                Text("返回", modifier = Modifier.clickable { screen = "home" })
                Text("Add subdeck", color = Color(0xFF121726), fontSize = 17.sp)
                Text("Deck name", color = Color(0xFF737A8C), fontSize = 15.sp)
                BasicTextField(subdeckName, { subdeckName = it }, modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE2E5EC)).padding(8.dp))
                extraNames.forEachIndexed { index, value ->
                    BasicTextField(value, { next -> extraNames = extraNames.toMutableList().also { it[index] = next } }, modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE2E5EC)).padding(8.dp))
                }
                val anotherOn = subdeckName.isNotBlank() && extraNames.all { it.isNotBlank() }
                Text("Add another", color = if (anotherOn) Color(0xFF0F172A) else Color(0xFFB0B4BA), modifier = Modifier.clickable(enabled = anotherOn) { extraNames = extraNames + "" })
                Text("In: $parentTitle", color = Color(0xFF737A8C), fontSize = 15.sp, modifier = Modifier.clickable {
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
                })
                val canAdd = subdeckName.isNotBlank() && extraNames.all { it.isNotBlank() }
                Text("Add deck", color = if (canAdd) Color(0xFF0F172A) else Color(0xFFB0B4BA), modifier = Modifier.clickable(enabled = canAdd) {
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
                })
            }
            else -> {
                if (loadFailed && empty) {
                    Text("加载失败")
                } else if (!empty) {
                    Column(Modifier.fillMaxWidth().height(83.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFFB3B3B3)).clickable {
                        ShareFlowCenter.openPackShare(SharePackRequest(packTitle, "", packId))
                    }.padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.Center) {
                        Text("Share deck → earn coins", color = Color(0xFF0D121F), fontSize = 16.sp)
                        Text("+250 coins per save", color = Color(0xFF464E5C), fontSize = 14.sp)
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Shortcut("Add import") { importStart = "import"; importOpen = true }
                        Shortcut("Add notes") { importStart = "notes"; importOpen = true }
                        Shortcut("Add a lesson") {
                            context.startActivity(AiChatActivity.intent(context).putExtra(AiChatActivity.EXTRA_PACK_ID, packId).putExtra(AiChatActivity.EXTRA_SELECT_STEP, true).putExtra(AiChatActivity.EXTRA_SHOW_REGEN, lessons.isNotEmpty()))
                        }
                        Shortcut("Add a subdeck") { screen = "subdeck" }
                    }
                } else {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Shortcut("Add import") { importStart = "import"; importOpen = true }
                        Shortcut("Add PDF") { importStart = "pdf"; importOpen = true }
                        Shortcut("Add notes") { importStart = "notes"; importOpen = true }
                        Shortcut("Add a lesson") {
                            context.startActivity(AiChatActivity.intent(context).putExtra(AiChatActivity.EXTRA_PACK_ID, packId).putExtra(AiChatActivity.EXTRA_SELECT_STEP, true).putExtra(AiChatActivity.EXTRA_SHOW_REGEN, false))
                        }
                    }
                }
                if (starred.isNotEmpty()) {
                    Text("Study starred cards", modifier = Modifier.clickable { onStudy() }.padding(8.dp))
                    Text("Starred cards (" + starred.size + ")")
                    starred.forEach { CardRow(it) { menuCard = it } }
                }
                if (cardItems.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Cards (" + cardItems.size + ")")
                        Text("View all", modifier = Modifier.clickable { screen = "cards" })
                    }
                    cardItems.take(3).forEach { CardRow(it) { menuCard = it } }
                }
                if (notes.isNotEmpty()) {
                    Text("Notes (" + notes.size + ")")
                    notes.forEach { item ->
                        Text(item.filename?.takeIf { it.isNotBlank() } ?: "未命名", modifier = Modifier.fillMaxWidth().clickable {
                            note = item
                            screen = "note"
                            scope.launch {
                                val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("GET", "/v1/knowledge/materials/" + item.material_id + "/text", accessToken) }
                                if (MaterialsLibraryRemote.ok(res.first)) noteText = JSONObject(res.second).optString("text")
                                else { noteText = ""; TopToastCenter.show("加载失败", TopToastKind.Error) }
                            }
                        }.padding(8.dp))
                    }
                }
                if (imports.isNotEmpty()) {
                    Text("Imports (" + imports.size + ")")
                    imports.forEach { item -> Text(item.filename?.takeIf { it.isNotBlank() } ?: item.content_type, modifier = Modifier.clickable { importStart = "import"; importOpen = true }.padding(8.dp)) }
                }
                if (lessons.isNotEmpty()) {
                    Text("Lessons (" + lessons.size + ")")
                    lessons.forEach { lesson -> Text(lesson.title.ifBlank { "未命名" }, modifier = Modifier.clickable { onOpenCourse(lesson.nodeId) }.padding(8.dp)) }
                }
                if (subdecks.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Subdecks")
                        Text("+", modifier = Modifier.clickable { screen = "subdeck" })
                    }
                    subdecks.forEach { deck ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(deck.title, modifier = Modifier.clickable { onOpenPack(deck.id) }.padding(8.dp))
                            Text("更多", modifier = Modifier.clickable { menuDeck = deck }.padding(8.dp))
                        }
                    }
                }
            }
        }
    }

    menuCard?.let { card ->
        Column(Modifier.fillMaxWidth().background(Color.White).padding(16.dp)) {
            Text(if (card.starred) "取消收藏" else "收藏", modifier = Modifier.clickable {
                scope.launch {
                    val method = if (card.starred) "DELETE" else "PUT"
                    val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request(method, "/v1/knowledge/packs/$packId/practice-cards/" + card.id + "/star", accessToken) }
                    menuCard = null
                    if (MaterialsLibraryRemote.ok(res.first)) reload()
                }
            }.padding(8.dp))
            Text("编辑", modifier = Modifier.clickable {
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
            }.padding(8.dp))
            Text("分享", modifier = Modifier.clickable { menuCard = null; ShareFlowCenter.openPackShare(SharePackRequest(packTitle, "", packId)) }.padding(8.dp))
            Text("移动", modifier = Modifier.clickable {
                selected = setOf(card.id)
                menuCard = null
                screen = "move"
                scope.launch {
                    val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("GET", "/v1/knowledge/deck-targets", accessToken) }
                    decks = if (MaterialsLibraryRemote.ok(res.first)) parseDecks(res.second) else emptyList()
                }
            }.padding(8.dp))
            Text("删除", modifier = Modifier.clickable { selected = setOf(card.id); menuCard = null; screen = "delete" }.padding(8.dp))
            Text("关闭", modifier = Modifier.clickable { menuCard = null }.padding(8.dp))
        }
    }

    menuDeck?.let { deck ->
        Column(Modifier.fillMaxWidth().background(Color.White).padding(16.dp)) {
            Text("编辑", modifier = Modifier.clickable { deckEdit = deck; deckEditName = deck.title; menuDeck = null }.padding(8.dp))
            Text("分享", modifier = Modifier.clickable { menuDeck = null; ShareFlowCenter.openPackShare(SharePackRequest(deck.title, "", deck.id)) }.padding(8.dp))
            Text("移动", modifier = Modifier.clickable { deckMove = deck; menuDeck = null }.padding(8.dp))
            Text("复制", modifier = Modifier.clickable {
                menuDeck = null
                scope.launch {
                    val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs/" + deck.id + "/copies", accessToken, "{}") }
                    if (MaterialsLibraryRemote.ok(res.first)) reload() else TopToastCenter.show("复制失败", TopToastKind.Error)
                }
            }.padding(8.dp))
            Text("归档", modifier = Modifier.clickable {
                menuDeck = null
                scope.launch {
                    val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs/" + deck.id + "/archive", accessToken, "{}") }
                    if (MaterialsLibraryRemote.ok(res.first)) reload() else TopToastCenter.show("归档失败", TopToastKind.Error)
                }
            }.padding(8.dp))
            Text("关闭", modifier = Modifier.clickable { menuDeck = null }.padding(8.dp))
        }
    }

    deckEdit?.let { deck ->
        Column(Modifier.fillMaxWidth().background(Color.White).padding(16.dp)) {
            BasicTextField(deckEditName, { deckEditName = it }, modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE8E9EB)).padding(8.dp))
            Text("保存", modifier = Modifier.clickable {
                scope.launch {
                    val body = JSONObject().put("title", deckEditName.trim()).toString()
                    val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("PATCH", "/v1/knowledge/packs/" + deck.id, accessToken, body) }
                    if (MaterialsLibraryRemote.ok(res.first)) { deckEdit = null; reload() }
                }
            })
            Text("关闭", modifier = Modifier.clickable { deckEdit = null })
        }
    }
    deckMove?.let { deck ->
        Column(Modifier.fillMaxWidth().background(Color.White).padding(16.dp)) {
            Text("移动")
            decks.filter { it.id != deck.id }.forEach { target ->
                val mark = if (target.parent.isNotBlank()) "子 " else ""
                Text(mark + target.title, modifier = Modifier.clickable {
                    scope.launch {
                        val body = JSONObject().put("target_pack_id", target.id).toString()
                        val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs/" + deck.id + "/moves", accessToken, body) }
                        if (MaterialsLibraryRemote.ok(res.first)) { deckMove = null; reload() }
                    }
                }.padding(8.dp))
            }
            Text("关闭", modifier = Modifier.clickable { deckMove = null })
        }
    }
    if (importOpen) {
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
                if (MaterialsLibraryRemote.ok(res.first)) { screen = "home"; note = null; reload() }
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
private fun Shortcut(label: String, onClick: () -> Unit) {
    Box(Modifier.width(157.dp).height(125.dp).clip(RoundedCornerShape(22.dp)).background(Color.White).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(label, color = Color(0xFF0F172A), fontSize = 15.sp)
    }
}

@Composable
private fun CardRow(card: LibraryCard, onMore: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).border(1.dp, Color(0xFFE2E5EC), RoundedCornerShape(16.dp)).padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(card.title, modifier = Modifier.weight(1f), color = Color(0xFF0F172A), fontSize = 15.sp)
        Text("更多", modifier = Modifier.clickable(onClick = onMore))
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
