
import Foundation
import SwiftUI
import AVFoundation
import AudioToolbox

enum EggCrackTier { case intact, light, heavy, heaviest, broken }

enum EggHatchRules {
    static let step: CGFloat = 1.0 / 3.0
    static let idleBeforeRetreatMs: UInt64 = 1_000_000_000
    static let retreatPerSecond: CGFloat = 1.0 / 3.0

    static func clamp(_ p: CGFloat) -> CGFloat { min(1, max(0, p)) }
    static func afterTap(_ p: CGFloat) -> CGFloat { clamp(p + step) }

    static func tier(_ progress: CGFloat) -> EggCrackTier {
        if progress <= 0 { return .intact }
        if progress <= step { return .light }
        if progress <= step * 2 { return .heavy }
        if progress < 1 { return .heaviest }
        return .broken
    }

    static func eggAsset(_ tier: EggCrackTier) -> String {
        switch tier {
        case .intact: return "egg-intact"
        case .light: return "egg-crack-1"
        case .heavy: return "egg-crack-2"
        case .heaviest, .broken: return "egg-crack-3"
        }
    }

    static func advanceSound(from: EggCrackTier, to: EggCrackTier) -> String? {
        if to == .broken { return "egg-break-100" }
        if from == to { return "egg-tap" }
        switch to {
        case .light: return "egg-crack-1-light"
        case .heavy: return "egg-crack-2-heavy"
        case .heaviest: return "egg-crack-3-heaviest"
        default: return "egg-tap"
        }
    }

    static func stepbackSound(from: EggCrackTier, to: EggCrackTier) -> String? {
        if from == .heaviest && to == .heavy { return "egg-stepback-3to2" }
        if from == .heavy && to == .light { return "egg-stepback-2to1" }
        if from == .light && to == .intact { return "egg-stepback-1to0" }
        return nil
    }
}

struct MonsterItem: Identifiable, Equatable {
    let id: Int
    let nameZh: String
    let assetKey: String
    let bonusKind: String
    let bonusText: String
    var rarity: String = "common"
    var owned: Bool = false
    var level: Int = 1
}

enum MonsterCatalog {
    private static let names: [(String, String)] = [
        ("01-xiaoshizi", "小狮仔"), ("02-xiaohuzi", "小虎仔"), ("03-xiongmaotuanzi", "熊猫团子"),
        ("04-xiaoxiangbao", "小象宝"), ("05-changjingzai", "长颈仔"), ("06-xiaobanma", "小斑马"),
        ("07-qiqi", "企企"), ("08-xiaohouzi", "小猴子"), ("09-hehema", "河河马"),
        ("10-huolieniao", "火烈鸟"), ("11-xiaobaitu", "小白兔"), ("12-xiaochihu", "小赤狐"),
        ("13-zongxiongzai", "棕熊仔"), ("14-xiaohuanxiong", "小浣熊"), ("15-xiaociwei", "小刺猬"),
        ("16-kejiquan", "柯基犬"), ("17-xiaojumao", "小橘猫"), ("18-xiaomianyang", "小绵羊"),
        ("19-meihualu", "梅花鹿"), ("20-fenzhuzai", "粉猪仔"), ("21-kaolazai", "考拉仔"),
        ("22-xiaodaiishu", "小袋鼠"), ("23-xiaomaotouying", "小猫头鹰"), ("24-xiaohuangya", "小黄鸭"),
        ("25-caihongying", "彩虹鹦"), ("26-xiaohaitun", "小海豚"), ("27-xiaohaigui", "小海龟"),
        ("28-xiaohaibao", "小海豹"), ("29-xiaoxujing", "小须鲸"), ("30-xiaozhangyu", "小章鱼"),
    ]

    static func all() -> [MonsterItem] {
        names.enumerated().map { i, pair in
            let id = i + 1
            let streak = id % 2 == 0
            return MonsterItem(
                id: id,
                nameZh: pair.1,
                assetKey: pair.0,
                bonusKind: streak ? "streak_xp" : "xp_bonus",
                bonusText: streak ? "+2% 连胜 XP" : "+2% XP 加成"
            )
        }
    }
}

enum EggSound {
    private nonisolated(unsafe) static var players: [String: AVAudioPlayer] = [:]
    private nonisolated(unsafe) static var retreat: AVAudioPlayer?

    static func ensure() {
        if !players.isEmpty { return }
        let names = [
            "egg-enter", "egg-tap", "egg-crack-1-light", "egg-crack-2-heavy", "egg-crack-3-heaviest",
            "egg-ring-retreat", "egg-stepback-3to2", "egg-stepback-2to1", "egg-stepback-1to0",
            "egg-break-100", "egg-reveal", "egg-collect", "ui-tap", "ui-switch",
        ]
        for name in names {
            if let url = Bundle.main.url(forResource: name, withExtension: "wav", subdirectory: "PracticeRun/audios/egg") {
                players[name] = try? AVAudioPlayer(contentsOf: url)
                players[name]?.prepareToPlay()
            }
        }
        try? AVAudioSession.sharedInstance().setCategory(.ambient, options: [.mixWithOthers])
        try? AVAudioSession.sharedInstance().setActive(true)
    }

    static func muted() -> Bool {
        // 系统静音开关：用 ringer 检测不可靠；用输出音量 0 近似
        AVAudioSession.sharedInstance().outputVolume <= 0.001
    }

    static func play(_ name: String) {
        if muted() { return }
        ensure()
        if name != "egg-ring-retreat" {
            for (key, player) in players where key != name {
                if player.isPlaying { player.stop(); player.currentTime = 0 }
            }
            retreat?.stop()
        }
        players[name]?.currentTime = 0
        players[name]?.play()
        if name == "egg-ring-retreat" { retreat = players[name] }
    }

    static func stopRetreat() {
        retreat?.stop()
        retreat?.currentTime = 0
    }
}
