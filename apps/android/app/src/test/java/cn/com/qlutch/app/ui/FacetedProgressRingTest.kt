package cn.com.qlutch.app.ui

import cn.com.qlutch.app.home.tabDesignDp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

class FacetedProgressRingTest {
    @Test
    fun progressSamplesMatchTheArcAndTheCenterLabel() {
        val side = 230f
        val samples = intArrayOf(0, 1, 50, 91, 100)
        val sweeps = doubleArrayOf(0.0, 3.6, 180.0, 327.6, 360.0)
        val faces = intArrayOf(20, 30, 50, 66, 60)
        val green = intArrayOf(0, 8, 38, 62, 60)
        val caps = intArrayOf(0, 2, 2, 2, 0)
        for (index in samples.indices) {
            val progress = samples[index]
            val model = FacetedProgressRingMath.project(progress, side)
            assertEquals(progress, model.progress)
            assertEquals(sweeps[index], model.sweepDegrees, 1e-6)
            assertEquals(faces[index], model.faces.size)
            assertEquals(green[index], model.faces.count { it.progress })
            assertEquals(caps[index], model.faces.count { it.kind == FacetedFaceKind.Cap })
            assertEquals("$progress%", FacetedProgressRingMath.centerLabel(progress, showsLabel = true, label = ""))
            assertNull(FacetedProgressRingMath.centerLabel(progress, showsLabel = false, label = ""))
            assertNull(FacetedProgressRingMath.centerLabel(progress, showsLabel = false, label = "完成"))
            assertEquals("进度 $progress%", FacetedProgressRingMath.accessibilityLabel(progress))
        }

        val one = FacetedProgressRingMath.project(1, side)
        val full = FacetedProgressRingMath.project(100, side)
        assertEquals(3.6, one.sweepDegrees, 1e-6)
        assertEquals(360.0, full.sweepDegrees, 1e-6)
        assertNotEquals(one.sweepDegrees, full.sweepDegrees, 1.0)
        assertTrue(one.faces.any { it.kind == FacetedFaceKind.Cap })
        assertTrue(full.faces.none { it.kind == FacetedFaceKind.Cap })
        assertTrue(one.faces.none { it.progress } || one.sweepDegrees < 10.0)
        assertEquals("1%", FacetedProgressRingMath.displayLabel(1, ""))
        assertEquals("100%", FacetedProgressRingMath.displayLabel(100, ""))
        assertEquals("完成", FacetedProgressRingMath.centerLabel(91, showsLabel = true, label = "完成"))
        assertEquals("91%", FacetedProgressRingMath.centerLabel(91, showsLabel = true, label = ""))
    }

    @Test
    fun illegalPercentsClampAndDoNotUseAFractionEntry() {
        val side = 230f
        assertEquals(0, FacetedProgressRingMath.clampProgress(-1))
        assertEquals(0, FacetedProgressRingMath.clampProgress(Int.MIN_VALUE))
        assertEquals(100, FacetedProgressRingMath.clampProgress(101))
        assertEquals(100, FacetedProgressRingMath.clampProgress(Int.MAX_VALUE))
        assertEquals(0, FacetedProgressRingMath.project(-20, side).progress)
        assertEquals(0.0, FacetedProgressRingMath.project(-20, side).sweepDegrees, 0.0)
        assertEquals(20, FacetedProgressRingMath.project(-20, side).faces.size)
        assertEquals(0, FacetedProgressRingMath.project(-20, side).faces.count { it.progress })
        assertEquals(100, FacetedProgressRingMath.project(140, side).progress)
        assertEquals(360.0, FacetedProgressRingMath.project(140, side).sweepDegrees, 1e-6)
        assertEquals(60, FacetedProgressRingMath.project(140, side).faces.size)
        assertEquals("0%", FacetedProgressRingMath.displayLabel(-4, ""))
        assertEquals("100%", FacetedProgressRingMath.displayLabel(180, ""))
        assertEquals("进度 0%", FacetedProgressRingMath.accessibilityLabel(-4))
        assertEquals("进度 100%", FacetedProgressRingMath.accessibilityLabel(180))
        assertNull(FacetedProgressRingMath.centerLabel(-4, showsLabel = false, label = "9%"))
        assertEquals("9%", FacetedProgressRingMath.centerLabel(-4, showsLabel = true, label = "9%"))
    }

