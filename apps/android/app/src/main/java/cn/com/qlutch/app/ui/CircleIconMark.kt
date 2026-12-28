package cn.com.qlutch.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * 圆形线性图标（返回 / 关闭 / 搜索 / 通知 / 设置 / 编辑 / 分享 / 更多 / 菜单 / 加号 / 相机）。
 *
 * 旧实现直接搬 03 circle-icon Bridge 导出的碎片 svg，逐片按 width/viewWidth、height/viewHeight 非等比缩放描边，
 * 每片缩放比不同导致线宽忽粗忽细（Share 竖线横向压到 0.75×、Bell 铃舌 0.9×/1.0×，Edit 还有一段重复 path），
 * 看上去像手工描的、线条扭曲。现全部映射到官方 @phosphor-icons/core@2.1.1 regular（[PhosphorRegular]，256 网格，
 * 笔画 16 → 24 盒为 1.5、20 盒为 1.25），并统一由公共 [CircleIconButton]（外圆 Ø40 + 20 盒图标，图标约占圆钮 1/3～2/5）呈现，全局同一套尺寸。
 */
internal enum class CircleIconKind {
    Back, Close, Search, Bell, Settings, Edit, Share, More, Menu, Plus, Camera,
}

/** 圆形线性图标 → 官方 Phosphor regular 图标（一一对应）。 */
internal fun circleIconPhosphor(kind: CircleIconKind): PhosphorIcon = when (kind) {
    CircleIconKind.Back -> PhosphorIcon.CaretLeft
    CircleIconKind.Close -> PhosphorIcon.X
    CircleIconKind.Search -> PhosphorIcon.MagnifyingGlass
    CircleIconKind.Bell -> PhosphorIcon.Bell
    CircleIconKind.Settings -> PhosphorIcon.Gear
    CircleIconKind.Edit -> PhosphorIcon.PencilSimple
    CircleIconKind.Share -> PhosphorIcon.UploadSimple
    CircleIconKind.More -> PhosphorIcon.DotsThreeVertical
    CircleIconKind.Menu -> PhosphorIcon.List
    CircleIconKind.Plus -> PhosphorIcon.Plus
    CircleIconKind.Camera -> PhosphorIcon.Camera
}

/** Shell text marks that correspond to one of the circle icons. */
internal fun circleIconKindForMark(mark: String): CircleIconKind? = when (mark) {
    "‹" -> CircleIconKind.Back
    "×" -> CircleIconKind.Close
    "⌕" -> CircleIconKind.Search
    "铃" -> CircleIconKind.Bell
    "⚙" -> CircleIconKind.Settings
    "✎" -> CircleIconKind.Edit
    "↗" -> CircleIconKind.Share
    "+" -> CircleIconKind.Plus
    "⋮" -> CircleIconKind.More
    else -> null
}

internal fun DrawScope.drawCircleIcon(kind: CircleIconKind, tint: Color) {
    drawPhosphor(circleIconPhosphor(kind), tint)
}

@Composable
internal fun CircleIconMark(
    kind: CircleIconKind,
    modifier: Modifier = Modifier,
    tint: Color = qlutchInk(PublicTone.ink),
) {
    Canvas(modifier) { drawCircleIcon(kind, tint) }
}
