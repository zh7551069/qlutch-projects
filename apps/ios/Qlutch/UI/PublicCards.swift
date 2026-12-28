import SwiftUI
import UIKit

enum PackLayout { case HorizontalCard, ListRow, ChatPreview, ListRowRing }
enum PackOwner { case Mine, Others }

/// 05 list-row slot. The caller converts this once through `scale`.
private let packRingDesign: CGFloat = 26
/// ListRow+Mine 进度环绘制盒：faceted 环只占盒 ~0.859 → 31 盒渲染外径 ≈26.6pt（附件实测）。
private let packRingArt: CGFloat = 31
/// ListRow+Mine ⋮：3 点 Ø3.8 / 点距 5.9（附件实测；原 Phosphor 细点 Ø2.4 / 间距 6.9）。
private let packDotsBox: CGFloat = 28
private let packDotsDot: CGFloat = 3.8
private let packDotsPitch: CGFloat = 5.9
/// ListRowRing frame. Matches continue-learn NextPointCard left ring (64).
private let packRingLarge: CGFloat = 64

private func packCardHeight(_ layout: PackLayout) -> CGFloat {
    switch layout {
    case .HorizontalCard: return 96
    case .ListRow: return 78
    case .ListRowRing: return 92
    case .ChatPreview: return 64
    }
}

struct RankEntryCard<Emblem: View>: View {
    let schoolName: String
    let subtitle: String
    let countText: String
    let unitText: String
    var scale: CGFloat = 1
    let onClick: () -> Void
    @ViewBuilder var emblem: () -> Emblem

    var body: some View {
        Button(action: onClick) {
            HStack(spacing: 12 * scale) {
                emblem().frame(width: 48 * scale, height: 48 * scale)
                VStack(alignment: .leading, spacing: 1 * scale) {
                    Text(schoolName).font(qlutchFont("NotoSansSC-SemiBold", 16 * scale)).foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink)).lineLimit(1)
                    Text(subtitle).font(qlutchFont("NotoSansSC-Regular", 13 * scale)).foregroundStyle(QlutchDarkTheme.muted(PublicTone.muted)).lineLimit(1)
                }
                Spacer(minLength: 8)
                VStack(alignment: .trailing, spacing: 1 * scale) {
                    Text(countText).font(qlutchFont("NotoSansSC-SemiBold", 20 * scale)).foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink))
                    Text(unitText).font(qlutchFont("NotoSansSC-Regular", 11 * scale)).foregroundStyle(QlutchDarkTheme.muted(PublicTone.muted))
                }
            }
            .padding(.horizontal, 16 * scale)
            .frame(width: 358 * scale, height: 84 * scale)
            .background(QlutchDarkTheme.surface(PublicTone.white), in: RoundedRectangle(cornerRadius: 22 * scale))
            .shadow(color: Color(red: 20 / 255, green: 28 / 255, blue: 48 / 255).opacity(0.08), radius: 8 * scale, y: 4 * scale)
        }
        .buttonStyle(.plain)
    }
}

struct PublicKnowledgePack<Avatar: View>: View {
    let layout: PackLayout
    let owner: PackOwner
    let title: String
    let meta: String
    let accent: Color
    var authorName: String? = nil
    var scale: CGFloat = 1
    var progressPercent: Int? = nil
    /// 圆角覆盖：nil 时 ChatPreview 20 / 其余 24；首页「我的知识包」卡传 16。
    var cornerRadius: CGFloat? = nil
    let onOpen: () -> Void
    /// ⋮ 菜单（公共 PublicPackActionMenu 弹框）选中某一项时回调；弹框在卡片组件内部，三处场景一致。
    var onMenuAction: (PackMenuAction) -> Void = { _ in }
    var onClose: () -> Void = {}
    @ViewBuilder var authorAvatar: () -> Avatar
    @State private var menuOpen = false

