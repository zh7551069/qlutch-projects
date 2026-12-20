package cn.com.qlutch.app.ui

import cn.com.qlutch.app.home.HomeRules
import cn.com.qlutch.app.home.HomeV1Cache
import cn.com.qlutch.app.shell.ShellAccount
import cn.com.qlutch.app.shell.ShellCache
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * tab 首屏进程内缓存：骨架屏只在首次（无缓存）加载时出现；
 * 切 tab 回来先从缓存同步回填内容（不同账号互不可见），同时照常发请求在后台静态刷新，刷新失败不冲掉已有缓存。
 */
class TabCacheTest {
    @Test
    fun homeCacheOnlyServesTheSameAccount() {
        val presentation = HomeRules.unavailable()
        assertNull(HomeV1Cache.peek(""))
        assertNull(HomeV1Cache.peek("tok-a"))
        HomeV1Cache.store("tok-a", presentation, emptyList())
        val hit = HomeV1Cache.peek("tok-a")
        assertNotNull(hit)
        assertEquals(presentation, hit?.first)
        assertEquals(0, hit?.second?.size)
        // 切换账号后旧缓存不可见
        assertNull(HomeV1Cache.peek("tok-b"))
        // 空 token 不写缓存，也不影响已有账号的缓存
        HomeV1Cache.store("", presentation, emptyList())
        assertNotNull(HomeV1Cache.peek("tok-a"))
        assertNull(HomeV1Cache.peek(""))
    }

    @Test
    fun shellCacheKeepsExistingAccountAndHidesOtherAccounts() {
        ShellCache.storeAccount("tok-a", ShellAccount(100L, "user-1", "小测", "lion", "18-24", "zh-Hans", "+86"))
        val first = ShellCache.accountFor("tok-a")
        assertEquals("小测", first?.nickname)
        assertEquals(100L, first?.coins)
        assertNull(ShellCache.accountFor("tok-b"))

        // 刷新遇到传输失败（空壳）不覆盖已有内容
        val kept = ShellCache.storeAccount("tok-a", ShellAccount.empty())
        assertEquals("小测", kept.nickname)
        assertEquals(100L, ShellCache.accountFor("tok-a")?.coins)

        // 失效结果不写缓存，仍返回已有内容
        val expired = ShellAccount.empty().copy(authMessage = "登录已失效")
        val stillKept = ShellCache.storeAccount("tok-a", expired)
        assertEquals("小测", stillKept.nickname)
        assertEquals("小测", ShellCache.accountFor("tok-a")?.nickname)

        // 首次加载就失败（无旧缓存）：空壳也写入，之后切回来不再弹骨架屏
        ShellCache.storeAccount("tok-c", ShellAccount.empty())
        assertEquals("", ShellCache.accountFor("tok-c")?.nickname)

        // 切换账号后旧账号缓存不可见
        ShellCache.storeAccount("tok-b", ShellAccount(5L, "user-2", "另一个人", null, "", "", ""))
        assertNull(ShellCache.accountFor("tok-a"))
        assertEquals("另一个人", ShellCache.accountFor("tok-b")?.nickname)
    }

