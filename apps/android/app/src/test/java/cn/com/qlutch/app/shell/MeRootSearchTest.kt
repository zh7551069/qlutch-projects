package cn.com.qlutch.app.shell

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 我的首页顶部搜索态：与知识包首页顶部搜索同一套公共组件（ShellSearchField → SearchCapsule + 取消 + ShellKeyboard），过滤「知识包」tab。 */
class MeRootSearchTest {
    @Test
    fun meRootSearchMirrorsPackHomeSearchWithPublicComponents() {
        val kt = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeHomePage.kt").readText()
        val packKt = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/PackHomePage.kt").readText()
        val shellKt = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShellChrome.kt").readText()
        val swift = repoFile("apps/ios/Qlutch/Shell/MeHomePage.swift").readText()
        val packSwift = repoFile("apps/ios/Qlutch/Shell/PackHomePage.swift").readText()
        val shellSwift = repoFile("apps/ios/Qlutch/Shell/ShellChrome.swift").readText()
        // 公共组件：ShellSearchField（→ 公共 SearchCapsule）+「取消」+ 底部公共 ShellKeyboard，与知识包首页搜索同一套。
        assertTrue(shellKt.contains("SearchCapsule("))
        assertTrue(shellSwift.contains("SearchCapsule("))
        assertTrue(packKt.contains("ShellSearchField(query, \"搜索我的知识包…\""))
        assertTrue(kt.contains("ShellSearchField(query, \"搜索我的知识包…\", onSearchQuery, submitState = true)"))
        assertTrue(kt.contains("ShellKeyboard("))
        assertTrue(packKt.contains("ShellKeyboard("))
        assertTrue(kt.contains("\"取消\""))
        assertTrue(packKt.contains("\"取消\""))
        assertTrue(packSwift.contains("ShellSearchField(placeholder: \"搜索我的知识包…\", text: \$query, submitState: true)"))
        assertTrue(swift.contains("ShellSearchField(placeholder: \"搜索我的知识包…\", text: \$searchQuery, submitState: true)"))
        assertTrue(swift.contains("ShellKeyboard("))
        assertTrue(packSwift.contains("ShellKeyboard("))
        assertTrue(swift.contains("\"取消\""))
        // 入口：顶部右侧搜索圆钮 → 打开搜索态并切到「知识包」tab；切到其它 tab 自动关闭搜索。
        assertTrue(kt.contains("MeCircleIcon(CircleIconKind.Search, \"查找\", contentWidthDp, onSearch)"))
        assertTrue(kt.contains("tab = MeTab.Packs"))
        assertTrue(kt.contains("if (next != MeTab.Packs) {"))
        // iOS 顶栏的搜索圆钮在 rootTopBar 内（固定顶栏）：点按 → 切「知识包」tab 并进入搜索态。
        assertTrue(swift.contains("CircleIconButton(showEdge: DarkModeCenter.shared.active, action: {\n                        tab = .packs\n                        searchQuery = \"\"\n                        searchOn = true\n                        searchKeyboard = true\n                    }) { ChatHeaderAlignedCircleMark(kind: .Search) }"))
        assertTrue(swift.contains("tab = .packs"))
        assertTrue(swift.contains("if next != .packs {"))
        // 过滤：知识包列表按标题实时过滤（忽略大小写），与知识包首页搜索一致。
        assertTrue(kt.contains("if (filtering && !pack.title.contains(query, ignoreCase = true)) return@forEachIndexed"))
        assertTrue(swift.contains("!searchOn || \$0.element.title.localizedCaseInsensitiveContains(searchQuery)"))
        // 键盘弹出时隐藏 dock，键盘完整可见（Android / iOS）。
        assertTrue(kt.contains("(place == MePlace.Root && searchOn && searchKeyboard)"))
        assertTrue(swift.contains("(place == .root && searchOn && searchKeyboard)"))
        assertFalse(kt.contains("MeSearchField(query, \"搜索我的知识包"))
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
