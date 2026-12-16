package cn.com.qlutch.app.ui

import androidx.compose.ui.graphics.toArgb
import cn.com.qlutch.app.home.PackRingSpec
import cn.com.qlutch.app.home.tabDesignDp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ProgressRingTest {
    @Test
    fun percentAndFractionShareOneScaleAndOneIsNotAFullRing() {
        val percents = doubleArrayOf(0.0, 1.0, 50.0, 99.0, 100.0)
        val fractions = doubleArrayOf(0.0, 0.01, 0.5, 0.99, 1.0)
        for (index in percents.indices) {
            val fromPercent = ProgressRingMath.percent(percents[index])
            val fromFraction = ProgressRingMath.fraction(fractions[index])
            assertEquals(fractions[index], fromPercent.fraction, 1e-9)
            assertEquals(fromPercent.fraction, fromFraction.fraction, 1e-9)
            assertEquals(fromPercent.drawsProgress, fromFraction.drawsProgress)
            assertEquals(fromPercent.cap, fromFraction.cap)
            assertEquals(fractions[index] * 360.0, fromPercent.sweepDegrees, 1e-9)
        }

        val onePercent = ProgressRingProgress.percent(1).arc()
        val fullFraction = ProgressRingProgress.fraction(1.0).arc()
        assertEquals(ProgressRingProgress.Kind.Percent, ProgressRingProgress.percent(1).kind)
        assertEquals(ProgressRingProgress.Kind.Fraction, ProgressRingProgress.fraction(1.0).kind)
        assertEquals(1.0, ProgressRingProgress.percent(1).value, 0.0)
        assertEquals(1.0, ProgressRingProgress.fraction(1.0).value, 0.0)
        assertEquals(0.01, onePercent.fraction, 1e-9)
        assertEquals(3.6, onePercent.sweepDegrees, 1e-9)
        assertTrue(onePercent.drawsProgress)
        assertEquals(ProgressRingCap.Round, onePercent.cap)
        assertEquals(1.0, fullFraction.fraction, 0.0)
        assertEquals(360.0, fullFraction.sweepDegrees, 0.0)
        assertEquals(ProgressRingCap.Butt, fullFraction.cap)
        assertNotEquals(onePercent.fraction, fullFraction.fraction, 0.0)

        assertFalse(ProgressRingMath.percent(0.0).drawsProgress)
        assertFalse(ProgressRingMath.fraction(0.0).drawsProgress)
        assertEquals(0.0, ProgressRingMath.percent(0.0).sweepDegrees, 0.0)
        assertEquals(ProgressRingCap.Butt, ProgressRingMath.percent(100.0).cap)
        assertEquals(ProgressRingCap.Butt, ProgressRingMath.fraction(1.0).cap)
        assertTrue(ProgressRingMath.percent(100.0).drawsProgress)
        assertEquals(ProgressRingCap.Round, ProgressRingMath.percent(50.0).cap)
        assertEquals(ProgressRingCap.Round, ProgressRingMath.percent(99.0).cap)
        assertEquals(ProgressRingCap.Round, ProgressRingMath.fraction(0.99).cap)
        assertEquals(-90f, ProgressRingMath.START_DEGREES, 0f)
    }

    @Test
    fun outOfRangeValuesClampAndDoNotGuessTheUnit() {
        assertEquals(ProgressRingMath.percent(0.0), ProgressRingMath.percent(-20.0))
        assertEquals(ProgressRingMath.percent(100.0), ProgressRingMath.percent(140.0))
        assertEquals(ProgressRingMath.percent(100.0), ProgressRingMath.percent(Double.POSITIVE_INFINITY))
        assertEquals(ProgressRingMath.percent(0.0), ProgressRingMath.percent(Double.NEGATIVE_INFINITY))
        assertFalse(ProgressRingMath.percent(Double.NaN).drawsProgress)
        assertEquals(ProgressRingMath.fraction(0.0), ProgressRingMath.fraction(-0.4))
        assertEquals(ProgressRingMath.fraction(1.0), ProgressRingMath.fraction(2.0))
        assertEquals(ProgressRingMath.fraction(1.0), ProgressRingMath.fraction(Double.POSITIVE_INFINITY))
        assertEquals(ProgressRingMath.fraction(0.0), ProgressRingMath.fraction(Double.NEGATIVE_INFINITY))
        assertFalse(ProgressRingMath.fraction(Double.NaN).drawsProgress)
        assertEquals(0.01, ProgressRingMath.percent(1.0).fraction, 1e-9)
        assertEquals(1.0, ProgressRingMath.fraction(1.0).fraction, 0.0)
    }

    @Test
    fun everyDiameterStaysSquareAndStrokeStaysTheInput() {
        val diameters = floatArrayOf(12f, 28f, 36f, 80f, 160f)
        val strokes = floatArrayOf(1f, 3.1f, 3.4f, 8f)
        for (diameter in diameters) {
            for (stroke in strokes) {
                val box = ProgressRingMath.layout(diameter, stroke)
                assertEquals(diameter, box.width, 0f)
                assertEquals(diameter, box.height, 0f)
                assertEquals(box.width, box.height, 0f)
                assertEquals(stroke, box.stroke, 0f)
                assertEquals((diameter - stroke) / 2f, box.radius, 0.001f)
            }
        }
        val overflow = ProgressRingMath.layout(28f, 40f)
        assertEquals(28f, overflow.width, 0f)
        assertEquals(28f, overflow.height, 0f)
        assertEquals(40f, overflow.stroke, 0f)
        assertEquals(0f, overflow.radius, 0f)
        assertEquals(ProgressRingMath.layout(0f, 3f).width, ProgressRingMath.layout(0f, 3f).height, 0f)
    }

    @Test
    fun callersConvertOnceAndTheRingDoesNotScaleAgain() {
        assertEquals(28f, PackRingSpec.homeDiameter, 0f)
        assertEquals(3.1f, PackRingSpec.homeStroke, 0f)
        assertEquals(36f, PackRingSpec.mineDiameter, 0f)
        assertEquals(3.4f, PackRingSpec.mineStroke, 0f)
        assertEquals(0xFFE2E3E7.toInt(), PackRingSpec.homeTrack.toArgb())
        assertEquals(0xFF6C5CE7.toInt(), PackRingSpec.homeProgress.toArgb())
        assertEquals(0xFFE4E8F5.toInt(), PackRingSpec.mineTrack.toArgb())
        assertEquals(0xFF00BFA6.toInt(), PackRingSpec.mineProgress.toArgb())
        assertNotEquals(2.5f, PackRingSpec.homeStroke, 0f)

        assertEquals(28f, tabDesignDp(PackRingSpec.homeDiameter, 390f), 0.001f)
        assertEquals(3.1f, tabDesignDp(PackRingSpec.homeStroke, 390f), 0.001f)
        val narrowDiameter = tabDesignDp(PackRingSpec.homeDiameter, 360f)
        val narrowStroke = tabDesignDp(PackRingSpec.homeStroke, 360f)
        assertEquals(28f * 360f / 390f, narrowDiameter, 0.001f)
        assertEquals(3.1f * 360f / 390f, narrowStroke, 0.001f)
        val narrow = ProgressRingMath.layout(narrowDiameter, narrowStroke)
        assertEquals(narrowDiameter, narrow.width, 0.001f)
        assertEquals(narrowDiameter, narrow.height, 0.001f)
        assertEquals(narrowStroke, narrow.stroke, 0.001f)

        val wideDiameter = tabDesignDp(PackRingSpec.mineDiameter, 800f)
        val wideStroke = tabDesignDp(PackRingSpec.mineStroke, 800f)
        assertEquals(36f * 430f / 390f, wideDiameter, 0.001f)
        assertEquals(3.4f * 430f / 390f, wideStroke, 0.001f)
        val wide = ProgressRingMath.layout(wideDiameter, wideStroke)
        assertEquals(wide.width, wide.height, 0.001f)
        assertEquals(wideStroke, wide.stroke, 0.001f)
    }

    @Test
    fun bothPlatformsDrawFromTheResolvedArcWithoutASecondScale() {
        val android = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/ProgressRing.kt").readText()
        assertTrue(android.contains("value.coerceIn(0.0, 100.0) / 100.0"))
        assertTrue(android.contains("value.coerceIn(0.0, 1.0)"))
        assertFalse(android.contains("if (value <= 1"))
        assertTrue(android.contains("Modifier.requiredSize(diameter)"))
        assertTrue(android.contains("ProgressRingMath.layout"))
        assertTrue(android.contains("progress.arc()"))
        assertTrue(android.contains("ProgressRingMath.START_DEGREES"))
        assertTrue(android.contains("if (!arc.drawsProgress) return@Canvas"))
        assertTrue(android.contains("arc.cap == ProgressRingCap.Butt"))
        assertTrue(android.contains("StrokeCap.Butt"))
        assertTrue(android.contains("StrokeCap.Round"))
        assertTrue(android.contains("Size(diameterPx, diameterPx)"))
        assertFalse(android.contains("Modifier.scale"))
        assertFalse(android.contains("tabDesignDp"))
        assertFalse(android.contains("/ 390"))
        assertFalse(android.contains("CrystalMark"))
        assertFalse(android.contains("Image("))
        assertFalse(android.contains("Text("))
        assertFalse(android.contains("2.5"))
        assertFalse(android.contains("E2E8F0"))

        val ios = repoFile("apps/ios/Qlutch/UI/ProgressRing.swift").readText()
        assertTrue(ios.contains("static func arc(percent value: Double)"))
        assertTrue(ios.contains("static func arc(fraction value: Double)"))
        assertTrue(ios.contains("min(100, max(0, value)) / 100"))
        assertTrue(ios.contains("min(1, max(0, value))"))
        assertFalse(ios.contains("value <= 1"))
        assertTrue(ios.contains("init(percent:"))
        assertTrue(ios.contains("init(fraction:"))
        assertTrue(ios.contains("ProgressRingMath.arc(percent: percent)"))
        assertTrue(ios.contains("ProgressRingMath.arc(fraction: fraction)"))
        assertTrue(ios.contains("if arc.drawsProgress"))
        assertTrue(ios.contains("arc.cap == .butt"))
        assertTrue(ios.contains("lineCap: .butt"))
        assertTrue(ios.contains("lineCap: .round"))
        assertTrue(ios.contains("ProgressRingMath.startDegrees"))
        assertTrue(ios.contains(".frame(width: box.width, height: box.height)"))
        assertTrue(ios.contains(".frame(width: inner, height: inner)"))
        assertFalse(ios.contains("scaleEffect"))
        assertFalse(ios.contains("TabBarMetrics"))
        assertFalse(ios.contains("UIScreen"))
        assertFalse(ios.contains("CrystalMark"))
        assertFalse(ios.contains("Text("))
        assertFalse(ios.contains("Image("))
        assertEquals(-90.0, ProgressRingMath.START_DEGREES.toDouble(), 0.0)

        val iosLegacy = repoFile("apps/ios/Qlutch/Home/HomeScreen.swift").readText()
        assertFalse(iosLegacy.contains("ProgressRing("))
        assertFalse(iosLegacy.contains("PackRingSpec"))
        val iosHome = repoFile("apps/ios/Qlutch/Home/HomeV1Screen.swift").readText()
        val packCard = iosHome.substringAfter("func mineCard").substringBefore("func liveEntry")
        // 首页「我的知识包」卡走公共组件 PublicKnowledgePack(ListRow, Mine)（与知识包首页同款）。
        assertTrue(packCard.contains("PublicKnowledgePack("))
        assertTrue(packCard.contains("layout: .ListRow"))
        assertTrue(packCard.contains("owner: .Mine"))
        assertTrue(packCard.contains("progressPercent: pack.progressPercent"))
        assertFalse(packCard.contains("PackRingSpec"))
        assertFalse(packCard.contains("FacetedProgressRing"))
        assertFalse(packCard.contains("HomeV1Crystal"))
        assertFalse(packCard.contains("scaleEffect"))
        assertTrue(iosHome.contains("progressPercent: pack.progressPercent"))

        val iosRules = repoFile("apps/ios/Qlutch/Home/HomeRules.swift").readText()
        assertTrue(iosRules.contains("min(100, max(0, item.progress_percent))"))
        assertTrue(iosRules.contains("progressByPack[item.pack_id] ?? 0"))
        assertTrue(iosRules.contains("var progressPercent: Int = 0"))

        val iosPackHome = repoFile("apps/ios/Qlutch/Shell/PackHomePage.swift").readText()
        assertFalse(iosPackHome.contains("ProgressRing"))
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