    @Test
    fun ninetyOneMatchesTheRectangularCutAndStaysOffThePurpleRing() {
        val side = 230f
        val model = FacetedProgressRingMath.project(91, side)
        val caps = model.faces.filter { it.kind == FacetedFaceKind.Cap }
        assertEquals(2, caps.size)
        assertTrue(caps.all { it.points.size == 6 && it.progress })
        val centroids = caps.map { face ->
            face.points.map { it.x }.average() to face.points.map { it.y }.average()
        }
        assertTrue(centroids.any { abs(it.first - 76.38) < 0.05 && abs(it.second - 60.31) < 0.05 })
        assertTrue(centroids.any { abs(it.first - 115.00) < 0.05 && abs(it.second - 51.59) < 0.05 })
        assertRgb(average(model, FacetedFaceKind.Top, progress = true), 45, 191, 120)
        assertRgb(average(model, FacetedFaceKind.Top, progress = false), 218, 226, 236)
        assertRgb(average(model, FacetedFaceKind.Body, progress = true), 26, 163, 93)
        val xs = model.faces.flatMap { it.points.map { point -> point.x } }
        val ys = model.faces.flatMap { it.points.map { point -> point.y } }
        assertEquals(16.24f, xs.minOrNull()!!, 0.05f)
        assertEquals(17.69f, ys.minOrNull()!!, 0.05f)
        assertEquals(213.76f, xs.maxOrNull()!!, 0.05f)
        assertEquals(208.21f, ys.maxOrNull()!!, 0.05f)
        assertTrue(xs.all { it in -0.5f..side + 0.5f })
        assertTrue(ys.all { it in -0.5f..side + 0.5f })
        val gray = model.faces.filter { !it.progress }.flatMap { it.points }
        assertTrue(gray.map { it.y }.average() < side * 0.40)
        assertTrue(gray.map { it.x }.average() < side * 0.50)
        assertTrue(model.faces.filter { it.progress }.all { greenOf(it.argb) > redOf(it.argb) && greenOf(it.argb) > blueOf(it.argb) })
        assertTrue(model.faces.none { redOf(it.argb) in 90..140 && greenOf(it.argb) in 70..120 && blueOf(it.argb) > 200 })

        val half = FacetedProgressRingMath.project(50, side)
        val greenX = half.faces.filter { it.progress }.flatMap { it.points }.map { it.x }.average()
        val trackX = half.faces.filter { !it.progress }.flatMap { it.points }.map { it.x }.average()
        assertTrue(greenX > side / 2.0)
        assertTrue(trackX < side / 2.0)

        val sliver = FacetedProgressRingMath.project(1, side)
        val sliverY = sliver.faces.filter { it.progress }.flatMap { it.points }.map { it.y }.average()
        assertTrue(sliverY < side * 0.40)
        assertEquals(0, FacetedProgressRingMath.project(0, side).faces.count { it.progress })
        assertTrue(FacetedProgressRingMath.project(100, side).faces.all { it.progress })
    }

