package cn.com.qlutch.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** FUL-121：2 连 1.5x 小蓝鲸；3 连 2x 小恐龙；文案数字在前。 */
class PublicRewardCardComboTest {
    private fun spec(combo: Int, yellow: Boolean = false, checkIn: Boolean = false, streak: Int? = 2) =
        PublicRewardCardFactory.fromPracticeSignals(
            combo = combo,
            yellowDropped = yellow,
            checkIn = checkIn,
            xpDelta = 10,
            coinsDelta = 1,
            streakDayCount = streak,
        )

    @Test
    fun twoComboShowsWhaleCardAtOneAndAHalf() {
        assertTrue(PublicRewardCardFactory.comboBreakpoint(2))
        assertEquals("1.5x", PublicRewardCardFactory.comboMultiplierLabel(2))
        val s = spec(2)!!
        assertEquals("practice/whale.png", s.iconAsset)
        assertEquals("2连命中", s.headerTitle)
        assertEquals("1.5x", s.multiplierLabel)
        assertEquals(PublicRewardHeaderTheme.RED, s.headerTheme)
    }

    @Test
    fun threeComboShowsDinoCardAtTwoX() {
        for (streak in listOf(1, 2, 5)) {
            val s = spec(3, streak = streak)!!
            assertEquals("practice/dino.png", s.iconAsset)
            assertEquals("3连命中", s.headerTitle)
            assertEquals("2x", s.multiplierLabel)
            assertEquals(PublicRewardHeaderTheme.RED, s.headerTheme)
        }
        assertEquals("+1 天", spec(3, streak = 1)!!.dayLabel)
    }

    @Test
    fun fiveComboShowsTwoXAndThirtyFiveShowsFiveX() {
        assertEquals("2x", spec(5)!!.multiplierLabel)
        assertEquals("5连命中", spec(5)!!.headerTitle)
        assertEquals("5x", spec(35)!!.multiplierLabel)
        assertNull(spec(36))
    }

    @Test
    fun comboCardsWinOverYellowAndCheckIn() {
        assertEquals("3连命中", spec(3, yellow = true, checkIn = true)!!.headerTitle)
    }

    @Test
    fun checkInAndYellowKeepStreakIconsAndNoMultiplier() {
        val checkIn = spec(0, checkIn = true, streak = 2)!!
        assertEquals("practice/whale.png", checkIn.iconAsset)
        assertFalse(checkIn.headerVisible)
        assertEquals("", checkIn.multiplierLabel)
        val chick = spec(0, checkIn = true, streak = 1)!!
        assertEquals("practice/chick.png", chick.iconAsset)
        val yellow = spec(0, yellow = true)!!
        assertEquals("黄心奖励！", yellow.headerTitle)
        assertEquals("", yellow.multiplierLabel)
        assertNull(spec(0))
    }

    @Test
    fun assetsAndBothClientsWireTheLadder() {
        fun repoFile(rel: String): File {
            var dir: File? = File("").absoluteFile
            while (dir != null) {
                val f = File(dir, rel)
                if (f.exists()) return f
                dir = dir.parentFile
            }
            error("missing " + rel)
        }
        assertTrue(repoFile("apps/android/app/src/main/assets/practice/dino.png").length() > 0)
        assertTrue(repoFile("apps/android/app/src/main/assets/practice/target-badge.png").length() > 0)
        assertTrue(repoFile("apps/ios/Qlutch/PracticeRun/dino.png").length() > 0)
        assertTrue(repoFile("apps/ios/Qlutch/PracticeRun/target-badge.png").length() > 0)
        assertTrue(repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/PracticeFlow.kt").readText().contains("comboBreakpoint"))
        assertTrue(repoFile("apps/ios/Qlutch/Home/PracticeFlow.swift").readText().contains("comboBreakpoint"))
        val ios = repoFile("apps/ios/Qlutch/UI/PublicRewardCard.swift").readText()
        assertTrue(ios.contains("\"1.5x\""))
        assertTrue(ios.contains("\"5x\""))
        assertTrue(ios.contains("连命中"))
        assertTrue(ios.contains("PracticeRun/"))
        val androidCard = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicRewardCard.kt").readText()
        assertTrue(androidCard.contains("combo <= 2"))
        assertTrue(androidCard.contains("val cardTop = badgeTop + badgeHeight + gapTitleToEdge"))
        assertTrue(androidCard.contains("ContentScale.FillWidth"))
        assertTrue(ios.contains(".padding(.top, 83 * scale)"))
        assertTrue(ios.contains("scaledToFill()"))
    }
}
