import SwiftUI
import UIKit

/// New home for Bridge frame 859:2, excluding the bottom tab.
/// One scale: min(contentWidth, 430) / 390, computed once and passed down.
struct HomeV1Screen: View {
    @Environment(\.tabContentWidth) private var tabContentWidth
    @Environment(\.tabSafeBottom) private var tabSafeBottom
    let accessToken: String
    var onDrawerChange: (Bool) -> Void = { _ in }
    var onImportChange: (Bool) -> Void = { _ in }
    var onSchoolChange: (Bool) -> Void = { _ in }
    var onBeginLearn: () -> Void
    var onOpenStreakCalendar: () -> Void = {}
    var onOpenShop: () -> Void
    var onOpenLive: () -> Void = {}
    var onOpenPack: (String) -> Void = { _ in }
    var onContinuePractice: (String) -> Void = { _ in }
    var onContinueCourse: (String, String, String) -> Void = { _, _, _ in }
    var onOpenChatSession: (String) -> Void = { _ in }
    var onOpenSettings: () -> Void = {}
    /// 外部（首页右下「选择课程」弹框选了来源）请求打开导入弹层：落到已有的 ImportSheetHost 入口。
    var pendingImport: ImportEntry? = nil
    var onPendingImportConsumed: () -> Void = {}
    /// 壳层用 HomeV1FloatingButton 把圆钮画在底部 Tab 渐变遮罩之上时传 false，页面内不再重复画。
    var showFab = true
    /// 录音页打开时上报壳层，让提到壳层的首页圆钮隐藏（不再盖在录音页上）。
    var onRecordingChange: (Bool) -> Void = { _ in }
    var expandResetToken: Int = 0

    @ObservedObject private var walletCoins = WalletCoinsCenter.shared
    @State private var live = HomeRules.unavailable()
    @State private var expandContinue = false
    @State private var expandChallenge = false
    @State private var expandHot = false
    @State private var expandTalks = false
    // 仅首次加载（无缓存）时盖骨架屏；拿到第一次结果后撤掉，之后切 tab 回来不再盖。
    @State private var initialLoading = true
    @State private var streak = 0
    @State private var knownPacks: [KnownPack] = []

    init(
        accessToken: String,
        onDrawerChange: @escaping (Bool) -> Void = { _ in },
        onImportChange: @escaping (Bool) -> Void = { _ in },
        onSchoolChange: @escaping (Bool) -> Void = { _ in },
        onBeginLearn: @escaping () -> Void = {},
        onOpenStreakCalendar: @escaping () -> Void = {},
        onOpenShop: @escaping () -> Void, onOpenLive: @escaping () -> Void = {},
        onOpenPack: @escaping (String) -> Void = { _ in },
        onContinuePractice: @escaping (String) -> Void = { _ in },
        onContinueCourse: @escaping (String, String, String) -> Void = { _, _, _ in },
        onOpenChatSession: @escaping (String) -> Void = { _ in },
        onOpenSettings: @escaping () -> Void = {},
        pendingImport: ImportEntry? = nil,
        onPendingImportConsumed: @escaping () -> Void = {},
        showFab: Bool = true,
        onRecordingChange: @escaping (Bool) -> Void = { _ in },
        expandResetToken: Int = 0
    ) {
        self.accessToken = accessToken
        self.onDrawerChange = onDrawerChange
        self.onImportChange = onImportChange
        self.onSchoolChange = onSchoolChange
        self.onBeginLearn = onBeginLearn
        self.onOpenStreakCalendar = onOpenStreakCalendar
        self.onOpenShop = onOpenShop
        self.onOpenLive = onOpenLive
        self.onOpenPack = onOpenPack
        self.onContinuePractice = onContinuePractice
        self.onContinueCourse = onContinueCourse
        self.onOpenChatSession = onOpenChatSession
        self.onOpenSettings = onOpenSettings
        self.pendingImport = pendingImport
        self.onPendingImportConsumed = onPendingImportConsumed
        self.showFab = showFab
        self.onRecordingChange = onRecordingChange
        self.expandResetToken = expandResetToken
        // 切 tab 回来页面会被重建：先用进程内缓存同步回填上次快照（不再弹骨架屏），同时在后台照常发请求静态刷新。
        let cached = HomeV1Cache.shared.peek(accessToken)
        _live = State(initialValue: cached?.presentation ?? HomeRules.unavailable())
        _initialLoading = State(initialValue: cached == nil)
        _knownPacks = State(initialValue: cached?.packs ?? [])
    }
    @State private var drawer = false
    @State private var schoolOpen = false
    @State private var notice = ""

