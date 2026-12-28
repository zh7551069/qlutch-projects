package cn.com.qlutch.app.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.min

/** 奖励卡页头主题：决定页头底色与抛洒动效。 */
internal enum class PublicRewardHeaderTheme {
    /** 黄色页头 + 黄心抛洒。 */
    YELLOW,
    /** 红色页头 + 靶心抛洒。 */
    RED,
    /** 普通页头（今日蛋等），不播抛洒。 */
    DEFAULT,
}

/**
 * 刷题激励卡配置。图标、经验、金币、天数文案、页头标题/显隐/主题均可传入。
 * 出卡方组装这份数据即可，不再各自画 CheckIn / YellowBonus / Combo3。
 */
internal data class PublicRewardCardSpec(
    val iconAsset: String,
    val dayLabel: String,
    val xpDelta: Int,
    val coinsDelta: Int,
    val showYellowChip: Boolean = false,
    val headerVisible: Boolean = false,
    val headerTitle: String = "",
    val headerTheme: PublicRewardHeaderTheme? = null,
    /** 连对卡红色页头上的靶心倍率胶囊文案（如 1.5x / 2x）；空则不显示，页头沿用原样式。 */
    val multiplierLabel: String = "",
)

/**
 * 公共奖励卡：小鸡/小蓝鲸白卡 + 可选圆角页头，带进卡、出卡动效。
 * YELLOW 主题播黄心抛洒；RED 主题播靶心抛洒。页头在白卡后，重叠减少以露出完整标题。
 */
