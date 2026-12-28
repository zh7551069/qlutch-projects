import SwiftUI

enum ShellTone {
    private static let pageLight = Color(red: 246 / 255, green: 248 / 255, blue: 255 / 255)
    private static let inkLight = Color(red: 32 / 255, green: 36 / 255, blue: 74 / 255)
    private static let mutedLight = Color(red: 91 / 255, green: 97 / 255, blue: 133 / 255)
    private static let lineLight = Color(red: 228 / 255, green: 232 / 255, blue: 245 / 255)
    static var page: Color { QlutchDarkTheme.page(pageLight) }
    static var ink: Color { QlutchDarkTheme.ink(inkLight) }
    static var muted: Color { QlutchDarkTheme.muted(mutedLight) }
    static var line: Color { QlutchDarkTheme.border(lineLight) }
    static let brand = Color(red: 108 / 255, green: 92 / 255, blue: 231 / 255)
    static let mint = Color(red: 228 / 255, green: 250 / 255, blue: 245 / 255)
    static let mintLine = Color(red: 0 / 255, green: 191 / 255, blue: 166 / 255)
    static let button = Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255)
    static let chip = Color(red: 244 / 255, green: 246 / 255, blue: 251 / 255)
    static let kbd = Color(red: 214 / 255, green: 217 / 255, blue: 226 / 255)
    static let keyAlt = Color(red: 192 / 255, green: 197 / 255, blue: 209 / 255)
    static let classmate = Color(red: 43 / 255, green: 108 / 255, blue: 255 / 255)
    static let greenBar = Color(red: 126 / 255, green: 217 / 255, blue: 87 / 255)
}

enum ShellArt {
    static let memory = "969677789c98b35ff1e6d3a726b7d7ab2522be39"
    static let tutor = "ba1309acf46ffd6886073a27b435909af18ead7d"
    static let practice = "53d3fe53fb959b0072dc7472ab5e57321bb5bc70"
    static let dino = "8e6b21326c66710e61b09cd697ed431b9e77f88d"
    static let avatarZhe = "8bf1ab56f590b4b157a5037c1c9ae2759e496410"
    static let torch = "73c9951962f3f4335ad03efce038de51a15cf233"
    // C 契约 · 开始学习流程 v0.1.0-C 新增：弹层D Learn 头部水晶插画。
    static let sproutIdle = "989d78ec4972a792ea7480dc9c50148a32816eac"
    static let sproutActive = "d3436bc9282098d3c0663b631d8d8f568b91624a"
    static let halo = "fedc8924d7216f96f5c9dbf5773fa6c12678c624"
    // t737 复习蓝循环图标，透明底。继续学习弹层「间隔重复」卡左侧，槽位 56。
    static let review = "review-icon-blue-cycle-t737-transparent-1024"
}

enum ShellCopy {
    static let pending = "功能待开放"
    static let notStarted = "功能待开始"
    static let memory = "记忆模式"
    static let memorySub = "主动回忆，巩固记忆"
    static let tutor = "AI私教"
    static let tutorSub = "一步一步讲解"
    static let live = "Qlutch Live"
    static let liveSub = "和好友一起对战"
    static let moreModes = "更多学习方式"
    static let practice = "练习模式"
    static let practiceSub = "再答 N 题即可解锁"
    static let start = "开始学习"
    static let friendsTitle = "组团学习"
    static let onlinePk = "线上PK"
    static let packTitle = "知识包"
    static let mineTab = "我的知识包"
    static let publicTab = "公共知识包"
    static let cardCreate = "知识卡"
    static let cardCreateSub = "创建知识卡"
    static let noteCreate = "笔记"
    static let noteCreateSub = "创建自由笔记"
    static let packCreate = "知识包"
    static let packCreateSub = "创建新知识包"
    static let schoolTitle = "你在哪里上学？"
    static let schoolSearch = "搜索你的大学"
    static let classmatesSuffix = "位同学"
    // C 契约 · 开始学习流程 v0.1.0-C 新增文案。
    static let pendingDev = "功能待开发"
    static let pickPack = "选择知识包"
    static let searchPack = "搜索知识包"
    static let continueLearn = "继续学习"
    static let nextUp = "接下来"
    static let spacedRepeat = "间隔重复"
    static let dueReviews = "待复习"
    static let allCards = "全部卡片"
    static let learnTitle = "Learn"
    static func cardLine(_ count: Int) -> String { LearnFlowLogic.cardLine(count) }
}

func shellUIImage(_ name: String) -> UIImage? {
    if let url = Bundle.main.url(forResource: name, withExtension: "png", subdirectory: "ShellAssets") {
        return UIImage(contentsOfFile: url.path)
    }
    return HomeImage.uiImage(name)
}

