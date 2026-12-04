import SwiftUI

struct HomeScreen: View {
    @Environment(\.tabContentWidth) private var tabContentWidth
    @Environment(\.tabSafeBottom) private var tabSafeBottom
    let accessToken: String
    var onDrawerChange: (Bool) -> Void = { _ in }
    var onImportChange: (Bool) -> Void = { _ in }
    var onSchoolChange: (Bool) -> Void = { _ in }
    var onBeginLearn: () -> Void = {}
    @State private var live = HomeRules.unavailable()
    @State private var preview = -1
    @State private var drawer = false
    @State private var schoolOpen = false
    @State private var notice = ""
    @State private var importEntry: ImportEntry?
    @State private var knownPacks: [KnownPack] = []
    @State private var recording: KnownPack?
    private let frames = HomeRules.bridgeFrames()

    private var view: HomePresentation {
        preview >= 0 ? frames[preview] : live
    }

    var body: some View {
        ZStack(alignment: .bottom) {
            column
            if !drawer && !schoolOpen {
                dock
            }
            if drawer {
                Sidebar(userLabel: view.userLabel, onClose: { setDrawer(false) }, onEntry: { notice = $0 })
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            }
            if let recording {
                RecordPage(accessToken: accessToken, packId: recording.id, packTitle: recording.title, onLeave: { self.recording = nil }, onToast: { notice = $0 })
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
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
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
            if schoolOpen {
                SchoolLockedPage(
                    onBack: { setSchool(false) },
                    onPending: { notice = SchoolBoard.pending }
                )
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
            if notice == SchoolBoard.pending {
                PendingToast(message: SchoolBoard.pending)
                    .onTapGesture { notice = "" }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(HomeTone.page)
        .task(id: accessToken) { await load() }
        .onChange(of: view.frameId) { _, _ in
            setDrawer(view.drawer)
        }
        .onChange(of: importEntry) { _, entry in
            onImportChange(entry != nil)
        }
        .onDisappear {
            onDrawerChange(false)
            onImportChange(false)
            onSchoolChange(false)
        }
    }

    private func setDrawer(_ open: Bool) {
        drawer = open
        onDrawerChange(open)
    }

    private func setSchool(_ open: Bool) {
        schoolOpen = open
        onSchoolChange(open)
    }

    private var column: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                banner
                topBar
                StudyFloat()
                wantRow
                quickRow
                section("接着练", seeAll: true)
                if let empty = view.continueEmpty {
                    emptyText(empty)
                } else {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 12) {
                            ForEach(view.continues) { card in
                                ContinueCardView(card: card)
                            }
                        }
                        .offset(x: CGFloat(-view.continueOffset))
                    }
                    .clipped()
                }
                if view.showOnline {
                    Text(HomeRules.titleOnline).font(.system(size: 16, weight: .bold)).foregroundStyle(HomeTone.ink)
                    ForEach(view.invites) { card in
                        InviteCardView(card: card) { notice = "接受邀约只留入口，应战不在本包" }
                    }
                }
                SchoolCardSection(onOpen: { setSchool(true) })
                PopularPackSection(onPending: { notice = SchoolBoard.pending })
                section(HomeRules.titlePk, seeAll: true)
                if let empty = view.pkEmpty {
                    emptyText(empty)
                } else {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 12) {
                            ForEach(view.pk) { card in
                                PkCardView(card: card) { notice = $0 }
                            }
                        }
                    }
                }
                section("好友最近在练", seeAll: view.recentSeeAll)
                if let empty = view.recentEmpty {
                    emptyText(empty)
                } else {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 12) {
                            ForEach(view.recent) { card in
                                RecentCardView(card: card)
                            }
                        }
                    }
                }
                HStack {
                    Text("我的知识包").font(.system(size: 16, weight: .bold))
                    Spacer()
                    Button("+") { importEntry = .packPlus }
                        .foregroundStyle(HomeTone.ink)
                }
                if let empty = view.packsEmpty {
                    emptyText(empty)
                } else {
                    ForEach(view.packs) { card in
                        PackCardView(card: card) {
                            notice = card.mapReady ? "地图出口已留，地图页不在本包" : "这份知识包还不能进地图"
                        }
                    }
                }
                section("最近对话", seeAll: view.talksSeeAll)
                if let empty = view.talksEmpty {
                    emptyText(empty)
                } else {
                    ForEach(view.talks) { card in
                        TalkCardView(card: card) { notice = "对话入口已留，讲题页不在本包" }
                    }
                }
                if !notice.isEmpty {
                    Text(notice).font(.system(size: 12)).foregroundStyle(HomeTone.slate)
                }
            }
            .padding(.leading, 16)
            .padding(.top, 16)
            .padding(.bottom, drawer ? 16 : 190)
            .padding(.trailing, 0)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        .ignoresSafeArea(edges: .bottom)
    }

    private var dock: some View {
        ZStack {
            HStack(spacing: 0) {
                Spacer(minLength: 0)
                Button {
                    notice = "搜索入口已留，结果页不在本包"
                } label: {
                    HStack(spacing: 8) {
                        SearchMark()
                        Text("搜索知识包").font(.system(size: 14, weight: .semibold)).foregroundStyle(HomeTone.ink)
                    }
                    .padding(.horizontal, 18)
                    .frame(height: HomeRules.searchParent)
                    .background(HomeTone.card, in: Capsule())
                }
                .buttonStyle(.plain)
                Spacer(minLength: 0)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            HStack {
                Spacer()
                Button(action: onBeginLearn) {
                    HomeAsset(name: HomeArt.fabGamepad)
                        .frame(width: 40, height: 40)
                        .frame(width: 56, height: 56)
                        .background(HomeTone.ink, in: Circle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel("开始学习")
            }
            .padding(.trailing, 16)
        }
        .frame(maxWidth: .infinity)
        .frame(height: 56)
        .padding(.bottom, TabBarMetrics.px(TabBarMetrics.frameHeight, tabContentWidth) + tabSafeBottom + 12)
    }

    @ViewBuilder private var banner: some View {
        if !view.banner.isEmpty {
            Text(view.banner).font(.system(size: 12, weight: .semibold)).foregroundStyle(HomeTone.brand)
            HStack(spacing: 12) {
                Button("稿面对照") { preview = preview < 0 ? 0 : (preview + 1) % frames.count }
                    .font(.system(size: 13)).foregroundStyle(HomeTone.ink)
                if view.origin == HomeRules.originBridge {
                    Button("回到首页数据") { preview = -1 }
                        .font(.system(size: 13)).foregroundStyle(HomeTone.muted)
                }
            }
        } else {
            Button("稿面对照") { preview = 0 }
                .font(.system(size: 12)).foregroundStyle(HomeTone.muted)
        }
    }

    private var topBar: some View {
        HStack {
            Button(action: { setDrawer(true) }) {
                Text("≡").frame(width: 40, height: 40).background(HomeTone.card, in: Circle()).foregroundStyle(HomeTone.ink)
            }
            Spacer()
            chip(view.coins, image: HomeArt.coin)
            chip(view.practice, image: nil)
            chip(view.friends, image: nil)
        }
        .padding(.trailing, 16)
    }

    private var wantRow: some View {
        HStack(spacing: 8) {
            Button { importEntry = .plus } label: {
                HomePlusMark()
                    .frame(
                        width: HomeRules.glyphHeight(HomeRules.addParent),
                        height: HomeRules.glyphHeight(HomeRules.addParent)
                    )
                    .frame(width: HomeRules.addParent, height: HomeRules.addParent)
                    .background(HomeTone.card, in: Circle())
                    .contentShape(Circle())
            }
            .buttonStyle(.plain)
            .foregroundStyle(HomeTone.ink)
            .accessibilityLabel("+")
            Button { notice = "我想学入口已留，搜索结果页不在本包" } label: {
                Text("我想学…").foregroundStyle(HomeTone.muted).frame(maxWidth: .infinity, alignment: .leading).padding(.leading, 16)
                    .frame(height: 50)
                    .background(HomeTone.card, in: Capsule())
            }
        }
        .padding(.trailing, 16)
    }

    private var quickRow: some View {
        HStack(spacing: 8) {
            ForEach([("文件", ImportEntry.file), ("照片", ImportEntry.photo), ("更多", ImportEntry.more)], id: \.0) { item in
                Button(item.0) { importEntry = item.1 }
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundStyle(HomeTone.ink)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 12)
                    .background(HomeTone.card, in: Capsule())
            }
        }
        .padding(.trailing, 16)
    }

    private func section(_ title: String, seeAll: Bool) -> some View {
        HStack {
            Text(title).font(.system(size: 16, weight: .bold)).foregroundStyle(HomeTone.ink)
            Spacer()
            if seeAll {
                Button("查看全部") { notice = "查看全部只留入口，落地页不在本包" }
                    .font(.system(size: 14)).foregroundStyle(HomeTone.muted)
            }
        }
        .padding(.trailing, 16)
    }

    private func emptyText(_ text: String) -> some View {
        Text(text).font(.system(size: 14)).foregroundStyle(HomeTone.muted).padding(.trailing, 16)
    }

    private func chip(_ label: String, image: String?) -> some View {
        HStack(spacing: 6) {
            if let image {
                HomeAsset(name: image).frame(width: 18, height: 18)
            } else {
                Circle().fill(HomeTone.inviteTrack).frame(width: 18, height: 18)
            }
            Text(label).font(.system(size: 13, weight: .semibold)).foregroundStyle(HomeTone.ink)
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 8)
        .background(HomeTone.card, in: Capsule())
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
                knownPacks = result.body.knowledge_packs.items.map { KnownPack(id: $0.pack_id, title: $0.title.isEmpty ? "未命名知识包" : $0.title) }
            } else {
                live = HomeRules.unavailable()
                knownPacks = []
            }
        } catch {
            live = HomeRules.unavailable()
        }
    }
}

