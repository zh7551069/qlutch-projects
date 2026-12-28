import SwiftUI

enum TopToastKind {
    case success
    case error
    case warning
}

enum TopToastMode {
    case auto
    case manual
}

/// Where the bar rests.
/// topBar is the Bridge frame: under a 56-tall bar, then 8.
/// statusBar is a page with no top bar (login / register).
enum TopToastAnchor {
    case topBar
    case statusBar
}

struct TopToastSignal {
    let kind: TopToastKind
    let message: String
    let mode: TopToastMode
    init(kind: TopToastKind, message: String, mode: TopToastMode = .auto) {
        self.kind = kind
        self.message = message
        self.mode = mode
    }
}

struct TopToastNotice: Identifiable {
    let id: Int
    let kind: TopToastKind
    let message: String
    let mode: TopToastMode
    let shownAt: Date
}

enum TopToastLogic {
    static let designWidth: CGFloat = 390
    static let maxContent: CGFloat = 430
    /// Maximum card on the 390 canvas (16 each side). The card hugs its copy.
    static let barWidth: CGFloat = 358
    static let radius: CGFloat = 16
    static let padTop: CGFloat = 12
    static let padBottom: CGFloat = 12
    static let padStart: CGFloat = 14
    static let padEnd: CGFloat = 12
    static let iconGap: CGFloat = 10
    static let badge: CGFloat = 22
    static let badgeRadius: CGFloat = 11
    static let glyph: CGFloat = 14
    static let close: CGFloat = 16
    static let font: CGFloat = 14
    static let line: CGFloat = 17
    static let topBar: CGFloat = 56
    static let topGap: CGFloat = 8
    static let oneLine: CGFloat = 46
    static let appearMs: Double = 240
    static let reduceFadeMs: Double = 190
    static let holdMs: Double = 3000
    static let shadowY: CGFloat = 8
    static let shadowBlur: CGFloat = 28
    static let checkStroke: CGFloat = 2.4
    static let xStroke: CGFloat = 1.09
    static let warningStroke: CGFloat = 0.45
    static let closeStroke: CGFloat = 1.5
    static let loginSuccess = "登录成功"
    static let unavailable = "服务暂时不可用"
    static let authExpiredCopy = "登录已失效"
    static let codeNotFound = "AUTH_ACCOUNT_NOT_FOUND"
    static let codeExists = "AUTH_ACCOUNT_EXISTS"
    static let codeOtpInvalid = "AUTH_OTP_INVALID"
    static let codeOtpExpired = "AUTH_OTP_EXPIRED"
    static let codeOtpMax = "AUTH_OTP_MAX_ATTEMPTS"
    static let codeRate = "RATE_LIMITED"
    static let codeAuthExpired = "AUTH_EXPIRED"
    static let checkPath = "M1.2 3.53333L3.53333 5.86667L8.2 1.2"
    static let xPath = "M9.54223 8.61419C9.66551 8.73747 9.73477 8.90468 9.73477 9.07903C9.73477 9.25338 9.66551 9.42059 9.54223 9.54387C9.41895 9.66716 9.25174 9.73642 9.07739 9.73642C8.90304 9.73642 8.73583 9.66716 8.61254 9.54387L5.14043 6.07067L1.66723 9.54278C1.54395 9.66606 1.37674 9.73532 1.20239 9.73532C1.02804 9.73532 0.860827 9.66606 0.737543 9.54278C0.614258 9.41949 0.544998 9.25229 0.544998 9.07794C0.544998 8.90359 0.614258 8.73638 0.737543 8.61309L4.21075 5.14098L0.738636 1.66778C0.615352 1.5445 0.546092 1.37729 0.546092 1.20294C0.546092 1.02859 0.615352 0.861376 0.738636 0.738091C0.86192 0.614807 1.02913 0.545547 1.20348 0.545547C1.37783 0.545547 1.54504 0.614807 1.66832 0.738091L5.14043 4.2113L8.61364 0.737544C8.73692 0.61426 8.90413 0.545 9.07848 0.545C9.25283 0.545 9.42004 0.61426 9.54332 0.737544C9.66661 0.860829 9.73587 1.02804 9.73587 1.20239C9.73587 1.37674 9.66661 1.54395 9.54332 1.66723L6.07012 5.14098L9.54223 8.61419Z"
    static let warningPath = "M12.7087 9.30876L7.92626 1.00337C7.78774 0.76647 7.58961 0.569968 7.35157 0.43341C7.11354 0.296853 6.84389 0.225 6.56947 0.225C6.29504 0.225 6.0254 0.296853 5.78736 0.43341C5.54932 0.569968 5.35119 0.76647 5.21267 1.00337L0.430248 9.30876C0.295837 9.53865 0.224998 9.80016 0.224998 10.0665C0.224998 10.3328 0.295837 10.5943 0.430248 10.8242C0.567234 11.0622 0.765093 11.2596 1.00353 11.396C1.24196 11.5323 1.51238 11.6028 1.78704 11.6002H11.3519C11.6264 11.6026 11.8966 11.532 12.1348 11.3957C12.373 11.2593 12.5707 11.0621 12.7076 10.8242C12.8422 10.5944 12.9132 10.3329 12.9134 10.0666C12.9136 9.8003 12.8429 9.53875 12.7087 9.30876ZM11.5712 10.1674C11.5489 10.2053 11.5169 10.2364 11.4784 10.2576C11.4399 10.2788 11.3964 10.2892 11.3524 10.2877H1.78704C1.74313 10.2892 1.69961 10.2788 1.66111 10.2576C1.6226 10.2364 1.59054 10.2053 1.56829 10.1674C1.54943 10.1367 1.53944 10.1014 1.53944 10.0654C1.53944 10.0294 1.54943 9.99405 1.56829 9.96337L6.35072 1.65798C6.3744 1.62153 6.40681 1.59157 6.44502 1.57083C6.48322 1.5501 6.526 1.53923 6.56947 1.53923C6.61294 1.53923 6.65572 1.5501 6.69392 1.57083C6.73212 1.59157 6.76454 1.62153 6.78822 1.65798L11.5701 9.96337C11.5891 9.99394 11.5993 10.0292 11.5995 10.0652C11.5997 10.1012 11.5899 10.1366 11.5712 10.1674ZM5.91322 6.56892V4.81892C5.91322 4.64487 5.98236 4.47795 6.10543 4.35488C6.2285 4.23181 6.39542 4.16267 6.56947 4.16267C6.74352 4.16267 6.91043 4.23181 7.03351 4.35488C7.15658 4.47795 7.22572 4.64487 7.22572 4.81892V6.56892C7.22572 6.74297 7.15658 6.90989 7.03351 7.03296C6.91043 7.15603 6.74352 7.22517 6.56947 7.22517C6.39542 7.22517 6.2285 7.15603 6.10543 7.03296C5.98236 6.90989 5.91322 6.74297 5.91322 6.56892ZM7.44447 8.75642C7.44447 8.92948 7.39315 9.09865 7.297 9.24254C7.20086 9.38643 7.0642 9.49859 6.90432 9.56481C6.74443 9.63104 6.5685 9.64837 6.39876 9.6146C6.22903 9.58084 6.07312 9.49751 5.95075 9.37514C5.82838 9.25276 5.74504 9.09685 5.71128 8.92712C5.67752 8.75739 5.69485 8.58146 5.76107 8.42157C5.8273 8.26168 5.93945 8.12503 6.08334 8.02888C6.22724 7.93274 6.39641 7.88142 6.56947 7.88142C6.80153 7.88142 7.02409 7.9736 7.18819 8.1377C7.35228 8.30179 7.44447 8.52435 7.44447 8.75642Z"
    static let closeAPath = "M0.75 0.75L8.75 8.75"
    static let closeBPath = "M8.75 0.75L0.75 8.75"

