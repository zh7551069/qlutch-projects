package cn.com.qlutch.app.home

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.R
import cn.com.qlutch.app.flow.ApiOutcome
import cn.com.qlutch.app.flow.FlowLogic
import cn.com.qlutch.app.flow.HttpIdentityApi
import cn.com.qlutch.app.media.PhotoQualityCompressor
import cn.com.qlutch.app.splash.ReduceMotion
import cn.com.qlutch.app.ui.CircleIconButton
import cn.com.qlutch.app.ui.CircleIconKind
import cn.com.qlutch.app.ui.CircleIconMark
import cn.com.qlutch.app.ui.PublicSheet
import cn.com.qlutch.app.ui.SearchCapsule
import cn.com.qlutch.app.welcome.WelcomeType
import kotlinx.coroutines.delay

private val photoPageLight = Color(0xFFF9FAFC)
private val photoPage: Color
    get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else photoPageLight
private val ink = Color(0xFF0F172A)
private val muted = Color(0xFF7C848F)
private val slate = Color(0xFF64748B)
private val line = Color(0xFFE1E8F0)
private val slot = Color(0xFFF1F4F9)
private val well = Color(0xFFF2F5F7)
private val play = Color(0xFF6C5CE7)
private val playDisabled = Color(0x666C5CE7)
private val dim = Color(0x73171733)
private val mint = Color(0xFF00BFA6)
private val pink = Color(0xFFD244EE)
private val semi = WelcomeType.notoSemiBold
private val regular = WelcomeType.notoRegular
private val bold = WelcomeType.notoExtraBold
private val mediumFace = FontFamily(Font(R.font.noto_sans_sc_medium, FontWeight.Medium))

