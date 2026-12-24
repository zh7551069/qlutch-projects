package cn.com.qlutch.app.chat.course

import org.json.JSONArray
import org.json.JSONObject

internal fun CourseLogic.parseContent(obj: JSONObject): CourseLogic.CourseContent? {
    val stepsArr = obj.optJSONArray("steps") ?: return null
    val steps = mutableListOf<CourseLogic.CourseStep>()
    for (i in 0 until stepsArr.length()) {
        val s = stepsArr.optJSONObject(i) ?: continue
        val explain = s.optJSONObject("explain") ?: JSONObject()
        val itemsArr = explain.optJSONArray("items") ?: JSONArray()
        val items = mutableListOf<CourseLogic.StageItem>()
        for (j in 0 until itemsArr.length()) {
            val it = itemsArr.optJSONObject(j) ?: continue
            items += CourseLogic.StageItem(it.optInt("index", j + 1), it.optString("title"), it.optString("body"))
        }
        val qsArr = s.optJSONArray("questions") ?: JSONArray()
        val qs = mutableListOf<CourseLogic.CourseQuestion>()
        for (j in 0 until qsArr.length()) {
            val q = qsArr.optJSONObject(j) ?: continue
            val choicesArr = q.optJSONArray("choices") ?: JSONArray()
            val correctIds = q.optJSONArray("correct_option_ids") ?: JSONArray()
            val correct = if (correctIds.length() > 0) correctIds.optString(0) else ""
            val choices = mutableListOf<CourseLogic.QuizChoice>()
            for (k in 0 until choicesArr.length()) {
                val c = choicesArr.optJSONObject(k) ?: continue
                val id = c.optString("option_id")
                choices += CourseLogic.QuizChoice(id, c.optString("text"), id == correct)
            }
            val hint = q.optJSONObject("hint") ?: JSONObject()
            qs += CourseLogic.CourseQuestion(
                id = "s" + s.optInt("index") + "-q" + j,
                hard = false,
                question = q.optString("question"),
                choices = choices,
                explanation = q.optString("explanation"),
                hintMode = hint.optString("mode"),
                hintRemoveOptionId = hint.optString("remove_option_id"),
                hintFirstLetter = hint.optString("answer_first_letter"),
                hintText = hint.optString("text"),
            )
        }
        val follow = s.optJSONObject("followups") ?: JSONObject()
        fun bullets(key: String): List<Pair<String, String>> {
            val node = follow.optJSONObject(key) ?: return emptyList()
            val arr = node.optJSONArray("bullets") ?: JSONArray()
            val out = mutableListOf<Pair<String, String>>()
            for (b in 0 until arr.length()) {
                val o = arr.optJSONObject(b) ?: continue
                out += o.optString("lead") to o.optString("text")
            }
            return out
        }
        fun leadOf(key: String): String = follow.optJSONObject(key)?.optString("lead").orEmpty()
        steps += CourseLogic.CourseStep(
            index = s.optInt("index", i + 1),
            title = s.optString("title"),
            explainLead = explain.optString("lead"),
            listTitle = explain.optString("list_title"),
            items = items,
            closing = explain.optString("closing"),
            questions = qs,
            explainMoreLead = leadOf("explain_more"),
            explainMoreBullets = bullets("explain_more"),
            moreDetailsLead = leadOf("more_details"),
            moreDetailsBullets = bullets("more_details"),
        )
    }
    if (steps.isEmpty()) return null
    return CourseLogic.CourseContent(obj.optString("course_title"), steps)
}

