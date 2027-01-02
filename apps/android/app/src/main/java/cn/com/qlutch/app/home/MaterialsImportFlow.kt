
package cn.com.qlutch.app.home

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import cn.com.qlutch.app.ui.publicContentScale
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
    // 主窗口的状态栏和顶部挖孔。弹框窗口第一帧可能还没有 inset，用这里的值兜底。
    val density = LocalDensity.current
    val activityTopPx = maxOf(WindowInsets.statusBars.getTop(density), WindowInsets.displayCutout.getTop(density))
    Dialog(onDismissRequest = { ImportResultCenter.closeDialog() }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val dialogTopPx = maxOf(WindowInsets.statusBars.getTop(density), WindowInsets.displayCutout.getTop(density))
        val systemTop = with(density) { maxOf(activityTopPx, dialogTopPx).toDp() }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        val scale = publicContentScale(maxWidth.value)
        val designTop = bridgeDp(42f, scale)
        val cardTop = if (systemTop > designTop) systemTop else designTop
        Column(
            Modifier.width(bridgeDp(354f, scale)).padding(top = cardTop).height(bridgeDp(151f, scale)).clip(RoundedCornerShape(bridgeDp(24f, scale))).background(cn.com.qlutch.app.ui.qlutchSurface()).padding(horizontal = bridgeDp(16f, scale), vertical = bridgeDp(16f, scale)),
            verticalArrangement = Arrangement.spacedBy(bridgeDp(10f, scale)),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(bridgeDp(24f, scale)).clip(RoundedCornerShape(bridgeDp(6f, scale))).background(Color(0xFFFB933C)))
                Spacer(Modifier.width(bridgeDp(9f, scale)))
                Text(ImportResultCenter.currentPackTitle, modifier = Modifier.weight(1f), color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF121726)), fontSize = bridgeSp(14f, scale), fontWeight = FontWeight.Bold, maxLines = 1)
                Box(Modifier.size(bridgeDp(22f, scale)).clickable { ImportResultCenter.closeDialog() }, contentAlignment = Alignment.Center) {
                    BridgeImage("toast-close", Modifier.size(bridgeDp(14f, scale)))
                }
            }
            when (ImportResultCenter.phase) {
                "thinking" -> {
                    val thinkingScroll = rememberScrollState()
                    LaunchedEffect(ImportResultCenter.steps, thinkingScroll.maxValue) {
                        thinkingScroll.scrollTo(thinkingScroll.maxValue)
                    }
                    Column(
                        Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(thinkingScroll),
                        verticalArrangement = Arrangement.spacedBy(bridgeDp(10f, scale)),
                    ) {
                        ImportResultCenter.steps.forEach { Text(it, color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF737885)), fontSize = bridgeSp(15f, scale)) }
                    }
                }
                "success" -> {
                    val count = ImportResultCenter.cardCount ?: 0
                    Column(Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState())) {
                        Text("已生成 " + count.toString() + " 张题卡，导入完成", color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF737885)), fontSize = bridgeSp(14f, scale))
                    }
                    Row(
                        Modifier.fillMaxWidth().height(bridgeDp(40f, scale)).clip(RoundedCornerShape(bridgeDp(20f, scale))).background(if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color(0xFF0D1429)).then(if (cn.com.qlutch.app.ui.qlutchDarkActive()) Modifier.border(bridgeDp(2f, scale), cn.com.qlutch.app.ui.QlutchDarkTheme.primaryStroke, RoundedCornerShape(bridgeDp(20f, scale))) else Modifier).clickable {
                            ImportResultCenter.visible = false
                            ImportResultCenter.phase = "idle"
                            ImportResultCenter.quizPackId = ImportResultCenter.currentPackId
                            onStartQuiz(ImportResultCenter.currentPackId)
                        },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BridgeImage("quiz-gamepad", Modifier.size(bridgeDp(22f, scale)))
                        Spacer(Modifier.width(bridgeDp(8f, scale)))
                        Text("开始学习", color = if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else Color.White, fontSize = bridgeSp(15f, scale), fontWeight = FontWeight.SemiBold)
                    }
                }
                "failed" -> {
                    val name = ImportResultCenter.fileName
                    val text = if (name.isBlank()) "上一次导入的材料，生成题卡失败" else name + "，生成题卡失败"
                    Column(Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState())) {
                        Text(text, color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF737885)), fontSize = bridgeSp(14f, scale))
                    }
                }
            }
        }
        }
        }
    }

}


