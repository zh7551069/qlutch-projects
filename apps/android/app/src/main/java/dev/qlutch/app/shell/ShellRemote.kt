package dev.qlutch.app.shell

import dev.qlutch.app.encodeQuery
import dev.qlutch.app.parseApiProblem
import dev.qlutch.app.wireRequest
import dev.qlutch.contract.CatalogFilters
import dev.qlutch.contract.CatalogPack
import dev.qlutch.contract.ChatMessage
import dev.qlutch.contract.ChatSummary
import dev.qlutch.contract.SocialInviteLink
import dev.qlutch.contract.parseCatalogFilters
import dev.qlutch.contract.parseCatalogPackList
import dev.qlutch.contract.parseChatList
import dev.qlutch.contract.parseChatMessageList
import dev.qlutch.contract.parseHomeSnapshot
import dev.qlutch.contract.parseSocialInviteLink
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
    fun freshKey(): String = UUID.randomUUID().toString()

    fun mine(bearer: String): ShellLoad<List<CatalogPack>> = catalog(bearer) { cursor ->
        queryPath("/v1/knowledge/catalog/mine", cursor)
    }

    fun public(bearer: String, levelId: String, subjectId: String, schoolId: String): ShellLoad<List<CatalogPack>> = catalog(bearer) { cursor ->
        val parts = ArrayList<String>()
        if (!cursor.isNullOrEmpty()) parts += "cursor=" + encodeQuery(cursor)
        if (levelId.isNotBlank()) parts += "level_id=" + encodeQuery(levelId)
        if (subjectId.isNotBlank()) parts += "subject_id=" + encodeQuery(subjectId)
        if (schoolId.isNotBlank()) parts += "school_id=" + encodeQuery(schoolId)
        "/v1/knowledge/catalog/public" + if (parts.isEmpty()) "" else "?" + parts.joinToString("&")
    }

    fun official(bearer: String): ShellLoad<List<CatalogPack>> = catalog(bearer) { cursor ->
        queryPath("/v1/knowledge/catalog/official", cursor)
    }

    fun filters(bearer: String): ShellLoad<CatalogFilters> = read(bearer, "/v1/knowledge/catalog/filters", ::parseCatalogFilters)

    fun coins(bearer: String): ShellLoad<Long> {
        val raw = get(bearer, "/v1/home")
        if (!raw.ok) return ShellLoad(null, false, raw.code, raw.message)
        val snap = runCatching { parseHomeSnapshot(raw.value.orEmpty()) }.getOrNull() ?: return failed("服务暂时不可用")
        return ShellLoad(snap.wallet.coins, true)
    }

    fun chats(bearer: String): ShellLoad<List<ChatSummary>> {
        val loaded = read(bearer, "/v1/chats", ::parseChatList)
        if (!loaded.ok) return ShellLoad(null, false, loaded.code, loaded.message)
        return ShellLoad(loaded.value?.items, true)
    }

    fun messages(bearer: String, conversationId: String): ShellLoad<List<ChatMessage>> {
        val path = "/v1/chats/${encodeQuery(conversationId)}/messages"
        val loaded = read(bearer, path, ::parseChatMessageList)
        if (!loaded.ok) return ShellLoad(null, false, loaded.code, loaded.message)
        return ShellLoad(loaded.value?.items, true)
    }

    fun inviteLink(bearer: String): ShellLoad<SocialInviteLink> = read(bearer, "/v1/social/invite-link", ::parseSocialInviteLink)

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

    private fun catalog(bearer: String, pathFor: (String?) -> String): ShellLoad<List<CatalogPack>> {
        val rows = ArrayList<CatalogPack>()
        var cursor: String? = null
        repeat(5) {
            val loaded = read(bearer, pathFor(cursor), ::parseCatalogPackList)
            if (!loaded.ok) return ShellLoad(null, false, loaded.code, loaded.message)
            val page = loaded.value ?: return failed("服务暂时不可用")
            rows.addAll(page.items)
            if (page.next_cursor.isBlank()) return ShellLoad(rows, true)
            cursor = page.next_cursor
        }
        return ShellLoad(rows, true)
    }

    private fun queryPath(path: String, cursor: String?): String {
        if (cursor.isNullOrEmpty()) return path
        return path + "?cursor=" + encodeQuery(cursor)
    }

    private fun <T> read(bearer: String, path: String, parse: (String) -> T): ShellLoad<T> {
        val raw = get(bearer, path)
        if (!raw.ok) return ShellLoad(null, false, raw.code, raw.message)
        val parsed = runCatching { parse(raw.value.orEmpty()) }.getOrNull() ?: return failed("服务暂时不可用")
        return ShellLoad(parsed, true)
    }

    private fun get(bearer: String, path: String): ShellLoad<String> {
        val raw = wireRequest(apiBaseUrl, "GET", path, bearer) ?: return failed("服务暂时不可用")
        if (raw.status != 200) {
            val problem = parseApiProblem(raw.status, raw.text)
            return ShellLoad(null, false, problem.code, problem.displayMessage)
        }
        return ShellLoad(raw.text, true)
    }

    private fun send(method: String, path: String, key: String, bearer: String, json: String): ShellLoad<String> {
        val raw = http(method, path, json, key, bearer) ?: return failed("服务暂时不可用")
        if (raw.status in 200..299) return ShellLoad(raw.text, true)
        val problem = parseApiProblem(raw.status, raw.text)
        return ShellLoad(null, false, problem.code, problem.displayMessage)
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

    private data class Raw(val status: Int, val text: String)
}
