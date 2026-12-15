package cn.com.qlutch.app.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest
import javax.imageio.ImageIO

/**
 * 原始 APP dock（2026-12-16 结构对比报告，以原始 APP 截图为准）：
 * 全宽白带 80pt 贴底 + 顶部 1pt 分隔线，5 图标等距平铺（中心 0.098/0.3/0.5/0.7/0.9W），
 * 当前项浅灰胶囊 68.7×37 r18.5；无悬浮胶囊、无中央凸起、无下划线 mark。
 */
class TabBarScaleTest {
    @Test
    fun dockUsesTheOriginalFullWidthBandAndEqualSlots() {
        assertEquals(390f, TabBarSpec.frameWidth, 0f)
        assertEquals(80f, TabBarSpec.frameHeight, 0f)
        assertEquals(80f, tabDesignDp(TabBarSpec.frameHeight, 390f), 0.001f)
        assertEquals(1f, tabScale(390f), 0.0001f)
        assertEquals(430f / 390f, tabScale(430f), 0.0001f)
        assertEquals(tabScale(430f), tabScale(800f), 0.0001f)
        assertEquals(80f * 430f / 390f, tabDesignDp(80f, 800f), 0.001f)
        assertEquals(1f, tabScale(0f), 0.0001f)
        assertEquals(1f, tabScale(-20f), 0.0001f)

        // 5 图标中心 0.098/0.3/0.5/0.7/0.9W，等距 78.2pt。
        val centers = (0..4).map { TabBarSpec.centerX(it) }
        val fractions = floatArrayOf(0.098f, 0.3f, 0.5f, 0.7f, 0.9f)
        // 原始截图量测中心 0.098/0.299/0.5/0.7/0.899（±0.003 量测误差内）。
        for (i in 0..4) assertEquals(fractions[i], centers[i] / 390f, 0.003f)
        for (i in 0 until 4) assertEquals(TabBarSpec.centerPitch, centers[i + 1] - centers[i], 0.001f)
        assertEquals(TabBarSpec.frameWidth / 2f, TabBarSpec.visibleCenter(2), 0.01f)

        // 图标可见宽度对齐原始实测 32.2/28.2/29.7/29.4/36.2pt。
        val targets = floatArrayOf(32.2f, 28.2f, 29.7f, 29.4f, 36.2f)
        for (i in 0..4) assertEquals(targets[i], TabBarSpec.visibleWidth(i), 0.3f)
        // 图标在 80pt 带内垂直居中。
        for (i in 0..4) assertEquals(TabBarSpec.frameHeight / 2f, TabBarSpec.glyphY[i] + TabBarSpec.glyphSize[i] / 2f, 0.05f)
        // 图标左右不越界。
        for (i in 0..4) {
            assertTrue(TabBarSpec.imageLeft(i) >= 0f)
            assertTrue(TabBarSpec.imageLeft(i) + TabBarSpec.glyphSize[i] <= TabBarSpec.frameWidth)
        }

        // 当前项高亮胶囊 68.7×37 r18.5，居中于槽位、带内垂直居中。
        assertEquals(68.7f, TabBarSpec.highlightWidth, 0.01f)
        assertEquals(37f, TabBarSpec.highlightHeight, 0.01f)
        assertEquals(18.5f, TabBarSpec.highlightRadius, 0.01f)
        assertEquals(80f / 2f, TabBarSpec.highlightY + TabBarSpec.highlightHeight / 2f, 0.01f)
        for (i in 0..4) assertEquals(TabBarSpec.centerX(i), TabBarSpec.highlightLeft(i) + TabBarSpec.highlightWidth / 2f, 0.01f)
        assertTrue(TabBarSpec.highlightLeft(0) >= 0f)
        assertTrue(TabBarSpec.highlightLeft(4) + TabBarSpec.highlightWidth <= TabBarSpec.frameWidth)
    }

