import SwiftUI

/// 选择课程弹框里「+」弹出的学习来源（附件 2 六项；英文按语义译为中文，PDF / PowerPoint / YouTube 为专有名词保留）。
enum LessonSource: String, CaseIterable, Identifiable {
    case pdf, powerpoint, youtube, notes, photo, equation

    var id: String { rawValue }

    var label: String {
        switch self {
        case .pdf: return "PDF"
        case .powerpoint: return "PowerPoint"
        case .youtube: return "YouTube"
        case .notes: return "笔记"
        case .photo: return "照片"
        case .equation: return "公式"
        }
    }
}

private let lessonPdfRed = Color(red: 238 / 255, green: 68 / 255, blue: 68 / 255)
private let lessonPptOrange = Color(red: 249 / 255, green: 114 / 255, blue: 22 / 255)
private let lessonInk = Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255)
private let lessonHint = Color(red: 101 / 255, green: 116 / 255, blue: 135 / 255)
private let lessonCardLine = Color(red: 232 / 255, green: 237 / 255, blue: 245 / 255)
private let lessonMenuLine = Color(red: 237 / 255, green: 238 / 255, blue: 242 / 255)

/// 首页右下角圆形按钮（开始学习）点开后的「选择课程」弹框（附件 1）：
/// - 复用公共 PublicSheet（圆角 32 顶、遮罩、右上关闭圆钮、标题居中）与 SearchCapsule（Size52 搜索胶囊，占位「搜索」）；
/// - 「我想学…」白卡：圆角 24 + 描边，输入想学的内容；左下「+」点开附件 2 的来源 pop 弹框；
/// - 来源 pop 弹框复用系统 popover + PackActionMenu 同款白卡（r16 / 行高 46 / 1px 分隔线），右侧彩色来源图标。
/// 英文按语义译为中文：Pick a lesson → 选择课程，Search → 搜索，I want to study... → 我想学…，Notes → 笔记，Photo → 照片，Equation → 公式。
struct LessonPickSheet: View {
    let onDismiss: () -> Void
    let onSource: (LessonSource) -> Void
    /// 输入框有内容时右下角出现发送消息按钮，点它回调已填写的学习内容。
    var onSend: (String) -> Void = { _ in }
    @Environment(\.tabContentWidth) private var tabContentWidth
    @State private var query = ""
    @State private var goal = ""
    @State private var menuOpen = false

