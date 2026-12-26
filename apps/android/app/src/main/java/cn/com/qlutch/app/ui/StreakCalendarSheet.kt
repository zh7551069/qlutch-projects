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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.text.style.TextAlign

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
            /* Close stays in PublicSheet; big title lives in body under inventory. */
            Spacer(Modifier.height(0.dp))
        },
        footer = {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                ActionButton(type = ActionButtonType.Secondary, label = "分享连胜", onClick = onShare, scale = 1f, widthPx = 358f, heightPx = 52f, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                ActionButton(type = ActionButtonType.Primary, label = goLabel, onClick = onGoLearn, scale = 1f, widthPx = 358f, heightPx = 52f, modifier = Modifier.fillMaxWidth())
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
                    InventoryChip(R.drawable.streak_ice, snapshot.freezeInventory, scale)
                    InventoryChip(R.drawable.streak_wrench, snapshot.repairInventory, scale)
                }
                Column(Modifier.fillMaxWidth()) {
                    Text(snapshot.streakCount.toString() + " 天", color = Color(0xFF0F172A), fontSize = (34f * scale).sp, fontWeight = FontWeight.ExtraBold)
                    Text("连胜", color = Color(0xFF0F172A), fontSize = (28f * scale).sp, fontWeight = FontWeight.ExtraBold)
                }
                if (snapshot.upgradeCard.visible) {
                    StreakUpgradeReminderCard(card = snapshot.upgradeCard, scale = scale)
                }
                Text(monthLabel(snapshot.month), color = Color(0xFF64748B), fontSize = (14f * scale).sp, fontWeight = FontWeight.SemiBold)
                StreakMonthGrid(days = snapshot.days, practiceDay = snapshot.practiceDay, scale = scale, onTapMissedDay = onTapMissedDay)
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

private fun monthLabel(month: String): String {
    if (month.length < 7) return month
    val y = month.take(4)
    val m = month.takeLast(2).trimStart('0').ifBlank { month.takeLast(2) }
    return y + "年" + m + "月"
}

@Composable
internal fun StreakUpgradeReminderCard(card: StreakUpgradeCard, scale: Float) {
    fun d(px: Float) = designDp(px, scale)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(d(16f))).background(Color(0xFFF8FAFC)).padding(d(16f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(8f))) {
            Image(painterResource(StreakTier.drawable(card.currentTier)), null, Modifier.size(d(36f)), contentScale = ContentScale.Fit)
            Text(StreakTier.zh(card.currentTier), color = Color(0xFF0F172A), fontSize = (15f * scale).sp, fontWeight = FontWeight.Bold)
            if (!card.isMax && card.nextTier.isNotBlank()) {
                Text("→", color = Color(0xFF94A3B8), fontSize = (16f * scale).sp)
            }
        }
        if (card.isMax) {
            Text("已到最高等级", color = Color(0xFF64748B), fontSize = (14f * scale).sp)
        } else if (card.nextTier.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(10f))) {
                Box(Modifier.size(d(52f)), contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.Canvas(Modifier.size(d(52f))) {
                        val stroke = d(6f).toPx()
                        drawCircle(color = Color(0xFFE2E8F0), style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke))
                        val sweep = 360f * card.progress.toFloat().coerceIn(0f, 1f)
                        drawArc(
                            color = Color(0xFF8B5CF6),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                        )
                    }
                    Text("还差 " + card.questionsToNext + " 题", color = Color(0xFF64748B), fontSize = (10f * scale).sp, textAlign = TextAlign.Center)
                }
                Column(horizontalAlignment = Alignment.Start) {
                    Image(painterResource(StreakTier.drawable(card.nextTier)), null, Modifier.size(d(28f)), contentScale = ContentScale.Fit)
                    Text("升到" + StreakTier.zh(card.nextTier), color = Color(0xFF0F172A), fontSize = (13f * scale).sp, fontWeight = FontWeight.SemiBold)
                }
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
    val monthKeys = days.map { it.day }.toSet()
    val cells = StreakCalendarLayout.monthCells(days.map { it.day })
    val rows = cells.chunked(7)
    val lavender = Color(0xFFF4E8FF)
    val grayCircle = Color(0xFFF1F5F9)
    val grayNum = Color(0xFF788294)
    Column(verticalArrangement = Arrangement.spacedBy(d(8f))) {
        Row(Modifier.fillMaxWidth()) {
            StreakCalendarLayout.WEEKDAY_LABELS_SUNDAY_FIRST.forEach {
                Text(
                    it,
                    color = Color(0xFF9CA4B2),
                    fontSize = (14f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
            }
        }
        rows.forEach { row ->
            val kinds = row.map { key ->
                when {
                    key == null -> null
                    key in byDay -> byDay.getValue(key).kind
                    else -> "none" // previous-month pad
                }
            }
            val segments = StreakCalendarLayout.rowSegments(kinds)
            BoxWithConstraints(Modifier.fillMaxWidth().height(d(48f))) {
                val cellW = maxWidth / 7
                segments.forEach { seg ->
                    val start = cellW * seg.first
                    val width = cellW * (seg.last - seg.first + 1)
                    Box(
                        Modifier
                            .offset(x = start)
                            .width(width)
                            .height(d(48f))
                            .clip(RoundedCornerShape(d(24f)))
                            .background(lavender),
                    )
                }
                Row(Modifier.fillMaxWidth().height(d(48f)), verticalAlignment = Alignment.CenterVertically) {
                    row.forEach { dayKey ->
                        val item = dayKey?.let { byDay[it] }
                        val isPad = dayKey != null && dayKey !in monthKeys
                        val showNone = dayKey != null && (item == null || item.kind == "none")
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .height(d(48f))
                                .clickable(
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() },
                                    enabled = item != null && !isPad && item.kind == "none" && item.day < practiceDay,
                                ) { item?.let { onTapMissedDay(it.day) } },
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                dayKey == null -> Unit
                                item?.kind == "streak" -> Image(
                                    painterResource(StreakTier.drawable(item.tier.ifBlank { "basic" })),
                                    null,
                                    Modifier.size(d(32f)),
                                    contentScale = ContentScale.Fit,
                                )
                                item?.kind == "freeze" -> Image(
                                    painterResource(R.drawable.streak_ice),
                                    null,
                                    Modifier.size(d(32f)),
                                    contentScale = ContentScale.Fit,
                                )
                                item?.kind == "repair" -> Box(contentAlignment = Alignment.Center) {
                                    Image(
                                        painterResource(StreakTier.drawable(item.tier.ifBlank { "basic" })),
                                        null,
                                        Modifier.size(d(32f)),
                                        contentScale = ContentScale.Fit,
                                    )
                                    Image(
                                        painterResource(R.drawable.streak_repair_hammer),
                                        null,
                                        Modifier.size(d(18f)).align(Alignment.BottomEnd),
                                        contentScale = ContentScale.Fit,
                                    )
                                }
                                showNone -> {
                                    val n = dayKey.takeLast(2).trimStart('0').ifBlank { dayKey.takeLast(2) }
                                    Box(
                                        Modifier.size(d(36f)).clip(CircleShape).background(grayCircle),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(n, color = grayNum, fontSize = (14f * scale).sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            if (dayKey != null && dayKey == practiceDay) {
                                Box(
                                    Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = d(2f))
                                        .size(d(6f))
                                        .clip(CircleShape)
                                        .background(Color(0xFFFF8A3D)),
                                )
                            }
                        }
                    }
                    repeat(7 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