    var body: some View {
        let width: CGFloat = layout == .HorizontalCard ? 280 : 358
        let height: CGFloat = packCardHeight(layout)
        let radius: CGFloat = cornerRadius ?? (layout == .ChatPreview ? 20 : 24)
        let titleSize: CGFloat = layout == .ChatPreview ? 15 : 17
        let titleLine: CGFloat = layout == .ChatPreview ? 19 : 23
        let metaSize: CGFloat = layout == .ChatPreview ? 13 : 14
        let metaLine: CGFloat = layout == .ChatPreview ? 17 : 19
        let shape = RoundedRectangle(cornerRadius: radius * scale)
        Button(action: onOpen) {
            HStack(spacing: 0) {
                accent.frame(width: 16 * scale, height: height * scale)
                VStack(alignment: .leading, spacing: 0) {
                    Text(title)
                        .font(qlutchFont("NotoSansSC-SemiBold", titleSize * scale))
                        .foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink))
                        .lineLimit(1)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .frame(height: titleLine * scale)
                    Text(meta)
                        .font(qlutchFont("NotoSansSC-Regular", metaSize * scale))
                        .foregroundStyle(QlutchDarkTheme.muted(PublicTone.muted))
                        .lineLimit(1)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .frame(height: metaLine * scale)
                        .padding(.top, 2 * scale)
                    if showAuthor, let authorName {
                        HStack(spacing: 6 * scale) {
                            if Avatar.self != EmptyView.self {
                                authorAvatar()
                                    .frame(width: avatarSide * scale, height: avatarSide * scale)
                                    .clipShape(Circle())
                            }
                            Text(authorName)
                                .font(qlutchFont("NotoSansSC-Regular", 12 * scale))
                                .foregroundStyle(QlutchDarkTheme.muted(PublicTone.muted))
                                .lineLimit(1)
                                .frame(height: 16 * scale, alignment: .leading)
                        }
                        .padding(.top, authorGap * scale)
                    }
                }
                .padding(.leading, 16 * scale)
                .padding(.trailing, 16 * scale)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
                if trailingSlot > 0 {
                    Color.clear.frame(width: (trailingSlot + trailingPad) * scale)
                }
            }
            .frame(width: width * scale, height: height * scale)
            .background(QlutchDarkTheme.surface(PublicTone.white), in: shape)
            .clipShape(shape)
            .overlay(shape.strokeBorder(QlutchDarkTheme.border(PublicTone.line), lineWidth: 1 * scale))
        }
        .buttonStyle(.plain)
        .overlay(alignment: .trailing) { trailing }
        .shadow(color: Color(red: 20 / 255, green: 28 / 255, blue: 48 / 255).opacity(0.06), radius: 15 * scale / 2, x: 0, y: 4 * scale)
        // 公共 ⋮ 弹框（附件 37f57737）：锚在卡片右上 ⋮ 附近；用系统 popover 呈现（不被列表滚动裁剪、点外部自动关闭），
        // 清掉系统底板与箭头，只留白卡弹框本体。
        .popover(
            isPresented: $menuOpen,
            attachmentAnchor: .point(UnitPoint(x: 0.94, y: 0.3)),
            arrowEdge: .top
        ) {
            PublicPackActionMenu(scale: scale) { action in
                menuOpen = false
                onMenuAction(action)
            }
            .presentationCompactAdaptation(.popover)
            .presentationBackground(.clear)
        }
    }

    private var trailingSlot: CGFloat {
        if layout == .ListRowRing { return packRingLarge }
        if layout == .ListRow && owner == .Mine { return packRingArt }
        if layout == .ChatPreview { return 16 }
        return 0
    }

    /// 右侧留白：ListRow+Mine 贴右 6.5（列宽 31 → 列中心距卡右 ~22），其余 16。
    private var trailingPad: CGFloat {
        if layout == .ListRow && owner == .Mine { return 6.5 }
        return 16
    }

    private var showAuthor: Bool {
        owner == .Others && layout != .ChatPreview && !(authorName ?? "").isEmpty
    }

    private var avatarSide: CGFloat { layout == .HorizontalCard ? 22 : 18 }

    private var authorGap: CGFloat { layout == .HorizontalCard ? 8 : 4 }

    @ViewBuilder private var trailing: some View {
        if layout == .ListRowRing {
            FacetedProgressRing(size: packRingLarge * scale, progress: progressPercent ?? 0)
                .padding(.trailing, 16 * scale)
                .allowsHitTesting(false)
        } else if layout == .ListRow && owner == .Mine {
            // 参考附件：⋮（3 点 Ø3.8/距 5.9）在上、faceted 环（盒 31 → 渲染外径≈26.6）在下，
            // 整列中心距卡右 ~22pt（列宽 31 + 贴右 6.5）。
            VStack(spacing: 2.2 * scale) {
                Button(action: { menuOpen = true }) {
                    PackMoreDots(tint: QlutchDarkTheme.muted(PublicTone.muted), dot: packDotsDot * scale, pitch: packDotsPitch * scale)
                        .frame(width: packRingArt * scale, height: packDotsBox * scale)
                }
                .buttonStyle(.plain)
                FacetedProgressRing(size: packRingArt * scale, progress: progressPercent ?? 0)
            }
            .padding(.trailing, trailingPad * scale)
        } else if layout == .ChatPreview {
            Button(action: onClose) {
                PublicIconMark(icon: .Close, tint: QlutchDarkTheme.ink(PublicTone.ink))
                    .frame(width: 16 * scale, height: 16 * scale)
            }
            .buttonStyle(.plain)
            .padding(.trailing, 16 * scale)
        }
    }
}

extension PublicKnowledgePack where Avatar == EmptyView {
    init(
        layout: PackLayout,
        owner: PackOwner,
        title: String,
        meta: String,
        accent: Color,
        authorName: String? = nil,
        scale: CGFloat = 1,
        progressPercent: Int? = nil,
        cornerRadius: CGFloat? = nil,
        onOpen: @escaping () -> Void,
        onMenuAction: @escaping (PackMenuAction) -> Void = { _ in },
        onClose: @escaping () -> Void = {}
    ) {
        self.layout = layout
        self.owner = owner
        self.title = title
        self.meta = meta
        self.accent = accent
        self.authorName = authorName
        self.scale = scale
        self.progressPercent = progressPercent
        self.cornerRadius = cornerRadius
        self.onOpen = onOpen
        self.onMenuAction = onMenuAction
        self.onClose = onClose
        self.authorAvatar = { EmptyView() }
    }
}

/// 知识包卡片 ⋮ 菜单项（附件：编辑 / 分享 / 移动 / 复制 / 归档）。
enum PackMenuAction: CaseIterable {
    case edit, share, move, duplicate, archive

    var label: String {
        switch self {
        case .edit: return "编辑"
        case .share: return "分享"
        case .move: return "移动"
        case .duplicate: return "复制"
        case .archive: return "归档"
        }
    }
}

/// ⋮ 菜单项 → 官方 Phosphor regular 线性图标（24 盒，笔画 1.5，与附件右侧图标大小/粗细一致）。
func packMenuPhosphor(_ action: PackMenuAction) -> PhosphorIcon {
    switch action {
    case .edit: return .pencilSimple
    case .share: return .uploadSimple
    case .move: return .arrowsOutCardinal
    case .duplicate: return .copy
    case .archive: return .archive
    }
}

/// 知识包卡片 ⋮ 弹框（参考附件 37f57737）：白卡 210 宽 r16 + 阴影，行高 44，行间 1pt 通栏分隔线（#EDEEF2）；
/// 左侧 16 regular 文案，右侧 24 盒官方 Phosphor regular 线性图标（ink，笔画 1.5）。
/// 由公共 PublicKnowledgePack 内部持有并弹出——知识包首页、首页「我的知识包」、我的—知识包三处同一套 UI/交互。
struct PublicPackActionMenu: View {
    var scale: CGFloat = 1
    let onPick: (PackMenuAction) -> Void

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 16 * scale)
        VStack(spacing: 0) {
            ForEach(Array(PackMenuAction.allCases.enumerated()), id: \.offset) { index, action in
                if index > 0 {
                    Color(red: 237 / 255, green: 238 / 255, blue: 242 / 255)
                        .frame(height: 1 * scale)
                }
                Button { onPick(action) } label: {
                    HStack(spacing: 0) {
                        Text(action.label)
                            .font(qlutchFont("NotoSansSC-Regular", 16 * scale))
                            .foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink))
                            .lineLimit(1)
                            .frame(maxWidth: .infinity, alignment: .leading)
                        Canvas { context, size in
                            phosphorFill(context, packMenuPhosphor(action), QlutchDarkTheme.ink(PublicTone.ink), size)
                        }
                        .frame(width: 24 * scale, height: 24 * scale)
                    }
                    .padding(.horizontal, 16 * scale)
                    .frame(height: 44 * scale)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }
        }
        .frame(width: 210 * scale)
        .background(QlutchDarkTheme.surface(PublicTone.white))
        .clipShape(shape)
        .shadow(color: Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255).opacity(0.16), radius: 18 * scale, x: 0, y: 6 * scale)
    }
}

