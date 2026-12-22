package cn.com.qlutch.app.flow

import cn.com.qlutch.app.ApiConfig
import dev.qlutch.contract.CaptchaChallengeRequest
import dev.qlutch.contract.CaptchaChallengeResponse
import dev.qlutch.contract.FirstPackSkipResponse
import dev.qlutch.contract.ImportRequest
import dev.qlutch.contract.KnowledgeJob
import dev.qlutch.contract.KnowledgePack
import dev.qlutch.contract.MaterialUploadUrlRequest
import dev.qlutch.contract.MaterialUploadUrlResponse
import dev.qlutch.contract.OnboardingState
import dev.qlutch.contract.OnboardingWriteRequest
import dev.qlutch.contract.OtpSendRequest
import dev.qlutch.contract.OtpSendResponse
import dev.qlutch.contract.OtpVerifyRequest
import dev.qlutch.contract.SessionResponse
import dev.qlutch.contract.parseCaptchaChallengeResponse
import dev.qlutch.contract.parseErrorBody
import dev.qlutch.contract.parseFirstPackSkipResponse
import dev.qlutch.contract.parseKnowledgeJob
import dev.qlutch.contract.parseKnowledgePack
import dev.qlutch.contract.parseMaterialUploadUrlResponse
import dev.qlutch.contract.parseOnboardingState
import dev.qlutch.contract.parseOtpSendResponse
import dev.qlutch.contract.parseSessionResponse
import java.net.HttpURLConnection
import java.net.URI

internal sealed class ApiOutcome<out T> {
    data class Ok<T>(val value: T) : ApiOutcome<T>()
    data class Err(
        val status: Int,
        val code: String,
        val message: String = "",
        /** RATE_LIMITED 的 details.retry_after_seconds；其他错误为 0。 */
        val retryAfterSeconds: Int = 0,
    ) : ApiOutcome<Nothing>()
    data class Transport(val reason: String) : ApiOutcome<Nothing>()
}

/** `details` 由生成解析器序列化成 JSON 文本；RATE_LIMITED 把剩余等待秒数放在 retry_after_seconds。 */
internal fun retryAfterSecondsOf(details: String?): Int {
    if (details.isNullOrBlank()) return 0
    val match = Regex("\"retry_after_seconds\"\\s*:\\s*(\\d{1,6})").find(details) ?: return 0
    return match.groupValues.getOrNull(1)?.toIntOrNull() ?: 0
}

/**
 * Calls the generated A1 parsers. OTP send and verify both carry
 * `Idempotency-Key`. The generated verify method does not attach that header,
 * and the service currently ignores it on verify; the header is still sent.
 */
internal interface IdentityApi {
    fun challenge(region: String, phone: String, purpose: String, previousCaptchaId: String?): ApiOutcome<CaptchaChallengeResponse>
    fun send(
        idempotencyKey: String,
        region: String,
        phone: String,
        purpose: String,
        locale: String,
        captchaId: String,
        captchaAnswer: String,
    ): ApiOutcome<OtpSendResponse>
    fun verify(idempotencyKey: String, region: String, phone: String, purpose: String, code: String, locale: String): ApiOutcome<SessionResponse>
    fun onboarding(bearer: String): ApiOutcome<OnboardingState>
    fun writeOnboarding(bearer: String, stepId: String, nickname: String?, answer: String?): ApiOutcome<OnboardingState>
    fun skipFirstPack(idempotencyKey: String, bearer: String): ApiOutcome<FirstPackSkipResponse>
    fun createPack(bearer: String, title: String = ""): ApiOutcome<KnowledgePack>
    fun setPackTitle(bearer: String, packId: String, title: String): ApiOutcome<KnowledgePack>
    fun recognizeTitle(bearer: String, images: List<Pair<String, ByteArray>>): ApiOutcome<String>
    fun aiChatReply(bearer: String, message: String, packId: String = ""): ApiOutcome<String>
    fun createUploadUrl(
        bearer: String,
        packId: String,
        source: String,
        contentType: String,
        byteSize: Long,
        filename: String?,
    ): ApiOutcome<MaterialUploadUrlResponse>
    fun putMaterial(url: String, method: String, headers: Map<String, String>, bytes: ByteArray): ApiOutcome<Unit>
    fun createImport(idempotencyKey: String, bearer: String, packId: String, materialId: String, learningMode: String = ""): ApiOutcome<KnowledgeJob>
    fun getJob(bearer: String, jobId: String): ApiOutcome<KnowledgeJob>
}

