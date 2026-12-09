import SwiftUI

// C 契约 · 开始学习流程（v0.1.0-C · 2026-12-08）。三入口四层弹层；
// 未定义终点一律 toast「功能待开发」。尺寸基准 390×844：卡宽 358、左右 16、
// 贴底、圆角 32；出现与展开 300ms；出现与展开轻档震动。

enum LearnMode {
    case memory, tutor, live
}

func learnFlowHaptic() {
    UIImpactFeedbackGenerator(style: .light).impactOccurred()
}

func learnFlowAnimate(_ body: @escaping () -> Void) {
    withAnimation(.easeInOut(duration: 0.3), body)
}

/// 弹层头部的进度环资产住在 PackDetailAssets（知识包详情素材集）。
enum LearnFlowArt {
    static func image(_ name: String) -> UIImage? {
        if let url = Bundle.main.url(forResource: name, withExtension: "png", subdirectory: "PackDetailAssets") {
            return UIImage(contentsOfFile: url.path)
        }
        return shellUIImage(name)
    }
}

private func learnFlowColor(_ hex: String) -> Color {
    var value: UInt64 = 0
    let body = hex.hasPrefix("#") ? String(hex.dropFirst()) : hex
    guard body.count == 6, Scanner(string: body).scanHexInt64(&value) else { return ShellTone.brand }
    return Color(red: CGFloat((value >> 16) & 0xFF) / 255,
                 green: CGFloat((value >> 8) & 0xFF) / 255,
                 blue: CGFloat(value & 0xFF) / 255)
}

/// 弹层容器：贴底浮动卡。出现即轻震动（契约第 2 节各行「带震动」）。
struct LearnFlowCard<Content: View>: View {
    var onDismiss: () -> Void
    @ViewBuilder var content: Content

    var body: some View {
        GeometryReader { proxy in
            let scale = proxy.size.width / 390
            ZStack(alignment: .bottom) {
                Color.black.opacity(0.4).ignoresSafeArea().onTapGesture(perform: onDismiss)
                VStack(spacing: 0) { content }
                    .padding(.horizontal, 16)
                    .padding(.top, 20)
                    .padding(.bottom, 16)
                    .frame(width: 358 * scale)
                    .background(Color.white)
                    .clipShape(RoundedRectangle(cornerRadius: 32))
                    .shadow(color: Color.black.opacity(0.18), radius: 18, y: 8)
            }
            .onAppear { learnFlowHaptic() }
        }
    }
}

/// 高弹层容器（弹层B/C）：顶部 80、贴底、圆角 32。
struct TallFlowCard<Content: View>: View {
    var onDismiss: () -> Void
    @ViewBuilder var content: Content

    var body: some View {
        GeometryReader { proxy in
            let scale = proxy.size.width / 390
            ZStack(alignment: .top) {
                Color.black.opacity(0.4).ignoresSafeArea().onTapGesture(perform: onDismiss)
                VStack(spacing: 0) { content }
                    .frame(width: proxy.size.width, height: max(0, proxy.size.height - 80 * scale), alignment: .top)
                    .background(Color.white)
                    .clipShape(RoundedRectangle(cornerRadius: 32))
                    .shadow(color: Color.black.opacity(0.18), radius: 18, y: 8)
            }
            .onAppear { learnFlowHaptic() }
        }
    }
}

/// 学习方式行组：弹层A 与 弹层D 共用。展开时「更多学习方式」替换为练习模式锁定行。
struct LearnModeRows: View {
    var mode: LearnMode
    var expanded: Bool
    var onMode: (LearnMode) -> Void
    var onExpand: () -> Void
    var onStart: () -> Void
    var onLiveRow: () -> Void
    var onParked: () -> Void