private struct StudyFloat: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        let place = HomeRules.studyPlacement(slotWidth: HomeRules.studySlotWidth)
        TimelineView(.animation(minimumInterval: 1.0 / 60.0, paused: reduceMotion)) { timeline in
            let dy = reduceMotion ? 0 : HomeRules.floatOffset(
                elapsed: timeline.date.timeIntervalSinceReferenceDate,
                amplitude: HomeRules.floatAmplitudeForSlot(place.slotWidth)
            )
            ZStack(alignment: .topLeading) {
                HomeAsset(name: HomeArt.map)
                    .frame(width: place.slotWidth, height: place.slotHeight)
                HomeAsset(name: HomeArt.character)
                    .frame(width: place.characterW, height: place.characterH)
                    .offset(x: place.characterX, y: place.characterY + dy)
                HomeAsset(name: HomeArt.lettering)
                    .frame(width: place.letteringW, height: place.letteringH)
                    .offset(x: place.letteringX, y: place.letteringY)
            }
            .frame(width: place.slotWidth, height: place.slotHeight, alignment: .topLeading)
            .background(HomeTone.page)
        }
    }
}

private struct ContinueCardView: View {
    let card: ContinueCard
    var body: some View {
        HStack(spacing: 12) {
            CrystalMark(percent: card.percent, state: card.state, image: card.image)
            VStack(alignment: .leading, spacing: 4) {
                Text(card.title).font(.system(size: 14, weight: .semibold)).foregroundStyle(HomeTone.ink)
                if !card.activity.isEmpty {
                    Text(card.activity).font(.system(size: 12)).foregroundStyle(HomeTone.muted)
                }
            }
            Spacer(minLength: 0)
        }
        .padding(.horizontal, 12)
        .frame(width: 280, height: 80)
        .background(HomeTone.card, in: RoundedRectangle(cornerRadius: 22))
    }
}

