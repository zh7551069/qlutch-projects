import SwiftUI
import UIKit

enum ShellTab: Hashable {
    case home
    case live
    case packs
    case friends
    case profile
}

struct RootView: View {
    @State private var phase = "splash"
    @State private var purpose = FlowLogic.purposeRegister
    @State private var accessToken = ""
    @State private var pendingPack: String? = nil
    @State private var pendingLiveJoin: String? = nil
    @State private var showAiChat = false
    @State private var aiChatSessionId = ""
    @State private var openedCoursePackId: String? = nil
    @State private var openedCourseNodeId = ""
    @State private var homeCourseState = CourseLogic.initial(courseTitle: "")
    @State private var homeCourseTitle = ""
    @State private var aiChatPhotos: [URL] = []
    @State private var aiChatFromFlow = false
    @State private var aiChatLessonPackId = ""
    @State private var aiChatLessonRegen = false
    @State private var aiChatLessonCourseId = ""
    @State private var aiChatSelectStep = false

    @ObservedObject private var darkMode = DarkModeCenter.shared

    var body: some View {
        ZStack {
            phaseBody
            TopToastHost()
        }
        // Confirmed dark theme: no colorInvert. Status bar icons go light when active.
        .preferredColorScheme(darkMode.active ? .dark : nil)
        .background(QlutchDarkTheme.page(Color(red: 242/255, green: 245/255, blue: 247/255)).ignoresSafeArea())
        .task(id: accessToken) {
            ShareFlowCenter.shared.accessToken = accessToken
            guard !accessToken.isEmpty else { return }
            let res = await ShopRemote.load(bearer: accessToken)
            if res.ok, let snap = res.snapshot { DarkModeCenter.shared.apply(snap) }
        }
        .onReceive(NotificationCenter.default.publisher(for: .qlutchOpenMaterialsPack)) { note in
            if let id = note.object as? String, !id.isEmpty { openedPack = id }
        }
        .onOpenURL { url in
            if let code = PackLink.parseLiveJoin(url) {
                if phase == "home", !accessToken.isEmpty {
                    racingMode = .join
                    racingInitialCode = code
                    racingOpen = true
                } else {
                    pendingLiveJoin = code
                }
                NotificationCenter.default.post(name: Notification.Name("qlutchLiveJoin"), object: code)
            } else if let id = PackLink.parse(url) {
                pendingPack = id
                if phase == "home", !accessToken.isEmpty {
                    packId = id
                    NotificationCenter.default.post(name: .qlutchResetHomeExpand, object: nil)
                }
            }
        }
        .onChange(of: phase) { _, next in
            if next == "home", !accessToken.isEmpty {
                if let pendingPack {
                    packId = pendingPack
                    self.pendingPack = nil
                }
                if let code = pendingLiveJoin, !code.isEmpty {
                    racingMode = .join
                    racingInitialCode = code
                    racingOpen = true
                    pendingLiveJoin = nil
                }
            }
        }
        // 会话被清空（退出登录 / refresh 被服务端拒绝）→ 回登录页。
        .onReceive(AuthSession.shared.$sessionGeneration.dropFirst()) { _ in
            guard phase == "home" else { return }
            accessToken = ""
            purpose = FlowLogic.purposeLogin
            phase = "flow"
            DarkModeCenter.shared.clear()
        }
        .onReceive(NotificationCenter.default.publisher(for: .qlutchOpenAiChat)) { note in
            NotificationCenter.default.post(name: .qlutchResetHomeExpand, object: nil)
            aiChatPhotos = (note.object as? [URL]) ?? []
            aiChatSessionId = ""
            aiChatFromFlow = false
            showAiChat = true
        }
        .onReceive(NotificationCenter.default.publisher(for: .qlutchOpenAiChatLesson)) { note in
            let info = note.object as? [String: Any]
            aiChatLessonPackId = info?["packId"] as? String ?? ""
            aiChatLessonRegen = info?["regen"] as? Bool ?? false
            aiChatLessonCourseId = info?["courseId"] as? String ?? ""
            aiChatSelectStep = true
            aiChatPhotos = []
            aiChatSessionId = ""
            aiChatFromFlow = false
            showAiChat = true
        }
        .onReceive(NotificationCenter.default.publisher(for: .qlutchOpenAiChatSession)) { note in
            NotificationCenter.default.post(name: .qlutchResetHomeExpand, object: nil)
            aiChatPhotos = []
            aiChatSessionId = (note.object as? String) ?? ""
            aiChatFromFlow = false
            if !aiChatSessionId.isEmpty { showAiChat = true }
        }
        .fullScreenCover(isPresented: $showAiChat) {
            AiChatView(
                fromFlow: aiChatFromFlow,
                photoURLs: aiChatPhotos,
                initialSessionId: aiChatSessionId,
                lessonPackId: aiChatLessonPackId,
                selectStepCourse: aiChatSelectStep,
                openRegenConfirm: aiChatLessonRegen,
                lessonCourseId: aiChatLessonCourseId,
                onBack: { showAiChat = false; aiChatSessionId = "" },
                onDeletedHome: { showAiChat = false; phase = "home" },
                onOpenPack: { packId in
                    showAiChat = false
                    pendingPack = packId
                    if phase == "home" { /* PackLink via URL */ 
                        if let url = URL(string: "qlutch://pack/\(packId)") {
                            UIApplication.shared.open(url)
                        }
                    }
                },
                onGoHome: {
                    // Home-tab AI chat: course last screen / reminder continue returns to first bottom tab.
                    showAiChat = false
                    self.packId = nil
                    openedPack = nil
                    tab = .home
                }
            )
        }
    }