    @Test
    fun footerSourcesMatchTheOriginalDock() {
        val androidFooter = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt").readText()
            .substringAfter("private fun BoxScope.TabFooter")
        val androidTab = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeScreen.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/ContentView.swift").readText()
        val iosTab = ios.substringAfter("private var tabFooter").substringBefore("struct HomeTabIcon")
        val iosHome = repoFile("apps/ios/Qlutch/Home/HomeScreen.swift").readText()
        val scale = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeRules.kt").readText()
            .substringAfter("internal fun tabDesignDp")
            .substringBefore("object HomeArt")

        // Android：全宽白带 + 顶部分隔线 + 高亮胶囊 + 5 个 BridgeTab。
        assertTrue(androidFooter.contains("padding(bottom = bottomInset)"))
        assertTrue(androidFooter.contains("fillMaxWidth()"))
        assertTrue(androidFooter.contains("height(px(TabBarSpec.frameHeight))"))
        assertTrue(androidFooter.contains("TabBarSpec.highlightLeft(selected)"))
        assertTrue(androidFooter.contains("TabBarSpec.highlightWidth"))
        assertTrue(androidFooter.contains("Color(0xFFF1F4F9)"))
        assertTrue(androidFooter.contains("Color(0xFFE4E8F5)"))
        assertFalse(androidFooter.contains("TabCenterBump"))
        assertFalse(androidFooter.contains("island"))
        assertFalse(androidFooter.contains("markBottomInset"))
        assertFalse(androidFooter.contains("Modifier.scale"))
        assertTrue(androidTab.contains("px(TabBarSpec.imageLeft(index))"))
        assertTrue(androidTab.contains("px(TabBarSpec.glyphY[index])"))
        assertTrue(androidTab.contains("px(TabBarSpec.glyphSize[index])"))
        assertFalse(androidTab.contains("TabCenterBump"))
        assertFalse(androidTab.contains("bumpDiameter"))
        assertFalse(androidTab.contains("Modifier.scale"))
        assertFalse(scale.contains("density"))
        assertFalse(scale.contains("fontScale"))
        assertTrue(scale.contains("designPx * tabScale(contentWidthDp)"))

        // iOS：同一形态。
        assertTrue(iosTab.contains("TabBarMetrics.highlightLeft(index)"))
        assertTrue(iosTab.contains("Color(red: 241 / 255, green: 244 / 255, blue: 249 / 255)"))
        assertTrue(iosTab.contains("HomeTone.line"))
        assertTrue(iosTab.contains(".padding(.bottom, tabSafeBottom)"))
        assertFalse(iosTab.contains("TabCenterBump"))
        assertFalse(iosTab.contains("island"))
        assertFalse(iosTab.contains("markBottomInset"))
        assertFalse(ios.contains("scaleEffect"))
        assertTrue(iosHome.contains("TabBarMetrics.glyphSize[index]"))
        assertTrue(iosHome.contains("TabBarMetrics.imageLeft(index)"))
        assertFalse(iosHome.contains("TabCenterBump"))
        assertFalse(iosHome.contains("bumpDiameter"))
        assertFalse(iosHome.contains("scaleEffect"))
        assertFalse(iosHome.contains("-20"))
        assertTrue(ios.contains("static func px(_ designPx: CGFloat, _ contentWidth: CGFloat) -> CGFloat"))
        assertTrue(ios.contains("designPx * scale(for: contentWidth)"))

        val harmony = repoFile("apps/harmony/entry/src/main/ets/pages/Index.ets").readText()
        assertTrue(harmony.contains(".height(102)"))
        assertTrue(harmony.contains(".height(68)"))
        assertFalse(harmony.contains("TabBarSpec"))
        assertFalse(harmony.contains("tabDesignDp"))
    }

