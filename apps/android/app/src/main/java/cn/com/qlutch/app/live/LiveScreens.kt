package cn.com.qlutch.app.live

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.shell.QrCard
import cn.com.qlutch.app.ui.FacetedProgressRing
import cn.com.qlutch.app.ui.PublicQuestionCardBody
import cn.com.qlutch.app.ui.PublicQuestionOptionUi
import kotlinx.coroutines.delay

private val Card = Color.White
private val Accent = Color(0xFF5B6CFF)
private val Muted = Color(0xFF8B90A8)
private val Ink = Color(0xFF20244A)
private val Soft = Color(0xFFE8EAF5)
private val Good = Color(0xFF2BB673)
private val Bad = Color(0xFFE85D5D)

@Composable
internal fun LiveJoinScreen(
    code: String,
    onCode: (String) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    scale: Float,
) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("←", fontSize = 22.sp, color = Ink, modifier = Modifier.clickable(onClick = onBack).padding(8.dp))
        Spacer(Modifier.height(24.dp))
        Text("加入 Qlutch Live", color = Ink, fontSize = (22f * scale).sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        Text("游戏代码", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        BasicTextField(
            value = code,
            onValueChange = { onCode(it.uppercase().take(8)) },
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Card).padding(16.dp),
            singleLine = true,
        )
        Spacer(Modifier.weight(1f))
        LivePrimaryButton("继续", enabled = code.trim().length >= 4, onClick = onContinue)
    }
}

@Composable
internal fun LiveLobbyScreen(
    room: LiveRoom,
    selfId: String,
    musicOn: Boolean,
    onToggleMusic: () -> Unit,
    onClose: () -> Unit,
    onInvite: () -> Unit,
    onAddPlayer: () -> Unit,
    onEdit: () -> Unit,
    onPractice: () -> Unit,
    onStart: () -> Unit,
    onEnterCode: () -> Unit,
    scale: Float,
) {
    val isHost = selfId == room.hostUserId || room.players.any { it.userId == selfId && it.isHost }
    val others = LiveRules.onlineOthers(room.players, selfId)
    val canStart = LiveRules.canStart(others, isHost)
    val onlineCount = room.players.count { it.online }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("×", fontSize = 22.sp, modifier = Modifier.clickable(onClick = onClose).padding(8.dp), color = Ink)
            Text(if (musicOn) "音乐开" else "音乐关", color = Accent, modifier = Modifier.clickable(onClick = onToggleMusic))
        }
        Text(room.config.packTitle.ifBlank { "竞速答题" }, color = Ink, fontSize = (20f * scale).sp, fontWeight = FontWeight.Bold)
        if (isHost) {
            Text("Edit", color = Accent, modifier = Modifier.clickable(onClick = onEdit).padding(vertical = 8.dp))
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).padding(16.dp)) {
            Text("游戏代码", color = Muted, fontSize = 12.sp)
            Text(room.code, color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(room.inviteUrl, color = Muted, fontSize = 11.sp)
                }
                val qrPayload = room.inviteUrl.ifBlank { room.code }
                if (qrPayload.isNotBlank()) {
                    QrCard(qrPayload, scale)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LiveChipButton("邀请好友", onInvite)
            LiveChipButton("添加玩家", onAddPlayer)
        }
        Spacer(Modifier.height(16.dp))
        Text("玩家 " + onlineCount, color = Ink, fontWeight = FontWeight.SemiBold)
        room.players.forEach { p ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(Soft), contentAlignment = Alignment.Center) {
                    Text(p.name.take(1), color = Ink)
                }
                Spacer(Modifier.size(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.name + if (p.isHost) " · 房主" else "", color = Ink)
                    Text(if (p.online) "在线" else "离线", color = if (p.online) Good else Muted, fontSize = 12.sp)
                }
            }
        }
        if (others == 0 && isHost) {
            Spacer(Modifier.height(8.dp))
            Text("等待好友时练习", color = Accent, modifier = Modifier.clickable(onClick = onPractice))
        }
        Spacer(Modifier.height(20.dp))
        if (isHost) {
            LivePrimaryButton(if (canStart) "开始" else "添加对手开始", enabled = canStart, onClick = onStart)
        } else {
            Text("正在等待房主…", color = Muted, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(12.dp))
        Text("输入游戏码加入其他房间", color = Muted, fontSize = 13.sp, modifier = Modifier.clickable(onClick = onEnterCode))
    }
}