private fun decodePhotoThumbnail(bytes: ByteArray): androidx.compose.ui.graphics.ImageBitmap? {
    if (bytes.isEmpty()) return null
    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) sample *= 2
    val decoded = android.graphics.BitmapFactory.decodeByteArray(
        bytes,
        0,
        bytes.size,
        android.graphics.BitmapFactory.Options().apply { inSampleSize = sample },
    ) ?: return null
    val orientation = try {
        android.media.ExifInterface(java.io.ByteArrayInputStream(bytes)).getAttributeInt(
            android.media.ExifInterface.TAG_ORIENTATION,
            android.media.ExifInterface.ORIENTATION_NORMAL,
        )
    } catch (_: Exception) {
        android.media.ExifInterface.ORIENTATION_NORMAL
    }
    val matrix = android.graphics.Matrix()
    when (orientation) {
        android.media.ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
        android.media.ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        android.media.ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
        android.media.ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(90f)
            matrix.preScale(-1f, 1f)
        }
        android.media.ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        android.media.ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(270f)
            matrix.preScale(-1f, 1f)
        }
        android.media.ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
    }
    val oriented = if (matrix.isIdentity) decoded else android.graphics.Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    return oriented.asImageBitmap()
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
        val progress = o.optString("progress_message")
        if (status != "map_ready" || !progress.contains("complete=1")) done = false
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

/** 带登录会话：bearer 换成当前有效 access token；401 AUTH_EXPIRED 时用 refresh_token 刷新并重试一次（幂等键全程不变）。 */
private fun requestWithIdempotency(method: String, path: String, token: String, body: String): Pair<Int, String> {
    val key = UUID.randomUUID().toString()
    val effective = cn.com.qlutch.app.AuthSession.bearerFor(token)
    val first = importOnce(method, path, effective, body, key)
    if (!(first.first == 401 && cn.com.qlutch.app.parseApiProblem(first.first, first.second).code == "AUTH_EXPIRED")) return first
    val fresh = cn.com.qlutch.app.AuthSession.refresh(effective)
    if (fresh == null) {
        // 刷新被服务端拒绝（会话已清）→ 交回原 401 走登录失效；仅传输失败（会话仍在）→ 当作网络异常。
        return if (cn.com.qlutch.app.AuthSession.hasSession()) (0 to "") else first
    }
    return importOnce(method, path, fresh, body, key)
}

