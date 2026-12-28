package cn.com.qlutch.app.ui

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
    onOpenShop: () -> Unit = {},
) {
    val goLabel = when {
        snapshot.upgradeCard.isMax -> "去拿缟玛瑙连胜"
        snapshot.upgradeCard.nextTier.isNotBlank() -> "去拿" + StreakTier.zh(snapshot.upgradeCard.nextTier) + "连胜"
        else -> "去拿下一档连胜"
    }
    PublicSheet(
        onDismiss = onDismiss,
        footer = {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                ActionButton(
                    type = ActionButtonType.Secondary,
                    label = "分享连胜",
                    onClick = onShare,
                    scale = 1f,
                    widthPx = 358f,
                    heightPx = 52f,
                    iconSize = 22f,
                    modifier = Modifier.fillMaxWidth(),
                    icon = {
                        Image(painterResource(R.drawable.streak_share_export_calendar), null, Modifier.size(22.dp), contentScale = ContentScale.Fit)
                    },
                )
                Spacer(Modifier.height(12.dp))
                ActionButton(
                    type = ActionButtonType.Primary,
                    label = goLabel,
                    onClick = onGoLearn,
                    scale = 1f,
                    widthPx = 358f,
                    heightPx = 52f,
                    iconSize = 22f,
                    modifier = Modifier.fillMaxWidth(),
                    icon = {
                        Image(painterResource(R.drawable.streak_share_icon), null, Modifier.requiredWidth(29.dp).requiredHeight(22.dp), contentScale = ContentScale.Fit)
                    },
                )
            }
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val scale = publicContentScale(maxWidth.value)
            fun d(px: Float) = designDp(px, scale)
            Column(
                Modifier.fillMaxWidth().padding(bottom = d(8f)),
                verticalArrangement = Arrangement.spacedBy(d(16f)),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    InventoryChip(R.drawable.streak_ice, snapshot.freezeInventory, scale, onClick = onOpenShop)
                    Spacer(Modifier.width(d(10f)))
                    InventoryChip(R.drawable.streak_wrench, snapshot.repairInventory, scale)
                    Spacer(Modifier.weight(1f))
                    CircleIconButton(
                        onClick = onDismiss,
                        scale = scale,
                        diameter = 42f,
                        icon = { CircleIconMark(CircleIconKind.Close, Modifier.fillMaxSize()) },
                    )
                }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        snapshot.streakCount.toString() + " 天",
                        color = qlutchInk(Color(0xFF161C2A)),
                        fontSize = (18f * scale).sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = PublicBold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        "连胜",
                        color = qlutchInk(Color(0xFF0F172A)),
                        fontSize = (54f * scale).sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = PublicBold,
                        textAlign = TextAlign.Center,
                    )
                }
                if (snapshot.upgradeCard.visible) {
                    StreakUpgradeReminderCard(card = snapshot.upgradeCard, scale = scale)
                }
                Text(monthLabel(snapshot.month), color = Color(0xFFA8AEBA), fontSize = (16f * scale).sp, fontWeight = FontWeight.ExtraBold, fontFamily = PublicBold)
                StreakMonthGrid(days = snapshot.days, practiceDay = snapshot.practiceDay, scale = scale, onTapMissedDay = onTapMissedDay)
            }
        }
    }
}

