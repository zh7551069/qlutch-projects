package cn.com.qlutch.app.ui

import java.time.DayOfWeek
import java.time.LocalDate

/** Pure calendar / reminder helpers for streak UI (Sunday-start week, lavender segments). */
internal object StreakCalendarLayout {
    val WEEKDAY_LABELS_SUNDAY_FIRST = listOf("日", "一", "二", "三", "四", "五", "六")

    fun isConnectedKind(kind: String): Boolean =
        kind == "streak" || kind == "freeze" || kind == "repair"

    /** Sunday = 0 … Saturday = 6 (java.time Sunday = 7). */
    fun sundayIndex(dayOfWeek: DayOfWeek): Int = dayOfWeek.value % 7

    /**
     * Build a Sunday-start grid for the month days returned by the API.
     * Leading cells are previous-month dates (as yyyy-MM-dd). Trailing cells are null.
     */
    fun monthCells(dayKeys: List<String>): List<String?> {
        if (dayKeys.isEmpty()) return emptyList()
        val first = LocalDate.parse(dayKeys.first())
        val startPad = sundayIndex(first.dayOfWeek)
        val leading = (startPad downTo 1).map { first.minusDays(it.toLong()).toString() }
        val raw = leading + dayKeys
        val trailing = (7 - (raw.size % 7)) % 7
        return raw.map { it as String? } + List(trailing) { null }
    }

    /** Per-row connection segments; kinds aligned to 7 Sunday-start cells (null = empty). */
    fun rowSegments(kindsInRow: List<String?>): List<IntRange> {
        require(kindsInRow.size <= 7)
        val segments = mutableListOf<IntRange>()
        var start = -1
        for (i in kindsInRow.indices) {
            val connected = kindsInRow[i]?.let { isConnectedKind(it) } == true
            if (connected) {
                if (start < 0) start = i
            } else if (start >= 0) {
                segments += start until i
                start = -1
            }
        }
        if (start >= 0) segments += start until kindsInRow.size
        return segments
    }

    fun monthRowSegments(dayKeys: List<String>, kindByDay: Map<String, String>): List<List<IntRange>> {
        val cells = monthCells(dayKeys)
        return cells.chunked(7).map { row ->
            rowSegments(row.map { key -> key?.let { kindByDay[it] } })
        }
    }

    /** Current UTC week Sun…Sat relative to practiceDay, filling missing days as none. */
    fun utcWeekDays(days: List<StreakDayItem>, practiceDay: String): List<StreakDayItem> {
        if (practiceDay.isBlank()) {
            return days.takeLast(7).let { if (it.size == 7) it else days.take(7) }
        }
        val practice = runCatching { LocalDate.parse(practiceDay) }.getOrNull()
            ?: return days.takeLast(7)
        val sunday = practice.minusDays(sundayIndex(practice.dayOfWeek).toLong())
        val byDay = days.associateBy { it.day }
        return (0..6).map { offset ->
            val key = sunday.plusDays(offset.toLong()).toString()
            byDay[key] ?: StreakDayItem(day = key, kind = "none", tier = "", questions = 0)
        }
    }

    fun shouldShowReminder(snapshot: StreakSnapshot?, roundId: String): Boolean {
        if (snapshot == null) return false
        if (snapshot.pendingUpgradeTier.isBlank()) return false
        return snapshot.pendingUpgradeRoundId.isBlank() || snapshot.pendingUpgradeRoundId == roundId
    }

    /** Practice completion → pack detail; course last screen → home. */
    fun leaveToHome(fromCourse: Boolean): Boolean = fromCourse
}