@Composable
internal fun LiveQuestionScreen(
    room: LiveRoom,
    selfId: String,
    answered: Boolean,
    musicOn: Boolean,
    onToggleMusic: () -> Unit,
    onAnswer: (Int) -> Unit,
    onNext: () -> Unit,
    onShare: () -> Unit = {},
    scale: Float,
) {
    val q = room.question
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var shuffleTick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(room.deadlineMs) {
        while (true) {
            now = System.currentTimeMillis()
            delay(200)
        }
    }
    LaunchedEffect(room.shuffleSeed, room.phase, answered) {
        if (room.shuffleSeed == 0L || room.phase != "question" || answered) return@LaunchedEffect
        while (true) {
            shuffleTick = System.currentTimeMillis()
            delay(450)
        }
    }
    val remain = LiveRules.remainingMs(room.deadlineMs, room.serverTimeMs, now)
    val sec = ((remain + 999) / 1000).toInt().coerceIn(0, 30)
    val self = room.players.firstOrNull { it.userId == selfId }
    val reveal = room.phase == "reveal"
    val order = if (room.shuffleSeed != 0L && q != null) {
        val seed = if (room.phase == "question" && !answered) room.shuffleSeed + shuffleTick else room.shuffleSeed
        LiveRules.shuffleIndices(q.options.size, seed)
    } else {
        q?.options?.indices?.toList().orEmpty()
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("" + room.questionIndex + "/" + room.questionTotal, color = Ink, fontWeight = FontWeight.SemiBold)
            Text(if (musicOn) "音乐开" else "音乐关", color = Accent, modifier = Modifier.clickable(onClick = onToggleMusic))
            Text("" + (self?.raceXp ?: 0) + " XP", color = Accent, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(14.dp)) {
            Box(Modifier.fillMaxWidth().height(10.dp).align(Alignment.CenterStart).clip(RoundedCornerShape(5.dp)).background(Soft)) {
                Box(Modifier.fillMaxWidth(sec / 30f).height(10.dp).background(Accent))
            }
            room.players.filter { it.choice != null && it.questionTimeMs > 0L }.forEach { p ->
                val frac = (p.questionTimeMs.coerceIn(0L, 30000L) / 30000f)
                Box(
                    Modifier.align(Alignment.CenterStart).fillMaxWidth(frac),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Box(Modifier.size(14.dp).clip(CircleShape).background(Accent), contentAlignment = Alignment.Center) {
                        Text(p.name.take(1), color = Color.White, fontSize = 8.sp)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("" + sec + "s", color = Muted, fontSize = 12.sp)
            Text("分享", color = Accent, modifier = Modifier.clickable(onClick = onShare), fontSize = 12.sp)
        }
        Spacer(Modifier.height(12.dp))
        if (q != null) {
            val options = order.map { idx ->
                val text = q.options[idx]
                val greyed = idx in room.greyedOptions
                val chosen = self?.choice == idx
                val isCorrect = room.revealAnswer == idx
                PublicQuestionOptionUi(
                    id = idx.toString(),
                    text = text,
                    letter = ('A' + idx),
                    background = when {
                        reveal && isCorrect -> Color(0xFFD9F5E8)
                        reveal && chosen && !isCorrect -> Color(0xFFFADDDD)
                        chosen -> Soft
                        else -> Card
                    },
                    contentColor = Ink,
                    enabled = !answered && !reveal && !greyed,
                    alpha = if (greyed) 0.4f else 1f,
                    showCorrectMark = reveal && isCorrect,
                    showWrongMark = reveal && chosen && !isCorrect,
                )
            }
            PublicQuestionCardBody(
                stem = q.stem,
                options = options,
                tools = emptyList(),
                scale = scale,
                onOptionClick = { id -> if (!answered && !reveal) onAnswer(id.toInt()) },
                onToolClick = {},
            )
        }
        if (reveal) {
            Spacer(Modifier.height(16.dp))
            val ok = self?.correct == true
            Text(if (ok) "Correct" else "Incorrect", color = if (ok) Good else Bad, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            val elapsed = self?.questionTimeMs ?: 0L
            Text("用时 " + String.format("%.1f", elapsed / 1000.0) + "s · 本题 +" + room.questionXp + " XP", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            if (room.viewerAcked) {
                Text("已确认，等待其他玩家…", color = Muted)
            } else {
                LivePrimaryButton("下一步", onClick = onNext)
            }
        } else if (answered) {
            Spacer(Modifier.height(16.dp))
            Text("已提交，等待其他人…", color = Muted)
        }
    }
}



@Composable
internal fun LiveLeaderboardScreen(room: LiveRoom, scale: Float, onNext: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("排行榜", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        room.leaderboard.forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(12.dp)).background(Card).padding(12.dp)) {
                Text("#" + row.rank, color = Accent, fontWeight = FontWeight.Bold, modifier = Modifier.size(40.dp))
                Text(row.name, color = Ink, modifier = Modifier.weight(1f))
                Text("" + row.raceXp + " XP", color = Ink, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.weight(1f))
        if (room.viewerAcked) {
            Text("已确认，等待其他玩家…", color = Muted, modifier = Modifier.fillMaxWidth().padding(12.dp), textAlign = TextAlign.Center)
        } else {
            LivePrimaryButton("下一步", onClick = onNext)
        }
    }
}

@Composable
internal fun LivePowerScreen(room: LiveRoom, scale: Float, onPick: (String) -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("选择道具", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        LivePrimaryButton("50/50", onClick = { onPick("fifty_fifty") })
        Spacer(Modifier.height(12.dp))
        LivePrimaryButton("移动目标", onClick = { onPick("moving_target") })
    }
}

@Composable
internal fun LiveBetScreen(
    room: LiveRoom,
    amount: Int,
    onAmount: (Int) -> Unit,
    scale: Float,
    onBet: (Int, Boolean) -> Unit,
) {
    val bet = room.bet
    val min = bet?.minAmount ?: 10
    val max = bet?.maxAmount ?: 100
    val step = bet?.step ?: 10
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("下注", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("对 " + (bet?.targetName.orEmpty()) + " (#" + (bet?.targetRank ?: 0) + ")", color = Muted)
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("−", fontSize = 28.sp, modifier = Modifier.clickable { onAmount((amount - step).coerceAtLeast(min)) })
            Text("" + amount, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text("+", fontSize = 28.sp, modifier = Modifier.clickable { onAmount((amount + step).coerceAtMost(max)) })
        }
        Spacer(Modifier.height(20.dp))
        LivePrimaryButton("会答对", onClick = { onBet(amount, true) })
        Spacer(Modifier.height(12.dp))
        LivePrimaryButton("会答错", onClick = { onBet(amount, false) })
    }
}

@Composable
internal fun LiveProgressScreen(room: LiveRoom, scale: Float, onNext: () -> Unit) {
    val p = room.progress
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Team Deck Progress", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        FacetedProgressRing(size = 160.dp, progress = p?.percent ?: 0)
        if (p?.showRemaining == true) {
            Spacer(Modifier.height(12.dp))
            Text("还差 " + p.remaining + " 题解锁下一阶段", color = Muted)
        }
        Spacer(Modifier.weight(1f))
        LivePrimaryButton("继续", onClick = onNext)
    }
}

@Composable
internal fun LiveResultsScreen(room: LiveRoom, scale: Float, onRound2: () -> Unit, onClose: () -> Unit) {
    val results = room.results
    var filter by remember { mutableStateOf("all") }
    val answers = results?.yourAnswers.orEmpty().filter {
        when (filter) {
            "correct" -> it.correct
            "incorrect" -> !it.correct
            else -> true
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("结果", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("对 " + (results?.correctCount ?: 0) + " · 错 " + (results?.wrongCount ?: 0), color = Muted)
        Spacer(Modifier.height(12.dp))
        results?.rows.orEmpty().forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(12.dp)).background(Card).padding(12.dp)) {
                Text("#" + row.rank + " " + row.name, color = Ink, modifier = Modifier.weight(1f))
                Text("" + row.raceXp + " XP", color = Accent, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("all" to "全部", "correct" to "正确", "incorrect" to "错误").forEach { (key, label) ->
                val selected = filter == key
                Text(
                    label,
                    color = if (selected) Color.White else Accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) Accent else Soft)
                        .clickable { filter = key }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        answers.forEach { a ->
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(14.dp)).background(Card).padding(12.dp)) {
                Text("第 " + a.index + " 题", color = Muted, fontSize = 12.sp)
                Text(a.stem, color = Ink, fontWeight = FontWeight.SemiBold)
                val your = a.yourChoice?.let { idx -> a.options.getOrNull(idx) } ?: "未作答"
                val correctText = a.options.getOrNull(a.correctIndex) ?: ""
                Text("你的答案：" + your, color = Ink, fontSize = 13.sp)
                Text("正确答案：" + correctText, color = Good, fontSize = 13.sp)
                Text(if (a.correct) ("+" + a.xp + " XP · " + a.timeMs + "ms") else ("+0 XP · " + a.timeMs + "ms"), color = if (a.correct) Good else Bad)
            }
        }
        Spacer(Modifier.height(20.dp))
        LivePrimaryButton("开始第 2 轮", onClick = onRound2)
        Spacer(Modifier.height(10.dp))
        Text("离开", color = Muted, modifier = Modifier.fillMaxWidth().clickable(onClick = onClose).padding(12.dp), textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
internal fun LiveAbortedScreen(message: String, scale: Float, onReturnLobby: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(message, color = Ink, fontSize = 18.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        LivePrimaryButton("回到大厅", onClick = onReturnLobby)
    }
}

@Composable
internal fun LiveEditSheet(
    room: LiveRoom,
    onClose: () -> Unit,
    onSave: (count: Int, skip: Boolean, topic: String) -> Unit,
    onJoinCode: (String) -> Unit,
    scale: Float,
) {
    var count by remember { mutableStateOf(room.config.questionCount) }
    var skip by remember { mutableStateOf(room.config.skipInterruptions) }
    var topic by remember { mutableStateOf(room.config.anyTopic) }
    var code by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(onClick = onClose), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 520.dp).clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(Card).clickable { }.padding(16.dp).verticalScroll(rememberScrollState()),
        ) {
            Text("Edit quiz", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Text(room.config.packTitle, color = Ink)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("题数", modifier = Modifier.weight(1f), color = Ink)
                Text("−", fontSize = 22.sp, modifier = Modifier.clickable { count = LiveRules.clampQuestionCount(count - 1) }.padding(8.dp))
                Text("" + count, fontWeight = FontWeight.Bold)
                Text("+", fontSize = 22.sp, modifier = Modifier.clickable { count = LiveRules.clampQuestionCount(count + 1) }.padding(8.dp))
            }
            Row(Modifier.fillMaxWidth().clickable { skip = !skip }.padding(vertical = 10.dp)) {
                Text("跳过打断（无道具/下注）", modifier = Modifier.weight(1f), color = Ink)
                Text(if (skip) "开" else "关", color = Accent)
            }
            Text("任意主题", color = Muted, fontSize = 12.sp)
            BasicTextField(value = topic, onValueChange = { topic = it }, modifier = Modifier.fillMaxWidth().background(Soft, RoundedCornerShape(10.dp)).padding(12.dp))
            Spacer(Modifier.height(12.dp))
            Text("输入游戏码", color = Muted, fontSize = 12.sp)
            BasicTextField(value = code, onValueChange = { code = it.uppercase() }, modifier = Modifier.fillMaxWidth().background(Soft, RoundedCornerShape(10.dp)).padding(12.dp))
            if (code.length >= 4) {
                Spacer(Modifier.height(8.dp))
                LivePrimaryButton("Join", onClick = { onJoinCode(code) })
            }
            Spacer(Modifier.height(16.dp))
            LivePrimaryButton("保存", onClick = { onSave(count, skip, topic) })
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun LivePrimaryButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(16.dp))
            .background(if (enabled) Accent else Soft)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (enabled) Color.White else Muted, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
private fun LiveChipButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(20.dp)).border(1.dp, Soft, RoundedCornerShape(20.dp)).background(Card)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
    ) { Text(label, color = Ink, fontSize = 13.sp) }
}
