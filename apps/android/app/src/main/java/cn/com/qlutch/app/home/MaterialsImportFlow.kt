
package cn.com.qlutch.app.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import cn.com.qlutch.app.ApiConfig
import cn.com.qlutch.app.ui.TopToastCenter
import cn.com.qlutch.app.ui.TopToastKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.util.UUID

internal object ImportDraft {
    var sources by mutableStateOf<List<ImportSource>>(emptyList())
    var resumeSave by mutableStateOf(false)
    var targetId by mutableStateOf("")
    var targetTitle by mutableStateOf("")
}

internal data class ImportSource(
    val kind: String,
    val name: String,
    val contentType: String,
    val bytes: ByteArray,
    val source: String,
)

internal object ImportResultCenter {
    var token by mutableStateOf("")
    var currentPackId by mutableStateOf("")
    var currentPackTitle by mutableStateOf("")
    var fileName by mutableStateOf("")
    var jobIds by mutableStateOf<List<String>>(emptyList())
    var steps by mutableStateOf<List<String>>(emptyList())
    var cardCount by mutableStateOf<Int?>(null)
    var phase by mutableStateOf("idle")
    var visible by mutableStateOf(false)
    var dismissed by mutableStateOf(false)
    var leftPage by mutableStateOf(false)
    var quizPackId by mutableStateOf("")

    fun start(token: String, packId: String, packTitle: String, fileName: String, jobs: List<String>) {
        this.token = token
        currentPackId = packId
        currentPackTitle = packTitle
        this.fileName = fileName
        jobIds = jobs
        steps = listOf("正在整理知识点…")
        cardCount = null
        phase = "thinking"
        visible = true
        dismissed = false
        leftPage = false
    }

    fun closeDialog() {
        visible = false
        dismissed = true
    }
}

@Composable
internal fun ImportResultHost(onStartQuiz: (String) -> Unit) {
    val phase = ImportResultCenter.phase
    LaunchedEffect(ImportResultCenter.jobIds, phase) {
        if (phase != "thinking" || ImportResultCenter.jobIds.isEmpty()) return@LaunchedEffect
        while (ImportResultCenter.phase == "thinking") {
            val snapshot = withContext(Dispatchers.IO) { pollJobs(ImportResultCenter.token, ImportResultCenter.jobIds) }
            if (snapshot.steps.isNotEmpty()) ImportResultCenter.steps = snapshot.steps
            if (snapshot.failed) {
                val foreground = !ImportResultCenter.dismissed && !ImportResultCenter.leftPage && ImportResultCenter.visible
                ImportResultCenter.phase = "failed"
                if (foreground) {
                    ImportResultCenter.visible = false
                    TopToastCenter.show("生成失败", TopToastKind.Error)
                } else {
                    ImportResultCenter.visible = true
                }
                break
            }
            if (snapshot.done) {
                ImportResultCenter.cardCount = snapshot.cards
                ImportResultCenter.phase = "success"
                ImportResultCenter.visible = true
                break
            }
            delay(1200)
        }
    }
    if (!ImportResultCenter.visible || ImportResultCenter.phase == "idle") return
    Dialog(onDismissRequest = { ImportResultCenter.closeDialog() }) {
        Column(
            Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(16.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(ImportResultCenter.currentPackTitle, color = Color(0xFF0F172A), fontSize = 16.sp)
                Text("关闭", modifier = Modifier.clickable { ImportResultCenter.closeDialog() })
            }
            when (ImportResultCenter.phase) {
                "thinking" -> {
                    Text("思考中", color = Color(0xFF0F172A), fontSize = 14.sp)
                    ImportResultCenter.steps.forEach { Text(it, color = Color(0xFF334155), fontSize = 13.sp) }
                }
                "success" -> {
                    val count = ImportResultCenter.cardCount ?: 0
                    Text("${count} cards created — import complete", color = Color(0xFF0F172A), fontSize = 14.sp)
                    Text("Start quiz", color = Color(0xFF0F172A), fontSize = 15.sp, modifier = Modifier.clickable {
                        ImportResultCenter.visible = false
                        ImportResultCenter.phase = "idle"
                        ImportResultCenter.quizPackId = ImportResultCenter.currentPackId
                        onStartQuiz(ImportResultCenter.currentPackId)
                    })
                }
                "failed" -> {
                    val name = ImportResultCenter.fileName
                    val text = if (name.isBlank()) "上一次导入的材料，生成题卡失败" else "${name}，生成题卡失败"
                    Text(text, color = Color(0xFF0F172A), fontSize = 14.sp)
                }
            }
        }
    }
}

private data class JobPoll(val done: Boolean, val failed: Boolean, val cards: Int, val steps: List<String>)

