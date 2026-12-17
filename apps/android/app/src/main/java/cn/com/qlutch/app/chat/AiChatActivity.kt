package cn.com.qlutch.app.chat

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import cn.com.qlutch.app.ApiConfig
import cn.com.qlutch.app.AuthSession
import cn.com.qlutch.app.flow.ApiOutcome
import cn.com.qlutch.app.flow.HttpIdentityApi
import cn.com.qlutch.app.home.PackNodeView
import cn.com.qlutch.app.ui.PublicKnowledgeMap
import cn.com.qlutch.app.ui.showCapsule
import cn.com.qlutch.app.wireRequest
import dev.qlutch.contract.parseKnowledgePackMap
import java.io.File
import java.util.UUID
import kotlin.concurrent.thread

class AiChatActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val fromFlow = intent.getBooleanExtra(EXTRA_FROM_FLOW, false)
        val paths = intent.getStringArrayListExtra(EXTRA_PHOTO_PATHS).orEmpty()
        setContent {
            AiChatScreen(
                fromFlow = fromFlow,
                photoPaths = paths,
                onBack = { finish() },
                onDeletedHome = {
                    setResult(RESULT_OK, Intent().putExtra(EXTRA_DELETE_HOME, true))
                    finish()
                },
                onOpenPack = { packId ->
                    val open = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("qlutch://pack/$packId"))
                    open.setPackage(packageName)
                    startActivity(open)
                    finish()
                },
            )
        }
    }

    companion object {
        const val EXTRA_FROM_FLOW = "from_flow"
        const val EXTRA_DELETE_HOME = "delete_home"
        const val EXTRA_PHOTO_PATHS = "photo_paths"
        fun intent(context: Context, fromFlow: Boolean = false, photoPaths: List<String> = emptyList()): Intent =
            Intent(context, AiChatActivity::class.java)
                .putExtra(EXTRA_FROM_FLOW, fromFlow)
                .putStringArrayListExtra(EXTRA_PHOTO_PATHS, ArrayList(photoPaths.take(5)))
    }
}

