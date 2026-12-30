import SwiftUI

struct MeHomePage: View {
    @Environment(\.tabContentWidth) private var tabContentWidth
    let accessToken: String
    @Binding var hidesDock: Bool
    var openSettingsToken: Int = 0
    /// 设置页「退出登录」：清本地会话 + 后台 revoke 服务端会话（RootView 监听会话清空后回登录页）。
    var onLogout: () -> Void = {}
    var onOpenLive: () -> Void = {}
    /// 首页金币或连胜日历冰晶进入的商城点「前往设置」时递增。设置返回不落到「我的」商城，而是交回壳层回到原商城。
    var shopSettingsToken: Int = 0
    var onShopSettingsBack: () -> Void = {}
    @State private var shopSettingsExternal = false
    @ObservedObject private var darkMode = DarkModeCenter.shared
    @ObservedObject private var walletCoins = WalletCoinsCenter.shared
    @State private var shopReturn = false

    init(accessToken: String, hidesDock: Binding<Bool>, openSettingsToken: Int = 0, onLogout: @escaping () -> Void = {}, onOpenLive: @escaping () -> Void = {}, shopSettingsToken: Int = 0, onShopSettingsBack: @escaping () -> Void = {}) {
        self.accessToken = accessToken
        self._hidesDock = hidesDock
        self.openSettingsToken = openSettingsToken
        self.onLogout = onLogout
        self.onOpenLive = onOpenLive
        self.shopSettingsToken = shopSettingsToken
        self.onShopSettingsBack = onShopSettingsBack
        // 切 tab 回来页面会被重建：先用进程内缓存同步回填账号（不再弹骨架屏），同时在后台照常发请求静态刷新。
        let cached = ShellCache.shared.account(for: accessToken)
        _account = State(initialValue: cached ?? .empty)
        _accountLoaded = State(initialValue: cached != nil)
    }

    @State private var account = ShellAccount.empty
    // 仅首次加载（无缓存）时，我的首页头部与页签内容用骨架屏占位。
    @State private var accountLoaded = false
    @State private var tab = MeTab.activity
    @State private var place = MePlace.root
    // 我的首页顶部搜索态（参考知识包首页：点搜索圆钮 → [ShellSearchField + 取消] + ShellKeyboard，过滤「知识包」tab）。
    @State private var searchOn = false
    @State private var searchQuery = ""
    @State private var searchKeyboard = false
    /// 我的首页滚动偏移（内容坐标；onScrollGeometryChange 更新）——固定顶栏按它算「昵称 ↔ 小头像+昵称」淡入淡出进度。
    @State private var rootScrollY: CGFloat = 0
    @State private var sheet = MeSheet.none
    @State private var typeSize = TypeSize.normal
    @State private var locale = ""
    @State private var localeTouched = false
    @State private var sound = true
    @State private var music = true
    @State private var haptic = true
    @State private var dnd = false
    @State private var mailNotice = false
    @State private var reviewNotice = false
    @State private var packPublic = false
    @State private var privatePage = false
    @State private var showWordmark = true
    @State private var deleteText = ""
    @State private var nameDraft = ""
    @State private var ageDraft = ""
    @State private var country = ""
    @State private var grade = ""
    @State private var schoolName = ""
    @State private var forgotBanner = false
    @State private var countryQuery = ""
    @State private var schoolQuery = ""
    @State private var languageQuery = ""
    @State private var phoneDraft = ""
    @State private var emailDraft = ""
    @State private var noteDraft = ""
    @State private var pwFirst = ""
    @State private var pwSecond = ""
    @State private var pwCurrent = ""
    @State private var avatarCustom = false
    @State private var avatarPick: String? = nil
    @State private var avatarColor = 1
    // 动态记录点赞 / 表情选择 / 表情弹框索引：提升到页面根部，弹框全屏固定底部（不随内容滚动）。
    @State private var momentLiked: [Bool] = [false, false, false, false]
    @State private var momentPicked: [PublicRaster?] = [nil, nil, nil, nil]
    @State private var momentSheetFor = -1

    private var versionName: String {
        Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? ""
    }
    private var versionCode: String {
        let value = Bundle.main.object(forInfoDictionaryKey: "CFBundleVersion")
        if let text = value as? String { return text }
        if let number = value as? Int { return String(number) }
        return ""
    }
    private var dockPad: CGFloat { MeHomeRules.hidesDock(place) ? 24 : 130 }
    private var navTitle: String? {
        switch place {
        case .notice: return "通知"
        case .edit: return "编辑资料"
        case .settings: return "设置"
        case .contact: return "联系"
        case .account: return "账号信息"
        case .creator: return "创作者设置"
        case .security, .securityBound: return "登录与安全"
        case .root, .shop: return nil
        }
    }
    private var navBack: () -> Void {
        {
            switch place {
            case .contact, .account: place = .settings
            case .creator: place = .account
            case .security: place = .settings
            case .securityBound: place = .security
            case .settings:
                if shopSettingsExternal {
                    shopSettingsExternal = false
                    shopReturn = false
                    onShopSettingsBack()
                    place = .root
                } else {
                    place = shopReturn ? .shop : .root
                }
            case .shop: place = .root
            default: place = .root
            }
        }
    }
    /// 弹层打开时同样隐藏底部 Tab（否则 Tab 会盖在弹层上方，比如「添加表情」被 dock 遮住）。
    // 首页搜索态弹出公共 ShellKeyboard 时同样隐藏底部 dock，避免 dock 盖住键盘还有「取消/关闭」行。
    private var dockHidden: Bool { MeHomeRules.hidesDock(place) || sheet != .none || momentSheetFor >= 0 || (place == .root && searchOn && searchKeyboard) }

    private func pending() { TopToastCenter.shared.showCapsule(ShellCopy.pending) }

