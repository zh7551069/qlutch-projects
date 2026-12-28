import SwiftUI

/// Centered confirm card. Default is the outline + navy pair. Danger paints the lower button red.
enum PublicConfirmDialogVariant { case Default, Danger }

struct PublicConfirmDialog: View {
    var title: String
    var message: String
    var topLabel: String
    var bottomLabel: String
    var onTop: () -> Void
    var onBottom: () -> Void
    var onDismiss: () -> Void
    var variant: PublicConfirmDialogVariant = .Default
    var scale: CGFloat = 1

    private var dark: Bool { QlutchDarkTheme.active }
    private var cardBg: Color { QlutchDarkTheme.surface() }
    private var titleColor: Color { QlutchDarkTheme.ink() }
    private var messageColor: Color { QlutchDarkTheme.muted() }

    var body: some View {
        ZStack {
            (dark ? QlutchDarkTheme.scrim.opacity(0.72) : Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255).opacity(0.40))
                .ignoresSafeArea()
                .onTapGesture(perform: onDismiss)
            VStack(spacing: 0) {
                Text(title)
                    .font(qlutchFont("NotoSansSC-SemiBold", 16 * scale))
                    .foregroundStyle(titleColor)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity)
                Text(message)
                    .font(qlutchFont("NotoSansSC-Regular", 14 * scale))
                    .foregroundStyle(messageColor)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity)
                    .padding(.top, 12 * scale)
                button(topLabel, filled: false, fill: cardBg, text: titleColor, stroke: dark ? QlutchDarkTheme.border : QlutchDarkTheme.border(PublicTone.line), action: onTop)
                    .padding(.top, 26 * scale)
                button(
                    bottomLabel,
                    filled: !(dark && variant != .Danger),
                    fill: variant == .Danger ? Color(red: 225 / 255, green: 29 / 255, blue: 72 / 255) : (dark ? cardBg : PublicTone.navy),
                    text: (dark && variant != .Danger) ? QlutchDarkTheme.ink : .white,
                    stroke: (dark && variant != .Danger) ? QlutchDarkTheme.primaryStroke : nil,
                    strokeWidth: (dark && variant != .Danger) ? 2 : 1.5,
                    action: onBottom
                )
                .padding(.top, 14 * scale)
            }
            .padding(.horizontal, 20 * scale)
            .padding(.top, 28 * scale)
            .padding(.bottom, 20 * scale)
            .frame(width: 326 * scale)
            .background(cardBg, in: RoundedRectangle(cornerRadius: 32 * scale, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 32 * scale, style: .continuous).stroke(dark ? QlutchDarkTheme.border : Color.clear, lineWidth: 1.5 * scale))
            .onTapGesture {}
        }
    }

    private func button(
        _ label: String,
        filled: Bool,
        fill: Color,
        text: Color,
        stroke: Color? = nil,
        strokeWidth: CGFloat = 1.5,
        action: @escaping () -> Void
    ) -> some View {
        let edge = stroke ?? (filled ? nil : QlutchDarkTheme.border(PublicTone.line))
        return Button(action: action) {
            Text(label)
                .font(qlutchFont("NotoSansSC-SemiBold", 16 * scale))
                .foregroundStyle(text)
                .frame(maxWidth: .infinity)
                .frame(height: 52 * scale)
                .background(fill, in: Capsule())
                .overlay {
                    if let edge {
                        Capsule().strokeBorder(edge, lineWidth: strokeWidth * scale)
                    }
                }
        }
        .buttonStyle(.plain)
    }
}
