package cn.com.qlutch.app

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 登录会话：access 15 分钟 + refresh 30 天（刷新旋转）的落盘、自动刷新、启动直达首页、退出登录。
 * 结构断言锁关键接线；纯规则断言锁过期判定与 storageKey 稳定性（不依赖 Android Context）。
 */
class AuthSessionTest {
    @Test
    fun sessionRulesKeepStorageKeyStableAcrossRefreshRotation() {
        AuthSession.clear()
        assertFalse(AuthSession.hasSession())
        assertEquals("", AuthSession.storageKey())
        assertEquals("", AuthSession.bearerFor(""))
        // 首次登录：storageKey = 首枚 access token；bearerFor 透传。
        AuthSession.save("access-1", "refresh-1", 900, nowMs = 1_000_000L)
        assertTrue(AuthSession.hasSession())
        assertEquals("access-1", AuthSession.storageKey())
        assertEquals("access-1", AuthSession.bearerFor("access-1"))
        assertEquals(1_000_000L + 900_000L, AuthSession.expiresAtMs())
        // 刷新轮换：access/refresh 换新，storageKey 保持不变（本地存储 key：连胜/学校/头像）。
        AuthSession.save("access-2", "refresh-2", 900, nowMs = 2_000_000L)
        assertEquals("access-2", AuthSession.currentAccess())
        assertEquals("refresh-2", AuthSession.refreshToken())
        assertEquals("access-1", AuthSession.storageKey())
        // 页面层拿着旧的 storageKey 当 bearer：网络层自动换成当前 access。
        assertEquals("access-2", AuthSession.bearerFor("access-1"))
        assertEquals("", AuthSession.bearerFor(""))
        // 过期判定：到期前 60 秒即视为过期。
        assertFalse(AuthSession.isExpired(nowMs = 0L, expiresAtMs = 0L))
        assertFalse(AuthSession.isExpired(nowMs = 100_000L, expiresAtMs = 1_000_000L))
        assertTrue(AuthSession.isExpired(nowMs = 940_000L, expiresAtMs = 1_000_000L))
        assertTrue(AuthSession.isExpired(nowMs = 1_000_001L, expiresAtMs = 1_000_000L))
        // 退出/失效清空：显示名与存储 key 一并清掉。
        AuthSession.clear()
        assertFalse(AuthSession.hasSession())
        assertEquals("", AuthSession.storageKey())
        assertEquals("", AuthSession.currentAccess())
        assertEquals("", AuthSession.refreshToken())
    }

