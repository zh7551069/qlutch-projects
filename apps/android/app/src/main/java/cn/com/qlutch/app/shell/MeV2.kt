package cn.com.qlutch.app.shell

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.em
import cn.com.qlutch.app.ui.phosphorOutline

/**
 * 「我的」二三级页（figma 我的首页 15-31）的 390 设计稿常量。
 * 缩放沿用 [meDesignDp]（min(宽度,430)/390），与 MeDynamicSpec 同一体系。
 */
internal object MeV2Spec {
    const val pageInset = 16
    const val navHeight = 56
    const val navButton = 40
    const val navRadius = 20
    const val cardRadius = 20
    const val planRadius = 24
    const val rowHeight = 65
    const val iconCircle = 36
    const val iconRadius = 18
    const val iconGlyph = 18
    const val toggleW = 48
    const val toggleH = 28
    const val toggleKnob = 24
    const val radioSize = 22
    const val buttonHeight = 52
    const val buttonRadius = 26
    const val inputHeight = 48
    const val inputRadius = 16
    const val clearDot = 18

    const val navTitleFont = 17
    const val navTitleLine = 22
    const val rowTitleFont = 16
    const val rowTitleLine = 22
    const val rowValueFont = 12
    const val rowValueLine = 16
    const val groupLabelFont = 14
    const val groupLabelLine = 20
    const val bigTitleFont = 26
    const val bigTitleLine = 38
    const val sectionFont = 17
    const val sectionLine = 22
    const val bodyFont = 15
    const val bodyLine = 22
    const val noteFont = 14
    const val noteLine = 20
    const val infoKeyFont = 15
    const val infoKeyLine = 22
    const val infoValueFont = 14
    const val infoValueLine = 20
}

internal object MeV2Tone {
    val iconCircle = Color(0xFFF4F6FB)
    val toggleOn = Color(0xFF00BFA6)
    val toggleOff = Color(0xFFE4E8F5)
    val radioIdle = Color(0xFFC5CAD8)
    val buttonDisabled = Color(0xFF8B93B0)
    val danger = Color(0xFFE23B2F)
    val warnCircle = Color(0xFFFFF0EB)
    val navy = Color(0xFF0F172A)
    val success = Color(0xFF00BFA6)
    val fieldBg = Color(0xFFF4F6FB)
    val fieldBorder = Color(0xFFE4E8F5)
    val placeholder = Color(0xFF9298BC)
    val divider = Color(0xFFE4E8F5)
    val bannerBadgeBg = Color(0xFF238240)

    /** 01/02 稿次级描边与胶囊底（活动页 rgb(225,232,240) 系）。 */
    val pillLine = Color(0xFFE1E8F0)
    val mintChip = Color(0xFFE4FAF5)
    val starPurple = Color(0xFF5B4BDB)
    val badgeLavender = Color(0xFFEEE0FF)
    val heartRed = Color(0xFFE11D48)
    val feedTime = Color(0xFF64748B)
    val noticeTime = Color(0xFF9298BC)
    val classmates = Color(0xFF3B6BFF)
    val schoolBadgeBg = Color(0xFFEFE7FF)
    val googleBlue = Color(0xFF4285F4)
    val appleBlack = Color(0xFF111111)

    /** 方案卡青→蓝渐变（15 稿截图目测，spec 未落值）。 */
    val planStart = Color(0xFF3FD9F2)
    val planEnd = Color(0xFF2A7EFF)

    /** 联赛/邀请紫渐变（截图目测，与邀请卡 MeDynamicTone 同系）。 */
    val bannerStart = Color(0xFF3B1FA0)
    val bannerMid = Color(0xFF6C5CE7)
    val bannerEnd = Color(0xFFA45CFF)
}