private fun pollJobs(token: String, jobs: List<String>): JobPoll {
    var cards = 0
    var steps = emptyList<String>()
    var done = true
    for (id in jobs) {
        val res = MaterialsLibraryRemote.request("GET", "/v1/knowledge/jobs/${id}", token)
        if (!MaterialsLibraryRemote.ok(res.first)) return JobPoll(false, false, 0, steps)
        val o = JSONObject(res.second)
        val status = o.optString("status")
        val arr = o.optJSONArray("thinking_steps")
        if (arr != null) {
            steps = (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        }
        if (status == "failed_retryable" || status == "failed_terminal") return JobPoll(false, true, 0, steps)
        if (status != "map_ready") done = false
        if (o.has("card_count")) cards += o.optInt("card_count")
    }
    return JobPoll(done, false, cards, steps)
}

internal fun uploadMaterial(token: String, packId: String, source: ImportSource): String? {
    val name = JSONObject.quote(source.name)
    val body = "{\"pack_id\":\"" + packId + "\",\"source\":\"" + source.source + "\",\"content_type\":\"" + source.contentType + "\",\"byte_size\":" + source.bytes.size + ",\"filename\":" + name + "}"
    val created = MaterialsLibraryRemote.request("POST", "/v1/knowledge/materials/upload-url", token, body)
    if (!MaterialsLibraryRemote.ok(created.first)) return null
    val o = JSONObject(created.second)
    val url = o.optString("upload_url")
    val materialId = o.optString("material_id")
    if (url.isBlank() || materialId.isBlank()) return null
    if (!putBytes(url, o.optString("upload_method"), o.optJSONObject("upload_headers"), source.bytes)) return null
    return materialId
}

internal fun startImportJob(token: String, packId: String, materialId: String, targetCards: String, instruction: String, keep: Boolean): String? {
    val payload = JSONObject().put("pack_id", packId).put("material_id", materialId)
    targetCards.trim().toIntOrNull()?.let { payload.put("target_cards", it) }
    if (instruction.isNotBlank()) payload.put("ai_instruction", instruction.trim())
    if (keep) payload.put("keep_original", true)
    val res = requestWithIdempotency("POST", "/v1/knowledge/imports", token, payload.toString())
    if (res.first != 202 && !MaterialsLibraryRemote.ok(res.first)) return null
    return JSONObject(res.second).optString("job_id").ifBlank { null }
}

private fun requestWithIdempotency(method: String, path: String, token: String, body: String): Pair<Int, String> {
    val connection = URI(ApiConfig.BASE_URL.trimEnd('/') + path).toURL().openConnection() as HttpURLConnection
    return try {
        connection.requestMethod = method
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("Authorization", "Bearer $token")
        connection.setRequestProperty("Idempotency-Key", UUID.randomUUID().toString())
        connection.setRequestProperty("Content-Type", "application/json")
        connection.doOutput = true
        connection.outputStream.use { it.write(body.toByteArray()) }
        val code = connection.responseCode
        val stream = if (code >= 400) connection.errorStream else connection.inputStream
        code to (stream?.bufferedReader()?.use { it.readText() }.orEmpty())
    } catch (_: Exception) {
        0 to ""
    } finally {
        connection.disconnect()
    }
}

private fun putBytes(url: String, method: String, headers: JSONObject?, bytes: ByteArray): Boolean {
    val connection = URI(url).toURL().openConnection() as HttpURLConnection
    return try {
        connection.requestMethod = method.ifBlank { "PUT" }
        if (headers != null) {
            val keys = headers.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                connection.setRequestProperty(key, headers.optString(key))
            }
        }
        connection.doOutput = true
        connection.outputStream.use { it.write(bytes) }
        connection.responseCode in 200..299
    } catch (_: Exception) {
        false
    } finally {
        connection.disconnect()
    }
}

