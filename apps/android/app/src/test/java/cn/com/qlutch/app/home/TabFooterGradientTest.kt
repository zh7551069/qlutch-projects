package cn.com.qlutch.app.home

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 底部 tab 的渐变背景（与顶部 header 反向：上透明 → 下页面底色），让滚到悬空 tab 下方的内容渐隐，不再割裂。
 */
class TabFooterGradientTest {
    @Test
    fun footerHasAReversedGradientBackdropMatchingTheTabPageColor() {
        assertEquals(32f, TabBarSpec.FOOTER_FADE, 0.001f)

        val activity = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt").readText()
        val footer = activity.substring(activity.indexOf("private fun BoxScope.TabFooter("))
        val fn = footer
        // 首页 #F2F5F7（QlutchTone.page），其余 tab 与各自页面同底色（ShellTone.page）
        assertTrue(fn.contains("val page = if (selected == 0) QlutchTone.page else ShellTone.page"))
        assertTrue(fn.contains("val fade = px(TabBarSpec.FOOTER_FADE)"))
        assertTrue(fn.contains("val total = fade + px(TabBarSpec.frameHeight) + bottomInset"))
        // 竖向渐变：顶部透明 → 在 fade 区结束处到达页面底色（此后保持实色，覆盖 tab 岛区域与底部安全区）
        assertTrue(fn.contains("Brush.verticalGradient("))
        assertTrue(fn.contains("0f to page.copy(alpha = 0f),"))
        assertTrue(fn.contains("(fade / total).coerceIn(0f, 0.95f) to page,"))
        assertTrue(fn.contains("1f to page,"))
        assertTrue(fn.contains(".height(total)"))
        // 渐隐层是外层背景，tab 岛（圆角白底与选中下划线）在其之上
        assertTrue(fn.indexOf("Brush.verticalGradient(") < fn.indexOf("TabCenterBump(contentWidth"))
        assertTrue(activity.contains("import androidx.compose.ui.graphics.Brush"))
        assertTrue(activity.contains("import cn.com.qlutch.app.ui.QlutchTone"))
        assertTrue(activity.contains("import cn.com.qlutch.app.shell.ShellTone"))

        val ios = repoFile("apps/ios/Qlutch/ContentView.swift").readText()
        assertTrue(ios.contains("static let footerFade: CGFloat = 32"))
        val tabFooter = ios.substringAfter("private var tabFooter: some View {").substringBefore("struct HomeTabIcon")
        assertTrue(tabFooter.contains("let page = tab == .home ? QlutchTone.page : ShellTone.page"))
        assertTrue(tabFooter.contains("let fade = px(TabBarMetrics.footerFade)"))
        assertTrue(tabFooter.contains("let solidStop = fade / max(fade + frameH + tabSafeBottom, 1)"))
        assertTrue(tabFooter.contains(".init(color: page.opacity(0), location: 0),"))
        assertTrue(tabFooter.contains(".init(color: page, location: min(max(solidStop, 0), 0.95)),"))
        assertTrue(tabFooter.contains(".init(color: page, location: 1),"))
        assertTrue(tabFooter.contains(".frame(height: fade + frameH + tabSafeBottom)"))
        assertTrue(tabFooter.contains(".allowsHitTesting(false)"))
        assertTrue(tabFooter.indexOf("LinearGradient(") < tabFooter.indexOf("TabCenterBump("))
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