@Composable
internal fun ImportSheetHost(
    accessToken: String,
    entry: ImportEntry,
    knownPacks: List<KnownPack>,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit,
    onOpenRecording: (String, String) -> Unit,
    onOpenAiChat: (List<String>) -> Unit = { onDismiss() },
    onOpenMining: (String, String, String) -> Unit = { _, _, _ -> onDismiss() },
    appendPackId: String = "",
    includeRecording: Boolean = false,
) {
    val context = LocalContext.current
    val bridge = remember(entry, knownPacks) { SheetBridge(entry, knownPacks) }
    val captureHandle = remember(entry) { ImportCaptureHandle() }
    var state by remember(entry) { mutableStateOf(bridge.logic) }
    var preview by remember(entry) { mutableStateOf<ImageBitmap?>(null) }
    var shots by remember(entry) { mutableStateOf<List<ImportShot>>(emptyList()) }
    var pickToken by remember { mutableIntStateOf(0) }
    var pickKind by remember { mutableStateOf("") }
    var cameraGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var requestCamera: () -> Unit = {}
    bridge.publish = { next, image, shotList ->
        state = next
        preview = image
        shots = shotList
    }
    bridge.onCommand = onCommand@{ command, next ->
        when (command) {
            ImportCommand.Dismiss -> {
                bridge.session += 1
                onDismiss()
            }
            ImportCommand.ToastClosed -> {
                cn.com.qlutch.app.ui.showCapsule(ImportSheetLogic.TOAST_CLOSED)
                onToast(ImportSheetLogic.TOAST_CLOSED)
            }
            ImportCommand.PickAlbum -> {
                if (!PhotoQualityCompressor.canAddShot(bridge.shots.size)) return@onCommand
                pickKind = "album"
                pickToken += 1
            }
            ImportCommand.PickFile -> {
                pickKind = "file"
                pickToken += 1
            }
            ImportCommand.Capture -> {
                if (!PhotoQualityCompressor.canAddShot(bridge.shots.size)) return@onCommand
                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                cameraGranted = granted
                if (granted) takeSheetPhoto(context, captureHandle, bridge) else requestCamera()
            }
            is ImportCommand.Submit -> {
                val captured = bridge.session
                val bytes = if (command.source == ImportSheetLogic.SOURCE_NOTE) {
                    next.note.trim().toByteArray(Charsets.UTF_8)
                } else {
                    bridge.payload
                }
                val type = if (command.source == ImportSheetLogic.SOURCE_NOTE) "text/plain" else bridge.payloadType.ifBlank { "application/octet-stream" }
                val name = if (command.source == ImportSheetLogic.SOURCE_NOTE) null else bridge.payloadName
                if (bytes == null || bytes.isEmpty() || !allowedSource(command.source)) {
                    bridge.dispatch(ImportEvent.Finished(false))
                } else {
                    submitExisting(accessToken, command.source, type, bytes, name, appendPackId) { job ->
                        if (captured != bridge.session) return@submitExisting
                        if (job == null) {
                            bridge.dispatch(ImportEvent.Finished(false))
                        } else {
                            bridge.dispatch(ImportEvent.Finished(true, job.jobId, job.packId, job.materialId))
                        }
                    }
                }
            }
            ImportCommand.Failed -> {
                cn.com.qlutch.app.ui.showCapsule(ImportSheetLogic.TOAST_FAILED)
                onToast(ImportSheetLogic.TOAST_FAILED)
            }
            is ImportCommand.OpenRecording -> {
                bridge.session += 1
                onOpenRecording(command.packId, command.title)
                onDismiss()
            }
            is ImportCommand.OpenAiChat -> {
                if (shots.isEmpty()) return@onCommand
                val paths = shots.take(5).mapIndexedNotNull { index, shot ->
                    runCatching {
                        val file = java.io.File(context.cacheDir, "ai-chat-shot-$index.jpg")
                        file.writeBytes(shot.bytes)
                        file.absolutePath
                    }.getOrNull()
                }
                onOpenAiChat(paths)
            }
            is ImportCommand.OpenMining -> {
                bridge.session += 1
                onOpenMining(command.jobId, command.packId, command.materialId)
            }
            null -> Unit
        }
    }

    val askCamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        cameraGranted = granted
    }
    requestCamera = { askCamera.launch(Manifest.permission.CAMERA) }
    val album = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) {
            bridge.dispatch(ImportEvent.PickCancelled)
            return@rememberLauncherForActivityResult
        }
        deliverPick(context, bridge, uri, "image/jpeg", ImportSheetLogic.SOURCE_CAMERA)
    }
    val file = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) {
            bridge.dispatch(ImportEvent.PickCancelled)
            return@rememberLauncherForActivityResult
        }
        deliverPick(context, bridge, uri, "application/octet-stream", ImportSheetLogic.SOURCE_FILE)
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        val uri = data?.data ?: data?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
        if (uri == null) {
            bridge.dispatch(ImportEvent.PickCancelled)
            return@rememberLauncherForActivityResult
        }
        deliverPick(context, bridge, uri, "image/jpeg", ImportSheetLogic.SOURCE_CAMERA)
    }
    val photoVisible = ImportSheetLogic.showsPhotoPage(state)
    LaunchedEffect(photoVisible) {
        if (!photoVisible) return@LaunchedEffect
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        cameraGranted = granted
        if (!granted) askCamera.launch(Manifest.permission.CAMERA)
    }
    LaunchedEffect(pickToken) {
        if (pickToken == 0) return@LaunchedEffect
        when (pickKind) {
            "album" -> when (ImportSheetLogic.albumRoute(ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(context))) {
                ImportSheetLogic.AlbumRoute.SystemPhotoPicker ->
                    album.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                ImportSheetLogic.AlbumRoute.DeviceGallery -> openDeviceGallery(gallery)
            }
            "file" -> {
                try {
                    file.launch("*/*")
                } catch (_: ActivityNotFoundException) {
                    bridge.dispatch(ImportEvent.PickCancelled)
                }
            }
        }
    }
    LaunchedEffect(entry) {
        if (bridge.consumeFileLaunch()) bridge.dispatch(ImportEvent.File)
    }
    Box(Modifier.fillMaxSize().drawStatusBarBand(androidx.compose.ui.res.colorResource(cn.com.qlutch.app.R.color.page_background))) {
        if (photoVisible) {
            PhotoFrame(state, preview, shots, cameraGranted, captureHandle, { bridge.removeShot(it) }) { bridge.dispatch(it) }
        } else if (!ImportSheetLogic.holdsFilePicker(state)) {
            val reduce = remember { ReduceMotion.isEnabled(context) }
            val label = importSheetTitle(state.frame)
            PublicSheet(
                onDismiss = { bridge.dispatch(ImportEvent.Dim) },
                reduceMotion = reduce,
                onClose = if (label == null) null else {
                    { bridge.dispatch(ImportEvent.Close) }
                },
                title = label?.let { text ->
                    {
                        Text(
                            text,
                            color = cn.com.qlutch.app.ui.qlutchInk(ink),
                            fontSize = 17.sp,
                            fontFamily = bold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                },
            ) {
                when (state.frame) {
                    ImportFrame.Plus -> PlusSheet(includeRecording) { bridge.dispatch(it) }
                    ImportFrame.More -> MoreSheet { bridge.dispatch(it) }
                    ImportFrame.ChoosePack -> ChoosePackSheet(state) { bridge.dispatch(it) }
                    ImportFrame.Record -> RecordSheet(state) { bridge.dispatch(it) }
                    ImportFrame.Note -> NoteSheet(state) { bridge.dispatch(it) }
                    ImportFrame.Video -> VideoSheet(state) { bridge.dispatch(it) }
                    else -> Unit
                }
            }
        }
    }
}

private fun importSheetTitle(frame: ImportFrame): String? = when (frame) {
    ImportFrame.ChoosePack -> "选择知识包"
    ImportFrame.Record -> "把这段录音放到哪个知识包？"
    ImportFrame.Note -> "从笔记导入"
    ImportFrame.Video -> "从视频链接导入"
    else -> null
}

@Composable
private fun PlusSheet(includeRecording: Boolean, onEvent: (ImportEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ImportSheetLogic.plusLabels(includeRecording).forEach { label ->
                EntryRow(label) {
                    if (label == "录音") onEvent(ImportEvent.More(label)) else onEvent(ImportEvent.Plus(label))
                }
            }
        }
        Privacy(12)
    }
}

