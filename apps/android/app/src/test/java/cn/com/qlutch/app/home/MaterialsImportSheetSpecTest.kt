package cn.com.qlutch.app.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 学习材料弹框家族公共规格：共用 BridgeCircleButton close 仍为裸叉；学习材料清单内关闭改为 42 白底圆统一样式；弹层贴底自适应、顶部圆角、键盘避让。 */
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
        assertTrue(flow.contains("heightIn(max = maxSheetHeight)") || flow.contains(".heightIn(max = maxHeight - bridgeDp(sheetTop, scale))") || flow.contains("maxSheetHeight"))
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
        assertTrue(ios.contains("geo.size.height - bridgePx(sheetTop, scale)"))
        assertTrue(ios.contains("UnevenRoundedRectangle(topLeadingRadius"))
        assertTrue(ios.contains(".frame(maxHeight: .infinity, alignment: .bottom)"))
        assertFalse(ios.contains(".padding(.top, bridgePx(sheetTop, scale))"))
        assertFalse(ios.contains(".frame(minHeight: max(0, geo.size.height"))
        // 宿主只忽略容器安全区（遮罩自身的 ignoresSafeArea 保留），贴底弹层随键盘自动上移。
        val iosLibrary = repoFile("apps/ios/Qlutch/Home/MaterialsLibrary.swift").readText()
        assertTrue(iosLibrary.contains(".ignoresSafeArea(.container)"))
        assertTrue(iosLibrary.contains(".ignoresSafeArea()"))
    }

    @Test
    fun magicImportChoicesUseSheetLocalArtAndFixedLayout() {
        val flow = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt").readText()
        assertTrue(flow.contains("MagicImportTitleRow"))
        assertTrue(flow.contains("MagicImportRow"))
        assertTrue(flow.contains("\"mi-wand\""))
        assertTrue(flow.contains("MaterialsSheetCloseButton"))
        assertTrue(flow.contains("\"mi-scan\""))
        assertTrue(flow.contains("\"mi-paste\""))
        assertTrue(flow.contains("\"mi-pdf\""))
        assertTrue(flow.contains("\"mi-chevron\""))
        assertTrue(flow.contains("bridgeDp(564f, scale)"))
        assertTrue(flow.contains("bridgeDp(19f, scale)"))
        assertTrue(flow.contains("bridgeDp(32f, scale)"))
        assertTrue(flow.contains("clip(RoundedCornerShape(bridgeDp(20.52f, scale))).border(bridgeDp(1f, scale)"))
        assertFalse(flow.contains("clip(RoundedCornerShape(bridgeDp(18f, scale))).border(bridgeDp(1f, scale), cn.com.qlutch.app.ui.qlutchBorder(Color(0xFFE1E8EF))"))
        assertTrue(flow.contains("border(bridgeDp(1f, scale)"))
        assertTrue(flow.contains("bridgeDp(6.1f, scale)"))
        assertTrue(flow.contains("bridgeDp(6.95f, scale)"))
        assertTrue(flow.contains("bridgeDp(232f / 3f, scale)"))
        assertFalse(flow.contains("RoundedCornerShape(bridgeDp(24f, scale))).border(bridgeDp(1.5f, scale)"))
        assertTrue(flow.contains("padding(end = bridgeDp(28f, scale))"))
        assertTrue(flow.contains("MaterialsSheetCloseButton"))
        assertTrue(flow.contains("size(width = bridgeDp(7f, scale), height = bridgeDp(12f, scale))"))
        // Shared close default stays bare X for other sheets.
        assertTrue(flow.contains("MaterialsSheetCloseButton"))
        assertFalse(flow.contains("BridgeImportRow(\"拍摄你的笔记\", \"ill-import\""))
        assertFalse(flow.contains("BridgeImage(\"pencil\", Modifier.size(bridgeDp(24f, scale)))"))
        val ios = repoFile("apps/ios/Qlutch/Home/MaterialsImportFlow.swift").readText()
        assertTrue(ios.contains("MagicImportTitleRow"))
        assertTrue(ios.contains("mi-wand"))
        assertTrue(ios.contains("MaterialsSheetCloseButton"))
        assertTrue(ios.contains("mi-scan"))
        assertTrue(ios.contains("mi-paste"))
        assertTrue(ios.contains("mi-pdf"))
        assertTrue(ios.contains("mi-chevron"))
        assertTrue(ios.contains("bridgePx(564, scale)"))
        assertTrue(ios.contains("isMagicChoices || isPhotoSource ? 19 : (isStep1Fixed ? 18 : 16)"))
        assertTrue(ios.contains("RoundedRectangle(cornerRadius: bridgePx(18, scale), style: .circular).stroke(QlutchDarkTheme.border(Color(red: 225/255, green: 232/255, blue: 239/255)), lineWidth: bridgePx(1, scale))"))
        assertTrue(ios.contains(".clipShape(RoundedRectangle(cornerRadius: bridgePx(18, scale), style: .circular))"))
        assertFalse(ios.contains(".clipShape(RoundedRectangle(cornerRadius: bridgePx(18, scale)))"))
        assertTrue(ios.contains("lineWidth: bridgePx(1, scale)"))
        assertTrue(ios.contains("bridgePx(6.1, scale)"))
        assertTrue(ios.contains("bridgePx(6.95, scale)"))
        assertTrue(ios.contains("bridgePx(232.0 / 3.0, scale)"))
        assertFalse(ios.contains("BridgeImportRow(label: \"拍摄你的笔记\", icon: \"ill-import\""))
        val androidWand = repoFile("apps/android/app/src/main/assets/materials-bridge/mi-wand.png")
        val iosWand = repoFile("apps/ios/Qlutch/MaterialsBridgeAssets/mb-mi-wand.png")
        assertTrue(androidWand.exists())
        assertTrue(iosWand.exists())
        // Shared assets must remain for other entries.
        assertTrue(repoFile("apps/android/app/src/main/assets/materials-bridge/pencil.png").exists())
        assertTrue(repoFile("apps/android/app/src/main/assets/materials-bridge/ill-import.png").exists())
        assertTrue(repoFile("apps/android/app/src/main/assets/materials-bridge/ill-notes.png").exists())
        assertTrue(repoFile("apps/android/app/src/main/assets/materials-bridge/pdf-badge.png").exists())
        assertTrue(repoFile("apps/android/app/src/main/assets/materials-bridge/chevron.png").exists())
        assertTrue(repoFile("apps/android/app/src/main/assets/materials-bridge/close.png").exists())
    }

    @Test
    fun photoSourceOnlyMovesTopPaddingToMatchMagicImport() {
        val flow = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/Home/MaterialsImportFlow.swift").readText()
        val condition = """!settings && !pickDeck && !saveInto && stage != "paste" && stage != "step1" && photoMenu"""
        assertTrue(flow.contains("val isPhotoSource = " + condition))
        assertTrue(ios.contains("let isPhotoSource = " + condition))
        assertTrue(flow.contains("""val isMagicChoices = !settings && !pickDeck && !saveInto && stage != "paste" && stage != "step1" && !photoMenu"""))
        assertTrue(ios.contains("""let isMagicChoices = !settings && !pickDeck && !saveInto && stage != "paste" && stage != "step1" && !photoMenu"""))
        assertTrue(flow.contains("if (isMagicChoices) Modifier.padding(top = bridgeDp(19f, scale))"))
        assertTrue(flow.contains("else if (isStep1Fixed) Modifier.padding(top = bridgeDp(18f, scale), bottom = bridgeDp(56f, scale))"))
        assertTrue(flow.contains("else if (isPhotoSource) Modifier.padding(top = bridgeDp(19f, scale), bottom = bridgeDp(16f, scale)).verticalScroll(rememberScrollState())"))
        assertTrue(flow.contains("else Modifier.padding(vertical = bridgeDp(16f, scale)).verticalScroll(rememberScrollState())"))
        assertTrue(ios.contains(".padding(.top, bridgePx(isMagicChoices || isPhotoSource ? 19 : (isStep1Fixed ? 18 : 16), scale))"))
        assertTrue(ios.contains(".padding(.bottom, bridgePx(isMagicChoices ? 0 : (isStep1Fixed ? 56 : 24), scale))"))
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
