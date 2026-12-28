package cn.com.qlutch.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

class TopToastLogicTest {
    @Test
    fun scaleIsComputedOnceAndCapsAt430() {
        assertEquals(1f, topToastScale(390f), 0.0001f)
        assertEquals(360f / 390f, topToastScale(360f), 0.0001f)
        assertEquals(430f / 390f, topToastScale(800f), 0.0001f)
        assertEquals(topToastPx(358f, topToastScale(390f)), 358f, 0.001f)
        assertEquals(16f, (390f - topToastBarMax(1f)) / 2f, 0.001f)
        assertEquals(358f, topToastBarMax(1f), 0.001f)
        assertEquals(300f, topToastTextMax(1f, manual = false), 0.001f)
        assertEquals(274f, topToastTextMax(1f, manual = true), 0.001f)
        assertTrue(topToastTextMax(1f, false) < topToastBarMax(1f))
        assertEquals(TopToastLogic.TOP_BAR + TopToastLogic.TOP_GAP, TopToastLogic.REST_Y, 0.001f)
        assertEquals(TopToastLogic.TOP_BAR, topToastChrome(TopToastAnchor.TopBar), 0.001f)
        assertEquals(0f, topToastChrome(TopToastAnchor.StatusBar), 0.001f)
        assertEquals(0f, authLogoClearanceDp(false, 46f, 1f), 0.001f)
        assertEquals(6f, authLogoClearanceDp(true, 46f, 1f), 0.001f)
        assertEquals(18f, authLogoClearanceDp(true, 58f, 1f), 0.001f)
        assertEquals(0f, authLogoClearanceDp(true, 20f, 1f), 0.001f)
    }

    @Test
    fun cardDoesNotReadScreenWidthAgain() {
        val ui = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/TopToast.kt").readText()
        val card = ui.substringAfter("private fun TopToastCard(").substringBefore("private fun TopToastBadge(")
        assertFalse(card.contains("screenWidthDp"))
        assertFalse(card.contains("topToastScale"))
        assertTrue(card.contains("topToastPx"))
        assertTrue(card.contains("Color.White"))
        assertTrue(card.contains("widthIn(max = topToastBarMax"))
        assertTrue(card.contains("Alignment.CenterVertically"))
        assertFalse(card.contains(".weight(1f)"))
        assertFalse(card.contains(".width(topToastPx(TopToastLogic.BAR_WIDTH"))
        assertTrue(ui.contains("topToastChrome("))
        val badge = ui.substringAfter("private fun TopToastBadge(").substringBefore("private fun TopToastClose(")
        assertTrue(badge.contains("Alignment.Center"))
        assertTrue(badge.contains("TopToastLogic.GLYPH"))
        assertTrue(badge.contains("left = 2.3f"))
        val ios = repoFile("apps/ios/Qlutch/UI/TopToast.swift").readText()
        assertTrue(ios.contains("func authLogoClearance"))
        assertTrue(ios.contains("func chrome("))
        assertTrue(ios.contains("func textMaxWidth"))
        assertTrue(ios.contains("QlutchDarkTheme.surface(Color.white)"))
        assertTrue(ios.contains("HStack(alignment: .center"))
        assertTrue(ios.contains("TopToastLogic.glyph"))
        assertFalse(ios.contains(".frame(width: TopToastLogic.px(TopToastLogic.barWidth"))
        val host = ui.substringAfter("fun TopToastHost(").substringBefore("private fun TopToastCard(")
        assertEquals(1, host.split("topToastScale(").size - 1)
    }

    @Test
    fun motionMatchesTheBridgeCurveAndReducedMotionDoesNotSlide() {
        assertEquals(0.0, unitBezier(0.2, 0.8, 0.2, 1.0, 0.0), 0.0001)
        assertEquals(1.0, unitBezier(0.2, 0.8, 0.2, 1.0, 1.0), 0.0001)
        assertEquals(0.7673, unitBezier(0.2, 0.8, 0.2, 1.0, 0.25), 0.01)
        assertEquals(0.9461, unitBezier(0.2, 0.8, 0.2, 1.0, 0.5), 0.01)
        val start = topToastFrame(0, 58f, reduceMotion = false)
        assertEquals(-(58f + 8f), start.translationDesign, 0.01f)
        assertEquals(0f, start.alpha, 0.01f)
        assertFalse(start.settled)
        val end = topToastFrame(240, 58f, reduceMotion = false)
        assertEquals(0f, end.translationDesign, 0.01f)
        assertEquals(1f, end.alpha, 0.01f)
        assertTrue(end.settled)
        val reduced = topToastFrame(0, 58f, reduceMotion = true)
        assertEquals(0f, reduced.translationDesign, 0.01f)
        assertEquals(0f, reduced.alpha, 0.01f)
        val reducedEnd = topToastFrame(190, 46f, reduceMotion = true)
        assertEquals(0f, reducedEnd.translationDesign, 0.01f)
        assertTrue(reducedEnd.settled)
        assertEquals(240L + 3000L, topToastHideAt(1_000L, false) - 1_000L)
        assertEquals(190L + 3000L, topToastHideAt(1_000L, true) - 1_000L)
    }