/** 390 设计稿文字样式（仅本模块二三级页用，动态 tab 沿用 MeDynamicType）。 */
internal object MeV2Type {
    fun navTitle(w: Float) = meStyle(meSc, FontWeight.Bold, MeV2Spec.navTitleFont, MeV2Spec.navTitleLine, ShellTone.ink, w)
    fun rowTitle(w: Float) = meStyle(meSc, FontWeight.Bold, MeV2Spec.rowTitleFont, MeV2Spec.rowTitleLine, ShellTone.ink, w)
    fun rowValue(w: Float) = meStyle(meSc, FontWeight.Normal, MeV2Spec.rowValueFont, MeV2Spec.rowValueLine, ShellTone.muted, w)
    fun groupLabel(w: Float) = meStyle(meSc, FontWeight.Bold, MeV2Spec.groupLabelFont, MeV2Spec.groupLabelLine, ShellTone.ink, w)
    fun bigTitle(w: Float) = meStyle(meSc, FontWeight.Bold, MeV2Spec.bigTitleFont, MeV2Spec.bigTitleLine, ShellTone.ink, w, -0.03f)
    fun section(w: Float) = meStyle(meSc, FontWeight.Bold, MeV2Spec.sectionFont, MeV2Spec.sectionLine, ShellTone.ink, w)
    fun body(w: Float) = meStyle(meSc, FontWeight.Normal, MeV2Spec.bodyFont, MeV2Spec.bodyLine, ShellTone.muted, w)
    fun note(w: Float) = meStyle(meSc, FontWeight.Normal, MeV2Spec.noteFont, MeV2Spec.noteLine, ShellTone.muted, w)
    fun button(w: Float) = meStyle(meSc, FontWeight.Bold, 16, 22, Color.White, w)
    fun infoKey(w: Float) = meStyle(meSc, FontWeight.Bold, MeV2Spec.infoKeyFont, MeV2Spec.infoKeyLine, ShellTone.ink, w)
    fun infoValue(w: Float) = meStyle(meSc, FontWeight.Normal, MeV2Spec.infoValueFont, MeV2Spec.infoValueLine, ShellTone.muted, w)
    fun inputText(w: Float) = meStyle(meSc, FontWeight.Normal, 16, 22, ShellTone.ink, w)
    fun inputHint(w: Float) = meStyle(meSc, FontWeight.Normal, 16, 22, MeV2Tone.placeholder, w)

    /** 输入框内的只读值（修改邮箱的当前地址等，灰紫弱化）。 */
    fun inputValue(w: Float) = meStyle(meSc, FontWeight.Normal, 16, 22, ShellTone.muted, w)

    /** 搜索胶囊 44：值 15/20 深色、占位 14/20 浅灰紫。 */
    fun searchText(w: Float) = meStyle(meSc, FontWeight.Normal, 15, 20, ShellTone.ink, w)
    fun searchHint(w: Float) = meStyle(meSc, FontWeight.Normal, 14, 20, MeV2Tone.placeholder, w)

    /** 卡片副文（13/18）与最小注（12/16、11/15）。 */
    fun cardSub(w: Float) = meStyle(meSc, FontWeight.Normal, 13, 18, ShellTone.muted, w)
    fun noteSm(w: Float) = meStyle(meSc, FontWeight.Normal, 12, 16, ShellTone.muted, w)
    fun tinyInk(w: Float) = meStyle(meSc, FontWeight.Normal, 11, 15, ShellTone.ink, w)
    fun authorNote(w: Float) = meStyle(meSc, FontWeight.Normal, 12, 18, ShellTone.muted, w)

    /** 动态记录 feed（01 稿）：姓名 15/21、时间 13/15、成就文案 20 medium。 */
    fun feedName(w: Float) = meStyle(meSc, FontWeight.Bold, 15, 21, ShellTone.ink, w)
    fun feedTime(w: Float) = meStyle(meSc, FontWeight.Normal, 13, 15, MeV2Tone.feedTime, w)
    fun feedTitle(w: Float) = meStyle(meSc, FontWeight.Medium, 20, 22, ShellTone.ink, w)

    /** 通知页（06 稿）：正文 15/21、说明 13/18、时间 12/16。 */
    fun noticeName(w: Float) = meStyle(meSc, FontWeight.Bold, 15, 21, ShellTone.ink, w)
    fun noticeRest(w: Float) = meStyle(meSc, FontWeight.Normal, 15, 21, ShellTone.ink, w)
    fun noticeNote(w: Float) = meStyle(meSc, FontWeight.Normal, 13, 18, ShellTone.muted, w)
    fun noticeTime(w: Float) = meStyle(meSc, FontWeight.Normal, 12, 16, MeV2Tone.noticeTime, w)