    var body: some View {
        let scale = PublicScale.of(tabContentWidth)
        GeometryReader { proxy in
            // 与附件同款高弹层：顶部留 80 设计 px；minHeight 与 heightCap 同值固定高度，不超出屏幕上边界。
            let minH = tallFlowVisibleHeight(contentWidth: proxy.size.width, viewportHeight: proxy.size.height)
            PublicSheet(
                onDismiss: onDismiss,
                onClose: onDismiss,
                title: AnyView(
                    Text("选择课程")
                        .font(qlutchFont("NotoSansSC-SemiBold", 18))
                        .foregroundStyle(PublicTone.ink)
                        .frame(maxWidth: .infinity, alignment: .center)
                ),
                minHeight: minH,
                heightCap: minH
            ) {
                VStack(alignment: .leading, spacing: 18 * scale) {
                    SearchCapsule(
                        text: query,
                        placeholder: "搜索",
                        onChange: { query = $0 },
                        onClear: { query = "" },
                        scale: scale,
                        widthPx: 350,
                        height: .Size52
                    )
                    goalCard(scale: scale)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    private func goalCard(scale: CGFloat) -> some View {
        let shape = RoundedRectangle(cornerRadius: 24 * scale, style: .continuous)
        return VStack(alignment: .leading, spacing: 10 * scale) {
            TextField(
                "",
                text: $goal,
                prompt: Text("我想学…").foregroundStyle(lessonHint)
            )
            .font(qlutchFont("NotoSansSC-Regular", 17 * scale))
            .foregroundStyle(PublicTone.ink)
            .autocorrectionDisabled()
            .frame(minHeight: 24 * scale, alignment: .leading)
            // 输入框有内容时右下角自动出现发送消息按钮（深色圆钮 + 向上箭头）。
            HStack(spacing: 0) {
                // 「+」按钮：同时是来源 pop 弹框的锚点（左缘对齐、位于下方）。
                Button(action: { menuOpen = true }) {
                    PublicIconMark(icon: .Plus, tint: lessonInk)
                        .frame(width: 24 * scale, height: 24 * scale)
                        .frame(width: 44 * scale, height: 44 * scale, alignment: .leading)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel("添加学习来源")
                .popover(
                    isPresented: $menuOpen,
                    attachmentAnchor: .point(UnitPoint(x: 0.02, y: 0.95)),
                    arrowEdge: .top
                ) {
                    LessonSourceMenu(scale: scale) { source in
                        menuOpen = false
                        onSource(source)
                    }
                    .presentationCompactAdaptation(.popover)
                    .presentationBackground(.clear)
                }
                Spacer(minLength: 0)
                if !goal.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                    Button(action: { onSend(goal.trimmingCharacters(in: .whitespacesAndNewlines)) }) {
                        ZStack {
                            Circle()
                                .fill(lessonInk)
                                .frame(width: 36 * scale, height: 36 * scale)
                            LessonSendArrow()
                                .frame(width: 18 * scale, height: 18 * scale)
                        }
                        .frame(width: 44 * scale, height: 44 * scale, alignment: .trailing)
                        .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel("发送消息")
                }
            }
        }
        .padding(.leading, 20 * scale)
        .padding(.trailing, 20 * scale)
        .padding(.top, 18 * scale)
        .padding(.bottom, 8 * scale)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(PublicTone.white, in: shape)
        .overlay(shape.strokeBorder(lessonCardLine, lineWidth: 1 * scale))
        .shadow(color: lessonInk.opacity(0.06), radius: 9 * scale, x: 0, y: 6 * scale)
    }
}

/// 发送消息按钮里的白色向上箭头（18 盒）。
private struct LessonSendArrow: View {
    var body: some View {
        Canvas { context, size in
            let w = size.width
            let h = size.height
            let stroke = min(w, h) * 0.115
            var path = Path()
            path.move(to: CGPoint(x: w * 0.5, y: h * 0.82))
            path.addLine(to: CGPoint(x: w * 0.5, y: h * 0.2))
            path.move(to: CGPoint(x: w * 0.22, y: h * 0.47))
            path.addLine(to: CGPoint(x: w * 0.5, y: h * 0.2))
            path.addLine(to: CGPoint(x: w * 0.78, y: h * 0.47))
            context.stroke(path, with: .color(.white), style: StrokeStyle(lineWidth: stroke, lineCap: .round, lineJoin: .round))
        }
    }
}

/// 附件 2 的来源 pop 弹框：白卡 r16（与公共 ⋮ 弹框 PublicPackActionMenu 同款阴影/分隔线），行高 46，右侧彩色来源图标。
struct LessonSourceMenu: View {
    var scale: CGFloat = 1
    let onPick: (LessonSource) -> Void

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 16 * scale, style: .continuous)
        VStack(spacing: 0) {
            ForEach(Array(LessonSource.allCases.enumerated()), id: \.element.id) { index, source in
                if index > 0 {
                    Rectangle()
                        .fill(lessonMenuLine)
                        .frame(height: 1 * scale)
                }
                Button(action: { onPick(source) }) {
                    HStack(spacing: 8 * scale) {
                        Text(source.label)
                            .font(qlutchFont("NotoSansSC-Regular", 17 * scale))
                            .foregroundStyle(lessonInk)
                            .lineLimit(1)
                        Spacer(minLength: 0)
                        LessonSourceIcon(source: source, scale: scale)
                    }
                    .padding(.horizontal, 16 * scale)
                    .frame(height: 46 * scale)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }
        }
        .frame(width: 200 * scale)
        .background(PublicTone.white, in: shape)
        .overlay(shape.strokeBorder(lessonMenuLine, lineWidth: 1 * scale))
        .shadow(color: lessonInk.opacity(0.16), radius: 9 * scale, x: 0, y: 6 * scale)
    }
}

/// 六项来源的右侧小图标（26 设计 px 盒，线宽约 1.8）。
private struct LessonSourceIcon: View {
    let source: LessonSource
    let scale: CGFloat

    private func stroke(_ context: inout GraphicsContext, _ path: Path, _ color: Color, _ width: CGFloat) {
        context.stroke(path, with: .color(color), style: StrokeStyle(lineWidth: width, lineCap: .round, lineJoin: .round))
    }

    var body: some View {
        if source == .pdf {
            VStack(spacing: 0) {
                Canvas { context, size in
                    let w = size.width
                    let h = size.height
                    let width = min(w, h) * 0.16
                    var page = Path()
                    page.move(to: CGPoint(x: w * 0.16, y: h * 0.08))
                    page.addLine(to: CGPoint(x: w * 0.60, y: h * 0.08))
                    page.addLine(to: CGPoint(x: w * 0.88, y: h * 0.36))
                    page.addLine(to: CGPoint(x: w * 0.88, y: h * 0.92))
                    page.addLine(to: CGPoint(x: w * 0.16, y: h * 0.92))
                    page.closeSubpath()
                    stroke(&context, page, lessonPdfRed, width)
                    var fold = Path()
                    fold.move(to: CGPoint(x: w * 0.60, y: h * 0.08))
                    fold.addLine(to: CGPoint(x: w * 0.60, y: h * 0.36))
                    fold.addLine(to: CGPoint(x: w * 0.88, y: h * 0.36))
                    stroke(&context, fold, lessonPdfRed, width)
                }
                .frame(width: 15 * scale, height: 13 * scale)
                Text("PDF")
                    .font(.system(size: 6.6 * scale, weight: .heavy))
                    .foregroundStyle(lessonPdfRed)
                    .lineLimit(1)
            }
            .frame(width: 26 * scale, height: 26 * scale)
        } else {
            Canvas { context, size in
                let w = size.width
                let h = size.height
                let width = min(w, h) * 0.085
                switch source {
                case .powerpoint:
                    let screen = Path(roundedRect: CGRect(x: w * 0.12, y: h * 0.14, width: w * 0.76, height: h * 0.48), cornerRadius: w * 0.09)
                    stroke(&context, screen, lessonPptOrange, width)
                    var legs = Path()
                    legs.move(to: CGPoint(x: w * 0.5, y: h * 0.62))
                    legs.addLine(to: CGPoint(x: w * 0.5, y: h * 0.78))
                    legs.move(to: CGPoint(x: w * 0.5, y: h * 0.78))
                    legs.addLine(to: CGPoint(x: w * 0.28, y: h * 0.93))
                    legs.move(to: CGPoint(x: w * 0.5, y: h * 0.78))
                    legs.addLine(to: CGPoint(x: w * 0.72, y: h * 0.93))
                    stroke(&context, legs, lessonPptOrange, width)
                    var bar = Path()
                    bar.move(to: CGPoint(x: w * 0.34, y: h * 0.42))
                    bar.addLine(to: CGPoint(x: w * 0.66, y: h * 0.42))
                    stroke(&context, bar, lessonPptOrange, width)
                case .youtube:
                    let frame = Path(roundedRect: CGRect(x: w * 0.08, y: h * 0.2, width: w * 0.84, height: h * 0.6), cornerRadius: w * 0.2)
                    stroke(&context, frame, lessonPdfRed, width)
                    var play = Path()
                    play.move(to: CGPoint(x: w * 0.41, y: h * 0.36))
                    play.addLine(to: CGPoint(x: w * 0.65, y: h * 0.5))
                    play.addLine(to: CGPoint(x: w * 0.41, y: h * 0.64))
                    play.closeSubpath()
                    stroke(&context, play, lessonPdfRed, min(w, h) * 0.075)
                case .notes:
                    let sheet = Path(roundedRect: CGRect(x: w * 0.18, y: h * 0.2, width: w * 0.64, height: h * 0.72), cornerRadius: w * 0.09)
                    stroke(&context, sheet, lessonInk, width)
                    let clip = Path(roundedRect: CGRect(x: w * 0.36, y: h * 0.07, width: w * 0.28, height: h * 0.2), cornerRadius: w * 0.06)
                    stroke(&context, clip, lessonInk, width)
                    var lines = Path()
                    lines.move(to: CGPoint(x: w * 0.32, y: h * 0.5))
                    lines.addLine(to: CGPoint(x: w * 0.68, y: h * 0.5))
                    lines.move(to: CGPoint(x: w * 0.32, y: h * 0.68))
                    lines.addLine(to: CGPoint(x: w * 0.6, y: h * 0.68))
                    stroke(&context, lines, lessonInk, width)
                case .photo:
                    let frame = Path(roundedRect: CGRect(x: w * 0.1, y: h * 0.1, width: w * 0.8, height: h * 0.8), cornerRadius: w * 0.14)
                    stroke(&context, frame, lessonInk, width)
                    let sun = Path(ellipseIn: CGRect(x: w * 0.33 - w * 0.065, y: h * 0.35 - w * 0.065, width: w * 0.13, height: w * 0.13))
                    stroke(&context, sun, lessonInk, min(w, h) * 0.075)
                    var mountain = Path()
                    mountain.move(to: CGPoint(x: w * 0.2, y: h * 0.74))
                    mountain.addLine(to: CGPoint(x: w * 0.44, y: h * 0.52))
                    mountain.addLine(to: CGPoint(x: w * 0.58, y: h * 0.64))
                    mountain.addLine(to: CGPoint(x: w * 0.68, y: h * 0.56))
                    mountain.addLine(to: CGPoint(x: w * 0.82, y: h * 0.7))
                    stroke(&context, mountain, lessonInk, width)
                case .equation:
                    var sigma = Path()
                    sigma.move(to: CGPoint(x: w * 0.2, y: h * 0.17))
                    sigma.addLine(to: CGPoint(x: w * 0.82, y: h * 0.17))
                    sigma.addLine(to: CGPoint(x: w * 0.5, y: h * 0.5))
                    sigma.addLine(to: CGPoint(x: w * 0.82, y: h * 0.83))
                    sigma.addLine(to: CGPoint(x: w * 0.2, y: h * 0.83))
                    stroke(&context, sigma, lessonInk, min(w, h) * 0.09)
                case .pdf:
                    break
                }
            }
            .frame(width: 26 * scale, height: 26 * scale)
        }
    }
}