enum ChallengeMode { case Online, Initiate }

/// Online always shows the track. Initiate shows none.
/// A non-nil legacy progress must agree with mode. progress is deprecated; new calls pass mode only.
func challengeShowsProgress(mode: ChallengeMode, legacyProgress: Bool?) -> Bool {
    if let legacyProgress {
        let legacyMode: ChallengeMode = legacyProgress ? .Online : .Initiate
        if mode != legacyMode {
            preconditionFailure("ChallengeCard mode and progress are mutually exclusive")
        }
    }
    return mode == .Online
}

func challengeProgressFill(_ value: CGFloat) -> CGFloat {
    guard value.isFinite else { return 0 }
    return min(1, max(0, value))
}

extension View {
    func bridgeCardShadow(scale: CGFloat) -> some View {
        let tone = Color(red: 20 / 255, green: 28 / 255, blue: 48 / 255)
        return shadow(color: tone.opacity(0.06), radius: 7.5 * scale, x: 0, y: 4 * scale)
            .shadow(color: tone.opacity(0.12), radius: 1.5 * scale, x: 0, y: 0)
    }
}

struct ChallengeCard<Face: View>: View {
    let name: String
    let packName: String
    var badge = true
    var badgeLabel = ""
    var mode: ChallengeMode = .Initiate
    /// Deprecated. Mutually exclusive with mode. New calls pass mode only.
    var progress: Bool? = nil
    var progressValue: CGFloat = 0
    var ctaLabel = "开打"
    var scale: CGFloat = 1
    /// 卡片高度：默认 139（Live「线上挑战」原规格）。首页「好友挑战」行按参考图把邀请卡校准为 161，
    /// 与同排主动挑战卡（ChallengeFriendCard）同高；多出的高度落在头像排与底部按钮之间。
    var heightPx: CGFloat = 139
    /// 底部内边距：默认 11.96；高卡（161）按参考图取 16（与主动挑战卡一致，进度条 3.7 叠在底部）。
    var bottomPadPx: CGFloat = 11.96
    var widthPx: CGFloat = 292
    var matchParentWidth: Bool = false
    let onCta: () -> Void
    @ViewBuilder var avatar: () -> Face

    var body: some View {
        let showBar = challengeShowsProgress(mode: mode, legacyProgress: progress)
        let fill = challengeProgressFill(progressValue)
        ZStack(alignment: .topLeading) {
            VStack(alignment: .leading, spacing: 0) {
                HStack(spacing: 9.3 * scale) {
                    avatar().frame(width: 50.1 * scale, height: 50.1 * scale).clipShape(Circle())
                    VStack(alignment: .leading, spacing: 2 * scale) {
                        Text(name).font(qlutchFont("NotoSansSC-SemiBold", 16 * scale)).foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink)).lineLimit(1)
                        Text(packName).font(qlutchFont("NotoSansSC-Regular", 14 * scale)).foregroundStyle(QlutchDarkTheme.muted(PublicTone.muted)).lineLimit(1)
                    }
                    Spacer(minLength: 0)
                }
                // 头像排贴顶、按钮贴底：默认 139 卡两排间距 12.3（原 12）；161 高卡按参考图拉开到 34.3。
                Spacer(minLength: 0)
                ActionButton(
                    type: .Secondary,
                    label: ctaLabel,
                    scale: scale,
                    widthPx: 259.8,
                    showEdge: true,
                    heightPx: 40.24,
                    action: onCta
                ) {
                    PublicRasterImage(asset: .joystick)
                }
            }
            .padding(.horizontal, 16.1 * scale)
            .padding(.top, (badge ? 24.42 : 16) * scale)
            .padding(.bottom, bottomPadPx * scale)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            if badge {
                HStack(spacing: 6 * scale) {
                    Circle().fill(PublicTone.white).frame(width: 8 * scale, height: 8 * scale)
                    if !badgeLabel.isEmpty {
                        Text(badgeLabel).font(qlutchFont("NotoSansSC-SemiBold", 11 * scale)).foregroundStyle(PublicTone.white)
                    }
                }
                .padding(.leading, 10 * scale)
                .padding(.trailing, 14 * scale)
                .frame(height: 20.12 * scale)
                .background(PublicTone.brand, in: UnevenRoundedRectangle(topLeadingRadius: 0, bottomLeadingRadius: 0, bottomTrailingRadius: 16 * scale, topTrailingRadius: 16 * scale))
            }
        }
        .frame(maxWidth: matchParentWidth ? .infinity : widthPx * scale)
            .frame(height: heightPx * scale, alignment: .topLeading)
        .background(QlutchDarkTheme.surface(PublicTone.white), in: RoundedRectangle(cornerRadius: 16 * scale))
        .bridgeCardShadow(scale: scale)
        .overlay(alignment: .bottom) {
            if showBar {
                ZStack(alignment: .leading) {
                    PublicTone.progressTrack
                    if fill > 0 {
                        PublicTone.brand.frame(width: 292 * scale * fill)
                    }
                }
                .frame(height: 3.7 * scale)
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
    }
}

enum PersonCardLayout { case HorizontalCard, ListRow }

func personCardWidth(_ layout: PersonCardLayout) -> CGFloat {
    layout == .HorizontalCard ? 280 : 358
}

func personCardRowHeight(_ layout: PersonCardLayout) -> CGFloat? {
    layout == .ListRow ? 72 : nil
}

func personCardAvatar(_ layout: PersonCardLayout) -> CGFloat {
    layout == .HorizontalCard ? 56 : 52
}

func personCardDrawsClose(_ layout: PersonCardLayout) -> Bool {
    layout == .HorizontalCard
}

func personCardNameSize(_ layout: PersonCardLayout) -> CGFloat {
    layout == .HorizontalCard ? 18 : 16
}

func personCardSubtitleSize(_ layout: PersonCardLayout) -> CGFloat {
    layout == .HorizontalCard ? 15 : 13
}