@Composable
internal fun PublicRewardCardOverlay(
    spec: PublicRewardCardSpec,
    reduceMotion: Boolean,
    onFinished: () -> Unit,
) {
    val context = LocalContext.current
    val semi = FontFamily(Font(R.font.noto_sans_sc_semibold, FontWeight.SemiBold))
    val ink = Color(0xFF0F172A)
    var phase by remember { mutableIntStateOf(0) }
    var playSpray by remember { mutableStateOf(false) }
    var sprayDone by remember { mutableStateOf(false) }
    val theme = if (spec.headerVisible) spec.headerTheme else null
    LaunchedEffect(spec, reduceMotion) {
        phase = 0
        playSpray = false
        sprayDone = false
        delay(if (reduceMotion) 40 else 200)
        phase = 1
        val shouldSpray = theme == PublicRewardHeaderTheme.YELLOW || theme == PublicRewardHeaderTheme.RED
        if (shouldSpray) {
            if (reduceMotion) {
                sprayDone = true
            } else {
                playSpray = true
                while (!sprayDone) delay(16)
            }
            delay(if (reduceMotion) 120 else if (theme == PublicRewardHeaderTheme.RED) 1000 else 600)
        } else {
            delay(if (reduceMotion) 120 else 600)
        }
        phase = 2
        delay(if (reduceMotion) 40 else 160)
        onFinished()
    }
    val enterMs = if (reduceMotion) 40 else 200
    val exitMs = if (reduceMotion) 40 else 160
    val offsetY by animateDpAsState(
        targetValue = when (phase) {
            0 -> 36.dp
            1 -> 0.dp
            else -> (-28).dp
        },
        animationSpec = tween(durationMillis = if (phase == 2) exitMs else enterMs),
        label = "public-reward-offset",
    )
    val alpha by animateFloatAsState(
        targetValue = if (phase == 2) 0f else 1f,
        animationSpec = tween(durationMillis = if (phase == 0) enterMs else exitMs),
        label = "public-reward-alpha",
    )
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val scale = min(maxWidth.value, 430f) / 390f
        fun d(v: Float) = (v * scale).dp
        fun spx(v: Float) = (v * scale).sp
        // 插画（dino 1024×1024）在 IO 线程解码，避免奖励卡出现时卡住主线程。
        var art by remember(spec.iconAsset) { mutableStateOf<ImageBitmap?>(null) }
        LaunchedEffect(spec.iconAsset) {
            art = withContext(Dispatchers.IO) {
                runCatching {
                    context.assets.open(spec.iconAsset).use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                }.getOrNull()
            }
        }
        if (playSpray && theme != null) {
            PublicRewardSpray(
                theme = theme,
                onFinished = {
                    playSpray = false
                    sprayDone = true
                },
            )
        }
        // 页头高 56；白卡上移重叠约 12，露出约 44，标题在露出区水平+视觉垂直居中。
        val headerHeight = 56f
        val overlap = if (spec.headerVisible) 12f else 0f
        val comboHeader = spec.headerVisible && theme != null && spec.multiplierLabel.isNotEmpty()
        if (comboHeader) {
            // Bridge：红色页头 326×180 r24 rgb(255,92,92)，白字标题 22 bold。
            // title 距页头上边缘 = 14；倍率胶囊与白卡间距须等于该值。
            // 胶囊 top 45、高约 24（图标 16 + 上下 pad 4×2）→ 底边 69；白卡 top = 69 + 14 = 83。
            val titleTop = 14f
            val badgeTop = 45f
            val badgeHeight = 24f
            val gapTitleToEdge = titleTop // 倍数与卡片间距 = title 距上边缘
            val cardTop = badgeTop + badgeHeight + gapTitleToEdge // 83
            Box(
                modifier = Modifier
                    .offset(y = offsetY)
                    .graphicsLayer { this.alpha = alpha }
                    .width(d(326f)),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(
                    Modifier
                        .width(d(326f))
                        .height(d(180f))
                        .clip(RoundedCornerShape(d(24f)))
                        .background(
                            when (theme) {
                                PublicRewardHeaderTheme.YELLOW -> Color(0xFFFEC632)
                                else -> Color(0xFFFF5C5C)
                            }
                        ),
                ) {
                    Text(
                        spec.headerTitle,
                        color = when (theme) {
                            PublicRewardHeaderTheme.YELLOW -> Color(0xFF111827)
                            else -> Color.White
                        },
                        fontFamily = semi,
                        fontWeight = FontWeight.Bold,
                        fontSize = spx(22f),
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = d(titleTop)),
                    )
                }
                Column(
                    Modifier.padding(top = d(cardTop)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    PublicRewardCardBody(
                        art = art,
                        iconAsset = spec.iconAsset,
                        dayLabel = spec.dayLabel,
                        xpDelta = spec.xpDelta,
                        coinsDelta = spec.coinsDelta,
                        showYellowChip = spec.showYellowChip,
                        d = { d(it) },
                        spx = { spx(it) },
                        ink = ink,
                        semi = semi,
                        cardWidth = 326f,
                        cornerRadius = 20f,
                        bordered = true,
                    )
                }
                var badgeArt by remember { mutableStateOf<ImageBitmap?>(null) }
                LaunchedEffect(Unit) {
                    badgeArt = withContext(Dispatchers.IO) {
                        runCatching {
                            context.assets.open("practice/target-badge.png").use { stream ->
                                BitmapFactory.decodeStream(stream)?.asImageBitmap()
                            }
                        }.getOrNull()
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = d(badgeTop))
                        .clip(RoundedCornerShape(999.dp))
                        .background(qlutchSurface())
                        .padding(horizontal = d(10f), vertical = d(4f)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(d(6f)),
                ) {
                    val badgeBitmap = badgeArt
                    if (badgeBitmap != null) {
                        Image(badgeBitmap, contentDescription = null, modifier = Modifier.size(d(16f)), contentScale = ContentScale.Fit)
                    }
                    Text(
                        spec.multiplierLabel,
                        color = Color(0xFFEF4444),
                        fontFamily = semi,
                        fontWeight = FontWeight.Bold,
                        fontSize = spx(13f),
                    )
                }
            }
            return@BoxWithConstraints
        }
        Box(
            modifier = Modifier
                .offset(y = offsetY)
                .graphicsLayer { this.alpha = alpha }
                .width(d(318f)),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (spec.headerVisible && theme != null) {
                val headerColor = when (theme) {
                    PublicRewardHeaderTheme.YELLOW -> Color(0xFFFEC632)
                    PublicRewardHeaderTheme.RED -> Color(0xFFFF5A5A)
                    PublicRewardHeaderTheme.DEFAULT -> Color(0xFFE2E8F0)
                }
                Box(
                    Modifier
                        .width(d(318f))
                        .height(d(headerHeight))
                        .clip(RoundedCornerShape(d(24f)))
                        .background(headerColor),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        Modifier
                            .width(d(318f))
                            .height(d(headerHeight - overlap)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            spec.headerTitle,
                            color = cn.com.qlutch.app.ui.qlutchInk(Color(0xFF111827)),
                            fontFamily = semi,
                            fontSize = spx(18f),
                        )
                    }
                }
            }
            Column(
                Modifier.padding(top = if (spec.headerVisible) d(headerHeight - overlap) else d(0f)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PublicRewardCardBody(
                    art = art,
                    iconAsset = spec.iconAsset,
                    dayLabel = spec.dayLabel,
                    xpDelta = spec.xpDelta,
                    coinsDelta = spec.coinsDelta,
                    showYellowChip = spec.showYellowChip,
                    d = { d(it) },
                    spx = { spx(it) },
                    ink = ink,
                    semi = semi,
                )
            }
        }
    }
}

