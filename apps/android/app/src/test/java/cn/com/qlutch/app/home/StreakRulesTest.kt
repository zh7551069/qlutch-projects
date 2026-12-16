package cn.com.qlutch.app.home

import org.junit.Assert.assertEquals
import org.junit.Test

/** 火焰两态的连胜规则：同日不重复、隔日 +1、断更归 0。 */
class StreakRulesTest {
    @Test
    fun firstCheckInStartsAtOne() {
        assertEquals("2026-12-15" to 1, StreakRules.next("", 0, "2026-12-15"))
    }

    @Test
    fun sameDayCheckInDoesNotDoubleCount() {
        assertEquals("2026-12-15" to 3, StreakRules.next("2026-12-15", 3, "2026-12-15"))
    }

    @Test
    fun consecutiveDayAddsOne() {
        assertEquals("2026-12-15" to 4, StreakRules.next("2026-12-14", 3, "2026-12-15"))
    }

    @Test
    fun brokenStreakRestartsAtOne() {
        assertEquals("2026-12-15" to 1, StreakRules.next("2026-12-10", 3, "2026-12-15"))
    }

    @Test
    fun visibleKeepsYesterdayAndToday() {
        assertEquals(3, StreakRules.visible("2026-12-15", 3, "2026-12-15"))
        assertEquals(3, StreakRules.visible("2026-12-14", 3, "2026-12-15"))
    }

    @Test
    fun visibleDropsBrokenStreaksToZero() {
        assertEquals(0, StreakRules.visible("2026-12-13", 3, "2026-12-15"))
        assertEquals(0, StreakRules.visible("", 5, "2026-12-15"))
    }

    @Test
    fun nextDayBoundaryIsExact() {
        assertEquals(true, StreakRules.isNextDay("2026-11-30", "2026-12-01"))
        assertEquals(false, StreakRules.isNextDay("2026-12-01", "2026-12-03"))
        assertEquals(false, StreakRules.isNextDay("not-a-date", "2026-12-01"))
    }
}