    @Test
    fun sessionSourcesWireRefreshIntoTheSharedHttpLayers() {
        val session = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/AuthSession.kt").readText()
        assertTrue(session.contains("private const val REFRESH_PATH = \"/v1/identity/session/refresh\""))
        assertTrue(session.contains("private const val REVOKE_PATH = \"/v1/identity/session/revoke\""))
        assertTrue(session.contains("parseSessionResponse(raw.text)"))
        assertTrue(session.contains("requestMethod = \"POST\""))
        assertTrue(session.contains("putString(KEY_STORAGE, storage)"))
        // 统一 HTTP：bearer 换成当前 access；401 AUTH_EXPIRED → refresh → 重试一次。
        val wire = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ApiWire.kt").readText()
        assertTrue(wire.contains("val effective = AuthSession.bearerFor(bearer)"))
        assertTrue(wire.contains("if (!isAuthExpired(first)) return first"))
        assertTrue(wire.contains("val fresh = AuthSession.refresh(effective)"))
        assertTrue(wire.contains("return if (AuthSession.hasSession()) null else first"))
        assertTrue(wire.contains("return wireOnce(baseUrl, method, path, fresh, body, idempotencyKey, timeoutMs) ?: first"))
        assertTrue(wire.contains("raw.status == 401 && parseApiProblem(raw.status, raw.text).code == \"AUTH_EXPIRED\""))
        // 其它 HTTP 层同样带会话：ShellRemote.http 走 wireRequest；PracticeRemote 刷新重试；RecordRemote/IdentityApi 换 bearer。
        val shell = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/ShellRemote.kt").readText()
        assertTrue(shell.contains("val raw = wireRequest(ApiConfig.BASE_URL, method, path, bearer, body, key) ?: return null"))
        val practice = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/PracticeRemote.kt").readText()
        assertTrue(practice.contains("val effective = cn.com.qlutch.app.AuthSession.bearerFor(bearer)"))
        assertTrue(practice.contains("val fresh = cn.com.qlutch.app.AuthSession.refresh(effective)"))
        assertTrue(practice.contains("return if (cn.com.qlutch.app.AuthSession.hasSession()) PracticeHttp(0, \"\") else first"))
        val record = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/RecordRemote.kt").readText()
        assertTrue(record.contains("bearer = cn.com.qlutch.app.AuthSession.bearerFor(bearer)"))
        val identity = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/flow/IdentityApi.kt").readText()
        assertTrue(identity.contains("Bearer \${cn.com.qlutch.app.AuthSession.bearerFor(bearer)}"))
        // 入口也在 ApiConfig.install 里读会话。
        assertTrue(repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ApiConfig.kt").readText().contains("AuthSession.install(context.applicationContext)"))
    }

    @Test
    fun sessionLifecyclePersistsOnLoginAndRoutesOnStartupExpiryAndLogout() {
        // 登录成功即落盘（access + refresh + expires_in）。
        val flow = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/flow/FlowActivity.kt").readText()
        assertTrue(flow.contains("cn.com.qlutch.app.AuthSession.save(\n                                        outcome.value.access_token,\n                                        outcome.value.refresh_token,\n                                        outcome.value.expires_in,\n                                    )"))
        // 启动页：有会话直接进 MainActivity（带 storageKey），否则 WelcomeActivity。
        val splash = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/splash/SplashActivity.kt").readText()
        assertTrue(splash.contains("if (cn.com.qlutch.app.AuthSession.hasSession()) {"))
        assertTrue(splash.contains("Intent(this, cn.com.qlutch.app.MainActivity::class.java)"))
        assertTrue(splash.contains(".putExtra(cn.com.qlutch.app.MainActivity.EXTRA_ACCESS, cn.com.qlutch.app.AuthSession.storageKey())"))
        assertTrue(splash.contains("Intent(this, WelcomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)"))
        // MainActivity：无 intent 额外 token 时回落到落盘会话；登录失效时清会话再回登录页；退出登录清会话回登录页。
        val main = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt").readText()
        assertTrue(main.contains("val accessToken = intent.getStringExtra(EXTRA_ACCESS).orEmpty().ifEmpty { cn.com.qlutch.app.AuthSession.storageKey() }"))
        val expired = main.substringAfter("val onAuthExpired: (String) -> Unit = { message ->").substringBefore("val openPack")
        assertTrue(expired.contains("cn.com.qlutch.app.AuthSession.clear()"))
        assertTrue(expired.contains("FlowActivity.intent(context, FlowLogic.PURPOSE_LOGIN)"))
        val logout = main.substringAfter("val onLogout: () -> Unit = {").substringBefore("val linked = PackLink.packId")
        assertTrue(logout.contains("cn.com.qlutch.app.AuthSession.logout()"))
        assertTrue(logout.contains("FlowActivity.intent(context, FlowLogic.PURPOSE_LOGIN)"))
        assertTrue(main.contains("onLogout = onLogout,"))
        // 我的→设置：退出登录行接真实登出（不再走 pending 占位）。
        val me = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/shell/MeHomePage.kt").readText()
        assertTrue(me.contains("MeRowData(icon = MeIcon.SignOut, title = \"退出登录\", onClick = onLogout)"))
        assertTrue(me.contains("onLogout: () -> Unit = {},"))
        assertFalse(me.contains("MeRowData(icon = MeIcon.SignOut, title = \"退出登录\", onClick = onPending)"))
        // iOS 同构：AuthSession + 启动路由 + 登录落盘 + 登出接线。
        val iosSession = repoFile("apps/ios/Qlutch/AuthSession.swift").readText()
        assertTrue(iosSession.contains("final class AuthSession: ObservableObject"))
        assertTrue(iosSession.contains("private let refreshPath = \"/v1/identity/session/refresh\""))
        assertTrue(iosSession.contains("private let revokePath = \"/v1/identity/session/revoke\""))
        assertTrue(iosSession.contains("sessionGeneration += 1"))
        val iosRoot = repoFile("apps/ios/Qlutch/ContentView.swift").readText()
        assertTrue(iosRoot.contains("if AuthSession.shared.hasSession {"))
        assertTrue(iosRoot.contains("SplashView { enterAfterSplash() }"))
        assertTrue(iosRoot.contains(".onReceive(AuthSession.shared.\$sessionGeneration.dropFirst())"))
        assertTrue(iosRoot.contains("onLogout: { AuthSession.shared.logout() }"))
        assertTrue(repoFile("apps/ios/Qlutch/Flow/FlowView.swift").readText().contains("AuthSession.shared.save(accessToken: session.access_token, refreshToken: session.refresh_token, expiresIn: TimeInterval(session.expires_in))"))
        assertTrue(repoFile("apps/ios/Qlutch/Shell/MeHomePage.swift").readText().contains("MeRowData(icon: .signOut, title: \"退出登录\", onClick: { onLogout() })"))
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
