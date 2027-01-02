import SwiftUI

enum PackLink {
    static func parse(_ url: URL) -> String? {
        guard url.scheme == "qlutch", url.host == "pack" else { return nil }
        let id = url.path.trimmingCharacters(in: CharacterSet(charactersIn: "/"))
        if id.isEmpty || id.contains("/") { return nil }
        return id
    }

    static func parseLiveJoin(_ url: URL) -> String? {
        guard url.scheme == "qlutch", url.host == "live" else { return nil }
        let path = url.path
        guard path.hasPrefix("/join") else { return nil }
        if let items = URLComponents(url: url, resolvingAgainstBaseURL: false)?.queryItems,
           let code = items.first(where: { $0.name == "code" })?.value?.trimmingCharacters(in: .whitespacesAndNewlines),
           !code.isEmpty {
            return code.uppercased()
        }
        let rest = path.replacingOccurrences(of: "/join", with: "").trimmingCharacters(in: CharacterSet(charactersIn: "/"))
        return rest.isEmpty ? nil : rest.uppercased()
    }
}

enum PackTab: String, CaseIterable {
    case path = "学习路径"
    case materials = "学习材料"
    case board = "排行榜"
}

enum PathFace { case progress, done, sprout, sproutMuted }

struct PackNodeView: Identifiable {
    let id: String
    let kind: String
    let title: String
    let crystal: String?
    let cardCount: Int
    let isCurrent: Bool
    var parentId: String = ""
    var progress: Int? = nil
    /// "waiting"/"generating" while practice cards for this point are being generated; nil otherwise.
    var cardGeneration: String? = nil
}

enum PackPageLogic {
    static let toastClosed = "功能尚未开放"
    static let toastCardsGenerating = "题卡正在生成，请稍后重试"
    static let start = "开始学习"
    static let currentStep = "当前进度"
    static let addPoint = "添加知识点"
    static let owned = "自己"
    static let earnTitle = "分享知识包，赚金币"
    static let earnSub = "每次保存 +250 金币"
    static let addImport = "添加导入"
    static let addNote = "添加笔记"
    static let cards = "题卡"
    static let notes = "笔记"
    static let imports = "导入"
    static let viewAll = "查看全部"
    static let highlight = "按住拖动以划选关键词"
    static let liveTitle = "Qlutch Live"
    static let liveSub = "和好友一起玩"
    static let liveStart = "开始"
    static let you = "你"
    static let emptyTitle = "想让好友出现在这里？"
    static let emptyBody = "把知识包分享给他们"
    static let share = "分享知识包"
    static let rowImport = "导入"
    static let rowCards = "题卡"
    static let rowCourse = "课程"
    static let rowNotes = "笔记"
    static let subImport = "Notes, YouTube, PDF..."
    static let subCards = "Write your own cards"
    static let subCourse = "Make a step-by-step lesson"
    static let subNotes = "Create freeform notes"
    static let unnamed = "未命名"
    static let notFound = "找不到对应内容"
    static let noteSource = "paste_note"
    static let cardPreview = 3
    static let progressRing = "progress-ring"
    static let pathIndents = [0, 24, 73, 93, 73, 24]
    static let progressTiers = [0, 25, 50, 75, 90]
    /// Manuscript positions on the 390 frame. Callers scale these once.
    static let logicRelationLeft: CGFloat = 177
    static let logicRelationTop: CGFloat = 704.48
    static let addPointLeft: CGFloat = 137.52
    static let addPointTop: CGFloat = 799.38
    static let pathEdge: CGFloat = 16
    static let nodeIcon: CGFloat = 68.4
    static let titleGap: CGFloat = 12
    static let addPointTopWas: CGFloat = 792.38
    static let addIconTop: CGFloat = 771.33

    static func pathIndent(_ index: Int) -> Int { pathIndents[index % pathIndents.count] }

    /// Gap after the node icon. The fifth sample title lands on `logicRelationLeft`.
    /// Its top stays `logicRelationTop`.
    static func nodeTitleGap(_ index: Int) -> CGFloat {
        if index != 4 { return titleGap }
        return logicRelationLeft - pathEdge - CGFloat(pathIndent(4)) - nodeIcon
    }

    /// Gap that places 「添加知识点」 on `addPointLeft` beside the sample plus frame.
    static func addPointTitleGap() -> CGFloat {
        addPointLeft - pathEdge - CGFloat(pathIndent(5)) - nodeIcon
    }

    /// Manuscript moved 792.38 → `addPointTop`, a 7px drop.
    static func addPointTitleDrop() -> CGFloat { addPointTop - addPointTopWas }

    /// Top of 「添加知识点」 measured from the plus frame at 771.33.
    static func addPointTitleTopInset() -> CGFloat { addPointTop - addIconTop }

    /// 「纵向与横向逻辑关系」 keeps manuscript top `logicRelationTop`.
    static func logicRelationTitleDrop() -> CGFloat { logicRelationTop - 704.48 }

    static func currentNode(_ nodes: [PackNodeView]) -> PackNodeView? {
        nodes.first { $0.kind == "point" && $0.isCurrent }
    }

    /// Current wins over the ring and the check. Half-cleared and dusty nodes
    /// that are not current use the ring. Unlearned stays the muted sprout.
    static func pathFace(_ crystal: String?, current: Bool) -> PathFace {
        // 验收：进行中与待开始都用立体进度环；mastered 仍为完成勾。current 另驱动波纹。
        if crystal == "mastered" { return .done }
        return .progress
    }

    /// Highest tier that does not exceed the server percent. Missing stays on the 0 tier.
    static func progressTier(_ percent: Int?) -> Int {
        let value = min(100, max(0, percent ?? 0))
        var chosen = 0
        for step in progressTiers where step <= value {
            chosen = step
        }
        return chosen
    }

    /// Dev stage: every tier shares the one sample ring.
    static func progressRingAsset(_ tier: Int) -> String {
        switch tier {
        case 0, 25, 50, 75, 90: return progressRing
        default: return progressRing
        }
    }

    /// Nil means the map omitted the field: draw the ring and leave the center blank.
    static func ringLabel(_ progress: Int?) -> String? {
        guard let progress else { return nil }
        return "\(min(100, max(0, progress)))%"
    }

    static func questionLine(_ count: Int) -> String { "\(count) 题" }
    static func xpLine(_ experience: Int) -> String { "\(experience) XP" }
    static func counted(_ label: String, _ count: Int) -> String { "\(label) (\(count))" }

    static func visibleCardCount(_ total: Int, expanded: Bool) -> Int {
        if total <= 0 { return 0 }
        if expanded { return total }
        return min(cardPreview, total)
    }

    static func sheetPacks(packId: String, title: String) -> [KnownPack] {
        guard !packId.isEmpty else { return [] }
        return [KnownPack(id: packId, title: title)]
    }
}

private func px(_ design: CGFloat, _ scale: CGFloat) -> CGFloat { design * scale }

private struct PackSnapshot {
    var title = ""
    var owned = false
    var nodes: [PackNodeView] = []
    var materials: [KnowledgeMaterialItem] = []
    var cards: [KnowledgePracticeCard] = []
    var board: [KnowledgePackLeaderboardEntry] = []
    var missing = false
}

