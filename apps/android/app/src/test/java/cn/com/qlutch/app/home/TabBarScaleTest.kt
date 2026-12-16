package cn.com.qlutch.app.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest
import javax.imageio.ImageIO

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
        assertTrue(TabBarSpec.sideMargin() > 0f)
        assertTrue(TabBarSpec.gapLeft() > 0f)
        assertTrue(TabBarSpec.gapRight() > 0f)
    }

    @Test
    fun iconsShareVisibleGapsAndTheMarkClearsTheLowestInk() {
        val widths = floatArrayOf(
            TabBarSpec.visibleWidth(0),
            TabBarSpec.visibleWidth(1),
            TabBarSpec.bumpDiameter,
            TabBarSpec.visibleWidth(3),
            TabBarSpec.visibleWidth(4),
        )
        assertEquals(56f, widths[2], 0.001f)
        assertTrue(widths[0] > 20f && widths[0] < 56f)
        assertTrue(widths[1] > 20f && widths[1] < 56f)
        assertTrue(widths[3] > 20f && widths[3] < 56f)
        assertTrue(widths[4] > 20f && widths[4] < 56f)

        val gaps = floatArrayOf(
            TabBarSpec.edgeGap(0, 1),
            TabBarSpec.edgeGap(1, 2),
            TabBarSpec.edgeGap(2, 3),
            TabBarSpec.edgeGap(3, 4),
        )
        val margin = TabBarSpec.sideMargin()
        val right = TabBarSpec.islandWidth - (TabBarSpec.visibleLeft(4) + TabBarSpec.visibleWidth(4))
        assertEquals(margin, TabBarSpec.visibleLeft(0), 0.02f)
        assertEquals(margin, right, 0.02f)
        // 第 2 个图标换成摇杆（ink 更窄）后左右两侧图标总宽不同：间隙仍按「每侧三等分」分配——
        // 同一侧两个间隙相等、左右外边距相等；两侧不再要求彼此相等。
        assertTrue(kotlin.math.abs(gaps[0] - gaps[1]) <= 0.05f)
        assertTrue(kotlin.math.abs(gaps[2] - gaps[3]) <= 0.05f)
        for (gap in gaps) assertTrue("gap $gap", gap > 10f)
        for (width in floatArrayOf(360f, 390f, 400f, 430f, 800f)) {
            val scale = tabScale(width)
            assertTrue(kotlin.math.abs(margin - right) * scale <= 2f)
            assertTrue(kotlin.math.abs(gaps[0] - gaps[1]) * scale <= 2f)
            assertTrue(kotlin.math.abs(gaps[2] - gaps[3]) * scale <= 2f)
        }
        assertEquals(TabBarSpec.islandWidth / 2f, TabBarSpec.visibleLeft(2) + TabBarSpec.bumpDiameter / 2f, 0.001f)
        assertEquals(TabBarSpec.frameWidth / 2f, TabBarSpec.visibleCenter(2), 0.001f)

        val lowest = (0..4).maxOf { TabBarSpec.visibleBottom(it) }
        assertEquals(lowest, TabBarSpec.lowestVisibleBottom(), 0f)
        val islandBottom = TabBarSpec.islandY + TabBarSpec.islandHeight
        for (index in 0..4) {
            assertEquals(TabBarSpec.markTop(0), TabBarSpec.markTop(index), 0f)
            assertTrue(TabBarSpec.markTop(index) + 0.001f >= TabBarSpec.visibleBottom(index) + TabBarSpec.markGap)
            assertEquals(TabBarSpec.visibleCenter(index) - TabBarSpec.markWidth / 2f, TabBarSpec.markLeftFor(index), 0.001f)
            assertTrue(markInsideIsland(TabBarSpec.markLeftFor(index), TabBarSpec.markTop(index)))
            assertTrue(
                markInsideIsland(
                    TabBarSpec.markLeftFor(index) + TabBarSpec.markWidth,
                    TabBarSpec.markTop(index) + TabBarSpec.markHeight,
                ),
            )
        }
        assertEquals(16f, TabBarSpec.markWidth, 0.001f)
        assertEquals(2.4f, TabBarSpec.markHeight, 0.001f)
        assertEquals(1.2f, TabBarSpec.markRadius, 0.001f)
        assertTrue(TabBarSpec.markTop(0) + TabBarSpec.markHeight <= islandBottom)
        assertEquals(
            TabBarSpec.markTop(0),
            TabBarSpec.frameHeight - TabBarSpec.markBottomInset() - TabBarSpec.markHeight,
            0.001f,
        )
        assertTrue(TabBarSpec.markTop(0) > TabBarSpec.bumpY + TabBarSpec.bumpDiameter)
        assertTrue(TabBarSpec.bumpY < TabBarSpec.islandY)
        assertEquals(56f, TabBarSpec.bumpDiameter, 0.001f)
        val narrow = 320f
        assertEquals(2.4f * narrow / 390f, tabDesignDp(TabBarSpec.markHeight, narrow), 0.001f)
        assertEquals(1.2f * narrow / 390f, tabDesignDp(TabBarSpec.markRadius, narrow), 0.001f)
        assertEquals(4f * narrow / 390f, tabDesignDp(TabBarSpec.markGap, narrow), 0.001f)
        assertEquals(
            tabDesignDp(TabBarSpec.markTop(2), 900f),
            tabDesignDp(TabBarSpec.markTop(0), 900f),
            0.001f,
        )
        assertEquals(
            tabDesignDp(TabBarSpec.markLeftFor(2), 900f),
            tabDesignDp(TabBarSpec.visibleCenter(2) - 8f, 900f),
            0.02f,
        )
    }

    private fun markInsideIsland(x: Float, y: Float): Boolean {
        val localX = x - TabBarSpec.islandX
        val localY = y - TabBarSpec.islandY
        val width = TabBarSpec.islandWidth
        val height = TabBarSpec.islandHeight
        val radius = TabBarSpec.islandRadius
        if (localX < -0.05f || localY < -0.05f || localX > width + 0.05f || localY > height + 0.05f) return false
        val cornerX = when {
            localX < radius -> radius
            localX > width - radius -> width - radius
            else -> localX
        }
        val cornerY = when {
            localY < radius -> radius
            localY > height - radius -> height - radius
            else -> localY
        }
        val dx = localX - cornerX
        val dy = localY - cornerY
        return dx * dx + dy * dy <= radius * radius + 0.05f
    }

    @Test
    fun footerSourcesScaleOnceAndDoNotLiftTheCenterMark() {
        val androidFooter = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt").readText()
            .substringAfter("private fun BoxScope.TabFooter")
        val androidTab = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeScreen.kt").readText()
        val bump = androidTab.substringAfter("internal fun TabCenterBump").substringBefore("internal fun HomeAsset")
        val ios = repoFile("apps/ios/Qlutch/ContentView.swift").readText()
        val iosTab = ios.substringAfter("private var tabFooter").substringBefore("struct HomeTabIcon")
        val iosBridge = repoFile("apps/ios/Qlutch/Home/HomeScreen.swift").readText()
            .substringAfter("struct BridgeTab")
            .substringBefore("struct TabCenterBump")
        val scale = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeRules.kt").readText()
            .substringAfter("internal fun tabDesignDp")
            .substringBefore("object HomeArt")

        assertTrue(androidFooter.contains("padding(bottom = bottomInset)"))
        assertTrue(androidFooter.contains("padding(top = px(TabBarSpec.islandY), bottom = px(TabBarSpec.componentBottom))"))
        assertTrue(androidFooter.contains("y = -px(TabBarSpec.markBottomInset())"))
        assertFalse(androidFooter.contains("bumpY"))
        assertTrue(bump.contains("TabBarSpec.bumpY"))
        assertTrue(bump.contains("BlendMode.DstOut"))
        assertTrue(bump.contains("CompositingStrategy.Offscreen"))
        assertTrue(bump.contains("bridgeDropShadow(CircleShape, blur, drop)"))
        assertTrue(bump.contains("TabBarSpec.bumpShadowRadius"))
        assertTrue(bump.contains("TabBarSpec.islandRadius"))
        assertFalse(bump.contains("markBottomInset"))
        assertFalse(bump.contains("markY"))
        val iosShadow = repoFile("apps/ios/Qlutch/Home/HomeScreen.swift").readText()
            .substringAfter("struct TabBumpShadow")
            .substringBefore("struct TabCenterBump")
        assertTrue(iosShadow.contains(".destinationOut"))
        assertTrue(iosShadow.contains("bumpShadowRadius"))
        assertTrue(iosShadow.contains("bumpShadowY"))
        assertTrue(iosShadow.contains("islandRadius"))
        val iosBump = repoFile("apps/ios/Qlutch/Home/HomeScreen.swift").readText()
            .substringAfter("struct TabCenterBump")
            .substringBefore("enum HomeTone")
        assertFalse(iosBump.contains(".shadow("))
        val rules = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeRules.kt").readText()
        assertFalse(rules.contains("50f, 112.5f, 187f, 261.5f, 324f"))
        assertFalse(rules.contains("const val markY"))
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
        assertTrue(ios.contains("static let markGap: CGFloat = 4"))
        assertFalse(ios.contains("static let markY: CGFloat = 57.6"))
        assertFalse(ios.contains("[50, 112.5, 187, 261.5, 324]"))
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
        val home = opaqueBounds(File(root, "images/8ea0508bbe1f6e1f0647d5777ed87cb5667e5d53.png"))
        // Tab 2 改为摇杆图标（3bca…，见 home-20261130 导出）；nav-bottom-tab 旧导出里的 acca… 仍保留在仓库中不再作为 Tab 图标。
        val live = opaqueBounds(repoFile("design/bridge-export/home-20261130/images/3bca0c12ba8e9ac14cd1b9e2518ab589e3ad942a.png"))
        val friends = opaqueBounds(File(root, "images/c8db8e573889665fad2420d3a6588512bfea8498.png"))
        val me = opaqueBounds(File(root, "images/464f6ee06cbf30d6aca59a0926319f0b390af797.png"))
        assertEquals(82, home[0])
        assertEquals(100, home[1])
        assertEquals(943, home[2])
        assertEquals(924, home[3])
        assertEquals(248, live[0])
        assertEquals(125, live[1])
        assertEquals(776, live[2])
        assertEquals(899, live[3])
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

    @Test
    fun tabSecondIconIsTheJoystickWithTheSameVisibleHeightAsTheFirst() {
        // 底部 Tab 公共组件：第 2 个（Live）换成摇杆图标（HomeArt.tabPractice = 3bca…，与首页/知识包卡同一张）。
        assertEquals("3bca0c12ba8e9ac14cd1b9e2518ab589e3ad942a", HomeArt.tabPractice)
        val androidFooter = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt").readText()
        assertTrue(androidFooter.contains("BridgeTab(\"Live\", HomeArt.tabPractice, selected == 1, TabKind.Practice, { onSelect(1) }, contentWidth)"))
        val ios = repoFile("apps/ios/Qlutch/ContentView.swift").readText()
        assertTrue(ios.contains("BridgeTab(title: \"Live\", art: HomeArt.tabPractice, selected: tab == .live, slot: .practice, contentWidth: width) { tab = .live }"))
        val iosRules = repoFile("apps/ios/Qlutch/Home/HomeRules.swift").readText()
        assertTrue(iosRules.contains("static let tabPractice = \"3bca0c12ba8e9ac14cd1b9e2518ab589e3ad942a\""))
        // 资产双端一致：android assets/home 与 iOS HomeAssets 下同一张摇杆 png。
        val joystick = "3bca0c12ba8e9ac14cd1b9e2518ab589e3ad942a.png"
        val a = repoFile("apps/android/app/src/main/assets/home/$joystick").readBytes()
        val i = repoFile("apps/ios/Qlutch/HomeAssets/$joystick").readBytes()
        assertTrue(a.contentEquals(i))
        // 可见 ink 高：第 2 个（摇杆）= 第 1 个（首页）—— (924−100)×38.13/1024 = 30.683；(899−125)×40.59/1024 = 30.680。
        assertEquals(38.13f, TabBarSpec.glyphSize[0], 0.001f)
        assertEquals(40.59f, TabBarSpec.glyphSize[1], 0.001f)
        assertEquals(8.53f, TabBarSpec.glyphY[0], 0.001f)
        assertEquals(7.30f, TabBarSpec.glyphY[1], 0.001f)
        assertEquals(248, TabBarSpec.inkLeft[1])
        assertEquals(125, TabBarSpec.inkTop[1])
        assertEquals(776, TabBarSpec.inkRight[1])
        assertEquals(899, TabBarSpec.inkBottom[1])
        val homeHeight = TabBarSpec.visibleHeight(0)
        val liveHeight = TabBarSpec.visibleHeight(1)
        assertEquals(30.683f, homeHeight, 0.01f)
        assertEquals(homeHeight, liveHeight, 0.01f)
        // 上下沿也对齐第 1 个图标（同一水平线，不靠底部另起）。
        val homeTop = TabBarSpec.glyphY[0] + TabBarSpec.inkTop[0] * TabBarSpec.glyphSize[0] / TabBarSpec.source
        val liveTop = TabBarSpec.glyphY[1] + TabBarSpec.inkTop[1] * TabBarSpec.glyphSize[1] / TabBarSpec.source
        assertEquals(homeTop, liveTop, 0.01f)
        // iOS TabBarMetrics 同值。
        assertTrue(ios.contains("static let glyphSize: [CGFloat] = [38.13, 40.59, 0, 46.93, 48.38]"))
        assertTrue(ios.contains("static let glyphY: [CGFloat] = [8.53, 7.30, 0, 4.53, 3.41]"))
        assertTrue(ios.contains("static let inkLeft: [CGFloat] = [82, 248, 0, 109, 173]"))
        assertTrue(ios.contains("static let inkTop: [CGFloat] = [100, 125, 0, 184, 108]"))
        assertTrue(ios.contains("static let inkRight: [CGFloat] = [943, 776, 0, 917, 852]"))
        assertTrue(ios.contains("static let inkBottom: [CGFloat] = [924, 899, 0, 841, 917]"))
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
