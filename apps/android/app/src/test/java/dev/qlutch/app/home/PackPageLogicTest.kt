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
}
