package cn.com.qlutch.app.ui

import cn.com.qlutch.app.home.ContinueCard
import cn.com.qlutch.app.home.HomePresentation
import cn.com.qlutch.app.home.HomeRules
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 「继续学」= 选择课程弹框里的 Jump back in 模块 + 公共卡片 StudyResumeCard：
 * - 卡片从「继续学习弹框」的 NextPointCard 抽出，两种左侧图形：进度环（刷题卡进度）/ 课程卡片（知识地图节点图标多状态）；
 * - 原始截图（293d83e，390 设计基准）实测：卡片 358×92 r24、描边 1px #E4E5E7、柔和投影；图标外径 ≈60.4；
 *   标题 17 SemiBold #0F172A、副标 14 Regular 同色；槽左缘 14、槽与文字间距 10。
 */
class StudyResumeCardTest {
    private fun card(title: String, activity: String, percent: Int, state: String?, packId: String = "") =
        ContinueCard(title, activity, percent, state, "img", packId)

    @Test
    fun jumpBackInMapsCrystalStateToRingOrLessonArt() {
        // 进行中的刷题卡 → 进度环（带百分比）
        assertEquals(StudyArt.Ring(55), StudyResumeLogic.art("half_cleared", 55))
        assertEquals(StudyArt.Ring(4), StudyResumeLogic.art("dusty", 4))
        // 课程卡片：知识地图节点图标多状态
        assertEquals(StudyArt.Node(StudyNodeFace.Done, 100), StudyResumeLogic.art("mastered", 100))
        assertEquals(StudyArt.Node(StudyNodeFace.Sprout, 40), StudyResumeLogic.art("sprout", 40))
        assertEquals(StudyArt.Node(StudyNodeFace.SproutMuted, 0), StudyResumeLogic.art("unlearned", 0))
        assertEquals(StudyArt.Node(StudyNodeFace.SproutMuted, 0), StudyResumeLogic.art(null, 0))
        // 未给状态时按进度归类（与首页水晶状态口径一致）：0 灰芽 / <40 环 / 100 对勾
        assertEquals(StudyArt.Node(StudyNodeFace.SproutMuted, 0), StudyResumeLogic.art(null, 0))
        assertEquals(StudyArt.Ring(20), StudyResumeLogic.art(null, 20))
        assertEquals(StudyArt.Ring(60), StudyResumeLogic.art(null, 60))
        assertEquals(StudyArt.Node(StudyNodeFace.Done, 100), StudyResumeLogic.art(null, 100))
        assertEquals(StudyArt.Node(StudyNodeFace.Done, 120), StudyResumeLogic.art("", 120))
        // jumpBackIn 里百分比夹到 0..100
        assertEquals(StudyArt.Node(StudyNodeFace.Done, 100), StudyResumeLogic.jumpBackIn(listOf(card("满进度", "练习", 120, null, "pack_full"))).single().art)

        val items = StudyResumeLogic.jumpBackIn(
            listOf(
                card("辅助编程到自主交付", "Step-by-step lesson", 4, "dusty", "pack_a"),
                card("量子力学入门", "练习 · 力学", 100, "mastered", "pack_b"),
                card("英语词汇", "练习 · 词汇", 0, "unlearned", "pack_c"),
                card("线性代数", "练习 · 矩阵", 40, "sprout", "pack_d"),
                card("第五条不展示", "练习", 10, "half_cleared", "pack_e"),
            ),
        )
        assertEquals(4, items.size)
        assertEquals(StudyResumeLogic.MAX_ITEMS, items.size)
        assertEquals("继续学", StudyResumeLogic.TITLE)
        assertEquals("pack_a", items[0].packId)
        assertEquals("辅助编程到自主交付", items[0].title)
        assertEquals("Step-by-step lesson", items[0].subtitle)
        assertEquals(StudyArt.Ring(4), items[0].art)
        assertEquals(StudyArt.Node(StudyNodeFace.Done, 100), items[1].art)
        assertEquals(StudyArt.Node(StudyNodeFace.SproutMuted, 0), items[2].art)
        assertEquals(StudyArt.Node(StudyNodeFace.Sprout, 40), items[3].art)
        assertTrue(items.map { it.id }.distinct().size == items.size)
    }

