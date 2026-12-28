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
/// - 来源 pop 弹框复用系统 popover + PackActionMenu 同款白卡（r16 / 行高 46 / 1px 分隔线），右侧彩色来源图标；
/// - 「继续学」（Jump back in）：有进行中的学习条目时显示小标题 + 公共卡片 StudyResumeCard（进度环 / 课程卡片两种左侧图形），
///   卡片与搜索胶囊、我想学卡同宽（358，左右 16 设计 px 内边距，对齐原始截图）。
/// 英文按语义译为中文：Pick a lesson → 选择课程，Search → 搜索，I want to study... → 我想学…，Notes → 笔记，Photo → 照片，Equation → 公式，Jump back in → 继续学。
struct LessonPickSheet: View {
    let onDismiss: () -> Void
    let onSource: (LessonSource) -> Void
    /// 输入框有内容时右下角出现发送消息按钮，点它回调已填写的学习内容。
    var onSend: (String) -> Void = { _ in }
    /// 「继续学」列表（首页快照「接着学」映射而来；空则不显示该模块）。
    var resume: [StudyResumeItem] = []
    var onResume: (StudyResumeItem) -> Void = { _ in }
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
                        .foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink))
                        .frame(maxWidth: .infinity, alignment: .center)
                ),
                minHeight: minH,
                heightCap: minH,
                // 内容左右 16 设计 px（原始截图：搜索胶囊 / 我想学卡 / 继续学卡片同宽 358、左缘对齐 16）。
                horizontalPadding: 16
            ) {
                // 顶部留 16 设计 px：让搜索胶囊与上方标题/关闭圆钮之间保持间距，不贴在一起。
                VStack(alignment: .leading, spacing: 18 * scale) {
                    SearchCapsule(
                        text: query,
                        placeholder: "搜索",
                        onChange: { query = $0 },
                        onClear: { query = "" },
                        scale: scale,
                        widthPx: 358,
                        height: .Size52,
                        submitState: true
                    )
                    goalCard(scale: scale)
                    jumpBackIn(scale: scale)
                }
                .padding(.top, 16 * scale)
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    /// 「继续学」（Jump back in）：原始截图实测 = 小标题 17 SemiBold（墨迹距我想学卡底 30、距首张卡片 16）、
    /// 竖排公共卡片间距 12；外层 18 + 这里 6 = 24 设计 px（与 Android 同口径）。
    @ViewBuilder
    private func jumpBackIn(scale: CGFloat) -> some View {
        if !resume.isEmpty {
            VStack(alignment: .leading, spacing: 12 * scale) {
                Text(StudyResumeLogic.title)
                    .font(qlutchFont("NotoSansSC-SemiBold", 17 * scale))
                    .foregroundStyle(QlutchDarkTheme.ink(studyInk))
                    .frame(maxWidth: .infinity, alignment: .leading)
                ForEach(resume) { item in
                    StudyResumeCard(
                        art: item.art,
                        title: item.title,
                        subtitle: item.subtitle,
                        scale: scale
                    ) {
                        onResume(item)
                    }
                }
            }
            .padding(.top, 6 * scale)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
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
            .foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink))
            .autocorrectionDisabled()
            .frame(minHeight: 24 * scale, alignment: .leading)
            // 输入框有内容时右下角自动出现发送消息按钮（深色圆钮 + 向上箭头）。
            HStack(spacing: 0) {
                // 「+」按钮：同时是来源 pop 弹框的锚点（左缘对齐、位于下方）。
                // 线性 + 号墨迹 13.3×13.3 设计 px、描边 1.5、圆头、#0F172A；
                // 墨迹左缘与「我想学…」输入文案左缘对齐（距卡片左 20 设计 px），同时底缘距卡片底同为 20 设计 px
                // （44 盒内墨迹占 x 0..13.3 / y 22.7..36.0，中心 6.65 / 29.35；左右、底边距一致）。
                Button(action: { menuOpen = true }) {
                    LessonPlusMark()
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
                                .fill(QlutchDarkTheme.active ? QlutchDarkTheme.page : lessonInk)
                                .frame(width: 36 * scale, height: 36 * scale)
                                .overlay(Circle().stroke(QlutchDarkTheme.active ? QlutchDarkTheme.primaryStroke : Color.clear, lineWidth: QlutchDarkTheme.active ? 2 : 0))
                            LessonSendArrow()
                                .frame(width: 18 * scale, height: 18 * scale)
                        }
                        // 44 盒内右下对齐：圆钮与消息框右边缘、下边缘的间距同为 12 设计 px。
                        .frame(width: 44 * scale, height: 44 * scale, alignment: .bottomTrailing)
                        .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel("发送消息")
                }
            }
        }
        // 右/下内边距同为 12：发送消息按钮与消息框右边缘、下边缘间距相等。
        .padding(.leading, 20 * scale)
        .padding(.trailing, 12 * scale)
        .padding(.top, 18 * scale)
        .padding(.bottom, 12 * scale)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(QlutchDarkTheme.surface(PublicTone.white), in: shape)
        .overlay(shape.strokeBorder(lessonCardLine, lineWidth: 1 * scale))
        .shadow(color: lessonInk.opacity(0.06), radius: 9 * scale, x: 0, y: 6 * scale)
    }
}

