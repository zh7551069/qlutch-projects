import SwiftUI
import AVFoundation

private var shopBg: Color { QlutchDarkTheme.page(Color(red: 242/255, green: 245/255, blue: 247/255)) }
private var shopInk: Color { QlutchDarkTheme.ink(Color(red: 28/255, green: 33/255, blue: 70/255)) }
private let shopMuted = Color(red: 107/255, green: 115/255, blue: 136/255)
private let shopLine = Color(red: 231/255, green: 235/255, blue: 242/255)
private let shopNavy = Color(red: 18/255, green: 22/255, blue: 42/255)

private var shopSurface: Color { QlutchDarkTheme.surface(Color.white) }
private var shopBorder: Color { QlutchDarkTheme.active ? QlutchDarkTheme.border : shopLine }
private var shopMutedText: Color { QlutchDarkTheme.active ? QlutchDarkTheme.muted : shopMuted }
private var shopPrimaryFill: Color { QlutchDarkTheme.active ? QlutchDarkTheme.page : shopNavy }
private var shopPrimaryText: Color { QlutchDarkTheme.active ? QlutchDarkTheme.ink : Color.white }
private func shopEdge(_ light: Color) -> Color { QlutchDarkTheme.active ? QlutchDarkTheme.border : light }

private enum ShopScreen { case home, chest, decks }

@MainActor
final class ShopSound {
    static let shared = ShopSound()
    private var players: [String: AVAudioPlayer] = [:]

    func play(_ name: String) {
        if players[name] == nil, let url = (Bundle.main.url(forResource: name, withExtension: "wav", subdirectory: "ShopAssets/audio") ?? Bundle.main.url(forResource: name, withExtension: "wav")) {
            players[name] = try? AVAudioPlayer(contentsOf: url)
        }
        players[name]?.currentTime = 0
        players[name]?.play()
    }
}

struct ShopFlow: View {
    let accessToken: String
    var onBack: () -> Void
    var onOpenSettings: () -> Void
    var onOpenLive: () -> Void
    var onAuthExpired: () -> Void = {}

    @State private var screen: ShopScreen = .home
    @State private var snapshot: ShopSnapshot?
    @State private var prize: ShopPrize?
    @State private var sheetSku: ShopSku?
    @State private var buying = false
    @State private var darkUnlocked = false
    @State private var learnOpen = false
    @State private var learnMode = LearnMode.memory
    @State private var learnExpanded = false
    @ObservedObject private var shares = ShareFlowCenter.shared
    @State private var overlayWasOpen = false
    @State private var flyActive = false
    @State private var flyCoins = 0
    @State private var claimedFlash: Set<String> = []
    @State private var claimBusy = false
    @State private var chestOpening = false
    @State private var flyProgress: CGFloat = 0

    var body: some View {
        GeometryReader { geo in
            let scale = shopScale(geo.size.width)
            ZStack {
                shopBg.ignoresSafeArea()
                switch screen {
                case .home:
                    ZStack {
                        shopHome(scale: scale)
                        if flyActive && flyCoins > 0 {
                            claimFly(scale: scale)
                        }
                    }
                case .chest:
                    ChestOpenPage(prize: prize, scale: scale) {
                        screen = .home
                        Task { await fetch() }
                    }
                case .decks:
                    SelectDecksPage(accessToken: accessToken, scale: scale) {
                        screen = .home
                        Task { await fetch() }
                    }
                }
                if let sku = sheetSku, let snap = snapshot {
                    PurchaseSheet(sku: sku, coins: snap.coins, scale: scale, buying: buying, onDismiss: {
                        if !buying { sheetSku = nil }
                    }, onBuy: {
                        guard !buying else { return }
                        buying = true
                        Task {
                            let res = await ShopRemote.purchase(bearer: accessToken, skuId: sku.skuId, key: ShopRemote.freshKey())
                            buying = false
                            if apply(res) { sheetSku = nil }
                            else if !res.authExpired { TopToastCenter.shared.show(message: "购买失败，请重试", kind: .error) }
                        }
                    })
                }
                if darkUnlocked {
                    DarkUnlockedSheet(scale: scale, onClose: { darkUnlocked = false }, onSettings: {
                        darkUnlocked = false
                        onOpenSettings()
                    })
                }
                if learnOpen {
                    LearnModeSheet(
                        mode: learnMode,
                        expanded: learnExpanded,
                        onMode: { learnMode = $0 },
                        onExpand: { learnExpanded = true },
                        onStart: { learnOpen = false },
                        onLiveRow: { learnOpen = false; onOpenLive() },
                        onParked: { TopToastCenter.shared.showCapsule(ShellCopy.pendingDev) },
                        onDismiss: { learnOpen = false; Task { await fetch() } }
                    )
                }
            }
        }
        .task { await fetch() }
        .onChange(of: shares.inviteOpen) { _, _ in refreshIfOverlayClosed() }
        .onChange(of: shares.findOpen) { _, _ in refreshIfOverlayClosed() }
        .onChange(of: shares.packShare) { _, _ in refreshIfOverlayClosed() }
    }

    private func refreshIfOverlayClosed() {
        let open = shares.inviteOpen || shares.findOpen || shares.packShare != nil
        if open { overlayWasOpen = true }
        else if overlayWasOpen {
            overlayWasOpen = false
            if screen == .home { Task { await fetch() } }
        }
    }

    private func fetch() async {
        let res = await ShopRemote.load(bearer: accessToken)
        if res.authExpired { onAuthExpired(); return }
        if res.ok, let snap = res.snapshot {
            snapshot = snap
            DarkModeCenter.shared.apply(snap)
        }
    }