    @Test
    fun lockedConstantsAndHomeDiameterStayInsideTheComponent() {
        assertEquals(0.64, FacetedProgressRingMath.H, 0.0)
        assertEquals(0.47, FacetedProgressRingMath.W, 0.0)
        assertEquals(0.0, FacetedProgressRingMath.CH_OUT, 0.0)
        assertEquals(0.040, FacetedProgressRingMath.CH_IN, 0.0)
        assertEquals(22.0, FacetedProgressRingMath.CAP_BIAS, 0.0)
        assertEquals(-32.0, FacetedProgressRingMath.TILT, 0.0)
        assertEquals(0.0, FacetedProgressRingMath.AZIMUTH, 0.0)
        assertEquals(18.0, FacetedProgressRingMath.PHASE, 0.0)
        assertEquals(10, FacetedProgressRingMath.N)
        assertEquals(52f, FacetedProgressRingMath.HOME_DESIGN_DIAMETER, 0f)
        assertEquals(0.255, FacetedProgressRingMath.LABEL_FRACTION, 0.0)
        assertEquals(18, FacetedProgressRingMath.LABEL_RED)
        assertEquals(23, FacetedProgressRingMath.LABEL_GREEN)
        assertEquals(39, FacetedProgressRingMath.LABEL_BLUE)
        assertEquals(52f, tabDesignDp(FacetedProgressRingMath.HOME_DESIGN_DIAMETER, 390f), 0.001f)
        assertEquals(52f * 360f / 390f, tabDesignDp(FacetedProgressRingMath.HOME_DESIGN_DIAMETER, 360f), 0.001f)
        assertEquals(52f * 430f / 390f, tabDesignDp(FacetedProgressRingMath.HOME_DESIGN_DIAMETER, 800f), 0.001f)

        val view = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/FacetedProgressRing.kt").readText()
        assertTrue(view.contains("fun FacetedProgressRing("))
        assertTrue(view.contains("progress: Int"))
        assertTrue(view.contains("showsLabel: Boolean = true"))
        assertTrue(view.contains("label: String = \"\""))
        assertTrue(view.contains("requiredSize(box)"))
        assertTrue(view.contains("FacetedProgressRingMath.project(progress, box.toPx())"))
        assertFalse(view.contains("size.minDimension"))
        assertTrue(view.contains("FacetedProgressRingMath.centerLabel"))
        assertTrue(view.contains("Text("))
        assertTrue(view.contains("Canvas("))
        assertTrue(view.contains("accessibilityLabel(progress)"))
        val math = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/FacetedProgressRingMath.kt").readText()
        assertTrue(math.contains("\"进度 "))
        assertFalse(view.contains("progress: Float"))
        assertFalse(view.contains("progress: Double"))
        assertFalse(view.contains("tabDesignDp"))
        assertFalse(view.contains("/ 390"))
        assertFalse(view.contains("Modifier.scale"))
        assertFalse(view.contains("\"91%\""))
        assertFalse(view.contains("6C5CE7"))
        assertFalse(view.contains("drawText"))

        val ios = repoFile("apps/ios/Qlutch/UI/FacetedProgressRing.swift").readText()
        assertTrue(ios.contains("struct FacetedProgressRing"))
        assertTrue(ios.contains("progress: Int"))
        assertTrue(ios.contains("showsLabel: Bool = true"))
        assertTrue(ios.contains("label: String = \"\""))
        assertTrue(ios.contains("Canvas {"))
        assertTrue(ios.contains("Text(shown)"))
        assertTrue(ios.contains("FacetedProgressRingMath.project"))
        assertTrue(ios.contains("FacetedProgressRingMath.centerLabel"))
        assertTrue(ios.contains(".frame(width: side, height: side)"))
        assertTrue(ios.contains("accessibilityLabel(progress: progress)"))
        assertFalse(ios.contains("progress: Double"))
        assertFalse(ios.contains("progress: CGFloat"))
        assertFalse(ios.contains("scaleEffect"))
        assertFalse(ios.contains("UIScreen"))
        assertFalse(ios.contains("/ 390"))
        assertFalse(ios.contains("\"91%\""))

        val iosMath = repoFile("apps/ios/Qlutch/UI/FacetedProgressRingMath.swift").readText()
        assertTrue(iosMath.contains("static let H = 0.64"))
        assertTrue(iosMath.contains("static let W = 0.47"))
        assertTrue(iosMath.contains("static let CH_OUT = 0.0"))
        assertTrue(iosMath.contains("static let CH_IN = 0.040"))
        assertTrue(iosMath.contains("static let CAP_BIAS = 22.0"))
        assertTrue(iosMath.contains("static let TILT = -32.0"))
        assertTrue(iosMath.contains("static let AZIMUTH = 0.0"))
        assertTrue(iosMath.contains("static let PHASE = 18.0"))
        assertTrue(iosMath.contains("static let N = 10"))
        assertTrue(iosMath.contains("static let homeDesignDiameter = 52.0"))
        assertTrue(iosMath.contains("\"进度 "))
        assertTrue(iosMath.contains("func clampProgress"))
        assertTrue(iosMath.contains("showsLabel ?"))
        assertFalse(iosMath.contains("UIScreen"))
        assertFalse(iosMath.contains("/ 390"))
    }

