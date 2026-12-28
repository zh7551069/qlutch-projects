import SwiftUI

/// 十六进制色值构造（「我的」二三级页专用命名，避免与全局冲突）。
extension Color {
    init(meHex hex: UInt32, alpha: Double = 1) {
        self.init(
            .sRGB,
            red: Double((hex >> 16) & 0xFF) / 255.0,
            green: Double((hex >> 8) & 0xFF) / 255.0,
            blue: Double(hex & 0xFF) / 255.0,
            opacity: alpha
        )
    }
}

/// 「我的」二三级页（figma 我的首页 15-31 / 01 稿动态 tab）色板，与 Android MeV2Tone 同值。
enum MeV2Tone {
    static let iconCircle = Color(meHex: 0xF4F6FB)
    static let toggleOn = Color(meHex: 0x00BFA6)
    static let toggleOff = Color(meHex: 0xE4E8F5)
    static let radioIdle = Color(meHex: 0xC5CAD8)
    static let buttonDisabled = Color(meHex: 0x8B93B0)
    static let danger = Color(meHex: 0xE23B2F)
    static let warnCircle = Color(meHex: 0xFFF0EB)
    static let navy = Color(meHex: 0x0F172A)
    static let success = Color(meHex: 0x00BFA6)
    static let fieldBg = Color(meHex: 0xF4F6FB)
    static let fieldBorder = Color(meHex: 0xE4E8F5)
    static let placeholder = Color(meHex: 0x9298BC)
    static let divider = Color(meHex: 0xE4E8F5)
    static let pillLine = Color(meHex: 0xE1E8F0)
    static let mintChip = Color(meHex: 0xE4FAF5)
    static let starPurple = Color(meHex: 0x5B4BDB)
    static let badgeLavender = Color(meHex: 0xEEE0FF)
    /// 通知页（附件版）：标题近黑 #12161F、说明/副文 #3C434C、时间 #5B6185、分隔线 #EDEEF2。
    static let noticeTime = Color(meHex: 0x5B6185)
    static let noticeInk = Color(meHex: 0x12161F)
    static let noticeBody = Color(meHex: 0x3C434C)
    static let noticeDivider = Color(meHex: 0xEDEEF2)
    static let classmates = Color(meHex: 0x3B6BFF)
    static let schoolBadgeBg = Color(meHex: 0xEFE7FF)
    static let googleBlue = Color(meHex: 0x4285F4)
    static let appleBlack = Color(meHex: 0x111111)
    static let tabIdle = Color(meHex: 0x9298BC)
    static let dot = Color(meHex: 0xFF4D4F)
    static let planStart = Color(meHex: 0x3FD9F2)
    static let planEnd = Color(meHex: 0x2A7EFF)
    static let bannerStart = Color(meHex: 0x3B1FA0)
    static let bannerMid = Color(meHex: 0x6C5CE7)
    static let bannerEnd = Color(meHex: 0xA45CFF)
}

/// 「我的」页面文本缩放：字号设置（17 稿）四档 0.9 / 1 / 1.12 / 1.28，由 MeHomePage 在切换时写入。
enum MeV2TextScale {
    nonisolated(unsafe) static var factor: CGFloat = 1
}

func meFont(_ name: String, _ size: CGFloat) -> Font {
    qlutchFont(name, size * MeV2TextScale.factor)
}

/// figma 源图标绘制：MeIcons 的 path 坐标已烘焙进图标画布（spec.w × spec.h），这里按
/// 目标尺寸 / 画布尺寸缩放；stroke 宽为框内线宽，随缩放；phosphor 系 evenodd 填充。
struct MeIconMark: View {
    let icon: MeIcon
    var tint: Color = ShellTone.ink
    var w: CGFloat
    var h: CGFloat?

    init(_ icon: MeIcon, tint: Color = ShellTone.ink, w: CGFloat, h: CGFloat? = nil) {
        self.icon = icon
        self.tint = tint
        self.w = w
        self.h = h
    }

    var body: some View {
        Canvas { context, size in
            guard let spec = meIconSpecs[icon], spec.w > 0, spec.h > 0, size.width > 0, size.height > 0 else { return }
            let sx = size.width / spec.w
            let sy = size.height / spec.h
            for part in spec.parts {
                let path = phosphorOutline(part.path, sx: sx, sy: sy)
                if part.fill {
                    context.fill(path, with: .color(tint), style: FillStyle(eoFill: true))
                } else {
                    let stroke = (part.stroke ?? 1.5) * (sx + sy) / 2
                    context.stroke(
                        path,
                        with: .color(tint),
                        style: StrokeStyle(lineWidth: stroke, lineCap: .round, lineJoin: .round)
                    )
                }
            }
        }
        .frame(width: w, height: h ?? w)
        .accessibilityHidden(true)
    }
}