private struct InviteCardView: View {
    let card: InviteCard
    let onAccept: () -> Void
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("邀请挑战")
                .font(.system(size: 12, weight: .bold))
                .foregroundStyle(.white)
                .padding(.horizontal, 12)
                .padding(.vertical, 4)
                .background(HomeTone.badge, in: UnevenRoundedRectangle(topLeadingRadius: 0, bottomLeadingRadius: 0, bottomTrailingRadius: 13, topTrailingRadius: 13))
            HStack(spacing: 12) {
                HomeAsset(name: card.avatar, crop: true).frame(width: 48, height: 48).clipShape(Circle())
                VStack(alignment: .leading, spacing: 4) {
                    Text(card.name).font(.system(size: 16, weight: .bold))
                    Text(card.title).font(.system(size: 14)).foregroundStyle(HomeTone.slate)
                }
            }
            Button(action: onAccept) {
                HStack {
                    HomeAsset(name: HomeArt.joystick).frame(width: 40, height: 40)
                    Text(HomeRules.ctaPreview).font(.system(size: 16, weight: .bold)).foregroundStyle(HomeTone.ink)
                }
                .frame(maxWidth: .infinity)
                .frame(height: 48)
                .overlay(RoundedRectangle(cornerRadius: 24).stroke(HomeTone.line))
            }
            GeometryReader { geo in
                ZStack(alignment: .leading) {
                    Rectangle().fill(HomeTone.inviteTrack)
                    Rectangle().fill(HomeTone.brand).frame(width: geo.size.width * card.fill)
                }
            }
            .frame(height: 8)
        }
        .padding(.top, 12)
        .background(HomeTone.card, in: RoundedRectangle(cornerRadius: 22))
        .padding(.trailing, 16)
        .clipped()
    }
}

