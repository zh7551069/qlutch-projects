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

    @State private var tab = ShellTab.home
    @State private var homeDrawer = false
    @State private var homeImport = false
    @State private var homeSchool = false
    @State private var packId: String? = nil
    @State private var openedPack: String? = nil
    @State private var beginOpen = false
    @State private var beginExpanded = false
    @State private var beginNotice = false
    @State private var learnMode = LearnMode.memory
    @State private var hidesDock = false
    @State private var tabContentWidth: CGFloat = 390
    @State private var tabSafeBottom: CGFloat = 0

    private var shell: some View {
        ZStack(alignment: .bottom) {
            Group {
                switch tab {
                case .home:
                    HomeScreen(
                        accessToken: accessToken,
                        onDrawerChange: { homeDrawer = $0 },
                        onImportChange: { homeImport = $0 },
                        onSchoolChange: { homeSchool = $0 },
                        onBeginLearn: { if !homeDrawer && !homeImport && !homeSchool { beginOpen = true } }
                    )
                case .live:
                    LiveHomePage(accessToken: accessToken)
                case .profile:
                    MeHomePage(accessToken: accessToken, hidesDock: $hidesDock)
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
                PackPage(accessToken: accessToken, packId: openedPack, onLeave: { self.openedPack = nil })
            }
            if beginOpen && tab == .home && !homeSchool && (packId == nil || accessToken.isEmpty) && openedPack == nil {
                BeginLearnSheet(
                    expanded: beginExpanded,
                    mode: learnMode,
                    onMode: { learnMode = $0 },
                    onExpand: { beginExpanded = true },
                    onStart: { beginNotice = true },
                    onLive: { tab = .live },
                    onDismiss: { beginOpen = false; beginNotice = false }
                )
            }
            if beginNotice && beginOpen {
                PendingToast(message: ShellCopy.notStarted)
            }
            if !homeDrawer && !homeImport && !homeSchool && (packId == nil || accessToken.isEmpty) && openedPack == nil && !hidesDock {
                tabFooter
            }
        }
        .onChange(of: tab) { _, next in
            if next != .home { beginOpen = false }
            if next != .profile { hidesDock = false }
        }
        .onChange(of: homeDrawer) { _, open in
            if open { beginOpen = false }
        }
        .onChange(of: homeImport) { _, open in
            if open { beginOpen = false }
        }
        .onChange(of: homeSchool) { _, open in
            if open { beginOpen = false }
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
        return ZStack(alignment: .top) {
            ZStack {
                RoundedRectangle(cornerRadius: px(TabBarMetrics.islandRadius))
                    .fill(Color.white)
                    .shadow(
                        color: HomeTone.tabShadow,
                        radius: px(TabBarMetrics.islandShadowRadius),
                        x: 0,
                        y: px(TabBarMetrics.islandShadowY)
                    )
                HStack(spacing: px(TabBarMetrics.slotGap)) {
                    BridgeTab(title: "首页", art: HomeArt.tabHome, selected: tab == .home, slot: .home, contentWidth: width) { tab = .home }
                    BridgeTab(title: "Live", art: HomeArt.tabPractice, selected: tab == .live, slot: .practice, contentWidth: width) { tab = .live }
                    BridgeTab(title: "知识包", art: HomeArt.tabPk, selected: tab == .packs, slot: .center, contentWidth: width) { tab = .packs }
                    BridgeTab(title: "好友", art: HomeArt.tabFriends, selected: tab == .friends, slot: .friends, contentWidth: width) { tab = .friends }
                    BridgeTab(title: "我的", art: HomeArt.tabMe, selected: tab == .profile, slot: .profile, contentWidth: width) { tab = .profile }
                }
                .padding(.horizontal, px(TabBarMetrics.islandPad))
            }
            .padding(.horizontal, px(TabBarMetrics.islandX))
            .padding(.top, px(TabBarMetrics.islandY))
            .padding(.bottom, px(TabBarMetrics.componentBottom))
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            TabCenterBump(contentWidth: width) { tab = .packs }
            RoundedRectangle(cornerRadius: px(TabBarMetrics.markRadius))
                .fill(HomeTone.brand)
                .frame(width: px(TabBarMetrics.markWidth), height: px(TabBarMetrics.markHeight))
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomLeading)
                .offset(x: px(TabBarMetrics.markLeftFor(index)), y: -px(TabBarMetrics.markBottomInset))
                .allowsHitTesting(false)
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
    static let frameHeight: CGFloat = 81.6
    static let islandWidth: CGFloat = 358
    static let islandHeight: CGFloat = 54.4
    static let islandX: CGFloat = 16
    static let islandY: CGFloat = 14.4
    static let islandRadius: CGFloat = 27.2
    static let componentBottom: CGFloat = 12.8
    static let islandPad: CGFloat = 27.6
    static let slotGap: CGFloat = 33.7
    static let sideSlot: CGFloat = 28.8
    static let centerSlot: CGFloat = 52.8
    static let islandShadowRadius: CGFloat = 20
    static let islandShadowY: CGFloat = 6
    static let bumpDiameter: CGFloat = 56
    static let bumpY: CGFloat = 1.6
    static let bumpShadowRadius: CGFloat = 10
    static let bumpShadowY: CGFloat = 2
    static let bumpIcon: CGFloat = 49.6
    static let bumpIconTop: CGFloat = 8.8
    static let markWidth: CGFloat = 16
    static let markHeight: CGFloat = 2.4
    static let markRadius: CGFloat = 1.2
    static let markY: CGFloat = 57.6
    static let markAboveIslandBottom: CGFloat = 8.8
    static let slotX: [CGFloat] = [27.6, 90.1, 152.6, 239.1, 301.6]
    static let markLeft: [CGFloat] = [50, 112.5, 187, 261.5, 324]
    static let glyphSize: [CGFloat] = [38.13, 47.47, 0, 46.93, 48.38]
    static let glyphX: [CGFloat] = [-4.67, -9.33, 0, -9.07, -9.79]
    static let glyphY: [CGFloat] = [8.53, 4, 0, 4.53, 3.41]

    static var markBottomInset: CGFloat { componentBottom + markAboveIslandBottom }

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

    static func markLeftFor(_ index: Int) -> CGFloat {
        let slotW = index == 2 ? centerSlot : sideSlot
        return islandX + slotX[index] + slotW / 2 - markWidth / 2
    }

    static func markTop(_ index: Int) -> CGFloat {
        precondition((0...4).contains(index))
        return markY
    }
}

private struct TabContentWidthKey: PreferenceKey {
    static var defaultValue: CGFloat = 390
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