/// 01 稿卡片阴影：0 7px 18px 5% + 0 1px 3px 3% + 1px 发丝描边（与 Android meFeedCard 同值）。
extension View {
    func meFeedCard(radius: CGFloat = 18) -> some View {
        let shape = RoundedRectangle(cornerRadius: radius, style: .continuous)
        return self
            .background(QlutchDarkTheme.surface(Color.white))
            .clipShape(shape)
            .overlay(shape.stroke(Color(meHex: 0xE1E8F0).opacity(0.06), lineWidth: 1))
            .shadow(color: Color(meHex: 0x0F172A, alpha: 0.05), radius: 9, x: 0, y: 7)
            .shadow(color: Color(meHex: 0x0F172A, alpha: 0.03), radius: 1.5, x: 0, y: 1)
    }

    /// 白卡：r20 + 微阴影 0 1px 0 rgba(15,23,42,0.03)。
    func meCard(radius: CGFloat = 20) -> some View {
        let shape = RoundedRectangle(cornerRadius: radius, style: .continuous)
        return self
            .background(QlutchDarkTheme.surface())
            .clipShape(shape)
            .overlay(shape.stroke(QlutchDarkTheme.active ? QlutchDarkTheme.border : .clear, lineWidth: 1.5))
            .shadow(color: Color(meHex: 0x0F172A, alpha: QlutchDarkTheme.active ? 0 : 0.03), radius: 0, x: 0, y: 1)
    }
}
/// 二级页固定顶栏（设置及所有子页、编辑资料）：与通知页顶栏同一套 MeGradientTopBar——通栏布局，
/// 返回钮（公共 CircleIconButton + .Default + CircleIconMark(.Back)）贴页面左缘 16，与内容区左缩进（16）对齐
/// （旧版 PageTopBar 居中在 358 框里，返回钮左缘落在 32，比内容偏右 16）；17 bold 标题整页水平居中；
/// 背景为页面底色 ShellTone.page → 透明的竖向渐变（底部多留 10 渐隐区），叠在滚动内容之上。
struct MeNavBar: View {
    let title: String
    let onBack: () -> Void

    var body: some View {
        MeGradientTopBar(title: title, onBack: onBack, background: ShellTone.page)
    }
}

/// 通知页消息行状态（附件）：回关 / 被超越 / 请求回关 / 关注了你 / 好友消息（右侧无任何图标）。
enum MeNoticeState { case followBack, overtook, followRequest, followed, friendMessage }

/// 通知消息行数据：传入 `state` 触发对应行状态渲染；其余字段按状态取用。
struct MeNoticeItem {
    var state: MeNoticeState
    var name: String = ""
    var detail: String = ""
    var note: String = ""
    var time: String = ""
    var avatar: PublicRaster = .tiger
}

/// 通知页示例列表（按附件翻译为中文；另补「好友消息」状态）。
let meNoticeDemoItems: [MeNoticeItem] = [
    MeNoticeItem(state: .followBack, time: "2 周前"),
    MeNoticeItem(state: .overtook, name: "Chloe", detail: "你在 King George V School (KGV) 排行榜上排名第 19", time: "2 周前", avatar: .penguin),
    MeNoticeItem(state: .overtook, name: "Sunyoung", detail: "你在 King George V School (KGV) 排行榜上排名第 16", time: "2 周前", avatar: .hippo),
    MeNoticeItem(state: .overtook, name: "cookin", detail: "你在 King George V School (KGV) 排行榜上排名第 15", time: "2 周前", avatar: .monkey),
    MeNoticeItem(state: .followRequest, name: "xu jiao", time: "4 周前", avatar: .tiger),
    MeNoticeItem(state: .followed, name: "xu jiao", time: "4 周前", avatar: .tiger),
    MeNoticeItem(state: .friendMessage, name: "阿哲", note: "你复习到第 3 节了吗？", time: "1 天前", avatar: .panda),
]

/// 通知页固定顶栏（参考附件）：白底渐变（Color.white → 透明）。
struct MeNoticeTopBar: View {
    let title: String
    let onBack: () -> Void

    var body: some View {
        MeGradientTopBar(title: title, onBack: onBack, background: QlutchDarkTheme.surface(Color.white))
    }
}

/// 二级页固定渐变顶栏（通知页 / 设置及所有子页 / 编辑资料共用）：通栏布局（56 高、horizontal 16），
/// 左 40 圆返回钮 = 公共 CircleIconButton（.Default）+ CircleIconMark(.Back)，贴页面左缘 16（与内容区左缩进一致，
/// 旧版居中在 358 框里落在 32）；17 bold 标题在整页水平居中（右侧 40 占位配平）；背景为 background → 透明的竖向渐变
/// （底部多留 10 渐隐区），叠在滚动内容之上，内容从下方滚过并渐隐。
struct MeGradientTopBar: View {
    let title: String
    let onBack: () -> Void
    let background: Color

