package cn.com.qlutch.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 答题页刷题奖励：连命中阶梯、今日蛋、黄心叠卡。 */
class PublicRewardCardComboTest {
    private fun spec(
        combo: Int,
        yellow: Boolean = false,
        checkIn: Boolean = false,
        egg: Boolean = false,
        streak: Int? = 2,
    ) = PublicRewardCardFactory.fromPracticeSignals(
        combo = combo,
        yellowDropped = yellow,
        checkIn = checkIn,
        eggDropped = egg,
        xpDelta = 10,
        coinsDelta = 1,
        streakDayCount = streak,
    )

    @Test
    fun twoComboNoLongerShowsCard() {
        assertFalse(PublicRewardCardFactory.comboBreakpoint(2))
        assertNull(PublicRewardCardFactory.comboMultiplierLabel(2))
        val s = spec(2, streak = 1)!!
        assertEquals("practice/chick.png", s.iconAsset)
        assertEquals("+1 天", s.dayLabel)
    }

    @Test
    fun threeComboShowsOctopusAtOneAndAHalf() {
        val s = spec(3)!!
        assertEquals("practice/octopus.png", s.iconAsset)
        assertEquals("3连命中", s.headerTitle)
        assertEquals("1.5x", s.multiplierLabel)
        assertEquals("", s.dayLabel)
        assertEquals(PublicRewardHeaderTheme.RED, s.headerTheme)
    }

    @Test
    fun fiveAndThirtyFiveLadder() {
        assertEquals("2x", spec(5)!!.multiplierLabel)
        assertEquals("practice/octopus.png", spec(5)!!.iconAsset)
        assertEquals("5x", spec(35)!!.multiplierLabel)
        assertEquals("practice/demon.png", spec(35)!!.iconAsset)
        assertEquals("practice/chick.png", spec(36, streak = 1)!!.iconAsset)
    }

    @Test
    fun eggWinsOverComboAndYellowOverlays() {
        val s = spec(3, yellow = true, egg = true)!!
        assertEquals("今日蛋", s.headerTitle)
        assertEquals("+1 颗", s.dayLabel)
        assertEquals("practice/dino-egg.png", s.iconAsset)
        assertEquals(PublicRewardHeaderTheme.YELLOW, s.headerTheme)
        assertTrue(s.showYellowChip)
        assertEquals("", s.multiplierLabel)
    }

    @Test
    fun yellowOnComboKeepsTitleAndYellowTheme() {
        val s = spec(3, yellow = true)!!
        assertEquals("3连命中", s.headerTitle)
        assertEquals(PublicRewardHeaderTheme.YELLOW, s.headerTheme)
        assertEquals("1.5x", s.multiplierLabel)
        assertTrue(s.showYellowChip)
    }

    @Test
    fun checkInAndYellowTitles() {
        val checkIn = spec(0, checkIn = true, streak = 2)!!
        assertEquals("practice/whale.png", checkIn.iconAsset)
        assertFalse(checkIn.headerVisible)
        val yellow = spec(0, yellow = true, streak = 1)!!
        assertEquals("今日打卡", yellow.headerTitle)
        assertEquals(PublicRewardHeaderTheme.YELLOW, yellow.headerTheme)
        val ordinary = spec(0, streak = 1)!!
        assertEquals("practice/chick.png", ordinary.iconAsset)
        assertEquals("+1 天", ordinary.dayLabel)
        assertFalse(ordinary.headerVisible)
        val whale = spec(1, streak = 3)!!
        assertEquals("practice/whale.png", whale.iconAsset)
        assertEquals("+3 天", whale.dayLabel)
        assertFalse(whale.headerVisible)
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
        assertTrue(repoFile("apps/android/app/src/main/assets/practice/octopus.png").length() > 0)
        assertTrue(repoFile("apps/android/app/src/main/assets/practice/demon.png").length() > 0)
        assertTrue(repoFile("apps/android/app/src/main/assets/practice/dino-egg.png").length() > 0)
        assertTrue(repoFile("apps/ios/Qlutch/PracticeRun/octopus.png").length() > 0)
        assertTrue(repoFile("apps/ios/Qlutch/PracticeRun/demon.png").length() > 0)
        assertTrue(repoFile("apps/ios/Qlutch/PracticeRun/dino-egg.png").length() > 0)
        val ios = repoFile("apps/ios/Qlutch/UI/PublicRewardCard.swift").readText()
        assertTrue(ios.contains("\"1.5x\""))
        assertTrue(ios.contains("\"5x\""))
        assertTrue(ios.contains("连命中"))
        assertTrue(ios.contains("eggDropped"))
        assertTrue(ios.contains("+1 颗"))
        val androidCard = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicRewardCard.kt").readText()
        assertTrue(androidCard.contains("octopus.png"))
        assertTrue(androidCard.contains("DEFAULT"))
        assertTrue(androidCard.contains("eggDropped"))
    }

