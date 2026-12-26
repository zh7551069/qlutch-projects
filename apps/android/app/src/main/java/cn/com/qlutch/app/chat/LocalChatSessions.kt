package cn.com.qlutch.app.chat

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Per-account local chat sessions shared by home recent chats and sidebar history.
 * Does not use GET /v1/chats. Survives leaving chat and process restart.
 */
data class LocalChatSession(
    val id: String,
    val title: String,
    val mode: String,
    val packId: String = "",
    val courseId: String = "",
    val lastActivityAt: Long,
    val importKey: String = "",
    val hasCourseCard: Boolean = false,
    val courseTitle: String = "",
    val courseProgress: Int = 0,
)

object LocalChatSessions {
    private const val PREF = "qlutch.local_chat_sessions"
    private const val KEY_PREFIX = "sessions:"

    fun list(context: Context, userId: String): List<LocalChatSession> {
        if (userId.isBlank()) return emptyList()
        val raw = prefs(context).getString(KEY_PREFIX + userId, null) ?: return emptyList()
        return decode(raw).sortedByDescending { it.lastActivityAt }
    }

    fun get(context: Context, userId: String, sessionId: String): LocalChatSession? =
        list(context, userId).firstOrNull { it.id == sessionId }

    /** One photo import creates at most one session; switching mode or retapping keeps it. */
    fun ensureForImport(
        context: Context,
        userId: String,
        importKey: String,
        mode: String,
        title: String,
        packId: String = "",
        now: Long = System.currentTimeMillis(),
    ): LocalChatSession? {
        if (userId.isBlank() || importKey.isBlank()) return null
        if (mode != "memory" && mode != "course") return null
        val existing = list(context, userId)
        val found = existing.firstOrNull { it.importKey == importKey }
        if (found != null) {
            val updated = found.copy(
                mode = mode,
                title = resolveTitle(title, found.title),
                packId = packId.ifBlank { found.packId },
                lastActivityAt = now,
            )
            saveAll(context, userId, existing.map { if (it.id == found.id) updated else it })
            return updated
        }
        val created = LocalChatSession(
            id = "ses_" + now + "_" + (existing.size + 1),
            title = title.ifBlank { "对话" },
            mode = mode,
            packId = packId,
            lastActivityAt = now,
            importKey = importKey,
        )
        saveAll(context, userId, listOf(created) + existing)
        return created
    }

    fun touchActivity(context: Context, userId: String, sessionId: String, now: Long = System.currentTimeMillis()) {
        if (userId.isBlank() || sessionId.isBlank()) return
        val rows = list(context, userId)
        saveAll(context, userId, rows.map {
            if (it.id == sessionId) it.copy(lastActivityAt = now) else it
        })
    }

    fun updateTitle(context: Context, userId: String, sessionId: String, title: String) {
        if (userId.isBlank() || sessionId.isBlank() || title.isBlank()) return
        val rows = list(context, userId)
        saveAll(context, userId, rows.map {
            if (it.id == sessionId) it.copy(title = title) else it
        })
    }

    fun attachCourseCard(
        context: Context,
        userId: String,
        sessionId: String,
        courseId: String,
        courseTitle: String,
        progress: Int,
        now: Long = System.currentTimeMillis(),
    ) {
        if (userId.isBlank() || sessionId.isBlank() || courseId.isBlank()) return
        val rows = list(context, userId)
        saveAll(context, userId, rows.map {
            if (it.id != sessionId) it else it.copy(
                courseId = courseId,
                courseTitle = courseTitle,
                courseProgress = progress.coerceIn(0, 100),
                hasCourseCard = true,
                title = when {
                    it.title.isNotBlank() && it.title != "对话" -> it.title
                    courseTitle.isNotBlank() -> courseTitle
                    else -> it.title
                },
                lastActivityAt = now,
            )
        })
    }

    fun remove(context: Context, userId: String, sessionId: String) {
        if (userId.isBlank() || sessionId.isBlank()) return
        saveAll(context, userId, listOf(*list(context, userId).filter { it.id != sessionId }.toTypedArray()))
    }

    fun removeByCourseId(context: Context, userId: String, courseId: String) {
        if (userId.isBlank() || courseId.isBlank()) return
        saveAll(context, userId, list(context, userId).filterNot { it.courseId == courseId && it.hasCourseCard })
    }

    private fun resolveTitle(incoming: String, current: String): String {
        if (incoming.isNotBlank() && incoming != "对话") return incoming
        if (current.isNotBlank()) return current
        return "对话"
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    private fun saveAll(context: Context, userId: String, rows: List<LocalChatSession>) {
        val arr = JSONArray()
        rows.forEach { row ->
            arr.put(JSONObject().apply {
                put("id", row.id)
                put("title", row.title)
                put("mode", row.mode)
                put("packId", row.packId)
                put("courseId", row.courseId)
                put("lastActivityAt", row.lastActivityAt)
                put("importKey", row.importKey)
                put("hasCourseCard", row.hasCourseCard)
                put("courseTitle", row.courseTitle)
                put("courseProgress", row.courseProgress)
            })
        }
        prefs(context).edit().putString(KEY_PREFIX + userId, arr.toString()).apply()
    }

    private fun decode(raw: String): List<LocalChatSession> {
        val arr = JSONArray(raw)
        val out = ArrayList<LocalChatSession>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(
                LocalChatSession(
                    id = o.optString("id"),
                    title = o.optString("title").ifBlank { "对话" },
                    mode = o.optString("mode"),
                    packId = o.optString("packId"),
                    courseId = o.optString("courseId"),
                    lastActivityAt = o.optLong("lastActivityAt"),
                    importKey = o.optString("importKey"),
                    hasCourseCard = o.optBoolean("hasCourseCard"),
                    courseTitle = o.optString("courseTitle"),
                    courseProgress = o.optInt("courseProgress"),
                ),
            )
        }
        return out
    }
}