struct ShellAsset: View {
    let name: String
    var crop = false
    var body: some View {
        if let image = shellUIImage(name) {
            Image(uiImage: image).resizable().aspectRatio(contentMode: crop ? .fill : .fit)
        } else {
            RoundedRectangle(cornerRadius: 8).fill(ShellTone.line)
        }
    }
}

struct PendingToast: View {
    var message: String = ShellCopy.pending
    var body: some View {
        Color.clear
            .frame(width: 0, height: 0)
            .onAppear { TopToastCenter.shared.showCapsule(message) }
            .onChange(of: message) { _, next in TopToastCenter.shared.showCapsule(next) }
    }
}

struct PendingSlot: View {
    @Environment(\.tabContentWidth) private var tabContentWidth
    @Environment(\.tabSafeBottom) private var tabSafeBottom

    var body: some View {
        PendingToast()
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .padding(.bottom, TabBarMetrics.px(TabBarMetrics.frameHeight, tabContentWidth) + tabSafeBottom)
            .background(ShellTone.page)
    }
}

struct ShellPrimaryButton: View {
    let label: String
    var icon: AnyView? = nil
    let action: () -> Void
    @Environment(\.tabContentWidth) private var tabContentWidth
    var body: some View {
        if let icon {
            ActionButton(type: .Primary, label: label, scale: PublicScale.of(tabContentWidth), action: action) {
                icon
            }
        } else {
            ActionButton(type: .Primary, label: label, scale: PublicScale.of(tabContentWidth), action: action)
        }
    }
}

struct ShellSecondaryButton: View {
    let label: String
    let action: () -> Void
    @Environment(\.tabContentWidth) private var tabContentWidth
    var body: some View {
        ActionButton(type: .Secondary, label: label, scale: PublicScale.of(tabContentWidth), action: action)
    }
}

struct ShellSearchField: View {
    let placeholder: String
    @Binding var text: String
    var onDismiss: (() -> Void)? = nil
    var submitState = false
    var onSubmit: (() -> Void)? = nil
    var onDone: (() -> Void)? = nil
    @Environment(\.tabContentWidth) private var tabContentWidth
    var body: some View {
        SearchCapsule(
            text: text,
            placeholder: placeholder,
            onChange: { text = $0 },
            onClear: { text = "" },
            showClear: !text.isEmpty,
            scale: PublicScale.of(tabContentWidth),
            onDone: onDone,
            onDismiss: onDismiss,
            submitState: submitState,
            onSubmit: onSubmit ?? onDone
        )
    }
}

struct ShellKeyboard: View {
    var onInsert: (String) -> Void
    var onDelete: () -> Void
    var onDone: () -> Void
    private let rows = [
        ["Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"],
        ["A", "S", "D", "F", "G", "H", "J", "K", "L"],
        ["Z", "X", "C", "V", "B", "N", "M"],
    ]
    var body: some View {
        VStack(spacing: 8) {
            ForEach(Array(rows.enumerated()), id: \.offset) { index, row in
                HStack(spacing: 6) {
                    if index == 2 { key("↑", alt: true) {} }
                    ForEach(row, id: \.self) { letter in
                        key(letter) { onInsert(letter.lowercased()) }
                    }
                    if index == 2 { key("⌫", alt: true, action: onDelete) }
                }
            }
            HStack(spacing: 6) {
                key("符号", alt: true) {}
                key("中/英", alt: true) {}
                key("空格") { onInsert(" ") }.frame(maxWidth: .infinity)
                key("123", alt: true) {}
                key("完成", done: true, action: onDone)
            }
        }
        .padding(.horizontal, 6)
        .padding(.vertical, 8)
        .frame(maxWidth: .infinity)
        .background(ShellTone.kbd)
    }

    private func key(_ label: String, alt: Bool = false, done: Bool = false, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(label)
                .font(qlutchFont("NotoSansSC-Medium", 14))
                .foregroundStyle(done ? Color.white : ShellTone.ink)
                .frame(minWidth: label.count > 1 ? 44 : 32, minHeight: 42)
                .background(done ? ShellTone.brand : (alt ? ShellTone.keyAlt : QlutchDarkTheme.surface(Color.white)))
                .clipShape(RoundedRectangle(cornerRadius: 6))
        }
        .buttonStyle(.plain)
    }
}

struct ShellSheet<Content: View>: View {
    var tall = false
    var onDismiss: () -> Void
    var onClose: (() -> Void)? = nil
    var title: String? = nil
    var titleSize: CGFloat = 17
    @ViewBuilder var content: () -> Content