@Composable
private fun InventoryChip(icon: Int, count: Int, scale: Float, onClick: (() -> Unit)? = null) {
    fun d(px: Float) = designDp(px, scale)
    val shape = RoundedCornerShape(d(21f))
    Row(
        Modifier
            .width(d(86f))
            .height(d(42f))
            .shadow(d(3f), shape, ambientColor = Color(0x12283046), spotColor = Color(0x12283046))
            .clip(shape)
            .background(qlutchSurface())
            .border(d(1.2f), qlutchBorder(Color(0xFFE8E9EC)), shape)
            .then(
                if (onClick == null) Modifier else Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                ),
            )
            .padding(start = d(10f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(d(4f)),
    ) {
        Image(painterResource(icon), null, Modifier.size(d(28f)), contentScale = ContentScale.Fit)
        Text(
            count.toString(),
            color = qlutchInk(Color(0xFF161C2A)),
            fontSize = (18f * scale).sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = PublicBold,
        )
    }
}

private fun monthLabel(month: String): String {
    if (month.length < 7) return month
    val m = month.takeLast(2).trimStart('0').ifBlank { month.takeLast(2) }
    return m + "月"
}

private data class TierPaint(val start: Color, val end: Color, val pill: Color)

private fun tierPaint(name: String): TierPaint = when (name) {
    "basic" -> TierPaint(Color(0xFFFFC48C), Color(0xFFE88C4E), Color(0x96D67A3E))
    "gold" -> TierPaint(Color(0xFFF5B02A), Color(0xFFC4680C), Color(0x96B05C10))
    "sapphire" -> TierPaint(Color(0xFF4E9CF6), Color(0xFF1C5CCE), Color(0x961C5CCE))
    "ruby" -> TierPaint(Color(0xFFF45C4E), Color(0xFFC42024), Color(0x96C42024))
    "emerald" -> TierPaint(Color(0xFF3EC470), Color(0xFF108448), Color(0x96108448))
    "amethyst" -> TierPaint(Color(0xFFA86CE2), Color(0xFF7034B0), Color(0x967034B0))
    "pearl" -> TierPaint(Color(0xFFECCED6), Color(0xFFC49AB0), Color(0x96C49AB0))
    "diamond" -> TierPaint(Color(0xFFE8CEA4), Color(0xFFBA9668), Color(0x96BA9668))
    "onyx" -> TierPaint(Color(0xFF4E484E), Color(0xFF201C22), Color(0x961C181E))
    else -> TierPaint(Color(0xFFF5B02A), Color(0xFFC4680C), Color(0x96B05C10))
}

@Composable
internal fun StreakUpgradeReminderCard(card: StreakUpgradeCard, scale: Float) {
    fun d(px: Float) = designDp(px, scale)
    val current = tierPaint(card.currentTier)
    val next = tierPaint(card.nextTier.ifBlank { card.currentTier })
    Row(
        Modifier
            .fillMaxWidth()
            .height(d(96f))
            .clip(RoundedCornerShape(d(28f)))
            .background(qlutchSurface())
            .border(d(1.2f), qlutchBorder(Color(0xFFECEDEF)), RoundedCornerShape(d(28f))),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(d(96f))
                .height(d(96f))
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(current.start, current.end))),
            contentAlignment = Alignment.TopCenter,
        ) {
            Image(
                painterResource(StreakTier.drawable(card.currentTier)),
                null,
                Modifier.padding(top = d(11f)).size(d(48f)),
                contentScale = ContentScale.Fit,
            )
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = d(6f))
                    .clip(RoundedCornerShape(d(12f)))
                    .background(current.pill)
                    .padding(horizontal = d(8f), vertical = d(3f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    StreakTier.zh(card.currentTier),
                    color = Color.White,
                    fontSize = (13f * scale).sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = PublicBold,
                )
            }
        }
        if (card.isMax) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    "已到最高等级",
                    color = qlutchInk(Color(0xFF121828)),
                    fontSize = (18f * scale).sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = PublicBold,
                )
            }
        } else if (card.nextTier.isNotBlank()) {
            Box(
                Modifier
                    .offset(x = d(-15f))
                    .width(d(30f))
                    .height(d(54f))
                    .clip(RoundedCornerShape(d(15f)))
                    .background(qlutchSurface())
                    .border(d(1f), qlutchBorder(Color(0xFFE8E9EC)), RoundedCornerShape(d(15f))),
                contentAlignment = Alignment.Center,
            ) {
                Text("→", color = qlutchMuted(Color(0xFF5C6474)), fontSize = (16f * scale).sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(d(18f)))
            Box(Modifier.size(d(68f)), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Canvas(Modifier.size(d(68f))) {
                    val stroke = d(6f).toPx()
                    drawCircle(color = Color(0xFFE8E9EC), style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke))
                    val sweep = 360f * card.progress.toFloat().coerceIn(0f, 1f)
                    drawArc(
                        color = next.start,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                    )
                }
                Image(
                    painterResource(StreakTier.drawable(card.nextTier)),
                    null,
                    Modifier.size(d(36f)),
                    contentScale = ContentScale.Fit,
                )
            }
            Spacer(Modifier.width(d(12f)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(
                    "还差 " + card.questionsToNext + " 题",
                    color = qlutchInk(Color(0xFF121828)),
                    fontSize = (18f * scale).sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = PublicBold,
                )
                Text(
                    "升到" + StreakTier.zh(card.nextTier),
                    color = qlutchMuted(Color(0xFF5C6474)),
                    fontSize = (14f * scale).sp,
                    fontWeight = FontWeight.Normal,
                )
            }
            Spacer(Modifier.width(d(12f)))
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