    @Test
    fun resumeUsesRealContinuesForServerSnapshotsAndDemoOtherwise() {
        fun snapshot(origin: String, continues: List<ContinueCard>) = HomePresentation(
            origin = origin,
            banner = "",
            coins = "",
            practice = "",
            friends = "",
            continues = continues,
        )
        // 服务端快照为空 → 不显示模块（不拿示例数据冒充真实进度）
        assertEquals(emptyList<StudyResumeItem>(), StudyResumeLogic.resume(snapshot(HomeRules.ORIGIN_SERVER, emptyList())))
        // 服务端有「接着学」→ 用真实条目
        val real = StudyResumeLogic.resume(
            snapshot(HomeRules.ORIGIN_SERVER, listOf(card("量子力学入门", "练习 · 力学", 55, "half_cleared", "pack_a"))),
        )
        assertEquals(1, real.size)
        assertEquals("pack_a", real.single().packId)
        assertEquals(StudyArt.Ring(55), real.single().art)
        // 没有缓存 / 离线演示（unavailable）→ 示例数据，覆盖多种卡片类型
        assertEquals(StudyResumeLogic.demo(), StudyResumeLogic.resume(null))
        assertEquals(StudyResumeLogic.demo(), StudyResumeLogic.resume(HomeRules.unavailable()))
        // 稿面对照（bridge）带条目时仍用真实映射
        val bridge = StudyResumeLogic.resume(
            snapshot(HomeRules.ORIGIN_BRIDGE, listOf(card("英语词汇", "练习 · 词汇", 20, "dusty", "pack_b"))),
        )
        assertEquals(listOf(StudyArt.Ring(20)), bridge.map { it.art })

        val demo = StudyResumeLogic.demo()
        assertTrue(demo.size >= 5)
        assertEquals(demo.size, demo.map { it.id }.distinct().size)
        assertTrue(demo.any { it.art is StudyArt.Ring })
        assertTrue(demo.any { it.art is StudyArt.Node && it.art.face == StudyNodeFace.Sprout })
        assertTrue(demo.any { it.art is StudyArt.Node && it.art.face == StudyNodeFace.Done })
        assertTrue(demo.any { it.art is StudyArt.Node && it.art.face == StudyNodeFace.SproutMuted })
        assertTrue(demo.any { it.art is StudyArt.Node && it.art.face == StudyNodeFace.Progress && it.art.percent == 62 })
        // 示例卡片没有 packId（点击只收起弹框，不打开不存在的知识包）
        assertTrue(demo.all { it.packId.isEmpty() && it.title.isNotBlank() && it.subtitle.isNotBlank() })
        // 双端接线：选择课程弹框用 StudyResumeLogic.resume(...)
        val main = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt").readText()
        assertTrue(main.contains("StudyResumeLogic.resume(HomeV1Cache.peek(accessToken)?.first)"))
        val iosRoot = repoFile("apps/ios/Qlutch/ContentView.swift").readText()
        assertTrue(iosRoot.contains("resume: StudyResumeLogic.resume(HomeV1Cache.shared.peek(accessToken)?.presentation),"))
        val ios = repoFile("apps/ios/Qlutch/UI/PublicStudyCard.swift").readText()
        assertTrue(ios.contains("static func resume(_ presentation: HomePresentation?) -> [StudyResumeItem] {"))
        assertTrue(ios.contains("if !real.isEmpty || presentation?.origin == HomeRules.originServer { return real }"))
        assertTrue(ios.contains("static func demo() -> [StudyResumeItem] {"))
        assertTrue(ios.contains("art: .ring(percent: 4, showsLabel: true)"))
        assertTrue(ios.contains("art: .node(face: .progress, percent: 62)"))
        val android = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicStudyCard.kt").readText()
        assertTrue(android.contains("fun resume(presentation: HomePresentation?): List<StudyResumeItem> {"))
        assertTrue(android.contains("return if (real.isNotEmpty() || presentation?.origin == HomeRules.ORIGIN_SERVER) real else demo()"))
        assertTrue(android.contains("fun demo(): List<StudyResumeItem> = listOf("))
    }