    var body: some View {
        VStack(spacing: 12) {
            LearnModeRow(title: ShellCopy.memory, subtitle: ShellCopy.memorySub, art: ShellArt.memory, selected: mode == .memory) { onMode(.memory) }
            LearnModeRow(title: ShellCopy.tutor, subtitle: ShellCopy.tutorSub, art: ShellArt.tutor, selected: mode == .tutor) { onMode(.tutor) }
            LearnModeRow(title: ShellCopy.live, subtitle: ShellCopy.liveSub, art: HomeArt.fabGamepad, selected: mode == .live) {
                onMode(.live)
                onLiveRow()
            }
            if expanded {
                LockedPracticeRow { onParked() }
            } else {
                MoreModesRow { onExpand() }
            }
            ShellPrimaryButton(label: ShellCopy.start, action: onStart).padding(.top, 4)
        }
    }
}

private struct LearnModeRow: View {
    let title: String
    let subtitle: String
    let art: String
    let selected: Bool
    let action: () -> Void

    var body: some View {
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
}

private struct MoreModesRow: View {
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 8) {
                Text(ShellCopy.moreModes)
                    .font(qlutchFont("NotoSansSC-ExtraBold", 16))
                    .foregroundStyle(ShellTone.ink)
                ChevronDownShape()
                    .stroke(ShellTone.ink, style: StrokeStyle(lineWidth: 1.5, lineCap: .round, lineJoin: .round))
                    .frame(width: 13, height: 7)
            }
            .frame(maxWidth: .infinity)
            .frame(height: 52)
            .background(Color.white)
            .clipShape(RoundedRectangle(cornerRadius: 22))
            .overlay(RoundedRectangle(cornerRadius: 22).stroke(ShellTone.line, lineWidth: 1.5))
        }
        .buttonStyle(.plain)
    }
}

private struct LockedPracticeRow: View {
    let action: () -> Void

    var body: some View {
        Button(action: action) {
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
        .buttonStyle(.plain)
    }
}

/// 弹层A 学习方式选择（无头）。
struct LearnModeSheet: View {
    var mode: LearnMode
    var expanded: Bool
    var onMode: (LearnMode) -> Void
    var onExpand: () -> Void
    var onStart: () -> Void
    var onLiveRow: () -> Void
    var onParked: () -> Void
    var onDismiss: () -> Void

    var body: some View {
        LearnFlowCard(onDismiss: onDismiss) {
            LearnModeRows(
                mode: mode,
                expanded: expanded,
                onMode: onMode,
                onExpand: onExpand,
                onStart: onStart,
                onLiveRow: onLiveRow,
                onParked: onParked
            )
        }
    }
}

/// 弹层D 知识点学习方式选择（Learn 头）。idle = 待开始（浅底嫩芽）；否则进行中（嫩芽 + 光晕）。
struct NodeModeSheet: View {
    var nodeTitle: String
    var idle: Bool
    var mode: LearnMode
    var expanded: Bool
    var onMode: (LearnMode) -> Void
    var onExpand: () -> Void
    var onStart: () -> Void
    var onLiveRow: () -> Void
    var onParked: () -> Void
    var onDismiss: () -> Void

    var body: some View {
        LearnFlowCard(onDismiss: onDismiss) {
            VStack(spacing: 0) {
                Text(ShellCopy.learnTitle)
                    .font(qlutchFont("NotoSansSC-ExtraBold", 40))
                    .foregroundStyle(ShellTone.ink)
                    .padding(.bottom, 8)
                Group {
                    if idle {
                        ShellAsset(name: ShellArt.sproutIdle).frame(width: 96, height: 96)
                    } else {
                        ZStack {
                            ShellAsset(name: ShellArt.halo)
                                .frame(width: 132, height: 60)
                                .offset(y: 32)
                            ShellAsset(name: ShellArt.sproutActive).frame(width: 96, height: 96)
                        }
                        .frame(height: 110)
                    }
                }
                .padding(.bottom, 10)
                Text(nodeTitle)
                    .font(qlutchFont("NotoSansSC-Bold", 20))
                    .foregroundStyle(ShellTone.ink)
                    .lineLimit(2)
                    .multilineTextAlignment(.center)
                    .padding(.bottom, 20)
                LearnModeRows(
                    mode: mode,
                    expanded: expanded,
                    onMode: onMode,
                    onExpand: onExpand,
                    onStart: onStart,
                    onLiveRow: onLiveRow,
                    onParked: onParked
                )
            }
        }
    }
}

struct PackPickItem: Identifiable, Equatable {
    let id: String
    let title: String
    let barHex: String
    let cardCount: Int
}

/// 弹层B 选择知识包。数据 = GET /v1/knowledge/catalog/mine；包级进度无接口，进度环空心（契约第 6 节开放项）。
struct PackPickSheet: View {
    var packs: [PackPickItem]
    var selectedId: String?
    var onSelect: (String) -> Void
    var onStart: () -> Void
    var onDismiss: () -> Void
    @State private var query = ""