struct PackPage: View {
    static let currentNodeScrollId = "pack-detail-current-node"
    let accessToken: String
    let packId: String
    let onLeave: () -> Void
    var onGoHome: () -> Void = {}
    var autoOpenPointPick: Bool = false
    var onAutoOpenPointPickConsumed: () -> Void = {}
    var autoStartPractice: Bool = false
    var onAutoStartPracticeConsumed: () -> Void = {}
    var onPointPickBack: (() -> Void)? = nil
    var onOpenPack: (String) -> Void = { _ in }

    @State private var tab = PackTab.path
    @State private var cardsListOpen = false
    @State private var noteDetailOpen = false
    @StateObject private var noteFooter = NoteFooterBridge()
    @State private var noteScrollPosition = ScrollPosition()
    @State private var savedNoteOffset: CGFloat = 0
    @State private var currentScrollOffset: CGFloat = 0
    @State private var noteFooterHeight: CGFloat = 0
    @State private var stickyTitleVisible = false
    @State private var stickyTabsVisible = false
    @State private var moreMenuOpen = false
    @State private var currentNodeTop: CGFloat = .greatestFiniteMagnitude
    @State private var currentNodeBottom: CGFloat = .greatestFiniteMagnitude
    @State private var learnBarTop: CGFloat = .greatestFiniteMagnitude
    @State private var scrollToCurrentTick = 0
    @State private var nodeProgress: Int? = nil
    @State private var importing = false
    @State private var knowledge = false
    @State private var sheetPacks: [KnownPack] = []
    @State private var practice = false
    // t599u：开局请求在知识包页完成；失败留在本页用公共 toast 提示，成功才打开刷题流程。
    @State private var openedSession: PracticeSession? = nil
    @State private var starting = false
    @State private var startTask: Task<Void, Never>? = nil
    @State private var beginLearn = false
    @State private var beginExpanded = false
    @State private var learnMode = LearnMode.memory
    @State private var showTutorCourse = false
    @State private var tutorCourseState: CourseState? = nil
    @State private var tutorNodeId = ""
    @ObservedObject private var importResult = ImportResultCenter.shared
    @State private var tutorNodeTitle = ""
    @State private var learnNodeId = ""
    @State private var nodeBegin = false
    @State private var nodeIdle = true
    @State private var nodeTitle = ""
    @State private var pointPick = false
    @State private var cardsExpanded = false
    @State private var ready = false
    @State private var snap = PackSnapshot()
    @State private var didAutoOpenPointPick = false
    @State private var didAutoStartPractice = false

    private var hasGeneratingCards: Bool {
        snap.nodes.contains { !($0.cardGeneration ?? "").isEmpty }
    }

    var body: some View {
        GeometryReader { proxy in
            let scale = PublicScale.of(proxy.size.width)
            ZStack {
                pageColor.ignoresSafeArea()
                if snap.missing {
                    VStack(alignment: .leading, spacing: px(12, scale)) {
                        navCircle(scale, .back, onLeave)
                        Text(PackPageLogic.notFound).font(qlutchFont("NotoSansSC-Medium", px(16, scale))).foregroundStyle(QlutchDarkTheme.ink(titleInk))
                        Spacer()
                    }
                    .padding(px(16, scale))
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
                } else if !ready {
                    packDetailSkeleton(scale)
                } else {
                    page(scale)
                }
                if knowledge { knowledgeSheet(scale) }
                if importing {
                    ImportSheetHost(
                        accessToken: accessToken,
                        entry: .plus,
                        knownPacks: sheetPacks,
                        appendPackId: packId,
                        onDismiss: { importing = false },
                        onToast: { TopToastCenter.shared.showCapsule($0) }
                    )
                }
                if nodeBegin {
                    NodeModeSheet(
                        nodeTitle: nodeTitle,
                        idle: nodeIdle,
                        mode: learnMode,
                        expanded: beginExpanded,
                        onMode: { learnMode = $0 },
                        onExpand: {
                            learnFlowAnimate { beginExpanded = true }
                            learnFlowHaptic()
                        },
                        onStart: {
                            if learnMode == .memory {
                                learnFlowAnimate { nodeBegin = false }
                                beginPractice()
                            } else if learnMode == .tutor {
                                let node = snap.nodes.first(where: { $0.id == learnNodeId }) ?? snap.nodes.first(where: { $0.isCurrent })
                                guard let node else { showDevNotice(); return }
                                learnFlowAnimate { nodeBegin = false }
                                tutorNodeId = node.id
                                tutorNodeTitle = node.title
                                if tutorCourseState == nil {
                                    tutorCourseState = CourseLogic.initial(courseTitle: node.title)
                                }
                                showTutorCourse = true
                            } else {
                                showDevNotice()
                            }
                        },
                        onLiveRow: { showDevNotice() },
                        onParked: { showDevNotice() },
                        onDismiss: { learnFlowAnimate { nodeBegin = false } },
                        progressPercent: nodeProgress
                    )
                    .transition(.move(edge: .bottom).combined(with: .opacity))
                }
                if pointPick {
                    PointPickSheet(
                        next: snap.nodes.first(where: { $0.kind == "point" && $0.isCurrent }).map {
                            PointPickItem(id: $0.id, title: $0.title, cardCount: $0.cardCount, progress: $0.progress)
                        },
                        allCards: snap.cards.count,
                        dueCount: 0,
                        // t584u：继续学习「接下来」的「开始学习」直接进答题页，不再先弹弹层D。
                        onNext: { item in
                            learnFlowAnimate { pointPick = false }
                            if let node = snap.nodes.first(where: { $0.id == item.id }) {
                                beginPractice()
                            } else {
                                showDevNotice()
                            }
                        },
                        onParked: { showDevNotice() },
                        onBack: {
                            learnFlowAnimate { pointPick = false }
                            onPointPickBack?()
                        },
                        onDismiss: { learnFlowAnimate { pointPick = false } }
                    )
                    .transition(.move(edge: .bottom).combined(with: .opacity))
                }
                if practice, let opened = openedSession {
                    PracticeFlow(accessToken: accessToken, packId: packId, nodes: snap.nodes, opened: opened, packTitle: snap.title, packCardCount: snap.cards.count, onLeave: {
                        practice = false
                        openedSession = nil
                        Task {
                            let refreshed = await loadPack(accessToken: accessToken, packId: packId)
                            if !refreshed.missing {
                                snap = refreshed
                                ready = true
                            }
                        }
                    })
                }
                if starting && !practice {
                    
        PracticeLoadingCover(onLeave: {
                        startTask?.cancel()
                        starting = false
                    })
                }
        if showTutorCourse {
            CourseFlowView(
                courseTitle: tutorNodeTitle,
                scale: scale,
                state: Binding(
                    get: { tutorCourseState ?? CourseLogic.initial(courseTitle: tutorNodeTitle) },
                    set: { tutorCourseState = $0 }
                ),
                onClose: { showTutorCourse = false },
                accessToken: accessToken,
                packId: packId,
                nodeId: tutorNodeId,
                fromChatEntry: false,
                onDeleted: {
                    showTutorCourse = false
                    tutorCourseState = nil
                },
                onFinishedGoHome: { showTutorCourse = false; onGoHome() }
            )
            .zIndex(40)
        }

            }
            .frame(width: proxy.size.width, height: proxy.size.height)
        }
        .task(id: packId) {
            snap = await loadPack(accessToken: accessToken, packId: packId)
            if !snap.missing { ready = true }
            if await PracticeRemote.generate(accessToken: accessToken, packId: packId) {
                snap = await loadPack(accessToken: accessToken, packId: packId)
            }
        }
        // 有节点在等待/正在生成题卡时静默轮询地图，直到后台生成完成，图标动效随之消失。
        .task(id: hasGeneratingCards) {
            guard hasGeneratingCards else { return }
            while !Task.isCancelled {
                try? await Task.sleep(nanoseconds: 4_000_000_000)
                if Task.isCancelled { break }
                let refreshed = await loadPack(accessToken: accessToken, packId: packId)
                if !refreshed.missing {
                    snap = refreshed
                    if !refreshed.nodes.contains(where: { !($0.cardGeneration ?? "").isEmpty }) { break }
                }
            }
        }
        .onChange(of: importResult.quizPackId) { _, quiz in
                if !quiz.isEmpty && quiz == packId {
                    tutorNodeId = ""
                    showTutorCourse = true
                    ImportResultCenter.shared.quizPackId = ""
                }
            }
            .onAppear {
            if autoOpenPointPick && !didAutoOpenPointPick {
                didAutoOpenPointPick = true
                learnFlowHaptic()
                learnFlowAnimate { pointPick = true }
                onAutoOpenPointPickConsumed()
            }
            if autoStartPractice && ready && !didAutoStartPractice {
                didAutoStartPractice = true
                onAutoStartPracticeConsumed()
                beginPractice()
            }
        }
        .onChange(of: ready) { _, isReady in
            if isReady && autoStartPractice && !didAutoStartPractice {
                didAutoStartPractice = true
                onAutoStartPracticeConsumed()
                beginPractice()
            }
        }
        .onChange(of: packId) { _, _ in
            didAutoOpenPointPick = false
            didAutoStartPractice = false
        }
    }

