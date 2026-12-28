import SwiftUI

struct LiveHomePage: View {
    let accessToken: String
    @Environment(\.tabContentWidth) private var tabContentWidth
    @State private var coins: Int? = nil
    @State private var showMonsterEgg = false
    @State private var showMonsterDex = false
    @State private var eggRemaining = 10
    @State private var eggHolding = false
    @State private var streak = 0
    @State private var opponent = Opponent.zhou
    @State private var span = BoardSpan.week
    @State private var momentLiked: [Bool] = [false, false, false, false]
    @State private var momentPicked: [PublicRaster?] = [nil, nil, nil, nil]
    @State private var momentSheetFor = -1
    // 仅首次加载（无缓存）时盖骨架屏；拿到结果后撤掉，之后切 tab 回来不再盖。
    @State private var loaded = false

    init(accessToken: String) {
        self.accessToken = accessToken
        // 切 tab 回来页面会被重建：先用进程内缓存同步回填账号金币（不再弹骨架屏），同时在后台照常发请求静态刷新。
        let cached = ShellCache.shared.account(for: accessToken)
        _coins = State(initialValue: cached?.coins)
        _loaded = State(initialValue: cached != nil)
    }

    var body: some View {
        ZStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    chipRow
                    mainCard
                    challengeCard
                    recommendBlock
                    boardBlock
                    studyBlock
                    leagueRow
                    feedBlock
                }
                .padding(.bottom, 130)
            }
            .background(ShellTone.page.ignoresSafeArea())
            // 顶部资源芯片固定在顶部，不随页面滚动（滚动列内保留同款占位保持原布局）；背景为渐变透明（顶部实色→底部透明）。
            chipRow
                .frame(maxWidth: .infinity)
                .padding(.bottom, 10)
                .background(LinearGradient(colors: [ShellTone.page, ShellTone.page.opacity(0)], startPoint: .top, endPoint: .bottom))
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
            if !loaded {
                LiveHomeSkeleton()
            }
            // 表情弹框挂在页面根部：全局固定底部的浮动弹层，不随滚动内容排布。
            if showMonsterDex {
                MonsterDexFlow(
                    accessToken: accessToken,
                    onClose: { showMonsterDex = false },
                    onGoStudy: { showMonsterDex = false }
                )
            }
            if showMonsterEgg {
                MonsterEggPage(
                    remainingQuestions: eggRemaining,
                    holdingEgg: eggHolding,
                    onClose: { showMonsterEgg = false },
                    onContinue: { showMonsterEgg = false }
                )
            }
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
        }
        .task(id: accessToken) {
            let account = await loadShellAccount(accessToken: accessToken)
            let applied = ShellCache.shared.storeAccount(accessToken, account)
            coins = applied.coins
            streak = SavedStreak.read(accessToken: accessToken)
            loaded = true
        }
    }

    private var chipRow: some View {
        HStack(spacing: 8) {
            ResourceChip(kind: .Egg, value: LiveHomeRules.eggText()) {
                Task {
                    let bearer = await AuthSession.shared.validBearer(accessToken)
                    var request = URLRequest(url: ApiConfig.baseURL.appendingPathComponent("v1/economy/wallet"))
                    request.httpMethod = "GET"
                    request.setValue("Bearer \(bearer)", forHTTPHeaderField: "Authorization")
                    do {
                        let (data, response) = try await URLSession.shared.data(for: request)
                        guard let http = response as? HTTPURLResponse, http.statusCode == 200,
                              let json = try JSONSerialization.jsonObject(with: data) as? [String: Any] else {
                            await MainActor.run { showMonsterDex = true }
                            return
                        }
                        let state = json["catch_egg_state"] as? String ?? ""
                        let progress = (json["catch_egg_progress"] as? NSNumber)?.intValue ?? (json["catch_egg_progress"] as? Int ?? 0)
                        let need = (json["catch_egg_need"] as? NSNumber)?.intValue ?? (json["catch_egg_need"] as? Int ?? 10)
                        await MainActor.run {
                            eggHolding = state == "holding"
                            eggRemaining = max(0, need - progress)
                            showMonsterDex = true
                        }
                    } catch {
                        await MainActor.run { showMonsterDex = true }
                    }
                }
            }
            ResourceChip(kind: .Coins, value: LiveHomeRules.coinsText(coins)) { TopToastCenter.shared.showCapsule(ShellCopy.pendingDev) }
            ResourceChip(kind: streak > 0 ? .Streak : .StreakZero, value: "\(streak)") { TopToastCenter.shared.showCapsule(ShellCopy.pendingDev) }
            ResourceChip(kind: .Live, value: "Live") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
        }
        .frame(maxWidth: .infinity, alignment: .trailing)
        .padding(.horizontal, 16)
        .padding(.top, 8)
    }

    private var mainCard: some View {
        VStack(spacing: 12) {
            HStack {
                ShellAsset(name: LiveArt.wordmark).frame(width: 142, height: 24).accessibilityLabel("Qlutch Live")
                Spacer()
                ResourceChip(kind: .Score, value: LiveHomeRules.scoreText()) { }
            }
            HStack(alignment: .center, spacing: 18) {
                fighter("我", LiveArt.selfPortrait, false)
                Text("VS").font(qlutchFont("NotoSansSC-SemiBold", 22)).foregroundStyle(ShellTone.ink).padding(.bottom, 22)
                fighter(LiveHomeRules.opponentName(opponent), LiveHomeRules.opponentArt(opponent), true)
            }
            Text(LiveHomeRules.onlineDemo).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
            ShellPrimaryButton(label: LiveHomeRules.startChallenge, icon: AnyView(PublicRasterImage(asset: .joystick))) { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
        }
        .padding(16)
        .background(QlutchDarkTheme.surface(Color.white))
        .clipShape(RoundedRectangle(cornerRadius: 28))
        .padding(.horizontal, 16)
    }

    private func fighter(_ name: String, _ art: String, _ refresh: Bool) -> some View {
        VStack(spacing: 8) {
            ZStack(alignment: .topTrailing) {
                ShellAsset(name: art, crop: true).frame(width: 88, height: 88).clipShape(Circle())
                if refresh {
                    Button { opponent = LiveHomeRules.nextOpponent(opponent) } label: {
                        PublicIconMark(icon: .Refresh, tint: ShellTone.ink)
                            .frame(width: 21.3, height: 21.3)
                            .frame(width: 32, height: 32)
                            .background(QlutchDarkTheme.surface(Color.white))
                            .clipShape(Circle())
                            .overlay(Circle().stroke(ShellTone.line, lineWidth: 1.5))
                    }
                    .buttonStyle(.plain)
                    .offset(x: 8, y: -8)
                    .accessibilityLabel("刷新")
                }
            }
            Text(name).font(qlutchFont("NotoSansSC-SemiBold", 13)).foregroundStyle(ShellTone.ink)
        }
    }

    private var challengeCard: some View {
        let scale = PublicScale.of(tabContentWidth)
        return VStack(alignment: .leading, spacing: 10) {
            Text("线上挑战").font(qlutchFont("NotoSansSC-SemiBold", 17)).foregroundStyle(ShellTone.ink)
            ChallengeCard(
                name: "阿南",
                packName: "金字塔原理",
                badge: true,
                badgeLabel: "邀请挑战",
                mode: .Online,
                progressValue: 0,
                ctaLabel: LiveHomeRules.acceptInvite,
                scale: scale,
                onCta: { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
            ) {
                ShellAsset(name: LiveArt.anan, crop: true)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(.horizontal, 16)
    }

    private var recommendBlock: some View {
        // 好友推荐：卡片宽 200/390=51.3%W（附件实测：屏宽 390，卡 200、gap 12、左边距 16），一屏露出首卡 + 次卡约 81%，超出横向滑动查看。
        let screenW = tabContentWidth > 0 ? tabContentWidth : 390
        let cardW = screenW * 200 / 390
        return VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text("好友推荐").font(qlutchFont("NotoSansSC-SemiBold", 17)).foregroundStyle(ShellTone.ink)
                Spacer()
                Button("查看全部") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }.font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted).buttonStyle(.plain)
            }
            .padding(.horizontal, 16)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 12) {
                    ForEach(LiveHomeRules.recommends, id: \.name) { person in
                        // 卡片内布局按附件：上排 [头像 Ø48 · 姓名(15 bold)/注册年(12) · 右上 ×(12)]，
                        // 下排整宽描边胶囊「关注」35 高（r17.5、1.5 描边 E4E8F5、14 bold ink）；卡 r20、内边距 14/13/14。
                        VStack(alignment: .leading, spacing: 0) {
                            HStack(alignment: .top, spacing: 12) {
                                ShellAsset(name: person.art, crop: true).frame(width: 48, height: 48).clipShape(Circle())
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(person.name).font(qlutchFont("NotoSansSC-SemiBold", 15)).foregroundStyle(ShellTone.ink)
                                    Text(person.since).font(qlutchFont("NotoSansSC-Regular", 12)).foregroundStyle(ShellTone.muted)
                                }
                                Spacer(minLength: 0)
                                Button { TopToastCenter.shared.showCapsule(ShellCopy.pending) } label: {
                                    PublicIconMark(icon: .Close, tint: ShellTone.ink)
                                        .frame(width: 12, height: 12)
                                        .padding(6)
                                        .contentShape(Rectangle())
                                }
                                .buttonStyle(.plain)
                                .padding(.top, -5)
                                .padding(.trailing, -6)
                            }
                            Spacer().frame(height: 13)
                            Button("关注") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
                                .font(qlutchFont("NotoSansSC-SemiBold", 14))
                                .foregroundStyle(ShellTone.ink)
                                .frame(maxWidth: .infinity)
                                .frame(height: 35)
                                .background(QlutchDarkTheme.surface(Color.white))
                                .clipShape(Capsule())
                                .overlay(Capsule().stroke(ShellTone.line, lineWidth: 1.5))
                                .buttonStyle(.plain)
                        }
                        .padding(.horizontal, 14)
                        .padding(.top, 13)
                        .padding(.bottom, 14)
                        .frame(width: cardW, alignment: .leading)
                        .background(QlutchDarkTheme.surface(Color.white))
                        .clipShape(RoundedRectangle(cornerRadius: 20))
                    }
                }
                .padding(.horizontal, 16)
            }
        }
    }

    private var boardBlock: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text(LiveHomeRules.boardTitle).font(qlutchFont("NotoSansSC-SemiBold", 17)).foregroundStyle(ShellTone.ink)
                Spacer()
                spanTab(LiveHomeRules.week, span == .week) { span = .week }
                spanTab(LiveHomeRules.allTime, span == .all) { span = .all }
            }
            ForEach(Array(LiveHomeRules.board(span).enumerated()), id: \.offset) { index, row in
                HStack {
                    if row.ranked, let art = LiveHomeRules.rankArt(index) {
                        ShellAsset(name: art).frame(width: 28, height: 28)
                    }
                    ShellAsset(name: LiveHomeRules.portrait(row.name), crop: true).frame(width: 40, height: 40).clipShape(Circle())
                    Text(row.name).font(qlutchFont("NotoSansSC-SemiBold", 15)).foregroundStyle(row.selfRow ? Color(red: 32 / 255, green: 36 / 255, blue: 74 / 255) : ShellTone.ink)
                    Spacer()
                    Text(LiveHomeRules.experienceText())
                        .font(qlutchFont("NotoSansSC-SemiBold", 12))
                        .foregroundStyle(row.selfRow ? Color.white : ShellTone.ink)
                        .padding(.horizontal, 8).padding(.vertical, 4)
                        .background(row.selfRow ? ShellTone.mintLine : QlutchDarkTheme.surface(ShellTone.chip))
                        .clipShape(Capsule())
                }
                .padding(12)
                .background(row.selfRow ? ShellTone.mint : QlutchDarkTheme.surface(Color.white))
                .clipShape(RoundedRectangle(cornerRadius: 16))
            }
            ShellSecondaryButton(label: "查找好友") { ShareFlowCenter.shared.openFind() }
        }
        .padding(.horizontal, 16)
    }

    private func spanTab(_ label: String, _ selected: Bool, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(spacing: 4) {
                Text(label).font(qlutchFont(selected ? "NotoSansSC-SemiBold" : "NotoSansSC-Regular", 14))
                    .foregroundStyle(selected ? ShellTone.ink : ShellTone.muted)
                Capsule().fill(selected ? ShellTone.brand : Color.clear).frame(width: 16, height: 3)
            }
        }.buttonStyle(.plain)
    }

    private var studyBlock: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text("你的学习组").font(qlutchFont("NotoSansSC-SemiBold", 17)).foregroundStyle(ShellTone.ink)
                Spacer()
                IconButton(mark: "+", action: { TopToastCenter.shared.showCapsule(ShellCopy.pending) })
            }
            VStack(spacing: 8) {
                HStack(spacing: -8) {
                    ForEach([LiveArt.chen, LiveArt.su, LiveArt.he], id: \.self) { art in
                        ShellAsset(name: art, crop: true).frame(width: 36, height: 36).clipShape(Circle()).overlay(Circle().stroke(Color.white, lineWidth: 2))
                    }
                }
                Text(LiveHomeRules.emptyStudyTitle).font(qlutchFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ShellTone.ink)
                Text(LiveHomeRules.emptyStudySub).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
                ShellPrimaryButton(label: LiveHomeRules.createGroup) { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
            }
            .frame(maxWidth: .infinity)
            .padding(16)
            .background(QlutchDarkTheme.surface(Color.white))
            .clipShape(RoundedRectangle(cornerRadius: 20))
            Button { TopToastCenter.shared.showCapsule(ShellCopy.pending) } label: {
                HStack {
                    ShellAsset(name: LiveArt.zhe, crop: true).frame(width: 40, height: 40).clipShape(Circle())
                    VStack(alignment: .leading) {
                        Text(LiveHomeRules.demoGroupName).font(qlutchFont("NotoSansSC-SemiBold", 15)).foregroundStyle(ShellTone.ink)
                        Text(LiveHomeRules.demoGroupSub).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
                    }
                    Spacer()
                }
                .padding(14)
                .background(QlutchDarkTheme.surface(Color.white))
                .clipShape(RoundedRectangle(cornerRadius: 16))
            }.buttonStyle(.plain)
        }
        .padding(.horizontal, 16)
    }

    private var leagueRow: some View {
        Button { TopToastCenter.shared.showCapsule(ShellCopy.pending) } label: {
            HStack {
                ShellAsset(name: LiveArt.league).frame(width: 44, height: 44)
                VStack(alignment: .leading) {
                    Text(LiveHomeRules.league).font(qlutchFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ShellTone.ink)
                    Text(LiveHomeRules.leagueRemain).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
                }
                Spacer()
                Text("›").foregroundStyle(ShellTone.muted)
            }
            .padding(14)
            .background(QlutchDarkTheme.surface(Color.white))
            .clipShape(RoundedRectangle(cornerRadius: 20))
        }
        .buttonStyle(.plain)
        .padding(.horizontal, 16)
    }

    private var feedBlock: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text("动态").font(qlutchFont("NotoSansSC-SemiBold", 17)).foregroundStyle(ShellTone.ink)
            ForEach(Array(LiveHomeRules.events.enumerated()), id: \.offset) { index, event in
                MomentCard(
                    name: event.name,
                    time: event.whenLabel,
                    text: event.title,
                    kind: event.mark.isEmpty ? .Streak : .Upgrade,
                    level: event.mark,
                    liked: momentLiked[index],
                    likeCount: LiveHomeRules.localLikeCount(momentLiked[index]),
                    reactions: momentPicked[index].map { [MomentReaction(asset: $0, count: "1")] } ?? [],
                    onLike: { momentLiked[index].toggle() },
                    onAddReaction: { momentSheetFor = index },
                    avatar: { ShellAsset(name: LiveHomeRules.portrait(event.name), crop: true) }
                )
                .padding(.bottom, 10)
            }
        }
        .padding(.horizontal, 16)
    }
}
