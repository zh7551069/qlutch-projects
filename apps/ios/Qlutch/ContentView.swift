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

    var body: some View {
        ZStack {
            phaseBody
            TopToastHost()
        }
        .task(id: accessToken) { ShareFlowCenter.shared.accessToken = accessToken }
        .onOpenURL { url in
            if let id = PackLink.parse(url) {
                pendingPack = id
                if phase == "home", !accessToken.isEmpty {
                    packId = id
                }
            }
        }
        .onChange(of: phase) { _, next in
            if next == "home", let pendingPack, !accessToken.isEmpty {
                packId = pendingPack
                self.pendingPack = nil
            }
        }
    }

    @ViewBuilder private var phaseBody: some View {
        Group {
            if phase == "splash" {
                SplashView { phase = "welcome" }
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

    @State private var tab = ShellTab.home
    @State private var homeDrawer = false
    @State private var openMeSettingsToken = 0
    @State private var homeImport = false
    @State private var homeSchool = false
    @State private var packId: String? = nil
    @State private var openedPack: String? = nil
    @State private var beginOpen = false
    @State private var beginExpanded = false
    @State private var packPickOpen = false
    @State private var selectedPackId: String? = nil
    @State private var catalogPacks: [CatalogPack] = []
    @State private var openPointPickOnArrive = false
    @State private var returnToPackPick = false
    @State private var learnMode = LearnMode.memory
    @State private var hidesDock = false
    @State private var tabContentWidth: CGFloat = 390
    @State private var tabSafeBottom: CGFloat = 0

    private func showDevNotice() {
        TopToastCenter.shared.showCapsule(ShellCopy.pendingDev)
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
                        onOpenSettings: {
                            tab = .profile
                            openMeSettingsToken += 1
                        }
                    )
                case .live:
                    LiveHomePage(accessToken: accessToken)
                case .profile:
                    MeHomePage(accessToken: accessToken, hidesDock: $hidesDock, openSettingsToken: openMeSettingsToken)
                case .packs:
                    PackHomePage(accessToken: accessToken, onLive: { tab = .live }, onOpenPack: { openedPack = $0 })
                case .friends:
                    FriendsPage(accessToken: accessToken, onLive: { tab = .live })
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            if let packId, !accessToken.isEmpty {
                PackPage(accessToken: accessToken, packId: packId, onLeave: { self.packId = nil })
            } else if let openedPack, !accessToken.isEmpty {
                PackPage(
                    accessToken: accessToken,
                    packId: openedPack,
                    onLeave: {
                        self.openedPack = nil
                        openPointPickOnArrive = false
                        returnToPackPick = false
                    },
                    autoOpenPointPick: openPointPickOnArrive,
                    onAutoOpenPointPickConsumed: { openPointPickOnArrive = false },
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
                    onMode: { learnMode = $0 },
                    onExpand: {
                        learnFlowAnimate { beginExpanded = true }
                        learnFlowHaptic()
                    },
                    onStart: {
                        if learnMode == .memory {
                            beginOpen = false
                            learnFlowAnimate { packPickOpen = true }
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
            ShareFlowHost()
                .zIndex(9)
        }
        .onChange(of: tab) { _, next in
            if next != .home {
                learnFlowAnimate {
                    beginOpen = false
                    packPickOpen = false
                }
            }
            if next != .profile { hidesDock = false }
        }
        .onChange(of: homeDrawer) { _, open in
            if open { learnFlowAnimate { beginOpen = false; packPickOpen = false } }
        }
        .onChange(of: homeImport) { _, open in
            if open { learnFlowAnimate { beginOpen = false; packPickOpen = false } }
        }
        .onChange(of: homeSchool) { _, open in
            if open { learnFlowAnimate { beginOpen = false; packPickOpen = false } }
        }
        .onOpenURL { url in
            if let id = PackLink.parse(url) {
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
        // 原始 APP dock（2026-12-16 结构对比报告）：全宽白带 80pt 贴底 + 顶部 1pt 分隔线，
        // 5 个图标等距平铺（中心 0.098/0.3/0.5/0.7/0.9W），当前项背后浅灰胶囊 68.7×37 r18.5。
        // 无悬浮胶囊、无中央凸起、无下划线 mark。
        return ZStack(alignment: .topLeading) {
            Color.white
            Rectangle()
                .fill(HomeTone.line)
                .frame(height: px(1))
                .frame(maxWidth: .infinity, alignment: .top)
            RoundedRectangle(cornerRadius: px(TabBarMetrics.highlightRadius))
                .fill(Color(red: 241 / 255, green: 244 / 255, blue: 249 / 255))
                .frame(width: px(TabBarMetrics.highlightWidth), height: px(TabBarMetrics.highlightHeight))
                .offset(x: px(TabBarMetrics.highlightLeft(index)), y: px(TabBarMetrics.highlightY))
                .allowsHitTesting(false)
            BridgeTab(title: "首页", art: HomeArt.tabHome, selected: tab == .home, slot: .home, contentWidth: width) { tab = .home }
            BridgeTab(title: "Live", art: HomeArt.tabPractice, selected: tab == .live, slot: .practice, contentWidth: width) { tab = .live }
            BridgeTab(title: "知识包", art: HomeArt.tabPk, selected: tab == .packs, slot: .center, contentWidth: width) { tab = .packs }
            BridgeTab(title: "好友", art: HomeArt.tabFriends, selected: tab == .friends, slot: .friends, contentWidth: width) { tab = .friends }
            BridgeTab(title: "我的", art: HomeArt.tabMe, selected: tab == .profile, slot: .profile, contentWidth: width) { tab = .profile }
        }
        .frame(width: px(TabBarMetrics.frameWidth), height: px(TabBarMetrics.frameHeight))
        .frame(maxWidth: .infinity)
        .padding(.bottom, tabSafeBottom)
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
    static let frameHeight: CGFloat = 80
    static let centerFirst: CGFloat = 38.22
    static let centerPitch: CGFloat = 78.39
    static let highlightWidth: CGFloat = 68.7
    static let highlightHeight: CGFloat = 37
    static let highlightRadius: CGFloat = 18.5
    static let highlightY: CGFloat = 21.5
    static let source: CGFloat = 1024
    // Visible ink width per icon follows the original screenshots: 32.2/28.2/29.7/29.4/36.2 pt.
    static let glyphSize: [CGFloat] = [38.13, 35.70, 35.37, 37.26, 54.59]
    static let glyphY: [CGFloat] = [20.94, 22.15, 22.32, 21.37, 12.71]
    // Exclusive pixel bounds of opaque ink (alpha > 16) on the locked 1024 PNGs.
    static let inkLeft: [CGFloat] = [82, 107, 82, 109, 173]
    static let inkRight: [CGFloat] = [943, 916, 942, 917, 852]
    static let inkBottom: [CGFloat] = [924, 842, 938, 841, 917]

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

    static func centerX(_ index: Int) -> CGFloat { centerFirst + centerPitch * CGFloat(index) }

    static func visibleWidth(_ index: Int) -> CGFloat {
        (inkRight[index] - inkLeft[index]) * glyphSize[index] / source
    }

    static func imageLeft(_ index: Int) -> CGFloat {
        centerX(index) - glyphSize[index] / 2
    }

    static func highlightLeft(_ index: Int) -> CGFloat {
        centerX(index) - highlightWidth / 2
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