struct PersonCloseMark: View {
    var body: some View {
        Canvas { context, size in
            let side = min(size.width, size.height)
            let width = side * 1.5 / 18
            var path = Path()
            path.move(to: CGPoint(x: side * 4.5 / 18, y: side * 4.5 / 18))
            path.addLine(to: CGPoint(x: side * 13.5 / 18, y: side * 13.5 / 18))
            path.move(to: CGPoint(x: side * 13.5 / 18, y: side * 4.5 / 18))
            path.addLine(to: CGPoint(x: side * 4.5 / 18, y: side * 13.5 / 18))
            context.stroke(path, with: .color(QlutchDarkTheme.ink(PublicTone.ink)), style: StrokeStyle(lineWidth: width, lineCap: .round))
        }
    }
}

struct PersonCard<Face: View>: View {
    let layout: PersonCardLayout
    let name: String
    var subtitle = ""
    let ctaLabel: String
    var ctaStyle: ActionButtonType = .Secondary
    var scale: CGFloat = 1
    var onCta: () -> Void
    var onClick: (() -> Void)? = nil
    var onClose: (() -> Void)? = nil
    @ViewBuilder var avatar: () -> Face

    var body: some View {
        let avatarSide = personCardAvatar(layout) * scale
        let identity = HStack(spacing: 12 * scale) {
            avatar().frame(width: avatarSide, height: avatarSide).clipShape(Circle())
            VStack(alignment: .leading, spacing: 2 * scale) {
                Text(name).font(qlutchFont("NotoSansSC-SemiBold", personCardNameSize(layout) * scale)).foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink)).lineLimit(1)
                if !subtitle.isEmpty {
                    Text(subtitle).font(qlutchFont("NotoSansSC-Regular", personCardSubtitleSize(layout) * scale)).foregroundStyle(QlutchDarkTheme.muted(PublicTone.muted)).lineLimit(1)
                }
            }
            Spacer(minLength: 0)
        }
        .contentShape(Rectangle())
        .onTapGesture { onClick?() }
        if layout == .HorizontalCard {
            VStack(alignment: .leading, spacing: 16 * scale) {
                HStack(alignment: .top, spacing: 12 * scale) {
                    identity
                    Button(action: { onClose?() }) {
                        PersonCloseMark().frame(width: 18 * scale, height: 18 * scale)
                    }
                    .buttonStyle(.plain)
                }
                .frame(maxWidth: .infinity, alignment: .top)
                ActionButton(
                    type: ctaStyle,
                    label: ctaLabel,
                    scale: scale,
                    widthPx: personCardWidth(layout) - 32,
                    action: onCta
                )
            }
            .padding(16 * scale)
            .frame(width: personCardWidth(layout) * scale, alignment: .leading)
            .background(QlutchDarkTheme.surface(PublicTone.white), in: RoundedRectangle(cornerRadius: 24 * scale))
            .bridgeCardShadow(scale: scale)
        } else {
            HStack(spacing: 12 * scale) {
                identity
                ActionButton(
                    type: ctaStyle,
                    label: ctaLabel,
                    scale: scale,
                    hugWidth: true,
                    action: onCta
                )
            }
            .frame(width: personCardWidth(layout) * scale, height: (personCardRowHeight(layout) ?? 72) * scale)
        }
    }
}

enum EmptyKind { case Friends, SingleAction, TitleOnly }

struct EmptyState: View {
    let kind: EmptyKind
    let title: String
    let subtitle: String
    var illustration: PublicRaster? = nil
    var primaryLabel = ""
    var onPrimary: () -> Void = {}
    var secondaryLabel = ""
    var onSecondary: () -> Void = {}
    var scale: CGFloat = 1

    var body: some View {
        let art = illustration ?? {
            switch kind {
            case .Friends: return PublicRaster.studyGroup
            case .SingleAction: return PublicRaster.chatBubbles
            case .TitleOnly: return PublicRaster.pack
            }
        }()
        VStack(spacing: 12 * scale) {
            ZStack {
                Circle().fill(QlutchDarkTheme.surface(PublicTone.ghost)).frame(width: 96 * scale, height: 96 * scale)
                PublicRasterImage(asset: art).frame(width: 72 * scale, height: 72 * scale)
            }
            Text(title).font(qlutchFont("NotoSansSC-SemiBold", 28 * scale)).foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink)).multilineTextAlignment(.center)
            Text(subtitle).font(qlutchFont("NotoSansSC-Regular", 15 * scale)).foregroundStyle(QlutchDarkTheme.muted(PublicTone.muted)).multilineTextAlignment(.center)
            if kind != .TitleOnly && !primaryLabel.isEmpty {
                ActionButton(type: .Primary, label: primaryLabel, scale: scale, action: onPrimary)
            }
            if kind == .Friends && !secondaryLabel.isEmpty {
                ActionButton(type: .Secondary, label: secondaryLabel, scale: scale, action: onSecondary)
            }
        }
        .padding(.top, 24 * scale)
        .padding(.bottom, 8 * scale)
        .frame(width: 358 * scale)
    }
}

enum ContinueTone {
    case Teal, Green, Lemon
    var ground: Color {
        switch self {
        case .Teal: return PublicTone.teal
        case .Green: return PublicTone.green
        case .Lemon: return PublicTone.lemon
        }
    }
}

struct ContinueLearnCard: View {
    let tone: ContinueTone
    let title: String
    let meta: String
    var cover: PublicRaster = .sprout
    var scale: CGFloat = 1
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            HStack(spacing: 12 * scale) {
                ZStack {
                    RoundedRectangle(cornerRadius: 16 * scale).fill(tone.ground)
                    PublicRasterImage(asset: cover).frame(width: 36 * scale, height: 36 * scale)
                }
                .frame(width: 48 * scale, height: 48 * scale)
                VStack(alignment: .leading, spacing: 4 * scale) {
                    Text(title).font(qlutchFont("NotoSansSC-SemiBold", 14 * scale)).foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink)).lineLimit(1)
                    Text(meta).font(qlutchFont("NotoSansSC-Regular", 12 * scale)).foregroundStyle(QlutchDarkTheme.muted(PublicTone.muted)).lineLimit(1)
                }
                Spacer(minLength: 0)
            }
            .padding(.leading, 12 * scale)
            .padding(.trailing, 16 * scale)
            .frame(width: 280 * scale, height: 80 * scale)
            .background(QlutchDarkTheme.surface(PublicTone.white), in: RoundedRectangle(cornerRadius: 22 * scale))
        }
        .buttonStyle(.plain)
    }
}

