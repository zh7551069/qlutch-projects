package cn.com.qlutch.app.shell

import cn.com.qlutch.app.home.MonsterEggPage
import cn.com.qlutch.app.home.MonsterDexFlow
import cn.com.qlutch.app.home.PracticeRemote
import cn.com.qlutch.app.home.PracticeResult
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.home.HomeArt
import cn.com.qlutch.app.home.HomeDockMetrics
import cn.com.qlutch.app.home.HomeRules
import cn.com.qlutch.app.home.SavedStreak
import cn.com.qlutch.app.ui.ChallengeCard
import cn.com.qlutch.app.ui.ChallengeMode
import cn.com.qlutch.app.ui.MomentCard
import cn.com.qlutch.app.ui.MomentCardKind
import cn.com.qlutch.app.ui.MomentReaction
import cn.com.qlutch.app.ui.MomentReactionSheet
import cn.com.qlutch.app.ui.PublicIcon
import cn.com.qlutch.app.ui.PublicIconMark
import cn.com.qlutch.app.ui.PublicRaster
import cn.com.qlutch.app.ui.PublicRasterImage
import cn.com.qlutch.app.ui.ResourceChip
import cn.com.qlutch.app.ui.ResourceChipKind
import cn.com.qlutch.app.ui.publicContentScale
import androidx.compose.ui.platform.LocalContext

@Composable
internal fun LiveHomePage(accessToken: String, bottomInset: Dp, onAuthExpired: (String) -> Unit = {}) {
    // 切 tab 回来页面会被重建：先用进程内缓存同步回填账号金币（不再弹骨架屏），同时在后台照常发请求静态刷新。
    val cachedAccount = remember(accessToken) { ShellCache.accountFor(accessToken) }
    var coins by remember { mutableStateOf(cachedAccount?.coins) }
    var streak by remember { mutableStateOf(0) }
    var showMonsterEgg by remember { mutableStateOf(false) }
    var showMonsterDex by remember { mutableStateOf(false) }
    var eggRemaining by remember { mutableIntStateOf(10) }
    var eggHolding by remember { mutableStateOf(false) }
    var opponent by remember { mutableStateOf(Opponent.Zhou) }
    var span by remember { mutableStateOf(BoardSpan.Week) }
    val momentLiked = remember { mutableStateListOf(false, false, false, false) }
    val momentPicked = remember { mutableStateListOf<PublicRaster?>(null, null, null, null) }
    var reactionSheetFor by remember { mutableIntStateOf(-1) }
    // 仅首次加载（无缓存）时盖骨架屏；拿到结果后撤掉，之后切 tab 回来不再盖。
    var loaded by remember { mutableStateOf(cachedAccount != null) }
    val context = LocalContext.current
    val dock = HomeDockMetrics.footerHeight() + bottomInset
    DisposableEffect(accessToken) {
        val worker = Thread {
            val account = loadShellAccount(accessToken)
            Handler(Looper.getMainLooper()).post {
                val applied = ShellCache.storeAccount(accessToken, account)
                coins = applied.coins
                streak = SavedStreak.read(context, accessToken)
                account.authMessage?.let(onAuthExpired)
                loaded = true
            }
        }
        worker.start()
        onDispose { worker.interrupt() }
    }
    Box(Modifier.fillMaxSize().background(ShellTone.page)) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = dock + 24.dp),
        ) {
            ChipRow(coins, streak, onEgg = {
                Thread {
                    when (val w = PracticeRemote.wallet(accessToken)) {
                        is PracticeResult.Ready<*> -> {
                            val wallet = w.value as PracticeRemote.EconomyWallet
                            val holding = wallet.catchEggState == "holding"
                            val remain = (wallet.catchEggNeed - wallet.catchEggProgress).coerceAtLeast(0)
                            Handler(Looper.getMainLooper()).post {
                                eggHolding = holding
                                eggRemaining = remain
                                showMonsterDex = true
                            }
                        }
                        else -> Handler(Looper.getMainLooper()).post {
                            eggHolding = false
                            eggRemaining = 10
                            showMonsterDex = true
                        }
                    }
                }.start()
            }) { cn.com.qlutch.app.ui.showCapsule(ShellCopy.pending) }
            MainCard(opponent, { opponent = LiveHomeRules.nextOpponent(opponent) }) { cn.com.qlutch.app.ui.showCapsule(ShellCopy.pending) }
            OnlineChallenge { cn.com.qlutch.app.ui.showCapsule(ShellCopy.pending) }
            RecommendBlock { cn.com.qlutch.app.ui.showCapsule(ShellCopy.pending) }
            BoardBlock(span, { span = it }) { ShareFlowCenter.openFind() }
            StudyBlock { cn.com.qlutch.app.ui.showCapsule(ShellCopy.pending) }
            LeagueRow { cn.com.qlutch.app.ui.showCapsule(ShellCopy.pending) }
            FeedBlock(
                liked = momentLiked,
                picked = momentPicked,
                onLike = { momentLiked[it] = !momentLiked[it] },
                onAddReaction = { reactionSheetFor = it },
            )
        }
        // 顶部资源芯片固定在顶部，不随页面滚动（滚动列内保留同款占位保持原布局）；背景为渐变透明（顶部实色→底部透明）。
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(ShellTone.page, ShellTone.page.copy(alpha = 0f))))
                .statusBarsPadding()
                .padding(bottom = 10.dp),
        ) {
            ChipRow(coins, streak, onEgg = {
                Thread {
                    when (val w = PracticeRemote.wallet(accessToken)) {
                        is PracticeResult.Ready<*> -> {
                            val wallet = w.value as PracticeRemote.EconomyWallet
                            val holding = wallet.catchEggState == "holding"
                            val remain = (wallet.catchEggNeed - wallet.catchEggProgress).coerceAtLeast(0)
                            Handler(Looper.getMainLooper()).post {
                                eggHolding = holding
                                eggRemaining = remain
                                showMonsterDex = true
                            }
                        }
                        else -> Handler(Looper.getMainLooper()).post {
                            eggHolding = false
                            eggRemaining = 10
                            showMonsterDex = true
                        }
                    }
                }.start()
            }) { cn.com.qlutch.app.ui.showCapsule(ShellCopy.pending) }
        }
        if (!loaded) {
            LiveHomeSkeleton(bottomInset)
        }
        // 表情弹框挂在页面根部：全局固定底部的浮动弹层，不随滚动内容排布。
        if (showMonsterDex) {
            MonsterDexFlow(
                accessToken = accessToken,
                onClose = { showMonsterDex = false },
                onGoStudy = {
                    showMonsterDex = false
                    // 学习入口：关闭图鉴，回到首页由用户点开始学习；本轮不自动开刷题
                },
            )
        }
        if (showMonsterEgg) {
            MonsterEggPage(
                remainingQuestions = eggRemaining,
                holdingEgg = eggHolding,
                onClose = { showMonsterEgg = false },
                onContinue = { showMonsterEgg = false },
            )
        }
        if (reactionSheetFor >= 0) {
            MomentReactionSheet(
                reactions = LiveHomeRules.reactionOptions,
                onDismiss = { reactionSheetFor = -1 },
                onPick = { asset ->
                    momentPicked[reactionSheetFor] = asset
                    reactionSheetFor = -1
                },
                scale = publicContentScale(LocalConfiguration.current.screenWidthDp.toFloat()),
            )
        }
    }
}

