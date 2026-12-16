package cn.com.qlutch.app

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

/**
 * 登录会话（A1 身份契约）：access token 15 分钟、refresh token 30 天（刷新时旋转，旧的作废）。
 *
 * - 持久化在 SharedPreferences（`qlutch.session`）：关掉 App 再打开时仍可判定「已登录」直接进首页；
 * - [storageKey] 是本次登录的「首枚 access token」，页面层一路传的 accessToken 字符串就是它——
 *   SavedSchool / SavedStreak / SavedMeAvatar 等本地存储都用它作 key，刷新轮换令牌后 key 不变；
 * - [bearerFor] 给网络层用：只要调用方传了 bearer（非空），实际 Authorization 一律换成当前有效的 access token
 *   （刷新之后调用方手里的旧字符串仍然能用）；
 * - [refresh]：用 refresh_token 单飞换新的一对令牌（POST /v1/identity/session/refresh）；
 *   refresh 被服务端拒绝（400/401）→ 清空会话返回 null；传输失败保留会话返回 null；
 * - [logout]：本地立即清空，再后台尽力调用 POST /v1/identity/session/revoke（Bearer access + refresh_token）。
 */
internal object AuthSession {
    private const val PREF = "qlutch.session"
    private const val KEY_ACCESS = "access_token"
    private const val KEY_REFRESH = "refresh_token"
    private const val KEY_EXPIRES_AT = "expires_at_ms"
    private const val KEY_STORAGE = "storage_key"
    private const val REFRESH_PATH = "/v1/identity/session/refresh"
    private const val REVOKE_PATH = "/v1/identity/session/revoke"

    /** 到期前 60 秒即视为过期。 */
    const val SKEW_MS = 60_000L

    private val lock = Any()

    @Volatile private var prefs: SharedPreferences? = null
    @Volatile private var access = ""
    @Volatile private var refreshToken = ""
    @Volatile private var expiresAtMs = 0L
    @Volatile private var storage = ""

    /** 由 ApiConfig.install 在入口处调用：只读一次落盘的会话。 */
    fun install(context: Context) {
        synchronized(lock) {
            if (prefs != null) return
            val p = context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            prefs = p
            access = p.getString(KEY_ACCESS, "").orEmpty()
            refreshToken = p.getString(KEY_REFRESH, "").orEmpty()
            expiresAtMs = p.getLong(KEY_EXPIRES_AT, 0L)
            storage = p.getString(KEY_STORAGE, "").orEmpty().ifEmpty { access }
        }
    }

    fun hasSession(): Boolean = access.isNotEmpty() || refreshToken.isNotEmpty()

    fun storageKey(): String = storage.ifEmpty { access }

    fun currentAccess(): String = access

    fun refreshToken(): String = refreshToken

    fun expiresAtMs(): Long = expiresAtMs

    /** 纯函数：access token 是否已到（或临近）过期。 */
    fun isExpired(nowMs: Long, expiresAtMs: Long, skewMs: Long = SKEW_MS): Boolean =
        expiresAtMs > 0L && nowMs + skewMs >= expiresAtMs

    /** 登录 / 刷新成功：保存新的一对令牌。storageKey 在首次登录时固定，之后刷新轮换保持不变。 */
    fun save(accessToken: String, refresh: String, expiresInSeconds: Long, nowMs: Long = System.currentTimeMillis()) {
        if (accessToken.isEmpty()) return
        synchronized(lock) {
            access = accessToken
            refreshToken = refresh
            expiresAtMs = nowMs + expiresInSeconds.coerceAtLeast(0L) * 1000L
            if (storage.isEmpty()) storage = accessToken
            persist()
        }
    }

    fun clear() {
        synchronized(lock) {
            access = ""
            refreshToken = ""
            expiresAtMs = 0L
            storage = ""
            prefs?.edit()
                ?.remove(KEY_ACCESS)
                ?.remove(KEY_REFRESH)
                ?.remove(KEY_EXPIRES_AT)
                ?.remove(KEY_STORAGE)
                ?.apply()
        }
    }

    /** 网络层用：调用方传入的 bearer 非空时，换成当前有效的 access token（刷新后调用方手里可能还是旧值）。 */
    fun bearerFor(passed: String): String {
        if (passed.isEmpty()) return ""
        return access.ifEmpty { passed }
    }

    /**
     * 用 refresh_token 换新的一对令牌（单飞）。返回新的 access token；失败返回 null。
     * - 已有别的请求刚刷新过（当前 access 与 [stale] 不同）：直接返回当前 access；
     * - 服务端 400/401 拒绝 refresh：清空会话（随后原请求的 AUTH_EXPIRED 会走「登录已失效」回登录页）；
     * - 没有 refresh_token 可换：会话已不可用，同样清空；
     * - 传输失败：保留会话，只返回 null。
     */
    fun refresh(stale: String): String? {
        synchronized(lock) {
            val current = access
            if (current.isNotEmpty() && current != stale) return current
            val rt = refreshToken
            if (rt.isEmpty()) {
                clear()
                return null
            }
            val raw = postJson(REFRESH_PATH, JSONObject().put("refresh_token", rt).toString(), "") ?: return null
            if (raw.status == 200) {
                val session = runCatching { dev.qlutch.contract.parseSessionResponse(raw.text) }.getOrNull() ?: return null
                save(session.access_token, session.refresh_token, session.expires_in)
                return access
            }
            if (raw.status == 400 || raw.status == 401 || raw.status == 403) clear()
            return null
        }
    }

    /** 退出登录：本地立即清空；revoke 放后台尽力而为，失败不影响本地退出。 */
    fun logout() {
        val oldAccess: String
        val oldRefresh: String
        synchronized(lock) {
            oldAccess = access
            oldRefresh = refreshToken
            clear()
        }
        if (oldAccess.isEmpty() && oldRefresh.isEmpty()) return
        val body = JSONObject().put("refresh_token", oldRefresh).toString()
        Thread { postJson(REVOKE_PATH, body, oldAccess) }.start()
    }

    private fun persist() {
        prefs?.edit()
            ?.putString(KEY_ACCESS, access)
            ?.putString(KEY_REFRESH, refreshToken)
            ?.putLong(KEY_EXPIRES_AT, expiresAtMs)
            ?.putString(KEY_STORAGE, storage)
            ?.apply()
    }

    /** 会话接口直连（不走 wireRequest，避免刷新/登出与拦截逻辑递归）。 */
    private fun postJson(path: String, body: String, bearer: String): WireResponse? {
        val base = runCatching { ApiConfig.BASE_URL }.getOrNull() ?: return null
        return runCatching {
            val connection = (java.net.URI(base.trimEnd('/') + path).toURL().openConnection() as java.net.HttpURLConnection)
            try {
                connection.requestMethod = "POST"
                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty("Content-Type", "application/json")
                if (bearer.isNotEmpty()) connection.setRequestProperty("Authorization", "Bearer $bearer")
                connection.connectTimeout = 5000
                connection.readTimeout = 5000
                connection.doOutput = true
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code >= 400) connection.errorStream else connection.inputStream
                WireResponse(code, stream?.bufferedReader()?.use { it.readText() }.orEmpty())
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }
}