    private func page(_ scale: CGFloat) -> some View {
        let points = snap.nodes.filter { $0.kind == "point" }
        let notes = snap.materials.filter { $0.source == PackPageLogic.noteSource }
        let imports = snap.materials.filter { $0.source != PackPageLogic.noteSource }
        let friends = snap.board.filter { !$0.is_self }
        let selfRow = snap.board.first { $0.is_self }
        let pageColor = QlutchDarkTheme.page(Color(red: 249/255, green: 250/255, blue: 252/255))
        return ZStack(alignment: .bottom) {
            ScrollViewReader { scrollProxy in
            ScrollView {
                VStack(spacing: 0) {
                    if !cardsListOpen && !noteDetailOpen {
                        Color.clear.frame(height: px(48, scale))
                        titleRow(scale)
                            .background(GeometryReader { geo in
                                Color.clear.preference(key: PackTitleBottomKey.self, value: geo.frame(in: .named("packDetail")).maxY)
                            })
                        if snap.owned { ownerChip(scale) }
                        tabs(scale)
                            .background(GeometryReader { geo in
                                Color.clear.preference(key: PackTabsBottomKey.self, value: geo.frame(in: .named("packDetail")).maxY)
                            })
                    }
                    Group {
                        switch tab {
                        case .path: pathList(scale, points)
                        case .materials: MaterialsLibraryPane(scale: scale, accessToken: accessToken, packId: packId, packTitle: snap.title, notes: notes, imports: imports, cards: snap.cards, onOpenPack: { id in NotificationCenter.default.post(name: .qlutchOpenMaterialsPack, object: id) }, onOpenCourse: { node in tutorNodeId = node; showTutorCourse = true }, onStudy: { startPointPick() }, onCardsListOpen: { cardsListOpen = $0 }, onNoteDetailOpen: { open in
                            if open && !noteDetailOpen {
                                savedNoteOffset = currentScrollOffset
                                noteDetailOpen = true
                                noteScrollPosition.scrollTo(y: 0)
                            } else if !open && noteDetailOpen {
                                noteDetailOpen = false
                                noteScrollPosition.scrollTo(y: savedNoteOffset)
                            }
                        }, footer: noteFooter)
                        case .board: boardList(scale, friends, selfRow)
                        }
                    }
                    Color.clear.frame(height: noteDetailOpen ? px(12, scale) : px(128, scale))
                }
            }
            .coordinateSpace(name: "packDetail")
            .scrollPosition($noteScrollPosition)
            .onScrollGeometryChange(for: CGFloat.self) { geometry in
                geometry.contentOffset.y
            } action: { _, value in
                currentScrollOffset = value
            }
            .padding(.bottom, noteDetailOpen ? max(noteFooterHeight, px(12, scale) + px(50, scale) + px(69, scale)) : 0)
            .clipped()
            .onPreferenceChange(PackTitleBottomKey.self) { stickyTitleVisible = $0 < px(48, scale) + 1 }
            .onPreferenceChange(PackTabsBottomKey.self) { stickyTabsVisible = $0 < px(48, scale) + 1 }
            .onChange(of: scrollToCurrentTick) { _, _ in
                withAnimation(.easeInOut(duration: 0.35)) {
                    // 与 Android 一致：把进行中节点放到粘性页头下方。
                    scrollProxy.scrollTo(Self.currentNodeScrollId, anchor: UnitPoint(x: 0.5, y: 0.24))
                }
            }
            }
            if !cardsListOpen && !noteDetailOpen {
            VStack(spacing: 0) {
                VStack(spacing: 0) {
                    nav(scale, stickyTitle: stickyTitleVisible ? snap.title : nil)
                    if stickyTabsVisible { stickyCapsuleTabs(scale) }
                }
                .background(LinearGradient(colors: [pageColor, pageColor.opacity(0)], startPoint: .top, endPoint: .bottom))
                Spacer(minLength: 0)
            }
            }
            if noteDetailOpen && tab == .materials {
                NoteFooter(scale: scale, footer: noteFooter)
                    .background(GeometryReader { geo in
                        Color.clear
                            .onAppear { noteFooterHeight = geo.size.height }
                            .onChange(of: geo.size.height) { _, height in noteFooterHeight = height }
                    })
            } else if !noteDetailOpen {
                learnBar(scale, hidePlus: cardsListOpen) { scrollToCurrentTick += 1 }
            }
        }
    }