    private func apply(_ res: ShopResult) -> Bool {
        if res.authExpired { onAuthExpired(); return false }
        if res.ok, let snap = res.snapshot {
            snapshot = snap
            DarkModeCenter.shared.apply(snap)
            WalletCoinsCenter.shared.apply(accessToken: accessToken, value: snap.coins)
            return true
        }
        return false
    }

    @ViewBuilder
    private func shopHome(scale: CGFloat) -> some View {
        VStack(spacing: 0) {
            ZStack {
                HStack {
                    Button(action: onBack) {
                        shopArt("shop_back", 7 * scale, height: 13 * scale)
                            .frame(width: 40 * scale, height: 40 * scale)
                            .background(shopSurface)
                            .clipShape(Circle())
                            .overlay(Circle().stroke(shopEdge(Color(red: 228/255, green: 232/255, blue: 240/255)), lineWidth: 1))
                    }
                    Spacer()
                    if let snapshot {
                        HStack(spacing: 6 * scale) {
                            shopArt("shop_coin", 24 * scale)
                            Text(ShopRules.formatCoins(snapshot.coins)).font(qlutchFont("NotoSansSC-Bold", 16 * scale)).foregroundStyle(shopInk)
                        }
                        .padding(.leading, 6 * scale)
                        .padding(.trailing, 12 * scale)
                        .frame(height: 36 * scale)
                        .background(shopSurface)
                        .clipShape(Capsule())
                        .overlay(Capsule().stroke(shopEdge(Color(red: 228/255, green: 232/255, blue: 240/255)), lineWidth: 1))
                    }
                }
                Text("商城").font(qlutchFont("NotoSansSC-Bold", 17 * scale)).foregroundStyle(shopInk)
            }
            .padding(.horizontal, 16 * scale)
            .padding(.top, 16 * scale)
            .frame(height: 68 * scale)

            if let snapshot {
                ScrollView {
                    VStack(alignment: .leading, spacing: 0) {
                        questHeader(snapshot, scale: scale)
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 12 * scale) {
                                ForEach(ShopRules.visibleQuests(snapshot.quests)) { quest in
                                    questCard(quest, scale: scale, justClaimed: claimedFlash.contains(quest.questId))
                                }
                            }
                            .padding(.leading, 16 * scale)
                        }
                        .frame(height: 202 * scale)

                        sectionTitle("神秘宝箱", scale: scale)
                        chestCard(snapshot, scale: scale)

                        productSections(snapshot, scale: scale)

                        sectionTitle("功能", scale: scale)
                        if !snapshot.darkModePurchased {
                            darkCard(snapshot, scale: scale)
                        }
                        inviteBanner(scale: scale)
                    }
                    .padding(.bottom, 28 * scale)
                }
            } else {
                Spacer()
            }
        }
    }

    private func questHeader(_ snapshot: ShopSnapshot, scale: CGFloat) -> some View {
        HStack {
            Text("每日任务").font(qlutchFont("NotoSansSC-ExtraBold", 22 * scale)).foregroundStyle(shopInk)
            Spacer()
            Button {
                if ShopRules.claimableCount(snapshot.quests) > 0 {
                    Task { await claimAll(snapshot) }
                }
            } label: {
                HStack(spacing: 8 * scale) {
                    Text("全部领取").font(qlutchFont("NotoSansSC-Bold", 15 * scale)).foregroundStyle(shopInk)
                    let count = ShopRules.claimableCount(snapshot.quests)
                    if count > 0 { badge(count, scale: scale) }
                }
                .padding(.horizontal, 14 * scale)
                .frame(height: 36 * scale)
                .background(shopSurface)
                .clipShape(Capsule())
                .overlay(Capsule().stroke(shopEdge(Color(red: 230/255, green: 234/255, blue: 241/255)), lineWidth: 1))
            }
        }
        .padding(.horizontal, 16 * scale)
        .padding(.top, 20 * scale)
        .padding(.bottom, 10 * scale)
    }

    private func questCard(_ quest: ShopQuest, scale: CGFloat, justClaimed: Bool = false) -> some View {
        let claimable = quest.status == "claimable" && !justClaimed
        let ratio = quest.target <= 0 ? 0 : min(1, CGFloat(quest.progress) / CGFloat(quest.target))
        return VStack(alignment: .leading, spacing: 0) {
            HStack(spacing: 12 * scale) {
                ZStack(alignment: .topLeading) {
                    shopArt("shop_quest_coin", 68 * scale)
                    Text(String(quest.rewardCoins))
                        .font(qlutchFont("NotoSansSC-Bold", 12 * scale))
                        .foregroundStyle(shopInk)
                        .padding(.horizontal, 6 * scale)
                        .background(shopSurface)
                        .clipShape(Capsule())
                        .overlay(Capsule().stroke(shopEdge(Color(red: 228/255, green: 232/255, blue: 240/255)), lineWidth: 1))
                        .offset(x: 17 * scale, y: 54 * scale)
                }
                .frame(width: 68 * scale, height: 72 * scale, alignment: .topLeading)
                VStack(alignment: .leading, spacing: 4 * scale) {
                    Text(quest.title).font(qlutchFont("NotoSansSC-ExtraBold", 17 * scale)).foregroundStyle(shopInk)
                    Text("获得 \(quest.rewardCoins) 金币！").font(qlutchFont("NotoSansSC-Medium", 14 * scale)).foregroundStyle(shopMutedText)
                }
            }
            HStack(spacing: 10 * scale) {
                Circle().fill(Color(red: 34/255, green: 197/255, blue: 94/255)).frame(width: 12 * scale, height: 12 * scale)
                GeometryReader { g in
                    ZStack(alignment: .leading) {
                        Capsule().fill(Color(red: 231/255, green: 246/255, blue: 236/255))
                        Capsule().fill(Color(red: 34/255, green: 197/255, blue: 94/255)).frame(width: g.size.width * ratio)
                    }
                }
                .frame(height: 10 * scale)
                Text("\(quest.progress)/\(quest.target)").font(qlutchFont("NotoSansSC-Bold", 14 * scale)).foregroundStyle(Color(red: 31/255, green: 163/255, blue: 90/255))
            }
            .padding(.top, 12 * scale)
            let label = justClaimed ? "已领取" : ShopRules.questButton(quest)
            if !label.isEmpty {
                Button { onQuest(quest) } label: {
                    ZStack {
                        Text(label)
                            .font(qlutchFont("NotoSansSC-Bold", 17 * scale))
                            .foregroundStyle(justClaimed ? Color.white : (claimable ? shopPrimaryText : shopInk))
                            .overlay(alignment: .topTrailing) {
                                if claimable {
                                    badge(1, scale: scale)
                                        .offset(x: 10 * scale, y: -10 * scale)
                                }
                            }
                    }
                        .frame(maxWidth: .infinity)
                        .frame(height: 52 * scale)
                        .background(justClaimed ? Color(red: 167/255, green: 173/255, blue: 200/255) : (claimable ? shopPrimaryFill : shopSurface))
                        .clipShape(Capsule())
                        .overlay(Capsule().stroke(justClaimed ? Color.clear : (QlutchDarkTheme.active ? (claimable ? QlutchDarkTheme.primaryStroke : QlutchDarkTheme.border) : (claimable ? Color.clear : QlutchDarkTheme.border(Color(red: 225/255, green: 230/255, blue: 240/255)))), lineWidth: QlutchDarkTheme.active && claimable && !justClaimed ? 2 : 1))
                }
                .padding(.top, 12 * scale)
            }
        }
        .padding(16 * scale)
        .frame(width: 326 * scale)
        .background(shopSurface)
        .clipShape(RoundedRectangle(cornerRadius: 24 * scale))
        .overlay(RoundedRectangle(cornerRadius: 24 * scale).stroke(shopBorder, lineWidth: 1))
    }

    private func claimOne(_ quest: ShopQuest) async {
        guard !claimBusy else { return }
        claimBusy = true
        let res = await ShopRemote.claim(bearer: accessToken, questId: quest.questId)
        await finishClaim(res, ids: [quest.questId])
    }

    private func claimAll(_ snapshot: ShopSnapshot) async {
        guard !claimBusy else { return }
        claimBusy = true
        let ids = Set(snapshot.quests.filter { $0.status == "claimable" }.map(\.questId))
        let res = await ShopRemote.claimAll(bearer: accessToken)
        await finishClaim(res, ids: ids)
    }

    private func finishClaim(_ res: ShopResult, ids: Set<String>) async {
        if res.authExpired {
            claimBusy = false
            onAuthExpired()
            return
        }
        guard res.ok, let snap = res.snapshot else {
            claimBusy = false
            return
        }
        claimedFlash = ids
        flyCoins = snap.claimedCoins
        flyActive = flyCoins > 0
        flyProgress = 0
        if flyActive {
            withAnimation(.easeInOut(duration: 0.85)) { flyProgress = 1 }
        }
        try? await Task.sleep(nanoseconds: flyActive ? 900_000_000 : 450_000_000)
        snapshot = snap
        DarkModeCenter.shared.apply(snap)
        WalletCoinsCenter.shared.apply(accessToken: accessToken, value: snap.coins)
        flyActive = false
        claimedFlash = []
        claimBusy = false
    }

    private func onQuest(_ quest: ShopQuest) {
        if quest.status == "claimable" {
            Task { await claimOne(quest) }
            return
        }
        switch quest.action {
        case "live": onOpenLive()
        case "find_friends": ShareFlowCenter.shared.openFind()
        case "share_deck": screen = .decks
        case "start_quiz", "study_today": learnOpen = true
        default: break
        }
    }

    private func chestCard(_ snapshot: ShopSnapshot, scale: CGFloat) -> some View {
        VStack(spacing: 0) {
            ZStack(alignment: .bottom) {
                shopArt("shop_chest", 140 * scale, height: 138 * scale)
                Text(String(snapshot.chestCount))
                    .font(qlutchFont("NotoSansSC-ExtraBold", 14 * scale))
                    .foregroundStyle(shopInk)
                    .padding(.horizontal, 8 * scale)
                    .frame(height: 28 * scale)
                    .background(shopSurface)
                    .clipShape(Capsule())
                    .overlay(Capsule().stroke(shopEdge(Color(red: 228/255, green: 232/255, blue: 240/255)), lineWidth: 1))
                    .offset(x: 36 * scale, y: -6 * scale)
            }
            .frame(height: 150 * scale)
            Text("神秘宝箱").font(qlutchFont("NotoSansSC-ExtraBold", 18 * scale)).foregroundStyle(shopInk)
            if ShopRules.chestButtonOpens(snapshot.chestCount) {
                Button {
                    guard !chestOpening else { return }
                    chestOpening = true
                    Task {
                        let res = await ShopRemote.openChest(bearer: accessToken, key: ShopRemote.freshKey())
                        if apply(res) {
                            prize = res.snapshot?.prize
                            screen = .chest
                        }
                        chestOpening = false
                    }
                } label: {
                    ZStack {
                        Text("打开").font(qlutchFont("NotoSansSC-Bold", 17 * scale)).foregroundStyle(shopPrimaryText)
                        HStack { Spacer(); badge(snapshot.chestCount, scale: scale).padding(.trailing, 16 * scale) }
                    }
                    .frame(maxWidth: .infinity)
                    .frame(height: 52 * scale)
                    .background(shopPrimaryFill)
                    .clipShape(Capsule())
                    .overlay(Capsule().stroke(QlutchDarkTheme.active ? QlutchDarkTheme.primaryStroke : Color.clear, lineWidth: 2))
                }
                .padding(.top, 12 * scale)
            } else {
                HoldBuyButton(scale: scale, darkStyle: false, purchased: false, priceText: ShopRules.formatCoins(snapshot.chestPrice), holdingText: nil) {
                    let res = await ShopRemote.buyChest(bearer: accessToken, key: ShopRemote.freshKey())
                    let ok = apply(res)
                    if !ok && !res.authExpired { TopToastCenter.shared.show(message: "购买失败，请重试", kind: .error) }
                    return ok
                }
                .padding(.top, 12 * scale)
            }
        }
        .padding(16 * scale)
        .background(shopSurface)
        .clipShape(RoundedRectangle(cornerRadius: 24 * scale))
        .overlay(RoundedRectangle(cornerRadius: 24 * scale).stroke(shopBorder, lineWidth: 1))
        .padding(.horizontal, 16 * scale)
    }

    @ViewBuilder
    private func productSections(_ snapshot: ShopSnapshot, scale: CGFloat) -> some View {
        let groups = ["hint", "blue_heart", "freeze", "repair", "eggs", "essence_common", "essence_rare", "essence_legendary", "monster_slot"]
        ForEach(groups, id: \.self) { group in
            let skus: [ShopSku] = group == "eggs"
                ? snapshot.skus.filter { ($0.product == "egg_common" || $0.product == "egg_rare") && $0.listed }
                : ShopRules.listedSkus(snapshot.skus, product: group)
            if !skus.isEmpty {
                sectionTitle(group == "eggs" ? "蛋" : ShopRules.productTitle(group), scale: scale)
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 12 * scale) {
                        ForEach(skus, id: \.skuId) { sku in
                            skuCard(sku, scale: scale)
                        }
                    }
                    .padding(.horizontal, 16 * scale)
                }
            }
        }
    }

    private func skuCard(_ sku: ShopSku, scale: CGFloat) -> some View {
        Button { if snapshot != nil { sheetSku = sku } } label: {
            VStack(spacing: 0) {
                ZStack(alignment: .bottomTrailing) {
                    shopArt(ShopRules.productImage(sku.product), 78 * scale)
                        .frame(maxWidth: .infinity)
                        .frame(height: 96 * scale)
                    Text("×\(sku.quantity)")
                        .font(qlutchFont("NotoSansSC-ExtraBold", 13 * scale))
                        .foregroundStyle(shopInk)
                        .padding(.horizontal, 7 * scale)
                        .frame(height: 28 * scale)
                        .background(shopSurface)
                        .clipShape(Capsule())
                        .overlay(Capsule().stroke(shopEdge(Color(red: 228/255, green: 232/255, blue: 240/255)), lineWidth: 1))
                }
                let egg = ShopRules.eggLabel(sku.product)
                if !egg.isEmpty {
                    Text(egg).font(qlutchFont("NotoSansSC-Bold", 14 * scale)).foregroundStyle(shopInk).padding(.top, 4 * scale)
                }
                if sku.product == "monster_slot" {
                    Text("怪兽栏位").font(qlutchFont("NotoSansSC-Bold", 14 * scale)).foregroundStyle(shopInk).padding(.top, 4 * scale)
                }
                HStack(spacing: 6 * scale) {
                    shopArt("shop_coin", 22 * scale)
                    Text(sku.price.map { ShopRules.formatCoins($0) } ?? "").font(qlutchFont("NotoSansSC-ExtraBold", 16 * scale)).foregroundStyle(shopInk)
                }
                .frame(maxWidth: .infinity)
                .frame(height: 40 * scale)
                .background(shopSurface)
                .clipShape(Capsule())
                .overlay(Capsule().stroke(shopEdge(Color(red: 228/255, green: 232/255, blue: 240/255)), lineWidth: 1))
                .padding(.top, 10 * scale)
            }
            .padding(12 * scale)
            .frame(width: 173 * scale)
            .background(shopSurface)
            .clipShape(RoundedRectangle(cornerRadius: 22 * scale))
            .overlay(RoundedRectangle(cornerRadius: 22 * scale).stroke(shopBorder, lineWidth: 1))
        }
        .buttonStyle(.plain)
    }

    private func darkCard(_ snapshot: ShopSnapshot, scale: CGFloat) -> some View {
        ZStack(alignment: .topTrailing) {
            VStack(alignment: .leading, spacing: 0) {
                Text("深色模式").font(qlutchFont("NotoSansSC-ExtraBold", 32 * scale)).foregroundStyle(Color.white)
                Text("解锁深色模式，陪伴你的深夜学习").font(qlutchFont("NotoSansSC-Regular", 14 * scale)).foregroundStyle(Color.white).padding(.top, 8 * scale)
                HoldBuyButton(scale: scale, darkStyle: true, purchased: snapshot.darkModePurchased, priceText: "\(snapshot.darkModePrice) · 购买", holdingText: "长按购买...") {
                    if snapshot.darkModePurchased { return false }
                    let res = await ShopRemote.buyDarkMode(bearer: accessToken, key: ShopRemote.freshKey())
                    let ok = apply(res)
                    if ok { darkUnlocked = true }
                    else if !res.authExpired { TopToastCenter.shared.show(message: "购买失败，请重试", kind: .error) }
                    return ok
                }
                .padding(.top, 16 * scale)
            }
            .padding(.horizontal, 18 * scale)
            .padding(.top, 20 * scale)
            .padding(.bottom, 16 * scale)
            shopArt("shop_dark", 64 * scale, height: 74 * scale).padding(.top, 4 * scale).padding(.trailing, 4 * scale)
        }
        .background(LinearGradient(colors: [Color(red: 139/255, green: 61/255, blue: 1), Color(red: 91/255, green: 33/255, blue: 182/255), Color(red: 36/255, green: 18/255, blue: 110/255)], startPoint: .topLeading, endPoint: .bottomTrailing))
        .clipShape(RoundedRectangle(cornerRadius: 24 * scale))
        .padding(.horizontal, 16 * scale)
    }

    private func inviteBanner(scale: CGFloat) -> some View {
        ZStack {
            LinearGradient(colors: [Color(red: 44/255, green: 23/255, blue: 104/255), Color(red: 91/255, green: 33/255, blue: 182/255), Color(red: 124/255, green: 58/255, blue: 237/255)], startPoint: .leading, endPoint: .trailing)
            shopArt("shop_invite_coin", 120 * scale).offset(x: -110 * scale, y: -10 * scale)
            shopArt("shop_invite_coin", 140 * scale).offset(x: 120 * scale, y: -20 * scale)
            VStack(spacing: 0) {
                Text("免费赚 1,000").font(qlutchFont("NotoSansSC-Bold", 15 * scale)).foregroundStyle(Color.white).padding(.top, 18 * scale)
                Text("金币").font(qlutchFont("NotoSansSC-ExtraBold", 36 * scale)).foregroundStyle(Color.white)
                Text("每邀请一位好友！").font(qlutchFont("NotoSansSC-Regular", 14 * scale)).foregroundStyle(Color.white)
                Spacer()
                Button { ShareFlowCenter.shared.openInvite() } label: {
                    HStack(spacing: 8 * scale) {
                        shopArt("shop_invite_icon", 18.75 * scale, height: 13.76 * scale)
                        Text("邀请好友").font(qlutchFont("NotoSansSC-Bold", 17 * scale)).foregroundStyle(Color(red: 28/255, green: 33/255, blue: 70/255))
                    }
                        .frame(maxWidth: .infinity)
                        .frame(height: 52 * scale)
                        .background(Color.white)
                        .clipShape(Capsule())
                }
                .padding(.horizontal, 16 * scale)
                .padding(.bottom, 16 * scale)
            }
        }
        .frame(height: 193 * scale)
        .clipShape(RoundedRectangle(cornerRadius: 24 * scale))
        .padding(.horizontal, 16 * scale)
        .padding(.top, 12 * scale)
    }

    private func sectionTitle(_ title: String, scale: CGFloat) -> some View {
        Text(title).font(qlutchFont("NotoSansSC-ExtraBold", 22 * scale)).foregroundStyle(shopInk)
            .padding(.leading, 16 * scale)
            .padding(.top, 20 * scale)
            .padding(.bottom, 10 * scale)
    }

    private func badge(_ count: Int, scale: CGFloat) -> some View {
        ZStack {
            Circle().fill(Color(red: 240/255, green: 68/255, blue: 56/255))
            Text(String(count))
                .font(qlutchFont("NotoSansSC-Bold", 11 * scale))
                .foregroundStyle(Color.white)
                .multilineTextAlignment(.center)
        }
        .frame(width: 20 * scale, height: 20 * scale)
    }
}

