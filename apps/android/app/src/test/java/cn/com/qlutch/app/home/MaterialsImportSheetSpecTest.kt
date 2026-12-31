package cn.com.qlutch.app.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 学习材料弹框家族公共规格：关闭钮 Ø40 + 18 盒图标；弹层顶边固定、白底包住内容、不留拉伸空白。 */
class MaterialsImportSheetSpecTest {
    @Test
    fun bridgeCloseButtonsShareThePublicCircleSpec() {
        val ui = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsBridgeUi.kt").readText()
        assertTrue(ui.contains("if (icon == \"close\") 40f"))
        assertTrue(ui.contains("if (icon == \"close\") 18f"))
        val ios = repoFile("apps/ios/Qlutch/Home/MaterialsBridgeUi.swift").readText()
        assertTrue(ios.contains("icon == \"close\" ? 40 : size"))
        assertTrue(ios.contains("icon == \"close\" ? 18 : size * 0.42"))
    }

    @Test
    fun importSheetHugsContentInsteadOfStretchingToTheScreenBottom() {
        val flow = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt").readText()
        assertFalse(flow.contains("heightIn(min = (screenH"))
        assertFalse(flow.contains("heightIn(max = (screenH"))
        // 顶边固定在设计位置；白底四角圆角、内容自适应；超高时弹层内滚动。
        assertTrue(flow.contains(".padding(top = bridgeDp(sheetTop, scale))"))
        assertTrue(flow.contains("clip(RoundedCornerShape(bridgeDp(28f, scale)))"))
        assertTrue(flow.contains(".verticalScroll(rememberScrollState())"))
        // 宿主把导入弹框直接挂在遮罩 Box 上，不再经过共享滚动容器。
        val library = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt").readText()
        assertTrue(library.contains("} else Column("))
        assertFalse(library.contains("screen == \"move\" || importOpen) Modifier"))
        val ios = repoFile("apps/ios/Qlutch/Home/MaterialsImportFlow.swift").readText()
        assertTrue(ios.contains("ViewThatFits(in: .vertical)"))
        assertTrue(ios.contains("RoundedRectangle(cornerRadius: bridgePx(28, scale))"))
        assertFalse(ios.contains(".frame(minHeight: max(0, geo.size.height"))
        assertFalse(ios.contains("UnevenRoundedRectangle(topLeadingRadius"))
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