    static func scale(_ contentWidth: CGFloat) -> CGFloat {
        let safe = contentWidth.isFinite && contentWidth > 0 ? contentWidth : designWidth
        return min(safe, maxContent) / designWidth
    }

    static func px(_ designPx: CGFloat, _ scale: CGFloat) -> CGFloat { designPx * scale }

    static func barMax(_ scale: CGFloat) -> CGFloat { px(barWidth, scale) }

    /// Widest the message may be before it wraps, so the card stays inside barMax.
    static func textMaxWidth(_ scale: CGFloat, manual: Bool) -> CGFloat {
        var reserved = padStart + padEnd + badge + iconGap
        if manual { reserved += iconGap + close }
        return px(max(0, barWidth - reserved), scale)
    }

    static func chrome(_ anchor: TopToastAnchor) -> CGFloat {
        anchor == .topBar ? topBar : 0
    }

    /// Extra points the login column adds while a toast is up, so the wordmark
    /// starts at or below the toast. logoTop is the page's own top padding.
    static func authLogoClearance(visible: Bool, heightDesign: CGFloat, scale: CGFloat, logoTop: CGFloat = 48) -> CGFloat {
        if !visible { return 0 }
        let height = heightDesign.isFinite && heightDesign > 0 ? heightDesign : oneLine
        let bottom = px(topGap + height, scale)
        return max(0, bottom - logoTop)
    }

