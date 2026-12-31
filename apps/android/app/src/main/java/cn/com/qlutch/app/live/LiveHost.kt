package cn.com.qlutch.app.live

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.shell.PackPickItem
import cn.com.qlutch.app.shell.PackPickSheet
import cn.com.qlutch.app.shell.ShareFlowCenter
import cn.com.qlutch.app.shell.ShellRemote
import cn.com.qlutch.app.ui.FacetedProgressRing
import cn.com.qlutch.app.ui.LiveLeaveBanner
import cn.com.qlutch.app.ui.PublicQuestionCardBody
import cn.com.qlutch.app.ui.PublicQuestionOptionUi
import cn.com.qlutch.app.ui.TopToastCenter
import cn.com.qlutch.app.ui.TopToastKind
import cn.com.qlutch.app.ui.qlutchInk
import cn.com.qlutch.app.ui.PublicTone
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

private val Page = Color(0xFFF4F5FB)
private val Card = Color.White
private val Accent = Color(0xFF5B6CFF)
private val Muted = Color(0xFF8B90A8)
private val Danger = Color(0xFFE85D5D)

internal enum class LiveEntryMode { Host, Join }

@Composable
internal fun LiveHost(
    accessToken: String,
    mode: LiveEntryMode,
    initialCode: String = "",
    onClose: () -> Unit,
    onAuthExpired: (String) -> Unit = {},
) {
    val scale = (LocalConfiguration.current.screenWidthDp / 390f).coerceIn(0.85f, 1.15f)
    val context = LocalContext.current
    var room by remember { mutableStateOf<LiveRoom?>(null) }
    var selfId by remember { mutableStateOf("") }
    var joining by remember { mutableStateOf(mode == LiveEntryMode.Join) }
    var joinCode by remember { mutableStateOf(initialCode) }
    var editOpen by remember { mutableStateOf(false) }
    var packPickOpen by remember { mutableStateOf(false) }
    var packItems by remember { mutableStateOf<List<PackPickItem>>(emptyList()) }
    var selectedPackId by remember { mutableStateOf<String?>(null) }
    var leaveBanner by remember { mutableStateOf<String?>(null) }
    var musicOn by remember { mutableStateOf(true) }
    var chatOpen by remember { mutableStateOf(false) }
    var emojiOpen by remember { mutableStateOf(false) }
    var chatDraft by remember { mutableStateOf("") }
    var practicePackId by remember { mutableStateOf<String?>(null) }
    var practiceState by remember { mutableStateOf(cn.com.qlutch.app.chat.course.CourseLogic.State(courseTitle = "", screen = cn.com.qlutch.app.chat.course.CourseLogic.Screen.OutlineGenerating)) }
    var answered by remember { mutableStateOf(false) }
    var betAmount by remember { mutableIntStateOf(50) }
    val main = remember { Handler(Looper.getMainLooper()) }
    val running = remember { AtomicBoolean(true) }

    fun toast(msg: String) = TopToastCenter.show(msg, TopToastKind.Warning)
    fun applyRoom(next: LiveRoom) {
        room = next
        next.leaveNotices.lastOrNull()?.let { leaveBanner = it.text }
        if (next.phase == "aborted") {
            toast(next.abortMessage.ifBlank { LiveRules.ABORTED })
        }
        answered = next.players.any { it.userId == selfId && it.choice != null }
    }
    fun fail(call: LiveCall) {
        if (call.code == "AUTH_EXPIRED") onAuthExpired(call.message.ifBlank { "登录已失效" })
        else toast(LiveRules.toastForCode(call.code, call.message))
    }

    fun applyJoined(callRoom: LiveRoom) {
        joining = false
        selfId = callRoom.viewerUserId.ifBlank {
            callRoom.players.lastOrNull { !it.isHost }?.userId
                ?: callRoom.players.firstOrNull()?.userId.orEmpty()
        }
        applyRoom(callRoom)
        LiveRemote.openEvents(accessToken, callRoom.roomId, { r -> main.post { applyRoom(r) } }, running)
    }

    LaunchedEffect(accessToken, mode, initialCode) {
        if (mode == LiveEntryMode.Host) {
            val call = withContext(Dispatchers.IO) { LiveRemote.create(accessToken) }
            if (call.room == null) {
                fail(call)
                onClose()
                return@LaunchedEffect
            }
            selfId = call.room.viewerUserId.ifBlank { call.room.hostUserId }
            applyRoom(call.room)
            withContext(Dispatchers.IO) {
                LiveRemote.openEvents(accessToken, call.room.roomId, { r -> main.post { applyRoom(r) } }, running)
            }
        } else if (mode == LiveEntryMode.Join && initialCode.isNotBlank()) {
            joinCode = initialCode
            val call = withContext(Dispatchers.IO) { LiveRemote.join(accessToken, initialCode) }
            if (call.room == null) {
                fail(call)
                // Already started / bad code: leave join flow after toast
                onClose()
                return@LaunchedEffect
            }
            applyJoined(call.room)
        }
    }

    DisposableEffect(Unit) {
        LiveAudio.ensureLoaded(context)
        onDispose {
            running.set(false)
            LiveAudio.stop()
            room?.let { r ->
                Thread { LiveRemote.leave(accessToken, r.roomId) }.start()
            }
        }
    }

    LaunchedEffect(room?.phase, musicOn) {
        val phase = room?.phase
        if (!musicOn || phase == null || phase == "results" || phase == "aborted") {
            LiveAudio.stop()
        } else if (phase == "lobby") {
            LiveAudio.playLoop(answering = false)
        } else {
            LiveAudio.playLoop(answering = true)
        }
    }

    Box(Modifier.fillMaxSize().background(Page).statusBarsPadding()) {
        when {
            joining -> LiveJoinScreen(
                code = joinCode,
                onCode = { joinCode = it },
                onBack = onClose,
                onContinue = {
                    Thread {
                        val call = LiveRemote.join(accessToken, joinCode)
                        main.post {
                            if (call.room == null) fail(call) else applyJoined(call.room)
                        }
                    }.start()
                },
                scale = scale,
            )
            room == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("加载中…", color = Muted)
            }
            else -> {
                val r = room!!
                Column(Modifier.fillMaxSize()) {
                    leaveBanner?.let { text ->
                        LiveLeaveBanner(text = text, onDismiss = { leaveBanner = null })
                    }
                    when (r.phase) {
                        "lobby" -> LiveLobbyScreen(
                            room = r,
                            selfId = selfId,
                            musicOn = musicOn,
                            onToggleMusic = { musicOn = !musicOn },
                            onClose = onClose,
                            onInvite = { ShareFlowCenter.openInvite() },
                            onAddPlayer = { ShareFlowCenter.openInvite() },
                            onEdit = { editOpen = true },
                            onPractice = {
                                Thread {
                                    val mine = ShellRemote().mine(accessToken)
                                    val items = if (mine.ok) mine.value.orEmpty().map {
                                        PackPickItem(it.pack_id, it.title, it.color, it.card_count.toInt())
                                    } else emptyList()
                                    main.post {
                                        packItems = items
                                        selectedPackId = items.firstOrNull()?.id
                                        packPickOpen = true
                                    }
                                }.start()
                            },
                            onStart = {
                                Thread {
                                    val call = LiveRemote.start(accessToken, r.roomId)
                                    main.post { if (call.room == null) fail(call) else applyRoom(call.room) }
                                }.start()
                            },
                            onEnterCode = { joining = true },
                            scale = scale,
                        )
                        "question", "reveal" -> LiveQuestionScreen(
                            room = r,
                            selfId = selfId,
                            answered = answered,
                            musicOn = musicOn,
                            onToggleMusic = { musicOn = !musicOn },
                            onAnswer = { choice ->
                                answered = true
                                Thread {
                                    val call = LiveRemote.answer(accessToken, r.roomId, choice)
                                    main.post { if (call.room == null) fail(call) else applyRoom(call.room) }
                                }.start()
                            },
                            onNext = {
                                Thread {
                                    val call = LiveRemote.advance(accessToken, r.roomId)
                                    main.post { if (call.room == null) fail(call) else applyRoom(call.room) }
                                }.start()
                            },
                            onShare = { ShareFlowCenter.openInvite() },
                            scale = scale,
                        )
                        "leaderboard" -> LiveLeaderboardScreen(r, scale) {
                            Thread {
                                val call = LiveRemote.advance(accessToken, r.roomId)
                                main.post { if (call.room == null) fail(call) else applyRoom(call.room) }
                            }.start()
                        }
                        "power_up" -> LivePowerScreen(r, scale) { kind ->
                            Thread {
                                val call = LiveRemote.power(accessToken, r.roomId, kind)
                                main.post { if (call.room == null) fail(call) else applyRoom(call.room) }
                            }.start()
                        }
                        "bet" -> LiveBetScreen(r, betAmount, { betAmount = it }, scale) { amount, correct ->
                            Thread {
                                val call = LiveRemote.bet(accessToken, r.roomId, amount, correct)
                                main.post { if (call.room == null) fail(call) else applyRoom(call.room) }
                            }.start()
                        }
                        "team_progress" -> LiveProgressScreen(r, scale) {
                            Thread {
                                val call = LiveRemote.advance(accessToken, r.roomId)
                                main.post { if (call.room == null) fail(call) else applyRoom(call.room) }
                            }.start()
                        }
                        "results" -> LiveResultsScreen(r, scale,
                            onRound2 = {
                                Thread {
                                    val call = LiveRemote.round2(accessToken, r.roomId)
                                    main.post { if (call.room == null) fail(call) else applyRoom(call.room) }
                                }.start()
                            },
                            onClose = onClose,
                        )
                        "aborted" -> LiveAbortedScreen(r.abortMessage.ifBlank { LiveRules.ABORTED }, scale, onReturnLobby = {
                            Thread {
                                val call = LiveRemote.returnLobby(accessToken, r.roomId)
                                main.post {
                                    if (call.room == null) fail(call) else applyRoom(call.room)
                                }
                            }.start()
                        })
                        else -> LiveLobbyScreen(
                            room = r, selfId = selfId, musicOn = musicOn, onToggleMusic = { musicOn = !musicOn },
                            onClose = onClose, onInvite = {}, onAddPlayer = {}, onEdit = {}, onPractice = {},
                            onStart = {}, onEnterCode = {}, scale = scale,
                        )
                    }
                }
            }
        }

        if (editOpen && room != null) {
            LiveEditSheet(
                room = room!!,
                onClose = { editOpen = false },
                onSave = { count, skip, topic ->
                    Thread {
                        val body = JSONObject()
                            .put("question_count", LiveRules.clampQuestionCount(count))
                            .put("skip_interruptions", skip)
                        if (topic.isNotBlank()) body.put("any_topic", topic)
                        val call = LiveRemote.patch(accessToken, room!!.roomId, body)
                        main.post {
                            if (call.room == null) fail(call) else {
                                applyRoom(call.room)
                                editOpen = false
                            }
                        }
                    }.start()
                },
                onJoinCode = { code ->
                    editOpen = false
                    joinCode = code
                    joining = true
                },
                scale = scale,
            )
        }
        room?.let { liveRoom ->
            if (practicePackId.isNullOrEmpty()) {
                LiveRoomChrome(
                    room = liveRoom,
                    chatOpen = chatOpen,
                    emojiOpen = emojiOpen,
                    draft = chatDraft,
                    onDraft = { chatDraft = it },
                    onToggleChat = { chatOpen = !chatOpen; if (chatOpen) emojiOpen = false },
                    onToggleEmoji = { emojiOpen = !emojiOpen; if (emojiOpen) chatOpen = false },
                    onSendMessage = { text ->
                        chatDraft = ""
                        Thread {
                            val call = LiveRemote.postMessage(accessToken, liveRoom.roomId, text)
                            main.post {
                                if (call.room != null) applyRoom(call.room) else toast(LiveRules.toastForCode(call.code, call.message))
                            }
                        }.start()
                    },
                    onSendReaction = { emoji ->
                        Thread {
                            val call = LiveRemote.postReaction(accessToken, liveRoom.roomId, emoji)
                            main.post {
                                if (call.room != null) applyRoom(call.room)
                                // send failure must not interrupt answering
                            }
                        }.start()
                    },
                    onCloseChat = { chatOpen = false },
                )
            }
        }
        if (!practicePackId.isNullOrEmpty()) {
            androidx.compose.ui.window.Dialog(
                onDismissRequest = { practicePackId = null },
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
            ) {
                cn.com.qlutch.app.chat.course.CourseFlow(
                    state = practiceState,
                    scale = scale,
                    onChange = { practiceState = it },
                    onClose = { practicePackId = null },
                    accessToken = accessToken,
                    packId = practicePackId.orEmpty(),
                    nodeId = "",
                    fromChatEntry = false,
                    onDeleted = { practicePackId = null },
                    onFinishedGoHome = { practicePackId = null },
                )
            }
        }
        if (packPickOpen) {
            PackPickSheet(
                packs = packItems,
                selectedId = selectedPackId,
                onSelect = { selectedPackId = it },
                onStart = {
                    val id = selectedPackId
                    packPickOpen = false
                    if (!id.isNullOrBlank()) {
                        practiceState = cn.com.qlutch.app.chat.course.CourseLogic.State(courseTitle = "", screen = cn.com.qlutch.app.chat.course.CourseLogic.Screen.OutlineGenerating)
                        practicePackId = id
                    }
                },
                onDismiss = { packPickOpen = false },
            )
        }
    }
}
