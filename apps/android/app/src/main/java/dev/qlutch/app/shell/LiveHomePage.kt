package dev.qlutch.app.shell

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.qlutch.app.home.HomeDockMetrics

@Composable
internal fun LiveHomePage(accessToken: String, bottomInset: Dp, onAuthExpired: (String) -> Unit = {}) {
    var coins by remember { mutableStateOf<Long?>(null) }
    var opponent by remember { mutableStateOf(Opponent.Zhou) }
    var span by remember { mutableStateOf(BoardSpan.Week) }
    var expanded by remember { mutableIntStateOf(-1) }
    var toast by remember { mutableStateOf(false) }
    val dock = HomeDockMetrics.footerHeight() + bottomInset
    DisposableEffect(accessToken) {
        val worker = Thread {
            val account = loadShellAccount(accessToken)
            Handler(Looper.getMainLooper()).post {
                coins = account.coins
                account.authMessage?.let(onAuthExpired)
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
            ChipRow(coins) { toast = true }
            MainCard(opponent, { opponent = LiveHomeRules.nextOpponent(opponent) }) { toast = true }
            ChallengeCard { toast = true }
            RecommendBlock { toast = true }
            BoardBlock(span, { span = it }) { toast = true }
            StudyBlock { toast = true }
            LeagueRow { toast = true }
            FeedBlock(expanded, { expanded = if (expanded == it) -1 else it })
        }
        if (toast) {
            Box(Modifier.fillMaxSize().padding(bottom = dock), contentAlignment = Alignment.Center) {
                Box(rememberQuietClick { toast = false }) { PendingToast() }
            }
        }
    }
}

@Composable
private fun ChipRow(coins: Long?, onLive: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconChip(LiveArt.egg, LiveHomeRules.eggText(), "彩蛋")
        IconChip(LiveArt.coin, LiveHomeRules.coinsText(coins), "金币")
        IconChip(LiveArt.torch, LiveHomeRules.cooldownText(), "冷却")
        Box(rememberQuietClick(onLive)) {
            IconChip(LiveArt.live, "Live", "Live")
        }
    }
}

@Composable
private fun IconChip(art: String, label: String, description: String) {
    Row(
        Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(ShellTone.white)
            .border(1.5.dp, ShellTone.line, RoundedCornerShape(20.dp))
            .padding(start = 6.dp, end = if (label.isEmpty()) 6.dp else 10.dp)
            .semantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ShellImage(art, Modifier.size(if (art == LiveArt.torch) 26.dp else 24.dp))
        if (label.isNotEmpty()) {
            Text(label, color = ShellTone.ink, fontFamily = shellBold, fontSize = 13.sp)
        }
    }
}

@Composable
private fun MainCard(opponent: Opponent, onRefresh: () -> Unit, onStart: () -> Unit) {
    Column(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(ShellTone.white)
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
            ShellImage(
                LiveArt.wordmark,
                Modifier.size(width = 142.dp, height = 24.dp).semantics { contentDescription = "Qlutch Live" },
            )
            Spacer(Modifier.weight(1f))
            Row(
                Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.5.dp, ShellTone.line, RoundedCornerShape(18.dp))
                    .padding(start = 8.dp, end = 12.dp)
                    .semantics { contentDescription = "战绩" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShellImage(LiveArt.star, Modifier.size(20.dp))
                val score = LiveHomeRules.scoreText()
                if (score.isNotEmpty()) {
                    Text(score, color = ShellTone.ink, fontFamily = shellBold, fontSize = 14.sp)
                }
            }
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
        ShellPrimaryButton(LiveHomeRules.startChallenge, onStart)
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
                        .background(ShellTone.white)
                        .border(1.5.dp, ShellTone.line, CircleShape)
                        .semantics { contentDescription = "刷新" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("↻", color = ShellTone.ink, fontSize = 16.sp)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(name, color = ShellTone.ink, fontFamily = shellBold, fontSize = 13.sp)
    }
}

@Composable
private fun ChallengeCard(onAccept: () -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
        Text("线上挑战", color = ShellTone.ink, fontFamily = shellBold, fontSize = 17.sp)
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(ShellTone.white)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ShellImage(LiveArt.anan, Modifier.size(48.dp).clip(CircleShape), crop = true)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text("邀请挑战", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 12.sp)
                Text("阿南", color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp)
                Text("金字塔原理", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp)
            }
            Box(
                rememberQuietClick(onAccept)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.5.dp, ShellTone.line, RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(LiveHomeRules.acceptInvite, color = ShellTone.ink, fontFamily = shellBold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun RecommendBlock(onPending: () -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("好友推荐", color = ShellTone.ink, fontFamily = shellBold, fontSize = 17.sp, modifier = Modifier.weight(1f))
            Text("查看全部", color = ShellTone.muted, fontFamily = shellRegular, fontSize = 13.sp, modifier = rememberQuietClick(onPending))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LiveHomeRules.recommends.forEach { person ->
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(ShellTone.white)
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ShellImage(person.art, Modifier.size(56.dp).clip(CircleShape), crop = true)
                    Spacer(Modifier.height(8.dp))
                    Text(person.name, color = ShellTone.ink, fontFamily = shellBold, fontSize = 14.sp)
                    Text(person.since, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    Box(
                        rememberQuietClick(onPending)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ShellTone.button)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text("关注", color = ShellTone.white, fontFamily = shellBold, fontSize = 12.sp)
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
                    .background(if (row.self) ShellTone.mint else ShellTone.white)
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
                    color = ShellTone.ink,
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
                        .background(if (row.self) ShellTone.mintLine else ShellTone.chip)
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
                .background(ShellTone.white)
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
                .background(ShellTone.white)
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
            .background(ShellTone.white)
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
private fun FeedBlock(expanded: Int, onToggle: (Int) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        Text("动态", color = ShellTone.ink, fontFamily = shellBold, fontSize = 17.sp)
        Spacer(Modifier.height(10.dp))
        LiveHomeRules.events.forEachIndexed { index, event ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ShellTone.white)
                    .padding(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ShellImage(LiveHomeRules.portrait(event.name), Modifier.size(36.dp).clip(CircleShape), crop = true)
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(event.name, color = ShellTone.ink, fontFamily = shellBold, fontSize = 14.sp)
                        if (event.whenLabel.isNotEmpty()) {
                            Text(event.whenLabel, color = ShellTone.muted, fontFamily = shellRegular, fontSize = 12.sp)
                        }
                    }
                    if (event.mark.isNotEmpty()) {
                        Text(event.mark, color = ShellTone.brand, fontFamily = shellBold, fontSize = 20.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(event.title, color = ShellTone.ink, fontFamily = shellBold, fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("赞", color = ShellTone.ink, fontFamily = shellSemi, fontSize = 13.sp, modifier = rememberQuietClick { onToggle(index) })
                    val count = LiveHomeRules.localLikeCount(expanded == index)
                    if (count.isNotEmpty()) {
                        Text(count, color = ShellTone.muted, fontFamily = shellBold, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
                    }
                }
                if (expanded == index) {
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiveArt.reactions.forEach { art ->
                            ShellImage(art, Modifier.size(32.dp))
                        }
                    }
                }
            }
        }
    }
}
