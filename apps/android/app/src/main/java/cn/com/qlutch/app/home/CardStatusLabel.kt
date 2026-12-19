package cn.com.qlutch.app.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.R
import cn.com.qlutch.app.ui.PhosphorIcon
import cn.com.qlutch.app.ui.drawPhosphor

/**
 * 题卡状态标签（模块组件 · 答题页）。
 *
 * 调用方只传一个 [CardStatus]，组件按内部状态表切换图标、中文和颜色。
 * 以后新增状态只在 [CardStatus] 加一项，并在 [cardStatusStyle] 的表里补一行。
 *
 * 五状态的图标、中文和颜色取设计师 2026-12-19 色值预览
 * （答题卡状态色值-五状态对照-预览）。图标均为 Phosphor Regular，颜色同时用于图标和文字。
 */
internal enum class CardStatus {
    /** New */
    New,
    /** Learning */
    Learning,
    /** Mastered */
    Mastered,
    /** Retry */
    Retry,
    /** Forgotten */
    Forgotten,
}

internal data class CardStatusStyle(
    val label: String,
    val icon: PhosphorIcon,
    val color: Color,
)

/** 状态表：状态值 → 中文、图标、颜色。 */
internal fun cardStatusStyle(status: CardStatus): CardStatusStyle = when (status) {
    CardStatus.New -> CardStatusStyle("新题", PhosphorIcon.Plant, Color(0xFF00BFA6))
    CardStatus.Learning -> CardStatusStyle("学习中", PhosphorIcon.GraduationCap, Color(0xFF6C5CE7))
    CardStatus.Mastered -> CardStatusStyle("已掌握", PhosphorIcon.Trophy, Color(0xFF279B52))
    CardStatus.Retry -> CardStatusStyle("重做", PhosphorIcon.ArrowsCounterClockwise, Color(0xFFFF6B4A))
    CardStatus.Forgotten -> CardStatusStyle("已遗忘", PhosphorIcon.ClockCounterClockwise, Color(0xFF737783))
}

/**
 * 答题页现有阶段文字 → 学习状态。
 * 只有「新题」「重做」能对上；「翻看」「阅题」是答题过程阶段，没有对应的学习状态，返回 null，由页面保持原文字。
 */
internal fun cardStatusForExistingBadge(badge: String): CardStatus? = when (badge) {
    "新题" -> CardStatus.New
    "重做" -> CardStatus.Retry
    else -> null
}

private val cardStatusSemi = FontFamily(Font(R.font.noto_sans_sc_semibold, FontWeight.SemiBold))

/** 题卡状态标签：图标 + 中文，同色。尺寸按 390 稿，[scale] 为页面的 min(宽, 430) / 390。 */
@Composable
internal fun CardStatusLabel(
    status: CardStatus,
    scale: Float,
    modifier: Modifier = Modifier,
) {
    val style = cardStatusStyle(status)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((4f * scale).dp),
    ) {
        Canvas(Modifier.size((16f * scale).dp)) { drawPhosphor(style.icon, style.color) }
        Text(
            style.label,
            color = style.color,
            fontFamily = cardStatusSemi,
            fontSize = (13f * scale).sp,
        )
    }
}