internal class HttpIdentityApi : IdentityApi {
    override fun challenge(region: String, phone: String, purpose: String, previousCaptchaId: String?): ApiOutcome<CaptchaChallengeResponse> {
        val previous = previousCaptchaId?.takeIf { it.isNotEmpty() }
        val body = CaptchaChallengeRequest(region, phone, purpose, previous)
        return post("/v1/identity/captcha/challenge", body.toJSON().toString(), "", null, ::parseCaptchaChallengeResponse)
    }

    override fun send(
        idempotencyKey: String,
        region: String,
        phone: String,
        purpose: String,
        locale: String,
        captchaId: String,
        captchaAnswer: String,
    ): ApiOutcome<OtpSendResponse> {
        val body = OtpSendRequest(region, phone, purpose, locale, captchaId, captchaAnswer)
        return post("/v1/identity/otp/send", body.toJSON().toString(), idempotencyKey, null, ::parseOtpSendResponse)
    }

    override fun verify(idempotencyKey: String, region: String, phone: String, purpose: String, code: String, locale: String): ApiOutcome<SessionResponse> {
        val body = OtpVerifyRequest(region, phone, purpose, code, locale)
        return post("/v1/identity/otp/verify", body.toJSON().toString(), idempotencyKey, null, ::parseSessionResponse)
    }

    override fun onboarding(bearer: String): ApiOutcome<OnboardingState> {
        return call("GET", "/v1/identity/onboarding", null, "", bearer, ::parseOnboardingState)
    }

    override fun writeOnboarding(bearer: String, stepId: String, nickname: String?, answer: String?): ApiOutcome<OnboardingState> {
        val body = OnboardingWriteRequest(stepId, nickname, answer)
        return call("PUT", "/v1/identity/onboarding", body.toJSON().toString(), "", bearer, ::parseOnboardingState)
    }

    override fun skipFirstPack(idempotencyKey: String, bearer: String): ApiOutcome<FirstPackSkipResponse> {
        return call("POST", "/v1/knowledge/first-pack/skip", "{}", idempotencyKey, bearer, ::parseFirstPackSkipResponse)
    }

    override fun createPack(bearer: String, title: String): ApiOutcome<KnowledgePack> {
        val body = org.json.JSONObject()
        if (title.isNotBlank()) body.put("title", title)
        return call("POST", "/v1/knowledge/packs", body.toString(), "", bearer, ::parseKnowledgePack)
    }

    override fun setPackTitle(bearer: String, packId: String, title: String): ApiOutcome<KnowledgePack> {
        val body = org.json.JSONObject().put("title", title)
        val encoded = cn.com.qlutch.app.encodeQuery(packId)
        return call("POST", "/v1/knowledge/packs/$encoded/title", body.toString(), "", bearer, ::parseKnowledgePack)
    }

