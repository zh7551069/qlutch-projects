import SwiftUI

/// Full-screen scrim and bottom sheet from「01 遮罩与底部半弹」.
/// Page width is read once: scale = min(contentWidth, 430) / 390.
/// Scrim fill stays #0F172A at 40%. Appear only changes the scrim layer opacity.

enum PublicSheetSpec {
    static let scrimMs: Double = 200
    static let sheetMs: Double = 240
    static let settleMs: Double = 240
    static let canvasHeight: CGFloat = 844
    static let width: CGFloat = 390
    static let radius: CGFloat = 32
    static let padTop: CGFloat = 16
    static let padX: CGFloat = 20
    static let padBottom: CGFloat = 24
    static let header: CGFloat = 44
    static let close: CGFloat = 40
    static let closeLeft: CGFloat = 310
    static let closeTop: CGFloat = 4
    static let easeX1: Double = 0.25
    static let easeY1: Double = 0.1
    static let easeX2: Double = 0.25
    static let easeY2: Double = 1
    static let sheetX1: Double = 0.2
    static let sheetY1: Double = 0.8
    static let sheetX2: Double = 0.2
    static let sheetY2: Double = 1
}

func cubicBezierEase(_ t: Double, _ x1: Double, _ y1: Double, _ x2: Double, _ y2: Double) -> Double {
    let clamped = min(1, max(0, t))
    if clamped <= 0 { return 0 }
    if clamped >= 1 { return 1 }
    var lo = 0.0
    var hi = 1.0
    for _ in 0..<24 {
        let u = (lo + hi) / 2
        let x = sampleBezier(u, x1, x2)
        if x < clamped { lo = u } else { hi = u }
    }
    return sampleBezier((lo + hi) / 2, y1, y2)
}

private func sampleBezier(_ u: Double, _ p1: Double, _ p2: Double) -> Double {
    let inv = 1 - u
    return 3 * inv * inv * u * p1 + 3 * inv * u * u * p2 + u * u * u
}

func publicScrimLayerAlpha(elapsedMs: Double, reduceMotion: Bool) -> Double {
    if reduceMotion || elapsedMs >= PublicSheetSpec.scrimMs { return 1 }
    if elapsedMs <= 0 { return 0 }
    return cubicBezierEase(
        elapsedMs / PublicSheetSpec.scrimMs,
        PublicSheetSpec.easeX1,
        PublicSheetSpec.easeY1,
        PublicSheetSpec.easeX2,
        PublicSheetSpec.easeY2
    )
}

func publicSheetTravel(elapsedMs: Double, reduceMotion: Bool) -> CGFloat {
    if reduceMotion || elapsedMs >= PublicSheetSpec.sheetMs { return 0 }
    if elapsedMs <= 0 { return 1 }
    let eased = cubicBezierEase(
        elapsedMs / PublicSheetSpec.sheetMs,
        PublicSheetSpec.sheetX1,
        PublicSheetSpec.sheetY1,
        PublicSheetSpec.sheetX2,
        PublicSheetSpec.sheetY2
    )
    return CGFloat(1 - eased)
}

func publicSheetMaxHeight(contentWidth: CGFloat, viewportHeight: CGFloat) -> CGFloat {
    let canvas = PublicSheetSpec.canvasHeight * PublicScale.of(contentWidth)
    let viewport = viewportHeight.isFinite && viewportHeight > 0 ? viewportHeight : canvas
    return min(canvas, viewport)
}

/// TallFlowCard visible height: viewport minus top inset 80×(width/390).
func tallFlowVisibleHeight(contentWidth: CGFloat, viewportHeight: CGFloat) -> CGFloat {
    let width = contentWidth.isFinite && contentWidth > 0 ? contentWidth : PublicSheetSpec.width
    let scale = width / PublicSheetSpec.width
    let viewport = viewportHeight.isFinite && viewportHeight > 0 ? viewportHeight : 0
    return max(0, viewport - 80 * scale)
}

