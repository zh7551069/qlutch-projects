package cn.com.qlutch.app.home

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PracticeRulesTest {
    @Test
    fun primaryAdvancesAfterStay() {
        assertTrue(PracticeRules.primaryEnabled(0))
        assertTrue(PracticeRules.primaryEnabled(1))
        assertEquals("下一题", PracticeRules.primaryLabel(false))
        assertEquals("下一题", PracticeRules.primaryLabel(true))
    }

    @Test
    fun copyStaysOnTheLockedWords() {
        assertEquals("3 张题卡", PracticeRules.cardLine(3))
        assertEquals("1:05", PracticeRules.elapsedLabel(65_000))
        assertEquals("2 / 16", PracticeRules.progress(2, 16))
        assertTrue(PracticeRules.COOLDOWN.contains("10 分钟"))
        assertFalse(PracticeRules.COOLDOWN.contains("30 分钟"))
        assertEquals("功能待开始", PracticeRules.PENDING)
        assertFalse(PracticeRules.PENDING.contains("待开放"))
        assertEquals("经验", PracticeRules.EXPERIENCE)
        assertEquals("强化记忆", PracticeRules.MODE)
        assertEquals("掌握", PracticeRules.crystalLabel("mastered"))
        assertEquals("擦到一半", PracticeRules.crystalLabel("half_cleared"))
        assertEquals("包 · 章 · 点", PracticeRules.breadcrumb("包", "章", "点"))
        assertFalse(PracticeRules.showConfetti(true))
        assertTrue(PracticeRules.showConfetti(false))
    }

    @Test
    fun runFramesKeepTheFirstVersionWebmAndAnAlphaFlag() {
        val webm = repoFile("apps/android/app/src/main/assets/practice/run-loop-2s-alpha.webm").readBytes()
        val source = repoFile("design/bridge-export/小松鼠奔跑-2s-20261202/run-loop-2s-alpha.webm").readBytes()
        assertTrue(webm.contentEquals(source))
        assertEquals(924694, webm.size)
        val frame = repoFile("apps/android/app/src/main/assets/practice/run/frame-01.webp").readBytes()
        assertEquals("RIFF", String(frame.copyOfRange(0, 4)))
        assertEquals("WEBP", String(frame.copyOfRange(8, 12)))
        assertEquals("VP8X", String(frame.copyOfRange(12, 16)))
        assertTrue(frame[20].toInt() and 0x10 != 0)
        assertEquals(50, repoFile("apps/android/app/src/main/assets/practice/run").listFiles { file -> file.extension == "webp" }!!.size)
        val bridgeCandidates = listOf(
            "design/bridge-export/practice-redesign-20261212/code/index.html",
            "figma-files/刷题卡/code/index.html",
            "design/bridge-export/刷题卡/index.html",
        )
        val bridge = bridgeCandidates.map { repoFile(it) }.firstOrNull { it.exists() }
        assertTrue(bridge != null && bridge!!.length() > 1000)
    }

    private fun repoFile(relative: String): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(8) {
            val candidate = File(dir, relative)
            if (candidate.exists()) return candidate
            dir = dir.parentFile ?: return candidate
        }
        error("Missing $relative")
    }
}
