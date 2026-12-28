import SwiftUI

enum PublicRewardHeaderTheme {
    case yellow
    case red
    case plain
}

struct PublicRewardCardSpec: Equatable {
    var iconAsset: String
    var dayLabel: String
    var xpDelta: Int
    var coinsDelta: Int
    var showYellowChip: Bool = false
    var headerVisible: Bool = false
    var headerTitle: String = ""
    var headerTheme: PublicRewardHeaderTheme? = nil
    /// 连对卡红色页头上的靶心倍率胶囊文案（如 1.5x / 2x）；空则不显示，页头沿用原样式。
    var multiplierLabel: String = ""
}

enum PublicRewardCardFactory {
    /// 连命中档：3/5/10/15/20/25/30/35。不再包含 2 连。
    static func comboBreakpoint(_ combo: Int) -> Bool {
        switch combo {
        case 3, 5, 10, 15, 20, 25, 30, 35: return true
        default: return false
        }
    }

    static func comboMultiplierLabel(_ combo: Int) -> String? {
        if combo >= 35 { return "5x" }
        if combo >= 30 { return "4.5x" }
        if combo >= 25 { return "4x" }
        if combo >= 20 { return "3.5x" }
        if combo >= 15 { return "3x" }
        if combo >= 10 { return "2.5x" }
        if combo >= 5 { return "2x" }
        if combo >= 3 { return "1.5x" }
        return nil
    }

    private static func comboIcon(_ combo: Int) -> String {
        combo <= 10 ? "PracticeRun/octopus.png" : "PracticeRun/demon.png"
    }

    private static func streakIcon(_ streakDayCount: Int?) -> String {
        (streakDayCount ?? 0) >= 2 ? "PracticeRun/whale.png" : "PracticeRun/chick.png"
    }

    private static func streakDayLabel(_ streakDayCount: Int?) -> String {
        if let n = streakDayCount, n >= 2 { return "+\(n) 天" }
        return "+1 天"
    }

    private static func streakHeaderTitle(_ streakDayCount: Int?) -> String {
        (streakDayCount ?? 0) >= 2 ? "连续打卡" : "今日打卡"
    }

    static func fromPracticeSignals(
        combo: Int,
        yellowDropped: Bool,
        checkIn: Bool,
        eggDropped: Bool = false,
        xpDelta: Int,
        coinsDelta: Int,
        streakDayCount: Int?,
        dayTextAlreadyShown: Bool = false
    ) -> PublicRewardCardSpec? {
        let showEgg = eggDropped
        let showCombo = !showEgg && comboBreakpoint(combo)
        // 调用方只在答对时调用。没有今日蛋、也没有连命中档时，普通答对出小鸡或小蓝鲸。
        // 黄心只决定叠层和页头，不决定是否出打卡卡。
        let showCheckIn = !showEgg && !showCombo
        guard showEgg || showCombo || showCheckIn else { return nil }

        let headerTheme: PublicRewardHeaderTheme? = {
            if yellowDropped { return .yellow }
            if showCombo { return .red }
            if showEgg { return .plain }
            return nil
        }()
        let multiplier = showCombo ? (comboMultiplierLabel(combo) ?? "") : ""

        if showEgg {
            return PublicRewardCardSpec(
                iconAsset: "PracticeRun/dino-egg.png",
                dayLabel: "+1 颗",
                xpDelta: xpDelta,
                coinsDelta: coinsDelta,
                showYellowChip: yellowDropped,
                headerVisible: true,
                headerTitle: "今日蛋",
                headerTheme: headerTheme ?? .plain,
                multiplierLabel: ""
            )
        }
        if showCombo {
            return PublicRewardCardSpec(
                iconAsset: comboIcon(combo),
                dayLabel: "",
                xpDelta: xpDelta,
                coinsDelta: coinsDelta,
                showYellowChip: yellowDropped,
                headerVisible: true,
                headerTitle: "\(combo)连命中",
                headerTheme: headerTheme ?? .red,
                multiplierLabel: multiplier
            )
        }
        return PublicRewardCardSpec(
            iconAsset: streakIcon(streakDayCount),
            dayLabel: dayTextAlreadyShown ? "回答正确" : streakDayLabel(streakDayCount),
            xpDelta: xpDelta,
            coinsDelta: coinsDelta,
            showYellowChip: yellowDropped,
            headerVisible: yellowDropped,
            headerTitle: yellowDropped ? streakHeaderTitle(streakDayCount) : "",
            headerTheme: headerTheme,
            multiplierLabel: ""
        )
    }
}

