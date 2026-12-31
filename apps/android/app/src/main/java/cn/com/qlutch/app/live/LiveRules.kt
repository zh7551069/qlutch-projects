package cn.com.qlutch.app.live

internal object LiveRules {
    const val NO_PACK = "请先去创建知识包"
    const val BAD_CODE = "游戏码不正确"
    const val ROOM_FULL = "房间已满"
    const val ALREADY_STARTED = "竞速答题已开始，下次再来"
    const val ABORTED = "只剩你一人，本次竞速已结束"
    const val CREATE_FAIL = "创建房间失败，请重试"
    const val NETWORK = "网络异常、请重试"

    fun toastForCode(code: String, fallback: String = NETWORK): String = when (code) {
        "LIVE_TOPIC_GEN_FAILED" -> "题目生成失败，请重试"
        "LIVE_NO_PACK" -> NO_PACK
        "LIVE_BAD_CODE" -> BAD_CODE
        "LIVE_ROOM_FULL" -> ROOM_FULL
        "LIVE_ALREADY_STARTED" -> ALREADY_STARTED
        "LIVE_ABORTED" -> ABORTED
        "LIVE_NEED_OPPONENT" -> "需要至少一名其他在线玩家"
        "LIVE_NOT_HOST" -> "只有房主可以开始"
        else -> fallback.ifBlank { NETWORK }
    }

    fun canStart(onlineOthers: Int, isHost: Boolean): Boolean = isHost && onlineOthers >= 1

    fun onlineOthers(players: List<LivePlayer>, selfId: String): Int =
        players.count { it.userId != selfId && it.online }

    fun clampQuestionCount(n: Int): Int = n.coerceIn(5, 20)

    fun applyGreyed(options: List<String>, greyed: List<Int>): List<Pair<String, Boolean>> =
        options.mapIndexed { index, text -> text to (index in greyed) }

    fun shuffleIndices(count: Int, seed: Long): List<Int> {
        val idx = (0 until count).toMutableList()
        var s = seed
        for (i in count - 1 downTo 1) {
            s = (s * 1103515245L + 12345L) and 0x7fffffffL
            val j = (s % (i + 1L)).toInt()
            val tmp = idx[i]
            idx[i] = idx[j]
            idx[j] = tmp
        }
        return idx
    }

    fun remainingMs(deadlineMs: Long, serverTimeMs: Long, nowMs: Long): Long {
        if (deadlineMs <= 0L) return 0L
        val skew = nowMs - serverTimeMs
        return (deadlineMs + skew - nowMs).coerceAtLeast(0L)
    }

    fun hasOwnedPack(count: Int?, catalogReady: Boolean): PackGateResult = when {
        !catalogReady -> PackGateResult.NotReady
        count == null -> PackGateResult.NotReady
        count <= 0 -> PackGateResult.None
        else -> PackGateResult.Ok
    }
}

internal enum class PackGateResult { Ok, None, NotReady }