    var body: some View {
        ZStack {
            VStack(spacing: 0) {
                // 二级页页头改为固定渐变顶栏（overlay 在 ZStack 里，见下），只有内容区滚动；滚动列顶部留 56 栏高占位。
                ScrollView(showsIndicators: false) {
                    VStack(alignment: .leading, spacing: 0) {
                        if place != .root && place != .notice { Spacer().frame(height: 56) }
                        bodyForPlace
                    }
                    .padding(.bottom, dockPad + (MeHomeRules.showsPlus(place) ? 72 : 12))
                }
                .background((place == .notice && !QlutchDarkTheme.active ? Color.white : ShellTone.page).ignoresSafeArea())
                .onScrollGeometryChange(for: CGFloat.self) { geo in
                    geo.contentOffset.y + geo.contentInsets.top
                } action: { _, y in
                    rootScrollY = y
                }
            }
            // 我的首页固定顶栏（参考附件）：页面底色渐变透明背景，叠在滚动内容之上；滚动到顶栏遮住大头像时，
            // 左侧昵称淡出、交叉淡入「小头像 + 昵称」，再露出头像时恢复；搜索态整行换成搜索胶囊 + 取消。
            if place == .root {
                VStack(spacing: 0) {
                    rootTopBar
                    Spacer(minLength: 0)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
            }
            // 二级页固定渐变顶栏（参考附件）：叠在滚动内容之上，内容从顶栏下方滚过。
            // 通知页 = 白底渐变；设置及所有子页、编辑资料 = 页面底色 ShellTone.page 渐变（返回钮均贴左 16，与内容区对齐）。
            if let navTitle {
                VStack(spacing: 0) {
                    if place == .notice {
                        MeNoticeTopBar(title: navTitle, onBack: navBack)
                    } else {
                        MeNavBar(title: navTitle, onBack: navBack)
                    }
                    Spacer(minLength: 0)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
            }
            if MeHomeRules.showsPlus(place) {
                VStack {
                    Spacer()
                    HStack {
                        Spacer()
                        PageFab { pending() }.padding(.trailing, 16).padding(.bottom, dockPad)
                    }
                }
            }
            if sheet != .none { sheetHost }
            // 公共组件 MomentReactionSheet：贴页面根部渲染，全局固定底部的浮动弹层（不随滚动内容排布）。
            if momentSheetFor >= 0 {
                MomentReactionSheet(
                    reactions: LiveHomeRules.reactionOptions,
                    onDismiss: { momentSheetFor = -1 },
                    onPick: { asset in
                        if momentSheetFor >= 0 { momentPicked[momentSheetFor] = asset }
                        momentSheetFor = -1
                    }
                )
            }
            // 我的首页搜索态：公共 ShellKeyboard 贴底（与知识包首页搜索、组团学习搜索同一套），输入实时过滤「知识包」tab。
            if place == .root && searchOn && searchKeyboard {
                VStack(spacing: 0) {
                    Spacer(minLength: 0)
                    ShellKeyboard(
                        onInsert: { searchQuery += $0 },
                        onDelete: { if !searchQuery.isEmpty { searchQuery.removeLast() } },
                        onDone: { searchKeyboard = false }
                    )
                }
            }
        }
        .overlay {
            if place == .shop {
                ShopFlow(
                    accessToken: accessToken,
                    onBack: { place = .root },
                    onOpenSettings: { shopReturn = true; place = .settings },
                    onOpenLive: onOpenLive
                )
            }
        }
        .onChange(of: place) { _, next in
            hidesDock = dockHidden
            if next == .settings {
                Task {
                    let res = await ShopRemote.load(bearer: accessToken)
                    if res.ok, let snap = res.snapshot { DarkModeCenter.shared.apply(snap) }
                }
            }
        }
        .onChange(of: sheet) { _, _ in hidesDock = dockHidden }
        .onChange(of: momentSheetFor) { _, _ in hidesDock = dockHidden }
        .onChange(of: searchOn) { _, _ in hidesDock = dockHidden }
        .onChange(of: searchKeyboard) { _, _ in hidesDock = dockHidden }
        .onChange(of: openSettingsToken) { _, token in
            if token > 0 { place = .settings }
        }
        .onChange(of: shopSettingsToken) { _, token in
            if token > 0 {
                shopReturn = true
                shopSettingsExternal = true
                place = .settings
            }
        }
        .onAppear {
            if shopSettingsToken > 0 {
                shopReturn = true
                shopSettingsExternal = true
                place = .settings
            }
            MeV2TextScale.factor = MeHomeRules.typeScale(typeSize)
            hidesDock = dockHidden
        }
        .onDisappear {
            hidesDock = false
            MeV2TextScale.factor = 1
        }
        .task(id: accessToken) {
            let next = await loadShellAccount(accessToken: accessToken)
            let applied = ShellCache.shared.storeAccount(accessToken, next)
            account = applied
            if !localeTouched { locale = applied.locale }
            accountLoaded = true
        }
        .onChange(of: walletCoins.revision) { _, _ in
            if walletCoins.revision > 0, walletCoins.token == accessToken, let synced = walletCoins.coins {
                account.coins = synced
            }
        }
    }

    @ViewBuilder private var bodyForPlace: some View {
        switch place {
        case .root: rootBody
        case .notice: noticeBody
        case .edit: editBody
        case .settings: settingsBody
        case .contact: contactBody
        case .account: accountBody
        case .creator: creatorBody
        case .security: securityBody(bound: false)
        case .securityBound: securityBody(bound: true)
        case .shop: EmptyView()
        }
    }

    // MARK: - 我的首页（标准版头部 + 四页签）

    private var rootBody: some View {
        VStack(alignment: .leading, spacing: 0) {
            // 顶部昵称行已改为固定顶栏 rootTopBar（overlay 在 ZStack 里）：滚动列内保留同高占位——
            // 普通态 48（nickTop 8 + 圆钮 40），搜索态 60（ShellSearchField 44 + 上下 8）。
            Spacer().frame(height: searchOn ? 60 : 48)
            if accountLoaded {
                MeHeader(
                    account: account,
                    schoolLine: MeHomeRules.headerSchoolLine(school: schoolName, grade: grade, age: account.age),
                    onEdit: { openEdit() },
                    onPending: pending
                )
            } else {
                MeHeaderSkeleton()
            }
            MeTabs(tab: tab) { next in
                tab = next
                if next != .packs {
                    searchOn = false
                    searchQuery = ""
                    searchKeyboard = false
                }
            }
            if !accountLoaded {
                MeTabSkeleton()
            } else {
            switch tab {
            case .activity: MeActivityTab(
                liked: momentLiked,
                picked: momentPicked,
                onLike: { momentLiked[$0].toggle() },
                onAddReaction: { momentSheetFor = $0 },
                onPending: pending
            )
            case .data: dataTab
            case .packs: packsTab
            case .school: schoolTab
            }
            }
        }
    }

    /// 我的首页固定顶栏（参考附件 4d1edb02）：通栏、页面底色 → 透明竖向渐变（底部多留 10 渐隐区），叠在滚动内容之上。
    /// 普通态：左昵称 28 bold、右 查找/通知/设置 三圆钮（Ø40）；滚动到顶栏遮住大头像时昵称淡出、交叉淡入「小头像 Ø36 + 昵称」；
    /// 搜索态：整行换成公共 ShellSearchField（「搜索我的知识包…」）+「取消」（与知识包首页搜索态一致）。
    private var rootTopBar: some View {
        let compact = MeCompactHeader.alpha(
            scrollY: rootScrollY,
            avatarTop: MeCompactHeader.avatarTop,
            barBottom: MeCompactHeader.barBottom,
            fadeRange: MeCompactHeader.fadeRange
        )
        return Group {
            if searchOn {
                searchHeader
            } else {
                HStack(alignment: .bottom, spacing: 8) {
                    ZStack(alignment: .bottomLeading) {
                        if accountLoaded {
                        // 未遮挡：纯昵称（原样）。
                        Text(account.nickname)
                            .font(meFont("NotoSansSC-SemiBold", 28))
                            .tracking(-0.84)
                            .foregroundStyle(ShellTone.ink)
                            .lineLimit(1)
                            .opacity(Double(1 - compact))
                        // 遮挡态：小头像 Ø36 + 昵称，与纯昵称交叉淡入淡出。
                        HStack(spacing: MeCompactHeader.avatarGap) {
                            ZooFaceImage(slug: account.avatarSlug)
                                .frame(width: MeCompactHeader.avatarSide, height: MeCompactHeader.avatarSide)
                                .clipShape(Circle())
                            Text(account.nickname)
                                .font(meFont("NotoSansSC-SemiBold", 28))
                                .tracking(-0.84)
                                .foregroundStyle(ShellTone.ink)
                                .lineLimit(1)
                        }
                        .opacity(Double(compact))
                        } else {
                            SkeletonBlock(cornerRadius: 10).frame(width: 132, height: 30)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    CircleIconButton(showEdge: DarkModeCenter.shared.active, action: {
                        tab = .packs
                        searchQuery = ""
                        searchOn = true
                        searchKeyboard = true
                    }) { ChatHeaderAlignedCircleMark(kind: .Search) }.accessibilityLabel("查找")
                    CircleIconButton(showEdge: DarkModeCenter.shared.active, action: { place = .notice }) { ChatHeaderAlignedCircleMark(kind: .Bell) }.accessibilityLabel("通知")
                    CircleIconButton(showEdge: DarkModeCenter.shared.active, action: { place = .settings }) { ChatHeaderAlignedCircleMark(kind: .Settings) }.accessibilityLabel("设置")
                }
                .padding(.horizontal, 16)
                .padding(.top, 8)
                .frame(height: 48, alignment: .bottom)
            }
        }
        .frame(maxWidth: .infinity)
        .padding(.bottom, 10)
        .background(
            LinearGradient(colors: [ShellTone.page, ShellTone.page.opacity(0)], startPoint: .top, endPoint: .bottom)
        )
    }

    /// 顶部搜索态（参考知识包首页顶栏搜索态，复用公共 ShellSearchField + 同款「取消」）：昵称 + 三圆钮一行 → [搜索胶囊 + 取消]。
    private var searchHeader: some View {
        HStack(spacing: 0) {
            ShellSearchField(placeholder: "搜索我的知识包…", text: $searchQuery, submitState: true)
            Button("取消") {
                searchOn = false
                searchQuery = ""
                searchKeyboard = false
            }
            .font(qlutchFont("NotoSansSC-SemiBold", 15))
            .foregroundStyle(ShellTone.brand)
            .padding(.leading, 12)
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 8)
    }

    private func openEdit() {
        place = .edit
    }

    // MARK: - 数据 tab（02 稿）

    private var dataTab: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack(alignment: .top, spacing: 16) {
                VStack(alignment: .leading, spacing: 0) {
                    HStack(spacing: 10) {
                        ZStack(alignment: .top) {
                            PublicRasterImage(asset: .shieldBlue)
                                .frame(width: 48, height: 56)
                            Text("7")
                                .font(meFont("NotoSansSC-SemiBold", 16))
                                .foregroundStyle(.white)
                                .padding(.top, 13)
                        }
                        .frame(width: 48, height: 56)
                        VStack(alignment: .leading, spacing: 0) {
                            Text("老兵").font(meFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ShellTone.ink)
                            Text("等级 7").font(meFont("NotoSansSC-Regular", 12)).foregroundStyle(ShellTone.muted)
                        }
                    }
                    Spacer(minLength: 8)
                    Text(MeHomeRules.experienceText())
                        .font(meFont("NotoSansSC-SemiBold", 14))
                        .foregroundStyle(Color(meHex: 0x00BFA6))
                        .padding(.horizontal, 12)
                        .frame(height: 36)
                        .background(MeV2Tone.mintChip)
                        .clipShape(RoundedRectangle(cornerRadius: 18))
                }
                .frame(maxWidth: .infinity, alignment: .leading)

                VStack(alignment: .leading, spacing: 0) {
                    HStack(spacing: 10) {
                        PublicRasterImage(asset: .coin)
                            .frame(width: 40, height: 40)
                        VStack(alignment: .leading, spacing: 0) {
                            let coinText = account.coins.flatMap { MeHomeRules.coinsText($0) }.flatMap { $0.isEmpty ? nil : $0 } ?? "0"
                            Text(coinText).font(meFont("NotoSansSC-SemiBold", 20)).foregroundStyle(ShellTone.ink)
                            Text("金币").font(meFont("NotoSansSC-Regular", 12)).foregroundStyle(ShellTone.muted)
                        }
                    }
                    Spacer(minLength: 8)
                    Button(action: { shopReturn = false; place = .shop }) {
                        Text("商店")
                            .font(meFont("NotoSansSC-SemiBold", 14))
                            .foregroundStyle(ShellTone.ink)
                            .padding(.horizontal, 12)
                            .frame(height: 36)
                            .background(QlutchDarkTheme.surface(Color.white))
                            .clipShape(RoundedRectangle(cornerRadius: 18))
                            .overlay(RoundedRectangle(cornerRadius: 18).stroke(ShellTone.line, lineWidth: 1.5))
                    }
                    .buttonStyle(.plain)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .padding(16)
            .frame(height: 136)
            .meFeedCard(radius: 22)

            // 原始 APP：等级卡→横幅 0.0191H=16.1pt；横幅高 0.1195H=100.9pt（figma 稿 72pt）。
            Spacer().frame(height: 16.1)
            // 新芽联赛横幅 358×100.9 r20 紫渐变。
            Button(action: pending) {
                HStack(spacing: 0) {
                    PublicRasterImage(asset: .sprout).frame(width: 52, height: 52)
                    Spacer().frame(width: 10)
                    VStack(alignment: .leading, spacing: 0) {
                        Text("新芽联赛").font(meFont("NotoSansSC-SemiBold", 16)).foregroundStyle(.white)
                        Spacer().frame(height: 4)
                        HStack(spacing: 4) {
                            MeClock(tint: .white, side: 12)
                            Text("剩余 6 天").font(meFont("NotoSansSC-Regular", 12)).foregroundStyle(.white)
                        }
                        .padding(.horizontal, 8)
                        .padding(.vertical, 3)
                        .background(Color.white.opacity(0.18))
                        .clipShape(RoundedRectangle(cornerRadius: 11))
                    }
                    Spacer(minLength: 0)
                    MeIconMark(.rowArrow, tint: .white, w: 8.36, h: 15.17)
                }
                .padding(.horizontal, 16)
                .frame(height: 100.9)
                .background(
                    LinearGradient(
                        stops: [
                            .init(color: MeV2Tone.bannerStart, location: 0),
                            .init(color: MeV2Tone.bannerMid, location: 0.45),
                            .init(color: MeV2Tone.bannerEnd, location: 1),
                        ],
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    )
                )
                .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
            }
            .buttonStyle(.plain)

            Spacer().frame(height: 26)
            // 萌宠图鉴标题行 + 横滚卡 128.4 宽（原始 APP：第三卡右缘出屏）。
            HStack {
                Text("萌宠图鉴").font(meFont("NotoSansSC-SemiBold", 17)).foregroundStyle(ShellTone.ink)
                Spacer()
                Button("查看全部", action: pending)
                    .font(meFont("NotoSansSC-Regular", 13))
                    .foregroundStyle(ShellTone.muted)
                    .buttonStyle(.plain)
            }
            .frame(height: 24)

            Spacer().frame(height: 8.67)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8.4) {
                    ZStack {
                        MeProgressRing(progress: 0.75, side: 88)
                        PublicRasterImage(asset: .petEgg).frame(width: 80, height: 80)
                    }
                    .frame(width: 128.4, height: 112)
                    .meFeedCard(radius: 18)

                    PublicRasterImage(asset: .petDolphin)
                        .frame(width: 88, height: 88)
                        .frame(width: 128.4, height: 112)
                        .meFeedCard(radius: 18)

                    PublicRasterImage(asset: .petDeer)
                        .frame(width: 88, height: 88)
                        .frame(width: 128.4, height: 112)
                        .meFeedCard(radius: 18)
                }
            }

            // ---- 02 数据-完整滚动 下半部分（specs/31 尾部）：热门收藏 3 卡 + 徽章 3 卡（112×146 r18）----
            Spacer().frame(height: 24)
            Text("热门收藏").font(meFont("NotoSansSC-SemiBold", 17)).foregroundStyle(ShellTone.ink)
            Spacer().frame(height: 4)
            // 原始 APP：热门收藏卡 415px=128.4 宽、gap 27px=8.4，横滚（第三卡右缘出屏）。
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8.4) {
                    ForEach(MeHomeRules.favorites, id: \.name) { fav in
                        MeDataCell(asset: meFavRaster(fav.name), title: fav.name, sub: fav.days, width: 128.4, height: 146)
                    }
                }
            }
            Spacer().frame(height: 25)
            Text("徽章").font(meFont("NotoSansSC-SemiBold", 17)).foregroundStyle(ShellTone.ink)
            Spacer().frame(height: 4)
            // 原始 APP 徽章为两列大卡（565×494px=174.9×152.9pt，行/列 gap 8.2），3 项排成 2 行（第二行右侧留空）。
            VStack(spacing: 8.2) {
                ForEach([0, 2], id: \.self) { start in
                    HStack(spacing: 8.2) {
                        ForEach(start..<min(start + 2, MeHomeRules.badges.count), id: \.self) { i in
                            let badge = MeHomeRules.badges[i]
                            MeDataCell(asset: meBadgeRaster(badge.name), title: badge.name, sub: badge.detail, width: 174.9, height: 152.9, icon: 88)
                        }
                        if start + 1 >= MeHomeRules.badges.count {
                            Spacer(minLength: 0)
                        }
                    }
                }
            }
        }
        .padding(.horizontal, 16)
        .padding(.top, 30)
    }

    // MARK: - 知识包 tab（03 稿）

    private var packsTab: some View {
        let bars: [Color] = [Color(meHex: 0x00BFA6), Color(meHex: 0x6C5CE7), Color(meHex: 0xFFFFC93C), Color(meHex: 0xFFFF6B4A)]
        let progress: [Int] = [35, 60, 50, 80]
        // 知识包卡片统一复用知识包首页的公共组件 PublicKnowledgePack(ListRow, Mine)：白卡 r24 + 左侧色条 16 + 标题 17 bold / 副标 14
        // + 右侧 ⋮/立体进度环一列（贴右 10）；原私有 76 高色条卡已删除。
        // 原始 APP 实测：卡间距 40px=13.9pt（figma 稿 10pt）。
        // 搜索态：与知识包首页搜索一致，按标题实时过滤（忽略大小写）；不命中不渲染。
        let shown = Array(MeHomeRules.demoPacks.enumerated()).filter {
            !searchOn || $0.element.title.localizedCaseInsensitiveContains(searchQuery)
        }
        return VStack(alignment: .leading, spacing: 13.9) {
            ForEach(shown, id: \.offset) { index, pack in
                PublicKnowledgePack(
                    layout: .ListRow,
                    owner: .Mine,
                    title: pack.title,
                    meta: pack.cards,
                    accent: bars[index % bars.count],
                    progressPercent: progress[index % progress.count],
                    onOpen: { if !MeHomeRules.demoPackOpensPage(pack) { pending() } },
                    // ⋮ 弹框在公共 PublicKnowledgePack 内部（编辑/分享/移动/复制/归档）；本页示例数据无真实操作，选中后走待开放提示。
                    onMenuAction: { _ in pending() }
                )
            }
        }
        .padding(.horizontal, 16)
        .padding(.top, 30)
    }

