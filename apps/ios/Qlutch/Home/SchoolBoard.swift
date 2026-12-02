import SwiftUI

/// Manuscript figures for the school card and the locked board.
/// These numbers are the Bridge sample. They are not an account settlement.
enum SchoolBoard {
    static let pending = "功能待开放"
    static let title = "学校排行榜"
    static let school = "星河大学"
    static let subtitle = "看看你排第几"
    static let count = "850"
    static let classmates = "位同学"
    static let onQlutch = "850 位同学在 Qlutch"
    static let popularTitle = "星河大学最受欢迎知识包"
    static let seeAll = "查看全部"
    static let unlockLead = "邀请好友，解锁你的"
    static let unlockTail = "学校排行榜"
    static let ghost = "???"
    static let invite = "邀请解锁"
    static let coinUnlock = "用 200 金币解锁"
    static let you = "你"
    static let youRank = "?"
    static let youExperience = "674 经验"
    static let back = "返回"
    static let barChapterRgb = (108, 92, 231)
    static let barVocabRgb = (210, 228, 51)

    static let avatarZhe = "742500dca9c0576cf9cc83fb6cdced388988a72e"
    static let avatarRankZhe = "e17c2591e37268fb0bd34331750705bac3d4aab3"
    static let avatarSouth = "0f8d3bb4fbd71c5ec3af480a4ec0aa5f6e19fc9e"
    static let coin = "39c2e44eaa789c72289aea0e185702ddc750a606"
    static let youAvatar = HomeArt.avatarAnan

    static let packs: [PopularPack] = [
        PopularPack(title: "第 5 章", cards: "40 张卡片", author: "小林", bar: barChapter, avatar: HomeArt.avatarLin),
        PopularPack(title: "英语词汇", cards: "48 张卡片", author: "阿哲", bar: barVocab, avatar: avatarZhe),
    ]

    static let ranks: [BlurredRank] = [
        BlurredRank(name: "阿哲", experience: "1250 经验", avatar: avatarRankZhe, medal: .gold),
        BlurredRank(name: "小周", experience: "986 经验", avatar: avatarZhe, medal: .silver),
        BlurredRank(name: "小林", experience: "812 经验", avatar: HomeArt.avatarZhou, medal: .bronze),
        BlurredRank(name: "小阅", experience: "740 经验", avatar: HomeArt.avatarLin, medal: nil),
        BlurredRank(name: "阿南", experience: "701 经验", avatar: avatarSouth, medal: nil),
        BlurredRank(name: "林夏", experience: "688 经验", avatar: avatarRankZhe, medal: nil),
    ]

    static var barChapter: Color { rgb(barChapterRgb) }
    static var barVocab: Color { rgb(barVocabRgb) }
    static let xpWash = Color(red: 237 / 255, green: 233 / 255, blue: 254 / 255)
    static let xpInk = Color(red: 91 / 255, green: 75 / 255, blue: 219 / 255)
    static let youRankInk = Color(red: 139 / 255, green: 133 / 255, blue: 179 / 255)
    static let blurWash = Color(red: 246 / 255, green: 247 / 255, blue: 249 / 255)
    static let ghostPlate = Color(red: 230 / 255, green: 232 / 255, blue: 237 / 255)
    static let ghostMark = Color(red: 184 / 255, green: 189 / 255, blue: 199 / 255)
    static let buttonLine = Color(red: 226 / 255, green: 229 / 255, blue: 235 / 255)

    static func hidesChrome(_ open: Bool) -> Bool { open }

    private static func rgb(_ parts: (Int, Int, Int)) -> Color {
        Color(red: Double(parts.0) / 255, green: Double(parts.1) / 255, blue: Double(parts.2) / 255)
    }
}

struct PopularPack: Identifiable {
    var id: String { title }
    var title: String
    var cards: String
    var author: String
    var bar: Color
    var avatar: String
}

struct BlurredRank: Identifiable {
    var id: String { name }
    var name: String
    var experience: String
    var avatar: String
    var medal: SchoolMedal?
}

