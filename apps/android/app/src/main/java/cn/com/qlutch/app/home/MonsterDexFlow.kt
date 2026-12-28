
package cn.com.qlutch.app.home

import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.ui.ActionButton
import cn.com.qlutch.app.ui.ActionButtonType
import cn.com.qlutch.app.ui.PublicCapsuleTab
import cn.com.qlutch.app.ui.PublicCapsuleTabs
import kotlin.math.min
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import cn.com.qlutch.app.ui.HeaderBackChevron

private val paperLight = Color(0xFFF7F7F8)
private val Paper: Color
    get() = if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else paperLight
private val Ink = Color(0xFF1C1F33)
private val Muted = Color(0xFF6B7280)
private val Mint = Color(0xFF00BFA6)
private val CardBg = Color(0xFFFFFFFF)

private enum class DexPhase { Dex, Hatch, Reveal, Collect, Detail }

@Composable
fun MonsterDexFlow(
    accessToken: String,
    onClose: () -> Unit,
    onGoStudy: () -> Unit,
) {
    val context = LocalContext.current
    var phase by remember { mutableStateOf(DexPhase.Dex) }
    var tab by remember { mutableStateOf("mine") }
    var eggHolding by remember { mutableStateOf(false) }
    var eggReady by remember { mutableStateOf(false) }
    var eggProgress by remember { mutableIntStateOf(0) }
    var eggNeed by remember { mutableIntStateOf(10) }
    var feedInventory by remember { mutableIntStateOf(0) }
    var equipSlots by remember { mutableIntStateOf(2) }
    var items by remember { mutableStateOf(MonsterCatalog.all()) }
    var equipped by remember { mutableStateOf<List<MonsterItem>>(emptyList()) }
    var hatched by remember { mutableStateOf<MonsterItem?>(null) }
    var detailId by remember { mutableIntStateOf(1) }
    var loading by remember { mutableStateOf(true) }

    fun reload(then: (() -> Unit)? = null) {
        Thread {
            when (val r = PracticeRemote.monsters(accessToken)) {
                is PracticeResult.Ready<*> -> {
                    val snap = r.value as PracticeRemote.MonstersSnapshot
                    Handler(Looper.getMainLooper()).post {
                        eggHolding = snap.eggHolding
                        eggReady = snap.eggReady
                        eggProgress = snap.eggProgress
                        eggNeed = snap.eggNeed.coerceAtLeast(1)
                        feedInventory = snap.feedInventory
                        equipSlots = snap.equipSlots.coerceAtLeast(2)
                        items = snap.items
                        equipped = snap.equipped
                        loading = false
                        then?.invoke()
                    }
                }
                else -> Handler(Looper.getMainLooper()).post {
                    items = MonsterCatalog.all()
                    loading = false
                    then?.invoke()
                }
            }
        }.start()
    }

    LaunchedEffect(accessToken) { reload() }

    when (phase) {
        DexPhase.Dex -> MonsterDexPage(
            tab = tab,
            onTab = { EggSound.play(context, "ui-switch"); tab = it },
            eggReady = eggReady,
            equipped = equipped,
            equipSlots = equipSlots,
            items = items,
            onBack = { EggSound.play(context, "ui-tap"); onClose() },
            onOpenHatch = { EggSound.play(context, "egg-enter"); phase = DexPhase.Hatch },
            onStudy = { EggSound.play(context, "ui-tap"); onGoStudy() },
            onOpenDetail = { id -> EggSound.play(context, "ui-tap"); detailId = id; phase = DexPhase.Detail },
        )
        DexPhase.Hatch -> EggHatchPage(
            onClose = { EggSound.play(context, "ui-tap"); phase = DexPhase.Dex },
            onCompleted = {
                Thread {
                    when (val r = PracticeRemote.hatchEgg(accessToken)) {
                        is PracticeResult.Ready<*> -> {
                            val res = r.value as PracticeRemote.HatchResult
                            Handler(Looper.getMainLooper()).post {
                                hatched = res.monster
                                reload { phase = DexPhase.Reveal }
                            }
                        }
                        else -> Handler(Looper.getMainLooper()).post {
                            val pick = items.firstOrNull { !it.owned } ?: items.first()
                            hatched = pick.copy(owned = true, level = 1)
                            phase = DexPhase.Reveal
                        }
                    }
                }.start()
            },
        )
        DexPhase.Reveal -> {
            val m = hatched
            if (m == null) phase = DexPhase.Dex else HatchRevealPage(
                monster = m,
                onClose = { EggSound.play(context, "ui-tap"); phase = DexPhase.Collect },
                onAppear = { EggSound.play(context, "egg-reveal") },
            )
        }
        DexPhase.Collect -> {
            val m = hatched
            MonsterCollectPage(
                items = items.map { if (m != null && it.id == m.id) it.copy(owned = true) else it },
                highlightId = m?.id ?: 0,
                onContinue = {
                    EggSound.play(context, "ui-tap")
                    detailId = m?.id ?: detailId
                    phase = DexPhase.Detail
                },
                onClose = { EggSound.play(context, "ui-tap"); phase = DexPhase.Dex; tab = "mine"; reload() },
                onCell = { id -> EggSound.play(context, "ui-tap"); detailId = id; phase = DexPhase.Detail },
                onLanded = { EggSound.play(context, "egg-collect") },
            )
        }
        DexPhase.Detail -> {
            val owned = items.filter { it.owned }.ifEmpty { listOfNotNull(hatched) }
            val idx = owned.indexOfFirst { it.id == detailId }.let { if (it < 0) 0 else it }
            MonsterDetailPage(
                monsters = owned,
                index = idx,
                feedInventory = feedInventory,
                equippedIds = equipped.map { it.id }.toSet(),
                onClose = { EggSound.play(context, "ui-tap"); phase = DexPhase.Dex; tab = "mine"; reload() },
                onSwitch = { next ->
                    EggSound.play(context, "ui-switch")
                    if (owned.isNotEmpty()) {
                        val n = ((idx + next) % owned.size + owned.size) % owned.size
                        detailId = owned[n].id
                    }
                },
            )
        }
    }
}