    @Test
    fun bothPlatformsFeedCacheIntoPagesAndRefreshSilently() {
        val homeCache = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Cache.kt").readText()
        assertTrue(homeCache.contains("internal object HomeV1Cache"))
        assertTrue(homeCache.contains("fun peek(accessToken: String)"))
        assertTrue(homeCache.contains("if (accessToken.isEmpty() || token != accessToken) return null"))
        assertTrue(homeCache.contains("fun store(accessToken: String, presentation: HomePresentation, packs: List<KnownPack>)"))
        val home = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt").readText()
        assertTrue(home.contains("var initialLoading by remember { mutableStateOf(cachedHome == null) }"))
        assertTrue(home.contains("HomeV1Cache.store(accessToken, next.presentation, next.packs)"))
        // 刷新失败：已有内容不动，仅首次加载时落到不可用占位
        assertTrue(home.contains("is HomeV1Fetch.Down -> {\n                        // 刷新失败：已有内容（缓存或刚展示的数据）不动；仅首次加载时落到不可用占位，并存下结果避免下次进入又弹骨架。\n                        if (initialLoading) {"))

        val shellCache = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShellCache.kt").readText()
        assertTrue(shellCache.contains("internal object ShellCache"))
        assertTrue(shellCache.contains("fun accountFor(accessToken: String)"))
        assertTrue(shellCache.contains("fun storeAccount(accessToken: String, next: ShellAccount): ShellAccount"))
        assertTrue(shellCache.contains("if (next.authMessage != null) return existing ?: next"))
        assertTrue(shellCache.contains("if (next.isEmptyShell() && existing != null) return existing"))
        assertTrue(shellCache.contains("fun packsFor(accessToken: String)"))
        assertTrue(shellCache.contains("fun storePacks(accessToken: String, snapshot: PackCache)"))
        val live = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/LiveHomePage.kt").readText()
        assertTrue(live.contains("val applied = ShellCache.storeAccount(accessToken, account)"))
        val me = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeHomePage.kt").readText()
        assertTrue(me.contains("val applied = ShellCache.storeAccount(accessToken, next)"))
        val pack = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/PackHomePage.kt").readText()
        assertTrue(pack.contains("if (loaded.first.ok && levelId.isEmpty() && subjectId.isEmpty() && schoolId.isEmpty()) {\n                ShellCache.storePacks(accessToken, PackCache(mine, publicRows, officialRows, filters))\n            }"))

        val iosHomeCache = repoFile("apps/ios/Qlutch/Home/HomeV1Cache.swift").readText()
        assertTrue(iosHomeCache.contains("final class HomeV1Cache: @unchecked Sendable"))
        assertTrue(iosHomeCache.contains("func peek(_ accessToken: String) -> (presentation: HomePresentation, packs: [KnownPack])?"))
        assertTrue(iosHomeCache.contains("guard !accessToken.isEmpty, token == accessToken, let cached = presentation else { return nil }"))
        val iosHome = repoFile("apps/ios/Qlutch/Home/HomeV1Screen.swift").readText()
        assertTrue(iosHome.contains("let cached = HomeV1Cache.shared.peek(accessToken)"))
        assertTrue(iosHome.contains("_initialLoading = State(initialValue: cached == nil)"))
        assertTrue(iosHome.contains("HomeV1Cache.shared.store(accessToken, presentation: next, packs: packs)"))
        assertTrue(iosHome.contains("} else if initialLoading {"))

        val iosShellCache = repoFile("apps/ios/Qlutch/Shell/ShellCache.swift").readText()
        assertTrue(iosShellCache.contains("final class ShellCache: @unchecked Sendable"))
        assertTrue(iosShellCache.contains("func account(for accessToken: String) -> ShellAccount?"))
        assertTrue(iosShellCache.contains("func storeAccount(_ accessToken: String, _ next: ShellAccount) -> ShellAccount"))
        assertTrue(iosShellCache.contains("if next.isEmptyShell, let existing = account { return existing }"))
        assertTrue(iosShellCache.contains("func packs(for accessToken: String) -> PackCache?"))
        assertTrue(iosShellCache.contains("func storePacks(_ accessToken: String, _ snapshot: PackCache)"))
        val iosLive = repoFile("apps/ios/Qlutch/Shell/LiveHomePage.swift").readText()
        assertTrue(iosLive.contains("_loaded = State(initialValue: cached != nil)"))
        assertTrue(iosLive.contains("let applied = ShellCache.shared.storeAccount(accessToken, account)"))
        val iosMe = repoFile("apps/ios/Qlutch/Shell/MeHomePage.swift").readText()
        assertTrue(iosMe.contains("_account = State(initialValue: cached ?? .empty)"))
        assertTrue(iosMe.contains("_accountLoaded = State(initialValue: cached != nil)"))
        assertTrue(iosMe.contains("let applied = ShellCache.shared.storeAccount(accessToken, next)"))
        val iosPack = repoFile("apps/ios/Qlutch/Shell/PackHomePage.swift").readText()
        assertTrue(iosPack.contains("_initialLoading = State(initialValue: cached == nil)"))
        assertTrue(iosPack.contains("if mine.ok && levelId.isEmpty && subjectId.isEmpty && schoolId.isEmpty {"))
        assertTrue(iosPack.contains("ShellCache.shared.storePacks(accessToken, PackCache(mine: loadedMine, publicRows: publicRows, officialRows: officialRows, filters: filters))"))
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