    @Test
    fun homeV1MineCardUsesTheRingOnceAndTheHollowRingStays() {
        val android = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt").readText()
        val mine = android.substringAfter("private fun MineCard").substringBefore("private fun SearchEntry")
        // 首页「我的知识包」卡统一走公共组件 MyPackCard → KnowledgePack(ListRow, Mine)（与知识包首页同款）。
        assertTrue(mine.contains("MyPackCard("))
        assertTrue(mine.contains("progressPercent = pack.progressPercent"))
        assertFalse(mine.contains("FacetedProgressRing"))
        assertFalse(mine.contains("PackRingSpec"))
        assertFalse(mine.contains("showsLabel = false"))

        val iosHome = repoFile("apps/ios/Qlutch/Home/HomeV1Screen.swift").readText()
        val card = iosHome.substringAfter("func mineCard").substringBefore("func liveEntry")
        // 首页「我的知识包」卡统一走公共组件 PublicKnowledgePack(ListRow, Mine)。
        assertTrue(card.contains("PublicKnowledgePack("))
        assertTrue(card.contains("layout: .ListRow"))
        assertTrue(card.contains("owner: .Mine"))
        assertTrue(card.contains("progressPercent: pack.progressPercent"))
        assertFalse(card.contains("FacetedProgressRing"))
        assertFalse(card.contains("PackRingSpec"))
        assertFalse(card.contains("showsLabel: false"))

        val legacy = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeScreen.kt").readText()
        val iosLegacy = repoFile("apps/ios/Qlutch/Home/HomeScreen.swift").readText()
        val packHome = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/PackHomePage.kt").readText()
        val iosPack = repoFile("apps/ios/Qlutch/Shell/PackHomePage.swift").readText()
        assertFalse(legacy.contains("FacetedProgressRing"))
        assertFalse(iosLegacy.contains("FacetedProgressRing"))
        assertFalse(packHome.contains("FacetedProgressRing"))
        assertFalse(iosPack.contains("FacetedProgressRing"))
        assertTrue(packHome.contains("MyPackCard("))
        assertTrue(iosPack.contains("PublicKnowledgePack("))
        assertTrue(iosPack.contains("layout: .ListRow"))
        assertTrue(iosPack.contains("owner: .Mine"))
        assertTrue(iosPack.contains("meta: deck.sheets"))
        assertTrue(iosPack.contains("progressPercent: deck.progressPercent"))
        assertFalse(iosLegacy.contains("struct PackCardView"))
        assertFalse(legacy.contains("private fun InviteCardView"))
        val sharedPack = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/MyPackCard.kt").readText()
        assertTrue(sharedPack.contains("KnowledgePack("))
        assertFalse(sharedPack.contains("ProgressRing("))
        assertFalse(sharedPack.contains("FacetedProgressRing"))
        assertFalse(iosPack.contains("ProgressRing"))
        assertFalse(legacy.contains("ProgressRing("))
        val sharedCard = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicCards.kt").readText()
        val iosCard = repoFile("apps/ios/Qlutch/UI/PublicCards.swift").readText()
        assertTrue(sharedCard.contains("FacetedProgressRing("))
        assertTrue(sharedCard.contains("private const val PACK_RING_DESIGN = 26f"))
        assertFalse(sharedCard.replace("FacetedProgressRing", "").contains("ProgressRing"))
        assertFalse(sharedCard.contains("showsLabel = false"))
        assertTrue(iosCard.contains("FacetedProgressRing(size: packRingArt * scale, progress: progressPercent ?? 0)"))
        assertTrue(iosCard.contains("private let packRingDesign: CGFloat = 26"))
        assertFalse(iosCard.contains("showsLabel: false"))
        assertFalse(iosCard.replace("FacetedProgressRing", "").contains("ProgressRing"))

        val hollow = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/ProgressRing.kt").readText()
        val iosHollow = repoFile("apps/ios/Qlutch/UI/ProgressRing.swift").readText()
        assertTrue(hollow.contains("internal fun ProgressRing("))
        assertTrue(hollow.contains("fun percent(value: Int)"))
        assertTrue(hollow.contains("fun fraction(value: Double)"))
        assertTrue(hollow.contains("drawCircle"))
        assertFalse(hollow.contains("FacetedProgressRing"))
        assertFalse(hollow.contains("CAP_BIAS"))
        assertTrue(iosHollow.contains("struct ProgressRing: View"))
        assertTrue(iosHollow.contains("init(percent:"))
        assertTrue(iosHollow.contains("init(fraction:"))
        assertTrue(iosHollow.contains("static let homeDiameter: CGFloat = 28"))
        assertFalse(iosHollow.contains("FacetedProgressRing"))
        assertFalse(iosHollow.contains("CAP_BIAS"))
    }