enum TalkTone {
    case Lavender, Teal
    var ground: Color {
        switch self {
        case .Lavender: return PublicTone.lavender
        case .Teal: return PublicTone.talkTeal
        }
    }
}

struct RecentTalkCard: View {
    let tone: TalkTone
    let title: String
    let meta: String
    var illustration: PublicRaster = .pack
    var scale: CGFloat = 1
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            HStack(spacing: 12 * scale) {
                ZStack {
                    RoundedRectangle(cornerRadius: 14 * scale).fill(tone.ground)
                    PublicRasterImage(asset: illustration).frame(width: 32 * scale, height: 32 * scale)
                }
                .frame(width: 40 * scale, height: 40 * scale)
                VStack(alignment: .leading, spacing: 4 * scale) {
                    Text(title).font(qlutchFont("NotoSansSC-SemiBold", 14 * scale)).foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink)).lineLimit(1)
                    Text(meta).font(qlutchFont("NotoSansSC-Regular", 12 * scale)).foregroundStyle(QlutchDarkTheme.muted(PublicTone.muted)).lineLimit(1)
                }
                Spacer(minLength: 0)
            }
            .padding(.leading, 14 * scale)
            .padding(.trailing, 16 * scale)
            .frame(width: 358 * scale, height: 68 * scale)
            .background(QlutchDarkTheme.surface(PublicTone.white), in: RoundedRectangle(cornerRadius: 22 * scale))
        }
        .buttonStyle(.plain)
    }
}

enum ListRowKind { case Chevron, ChevronSub }

struct PublicListRow<Icon: View>: View {
    let kind: ListRowKind
    let title: String
    var subtitle: String? = nil
    var showChevron = true
    var matchParentWidth = false
    var scale: CGFloat = 1
    let onClick: () -> Void
    @ViewBuilder var icon: () -> Icon

    var body: some View {
        Button(action: onClick) {
            HStack(spacing: 12 * scale) {
                icon().frame(width: 18 * scale, height: 18 * scale)
                    .frame(width: 36 * scale, height: 36 * scale)
                    .background(QlutchDarkTheme.surface(PublicTone.ghost), in: Circle())
                VStack(alignment: .leading, spacing: 2 * scale) {
                    Text(title)
                        .font(qlutchFont("NotoSansSC-SemiBold", 16 * scale))
                        .foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink))
                        .lineLimit(1)
                        .frame(height: 22 * scale, alignment: .center)
                    if kind == .ChevronSub, let subtitle, !subtitle.isEmpty {
                        Text(subtitle).font(qlutchFont("NotoSansSC-Regular", 12 * scale)).foregroundStyle(QlutchDarkTheme.muted(PublicTone.muted)).lineLimit(1)
                    }
                }
                Spacer(minLength: 0)
                if showChevron {
                    PublicIconMark(icon: .Chevron, tint: QlutchDarkTheme.ink(PublicTone.ink).opacity(0.5)).frame(width: 16 * scale, height: 16 * scale)
                }
            }
            .padding(.horizontal, 16 * scale)
            .padding(.vertical, 14 * scale)
            .frame(maxWidth: matchParentWidth ? .infinity : nil)
            .frame(width: matchParentWidth ? nil : 358 * scale)
            .background(QlutchDarkTheme.surface(PublicTone.white))
            .overlay(Rectangle().strokeBorder(QlutchDarkTheme.border(PublicTone.line), lineWidth: 1 * scale))
        }
        .buttonStyle(.plain)
    }
}

struct PageTopBar<Leading: View, Trailing: View>: View {
    let title: String
    var leadingStyle: CircleIconStyle = .Ghost
    var scale: CGFloat = 1
    let onLeadingClick: () -> Void
    @ViewBuilder var leading: () -> Leading
    @ViewBuilder var trailing: () -> Trailing

    var body: some View {
        HStack(spacing: 8 * scale) {
            CircleIconButton(style: leadingStyle, scale: scale, action: onLeadingClick) { leading() }
            Text(title)
                .font(qlutchFont("NotoSansSC-SemiBold", 17 * scale))
                .foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink))
                .lineLimit(1)
                .frame(maxWidth: .infinity)
            trailing().frame(width: 40 * scale, height: 40 * scale)
        }
        .padding(.horizontal, 16 * scale)
        .frame(width: 358 * scale, height: 56 * scale)
    }
}

extension PageTopBar where Leading == CircleIconMark, Trailing == Color {
    init(title: String, leadingStyle: CircleIconStyle = .Ghost, scale: CGFloat = 1, onLeadingClick: @escaping () -> Void) {
        self.title = title
        self.leadingStyle = leadingStyle
        self.scale = scale
        self.onLeadingClick = onLeadingClick
        self.leading = { CircleIconMark(kind: .Back) }
        self.trailing = { Color.clear }
    }
}

enum RankKind { case Medal1, Medal2, Medal3, Rank, Me }

struct RankRow<Face: View>: View {
    let kind: RankKind
    let name: String
    let experience: String
    var rankLabel = ""
    var scale: CGFloat = 1
    var onClick: (() -> Void)? = nil
    @ViewBuilder var avatar: () -> Face

    var body: some View {
        let selfRow = kind == .Me
        HStack(spacing: 10 * scale) {
            mark.frame(width: 28 * scale, height: 28 * scale)
            avatar().frame(width: 36 * scale, height: 36 * scale).clipShape(Circle())
            Text(name)
                .font(qlutchFont("NotoSansSC-SemiBold", (selfRow ? 16 : 15) * scale))
                .foregroundStyle(selfRow ? PublicTone.ink : QlutchDarkTheme.ink(PublicTone.ink))
                .lineLimit(1)
            Spacer(minLength: 0)
            Text(experience)
                .font(qlutchFont("NotoSansSC-SemiBold", 13 * scale))
                .foregroundStyle(selfRow ? PublicTone.white : PublicTone.xpInk)
                .padding(.horizontal, (selfRow ? 12 : 10) * scale)
                .frame(height: (selfRow ? 28 : 26) * scale)
                .background(selfRow ? PublicTone.brand : PublicTone.xpWash, in: Capsule())
        }
        .padding(.horizontal, 16 * scale)
        .frame(width: 358 * scale, height: (selfRow ? 64 : 52) * scale)
        .background(selfRow ? PublicTone.xpWash : QlutchDarkTheme.surface(PublicTone.white))
        .contentShape(Rectangle())
        .onTapGesture { onClick?() }
    }

