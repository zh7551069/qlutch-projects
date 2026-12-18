package cn.com.qlutch.app.chat

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import cn.com.qlutch.app.ApiConfig
import cn.com.qlutch.app.AuthSession
import cn.com.qlutch.app.flow.ApiOutcome
import cn.com.qlutch.app.flow.HttpIdentityApi
import cn.com.qlutch.app.home.PackNodeView
import cn.com.qlutch.app.ui.ActionButton
import cn.com.qlutch.app.ui.ActionButtonType
import cn.com.qlutch.app.ui.CircleIconButton
import cn.com.qlutch.app.ui.LoadingSpinner
import cn.com.qlutch.app.ui.PackMenuPositionProvider
import cn.com.qlutch.app.ui.PublicIcon
import cn.com.qlutch.app.ui.PublicIconMark
import cn.com.qlutch.app.ui.PublicKnowledgeMap
import cn.com.qlutch.app.ui.PublicSheet
import cn.com.qlutch.app.ui.PublicTone
import cn.com.qlutch.app.ui.QlutchSurface
import cn.com.qlutch.app.ui.publicContentScale
import cn.com.qlutch.app.ui.showCapsule
import cn.com.qlutch.app.wireRequest
import dev.qlutch.contract.parseKnowledgePackMap
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.concurrent.thread

private val PageBg = Color(0xFFF6F8FF)
private val Ink = Color(0xFF0F172A)
private val Muted = Color(0xFF64748B)
private val CardLine = Color(0xFFE2E3E7)

class AiChatActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val fromFlow = intent.getBooleanExtra(EXTRA_FROM_FLOW, false)
        val paths = intent.getStringArrayListExtra(EXTRA_PHOTO_PATHS).orEmpty()
        setContent {
            QlutchSurface {
                AiChatScreen(
                    fromFlow = fromFlow,
                    photoPaths = paths,
                    onBack = { finish() },
                    onDeletedHome = {
                        setResult(RESULT_OK, Intent().putExtra(EXTRA_DELETE_HOME, true))
                        finish()
                    },
                    onGoHome = {
                        // 注册路径进入首页：清掉下面的注册流程（FlowActivity），返回键不会再回到注册拍照。
                        val home = Intent(this, cn.com.qlutch.app.MainActivity::class.java)
                            .putExtra(cn.com.qlutch.app.MainActivity.EXTRA_ACCESS, AuthSession.storageKey())
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        startActivity(home)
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
    onGoHome: () -> Unit = onDeletedHome,
) {
    val leaveScope = rememberCoroutineScope()
    // 保存面板「保存」成功后为 true；跨配置变更保留。
    var savedSuccessfully by rememberSaveable { mutableStateOf(false) }
    val firstPackMarked = remember { AtomicBoolean(false) }
    var leaving by remember { mutableStateOf(false) }

    suspend fun ensureFirstPackMarked() {
        if (!AiChatLogic.shouldMarkFirstPackDone(fromFlow, savedSuccessfully)) return
        if (firstPackMarked.get()) return
        val ok = withContext(Dispatchers.IO) { markFirstPackDone() }
        if (ok) firstPackMarked.set(true)
    }

    fun leave(toHome: Boolean) {
        if (!toHome) {
            onBack()
            return
        }
        if (leaving) return
        leaving = true
        leaveScope.launch {
            // 保存成功时的标记若失败，离开首页前再试一次，保证再次打开 App 按已完成进入首页。
            ensureFirstPackMarked()
            onGoHome()
        }
    }

    BackHandler(enabled = fromFlow) {
        leave(AiChatLogic.backGoesHome(fromFlow, savedSuccessfully))
    }
    var state by remember { mutableStateOf(AiChatLogic.State(title = "Qlutch AI")) }
    var showDelete by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    var showGear by remember { mutableStateOf(false) }
    var previewPath by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }
    var mapNodes by remember { mutableStateOf<List<PackNodeView>>(emptyList()) }
    var saving by remember { mutableStateOf(false) }
    var recognizing by remember { mutableStateOf(true) }
    var composerThinking by remember { mutableStateOf(false) }
    var retrying by remember { mutableStateOf(false) }

    fun runSave() {
        if (saving) return
        saving = true
        val name = state.packName.ifBlank { "未命名知识包" }
        val existingPack = state.packId
        val existingMaterial = state.firstMaterialId
        thread {
            val result = saveAndImport(
                photoPaths = photoPaths,
                packName = name,
                existingPackId = existingPack,
                existingMaterialId = existingMaterial,
            )
            Handler(Looper.getMainLooper()).post {
                saving = false
                if (result == null) {
                    state = AiChatLogic.onFailed(state.copy(packName = name))
                } else {
                    savedSuccessfully = true
                    if (AiChatLogic.shouldMarkFirstPackDone(fromFlow, true)) {
                        thread {
                            if (markFirstPackDone()) firstPackMarked.set(true)
                        }
                    }
                    state = AiChatLogic.onSaved(
                        state.copy(packName = name),
                        jobId = result.jobId,
                        packId = result.packId,
                        firstMaterialId = result.materialId,
                    )
                    showGear = false
                }
            }
        }
    }

    fun runRetryImport() {
        if (retrying) return
        if (!AiChatLogic.canRetryExistingJob(state)) {
            state = AiChatLogic.onRetry(state)
            return
        }
        retrying = true
        state = AiChatLogic.onRetry(state)
        val packId = state.packId
        val materialId = state.firstMaterialId
        thread {
            val jobId = retryImport(packId, materialId)
            Handler(Looper.getMainLooper()).post {
                retrying = false
                if (jobId == null) {
                    state = AiChatLogic.onFailed(state)
                } else {
                    state = state.copy(jobId = jobId, phase = AiChatLogic.Phase.GeneratingCards)
                }
            }
        }
    }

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
                    state = AiChatLogic.afterFirstThought(state, packName = prepared.title)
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

    BoxWithConstraints(Modifier.fillMaxSize().background(PageBg)) {
        val scale = publicContentScale(maxWidth.value)
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircleIconButton(
                    onClick = { leave(AiChatLogic.backGoesHome(fromFlow, savedSuccessfully)) },
                    scale = scale,
                ) {
                    PublicIconMark(PublicIcon.Back, Modifier.fillMaxSize(), PublicTone.ink)
                }
                Text(
                    state.title,
                    modifier = Modifier.weight(1f),
                    color = Ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Box {
                    CircleIconButton(onClick = { showMore = true }, scale = scale) {
                        PublicIconMark(PublicIcon.More, Modifier.fillMaxSize(), PublicTone.ink)
                    }
                    if (showMore) {
                        val density = LocalDensity.current
                        val gapX = with(density) { 0.dp.roundToPx() }
                        val gapY = with(density) { 8.dp.roundToPx() }
                        Popup(
                            popupPositionProvider = remember(gapX, gapY) { PackMenuPositionProvider(gapX, gapY) },
                            onDismissRequest = { showMore = false },
                            properties = PopupProperties(focusable = true),
                        ) {
                            AiChatMoreMenu(scale = scale) {
                                showMore = false
                                showDelete = true
                            }
                        }
                    }
                }
            }

            if (photoPaths.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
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
                            Box(
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.92f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                PublicIconMark(PublicIcon.Search, Modifier.size(12.dp), PublicTone.ink)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AiChatAvatarHeader(
                    thinking = state.phase == AiChatLogic.Phase.ThinkingFirst ||
                        recognizing ||
                        composerThinking ||
                        state.bubbles.any { it.thinking },
                )

                when (state.phase) {
                    AiChatLogic.Phase.ThinkingFirst -> Unit
                    AiChatLogic.Phase.Landing -> {
                        Text("学习方式", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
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
                            ActionButton(
                                type = ActionButtonType.Primary,
                                label = label,
                                onClick = {
                                    if (AiChatLogic.notesOrStepToast(state.mode)) {
                                        showCapsule(AiChatLogic.TOAST_CLOSED)
                                    } else {
                                        state = AiChatLogic.onStartMemory(state)
                                    }
                                },
                                scale = scale,
                                widthPx = null,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (state.packName.isNotBlank()) {
                            Text(
                                state.packName,
                                color = Muted,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    AiChatLogic.Phase.SaveSheet -> Unit
                    AiChatLogic.Phase.GeneratingCards -> {
                        Text(
                            "我们来学习 " + state.packName + "！",
                            color = Ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LoadingSpinner(color = Ink, size = 18.dp)
                            Text("正在生成题卡", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFF2F4FA))
                                .padding(horizontal = 14.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("已生成 " + state.generatedCount + " 张题卡", color = Ink, fontSize = 15.sp)
                            if (state.latestCardTitle.isNotBlank()) {
                                Text(state.latestCardTitle, color = Muted, fontSize = 13.sp)
                            }
                        }
                    }
                    AiChatLogic.Phase.MapReady -> {
                        Text(
                            "我们来学习 " + state.packName + "！",
                            color = Ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        PublicKnowledgeMap(nodes = mapNodes, scale = scale, showAdd = false, onOpen = {})
                        ActionButton(
                            type = ActionButtonType.Primary,
                            label = "查看知识包",
                            onClick = { onOpenPack(state.packId) },
                            scale = scale,
                            widthPx = null,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    AiChatLogic.Phase.Failed -> {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .border(1.dp, CardLine, RoundedCornerShape(14.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(AiChatLogic.FAIL_GENERATE, color = Ink, fontSize = 15.sp)
                            ActionButton(
                                type = ActionButtonType.Primary,
                                label = if (retrying) "重试中…" else "重试",
                                onClick = { runRetryImport() },
                                enabled = !retrying,
                                loading = retrying,
                                scale = scale,
                                widthPx = null,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                state.bubbles.forEach { bubble ->
                    val align = if (bubble.fromUser) Alignment.End else Alignment.Start
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = align) {
                        if (bubble.thinking) {
                            LoadingSpinner(color = Ink, size = 20.dp)
                        } else {
                            Text(
                                bubble.text,
                                modifier = Modifier
                                    .background(
                                        if (bubble.fromUser) Ink else Color.White,
                                        RoundedCornerShape(12.dp),
                                    )
                                    .padding(12.dp),
                                color = if (bubble.fromUser) Color.White else Ink,
                            )
                        }
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White)
                        .border(1.dp, CardLine, RoundedCornerShape(22.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    textStyle = TextStyle(color = Ink, fontSize = 15.sp),
                    decorationBox = { inner ->
                        if (draft.isEmpty()) Text("我想学...", color = Muted, fontSize = 15.sp)
                        inner()
                    },
                )
                if (draft.isNotBlank()) {
                    ActionButton(
                        type = ActionButtonType.Primary,
                        label = "发送",
                        onClick = {
                            val text = draft.trim()
                            if (text.isEmpty() || composerThinking) return@ActionButton
                            draft = ""
                            val thinkingId = UUID.randomUUID().toString()
                            state = state.copy(
                                bubbles = state.bubbles +
                                    AiChatLogic.ChatBubble(UUID.randomUUID().toString(), true, text) +
                                    AiChatLogic.ChatBubble(thinkingId, false, "", thinking = true),
                            )
                            composerThinking = true
                            thread {
                                val reply = requestAiReply(text, state.packId)
                                Handler(Looper.getMainLooper()).post {
                                    composerThinking = false
                                    state = state.copy(
                                        bubbles = state.bubbles
                                            .filterNot { it.id == thinkingId } +
                                            AiChatLogic.ChatBubble(
                                                UUID.randomUUID().toString(),
                                                false,
                                                reply ?: AiChatLogic.FAIL_GENERATE,
                                            ),
                                    )
                                }
                            }
                        },
                        enabled = !composerThinking,
                        scale = scale,
                        hugWidth = true,
                        widthPx = null,
                    )
                }
            }
        }

        if (state.phase == AiChatLogic.Phase.SaveSheet) {
            PublicSheet(
                onDismiss = { state = AiChatLogic.onCancelSave(state) },
                onClose = { state = AiChatLogic.onCancelSave(state) },
                title = {
                    Text("保存题卡到", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                },
                footer = {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ActionButton(
                            type = ActionButtonType.Primary,
                            label = if (saving) "保存中…" else "保存",
                            onClick = { runSave() },
                            enabled = !saving,
                            loading = saving,
                            scale = scale,
                            widthPx = null,
                            modifier = Modifier.weight(1f),
                        )
                        CircleIconButton(onClick = { showGear = true }, scale = scale) {
                            PublicIconMark(PublicIcon.Settings, Modifier.fillMaxSize(), PublicTone.ink)
                        }
                    }
                },
            ) {
                Text("新知识包名称", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                SaveNameField(
                    value = state.packName,
                    onValueChange = { state = state.copy(packName = it) },
                    onClear = { state = state.copy(packName = "") },
                )
            }
        }

        if (showGear) {
            PublicSheet(
                onDismiss = { showGear = false },
                onClose = { showGear = false },
                title = {
                    Text("保存到知识包", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                },
                footer = {
                    ActionButton(
                        type = ActionButtonType.Primary,
                        label = if (saving) "保存中…" else "保存",
                        onClick = { runSave() },
                        enabled = !saving,
                        loading = saving,
                        scale = scale,
                        widthPx = null,
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    )
                },
            ) {
                Text("新知识包名称", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                SaveNameField(
                    value = state.packName,
                    onValueChange = { state = state.copy(packName = it) },
                    onClear = { state = state.copy(packName = "") },
                )
                Spacer(Modifier.height(16.dp))
                GearSwitchRow(
                    label = "目标题卡数",
                    on = state.gear.targetCardsOn,
                    onChange = { state = state.copy(gear = state.gear.copy(targetCardsOn = it)) },
                )
                if (state.gear.targetCardsOn) {
                    Spacer(Modifier.height(8.dp))
                    SaveNameField(
                        value = state.gear.targetCards,
                        onValueChange = {
                            state = state.copy(gear = state.gear.copy(targetCards = it.filter { ch -> ch.isDigit() }))
                        },
                        onClear = { state = state.copy(gear = state.gear.copy(targetCards = "")) },
                        placeholder = "输入数字",
                    )
                }
                Spacer(Modifier.height(12.dp))
                GearSwitchRow(
                    label = "给 AI 添加说明",
                    on = state.gear.aiNoteOn,
                    onChange = { state = state.copy(gear = state.gear.copy(aiNoteOn = it)) },
                )
                if (state.gear.aiNoteOn) {
                    Spacer(Modifier.height(8.dp))
                    TextField(
                        value = state.gear.aiNote,
                        onValueChange = { state = state.copy(gear = state.gear.copy(aiNote = it)) },
                        modifier = Modifier.fillMaxWidth().height(96.dp),
                        placeholder = { Text("可填写希望关注的主题等补充说明", color = Muted) },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedIndicatorColor = CardLine,
                            unfocusedIndicatorColor = CardLine,
                        ),
                    )
                }
                Spacer(Modifier.height(12.dp))
                GearSwitchRow(
                    label = "保留原文",
                    on = state.gear.keepOriginal,
                    onChange = { state = state.copy(gear = state.gear.copy(keepOriginal = it)) },
                )
            }
        }

        if (showDelete) {
            Dialog(onDismissRequest = { showDelete = false }) {
                Column(
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(AiChatLogic.DELETE_CONFIRM, color = Ink, fontSize = 16.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ActionButton(
                            type = ActionButtonType.Secondary,
                            label = "取消",
                            onClick = { showDelete = false },
                            scale = scale,
                            hugWidth = true,
                            widthPx = null,
                        )
                        ActionButton(
                            type = ActionButtonType.Primary,
                            label = "删除",
                            onClick = {
                                showDelete = false
                                if (AiChatLogic.deleteGoesHome(fromFlow)) leave(true) else onDeletedHome()
                            },
                            scale = scale,
                            hugWidth = true,
                            widthPx = null,
                        )
                    }
                }
            }
        }

        previewPath?.let { path ->
            Dialog(onDismissRequest = { previewPath = null }) {
                val bmp = remember(path) {
                    runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black)
                        .clickable { previewPath = null },
                ) {
                    if (bmp != null) {
                        Image(bmp, null, Modifier.fillMaxWidth(), contentScale = ContentScale.Fit)
                    }
                }
            }
        }
    }
}

@Composable
private fun AiChatAvatarHeader(thinking: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(Ink),
                contentAlignment = Alignment.Center,
            ) {
                Text("Q", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Text("Qlutch AI", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        if (thinking) {
            LoadingSpinner(color = Ink, size = 22.dp, modifier = Modifier.padding(start = 7.dp))
        }
    }
}

@Composable
private fun AiChatMoreMenu(scale: Float, onDelete: () -> Unit) {
    val shape = RoundedCornerShape((16f * scale).dp)
    Column(
        Modifier
            .width((210f * scale).dp)
            .clip(shape)
            .background(Color.White)
            .border(1.dp, Color(0xFFEDEEF2), shape),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height((44f * scale).dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onDelete,
                )
                .padding(horizontal = (16f * scale).dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("删除聊天", color = Ink, fontSize = (16f * scale).sp, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun SaveNameField(
    value: String,
    onValueChange: (String) -> Unit,
    onClear: () -> Unit,
    placeholder: String = "新知识包名称",
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(1.dp, CardLine, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            textStyle = TextStyle(color = Ink, fontSize = 15.sp),
            singleLine = true,
            decorationBox = { inner ->
                if (value.isEmpty()) Text(placeholder, color = Muted, fontSize = 15.sp)
                inner()
            },
        )
        if (value.isNotEmpty()) {
            Box(
                Modifier.size(24.dp).clip(CircleShape).clickable(onClick = onClear),
                contentAlignment = Alignment.Center,
            ) {
                PublicIconMark(PublicIcon.Close, Modifier.size(14.dp), Muted)
            }
        }
    }
}

@Composable
private fun GearSwitchRow(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = on,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Ink, checkedThumbColor = Color.White),
        )
    }
}

@Composable
private fun ModeCard(title: String, subtitle: String?, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Ink else Color.White)
            .border(1.dp, if (selected) Ink else CardLine, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Text(title, color = if (selected) Color.White else Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        if (!subtitle.isNullOrBlank()) {
            Text(subtitle, color = if (selected) Color.White.copy(alpha = 0.8f) else Muted, fontSize = 13.sp)
        }
    }
}

private data class PreparedPack(val title: String)

private data class SaveResult(val jobId: String, val packId: String, val materialId: String)

private fun preparePackAndRecognize(photoPaths: List<String>): PreparedPack? {
    val bearer = AuthSession.currentAccess()
    if (bearer.isBlank()) return null
    val api = HttpIdentityApi()
    val images = photoPaths.mapNotNull { path ->
        val f = File(path)
        if (!f.exists()) null else f.readBytes().takeIf { it.isNotEmpty() }?.let { "image/jpeg" to it }
    }
    if (images.isEmpty()) return null
    val recognized = api.recognizeTitle(bearer, images)
    if (recognized !is ApiOutcome.Ok) return null
    val title = recognized.value.trim()
    if (title.isEmpty()) return null
    return PreparedPack(title = title)
}

private fun saveAndImport(
    photoPaths: List<String>,
    packName: String,
    existingPackId: String = "",
    existingMaterialId: String = "",
): SaveResult? {
    val bearer = AuthSession.currentAccess()
    if (bearer.isBlank()) return null
    val api = HttpIdentityApi()
    val packId: String
    val materialId: String
    if (existingPackId.isNotBlank() && existingMaterialId.isNotBlank()) {
        packId = existingPackId
        materialId = existingMaterialId
    } else {
        val pack = api.createPack(bearer, packName)
        if (pack !is ApiOutcome.Ok) return null
        packId = pack.value.pack_id
        val files = photoPaths.mapNotNull { path ->
            val f = File(path)
            if (!f.exists()) null else f.readBytes().takeIf { it.isNotEmpty() }?.let { path to it }
        }
        if (files.isEmpty()) return null
        var firstMaterial = ""
        for ((path, bytes) in files) {
            val upload = api.createUploadUrl(
                bearer,
                packId,
                "camera",
                "image/jpeg",
                bytes.size.toLong(),
                File(path).name,
            )
            if (upload !is ApiOutcome.Ok) return null
            val put = api.putMaterial(
                upload.value.upload_url,
                upload.value.upload_method,
                upload.value.upload_headers,
                bytes,
            )
            if (put !is ApiOutcome.Ok) return null
            if (firstMaterial.isEmpty()) firstMaterial = upload.value.material_id
        }
        materialId = firstMaterial
        if (materialId.isEmpty()) return null
    }
    val job = api.createImport(
        UUID.randomUUID().toString(),
        bearer,
        packId,
        materialId,
        learningMode = "memory",
    )
    if (job !is ApiOutcome.Ok) return null
    return SaveResult(job.value.job_id, job.value.pack_id, materialId)
}

/** 复用「跳过首包」接口：只把账号首包步骤记为完成（has_first_pack=true），不建包、不建作业；幂等。 */
private fun markFirstPackDone(): Boolean {
    val bearer = AuthSession.currentAccess()
    if (bearer.isBlank()) return false
    return HttpIdentityApi().skipFirstPack(UUID.randomUUID().toString(), bearer) is ApiOutcome.Ok
}

private fun retryImport(packId: String, materialId: String): String? {
    val bearer = AuthSession.currentAccess()
    if (bearer.isBlank()) return null
    val job = HttpIdentityApi().createImport(
        UUID.randomUUID().toString(),
        bearer,
        packId,
        materialId,
        learningMode = "memory",
    )
    return (job as? ApiOutcome.Ok)?.value?.job_id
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