    @Test
    fun replacedScenesUseTheSharedPackLayouts() {
        val friends = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/FriendsPage.kt").readText()
        val iosFriends = repoFile("apps/ios/Qlutch/Shell/FriendsPage.swift").readText()
        assertTrue(friends.contains("PackLayout.ChatPreview"))
        assertTrue(friends.contains("PackOwner.Mine"))
        assertTrue(friends.contains("meta = \"71 张卡片\""))
        assertTrue(friends.contains("onClose = onDetach"))
        assertTrue(friends.contains("onDetach = { attached = false }"))
        assertFalse(friends.contains("width(4.dp).height(36.dp)"))
        assertTrue(iosFriends.contains("layout: .ChatPreview"))
        assertTrue(iosFriends.contains("owner: .Mine"))
        assertTrue(iosFriends.contains("meta: \"71 张卡片\""))
        assertTrue(iosFriends.contains("onClose: { attached = false }"))
        assertFalse(iosFriends.contains("width: 4, height: 36"))

        val me = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeHomePage.kt").readText()
        val packs = me.substringAfter("private fun PacksTab").substringBefore("private fun SchoolTab")
        // 我的—知识包 tab 改走知识包首页同一公共组件 KnowledgePack(ListRow, Mine)（环画在公共组件里，不再私有 MeProgressRing）。
        assertTrue(packs.contains("demoPacks"))
        assertTrue(packs.contains("KnowledgePack("))
        assertTrue(packs.contains("PackLayout.ListRow"))
        assertTrue(packs.contains("PackOwner.Mine"))
        assertTrue(packs.contains("progressPercent = mePackProgress"))
        assertFalse(packs.contains("shellBold"))
        assertFalse(packs.contains("MeProgressRing"))
        assertFalse(packs.contains("MeDots"))
        assertFalse(packs.contains("FacetedProgressRing"))
        val iosMe = repoFile("apps/ios/Qlutch/Shell/MeHomePage.swift").readText()
        val iosPacks = iosMe.substringAfter("private var packsTab").substringBefore("private var schoolTab")
        assertTrue(iosPacks.contains("demoPacks"))
        assertTrue(iosPacks.contains("PublicKnowledgePack("))
        assertTrue(iosPacks.contains("layout: .ListRow"))
        assertTrue(iosPacks.contains("owner: .Mine"))
        assertTrue(iosPacks.contains("progressPercent: progress["))
        assertFalse(iosPacks.contains("MeProgressRing"))
        assertFalse(iosPacks.contains("MeDots"))
        assertFalse(iosPacks.contains("FacetedProgressRing"))

        val homeV1 = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt").readText()
        val iosV1 = repoFile("apps/ios/Qlutch/Home/HomeV1Screen.swift").readText()
        val learn = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/LearnFlowSheet.kt").readText()
        val iosLearn = repoFile("apps/ios/Qlutch/Shell/LearnFlowSheet.swift").readText()
        // 首页 MineCard 已改用公共组件（MyPackCard / PublicKnowledgePack），不再直接画环。
        assertTrue(homeV1.contains("MyPackCard("))
        assertTrue(iosV1.contains("PublicKnowledgePack("))
        val pick = learn.substring(learn.indexOf("fun PackPickSheet("), learn.indexOf("/// 进度环"))
        val iosPick = iosLearn.substring(iosLearn.indexOf("struct PackPickSheet"), iosLearn.indexOf("/// 进度环"))
        assertTrue(pick.contains("KnowledgePack("))
        assertTrue(pick.contains("PackLayout.ListRowRing"))
        assertTrue(pick.contains("PackOwner.Mine"))
        assertFalse(pick.contains("onMenu"))
        assertFalse(pick.contains("progress-ring"))
        assertTrue(iosPick.contains("PublicKnowledgePack("))
        assertTrue(iosPick.contains("layout: .ListRowRing"))
        assertTrue(iosPick.contains("owner: .Mine"))
        assertFalse(iosPick.contains("onMenu"))
        assertFalse(iosPick.contains("progress-ring"))
        val sharedCard = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicCards.kt").readText()
        val iosCard = repoFile("apps/ios/Qlutch/UI/PublicCards.swift").readText()
        assertTrue(sharedCard.contains("PackLayout.ListRowRing ->"))
        assertTrue(sharedCard.contains("private const val PACK_RING_LARGE = 64f"))
        assertTrue(sharedCard.contains("PackLayout.ListRowRing -> 92f"))
        assertTrue(sharedCard.contains("PackLayout.ListRow -> 78f"))
        assertTrue(sharedCard.contains("size = d(PACK_RING_LARGE)"))
        assertTrue(sharedCard.contains("layout == PackLayout.ListRow && owner == PackOwner.Mine ->"))
        assertTrue(iosCard.contains("case .ListRow: return 78"))
        assertTrue(iosCard.contains("case .ListRowRing: return 92"))
        assertTrue(iosCard.contains("if layout == .ListRowRing"))
        assertTrue(iosCard.contains("private let packRingLarge: CGFloat = 64"))
        assertTrue(iosCard.contains("FacetedProgressRing(size: packRingLarge * scale, progress: progressPercent ?? 0)"))
        assertTrue(iosCard.contains(".padding(.trailing, 16 * scale)"))
        assertTrue(iosCard.contains("FacetedProgressRing(size: packRingArt * scale, progress: progressPercent ?? 0)"))
        // NextPointCard 已抽成公共 StudyResumeCard（「继续学」卡片）：继续学习弹框传进度环类型，卡片内左侧图形走公共组件。
        val next = learn.substring(learn.indexOf("private fun NextPointCard"), learn.indexOf("private fun RepeatCard"))
        val iosNext = iosLearn.substring(iosLearn.indexOf("private struct NextPointCard"), iosLearn.indexOf("private struct RepeatCard"))
        assertTrue(next.contains("StudyResumeCard("))
        assertTrue(next.contains("StudyArt.Ring(percent = item.progress ?: 0, showsLabel = item.progress != null)"))
        assertFalse(next.contains("LearnFlowRing("))
        assertTrue(iosNext.contains("StudyResumeCard("))
        assertTrue(iosNext.contains("art: .ring(percent: item.progress ?? 0, showsLabel: item.progress != nil)"))
        assertFalse(iosNext.contains("LearnFlowRing("))
        val studyCard = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicStudyCard.kt").readText()
        val iosStudyCard = repoFile("apps/ios/Qlutch/UI/PublicStudyCard.swift").readText()
        assertTrue(studyCard.contains("internal const val STUDY_RING_BOX = 70f"))
        assertTrue(studyCard.contains("FacetedProgressRing(\n                    size = d(STUDY_RING_BOX),\n                    progress = art.percent,\n                    showsLabel = art.showsLabel,"))
        assertTrue(studyCard.contains("FacetedProgressRing(\n                size = d(STUDY_RING_BOX),\n                progress = percent ?: 0,\n                showsLabel = percent != null,"))
        assertTrue(iosStudyCard.contains("let studyRingBox: CGFloat = 70"))
        assertTrue(iosStudyCard.contains("FacetedProgressRing(\n                size: studyRingBox * scale,\n                progress: percent,\n                showsLabel: showsLabel"))
        assertTrue(iosStudyCard.contains("showsLabel: percent != nil"))
        assertTrue(learn.contains("pack-detail-v1/progress-ring.png"))
        assertTrue(iosLearn.contains("LearnFlowArt.image(\"progress-ring\")"))
        assertTrue(learn.contains("heightCap = sheetCap"))
        assertTrue(iosLearn.contains("heightCap: sheetCap"))
    }