@Composable
private fun MonsterDexPage(
    tab: String,
    onTab: (String) -> Unit,
    eggReady: Boolean,
    equipped: List<MonsterItem>,
    equipSlots: Int,
    items: List<MonsterItem>,
    onBack: () -> Unit,
    onOpenHatch: () -> Unit,
    onStudy: () -> Unit,
    onOpenDetail: (Int) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Paper)) {
        val scale = min(maxWidth.value, 430f) / 390f
        fun d(v: Float) = (v * scale).dp
        fun spx(v: Float) = (v * scale).sp
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().height(d(48f)).padding(horizontal = d(8f)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircleIconButton("←", onBack, scale)
                Spacer(Modifier.weight(1f))
                Text("怪物图鉴", color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = spx(17f), fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.size(d(36f)))
            }
            PublicCapsuleTabs(
                tabs = listOf(PublicCapsuleTab("mine", "我的怪物"), PublicCapsuleTab("all", "全部图鉴")),
                selectedId = tab,
                scale = scale,
                onSelect = onTab,
            )
            if (tab == "mine") {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = d(16f)),
                ) {
                    Spacer(Modifier.height(d(8f)))
                    if (eggReady) ReadyEggCard(scale, onOpenHatch) else LearningEggCard(scale, onStudy)
                    Spacer(Modifier.height(d(20f)))
                    val activeLabel = "活跃怪物 (" + equipped.size.coerceAtMost(equipSlots) + ")"
                    Text(activeLabel, color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = spx(15f), fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(d(10f)))
                    Row(horizontalArrangement = Arrangement.spacedBy(d(10f))) {
                        repeat(equipSlots) { slot ->
                            val m = equipped.getOrNull(slot)
                            EquippedCard(m, scale) { if (m != null) onOpenDetail(m.id) }
                        }
                    }
                    Spacer(Modifier.height(d(24f)))
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(d(14f))).background(cn.com.qlutch.app.ui.qlutchSurface(Color(0xFFE8E8EE))).then(if (cn.com.qlutch.app.ui.qlutchDarkActive()) Modifier.border(d(1f), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE8E8EE)), RoundedCornerShape(d(14f))) else Modifier)
                            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = {})
                            .padding(vertical = d(14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("购买更多槽位 · 500 金币", color = cn.com.qlutch.app.ui.qlutchMuted(Muted), fontSize = spx(14f), fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.height(d(24f)))
                }
            } else {
                val ownedCount = items.count { it.owned }
                Column(Modifier.weight(1f).padding(horizontal = d(16f))) {
                    Spacer(Modifier.height(d(8f)))
                    Text("" + ownedCount + " / 30", color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = spx(28f), fontWeight = FontWeight.Bold)
                    Text("已收集", color = cn.com.qlutch.app.ui.qlutchMuted(Muted), fontSize = spx(13f))
                    Spacer(Modifier.height(d(12f)))
                    MonsterGrid(items = items, highlightId = 0, scale = scale, onClick = { if (it.owned) onOpenDetail(it.id) }, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ReadyEggCard(scale: Float, onOpen: () -> Unit) {
    fun d(v: Float) = (v * scale).dp
    fun spx(v: Float) = (v * scale).sp
    val egg = rememberAssetBitmap("practice/egg/egg-intact.png")
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(d(18f))).background(cn.com.qlutch.app.ui.qlutchSurface(CardBg))
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = onOpen)
            .padding(d(14f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (egg != null) Image(egg, null, Modifier.size(d(64f)), contentScale = ContentScale.Fit)
        Spacer(Modifier.width(d(12f)))
        Column(Modifier.weight(1f)) {
            Text("可以开蛋了！", color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = spx(16f), fontWeight = FontWeight.SemiBold)
            Text("点击打开恐龙蛋", color = cn.com.qlutch.app.ui.qlutchMuted(Muted), fontSize = spx(13f))
        }
        Text("›", color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = spx(22f), fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LearningEggCard(scale: Float, onStudy: () -> Unit) {
    fun d(v: Float) = (v * scale).dp
    fun spx(v: Float) = (v * scale).sp
    val egg = rememberAssetBitmap("practice/egg/egg-intact.png")
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(d(18f))).background(cn.com.qlutch.app.ui.qlutchSurface(CardBg)).padding(d(16f)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("学习来获得怪物蛋", color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = spx(15f), fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(d(10f)))
        if (egg != null) Image(egg, null, Modifier.size(d(88f)), contentScale = ContentScale.Fit)
        Spacer(Modifier.height(d(12f)))
        Box(
            Modifier.clip(RoundedCornerShape(d(12f))).background(if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Ink).then(if (cn.com.qlutch.app.ui.qlutchDarkActive()) Modifier.border(d(2f), cn.com.qlutch.app.ui.QlutchDarkTheme.primaryStroke, RoundedCornerShape(d(12f))) else Modifier)
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = onStudy)
                .padding(horizontal = d(28f), vertical = d(10f)),
        ) {
            Text("学习", color = if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else Color.White, fontSize = spx(14f), fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun EquippedCard(monster: MonsterItem?, scale: Float, onClick: () -> Unit) {
    fun d(v: Float) = (v * scale).dp
    fun spx(v: Float) = (v * scale).sp
    Box(
        Modifier.width(d(160f)).height(d(150f)).clip(RoundedCornerShape(d(16f)))
            .background(cn.com.qlutch.app.ui.qlutchSurface(CardBg))
            .then(if (monster != null) Modifier.border(d(2f), Mint, RoundedCornerShape(d(16f))) else Modifier)
            .clickable(enabled = monster != null, indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = onClick)
            .padding(d(10f)),
    ) {
        if (monster == null) {
            Text("空槽", color = cn.com.qlutch.app.ui.qlutchMuted(Muted), fontSize = spx(13f), modifier = Modifier.align(Alignment.Center))
        } else {
            val bmp = rememberAssetBitmap(MonsterCatalog.colorPath(monster.assetKey))
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box {
                    if (bmp != null) Image(bmp, null, Modifier.size(d(72f)), contentScale = ContentScale.Fit)
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(d(22f)).clip(CircleShape).background(Ink),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("" + monster.level, color = Color.White, fontSize = spx(11f), fontWeight = FontWeight.Bold)
                    }
                }
                Text(monster.nameZh, color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = spx(13f), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(monster.bonusText, color = cn.com.qlutch.app.ui.qlutchMuted(Muted), fontSize = spx(11f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun rememberAssetBitmap(path: String): androidx.compose.ui.graphics.ImageBitmap? {
    val context = LocalContext.current
    return remember(path) {
        runCatching {
            context.assets.open(path).use { input ->
                BitmapFactory.decodeStream(input)?.asImageBitmap()
            }
        }.getOrNull()
    }
}

@Composable
private fun CircleIconButton(label: String, onClick: () -> Unit, scale: Float) {
    fun d(v: Float) = (v * scale).dp
    fun spx(v: Float) = (v * scale).sp
    if (label == "←") {
        Box(
            Modifier.size(d(36f)).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface())
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            HeaderBackChevron(Modifier.size(d(18f)), scale = scale, box = 18f)
        }
        return
    }
    Box(
        Modifier.size(d(36f)).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface(Color(0xFFE8E8EE))).then(if (cn.com.qlutch.app.ui.qlutchDarkActive()) Modifier.border(d(1f), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE8E8EE)), CircleShape) else Modifier)
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = spx(18f), fontWeight = FontWeight.Bold)
    }
}


@Composable
private fun EggHatchPage(
    onClose: () -> Unit,
    onCompleted: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var progress by remember { mutableFloatStateOf(0f) }
    var hint by remember { mutableStateOf("点击恐龙蛋来打开它") }
    var lastTapAt by remember { mutableStateOf(0L) }
    var tapSeq by remember { mutableIntStateOf(0) }
    var retreating by remember { mutableStateOf(false) }
    val ring = remember { Animatable(0f) }
    var finishing by remember { mutableStateOf(false) }

    val tier = EggHatchRules.tier(progress)
    val eggPath = EggHatchRules.eggAsset(if (tier == EggHatchRules.CrackTier.Broken) EggHatchRules.CrackTier.Heaviest else tier)
    val eggBmp = rememberAssetBitmap(eggPath)

    // 点击推进：进度环短时推进到新值（估 0.2s）。
    LaunchedEffect(tapSeq) {
        if (tapSeq == 0) return@LaunchedEffect
        ring.animateTo(progress, tween(200, easing = LinearEasing))
    }

    // 回退：只以上一次点击（tapSeq）为 key。满 1 秒空闲后从当前进度按每秒 1/3
    // 连续匀速退到 0；中途再点会改 tapSeq 从而取消本次回退。进度变化不会重启本效果。
    LaunchedEffect(tapSeq) {
        if (tapSeq == 0 || finishing || progress <= 0f || progress >= 1f) return@LaunchedEffect
        delay(EggHatchRules.IDLE_BEFORE_RETREAT_MS)
        if (finishing) return@LaunchedEffect
        val start = ring.value
        if (start <= 0f) return@LaunchedEffect
        retreating = true
        EggSound.play(context, "egg-ring-retreat")
        try {
            val durationMs = ((start / EggHatchRules.RETREAT_PER_SECOND) * 1000f).toInt().coerceAtLeast(1)
            ring.animateTo(0f, tween(durationMs, easing = LinearEasing)) {
                val prevTier = EggHatchRules.tier(progress)
                progress = value
                val nowTier = EggHatchRules.tier(value)
                if (prevTier != nowTier) {
                    EggHatchRules.stepbackSound(prevTier, nowTier)?.let { EggSound.play(context, it) }
                }
            }
            progress = 0f
            hint = "点击恐龙蛋来打开它"
        } finally {
            retreating = false
            EggSound.stopRetreat(context)
        }
    }

    fun onTapEgg() {
        if (finishing) return
        // 打断回退：从环的当前值继续 +1/3
        val base = if (retreating) ring.value else progress
        if (retreating) {
            EggSound.stopRetreat(context)
            retreating = false
        }
        val from = EggHatchRules.tier(base)
        val next = EggHatchRules.afterTap(base)
        val to = EggHatchRules.tier(next)
        progress = next
        lastTapAt = System.currentTimeMillis()
        tapSeq += 1
        hint = "继续点！"
        val sound = EggHatchRules.advanceSound(from, to)
        // 现行规则：跨档不叠播 egg-tap；到 100% 只播 break
        if (sound != null && !(sound == "egg-tap" && from != to)) {
            if (to == EggHatchRules.CrackTier.Broken) {
                EggSound.play(context, "egg-break-100")
            } else if (from != to) {
                EggSound.play(context, sound)
            }
            // same-tier tap would play egg-tap; keep file, do not play under normal +1/3 path
        }
        if (next >= 1f) {
            finishing = true
            scope.launch {
                delay(900)
                onCompleted()
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Paper)) {
        val scale = min(maxWidth.value, 430f) / 390f
        fun d(v: Float) = (v * scale).dp
        fun spx(v: Float) = (v * scale).sp
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Box(Modifier.fillMaxWidth().height(d(48f))) {
                Box(Modifier.align(Alignment.CenterEnd).padding(end = d(12f))) {
                    CircleIconButton("×", onClose, scale)
                }
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = d(24f)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("打开你的恐龙蛋", color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = spx(22f), fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(d(8f)))
                Text(hint, color = cn.com.qlutch.app.ui.qlutchMuted(Muted), fontSize = spx(14f))
                Spacer(Modifier.height(d(28f)))
                Box(
                    Modifier.size(d(240f)).clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = { onTapEgg() },
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = size.minDimension * 0.045f
                        drawArc(
                            color = Color(0xFFE5E7EB),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(stroke / 2, stroke / 2),
                            size = Size(size.minDimension - stroke, size.minDimension - stroke),
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = Mint,
                            startAngle = -90f,
                            sweepAngle = 360f * ring.value,
                            useCenter = false,
                            topLeft = Offset(stroke / 2, stroke / 2),
                            size = Size(size.minDimension - stroke, size.minDimension - stroke),
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                    }
                    if (eggBmp != null && !finishing) {
                        Image(eggBmp, "dinosaur egg", Modifier.size(d(160f)), contentScale = ContentScale.Fit)
                    }
                }
                if (progress <= 0f && !finishing) {
                    Spacer(Modifier.height(d(12f)))
                    Text("↑", color = Mint, fontSize = spx(28f), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun HatchRevealPage(
    monster: MonsterItem,
    onClose: () -> Unit,
    onAppear: () -> Unit,
) {
    LaunchedEffect(monster.id) { onAppear() }
    val bmp = rememberAssetBitmap(MonsterCatalog.colorPath(monster.assetKey))
    BoxWithConstraints(Modifier.fillMaxSize().background(Paper)) {
        val scale = min(maxWidth.value, 430f) / 390f
        fun d(v: Float) = (v * scale).dp
        fun spx(v: Float) = (v * scale).sp
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Box(Modifier.fillMaxWidth().height(d(48f))) {
                Box(Modifier.align(Alignment.CenterEnd).padding(end = d(12f))) {
                    CircleIconButton("×", onClose, scale)
                }
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = d(24f)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("你发现了", color = cn.com.qlutch.app.ui.qlutchMuted(Muted), fontSize = spx(14f))
                Spacer(Modifier.height(d(6f)))
                Text(monster.nameZh, color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = spx(32f), fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(d(6f)))
                RarityChip("普通", scale)
                Spacer(Modifier.height(d(20f)))
                if (bmp != null) Image(bmp, monster.nameZh, Modifier.size(d(200f)), contentScale = ContentScale.Fit)
                Spacer(Modifier.height(d(20f)))
                BonusBar(monster.bonusText, scale)
                Spacer(Modifier.height(d(28f)))
                ActionButton(ActionButtonType.Primary, "继续", onClose, scale = scale)
            }
        }
    }
}

@Composable
private fun RarityChip(label: String, scale: Float) {
    fun d(v: Float) = (v * scale).dp
    fun spx(v: Float) = (v * scale).sp
    Box(
        Modifier.clip(RoundedCornerShape(d(8f))).background(cn.com.qlutch.app.ui.qlutchSurface(Color(0xFFE8E8EE))).then(if (cn.com.qlutch.app.ui.qlutchDarkActive()) Modifier.border(d(1f), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE8E8EE)), RoundedCornerShape(d(8f))) else Modifier).padding(horizontal = d(10f), vertical = d(4f)),
    ) {
        // 预留稀有 / 传说位置：本轮只展示普通
        Text(label, color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = spx(12f), fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun BonusBar(text: String, scale: Float) {
    fun d(v: Float) = (v * scale).dp
    fun spx(v: Float) = (v * scale).sp
    Row(
        Modifier.clip(RoundedCornerShape(d(14f))).background(Color(0xFFFFF4E5)).padding(horizontal = d(16f), vertical = d(12f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("🔥", fontSize = spx(18f))
        Spacer(Modifier.width(d(8f)))
        Text(text, color = Ink, fontSize = spx(15f), fontWeight = FontWeight.SemiBold)
    }
}


@Composable
private fun MonsterCollectPage(
    items: List<MonsterItem>,
    highlightId: Int,
    onContinue: () -> Unit,
    onClose: () -> Unit,
    onCell: (Int) -> Unit,
    onLanded: () -> Unit,
) {
    LaunchedEffect(highlightId) {
        delay(400)
        onLanded()
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Paper)) {
        val scale = min(maxWidth.value, 430f) / 390f
        fun d(v: Float) = (v * scale).dp
        fun spx(v: Float) = (v * scale).sp
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Box(Modifier.fillMaxWidth().height(d(48f))) {
                Box(Modifier.align(Alignment.CenterEnd).padding(end = d(12f))) {
                    CircleIconButton("×", onClose, scale)
                }
            }
            Text(
                "已加入图鉴",
                color = cn.com.qlutch.app.ui.qlutchInk(Ink),
                fontSize = spx(18f),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = d(16f)),
            )
            Spacer(Modifier.height(d(8f)))
            MonsterGrid(
                items = items,
                highlightId = highlightId,
                scale = scale,
                onClick = { onCell(it.id) },
                modifier = Modifier.weight(1f).padding(horizontal = d(12f)),
            )
            Box(Modifier.padding(horizontal = d(16f), vertical = d(12f))) {
                ActionButton(ActionButtonType.Primary, "继续", onContinue, scale = scale)
            }
        }
    }
}

@Composable
private fun MonsterDetailPage(
    monsters: List<MonsterItem>,
    index: Int,
    feedInventory: Int,
    equippedIds: Set<Int>,
    onClose: () -> Unit,
    onSwitch: (Int) -> Unit,
) {
    if (monsters.isEmpty()) {
        onClose()
        return
    }
    val monster = monsters[index.coerceIn(0, monsters.lastIndex)]
    val bmp = rememberAssetBitmap(MonsterCatalog.colorPath(monster.assetKey))
    val equipped = monster.id in equippedIds
    BoxWithConstraints(Modifier.fillMaxSize().background(Paper)) {
        val scale = min(maxWidth.value, 430f) / 390f
        fun d(v: Float) = (v * scale).dp
        fun spx(v: Float) = (v * scale).sp
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().height(d(48f)).padding(horizontal = d(12f)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier.clip(RoundedCornerShape(d(12f))).background(cn.com.qlutch.app.ui.qlutchSurface(Color(0xFFE8E8EE))).then(if (cn.com.qlutch.app.ui.qlutchDarkActive()) Modifier.border(d(1f), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE8E8EE)), RoundedCornerShape(d(12f))) else Modifier)
                        .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = {})
                        .padding(horizontal = d(10f), vertical = d(6f)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val egg = rememberAssetBitmap("practice/egg/egg-intact.png")
                    if (egg != null) Image(egg, null, Modifier.size(d(20f)), contentScale = ContentScale.Fit)
                    Spacer(Modifier.width(d(6f)))
                    Text("" + feedInventory, color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = spx(13f), fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.weight(1f))
                CircleIconButton("×", onClose, scale)
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = d(20f)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("怪物 #" + monster.id.toString().padStart(2, '0'), color = cn.com.qlutch.app.ui.qlutchMuted(Muted), fontSize = spx(13f))
                Text(monster.nameZh, color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = spx(28f), fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(d(6f)))
                RarityChip("普通", scale)
                Spacer(Modifier.height(d(12f)))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircleIconButton("‹", { onSwitch(-1) }, scale)
                    Spacer(Modifier.width(d(12f)))
                    Box {
                        if (bmp != null) Image(bmp, monster.nameZh, Modifier.size(d(200f)), contentScale = ContentScale.Fit)
                        Box(
                            Modifier.align(Alignment.BottomEnd).size(d(28f)).clip(CircleShape).background(Ink),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("" + monster.level, color = Color.White, fontSize = spx(12f), fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.width(d(12f)))
                    CircleIconButton("›", { onSwitch(1) }, scale)
                }
                Spacer(Modifier.height(d(16f)))
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(d(16f))).background(cn.com.qlutch.app.ui.qlutchSurface(CardBg)).padding(d(14f)),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🔥", fontSize = spx(16f))
                        Spacer(Modifier.width(d(8f)))
                        Text(monster.bonusText, color = cn.com.qlutch.app.ui.qlutchInk(Ink), fontSize = spx(14f), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        if (equipped) {
                            Text("已装备", color = Mint, fontSize = spx(12f), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(Modifier.height(d(12f)))
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(d(16f))).background(cn.com.qlutch.app.ui.qlutchSurface(CardBg))
                        .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = {})
                        .padding(d(14f)),
                ) {
                    Text("喂养以升到 " + (monster.level + 1) + " 级", color = cn.com.qlutch.app.ui.qlutchMuted(Muted), fontSize = spx(14f))
                }
                Spacer(Modifier.height(d(24f)))
            }
        }
    }
}

@Composable
private fun MonsterGrid(
    items: List<MonsterItem>,
    highlightId: Int,
    scale: Float,
    onClick: (MonsterItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    fun d(v: Float) = (v * scale).dp
    fun spx(v: Float) = (v * scale).sp
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(d(8f)),
        verticalArrangement = Arrangement.spacedBy(d(8f)),
    ) {
        items(items, key = { it.id }) { m ->
            val path = if (m.owned) MonsterCatalog.colorPath(m.assetKey) else MonsterCatalog.silhouettePath(m.assetKey)
            val bmp = rememberAssetBitmap(path)
            val highlight = m.id == highlightId
            Column(
                Modifier.clip(RoundedCornerShape(d(12f)))
                    .background(cn.com.qlutch.app.ui.qlutchSurface(CardBg))
                    .then(if (highlight) Modifier.border(d(2f), Mint, RoundedCornerShape(d(12f))) else Modifier)
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = { onClick(m) })
                    .padding(d(6f)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (bmp != null) Image(bmp, null, Modifier.size(d(56f)), contentScale = ContentScale.Fit)
                Spacer(Modifier.height(d(4f)))
                Text(
                    if (m.owned) m.nameZh else "#" + m.id.toString().padStart(2, '0'),
                    color = if (m.owned) cn.com.qlutch.app.ui.qlutchInk(Ink) else Color(0xFFC9D5E1),
                    fontSize = spx(10f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
