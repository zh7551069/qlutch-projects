package cn.com.qlutch.app.ui

import cn.com.qlutch.app.ApiConfig
import cn.com.qlutch.app.R
import cn.com.qlutch.app.encodeQuery
import cn.com.qlutch.app.wireRequest
import org.json.JSONArray
import org.json.JSONObject

internal object StreakTier {
    val ORDER = listOf("basic", "gold", "sapphire", "ruby", "emerald", "amethyst", "pearl", "diamond", "onyx")
    fun zh(name: String): String = when (name) {
        "basic" -> "基础"
        "gold" -> "黄金"
        "sapphire" -> "蓝宝石"
        "ruby" -> "红宝石"
        "emerald" -> "祖母绿"
        "amethyst" -> "紫水晶"
        "pearl" -> "珍珠"
        "diamond" -> "钻石"
        "onyx" -> "缟玛瑙"
        else -> ""
    }
    fun drawable(name: String): Int = when (name) {
        "basic" -> R.drawable.streak_tier_basic
        "gold" -> R.drawable.streak_tier_gold
        "sapphire" -> R.drawable.streak_tier_sapphire
        "ruby" -> R.drawable.streak_tier_ruby
        "emerald" -> R.drawable.streak_tier_emerald
        "amethyst" -> R.drawable.streak_tier_amethyst
        "pearl" -> R.drawable.streak_tier_pearl
        "diamond" -> R.drawable.streak_tier_diamond
        "onyx" -> R.drawable.streak_tier_onyx
        else -> R.drawable.streak_tier_basic
    }
}

internal data class StreakDayItem(
    val day: String,
    val kind: String,
    val tier: String,
    val questions: Int,
)

internal data class StreakUpgradeCard(
    val visible: Boolean,
    val currentTier: String,
    val nextTier: String,
    val nextTierMin: Int,
    val questionsToday: Int,
    val questionsToNext: Int,
    val progress: Double,
    val isMax: Boolean,
)

internal data class StreakSnapshot(
    val practiceDay: String,
    val streakCount: Int,
    val currentTier: String,
    val questionsToday: Int,
    val freezeInventory: Int,
    val repairInventory: Int,
    val pendingUpgradeTier: String,
    val pendingUpgradeRoundId: String,
    val streakBrokenPending: Boolean,
    val month: String,
    val days: List<StreakDayItem>,
    val upgradeCard: StreakUpgradeCard,
)

internal data class StreakGetResult(val snapshot: StreakSnapshot, val raw: String)

internal object StreakRemote {
    fun get(
        accessToken: String,
        month: String? = null,
        roundId: String? = null,
    ): StreakGetResult? {
        val parts = mutableListOf<String>()
        if (!month.isNullOrBlank()) parts += "month=" + encodeQuery(month)
        if (!roundId.isNullOrBlank()) parts += "round_id=" + encodeQuery(roundId)
        val q = if (parts.isEmpty()) "" else "?" + parts.joinToString("&")
        val call = wireRequest(ApiConfig.BASE_URL, "GET", "/v1/economy/streak$q", accessToken) ?: return null
        if (call.status !in 200..299) return null
        val snap = parse(call.text) ?: return null
        return StreakGetResult(snap, call.text)
    }

    fun ackUpgrade(accessToken: String, roundId: String): Boolean {
        val body = JSONObject().put("round_id", roundId).toString()
        val call = wireRequest(ApiConfig.BASE_URL, "POST", "/v1/economy/streak/ack-upgrade", accessToken, body) ?: return false
        return call.status in 200..299
    }

    /** @return first=success, second=empty|network|null */
    fun repair(accessToken: String, day: String): Pair<Boolean, String?> {
        val body = JSONObject().put("day", day).toString()
        val call = wireRequest(ApiConfig.BASE_URL, "POST", "/v1/economy/streak/repair", accessToken, body)
            ?: return false to "network"
        if (call.status in 200..299) return true to null
        if (call.text.contains("STREAK_REPAIR_EMPTY")) return false to "empty"
        return false to "network"
    }

    fun parse(raw: String): StreakSnapshot? = runCatching {
        val o = JSONObject(raw)
        val daysArr = o.optJSONArray("days") ?: JSONArray()
        val days = buildList {
            for (i in 0 until daysArr.length()) {
                val d = daysArr.getJSONObject(i)
                add(
                    StreakDayItem(
                        day = d.optString("day"),
                        kind = d.optString("kind", "none"),
                        tier = d.optString("tier"),
                        questions = d.optInt("questions"),
                    ),
                )
            }
        }
        val card = o.optJSONObject("upgrade_card") ?: JSONObject()
        StreakSnapshot(
            practiceDay = o.optString("practice_day"),
            streakCount = o.optInt("streak_count"),
            currentTier = o.optString("current_tier"),
            questionsToday = o.optInt("questions_today"),
            freezeInventory = o.optInt("freeze_inventory"),
            repairInventory = o.optInt("repair_inventory"),
            pendingUpgradeTier = o.optString("pending_upgrade_tier"),
            pendingUpgradeRoundId = o.optString("pending_upgrade_round_id"),
            streakBrokenPending = o.optBoolean("streak_broken_pending"),
            month = o.optString("month"),
            days = days,
            upgradeCard = StreakUpgradeCard(
                visible = card.optBoolean("visible"),
                currentTier = card.optString("current_tier"),
                nextTier = card.optString("next_tier"),
                nextTierMin = card.optInt("next_tier_min"),
                questionsToday = card.optInt("questions_today"),
                questionsToNext = card.optInt("questions_to_next"),
                progress = card.optDouble("progress"),
                isMax = card.optBoolean("is_max"),
            ),
        )
    }.getOrNull()
}