    override fun recognizeTitle(bearer: String, images: List<Pair<String, ByteArray>>): ApiOutcome<String> {
        val arr = org.json.JSONArray()
        for ((contentType, bytes) in images) {
            if (bytes.isEmpty()) continue
            val item = org.json.JSONObject()
            item.put("content_type", contentType.ifBlank { "image/jpeg" })
            item.put("data_base64", android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP))
            arr.put(item)
        }
        val body = org.json.JSONObject().put("images", arr)
        // 主标题靠多模态模型读图（通常 4-8 秒），不能用默认 5 秒超时，否则会频繁误报重试。
        return call("POST", "/v1/knowledge/recognize-title", body.toString(), "", bearer, { text ->
            org.json.JSONObject(text).getString("title")
        }, 30_000)
    }

    override fun aiChatReply(bearer: String, message: String, packId: String): ApiOutcome<String> {
        val body = org.json.JSONObject().put("message", message)
        if (packId.isNotBlank()) body.put("pack_id", packId)
        // 聊天气泡同样是一次模型调用，给足 20 秒，避免 5 秒默认超时误报。
        return call("POST", "/v1/knowledge/ai-chat/reply", body.toString(), "", bearer, { text ->
            org.json.JSONObject(text).getString("reply")
        }, 20_000)
    }

    override fun createUploadUrl(
        bearer: String,
        packId: String,
        source: String,
        contentType: String,
        byteSize: Long,
        filename: String?,
    ): ApiOutcome<MaterialUploadUrlResponse> {
        val body = MaterialUploadUrlRequest(packId, source, contentType, byteSize, filename)
        return call("POST", "/v1/knowledge/materials/upload-url", body.toJSON().toString(), "", bearer, ::parseMaterialUploadUrlResponse)
    }

    override fun putMaterial(url: String, method: String, headers: Map<String, String>, bytes: ByteArray): ApiOutcome<Unit> {
        return try {
            val connection = (URI(url).toURL().openConnection() as HttpURLConnection)
            try {
                connection.requestMethod = if (method.isBlank()) "PUT" else method
                connection.connectTimeout = 15000
                connection.readTimeout = 15000
                for ((name, value) in headers) {
                    if (value.isNotEmpty()) connection.setRequestProperty(name, value)
                }
                connection.doOutput = true
                connection.outputStream.use { it.write(bytes) }
                val code = connection.responseCode
                if (code in 200..299) ApiOutcome.Ok(Unit) else ApiOutcome.Err(code, "VALIDATION_MATERIAL_NOT_UPLOADED")
            } finally {
                connection.disconnect()
            }
        } catch (error: Exception) {
            ApiOutcome.Transport(error.javaClass.simpleName)
        }
    }

    override fun createImport(idempotencyKey: String, bearer: String, packId: String, materialId: String, learningMode: String): ApiOutcome<KnowledgeJob> {
        val body = org.json.JSONObject()
        body.put("pack_id", packId)
        body.put("material_id", materialId)
        if (learningMode.isNotEmpty()) body.put("learning_mode", learningMode)
        return call("POST", "/v1/knowledge/imports", body.toString(), idempotencyKey, bearer, ::parseKnowledgeJob)
    }

    override fun getJob(bearer: String, jobId: String): ApiOutcome<KnowledgeJob> {
        val encoded = cn.com.qlutch.app.encodeQuery(jobId)
        return call("GET", "/v1/knowledge/jobs/$encoded", null, "", bearer, ::parseKnowledgeJob)
    }

    private fun <T> post(path: String, json: String, idempotencyKey: String, bearer: String?, parse: (String) -> T): ApiOutcome<T> {
        return call("POST", path, json, idempotencyKey, bearer ?: "", parse)
    }

    private fun <T> call(
        method: String,
        path: String,
        json: String?,
        idempotencyKey: String,
        bearer: String,
        parse: (String) -> T,
        timeoutMs: Int = 5000,
    ): ApiOutcome<T> {
        return try {
            val connection = (URI(ApiConfig.BASE_URL.trimEnd('/') + path).toURL().openConnection() as HttpURLConnection)
            try {
                connection.requestMethod = method
                connection.setRequestProperty("Accept", "application/json")
                if (idempotencyKey.isNotEmpty()) connection.setRequestProperty("Idempotency-Key", idempotencyKey)
                if (bearer.isNotEmpty()) connection.setRequestProperty("Authorization", "Bearer ${cn.com.qlutch.app.AuthSession.bearerFor(bearer)}")
                connection.connectTimeout = timeoutMs
                connection.readTimeout = timeoutMs
                if (json != null) {
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json")
                    connection.outputStream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                }
                val code = connection.responseCode
                val stream = if (code >= 400) connection.errorStream else connection.inputStream
                val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
                if (code in 200..299) {
                    ApiOutcome.Ok(parse(text))
                } else {
                    val failure = parseFailure(text)
                    ApiOutcome.Err(code, failure.code, failure.message, failure.retryAfterSeconds)
                }
            } finally {
                connection.disconnect()
            }
        } catch (error: Exception) {
            ApiOutcome.Transport(error.javaClass.simpleName)
        }
    }

    private fun parseFailure(text: String): Failure {
        return try {
            val error = parseErrorBody(text).error
            Failure(error.code, error.message, retryAfterSecondsOf(error.details))
        } catch (_: Exception) {
            val code = Regex("\"code\"\\s*:\\s*\"([A-Z0-9_]+)\"").find(text)?.groupValues?.getOrNull(1) ?: "INTERNAL"
            Failure(code, "", retryAfterSecondsOf(text))
        }
    }

    private data class Failure(val code: String, val message: String, val retryAfterSeconds: Int)
}
