package dev.qlutch.app.home

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.qlutch.app.R
import dev.qlutch.app.splash.ReduceMotion
import dev.qlutch.app.ui.PublicSheet
import dev.qlutch.contract.PracticeAnswerResponse
import dev.qlutch.contract.PracticeSession
import dev.qlutch.contract.PracticeSessionCard
import dev.qlutch.contract.PracticeSessionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val paper = Color(0xFFF4F6FB)
private val ink = Color(0xFF1E2433)
private val muted = Color(0xFF8B93A7)
private val brand = Color(0xFF6C5CE7)
private val brandSoft = Color(0xFFE4DEFF)
private val correctBg = Color(0xFFD9F7EF)
private val wrongBg = Color(0xFFFDE8E4)
private val optionBg = Color(0xFFF3F1FA)
private val loadBg = Color(0xFFF2F5F7)
private val semi = FontFamily(Font(R.font.noto_sans_sc_semibold, FontWeight.SemiBold))
private val regular = FontFamily(Font(R.font.noto_sans_sc_regular))

private enum class PracticePhase { Loading, Failed, Question, Result, Solution }

@Composable
internal fun PracticeFlow(accessToken: String, packId: String, nodes: List<PackNodeView>, onLeave: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reduceMotion = remember { ReduceMotion.isEnabled(context) }
    val current = PracticeRules.trail(nodes, nodes.firstOrNull { it.kind == "point" && it.isCurrent }?.id.orEmpty())
    val nodeId = nodes.firstOrNull { it.kind == "point" && it.isCurrent }?.id
    var phase by remember { mutableStateOf(PracticePhase.Loading) }
    var failure by remember { mutableStateOf("") }
    var session by remember { mutableStateOf<PracticeSession?>(null) }
    var cardIndex by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var judged by remember { mutableStateOf<PracticeAnswerResponse?>(null) }
    var hints by remember { mutableStateOf(mapOf<String, String>()) }
    var hintLeft by remember { mutableIntStateOf(0) }
    var solutionLeft by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<PracticeSessionResult?>(null) }
    var solutionText by remember { mutableStateOf("") }
    var solutionCard by remember { mutableStateOf("") }
    var followup by remember { mutableStateOf("") }
    var focusOpen by remember { mutableStateOf(false) }
    var comboOpen by remember { mutableStateOf(false) }
    var comboWhale by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf("") }
    var elapsed by remember { mutableLongStateOf(0L) }
    var busy by remember { mutableStateOf(false) }
    var rememberedWrong by remember { mutableStateOf(setOf<String>()) }
    var showOptions by remember { mutableStateOf(true) }
    val frames = remember { loadRunFrames(context) }
    var frame by remember { mutableIntStateOf(0) }
    var glyph by remember { mutableIntStateOf(0) }

    LaunchedEffect(packId, nodeId) {
        if (nodeId.isNullOrEmpty()) {
            failure = PracticeRules.NO_CURRENT
            phase = PracticePhase.Failed
            return@LaunchedEffect
        }
        val started = withContext(Dispatchers.IO) { PracticeRemote.start(accessToken, packId, nodeId) }
        when (started) {
            is PracticeResult.Failed -> {
                failure = started.message
                phase = PracticePhase.Failed
            }
            is PracticeResult.Ready -> {
                session = started.value
                cardIndex = started.value.cards.indexOfFirst { it.card_id == started.value.current_card_id }.coerceAtLeast(0)
                hintLeft = started.value.hint_remaining_today.toInt()
                solutionLeft = started.value.solution_remaining_today.toInt()
                elapsed = started.value.elapsed_ms
                phase = PracticePhase.Question
            }
        }
    }
    LaunchedEffect(phase, frames) {
        if (phase != PracticePhase.Loading || frames.isEmpty()) return@LaunchedEffect
        while (true) {
            delay(40)
            frame = (frame + 1) % frames.size
        }
    }
    LaunchedEffect(phase) {
        if (phase != PracticePhase.Loading) return@LaunchedEffect
        while (true) {
            delay(420)
            glyph = (glyph + 1) % 3
        }
    }
    LaunchedEffect(phase, session?.session_id) {
        if (phase != PracticePhase.Question) return@LaunchedEffect
        while (true) {
            delay(1000)
            elapsed += 1000
        }
    }

    Box(Modifier.fillMaxSize().background(if (phase == PracticePhase.Loading) loadBg else paper)) {
        when (phase) {
            PracticePhase.Loading -> LoadingPage(frames, frame, glyph, onLeave)
            PracticePhase.Failed -> FailedPage(failure, onLeave)
            PracticePhase.Question -> {
                val live = session
                val card = live?.cards?.getOrNull(cardIndex)
                if (live == null || card == null) {
                    FailedPage(failure.ifBlank { "服务暂时不可用" }, onLeave)
                } else {
                    QuestionPage(
                        trail = current.ifBlank { PracticeRules.trail(nodes, live.node_id) },
                        session = live,
                        card = card,
                        selected = selected,
                        judged = judged?.takeIf { it.card_id == card.card_id },
                        hint = hints[card.card_id],
                        hintLeft = hintLeft,
                        solutionLeft = solutionLeft,
                        elapsed = elapsed,
                        onClose = onLeave,
                        onToggle = { id ->
                            if (busy) return@QuestionPage
                            val stay = judged?.card_id == card.card_id && judged?.stay_on_card == true
                            if (stay) return@QuestionPage
                            if (judged?.card_id == card.card_id && judged?.auto_advance == true) return@QuestionPage
                            busy = true
                            val cardId = card.card_id
                            scope.launch {
                                val response = withContext(Dispatchers.IO) {
                                    PracticeRemote.judge(accessToken, live.session_id, cardId, id)
                                }
                                busy = false
                                if (response is PracticeResult.Failed) {
                                    pending = response.message
                                    if (response.message.contains("提示") || response.message.contains("专注")) {
                                        // keep page
                                    }
                                    return@launch
                                }
                                val answer = (response as PracticeResult.Ready).value
                                judged = answer
                                if (answer.requeued == true || answer.correct.not()) rememberedWrong = rememberedWrong + cardId
                                selected = answer.selected_option_ids.orEmpty().toSet()
                                elapsed = answer.elapsed_ms
                                comboOpen = answer.combo_hit_3
                                comboWhale = answer.combo_hit_3
                                focusOpen = answer.session_status == "focus_exhausted"
                                if (answer.session_status == "completed") {
                                    result = answer.result ?: withContext(Dispatchers.IO) {
                                        (PracticeRemote.result(accessToken, live.session_id) as? PracticeResult.Ready)?.value
                                    }
                                    if (!focusOpen) phase = PracticePhase.Result
                                    return@launch
                                }
                                if (answer.auto_advance == true && answer.stay_on_card != true) {
                                    delay(if (reduceMotion) 160 else 480)
                                    val nextId = answer.current_card_id
                                    val nextIndex = live.cards.indexOfFirst { it.card_id == nextId }.takeIf { it >= 0 }
                                        ?: (cardIndex + 1).coerceAtMost(live.cards.lastIndex)
                                    cardIndex = nextIndex
                                    selected = emptySet()
                                    judged = null
                                    // refresh session snapshot fields from answer
                                }
                            }
                        },
                        onPrimary = {
                            val currentJudged = judged
                            if (busy || currentJudged == null || currentJudged.card_id != card.card_id) return@QuestionPage
                            if (currentJudged.stay_on_card != true) return@QuestionPage
                            busy = true
                            val cardId = card.card_id
                            scope.launch {
                                val response = withContext(Dispatchers.IO) {
                                    PracticeRemote.advance(accessToken, live.session_id, cardId)
                                }
                                busy = false
                                if (response is PracticeResult.Failed) {
                                    pending = response.message
                                    return@launch
                                }
                                val answer = (response as PracticeResult.Ready).value
                                elapsed = answer.elapsed_ms
                                if (answer.session_status == "completed") {
                                    result = answer.result ?: withContext(Dispatchers.IO) {
                                        (PracticeRemote.result(accessToken, live.session_id) as? PracticeResult.Ready)?.value
                                    }
                                    phase = PracticePhase.Result
                                    return@launch
                                }
                                val nextId = answer.current_card_id
                                val nextIndex = live.cards.indexOfFirst { it.card_id == nextId }.takeIf { it >= 0 }
                                    ?: (cardIndex + 1).coerceAtMost(live.cards.lastIndex)
                                cardIndex = nextIndex
                                selected = emptySet()
                                judged = null
                            }
                        },
                        onHint = {
                            scope.launch {
                                when (val response = withContext(Dispatchers.IO) { PracticeRemote.hint(accessToken, live.session_id, card.card_id) }) {
                                    is PracticeResult.Failed -> {
                                        pending = response.message
                                        if (response.message.contains("提示") || response.message.contains("用完") || response.message.contains("已用完")) {
                                            pending = "提示不足：可买提示包或开通 Unlimited（未开放）"
                                        }
                                    }
                                    is PracticeResult.Ready -> {
                                        hints = hints + (card.card_id to response.value.hint_text)
                                        hintLeft = response.value.hint_remaining_today.toInt()
                                    }
                                }
                            }
                        },
                        onReveal = {
                            if (busy) return@QuestionPage
                            busy = true
                            val cardId = card.card_id
                            scope.launch {
                                val response = withContext(Dispatchers.IO) { PracticeRemote.reveal(accessToken, live.session_id, cardId) }
                                busy = false
                                when (response) {
                                    is PracticeResult.Failed -> pending = response.message
                                    is PracticeResult.Ready -> {
                                        judged = response.value
                                        selected = response.value.selected_option_ids.orEmpty().toSet()
                                        elapsed = response.value.elapsed_ms
                                    }
                                }
                            }
                        },
                        onSolution = {
                            scope.launch {
                                when (val response = withContext(Dispatchers.IO) { PracticeRemote.solution(accessToken, live.session_id, card.card_id) }) {
                                    is PracticeResult.Failed -> pending = response.message
                                    is PracticeResult.Ready -> {
                                        solutionCard = card.card_id
                                        solutionText = response.value.body
                                        solutionLeft = response.value.solution_remaining_today.toInt()
                                        phase = PracticePhase.Solution
                                    }
                                }
                            }
                        },
                        onPending = { pending = PracticeRules.PENDING },
                    )
                }
            }
            PracticePhase.Result -> ResultPage(
                result = result,
                reduceMotion = reduceMotion,
                onContinue = onLeave,
                onPending = { pending = PracticeRules.PENDING },
            )
            PracticePhase.Solution -> SolutionPage(
                body = solutionText,
                question = followup,
                onQuestion = { followup = it },
                onAsk = {
                    val live = session ?: return@SolutionPage
                    if (followup.isBlank()) return@SolutionPage
                    scope.launch {
                        when (val response = withContext(Dispatchers.IO) { PracticeRemote.followup(accessToken, live.session_id, solutionCard, followup) }) {
                            is PracticeResult.Failed -> pending = response.message
                            is PracticeResult.Ready -> solutionText = response.value.body
                        }
                    }
                },
                onPlain = {
                    val live = session ?: return@SolutionPage
                    scope.launch {
                        when (val response = withContext(Dispatchers.IO) { PracticeRemote.followup(accessToken, live.session_id, solutionCard, "请用更直白的话再讲一遍") }) {
                            is PracticeResult.Failed -> pending = response.message
                            is PracticeResult.Ready -> solutionText = response.value.body
                        }
                    }
                },
                onShare = { pending = PracticeRules.PENDING },
                onBack = { phase = PracticePhase.Question },
            )
        }
        if (focusOpen) {
            FocusSheet(reduceMotion, onClose = {
                focusOpen = false
                if (result != null) phase = PracticePhase.Result else onLeave()
            },             onSkip = {
                val id = session?.session_id ?: return@FocusSheet
                scope.launch { pending = withContext(Dispatchers.IO) { PracticeRemote.focusSkip(accessToken, id, "coins") } }
            }, onVip = {
                val id = session?.session_id ?: return@FocusSheet
                scope.launch { pending = withContext(Dispatchers.IO) { PracticeRemote.focusSkip(accessToken, id, "vip") } }
            })
        }
        if (comboOpen) {
            ComboCard(reduceMotion, if (comboWhale) "practice/whale.png" else "practice/chick.png", onClose = { comboOpen = false })
        }
        if (pending.isNotEmpty()) {
            Text(
                pending,
                color = Color.White,
                fontFamily = semi,
                fontSize = 14.sp,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 72.dp).clip(RoundedCornerShape(20.dp)).background(ink).padding(horizontal = 16.dp, vertical = 10.dp).clickable { pending = "" },
            )
        }
    }
}

