import SwiftUI

struct LiveHomePage: View {
    let accessToken: String
    @State private var coins: Int? = nil
    @State private var opponent = Opponent.zhou
    @State private var span = BoardSpan.week
    @State private var expanded = -1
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
            .background(ShellTone.page)
        }
        .task(id: accessToken) {
            let account = await loadShellAccount(accessToken: accessToken)
            coins = account.coins
        }
    }

    private var chipRow: some View {
        HStack(spacing: 6) {
            iconChip(LiveArt.egg, LiveHomeRules.eggText(), "彩蛋")
            iconChip(LiveArt.coin, LiveHomeRules.coinsText(coins), "金币")
            iconChip(LiveArt.torch, LiveHomeRules.cooldownText(), "冷却")
            Button { TopToastCenter.shared.showCapsule(ShellCopy.pending) } label: { iconChip(LiveArt.live, "Live", "Live") }.buttonStyle(.plain)
        }
        .padding(.horizontal, 16)
        .padding(.top, 8)
    }

    private func iconChip(_ art: String, _ label: String, _ description: String) -> some View {
        HStack(spacing: 4) {
            ShellAsset(name: art).frame(width: art == LiveArt.torch ? 26 : 24, height: art == LiveArt.torch ? 26 : 24)
            if !label.isEmpty {
                Text(label).font(qlutchFont("NotoSansSC-ExtraBold", 13)).foregroundStyle(ShellTone.ink)
            }
        }
        .padding(.leading, 6)
        .padding(.trailing, label.isEmpty ? 6 : 10)
        .frame(height: 40)
        .background(Color.white)
        .clipShape(Capsule())
        .overlay(Capsule().stroke(ShellTone.line, lineWidth: 1.5))
        .accessibilityLabel(description)
    }

    private var mainCard: some View {
        VStack(spacing: 12) {
            HStack {
                ShellAsset(name: LiveArt.wordmark).frame(width: 142, height: 24).accessibilityLabel("Qlutch Live")
                Spacer()
                HStack(spacing: 4) {
                    ShellAsset(name: LiveArt.star).frame(width: 20, height: 20)
                    if !LiveHomeRules.scoreText().isEmpty {
                        Text(LiveHomeRules.scoreText()).font(qlutchFont("NotoSansSC-ExtraBold", 14))
                    }
                }
                .padding(.leading, 8)
                .padding(.trailing, 12)
                .frame(height: 36)
                .overlay(Capsule().stroke(ShellTone.line, lineWidth: 1.5))
                .accessibilityLabel("战绩")
            }
            HStack(alignment: .center, spacing: 18) {
                fighter("我", LiveArt.selfPortrait, false)
                Text("VS").font(qlutchFont("NotoSansSC-ExtraBold", 22)).foregroundStyle(ShellTone.ink).padding(.bottom, 22)
                fighter(LiveHomeRules.opponentName(opponent), LiveHomeRules.opponentArt(opponent), true)
            }
            Text(LiveHomeRules.onlineDemo).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
            ShellPrimaryButton(label: LiveHomeRules.startChallenge) { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
        }
        .padding(16)
        .background(Color.white)
        .clipShape(RoundedRectangle(cornerRadius: 28))
        .padding(.horizontal, 16)
    }

    private func fighter(_ name: String, _ art: String, _ refresh: Bool) -> some View {
        VStack(spacing: 8) {
            ZStack(alignment: .topTrailing) {
                ShellAsset(name: art, crop: true).frame(width: 88, height: 88).clipShape(Circle())
                if refresh {
                    Button { opponent = LiveHomeRules.nextOpponent(opponent) } label: {
                        Text("↻").font(.system(size: 16)).foregroundStyle(ShellTone.ink)
                            .frame(width: 32, height: 32)
                            .background(Color.white)
                            .clipShape(Circle())
                            .overlay(Circle().stroke(ShellTone.line, lineWidth: 1.5))
                    }
                    .buttonStyle(.plain)
                    .offset(x: 8, y: -8)
                    .accessibilityLabel("刷新")
                }
            }
            Text(name).font(qlutchFont("NotoSansSC-ExtraBold", 13)).foregroundStyle(ShellTone.ink)
        }
    }

    private var challengeCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text("线上挑战").font(qlutchFont("NotoSansSC-ExtraBold", 17)).foregroundStyle(ShellTone.ink)
            HStack {
                ShellAsset(name: LiveArt.anan, crop: true).frame(width: 48, height: 48).clipShape(Circle())
                VStack(alignment: .leading) {
                    Text("邀请挑战").font(qlutchFont("NotoSansSC-Regular", 12)).foregroundStyle(ShellTone.muted)
                    Text("阿南").font(qlutchFont("NotoSansSC-ExtraBold", 16)).foregroundStyle(ShellTone.ink)
                    Text("金字塔原理").font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
                }
                Spacer()
                Button { TopToastCenter.shared.showCapsule(ShellCopy.pending) } label: {
                    Text(LiveHomeRules.acceptInvite).font(qlutchFont("NotoSansSC-ExtraBold", 13)).foregroundStyle(ShellTone.ink)
                        .padding(.horizontal, 12).padding(.vertical, 8)
                        .overlay(Capsule().stroke(ShellTone.line, lineWidth: 1.5))
                }.buttonStyle(.plain)
            }
            .padding(14)
            .background(Color.white)
            .clipShape(RoundedRectangle(cornerRadius: 20))
        }
        .padding(.horizontal, 16)
    }

    private var recommendBlock: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text("好友推荐").font(qlutchFont("NotoSansSC-ExtraBold", 17)).foregroundStyle(ShellTone.ink)
                Spacer()
                Button("查看全部") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }.font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted).buttonStyle(.plain)
            }
            HStack(spacing: 10) {
                ForEach(LiveHomeRules.recommends, id: \.name) { person in
                    VStack(spacing: 8) {
                        ShellAsset(name: person.art, crop: true).frame(width: 56, height: 56).clipShape(Circle())
                        Text(person.name).font(qlutchFont("NotoSansSC-ExtraBold", 14)).foregroundStyle(ShellTone.ink)
                        Text(person.since).font(qlutchFont("NotoSansSC-Regular", 12)).foregroundStyle(ShellTone.muted)
                        Button("关注") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
                            .font(qlutchFont("NotoSansSC-ExtraBold", 12))
                            .foregroundStyle(.white)
                            .padding(.horizontal, 12).padding(.vertical, 6)
                            .background(ShellTone.button)
                            .clipShape(Capsule())
                            .buttonStyle(.plain)
                    }
                    .frame(maxWidth: .infinity)
                    .padding(12)
                    .background(Color.white)
                    .clipShape(RoundedRectangle(cornerRadius: 18))
                }
            }
        }
        .padding(.horizontal, 16)
    }

    private var boardBlock: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text(LiveHomeRules.boardTitle).font(qlutchFont("NotoSansSC-ExtraBold", 17)).foregroundStyle(ShellTone.ink)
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
                    Text(row.name).font(qlutchFont("NotoSansSC-ExtraBold", 15)).foregroundStyle(ShellTone.ink)
                    Spacer()
                    Text(LiveHomeRules.experienceText())
                        .font(qlutchFont("NotoSansSC-ExtraBold", 12))
                        .foregroundStyle(row.selfRow ? Color.white : ShellTone.ink)
                        .padding(.horizontal, 8).padding(.vertical, 4)
                        .background(row.selfRow ? ShellTone.mintLine : ShellTone.chip)
                        .clipShape(Capsule())
                }
                .padding(12)
                .background(row.selfRow ? ShellTone.mint : Color.white)
                .clipShape(RoundedRectangle(cornerRadius: 16))
            }
            ShellSecondaryButton(label: "查找好友") { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
        }
        .padding(.horizontal, 16)
    }

    private func spanTab(_ label: String, _ selected: Bool, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(spacing: 4) {
                Text(label).font(qlutchFont(selected ? "NotoSansSC-ExtraBold" : "NotoSansSC-Regular", 14))
                    .foregroundStyle(selected ? ShellTone.ink : ShellTone.muted)
                Capsule().fill(selected ? ShellTone.brand : Color.clear).frame(width: 16, height: 3)
            }
        }.buttonStyle(.plain)
    }

    private var studyBlock: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text("你的学习组").font(qlutchFont("NotoSansSC-ExtraBold", 17)).foregroundStyle(ShellTone.ink)
                Spacer()
                IconButton(mark: "+", action: { TopToastCenter.shared.showCapsule(ShellCopy.pending) })
            }
            VStack(spacing: 8) {
                HStack(spacing: -8) {
                    ForEach([LiveArt.chen, LiveArt.su, LiveArt.he], id: \.self) { art in
                        ShellAsset(name: art, crop: true).frame(width: 36, height: 36).clipShape(Circle()).overlay(Circle().stroke(Color.white, lineWidth: 2))
                    }
                }
                Text(LiveHomeRules.emptyStudyTitle).font(qlutchFont("NotoSansSC-ExtraBold", 16)).foregroundStyle(ShellTone.ink)
                Text(LiveHomeRules.emptyStudySub).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
                ShellPrimaryButton(label: LiveHomeRules.createGroup) { TopToastCenter.shared.showCapsule(ShellCopy.pending) }
            }
            .frame(maxWidth: .infinity)
            .padding(16)
            .background(Color.white)
            .clipShape(RoundedRectangle(cornerRadius: 20))
            Button { TopToastCenter.shared.showCapsule(ShellCopy.pending) } label: {
                HStack {
                    ShellAsset(name: LiveArt.zhe, crop: true).frame(width: 40, height: 40).clipShape(Circle())
                    VStack(alignment: .leading) {
                        Text(LiveHomeRules.demoGroupName).font(qlutchFont("NotoSansSC-ExtraBold", 15)).foregroundStyle(ShellTone.ink)
                        Text(LiveHomeRules.demoGroupSub).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
                    }
                    Spacer()
                }
                .padding(14)
                .background(Color.white)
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
                    Text(LiveHomeRules.league).font(qlutchFont("NotoSansSC-ExtraBold", 16)).foregroundStyle(ShellTone.ink)
                    Text(LiveHomeRules.leagueRemain).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
                }
                Spacer()
                Text("›").foregroundStyle(ShellTone.muted)
            }
            .padding(14)
            .background(Color.white)
            .clipShape(RoundedRectangle(cornerRadius: 20))
        }
        .buttonStyle(.plain)
        .padding(.horizontal, 16)
    }

    private var feedBlock: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text("动态").font(qlutchFont("NotoSansSC-ExtraBold", 17)).foregroundStyle(ShellTone.ink)
            ForEach(Array(LiveHomeRules.events.enumerated()), id: \.offset) { index, event in
                VStack(alignment: .leading, spacing: 8) {
                    HStack {
                        ShellAsset(name: LiveHomeRules.portrait(event.name), crop: true).frame(width: 36, height: 36).clipShape(Circle())
                        VStack(alignment: .leading) {
                            Text(event.name).font(qlutchFont("NotoSansSC-ExtraBold", 14)).foregroundStyle(ShellTone.ink)
                            if !event.whenLabel.isEmpty {
                                Text(event.whenLabel).font(qlutchFont("NotoSansSC-Regular", 12)).foregroundStyle(ShellTone.muted)
                            }
                        }
                        Spacer()
                        if !event.mark.isEmpty {
                            Text(event.mark).font(qlutchFont("NotoSansSC-ExtraBold", 20)).foregroundStyle(ShellTone.brand)
                        }
                    }
                    Text(event.title).font(qlutchFont("NotoSansSC-ExtraBold", 16)).foregroundStyle(ShellTone.ink)
                    HStack {
                        Button("赞") { expanded = expanded == index ? -1 : index }
                            .font(qlutchFont("NotoSansSC-SemiBold", 13)).foregroundStyle(ShellTone.ink).buttonStyle(.plain)
                        let count = LiveHomeRules.localLikeCount(expanded == index)
                        if !count.isEmpty {
                            Text(count).font(qlutchFont("NotoSansSC-ExtraBold", 13)).foregroundStyle(ShellTone.muted)
                        }
                    }
                    if expanded == index {
                        HStack(spacing: 8) {
                            ForEach(LiveArt.reactions, id: \.self) { art in
                                ShellAsset(name: art).frame(width: 32, height: 32)
                            }
                        }
                    }
                }
                .padding(14)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(Color.white)
                .clipShape(RoundedRectangle(cornerRadius: 18))
            }
        }
        .padding(.horizontal, 16)
    }
}
