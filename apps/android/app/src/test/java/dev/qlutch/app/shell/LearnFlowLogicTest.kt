package dev.qlutch.app.shell

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// C 契约 · 开始学习流程（v0.1.0-C · 2026-12-08）：节点分流纯逻辑 +
// 双端源码一致性 + 素材/接线守卫。iOS 侧同名实现 LearnFlowLogic.swift。
class LearnFlowLogicTest {
    @Test
    fun nodeEntryFollowsTheContractStatusMapping() {
        assertEquals(LearnFlowNodeEntry.RESUME, LearnFlowLogic.nodeEntry("half_cleared", isCurrent = true))
        assertEquals(LearnFlowNodeEntry.RESUME, LearnFlowLogic.nodeEntry("mastered", isCurrent = true))
        assertEquals(LearnFlowNodeEntry.PARKED, LearnFlowLogic.nodeEntry("mastered", isCurrent = false))
        assertEquals(LearnFlowNodeEntry.RESUME, LearnFlowLogic.nodeEntry("half_cleared", isCurrent = false))
        assertEquals(LearnFlowNodeEntry.RESUME, LearnFlowLogic.nodeEntry("dusty", isCurrent = false))
        assertEquals(LearnFlowNodeEntry.START, LearnFlowLogic.nodeEntry("fresh", isCurrent = false))
        assertEquals(LearnFlowNodeEntry.START, LearnFlowLogic.nodeEntry(null, isCurrent = false))
        assertEquals(LearnFlowNodeEntry.START, LearnFlowLogic.nodeEntry("", isCurrent = false))
    }

    @Test
    fun cardLineReadsLikeTheFrames() {
        assertEquals("12 题卡", LearnFlowLogic.cardLine(12))
        assertEquals("0 题卡", LearnFlowLogic.cardLine(0))
    }

    @Test
    fun searchPassesBlankQueriesAndIgnoresCase() {
        assertTrue(LearnFlowLogic.matches("英语词汇", ""))
        assertTrue(LearnFlowLogic.matches("英语词汇", "   "))
        assertTrue(LearnFlowLogic.matches("英语词汇", "词汇"))
        assertTrue(LearnFlowLogic.matches("English", "english"))
        assertFalse(LearnFlowLogic.matches("英语词汇", "数学"))
        assertFalse(LearnFlowLogic.matches("", "词汇"))
    }

    @Test
    fun oldPendingCopyStaysAndNewDevToastCopyExistsOnBothPlatforms() {
        val android = repoFile("apps/android/app/src/main/java/dev/qlutch/app/shell/ShellChrome.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/Shell/ShellChrome.swift").readText()
        // 既有文案不得改动（契约第 4 节）。
        assertEquals(true, android.contains("const val pending = \"功能待开放\""))
        assertEquals(true, android.contains("const val notStarted = \"功能待开始\""))
        assertTrue(ios.contains("static let pending = \"功能待开放\""))
        assertTrue(ios.contains("static let notStarted = \"功能待开始\""))
        // 新增：未定义终点统一 toast「功能待开发」。
        assertTrue(android.contains("pendingDev = \"功能待开发\""))
        assertTrue(ios.contains("pendingDev = \"功能待开发\""))
        for (copy in listOf("pickPack", "searchPack", "continueLearn", "nextUp", "spacedRepeat", "dueReviews", "allCards", "learnTitle")) {
            assertTrue("android missing ShellCopy.$copy", android.contains("const val $copy"))
            assertTrue("ios missing ShellCopy.$copy", ios.contains("static let $copy"))
        }
    }

    @Test
    fun logicImplementationStaysTwinnedAcrossPlatforms() {
        val android = repoFile("apps/android/app/src/main/java/dev/qlutch/app/shell/LearnFlowLogic.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/Shell/LearnFlowLogic.swift").readText()
        for (token in listOf("mastered", "half_cleared", "dusty", "题卡", "trim")) {
            assertTrue("android logic missing $token", android.contains(token))
            assertTrue("ios logic missing $token", ios.contains(token))
        }
        assertTrue(android.contains("LearnFlowNodeEntry"))
        assertTrue(ios.contains("LearnFlowNodeEntry"))
    }

