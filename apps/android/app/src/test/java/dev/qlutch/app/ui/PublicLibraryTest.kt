package dev.qlutch.app.ui

import dev.qlutch.app.home.homeImportCapsuleWidthPx
import dev.qlutch.app.home.homeImportContentDesign
import dev.qlutch.app.home.homeImportQuickWidthPx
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
        assertTrue(library.contains("iconSize: Float = 18f"))
        assertTrue(library.contains("val height = d(heightPx)"))
        assertTrue(ios.contains("var showEdge = true"))
        assertTrue(ios.contains("showEdge: Bool = true"))
        assertTrue(ios.contains("var widthPx: CGFloat = 318"))
        assertTrue(ios.contains("widthPx: CGFloat? = nil"))
        assertTrue(ios.contains("var heightPx: CGFloat = 52"))
        assertTrue(ios.contains("heightPx: CGFloat = 52"))
        assertTrue(ios.contains("var iconSize: CGFloat = 24"))
        assertTrue(ios.contains("var iconSize: CGFloat = 18"))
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
        for (relative in listOf(
            "apps/android/app/src/main/java/dev/qlutch/app/home/ImportSheet.kt",
            "apps/android/app/src/main/java/dev/qlutch/app/shell/ShellChrome.kt",
            "apps/android/app/src/main/java/dev/qlutch/app/ui/QlutchUi.kt",
            "apps/android/app/src/main/java/dev/qlutch/app/ui/PublicCards.kt",
            "apps/android/app/src/main/java/dev/qlutch/app/home/SchoolBoard.kt",
            "apps/ios/Qlutch/Home/ImportSheet.swift",
            "apps/ios/Qlutch/Shell/ShellChrome.swift",
            "apps/ios/Qlutch/UI/Controls.swift",
            "apps/ios/Qlutch/UI/PublicCards.swift",
            "apps/ios/Qlutch/Home/SchoolBoard.swift",
        )) {
            assertFalse(relative, repoFile(relative).readText().contains("showEdge"))
        }
        val cards = source("PublicCards.kt")
        assertTrue(cards.contains("widthPx = 326f"))
        assertTrue(repoFile("apps/ios/Qlutch/UI/PublicCards.swift").readText().contains("widthPx: 326"))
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

        val home = repoFile("apps/android/app/src/main/java/dev/qlutch/app/home/HomeScreen.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/Home/HomeScreen.swift").readText()
        assertEquals(1, count(home, "publicContentScale("))
        assertEquals(1, count(ios, "let importScale = PublicScale.of(tabContentWidth)"))
        assertEquals(2, count(home, "showEdge = false"))
        assertEquals(2, count(ios, "showEdge: false"))
        assertTrue(home.contains("homeImportCapsuleWidthPx(contentDesign)"))
        assertTrue(home.contains("homeImportQuickWidthPx("))
        assertTrue(home.contains("ActionButtonType.Secondary"))
        assertTrue(ios.contains("type: .Secondary"))
        assertTrue(ios.contains("homeImportCapsuleWidthPx(contentDesign)"))
        assertTrue(ios.contains("widthPx: homeImportCapsuleWidthPx(contentDesign)"))
        assertTrue(home.contains("ImportEntry.Plus"))
        assertTrue(home.contains("ImportEntry.File"))
        assertTrue(home.contains("ImportEntry.Photo"))
        assertTrue(home.contains("ImportEntry.More"))
        assertTrue(home.contains("我想学入口已留，搜索结果页不在本包"))
        assertTrue(ios.contains("importEntry = .plus"))
        assertTrue(ios.contains("ImportEntry.file"))
        assertTrue(ios.contains("ImportEntry.photo"))
        assertTrue(ios.contains("ImportEntry.more"))
        assertTrue(ios.contains("importEntry = item.1"))
        assertTrue(ios.contains("我想学入口已留，搜索结果页不在本包"))
        assertFalse(home.contains("Modifier.scale"))
        assertFalse(home.contains("scaleEffect"))
        assertFalse(ios.contains("scaleEffect"))
    }

    @Test
    fun homeImportIconsUseManuscriptGeometryAndKeepPublicDefaults() {
        val home = repoFile("apps/android/app/src/main/java/dev/qlutch/app/home/HomeScreen.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/Home/HomeScreen.swift").readText()
        val library = source("PublicLibrary.kt")
        val iosLibrary = repoFile("apps/ios/Qlutch/UI/PublicLibrary.swift").readText()
        val want = home.substring(home.indexOf("private fun WantRow"), home.indexOf("private fun QuickRow"))
        val quick = home.substring(home.indexOf("private fun QuickRow"), home.indexOf("internal const val HOME_IMPORT_CIRCLE_PX"))
        val iosWant = ios.substring(ios.indexOf("private func wantRow"), ios.indexOf("private func quickRow"))
        val iosQuick = ios.substring(ios.indexOf("private func quickRow"), ios.indexOf("private func section"))

        val circle = want.substring(want.indexOf("CircleIconButton("), want.indexOf("SearchCapsule("))
        assertFalse(circle.contains("iconSize"))
        assertFalse(circle.contains("showEdge"))
        assertTrue(want.contains("CircleIconMark(CircleIconKind.Plus"))
        assertTrue(want.contains("ImportEntry.Plus"))
        assertTrue(want.contains("showClear = query.isNotEmpty()"))
        assertTrue(want.contains("placeholder = \"我想学…\""))
        assertFalse(want.contains("PublicIcon.Plus"))
        assertFalse(want.contains("mutableStateOf(\"我想学"))
        assertTrue(quick.contains("iconSize = 18f"))
        assertTrue(quick.contains("heightPx = 42f"))
        assertTrue(quick.contains("HomeQuickIcon.File"))
        assertTrue(quick.contains("HomeQuickIcon.Photo"))
        assertTrue(quick.contains("HomeQuickIcon.More"))
        assertTrue(quick.contains("ImportEntry.File"))
        assertTrue(quick.contains("ImportEntry.Photo"))
        assertTrue(quick.contains("ImportEntry.More"))
        assertFalse(quick.contains("PublicIcon.More"))
        assertFalse(quick.contains("PublicIcon.Plus"))

        val iosCircle = iosWant.substring(iosWant.indexOf("CircleIconButton("), iosWant.indexOf("SearchCapsule("))
        assertFalse(iosCircle.contains("iconSize"))
        assertFalse(iosCircle.contains("showEdge"))
        assertTrue(iosWant.contains("CircleIconMark(kind: .Plus)"))
        assertTrue(iosWant.contains("importEntry = .plus"))
        assertTrue(iosWant.contains("showClear: !learnQuery.isEmpty"))
        assertTrue(iosWant.contains("placeholder: \"我想学…\""))
        assertTrue(iosWant.contains(".frame(height: 44 * scale)"))
        assertFalse(iosWant.contains("PublicIconMark(icon: .Plus)"))
        assertFalse(iosWant.contains("learnQuery = \"我想学"))
        assertTrue(iosQuick.contains("iconSize: 18"))
        assertTrue(iosQuick.contains("heightPx: 42"))
        assertTrue(iosQuick.contains("HomeQuickIcon.File"))
        assertTrue(iosQuick.contains("HomeQuickIcon.Photo"))
        assertTrue(iosQuick.contains("HomeQuickIcon.More"))
        assertTrue(iosQuick.contains(".frame(height: 42 * scale)"))
        assertFalse(iosQuick.contains("PublicIconMark(icon: .More)"))

        val plus = library.substring(library.indexOf("PublicIcon.Plus ->"), library.indexOf("PublicIcon.Search ->"))
        assertTrue(plus.contains("PhosphorIcon.Plus"))
        assertFalse(plus.contains("p(12f, 5f)"))
        assertTrue(library.contains("s * (1.5f / 24f)"))
        assertTrue(iosLibrary.contains("case .Plus:"))
        assertTrue(iosLibrary.contains("phosphorFill(context, .plus"))
        assertTrue(iosLibrary.contains("s * 1.5 / 24"))
        val glyph = repoFile("apps/android/app/src/main/java/dev/qlutch/app/home/HomeImportGlyph.kt").readText()
        val iosGlyph = repoFile("apps/ios/Qlutch/Home/HomeImportGlyph.swift").readText()
        assertFalse(glyph.contains("1.5f / 24f"))
        assertFalse(iosGlyph.contains("1.5 / 24"))
        for (relative in listOf(
            "apps/android/app/src/main/java/dev/qlutch/app/home/ImportSheet.kt",
            "apps/android/app/src/main/java/dev/qlutch/app/shell/ShellChrome.kt",
            "apps/android/app/src/main/java/dev/qlutch/app/ui/QlutchUi.kt",
            "apps/android/app/src/main/java/dev/qlutch/app/ui/PublicCards.kt",
            "apps/android/app/src/main/java/dev/qlutch/app/home/SchoolBoard.kt",
            "apps/ios/Qlutch/Home/ImportSheet.swift",
            "apps/ios/Qlutch/Shell/ShellChrome.swift",
            "apps/ios/Qlutch/UI/Controls.swift",
            "apps/ios/Qlutch/UI/PublicCards.swift",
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
        assertTrue(capsule.contains("searchCapsuleMountsClear(showClear, text)"))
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
        val home = repoFile("apps/android/app/src/main/java/dev/qlutch/app/home/HomeScreen.kt").readText()
        val iosCards = repoFile("apps/ios/Qlutch/UI/PublicCards.swift").readText()
        val iosLibrary = repoFile("apps/ios/Qlutch/UI/PublicLibrary.swift").readText()
        val iosHome = repoFile("apps/ios/Qlutch/Home/HomeScreen.swift").readText()
        val sidebar = cards.substring(cards.indexOf("fun PublicSidebar("))
        assertTrue(sidebar.contains("width(d(300f))"))
        assertTrue(sidebar.contains("DpOffset(d(8f), 0.dp)"))
        assertTrue(sidebar.contains("alpha = 0.16f"))
        assertTrue(sidebar.contains("radius = d(24f)"))
        assertTrue(sidebar.contains("padding(start = d(16f), end = d(12f), top = d(20f) + safeTop, bottom = d(20f) + safeBottom)"))
        assertTrue(sidebar.contains("Arrangement.spacedBy(d(8f))"))
        assertTrue(sidebar.contains("Modifier.padding(top = d(8f))"))
        assertFalse(sidebar.contains("Arrangement.SpaceBetween"))
        assertTrue(sidebar.contains("CircleIconStyle.Ghost"))
        assertTrue(sidebar.contains("RoundedCornerShape(d(22f))"))
        assertTrue(sidebar.contains("alpha = 0.08f"))
        assertTrue(sidebar.contains("offset = DpOffset(0.dp, d(4f))"))
        assertTrue(sidebar.contains("d(1.5f)"))
        assertTrue(sidebar.contains("weight(1f, fill = false)"))
        assertFalse(cards.contains("林小夏"))
        assertFalse(iosCards.contains("林小夏"))
        val row = cards.substring(cards.indexOf("fun PublicListRow("), cards.indexOf("fun PageTopBar("))
        assertTrue(row.contains("vertical = d(14f)"))
        assertTrue(row.contains("horizontal = d(16f)"))
        assertTrue(row.contains("PublicTone.ink.copy(alpha = 0.5f)"))
        assertTrue(row.contains("Stroke(width = stroke)"))
        assertFalse(row.contains("requiredHeight"))
        assertTrue(library.contains("PublicIcon.Settings -> drawPhosphor(PhosphorIcon.Gear"))
        assertTrue(library.contains("PublicIcon.Message -> drawPhosphor(PhosphorIcon.ChatCircle"))
        assertTrue(library.contains("PublicIcon.Note -> drawPhosphor(PhosphorIcon.Note"))
        assertTrue(iosLibrary.contains("case .Settings:"))
        assertTrue(iosLibrary.contains("case .Message:"))
        assertTrue(iosLibrary.contains("case .Note:"))
        assertTrue(home.contains("PublicIcon.Settings"))
        assertTrue(home.contains("PublicIcon.Note"))
        assertTrue(home.contains("PublicIcon.Message"))
        assertTrue(home.contains("PublicIcon.People"))
        assertFalse(home.substring(home.indexOf("private fun Sidebar(")).contains("PublicIcon.Menu"))
        assertFalse(home.substring(home.indexOf("private fun Sidebar(")).contains("PublicIcon.More"))
        assertFalse(home.substring(home.indexOf("private fun Sidebar(")).contains("PublicIcon.Edit"))
        assertTrue(iosHome.contains("icon: .Settings"))
        assertTrue(iosHome.contains("icon: .Note"))
        assertTrue(iosHome.contains("icon: .Message"))
        assertTrue(iosHome.contains("icon: .People"))
        assertFalse(iosHome.substring(iosHome.indexOf("private struct Sidebar")).contains("icon: .Menu"))
        assertFalse(iosHome.substring(iosHome.indexOf("private struct Sidebar")).contains("icon: .More"))
        assertFalse(iosHome.substring(iosHome.indexOf("private struct Sidebar")).contains("icon: .Edit"))
        assertTrue(iosCards.contains("spacing: 8 * scale"))
        assertTrue(iosCards.contains("strokeBorder"))
        assertTrue(iosCards.contains("keyWindowSafeInsets()"))
        assertTrue(iosCards.contains("20 * scale + insets.top"))
        assertTrue(iosCards.contains("20 * scale + insets.bottom"))
        assertFalse(iosCards.contains("Spacer()\n                    CircleIconButton"))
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
        assertTrue(iosButton.contains("Circle().strokeBorder(CircleIconEdge, lineWidth: 1.5 * scale)"))
        assertTrue(iosButton.contains("CircleIconBadge"))
        assertTrue(iosButton.contains(".offset(x: 28 * scale, y: 2 * scale)"))
        assertFalse(iosButton.contains(".shadow("))
        for (kind in CircleIconKind.entries) {
            val pieces = circleIconPieces(kind)
            assertTrue(kind.name, pieces.isNotEmpty())
            for (piece in pieces) {
                assertTrue(piece.d.startsWith("M"))
                assertTrue(piece.viewWidth > 0f && piece.viewHeight > 0f)
                assertTrue(piece.width > 0f && piece.height > 0f)
            }
        }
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
        val welcome = repoFile("apps/android/app/src/main/java/dev/qlutch/app/welcome/WelcomeScreen.kt").readText()
        assertTrue(welcome.contains("ActionButtonType.Primary"))
        assertTrue(welcome.contains("ActionButtonType.Secondary"))
        assertTrue(welcome.contains("publicContentScale("))
        assertFalse(welcome.contains("QlutchButton"))
        assertFalse(welcome.contains("WelcomeLayout.BUTTON_HEIGHT_DP"))
        assertFalse(welcome.contains("WelcomeLayout.BUTTON_RADIUS_DP"))
        assertFalse(welcome.contains("0xFFE1E8F0"))

        val ui = repoFile("apps/android/app/src/main/java/dev/qlutch/app/ui/QlutchUi.kt").readText()
        val textAction = ui.substring(ui.indexOf("fun TextAction"), ui.indexOf("fun BackButton"))
        assertTrue(textAction.contains("ActionButtonType.Text"))
        assertFalse(textAction.contains("SecondaryButton"))

        val pack = repoFile("apps/android/app/src/main/java/dev/qlutch/app/home/PackPage.kt").readText()
        val share = pack.substring(pack.indexOf("fun SharePackButton"), pack.indexOf("fun KnowledgeSheet"))
        assertTrue(share.contains("ActionButtonType.Secondary"))
        assertTrue(share.contains("Glyph.Share"))
        assertTrue(share.contains("PublicTone.ink"))
        assertTrue(share.contains("padding(vertical = d(8f, scale))"))
        assertFalse(share.contains("noto_sans_sc_semibold"))
        assertFalse(share.contains(".border("))

        val record = repoFile("apps/android/app/src/main/java/dev/qlutch/app/home/RecordScreen.kt").readText()
        val later = record.substring(record.indexOf("COPY_SHEET_TITLE"), record.indexOf("if (state.menu)"))
        assertTrue(later.contains("height(50.dp)"))
        assertTrue(later.contains("background(brand)"))
        assertTrue(later.contains("ActionButtonType.Text"))
        assertTrue(later.contains("RecordPageLogic.COPY_LATER"))
        val laterOnly = later.substring(later.indexOf("ActionButtonType.Text"))
        assertFalse(laterOnly.contains("notoSemiBold"))
        assertFalse(laterOnly.contains("brand"))

        val school = repoFile("apps/android/app/src/main/java/dev/qlutch/app/home/SchoolBoard.kt").readText()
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
        assertTrue(iosShare.contains("glyph(.share, PublicTone.ink)"))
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
        val relative = "apps/android/app/src/main/java/dev/qlutch/app/ui/$name"
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        var remaining = 8
        while (remaining > 0) {
            remaining -= 1
            val candidate = File(dir, relative)
            if (candidate.exists()) return candidate.readText()
            val module = File(dir, "src/main/java/dev/qlutch/app/ui/$name")
            if (module.exists()) return module.readText()
            dir = dir.parentFile ?: break
        }
        error("Missing $name")
    }
}
