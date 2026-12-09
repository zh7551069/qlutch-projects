import SwiftUI
import UIKit

enum PackLayout { case HorizontalCard, ListRow, ChatPreview }
enum PackOwner { case Mine, Others }

/// 05 list-row slot. The caller converts this once through `scale`.
private let packRingDesign: CGFloat = 26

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
                    Text(schoolName).font(qlutchFont("NotoSansSC-ExtraBold", 16 * scale)).foregroundStyle(PublicTone.ink).lineLimit(1)
                    Text(subtitle).font(qlutchFont("NotoSansSC-Regular", 13 * scale)).foregroundStyle(PublicTone.muted).lineLimit(1)
                }
                Spacer(minLength: 8)
                VStack(alignment: .trailing, spacing: 1 * scale) {
                    Text(countText).font(qlutchFont("NotoSansSC-ExtraBold", 20 * scale)).foregroundStyle(PublicTone.ink)
                    Text(unitText).font(qlutchFont("NotoSansSC-Regular", 11 * scale)).foregroundStyle(PublicTone.muted)
                }
            }
            .padding(.horizontal, 16 * scale)
            .frame(width: 358 * scale, height: 84 * scale)
            .background(PublicTone.white, in: RoundedRectangle(cornerRadius: 22 * scale))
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
    let onOpen: () -> Void
    var onMenu: () -> Void = {}
    var onClose: () -> Void = {}
    @ViewBuilder var authorAvatar: () -> Avatar

    var body: some View {
        let width: CGFloat = layout == .HorizontalCard ? 280 : 358
        let height: CGFloat = layout == .HorizontalCard ? 96 : (layout == .ListRow ? 78 : 64)
        let radius: CGFloat = layout == .ChatPreview ? 20 : 24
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
                        .font(qlutchFont("NotoSansSC-ExtraBold", titleSize * scale))
                        .foregroundStyle(PublicTone.ink)
                        .lineLimit(1)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .frame(height: titleLine * scale)
                    Text(meta)
                        .font(qlutchFont("NotoSansSC-Regular", metaSize * scale))
                        .foregroundStyle(PublicTone.muted)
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
                                .foregroundStyle(PublicTone.muted)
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
                    Color.clear.frame(width: (trailingSlot + 16) * scale)
                }
            }
            .frame(width: width * scale, height: height * scale)
            .background(PublicTone.white, in: shape)
            .clipShape(shape)
            .overlay(shape.strokeBorder(PublicTone.line, lineWidth: 1 * scale))
        }
        .buttonStyle(.plain)
        .overlay(alignment: .trailing) { trailing }
        .shadow(color: Color(red: 20 / 255, green: 28 / 255, blue: 48 / 255).opacity(0.06), radius: 15 * scale / 2, x: 0, y: 4 * scale)
    }

    private var trailingSlot: CGFloat {
        if layout == .ListRow && owner == .Mine { return packRingDesign }
        if layout == .ChatPreview { return 16 }
        return 0
    }

    private var showAuthor: Bool {
        owner == .Others && layout != .ChatPreview && !(authorName ?? "").isEmpty
    }

    private var avatarSide: CGFloat { layout == .HorizontalCard ? 22 : 18 }

    private var authorGap: CGFloat { layout == .HorizontalCard ? 8 : 4 }

    @ViewBuilder private var trailing: some View {
        if layout == .ListRow && owner == .Mine {
            VStack(spacing: 6 * scale) {
                Button(action: onMenu) {
                    PublicIconMark(icon: .More)
                        .frame(width: packRingDesign * scale, height: packRingDesign * scale)
                }
                .buttonStyle(.plain)
                FacetedProgressRing(size: packRingDesign * scale, progress: progressPercent ?? 0)
            }
            .padding(.trailing, 16 * scale)
        } else if layout == .ChatPreview {
            Button(action: onClose) {
                PublicIconMark(icon: .Close, tint: PublicTone.ink)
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
        onOpen: @escaping () -> Void,
        onMenu: @escaping () -> Void = {},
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
        self.onOpen = onOpen
        self.onMenu = onMenu
        self.onClose = onClose
        self.authorAvatar = { EmptyView() }
    }
}

struct ChallengeCard<Face: View>: View {
    let name: String
    let packName: String
    var badge = true
    var badgeLabel = ""
    var progress = true
    var progressValue: CGFloat = 0
    var ctaLabel = "开打"
    var scale: CGFloat = 1
    let onCta: () -> Void
    @ViewBuilder var avatar: () -> Face

    var body: some View {
        VStack(spacing: 0) {
            ZStack(alignment: .topLeading) {
                VStack(alignment: .leading, spacing: 14 * scale) {
                    HStack(spacing: 12 * scale) {
                        avatar().frame(width: 56 * scale, height: 56 * scale).clipShape(Circle())
                        VStack(alignment: .leading, spacing: 4 * scale) {
                            Text(name).font(qlutchFont("NotoSansSC-ExtraBold", 18 * scale)).foregroundStyle(PublicTone.ink).lineLimit(1)
                            Text(packName).font(qlutchFont("NotoSansSC-Regular", 15 * scale)).foregroundStyle(PublicTone.muted).lineLimit(1)
                        }
                        Spacer(minLength: 0)
                    }
                    ActionButton(
                        type: .Secondary,
                        label: ctaLabel,
                        scale: scale,
                        widthPx: 326,
                        action: onCta
                    ) {
                        PublicRasterImage(asset: .joystick)
                    }
                }
                .padding(.horizontal, 16 * scale)
                .padding(.top, (badge ? 36 : 16) * scale)
                .padding(.bottom, 16 * scale)
                if badge {
                    HStack(spacing: 6 * scale) {
                        Circle().fill(PublicTone.white).frame(width: 8 * scale, height: 8 * scale)
                        if !badgeLabel.isEmpty {
                            Text(badgeLabel).font(qlutchFont("NotoSansSC-ExtraBold", 11 * scale)).foregroundStyle(PublicTone.white)
                        }
                    }
                    .padding(.leading, 10 * scale)
                    .padding(.trailing, 14 * scale)
                    .frame(height: 28 * scale)
                    .background(PublicTone.brand, in: UnevenRoundedRectangle(topLeadingRadius: 0, bottomLeadingRadius: 0, bottomTrailingRadius: 16 * scale, topTrailingRadius: 16 * scale))
                }
            }
            if progress {
                GeometryReader { geo in
                    ZStack(alignment: .leading) {
                        PublicTone.progressTrack
                        PublicTone.brand.frame(width: geo.size.width * min(1, max(0, progressValue)))
                    }
                }
                .frame(height: 6 * scale)
            }
        }
        .frame(width: 358 * scale)
        .background(PublicTone.white, in: RoundedRectangle(cornerRadius: 24 * scale))
        .shadow(color: Color(red: 20 / 255, green: 28 / 255, blue: 48 / 255).opacity(0.08), radius: 8 * scale, y: 4 * scale)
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
                Circle().fill(PublicTone.ghost).frame(width: 96 * scale, height: 96 * scale)
                PublicRasterImage(asset: art).frame(width: 72 * scale, height: 72 * scale)
            }
            Text(title).font(qlutchFont("NotoSansSC-ExtraBold", 28 * scale)).foregroundStyle(PublicTone.ink).multilineTextAlignment(.center)
            Text(subtitle).font(qlutchFont("NotoSansSC-Regular", 15 * scale)).foregroundStyle(PublicTone.muted).multilineTextAlignment(.center)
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
                    Text(title).font(qlutchFont("NotoSansSC-ExtraBold", 14 * scale)).foregroundStyle(PublicTone.ink).lineLimit(1)
                    Text(meta).font(qlutchFont("NotoSansSC-Regular", 12 * scale)).foregroundStyle(PublicTone.muted).lineLimit(1)
                }
                Spacer(minLength: 0)
            }
            .padding(.leading, 12 * scale)
            .padding(.trailing, 16 * scale)
            .frame(width: 280 * scale, height: 80 * scale)
            .background(PublicTone.white, in: RoundedRectangle(cornerRadius: 22 * scale))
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
                    Text(title).font(qlutchFont("NotoSansSC-ExtraBold", 14 * scale)).foregroundStyle(PublicTone.ink).lineLimit(1)
                    Text(meta).font(qlutchFont("NotoSansSC-Regular", 12 * scale)).foregroundStyle(PublicTone.muted).lineLimit(1)
                }
                Spacer(minLength: 0)
            }
            .padding(.leading, 14 * scale)
            .padding(.trailing, 16 * scale)
            .frame(width: 358 * scale, height: 68 * scale)
            .background(PublicTone.white, in: RoundedRectangle(cornerRadius: 22 * scale))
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
                    .background(PublicTone.ghost, in: Circle())
                VStack(alignment: .leading, spacing: 2 * scale) {
                    Text(title)
                        .font(qlutchFont("NotoSansSC-ExtraBold", 16 * scale))
                        .foregroundStyle(PublicTone.ink)
                        .lineLimit(1)
                        .frame(height: 22 * scale, alignment: .center)
                    if kind == .ChevronSub, let subtitle, !subtitle.isEmpty {
                        Text(subtitle).font(qlutchFont("NotoSansSC-Regular", 12 * scale)).foregroundStyle(PublicTone.muted).lineLimit(1)
                    }
                }
                Spacer(minLength: 0)
                if showChevron {
                    PublicIconMark(icon: .Chevron, tint: PublicTone.ink.opacity(0.5)).frame(width: 16 * scale, height: 16 * scale)
                }
            }
            .padding(.horizontal, 16 * scale)
            .padding(.vertical, 14 * scale)
            .frame(maxWidth: matchParentWidth ? .infinity : nil)
            .frame(width: matchParentWidth ? nil : 358 * scale)
            .background(PublicTone.white)
            .overlay(Rectangle().strokeBorder(PublicTone.line, lineWidth: 1 * scale))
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
                .font(qlutchFont("NotoSansSC-ExtraBold", 17 * scale))
                .foregroundStyle(PublicTone.ink)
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
                .font(qlutchFont("NotoSansSC-ExtraBold", (selfRow ? 16 : 15) * scale))
                .foregroundStyle(PublicTone.ink)
                .lineLimit(1)
            Spacer(minLength: 0)
            Text(experience)
                .font(qlutchFont("NotoSansSC-ExtraBold", 13 * scale))
                .foregroundStyle(selfRow ? PublicTone.white : PublicTone.xpInk)
                .padding(.horizontal, (selfRow ? 12 : 10) * scale)
                .frame(height: (selfRow ? 28 : 26) * scale)
                .background(selfRow ? PublicTone.brand : PublicTone.xpWash, in: Capsule())
        }
        .padding(.horizontal, 16 * scale)
        .frame(width: 358 * scale, height: (selfRow ? 64 : 52) * scale)
        .background(selfRow ? PublicTone.xpWash : PublicTone.white)
        .contentShape(Rectangle())
        .onTapGesture { onClick?() }
    }

    @ViewBuilder private var mark: some View {
        switch kind {
        case .Medal1: MedalMark(outer: Color(red: 244 / 255, green: 196 / 255, blue: 48 / 255), inner: Color(red: 255 / 255, green: 229 / 255, blue: 138 / 255))
        case .Medal2: MedalMark(outer: Color(red: 197 / 255, green: 204 / 255, blue: 214 / 255), inner: Color(red: 232 / 255, green: 237 / 255, blue: 243 / 255))
        case .Medal3: MedalMark(outer: Color(red: 212 / 255, green: 146 / 255, blue: 74 / 255), inner: Color(red: 240 / 255, green: 192 / 255, blue: 138 / 255))
        case .Rank, .Me:
            Text(rankLabel).font(qlutchFont("NotoSansSC-ExtraBold", 16 * scale)).foregroundStyle(PublicTone.muted)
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
            VStack(alignment: .leading, spacing: 8 * scale) {
                wordmark().frame(width: 111 * scale, height: 28 * scale, alignment: .leading)
                ForEach(Array(items.enumerated()), id: \.offset) { _, entry in
                    row(entry)
                }
                HStack(spacing: 8 * scale) {
                    Text(historyTitle)
                        .font(qlutchFont("NotoSansSC-ExtraBold", 16 * scale))
                        .foregroundStyle(PublicTone.ink)
                        .fixedSize(horizontal: true, vertical: false)
                    CircleIconButton(style: .Ghost, scale: scale, action: onSearch) {
                        CircleIconMark(kind: .Search)
                    }
                    Spacer(minLength: 0)
                }
                .padding(.top, 8 * scale)
                ForEach(Array(history.enumerated()), id: \.offset) { _, entry in
                    row(entry)
                }
                Spacer(minLength: 0)
                HStack(spacing: 0) {
                    HStack(spacing: 8 * scale) {
                        avatar().frame(width: 28 * scale, height: 28 * scale).clipShape(Circle()).layoutPriority(1)
                        Text(accountName)
                            .font(qlutchFont("NotoSansSC-ExtraBold", 14 * scale))
                            .foregroundStyle(PublicTone.ink)
                            .lineLimit(1)
                    }
                    .padding(.leading, 8 * scale)
                    .padding(.trailing, 14 * scale)
                    .padding(.vertical, 8 * scale)
                    .background(PublicTone.white, in: RoundedRectangle(cornerRadius: 22 * scale))
                    .overlay(RoundedRectangle(cornerRadius: 22 * scale).strokeBorder(PublicTone.line, lineWidth: 1.5 * scale))
                    .shadow(color: PublicTone.navy.opacity(0.08), radius: 12 * scale, x: 0, y: 4 * scale)
                    .layoutPriority(1)
                    Spacer(minLength: 0)
                }
            }
            .padding(.leading, 16 * scale)
            .padding(.trailing, 12 * scale)
            .padding(.top, 20 * scale + insets.top)
            .padding(.bottom, 20 * scale + insets.bottom)
            .frame(width: 300 * scale, alignment: .topLeading)
            .frame(maxHeight: .infinity, alignment: .top)
            .background(PublicTone.white)
            .shadow(color: PublicTone.navy.opacity(0.16), radius: 24 * scale, x: 8 * scale, y: 0)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .ignoresSafeArea()
    }

    private func row(_ entry: SidebarEntry) -> some View {
        PublicListRow(
            kind: (entry.subtitle ?? "").isEmpty ? .Chevron : .ChevronSub,
            title: entry.title,
            subtitle: entry.subtitle,
            matchParentWidth: true,
            scale: scale,
            onClick: entry.onClick
        ) {
            entry.icon
        }
    }
}

@MainActor private func keyWindowSafeInsets() -> UIEdgeInsets {
    let scenes = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
    let window = scenes.flatMap(\.windows).first(where: \.isKeyWindow)
    return window?.safeAreaInsets ?? .zero
}
