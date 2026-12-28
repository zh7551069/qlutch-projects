import SwiftUI

/// 圆形线性图标（返回 / 关闭 / 搜索 / 通知 / 设置 / 编辑 / 分享 / 更多 / 菜单 / 加号 / 相机）。
///
/// 旧实现直接搬 03 circle-icon Bridge 导出的碎片 svg，逐片按 width/viewWidth、height/viewHeight 非等比缩放描边，
/// 每片缩放比不同导致线宽忽粗忽细（Share 竖线横向压到 0.75×、Bell 铃舌 0.9×/1.0×，Edit 还有一段重复 path），
/// 看上去像手工描的、线条扭曲。现全部映射到官方 @phosphor-icons/core@2.1.1 regular（`PhosphorRegular`，256 网格，
/// 笔画 16 → 24 盒为 1.5、20 盒为 1.25），并统一由公共 `CircleIconButton`（外圆 Ø40 + 20 盒图标，图标约占圆钮 1/3～2/5）呈现，全局同一套尺寸。
enum CircleIconKind {
    case Back, Close, Search, Bell, Settings, Edit, Share, More, Menu, Plus, Camera
}

/// 圆形线性图标 → 官方 Phosphor regular 图标（一一对应）。
func circleIconPhosphor(_ kind: CircleIconKind) -> PhosphorIcon {
    switch kind {
    case .Back: return .caretLeft
    case .Close: return .x
    case .Search: return .magnifyingGlass
    case .Bell: return .bell
    case .Settings: return .gear
    case .Edit: return .pencilSimple
    case .Share: return .uploadSimple
    case .More: return .dotsThreeVertical
    case .Menu: return .list
    case .Plus: return .plus
    case .Camera: return .camera
    }
}

/// Shell text marks that correspond to one of the circle icons.
func circleIconKind(for mark: String) -> CircleIconKind? {
    switch mark {
    case "‹": return .Back
    case "×": return .Close
    case "⌕": return .Search
    case "铃": return .Bell
    case "⚙": return .Settings
    case "✎": return .Edit
    case "↗": return .Share
    case "+": return .Plus
    case "⋮": return .More
    default: return nil
    }
}

func circleIconDraw(_ context: GraphicsContext, _ kind: CircleIconKind, _ tint: Color, _ size: CGSize) {
    phosphorFill(context, circleIconPhosphor(kind), tint, size)
}

struct CircleIconMark: View {
    let kind: CircleIconKind
    var tint: Color = QlutchDarkTheme.ink(PublicTone.ink)

    var body: some View {
        Canvas { context, size in
            circleIconDraw(context, kind, tint, size)
        }
    }
}