    @Test
    fun dayTextAlreadyShownUsesCorrectCopy() {
        val first = PublicRewardCardFactory.fromPracticeSignals(
            combo = 0,
            yellowDropped = false,
            checkIn = true,
            eggDropped = false,
            xpDelta = 10,
            coinsDelta = 1,
            streakDayCount = 3,
            dayTextAlreadyShown = false,
        )!!
        assertEquals("+3 天", first.dayLabel)
        assertEquals("practice/whale.png", first.iconAsset)
        val later = PublicRewardCardFactory.fromPracticeSignals(
            combo = 1,
            yellowDropped = false,
            checkIn = true,
            eggDropped = false,
            xpDelta = 10,
            coinsDelta = 1,
            streakDayCount = 3,
            dayTextAlreadyShown = true,
        )!!
        assertEquals("回答正确", later.dayLabel)
        assertEquals("practice/whale.png", later.iconAsset)
        val egg = PublicRewardCardFactory.fromPracticeSignals(
            combo = 0,
            yellowDropped = false,
            checkIn = false,
            eggDropped = true,
            xpDelta = 10,
            coinsDelta = 1,
            streakDayCount = 3,
            dayTextAlreadyShown = true,
        )!!
        assertEquals("+1 颗", egg.dayLabel)
        val combo = PublicRewardCardFactory.fromPracticeSignals(
            combo = 3,
            yellowDropped = false,
            checkIn = false,
            eggDropped = false,
            xpDelta = 10,
            coinsDelta = 1,
            streakDayCount = 3,
            dayTextAlreadyShown = true,
        )!!
        assertEquals("", combo.dayLabel)
    }

    @Test
    fun streakArtGetsBorderAndShadowOnlyForChickAndWhale() {
        assertTrue(isStreakRewardArt("practice/chick.png"))
        assertTrue(isStreakRewardArt("practice/whale.png"))
        assertTrue(isStreakRewardArt("PracticeRun/chick.png"))
        assertFalse(isStreakRewardArt("practice/dino-egg.png"))
        assertFalse(isStreakRewardArt("practice/octopus.png"))
        assertFalse(isStreakRewardArt("practice/demon.png"))
    }

    @Test
    fun artSlotMovesBodyUpWithoutCoveringChickOrDemon() {
        val chick = rewardArtSlotHeight("practice/chick.png")
        val whale = rewardArtSlotHeight("practice/whale.png")
        val egg = rewardArtSlotHeight("practice/dino-egg.png")
        val octopus = rewardArtSlotHeight("practice/octopus.png")
        val demon = rewardArtSlotHeight("practice/demon.png")
        assertTrue(chick > 122.1f)
        assertTrue(whale > 105.24f)
        assertTrue(whale < chick)
        assertTrue(chick < 148f)
        assertTrue(egg < 156f)
        assertTrue(octopus < 156f)
        assertTrue(demon >= 148f)
        assertEquals(156f, rewardArtSlotHeight("practice/unknown.png"))
    }
}
