import SwiftUI
import UIKit
import CoreImage
import CoreImage.CIFilterBuiltins

// MARK: - 数据模型（E10 分享模块演示数据）

struct SharePerson: Identifiable, Equatable {
    let id: String
    let name: String
    var subtitle: String = ""
}

enum ShareDemoData {
    static let inviteContacts: [SharePerson] = [
        SharePerson(id: "inv-zhou", name: "周晚晚", subtitle: "7 位共同好友"),
        SharePerson(id: "inv-chen1", name: "陈一舟", subtitle: "7 位共同好友"),
        SharePerson(id: "inv-su", name: "苏小北", subtitle: "6 位共同好友"),
        SharePerson(id: "inv-azhe", name: "阿哲", subtitle: "5 位共同好友"),
        SharePerson(id: "inv-chenq", name: "陈青", subtitle: "5 位共同好友"),
    ]
    static let schoolPeople: [SharePerson] = [
        SharePerson(id: "sch-lin", name: "林小夏", subtitle: "十年级（15–16 岁）"),
        SharePerson(id: "sch-azhe", name: "阿哲", subtitle: "十年级（15–16 岁）"),
        SharePerson(id: "sch-chenq", name: "陈青", subtitle: "十年级（15–16 岁）"),
    ]
    static let schoolMoreCount = 46
    static let contactMoreCount = 46
    static let groups: [SharePerson] = [SharePerson(id: "grp-math", name: "数学")]
    static let packContacts: [SharePerson] = [
        SharePerson(id: "pc-lin", name: "林小夏"),
        SharePerson(id: "pc-azhe", name: "阿哲"),
    ]
    static let following: [SharePerson] = [SharePerson(id: "fo-chenq", name: "陈青")]
}

struct SharePackRequest: Identifiable, Equatable {
    let id = UUID()
    let title: String
    let sheets: String
    var packId: String = ""
    var packIds: [String] = []
    var materialsClose: Bool = false
}

// MARK: - 全局分享流程（任意页面上方可弹出）

@MainActor
final class ShareFlowCenter: ObservableObject {
    static let shared = ShareFlowCenter()
    @Published var inviteOpen = false
    @Published var findOpen = false
    @Published var packShare: SharePackRequest? = nil
    var accessToken: String = ""
    var hasSchool: Bool = true

    func openInvite() { inviteOpen = true }
    func openFind() { findOpen = true }
    func openPackShare(_ request: SharePackRequest) { packShare = request }
}

struct ShareFlowHost: View {
    @ObservedObject private var center = ShareFlowCenter.shared

