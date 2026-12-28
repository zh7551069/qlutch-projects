package cn.com.qlutch.app.ui

import cn.com.qlutch.app.home.homeImportCapsuleWidthPx
import cn.com.qlutch.app.home.homeImportContentDesign
import cn.com.qlutch.app.home.homeImportQuickWidthPx
import cn.com.qlutch.app.chat.chatKeyboardBottomPx
import cn.com.qlutch.app.chat.chatKeyboardVisible
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PublicLibraryTest {
    @Test
    fun scaleIsAppliedOnceAndCapsAt430() {
        assertEquals(1f, publicContentScale(390f), 0.0001f)
        assertEquals(360f / 390f, publicContentScale(360f), 0.0001f)
        assertEquals(430f / 390f, publicContentScale(800f), 0.0001f)
        assertEquals(publicContentScale(430f), publicContentScale(900f), 0.0001f)
    }

    @Test
    fun knowledgePackMetaCountsExamPoints() {
        assertEquals("7 考点", knowledgePackMeta(7))
        assertFalse(knowledgePackMeta(71).contains("张"))
    }

    @Test
    fun showEdgeAndCapsuleWidthDefaultToTheExistingLook() {
        val library = source("PublicLibrary.kt")
        val ios = repoFile("apps/ios/Qlutch/UI/PublicLibrary.swift").readText()
        assertEquals(3, count(library, "showEdge: Boolean = true"))
        assertTrue(library.contains("widthPx: Float = 318f"))
        assertTrue(library.contains("widthPx: Float? = if (type == ActionButtonType.Text) null else 358f"))
        assertTrue(library.contains("heightPx: Float = 52f"))
        assertTrue(library.contains("iconSize: Float = 24f"))
        assertTrue(library.contains("val height = d(heightPx)"))
        assertTrue(ios.contains("var showEdge = true"))
        assertTrue(ios.contains("showEdge: Bool = true"))
        assertTrue(ios.contains("var widthPx: CGFloat = 318"))
        assertTrue(ios.contains("widthPx: CGFloat? = nil"))
        assertTrue(ios.contains("var heightPx: CGFloat = 52"))
        assertTrue(ios.contains("heightPx: CGFloat = 52"))
        assertTrue(ios.contains("var iconSize: CGFloat = 24"))
        assertTrue(ios.contains("let height = heightPx * scale"))
        val primary = library.substring(
            library.indexOf("ActionButtonType.Primary ->"),
            library.indexOf("ActionButtonType.Secondary ->"),
        )
        assertTrue(primary.contains("dropShadow("))
        assertTrue(primary.contains("radius = d(20f)"))
        assertTrue(primary.contains("spread = 0.dp"))
        assertTrue(primary.contains("offset = DpOffset(0.dp, d(8f))"))
        assertTrue(primary.contains("alpha = 0.16f"))
        assertTrue(primary.contains("PublicTone.navy"))
        assertFalse(primary.contains(".shadow("))
        assertFalse(primary.contains("showEdge"))
        assertTrue(ios.contains("type == .Primary && enabled"))
        assertTrue(ios.contains("radius: 10 * scale"))
        assertTrue(ios.contains("y: 8 * scale"))
        assertTrue(ios.contains("PublicTone.navy.opacity(0.16)"))
        assertFalse(ios.contains("radius: 20 * scale"))
        assertTrue(ios.contains("type == .Secondary && showEdge"))
        assertEquals(1, count(library, "fun publicContentScale("))
        // Import sheets still rely on public defaults and must not hardcode showEdge.
        // Header back/more unification intentionally passes showEdge=false at page-header call sites
        // (ShellChrome back, SchoolBoard, BackButton, etc.) without changing CircleIconButton defaults.
        for (relative in listOf(
            "apps/android/app/src/main/java/cn/com/qlutch/app/home/ImportSheet.kt",
            "apps/ios/Qlutch/Home/ImportSheet.swift",
        )) {
            assertFalse(relative, repoFile(relative).readText().contains("showEdge"))
        }
        assertTrue(library.contains("HEADER_BACK_STROKE = 2.5f"))
        assertTrue(ios.contains("HEADER_BACK_STROKE: CGFloat = 2.5"))
        assertTrue(library.contains("fun HeaderBackChevron("))
        assertTrue(ios.contains("struct HeaderBackChevron"))
        val cards = source("PublicCards.kt")
        assertTrue(cards.contains("widthPx = 259.8f"))
        assertTrue(cards.contains("heightPx = 40.24f"))
        assertTrue(repoFile("apps/ios/Qlutch/UI/PublicCards.swift").readText().contains("widthPx: 259.8"))
        assertTrue(repoFile("apps/ios/Qlutch/UI/PublicCards.swift").readText().contains("heightPx: 40.24"))
    }

    @Test
    fun homeImportRowsPassOneScaleAndTurnTheEdgeOff() {
        assertEquals(358f, homeImportContentDesign(390f - 16f - 16f, publicContentScale(390f)), 0.001f)
        assertEquals(310f, homeImportCapsuleWidthPx(358f), 0.001f)
        assertEquals(114f, homeImportQuickWidthPx(358f), 0.001f)
        val wide = publicContentScale(800f)
        val row = 800f - 32f
        val content = homeImportContentDesign(row, wide)
        assertEquals(row, (40f + 8f + homeImportCapsuleWidthPx(content)) * wide, 0.05f)
        assertEquals(row, (homeImportQuickWidthPx(content) * 3f + 8f * 2f) * wide, 0.05f)
        assertEquals(0f, homeImportContentDesign(358f, 0f), 0.001f)

        val home = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeScreen.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/Home/HomeScreen.swift").readText()
        val v1 = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt").readText()
        val iosV1 = repoFile("apps/ios/Qlutch/Home/HomeV1Screen.swift").readText()
        assertTrue(home.contains("fun homeImportCapsuleWidthPx"))
        assertTrue(home.contains("fun homeImportQuickWidthPx"))
        assertFalse(home.contains("private fun WantRow"))
        assertFalse(home.contains("private fun QuickRow"))
        assertFalse(ios.contains("private func wantRow"))
        assertTrue(v1.contains("SearchCapsule("))
        assertTrue(v1.contains("ActionButtonType.Secondary"))
        assertTrue(iosV1.contains("SearchCapsule("))
        assertTrue(iosV1.contains("type: .Secondary"))
        assertFalse(v1.contains("Modifier.scale"))
        assertFalse(iosV1.contains("scaleEffect"))
    }

    @Test
    fun homeImportIconsUseManuscriptGeometryAndKeepPublicDefaults() {
        val home = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeScreen.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/Home/HomeScreen.swift").readText()
        val library = source("PublicLibrary.kt")
        val iosLibrary = repoFile("apps/ios/Qlutch/UI/PublicLibrary.swift").readText()
        assertFalse(home.contains("private fun WantRow"))
        assertFalse(home.contains("private fun QuickRow"))
        assertFalse(ios.contains("private func wantRow"))
        assertFalse(ios.contains("private func quickRow"))

        val plus = library.substring(library.indexOf("PublicIcon.Plus ->"), library.indexOf("PublicIcon.Search ->"))
        assertTrue(plus.contains("PhosphorIcon.Plus"))
        assertFalse(plus.contains("p(12f, 5f)"))
        assertTrue(library.contains("s * (1.5f / 24f)"))
        assertTrue(iosLibrary.contains("case .Plus:"))
        assertTrue(iosLibrary.contains("phosphorFill(context, .plus"))
        assertTrue(iosLibrary.contains("s * 1.5 / 24"))
        val glyph = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeImportGlyph.kt").readText()
        val iosGlyph = repoFile("apps/ios/Qlutch/Home/HomeImportGlyph.swift").readText()
        assertFalse(glyph.contains("1.5f / 24f"))
        assertFalse(iosGlyph.contains("1.5 / 24"))
        for (relative in listOf(
            "apps/android/app/src/main/java/cn/com/qlutch/app/home/ImportSheet.kt",
            "apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShellChrome.kt",
            "apps/android/app/src/main/java/cn/com/qlutch/app/ui/QlutchUi.kt",
            "apps/android/app/src/main/java/cn/com/qlutch/app/home/SchoolBoard.kt",
            "apps/ios/Qlutch/Home/ImportSheet.swift",
            "apps/ios/Qlutch/Shell/ShellChrome.swift",
            "apps/ios/Qlutch/UI/Controls.swift",
            "apps/ios/Qlutch/Home/SchoolBoard.swift",
        )) {
            val text = repoFile(relative).readText()
            assertFalse(relative, text.contains("iconSize"))
            assertFalse(relative, text.contains("heightPx"))
        }
    }

    @Test
    fun searchCapsuleKeepsEmptyCaretAtZeroAndHidesClearWithoutText() {
        assertEquals(0, searchCapsuleCursor("", 8))
        assertEquals(0, searchCapsuleCursor("", 0))
        assertEquals(2, searchCapsuleCursor("数学", 2))
        assertEquals(2, searchCapsuleCursor("数学", 9))
        assertFalse(searchCapsuleMountsClear(true, ""))
        assertFalse(searchCapsuleMountsClear(false, "数学"))
        assertTrue(searchCapsuleMountsClear(true, "数学"))

        val library = source("PublicLibrary.kt")
        val capsule = library.substring(library.indexOf("fun SearchCapsule("), library.indexOf("internal enum class SectionTrailing"))
        assertTrue(capsule.contains("TextAlign.Start"))
        assertTrue(capsule.contains("matchParentSize()"))
        assertTrue(capsule.contains("Modifier.fillMaxWidth()"))
        assertTrue(capsule.contains("searchCapsuleCursor("))
        assertTrue(capsule.contains("searchCapsuleShowsClear(showClear, submitState, text)"))
        assertTrue(capsule.contains("TextRange(searchCapsuleCursor("))
        assertFalse(capsule.contains("value = placeholder"))
        val ios = repoFile("apps/ios/Qlutch/UI/PublicLibrary.swift").readText()
        assertTrue(ios.contains("textAlignment = .left"))
        assertTrue(ios.contains("beginningOfDocument"))
        assertTrue(ios.contains("attributedPlaceholder"))
        assertTrue(ios.contains("showClear && !text.isEmpty"))
        assertTrue(ios.contains(".frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)"))
        assertFalse(ios.contains("text = placeholder"))
        assertTrue(ios.contains("height: 44 * scale"))
        assertTrue(ios.contains("PublicIcon.Search") || ios.contains("icon: .Search"))
    }

    @Test
    fun sidebarSafeExtraDoesNotPadAnInsetAlreadyOutsideTheView() {
        assertEquals(80, sidebarSafeExtra(80, 0))
        assertEquals(0, sidebarSafeExtra(80, 80))
        assertEquals(0, sidebarSafeExtra(80, 120))
        assertEquals(34, sidebarSafeExtra(34, 0))
        assertEquals(0, sidebarSafeExtra(0, 0))
    }

    @Test
    fun sidebarA01MatchesTheDrawerBridgeInSource() {
        val cards = source("PublicCards.kt")
        val library = source("PublicLibrary.kt")
        val home = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt").readText()
        val iosCards = repoFile("apps/ios/Qlutch/UI/PublicCards.swift").readText()
        val iosLibrary = repoFile("apps/ios/Qlutch/UI/PublicLibrary.swift").readText()
        val iosHome = repoFile("apps/ios/Qlutch/Home/HomeV1Screen.swift").readText()
        val main = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt").readText()
        val iosShell = repoFile("apps/ios/Qlutch/ContentView.swift").readText()
        val sidebar = cards.substring(cards.indexOf("fun PublicSidebar("))
        assertTrue(sidebar.contains("width(d(312f))"))
        assertTrue(sidebar.contains("DpOffset(d(8f), 0.dp)"))
        assertTrue(sidebar.contains("alpha = 0.16f"))
        assertTrue(sidebar.contains("radius = d(24f)"))
        assertTrue(sidebar.contains("padding(start = d(16f), end = d(12f), top = d(20f) + safeTop, bottom = d(20f) + safeBottom)"))
        assertTrue(sidebar.contains("verticalScroll(historyScroll)"))
        assertTrue(sidebar.contains("Spacer(Modifier.height(d(25f)))"))
        assertTrue(sidebar.contains("Spacer(Modifier.height(d(15f)))"))
        assertTrue(sidebar.contains("SidebarFlatRow"))
        assertFalse(sidebar.contains("PublicListRow("))
        assertFalse(sidebar.contains("CircleIconStyle.Ghost"))
        assertFalse(sidebar.contains("alpha = 0.08f"))
        assertFalse(sidebar.contains("offset = DpOffset(0.dp, d(4f))"))
        assertTrue(sidebar.contains("RoundedCornerShape(d(22f))"))
        assertTrue(sidebar.contains("d(1.5f)"))
        assertTrue(sidebar.contains("weight(1f, fill = false)"))
        assertTrue(sidebar.contains("PublicIcon.Search"))
        assertFalse(cards.contains("林小夏"))
        assertFalse(iosCards.contains("林小夏"))
        assertTrue(library.contains("HistChat(\"hist-chat.png\")"))
        assertTrue(iosLibrary.contains("case histChat = \"hist-chat\""))
        val drawer = home.substring(home.indexOf("if (drawer)"), home.indexOf("val openRecording"))
        assertTrue(drawer.contains("邀请好友来Qlutch"))
        assertTrue(drawer.contains("每邀请一位好友得 1,000 金币"))
        assertTrue(drawer.contains("最近对话"))
        assertTrue(drawer.contains("localSessions"))
        assertTrue(drawer.contains("onOpenChatSession"))
        assertTrue(drawer.contains("PublicIcon.Share"))
        assertTrue(drawer.contains("PublicIcon.Settings"))
        assertTrue(drawer.contains("onOpenSettings()"))
        assertTrue(drawer.contains("PublicRaster.HistChat"))
                assertFalse(drawer.contains("金字塔几何入门"))
        assertFalse(drawer.contains("PublicIcon.People"))
        assertFalse(drawer.contains("PublicIcon.Note"))
        assertFalse(drawer.contains("PublicIcon.Message"))
        assertFalse(drawer.contains("历史"))
        val iosDrawer = iosHome.substring(iosHome.indexOf("private var sidebar"), iosHome.indexOf("private func setDrawer"))
        assertTrue(iosDrawer.contains("邀请好友来Qlutch"))
        assertTrue(iosDrawer.contains("最近对话"))
        assertTrue(iosDrawer.contains("LocalChatSessions"))
        assertTrue(iosDrawer.contains("onOpenChatSession"))
        assertTrue(iosDrawer.contains("icon: .Share"))
        assertTrue(iosDrawer.contains("icon: .Settings"))
        assertTrue(iosDrawer.contains("onOpenSettings()"))
        assertTrue(iosDrawer.contains(".histChat"))
                assertFalse(iosDrawer.contains("金字塔几何入门"))
        assertFalse(iosDrawer.contains("icon: .People"))
        assertFalse(iosDrawer.contains("icon: .Note"))
        assertFalse(iosDrawer.contains("icon: .Message"))
        val iosSidebar = iosCards.substring(iosCards.indexOf("struct PublicSidebar"), iosCards.indexOf("@MainActor private func keyWindowSafeInsets"))
        assertTrue(iosSidebar.contains("312 * scale"))
        assertTrue(iosSidebar.contains("ScrollView(showsIndicators: false)"))
        assertTrue(iosSidebar.contains("flatRow"))
        assertFalse(iosSidebar.contains("PublicListRow"))
        assertFalse(iosSidebar.contains("CircleIconButton"))
        assertTrue(iosCards.contains("keyWindowSafeInsets()"))
        assertTrue(iosCards.contains("20 * scale + insets.top"))
        assertTrue(iosCards.contains("20 * scale + insets.bottom"))
        assertTrue(main.contains("onOpenSettings"))
        assertTrue(main.contains("openMeSettingsToken"))
        assertTrue(iosShell.contains("onOpenSettings"))
        assertTrue(iosShell.contains("openMeSettingsToken"))
        assertFalse(home.contains("Modifier.scale"))
        assertFalse(iosHome.contains("scaleEffect"))
    }
    @Test
    fun circleIconButtonUsesTheBridgeEdgeBadgeAndIcons() {
        val library = source("PublicLibrary.kt")
        val button = library.substring(library.indexOf("fun CircleIconButton("), library.indexOf("fun searchCapsuleMountsClear"))
        assertTrue(button.contains("CircleIconEdge"))
        assertTrue(button.contains("CircleIconBadge"))
        assertTrue(button.contains("1.5f / diameter"))
        assertTrue(button.contains("diameter: Float = 40f"))
        // 圆形线性图标统一尺寸：外圆 Ø40 + 20 盒官方 Phosphor（可见笔画高约 12.5–16.4dp，约占圆钮 1/3～2/5；24 盒偏大）。
        assertTrue(button.contains("iconSize: Float = 20f"))
        assertFalse(button.contains("iconSize: Float = 24f"))
        assertTrue(button.contains("modifier.size(d(diameter))"))
        assertTrue(button.contains("d(28f)"))
        assertTrue(button.contains("d(2f)"))
        assertTrue(button.contains("d(8f)"))
        assertFalse(button.contains(".shadow("))
        assertFalse(button.contains("PublicTone.line"))
        assertFalse(button.contains("PublicTone.badge"))
        assertTrue(library.contains("val line = Color(0xFFE4E8F5)"))
        assertTrue(library.contains("val badge = Color(0xFFDE2910)"))
        assertTrue(library.contains("val CircleIconEdge = Color(0xFFE6E7E9)"))
        assertTrue(library.contains("val CircleIconBadge = Color(0xFFFF3B30)"))
        assertTrue(library.contains("PublicIcon.Bell -> drawCircleIcon(CircleIconKind.Bell"))
        assertTrue(library.contains("PublicIcon.Share -> drawCircleIcon(CircleIconKind.Share"))
        assertTrue(library.contains("PublicIcon.Camera -> drawCircleIcon(CircleIconKind.Camera"))
        val ios = repoFile("apps/ios/Qlutch/UI/PublicLibrary.swift").readText()
        val iosButton = ios.substring(ios.indexOf("struct CircleIconButton"), ios.indexOf("struct SearchCapsule"))
        assertTrue(iosButton.contains("var iconSize: CGFloat = 20"))
        assertTrue(iosButton.contains("Circle().strokeBorder(QlutchDarkTheme.border(CircleIconEdge), lineWidth: 1.5 * scale)"))
        assertTrue(iosButton.contains("CircleIconBadge"))
        assertTrue(iosButton.contains(".offset(x: 28 * scale, y: 2 * scale)"))
        assertFalse(iosButton.contains(".shadow("))
        // 圆形线性图标全部改走官方 Phosphor regular（不再有逐片非等比缩放的 Bridge 碎片）。
        assertEquals(11, CircleIconKind.entries.size)
        assertEquals(PhosphorIcon.CaretLeft, circleIconPhosphor(CircleIconKind.Back))
        assertEquals(PhosphorIcon.X, circleIconPhosphor(CircleIconKind.Close))
        assertEquals(PhosphorIcon.MagnifyingGlass, circleIconPhosphor(CircleIconKind.Search))
        assertEquals(PhosphorIcon.Bell, circleIconPhosphor(CircleIconKind.Bell))
        assertEquals(PhosphorIcon.Gear, circleIconPhosphor(CircleIconKind.Settings))
        assertEquals(PhosphorIcon.PencilSimple, circleIconPhosphor(CircleIconKind.Edit))
        assertEquals(PhosphorIcon.UploadSimple, circleIconPhosphor(CircleIconKind.Share))
        assertEquals(PhosphorIcon.DotsThreeVertical, circleIconPhosphor(CircleIconKind.More))
        assertEquals(PhosphorIcon.List, circleIconPhosphor(CircleIconKind.Menu))
        assertEquals(PhosphorIcon.Plus, circleIconPhosphor(CircleIconKind.Plus))
        assertEquals(PhosphorIcon.Camera, circleIconPhosphor(CircleIconKind.Camera))
        for (kind in CircleIconKind.entries) {
            val spec = PhosphorRegular.spec(circleIconPhosphor(kind))
            assertTrue(kind.name, spec.startsWith("M "))
        }
        assertEquals("d43e3fefb38fc5c5a7b476eb013d2813", PhosphorRegular.BELL_D_MD5)
        assertEquals("d78001ff790c36aedb2a27c7981d3c95", PhosphorRegular.UPLOADSIMPLE_D_MD5)
        assertEquals("088bd1ffd809f7b3f25ac0c86b5e8787", PhosphorRegular.PENCILSIMPLE_D_MD5)
        assertEquals("47c2b822a34c6651abaae70708a983b6", PhosphorRegular.CARETLEFT_D_MD5)
        val circleSource = source("CircleIconMark.kt")
        assertFalse(circleSource.contains("CircleIconPiece"))
        assertFalse(circleSource.contains("circleIconPieces"))
        assertTrue(circleSource.contains("drawPhosphor(circleIconPhosphor(kind), tint)"))
        val iosPhosphor = repoFile("apps/ios/Qlutch/UI/PhosphorRegular.swift").readText()
        assertTrue(iosPhosphor.contains("case .bell: return"))
        assertTrue(iosPhosphor.contains("case .uploadSimple: return"))
        assertTrue(iosPhosphor.contains("case .pencilSimple: return"))
        assertTrue(iosPhosphor.contains("case .caretLeft: return"))
        assertTrue(iosPhosphor.contains("static let bellDMd5 = \"d43e3fefb38fc5c5a7b476eb013d2813\""))
        assertTrue(iosPhosphor.contains("static let uploadSimpleDMd5 = \"d78001ff790c36aedb2a27c7981d3c95\""))
        assertTrue(iosPhosphor.contains("static let pencilSimpleDMd5 = \"088bd1ffd809f7b3f25ac0c86b5e8787\""))
        assertTrue(iosPhosphor.contains("static let caretLeftDMd5 = \"47c2b822a34c6651abaae70708a983b6\""))
        val iosCircle = repoFile("apps/ios/Qlutch/UI/CircleIconMark.swift").readText()
        assertTrue(iosCircle.contains("func circleIconPhosphor(_ kind: CircleIconKind) -> PhosphorIcon"))
        assertTrue(iosCircle.contains("phosphorFill(context, circleIconPhosphor(kind), tint, size)"))
        assertFalse(iosCircle.contains("CircleIconPiece"))
        assertEquals(CircleIconKind.Back, circleIconKindForMark("‹"))
        assertEquals(CircleIconKind.Close, circleIconKindForMark("×"))
        assertEquals(CircleIconKind.Search, circleIconKindForMark("⌕"))
        assertEquals(CircleIconKind.Bell, circleIconKindForMark("铃"))
        assertEquals(CircleIconKind.Settings, circleIconKindForMark("⚙"))
        assertEquals(CircleIconKind.Edit, circleIconKindForMark("✎"))
        assertEquals(CircleIconKind.Share, circleIconKindForMark("↗"))
        assertEquals(CircleIconKind.Plus, circleIconKindForMark("+"))
        assertEquals(CircleIconKind.More, circleIconKindForMark("⋮"))
        assertEquals(null, circleIconKindForMark("▤"))
        assertEquals(null, circleIconKindForMark("🎁"))
        assertEquals(null, circleIconKindForMark("♡"))
    }

    @Test
    fun publicSourcesDoNotRescaleOrHardcodeManuscriptNames() {
        val library = source("PublicLibrary.kt")
        val cards = source("PublicCards.kt")
        val joined = library + cards
        assertFalse(joined.contains("tabDesignDp"))
        assertFalse(joined.contains("Modifier.scale"))
        assertFalse(joined.contains("scaleEffect"))
        assertFalse(joined.contains("林小夏"))
        assertFalse(joined.contains("星河大学"))
        assertFalse(joined.contains("开始学习"))
        assertTrue(cards.contains("ctaLabel: String = \"开打\""))
        assertTrue(library.contains("enum class ResourceChipKind"))
        assertTrue(library.contains("Friends"))
        assertTrue(library.contains("StreakZero"))
        assertTrue(cards.contains("FacetedProgressRing("))
        assertTrue(cards.contains("private const val PACK_RING_DESIGN = 26f"))
        assertFalse(cards.contains("KnowledgePackProgressReference"))
        assertFalse(cards.contains("drawArc"))
        assertFalse(cards.contains("wah4ok"))
        assertFalse(cards.contains("1fp7nhk"))
        assertFalse(cards.contains("1qb1rwo"))
        assertFalse(cards.contains("odkrbj"))
    }

    @Test
    fun namedCapsulesUseTheSharedActionButton() {
        val welcome = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/welcome/WelcomeScreen.kt").readText()
        assertTrue(welcome.contains("ActionButtonType.Primary"))
        assertTrue(welcome.contains("ActionButtonType.Secondary"))
        assertTrue(welcome.contains("publicContentScale("))
        assertFalse(welcome.contains("QlutchButton"))
        assertFalse(welcome.contains("WelcomeLayout.BUTTON_HEIGHT_DP"))
        assertFalse(welcome.contains("WelcomeLayout.BUTTON_RADIUS_DP"))
        assertFalse(welcome.contains("0xFFE1E8F0"))

        val ui = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/QlutchUi.kt").readText()
        val textAction = ui.substring(ui.indexOf("fun TextAction"), ui.indexOf("fun BackButton"))
        assertTrue(textAction.contains("ActionButtonType.Text"))
        assertFalse(textAction.contains("SecondaryButton"))

        val pack = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt").readText()
        val share = pack.substring(pack.indexOf("fun SharePackButton"), pack.indexOf("fun KnowledgeSheet"))
        assertTrue(share.contains("ActionButtonType.Secondary"))
        assertTrue(share.contains("Glyph.Share"))
        assertTrue(share.contains("PublicTone.ink"))
        assertTrue(share.contains("padding(vertical = d(8f, scale))"))
        assertFalse(share.contains("noto_sans_sc_semibold"))
        assertFalse(share.contains(".border("))

        val record = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/RecordScreen.kt").readText()
        val later = record.substring(record.indexOf("COPY_SHEET_TITLE"), record.indexOf("if (state.menu)"))
        assertTrue(later.contains("height(50.dp)"))
        assertTrue(later.contains("background(brand)"))
        assertTrue(later.contains("ActionButtonType.Text"))
        assertTrue(later.contains("RecordPageLogic.COPY_LATER"))
        val laterOnly = later.substring(later.indexOf("ActionButtonType.Text"))
        assertFalse(laterOnly.contains("notoSemiBold"))
        assertFalse(laterOnly.contains("brand"))

        val school = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/SchoolBoard.kt").readText()
        assertTrue(school.contains("ActionButtonType.Primary"))
        assertTrue(school.contains("ActionButtonType.Secondary"))
        assertTrue(school.contains("SchoolBoard.coin"))

        val iosWelcome = repoFile("apps/ios/Qlutch/Welcome/WelcomeView.swift").readText()
        val controls = repoFile("apps/ios/Qlutch/UI/Controls.swift").readText()
        assertTrue(iosWelcome.contains("PrimaryButton(label: \"开始\""))
        assertTrue(iosWelcome.contains("SecondaryButton(label: \"已有账号\""))
        assertTrue(controls.contains("ActionButton(type: .Primary"))
        assertTrue(controls.contains("ActionButton(type: .Secondary"))

        val iosPack = repoFile("apps/ios/Qlutch/Home/PackPage.swift").readText()
        val iosShare = iosPack.substring(iosPack.indexOf("func shareButton"), iosPack.indexOf("func knowledgeSheet"))
        assertTrue(iosShare.contains("ActionButton(type: .Secondary"))
        assertTrue(iosShare.contains("glyph(.share, QlutchDarkTheme.ink(PublicTone.ink))"))
        assertTrue(iosShare.contains(".padding(.vertical, px(8, scale))"))
        assertFalse(iosShare.contains("NotoSansSC-SemiBold"))
        assertFalse(iosShare.contains(".stroke("))

        val iosSchool = repoFile("apps/ios/Qlutch/Home/SchoolBoard.swift").readText()
        assertTrue(iosSchool.contains("ActionButton(type: .Primary, label: SchoolBoard.invite"))
        assertTrue(iosSchool.contains("ActionButton(type: .Secondary, label: SchoolBoard.coinUnlock"))
        assertTrue(iosSchool.contains("HomeAsset(name: SchoolBoard.coin)"))
        assertFalse(iosSchool.contains("buttonLine"))
        assertFalse(iosSchool.contains("226 / 255, green: 229 / 255, blue: 235"))

        val iosRecord = repoFile("apps/ios/Qlutch/Home/RecordPage.swift").readText()
        val iosLater = iosRecord.substring(iosRecord.indexOf("copyContinue"), iosRecord.indexOf("private var menu"))
        assertTrue(iosLater.contains("action(RecordPageLogic.copyContinue"))
        assertTrue(iosLater.contains("ActionButton(type: .Text, label: RecordPageLogic.copyLater"))
        assertTrue(iosRecord.contains("frame(height: 50)"))
        assertTrue(iosRecord.contains("RecordTone.brand"))
    }

    private fun count(text: String, needle: String): Int {
        var found = 0
        var from = 0
        while (true) {
            val at = text.indexOf(needle, from)
            if (at < 0) return found
            found += 1
            from = at + needle.length
        }
    }

    private fun repoFile(relative: String): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        var remaining = 8
        while (remaining > 0) {
            remaining -= 1
            val candidate = File(dir, relative)
            if (candidate.exists()) return candidate
            dir = dir.parentFile ?: return candidate
        }
        error("Missing $relative")
    }

    private fun source(name: String): String {
        val relative = "apps/android/app/src/main/java/cn/com/qlutch/app/ui/$name"
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        var remaining = 8
        while (remaining > 0) {
            remaining -= 1
            val candidate = File(dir, relative)
            if (candidate.exists()) return candidate.readText()
            val module = File(dir, "src/main/java/cn/com/qlutch/app/ui/$name")
            if (module.exists()) return module.readText()
            dir = dir.parentFile ?: break
        }
        error("Missing $name")
    }

    @Test
    fun searchCapsuleSubmitAppearsOnlyWhenCallerOpensItAndTextIsPresent() {
        assertFalse(searchCapsuleMountsSubmit(false, ""))
        assertFalse(searchCapsuleMountsSubmit(false, "数学"))
        assertFalse(searchCapsuleMountsSubmit(true, ""))
        assertTrue(searchCapsuleMountsSubmit(true, "数学"))
        assertTrue(searchCapsuleShowsClear(true, false, "数学"))
        assertFalse(searchCapsuleShowsClear(true, true, "数学"))
        assertFalse(searchCapsuleShowsClear(true, true, ""))
        assertFalse(searchCapsuleShowsClear(true, false, ""))
        assertEquals(28f, searchCapsuleSubmitSide(SearchCapsuleHeight.Size44), 0.001f)
        assertEquals(32f, searchCapsuleSubmitSide(SearchCapsuleHeight.Size52), 0.001f)
        assertEquals(8f, searchCapsuleSubmitInset(SearchCapsuleHeight.Size44), 0.001f)
        assertEquals(10f, searchCapsuleSubmitInset(SearchCapsuleHeight.Size52), 0.001f)

        val library = source("PublicLibrary.kt")
        val capsule = library.substring(library.indexOf("fun SearchCapsule("), library.indexOf("internal enum class SectionTrailing"))
        assertTrue(capsule.contains("submitState: Boolean = false"))
        assertTrue(capsule.contains("searchCapsuleShowsClear(showClear, submitState, text)"))
        assertTrue(capsule.contains("PhosphorIcon.ArrowUp"))
        assertTrue(capsule.contains("PublicIcon.Search"))
        val ios = repoFile("apps/ios/Qlutch/UI/PublicLibrary.swift").readText()
        assertTrue(ios.contains("var submitState = false"))
        assertTrue(ios.contains("searchCapsuleShowsClear(showClear, submitState, text)"))
        assertTrue(ios.contains("phosphorFill(context, .arrowUp, .white, size)"))
        assertTrue(ios.contains("icon: .Search"))
    }

    @Test
    fun chatKeyboardInsetUsesTheHigherOfImeAndVisibleFrameWithoutDoubleCountingShrink() {
        assertFalse(chatKeyboardVisible(0, 48, 48))
        assertTrue(chatKeyboardVisible(800, 48, 860))
        // Candidate bar is above the key area: visible frame covers more than the IME inset.
        assertEquals(860, chatKeyboardBottomPx(2000, 2000, 800, 48, 860))
        // IME already includes the candidate bar, and the visible frame matches it.
        assertEquals(860, chatKeyboardBottomPx(2000, 2000, 860, 48, 860))
        // Window already resized by the covered amount.
        assertEquals(0, chatKeyboardBottomPx(1140, 2000, 800, 48, 860))
        // Keyboard hidden returns to the resting bottom.
        assertEquals(0, chatKeyboardBottomPx(2000, 2000, 0, 48, 48))
    }

    @Test
    fun regenerateConfirmUsesPublicDialogAndKeepsConfirmedLabels() {
        val android = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/chat/AiChatActivity.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/Chat/AiChatView.swift").readText()
        val dialog = source("PublicConfirmDialog.kt")
        val iosDialog = repoFile("apps/ios/Qlutch/UI/PublicConfirmDialog.swift").readText()
        assertTrue(android.contains("PublicConfirmDialog("))
        assertTrue(ios.contains("PublicConfirmDialog("))
        assertTrue(android.contains("确认将覆盖老版，不可恢复"))
        assertTrue(ios.contains("确认将覆盖老版，不可恢复"))
        assertTrue(android.contains("topLabel = \"生成新版\""))
        assertTrue(android.contains("bottomLabel = \"确认覆盖\""))
        assertTrue(ios.contains("topLabel: \"生成新版\""))
        assertTrue(ios.contains("bottomLabel: \"确认覆盖\""))
        assertFalse(android.contains("label = \"发送\""))
        assertTrue(android.contains("placeholder = \"我想学...\""))
        assertTrue(ios.contains("placeholder: \"我想学...\""))
        assertTrue(dialog.contains("onDismissRequest = onDismiss"))
        assertTrue(iosDialog.contains("onTapGesture(perform: onDismiss)"))
        val course = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/chat/course/CourseUi.kt").readText()
        assertFalse(course.contains("PublicConfirmDialog"))
    }


}
