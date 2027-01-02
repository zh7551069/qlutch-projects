import SwiftUI
import UIKit

enum MaterialsBridgeArt {
    static func image(_ name: String) -> UIImage? {
        if let url = Bundle.main.url(forResource: "mb-\(name)", withExtension: "png", subdirectory: "MaterialsBridgeAssets") {
            return UIImage(contentsOfFile: url.path)
        }
        return UIImage(named: "mb-\(name)")
    }
}

struct BridgeArt: View {
    let name: String
    var body: some View {
        if let image = MaterialsBridgeArt.image(name) {
            Image(uiImage: image).resizable().scaledToFit()
        } else {
            Color.clear
        }
    }
}

func bridgePx(_ px: CGFloat, _ scale: CGFloat) -> CGFloat { px * scale }

extension View {
    func bridgeCard(_ scale: CGFloat, radius: CGFloat = 22) -> some View {
        self.background(QlutchDarkTheme.surface(Color.white))
            .clipShape(RoundedRectangle(cornerRadius: bridgePx(radius, scale)))
            .shadow(color: Color.black.opacity(0.05), radius: bridgePx(5, scale), y: bridgePx(2, scale))
    }
}

struct BridgeCircleButton: View {
    let scale: CGFloat
    let icon: String
    var size: CGFloat = 42
    var elevated: Bool = true
    let action: () -> Void
    // 关闭钮按设计稿（D8-Magic-Import：closex 18×18）= 裸 18 盒 X 图标，无白圆底、无阴影；
    // 36 只作透明点击热区。学习材料弹框家族所有场景共用本组件，一处修改全部生效。其余图标保持调用方尺寸。
    private var isClose: Bool { icon == "close" }
    private var circle: CGFloat { isClose ? 36 : size }
    private var mark: CGFloat { isClose ? 18 : size * 0.42 }
    var body: some View {
        Button(action: action) {
            Group {
                if !elevated && icon == "back" {
                    HeaderBackChevron(scale: scale, box: 20)
                } else if !elevated && icon == "more" {
                    PackMoreDots(tint: QlutchDarkTheme.ink(Color(red: 8/255, green: 16/255, blue: 36/255)), dot: 3.8 * scale, pitch: 5.9 * scale)
                        .frame(width: 28 * scale, height: 28 * scale)
                } else {
                    BridgeArt(name: icon)
                        .frame(width: bridgePx(mark, scale), height: bridgePx(mark, scale))
                }
            }
            .frame(width: bridgePx(circle, scale), height: bridgePx(circle, scale))
            .background(isClose ? Color.clear : QlutchDarkTheme.surface(Color.white))
            .clipShape(Circle())
            .shadow(color: (elevated && !isClose) ? Color.black.opacity(0.06) : .clear, radius: (elevated && !isClose) ? bridgePx(4, scale) : 0, y: (elevated && !isClose) ? bridgePx(2, scale) : 0)
        }.buttonStyle(.plain)
    }
}

