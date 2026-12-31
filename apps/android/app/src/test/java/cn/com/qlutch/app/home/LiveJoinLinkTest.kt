package cn.com.qlutch.app.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LiveJoinLinkTest {
    @Test
    fun parseLiveJoinCode() {
        assertEquals("ABCDEF", PackPageLogic.parseLiveJoinCode("qlutch://live/join?code=abcdef"))
        assertEquals("ABCDEF", PackPageLogic.parseLiveJoinCode("qlutch://live/join/ABCDEF"))
        assertNull(PackPageLogic.parseLiveJoinCode("qlutch://pack/pack_abc"))
        assertNull(PackPageLogic.parseLiveJoinCode("qlutch://live/other?code=ABCDEF"))
    }
}
