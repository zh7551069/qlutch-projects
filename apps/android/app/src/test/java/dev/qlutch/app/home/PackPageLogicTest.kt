package dev.qlutch.app.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PackPageLogicTest {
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
    fun packSheetRecordingSaveOpensTheCurrentPack() {
        assertEquals(listOf("拍照", "PDF", "视频链接", "ISBN", "书名"), ImportSheetLogic.plusEntries)
        assertFalse(ImportSheetLogic.plusEntries.contains("录音"))
        assertEquals(listOf("视频", "笔记", "录音", "知识包"), ImportSheetLogic.moreEntries)
        val packs = PackPageLogic.sheetPacks("pack_1", "量子力学入门")
        assertEquals(listOf(KnownPack("pack_1", "量子力学入门")), packs)
        val opened = ImportSheetLogic.withPacks(ImportSheetLogic.start(ImportEntry.More), packs)
        val recording = ImportSheetLogic.reduce(opened, ImportEvent.More("录音")).first
        assertEquals(ImportSheetLogic.ID_RECORD, ImportSheetLogic.frameId(recording))
        assertEquals("pack_1", recording.selectedPackId)
        assertEquals("量子力学入门", ImportSheetLogic.recordPackTitle(recording))
        val saved = ImportSheetLogic.reduce(recording, ImportEvent.SaveRecording)
        val command = saved.second as ImportCommand.OpenRecording
        assertEquals("pack_1", command.packId)
        assertEquals("量子力学入门", command.title)
        assertFalse(saved.first.presented)
        val empty = ImportSheetLogic.withPacks(ImportSheetLogic.start(ImportEntry.Plus), emptyList())
        val blocked = ImportSheetLogic.reduce(ImportSheetLogic.reduce(empty, ImportEvent.More("录音")).first, ImportEvent.SaveRecording)
        assertNull(blocked.second)
    }
}