    var body: some View {
        ZStack {
            if center.inviteOpen {
                InviteFriendsSheet(accessToken: center.accessToken, onClose: { center.inviteOpen = false })
            }
            if center.findOpen {
                FindFriendsPage(accessToken: center.accessToken, hasSchool: center.hasSchool, onClose: { center.findOpen = false })
            }
            if let request = center.packShare {
                SharePackSheet(request: request, onClose: { center.packShare = nil })
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

// MARK: - 公共组件

enum ShareActionKind: String, CaseIterable {
    case copyLink = "复制链接"
    case qr = "显示二维码"
    case sms = "短信"
    case shareTo = "分享到"
}

/// E10 四圆入口：复制链接 / 显示二维码 / 短信（绿高亮）/ 分享到。三个场景复用。
struct ShareActionRow: View {
    var scale: CGFloat = 1
    var highlightSMS: Bool = true
    let onTap: (ShareActionKind) -> Void

    var body: some View {
        HStack(alignment: .top, spacing: 0) {
            ForEach(ShareActionKind.allCases, id: \.self) { kind in
                let highlighted = highlightSMS && kind == .sms
                Button { onTap(kind) } label: {
                    VStack(spacing: 8 * scale) {
                        ZStack {
                            Circle().fill(highlighted ? ShellTone.mintLine : QlutchDarkTheme.surface(ShellTone.chip))
                            ShareIconMark(
                                kind: shareGlyph(kind),
                                tint: highlighted ? .white : ShellTone.ink,
                                scale: scale
                            )
                        }
                        .frame(width: 56 * scale, height: 56 * scale)
                        Text(kind.rawValue)
                            .font(qlutchFont("NotoSansSC-Regular", 11 * scale))
                            .foregroundStyle(ShellTone.muted)
                            .lineLimit(1)
                    }
                    .frame(width: 72 * scale)
                }
                .buttonStyle(.plain)
                if kind != .shareTo { Spacer(minLength: 0) }
            }
        }
        .frame(maxWidth: .infinity)
        .frame(height: 112 * scale)
    }
}

/// 四圆入口 → 图标字形映射（四个入口共用同一套 44 盒字形，尺寸统一）。
private func shareGlyph(_ kind: ShareActionKind) -> ShareIconGlyph {
    switch kind {
    case .copyLink: return .copyLink
    case .qr: return .qr
    case .sms: return .sms
    case .shareTo: return .shareTo
    }
}

/// 稿件里的下拉箭头：10×6 chevron，描边 1.5 圆端点，ink。
struct ShareChevronDown: View {
    var scale: CGFloat = 1

    var body: some View {
        Canvas { context, size in
            let s = size.width / 18
            func p(_ x: CGFloat, _ y: CGFloat) -> CGPoint {
                CGPoint(x: (4.13 + x * 9.75 / 10) * s, y: (6.38 + y * 5.63 / 6) * s)
            }
            var path = Path()
            path.move(to: p(0.75, 0.75))
            path.addLine(to: p(4.875, 4.875))
            path.addLine(to: p(9, 0.75))
            context.stroke(path, with: .color(ShellTone.ink), style: StrokeStyle(lineWidth: 1.5 * s, lineCap: .round, lineJoin: .round))
        }
        .frame(width: 18 * scale, height: 18 * scale)
    }
}

/// 稿件导出的四圆入口线性图标：按 svg 原始路径分段绘制（复制链接 3 段 / 二维码 4 段 / 短信 1 段实心）。
private struct ShareIconPiece {
    let left: CGFloat
    let top: CGFloat
    let width: CGFloat
    let height: CGFloat
    let viewW: CGFloat
    let viewH: CGFloat
    let d: String
}

enum ShareIconGlyph {
    case copyLink, qr, sms, shareTo
}

private func shareIconPieces(_ glyph: ShareIconGlyph) -> [ShareIconPiece] {
    let finder = "M2.25 0.75L8.55 0.75C9.37843 0.75 10.05 1.42157 10.05 2.25L10.05 8.55C10.05 9.37843 9.37843 10.05 8.55 10.05L2.25 10.05C1.42157 10.05 0.75 9.37843 0.75 8.55L0.75 2.25C0.75 1.42157 1.42157 0.75 2.25 0.75Z"
    switch glyph {
    case .copyLink:
        return [
            ShareIconPiece(left: 17.58, top: 16.67, width: 8.83, height: 8.83, viewW: 9, viewH: 9, d: "M0.75 8.08333L8.08333 0.75"),
            ShareIconPiece(left: 10.27, top: 19.78, width: 14.86, height: 14.86, viewW: 15, viewH: 15, d: "M5.86462 0.75L2.93128 3.68333C2.29104 4.20025 1.76671 4.84607 1.39233 5.57884C1.01796 6.31162 0.801928 7.11495 0.758265 7.93666C0.714602 8.75836 0.844288 9.58007 1.1389 10.3484C1.43351 11.1167 1.88645 11.8145 2.46831 12.3963C3.05016 12.9782 3.74791 13.4311 4.51623 13.7257C5.28455 14.0203 6.10625 14.15 6.92796 14.1064C7.74967 14.0627 8.553 13.8467 9.28577 13.4723C10.0185 13.0979 10.6644 12.5736 11.1813 11.9333L14.1146 9"),
            ShareIconPiece(left: 18.87, top: 9.35, width: 14.86, height: 14.86, viewW: 15, viewH: 15, d: "M9 14.1146L11.9333 11.1813C12.5736 10.6644 13.0979 10.0185 13.4723 9.28577C13.8467 8.553 14.0627 7.74967 14.1064 6.92796C14.15 6.10625 14.0203 5.28455 13.7257 4.51623C13.4311 3.74791 12.9782 3.05016 12.3963 2.46831C11.8145 1.88645 11.1167 1.43351 10.3484 1.1389C9.58007 0.844288 8.75836 0.714602 7.93666 0.758265C7.11495 0.801928 6.31162 1.01796 5.57884 1.39233C4.84607 1.76671 4.20025 2.29104 3.68333 2.93128L0.75 5.86462"),
        ]
    case .qr:
        return [
            ShareIconPiece(left: 5.25, top: 5.25, width: 10.8, height: 10.8, viewW: 11, viewH: 11, d: finder),
            ShareIconPiece(left: 19.95, top: 5.25, width: 10.8, height: 10.8, viewW: 11, viewH: 11, d: finder),
            ShareIconPiece(left: 5.25, top: 19.95, width: 10.8, height: 10.8, viewW: 11, viewH: 11, d: finder),
            ShareIconPiece(left: 20.25, top: 20.25, width: 10.5, height: 10.5, viewW: 11, viewH: 11, d: "M0.75 0.75L4.05 0.75L4.05 4.05L0.75 4.05L0.75 0.75ZM6.45 0.75L9.75 0.75L9.75 5.55L6.45 5.55L6.45 0.75ZM0.75 6.45L5.55 6.45L5.55 9.75L0.75 9.75L0.75 6.45ZM7.95 7.95L9.75 7.95L9.75 9.75L7.95 9.75L7.95 7.95Z"),
        ]
    case .sms:
        return [
            ShareIconPiece(left: 5.25, top: 9, width: 26.7, height: 22.05, viewW: 27, viewH: 23, d: "M2.25 0.750003L23.25 0.750003C23.6046 0.750003 23.9557 0.819841 24.2832 0.955528C24.6108 1.09122 24.9085 1.2901 25.1592 1.54081C25.4099 1.79153 25.6088 2.08918 25.7445 2.41676C25.8802 2.74434 25.95 3.09543 25.95 3.45L25.95 14.25C25.95 14.6046 25.8802 14.9557 25.7445 15.2832C25.6088 15.6108 25.4099 15.9085 25.1592 16.1592C24.9085 16.4099 24.6108 16.6088 24.2832 16.7445C23.9557 16.8802 23.6046 16.95 23.25 16.95L7.5 16.95L0.75 21.3L0.75 3.3C0.788379 2.61023 1.0897 1.96141 1.59195 1.48706C2.0942 1.01272 2.75916 0.748936 3.45 0.750003L2.25 0.750003Z"),
        ]
    case .shareTo:
        return [
            // 路径只用 M/L/C/Z（phosphorOutline 不支持 V/H）。
            ShareIconPiece(left: 19.25, top: 7.58, width: 1.5, height: 17.33, viewW: 2, viewH: 18, d: "M0.75 16.5833L0.75 0.75"),
            ShareIconPiece(left: 12.92, top: 6.75, width: 14.17, height: 7.67, viewW: 15, viewH: 8, d: "M0.75 6.91667L7.08333 0.75L13.4167 6.91667"),
            ShareIconPiece(left: 9.25, top: 21.25, width: 21.5, height: 11.17, viewW: 22, viewH: 12, d: "M0.75 0.75L0.75 7.91667C0.75 8.57971 1.01339 9.21559 1.48223 9.68443C1.95107 10.1533 2.58696 10.4167 3.25 10.4167L18.25 10.4167C18.913 10.4167 19.5489 10.1533 20.0178 9.68443C20.4866 9.21559 20.75 8.57971 20.75 7.91667L20.75 0.75"),
        ]
    }
}

/// 稿件线性图标绘制：以「复制链接」字形外接框为统一基准，四个图标等比缩放后都居中于 44 盒的 (22, 22)，
/// 保证四圆入口的图标视觉尺寸一致且水平/垂直居中。
struct ShareIconMark: View {
    let kind: ShareIconGlyph
    var tint: Color = ShellTone.ink
    var scale: CGFloat = 1

    var body: some View {
        Canvas { context, size in
            let s = size.width / 44
            let pieces = shareIconPieces(kind)
            let ref = shareIconPieces(.copyLink)
            let refW = (ref.map { $0.left + $0.width }.max() ?? 0) - (ref.map { $0.left }.min() ?? 0)
            let refH = (ref.map { $0.top + $0.height }.max() ?? 0) - (ref.map { $0.top }.min() ?? 0)
            let minX = pieces.map { $0.left }.min() ?? 0
            let maxX = pieces.map { $0.left + $0.width }.max() ?? 0
            let minY = pieces.map { $0.top }.min() ?? 0
            let maxY = pieces.map { $0.top + $0.height }.max() ?? 0
            let k = min(refW / (maxX - minX), refH / (maxY - minY))
            let cx = (minX + maxX) / 2
            let cy = (minY + maxY) / 2
            for piece in pieces {
                let sx = piece.width / piece.viewW * s * k
                let sy = piece.height / piece.viewH * s * k
                let path = phosphorOutline(piece.d, sx: sx, sy: sy)
                    .applying(CGAffineTransform(
                        translationX: (22 + (piece.left - cx) * k) * s,
                        y: (22 + (piece.top - cy) * k) * s
                    ))
                context.stroke(path, with: .color(tint), style: StrokeStyle(lineWidth: 1.5 * (sx + sy) / 2, lineCap: .round, lineJoin: .round))
            }
        }
        .frame(width: 44 * scale, height: 44 * scale)
    }
}

/// 二维码大卡：白卡 + 阴影 + 200 二维码。
struct QrCard: View {
    let payload: String
    var scale: CGFloat = 1

    var body: some View {
        ZStack {
            RoundedRectangle(cornerRadius: 20 * scale)
                .fill(Color.white)
                .shadow(color: Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255).opacity(0.10), radius: 8 * scale, x: 0, y: 2 * scale)
            if let image = ShareQR.image(payload) {
                Image(uiImage: image)
                    .interpolation(.none)
                    .resizable()
                    .scaledToFit()
                    .frame(width: 200 * scale, height: 200 * scale)
            } else {
                Text("空").font(qlutchFont("NotoSansSC-Regular", 14 * scale)).foregroundStyle(Color(red: 91 / 255, green: 97 / 255, blue: 133 / 255))
            }
        }
        .frame(maxWidth: .infinity)
        .frame(height: 236 * scale)
        .overlay(RoundedRectangle(cornerRadius: 20 * scale).strokeBorder(ShellTone.line, lineWidth: 1 * scale))
    }
}

enum ShareQR {
    private static let context = CIContext()

    static func image(_ payload: String) -> UIImage? {
        guard !payload.isEmpty, let data = payload.data(using: .utf8) else { return nil }
        let filter = CIFilter.qrCodeGenerator()
        filter.message = data
        filter.correctionLevel = "M"
        guard let output = filter.outputImage?.transformed(by: CGAffineTransform(scaleX: 8, y: 8)),
              let cg = context.createCGImage(output, from: output.extent) else { return nil }
        return UIImage(cgImage: cg)
    }
}

/// 知识包卡（稿内层）：76 高圆角 16，绿条 10px 通高贴左，标题 17 Bold，张数 14 muted。
struct PackShareCard: View {
    let title: String
    let sheets: String
    var scale: CGFloat = 1

    var body: some View {
        HStack(spacing: 0) {
            Rectangle()
                .fill(Color(red: 163 / 255, green: 230 / 255, blue: 54 / 255))
                .frame(width: 10 * scale)
            VStack(alignment: .leading, spacing: 4 * scale) {
                Text(title)
                    .font(qlutchFont("NotoSansSC-SemiBold", 17 * scale))
                    .foregroundStyle(ShellTone.ink)
                    .lineLimit(1)
                Text(sheets)
                    .font(qlutchFont("NotoSansSC-Regular", 14 * scale))
                    .foregroundStyle(ShellTone.muted)
                    .lineLimit(1)
            }
            .padding(.leading, 14 * scale)
            Spacer(minLength: 0)
        }
        .padding(.trailing, 16 * scale)
        .frame(maxWidth: .infinity)
        .frame(height: 76 * scale)
        .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: 16 * scale))
        .clipShape(RoundedRectangle(cornerRadius: 16 * scale))
        .overlay(RoundedRectangle(cornerRadius: 16 * scale).strokeBorder(ShellTone.line, lineWidth: 1 * scale))
    }
}

/// 知识包面板（稿外层）：圆角 24 白卡 + 投影，内含知识包卡与「允许对方编辑」开关行。
struct PackSharePanel: View {
    let title: String
    let sheets: String
    @Binding var allowEdit: Bool
    var scale: CGFloat = 1

