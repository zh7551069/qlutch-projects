package cn.com.qlutch.app.home

import cn.com.qlutch.app.ui.PhosphorIcon
import cn.com.qlutch.app.ui.PhosphorRegular
import cn.com.qlutch.app.ui.PublicTone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HomeImportGlyphTest {
    @Test
    fun plusStaysInTheAcceptedSlotAndUsesPhosphorRegular() {
        assertEquals(20f, HomeImportGlyph.plusSlot, 0.001f)
        assertEquals(18f, HomeImportGlyph.quickSlot, 0.001f)
        assertEquals(20f, HomeV1Spec.PLUS_ICON, 0.001f)
        assertEquals(18f, HomeV1Spec.QUICK_ICON, 0.001f)
        assertEquals(17f, HomeV1Spec.DECK_PLUS, 0.001f)
        assertEquals(16f, HomeV1Spec.OVERFLOW_SLOT, 0.001f)
        assertTrue(PhosphorRegular.spec(PhosphorIcon.Plus).startsWith("M 224 128"))
        assertEquals("bf9e7cc931d2d8ddcfc768493035ea5f", PhosphorRegular.PLUS_D_MD5)
        assertEquals("@phosphor-icons/core@2.1.1/assets/regular", PhosphorRegular.SOURCE)
        assertEquals(15f / 255f, PublicTone.navy.red, 0.001f)
        val glyph = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeImportGlyph.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/Home/HomeImportGlyph.swift").readText()
        assertTrue(glyph.contains("PhosphorIcon.Plus"))
        assertTrue(glyph.contains("PhosphorIcon.TrayArrowUp"))
        assertTrue(glyph.contains("PhosphorIcon.Camera"))
        assertTrue(glyph.contains("PhosphorIcon.CaretDown"))
        assertFalse(glyph.contains("1.45833"))
        assertFalse(glyph.contains("1.5f / 24f"))
        assertTrue(ios.contains("PhosphorMark(icon: .plus"))
        assertTrue(ios.contains(".trayArrowUp"))
        assertTrue(ios.contains(".camera"))
        assertTrue(ios.contains(".caretDown"))
        assertTrue(ios.contains("static let plusSlot: CGFloat = 20"))
        assertTrue(ios.contains("static let quickSlot: CGFloat = 18"))
        assertFalse(ios.contains("1.45833"))
    }

    @Test
    fun quickIconsKeepTheEighteenSlot() {
        assertEquals(18f, HomeImportGlyph.quickSlot, 0.001f)
        val home = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeScreen.kt").readText()
        val v1 = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt").readText()
        assertFalse(home.contains("private fun QuickRow"))
        assertTrue(v1.contains("iconSize = HomeV1Spec.QUICK_ICON"))
        assertTrue(v1.contains("CircleIconKind.Plus"))
        assertEquals(18f, HomeV1Spec.QUICK_ICON, 0.001f)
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
