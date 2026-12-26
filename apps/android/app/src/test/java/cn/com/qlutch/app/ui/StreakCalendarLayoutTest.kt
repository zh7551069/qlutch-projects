package cn.com.qlutch.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakCalendarLayoutTest {
    @Test
    fun weekLabelsStartOnSunday() {
        assertEquals(listOf("日", "一", "二", "三", "四", "五", "六"), StreakCalendarLayout.WEEKDAY_LABELS_SUNDAY_FIRST)
    }

    @Test
    fun monthCellsPadPreviousMonthAndStartOnSunday() {
        // 2026-12-01 is Tuesday → pad Sun Nov 29, Mon Nov 30
        val days = (1..31).map { d -> "2026-12-" + d.toString().padStart(2, '0') }
        val cells = StreakCalendarLayout.monthCells(days)
        assertEquals("2026-11-29", cells[0])
        assertEquals("2026-11-30", cells[1])
        assertEquals("2026-12-01", cells[2])
        assertEquals(0, cells.size % 7)
        assertTrue(cells.last() == null || cells.last()!!.startsWith("2026-12-"))
    }

    @Test
    fun rowSegmentsKeepFreezeAndRepairAndDoNotCrossGaps() {
        val kinds = listOf("streak", "freeze", "repair", "none", "streak", null, null)
        val segs = StreakCalendarLayout.rowSegments(kinds)
        assertEquals(listOf(0 until 3, 4 until 5), segs)
    }

    @Test
    fun singleConnectedDayStillFormsASegment() {
        assertEquals(listOf(3 until 4), StreakCalendarLayout.rowSegments(listOf("none", "none", "none", "streak", "none", "none", "none")))
    }

    @Test
    fun segmentsDoNotCrossWeekRows() {
        val dayKeys = (1..14).map { "2026-12-" + it.toString().padStart(2, '0') }
        // Dec 2026: 1=Tue. Connect Dec 5-7 (Sat of row1) and Dec 8-9 (Sun-Mon of row2) — must be two row segments.
        val kindByDay = dayKeys.associateWith { "none" }.toMutableMap()
        for (d in listOf("2026-12-05", "2026-12-06", "2026-12-07", "2026-12-08", "2026-12-09")) {
            kindByDay[d] = "streak"
        }
        val rows = StreakCalendarLayout.monthRowSegments(dayKeys, kindByDay)
        // row0 cells: Nov29,Nov30,Dec1..Dec5 → Dec5 at index 6
        assertEquals(listOf(6 until 7), rows[0])
        // row1: Dec6..Dec12 → Dec6,7,8,9 at 0..3
        assertEquals(listOf(0 until 4), rows[1])
    }

    @Test
    fun appearConditionRequiresPendingUpgradeForThisRound() {
        val base = StreakSnapshot(
            practiceDay = "2026-12-26",
            streakCount = 3,
            currentTier = "gold",
            questionsToday = 5,
            freezeInventory = 1,
            repairInventory = 0,
            pendingUpgradeTier = "gold",
            pendingUpgradeRoundId = "r1",
            streakBrokenPending = false,
            month = "2026-12",
            days = emptyList(),
            upgradeCard = StreakUpgradeCard(false, "", "", 0, 0, 0, 0.0, false),
        )
        assertTrue(StreakCalendarLayout.shouldShowReminder(base, "r1"))
        assertFalse(StreakCalendarLayout.shouldShowReminder(base.copy(pendingUpgradeTier = ""), "r1"))
        assertFalse(StreakCalendarLayout.shouldShowReminder(base, "other"))
        assertTrue(StreakCalendarLayout.shouldShowReminder(base.copy(pendingUpgradeRoundId = ""), "r1"))
        assertFalse(StreakCalendarLayout.shouldShowReminder(null, "r1"))
    }

    @Test
    fun leaveDestinationCourseGoesHomePracticeGoesPack() {
        assertTrue(StreakCalendarLayout.leaveToHome(fromCourse = true))
        assertFalse(StreakCalendarLayout.leaveToHome(fromCourse = false))
    }

    @Test
    fun utcWeekDaysAreSundayToSaturday() {
        val days = (20..26).map {
            StreakDayItem("2026-12-" + it, if (it >= 22) "streak" else "none", "basic", 2)
        }
        // 2026-12-26 is Saturday → week Sun 20 .. Sat 26
        val week = StreakCalendarLayout.utcWeekDays(days, "2026-12-26")
        assertEquals(7, week.size)
        assertEquals("2026-12-20", week.first().day)
        assertEquals("2026-12-26", week.last().day)
        assertEquals("streak", week[2].kind) // Dec 22
    }
}