    var body: some View {
        VStack(alignment: .leading, spacing: 10 * scale) {
            PackShareCard(title: title, sheets: sheets, scale: scale)
            HStack {
                Text("允许对方编辑")
                    .font(qlutchFont("NotoSansSC-Regular", 16 * scale))
                    .foregroundStyle(ShellTone.ink)
                Spacer()
                ShellToggle(on: $allowEdit)
            }
            .padding(.horizontal, 4 * scale)
            .padding(.vertical, 8 * scale)
        }
        .padding(12 * scale)
        .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: 24 * scale))
        .overlay(RoundedRectangle(cornerRadius: 24 * scale).strokeBorder(ShellTone.line, lineWidth: 1 * scale))
        .shadow(color: Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255).opacity(0.09), radius: 8 * scale, x: 0, y: 0)
        .shadow(color: Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255).opacity(0.06), radius: 12 * scale, x: 0, y: 2)
    }
}

/// 分享模块统一人物行：头像 44 + 名称 16 + 副标题 13 + 34h 胶囊按钮（高34 圆角17 左右18 14 Bold）。
struct SharePersonRow: View {
    let person: SharePerson
    let cta: String
    var done: Bool = false
    var scale: CGFloat = 1
    let onCta: () -> Void

    var body: some View {
        HStack(spacing: 12 * scale) {
            Text(String(person.name.prefix(1)))
                .font(qlutchFont("NotoSansSC-SemiBold", 16 * scale))
                .foregroundStyle(ShellTone.ink)
                .frame(width: 44 * scale, height: 44 * scale)
                .background(QlutchDarkTheme.surface(ShellTone.chip), in: Circle())
            VStack(alignment: .leading, spacing: 2 * scale) {
                Text(person.name)
                    .font(qlutchFont("NotoSansSC-SemiBold", 16 * scale))
                    .foregroundStyle(ShellTone.ink)
                    .lineLimit(1)
                if !person.subtitle.isEmpty {
                    Text(person.subtitle)
                        .font(qlutchFont("NotoSansSC-Regular", 13 * scale))
                        .foregroundStyle(ShellTone.muted)
                        .lineLimit(1)
                }
            }
            Spacer(minLength: 8 * scale)
            Button(action: { if !done { onCta() } }) {
                Text(cta)
                    .font(qlutchFont("NotoSansSC-SemiBold", 14 * scale))
                    .foregroundStyle(done ? ShellTone.muted : ShellTone.ink)
                    .lineLimit(1)
                    .padding(.horizontal, 18 * scale)
                    .frame(height: 34 * scale)
                    .background(QlutchDarkTheme.surface(Color.white), in: Capsule())
                    .overlay(Capsule().strokeBorder(ShellTone.line, lineWidth: 1.5 * scale))
            }
            .buttonStyle(.plain)
            .disabled(done)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 10 * scale)
    }
}