/** 小鸡或小蓝鲸插画。今日蛋和连命中不是这两张。 */
internal fun isStreakRewardArt(iconAsset: String): Boolean {
    val name = iconAsset.substringAfterLast('/')
    return name == "chick.png" || name == "whale.png"
}

/**
 * 插画槽高度。槽底到下一行的布局间距收进这个高度，使可见插画底部到正文的空白接近附件1。
 * 只裁插画框底部的白边，不改插画文件。未知素材保持原来的 148 + 8。
 */
internal fun rewardArtSlotHeight(iconAsset: String): Float {
    val name = iconAsset.substringAfterLast('/')
    val visibleBottom = when (name) {
        "chick.png" -> 122.1f
        "whale.png" -> 105.24f
        "dino-egg.png" -> 140.2f
        "octopus.png" -> 125.6f
        "demon.png" -> 148f
        else -> return 156f
    }
    return visibleBottom + 6f
}

@Composable
private fun PublicRewardCardBody(
    art: ImageBitmap?,
    iconAsset: String,
    dayLabel: String,
    xpDelta: Int,
    coinsDelta: Int,
    showYellowChip: Boolean,
    d: (Float) -> androidx.compose.ui.unit.Dp,
    spx: (Float) -> androidx.compose.ui.unit.TextUnit,
    ink: Color,
    semi: FontFamily,
    cardWidth: Float = 318f,
    cornerRadius: Float = 18f,
    bordered: Boolean = false,
) {
    val shape = RoundedCornerShape(d(cornerRadius))
    val streakCard = isStreakRewardArt(iconAsset)
    val artSlotHeight = rewardArtSlotHeight(iconAsset)
    Column(
        Modifier
            .width(d(cardWidth))
            .then(
                if (streakCard) {
                    Modifier.shadow(
                        elevation = d(8f),
                        shape = shape,
                        clip = false,
                        ambientColor = Color(0x14000000),
                        spotColor = Color(0x1F000000),
                    )
                } else {
                    Modifier
                }
            )
            .then(
                when {
                    streakCard -> Modifier.border(d(1f), qlutchBorder(Color(0xFFECECEC)), shape)
                    bordered -> Modifier.border(d(1f), qlutchBorder(Color(0xFFE0E5F2)), shape)
                    else -> Modifier
                }
            )
            .clip(shape)
            .background(qlutchSurface())
            .padding(d(14f)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (art != null) {
            Box(
                modifier = Modifier
                    .width(d(148f))
                    .height(d(artSlotHeight))
                    .clipToBounds(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Image(art, contentDescription = null, modifier = Modifier.size(d(148f)), contentScale = ContentScale.Fit)
            }
        }
        if (dayLabel.isNotEmpty()) {
            Text(dayLabel, color = qlutchInk(ink), fontFamily = semi, fontSize = spx(28f))
            Spacer(Modifier.height(d(13f)))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(d(8f))) {
            if (xpDelta != 0) {
                Text(
                    "+" + xpDelta + " 经验",
                    color = ink,
                    fontFamily = semi,
                    fontSize = spx(13f),
                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(Color(0xFFDCF5EC)).padding(horizontal = d(12f), vertical = d(6f)),
                )
            }
            if (coinsDelta != 0) {
                Text(
                    "+" + coinsDelta + " 金币",
                    color = ink,
                    fontFamily = semi,
                    fontSize = spx(13f),
                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(Color(0xFFFFF6DB)).padding(horizontal = d(12f), vertical = d(6f)),
                )
            }
            if (showYellowChip) {
                Text(
                    "+1 黄心",
                    color = ink,
                    fontFamily = semi,
                    fontSize = spx(13f),
                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(Color(0xFFFFECF2)).padding(horizontal = d(12f), vertical = d(6f)),
                )
            }
        }
    }
}

@Composable
private fun PublicRewardSpray(
    theme: PublicRewardHeaderTheme,
    onFinished: () -> Unit,
) {
    val context = LocalContext.current
    val folder = when (theme) {
        PublicRewardHeaderTheme.YELLOW -> "practice/motions/yellow-heart"
        PublicRewardHeaderTheme.RED -> "practice/motions/bullseye"
        PublicRewardHeaderTheme.DEFAULT -> "practice/motions/bullseye"
    }
    // 25 帧 390×844 全屏序列在 IO 线程解码；原先在组合期主线程同步解码，连对奖励出现时会明显卡顿。
    var frames by remember(theme) { mutableStateOf<List<ImageBitmap>?>(null) }
    LaunchedEffect(theme) {
        val decoded = withContext(Dispatchers.IO) {
            (1..25).mapNotNull { index ->
                val name = "f-%02d.png".format(index)
                runCatching {
                    context.assets.open("$folder/$name").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
                }.getOrNull()
            }
        }
        if (decoded.isEmpty()) onFinished()
        frames = decoded
    }
    val loaded = frames
    if (loaded.isNullOrEmpty()) return
    var index by remember(theme) { mutableIntStateOf(0) }
    LaunchedEffect(theme, loaded) {
        while (index < loaded.lastIndex) {
            delay(40)
            index += 1
        }
        delay(40)
        onFinished()
    }
    val frame = loaded[index.coerceIn(0, loaded.lastIndex)]
    // 靶心/黄心抛洒帧为 390×844 全屏序列；收进 220 方框会被卡片挡住且几乎看不见。
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Image(
            frame,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillWidth,
            alignment = Alignment.TopCenter,
        )
    }
}

/** 刷题场景把服务端奖励信号组装成公共卡配置。 */
internal object PublicRewardCardFactory {
    /** 连命中档：3/5/10/15/20/25/30/35。不再包含 2 连。 */
    fun comboBreakpoint(combo: Int): Boolean = when (combo) {
        3, 5, 10, 15, 20, 25, 30, 35 -> true
        else -> false
    }

    fun comboMultiplierLabel(combo: Int): String? = when {
        combo >= 35 -> "5x"
        combo >= 30 -> "4.5x"
        combo >= 25 -> "4x"
        combo >= 20 -> "3.5x"
        combo >= 15 -> "3x"
        combo >= 10 -> "2.5x"
        combo >= 5 -> "2x"
        combo >= 3 -> "1.5x"
        else -> null
    }

    private fun comboIcon(combo: Int): String =
        if (combo <= 10) "practice/octopus.png" else "practice/demon.png"

    private fun streakIcon(streakDayCount: Int?): String =
        if ((streakDayCount ?: 0) >= 2) "practice/whale.png" else "practice/chick.png"

    private fun streakDayLabel(streakDayCount: Int?): String =
        if ((streakDayCount ?: 0) >= 2) "+" + streakDayCount + " 天" else "+1 天"

    private fun streakHeaderTitle(streakDayCount: Int?): String =
        if ((streakDayCount ?: 0) >= 2) "连续打卡" else "今日打卡"

    fun fromPracticeSignals(
        combo: Int,
        yellowDropped: Boolean,
        checkIn: Boolean,
        eggDropped: Boolean = false,
        xpDelta: Int,
        coinsDelta: Int,
        streakDayCount: Int?,
        dayTextAlreadyShown: Boolean = false,
    ): PublicRewardCardSpec? {
        val showEgg = eggDropped
        val showCombo = !showEgg && comboBreakpoint(combo)
        // 调用方只在答对时调用。没有今日蛋、也没有连命中档时，普通答对出小鸡或小蓝鲸。
        // 黄心只决定叠层和页头，不决定是否出打卡卡。
        val showCheckIn = !showEgg && !showCombo
        if (!showEgg && !showCombo && !showCheckIn) return null

        val headerTheme = when {
            yellowDropped -> PublicRewardHeaderTheme.YELLOW
            showCombo -> PublicRewardHeaderTheme.RED
            showEgg -> PublicRewardHeaderTheme.DEFAULT
            else -> null
        }
        val multiplier = if (showCombo) comboMultiplierLabel(combo).orEmpty() else ""

        return when {
            showEgg -> PublicRewardCardSpec(
                iconAsset = "practice/dino-egg.png",
                dayLabel = "+1 颗",
                xpDelta = xpDelta,
                coinsDelta = coinsDelta,
                showYellowChip = yellowDropped,
                headerVisible = true,
                headerTitle = "今日蛋",
                headerTheme = headerTheme ?: PublicRewardHeaderTheme.DEFAULT,
                multiplierLabel = "",
            )
            showCombo -> PublicRewardCardSpec(
                iconAsset = comboIcon(combo),
                dayLabel = "",
                xpDelta = xpDelta,
                coinsDelta = coinsDelta,
                showYellowChip = yellowDropped,
                headerVisible = true,
                headerTitle = combo.toString() + "连命中",
                headerTheme = headerTheme ?: PublicRewardHeaderTheme.RED,
                multiplierLabel = multiplier,
            )
            else -> PublicRewardCardSpec(
                iconAsset = streakIcon(streakDayCount),
                dayLabel = if (dayTextAlreadyShown) "回答正确" else streakDayLabel(streakDayCount),
                xpDelta = xpDelta,
                coinsDelta = coinsDelta,
                showYellowChip = yellowDropped,
                headerVisible = yellowDropped,
                headerTitle = if (yellowDropped) streakHeaderTitle(streakDayCount) else "",
                headerTheme = headerTheme,
                multiplierLabel = "",
            )
        }
    }
}
