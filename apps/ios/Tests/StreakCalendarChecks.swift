import Foundation

struct StreakDayItem {
    let day: String
    let kind: String
    let tier: String
    let questions: Int
}
struct StreakUpgradeCard {
    let visible: Bool
    let currentTier: String
    let nextTier: String
    let nextTierMin: Int
    let questionsToday: Int
    let questionsToNext: Int
    let progress: Double
    let isMax: Bool
}
struct StreakSnapshot {
    let practiceDay: String
    let streakCount: Int
    let currentTier: String
    let questionsToday: Int
    let freezeInventory: Int
    let repairInventory: Int
    let pendingUpgradeTier: String
    let pendingUpgradeRoundId: String
    let streakBrokenPending: Bool
    let month: String
    let days: [StreakDayItem]
    let upgradeCard: StreakUpgradeCard
}

enum StreakCalendarChecks {
    static func run() -> [String] {
        var fails: [String] = []
        if StreakCalendarLayout.weekdayLabelsSundayFirst != ["日", "一", "二", "三", "四", "五", "六"] {
            fails.append("labels")
        }
        let days = (1...31).map { String(format: "2026-12-%02d", $0) }
        let cells = StreakCalendarLayout.monthCells(dayKeys: days)
        if cells[0] != "2026-11-29" || cells[1] != "2026-11-30" || cells[2] != "2026-12-01" {
            fails.append("pad-sunday-start")
        }
        if cells.count % 7 != 0 { fails.append("grid-mod7") }

        let segs = StreakCalendarLayout.rowSegments(kindsInRow: ["streak", "freeze", "repair", "none", "streak", nil, nil])
        if segs != [0..<3, 4..<5] { fails.append("segments") }
        if StreakCalendarLayout.rowSegments(kindsInRow: ["none", "none", "none", "streak", "none", "none", "none"]) != [3..<4] {
            fails.append("single")
        }

        var kindByDay = Dictionary(uniqueKeysWithValues: days.map { ($0, "none") })
        for d in ["2026-12-05", "2026-12-06", "2026-12-07", "2026-12-08", "2026-12-09"] { kindByDay[d] = "streak" }
        let rows = StreakCalendarLayout.monthRowSegments(dayKeys: Array(days.prefix(14)), kindByDay: kindByDay)
        if rows[0] != [6..<7] { fails.append("cross-week-row0") }
        if rows[1] != [0..<4] { fails.append("cross-week-row1") }

        let card = StreakUpgradeCard(visible: false, currentTier: "", nextTier: "", nextTierMin: 0, questionsToday: 0, questionsToNext: 0, progress: 0, isMax: false)
        let base = StreakSnapshot(
            practiceDay: "2026-12-26", streakCount: 3, currentTier: "gold", questionsToday: 5,
            freezeInventory: 1, repairInventory: 0, pendingUpgradeTier: "gold", pendingUpgradeRoundId: "r1",
            streakBrokenPending: false, month: "2026-12", days: [], upgradeCard: card
        )
        if !StreakCalendarLayout.shouldShowReminder(snapshot: base, roundId: "r1") { fails.append("appear-ok") }
        let blank = StreakSnapshot(
            practiceDay: base.practiceDay, streakCount: base.streakCount, currentTier: base.currentTier, questionsToday: base.questionsToday,
            freezeInventory: base.freezeInventory, repairInventory: base.repairInventory, pendingUpgradeTier: "", pendingUpgradeRoundId: "r1",
            streakBrokenPending: false, month: base.month, days: [], upgradeCard: card
        )
        if StreakCalendarLayout.shouldShowReminder(snapshot: blank, roundId: "r1") { fails.append("appear-blank") }
        if StreakCalendarLayout.shouldShowReminder(snapshot: base, roundId: "other") { fails.append("appear-other") }
        if !StreakCalendarLayout.leaveToHome(fromCourse: true) || StreakCalendarLayout.leaveToHome(fromCourse: false) {
            fails.append("leave")
        }

        let weekSource = (20...26).map {
            StreakDayItem(day: String(format: "2026-12-%02d", $0), kind: $0 >= 22 ? "streak" : "none", tier: "basic", questions: 2)
        }
        let week = StreakCalendarLayout.utcWeekDays(days: weekSource, practiceDay: "2026-12-26")
        if week.count != 7 || week.first?.day != "2026-12-20" || week.last?.day != "2026-12-26" {
            fails.append("utc-week")
        }
        return fails
    }
}

@main
enum StreakCalendarChecksMain {
    static func main() {
        let fails = StreakCalendarChecks.run()
        if fails.isEmpty {
            print("StreakCalendarChecks OK")
        } else {
            fputs("FAIL: \(fails)\n", stderr)
            exit(1)
        }
    }
}