private struct PkCardView: View {
    let card: PkCard
    let onEntry: (String) -> Void
    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack {
                HomeAsset(name: card.avatar, crop: true).frame(width: 48, height: 48).clipShape(Circle())
                VStack(alignment: .leading) {
                    Text(card.name).font(.system(size: 15, weight: .semibold))
                    Text(card.title).font(.system(size: 13)).foregroundStyle(HomeTone.muted)
                }
            }
            HStack(spacing: 8) {
                Button { onEntry("开始只留入口，对局页不在本包") } label: {
                    HStack(spacing: 6) {
                        HomeAsset(name: HomeArt.livePk).frame(width: 32, height: 32)
                        Text("开始").font(.system(size: 13, weight: .semibold)).foregroundStyle(HomeTone.ink)
                    }
                    .frame(maxWidth: .infinity)
                    .frame(height: 36)
                    .overlay(RoundedRectangle(cornerRadius: 25).stroke(HomeTone.line, lineWidth: 1))
                }
                .buttonStyle(.plain)
                .accessibilityLabel("开始")
                Button { onEntry("挥手只留入口") } label: {
                    HomeAsset(name: HomeArt.wave)
                        .frame(width: 26, height: 26)
                        .frame(width: 36, height: 36)
                        .overlay(Circle().stroke(HomeTone.line, lineWidth: 1))
                }
                .buttonStyle(.plain)
                .accessibilityLabel("打招呼")
                Button { onEntry("对话只留入口") } label: {
                    HomeAsset(name: HomeArt.pkChat)
                        .frame(width: 26, height: 26)
                        .frame(width: 36, height: 36)
                        .overlay(Circle().stroke(HomeTone.line, lineWidth: 1))
                }
                .buttonStyle(.plain)
                .accessibilityLabel("发消息")
            }
        }
        .padding(16)
        .frame(width: 300, alignment: .leading)
        .background(HomeTone.card, in: RoundedRectangle(cornerRadius: 22))
    }
}

private struct RecentCardView: View {
    let card: RecentCard
    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(card.title).font(.system(size: 14, weight: .semibold))
            HStack {
                HomeAsset(name: card.avatar, crop: true).frame(width: 28, height: 28).clipShape(Circle())
                Text(card.name).font(.system(size: 12)).foregroundStyle(HomeTone.slate)
            }
        }
        .padding(14)
        .frame(width: 180, alignment: .leading)
        .background(HomeTone.card, in: RoundedRectangle(cornerRadius: 22))
    }
}

