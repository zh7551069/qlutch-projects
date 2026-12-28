package cn.com.qlutch.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.com.qlutch.app.R

/**
 * 题卡公共组件：题干、竖排答题项，以及下方提示 / 显示答案 / 讲解等按钮。
 * 答题卡页面和分步课程练习题卡共用。求助好友由页面自行决定是否传入 tools。
 * 内部样式以答题卡题干与答题项为准，不按某一切片 Bridge 改写。
 */
internal enum class PublicQuestionToolsLayout {
    /** 课程练习：一行三个按钮。 */
    SingleRow,
    /** 答题卡：两行，每行两个。 */
    TwoByTwo,
}

internal data class PublicQuestionOptionUi(
    val id: String,
    val text: String,
    val letter: Char? = null,
    val background: Color,
    val contentColor: Color,
    val enabled: Boolean = true,
    val alpha: Float = 1f,
    val showCorrectMark: Boolean = false,
    val showWrongMark: Boolean = false,
    val isTrueFalse: Boolean = false,
    val trueFalseCenter: Boolean = false,
    val trueFalseIsTrue: Boolean = false,
)

internal data class PublicQuestionToolUi(
    val id: String,
    val label: String,
    val icon: ImageBitmap? = null,
    val active: Boolean = false,
    val muted: Boolean = false,
    val enabled: Boolean = true,
)

private val questionInk = Color(0xFF20244A)
private val questionMuted = Color(0xFF9298BC)
private val questionLine = Color(0xFFE4E8F5)
private val questionTheme = Color(0xFF6C5CE7)
private val questionSoft = Color(0xFFEFEBFF)
private val questionSemi = FontFamily(Font(R.font.noto_sans_sc_semibold, FontWeight.SemiBold))
private val questionRegular = FontFamily(Font(R.font.noto_sans_sc_regular))
private val questionMedium = FontFamily(Font(R.font.noto_sans_sc_medium, FontWeight.Medium))

/** 答题卡选项默认底色，课程练习复用同一套。 */
internal object PublicQuestionTone {
    val optionBg = Color(0xFFF3F1FA)
    val correctBg = Color(0xFFD9F7EF)
    val wrongBg = Color(0xFFFFE8E8)
    val brandSoft = Color(0xFFE4DEFF)
    val ink = questionInk
    val correct = Color(0xFF10B981)
    val wrong = Color(0xFFEF4444)
    val trueFalseInk = Color(0xFF5B5F7A)
    val trueFalseLeading = Color(0xFF6D72A0)
}

