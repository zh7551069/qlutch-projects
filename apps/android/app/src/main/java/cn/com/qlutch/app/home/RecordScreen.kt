package cn.com.qlutch.app.home

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import cn.com.qlutch.app.ApiConfig
import cn.com.qlutch.app.splash.ReduceMotion
import cn.com.qlutch.app.ui.ActionButton
import cn.com.qlutch.app.ui.ActionButtonType
import cn.com.qlutch.app.ui.CircleIconButton
import cn.com.qlutch.app.ui.HeaderBackChevron
import cn.com.qlutch.app.ui.PackMoreDots
import cn.com.qlutch.app.ui.PACK_DOTS_DOT
import cn.com.qlutch.app.ui.PACK_DOTS_PITCH
import cn.com.qlutch.app.ui.PACK_DOTS_BOX
import cn.com.qlutch.app.ui.designDp
import cn.com.qlutch.app.ui.CircleIconKind
import cn.com.qlutch.app.ui.CircleIconMark
import cn.com.qlutch.app.ui.PublicSheet
import cn.com.qlutch.app.ui.publicContentScale
import cn.com.qlutch.app.welcome.WelcomeType
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val pageLight = Color(0xFFF6F8FF)
private val page: Color
    get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else pageLight
private val ink = Color(0xFF0F172A)
private val muted = Color(0xFF7C848F)
private val slate = Color(0xFF64748B)
private val brand = Color(0xFF6C5CE7)
private val dock = Color(0xFFEFEBFF)
private val line = Color(0xFFE1E8F0)
private val ring = Color(0xFFE2E3E7)
private val well = Color(0xFFF2F5F7)
private val bars = intArrayOf(6, 8, 10, 14, 20, 28, 22, 14, 8, 10, 14, 16, 24, 30, 22, 14, 10, 8, 12, 18, 26, 22, 14, 9, 7, 10, 16, 12, 8, 6, 8, 12)