    @ViewBuilder private var mark: some View {
        switch kind {
        case .Medal1: MedalMark(outer: Color(red: 244 / 255, green: 196 / 255, blue: 48 / 255), inner: Color(red: 255 / 255, green: 229 / 255, blue: 138 / 255))
        case .Medal2: MedalMark(outer: Color(red: 197 / 255, green: 204 / 255, blue: 214 / 255), inner: Color(red: 232 / 255, green: 237 / 255, blue: 243 / 255))
        case .Medal3: MedalMark(outer: Color(red: 212 / 255, green: 146 / 255, blue: 74 / 255), inner: Color(red: 240 / 255, green: 192 / 255, blue: 138 / 255))
        case .Rank, .Me:
            Text(rankLabel).font(qlutchFont("NotoSansSC-SemiBold", 16 * scale)).foregroundStyle(kind == .Me ? PublicTone.muted : QlutchDarkTheme.muted(PublicTone.muted))
        }
    }
}

private struct MedalMark: View {
    let outer: Color
    let inner: Color
    var body: some View {
        ZStack {
            Circle().fill(outer).padding(2)
            Circle().fill(inner).padding(6)
        }
    }
}

struct SidebarEntry {
    let title: String
    let subtitle: String?
    let onClick: () -> Void
    let icon: AnyView
    init(title: String, subtitle: String? = nil, onClick: @escaping () -> Void, icon: AnyView) {
        self.title = title
        self.subtitle = subtitle
        self.onClick = onClick
        self.icon = icon
    }
}

struct PublicSidebar<Face: View, Mark: View>: View {
    let accountName: String
    var scale: CGFloat = 1
    let onSearch: () -> Void
    let onClose: () -> Void
    let items: [SidebarEntry]
    let historyTitle: String
    let history: [SidebarEntry]
    @ViewBuilder var avatar: () -> Face
    @ViewBuilder var wordmark: () -> Mark

    var body: some View {
        let insets = keyWindowSafeInsets()
        ZStack(alignment: .leading) {
            Color.black.opacity(0.4)
                .ignoresSafeArea()
                .contentShape(Rectangle())
                .onTapGesture(perform: onClose)
            VStack(alignment: .leading, spacing: 0) {
                wordmark().frame(width: 111 * scale, height: 28 * scale, alignment: .leading)
                Color.clear.frame(height: 25 * scale)
                ForEach(Array(items.enumerated()), id: \.offset) { _, entry in
                    flatRow(entry)
                }
                Color.clear.frame(height: 15 * scale)
                HStack(spacing: 0) {
                    Text(historyTitle)
                        .font(qlutchFont("NotoSansSC-SemiBold", 16 * scale))
                        .foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink))
                        .frame(maxWidth: .infinity, alignment: .leading)
                    Button(action: onSearch) {
                        PublicIconMark(icon: .Search)
                            .frame(width: 20 * scale, height: 20 * scale)
                    }
                    .buttonStyle(.plain)
                }
                ScrollView(showsIndicators: false) {
                    VStack(alignment: .leading, spacing: 0) {
                        ForEach(Array(history.enumerated()), id: \.offset) { _, entry in
                            flatRow(entry)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
                HStack(spacing: 0) {
                    HStack(spacing: 8 * scale) {
                        avatar().frame(width: 28 * scale, height: 28 * scale).clipShape(Circle()).layoutPriority(1)
                        Text(accountName)
                            .font(qlutchFont("NotoSansSC-SemiBold", 14 * scale))
                            .foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink))
                            .lineLimit(1)
                    }
                    .padding(.leading, 8 * scale)
                    .padding(.trailing, 14 * scale)
                    .padding(.vertical, 8 * scale)
                    .background(QlutchDarkTheme.surface(PublicTone.white), in: RoundedRectangle(cornerRadius: 22 * scale))
                    .overlay(RoundedRectangle(cornerRadius: 22 * scale).strokeBorder(QlutchDarkTheme.border(PublicTone.line), lineWidth: 1.5 * scale))
                    .layoutPriority(1)
                    Spacer(minLength: 0)
                }
            }
            .padding(.leading, 16 * scale)
            .padding(.trailing, 12 * scale)
            .padding(.top, 20 * scale + insets.top)
            .padding(.bottom, 20 * scale + insets.bottom)
            .frame(width: 312 * scale, alignment: .topLeading)
            .frame(maxHeight: .infinity, alignment: .top)
            .background(QlutchDarkTheme.surface(PublicTone.white))
            .shadow(color: PublicTone.navy.opacity(0.16), radius: 24 * scale, x: 8 * scale, y: 0)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .ignoresSafeArea()
    }

