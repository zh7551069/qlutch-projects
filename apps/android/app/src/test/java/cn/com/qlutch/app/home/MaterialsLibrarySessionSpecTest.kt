package cn.com.qlutch.app.home

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 学习材料页 / 魔法导入的所有请求必须接入登录会话（当前 access token + 401 AUTH_EXPIRED 刷新重试）。
 * 这些请求此前是裸 token 通道：页面层传递的 accessToken 是冷启动快照，服务端刷新轮换（dropTokens）
 * 会吊销旧 session，导致材料页在主流程正常的情况下永远 AUTH_EXPIRED →「加载失败」。
 */
class MaterialsLibrarySessionSpecTest {
    @Test
    fun androidLibraryRemoteUsesTheSessionBearerWithRefreshRetry() {
        val body = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsLibrary.kt")
            .readText().substringAfter("internal object MaterialsLibraryRemote")
        assertTrue(body.contains("val effective = cn.com.qlutch.app.AuthSession.bearerFor(token)"))
        assertTrue(body.contains("val first = once(method, path, effective, body)"))
        assertTrue(body.contains("cn.com.qlutch.app.parseApiProblem(first.first, first.second).code == \"AUTH_EXPIRED\""))
        assertTrue(body.contains("val fresh = cn.com.qlutch.app.AuthSession.refresh(effective)"))
        assertTrue(body.contains("private fun once(method: String, path: String, token: String, body: String?): Pair<Int, String>"))
    }

    @Test
    fun androidImportSubmitUsesTheSessionBearerWithRefreshRetryAndStableIdempotencyKey() {
        val body = repoFile("apps/android/app/src/main/java/cn/com/qlutch/app/home/MaterialsImportFlow.kt")
            .readText().substringAfter("private fun requestWithIdempotency")
        assertTrue(body.contains("val effective = cn.com.qlutch.app.AuthSession.bearerFor(token)"))
        assertTrue(body.contains("cn.com.qlutch.app.parseApiProblem(first.first, first.second).code == \"AUTH_EXPIRED\""))
        assertTrue(body.contains("val fresh = cn.com.qlutch.app.AuthSession.refresh(effective)"))
        // 幂等键在外层生成一次，刷新重试沿用同一把。
        assertTrue(body.contains("val key = UUID.randomUUID().toString()"))
        assertTrue(body.contains("private fun importOnce(method: String, path: String, token: String, body: String, key: String)"))
    }

    @Test
    fun iosLibraryRemoteUsesTheSessionBearerWithRefreshRetry() {
        val body = repoFile("apps/ios/Qlutch/Home/MaterialsLibrary.swift")
            .readText().substringAfter("enum MaterialsLibraryRemote")
        assertTrue(body.contains("let effective = await AuthSession.shared.validBearer(token)"))
        assertTrue(body.contains("AuthSession.shared.refresh(stale: effective)"))
        assertTrue(body.contains("private static func once(_ method: String, _ path: String, token: String, body: [String: Any]?)"))
    }

    @Test
    fun iosImportSubmitUsesTheSessionBearerWithRefreshRetryAndStableIdempotencyKey() {
        val body = repoFile("apps/ios/Qlutch/Home/MaterialsImportFlow.swift")
            .readText().substringAfter("func startImportJob")
        assertTrue(body.contains("let effective = await AuthSession.shared.validBearer(token)"))
        assertTrue(body.contains("AuthSession.shared.refresh(stale: effective)"))
        assertTrue(body.contains("let key = UUID().uuidString"))
        assertTrue(body.contains("private func importJobOnce(_ url: URL, token: String, payload: Data?, key: String)"))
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
