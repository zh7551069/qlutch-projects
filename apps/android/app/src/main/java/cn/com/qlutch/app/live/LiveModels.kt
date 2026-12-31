package cn.com.qlutch.app.live

import org.json.JSONArray
import org.json.JSONObject

internal data class LivePlayer(
    val userId: String,
    val name: String,
    val avatar: String = "",
    val online: Boolean = true,
    val isHost: Boolean = false,
    val raceXp: Int = 0,
    val choice: Int? = null,
    val correct: Boolean? = null,
    val questionTimeMs: Long = 0L,
)

internal data class LiveQuestion(
    val index: Int,
    val stem: String,
    val options: List<String>,
)

internal data class LiveConfig(
    val packId: String = "",
    val packTitle: String = "",
    val questionCount: Int = 10,
    val skipInterruptions: Boolean = false,
    val anyTopic: String = "",
    val packCardTotal: Int = 0,
)

internal data class LiveLeaderRow(val rank: Int, val userId: String, val name: String, val raceXp: Int)

internal data class LivePowerUp(val deadlineMs: Long, val selected: Map<String, String>)

internal data class LiveBet(
    val deadlineMs: Long,
    val defaultAmount: Int,
    val minAmount: Int,
    val maxAmount: Int,
    val step: Int,
    val targetUserId: String,
    val targetName: String,
    val targetRank: Int,
)

internal data class LiveProgress(val percent: Int, val remaining: Int, val showRemaining: Boolean)

internal data class LiveAnswerMarker(
    val userId: String,
    val name: String,
    val avatar: String = "",
    val timeMs: Long,
)

internal data class LiveAnswerReview(
    val index: Int,
    val stem: String,
    val options: List<String>,
    val yourChoice: Int?,
    val correctIndex: Int,
    val correct: Boolean,
    val xp: Int,
    val timeMs: Long = 0L,
)

internal data class LiveResults(
    val rows: List<LiveLeaderRow>,
    val yourAnswers: List<LiveAnswerReview>,
    val correctCount: Int,
    val wrongCount: Int,
)

internal data class LiveLeaveNotice(val name: String, val atMs: Long, val text: String)

internal data class LiveChatMessage(val id: String, val userId: String, val name: String, val kind: String, val text: String, val atMs: Long)

internal data class LiveReaction(val id: String, val userId: String, val name: String, val emoji: String, val atMs: Long)

internal data class LiveRoom(
    val roomId: String,
    val code: String,
    val phase: String,
    val config: LiveConfig,
    val players: List<LivePlayer>,
    val hostUserId: String,
    val questionIndex: Int,
    val questionTotal: Int,
    val question: LiveQuestion?,
    val deadlineMs: Long,
    val leaderboard: List<LiveLeaderRow>,
    val powerUp: LivePowerUp?,
    val bet: LiveBet?,
    val progress: LiveProgress?,
    val results: LiveResults?,
    val leaveNotices: List<LiveLeaveNotice>,
    val serverTimeMs: Long,
    val inviteUrl: String,
    val greyedOptions: List<Int>,
    val shuffleSeed: Long,
    val questionXp: Int = 0,
    val canAdvance: Boolean = false,
    val answerMarkers: List<LiveAnswerMarker> = emptyList(),
    val viewerUserId: String = "",
    val eventSeq: Long,
    val revealAnswer: Int?,
    val abortMessage: String,
    val messages: List<LiveChatMessage> = emptyList(),
    val reactions: List<LiveReaction> = emptyList(),
)

internal data class LiveCall(val status: Int, val text: String, val room: LiveRoom? = null, val code: String = "", val message: String = "")

internal fun parseLiveRoom(text: String): LiveRoom? {
    val root = runCatching { JSONObject(text) }.getOrNull() ?: return null
    val obj = when {
        root.has("room") -> root.getJSONObject("room")
        root.has("room_id") -> root
        else -> return null
    }
    return roomFromJson(obj)
}

private fun roomFromJson(o: JSONObject): LiveRoom {
    val cfg = o.optJSONObject("config") ?: JSONObject()
    val q = o.optJSONObject("question")
    val power = o.optJSONObject("power_up")
    val bet = o.optJSONObject("bet")
    val progress = o.optJSONObject("team_progress")
    val results = o.optJSONObject("results")
    return LiveRoom(
        roomId = o.optString("room_id"),
        code = o.optString("code"),
        phase = o.optString("phase"),
        config = LiveConfig(
            packId = cfg.optString("pack_id"),
            packTitle = cfg.optString("pack_title"),
            questionCount = cfg.optInt("question_count", 10),
            skipInterruptions = cfg.optBoolean("skip_interruptions", false),
            anyTopic = cfg.optString("any_topic"),
            packCardTotal = cfg.optInt("pack_card_total"),
        ),
        players = o.optJSONArray("players").toPlayers(),
        hostUserId = o.optString("host_user_id"),
        questionIndex = o.optInt("question_index"),
        questionTotal = o.optInt("question_total"),
        question = if (q == null) null else LiveQuestion(
            index = q.optInt("index"),
            stem = q.optString("stem"),
            options = q.optJSONArray("options").toStrings(),
        ),
        deadlineMs = o.optLong("deadline_ms"),
        leaderboard = o.optJSONArray("leaderboard").toLeaders(),
        powerUp = if (power == null) null else LivePowerUp(
            deadlineMs = power.optLong("deadline_ms"),
            selected = power.optJSONObject("selected").toStringMap(),
        ),
        bet = if (bet == null) null else LiveBet(
            deadlineMs = bet.optLong("deadline_ms"),
            defaultAmount = bet.optInt("default_amount", 50),
            minAmount = bet.optInt("min_amount", 10),
            maxAmount = bet.optInt("max_amount", 100),
            step = bet.optInt("step", 10),
            targetUserId = bet.optString("target_user_id"),
            targetName = bet.optString("target_name"),
            targetRank = bet.optInt("target_rank"),
        ),
        progress = if (progress == null) null else LiveProgress(
            percent = progress.optInt("percent"),
            remaining = progress.optInt("remaining_questions"),
            showRemaining = progress.optBoolean("show_remaining"),
        ),
        results = results?.let { parseResults(it) },
        leaveNotices = o.optJSONArray("leave_notices").toLeaves(),
        serverTimeMs = o.optLong("server_time_ms"),
        inviteUrl = o.optString("invite_url"),
        greyedOptions = o.optJSONArray("greyed_options").toInts(),
        shuffleSeed = o.optLong("shuffle_seed"),
        questionXp = o.optInt("question_xp"),
        canAdvance = o.optBoolean("can_advance"),
        answerMarkers = parseAnswerMarkers(o.optJSONArray("answer_markers")),
        viewerUserId = o.optString("viewer_user_id"),
        eventSeq = o.optLong("event_seq"),
        revealAnswer = if (o.has("reveal_answer") && !o.isNull("reveal_answer")) o.optInt("reveal_answer") else null,
        abortMessage = o.optString("abort_message"),
        messages = o.optJSONArray("messages").toMessages(),
        reactions = o.optJSONArray("reactions").toReactions(),
    )
}