    var body: some View {
        let _ = tall
        PublicSheet(
            onDismiss: onDismiss,
            onClose: onClose,
            title: title.map { label in
                AnyView(
                    Text(label)
                        .font(qlutchFont("NotoSansSC-SemiBold", titleSize))
                        .foregroundStyle(ShellTone.ink)
                        .frame(maxWidth: .infinity, alignment: onClose == nil ? .center : .leading)
                )
            }
        ) {
            VStack(alignment: .leading, spacing: 12) {
                content()
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

struct ShellActionMenu: View {
    let rows: [String]
    var onPick: (String) -> Void
    var body: some View {
        VStack(spacing: 0) {
            ForEach(rows, id: \.self) { label in
                Button { onPick(label) } label: {
                    HStack {
                        Text(label).font(qlutchFont("NotoSansSC-Medium", 16)).foregroundStyle(ShellTone.ink)
                        Spacer()
                        Text(menuMark(label)).foregroundStyle(ShellTone.muted)
                    }
                    .padding(.horizontal, 16)
                    .frame(height: 44)
                }
                .buttonStyle(.plain)
            }
        }
        .frame(width: 210)
        .padding(.vertical, 6)
        .background(QlutchDarkTheme.surface(Color.white))
        .clipShape(RoundedRectangle(cornerRadius: 16))
        .shadow(color: Color.black.opacity(0.12), radius: 12, y: 6)
    }
}

func menuMark(_ label: String) -> String {
    switch label {
    case "编辑": return "✎"
    case "分享": return "↗"
    case "移动": return "⇄"
    case "复制": return "⧉"
    case "归档": return "↓"
    case "文件": return "▤"
    case "照片": return "▣"
    case "知识包": return "▦"
    case "公式": return "∑"
    case "生成题目": return "✦"
    default: return "›"
    }
}

struct PlusMenu: View {
    let rows: [(String, String)]
    var onPick: (String) -> Void
    var body: some View {
        VStack(spacing: 0) {
            ForEach(Array(rows.enumerated()), id: \.offset) { _, row in
                Button { onPick(row.0) } label: {
                    HStack {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(row.0).font(qlutchFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ShellTone.ink)
                            if !row.1.isEmpty {
                                Text(row.1).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
                            }
                        }
                        Spacer()
                        Text("›").foregroundStyle(ShellTone.muted)
                    }
                    .padding(.horizontal, 16)
                    .padding(.vertical, 12)
                }
                .buttonStyle(.plain)
            }
        }
        .frame(width: 280)
        .padding(.vertical, 6)
        .background(QlutchDarkTheme.surface(Color.white))
        .clipShape(RoundedRectangle(cornerRadius: 20))
        .shadow(color: Color.black.opacity(0.16), radius: 16, y: 8)
    }
}

struct FilterChip: View {
    let label: String
    var action: () -> Void
    var body: some View {
        Button(action: action) {
            HStack(spacing: 4) {
                Text(label).font(qlutchFont("NotoSansSC-Medium", 14)).foregroundStyle(ShellTone.ink)
                Text("▾").font(.system(size: 12)).foregroundStyle(ShellTone.muted)
            }
            .padding(.horizontal, 14)
            .frame(height: 36)
            .background(QlutchDarkTheme.surface(Color.white))
            .clipShape(Capsule())
            .overlay(Capsule().stroke(ShellTone.line, lineWidth: 1.5))
        }
        .buttonStyle(.plain)
    }
}

/// Live 资源芯片：与首页一致的默认图标（ResourceChipKind.Live = 摇杆），不再用 fabGamepad 覆盖。
struct LiveChip: View {
    let label: String
    var action: () -> Void
    var body: some View {
        ResourceChip(kind: .Live, value: label, action: action)
    }
}

/// 连续学习芯片（知识包首页）：图标与首页一致（火焰/灰火焰），右侧显示数字（默认 0），数据走本地连胜记录。
struct CooldownChip: View {
    var streak: Int = 0
    var body: some View {
        ResourceChip(kind: streak > 0 ? .Streak : .StreakZero, value: "\(streak)", action: {})
            .accessibilityLabel("冷却")
    }
}

struct IconButton: View {
    let mark: String
    var action: () -> Void
    var body: some View {
        if mark == "‹" {
            CircleIconButton(showEdge: false, action: action) {
                HeaderBackChevron()
            }
        } else {
            CircleIconButton(action: action) {
                if let kind = circleIconKind(for: mark) {
                    CircleIconMark(kind: kind)
                } else {
                    Text(mark).font(.system(size: 16)).foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink))
                }
            }
        }
    }
}

/// 公共 FAB「+」尺寸（参考附件 4d1edb02 实测）：圆 Ø64，内部「+」可见 ink 24（占圆 37.5%）、笔画 2.8、圆头。
enum PageFabSpec {
    static let diameter: CGFloat = 64
    static let plusInk: CGFloat = 24
    static let plusStroke: CGFloat = 2.8
}

/// 右下角「+」圆形按钮（Ø64）：原用 28pt 字体字符「+」，字形 ink 仅约 13.5（占圆 22%），比附件明显偏小；
/// 现按附件用两笔圆头线段绘制「+」：路径盒 = ink − 笔画（21.2），加两端半圆头后可见 ink 正好 24、笔画 2.8。
struct PageFab: View {
    var action: () -> Void
    var body: some View {
        Button(action: action) {
            ZStack {
                Circle().fill(QlutchDarkTheme.active ? QlutchDarkTheme.page : ShellTone.button)
                if QlutchDarkTheme.active {
                    Circle().stroke(QlutchDarkTheme.primaryStroke, lineWidth: 2)
                }
                PageFabPlus()
                    .stroke(Color.white, style: StrokeStyle(lineWidth: PageFabSpec.plusStroke, lineCap: .round))
                    .frame(width: PageFabSpec.plusInk - PageFabSpec.plusStroke, height: PageFabSpec.plusInk - PageFabSpec.plusStroke)
            }
            .frame(width: PageFabSpec.diameter, height: PageFabSpec.diameter)
            .shadow(color: Color.black.opacity(0.18), radius: 8, y: 4)
        }
        .buttonStyle(.plain)
    }
}

private struct PageFabPlus: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: rect.minX, y: rect.midY))
        p.addLine(to: CGPoint(x: rect.maxX, y: rect.midY))
        p.move(to: CGPoint(x: rect.midX, y: rect.minY))
        p.addLine(to: CGPoint(x: rect.midX, y: rect.maxY))
        return p
    }
}

