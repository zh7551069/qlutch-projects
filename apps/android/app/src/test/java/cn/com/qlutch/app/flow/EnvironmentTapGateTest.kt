package cn.com.qlutch.app.flow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EnvironmentTapGateTest {
    @Test
    fun fiveLightTapsInsideTheWindowOpenTheSheet() {
        val gate = EnvironmentTapGate()
        assertFalse(gate.lightTap(0))
        assertFalse(gate.lightTap(100))
        assertFalse(gate.lightTap(200))
        assertFalse(gate.lightTap(300))
        assertTrue(gate.lightTap(400))
        assertFalse(gate.lightTap(500))
    }

    @Test
    fun gapOver500RestartsAtTheCurrentTap() {
        val gate = EnvironmentTapGate()
        assertFalse(gate.lightTap(0))
        assertFalse(gate.lightTap(500))
        assertFalse(gate.lightTap(1_001))
        assertFalse(gate.lightTap(1_100))
        assertFalse(gate.lightTap(1_200))
        assertFalse(gate.lightTap(1_300))
        assertTrue(gate.lightTap(1_400))
    }

    @Test
    fun spanOverThreeSecondsRestartsAtTheCurrentTap() {
        val gate = EnvironmentTapGate(adjacentMillis = 10_000)
        assertFalse(gate.lightTap(0))
        assertFalse(gate.lightTap(1_000))
        assertFalse(gate.lightTap(2_000))
        assertFalse(gate.lightTap(3_001))
        assertFalse(gate.lightTap(3_100))
        assertFalse(gate.lightTap(3_200))
        assertFalse(gate.lightTap(3_300))
        assertTrue(gate.lightTap(3_400))
    }

    @Test
    fun swipeClearsAndIsNotCounted() {
        val gate = EnvironmentTapGate()
        assertFalse(gate.lightTap(0))
        assertFalse(gate.lightTap(100))
        gate.reset()
        assertFalse(gate.lightTap(200))
        assertFalse(gate.lightTap(300))
        assertFalse(gate.lightTap(400))
        assertFalse(gate.lightTap(500))
        assertTrue(gate.lightTap(600))
    }

    @Test
    fun defaultsMatchTheContract() {
        assertEquals(500L, EnvironmentTapGate.ADJACENT_MILLIS)
        assertEquals(3_000L, EnvironmentTapGate.SPAN_MILLIS)
        assertEquals(5, EnvironmentTapGate.REQUIRED)
    }

    @Test
    fun authPageListensWithoutConsumingAndTheSheetReusesPublicChoiceRows() {
        val activity = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/flow/FlowActivity.kt").readText()
        val auth = activity.substringAfter("private fun AuthScreen(").substringBefore("private fun TabChip(")
        assertTrue(auth.contains("PointerEventPass.Initial"))
        assertTrue(auth.contains("awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)"))
        assertFalse(auth.contains("consume()"))
        assertTrue(auth.contains("viewConfiguration.touchSlop"))
        val overlay = activity.substringAfter("overlay = {").substringBefore("when (place.route)")
        assertTrue(overlay.contains("sheet == \"environment\" && place.route == FlowRoute.AUTH"))
        assertTrue(overlay.contains("PublicSheet("))
        assertTrue(overlay.contains("ChoiceRow("))
        assertTrue(overlay.contains("\"选择环境\""))
        assertTrue(overlay.contains("ApiConfig.select(id)"))
        assertTrue(overlay.contains("bearer = \"\""))
        assertFalse(overlay.contains("api."))
        val flow = repoFile("apps/ios/Qlutch/Flow/FlowView.swift").readText()
        val iosAuth = flow.substringAfter("private var auth:").substringBefore("private var otp:")
        assertTrue(iosAuth.contains("EnvironmentTapCatcher"))
        assertTrue(flow.contains("sheet == \"environment\", route == .auth"))
        assertTrue(flow.contains("ChoiceRow(label: ApiConfig.label(for: id)"))
        assertTrue(flow.contains("ApiConfig.select(id)"))
        assertTrue(flow.contains("bearer = \"\""))
        val iosGate = repoFile("apps/ios/Qlutch/Flow/EnvironmentTapGate.swift").readText()
        assertTrue(iosGate.contains("simultaneousGesture"))
        assertTrue(iosGate.contains("CACurrentMediaTime()"))
        assertFalse(iosGate.contains("Date()"))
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