    /** 表单标签 13 bold 灰、学校空态 20/24。 */
    fun labelSm(w: Float) = meStyle(meSc, FontWeight.Bold, 13, 18, ShellTone.muted, w)
    fun emptyTitle(w: Float) = meStyle(meSc, FontWeight.Bold, 20, 24, ShellTone.ink, w)
    fun hotPill(w: Float) = meStyle(meSc, FontWeight.Bold, 14, 20, ShellTone.ink, w)

    /** 方案卡（15 稿）：深墨文字体系。 */
    fun planKicker(w: Float) = meStyle(meSc, FontWeight.Bold, 13, 18, MeV2Tone.navy, w)
    fun planTitle(w: Float) = meStyle(meSc, FontWeight.Bold, 42, 46, MeV2Tone.navy, w, -0.03f)
    fun planLine(w: Float) = meStyle(meSc, FontWeight.Normal, 14, 20, MeV2Tone.navy, w)
}

/** figma 源图标绘制：phosphorOutline 解析 d 串，stroke 宽随缩放，phosphor 系 evenodd 填充。 */
internal fun DrawScope.meIconDraw(icon: MeIcon, tint: Color, size: Size) {
    val parts = meIconSpecs[icon] ?: return
    for (part in parts) {
        if (part.vw <= 0f || part.vh <= 0f) continue
        val sx = size.width / part.vw
        val sy = size.height / part.vh
        val path = phosphorOutline(part.path, sx, sy)
        if (part.fill) {
            path.fillType = PathFillType.EvenOdd
            drawPath(path, tint)
        } else {
            val stroke = (part.stroke ?: 1.5f) * ((sx + sy) / 2f)
            drawPath(path, tint, style = Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
    }
}

@Composable
internal fun MeIconMark(icon: MeIcon, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        meIconDraw(icon, tint, size)
    }
}

/** 二级页导航：56 高，左 40×40 r20 浅灰圆返回钮（figma 18px 左箭头），标题整宽居中。 */
@Composable
internal fun MeNavBar(title: String, contentWidthDp: Float, onBack: () -> Unit) {
    fun px(d: Float) = meDesignDp(d, contentWidthDp).dp
    Row(
        Modifier
            .fillMaxWidth()
            .height(px(MeV2Spec.navHeight.toFloat()))
            .padding(horizontal = px(MeV2Spec.pageInset.toFloat())),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            rememberQuietClick(onBack)
                .requiredSize(px(MeV2Spec.navButton.toFloat()))
                .clip(RoundedCornerShape(px(MeV2Spec.navRadius.toFloat())))
                .background(MeV2Tone.iconCircle),
            contentAlignment = Alignment.Center,
        ) {
            MeIconMark(MeIcon.NavBack, ShellTone.ink, Modifier.size(px(MeV2Spec.iconGlyph.toFloat())))
        }
        Text(
            title,
            style = MeV2Type.navTitle(contentWidthDp),
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.requiredSize(px(MeV2Spec.navButton.toFloat())))
    }
}

/** 白卡容器：r20（方案卡 r24 由参数控制）+ 微阴影 0 1px 0 rgba(15,23,42,0.03)。 */
@Composable
internal fun MeCard(
    contentWidthDp: Float,
    modifier: Modifier = Modifier,
    radius: Float = MeV2Spec.cardRadius.toFloat(),
    content: @Composable () -> Unit,
) {
    fun px(d: Float) = meDesignDp(d, contentWidthDp).dp
    val shape = RoundedCornerShape(px(radius))
    Box(
        modifier
            .dropShadow(shape, Shadow(radius = 0.dp, spread = 0.dp, offset = DpOffset(0.dp, px(1f)), color = Color(0x080F172A)))
            .clip(shape)
            .background(Color.White),
    ) { content() }
}

internal enum class MeTrailing { Chevron, Value, Toggle, Danger, None }

internal class MeRowData(
    val icon: MeIcon? = null,
    val title: String,
    val subtitle: String? = null,
    val value: String? = null,
    val trailing: MeTrailing = MeTrailing.Chevron,
    val checked: Boolean = false,
    val onToggle: ((Boolean) -> Unit)? = null,
    val onClick: (() -> Unit)? = null,
    val iconTint: Color = ShellTone.ink,
    val iconCircleBg: Color = MeV2Tone.iconCircle,
    val danger: Boolean = false,
)