@Composable
internal fun RecordPage(
    accessToken: String,
    packId: String,
    packTitle: String,
    onLeave: () -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val dir = remember { File(context.filesDir, "recordings").apply { mkdirs() } }
    val session = remember { RecordSession() }
    val grantedNow = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    val stored = remember(packId) { RecordDrafts.load(dir, packId) }
    val freshId = remember { java.util.UUID.randomUUID().toString() }
    val opened = remember(packId) { RecordPageLogic.open(packId, packTitle, grantedNow, stored, freshId) }
    var state by remember(packId) { mutableStateOf(opened.first) }
    var tick by remember(packId) { mutableIntStateOf(state.elapsedSec) }
    var uploadPath by remember(packId) { mutableStateOf("") }
    var uploadNonce by remember(packId) { mutableIntStateOf(0) }
    val micGate = remember { MicGate() }
    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micGate.onResult(granted)
    }
    fun apply(event: RecordEvent) {
        val (next, command) = RecordPageLogic.reduce(state, event)
        var resolved = next
        when (command) {
            RecordCommand.StartCapture -> {
                val file = File(dir, "${next.draftId}.m4a")
                file.parentFile?.mkdirs()
                resolved = next.copy(path = file.absolutePath)
                if (!session.start(file)) resolved = resolved.copy(frame = RecordFrame.Failed, notice = RecordPageLogic.COPY_FAILED)
            }
            RecordCommand.PauseCapture -> session.pause()
            RecordCommand.ResumeCapture -> session.resume()
            RecordCommand.StopAndSubmit -> {
                session.stop()
                uploadPath = resolved.path
                uploadNonce += 1
            }
            RecordCommand.RequestMic -> askMic.launch(Manifest.permission.RECORD_AUDIO)
            RecordCommand.OpenSettings -> {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                context.startActivity(intent)
            }
            RecordCommand.LeaveHome -> {
                session.release()
                onLeave()
            }
            RecordCommand.ToastClosed -> onToast(RecordPageLogic.TOAST_CLOSED)
            null -> Unit
        }
        state = resolved
    }
    micGate.onResult = { granted -> apply(RecordEvent.Mic(granted)) }
    LaunchedEffect(packId) {
        val command = opened.second
        if (command is RecordCommand.StartCapture) {
            val file = File(dir, "${state.draftId}.m4a")
            file.parentFile?.mkdirs()
            if (session.start(file)) state = state.copy(path = file.absolutePath)
            else state = state.copy(frame = RecordFrame.Failed, notice = RecordPageLogic.COPY_FAILED, path = file.absolutePath)
        }
    }
    LaunchedEffect(state.frame, state.paused, state.draftId) {
        if (state.frame != RecordFrame.Capture || state.paused || !session.running) return@LaunchedEffect
        while (true) {
            delay(200)
            val seconds = session.elapsed()
            if (seconds != tick) {
                tick = seconds
                apply(RecordEvent.Tick(seconds))
            }
        }
    }
    LaunchedEffect(uploadNonce) {
        if (uploadNonce == 0) return@LaunchedEffect
        val path = uploadPath
        val result = withContext(Dispatchers.IO) { RecordRemoteClient.submit(ApiConfig.BASE_URL, accessToken, packId, File(path)) }
        apply(if (result is RecordRemote.Accepted) RecordEvent.Submitted(result.jobId) else RecordEvent.SubmitFailed)
    }
    LaunchedEffect(state.frame, state.jobId) {
        if (state.frame != RecordFrame.Generating || state.jobId.isBlank()) return@LaunchedEffect
        val jobId = state.jobId
        while (true) {
            val snap = withContext(Dispatchers.IO) { RecordRemoteClient.poll(ApiConfig.BASE_URL, accessToken, jobId) }
            if (snap.transport) {
                apply(RecordEvent.Transport)
                return@LaunchedEffect
            }
            apply(RecordEvent.Job(snap.status, snap.notesReady, snap.failureCode))
            if (snap.notesReady || snap.status == "notes_ready" || snap.status.startsWith("failed")) return@LaunchedEffect
            delay(RecordPageLogic.POLL_MS)
        }
    }
    LaunchedEffect(state.draftId, state.frame, state.elapsedSec, state.jobId, state.path) {
        RecordDrafts.save(dir, RecordPageLogic.snapshot(state))
    }
    DisposableEffect(packId) {
        onDispose { session.release() }
    }
    Box(Modifier.fillMaxSize().background(page).drawStatusBarBand(page)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            NavBar(state, { apply(RecordEvent.Back) }, { apply(RecordEvent.OpenMenu) })
            Column(Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(RecordPageLogic.COPY_TITLE, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontSize = 20.sp, fontFamily = WelcomeType.notoExtraBold, fontWeight = FontWeight.Bold)
                Text(RecordPageLogic.packLine(state.packTitle), color = cn.com.qlutch.app.ui.qlutchMuted(slate), fontSize = 14.sp, fontFamily = WelcomeType.notoRegular)
                if (state.frame == RecordFrame.Permission) {
                    Text(RecordPageLogic.COPY_HINT, color = cn.com.qlutch.app.ui.qlutchMuted(muted), fontSize = 16.sp, fontFamily = WelcomeType.notoRegular)
                }
                if (RecordPageLogic.showsInsufficient(state)) {
                    Text(
                        RecordPageLogic.COPY_INSUFFICIENT,
                        color = ink,
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        fontFamily = WelcomeType.notoRegular,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(dock).padding(12.dp),
                    )
                }
                if (state.frame == RecordFrame.Failed) {
                    Text(state.notice, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontSize = 16.sp, lineHeight = 24.sp, fontFamily = WelcomeType.notoRegular)
                    if (state.denied) {
                        Text(RecordPageLogic.COPY_SETTINGS, color = cn.com.qlutch.app.ui.qlutchMuted(slate), fontSize = 14.sp, fontFamily = WelcomeType.notoRegular)
                    }
                }
            }
            Footer(state, { apply(it) })
        }
        if (state.frame == RecordFrame.Permission) {
            val reduce = remember { ReduceMotion.isEnabled(context) }
            PublicSheet(
                onDismiss = { apply(RecordEvent.Dim) },
                reduceMotion = reduce,
                onClose = { apply(RecordEvent.Close) },
                title = {
                    Text(
                        RecordPageLogic.COPY_SHEET_TITLE,
                        color = cn.com.qlutch.app.ui.qlutchInk(ink),
                        fontSize = 17.sp,
                        fontFamily = WelcomeType.notoExtraBold,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(RecordPageLogic.permissionCopy(state.packTitle), color = cn.com.qlutch.app.ui.qlutchInk(ink), fontSize = 16.sp, lineHeight = 24.sp, fontFamily = WelcomeType.notoRegular)
                if (state.denied) {
                    Text(RecordPageLogic.COPY_SETTINGS, color = cn.com.qlutch.app.ui.qlutchMuted(slate), fontSize = 14.sp, lineHeight = 20.sp, fontFamily = WelcomeType.notoRegular)
                    Text("去设置打开", color = brand, fontSize = 16.sp, fontFamily = WelcomeType.notoSemiBold, fontWeight = FontWeight.SemiBold, modifier = Modifier.noRipple { apply(RecordEvent.Settings) })
                }
                Text(RecordPageLogic.COPY_PRIVACY, color = cn.com.qlutch.app.ui.qlutchMuted(muted), fontSize = 12.sp, fontFamily = WelcomeType.notoRegular, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Box(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(25.dp)).background(brand).noRipple { apply(RecordEvent.Continue) }, contentAlignment = Alignment.Center) {
                    Text(RecordPageLogic.COPY_CONTINUE, color = Color.White, fontSize = 16.sp, fontFamily = WelcomeType.notoSemiBold, fontWeight = FontWeight.SemiBold)
                }
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    ActionButton(
                        type = ActionButtonType.Text,
                        label = RecordPageLogic.COPY_LATER,
                        onClick = { apply(RecordEvent.Later) },
                        scale = publicContentScale(LocalConfiguration.current.screenWidthDp.toFloat()),
                    )
                }
            }
            }
        }
        if (state.menu) {
            Box(Modifier.fillMaxSize().noRipple { apply(RecordEvent.DismissMenu) })
            Column(
                Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 64.dp, end = 16.dp).width(220.dp).clip(RoundedCornerShape(16.dp)).background(cn.com.qlutch.app.ui.qlutchSurface()),
            ) {
                MenuRow(RecordPageLogic.COPY_QUIZ) { apply(RecordEvent.Quiz) }
                Box(Modifier.fillMaxWidth().height(1.dp).background(cn.com.qlutch.app.ui.qlutchBorder(line)))
                MenuRow(RecordPageLogic.COPY_DELETE) { apply(RecordEvent.Delete) }
            }
        }
    }
}

