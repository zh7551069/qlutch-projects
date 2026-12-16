package cn.com.qlutch.app

import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import org.json.JSONObject

internal data class WireResponse(val status: Int, val text: String)

internal data class ApiProblem(val status: Int, val code: String, val message: String) {
    val authExpired: Boolean get() = status == 401 && code == "AUTH_EXPIRED"

    /** Server copy when present. AUTH_EXPIRED with a blank message still uses the official line. */
    val displayMessage: String
        get() = when {
            message.isNotBlank() -> message
            authExpired -> "登录已失效"
            else -> "服务暂时不可用"
        }
}

internal fun parseApiProblem(status: Int, text: String): ApiProblem {
    val parsed = runCatching {
        val error = JSONObject(text).getJSONObject("error")
        error.optString("code") to error.optString("message")
    }.getOrDefault("" to "")
    return ApiProblem(status, parsed.first, parsed.second)
}

internal fun relayFailure(
    code: String,
    message: String,
    onAuthExpired: (String) -> Unit,
    onNotice: (String) -> Unit,
) {
    if (code == "AUTH_EXPIRED") onAuthExpired(message.ifBlank { "登录已失效" })
    else onNotice(message.ifBlank { "服务暂时不可用" })
}

/**
 * Percent-encode a query or path segment.
 * [URLEncoder.encode] with a [java.nio.charset.Charset] is API 33. minSdk is 28,
 * and the string overload has been there since API 1.
 */
internal fun encodeQuery(value: String): String =
    URLEncoder.encode(value, "UTF-8").replace("+", "%20")

/**
 * 带上登录会话的统一 HTTP 入口：
 * - 传入的 [bearer] 非空时一律换成 [AuthSession.bearerFor]（当前有效的 access token，刷新后旧字符串仍可用）；
 * - 返回 401 `AUTH_EXPIRED` 时用 refresh_token 换新令牌（[AuthSession.refresh]）并原样重试一次：
 *   - refresh 被服务端拒绝（会话已清空）→ 交回原 401，调用方 onAuthExpired → 「登录已失效」回登录页；
 *   - refresh 仅网络传输失败（会话仍在）→ 返回 null，按网络异常处理：不跳登录页、不退登、不丢会话。
 */
internal fun wireRequest(
    baseUrl: String,
    method: String,
    path: String,
    bearer: String = "",
    body: String? = null,
    idempotencyKey: String = "",
    timeoutMs: Int = 5000,
): WireResponse? {
    if (bearer.isEmpty()) return wireOnce(baseUrl, method, path, "", body, idempotencyKey, timeoutMs)
    val effective = AuthSession.bearerFor(bearer)
    val first = wireOnce(baseUrl, method, path, effective, body, idempotencyKey, timeoutMs) ?: return null
    if (!isAuthExpired(first)) return first
    val fresh = AuthSession.refresh(effective)
    if (fresh == null) {
        // 刷新被服务端拒绝（会话已清）→ 交回原 401 走登录失效；仅传输失败（会话仍在）→ 当作网络异常不回登录页。
        return if (AuthSession.hasSession()) null else first
    }
    return wireOnce(baseUrl, method, path, fresh, body, idempotencyKey, timeoutMs) ?: first
}

private fun isAuthExpired(raw: WireResponse): Boolean =
    raw.status == 401 && parseApiProblem(raw.status, raw.text).code == "AUTH_EXPIRED"

private fun wireOnce(
    baseUrl: String,
    method: String,
    path: String,
    bearer: String,
    body: String?,
    idempotencyKey: String,
    timeoutMs: Int,
): WireResponse? {
    return runCatching {
        val connection = (URI(baseUrl.trimEnd('/') + path).toURL().openConnection() as HttpURLConnection)
        try {
            connection.requestMethod = method
            connection.setRequestProperty("Accept", "application/json")
            if (bearer.isNotEmpty()) connection.setRequestProperty("Authorization", "Bearer $bearer")
            if (idempotencyKey.isNotEmpty()) connection.setRequestProperty("Idempotency-Key", idempotencyKey)
            connection.connectTimeout = timeoutMs
            connection.readTimeout = timeoutMs
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            val stream = if (code >= 400) connection.errorStream else connection.inputStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            WireResponse(code, text)
        } finally {
            connection.disconnect()
        }
    }.getOrNull()
}