private func shopScale(_ width: CGFloat) -> CGFloat { min(width, 430) / 390 }

private extension ShopFlow {
    func claimFly(scale: CGFloat) -> some View {
        // 分层稿领取飞入：金币沿左下到右上排开，靠近顶部余额。+50 不是领取数量。
        let trail: [(CGFloat, CGFloat, CGFloat)] = [
            (250, 330, 18),
            (168, 292, 34),
            (210, 250, 28),
            (246, 206, 24),
            (278, 160, 22),
            (304, 112, 20),
        ]
        return ZStack(alignment: .topLeading) {
            ForEach(Array(trail.enumerated()), id: \.offset) { _, item in
                shopArt("shop_coin", item.2 * scale)
                    .offset(x: item.0 * scale, y: (item.1 + 80 * (1 - flyProgress)) * scale)
                    .opacity(0.35 + 0.65 * flyProgress)
            }
            Text("+\(flyCoins)")
                .font(qlutchFont("NotoSansSC-ExtraBold", 16 * scale))
                .foregroundStyle(Color(red: 224/255, green: 161/255, blue: 0/255))
                .offset(x: 318 * scale, y: (8 + 24 * (1 - flyProgress)) * scale)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .allowsHitTesting(false)
    }
}

@ViewBuilder
private func shopArt(_ name: String, _ width: CGFloat, height: CGFloat? = nil) -> some View {
    if let ui = shopImage(name) {
        // Keep asset alpha so shop_dark handle hole stays hollow over card/sheet paint.
        Image(uiImage: ui)
            .renderingMode(.original)
            .resizable()
            .scaledToFit()
            .frame(width: width, height: height ?? width)
    } else {
        Color.clear.frame(width: width, height: height ?? width)
    }
}

private struct HoldBuyButton: View {
    var scale: CGFloat
    var darkStyle: Bool
    var purchased: Bool
    var priceText: String
    var holdingText: String?
    var onComplete: () async -> Bool