@Composable
private fun NavBar(state: RecordState, onBack: () -> Unit, onMore: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        CircleButton(onBack, CircleIconKind.Back)
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            if (RecordPageLogic.showsSegment(state)) {
                Row(
                    Modifier.clip(RoundedCornerShape(20.dp)).background(brand).padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(RecordPageLogic.COPY_SEGMENT, color = Color.White, fontSize = 13.sp, fontFamily = WelcomeType.notoSemiBold, fontWeight = FontWeight.SemiBold)
                }
            } else if (state.frame != RecordFrame.Permission) {
                Text(state.packTitle, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontSize = 16.sp, fontFamily = WelcomeType.notoSemiBold, fontWeight = FontWeight.SemiBold)
            } else {
                Text(state.packTitle, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontSize = 16.sp, fontFamily = WelcomeType.notoSemiBold, fontWeight = FontWeight.SemiBold)
            }
        }
        if (state.frame == RecordFrame.Permission) {
            Spacer(Modifier.size(40.dp))
        } else {
            CircleButton(onMore, CircleIconKind.More)
        }
    }
}

@Composable
private fun Footer(state: RecordState, onEvent: (RecordEvent) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (state.frame) {
            RecordFrame.Capture -> {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(cn.com.qlutch.app.ui.qlutchSurface()).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(24.dp)).background(brand).padding(start = 8.dp, end = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).background(Color.White).noRipple { onEvent(RecordEvent.Pause) }, contentAlignment = Alignment.Center) {
                            Text(if (state.paused) "▶" else "❚❚", color = brand, fontSize = 12.sp)
                        }
                        Row(Modifier.weight(1f).height(32.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                            bars.forEach { height ->
                                Box(Modifier.width(3.dp).height(height.dp).clip(RoundedCornerShape(1.5.dp)).background(Color.White.copy(alpha = if (state.paused) 0.45f else 1f)))
                            }
                        }
                        Text(RecordPageLogic.clock(state.elapsedSec), color = Color.White, fontSize = 16.sp, fontFamily = WelcomeType.notoSemiBold, fontWeight = FontWeight.SemiBold)
                    }
                    Action(RecordPageLogic.COPY_GENERATE, state.hasAudio) { onEvent(RecordEvent.Generate) }
                }
            }
            RecordFrame.Generating -> {
                Row(
                    Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(28.dp)).background(dock),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(RecordPageLogic.COPY_GENERATING, color = brand, fontSize = 16.sp, fontFamily = WelcomeType.notoSemiBold, fontWeight = FontWeight.SemiBold)
                }
            }
            RecordFrame.Insufficient, RecordFrame.Saved -> {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).background(cn.com.qlutch.app.ui.qlutchSurface()).border(1.dp, cn.com.qlutch.app.ui.qlutchBorder(line), RoundedCornerShape(20.dp)))
                    Action(RecordPageLogic.COPY_AGAIN, true, Modifier.weight(1f)) { onEvent(RecordEvent.Again(java.util.UUID.randomUUID().toString())) }
                }
            }
            RecordFrame.Failed -> {
                if (state.denied) {
                    Action("去设置打开", true) { onEvent(RecordEvent.Settings) }
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun Action(label: String, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(25.dp)).background(if (enabled) brand else brand.copy(alpha = 0.4f)).noRipple { if (enabled) onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontSize = 16.sp, fontFamily = WelcomeType.notoSemiBold, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MenuRow(label: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().noRipple(onClick).padding(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = cn.com.qlutch.app.ui.qlutchInk(ink), fontSize = 15.sp, fontFamily = WelcomeType.notoSemiBold, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun CircleButton(onClick: () -> Unit, kind: CircleIconKind) {
    when (kind) {
        CircleIconKind.Back -> CircleIconButton(
            onClick = onClick,
            showEdge = false,
            icon = { HeaderBackChevron(Modifier.fillMaxSize()) },
        )
        CircleIconKind.More -> CircleIconButton(
            onClick = onClick,
            showEdge = false,
            icon = {
                PackMoreDots(
                    tint = cn.com.qlutch.app.ui.qlutchInk(ink),
                    dot = designDp(PACK_DOTS_DOT, 1f),
                    pitch = designDp(PACK_DOTS_PITCH, 1f),
                    modifier = Modifier.size(designDp(PACK_DOTS_BOX, 1f)),
                )
            },
        )
        else -> CircleIconButton(
            onClick = onClick,
            icon = { CircleIconMark(kind, Modifier.fillMaxSize()) },
        )
    }
}

@Composable
private fun Modifier.noRipple(onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    return clickable(interactionSource = source, indication = null, onClick = onClick)
}

private class MicGate {
    var onResult: (Boolean) -> Unit = {}
}

private class RecordSession {
    private var recorder: MediaRecorder? = null
    private var anchor = 0L
    private var banked = 0
    var running = false
        private set

    @Suppress("DEPRECATION")
    fun start(file: File): Boolean {
        release()
        return try {
            val next = MediaRecorder()
            next.setAudioSource(MediaRecorder.AudioSource.MIC)
            next.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            next.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            next.setOutputFile(file.absolutePath)
            next.prepare()
            next.start()
            recorder = next
            anchor = android.os.SystemClock.elapsedRealtime()
            banked = 0
            running = true
            true
        } catch (_: Exception) {
            release()
            false
        }
    }

    fun pause() {
        if (!running) return
        try {
            recorder?.pause()
            banked += ((android.os.SystemClock.elapsedRealtime() - anchor) / 1000).toInt()
            running = false
        } catch (_: Exception) {
            running = false
        }
    }

    fun resume() {
        if (recorder == null) return
        try {
            recorder?.resume()
            anchor = android.os.SystemClock.elapsedRealtime()
            running = true
        } catch (_: Exception) {
            running = false
        }
    }

    fun stop() {
        try {
            if (running) banked += ((android.os.SystemClock.elapsedRealtime() - anchor) / 1000).toInt()
            recorder?.stop()
        } catch (_: Exception) {
            // The file may still be usable. Generate reads whatever landed.
        } finally {
            recorder?.release()
            recorder = null
            running = false
        }
    }

    fun elapsed(): Int {
        val live = if (running) ((android.os.SystemClock.elapsedRealtime() - anchor) / 1000).toInt() else 0
        return (banked + live).coerceAtLeast(0)
    }

    fun release() {
        try {
            recorder?.stop()
        } catch (_: Exception) {
            // Already stopped.
        }
        recorder?.release()
        recorder = null
        running = false
    }
}