private struct PackCardView: View {
    @Environment(\.tabContentWidth) private var contentWidth
    let card: PackCard
    let onClick: () -> Void
    var body: some View {
        let diameter = TabBarMetrics.px(PackRingSpec.homeDiameter, contentWidth)
        let stroke = TabBarMetrics.px(PackRingSpec.homeStroke, contentWidth)
        Button(action: onClick) {
            HStack {
                HomeAsset(name: card.image).frame(width: 36, height: 36)
                VStack(alignment: .leading) {
                    Text(card.title).font(.system(size: 14, weight: .semibold)).foregroundStyle(HomeTone.ink)
                    Text(card.points).font(.system(size: 12)).foregroundStyle(HomeTone.muted)
                }
                Spacer()
                ProgressRing(
                    percent: Double(card.progressPercent),
                    diameter: diameter,
                    strokeWidth: stroke,
                    trackColor: PackRingSpec.homeTrack,
                    progressColor: PackRingSpec.homeProgress
                )
            }
            .padding(14)
            .background(HomeTone.card, in: RoundedRectangle(cornerRadius: 22))
        }
        .padding(.trailing, 16)
    }
}

private struct TalkCardView: View {
    let card: TalkCard
    let onClick: () -> Void
    var body: some View {
        Button(action: onClick) {
            HStack {
                HomeAsset(name: card.image).frame(width: 40, height: 40)
                VStack(alignment: .leading) {
                    Text(card.title).font(.system(size: 14, weight: .semibold)).foregroundStyle(HomeTone.ink)
                    Text(card.whenLabel).font(.system(size: 12)).foregroundStyle(HomeTone.muted)
                }
                Spacer()
            }
            .padding(14)
            .background(HomeTone.card, in: RoundedRectangle(cornerRadius: 22))
        }
        .padding(.trailing, 16)
    }
}

private struct CrystalMark: View {
    let percent: Int
    let state: String?
    let image: String
    var body: some View {
        ZStack {
            Circle().stroke(HomeTone.ringTrack, lineWidth: 48 * 0.131)
            if let hex = HomeRules.crystalArcColor(state: state, percent: percent), percent > 0 {
                Circle()
                    .trim(from: 0, to: CGFloat(min(percent, 100)) / 100)
                    .stroke(Color(hex: hex), style: StrokeStyle(lineWidth: 48 * 0.131, lineCap: percent >= 100 ? .butt : .round))
                    .rotationEffect(.degrees(-90))
            }
            HomeAsset(name: image).frame(width: 28, height: 28)
        }
        .frame(width: 48, height: 48)
    }
}

private struct HomePlusMark: View {
    var body: some View {
        Canvas { context, size in
            let stroke = size.width * 0.12
            var vertical = Path()
            vertical.move(to: CGPoint(x: size.width / 2, y: stroke / 2))
            vertical.addLine(to: CGPoint(x: size.width / 2, y: size.height - stroke / 2))
            var horizontal = Path()
            horizontal.move(to: CGPoint(x: stroke / 2, y: size.height / 2))
            horizontal.addLine(to: CGPoint(x: size.width - stroke / 2, y: size.height / 2))
            let style = StrokeStyle(lineWidth: stroke, lineCap: .round)
            context.stroke(vertical, with: .color(HomeTone.ink), style: style)
            context.stroke(horizontal, with: .color(HomeTone.ink), style: style)
        }
    }
}

private struct SearchMark: View {
    var body: some View {
        Canvas { context, size in
            let unit = size.width / 16
            let circleScale = 10.3 / 11
            let center = (2.05 + 5.15 * circleScale) * unit
            let radius = 4.4 * circleScale * unit
            let circle = Path(ellipseIn: CGRect(x: center - radius, y: center - radius, width: radius * 2, height: radius * 2))
            context.stroke(circle, with: .color(HomeTone.slate), lineWidth: 1.5 * circleScale * unit)
            let handleScale = 4.3 / 5
            let origin = 10.05 * unit
            var handle = Path()
            handle.move(to: CGPoint(x: origin + 0.75 * handleScale * unit, y: origin + 0.75 * handleScale * unit))
            handle.addLine(to: CGPoint(x: origin + 3.55 * handleScale * unit, y: origin + 3.55 * handleScale * unit))
            context.stroke(
                handle,
                with: .color(HomeTone.slate),
                style: StrokeStyle(lineWidth: 1.5 * handleScale * unit, lineCap: .round)
            )
        }
        .frame(
            width: HomeRules.glyphHeight(HomeRules.searchParent),
            height: HomeRules.glyphHeight(HomeRules.searchParent)
        )
    }
}