    // MARK: - 学校 tab（04 空态 / 05 有数据态）

    @ViewBuilder private var schoolTab: some View {
        if !MeHomeRules.schoolHasAccountData() {
            // 原始 APP 空态：浅色圆底 Ø96.6pt（0.2476W，色 rgb(241,244,249)）+ 内螺旋 ~50pt，圆底底→文案 22.6pt。
            VStack(spacing: 22.6) {
                ZStack {
                    Circle().fill(QlutchDarkTheme.surface(Color(meHex: 0xF1F4F9))).frame(width: 96.6, height: 96.6)
                    PublicRasterImage(asset: .emptySpiral).frame(width: 50, height: 50)
                }
                Text("还没有学校").font(meFont("NotoSansSC-SemiBold", 20)).foregroundStyle(ShellTone.ink)
            }
            .frame(maxWidth: .infinity)
            .padding(.top, 53.5)
        } else {
            VStack(alignment: .leading, spacing: 10) {
                HStack(spacing: 8) {
                    PublicRasterImage(asset: .flame).frame(width: 22, height: 22)
                    Text("在星河中学很受欢迎").font(meFont("NotoSansSC-SemiBold", 14)).foregroundStyle(ShellTone.ink)
                }
                .padding(.horizontal, 14)
                .frame(height: 44)
                .frame(maxWidth: .infinity, alignment: .leading)
                .meFeedCard(radius: 22)

                ForEach(Array(schoolHotPacks.enumerated()), id: \.offset) { _, pack in
                    Button(action: pending) {
                        HStack(spacing: 0) {
                            Rectangle().fill(pack.bar).frame(width: 8)
                            VStack(alignment: .leading, spacing: 0) {
                                Text(pack.title).font(meFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ShellTone.ink)
                                Text(pack.meta).font(meFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
                                Spacer(minLength: 0)
                                HStack(spacing: 6) {
                                    if let author = pack.author {
                                        ShellAsset(name: LiveHomeRules.portrait(author), crop: true)
                                            .frame(width: 18, height: 18)
                                            .clipShape(Circle())
                                        Text(author).font(meFont("NotoSansSC-Regular", 12)).foregroundStyle(ShellTone.muted)
                                    } else {
                                        Text("by 官方").font(meFont("NotoSansSC-Regular", 12)).foregroundStyle(ShellTone.muted)
                                    }
                                }
                            }
                            .padding(.leading, 14)
                            .padding(.vertical, 14)
                            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
                            MeDots(tint: ShellTone.ink, side: 22)
                            Spacer().frame(width: 16)
                        }
                        .frame(height: 92)
                        .meFeedCard(radius: 18)
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(.horizontal, 16)
            .padding(.top, 30)
        }
    }

    // MARK: - 通知页（06 稿）

    private var noticeBody: some View {
        // 附件版通知页：通栏白底列表，固定顶栏占位 68（56 栏高 + 12 渐隐区），行间 1pt 分隔线（左右缩进 16）。
        // 行由内部通知消息行组件 MeNoticeRow 按状态值渲染（回关 / 被超越 / 请求回关 / 关注了你 / 好友消息）。
        VStack(alignment: .leading, spacing: 0) {
            Spacer().frame(height: 68)
            VStack(spacing: 0) {
                // 顶栏下方首条分隔线（附件 y≈115.7 设计，位于顶栏下 12）：与行间分隔线同规格。
                Rectangle().fill(MeV2Tone.noticeDivider).frame(height: 1).padding(.horizontal, 16)
                ForEach(Array(meNoticeDemoItems.enumerated()), id: \.offset) { index, item in
                    MeNoticeRow(
                        item: item,
                        onFollowBack: pending,
                        onWave: pending,
                        onChat: pending,
                        showDivider: index != meNoticeDemoItems.count - 1
                    )
                }
            }
            .background(QlutchDarkTheme.surface(Color.white))
        }
    }

    // MARK: - 编辑资料页（07 稿）

    private var editBody: some View {
        VStack(alignment: .leading, spacing: 0) {
            Spacer().frame(height: 12)
            ZStack(alignment: .bottomTrailing) {
                Button {
                    avatarPick = account.avatarSlug
                    avatarCustom = false
                    avatarColor = 1
                    sheet = .avatar
                } label: {
                    ZooFaceImage(slug: account.avatarSlug)
                        .frame(width: 96, height: 96)
                        .clipShape(Circle())
                }
                .buttonStyle(.plain)
                ZStack {
                    RoundedRectangle(cornerRadius: 16, style: .continuous).fill(QlutchDarkTheme.surface(Color.white))
                    RoundedRectangle(cornerRadius: 16, style: .continuous).stroke(Color(meHex: 0xE1E8F0).opacity(0.06), lineWidth: 1)
                    MeCamera(tint: ShellTone.ink, side: 18)
                }
                .frame(width: 32, height: 32)
                .offset(x: 2, y: 2)
            }
            .frame(maxWidth: .infinity, alignment: .center)
            .padding(.top, 0)
            Spacer().frame(height: 20)

            VStack(spacing: 0) {
                MeProfileRow(icon: .contact, flag: "", title: "姓名", value: account.nickname.isEmpty ? "0" : account.nickname) {
                    nameDraft = account.nickname
                    sheet = .name
                }
                MeCardDivider()
                MeProfileRow(icon: .info, flag: "", title: "年龄", value: account.age.isEmpty ? "0" : account.age) {
                    ageDraft = account.age
                    sheet = .age
                }
                MeCardDivider()
                MeProfileRow(
                    icon: nil,
                    flag: MeHomeRules.countryFlag(country.isEmpty ? "中国香港" : country),
                    title: "国家",
                    value: country.isEmpty ? "0" : country
                ) {
                    countryQuery = ""
                    sheet = .country
                }
            }
            .meCard(radius: 20)
            .padding(.horizontal, 16)

            Spacer().frame(height: 14)

            VStack(spacing: 0) {
                MeProfileRow(icon: .gradCap, flag: "", title: "学校", value: schoolName.isEmpty ? "0" : schoolName) {
                    schoolQuery = ""
                    sheet = .school
                }
                MeCardDivider()
                MeProfileRow(icon: .letterA, flag: "", title: "年级", value: grade.isEmpty ? "0" : grade) {
                    sheet = .grade
                }
            }
            .meCard(radius: 20)
            .padding(.horizontal, 16)

            Spacer().frame(height: 16)
            MeGhostButton("移除教育信息", width: 326) {
                schoolName = ""
            }
            .frame(maxWidth: .infinity)
            Spacer().frame(height: 16)

            HStack(spacing: 12) {
                ZStack {
                    RoundedRectangle(cornerRadius: 18, style: .continuous).fill(MeV2Tone.iconCircle)
                    MeIconMark(.lock, tint: ShellTone.ink, w: 18)
                }
                .frame(width: 36, height: 36)
                Text("私密主页").font(meFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ShellTone.ink)
                Spacer(minLength: 0)
                MeToggle(on: privatePage) { privatePage = $0 }
            }
            .padding(.horizontal, 16)
            .frame(height: 66)
        }
    }

    // MARK: - 设置主列表（15 稿）

    private var settingsBody: some View {
        VStack(alignment: .leading, spacing: 0) {
            Spacer().frame(height: 8)
            MePlanCard(onPending: pending)
            // 原始 APP：方案卡→快捷卡 31pt（figma 稿 14pt）。
            Spacer().frame(height: 31)

            VStack(spacing: 0) {
                MeSettingRow(row: MeRowData(icon: .gift, title: "邀请好友", subtitle: "每邀请一位好友，即可获得 1,000 金币", onClick: { ShareFlowCenter.shared.openInvite() }))
                MeSettingRow(row: MeRowData(icon: .contact, title: "联系我们", onClick: { place = .contact }))
                MeSettingRow(row: MeRowData(icon: .help, title: "帮助", onClick: pending))
                MeSettingRow(row: MeRowData(icon: .discord, title: "加入我们的 Discord", onClick: pending), showDivider: false)
            }
            .meCard(radius: 20)
            .padding(.horizontal, 16)

            Spacer().frame(height: 12)
            MeSectionLabel(label: "账号设置")
            // 原始 APP：语言是独立白卡（行高 91、标题+值两行左对齐+chevron），与下方大卡间距仅 5.9pt。
            VStack(spacing: 0) {
                MeSettingRow(
                    row: MeRowData(icon: .letterA, title: "语言", subtitle: MeHomeRules.localeLabel(locale), onClick: { languageQuery = ""; sheet = .language }),
                    showDivider: false,
                    height: 91
                )
            }
            .meCard(radius: 20)
            .padding(.horizontal, 16)
            Spacer().frame(height: 5.9)
            VStack(spacing: 0) {
                let rows: [MeRowData] = [
                    MeRowData(icon: .speaker, title: "声音", trailing: .toggle, checked: sound, onToggle: { sound = $0 }),
                    MeRowData(icon: .musicNote, title: "音乐", trailing: .toggle, checked: music, onToggle: { music = $0 }),
                    MeRowData(icon: .vibrate, title: "触感", trailing: .toggle, checked: haptic, onToggle: { haptic = $0 }),
                    darkMode.purchased
                        ? MeRowData(icon: .moon, title: "深色模式", trailing: .toggle, checked: darkMode.active, onToggle: { want in
                            guard darkMode.purchased else { return }
                            Task {
                                let res = await ShopRemote.setDarkMode(bearer: accessToken, enabled: want)
                                if res.ok, let snap = res.snapshot { DarkModeCenter.shared.apply(snap) }
                            }
                        })
                        : MeRowData(icon: .moon, title: "深色模式", value: "从商店解锁", trailing: .value, onClick: {}),
                    MeRowData(icon: .bellSlash, title: "免打扰", trailing: .toggle, checked: dnd, onToggle: { dnd = $0 }),
                    MeRowData(icon: .envelope, title: "邮件提醒", trailing: .toggle, checked: mailNotice, onToggle: { mailNotice = $0 }),
                    MeRowData(icon: .envelope, title: "知识卡复习提醒", trailing: .toggle, checked: reviewNotice, onToggle: { reviewNotice = $0 }),
                    MeRowData(icon: .broadcast, title: "知识包公开", trailing: .toggle, checked: packPublic, onToggle: { packPublic = $0 }),
                    // 原始 APP：字号的值也在标题下方第二行（非行右侧）。
                    MeRowData(icon: .letterA, title: "字号", subtitle: MeHomeRules.typeLabel(typeSize), onClick: { sheet = .type }),
                    MeRowData(icon: .info, title: "账号信息", onClick: { place = .account }),
                    MeRowData(icon: .lock, title: "登录与安全", onClick: { place = .security }),
                    // 退出登录：真实登出（AuthSession.logout 清本地会话 + 后台 revoke 服务端会话 → 回登录页）。
                    MeRowData(icon: .signOut, title: "退出登录", onClick: { onLogout() }),
                ]
                ForEach(Array(rows.enumerated()), id: \.offset) { index, row in
                    MeSettingRow(row: row, showDivider: index < rows.count - 1)
                }
            }
            .meCard(radius: 20)
            .padding(.horizontal, 16)

            Spacer().frame(height: 12)
            VStack(spacing: 0) {
                MeSettingRow(row: MeRowData(icon: .trash, title: "删除账号", iconCircleBg: MeV2Tone.warnCircle, onClick: { deleteText = ""; sheet = .delete }), showDivider: false)
            }
            .meCard(radius: 20)
            .padding(.horizontal, 16)

            // 原始 APP：删除卡→法务链接 47.9pt（figma 稿 26pt）、页底留白 83.3pt（figma 稿 49pt）。
            Spacer().frame(height: 48)
            VStack(spacing: 24) {
                MeFooterLink(label: "隐私政策", onClick: pending)
                MeFooterLink(label: "使用条款", onClick: pending)
                MeFooterLink(label: "恢复购买", onClick: pending)
            }
            .frame(maxWidth: .infinity)
            .padding(.bottom, 58)
        }
    }

    // MARK: - 联系我们（18 稿）

    private var contactBody: some View {
        VStack(alignment: .leading, spacing: 0) {
            Spacer().frame(height: 8)
            Text("联系我们")
                .font(meFont("NotoSansSC-SemiBold", 26))
                .tracking(-0.78)
                .foregroundStyle(ShellTone.ink)
                .padding(.horizontal, 16)
            Spacer().frame(height: 6)
            Text("我们很想听到你的声音。欢迎把反馈、问题或建议发给我们。")
                .font(meFont("NotoSansSC-Regular", 15))
                .foregroundStyle(ShellTone.muted)
                .padding(.horizontal, 16)
            Spacer().frame(height: 20)
            Text("你的邮箱")
                .font(meFont("NotoSansSC-SemiBold", 13))
                .foregroundStyle(ShellTone.muted)
                .padding(.horizontal, 16)
            Spacer().frame(height: 8)
            MeField($emailDraft, "请输入邮箱地址").padding(.horizontal, 16)
            // 原始 APP（18）：邮箱框底→「你的留言」标签 29.7pt（figma 稿 10pt）；留言框高 0.2507H=211.6pt（figma 140）；留言框底→发送按钮 42.7pt（figma 16）。
            Spacer().frame(height: 30)
            Text("你的留言")
                .font(meFont("NotoSansSC-SemiBold", 13))
                .foregroundStyle(ShellTone.muted)
                .padding(.horizontal, 16)
            Spacer().frame(height: 8)
            MeField($noteDraft, "把你想说的写在这里…", gray: false, height: 211.6, singleLine: false).padding(.horizontal, 16)
            Spacer().frame(height: 42.7)
            MePrimaryButton("发送留言", width: 358, action: pending).frame(maxWidth: .infinity)
        }
    }

    // MARK: - 账号信息（19 稿）

    private var accountBody: some View {
        VStack(alignment: .leading, spacing: 0) {
            Spacer().frame(height: 8)
            VStack(spacing: 0) {
                MeSettingRow(row: MeRowData(icon: .ticket, title: "创作者设置", onClick: { place = .creator }), showDivider: false)
            }
            .meCard(radius: 20)
            .padding(.horizontal, 16)
            // 原始 APP：创作者卡→应用信息标题 0.0976W≈38pt（字形口径），figma 稿 8pt。
            Spacer().frame(height: 30)
            MeSectionLabel(label: "应用信息")
            VStack(spacing: 0) {
                let rows = meAppInfoRows(userId: account.userId, versionName: versionName, versionCode: versionCode)
                ForEach(Array(rows.enumerated()), id: \.offset) { index, row in
                    MeInfoRowView(row: row, onPending: pending)
                    if index < rows.count - 1 { MeCardDivider() }
                }
            }
            .meCard(radius: 20)
            .padding(.horizontal, 16)
            Spacer().frame(height: 20)
        }
    }

    // MARK: - 创作者设置（20 稿）

    private var creatorBody: some View {
        VStack(alignment: .leading, spacing: 0) {
            Spacer().frame(height: 8)
            // 原始 APP（20 创作者设置）：行高 84.7/105/105（figma 稿 65）；字号值在标题下方（非行右侧）。
            VStack(spacing: 0) {
                MeSettingRow(row: MeRowData(icon: .letterA, title: "字号", subtitle: MeHomeRules.typeLabel(typeSize), onClick: { sheet = .type }), height: 84.7)
                MeSettingRow(row: MeRowData(icon: .wordmarkIcon, title: "显示词标", subtitle: "在答题顶栏显示 Qlutch 词标", trailing: .toggle, checked: showWordmark, onToggle: { showWordmark = $0 }), height: 105)
                MeSettingRow(row: MeRowData(icon: .gradCap, title: "加入创作者学校", subtitle: "面向 UGC 创作者的非公开学校", onClick: pending), showDivider: false, height: 105)
            }
            .meCard(radius: 20)
            .padding(.horizontal, 16)
            Spacer().frame(height: 20)
        }
    }

    // MARK: - 登录与安全（21/22 稿）

    private func securityBody(bound: Bool) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            if forgotBanner {
                Spacer().frame(height: 4)
                MeForgotBanner { forgotBanner = false }
            }
            // 原始 APP（21）：段间距 7.24%H=61pt（figma 稿 43pt）→ 标签上下各 21 + 标签行高 28 约 61。
            Spacer().frame(height: 8)
            MeSectionLabel(label: "手机")
            MeSecurityCard(icon: .phone, title: account.regionCode.isEmpty ? "+86" : account.regionCode, subtitle: "修改或移除", showArrow: true) {
                phoneDraft = ""
                sheet = .phone
            }
            Spacer().frame(height: 21)
            MeSectionLabel(label: "邮箱")
            MeSecurityCard(icon: .envelope, title: bound ? "已绑定邮箱" : "还没有邮箱", subtitle: bound ? "修改" : "添加", showArrow: true) {
                emailDraft = ""
                sheet = bound ? .editEmail : .addEmail
            }
            Spacer().frame(height: 21)
            MeSectionLabel(label: "密码")
            MeSecurityCard(icon: .plusIcon, title: "密码", subtitle: bound ? "添加" : "请先添加邮箱", showArrow: bound) {
                pwFirst = ""
                pwSecond = ""
                pwCurrent = ""
                sheet = .addPassword
            }
            Spacer().frame(height: 21)
            MeSectionLabel(label: "社交账号")
            VStack(spacing: 0) {
                MeSocialRow(google: true, onBind: pending)
                MeCardDivider()
                MeSocialRow(google: false, onBind: pending)
            }
            .meCard(radius: 20)
            .padding(.horizontal, 16)
            Spacer().frame(height: 20)
        }
    }

    // MARK: - 弹层宿主（08-30 稿）

    private func meSheetTitle(_ sheet: MeSheet) -> String {
        switch sheet {
        case .none: return ""
        case .avatar: return "编辑头像"
        case .name: return "姓名"
        case .age: return "年龄"
        case .country: return "国家"
        case .school: return "你在哪所学校就读？"
        case .grade: return "年级"
        case .language: return "语言"
        case .type: return "字号"
        case .phone: return "手机号"
        case .addEmail: return "添加邮箱"
        case .editEmail: return "修改邮箱"
        case .emailSent: return "添加邮箱"
        case .addPassword: return "添加密码"
        case .changePassword: return "修改密码"
        case .forgotPassword: return "登录与安全"
        case .delete: return "删除你的账号"
        }
    }

    @ViewBuilder private var sheetHost: some View {
        switch sheet {
        case .none:
            EmptyView()
        case .avatar:
            MeSheetChrome(meSheetTitle(.avatar), onDismiss: { sheet = .none }) { avatarSheet }
        case .name:
            MeSheetChrome(meSheetTitle(.name), onDismiss: { sheet = .none }) { fieldSheet("姓名", $nameDraft) }
        case .age:
            MeSheetChrome(meSheetTitle(.age), onDismiss: { sheet = .none }) { fieldSheet("年龄", $ageDraft) }
        case .country:
            MeSheetChrome(meSheetTitle(.country), onDismiss: { sheet = .none }) { countrySheet }
        case .school:
            MeSheetChrome(meSheetTitle(.school), onDismiss: { sheet = .none }) { schoolSheet }
        case .grade:
            MeSheetChrome(meSheetTitle(.grade), onDismiss: { sheet = .none }) { gradeSheet }
        case .language:
            MeSheetChrome(meSheetTitle(.language), onDismiss: { sheet = .none }) { languageSheet }
        case .type:
            MeSheetChrome(meSheetTitle(.type), onDismiss: { sheet = .none }) { typeSheet }
        case .phone:
            MeSheetChrome(meSheetTitle(.phone), onDismiss: { sheet = .none }) { phoneSheet }
        case .addEmail:
            MeSheetChrome(meSheetTitle(.addEmail), onDismiss: { sheet = .none }) { addEmailSheet }
        case .editEmail:
            MeSheetChrome(meSheetTitle(.editEmail), onDismiss: { sheet = .none }) { editEmailSheet }
        case .emailSent:
            MeSheetChrome(meSheetTitle(.emailSent), onDismiss: { sheet = .none }) { sentSheet }
        case .addPassword:
            MeSheetChrome(meSheetTitle(.addPassword), onDismiss: { sheet = .none }) { passwordSheet(changing: false) }
        case .changePassword:
            MeSheetChrome(meSheetTitle(.changePassword), onDismiss: { sheet = .none }) { passwordSheet(changing: true) }
        case .forgotPassword:
            EmptyView()
        case .delete:
            MeSheetChrome(meSheetTitle(.delete), onDismiss: { sheet = .none }) { deleteSheet }
        }
    }

    // MARK: - 08/09 编辑头像

    private var avatarSheet: some View {
        VStack(alignment: .leading, spacing: 0) {
            Spacer().frame(height: 12)
            // 原始 APP（08/09）：页签顺序「自定义 | 头像」；无选中下划线，页签下一条整宽浅灰分隔线。
            HStack(spacing: 0) {
                avatarTabButton(label: "自定义", selected: avatarCustom) {
                    avatarCustom = true
                }
                avatarTabButton(label: "头像", selected: !avatarCustom) {
                    avatarCustom = false
                }
            }
            .frame(height: 44)
            Rectangle().fill(MeV2Tone.divider).frame(height: 1).padding(.horizontal, 16)

            if !avatarCustom {
                Spacer().frame(height: 16)
                let items = avatarGridItems
                // 原始 APP（08）：滚动裁切容器可见 ≈4.5 行（网格区占 44.41%H）；圆形头像格 Ø67.8（17.38%W），
                // 左右边距 34.7（8.89%W，内容区已缩 20 → 再缩 14.7）、列节距 84.4（gap 16.6）、行节距 84.7（gap 16.9）。
                ScrollView(.vertical, showsIndicators: false) {
                    VStack(alignment: .leading, spacing: 16.9) {
                        ForEach(0..<(items.count + 3) / 4, id: \.self) { row in
                            HStack(spacing: 16.6) {
                                ForEach(0..<4, id: \.self) { column in
                                    let index = row * 4 + column
                                    if index < items.count {
                                        avatarCell(items[index])
                                    }
                                }
                            }
                        }
                    }
                    .padding(.horizontal, 14.7)
                }
                .frame(height: 374.8)
                Spacer().frame(height: 16)
                // 原始 APP（08）：色点 Ø39（10%W，figma 32）；节距 52.5（gap 13.5）；选中同尺寸加环。
                HStack(spacing: 13.5) {
                    ForEach(Array(avatarPalette.enumerated()), id: \.offset) { index, color in
                        avatarColorDot(index: index, color: color)
                    }
                    Spacer(minLength: 0)
                }
                Spacer().frame(height: 24)
                // 原始 APP（08）：保存/取消同为 91.67%W=358pt 宽；取消是描边胶囊（figma 稿纯文字）。
                MePrimaryButton("保存", width: 358) { sheet = .none }
                Spacer().frame(height: 12)
                MeGhostButton("取消", width: 358) { sheet = .none }
            } else {
                // 原始 APP（09）：两行居中大标题（L1 小 + L2 大字）、预览 170 r36、纵向节奏整体下移
                //（预览顶 sheet-rel 0.383、预览→自拍 0.1031 sheet、上传→关闭 0.0344 sheet）；按钮宽 358、间距 9。
                Spacer().frame(height: 104)
                VStack(spacing: 4) {
                    Text("生成一个").font(meFont("NotoSansSC-SemiBold", 17)).foregroundStyle(ShellTone.ink)
                    Text("自定义头像").font(meFont("NotoSansSC-SemiBold", 38)).foregroundStyle(ShellTone.ink)
                }
                .frame(maxWidth: .infinity)
                Spacer().frame(height: 26)
                ZooFaceImage(slug: avatarPick ?? account.avatarSlug)
                    .frame(width: 170, height: 170)
                    .clipShape(RoundedRectangle(cornerRadius: 36, style: .continuous))
                    .frame(maxWidth: .infinity)
                Spacer().frame(height: 84)
                // 原始 APP（09）：自拍/上传按钮宽 0.9167W=358pt、左右边距 16（figma 稿 350 / 20）。
                MePrimaryButton("自拍", width: 358, action: pending)
                Spacer().frame(height: 9)
                MeGhostButton("上传", width: 358, action: pending)
                Spacer().frame(height: 22)
                Button {
                    sheet = .none
                } label: {
                    Text("关闭")
                        .font(meFont("NotoSansSC-SemiBold", 16))
                        .foregroundStyle(ShellTone.ink)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 8)
                }
                .buttonStyle(.plain)
            }
        }
    }

    private var avatarGridItems: [String?] {
        MeHomeRules.avatarSlugs.map { Optional($0) } + [nil]
    }

    private var avatarPalette: [UInt32?] {
        [nil, 0xFFFF4D6A, 0xFFFF8AB5, 0xFFFF8A3D, 0xFFFFC93C, 0xFF3DDC84, 0xFF2ED1C9]
    }

    private func avatarTabButton(label: String, selected: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(label)
                .font(meFont(selected ? "NotoSansSC-SemiBold" : "NotoSansSC-Regular", 16))
                .foregroundStyle(selected ? ShellTone.ink : QlutchDarkTheme.muted(MeV2Tone.tabIdle))
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }

    private func avatarCell(_ slug: String?) -> some View {
        let selected = slug != nil && avatarPick == slug
        let shape = Circle()
        return ZStack(alignment: .bottomTrailing) {
            shape.fill(MeV2Tone.iconCircle)
            if let slug {
                ZooFaceImage(slug: slug)
                    .frame(width: 67.8, height: 67.8)
                    .clipShape(shape)
            }
            if selected {
                ZStack {
                    Circle().fill(ShellTone.ink)
                    MeIconMark(.checkBadge, tint: .white, w: 12)
                }
                .frame(width: 20, height: 20)
                .offset(x: -2, y: -2)
            }
        }
        .frame(width: 67.8, height: 67.8)
        .overlay(shape.stroke(selected ? ShellTone.ink : Color.clear, lineWidth: 2))
        .contentShape(Rectangle())
        .onTapGesture {
            if let slug { avatarPick = slug }
        }
    }

    private func avatarColorDot(index: Int, color: UInt32?) -> some View {
        let selected = avatarColor == index
        let outer = selected ? CGFloat(47) : 39
        return ZStack {
            Circle()
                .fill(color.map { Color(meHex: $0) } ?? Color.white)
                .frame(width: outer, height: outer)
                .overlay(
                    Circle().stroke(color == nil ? QlutchDarkTheme.border(MeV2Tone.fieldBorder) : Color.clear, lineWidth: 1.5)
                )
            if selected {
                Circle().fill(QlutchDarkTheme.surface(Color.white)).frame(width: 43, height: 43)
                Circle()
                    .fill(color.map { Color(meHex: $0) } ?? Color.white)
                    .frame(width: 39, height: 39)
            }
        }
        .frame(width: 47, height: 47)
        .contentShape(Rectangle())
        .onTapGesture { avatarColor = index }
    }

    // MARK: - 10/11 姓名/年龄等输入弹层

    private func fieldSheet(_ label: String, _ text: Binding<String>) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            // 原始 APP（10/11）：标题与输入框之间无小标签、纯留白 34pt（figma 稿多一行 label）。
            Spacer().frame(height: 34)
            MeField(text, label)
            Spacer().frame(height: 16)
            MePrimaryButton("保存") { sheet = .none }
        }
    }

    // MARK: - 12 国家

    private var countrySheet: some View {
        let list = MeHomeRules.filterCountries(countryQuery)
        return VStack(alignment: .leading, spacing: 0) {
            Spacer().frame(height: 12)
            MeSearchField($countryQuery, "搜索国家或代码", height: .Size52, submitState: true)
            Spacer().frame(height: 12)
            ForEach(Array(list.enumerated()), id: \.offset) { index, name in
                HStack(spacing: 0) {
                    Text(MeHomeRules.countryFlag(name))
                        .font(.system(size: 26))
                        .foregroundStyle(ShellTone.ink)
                    Spacer().frame(width: 16)
                    Text(name).font(meFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ShellTone.ink)
                    Spacer(minLength: 0)
                    MeRadio(selected: country == name)
                }
                .frame(height: 66)
                .contentShape(Rectangle())
                .onTapGesture {
                    country = name
                    sheet = .none
                }
                if index < list.count - 1 { MeCardDivider() }
            }
        }
    }

    // MARK: - 13 学校

    private var schoolSheet: some View {
        let list = MeHomeRules.filterSchools(schoolQuery)
        return VStack(alignment: .leading, spacing: 0) {
            Spacer().frame(height: 12)
            MeSearchField($schoolQuery, "搜索你的学校", height: .Size52, submitState: true)
            Spacer().frame(height: 12)
            ForEach(Array(list.enumerated()), id: \.offset) { index, school in
                HStack(spacing: 0) {
                    // 原始 APP（13）：校徽 46.3（figma 36）；文本左缘 79.2（figma 72）→ 校徽 46.3 + 间隙 12.9。
                    ZStack {
                        RoundedRectangle(cornerRadius: 13, style: .continuous).fill(MeV2Tone.schoolBadgeBg)
                        Text(school.mark)
                            .font(meFont("NotoSansSC-SemiBold", 18))
                            .foregroundStyle(ShellTone.brand)
                    }
                    .frame(width: 46.3, height: 46.3)
                    Spacer().frame(width: 12.9)
                    VStack(alignment: .leading, spacing: 0) {
                        Text(school.name).font(meFont("NotoSansSC-SemiBold", 15)).foregroundStyle(ShellTone.ink)
                        Text(school.address).font(meFont("NotoSansSC-Regular", 12)).foregroundStyle(ShellTone.muted)
                        Text(school.classmates).font(meFont("NotoSansSC-SemiBold", 13)).foregroundStyle(MeV2Tone.classmates)
                    }
                    Spacer(minLength: 0)
                }
                .frame(height: 85)
                .contentShape(Rectangle())
                .onTapGesture {
                    schoolName = school.name
                    sheet = .none
                }
                if index < list.count - 1 { MeCardDivider() }
            }
        }
    }

    // MARK: - 14 年级

    private var gradeSheet: some View {
        VStack(alignment: .leading, spacing: 0) {
            Spacer().frame(height: 16)
            VStack(spacing: 10) {
                ForEach(MeHomeRules.grades.prefix(6), id: \.self) { item in
                    let selected = grade == item
                    Button {
                        grade = item
                    } label: {
                        Text(item)
                            .font(meFont("NotoSansSC-SemiBold", 15))
                            .foregroundStyle(selected ? (QlutchDarkTheme.active ? QlutchDarkTheme.ink : Color.white) : ShellTone.ink)
                            .frame(maxWidth: .infinity)
                            .frame(height: 48)
                            .background(selected ? (QlutchDarkTheme.active ? QlutchDarkTheme.page : MeV2Tone.navy) : QlutchDarkTheme.surface(Color.white))
                            .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
                            .overlay(
                                RoundedRectangle(cornerRadius: 24, style: .continuous)
                                    .stroke(selected ? (QlutchDarkTheme.active ? QlutchDarkTheme.primaryStroke : Color.clear) : QlutchDarkTheme.border(MeV2Tone.fieldBorder), lineWidth: selected && QlutchDarkTheme.active ? 2 : 1.5)
                            )
                    }
                    .buttonStyle(.plain)
                }
            }
            Spacer().frame(height: 20)
            Button {
                grade = "其他"
            } label: {
                Text("其他")
                    .font(meFont("NotoSansSC-SemiBold", 16))
                    .foregroundStyle(ShellTone.ink)
                    .frame(maxWidth: .infinity)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
        }
    }

    // MARK: - 16 语言

    private var languageSheet: some View {
        let list = MeHomeRules.filterLanguages(languageQuery)
        return VStack(alignment: .leading, spacing: 0) {
            Spacer().frame(height: 12)
            MeSearchField($languageQuery, "搜索", height: .Size52, submitState: true)
            Spacer().frame(height: 12)
            ForEach(Array(list.enumerated()), id: \.offset) { index, row in
                let selected = row.code != nil && row.code == locale
                HStack(spacing: 0) {
                    Text(MeHomeRules.languageFlag(row.title))
                        .font(.system(size: 26))
                        .foregroundStyle(ShellTone.ink)
                    Spacer().frame(width: 14)
                    VStack(alignment: .leading, spacing: 0) {
                        Text(row.title).font(meFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ShellTone.ink)
                        if !row.subtitle.isEmpty {
                            Text(row.subtitle).font(meFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
                        }
                    }
                    Spacer(minLength: 0)
                    MeRadio(selected: selected)
                }
                .frame(height: 67)
                .contentShape(Rectangle())
                .onTapGesture {
                    if MeHomeRules.localeCanApply(row.code), let code = row.code {
                        localeTouched = true
                        locale = code
                    }
                }
                if index < list.count - 1 { MeCardDivider() }
            }
        }
    }

    // MARK: - 17 字号

    private var typeSheet: some View {
        VStack(alignment: .leading, spacing: 0) {
            Spacer().frame(height: 6)
            // 原始 APP（17）：行距 70.3→76.3 递增（figma 稿等距 56）。
            let typeRowHeights: [CGFloat] = [70.3, 72.1, 74.2, 76.3]
            ForEach(Array(MeHomeRules.typeSizes.enumerated()), id: \.offset) { index, size in
                HStack(spacing: 0) {
                    // 原始 APP（17）：选项标签是预览式字号阶梯（逐行放大，figma 稿统一 16）。
                    let typeFontSp: [CGFloat] = [15, 17, 20, 24]
                    Text(MeHomeRules.typeLabel(size))
                        .font(meFont("NotoSansSC-Regular", typeFontSp[min(index, 3)]))
                        .foregroundStyle(ShellTone.ink)
                    Spacer(minLength: 0)
                    MeRadio(selected: typeSize == size)
                }
                .frame(height: typeRowHeights[min(index, typeRowHeights.count - 1)])
                .contentShape(Rectangle())
                .onTapGesture {
                    MeV2TextScale.factor = MeHomeRules.typeScale(size)
                    typeSize = size
                }
                if index < MeHomeRules.typeSizes.count - 1 { MeCardDivider() }
            }
        }
    }

    // MARK: - 23 手机号

    private var phoneSheet: some View {
        let region = account.regionCode.isEmpty ? "+86" : account.regionCode
        return VStack(alignment: .leading, spacing: 0) {
            Spacer().frame(height: 4)
            Text("请输入新的手机号。我们会发一条验证码到你的手机，用来确认这是你的号码。")
                .font(meFont("NotoSansSC-Regular", 15))
                .foregroundStyle(ShellTone.muted)
            Spacer().frame(height: 10)
            HStack(spacing: 8) {
                HStack(spacing: 4) {
                    Text("🇨🇳").font(.system(size: 16))
                    Text(region).font(meFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ShellTone.ink)
                    MeIconMark(.chevron, tint: ShellTone.ink, w: 16, h: 16).rotationEffect(.degrees(90))
                }
                .frame(width: 94, height: 48)
                .background(MeV2Tone.fieldBg)
                .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                MeField($phoneDraft, "")
            }
            Spacer().frame(height: 12)
            MePrimaryButton("发送验证码", enabled: !phoneDraft.isEmpty, action: pending)
            Spacer().frame(height: 8)
            VStack(spacing: 2) {
                Button(action: pending) {
                    Text("移除手机号")
                        .font(meFont("NotoSansSC-SemiBold", 16))
                        .foregroundStyle(ShellTone.muted)
                }
                .buttonStyle(.plain)
                Text("请先添加密码、Google 或 Apple 登录，再移除手机号。")
                    .font(meFont("NotoSansSC-Regular", 13))
                    .foregroundStyle(ShellTone.muted)
                    .multilineTextAlignment(.center)
            }
            .frame(maxWidth: .infinity)
        }
    }

    // MARK: - 24/25/26 邮箱三弹层

    private var addEmailSheet: some View {
        VStack(alignment: .leading, spacing: 0) {
            Spacer().frame(height: 12)
            Text("邮箱地址")
                .font(meFont("NotoSansSC-SemiBold", 13))
                .foregroundStyle(ShellTone.muted)
            Spacer().frame(height: 8)
            MeField($emailDraft, "请输入邮箱")
            Spacer().frame(height: 16)
            MePrimaryButton("发送确认链接") { sheet = .emailSent }
        }
    }

    private var editEmailSheet: some View {
        VStack(alignment: .leading, spacing: 0) {
            Spacer().frame(height: 6)
            Text("当前邮箱地址")
                .font(meFont("NotoSansSC-SemiBold", 13))
                .foregroundStyle(ShellTone.muted)
            Spacer().frame(height: 4)
            MeField(.constant("已绑定邮箱"), "", readOnly: true)
            Spacer().frame(height: 6)
            Text("新邮箱地址")
                .font(meFont("NotoSansSC-SemiBold", 13))
                .foregroundStyle(ShellTone.muted)
            Spacer().frame(height: 4)
            MeField($emailDraft, "请输入新邮箱")
            Spacer().frame(height: 12)
            MePrimaryButton("发送确认链接", action: pending)
        }
    }

    private var sentSheet: some View {
        VStack(alignment: .leading, spacing: 0) {
            Spacer().frame(height: 12)
            Text("我们已向 linxiaoxia@example.com 发送邮件。请打开那封邮件完成确认。在你确认之前，这个地址不会添加到账号。")
                .font(meFont("NotoSansSC-Regular", 15))
                .foregroundStyle(ShellTone.ink)
        }
    }

    // MARK: - 27/28 密码两弹层

    private func passwordSheet(changing: Bool) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            Spacer().frame(height: 6)
            if changing {
                Text("请输入当前密码，并设置新密码。")
                    .font(meFont("NotoSansSC-Regular", 15))
                    .foregroundStyle(ShellTone.muted)
                Spacer().frame(height: 12)
                Text("当前密码")
                    .font(meFont("NotoSansSC-SemiBold", 13))
                    .foregroundStyle(ShellTone.muted)
                Spacer().frame(height: 8)
                MeField($pwCurrent, "请输入当前密码")
                Spacer().frame(height: 12)
                Button {
                    forgotBanner = true
                    sheet = .none
                } label: {
                    Text("我忘记了密码")
                        .font(meFont("NotoSansSC-SemiBold", 16))
                        .foregroundStyle(ShellTone.ink)
                }
                .buttonStyle(.plain)
                Spacer().frame(height: 12)
                Text("新密码")
                    .font(meFont("NotoSansSC-SemiBold", 13))
                    .foregroundStyle(ShellTone.muted)
                Spacer().frame(height: 8)
                MeField($pwFirst, "请输入新密码")
                Spacer().frame(height: 16)
                MePrimaryButton("更新", action: pending)
            } else {
                Text("设置密码后，也可以用邮箱登录。")
                    .font(meFont("NotoSansSC-Regular", 15))
                    .foregroundStyle(ShellTone.muted)
                Spacer().frame(height: 12)
                Text("密码")
                    .font(meFont("NotoSansSC-SemiBold", 13))
                    .foregroundStyle(ShellTone.muted)
                Spacer().frame(height: 8)
                MeField($pwFirst, "请输入密码")
                Spacer().frame(height: 12)
                Text("确认密码")
                    .font(meFont("NotoSansSC-SemiBold", 13))
                    .foregroundStyle(ShellTone.muted)
                Spacer().frame(height: 8)
                MeField($pwSecond, "请再输入一次")
                Spacer().frame(height: 16)
                MePrimaryButton("添加密码", action: pending)
            }
        }
    }

    // MARK: - 30 删除账号

    private var deleteSheet: some View {
        VStack(spacing: 0) {
            Spacer().frame(height: 16)
            PublicRasterImage(asset: .trashCan).frame(width: 120, height: 120)
            Spacer().frame(height: 16)
            Text("确定要删除账号吗？这将移除全部知识卡和全部知识包。")
                .font(meFont("NotoSansSC-Regular", 15))
                .foregroundStyle(ShellTone.muted)
                .multilineTextAlignment(.center)
                .padding(.horizontal, 14)
            // 原始 APP（30）：警告块→提示行 39.3pt（figma 稿 21）；输入框高 65pt（figma 48）。
            Spacer().frame(height: 32)
            Text("请输入「删除我的账号」以确认")
                .font(meFont("NotoSansSC-Regular", 15))
                .foregroundStyle(ShellTone.muted)
                .multilineTextAlignment(.center)
            Spacer().frame(height: 8)
            MeField($deleteText, "删除我的账号", height: 65)
            Spacer().frame(height: 16)
            MePrimaryButton("删除账号", enabled: MeHomeRules.deleteCanSubmit(deleteText)) {}
        }
        .frame(maxWidth: .infinity)
    }
}