    private func flatRow(_ entry: SidebarEntry) -> some View {
        Button(action: entry.onClick) {
            HStack(spacing: 12 * scale) {
                entry.icon
                    .frame(width: 36 * scale, height: 36 * scale)
                VStack(alignment: .leading, spacing: 2 * scale) {
                    Text(entry.title)
                        .font(qlutchFont("NotoSansSC-SemiBold", 16 * scale))
                        .foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink))
                        .lineLimit(1)
                        .frame(height: 22 * scale, alignment: .center)
                    if let subtitle = entry.subtitle, !subtitle.isEmpty {
                        Text(subtitle)
                            .font(qlutchFont("NotoSansSC-Regular", 12 * scale))
                            .foregroundStyle(QlutchDarkTheme.muted(PublicTone.muted))
                            .lineLimit(1)
                            .frame(height: 16 * scale, alignment: .center)
                    }
                }
                Spacer(minLength: 0)
            }
            .padding(.vertical, 12 * scale)
            .frame(maxWidth: .infinity, alignment: .leading)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

enum MomentCardKind { case Upgrade, Streak }

struct MomentReaction {
    let asset: PublicRaster
    let count: String
}

private let MomentBodyBg = Color(red: 246 / 255, green: 248 / 255, blue: 255 / 255)
private let MomentBodyLine = Color(red: 238 / 255, green: 241 / 255, blue: 250 / 255)
private let MomentLikeBg = Color(red: 1, green: 240 / 255, blue: 235 / 255)
private let MomentLikeLine = Color(red: 1, green: 216 / 255, blue: 204 / 255)
private let MomentLikeCountColor = Color(red: 1, green: 107 / 255, blue: 74 / 255)
private let MomentShieldOuter = Color(red: 59 / 255, green: 130 / 255, blue: 246 / 255)
private let MomentShieldInner = Color(red: 96 / 255, green: 165 / 255, blue: 250 / 255)

/// 动态卡（figma 动态卡）：40 头像 + 名 15 / 时间 12；内容块 #F6F8FF 圆角 16，Upgrade=蓝盾徽带级数、Streak=火焰；
/// 底部互动行：点赞胶囊（未赞线性心 / 已赞红心 + 计数 #FF6B4A）、表情胶囊、添加表情胶囊。
struct MomentCard<Avatar: View>: View {
    let name: String
    let time: String
    let text: String
    let kind: MomentCardKind
    var level: String = ""
    var liked: Bool
    var likeCount: String = ""
    var reactions: [MomentReaction] = []
    var onLike: () -> Void = {}
    var onAddReaction: () -> Void = {}
    var scale: CGFloat = 1
    @ViewBuilder var avatar: () -> Avatar

    var body: some View {
        VStack(alignment: .leading, spacing: 10 * scale) {
            HStack(spacing: 10 * scale) {
                avatar().frame(width: 40 * scale, height: 40 * scale).clipShape(Circle())
                VStack(alignment: .leading, spacing: 1 * scale) {
                    Text(name).font(qlutchFont("NotoSansSC-SemiBold", 15 * scale)).foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink)).lineLimit(1)
                    Text(time).font(qlutchFont("NotoSansSC-Regular", 12 * scale)).foregroundStyle(QlutchDarkTheme.muted(PublicTone.muted)).lineLimit(1)
                }
                Spacer(minLength: 0)
            }
            HStack(spacing: 8 * scale) {
                Text(text).font(qlutchFont("NotoSansSC-SemiBold", 18 * scale)).foregroundStyle(PublicTone.ink).lineLimit(2)
                    .frame(maxWidth: .infinity, alignment: .leading)
                ZStack {
                    if kind == .Upgrade {
                        MomentShield(level: level, scale: scale)
                    } else {
                        PublicRasterImage(asset: .flame).frame(width: 64 * scale, height: 64 * scale)
                    }
                }
            }
            .frame(height: 64 * scale)
            .padding(.horizontal, 14 * scale)
            .padding(.vertical, 16 * scale)
            .background(MomentBodyBg, in: RoundedRectangle(cornerRadius: 16 * scale))
            .overlay(RoundedRectangle(cornerRadius: 16 * scale).stroke(MomentBodyLine, lineWidth: 1))
            HStack(spacing: 8 * scale) {
                MomentChip(container: liked ? MomentLikeBg : QlutchDarkTheme.surface(PublicTone.white), line: liked ? MomentLikeLine : QlutchDarkTheme.border(PublicTone.line), scale: scale, action: onLike) {
                    ZStack {
                        if liked {
                            PublicRasterImage(asset: .heartRed).frame(width: 24 * scale, height: 24 * scale)
                        } else {
                            PublicIconMark(icon: .Heart, tint: QlutchDarkTheme.ink(PublicTone.ink)).frame(width: 24 * scale, height: 24 * scale)
                        }
                    }
                    .frame(width: 24 * scale, height: 24 * scale)
                    if !likeCount.isEmpty {
                        Text(likeCount).font(qlutchFont("NotoSansSC-SemiBold", 12 * scale)).foregroundStyle(MomentLikeCountColor)
                    }
                }
                ForEach(reactions.indices, id: \.self) { i in
                    MomentChip(container: QlutchDarkTheme.surface(PublicTone.white), line: QlutchDarkTheme.border(PublicTone.line), scale: scale, action: {}) {
                        PublicRasterImage(asset: reactions[i].asset).frame(width: 24 * scale, height: 24 * scale)
                        if !reactions[i].count.isEmpty {
                            Text(reactions[i].count).font(qlutchFont("NotoSansSC-SemiBold", 12 * scale)).foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink))
                        }
                    }
                }
                MomentChip(container: QlutchDarkTheme.surface(PublicTone.white), line: QlutchDarkTheme.border(PublicTone.line), scale: scale, action: onAddReaction) {
                    // 动态卡 figma 的添加表情图标是 24 画布（弧 17.5 + 右上加号越出 18 框），chip 内容高正好 24。
                    PublicIconMark(icon: .AddReaction, tint: QlutchDarkTheme.ink(PublicTone.ink)).frame(width: 24 * scale, height: 24 * scale)
                }
            }
        }
        .padding(.leading, 14 * scale)
        .padding(.trailing, 14 * scale)
        .padding(.top, 14 * scale)
        .padding(.bottom, 12 * scale)
        .background(QlutchDarkTheme.surface(PublicTone.white), in: RoundedRectangle(cornerRadius: 22 * scale))
        .bridgeCardShadow(scale: scale)
    }
}

/// 互动行胶囊：高 36、圆角 18、横 12 纵 6、内描边 1.5。
struct MomentChip<Content: View>: View {
    let container: Color
    let line: Color
    var scale: CGFloat = 1
    let action: () -> Void
    @ViewBuilder var content: () -> Content

    var body: some View {
        HStack(spacing: 4 * scale) { content() }
            .padding(.horizontal, 12 * scale)
            .padding(.vertical, 6 * scale)
            .frame(height: 36 * scale)
            .background(container, in: Capsule())
            .overlay(Capsule().stroke(line, lineWidth: 1.5))
            .contentShape(Capsule())
            .onTapGesture(perform: action)
    }
}

/// 升级蓝盾徽（figma svgs/fng7bl #3B82F6 + 76zopj #60A5FA 35%）+ 级数，64 框。
struct MomentShield: View {
    let level: String
    var scale: CGFloat = 1