private fun importOnce(method: String, path: String, token: String, body: String, key: String): Pair<Int, String> {
    val connection = URI(ApiConfig.BASE_URL.trimEnd('/') + path).toURL().openConnection() as HttpURLConnection
    return try {
        connection.requestMethod = method
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("Authorization", "Bearer $token")
        connection.setRequestProperty("Idempotency-Key", key)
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
        val display = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
        val name = display?.takeIf { it.isNotBlank() } ?: kind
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

    BoxWithConstraints(Modifier.fillMaxSize()) {
    val scale = publicContentScale(maxWidth.value)
    val sheetTop = when {
        settings -> 74f
        pickDeck -> 40f
        saveInto -> 496f
        stage == "paste" -> 140f
        stage == "step1" && photoMenu -> 417f
        stage == "step1" -> 506f
        photoMenu -> 417f
        else -> 278f
    }
    // 弹层从屏幕底部出现（贴底自适应，与 PublicSheet 半弹框同一模型）：内容短时贴底矮卡，
    // 内容长时顶边最多升到设计上限 sheetTop，再高就在弹层内滚动。
    // 键盘弹起时弹层整体上移键盘高度，输入框不被遮挡（HarmonyOS 上 ime 不可靠，用可见显示帧兜底）。
    val sheetView = LocalView.current
    var keyboardPx by remember { mutableIntStateOf(0) }
    DisposableEffect(sheetView) {
        val frame = android.graphics.Rect()
        val loc = IntArray(2)
        val observer = android.view.ViewTreeObserver.OnGlobalLayoutListener {
            sheetView.getWindowVisibleDisplayFrame(frame)
            sheetView.getLocationOnScreen(loc)
            keyboardPx = (loc[1] + sheetView.height - frame.bottom).coerceAtLeast(0)
        }
        sheetView.viewTreeObserver.addOnGlobalLayoutListener(observer)
        onDispose { sheetView.viewTreeObserver.removeOnGlobalLayoutListener(observer) }
    }
    val isMagicChoices = !settings && !pickDeck && !saveInto && stage != "paste" && stage != "step1" && !photoMenu
    val isStep1Fixed = !settings && !pickDeck && !saveInto && stage == "step1" && !photoMenu
    val maxSheetHeight = maxHeight - bridgeDp(sheetTop, scale)
    val magicSheetHeight = bridgeDp(564f, scale).let { target -> if (target < maxSheetHeight) target else maxSheetHeight }
    val step1SheetHeight = bridgeDp(336f, scale).let { target -> if (target < maxSheetHeight) target else maxSheetHeight }
    val sheetModifier = Modifier
        .fillMaxWidth()
        .align(Alignment.BottomCenter)
        .offset { IntOffset(0, -keyboardPx) }
        .then(
            if (isMagicChoices) Modifier.height(magicSheetHeight)
            else if (isStep1Fixed) Modifier.height(step1SheetHeight)
            else Modifier.heightIn(max = maxSheetHeight),
        )
        .clip(RoundedCornerShape(topStart = bridgeDp(28f, scale), topEnd = bridgeDp(28f, scale)))
        .background(if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color.White)
        .padding(horizontal = bridgeDp(16f, scale))
        .then(
            if (isMagicChoices) Modifier.padding(top = bridgeDp(19f, scale))
            else if (isStep1Fixed) Modifier.padding(top = bridgeDp(18f, scale), bottom = bridgeDp(56f, scale))
            else Modifier.padding(vertical = bridgeDp(16f, scale)).verticalScroll(rememberScrollState()),
        )
    Column(
        sheetModifier,
        verticalArrangement = if (isMagicChoices || isStep1Fixed) Arrangement.Top else Arrangement.spacedBy(bridgeDp(12f, scale)),
    ) {
        when {
            settings -> {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BridgeCircleButton(scale, "close", 42f) { settings = false }
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        BridgeImage("pencil", Modifier.size(bridgeDp(20f, scale)))
                        Spacer(Modifier.width(bridgeDp(6f, scale)))
                        Text("保存题卡到", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF101628)), fontSize = bridgeSp(17f, scale), fontWeight = FontWeight.Bold)
                    }
                    Box(Modifier.size(bridgeDp(42f, scale)).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface()), contentAlignment = Alignment.Center) {
                        BridgeImage("gear", Modifier.size(bridgeDp(20f, scale)))
                    }
                }
                Text("选择卡组", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF1C2937)), fontSize = bridgeSp(13f, scale), fontWeight = FontWeight.Medium)
                Row(
                    Modifier.fillMaxWidth().height(bridgeDp(50f, scale)).clip(RoundedCornerShape(bridgeDp(16f, scale))).border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE2EAF0)), RoundedCornerShape(bridgeDp(16f, scale))).clickable { settings = false; pickDeck = true }.padding(horizontal = bridgeDp(16f, scale)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(bridgeDp(15f, scale)).clip(RoundedCornerShape(bridgeDp(4f, scale))).background(Color(0xFFFC923A)))
                    Spacer(Modifier.width(bridgeDp(10f, scale)))
                    Text(targetTitle, modifier = Modifier.weight(1f), color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF101628)), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.Bold)
                    BridgeImage("caret-down", Modifier.size(bridgeDp(16f, scale)))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    Text("新建卡组", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF101628)), fontSize = bridgeSp(13f, scale), fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { ImportDraft.sources = sources; ImportDraft.resumeSave = true; onNewSubdeck() })
                    Spacer(Modifier.width(bridgeDp(6f, scale)))
                    BridgeImage("plus", Modifier.size(bridgeDp(15f, scale)))
                }
                Box(Modifier.fillMaxWidth().height(bridgeDp(1f, scale)).background(Color(0xFFDFE6EB)))
                BridgeSettingRow("目标题卡数", targetOn, scale) { targetOn = !targetOn }
                if (targetOn) {
                    BasicTextField(targetCards, { targetCards = it.filter(Char::isDigit) }, modifier = Modifier.fillMaxWidth().height(bridgeDp(52f, scale)).clip(RoundedCornerShape(bridgeDp(18f, scale))).border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFECEEF2)), RoundedCornerShape(bridgeDp(18f, scale))).padding(horizontal = bridgeDp(16f, scale), vertical = bridgeDp(14f, scale)), textStyle = androidx.compose.ui.text.TextStyle(fontSize = bridgeSp(15f, scale), color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF101628))), decorationBox = { inner ->
                        if (targetCards.isBlank()) Text("输入数字", color = cn.com.qlutch.app.ui.qlutchMuted(Color(0xFF5E6879)), fontSize = bridgeSp(15f, scale))
                        inner()
                    })
                }
                BridgeSettingRow("给 AI 添加说明", instructionOn, scale) { instructionOn = !instructionOn }
                if (instructionOn) {
                    BasicTextField(instruction, { instruction = it }, modifier = Modifier.fillMaxWidth().height(bridgeDp(116f, scale)).clip(RoundedCornerShape(bridgeDp(18f, scale))).border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFECEEF2)), RoundedCornerShape(bridgeDp(18f, scale))).padding(bridgeDp(16f, scale)), textStyle = androidx.compose.ui.text.TextStyle(fontSize = bridgeSp(15f, scale), color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF101628))))
                }
                BridgeSettingRow("保留原文", keepOn, scale) {
                    keepOn = !keepOn
                    keepOriginal = keepOn
                }
                BridgePrimaryButton("保存", scale) { settings = false }
            }
            pickDeck -> {
                BridgeSheetHeader("选择卡组", scale, { pickDeck = false })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BridgeImage("folder-plus", Modifier.size(bridgeDp(18f, scale)))
                    Spacer(Modifier.width(bridgeDp(12f, scale)))
                    Text("我的卡组", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF000007)), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.Bold)
                }
                decks.forEach { deck ->
                    Row(
                        Modifier.fillMaxWidth().height(bridgeDp(40f, scale)).clickable {
                            targetId = deck.id
                            targetTitle = deck.title
                            pickDeck = false
                        },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(bridgeDp(16f, scale)).clip(RoundedCornerShape(bridgeDp(4f, scale))).background(if (deck.parent.isNotBlank()) Color(0xFFA3E636) else Color(0xFFFB933C)))
                        Spacer(Modifier.width(bridgeDp(16f, scale)))
                        Text(deck.title, color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF000006)), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.Bold)
                    }
                }
                Text("新建卡组", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF101628)), fontSize = bridgeSp(13f, scale), fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.End).clickable { ImportDraft.sources = sources; ImportDraft.resumeSave = true; onNewSubdeck() })
            }
            saveInto -> {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BridgeCircleButton(scale, "close", 42f, onClick = onClose)
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        BridgeImage("pencil", Modifier.size(bridgeDp(20f, scale)))
                        Spacer(Modifier.width(bridgeDp(6f, scale)))
                        Text("保存题卡到", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF101628)), fontSize = bridgeSp(17f, scale), fontWeight = FontWeight.Bold)
                    }
                    Box(Modifier.size(bridgeDp(42f, scale)).clip(CircleShape).clickable { settings = true }, contentAlignment = Alignment.Center) {
                        BridgeImage("gear", Modifier.size(bridgeDp(20f, scale)))
                    }
                }
                Text("选择卡组", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF1C2937)), fontSize = bridgeSp(13f, scale), fontWeight = FontWeight.Medium)
                Row(
                    Modifier.fillMaxWidth().height(bridgeDp(50f, scale)).clip(RoundedCornerShape(bridgeDp(16f, scale))).border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE2EAF0)), RoundedCornerShape(bridgeDp(16f, scale))).clickable { pickDeck = true }.padding(horizontal = bridgeDp(16f, scale)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(bridgeDp(15f, scale)).clip(RoundedCornerShape(bridgeDp(4f, scale))).background(Color(0xFFFC923A)))
                    Spacer(Modifier.width(bridgeDp(10f, scale)))
                    Text(targetTitle, modifier = Modifier.weight(1f), color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF101628)), fontSize = bridgeSp(16f, scale), fontWeight = FontWeight.Bold)
                    BridgeImage("caret-down", Modifier.size(bridgeDp(16f, scale)))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    Text("新建卡组", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF101628)), fontSize = bridgeSp(13f, scale), fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { ImportDraft.sources = sources; ImportDraft.resumeSave = true; onNewSubdeck() })
                    Spacer(Modifier.width(bridgeDp(6f, scale)))
                    BridgeImage("plus", Modifier.size(bridgeDp(15f, scale)))
                }
                BridgePrimaryButton(if (busy) "保存中" else "保存", scale, enabled = !busy && sources.isNotEmpty(), color = Color(0xFF101428)) {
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
                }
            }
            stage == "paste" -> {
                BridgeSheetHeader("从笔记导入", scale, onClose)
                BasicTextField(
                    paste,
                    { paste = it },
                    modifier = Modifier.fillMaxWidth().height(bridgeDp(206f, scale)).clip(RoundedCornerShape(bridgeDp(22f, scale))).background(cn.com.qlutch.app.ui.qlutchSurface(Color(0xFFFBFBFC))).border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE5E8ED)), RoundedCornerShape(bridgeDp(22f, scale))).padding(bridgeDp(16f, scale)),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = bridgeSp(16f, scale), color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF121726))),
                    decorationBox = { inner ->
                        if (paste.isBlank()) Text("在这里粘贴笔记…", color = Color(0xFF808B9C), fontSize = bridgeSp(16f, scale))
                        inner()
                    },
                )
                BridgePrimaryButton("继续", scale, enabled = paste.isNotBlank(), color = Color(0xFF0D1429)) {
                    add(ImportSource("note", "note", "text/plain", paste.toByteArray(), "paste_note"))
                }
            }
            stage == "step1" -> {
                Step1TitleRow(scale = scale, title = "正在导入 " + sources.size + " 个来源", onClose = onClose)
                if (!photoMenu) Spacer(Modifier.height(bridgeDp(32f, scale)))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(bridgeDp(8f, scale))) {
                    sources.forEachIndexed { index, source ->
                        Box(Modifier.width(bridgeDp(98f, scale)).height(bridgeDp(98f, scale)).clip(RoundedCornerShape(bridgeDp(22f, scale))).background(cn.com.qlutch.app.ui.qlutchSurface(Color(0xFFF7F8FA)))) {
                            if (source.kind == "photo") {
                                val thumb = remember(source.bytes) { decodePhotoThumbnail(source.bytes) }
                                if (thumb != null) {
                                    androidx.compose.foundation.Image(
                                        bitmap = thumb,
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    )
                                }
                            } else {
                                Column(Modifier.fillMaxSize().padding(bridgeDp(8f, scale)), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                    if (source.kind == "pdf") BridgeImage("pdf-icon", Modifier.size(bridgeDp(32f, scale)))
                                    else if (source.kind == "note") BridgeImage("ill-notes", Modifier.size(bridgeDp(36f, scale)))
                                    else BridgeImage("ill-import", Modifier.size(bridgeDp(36f, scale)))
                                    Text(source.name, color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF141A29)), fontSize = bridgeSp(11f, scale), maxLines = 2)
                                }
                            }
                            Box(
                                Modifier.align(Alignment.TopEnd).padding(bridgeDp(6f, scale)).size(bridgeDp(28f, scale)).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface()).clickable {
                                    sources = sources.filterIndexed { i, _ -> i != index }
                                    ImportDraft.sources = sources
                                    if (sources.isEmpty()) stage = "step1"
                                },
                                contentAlignment = Alignment.Center,
                            ) { BridgeImage("close", Modifier.size(bridgeDp(12f, scale))) }
                        }
                    }
                    Box(
                        Modifier.width(bridgeDp(95f, scale)).height(bridgeDp(98f, scale)).clip(RoundedCornerShape(bridgeDp(22f, scale))).border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE5E5E8)), RoundedCornerShape(bridgeDp(22f, scale))).clickable {
                            val kind = sources.lastOrNull()?.kind
                            if (kind == "photo") photoMenu = true else stage = "magic"
                        },
                        contentAlignment = Alignment.Center,
                    ) { Text("+", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF141A29)), fontSize = bridgeSp(40f, scale)) }
                }
                if (photoMenu) {
                    BridgeOptionList(scale, listOf("拍照", "相册", "从文件选择")) { index ->
                        when (index) {
                            0 -> camera.launch(null)
                            1 -> photos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            2 -> imageFile.launch("image/*")
                        }
                    }
                }
                if (!photoMenu) Spacer(Modifier.height(bridgeDp(40f, scale)))
                BridgePrimaryButton("导入", scale, enabled = sources.isNotEmpty()) { saveInto = true }
            }
            else -> {
                MagicImportTitleRow(scale = scale, onClose = onClose)
                if (photoMenu) {
                    BridgeOptionList(scale, listOf("拍照", "相册", "从文件选择")) { index ->
                        when (index) {
                            0 -> camera.launch(null)
                            1 -> photos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            2 -> imageFile.launch("image/*")
                        }
                    }
                } else {
                    Spacer(Modifier.height(bridgeDp(32f, scale)))
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bridgeDp(20.52f, scale))).border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE1E8EF)), RoundedCornerShape(bridgeDp(20.52f, scale)))) {
                        MagicImportRow("拍摄你的笔记", "mi-scan", scale, pdfBadge = false) { photoMenu = true }
                        Box(Modifier.fillMaxWidth().height(bridgeDp(1f, scale)).background(cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE9EEF2))))
                        MagicImportRow("PDF", "mi-pdf", scale, pdfBadge = true) { pdf.launch("application/pdf") }
                        Box(Modifier.fillMaxWidth().height(bridgeDp(1f, scale)).background(cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE9EEF2))))
                        MagicImportRow("粘贴笔记", "mi-paste", scale, pdfBadge = false) { stage = "paste" }
                    }
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
    }

}