/// 卡片左下角「+」号：44 盒内绘制（墨迹 13.3×13.3 设计 px、描边 1.5、圆头、#0F172A；
/// 墨迹左缘贴盒左、顶缘距盒顶 22.7 设计 px → 距卡片左、底边缘同为 20 设计 px）。
private struct LessonPlusMark: View {
    var body: some View {
        Canvas { context, size in
            let k = size.width / 44
            let sw = 1.5 * k
            let cx = 6.65 * k
            let cy = 29.35 * k
            let half = (13.3 - 1.5) / 2 * k
            var path = Path()
            path.move(to: CGPoint(x: cx - half, y: cy))
            path.addLine(to: CGPoint(x: cx + half, y: cy))
            path.move(to: CGPoint(x: cx, y: cy - half))
            path.addLine(to: CGPoint(x: cx, y: cy + half))
            context.stroke(path, with: .color(QlutchDarkTheme.ink(lessonInk)), style: StrokeStyle(lineWidth: sw, lineCap: .round))
        }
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
                            .foregroundStyle(QlutchDarkTheme.ink(lessonInk))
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
        .background(QlutchDarkTheme.surface(PublicTone.white), in: shape)
        .overlay(shape.strokeBorder(lessonMenuLine, lineWidth: 1 * scale))
        .shadow(color: lessonInk.opacity(0.16), radius: 9 * scale, x: 0, y: 6 * scale)
    }
}

/// 六项来源的右侧线性图标：统一 24 设计 px 方盒、2 单位描边，图形外沿都占满 22×22（1..23），
/// 六项的宽高尺寸保持一致。PDF / YouTube 红 #EE4444、PowerPoint 橙 #F97216、其余 #0F172A。
private struct LessonSourceIcon: View {
    let source: LessonSource
    let scale: CGFloat

    private func stroke(_ context: inout GraphicsContext, _ path: Path, _ color: Color, _ width: CGFloat) {
        context.stroke(path, with: .color(color), style: StrokeStyle(lineWidth: width, lineCap: .round, lineJoin: .round))
    }

