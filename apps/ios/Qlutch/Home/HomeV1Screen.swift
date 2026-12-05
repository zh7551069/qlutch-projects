import SwiftUI
import UIKit

/// New home for Bridge frame 859:2, excluding the bottom tab.
/// One scale: min(contentWidth, 430) / 390, computed once and passed down.
/// The compare bar sits above this page and is not part of the 390 frame.
struct HomeEditionSwitch: View {
    let accessToken: String
    var onDrawerChange: (Bool) -> Void = { _ in }
    var onImportChange: (Bool) -> Void = { _ in }
    var onSchoolChange: (Bool) -> Void = { _ in }
    var onBeginLearn: () -> Void = {}
    @AppStorage(HomeEdition.storageKey) private var edition = HomeEdition.v1

    var body: some View {
        VStack(spacing: 0) {
            HomeCompareBar(showsV1: edition != HomeEdition.legacy) {
                edition = edition == HomeEdition.legacy ? HomeEdition.v1 : HomeEdition.legacy
            }
            Group {
                if edition == HomeEdition.legacy {
                    HomeScreen(
                        accessToken: accessToken,
                        onDrawerChange: onDrawerChange,
                        onImportChange: onImportChange,
                        onSchoolChange: onSchoolChange,
                        onBeginLearn: onBeginLearn
                    )
                } else {
                    HomeV1Screen(
                        accessToken: accessToken,
                        onDrawerChange: onDrawerChange,
                        onImportChange: onImportChange,
                        onSchoolChange: onSchoolChange,
                        onBeginLearn: onBeginLearn
                    )
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

private struct HomeCompareBar: View {
    let showsV1: Bool
    let onToggle: () -> Void

    var body: some View {
        let label = showsV1 ? "看老首页" : "看新首页"
        HStack {
            Text("对稿验收")
                .font(.system(size: 12, weight: .medium))
                .foregroundStyle(HomeEdition.mark)
            Spacer()
            Button(action: onToggle) {
                Text(label)
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundStyle(HomeEdition.ground)
                    .padding(.horizontal, 10)
                    .padding(.vertical, 4)
                    .background(HomeEdition.mark, in: Capsule())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(label)
        }
        .padding(.horizontal, 12)
        .frame(height: 36)
        .frame(maxWidth: .infinity)
        .background(HomeEdition.ground)
    }
}

enum HomeEdition {
    static let storageKey = "qlutch.home.edition"
    static let v1 = "v1"
    static let legacy = "legacy"
    static let ground = Color(red: 16 / 255, green: 23 / 255, blue: 42 / 255)
    static let mark = Color(red: 1, green: 200 / 255, blue: 87 / 255)

    static func showsV1(_ stored: String?) -> Bool { stored != legacy }
}

struct HomeV1Screen: View {
    @Environment(\.tabContentWidth) private var tabContentWidth
    @Environment(\.tabSafeBottom) private var tabSafeBottom
    let accessToken: String
    var onDrawerChange: (Bool) -> Void = { _ in }
    var onImportChange: (Bool) -> Void = { _ in }
    var onSchoolChange: (Bool) -> Void = { _ in }
    var onBeginLearn: () -> Void = {}

    @State private var live = HomeRules.unavailable()
    @State private var knownPacks: [KnownPack] = []
    @State private var drawer = false
    @State private var schoolOpen = false
    @State private var notice = ""
    @State private var importEntry: ImportEntry?
    @State private var recording: KnownPack?
    @State private var query = ""

    private var scale: CGFloat { PublicScale.of(tabContentWidth) }
    private var frame: CGFloat { HomeV1Spec.width * scale }

    var body: some View {
        ZStack {
            HomeV1Tone.page.ignoresSafeArea()
            ScrollView(showsIndicators: false) {
                ZStack(alignment: .topLeading) {
                    column
                    fab
                        .offset(x: HomeV1Spec.fabLeft * scale, y: HomeV1Spec.fabTopInContent * scale)
                }
                .frame(width: frame)
                .frame(
                    minHeight: (HomeV1Spec.fabTopInContent + HomeV1Spec.fabSize + 17 + 81.6) * scale + tabSafeBottom,
                    alignment: .top
                )
                .frame(maxWidth: .infinity)
            }
            if drawer { sidebar }
            if let recording {
                RecordPage(
                    accessToken: accessToken,
                    packId: recording.id,
                    packTitle: recording.title,
                    onLeave: { self.recording = nil },
                    onToast: { notice = $0 }
                )
            } else if let importEntry {
                ImportSheetHost(
                    accessToken: accessToken,
                    entry: importEntry,
                    knownPacks: knownPacks,
                    onDismiss: { self.importEntry = nil },
                    onToast: { notice = $0 },
                    onOpenRecording: { id, title in
                        self.recording = KnownPack(id: id, title: title)
                        self.importEntry = nil
                    }
                )
            }
            if schoolOpen {
                SchoolLockedPage(onBack: { setSchool(false) }, onPending: { notice = SchoolBoard.pending })
            }
            if !notice.isEmpty {
                PendingToast(message: notice).onTapGesture { notice = "" }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .task(id: accessToken) { await load() }
        .onChange(of: drawer) { _, open in onDrawerChange(open) }
        .onChange(of: importEntry) { _, entry in onImportChange(entry != nil) }
        .onChange(of: schoolOpen) { _, open in onSchoolChange(open) }
        .onDisappear {
            onDrawerChange(false)
            onImportChange(false)
            onSchoolChange(false)
        }
    }

    private var column: some View {
        let s = scale
        return VStack(spacing: 0) {
            topBand(s)
            gap(9, s)
            hero(s)
            gap(19.2, s)
            learnBand(s)
            quickBand(s)
            if personalEmpty {
                gap(HomeV1Spec.liveGap, s)
                liveEntry(s)
                gap(HomeV1Spec.liveSearchGap, s)
                searchEntry(s)
            } else {
                if !continues.isEmpty {
                    gap(22, s)
                    section("接着学", s) { notice = HomeV1Copy.seeAll }
                    gap(13, s)
                    slideRow(HomeV1Spec.continueRow, HomeV1Spec.continueGap, s) {
                        ForEach(Array(continues.enumerated()), id: \.offset) { _, slide in
                            mediaCard(HomeV1Spec.continueCardW, HomeV1Spec.continueCardH, 16, 50.5, 50.5, 8, 6, slide, s)
                        }
                    }
                }
                gap(continues.isEmpty ? 22.0 : 20.0, s)
                section("好友挑战", s, trailing: false) {}
                gap(20, s)
                challenge(s)
                    .frame(maxWidth: .infinity, alignment: .leading)
                gap(20, s)
                section("学校排行榜", s, trailing: false) {}
                gap(22, s)
                schoolCard(s)
                gap(34, s)
                section("英皇书院的热门卡组", s) { notice = HomeV1Copy.seeAll }
                gap(18, s)
                slideRow(HomeV1Spec.hotRow, HomeV1Spec.hotGap, s) {
                    hotCard("第 5 部分", "40 张卡片", "soki", HomeV1Art.hotFace, HomeV1Tone.blush, 16.1, s)
                    hotCard(HomeV1Spec.hotClippedTitle, HomeV1Spec.hotClippedMeta, "", HomeV1Art.hotFace2, HomeV1Tone.lime, 16.1, s)
                }
                if !packs.isEmpty {
                    gap(15, s)
                    mineHeader(s)
                    gap(16, s)
                    VStack(spacing: 12.4 * s) {
                        ForEach(Array(packs.enumerated()), id: \.offset) { _, pack in
                            mineCard(pack, s)
                        }
                    }
                }
                if !talks.isEmpty {
                    gap(35, s)
                    section("最近聊天", s) { notice = HomeV1Copy.seeAll }
                    gap(11, s)
                    slideRow(HomeV1Spec.recentRow, HomeV1Spec.recentGap, s) {
                        ForEach(Array(talks.enumerated()), id: \.offset) { _, slide in
                            mediaCard(HomeV1Spec.recentCardW, HomeV1Spec.recentCardH, 16, 49.2, 48.6, 8, 6, slide, s)
                        }
                    }
                }
                gap(17, s)
                searchEntry(s)
            }
            gap(17 + 81.6, s)
            Color.clear.frame(height: tabSafeBottom)
        }
        .frame(width: frame)
    }

    private var continues: [HomeV1Slide] {
        live.continues.map { HomeV1Slide(title: $0.title, meta: $0.activity, image: HomeV1Art.cover) }
    }

    private var talks: [HomeV1Slide] {
        live.talks.map { HomeV1Slide(title: $0.title, meta: $0.whenLabel, image: HomeV1Art.chat) }
    }

    private var packs: [HomeV1Pack] {
        live.packs.enumerated().map { index, pack in
            HomeV1Pack(title: pack.title, meta: pack.points, bar: index % 2 == 0 ? HomeV1Tone.lime : HomeV1Tone.indigo)
        }
    }

    private var personalEmpty: Bool {
        HomeV1Spec.personalEmpty(continues: continues.count, packs: packs.count, talks: talks.count)
    }

    private var coins: String {
        live.origin == HomeRules.originServer && live.coins != HomeRules.placeholder ? live.coins : HomeV1Spec.coinPlaceholder
    }

    private func gap(_ px: CGFloat, _ s: CGFloat) -> some View {
        Color.clear.frame(height: px * s)
    }

    private func topBand(_ s: CGFloat) -> some View {
        HStack(alignment: .top) {
            CircleIconButton(diameter: 40.2, scale: s, showEdge: false, iconSize: 15, action: { setDrawer(true) }) {
                PublicIconMark(icon: .Menu, tint: HomeV1Tone.inkSoft)
            }
            Spacer()
            HStack(spacing: 8 * s) {
                statChip(coins, HomeV1Art.coin, 28, 23, s)
                statChip(HomeV1Spec.streakPlaceholder, HomeV1Art.flame, 19, 22, s)
                statChip(HomeV1Spec.liveLabel, HomeV1Art.joystick, 28, 28, s, crop: true)
            }
        }
        .padding(.horizontal, HomeV1Spec.pad * s)
        .padding(.top, 7.9 * s)
        .frame(height: 75 * s, alignment: .top)
    }

    private func statChip(_ value: String, _ image: String, _ w: CGFloat, _ h: CGFloat, _ s: CGFloat, crop: Bool = false) -> some View {
        HStack(spacing: 6 * s) {
            HomeV1Image(name: image, crop: crop).frame(width: w * s, height: h * s)
            Text(value).font(qlutchFont("NotoSansSC-SemiBold", 16 * s)).foregroundStyle(HomeV1Tone.ink).lineLimit(1)
        }
        .padding(.leading, 10 * s)
        .padding(.trailing, 14 * s)
        .frame(height: 40.2 * s)
        .background(Color.white, in: Capsule())
        .shadow(color: HomeV1Tone.shadow, radius: 6 * s, y: 3 * s)
    }

    /// Legacy study slot: design width 358, then this page's scale once.
    private func hero(_ s: CGFloat) -> some View {
        StudyFloat(slotWidth: HomeRules.studySlotWidth * Double(s))
    }

    private func learnBand(_ s: CGFloat) -> some View {
        HStack(spacing: HomeV1Spec.learnGap * s) {
            CircleIconButton(scale: s, showEdge: false, iconSize: HomeV1Spec.plusIcon, action: { importEntry = .plus }) {
                HomeImportPlusMark()
            }
            .accessibilityLabel("+")
            SearchCapsule(
                text: query,
                placeholder: "我想学…",
                onChange: { query = $0 },
                onClear: { query = "" },
                showClear: !query.isEmpty,
                scale: s,
                widthPx: HomeV1Spec.learnCapsuleWidth(),
                showEdge: false,
                onDone: { notice = HomeV1Copy.learn }
            )
        }
        .padding(.horizontal, HomeV1Spec.pad * s)
        .frame(height: 77 * s)
    }

    private func quickBand(_ s: CGFloat) -> some View {
        let width = HomeV1Spec.quickWidth()
        return HStack(spacing: HomeV1Spec.learnGap * s) {
            quick("文件", .file, .File, width, s)
            quick("照片", .photo, .Photo, width, s)
            quick("更多", .more, .More, width, s)
        }
        .padding(.horizontal, HomeV1Spec.pad * s)
        .frame(height: 66 * s)
    }

    private func quick(_ label: String, _ entry: ImportEntry, _ icon: HomeQuickIcon, _ width: CGFloat, _ s: CGFloat) -> some View {
        ActionButton(
            type: .Secondary,
            label: label,
            scale: s,
            widthPx: width,
            showEdge: false,
            iconSize: HomeV1Spec.quickIcon,
            heightPx: HomeV1Spec.quickHeight,
            action: { importEntry = entry }
        ) {
            HomeQuickIconMark(kind: icon)
        }
    }

    private func section(_ title: String, _ s: CGFloat, trailing: Bool = true, action: @escaping () -> Void) -> some View {
        HStack {
            Text(title).font(qlutchFont("NotoSansSC-SemiBold", 18 * s)).foregroundStyle(HomeV1Tone.ink).lineLimit(1)
            Spacer(minLength: 8)
            if trailing {
                Button(action: action) {
                    Text("查看全部").font(qlutchFont("NotoSansSC-Medium", 15 * s)).foregroundStyle(HomeV1Tone.seeAll)
                }
                .buttonStyle(.plain)
            }
        }
        .padding(.horizontal, HomeV1Spec.pad * s)
        .frame(height: 22 * s)
    }

    private func mineHeader(_ s: CGFloat) -> some View {
        HStack {
            Text("我的卡组").font(qlutchFont("NotoSansSC-SemiBold", 18 * s)).foregroundStyle(HomeV1Tone.ink)
            Spacer()
            Button(action: { importEntry = .packPlus }) {
                PhosphorMark(icon: .plus, tint: HomeV1Tone.ink)
                    .frame(width: HomeV1Spec.deckPlus * s, height: HomeV1Spec.deckPlus * s)
            }
            .buttonStyle(.plain)
        }
        .padding(.horizontal, HomeV1Spec.pad * s)
        .frame(height: 22 * s)
    }

    private func slideRow<Content: View>(_ height: CGFloat, _ gap: CGFloat, _ s: CGFloat, @ViewBuilder content: () -> Content) -> some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(alignment: .center, spacing: gap * s) {
                content()
            }
            .padding(.leading, HomeV1Spec.pad * s)
            .frame(maxHeight: .infinity)
        }
        .frame(height: height * s)
        .clipped()
    }

    private func mediaCard(_ w: CGFloat, _ h: CGFloat, _ pad: CGFloat, _ imageW: CGFloat, _ imageH: CGFloat, _ radius: CGFloat, _ textGap: CGFloat, _ slide: HomeV1Slide, _ s: CGFloat) -> some View {
        HStack(spacing: 14 * s) {
            HomeV1Image(name: slide.image)
                .frame(width: imageW * s, height: imageH * s)
                .clipShape(RoundedRectangle(cornerRadius: radius * s))
            if !slide.title.isEmpty || !slide.meta.isEmpty {
                VStack(alignment: .leading, spacing: textGap * s) {
                    if !slide.title.isEmpty {
                        Text(slide.title).font(qlutchFont("NotoSansSC-SemiBold", 16 * s)).foregroundStyle(HomeV1Tone.ink).lineLimit(1)
                    }
                    if !slide.meta.isEmpty {
                        Text(slide.meta).font(qlutchFont("NotoSansSC-Regular", 14 * s)).foregroundStyle(HomeV1Tone.meta).lineLimit(1)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            Spacer(minLength: 0)
        }
        .padding(.horizontal, pad * s)
        .frame(width: w * s, height: h * s)
        .background(Color.white, in: RoundedRectangle(cornerRadius: 16 * s))
        .shadow(color: HomeV1Tone.shadow, radius: 8 * s, y: 3 * s)
    }

    private func challenge(_ s: CGFloat) -> some View {
        ZStack(alignment: .topLeading) {
            VStack(alignment: .leading, spacing: 12 * s) {
                HStack(spacing: 9.3 * s) {
                    HomeV1Image(name: HomeV1Art.squirrel, crop: true)
                        .frame(width: HomeV1Spec.avatar * s, height: HomeV1Spec.avatar * s)
                        .clipShape(Circle())
                    VStack(alignment: .leading, spacing: 2 * s) {
                        Text("Kin-Ho").font(qlutchFont("NotoSansSC-SemiBold", 16 * s)).foregroundStyle(HomeV1Tone.ink).lineLimit(1)
                        Text("金字塔原理").font(qlutchFont("NotoSansSC-Regular", 14 * s)).foregroundStyle(HomeV1Tone.meta).lineLimit(1)
                    }
                    Spacer(minLength: 0)
                }
                ActionButton(
                    type: .Secondary,
                    label: "加入游戏",
                    scale: s,
                    widthPx: HomeV1Spec.challengeW - HomeV1Spec.pad * 2,
                    showEdge: true,
                    iconSize: 24,
                    heightPx: 40.24,
                    action: { notice = HomeV1Copy.join }
                ) {
                    HomeV1Image(name: HomeV1Art.joystick, crop: true)
                }
            }
            .padding(.horizontal, HomeV1Spec.pad * s)
            .padding(.top, HomeV1Spec.challengePadTop * s)
            .padding(.bottom, 11.96 * s)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            HomeV1Badge().frame(width: HomeV1Spec.badgeW * s, height: HomeV1Spec.badgeH * s)
                .offset(x: 8.04 * s)
        }
        .overlay(alignment: .bottom) {
            ZStack(alignment: .leading) {
                HomeV1Tone.progressTrack
                HomeV1Tone.progressFill.frame(width: HomeV1Spec.progressFill * s)
            }
            .frame(height: HomeV1Spec.progressH * s)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .frame(width: HomeV1Spec.challengeW * s, height: HomeV1Spec.challengeH * s)
        .background(Color.white, in: RoundedRectangle(cornerRadius: 16 * s))
        .clipShape(RoundedRectangle(cornerRadius: 16 * s))
        .shadow(color: HomeV1Tone.shadow, radius: 8 * s, y: 3 * s)
        .padding(.leading, HomeV1Spec.pad * s)
    }

    private func schoolCard(_ s: CGFloat) -> some View {
        Button(action: { setSchool(true) }) {
            HStack(spacing: 14 * s) {
                HomeV1Image(name: HomeV1Art.school)
                    .frame(width: 36 * s, height: 43 * s)
                    .clipShape(RoundedRectangle(cornerRadius: 4 * s))
                VStack(alignment: .leading, spacing: 5 * s) {
                    Text(HomeV1Spec.school).font(qlutchFont("NotoSansSC-SemiBold", 16 * s)).foregroundStyle(HomeV1Tone.ink).lineLimit(1)
                    Text(HomeV1Spec.schoolSub).font(qlutchFont("NotoSansSC-Regular", 14 * s)).foregroundStyle(HomeV1Tone.meta).lineLimit(1)
                }
                Spacer(minLength: 8)
                VStack(alignment: .trailing, spacing: 2 * s) {
                    Text(HomeV1Spec.schoolCount).font(qlutchFont("NotoSansSC-SemiBold", 22 * s)).foregroundStyle(HomeV1Tone.ink)
                    Text(HomeV1Spec.schoolUnit).font(qlutchFont("NotoSansSC-Regular", 12 * s)).foregroundStyle(HomeV1Tone.placeholder)
                }
            }
            .padding(.horizontal, 16 * s)
            .frame(maxWidth: .infinity)
            .frame(height: 90.1 * s)
            .background(Color.white, in: RoundedRectangle(cornerRadius: 16 * s))
            .shadow(color: HomeV1Tone.shadow, radius: 8 * s, y: 3 * s)
        }
        .buttonStyle(.plain)
        .padding(.horizontal, HomeV1Spec.pad * s)
    }

    private func hotCard(_ title: String, _ meta: String, _ author: String, _ face: String, _ bar: Color, _ barWidth: CGFloat, _ s: CGFloat) -> some View {
        let faceSide = author.isEmpty ? 26.0 : 26.3
        return VStack(alignment: .leading, spacing: 6 * s) {
            Text(title).font(qlutchFont("NotoSansSC-SemiBold", 16 * s)).foregroundStyle(HomeV1Tone.ink).lineLimit(1)
            Text(meta).font(qlutchFont("NotoSansSC-Regular", 14 * s)).foregroundStyle(HomeV1Tone.meta).lineLimit(1)
            HStack(spacing: 8 * s) {
                HomeV1Image(name: face).frame(width: faceSide * s, height: faceSide * s).clipShape(Circle())
                if !author.isEmpty {
                    Text(author).font(qlutchFont("NotoSansSC-Regular", 14 * s)).foregroundStyle(HomeV1Tone.meta).lineLimit(1)
                }
            }
        }
        .padding(.leading, 22 * s)
        .padding(.trailing, 16 * s)
        .padding(.top, 18 * s)
        .padding(.bottom, 14 * s)
        .frame(width: HomeV1Spec.hotCardW * s, height: HomeV1Spec.hotCardH * s, alignment: .topLeading)
        .background(alignment: .leading) {
            bar.frame(width: barWidth * s).frame(maxHeight: .infinity)
        }
        .background(Color.white)
        .clipShape(RoundedRectangle(cornerRadius: 16 * s))
        .shadow(color: HomeV1Tone.shadow, radius: 8 * s, y: 3 * s)
    }

    private func mineCard(_ pack: HomeV1Pack, _ s: CGFloat) -> some View {
        HStack(spacing: 8 * s) {
            VStack(alignment: .leading, spacing: 5 * s) {
                Text(pack.title).font(qlutchFont("NotoSansSC-SemiBold", 16 * s)).foregroundStyle(HomeV1Tone.ink).lineLimit(1)
                Text(pack.meta).font(qlutchFont("NotoSansSC-Regular", 14 * s)).foregroundStyle(HomeV1Tone.meta).lineLimit(1)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            VStack(alignment: .trailing) {
                PhosphorMark(icon: .dotsThreeVertical, tint: HomeV1Tone.ink)
                    .frame(width: HomeV1Spec.overflowSlot * s, height: HomeV1Spec.overflowSlot * s)
                Spacer(minLength: 0)
                HomeV1Crystal().frame(width: 26 * s, height: 26 * s)
            }
            .padding(.top, 13 * s)
            .padding(.bottom, 8 * s)
            .frame(maxHeight: .infinity, alignment: .trailing)
        }
        .padding(.leading, 22 * s)
        .padding(.trailing, 14 * s)
        .frame(maxWidth: .infinity)
        .frame(height: 76.1 * s)
        .background(alignment: .leading) {
            pack.bar.frame(width: 16.4 * s).frame(maxHeight: .infinity)
        }
        .background(Color.white)
        .clipShape(RoundedRectangle(cornerRadius: 16 * s))
        .shadow(color: HomeV1Tone.shadow, radius: 8 * s, y: 3 * s)
        .padding(.horizontal, HomeV1Spec.pad * s)
    }

    private func liveEntry(_ s: CGFloat) -> some View {
        Button(action: { notice = HomeV1Copy.join }) {
            HStack(spacing: 12 * s) {
                HomeV1Image(name: HomeV1Art.joystick, crop: true)
                    .frame(width: 40 * s, height: 40 * s)
                VStack(alignment: .leading, spacing: 6 * s) {
                    Text(HomeV1Spec.liveTitle)
                        .font(qlutchFont("NotoSansSC-SemiBold", 17 * s))
                        .foregroundStyle(Color(red: 16 / 255, green: 21 / 255, blue: 43 / 255))
                        .lineLimit(1)
                    HStack(spacing: 6 * s) {
                        Circle()
                            .fill(Color(red: 23 / 255, green: 163 / 255, blue: 76 / 255))
                            .frame(width: 8 * s, height: 8 * s)
                        Text(HomeV1Spec.livePlayers)
                            .font(qlutchFont("NotoSansSC-Medium", 14 * s))
                            .foregroundStyle(Color(red: 108 / 255, green: 117 / 255, blue: 128 / 255))
                            .lineLimit(1)
                    }
                }
                Spacer(minLength: 0)
            }
            .padding(.horizontal, 16 * s)
            .padding(.vertical, 12 * s)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Color.white, in: RoundedRectangle(cornerRadius: 16 * s))
            .shadow(color: HomeV1Tone.shadow, radius: 10 * s, y: 3 * s)
        }
        .buttonStyle(.plain)
        .padding(.horizontal, 16 * s)
    }

    private func searchEntry(_ s: CGFloat) -> some View {
        Button(action: { notice = HomeV1Copy.search }) {
            HStack(spacing: 10 * s) {
                HomeV1Image(name: HomeV1Art.globe)
                    .frame(width: 22.9 * s, height: 22.6 * s)
                    .clipShape(RoundedRectangle(cornerRadius: 11.45 * s))
                Text("搜索 50 亿张闪卡").font(qlutchFont("NotoSansSC-Medium", 15 * s)).foregroundStyle(HomeV1Tone.inkSoft).lineLimit(1)
            }
            .padding(.leading, 16 * s)
            .padding(.trailing, 18 * s)
            .frame(width: 256 * s, height: 40.2 * s)
            .background(Color.white, in: Capsule())
            .shadow(color: HomeV1Tone.shadow, radius: 8 * s, y: 3 * s)
        }
        .buttonStyle(.plain)
    }

    private var fab: some View {
        Button(action: onBeginLearn) {
            HomeV1Image(name: HomeV1Art.fab)
                .frame(width: 46 * scale, height: 34 * scale)
                .frame(width: HomeV1Spec.fabSize * scale, height: HomeV1Spec.fabSize * scale)
                .background(HomeV1Tone.fab, in: Circle())
                .shadow(color: HomeV1Tone.shadow, radius: 8 * scale, y: 3 * scale)
        }
        .buttonStyle(.plain)
        .accessibilityLabel("开始学习")
    }

    private var sidebar: some View {
        PublicSidebar(
            accountName: live.userLabel,
            scale: scale,
            onSearch: { notice = HomeV1Copy.search },
            onClose: { setDrawer(false) },
            items: [
                SidebarEntry(title: "邀请好友", subtitle: "把 Qlutch 推荐给同学或同事", onClick: { notice = "邀请好友只留入口，分享链路不在本包"; setDrawer(false) }, icon: AnyView(PublicIconMark(icon: .People))),
                SidebarEntry(title: "设置", onClick: { notice = "设置入口已留，设置页不在本包"; setDrawer(false) }, icon: AnyView(PublicIconMark(icon: .Settings))),
            ],
            historyTitle: "历史",
            history: [
                SidebarEntry(title: "错题复习", subtitle: "逐步讲解", onClick: { notice = "错题复习入口已留"; setDrawer(false) }, icon: AnyView(PublicIconMark(icon: .Note))),
                SidebarEntry(title: "最近对话", subtitle: "对话", onClick: { notice = "最近对话入口已留"; setDrawer(false) }, icon: AnyView(PublicIconMark(icon: .Message))),
            ]
        ) {
            HomeAsset(name: HomeArt.sidebarAvatar, crop: true)
        } wordmark: {
            PublicRasterImage(asset: .wordmark)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    private func setDrawer(_ open: Bool) {
        drawer = open
        onDrawerChange(open)
    }

    private func setSchool(_ open: Bool) {
        schoolOpen = open
        onSchoolChange(open)
    }

    private func load() async {
        guard !accessToken.isEmpty else {
            live = HomeRules.unavailable()
            return
        }
        do {
            let result = try await QlutchClient(baseURL: ApiConfig.baseURL).getHome(bearer: accessToken)
            if result.statusCode == 200 {
                live = HomeRules.fromSnapshot(result.body)
                knownPacks = result.body.knowledge_packs.items.map {
                    KnownPack(id: $0.pack_id, title: $0.title.isEmpty ? "未命名知识包" : $0.title)
                }
            } else {
                live = HomeRules.unavailable()
                knownPacks = []
            }
        } catch {
            live = HomeRules.unavailable()
        }
    }
}

private struct HomeV1Slide {
    var title: String
    var meta: String
    var image: String
}

private struct HomeV1Pack {
    var title: String
    var meta: String
    var bar: Color
}

private enum HomeV1Copy {
    static let seeAll = "查看全部只留入口，落地页不在本包"
    static let learn = "我想学入口已留，搜索结果页不在本包"
    static let search = "搜索入口已留，结果页不在本包"
    static let join = "加入游戏只留入口，对局不在本包"
}

enum HomeV1Spec {
    static let width: CGFloat = 390
    static let status: CGFloat = 54.5
    static let fabTopInFrame: CGFloat = 1103.4
    static let fabTopInContent: CGFloat = fabTopInFrame - status
    static let fabSize: CGFloat = 63.76
    static let fabLeft: CGFloat = 302
    static let pad: CGFloat = 16.1
    static let learnGap: CGFloat = 8.05
    static let learnCircle: CGFloat = 40
    static let quickHeight: CGFloat = 42
    static let quickIcon: CGFloat = 18
    static let plusIcon: CGFloat = 20
    static let continueCardW: CGFloat = 291.3
    static let continueCardH: CGFloat = 82.6
    static let continueRow: CGFloat = 102
    static let continueGap: CGFloat = 8.7
    static let hotCardW: CGFloat = 289.4
    static let hotCardH: CGFloat = 110.5
    static let hotRow: CGFloat = 128
    static let hotGap: CGFloat = 8
    static let recentCardW: CGFloat = 291.6
    static let recentCardH: CGFloat = 92.6
    static let recentRow: CGFloat = 111
    static let recentGap: CGFloat = 8
    static let challengeW: CGFloat = 292
    static let challengeH: CGFloat = 139
    static let challengeRow: CGFloat = 138.7
    static let challengePadTop: CGFloat = 24.42
    static let badgeH: CGFloat = 20.12
    static let badgeW: CGFloat = 65
    static let avatar: CGFloat = 50.1
    static let progressH: CGFloat = 3.7
    static let progressFill: CGFloat = 62.21
    static let badgeToAvatar: CGFloat = challengePadTop - badgeH
    static let school = "英皇书院"
    static let schoolSub = "看看你排第几"
    static let schoolCount = "854"
    static let schoolUnit = "位同学"
    static let hotClippedTitle = "All pa"
    static let hotClippedMeta = "1,090 张"
    static let coinPlaceholder = "796"
    static let streakPlaceholder = "0"
    static let liveLabel = "直播"
    static let liveTitle = "玩 Qlutch Live"
    static let livePlayers = "10,880,155 位玩家"
    static let liveGap: CGFloat = 41
    static let liveSearchGap: CGFloat = 23
    static let overflowSlot: CGFloat = 16
    static let deckPlus: CGFloat = 17

    /// 接着学、我的卡组、最近聊天 are the only personal modules.
    static func personalEmpty(continues: Int, packs: Int, talks: Int) -> Bool {
        continues == 0 && packs == 0 && talks == 0
    }

    static func learnCapsuleWidth() -> CGFloat { width - pad * 2 - learnCircle - learnGap }
    static func quickWidth() -> CGFloat { (width - pad * 2 - learnGap * 2) / 3 }
    static func visibleRemainder(row: CGFloat, inset: CGFloat, card: CGFloat, gap: CGFloat) -> CGFloat {
        row - inset - card - gap
    }
}

enum HomeV1Art {
    static let coin = "cbd2034f4718fbd4326aa1ee4db4ce233e27c4b1"
    static let flame = "da15ffe422e5587ee353d5d12b8529eaec0f18ad"
    static let joystick = "3bca0c12ba8e9ac14cd1b9e2518ab589e3ad942a"
    static let cover = "d9664dfee83cc57631fbb0ce0d130ec20f6b217b"
    static let squirrel = "f10a009e021f6567ad7beb7946a135882c8284cf"
    static let school = "e9779181e16d5720f4bf3aecffe5de2097cb449a"
    static let hotFace = "5c407ad6ea86da78b7af47796e9395bd4a9e494b"
    static let hotFace2 = "03d14870e98db76f6bcd5c5210e19df6524cd6dc"
    static let chat = "5f2a00d9bd73c939d33a10c13c94a9c3666f85bb"
    static let globe = "f6f91de673eb5000e175a8e396cb378e56f51db6"
    static let fab = "98076e3933de467e30f47c7a3d7e77fc1f3e96c1"
}

private enum HomeV1Tone {
    static let page = Color(red: 242 / 255, green: 245 / 255, blue: 247 / 255)
    static let ink = Color(red: 18 / 255, green: 23 / 255, blue: 39 / 255)
    static let inkSoft = Color(red: 19 / 255, green: 23 / 255, blue: 35 / 255)
    static let meta = Color(red: 60 / 255, green: 67 / 255, blue: 76 / 255)
    static let seeAll = Color(red: 22 / 255, green: 25 / 255, blue: 37 / 255)
    static let placeholder = Color(red: 106 / 255, green: 116 / 255, blue: 131 / 255)
    static let shadow = Color(red: 18 / 255, green: 23 / 255, blue: 39 / 255).opacity(0.10)
    static let lime = Color(red: 163 / 255, green: 230 / 255, blue: 54 / 255)
    static let indigo = Color(red: 129 / 255, green: 140 / 255, blue: 248 / 255)
    static let blush = Color(red: 254 / 255, green: 230 / 255, blue: 246 / 255)
    static let progressTrack = Color(red: 236 / 255, green: 234 / 255, blue: 255 / 255)
    static let progressFill = Color(red: 124 / 255, green: 58 / 255, blue: 241 / 255)
    static let badge = Color(red: 123 / 255, green: 59 / 255, blue: 234 / 255)
    static let fab = Color(red: 16 / 255, green: 23 / 255, blue: 42 / 255)
}

private struct HomeV1Image: View {
    let name: String
    var crop = false
    var body: some View {
        if let image = HomeV1Assets.image(name) {
            Image(uiImage: image).resizable().aspectRatio(contentMode: crop ? .fill : .fit)
        } else {
            RoundedRectangle(cornerRadius: 8).fill(HomeV1Tone.progressTrack)
        }
    }
}

private enum HomeV1Assets {
    static func image(_ name: String) -> UIImage? {
        if let url = Bundle.main.url(forResource: name, withExtension: "png", subdirectory: "HomeV1Assets") {
            return UIImage(contentsOfFile: url.path)
        }
        return nil
    }
}

private struct HomeV1Badge: View {
    var body: some View {
        GeometryReader { geo in
            let path = v1DesignPath(HomeV1BadgePath.spec, sx: geo.size.width / HomeV1Spec.badgeW, sy: geo.size.height / HomeV1Spec.badgeH)
            ZStack(alignment: .topLeading) {
                path.fill(HomeV1Tone.badge)
                HStack(spacing: 6 * geo.size.height / HomeV1Spec.badgeH) {
                    Circle().fill(Color.white).frame(width: 6 * geo.size.width / HomeV1Spec.badgeW, height: 6 * geo.size.height / HomeV1Spec.badgeH)
                    Text("挑战者")
                        .font(qlutchFont("NotoSansSC-SemiBold", 11 * geo.size.height / HomeV1Spec.badgeH))
                        .foregroundStyle(Color.white)
                        .lineLimit(1)
                }
                .padding(.leading, 10 * geo.size.width / HomeV1Spec.badgeW)
                .padding(.top, 3.56 * geo.size.height / HomeV1Spec.badgeH)
            }
        }
    }
}

private enum HomeV1BadgePath {
    static let spec =
        "M14.55 0C6.51 0 0 2.77 0 6.19C0 13.88 6.51 20.12 14.55 20.12H50.5" +
        "C54.3456 20.12 58.0338 18.5923 60.753 15.873C63.4723 13.1538 65 9.46564 65 5.62V0H14.55Z"
}

private struct HomeV1Crystal: View {
    var body: some View {
        Canvas { context, size in
            let unit = size.width / 26
            draw(&context, unit, 0.73, 0.1, 24.54, 25.8, 25, 26, HomeV1CrystalPath.track, HomeV1Tone.crystalTrack, 1)
            draw(&context, unit, 3.16, 2.65, 19.69, 20.7, 20, 21, HomeV1CrystalPath.inner, HomeV1Tone.crystalInner, 1)
            draw(&context, unit, 13, 0.1, 12.27, 24.57, 13, 25, HomeV1CrystalPath.fill, HomeV1Tone.crystalFill, 1)
            draw(&context, unit, 13, 2.85, 9.65, 19.33, 10, 20, HomeV1CrystalPath.shade, Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255).opacity(0.14), 1)
        }
    }

    private func draw(_ context: inout GraphicsContext, _ unit: CGFloat, _ left: CGFloat, _ top: CGFloat, _ width: CGFloat, _ height: CGFloat, _ viewW: CGFloat, _ viewH: CGFloat, _ spec: String, _ color: Color, _ alpha: CGFloat) {
        let path = v1DesignPath(spec, sx: unit * width / viewW, sy: unit * height / viewH)
            .applying(CGAffineTransform(translationX: left * unit, y: top * unit))
        context.fill(path, with: .color(color.opacity(alpha)), style: FillStyle(eoFill: true))
    }
}

private enum HomeV1CrystalPath {
    static let track =
        "M12.269 0L19.851 2.464L24.538 8.914V16.886L19.851 23.336L12.269 25.8L4.687 23.336L0 16.886V8.914L4.687 2.464L12.269 0Z" +
        "M12.269 5.3L16.736 6.751L19.497 10.551V15.249L16.736 19.049L12.269 20.5L7.802 19.049L5.041 15.249V10.551L7.802 6.751L12.269 5.3Z"
    static let inner =
        "M9.843 0L15.927 1.977L19.686 7.152V13.548L15.927 18.723L9.843 20.7L3.759 18.723L0 13.548V7.152L3.759 1.977L9.843 0Z" +
        "M9.843 2.75L14.31 4.201L17.071 8.001V12.699L14.31 16.499L9.843 17.95L5.376 16.499L2.615 12.699V8.001L5.376 4.201L9.843 2.75Z"
    static let fill =
        "M0 0L7.582 2.464L12.269 8.914V16.886L7.582 23.336L3.791 24.568L2.234 19.774L4.467 19.049L7.228 15.249V10.551L4.467 6.751L0 5.3V0Z"
    static let shade =
        "M0 0L5.966 1.938L9.653 7.013V13.287L5.966 18.362L2.983 19.331L2.234 17.024L4.467 16.299L7.228 12.499V7.801L4.467 4.001L0 2.55V0Z"
}

private extension HomeV1Tone {
    static let crystalTrack = Color(red: 228 / 255, green: 232 / 255, blue: 245 / 255)
    static let crystalInner = Color(red: 244 / 255, green: 246 / 255, blue: 251 / 255)
    static let crystalFill = Color(red: 32 / 255, green: 196 / 255, blue: 92 / 255)
}

private func v1DesignPath(_ spec: String, sx: CGFloat, sy: CGFloat) -> Path {
    var path = Path()
    let tokens = v1PathTokens(spec)
    var index = 0
    var cx: CGFloat = 0
    var cy: CGFloat = 0
    var startX: CGFloat = 0
    var startY: CGFloat = 0
    func number() -> CGFloat {
        let value = CGFloat(Double(tokens[index]) ?? 0)
        index += 1
        return value
    }
    while index < tokens.count {
        let command = tokens[index]
        index += 1
        switch command {
        case "M":
            cx = number() * sx
            cy = number() * sy
            startX = cx
            startY = cy
            path.move(to: CGPoint(x: cx, y: cy))
        case "L":
            cx = number() * sx
            cy = number() * sy
            path.addLine(to: CGPoint(x: cx, y: cy))
        case "H":
            cx = number() * sx
            path.addLine(to: CGPoint(x: cx, y: cy))
        case "V":
            cy = number() * sy
            path.addLine(to: CGPoint(x: cx, y: cy))
        case "C":
            let x1 = number() * sx
            let y1 = number() * sy
            let x2 = number() * sx
            let y2 = number() * sy
            let x = number() * sx
            let y = number() * sy
            path.addCurve(to: CGPoint(x: x, y: y), control1: CGPoint(x: x1, y: y1), control2: CGPoint(x: x2, y: y2))
            cx = x
            cy = y
        case "Z":
            path.closeSubpath()
            cx = startX
            cy = startY
        default:
            break
        }
    }
    return path
}

private func v1PathTokens(_ spec: String) -> [String] {
    var out: [String] = []
    var number = ""
    func flush() {
        if !number.isEmpty {
            out.append(number)
            number = ""
        }
    }
    for ch in spec {
        if ch == " " || ch == "," || ch == "\n" {
            flush()
        } else if "MLHVZCQ".contains(ch) {
            flush()
            out.append(String(ch))
        } else if ch == "-" {
            if number.isEmpty {
                number.append(ch)
            } else {
                flush()
                number.append(ch)
            }
        } else {
            number.append(ch)
        }
    }
    flush()
    return out
}