struct BridgePrimaryButton: View {
    let label: String
    let scale: CGFloat
    var enabled: Bool = true
    var color: Color = Color(red: 11/255, green: 18/255, blue: 32/255)
    var icon: String? = nil
    var showsMoveIcon: Bool = false
    let action: () -> Void
    private var themedPrimary: Bool {
        let navy = color == Color(red: 11/255, green: 18/255, blue: 32/255)
            || color == Color(red: 16/255, green: 20/255, blue: 40/255)
            || color == Color(red: 13/255, green: 20/255, blue: 41/255)
        return enabled && navy && QlutchDarkTheme.active
    }
    var body: some View {
        Button(action: action) {
            HStack(spacing: bridgePx(8, scale)) {
                if showsMoveIcon { BridgeMoveButtonGlyph(scale: scale) }
                else if let icon { BridgeArt(name: icon).frame(width: bridgePx(22, scale), height: bridgePx(22, scale)) }
                Text(label).font(.system(size: bridgePx(16, scale), weight: .semibold)).foregroundStyle(themedPrimary ? QlutchDarkTheme.ink : .white)
            }
            .frame(maxWidth: .infinity)
            .frame(height: bridgePx(50, scale))
            .background(enabled ? (themedPrimary ? QlutchDarkTheme.page : color) : Color(red: 102/255, green: 117/255, blue: 143/255))
            .clipShape(RoundedRectangle(cornerRadius: bridgePx(25, scale)))
            .overlay(
                RoundedRectangle(cornerRadius: bridgePx(25, scale))
                    .stroke(themedPrimary ? QlutchDarkTheme.primaryStroke : Color.clear, lineWidth: themedPrimary ? 2 : 0)
            )
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
    }
}

struct BridgeShortcut: View {
    let label: String
    let art: String?
    let scale: CGFloat
    let width: CGFloat
    let height: CGFloat
    let action: () -> Void
    var body: some View {
        Button(action: action) {
            VStack(spacing: bridgePx(12, scale)) {
                if let art {
                    BridgeArt(name: art)
                        .frame(width: bridgePx(50, scale), height: bridgePx(50, scale))
                } else {
                    Color.clear.frame(width: bridgePx(50, scale), height: bridgePx(50, scale))
                }
                Text(label).font(.system(size: bridgePx(15, scale), weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(Color.black))
            }
            .frame(width: bridgePx(width, scale), height: bridgePx(height, scale))
            .bridgeCard(scale, radius: 22)
        }.buttonStyle(.plain)
    }
}

struct BridgeShareCard: View {
    let scale: CGFloat
    let action: () -> Void
    var body: some View {
        Button(action: action) {
            HStack(spacing: bridgePx(10, scale)) {
                BridgeArt(name: "coin").frame(width: bridgePx(34, scale), height: bridgePx(34, scale))
                VStack(alignment: .leading, spacing: bridgePx(2, scale)) {
                    Text("分享知识包，赚金币").font(.custom("NotoSansSCShare-Medium", fixedSize: bridgePx(12.5, scale))).foregroundStyle(QlutchDarkTheme.ink(Color(red: 0, green: 0, blue: 0)))
                    Text("每次保存 +250 金币").font(.custom("NotoSansSCShare-Regular", fixedSize: bridgePx(11, scale))).foregroundStyle(QlutchDarkTheme.muted(Color(red: 103/255, green: 110/255, blue: 125/255)))
                }
                Spacer()
                BridgeArt(name: "share-arrow").frame(width: bridgePx(24, scale), height: bridgePx(24, scale))
            }
            .padding(.horizontal, bridgePx(17, scale))
            .frame(maxWidth: .infinity)
            .frame(height: bridgePx(72, scale))
            .bridgeCard(scale, radius: 16)
        }.buttonStyle(.plain)
    }
}

struct BridgeCardFace: View {
    let question: String
    let answer: String?
    let scale: CGFloat
    var selected: Bool? = nil
    var onMore: (() -> Void)? = nil
    var onToggle: (() -> Void)? = nil
    var menuExpanded: Bool = false
    var onDismissMenu: (() -> Void)? = nil
    var menuRows: [(String, String?)] = []
    var onMenuPick: ((Int) -> Void)? = nil
    var body: some View {
        ZStack(alignment: .topTrailing) {
            VStack(alignment: .leading, spacing: bridgePx(8, scale)) {
                Text(question).font(.system(size: bridgePx(14, scale), weight: .medium)).foregroundStyle(QlutchDarkTheme.ink(Color.black)).lineLimit(2)
                Rectangle().fill(QlutchDarkTheme.border(Color(red: 232/255, green: 235/255, blue: 239/255))).frame(height: bridgePx(1, scale))
                if let answer, !answer.isEmpty {
                    Text(answer)
                        .font(.system(size: bridgePx(12, scale), weight: .medium))
                        .foregroundStyle(Color(red: 36/255, green: 92/255, blue: 62/255))
                        .padding(.horizontal, bridgePx(6, scale))
                        .padding(.vertical, bridgePx(2, scale))
                        .background(Color(red: 220/255, green: 252/255, blue: 231/255))
                        .clipShape(RoundedRectangle(cornerRadius: bridgePx(4, scale)))
                }
            }
            .padding(.trailing, bridgePx(28, scale))
            .frame(maxWidth: .infinity, alignment: .leading)
            if let onMore {
                Button(action: onMore) {
                    BridgeArt(name: "more-vert").frame(width: bridgePx(18, scale), height: bridgePx(18, scale))
                }.buttonStyle(.plain)
                .overlay(alignment: .topTrailing) {
                    if menuExpanded, let onMenuPick {
                        BridgeMenu(scale: scale, rows: menuRows, onPick: onMenuPick)
                            .offset(x: bridgePx(4, scale), y: bridgePx(28, scale))
                            .zIndex(20)
                    }
                }
            }
            if let selected {
                RoundedRectangle(cornerRadius: bridgePx(6, scale))
                    .fill(selected ? (QlutchDarkTheme.active ? QlutchDarkTheme.page : Color(red: 15/255, green: 23/255, blue: 41/255)) : QlutchDarkTheme.surface(Color.white))
                    .overlay(RoundedRectangle(cornerRadius: bridgePx(6, scale)).stroke(selected && QlutchDarkTheme.active ? QlutchDarkTheme.primaryStroke : Color(red: 56/255, green: 66/255, blue: 84/255), lineWidth: selected ? (QlutchDarkTheme.active ? 1.6 : 0) : 1.6))
                    .frame(width: bridgePx(23, scale), height: bridgePx(23, scale))
                    .overlay {
                        if selected { BridgeArt(name: "check").frame(width: bridgePx(14, scale), height: bridgePx(14, scale)) }
                    }
                    .frame(maxHeight: .infinity, alignment: .center)
            }
        }
        .padding(.leading, bridgePx(17, scale))
        .padding(.trailing, bridgePx(12, scale))
        .padding(.vertical, bridgePx(10, scale))
        .bridgeCard(scale, radius: 22)
        .zIndex(menuExpanded ? 30 : 0)
        .contentShape(Rectangle())
        .onTapGesture {
            if menuExpanded {
                onDismissMenu?()
            } else {
                onToggle?()
            }
        }
    }
}

struct BridgeSheetHeader: View {
    let title: String
    let scale: CGFloat
    var leading: String = "close"
    let onClose: () -> Void
    var body: some View {
        HStack {
            BridgeCircleButton(scale: scale, icon: leading, action: onClose)
            Text(title).font(.system(size: bridgePx(17, scale), weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 18/255, green: 23/255, blue: 38/255))).frame(maxWidth: .infinity)
            Color.clear.frame(width: bridgePx(42, scale), height: bridgePx(42, scale))
        }
    }
}

struct BridgeMenu: View {
    let scale: CGFloat
    let rows: [(String, String?)]
    let onPick: (Int) -> Void
    var body: some View {
        VStack(spacing: 0) {
            ForEach(rows.indices, id: \.self) { index in
                if index > 0 { Color(red: 241/255, green: 242/255, blue: 245/255).frame(height: bridgePx(1, scale)) }
                Button { onPick(index) } label: {
                    HStack {
                        Text(rows[index].0).font(.system(size: bridgePx(16, scale))).foregroundStyle(QlutchDarkTheme.ink(Color(red: 15/255, green: 23/255, blue: 42/255)))
                        Spacer()
                        if let icon = rows[index].1 {
                            if icon.hasPrefix("card-") {
                                BridgeCardMenuGlyph(kind: icon, scale: scale)
                            } else {
                                BridgeArt(name: icon).frame(width: bridgePx(22, scale), height: bridgePx(22, scale))
                            }
                        }
                    }
                    .padding(.horizontal, bridgePx(16, scale))
                    .frame(height: bridgePx(42, scale))
                }.buttonStyle(.plain)
            }
        }
        .frame(width: bridgePx(213, scale))
        .background(QlutchDarkTheme.surface(Color.white))
        .clipShape(RoundedRectangle(cornerRadius: bridgePx(16, scale)))
        .shadow(color: Color.black.opacity(0.12), radius: bridgePx(12, scale), y: bridgePx(8, scale))
    }
}

struct BridgeSettingRow: View {
    let label: String
    let on: Bool
    let scale: CGFloat
    let onToggle: () -> Void
    var body: some View {
        HStack {
            Text(label).font(.system(size: bridgePx(15, scale), weight: .medium)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 16/255, green: 22/255, blue: 40/255)))
            Spacer()
            Button(action: onToggle) {
                ZStack(alignment: on ? .trailing : .leading) {
                    Capsule().fill(on ? Color(red: 35/255, green: 197/255, blue: 96/255) : (QlutchDarkTheme.active ? QlutchDarkTheme.border : Color(red: 229/255, green: 231/255, blue: 235/255)))
                    Circle().fill(Color.white).frame(width: bridgePx(26, scale), height: bridgePx(26, scale)).padding(bridgePx(3, scale))
                }
                .frame(width: bridgePx(50, scale), height: bridgePx(32, scale))
            }.buttonStyle(.plain)
        }
        .frame(height: bridgePx(36, scale))
    }
}

