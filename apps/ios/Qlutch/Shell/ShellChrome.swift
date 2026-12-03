import SwiftUI

enum ShellTone {
    static let page = Color(red: 246 / 255, green: 248 / 255, blue: 255 / 255)
    static let ink = Color(red: 32 / 255, green: 36 / 255, blue: 74 / 255)
    static let muted = Color(red: 91 / 255, green: 97 / 255, blue: 133 / 255)
    static let line = Color(red: 228 / 255, green: 232 / 255, blue: 245 / 255)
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
        Text(message)
            .font(qlutchFont("NotoSansSC-SemiBold", 14))
            .foregroundStyle(.white)
            .padding(.horizontal, 20)
            .padding(.vertical, 12)
            .background(ShellTone.button)
            .clipShape(Capsule())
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
    let action: () -> Void
    var body: some View {
        Button(action: action) {
            Text(label)
                .font(qlutchFont("NotoSansSC-ExtraBold", 17))
                .foregroundStyle(.white)
                .frame(maxWidth: .infinity)
                .frame(height: 52)
                .background(ShellTone.button)
                .clipShape(RoundedRectangle(cornerRadius: 26))
        }
        .buttonStyle(.plain)
    }
}

struct ShellSecondaryButton: View {
    let label: String
    let action: () -> Void
    var body: some View {
        Button(action: action) {
            Text(label)
                .font(qlutchFont("NotoSansSC-ExtraBold", 17))
                .foregroundStyle(ShellTone.ink)
                .frame(maxWidth: .infinity)
                .frame(height: 52)
                .background(Color.white)
                .clipShape(RoundedRectangle(cornerRadius: 26))
                .overlay(RoundedRectangle(cornerRadius: 26).stroke(ShellTone.line, lineWidth: 1.5))
        }
        .buttonStyle(.plain)
    }
}

struct ShellSearchField: View {
    let placeholder: String
    @Binding var text: String
    var body: some View {
        TextField("", text: $text, prompt: Text(placeholder).foregroundStyle(ShellTone.muted))
            .font(qlutchFont("NotoSansSC-Regular", 15))
            .foregroundStyle(ShellTone.ink)
            .padding(.horizontal, 16)
            .frame(height: 44)
            .background(Color.white)
            .clipShape(RoundedRectangle(cornerRadius: 22))
            .overlay(RoundedRectangle(cornerRadius: 22).stroke(ShellTone.line, lineWidth: 1.5))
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
                .font(qlutchFont("NotoSansSC-SemiBold", 14))
                .foregroundStyle(done ? Color.white : ShellTone.ink)
                .frame(minWidth: label.count > 1 ? 44 : 32, minHeight: 42)
                .background(done ? ShellTone.brand : (alt ? ShellTone.keyAlt : Color.white))
                .clipShape(RoundedRectangle(cornerRadius: 6))
        }
        .buttonStyle(.plain)
    }
}

struct ShellSheet<Content: View>: View {
    var tall = false
    var onDismiss: () -> Void
    @ViewBuilder var content: () -> Content
    var body: some View {
        ZStack(alignment: .bottom) {
            Color.black.opacity(0.4).ignoresSafeArea().onTapGesture(perform: onDismiss)
            VStack(alignment: .leading, spacing: 12) {
                content()
            }
            .padding(.horizontal, 20)
            .padding(.top, 16)
            .padding(.bottom, 24)
            .frame(maxWidth: .infinity, maxHeight: tall ? .infinity : nil, alignment: .top)
            .background(Color.white)
            .clipShape(UnevenRoundedRectangle(topLeadingRadius: 32, bottomLeadingRadius: 0, bottomTrailingRadius: 0, topTrailingRadius: 32))
            .padding(.top, tall ? 60 : 0)
        }
    }
}

struct SheetTitle: View {
    let title: String
    var onClose: (() -> Void)? = nil
    var body: some View {
        HStack {
            Text(title)
                .font(qlutchFont("NotoSansSC-ExtraBold", 17))
                .foregroundStyle(ShellTone.ink)
                .frame(maxWidth: .infinity, alignment: onClose == nil ? .center : .leading)
            if let onClose {
                Button(action: onClose) {
                    Text("×").font(.system(size: 22)).foregroundStyle(ShellTone.ink).frame(width: 32, height: 32)
                }
                .buttonStyle(.plain)
            }
        }
        .frame(height: 44)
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
                        Text(label).font(qlutchFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ShellTone.ink)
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
        .background(Color.white)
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
                            Text(row.0).font(qlutchFont("NotoSansSC-ExtraBold", 16)).foregroundStyle(ShellTone.ink)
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
        .background(Color.white)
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
                Text(label).font(qlutchFont("NotoSansSC-SemiBold", 14)).foregroundStyle(ShellTone.ink)
                Text("▾").font(.system(size: 12)).foregroundStyle(ShellTone.muted)
            }
            .padding(.horizontal, 14)
            .frame(height: 36)
            .background(Color.white)
            .clipShape(Capsule())
            .overlay(Capsule().stroke(ShellTone.line, lineWidth: 1.5))
        }
        .buttonStyle(.plain)
    }
}

struct LiveChip: View {
    let label: String
    let art: String
    var action: () -> Void
    var body: some View {
        Button(action: action) {
            HStack(spacing: 6) {
                ShellAsset(name: art).frame(width: 22, height: 22)
                Text(label).font(qlutchFont("NotoSansSC-ExtraBold", 14)).foregroundStyle(ShellTone.ink)
            }
            .padding(.leading, 8)
            .padding(.trailing, 12)
            .frame(height: 40)
            .background(Color.white)
            .clipShape(Capsule())
            .overlay(Capsule().stroke(ShellTone.line, lineWidth: 1.5))
        }
        .buttonStyle(.plain)
    }
}

struct CooldownChip: View {
    var body: some View {
        ShellAsset(name: ShellArt.torch)
            .frame(width: 26, height: 26)
            .padding(.horizontal, 8)
            .frame(height: 40)
            .background(Color.white)
            .clipShape(Capsule())
            .overlay(Capsule().stroke(ShellTone.line, lineWidth: 1.5))
            .accessibilityLabel("冷却")
    }
}

struct IconButton: View {
    let mark: String
    var action: () -> Void
    var body: some View {
        Button(action: action) {
            Text(mark)
                .font(.system(size: 16))
                .foregroundStyle(ShellTone.ink)
                .frame(width: 40, height: 40)
                .background(Color.white)
                .clipShape(Circle())
                .overlay(Circle().stroke(ShellTone.line, lineWidth: 1.5))
        }
        .buttonStyle(.plain)
    }
}

struct PageFab: View {
    var action: () -> Void
    var body: some View {
        Button(action: action) {
            Text("+")
                .font(.system(size: 28))
                .foregroundStyle(.white)
                .frame(width: 56, height: 56)
                .background(ShellTone.button)
                .clipShape(Circle())
                .shadow(color: Color.black.opacity(0.18), radius: 8, y: 4)
        }
        .buttonStyle(.plain)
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

struct ChoiceRow: View {
    let title: String
    let selected: Bool
    var action: () -> Void
    var body: some View {
        Button(action: action) {
            HStack {
                Text(title)
                    .font(qlutchFont("NotoSansSC-SemiBold", 16))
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