/// Screen-relative height cap (default 80% of viewport).
func publicSheetScreenCapHeight(viewportHeight: CGFloat, fraction: CGFloat = 0.8) -> CGFloat {
    let viewport = viewportHeight.isFinite && viewportHeight > 0 ? viewportHeight : 0
    let frac = fraction.isFinite && fraction > 0 ? fraction : 0.8
    return max(0, viewport * frac)
}

/// Clamp sheet height. Optional heightCap caps the ceiling (e.g. 80% screen). minHeight never raises max above the ceiling.
func publicSheetClampHeight(contentWidth: CGFloat, viewportHeight: CGFloat, minHeight: CGFloat?, heightCap: CGFloat? = nil) -> (min: CGFloat?, max: CGFloat) {
    let baseMax = publicSheetMaxHeight(contentWidth: contentWidth, viewportHeight: viewportHeight)
    let viewport = viewportHeight.isFinite && viewportHeight > 0 ? viewportHeight : baseMax
    let ceiling: CGFloat
    if let heightCap, heightCap.isFinite, heightCap > 0 {
        ceiling = min(baseMax, min(heightCap, viewport))
    } else {
        ceiling = baseMax
    }
    guard let minHeight, minHeight.isFinite, minHeight > 0 else {
        return (nil, ceiling)
    }
    let minH = min(minHeight, ceiling)
    return (minH, max(ceiling, minH))
}

struct PublicScrim: View {
    var onDismiss: () -> Void
    var dismissEnabled = true
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var origin = Date()

    var body: some View {
        TimelineView(.animation(minimumInterval: 1.0 / 60.0, paused: reduceMotion || Date().timeIntervalSince(origin) * 1000 >= PublicSheetSpec.settleMs)) { timeline in
            let elapsed = reduceMotion ? PublicSheetSpec.settleMs : min(PublicSheetSpec.settleMs, timeline.date.timeIntervalSince(origin) * 1000)
            let layer = publicScrimLayerAlpha(elapsedMs: elapsed, reduceMotion: reduceMotion)
            (QlutchDarkTheme.active ? QlutchDarkTheme.scrim : Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255))
                .opacity(0.4)
                .opacity(layer)
                .ignoresSafeArea()
                .contentShape(Rectangle())
                .onTapGesture { if dismissEnabled { onDismiss() } }
        }
    }
}

struct PublicSheet<Content: View>: View {
    var onDismiss: () -> Void
    var dismissOnScrim = true
    var onClose: (() -> Void)? = nil
    /// 仅学习材料入口分享弹框使用统一关闭样式；默认关闭保持原样。
    var useMaterialsClose: Bool = false
    var title: AnyView? = nil
    var footer: AnyView? = nil
    var bottomInset: CGFloat = 0
    /// Optional floor so a short body can keep a taller sheet; never raises max above heightCap/ceiling.
    var minHeight: CGFloat? = nil
    /// Optional ceiling (e.g. 80% screen). Caps below the normal canvas max.
    var heightCap: CGFloat? = nil
    /// Optional horizontal padding override for full-bleed content (design pt, scaled here). Nil keeps the design padX.
    var horizontalPadding: CGFloat? = nil
    @ViewBuilder var content: () -> Content
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var origin: Date? = nil
    /// TimelineView can stop ticking while the keyboard is up, freezing the entrance mid-way.
    /// This flag is set after settleMs so the sheet still lands on screen.
    @State private var entranceSettled = false
    @State private var sheetHeight: CGFloat = 0
    @State private var contentHeight: CGFloat = 0
    @State private var footerHeight: CGFloat = 0