// MARK: - 头部 / 页签（标准版：28 名 / 80 头像+红点 / 44 按钮 / 均分页签+下划线）

private struct MeHeader: View {
    let account: ShellAccount
    let schoolLine: String
    let onEdit: () -> Void
    let onPending: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            // 顶部昵称行已挪到固定顶栏 rootTopBar（见 MeHomePage）：这里只保留头像行与按钮行。
            HStack(alignment: .center, spacing: 0) {
                ZStack(alignment: .topLeading) {
                    Button(action: onEdit) {
                        ZooFaceImage(slug: account.avatarSlug)
                            .frame(width: 96.6, height: 96.6)
                            .clipShape(Circle())
                    }
                    .buttonStyle(.plain)
                    Circle()
                        .fill(MeV2Tone.dot)
                        .frame(width: 10, height: 10)
                        .overlay(Circle().stroke(ShellTone.page, lineWidth: 2))
                        .offset(x: 82.6, y: 4.6)
                        .allowsHitTesting(false)
                }
                .frame(width: 96.6, height: 96.6)

                VStack(alignment: .leading, spacing: 6) {
                    // 标准版：两行文案相对头像垂直居中（原始 APP 头像 96.6、顶缘 61.5 内容坐标）。
                    let school = schoolLine
                    let follow = MeHomeRules.headerFollowLine()
                    if !school.isEmpty {
                        Text(school).font(meFont("NotoSansSC-Regular", 14)).foregroundStyle(ShellTone.ink)
                    }
                    if !follow.isEmpty {
                        Text(follow).font(meFont("NotoSansSC-SemiBold", 15)).foregroundStyle(ShellTone.ink)
                    }
                }
                .padding(.leading, 16.8)
                Spacer(minLength: 0)
            }
            .padding(.leading, 16)
            .padding(.top, 13.5)

