import Foundation

enum Opponent { case zhou, zhe }
enum BoardSpan { case week, all }

struct BoardRow {
    let name: String
    let selfRow: Bool
    let ranked: Bool
}

struct Recommend {
    let name: String
    let since: String
    let art: String
}

struct LiveEvent {
    let name: String
    let whenLabel: String
    let title: String
    let mark: String
}

enum LiveArt {
    static let wordmark = "636d2bdaa114446d3b8f51b09ea76e1872269d8b"
    static let egg = "df051326c2faddcc9feffddec310493205e87b5c"
    static let coin = "39c2e44eaa789c72289aea0e185702ddc750a606"
    static let torch = "73c9951962f3f4335ad03efce038de51a15cf233"
    static let live = "bf95226a365a1b8d5e995f5a7b2bbff831ed46c1"
    static let star = "6b99d480b9c9b29896062819aadabcd898cb9164"
    static let selfPortrait = "2be5578652c8c9496c3c44d32b79a33e87edec8b"
    static let zhou = "377cadc1b63b9396a44dbb00b55a27be37eab6ae"
    static let zhe = "7881ab09ac0eb4f57c609ab06eb12d9aec8471a9"
    static let anan = "605ec41399513b3b98e3255dddff3823ae1739b2"
    static let chen = "05e19c94ff5550cf74ac87a40b2eae0d3f095d4a"
    static let su = "8d1153936716928e4c37be011f46b67f6ee8c710"
    static let he = "88d5ef02c41d56becdc2ba8e62ca102763c76c0a"
    static let lin = "82c82dca7b404c6e1fbaecac3b03c1d5474d7ca7"
    static let rank1 = "b97583abc5b790e1d92603f5c8ac32b4dff564cf"
    static let rank2 = "75cbf8b3364b2701a0feba03deb1e4789b2bc61c"
    static let rank3 = "324f25ebe1da59023e4673fd8fbd5fd999c27084"
    static let league = "db5b031e4f6b4f50374a9fdcbc3edd2837e6d38d"
    static let reactions = [
        "fe0353d1bbba4b1d56d5f01414a80bdeb0f1a8a7",
        "26f21c5dae331c69acabbe21ada586210ebf6f1b",
        "902136a9e18a3143e2e1f7e61f2384610e0af77e",
        "6cb7e852d4a6234c2523a0aa3545ed509c7d7f72",
        "00b65c912a50ffa97169fafb4f40c9290ee2b985",
        "2cba1926614370295675e6cf4627f8d82f96ba6e",
    ]
}

enum LiveHomeRules {
    static let experience = 0
    static let onlineDemo = "1,284 位网友在线"
    static let startChallenge = "发起线上挑战"
    static let acceptInvite = "接受邀约"
    static let emptyStudyTitle = "和好友一起学"
    static let emptyStudySub = "一起学习，一起进步"
    static let createGroup = "创建学习组"
    static let demoGroupName = "数学"
    static let demoGroupSub = "还没有消息"
    static let league = "新芽联赛"
    static let leagueRemain = "剩余 6 天"
    static let boardTitle = "好友战绩榜"
    static let week = "周"
    static let allTime = "全时"

    static func experienceText() -> String { "\(experience) 经验" }
    static func eggText() -> String { "" }
    static func cooldownText() -> String { "" }
    static func coinsText(_ coins: Int?) -> String {
        guard let coins, coins >= 0 else { return "" }
        return "\(coins)"
    }
    static func scoreText() -> String { "" }

    static func nextOpponent(_ current: Opponent) -> Opponent {
        current == .zhou ? .zhe : .zhou
    }

    static func opponentName(_ opponent: Opponent) -> String {
        opponent == .zhou ? "小周" : "阿哲"
    }

    static func opponentArt(_ opponent: Opponent) -> String {
        opponent == .zhou ? LiveArt.zhou : LiveArt.zhe
    }

    static func board(_ span: BoardSpan) -> [BoardRow] {
        switch span {
        case .week:
            return [
                BoardRow(name: "我", selfRow: true, ranked: true),
                BoardRow(name: "林小夏", selfRow: false, ranked: true),
                BoardRow(name: "小周", selfRow: false, ranked: true),
                BoardRow(name: "陈默", selfRow: false, ranked: false),
            ]
        case .all:
            return [
                BoardRow(name: "林小夏", selfRow: false, ranked: true),
                BoardRow(name: "我", selfRow: true, ranked: true),
                BoardRow(name: "小周", selfRow: false, ranked: true),
                BoardRow(name: "阿哲", selfRow: false, ranked: false),
            ]
        }
    }

    static func rankArt(_ index: Int) -> String? {
        switch index {
        case 0: return LiveArt.rank1
        case 1: return LiveArt.rank2
        case 2: return LiveArt.rank3
        default: return nil
        }
    }

    static func portrait(_ name: String) -> String {
        switch name {
        case "我": return LiveArt.selfPortrait
        case "林小夏": return LiveArt.lin
        case "小周": return LiveArt.zhou
        case "阿哲": return LiveArt.zhe
        case "陈默": return LiveArt.chen
        case "苏秋": return LiveArt.su
        case "何南": return LiveArt.he
        case "阿南": return LiveArt.anan
        default: return LiveArt.selfPortrait
        }
    }

    static let recommends = [
        Recommend(name: "陈默", since: "注册 4 年", art: LiveArt.chen),
        Recommend(name: "苏秋", since: "注册 8 个月", art: LiveArt.su),
        Recommend(name: "何南", since: "注册 2 年", art: LiveArt.he),
    ]

    static let events = [
        LiveEvent(name: "我", whenLabel: "昨天", title: "升到 6 级！", mark: "6"),
        LiveEvent(name: "我", whenLabel: "昨天", title: "连续学习 2 天！", mark: ""),
        LiveEvent(name: "我", whenLabel: "", title: "升到 5 级！", mark: "5"),
        LiveEvent(name: "阿哲", whenLabel: "10 天前", title: "连续学习 1 天！", mark: ""),
    ]

    static func localLikeCount(_ expanded: Bool) -> String { expanded ? "1" : "" }
}
