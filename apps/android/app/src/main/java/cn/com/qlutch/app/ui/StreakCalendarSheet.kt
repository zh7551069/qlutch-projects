package cn.com.qlutch.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.R
import java.time.LocalDate

/** Streak calendar half-sheet. Title uses ExtraBold (closest available weight). Share entry only. */
@Composable
internal fun StreakCalendarSheet(
    snapshot: StreakSnapshot,
    onDismiss: () -> Unit,
    onShare: () -> Unit = {},
    onGoLearn: () -> Unit,
    onTapMissedDay: (String) -> Unit,
) {
    val goLabel = when {
        snapshot.upgradeCard.isMax -> "去拿缟玛瑙连胜"
        snapshot.upgradeCard.nextTier.isNotBlank() -> "去拿" + StreakTier.zh(snapshot.upgradeCard.nextTier) + "连胜"
        else -> "去拿下一档连胜"
    }
    PublicSheet(
        onDismiss = onDismiss,
        onClose = onDismiss,
        title = {
            Text("连胜", color = Color(0xFF0F172A), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
        },
        footer = {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                ActionButton(type = ActionButtonType.Primary, label = goLabel, onClick = onGoLearn, scale = 1f, widthPx = 358f, heightPx = 50f, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                ActionButton(type = ActionButtonType.Secondary, label = "分享连胜", onClick = onShare, scale = 1f, widthPx = 358f, heightPx = 50f, modifier = Modifier.fillMaxWidth())
            }
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val scale = publicContentScale(maxWidth.value)
            fun d(px: Float) = designDp(px, scale)
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = d(8f)),
                verticalArrangement = Arrangement.spacedBy(d(16f)),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(snapshot.streakCount.toString() + " 天", color = Color(0xFF0F172A), fontSize = (34f * scale).sp, fontWeight = FontWeight.ExtraBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(d(12f))) {
                        InventoryChip(R.drawable.streak_ice, snapshot.freezeInventory, scale)
                        InventoryChip(R.drawable.streak_wrench, snapshot.repairInventory, scale)
                    }
                }
                StreakMonthGrid(days = snapshot.days, practiceDay = snapshot.practiceDay, scale = scale, onTapMissedDay = onTapMissedDay)
                if (snapshot.upgradeCard.visible) {
                    StreakUpgradeReminderCard(card = snapshot.upgradeCard, scale = scale)
                }
            }
        }
    }
}

@Composable
private fun InventoryChip(icon: Int, count: Int, scale: Float) {
    fun d(px: Float) = designDp(px, scale)
    Row(
        Modifier.clip(RoundedCornerShape(d(20f))).background(Color(0xFFF1F5F9)).padding(horizontal = d(10f), vertical = d(6f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(4f)),
    ) {
        Image(painterResource(icon), null, Modifier.size(d(18f)), contentScale = ContentScale.Fit)
        Text(count.toString(), color = Color(0xFF0F172A), fontSize = (14f * scale).sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun StreakUpgradeReminderCard(card: StreakUpgradeCard, scale: Float) {
    fun d(px: Float) = designDp(px, scale)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(d(16f))).background(Color(0xFFF8FAFC)).padding(d(16f)),
        verticalArrangement = Arrangement.spacedBy(d(12f)),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(8f))) {
            Image(painterResource(StreakTier.drawable(card.currentTier)), null, Modifier.size(d(36f)), contentScale = ContentScale.Fit)
            Text(StreakTier.zh(card.currentTier), color = Color(0xFF0F172A), fontSize = (18f * scale).sp, fontWeight = FontWeight.SemiBold)
            if (!card.isMax && card.nextTier.isNotBlank()) {
                Text("→", color = Color(0xFF94A3B8), fontSize = (16f * scale).sp)
                Image(painterResource(StreakTier.drawable(card.nextTier)), null, Modifier.size(d(36f)), contentScale = ContentScale.Fit)
                Text(StreakTier.zh(card.nextTier), color = Color(0xFF0F172A), fontSize = (18f * scale).sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (card.isMax) {
            Text("已到最高等级", color = Color(0xFF64748B), fontSize = (14f * scale).sp)
        } else {
            Text("还差 " + card.questionsToNext + " 题", color = Color(0xFF64748B), fontSize = (14f * scale).sp)
            Box(Modifier.fillMaxWidth().height(d(10f)).clip(RoundedCornerShape(d(5f))).background(Color(0xFFE2E8F0))) {
                Box(Modifier.fillMaxWidth(card.progress.toFloat().coerceIn(0f, 1f)).height(d(10f)).background(Color(0xFF8B5CF6), RoundedCornerShape(d(5f))))
            }
        }
    }
}

@Composable
private fun StreakMonthGrid(
    days: List<StreakDayItem>,
    practiceDay: String,
    scale: Float,
    onTapMissedDay: (String) -> Unit,
) {
    fun d(px: Float) = designDp(px, scale)
    if (days.isEmpty()) return
    val byDay = days.associateBy { it.day }
    val first = LocalDate.parse(days.first().day)
    val startPad = (first.dayOfWeek.value + 6) % 7
    val cells: List<String?> = List(startPad) { null } + days.map { it.day }
    val rows = cells.chunked(7)
    val labels = listOf("一", "二", "三", "四", "五", "六", "日")
    Column(verticalArrangement = Arrangement.spacedBy(d(8f))) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            labels.forEach { Text(it, color = Color(0xFF94A3B8), fontSize = (12f * scale).sp, modifier = Modifier.width(d(40f))) }
        }
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                row.forEach { dayKey ->
                    val item = dayKey?.let { byDay[it] }
                    val connected = item != null && item.kind in setOf("streak", "freeze", "repair")
                    Box(
                        Modifier.size(d(40f)).clip(CircleShape).background(if (connected) Color(0xFFEDE9FE) else Color.Transparent)
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                                enabled = item != null && item.kind == "none" && item.day < practiceDay,
                            ) { item?.let { onTapMissedDay(it.day) } },
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            item == null -> Unit
                            item.kind == "streak" -> Image(painterResource(StreakTier.drawable(item.tier.ifBlank { "basic" })), null, Modifier.size(d(32f)), contentScale = ContentScale.Fit)
                            item.kind == "freeze" -> Image(painterResource(R.drawable.streak_ice), null, Modifier.size(d(32f)), contentScale = ContentScale.Fit)
                            item.kind == "repair" -> Box(contentAlignment = Alignment.Center) {
                                Image(painterResource(StreakTier.drawable(item.tier.ifBlank { "basic" })), null, Modifier.size(d(32f)), contentScale = ContentScale.Fit)
                                Image(painterResource(R.drawable.streak_repair_hammer), null, Modifier.size(d(18f)).align(Alignment.BottomEnd), contentScale = ContentScale.Fit)
                            }
                            else -> {
                                val n = item.day.takeLast(2).trimStart('0')
                                Text(if (n.isBlank()) item.day.takeLast(2) else n, color = Color(0xFF94A3B8), fontSize = (13f * scale).sp)
                            }
                        }
                    }
                }
                repeat(7 - row.size) { Spacer(Modifier.size(d(40f))) }
            }
        }
    }
}