            HStack(spacing: 8.4) {
                MeFindFriendsButton { ShareFlowCenter.shared.openFind() }
                CircleIconButton(showEdge: DarkModeCenter.shared.active, action: onEdit) { ChatHeaderAlignedCircleMark(kind: .Edit) }.accessibilityLabel("编辑")
                CircleIconButton(showEdge: DarkModeCenter.shared.active, action: onPending) { ChatHeaderAlignedCircleMark(kind: .Share) }.accessibilityLabel("分享")
            }
            .padding(.leading, 16)
            .padding(.top, 16)
        }
    }
}

private struct MeTabs: View {
    let tab: MeTab
    let onTab: (MeTab) -> Void

    var body: some View {
        // 原始 APP：四项从左侧起按固定间距 26pt 排（左聚拢），当前项仅加粗、无下划线。
        HStack(spacing: 26) {
            ForEach(Array(MeTab.allCases.enumerated()), id: \.offset) { index, item in
                Button {
                    onTab(item)
                } label: {
                    Text(MeHomeRules.tabs[index])
                        .font(meFont(tab == item ? "NotoSansSC-SemiBold" : "NotoSansSC-Regular", 16))
                        .foregroundStyle(tab == item ? ShellTone.ink : QlutchDarkTheme.muted(MeV2Tone.tabIdle))
                        .frame(maxHeight: .infinity)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }
            Spacer(minLength: 0)
        }
        .frame(height: 43)
        .overlay(alignment: .bottom) {
            Rectangle().fill(ShellTone.line).frame(height: 1)
        }
        .padding(.horizontal, 16)
        .padding(.top, 18)
    }
}

// MARK: - 动态 tab 卡片（01 稿）

private struct MePerson {
    let name: String
    let grade: String
}

private struct MeMiniPack {
    let title: String
    let meta: String
    let author: String
    let bar: Color
}

private struct MeHotPack {
    let title: String
    let meta: String
    let author: String?
    let bar: Color
}

private let schoolHotPacks: [MeHotPack] = [
    MeHotPack(title: "力学基础", meta: "71 张知识卡", author: nil, bar: Color(meHex: 0x00BFA6)),
    MeHotPack(title: "细胞与代谢", meta: "105 张知识卡", author: "阿哲", bar: Color(meHex: 0x6C5CE7)),
    MeHotPack(title: "英语词汇", meta: "48 张知识卡", author: nil, bar: Color(meHex: 0xFFFFC93C)),
    MeHotPack(title: "阅读第一节", meta: "12 张知识卡", author: "小周", bar: Color(meHex: 0xFFFF6B4A)),
    // 05 学校-有数据-完整滚动（specs/31 尾部）：再 6 张，共 10 张。
    MeHotPack(title: "代数入门", meta: "36 张知识卡", author: nil, bar: Color(meHex: 0x3B6BFF)),
    MeHotPack(title: "世界地理", meta: "22 张知识卡", author: "陈默", bar: Color(meHex: 0x00BFA6)),
    MeHotPack(title: "化学基础", meta: "64 张知识卡", author: nil, bar: Color(meHex: 0x6C5CE7)),
    MeHotPack(title: "中国历史", meta: "18 张知识卡", author: "林小夏", bar: Color(meHex: 0xFFFFC93C)),
    MeHotPack(title: "阅读进阶", meta: "27 张知识卡", author: nil, bar: Color(meHex: 0xFFFF6B4A)),
    MeHotPack(title: "生物实验", meta: "19 张知识卡", author: "苏秋", bar: Color(meHex: 0x3B6BFF)),
]

/// 数据 tab 收藏/徽章小卡 112×146 r18：72 图 + 14 bold 标题 + 12 灰副标（02 数据-完整滚动）。
private struct MeDataCell: View {
    let asset: PublicRaster
    let title: String
    let sub: String
    var width: CGFloat = 112
    var height: CGFloat = 146
    var icon: CGFloat = 72

