package cn.com.qlutch.app.shell

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 我的首页固定顶栏（参考附件 4d1edb02）：滚动遮挡头像时昵称 ↔ 小头像+昵称 淡入淡出；FAB「+」尺寸校准。 */
class MeCompactHeaderTest {
    @Test
    fun compactAlphaCrossfadesWhenTheHeaderCoversTheAvatar() {
        val avatarTop = 61.5f // 顶栏占位 48 + 头像上间距 13.5
        val barBottom = 48f
        val fade = MeCompactHeader.FADE_RANGE_DP
        assertEquals(16f, fade, 0f)
        // 未滚动 / 头像尚未被顶栏遮挡：纯昵称（0）。
        assertEquals(0f, MeCompactHeader.alpha(0f, avatarTop, barBottom, fade), 0.0001f)
        assertEquals(0f, MeCompactHeader.alpha(13.5f, avatarTop, barBottom, fade), 0.0001f)
        // 头像被遮挡后 16dp 区间线性淡入到小头像+昵称（1）。
        assertEquals(0.5f, MeCompactHeader.alpha(13.5f + 8f, avatarTop, barBottom, fade), 0.0001f)
        assertEquals(1f, MeCompactHeader.alpha(13.5f + 16f, avatarTop, barBottom, fade), 0.0001f)
        assertEquals(1f, MeCompactHeader.alpha(400f, avatarTop, barBottom, fade), 0.0001f)
        // 滑回露出头像：回到 0（恢复）。
        assertEquals(0f, MeCompactHeader.alpha(0f, avatarTop, barBottom, fade), 0.0001f)
        // 退化区间（0）时按阈值硬切。
        assertEquals(0f, MeCompactHeader.alpha(13f, avatarTop, barBottom, 0f), 0f)
        assertEquals(1f, MeCompactHeader.alpha(14f, avatarTop, barBottom, 0f), 0f)
    }

    @Test
    fun rootHeaderIsFixedWithGradientAndCrossfadesBothPlatforms() {
        val kt = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeHomePage.kt").readText()
        val swift = repoFile("apps/ios/Qlutch/Shell/MeHomePage.swift").readText()
        val rulesKt = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeHomeRules.kt").readText()
        val rulesSwift = repoFile("apps/ios/Qlutch/Shell/MeHomeRules.swift").readText()
        assertTrue(rulesKt.contains("internal object MeCompactHeader"))
        assertTrue(rulesSwift.contains("enum MeCompactHeader"))
        // Android：固定顶栏叠在页面根部（仅 Root），底色渐变 transparent；按 pageScroll.value 算 alpha。
        assertTrue(kt.contains("val pageScroll = rememberScrollState()"))
        assertTrue(kt.contains(".verticalScroll(pageScroll)"))
        assertTrue(kt.contains("if (place == MePlace.Root) {\n                Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding()) {"))
        assertTrue(kt.contains("scrollPx = pageScroll.value"))
        assertTrue(kt.contains("val compact = MeCompactHeader.alpha(scrollPx.toFloat(), avatarTopPx, barBottomPx, fadeRangePx)"))
        assertTrue(kt.contains(".background(Brush.verticalGradient(listOf(ShellTone.page, ShellTone.page.copy(alpha = 0f))))"))
        assertTrue(kt.contains("modifier = Modifier.graphicsLayer { alpha = 1f - compact }"))
        assertTrue(kt.contains("Modifier.graphicsLayer { alpha = compact }"))
        assertTrue(kt.contains("ZooFace(face, Modifier.requiredSize(px(36f)).clip(CircleShape))"))
        // Header 仅保留同高占位：普通态 48、搜索态 60。
        assertTrue(kt.contains("Spacer(Modifier.height(px(if (searching) 60f else MeDynamicSpec.nickTopDp + MeDynamicSpec.iconButtonDp.toFloat())))"))
        // iOS：onScrollGeometryChange 更新 rootScrollY；rootTopBar 叠在 ZStack 顶部；交叉淡入淡出 + 36 小头像。
        assertTrue(swift.contains("@State private var rootScrollY: CGFloat = 0"))
        assertTrue(swift.contains(".onScrollGeometryChange(for: CGFloat.self)"))
        assertTrue(swift.contains("if place == .root {\n                VStack(spacing: 0) {\n                    rootTopBar"))
        assertTrue(swift.contains("let compact = MeCompactHeader.alpha("))
        assertTrue(swift.contains(".opacity(Double(1 - compact))"))
        assertTrue(swift.contains(".opacity(Double(compact))"))
        assertTrue(swift.contains("ZooFaceImage(slug: account.avatarSlug)\n                                .frame(width: MeCompactHeader.avatarSide, height: MeCompactHeader.avatarSide)"))
        assertTrue(swift.contains("Spacer().frame(height: searchOn ? 60 : 48)"))
        assertTrue(swift.contains("LinearGradient(colors: [ShellTone.page, ShellTone.page.opacity(0)], startPoint: .top, endPoint: .bottom)"))
        assertFalse(swift.contains("MeHeader(\n                    account: account,\n                    schoolLine: MeHomeRules.headerSchoolLine(school: schoolName, grade: grade, age: account.age),\n                    onNotice:"))
    }

    @Test
    fun pageFabPlusMatchesTheAttachmentProportion() {
        // 附件实测：圆 Ø64，内部「+」ink 24（占圆 37.5%）、笔画 2.8、圆头（原 28sp 字形 ink 仅约 13.5 = 22%）。
        assertEquals(64f, PageFabSpec.DIAMETER, 0f)
        assertEquals(24f, PageFabSpec.PLUS_INK, 0f)
        assertEquals(2.8f, PageFabSpec.PLUS_STROKE, 0f)
        assertEquals(0.375f, PageFabSpec.PLUS_INK / PageFabSpec.DIAMETER, 0.001f)
        val chrome = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShellChrome.kt").readText()
        val fab = chrome.substring(chrome.indexOf("internal fun PageFab("), chrome.indexOf("internal fun SectionLabel("))
        assertFalse(fab.contains("fontSize = 28.sp"))
        assertTrue(fab.contains("Canvas(Modifier.size(PageFabSpec.PLUS_INK.dp))"))
        assertTrue(fab.contains("val stroke = PageFabSpec.PLUS_STROKE.dp.toPx()"))
        assertTrue(fab.contains("val half = (size.minDimension - stroke) / 2f"))
        assertTrue(fab.contains("cap = StrokeCap.Round"))
        val swiftChrome = repoFile("apps/ios/Qlutch/Shell/ShellChrome.swift").readText()
        assertTrue(swiftChrome.contains("enum PageFabSpec {"))
        assertTrue(swiftChrome.contains("static let diameter: CGFloat = 64"))
        assertTrue(swiftChrome.contains("static let plusInk: CGFloat = 24"))
        assertTrue(swiftChrome.contains("static let plusStroke: CGFloat = 2.8"))
        assertTrue(swiftChrome.contains("PageFabPlus()\n                    .stroke(Color.white, style: StrokeStyle(lineWidth: PageFabSpec.plusStroke, lineCap: .round))"))
        assertTrue(swiftChrome.contains(".frame(width: PageFabSpec.plusInk - PageFabSpec.plusStroke, height: PageFabSpec.plusInk - PageFabSpec.plusStroke)"))
        assertFalse(swiftChrome.substring(swiftChrome.indexOf("struct PageFab: View")).contains("Text(\"+\")"))
    }

    private fun repoFile(relative: String): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(6) {
            val candidate = File(dir, relative)
            if (candidate.exists()) return candidate
            dir = dir.parentFile ?: return candidate
        }
        error("missing $relative")
    }
}