struct PublicRewardCardOverlay: View {
    let spec: PublicRewardCardSpec
    let reduceMotion: Bool
    let onFinished: () -> Void
    @State private var phase = 0
    @State private var playSpray = false

    var body: some View {
        GeometryReader { geo in
            let scale = min(geo.size.width, 430) / 390
            let comboHeader = spec.headerVisible && spec.headerTheme != nil && !spec.multiplierLabel.isEmpty
            ZStack {
                if playSpray, let theme = spec.headerVisible ? spec.headerTheme : nil {
                    PublicRewardSpray(theme: theme) {
                        playSpray = false
                    }
                }
                if comboHeader {
                    // Bridge：红色页头 326×180 r24；title 距上边缘 14；倍率胶囊与白卡间距须等于该值。
                    // 胶囊 top 45、高约 24 → 底边 69；白卡 top = 69 + 14 = 83。
                    ZStack(alignment: .top) {
                        ZStack(alignment: .top) {
                            RoundedRectangle(cornerRadius: 24 * scale, style: .continuous)
                                .fill(spec.headerTheme == .yellow
                                      ? Color(red: 254/255, green: 198/255, blue: 50/255)
                                      : Color(red: 1, green: 92/255, blue: 92/255))
                                .frame(width: 326 * scale, height: 180 * scale)
                            Text(spec.headerTitle)
                                .font(qlutchFont("NotoSansSC-SemiBold", 22 * scale).weight(.bold))
                                .foregroundStyle(spec.headerTheme == .yellow
                                                 ? Color(red: 17/255, green: 24/255, blue: 39/255)
                                                 : Color.white)
                                .padding(.top, 14 * scale)
                        }
                        PublicRewardCardBody(
                            artName: spec.iconAsset,
                            dayLabel: spec.dayLabel,
                            xpDelta: spec.xpDelta,
                            coinsDelta: spec.coinsDelta,
                            showYellowChip: spec.showYellowChip,
                            scale: scale,
                            cardWidth: 326,
                            cornerRadius: 20,
                            bordered: true
                        )
                        .padding(.top, 83 * scale)
                        HStack(spacing: 6 * scale) {
                            if let badge = loadAssetImage("practice/target-badge.png") {
                                Image(uiImage: badge)
                                    .resizable()
                                    .scaledToFit()
                                    .frame(width: 16 * scale, height: 16 * scale)
                            }
                            Text(spec.multiplierLabel)
                                .font(qlutchFont("NotoSansSC-SemiBold", 13 * scale).weight(.bold))
                                .foregroundStyle(Color(red: 239/255, green: 68/255, blue: 68/255))
                        }
                        .padding(.horizontal, 10 * scale)
                        .padding(.vertical, 4 * scale)
                        .background(QlutchDarkTheme.surface(Color.white), in: Capsule())
                        .padding(.top, 45 * scale)
                    }
                    .offset(y: phase == 0 ? 36 : (phase == 2 ? -28 : 0))
                    .opacity(phase == 2 ? 0 : 1)
                } else {
                VStack(spacing: 0) {
                    if spec.headerVisible, let theme = spec.headerTheme {
                        ZStack(alignment: .top) {
                            RoundedRectangle(cornerRadius: 24 * scale, style: .continuous)
                                .fill(theme == .yellow
                                      ? Color(red: 254/255, green: 198/255, blue: 50/255)
                                      : (theme == .plain
                                         ? Color(red: 226/255, green: 232/255, blue: 240/255)
                                         : Color(red: 1, green: 90/255, blue: 90/255)))
                                .frame(width: 318 * scale, height: 56 * scale)
                            Text(spec.headerTitle)
                                .font(qlutchFont("NotoSansSC-SemiBold", 18 * scale))
                                .foregroundStyle(QlutchDarkTheme.ink(Color(red: 17/255, green: 24/255, blue: 39/255)))
                                .multilineTextAlignment(.center)
                                .frame(width: 318 * scale, height: 44 * scale, alignment: .center)
                        }
                    }
                    PublicRewardCardBody(
                        artName: spec.iconAsset,
                        dayLabel: spec.dayLabel,
                        xpDelta: spec.xpDelta,
                        coinsDelta: spec.coinsDelta,
                        showYellowChip: spec.showYellowChip,
                        scale: scale
                    )
                    .padding(.top, spec.headerVisible ? -(12 * scale) : 0)
                }
                .offset(y: phase == 0 ? 36 : (phase == 2 ? -28 : 0))
                .opacity(phase == 2 ? 0 : 1)
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .task(id: spec) {
            phase = 0
            playSpray = false
            try? await Task.sleep(nanoseconds: reduceMotion ? 40_000_000 : 200_000_000)
            phase = 1
            if spec.headerVisible, let theme = spec.headerTheme, theme == .yellow || theme == .red {
                if reduceMotion {
                    // skip spray
                } else {
                    playSpray = true
                    // 等抛洒播完（与 Android sprayDone 对齐），再停顿
                    while playSpray {
                        try? await Task.sleep(nanoseconds: 16_000_000)
                    }
                }
                let wait: UInt64 = reduceMotion ? 120_000_000 : (spec.headerTheme == .red ? 1_000_000_000 : 600_000_000)
                try? await Task.sleep(nanoseconds: wait)
            } else {
                try? await Task.sleep(nanoseconds: reduceMotion ? 120_000_000 : 600_000_000)
            }
            phase = 2
            try? await Task.sleep(nanoseconds: reduceMotion ? 40_000_000 : 160_000_000)
            onFinished()
        }
        .animation(.easeInOut(duration: reduceMotion ? 0.04 : 0.2), value: phase)
    }
}

/// 小鸡或小蓝鲸插画。今日蛋和连命中不是这两张。
func isStreakRewardArt(_ iconAsset: String) -> Bool {
    let name = iconAsset.split(separator: "/").last.map(String.init) ?? iconAsset
    return name == "chick.png" || name == "whale.png"
}

/// 插画槽高度。槽底到下一行的布局间距收进这个高度，使可见插画底部到正文的空白接近附件1。
/// 只裁插画框底部的白边，不改插画文件。未知素材保持原来的 148 + 8。
func rewardArtSlotHeight(_ iconAsset: String) -> CGFloat {
    let name = iconAsset.split(separator: "/").last.map(String.init) ?? iconAsset
    let visibleBottom: CGFloat
    switch name {
    case "chick.png": visibleBottom = 122.1
    case "whale.png": visibleBottom = 105.24
    case "dino-egg.png": visibleBottom = 140.2
    case "octopus.png": visibleBottom = 125.6
    case "demon.png": visibleBottom = 148
    default: return 156
    }
    return visibleBottom + 6
}

private struct PublicRewardCardBody: View {
    let artName: String
    let dayLabel: String
    let xpDelta: Int
    let coinsDelta: Int
    let showYellowChip: Bool
    let scale: CGFloat
    var cardWidth: CGFloat = 318
    var cornerRadius: CGFloat = 18
    var bordered: Bool = false

    var body: some View {
        let streakCard = isStreakRewardArt(artName)
        let artSlotHeight = rewardArtSlotHeight(artName)
        VStack(spacing: 0) {
            if let ui = UIImage(named: artName) ?? loadAssetImage(artName) {
                Image(uiImage: ui)
                    .resizable()
                    .scaledToFit()
                    .frame(width: 148 * scale, height: 148 * scale)
                    .frame(width: 148 * scale, height: artSlotHeight * scale, alignment: .top)
                    .clipped()
            }
            if !dayLabel.isEmpty {
                Text(dayLabel)
                    .font(qlutchFont("NotoSansSC-SemiBold", 28 * scale))
                    .foregroundStyle(QlutchDarkTheme.ink(Color(red: 15/255, green: 23/255, blue: 42/255)))
                Spacer().frame(height: 13 * scale)
            }
            HStack(spacing: 8 * scale) {
                if xpDelta != 0 {
                    chip("+" + String(xpDelta) + " 经验", Color(red: 220/255, green: 245/255, blue: 236/255), scale)
                }
                if coinsDelta != 0 {
                    chip("+" + String(coinsDelta) + " 金币", Color(red: 1, green: 246/255, blue: 219/255), scale)
                }
                if showYellowChip {
                    chip("+1 黄心", Color(red: 1, green: 236/255, blue: 242/255), scale)
                }
            }
        }
        .padding(14 * scale)
        .frame(width: cardWidth * scale)
        .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: cornerRadius * scale, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: cornerRadius * scale, style: .continuous)
                .strokeBorder(borderColor(streakCard: streakCard), lineWidth: (streakCard || bordered) ? 1 * scale : 0)
        )
        .shadow(
            color: streakCard ? Color.black.opacity(0.10) : Color.clear,
            radius: streakCard ? 8 * scale : 0,
            x: 0,
            y: streakCard ? 3 * scale : 0
        )
    }

    private func borderColor(streakCard: Bool) -> Color {
        if streakCard {
            return Color(red: 236/255, green: 236/255, blue: 236/255)
        }
        if bordered {
            return Color(red: 224/255, green: 229/255, blue: 242/255)
        }
        return Color.clear
    }

    private func chip(_ text: String, _ bg: Color, _ scale: CGFloat) -> some View {
        Text(text)
            .font(qlutchFont("NotoSansSC-SemiBold", 13 * scale))
            .foregroundStyle(QlutchDarkTheme.ink(Color(red: 15/255, green: 23/255, blue: 42/255)))
            .padding(.horizontal, 12 * scale)
            .padding(.vertical, 6 * scale)
            .background(bg, in: Capsule())
    }
}

private struct PublicRewardSpray: View {
    let theme: PublicRewardHeaderTheme
    let onFinished: () -> Void
    @State private var index = 0
    // 25 帧 390×844 全屏序列只在后台加载解码一次；原先在 body 内每次求值都在主线程读盘解码，
    // index 每 40ms 变化就重来一遍，连对奖励出现时会明显卡顿。
    @State private var frames: [UIImage] = []
    @State private var framesLoaded = false