    var body: some View {
        HStack(spacing: 8) {
            CircleIconButton(style: .Default, scale: 1, showEdge: false, action: onBack) { HeaderBackChevron() }
            Text(title)
                .font(qlutchFont("NotoSansSC-SemiBold", 17))
                .foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink))
                .lineLimit(1)
                .frame(maxWidth: .infinity)
            Color.clear.frame(width: 40, height: 40)
        }
        .padding(.horizontal, 16)
        .frame(height: 56)
        .frame(maxWidth: .infinity)
        .padding(.bottom, 10)
        .background(
            LinearGradient(colors: [background, background.opacity(0)], startPoint: .top, endPoint: .bottom)
        )
    }
}

/// 通知页内部「通知消息行」组件（参考附件）：传入 `item.state` 触发对应行状态渲染：
/// - followBack    回关：铃铛圆标 + “有人 关注了你！”/“回关对方”/时间 + 右「回关」深色胶囊按钮
/// - overtook      被超越：头像 + “⚔️ 名字 超越了你” + 名次说明（可折行）+ 时间，无右侧按钮
/// - followRequest 请求回关：头像 + “名字 想请你回关”/“回关对方”/时间 + 右招手圆钮
/// - followed      关注了你：头像 + “名字 关注了你！”/时间 + 右招手 + 发消息圆钮（发送消息图标 send-message）
/// - friendMessage 好友消息：头像 + “名字 发来一条消息”/预览/时间，右侧无任何图标
struct MeNoticeRow: View {
    let item: MeNoticeItem
    var onFollowBack: () -> Void = {}
    var onWave: () -> Void = {}
    var onChat: () -> Void = {}
    var showDivider: Bool = true

    private var regular: Font { meFont("NotoSansSC-Regular", 16) }
    private var bold: Font { meFont("NotoSansSC-SemiBold", 16) }
    private var noteFont: Font { meFont("NotoSansSC-Regular", 15) }
    private var timeFont: Font { meFont("NotoSansSC-Regular", 14) }

