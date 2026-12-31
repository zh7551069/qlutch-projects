package cn.com.qlutch.app.live

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveRulesTest {
    @Test
    fun toastMapsPlanCopy() {
        assertEquals(LiveRules.NO_PACK, LiveRules.toastForCode("LIVE_NO_PACK"))
        assertEquals(LiveRules.BAD_CODE, LiveRules.toastForCode("LIVE_BAD_CODE"))
        assertEquals(LiveRules.ROOM_FULL, LiveRules.toastForCode("LIVE_ROOM_FULL"))
        assertEquals(LiveRules.ALREADY_STARTED, LiveRules.toastForCode("LIVE_ALREADY_STARTED"))
        assertEquals(LiveRules.ABORTED, LiveRules.toastForCode("LIVE_ABORTED"))
    }

    @Test
    fun startNeedsOpponent() {
        assertFalse(LiveRules.canStart(0, true))
        assertTrue(LiveRules.canStart(1, true))
        assertFalse(LiveRules.canStart(2, false))
    }

    @Test
    fun clampQuestions() {
        assertEquals(5, LiveRules.clampQuestionCount(1))
        assertEquals(20, LiveRules.clampQuestionCount(99))
        assertEquals(10, LiveRules.clampQuestionCount(10))
    }

    @Test
    fun packGate() {
        assertEquals(PackGateResult.None, LiveRules.hasOwnedPack(0, true))
        assertEquals(PackGateResult.Ok, LiveRules.hasOwnedPack(2, true))
        assertEquals(PackGateResult.NotReady, LiveRules.hasOwnedPack(null, false))
    }
}