    static func isChineseCopy(_ text: String) -> Bool {
        let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmed.isEmpty { return false }
        if trimmed.contains("AUTH_") { return false }
        if trimmed.contains("Exception") || trimmed.contains("Throwable") { return false }
        return trimmed.unicodeScalars.contains { (0x4E00...0x9FFF).contains($0.value) }
    }

    static func userFacing(code: String, serverMessage: String) -> String {
        let text = serverMessage.trimmingCharacters(in: .whitespacesAndNewlines)
        if isChineseCopy(text) { return text }
        if code == codeAuthExpired { return authExpiredCopy }
        return unavailable
    }

    static func authToast(code: String, serverMessage: String) -> TopToastSignal? {
        if code == codeNotFound || code == codeExists { return nil }
        let kind: TopToastKind
        switch code {
        case codeOtpInvalid, codeOtpExpired, codeOtpMax, codeRate:
            kind = .warning
        default:
            kind = .error
        }
        return TopToastSignal(kind: kind, message: userFacing(code: code, serverMessage: serverMessage))
    }

    static func transportToast() -> TopToastSignal {
        TopToastSignal(kind: .error, message: unavailable)
    }

    static func loginSuccessToast() -> TopToastSignal {
        TopToastSignal(kind: .success, message: loginSuccess)
    }

    static func capsuleKind(_ message: String) -> TopToastKind {
        let text = message.trimmingCharacters(in: .whitespacesAndNewlines)
        let exact: Set<String> = ["功能尚未开放", "功能待开放", "功能待开发", "功能待开始", "缺少必填字段", "找不到对应内容"]
        if exact.contains(text) { return .warning }
        if text.contains("入口已留") || text.contains("只留入口") || text.contains("不在本包") { return .warning }
        return .error
    }

    static func capsuleToast(_ message: String) -> TopToastSignal? {
        let text = message.trimmingCharacters(in: .whitespacesAndNewlines)
        if text.isEmpty { return nil }
        return TopToastSignal(kind: capsuleKind(text), message: text)
    }

    static func hideAt(shownAt: Date, reduceMotion: Bool) -> Date {
        let appear = (reduceMotion ? reduceFadeMs : appearMs) / 1000
        return shownAt.addingTimeInterval(appear + holdMs / 1000)
    }

    static func frame(elapsedMs: Double, heightDesign: CGFloat, reduceMotion: Bool) -> (translation: CGFloat, alpha: Double, settled: Bool) {
        let height = heightDesign.isFinite && heightDesign > 0 ? heightDesign : oneLine
        let elapsed = max(0, elapsedMs)
        if reduceMotion {
            let t = min(1, elapsed / reduceFadeMs)
            return (0, t, elapsed >= reduceFadeMs)
        }
        let raw = min(1, elapsed / appearMs)
        let eased = unitBezier(0.2, 0.8, 0.2, 1, raw)
        let travel = height + topGap
        return (-travel * CGFloat(1 - eased), eased, raw >= 1)
    }

