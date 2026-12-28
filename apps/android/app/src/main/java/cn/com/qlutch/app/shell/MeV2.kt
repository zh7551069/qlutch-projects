package cn.com.qlutch.app.shell

import cn.com.qlutch.app.ui.SearchCapsuleHeight
import cn.com.qlutch.app.ui.ActionButton
import cn.com.qlutch.app.ui.CircleIconStyle
import cn.com.qlutch.app.ui.ActionButtonType
import cn.com.qlutch.app.ui.PageTopBar
import cn.com.qlutch.app.ui.ProgressRing
import cn.com.qlutch.app.ui.ProgressRingProgress
import cn.com.qlutch.app.ui.CircleIconButton
import cn.com.qlutch.app.ui.CircleIconKind
import cn.com.qlutch.app.ui.CircleIconMark
import cn.com.qlutch.app.ui.PublicBold
import cn.com.qlutch.app.ui.PublicTone
import cn.com.qlutch.app.ui.publicText
import cn.com.qlutch.app.ui.PublicIcon
import cn.com.qlutch.app.ui.PublicIconMark
import cn.com.qlutch.app.ui.PublicRaster
import cn.com.qlutch.app.ui.PublicRasterImage
import cn.com.qlutch.app.ui.PublicSheet
import cn.com.qlutch.app.ui.SearchCapsule
import cn.com.qlutch.app.splash.ReduceMotion
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.style.TextOverflow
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
import cn.com.qlutch.app.ui.HeaderBackChevron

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
    const val rowHeight = 77.5f
    const val iconCircle = 36
    const val iconRadius = 18
    const val iconGlyph = 18
    // 原始 APP 实测（2026-12-16 对比报告）：开关 50×32（figma 48×28）。
    const val toggleW = 50
    const val toggleH = 32
    const val toggleKnob = 28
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
    /** 通知页（附件版）：标题近黑 #12161F、说明/副文 #3C434C、时间 #5B6185。 */
    val noticeInk = Color(0xFF12161F)
    val noticeBody = Color(0xFF3C434C)
    val noticeTime = Color(0xFF5B6185)
    val noticeDivider = Color(0xFFEDEEF2)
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

    /** 通知页（附件版）：正文 16/21（粗名 + 常规）、说明/副文 15/21、时间 14/20。 */
    fun noticeName(w: Float) = meStyle(meSc, FontWeight.Bold, 16, 21, if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else MeV2Tone.noticeInk, w)
    fun noticeRest(w: Float) = meStyle(meSc, FontWeight.Normal, 16, 21, if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else MeV2Tone.noticeInk, w)
    fun noticeNote(w: Float) = meStyle(meSc, FontWeight.Normal, 15, 21, if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.muted else MeV2Tone.noticeBody, w)
    fun noticeTime(w: Float) = meStyle(meSc, FontWeight.Normal, 14, 20, if (cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.muted else MeV2Tone.noticeTime, w)

    /** 表单标签 13 bold 灰、学校空态 20/24。 */
    fun labelSm(w: Float) = meStyle(meSc, FontWeight.Bold, 13, 18, ShellTone.muted, w)
    fun emptyTitle(w: Float) = meStyle(meSc, FontWeight.Bold, 20, 24, ShellTone.ink, w)
    fun hotPill(w: Float) = meStyle(meSc, FontWeight.Bold, 14, 20, ShellTone.ink, w)

    /** 方案卡（15 稿）：深墨文字体系。 */
    fun planKicker(w: Float) = meStyle(meSc, FontWeight.Bold, 13, 18, MeV2Tone.navy, w)
    fun planTitle(w: Float) = meStyle(meSc, FontWeight.Bold, 42, 46, MeV2Tone.navy, w, -0.03f)
    fun planLine(w: Float) = meStyle(meSc, FontWeight.Normal, 14, 20, MeV2Tone.navy, w)
}