    @State private var progress: CGFloat = 0
    @State private var holding = false
    @State private var busy = false
    @State private var started: Date?

    var body: some View {
        ZStack(alignment: .leading) {
            (darkStyle ? Color.white : Color(red: 241/255, green: 243/255, blue: 248/255))
            if holding || busy {
                GeometryReader { geo in
                    Capsule()
                        .fill(shopNavy)
                        .frame(width: max(0, geo.size.width * (busy ? 1 : progress)), height: geo.size.height)
                }
            }
            HStack(spacing: 6 * scale) {
                if purchased {
                    Text("已购买").font(qlutchFont("NotoSansSC-Bold", 17 * scale)).foregroundStyle(shopInk)
                } else if busy {
                    Text("购买中...").font(qlutchFont("NotoSansSC-Bold", 17 * scale)).foregroundStyle(Color.white)
                } else if holding, let holdingText {
                    shopArt("shop_coin", 22 * scale)
                    Text(holdingText).font(qlutchFont("NotoSansSC-Bold", 17 * scale)).foregroundStyle(Color.white)
                } else {
                    shopArt("shop_coin", 22 * scale)
                    Text(priceText).font(qlutchFont("NotoSansSC-ExtraBold", 16 * scale)).foregroundStyle(shopInk)
                }
            }
            .frame(maxWidth: .infinity)
        }
        .frame(height: 52 * scale)
        .clipShape(Capsule())
        .contentShape(Capsule())
        .gesture(
            DragGesture(minimumDistance: 0)
                .onChanged { _ in
                    guard !purchased, !busy, !holding else { return }
                    holding = true
                    started = Date()
                    progress = 0
                }
                .onEnded { _ in
                    guard holding else { return }
                    let elapsed = Date().timeIntervalSince(started ?? Date()) * 1000
                    holding = false
                    if elapsed < ShopRules.holdMs {
                        progress = 0
                        return
                    }
                    busy = true
                    progress = 1
                    Task {
                        _ = await onComplete()
                        busy = false
                        progress = 0
                    }
                }
        )
        .onReceive(Timer.publish(every: 0.03, on: .main, in: .common).autoconnect()) { _ in
            guard holding, let started else { return }
            progress = min(1, CGFloat(Date().timeIntervalSince(started) * 1000 / ShopRules.holdMs))
        }
    }
}

private struct PurchaseSheet: View {
    var sku: ShopSku
    var coins: Int
    var scale: CGFloat
    var buying: Bool
    var onDismiss: () -> Void
    var onBuy: () -> Void