    @Test
    fun detailUnfinishedNodeUsesTheFacetedRingAndHomeStaysAt52() {
        val android = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/PackPage.kt").readText()
        val node = android.substringAfter("private fun NodeArt").substringBefore("private fun AddPointNode")
        assertTrue(node.contains("val side = d(68.4f, scale)"))
        assertEquals(1, count(node, "68.4f"))
        assertTrue(node.contains("PathFace.PROGRESS -> FacetedProgressRing("))
        assertTrue(node.contains("size = side"))
        assertTrue(node.contains("progress = percent ?: 0"))
        assertTrue(node.contains("showsLabel = percent != null"))
        assertFalse(node.contains("progressTier"))
        assertFalse(node.contains("progressRingAsset"))
        assertFalse(node.contains("progress-ring"))
        assertFalse(node.contains("ringLabel"))
        assertTrue(node.contains("DetailImage(\"check\""))
        assertTrue(node.contains("DetailImage(\"sprout\","))
        assertTrue(node.contains("DetailImage(\"sprout-muted\""))
        assertEquals(1, count(node, "FacetedProgressRing("))
        val plus = android.substringAfter("private fun AddPointNode").substringBefore("private fun BoxScope.LearnBar")
        assertTrue(plus.contains("DetailImage(\"plus-node\""))
        assertFalse(plus.contains("FacetedProgressRing"))

        val ios = repoFile("apps/ios/Qlutch/Home/PackPage.swift").readText()
        val iosNode = ios.substringAfter("func nodeArt").substringBefore("func addPointNode")
        assertTrue(iosNode.contains("let side = px(68.4, scale)"))
        assertEquals(1, count(iosNode, "68.4"))
        assertTrue(iosNode.contains("case .progress:"))
        assertTrue(iosNode.contains("FacetedProgressRing("))
        assertTrue(iosNode.contains("size: side"))
        assertTrue(iosNode.contains("progress: percent ?? 0"))
        assertTrue(iosNode.contains("showsLabel: percent != nil"))
        assertFalse(iosNode.contains("progressTier"))
        assertFalse(iosNode.contains("progressRingAsset"))
        assertFalse(iosNode.contains("progress-ring"))
        assertFalse(iosNode.contains("ringLabel"))
        assertTrue(iosNode.contains("detailImage(\"check\")"))
        assertTrue(iosNode.contains("detailImage(\"sprout\")"))
        assertTrue(iosNode.contains("detailImage(\"sprout-muted\")"))
        assertEquals(1, count(iosNode, "FacetedProgressRing("))
        val iosPlus = ios.substringAfter("func addPointNode").substringBefore("func learnBar")
        assertTrue(iosPlus.contains("detailImage(\"plus-node\")"))
        assertFalse(iosPlus.contains("FacetedProgressRing"))

        val home = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt").readText()
        val mine = home.substringAfter("private fun MineCard").substringBefore("private fun SearchEntry")
        assertTrue(mine.contains("MyPackCard("))
        assertFalse(mine.contains("68.4"))
        assertFalse(mine.contains("FacetedProgressRing"))
        val iosHome = repoFile("apps/ios/Qlutch/Home/HomeV1Screen.swift").readText()
        val card = iosHome.substringAfter("func mineCard").substringBefore("func liveEntry")
        assertTrue(card.contains("PublicKnowledgePack("))
        assertFalse(card.contains("68.4"))
        assertFalse(card.contains("FacetedProgressRing"))

        val learn = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/LearnFlowSheet.kt").readText()
        val learnIos = repoFile("apps/ios/Qlutch/Shell/LearnFlowSheet.swift").readText()
        assertTrue(learn.contains("pack-detail-v1/progress-ring.png"))
        assertTrue(learnIos.contains("LearnFlowArt.image(\"progress-ring\")"))
        val next = learn.substring(learn.indexOf("private fun NextPointCard"), learn.indexOf("private fun RepeatCard"))
        val iosNext = learnIos.substring(learnIos.indexOf("private struct NextPointCard"), learnIos.indexOf("private struct RepeatCard"))
        assertTrue(next.contains("StudyResumeCard("))
        assertTrue(next.contains("showsLabel = item.progress != null"))
        assertTrue(iosNext.contains("StudyResumeCard("))
        assertTrue(iosNext.contains("showsLabel: item.progress != nil"))
        val studyCard = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicStudyCard.kt").readText()
        val iosStudyCard = repoFile("apps/ios/Qlutch/UI/PublicStudyCard.swift").readText()
        assertTrue(studyCard.contains("showsLabel = art.showsLabel"))
        assertTrue(studyCard.contains("showsLabel = percent != null"))
        assertTrue(iosStudyCard.contains("showsLabel: showsLabel"))
        assertTrue(iosStudyCard.contains("showsLabel: percent != nil"))
        assertTrue(learn.substring(learn.indexOf("fun LearnFlowRing")).contains("pack-detail-v1/progress-ring.png"))
        assertTrue(learnIos.substring(learnIos.indexOf("struct LearnFlowRing")).contains("LearnFlowArt.image(\"progress-ring\")"))
        assertTrue(repoFile("apps/android/app/src/main/assets/pack-detail-v1/progress-ring.png").exists())
        assertTrue(repoFile("apps/ios/Qlutch/PackDetailAssets/progress-ring.png").exists())
    }