    private var filtered: [PackPickItem] {
        packs.filter { LearnFlowLogic.matches($0.title, query: query) }
    }

    var body: some View {
        TallFlowCard(onDismiss: onDismiss) {
            VStack(spacing: 16) {
                ZStack {
                    Text(ShellCopy.pickPack)
                        .font(qlutchFont("NotoSansSC-Bold", 18))
                        .foregroundStyle(ShellTone.ink)
                    HStack {
                        Spacer()
                        CircleCloseButton { onDismiss() }
                    }
                }
                ShellSearchField(placeholder: ShellCopy.searchPack, text: $query)
                ScrollView {
                    VStack(spacing: 14) {
                        ForEach(filtered) { item in
                            PackPickCard(item: item, selected: item.id == selectedId) {
                                onSelect(item.id)
                            }
                        }
                    }
                    .padding(.vertical, 4)
                }
                ShellPrimaryButton(label: ShellCopy.start, action: onStart)
            }
            .padding(.horizontal, 16)
            .padding(.top, 20)
            .padding(.bottom, 16)
        }
    }
}

private struct PackPickCard: View {
    let item: PackPickItem
    let selected: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 14) {
                VStack(alignment: .leading, spacing: 6) {
                    Text(item.title)
                        .font(qlutchFont("NotoSansSC-Bold", 17))
                        .foregroundStyle(ShellTone.ink)
                        .lineLimit(1)
                    Text(LearnFlowLogic.cardLine(item.cardCount))
                        .font(qlutchFont("NotoSansSC-Regular", 13))
                        .foregroundStyle(ShellTone.muted)
                }
                Spacer(minLength: 0)
                LearnFlowRing()
            }
            .padding(.leading, 26)
            .padding(.trailing, 14)
            .frame(height: 92)
            .background(Color.white)
            .background(learnFlowColor(item.barHex), in: RoundedRectangle(cornerRadius: 20))
            .overlay(alignment: .leading) {
                Rectangle().fill(learnFlowColor(item.barHex)).frame(width: 10)
            }
            .clipShape(RoundedRectangle(cornerRadius: 20))
            .overlay(RoundedRectangle(cornerRadius: 20).stroke(selected ? ShellTone.brand : ShellTone.line, lineWidth: selected ? 2 : 1.5))
        }
        .buttonStyle(.plain)
    }
}

/// 进度环：契约定稿复用 progress-ring 资产，百分比数据驱动；无数据时空心。
struct LearnFlowRing: View {
    var percent: Int? = nil

    var body: some View {
        ZStack {
            if let image = LearnFlowArt.image("progress-ring") {
                Image(uiImage: image).resizable().scaledToFit()
            } else {
                Circle().stroke(ShellTone.line, lineWidth: 6)
            }
            if let label = PackPageLogic.ringLabel(percent) {
                Text(label).font(qlutchFont("NotoSansSC-SemiBold", 14)).foregroundStyle(ShellTone.brand)
            }
        }
        .frame(width: 64, height: 64)
    }
}

struct PointPickItem: Identifiable, Equatable {
    let id: String
    let title: String
    let cardCount: Int
    let progress: Int?
}