@Composable
internal fun PublicQuestionCardBody(
    stem: String,
    options: List<PublicQuestionOptionUi>,
    tools: List<PublicQuestionToolUi>,
    scale: Float,
    modifier: Modifier = Modifier,
    hintText: String? = null,
    toolsLayout: PublicQuestionToolsLayout = PublicQuestionToolsLayout.SingleRow,
    compact: Boolean = false,
    /** 题干前的题型徽章。null 或空串时不显示。答题卡页面不传。 */
    typeBadge: String? = null,
    typeBadgeColor: Color = questionTheme,
    onOptionClick: (String) -> Unit,
    onToolClick: (String) -> Unit,
) {
    val d = { px: Float -> designDp(px, scale) }
    Column(
        modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) d(4f) else d(12f)),
    ) {
        if (!typeBadge.isNullOrBlank()) {
            Text(
                typeBadge,
                color = Color.White,
                fontFamily = questionSemi,
                fontSize = (11f * scale).sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(d(6f)))
                    .background(typeBadgeColor)
                    .padding(horizontal = d(8f), vertical = d(3f)),
            )
        }
        Text(
            stem,
            color = qlutchInk(questionInk),
            fontFamily = questionSemi,
            fontSize = (20f * scale).sp,
        )
        if (!hintText.isNullOrBlank()) {
            Text(hintText, color = qlutchMuted(questionMuted), fontFamily = questionRegular, fontSize = (14f * scale).sp)
        }
        options.forEach { option ->
            PublicQuestionOptionRow(option = option, scale = scale, onClick = { onOptionClick(option.id) })
        }
        if (tools.isNotEmpty()) {
            when (toolsLayout) {
                PublicQuestionToolsLayout.SingleRow -> {
                    Row(
                        Modifier.fillMaxWidth().padding(top = if (compact) 0.dp else d(4f)),
                        horizontalArrangement = Arrangement.spacedBy(d(8f)),
                    ) {
                        tools.forEach { tool ->
                            PublicQuestionToolChip(
                                tool = tool,
                                scale = scale,
                                modifier = Modifier.weight(1f),
                                onClick = { onToolClick(tool.id) },
                            )
                        }
                    }
                }
                PublicQuestionToolsLayout.TwoByTwo -> {
                    Column(
                        Modifier.fillMaxWidth().padding(top = if (compact) 0.dp else d(4f)),
                        verticalArrangement = Arrangement.spacedBy(if (compact) d(6f) else d(10f)),
                    ) {
                        tools.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(d(10f))) {
                                row.forEach { tool ->
                                    PublicQuestionToolChip(
                                        tool = tool,
                                        scale = scale,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onToolClick(tool.id) },
                                    )
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PublicQuestionOptionRow(
    option: PublicQuestionOptionUi,
    scale: Float,
    onClick: () -> Unit,
) {
    val d = { px: Float -> designDp(px, scale) }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = d(64f))
            .clip(RoundedCornerShape(d(16f)))
            .background(option.background)
            .then(if (option.enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .alpha(option.alpha)
            .padding(horizontal = d(16f), vertical = d(14f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (option.isTrueFalse && option.trueFalseCenter) Arrangement.Center else Arrangement.spacedBy(d(12f)),
    ) {
        if (option.isTrueFalse) {
            Canvas(Modifier.size(d(18f))) {
                val leading = PublicQuestionTone.trueFalseLeading
                if (option.trueFalseIsTrue) {
                    val w = size.width
                    val h = size.height
                    val path = Path().apply {
                        moveTo(w * 0.12f, h * 0.52f)
                        lineTo(w * 0.40f, h * 0.78f)
                        lineTo(w * 0.88f, h * 0.22f)
                    }
                    drawPath(path, leading, style = Stroke(width = size.width * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                } else {
                    drawLine(leading, Offset(size.width * 0.18f, size.height * 0.18f), Offset(size.width * 0.82f, size.height * 0.82f), strokeWidth = size.width * 0.12f, cap = StrokeCap.Round)
                    drawLine(leading, Offset(size.width * 0.82f, size.height * 0.18f), Offset(size.width * 0.18f, size.height * 0.82f), strokeWidth = size.width * 0.12f, cap = StrokeCap.Round)
                }
            }
            Text(option.text, color = PublicQuestionTone.trueFalseInk, fontFamily = questionSemi, fontSize = (16f * scale).sp)
            if (!option.trueFalseCenter) {
                Spacer(Modifier.weight(1f))
                if (option.showCorrectMark) PublicQuestionVerdictMark(correct = true, size = d(24f))
                else if (option.showWrongMark) PublicQuestionVerdictMark(correct = false, size = d(24f))
            }
        } else {
            if (option.letter != null) {
                Text(option.letter.toString(), color = option.contentColor, fontFamily = questionSemi, fontSize = (15f * scale).sp)
            }
            Text(option.text, color = option.contentColor, fontFamily = questionRegular, fontSize = (14f * scale).sp, modifier = Modifier.weight(1f))
            if (option.showCorrectMark) PublicQuestionVerdictMark(correct = true, size = d(24f))
            else if (option.showWrongMark) PublicQuestionVerdictMark(correct = false, size = d(24f))
        }
    }
}

@Composable
private fun PublicQuestionToolChip(
    tool: PublicQuestionToolUi,
    scale: Float,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val d = { px: Float -> designDp(px, scale) }
    val active = tool.active
    Row(
        modifier
            .height(d(44f))
            .clip(RoundedCornerShape(999.dp))
            .alpha(if (tool.muted) 0.4f else 1f)
            .background(if (active) questionSoft else qlutchSurface())
            .border(d(1.5f), if (active) questionTheme else qlutchBorder(questionLine), RoundedCornerShape(999.dp))
            .clickable(enabled = tool.enabled, onClick = onClick)
            .padding(horizontal = d(10f)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (tool.icon != null) {
            Image(tool.icon, contentDescription = null, modifier = Modifier.size(d(18f)), contentScale = ContentScale.Fit)
            Spacer(Modifier.width(d(4f)))
        }
        Text(
            tool.label,
            color = if (active) questionTheme else qlutchInk(questionInk),
            fontFamily = questionMedium,
            fontSize = (13f * scale).sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun PublicQuestionVerdictMark(correct: Boolean, size: Dp) {
    val fg = if (correct) PublicQuestionTone.correct else PublicQuestionTone.wrong
    Box(Modifier.size(size).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface()), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size * 0.375f)) {
            val strokeW = size.toPx() * 0.06f
            if (correct) {
                val w = this.size.width
                val h = this.size.height
                val path = Path().apply {
                    moveTo(w * 0.12f, h * 0.52f)
                    lineTo(w * 0.40f, h * 0.78f)
                    lineTo(w * 0.88f, h * 0.22f)
                }
                drawPath(path, fg, style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
            } else {
                val w = this.size.width
                val h = this.size.height
                drawLine(fg, Offset(w * 0.18f, h * 0.18f), Offset(w * 0.82f, h * 0.82f), strokeWidth = strokeW, cap = StrokeCap.Round)
                drawLine(fg, Offset(w * 0.82f, h * 0.18f), Offset(w * 0.18f, h * 0.82f), strokeWidth = strokeW, cap = StrokeCap.Round)
            }
        }
    }
}
