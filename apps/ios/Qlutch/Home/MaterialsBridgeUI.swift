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
                if let icon { BridgeArt(name: icon).frame(width: bridgePx(22, scale), height: bridgePx(22, scale)) }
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
                            BridgeArt(name: icon).frame(width: bridgePx(22, scale), height: bridgePx(22, scale))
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