    var body: some View {
        let notEnough = ShopRules.showsNotEnough(coins: coins, sku: sku)
        ZStack(alignment: .bottom) {
            Color(red: 28/255, green: 33/255, blue: 70/255).opacity(0.38).ignoresSafeArea().onTapGesture { if !buying { onDismiss() } }
            VStack(spacing: 0) {
                ZStack(alignment: .bottomTrailing) {
                    shopArt(ShopRules.productImage(sku.product), 140 * scale)
                    Text("×\(sku.quantity)")
                        .font(qlutchFont("NotoSansSC-ExtraBold", 13 * scale))
                        .foregroundStyle(shopInk)
                        .padding(.horizontal, 7 * scale)
                        .frame(height: 28 * scale)
                        .background(shopSurface)
                        .clipShape(Capsule())
                        .overlay(Capsule().stroke(shopEdge(Color(red: 228/255, green: 232/255, blue: 240/255)), lineWidth: 1))
                        .offset(x: 18 * scale, y: -8 * scale)
                }
                .frame(height: 204 * scale)
                Text(ShopRules.productBlurb(sku.product))
                    .font(qlutchFont("NotoSansSC-ExtraBold", 22 * scale))
                    .foregroundStyle(shopInk)
                    .multilineTextAlignment(.center)
                    .padding(.top, 10 * scale)
                if sku.product == "egg_common" || sku.product == "egg_rare" {
                    Text("每枚蛋获得 12 只普通怪兽中任意一只的概率相同")
                        .font(qlutchFont("NotoSansSC-Regular", 14 * scale))
                        .foregroundStyle(shopMutedText)
                        .multilineTextAlignment(.center)
                        .padding(.top, 6 * scale)
                }
                if notEnough {
                    Text("金币不足")
                        .font(qlutchFont("NotoSansSC-Bold", 17 * scale))
                        .foregroundStyle(Color.white)
                        .frame(maxWidth: .infinity)
                        .frame(height: 52 * scale)
                        .background(Color(red: 167/255, green: 173/255, blue: 200/255))
                        .clipShape(Capsule())
                        .padding(.top, 18 * scale)
                } else {
                    Button(action: onBuy) {
                        HStack(spacing: 8 * scale) {
                            if buying { ProgressView().tint(.white) }
                            Text("花费").font(qlutchFont("NotoSansSC-Bold", 17 * scale)).foregroundStyle(buying ? Color.white : shopPrimaryText)
                            shopArt("shop_coin", 22 * scale)
                            Text(sku.price.map { ShopRules.formatCoins($0) } ?? "").font(qlutchFont("NotoSansSC-Bold", 17 * scale)).foregroundStyle(buying ? Color.white : shopPrimaryText)
                        }
                        .frame(maxWidth: .infinity)
                        .frame(height: 52 * scale)
                        .background(buying ? Color(red: 58/255, green: 65/255, blue: 88/255) : shopPrimaryFill)
                        .overlay(Capsule().stroke(!buying && QlutchDarkTheme.active ? QlutchDarkTheme.primaryStroke : Color.clear, lineWidth: 2))
                        .clipShape(Capsule())
                    }
                    .disabled(buying)
                    .padding(.top, 18 * scale)
                }
                Button(action: { if !buying { onDismiss() } }) {
                    Text("不用了").font(qlutchFont("NotoSansSC-Bold", 16 * scale)).foregroundStyle(QlutchDarkTheme.active ? QlutchDarkTheme.muted : Color(red: 61/255, green: 69/255, blue: 104/255))
                }
                .padding(.top, 16 * scale)
            }
            .padding(.horizontal, 20 * scale)
            .padding(.top, 16 * scale)
            .padding(.bottom, 28 * scale)
            .background(shopSurface)
            .clipShape(UnevenRoundedRectangle(topLeadingRadius: 28 * scale, topTrailingRadius: 28 * scale))
        }
    }
}

private struct DarkUnlockedSheet: View {
    var scale: CGFloat
    var onClose: () -> Void
    var onSettings: () -> Void