struct BridgeImportRow: View {
    let label: String
    let icon: String
    let scale: CGFloat
    let action: () -> Void
    var body: some View {
        Button(action: action) {
            HStack(spacing: bridgePx(14, scale)) {
                BridgeArt(name: icon)
                    .frame(width: bridgePx(22, scale), height: bridgePx(22, scale))
                    .frame(width: bridgePx(38, scale), height: bridgePx(38, scale))
                    .background(QlutchDarkTheme.surface(Color(red: 244/255, green: 246/255, blue: 248/255)))
                    .clipShape(Circle())
                Text(label).font(.system(size: bridgePx(16, scale), weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 5/255, green: 13/255, blue: 31/255)))
                Spacer()
                BridgeArt(name: "chevron").frame(width: bridgePx(18, scale), height: bridgePx(18, scale))
            }
            .padding(.horizontal, bridgePx(16, scale))
            .frame(height: bridgePx(78, scale))
        }.buttonStyle(.plain)
    }
}

struct BridgeOptionList: View {
    let scale: CGFloat
    let labels: [String]
    let onPick: (Int) -> Void
    var body: some View {
        VStack(spacing: 0) {
            ForEach(labels.indices, id: \.self) { index in
                if index > 0 { Color(red: 233/255, green: 238/255, blue: 242/255).frame(height: bridgePx(1, scale)) }
                BridgeImportRow(label: labels[index], icon: index == 2 ? "src-files" : (index == 1 ? "src-photos" : "src-camera"), scale: scale) { onPick(index) }
            }
        }
        .overlay(RoundedRectangle(cornerRadius: bridgePx(24, scale)).stroke(QlutchDarkTheme.border(Color(red: 225/255, green: 232/255, blue: 239/255)), lineWidth: bridgePx(1.5, scale)))
        .clipShape(RoundedRectangle(cornerRadius: bridgePx(24, scale)))
    }
}

private struct BridgeMenuGlyphPart {
    let data: String
    let viewW: CGFloat
    let viewH: CGFloat
    let left: CGFloat
    let top: CGFloat
    let width: CGFloat
    let height: CGFloat
    let color: Color
    let stroke: CGFloat
}

private let bridgeMenuInk = Color(red: 15/255, green: 23/255, blue: 42/255)
private let bridgeMenuMoveInk = Color(red: 31/255, green: 41/255, blue: 56/255)
private let bridgeMenuStarFill = Color(red: 244/255, green: 158/255, blue: 11/255)

