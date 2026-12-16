package cn.com.qlutch.app.ui

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 首页右下圆形按钮 →「选择课程」弹框（附件 1）→「+」来源 pop 弹框（附件 2）：
 * 复用公共 PublicSheet / SearchCapsule / PackMenuPositionProvider / Popup（iOS 系统 popover）与已有导入链路；英文按语义译为中文。
 */
class LessonPickSheetTest {
    @Test
    fun lessonSourcesUseChineseLabelsByMeaning() {
        assertEquals(listOf("PDF", "PowerPoint", "YouTube", "笔记", "照片", "公式"), LessonSource.entries.map { it.label })
        // 附件里的英文按语义翻译：Pick a lesson → 选择课程，Search → 搜索，I want to study... → 我想学…，Notes → 笔记，Photo → 照片，Equation → 公式
        val sheet = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/LessonPickSheet.kt").readText()
        assertTrue(sheet.contains("\"选择课程\""))
        assertTrue(sheet.contains("placeholder = \"搜索\""))
        assertTrue(sheet.contains("\"我想学…\""))
        val ios = repoFile("apps/ios/Qlutch/UI/LessonPickSheet.swift").readText()
        assertTrue(ios.contains("Text(\"选择课程\")"))
        assertTrue(ios.contains("placeholder: \"搜索\""))
        assertTrue(ios.contains("prompt: Text(\"我想学…\")"))
        assertTrue(ios.contains("case .notes: return \"笔记\""))
        assertTrue(ios.contains("case .photo: return \"照片\""))
        assertTrue(ios.contains("case .equation: return \"公式\""))
    }

    @Test
    fun sheetReusesPublicSheetSearchAndTheSharedMenuPopover() {
        val sheet = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/LessonPickSheet.kt").readText()
        // 复用公共弹层、搜索胶囊、tall 高度与菜单定位/白卡样式
        assertTrue(sheet.contains("PublicSheet("))
        assertTrue(sheet.contains("minHeight = tallFlowVisibleHeight(widthDp, heightDp).dp"))
        assertTrue(sheet.contains("SearchCapsule("))
        assertTrue(sheet.contains("widthPx = 350f"))
        assertTrue(sheet.contains("height = SearchCapsuleHeight.Size52"))
        assertTrue(sheet.contains("Popup("))
        assertTrue(sheet.contains("PackMenuPositionProvider(gapX, gapY, alignEnd = false)"))
        assertTrue(sheet.contains("LessonSourceMenu(scale = scale)"))
        assertTrue(sheet.contains("LessonSource.entries.forEachIndexed"))
        assertTrue(sheet.contains(".width(d(200f))"))
        assertTrue(sheet.contains(".height(d(46f))"))
        assertTrue(sheet.contains("Color(0xFFEDEEF2)"))
        // 「+」按钮是 Popup 的锚点
        assertTrue(sheet.contains("contentDescription = \"添加学习来源\""))
        assertTrue(sheet.indexOf("onClick = { menuOpen = true }") < sheet.indexOf("LessonSourceMenu("))

        val ios = repoFile("apps/ios/Qlutch/UI/LessonPickSheet.swift").readText()
        assertTrue(ios.contains("struct LessonPickSheet: View"))
        assertTrue(ios.contains("PublicSheet("))
        assertTrue(ios.contains("minHeight: minH"))
        assertTrue(ios.contains("tallFlowVisibleHeight(contentWidth: proxy.size.width, viewportHeight: proxy.size.height)"))
        assertTrue(ios.contains("SearchCapsule("))
        assertTrue(ios.contains("widthPx: 350"))
        assertTrue(ios.contains("height: .Size52"))
        assertTrue(ios.contains(".popover("))
        assertTrue(ios.contains("struct LessonSourceMenu: View"))
        assertTrue(ios.contains(".frame(width: 200 * scale)"))
        assertTrue(ios.contains(".frame(height: 46 * scale)"))
    }

    @Test
    fun menuAnchorsBelowThePlusAlignedToItsLeadingEdge() {
        // 与公共 ⋮ 菜单共用的定位器：alignEnd = false → 左缘 = 锚点左缘 + gapX，顶缘 = 锚点底 + gapY。
        val provider = PackMenuPositionProvider(gapX = 0, gapY = 13, alignEnd = false)
        assertEquals(
            IntOffset(100, 244 + 13),
            provider.calculatePosition(IntRect(100, 200, 144, 244), IntSize(1080, 2400), LayoutDirection.Ltr, IntSize(200, 278)),
        )
        // 超出右缘时夹回窗口内（留 gapY 边距）。
        assertEquals(
            IntOffset(1080 - 200 - 13, 257),
            provider.calculatePosition(IntRect(1000, 200, 1044, 244), IntSize(1080, 2400), LayoutDirection.Ltr, IntSize(200, 278)),
        )
    }

