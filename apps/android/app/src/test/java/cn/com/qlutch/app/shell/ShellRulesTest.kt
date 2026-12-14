package cn.com.qlutch.app.shell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShellRulesTest {
    @Test
    fun sheetCountUsesCardCountOnly() {
        assertEquals("0 张", ShellRules.sheetCount(0))
        assertEquals("12 张", ShellRules.sheetCount(12))
        assertFalse(ShellRules.sheetCount(12).contains("考点"))
    }

    @Test
    fun demoRowsCannotOpenPackPage() {
        assertFalse(ShellRules.canOpenPack(null))
        assertFalse(ShellRules.canOpenPack(""))
        assertTrue(ShellRules.canOpenPack("pack_real"))
    }

    @Test
    fun giftQuantityIsNotStuckAtTheDrawnFive() {
        assertEquals(1, ShellRules.giftQuantity(0))
        assertEquals(1, ShellRules.giftQuantity(1))
        assertEquals(5, ShellRules.giftQuantity(5))
        assertEquals(6, ShellRules.giftQuantity(6))
        assertTrue(ShellRules.insufficientCoins("WALLET_INSUFFICIENT_COINS"))
        assertFalse(ShellRules.insufficientCoins("CONFLICT"))
    }

    @Test
    fun copyTitleMatchesTheServerShape() {
        assertEquals("「金字塔原理」副本", ShellRules.copyTitle("金字塔原理"))
        assertEquals("edit", ShellRules.permissionCode("编辑权限"))
        assertEquals("view", ShellRules.permissionCode("查看权限"))
        assertFalse(ShellRules.peerSubmittable(null))
        assertFalse(ShellRules.peerSubmittable(""))
        assertTrue(ShellRules.peerSubmittable("usr_abc"))
    }

    @Test
    fun missingDesignCopyIsDistinctFromLiveAndMe() {
        assertEquals("功能待开始", ShellCopy.notStarted)
        assertEquals("功能待开放", ShellCopy.pending)
        assertEquals("再答 N 题即可解锁", ShellCopy.practiceSub)
        assertFalse(ShellCopy.practiceSub.contains("173"))
    }
}
