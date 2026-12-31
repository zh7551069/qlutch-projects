package cn.com.qlutch.app.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 学习材料弹框家族公共规格：关闭钮=圆形按钮 Ø40 白底阴影 + 内部 14 盒 X 图标（用户指认过大的只是圆内图标）；弹层贴底自适应、顶部圆角、键盘避让。 */
class MaterialsImportSheetSpecTest {
    @Test
    fun bridgeCloseButtonsShareThePublicCircleSpec() {
        val ui = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsBridgeUi.kt").readText()
        // 圆形按钮本体保留（Ø40 白底+阴影），只缩小内部 X 图标。
        assertTrue(ui.contains("val circle = if (isClose) 40f else size"))
        assertTrue(ui.contains("val mark = if (isClose) 14f else size * 0.42f"))
        assertTrue(ui.contains(".background(cn.com.qlutch.app.ui.qlutchSurface())"))
        assertTrue(ui.contains(".then(if (elevated) Modifier.shadow(bridgeDp(4f, scale), CircleShape) else Modifier)"))
        val ios = repoFile("apps/ios/Qlutch/Home/MaterialsBridgeUI.swift").readText()
        assertTrue(ios.contains("private var circle: CGFloat { isClose ? 40 : size }"))
        assertTrue(ios.contains("private var mark: CGFloat { isClose ? 14 : size * 0.42 }"))
        assertTrue(ios.contains(".background(QlutchDarkTheme.surface(Color.white))"))
        assertTrue(ios.contains(".shadow(color: elevated ? Color.black.opacity(0.06) : .clear"))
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