    @Test
    fun homeFabOpensLessonPickAndSourcesReuseExistingImportEntries() {
        val main = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt").readText()
        assertTrue(main.contains("var lessonPickOpen by remember { mutableStateOf(false) }"))
        // 先弹「学习方式选择」半弹框；在其中选「AI私教」才弹「选择课程」半弹框。
        assertTrue(main.contains("onBeginLearn = { if (!homeDrawer && !homeImport && !homeSchool) { learnFlowHaptics(haptics); beginOpen = true } },"))
        assertTrue(main.contains("onMode = { next ->\n                    learnMode = next\n                    if (next == LearnMode.Tutor) {\n                        beginOpen = false\n                        lessonPickOpen = true\n                    }\n                },"))
        assertTrue(main.contains("LearnMode.Tutor -> {\n                            beginOpen = false\n                            lessonPickOpen = true\n                        }"))
        assertTrue(main.contains("LearnModeSheet("))
        assertTrue(main.contains("LessonPickSheet("))
        assertTrue(main.contains("LessonSource.Pdf, LessonSource.PowerPoint -> { lessonPickOpen = false; pendingImport = ImportEntry.File }"))
        assertTrue(main.contains("LessonSource.Photo -> { lessonPickOpen = false; pendingImport = ImportEntry.Photo }"))
        assertTrue(main.contains("LessonSource.Notes -> { lessonPickOpen = false; pendingImport = ImportEntry.Note }"))
        assertTrue(main.contains("LessonSource.YouTube -> { lessonPickOpen = false; pendingImport = ImportEntry.Video }"))
        assertTrue(main.contains("LessonSource.Equation -> showDevNotice()"))
        assertTrue(main.contains("pendingImport = pendingImport,"))
        assertTrue(main.contains("onPendingImportConsumed = { pendingImport = null },"))

        val home = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt").readText()
        assertTrue(home.contains("pendingImport: ImportEntry? = null,"))
        assertTrue(home.contains("LaunchedEffect(pendingImport) {"))
        assertTrue(home.contains("importEntry = request"))

        val logic = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/ImportSheetLogic.kt").readText()
        assertTrue(logic.contains("internal enum class ImportEntry { Plus, File, Photo, More, PackPlus, Note, Video }"))
        assertTrue(logic.contains("ImportEntry.Note -> fresh.copy(frame = ImportFrame.Note)"))
        assertTrue(logic.contains("ImportEntry.Video -> fresh.copy(frame = ImportFrame.Video)"))

        val cards = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicCards.kt").readText()
        assertTrue(cards.contains("private val alignEnd: Boolean = true,"))
        assertTrue(cards.contains("val rawX = if (alignEnd) anchorBounds.right - gapX - popupContentSize.width else anchorBounds.left + gapX"))

        val iosRoot = repoFile("apps/ios/Qlutch/ContentView.swift").readText()
        assertTrue(iosRoot.contains("@State private var lessonPickOpen = false"))
        assertTrue(iosRoot.contains("onBeginLearn: { if !homeDrawer && !homeImport && !homeSchool { learnFlowHaptic(); learnFlowAnimate { beginOpen = true } } },"))
        assertTrue(iosRoot.contains("if next == .tutor {\n                            beginOpen = false\n                            lessonPickOpen = true\n                        }"))
        assertTrue(iosRoot.contains("} else if learnMode == .tutor {\n                            beginOpen = false\n                            lessonPickOpen = true\n                        } else {"))
        assertTrue(iosRoot.contains("LessonPickSheet(onDismiss: { lessonPickOpen = false }) { source in"))
        assertTrue(iosRoot.contains("case .pdf, .powerpoint:\n                        lessonPickOpen = false\n                        pendingImport = .file"))
        assertTrue(iosRoot.contains("pendingImport = .note"))
        assertTrue(iosRoot.contains("pendingImport = .video"))
        assertTrue(iosRoot.contains("showDevNotice()"))
        val iosHome = repoFile("apps/ios/Qlutch/Home/HomeV1Screen.swift").readText()
        assertTrue(iosHome.contains("var pendingImport: ImportEntry? = nil"))
        assertTrue(iosHome.contains(".onChange(of: pendingImport) { _, request in"))
        val iosImport = repoFile("apps/ios/Qlutch/Home/ImportSheet.swift").readText()
        assertTrue(iosImport.contains("case plus, file, photo, more, packPlus, note, video"))
        assertTrue(iosImport.contains("case .note:\n            state.frame = .note"))
        assertTrue(iosImport.contains("case .video:\n            state.frame = .video"))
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