    var body: some View {
        GeometryReader { proxy in
            let scale = PublicScale.of(proxy.size.width)
            let clamped = publicSheetClampHeight(
                contentWidth: proxy.size.width,
                viewportHeight: proxy.size.height,
                minHeight: minHeight,
                heightCap: heightCap
            )
            let maxSheet = clamped.max
            let minSheet = clamped.min
            let motionDone = reduceMotion || (origin.map { Date().timeIntervalSince($0) * 1000 >= PublicSheetSpec.settleMs } ?? false)
            TimelineView(.animation(minimumInterval: 1.0 / 60.0, paused: motionDone)) { timeline in
                let elapsed = sheetElapsed(at: timeline.date)
                let travel = entranceSettled ? 0 : publicSheetTravel(elapsedMs: elapsed, reduceMotion: reduceMotion)
                let layer = entranceSettled ? 1 : publicScrimLayerAlpha(elapsedMs: elapsed, reduceMotion: reduceMotion)
                let showHeader = title != nil || onClose != nil
                let headerH = showHeader ? PublicSheetSpec.header * scale : 0
                let chrome = (PublicSheetSpec.padTop + PublicSheetSpec.padBottom) * scale + headerH + footerHeight
                let maxContent = max(0, maxSheet - chrome)
                let minContent = max(0, (minSheet ?? 0) - chrome)
                ZStack(alignment: .bottom) {
                    (QlutchDarkTheme.active ? QlutchDarkTheme.scrim : Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255))
                        .opacity(0.4)
                        .opacity(layer)
                        .ignoresSafeArea()
                        .contentShape(Rectangle())
                        .onTapGesture { if dismissOnScrim { onDismiss() } }
                    sheetBody(
                        scale: scale,
                        maxContent: maxContent,
                        minContent: minContent,
                        showHeader: showHeader
                    )
                        .frame(width: PublicSheetSpec.width * scale)
                        .padding(.bottom, bottomInset)
                        .background(QlutchDarkTheme.surface(Color.white), in: sheetShape(scale))
                        .clipShape(sheetShape(scale))
                        .shadow(color: Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255).opacity(0.14), radius: 20 * scale / 2, x: 0, y: -6 * scale)
                        .background(alignment: .center) {
                            sheetShape(scale)
                                .fill(Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255).opacity(0.09))
                                .padding(-1 * scale)
                                .blur(radius: 4 * scale / 2)
                        }
                        .background(
                            GeometryReader { geo in
                                Color.clear.preference(key: PublicSheetHeightKey.self, value: geo.size.height)
                            }
                        )
                        .transformEffect(CGAffineTransform(translationX: 0, y: sheetHeight > 0 ? sheetHeight * travel : proxy.size.height))
                }
                .frame(width: proxy.size.width, height: proxy.size.height)
                .clipped()
            }
        }
        .onPreferenceChange(PublicSheetHeightKey.self) { sheetHeight = $0 }
        .onPreferenceChange(PublicSheetContentHeightKey.self) { value in
            contentHeight = value
            if origin == nil && (value > 0 || minHeight != nil) { origin = Date() }
        }
        .onPreferenceChange(PublicSheetFooterHeightKey.self) { footerHeight = $0 }
        .task {
            let nanos = UInt64(PublicSheetSpec.settleMs * 1_000_000)
            try? await Task.sleep(nanoseconds: nanos)
            entranceSettled = true
        }
    }

    private func sheetElapsed(at date: Date) -> Double {
        if reduceMotion { return PublicSheetSpec.settleMs }
        guard let origin else { return 0 }
        return min(PublicSheetSpec.settleMs, date.timeIntervalSince(origin) * 1000)
    }

    @ViewBuilder
    private func sheetBody(scale: CGFloat, maxContent: CGFloat, minContent: CGFloat, showHeader: Bool) -> some View {
        let scrollHeight: CGFloat? = {
            if contentHeight == 0 {
                return minContent > 0 ? minContent : nil
            }
            return max(min(contentHeight, maxContent), minContent)
        }()
        VStack(spacing: 0) {
            if showHeader {
                ZStack(alignment: .topLeading) {
                    if let title {
                        title
                            // 标题始终居中于弹层几何中心，不受右侧关闭/左侧返回按钮占位影响。
                            .frame(maxWidth: .infinity, maxHeight: .infinity)
                    }
                    if let onClose {
                        if useMaterialsClose {
                            MaterialsUnifiedCloseButton(scale: scale, action: onClose)
                                .offset(
                                    x: (331 - (horizontalPadding ?? PublicSheetSpec.padX)) * scale,
                                    y: PublicSheetSpec.closeTop * scale
                                )
                        } else {
                            CircleIconButton(scale: scale, action: onClose) {
                                CircleIconMark(kind: .Close)
                            }
                            // 关闭按钮始终距弹层右边缘 padX（与距上边缘 padTop + closeTop 相等）；
                            // 内容横向内边距被改小（通栏）时相应右移补偿。
                            .offset(
                                x: (PublicSheetSpec.width - PublicSheetSpec.padX - PublicSheetSpec.close - (horizontalPadding ?? PublicSheetSpec.padX)) * scale,
                                y: PublicSheetSpec.closeTop * scale
                            )
                        }
                    }
                }
                .frame(height: PublicSheetSpec.header * scale)
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            ScrollView {
                content()
                    .background(
                        GeometryReader { geo in
                            Color.clear.preference(key: PublicSheetContentHeightKey.self, value: geo.size.height)
                        }
                    )
            }
            .scrollDisabled(contentHeight <= (scrollHeight ?? maxContent) + 0.5)
            .frame(height: scrollHeight)
            if let footer {
                footer
                    .background(
                        GeometryReader { geo in
                            Color.clear.preference(key: PublicSheetFooterHeightKey.self, value: geo.size.height)
                        }
                    )
            }
        }
        .padding(.top, PublicSheetSpec.padTop * scale)
        .padding(.horizontal, (horizontalPadding ?? PublicSheetSpec.padX) * scale)
        .padding(.bottom, PublicSheetSpec.padBottom * scale)
    }

    private func sheetShape(_ scale: CGFloat) -> UnevenRoundedRectangle {
        UnevenRoundedRectangle(
            topLeadingRadius: PublicSheetSpec.radius * scale,
            bottomLeadingRadius: 0,
            bottomTrailingRadius: 0,
            topTrailingRadius: PublicSheetSpec.radius * scale
        )
    }
}