/** 设置行：36 图标圆 + 16 bold 标题（+12 灰副标/值）+ 右侧 chevron/值/开关，65 行高。 */
@Composable
internal fun MeSettingRow(
    row: MeRowData,
    contentWidthDp: Float,
    showDivider: Boolean,
) {
    fun px(d: Float) = meDesignDp(d, contentWidthDp).dp
    val clickable = row.onClick != null || row.onToggle != null
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (clickable) Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { row.onClick?.invoke() },
            ) else Modifier)
            .height(px(MeV2Spec.rowHeight.toFloat()))
            .padding(horizontal = px(MeV2Spec.pageInset.toFloat())),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (row.icon != null) {
            Box(
                Modifier
                    .requiredSize(px(MeV2Spec.iconCircle.toFloat()))
                    .clip(RoundedCornerShape(px(MeV2Spec.iconRadius.toFloat())))
                    .background(row.iconCircleBg),
                contentAlignment = Alignment.Center,
            ) {
                MeIconMark(row.icon, row.iconTint, Modifier.size(px(MeV2Spec.iconGlyph.toFloat())))
            }
            Spacer(Modifier.requiredSize(px(14f)))
        }
        Column(Modifier.weight(1f)) {
            Text(row.title, style = MeV2Type.rowTitle(contentWidthDp), color = if (row.danger) ShellTone.ink else ShellTone.ink)
            if (!row.subtitle.isNullOrEmpty()) {
                Text(row.subtitle, style = MeV2Type.rowValue(contentWidthDp))
            }
        }
        when (row.trailing) {
            MeTrailing.Chevron -> MeIconMark(MeIcon.Chevron, ShellTone.ink, Modifier.size(px(14f), px(16f)))
            MeTrailing.Value -> if (!row.value.isNullOrEmpty()) Text(row.value, style = MeV2Type.rowValue(contentWidthDp))
            MeTrailing.Toggle -> MeToggle(row.checked, { row.onToggle?.invoke(it) }, contentWidthDp)
            MeTrailing.None, MeTrailing.Danger -> Unit
        }
    }
    if (showDivider) {
        Box(
            Modifier
                .padding(horizontal = px(MeV2Spec.pageInset.toFloat()))
                .fillMaxWidth()
                .height(px(1f))
                .background(MeV2Tone.divider),
        )
    }
}