@Composable
internal fun MaterialsImportFlow(
    accessToken: String,
    packId: String,
    packTitle: String,
    start: String,
    decks: List<LibraryDeck>,
    onNewSubdeck: () -> Unit,
    onClose: () -> Unit,
    onSubmitted: () -> Unit,
) {
    val context = LocalContext.current
    var stage by remember { mutableStateOf(if (start == "notes") "paste" else "magic") }
    var sources by remember { mutableStateOf(ImportDraft.sources) }
    var paste by remember { mutableStateOf("") }
    var photoMenu by remember { mutableStateOf(false) }
    var saveInto by remember { mutableStateOf(ImportDraft.resumeSave) }
    var settings by remember { mutableStateOf(false) }
    var pickDeck by remember { mutableStateOf(false) }
    var targetId by remember { mutableStateOf(ImportDraft.targetId.ifBlank { packId }) }
    var targetTitle by remember { mutableStateOf(ImportDraft.targetTitle.ifBlank { packTitle }) }
    var targetCards by remember { mutableStateOf("") }
    var instruction by remember { mutableStateOf("") }
    var keepOriginal by remember { mutableStateOf(false) }
    var targetOn by remember { mutableStateOf(true) }
    var instructionOn by remember { mutableStateOf(true) }
    var keepOn by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    fun add(source: ImportSource) {
        sources = sources + source
        ImportDraft.sources = sources
        stage = "step1"
        photoMenu = false
    }
    fun readUri(uri: Uri, kind: String, source: String, fallbackType: String) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return
        val type = context.contentResolver.getType(uri) ?: fallbackType
        val name = uri.lastPathSegment?.substringAfterLast('/') ?: kind
        add(ImportSource(kind, name, type, bytes, source))
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap == null) return@rememberLauncherForActivityResult
        val out = java.io.ByteArrayOutputStream()
        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, out)
        add(ImportSource("photo", "照片", "image/jpeg", out.toByteArray(), "camera"))
    }
    val photos = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) readUri(uri, "photo", "camera", "image/jpeg")
    }
    val imageFile = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) readUri(uri, "photo", "file", "image/jpeg")
    }
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) readUri(uri, "pdf", "file", "application/pdf")
    }
    LaunchedEffect(start) {
        if (start == "pdf") pdf.launch("application/pdf")
    }

    Column(Modifier.fillMaxWidth().background(Color.White).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when {
            settings -> {
                Text("返回", modifier = Modifier.clickable { settings = false })
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Target number of cards")
                    Text(if (targetOn) "开" else "关", modifier = Modifier.clickable { targetOn = !targetOn })
                }
                if (targetOn) BasicTextField(targetCards, { targetCards = it.filter(Char::isDigit) }, modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE8E9EB)).padding(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Add instructions to AI")
                    Text(if (instructionOn) "开" else "关", modifier = Modifier.clickable { instructionOn = !instructionOn })
                }
                if (instructionOn) BasicTextField(instruction, { instruction = it }, modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFE8E9EB)).padding(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Preserve exact wording")
                    Text(if (keepOn) "开" else "关", modifier = Modifier.clickable {
                        keepOn = !keepOn
                        keepOriginal = keepOn
                    })
                }
                Text("Save", modifier = Modifier.clickable { settings = false })
            }
            pickDeck -> {
                Text("返回", modifier = Modifier.clickable { pickDeck = false })
                Text("Select deck")
                decks.forEach { deck ->
                    val mark = if (deck.parent.isNotBlank()) "子 " else ""
                    Text(mark + deck.title, modifier = Modifier.clickable {
                        targetId = deck.id
                        targetTitle = deck.title
                        pickDeck = false
                    }.padding(6.dp))
                }
                Text("New deck +", modifier = Modifier.clickable { ImportDraft.sources = sources; ImportDraft.resumeSave = true; onNewSubdeck() })
            }
            saveInto -> {
                Text("Save cards into")
                Text("设置", modifier = Modifier.clickable { settings = true })
                Text(targetTitle, modifier = Modifier.clickable { pickDeck = true })
                Text("New deck +", modifier = Modifier.clickable { ImportDraft.sources = sources; ImportDraft.resumeSave = true; onNewSubdeck() })
                Text(if (busy) "保存中" else "Save", modifier = Modifier.clickable(enabled = !busy && sources.isNotEmpty()) {
                    busy = true
                    val chosen = sources
                    val dest = targetId
                    val cards = if (targetOn) targetCards else ""
                    val note = if (instructionOn) instruction else ""
                    val keep = keepOn
                    val displayName = chosen.firstOrNull()?.let { if (it.kind == "photo" || it.kind == "note") "" else it.name }.orEmpty()
                    kotlinx.coroutines.GlobalScope.launch(Dispatchers.IO) {
                        val jobs = mutableListOf<String>()
                        for (source in chosen) {
                            val material = uploadMaterial(accessToken, dest, source)
                            val job = if (material == null) null else startImportJob(accessToken, dest, material, cards, note, keep)
                            if (job == null) {
                                if (jobs.isEmpty()) {
                                    withContext(Dispatchers.Main) {
                                        busy = false
                                        TopToastCenter.show("生成失败", TopToastKind.Error)
                                    }
                                }
                                break
                            }
                            jobs += job
                            withContext(Dispatchers.Main) {
                                ImportResultCenter.start(accessToken, packId, packTitle, displayName, jobs.toList())
                                onSubmitted()
                            }
                            if (!waitJob(accessToken, job)) break
                        }
                    }
                })
            }
            stage == "paste" -> {
                Text("Import from notes")
                BasicTextField(paste, { paste = it }, modifier = Modifier.fillMaxWidth().height(120.dp).border(1.dp, Color(0xFFE8E9EB)).padding(8.dp))
                Text("Continue", modifier = Modifier.clickable(enabled = paste.isNotBlank()) {
                    add(ImportSource("note", "note", "text/plain", paste.toByteArray(), "paste_note"))
                })
                Text("关闭", modifier = Modifier.clickable(onClick = onClose))
            }
            stage == "step1" -> {
                Text("Importing ${sources.size} source")
                sources.forEachIndexed { index, source ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        val label = when (source.kind) {
                            "pdf" -> "PDF  " + source.name
                            "note" -> "note  " + source.name
                            else -> source.name
                        }
                        Text(label)
                        Text("X", modifier = Modifier.clickable {
                            sources = sources.filterIndexed { i, _ -> i != index }
                            ImportDraft.sources = sources
                            if (sources.isEmpty()) stage = "magic"
                        })
                    }
                }
                Text("+", modifier = Modifier.clickable {
                    val kind = sources.lastOrNull()?.kind
                    if (kind == "photo") photoMenu = true else stage = "magic"
                })
                if (photoMenu) {
                    Text("Camera", modifier = Modifier.clickable { camera.launch(null) })
                    Text("Photos", modifier = Modifier.clickable { photos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) })
                    Text("Image from files", modifier = Modifier.clickable { imageFile.launch("image/*") })
                }
                Text("Import", modifier = Modifier.clickable(enabled = sources.isNotEmpty()) { saveInto = true })
                Text("关闭", modifier = Modifier.clickable(onClick = onClose))
            }
            else -> {
                Text("Magic Import")
                Text("拍照", modifier = Modifier.clickable { photoMenu = true })
                if (photoMenu) {
                    Text("Camera", modifier = Modifier.clickable { camera.launch(null) })
                    Text("Photos", modifier = Modifier.clickable { photos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) })
                    Text("Image from files", modifier = Modifier.clickable { imageFile.launch("image/*") })
                }
                Text("PDF", modifier = Modifier.clickable { pdf.launch("application/pdf") })
                Text("笔记", modifier = Modifier.clickable { stage = "paste" })
                Text("关闭", modifier = Modifier.clickable(onClick = onClose))
            }
        }
    }
}