    private fun average(model: FacetedRingModel, kind: FacetedFaceKind, progress: Boolean): Triple<Int, Int, Int> {
        val faces = model.faces.filter { it.kind == kind && it.progress == progress }
        assertTrue(faces.isNotEmpty())
        val red = faces.map { redOf(it.argb) }.average().let { kotlin.math.round(it).toInt() }
        val green = faces.map { greenOf(it.argb) }.average().let { kotlin.math.round(it).toInt() }
        val blue = faces.map { blueOf(it.argb) }.average().let { kotlin.math.round(it).toInt() }
        return Triple(red, green, blue)
    }

    private fun assertRgb(actual: Triple<Int, Int, Int>, red: Int, green: Int, blue: Int) {
        assertEquals(red, actual.first)
        assertEquals(green, actual.second)
        assertEquals(blue, actual.third)
    }

    private fun redOf(argb: Int) = (argb shr 16) and 0xFF
    private fun greenOf(argb: Int) = (argb shr 8) and 0xFF
    private fun blueOf(argb: Int) = argb and 0xFF

    private fun count(text: String, needle: String): Int {
        var found = 0
        var at = 0
        while (true) {
            val next = text.indexOf(needle, at)
            if (next < 0) return found
            found += 1
            at = next + needle.length
        }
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
