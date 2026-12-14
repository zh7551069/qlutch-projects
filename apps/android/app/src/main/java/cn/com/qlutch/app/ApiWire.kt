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

internal fun wireRequest(
    baseUrl: String,
    method: String,
    path: String,
    bearer: String = "",
    body: String? = null,
    idempotencyKey: String = "",
    timeoutMs: Int = 5000,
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