    var body: some View {
        ZStack(alignment: .bottom) {
            Color(red: 28/255, green: 33/255, blue: 70/255).opacity(0.38).ignoresSafeArea().onTapGesture(perform: onClose)
            VStack(spacing: 0) {
                shopArt("shop_dark", 128 * scale, height: 148 * scale).padding(.top, 20 * scale)
                Text("深色模式").font(qlutchFont("NotoSansSC-ExtraBold", 34 * scale)).foregroundStyle(Color.white).padding(.top, 10 * scale)
                Text("已解锁").font(qlutchFont("NotoSansSC-ExtraBold", 34 * scale)).italic().foregroundStyle(Color.white)
                Text("可在设置中找到开关").font(qlutchFont("NotoSansSC-Regular", 15 * scale)).foregroundStyle(Color.white).padding(.top, 18 * scale)
                Button(action: onSettings) {
                    Text("前往设置").font(qlutchFont("NotoSansSC-Bold", 17 * scale)).foregroundStyle(Color.white)
                        .frame(maxWidth: .infinity).frame(height: 52 * scale).background(shopNavy).clipShape(Capsule())
                }
                .padding(.top, 28 * scale)
            }
            .padding(.horizontal, 20 * scale)
            .padding(.top, 16 * scale)
            .padding(.bottom, 28 * scale)
            .background(LinearGradient(colors: [Color(red: 124/255, green: 58/255, blue: 237/255), Color(red: 91/255, green: 33/255, blue: 182/255), Color(red: 59/255, green: 7/255, blue: 100/255)], startPoint: .top, endPoint: .bottom))
            .clipShape(UnevenRoundedRectangle(topLeadingRadius: 28 * scale, topTrailingRadius: 28 * scale))
            .overlay(alignment: .topTrailing) {
                Button(action: onClose) {
                    shopArt("shop_close_light", 12.5 * scale)
                        .frame(width: 36 * scale, height: 36 * scale)
                }
                .padding(.top, 16 * scale)
                .padding(.trailing, 16 * scale)
            }
        }
    }
}

private struct ChestOpenPage: View {
    var prize: ShopPrize?
    var scale: CGFloat
    var onContinue: () -> Void
    @State private var step = 0