struct ShareEmptyLabel: View {
    var scale: CGFloat = 1
    var body: some View {
        Text("空")
            .font(qlutchFont("NotoSansSC-Regular", 14 * scale))
            .foregroundStyle(ShellTone.muted)
            .frame(maxWidth: .infinity)
            .padding(.vertical, 36 * scale)
    }
}

/// 分享到… 贴底面板（预研稿「无法使用直接分享功能」自绘面板）。
struct ShareToSheet: View {
    let urlString: String
    var scale: CGFloat = 1
    var onDismiss: () -> Void
    var onPlaceholder: () -> Void

    private let channels: [(title: String, sub: String, symbol: String, green: Bool)] = [
        ("微信", "发送给朋友", "message.fill", true),
        ("微信", "添加到微信…", "message.fill", true),
        ("信息", "", "ellipsis.message.fill", false),
        ("其他", "", "square.and.arrow.up", false),
    ]

    var body: some View {
        PublicSheet(onDismiss: onDismiss, onClose: nil, title: nil) {
            VStack(spacing: 12 * scale) {
                Text(urlString)
                    .font(qlutchFont("NotoSansSC-Regular", 14 * scale))
                    .foregroundStyle(ShellTone.ink)
                    .lineLimit(2)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity)
                Button {
                    UIPasteboard.general.string = urlString
                    TopToastCenter.shared.show(message: "已复制", kind: .success)
                } label: {
                    HStack(spacing: 6 * scale) {
                        Image(systemName: "doc.on.doc").font(.system(size: 14 * scale, weight: .medium))
                        Text("复制").font(qlutchFont("NotoSansSC-SemiBold", 14 * scale))
                    }
                    .foregroundStyle(ShellTone.ink)
                    .padding(.horizontal, 16 * scale)
                    .frame(height: 34 * scale)
                    .background(QlutchDarkTheme.surface(Color.white), in: Capsule())
                    .overlay(Capsule().strokeBorder(ShellTone.line, lineWidth: 1.5 * scale))
                }
                .buttonStyle(.plain)
                Text("无法使用直接分享功能")
                    .font(qlutchFont("NotoSansSC-Regular", 13 * scale))
                    .foregroundStyle(ShellTone.muted)
                HStack(alignment: .top, spacing: 0) {
                    ForEach(Array(channels.enumerated()), id: \.offset) { index, item in
                        Button(action: onPlaceholder) {
                            VStack(spacing: 8 * scale) {
                                ZStack {
                                    RoundedRectangle(cornerRadius: 14 * scale)
                                        .fill(item.green ? Color(red: 0 / 255, green: 191 / 255, blue: 166 / 255) : QlutchDarkTheme.surface(ShellTone.chip))
                                    Image(systemName: item.symbol)
                                        .font(.system(size: 24 * scale, weight: .medium))
                                        .foregroundStyle(item.green ? Color.white : ShellTone.ink)
                                }
                                .frame(width: 56 * scale, height: 56 * scale)
                                Text(item.title)
                                    .font(qlutchFont("NotoSansSC-Regular", 11 * scale))
                                    .foregroundStyle(ShellTone.ink)
                                if !item.sub.isEmpty {
                                    Text(item.sub)
                                        .font(qlutchFont("NotoSansSC-Regular", 11 * scale))
                                        .foregroundStyle(ShellTone.ink)
                                        .multilineTextAlignment(.center)
                                        .lineLimit(2)
                                }
                            }
                            .frame(width: 80 * scale)
                        }
                        .buttonStyle(.plain)
                        if index != channels.count - 1 { Spacer(minLength: 0) }
                    }
                }
                .frame(maxWidth: .infinity)
                .padding(.top, 4 * scale)
            }
            .padding(.top, 4 * scale)
        }
        .ignoresSafeArea()
    }
}