@Composable
private fun LoadingPage(frames: List<androidx.compose.ui.graphics.ImageBitmap>, frame: Int, glyph: Int, onLeave: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) { CircleButton(onLeave) }
        Spacer(Modifier.height(36.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PracticeRules.LOADING.forEachIndexed { index, char ->
                val scale by animateFloatAsState(if (index == glyph) 1.35f else 1f, label = "load-glyph")
                Text(
                    char.toString(),
                    color = ink,
                    fontFamily = semi,
                    fontSize = 28.sp,
                    modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale },
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        if (frames.isEmpty()) {
            Text(PracticeRules.ALPHA_FAILED, color = ink, fontFamily = regular, fontSize = 15.sp)
        } else {
            // 方案 B：松鼠可见高度约屏高 24%（稿 205@2x / 780）
            Image(frames[frame], contentDescription = "小松鼠奔跑", modifier = Modifier.fillMaxWidth(0.62f).height(205.dp), contentScale = ContentScale.Fit)
        }
    }
}

@Composable
private fun FailedPage(message: String, onLeave: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(16.dp)) {
        CircleButton(onLeave)
        Text(message, color = ink, fontFamily = semi, fontSize = 18.sp, modifier = Modifier.padding(top = 28.dp))
    }
}

@Composable
private fun QuestionPage(
    trail: String,
    session: PracticeSession,
    card: PracticeSessionCard,
    selected: Set<String>,
    judged: PracticeAnswerResponse?,
    hint: String?,
    hintLeft: Int,
    solutionLeft: Int,
    elapsed: Long,
    onClose: () -> Unit,
    onToggle: (String) -> Unit,
    onPrimary: () -> Unit,
    onHint: () -> Unit,
    onReveal: () -> Unit,
    onSolution: () -> Unit,
    onPending: () -> Unit,
) {
    val stay = judged?.stay_on_card == true
    val enabled = stay
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleButton(onClose, close = true)
            Text(PracticeRules.MODE, modifier = Modifier.weight(1f), color = ink, fontFamily = semi, fontSize = 16.sp)
            Text(PracticeRules.progress(session.answered_count.toInt() + if (judged == null) 0 else 0, card.let { session.total_count.toInt() }), color = muted, fontFamily = regular, fontSize = 13.sp)
        }
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat(PracticeRules.elapsedLabel(elapsed))
            Stat("钥匙 ${session.experience}")
            Stat("红心 ${if (judged != null) judged.focus_remaining else session.focus_remaining}")
            Stat(heartExtras(judged))
            Stat("连击 ${if (judged != null) judged.combo else session.combo}")
            Stat("0 ${PracticeRules.EXPERIENCE}")
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(trail, color = muted, fontFamily = regular, fontSize = 13.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("新题", color = Color(0xFF1FA97A), fontFamily = semi, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                Text(card.type_label ?: PracticeRules.MODE, color = brand, fontFamily = semi, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(brandSoft).padding(horizontal = 8.dp, vertical = 4.dp))
            }
            Text("提示剩余 $hintLeft · 解答剩余 $solutionLeft", color = muted, fontFamily = regular, fontSize = 12.sp)
            Text(card.stem, color = ink, fontFamily = semi, fontSize = 22.sp)
            if (!hint.isNullOrBlank()) Text(hint, color = muted, fontFamily = regular, fontSize = 14.sp)
            card.options.forEach { option ->
                val verdict = judged?.option_verdicts?.firstOrNull { it.option_id == option.option_id }
                val bg = when {
                    verdict?.is_correct == true -> correctBg
                    verdict?.selected == true && verdict.is_correct == false -> wrongBg
                    option.option_id in selected -> brandSoft
                    else -> optionBg
                }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(bg).clickable { onToggle(option.option_id) }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(option.text, color = ink, fontFamily = regular, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    if (verdict?.is_correct == true) Text("✓", color = Color(0xFF14956A), fontFamily = semi)
                    if (verdict?.selected == true && !verdict.is_correct) Text("×", color = Color(0xFFE15B64), fontFamily = semi)
                }
            }
        }
        if (judged != null) {
            Text(if (judged.correct) "答对" else "专注 -1", color = ink, fontFamily = semi, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp))
        }
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tool(PracticeRules.HINT, onHint)
            Tool(PracticeRules.ANSWER, onReveal)
        }
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tool(PracticeRules.SOLUTION, onSolution)
            Tool(PracticeRules.ASK_FRIEND, onPending)
        }
        if (stay) {
            Box(
                Modifier.padding(16.dp).fillMaxWidth().height(50.dp).clip(RoundedCornerShape(25.dp)).background(brand).clickable { onPrimary() },
                contentAlignment = Alignment.Center,
            ) {
                Text(PracticeRules.NEXT, color = Color.White, fontFamily = semi, fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun ResultPage(result: PracticeSessionResult?, reduceMotion: Boolean, onContinue: () -> Unit, onPending: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("答题完成", color = brand, fontFamily = semi, fontSize = 28.sp)
        Text("0 ${PracticeRules.EXPERIENCE}", color = ink, fontFamily = semi, fontSize = 14.sp)
        if (result != null) {
            val rate = if (result.total_count == 0L) 0 else (result.correct_count * 100 / result.total_count).toInt()
            Text("$rate%", color = ink, fontFamily = semi, fontSize = 42.sp)
            Text("答对 ${result.correct_count} · 答错 ${result.wrong_count}", color = ink, fontFamily = regular, fontSize = 15.sp)
            Text("用时 ${PracticeRules.elapsedLabel(result.elapsed_ms)}", color = muted, fontFamily = regular, fontSize = 14.sp)
            Text("金币 ${result.coins_earned} · ${PracticeRules.EXPERIENCE} ${result.experience} · 最高连击 ${result.max_combo}", color = ink, fontFamily = regular, fontSize = 14.sp)
            Text("晶石 ${PracticeRules.crystalLabel(result.crystal_state)}", color = ink, fontFamily = semi, fontSize = 15.sp)
            if (result.check_in_feedback) {
                CharacterCard("practice/chick.png", "打卡奖励", "0 ${PracticeRules.EXPERIENCE}")
            }
            if (PracticeRules.showConfetti(reduceMotion)) {
                Text("✦  ✦  ✦", color = brand, fontFamily = semi, fontSize = 18.sp)
            }
        }
        PendingRow(PracticeRules.HARD, onPending)
        PendingRow(PracticeRules.SPEED, onPending)
        PendingRow(PracticeRules.CHALLENGE, onPending)
        Box(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(25.dp)).background(brand).clickable(onClick = onContinue), contentAlignment = Alignment.Center) {
            Text(PracticeRules.CONTINUE, color = Color.White, fontFamily = semi, fontSize = 16.sp)
        }
    }
}

@Composable
private fun SolutionPage(body: String, question: String, onQuestion: (String) -> Unit, onAsk: () -> Unit, onPlain: () -> Unit, onShare: () -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Qlutch", color = ink, fontFamily = semi, fontSize = 16.sp)
        Text(body, color = ink, fontFamily = regular, fontSize = 15.sp, modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()))
        androidx.compose.foundation.text.BasicTextField(
            value = question,
            onValueChange = onQuestion,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).padding(12.dp),
            textStyle = androidx.compose.ui.text.TextStyle(fontFamily = regular, fontSize = 15.sp, color = ink),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tool(PracticeRules.PLAIN, onPlain)
            Tool(PracticeRules.FOLLOW, onAsk)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tool(PracticeRules.SHARE, onShare)
            Tool(PracticeRules.ASK_FRIEND, onShare)
        }
        Box(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(25.dp)).background(brand).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
            Text(PracticeRules.CONTINUE, color = Color.White, fontFamily = semi, fontSize = 16.sp)
        }
    }
}