private fun parseResults(o: JSONObject): LiveResults {
    val answers = ArrayList<LiveAnswerReview>()
    val arr = o.optJSONArray("your_answers")
    if (arr != null) {
        for (i in 0 until arr.length()) {
            val a = arr.optJSONObject(i) ?: continue
            answers.add(
                LiveAnswerReview(
                    index = a.optInt("index"),
                    stem = a.optString("stem"),
                    options = a.optJSONArray("options").toStrings(),
                    yourChoice = if (a.has("your_choice") && !a.isNull("your_choice")) a.optInt("your_choice") else null,
                    correctIndex = a.optInt("correct_index"),
                    correct = a.optBoolean("correct"),
                    xp = a.optInt("xp"),
                    timeMs = a.optLong("time_ms"),
                ),
            )
        }
    }
    return LiveResults(
        rows = o.optJSONArray("rows").toLeaders(),
        yourAnswers = answers,
        correctCount = o.optInt("correct_count"),
        wrongCount = o.optInt("wrong_count"),
    )
}

private fun JSONArray?.toStrings(): List<String> {
    if (this == null) return emptyList()
    return (0 until length()).map { optString(it) }
}

private fun JSONArray?.toInts(): List<Int> {
    if (this == null) return emptyList()
    return (0 until length()).map { optInt(it) }
}

private fun JSONArray?.toPlayers(): List<LivePlayer> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { i ->
        val p = optJSONObject(i) ?: return@mapNotNull null
        LivePlayer(
            userId = p.optString("user_id"),
            name = p.optString("name"),
            avatar = p.optString("avatar"),
            online = p.optBoolean("online", true),
            isHost = p.optBoolean("is_host"),
            raceXp = p.optInt("race_xp"),
            choice = if (p.has("choice") && !p.isNull("choice")) p.optInt("choice") else null,
            correct = if (p.has("correct") && !p.isNull("correct")) p.optBoolean("correct") else null,
            questionTimeMs = p.optLong("question_time_ms"),
        )
    }
}

private fun JSONArray?.toLeaders(): List<LiveLeaderRow> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { i ->
        val r = optJSONObject(i) ?: return@mapNotNull null
        LiveLeaderRow(r.optInt("rank"), r.optString("user_id"), r.optString("name"), r.optInt("race_xp"))
    }
}

private fun JSONArray?.toLeaves(): List<LiveLeaveNotice> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { i ->
        val n = optJSONObject(i) ?: return@mapNotNull null
        LiveLeaveNotice(n.optString("name"), n.optLong("at_ms"), n.optString("text"))
    }
}

private fun JSONObject?.toStringMap(): Map<String, String> {
    if (this == null) return emptyMap()
    val out = LinkedHashMap<String, String>()
    keys().forEach { key -> out[key] = optString(key) }
    return out
}

private fun JSONArray?.toMessages(): List<LiveChatMessage> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { i ->
        val m = optJSONObject(i) ?: return@mapNotNull null
        LiveChatMessage(m.optString("id"), m.optString("user_id"), m.optString("name"), m.optString("kind"), m.optString("text"), m.optLong("at_ms"))
    }
}

private fun JSONArray?.toReactions(): List<LiveReaction> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { i ->
        val m = optJSONObject(i) ?: return@mapNotNull null
        LiveReaction(m.optString("id"), m.optString("user_id"), m.optString("name"), m.optString("emoji"), m.optLong("at_ms"))
    }
}


private fun parseAnswerMarkers(arr: org.json.JSONArray?): List<LiveAnswerMarker> {
    if (arr == null) return emptyList()
    val out = ArrayList<LiveAnswerMarker>()
    for (i in 0 until arr.length()) {
        val a = arr.optJSONObject(i) ?: continue
        out.add(
            LiveAnswerMarker(
                userId = a.optString("user_id"),
                name = a.optString("name"),
                avatar = a.optString("avatar"),
                timeMs = a.optLong("time_ms"),
            ),
        )
    }
    return out
}
