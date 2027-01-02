package cn.com.qlutch.app.home

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.imageio.ImageIO

/** D5 移动目标选择搜索图标：专用图来自 D5 SVG，可见图形约 21.15，左上偏移约 2.42。 */
class MaterialsD5SearchIconSpecTest {
    @Test
    fun dedicatedSearchIconMatchesOnBothPlatformsAndKeepsOtherSearchIcons() {
        val androidPng = repoFile("apps/android/app/src/main/assets/materials-bridge/search-move-target.png")
        val iosPng = repoFile("apps/ios/Qlutch/MaterialsBridgeAssets/mb-search-move-target.png")
        assertTrue(androidPng.isFile)
        assertTrue(iosPng.isFile)
        assertArrayEquals(androidPng.readBytes(), iosPng.readBytes())

        val android = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/Home/MaterialsLibrary.swift").readText()

        val androidD5 = section(android, "if (screen == \"move-target\")", "if (screen == \"pick-parent\")")
        assertTrue(androidD5.contains("BridgeImage(\"search-move-target\", Modifier.size(bridgeDp(26f, scale)))"))
        assertFalse(androidD5.contains("BridgeImage(\"search\", Modifier.size(bridgeDp(26f, scale)))"))
        assertTrue(android.contains("BridgeImage(\"search\", Modifier.size(bridgeDp(22f, scale)))"))
        val androidPick = android.substring(android.indexOf("if (screen == \"pick-parent\")"))
        assertTrue(androidPick.contains("BridgeImage(\"search\", Modifier.size(bridgeDp(26f, scale)))"))
        assertFalse(androidPick.contains("search-move-target"))

        val iosD5Start = ios.indexOf("if screen == \"move-target\"")
        val iosD5End = ios.indexOf("if screen ==", iosD5Start + 10)
        val iosD5 = ios.substring(iosD5Start, iosD5End)
        assertTrue(iosD5.contains("BridgeArt(name: \"search-move-target\").frame(width: bridgePx(26, scale), height: bridgePx(26, scale))"))
        assertFalse(iosD5.contains("BridgeArt(name: \"search\")"))
        assertTrue(ios.contains("BridgeArt(name: \"search\").frame(width: bridgePx(22, scale), height: bridgePx(22, scale))"))
        assertEquals(1, Regex("search-move-target").findAll(android).count())
        assertEquals(1, Regex("search-move-target").findAll(ios).count())

        val image = ImageIO.read(androidPng)
        assertEquals(416, image.width)
        assertEquals(416, image.height)
        val ppu = 16.0
        var minx = image.width
        var miny = image.height
        var maxx = -1
        var maxy = -1
        for (y in 0 until image.height) {
            for (x in 0 until image.width) {
                val a = image.getRGB(x, y) ushr 24
                if (a >= 128) {
                    if (x < minx) minx = x
                    if (y < miny) miny = y
                    if (x > maxx) maxx = x
                    if (y > maxy) maxy = y
                }
            }
        }
        val left = minx / ppu
        val top = miny / ppu
        val width = (maxx - minx + 1) / ppu
        val height = (maxy - miny + 1) / ppu
        assertTrue("left offset $left", left in 2.2..2.6)
        assertTrue("top offset $top", top in 2.2..2.6)
        assertTrue("visible width $width", width in 20.9..21.4)
        assertTrue("visible height $height", height in 20.9..21.4)

        val sharedAndroid = repoFile("apps/android/app/src/main/assets/materials-bridge/search.png")
        val sharedIos = repoFile("apps/ios/Qlutch/MaterialsBridgeAssets/mb-search.png")
        assertTrue(sharedAndroid.isFile)
        assertTrue(sharedIos.isFile)
        assertFalse(sharedAndroid.readBytes().contentEquals(androidPng.readBytes()))
    }

    private fun section(source: String, start: String, end: String): String {
        val from = source.indexOf(start)
        val to = source.indexOf(end, from + start.length)
        return source.substring(from, to)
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