    private func nav(_ scale: CGFloat, stickyTitle: String? = nil) -> some View {
        HStack(spacing: px(6.2, scale)) {
            navCircle(scale, .back, onLeave)
            if let stickyTitle, !stickyTitle.isEmpty {
                Text(stickyTitle)
                    .font(qlutchFont("NotoSansSC-SemiBold", px(16, scale)))
                    .foregroundStyle(QlutchDarkTheme.ink(titleInk))
                    .lineLimit(1)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.horizontal, px(8, scale))
            } else {
                Spacer()
            }
            navCircle(scale, .share) {
                ShareFlowCenter.shared.openPackShare(
                    SharePackRequest(
                        title: snap.title,
                        sheets: PackPageLogic.counted(PackPageLogic.cards, snap.cards.count),
                        packId: packId
                    )
                )
            }
            if tab == .materials { navCircle(scale, .search) { TopToastCenter.shared.showCapsule(PackPageLogic.toastClosed) } }
            Button { moreMenuOpen = true } label: {
                PackMoreDots(tint: titleInk, dot: 3.8 * scale, pitch: 5.9 * scale)
                    .frame(width: 28 * scale, height: 28 * scale)
                    .frame(width: 40 * scale, height: 40 * scale)
                    .background(QlutchDarkTheme.surface(Color.white), in: Circle())
            }
            .buttonStyle(.plain)
            .popover(isPresented: $moreMenuOpen, attachmentAnchor: .point(.bottom)) {
                PublicPackActionMenu(scale: scale) { action in
                    moreMenuOpen = false
                    if action == .share {
                        ShareFlowCenter.shared.openPackShare(
                            SharePackRequest(
                                title: snap.title,
                                sheets: PackPageLogic.counted(PackPageLogic.cards, snap.cards.count),
                                packId: packId
                            )
                        )
                    } else {
                        TopToastCenter.shared.showCapsule(PackPageLogic.toastClosed)
                    }
                }
                .presentationCompactAdaptation(.popover)
            }
        }
        .padding(.horizontal, px(15.17, scale))
        .padding(.vertical, px(4, scale))
    }

    private func stickyCapsuleTabs(_ scale: CGFloat) -> some View {
        PublicCapsuleTabs(
            tabs: PackTab.allCases.map { PublicCapsuleTabItem(id: $0.rawValue, label: $0.rawValue) },
            selectedId: tab.rawValue,
            scale: scale,
            onSelect: { id in if let next = PackTab(rawValue: id) { tab = next } }
        )
    }

    @ViewBuilder
    private func navCircle(_ scale: CGFloat, _ kind: Glyph, _ action: @escaping () -> Void) -> some View {
        if kind == .back {
            CircleIconButton(scale: scale, showEdge: false, action: action) {
                HeaderBackChevron(scale: scale)
            }
        } else {
            let icon: CircleIconKind = switch kind {
            case .back: .Back
            case .share: .Share
            case .search: .Search
            case .more: .More
            case .plus, .chevron: .Back
            }
            CircleIconButton(scale: scale, action: action) {
                CircleIconMark(kind: icon)
            }
        }
    }

    private func titleRow(_ scale: CGFloat) -> some View {
        HStack(spacing: px(12, scale)) {
            detailImage("chip").frame(width: px(26.93, scale), height: px(26.62, scale)).clipShape(RoundedRectangle(cornerRadius: px(6, scale)))
            Text(snap.title).font(qlutchFont("NotoSansSC-Medium", px(20, scale))).foregroundStyle(QlutchDarkTheme.ink(titleInk)).lineLimit(1)
            Spacer(minLength: 0)
        }
        .padding(.horizontal, px(16, scale))
        .padding(.top, px(28, scale))
    }

    private func ownerChip(_ scale: CGFloat) -> some View {
        HStack(spacing: px(9, scale)) {
            detailImage("avatar").frame(width: px(26.31, scale), height: px(26.31, scale)).clipShape(Circle())
            Text(PackPageLogic.owned).font(qlutchFont("NotoSansSC-Medium", px(14, scale))).foregroundStyle(QlutchDarkTheme.ink(titleInk))
        }
        .padding(.leading, px(8, scale))
        .padding(.trailing, px(12, scale))
        .frame(height: px(42.1, scale))
        .background(QlutchDarkTheme.surface(Color.white), in: Capsule())
        .overlay(Capsule().stroke(QlutchDarkTheme.border(hairline), lineWidth: px(0.93, scale)))
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.leading, px(16, scale))
        .padding(.top, px(12, scale))
    }

    private func tabs(_ scale: CGFloat) -> some View {
        VStack(spacing: px(16, scale)) {
            HStack(spacing: 0) {
                ForEach(PackTab.allCases, id: \.self) { item in
                    Button { tab = item } label: {
                        Text(item.rawValue)
                            .font(qlutchFont(item == tab ? "NotoSansSC-Medium" : "NotoSansSC-Regular", px(17, scale)))
                            .foregroundStyle(item == tab ? titleInk : tabMuted)
                            .frame(width: px(104.5, scale), alignment: .leading)
                    }
                    .buttonStyle(.plain)
                }
                Spacer(minLength: 0)
            }
            Rectangle().fill(hairline).frame(height: px(0.62, scale))
        }
        .padding(.horizontal, px(16, scale))
        .padding(.top, px(22, scale))
    }

    private func pathList(_ scale: CGFloat, _ points: [PackNodeView]) -> some View {
        PublicKnowledgeMap(
            nodes: points,
            scale: scale,
            showAdd: true,
            onOpen: { openNodeBegin($0) },
            onAdd: { knowledge = true },
            onCurrentNodeBounds: { top, bottom in
                currentNodeTop = top
                currentNodeBottom = bottom
            },
            currentNodeScrollId: Self.currentNodeScrollId
        )
    }

    private func pathNode(_ scale: CGFloat, _ node: PackNodeView, _ indent: Int, _ titleGap: CGFloat) -> some View {
        Button { openNodeBegin(node) } label: {
            HStack(alignment: .center, spacing: px(titleGap, scale)) {
                nodeArt(scale, PackPageLogic.pathFace(node.crystal, current: node.isCurrent), node.progress, pulsing: !(node.cardGeneration ?? "").isEmpty)
                VStack(alignment: .leading, spacing: px(4, scale)) {
                    Text(node.title).font(qlutchFont("NotoSansSC-Medium", px(14, scale))).foregroundStyle(QlutchDarkTheme.ink(titleInk)).lineLimit(2)
                    Text(PackPageLogic.questionLine(node.cardCount)).font(qlutchFont("NotoSansSC-Regular", px(12, scale))).foregroundStyle(tabMuted)
                }
                Spacer(minLength: 0)
            }
        }
        .buttonStyle(.plain)
        .padding(.leading, px(CGFloat(indent), scale))
    }

    @ViewBuilder
    private func nodeArt(_ scale: CGFloat, _ face: PathFace, _ percent: Int?, pulsing: Bool = false) -> some View {
        let side = px(68.4, scale)
        ZStack {
            switch face {
            case .done:
                detailImage("check").frame(width: side, height: side)
            case .sprout:
                detailImage("ripple").frame(width: px(95, scale), height: px(40, scale)).offset(y: px(16, scale))
                detailImage("sprout").frame(width: side, height: side)
            case .sproutMuted:
                detailImage("sprout-muted").frame(width: side, height: side)
            case .progress:
                FacetedProgressRing(
                    size: side,
                    progress: percent ?? 0,
                    showsLabel: percent != nil
                )
            }
        }
        .frame(width: side, height: side)
        .modifier(CardGeneratingPulse(pulsing: pulsing))
    }

    private func addPointNode(_ scale: CGFloat, _ indent: Int) -> some View {
        Button { knowledge = true } label: {
            HStack(alignment: .top, spacing: px(PackPageLogic.addPointTitleGap(), scale)) {
                detailImage("plus-node").frame(width: px(68.4, scale), height: px(68.4, scale))
                Text(PackPageLogic.addPoint)
                    .font(qlutchFont("NotoSansSC-Medium", px(14, scale)))
                    .foregroundStyle(QlutchDarkTheme.ink(titleInk))
                    .padding(.top, px(PackPageLogic.addPointTitleTopInset(), scale))
                Spacer(minLength: 0)
            }
        }
        .buttonStyle(.plain)
        .padding(.leading, px(CGFloat(indent), scale))
    }

    private func learnBar(_ scale: CGFloat, hidePlus: Bool = false, onCurrentStep: @escaping () -> Void) -> some View {
        let currentBelow = currentNodeTop > learnBarTop - 1
        let covered = currentNodeBottom < (px(48, scale) + 56) || currentBelow
        let showCurrent = covered && snap.nodes.contains(where: { $0.kind == "point" && $0.isCurrent })
        return VStack(spacing: px(12, scale)) {
            // 当前进度用公共 ActionButton；箭头永远指向进行中节点。
            ZStack {
                if showCurrent && !hidePlus {
                    ActionButton(
                        type: .Secondary,
                        label: PackPageLogic.currentStep,
                        scale: scale,
                        showEdge: true,
                        iconSize: 18,
                        heightPx: 44,
                        hugWidth: true,
                        action: onCurrentStep
                    ) {
                        PhosphorIconView(icon: .arrowUp, tint: titleInk)
                            .rotationEffect(.degrees(currentBelow ? 180 : 0))
                    }
                    .shadow(color: .black.opacity(0.08), radius: 6 * scale, y: 2 * scale)
                }
                if !hidePlus {
                HStack {
                    Spacer(minLength: 0)
                    Button { knowledge = true } label: {
                        glyph(.plus, .white)
                            .frame(width: px(23.83, scale), height: px(23.83, scale))
                            .frame(width: px(63.76, scale), height: px(63.76, scale))
                            .background(QlutchDarkTheme.active ? QlutchDarkTheme.page : titleInk, in: Circle())
                            .overlay(Circle().stroke(QlutchDarkTheme.active ? QlutchDarkTheme.primaryStroke : Color.clear, lineWidth: QlutchDarkTheme.active ? 2 : 0))
                    }
                    .buttonStyle(.plain)
                }
                }
            }
            Button { startPointPick() } label: {
                HStack(spacing: px(8, scale)) {
                    detailImage("deck").frame(width: px(25.38, scale), height: px(16.71, scale))
                    Text(PackPageLogic.start).font(qlutchFont("NotoSansSC-Medium", px(14, scale))).foregroundStyle(QlutchDarkTheme.active ? QlutchDarkTheme.ink : .white)
                }
                .frame(maxWidth: .infinity)
                .frame(height: px(50.45, scale))
                .background(QlutchDarkTheme.active ? QlutchDarkTheme.page : titleInk, in: RoundedRectangle(cornerRadius: px(25.22, scale)))
                .overlay(RoundedRectangle(cornerRadius: px(25.22, scale)).stroke(QlutchDarkTheme.active ? QlutchDarkTheme.primaryStroke : Color.clear, lineWidth: QlutchDarkTheme.active ? 2 : 0))
            }
            .buttonStyle(.plain)
            .frame(maxWidth: .infinity)
        }
        .padding(.horizontal, px(16, scale))
        .padding(.top, px(20, scale))
        .padding(.bottom, px(28, scale))
        .frame(maxWidth: .infinity)
        .background(
            LinearGradient(colors: [Color.white.opacity(0), Color.white.opacity(0.92), Color.white], startPoint: .top, endPoint: .bottom)
        )
        .background(
            GeometryReader { geo in
                Color.clear.onAppear { learnBarTop = geo.frame(in: .global).minY }
                    .onChange(of: geo.frame(in: .global).minY) { _, y in learnBarTop = y }
            }
        )
    }


    private func startPointPick() {
        learnFlowHaptic()
        learnFlowAnimate { pointPick = true }
    }

    private func openNodeBegin(_ node: PackNodeView) {
        if let gen = node.cardGeneration, !gen.isEmpty {
            TopToastCenter.shared.showCapsule(PackPageLogic.toastCardsGenerating)
            return
        }
        beginExpanded = false
        learnMode = .memory
        learnNodeId = node.id
        switch LearnFlowLogic.nodeEntry(crystal: node.crystal, isCurrent: node.isCurrent) {
        case .start:
            nodeIdle = true
            nodeProgress = node.progress
            nodeTitle = node.title
            learnFlowHaptic()
            learnFlowAnimate { nodeBegin = true }
        case .resume:
            nodeIdle = false
            nodeProgress = node.progress
            nodeTitle = node.title
            learnFlowHaptic()
            learnFlowAnimate { nodeBegin = true }
        case .parked:
            showDevNotice()
        }
    }


    @ViewBuilder
    private func packDetailSkeleton(_ scale: CGFloat) -> some View {
        VStack(alignment: .leading, spacing: px(12, scale)) {
            HStack {
                navCircle(scale, .back, onLeave)
                Spacer()
                SkeletonBlock(cornerRadius: px(18, scale)).frame(width: px(36, scale), height: px(36, scale))
                SkeletonBlock(cornerRadius: px(18, scale)).frame(width: px(36, scale), height: px(36, scale))
            }
            SkeletonBlock(cornerRadius: px(8, scale)).frame(width: px(180, scale), height: px(28, scale))
            SkeletonBlock(cornerRadius: 999).frame(width: px(72, scale), height: px(22, scale))
            HStack(spacing: px(12, scale)) {
                ForEach(0..<3, id: \.self) { _ in
                    SkeletonBlock(cornerRadius: 999).frame(width: px(72, scale), height: px(28, scale))
                }
            }
            ForEach(0..<5, id: \.self) { _ in
                HStack(spacing: px(12, scale)) {
                    SkeletonBlock(cornerRadius: px(26, scale)).frame(width: px(52, scale), height: px(52, scale))
                    VStack(alignment: .leading, spacing: px(8, scale)) {
                        SkeletonBlock(cornerRadius: px(6, scale)).frame(maxWidth: .infinity).frame(height: px(16, scale))
                        SkeletonBlock(cornerRadius: px(6, scale)).frame(width: px(120, scale), height: px(12, scale))
                    }
                }
                .padding(.vertical, px(6, scale))
            }
            Spacer()
        }
        .padding(px(16, scale))
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
    }


    private func beginPractice() {
        guard !starting, !practice else { return }
        guard let currentNode = snap.nodes.first(where: { $0.kind == "point" && $0.isCurrent }), !currentNode.id.isEmpty else {
            TopToastCenter.shared.show(message: PracticeRules.noCurrent, kind: .error)
            return
        }
        if let gen = currentNode.cardGeneration, !gen.isEmpty {
            TopToastCenter.shared.showCapsule(PackPageLogic.toastCardsGenerating)
            return
        }
        let nodeId = currentNode.id
        starting = true
        let token = accessToken
        let pack = packId
        let begun = Date()
        startTask?.cancel()
        startTask = Task {
            let started = await PracticeRemote.start(accessToken: token, packId: pack, nodeId: nodeId)
            switch started {
            case .failure(let message):
                starting = false
                let text = message.isEmpty ? "服务暂时不可用" : message
                TopToastCenter.shared.show(message: text, kind: .error)
            case .success(let opened):
                if Task.isCancelled { return }
                let remain = PracticeRules.loadingHold - Date().timeIntervalSince(begun)
                if remain > 0 {
                    try? await Task.sleep(nanoseconds: UInt64(remain * 1_000_000_000))
                }
                if Task.isCancelled { return }
                openedSession = opened
                practice = true
                starting = false
            }
        }
    }

    private func showDevNotice() {
        TopToastCenter.shared.showCapsule(ShellCopy.pendingDev)
    }

    private func materialsList(_ scale: CGFloat, _ notes: [KnowledgeMaterialItem], _ imports: [KnowledgeMaterialItem]) -> some View {
        Group {
            VStack(alignment: .leading, spacing: px(14, scale)) {
                earnCard(scale)
                HStack(spacing: px(8, scale)) {
                    actionTile(scale, "tile-import", PackPageLogic.addImport) { openImport() }
                    actionTile(scale, "tile-note", PackPageLogic.addNote) { TopToastCenter.shared.showCapsule(PackPageLogic.toastClosed) }
                }
                if !snap.cards.isEmpty {
                    sectionHead(scale, PackPageLogic.counted(PackPageLogic.cards, snap.cards.count)) { TopToastCenter.shared.showCapsule(PackPageLogic.toastClosed) }
                    highlightBar(scale)
                    let shown = PackPageLogic.visibleCardCount(snap.cards.count, expanded: cardsExpanded)
                    ForEach(Array(snap.cards.prefix(shown)), id: \.card_id) { card in
                        Text(card.title?.nilIfBlank ?? PackPageLogic.unnamed)
                            .font(qlutchFont("NotoSansSC-Regular", px(12, scale)))
                            .foregroundStyle(cardInk)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(px(16, scale))
                            .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: px(16, scale)))
                    }
                    HStack {
                        Spacer()
                        Button { cardsExpanded = true } label: {
                            Text(PackPageLogic.viewAll)
                                .font(qlutchFont("NotoSansSC-Medium", px(13, scale)))
                                .foregroundStyle(cardInk)
                                .padding(.horizontal, px(18, scale))
                                .frame(height: px(32.55, scale))
                                .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: px(16.3, scale)))
                                .overlay(RoundedRectangle(cornerRadius: px(16.3, scale)).stroke(QlutchDarkTheme.border(Color(red: 232 / 255, green: 233 / 255, blue: 235 / 255)), lineWidth: px(1, scale)))
                        }
                        .buttonStyle(.plain)
                        Spacer()
                    }
                }
                if !notes.isEmpty {
                    sectionHead(scale, PackPageLogic.counted(PackPageLogic.notes, notes.count)) { TopToastCenter.shared.showCapsule(PackPageLogic.toastClosed) }
                    ForEach(Array(pairRows(notes).enumerated()), id: \.offset) { _, row in
                        HStack(spacing: px(8, scale)) {
                            ForEach(row, id: \.material_id) { item in
                                noteCard(scale, blank(item.filename) ? PackPageLogic.unnamed : item.filename!)
                            }
                            if row.count == 1 { Spacer() }
                        }
                    }
                }
                if !imports.isEmpty {
                    sectionHead(scale, PackPageLogic.counted(PackPageLogic.imports, imports.count)) { openImport() }
                    ForEach(imports, id: \.material_id) { item in
                        importCard(scale, blank(item.filename) ? item.content_type : item.filename!)
                    }
                }
            }
            .padding(.horizontal, px(16, scale))
            .padding(.top, px(16, scale))
            .padding(.bottom, px(128, scale))
        }
    }

    private func earnCard(_ scale: CGFloat) -> some View {
        Button { TopToastCenter.shared.showCapsule(PackPageLogic.toastClosed) } label: {
            HStack(spacing: px(12, scale)) {
                detailImage("coin").frame(width: px(36, scale), height: px(36, scale))
                VStack(alignment: .leading, spacing: px(4, scale)) {
                    Text(PackPageLogic.earnTitle).font(qlutchFont("NotoSansSC-Medium", px(14, scale))).foregroundStyle(cardInk)
                    Text(PackPageLogic.earnSub).font(qlutchFont("NotoSansSC-Regular", px(12, scale))).foregroundStyle(meta)
                }
                Spacer()
                glyph(.share, titleInk).frame(width: px(16, scale), height: px(16, scale))
            }
            .padding(.horizontal, px(16, scale))
            .frame(maxWidth: .infinity)
            .frame(height: px(98, scale))
            .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: px(16, scale)))
        }
        .buttonStyle(.plain)
    }

    private func actionTile(_ scale: CGFloat, _ art: String, _ label: String, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(spacing: px(8, scale)) {
                detailImage(art).frame(width: px(40, scale), height: px(40, scale))
                Text(label).font(qlutchFont("NotoSansSC-Medium", px(13, scale))).foregroundStyle(cardInk)
            }
            .frame(maxWidth: .infinity)
            .frame(height: px(96, scale))
            .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: px(16, scale)))
        }
        .buttonStyle(.plain)
    }

    private func sectionHead(_ scale: CGFloat, _ title: String, _ action: @escaping () -> Void) -> some View {
        HStack {
            Text(title).font(qlutchFont("NotoSansSC-Medium", px(14, scale))).foregroundStyle(cardInk)
            Spacer()
            Button(action: action) {
                glyph(.plus, cardInk).frame(width: px(12.38, scale), height: px(12.38, scale)).frame(width: px(24, scale), height: px(24, scale))
            }
            .buttonStyle(.plain)
        }
    }

    private func highlightBar(_ scale: CGFloat) -> some View {
        Button { TopToastCenter.shared.showCapsule(PackPageLogic.toastClosed) } label: {
            HStack(spacing: px(8, scale)) {
                detailImage("wand").frame(width: px(22.29, scale), height: px(22.29, scale))
                Text(PackPageLogic.highlight).font(qlutchFont("NotoSansSC-Regular", px(12, scale))).foregroundStyle(meta)
            }
            .frame(maxWidth: .infinity)
            .frame(height: px(39.62, scale))
            .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: px(20, scale)))
            .overlay(RoundedRectangle(cornerRadius: px(20, scale)).stroke(hintLine, lineWidth: px(1, scale)))
        }
        .buttonStyle(.plain)
    }

    private func noteCard(_ scale: CGFloat, _ title: String) -> some View {
        Text(title)
            .font(qlutchFont("NotoSansSC-Medium", px(14, scale)))
            .foregroundStyle(cardInk)
            .lineLimit(2)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            .padding(px(12, scale))
            .frame(maxWidth: .infinity)
            .frame(height: px(124, scale))
            .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: px(16, scale)))
    }

    private func importCard(_ scale: CGFloat, _ title: String) -> some View {
        VStack(alignment: .leading, spacing: px(8, scale)) {
            ZStack {
                RoundedRectangle(cornerRadius: px(12, scale)).fill(QlutchDarkTheme.surface(well))
                detailImage("doc").frame(width: px(66, scale), height: px(90, scale))
            }
            .frame(height: px(110, scale))
            Text(title).font(qlutchFont("NotoSansSC-Medium", px(12, scale))).foregroundStyle(cardInk).lineLimit(2)
        }
        .padding(px(12, scale))
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: px(16, scale)))
    }

    private func boardList(_ scale: CGFloat, _ friends: [KnowledgePackLeaderboardEntry], _ selfRow: KnowledgePackLeaderboardEntry?) -> some View {
        let xp = selfRow?.experience ?? 0
        let rank = selfRow?.rank ?? 0
        return Group {
            VStack(alignment: .leading, spacing: px(12, scale)) {
                liveCard(scale)
                rankRow(scale, PackPageLogic.you, PackPageLogic.xpLine(xp), rank, true)
                if friends.isEmpty {
                    if ready {
                        VStack(spacing: px(8, scale)) {
                            ZStack {
                                Circle().fill(QlutchDarkTheme.surface(well)).frame(width: px(96.57, scale), height: px(96.57, scale))
                                detailImage("telescope").frame(width: px(57.57, scale), height: px(57.57, scale))
                            }
                            Text(PackPageLogic.emptyTitle).font(qlutchFont("NotoSansSC-Medium", px(18, scale))).foregroundStyle(cardInk).multilineTextAlignment(.center)
                            Text(PackPageLogic.emptyBody).font(qlutchFont("NotoSansSC-Regular", px(14, scale))).foregroundStyle(meta).multilineTextAlignment(.center)
                        }
                        .frame(maxWidth: .infinity)
                        .padding(.top, px(36, scale))
                        shareButton(scale)
                    }
                } else {
                    ForEach(friends, id: \.user_id) { friend in
                        rankRow(scale, friend.display_name, PackPageLogic.xpLine(friend.experience), friend.rank, false)
                    }
                }
            }
            .padding(.horizontal, px(16, scale))
            .padding(.top, px(16, scale))
            .padding(.bottom, px(128, scale))
        }
    }

    private func liveCard(_ scale: CGFloat) -> some View {
        HStack(spacing: px(12, scale)) {
            detailImage("gamepad").frame(width: px(37.14, scale), height: px(37.14, scale))
            VStack(alignment: .leading, spacing: px(2, scale)) {
                Text(PackPageLogic.liveTitle).font(qlutchFont("NotoSansSC-Medium", px(14, scale))).foregroundStyle(cardInk)
                Text(PackPageLogic.liveSub).font(qlutchFont("NotoSansSC-Regular", px(11, scale))).foregroundStyle(meta)
            }
            Spacer()
            Button { TopToastCenter.shared.showCapsule(PackPageLogic.toastClosed) } label: {
                Text(PackPageLogic.liveStart)
                    .font(qlutchFont("NotoSansSC-Medium", px(12, scale)))
                    .foregroundStyle(cardInk)
                    .padding(.horizontal, px(16, scale))
                    .frame(height: px(27.86, scale))
                    .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: px(14, scale)))
                    .overlay(RoundedRectangle(cornerRadius: px(14, scale)).stroke(liveLine, lineWidth: px(1, scale)))
            }
            .buttonStyle(.plain)
        }
        .padding(.horizontal, px(16, scale))
        .frame(height: px(98, scale))
        .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: px(16, scale)))
    }

    private func rankRow(_ scale: CGFloat, _ name: String, _ xp: String, _ rank: Int, _ you: Bool) -> some View {
        HStack(spacing: px(8, scale)) {
            Text(rank > 0 ? "\(rank)" : "–")
                .font(qlutchFont("NotoSansSC-Medium", px(14, scale)))
                .foregroundStyle(goldInk)
                .frame(width: px(40, scale), height: px(40, scale))
                .background(gold, in: Circle())
            if you {
                detailImage("avatar").frame(width: px(26, scale), height: px(26, scale)).clipShape(Circle())
            } else {
                Text(String(name.prefix(1)))
                    .font(qlutchFont("NotoSansSC-Medium", px(12, scale)))
                    .foregroundStyle(youGreen)
                    .frame(width: px(26, scale), height: px(26, scale))
                    .background(Color.white, in: Circle())
            }
            Text(name).font(qlutchFont("NotoSansSC-Medium", px(14, scale))).foregroundStyle(youGreen).lineLimit(1)
            Spacer(minLength: 0)
            Text(xp)
                .font(qlutchFont("NotoSansSC-Medium", px(12, scale)))
                .foregroundStyle(.white)
                .padding(.horizontal, px(10, scale))
                .padding(.vertical, px(3, scale))
                .background(youGreen, in: RoundedRectangle(cornerRadius: px(12, scale)))
        }
        .padding(.horizontal, px(8, scale))
        .frame(height: px(77.07, scale))
        .background(youWash, in: RoundedRectangle(cornerRadius: px(16, scale)))
    }

    private func shareButton(_ scale: CGFloat) -> some View {
        ActionButton(type: .Secondary, label: PackPageLogic.share, scale: scale, action: {
            ShareFlowCenter.shared.openPackShare(
                SharePackRequest(
                    title: snap.title,
                    sheets: "\(snap.cards.count) 张卡片",
                    packId: packId
                )
            )
        }) {
            glyph(.share, QlutchDarkTheme.ink(PublicTone.ink))
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, px(8, scale))
    }

    private func knowledgeSheet(_ scale: CGFloat) -> some View {
        ZStack {
            Color.black.opacity(0.3).ignoresSafeArea().onTapGesture { knowledge = false }
            VStack(spacing: px(8, scale)) {
                sheetRow(scale, "sheet-import", PackPageLogic.rowImport, PackPageLogic.subImport) { openImport() }
                sheetRow(scale, "sheet-cards", PackPageLogic.rowCards, PackPageLogic.subCards) { TopToastCenter.shared.showCapsule(PackPageLogic.toastClosed) }
                sheetRow(scale, "sheet-course", PackPageLogic.rowCourse, PackPageLogic.subCourse) { TopToastCenter.shared.showCapsule(PackPageLogic.toastClosed) }
                sheetRow(scale, "sheet-notes", PackPageLogic.rowNotes, PackPageLogic.subNotes) { TopToastCenter.shared.showCapsule(PackPageLogic.toastClosed) }
            }
            .padding(px(16, scale))
            .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: px(30.95, scale)))
            .contentShape(Rectangle())
            .onTapGesture {}
            .padding(.horizontal, px(16.1, scale))
        }
    }

    private func sheetRow(_ scale: CGFloat, _ art: String, _ title: String, _ subtitle: String, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: px(12, scale)) {
                detailImage(art).frame(width: px(40, scale), height: px(40, scale))
                VStack(alignment: .leading, spacing: px(2, scale)) {
                    Text(title).font(qlutchFont("NotoSansSC-Medium", px(18, scale))).foregroundStyle(QlutchDarkTheme.ink(sheetInk))
                    Text(subtitle).font(qlutchFont("NotoSansSC-Regular", px(14, scale))).foregroundStyle(sheetSub).lineLimit(2)
                }
                Spacer()
                glyph(.chevron, QlutchDarkTheme.muted(Color(red: 100 / 255, green: 116 / 255, blue: 139 / 255)))
                    .frame(width: px(8.36, scale), height: px(15.17, scale))
            }
            .padding(.horizontal, px(16, scale))
            .padding(.vertical, px(12, scale))
            .frame(maxWidth: .infinity)
            .frame(minHeight: px(94.7, scale))
            .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: px(21.05, scale)))
            .overlay(RoundedRectangle(cornerRadius: px(21.05, scale)).stroke(rowLine, lineWidth: px(1.86, scale)))
        }
        .buttonStyle(.plain)
    }

    private func openImport() {
        sheetPacks = PackPageLogic.sheetPacks(packId: packId, title: snap.title)
        knowledge = false
        importing = true
    }

    private func pairRows(_ items: [KnowledgeMaterialItem]) -> [[KnowledgeMaterialItem]] {
        stride(from: 0, to: items.count, by: 2).map { start in
            Array(items[start..<min(start + 2, items.count)])
        }
    }

    private func blank(_ value: String?) -> Bool {
        value?.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ?? true
    }

    private func detailImage(_ name: String) -> some View {
        Group {
            if let image = DetailArt.image(name) {
                Image(uiImage: image).resizable().scaledToFit()
            } else {
                QlutchDarkTheme.surface(well)
            }
        }
    }

    private func glyph(_ kind: Glyph, _ color: Color) -> some View {
        GlyphShape(kind: kind).stroke(color, style: StrokeStyle(lineWidth: 1.6, lineCap: .round, lineJoin: .round))
    }

    private var pageColor: Color { QlutchDarkTheme.page(Color(red: 249 / 255, green: 250 / 255, blue: 252 / 255)) }
    private var titleInk: Color { QlutchDarkTheme.ink(Color(red: 10 / 255, green: 16 / 255, blue: 24 / 255)) }
    private var cardInk: Color { QlutchDarkTheme.ink(Color(red: 17 / 255, green: 17 / 255, blue: 17 / 255)) }
    private var tabMuted: Color { QlutchDarkTheme.muted(Color(red: 93 / 255, green: 105 / 255, blue: 119 / 255)) }
    private var meta: Color { QlutchDarkTheme.muted(Color(red: 107 / 255, green: 114 / 255, blue: 128 / 255)) }
    private var sheetSub: Color { QlutchDarkTheme.muted(Color(red: 107 / 255, green: 117 / 255, blue: 129 / 255)) }
    private var sheetInk: Color { QlutchDarkTheme.ink(Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255)) }
    private var hairline: Color { Color(red: 231 / 255, green: 232 / 255, blue: 234 / 255) }
    private var youGreen: Color { Color(red: 22 / 255, green: 101 / 255, blue: 52 / 255) }
    private var youWash: Color { Color(red: 230 / 255, green: 249 / 255, blue: 237 / 255) }
    private var hintLine: Color { Color(red: 184 / 255, green: 229 / 255, blue: 199 / 255) }
    private var rowLine: Color { Color(red: 225 / 255, green: 232 / 255, blue: 240 / 255) }
    private var liveLine: Color { Color(red: 209 / 255, green: 213 / 255, blue: 219 / 255) }
    private var gold: Color { Color(red: 245 / 255, green: 196 / 255, blue: 81 / 255) }
    private var goldInk: Color { Color(red: 138 / 255, green: 90 / 255, blue: 0 / 255) }
    private var well: Color { Color(red: 241 / 255, green: 244 / 255, blue: 249 / 255) }
}