enum SchoolMedal {
    case gold, silver, bronze

    var outer: Color {
        switch self {
        case .gold: Color(red: 244 / 255, green: 196 / 255, blue: 48 / 255)
        case .silver: Color(red: 197 / 255, green: 204 / 255, blue: 214 / 255)
        case .bronze: Color(red: 212 / 255, green: 146 / 255, blue: 74 / 255)
        }
    }

    var inner: Color {
        switch self {
        case .gold: Color(red: 255 / 255, green: 229 / 255, blue: 138 / 255)
        case .silver: Color(red: 232 / 255, green: 237 / 255, blue: 243 / 255)
        case .bronze: Color(red: 240 / 255, green: 192 / 255, blue: 138 / 255)
        }
    }
}

struct SchoolCardSection: View {
    let onOpen: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 13) {
            Text(SchoolBoard.title)
                .font(.system(size: 16, weight: .bold))
                .foregroundStyle(HomeTone.ink)
            Button(action: onOpen) {
                HStack(spacing: 12) {
                    SchoolCrest(side: 48)
                    VStack(alignment: .leading, spacing: 1) {
                        Text(SchoolBoard.school).font(.system(size: 16, weight: .bold)).foregroundStyle(HomeTone.ink)
                        Text(SchoolBoard.subtitle).font(.system(size: 13)).foregroundStyle(HomeTone.muted)
                    }
                    Spacer(minLength: 0)
                    VStack(alignment: .trailing, spacing: 1) {
                        Text(SchoolBoard.count).font(.system(size: 20, weight: .bold)).foregroundStyle(HomeTone.ink)
                        Text(SchoolBoard.classmates).font(.system(size: 11)).foregroundStyle(HomeTone.muted)
                    }
                }
                .padding(.horizontal, 16)
                .frame(maxWidth: .infinity)
                .frame(height: 84)
                .background(Color.white, in: RoundedRectangle(cornerRadius: 22))
            }
            .buttonStyle(.plain)
            .accessibilityLabel(SchoolBoard.school)
            .padding(.trailing, 16)
        }
    }
}

struct PopularPackSection: View {
    let onPending: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 13) {
            HStack {
                Text(SchoolBoard.popularTitle).font(.system(size: 16, weight: .bold)).foregroundStyle(HomeTone.ink)
                Spacer()
                Button(SchoolBoard.seeAll, action: onPending)
                    .font(.system(size: 14))
                    .foregroundStyle(HomeTone.muted)
            }
            .padding(.trailing, 16)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 12) {
                    ForEach(SchoolBoard.packs) { pack in
                        Button(action: onPending) {
                            HStack(spacing: 0) {
                                pack.bar.frame(maxHeight: .infinity).frame(width: 16)
                                VStack(alignment: .leading, spacing: 0) {
                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(pack.title).font(.system(size: 16, weight: .bold)).foregroundStyle(HomeTone.ink)
                                        Text(pack.cards).font(.system(size: 13)).foregroundStyle(HomeTone.muted)
                                    }
                                    Spacer(minLength: 0)
                                    HStack(spacing: 8) {
                                        HomeAsset(name: pack.avatar, crop: true)
                                            .frame(width: 24, height: 24)
                                            .clipShape(Circle())
                                        Text(pack.author).font(.system(size: 13)).foregroundStyle(HomeTone.ink)
                                    }
                                }
                                .padding(16)
                                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
                            }
                            .frame(width: 280, height: 108)
                            .background(Color.white)
                            .clipShape(RoundedRectangle(cornerRadius: 22))
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(.trailing, 16)
            }
        }
    }
}

struct SchoolLockedPage: View {
    let onBack: () -> Void
    let onPending: () -> Void