@Composable
private fun Step1TitleRow(scale: Float, title: String, onClose: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(bridgeDp(42f, scale))) {
        Row(
            Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BridgeImage("mi-wand", Modifier.size(bridgeDp(24f, scale)))
            Spacer(Modifier.width(bridgeDp(6f, scale)))
            Text(title, color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF0A0F1F)), fontSize = bridgeSp(18f, scale), fontWeight = FontWeight.Bold)
        }
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .size(bridgeDp(42f, scale))
                .clip(CircleShape)
                .border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE6E8ED)), CircleShape)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            BridgeImage("mi-close-x", Modifier.size(bridgeDp(10f, scale)))
        }
    }
}

@Composable
private fun MagicImportTitleRow(scale: Float, onClose: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(bridgeDp(42f, scale))) {
        Row(
            Modifier
                .align(Alignment.Center)
                .offset(x = bridgeDp(6.95f, scale)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BridgeImage("mi-wand", Modifier.size(bridgeDp(24f, scale)))
            Spacer(Modifier.width(bridgeDp(6.1f, scale)))
            Text("魔法导入", color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF050D1F)), fontSize = bridgeSp(18f, scale), fontWeight = FontWeight.Bold)
        }
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .size(bridgeDp(42f, scale))
                .clip(CircleShape)
                .border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE6E8ED)), CircleShape)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            BridgeImage("mi-close-x", Modifier.size(bridgeDp(10f, scale)))
        }
    }
}

@Composable
private fun MagicImportRow(label: String, icon: String, scale: Float, pdfBadge: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(bridgeDp(232f / 3f, scale))
            .clickable(onClick = onClick)
            .padding(start = bridgeDp(16f, scale)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (pdfBadge) {
            BridgeImage(icon, Modifier.size(bridgeDp(36f, scale)))
        } else {
            Box(
                Modifier
                    .size(bridgeDp(38f, scale))
                    .clip(CircleShape)
                    .background(cn.com.qlutch.app.ui.qlutchSurface(Color(0xFFF4F6F8))),
                contentAlignment = Alignment.Center,
            ) {
                BridgeImage(icon, Modifier.size(bridgeDp(22f, scale)))
            }
        }
        Spacer(Modifier.width(bridgeDp(14f, scale)))
        Text(
            label,
            modifier = Modifier.weight(1f),
            color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF050D1F)),
            fontSize = bridgeSp(16f, scale),
            fontWeight = FontWeight.SemiBold,
        )
        BridgeImage(
            "mi-chevron",
            Modifier
                .padding(end = bridgeDp(28f, scale))
                .size(width = bridgeDp(7f, scale), height = bridgeDp(12f, scale)),
        )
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