    var body: some View {
        VStack(spacing: 0) {
            HStack(alignment: .top, spacing: 13) {
                avatar
                VStack(alignment: .leading, spacing: 0) {
                    texts
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                if accessoryWidth > 0 {
                    Color.clear.frame(width: accessoryWidth, height: 0)
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 20)
            .overlay(alignment: .trailing) { accessory.padding(.trailing, 16) }
            if showDivider {
                Rectangle().fill(MeV2Tone.noticeDivider).frame(height: 1).padding(.horizontal, 16)
            }
        }
        .background(QlutchDarkTheme.surface(Color.white))
    }

    @ViewBuilder private var avatar: some View {
        if item.state == .followBack {
            ZStack {
                Circle().fill(QlutchDarkTheme.surface(Color(meHex: 0xF1F4F9)))
                PublicIconMark(icon: .Bell, tint: QlutchDarkTheme.ink(MeV2Tone.noticeInk))
                    .frame(width: 20, height: 20)
            }
            .frame(width: 36, height: 36)
        } else {
            PublicRasterImage(asset: item.avatar)
                .frame(width: 36, height: 36)
                .clipShape(Circle())
        }
    }

    @ViewBuilder private var texts: some View {
        switch item.state {
        case .followBack:
            HStack(spacing: 0) {
                Text("有人").font(bold).foregroundStyle(QlutchDarkTheme.ink(MeV2Tone.noticeInk))
                Text(" 关注了你！").font(regular).foregroundStyle(QlutchDarkTheme.ink(MeV2Tone.noticeInk))
            }
            Text("回关对方").font(noteFont).foregroundStyle(QlutchDarkTheme.muted(MeV2Tone.noticeBody))
            Text(item.time).font(timeFont).foregroundStyle(QlutchDarkTheme.muted(MeV2Tone.noticeTime))
        case .overtook:
            HStack(spacing: 0) {
                Text("⚔️ ").font(regular).foregroundStyle(QlutchDarkTheme.ink(MeV2Tone.noticeInk))
                Text(item.name).font(bold).foregroundStyle(QlutchDarkTheme.ink(MeV2Tone.noticeInk))
                Text(" 超越了你").font(regular).foregroundStyle(QlutchDarkTheme.ink(MeV2Tone.noticeInk))
            }
            Text(item.detail).font(noteFont).foregroundStyle(QlutchDarkTheme.muted(MeV2Tone.noticeBody))
                .fixedSize(horizontal: false, vertical: true)
            Text(item.time).font(timeFont).foregroundStyle(QlutchDarkTheme.muted(MeV2Tone.noticeTime))
        case .followRequest:
            HStack(spacing: 0) {
                Text(item.name).font(bold).foregroundStyle(QlutchDarkTheme.ink(MeV2Tone.noticeInk))
                Text(" 想请你回关").font(regular).foregroundStyle(QlutchDarkTheme.ink(MeV2Tone.noticeInk))
            }
            Text("回关对方").font(noteFont).foregroundStyle(QlutchDarkTheme.muted(MeV2Tone.noticeBody))
            Text(item.time).font(timeFont).foregroundStyle(QlutchDarkTheme.muted(MeV2Tone.noticeTime))
        case .followed:
            HStack(spacing: 0) {
                Text(item.name).font(bold).foregroundStyle(QlutchDarkTheme.ink(MeV2Tone.noticeInk))
                Text(" 关注了你！").font(regular).foregroundStyle(QlutchDarkTheme.ink(MeV2Tone.noticeInk))
            }
            Text(item.time).font(timeFont).foregroundStyle(QlutchDarkTheme.muted(MeV2Tone.noticeTime))
        case .friendMessage:
            HStack(spacing: 0) {
                Text(item.name).font(bold).foregroundStyle(QlutchDarkTheme.ink(MeV2Tone.noticeInk))
                Text(" 发来一条消息").font(regular).foregroundStyle(QlutchDarkTheme.ink(MeV2Tone.noticeInk))
            }
            if !item.note.isEmpty {
                Text(item.note).font(noteFont).foregroundStyle(QlutchDarkTheme.muted(MeV2Tone.noticeBody))
            }
            Text(item.time).font(timeFont).foregroundStyle(QlutchDarkTheme.muted(MeV2Tone.noticeTime))
        }
    }

    private var accessoryWidth: CGFloat {
        switch item.state {
        case .followBack: return 10 + 127.5
        case .followRequest: return 10 + 40.2
        case .followed: return 10 + 40.2 + 8.35 + 40.2
        default: return 0
        }
    }

    @ViewBuilder private var accessory: some View {
        switch item.state {
        case .followBack:
            Button(action: onFollowBack) {
                Text("回关")
                    .font(meFont("NotoSansSC-SemiBold", 15))
                    .foregroundStyle(QlutchDarkTheme.active ? QlutchDarkTheme.ink : Color.white)
                    .frame(width: 127.5, height: 40.2)
                    .background(QlutchDarkTheme.active ? QlutchDarkTheme.page : MeV2Tone.navy)
                    .clipShape(Capsule())
                    .overlay(Capsule().stroke(QlutchDarkTheme.active ? QlutchDarkTheme.primaryStroke : Color.clear, lineWidth: QlutchDarkTheme.active ? 2 : 0))
            }
            .buttonStyle(.plain)
        case .followRequest:
            noticeIconButton(.waveHand, glyphW: 24, glyphH: 24, label: "打招呼", action: onWave)
        case .followed:
            HStack(spacing: 8.35) {
                noticeIconButton(.waveHand, glyphW: 24, glyphH: 24, label: "打招呼", action: onWave)
                noticeIconButton(.sendMessage, glyphW: 26, glyphH: 24, label: "发消息", action: onChat)
            }
        default:
            EmptyView()
        }
    }

    /// 通知行右侧圆形图标按钮（Ø40.2 白底 + 1.5 描边，图标居中）：招手手势（24×24 盒）/ 发消息（附件 23-send-message，
    /// 裁边后 1623×1500，按 26×24 盒 Fit 摆放）——两者都是裁边资产且可见高度同为 24，视觉高度一致。
    private func noticeIconButton(_ asset: PublicRaster, glyphW: CGFloat, glyphH: CGFloat, label: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            PublicRasterImage(asset: asset)
                .frame(width: glyphW, height: glyphH)
                .frame(width: 40.2, height: 40.2)
                .background(QlutchDarkTheme.surface(Color.white))
                .clipShape(Circle())
                .overlay(Circle().stroke(QlutchDarkTheme.border(MeV2Tone.fieldBorder), lineWidth: 1.5))
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
    }
}

/// 小节标题（14 bold，左缩进 20）。
struct MeSectionLabel: View {
    let label: String

    var body: some View {
        Text(label)
            .font(meFont("NotoSansSC-SemiBold", 14))
            .foregroundStyle(ShellTone.ink)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.horizontal, 16)
            .padding(.vertical, 4)
    }
}

enum MeTrailing {
    case chevron, value, toggle, none
}

struct MeRowData {
    var icon: MeIcon? = nil
    let title: String
    var subtitle: String? = nil
    var value: String? = nil
    var trailing: MeTrailing = .chevron
    var checked: Bool = false
    var iconCircleBg: Color = MeV2Tone.iconCircle
    var onClick: (() -> Void)? = nil
    var onToggle: ((Bool) -> Void)? = nil
}

/// 设置行：36 图标圆 + 16 bold 标题（+12 灰副标/值）+ 右侧 chevron/值/开关，65 行高。
struct MeSettingRow: View {
    let row: MeRowData
    var showDivider: Bool = true
    var height: CGFloat = 77.5