    static func unitBezier(_ x1: Double, _ y1: Double, _ x2: Double, _ y2: Double, _ x: Double) -> Double {
        if x <= 0 { return 0 }
        if x >= 1 { return 1 }
        let cx = 3 * x1
        let bx = 3 * (x2 - x1) - cx
        let ax = 1 - cx - bx
        let cy = 3 * y1
        let by = 3 * (y2 - y1) - cy
        let ay = 1 - cy - by
        func sample(_ a: Double, _ b: Double, _ c: Double, _ t: Double) -> Double { ((a * t + b) * t + c) * t }
        func slope(_ a: Double, _ b: Double, _ c: Double, _ t: Double) -> Double { (3 * a * t + 2 * b) * t + c }
        var guess = x
        for _ in 0..<8 {
            let dx = slope(ax, bx, cx, guess)
            if abs(dx) < 1e-6 { break }
            guess -= (sample(ax, bx, cx, guess) - x) / dx
            if guess < 0 { guess = 0 }
            if guess > 1 { guess = 1 }
        }
        var lo = 0.0
        var hi = 1.0
        var t = x
        for _ in 0..<16 {
            let estimate = sample(ax, bx, cx, t)
            if abs(estimate - x) < 1e-6 { return sample(ay, by, cy, t) }
            if estimate < x { lo = t } else { hi = t }
            t = (lo + hi) / 2
        }
        return sample(ay, by, cy, t)
    }
}

@MainActor
final class TopToastCenter: ObservableObject {
    static let shared = TopToastCenter()
    @Published private(set) var current: TopToastNotice?
    @Published var anchor: TopToastAnchor = .topBar
    @Published var laidOutHeight: CGFloat = TopToastLogic.oneLine
    private var nextId = 0

    func reportHeight(_ designPx: CGFloat) {
        guard designPx.isFinite, designPx > 0, abs(designPx - laidOutHeight) > 0.5 else { return }
        laidOutHeight = designPx
    }

    func show(_ signal: TopToastSignal) {
        nextId += 1
        current = TopToastNotice(id: nextId, kind: signal.kind, message: signal.message, mode: signal.mode, shownAt: Date())
    }

    func show(message: String, kind: TopToastKind, manual: Bool = false) {
        show(TopToastSignal(kind: kind, message: message, mode: manual ? .manual : .auto))
    }

    func showCapsule(_ message: String) {
        guard let signal = TopToastLogic.capsuleToast(message) else { return }
        show(signal)
    }

    func dismiss(_ id: Int) {
        if current?.id == id { current = nil }
    }
}

struct TopToastHost: View {
    @ObservedObject private var center = TopToastCenter.shared
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        if let notice = center.current {
            GeometryReader { proxy in
                let scale = TopToastLogic.scale(proxy.size.width)
                let chrome = TopToastLogic.chrome(center.anchor)
                VStack(spacing: 0) {
                    Color.clear.frame(height: TopToastLogic.px(chrome, scale))
                    TopToastMotion(notice: notice, scale: scale, reduceMotion: reduceMotion)
                        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
                        .clipped()
                }
            }
            .allowsHitTesting(notice.mode == .manual)
        }
    }
}

private struct TopToastMotion: View {
    let notice: TopToastNotice
    let scale: CGFloat
    let reduceMotion: Bool
    @State private var now = Date()
    @State private var height: CGFloat = 0