private fun waitJob(token: String, jobId: String): Boolean {
    repeat(90) {
        val res = MaterialsLibraryRemote.request("GET", "/v1/knowledge/jobs/${jobId}", token)
        if (MaterialsLibraryRemote.ok(res.first)) {
            val status = JSONObject(res.second).optString("status")
            if (status == "map_ready") return true
            if (status == "failed_retryable" || status == "failed_terminal") return false
        }
        Thread.sleep(1000)
    }
    return false
}

internal object NoteRecorder {
    var recorder: android.media.MediaRecorder? = null
    var file: java.io.File? = null
    fun start(context: android.content.Context): Boolean {
        return try {
            val target = java.io.File(context.cacheDir, "note-record.m4a")
            val rec = if (android.os.Build.VERSION.SDK_INT >= 31) android.media.MediaRecorder(context) else android.media.MediaRecorder()
            rec.setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
            rec.setOutputFile(target.absolutePath)
            rec.prepare()
            rec.start()
            recorder = rec
            file = target
            true
        } catch (_: Exception) {
            false
        }
    }
    fun pause() {
        try { recorder?.pause() } catch (_: Exception) {}
    }
    fun resume() {
        try { recorder?.resume() } catch (_: Exception) {}
    }
    fun stop() {
        try { recorder?.stop() } catch (_: Exception) {}
        try { recorder?.release() } catch (_: Exception) {}
        recorder = null
    }
    fun discard() {
        stop()
        file?.delete()
        file = null
    }
}

internal fun uploadRecording(token: String, packId: String, file: java.io.File): String? {
    val bytes = file.readBytes()
    val body = JSONObject().put("pack_id", packId).put("source", "recording").put("content_type", "audio/mp4").put("byte_size", bytes.size).put("filename", file.name).toString()
    val created = MaterialsLibraryRemote.request("POST", "/v1/knowledge/recordings/upload-url", token, body)
    if (!MaterialsLibraryRemote.ok(created.first)) return null
    val o = JSONObject(created.second)
    val url = o.optString("upload_url")
    val id = o.optString("material_id")
    if (url.isBlank() || id.isBlank()) return null
    if (!putBytes(url, o.optString("upload_method"), o.optJSONObject("upload_headers"), bytes)) return null
    return id
}