struct HomeAsset: View {
    let name: String
    var crop = false
    var body: some View {
        if let image = HomeImage.uiImage(name) {
            Image(uiImage: image).resizable().aspectRatio(contentMode: crop ? .fill : .fit)
        } else {
            RoundedRectangle(cornerRadius: 8).fill(HomeTone.inviteTrack)
        }
    }
}

private struct Sidebar: View {
    let userLabel: String
    let onClose: () -> Void
    let onEntry: (String) -> Void
    var body: some View {
        HStack(spacing: 0) {
            VStack(alignment: .leading, spacing: 8) {
                HomeAsset(name: HomeArt.wordmark).frame(width: 126, height: 32)
                row("邀请好友", "把 Qlutch 推荐给同学或同事", "邀请好友只留入口，分享链路不在本包")
                row("设置", nil, "设置入口已留，设置页不在本包")
                Text("历史").font(.system(size: 16, weight: .bold)).padding(.top, 8)
                row("错题复习", "逐步讲解", "错题复习入口已留")
                row("最近对话", "对话", "最近对话入口已留")
                Spacer()
                HStack {
                    HomeAsset(name: HomeArt.sidebarAvatar, crop: true).frame(width: 48, height: 48).clipShape(Circle())
                    Text(userLabel).font(.system(size: 14, weight: .semibold))
                }
                .padding(.horizontal, 10)
                .padding(.vertical, 8)
                .overlay(Capsule().stroke(HomeTone.line))
            }
            .padding(20)
            .frame(width: 300)
            .frame(maxHeight: .infinity)
            .background(HomeTone.card)
            Color.black.opacity(0.4).onTapGesture(perform: onClose)
        }
        .ignoresSafeArea()
    }

    private func row(_ title: String, _ subtitle: String?, _ note: String) -> some View {
        Button {
            onEntry(note)
            onClose()
        } label: {
            VStack(alignment: .leading, spacing: 2) {
                Text(title).font(.system(size: 14, weight: .semibold)).foregroundStyle(HomeTone.ink)
                if let subtitle {
                    Text(subtitle).font(.system(size: 12)).foregroundStyle(HomeTone.muted)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.vertical, 10)
        }
    }
}

enum BridgeSlot {
    case home, practice, center, friends, profile

    var index: Int {
        switch self {
        case .home: return 0
        case .practice: return 1
        case .center: return 2
        case .friends: return 3
        case .profile: return 4
        }
    }
}

struct BridgeTab: View {
    let title: String
    let art: String
    let selected: Bool
    let slot: BridgeSlot
    let contentWidth: CGFloat
    let action: () -> Void

    private func px(_ design: CGFloat) -> CGFloat { TabBarMetrics.px(design, contentWidth) }

    var body: some View {
        if slot == .center {
            // The disc is TabCenterBump, which speaks 知识包. This slot stays in
            // the footer so the five names keep their order, and paints nothing.
            Color.clear.frame(width: 0, height: 0).accessibilityHidden(true)
        } else {
            sideIcon
        }
    }

    private var sideIcon: some View {
        let index = slot.index
        HomeAsset(name: art)
            .frame(width: px(TabBarMetrics.glyphSize[index]), height: px(TabBarMetrics.glyphSize[index]))
            .contentShape(Rectangle())
            .onTapGesture(perform: action)
            .accessibilityLabel(title)
            .accessibilityAddTraits(.isButton)
            .accessibilityAddTraits(selected ? .isSelected : [])
            .offset(x: px(TabBarMetrics.imageLeft(index)), y: px(TabBarMetrics.glyphY[index]))
    }
}

struct TabBumpShadow: View {
    let contentWidth: CGFloat