    @Test
    fun oneToastReplacesThePreviousAndManualDoesNotAutoHide() {
        val board = TopToastBoard()
        val first = board.show(TopToastSignal(TopToastKind.Warning, "功能待开放"), 0L)
        val second = board.show(loginSuccessToast(), 500L)
        assertEquals(second.id, board.current?.id)
        assertFalse(first.id == board.current?.id)
        assertEquals("登录成功", board.current?.message)
        board.dismissIfDue(500L + 240L + 2999L, false)
        assertEquals(second.id, board.current?.id)
        board.dismissIfDue(500L + 240L + 3000L, false)
        assertNull(board.current)
        val manual = board.show(TopToastSignal(TopToastKind.Error, "上传没有完成", TopToastMode.Manual), 0L)
        board.dismissIfDue(10_000L, false)
        assertEquals(manual.id, board.current?.id)
        board.dismiss(manual.id)
        assertNull(board.current)
    }

    @Test
    fun authCopyUsesServerChineseAndHidesCodes() {
        val invalid = authToast("AUTH_OTP_INVALID", "验证码不正确")
        assertEquals(TopToastKind.Warning, invalid?.kind)
        assertEquals("验证码不正确", invalid?.message)
        assertEquals(TopToastKind.Warning, authToast("AUTH_OTP_EXPIRED", "验证码已过期")?.kind)
        assertEquals(TopToastKind.Warning, authToast("AUTH_OTP_MAX_ATTEMPTS", "验证码尝试次数已用尽")?.kind)
        assertEquals(TopToastKind.Warning, authToast("RATE_LIMITED", "操作过于频繁")?.kind)
        val bare = authToast("AUTH_OTP_INVALID", "")
        assertEquals("服务暂时不可用", bare?.message)
        assertEquals(TopToastKind.Error, authToast("INTERNAL", "")?.kind)
        assertEquals("服务暂时不可用", authToast("INTERNAL", "SocketTimeoutException")?.message)
        assertEquals("服务暂时不可用", transportToast().message)
        assertEquals("登录已失效", userFacingMessage("AUTH_EXPIRED", ""))
        assertEquals("登录已失效", userFacingMessage("AUTH_EXPIRED", "登录已失效"))
        assertNull(authToast("AUTH_ACCOUNT_NOT_FOUND", "该手机号还没有账号"))
        assertNull(authToast("AUTH_ACCOUNT_EXISTS", "账号已存在"))
        assertEquals("登录成功", loginSuccessToast().message)
        assertEquals(TopToastKind.Success, loginSuccessToast().kind)
        assertEquals(TopToastMode.Auto, loginSuccessToast().mode)
        assertFalse(bare!!.message.contains("AUTH_"))
    }

    @Test
    fun capsuleKindsKeepTheOriginalSentence() {
        assertEquals(TopToastKind.Warning, capsuleKind("功能尚未开放"))
        assertEquals(TopToastKind.Warning, capsuleKind("功能待开放"))
        assertEquals(TopToastKind.Warning, capsuleKind("功能待开发"))
        assertEquals(TopToastKind.Warning, capsuleKind("功能待开始"))
        assertEquals(TopToastKind.Warning, capsuleKind("设置入口已留，设置页不在本包"))
        assertEquals(TopToastKind.Warning, capsuleKind("查看全部只留入口，落地页不在本包"))
        assertEquals(TopToastKind.Warning, capsuleKind("缺少必填字段"))
        assertEquals(TopToastKind.Warning, capsuleKind("找不到对应内容"))
        assertEquals(TopToastKind.Error, capsuleKind("上传没有完成"))
        assertEquals(TopToastKind.Error, capsuleKind("服务暂时不可用"))
        assertEquals("上传没有完成", capsuleToast("上传没有完成")?.message)
        assertNull(capsuleToast("  "))
    }

    @Test
    fun iconsMatchThe2254BridgeFiles() {
        val root = "design/bridge-export/d04-top-toast-20261209-2254/svgs"
        assertEquals(pathOf("$root/1tf8bci.svg"), TopToastLogic.CHECK_PATH)
        assertEquals(pathOf("$root/1rsblqa.svg"), TopToastLogic.X_PATH)
        assertEquals(pathOf("$root/1e3k75m.svg"), TopToastLogic.WARNING_PATH)
        assertEquals(pathOf("$root/1kfau6f.svg"), TopToastLogic.CLOSE_A_PATH)
        assertEquals(pathOf("$root/10j0k9z.svg"), TopToastLogic.CLOSE_B_PATH)
        val html = repoFile("design/bridge-export/d04-top-toast-20261209-2254/index.html").readBytes()
        val css = repoFile("design/bridge-export/d04-top-toast-20261209-2254/styles.css").readBytes()
        assertEquals("33c3bd4b79be99cfd16486294a806d658f26104202c9b4dcb6a1fefe94ec9443", sha256(html))
        assertEquals("2518341410de3aac4ea97226957359f1db9763f8e290d199312a83e03fab5b60", sha256(css))
        val ios = repoFile("apps/ios/Qlutch/UI/TopToast.swift").readText()
        assertTrue(ios.contains(TopToastLogic.CHECK_PATH))
        assertTrue(ios.contains(TopToastLogic.X_PATH))
        assertTrue(ios.contains(TopToastLogic.WARNING_PATH))
        assertTrue(ios.contains("cubic-bezier") || ios.contains("0.2, 0.8, 0.2, 1"))
        assertTrue(ios.contains("NotoSansSC-SemiBold"))
        assertTrue(abs(TopToastLogic.APPEAR_MS - 240L) < 1)
    }

    private fun pathOf(relative: String): String {
        val text = repoFile(relative).readText()
        val start = text.indexOf("d=\"") + 3
        return text.substring(start, text.indexOf('"', start))
    }

    private fun sha256(bytes: ByteArray): String {
        return java.security.MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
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
