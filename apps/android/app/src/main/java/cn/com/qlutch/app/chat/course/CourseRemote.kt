package cn.com.qlutch.app.chat.course

import cn.com.qlutch.app.ApiConfig
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import org.json.JSONArray
import org.json.JSONObject

internal data class CourseRemoteResult(
    val ok: Boolean,
    val status: Int,
    val courseId: String = "",
    val courseTitle: String = "",
    val nodeId: String = "",
    val content: CourseLogic.CourseContent? = null,
    val message: String = "",
)

internal data class CourseAskResult(
    val ok: Boolean,
    val lead: String = "",
    val bullets: List<Pair<String, String>> = emptyList(),
    val message: String = "",
)

internal object CourseRemote {
    fun ensure(accessToken: String, packId: String, nodeId: String): CourseRemoteResult {
        val body = JSONObject().put("node_id", nodeId).toString()
        val call = request(
            "POST",
            "/v1/knowledge/packs/${encode(packId)}/step-courses",
            body,
            accessToken,
        )
        if (call.first !in 200..299) {
            val msg = runCatching { JSONObject(call.second).optString("message") }.getOrNull().orEmpty()
            return CourseRemoteResult(false, call.first, message = msg.ifBlank { "课程生成失败" })
        }
        return parseCourse(call.first, call.second)
    }

    fun ask(accessToken: String, packId: String, courseId: String, stepIndex: Int, question: String): CourseAskResult {
        val body = JSONObject().put("step_index", stepIndex).put("question", question).toString()
        val call = request(
            "POST",
            "/v1/knowledge/packs/${encode(packId)}/step-courses/${encode(courseId)}/asks",
            body,
            accessToken,
        )
        if (call.first !in 200..299) {
            return CourseAskResult(false, message = "追问失败")
        }
        val root = runCatching { JSONObject(call.second) }.getOrNull() ?: return CourseAskResult(false, message = "追问失败")
        val lead = root.optString("lead")
        if (lead.isBlank()) return CourseAskResult(false, message = "追问失败")
        val bullets = mutableListOf<Pair<String, String>>()
        val arr = root.optJSONArray("bullets") ?: JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            bullets += o.optString("lead") to o.optString("text")
        }
        return CourseAskResult(true, lead = lead, bullets = bullets)
    }

    private fun parseCourse(status: Int, text: String): CourseRemoteResult {
        val root = runCatching { JSONObject(text) }.getOrNull()
            ?: return CourseRemoteResult(false, status, message = "课程解析失败")
        val contentObj = root.optJSONObject("content")
            ?: return CourseRemoteResult(false, status, message = "课程内容为空")
        val content = CourseLogic.parseContent(contentObj)
            ?: return CourseRemoteResult(false, status, message = "课程内容无效")
        val title = root.optString("course_title").ifBlank { content.courseTitle }
        return CourseRemoteResult(
            ok = true,
            status = status,
            courseId = root.optString("course_id"),
            courseTitle = title,
            nodeId = root.optString("node_id"),
            content = content,
        )
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")

    private fun request(method: String, path: String, body: String?, token: String): Pair<Int, String> {
        return runCatching {
            val connection = (URI(ApiConfig.BASE_URL.trimEnd('/') + path).toURL().openConnection() as HttpURLConnection)
            connection.requestMethod = method
            connection.connectTimeout = 60_000
            connection.readTimeout = 120_000
            connection.setRequestProperty("Authorization", "Bearer $token")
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
