import SwiftUI

/// 题卡状态标签（模块组件 · 答题页）。
///
/// 调用方只传一个 `CardStatus`，组件按内部状态表切换图标、中文和颜色。
/// 以后新增状态只在 `CardStatus` 加一项，并在 `style` 的表里补一行。
///
/// 五状态的图标、中文和颜色取设计师 2026-12-19 色值预览
/// （答题卡状态色值-五状态对照-预览）。图标均为 Phosphor Regular，颜色同时用于图标和文字。
enum CardStatus: CaseIterable {
    /// New
    case new
    /// Learning
    case learning
    /// Mastered
    case mastered
    /// Retry
    case retry
    /// Forgotten
    case forgotten
}

struct CardStatusStyle {
    let label: String
    let icon: PhosphorIcon
    let color: Color
}

extension CardStatus {
    /// 状态表：状态值 → 中文、图标、颜色。
    var style: CardStatusStyle {
        switch self {
        case .new: return CardStatusStyle(label: "新题", icon: .plant, color: Color(red: 0x00 / 255, green: 0xBF / 255, blue: 0xA6 / 255))
        case .learning: return CardStatusStyle(label: "学习中", icon: .graduationCap, color: Color(red: 0x6C / 255, green: 0x5C / 255, blue: 0xE7 / 255))
        case .mastered: return CardStatusStyle(label: "已掌握", icon: .trophy, color: Color(red: 0x27 / 255, green: 0x9B / 255, blue: 0x52 / 255))
        case .retry: return CardStatusStyle(label: "重做", icon: .arrowsCounterClockwise, color: Color(red: 0xFF / 255, green: 0x6B / 255, blue: 0x4A / 255))
        case .forgotten: return CardStatusStyle(label: "已遗忘", icon: .clockCounterClockwise, color: Color(red: 0x73 / 255, green: 0x77 / 255, blue: 0x83 / 255))
        }
    }

    /// 答题页现有阶段文字 → 学习状态。
    /// 只有「新题」「重做」能对上；「翻看」「阅题」是答题过程阶段，没有对应的学习状态，返回 nil，由页面保持原文字。
    static func forExistingBadge(_ badge: String) -> CardStatus? {
        switch badge {
        case "新题": return .new
        case "重做": return .retry
        default: return nil
        }
    }
}

/// 题卡状态标签：图标 + 中文，同色。尺寸按 390 稿，`scale` 为页面缩放。
struct CardStatusLabel: View {
    let status: CardStatus
    var scale: CGFloat = 1

    var body: some View {
        let style = status.style
        HStack(spacing: 4 * scale) {
            PhosphorIconView(icon: style.icon, tint: style.color)
                .frame(width: 16 * scale, height: 16 * scale)
            Text(style.label)
                .font(qlutchFont("NotoSansSC-SemiBold", 13 * scale))
                .foregroundStyle(style.color)
        }
    }
}