private let bridgeStarOutlinePath = "M19.1789 6.98316C19.093 6.71893 18.9307 6.48604 18.7127 6.31384C18.4946 6.14164 18.2304 6.03784 17.9534 6.01551L12.8831 5.60644L10.9255 0.872146C10.8196 0.614177 10.6394 0.393516 10.4078 0.238218C10.1762 0.0829201 9.90367 0 9.62482 0C9.34597 0 9.07342 0.0829201 8.84181 0.238218C8.61021 0.393516 8.43002 0.614177 8.32415 0.872146L6.36821 5.60558L1.29532 6.01551C1.0179 6.03897 0.753565 6.14378 0.535442 6.31681C0.31732 6.48984 0.15511 6.72338 0.0691337 6.98819C-0.0168421 7.253 -0.0227596 7.5373 0.0521225 7.80545C0.127005 8.07361 0.279356 8.31371 0.49009 8.49566L4.35728 11.8326L3.17907 16.8221C3.11318 17.0932 3.12931 17.3778 3.22543 17.6396C3.32154 17.9015 3.4933 18.1289 3.7189 18.293C3.9445 18.4571 4.21377 18.5505 4.49252 18.5613C4.77128 18.572 5.04695 18.4997 5.28454 18.3536L9.62439 15.6826L13.9668 18.3536C14.2045 18.498 14.4796 18.5689 14.7575 18.5573C15.0354 18.5457 15.3036 18.4522 15.5285 18.2885C15.7533 18.1247 15.9247 17.8981 16.021 17.6372C16.1173 17.3763 16.1342 17.0927 16.0697 16.8221L14.8872 11.8318L18.7544 8.4948C18.9668 8.31315 19.1206 8.07254 19.1961 7.80343C19.2717 7.53433 19.2657 7.24885 19.1789 6.98316ZM17.8606 7.45324L13.6755 11.0626C13.58 11.1449 13.509 11.2518 13.4702 11.3717C13.4314 11.4916 13.4263 11.6198 13.4555 11.7424L14.7342 17.1393C14.7375 17.1467 14.7379 17.1551 14.7351 17.1628C14.7324 17.1705 14.7269 17.1768 14.7196 17.1805C14.7042 17.1925 14.6999 17.19 14.687 17.1805L9.98446 14.2887C9.87616 14.2221 9.75152 14.1869 9.62439 14.1869C9.49725 14.1869 9.37261 14.2221 9.26431 14.2887L4.56181 17.1822C4.54892 17.19 4.54548 17.1925 4.52915 17.1822C4.5219 17.1785 4.51634 17.1722 4.51362 17.1645C4.5109 17.1568 4.51123 17.1484 4.51454 17.141L5.79329 11.7441C5.82244 11.6215 5.81733 11.4933 5.77853 11.3734C5.73973 11.2535 5.66873 11.1466 5.57329 11.0643L1.38814 7.45496C1.37782 7.44636 1.36837 7.43863 1.37696 7.41199C1.38556 7.38535 1.39243 7.38879 1.40532 7.38707L6.89845 6.94363C7.02444 6.93282 7.14501 6.88748 7.2469 6.81258C7.34879 6.73768 7.42804 6.63613 7.47595 6.5191L9.59173 1.39636C9.59861 1.38176 9.60118 1.37488 9.62181 1.37488C9.64243 1.37488 9.64501 1.38176 9.65189 1.39636L11.7728 6.5191C11.8212 6.63617 11.9009 6.73761 12.0033 6.81222C12.1057 6.88683 12.2266 6.93171 12.3529 6.94191L17.846 7.38535C17.8589 7.38535 17.8667 7.38535 17.8744 7.41027C17.8821 7.43519 17.8744 7.44465 17.8606 7.45324Z"
private let bridgeStarFilledPath = "M17.5361 7.94239L13.92 11.0627L15.0217 15.729C15.0825 15.9823 15.0668 16.248 14.9767 16.4924C14.8866 16.7368 14.7261 16.949 14.5154 17.1023C14.3047 17.2555 14.0534 17.3428 13.7931 17.3533C13.5328 17.3637 13.2752 17.2968 13.053 17.161L8.99493 14.6635L4.93448 17.161C4.71224 17.296 4.45499 17.3623 4.19515 17.3515C3.9353 17.3407 3.68447 17.2532 3.47423 17.1001C3.264 16.947 3.10377 16.7351 3.01371 16.4911C2.92365 16.2471 2.9078 15.982 2.96814 15.729L4.07386 11.0627L0.457785 7.94239C0.261149 7.77244 0.118939 7.54833 0.0489135 7.29804C-0.0211117 7.04775 -0.0158481 6.78238 0.0640469 6.53507C0.143942 6.28775 0.294927 6.06946 0.498147 5.90744C0.701367 5.74543 0.947815 5.64687 1.20671 5.62408L5.94778 5.24158L7.77671 0.815513C7.87571 0.574295 8.0442 0.367963 8.26076 0.222749C8.47732 0.0775357 8.73218 0 8.99292 0C9.25366 0 9.50851 0.0775357 9.72508 0.222749C9.94164 0.367963 10.1101 0.574295 10.2091 0.815513L12.0372 5.24158L16.7783 5.62408C17.0377 5.64602 17.2849 5.74403 17.4889 5.90582C17.6928 6.06761 17.8445 6.286 17.9249 6.53361C18.0053 6.78122 18.0108 7.04706 17.9408 7.2978C17.8708 7.54855 17.7283 7.77305 17.5313 7.94319L17.5361 7.94239Z"
private let bridgeEditPath = "M16.7845 4.24339L12.9448 0.402839C12.8171 0.275125 12.6655 0.173816 12.4987 0.104696C12.3318 0.0355758 12.153 0 11.9724 0C11.7918 0 11.613 0.0355758 11.4461 0.104696C11.2793 0.173816 11.1277 0.275125 11 0.402839L0.403054 11.0007C0.274817 11.1279 0.173148 11.2793 0.103956 11.4462C0.0347642 11.613 -0.000570143 11.792 0.0000069566 11.9726V15.8132C0.0000069566 16.1778 0.144873 16.5276 0.402735 16.7854C0.660598 17.0433 1.01033 17.1882 1.37501 17.1882H5.21555C5.39619 17.1887 5.57513 17.1534 5.74199 17.0842C5.90885 17.015 6.06029 16.9133 6.18751 16.7851L16.7845 6.18815C16.9122 6.06047 17.0135 5.90887 17.0826 5.74203C17.1517 5.57519 17.1873 5.39636 17.1873 5.21577C17.1873 5.03517 17.1517 4.85635 17.0826 4.68951C17.0135 4.52266 16.9122 4.37107 16.7845 4.24339ZM5.21555 15.8132H1.37501V11.9726L8.93751 4.4101L12.7781 8.25065L5.21555 15.8132ZM13.75 7.27784L9.90946 3.43815L11.972 1.37565L15.8125 5.21534L13.75 7.27784Z"
private let bridgeSharePath = "M15.125 8.25054V16.5005C15.125 16.8652 14.9801 17.2149 14.7223 17.4728C14.4644 17.7307 14.1147 17.8755 13.75 17.8755H1.375C1.01033 17.8755 0.660591 17.7307 0.402728 17.4728C0.144866 17.2149 0 16.8652 0 16.5005V8.25054C0 7.88587 0.144866 7.53613 0.402728 7.27827C0.660591 7.02041 1.01033 6.87554 1.375 6.87554H3.4375C3.61984 6.87554 3.7947 6.94797 3.92364 7.07691C4.05257 7.20584 4.125 7.3807 4.125 7.56304C4.125 7.74538 4.05257 7.92025 3.92364 8.04918C3.7947 8.17811 3.61984 8.25054 3.4375 8.25054H1.375V16.5005H13.75V8.25054H11.6875C11.5052 8.25054 11.3303 8.17811 11.2014 8.04918C11.0724 7.92025 11 7.74538 11 7.56304C11 7.3807 11.0724 7.20584 11.2014 7.07691C11.3303 6.94797 11.5052 6.87554 11.6875 6.87554H13.75C14.1147 6.87554 14.4644 7.02041 14.7223 7.27827C14.9801 7.53613 15.125 7.88587 15.125 8.25054ZM4.61141 4.61195L6.875 2.34749V10.313C6.875 10.4954 6.94743 10.6702 7.07636 10.7992C7.2053 10.9281 7.38016 11.0005 7.5625 11.0005C7.74484 11.0005 7.91971 10.9281 8.04864 10.7992C8.17757 10.6702 8.25 10.4954 8.25 10.313V2.34749L10.5136 4.61195C10.6426 4.74095 10.8176 4.81342 11 4.81342C11.1824 4.81342 11.3574 4.74095 11.4864 4.61195C11.6154 4.48294 11.6879 4.30798 11.6879 4.12554C11.6879 3.9431 11.6154 3.76814 11.4864 3.63913L8.04891 0.201635C7.98506 0.137713 7.90923 0.0870039 7.82577 0.0524059C7.74231 0.017808 7.65285 0 7.5625 0C7.47215 0 7.38269 0.017808 7.29923 0.0524059C7.21577 0.0870039 7.13994 0.137713 7.07609 0.201635L3.63859 3.63913C3.50959 3.76814 3.43712 3.9431 3.43712 4.12554C3.43712 4.30798 3.50959 4.48294 3.63859 4.61195C3.7676 4.74095 3.94256 4.81342 4.125 4.81342C4.30744 4.81342 4.4824 4.74095 4.61141 4.61195Z"
private let bridgeDeletePath = "M15.8125 2.75H12.375V2.0625C12.375 1.51549 12.1577 0.990886 11.7709 0.604092C11.3841 0.217299 10.8595 0 10.3125 0H6.1875C5.64049 0 5.11589 0.217299 4.72909 0.604092C4.3423 0.990886 4.125 1.51549 4.125 2.0625V2.75H0.6875C0.505164 2.75 0.330295 2.82243 0.201364 2.95136C0.072433 3.0803 0 3.25516 0 3.4375C0 3.61984 0.072433 3.7947 0.201364 3.92364C0.330295 4.05257 0.505164 4.125 0.6875 4.125H1.375V16.5C1.375 16.8647 1.51987 17.2144 1.77773 17.4723C2.03559 17.7301 2.38533 17.875 2.75 17.875H13.75C14.1147 17.875 14.4644 17.7301 14.7223 17.4723C14.9801 17.2144 15.125 16.8647 15.125 16.5V4.125H15.8125C15.9948 4.125 16.1697 4.05257 16.2986 3.92364C16.4276 3.7947 16.5 3.61984 16.5 3.4375C16.5 3.25516 16.4276 3.0803 16.2986 2.95136C16.1697 2.82243 15.9948 2.75 15.8125 2.75ZM5.5 2.0625C5.5 1.88016 5.57243 1.7053 5.70136 1.57636C5.8303 1.44743 6.00516 1.375 6.1875 1.375H10.3125C10.4948 1.375 10.6697 1.44743 10.7986 1.57636C10.9276 1.7053 11 1.88016 11 2.0625V2.75H5.5V2.0625ZM13.75 16.5H2.75V4.125H13.75V16.5ZM6.875 7.5625V13.0625C6.875 13.2448 6.80257 13.4197 6.67364 13.5486C6.5447 13.6776 6.36984 13.75 6.1875 13.75C6.00516 13.75 5.8303 13.6776 5.70136 13.5486C5.57243 13.4197 5.5 13.2448 5.5 13.0625V7.5625C5.5 7.38016 5.57243 7.2053 5.70136 7.07636C5.8303 6.94743 6.00516 6.875 6.1875 6.875C6.36984 6.875 6.5447 6.94743 6.67364 7.07636C6.80257 7.2053 6.875 7.38016 6.875 7.5625ZM11 7.5625V13.0625C11 13.2448 10.9276 13.4197 10.7986 13.5486C10.6697 13.6776 10.4948 13.75 10.3125 13.75C10.1302 13.75 9.95529 13.6776 9.82636 13.5486C9.69743 13.4197 9.625 13.2448 9.625 13.0625V7.5625C9.625 7.38016 9.69743 7.2053 9.82636 7.07636C9.95529 6.94743 10.1302 6.875 10.3125 6.875C10.4948 6.875 10.6697 6.94743 10.7986 7.07636C10.9276 7.2053 11 7.38016 11 7.5625Z"
private let bridgeMoveLinePath = "M0.850006 0.850098H8.18334"
private let bridgeMoveFolderPath = "M0.850006 6.35019V2.68352C0.850006 2.19729 1.04316 1.73097 1.38698 1.38716C1.73079 1.04334 2.19711 0.850186 2.68334 0.850186H6.25834C6.56495 0.84718 6.86742 0.921125 7.13806 1.06525C7.40871 1.20938 7.63888 1.41909 7.80751 1.67519L8.55001 2.77519C8.71694 3.02867 8.9442 3.23675 9.21138 3.38074C9.47857 3.52473 9.77732 3.60014 10.0808 3.60019H17.35C17.8362 3.60019 18.3026 3.79334 18.6464 4.13716C18.9902 4.48097 19.1833 4.94729 19.1833 5.43352V14.6002C19.1833 15.0864 18.9902 15.5527 18.6464 15.8965C18.3026 16.2404 17.8362 16.4335 17.35 16.4335H2.68334C2.19711 16.4335 1.73079 16.2404 1.38698 15.8965C1.04316 15.5527 0.850006 15.0864 0.850006 14.6002V13.6835"
private let bridgeMoveArrowPath = "M0.850006 6.3501L3.60001 3.6001L0.850006 0.850098"

