package cn.com.qlutch.app.home

import cn.com.qlutch.app.encodeQuery
import java.io.File
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PackPageLogicTest {
    @Test
    fun openingTheMapDoesNotNetworkOnTheMainThread() {
        val packPage = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt").readText()
        val generate = packPage.indexOf("PracticeRemote.generate")
        assertTrue(generate > 0)
        val io = packPage.lastIndexOf("Dispatchers.IO", generate)
        assertTrue(io >= 0)
        assertTrue(generate - io < 180)
        assertTrue(packPage.contains("authMessage"))
        assertTrue(packPage.contains("inSampleSize"))
        assertFalse(packPage.contains("PracticeRemote.generate(accessToken, packId))\n"))
    }

    @Test
    fun ownedPackOpensAndOtherFailuresAreNotMissing() {
        val ready = PackPageLogic.decidePackOpen(200, "", "", parsed = true, owned = true)
        assertEquals(PackOpen.Ready, ready.kind)
        val missing = PackPageLogic.decidePackOpen(404, "NOT_FOUND", "找不到对应内容", parsed = false, owned = false)
        assertEquals(PackOpen.Missing, missing.kind)
        val codeOnly = PackPageLogic.decidePackOpen(400, "NOT_FOUND", "找不到对应内容", parsed = false, owned = false)
        assertEquals(PackOpen.Missing, codeOnly.kind)
        val notMine = PackPageLogic.decidePackOpen(200, "", "", parsed = true, owned = false)
        assertEquals(PackOpen.Missing, notMine.kind)
        val offline = PackPageLogic.decidePackOpen(null, "", "", parsed = false, owned = false)
        assertEquals(PackOpen.Failed, offline.kind)
        assertEquals(PackPageLogic.LOAD_FAILED, offline.message)
        assertFalse(offline.message == PackPageLogic.NOT_FOUND)
        val broken = PackPageLogic.decidePackOpen(200, "", "", parsed = false, owned = false)
        assertEquals(PackOpen.Failed, broken.kind)
        assertEquals(PackPageLogic.LOAD_FAILED, broken.message)
        val server = PackPageLogic.decidePackOpen(500, "INTERNAL", "服务暂时不可用", parsed = false, owned = false)
        assertEquals(PackOpen.Failed, server.kind)
        assertEquals("服务暂时不可用", server.message)
        val expired = PackPageLogic.decidePackOpen(401, "AUTH_EXPIRED", "登录已失效", parsed = false, owned = false)
        assertEquals(PackOpen.AuthExpired, expired.kind)
        assertEquals("登录已失效", expired.message)
        val blankAuth = PackPageLogic.decidePackOpen(401, "AUTH_EXPIRED", "", parsed = false, owned = false)
        assertEquals("登录已失效", blankAuth.message)
        val otherAuth = PackPageLogic.decidePackOpen(401, "AUTH_REQUIRED", "需要登录", parsed = false, owned = false)
        assertEquals(PackOpen.Failed, otherAuth.kind)
        assertEquals("需要登录", otherAuth.message)

        val packPage = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt").readText()
        assertTrue(packPage.contains("decidePackOpen"))
        assertTrue(packPage.contains("packPath/map"))
        assertTrue(packPage.contains("encodeQuery(packId)"))
        assertFalse(packPage.contains("PackSnapshot(missing = true) }"))
        assertFalse(packPage.contains("Charsets.UTF_8"))
        assertFalse(packPage.contains("StandardCharsets"))
        val wire = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ApiWire.kt").readText()
        assertTrue(wire.contains("URLEncoder.encode(value, \"UTF-8\")"))
        assertFalse(wire.contains("URLEncoder.encode(value, Charsets.UTF_8)"))
        val client = repoFile("apps/android/app/src/main/java/dev/qlutch/contract/QlutchClient.kt").readText()
        assertTrue(client.contains("URLEncoder.encode(pack_id, \"UTF-8\")"))
        assertFalse(client.contains("StandardCharsets.UTF_8"))
        assertEquals("pack_ea5775ec664f916da5fa649d45b22ecf", encodeQuery("pack_ea5775ec664f916da5fa649d45b22ecf"))
        assertEquals("a%20b", encodeQuery("a b"))
    }

    @Test
    fun deepLinkReadsPackId() {
        assertEquals("pack_abc", PackPageLogic.parsePackId("qlutch://pack/pack_abc"))
        assertNull(PackPageLogic.parsePackId("qlutch://home/pack_abc"))
        assertNull(PackPageLogic.parsePackId("https://qlutch.example/pack/pack_abc"))
    }

    @Test
    fun pathUsesThreeFacesAndDoesNotBakeTheExamplePercent() {
        // 验收：进行中/待开始均为立体进度环；仅 mastered 为完成勾。isCurrent 另驱动波纹。
        assertEquals(PathFace.DONE, PackPageLogic.pathFace("mastered", true))
        assertEquals(PathFace.DONE, PackPageLogic.pathFace("mastered", false))
        assertEquals(PathFace.PROGRESS, PackPageLogic.pathFace("half_cleared", false))
        assertEquals(PathFace.PROGRESS, PackPageLogic.pathFace("half_cleared", true))
        assertEquals(PathFace.PROGRESS, PackPageLogic.pathFace("unlearned", true))
        assertEquals(PathFace.PROGRESS, PackPageLogic.pathFace("unlearned", false))
        assertEquals(PathFace.PROGRESS, PackPageLogic.pathFace("dusty", false))
        assertEquals(PathFace.PROGRESS, PackPageLogic.pathFace("dusty", true))
        assertEquals(PathFace.PROGRESS, PackPageLogic.pathFace(null, false))
        assertNull(PackPageLogic.ringLabel(null))
        assertEquals("0%", PackPageLogic.ringLabel(0))
        assertEquals("37%", PackPageLogic.ringLabel(37))
        assertEquals(0, PackPageLogic.progressTier(null))
        assertEquals(0, PackPageLogic.progressTier(0))
        assertEquals(0, PackPageLogic.progressTier(24))
        assertEquals(25, PackPageLogic.progressTier(25))
        assertEquals(25, PackPageLogic.progressTier(37))
        assertEquals(50, PackPageLogic.progressTier(50))
        assertEquals(75, PackPageLogic.progressTier(89))
        assertEquals(90, PackPageLogic.progressTier(90))
        assertEquals(90, PackPageLogic.progressTier(91))
        assertEquals(90, PackPageLogic.progressTier(100))
        assertEquals(PackPageLogic.PROGRESS_RING, PackPageLogic.progressRingAsset(0))
        assertEquals(PackPageLogic.PROGRESS_RING, PackPageLogic.progressRingAsset(90))
        assertEquals(0, PackPageLogic.pathIndent(0))
        assertEquals(24, PackPageLogic.pathIndent(1))
        assertEquals(73, PackPageLogic.pathIndent(2))
        assertEquals(0, PackPageLogic.pathIndent(6))
        assertEquals(177f, PackPageLogic.LOGIC_RELATION_LEFT, 0f)
        assertEquals(704.48f, PackPageLogic.LOGIC_RELATION_TOP, 0f)
        assertEquals(137.52f, PackPageLogic.ADD_POINT_LEFT, 0f)
        assertEquals(799.38f, PackPageLogic.ADD_POINT_TOP, 0f)
        assertEquals(12f, PackPageLogic.nodeTitleGap(0), 0.001f)
        assertEquals(12f, PackPageLogic.nodeTitleGap(3), 0.001f)
        assertEquals(177f, 16f + PackPageLogic.pathIndent(4) + 68.4f + PackPageLogic.nodeTitleGap(4), 0.02f)
        assertEquals(137.52f, 16f + PackPageLogic.pathIndent(5) + 68.4f + PackPageLogic.addPointTitleGap(), 0.02f)
        assertEquals(0f, PackPageLogic.logicRelationTitleDrop(), 0.001f)
        assertEquals(7f, PackPageLogic.addPointTitleDrop(), 0.001f)
        assertEquals(799.38f, 771.33f + PackPageLogic.addPointTitleTopInset(), 0.02f)
        assertEquals("6 题", PackPageLogic.questionLine(6))
        assertEquals("0 题", PackPageLogic.questionLine(0))
        assertEquals(2, PackPageLogic.visibleCardCount(2, false))
        assertEquals(3, PackPageLogic.visibleCardCount(71, false))
        assertEquals(71, PackPageLogic.visibleCardCount(71, true))
        assertFalse(PackPageLogic.hasFriends(listOf(true)))
        assertTrue(PackPageLogic.hasFriends(listOf(true, false)))
        assertFalse(PackPageLogic.hasFriends(emptyList()))
        assertEquals(4L, PackPageLogic.selfExperience(listOf(false to 10L, true to 4L)))
        assertEquals(0L, PackPageLogic.selfExperience(emptyList()))
        assertEquals("4 XP", PackPageLogic.xpLine(4))
        assertEquals("0 XP", PackPageLogic.xpLine(0))
    }

    @Test
    fun currentComesFromServerFlag() {
        val nodes = listOf(
            PackNodeView("a", "point", "已掌握", 1, "mastered", 0, false),
            PackNodeView("b", "point", "量子叠加", 2, "unlearned", 0, false),
            PackNodeView("c", "point", "服务端当前", 8, "half_cleared", 0, true),
        )
        assertEquals("c", PackPageLogic.currentNode(nodes)?.id)
        assertEquals(PackPageLogic.START, "开始学习")
        assertFalse(PackPageLogic.START.contains("攻克"))
        assertFalse(PackPageLogic.START.contains("开始刷题"))
        val packPage = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt").readText()
        val logic = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPageLogic.kt").readText()
        assertTrue(packPage.contains("PackPageLogic.START"))
        assertTrue(packPage.contains("PackPageLogic.OWNED"))
        assertTrue(packPage.contains("PackPageLogic.TAB_PATH"))
        val ios = repoFile("apps/ios/Qlutch/Home/PackPage.swift").readText()
        listOf(packPage + logic, ios).forEach { text ->
            assertTrue(text.contains("学习路径"))
            assertTrue(text.contains("学习材料"))
            assertTrue(text.contains("排行榜"))
            assertTrue(text.contains("开始学习"))
            assertTrue(text.contains("添加知识点"))
            assertTrue(text.contains("自己"))
            assertTrue(text.contains("Qlutch Live"))
            assertTrue(text.contains("和好友一起玩"))
            assertTrue(text.contains("想让好友出现在这里？"))
            assertTrue(text.contains("分享知识包"))
            assertTrue(text.contains("Write your own cards"))
            assertTrue(text.contains("Make a step-by-step lesson"))
            assertTrue(text.contains("Create freeform notes"))
            assertTrue(text.contains("Notes, YouTube, PDF..."))
            assertTrue(text.contains("按住拖动以划选关键词"))
            assertFalse(text.contains("知识地图"))
            assertFalse(text.contains("材料原件"))
            assertFalse(text.contains("好友排行榜"))
            assertFalse(text.contains("开始刷题"))
            assertFalse(text.contains("金字塔原理"))
            assertFalse(text.contains("91%"))
            assertFalse(text.contains("619"))
        }
    }

    @Test
    fun appendImportKeepsTheOpenPack() {
        assertTrue(PackPageLogic.usesExistingPack("pack_1"))
        assertFalse(PackPageLogic.usesExistingPack(""))
        assertEquals("0 XP", PackPageLogic.xpLine(0))
    }

    @Test
    fun packDetailDoesNotOpenRecording() {
        val homePlus = ImportSheetLogic.plusLabels(false)
        assertEquals(listOf("拍照", "PDF", "视频链接", "ISBN", "书名"), homePlus)
        assertEquals(ImportSheetLogic.plusEntries, homePlus)
        assertFalse(homePlus.contains("录音"))
        assertFalse(homePlus.contains("更多"))
        val packPlus = ImportSheetLogic.plusLabels(true)
        assertEquals(homePlus + "录音", packPlus)
        assertEquals("录音", packPlus.last())
        val packs = PackPageLogic.sheetPacks("pack_1", "量子力学入门")
        val plus = ImportSheetLogic.withPacks(ImportSheetLogic.start(ImportEntry.Plus), packs)
        assertEquals(ImportFrame.Plus, plus.frame)
        assertEquals("pack_1", plus.selectedPackId)
        val row = packPlus.last()
        val recording = ImportSheetLogic.reduce(plus, ImportEvent.More(row)).first
        assertEquals(ImportSheetLogic.ID_RECORD, ImportSheetLogic.frameId(recording))
        assertEquals("pack_1", recording.selectedPackId)
        val saved = ImportSheetLogic.reduce(recording, ImportEvent.SaveRecording)
        val command = saved.second as ImportCommand.OpenRecording
        assertEquals("pack_1", command.packId)
        assertEquals("量子力学入门", command.title)
        assertFalse(saved.first.presented)
        val packPage = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt").readText()
        assertTrue(packPage.contains("entry = ImportEntry.Plus"))
        assertFalse(packPage.contains("includeRecording = true"))
        assertFalse(packPage.contains("RecordPage("))
        assertFalse(packPage.contains("\"录音\""))
        val home = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeScreen.kt").readText()
        assertFalse(home.contains("includeRecording"))
        val sheet = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/ImportSheet.kt").readText()
        assertTrue(sheet.contains("plusLabels(includeRecording)"))
        assertTrue(sheet.contains("ImportEvent.More(label)"))
        val ios = repoFile("apps/ios/Qlutch/Home/PackPage.swift").readText()
        assertFalse(ios.contains("includeRecording: true"))
        assertFalse(ios.contains("RecordPage("))
        assertTrue(ios.contains("entry: .plus"))
    }

    @Test
    fun packDetailBridgeMatchesAcceptedBytes() {
        val root = repoFile("design/bridge-export/pack-detail-v1-20261206")
        val index = File(root, "index.html").readBytes()
        val styles = File(root, "styles.css").readBytes()
        val frames = File(root, "FRAMES.md").readBytes()
        assertEquals(63425, index.size)
        assertEquals(11656, styles.size)
        assertEquals(3587, frames.size)
        assertEquals("97c1a5f4c8044470a20f0e67889be9ab", md5(index))
        assertEquals("cc5635db02afc0f4f486582dc9c88133", md5(styles))
        assertEquals("3635ec83a5ccdb714d25561b4f318f1c", md5(frames))
        assertEquals(22, File(root, "images").listFiles { file -> file.isFile }!!.size)
        assertEquals(18, File(root, "svgs").listFiles { file -> file.isFile }!!.size)
        val page = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/Home/PackPage.swift").readText()
        assertFalse(page.contains("figma.com"))
        assertFalse(ios.contains("figma.com"))
        assertTrue(page.contains("NodeModeSheet"))
        assertTrue(ios.contains("NodeModeSheet"))
        assertTrue(page.contains("PointPickSheet"))
        assertTrue(ios.contains("PointPickSheet"))
        val mapAndroid = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicKnowledgeMap.kt").readText()
        assertTrue(mapAndroid.contains("FacetedProgressRing("))
        assertTrue(mapAndroid.contains("MAP_RING_BOX"))
        assertTrue(mapAndroid.contains("MapRippleHalo"))
        assertFalse(mapAndroid.contains("progressRingAsset"))
        val mapIos = repoFile("apps/ios/Qlutch/UI/PublicKnowledgeMap.swift").readText()
        assertTrue(mapIos.contains("FacetedProgressRing("))
        assertTrue(mapIos.contains("mapRingBox"))
        assertTrue(mapIos.contains("MapRippleHalo"))
        assertFalse(mapIos.contains("progressRingAsset"))
        assertFalse(page.contains("drawArc"))
        assertFalse(ios.contains("Circle().stroke(ringTrack"))
        val fresh = repoFile("design/bridge-export/pack-detail-v1-map-20261206")
        val freshIndex = File(fresh, "index.html").readBytes()
        val freshStyles = File(fresh, "styles.css").readBytes()
        assertEquals(63401, freshIndex.size)
        assertEquals(11656, freshStyles.size)
        assertEquals("2bab2ba494a1402fdb79c070e23be1ff", md5(freshIndex))
        assertEquals("75154cb7656e0779cd9f2290625b9344", md5(freshStyles))
        assertEquals(24, File(fresh, "images").listFiles { file -> file.isFile }!!.size)
        assertEquals(18, File(fresh, "svgs").listFiles { file -> file.isFile }!!.size)
        val freshHtml = freshIndex.toString(Charsets.UTF_8)
        val freshCss = freshStyles.toString(Charsets.UTF_8)
        assertTrue(freshCss.contains("left: 177px"))
        assertTrue(freshCss.contains("top: 704.48px"))
        assertTrue(freshCss.contains("left: 137.52px"))
        assertTrue(freshCss.contains("top: 799.38px"))
        assertFalse(freshCss.contains("left: 169px"))
        assertFalse(freshCss.contains("left: 114.52px"))
        assertTrue(freshHtml.contains("afb2763c62bf392a85af279197d1d5565fa85f06.png"))
        assertTrue(freshHtml.contains("47957333561af0e94fa3ef6c74f521ed.png"))
        assertTrue(freshHtml.contains("e5990d3414b1179ad07f64519d5533ed7ae3d697.png"))
        assertTrue(freshHtml.contains("67c1100cdb4c03a2b749d557a290928a.png"))
        assertTrue(freshHtml.contains("c1628e610c7082dff37e7b0cefaaded3988abe12.png"))
        assertTrue(freshHtml.contains("4ad34a2f1fda9cbe5c7f85a158a1c563117a4011.png"))
        assertFalse(freshHtml.contains("aa35fb311e0316ee326e040ea303200e1269447a.png"))
        assertFalse(freshHtml.contains("d6f7e678ab59015c3e072cfab44ae1b1e6d1ddd6.png"))
        assertFalse(freshHtml.contains("46c63a145e5b04f7c0da86a6813466bc930e74cc.png"))
        assertFalse(freshHtml.contains("6ebcd0251b0ba3e503e5db6b48c9850519f4601b.png"))
        val roles = listOf(
            "progress-ring.png" to "afb2763c62bf392a85af279197d1d5565fa85f06.png",
            "check.png" to "47957333561af0e94fa3ef6c74f521ed.png",
            "sprout-muted.png" to "e5990d3414b1179ad07f64519d5533ed7ae3d697.png",
            "plus-node.png" to "67c1100cdb4c03a2b749d557a290928a.png",
            "sprout.png" to "c1628e610c7082dff37e7b0cefaaded3988abe12.png",
            "ripple.png" to "4ad34a2f1fda9cbe5c7f85a158a1c563117a4011.png",
        )
        roles.forEach { (name, hash) ->
            val bridge = File(fresh, "images/$hash").readBytes()
            val android = repoFile("apps/android/app/src/main/assets/pack-detail-v1/$name").readBytes()
            val iosAsset = repoFile("apps/ios/Qlutch/PackDetailAssets/$name").readBytes()
            assertEquals(md5(bridge), md5(android))
            assertEquals(md5(bridge), md5(iosAsset))
        }
        val logic = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPageLogic.kt").readText()
        assertTrue(logic.contains("177f"))
        assertTrue(logic.contains("704.48f"))
        assertTrue(logic.contains("137.52f"))
        assertTrue(logic.contains("799.38f"))
        assertTrue(ios.contains("logicRelationLeft: CGFloat = 177"))
        assertTrue(ios.contains("logicRelationTop: CGFloat = 704.48"))
        assertTrue(ios.contains("addPointLeft: CGFloat = 137.52"))
        assertTrue(ios.contains("addPointTop: CGFloat = 799.38"))
        assertTrue(page.contains("nodeTitleGap"))
        assertTrue(page.contains("addPointTitleGap"))
        assertTrue(page.contains("addPointTitleTopInset"))
        assertTrue(ios.contains("nodeTitleGap"))
        assertTrue(ios.contains("addPointTitleGap"))
        assertTrue(ios.contains("addPointTitleTopInset"))
        val gradle = repoFile("apps/android/app/build.gradle.kts").readText()
        assertTrue(gradle.contains("versionName = \"0.1.29\""))
        assertTrue(gradle.contains("versionCode = 129"))
        val environments = repoFile("config/environments.json").readText()
        assertTrue(environments.contains("\"apiBaseUrl\": \"https://qlutch-test.strict-rabbit.com\""))
        assertFalse(gradle.contains("http://10.0.2.2:4710"))
        assertFalse(gradle.contains("47.93.180.37"))
        val home = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt").readText()
        val iosHome = repoFile("apps/ios/Qlutch/ContentView.swift").readText()
        assertTrue(home.contains("LearnFlowLogic.resolveStartPackId"))
        assertTrue(home.contains("openPointPickOnArrive = true"))
        assertTrue(iosHome.contains("LearnFlowLogic.resolveStartPackId"))
        assertTrue(iosHome.contains("openPointPickOnArrive = true"))
    }

    private fun md5(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("MD5").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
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