private extension String {
    var nilIfBlank: String? { isEmpty ? nil : self }
}

private enum Glyph { case back, share, more, search, plus, chevron }

private struct GlyphShape: Shape {
    let kind: Glyph
    func path(in rect: CGRect) -> Path {
        var path = Path()
        let w = rect.width
        let h = rect.height
        switch kind {
        case .back:
            path.move(to: CGPoint(x: rect.minX + w * 0.72, y: rect.minY + h * 0.12))
            path.addLine(to: CGPoint(x: rect.minX + w * 0.28, y: rect.minY + h * 0.5))
            path.addLine(to: CGPoint(x: rect.minX + w * 0.72, y: rect.minY + h * 0.88))
        case .chevron:
            path.move(to: CGPoint(x: rect.minX + w * 0.28, y: rect.minY + h * 0.12))
            path.addLine(to: CGPoint(x: rect.minX + w * 0.72, y: rect.minY + h * 0.5))
            path.addLine(to: CGPoint(x: rect.minX + w * 0.28, y: rect.minY + h * 0.88))
        case .share:
            path.move(to: CGPoint(x: rect.minX + w * 0.2, y: rect.minY + h * 0.42))
            path.addLine(to: CGPoint(x: rect.minX + w * 0.2, y: rect.minY + h * 0.86))
            path.addLine(to: CGPoint(x: rect.minX + w * 0.8, y: rect.minY + h * 0.86))
            path.addLine(to: CGPoint(x: rect.minX + w * 0.8, y: rect.minY + h * 0.42))
            path.move(to: CGPoint(x: rect.minX + w * 0.5, y: rect.minY + h * 0.62))
            path.addLine(to: CGPoint(x: rect.minX + w * 0.5, y: rect.minY + h * 0.12))
            path.move(to: CGPoint(x: rect.minX + w * 0.32, y: rect.minY + h * 0.3))
            path.addLine(to: CGPoint(x: rect.minX + w * 0.5, y: rect.minY + h * 0.12))
            path.addLine(to: CGPoint(x: rect.minX + w * 0.68, y: rect.minY + h * 0.3))
        case .more:
            for cx in [0.18, 0.5, 0.82] {
                let r = min(w, h) * 0.12
                path.addEllipse(in: CGRect(x: rect.minX + w * cx - r, y: rect.minY + h * 0.5 - r, width: r * 2, height: r * 2))
            }
        case .search:
            let r = w * 0.32
            path.addEllipse(in: CGRect(x: rect.minX + w * 0.42 - r, y: rect.minY + h * 0.42 - r, width: r * 2, height: r * 2))
            path.move(to: CGPoint(x: rect.minX + w * 0.64, y: rect.minY + h * 0.64))
            path.addLine(to: CGPoint(x: rect.minX + w * 0.88, y: rect.minY + h * 0.88))
        case .plus:
            path.move(to: CGPoint(x: rect.minX + w * 0.5, y: rect.minY + h * 0.12))
            path.addLine(to: CGPoint(x: rect.minX + w * 0.5, y: rect.minY + h * 0.88))
            path.move(to: CGPoint(x: rect.minX + w * 0.12, y: rect.minY + h * 0.5))
            path.addLine(to: CGPoint(x: rect.minX + w * 0.88, y: rect.minY + h * 0.5))
        }
        return path
    }
}