    var body: some View {
        let side = 24 * scale
        if source == .pdf {
            ZStack(alignment: .bottom) {
                Canvas { context, size in
                    let u = min(size.width, size.height) / 24
                    let strokeWidth = 2 * u
                    var page = Path()
                    page.move(to: CGPoint(x: 2 * u, y: 2 * u))
                    page.addLine(to: CGPoint(x: 14 * u, y: 2 * u))
                    page.addLine(to: CGPoint(x: 22 * u, y: 10 * u))
                    page.addLine(to: CGPoint(x: 22 * u, y: 22 * u))
                    page.addLine(to: CGPoint(x: 2 * u, y: 22 * u))
                    page.closeSubpath()
                    stroke(&context, page, lessonPdfRed, strokeWidth)
                    var fold = Path()
                    fold.move(to: CGPoint(x: 14 * u, y: 2 * u))
                    fold.addLine(to: CGPoint(x: 14 * u, y: 10 * u))
                    fold.addLine(to: CGPoint(x: 22 * u, y: 10 * u))
                    stroke(&context, fold, lessonPdfRed, strokeWidth)
                }
                Text("PDF")
                    .font(.system(size: 6.4 * scale, weight: .heavy))
                    .foregroundStyle(lessonPdfRed)
                    .padding(.bottom, 3.5 * scale)
            }
            .frame(width: side, height: side)
        } else {
            Canvas { context, size in
                let u = min(size.width, size.height) / 24
                let sw = 2 * u
                switch source {
                case .powerpoint:
                    let screen = Path(roundedRect: CGRect(x: 2 * u, y: 2 * u, width: 20 * u, height: 12 * u), cornerRadius: 2.5 * u)
                    stroke(&context, screen, lessonPptOrange, sw)
                    var legs = Path()
                    legs.move(to: CGPoint(x: 12 * u, y: 14 * u))
                    legs.addLine(to: CGPoint(x: 12 * u, y: 18.5 * u))
                    legs.move(to: CGPoint(x: 12 * u, y: 18.5 * u))
                    legs.addLine(to: CGPoint(x: 4 * u, y: 22 * u))
                    legs.move(to: CGPoint(x: 12 * u, y: 18.5 * u))
                    legs.addLine(to: CGPoint(x: 20 * u, y: 22 * u))
                    stroke(&context, legs, lessonPptOrange, sw)
                    var bar = Path()
                    bar.move(to: CGPoint(x: 8 * u, y: 8 * u))
                    bar.addLine(to: CGPoint(x: 16 * u, y: 8 * u))
                    stroke(&context, bar, lessonPptOrange, sw)
                case .youtube:
                    let frame = Path(roundedRect: CGRect(x: 2 * u, y: 2 * u, width: 20 * u, height: 20 * u), cornerRadius: 5.5 * u)
                    stroke(&context, frame, lessonPdfRed, sw)
                    var play = Path()
                    play.move(to: CGPoint(x: 9.4 * u, y: 7.1 * u))
                    play.addLine(to: CGPoint(x: 16.4 * u, y: 12 * u))
                    play.addLine(to: CGPoint(x: 9.4 * u, y: 16.9 * u))
                    play.closeSubpath()
                    stroke(&context, play, lessonPdfRed, sw)
                case .notes:
                    let board = Path(roundedRect: CGRect(x: 2 * u, y: 4 * u, width: 20 * u, height: 18 * u), cornerRadius: 2.5 * u)
                    stroke(&context, board, QlutchDarkTheme.ink(lessonInk), sw)
                    let clip = Path(roundedRect: CGRect(x: 7 * u, y: 2 * u, width: 10 * u, height: 4 * u), cornerRadius: 1.2 * u)
                    stroke(&context, clip, QlutchDarkTheme.ink(lessonInk), sw)
                    var lines = Path()
                    lines.move(to: CGPoint(x: 6.5 * u, y: 11.5 * u))
                    lines.addLine(to: CGPoint(x: 17.5 * u, y: 11.5 * u))
                    lines.move(to: CGPoint(x: 6.5 * u, y: 16 * u))
                    lines.addLine(to: CGPoint(x: 15 * u, y: 16 * u))
                    stroke(&context, lines, QlutchDarkTheme.ink(lessonInk), sw)
                case .photo:
                    let frame = Path(roundedRect: CGRect(x: 2 * u, y: 2 * u, width: 20 * u, height: 20 * u), cornerRadius: 3 * u)
                    stroke(&context, frame, QlutchDarkTheme.ink(lessonInk), sw)
                    let sun = Path(ellipseIn: CGRect(x: 8.2 * u - 1.8 * u, y: 8.2 * u - 1.8 * u, width: 3.6 * u, height: 3.6 * u))
                    stroke(&context, sun, QlutchDarkTheme.ink(lessonInk), sw)
                    var mountain = Path()
                    mountain.move(to: CGPoint(x: 4.5 * u, y: 19 * u))
                    mountain.addLine(to: CGPoint(x: 9.5 * u, y: 13 * u))
                    mountain.addLine(to: CGPoint(x: 13 * u, y: 16.5 * u))
                    mountain.addLine(to: CGPoint(x: 15.5 * u, y: 14 * u))
                    mountain.addLine(to: CGPoint(x: 19.5 * u, y: 18.5 * u))
                    stroke(&context, mountain, QlutchDarkTheme.ink(lessonInk), sw)
                case .equation:
                    var sigma = Path()
                    sigma.move(to: CGPoint(x: 22 * u, y: 2 * u))
                    sigma.addLine(to: CGPoint(x: 2 * u, y: 2 * u))
                    sigma.addLine(to: CGPoint(x: 12.5 * u, y: 12 * u))
                    sigma.addLine(to: CGPoint(x: 2 * u, y: 22 * u))
                    sigma.addLine(to: CGPoint(x: 22 * u, y: 22 * u))
                    stroke(&context, sigma, QlutchDarkTheme.ink(lessonInk), sw)
                case .pdf:
                    break
                }
            }
            .frame(width: side, height: side)
        }
    }
}
