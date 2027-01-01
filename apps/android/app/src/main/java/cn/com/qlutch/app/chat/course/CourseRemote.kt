package cn.com.qlutch.app.chat.course

import cn.com.qlutch.app.ApiConfig
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

internal data class CourseRemoteResult(
    val ok: Boolean,
    val status: Int,
    val courseId: String = "",
    val courseTitle: String = "",
    val nodeId: String = "",
    val content: CourseLogic.CourseContent? = null,
    val accentColor: String = "#6C5CE7",
    val deletedStepIndexes: Set<Int> = emptySet(),
    val learnedExplains: Set<String> = emptySet(),
    val practicedQuestions: Set<String> = emptySet(),
    val answerResults: Map<String, CourseLogicExt.AnswerResult> = emptyMap(),
    val courseXp: Int = 0,
    val combo: Int = 0,
    val maxCombo: Int = 0,
    val yellowHearts: Int = 0,
    val hintRemaining: Int = 5,
    val hintInventory: Int = 0,
    val blocksByStep: Map<Int, List<CourseLogicExt.ExplainBlock>> = emptyMap(),
    val s03PromptMismatch: String = "",
    val message: String = "",
    val raw: String = "",
)

internal data class CourseAnswerRemoteResult(
    val ok: Boolean,
    val status: Int,
    val correct: Boolean = false,
    val alreadySettled: Boolean = false,
    val xpDelta: Int = 0,
    val coinsDelta: Int = 0,
    val combo: Int = 0,
    val maxCombo: Int = 0,
    val courseXp: Int = 0,
    val focusRemaining: Int = 0,
    val yellowHeartCount: Int = 0,
    val hintRemaining: Int = 0,
    val hintInventory: Int = 0,
    val checkIn: Boolean = false,
    val eggDropped: Boolean = false,
    val yellowDropped: Boolean = false,
    val streakDayCount: Int? = null,
    val practiceDay: String = "",
    val streakDayTextShown: Boolean = false,
    val focusExhausted: Boolean = false,
    val message: String = "",
)

internal data class CourseHintRemoteResult(
    val ok: Boolean,
    val status: Int,
    val mode: String = "",
    val removeOptionId: String = "",
    val answerFirstLetter: String = "",
    val text: String = "",
    val hintRemaining: Int = 0,
    val hintInventory: Int = 0,
    val message: String = "",
)

internal data class CourseAskRemoteResult(
    val ok: Boolean,
    val status: Int,
    val lead: String = "",
    val bullets: List<Pair<String, String>> = emptyList(),
    val message: String = "",
)

internal object CourseRemote {
    fun ensureNewVersion(token: String, packId: String, courseTitle: String): CourseRemoteResult {
        val path = "/v1/knowledge/packs/" + encode(packId) + "/step-courses"
        val body = JSONObject().put("node_id", "").put("new_version", true).put("course_title", courseTitle).toString()
        val (status, text) = request("POST", path, body, token)
        return parseCourse(status, text)
    }

    fun ensure(token: String, packId: String, nodeId: String): CourseRemoteResult {
        val path = "/v1/knowledge/packs/" + encode(packId) + "/step-courses"
        val body = JSONObject().put("node_id", nodeId).toString()
        val (status, text) = request("POST", path, body, token)
        return parseCourse(status, text)
    }