/// 弹层C 选择知识点（标题「继续学习」）。接下来 = 当前节点；间隔重复本轮占位（契约第 2 节 #9/#10）。
struct PointPickSheet: View {
    var next: PointPickItem?
    var allCards: Int
    var dueCount: Int
    var onNext: (PointPickItem) -> Void
    var onStart: () -> Void
    var onParked: () -> Void
    var onBack: () -> Void
    var onDismiss: () -> Void
    @State private var query = ""

    var body: some View {
        TallFlowCard(onDismiss: onDismiss) {
            VStack(spacing: 16) {
                ZStack {
                    Text(ShellCopy.continueLearn)
                        .font(qlutchFont("NotoSansSC-Bold", 18))
                        .foregroundStyle(ShellTone.ink)
                    HStack {
                        CircleBackButton { onBack() }
                        Spacer()
                        CircleCloseButton { onDismiss() }
                    }
                }
                ShellSearchField(placeholder: ShellCopy.searchPack, text: $query)
                ScrollView {
                    VStack(alignment: .leading, spacing: 14) {
                        if let next, LearnFlowLogic.matches(next.title, query: query) {
                            HStack(spacing: 8) {
                                NextUpShape()
                                    .fill(ShellTone.ink)
                                    .frame(width: 14, height: 11)
                                Text(ShellCopy.nextUp)
                                    .font(qlutchFont("NotoSansSC-Bold", 15))
                                    .foregroundStyle(ShellTone.ink)
                            }
                            NextPointCard(item: next) { onNext(next) }
                        }
                        Text(ShellCopy.spacedRepeat)
                            .font(qlutchFont("NotoSansSC-Bold", 15))
                            .foregroundStyle(ShellTone.ink)
                            .padding(.top, 8)
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 14) {
                                RepeatCard(title: ShellCopy.dueReviews, count: dueCount) { onParked() }
                                RepeatCard(title: ShellCopy.allCards, count: allCards) { onParked() }
                            }
                        }
                    }
                    .padding(.vertical, 4)
                }
                ShellPrimaryButton(label: ShellCopy.start, action: onStart)
            }
            .padding(.horizontal, 16)
            .padding(.top, 20)
            .padding(.bottom, 16)
        }
    }
}

private struct NextPointCard: View {
    let item: PointPickItem
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 14) {
                LearnFlowRing(percent: item.progress)
                VStack(alignment: .leading, spacing: 6) {
                    Text(item.title)
                        .font(qlutchFont("NotoSansSC-Bold", 17))
                        .foregroundStyle(ShellTone.ink)
                        .lineLimit(1)
                    Text(LearnFlowLogic.cardLine(item.cardCount))
                        .font(qlutchFont("NotoSansSC-Regular", 13))
                        .foregroundStyle(ShellTone.muted)
                }
                Spacer(minLength: 0)
            }
            .padding(.horizontal, 14)
            .frame(height: 92)
            .background(Color.white)
            .clipShape(RoundedRectangle(cornerRadius: 20))
            .overlay(RoundedRectangle(cornerRadius: 20).stroke(ShellTone.mintLine, lineWidth: 2))
        }
        .buttonStyle(.plain)
    }
}

private struct RepeatCard: View {
    let title: String
    let count: Int
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 12) {
                HexRefreshIcon().frame(width: 56, height: 56)
                VStack(alignment: .leading, spacing: 6) {
                    Text(title).font(qlutchFont("NotoSansSC-Bold", 16)).foregroundStyle(ShellTone.ink)
                    Text(LearnFlowLogic.cardLine(count)).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
                }
            }
            .padding(.horizontal, 14)
            .frame(width: 236, height: 92, alignment: .leading)
            .background(Color.white)
            .clipShape(RoundedRectangle(cornerRadius: 20))
            .overlay(RoundedRectangle(cornerRadius: 20).stroke(ShellTone.line, lineWidth: 1.5))
        }
        .buttonStyle(.plain)
    }
}