private func bridgeCardMenuParts(_ kind: String) -> [BridgeMenuGlyphPart] {
    switch kind {
    case "card-star-outline":
        return [BridgeMenuGlyphPart(data: bridgeStarOutlinePath, viewW: 20, viewH: 19, left: 1.38, top: 1.38, width: 19.25, height: 18.56, color: bridgeMenuInk, stroke: 0)]
    case "card-star-filled":
        let frame = (22 - 20.57) / 2
        return [BridgeMenuGlyphPart(data: bridgeStarFilledPath, viewW: 18, viewH: 18, left: frame + 1.29, top: frame + 1.29, width: 17.99, height: 17.35, color: bridgeMenuStarFill, stroke: 0)]
    case "card-edit":
        return [BridgeMenuGlyphPart(data: bridgeEditPath, viewW: 18, viewH: 18, left: 2.75, top: 2.06, width: 17.19, height: 17.19, color: bridgeMenuInk, stroke: 0)]
    case "card-share":
        return [BridgeMenuGlyphPart(data: bridgeSharePath, viewW: 16, viewH: 18, left: 3.44, top: 1.37, width: 15.13, height: 17.88, color: bridgeMenuInk, stroke: 0)]
    case "card-delete":
        return [BridgeMenuGlyphPart(data: bridgeDeletePath, viewW: 17, viewH: 18, left: 2.75, top: 1.38, width: 16.5, height: 17.88, color: bridgeMenuInk, stroke: 0)]
    case "card-move":
        return [
            BridgeMenuGlyphPart(data: bridgeMoveLinePath, viewW: 10, viewH: 2, left: 0.98, top: 11.07, width: 9.03, height: 1.7, color: bridgeMenuMoveInk, stroke: 1.7),
            BridgeMenuGlyphPart(data: bridgeMoveFolderPath, viewW: 21, viewH: 18, left: 0.98, top: 1.9, width: 20.03, height: 17.28, color: bridgeMenuMoveInk, stroke: 1.7),
            BridgeMenuGlyphPart(data: bridgeMoveArrowPath, viewW: 5, viewH: 8, left: 5.57, top: 8.32, width: 4.45, height: 7.2, color: bridgeMenuMoveInk, stroke: 1.7),
        ]
    default:
        return []
    }
}