    @Test
    fun beginLearnSheetIsFullyReplacedByTheNewFlowSheets() {
        assertNull(repoPath("apps/android/app/src/main/java/dev/qlutch/app/shell/BeginLearnSheet.kt"))
        assertNull(repoPath("apps/ios/Qlutch/Shell/BeginLearnSheet.swift"))
        val mainActivity = repoFile("apps/android/app/src/main/java/dev/qlutch/app/MainActivity.kt").readText()
        val packPage = repoFile("apps/android/app/src/main/java/dev/qlutch/app/home/PackPage.kt").readText()
        val contentView = repoFile("apps/ios/Qlutch/ContentView.swift").readText()
        val packPageIos = repoFile("apps/ios/Qlutch/Home/PackPage.swift").readText()
        for (source in listOf(mainActivity, packPage, contentView, packPageIos)) {
            assertFalse("BeginLearnSheet must not survive", source.contains("BeginLearnSheet"))
        }
        // 首页入口：弹层A → 记忆模式进弹层B；弹层B 启动本轮 toast 占位；Live 行切 Live tab。
        assertTrue(mainActivity.contains("LearnModeSheet"))
        assertTrue(mainActivity.contains("PackPickSheet"))
        assertTrue(mainActivity.contains("ShellCopy.pendingDev"))
        assertTrue(contentView.contains("LearnModeSheet"))
        assertTrue(contentView.contains("PackPickSheet"))
        // 详情页入口：节点分状态 → 弹层D；开始学习条 → 弹层C。
        assertTrue(packPage.contains("NodeModeSheet"))
        assertTrue(packPage.contains("PointPickSheet"))
        assertTrue(packPage.contains("LearnFlowLogic.nodeEntry"))
        assertTrue(packPageIos.contains("NodeModeSheet"))
        assertTrue(packPageIos.contains("PointPickSheet"))
        assertTrue(packPageIos.contains("LearnFlowLogic.nodeEntry"))
    }

    @Test
    fun motionIs300msWithLightHapticsOnBothPlatforms() {
        val sheet = repoFile("apps/android/app/src/main/java/dev/qlutch/app/shell/LearnFlowSheet.kt").readText()
        val sheetIos = repoFile("apps/ios/Qlutch/Shell/LearnFlowSheet.swift").readText()
        assertTrue(sheet.contains("tween(300)"))
        assertTrue(sheet.contains("performHapticFeedback"))
        assertTrue(sheetIos.contains("0.3"))
        assertTrue(sheetIos.contains("UIImpactFeedbackGenerator"))
        val mainActivity = repoFile("apps/android/app/src/main/java/dev/qlutch/app/MainActivity.kt").readText()
        val contentView = repoFile("apps/ios/Qlutch/ContentView.swift").readText()
        assertTrue(mainActivity.contains("learnFlowHaptics"))
        assertTrue(contentView.contains("learnFlowHaptic"))
    }

    @Test
    fun sproutAssetsAreCommittedForBothPlatforms() {
        val hashes = listOf(
            "989d78ec4972a792ea7480dc9c50148a32816eac",
            "d3436bc9282098d3c0663b631d8d8f568b91624a",
            "fedc8924d7216f96f5c9dbf5773fa6c12678c624",
        )
        for (hash in hashes) {
            assertTrue("android asset missing $hash", repoFile("apps/android/app/src/main/assets/home/$hash.png").exists())
            assertTrue("ios asset missing $hash", repoFile("apps/ios/Qlutch/ShellAssets/$hash.png").exists())
        }
        val androidChrome = repoFile("apps/android/app/src/main/java/dev/qlutch/app/shell/ShellChrome.kt").readText()
        val iosChrome = repoFile("apps/ios/Qlutch/Shell/ShellChrome.swift").readText()
        for (hash in hashes) {
            assertTrue(androidChrome.contains(hash))
            assertTrue(iosChrome.contains(hash))
        }
        val pbxproj = repoFile("apps/ios/Qlutch.xcodeproj/project.pbxproj").readText()
        for (hash in hashes) {
            assertTrue("pbxproj membershipExceptions missing $hash", pbxproj.contains(hash))
        }
    }

    @Test
    fun ringAssetIsReusedInsteadOfRedrawn() {
        val sheet = repoFile("apps/android/app/src/main/java/dev/qlutch/app/shell/LearnFlowSheet.kt").readText()
        val sheetIos = repoFile("apps/ios/Qlutch/Shell/LearnFlowSheet.swift").readText()
        assertTrue(sheet.contains("pack-detail-v1/progress-ring.png"))
        assertTrue(sheetIos.contains("progress-ring"))
        assertTrue(repoFile("apps/android/app/src/main/assets/pack-detail-v1/progress-ring.png").exists())
    }

    private fun repoPath(relative: String): File? {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(8) {
            val candidate = File(dir, relative)
            if (candidate.exists()) return candidate
            dir = dir.parentFile ?: return null
        }
        return null
    }

    private fun repoFile(relative: String): File = repoPath(relative) ?: error("Missing $relative")
}