    var body: some View {
        VStack(spacing: 0) {
            Spacer().frame(height: 14)
            PublicRasterImage(asset: asset).frame(width: icon, height: icon)
            Spacer().frame(height: 8)
            Text(title).font(meFont("NotoSansSC-SemiBold", 14)).foregroundStyle(ShellTone.ink).lineLimit(1)
            Spacer().frame(height: 2)
            Text(sub).font(meFont("NotoSansSC-Regular", 12)).foregroundStyle(ShellTone.muted).lineLimit(1)
        }
        .frame(width: width, height: height)
        .meCard(radius: 18)
    }
}

private func meFavRaster(_ name: String) -> PublicRaster {
    switch name {
    case "龙": return .favDragon
    case "海豚": return .favDolphin
    case "小鸡": return .favChick
    default: return .star
    }
}

private func meBadgeRaster(_ name: String) -> PublicRaster {
    switch name {
    case "最长连续学习": return .badgeFlame
    case "知识卡": return .badgeCap
    case "皇冠": return .badgeCrown
    default: return .star
    }
}

private enum MeDynamicArt {
    static let coin = "39c2e44eaa789c72289aea0e185702ddc750a606"
    static let friendFace = "742500dca9c0576cf9cc83fb6cdced388988a72e"
    static let gamepad = "bf95226a365a1b8d5e995f5a7b2bbff831ed46c1"
}

private struct MeFindFriendsButton: View {
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 6) {
                MeAddFriendGlyph()
                Text("查找好友")
                    .font(meFont("NotoSansSC-SemiBold", 15))
                    .foregroundStyle(QlutchDarkTheme.active ? QlutchDarkTheme.ink : .white)
            }
            .padding(.leading, 14)
            .padding(.trailing, 16)
            .frame(width: 114, height: 44)
            .background(QlutchDarkTheme.active ? QlutchDarkTheme.page : ShellTone.button)
            .clipShape(RoundedRectangle(cornerRadius: 22, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 22, style: .continuous).stroke(QlutchDarkTheme.active ? QlutchDarkTheme.primaryStroke : Color.clear, lineWidth: QlutchDarkTheme.active ? 2 : 0))
        }
        .buttonStyle(.plain)
    }
}

