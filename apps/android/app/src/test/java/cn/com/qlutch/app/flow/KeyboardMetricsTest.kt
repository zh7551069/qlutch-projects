package cn.com.qlutch.app.flow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class KeyboardMetricsTest {
    @Test
    fun uncompressedWindowLiftsByTheImeWhenTheVisibleFrameDoesNotMove() {
        // adjustNothing + edge-to-edge: the view stays full height, raw stays on the nav bar.
        assertEquals(
            900,
            keyboardOverlapPx(
                viewHeight = 2400,
                screenHeight = 2400,
                restHeight = 2400,
                imeBottom = 900,
                navBottom = 48,
                rawCovered = 48,
            ),
        )
    }

    @Test
    fun visibleFrameAndImeAreOneReadingNotASum() {
        assertEquals(
            900,
            keyboardOverlapPx(
                viewHeight = 2400,
                screenHeight = 2400,
                restHeight = 2400,
                imeBottom = 900,
                navBottom = 48,
                rawCovered = 900,
            ),
        )
        assertEquals(
            880,
            keyboardOverlapPx(
                viewHeight = 2400,
                screenHeight = 2400,
                restHeight = 2400,
                imeBottom = 0,
                navBottom = 48,
                rawCovered = 880,
            ),
        )
    }

    @Test
    fun aSliverOfVisibleFrameDoesNotHideTheIme() {
        assertEquals(
            900,
            keyboardOverlapPx(
                viewHeight = 2400,
                screenHeight = 2400,
                restHeight = 2400,
                imeBottom = 900,
                navBottom = 48,
                rawCovered = 60,
            ),
        )
    }

    @Test
    fun compressedWindowDoesNotLiftAgain() {
        assertEquals(
            0,
            keyboardOverlapPx(
                viewHeight = 1500,
                screenHeight = 2400,
                restHeight = 2400,
                imeBottom = 900,
                navBottom = 48,
                rawCovered = 0,
            ),
        )
        // Keyboard was already open, so there is no resting height yet.
        assertEquals(
            0,
            keyboardOverlapPx(
                viewHeight = 1500,
                screenHeight = 2400,
                restHeight = 0,
                imeBottom = 900,
                navBottom = 48,
                rawCovered = 900,
            ),
        )
        // Window lost almost the whole keyboard. A nav-sized remainder is not a second lift.
        assertEquals(
            0,
            keyboardOverlapPx(
                viewHeight = 1548,
                screenHeight = 2400,
                restHeight = 2400,
                imeBottom = 900,
                navBottom = 48,
                rawCovered = 0,
            ),
        )
    }

    @Test
    fun partialCompressionLiftsOnlyTheUncoveredPart() {
        assertEquals(
            500,
            keyboardOverlapPx(
                viewHeight = 2000,
                screenHeight = 2400,
                restHeight = 2400,
                imeBottom = 900,
                navBottom = 48,
                rawCovered = 0,
            ),
        )
    }

    @Test
    fun statusBarGapIsNotTreatedAsCompression() {
        assertEquals(
            900,
            keyboardOverlapPx(
                viewHeight = 2300,
                screenHeight = 2400,
                restHeight = 2300,
                imeBottom = 900,
                navBottom = 48,
                rawCovered = 0,
            ),
        )
        assertEquals(2300, keyboardRestHeight(0, 2300, 2400, 48, visible = false))
        assertEquals(2400, keyboardRestHeight(2400, 1500, 2400, 48, visible = true))
        assertEquals(2400, keyboardRestHeight(2400, 1500, 2400, 48, visible = false))
    }

    @Test
    fun hiddenKeyboardStaysDown() {
        assertEquals(
            0,
            keyboardOverlapPx(
                viewHeight = 2400,
                screenHeight = 2400,
                restHeight = 2400,
                imeBottom = 0,
                navBottom = 48,
                rawCovered = 48,
            ),
        )
        assertFalse(keyboardVisible(0, 48, 48))
        assertTrue(keyboardVisible(900, 48, 0))
    }

    @Test
    fun captchaKeepsTheSheetInsetAndBothPlatformsReadTheKeyboard() {
        val activity = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/flow/FlowActivity.kt").readText()
        val captcha = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/flow/CaptchaSheet.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/Flow/CaptchaSheet.swift").readText()
        assertTrue(activity.contains("WindowInsets.ime"))
        assertTrue(activity.contains("keyboardOverlapPx("))
        assertFalse(activity.contains("shrunk -> 0"))
        assertTrue(captcha.contains("bottomInset = keyboardPad"))
        assertTrue(ios.contains("bottomInset: keyboardOverlap"))
        assertTrue(ios.contains("CaptchaKeyboardLift"))
        assertTrue(ios.contains("captchaKeyboardLift("))
        assertTrue(ios.contains("keyboardLayoutGuide"))
        assertFalse(ios.contains("UIScreen.main.bounds"))
        val sheet = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicSheet.kt").readText()
        assertTrue(sheet.contains("const val RADIUS = 32f"))
    }

    @Test
    fun otpDoesNotPadTheKeyboardAgainInsideTheBoard() {
        val activity = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/flow/FlowActivity.kt").readText()
        val board = activity.substringAfter("private fun Board(").substringBefore("private fun AuthBody(")
        assertTrue(board.contains("windowInsetsPadding(WindowInsets.safeDrawing)"))
        val otp = activity.substringAfter("private fun OtpScreen(").substringBefore("private fun NoAccountScreen(")
        assertFalse(otp.contains("padding(bottom = keyboardPad)"))
        assertTrue(otp.contains("rememberKeyboardMetrics()"))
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
