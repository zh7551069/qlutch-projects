package cn.com.qlutch.app.chat

import android.content.Context
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/**
 * Per-account local chat sessions shared by home recent chats and sidebar history.
 * Persists a chat snapshot so leaving the page or restarting the app can reopen
 * the last record. Does not use GET /v1/chats.
 */
data class LocalChatSession(
    val id: String,
    val title: String,
    val mode: String,
    val packId: String = "",
    val courseId: String = "",
    val nodeId: String = "",
    val lastActivityAt: Long,
    val importKey: String = "",
    val hasCourseCard: Boolean = false,
    val courseTitle: String = "",
    val courseProgress: Int = 0,
    /** JSON snapshot of AiChatLogic.State fields needed to restore the timeline. */
    val snapshotJson: String = "",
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

    fun listTitle(
        recognizedTitle: String,
        packName: String,
        courseName: String,
        courseMode: Boolean,
    ): String {
        fun clean(value: String): String {
            val trimmed = value.trim()
            return if (trimmed.isEmpty() || trimmed == "Qlutch AI" || trimmed == "对话") "" else trimmed
        }
        val recognized = clean(recognizedTitle)
        if (recognized.isNotEmpty()) return recognized
        fun cleanName(value: String): String {
            val cleaned = clean(value)
            return if (cleaned == "未命名知识包") "" else cleaned
        }
        val pack = cleanName(packName)
        val course = cleanName(courseName)
        if (pack.isNotEmpty() && course.isNotEmpty()) return if (courseMode) course else pack
        if (pack.isNotEmpty()) return pack
        if (course.isNotEmpty()) return course
        return "对话"
    }

    private fun usableTitle(title: String): String {
        val trimmed = title.trim()
        return if (trimmed.isEmpty() || trimmed == "Qlutch AI" || trimmed == "对话") "" else trimmed
    }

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
            title = usableTitle(title).ifBlank { "对话" },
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
        if (userId.isBlank() || sessionId.isBlank() || usableTitle(title).isEmpty()) return
        val rows = list(context, userId)
        saveAll(context, userId, rows.map {
            if (it.id == sessionId) it.copy(title = usableTitle(title)) else it
        })
    }

    fun saveSnapshot(
        context: Context,
        userId: String,
        sessionId: String,
        snapshotJson: String,
        title: String = "",
        packId: String = "",
        touchActivity: Boolean = true,
        now: Long = System.currentTimeMillis(),
    ) {
        if (userId.isBlank() || sessionId.isBlank()) return
        val rows = list(context, userId)
        saveAll(context, userId, rows.map {
            if (it.id != sessionId) it else it.copy(
                snapshotJson = snapshotJson,
                title = when {
                    usableTitle(title).isNotEmpty() -> usableTitle(title)
                    usableTitle(it.title).isEmpty() -> "对话"
                    else -> it.title
                },
                packId = packId.ifBlank { it.packId },
                lastActivityAt = if (touchActivity) now else it.lastActivityAt,
            )
        })
    }

    fun attachCourseCard(
        context: Context,
        userId: String,
        sessionId: String,
        courseId: String,
        courseTitle: String,
        progress: Int,
        nodeId: String = "",
        now: Long = System.currentTimeMillis(),
    ) {
        if (userId.isBlank() || sessionId.isBlank() || courseId.isBlank()) return
        val rows = list(context, userId)
        saveAll(context, userId, rows.map {
            if (it.id != sessionId) it else it.copy(
                courseId = courseId,
                nodeId = nodeId.ifBlank { it.nodeId },
                courseTitle = courseTitle,
                courseProgress = progress.coerceIn(0, 100),
                hasCourseCard = true,
                title = when {
                    usableTitle(it.title).isNotEmpty() -> usableTitle(it.title)
                    usableTitle(courseTitle).isNotEmpty() -> usableTitle(courseTitle)
                    else -> "对话"
                },
                lastActivityAt = now,
            )
        })
    }


    private fun sessionDir(context: Context, sessionId: String): File {
        val safe = sessionId.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return File(File(context.applicationContext.filesDir, "chat-session-photos"), safe)
    }

    /** 把当时的照片复制到该会话自己的目录。已有副本时不覆盖，避免下次导入写同一个缓存文件名后把副本换掉。 */
    fun copyPhotosForSession(context: Context, sessionId: String, sourcePaths: List<String>): List<String> {
        if (sessionId.isBlank()) return emptyList()
        val existing = sessionPhotoPaths(context, sessionId)
        if (existing.isNotEmpty()) return existing
        val dir = sessionDir(context, sessionId)
        if (!dir.exists() && !dir.mkdirs()) return emptyList()
        val copied = ArrayList<String>()
        sourcePaths.take(5).forEachIndexed { index, path ->
            val src = File(path)
            if (!src.isFile) return@forEachIndexed
            val dest = File(dir, "$index.jpg")
            runCatching {
                src.copyTo(dest, overwrite = false)
                if (dest.isFile) copied.add(dest.absolutePath)
            }
        }
        return copied
    }

    fun sessionPhotoPaths(context: Context, sessionId: String): List<String> {
        if (sessionId.isBlank()) return emptyList()
        val dir = sessionDir(context, sessionId)
        if (!dir.isDirectory) return emptyList()
        return dir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".jpg") }
            ?.sortedBy { it.name }
            ?.map { it.absolutePath }
            .orEmpty()
    }

    data class SessionCourseRef(
        val courseId: String,
        val packId: String,
        val title: String,
    )

    fun saveCourseRefs(context: Context, sessionId: String, refs: List<SessionCourseRef>) {
        if (sessionId.isBlank()) return
        val dir = sessionDir(context, sessionId)
        if (!dir.exists()) dir.mkdirs()
        val arr = JSONArray()
        refs.forEach {
            arr.put(JSONObject().put("courseId", it.courseId).put("packId", it.packId).put("title", it.title))
        }
        runCatching { File(dir, "courses.json").writeText(arr.toString()) }
    }

    fun loadCourseRefs(context: Context, sessionId: String): List<SessionCourseRef> {
        if (sessionId.isBlank()) return emptyList()
        val file = File(sessionDir(context, sessionId), "courses.json")
        if (!file.isFile) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            val out = ArrayList<SessionCourseRef>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("courseId")
                if (id.isBlank()) continue
                out.add(SessionCourseRef(id, o.optString("packId"), o.optString("title")))
            }
            out
        }.getOrDefault(emptyList())
    }

    fun saveVersionNames(context: Context, sessionId: String, names: List<String>) {
        if (sessionId.isBlank()) return
        val dir = sessionDir(context, sessionId)
        if (!dir.exists()) dir.mkdirs()
        val arr = JSONArray()
        names.forEach { arr.put(it) }
        runCatching { File(dir, "versions.json").writeText(arr.toString()) }
    }

    fun loadVersionNames(context: Context, sessionId: String): List<String> {
        if (sessionId.isBlank()) return emptyList()
        val file = File(sessionDir(context, sessionId), "versions.json")
        if (!file.isFile) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun remove(context: Context, userId: String, sessionId: String) {
        if (userId.isBlank() || sessionId.isBlank()) return
        saveAll(context, userId, list(context, userId).filterNot { it.id == sessionId })
    }

    fun removeByCourseId(context: Context, userId: String, courseId: String) {
        if (userId.isBlank() || courseId.isBlank()) return
        saveAll(context, userId, list(context, userId).filterNot { it.courseId == courseId && it.hasCourseCard })
    }

    internal fun encodeState(state: AiChatLogic.State): String {
        val root = JSONObject()
        root.put("title", state.title)
        root.put("phase", state.phase.name)
        root.put("mode", state.mode.name)
        root.put("packName", state.packName)
        root.put("packId", state.packId)
        root.put("jobId", state.jobId)
        root.put("practiceJobId", state.practiceJobId)
        root.put("importMapReady", state.importMapReady)
        root.put("firstMaterialId", state.firstMaterialId)
        root.put("generatedCount", state.generatedCount)
        root.put("failedCount", state.failedCount)
        root.put("latestCardTitle", state.latestCardTitle)
        root.put("photoCount", state.photoCount)
        root.put("landingPinned", state.landingPinned)
        val timeline = JSONArray()
        state.timeline.forEach { timeline.put(JSONObject().put("kind", it.kind.name).put("id", it.id)) }
        root.put("timeline", timeline)
        val bubbles = JSONArray()
        state.bubbles.forEach {
            bubbles.put(
                JSONObject()
                    .put("id", it.id)
                    .put("fromUser", it.fromUser)
                    .put("text", it.text)
                    .put("thinking", it.thinking),
            )
        }
        root.put("bubbles", bubbles)
        val retries = JSONArray()
        state.retryCards.forEach {
            retries.put(JSONObject().put("id", it.id).put("enabled", it.enabled))
        }
        root.put("retryCards", retries)
        return root.toString()
    }

    internal fun decodeState(raw: String): AiChatLogic.State? {
        if (raw.isBlank()) return null
        return runCatching {
            val root = JSONObject(raw)
            val timeline = mutableListOf<AiChatLogic.TimelineEntry>()
            root.optJSONArray("timeline")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val kind = runCatching {
                        AiChatLogic.TimelineKind.valueOf(o.optString("kind"))
                    }.getOrNull() ?: continue
                    timeline.add(AiChatLogic.TimelineEntry(kind, o.optString("id")))
                }
            }
            val bubbles = mutableListOf<AiChatLogic.ChatBubble>()
            root.optJSONArray("bubbles")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    bubbles.add(
                        AiChatLogic.ChatBubble(
                            id = o.optString("id"),
                            fromUser = o.optBoolean("fromUser"),
                            text = o.optString("text"),
                            thinking = o.optBoolean("thinking"),
                        ),
                    )
                }
            }
            val retries = mutableListOf<AiChatLogic.RetryCard>()
            root.optJSONArray("retryCards")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    retries.add(AiChatLogic.RetryCard(o.optString("id"), o.optBoolean("enabled")))
                }
            }
            val phase = runCatching { AiChatLogic.Phase.valueOf(root.optString("phase")) }
                .getOrDefault(AiChatLogic.Phase.Landing)
            val mode = runCatching { AiChatLogic.LearningMode.valueOf(root.optString("mode")) }
                .getOrDefault(AiChatLogic.LearningMode.Memory)
            AiChatLogic.State(
                title = root.optString("title").ifBlank { "Qlutch AI" },
                phase = phase,
                mode = mode,
                packName = root.optString("packName"),
                packId = root.optString("packId"),
                jobId = root.optString("jobId"),
                practiceJobId = root.optString("practiceJobId"),
                importMapReady = root.optBoolean("importMapReady"),
                firstMaterialId = root.optString("firstMaterialId"),
                generatedCount = root.optInt("generatedCount"),
                failedCount = root.optInt("failedCount"),
                latestCardTitle = root.optString("latestCardTitle"),
                photoCount = root.optInt("photoCount"),
                bubbles = bubbles,
                landingPinned = root.optBoolean("landingPinned"),
                retryCards = retries,
                timeline = timeline,
            )
        }.getOrNull()
    }

    private fun resolveTitle(incoming: String, current: String): String {
        val next = usableTitle(incoming)
        if (next.isNotEmpty()) return next
        val kept = usableTitle(current)
        if (kept.isNotEmpty()) return kept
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
                put("nodeId", row.nodeId)
                put("lastActivityAt", row.lastActivityAt)
                put("importKey", row.importKey)
                put("hasCourseCard", row.hasCourseCard)
                put("courseTitle", row.courseTitle)
                put("courseProgress", row.courseProgress)
                put("snapshotJson", row.snapshotJson)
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
                    title = usableTitle(o.optString("title")).ifBlank { "对话" },
                    mode = o.optString("mode"),
                    packId = o.optString("packId"),
                    courseId = o.optString("courseId"),
                    nodeId = o.optString("nodeId"),
                    lastActivityAt = o.optLong("lastActivityAt"),
                    importKey = o.optString("importKey"),
                    hasCourseCard = o.optBoolean("hasCourseCard"),
                    courseTitle = o.optString("courseTitle"),
                    courseProgress = o.optInt("courseProgress"),
                    snapshotJson = o.optString("snapshotJson"),
                ),
            )
        }
        return out
    }
}