private struct PublicSheetHeightKey: PreferenceKey {
    static let defaultValue: CGFloat = 0
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) { value = max(value, nextValue()) }
}

private struct PublicSheetContentHeightKey: PreferenceKey {
    static let defaultValue: CGFloat = 0
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) { value = max(value, nextValue()) }
}

private struct PublicSheetFooterHeightKey: PreferenceKey {
    static let defaultValue: CGFloat = 0
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) { value = max(value, nextValue()) }
}

/// 添加表情半屏弹框（复用 PublicSheet）：横排可选表情，点选回传 onPick。
struct MomentReactionSheet: View {
    let reactions: [PublicRaster]
    let onDismiss: () -> Void
    let onPick: (PublicRaster) -> Void
    var scale: CGFloat = 1

    var body: some View {
        PublicSheet(
            onDismiss: onDismiss,
            title: AnyView(Text("添加表情").font(qlutchFont("NotoSansSC-SemiBold", 16 * scale)).foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink)))
        ) {
            HStack(spacing: 12 * scale) {
                ForEach(reactions, id: \.self) { asset in
                    PublicRasterImage(asset: asset)
                        .frame(width: 32 * scale, height: 32 * scale)
                        .frame(width: 48 * scale, height: 48 * scale)
                        .background(QlutchDarkTheme.surface(PublicTone.white), in: Capsule())
                        .overlay(Capsule().stroke(QlutchDarkTheme.border(PublicTone.line), lineWidth: 1.5))
                        .contentShape(Capsule())
                        .onTapGesture { onPick(asset) }
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 8)
        }
    }
}