/// 「间隔重复」卡图标：无切图，按契约第 5 节矢量绘制（六边形 + 刷新箭头）。
struct HexRefreshIcon: View {
    var body: some View {
        ZStack {
            HexShape().fill(learnFlowHexBlue)
            RefreshGlyph()
                .stroke(Color.white, style: StrokeStyle(lineWidth: 2, lineCap: .round, lineJoin: .round))
                .padding(14)
        }
    }

    private var learnFlowHexBlue: Color {
        Color(red: 0.29, green: 0.49, blue: 0.95)
    }
}

private struct HexShape: Shape {
    func path(in rect: CGRect) -> Path {
        var path = Path()
        let center = CGPoint(x: rect.midX, y: rect.midY)
        let radius = min(rect.width, rect.height) / 2
        for index in 0..<6 {
            let angle = CGFloat(index) * .pi / 3 - .pi / 2
            let point = CGPoint(x: center.x + radius * cos(angle), y: center.y + radius * sin(angle))
            if index == 0 {
                path.move(to: point)
            } else {
                path.addLine(to: point)
            }
        }
        path.closeSubpath()
        return path
    }
}

private struct RefreshGlyph: Shape {
    func path(in rect: CGRect) -> Path {
        var path = Path()
        let center = CGPoint(x: rect.midX, y: rect.midY)
        let radius = min(rect.width, rect.height) / 2
        path.addArc(center: center, radius: radius,
                    startAngle: .degrees(140), endAngle: .degrees(320), clockwise: false)
        path.addArc(center: center, radius: radius,
                    startAngle: .degrees(-40), endAngle: .degrees(140), clockwise: false)
        return path
    }
}

private struct CircleCloseButton: View {
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            CircleCloseShape()
                .stroke(ShellTone.ink, style: StrokeStyle(lineWidth: 1.5, lineCap: .round))
                .frame(width: 11, height: 11)
                .frame(width: 40, height: 40)
                .background(Color.white, in: Circle())
                .overlay(Circle().stroke(ShellTone.line, lineWidth: 1.5))
        }
        .buttonStyle(.plain)
    }
}

private struct CircleBackButton: View {
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            CircleBackShape()
                .stroke(ShellTone.ink, style: StrokeStyle(lineWidth: 1.5, lineCap: .round, lineJoin: .round))
                .frame(width: 7, height: 12)
                .frame(width: 40, height: 40)
                .background(Color.white, in: Circle())
                .overlay(Circle().stroke(ShellTone.line, lineWidth: 1.5))
        }
        .buttonStyle(.plain)
    }
}

/// 弹层线性图标：按 figma-to-code 导出的 SVG（svgs/432f49、1h1f4sz、
/// 101xbff+1q27tvf、1i8qvdj）矢量绘制，线宽 1.5、圆头、墨色（#20244A）。
private struct ChevronDownShape: Shape {
    func path(in rect: CGRect) -> Path {
        var path = Path()
        path.move(to: CGPoint(x: rect.minX + rect.width * 0.0577, y: rect.minY + rect.height * 0.1071))
        path.addLine(to: CGPoint(x: rect.minX + rect.width * 0.5, y: rect.minY + rect.height * 0.8929))
        path.addLine(to: CGPoint(x: rect.minX + rect.width * 0.9038, y: rect.minY + rect.height * 0.1071))
        return path
    }
}

private struct CircleCloseShape: Shape {
    func path(in rect: CGRect) -> Path {
        var path = Path()
        path.move(to: CGPoint(x: rect.minX + rect.width * 0.0682, y: rect.minY + rect.height * 0.0682))
        path.addLine(to: CGPoint(x: rect.minX + rect.width * 0.9318, y: rect.minY + rect.height * 0.9318))
        path.move(to: CGPoint(x: rect.minX + rect.width * 0.9318, y: rect.minY + rect.height * 0.0682))
        path.addLine(to: CGPoint(x: rect.minX + rect.width * 0.0682, y: rect.minY + rect.height * 0.9318))
        return path
    }
}

