package cn.com.qlutch.app.ui

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        // 复用公共弹层、搜索胶囊、tall 高度（不超出屏幕上边界）与菜单定位/白卡样式
        assertTrue(sheet.contains("PublicSheet("))
        assertTrue(sheet.contains("BoxWithConstraints(modifier.fillMaxSize())"))
        assertTrue(sheet.contains("val sheetHeight = tallFlowVisibleHeight(viewportW, viewportH).dp"))
        assertTrue(sheet.contains("minHeight = sheetHeight,\n        heightCap = sheetHeight,"))
        // 内容左右 16 设计 px：搜索胶囊 / 我想学卡 / 继续学卡片同宽 358（原始截图实测 16..374）。
        assertTrue(sheet.contains("horizontalPadding = d(16f),"))
        assertTrue(sheet.contains("SearchCapsule("))
        assertTrue(sheet.contains("widthPx = 358f"))
        assertTrue(sheet.contains("height = SearchCapsuleHeight.Size52"))
        assertTrue(sheet.contains("Popup("))
        assertTrue(sheet.contains("PackMenuPositionProvider(gapX, gapY, alignEnd = false)"))
        assertTrue(sheet.contains("LessonSourceMenu(scale = scale)"))
        assertTrue(sheet.contains("LessonSource.entries.forEachIndexed"))
        assertTrue(sheet.contains(".width(d(200f))"))
        assertTrue(sheet.contains(".height(d(46f))"))
        assertTrue(sheet.contains("Color(0xFFEDEEF2)"))
        // 「+」按钮是 Popup 的锚点；输入框有内容时右下角自动出现发送消息按钮
        assertTrue(sheet.contains("contentDescription = \"添加学习来源\""))
        assertTrue(sheet.indexOf("onClick = { menuOpen = true }") < sheet.indexOf("LessonSourceMenu("))
        assertTrue(sheet.contains("if (goal.isNotBlank()) {"))
        assertTrue(sheet.contains("onClick = { onSend(goal.trim()) }"))
        assertTrue(sheet.contains("contentDescription = \"发送消息\""))
        assertTrue(sheet.contains("Modifier.size(d(36f)).clip(CircleShape).background(if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.page else LessonInk)"))
        assertTrue(sheet.indexOf("if (goal.isNotBlank()) {") > sheet.indexOf("onClick = { menuOpen = true }"))
        // 间距：搜索胶囊与上方关闭圆钮留 16 设计 px；发送按钮在 44 盒内右下对齐，卡片右/下内边距同为 12
        assertTrue(sheet.contains("Column(Modifier.padding(top = d(16f)), verticalArrangement = Arrangement.spacedBy(d(18f))) {"))
        assertTrue(sheet.contains(".padding(start = d(20f), end = d(12f), top = d(18f), bottom = d(12f)),"))
        assertTrue(sheet.contains("contentDescription = \"发送消息\" },\n                            contentAlignment = Alignment.BottomEnd,"))
        // 「+」号：墨迹 13.3×13.3 设计 px、描边 1.5、圆头、#0F172A；左缘与输入文案左缘对齐（距卡片左 20），
        // 墨迹在 44 盒内中心 y = 29.35 → 底缘距卡片底同为 20（左/底间距一致）
        assertTrue(sheet.contains("Canvas(Modifier.size(d(44f))) {\n                            val k = size.width / 44f\n                            val sw = 1.5f * k\n                            val cx = 6.65f * k\n                            val cy = 29.35f * k\n                            val half = (13.3f - 1.5f) / 2f * k"))
        assertTrue(sheet.contains("drawLine(plusInk, Offset(cx - half, cy), Offset(cx + half, cy), sw, cap = StrokeCap.Round)"))
        assertTrue(sheet.contains("drawLine(plusInk, Offset(cx, cy - half), Offset(cx, cy + half), sw, cap = StrokeCap.Round)"))
        assertFalse(sheet.contains("drawPhosphor(PhosphorIcon.Plus, LessonInk)"))
        // 外层 44 触控盒不能 clip(CircleShape)：否则右下对齐的 Ø36 圆钮右下角会被 44 圆形裁掉
        val sendTouch = sheet.substringAfter("if (goal.isNotBlank()) {").substringBefore("contentDescription = \"发送消息\" }")
        assertFalse(sendTouch.contains("clip(CircleShape)"))
        assertTrue(sheet.contains("Modifier.size(d(36f)).clip(CircleShape).background(if (cn.com.qlutch.app.ui.qlutchDarkActive()) cn.com.qlutch.app.ui.QlutchDarkTheme.page else LessonInk)"))
        // 来源菜单右侧线性图标统一 24 设计 px 方盒、2 单位描边、外沿 1..23（22×22）
        val iconFn = sheet.substringAfter("private fun LessonSourceIcon(")
        assertTrue(iconFn.contains("val slot = Modifier.size(d(24f))"))
        assertTrue(iconFn.contains("val u = size.minDimension / 24f"))
        assertTrue(iconFn.contains("val stroke = Stroke(width = 2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)"))
        assertTrue(iconFn.contains("lineTo(22f * u, 22f * u)"))

        val ios = repoFile("apps/ios/Qlutch/UI/LessonPickSheet.swift").readText()
        assertTrue(ios.contains("struct LessonPickSheet: View"))
        assertTrue(ios.contains("PublicSheet("))
        assertTrue(ios.contains("minHeight: minH,\n                heightCap: minH,\n                // 内容左右 16 设计 px（原始截图：搜索胶囊 / 我想学卡 / 继续学卡片同宽 358、左缘对齐 16）。\n                horizontalPadding: 16\n            ) {"))
        assertTrue(ios.contains("tallFlowVisibleHeight(contentWidth: proxy.size.width, viewportHeight: proxy.size.height)"))
        assertTrue(ios.contains("SearchCapsule("))
        assertTrue(ios.contains("widthPx: 358"))
        assertTrue(ios.contains("height: .Size52"))
        assertTrue(ios.contains(".popover("))
        assertTrue(ios.contains("struct LessonSourceMenu: View"))
        assertTrue(ios.contains(".frame(width: 200 * scale)"))
        assertTrue(ios.contains(".frame(height: 46 * scale)"))
        // 有输入内容才出现发送按钮（右下角、深色圆钮 + 白色向上箭头）
        assertTrue(ios.contains("if !goal.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {"))
        assertTrue(ios.contains("onSend(goal.trimmingCharacters(in: .whitespacesAndNewlines))"))
        assertTrue(ios.contains(".accessibilityLabel(\"发送消息\")"))
        assertTrue(ios.contains("Circle()\n                                .fill(QlutchDarkTheme.active ? QlutchDarkTheme.page : lessonInk)\n                                .frame(width: 36 * scale, height: 36 * scale)"))
        assertTrue(ios.contains("private struct LessonSendArrow: View"))
        assertTrue(ios.contains("private struct LessonPlusMark: View"))
        assertTrue(ios.contains("let sw = 1.5 * k\n            let cx = 6.65 * k\n            let cy = 29.35 * k\n            let half = (13.3 - 1.5) / 2 * k"))
        assertTrue(ios.contains("LessonPlusMark()\n                        .frame(width: 44 * scale, height: 44 * scale, alignment: .leading)"))
        // 间距与图标统一尺寸（24 方盒 / 2 单位描边 / 22×22 外沿）
        assertTrue(ios.contains(".padding(.top, 16 * scale)"))
        assertTrue(ios.contains(".padding(.trailing, 12 * scale)\n        .padding(.top, 18 * scale)\n        .padding(.bottom, 12 * scale)"))
        assertTrue(ios.contains(".frame(width: 44 * scale, height: 44 * scale, alignment: .bottomTrailing)"))
        assertTrue(ios.contains("let side = 24 * scale"))
        assertTrue(ios.contains("let u = min(size.width, size.height) / 24"))
        assertTrue(ios.contains("page.addLine(to: CGPoint(x: 22 * u, y: 22 * u))"))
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
        // FAB 先弹「学习方式选择」半弹框；点选「AI私教」仅选中不直接弹，再点下方「开始学习」且选了 AI私教才弹「选择课程」。
        assertTrue(main.contains("onBeginLearn = { if (!homeDrawer && !homeImport && !homeSchool) { learnFlowHaptics(haptics); beginOpen = true } },"))
        assertTrue(main.contains("onMode = { learnMode = it },"))
        assertTrue(main.contains("LearnMode.Tutor -> {\n                            beginOpen = false\n                            lessonPickOpen = true\n                        }"))
        assertTrue(main.contains("onSend = { showDevNotice() },"))
        assertTrue(main.contains("LessonPickSheet("))
        assertTrue(main.contains("LessonModeSheet(") || main.contains("LearnModeSheet("))
        assertTrue(main.contains("LessonSource.Pdf, LessonSource.PowerPoint -> { lessonPickOpen = false; pendingImport = ImportEntry.File }"))
        assertTrue(main.contains("LessonSource.Photo -> { lessonPickOpen = false; pendingImport = ImportEntry.Photo }"))
        assertTrue(main.contains("LessonSource.Notes -> { lessonPickOpen = false; pendingImport = ImportEntry.Note }"))
        assertTrue(main.contains("LessonSource.YouTube -> { lessonPickOpen = false; pendingImport = ImportEntry.Video }"))
        assertTrue(main.contains("LessonSource.Equation -> showDevNotice()"))
        assertTrue(main.contains("pendingImport = pendingImport,"))
        assertTrue(main.contains("onPendingImportConsumed = { pendingImport = null },"))
        // 「继续学」= 首页快照「接着学」经 StudyResumeLogic 映射；点卡片收起弹框并打开对应知识包。
        assertTrue(main.contains("val resume = remember(lessonPickOpen, accessToken) {\n                StudyResumeLogic.resume(HomeV1Cache.peek(accessToken)?.first)\n            }"))
        assertTrue(main.contains("resume = resume,"))
        assertTrue(main.contains("onResume = { item ->\n                    lessonPickOpen = false\n                    if (item.packId.isNotEmpty()) openPack(item.packId)\n                },"))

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
        assertTrue(iosRoot.contains("onMode: { learnMode = $0 },"))
        assertTrue(iosRoot.contains("} else if learnMode == .tutor {\n                            beginOpen = false\n                            lessonPickOpen = true\n                        } else {"))
        assertTrue(iosRoot.contains("onSend: { _ in showDevNotice() }"))
        assertTrue(iosRoot.contains("LessonPickSheet(\n                    onDismiss: { lessonPickOpen = false },"))
        assertTrue(iosRoot.contains("case .pdf, .powerpoint:\n                            lessonPickOpen = false\n                            pendingImport = .file"))
        assertTrue(iosRoot.contains("pendingImport = .note"))
        assertTrue(iosRoot.contains("pendingImport = .video"))
        assertTrue(iosRoot.contains("resume: StudyResumeLogic.resume(HomeV1Cache.shared.peek(accessToken)?.presentation),"))
        assertTrue(iosRoot.contains("onResume: { item in\n                        // 点「继续学」卡片：收起弹框，打开对应知识包详情。\n                        lessonPickOpen = false\n                        if !item.packId.isEmpty {\n                            autoStartPractice = false\n                            openPointPickOnArrive = false\n                            returnToPackPick = false\n                            openedPack = item.packId\n                            NotificationCenter.default.post(name: .qlutchResetHomeExpand, object: nil)\n                        }\n                    }"))
        assertTrue(iosRoot.contains("showDevNotice()"))
        val iosHome = repoFile("apps/ios/Qlutch/Home/HomeV1Screen.swift").readText()
        assertTrue(iosHome.contains("var pendingImport: ImportEntry? = nil"))
        assertTrue(iosHome.contains(".onChange(of: pendingImport) { _, request in"))
        val iosImport = repoFile("apps/ios/Qlutch/Home/ImportSheet.swift").readText()
        assertTrue(iosImport.contains("case plus, file, photo, more, packPlus, note, video"))
        assertTrue(iosImport.contains("case .note:\n            state.frame = .note"))
        assertTrue(iosImport.contains("case .video:\n            state.frame = .video"))
    }

    @Test
    fun homeFabIsDrawnAboveTheTabGradientBackdrop() {
        // Android：首页圆钮提到 MainActivity 壳层，画在 TabFooter（含渐变透明遮罩）之后、「选择课程」等弹层之前；
        // HomeV1Screen 传 showFab = false 不再在页面层重复画；录音页打开时隐藏。
        val main = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt").readText()
        assertTrue(main.contains("var homeRecording by remember { mutableStateOf(false) }"))
        assertTrue(main.contains("showFab = false,"))
        assertTrue(main.contains("onRecordingChange = { homeRecording = it },"))
        assertTrue(main.contains("HomeV1FloatingButton("))
        assertTrue(main.contains("if (selected == 0 && !homeDrawer && !homeImport && !homeSchool && !homeRecording && linked.isNullOrEmpty() && openedPack.isNullOrEmpty()) {"))
        val tabFooterAt = main.indexOf("TabFooter(selected, bottomInset) { selected = it }")
        val fabAt = main.indexOf("HomeV1FloatingButton(")
        val lessonAt = main.indexOf("if (lessonPickOpen && selected == 0")
        assertTrue(tabFooterAt in 0 until fabAt)
        assertTrue(fabAt in 0 until lessonAt)

        val home = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt").readText()
        assertTrue(home.contains("showFab: Boolean = true,"))
        assertTrue(home.contains("onRecordingChange: (Boolean) -> Unit = {},"))
        assertTrue(home.contains("if (showFab) {\n            FabButton("))
        assertTrue(home.contains("internal fun HomeV1FloatingButton("))
        assertTrue(home.contains("LaunchedEffect(recording != null) { onRecordingChange(recording != null) }"))

        // iOS：同口径，ContentView 把 HomeV1FloatingButton 画在 tabFooter 之后、LessonPickSheet 之前。
        val iosRoot = repoFile("apps/ios/Qlutch/ContentView.swift").readText()
        assertTrue(iosRoot.contains("@State private var homeRecording = false"))
        assertTrue(iosRoot.contains("showFab: false,"))
        assertTrue(iosRoot.contains("onRecordingChange: { homeRecording = $0 }"))
        assertTrue(iosRoot.contains("HomeV1FloatingButton(scale: fabScale) {"))
        val iosFooterAt = iosRoot.indexOf("if !homeDrawer && !homeImport && !homeSchool && (packId == nil || accessToken.isEmpty) && openedPack == nil && !hidesDock {\n                tabFooter")
        val iosFabAt = iosRoot.indexOf("HomeV1FloatingButton(scale: fabScale) {")
        val iosLessonAt = iosRoot.indexOf("if lessonPickOpen && tab == .home")
        assertTrue(iosFooterAt in 0 until iosFabAt)
        assertTrue(iosFabAt in 0 until iosLessonAt)

        val iosHome = repoFile("apps/ios/Qlutch/Home/HomeV1Screen.swift").readText()
        assertTrue(iosHome.contains("var showFab = true"))
        assertTrue(iosHome.contains("var onRecordingChange: (Bool) -> Void = { _ in }"))
        assertTrue(iosHome.contains("if showFab {\n                fab"))
        assertTrue(iosHome.contains("struct HomeV1FloatingButton: View"))
        assertTrue(iosHome.contains(".onChange(of: recording != nil) { _, open in onRecordingChange(open) }"))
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
