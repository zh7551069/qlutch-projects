package dev.qlutch.app.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class TabBarScaleTest {
    @Test
    fun designPixelsConvertOnceAndCapAt430() {
        assertEquals(1f, tabScale(390f), 0.0001f)
        assertEquals(81.6f, tabDesignDp(TabBarSpec.frameHeight, 390f), 0.001f)
        assertEquals(54.4f, tabDesignDp(TabBarSpec.islandHeight, 390f), 0.001f)
        assertEquals(358f, tabDesignDp(TabBarSpec.islandWidth, 390f), 0.001f)
        assertEquals(27.2f, tabDesignDp(TabBarSpec.islandRadius, 390f), 0.001f)
        assertEquals(16f, tabDesignDp(TabBarSpec.islandX, 390f), 0.001f)
        assertEquals(14.4f, tabDesignDp(TabBarSpec.islandY, 390f), 0.001f)
        assertEquals(12.8f, tabDesignDp(TabBarSpec.componentBottom, 390f), 0.001f)

        val narrow = 360f
        assertEquals(54.4f * narrow / 390f, tabDesignDp(TabBarSpec.islandHeight, narrow), 0.001f)
        assertEquals(54.4f / 390f, tabDesignDp(TabBarSpec.islandHeight, narrow) / narrow, 0.0001f)
        assertEquals(81.6f * narrow / 390f, tabDesignDp(TabBarSpec.frameHeight, narrow), 0.001f)

        val wide = 420f
        assertEquals(358f * wide / 390f, tabDesignDp(TabBarSpec.islandWidth, wide), 0.001f)
        assertEquals(430f / 390f, tabScale(430f), 0.0001f)
        assertEquals(tabScale(430f), tabScale(800f), 0.0001f)
        assertEquals(81.6f * 430f / 390f, tabDesignDp(TabBarSpec.frameHeight, 800f), 0.001f)
        assertEquals(54.4f * 430f / 390f, tabDesignDp(TabBarSpec.islandHeight, 800f), 0.001f)
        assertEquals(358f * 430f / 390f, tabDesignDp(TabBarSpec.islandWidth, 800f), 0.001f)
        assertEquals(27.2f * 430f / 390f, tabDesignDp(TabBarSpec.islandRadius, 800f), 0.001f)
        assertEquals(16f * 430f / 390f, tabDesignDp(TabBarSpec.islandX, 800f), 0.001f)
        assertEquals(tabDesignDp(16f, 800f), tabDesignDp(16f, 430f), 0.001f)
        assertEquals(1f, tabScale(0f), 0.0001f)
        assertEquals(1f, tabScale(-20f), 0.0001f)

        val cappedWidth = tabDesignDp(TabBarSpec.frameWidth, 800f)
        assertEquals(430f, cappedWidth, 0.001f)
        assertEquals(358f / 390f, tabDesignDp(TabBarSpec.islandWidth, cappedWidth) / cappedWidth, 0.0001f)
    }

    @Test
    fun frameIsIslandPlusTheLockedPads() {
        assertEquals(TabBarSpec.frameWidth, TabBarSpec.islandWidth + TabBarSpec.islandX * 2, 0.001f)
        assertEquals(
            TabBarSpec.frameHeight,
            TabBarSpec.islandY + TabBarSpec.islandHeight + TabBarSpec.componentBottom,
            0.001f,
        )
        assertEquals(TabBarSpec.islandHeight / 2f, TabBarSpec.islandRadius, 0.001f)
        val slots = TabBarSpec.islandPad * 2 +
            TabBarSpec.sideSlot * 4 +
            TabBarSpec.centerSlot +
            TabBarSpec.slotGap * 4
        assertEquals(TabBarSpec.islandWidth, slots, 0.05f)
    }

    @Test
    fun selectedMarkStaysAtTheSameYAndCentersOnEachSlot() {
        val expectedLeft = floatArrayOf(50f, 112.5f, 187f, 261.5f, 324f)
        for (index in 0..4) {
            assertEquals(expectedLeft[index], TabBarSpec.markLeft[index], 0.001f)
            assertEquals(expectedLeft[index], TabBarSpec.markLeftFor(index), 0.02f)
            assertEquals(57.6f, TabBarSpec.markTop(index), 0.001f)
            assertEquals(16f, TabBarSpec.markWidth, 0.001f)
            assertEquals(2.4f, TabBarSpec.markHeight, 0.001f)
            assertEquals(1.2f, TabBarSpec.markRadius, 0.001f)
        }
        assertEquals(TabBarSpec.markTop(0), TabBarSpec.markTop(2), 0f)
        assertEquals(21.6f, TabBarSpec.markBottomInset(), 0.001f)
        assertEquals(
            TabBarSpec.markY,
            TabBarSpec.frameHeight - TabBarSpec.markBottomInset() - TabBarSpec.markHeight,
            0.02f,
        )
        assertEquals(8.8f, TabBarSpec.islandHeight - (TabBarSpec.markY - TabBarSpec.islandY) - TabBarSpec.markHeight, 0.02f)
        assertTrue(TabBarSpec.bumpY < TabBarSpec.islandY)
        assertEquals(56f, TabBarSpec.bumpDiameter, 0.001f)
        assertEquals(57.6f, TabBarSpec.bumpY + TabBarSpec.bumpDiameter, 0.02f)
        val narrow = 320f
        assertEquals(2.4f * narrow / 390f, tabDesignDp(TabBarSpec.markHeight, narrow), 0.001f)
        assertEquals(1.2f * narrow / 390f, tabDesignDp(TabBarSpec.markRadius, narrow), 0.001f)
        assertEquals(57.6f * narrow / 390f, tabDesignDp(TabBarSpec.markY, narrow), 0.001f)
        assertEquals(50f * 430f / 390f, tabDesignDp(TabBarSpec.markLeftFor(0), 900f), 0.02f)
        assertEquals(187f * 430f / 390f, tabDesignDp(TabBarSpec.markLeftFor(2), 900f), 0.02f)
        assertEquals(tabDesignDp(TabBarSpec.markTop(2), 900f), tabDesignDp(TabBarSpec.markTop(0), 900f), 0.001f)
    }

    @Test
    fun footerSourcesScaleOnceAndDoNotLiftTheCenterMark() {
        val androidFooter = repoFile("apps/android/app/src/main/java/dev/qlutch/app/MainActivity.kt").readText()
            .substringAfter("private fun BoxScope.TabFooter")
        val androidTab = repoFile("apps/android/app/src/main/java/dev/qlutch/app/home/HomeScreen.kt").readText()
        val bump = androidTab.substringAfter("internal fun TabCenterBump").substringBefore("internal fun HomeAsset")
        val ios = repoFile("apps/ios/Qlutch/ContentView.swift").readText()
        val iosTab = ios.substringAfter("private var tabFooter").substringBefore("struct HomeTabIcon")
        val iosBridge = repoFile("apps/ios/Qlutch/Home/HomeScreen.swift").readText()
            .substringAfter("struct BridgeTab")
            .substringBefore("struct TabCenterBump")
        val scale = repoFile("apps/android/app/src/main/java/dev/qlutch/app/home/HomeRules.kt").readText()
            .substringAfter("internal fun tabDesignDp")
            .substringBefore("object HomeArt")

        assertTrue(androidFooter.contains("padding(bottom = bottomInset)"))
        assertTrue(androidFooter.contains("padding(top = px(TabBarSpec.islandY), bottom = px(TabBarSpec.componentBottom))"))
        assertTrue(androidFooter.contains("y = -px(TabBarSpec.markBottomInset())"))
        assertFalse(androidFooter.contains("bumpY"))
        assertTrue(bump.contains("TabBarSpec.bumpY"))
        assertFalse(bump.contains("markBottomInset"))
        assertFalse(bump.contains("markY"))
        assertFalse(androidFooter.contains("Modifier.scale"))
        assertFalse(androidFooter.contains("scaleX"))
        assertFalse(androidTab.contains("Modifier.scale"))
        assertFalse(scale.contains("density"))
        assertFalse(scale.contains("fontScale"))
        assertTrue(scale.contains("designPx * tabScale(contentWidthDp)"))

        assertTrue(iosTab.contains(".padding(.bottom, px(TabBarMetrics.componentBottom))"))
        assertTrue(iosTab.contains(".padding(.bottom, tabSafeBottom)"))
        assertTrue(iosTab.contains("y: -px(TabBarMetrics.markBottomInset)"))
        assertFalse(iosTab.contains("bumpY"))
        assertFalse(ios.contains("scaleEffect"))
        assertFalse(iosBridge.contains("scaleEffect"))
        assertFalse(iosBridge.contains("? 74"))
        assertFalse(iosBridge.contains("-20"))
        assertTrue(ios.contains("static let markHeight: CGFloat = 2.4"))
        assertTrue(ios.contains("static let markRadius: CGFloat = 1.2"))
        assertTrue(ios.contains("static let markY: CGFloat = 57.6"))
        assertTrue(ios.contains("static func px(_ designPx: CGFloat, _ contentWidth: CGFloat) -> CGFloat"))
        assertTrue(ios.contains("designPx * scale(for: contentWidth)"))
        assertFalse(ios.contains("func px(_ designPx: CGFloat, _ contentWidth: CGFloat) -> CGFloat {\n        designPx * scale(for: contentWidth) * "))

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
        val gradle = repoFile("apps/android/app/build.gradle.kts").readText()
        assertTrue(gradle.contains("versionName = \"0.1.0\""))
        assertTrue(gradle.contains("versionCode = 100"))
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