@Composable
private fun ChipRow(coins: Long?, streak: Int, onEgg: () -> Unit, onLive: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, alignment = Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ResourceChip(ResourceChipKind.Egg, LiveHomeRules.eggText(), onClick = onEgg)
        ResourceChip(ResourceChipKind.Coins, LiveHomeRules.coinsText(coins), onClick = { cn.com.qlutch.app.ui.showCapsule(ShellCopy.pendingDev) })
        ResourceChip(
            if (streak > 0) ResourceChipKind.Streak else ResourceChipKind.StreakZero,
            streak.toString(),
            onClick = { cn.com.qlutch.app.ui.showCapsule(ShellCopy.pendingDev) },
        )
        ResourceChip(ResourceChipKind.Live, "Live", onClick = onLive)
    }
}

@Composable
private fun MainCard(opponent: Opponent, onRefresh: () -> Unit, onStart: () -> Unit) {
    Column(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(cn.com.qlutch.app.ui.qlutchSurface(ShellTone.white))
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
            ShellImage(
                LiveArt.wordmark,
                Modifier.size(width = 142.dp, height = 24.dp).semantics { contentDescription = "Qlutch Live" },
            )
            Spacer(Modifier.weight(1f))
            ResourceChip(ResourceChipKind.Score, LiveHomeRules.scoreText(), onClick = {})
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Fighter("我", LiveArt.self, false) {}
            Text(
                "VS",
                color = ShellTone.ink,
                fontFamily = shellBold,
                fontSize = 22.sp,
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 22.dp),
            )
            Fighter(LiveHomeRules.opponentName(opponent), LiveHomeRules.opponentArt(opponent), true, onRefresh)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            LiveHomeRules.onlineDemo,
            color = ShellTone.muted,
            fontFamily = shellRegular,
            fontSize = 13.sp,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        ShellPrimaryButton(
            LiveHomeRules.startChallenge,
            onClick = onStart,
            icon = { PublicRasterImage(PublicRaster.Joystick, Modifier.fillMaxSize()) },
        )
    }
}

