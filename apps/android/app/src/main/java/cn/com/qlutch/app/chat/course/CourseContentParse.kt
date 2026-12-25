package cn.com.qlutch.app.chat.course

import org.json.JSONArray
import org.json.JSONObject

internal object CourseContentParse {
    data class Parsed(
        val content: CourseLogic.CourseContent,
        val blocksByStep: Map<Int, List<CourseLogicExt.ExplainBlock>>,
    )

    fun parse(contentObj: JSONObject): Parsed? {
        val title = contentObj.optString("course_title")
        val stepsArr = contentObj.optJSONArray("steps") ?: return null
        val steps = mutableListOf<CourseLogic.CourseStep>()
        val blocksByStep = linkedMapOf<Int, List<CourseLogicExt.ExplainBlock>>()
        for (i in 0 until stepsArr.length()) {
            val s = stepsArr.optJSONObject(i) ?: continue
            val index = s.optInt("index", i + 1)
            val explain = s.optJSONObject("explain") ?: JSONObject()
            val itemsArr = explain.optJSONArray("items") ?: JSONArray()
            val items = mutableListOf<CourseLogic.StageItem>()
            for (j in 0 until itemsArr.length()) {
                val it = itemsArr.optJSONObject(j) ?: continue
                items.add(CourseLogic.StageItem(it.optInt("index", j + 1), it.optString("title"), it.optString("body")))
            }
            val questionsArr = s.optJSONArray("questions") ?: JSONArray()
            val questions = mutableListOf<CourseLogic.CourseQuestion>()
            for (j in 0 until questionsArr.length()) {
                val q = questionsArr.optJSONObject(j) ?: continue
                val choicesArr = q.optJSONArray("choices") ?: JSONArray()
                val correctIds = mutableSetOf<String>()
                q.optJSONArray("correct_option_ids")?.let { arr -> for (k in 0 until arr.length()) correctIds.add(arr.optString(k)) }
                val choices = mutableListOf<CourseLogic.QuizChoice>()
                for (k in 0 until choicesArr.length()) {
                    val c = choicesArr.optJSONObject(k) ?: continue
                    val id = c.optString("option_id")
                    choices.add(CourseLogic.QuizChoice(id, c.optString("text"), id in correctIds))
                }
                val hint = q.optJSONObject("hint") ?: JSONObject()
                val rawType = q.optString("card_type").ifBlank { q.optString("type") }
                val cardType = when (rawType) {
                    "multiple_choice", "true_false", "single_choice" -> rawType
                    else -> "single_choice"
                }
                questions.add(
                    CourseLogic.CourseQuestion(
                        id = "s" + index + "q" + j,
                        hard = q.optBoolean("hard"),
                        question = q.optString("question"),
                        choices = choices,
                        explanation = q.optString("explanation"),
                        hintMode = hint.optString("mode"),
                        hintRemoveOptionId = hint.optString("remove_option_id"),
                        hintFirstLetter = hint.optString("answer_first_letter"),
                        hintText = hint.optString("text"),
                        cardType = cardType,
                    ),
                )
            }
            val followups = s.optJSONObject("followups") ?: JSONObject()
            val explainMore = followups.optJSONObject("explain_more") ?: JSONObject()
            val moreDetails = followups.optJSONObject("more_details") ?: JSONObject()
            val blocks = parseBlocks(explain.optJSONArray("blocks"))
            if (blocks.isNotEmpty()) blocksByStep[index] = blocks
            steps.add(
                CourseLogic.CourseStep(
                    index = index,
                    title = s.optString("title"),
                    explainLead = explain.optString("lead"),
                    listTitle = explain.optString("list_title"),
                    items = items,
                    closing = explain.optString("closing"),
                    questions = questions,
                    explainMoreLead = explainMore.optString("lead"),
                    explainMoreBullets = parseBullets(explainMore.optJSONArray("bullets")),
                    moreDetailsLead = moreDetails.optString("lead"),
                    moreDetailsBullets = parseBullets(moreDetails.optJSONArray("bullets")),
                ),
            )
        }
        if (steps.isEmpty()) return null
        return Parsed(CourseLogic.CourseContent(title, steps), blocksByStep)
    }

    fun parseBlocks(arr: JSONArray?): List<CourseLogicExt.ExplainBlock> {
        if (arr == null) return emptyList()
        val out = mutableListOf<CourseLogicExt.ExplainBlock>()
        for (i in 0 until arr.length()) {
            val b = arr.optJSONObject(i) ?: continue
            val underlines = mutableListOf<String>()
            b.optJSONArray("underlines")?.let { u ->
                for (j in 0 until u.length()) {
                    val item = u.optJSONObject(j)
                    if (item != null) underlines.add(item.optString("text")) else underlines.add(u.optString(j))
                }
            }
            val itemsArr = b.optJSONArray("items") ?: JSONArray()
            val items = mutableListOf<CourseLogic.StageItem>()
            for (j in 0 until itemsArr.length()) {
                val it = itemsArr.optJSONObject(j) ?: continue
                items.add(CourseLogic.StageItem(it.optInt("index", j + 1), it.optString("title"), it.optString("body")))
            }
            out.add(CourseLogicExt.ExplainBlock(b.optString("type").ifBlank { "unknown" }, b.optString("text"), b.optString("title"), underlines, items))
        }
        return out
    }

    fun parseAnswerResults(obj: JSONObject?): Map<String, CourseLogicExt.AnswerResult> {
        if (obj == null) return emptyMap()
        val out = linkedMapOf<String, CourseLogicExt.AnswerResult>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val item = obj.optJSONObject(key) ?: continue
            val wrong = linkedSetOf<String>()
            item.optJSONArray("wrong_ids")?.let { arr -> for (i in 0 until arr.length()) wrong.add(arr.optString(i)) }
            out[key] = CourseLogicExt.AnswerResult(
                correct = item.optBoolean("correct"),
                selectedId = item.optString("selected_id"),
                wrongIds = wrong,
                showedAnswer = item.optBoolean("showed_answer"),
                hintUsed = item.optInt("hint_used"),
                everWrong = item.optBoolean("ever_wrong"),
                settledCorrect = item.optBoolean("settled_correct"),
            )
        }
        return out
    }

    private fun parseBullets(arr: JSONArray?): List<Pair<String, String>> {
        if (arr == null) return emptyList()
        val out = mutableListOf<Pair<String, String>>()
        for (i in 0 until arr.length()) {
            val b = arr.optJSONObject(i) ?: continue
            out.add(b.optString("lead") to b.optString("text"))
        }
        return out
    }
}