private struct MeInviteCard: View {
    let onInvite: () -> Void

    var body: some View {
        ZStack {
            LinearGradient(
                stops: [
                    .init(color: MeV2Tone.bannerStart, location: 0),
                    .init(color: MeV2Tone.bannerMid, location: 0.45),
                    .init(color: MeV2Tone.bannerEnd, location: 1),
                ],
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )
            ShellAsset(name: MeDynamicArt.coin)
                .frame(width: 56, height: 56)
                .rotationEffect(.degrees(-16))
                .opacity(0.95)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
                .offset(x: -12, y: 16)
            ShellAsset(name: MeDynamicArt.coin)
                .frame(width: 44, height: 44)
                .rotationEffect(.degrees(-8))
                .opacity(0.85)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topTrailing)
                .offset(x: -70, y: 8)
            ShellAsset(name: MeDynamicArt.coin)
                .frame(width: 72, height: 72)
                .rotationEffect(.degrees(18))
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topTrailing)
                .offset(x: 8, y: -10)

            VStack(spacing: 0) {
                VStack(spacing: 0) {
                    Text("邀请好友")
                        .font(meFont("NotoSansSC-Regular", 14))
                        .foregroundStyle(Color.white.opacity(0.95))
                        .frame(maxWidth: .infinity, alignment: .center)
                    Spacer().frame(height: 4)
                    Text("1,000")
                        .font(meFont("NotoSansSC-SemiBold", 36))
                        .italic()
                        .tracking(-1.08)
                        .foregroundStyle(.white)
                        .frame(maxWidth: .infinity, alignment: .center)
                    Spacer().frame(height: 6)
                    Text("每次邀请一位好友，即可获得 1,000 枚免费金币")
                        .font(meFont("NotoSansSC-Regular", 13))
                        .foregroundStyle(Color.white.opacity(0.95))
                        .frame(maxWidth: .infinity, alignment: .center)
                }
                .padding(.top, 16)
                .frame(maxHeight: .infinity, alignment: .top)
                .clipped()

                Button(action: onInvite) {
                    Text("邀请好友")
                        .font(meFont("NotoSansSC-SemiBold", 15))
                        .foregroundStyle(ShellTone.ink)
                        .frame(maxWidth: .infinity)
                        .frame(height: 44)
                        .background(QlutchDarkTheme.surface(Color.white))
                        .clipShape(RoundedRectangle(cornerRadius: 22, style: .continuous))
                }
                .buttonStyle(.plain)
            }
            .padding(.horizontal, 18)
            .padding(.bottom, 14)
        }
        .frame(height: 175)
        .frame(maxWidth: .infinity)
        .clipShape(RoundedRectangle(cornerRadius: 22, style: .continuous))
    }
}

private struct MeFriendCard: View {
    let onPlay: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack(spacing: 8) {
                ShellAsset(name: MeDynamicArt.friendFace, crop: true)
                    .frame(width: 36, height: 36)
                    .clipShape(Circle())
                Text("阿哲")
                    .font(meFont("NotoSansSC-SemiBold", 15))
                    .foregroundStyle(ShellTone.ink)
                    .lineLimit(1)
                Spacer(minLength: 0)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 14)
            .frame(height: 64)
            .overlay(alignment: .bottom) {
                Rectangle().fill(ShellTone.line).frame(height: 1)
            }
            Spacer(minLength: 0)
            Button(action: onPlay) {
                HStack(spacing: 6) {
                    // 开打左侧图标：摇杆（PublicRaster.joystick），替换原手柄插画。
                    PublicRasterImage(asset: .joystick).frame(width: 18, height: 18)
                    Text("开打").font(meFont("NotoSansSC-SemiBold", 14)).foregroundStyle(ShellTone.ink)
                }
                .frame(maxWidth: .infinity)
                .frame(height: 36)
                .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).stroke(ShellTone.line, lineWidth: 1.5))
            }
            .buttonStyle(.plain)
        }
        .padding(.horizontal, 12)
        .padding(.top, 14)
        .padding(.bottom, 13)
        .frame(width: 168, height: 139, alignment: .top)
        .background(QlutchDarkTheme.surface(Color.white))
        .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
        .overlay(RoundedRectangle(cornerRadius: 18, style: .continuous).stroke(Color(meHex: 0x0F172A).opacity(0.03), lineWidth: 1))
    }
}

private struct MeRankCard: View {
    let onPending: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            Button(action: onPending) {
                HStack(spacing: 0) {
                    PublicRasterImage(asset: .heart3D).frame(width: 40, height: 40)
                    Spacer().frame(width: 14)
                    VStack(alignment: .leading, spacing: 0) {
                        Text("我的好友").font(meFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ShellTone.ink)
                        Text("第 1 名").font(meFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    MeIconMark(.rowArrow, tint: ShellTone.ink, w: 8.36, h: 15.17)
                }
                .padding(.leading, 19)
                .padding(.trailing, 18)
                .frame(height: 90)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            Rectangle().fill(ShellTone.line).frame(height: 1).padding(.horizontal, 16)
            Button(action: onPending) {
                HStack(spacing: 0) {
                    ZStack {
                        RoundedRectangle(cornerRadius: 18, style: .continuous).fill(MeV2Tone.badgeLavender)
                        Text("星").font(meFont("NotoSansSC-Medium", 16)).foregroundStyle(MeV2Tone.starPurple)
                    }
                    .frame(width: 36, height: 36)
                    Spacer().frame(width: 21)
                    VStack(alignment: .leading, spacing: 0) {
                        Text("星河中学").font(meFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ShellTone.ink)
                        Text("看看你排第几").font(meFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    MeIconMark(.rowArrow, tint: ShellTone.ink, w: 8.36, h: 15.17)
                }
                .padding(.leading, 19)
                .padding(.trailing, 18)
                .frame(height: 90)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
        }
        .frame(height: 181)
        .meFeedCard(radius: 18)
    }
}

private struct MePersonCard: View {
    let person: MePerson
    let onDismiss: () -> Void
    @State private var followed = false

    var body: some View {
        ZStack {
            HStack(spacing: 8) {
                ShellAsset(name: LiveHomeRules.portrait(person.name), crop: true)
                    .frame(width: 36, height: 36)
                    .clipShape(Circle())
                VStack(alignment: .leading, spacing: 0) {
                    Text(person.name).font(meFont("NotoSansSC-Medium", 13)).foregroundStyle(ShellTone.ink)
                    Text(person.grade).font(meFont("NotoSansSC-Regular", 12)).foregroundStyle(ShellTone.muted)
                }
                Spacer(minLength: 0)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            .padding(.leading, 16)
            .padding(.top, 14)

            Button(action: onDismiss) {
                MeIconMark(.closeSmall, tint: ShellTone.muted, w: 11.45)
                    .frame(width: 24, height: 24)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topTrailing)
            .padding(.trailing, 12)
            .padding(.top, 12)
            .accessibilityLabel("关闭推荐")

            Button {
                followed.toggle()
            } label: {
                Text(followed ? "已关注" : "关注")
                    .font(meFont("NotoSansSC-Medium", 13))
                    .foregroundStyle(followed ? ShellTone.muted : ShellTone.ink)
                    .frame(width: 160, height: 40)
                    .background(QlutchDarkTheme.surface(Color.white))
                    .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
                    .overlay(RoundedRectangle(cornerRadius: 20, style: .continuous).stroke(QlutchDarkTheme.border(MeV2Tone.pillLine), lineWidth: 1.5))
            }
            .buttonStyle(.plain)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomLeading)
            .padding(.leading, 16)
            .padding(.bottom, 14)
        }
        .frame(width: 193, height: 116)
        .meFeedCard(radius: 18)
    }
}

private struct MeMiniPackCard: View {
    let pack: MeMiniPack
    let onOpen: () -> Void

    var body: some View {
        Button(action: onOpen) {
            HStack(spacing: 0) {
                Rectangle().fill(pack.bar).frame(width: 16)
                VStack(alignment: .leading, spacing: 0) {
                    Text(pack.title)
                        .font(meFont("NotoSansSC-Medium", 16))
                        .foregroundStyle(ShellTone.ink)
                        .lineLimit(2)
                    Text(pack.meta).font(meFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
                    Spacer(minLength: 0)
                    HStack(spacing: 6) {
                        ShellAsset(name: LiveHomeRules.portrait(pack.author), crop: true)
                            .frame(width: 18, height: 18)
                            .clipShape(Circle())
                        Text(pack.author).font(meFont("NotoSansSC-Regular", 11)).foregroundStyle(ShellTone.ink)
                    }
                }
                .padding(.leading, 14)
                .padding(.top, 16)
                .padding(.bottom, 16)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
                Spacer().frame(width: 16)
            }
            .frame(width: 290, height: 95)
            .meFeedCard(radius: 18)
        }
        .buttonStyle(.plain)
    }
}

private struct MeGroupRow: View {
    let onOpen: () -> Void

    var body: some View {
        Button(action: onOpen) {
            HStack(spacing: 12) {
                PublicRasterImage(asset: .studyGroup)
                    .frame(width: 36, height: 36)
                    .clipShape(Circle())
                VStack(alignment: .leading, spacing: 0) {
                    Text("周末温习组").font(meFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ShellTone.ink)
                    Text("还没有消息").font(meFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
                }
                Spacer(minLength: 0)
                MeIconMark(.rowArrow, tint: ShellTone.ink, w: 8.36, h: 15.17)
            }
            .padding(.horizontal, 16)
            .frame(height: 91)
            .frame(maxWidth: .infinity)
            .meFeedCard(radius: 18)
        }
        .buttonStyle(.plain)
    }
}

private struct MeActivityTab: View {
    let liked: [Bool]
    let picked: [PublicRaster?]
    let onLike: (Int) -> Void
    let onAddReaction: (Int) -> Void
    let onPending: () -> Void
    @State private var removed: [Bool] = [false, false]

    private let people: [MePerson] = [
        MePerson(name: "陈默", grade: "四年级"),
        MePerson(name: "苏秋", grade: "十年级"),
    ]
    private let miniPacks: [MeMiniPack] = [
        MeMiniPack(title: "力学基础", meta: "24 个知识点", author: "林小夏", bar: Color(meHex: 0xF6E2F4)),
        MeMiniPack(title: "细胞与代谢", meta: "18 个知识点", author: "阿哲", bar: Color(meHex: 0xC3EC8E)),
    ]

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            // 原始 APP（01 动态）：邀请横幅紧跟头部为第 1 段（figma 稿挪到了第 6 段、学习组之后）。
            MeInviteCard { ShareFlowCenter.shared.openInvite() }
            Spacer().frame(height: 18)
            SectionHeader(title: "好友（1）", trailing: .ViewAll, onAction: onPending)
            Spacer().frame(height: 8.67)
            MeFriendCard(onPlay: onPending)
            Spacer().frame(height: 18)

            SectionHeader(title: "排行榜", trailing: .None)
                .contentShape(Rectangle())
                .onTapGesture { onPending() }
            Spacer().frame(height: 8.67)
            MeRankCard(onPending: onPending)
            Spacer().frame(height: 18)

            SectionHeader(title: "可能认识的人", trailing: .ViewAll, onAction: onPending)
            Spacer().frame(height: 8.67)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(Array(people.enumerated()), id: \.offset) { index, person in
                        if !removed[index] {
                            MePersonCard(person: person) {
                                removed[index] = true
                            }
                        }
                    }
                }
            }
            Spacer().frame(height: 18)

            SectionHeader(title: "学校里的知识包", trailing: .ViewAll, onAction: onPending)
            Spacer().frame(height: 8.67)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(Array(miniPacks.enumerated()), id: \.offset) { _, pack in
                        MeMiniPackCard(pack: pack, onOpen: onPending)
                    }
                }
            }
            Spacer().frame(height: 18)

            SectionHeader(title: "你的学习组", trailing: .Plus, onAction: onPending)
            Spacer().frame(height: 8.67)
            MeGroupRow(onOpen: onPending)
            Spacer().frame(height: 18)

            SectionHeader(title: "动态记录", trailing: .None)
            Spacer().frame(height: 16)
            // 动态记录：与 Live 首页共用公共组件 MomentCard（figma 动态卡），不再维护私有卡片。
            VStack(spacing: 16) {
                ForEach(Array(MeHomeRules.moments.enumerated()), id: \.offset) { index, moment in
                    MomentCard(
                        name: moment.name,
                        time: moment.whenLabel,
                        text: moment.title,
                        kind: moment.mark.isEmpty ? .Streak : .Upgrade,
                        level: moment.mark,
                        liked: liked[index],
                        likeCount: LiveHomeRules.localLikeCount(liked[index]),
                        reactions: picked[index].map { [MomentReaction(asset: $0, count: "1")] } ?? [],
                        onLike: { onLike(index) },
                        onAddReaction: { onAddReaction(index) },
                        avatar: { ShellAsset(name: LiveHomeRules.portrait(moment.name), crop: true) }
                    )
                }
            }
        }
        .padding(.horizontal, 16)
        .padding(.top, 30)
    }

}