    var body: some View {
        ZStack(alignment: .bottom) {
            shopBg.ignoresSafeArea()
            VStack(spacing: 0) {
                Text("你获得了").font(qlutchFont("NotoSansSC-ExtraBold", 22 * scale)).foregroundStyle(shopInk)
                Text("神秘宝箱").font(qlutchFont("NotoSansSC-ExtraBold", 40 * scale)).foregroundStyle(shopInk).padding(.top, 6 * scale)
                if step < 3 {
                    Text(step >= 2 ? "稀有" : "普通").font(qlutchFont("NotoSansSC-Bold", 18 * scale)).foregroundStyle(QlutchDarkTheme.muted(Color(red: 106/255, green: 116/255, blue: 131/255))).padding(.top, 10 * scale)
                }
                ZStack {
                    if step >= 3 {
                        shopArt("shop_chest_lid", 244 * scale, height: 170 * scale).offset(y: -40 * scale)
                        shopArt("shop_chest_body", 210 * scale, height: 167 * scale).offset(y: 40 * scale)
                    } else if step >= 2 {
                        shopArt("shop_chest_rare", 238 * scale, height: 220 * scale)
                        shopArt("shop_spark", 26 * scale).offset(x: -120 * scale, y: -20 * scale)
                        shopArt("shop_spark", 34 * scale).offset(x: 130 * scale, y: 70 * scale)
                    } else {
                        shopArt("shop_chest", 223 * scale, height: 220 * scale)
                        shopArt("shop_spark", 28 * scale).offset(x: 118 * scale, y: 40 * scale)
                    }
                }
                .frame(height: (step >= 3 ? 370 : (step >= 2 ? 336 : 250)) * scale)
                .padding(.top, (step >= 3 ? 70 : 86) * scale)
                if step < 3 {
                    HStack(spacing: 22 * scale) {
                        ForEach(0..<(step >= 2 ? 2 : 3), id: \.self) { _ in
                            shopArt(step >= 2 ? "shop_chevron_rare" : "shop_chevron", 16 * scale, height: 9 * scale).rotationEffect(.degrees(180))
                        }
                    }
                    .padding(.top, 18 * scale)
                    Text(step >= 2 ? "继续点击！" : "点击打开宝箱")
                        .font(qlutchFont("NotoSansSC-Medium", 16 * scale))
                        .foregroundStyle(QlutchDarkTheme.muted(Color(red: 106/255, green: 116/255, blue: 131/255)))
                        .padding(.top, 12 * scale)
                } else {
                    HStack(spacing: 8 * scale) {
                        if prize == nil || prize?.kind == "coins" { shopArt("shop_coin", 22 * scale) }
                        else { shopArt(ShopRules.productImage(prize?.item ?? ""), 28 * scale) }
                        Text(ShopRules.prizeText(prize)).font(qlutchFont("NotoSansSC-ExtraBold", 28 * scale)).foregroundStyle(shopInk)
                    }
                    .padding(.top, 8 * scale)
                }
                Spacer()
            }
            .padding(.top, 78 * scale)
            if step >= 3 {
                Button(action: onContinue) {
                    Text("继续").font(qlutchFont("NotoSansSC-Bold", 17 * scale)).foregroundStyle(shopPrimaryText)
                        .frame(maxWidth: .infinity).frame(height: 52 * scale).background(shopPrimaryFill).clipShape(Capsule()).overlay(Capsule().stroke(QlutchDarkTheme.active ? QlutchDarkTheme.primaryStroke : Color.clear, lineWidth: 2))
                }
                .padding(.horizontal, 16 * scale)
                .padding(.bottom, 28 * scale)
            }
        }
        .contentShape(Rectangle())
        .onTapGesture {
            guard step < 3 else { return }
            step = ShopRules.nextChestStep(step)
            switch step {
            case 1: ShopSound.shared.play("chest_tap")
            case 2:
                ShopSound.shared.play("chest_tap")
                ShopSound.shared.play("chest_flash")
            case 3:
                ShopSound.shared.play("chest_tap")
                ShopSound.shared.play("chest_land")
                ShopSound.shared.play("chest_open")
                if prize?.kind == "coins" { ShopSound.shared.play("chest_coins") }
            default: break
            }
        }
    }
}

private struct SelectDecksPage: View {
    let accessToken: String
    var scale: CGFloat
    var onClose: () -> Void
    @State private var packs: [CatalogPack]?
    @State private var query = ""
    @State private var selected: [String] = []