    private func raise(_ text: String) {
        notice = text
        TopToastCenter.shared.showCapsule(text)
    }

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
                }
                .frame(width: frame)
                .frame(
                    minHeight: (HomeV1Spec.fabTopInContent + HomeV1Spec.fabSize + 17 + 81.6) * scale + tabSafeBottom,
                    alignment: .top
                )
                .frame(maxWidth: .infinity)
            }
            // 顶部资源芯片栏（含左上角打开侧边栏按钮）固定在顶部，不随页面滚动而消失；背景为渐变透明（顶部实色→底部透明）。
            topBand(scale)
                .frame(width: frame)
                .padding(.bottom, 10 * scale)
                .background(LinearGradient(colors: [HomeV1Tone.page, HomeV1Tone.page.opacity(0)], startPoint: .top, endPoint: .bottom))
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
            // 悬浮球固定右下角，不随内容滚动；悬在底部 Tab 上方留白处。
            // 壳层用 HomeV1FloatingButton 把圆钮画在底部 Tab 渐变遮罩之上时传 showFab = false，页面内不再重复画。
            if showFab {
                fab
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomTrailing)
                    .padding(.trailing, 24.24 * scale)
                    .padding(.bottom, TabBarMetrics.px(TabBarMetrics.frameHeight, tabContentWidth) + tabSafeBottom + 12 * scale)
            }
            if initialLoading {
                HomeV1Skeleton(scale: scale, tabSafeBottom: tabSafeBottom)
            }
            if drawer { sidebar }
            if let recording {
                RecordPage(
                    accessToken: accessToken,
                    packId: recording.id,
                    packTitle: recording.title,
                    onLeave: { self.recording = nil },
                    onToast: { raise($0)}
                )
            } else if let importEntry {
                ImportSheetHost(
                    accessToken: accessToken,
                    entry: importEntry,
                    knownPacks: knownPacks,
                    onDismiss: { self.importEntry = nil },
                    onToast: { raise($0)},
                    onOpenRecording: { id, title in
                        self.recording = KnownPack(id: id, title: title)
                        self.importEntry = nil
                    }
                )
            }
            if schoolOpen {
                SchoolLockedPage(onBack: { setSchool(false) }, onPending: { raise(SchoolBoard.pending)})
            }
            if !notice.isEmpty {
                PendingToast(message: notice).onTapGesture { raise("")}
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .task(id: accessToken) { await load() }
        .onChange(of: walletCoins.revision) { _, _ in
            if walletCoins.revision > 0, walletCoins.token == accessToken, let synced = walletCoins.coins {
                live.origin = HomeRules.originServer
                live.coins = String(synced)
                HomeV1Cache.shared.updateCoins(accessToken, synced)
            }
        }
        .onReceive(NotificationCenter.default.publisher(for: .qlutchResetHomeExpand)) { _ in
            expandContinue = false
            expandChallenge = false
            expandHot = false
            expandTalks = false
        }
        .onChange(of: drawer) { _, open in onDrawerChange(open) }
        .onChange(of: importEntry) { _, entry in onImportChange(entry != nil) }
        .onChange(of: schoolOpen) { _, open in onSchoolChange(open) }
        .onChange(of: pendingImport) { _, request in
            guard let request else { return }
            importEntry = request
            onPendingImportConsumed()
        }
        .onChange(of: recording != nil) { _, open in onRecordingChange(open) }
        .onDisappear {
            onDrawerChange(false)
            onImportChange(false)
            onSchoolChange(false)
            onRecordingChange(false)
        }
    }

    private var column: some View {
        let s = scale
        return VStack(spacing: 0) {
            // 顶部资源芯片栏（含左上角打开侧边栏按钮）固定悬浮在顶部（见 body 的 ZStack），这里只留占位高度。
            Color.clear.frame(height: 75 * s)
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
                    section("接着学", s) { expandContinue = true }
                    gap(13, s)
                    if expandContinue {
                        VStack(spacing: HomeV1Spec.continueGap * s) {
                            ForEach(Array(continues.enumerated()), id: \.offset) { _, slide in
                                continueCard(slide, s, fillWidth: true)
                                    .onTapGesture {
                                        if slide.kind == "course" && !slide.courseId.isEmpty {
                                            onContinueCourse(slide.id, slide.courseId, slide.nodeId)
                                        } else if !slide.id.isEmpty {
                                            onContinuePractice(slide.id)
                                        }
                                    }
                            }
                        }
                        .padding(.horizontal, HomeV1Spec.pad * s)
                    } else {
                        slideRow(HomeV1Spec.continueRow, HomeV1Spec.continueGap, s) {
                            ForEach(Array(continues.enumerated()), id: \.offset) { _, slide in
                                continueCard(slide, s).onTapGesture {
                                    if slide.kind == "course" && !slide.courseId.isEmpty {
                                        onContinueCourse(slide.id, slide.courseId, slide.nodeId)
                                    } else if !slide.id.isEmpty {
                                        onContinuePractice(slide.id)
                                    }
                                }
                            }
                        }
                    }
                }
                gap(continues.isEmpty ? 22.0 : 20.0, s)
                section("好友挑战", s) { expandChallenge = true}
                // 行内上下留阴影出血（10/16），此处 gap 扣掉出血 → 标题到卡片、卡片到下一节的可见间距仍为 20。
                gap(HomeV1Spec.challengeSlideTopGap, s)
                // 两张卡横滑（同高 161，参考图）：① 主动向好友发起挑战（公共组件 ChallengeFriendCard）② 好友发来的挑战邀请（ChallengeCard Online，左上角紫色角标）。
                if expandChallenge {
                    VStack(spacing: HomeV1Spec.challengeSlideGap * s) {

                    ChallengeFriendCard(
                        name: "Winston Young",
                        school: "King George V School (KGV)",
                        packName: "金字塔原理",
                        online: true,
                        ctaLabel: "开打",
                        scale: s,
                        matchParentWidth: expandChallenge,
                        onCta: { raise(HomeV1Copy.join) },
                        onWave: { raise(HomeV1Copy.join) }
                    ) {
                        HomeV1Image(name: HomeV1Art.squirrel, crop: true)
                    }
                    ChallengeCard(
                        name: "Kin-Ho",
                        packName: "金字塔原理",
                        badgeLabel: "挑战者",
                        mode: .Online,
                        progressValue: HomeV1Spec.progressFill / HomeV1Spec.challengeW,
                        scale: s,
                        heightPx: HomeV1Spec.challengeInviteH,
                        bottomPadPx: HomeV1Spec.challengeInviteBottom,
                        matchParentWidth: expandChallenge,
                        onCta: { raise(HomeV1Copy.join) }
                    ) {
                        HomeV1Image(name: HomeV1Art.squirrel, crop: true)
                    }
                
                    }
                    .padding(.horizontal, HomeV1Spec.pad * s)
                } else {
slideRow(
                    HomeV1Spec.challengeSlideRowH,
                    HomeV1Spec.challengeSlideGap,
                    s,
                    bleedTop: HomeV1Spec.challengeShadowBleedTop,
                    bleedBottom: HomeV1Spec.challengeShadowBleedBottom
                ) {
                    ChallengeFriendCard(
                        name: "Winston Young",
                        school: "King George V School (KGV)",
                        packName: "金字塔原理",
                        online: true,
                        ctaLabel: "开打",
                        scale: s,
                        matchParentWidth: expandChallenge,
                        onCta: { raise(HomeV1Copy.join) },
                        onWave: { raise(HomeV1Copy.join) }
                    ) {
                        HomeV1Image(name: HomeV1Art.squirrel, crop: true)
                    }
                    ChallengeCard(
                        name: "Kin-Ho",
                        packName: "金字塔原理",
                        badgeLabel: "挑战者",
                        mode: .Online,
                        progressValue: HomeV1Spec.progressFill / HomeV1Spec.challengeW,
                        scale: s,
                        heightPx: HomeV1Spec.challengeInviteH,
                        bottomPadPx: HomeV1Spec.challengeInviteBottom,
                        matchParentWidth: expandChallenge,
                        onCta: { raise(HomeV1Copy.join) }
                    ) {
                        HomeV1Image(name: HomeV1Art.squirrel, crop: true)
                    }
                }
                }

                gap(HomeV1Spec.challengeSlideBottomGap, s)
                section("学校排行榜", s, trailing: false) {}
                gap(22, s)
                schoolCard(s)
                gap(34, s)
                section("英皇书院的热门卡组", s) { expandHot = true }
                gap(18, s)
                if expandHot {
                    VStack(spacing: HomeV1Spec.hotGap * s) {

                    hotCardFill("第 5 部分", "40 张卡片", "soki", HomeV1Art.hotFace, HomeV1Tone.blush, 16.1, s)
                    hotCardFill(HomeV1Spec.hotClippedTitle, HomeV1Spec.hotClippedMeta, "", HomeV1Art.hotFace2, HomeV1Tone.lime, 16.1, s)
                
                    }
                    .padding(.horizontal, HomeV1Spec.pad * s)
                } else {
slideRow(HomeV1Spec.hotRow, HomeV1Spec.hotGap, s) {
                    hotCard("第 5 部分", "40 张卡片", "soki", HomeV1Art.hotFace, HomeV1Tone.blush, 16.1, s)
                    hotCard(HomeV1Spec.hotClippedTitle, HomeV1Spec.hotClippedMeta, "", HomeV1Art.hotFace2, HomeV1Tone.lime, 16.1, s)
                }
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
                    section("最近聊天", s) { expandTalks = true }
                    gap(11, s)
                    if expandTalks {
                    VStack(spacing: HomeV1Spec.recentGap * s) {
                        ForEach(Array(talks.enumerated()), id: \.offset) { _, slide in
                            mediaCard(HomeV1Spec.recentCardW, HomeV1Spec.recentCardH, 16, 49.2, 48.6, 8, 6, slide, s, fillWidth: true)
                                .onTapGesture {
                                    if !slide.sessionId.isEmpty {
                                        onOpenChatSession(slide.sessionId)
                                    }
                                }
                        }

                    }
                    .padding(.horizontal, HomeV1Spec.pad * s)
                } else {
                    slideRow(HomeV1Spec.recentRow, HomeV1Spec.recentGap, s) {
                        ForEach(Array(talks.enumerated()), id: \.offset) { _, slide in
                            mediaCard(HomeV1Spec.recentCardW, HomeV1Spec.recentCardH, 16, 49.2, 48.6, 8, 6, slide, s)
                                .onTapGesture {
                                    if !slide.sessionId.isEmpty {
                                        onOpenChatSession(slide.sessionId)
                                    }
                                }
                        }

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
        live.continues.map { HomeV1Slide(title: $0.title, meta: $0.activity, image: HomeV1Art.cover, id: $0.packId, percent: $0.percent, kind: $0.kind, courseId: $0.courseId, nodeId: $0.nodeId) }
    }

    private var talks: [HomeV1Slide] {
        let uid = AuthSession.shared.storageKey()
        let sessions = LocalChatSessions.list(userId: uid.isEmpty ? accessToken : uid)
        if !sessions.isEmpty {
            return sessions.map {
                HomeV1Slide(title: $0.title.isEmpty ? "对话" : $0.title, meta: "对话", image: HomeV1Art.chat, sessionId: $0.id)
            }
        }
        return live.talks.map { HomeV1Slide(title: $0.title, meta: $0.whenLabel, image: HomeV1Art.chat) }
    }

    private var packs: [HomeV1Pack] {
        live.packs.enumerated().map { index, pack in
            HomeV1Pack(
                title: pack.title,
                meta: pack.points,
                bar: index % 2 == 0 ? HomeV1Tone.lime : HomeV1Tone.indigo,
                progressPercent: pack.progressPercent
            )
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
            CircleIconButton(scale: s, showEdge: DarkModeCenter.shared.active, action: { setDrawer(true) }) {
                ChatHeaderAlignedCircleMark(kind: .Menu)
            }
            Spacer()
            HStack(spacing: 8 * s) {
                ResourceChip(kind: .Coins, value: coins, scale: s) { onOpenShop() }
                ResourceChip(kind: streak > 0 ? .Streak : .StreakZero, value: "\(streak)", scale: s) { onOpenStreakCalendar() }
                ResourceChip(kind: .Live, value: HomeV1Spec.liveLabel, scale: s) { onOpenLive() }
            }
        }
        .padding(.horizontal, HomeV1Spec.pad * s)
        .padding(.top, 7.9 * s)
        .frame(height: 75 * s, alignment: .top)
    }

    /// Legacy study slot: design width 358, then this page's scale once.
    private func hero(_ s: CGFloat) -> some View {
        StudyFloat(slotWidth: HomeRules.studySlotWidth * Double(s))
    }

    private func learnBand(_ s: CGFloat) -> some View {
        HStack(spacing: HomeV1Spec.learnGap * s) {
            CircleIconButton(scale: s, showEdge: DarkModeCenter.shared.active, action: { importEntry = .plus }) {
                ChatHeaderAlignedCircleMark(kind: .Plus)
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
                onDone: { raise(HomeV1Copy.learn)}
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
            Text(title).font(qlutchFont("NotoSansSC-Medium", 18 * s)).foregroundStyle(HomeV1Tone.ink).lineLimit(1)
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
            Text("我的卡组").font(qlutchFont("NotoSansSC-Medium", 18 * s)).foregroundStyle(HomeV1Tone.ink)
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

    private func slideRow<Content: View>(_ height: CGFloat, _ gap: CGFloat, _ s: CGFloat, bleedTop: CGFloat = 0, bleedBottom: CGFloat = 0, @ViewBuilder content: () -> Content) -> some View {
        // 横滑容器按自身高度裁剪（.clipped）：卡片外阴影要露出来，行高需 = 卡片高 + 上下出血，卡片仍居中对齐在 height 区域内。
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(alignment: .center, spacing: gap * s) {
                content()
            }
            .padding(.leading, HomeV1Spec.pad * s)
            .padding(.top, bleedTop * s)
            .padding(.bottom, bleedBottom * s)
            .frame(maxHeight: .infinity)
        }
        .frame(height: (height + bleedTop + bleedBottom) * s)
        .clipped()
    }

    /// 「接着学」卡片（参考附件）：白卡 291.3×82.6 r24，左侧立体进度环（公共 FacetedProgressRing，Ø58 盒 → 渲染≈50，带 % 标签），标题 16 + 副标 14。
    private func continueCard(_ slide: HomeV1Slide, _ s: CGFloat, fillWidth: Bool = false) -> some View {
        HStack(spacing: 9.5 * s) {
            FacetedProgressRing(size: HomeV1Spec.continueRing * s, progress: slide.percent)
            if !slide.title.isEmpty || !slide.meta.isEmpty {
                VStack(alignment: .leading, spacing: 4 * s) {
                    if !slide.title.isEmpty {
                        Text(slide.title).font(qlutchFont("NotoSansSC-SemiBold", 16 * s)).foregroundStyle(HomeV1Tone.ink).lineLimit(1)
                    }
                    if !slide.meta.isEmpty {
                        Text(slide.meta).font(qlutchFont("NotoSansSC-Regular", 14 * s)).foregroundStyle(HomeV1Tone.meta).lineLimit(1)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .padding(.leading, 12 * s)
        .padding(.trailing, 14 * s)
        .frame(maxWidth: fillWidth ? .infinity : nil)
        .frame(width: fillWidth ? nil : HomeV1Spec.continueCardW * s, height: HomeV1Spec.continueCardH * s)
        .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: 24 * s))
        .shadow(color: HomeV1Tone.shadow, radius: 8 * s, y: 3 * s)
    }

    private func mediaCard(_ w: CGFloat, _ h: CGFloat, _ pad: CGFloat, _ imageW: CGFloat, _ imageH: CGFloat, _ radius: CGFloat, _ textGap: CGFloat, _ slide: HomeV1Slide, _ s: CGFloat, fillWidth: Bool = false) -> some View {
        HStack(spacing: 14 * s) {
            HomeV1Image(name: slide.image)
                .frame(width: imageW * s, height: imageH * s)
                .clipShape(RoundedRectangle(cornerRadius: radius * s))
            if !slide.title.isEmpty || !slide.meta.isEmpty {
                VStack(alignment: .leading, spacing: textGap * s) {
                    if !slide.title.isEmpty {
                        Text(slide.title).font(qlutchFont("NotoSansSC-Medium", 16 * s)).foregroundStyle(HomeV1Tone.ink).lineLimit(1)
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
        .frame(maxWidth: fillWidth ? .infinity : nil)
        .frame(width: fillWidth ? nil : w * s, height: h * s)
        .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: 16 * s))
        .shadow(color: HomeV1Tone.shadow, radius: 8 * s, y: 3 * s)
    }

    private func schoolCard(_ s: CGFloat) -> some View {
        Button(action: { setSchool(true) }) {
            HStack(spacing: 14 * s) {
                HomeV1Image(name: HomeV1Art.school)
                    .frame(width: 36 * s, height: 43 * s)
                    .clipShape(RoundedRectangle(cornerRadius: 4 * s))
                VStack(alignment: .leading, spacing: 5 * s) {
                    Text(HomeV1Spec.school).font(qlutchFont("NotoSansSC-Medium", 16 * s)).foregroundStyle(HomeV1Tone.ink).lineLimit(1)
                    Text(HomeV1Spec.schoolSub).font(qlutchFont("NotoSansSC-Regular", 14 * s)).foregroundStyle(HomeV1Tone.meta).lineLimit(1)
                }
                Spacer(minLength: 8)
                VStack(alignment: .trailing, spacing: 2 * s) {
                    Text(HomeV1Spec.schoolCount).font(qlutchFont("NotoSansSC-Medium", 22 * s)).foregroundStyle(HomeV1Tone.ink)
                    Text(HomeV1Spec.schoolUnit).font(qlutchFont("NotoSansSC-Regular", 12 * s)).foregroundStyle(HomeV1Tone.placeholder)
                }
            }
            .padding(.horizontal, 16 * s)
            .frame(maxWidth: .infinity)
            .frame(height: 90.1 * s)
            .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: 16 * s))
            .shadow(color: HomeV1Tone.shadow, radius: 8 * s, y: 3 * s)
        }
        .buttonStyle(.plain)
        .padding(.horizontal, HomeV1Spec.pad * s)
    }

    private func hotCardFill(_ title: String, _ meta: String, _ author: String, _ face: String, _ bar: Color, _ barWidth: CGFloat, _ s: CGFloat) -> some View {
        hotCard(title, meta, author, face, bar, barWidth, s, fillWidth: true)
    }

    private func hotCard(_ title: String, _ meta: String, _ author: String, _ face: String, _ bar: Color, _ barWidth: CGFloat, _ s: CGFloat, fillWidth: Bool = false) -> some View {
        let faceSide = author.isEmpty ? 26.0 : 26.3
        return VStack(alignment: .leading, spacing: 6 * s) {
            Text(title).font(qlutchFont("NotoSansSC-Medium", 16 * s)).foregroundStyle(HomeV1Tone.ink).lineLimit(1)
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
        .frame(maxWidth: fillWidth ? .infinity : nil)
        .frame(width: fillWidth ? nil : HomeV1Spec.hotCardW * s, height: HomeV1Spec.hotCardH * s, alignment: .topLeading)
        .background(alignment: .leading) {
            bar.frame(width: barWidth * s).frame(maxHeight: .infinity)
        }
        .background(QlutchDarkTheme.surface(Color.white))
        .clipShape(RoundedRectangle(cornerRadius: 16 * s))
        .shadow(color: HomeV1Tone.shadow, radius: 8 * s, y: 3 * s)
    }

    private func mineCard(_ pack: HomeV1Pack, _ s: CGFloat) -> some View {
        // 首页「我的知识包」卡片统一走公共组件 PublicKnowledgePack(ListRow, Mine)，
        // 与知识包首页同一套样式（白卡 r24 + 左侧色条 + 标题/副标 + ⋮/环列，右侧贴右 10）。
        PublicKnowledgePack(
            layout: .ListRow,
            owner: .Mine,
            title: pack.title,
            meta: pack.meta,
            accent: pack.bar,
            scale: s,
            progressPercent: pack.progressPercent,
            // 首页卡片沿用原圆角 16（知识包首页保持公共组件默认 24）。
            cornerRadius: 16,
            onOpen: {},
            // ⋮ 弹框在公共 PublicKnowledgePack 内部（编辑/分享/移动/复制/归档）；首页示例数据无真实操作，选中后提示入口已留。
            onMenuAction: { _ in raise(HomeV1Copy.packMenu) }
        )
        .padding(.horizontal, HomeV1Spec.pad * s)
    }

    private func liveEntry(_ s: CGFloat) -> some View {
        Button(action: { raise(HomeV1Copy.join)}) {
            HStack(spacing: 12 * s) {
                HomeV1Image(name: HomeV1Art.joystick, crop: true)
                    .frame(width: 40 * s, height: 40 * s)
                VStack(alignment: .leading, spacing: 6 * s) {
                    Text(HomeV1Spec.liveTitle)
                        .font(qlutchFont("NotoSansSC-Medium", 17 * s))
                        .foregroundStyle(QlutchDarkTheme.ink(Color(red: 16 / 255, green: 21 / 255, blue: 43 / 255)))
                        .lineLimit(1)
                    HStack(spacing: 6 * s) {
                        Circle()
                            .fill(Color(red: 23 / 255, green: 163 / 255, blue: 76 / 255))
                            .frame(width: 8 * s, height: 8 * s)
                        Text(HomeV1Spec.livePlayers)
                            .font(qlutchFont("NotoSansSC-Medium", 14 * s))
                            .foregroundStyle(QlutchDarkTheme.muted(Color(red: 108 / 255, green: 117 / 255, blue: 128 / 255)))
                            .lineLimit(1)
                    }
                }
                Spacer(minLength: 0)
            }
            .padding(.horizontal, 16 * s)
            .padding(.vertical, 12 * s)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: 16 * s))
            .shadow(color: HomeV1Tone.shadow, radius: 10 * s, y: 3 * s)
        }
        .buttonStyle(.plain)
        .padding(.horizontal, 16 * s)
    }

    private func searchEntry(_ s: CGFloat) -> some View {
        Button(action: { raise(HomeV1Copy.search)}) {
            HStack(spacing: 10 * s) {
                HomeV1Image(name: HomeV1Art.globe)
                    .frame(width: 22.9 * s, height: 22.6 * s)
                    .clipShape(RoundedRectangle(cornerRadius: 11.45 * s))
                Text("搜索 50 亿张闪卡").font(qlutchFont("NotoSansSC-Medium", 15 * s)).foregroundStyle(HomeV1Tone.inkSoft).lineLimit(1)
            }
            .padding(.leading, 16 * s)
            .padding(.trailing, 18 * s)
            .frame(width: 256 * s, height: 40.2 * s)
            .background(QlutchDarkTheme.surface(Color.white), in: Capsule())
            .shadow(color: HomeV1Tone.shadow, radius: 8 * s, y: 3 * s)
        }
        .buttonStyle(.plain)
    }

    private var fab: some View {
        HomeV1FloatingButton(scale: scale, action: onBeginLearn)
    }

    private var sidebar: some View {
        PublicSidebar(
            accountName: live.userLabel,
            scale: scale,
            onSearch: { raise(HomeV1Copy.search)},
            onClose: { setDrawer(false) },
            items: [
                SidebarEntry(
                    title: "邀请好友来Qlutch",
                    subtitle: "每邀请一位好友得 1,000 金币",
                    onClick: { ShareFlowCenter.shared.openInvite(); setDrawer(false) },
                    icon: AnyView(
                        PublicIconMark(icon: .Share)
                            .frame(width: 20 * scale, height: 20 * scale)
                            .frame(width: 36 * scale, height: 36 * scale)
                            .background(QlutchDarkTheme.surface(PublicTone.ghost), in: Circle())
                    )
                ),
                SidebarEntry(
                    title: "设置",
                    onClick: { setDrawer(false); onOpenSettings() },
                    icon: AnyView(
                        PublicIconMark(icon: .Settings)
                            .frame(width: 20 * scale, height: 20 * scale)
                            .frame(width: 36 * scale, height: 36 * scale)
                            .background(QlutchDarkTheme.surface(PublicTone.ghost), in: Circle())
                    )
                ),
            ],
            historyTitle: "最近对话",
            history: {
                let uid = AuthSession.shared.storageKey()
                let sessions = LocalChatSessions.list(userId: uid.isEmpty ? accessToken : uid)
                return sessions.map { session in
                    SidebarEntry(
                        title: session.title.isEmpty ? "对话" : session.title,
                        subtitle: "对话",
                        onClick: {
                            onOpenChatSession(session.id)
                            setDrawer(false)
                        },
                        icon: AnyView(PublicRasterImage(asset: .histChat))
                    )
                }
            }()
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
        streak = SavedStreak.read(accessToken: accessToken)
        guard !accessToken.isEmpty else {
            live = HomeRules.unavailable()
            initialLoading = false
            return
        }
        do {
            let result = try await QlutchClient(baseURL: ApiConfig.baseURL).getHome(bearer: await AuthSession.shared.validBearer(accessToken))
            if result.statusCode == 200 {
                let next = HomeRules.fromSnapshot(result.body)
                let packs = result.body.knowledge_packs.items.map {
                    KnownPack(id: $0.pack_id, title: $0.title.isEmpty ? "未命名知识包" : $0.title)
                }
                live = next
                knownPacks = packs
                HomeV1Cache.shared.store(accessToken, presentation: next, packs: packs)
            } else if initialLoading {
                // 刷新失败：已有内容（缓存或刚展示的数据）不动；仅首次加载时落到不可用占位并存下结果，避免下次进入又弹骨架。
                live = HomeRules.unavailable()
                knownPacks = []
                HomeV1Cache.shared.store(accessToken, presentation: live, packs: [])
            }
        } catch {
            if initialLoading {
                live = HomeRules.unavailable()
                knownPacks = []
                HomeV1Cache.shared.store(accessToken, presentation: live, packs: [])
            }
        }
        initialLoading = false
    }
}

/// 首页右下角圆钮（壳层悬浮用）：与页面内悬浮球同款，放在底部 Tab 渐变遮罩之上，不被遮挡。
struct HomeV1FloatingButton: View {
    let scale: CGFloat
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HomeV1Image(name: HomeV1Art.fab)
                // 手柄素材 1024×1024，可见范围 x 108–915（宽 808）；正方形框边长 S，可见宽 = S × 808/1024。
                // S = 53.87 → 可见宽 ≈ 42.51 = 圆钮 63.76 × 2/3。
                .frame(width: 53.87 * scale, height: 53.87 * scale)
                .frame(width: HomeV1Spec.fabSize * scale, height: HomeV1Spec.fabSize * scale)
                .background(HomeV1Tone.fab, in: Circle())
                .shadow(color: HomeV1Tone.shadow, radius: 8 * scale, y: 3 * scale)
        }
        .buttonStyle(.plain)
        .accessibilityLabel("开始学习")
    }
}

private struct HomeV1Slide {
    var title: String
    var meta: String
    var image: String
    var id: String = ""
    var percent: Int = 0
    var kind: String = "pack"
    var courseId: String = ""
    var nodeId: String = ""
    var sessionId: String = ""
}

private struct HomeV1Pack {
    var title: String
    var meta: String
    var bar: Color
    var progressPercent: Int = 0
}

private enum HomeV1Copy {
    static let seeAll = "查看全部只留入口，落地页不在本包"
    static let learn = "我想学入口已留，搜索结果页不在本包"
    static let search = "搜索入口已留，结果页不在本包"
    static let join = "加入游戏只留入口，对局不在本包"
    static let packMenu = "知识包操作只留入口，管理面板不在本包"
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
    /// 接着学卡左侧立体进度环的绘制盒（faceted 环占盒 ~0.859 → 渲染外径 ≈50）。
    static let continueRing: CGFloat = 58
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
    /// 好友挑战横滑行：主动挑战卡 292×161（附件实测），卡间距 8.4，行高 161。
    static let challengeSlideRowH: CGFloat = 161
    static let challengeSlideGap: CGFloat = 8.4
    /// 邀请卡在首页横滑行里的高度与底部内边距（参考图：与主动挑战卡同高 161，按钮底距卡底 16）。
    static let challengeInviteH: CGFloat = challengeSlideRowH
    static let challengeInviteBottom: CGFloat = 16
    /// 好友挑战横滑行的阴影出血：两张卡用公共 bridgeCardShadow（blur 15 + 下移 4；blur 3 spread 1），
    /// 阴影画在卡外（上约 11、下约 19、左右约 15）；行高若等于卡高 161，上下阴影会被横滑行的裁剪硬切
    /// （参考图实测阴影上约 10、下约 17）→ 行内上下各留出血，行高 = 161 + 26 = 187。
    static let challengeShadowBleedTop: CGFloat = 10
    static let challengeShadowBleedBottom: CGFloat = 16
    /// 行外与「好友挑战」标题 / 下一节标题的可见间距仍为 20：相邻 gap 扣掉出血（20-10=10、20-16=4）。
    static let challengeSlideTopGap: CGFloat = 20 - challengeShadowBleedTop
    static let challengeSlideBottomGap: CGFloat = 20 - challengeShadowBleedBottom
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
    static let fab = "9686df0e410545ea290500bd442ccc0eaf04e18a"
}

private enum HomeV1Tone {
    private static let pageLight = Color(red: 242 / 255, green: 245 / 255, blue: 247 / 255)
    static var page: Color { QlutchDarkTheme.page(pageLight) }
    static var ink: Color { QlutchDarkTheme.ink(Color(red: 18 / 255, green: 23 / 255, blue: 39 / 255)) }
    static var inkSoft: Color { QlutchDarkTheme.ink(Color(red: 19 / 255, green: 23 / 255, blue: 35 / 255)) }
    static var meta: Color { QlutchDarkTheme.muted(Color(red: 60 / 255, green: 67 / 255, blue: 76 / 255)) }
    static var seeAll: Color { QlutchDarkTheme.ink(Color(red: 22 / 255, green: 25 / 255, blue: 37 / 255)) }
    static var placeholder: Color { QlutchDarkTheme.muted(Color(red: 106 / 255, green: 116 / 255, blue: 131 / 255)) }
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
                        .font(qlutchFont("NotoSansSC-Medium", 11 * geo.size.height / HomeV1Spec.badgeH))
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

/// 圆形按钮对齐聊天页头：只给首页菜单、导入区「+」和「我的」五个圆钮用。
/// 仍画原来的 Phosphor regular 轮廓，再沿轮廓描 0.35 设计点（20 盒），可见线宽从约 1.25 到 1.6。
/// 不改公共 CircleIconMark 的默认绘制。
private struct ChatHeaderAlignedCircleMark: View {
    let kind: CircleIconKind
    var tint: Color = QlutchDarkTheme.ink(PublicTone.ink)

    var body: some View {
        Canvas { context, size in
            let side = min(size.width, size.height)
            let scale = side / PhosphorRegular.view
            let path = phosphorOutline(PhosphorRegular.spec(circleIconPhosphor(kind)), sx: scale, sy: scale)
                .applying(CGAffineTransform(translationX: (size.width - side) / 2, y: (size.height - side) / 2))
            context.fill(path, with: .color(tint))
            context.stroke(
                path,
                with: .color(tint),
                style: StrokeStyle(lineWidth: side * 0.35 / 20, lineCap: .round, lineJoin: .round)
            )
        }
    }
}
