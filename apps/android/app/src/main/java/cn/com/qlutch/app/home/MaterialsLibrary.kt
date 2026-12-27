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
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var starred by remember { mutableStateOf<List<LibraryCard>>(emptyList()) }
    var subdecks by remember { mutableStateOf<List<LibraryDeck>>(emptyList()) }
    var lessons by remember { mutableStateOf<List<LibraryLesson>>(emptyList()) }
    var loadFailed by remember { mutableStateOf(false) }
    var menuCard by remember { mutableStateOf<LibraryCard?>(null) }
    var screen by remember { mutableStateOf("home") }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var edit by remember { mutableStateOf<LibraryCardDetail?>(null) }
    var editStem by remember { mutableStateOf("") }
    var note by remember { mutableStateOf<KnowledgeMaterialItem?>(null) }
    var noteText by remember { mutableStateOf("") }
    var confirmDeleteNote by remember { mutableStateOf(false) }
    var confirmExitEdit by remember { mutableStateOf(false) }
    var decks by remember { mutableStateOf<List<LibraryDeck>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var magic by remember { mutableStateOf(false) }
    var paste by remember { mutableStateOf(false) }
    var pasteText by remember { mutableStateOf("") }
    var subdeckName by remember { mutableStateOf("") }
    var micAsk by remember { mutableStateOf(false) }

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
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("返回", modifier = Modifier.clickable {
                        if (edit != null && editStem != edit!!.stem) confirmExitEdit = true else screen = "home"
                    })
                    val dirty = edit != null && editStem != edit!!.stem && editStem.isNotBlank()
                    Text("✓", color = if (dirty) Color(0xFF0F172A) else Color(0xFFB0B4BA), modifier = Modifier.clickable(enabled = dirty) {
                        val current = edit ?: return@clickable
                        scope.launch {
                            val payload = JSONObject().put("card_type", current.type).put("stem", editStem)
                                .put("options", JSONArray().also { arr -> current.options.forEach { arr.put(JSONObject().put("option_id", it.first).put("text", it.second)) } })
                                .put("correct_option_ids", JSONArray(current.correct))
                            val res = withContext(Dispatchers.IO) {
                                MaterialsLibraryRemote.request("PUT", "/v1/knowledge/packs/$packId/practice-cards/" + current.id, accessToken, payload.toString())
                            }
                            if (MaterialsLibraryRemote.ok(res.first)) { screen = "home"; reload() }
                        }
                    })
                }
                BasicTextField(editStem, { editStem = it }, modifier = Modifier.fillMaxWidth().padding(8.dp))
                edit?.options?.forEach { Text(it.second) }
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
                    Text("Study")
                    Text("分享", modifier = Modifier.clickable { ShareFlowCenter.openPackShare(SharePackRequest(packTitle, "", packId)) })
                    Text("更多", modifier = Modifier.clickable { confirmDeleteNote = true })
                }
                Text(noteText)
                Text("麦克风", modifier = Modifier.clickable { micAsk = true })
                Text("AI 润色", modifier = Modifier.clickable {
                    val id = note?.material_id ?: return@clickable
                    scope.launch {
                        val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("POST", "/v1/knowledge/materials/$id/polish", accessToken, "{}") }
                        if (MaterialsLibraryRemote.ok(res.first)) noteText = JSONObject(res.second).optString("text", noteText)
                        else TopToastCenter.show("AI润色失败，请重试", TopToastKind.Error)
                    }
                })
            }
            "subdeck" -> {
                Text("返回", modifier = Modifier.clickable { screen = "home" })
                Text("Add subdeck")
                BasicTextField(subdeckName, { subdeckName = it }, modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE8E9EB)).padding(8.dp))
                Text("In: $packTitle")
                val canAdd = subdeckName.isNotBlank()
                Text("Add deck", color = if (canAdd) Color(0xFF0F172A) else Color(0xFFB0B4BA), modifier = Modifier.clickable(enabled = canAdd) {
                    scope.launch {
                        val payload = JSONObject().put("title", subdeckName.trim()).put("parent_pack_id", packId)
                        val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs", accessToken, payload.toString()) }
                        if (MaterialsLibraryRemote.ok(res.first)) { subdeckName = ""; screen = "home"; reload() }
                    }
                })
            }
            else -> {
                if (!empty) {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).clickable {
                        ShareFlowCenter.openPackShare(SharePackRequest(packTitle, "", packId))
                    }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Share deck → earn coins", color = Color(0xFF0F172A), fontSize = 14.sp)
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Shortcut("Add import") { magic = true }
                        Shortcut("Add notes") { paste = true }
                        Shortcut("Add a lesson") {
                            context.startActivity(AiChatActivity.intent(context).putExtra(AiChatActivity.EXTRA_PACK_ID, packId).putExtra(AiChatActivity.EXTRA_SELECT_STEP, true).putExtra(AiChatActivity.EXTRA_SHOW_REGEN, lessons.isNotEmpty()))
                        }
                        Shortcut("Add a subdeck") { screen = "subdeck" }
                    }
                } else {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Shortcut("Add import") { magic = true }
                        Shortcut("Add PDF") { magic = true }
                        Shortcut("Add notes") { paste = true }
                        Shortcut("Add a lesson") {
                            context.startActivity(AiChatActivity.intent(context).putExtra(AiChatActivity.EXTRA_PACK_ID, packId).putExtra(AiChatActivity.EXTRA_SELECT_STEP, true).putExtra(AiChatActivity.EXTRA_SHOW_REGEN, false))
                        }
                    }
                }
                if (starred.isNotEmpty()) {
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
                    imports.forEach { item -> Text(item.filename?.takeIf { it.isNotBlank() } ?: item.content_type, modifier = Modifier.clickable { magic = true }.padding(8.dp)) }
                }
                if (lessons.isNotEmpty()) {
                    Text("Lessons (" + lessons.size + ")")
                    lessons.forEach { lesson -> Text(lesson.title.ifBlank { "未命名" }, modifier = Modifier.padding(8.dp)) }
                }
                if (subdecks.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Subdecks")
                        Text("+", modifier = Modifier.clickable { screen = "subdeck" })
                    }
                    subdecks.forEach { deck -> Text(deck.title, modifier = Modifier.padding(8.dp)) }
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
                    screen = "edit"
                }
            }.padding(8.dp))
            Text("分享", modifier = Modifier.clickable { menuCard = null; ShareFlowCenter.openPackShare(SharePackRequest(packTitle, "", packId)) }.padding(8.dp))
            Text("移动", modifier = Modifier.clickable {
                selected = setOf(card.id)
                menuCard = null
                screen = "move"
                scope.launch {
                    val res = withContext(Dispatchers.IO) { MaterialsLibraryRemote.request("GET", "/v1/knowledge/catalog/mine", accessToken) }
                    decks = if (MaterialsLibraryRemote.ok(res.first)) parseDecks(res.second) else emptyList()
                }
            }.padding(8.dp))
            Text("删除", modifier = Modifier.clickable { selected = setOf(card.id); menuCard = null; screen = "delete" }.padding(8.dp))
            Text("关闭", modifier = Modifier.clickable { menuCard = null }.padding(8.dp))
        }
    }
    if (magic) {
        Column(Modifier.fillMaxWidth().background(Color.White).padding(16.dp)) {
            Text("Magic Import")
            Text("拍照")
            Text("PDF")
            Text("笔记", modifier = Modifier.clickable { magic = false; paste = true })
            Text("关闭", modifier = Modifier.clickable { magic = false })
        }
    }
    if (paste) {
        Column(Modifier.fillMaxWidth().background(Color.White).padding(16.dp)) {
            Text("Import from notes")
            BasicTextField(pasteText, { pasteText = it }, modifier = Modifier.fillMaxWidth().height(120.dp).border(1.dp, Color(0xFFE8E9EB)))
            Text("Continue", modifier = Modifier.clickable { paste = false })
            Text("关闭", modifier = Modifier.clickable { paste = false; pasteText = "" })
        }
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
    if (micAsk) {
        PublicConfirmDialog(title = "", message = "Qlutch 需要使用麦克风来录制音频。", topLabel = "继续", bottomLabel = "暂不", onTop = { micAsk = false }, onBottom = { micAsk = false }, onDismiss = { micAsk = false }, scale = scale)
    }
}

@Composable
private fun Shortcut(label: String, onClick: () -> Unit) {
    Box(Modifier.width(108.dp).height(88.dp).clip(RoundedCornerShape(16.dp)).background(Color.White).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(label, fontSize = 13.sp)
    }
}

@Composable
private fun CardRow(card: LibraryCard, onMore: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(card.title, modifier = Modifier.weight(1f))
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
