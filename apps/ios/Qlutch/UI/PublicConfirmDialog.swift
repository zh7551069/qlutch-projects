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

    var body: some View {
        ZStack {
            Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255)
                .opacity(0.40)
                .ignoresSafeArea()
                .onTapGesture(perform: onDismiss)
            VStack(spacing: 0) {
                Text(title)
                    .font(qlutchFont("NotoSansSC-SemiBold", 16 * scale))
                    .foregroundStyle(PublicTone.ink)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity)
                Text(message)
                    .font(qlutchFont("NotoSansSC-Regular", 14 * scale))
                    .foregroundStyle(PublicTone.muted)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity)
                    .padding(.top, 12 * scale)
                button(topLabel, filled: false, fill: .white, text: PublicTone.ink, action: onTop)
                    .padding(.top, 26 * scale)
                button(
                    bottomLabel,
                    filled: true,
                    fill: variant == .Danger ? Color(red: 225 / 255, green: 29 / 255, blue: 72 / 255) : PublicTone.navy,
                    text: .white,
                    action: onBottom
                )
                .padding(.top, 14 * scale)
            }
            .padding(.horizontal, 20 * scale)
            .padding(.top, 28 * scale)
            .padding(.bottom, 20 * scale)
            .frame(width: 326 * scale)
            .background(Color.white, in: RoundedRectangle(cornerRadius: 32 * scale, style: .continuous))
            .onTapGesture {}
        }
    }

    private func button(
        _ label: String,
        filled: Bool,
        fill: Color,
        text: Color,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            Text(label)
                .font(qlutchFont("NotoSansSC-SemiBold", 16 * scale))
                .foregroundStyle(text)
                .frame(maxWidth: .infinity)
                .frame(height: 52 * scale)
                .background(fill, in: Capsule())
                .overlay {
                    if !filled {
                        Capsule().strokeBorder(PublicTone.line, lineWidth: 1 * scale)
                    }
                }
        }
        .buttonStyle(.plain)
    }
}