@Composable
internal fun AiChatScreen(
    fromFlow: Boolean,
    photoPaths: List<String>,
    onBack: () -> Unit,
    onDeletedHome: () -> Unit,
    onOpenPack: (String) -> Unit,
) {
    val context = LocalContext.current
    var state by remember { mutableStateOf(AiChatLogic.State(title = "Qlutch AI")) }
    var showDelete by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    var showGear by remember { mutableStateOf(false) }
    var previewPath by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }
    var mapNodes by remember { mutableStateOf<List<PackNodeView>>(emptyList()) }
    var saving by remember { mutableStateOf(false) }
    var recognizing by remember { mutableStateOf(true) }
    var gearTeacher by remember { mutableStateOf(false) }
    var gearRemind by remember { mutableStateOf(false) }
    var gearShare by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        recognizing = true
        thread {
            val prepared = preparePackAndRecognize(photoPaths)
            Handler(Looper.getMainLooper()).post {
                recognizing = false
                if (prepared == null) {
                    showCapsule(AiChatLogic.RECOGNIZE_FAIL)
                    state = AiChatLogic.onFailed(state)
                } else {
                    state = AiChatLogic.afterFirstThought(
                        state,
                        packName = prepared.title,
                        packId = prepared.packId,
                        firstMaterialId = prepared.firstMaterialId,
                    )
                }
            }
        }
    }

    LaunchedEffect(state.phase, state.jobId) {
        if (state.phase != AiChatLogic.Phase.GeneratingCards || state.jobId.isBlank()) return@LaunchedEffect
        while (true) {
            kotlinx.coroutines.delay(1200)
            val bearer = AuthSession.currentAccess()
            if (bearer.isBlank()) {
                state = AiChatLogic.onFailed(state)
                return@LaunchedEffect
            }
            when (val job = HttpIdentityApi().getJob(bearer, state.jobId)) {
                is ApiOutcome.Ok -> {
                    state = AiChatLogic.onProgress(state, job.value.progress_message)
                    when {
                        AiChatLogic.isCardsComplete(job.value.progress_message) -> {
                            mapNodes = loadMapNodes(bearer, job.value.pack_id)
                            state = AiChatLogic.onMapReady(state)
                            return@LaunchedEffect
                        }
                        job.value.status.contains("failed") -> {
                            state = AiChatLogic.onFailed(state)
                            return@LaunchedEffect
                        }
                    }
                }
                else -> Unit
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F8FA))
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("返回") }
            Text(state.title, modifier = Modifier.weight(1f), fontSize = 18.sp, maxLines = 1)
            Box {
                TextButton(onClick = { showMore = true }) { Text("更多") }
                if (showMore) {
                    Column(
                        Modifier
                            .align(Alignment.TopEnd)
                            .background(Color.White, RoundedCornerShape(12.dp))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                            .padding(8.dp),
                    ) {
                        TextButton(onClick = {
                            showMore = false
                            showDelete = true
                        }) { Text("删除聊天") }
                    }
                }
            }
        }

        if (photoPaths.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                photoPaths.take(5).forEach { path ->
                    val bmp = remember(path) {
                        runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
                    }
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .clickable { previewPath = path },
                    ) {
                        if (bmp != null) {
                            Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                        Text("🔍", Modifier.align(Alignment.BottomEnd).padding(4.dp), fontSize = 10.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Qlutch AI", fontSize = 14.sp, color = Color(0xFF64748B))
            when (state.phase) {
                AiChatLogic.Phase.ThinkingFirst -> Text(if (recognizing) "思考中…" else "思考中…")
                AiChatLogic.Phase.Landing -> {
                    Text("学习方式", fontSize = 16.sp)
                    ModeCard("记忆模式", "生成题卡", state.mode == AiChatLogic.LearningMode.Memory) {
                        state = state.copy(mode = AiChatLogic.LearningMode.Memory)
                    }
                    ModeCard("笔记", "生成笔记", state.mode == AiChatLogic.LearningMode.Notes) {
                        state = state.copy(mode = AiChatLogic.LearningMode.Notes)
                        showCapsule(AiChatLogic.TOAST_CLOSED)
                    }
                    ModeCard("逐步讲解", null, state.mode == AiChatLogic.LearningMode.StepByStep) {
                        state = state.copy(mode = AiChatLogic.LearningMode.StepByStep)
                        showCapsule(AiChatLogic.TOAST_CLOSED)
                    }
                    AiChatLogic.primaryLabel(state.mode)?.let { label ->
                        Button(
                            onClick = {
                                if (AiChatLogic.notesOrStepToast(state.mode)) {
                                    showCapsule(AiChatLogic.TOAST_CLOSED)
                                } else {
                                    state = AiChatLogic.onStartMemory(state)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F172A)),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(label) }
                    }
                    if (state.packName.isNotBlank()) {
                        Text(state.packName, fontSize = 13.sp, color = Color(0xFF64748B))
                    }
                }
                AiChatLogic.Phase.SaveSheet -> {
                    Text("保存题卡到")
                    TextField(
                        value = state.packName,
                        onValueChange = { state = state.copy(packName = it) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("新知识包名称") },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = !saving,
                            onClick = {
                                if (saving) return@Button
                                saving = true
                                val name = state.packName.ifBlank { "未命名知识包" }
                                val packId = state.packId
                                val materialId = state.firstMaterialId
                                thread {
                                    val result = saveAndImport(photoPaths, name, packId, materialId)
                                    Handler(Looper.getMainLooper()).post {
                                        saving = false
                                        if (result == null) {
                                            state = AiChatLogic.onFailed(state.copy(packName = name))
                                        } else {
                                            state = AiChatLogic.onSaved(state.copy(packName = name), result.first, result.second)
                                        }
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F172A)),
                        ) { Text(if (saving) "保存中…" else "保存") }
                        TextButton(onClick = { state = AiChatLogic.onCancelSave(state) }) { Text("取消") }
                        TextButton(onClick = { showGear = true }) { Text("⚙") }
                    }
                }
                AiChatLogic.Phase.GeneratingCards -> {
                    Text("我们来学习 " + state.packName + "！")
                    Text("正在生成题卡…")
                    Text("已生成 " + state.generatedCount + " 张题卡")
                    if (state.latestCardTitle.isNotBlank()) Text("最新：" + state.latestCardTitle)
                }
                AiChatLogic.Phase.MapReady -> {
                    Text("我们来学习 " + state.packName + "！")
                    PublicKnowledgeMap(
                        nodes = mapNodes,
                        scale = 1f,
                        showAdd = false,
                        onOpen = {},
                    )
                    Button(
                        onClick = { onOpenPack(state.packId) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F172A)),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("查看知识包") }
                }
                AiChatLogic.Phase.Failed -> {
                    Text(AiChatLogic.FAIL_GENERATE)
                    Button(onClick = { state = state.copy(phase = AiChatLogic.Phase.SaveSheet) }) { Text("重试") }
                }
            }
            state.bubbles.forEach { bubble ->
                val align = if (bubble.fromUser) Alignment.End else Alignment.Start
                Column(Modifier.fillMaxWidth(), horizontalAlignment = align) {
                    Text(
                        if (bubble.thinking) "思考中…" else bubble.text,
                        modifier = Modifier
                            .background(if (bubble.fromUser) Color(0xFF0F172A) else Color.White, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        color = if (bubble.fromUser) Color.White else Color(0xFF0F172A),
                    )
                }
            }
        }

        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("我想学...") },
            )
            if (draft.isNotBlank()) {
                TextButton(
                    enabled = !state.composerThinking,
                    onClick = {
                        val text = draft.trim()
                        if (text.isEmpty()) return@TextButton
                        draft = ""
                        val userId = UUID.randomUUID().toString()
                        state = state.copy(
                            bubbles = state.bubbles + AiChatLogic.ChatBubble(userId, true, text),
                            composerThinking = true,
                        )
                        val packId = state.packId
                        thread {
                            val reply = requestAiReply(text, packId)
                            Handler(Looper.getMainLooper()).post {
                                val thinkingId = UUID.randomUUID().toString()
                                val nextBubbles = state.bubbles +
                                    AiChatLogic.ChatBubble(thinkingId, false, reply ?: AiChatLogic.FAIL_GENERATE)
                                state = state.copy(bubbles = nextBubbles, composerThinking = false)
                            }
                        }
                    },
                ) { Text("发送") }
            }
        }
        // fromFlow onboarding completion timing remains undecided — no debug banner.
    }

    if (showDelete) {
        Dialog(onDismissRequest = { showDelete = false }) {
            Column(Modifier.background(Color.White, RoundedCornerShape(16.dp)).padding(20.dp)) {
                Text(AiChatLogic.DELETE_CONFIRM)
                Row {
                    TextButton(onClick = { showDelete = false }) { Text("取消") }
                    TextButton(onClick = onDeletedHome) { Text("删除") }
                }
            }
        }
    }
    if (showGear) {
        Dialog(onDismissRequest = { showGear = false }) {
            Column(Modifier.background(Color.White, RoundedCornerShape(16.dp)).padding(20.dp).width(280.dp)) {
                Text("设置")
                GearRow("老师模式", gearTeacher) { gearTeacher = it }
                GearRow("提醒", gearRemind) { gearRemind = it }
                GearRow("分享", gearShare) { gearShare = it }
                TextButton(onClick = { showGear = false }) { Text("关闭") }
            }
        }
    }
    previewPath?.let { path ->
        Dialog(onDismissRequest = { previewPath = null }) {
            val bmp = remember(path) { runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull() }
            if (bmp != null) Image(bmp, null, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ModeCard(title: String, subtitle: String?, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .border(1.dp, if (selected) Color(0xFF0F172A) else Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
            .background(Color.White, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        Text(title, fontSize = 16.sp)
        if (subtitle != null) Text(subtitle, fontSize = 13.sp, color = Color(0xFF64748B))
    }
}

@Composable
private fun GearRow(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        TextButton(onClick = { onChange(!on) }) { Text(if (on) "开" else "关") }
    }
}

private data class PreparedPack(val packId: String, val firstMaterialId: String, val title: String)

private fun preparePackAndRecognize(photoPaths: List<String>): PreparedPack? {
    val bearer = AuthSession.currentAccess()
    if (bearer.isBlank()) return null
    val api = HttpIdentityApi()
    val pack = api.createPack(bearer)
    if (pack !is ApiOutcome.Ok) return null
    val packId = pack.value.pack_id
    val files = photoPaths.mapNotNull { path ->
        val f = File(path)
        if (!f.exists()) null else f.readBytes().takeIf { it.isNotEmpty() }?.let { path to it }
    }
    if (files.isEmpty()) return null
    var firstMaterial = ""
    for ((path, bytes) in files) {
        val upload = api.createUploadUrl(bearer, packId, "camera", "image/jpeg", bytes.size.toLong(), File(path).name)
        if (upload !is ApiOutcome.Ok) return null
        val put = api.putMaterial(upload.value.upload_url, upload.value.upload_method, upload.value.upload_headers, bytes)
        if (put !is ApiOutcome.Ok) return null
        if (firstMaterial.isEmpty()) firstMaterial = upload.value.material_id
    }
    val recognized = api.recognizeTitle(bearer, packId)
    if (recognized !is ApiOutcome.Ok) return null
    return PreparedPack(packId = packId, firstMaterialId = firstMaterial, title = recognized.value.first)
}

private fun saveAndImport(
    photoPaths: List<String>,
    packName: String,
    existingPackId: String,
    existingMaterialId: String,
): Pair<String, String>? {
    val bearer = AuthSession.currentAccess()
    if (bearer.isBlank()) return null
    val api = HttpIdentityApi()
    var packId = existingPackId
    var firstMaterial = existingMaterialId
    if (packId.isBlank() || firstMaterial.isBlank()) {
        val pack = api.createPack(bearer, packName)
        if (pack !is ApiOutcome.Ok) return null
        packId = pack.value.pack_id
        val files = photoPaths.mapNotNull { path ->
            val f = File(path)
            if (!f.exists()) null else f.readBytes().takeIf { it.isNotEmpty() }?.let { path to it }
        }
        if (files.isEmpty()) return null
        for ((path, bytes) in files) {
            val upload = api.createUploadUrl(bearer, packId, "camera", "image/jpeg", bytes.size.toLong(), File(path).name)
            if (upload !is ApiOutcome.Ok) return null
            val put = api.putMaterial(upload.value.upload_url, upload.value.upload_method, upload.value.upload_headers, bytes)
            if (put !is ApiOutcome.Ok) return null
            if (firstMaterial.isEmpty()) firstMaterial = upload.value.material_id
        }
    } else {
        val titled = api.setPackTitle(bearer, packId, packName)
        if (titled !is ApiOutcome.Ok) return null
    }
    val job = api.createImport(UUID.randomUUID().toString(), bearer, packId, firstMaterial, learningMode = "memory")
    if (job !is ApiOutcome.Ok) return null
    return job.value.job_id to job.value.pack_id
}

private fun requestAiReply(message: String, packId: String): String? {
    val bearer = AuthSession.currentAccess()
    if (bearer.isBlank()) return null
    return when (val outcome = HttpIdentityApi().aiChatReply(bearer, message, packId)) {
        is ApiOutcome.Ok -> outcome.value
        else -> null
    }
}

private fun loadMapNodes(bearer: String, packId: String): List<PackNodeView> {
    val raw = wireRequest(ApiConfig.BASE_URL, "GET", "/v1/knowledge/packs/$packId/map", bearer) ?: return emptyList()
    if (raw.status != 200) return emptyList()
    val map = runCatching { parseKnowledgePackMap(raw.text) }.getOrNull() ?: return emptyList()
    return map.nodes.map {
        PackNodeView(
            id = it.node_id,
            kind = it.kind,
            title = it.title,
            position = it.position.toInt(),
            crystal = it.crystal_state,
            cardCount = it.practice_card_count?.toInt() ?: 0,
            isCurrent = it.is_current == true,
            parentId = it.parent_id.orEmpty(),
            progress = it.progress_percent?.toInt(),
        )
    }
}
