import Foundation

/// Pure calendar / reminder helpers for streak UI (Sunday-start week, lavender segments).
enum StreakCalendarLayout {
    static let weekdayLabelsSundayFirst = ["日", "一", "二", "三", "四", "五", "六"]

    static func isConnectedKind(_ kind: String) -> Bool {
        kind == "streak" || kind == "freeze" || kind == "repair"
    }

    /// Sunday = 0 … Saturday = 6. Foundation weekday: Sunday = 1.
    static func sundayIndex(weekday: Int) -> Int { (weekday - 1 + 7) % 7 }

    static func monthCells(dayKeys: [String]) -> [String?] {
        guard let firstKey = dayKeys.first else { return [] }
        let formatter = DateFormatter()
        formatter.calendar = Calendar(identifier: .gregorian)
        formatter.locale = Foundation.Locale(identifier: "en_US_POSIX")
        formatter.timeZone = TimeZone(secondsFromGMT: 0)
        formatter.dateFormat = "yyyy-MM-dd"
        guard let first = formatter.date(from: firstKey) else { return dayKeys.map { Optional($0) } }
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = TimeZone(secondsFromGMT: 0)!
        let weekday = cal.component(.weekday, from: first)
        let startPad = sundayIndex(weekday: weekday)
        var leading: [String] = []
        if startPad > 0 {
            for i in stride(from: startPad, through: 1, by: -1) {
                if let d = cal.date(byAdding: .day, value: -i, to: first) {
                    leading.append(formatter.string(from: d))
                }
            }
        }
        let raw: [String?] = leading.map { Optional($0) } + dayKeys.map { Optional($0) }
        let trailing = (7 - (raw.count % 7)) % 7
        return raw + Array(repeating: nil, count: trailing)
    }

    static func rowSegments(kindsInRow: [String?]) -> [Range<Int>] {
        var segments: [Range<Int>] = []
        var start = -1
        for i in kindsInRow.indices {
            let connected = kindsInRow[i].map(isConnectedKind) ?? false
            if connected {
                if start < 0 { start = i }
            } else if start >= 0 {
                segments.append(start..<i)
                start = -1
            }
        }
        if start >= 0 { segments.append(start..<kindsInRow.count) }
        return segments
    }

    static func monthRowSegments(dayKeys: [String], kindByDay: [String: String]) -> [[Range<Int>]] {
        let cells = monthCells(dayKeys: dayKeys)
        return stride(from: 0, to: cells.count, by: 7).map { start in
            let row = Array(cells[start..<min(start + 7, cells.count)])
            return rowSegments(kindsInRow: row.map { key in key.flatMap { kindByDay[$0] } })
        }
    }

    static func utcWeekDays(days: [StreakDayItem], practiceDay: String) -> [StreakDayItem] {
        let formatter = DateFormatter()
        formatter.calendar = Calendar(identifier: .gregorian)
        formatter.locale = Foundation.Locale(identifier: "en_US_POSIX")
        formatter.timeZone = TimeZone(secondsFromGMT: 0)
        formatter.dateFormat = "yyyy-MM-dd"
        guard let practice = formatter.date(from: practiceDay) else {
            return Array(days.suffix(7))
        }
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = TimeZone(secondsFromGMT: 0)!
        let weekday = cal.component(.weekday, from: practice)
        let sunOffset = sundayIndex(weekday: weekday)
        guard let sunday = cal.date(byAdding: .day, value: -sunOffset, to: practice) else {
            return Array(days.suffix(7))
        }
        let byDay = Dictionary(uniqueKeysWithValues: days.map { ($0.day, $0) })
        return (0..<7).map { offset in
            let d = cal.date(byAdding: .day, value: offset, to: sunday)!
            let key = formatter.string(from: d)
            return byDay[key] ?? StreakDayItem(day: key, kind: "none", tier: "", questions: 0)
        }
    }

    static func shouldShowReminder(snapshot: StreakSnapshot?, roundId: String) -> Bool {
        guard let snapshot else { return false }
        if snapshot.pendingUpgradeTier.isEmpty { return false }
        return snapshot.pendingUpgradeRoundId.isEmpty || snapshot.pendingUpgradeRoundId == roundId
    }

    static func leaveToHome(fromCourse: Bool) -> Bool { fromCourse }
}