/** 开关 48×28 r14：开=teal，关=灰，白色滑块带投影。 */
@Composable
internal fun MeToggle(on: Boolean, onChange: (Boolean) -> Unit, contentWidthDp: Float) {
    fun px(d: Float) = meDesignDp(d, contentWidthDp).dp
    Box(
        Modifier
            .requiredSize(px(MeV2Spec.toggleW.toFloat()), px(MeV2Spec.toggleH.toFloat()))
            .clip(RoundedCornerShape(px(14f)))
            .background(if (on) MeV2Tone.toggleOn else MeV2Tone.toggleOff)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onChange(!on) },
            ),
    ) {
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .padding(start = px(if (on) MeV2Spec.toggleW - MeV2Spec.toggleKnob - 2f else 2f))
                .dropShadow(RoundedCornerShape(50), Shadow(radius = 1.dp, offset = DpOffset(0.dp, px(1f)), color = Color(0x290F172A)))
                .requiredSize(px(MeV2Spec.toggleKnob.toFloat()))
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

/** 单选圆 22：选中=白底 inset 6px 深色环，未选=白底 1.5px 浅环。 */
@Composable
internal fun MeRadio(selected: Boolean, contentWidthDp: Float) {
    fun px(d: Float) = meDesignDp(d, contentWidthDp).dp
    Box(
        Modifier
            .requiredSize(px(MeV2Spec.radioSize.toFloat()))
            .semantics { contentDescription = if (selected) "已选中" else "未选中" },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val s = size.width / MeV2Spec.radioSize
            drawCircle(Color.White, radius = size.width / 2f)
            if (selected) {
                drawCircle(
                    ShellTone.ink,
                    radius = (MeV2Spec.radioSize / 2f - 3f) * s,
                    style = Stroke(6f * s / 2f + 3f * s, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                )
            } else {
                drawCircle(
                    MeV2Tone.radioIdle,
                    radius = (MeV2Spec.radioSize / 2f - 0.75f) * s,
                    style = Stroke(1.5f * s, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                )
            }
        }
    }
}

/** 主按钮 350×52 r26 深墨 + 大投影；disabled=灰紫 rgb(139,147,176)。 */
@Composable
internal fun MePrimaryButton(
    label: String,
    contentWidthDp: Float,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    fun px(d: Float) = meDesignDp(d, contentWidthDp).dp
    Box(
        modifier
            .fillMaxWidth()
            .dropShadow(RoundedCornerShape(px(MeV2Spec.buttonRadius.toFloat())), Shadow(radius = 10.dp, spread = 0.dp, offset = DpOffset(0.dp, px(8f)), color = Color(0x290F172A)))
            .clip(RoundedCornerShape(px(MeV2Spec.buttonRadius.toFloat())))
            .background(if (enabled) MeV2Tone.navy else MeV2Tone.buttonDisabled)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .height(px(MeV2Spec.buttonHeight.toFloat())),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MeV2Type.button(contentWidthDp))
    }
}

/** 小节标题（14 bold，左缩进 20）。 */
@Composable
internal fun MeSectionLabel(label: String, contentWidthDp: Float) {
    Text(
        label,
        style = MeV2Type.groupLabel(contentWidthDp),
        modifier = Modifier
            .padding(horizontal = meDesignDp(20f, contentWidthDp).dp)
            .padding(vertical = meDesignDp(4f, contentWidthDp).dp),
    )
}

/**
 * 输入行 48 r16：gray=灰底无边框（填充态），否则白底 1.5px 描边；尾部 18 灰圆 × 清除。
 * [readOnly]=纯展示（BasicText，值用灰紫弱化），否则 BasicTextField 可输入；
 * [heightDp]/[singleLine] 支撑留言多行 140 等变体。
 */
@Composable
internal fun MeField(
    value: String,
    placeholder: String,
    contentWidthDp: Float,
    modifier: Modifier = Modifier,
    gray: Boolean = true,
    heightDp: Float = MeV2Spec.inputHeight.toFloat(),
    singleLine: Boolean = true,
    readOnly: Boolean = false,
    onValue: (String) -> Unit,
) {
    fun px(d: Float) = meDesignDp(d, contentWidthDp).dp
    Row(
        modifier
            .fillMaxWidth()
            .height(px(heightDp))
            .clip(RoundedCornerShape(px(MeV2Spec.inputRadius.toFloat())))
            .background(if (gray) MeV2Tone.fieldBg else Color.White)
            .then(
                if (gray) Modifier else Modifier.border(
                    px(1.5f),
                    MeV2Tone.fieldBorder,
                    RoundedCornerShape(px(MeV2Spec.inputRadius.toFloat())),
                ),
            )
            .padding(horizontal = px(MeV2Spec.pageInset.toFloat())),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (readOnly) {
            BasicText(
                if (value.isEmpty()) placeholder else value,
                style = if (value.isEmpty()) MeV2Type.inputHint(contentWidthDp) else MeV2Type.inputValue(contentWidthDp),
                maxLines = if (singleLine) 1 else 8,
            )
        } else {
            Box(Modifier.weight(1f)) {
                BasicTextField(
                    value = value,
                    onValueChange = onValue,
                    singleLine = singleLine,
                    textStyle = MeV2Type.inputText(contentWidthDp),
                    cursorBrush = SolidColor(ShellTone.ink),
                    decorationBox = { inner ->
                        if (value.isEmpty()) {
                            Text(placeholder, style = MeV2Type.inputHint(contentWidthDp), maxLines = 1)
                        } else {
                            inner()
                        }
                    },
                )
            }
        }
        Spacer(Modifier.weight(1f))
        if (value.isNotEmpty() && !readOnly) {
            Box(
                Modifier
                    .requiredSize(px(MeV2Spec.clearDot.toFloat()))
                    .clip(CircleShape)
                    .background(Color(0xFFC5CAD8))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onValue("") },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.requiredSize(px(8f))) {
                    val w = size.width
                    drawLine(Color.White, Offset(0f, 0f), Offset(w, w), strokeWidth = 1.5f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    drawLine(Color.White, Offset(w, 0f), Offset(0f, w), strokeWidth = 1.5f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                }
            }
        }
    }
}

/** 进度环（知识包卡 28 / 萌宠蛋 80 外圈）：teal 弧 + 浅轨。 */
@Composable
internal fun MeProgressRing(progress: Float, contentWidthDp: Float, strokeDp: Float = 3f, modifier: Modifier = Modifier) {
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = meDesignDp(strokeDp, contentWidthDp) * density
            val inset = stroke / 2f
            val arc = Size(size.width - stroke, size.height - stroke)
            drawArc(
                Color(0xFFE4E8F5),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arc,
                style = Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
            )
            drawArc(
                MeV2Tone.success,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arc,
                style = Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
            )
        }
    }
}

