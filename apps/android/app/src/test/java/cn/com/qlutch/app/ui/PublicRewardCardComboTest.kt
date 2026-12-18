package cn.com.qlutch.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 变更条 v0.1.2：连对卡从 3 连 1.5 倍起，2 连不再显示倍率。 */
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
    fun twoComboDoesNotShowAMultiplierCard() {
        assertFalse(PublicRewardCardFactory.comboBreakpoint(2))
        assertNull(PublicRewardCardFactory.comboMultiplierLabel(2))
        assertNull(spec(2))
    }

    @Test
    fun threeComboShowsDinoCardAtOneAndAHalf() {
        for (streak in listOf(1, 2, 5)) {
            val s = spec(3, streak = streak)!!
            assertEquals("practice/dino.png", s.iconAsset)
            assertEquals("3连命中", s.headerTitle)
            assertEquals("×1.5", s.multiplierLabel)
            assertEquals(PublicRewardHeaderTheme.RED, s.headerTheme)
        }
        assertEquals("+1 天", spec(3, streak = 1)!!.dayLabel)
    }

    @Test
    fun fiveComboShowsTwoXAndThirtyFiveShowsFiveX() {
        assertEquals("×2", spec(5)!!.multiplierLabel)
        assertEquals("5连命中", spec(5)!!.headerTitle)
        assertEquals("×5", spec(35)!!.multiplierLabel)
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
        assertTrue(ios.contains("\"×1.5\""))
        assertTrue(ios.contains("\"×5\""))
        assertFalse(ios.contains("2连命中"))
        assertTrue(ios.contains("PracticeRun/"))
        val androidCard = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicRewardCard.kt").readText()
        assertFalse(androidCard.contains("2连命中"))
        assertTrue(androidCard.contains("val cardTop = badgeTop + badgeHeight + gapTitleToEdge"))
        assertTrue(androidCard.contains("ContentScale.FillWidth"))
        assertTrue(ios.contains(".padding(.top, 83 * scale)"))
        assertTrue(ios.contains("scaledToFill()"))
    }
}
