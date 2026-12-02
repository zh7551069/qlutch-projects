import SwiftUI

enum LearnMode {
    case memory, tutor, live
}

/// Floating card from the begin-learn freeze. On a 390-wide frame the collapsed
/// card starts at top 298 and the expanded card at top 271, left 16, width 358.
struct BeginLearnSheet: View {
    var expanded: Bool
    var mode: LearnMode
    var onMode: (LearnMode) -> Void
    var onExpand: () -> Void
    var onStart: () -> Void
    var onLive: () -> Void
    var onDismiss: () -> Void

    var body: some View {
        GeometryReader { proxy in
            let scale = proxy.size.width / 390
            let top = (expanded ? 271 : 298) * scale
            ZStack(alignment: .topLeading) {
                Color.black.opacity(0.4).ignoresSafeArea().onTapGesture(perform: onDismiss)
                VStack(spacing: 12) {
                    modeRow(ShellCopy.memory, ShellCopy.memorySub, ShellArt.memory, mode == .memory) { onMode(.memory) }
                    modeRow(ShellCopy.tutor, ShellCopy.tutorSub, ShellArt.tutor, mode == .tutor) { onMode(.tutor) }
                    modeRow(ShellCopy.live, ShellCopy.liveSub, HomeArt.fabGamepad, mode == .live) {
                        onMode(.live)
                        onLive()
                    }
                    if expanded {
                        lockedPractice
                    } else {
                        Button(action: onExpand) {
                            Text(ShellCopy.moreModes + "  ⌄")
                                .font(qlutchFont("NotoSansSC-ExtraBold", 15))
                                .foregroundStyle(ShellTone.muted)
                                .frame(maxWidth: .infinity)
                                .frame(height: 52)
                                .background(Color.white)
                                .clipShape(RoundedRectangle(cornerRadius: 22))
                                .overlay(RoundedRectangle(cornerRadius: 22).stroke(ShellTone.line, lineWidth: 1.5))
                        }
                        .buttonStyle(.plain)
                    }
                    ShellPrimaryButton(label: ShellCopy.start, action: onStart).padding(.top, 4)
                }
                .padding(.horizontal, 16)
                .padding(.top, 20)
                .padding(.bottom, 16)
                .frame(width: 358 * scale)
                .background(Color.white)
                .clipShape(RoundedRectangle(cornerRadius: 32))
                .shadow(color: Color.black.opacity(0.18), radius: 18, y: 8)
                .offset(x: 16 * scale, y: top)
            }
        }
    }

    private func modeRow(_ title: String, _ subtitle: String, _ art: String, _ selected: Bool, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 14) {
                ShellAsset(name: art).frame(width: 48, height: 48)
                VStack(alignment: .leading, spacing: 4) {
                    Text(title).font(qlutchFont("NotoSansSC-ExtraBold", 17)).foregroundStyle(ShellTone.ink)
                    Text(subtitle).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
                }
                Spacer()
            }
            .padding(.horizontal, 14)
            .frame(height: 75)
            .background(selected ? ShellTone.mint : Color.white)
            .clipShape(RoundedRectangle(cornerRadius: 22))
            .overlay(RoundedRectangle(cornerRadius: 22).stroke(selected ? ShellTone.mintLine : ShellTone.line, lineWidth: selected ? 2 : 1.5))
        }
        .buttonStyle(.plain)
    }

    private var lockedPractice: some View {
        HStack(spacing: 14) {
            ShellAsset(name: ShellArt.practice).frame(width: 52, height: 52)
            VStack(alignment: .leading, spacing: 4) {
                Text(ShellCopy.practice).font(qlutchFont("NotoSansSC-ExtraBold", 17)).foregroundStyle(ShellTone.ink)
                Text(ShellCopy.practiceSub).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
            }
            Spacer()
        }
        .padding(.horizontal, 14)
        .frame(height: 79)
        .background(ShellTone.chip)
        .clipShape(RoundedRectangle(cornerRadius: 22))
        .overlay(RoundedRectangle(cornerRadius: 22).stroke(ShellTone.line, lineWidth: 1.5))
    }
}