// MARK: - 邀请链接 / 分享链接工具

@MainActor
private enum ShareLink {
    static let fallback = "https://share.qlutch.app/s/demo?s=o"

    static func load(token: String) async -> (url: String, qr: String)? {
        guard !token.isEmpty else { return (fallback, fallback) }
        let link = await ShellRemote.inviteLink(bearer: token)
        guard link.ok, let value = link.value else {
            if !link.message.isEmpty { TopToastCenter.shared.showCapsule(link.message) }
            return nil
        }
        return (value.url, value.qr_payload)
    }

    static func openSMS(_ body: String) {
        let escaped = body.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? body
        if let url = URL(string: "sms:&body=\(escaped)") {
            UIApplication.shared.open(url)
        }
    }
}

/// 分享模块三弹层统一固定高度（80% 屏高），内容在弹层滚动窗内滚动。
private func shareSheetCap(_ proxy: GeometryProxy) -> CGFloat {
    publicSheetScreenCapHeight(viewportHeight: proxy.size.height)
}

// MARK: - 场景 1：邀请好友（全局半弹框）

struct InviteFriendsSheet: View {
    let accessToken: String
    var onClose: () -> Void
    @Environment(\.tabContentWidth) private var tabContentWidth
    @State private var query = ""
    @State private var invited: Set<String> = []
    @State private var qrPayload: String? = nil
    @State private var shareURL = ShareLink.fallback
    @State private var shareToOpen = false

    private var scale: CGFloat { PublicScale.of(tabContentWidth) }

    private var people: [SharePerson] {
        let all = ShareDemoData.inviteContacts
        guard !query.isEmpty else { return all }
        return all.filter { $0.name.localizedCaseInsensitiveContains(query) || $0.subtitle.localizedCaseInsensitiveContains(query) }
    }

