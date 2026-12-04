package dev.qlutch.app.home

import dev.qlutch.app.ui.PublicTone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HomeImportGlyphTest {
    @Test
    fun plusFollowsTheHomeSvgInsteadOfTheThinPublicStroke() {
        val plus = HomeImportGlyph.plus
        assertEquals(20f, plus.slot, 0.001f)
        assertEquals(14f, plus.canvas, 0.001f)
        assertEquals(1.45833f, plus.stroke, 0.00001f)
        assertEquals(13.12f, plus.displayWidth, 0.001f)
        assertEquals(13.13f, plus.displayHeight, 0.001f)
        assertEquals(3.44f, plus.offset, 0.001f)
        assertEquals(0.729156f, plus.verticalStart, 0.000001f)
        assertEquals(12.3958f, plus.verticalEnd, 0.0001f)
        assertEquals(9.59f, plus.mapX(plus.verticalX), 0.01f)
        assertEquals(4.124f, plus.mapY(plus.verticalStart), 0.01f)
        assertEquals(15.066f, plus.mapY(plus.verticalEnd), 0.01f)
        assertEquals(4.123f, plus.mapX(plus.horizontalStart), 0.01f)
        assertEquals(15.057f, plus.mapX(plus.horizontalEnd), 0.01f)
        assertEquals(1.367f, plus.strokeInSlot(), 0.01f)
        assertTrue(plus.strokeInSlot() > 18f * 1.5f / 24f)
        assertTrue(plus.displayWidth > 10.5f)
        assertEquals(15f / 255f, PublicTone.navy.red, 0.001f)
        assertEquals(23f / 255f, PublicTone.navy.green, 0.001f)
        assertEquals(42f / 255f, PublicTone.navy.blue, 0.001f)
    }

    @Test
    fun quickIconsUseTheHomeBridgePlacements() {
        val file = HomeImportGlyph.file
        assertEquals(1.08f, file[0].left, 0.001f)
        assertEquals(10.08f, file[0].top, 0.001f)
        assertEquals(15.83f, file[0].width, 0.001f)
        assertEquals(6.83f, file[0].height, 0.001f)
        assertEquals(2.33333f, file[0].stroke, 0.00001f)
        assertEquals(4.08f, file[1].left, 0.001f)
        assertEquals(1.08f, file[1].top, 0.001f)
        assertEquals(9.83f, file[1].width, 0.001f)
        assertEquals(6.08f, file[1].height, 0.001f)
        assertEquals(7.83f, file[2].left, 0.001f)
        assertEquals(1.08f, file[2].top, 0.001f)
        assertEquals(2.33f, file[2].width, 0.001f)
        assertEquals(11.33f, file[2].height, 0.001f)
        assertEquals(2.33333f, file[2].stroke, 0.00001f)

        val photo = HomeImportGlyph.photo
        assertEquals(1.9f, photo[0].left, 0.001f)
        assertEquals(4.6f, photo[0].top, 0.001f)
        assertEquals(14.2f, photo[0].width, 0.001f)
        assertEquals(10.6f, photo[0].height, 0.001f)
        assertEquals(1.6f, photo[0].stroke, 0.001f)
        assertEquals(5.95f, photo[1].left, 0.001f)
        assertEquals(2.8f, photo[1].top, 0.001f)
        assertEquals(6.1f, photo[1].width, 0.001f)
        assertEquals(3.4f, photo[1].height, 0.001f)
        assertEquals(6.04f, photo[2].left, 0.001f)
        assertEquals(6.94f, photo[2].top, 0.001f)
        assertEquals(5.92f, photo[2].width, 0.001f)
        assertEquals(5.92f, photo[2].height, 0.001f)
        assertEquals(2.96f, photo[2].circle!!.cx, 0.001f)
        assertEquals(2.16f, photo[2].circle!!.r, 0.001f)

        val more = HomeImportGlyph.more.single()
        assertEquals(3.2f, more.left, 0.001f)
        assertEquals(5.4f, more.top, 0.001f)
        assertEquals(9.6f, more.width, 0.001f)
        assertEquals(5.6f, more.height, 0.001f)
        assertEquals(1.6f, more.stroke, 0.001f)
        val tip = more.slotPoint(4.79999f, 4.79999f)
        assertEquals(7.808f, tip.x, 0.01f)
        assertEquals(9.880f, tip.y, 0.01f)
        assertEquals(18f, HomeImportGlyph.quickSlot, 0.001f)

        val ios = repoFile("apps/ios/Qlutch/Home/HomeImportGlyph.swift").readText()
        for (token in listOf(
            "1.45833", "13.12", "13.13", "3.44", "6.5625", "0.729156", "12.3958",
            "2.33333", "1.08", "10.08", "15.83", "6.83", "4.08", "9.83", "7.83", "11.33",
            "1.6", "1.9", "4.6", "14.2", "10.6", "5.95", "2.8", "6.1", "3.4",
            "6.04", "6.94", "5.92", "2.96", "2.16", "3.2", "5.4", "9.6", "5.6",
        )) {
            assertTrue(token, ios.contains(token))
        }
    }

    private fun repoFile(relative: String): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        var remaining = 8
        while (remaining > 0) {
            remaining -= 1
            val candidate = File(dir, relative)
            if (candidate.exists()) return candidate
            dir = dir.parentFile ?: return candidate
        }
        error("Missing $relative")
    }
}