    @Test
    fun checkedBridgeMatchesTheLockedExport() {
        val root = repoFile("design/bridge-export/nav-bottom-tab-752-20261204")
        val index = File(root, "index.html")
        val styles = File(root, "styles.css")
        assertEquals(
            "0bc5d879e818c732f6d6eb485714dd8811748a976402e65481b1fea59047d0d1",
            sha256(index),
        )
        assertEquals(
            "fe1db16749f9f0be5fde05fe48e0fc39f77f2ca9328664974d15e17f620fe7bf",
            sha256(styles),
        )
        val html = index.readText()
        assertTrue(html.contains("left:50px;top:57.6px;width:16px;height:2.4px;background:rgb(108,92,231);"))
        assertTrue(html.contains("left:112.5px;top:57.6px;width:16px;height:2.4px;background:rgb(108,92,231);"))
        assertTrue(html.contains("left:187px;top:57.6px;width:16px;height:2.4px;background:rgb(108,92,231);"))
        assertTrue(html.contains("left:261.5px;top:57.6px;width:16px;height:2.4px;background:rgb(108,92,231);"))
        assertTrue(html.contains("left:324px;top:57.6px;width:16px;height:2.4px;background:rgb(108,92,231);"))
        assertTrue(html.contains("rounded-[1.2px]"))
        assertTrue(html.contains("w-[358px]"))
        assertTrue(html.contains("h-[54.4px]"))
        assertTrue(html.contains("h-[81.6px]"))
        assertFalse(html.contains("figma.com"))
        assertFalse(styles.readText().contains("figma.com"))
        val home = opaqueBounds(File(root, "images/8ea0508bbe1f6e1f0647d5777ed87cb5667e5d53.png"))
        val live = opaqueBounds(File(root, "images/acca67e209a08a73d66cb1e2a49bbda6db496dd9.png"))
        val friends = opaqueBounds(File(root, "images/c8db8e573889665fad2420d3a6588512bfea8498.png"))
        val me = opaqueBounds(File(root, "images/464f6ee06cbf30d6aca59a0926319f0b390af797.png"))
        assertEquals(82, home[0])
        assertEquals(100, home[1])
        assertEquals(943, home[2])
        assertEquals(924, home[3])
        assertEquals(107, live[0])
        assertEquals(182, live[1])
        assertEquals(916, live[2])
        assertEquals(842, live[3])
        assertEquals(109, friends[0])
        assertEquals(184, friends[1])
        assertEquals(917, friends[2])
        assertEquals(841, friends[3])
        assertEquals(173, me[0])
        assertEquals(108, me[1])
        assertEquals(852, me[2])
        assertEquals(917, me[3])
        assertEquals(home[0], TabBarSpec.inkLeft[0])
        assertEquals(home[1], TabBarSpec.inkTop[0])
        assertEquals(home[2], TabBarSpec.inkRight[0])
        assertEquals(home[3], TabBarSpec.inkBottom[0])
        assertEquals(live[0], TabBarSpec.inkLeft[1])
        assertEquals(live[1], TabBarSpec.inkTop[1])
        assertEquals(live[2], TabBarSpec.inkRight[1])
        assertEquals(live[3], TabBarSpec.inkBottom[1])
        assertEquals(friends[0], TabBarSpec.inkLeft[3])
        assertEquals(friends[1], TabBarSpec.inkTop[3])
        assertEquals(friends[2], TabBarSpec.inkRight[3])
        assertEquals(friends[3], TabBarSpec.inkBottom[3])
        assertEquals(me[0], TabBarSpec.inkLeft[4])
        assertEquals(me[1], TabBarSpec.inkTop[4])
        assertEquals(me[2], TabBarSpec.inkRight[4])
        assertEquals(me[3], TabBarSpec.inkBottom[4])
        val gradle = repoFile("apps/android/app/build.gradle.kts").readText()
        assertTrue(gradle.contains("versionName = \"0.1.29\""))
        assertTrue(gradle.contains("versionCode = 129"))
    }

    private fun opaqueBounds(file: File): IntArray {
        val image = ImageIO.read(file)
        var minX = image.width
        var minY = image.height
        var maxX = -1
        var maxY = -1
        for (y in 0 until image.height) {
            for (x in 0 until image.width) {
                val alpha = image.getRGB(x, y) ushr 24 and 0xff
                if (alpha > 16) {
                    if (x < minX) minX = x
                    if (y < minY) minY = y
                    if (x > maxX) maxX = x
                    if (y > maxY) maxY = y
                }
            }
        }
        return intArrayOf(minX, minY, maxX + 1, maxY + 1)
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(file.readBytes())
        return digest.digest().joinToString("") { "%02x".format(it) }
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
