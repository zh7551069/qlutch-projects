package cn.com.qlutch.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiProblemTest {
    @Test
    fun authExpiredKeepsTheServerCopyAndAsksForLogin() {
        val problem = ApiProblem(401, "AUTH_EXPIRED", "登录已失效")
        assertTrue(problem.authExpired)
        assertEquals("AUTH_EXPIRED", problem.code)
        assertEquals("登录已失效", problem.displayMessage)
    }

    @Test
    fun blankAuthExpiredStillUsesTheOfficialCopy() {
        val problem = ApiProblem(401, "AUTH_EXPIRED", "  ")
        assertTrue(problem.authExpired)
        assertEquals("登录已失效", problem.displayMessage)
    }

    @Test
    fun otherFailuresStayTheirOwnCopy() {
        val internal = ApiProblem(500, "INTERNAL", "服务暂时不可用")
        assertFalse(internal.authExpired)
        assertEquals("服务暂时不可用", internal.displayMessage)
        val other = ApiProblem(401, "AUTH_INVALID", "未登录")
        assertFalse(other.authExpired)
        assertEquals("未登录", other.displayMessage)
    }

    @Test
    fun relaySendsLoginInsteadOfTheUnavailableToast() {
        var login = ""
        var notice = ""
        relayFailure("AUTH_EXPIRED", "登录已失效", { login = it }, { notice = it })
        assertEquals("登录已失效", login)
        assertEquals("", notice)
        login = ""
        relayFailure("INTERNAL", "", { login = it }, { notice = it })
        assertEquals("", login)
        assertEquals("服务暂时不可用", notice)
    }
}