    var body: some View {
        ZStack {
            Canvas { context, size in
                let k = size.width / 64
                var outer = Path()
                outer.move(to: CGPoint(x: 24 * k, y: 0))
                outer.addLine(to: CGPoint(x: 48 * k, y: 10.5 * k))
                outer.addLine(to: CGPoint(x: 48 * k, y: 28.5 * k))
                outer.addCurve(to: CGPoint(x: 24 * k, y: 56.5 * k), control1: CGPoint(x: 48 * k, y: 41.2 * k), control2: CGPoint(x: 37.6 * k, y: 51.6 * k))
                outer.addCurve(to: CGPoint(x: 0, y: 28.5 * k), control1: CGPoint(x: 10.4 * k, y: 51.6 * k), control2: CGPoint(x: 0, y: 41.2 * k))
                outer.addLine(to: CGPoint(x: 0, y: 10.5 * k))
                outer.closeSubpath()
                var outerContext = context
                outerContext.translateBy(x: 8 * k, y: 4 * k)
                outerContext.fill(outer, with: .color(MomentShieldOuter))
                var inner = Path()
                inner.move(to: CGPoint(x: 20 * k, y: 0))
                inner.addLine(to: CGPoint(x: 40 * k, y: 8 * k))
                inner.addLine(to: CGPoint(x: 40 * k, y: 24 * k))
                inner.addCurve(to: CGPoint(x: 20 * k, y: 47.6 * k), control1: CGPoint(x: 40 * k, y: 34.6 * k), control2: CGPoint(x: 31.4 * k, y: 43.4 * k))
                inner.addCurve(to: CGPoint(x: 0, y: 24 * k), control1: CGPoint(x: 8.6 * k, y: 43.4 * k), control2: CGPoint(x: 0, y: 34.6 * k))
                inner.addLine(to: CGPoint(x: 0, y: 8 * k))
                inner.closeSubpath()
                var innerContext = context
                innerContext.translateBy(x: 12 * k, y: 8.2 * k)
                innerContext.fill(inner, with: .color(MomentShieldInner.opacity(0.35)))
            }
            Text(level).font(qlutchFont("NotoSansSC-SemiBold", 18 * scale)).foregroundStyle(.white)
        }
    }
}


@MainActor private func keyWindowSafeInsets() -> UIEdgeInsets {
    let scenes = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
    let window = scenes.flatMap(\.windows).first(where: \.isKeyWindow)
    return window?.safeAreaInsets ?? .zero
}


/// ListRow+Mine 的 ⋮：竖排 3 点（Ø dot、点距 pitch），居中绘制。
struct PackMoreDots: View {
    let tint: Color
    let dot: CGFloat
    let pitch: CGFloat
    var body: some View {
        Canvas { ctx, size in
            let cx = size.width / 2
            let cy = size.height / 2
            let r = dot / 2
            for dy in [-pitch, 0, pitch] {
                ctx.fill(
                    Path(ellipseIn: CGRect(x: cx - r, y: cy + dy - r, width: dot, height: dot)),
                    with: .color(tint)
                )
            }
        }
    }
}


/// 好友挑战 · 主动发起卡（参考首页「Challenge friends」首卡，附件实测）：
/// 白卡 292×161 r24；上排头像 50.1（右下在线绿点 Ø11）+ 姓名 16 bold / 学校 15 muted / 知识包 15 muted；
/// 底部 [开打] 描边胶囊（摇杆图标，211.4×40.24）+ [挥手] 圆钮 Ø40.24，间距 8.4，内边距 左右 16 / 上 24 / 下 16。
struct ChallengeFriendCard<Face: View>: View {
    let name: String
    let school: String
    let packName: String
    var online = true
    var ctaLabel = "开打"
    var scale: CGFloat = 1
    var widthPx: CGFloat = 292
    var matchParentWidth: Bool = false
    let onCta: () -> Void
    let onWave: () -> Void
    @ViewBuilder var avatar: () -> Face

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack(alignment: .top, spacing: 12 * scale) {
                ZStack(alignment: .bottomTrailing) {
                    avatar().frame(width: 50.1 * scale, height: 50.1 * scale).clipShape(Circle())
                    if online {
                        Circle().fill(PublicTone.green)
                            .frame(width: 11 * scale, height: 11 * scale)
                            .overlay(Circle().stroke(PublicTone.white, lineWidth: 1.5 * scale))
                    }
                }
                VStack(alignment: .leading, spacing: 2 * scale) {
                    Text(name).font(qlutchFont("NotoSansSC-SemiBold", 16 * scale)).foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink)).lineLimit(1)
                    Text(school).font(qlutchFont("NotoSansSC-Regular", 15 * scale)).foregroundStyle(QlutchDarkTheme.muted(PublicTone.muted)).lineLimit(1)
                    Text(packName).font(qlutchFont("NotoSansSC-Regular", 15 * scale)).foregroundStyle(QlutchDarkTheme.muted(PublicTone.muted)).lineLimit(1)
                }
                Spacer(minLength: 0)
            }
            Spacer(minLength: 0)
            HStack(spacing: 8.4 * scale) {
                ActionButton(
                    type: .Secondary,
                    label: ctaLabel,
                    scale: scale,
                    widthPx: 211.4,
                    showEdge: true,
                    heightPx: 40.24,
                    action: onCta
                ) {
                    PublicRasterImage(asset: .joystick)
                }
                Button(action: onWave) {
                    PublicRasterImage(asset: .waveHand)
                        .frame(width: 24 * scale, height: 24 * scale)
                        .frame(width: 40.24 * scale, height: 40.24 * scale)
                        .background(QlutchDarkTheme.surface(PublicTone.white))
                        .clipShape(Circle())
                        .overlay(Circle().stroke(QlutchDarkTheme.border(PublicTone.line), lineWidth: 1.5 * scale))
                }
                .buttonStyle(.plain)
                .accessibilityLabel("招手")
            }
        }
        .padding(.leading, 16 * scale)
        .padding(.trailing, 16 * scale)
        .padding(.top, 24 * scale)
        .padding(.bottom, 16 * scale)
        .frame(maxWidth: matchParentWidth ? .infinity : widthPx * scale)
            .frame(height: 161 * scale, alignment: .topLeading)
        .background(QlutchDarkTheme.surface(PublicTone.white), in: RoundedRectangle(cornerRadius: 24 * scale))
        .bridgeCardShadow(scale: scale)
    }
}
