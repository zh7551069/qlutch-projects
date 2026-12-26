package cn.com.qlutch.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.R

/** Static streak reminder page. Share entry kept; no share component. No animation. */
@Composable
internal fun StreakReminderPage(
    streakCount: Int,
    tier: String,
    weekDays: List<StreakDayItem>,
    onContinue: () -> Unit,
    onShare: () -> Unit = {},
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White)) {
        val scale = publicContentScale(maxWidth.value)
        fun d(px: Float) = designDp(px, scale)
        Column(
            Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = d(16f)).padding(top = d(72f), bottom = d(40f)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = streakCount.toString() + " 天连胜！",
                color = Color(0xFF0F172A),
                fontSize = (34f * scale).sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(Modifier.height(d(16f)))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(8f))) {
                Image(painterResource(StreakTier.drawable(tier)), null, Modifier.size(d(40f)), contentScale = ContentScale.Fit)
                Text(StreakTier.zh(tier), color = Color(0xFF0F172A), fontSize = (20f * scale).sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(d(28f)))
            StreakWeekStrip(days = weekDays, scale = scale)
            Spacer(Modifier.weight(1f))
            Image(painterResource(R.drawable.streak_squirrel), null, Modifier.size(d(180f)), contentScale = ContentScale.Fit)
            Spacer(Modifier.height(d(24f)))
            ActionButton(type = ActionButtonType.Primary, label = "继续", onClick = onContinue, scale = scale, widthPx = 358f, heightPx = 50f, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(d(10f)))
            ActionButton(type = ActionButtonType.Secondary, label = "分享连胜", onClick = onShare, scale = scale, widthPx = 358f, heightPx = 50f, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
internal fun StreakWeekStrip(days: List<StreakDayItem>, scale: Float) {
    fun d(px: Float) = designDp(px, scale)
    val labels = listOf("一", "二", "三", "四", "五", "六", "日")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        days.take(7).forEachIndexed { index, day ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(labels.getOrElse(index) { "" }, color = Color(0xFF94A3B8), fontSize = (12f * scale).sp)
                Spacer(Modifier.height(d(8f)))
                Box(
                    Modifier.size(d(36f)).clip(CircleShape).background(
                        when (day.kind) {
                            "streak", "freeze", "repair" -> Color(0xFFEDE9FE)
                            else -> Color(0xFFF1F5F9)
                        },
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    when (day.kind) {
                        "streak", "repair" -> Image(painterResource(StreakTier.drawable(day.tier.ifBlank { "basic" })), null, Modifier.size(d(28f)), contentScale = ContentScale.Fit)
                        "freeze" -> Image(painterResource(R.drawable.streak_ice), null, Modifier.size(d(28f)), contentScale = ContentScale.Fit)
                        else -> {
                            val n = day.day.takeLast(2).trimStart('0')
                            Text(if (n.isBlank()) day.day.takeLast(2) else n, color = Color(0xFF94A3B8), fontSize = (12f * scale).sp)
                        }
                    }
                }
            }
        }
    }
}