    var body: some View {
        VStack(spacing: 0) {
            HStack(spacing: 0) {
                if let icon = row.icon {
                    ZStack {
                        RoundedRectangle(cornerRadius: 18, style: .continuous).fill(row.iconCircleBg)
                        MeIconMark(icon, tint: ShellTone.ink, w: 18)
                    }
                    .frame(width: 36, height: 36)
                    Spacer().frame(width: 14)
                }
                VStack(alignment: .leading, spacing: 0) {
                    Text(row.title)
                        .font(meFont("NotoSansSC-SemiBold", 16))
                        .foregroundStyle(ShellTone.ink)
                        .lineLimit(1)
                    if let sub = row.subtitle, !sub.isEmpty {
                        Text(sub)
                            .font(meFont("NotoSansSC-Regular", 12))
                            .foregroundStyle(ShellTone.muted)
                            .lineLimit(1)
                    }
                }
                Spacer(minLength: 8)
                switch row.trailing {
                case .chevron:
                    MeIconMark(.chevron, tint: ShellTone.ink, w: 16, h: 16)
                case .value:
                    if let value = row.value, !value.isEmpty {
                        Text(value)
                            .font(meFont("NotoSansSC-Regular", 12))
                            .foregroundStyle(ShellTone.muted)
                            .lineLimit(1)
                    }
                case .toggle:
                    MeToggle(on: row.checked) { row.onToggle?($0) }
                case .none:
                    EmptyView()
                }
            }
            .padding(.horizontal, 16)
            .frame(height: height)
            .contentShape(Rectangle())
            .onTapGesture { row.onClick?() }
            if showDivider {
                // 原始 APP：分隔线通栏（figma 稿两侧各内缩 16pt）。
                Rectangle()
                    .fill(MeV2Tone.divider)
                    .frame(height: 1)
            }
        }
    }
}

/// 开关 50×32：开=teal，关=灰，白色滑块带投影（原始 APP 实测 50×32）。
struct MeToggle: View {
    let on: Bool
    let onChange: (Bool) -> Void

    var body: some View {
        ZStack(alignment: on ? .trailing : .leading) {
            Capsule().fill(on ? MeV2Tone.toggleOn : MeV2Tone.toggleOff)
            Circle()
                .fill(Color.white)
                .frame(width: 28, height: 28)
                .shadow(color: Color(meHex: 0x0F172A, alpha: 0.16), radius: 1, x: 0, y: 1)
                .padding(.horizontal, 2)
        }
        .frame(width: 50, height: 32)
        .contentShape(Rectangle())
        .onTapGesture { onChange(!on) }
        .accessibilityAddTraits(.isButton)
        .accessibilityValue(on ? "已开启" : "已关闭")
    }
}

/// 单选圆 22：选中=白底 inset 6px 深色环，未选=白底 1.5px 浅环。
struct MeRadio: View {
    let selected: Bool

    var body: some View {
        Canvas { context, size in
            let s = size.width / 22
            let all = CGRect(x: 0, y: 0, width: size.width, height: size.height)
            context.fill(Path(ellipseIn: all), with: .color(QlutchDarkTheme.surface(Color.white)))
            let center = CGPoint(x: size.width / 2, y: size.height / 2)
            if selected {
                let r = (22.0 / 2 - 3) * s
                let rect = CGRect(x: center.x - r, y: center.y - r, width: r * 2, height: r * 2)
                context.stroke(Path(ellipseIn: rect), with: .color(ShellTone.ink), style: StrokeStyle(lineWidth: 6 * s / 2 + 3 * s))
            } else {
                let r = (22.0 / 2 - 0.75) * s
                let rect = CGRect(x: center.x - r, y: center.y - r, width: r * 2, height: r * 2)
                context.stroke(Path(ellipseIn: rect), with: .color(MeV2Tone.radioIdle), style: StrokeStyle(lineWidth: 1.5 * s))
            }
        }
        .frame(width: 22, height: 22)
        .accessibilityLabel(selected ? "已选中" : "未选中")
    }
}
/// 主按钮：直接复用公共 ActionButton（Primary：52 高 r26 深墨、0 8 20 0.16 投影、16 bold 白字，禁用走公共 disabledFill）。
/// width 按稿件传：弹层内 350、联系我们页 358。
struct MePrimaryButton: View {
    let label: String
    var enabled: Bool = true
    var width: CGFloat = 350
    let action: () -> Void