    var body: some View {
        GeometryReader { proxy in
            let cap = shareSheetCap(proxy)
            ZStack {
                PublicSheet(
                    onDismiss: onClose,
                    onClose: onClose,
                    title: AnyView(
                        VStack(spacing: 2 * scale) {
                            Text("邀请好友")
                                .font(qlutchFont("NotoSansSC-SemiBold", 16 * scale))
                                .foregroundStyle(ShellTone.ink)
                            Text("每邀请一位好友加入 Qlutch，可得 1,000 金币")
                                .font(qlutchFont("NotoSansSC-Regular", 12 * scale))
                                .foregroundStyle(ShellTone.muted)
                                .lineLimit(1)
                                .padding(.horizontal, 44 * scale)
                                .frame(maxWidth: .infinity)
                        }
                        .frame(maxWidth: .infinity, alignment: .center)
                    ),
                    minHeight: cap,
                    heightCap: cap
                ) {
                    VStack(alignment: .leading, spacing: 0) {
                        ShareActionRow(scale: scale) { kind in handle(kind) }
                            .padding(.top, 16 * scale)

                        if let qrPayload {
                            QrCard(payload: qrPayload, scale: scale).padding(.top, 4 * scale)
                        }

                        SearchCapsule(
                            text: query,
                            placeholder: "搜索好友",
                            onChange: { query = $0 },
                            onClear: { query = "" },
                            scale: scale,
                            widthPx: 350,
                            submitState: true
                        )
                        .padding(.top, 4 * scale)

                        Text("联系人")
                            .font(qlutchFont("NotoSansSC-SemiBold", 16 * scale))
                            .foregroundStyle(ShellTone.ink)
                            .padding(.top, 14 * scale)
                            .padding(.bottom, 2 * scale)

                        if people.isEmpty {
                            ShareEmptyLabel(scale: scale)
                        } else {
                            ForEach(people) { person in
                                SharePersonRow(
                                    person: person,
                                    cta: invited.contains(person.id) ? "已邀请" : "邀请",
                                    done: invited.contains(person.id),
                                    scale: scale,
                                    onCta: { invite(person) }
                                )
                            }
                        }
                    }
                }
                if shareToOpen {
                    ShareToSheet(
                        urlString: shareURL,
                        scale: scale,
                        onDismiss: { shareToOpen = false },
                        onPlaceholder: { TopToastCenter.shared.showCapsule(ShellCopy.pendingDev) }
                    )
                }
            }
        }
    }

    private func handle(_ kind: ShareActionKind) {
        switch kind {
        case .copyLink:
            Task {
                guard let link = await ShareLink.load(token: accessToken) else { return }
                UIPasteboard.general.string = link.url
                TopToastCenter.shared.show(message: "已复制链接", kind: .success)
            }
        case .qr:
            Task {
                guard let link = await ShareLink.load(token: accessToken) else { return }
                qrPayload = (qrPayload == link.qr) ? nil : link.qr
            }
        case .sms:
            Task {
                guard let link = await ShareLink.load(token: accessToken) else { return }
                ShareLink.openSMS(link.url)
            }
        case .shareTo:
            Task {
                guard let link = await ShareLink.load(token: accessToken) else { return }
                shareURL = link.url
                shareToOpen = true
            }
        }
    }

    private func invite(_ person: SharePerson) {
        guard !invited.contains(person.id) else { return }
        invited.insert(person.id)
        TopToastCenter.shared.show(message: "已邀请", kind: .success)
    }
}

// MARK: - 场景 2：查找好友（半弹框）

struct FindFriendsPage: View {
    let accessToken: String
    var hasSchool: Bool = true
    var onClose: () -> Void
    @Environment(\.tabContentWidth) private var tabContentWidth
    @State private var query = ""
    @State private var qrPayload: String? = nil
    @State private var shareURL = ShareLink.fallback
    @State private var shareToOpen = false
    @State private var followed: Set<String> = []
    @State private var invited: Set<String> = []
    @State private var schoolExpanded = false
    @State private var contactExpanded = false

    private var scale: CGFloat { PublicScale.of(tabContentWidth) }

    private var schoolShown: [SharePerson] {
        guard hasSchool else { return [] }
        let all = schoolExpanded ? ShareDemoData.schoolPeople : Array(ShareDemoData.schoolPeople.prefix(1))
        guard !query.isEmpty else { return all }
        return ShareDemoData.schoolPeople.filter { $0.name.localizedCaseInsensitiveContains(query) }
    }

    private var contactsShown: [SharePerson] {
        let all = contactExpanded ? ShareDemoData.inviteContacts : Array(ShareDemoData.inviteContacts.prefix(2))
        guard !query.isEmpty else { return all }
        return ShareDemoData.inviteContacts.filter { $0.name.localizedCaseInsensitiveContains(query) || $0.subtitle.localizedCaseInsensitiveContains(query) }
    }