private struct CircleBackShape: Shape {
    func path(in rect: CGRect) -> Path {
        var path = Path()
        path.move(to: CGPoint(x: rect.minX + rect.width * 0.8036, y: rect.minY + rect.height * 0.0625))
        path.addLine(to: CGPoint(x: rect.minX + rect.width * 0.1071, y: rect.minY + rect.height * 0.4688))
        path.addLine(to: CGPoint(x: rect.minX + rect.width * 0.8036, y: rect.minY + rect.height * 0.875))
        return path
    }
}

/// 「接下来」进入箭头（svgs/1i8qvdj，14×11）：逐段转录稿件 fill 路径。
private struct NextUpShape: Shape {
    func path(in rect: CGRect) -> Path {
        var path = Path()
        let w = rect.width / 14, h = rect.height / 11
        func p(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: rect.minX + x * w, y: rect.minY + y * h) }
        path.move(to: p(13.8421, 7.38128))
        path.addLine(to: p(10.6114, 10.6122))
        path.addCurve(to: p(10.2305, 10.77), control1: p(10.5104, 10.7132), control2: p(10.3733, 10.77))
        path.addCurve(to: p(9.84951, 10.6122), control1: p(10.0876, 10.77), control2: p(9.95054, 10.7132))
        path.addCurve(to: p(9.69172, 10.2312), control1: p(9.74848, 10.5112), control2: p(9.69172, 10.3741))
        path.addCurve(to: p(9.84951, 9.85024), control1: p(9.69172, 10.0883), control2: p(9.74848, 9.95128))
        path.addLine(to: p(12.1615, 7.53879))
        path.addLine(to: p(6.99979, 7.53879))
        path.addCurve(to: p(2.05236, 5.48628), control1: p(5.14393, 7.53683), control2: p(3.36465, 6.79867))
        path.addCurve(to: p(0, 0.538485), control1: p(0.740065, 4.1739), control2: p(0.00195982, 2.39448))
        path.addCurve(to: p(0.157707, 0.157719), control1: p(0, 0.39567), control2: p(0.0567289, 0.258704))
        path.addCurve(to: p(0.538445, 0), control1: p(0.258685, 0.0567332), control2: p(0.395641, 0))
        path.addCurve(to: p(0.919183, 0.157719), control1: p(0.68125, 0), control2: p(0.818205, 0.0567332))
        path.addCurve(to: p(1.07689, 0.538485), control1: p(1.02016, 0.258704), control2: p(1.07689, 0.39567))
        path.addCurve(to: p(2.81363, 4.72495), control1: p(1.07867, 2.1089), control2: p(1.70326, 3.61449))
        path.addCurve(to: p(6.99979, 6.46182), control1: p(3.92401, 5.8354), control2: p(5.42949, 6.46004))
        path.addLine(to: p(12.1615, 6.46182))
        path.addLine(to: p(9.84951, 4.15037))
        path.addCurve(to: p(9.69172, 3.7694), control1: p(9.74848, 4.04933), control2: p(9.69172, 3.91229))
        path.addCurve(to: p(9.84951, 3.38842), control1: p(9.69172, 3.6265), control2: p(9.74848, 3.48946))
        path.addCurve(to: p(10.2305, 3.23061), control1: p(9.95054, 3.28738), control2: p(10.0876, 3.23061))
        path.addCurve(to: p(10.6114, 3.38842), control1: p(10.3733, 3.23061), control2: p(10.5104, 3.28738))
        path.addLine(to: p(13.8421, 6.61933))
        path.addCurve(to: p(13.959, 6.7941), control1: p(13.8921, 6.66934), control2: p(13.9319, 6.72873))
        path.addCurve(to: p(14, 7.00031), control1: p(13.9861, 6.85947), control2: p(14, 6.92954))
        path.addCurve(to: p(13.959, 7.20651), control1: p(14, 7.07107), control2: p(13.9861, 7.14114))
        path.addCurve(to: p(13.8421, 7.38128), control1: p(13.9319, 7.27188), control2: p(13.8921, 7.33127))
        path.closeSubpath()
        return path
    }
}