    @Test
    fun cardMatchesTheReferenceMeasurementsOnBothPlatforms() {
        val android = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/PublicStudyCard.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/UI/PublicStudyCard.swift").readText()
        // 两种左侧图形类型
        assertTrue(android.contains("internal sealed interface StudyArt {"))
        assertTrue(android.contains("data class Ring(val percent: Int, val showsLabel: Boolean = true) : StudyArt"))
        assertTrue(android.contains("data class Node(val face: StudyNodeFace, val percent: Int? = null) : StudyArt"))
        assertTrue(ios.contains("enum StudyArt: Equatable {"))
        assertTrue(ios.contains("case ring(percent: Int, showsLabel: Bool)"))
        assertTrue(ios.contains("case node(face: StudyNodeFace, percent: Int?)"))
        // 卡片实测：358×92、圆角 24、左右 14、槽 64 / 图标 60.4 / 环盒 70、间距 10
        for (text in listOf(
            "internal const val STUDY_CARD_HEIGHT = 92f",
            "internal const val STUDY_CARD_RADIUS = 24f",
            "internal const val STUDY_CARD_PAD = 14f",
            "internal const val STUDY_CARD_GAP = 10f",
            "internal const val STUDY_ICON_SLOT = 64f",
            "internal const val STUDY_NODE_ICON = 60.4f",
            "internal const val STUDY_RING_BOX = 70f",
            "internal val StudyInk = Color(0xFF0F172A)",
            "internal val StudyLine = Color(0xFFE4E5E7)",
            "internal val StudySelected = Color(0xFF00BFA6)",
            "internal val StudyRingLabel = Color(0xFF17A34A)",
            "internal const val STUDY_RING_LABEL = 12.5f",
            "labelColor = StudyRingLabel,",
            "labelFontSize = (STUDY_RING_LABEL * scale).sp,",
            "style = publicText(17f * scale, if (qlutchDarkActive()) qlutchInk(StudyInk) else StudyInk, StudySemi, TextAlign.Start, 24f * scale),",
            "style = publicText(14f * scale, if (qlutchDarkActive()) qlutchInk(StudyInk) else StudyInk, PublicRegular, TextAlign.Start, 20f * scale),",
            "verticalArrangement = Arrangement.spacedBy(d(1f)),",
            "alpha = 0.06f,",
        )) assertTrue("android missing: $text", android.contains(text))
        for (text in listOf(
            "let studyCardHeight: CGFloat = 92",
            "let studyCardRadius: CGFloat = 24",
            "let studyCardPad: CGFloat = 14",
            "let studyCardGap: CGFloat = 10",
            "let studyIconSlot: CGFloat = 64",
            "let studyNodeIcon: CGFloat = 60.4",
            "let studyRingBox: CGFloat = 70",
            "let studyInk = Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255)",
            "let studyLine = Color(red: 228 / 255, green: 229 / 255, blue: 231 / 255)",
            "let studySelected = Color(red: 0, green: 191 / 255, blue: 166 / 255)",
            "let studyRingLabel = Color(red: 23 / 255, green: 163 / 255, blue: 74 / 255)",
            "let studyRingLabelSize: CGFloat = 12.5",
            "labelColor: studyRingLabel,",
            "labelFontSize: studyRingLabelSize * scale",
            ".font(qlutchFont(\"NotoSansSC-SemiBold\", 17 * scale))",
            ".font(qlutchFont(\"NotoSansSC-Regular\", 14 * scale))",
            "VStack(alignment: .leading, spacing: 1 * scale)",
            ".shadow(color: studyInk.opacity(0.06), radius: 9 * scale, x: 0, y: 6 * scale)",
        )) assertTrue("ios missing: $text", ios.contains(text))
        // 选中态：2 设计 px 薄荷绿描边（继续学习弹框选中项）
        assertTrue(android.contains(".border(d(if (active) 2f else 1f), if (active) StudySelected else qlutchBorder(StudyLine), shape)"))
        assertTrue(ios.contains(".overlay(shape.strokeBorder(active ? studySelected : studyLine, lineWidth: (active ? 2 : 1) * scale))"))
        // 课程卡片图标：知识地图四状态（check / sprout+ripple / sprout-muted / FacetedProgressRing）
        assertTrue(android.contains("StudyNodeFace.Done -> StudyNodeImage(\"check\", Modifier.size(icon))"))
        assertTrue(android.contains("StudyNodeImage(\"sprout\", Modifier.size(icon))"))
        assertTrue(android.contains("StudyNodeFace.SproutMuted -> StudyNodeImage(\"sprout-muted\", Modifier.size(icon))"))
        assertTrue(android.contains("StudyNodeFace.Progress -> FacetedProgressRing("))
        assertTrue(android.contains("context.assets.open(\"pack-detail-v1/\$name.png\")"))
        assertTrue(ios.contains("nodeImage(\"check\")"))
        assertTrue(ios.contains("nodeImage(\"sprout\")"))
        assertTrue(ios.contains("nodeImage(\"ripple\")"))
        assertTrue(ios.contains("nodeImage(\"sprout-muted\")"))
        assertTrue(ios.contains("case .progress:"))
        assertTrue(ios.contains("subdirectory: \"PackDetailAssets\""))
        // 两种状态都要有：进度环走 FacetedProgressRing 公共组件（盒 70 → 渲染外径 ≈ 60.3）
        assertTrue(android.contains("size = d(STUDY_RING_BOX)"))
        assertTrue(ios.contains("size: studyRingBox * scale"))
    }