    var body: some View {
        GeometryReader { proxy in
            let cap = shareSheetCap(proxy)
            let padX = PublicSheetSpec.padX * scale
            ZStack {
                PublicSheet(
                    onDismiss: onClose,
                    onClose: onClose,
                    title: AnyView(
                        Text("查找好友")
                            .font(qlutchFont("NotoSansSC-SemiBold", 16 * scale))
                            .foregroundStyle(ShellTone.ink)
                            .frame(maxWidth: .infinity, alignment: .center)
                    ),
                    minHeight: cap,
                    heightCap: cap,
                    horizontalPadding: 0
                ) {
                    VStack(alignment: .leading, spacing: 0) {
                        ShareActionRow(scale: scale) { kind in handle(kind) }
                            .padding(.top, 16 * scale)
                            .padding(.horizontal, padX)

                        if let qrPayload {
                            QrCard(payload: qrPayload, scale: scale)
                                .padding(.horizontal, padX)
                        }

                        SearchCapsule(
                            text: query,
                            placeholder: "查找好友",
                            onChange: { query = $0 },
                            onClear: { query = "" },
                            scale: scale,
                            widthPx: 350,
                            submitState: true
                        )
                        .padding(.top, 8 * scale)
                        .padding(.horizontal, padX)

                        if hasSchool && !schoolShown.isEmpty {
                            sectionBar("来自学校", big: true)
                            ForEach(schoolShown) { person in
                                SharePersonRow(
                                    person: person,
                                    cta: followed.contains(person.id) ? "已关注" : "关注",
                                    done: followed.contains(person.id),
                                    scale: scale,
                                    onCta: { follow(person) }
                                )
                                .padding(.horizontal, padX)
                            }
                            if !schoolExpanded && query.isEmpty {
                                expandPill("查看另外 \(ShareDemoData.schoolMoreCount) 人") { schoolExpanded = true }
                                    .padding(.horizontal, padX)
                            }
                        }

                        sectionBar("剩余邀请 3/3", big: false)
                        ForEach(contactsShown) { person in
                            SharePersonRow(
                                person: person,
                                cta: invited.contains(person.id) ? "已邀请" : "邀请",
                                done: invited.contains(person.id),
                                scale: scale,
                                onCta: { invite(person) }
                            )
                            .padding(.horizontal, padX)
                        }
                        if contactsShown.isEmpty {
                            ShareEmptyLabel(scale: scale)
                                .padding(.horizontal, padX)
                        }
                        if !contactExpanded && query.isEmpty {
                            expandPill("查看另外 \(ShareDemoData.contactMoreCount) 人") { contactExpanded = true }
                                .padding(.horizontal, padX)
                        }
                    }
                }
                if shareToOpen {
                    ShareToSheet(
                        urlString: shareURL,
                        scale: scale,
                        onDismiss: { shareToOpen = false },
                        onPlaceholder: { TopToastCenter.shared.showCapsule(ShellCopy.pendingDev) }
                    )
                }
            }
        }
    }

    private func sectionBar(_ title: String, big: Bool) -> some View {
        // 通栏灰底（查找好友页整页无横向内边距），文字仍对齐内容列（padX + 16）。
        Text(title)
            .font(qlutchFont("NotoSansSC-SemiBold", (big ? 16 : 14) * scale))
            .foregroundStyle(ShellTone.ink)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.horizontal, (PublicSheetSpec.padX + 16) * scale)
            .padding(.vertical, 8 * scale)
            .background(QlutchDarkTheme.surface(Color(red: 244 / 255, green: 246 / 255, blue: 251 / 255)))
            .padding(.top, 8 * scale)
    }

    private func expandPill(_ title: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 4 * scale) {
                Text(title).font(qlutchFont("NotoSansSC-Regular", 14 * scale)).foregroundStyle(ShellTone.ink)
                ShareChevronDown(scale: scale)
            }
            .padding(.horizontal, 16 * scale)
            .frame(height: 40 * scale)
            .background(QlutchDarkTheme.surface(Color.white), in: Capsule())
            .overlay(Capsule().strokeBorder(ShellTone.line, lineWidth: 1 * scale))
        }
        .buttonStyle(.plain)
        .frame(maxWidth: .infinity)
        .padding(.top, 8 * scale)
        .padding(.bottom, 12 * scale)
    }

    private func handle(_ kind: ShareActionKind) {
        switch kind {
        case .copyLink:
            Task {
                guard let link = await ShareLink.load(token: accessToken) else { return }
                UIPasteboard.general.string = link.url
                TopToastCenter.shared.show(message: "已复制链接", kind: .success)
            }
        case .qr:
            Task {
                guard let link = await ShareLink.load(token: accessToken) else { return }
                qrPayload = (qrPayload == link.qr) ? nil : link.qr
            }
        case .sms:
            Task {
                guard let link = await ShareLink.load(token: accessToken) else { return }
                ShareLink.openSMS(link.url)
            }
        case .shareTo:
            Task {
                guard let link = await ShareLink.load(token: accessToken) else { return }
                shareURL = link.url
                shareToOpen = true
            }
        }
    }

    private func follow(_ person: SharePerson) {
        guard !followed.contains(person.id) else { return }
        Task {
            let res = await ShopRemote.follow(bearer: accessToken, personId: person.id)
            if res.ok {
                followed.insert(person.id)
                TopToastCenter.shared.show(message: "已关注", kind: .success)
            }
        }
    }

    private func invite(_ person: SharePerson) {
        guard !invited.contains(person.id) else { return }
        invited.insert(person.id)
        TopToastCenter.shared.show(message: "已邀请", kind: .success)
    }
}