struct BridgeCardMenuGlyph: View {
    let kind: String
    let scale: CGFloat
    var body: some View {
        Canvas { context, size in
            let unit = size.width / 22
            for part in bridgeCardMenuParts(kind) {
                var ctx = context
                ctx.translateBy(x: part.left * unit, y: part.top * unit)
                ctx.scaleBy(x: part.width / part.viewW * unit, y: part.height / part.viewH * unit)
                let path = materialsMenuSvgPath(part.data)
                if part.stroke > 0 {
                    ctx.stroke(path, with: .color(part.color), style: StrokeStyle(lineWidth: part.stroke, lineCap: .round, lineJoin: .round))
                } else {
                    ctx.fill(path, with: .color(part.color))
                }
            }
        }
        .frame(width: bridgePx(22, scale), height: bridgePx(22, scale))
    }
}

struct BridgeTitleFilledStar: View {
    let scale: CGFloat
    var body: some View {
        Canvas { context, size in
            let unit = size.width / 22
            let glyph: CGFloat = 19
            let left = (22 - glyph) / 2
            let top = (21 - glyph) / 2
            var ctx = context
            ctx.translateBy(x: left * unit, y: top * unit)
            ctx.scaleBy(x: glyph / 18 * unit, y: glyph / 18 * unit)
            ctx.fill(materialsMenuSvgPath(bridgeStarFilledPath), with: .color(bridgeMenuStarFill))
        }
        .frame(width: bridgePx(22, scale), height: bridgePx(21, scale))
    }
}