    var body: some View {
        let elapsed = now.timeIntervalSince(notice.shownAt) * 1000
        let heightDesign = scale > 0 && height > 0 ? height / scale : 0
        let frame = TopToastLogic.frame(elapsedMs: elapsed, heightDesign: heightDesign, reduceMotion: reduceMotion)
        TopToastCard(notice: notice, scale: scale, settled: frame.settled, onHeight: { measured in
            height = measured
            let design = scale > 0 ? measured / scale : 0
            TopToastCenter.shared.reportHeight(design)
        })
            .padding(.top, TopToastLogic.px(TopToastLogic.topGap, scale))
            .offset(y: TopToastLogic.px(frame.translation, scale))
            .opacity(frame.alpha)
            .task(id: notice.id) {
                let hide = TopToastLogic.hideAt(shownAt: notice.shownAt, reduceMotion: reduceMotion)
                let appear = notice.shownAt.addingTimeInterval((reduceMotion ? TopToastLogic.reduceFadeMs : TopToastLogic.appearMs) / 1000)
                while !Task.isCancelled {
                    let date = Date()
                    await MainActor.run { now = date }
                    if notice.mode == .auto && date >= hide {
                        TopToastCenter.shared.dismiss(notice.id)
                        return
                    }
                    if date >= appear {
                        if notice.mode == .manual { return }
                        let remaining = hide.timeIntervalSince(date)
                        try? await Task.sleep(nanoseconds: UInt64(max(remaining, 0.016) * 1_000_000_000))
                    } else {
                        try? await Task.sleep(nanoseconds: 16_000_000)
                    }
                }
            }
    }
}

private struct TopToastCard: View {
    let notice: TopToastNotice
    let scale: CGFloat
    let settled: Bool
    let onHeight: (CGFloat) -> Void
    private var ink: Color { QlutchDarkTheme.ink(Color(red: 32 / 255, green: 36 / 255, blue: 74 / 255)) }

    var body: some View {
        let manual = notice.mode == .manual
        let textMax = TopToastLogic.textMaxWidth(scale, manual: manual)
        HStack(alignment: .center, spacing: TopToastLogic.px(TopToastLogic.iconGap, scale)) {
            TopToastBadge(kind: notice.kind, scale: scale)
            Text(notice.message)
                .font(qlutchFont("NotoSansSC-SemiBold", TopToastLogic.px(TopToastLogic.font, scale)))
                .foregroundStyle(QlutchDarkTheme.ink(ink))
                .lineSpacing(TopToastLogic.px(TopToastLogic.line - TopToastLogic.font, scale))
                .multilineTextAlignment(.leading)
                .fixedSize(horizontal: false, vertical: true)
                .frame(maxWidth: textMax, alignment: .leading)
            if manual {
                Button {
                    if settled { TopToastCenter.shared.dismiss(notice.id) }
                } label: {
                    TopToastClose(scale: scale)
                }
                .buttonStyle(.plain)
                .accessibilityLabel("关闭")
            }
        }
        .padding(.top, TopToastLogic.px(TopToastLogic.padTop, scale))
        .padding(.bottom, TopToastLogic.px(TopToastLogic.padBottom, scale))
        .padding(.leading, TopToastLogic.px(TopToastLogic.padStart, scale))
        .padding(.trailing, TopToastLogic.px(TopToastLogic.padEnd, scale))
        .background(QlutchDarkTheme.surface(Color.white))
        .clipShape(RoundedRectangle(cornerRadius: TopToastLogic.px(TopToastLogic.radius, scale), style: .continuous))
        .shadow(
            color: Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255).opacity(0.12),
            radius: TopToastLogic.px(TopToastLogic.shadowBlur, scale),
            x: 0,
            y: TopToastLogic.px(TopToastLogic.shadowY, scale)
        )
        .background(
            GeometryReader { proxy in
                Color.clear.preference(key: TopToastHeightKey.self, value: proxy.size.height)
            }
        )
        .frame(maxWidth: TopToastLogic.barMax(scale), alignment: .center)
        .onPreferenceChange(TopToastHeightKey.self) { onHeight($0) }
    }
}

private struct TopToastHeightKey: PreferenceKey {
    static let defaultValue: CGFloat = 0
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) { value = max(value, nextValue()) }
}

private struct TopToastBadge: View {
    let kind: TopToastKind
    let scale: CGFloat