    init(_ label: String, enabled: Bool = true, width: CGFloat = 350, action: @escaping () -> Void) {
        self.label = label
        self.enabled = enabled
        self.width = width
        self.action = action
    }

    var body: some View {
        ActionButton(type: .Primary, label: label, enabled: enabled, scale: 1, widthPx: width, action: action)
    }
}
/// 次级描边按钮：直接复用公共 ActionButton（Secondary：48 高 r24 白底 + 1.5 描边、16 bold 墨色字）。
/// 原自建版把「移除教育信息」画成红字——07 稿实为墨色字 rgb(32,36,74)，一并修正。
struct MeGhostButton: View {
    let label: String
    var width: CGFloat = 350
    let action: () -> Void

    init(_ label: String, width: CGFloat = 350, action: @escaping () -> Void) {
        self.label = label
        self.width = width
        self.action = action
    }

    var body: some View {
        ActionButton(type: .Secondary, label: label, scale: 1, widthPx: width, heightPx: 48, action: action)
    }
}

/// 输入行 48 r16：gray=灰底无边框，否则白底 1.5px 描边；尾部 18 灰圆 × 清除。
/// readOnly=纯展示（值用灰紫弱化）；height/singleLine 支撑留言多行 140 等变体。
struct MeField: View {
    @Binding var text: String
    let placeholder: String
    var gray: Bool = true
    var height: CGFloat = 48
    var singleLine: Bool = true
    var readOnly: Bool = false

    init(_ text: Binding<String>, _ placeholder: String, gray: Bool = true, height: CGFloat = 48, singleLine: Bool = true, readOnly: Bool = false) {
        self._text = text
        self.placeholder = placeholder
        self.gray = gray
        self.height = height
        self.singleLine = singleLine
        self.readOnly = readOnly
    }

    var body: some View {
        HStack(spacing: 0) {
            if readOnly {
                Text(text.isEmpty ? placeholder : text)
                    .font(meFont("NotoSansSC-Regular", 16))
                    .foregroundStyle(text.isEmpty ? ((!gray && QlutchDarkTheme.active) ? QlutchDarkTheme.muted : MeV2Tone.placeholder) : ShellTone.muted)
                    .lineLimit(singleLine ? 1 : 8)
                    .frame(maxWidth: .infinity, alignment: .leading)
            } else {
                ZStack(alignment: .leading) {
                    if text.isEmpty {
                        Text(placeholder)
                            .font(meFont("NotoSansSC-Regular", 16))
                            .foregroundStyle((!gray && QlutchDarkTheme.active) ? QlutchDarkTheme.muted : MeV2Tone.placeholder)
                            .lineLimit(1)
                    }
                    TextField("", text: $text, axis: singleLine ? .horizontal : .vertical)
                        .font(meFont("NotoSansSC-Regular", 16))
                        .foregroundStyle(ShellTone.ink)
                        .lineLimit(singleLine ? 1 : 8)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                }
            }
            if !text.isEmpty && !readOnly {
                Button {
                    text = ""
                } label: {
                    ZStack {
                        Circle().fill(Color(meHex: 0xC5CAD8)).frame(width: 18, height: 18)
                        MeXGlyph().frame(width: 8, height: 8)
                    }
                }
                .buttonStyle(.plain)
                .accessibilityLabel("清除")
            }
        }
        .padding(.horizontal, 16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .frame(height: height)
        .background(gray ? MeV2Tone.fieldBg : QlutchDarkTheme.surface(Color.white))
        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(gray ? Color.clear : QlutchDarkTheme.border(MeV2Tone.fieldBorder), lineWidth: 1.5)
        )
    }
}
/// 搜索胶囊：复用公共 SearchCapsule（44 高胶囊、放大镜 17、占位 14 浅灰紫、1px 浅描边；宽度按弹层内容宽 350）。
struct MeSearchField: View {
    @Binding var text: String
    let placeholder: String
    var height: SearchCapsuleHeight = .Size44

    var submitState = false
    var onSubmit: (() -> Void)? = nil

    init(_ text: Binding<String>, _ placeholder: String, height: SearchCapsuleHeight = .Size44, submitState: Bool = false, onSubmit: (() -> Void)? = nil) {
        self._text = text
        self.placeholder = placeholder
        self.height = height
        self.submitState = submitState
        self.onSubmit = onSubmit
    }

