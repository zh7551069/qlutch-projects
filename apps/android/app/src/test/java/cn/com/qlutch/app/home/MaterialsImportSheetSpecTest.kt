package cn.com.qlutch.app.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 学习材料弹框家族公共规格：关闭钮=裸 18 盒 X 图标无白圆底（设计稿 D8-Magic-Import closex 18×18）+36 透明热区；弹层贴底自适应、顶部圆角、键盘避让。 */
class MaterialsImportSheetSpecTest {
    @Test
    fun bridgeCloseButtonsShareThePublicCircleSpec() {
        val ui = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsBridgeUi.kt").readText()
        // 去圆只留 X：36 只作透明热区，不画白圆与阴影；X 图标 18×18。
        assertTrue(ui.contains("val isClose = icon == \"close\""))
        assertTrue(ui.contains("val circle = if (isClose) 36f else size"))
        assertTrue(ui.contains("val mark = if (isClose) 18f else size * 0.42f"))
        assertTrue(ui.contains(".background(if (isClose) Color.Transparent else"))
        assertTrue(ui.contains("elevated && !isClose"))
        val ios = repoFile("apps/ios/Qlutch/Home/MaterialsBridgeUI.swift").readText()
        assertTrue(ios.contains("private var isClose: Bool { icon == \"close\" }"))
        assertTrue(ios.contains("private var circle: CGFloat { isClose ? 36 : size }"))
        assertTrue(ios.contains("private var mark: CGFloat { isClose ? 18 : size * 0.42 }"))
        assertTrue(ios.contains(".background(isClose ? Color.clear :"))
        assertTrue(ios.contains("(elevated && !isClose)"))
    }

    @Test
    fun importSheetRisesFromTheScreenBottomInsteadOfFloatingInTheMiddle() {
        val flow = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt").readText()
        assertFalse(flow.contains(".padding(top = bridgeDp(sheetTop, scale))"))
        assertFalse(flow.contains("heightIn(min = (screenH"))
        assertFalse(flow.contains("heightIn(max = (screenH"))
        // 贴底自适应：BottomCenter 对齐 + 顶边上限 heightIn + 顶部圆角 + 键盘上移兜底。
        assertTrue(flow.contains(".align(Alignment.BottomCenter)"))
        assertTrue(flow.contains(".heightIn(max = maxHeight - bridgeDp(sheetTop, scale))"))
        assertTrue(flow.contains("RoundedCornerShape(topStart = bridgeDp(28f, scale), topEnd = bridgeDp(28f, scale))"))
        assertTrue(flow.contains(".offset { IntOffset(0, -keyboardPx) }"))
        assertTrue(flow.contains("getWindowVisibleDisplayFrame"))
        assertTrue(flow.contains(".verticalScroll(rememberScrollState())"))
        // 宿主把导入弹框直接挂在遮罩 Box 上，不再经过共享滚动容器。
        val library = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt").readText()
        assertTrue(library.contains("} else Column("))
        assertFalse(library.contains("screen == \"move\" || importOpen) Modifier"))
        val ios = repoFile("apps/ios/Qlutch/Home/MaterialsImportFlow.swift").readText()
        assertTrue(ios.contains("ViewThatFits(in: .vertical)"))
        assertTrue(ios.contains("max(0, geo.size.height - bridgePx(sheetTop, scale))"))
        assertTrue(ios.contains("UnevenRoundedRectangle(topLeadingRadius"))
        assertTrue(ios.contains(".frame(maxHeight: .infinity, alignment: .bottom)"))
        assertFalse(ios.contains(".padding(.top, bridgePx(sheetTop, scale))"))
        assertFalse(ios.contains(".frame(minHeight: max(0, geo.size.height"))
        // 宿主只忽略容器安全区（遮罩自身的 ignoresSafeArea 保留），贴底弹层随键盘自动上移。
        val iosLibrary = repoFile("apps/ios/Qlutch/Home/MaterialsLibrary.swift").readText()
        assertTrue(iosLibrary.contains(".ignoresSafeArea(.container)"))
        assertTrue(iosLibrary.contains(".ignoresSafeArea()"))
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
