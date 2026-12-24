package cn.com.qlutch.app.shell

import java.io.File
import java.security.MessageDigest
import javax.imageio.ImageIO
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
        val android = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShellChrome.kt").readText()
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
        val android = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/LearnFlowLogic.kt").readText()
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
        assertNull(repoPath("apps/android/app/src/main/java/cn/com/qlutch/app/shell/BeginLearnSheet.kt"))
        assertNull(repoPath("apps/ios/Qlutch/Shell/BeginLearnSheet.swift"))
        val mainActivity = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt").readText()
        val packPage = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt").readText()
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
        val sheet = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/LearnFlowSheet.kt").readText()
        val sheetIos = repoFile("apps/ios/Qlutch/Shell/LearnFlowSheet.swift").readText()
        assertTrue(sheet.contains("tween(300)"))
        assertTrue(sheet.contains("performHapticFeedback"))
        assertTrue(sheetIos.contains("0.3"))
        assertTrue(sheetIos.contains("UIImpactFeedbackGenerator"))
        val mainActivity = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt").readText()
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
        val androidChrome = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShellChrome.kt").readText()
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
    fun packPickerCompletesMyPackLoad() {
        // 选择学习方式打开时不拉。点「开始学习」会关掉它，挂在上面的请求完不成。
        assertFalse(LearnFlowLogic.loadsMyPacks(packPickOpen = false, accessToken = "token"))
        assertFalse(LearnFlowLogic.loadsMyPacks(packPickOpen = true, accessToken = ""))
        assertTrue(LearnFlowLogic.loadsMyPacks(packPickOpen = true, accessToken = "token"))

        val published = LearnFlowLogic.applyMineCatalog(
            ok = true,
            rows = listOf("英语", "数学"),
            idOf = { it },
            selectedId = null,
        )
        assertEquals(listOf("英语", "数学"), published!!.rows)
        assertEquals("英语", published.selectedId)
        val kept = LearnFlowLogic.applyMineCatalog(true, listOf("英语", "数学"), { it }, "数学")
        assertEquals(listOf("英语", "数学"), kept!!.rows)
        assertEquals("数学", kept.selectedId)
        assertNull(LearnFlowLogic.applyMineCatalog(false, listOf("英语", "数学"), { it }, "数学"))
        val empty = LearnFlowLogic.applyMineCatalog(true, emptyList<String>(), { it }, null)
        assertEquals(emptyList<String>(), empty!!.rows)
        assertNull(empty.selectedId)

        val main = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt").readText()
        val effect = main.substringAfter("LaunchedEffect(packPickOpen, accessToken)").substringBefore("val density")
        assertTrue(effect.contains("LearnFlowLogic.loadsMyPacks(packPickOpen, accessToken)"))
        assertTrue(effect.contains("withContext(Dispatchers.IO) { remote.mine(accessToken) }"))
        assertTrue(effect.contains("applyMineCatalog(load.ok, load.value, { it.pack_id }, selectedPackId)"))
        val mode = main.substringAfter("LearnModeSheet(").substringBefore("PackPickSheet(")
        assertFalse(mode.contains("remote.mine"))
        assertFalse(mode.contains("LaunchedEffect"))
        assertEquals(1, main.split("remote.mine(").size - 1)

        val ios = repoFile("apps/ios/Qlutch/ContentView.swift").readText()
        val iosMode = ios.substringAfter("LearnModeSheet(").substringBefore("PackPickSheet(")
        assertFalse(iosMode.contains(".task"))
        assertFalse(iosMode.contains("ShellRemote.mine"))
        val pick = ios.substringAfter("PackPickSheet(").substringBefore("if devNotice")
        assertTrue(pick.contains(".task(id: accessToken)"))
        assertTrue(pick.contains("LearnFlowLogic.loadsMyPacks(packPickOpen: packPickOpen, accessToken: accessToken)"))
        assertTrue(pick.contains("ShellRemote.mine(bearer: accessToken)"))
        assertTrue(pick.contains("LearnFlowLogic.applyMineCatalog("))
        assertEquals(1, ios.split("ShellRemote.mine(").size - 1)

        val logic = repoFile("apps/ios/Qlutch/Shell/LearnFlowLogic.swift").readText()
        assertTrue(logic.contains("func loadsMyPacks(packPickOpen:"))
        assertTrue(logic.contains("func applyMineCatalog"))
    }

    @Test
    fun spacedRepeatCardUsesTheTransparentReviewIcon() {
        val name = "review-icon-blue-cycle-t737-transparent-1024"
        val androidAsset = repoFile("apps/android/app/src/main/assets/shell/$name.png")
        val iosAsset = repoFile("apps/ios/Qlutch/ShellAssets/$name.png")
        assertEquals("638068bbc67d3c2f9326ded1a0006aca", md5(androidAsset))
        assertEquals("638068bbc67d3c2f9326ded1a0006aca", md5(iosAsset))
        assertTrue(androidAsset.readBytes().contentEquals(iosAsset.readBytes()))
        for (file in listOf(androidAsset, iosAsset)) {
            val image = ImageIO.read(file)
            assertEquals(1024, image.width)
            assertEquals(1024, image.height)
            assertEquals(0, image.getRGB(0, 0) ushr 24)
            assertEquals(0, image.getRGB(1023, 1023) ushr 24)
            assertEquals(255, image.getRGB(512, 512) ushr 24)
        }
        val sheet = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/LearnFlowSheet.kt").readText()
        val sheetIos = repoFile("apps/ios/Qlutch/Shell/LearnFlowSheet.swift").readText()
        val androidCard = sheet.substringAfter("private fun RepeatCard").substringBefore("private fun FlowCircleButton")
        val iosCard = sheetIos.substringAfter("private struct RepeatCard").substringBefore("private struct CircleCloseButton")
        assertTrue(androidCard.contains("ShellImage(ShellArt.review, Modifier.size(56.dp))"))
        assertTrue(iosCard.contains("ShellAsset(name: ShellArt.review).frame(width: 56, height: 56)"))
        assertFalse(sheet.contains("HexRefreshIcon"))
        assertFalse(sheetIos.contains("HexRefreshIcon"))
        val pick = sheet.substring(sheet.indexOf("fun PackPickSheet("), sheet.indexOf("/// 进度环"))
        val iosPick = sheetIos.substring(sheetIos.indexOf("struct PackPickSheet"), sheetIos.indexOf("/// 进度环"))
        assertFalse(pick.contains("progress-ring"))
        assertFalse(iosPick.contains("progress-ring"))
        assertTrue(pick.contains("KnowledgePack("))
        assertTrue(iosPick.contains("PublicKnowledgePack("))
        assertTrue(sheet.substring(sheet.indexOf("fun LearnFlowRing")).contains("pack-detail-v1/progress-ring.png"))
        assertTrue(sheetIos.substring(sheetIos.indexOf("struct LearnFlowRing")).contains("LearnFlowArt.image(\"progress-ring\")"))
        assertTrue(repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShellChrome.kt").readText().contains("const val review = \"$name\""))
        assertTrue(repoFile("apps/ios/Qlutch/Shell/ShellChrome.swift").readText().contains("static let review = \"$name\""))
        assertTrue(repoFile("apps/ios/Qlutch.xcodeproj/project.pbxproj").readText().contains("ShellAssets/$name.png"))
    }

    @Test
    fun ringAssetIsReusedInsteadOfRedrawn() {
        val sheet = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/LearnFlowSheet.kt").readText()
        val sheetIos = repoFile("apps/ios/Qlutch/Shell/LearnFlowSheet.swift").readText()
        assertTrue(sheet.contains("pack-detail-v1/progress-ring.png"))
        assertTrue(sheetIos.contains("progress-ring"))
        assertTrue(repoFile("apps/android/app/src/main/assets/pack-detail-v1/progress-ring.png").exists())
    }

    private fun md5(file: File): String {
        val digest = MessageDigest.getInstance("MD5").digest(file.readBytes())
        return digest.joinToString("") { "%02x".format(it) }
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

    @Test
    fun resolveStartPackIdPrefersSelectionThenFirst() {
        assertEquals("a", LearnFlowLogic.resolveStartPackId("a", "b"))
        assertEquals("b", LearnFlowLogic.resolveStartPackId(null, "b"))
        assertEquals("b", LearnFlowLogic.resolveStartPackId("", "b"))
        assertNull(LearnFlowLogic.resolveStartPackId(null, null))
        assertNull(LearnFlowLogic.resolveStartPackId("", ""))
        val ios = repoFile("apps/ios/Qlutch/Shell/LearnFlowLogic.swift").readText()
        assertTrue(ios.contains("resolveStartPackId"))
        val main = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt").readText()
        val content = repoFile("apps/ios/Qlutch/ContentView.swift").readText()
        assertTrue(main.contains("resolveStartPackId"))
        assertTrue(main.contains("openPointPickOnArrive"))
        assertTrue(main.contains("returnToPackPick"))
        assertTrue(content.contains("resolveStartPackId"))
        assertTrue(content.contains("openPointPickOnArrive"))
        assertTrue(content.contains("returnToPackPick"))
    }

    @Test
    fun pointPickSelectsCardsBeforeStarting() {
        val sheet = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/LearnFlowSheet.kt").readText()
        val sheetIos = repoFile("apps/ios/Qlutch/Shell/LearnFlowSheet.swift").readText()
        val point = sheet.substring(sheet.indexOf("fun PointPickSheet("), sheet.indexOf("private fun FlowCircleButton"))
        val pointIos = sheetIos.substring(sheetIos.indexOf("struct PointPickSheet"), sheetIos.indexOf("private struct CircleCloseButton"))
        assertTrue(point.contains("PointPickSelection"))
        assertTrue(pointIos.contains("PointPickSelection"))
        assertTrue(point.contains("ShellTone.mintLine"))
        assertTrue(pointIos.contains("ShellTone.mintLine"))
        assertTrue(point.contains("selected == PointPickSelection.Next"))
        assertTrue(pointIos.contains("selected == .next"))
        assertFalse(point.contains("onStart: () -> Unit"))
        assertFalse(pointIos.contains("var onStart:"))
        val page = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt").readText()
        val pageIos = repoFile("apps/ios/Qlutch/Home/PackPage.swift").readText()
        val androidCall = page.substring(page.indexOf("PointPickSheet("), page.indexOf("if (practice && opened != null) {"))
        val iosCall = pageIos.substring(pageIos.indexOf("PointPickSheet("), pageIos.indexOf("if practice, let opened = openedSession {"))
        // t584u：继续学习「接下来」的「开始学习」直接进答题页，不再经弹层D（openNodeBegin）。
        // t599u：开始学习先在知识包页开局，成功后才打开刷题流程。
        assertTrue(androidCall.contains("beginPractice()"))
        assertTrue(iosCall.contains("beginPractice()"))
        assertFalse(androidCall.contains("openNodeBegin(node)"))
        assertFalse(iosCall.contains("openNodeBegin(node)"))
        // 路径列表节点仍走弹层D。
        // 路径列表已换成公共知识地图 PublicKnowledgeMap，节点仍经 onOpen = openNodeBegin 走弹层D。
        assertTrue(page.contains("onOpen = openNodeBegin,"))
        assertTrue(pageIos.contains("Button { openNodeBegin(node) } label:"))
        assertFalse(androidCall.contains("onStart ="))
        assertFalse(iosCall.contains("onStart:"))
    }

}