@Composable
private fun MoreSheet(onEvent: (ImportEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ImportSheetLogic.moreEntries.forEach { label ->
            EntryRow(label) { onEvent(ImportEvent.More(label)) }
        }
    }
}

@Composable
private fun ChoosePackSheet(state: ImportState, onEvent: (ImportEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SearchField(state.packQuery) { onEvent(ImportEvent.Search(it)) }
        Column {
            ImportSheetLogic.visiblePacks(state).forEach { title ->
                Row(
                    Modifier.fillMaxWidth().quietClick { onEvent(ImportEvent.SelectPack(title)) }.padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(packColor(title)))
                    Text(title, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontSize = 16.sp, fontFamily = semi, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun RecordSheet(state: ImportState, onEvent: (ImportEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("选择知识包", color = cn.com.qlutch.app.ui.qlutchInk(ink), fontSize = 13.sp, fontFamily = regular)
        val recordTitle = ImportSheetLogic.recordPackTitle(state)
        Row(
            Modifier.fillMaxWidth().height(50.dp).border(1.dp, cn.com.qlutch.app.ui.qlutchBorder(line), RoundedCornerShape(25.dp)).padding(horizontal = 16.dp).quietClick { onEvent(ImportEvent.TogglePacks) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(packColor(recordTitle)))
            Text(recordTitle, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontSize = 16.sp, fontFamily = semi, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Chevron()
        }
        if (state.packMenu) {
            Column(Modifier.fillMaxWidth().heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
                state.knownPacks.forEach { pack ->
                    val title = pack.title.ifBlank { "未命名知识包" }
                    Row(
                        Modifier.fillMaxWidth().quietClick { onEvent(ImportEvent.SelectKnown(pack.id)) }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(packColor(title)))
                        Text(title, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontSize = 16.sp, fontFamily = semi, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().quietClick { onEvent(ImportEvent.NewPack) }, horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            Text("新建知识包", color = cn.com.qlutch.app.ui.qlutchInk(ink), fontSize = 14.sp, fontFamily = semi, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(4.dp))
            PlusMark(Modifier.size(20.dp))
        }
        Privacy(12)
        PlayButton("保存", enabled = true) { onEvent(ImportEvent.SaveRecording) }
    }
}

@Composable
private fun NoteSheet(state: ImportState, onEvent: (ImportEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        BasicTextField(
            value = state.note,
            onValueChange = { onEvent(ImportEvent.Note(it)) },
            textStyle = TextStyle(color = cn.com.qlutch.app.ui.qlutchInk(ink), fontSize = 15.sp, lineHeight = 22.sp, fontFamily = regular),
            cursorBrush = SolidColor(play),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 220.dp)
                .border(1.dp, cn.com.qlutch.app.ui.qlutchBorder(line), RoundedCornerShape(22.dp))
                .padding(16.dp),
            decorationBox = { inner ->
                Box {
                    if (state.note.isEmpty()) {
                        Text("在这里粘贴笔记…", color = cn.com.qlutch.app.ui.qlutchMuted(slate), fontSize = 15.sp, lineHeight = 22.sp, fontFamily = regular)
                    }
                    inner()
                }
            },
        )
        Privacy(12)
        PlayButton(ImportSheetLogic.CONTINUE, ImportSheetLogic.continueEnabled(state)) { onEvent(ImportEvent.Continue) }
    }
}

@Composable
private fun VideoSheet(state: ImportState, onEvent: (ImportEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("视频链接", color = cn.com.qlutch.app.ui.qlutchInk(ink), fontSize = 13.sp, fontFamily = regular)
        BasicTextField(
            value = state.videoLink,
            onValueChange = { onEvent(ImportEvent.Video(it)) },
            textStyle = TextStyle(color = cn.com.qlutch.app.ui.qlutchInk(ink), fontSize = 15.sp, fontFamily = regular),
            cursorBrush = SolidColor(play),
            modifier = Modifier.fillMaxWidth().height(50.dp).border(1.dp, cn.com.qlutch.app.ui.qlutchBorder(line), RoundedCornerShape(25.dp)).padding(horizontal = 20.dp, vertical = 14.dp),
            decorationBox = { inner ->
                Box {
                    if (state.videoLink.isEmpty()) {
                        Text("粘贴抖音、B 站等视频链接", color = cn.com.qlutch.app.ui.qlutchMuted(slate), fontSize = 15.sp, fontFamily = regular)
                    }
                    inner()
                }
            },
        )
        Privacy(12)
        PlayButton(ImportSheetLogic.CONTINUE, enabled = false) { onEvent(ImportEvent.Continue) }
    }
}

@Composable
private fun PhotoFrame(
    state: ImportState,
    preview: ImageBitmap?,
    shots: List<ImportShot>,
    cameraGranted: Boolean,
    captureHandle: ImportCaptureHandle,
    onRemoveShot: (Int) -> Unit,
    onEvent: (ImportEvent) -> Unit,
) {
    val bindCamera = cameraGranted && (state.frame == ImportFrame.PhotoEmpty || state.frame == ImportFrame.PhotoReady)
    Box(Modifier.fillMaxSize().background(photoPage).drawStatusBarBand(photoPage).statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.size(40.dp))
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Glyph("拍照", Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(ImportSheetLogic.TITLE_PHOTO, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontSize = 17.sp, fontFamily = bold, fontWeight = FontWeight.Bold)
                }
                CloseButton { onEvent(ImportEvent.Close) }
            }
            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).background(cn.com.qlutch.app.ui.qlutchSurface(slot))) {
                    if (bindCamera) {
                        ImportCameraPreview(captureHandle, Modifier.fillMaxSize())
                    } else if (preview != null && state.frame != ImportFrame.PhotoEmpty) {
                        Image(preview, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    } else if (state.frame == ImportFrame.PhotoReady || state.frame == ImportFrame.PhotoUploading) {
                        TextbookPage()
                    }
                    if (ImportSheetLogic.showShutter(state) && PhotoQualityCompressor.canAddShot(shots.size)) {
                        Shutter(Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)) { onEvent(ImportEvent.Shutter) }
                    }
                    if (state.frame == ImportFrame.PhotoUploading) UploadingOverlay()
                }
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (state.frame != ImportFrame.PhotoEmpty && shots.isNotEmpty()) {
                    shots.forEach { shot ->
                        PhotoThumb(shot.preview) { onRemoveShot(shot.id) }
                    }
                } else if (state.frame != ImportFrame.PhotoEmpty) {
                    listOf(SampleSlot.Cover, SampleSlot.Toc, SampleSlot.Page).filter { it in state.slots }.forEach { slotKind ->
                        SampleThumb(slotKind) { onEvent(ImportEvent.CloseSlot(slotKind)) }
                    }
                }
                if (PhotoQualityCompressor.canAddShot(shots.size)) {
                    AddTile { onEvent(ImportEvent.Add) }
                }
            }
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Privacy(13)
                PlayButton(ImportSheetLogic.CONTINUE, ImportSheetLogic.continueEnabled(state)) { onEvent(ImportEvent.Continue) }
            }
        }
        if (state.menu) {
            Box(Modifier.fillMaxSize().quietClick { onEvent(ImportEvent.DismissMenu) })
            SourceMenu(
                Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 210.dp).quietClick { },
            ) { label ->
                if (label == "相册") onEvent(ImportEvent.Album) else onEvent(ImportEvent.File)
            }
        }
    }
}

