package cn.com.qlutch.app.flow

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 发码冷却 / 限流（RATE_LIMITED）提示：服务端在 details.retry_after_seconds 给出剩余等待秒数，
 * 图形验证弹框把它拼成「操作过于频繁，请 N 秒后重试」/「请 N 分钟后再试」，而不是笼统的「操作过于频繁」。
 */
class RateLimitedCopyTest {
    @Test
    fun rateLimitedLineShowsTheRemainingWait() {
        assertEquals("操作过于频繁，请 7 秒后重试", rateLimitedLine(7))
        assertEquals("操作过于频繁，请 1 秒后重试", rateLimitedLine(1))
        assertEquals("操作过于频繁，请 59 秒后重试", rateLimitedLine(59))
        assertEquals("操作过于频繁，请 1 分钟后再试", rateLimitedLine(60))
        assertEquals("操作过于频繁，请 2 分钟后再试", rateLimitedLine(61))
        assertEquals("操作过于频繁，请 10 分钟后再试", rateLimitedLine(600))
        assertEquals("操作过于频繁", rateLimitedLine(0, "操作过于频繁"))
        assertEquals("操作过于频繁，请稍后再试", rateLimitedLine(0))
        assertEquals("操作过于频繁，请稍后再试", rateLimitedLine(-3))
    }

    @Test
    fun captchaFailureLineUsesTheServerWaitForRateLimited() {
        assertEquals("操作过于频繁，请 7 秒后重试", captchaFailureLine("RATE_LIMITED", "操作过于频繁", 7))
        assertEquals("操作过于频繁", captchaFailureLine("RATE_LIMITED", "操作过于频繁"))
        assertEquals("操作过于频繁，请 10 分钟后再试", captchaFailureLine("RATE_LIMITED", "操作过于频繁", 600))
        assertEquals("图形验证不正确", captchaFailureLine("AUTH_CAPTCHA_INVALID", "图形验证不正确", 0))
        assertEquals("图形验证不正确", captchaFailureLine("AUTH_CAPTCHA_INVALID", ""))
        assertEquals("没有通过验证", captchaFailureLine("SOMETHING_ELSE", ""))
    }

    @Test
    fun retryAfterSecondsIsReadFromTheErrorDetails() {
        assertEquals(7, retryAfterSecondsOf("{\"retry_after_seconds\":7}"))
        assertEquals(600, retryAfterSecondsOf("{\"retry_after_seconds\": 600}"))
        assertEquals(0, retryAfterSecondsOf("{}"))
        assertEquals(0, retryAfterSecondsOf(""))
        assertEquals(0, retryAfterSecondsOf(null))
        assertEquals(0, retryAfterSecondsOf("not json"))
    }

    @Test
    fun bothPlatformsCarryRetryAfterIntoTheCaptchaSheetCopy() {
        val api = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/flow/IdentityApi.kt").readText()
        assertTrue(api.contains("val retryAfterSeconds: Int = 0,"))
        assertTrue(api.contains("Failure(error.code, error.message, retryAfterSecondsOf(error.details))"))
        assertTrue(api.contains("Failure(code, \"\", retryAfterSecondsOf(text))"))
        assertTrue(api.contains("ApiOutcome.Err(code, failure.code, failure.message, failure.retryAfterSeconds)"))
        val captcha = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/flow/CaptchaSheet.kt").readText()
        assertTrue(captcha.contains("internal fun rateLimitedLine(seconds: Int, serverMessage: String = \"\"): String"))
        assertTrue(captcha.contains("internal fun captchaFailureLine(code: String, serverMessage: String, retryAfterSeconds: Int = 0): String"))
        assertTrue(captcha.contains("if (code == \"RATE_LIMITED\") return rateLimitedLine(retryAfterSeconds, serverMessage)"))
        assertEquals(3, Regex("captchaFailureLine\\(outcome\\.code, outcome\\.message, outcome\\.retryAfterSeconds\\)").findAll(captcha).count())

        val client = repoFile("apps/ios/Qlutch/Flow/IdentityClient.swift").readText()
        assertTrue(client.contains("case err(Int, String, String, Int)"))
        assertTrue(client.contains("func retryAfterSeconds(from details: QlutchJSON?) -> Int"))
        assertTrue(client.contains("return .err(status, code, message, retryAfterSeconds(from: body?.error.details))"))
        val iosCaptcha = repoFile("apps/ios/Qlutch/Flow/CaptchaSheet.swift").readText()
        assertTrue(iosCaptcha.contains("func rateLimitedLine(seconds: Int, serverMessage: String = \"\") -> String"))
        assertTrue(iosCaptcha.contains("func captchaFailureLine(code: String, serverMessage: String, retryAfterSeconds: Int = 0) -> String"))
        assertTrue(iosCaptcha.contains("if code == \"RATE_LIMITED\" { return rateLimitedLine(seconds: retryAfterSeconds, serverMessage: serverMessage) }"))
        assertEquals(2, Regex("case \\.err\\(_, let code, let serverMessage, let retryAfter\\):").findAll(iosCaptcha).count())
        assertTrue(iosCaptcha.contains("captchaFailureLine(code: code, serverMessage: serverMessage, retryAfterSeconds: retryAfter)"))
    }

    private fun repoFile(relative: String): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(8) {
            val candidate = File(dir, relative)
            if (candidate.exists()) return candidate
            dir = dir.parentFile ?: return candidate
        }
        error("missing $relative")
    }
}
