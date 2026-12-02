package dev.qlutch.app.shell

import dev.qlutch.contract.CatalogFilters
import dev.qlutch.contract.CatalogPack
import dev.qlutch.contract.ChatMessage
import dev.qlutch.contract.ChatSummary
import dev.qlutch.contract.QlutchClient
import dev.qlutch.contract.SocialInviteLink
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.util.UUID

internal data class ShellLoad<T>(
    val value: T? = null,
    val ok: Boolean = false,
    val code: String = "",
    val message: String = "",
)

/**
 * Calls the qh-9 paths. A failed read does not invent demo rows.
 */
internal class ShellRemote(baseUrl: String) {
    private val api = QlutchClient(baseUrl)

    fun freshKey(): String = UUID.randomUUID().toString()

    fun mine(bearer: String): ShellLoad<List<CatalogPack>> = catalog { cursor ->
        api.listMyKnowledgeCatalog(cursor = cursor, bearer = bearer)
    }

    fun public(bearer: String, levelId: String, subjectId: String, schoolId: String): ShellLoad<List<CatalogPack>> = catalog { cursor ->
        api.listPublicKnowledgeCatalog(
            cursor = cursor,
            level_id = levelId.ifBlank { null },
            subject_id = subjectId.ifBlank { null },
            school_id = schoolId.ifBlank { null },
            bearer = bearer,
        )
    }

    fun official(bearer: String): ShellLoad<List<CatalogPack>> = catalog { cursor ->
        api.listOfficialKnowledgeCatalog(cursor = cursor, bearer = bearer)
    }

    fun filters(bearer: String): ShellLoad<CatalogFilters> {
        val response = runCatching { api.listKnowledgeCatalogFilters(bearer = bearer) }.getOrNull()
            ?: return failed("服务暂时不可用")
        if (response.statusCode != 200) return errorBody(response.statusCode, "")
        return ShellLoad(response.body, true)
    }

    fun coins(bearer: String): ShellLoad<Long> {
        val response = runCatching { api.getHome(bearer = bearer) }.getOrNull()
            ?: return failed("服务暂时不可用")
        if (response.statusCode != 200) return errorBody(response.statusCode, "")
        return ShellLoad(response.body.wallet.coins, true)
    }

    fun chats(bearer: String): ShellLoad<List<ChatSummary>> {
        val response = runCatching { api.listChats(bearer = bearer) }.getOrNull()
            ?: return failed("服务暂时不可用")
        if (response.statusCode != 200) return errorBody(response.statusCode, "")
        return ShellLoad(response.body.items, true)
    }

    fun messages(bearer: String, conversationId: String): ShellLoad<List<ChatMessage>> {
        val response = runCatching { api.listChatMessages(conversationId, bearer = bearer) }.getOrNull()
            ?: return failed("服务暂时不可用")
        if (response.statusCode != 200) return errorBody(response.statusCode, "")
        return ShellLoad(response.body.items, true)
    }

    fun inviteLink(bearer: String): ShellLoad<SocialInviteLink> {
        val response = runCatching { api.getSocialInviteLink(bearer = bearer) }.getOrNull()
            ?: return failed("服务暂时不可用")
        if (response.statusCode != 200) return errorBody(response.statusCode, "")
        return ShellLoad(response.body, true)
    }

    fun post(path: String, key: String, bearer: String, json: String): ShellLoad<String> =
        send("POST", path, key, bearer, json)

    fun patch(path: String, key: String, bearer: String, json: String): ShellLoad<String> =
        send("PATCH", path, key, bearer, json)

    fun putBytes(url: String, headers: Map<String, String>, bytes: ByteArray): Boolean {
        return runCatching {
            val connection = (URI(url).toURL().openConnection() as HttpURLConnection)
            try {
                connection.requestMethod = "PUT"
                connection.doOutput = true
                connection.connectTimeout = 5000
                connection.readTimeout = 5000
                headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }
                connection.outputStream.use { it.write(bytes) }
                connection.responseCode in 200..299
            } finally {
                connection.disconnect()
            }
        }.getOrDefault(false)
    }

    private fun catalog(load: (String?) -> dev.qlutch.contract.ApiResponse<dev.qlutch.contract.CatalogPackList>): ShellLoad<List<CatalogPack>> {
        val rows = ArrayList<CatalogPack>()
        var cursor: String? = null
        repeat(5) {
            val response = runCatching { load(cursor) }.getOrNull() ?: return failed("服务暂时不可用")
            if (response.statusCode != 200) return errorBody(response.statusCode, "")
            rows.addAll(response.body.items)
            val next = response.body.next_cursor
            if (next.isBlank()) return ShellLoad(rows, true)
            cursor = next
        }
        return ShellLoad(rows, true)
    }

    private fun send(method: String, path: String, key: String, bearer: String, json: String): ShellLoad<String> {
        val raw = http(method, path, json, key, bearer) ?: return failed("服务暂时不可用")
        if (raw.status in 200..299) return ShellLoad(raw.text, true)
        val parsed = parseError(raw.text)
        return ShellLoad(null, false, parsed.first, parsed.second.ifBlank { "服务暂时不可用" })
    }

    private fun http(method: String, path: String, body: String?, key: String, bearer: String): Raw? {
        return runCatching {
            val connection = (URI(apiBase(path)).toURL().openConnection() as HttpURLConnection)
            try {
                connection.requestMethod = method
                connection.setRequestProperty("Accept", "application/json")
                if (bearer.isNotEmpty()) connection.setRequestProperty("Authorization", "Bearer $bearer")
                if (key.isNotEmpty()) connection.setRequestProperty("Idempotency-Key", key)
                connection.connectTimeout = 5000
                connection.readTimeout = 5000
                if (body != null) {
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json")
                    connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                }
                val code = connection.responseCode
                val stream = if (code >= 400) connection.errorStream else connection.inputStream
                val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
                Raw(code, text)
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

    private fun apiBase(path: String): String = apiBaseUrl.trimEnd('/') + path

    private val apiBaseUrl: String = baseUrl

    private fun <T> failed(message: String) = ShellLoad<T>(ok = false, message = message)

    private fun <T> errorBody(status: Int, text: String): ShellLoad<T> {
        val parsed = parseError(text)
        return ShellLoad(null, false, parsed.first, parsed.second.ifBlank { "服务暂时不可用" })
    }

    private fun parseError(text: String): Pair<String, String> {
        return runCatching {
            val error = JSONObject(text).getJSONObject("error")
            error.optString("code") to error.optString("message")
        }.getOrDefault("" to "")
    }

    private data class Raw(val status: Int, val text: String)
}