    var body: some View {
        Canvas { context, size in
            let s = TabBarMetrics.scale(for: contentWidth)
            func u(_ design: CGFloat) -> CGFloat { design * s }
            let diameter = u(TabBarMetrics.bumpDiameter)
            let circle = Path(ellipseIn: CGRect(
                x: (size.width - diameter) / 2,
                y: u(TabBarMetrics.bumpY),
                width: diameter,
                height: diameter
            ))
            let island = Path(roundedRect: CGRect(
                x: u(TabBarMetrics.islandX),
                y: u(TabBarMetrics.islandY),
                width: u(TabBarMetrics.islandWidth),
                height: u(TabBarMetrics.islandHeight)
            ), cornerRadius: u(TabBarMetrics.islandRadius))
            // Full disc shadow first, then punch out the island so only the
            // part that sticks out above the bar remains.
            context.drawLayer { layer in
                layer.addFilter(.shadow(
                    color: HomeTone.tabShadow,
                    radius: u(TabBarMetrics.bumpShadowRadius),
                    x: 0,
                    y: u(TabBarMetrics.bumpShadowY)
                ))
                layer.fill(circle, with: .color(.white))
            }
            context.blendMode = .destinationOut
            context.fill(island, with: .color(.white))
        }
        .frame(
            width: TabBarMetrics.px(TabBarMetrics.frameWidth, contentWidth),
            height: TabBarMetrics.px(TabBarMetrics.frameHeight, contentWidth)
        )
        .allowsHitTesting(false)
    }
}

struct TabCenterBump: View {
    let contentWidth: CGFloat
    let selected: Bool
    let action: () -> Void

    private func px(_ design: CGFloat) -> CGFloat { TabBarMetrics.px(design, contentWidth) }

    var body: some View {
        Circle()
            .fill(Color.white)
            .frame(width: px(TabBarMetrics.bumpDiameter), height: px(TabBarMetrics.bumpDiameter))
            .overlay(alignment: .top) {
                HomeAsset(name: HomeArt.tabPk)
                    .frame(width: px(TabBarMetrics.bumpIcon), height: px(TabBarMetrics.bumpIcon))
                    .offset(y: px(TabBarMetrics.bumpIconTop))
            }
            .offset(y: px(TabBarMetrics.bumpY))
            .contentShape(Circle())
            .onTapGesture(perform: action)
            .accessibilityLabel("知识包")
            .accessibilityAddTraits(.isButton)
            .accessibilityAddTraits(selected ? .isSelected : [])
    }
}

enum HomeTone {
    static let page = Color(red: 242 / 255, green: 245 / 255, blue: 247 / 255)
    static let ink = Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255)
    static let muted = Color(red: 124 / 255, green: 132 / 255, blue: 143 / 255)
    static let slate = Color(red: 100 / 255, green: 116 / 255, blue: 139 / 255)
    static let card = Color.white
    static let brand = Color(red: 108 / 255, green: 92 / 255, blue: 231 / 255)
    static let badge = Color(red: 124 / 255, green: 56 / 255, blue: 232 / 255)
    static let inviteTrack = Color(red: 238 / 255, green: 233 / 255, blue: 254 / 255)
    static let line = Color(red: 225 / 255, green: 232 / 255, blue: 240 / 255)
    static let ringTrack = Color(red: 241 / 255, green: 245 / 255, blue: 249 / 255)
    static let tabShadow = Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255).opacity(0.08)
}

private extension Color {
    init(hex: String) {
        let raw = hex.trimmingCharacters(in: CharacterSet.alphanumerics.inverted)
        var value: UInt64 = 0
        Scanner(string: raw).scanHexInt64(&value)
        let red = Double((value >> 16) & 0xff) / 255
        let green = Double((value >> 8) & 0xff) / 255
        let blue = Double(value & 0xff) / 255
        self.init(red: red, green: green, blue: blue)
    }
}
