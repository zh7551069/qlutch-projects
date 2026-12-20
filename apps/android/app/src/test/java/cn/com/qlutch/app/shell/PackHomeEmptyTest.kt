package cn.com.qlutch.app.shell

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PackHomeEmptyTest {
    @Test
    fun emptyStateOnlyAfterMineCatalogSucceedsWithNoPacks() {
        assertTrue(PackHomeEmptyRules.visible(initialLoading = false, mineReady = true, mineCount = 0, mineTab = true))
        assertFalse(PackHomeEmptyRules.visible(initialLoading = true, mineReady = true, mineCount = 0, mineTab = true))
        assertFalse(PackHomeEmptyRules.visible(initialLoading = false, mineReady = false, mineCount = 0, mineTab = true))
        assertFalse(PackHomeEmptyRules.visible(initialLoading = false, mineReady = true, mineCount = 2, mineTab = true))
        assertFalse(PackHomeEmptyRules.visible(initialLoading = false, mineReady = true, mineCount = 0, mineTab = false))
    }

    @Test
    fun emptyArtScalesFromThe390Board() {
        assertEquals(156f, PackHomeEmptyRules.designPx(PackHomeEmptySpec.CIRCLE, 390f), 0.001f)
        assertEquals(156f * 360f / 390f, PackHomeEmptyRules.designPx(PackHomeEmptySpec.CIRCLE, 360f), 0.001f)
        assertEquals(156f * 430f / 390f, PackHomeEmptyRules.designPx(PackHomeEmptySpec.CIRCLE, 800f), 0.001f)
        assertEquals("还没有知识包", PackHomeEmptySpec.TITLE)
        assertEquals("创建第一个知识包开始学习", PackHomeEmptySpec.SUBTITLE)
    }

    @Test
    fun packHomePagesShowEmptyCopyWithoutArchiveRowOrPublicReuse() {
        val android = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/PackHomePage.kt").readText()
        val androidEmpty = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/PackHomeEmpty.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/Shell/PackHomePage.swift").readText()
        val iosEmpty = repoFile("apps/ios/Qlutch/Shell/PackHomeEmpty.swift").readText()

        assertTrue(android.contains("PackHomeEmptyRules.visible(initialLoading, mineReady, mine.size, tab == PackTab.Mine)"))
        assertTrue(android.contains("PackMineEmptyState(scale = scale, minHeight = remain)"))
        assertTrue(android.contains("mineReady = true"))
        assertTrue(androidEmpty.contains("还没有知识包"))
        assertTrue(androidEmpty.contains("创建第一个知识包开始学习"))
        assertTrue(androidEmpty.contains("PublicRaster.EmptyPack"))
        assertFalse(android.contains("查看已归档的知识包"))
        assertFalse(androidEmpty.contains("查看已归档的知识包"))
        assertFalse(android.contains("未定稿"))
        assertTrue(android.contains("FilterRow("))
        assertFalse(android.substringAfter("} else {\n                FilterRow(").contains("PackMineEmptyState"))

        assertTrue(ios.contains("PackHomeEmptyRules.visible(initialLoading: initialLoading, mineReady: mineReady, mineCount: loadedMine.count, mineTab: tab == .mine)"))
        assertTrue(ios.contains("PackMineEmptyState(scale: PublicScale.of(tabContentWidth), minHeight: remain)"))
        assertTrue(ios.contains("mineReady = cached != nil"))
        assertTrue(ios.contains("mineReady = true"))
        assertTrue(iosEmpty.contains("还没有知识包"))
        assertTrue(iosEmpty.contains("创建第一个知识包开始学习"))
        assertTrue(iosEmpty.contains("PublicRasterImage(asset: .emptyPack)"))
        assertFalse(ios.contains("查看已归档的知识包"))
        assertFalse(iosEmpty.contains("查看已归档的知识包"))
        assertFalse(ios.contains("未定稿"))
        assertTrue(ios.contains("private var publicBody: some View"))
        assertFalse(ios.substringAfter("private var publicBody: some View").substringBefore("private var filterRow").contains("PackMineEmptyState"))

        assertTrue(repoFile("apps/android/app/src/main/assets/public/empty-pack.png").isFile)
        assertTrue(repoFile("apps/ios/Qlutch/PublicAssets/empty-pack.png").isFile)
        assertTrue(repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicLibrary.kt").readText().contains("EmptyPack(\"empty-pack.png\")"))
        assertTrue(repoFile("apps/ios/Qlutch/UI/PublicLibrary.swift").readText().contains("case emptyPack = \"empty-pack\""))
    }

    private fun repoFile(relative: String): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(8) {
            val candidate = File(dir, relative)
            if (candidate.exists()) return candidate
            dir = dir.parentFile ?: return candidate
        }
        error("missing $relative")
    }
}