    @Test
    fun lessonPickSheetAddsJumpBackInBelowTheWantToStudyCard() {
        val sheet = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ui/LessonPickSheet.kt").readText()
        val ios = repoFile("apps/ios/Qlutch/UI/LessonPickSheet.swift").readText()
        // 参数：resume / onResume
        assertTrue(sheet.contains("resume: List<StudyResumeItem> = emptyList(),"))
        assertTrue(sheet.contains("onResume: (StudyResumeItem) -> Unit = {},"))
        assertTrue(ios.contains("var resume: [StudyResumeItem] = []"))
        assertTrue(ios.contains("var onResume: (StudyResumeItem) -> Void = { _ in }"))
        // Android：我想学卡之后 = 继续学小标题 + 竖排公共卡片
        val jump = sheet.substringAfter("if (resume.isNotEmpty()) {").substringBefore("/** 附件 2 的来源 pop 弹框")
        assertTrue(jump.contains("Modifier.fillMaxWidth().padding(top = d(6f)),"))
        assertTrue(jump.contains("verticalArrangement = Arrangement.spacedBy(d(12f)),"))
        assertTrue(jump.contains("StudyResumeLogic.TITLE,"))
        assertTrue(jump.contains("style = publicText(17f * scale, qlutchInk(StudyInk), StudySemi, TextAlign.Start, 24f * scale),"))
        assertTrue(jump.contains("resume.forEach { item ->"))
        assertTrue(jump.contains("StudyResumeCard("))
        assertTrue(jump.contains("art = item.art,"))
        assertTrue(jump.contains("subtitle = item.subtitle,"))
        assertTrue(jump.contains("onClick = { onResume(item) },"))
        assertTrue(sheet.indexOf("StudyResumeCard(") > sheet.indexOf("onClick = { menuOpen = true }"))
        // iOS：同口径
        val iosJump = ios.substringAfter("private func jumpBackIn(scale: CGFloat)").substringBefore("private func goalCard(scale: CGFloat)")
        assertTrue(iosJump.contains("if !resume.isEmpty {"))
        assertTrue(iosJump.contains("VStack(alignment: .leading, spacing: 12 * scale)"))
        assertTrue(iosJump.contains("Text(StudyResumeLogic.title)"))
        assertTrue(iosJump.contains(".font(qlutchFont(\"NotoSansSC-SemiBold\", 17 * scale))"))
        assertTrue(ios.contains("jumpBackIn(scale: scale)"))
        assertTrue(iosJump.contains("ForEach(resume) { item in"))
        assertTrue(iosJump.contains("StudyResumeCard("))
        assertTrue(iosJump.contains("onResume(item)"))
        assertTrue(iosJump.contains(".padding(.top, 6 * scale)"))
        assertTrue(ios.indexOf("jumpBackIn(scale: scale)") > ios.indexOf("goalCard(scale: scale)\n"))
        // 空列表不显示模块
        assertTrue(sheet.contains("if (resume.isNotEmpty()) {"))
        assertTrue(ios.contains("if !resume.isEmpty {"))
    }

    @Test
    fun nextPointCardAndJumpBackInShareTheSameCardComponent() {
        val learn = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/LearnFlowSheet.kt").readText()
        val iosLearn = repoFile("apps/ios/Qlutch/Shell/LearnFlowSheet.swift").readText()
        val next = learn.substring(learn.indexOf("private fun NextPointCard"), learn.indexOf("private fun RepeatCard"))
        val iosNext = iosLearn.substring(iosLearn.indexOf("private struct NextPointCard"), iosLearn.indexOf("private struct RepeatCard"))
        // 继续学习弹框的「接着学」卡片改为调用公共组件（进度环类型 + 可选中态），不再自己画环/描边
        assertTrue(next.contains("StudyResumeCard("))
        assertTrue(next.contains("art = StudyArt.Ring(percent = item.progress ?: 0, showsLabel = item.progress != null),"))
        assertTrue(next.contains("selected = selected,"))
        assertTrue(next.contains("selectable = true,"))
        assertFalse(next.contains("FacetedProgressRing("))
        assertFalse(next.contains("RoundedCornerShape"))
        assertTrue(iosNext.contains("StudyResumeCard("))
        assertTrue(iosNext.contains("art: .ring(percent: item.progress ?? 0, showsLabel: item.progress != nil),"))
        assertTrue(iosNext.contains("selected: selected,"))
        assertTrue(iosNext.contains("selectable: true,"))
        assertFalse(iosNext.contains("FacetedProgressRing("))
    }

    @Test
    fun continueCardCarriesPackIdForResuming() {
        val rules = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeRules.kt").readText()
        assertTrue(rules.contains("    /** 来源知识包 id：选择课程弹框「继续学」卡片点击后据此打开对应知识包。 */\n    val packId: String = \"\","))
        assertTrue(rules.contains("private fun StudyContinueItem.toCard()"))
        assertTrue(rules.contains("pack_id"))
        assertTrue(rules.contains("kind = item_kind"))
        val iosRules = repoFile("apps/ios/Qlutch/Home/HomeRules.swift").readText()
        assertTrue(iosRules.contains("    /// 来源知识包 id：选择课程弹框「继续学」卡片点击后据此打开对应知识包。\n    var packId: String = \"\""))
        assertTrue(iosRules.contains("packId: $0.pack_id"))
        assertTrue(iosRules.contains("courseId:"))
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
