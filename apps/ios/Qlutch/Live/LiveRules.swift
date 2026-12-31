import Foundation

enum LiveRules {
    static let noPack = "请先去创建知识包"
    static let badCode = "游戏码不正确"
    static let roomFull = "房间已满"
    static let alreadyStarted = "竞速答题已开始，下次再来"
    static let aborted = "只剩你一人，本次竞速已结束"
    static let network = "网络异常、请重试"

    static func toastForCode(_ code: String, fallback: String = network) -> String {
        switch code {
        case "LIVE_TOPIC_GEN_FAILED": return "题目生成失败，请重试"
        case "LIVE_NO_PACK": return noPack
        case "LIVE_BAD_CODE": return badCode
        case "LIVE_ROOM_FULL": return roomFull
        case "LIVE_ALREADY_STARTED": return alreadyStarted
        case "LIVE_ABORTED": return aborted
        case "LIVE_NEED_OPPONENT": return "需要至少一名其他在线玩家"
        case "LIVE_NOT_HOST": return "只有房主可以开始"
        default: return fallback.isEmpty ? network : fallback
        }
    }

    static func canStart(onlineOthers: Int, isHost: Bool) -> Bool { isHost && onlineOthers >= 1 }

    static func onlineOthers(players: [LivePlayer], selfId: String) -> Int {
        players.filter { $0.userId != selfId && $0.online }.count
    }

    static func clampQuestionCount(_ n: Int) -> Int { min(20, max(5, n)) }

    static func remainingMs(deadlineMs: Int64, serverTimeMs: Int64, nowMs: Int64) -> Int64 {
        guard deadlineMs > 0 else { return 0 }
        let skew = nowMs - serverTimeMs
        return max(0, deadlineMs + skew - nowMs)
    }

    static func hasOwnedPack(count: Int?, catalogReady: Bool) -> PackGateResult {
        if !catalogReady { return .notReady }
        guard let count else { return .notReady }
        return count <= 0 ? .none : .ok
    }

    static func shuffleIndices(count: Int, seed: Int64) -> [Int] {
        var idx = Array(0..<count)
        var s = seed
        if count <= 1 { return idx }
        for i in stride(from: count - 1, through: 1, by: -1) {
            s = (s &* 1103515245 &+ 12345) & 0x7fffffff
            let j = Int(s % Int64(i + 1))
            idx.swapAt(i, j)
        }
        return idx
    }
    static func movingTargetSeed(base: Int64, tick: Int64, phase: String, answered: Bool) -> Int64 {
        if base == 0 { return 0 }
        if phase == "question" && !answered {
            return base &+ tick
        }
        return base
    }
}


enum PackGateResult { case ok, none, notReady }