func materialsMenuSvgPath(_ data: String) -> Path {
    var path = Path()
    let chars = Array(data)
    var index = 0
    var cx: CGFloat = 0
    var cy: CGFloat = 0
    var command: Character = "M"
    func skip() {
        while index < chars.count {
            let c = chars[index]
            if c == " " || c == "," || c == "\n" || c == "\t" { index += 1 } else { break }
        }
    }
    func number() -> CGFloat? {
        skip()
        guard index < chars.count else { return nil }
        let start = index
        if chars[index] == "-" || chars[index] == "+" { index += 1 }
        var saw = false
        while index < chars.count {
            let c = chars[index]
            if c.isNumber || c == "." { saw = true; index += 1 } else { break }
        }
        if saw, index < chars.count, chars[index] == "e" || chars[index] == "E" {
            index += 1
            if index < chars.count, chars[index] == "-" || chars[index] == "+" { index += 1 }
            while index < chars.count, chars[index].isNumber { index += 1 }
        }
        guard saw, let value = Double(String(chars[start..<index])) else {
            index = start
            return nil
        }
        return CGFloat(value)
    }
    while index < chars.count {
        skip()
        if index >= chars.count { break }
        if chars[index].isLetter {
            command = chars[index]
            index += 1
        }
        switch command {
        case "M":
            guard let x = number(), let y = number() else { return path }
            path.move(to: CGPoint(x: x, y: y))
            cx = x
            cy = y
            command = "L"
        case "L":
            guard let x = number(), let y = number() else { return path }
            path.addLine(to: CGPoint(x: x, y: y))
            cx = x
            cy = y
        case "H":
            guard let x = number() else { return path }
            path.addLine(to: CGPoint(x: x, y: cy))
            cx = x
        case "V":
            guard let y = number() else { return path }
            path.addLine(to: CGPoint(x: cx, y: y))
            cy = y
        case "C":
            guard let x1 = number(), let y1 = number(), let x2 = number(), let y2 = number(), let x = number(), let y = number() else { return path }
            path.addCurve(to: CGPoint(x: x, y: y), control1: CGPoint(x: x1, y: y1), control2: CGPoint(x: x2, y: y2))
            cx = x
            cy = y
        case "Z", "z":
            path.closeSubpath()
            command = " "
        default:
            return path
        }
    }
    return path
}

// D3/D4/D5 右上关闭。只给这三页用，不改 BridgeSheetHeader 默认的左侧裸叉，也不改 BridgeCircleButton 对 close 的画法。
private let bridgeSheetCloseXSmallPath = "M10.2826 9.22193C10.4234 9.36282 10.5026 9.55392 10.5026 9.75318C10.5026 9.95243 10.4234 10.1435 10.2826 10.2844C10.1417 10.4253 9.95056 10.5045 9.7513 10.5045C9.55204 10.5045 9.36095 10.4253 9.22005 10.2844L5.25193 6.31505L1.28255 10.2832C1.14165 10.4241 0.950558 10.5032 0.751301 10.5032C0.552044 10.5032 0.360947 10.4241 0.220051 10.2832C0.0791548 10.1423 2.96917e-09 9.95118 0 9.75193C-2.96917e-09 9.55267 0.0791548 9.36157 0.220051 9.22068L4.18943 5.25255L0.221301 1.28318C0.0804046 1.14228 0.00125003 0.951183 0.00125003 0.751926C0.00125003 0.552669 0.0804046 0.361572 0.221301 0.220676C0.362197 0.0797797 0.553293 0.000624897 0.752551 0.000624895C0.951808 0.000624893 1.1429 0.0797797 1.2838 0.220676L5.25193 4.19005L9.2213 0.220051C9.3622 0.0791546 9.55329 -3.31963e-09 9.75255 0C9.95181 3.31963e-09 10.1429 0.0791546 10.2838 0.220051C10.4247 0.360947 10.5039 0.552043 10.5039 0.751301C10.5039 0.950558 10.4247 1.14165 10.2838 1.28255L6.31443 5.25255L10.2826 9.22193Z"
private let bridgeSheetCloseXBoldPath = "M11.5679 10.3747C11.7264 10.5332 11.8154 10.7482 11.8154 10.9723C11.8154 11.1965 11.7264 11.4115 11.5679 11.57C11.4094 11.7285 11.1944 11.8175 10.9702 11.8175C10.746 11.8175 10.5311 11.7285 10.3726 11.57L5.90842 7.10443L1.44287 11.5686C1.28436 11.7271 1.06938 11.8161 0.845214 11.8161C0.621049 11.8161 0.406066 11.7271 0.247557 11.5686C0.0890491 11.4101 3.34031e-09 11.1951 0 10.9709C-3.34031e-09 10.7468 0.0890492 10.5318 0.247557 10.3733L4.7131 5.90912L0.248963 1.44357C0.0904552 1.28506 0.00140628 1.07008 0.00140628 0.845917C0.00140628 0.621752 0.0904552 0.406769 0.248963 0.24826C0.407472 0.0897521 0.622455 0.000703009 0.84662 0.000703007C1.07078 0.000703005 1.28577 0.0897521 1.44428 0.24826L5.90842 4.71381L10.374 0.247557C10.5325 0.0890489 10.7475 -3.73458e-09 10.9716 0C11.1958 3.73458e-09 11.4108 0.0890489 11.5693 0.247557C11.7278 0.406065 11.8168 0.621049 11.8168 0.845213C11.8168 1.06938 11.7278 1.28436 11.5693 1.44287L7.10373 5.90912L11.5679 10.3747Z"