@Composable
private fun FocusSheet(reduceMotion: Boolean, onClose: () -> Unit, onSkip: () -> Unit, onVip: () -> Unit) {
    PublicSheet(onDismiss = onClose, reduceMotion = reduceMotion, onClose = onClose) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(PracticeRules.FOCUS_TITLE, color = ink, fontFamily = semi, fontSize = 20.sp)
            Text("0", color = ink, fontFamily = semi, fontSize = 28.sp)
            Text(PracticeRules.COOLDOWN, color = muted, fontFamily = regular, fontSize = 14.sp)
            if (!reduceMotion) {
                Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFFFD1C7)))
            }
            Text(PracticeRules.SKIP_COINS, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(optionBg).clickable(onClick = onSkip).padding(14.dp), color = ink, fontFamily = semi, fontSize = 15.sp)
            Text(PracticeRules.OPEN_VIP, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(brand).clickable(onClick = onVip).padding(14.dp), color = Color.White, fontFamily = semi, fontSize = 15.sp)
        }
    }
}

@Composable
private fun ComboCard(reduceMotion: Boolean, asset: String, onClose: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0x33000000)).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
        Column(Modifier.padding(32.dp).clip(RoundedCornerShape(24.dp)).background(Color.White).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("3连命中", color = Color.White, fontFamily = semi, modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFFFF6B4A)).padding(horizontal = 16.dp, vertical = 8.dp))
            CharacterCard(asset, "", "0 ${PracticeRules.EXPERIENCE}")
            if (PracticeRules.showConfetti(reduceMotion)) Text("✦", color = brand)
        }
    }
}