    var body: some View {
        let side = TopToastLogic.px(TopToastLogic.badge, scale)
        let glyph = TopToastLogic.px(TopToastLogic.glyph, scale)
        ZStack {
            RoundedRectangle(cornerRadius: TopToastLogic.px(TopToastLogic.badgeRadius, scale), style: .continuous)
                .fill(fill)
            ZStack(alignment: .topLeading) {
                mark
            }
            .frame(width: glyph, height: glyph, alignment: .topLeading)
        }
        .frame(width: side, height: side)
        .clipShape(RoundedRectangle(cornerRadius: TopToastLogic.px(TopToastLogic.badgeRadius, scale), style: .continuous))
    }

    private var fill: Color {
        switch kind {
        case .success: return Color(red: 0, green: 191 / 255, blue: 166 / 255)
        case .error: return Color(red: 229 / 255, green: 57 / 255, blue: 53 / 255)
        case .warning: return Color(red: 255 / 255, green: 201 / 255, blue: 60 / 255)
        }
    }

    @ViewBuilder private var mark: some View {
        switch kind {
        case .success:
            TopToastMark(data: TopToastLogic.checkPath, viewWidth: 10, viewHeight: 8, left: 2.3, top: 3.76, width: 9.4, height: 7.07, stroke: TopToastLogic.checkStroke, fill: false, color: .white, scale: scale)
        case .error:
            TopToastMark(data: TopToastLogic.xPath, viewWidth: 11, viewHeight: 11, left: 1.86, top: 1.86, width: 10.28, height: 10.28, stroke: TopToastLogic.xStroke, fill: true, color: .white, scale: scale)
        case .warning:
            TopToastMark(data: TopToastLogic.warningPath, viewWidth: 14, viewHeight: 12, left: 0.43, top: 0.87, width: 13.14, height: 11.83, stroke: TopToastLogic.warningStroke, fill: true, color: Color(red: 32 / 255, green: 36 / 255, blue: 74 / 255), scale: scale)
        }
    }
}

private struct TopToastClose: View {
    let scale: CGFloat
    private var ink: Color { QlutchDarkTheme.ink(Color(red: 32 / 255, green: 36 / 255, blue: 74 / 255)) }
    var body: some View {
        ZStack(alignment: .topLeading) {
            TopToastMark(data: TopToastLogic.closeAPath, viewWidth: 10, viewHeight: 10, left: 3.25, top: 3.25, width: 9.5, height: 9.5, stroke: TopToastLogic.closeStroke, fill: false, color: ink, scale: scale)
            TopToastMark(data: TopToastLogic.closeBPath, viewWidth: 10, viewHeight: 10, left: 3.25, top: 3.25, width: 9.5, height: 9.5, stroke: TopToastLogic.closeStroke, fill: false, color: ink, scale: scale)
        }
        .frame(width: TopToastLogic.px(TopToastLogic.close, scale), height: TopToastLogic.px(TopToastLogic.close, scale))
    }
}

private struct TopToastMark: View {
    let data: String
    let viewWidth: CGFloat
    let viewHeight: CGFloat
    let left: CGFloat
    let top: CGFloat
    let width: CGFloat
    let height: CGFloat
    let stroke: CGFloat
    let fill: Bool
    let color: Color
    let scale: CGFloat

    var body: some View {
        Canvas { context, size in
            let sx = size.width / viewWidth
            let sy = size.height / viewHeight
            let path = toastSvgPath(data).applying(CGAffineTransform(scaleX: sx, y: sy))
            if fill { context.fill(path, with: .color(color)) }
            context.stroke(
                path,
                with: .color(color),
                style: StrokeStyle(lineWidth: stroke * sx, lineCap: .round, lineJoin: .round)
            )
        }
        .frame(width: TopToastLogic.px(width, scale), height: TopToastLogic.px(height, scale))
        .offset(x: TopToastLogic.px(left, scale), y: TopToastLogic.px(top, scale))
    }
}

func toastSvgPath(_ data: String) -> Path {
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
