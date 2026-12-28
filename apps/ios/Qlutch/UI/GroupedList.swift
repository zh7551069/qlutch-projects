import SwiftUI

/// Settings rows from Bridge 09. Not the drawer PublicListRow.
enum GroupedListTrailing { case Chevron, Value, Toggle, Danger, ReadOnly }

let groupedListDangerWell = Color(red: 255 / 255, green: 240 / 255, blue: 235 / 255)
let groupedListSectionRadius: CGFloat = 20

func groupedListShowsWell(_ trailing: GroupedListTrailing, _ showLeading: Bool) -> Bool {
    if trailing == .ReadOnly { return false }
    if trailing == .Danger { return true }
    return showLeading
}

func groupedListShowsChevron(_ trailing: GroupedListTrailing) -> Bool {
    switch trailing {
    case .Chevron, .Value, .Danger: return true
    case .Toggle, .ReadOnly: return false
    }
}

func groupedListShowsValue(_ trailing: GroupedListTrailing) -> Bool {
    trailing == .Value || trailing == .ReadOnly
}

func groupedListWellColor(_ trailing: GroupedListTrailing) -> Color {
    trailing == .Danger ? groupedListDangerWell : QlutchDarkTheme.surface(PublicTone.ghost)
}

struct GroupedListSection<Content: View>: View {
    var scale: CGFloat = 1
    @ViewBuilder var content: () -> Content

    var body: some View {
        VStack(spacing: 0) { content() }
            .frame(width: 358 * scale)
            .background(QlutchDarkTheme.surface())
            .clipShape(RoundedRectangle(cornerRadius: groupedListSectionRadius * scale))
            .overlay(RoundedRectangle(cornerRadius: groupedListSectionRadius * scale).stroke(QlutchDarkTheme.active ? QlutchDarkTheme.border : .clear, lineWidth: 1.5 * scale))
    }
}

struct GroupedListRow<Icon: View>: View {
    let title: String
    let trailing: GroupedListTrailing
    var subtitle: String? = nil
    var valueText: String? = nil
    var toggleOn = false
    var showLeading = true
    var showSubtitle = true
    var showDivider = true
    var enabled = true
    var scale: CGFloat = 1
    var onClick: (() -> Void)? = nil
    var onToggle: ((Bool) -> Void)? = nil
    private let hasIcon: Bool
    @ViewBuilder var leadingIcon: () -> Icon

    init(
        title: String,
        trailing: GroupedListTrailing,
        subtitle: String? = nil,
        valueText: String? = nil,
        toggleOn: Bool = false,
        showLeading: Bool = true,
        showSubtitle: Bool = true,
        showDivider: Bool = true,
        enabled: Bool = true,
        scale: CGFloat = 1,
        onClick: (() -> Void)? = nil,
        onToggle: ((Bool) -> Void)? = nil,
        @ViewBuilder leadingIcon: @escaping () -> Icon
    ) {
        self.title = title
        self.trailing = trailing
        self.subtitle = subtitle
        self.valueText = valueText
        self.toggleOn = toggleOn
        self.showLeading = showLeading
        self.showSubtitle = showSubtitle
        self.showDivider = showDivider
        self.enabled = enabled
        self.scale = scale
        self.onClick = onClick
        self.onToggle = onToggle
        self.hasIcon = true
        self.leadingIcon = leadingIcon
    }

    var body: some View {
        let rowClick: (() -> Void)? = (trailing == .ReadOnly || trailing == .Toggle) ? nil : onClick
        VStack(spacing: 0) {
            HStack(spacing: 12 * scale) {
                if groupedListShowsWell(trailing, showLeading) {
                    ZStack {
                        if hasIcon { leadingIcon().frame(width: 18 * scale, height: 18 * scale) }
                        else if trailing == .Danger {
                            Circle().stroke(QlutchDarkTheme.ink(PublicTone.ink), lineWidth: 1.5 * scale).frame(width: 8 * scale, height: 8 * scale)
                        }
                    }
                    .frame(width: 36 * scale, height: 36 * scale)
                    .background(groupedListWellColor(trailing), in: RoundedRectangle(cornerRadius: 18 * scale))
                }
                VStack(alignment: .leading, spacing: 2 * scale) {
                    Text(title)
                        .font(qlutchFont("NotoSansSC-SemiBold", 16 * scale))
                        .foregroundStyle(QlutchDarkTheme.ink())
                        .lineLimit(1)
                        .frame(height: 22 * scale, alignment: .center)
                    if showSubtitle, let subtitle, !subtitle.isEmpty, trailing != .ReadOnly {
                        Text(subtitle)
                            .font(qlutchFont("NotoSansSC-Regular", 12 * scale))
                            .foregroundStyle(QlutchDarkTheme.muted())
                            .lineLimit(1)
                    }
                }
                Spacer(minLength: 0)
                if groupedListShowsValue(trailing), let valueText, !valueText.isEmpty {
                    Text(valueText)
                        .font(qlutchFont("NotoSansSC-Regular", 13 * scale))
                        .foregroundStyle(QlutchDarkTheme.muted())
                        .lineLimit(1)
                }
                if trailing == .Toggle {
                    Button(action: { if enabled { onToggle?(!toggleOn) } }) {
                        ZStack(alignment: toggleOn ? .trailing : .leading) {
                            Capsule().fill(toggleOn ? PublicTone.teal : QlutchDarkTheme.border(PublicTone.line))
                            Circle().fill(PublicTone.white)
                                .frame(width: 24 * scale, height: 24 * scale)
                                .shadow(color: Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255).opacity(0.16), radius: 1.5 * scale, y: 1 * scale)
                                .padding(2 * scale)
                        }
                        .frame(width: 48 * scale, height: 28 * scale)
                    }
                    .buttonStyle(.plain)
                    .disabled(!enabled)
                }
                if groupedListShowsChevron(trailing) {
                    PublicIconMark(icon: .Chevron, tint: QlutchDarkTheme.ink(PublicTone.ink).opacity(0.5))
                        .frame(width: 16 * scale, height: 16 * scale)
                }
            }
            .padding(.horizontal, 16 * scale)
            .padding(.vertical, 14 * scale)
            .frame(maxWidth: .infinity, alignment: .leading)
            .contentShape(Rectangle())
            .onTapGesture { if enabled { rowClick?() } }
            if showDivider {
                Rectangle().fill(QlutchDarkTheme.border(PublicTone.line)).frame(height: 1 * scale)
            }
        }
        .background(QlutchDarkTheme.surface())
    }
}

extension GroupedListRow where Icon == EmptyView {
    init(
        title: String,
        trailing: GroupedListTrailing,
        subtitle: String? = nil,
        valueText: String? = nil,
        toggleOn: Bool = false,
        showLeading: Bool = true,
        showSubtitle: Bool = true,
        showDivider: Bool = true,
        enabled: Bool = true,
        scale: CGFloat = 1,
        onClick: (() -> Void)? = nil,
        onToggle: ((Bool) -> Void)? = nil
    ) {
        self.title = title
        self.trailing = trailing
        self.subtitle = subtitle
        self.valueText = valueText
        self.toggleOn = toggleOn
        self.showLeading = showLeading
        self.showSubtitle = showSubtitle
        self.showDivider = showDivider
        self.enabled = enabled
        self.scale = scale
        self.onClick = onClick
        self.onToggle = onToggle
        self.hasIcon = false
        self.leadingIcon = { EmptyView() }
    }
}