struct ShellToggle: View {
    @Binding var on: Bool
    var body: some View {
        Button { on.toggle() } label: {
            ZStack(alignment: on ? .trailing : .leading) {
                Capsule().fill(on ? ShellTone.mintLine : ShellTone.line)
                Circle().fill(Color.white).padding(3).frame(width: 28, height: 28)
            }
            .frame(width: 46, height: 28)
        }
        .buttonStyle(.plain)
    }
}

struct ShellChoiceRow: View {
    let title: String
    let selected: Bool
    var action: () -> Void
    var body: some View {
        Button(action: action) {
            HStack {
                Text(title)
                    .font(qlutchFont("NotoSansSC-Medium", 16))
                    .foregroundStyle(selected ? ShellTone.brand : ShellTone.ink)
                Spacer()
                if selected { Text("●").font(.system(size: 12)).foregroundStyle(ShellTone.brand) }
            }
            .frame(minHeight: 52)
        }
        .buttonStyle(.plain)
    }
}

struct SchoolRow: Identifiable {
    var id: String { name }
    let name: String
    let street: String?
    let classmates: Int?
    let mark: String
    let tint: Color
}

func schoolRows() -> [SchoolRow] {
    [
        SchoolRow(name: "King George V School (KGV)", street: "Tin Kwong Road", classmates: 848, mark: "K", tint: Color(red: 0.55, green: 0.12, blue: 0.25)),
        SchoolRow(name: "South Island School", street: "Nam Fung Road", classmates: 654, mark: "S", tint: Color(red: 0.12, green: 0.48, blue: 0.30)),
        SchoolRow(name: "Kellett School (Kowloon Bay Campus)", street: "Lam Hing Street", classmates: 581, mark: "K", tint: Color(red: 0.55, green: 0.11, blue: 0.17)),
        SchoolRow(name: "The University of Hong Kong (HKU)", street: nil, classmates: 542, mark: "H", tint: Color(red: 0.11, green: 0.31, blue: 0.61)),
        SchoolRow(name: "Island School", street: "Borrett Road", classmates: 533, mark: "I", tint: Color(red: 0.89, green: 0.23, blue: 0.18)),
        SchoolRow(name: "YMCA of Hong Kong Christian College", street: "Chung Yat Street", classmates: nil, mark: "Y", tint: Color(red: 0.10, green: 0.25, blue: 0.45)),
    ]
}

func classmateLabel(_ count: Int?) -> String? {
    guard let count else { return nil }
    return "\(count) \(ShellCopy.classmatesSuffix)"
}