    fun ask(token: String, packId: String, courseId: String, stepIndex: Int, question: String): CourseAskRemoteResult {
        val path = "/v1/knowledge/packs/" + encode(packId) + "/step-courses/" + encode(courseId) + "/asks"
        val body = JSONObject().put("step_index", stepIndex).put("question", question).toString()
        val (status, text) = request("POST", path, body, token)
        if (status !in 200..299) {
            return CourseAskRemoteResult(false, status, message = "暂时没法回答，请稍后再试。")
        }
        return runCatching {
            val root = JSONObject(text)
            val bullets = mutableListOf<Pair<String, String>>()
            root.optJSONArray("bullets")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val b = arr.optJSONObject(i) ?: continue
                    bullets.add(b.optString("lead") to b.optString("text"))
                }
            }
            CourseAskRemoteResult(true, status, lead = root.optString("lead"), bullets = bullets)
        }.getOrElse { CourseAskRemoteResult(false, status, message = "暂时没法回答，请稍后再试。") }
    }

    fun delete(token: String, packId: String, courseId: String): CourseRemoteResult {
        val path = "/v1/knowledge/packs/" + encode(packId) + "/step-courses/" + encode(courseId)
        val (status, text) = request("DELETE", path, null, token)
        return CourseRemoteResult(ok = status in 200..299, status = status, raw = text, message = if (status in 200..299) "" else "删除失败")
    }

    fun regenerate(token: String, packId: String, courseId: String): CourseRemoteResult {
        val path = "/v1/knowledge/packs/" + encode(packId) + "/step-courses/" + encode(courseId) + "/regenerate"
        val (status, text) = request("POST", path, "{}", token)
        return parseCourse(status, text)
    }

    fun saveDeletedSteps(token: String, packId: String, courseId: String, indexes: Collection<Int>): CourseRemoteResult {
        val path = "/v1/knowledge/packs/" + encode(packId) + "/step-courses/" + encode(courseId) + "/deleted-steps"
        val arr = JSONArray()
        indexes.forEach { arr.put(it) }
        val body = JSONObject().put("deleted_step_indexes", arr).toString()
        val (status, text) = request("PUT", path, body, token)
        return parseCourse(status, text)
    }

    fun saveProgress(
        token: String,
        packId: String,
        courseId: String,
        learned: Collection<String>,
        practiced: Collection<String>,
        courseXp: Int,
        combo: Int,
        maxCombo: Int,
        yellowHearts: Int,
    ): CourseRemoteResult {
        val path = "/v1/knowledge/packs/" + encode(packId) + "/step-courses/" + encode(courseId) + "/progress"
        val body = JSONObject()
            .put("learned_explains", JSONArray(learned.toList()))
            .put("practiced_questions", JSONArray(practiced.toList()))
            .put("course_xp", courseXp)
            .put("combo", combo)
            .put("max_combo", maxCombo)
            .put("yellow_hearts", yellowHearts)
            .toString()
        val (status, text) = request("PUT", path, body, token)
        return parseCourse(status, text)
    }

    fun answer(
        token: String,
        packId: String,
        courseId: String,
        stepIndex: Int,
        questionIndex: Int,
        selectedId: String,
        showAnswer: Boolean,
    ): CourseAnswerRemoteResult {
        val path = "/v1/knowledge/packs/" + encode(packId) + "/step-courses/" + encode(courseId) + "/answers"
        val body = JSONObject()
            .put("step_index", stepIndex)
            .put("question_index", questionIndex)
            .put("selected_id", selectedId)
            .put("show_answer", showAnswer)
            .toString()
        val (status, text) = request("POST", path, body, token)
        if (status !in 200..299) {
            return CourseAnswerRemoteResult(false, status, message = "答题失败")
        }
        return runCatching {
            val root = JSONObject(text)
            CourseAnswerRemoteResult(
                ok = true,
                status = status,
                correct = root.optBoolean("correct"),
                alreadySettled = root.optBoolean("already_settled"),
                xpDelta = root.optInt("xp_delta"),
                coinsDelta = root.optInt("coins_delta"),
                combo = root.optInt("combo"),
                maxCombo = root.optInt("max_combo"),
                courseXp = root.optInt("course_xp"),
                focusRemaining = root.optInt("focus_remaining"),
                yellowHeartCount = root.optInt("yellow_heart_count"),
                hintRemaining = root.optInt("hint_remaining_today"),
                hintInventory = root.optInt("hint_inventory"),
                checkIn = root.optBoolean("check_in"),
                eggDropped = root.optBoolean("egg_dropped"),
                yellowDropped = root.optBoolean("yellow_dropped"),
                streakDayCount = if (root.has("streak_day_count") && !root.isNull("streak_day_count")) root.getInt("streak_day_count") else null,
                practiceDay = root.optString("practice_day", ""),
                streakDayTextShown = root.optBoolean("streak_day_text_shown"),
                focusExhausted = root.optBoolean("focus_exhausted"),
            )
        }.getOrElse { CourseAnswerRemoteResult(false, status, message = "答题解析失败") }
    }

    fun hint(token: String, packId: String, courseId: String, stepIndex: Int, questionIndex: Int): CourseHintRemoteResult {
        val path = "/v1/knowledge/packs/" + encode(packId) + "/step-courses/" + encode(courseId) + "/hints"
        val body = JSONObject().put("step_index", stepIndex).put("question_index", questionIndex).toString()
        val (status, text) = request("POST", path, body, token)
        if (status !in 200..299) {
            return CourseHintRemoteResult(false, status, message = "提示失败")
        }
        return runCatching {
            val root = JSONObject(text)
            val hint = root.optJSONObject("hint") ?: JSONObject()
            CourseHintRemoteResult(
                ok = true,
                status = status,
                mode = hint.optString("mode"),
                removeOptionId = hint.optString("remove_option_id"),
                answerFirstLetter = hint.optString("answer_first_letter"),
                text = hint.optString("text"),
                hintRemaining = root.optInt("hint_remaining_today"),
                hintInventory = root.optInt("hint_inventory"),
            )
        }.getOrElse { CourseHintRemoteResult(false, status, message = "提示解析失败") }
    }

    private fun parseCourse(status: Int, text: String): CourseRemoteResult {
        if (status !in 200..299) {
            val message = runCatching {
                JSONObject(text).optString("message").ifBlank {
                    JSONObject(text).optString("code").ifBlank { "课程加载失败" }
                }
            }.getOrDefault("课程加载失败")
            return CourseRemoteResult(false, status, message = message, raw = text)
        }
        return runCatching {
            val root = JSONObject(text)
            val contentObj = root.optJSONObject("content")
                ?: return CourseRemoteResult(false, status, message = "课程内容为空", raw = text)
            val parsed = CourseContentParse.parse(contentObj)
                ?: return CourseRemoteResult(false, status, message = "课程内容无效", raw = text)
            val deleted = linkedSetOf<Int>()
            root.optJSONArray("deleted_step_indexes")?.let { arr ->
                for (i in 0 until arr.length()) deleted.add(arr.optInt(i))
            }
            val progress = root.optJSONObject("progress") ?: JSONObject()
            val learned = jsonStringSet(progress.optJSONArray("learned_explains"))
            val practiced = jsonStringSet(progress.optJSONArray("practiced_questions"))
            val answers = CourseContentParse.parseAnswerResults(root.optJSONObject("answer_results"))
            CourseRemoteResult(
                ok = true,
                status = status,
                courseId = root.optString("course_id"),
                courseTitle = root.optString("course_title").ifBlank { parsed.content.courseTitle },
                nodeId = root.optString("node_id"),
                content = parsed.content,
                accentColor = root.optString("accent_color").ifBlank { "#6C5CE7" },
                deletedStepIndexes = deleted,
                learnedExplains = learned,
                practicedQuestions = practiced,
                answerResults = answers,
                courseXp = progress.optInt("course_xp"),
                combo = progress.optInt("combo"),
                maxCombo = progress.optInt("max_combo"),
                yellowHearts = progress.optInt("yellow_hearts"),
                hintRemaining = root.optInt("hint_remaining_today", 5),
                hintInventory = root.optInt("hint_inventory"),
                blocksByStep = parsed.blocksByStep,
                s03PromptMismatch = root.optString("s03_prompt_mismatch"),
                raw = text,
            )
        }.getOrElse { CourseRemoteResult(false, status, message = "课程解析失败", raw = text) }
    }

    private fun jsonStringSet(arr: JSONArray?): Set<String> {
        if (arr == null) return emptySet()
        val out = linkedSetOf<String>()
        for (i in 0 until arr.length()) out.add(arr.optString(i))
        return out
    }

    fun confirmRewardDayTextShown(token: String, practiceDay: String): Boolean {
        if (token.isBlank() || practiceDay.isBlank()) return false
        val body = JSONObject().put("practice_day", practiceDay).toString()
        val (status, _) = request("POST", "/v1/economy/reward-day-text-shown", body, token)
        return status in 200..299
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")

    /** 带登录会话：bearer 换成当前有效 access token；401 AUTH_EXPIRED 时用 refresh_token 刷新并重试一次。 */
    private fun request(method: String, path: String, body: String?, token: String): Pair<Int, String> {
        val effective = cn.com.qlutch.app.AuthSession.bearerFor(token)
        val first = once(method, path, body, effective)
        if (!(first.first == 401 && cn.com.qlutch.app.parseApiProblem(first.first, first.second).code == "AUTH_EXPIRED")) return first
        val fresh = cn.com.qlutch.app.AuthSession.refresh(effective)
        if (fresh == null) {
            return if (cn.com.qlutch.app.AuthSession.hasSession()) (0 to "") else first
        }
        return once(method, path, body, fresh)
    }

    private fun once(method: String, path: String, body: String?, token: String): Pair<Int, String> {
        return runCatching {
            val connection = (URI(ApiConfig.BASE_URL.trimEnd('/') + path).toURL().openConnection() as HttpURLConnection)
            connection.requestMethod = method
            connection.connectTimeout = 60_000
            connection.readTimeout = 120_000
            connection.setRequestProperty("Authorization", "Bearer " + token)
            connection.setRequestProperty("Accept", "application/json")
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.outputStream.use { it.write(body.toByteArray(StandardCharsets.UTF_8)) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            code to text
        }.getOrElse { 0 to "" }
    }
}