private enum DetailArt {
    static func image(_ name: String) -> UIImage? {
        if let url = Bundle.main.url(forResource: name, withExtension: "png", subdirectory: "PackDetailAssets") {
            return UIImage(contentsOfFile: url.path)
        }
        return UIImage(named: name)
    }
}

private func loadPack(accessToken: String, packId: String) async -> PackSnapshot {
    let api = QlutchClient(baseURL: ApiConfig.baseURL)
    // 带登录会话：过期先用 refresh_token 换新（当前有效 access token）。
    let token = await AuthSession.shared.validBearer(accessToken)
    guard let detail = try? await api.getKnowledgePack(pack_id: packId, bearer: token), detail.statusCode == 200, detail.body.owned_by_me else {
        return PackSnapshot(missing: true)
    }
    let map = try? await api.getKnowledgePackMap(pack_id: packId, bearer: token)
    let nodes = (map?.body.nodes ?? []).map { node in
        PackNodeView(id: node.node_id, kind: node.kind, title: node.title, crystal: node.crystal_state, cardCount: node.practice_card_count ?? 0, isCurrent: node.is_current == true, parentId: node.parent_id ?? "", progress: node.progress_percent, cardGeneration: node.card_generation_status)
    }
    let materials = (try? await api.listKnowledgePackMaterials(pack_id: packId, bearer: token))?.body.items ?? []
    let cards = (try? await api.listKnowledgePackPracticeCards(pack_id: packId, bearer: token))?.body.items ?? []
    let board = (try? await api.getKnowledgePackLeaderboard(pack_id: packId, bearer: token))?.body.items ?? []
    return PackSnapshot(title: detail.body.title, owned: true, nodes: nodes, materials: materials, cards: cards, board: board, missing: false)
}

private struct PackTitleBottomKey: PreferenceKey {
    static let defaultValue: CGFloat = .greatestFiniteMagnitude
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) { value = nextValue() }
}

private struct PackTabsBottomKey: PreferenceKey {
    static let defaultValue: CGFloat = .greatestFiniteMagnitude
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) { value = nextValue() }
}