    var body: some View {
        SearchCapsule(
            text: text,
            placeholder: placeholder,
            onChange: { text = $0 },
            onClear: { text = "" },
            showClear: !text.isEmpty,
            scale: 1,
            widthPx: 350,
            height: height,
            submitState: submitState,
            onSubmit: onSubmit
        )
    }
}
/// 进度环（知识包卡 28 / 萌宠蛋 88）：复用公共空心环 ProgressRing（teal 弧 + 浅轨，12 点起顺时针）。
struct MeProgressRing: View {
    let progress: CGFloat
    var side: CGFloat = 28
    var stroke: CGFloat = 3

    init(progress: CGFloat, side: CGFloat = 28, stroke: CGFloat = 3) {
        self.progress = progress
        self.side = side
        self.stroke = stroke
    }

    var body: some View {
        ProgressRing(
            fraction: Double(min(max(progress, 0), 1)),
            diameter: side,
            strokeWidth: stroke,
            trackColor: MeV2Tone.divider,
            progressColor: MeV2Tone.success
        )
    }
}

/// 深色圆勾徽标 18（方案卡 ✓ 行）。
struct MeCheckBadge: View {
    var side: CGFloat = 18

    var body: some View {
        ZStack {
            Circle().fill(MeV2Tone.navy)
            MeIconMark(.checkBadge, tint: .white, w: side * 12 / 18)
        }
        .frame(width: side, height: side)
    }
}

/// 时钟简画 12（联赛横幅 chip 内；不在 MeIcon 枚举，Canvas 简画）。
struct MeClock: View {
    var tint: Color = .white
    var side: CGFloat = 12

    var body: some View {
        Canvas { context, size in
            let stroke = 1.4
            let rect = CGRect(x: stroke / 2, y: stroke / 2, width: size.width - stroke, height: size.height - stroke)
            context.stroke(Path(ellipseIn: rect), with: .color(tint), style: StrokeStyle(lineWidth: stroke, lineCap: .round))
            var hands = Path()
            hands.move(to: CGPoint(x: size.width / 2, y: size.height / 2))
            hands.addLine(to: CGPoint(x: size.width / 2, y: size.height * 0.26))
            hands.move(to: CGPoint(x: size.width / 2, y: size.height / 2))
            hands.addLine(to: CGPoint(x: size.width * 0.68, y: size.height * 0.62))
            context.stroke(hands, with: .color(tint), style: StrokeStyle(lineWidth: stroke, lineCap: .round))
        }
        .frame(width: side, height: side)
    }
}

/// 竖排三点（知识包卡 ⋮ 等，Canvas 简画）。
struct MeDots: View {
    var tint: Color = ShellTone.ink
    var side: CGFloat = 22

    var body: some View {
        Canvas { context, size in
            let unit = min(size.width, size.height)
            let radius = unit * 0.09
            let gap = unit * 0.26
            for step in [-1.0, 0.0, 1.0] {
                let center = CGPoint(x: size.width / 2, y: size.height / 2 + CGFloat(step) * gap)
                let rect = CGRect(x: center.x - radius, y: center.y - radius, width: radius * 2, height: radius * 2)
                context.fill(Path(ellipseIn: rect), with: .color(tint))
            }
        }
        .frame(width: side, height: side)
    }
}

/// 相机简画（编辑头像角标）。
struct MeCamera: View {
    var tint: Color = ShellTone.ink
    var side: CGFloat = 18

    var body: some View {
        Canvas { context, size in
            let w = size.width
            let h = size.height
            let stroke = 1.6
            let bodyTop = h * 0.30
            let bodyHeight = h * 0.60
            let body = CGRect(x: w * 0.12, y: bodyTop, width: w * 0.76, height: bodyHeight)
            context.stroke(Path(roundedRect: body, cornerRadius: w * 0.12), with: .color(tint), style: StrokeStyle(lineWidth: stroke))
            let bump = CGRect(x: w * 0.34, y: h * 0.14, width: w * 0.32, height: h * 0.18)
            context.stroke(Path(roundedRect: bump, cornerRadius: w * 0.06), with: .color(tint), style: StrokeStyle(lineWidth: stroke))
            let lensR = w * 0.16
            let lens = CGRect(x: w / 2 - lensR, y: bodyTop + bodyHeight / 2 - lensR, width: lensR * 2, height: lensR * 2)
            context.stroke(Path(ellipseIn: lens), with: .color(tint), style: StrokeStyle(lineWidth: stroke))
        }
        .frame(width: side, height: side)
    }
}

/// 白色 × 简画（输入框清除钮内）。
struct MeXGlyph: View {
    var tint: Color = .white