    var body: some View {
        let folder = theme == .yellow ? "practice/motions/yellow-heart" : "practice/motions/bullseye"
        // 靶心/黄心抛洒帧为 390×844 全屏序列；收进 220 方框会被卡片挡住且几乎看不见。
        Group {
            if frames.indices.contains(index) {
                Image(uiImage: frames[index])
                    .resizable()
                    .scaledToFill()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .clipped()
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .task {
            if !framesLoaded {
                let loaded = await Task.detached(priority: .userInitiated) {
                    (1...25).compactMap { i -> UIImage? in
                        guard let image = loadAssetImage(String(format: "%@/f-%02d.png", folder, i)) else { return nil }
                        return image.preparingForDisplay() ?? image
                    }
                }.value
                frames = loaded
                framesLoaded = true
            }
            guard !frames.isEmpty else { onFinished(); return }
            while index < frames.count - 1 {
                try? await Task.sleep(nanoseconds: 40_000_000)
                index += 1
            }
            try? await Task.sleep(nanoseconds: 40_000_000)
            onFinished()
        }
    }
}

private func loadAssetImage(_ path: String) -> UIImage? {
    // Android 资源名 "practice/..." 在 iOS 以文件夹引用打进 PracticeRun/。
    var candidates = [path]
    if path.hasPrefix("practice/") {
        candidates.append("PracticeRun/" + path.dropFirst("practice/".count))
    }
    for candidate in candidates {
        let url = Bundle.main.bundleURL.appendingPathComponent(candidate)
        if let data = try? Data(contentsOf: url) { return UIImage(data: data) }
        // Android-style assets copied into bundle resources
        if let alt = Bundle.main.resourceURL?.appendingPathComponent(candidate),
           let data = try? Data(contentsOf: alt) { return UIImage(data: data) }
        if let named = UIImage(named: candidate) { return named }
    }
    return nil
}