    /// 启动页之后的路由：已登录（有落盘会话：access 15 分钟 / refresh 30 天）直接进首页；
    /// 没有会话才走欢迎 + 登录流程。access 过期也没关系：首个请求会先用 refresh_token 换新。
    private func enterAfterSplash() {
        if AuthSession.shared.hasSession {
            accessToken = AuthSession.shared.storageKey()
            phase = "home"
        } else {
            phase = "welcome"
        }
    }

    private var importResultOverlay: some View {
        ImportResultHost { coursePack in
            if openedPack == nil && packId == nil {
                openedCoursePackId = coursePack
            }
        }
        .zIndex(12)
    }

    private func closeHomeCourse() {
        openedCoursePackId = nil
        openedCourseNodeId = ""
        homeCourseState = CourseLogic.initial(courseTitle: homeCourseTitle)
    }

    @ViewBuilder private var homeCourseOverlay: some View {
        if let coursePack = openedCoursePackId, !accessToken.isEmpty {
            CourseFlowView(
                courseTitle: homeCourseTitle.isEmpty ? "分步课程" : homeCourseTitle,
                scale: 1,
                state: $homeCourseState,
                onClose: { closeHomeCourse() },
                accessToken: accessToken,
                packId: coursePack,
                nodeId: openedCourseNodeId,
                fromChatEntry: false,
                restoreLoadingSafeArea: true,
                onDeleted: { closeHomeCourse() },
                onFinishedGoHome: {
                    closeHomeCourse()
                    tab = .home
                }
            )
            .ignoresSafeArea()
            .zIndex(40)
        }
    }

    @ViewBuilder private var phaseBody: some View {
        Group {
            if phase == "splash" {
                SplashView { enterAfterSplash() }
            } else if phase == "welcome" {
                WelcomeView(
                    onStart: { purpose = FlowLogic.purposeRegister; phase = "flow" },
                    onExisting: { purpose = FlowLogic.purposeLogin; phase = "flow" }
                )
            } else if phase == "flow" {
                FlowView(
                    purpose: purpose,
                    onHome: { token in
                        accessToken = token
                        phase = "home"
                    },
                    onLeave: { phase = "welcome" }
                )
            } else {
                shell
            }
        }
    }

    @State private var racingOpen = false
    @State private var racingMode: LiveEntryMode = .host
    @State private var racingInitialCode = ""
    @State private var tab = ShellTab.home
    @State private var homeDrawer = false
    @State private var openMeSettingsToken = 0
    @State private var homeImport = false
    @State private var homeSchool = false
    @State private var homeRecording = false
    @State private var packId: String? = nil
    @State private var openedPack: String? = nil
    @State private var beginOpen = false
    // 首页右下圆形按钮（开始学习）→「选择课程」弹框；选定来源后落到已有的 ImportSheetHost 入口。
    @State private var lessonPickOpen = false
    @State private var pendingImport: ImportEntry? = nil
    @State private var beginExpanded = false
    @State private var packPickOpen = false
    @State private var selectedPackId: String? = nil
    @State private var catalogPacks: [CatalogPack] = []
    @State private var openPointPickOnArrive = false
    @State private var autoStartPractice = false
    @State private var returnToPackPick = false
    @State private var learnMode = LearnMode.memory
    @State private var streakCalendarOpen = false
    @State private var streakSnapshot: StreakSnapshot? = nil
    // 首页顶部金币、连胜日历左上角冰晶进入的商城。shopFromCalendar 为真时，返回回到仍打开的连胜日历。
    @State private var shopOpen = false
    @State private var shopFromCalendar = false
    // 从这两个入口的商城进入设置：设置画在「我的」里，返回时回到商城和原来的 Tab。
    @State private var shopSettingsOpen = false
    @State private var shopSettingsToken = 0
    @State private var shopReturnTab = ShellTab.home
    @State private var hidesDock = false
    @State private var tabContentWidth: CGFloat = 390
    @State private var tabSafeBottom: CGFloat = 0

