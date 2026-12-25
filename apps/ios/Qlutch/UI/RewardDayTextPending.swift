import Foundation

/// 本机未确认的「天数正文已展示」副本。
/// 只用于确认重试和确认到达前；正式记录在服务端。
/// 同时绑定账号键（本次登录 storageKey）和出现时的 UTC 练习日。
enum RewardDayTextPending {
    private static let prefix = "qlutch.reward.day.text.pending."

    static func has(accountKey: String, practiceDay: String) -> Bool {
        guard !accountKey.isEmpty, !practiceDay.isEmpty else { return false }
        return pendingDay(accountKey: accountKey) == practiceDay
    }

    static func pendingDay(accountKey: String) -> String {
        guard !accountKey.isEmpty else { return "" }
        return UserDefaults.standard.string(forKey: key(accountKey)) ?? ""
    }

    static func save(accountKey: String, practiceDay: String) {
        guard !accountKey.isEmpty, !practiceDay.isEmpty else { return }
        UserDefaults.standard.set(practiceDay, forKey: key(accountKey))
    }

    static func clear(accountKey: String, practiceDay: String) {
        guard !accountKey.isEmpty else { return }
        let defaults = UserDefaults.standard
        let k = key(accountKey)
        if defaults.string(forKey: k) == practiceDay {
            defaults.removeObject(forKey: k)
        }
    }

    /// 两端本地各自存；用稳定的 djb2，避免 Swift hashValue 跨启动变化。
    private static func key(_ accountKey: String) -> String {
        "\(prefix)\(djb2(accountKey))"
    }

    private static func djb2(_ value: String) -> UInt64 {
        var hash: UInt64 = 5381
        for byte in value.utf8 { hash = hash &* 33 &+ UInt64(byte) }
        return hash
    }
}
