package cn.com.qlutch.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 辉 2026-12-18：2 连命中小蓝鲸卡、3 连命中小恐龙卡，红色页头带靶心倍率胶囊。 */
class PublicRewardCardComboTest {
    private fun spec(combo3: Boolean, combo2: Boolean, yellow: Boolean = false, checkIn: Boolean = false, streak: Int? = 2) =
        PublicRewardCardFactory.fromPracticeSignals(
            comboHit3 = combo3,
            comboHit2 = combo2,
            yellowDropped = yellow,
            checkIn = checkIn,
            xpDelta = 10,
            coinsDelta = 1,
            streakDayCount = streak,
        )

    @Test
    fun twoComboShowsWhaleCardWithRedHeaderAndMultiplier() {
        val s = spec(combo3 = false, combo2 = true)!!
        assertEquals("practice/whale.png", s.iconAsset)
        assertEquals("2连命中", s.headerTitle)
        assertEquals(PublicRewardHeaderTheme.RED, s.headerTheme)
        assertTrue(s.headerVisible)
        assertEquals("×1.5", s.multiplierLabel)
        assertEquals("+2 天", s.dayLabel)
        assertEquals(10, s.xpDelta)
        assertEquals(1, s.coinsDelta)
    }

    @Test
    fun threeComboShowsDinoCardRegardlessOfStreak() {
        for (streak in listOf(1, 2, 5)) {
            val s = spec(combo3 = true, combo2 = false, streak = streak)!!
            assertEquals("practice/dino.png", s.iconAsset)
            assertEquals("3连命中", s.headerTitle)
            assertEquals("×2", s.multiplierLabel)
        }
        assertEquals("+1 天", spec(combo3 = true, combo2 = false, streak = 1)!!.dayLabel)
    }

    @Test
    fun comboCardsWinOverYellowAndCheckIn() {
        assertEquals("2连命中", spec(combo3 = false, combo2 = true, yellow = true, checkIn = true)!!.headerTitle)
    }

    @Test
    fun checkInAndYellowKeepStreakIconsAndNoMultiplier() {
        val checkIn = spec(combo3 = false, combo2 = false, checkIn = true, streak = 2)!!
        assertEquals("practice/whale.png", checkIn.iconAsset)
        assertFalse(checkIn.headerVisible)
        assertEquals("", checkIn.multiplierLabel)
        val chick = spec(combo3 = false, combo2 = false, checkIn = true, streak = 1)!!
        assertEquals("practice/chick.png", chick.iconAsset)
        val yellow = spec(combo3 = false, combo2 = false, yellow = true)!!
        assertEquals("黄心奖励！", yellow.headerTitle)
        assertEquals("", yellow.multiplierLabel)
        assertNull(spec(combo3 = false, combo2 = false))
    }

    @Test
    fun assetsAndBothClientsWireComboTwo() {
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
        assertTrue(repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/PracticeFlow.kt").readText().contains("comboHit2 = comboHit2"))
        assertTrue(repoFile("apps/ios/Qlutch/Home/PracticeFlow.swift").readText().contains("comboHit2: comboHit2"))
        val ios = repoFile("apps/ios/Qlutch/UI/PublicRewardCard.swift").readText()
        assertTrue(ios.contains("multiplierLabel: \"×2\""))
        assertTrue(ios.contains("multiplierLabel: \"×1.5\""))
        assertTrue(ios.contains("PracticeRun/"))
        val androidCard = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicRewardCard.kt").readText()
        assertTrue(androidCard.contains("val cardTop = badgeTop + badgeHeight + gapTitleToEdge"))
        assertTrue(androidCard.contains("ContentScale.FillWidth"))
        assertTrue(ios.contains(".padding(.top, 83 * scale)"))
        assertTrue(ios.contains("scaledToFill()"))
    }
}