// MARK: - 场景 3：分享知识包

struct SharePackSheet: View {
    let request: SharePackRequest
    var onClose: () -> Void
    @Environment(\.tabContentWidth) private var tabContentWidth
    @State private var allowEdit = false
    @State private var query = ""
    @State private var shared: Set<String> = []

    private var scale: CGFloat { PublicScale.of(tabContentWidth) }

    private var groups: [SharePerson] {
        filter(ShareDemoData.groups)
    }
    private var contacts: [SharePerson] {
        filter(ShareDemoData.packContacts)
    }
    private var following: [SharePerson] {
        filter(ShareDemoData.following)
    }
    private var isEmptyResult: Bool {
        groups.isEmpty && contacts.isEmpty && following.isEmpty
    }

    private func filter(_ rows: [SharePerson]) -> [SharePerson] {
        guard !query.isEmpty else { return rows }
        return rows.filter { $0.name.localizedCaseInsensitiveContains(query) }
    }

    var body: some View {
        GeometryReader { proxy in
            let cap = shareSheetCap(proxy)
            PublicSheet(
                onDismiss: onClose,
                onClose: onClose,
                useMaterialsClose: request.materialsClose,
                title: AnyView(
                    VStack(spacing: 2 * scale) {
                        Text("分享知识包")
                            .font(qlutchFont("NotoSansSC-SemiBold", 16 * scale))
                            .foregroundStyle(ShellTone.ink)
                        Text(request.title)
                            .font(qlutchFont("NotoSansSC-Regular", 12 * scale))
                            .foregroundStyle(ShellTone.muted)
                            .lineLimit(1)
                            .padding(.horizontal, 44 * scale)
                            .frame(maxWidth: .infinity)
                    }
                    .frame(maxWidth: .infinity, alignment: .center)
                ),
                minHeight: cap,
                heightCap: cap
            ) {
                VStack(alignment: .leading, spacing: 0) {
                    PackSharePanel(title: request.title, sheets: request.sheets, allowEdit: $allowEdit, scale: scale)
                        .padding(.top, 16 * scale)

                    ShareActionRow(scale: scale) { _ in
                        TopToastCenter.shared.showCapsule(ShellCopy.pendingDev)
                    }
                    .padding(.top, 16 * scale)

                    SearchCapsule(
                        text: query,
                        placeholder: "搜索好友或学习组",
                        onChange: { query = $0 },
                        onClear: { query = "" },
                        scale: scale,
                        widthPx: 350,
                        submitState: true
                    )
                    .padding(.top, 10 * scale)

                    if isEmptyResult {
                        ShareEmptyLabel(scale: scale)
                    } else {
                        if !groups.isEmpty {
                            sectionTitle("学习组")
                            ForEach(groups) { row in
                                SharePersonRow(person: row, cta: ctaText(row), done: shared.contains(row.id), scale: scale, onCta: { share(row) })
                            }
                        }
                        if !contacts.isEmpty {
                            sectionTitle("联系人")
                            ForEach(contacts) { row in
                                SharePersonRow(person: row, cta: ctaText(row), done: shared.contains(row.id), scale: scale, onCta: { share(row) })
                            }
                        }
                        if !following.isEmpty {
                            sectionTitle("已关注")
                            ForEach(following) { row in
                                SharePersonRow(person: row, cta: ctaText(row), done: shared.contains(row.id), scale: scale, onCta: { share(row) })
                            }
                        }
                    }
                }
            }
        }
    }

    private func sectionTitle(_ text: String) -> some View {
        Text(text)
            .font(qlutchFont("NotoSansSC-SemiBold", 16 * scale))
            .foregroundStyle(ShellTone.ink)
            .padding(.top, 10 * scale)
            .padding(.bottom, 2 * scale)
    }

    private func ctaText(_ row: SharePerson) -> String {
        shared.contains(row.id) ? "已分享" : "分享"
    }

    private func share(_ row: SharePerson) {
        guard !shared.contains(row.id) else { return }
        let ids = request.packIds
        if ids.isEmpty {
            shared.insert(row.id)
            TopToastCenter.shared.show(message: "已分享", kind: .success)
            return
        }
        let permission = allowEdit ? "edit" : "view"
        Task {
            let res: ShopResult
            if ids.count == 1 {
                res = await ShopRemote.shareOne(bearer: ShareFlowCenter.shared.accessToken, packId: ids[0], permission: permission, key: ShopRemote.freshKey())
            } else {
                res = await ShopRemote.shareMany(bearer: ShareFlowCenter.shared.accessToken, packIds: ids, permission: permission, key: ShopRemote.freshKey())
            }
            if res.ok {
                shared.insert(row.id)
                TopToastCenter.shared.show(message: "已分享", kind: .success)
            }
        }
    }
}
