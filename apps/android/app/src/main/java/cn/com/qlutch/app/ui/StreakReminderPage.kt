package cn.com.qlutch.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.R

/** Streak reminder page. Share entry kept; no share component. Middle squirrel is the looping jump animation. */
@Composable
internal fun StreakReminderPage(
    streakCount: Int,
    tier: String,
    weekDays: List<StreakDayItem>,
    practiceDay: String,
    onContinue: () -> Unit,
    onShare: () -> Unit = {},
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color.White)) {
        val scale = publicContentScale(maxWidth.value)
        fun d(px: Float) = designDp(px, scale)
        Column(
            Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = d(16f)).padding(top = d(72f), bottom = d(40f)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = streakCount.toString() + " 天连胜！",
                color = qlutchInk(Color(0xFF0F172A)),
                fontSize = (34f * scale).sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(Modifier.height(d(16f)))
            Image(painterResource(StreakTier.drawable(tier)), null, Modifier.size(d(56f)), contentScale = ContentScale.Fit)
            Spacer(Modifier.height(d(8f)))
            Text(StreakTier.zh(tier), color = qlutchInk(Color(0xFF0F172A)), fontSize = (15f * scale).sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(d(20f)))
            StreakJumpAnimation(scale)
            Spacer(Modifier.height(d(20f)))
            StreakWeekStrip(days = weekDays, practiceDay = practiceDay, scale = scale)
            Spacer(Modifier.weight(1f))
            ActionButton(
                type = ActionButtonType.Secondary,
                label = "分享连胜",
                onClick = onShare,
                scale = scale,
                widthPx = 358f,
                heightPx = 52f,
                iconSize = 24f,
                modifier = Modifier.fillMaxWidth(),
                icon = {
                    Image(painterResource(R.drawable.streak_share_export_reminder), null, Modifier.size(d(24f)), contentScale = ContentScale.Fit)
                },
            )
            Spacer(Modifier.height(d(12f)))
            ActionButton(type = ActionButtonType.Primary, label = "继续", onClick = onContinue, scale = scale, widthPx = 358f, heightPx = 52f, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
internal fun StreakWeekStrip(days: List<StreakDayItem>, practiceDay: String, scale: Float) {
    fun d(px: Float) = designDp(px, scale)
    val labels = StreakCalendarLayout.WEEKDAY_LABELS_SUNDAY_FIRST
    val week = days.take(7)
    val lavender = Color(0xFFF4E8FF)
    val grayCircle = Color(0xFFF1F5F9)
    val grayNum = Color(0xFF788294)
    val kinds = week.map { it.kind }
    val segments = StreakCalendarLayout.rowSegments(kinds)
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            labels.forEach { label ->
                Text(
                    label,
                    Modifier.weight(1f),
                    color = Color(0xFF9CA4B2),
                    fontSize = (12f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(d(8f)))
        BoxWithConstraints(Modifier.fillMaxWidth().height(d(68f))) {
            val cell = maxWidth / 7
            segments.forEach { seg ->
                val width = cell * (seg.last - seg.first + 1)
                Box(
                    Modifier
                        .offset(x = cell * seg.first)
                        .width(width)
                        .height(d(48f))
                        .align(Alignment.TopStart)
                        .clip(RoundedCornerShape(d(24f)))
                        .background(lavender),
                )
            }
            Row(Modifier.fillMaxWidth().height(d(48f)), verticalAlignment = Alignment.CenterVertically) {
                week.forEach { day ->
                    Box(Modifier.weight(1f).height(d(48f)), contentAlignment = Alignment.Center) {
                        when (day.kind) {
                            "streak" -> Image(
                                painterResource(StreakTier.drawable(day.tier.ifBlank { "basic" })),
                                null,
                                Modifier.size(d(28f)),
                                contentScale = ContentScale.Fit,
                            )
                            "repair" -> Box(Modifier.size(d(32f)), contentAlignment = Alignment.Center) {
                                Image(
                                    painterResource(StreakTier.drawable(day.tier.ifBlank { "basic" })),
                                    null,
                                    Modifier.size(d(28f)),
                                    contentScale = ContentScale.Fit,
                                )
                                Image(
                                    painterResource(R.drawable.streak_repair_hammer),
                                    null,
                                    Modifier.size(d(16f)).align(Alignment.BottomEnd),
                                    contentScale = ContentScale.Fit,
                                )
                            }
                            "freeze" -> Image(
                                painterResource(R.drawable.streak_ice),
                                null,
                                Modifier.size(d(28f)),
                                contentScale = ContentScale.Fit,
                            )
                            else -> {
                                val n = day.day.takeLast(2).trimStart('0').ifBlank { day.day.takeLast(2) }
                                Box(
                                    Modifier.size(d(36f)).clip(CircleShape).background(grayCircle),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(n, color = grayNum, fontSize = (12f * scale).sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
            Row(Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(bottom = d(2f))) {
                week.forEach { day ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (day.day == practiceDay) {
                            Box(Modifier.size(d(6f)).clip(CircleShape).background(Color(0xFFFF8A3D)))
                        } else {
                            Spacer(Modifier.size(d(6f)))
                        }
                    }
                }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun StreakJumpAnimation(scale: Float) {
    fun d(px: Float) = designDp(px, scale)
    val context = LocalContext.current
    var frames by remember { mutableStateOf<List<androidx.compose.ui.graphics.ImageBitmap>>(emptyList()) }
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        frames = withContext(Dispatchers.IO) { loadStreakJumpFrames(context) }
        index = 0
    }
    LaunchedEffect(frames) {
        if (frames.isEmpty()) return@LaunchedEffect
        while (true) {
            delay(40)
            index = (index + 1) % frames.size
        }
    }
    Box(
        Modifier.width(d(220f)).height(d(280f)),
        contentAlignment = Alignment.Center,
    ) {
        val frame = frames.getOrNull(index)
        if (frame != null) {
            Image(
                bitmap = frame,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
            )
        }
    }
}

/** 50 帧不透明范围的并集，含抬手和脚下接触影。所有帧用同一范围裁掉透明边。 */
private const val StreakJumpCropLeft = 66
private const val StreakJumpCropTop = 177
private const val StreakJumpCropRight = 869
private const val StreakJumpCropBottom = 1466

private fun loadStreakJumpFrames(context: android.content.Context): List<androidx.compose.ui.graphics.ImageBitmap> {
    val options = BitmapFactory.Options().apply {
        inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
    }
    val frames = (1..50).mapNotNull { i ->
        val name = "streak-jump/frame-%03d.png".format(i)
        runCatching {
            context.assets.open(name).use { BitmapFactory.decodeStream(it, null, options) }
        }.getOrNull()?.let { cropStreakJumpFrame(it) }
    }
    return if (frames.size == 50) frames else emptyList()
}

private fun cropStreakJumpFrame(decoded: android.graphics.Bitmap): androidx.compose.ui.graphics.ImageBitmap? {
    if (decoded.width != 1080 || decoded.height != 1920) {
        decoded.recycle()
        return null
    }
    val cropW = StreakJumpCropRight - StreakJumpCropLeft
    val cropH = StreakJumpCropBottom - StreakJumpCropTop
    val cropped = android.graphics.Bitmap.createBitmap(
        decoded,
        StreakJumpCropLeft,
        StreakJumpCropTop,
        cropW,
        cropH,
    )
    if (cropped !== decoded) decoded.recycle()
    val targetH = 840
    val targetW = (cropped.width * (targetH.toFloat() / cropped.height)).toInt().coerceAtLeast(1)
    val scaled = if (cropped.height > targetH) {
        android.graphics.Bitmap.createScaledBitmap(cropped, targetW, targetH, true)
    } else {
        cropped
    }
    if (scaled !== cropped) cropped.recycle()
    return scaled.asImageBitmap()
}