private struct BridgeSheetCloseGlyph: View {
    let data: String
    let view: CGFloat
    let box: CGFloat
    let color: Color
    let scale: CGFloat
    var body: some View {
        Canvas { context, size in
            let unit = size.width / box
            var ctx = context
            let inset = (box - view) / 2
            ctx.translateBy(x: inset * unit, y: inset * unit)
            ctx.scaleBy(x: unit, y: unit)
            ctx.fill(materialsMenuSvgPath(data), with: .color(color))
        }
        .frame(width: bridgePx(box, scale), height: bridgePx(box, scale))
    }
}

/// D3 删除题卡、D4 移动题卡：标题居中，右上 36×36 浅灰圆 #F6F6F7 加叉 #111827。圆距右 20，相对弹层顶 17（内容 padding 16）。
struct BridgeSheetHeaderCloseEnd: View {
    let title: String
    let scale: CGFloat
    let onClose: () -> Void
    var body: some View {
        HStack(spacing: 0) {
            Color.clear.frame(width: bridgePx(40, scale), height: bridgePx(36, scale))
            Text(title)
                .font(.system(size: bridgePx(17, scale), weight: .semibold))
                .foregroundStyle(QlutchDarkTheme.ink(Color(red: 18/255, green: 23/255, blue: 38/255)))
                .frame(maxWidth: .infinity)
            Button(action: onClose) {
                BridgeSheetCloseGlyph(data: bridgeSheetCloseXSmallPath, view: 11, box: 16, color: Color(red: 17/255, green: 24/255, blue: 39/255), scale: scale)
                    .frame(width: bridgePx(36, scale), height: bridgePx(36, scale))
                    .background(Color(red: 246/255, green: 246/255, blue: 247/255))
                    .clipShape(Circle())
            }
            .buttonStyle(.plain)
            .padding(.trailing, bridgePx(4, scale))
        }
        .frame(height: bridgePx(36, scale))
        .offset(y: bridgePx(1, scale))
    }
}

/// D5 选择卡组：标题居中，右上 42×42 白圆、描边 #ECEDF0、叉 #111420。圆距右 16，相对弹层顶 9。
struct BridgeSheetHeaderCloseEndCircle: View {
    let title: String
    let scale: CGFloat
    let onClose: () -> Void
    var body: some View {
        ZStack {
            Text(title)
                .font(.system(size: bridgePx(17, scale), weight: .semibold))
                .foregroundStyle(QlutchDarkTheme.ink(Color(red: 18/255, green: 23/255, blue: 38/255)))
                .padding(.horizontal, bridgePx(42, scale))
            HStack {
                Spacer()
                Button(action: onClose) {
                    BridgeSheetCloseGlyph(data: bridgeSheetCloseXBoldPath, view: 12, box: 18, color: Color(red: 17/255, green: 20/255, blue: 32/255), scale: scale)
                        .frame(width: bridgePx(42, scale), height: bridgePx(42, scale))
                        .background(Color.white)
                        .clipShape(Circle())
                        .overlay(Circle().stroke(Color(red: 236/255, green: 237/255, blue: 240/255), lineWidth: bridgePx(1, scale)))
                }
                .buttonStyle(.plain)
                .padding(.trailing, bridgePx(16, scale))
            }
            .offset(y: bridgePx(9, scale))
        }
        .frame(height: bridgePx(42, scale))
    }
}

/// D4 底部「移动」文字左侧的 22×22 白色移动图标，路径与菜单 card-move 相同。
struct BridgeMoveButtonGlyph: View {
    let scale: CGFloat
    var body: some View {
        Canvas { context, size in
            let unit = size.width / 22
            for part in bridgeCardMenuParts("card-move") {
                var ctx = context
                ctx.translateBy(x: part.left * unit, y: part.top * unit)
                ctx.scaleBy(x: part.width / part.viewW * unit, y: part.height / part.viewH * unit)
                let path = materialsMenuSvgPath(part.data)
                ctx.stroke(path, with: .color(.white), style: StrokeStyle(lineWidth: part.stroke, lineCap: .round, lineJoin: .round))
            }
        }
        .frame(width: bridgePx(22, scale), height: bridgePx(22, scale))
    }
}