/** 紫→浅紫对角渐变（邀请 banner / 联赛横幅）。 */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.meV2BannerGradient() {
    val rad = Math.toRadians(135.0)
    val dx = kotlin.math.sin(rad).toFloat()
    val dy = (-kotlin.math.cos(rad)).toFloat()
    val half = (kotlin.math.abs(dx) * size.width + kotlin.math.abs(dy) * size.height) / 2f
    val center = Offset(size.width / 2f, size.height / 2f)
    drawRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0f to MeV2Tone.bannerStart,
                0.45f to MeV2Tone.bannerMid,
                1f to MeV2Tone.bannerEnd,
            ),
            start = center - Offset(dx * half, dy * half),
            end = center + Offset(dx * half, dy * half),
        ),
    )
}

/** 方案卡青→蓝对角渐变（15 稿截图目测值）。 */
internal fun Modifier.mePlanGradient(): Modifier = drawBehind {
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(MeV2Tone.planStart, MeV2Tone.planEnd),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        ),
    )
}

/**
 * 「我的」弹层统一骨架（08-30 稿）：全屏遮罩 rgb(15,23,42) 40% + 白色底部面板（顶部两角 24 圆角、
 * 无把手、直落屏底）+ 统一头部（标题 17 bold 居中 + 右上 40×40 白底 1.5px 描边圆内 ×）。
 * [heightDp] 为设计稿面板高（如 238/317/450/792），null=包裹内容；792 等近全屏在矮屏上自动压到屏高-52。
 * 内容 lambda 收到页面宽度（meDesignDp 的 contentWidth）。
 */
@Composable
internal fun MeSheetChrome(
    title: String,
    heightDp: Float?,
    onDismiss: () -> Unit,
    content: @Composable (Float) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        val w = maxWidth.value
        fun px(d: Float) = meDesignDp(d, w).dp
        val capHeight = maxHeight - px(52f)
        val panelHeight = heightDp?.let { px(it).coerceAtMost(capHeight) }
        val shape = RoundedCornerShape(topStart = px(24f), topEnd = px(24f))
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0x660F172A))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .then(if (panelHeight != null) Modifier.height(panelHeight) else Modifier)
                .clip(shape)
                .background(Color.White)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Box(Modifier.fillMaxWidth().height(px(44f))) {
                Text(
                    title,
                    style = MeV2Type.navTitle(w),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center),
                )
                val closeShape = RoundedCornerShape(px(20f))
                Box(
                    rememberQuietClick(onDismiss)
                        .align(Alignment.CenterEnd)
                        .padding(end = px(20f))
                        .requiredSize(px(40f))
                        .dropShadow(closeShape, Shadow(radius = 0.dp, offset = DpOffset(0.dp, px(1f)), color = Color(0x080F172A)))
                        .clip(closeShape)
                        .background(Color.White)
                        .border(px(1.5f), MeV2Tone.fieldBorder, closeShape),
                    contentAlignment = Alignment.Center,
                ) {
                    MeIconMark(MeIcon.CloseSmall, ShellTone.ink, Modifier.requiredSize(px(18f)))
                }
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = px(20f))
                    .verticalScroll(rememberScrollState()),
            ) {
                content(w)
                Spacer(Modifier.height(px(20f)))
            }
        }
    }
}