@Composable
private fun SourceMenu(modifier: Modifier, onRow: (String) -> Unit) {
    Column(
        modifier
            .width(200.dp)
            .shadow(8.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(cn.com.qlutch.app.ui.qlutchSurface()),
    ) {
        ImportSheetLogic.sourceRows.forEachIndexed { index, label ->
            if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(cn.com.qlutch.app.ui.qlutchBorder(line)))
            Row(
                Modifier.fillMaxWidth().quietClick { onRow(label) }.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Glyph(label, Modifier.size(20.dp))
                Text(label, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontSize = 15.sp, fontFamily = mediumFace, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun TextbookPage() {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Column(
            Modifier.fillMaxSize().shadow(4.dp, RoundedCornerShape(4.dp)).clip(RoundedCornerShape(4.dp)).background(Color.White).padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("马克思主义基本原理", color = muted, fontSize = 11.sp, fontFamily = semi, fontWeight = FontWeight.SemiBold)
                Text("12", color = muted, fontSize = 11.sp, fontFamily = regular)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(cn.com.qlutch.app.ui.qlutchBorder(line)))
            Text("第一章  世界的物质性及发展规律", color = ink, fontSize = 16.sp, lineHeight = 24.sp, fontFamily = bold, fontWeight = FontWeight.Bold)
            Text("一、世界的物质性", color = ink, fontSize = 14.sp, lineHeight = 22.sp, fontFamily = semi, fontWeight = FontWeight.SemiBold)
            Text(
                "认识世界，首先要搞清楚物质与意识的关系。本节以短例说明：物质是不依赖于意识、又能为意识所反映的客观实在。这段文字仅作拍照占位，不代表实际课程内容。\n\n学习时可先对照目录里的章节标题，看清整体提纲，再进入各篇论述。",
                color = ink,
                fontSize = 13.sp,
                lineHeight = 22.sp,
                fontFamily = regular,
            )
            Text("二、物质的存在方式", color = ink, fontSize = 14.sp, lineHeight = 22.sp, fontFamily = semi, fontWeight = FontWeight.SemiBold)
            Text(
                "运动是物质的存在方式和固有属性。下面的例句只用来填充书页版式，帮助识别这是一张已拍下的教材内页。",
                color = ink,
                fontSize = 13.sp,
                lineHeight = 22.sp,
                fontFamily = regular,
            )
            Spacer(Modifier.weight(1f))
            Text("·  12  ·", color = muted, fontSize = 11.sp, fontFamily = regular, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun SampleThumb(slot: SampleSlot, onClose: () -> Unit) {
    Box(Modifier.size(80.dp).clip(RoundedCornerShape(16.dp)).background(if (slot == SampleSlot.Cover) play else Color.White)) {
        when (slot) {
            SampleSlot.Cover -> Column(Modifier.fillMaxSize().padding(top = 14.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("示例教材", color = Color.White.copy(alpha = 0.8f), fontSize = 7.sp, fontFamily = regular)
                Text("马克思主义\n基本原理", color = Color.White, fontSize = 10.sp, lineHeight = 13.sp, fontFamily = bold, fontWeight = FontWeight.Bold)
            }
            SampleSlot.Toc -> Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("目录", color = ink, fontSize = 9.sp, fontFamily = bold, fontWeight = FontWeight.Bold)
                listOf(54, 64, 48, 58, 42).forEach { Bar(it) }
            }
            SampleSlot.Page -> Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(Modifier.fillMaxWidth().height(2.dp).clip(RoundedCornerShape(1.dp)).background(play))
                Text("第一章", color = ink, fontSize = 8.sp, fontFamily = bold, fontWeight = FontWeight.Bold)
                listOf(64, 58, 62, 44).forEach { Bar(it) }
            }
        }
        Box(
            Modifier.align(Alignment.TopEnd).padding(4.dp).size(20.dp).shadow(2.dp, CircleShape).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface()).quietClick(onClose),
            contentAlignment = Alignment.Center,
        ) { CloseMark(Modifier.size(10.dp)) }
    }
}

@Composable
private fun Bar(width: Int) {
    Box(Modifier.width(width.dp).height(3.dp).clip(RoundedCornerShape(1.5.dp)).background(cn.com.qlutch.app.ui.qlutchBorder(line)))
}

@Composable
private fun PhotoThumb(image: ImageBitmap, onClose: () -> Unit) {
    Box(Modifier.size(80.dp).clip(RoundedCornerShape(16.dp))) {
        Image(image, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(
            Modifier.align(Alignment.TopEnd).padding(4.dp).size(20.dp).shadow(1.dp, CircleShape).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface()).quietClick(onClose),
            contentAlignment = Alignment.Center,
        ) { CloseMark(Modifier.size(10.dp)) }
    }
}

@Composable
private fun AddTile(onClick: () -> Unit) {
    Box(
        Modifier.size(80.dp).clip(RoundedCornerShape(16.dp)).background(cn.com.qlutch.app.ui.qlutchSurface()).quietClick(onClick),
        contentAlignment = Alignment.Center,
    ) { PlusMark(Modifier.size(20.dp)) }
}

@Composable
private fun Shutter(modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.size(76.dp).shadow(6.dp, CircleShape).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface()).border(4.dp, play, CircleShape).quietClick(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(58.dp).clip(CircleShape).border(1.5.dp, cn.com.qlutch.app.ui.qlutchBorder(line), CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface()))
    }
}

@Composable
private fun UploadingOverlay() {
    val sweep by rememberInfiniteTransition(label = "upload").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
        label = "sweep",
    )
    Column(
        Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).background(dim),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Canvas(Modifier.size(64.dp)) {
            drawCircle(color = Color.White.copy(alpha = 0.16f))
            drawArc(color = Color.White.copy(alpha = 0.35f), startAngle = 0f, sweepAngle = 360f, useCenter = false, style = Stroke(5.dp.toPx()))
            rotate(sweep) {
                drawArc(color = Color.White, startAngle = -90f, sweepAngle = 270f, useCenter = false, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        Text("上传中", color = Color.White, fontSize = 16.sp, fontFamily = semi, fontWeight = FontWeight.SemiBold)
        Box(Modifier.width(140.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.28f))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(92f / 140f).background(Color.White))
        }
    }
}

@Composable
private fun EntryRow(label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().border(1.dp, cn.com.qlutch.app.ui.qlutchBorder(line), RoundedCornerShape(22.dp)).quietClick(onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface(well)), contentAlignment = Alignment.Center) {
            Glyph(label, Modifier.size(20.dp))
        }
        Text(label, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontSize = 16.sp, fontFamily = semi, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit) {
    val scale = tabScale(LocalConfiguration.current.screenWidthDp.toFloat())
    SearchCapsule(
        text = value,
        placeholder = "搜索知识包",
        onChange = onChange,
        onClear = { onChange("") },
        showClear = value.isNotEmpty(),
        scale = scale,
        submitState = true,
    )
}

@Composable
private fun PlayButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(25.dp)).background(if (enabled) play else playDisabled).then(if (enabled) Modifier.quietClick(onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontSize = 16.sp, fontFamily = semi, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Privacy(size: Int) {
    Text(ImportSheetLogic.PRIVACY, color = cn.com.qlutch.app.ui.qlutchMuted(muted), fontSize = size.sp, fontFamily = regular, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
}

@Composable
private fun CloseButton(onClick: () -> Unit) {
    val scale = tabScale(LocalConfiguration.current.screenWidthDp.toFloat())
    CircleIconButton(
        onClick = onClick,
        scale = scale,
        icon = { CircleIconMark(CircleIconKind.Close, Modifier.fillMaxSize()) },
    )
}

@Composable
private fun Chevron() {
    val paintInk = cn.com.qlutch.app.ui.qlutchInk(ink)
    Canvas(Modifier.size(16.dp)) {
        val paint = paintInk
        drawLine(paint, Offset(size.width * 0.2f, size.height * 0.34f), Offset(size.width * 0.5f, size.height * 0.66f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
        drawLine(paint, Offset(size.width * 0.5f, size.height * 0.66f), Offset(size.width * 0.8f, size.height * 0.34f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
private fun PlusMark(modifier: Modifier) {
    val glyphInk = cn.com.qlutch.app.ui.qlutchInk(ink)
    Canvas(modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val h = size.minDimension * 0.32f
        drawLine(glyphInk, Offset(c.x - h, c.y), Offset(c.x + h, c.y), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
        drawLine(glyphInk, Offset(c.x, c.y - h), Offset(c.x, c.y + h), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
private fun CloseMark(modifier: Modifier) {
    val glyphInk = cn.com.qlutch.app.ui.qlutchInk(ink)
    Canvas(modifier) {
        drawLine(glyphInk, Offset(0f, 0f), Offset(size.width, size.height), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
        drawLine(glyphInk, Offset(size.width, 0f), Offset(0f, size.height), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
private fun Glyph(name: String, modifier: Modifier) {
    val glyphInk = cn.com.qlutch.app.ui.qlutchInk(ink)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
        when (name) {
            "拍照", "相册" -> {
                drawRoundRect(glyphInk, topLeft = Offset(w * 0.08f, h * 0.28f), size = Size(w * 0.84f, h * 0.56f), cornerRadius = CornerRadius(w * 0.12f), style = stroke)
                drawCircle(glyphInk, radius = w * 0.16f, center = Offset(w * 0.5f, h * 0.56f), style = stroke)
                drawRoundRect(glyphInk, topLeft = Offset(w * 0.32f, h * 0.14f), size = Size(w * 0.28f, h * 0.16f), cornerRadius = CornerRadius(w * 0.06f), style = stroke)
            }
            "PDF", "从文件选择" -> {
                drawRoundRect(glyphInk, topLeft = Offset(w * 0.22f, h * 0.08f), size = Size(w * 0.5f, h * 0.84f), cornerRadius = CornerRadius(w * 0.06f), style = stroke)
                drawLine(glyphInk, Offset(w * 0.34f, h * 0.42f), Offset(w * 0.66f, h * 0.42f), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
                drawLine(glyphInk, Offset(w * 0.34f, h * 0.58f), Offset(w * 0.6f, h * 0.58f), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
            }
            "视频链接", "视频" -> {
                drawRoundRect(glyphInk, topLeft = Offset(w * 0.08f, h * 0.22f), size = Size(w * 0.84f, h * 0.56f), cornerRadius = CornerRadius(w * 0.1f), style = stroke)
                drawLine(glyphInk, Offset(w * 0.42f, h * 0.38f), Offset(w * 0.62f, h * 0.5f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
                drawLine(glyphInk, Offset(w * 0.62f, h * 0.5f), Offset(w * 0.42f, h * 0.62f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
            }
            "ISBN" -> {
                val bars = listOf(0.12f, 0.22f, 0.3f, 0.4f, 0.48f, 0.58f, 0.66f, 0.76f, 0.86f)
                bars.forEachIndexed { index, x ->
                    val width = if (index % 3 == 0) 2.2.dp.toPx() else 1.2.dp.toPx()
                    drawLine(glyphInk, Offset(w * x, h * 0.22f), Offset(w * x, h * 0.78f), strokeWidth = width, cap = StrokeCap.Butt)
                }
            }
            "书名" -> {
                drawRoundRect(glyphInk, topLeft = Offset(w * 0.12f, h * 0.16f), size = Size(w * 0.36f, h * 0.68f), cornerRadius = CornerRadius(w * 0.04f), style = stroke)
                drawRoundRect(glyphInk, topLeft = Offset(w * 0.48f, h * 0.16f), size = Size(w * 0.36f, h * 0.68f), cornerRadius = CornerRadius(w * 0.04f), style = stroke)
            }
            "笔记" -> {
                drawRoundRect(glyphInk, topLeft = Offset(w * 0.22f, h * 0.1f), size = Size(w * 0.56f, h * 0.8f), cornerRadius = CornerRadius(w * 0.08f), style = stroke)
                drawLine(glyphInk, Offset(w * 0.34f, h * 0.36f), Offset(w * 0.66f, h * 0.36f), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
                drawLine(glyphInk, Offset(w * 0.34f, h * 0.52f), Offset(w * 0.66f, h * 0.52f), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
            }
            "录音" -> {
                drawRoundRect(glyphInk, topLeft = Offset(w * 0.34f, h * 0.1f), size = Size(w * 0.32f, h * 0.48f), cornerRadius = CornerRadius(w * 0.16f), style = stroke)
                drawArc(glyphInk, startAngle = 20f, sweepAngle = 140f, useCenter = false, topLeft = Offset(w * 0.22f, h * 0.28f), size = Size(w * 0.56f, h * 0.46f), style = stroke)
                drawLine(glyphInk, Offset(w * 0.5f, h * 0.7f), Offset(w * 0.5f, h * 0.86f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
            }
            "知识包" -> {
                drawRoundRect(glyphInk, topLeft = Offset(w * 0.16f, h * 0.28f), size = Size(w * 0.68f, h * 0.18f), cornerRadius = CornerRadius(w * 0.04f), style = stroke)
                drawRoundRect(glyphInk, topLeft = Offset(w * 0.16f, h * 0.5f), size = Size(w * 0.68f, h * 0.18f), cornerRadius = CornerRadius(w * 0.04f), style = stroke)
                drawRoundRect(glyphInk, topLeft = Offset(w * 0.16f, h * 0.72f), size = Size(w * 0.68f, h * 0.16f), cornerRadius = CornerRadius(w * 0.04f), style = stroke)
            }
            "搜索" -> {
                drawCircle(glyphInk, radius = w * 0.28f, center = Offset(w * 0.42f, h * 0.42f), style = stroke)
                drawLine(glyphInk, Offset(w * 0.64f, h * 0.64f), Offset(w * 0.84f, h * 0.84f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
            }
        }
    }
}

private fun packColor(title: String): Color = when (title) {
    "英语词汇" -> mint
    "金字塔原理" -> pink
    else -> play
}

@Composable
private fun Modifier.quietClick(onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    return clickable(interactionSource = source, indication = null, onClick = onClick)
}

private data class Loaded(val bytes: ByteArray, val type: String, val name: String?, val preview: ImageBitmap?)

internal data class ImportShot(
    val id: Int,
    val bytes: ByteArray,
    val type: String,
    val name: String?,
    val source: String,
    val preview: ImageBitmap,
)

private class SheetBridge(entry: ImportEntry, packs: List<KnownPack>) {
    var logic: ImportState = ImportSheetLogic.withPacks(ImportSheetLogic.start(entry), packs)
    private var fileLaunchArmed: Boolean = entry == ImportEntry.File

    fun consumeFileLaunch(): Boolean {
        if (!fileLaunchArmed) return false
        fileLaunchArmed = false
        return true
    }
    var payload: ByteArray? = null
    var payloadType: String = ""
    var payloadName: String? = null
    var preview: ImageBitmap? = null
    var shots: List<ImportShot> = emptyList()
    var shotSerial: Int = 0
    var session: Int = 0
    var publish: (ImportState, ImageBitmap?, List<ImportShot>) -> Unit = { _, _, _ -> }
    var onCommand: (ImportCommand?, ImportState) -> Unit = { _, _ -> }

    fun dispatch(event: ImportEvent) {
        val (next, command) = ImportSheetLogic.reduce(logic, event)
        logic = next
        if (!next.hasPick) {
            payload = null
            payloadType = ""
            payloadName = null
            preview = null
            shots = emptyList()
        }
        publish(logic, preview, shots)
        onCommand(command, logic)
    }

    fun accept(loaded: Loaded, source: String, token: Int) {
        if (token != session) return
        var bytes = loaded.bytes
        var type = loaded.type
        var previewBmp = loaded.preview
        val photo = source == ImportSheetLogic.SOURCE_CAMERA || type.startsWith("image/") ||
            loaded.preview != null || looksLikeImage(bytes)
        if (photo) {
            if (!PhotoQualityCompressor.canAddShot(shots.size)) return
            val gate = PhotoQualityCompressor.compressOrReject(bytes)
            if (!gate.ok) {
                if (gate.reason == PhotoQualityCompressor.Reason.BLURRY) {
                    cn.com.qlutch.app.ui.showCapsule(cn.com.qlutch.app.chat.AiChatLogic.BLUR_TOAST)
                }
                return
            }
            bytes = if (gate.bytes.isNotEmpty()) gate.bytes else bytes
            type = "image/jpeg"
            previewBmp = decodePreview(bytes) ?: previewBmp
        }
        payload = bytes
        payloadType = type
        payloadName = loaded.name
        preview = previewBmp
        val image = previewBmp
        if (photo && image != null) {
            shotSerial += 1
            shots = shots + ImportShot(shotSerial, bytes, type, loaded.name, source, image)
        } else {
            shots = emptyList()
        }
        dispatch(ImportEvent.Picked(source, photo))
    }

    fun removeShot(id: Int) {
        if (logic.busy) return
        val remaining = shots.filter { it.id != id }
        if (remaining.isNotEmpty()) {
            shots = remaining
            val last = remaining.last()
            payload = last.bytes
            payloadType = last.type
            payloadName = last.name
            preview = last.preview
            dispatch(ImportEvent.Focus(last.source))
            return
        }
        shots = emptyList()
        SampleSlot.entries.forEach { dispatch(ImportEvent.CloseSlot(it)) }
    }
}

private fun takeSheetPhoto(context: android.content.Context, handle: ImportCaptureHandle, bridge: SheetBridge) {
    val token = bridge.session
    takeImportPhoto(context, handle) { bytes ->
        Thread {
            val loaded = Loaded(bytes, "image/jpeg", null, decodePreview(bytes))
            Handler(Looper.getMainLooper()).post {
                bridge.accept(loaded, ImportSheetLogic.SOURCE_CAMERA, token)
            }
        }.start()
    }
}

private fun openDeviceGallery(gallery: ActivityResultLauncher<Intent>) {
    val primary = Intent(Intent.ACTION_PICK).apply {
        setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*")
    }
    try {
        gallery.launch(primary)
    } catch (_: ActivityNotFoundException) {
        val typed = Intent(Intent.ACTION_PICK).apply { type = "image/*" }
        try {
            gallery.launch(typed)
        } catch (_: ActivityNotFoundException) {
            // No gallery is registered. Leave the sheet open.
        }
    }
}

private fun deliverPick(
    context: android.content.Context,
    bridge: SheetBridge,
    uri: Uri,
    fallbackType: String,
    source: String,
) {
    bridge.dispatch(ImportEvent.DismissMenu)
    val token = bridge.session
    acceptUri(context, uri, fallbackType, token) { loaded, seen ->
        if (loaded == null) bridge.dispatch(ImportEvent.PickCancelled) else bridge.accept(loaded, source, seen)
    }
}

private fun acceptUri(
    context: android.content.Context,
    uri: Uri,
    fallbackType: String,
    token: Int,
    onLoaded: (Loaded?, Int) -> Unit,
) {
    Thread {
        val loaded = readUri(context, uri, fallbackType)
        Handler(Looper.getMainLooper()).post { onLoaded(loaded, token) }
    }.start()
}

private fun readUri(context: android.content.Context, uri: Uri, fallbackType: String): Loaded? {
    val type = context.contentResolver.getType(uri) ?: fallbackType
    val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
    if (bytes.isEmpty()) return null
    val preview = if (type.startsWith("image/") || looksLikeImage(bytes)) decodePreview(bytes) else null
    return Loaded(bytes, type, name, preview)
}

private fun looksLikeImage(bytes: ByteArray): Boolean {
    if (bytes.size < 4) return false
    val jpeg = bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()
    val png = bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte()
    if (jpeg || png) return true
    fun ascii(at: Int, s: String) = bytes.size >= at + s.length && s.indices.all { bytes[at + it] == s[it].code.toByte() }
    val gif = ascii(0, "GIF8")
    val webp = ascii(0, "RIFF") && ascii(8, "WEBP")
    val bmp = bytes[0] == 'B'.code.toByte() && bytes[1] == 'M'.code.toByte()
    val heif = ascii(4, "ftyp") && listOf("heic", "heix", "hevc", "mif1", "msf1").any { ascii(8, it) }
    return gif || webp || bmp || heif
}

private fun decodePreview(bytes: ByteArray): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > 1400 || bounds.outHeight / sample > 1400) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
}

private fun allowedSource(source: String): Boolean {
    return source == ImportSheetLogic.SOURCE_CAMERA || source == ImportSheetLogic.SOURCE_FILE || source == ImportSheetLogic.SOURCE_NOTE
}

private data class UploadedJob(val jobId: String, val packId: String, val materialId: String)

private fun submitExisting(
    accessToken: String,
    source: String,
    contentType: String,
    bytes: ByteArray,
    filename: String?,
    appendPackId: String,
    onDone: (UploadedJob?) -> Unit,
) {
    Thread {
        val job = upload(accessToken, source, contentType, bytes, filename, appendPackId)
        Handler(Looper.getMainLooper()).post { onDone(job) }
    }.start()
}

private fun upload(accessToken: String, source: String, contentType: String, bytes: ByteArray, filename: String?, appendPackId: String): UploadedJob? {
    if (accessToken.isEmpty() || bytes.isEmpty() || !allowedSource(source)) return null
    val api = HttpIdentityApi()
    val packId = if (PackPageLogic.usesExistingPack(appendPackId)) {
        appendPackId
    } else {
        val pack = api.createPack(accessToken)
        if (pack !is ApiOutcome.Ok) return null
        pack.value.pack_id
    }
    val upload = api.createUploadUrl(accessToken, packId, source, contentType, bytes.size.toLong(), filename)
    if (upload !is ApiOutcome.Ok) return null
    val put = api.putMaterial(upload.value.upload_url, upload.value.upload_method, upload.value.upload_headers, bytes)
    if (put !is ApiOutcome.Ok) return null
    val job = api.createImport(FlowLogic.newIdempotencyKey(), accessToken, upload.value.pack_id, upload.value.material_id)
    if (job !is ApiOutcome.Ok) return null
    return UploadedJob(job.value.job_id, job.value.pack_id, job.value.material_id)
}