// MARK: - 设置域子件

private struct MePlanCard: View {
    let onPending: () -> Void

    var body: some View {
        ZStack(alignment: .topTrailing) {
            LinearGradient(
                colors: [MeV2Tone.planStart, MeV2Tone.planEnd],
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )
            PublicRasterImage(asset: .gamepad)
                .frame(width: 92, height: 92)
                .padding(.top, 8)
                .padding(.trailing, 16)

            VStack(alignment: .leading, spacing: 0) {
                Text("当前方案")
                    .font(meFont("NotoSansSC-SemiBold", 13))
                    .foregroundStyle(MeV2Tone.navy)
                Spacer().frame(height: 4)
                Text("基础版")
                    .font(meFont("NotoSansSC-SemiBold", 42))
                    .tracking(-1.26)
                    .foregroundStyle(MeV2Tone.navy)
                Spacer(minLength: 0)
                VStack(alignment: .leading, spacing: 6) {
                    MePlanLine(text: "知识卡、知识包和测验不限量")
                    MePlanLine(text: "测验中失去 15 颗专注心，会进入 10 分钟冷却")
                    MePlanLine(text: "每日 AI 建议和加题次数有限")
                }
                // 原始 APP：第三条要点与 CTA 之间有虚线分隔（figma 稿缺）。
                Spacer().frame(height: 9)
                Rectangle()
                    .stroke(style: StrokeStyle(lineWidth: 1, dash: [4, 3]))
                    .foregroundStyle(MeV2Tone.navy.opacity(0.28))
                    .frame(height: 1)
                Spacer().frame(height: 9)
                Button(action: onPending) {
                    HStack(spacing: 8) {
                        PublicRasterImage(asset: .rocket).frame(width: 22, height: 22)
                        Text("试用无限版")
                            .font(meFont("NotoSansSC-SemiBold", 16))
                            .foregroundStyle(QlutchDarkTheme.active ? QlutchDarkTheme.ink : .white)
                    }
                    .frame(maxWidth: .infinity)
                    .frame(height: 48)
                    .background(QlutchDarkTheme.active ? QlutchDarkTheme.page : MeV2Tone.navy)
                    .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
                    .overlay(RoundedRectangle(cornerRadius: 24, style: .continuous).stroke(QlutchDarkTheme.active ? QlutchDarkTheme.primaryStroke : Color.clear, lineWidth: QlutchDarkTheme.active ? 2 : 0))
                }
                .buttonStyle(.plain)
            }
            .padding(16)
        }
        .frame(height: 248)
        .frame(maxWidth: .infinity)
        .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
        .padding(.horizontal, 16)
    }
}

private struct MePlanLine: View {
    let text: String

    var body: some View {
        HStack(spacing: 8) {
            MeCheckBadge()
            Text(text)
                .font(meFont("NotoSansSC-Regular", 14))
                .foregroundStyle(MeV2Tone.navy)
                .lineLimit(1)
                .minimumScaleFactor(0.85)
        }
    }
}

private struct MeFooterLink: View {
    let label: String
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            Text(label)
                .font(meFont("NotoSansSC-SemiBold", 16))
                .foregroundStyle(ShellTone.ink)
                .padding(.vertical, 4)
        }
        .buttonStyle(.plain)
    }
}

private struct MeProfileRow: View {
    let icon: MeIcon?
    let flag: String
    let title: String
    let value: String
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            HStack(spacing: 0) {
                if let icon {
                    ZStack {
                        RoundedRectangle(cornerRadius: 18, style: .continuous).fill(MeV2Tone.iconCircle)
                        MeIconMark(icon, tint: ShellTone.ink, w: 18)
                    }
                    .frame(width: 36, height: 36)
                    Spacer().frame(width: 12)
                } else if !flag.isEmpty {
                    Text(flag).font(.system(size: 22))
                    Spacer().frame(width: 10)
                }
                // 原始 APP（07 编辑资料）：每行「小标签上 + 大值下」两行堆叠，行高 84.8pt（figma 稿 65 单行）。
                VStack(alignment: .leading, spacing: 2) {
                    Text(title).font(meFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
                    Text(value).font(meFont("NotoSansSC-Medium", 18)).foregroundStyle(ShellTone.ink)
                }
                Spacer(minLength: 0)
                Spacer().frame(width: 10)
                MeIconMark(.chevron, tint: ShellTone.ink, w: 16, h: 16)
            }
            .padding(.horizontal, 16)
            .frame(height: 84.8)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

private struct MeCardDivider: View {
    var body: some View {
        // 原始 APP：键值行分隔线通栏（figma 稿两侧内缩 16pt）。
        Rectangle()
            .fill(MeV2Tone.divider)
            .frame(height: 1)
    }
}

private struct MeSecurityCard: View {
    let icon: MeIcon
    let title: String
    let subtitle: String
    let showArrow: Bool
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            HStack(spacing: 0) {
                ZStack {
                    RoundedRectangle(cornerRadius: 18, style: .continuous).fill(MeV2Tone.iconCircle)
                    MeIconMark(icon, tint: ShellTone.ink, w: 18)
                }
                .frame(width: 36, height: 36)
                Spacer().frame(width: 12)
                VStack(alignment: .leading, spacing: 0) {
                    Text(title).font(meFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ShellTone.ink)
                    Text(subtitle).font(meFont("NotoSansSC-Regular", 12)).foregroundStyle(ShellTone.muted)
                }
                Spacer(minLength: 0)
                if showArrow {
                    MeIconMark(.chevron, tint: ShellTone.ink, w: 16, h: 16)
                }
            }
            .padding(.horizontal, 16)
            // 原始 APP：登录与安全页卡片高 0.1000H=84.4pt（figma 稿 69pt）。
            .frame(height: 84.4)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .meCard(radius: 20)
        .padding(.horizontal, 16)
    }
}

private struct MeSocialRow: View {
    let google: Bool
    let onBind: () -> Void

    var body: some View {
        HStack(spacing: 15.6) {
            // 原始 APP（21）：社交行图标底圆 d≈34.4（9.74% 卡宽，figma 28）；文本列左缘 66（figma 54）。
            if google {
                ZStack {
                    Circle().fill(MeV2Tone.iconCircle)
                    Text("G").font(meFont("NotoSansSC-SemiBold", 15)).foregroundStyle(MeV2Tone.googleBlue)
                }
                .frame(width: 34.4, height: 34.4)
            } else {
                ZStack {
                    Circle().fill(MeV2Tone.appleBlack)
                    MeIconMark(.appleLogo, tint: .white, w: 18, h: 18)
                }
                .frame(width: 34.4, height: 34.4)
            }
            Text(google ? "Google" : "Apple")
                .font(meFont("NotoSansSC-SemiBold", 16))
                .foregroundStyle(ShellTone.ink)
            Spacer(minLength: 0)
            Button(action: onBind) {
                Text("绑定")
                    .font(meFont("NotoSansSC-SemiBold", 14))
                    .foregroundStyle(QlutchDarkTheme.active ? QlutchDarkTheme.ink : .white)
                    // 原始 APP：Link 按钮 0.2476W=96.6pt 宽 × 40.3pt 高（figma 稿 64×34）。
                    .frame(width: 96.6, height: 40.3)
                    .background(QlutchDarkTheme.active ? QlutchDarkTheme.page : MeV2Tone.navy)
                    .clipShape(RoundedRectangle(cornerRadius: 20.1, style: .continuous))
                    .overlay(RoundedRectangle(cornerRadius: 20.1, style: .continuous).stroke(QlutchDarkTheme.active ? QlutchDarkTheme.primaryStroke : Color.clear, lineWidth: QlutchDarkTheme.active ? 2 : 0))
            }
            .buttonStyle(.plain)
        }
        .padding(.horizontal, 16)
        // 原始 APP：社交卡 0.1919H（两行）→ 每行 80.5pt（figma 稿 58pt）。
        .frame(height: 80.5)
    }
}

/// 29 稿页内横幅 358×64 r16：成功绿圆白勾 + 文案 + 关闭。
private struct MeForgotBanner: View {
    let onClose: () -> Void

    var body: some View {
        HStack(spacing: 0) {
            ZStack {
                Circle().fill(Color(meHex: 0x00BFA6))
                MeIconMark(.checkBadge, tint: .white, w: 12)
            }
            .frame(width: 22, height: 22)
            Spacer().frame(width: 10)
            Text("我们已向 linxiaoxia@example.com 发送了重置密码链接")
                .font(meFont("NotoSansSC-Regular", 15))
                .foregroundStyle(ShellTone.muted)
                .frame(maxWidth: .infinity, alignment: .leading)
            Button(action: onClose) {
                MeIconMark(.closeSmall, tint: ShellTone.muted, w: 16)
                    .frame(width: 20, height: 20)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel("关闭提示")
        }
        .padding(.horizontal, 14)
        .frame(height: 64)
        .background(QlutchDarkTheme.surface(Color.white))
        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
        .shadow(color: Color(meHex: 0x0F172A, alpha: 0.12), radius: 14, x: 0, y: 8)
        .padding(.horizontal, 16)
    }
}

private struct MeInfoRow: View {
    let key: String
    let value: String
    var action = false

    var body: some View {
        HStack {
            Text(key)
                .font(meFont("NotoSansSC-SemiBold", 15))
                .foregroundStyle(ShellTone.ink)
            Spacer(minLength: 8)
            if action {
                Text(value)
                    .font(meFont("NotoSansSC-SemiBold", 14))
                    .foregroundStyle(ShellTone.ink)
            } else {
                Text(value)
                    .font(meFont("NotoSansSC-Regular", 14))
                    .foregroundStyle(ShellTone.muted)
            }
        }
        .padding(.horizontal, 16)
        // 原始 APP：键值行距 0.1675W=65.3pt（figma 稿 52pt）。
        .frame(height: 65.3)
    }
}

private struct MeInfoRowView: View {
    let row: MeInfoRow
    let onPending: () -> Void

    var body: some View {
        if row.action {
            Button(action: onPending) {
                MeInfoRow(key: row.key, value: row.value, action: true).contentShape(Rectangle())
            }
            .buttonStyle(.plain)
        } else {
            MeInfoRow(key: row.key, value: row.value)
        }
    }
}

/// 19 稿应用信息 13 行；无后端字段的值一律 "0"，源=更新 为可点动作。
private func meAppInfoRows(userId: String, versionName: String, versionCode: String) -> [MeInfoRow] {
    [
        MeInfoRow(key: "用户 ID", value: userId.isEmpty ? "0" : userId),
        MeInfoRow(key: "已安装应用版本", value: versionName.isEmpty ? "0" : versionName),
        MeInfoRow(key: "原生构建号", value: versionCode.isEmpty ? "0" : versionCode),
        MeInfoRow(key: "正在运行的源版本", value: versionName.isEmpty ? "0" : versionName),
        MeInfoRow(key: "提交", value: "0"),
        MeInfoRow(key: "测验引擎", value: "0"),
        MeInfoRow(key: "源", value: "更新", action: true),
        MeInfoRow(key: "运行时版本", value: "0"),
        MeInfoRow(key: "通道", value: "0"),
        MeInfoRow(key: "更新 ID", value: "0"),
        MeInfoRow(key: "更新组", value: "0"),
        MeInfoRow(key: "OTA 操作", value: "0"),
        MeInfoRow(key: "OTA 发布", value: "0"),
    ]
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
