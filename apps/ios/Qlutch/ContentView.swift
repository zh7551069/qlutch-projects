import SwiftUI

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
        .ignoresSafeArea(edges: .bottom)
    }

    private var tabFooter: some View {
        ZStack(alignment: .topLeading) {
            RoundedRectangle(cornerRadius: 34)
                .fill(Color.white)
                .frame(width: 358, height: 68)
                .shadow(color: HomeTone.tabShadow, radius: 20, x: 0, y: 6)
                .offset(y: 18)
            BridgeTab(title: "首页", art: HomeArt.tabHome, selected: tab == .home, slot: .home) { tab = .home }
                .offset(x: 24, y: 18)
            BridgeTab(title: "Live", art: HomeArt.tabPractice, selected: tab == .live, slot: .practice) { tab = .live }
                .offset(x: 84, y: 18)
            BridgeTab(title: "知识包", art: HomeArt.tabPk, selected: tab == .packs, slot: .center) { tab = .packs }
                .offset(x: 144, y: 18)
            BridgeTab(title: "好友", art: HomeArt.tabFriends, selected: tab == .friends, slot: .friends) { tab = .friends }
                .offset(x: 238, y: 18)
            BridgeTab(title: "我的", art: HomeArt.tabMe, selected: tab == .profile, slot: .profile) { tab = .profile }
                .offset(x: 298, y: 18)
        }
        .frame(width: 358, height: 102, alignment: .topLeading)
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
