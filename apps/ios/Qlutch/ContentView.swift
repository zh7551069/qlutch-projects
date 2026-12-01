import SwiftUI

enum ShellTab: Hashable {
    case home
    case practice
    case pk
    case friends
    case profile
}

struct RootView: View {
    @State private var health = "尚未检查"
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
    @State private var packId: String? = nil

    private var shell: some View {
        ZStack(alignment: .bottom) {
            Group {
                switch tab {
                case .home:
                    HomeScreen(accessToken: accessToken, onDrawerChange: { homeDrawer = $0 }, onImportChange: { homeImport = $0 })
                case .practice:
                    PlaceholderPage(title: "做题", health: health)
                case .pk:
                    PlaceholderPage(title: "PK", health: health)
                case .friends:
                    PlaceholderPage(title: "好友", health: health)
                case .profile:
                    PlaceholderPage(title: "我的", health: health)
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            if let packId, !accessToken.isEmpty {
                PackPage(accessToken: accessToken, packId: packId, onLeave: { self.packId = nil })
            }
            if !homeDrawer && !homeImport && (packId == nil || accessToken.isEmpty) {
                tabFooter
            }
        }
        .onOpenURL { url in
            if let id = PackLink.parse(url) {
                packId = id
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(HomeTone.page)
        .ignoresSafeArea(edges: .bottom)
        .task {
            await loadHealth()
        }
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
            BridgeTab(title: "做题", art: HomeArt.tabPractice, selected: tab == .practice, slot: .practice) { tab = .practice }
                .offset(x: 84, y: 18)
            BridgeTab(title: "PK", art: HomeArt.tabPk, selected: tab == .pk, slot: .center) { tab = .pk }
                .offset(x: 144, y: 18)
            BridgeTab(title: "好友", art: HomeArt.tabFriends, selected: tab == .friends, slot: .friends) { tab = .friends }
                .offset(x: 238, y: 18)
            BridgeTab(title: "我的", art: HomeArt.tabMe, selected: tab == .profile, slot: .profile) { tab = .profile }
                .offset(x: 298, y: 18)
        }
        .frame(width: 358, height: 102, alignment: .topLeading)
        .frame(maxWidth: .infinity)
    }

    private func loadHealth() async {
        do {
            let result = try await QlutchClient(baseURL: ApiConfig.baseURL).getHealth()
            health = "\(result.statusCode) \(result.body.status)"
        } catch {
            health = "不可达"
        }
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

struct PlaceholderPage: View {
    let title: String
    let health: String

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(title)
                .font(.largeTitle)
            Text("占位")
                .foregroundStyle(.secondary)
            Text("指向 \(ApiConfig.baseURL.absoluteString)")
                .font(.footnote.monospaced())
            Text("探针 \(health)")
                .font(.footnote.monospaced())
            Text("这里没有进度，也没有业务数据。")
                .font(.footnote)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .padding(24)
    }
}