    var body: some View {
        VStack(spacing: 16) {
            ZStack {
                Text(SchoolBoard.title)
                    .font(.system(size: 17, weight: .bold))
                    .foregroundStyle(HomeTone.ink)
                HStack {
                    Button(action: onBack) {
                        BackChevron()
                            .frame(width: 18, height: 18)
                            .frame(width: 40, height: 40)
                            .background(Color.white, in: Circle())
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(SchoolBoard.back)
                    Spacer()
                }
            }
            .frame(height: 40)
            VStack(spacing: 0) {
                HStack(spacing: 12) {
                    SchoolCrest(side: 52)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(SchoolBoard.school).font(.system(size: 15, weight: .bold)).foregroundStyle(HomeTone.ink)
                        Text(SchoolBoard.onQlutch).font(.system(size: 18, weight: .bold)).foregroundStyle(HomeTone.ink)
                    }
                    Spacer(minLength: 0)
                }
                .padding(.horizontal, 20)
                .padding(.top, 20)
                VStack(spacing: 0) {
                    Text(SchoolBoard.unlockLead + "\n" + SchoolBoard.unlockTail)
                        .font(.system(size: 20, weight: .bold))
                        .foregroundStyle(HomeTone.ink)
                        .multilineTextAlignment(.center)
                        .lineSpacing(4)
                    VStack(spacing: 6) {
                        GhostMark()
                        Text(SchoolBoard.ghost).font(.system(size: 13)).foregroundStyle(HomeTone.muted)
                    }
                    .padding(.top, 20)
                }
                .frame(maxWidth: .infinity)
                .padding(.horizontal, 20)
                .padding(.top, 28)
                VStack(spacing: 10) {
                    Button(action: onPending) {
                        Text(SchoolBoard.invite)
                            .font(.system(size: 16, weight: .bold))
                            .foregroundStyle(Color.white)
                            .frame(maxWidth: .infinity)
                            .frame(height: 52)
                            .background(HomeTone.ink, in: RoundedRectangle(cornerRadius: 26))
                    }
                    .buttonStyle(.plain)
                    Button(action: onPending) {
                        HStack(spacing: 8) {
                            HomeAsset(name: SchoolBoard.coin).frame(width: 22, height: 22)
                            Text(SchoolBoard.coinUnlock)
                                .font(.system(size: 16, weight: .bold))
                                .foregroundStyle(HomeTone.ink)
                        }
                        .frame(maxWidth: .infinity)
                        .frame(height: 52)
                        .background(Color.white, in: RoundedRectangle(cornerRadius: 26))
                        .overlay(RoundedRectangle(cornerRadius: 26).stroke(SchoolBoard.buttonLine, lineWidth: 1.5))
                    }
                    .buttonStyle(.plain)
                }
                .padding(.horizontal, 20)
                .padding(.top, 20)
                ZStack(alignment: .top) {
                    SchoolBoard.blurWash
                    VStack(spacing: 0) {
                        ForEach(SchoolBoard.ranks) { rank in
                            BlurredRankRow(rank: rank)
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.top, 8)
                    .padding(.bottom, 20)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .compositingGroup()
                .blur(radius: 5)
                .clipped()
                YouRankRow()
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(Color.white, in: RoundedRectangle(cornerRadius: 24))
            .clipShape(RoundedRectangle(cornerRadius: 24))
        }
        .padding(16)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        .background(HomeTone.page)
        .contentShape(Rectangle())
    }
}

private struct BlurredRankRow: View {
    let rank: BlurredRank

    var body: some View {
        HStack(spacing: 10) {
            if let medal = rank.medal {
                MedalMark(medal: medal)
            } else {
                Color.clear.frame(width: 28, height: 28)
            }
            HomeAsset(name: rank.avatar, crop: true)
                .frame(width: 36, height: 36)
                .clipShape(Circle())
            Text(rank.name)
                .font(.system(size: 15, weight: .bold))
                .foregroundStyle(HomeTone.ink)
                .frame(maxWidth: .infinity, alignment: .leading)
            Text(rank.experience)
                .font(.system(size: 13, weight: .bold))
                .foregroundStyle(SchoolBoard.xpInk)
                .padding(.horizontal, 10)
                .frame(height: 26)
                .background(SchoolBoard.xpWash, in: RoundedRectangle(cornerRadius: 13))
        }
        .padding(.horizontal, 4)
        .frame(height: 52)
    }
}

private struct YouRankRow: View {
    var body: some View {
        HStack(spacing: 10) {
            Text(SchoolBoard.youRank)
                .font(.system(size: 16, weight: .bold))
                .foregroundStyle(SchoolBoard.youRankInk)
                .frame(width: 22)
            HomeAsset(name: SchoolBoard.youAvatar, crop: true)
                .frame(width: 36, height: 36)
                .clipShape(Circle())
            Text(SchoolBoard.you)
                .font(.system(size: 16, weight: .bold))
                .foregroundStyle(HomeTone.ink)
                .frame(maxWidth: .infinity, alignment: .leading)
            Text(SchoolBoard.youExperience)
                .font(.system(size: 13, weight: .bold))
                .foregroundStyle(Color.white)
                .padding(.horizontal, 12)
                .frame(height: 28)
                .background(SchoolBoard.barChapter, in: RoundedRectangle(cornerRadius: 14))
        }
        .padding(.horizontal, 16)
        .frame(height: 64)
        .frame(maxWidth: .infinity)
        .background(SchoolBoard.xpWash)
    }
}

private struct MedalMark: View {
    let medal: SchoolMedal

    var body: some View {
        ZStack(alignment: .topLeading) {
            Circle().fill(medal.outer).frame(width: 22, height: 22).offset(x: 3, y: 6)
            RoundedRectangle(cornerRadius: 8).fill(medal.inner).frame(width: 15, height: 15).offset(x: 6.5, y: 9.5)
        }
        .frame(width: 28, height: 28)
    }
}

private struct GhostMark: View {
    var body: some View {
        ZStack {
            Circle().fill(SchoolBoard.ghostPlate).frame(width: 72, height: 72)
            Canvas { context, size in
                let s = size.width / 36
                let head = CGRect(x: (11.5 + 6.5 - 6.5) * s, y: (6.5 + 6.5 - 6.5) * s, width: 13 * s, height: 13 * s)
                context.fill(Path(ellipseIn: head), with: .color(SchoolBoard.ghostMark))
                var shoulders = Path()
                let left = 8 * s
                let top = 19.5 * s
                let w = 20 * s
                let h = 9.5 * s
                shoulders.move(to: CGPoint(x: left, y: top + h))
                shoulders.addCurve(
                    to: CGPoint(x: left + w / 2, y: top),
                    control1: CGPoint(x: left, y: top + h * 0.43),
                    control2: CGPoint(x: left + w * 0.225, y: top)
                )
                shoulders.addCurve(
                    to: CGPoint(x: left + w, y: top + h),
                    control1: CGPoint(x: left + w * 0.775, y: top),
                    control2: CGPoint(x: left + w, y: top + h * 0.43)
                )
                shoulders.closeSubpath()
                context.fill(shoulders, with: .color(SchoolBoard.ghostMark))
            }
            .frame(width: 36, height: 36)
        }
    }
}

private struct BackChevron: View {
    var body: some View {
        Canvas { context, size in
            let s = min(size.width, size.height) / 18
            var path = Path()
            path.move(to: CGPoint(x: (5.17 + 5.7 * 6.53 / 7) * s, y: (3.3 + 0.825 * 11.4 / 12) * s))
            path.addLine(to: CGPoint(x: (5.17 + 0.825 * 6.53 / 7) * s, y: (3.3 + 5.7 * 11.4 / 12) * s))
            path.addLine(to: CGPoint(x: (5.17 + 5.7 * 6.53 / 7) * s, y: (3.3 + 10.575 * 11.4 / 12) * s))
            context.stroke(
                path,
                with: .color(HomeTone.ink),
                style: StrokeStyle(lineWidth: 1.65 * 6.53 / 7 * s, lineCap: .round, lineJoin: .round)
            )
        }
    }
}

struct SchoolCrest: View {
    var side: CGFloat

    var body: some View {
        Canvas { context, size in
            let s = size.width / 48
            func box(_ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat) -> CGRect {
                CGRect(x: x * s, y: y * s, width: w * s, height: h * s)
            }
            let shield = box(10.5, 3.25, 27, 41.25)
            context.fill(
                shieldPath(shield),
                with: .linearGradient(
                    Gradient(colors: [
                        Color(red: 42 / 255, green: 51 / 255, blue: 72 / 255),
                        HomeTone.ink,
                    ]),
                    startPoint: CGPoint(x: shield.minX, y: shield.minY),
                    endPoint: CGPoint(x: shield.maxX, y: shield.maxY)
                )
            )
            let rim = box(11.3, 4.15, 25.4, 38.85)
            context.stroke(
                shieldPath(rim),
                with: .color(Color(red: 238 / 255, green: 242 / 255, blue: 255 / 255).opacity(0.9)),
                lineWidth: 2.2 * s
            )
            let star = box(14, 14, 20, 20)
            context.fill(
                starPath(star, [10, 0, 12.3, 7.7, 20, 10, 12.3, 12.3, 10, 20, 7.7, 12.3, 0, 10, 7.7, 7.7], 20, 20),
                with: .linearGradient(
                    Gradient(colors: [
                        Color(red: 248 / 255, green: 224 / 255, blue: 142 / 255),
                        Color(red: 230 / 255, green: 184 / 255, blue: 76 / 255),
                    ]),
                    startPoint: CGPoint(x: star.minX, y: star.minY),
                    endPoint: CGPoint(x: star.maxX, y: star.maxY)
                )
            )
            let glint = box(17.7, 17, 12.6, 14)
            context.fill(
                starPath(glint, [6.3, 0, 7.7, 4.9, 12.6, 7, 7.7, 9.1, 6.3, 14, 4.9, 9.1, 0, 7, 4.9, 4.9], 13, 14),
                with: .color(Color(red: 255 / 255, green: 246 / 255, blue: 200 / 255).opacity(0.55))
            )
        }
        .frame(width: side, height: side)
    }
}

private func shieldPath(_ rect: CGRect) -> Path {
    func x(_ v: CGFloat) -> CGFloat { rect.minX + v / 27 * rect.width }
    func y(_ v: CGFloat) -> CGFloat { rect.minY + v / 41.25 * rect.height }
    var path = Path()
    path.move(to: CGPoint(x: x(13.5), y: y(0)))
    path.addLine(to: CGPoint(x: x(26.25), y: y(5)))
    path.addCurve(to: CGPoint(x: x(27), y: y(7)), control1: CGPoint(x: x(27), y: y(5.75)), control2: CGPoint(x: x(27), y: y(7)))
    path.addCurve(to: CGPoint(x: x(13.5), y: y(41.25)), control1: CGPoint(x: x(27), y: y(16)), control2: CGPoint(x: x(23.75), y: y(27.5)))
    path.addCurve(to: CGPoint(x: x(0), y: y(7)), control1: CGPoint(x: x(3.25), y: y(27.5)), control2: CGPoint(x: x(0), y: y(16)))
    path.addCurve(to: CGPoint(x: x(0.75), y: y(5)), control1: CGPoint(x: x(0), y: y(5.75)), control2: CGPoint(x: x(0.75), y: y(5)))
    path.closeSubpath()
    return path
}

private func starPath(_ rect: CGRect, _ points: [CGFloat], _ vw: CGFloat, _ vh: CGFloat) -> Path {
    func x(_ v: CGFloat) -> CGFloat { rect.minX + v / vw * rect.width }
    func y(_ v: CGFloat) -> CGFloat { rect.minY + v / vh * rect.height }
    var path = Path()
    path.move(to: CGPoint(x: x(points[0]), y: y(points[1])))
    var index = 2
    while index < points.count {
        path.addLine(to: CGPoint(x: x(points[index]), y: y(points[index + 1])))
        index += 2
    }
    path.closeSubpath()
    return path
}