@Composable
private fun Fighter(name: String, art: String, refresh: Boolean, onRefresh: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 4.dp)) {
        Box {
            ShellImage(art, Modifier.size(88.dp).clip(CircleShape), crop = true)
            if (refresh) {
                Box(
                    rememberQuietClick(onRefresh)
                        .align(Alignment.TopEnd)
                        .offset(x = 8.dp, y = (-8).dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(cn.com.qlutch.app.ui.qlutchSurface(ShellTone.white))
                        .border(1.5.dp, ShellTone.line, CircleShape)
                        .semantics { contentDescription = "刷新" },
                    contentAlignment = Alignment.Center,
                ) {
                    PublicIconMark(PublicIcon.Refresh, Modifier.size(21.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(name, color = ShellTone.ink, fontFamily = shellBold, fontSize = 13.sp)
    }
}

@Composable
private fun OnlineChallenge(onAccept: () -> Unit) {
    val scale = publicContentScale(LocalConfiguration.current.screenWidthDp.toFloat())
    Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp), horizontalAlignment = Alignment.Start) {
        Text(
            "线上挑战",
            color = ShellTone.ink,
            fontFamily = shellBold,
            fontSize = 17.sp,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        ChallengeCard(
            name = "阿南",
            packName = "金字塔原理",
            onCta = onAccept,
            mode = ChallengeMode.Online,
            progressValue = 0f,
            ctaLabel = LiveHomeRules.acceptInvite,
            badge = true,
            badgeLabel = "邀请挑战",
            scale = scale,
            avatar = { ShellImage(LiveArt.anan, Modifier.fillMaxSize(), crop = true) },
        )
    }
}

@Composable
private fun RecommendBlock(onPending: () -> Unit) {
    // 好友推荐：卡片宽 200/390=51.3%W（附件实测：屏宽 390，卡 200、gap 12、左边距 16），一屏露出首卡 + 次卡约 81%，超出横向滑动查看。
    val cardW = (LocalConfiguration.current.screenWidthDp.toFloat() * 200f / 390f).dp
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("好友推荐", color = ShellTone.ink, fontFamily = shellBold, fontSize = 17.sp, modifier = Modifier.weight(1f))
            Text("查看全部", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp, modifier = rememberQuietClick(onPending))
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LiveHomeRules.recommends.forEach { person ->
                // 卡片内布局按附件：上排 [头像 Ø48 · 姓名(15 bold)/注册年(12) · 右上 ×(12)]，
                // 下排整宽描边胶囊「关注」35 高（r17.5、1.5 描边 E4E8F5、14 bold ink）；卡 r20、内边距 14/13/14。
                Column(
                    Modifier
                        .width(cardW)
                        .clip(RoundedCornerShape(20.dp))
                        .background(cn.com.qlutch.app.ui.qlutchSurface(ShellTone.white))
                        .padding(start = 14.dp, end = 14.dp, top = 13.dp, bottom = 14.dp),
                ) {
                    Row(Modifier.fillMaxWidth()) {
                        ShellImage(person.art, Modifier.size(48.dp).clip(CircleShape), crop = true)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(person.name, color = ShellTone.ink, fontFamily = shellBold, fontSize = 15.sp)
                            Spacer(Modifier.height(2.dp))
                            Text(person.since, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 12.sp)
                        }
                        Box(rememberQuietClick(onPending).size(24.dp), contentAlignment = Alignment.TopEnd) {
                            PublicIconMark(PublicIcon.Close, Modifier.size(12.dp))
                        }
                    }
                    Spacer(Modifier.height(13.dp))
                    Box(
                        rememberQuietClick(onPending)
                            .fillMaxWidth()
                            .height(35.dp)
                            .clip(RoundedCornerShape(17.5.dp))
                            .background(cn.com.qlutch.app.ui.qlutchSurface(ShellTone.white))
                            .border(1.5.dp, ShellTone.line, RoundedCornerShape(17.5.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("关注", color = ShellTone.ink, fontFamily = shellBold, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun BoardBlock(span: BoardSpan, onSpan: (BoardSpan) -> Unit, onFind: () -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(LiveHomeRules.boardTitle, color = ShellTone.ink, fontFamily = shellBold, fontSize = 17.sp, modifier = Modifier.weight(1f))
            SpanTab(LiveHomeRules.week, span == BoardSpan.Week) { onSpan(BoardSpan.Week) }
            Spacer(Modifier.size(8.dp))
            SpanTab(LiveHomeRules.allTime, span == BoardSpan.All) { onSpan(BoardSpan.All) }
        }
        Spacer(Modifier.height(10.dp))
        LiveHomeRules.board(span).forEachIndexed { index, row ->
            val shape = RoundedCornerShape(16.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(shape)
                    .background(if (row.self) ShellTone.mint else cn.com.qlutch.app.ui.qlutchSurface(ShellTone.white))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (row.ranked) {
                    val art = LiveHomeRules.rankArt(index)
                    if (art != null) ShellImage(art, Modifier.size(28.dp))
                    Spacer(Modifier.size(8.dp))
                }
                ShellImage(LiveHomeRules.portrait(row.name), Modifier.size(40.dp).clip(CircleShape), crop = true)
                Text(
                    row.name,
                    color = if (row.self) androidx.compose.ui.graphics.Color(0xFF20244A) else ShellTone.ink,
                    fontFamily = shellBold,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f).padding(start = 10.dp),
                )
                val capsule = RoundedCornerShape(12.dp)
                Text(
                    LiveHomeRules.experienceText(),
                    color = if (row.self) ShellTone.white else ShellTone.ink,
                    fontFamily = shellBold,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(capsule)
                        .background(if (row.self) ShellTone.mintLine else cn.com.qlutch.app.ui.qlutchSurface(ShellTone.chip))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        ShellSecondaryButton("查找好友", onFind)
    }
}

@Composable
private fun SpanTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Column(rememberQuietClick(onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = if (selected) ShellTone.ink else ShellTone.muted, fontFamily = if (selected) shellBold else shellRegular, fontSize = 14.sp)
        Box(
            Modifier
                .padding(top = 4.dp)
                .size(width = 16.dp, height = 3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) ShellTone.brand else ShellTone.page),
        )
    }
}

@Composable
private fun StudyBlock(onPending: () -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("你的学习组", color = ShellTone.ink, fontFamily = shellBold, fontSize = 17.sp, modifier = Modifier.weight(1f))
            IconButton("+", onPending)
        }
        Spacer(Modifier.height(10.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(cn.com.qlutch.app.ui.qlutchSurface(ShellTone.white))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                listOf(LiveArt.chen, LiveArt.su, LiveArt.he).forEach { art ->
                    ShellImage(art, Modifier.size(36.dp).clip(CircleShape).border(2.dp, ShellTone.white, CircleShape), crop = true)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(LiveHomeRules.emptyStudyTitle, color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp)
            Text(LiveHomeRules.emptyStudySub, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
            Spacer(Modifier.height(12.dp))
            ShellPrimaryButton(LiveHomeRules.createGroup, onPending)
        }
        Spacer(Modifier.height(10.dp))
        Row(
            rememberQuietClick(onPending)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(cn.com.qlutch.app.ui.qlutchSurface(ShellTone.white))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ShellImage(LiveArt.zhe, Modifier.size(40.dp).clip(CircleShape), crop = true)
            Column(Modifier.padding(start = 12.dp)) {
                Text(LiveHomeRules.demoGroupName, color = ShellTone.ink, fontFamily = shellBold, fontSize = 15.sp)
                Text(LiveHomeRules.demoGroupSub, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun LeagueRow(onPending: () -> Unit) {
    Row(
        rememberQuietClick(onPending)
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(cn.com.qlutch.app.ui.qlutchSurface(ShellTone.white))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShellImage(LiveArt.league, Modifier.size(44.dp))
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(LiveHomeRules.league, color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp)
            Text(LiveHomeRules.leagueRemain, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
        }
        Text("›", color = ShellTone.muted, fontSize = 18.sp)
    }
}

@Composable
private fun FeedBlock(
    liked: List<Boolean>,
    picked: List<PublicRaster?>,
    onLike: (Int) -> Unit,
    onAddReaction: (Int) -> Unit,
) {
    val scale = publicContentScale(LocalConfiguration.current.screenWidthDp.toFloat())
    Column(Modifier.padding(horizontal = 16.dp)) {
        Text("动态", color = ShellTone.ink, fontFamily = shellBold, fontSize = 17.sp)
        Spacer(Modifier.height(10.dp))
        LiveHomeRules.events.forEachIndexed { index, event ->
            MomentCard(
                name = event.name,
                time = event.whenLabel,
                body = event.title,
                kind = if (event.mark.isNotEmpty()) MomentCardKind.Upgrade else MomentCardKind.Streak,
                level = event.mark,
                liked = liked[index],
                likeCount = LiveHomeRules.localLikeCount(liked[index]),
                reactions = picked[index]?.let { listOf(MomentReaction(it, "1")) } ?: emptyList(),
                onLike = { onLike(index) },
                onAddReaction = { onAddReaction(index) },
                avatar = { ShellImage(LiveHomeRules.portrait(event.name), Modifier.fillMaxSize(), crop = true) },
                modifier = Modifier.padding(bottom = 10.dp),
                scale = scale,
            )
        }
    }
}