@Composable
private fun CharacterCard(asset: String, title: String, line: String) {
    val context = LocalContext.current
    val image = remember(asset) {
        runCatching { context.assets.open(asset).use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull()
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (title.isNotEmpty()) Text(title, color = ink, fontFamily = semi, fontSize = 16.sp)
        if (image != null) Image(image, contentDescription = null, modifier = Modifier.size(120.dp))
        Text(line, color = ink, fontFamily = semi, fontSize = 16.sp)
    }
}

@Composable
private fun Stat(text: String) {
    Text(text, color = ink, fontFamily = regular, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White).padding(horizontal = 8.dp, vertical = 6.dp))
}

@Composable
private fun Tool(label: String, onClick: () -> Unit) {
    Text(label, color = ink, fontFamily = semi, fontSize = 14.sp, modifier = Modifier.clip(RoundedCornerShape(22.dp)).background(Color.White).clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp))
}

@Composable
private fun PendingRow(label: String, onClick: () -> Unit) {
    Text(label, color = ink, fontFamily = semi, fontSize = 15.sp, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.White).clickable(onClick = onClick).padding(14.dp))
}

private fun loadRunFrames(context: android.content.Context): List<androidx.compose.ui.graphics.ImageBitmap> {
    val options = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
    val frames = (1..50).mapNotNull { index ->
        val name = "practice/run/frame-%02d.webp".format(index)
        runCatching {
            context.assets.open(name).use { BitmapFactory.decodeStream(it, null, options) }
        }.getOrNull()
    }
    val first = frames.firstOrNull() ?: return emptyList()
    if (!first.hasAlpha()) return emptyList()
    val corner = first.getPixel(0, 0)
    if (AndroidColor.alpha(corner) > 250 && AndroidColor.red(corner) < 8 && AndroidColor.green(corner) < 8 && AndroidColor.blue(corner) < 8) {
        return emptyList()
    }
    return frames.map { it.asImageBitmap() }
}


private fun heartExtras(judged: PracticeAnswerResponse?): String {
    val yellow = judged?.yellow_heart_count ?: 0L
    val blue = judged?.blue_heart_inventory ?: 0L
    val parts = mutableListOf<String>()
    if (yellow > 0L) parts += "黄心 $yellow"
    if (blue > 0L) parts += "蓝心 $blue"
    return parts.joinToString(" · ").ifBlank { "心" }
}