    var body: some View {
        Canvas { context, size in
            var path = Path()
            path.move(to: CGPoint(x: 0, y: 0))
            path.addLine(to: CGPoint(x: size.width, y: size.height))
            path.move(to: CGPoint(x: size.width, y: 0))
            path.addLine(to: CGPoint(x: 0, y: size.height))
            context.stroke(path, with: .color(tint), style: StrokeStyle(lineWidth: 1.5, lineCap: .round))
        }
    }
}

/// 查找好友按钮内 18pt 加好友图标（镜像 Android res/drawable/me_icon_add_friend.xml 矢量）。
struct MeAddFriendGlyph: View {
    var tint: Color = .white

    var body: some View {
        Canvas { context, size in
            let unit = min(size.width, size.height) / 18
            let style = StrokeStyle(lineWidth: 1.5, lineCap: .round, lineJoin: .round)
            // 头：圆心 (3.15+1.0, 3.15+1.0) r 2.4 —— 对应 Android group scale 0.9 + translate(3.97, 2.85)
            func p(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: x * unit, y: y * unit) }
            let head = Path(ellipseIn: CGRect(x: (3.97 + 0.9 * 0.75) * unit, y: (2.85 + 0.9 * 0.75) * unit, width: 0.9 * 4.8 * unit, height: 0.9 * 4.8 * unit))
            context.stroke(head, with: .color(tint), style: style)
            // 肩：M0.75 4.95V4.125C0.75 2.1 2.475 0.75 4.725 0.75C5.775 0.75 6.675 1.05 7.35 1.5（group 0.9/0.95 + translate(2.4, 9.3)）
            func q(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: (2.4 + 0.9 * x) * unit, y: (9.3 + 0.95 * y) * unit) }
            var shoulder = Path()
            shoulder.move(to: q(0.75, 4.95))
            shoulder.addLine(to: q(0.75, 4.125))
            shoulder.addCurve(to: q(4.725, 0.75), control1: q(0.75, 2.1), control2: q(2.475, 0.75))
            shoulder.addCurve(to: q(7.35, 1.5), control1: q(5.775, 0.75), control2: q(6.675, 1.05))
            context.stroke(shoulder, with: .color(tint), style: style)
            // 加号竖：M0.75 0.75V5.25（scale 0.75×1 + translate(12, 7.5)）
            var bar = Path()
            bar.move(to: CGPoint(x: (12 + 0.75 * 0.75) * unit, y: (7.5 + 0.75) * unit))
            bar.addLine(to: CGPoint(x: (12 + 0.75 * 0.75) * unit, y: (7.5 + 5.25) * unit))
            // 加号横：M0.75 0.75H5.25（scale 1×0.75 + translate(9.75, 9.75)）
            bar.move(to: CGPoint(x: (9.75 + 0.75) * unit, y: (9.75 + 0.75 * 0.75) * unit))
            bar.addLine(to: CGPoint(x: (9.75 + 5.25) * unit, y: (9.75 + 0.75 * 0.75) * unit))
            context.stroke(bar, with: .color(tint), style: style)
        }
        .frame(width: 18, height: 18)
    }
}

/// 「我的」弹层统一骨架（08-30 稿）：直接复用公共组件 PublicSheet——遮罩 40%、底部面板 r32、
/// 标题 17 bold 居中、右上 40×40 白底 1.5px 描边圆关闭钮（圆内是公共的 CircleIconMark(.Close) 线性 ×）。
/// 之前私搭的 MeSheetChrome 用了 18px 的 CloseSmall（粗 ×、圆角 24），与稿件和公共壳都不一致。
/// height 为设计稿面板高（238/317/450/792…），作为 minHeight 传给公共壳，矮屏由公共壳自动夹紧。
/// 半弹框公共壳（设置 / 我的模块全部弹层）：走公共 PublicSheet——
/// 标题 17 bold 居中、右上 40×40 白底描边圆关闭钮（公共 CircleIconMark(.Close)）。
/// **高度由内容自适应**：不传固定 minHeight/heightCap（内容多高面板就多高，超出屏幕上限时公共壳内部滚动），
/// 避免把稿件固定高度写死导致按钮被裁/被底部遮挡。
struct MeSheetChrome<Content: View>: View {
    let title: String
    let onDismiss: () -> Void
    let content: Content

    init(_ title: String, onDismiss: @escaping () -> Void, @ViewBuilder content: () -> Content) {
        self.title = title
        self.onDismiss = onDismiss
        self.content = content()
    }

    var body: some View {
        PublicSheet(
            onDismiss: onDismiss,
            onClose: onDismiss,
            title: AnyView(
                Text(title)
                    .font(meFont("NotoSansSC-SemiBold", 17))
                    .foregroundStyle(ShellTone.ink)
                    .frame(maxWidth: .infinity, alignment: .center)
            ),
            content: { content }
        )
    }
}