/**
 * figma 源图标绘制：MeIcons 的 path 坐标已烘焙进图标画布（spec.w × spec.h），这里只按
 * 目标尺寸 / 画布尺寸缩放（sx, sy 相同则等比）；stroke 宽为框内线宽，随缩放；phosphor 系 evenodd 填充。
 */
internal fun DrawScope.meIconDraw(icon: MeIcon, tint: Color, size: Size) {
    val spec = meIconSpecs[icon] ?: return
    if (spec.w <= 0f || spec.h <= 0f || size.width <= 0f || size.height <= 0f) return
    val sx = size.width / spec.w
    val sy = size.height / spec.h
    for (part in spec.parts) {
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

/**
 * 二级页固定顶栏（设置及所有子页、编辑资料）：与通知页顶栏同一套 [MeGradientTopBar]——通栏布局，
 * 返回钮（公共 [CircleIconButton] + [CircleIconStyle.Default] + [CircleIconMark] Back）贴页面左缘 16，
 * 与内容区左缩进（16）对齐（旧版 PageTopBar 居中在 358 框里，返回钮左缘落在 32，比内容偏右 16）；
 * 17 bold 标题整页水平居中；背景为页面底色 [ShellTone.page] → 透明的竖向渐变（底部多留 10 渐隐区），叠在滚动内容之上。
 */
@Composable
internal fun MeNavBar(title: String, contentWidthDp: Float, onBack: () -> Unit) {
    MeGradientTopBar(title, contentWidthDp, onBack, ShellTone.page)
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
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .then(
                if (cn.com.qlutch.app.ui.qlutchDarkActive()) {
                    Modifier.border(px(1.5f), cn.com.qlutch.app.ui.QlutchDarkTheme.border, shape)
                } else Modifier
            ),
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

/** 设置行：36 图标圆 + 16 bold 标题（+12 灰副标/值）+ 右侧 chevron/值/开关；原始 APP 行距 77.5（figma 稿 65），分隔线通栏。 */
@Composable
internal fun MeSettingRow(
    row: MeRowData,
    contentWidthDp: Float,
    showDivider: Boolean,
    rowHeightPx: Float = MeV2Spec.rowHeight,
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
            .height(px(rowHeightPx))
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
            MeTrailing.Chevron -> MeIconMark(MeIcon.Chevron, ShellTone.ink, Modifier.size(px(16f), px(16f)))
            MeTrailing.Value -> if (!row.value.isNullOrEmpty()) Text(row.value, style = MeV2Type.rowValue(contentWidthDp))
            MeTrailing.Toggle -> MeToggle(row.checked, { row.onToggle?.invoke(it) }, contentWidthDp)
            MeTrailing.None, MeTrailing.Danger -> Unit
        }
    }
    if (showDivider) {
        // 原始 APP：分隔线通栏（figma 稿两侧各内缩 16pt）。
        Box(
            Modifier
                .fillMaxWidth()
                .height(px(1f))
                .background(MeV2Tone.divider),
        )
    }
}

/** 开关 50×32 r16：开=teal，关=灰，白色滑块带投影（原始 APP 实测 50×32）。 */
@Composable
internal fun MeToggle(on: Boolean, onChange: (Boolean) -> Unit, contentWidthDp: Float) {
    fun px(d: Float) = meDesignDp(d, contentWidthDp).dp
    Box(
        Modifier
            .requiredSize(px(MeV2Spec.toggleW.toFloat()), px(MeV2Spec.toggleH.toFloat()))
            .clip(RoundedCornerShape(px(16f)))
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
                .background(cn.com.qlutch.app.ui.qlutchSurface()),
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
            drawCircle(if (DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.page else Color.White, radius = size.width / 2f)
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

/**
 * 主按钮：直接复用公共 [ActionButton]（Primary：52 高 r26 深墨、0 8 20 0.16 投影、16 bold 白字，
 * 禁用态走公共 disabledFill）。[widthPx] 按稿件传：弹层内 350、联系我们页 358。
 */
@Composable
internal fun MePrimaryButton(
    label: String,
    contentWidthDp: Float,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    widthPx: Float = 350f,
    onClick: () -> Unit,
) {
    ActionButton(
        type = ActionButtonType.Primary,
        label = label,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        scale = meDesignDp(1f, contentWidthDp),
        widthPx = widthPx,
    )
}

/** 小节标题（14 bold，左缩进 16：原始 APP 节标题与卡片左缘平齐）。 */
@Composable
internal fun MeSectionLabel(label: String, contentWidthDp: Float) {
    Text(
        label,
        style = MeV2Type.groupLabel(contentWidthDp),
        modifier = Modifier
            .padding(horizontal = meDesignDp(16f, contentWidthDp).dp)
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
            .background(if (gray) MeV2Tone.fieldBg else cn.com.qlutch.app.ui.qlutchSurface())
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
                style = if (value.isEmpty()) meStyle(meSc, FontWeight.Normal, 16, 22, if (!gray && cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.muted else MeV2Tone.placeholder, contentWidthDp) else MeV2Type.inputValue(contentWidthDp),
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
                            Text(placeholder, style = meStyle(meSc, FontWeight.Normal, 16, 22, if (!gray && cn.com.qlutch.app.shell.DarkModeCenter.active) cn.com.qlutch.app.ui.QlutchDarkTheme.muted else MeV2Tone.placeholder, contentWidthDp), maxLines = 1)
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

/** 进度环（知识包卡 28 / 萌宠蛋 88 外圈）：复用公共空心环 [ProgressRing]（teal 弧 + 浅轨，12 点起顺时针）。 */
@Composable
internal fun MeProgressRing(progress: Float, side: Dp, stroke: Dp) {
    ProgressRing(
        progress = ProgressRingProgress.fraction(progress.coerceIn(0f, 1f).toDouble()),
        diameter = side,
        strokeWidth = stroke,
        trackColor = MeV2Tone.divider,
        progressColor = MeV2Tone.success,
    )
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
 * 半弹框公共壳（设置 / 我的模块全部弹层）：走公共 [PublicSheet]——
 * 标题 17 bold 居中、右上 40×40 白底 1.5px 描边圆关闭钮（公共 CircleIconKind.Close）。
 * **高度由内容自适应**：不传固定 minHeight/heightCap（内容多高面板就多高，超出屏幕上限时公共壳内部滚动），
 * 避免把稿件固定高度写死导致按钮被裁/被底部遮挡。
 * 内容 lambda 收到页面宽度（meDesignDp 的 contentWidth）。
 */
@Composable
internal fun MeSheetChrome(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable (Float) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = maxWidth.value
        val contentWidth = meDesignDp(MeDynamicSpec.designWidthDp.toFloat(), w)
        val reduce = ReduceMotion.isEnabled(LocalContext.current)
        PublicSheet(
            onDismiss = onDismiss,
            reduceMotion = reduce,
            onClose = onDismiss,
            title = {
                Text(
                    title,
                    style = MeV2Type.navTitle(contentWidth),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
        ) {
            content(contentWidth)
        }
    }
}

/** 搜索胶囊：复用公共 [SearchCapsule]（44 高默认；原始 APP 国家/学校/语言弹层搜索框 6.17~6.25%H≈52 → 传 Size52）。 */
@Composable
internal fun MeSearchField(
    value: String,
    placeholder: String,
    contentWidthDp: Float,
    onValue: (String) -> Unit,
    height: SearchCapsuleHeight = SearchCapsuleHeight.Size44,
    submitState: Boolean = false,
    onSubmit: (() -> Unit)? = null,
) {
    SearchCapsule(
        text = value,
        onChange = onValue,
        onClear = { onValue("") },
        placeholder = placeholder,
        showClear = value.isNotEmpty(),
        scale = meDesignDp(1f, contentWidthDp),
        widthPx = 350f,
        height = height,
        submitState = submitState,
        onSubmit = onSubmit,
    )
}

/**
 * 次级描边按钮：直接复用公共 [ActionButton]（Secondary：48 高 r24 白底 + 1.5 描边、16 bold 墨色字）。
 * 原自建版还把「移除教育信息」画成红字——07 稿实为墨色字 rgb(32,36,74)，一并修正。
 */
@Composable
internal fun MeGhostButton(
    label: String,
    contentWidthDp: Float,
    modifier: Modifier = Modifier,
    widthPx: Float = 350f,
    onClick: () -> Unit,
) {
    ActionButton(
        type = ActionButtonType.Secondary,
        label = label,
        onClick = onClick,
        modifier = modifier,
        scale = meDesignDp(1f, contentWidthDp),
        widthPx = widthPx,
        heightPx = 48f,
    )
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


/** 通知页消息行状态（附件）：回关 / 被超越 / 请求回关 / 关注了你 / 好友消息（右侧无图标）。 */
internal enum class MeNoticeState { FollowBack, Overtook, FollowRequest, Followed, FriendMessage }

/** 通知消息行数据：传入 [state] 触发对应行状态渲染；其余字段按状态取用。 */
internal data class MeNoticeItem(
    val state: MeNoticeState,
    val name: String = "",
    val detail: String = "",
    val note: String = "",
    val time: String = "",
    val avatar: PublicRaster = PublicRaster.Tiger,
)

/** 通知页示例列表（按附件翻译为中文；另补「好友消息」状态）。 */
internal val meNoticeDemoItems = listOf(
    MeNoticeItem(MeNoticeState.FollowBack, time = "2 周前"),
    MeNoticeItem(MeNoticeState.Overtook, name = "Chloe", detail = "你在 King George V School (KGV) 排行榜上排名第 19", time = "2 周前", avatar = PublicRaster.Penguin),
    MeNoticeItem(MeNoticeState.Overtook, name = "Sunyoung", detail = "你在 King George V School (KGV) 排行榜上排名第 16", time = "2 周前", avatar = PublicRaster.Hippo),
    MeNoticeItem(MeNoticeState.Overtook, name = "cookin", detail = "你在 King George V School (KGV) 排行榜上排名第 15", time = "2 周前", avatar = PublicRaster.Monkey),
    MeNoticeItem(MeNoticeState.FollowRequest, name = "xu jiao", time = "4 周前", avatar = PublicRaster.Tiger),
    MeNoticeItem(MeNoticeState.Followed, name = "xu jiao", time = "4 周前", avatar = PublicRaster.Tiger),
    MeNoticeItem(MeNoticeState.FriendMessage, name = "阿哲", note = "你复习到第 3 节了吗？", time = "1 天前", avatar = PublicRaster.Panda),
)

/** 通知页固定顶栏（参考附件）：白底渐变（[Color.White] → 透明）。 */
@Composable
internal fun MeNoticeTopBar(title: String, contentWidthDp: Float, onBack: () -> Unit) {
    MeGradientTopBar(title, contentWidthDp, onBack, cn.com.qlutch.app.ui.qlutchSurface())
}

/**
 * 二级页固定渐变顶栏（通知页 / 设置及所有子页 / 编辑资料共用）：通栏布局（56 高、horizontal 16），
 * 左 40 圆返回钮 = 公共 [CircleIconButton]（[CircleIconStyle.Default]）+ [CircleIconMark] Back，贴页面左缘 16（与内容区左缩进一致，
 * 旧版居中在 358 框里落在 32）；17 bold 标题在整页水平居中（右侧 40 占位配平）；背景为 [background] → 透明的竖向渐变
 * （底部多留 10 渐隐区），叠在滚动内容之上，内容从下方滚过并渐隐。
 */
@Composable
internal fun MeGradientTopBar(title: String, contentWidthDp: Float, onBack: () -> Unit, background: Color) {
    val scale = meDesignDp(1f, contentWidthDp)
    fun d(px: Float) = meDesignDp(px, contentWidthDp).dp
    Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(background, background.copy(alpha = 0f))))
            .padding(bottom = 10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().height(d(56f)).padding(horizontal = d(16f)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(d(8f)),
        ) {
            CircleIconButton(
                onClick = onBack,
                style = CircleIconStyle.Default,
                scale = scale,
                showEdge = false,
                icon = { HeaderBackChevron(Modifier.fillMaxSize(), scale = scale) },
            )
            Text(
                title,
                style = publicText(17f * scale, cn.com.qlutch.app.ui.qlutchInk(PublicTone.ink), PublicBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
            Box(Modifier.size(d(40f)))
        }
    }
}

/**
 * 通知页内部「通知消息行」组件（参考附件）：传入 [MeNoticeItem.state] 触发对应行状态渲染：
 * - FollowBack    回关：铃铛圆标 + “有人 关注了你！”/“回关对方”/时间 + 右「回关」深色胶囊按钮
 * - Overtook      被超越：头像 + “⚔️ 名字 超越了你” + 名次说明（可折行）+ 时间，无右侧按钮
 * - FollowRequest 请求回关：头像 + “名字 想请你回关”/“回关对方”/时间 + 右招手圆钮
 * - Followed      关注了你：头像 + “名字 关注了你！”/时间 + 右招手 + 发消息圆钮（发送消息图标 send-message）
 * - FriendMessage 好友消息：头像 + “名字 发来一条消息”/预览/时间，右侧无任何图标
 */
@Composable
internal fun MeNoticeRow(
    item: MeNoticeItem,
    contentWidthDp: Float,
    onFollowBack: () -> Unit = {},
    onWave: () -> Unit = {},
    onChat: () -> Unit = {},
    showDivider: Boolean = true,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Column(Modifier.fillMaxWidth().background(cn.com.qlutch.app.ui.qlutchSurface())) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = px(16f), vertical = px(20f)),
            verticalAlignment = Alignment.Top,
        ) {
            if (item.state == MeNoticeState.FollowBack) {
                Box(
                    Modifier.requiredSize(px(36f)).clip(CircleShape).background(cn.com.qlutch.app.ui.qlutchSurface(Color(0xFFF1F4F9))),
                    contentAlignment = Alignment.Center,
                ) {
                    PublicIconMark(PublicIcon.Bell, Modifier.requiredSize(px(20f)), cn.com.qlutch.app.ui.qlutchInk(MeV2Tone.noticeInk))
                }
            } else {
                PublicRasterImage(item.avatar, Modifier.requiredSize(px(36f)).clip(CircleShape))
            }
            Spacer(Modifier.width(px(13f)))
            Column(Modifier.weight(1f)) {
                when (item.state) {
                    MeNoticeState.FollowBack -> {
                        Row {
                            Text("有人", style = MeV2Type.noticeName(contentWidthDp))
                            Text(" 关注了你！", style = MeV2Type.noticeRest(contentWidthDp))
                        }
                        Text("回关对方", style = MeV2Type.noticeNote(contentWidthDp))
                        Text(item.time, style = MeV2Type.noticeTime(contentWidthDp))
                    }
                    MeNoticeState.Overtook -> {
                        Row {
                            Text("⚔️ ", style = MeV2Type.noticeRest(contentWidthDp))
                            Text(item.name, style = MeV2Type.noticeName(contentWidthDp))
                            Text(" 超越了你", style = MeV2Type.noticeRest(contentWidthDp))
                        }
                        Text(item.detail, style = MeV2Type.noticeNote(contentWidthDp))
                        Text(item.time, style = MeV2Type.noticeTime(contentWidthDp))
                    }
                    MeNoticeState.FollowRequest -> {
                        Row {
                            Text(item.name, style = MeV2Type.noticeName(contentWidthDp))
                            Text(" 想请你回关", style = MeV2Type.noticeRest(contentWidthDp))
                        }
                        Text("回关对方", style = MeV2Type.noticeNote(contentWidthDp))
                        Text(item.time, style = MeV2Type.noticeTime(contentWidthDp))
                    }
                    MeNoticeState.Followed -> {
                        Row {
                            Text(item.name, style = MeV2Type.noticeName(contentWidthDp))
                            Text(" 关注了你！", style = MeV2Type.noticeRest(contentWidthDp))
                        }
                        Text(item.time, style = MeV2Type.noticeTime(contentWidthDp))
                    }
                    MeNoticeState.FriendMessage -> {
                        Row {
                            Text(item.name, style = MeV2Type.noticeName(contentWidthDp))
                            Text(" 发来一条消息", style = MeV2Type.noticeRest(contentWidthDp))
                        }
                        if (item.note.isNotEmpty()) Text(item.note, style = MeV2Type.noticeNote(contentWidthDp))
                        Text(item.time, style = MeV2Type.noticeTime(contentWidthDp))
                    }
                }
            }
            when (item.state) {
                MeNoticeState.FollowBack -> Box(
                    rememberQuietClick(onFollowBack)
                        .align(Alignment.CenterVertically)
                        .padding(start = px(10f))
                        .width(px(127.5f))
                        .height(px(40.2f))
                        .clip(RoundedCornerShape(px(20.1f)))
                        .background(if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.page else MeV2Tone.navy)
                        .then(if (cn.com.qlutch.app.ui.qlutchDarkActive()) Modifier.border(px(2f), cn.com.qlutch.app.ui.QlutchDarkTheme.primaryStroke, RoundedCornerShape(px(20.1f))) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("回关", style = meStyle(meSc, FontWeight.Bold, 15, 20, if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.ink else Color.White, contentWidthDp))
                }
                MeNoticeState.FollowRequest -> MeNoticeIconButton(
                    PublicRaster.WaveHand, 24f, 24f, contentWidthDp, onWave,
                    Modifier.align(Alignment.CenterVertically).padding(start = px(10f)),
                )
                MeNoticeState.Followed -> Row(
                    Modifier.align(Alignment.CenterVertically).padding(start = px(10f)),
                    horizontalArrangement = Arrangement.spacedBy(px(8.35f)),
                ) {
                    MeNoticeIconButton(PublicRaster.WaveHand, 24f, 24f, contentWidthDp, onWave)
                    MeNoticeIconButton(PublicRaster.SendMessage, 26f, 24f, contentWidthDp, onChat)
                }
                else -> Unit
            }
        }
        if (showDivider) {
            Box(Modifier.padding(horizontal = px(16f)).fillMaxWidth().height(px(1f)).background(MeV2Tone.noticeDivider))
        }
    }
}

/**
 * 通知行右侧圆形图标按钮（Ø40.2 白底 + 1.5 描边，图标居中）：招手手势（24×24 盒）/ 发消息（附件 23-send-message，
 * 裁边后 1623×1500，按 26×24 盒 Fit 摆放）——两者都是裁边资产且可见高度同为 24，视觉高度一致。
 */
@Composable
private fun MeNoticeIconButton(
    raster: PublicRaster,
    glyphWPx: Float,
    glyphHPx: Float,
    contentWidthDp: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    fun px(designPx: Float) = meDesignDp(designPx, contentWidthDp).dp
    Box(
        rememberQuietClick(onClick)
            .then(modifier)
            .requiredSize(px(40.2f))
            .clip(CircleShape)
            .background(cn.com.qlutch.app.ui.qlutchSurface())
            .border(px(1.5f), cn.com.qlutch.app.ui.qlutchBorder(MeV2Tone.fieldBorder), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        PublicRasterImage(raster, Modifier.requiredSize(px(glyphWPx), px(glyphHPx)))
    }
}