/** 搜索胶囊 350×44 r22：白底 1.5px 描边，占位 14 浅灰紫（放大镜不在 MeIcon 枚举内，从略）。 */
@Composable
internal fun MeSearchField(value: String, placeholder: String, contentWidthDp: Float, onValue: (String) -> Unit) {
    fun px(d: Float) = meDesignDp(d, contentWidthDp).dp
    val shape = RoundedCornerShape(px(22f))
    Box(
        Modifier
            .fillMaxWidth()
            .height(px(44f))
            .clip(shape)
            .background(Color.White)
            .border(px(1.5f), MeV2Tone.fieldBorder, shape)
            .padding(horizontal = px(16f)),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValue,
            singleLine = true,
            textStyle = MeV2Type.searchText(contentWidthDp),
            cursorBrush = SolidColor(ShellTone.ink),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(placeholder, style = MeV2Type.searchHint(contentWidthDp), maxLines = 1)
                } else {
                    inner()
                }
            },
        )
    }
}

/** 白底 1.5px 描边胶囊按钮（关注/上传/移除教育信息等次级钮）。 */
@Composable
internal fun MeGhostButton(
    label: String,
    contentWidthDp: Float,
    modifier: Modifier = Modifier,
    heightDp: Float = 48f,
    radiusDp: Float = 24f,
    textSize: Int = 16,
    weight: FontWeight = FontWeight.Bold,
    textColor: Color = ShellTone.ink,
    onClick: () -> Unit,
) {
    fun px(d: Float) = meDesignDp(d, contentWidthDp).dp
    val shape = RoundedCornerShape(px(radiusDp))
    Box(
        modifier
            .height(px(heightDp))
            .clip(shape)
            .background(Color.White)
            .border(px(1.5f), MeV2Tone.pillLine, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = meStyle(meSc, weight, textSize, textSize + 6, textColor, contentWidthDp))
    }
}

/** 深色圆勾徽标 18（方案卡 ✓ 行；圆底可换色）。 */
@Composable
internal fun MeCheckBadge(contentWidthDp: Float, circle: Color = MeV2Tone.navy) {
    fun px(d: Float) = meDesignDp(d, contentWidthDp).dp
    Box(
        Modifier
            .requiredSize(px(18f))
            .clip(CircleShape)
            .background(circle),
        contentAlignment = Alignment.Center,
    ) {
        MeIconMark(MeIcon.CheckBadge, Color.White, Modifier.requiredSize(px(12f)))
    }
}

/** 时钟简画 12（联赛横幅 chip 内；不在 MeIcon 枚举，按任务约定 Canvas 简画）。 */
@Composable
internal fun MeClock(tint: Color, contentWidthDp: Float, modifier: Modifier = Modifier) {
    fun px(d: Float) = meDesignDp(d, contentWidthDp).dp
    Canvas(modifier.requiredSize(px(12f))) {
        val stroke = 1.4f * density
        drawCircle(tint, radius = size.minDimension / 2f - stroke / 2f, style = Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        drawLine(tint, Offset(center.x, center.y), Offset(center.x, center.y - size.height * 0.24f), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(tint, Offset(center.x, center.y), Offset(center.x + size.width * 0.18f, center.y + size.height * 0.12f), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    }
}

/** 竖排三点（知识包卡 ⋮，任务约定简画）。 */
@Composable
internal fun MeDots(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val radius = size.minDimension * 0.09f
        val gap = size.minDimension * 0.26f
        listOf(-1f, 0f, 1f).forEach { step ->
            drawCircle(tint, radius = radius, center = Offset(size.width / 2f, size.height / 2f + step * gap))
        }
    }
}

/** 相机简画（编辑头像角标，任务约定简画）。 */
@Composable
internal fun MeCamera(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.6f * density
        val bodyTop = h * 0.30f
        val bodyHeight = h * 0.60f
        drawRoundRect(
            tint,
            topLeft = Offset(w * 0.12f, bodyTop),
            size = Size(w * 0.76f, bodyHeight),
            cornerRadius = CornerRadius(w * 0.12f),
            style = Stroke(stroke),
        )
        drawRoundRect(
            tint,
            topLeft = Offset(w * 0.34f, h * 0.14f),
            size = Size(w * 0.32f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.06f),
            style = Stroke(stroke),
        )
        drawCircle(tint, radius = w * 0.16f, center = Offset(w / 2f, bodyTop + bodyHeight / 2f), style = Stroke(stroke))
    }
}
