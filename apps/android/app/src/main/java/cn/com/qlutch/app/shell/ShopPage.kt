package cn.com.qlutch.app.shell

import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import cn.com.qlutch.app.ui.ActionButton
import cn.com.qlutch.app.ui.ActionButtonType
import cn.com.qlutch.app.ui.PublicScrim
import cn.com.qlutch.app.ui.SearchCapsule
import cn.com.qlutch.app.ui.TopToastCenter
import cn.com.qlutch.app.ui.TopToastKind
import cn.com.qlutch.app.ui.designDp
import cn.com.qlutch.app.ui.publicContentScale
import dev.qlutch.contract.CatalogPack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ShopBg = Color(0xFFF2F5F7)
private val ShopInk = Color(0xFF1C2146)
private val ShopMuted = Color(0xFF6B7388)
private val ShopLine = Color(0xFFE7EBF2)
private val ShopNavy = Color(0xFF12162A)
private val ShopRed = Color(0xFFF04438)
private val ShopGreen = Color(0xFF22C55E)

private enum class ShopScreen { Home, Chest, Decks }

@Composable
private fun ShopImage(name: String, modifier: Modifier) {
    val context = LocalContext.current
    val bitmap = remember(name) {
        runCatching { context.assets.open("shop/$name.png").use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull()
    }
    if (bitmap != null) Image(bitmap, contentDescription = null, modifier = modifier, contentScale = ContentScale.Fit)
    else Box(modifier)
}

internal object ShopSound {
    private var pool: SoundPool? = null
    private val ids = mutableMapOf<String, Int>()

    fun play(context: android.content.Context, name: String) {
        val created = pool ?: SoundPool.Builder().setMaxStreams(4).setAudioAttributes(
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
        ).build().also { pool = it }
        val id = ids[name] ?: runCatching {
            context.assets.openFd("shop/audio/$name.wav").use { created.load(it, 1) }
        }.getOrNull()?.also { ids[name] = it } ?: return
        created.play(id, 1f, 1f, 1, 0, 1f)
    }
}

/** 从商城打开的知识包分享：人物行「分享」真正提交。其他入口保持本地「已分享」。 */
internal object ShopShareSubmit {
    var packIds: List<String> = emptyList()

    fun arm(ids: List<String>) { packIds = ids }
    fun clear() { packIds = emptyList() }
    val armed: Boolean get() = packIds.isNotEmpty()
}

@Composable
internal fun ShopFlow(
    accessToken: String,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLive: () -> Unit,
    onAuthExpired: (String) -> Unit,
) {
    var screen by remember { mutableStateOf(ShopScreen.Home) }
    var snapshot by remember { mutableStateOf<ShopSnapshot?>(null) }
    var loadFailed by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var prize by remember { mutableStateOf<ShopPrize?>(null) }
    var sheetSku by remember { mutableStateOf<ShopSku?>(null) }
    var buying by remember { mutableStateOf(false) }
    var darkUnlocked by remember { mutableStateOf(false) }
    var learnOpen by remember { mutableStateOf(false) }
    var learnMode by remember { mutableStateOf(LearnMode.Memory) }
    var learnExpanded by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var away by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    suspend fun fetch() {
        val res = withContext(Dispatchers.IO) { ShopRemote.load(accessToken) }
        if (res.authExpired) {
            onAuthExpired("登录已失效")
            return
        }
        if (res.ok && res.snapshot != null) {
            snapshot = res.snapshot
            loadFailed = false
            DarkModeCenter.apply(res.snapshot)
        } else {
            loadFailed = true
        }
    }

    LaunchedEffect(accessToken, reload) { fetch() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refreshTick += 1 }
    LaunchedEffect(refreshTick) { if (refreshTick > 1 && screen == ShopScreen.Home) fetch() }
    val overlayOpen = ShareFlowCenter.inviteOpen || ShareFlowCenter.findOpen || ShareFlowCenter.packShare != null
    LaunchedEffect(overlayOpen) {
        if (overlayOpen) away = true
        else if (away) {
            away = false
            if (screen == ShopScreen.Home) fetch()
        }
    }

    fun applyResult(res: ShopResult): Boolean {
        if (res.authExpired) {
            onAuthExpired("登录已失效")
            return false
        }
        if (res.ok && res.snapshot != null) {
            snapshot = res.snapshot
            DarkModeCenter.apply(res.snapshot)
            return true
        }
        return false
    }

    BackHandler {
        when {
            learnOpen -> learnOpen = false
            sheetSku != null && !buying -> sheetSku = null
            darkUnlocked -> darkUnlocked = false
            screen != ShopScreen.Home -> {
                screen = ShopScreen.Home
                reload += 1
            }
            else -> onBack()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(ShopBg).statusBarsPadding()) {
        val scale = publicContentScale(maxWidth.value)
        val d = { px: Float -> designDp(px, scale) }
        when (screen) {
            ShopScreen.Home -> ShopHome(
                snapshot = snapshot,
                loadFailed = loadFailed,
                scale = scale,
                onBack = onBack,
                onSku = { sku -> if (snapshot != null) sheetSku = sku },
                onChestOpen = {
                    scope.launch {
                        val res = withContext(Dispatchers.IO) { ShopRemote.openChest(accessToken, ShopRemote.freshKey()) }
                        if (applyResult(res)) {
                            prize = res.snapshot?.prize
                            screen = ShopScreen.Chest
                        }
                    }
                },
                onChestBought = { ok ->
                    if (!ok) TopToastCenter.show("购买失败，请重试", TopToastKind.Error)
                },
                buyChest = {
                    val res = withContext(Dispatchers.IO) { ShopRemote.buyChest(accessToken, ShopRemote.freshKey()) }
                    val ok = applyResult(res)
                    if (!ok && res.authExpired.not()) TopToastCenter.show("购买失败，请重试", TopToastKind.Error)
                    ok
                },
                buyDark = {
                    val res = withContext(Dispatchers.IO) { ShopRemote.buyDarkMode(accessToken, ShopRemote.freshKey()) }
                    val ok = applyResult(res)
                    if (ok) darkUnlocked = true
                    else if (!res.authExpired) TopToastCenter.show("购买失败，请重试", TopToastKind.Error)
                    ok
                },
                onQuest = { quest ->
                    when {
                        quest.status == "claimable" -> scope.launch {
                            val res = withContext(Dispatchers.IO) { ShopRemote.claim(accessToken, quest.questId) }
                            applyResult(res)
                        }
                        quest.action == "live" -> onOpenLive()
                        quest.action == "find_friends" -> ShareFlowCenter.openFind()
                        quest.action == "share_deck" -> screen = ShopScreen.Decks
                        quest.action == "start_quiz" || quest.action == "study_today" -> learnOpen = true
                    }
                },
                onClaimAll = {
                    val count = snapshot?.let { ShopRules.claimableCount(it.quests) } ?: 0
                    if (count > 0) scope.launch {
                        val res = withContext(Dispatchers.IO) { ShopRemote.claimAll(accessToken) }
                        applyResult(res)
                    }
                },
                onInvite = { ShareFlowCenter.openInvite() },
            )
            ShopScreen.Chest -> ChestOpenPage(
                prize = prize,
                scale = scale,
                onContinue = {
                    screen = ShopScreen.Home
                    reload += 1
                },
                play = { ShopSound.play(context, it) },
            )
            ShopScreen.Decks -> SelectDecksPage(
                accessToken = accessToken,
                scale = scale,
                onClose = {
                    screen = ShopScreen.Home
                    reload += 1
                },
                onAuthExpired = onAuthExpired,
            )
        }

        sheetSku?.let { sku ->
            val snap = snapshot
            if (snap != null) {
                PurchaseSheet(
                    sku = sku,
                    coins = snap.coins,
                    scale = scale,
                    buying = buying,
                    onDismiss = { if (!buying) sheetSku = null },
                    onBuy = {
                        if (buying) return@PurchaseSheet
                        buying = true
                        scope.launch {
                            val res = withContext(Dispatchers.IO) { ShopRemote.purchase(accessToken, sku.skuId, ShopRemote.freshKey()) }
                            buying = false
                            if (applyResult(res)) sheetSku = null
                            else if (!res.authExpired) TopToastCenter.show("购买失败，请重试", TopToastKind.Error)
                        }
                    },
                )
            }
        }

        if (darkUnlocked) {
            DarkUnlockedSheet(scale = scale, onClose = { darkUnlocked = false }, onSettings = {
                darkUnlocked = false
                onOpenSettings()
            })
        }

        if (learnOpen) {
            LearnModeSheet(
                mode = learnMode,
                expanded = learnExpanded,
                onMode = { learnMode = it },
                onExpand = { learnExpanded = true },
                onStart = { learnOpen = false },
                onLiveRow = {
                    learnOpen = false
                    onOpenLive()
                },
                onParked = { cn.com.qlutch.app.ui.showCapsule(ShellCopy.pendingDev) },
                onDismiss = {
                    learnOpen = false
                    reload += 1
                },
            )
        }
    }
}

@Composable
private fun ShopHome(
    snapshot: ShopSnapshot?,
    loadFailed: Boolean,
    scale: Float,
    onBack: () -> Unit,
    onSku: (ShopSku) -> Unit,
    onChestOpen: () -> Unit,
    onChestBought: (Boolean) -> Unit,
    buyChest: suspend () -> Boolean,
    buyDark: suspend () -> Boolean,
    onQuest: (ShopQuest) -> Unit,
    onClaimAll: () -> Unit,
    onInvite: () -> Unit,
) {
    val d = { px: Float -> designDp(px, scale) }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().height(d(68f)).padding(start = d(16f), end = d(16f), top = d(16f))) {
            Box(
                Modifier.size(d(40f)).clip(CircleShape).background(Color.White).border(d(1f), Color(0xFFE4E8F0), CircleShape).then(rememberQuietClick(onBack)).align(Alignment.CenterStart),
                contentAlignment = Alignment.Center,
            ) {
                Text("‹", color = ShopInk, fontSize = (22f * scale).sp, fontWeight = FontWeight.Bold)
            }
            Text("商城", color = ShopInk, fontSize = (17f * scale).sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Center))
            if (snapshot != null) {
                Row(
                    Modifier.align(Alignment.CenterEnd).height(d(36f)).clip(RoundedCornerShape(d(18f))).background(Color.White).border(d(1f), Color(0xFFE4E8F0), RoundedCornerShape(d(18f))).padding(start = d(6f), end = d(12f)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(6f)),
                ) {
                    ShopImage("shop_coin", Modifier.size(d(24f)))
                    Text(ShopRules.formatCoins(snapshot.coins), color = ShopInk, fontSize = (16f * scale).sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (snapshot == null) {
            // 加载失败不展示伪造的余额、任务、宝箱和商品，也不编造失败文案。
            Spacer(Modifier.weight(1f))
            return
        }
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(bottom = d(28f))) {
            val quests = ShopRules.visibleQuests(snapshot.quests)
            val claimable = ShopRules.claimableCount(snapshot.quests)
            Row(Modifier.fillMaxWidth().padding(start = d(16f), end = d(16f), top = d(20f), bottom = d(10f)), verticalAlignment = Alignment.CenterVertically) {
                Text("每日任务", color = ShopInk, fontSize = (22f * scale).sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                Row(
                    Modifier.height(d(36f)).clip(RoundedCornerShape(d(18f))).background(Color.White).border(d(1f), Color(0xFFE6EAF1), RoundedCornerShape(d(18f))).then(rememberQuietClick(onClaimAll)).padding(horizontal = d(14f)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(8f)),
                ) {
                    Text("全部领取", color = ShopInk, fontSize = (15f * scale).sp, fontWeight = FontWeight.Bold)
                    if (claimable > 0) Badge(claimable, scale)
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = d(16f)).height(d(202f)), horizontalArrangement = Arrangement.spacedBy(d(12f))) {
                quests.forEach { quest -> QuestCard(quest, scale, onQuest) }
            }

            SectionTitle("神秘宝箱", scale)
            Column(
                Modifier.padding(horizontal = d(16f)).fillMaxWidth().clip(RoundedCornerShape(d(24f))).background(Color.White).border(d(1f), ShopLine, RoundedCornerShape(d(24f))).padding(d(16f)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.fillMaxWidth().height(d(150f)), contentAlignment = Alignment.Center) {
                    ShopImage("shop_chest", Modifier.size(d(140f), d(138f)))
                    Box(
                        Modifier.align(Alignment.BottomCenter).offset(x = d(36f), y = d(-6f)).height(d(28f)).clip(RoundedCornerShape(d(14f))).background(Color.White).border(d(1f), Color(0xFFE4E8F0), RoundedCornerShape(d(14f))).padding(horizontal = d(8f)),
                        contentAlignment = Alignment.Center,
                    ) { Text(snapshot.chestCount.toString(), color = ShopInk, fontSize = (14f * scale).sp, fontWeight = FontWeight.Black) }
                }
                Text("神秘宝箱", color = ShopInk, fontSize = (18f * scale).sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(d(12f)))
                if (ShopRules.chestButtonOpens(snapshot.chestCount)) {
                    Box(
                        Modifier.fillMaxWidth().height(d(52f)).clip(RoundedCornerShape(d(26f))).background(ShopNavy).then(rememberQuietClick(onChestOpen)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("打开", color = Color.White, fontSize = (17f * scale).sp, fontWeight = FontWeight.Bold)
                        Box(Modifier.align(Alignment.CenterEnd).padding(end = d(16f))) { Badge(snapshot.chestCount, scale) }
                    }
                } else {
                    HoldButton(
                        scale = scale,
                        idle = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(6f))) {
                                ShopImage("shop_coin", Modifier.size(d(22f)))
                                Text(ShopRules.formatCoins(snapshot.chestPrice), color = ShopInk, fontSize = (16f * scale).sp, fontWeight = FontWeight.Black)
                            }
                        },
                        holdingLabel = null,
                        idleBackground = Color(0xFFF1F3F8),
                        onComplete = { buyChest() },
                        onBought = onChestBought,
                    )
                }
            }

            val groups = listOf("hint", "blue_heart", "freeze", "repair", "eggs", "essence_common", "essence_rare", "essence_legendary", "monster_slot")
            groups.forEach { group ->
                val skus = if (group == "eggs") snapshot.skus.filter { (it.product == "egg_common" || it.product == "egg_rare") && it.listed }
                else ShopRules.listedSkus(snapshot.skus, group)
                if (skus.isEmpty()) return@forEach
                SectionTitle(if (group == "eggs") "蛋" else ShopRules.productTitle(group), scale)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = d(16f)), horizontalArrangement = Arrangement.spacedBy(d(12f))) {
                    skus.forEach { sku -> SkuCard(sku, scale) { onSku(sku) } }
                }
            }
            snapshot.skus.firstOrNull { it.skuId == "essence_legendary_75" }?.let { hidden ->
                // ×75 不在首页画板上，只在金币不足弹层出现；不单独画卡。
            }

            SectionTitle("功能", scale)
            DarkModeCard(snapshot, scale, buyDark)

            Spacer(Modifier.height(d(12f)))
            Box(Modifier.padding(horizontal = d(16f)).fillMaxWidth().height(d(193f)).clip(RoundedCornerShape(d(24f))).background(Brush.linearGradient(listOf(Color(0xFF2C1768), Color(0xFF5B21B6), Color(0xFF7C3AED))))) {
                ShopImage("shop_invite_coin", Modifier.offset(x = d(-18f), y = d(18f)).size(d(120f)))
                ShopImage("shop_invite_coin", Modifier.align(Alignment.TopEnd).offset(x = d(10f), y = d(8f)).size(d(140f)))
                Column(Modifier.fillMaxWidth().padding(top = d(18f)), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("免费赚 1,000", color = Color.White, fontSize = (15f * scale).sp, fontWeight = FontWeight.Bold)
                    Text("金币", color = Color.White, fontSize = (36f * scale).sp, fontWeight = FontWeight.Black)
                    Text("每邀请一位好友！", color = Color.White, fontSize = (14f * scale).sp)
                }
                Box(
                    Modifier.align(Alignment.BottomCenter).padding(bottom = d(16f)).fillMaxWidth().padding(horizontal = d(16f)).height(d(52f)).clip(RoundedCornerShape(d(26f))).background(Color.White).then(rememberQuietClick(onInvite)),
                    contentAlignment = Alignment.Center,
                ) { Text("邀请好友", color = ShopInk, fontSize = (17f * scale).sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun Badge(count: Int, scale: Float) {
    val d = { px: Float -> designDp(px, scale) }
    Box(Modifier.size(d(20f)).clip(CircleShape).background(ShopRed), contentAlignment = Alignment.Center) {
        Text(count.toString(), color = Color.White, fontSize = (12f * scale).sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SectionTitle(title: String, scale: Float) {
    val d = { px: Float -> designDp(px, scale) }
    Text(title, color = ShopInk, fontSize = (22f * scale).sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(start = d(16f), top = d(20f), bottom = d(10f)))
}

@Composable
private fun QuestCard(quest: ShopQuest, scale: Float, onQuest: (ShopQuest) -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    val claimable = quest.status == "claimable"
    Column(Modifier.width(d(326f)).clip(RoundedCornerShape(d(24f))).background(Color.White).border(d(1f), ShopLine, RoundedCornerShape(d(24f))).padding(d(16f))) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(12f))) {
            Box(Modifier.size(d(68f), d(72f))) {
                ShopImage("shop_quest_coin", Modifier.size(d(68f)))
                Box(Modifier.offset(x = d(17f), y = d(54f)).clip(RoundedCornerShape(d(10f))).background(Color.White).border(d(1f), Color(0xFFE4E8F0), RoundedCornerShape(d(10f))).padding(horizontal = d(6f))) {
                    Text(quest.rewardCoins.toString(), color = ShopInk, fontSize = (12f * scale).sp, fontWeight = FontWeight.Bold)
                }
            }
            Column {
                Text(quest.title, color = ShopInk, fontSize = (17f * scale).sp, fontWeight = FontWeight.Black)
                Text("获得 " + quest.rewardCoins + " 金币！", color = ShopMuted, fontSize = (14f * scale).sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = d(4f)))
            }
        }
        val ratio = if (quest.target <= 0) 0f else (quest.progress.toFloat() / quest.target).coerceIn(0f, 1f)
        Row(Modifier.fillMaxWidth().padding(top = d(12f)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(10f))) {
            Box(Modifier.size(d(12f)).clip(CircleShape).background(ShopGreen))
            Box(Modifier.weight(1f).height(d(10f)).clip(RoundedCornerShape(d(6f))).background(Color(0xFFE7F6EC))) {
                Box(Modifier.fillMaxWidth(ratio).height(d(10f)).clip(RoundedCornerShape(d(6f))).background(ShopGreen))
            }
            Text(quest.progress.toString() + "/" + quest.target, color = Color(0xFF1FA35A), fontSize = (14f * scale).sp, fontWeight = FontWeight.Bold)
        }
        val label = ShopRules.questButton(quest)
        if (label.isNotEmpty()) Box(
            Modifier.padding(top = d(12f)).fillMaxWidth().height(d(52f)).clip(RoundedCornerShape(d(26f)))
                .background(if (claimable) ShopNavy else Color.White)
                .then(if (claimable) Modifier else Modifier.border(d(1f), Color(0xFFE1E6F0), RoundedCornerShape(d(26f))))
                .then(rememberQuietClick { onQuest(quest) }),
            contentAlignment = Alignment.Center,
        ) {
            Text(label, color = if (claimable) Color.White else ShopInk, fontSize = (17f * scale).sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SkuCard(sku: ShopSku, scale: Float, onClick: () -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    Column(
        Modifier.width(d(173f)).clip(RoundedCornerShape(d(22f))).background(Color.White).border(d(1f), ShopLine, RoundedCornerShape(d(22f))).then(rememberQuietClick(onClick)).padding(d(12f)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(d(96f)), contentAlignment = Alignment.Center) {
            ShopImage(ShopRules.productImage(sku.product), Modifier.size(d(78f)))
            Box(Modifier.align(Alignment.BottomEnd).height(d(28f)).clip(RoundedCornerShape(d(14f))).background(Color.White).border(d(1f), Color(0xFFE4E8F0), RoundedCornerShape(d(14f))).padding(horizontal = d(7f)), contentAlignment = Alignment.Center) {
                Text("×" + sku.quantity, color = Color(0xFF3A4258), fontSize = (13f * scale).sp, fontWeight = FontWeight.Black)
            }
        }
        val egg = ShopRules.eggLabel(sku.product)
        if (egg.isNotEmpty()) Text(egg, color = ShopInk, fontSize = (14f * scale).sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = d(4f)))
        if (sku.product == "monster_slot") Text("怪兽栏位", color = ShopInk, fontSize = (14f * scale).sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = d(4f)))
        Row(
            Modifier.padding(top = d(10f)).fillMaxWidth().height(d(40f)).clip(RoundedCornerShape(d(20f))).background(Color.White).border(d(1f), Color(0xFFE4E8F0), RoundedCornerShape(d(20f))),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            ShopImage("shop_coin", Modifier.size(d(22f)))
            Spacer(Modifier.width(d(6f)))
            Text(sku.price?.let { ShopRules.formatCoins(it) } ?: "", color = ShopInk, fontSize = (16f * scale).sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun HoldButton(
    scale: Float,
    idle: @Composable () -> Unit,
    holdingLabel: String?,
    idleBackground: Color,
    onComplete: suspend () -> Boolean,
    onBought: (Boolean) -> Unit,
    dark: Boolean = false,
    purchased: Boolean = false,
    price: Int = 0,
) {
    val d = { px: Float -> designDp(px, scale) }
    var progress by remember { mutableFloatStateOf(0f) }
    var holding by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(holding) {
        if (!holding) return@LaunchedEffect
        val start = System.currentTimeMillis()
        while (holding && progress < 1f) {
            progress = ((System.currentTimeMillis() - start).toFloat() / ShopRules.HOLD_MS).coerceIn(0f, 1f)
            delay(16)
        }
        if (holding && progress >= 1f) {
            holding = false
            busy = true
            val ok = onComplete()
            busy = false
            progress = 0f
            onBought(ok)
        }
    }
    Box(
        Modifier.fillMaxWidth().height(d(52f)).clip(RoundedCornerShape(d(26f))).background(if (dark && !purchased && !holding && !busy) Color.White else idleBackground)
            .pointerInput(purchased, busy) {
                if (purchased) return@pointerInput
                detectTapGestures(onPress = {
                    if (busy) return@detectTapGestures
                    holding = true
                    val released = tryAwaitRelease()
                    if (progress < 1f) {
                        holding = false
                        progress = 0f
                    }
                    released
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        if ((holding || busy) && progress > 0f) {
            Box(Modifier.align(Alignment.CenterStart).fillMaxWidth(if (busy) 1f else progress).height(d(52f)).background(ShopNavy))
        }
        when {
            purchased -> Text("已购买", color = ShopInk, fontSize = (17f * scale).sp, fontWeight = FontWeight.Bold)
            busy -> Text("购买中...", color = Color.White, fontSize = (17f * scale).sp, fontWeight = FontWeight.Bold)
            holding && holdingLabel != null -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(8f))) {
                ShopImage("shop_coin", Modifier.size(d(22f)))
                Text(holdingLabel, color = Color.White, fontSize = (17f * scale).sp, fontWeight = FontWeight.Bold)
            }
            else -> idle()
        }
    }
}

@Composable
private fun DarkModeCard(snapshot: ShopSnapshot, scale: Float, buyDark: suspend () -> Boolean) {
    val d = { px: Float -> designDp(px, scale) }
    Box(
        Modifier.padding(horizontal = d(16f)).fillMaxWidth().clip(RoundedCornerShape(d(24f)))
            .background(Brush.linearGradient(listOf(Color(0xFF8B3DFF), Color(0xFF5B21B6), Color(0xFF24126E))))
            .padding(start = d(18f), end = d(18f), top = d(20f), bottom = d(16f)),
    ) {
        Column {
            Text("深色模式", color = Color.White, fontSize = (32f * scale).sp, fontWeight = FontWeight.Black)
            Text("解锁深色模式，陪伴你的深夜学习", color = Color.White, fontSize = (14f * scale).sp, modifier = Modifier.padding(top = d(8f)))
            Spacer(Modifier.height(d(16f)))
            HoldButton(
                scale = scale,
                idle = {
                    if (snapshot.darkModePurchased) Text("已购买", color = ShopInk, fontSize = (17f * scale).sp, fontWeight = FontWeight.Bold)
                    else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(8f))) {
                        ShopImage("shop_coin", Modifier.size(d(22f)))
                        Text(snapshot.darkModePrice.toString() + " · 购买", color = ShopInk, fontSize = (17f * scale).sp, fontWeight = FontWeight.Bold)
                    }
                },
                holdingLabel = "长按购买...",
                idleBackground = Color.White,
                onComplete = { if (snapshot.darkModePurchased) false else buyDark() },
                onBought = {},
                dark = true,
                purchased = snapshot.darkModePurchased,
                price = snapshot.darkModePrice,
            )
        }
        ShopImage("shop_dark", Modifier.align(Alignment.TopEnd).size(d(96f), d(110f)))
    }
}

@Composable
private fun PurchaseSheet(
    sku: ShopSku,
    coins: Int,
    scale: Float,
    buying: Boolean,
    onDismiss: () -> Unit,
    onBuy: () -> Unit,
) {
    val d = { px: Float -> designDp(px, scale) }
    val notEnough = ShopRules.showsNotEnough(coins, sku)
    Box(Modifier.fillMaxSize()) {
        PublicScrim(onDismiss = { if (!buying) onDismiss() }, dismissEnabled = !buying)
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().clip(RoundedCornerShape(topStart = d(28f), topEnd = d(28f))).background(Color.White).padding(start = d(20f), end = d(20f), top = d(16f), bottom = d(28f)),
        ) {
            Box(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.align(Alignment.CenterEnd).height(d(36f)).clip(RoundedCornerShape(d(18f))).background(Color.White).border(d(1f), Color(0xFFE4E8F0), RoundedCornerShape(d(18f))).padding(start = d(6f), end = d(12f)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(6f)),
                ) {
                    ShopImage("shop_coin", Modifier.size(d(24f)))
                    Text(ShopRules.formatCoins(coins), color = ShopInk, fontSize = (16f * scale).sp, fontWeight = FontWeight.Bold)
                }
            }
            Box(Modifier.fillMaxWidth().height(d(204f)).padding(top = d(36f)), contentAlignment = Alignment.Center) {
                ShopImage(ShopRules.productImage(sku.product), Modifier.size(d(140f)))
                Box(
                    Modifier.align(Alignment.BottomEnd).padding(end = d(108f), bottom = d(10f)).height(d(28f)).clip(RoundedCornerShape(d(14f))).background(Color.White).border(d(1f), Color(0xFFE4E8F0), RoundedCornerShape(d(14f))).padding(horizontal = d(7f)),
                    contentAlignment = Alignment.Center,
                ) { Text("×" + sku.quantity, color = Color(0xFF3A4258), fontSize = (13f * scale).sp, fontWeight = FontWeight.Black) }
            }
            Text(ShopRules.productBlurb(sku.product), color = ShopInk, fontSize = (22f * scale).sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = d(10f), start = d(4f), end = d(4f)))
            if (sku.product == "egg_common" || sku.product == "egg_rare") {
                Text("每枚蛋获得 12 只普通怪兽中任意一只的概率相同", color = ShopMuted, fontSize = (14f * scale).sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = d(6f)))
            }
            Spacer(Modifier.height(d(18f)))
            if (notEnough) {
                Box(Modifier.fillMaxWidth().height(d(52f)).clip(RoundedCornerShape(d(26f))).background(Color(0xFFE7EBF2)), contentAlignment = Alignment.Center) {
                    Text("金币不足", color = Color(0xFF8B93A7), fontSize = (17f * scale).sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Box(
                    Modifier.fillMaxWidth().height(d(52f)).clip(RoundedCornerShape(d(26f))).background(if (buying) Color(0xFF3A4158) else ShopNavy).then(if (buying) Modifier else rememberQuietClick(onBuy)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (buying) {
                        cn.com.qlutch.app.ui.ActionButton(ActionButtonType.Primary, "花费", onBuy, loading = true, scale = scale, widthPx = 350f)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(8f))) {
                            Text("花费", color = Color.White, fontSize = (17f * scale).sp, fontWeight = FontWeight.Bold)
                            ShopImage("shop_coin", Modifier.size(d(22f)))
                            Text(sku.price?.let { ShopRules.formatCoins(it) } ?: "", color = Color.White, fontSize = (17f * scale).sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Text("不用了", color = Color(0xFF3D4568), fontSize = (16f * scale).sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = d(16f)).then(if (buying) Modifier else rememberQuietClick(onDismiss)))
        }
    }
}

@Composable
private fun DarkUnlockedSheet(scale: Float, onClose: () -> Unit, onSettings: () -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    Box(Modifier.fillMaxSize()) {
        PublicScrim(onDismiss = onClose)
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().clip(RoundedCornerShape(topStart = d(28f), topEnd = d(28f)))
                .background(Brush.verticalGradient(listOf(Color(0xFF7C3AED), Color(0xFF5B21B6), Color(0xFF3B0764))))
                .padding(start = d(20f), end = d(20f), top = d(16f), bottom = d(28f)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth()) {
                Text("×", color = Color.White, fontSize = (20f * scale).sp, modifier = Modifier.align(Alignment.CenterEnd).then(rememberQuietClick(onClose)))
            }
            ShopImage("shop_dark", Modifier.padding(top = d(20f)).size(d(128f), d(148f)))
            Text("深色模式", color = Color.White, fontSize = (34f * scale).sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = d(10f)))
            Text("已解锁", color = Color.White, fontSize = (34f * scale).sp, fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic)
            Text("可在设置中找到开关", color = Color.White, fontSize = (15f * scale).sp, modifier = Modifier.padding(top = d(18f)))
            Box(
                Modifier.padding(top = d(28f)).fillMaxWidth().height(d(52f)).clip(RoundedCornerShape(d(26f))).background(ShopNavy).then(rememberQuietClick(onSettings)),
                contentAlignment = Alignment.Center,
            ) { Text("前往设置", color = Color.White, fontSize = (17f * scale).sp, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun ChestOpenPage(prize: ShopPrize?, scale: Float, onContinue: () -> Unit, play: (String) -> Unit) {
    val d = { px: Float -> designDp(px, scale) }
    var step by remember { mutableIntStateOf(0) }
    BackHandler(onBack = onContinue)
    Box(Modifier.fillMaxSize().background(ShopBg).then(rememberQuietClick {
        if (step < 3) {
            step = ShopRules.nextChestStep(step)
            when (step) {
                1 -> play(ShopRules.chestSound(1))
                2 -> {
                    play(ShopRules.chestSound(2))
                    play("chest_flash")
                }
                3 -> {
                    play(ShopRules.chestSound(3))
                    play("chest_land")
                    play("chest_open")
                    if (prize?.kind == "coins") play("chest_coins")
                }
            }
        }
    })) {
        Column(Modifier.fillMaxWidth().padding(top = d(78f)), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("你获得了", color = ShopInk, fontSize = (22f * scale).sp, fontWeight = FontWeight.Black)
            Text("神秘宝箱", color = ShopInk, fontSize = (40f * scale).sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = d(6f)))
            if (step < 3) {
                Text(if (step >= 2) "稀有" else "普通", color = Color(0xFF6A7483), fontSize = (18f * scale).sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = d(10f)))
            }
            Box(Modifier.fillMaxWidth().height(d(280f)).padding(top = d(40f)), contentAlignment = Alignment.Center) {
                when {
                    step >= 3 -> {
                        ShopImage("shop_chest_lid", Modifier.offset(y = d(-40f)).size(d(244f), d(170f)))
                        ShopImage("shop_chest_body", Modifier.offset(y = d(40f)).size(d(210f), d(167f)))
                    }
                    step >= 2 -> ShopImage("shop_chest_rare", Modifier.size(d(238f), d(220f)))
                    else -> ShopImage("shop_chest", Modifier.size(d(223f), d(220f)))
                }
                if (step < 3) ShopImage("shop_spark", Modifier.align(Alignment.TopEnd).padding(end = d(48f)).size(d(28f)))
            }
            if (step < 3) {
                Row(horizontalArrangement = Arrangement.spacedBy(d(22f)), modifier = Modifier.padding(top = d(8f))) {
                    val marks = if (step >= 2) 2 else 3
                    repeat(marks) { Text("⌃", color = Color(0xFF6A7483), fontSize = (18f * scale).sp) }
                }
                Text(if (step >= 2) "继续点击！" else "点击打开宝箱", color = Color(0xFF6A7483), fontSize = (16f * scale).sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = d(12f)))
            } else {
                Row(Modifier.padding(top = d(8f)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(8f))) {
                    if (prize == null || prize.kind == "coins") ShopImage("shop_coin", Modifier.size(d(22f)))
                    else ShopImage(ShopRules.productImage(prize.item), Modifier.size(d(28f)))
                    Text(ShopRules.prizeText(prize), color = ShopInk, fontSize = (28f * scale).sp, fontWeight = FontWeight.Black)
                }
            }
        }
        if (step >= 3) {
            Box(
                Modifier.align(Alignment.BottomCenter).padding(start = d(16f), end = d(16f), bottom = d(28f)).fillMaxWidth().height(d(52f)).clip(RoundedCornerShape(d(26f))).background(ShopNavy).then(rememberQuietClick(onContinue)),
                contentAlignment = Alignment.Center,
            ) { Text("继续", color = Color.White, fontSize = (17f * scale).sp, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun SelectDecksPage(
    accessToken: String,
    scale: Float,
    onClose: () -> Unit,
    onAuthExpired: (String) -> Unit,
) {
    val d = { px: Float -> designDp(px, scale) }
    var packs by remember { mutableStateOf<List<CatalogPack>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }
    LaunchedEffect(accessToken) {
        val loaded = withContext(Dispatchers.IO) { ShellRemote().mine(accessToken) }
        if (loaded.ok && loaded.value != null) {
            packs = loaded.value
            failed = false
        } else {
            failed = true
            packs = null
        }
    }
    val shareWasOpen = remember { mutableStateOf(false) }
    LaunchedEffect(ShareFlowCenter.packShare) {
        if (ShareFlowCenter.packShare != null) shareWasOpen.value = true
        else if (shareWasOpen.value) {
            shareWasOpen.value = false
            ShopShareSubmit.clear()
        }
    }
    Column(Modifier.fillMaxSize().background(ShopBg)) {
        Box(Modifier.fillMaxWidth().height(d(68f)).padding(top = d(8f))) {
            Text("选择卡组", color = ShopInk, fontSize = (18f * scale).sp, fontWeight = FontWeight.Black, modifier = Modifier.align(Alignment.Center))
            Box(
                Modifier.align(Alignment.CenterEnd).padding(end = d(16f)).size(d(40f)).clip(CircleShape).background(Color.White).border(d(1f), Color(0xFFE4E8F0), CircleShape).then(rememberQuietClick(onClose)),
                contentAlignment = Alignment.Center,
            ) { Text("×", color = ShopInk, fontSize = (18f * scale).sp, fontWeight = FontWeight.Bold) }
        }
        Box(Modifier.padding(start = d(16f), end = d(16f), top = d(8f))) {
            SearchCapsule(
                text = query,
                placeholder = "搜索我的卡组",
                onChange = { query = it },
                onClear = { query = "" },
                showClear = query.isNotEmpty(),
                scale = scale,
                fillWidth = true,
            )
        }
        Text("我的卡组", color = ShopInk, fontSize = (22f * scale).sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(start = d(16f), top = d(22f), bottom = d(12f)))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = d(16f))) {
            val rows = packs.orEmpty().filter { ShopRules.matchesQuery(it.title, query) }
            rows.forEachIndexed { index, pack ->
                val on = selected.contains(pack.pack_id)
                val stripe = parsePackColor(pack.color)
                Box(
                    Modifier.padding(bottom = d(12f)).fillMaxWidth().height(d(76f)).clip(RoundedCornerShape(d(20f))).background(Color.White).border(d(1f), Color(0xFFE6EAF1), RoundedCornerShape(d(20f))).then(rememberQuietClick {
                        if (on) selected.remove(pack.pack_id) else selected.add(pack.pack_id)
                    }),
                ) {
                    Box(Modifier.align(Alignment.CenterStart).width(d(8f)).height(d(74f)).background(stripe))
                    Column(Modifier.align(Alignment.CenterStart).padding(start = d(22f), end = d(52f))) {
                        Text(pack.title, color = ShopInk, fontSize = (16f * scale).sp, fontWeight = FontWeight.Black)
                        if (pack.card_count > 0) {
                            Text(pack.card_count.toString() + " 张", color = Color(0xFF6A7483), fontSize = (13f * scale).sp, modifier = Modifier.padding(top = d(4f)))
                        }
                    }
                    Box(
                        Modifier.align(Alignment.CenterEnd).padding(end = d(16f)).size(d(24f)).clip(RoundedCornerShape(d(7f))).background(if (on) ShopNavy else Color.White).border(d(1f), if (on) ShopNavy else Color(0xFFC9D0DE), RoundedCornerShape(d(7f))),
                        contentAlignment = Alignment.Center,
                    ) { if (on) Text("✓", color = Color.White, fontSize = (14f * scale).sp, fontWeight = FontWeight.Bold) }
                }
            }
            if (failed) {
                // 列表失败不展示伪造卡组。
            }
        }
        val enabled = ShopRules.shareEnabled(selected.size) && packs != null
        Box(
            Modifier.padding(start = d(16f), end = d(16f), bottom = d(24f)).fillMaxWidth().height(d(52f)).clip(RoundedCornerShape(d(26f))).background(if (enabled) ShopNavy else Color(0xFFA7ADC8)).then(
                if (!enabled) Modifier else rememberQuietClick {
                    val chosen = selected.mapNotNull { id -> packs?.firstOrNull { it.pack_id == id } }
                    if (chosen.isEmpty() || chosen.size != selected.size) return@rememberQuietClick
                    val ids = chosen.map { it.pack_id }
                    ShopShareSubmit.arm(ids)
                    ShareFlowCenter.openPackShare(
                        SharePackRequest(
                            title = ShopRules.shareTitle(chosen.map { it.title }),
                            sheets = ShopRules.shareSheets(chosen.map { it.card_count.toInt() }),
                            packId = ids.first(),
                            packIds = ids,
                        ),
                    )
                },
            ),
            contentAlignment = Alignment.Center,
        ) { Text("分享卡组", color = Color.White, fontSize = (17f * scale).sp, fontWeight = FontWeight.Bold) }
    }
}

private fun parsePackColor(raw: String): Color {
    val hex = raw.trim().removePrefix("#")
    val value = hex.toLongOrNull(16) ?: return Color(0xFF6C5CE7)
    return if (hex.length == 6) Color(0xFF000000 or value) else Color(value)
}
