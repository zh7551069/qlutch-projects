package cn.com.qlutch.app

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 「已登录状态只有手动退出登录或登录超时（refresh 被服务端拒绝）才回注册登录页」：
 * 1) 系统返回/侧滑不会把已登录用户带回登录页（登录成功/超时/登出后的页面栈都只留主界面，见 FlowActivity / WelcomeActivity / MainActivity）；
 * 2) refresh 仅网络传输失败时保留会话、按网络异常处理，不清会话也不跳登录页（Android wireRequest / PracticeRemote，iOS AuthSession）。
 */
class LoginEntryGuardTest {
    @Test
    fun refreshOnlyClearsTheSessionWhenRejectedOrNoRefreshToken() {
        val session = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/AuthSession.kt").readText()
        val refresh = session.substringAfter("fun refresh(stale: String): String? {").substringBefore("fun logout()")
        // 传输失败：postJson 返回 null 直接 return null，不清会话（会话保留，由调用方按网络异常处理）
        assertTrue(refresh.contains("val raw = postJson(REFRESH_PATH, JSONObject().put(\"refresh_token\", rt).toString(), \"\") ?: return null"))
        // 仅两类情况清会话：没有 refresh_token 可换；服务端 400/401/403 拒绝 refresh
        assertEquals(2, Regex("clear\\(\\)").findAll(refresh).count())
        assertTrue(refresh.contains("if (rt.isEmpty()) {\n                clear()\n                return null\n            }"))
        assertTrue(refresh.contains("if (raw.status == 400 || raw.status == 401 || raw.status == 403) clear()"))
        assertTrue(refresh.contains("if (raw.status == 200) {"))
    }

    @Test
    fun onlyLogoutOrRejectedRefreshCanLeaveTheLoggedInShell() {
        // Android：只有 refresh 被服务端拒绝（会话已清）才把原 401 交回调用方触发 onAuthExpired；传输失败返回 null 当网络异常。
        val wire = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/ApiWire.kt").readText()
        assertTrue(wire.contains("val fresh = AuthSession.refresh(effective)"))
        assertTrue(wire.contains("return if (AuthSession.hasSession()) null else first"))
        val session = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/AuthSession.kt").readText()
        assertTrue(session.contains("if (raw.status == 400 || raw.status == 401 || raw.status == 403) clear()"))
        assertTrue(session.contains("val raw = postJson(REFRESH_PATH, JSONObject().put(\"refresh_token\", rt).toString(), \"\") ?: return null"))
        val practice = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/PracticeRemote.kt").readText()
        assertTrue(practice.contains("return if (cn.com.qlutch.app.AuthSession.hasSession()) PracticeHttp(0, \"\") else first"))

        // Android 页面栈：登录成功 FlowActivity 自退；退出登录 / 登录失效用 NEW_TASK|CLEAR_TASK 清栈；欢迎页进流程后自退。
        val flow = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/flow/FlowActivity.kt").readText()
        assertTrue(flow.contains("startActivity(Intent(this, MainActivity::class.java).putExtra(MainActivity.EXTRA_ACCESS, token))\n                    finish()"))
        val main = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt").readText()
        assertEquals(2, Regex("FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK").findAll(main).count())
        assertTrue(main.contains("cn.com.qlutch.app.AuthSession.logout()"))
        assertEquals(1, Regex("cn.com.qlutch.app.AuthSession.clear\\(\\)").findAll(main).count())
        val welcome = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/welcome/WelcomeActivity.kt").readText()
        assertTrue(welcome.contains("startActivity(FlowActivity.intent(this, FlowLogic.PURPOSE_REGISTER))\n                    // 进注册/登录流程后欢迎页出栈：登录成功回首页后按返回不会再落回欢迎页。\n                    finish()"))
        assertTrue(welcome.contains("startActivity(FlowActivity.intent(this, FlowLogic.PURPOSE_LOGIN))\n                    finish()"))

        // iOS：sessionGeneration 只在 clearAndNotify（refresh 被 400/401/403 拒绝 或 logout）里自增；传输失败不清会话不通知。
        val iosSession = repoFile("apps/ios/Qlutch/AuthSession.swift").readText()
        assertEquals(3, Regex("clearAndNotify\\(\\)").findAll(iosSession).count())
        assertTrue(iosSession.contains("if status == 400 || status == 401 || status == 403 {\n                clearAndNotify()\n            }"))
        assertTrue(iosSession.contains("} catch {\n            return nil\n        }"))
        val iosRoot = repoFile("apps/ios/Qlutch/ContentView.swift").readText()
        assertTrue(iosRoot.contains(".onReceive(AuthSession.shared.\$sessionGeneration.dropFirst()) { _ in"))
        assertTrue(iosRoot.contains("guard phase == \"home\" else { return }\n            accessToken = \"\"\n            purpose = FlowLogic.purposeLogin\n            phase = \"flow\""))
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