    private func showDevNotice() {
        TopToastCenter.shared.showCapsule(ShellCopy.pendingDev)
    }

    private func openRacingFromHome() {
        let packs = HomeV1Cache.shared.peek(accessToken)?.packs.count ?? -1
        switch LiveRules.hasOwnedPack(count: packs < 0 ? nil : packs, catalogReady: packs >= 0) {
        case .ok: racingMode = .host; racingInitialCode = ""; racingOpen = true
        case .none, .notReady: TopToastCenter.shared.show(message: LiveRules.noPack, kind: .warning)
        }
    }

    private func openRacingFromPack() {
        Task {
            let mine = await ShellRemote.mine(bearer: accessToken)
            let count = mine.ok ? (mine.value?.count ?? 0) : -1
            await MainActor.run {
                switch LiveRules.hasOwnedPack(count: count < 0 ? nil : count, catalogReady: count >= 0) {
                case .ok: racingMode = .host; racingInitialCode = ""; racingOpen = true
                case .none, .notReady: TopToastCenter.shared.show(message: LiveRules.noPack, kind: .warning)
                }
            }
        }
    }


    private var shell: some View {
        ZStack(alignment: .bottom) {
            Group {
                switch tab {
                case .home:
                    HomeV1Screen(
                        accessToken: accessToken,
                        onDrawerChange: { homeDrawer = $0 },
                        onImportChange: { homeImport = $0 },
                        onSchoolChange: { homeSchool = $0 },
                        onBeginLearn: { if !homeDrawer && !homeImport && !homeSchool { learnFlowHaptic(); learnFlowAnimate { beginOpen = true } } },
                        onOpenStreakCalendar: { streakCalendarOpen = true },
                        onOpenShop: { shopFromCalendar = false; shopOpen = true },
                        onOpenLive: { openRacingFromHome() },
                        onOpenPack: { id in
                            if !id.isEmpty {
                                // 普通进详情不得沿用「接着学」残留的 autoStart，否则会直接进答题页。
                                autoStartPractice = false
                                openPointPickOnArrive = false
                                returnToPackPick = false
                                openedPack = id
                                NotificationCenter.default.post(name: .qlutchResetHomeExpand, object: nil)
                            }
                        },
                        onContinuePractice: { id in
                            if !id.isEmpty {
                                autoStartPractice = true
                                openedPack = id
                                NotificationCenter.default.post(name: .qlutchResetHomeExpand, object: nil)
                            }
                        },
                        onContinueCourse: { packId, courseId, nodeId in
                            if !packId.isEmpty && !courseId.isEmpty {
                                openedCoursePackId = packId
                                NotificationCenter.default.post(name: .qlutchResetHomeExpand, object: nil)
                                openedCourseNodeId = nodeId
                                homeCourseTitle = ""
                                homeCourseState = CourseLogic.initial(courseTitle: homeCourseTitle)
                            }
                        },
                        onOpenChatSession: { sessionId in
                            if !sessionId.isEmpty {
                                NotificationCenter.default.post(name: .qlutchOpenAiChatSession, object: sessionId)
                            }
                        },
                        onOpenSettings: {
                            tab = .profile
                            openMeSettingsToken += 1
                        },
                        pendingImport: pendingImport,
                        onPendingImportConsumed: { pendingImport = nil },
                        // 首页圆钮提到壳层、画在底部 Tab 渐变遮罩之上，这里不再重复画页面内悬浮球。
                        showFab: false,
                        onRecordingChange: { homeRecording = $0 }
                    )
                case .live:
                    LiveHomePage(accessToken: accessToken)
                case .profile:
                    MeHomePage(accessToken: accessToken, hidesDock: $hidesDock, openSettingsToken: openMeSettingsToken, onLogout: { AuthSession.shared.logout() }, onOpenLive: { tab = .live }, shopSettingsToken: shopSettingsToken, onShopSettingsBack: {
                        shopSettingsToken = 0
                        shopSettingsOpen = false
                        tab = shopReturnTab
                        shopOpen = true
                    })
                case .packs:
                    PackHomePage(accessToken: accessToken, onLive: { openRacingFromPack() }, onOpenPack: { id in
                        autoStartPractice = false
                        openPointPickOnArrive = false
                        returnToPackPick = false
                        openedPack = id
                    })
                case .friends:
                    FriendsPage(accessToken: accessToken, onLive: { tab = .live })
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            homeCourseOverlay
            if let packId, !accessToken.isEmpty {
                PackPage(
                    accessToken: accessToken,
                    packId: packId,
                    onLeave: { self.packId = nil },
                    onGoHome: {
                        self.packId = nil
                        openedPack = nil
                        tab = .home
                    }
                )
            } else if let openedPack, !accessToken.isEmpty {
                PackPage(
                    accessToken: accessToken,
                    packId: openedPack,
                    onLeave: {
                        self.openedPack = nil
                        openPointPickOnArrive = false
                        autoStartPractice = false
                        returnToPackPick = false
                    },
                    onGoHome: {
                        self.openedPack = nil
                        tab = .home
                    },
                    autoOpenPointPick: openPointPickOnArrive,
                    onAutoOpenPointPickConsumed: { openPointPickOnArrive = false },
                    autoStartPractice: autoStartPractice,
                    onAutoStartPracticeConsumed: { autoStartPractice = false },
                    onPointPickBack: returnToPackPick ? {
                        self.openedPack = nil
                        learnFlowAnimate { packPickOpen = true }
                        returnToPackPick = false
                    } : nil
                )
            }
            
            if beginOpen && tab == .home && !homeSchool && (packId == nil || accessToken.isEmpty) && openedPack == nil {
                LearnModeSheet(
                    mode: learnMode,
                    expanded: beginExpanded,
                    // 点选「AI私教」仅选中，不直接弹选择课程；需再点下方「开始学习」才弹（见 onStart）。
                    onMode: { learnMode = $0 },
                    onExpand: {
                        learnFlowAnimate { beginExpanded = true }
                        learnFlowHaptic()
                    },
                    onStart: {
                        if learnMode == .memory {
                            beginOpen = false
                            learnFlowAnimate { packPickOpen = true }
                        } else if learnMode == .tutor {
                            beginOpen = false
                            lessonPickOpen = true
                        } else {
                            showDevNotice()
                        }
                    },
                    onLiveRow: { tab = .live },
                    onParked: { showDevNotice() },
                    onDismiss: { beginOpen = false }
                )
                .transition(.move(edge: .bottom).combined(with: .opacity))
                .zIndex(3)
            }
            if packPickOpen && tab == .home && !homeSchool && (packId == nil || accessToken.isEmpty) && openedPack == nil {
                PackPickSheet(
                    packs: catalogPacks.map { PackPickItem(id: $0.pack_id, title: $0.title, barHex: $0.color, cardCount: Int($0.card_count)) },
                    selectedId: selectedPackId,
                    onSelect: { selectedPackId = $0 },
                    onStart: {
                        let id = LearnFlowLogic.resolveStartPackId(
                            selectedId: selectedPackId,
                            firstId: catalogPacks.first?.pack_id
                        )
                        guard let id else {
                            showDevNotice()
                            return
                        }
                        packPickOpen = false
                        returnToPackPick = true
                        openPointPickOnArrive = true
                        openedPack = id
                        NotificationCenter.default.post(name: .qlutchResetHomeExpand, object: nil)
                        learnFlowHaptic()
                    },
                    onDismiss: { learnFlowAnimate { packPickOpen = false } }
                )
                .transition(.move(edge: .bottom).combined(with: .opacity))
                .zIndex(3)
                // 选择学习方式在点「开始学习」时卸掉，挂在它上面的 .task 会被取消。
                // 拉取留在选择知识包打开期间完成。
                .task(id: accessToken) {
                    guard LearnFlowLogic.loadsMyPacks(packPickOpen: packPickOpen, accessToken: accessToken) else { return }
                    let load = await ShellRemote.mine(bearer: accessToken)
                    guard let applied = LearnFlowLogic.applyMineCatalog(
                        ok: load.ok,
                        rows: load.value,
                        id: { $0.pack_id },
                        selectedId: selectedPackId
                    ) else { return }
                    catalogPacks = applied.rows
                    selectedPackId = applied.selectedId
                }
            }
            if !homeDrawer && !homeImport && !homeSchool && (packId == nil || accessToken.isEmpty) && openedPack == nil && !hidesDock {
                tabFooter
            }
            // 首页右下角圆钮：画在底部 Tab（含渐变透明遮罩）之上，不再被遮罩盖住一部分；
            // 抽屉 / 导入、录音、学校页 / 二级弹层打开时不显示。
            if tab == .home && !homeDrawer && !homeImport && !homeSchool && !homeRecording && (packId == nil || accessToken.isEmpty) && openedPack == nil {
                let fabScale = PublicScale.of(tabContentWidth)
                HomeV1FloatingButton(scale: fabScale) {
                    if !homeDrawer && !homeImport && !homeSchool {
                        learnFlowHaptic()
                        learnFlowAnimate { beginOpen = true }
                    }
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomTrailing)
                .padding(.trailing, 24.24 * fabScale)
                .padding(.bottom, TabBarMetrics.px(TabBarMetrics.frameHeight, tabContentWidth) + tabSafeBottom + 12 * fabScale)
            }
            // 「选择课程」弹框（附件 1）：搜索 + 「我想学…」卡；点「+」弹出来源 pop 弹框（附件 2）。
            if lessonPickOpen && tab == .home && !homeSchool && (packId == nil || accessToken.isEmpty) && openedPack == nil {
                LessonPickSheet(
                    onDismiss: { lessonPickOpen = false },
                    onSource: { source in
                        switch source {
                        case .pdf, .powerpoint:
                            lessonPickOpen = false
                            pendingImport = .file
                        case .photo:
                            lessonPickOpen = false
                            pendingImport = .photo
                        case .notes:
                            lessonPickOpen = false
                            pendingImport = .note
                        case .youtube:
                            lessonPickOpen = false
                            pendingImport = .video
                        case .equation:
                            // 公式解析暂无对应导入链路：同其它占位入口一样提示「功能待开发」。
                            showDevNotice()
                        }
                    },
                    onSend: { _ in showDevNotice() },
                    // 「继续学」= 首页快照「接着学」里进行中的条目（HomeV1Cache 为首页最近一次加载结果）；
                    // 离线演示 / 快照不可用时用 demo 示例数据（覆盖多种卡片类型），服务端快照为空则不显示。
                    resume: StudyResumeLogic.resume(HomeV1Cache.shared.peek(accessToken)?.presentation),
                    onResume: { item in
                        // 点「继续学」卡片：收起弹框，打开对应知识包详情。
                        lessonPickOpen = false
                        if !item.packId.isEmpty {
                            autoStartPractice = false
                            openPointPickOnArrive = false
                            returnToPackPick = false
                            openedPack = item.packId
                            NotificationCenter.default.post(name: .qlutchResetHomeExpand, object: nil)
                        }
                    }
                )
                .zIndex(4)
            }
            ShareFlowHost()
                .zIndex(9)
            importResultOverlay
            // 连胜日历画在底部 Tab 和右下角圆钮之后，弹框盖住这两处；zIndex 高于其它壳层弹层。
            Group {
            if streakCalendarOpen && !shopSettingsOpen {
                Color.clear.onAppear {
                    Task {
                        let key = StreakLocalCache.userKey(from: accessToken)
                        if let cached = StreakLocalCache.load(userKey: key) { await MainActor.run { streakSnapshot = cached } }
                        if let remote = await StreakRemote.get(accessToken: accessToken) {
                            StreakLocalCache.save(userKey: key, data: remote.raw)
                            await MainActor.run { streakSnapshot = remote.snapshot }
                        } else if streakSnapshot == nil {
                            await MainActor.run {
                                TopToastCenter.shared.showCapsule("网络异常，请重试")
                                streakCalendarOpen = false
                            }
                        }
                    }
                }
                if let snap = streakSnapshot {
                    StreakCalendarSheet(
                        snapshot: snap,
                        onDismiss: { streakCalendarOpen = false; streakSnapshot = nil },
                        onGoLearn: {
                            streakCalendarOpen = false
                            streakSnapshot = nil
                            tab = .home
                            beginOpen = true
                        },
                        onTapMissedDay: { day in
                            Task {
                                if (streakSnapshot?.repairInventory ?? 0) <= 0 {
                                    await MainActor.run { TopToastCenter.shared.showCapsule("修复道具库存为0，请到商城购买") }
                                    return
                                }
                                let (ok, reason) = await StreakRemote.repair(accessToken: accessToken, day: day)
                                if ok, let refreshed = await StreakRemote.get(accessToken: accessToken) {
                                    let key = StreakLocalCache.userKey(from: accessToken)
                                    StreakLocalCache.save(userKey: key, data: refreshed.raw)
                                    await MainActor.run { streakSnapshot = refreshed.snapshot }
                                } else if reason == "empty" {
                                    await MainActor.run { TopToastCenter.shared.showCapsule("修复道具库存为0，请到商城购买") }
                                } else {
                                    await MainActor.run { TopToastCenter.shared.showCapsule("网络异常、请重试") }
                                }
                            }
                        },
                        onOpenShop: { shopFromCalendar = true; shopOpen = true }
                    )
                }
            }
            }
            .zIndex(10)
            // 新入口的商城画在连胜日历（zIndex 10）之上；从冰晶进入时日历保持打开，返回后仍看到日历。
            if shopOpen {
                ShopFlow(
                    accessToken: accessToken,
                    onBack: { shopOpen = false },
                    onOpenSettings: {
                        shopOpen = false
                        shopSettingsOpen = true
                        shopReturnTab = tab
                        tab = .profile
                        shopSettingsToken += 1
                    },
                    onOpenLive: {
                        shopOpen = false
                        if shopFromCalendar {
                            streakCalendarOpen = false
                            streakSnapshot = nil
                        }
                        tab = .live
                    }
                )
                .zIndex(11)
            }
        }
                .onReceive(NotificationCenter.default.publisher(for: Notification.Name("qlutchLiveJoin"))) { note in
            if let code = note.object as? String, !code.isEmpty {
                racingMode = .join
                racingInitialCode = code
                racingOpen = true
            }
        }
        .fullScreenCover(isPresented: $racingOpen) {
            LiveHostView(accessToken: accessToken, mode: racingMode, initialCode: racingInitialCode, onClose: { racingOpen = false; racingInitialCode = "" })
        }
.onChange(of: tab) { _, next in
            if next != .home {
                NotificationCenter.default.post(name: .qlutchResetHomeExpand, object: nil)
                learnFlowAnimate {
                    beginOpen = false
                    packPickOpen = false
                }
                lessonPickOpen = false
            }
            if next != .profile { hidesDock = false }
        }
        .onChange(of: homeDrawer) { _, open in
            if open { learnFlowAnimate { beginOpen = false; packPickOpen = false }; lessonPickOpen = false }
        }
        .onChange(of: homeImport) { _, open in
            if open { learnFlowAnimate { beginOpen = false; packPickOpen = false }; lessonPickOpen = false }
        }
        .onChange(of: homeSchool) { _, open in
            if open { learnFlowAnimate { beginOpen = false; packPickOpen = false }; lessonPickOpen = false }
        }
        .onOpenURL { url in
            if let code = PackLink.parseLiveJoin(url) {
                if accessToken.isEmpty {
                    // keep for after login if needed
                }
                racingMode = .join
                racingInitialCode = code
                racingOpen = true
            } else if let id = PackLink.parse(url) {
                packId = id
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(HomeTone.page)
        .background {
            GeometryReader { proxy in
                Color.clear.preference(key: TabContentWidthKey.self, value: proxy.size.width)
            }
        }
        .background(WindowSafeBottom { tabSafeBottom = $0 })
        .onPreferenceChange(TabContentWidthKey.self) { tabContentWidth = $0 }
        .ignoresSafeArea(edges: .bottom)
        .environment(\.tabContentWidth, tabContentWidth)
        .environment(\.tabSafeBottom, tabSafeBottom)
    }

    private var tabFooter: some View {
        let width = tabContentWidth
        let px = { (design: CGFloat) in TabBarMetrics.px(design, width) }
        let index = TabBarMetrics.index(tab)
        // 底部 tab 下的渐变遮罩（与顶部 header 渐变方向相反：上透明 → 下页面底色）：
        // tab 悬空处不再割裂，内容（文字/卡片）滚到 tab 下方时先渐隐进页面底色；首页 #F2F5F7，其余 tab 为 ShellTone.page。
        let page = tab == .home ? QlutchTone.page : ShellTone.page
        let fade = px(TabBarMetrics.footerFade)
        let frameH = px(TabBarMetrics.frameHeight)
        let solidStop = fade / max(fade + frameH + tabSafeBottom, 1)
        return ZStack(alignment: .bottom) {
            LinearGradient(
                stops: [
                    .init(color: page.opacity(0), location: 0),
                    .init(color: page, location: min(max(solidStop, 0), 0.95)),
                    .init(color: page, location: 1),
                ],
                startPoint: .top,
                endPoint: .bottom
            )
            .frame(maxWidth: .infinity)
            .frame(height: fade + frameH + tabSafeBottom)
            .allowsHitTesting(false)
            ZStack(alignment: .top) {
                ZStack(alignment: .topLeading) {
                    RoundedRectangle(cornerRadius: px(TabBarMetrics.islandRadius))
                        .fill(QlutchDarkTheme.surface(Color.white))
                        .shadow(
                            color: HomeTone.tabShadow,
                            radius: px(TabBarMetrics.islandShadowRadius),
                            x: 0,
                            y: px(TabBarMetrics.islandShadowY)
                        )
                    BridgeTab(title: "首页", art: HomeArt.tabHome, selected: tab == .home, slot: .home, contentWidth: width) { tab = .home }
                    BridgeTab(title: "Live", art: HomeArt.tabPractice, selected: tab == .live, slot: .practice, contentWidth: width) { tab = .live }
                    BridgeTab(title: "知识包", art: HomeArt.tabPk, selected: tab == .packs, slot: .center, contentWidth: width) { tab = .packs }
                    BridgeTab(title: "好友", art: HomeArt.tabFriends, selected: tab == .friends, slot: .friends, contentWidth: width) { tab = .friends }
                    BridgeTab(title: "我的", art: HomeArt.tabMe, selected: tab == .profile, slot: .profile, contentWidth: width) { tab = .profile }
                }
                .padding(.horizontal, px(TabBarMetrics.islandX))
                .padding(.top, px(TabBarMetrics.islandY))
                .padding(.bottom, px(TabBarMetrics.componentBottom))
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                TabBumpShadow(contentWidth: width)
                TabCenterBump(contentWidth: width, selected: tab == .packs) { tab = .packs }
                RoundedRectangle(cornerRadius: px(TabBarMetrics.markRadius))
                    .fill(HomeTone.brand)
                    .frame(width: px(TabBarMetrics.markWidth), height: px(TabBarMetrics.markHeight))
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomLeading)
                    .offset(x: px(TabBarMetrics.markLeftFor(index)), y: -px(TabBarMetrics.markBottomInset))
                    .allowsHitTesting(false)
            }
            .frame(width: px(TabBarMetrics.frameWidth), height: frameH)
            .frame(maxWidth: .infinity)
            .padding(.bottom, tabSafeBottom)
        }
        .frame(maxWidth: .infinity)
    }

}

struct HomeTabIcon: View {
    let name: String
    let fallback: String

    var body: some View {
        if let image = HomeImage.uiImage(name) {
            Image(uiImage: image).resizable().scaledToFit()
        } else {
            Image(systemName: fallback)
        }
    }
}

enum TabBarMetrics {
    static let designWidth: CGFloat = 390
    static let scaleCap: CGFloat = 430
    static let frameWidth: CGFloat = 390
    static let frameHeight: CGFloat = 81.6
    static let islandWidth: CGFloat = 358
    static let islandHeight: CGFloat = 54.4
    static let islandX: CGFloat = 16
    static let islandY: CGFloat = 14.4
    static let islandRadius: CGFloat = 27.2
    static let componentBottom: CGFloat = 12.8
    static let islandShadowRadius: CGFloat = 20
    static let islandShadowY: CGFloat = 6
    static let bumpDiameter: CGFloat = 56
    static let bumpY: CGFloat = 1.6
    static let bumpShadowRadius: CGFloat = 10
    static let bumpShadowY: CGFloat = 2
    static let bumpIcon: CGFloat = 49.6
    static let bumpIconTop: CGFloat = 8.8
    /// 底部 tab 上方渐隐区高度（设计 px）：背景从透明渐变到当前页面底色，内容滚到悬空 tab 下方时渐隐，不再割裂。
    static let footerFade: CGFloat = 32
    static let markWidth: CGFloat = 16
    static let markHeight: CGFloat = 2.4
    static let markRadius: CGFloat = 1.2
    static let markGap: CGFloat = 4
    static let source: CGFloat = 1024
    // 第 2 个（Live）为摇杆 3bca…（ink 528×774）：glyphSize/glyphY 按其 ink 反算，使可见 ink 高 = 第 1 个（首页）
    // 的可见 ink 高（(924−100)×38.13/1024 = 30.683）→ 40.59×774/1024 = 30.680，ink 顶缘 7.30+125×40.59/1024 = 12.255（= 首页 12.254）。
    static let glyphSize: [CGFloat] = [38.13, 40.59, 0, 46.93, 48.38]
    static let glyphY: [CGFloat] = [8.53, 7.30, 0, 4.53, 3.41]
    // Exclusive pixel bounds of opaque ink (alpha > 16). Center is unused.
    static let inkLeft: [CGFloat] = [82, 248, 0, 109, 173]
    static let inkTop: [CGFloat] = [100, 125, 0, 184, 108]
    static let inkRight: [CGFloat] = [943, 776, 0, 917, 852]
    static let inkBottom: [CGFloat] = [924, 899, 0, 841, 917]

    /// 可见 ink 高度（island 设计 px）：第 1、2 个按同一高度对齐（摇杆 = 首页图标）。
    static func visibleHeight(_ index: Int) -> CGFloat {
        (inkBottom[index] - inkTop[index]) * glyphSize[index] / source
    }

    static func scale(for contentWidth: CGFloat) -> CGFloat {
        let safe = contentWidth.isFinite && contentWidth > 0 ? contentWidth : designWidth
        return min(safe, scaleCap) / designWidth
    }

    static func px(_ designPx: CGFloat, _ contentWidth: CGFloat) -> CGFloat {
        designPx * scale(for: contentWidth)
    }

    static func index(_ tab: ShellTab) -> Int {
        switch tab {
        case .home: return 0
        case .live: return 1
        case .packs: return 2
        case .friends: return 3
        case .profile: return 4
        }
    }

    static func visibleWidth(_ index: Int) -> CGFloat {
        if index == 2 { return bumpDiameter }
        return (inkRight[index] - inkLeft[index]) * glyphSize[index] / source
    }

    private static func freeLeft() -> CGFloat {
        islandWidth / 2 - bumpDiameter / 2 - visibleWidth(0) - visibleWidth(1)
    }

    private static func freeRight() -> CGFloat {
        islandWidth / 2 - bumpDiameter / 2 - visibleWidth(3) - visibleWidth(4)
    }

    static func sideMargin() -> CGFloat { (freeLeft() + freeRight()) / 6 }

    static func gapLeft() -> CGFloat { (freeLeft() - sideMargin()) / 2 }

    static func gapRight() -> CGFloat { (freeRight() - sideMargin()) / 2 }

    static func visibleLeft(_ index: Int) -> CGFloat {
        let circleLeft = (islandWidth - bumpDiameter) / 2
        switch index {
        case 0: return sideMargin()
        case 1: return sideMargin() + visibleWidth(0) + gapLeft()
        case 2: return circleLeft
        case 3: return circleLeft + bumpDiameter + gapRight()
        case 4: return circleLeft + bumpDiameter + gapRight() + visibleWidth(3) + gapRight()
        default:
            preconditionFailure("tab \(index)")
        }
    }

    static func imageLeft(_ index: Int) -> CGFloat {
        visibleLeft(index) - inkLeft[index] * glyphSize[index] / source
    }

    static func visibleBottom(_ index: Int) -> CGFloat {
        if index == 2 { return bumpY + bumpDiameter }
        return islandY + glyphY[index] + inkBottom[index] * glyphSize[index] / source
    }

    static func visibleCenter(_ index: Int) -> CGFloat {
        islandX + visibleLeft(index) + visibleWidth(index) / 2
    }

    static func lowestVisibleBottom() -> CGFloat {
        (0...4).map { visibleBottom($0) }.max() ?? 0
    }

    static func markLeftFor(_ index: Int) -> CGFloat {
        visibleCenter(index) - markWidth / 2
    }

    static var markBottomInset: CGFloat { frameHeight - markTop(0) - markHeight }

    static func markTop(_ index: Int) -> CGFloat {
        precondition((0...4).contains(index))
        return lowestVisibleBottom() + markGap
    }
}

private struct TabContentWidthKey: PreferenceKey {
    static let defaultValue: CGFloat = 390
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) {
        value = nextValue()
    }
}

private struct TabContentWidthEnv: EnvironmentKey {
    static let defaultValue: CGFloat = 390
}

private struct TabSafeBottomEnv: EnvironmentKey {
    static let defaultValue: CGFloat = 0
}

extension EnvironmentValues {
    var tabContentWidth: CGFloat {
        get { self[TabContentWidthEnv.self] }
        set { self[TabContentWidthEnv.self] = newValue }
    }
    var tabSafeBottom: CGFloat {
        get { self[TabSafeBottomEnv.self] }
        set { self[TabSafeBottomEnv.self] = newValue }
    }
}

private struct WindowSafeBottom: UIViewRepresentable {
    var onChange: (CGFloat) -> Void

    func makeUIView(context: Context) -> Probe {
        Probe(onChange: onChange)
    }

    func updateUIView(_ uiView: Probe, context: Context) {
        uiView.onChange = onChange
        uiView.report()
    }

    final class Probe: UIView {
        var onChange: (CGFloat) -> Void
        private var last: CGFloat = -1

        init(onChange: @escaping (CGFloat) -> Void) {
            self.onChange = onChange
            super.init(frame: .zero)
            isUserInteractionEnabled = false
            backgroundColor = .clear
        }

        required init?(coder: NSCoder) {
            fatalError("init(coder:) has not been implemented")
        }

        override func didMoveToWindow() {
            super.didMoveToWindow()
            report()
        }

        override func layoutSubviews() {
            super.layoutSubviews()
            report()
        }

        func report() {
            let bottom = window?.safeAreaInsets.bottom ?? 0
            guard bottom != last else { return }
            last = bottom
            let callback = onChange
            DispatchQueue.main.async { callback(bottom) }
        }
    }
}


