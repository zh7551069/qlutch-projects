import Foundation

/// 连续刷题打卡（顶部资源芯片的火焰两态）。
/// 彩色火焰 = 连续 N 天打卡刷题；灰色火焰 = 连续 N 天没有刷题（可见值归 0）。
/// 服务端当前没有连胜字段，数据存本地：每次答题完成（check_in_feedback）记一天，
/// 同一天重复答题不重复累计，断更（最后打卡日早于昨天）归 0。
enum StreakRules {
    /// 打卡后落库的 (lastDay, count)。同一天重复打卡不加天，接着昨天则 +1，否则重新起 1。
    static func next(lastDay: String, count: Int, today: String) -> (day: String, count: Int) {
        if today == lastDay { return (lastDay, count) }
        if isNextDay(prev: lastDay, next: today) { return (today, count + 1) }
        return (today, 1)
    }

    /// 芯片显示值：保留到昨天为止的连胜；断了归 0。
    static func visible(lastDay: String, count: Int, today: String) -> Int {
        if lastDay.isEmpty { return 0 }
        if today == lastDay || isNextDay(prev: lastDay, next: today) { return count }
        return 0
    }

    static func isNextDay(prev: String, next: String) -> Bool {
        guard let date = formatter.date(from: prev) else { return false }
        guard let plus = Calendar.current.date(byAdding: .day, value: 1, to: date) else { return false }
        return formatter.string(from: plus) == next
    }

    static func today() -> String { formatter.string(from: Date()) }

    private static let formatter: DateFormatter = {
        let f = DateFormatter()
        f.dateFormat = "yyyy-MM-dd"
        f.locale = Foundation.Locale(identifier: "en_US_POSIX")
        return f
    }()
}

enum SavedStreak {
    static func read(accessToken: String) -> Int {
        guard !accessToken.isEmpty else { return 0 }
        let defaults = UserDefaults.standard
        return StreakRules.visible(
            lastDay: defaults.string(forKey: dayKey(accessToken)) ?? "",
            count: defaults.integer(forKey: daysKey(accessToken)),
            today: StreakRules.today()
        )
    }

    /// 答题完成（check_in_feedback）时调用：记录今天打卡并累计连胜。
    static func mark(accessToken: String) {
        guard !accessToken.isEmpty else { return }
        let defaults = UserDefaults.standard
        let (day, count) = StreakRules.next(
            lastDay: defaults.string(forKey: dayKey(accessToken)) ?? "",
            count: defaults.integer(forKey: daysKey(accessToken)),
            today: StreakRules.today()
        )
        defaults.set(day, forKey: dayKey(accessToken))
        defaults.set(count, forKey: daysKey(accessToken))
    }

    /// 两端本地各自存、互不同步；用稳定的 djb2 而不是 Swift hashValue（跨启动不稳定）。
    private static func dayKey(_ accessToken: String) -> String { "streak.\(djb2(accessToken)).day" }
    private static func daysKey(_ accessToken: String) -> String { "streak.\(djb2(accessToken)).days" }

    private static func djb2(_ value: String) -> UInt64 {
        var hash: UInt64 = 5381
        for byte in value.utf8 { hash = hash &* 33 &+ UInt64(byte) }
        return hash
    }
}