    var body: some View {
        VStack(spacing: 0) {
            ZStack {
                Text("选择卡组").font(qlutchFont("NotoSansSC-ExtraBold", 18 * scale)).foregroundStyle(shopInk)
                HStack {
                    Spacer()
                    Button(action: onClose) {
                        shopArt("shop_close", 12 * scale)
                            .frame(width: 40 * scale, height: 40 * scale)
                            .background(shopSurface).clipShape(Circle())
                            .overlay(Circle().stroke(shopEdge(Color(red: 228/255, green: 232/255, blue: 240/255)), lineWidth: 1))
                    }
                }
                .padding(.trailing, 16 * scale)
            }
            .frame(height: 68 * scale)
            .padding(.top, 8 * scale)
            SearchCapsule(text: query, placeholder: "搜索我的卡组", onChange: { query = $0 }, onClear: { query = "" }, scale: scale)
                .padding(.horizontal, 16 * scale)
                .padding(.top, 8 * scale)
            Text("我的卡组").font(qlutchFont("NotoSansSC-ExtraBold", 22 * scale)).foregroundStyle(shopInk)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, 16 * scale)
                .padding(.top, 22 * scale)
                .padding(.bottom, 12 * scale)
            ScrollView {
                VStack(spacing: 12 * scale) {
                    ForEach((packs ?? []).filter { ShopRules.matchesQuery($0.title, query) }, id: \.pack_id) { pack in
                        deckRow(pack)
                    }
                }
                .padding(.horizontal, 16 * scale)
            }
            let enabled = ShopRules.shareEnabled(selected.count) && packs != nil
            Button {
                guard enabled, let packs else { return }
                let chosen = selected.compactMap { id in packs.first { $0.pack_id == id } }
                guard !chosen.isEmpty, chosen.count == selected.count else { return }
                let ids = chosen.map(\.pack_id)
                ShareFlowCenter.shared.openPackShare(SharePackRequest(
                    title: ShopRules.shareTitle(chosen.map(\.title)),
                    sheets: ShopRules.shareSheets(chosen.map(\.card_count)),
                    packId: ids[0],
                    packIds: ids
                ))
            } label: {
                Text("分享卡组").font(qlutchFont("NotoSansSC-Bold", 17 * scale)).foregroundStyle(enabled ? shopPrimaryText : Color.white)
                    .frame(maxWidth: .infinity).frame(height: 52 * scale)
                    .background(enabled ? shopPrimaryFill : Color(red: 167/255, green: 173/255, blue: 200/255))
                    .overlay(Capsule().stroke(enabled && QlutchDarkTheme.active ? QlutchDarkTheme.primaryStroke : Color.clear, lineWidth: 2))
                    .clipShape(Capsule())
            }
            .disabled(!enabled)
            .padding(.horizontal, 16 * scale)
            .padding(.bottom, 24 * scale)
        }
        .background(shopBg)
        .task {
            let loaded = await ShellRemote.mine(bearer: accessToken)
            if loaded.ok { packs = loaded.value } else { packs = nil }
        }
    }

    private func deckRow(_ pack: CatalogPack) -> some View {
        let on = selected.contains(pack.pack_id)
        return ZStack(alignment: .trailing) {
            PublicKnowledgePack(
                layout: .ListRow,
                owner: .Others,
                title: pack.title,
                meta: pack.card_count > 0 ? "\(pack.card_count) 张" : "",
                accent: packColor(pack.color),
                scale: scale,
                onOpen: {
                    if on { selected.removeAll { $0 == pack.pack_id } } else { selected.append(pack.pack_id) }
                },
                authorAvatar: { EmptyView() }
            )
            Button {
                if on { selected.removeAll { $0 == pack.pack_id } } else { selected.append(pack.pack_id) }
            } label: {
                RoundedRectangle(cornerRadius: 7 * scale)
                    .fill(on ? shopPrimaryFill : shopSurface)
                    .overlay(RoundedRectangle(cornerRadius: 7 * scale).stroke(on ? shopEdge(shopNavy) : shopEdge(Color(red: 201/255, green: 208/255, blue: 222/255)), lineWidth: 1))
                    .overlay { if on { shopArt("shop_check", 11 * scale, height: 8 * scale) } }
                    .frame(width: 24 * scale, height: 24 * scale)
            }
            .buttonStyle(.plain)
            .padding(.trailing, 16 * scale)
        }
    }
}

private func packColor(_ raw: String) -> Color {
    var hex = raw.trimmingCharacters(in: .whitespacesAndNewlines)
    if hex.hasPrefix("#") { hex.removeFirst() }
    guard let value = UInt64(hex, radix: 16), hex.count == 6 else { return Color(red: 108/255, green: 92/255, blue: 231/255) }
    return Color(red: Double((value >> 16) & 255) / 255, green: Double((value >> 8) & 255) / 255, blue: Double(value & 255) / 255)
}
