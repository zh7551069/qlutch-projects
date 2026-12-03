package dev.qlutch.app.home

import dev.qlutch.app.encodeQuery
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PackPageLogicTest {
    @Test
    fun openingTheMapDoesNotNetworkOnTheMainThread() {
        val packPage = repoFile("apps/android/app/src/main/java/dev/qlutch/app/home/PackPage.kt").readText()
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

        val packPage = repoFile("apps/android/app/src/main/java/dev/qlutch/app/home/PackPage.kt").readText()
        assertTrue(packPage.contains("decidePackOpen"))
        assertTrue(packPage.contains("packPath/map"))
        assertTrue(packPage.contains("encodeQuery(packId)"))
        assertFalse(packPage.contains("PackSnapshot(missing = true) }"))
        assertFalse(packPage.contains("Charsets.UTF_8"))
        assertFalse(packPage.contains("StandardCharsets"))
        val wire = repoFile("apps/android/app/src/main/java/dev/qlutch/app/ApiWire.kt").readText()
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
    fun listDoesNotEnlargeCurrentGem() {
        assertEquals(80, PackPageLogic.gemSize(MapMode.PROGRESS, true))
        assertEquals(56, PackPageLogic.gemSize(MapMode.PROGRESS, false))
        assertEquals(56, PackPageLogic.gemSize(MapMode.LIST, true))
        assertEquals(56, PackPageLogic.gemSize(MapMode.LIST, false))
        assertEquals(4, PackPageLogic.pad(MapMode.LIST, 0))
        assertEquals(60, PackPageLogic.pad(MapMode.LIST, 1))
        assertEquals(48, PackPageLogic.pad(MapMode.PROGRESS, 1))
    }

    @Test
    fun currentComesFromServerFlag() {
        val nodes = listOf(
            PackNodeView("a", "point", "已掌握", 1, "mastered", 0, false),
            PackNodeView("b", "point", "量子叠加", 2, "unlearned", 0, false),
            PackNodeView("c", "point", "服务端当前", 8, "half_cleared", 0, true),
        )
        assertEquals("c", PackPageLogic.currentNode(nodes)?.id)
        assertEquals("攻克「服务端当前」· 开始刷题", PackPageLogic.buttonLabel(PackPageLogic.currentNode(nodes)))
        assertEquals("开始刷题", PackPageLogic.buttonLabel(null))
    }

    @Test
    fun appendImportKeepsTheOpenPack() {
        assertTrue(PackPageLogic.usesExistingPack("pack_1"))
        assertFalse(PackPageLogic.usesExistingPack(""))
        assertEquals("0 经验", PackPageLogic.experienceLine(0))
    }

    @Test
    fun packPagePlusRecordingRowSavesTheCurrentPack() {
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
        val packPage = repoFile("apps/android/app/src/main/java/dev/qlutch/app/home/PackPage.kt").readText()
        assertTrue(packPage.contains("entry = ImportEntry.Plus"))
        assertTrue(packPage.contains("includeRecording = true"))
        assertFalse(packPage.contains("\"录音\""))
        val home = repoFile("apps/android/app/src/main/java/dev/qlutch/app/home/HomeScreen.kt").readText()
        assertFalse(home.contains("includeRecording"))
        val sheet = repoFile("apps/android/app/src/main/java/dev/qlutch/app/home/ImportSheet.kt").readText()
        assertTrue(sheet.contains("plusLabels(includeRecording)"))
        assertTrue(sheet.contains("ImportEvent.More(label)"))
        val ios = repoFile("apps/ios/Qlutch/Home/PackPage.swift").readText()
        assertTrue(ios.contains("includeRecording: true"))
        assertTrue(ios.contains("entry: .plus"))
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
