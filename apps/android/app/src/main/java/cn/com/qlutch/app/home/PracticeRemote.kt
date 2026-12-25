package cn.com.qlutch.app.home

import cn.com.qlutch.app.ApiConfig
import dev.qlutch.contract.PracticeAnswerRequest
import dev.qlutch.contract.PracticeAnswerResponse
import dev.qlutch.contract.PracticeCardGenerationRequest
import dev.qlutch.contract.PracticeCardRefRequest
import dev.qlutch.contract.PracticeFocusSkipRequest
import dev.qlutch.contract.PracticeHintResponse
import dev.qlutch.contract.PracticeSession
import dev.qlutch.contract.PracticeSessionCreateRequest
import dev.qlutch.contract.PracticeSessionResult
import dev.qlutch.contract.PracticeSolutionFollowupRequest
import dev.qlutch.contract.PracticeSolutionResponse
import dev.qlutch.contract.parsePracticeAnswerResponse
import dev.qlutch.contract.parsePracticeCardGenerationJob
import dev.qlutch.contract.parsePracticeHintResponse
import dev.qlutch.contract.parsePracticeSession
import dev.qlutch.contract.parsePracticeSessionResult
import dev.qlutch.contract.parsePracticeSolutionResponse
import java.net.HttpURLConnection
import java.net.URI
import java.util.UUID
import org.json.JSONObject

internal class PracticeHttp(val status: Int, val text: String)

internal object PracticeRemote {
    fun generate(accessToken: String, packId: String): Boolean {
        while (true) {
            val call = request(
                "POST",
                "/v1/knowledge/packs/${encode(packId)}/practice-card-generations",
                PracticeCardGenerationRequest(null, null).toJSON().toString(),
                accessToken,
                "gen-$packId",
            )
            if (call.status == 409) {
                val activeId = conflictPracticeJobId(call.text)
                if (activeId.isNotBlank()) return waitPracticeGeneration(accessToken, activeId)
                return false
            }
            if (call.status == 0) {
                Thread.sleep(500)
                continue
            }
            if (call.status != 200 && call.status != 202) return false
            val job = runCatching { parsePracticeCardGenerationJob(call.text) }.getOrNull() ?: return false
            if (job.status == "succeeded") return true
            if (job.status.contains("failed")) return false
            return waitPracticeGeneration(accessToken, job.job_id)
        }
    }

    private fun conflictPracticeJobId(text: String): String {
        val root = runCatching { JSONObject(text) }.getOrNull() ?: return ""
        return root.optJSONObject("error")?.optJSONObject("details")?.optString("job_id").orEmpty()
    }

    private fun waitPracticeGeneration(accessToken: String, jobId: String): Boolean {
        while (true) {
            Thread.sleep(500)
            val call = request(
                "GET",
                "/v1/knowledge/practice-card-generation-jobs/${encode(jobId)}",
                null,
                accessToken,
                null,
            )
            if (call.status != 200) continue
            val job = runCatching { parsePracticeCardGenerationJob(call.text) }.getOrNull() ?: continue
            if (job.status == "succeeded") return true
            if (job.status.contains("failed")) return false
        }
    }

    fun start(accessToken: String, packId: String, nodeId: String): PracticeResult<PracticeSession> {
        val call = request(
            "POST",
            "/v1/knowledge/packs/${encode(packId)}/practice-sessions",
            PracticeSessionCreateRequest(nodeId).toJSON().toString(),
            accessToken,
            key(),
        )
        if (call.status != 200 && call.status != 201) return PracticeResult.Failed(message(call.text))
        return runCatching { PracticeResult.Ready(parsePracticeSession(call.text)) }.getOrElse { PracticeResult.Failed(message(call.text)) }
    }

    fun judge(accessToken: String, sessionId: String, cardId: String, optionId: String): PracticeResult<PracticeAnswerResponse> {
        return answer(accessToken, sessionId, PracticeAnswerRequest(cardId, optionId, "judge"))
    }

    fun reveal(accessToken: String, sessionId: String, cardId: String): PracticeResult<PracticeAnswerResponse> {
        return answer(accessToken, sessionId, PracticeAnswerRequest(cardId, null, "reveal"))
    }

    fun advance(accessToken: String, sessionId: String, cardId: String): PracticeResult<PracticeAnswerResponse> {
        return answer(accessToken, sessionId, PracticeAnswerRequest(cardId, null, "advance"))
    }

    private fun answer(accessToken: String, sessionId: String, body: PracticeAnswerRequest): PracticeResult<PracticeAnswerResponse> {
        val call = request(
            "POST",
            "/v1/knowledge/practice-sessions/${encode(sessionId)}/answers",
            body.toJSON().toString(),
            accessToken,
            key(),
        )
        if (call.status != 200) return PracticeResult.Failed(message(call.text), errorCode(call.text))
        return runCatching {
            val parsed = parsePracticeAnswerResponse(call.text)
            val flags = runCatching {
                val root = JSONObject(call.text)
                val rewards = root.optJSONObject("rewards_flags")
                PracticeRewardFlags(
                    checkIn = rewards?.optBoolean("check_in") == true,
                    yellowDropped = rewards?.optBoolean("yellow_dropped") == true,
                    comboHit3 = rewards?.optBoolean("combo_hit_3") == true || parsed.combo_hit_3,
                    eggDropped = rewards?.optBoolean("egg_dropped") == true,
                    streakDayCount = when {
                        root.has("streak_day_count") && !root.isNull("streak_day_count") -> root.getInt("streak_day_count")
                        parsed.streak_day_count != null -> parsed.streak_day_count.toInt()
                        else -> null
                    },
                    practiceDay = root.optString("practice_day", ""),
                    streakDayTextShown = root.optBoolean("streak_day_text_shown"),
                )
            }.getOrDefault(PracticeRewardFlags(checkIn = false, yellowDropped = false, comboHit3 = parsed.combo_hit_3))
            PracticeResult.Ready(parsed, flags)
        }.getOrElse { PracticeResult.Failed(message(call.text), errorCode(call.text)) }
    }

    fun hint(accessToken: String, sessionId: String, cardId: String): PracticeResult<PracticeHintResponse> {
        val call = request(
            "POST",
            "/v1/knowledge/practice-sessions/${encode(sessionId)}/hints",
            PracticeCardRefRequest(cardId).toJSON().toString(),
            accessToken,
            key(),
        )
        if (call.status != 200) return PracticeResult.Failed(message(call.text))
        return runCatching { PracticeResult.Ready(parsePracticeHintResponse(call.text)) }.getOrElse { PracticeResult.Failed(message(call.text)) }
    }

    fun solution(accessToken: String, sessionId: String, cardId: String): PracticeResult<PracticeSolutionResponse> {
        val call = request(
            "POST",
            "/v1/knowledge/practice-sessions/${encode(sessionId)}/solutions",
            PracticeCardRefRequest(cardId).toJSON().toString(),
            accessToken,
            key(),
        )
        if (call.status != 200) return PracticeResult.Failed(message(call.text))
        return runCatching { PracticeResult.Ready(parsePracticeSolutionResponse(call.text)) }.getOrElse { PracticeResult.Failed(message(call.text)) }
    }

    fun followup(accessToken: String, sessionId: String, cardId: String, question: String): PracticeResult<PracticeSolutionResponse> {
        val call = request(
            "POST",
            "/v1/knowledge/practice-sessions/${encode(sessionId)}/solution-followups",
            PracticeSolutionFollowupRequest(cardId, question).toJSON().toString(),
            accessToken,
            key(),
        )
        if (call.status != 200) return PracticeResult.Failed(message(call.text))
        return runCatching { PracticeResult.Ready(parsePracticeSolutionResponse(call.text)) }.getOrElse { PracticeResult.Failed(message(call.text)) }
    }

    fun result(accessToken: String, sessionId: String): PracticeResult<PracticeSessionResult> {
        val call = request("GET", "/v1/knowledge/practice-sessions/${encode(sessionId)}/result", null, accessToken, null)
        if (call.status != 200) return PracticeResult.Failed(message(call.text))
        return runCatching { PracticeResult.Ready(parsePracticeSessionResult(call.text)) }.getOrElse { PracticeResult.Failed(message(call.text)) }
    }

    fun focusSkip(accessToken: String, sessionId: String, method: String): String {
        val call = request(
            "POST",
            "/v1/knowledge/practice-sessions/${encode(sessionId)}/focus-skips",
            PracticeFocusSkipRequest(method).toJSON().toString(),
            accessToken,
            null,
        )
        return message(call.text).ifBlank { PracticeRules.PENDING }
    }

    /** 带登录会话：bearer 换成当前有效 access token；401 AUTH_EXPIRED 时用 refresh_token 刷新并重试一次。 */
    data class EconomyWallet(
        val coins: Long,
        val xpTotal: Long,
        val catchEggState: String = "",
        val catchEggRarity: String = "",
        val catchEggProgress: Int = 0,
        val catchEggNeed: Int = 0,
    )


    data class MonstersSnapshot(
        val items: List<MonsterItem>,
        val equipped: List<MonsterItem>,
        val equipSlots: Int,
        val feedInventory: Int,
        val eggHolding: Boolean,
        val eggReady: Boolean,
        val eggProgress: Int,
        val eggNeed: Int,
    )

    data class HatchResult(
        val monster: MonsterItem,
        val duplicate: Boolean,
    )

    /** GET /v1/economy/monsters */
    fun monsters(accessToken: String): PracticeResult<MonstersSnapshot> {
        val call = request("GET", "/v1/economy/monsters", null, accessToken, null)
        if (call.status != 200) return PracticeResult.Failed(message(call.text), errorCode(call.text))
        return runCatching {
            val root = JSONObject(call.text)
            val catalog = MonsterCatalog.all().associateBy { it.id }
            fun parseItem(o: JSONObject, ownedDefault: Boolean = false): MonsterItem {
                val id = o.optInt("id")
                val base = catalog[id]
                return MonsterItem(
                    id = id,
                    nameZh = o.optString("name_zh", base?.nameZh ?: ""),
                    assetKey = o.optString("asset_key", base?.assetKey ?: ""),
                    bonusKind = o.optString("bonus_kind", base?.bonusKind ?: "xp_bonus"),
                    bonusText = o.optString("bonus_text", base?.bonusText ?: ""),
                    rarity = o.optString("rarity", "common"),
                    owned = o.optBoolean("owned", ownedDefault),
                    level = o.optInt("level", 1).coerceAtLeast(1),
                )
            }
            val itemsArr = root.optJSONArray("items")
            val items = mutableListOf<MonsterItem>()
            if (itemsArr != null) {
                for (i in 0 until itemsArr.length()) items.add(parseItem(itemsArr.getJSONObject(i)))
            } else {
                items.addAll(MonsterCatalog.all())
            }
            val eqArr = root.optJSONArray("equipped")
            val equipped = mutableListOf<MonsterItem>()
            if (eqArr != null) {
                for (i in 0 until eqArr.length()) equipped.add(parseItem(eqArr.getJSONObject(i), ownedDefault = true))
            }
            PracticeResult.Ready(
                MonstersSnapshot(
                    items = items,
                    equipped = equipped,
                    equipSlots = root.optInt("equip_slots", 2),
                    feedInventory = root.optInt("feed_inventory", 0),
                    eggHolding = root.optBoolean("egg_holding", false),
                    eggReady = root.optBoolean("egg_ready", false),
                    eggProgress = root.optInt("egg_progress", 0),
                    eggNeed = root.optInt("egg_need", 10),
                )
            )
        }.getOrElse { PracticeResult.Failed(message(call.text)) }
    }

    /** POST /v1/economy/egg/hatch */
    fun hatchEgg(accessToken: String): PracticeResult<HatchResult> {
        val call = request("POST", "/v1/economy/egg/hatch", "{}", accessToken, null)
        if (call.status != 200) return PracticeResult.Failed(message(call.text), errorCode(call.text))
        return runCatching {
            val root = JSONObject(call.text)
            val m = root.getJSONObject("monster")
            val catalog = MonsterCatalog.all().associateBy { it.id }
            val id = m.optInt("id")
            val base = catalog[id]
            PracticeResult.Ready(
                HatchResult(
                    monster = MonsterItem(
                        id = id,
                        nameZh = m.optString("name_zh", base?.nameZh ?: ""),
                        assetKey = m.optString("asset_key", base?.assetKey ?: ""),
                        bonusKind = m.optString("bonus_kind", base?.bonusKind ?: "xp_bonus"),
                        bonusText = m.optString("bonus_text", base?.bonusText ?: ""),
                        rarity = m.optString("rarity", "common"),
                        owned = true,
                        level = m.optInt("level", 1).coerceAtLeast(1),
                    ),
                    duplicate = root.optBoolean("duplicate", false),
                )
            )
        }.getOrElse { PracticeResult.Failed(message(call.text)) }
    }

    fun wallet(accessToken: String): PracticeResult<EconomyWallet> {
        val call = request("GET", "/v1/economy/wallet", null, accessToken, null)
        if (call.status != 200) return PracticeResult.Failed(message(call.text), errorCode(call.text))
        return runCatching {
            val root = JSONObject(call.text)
            PracticeResult.Ready(
                EconomyWallet(
                    coins = root.getLong("coins"),
                    xpTotal = root.getLong("xp_total"),
                    catchEggState = root.optString("catch_egg_state"),
                    catchEggRarity = root.optString("catch_egg_rarity"),
                    catchEggProgress = root.optInt("catch_egg_progress"),
                    catchEggNeed = root.optInt("catch_egg_need"),
                )
            )
        }.getOrElse { PracticeResult.Failed(message(call.text)) }
    }

    private fun request(method: String, path: String, body: String?, bearer: String, idempotencyKey: String?): PracticeHttp {
        val effective = cn.com.qlutch.app.AuthSession.bearerFor(bearer)
        val first = once(method, path, body, effective, idempotencyKey)
        if (first.status != 401 || !first.text.contains("AUTH_EXPIRED")) return first
        val fresh = cn.com.qlutch.app.AuthSession.refresh(effective)
        if (fresh == null) {
            // 刷新被拒（会话已清）→ 交回原 401；仅传输失败（会话仍在）→ 当作网络异常（status 0），不跳登录页。
            return if (cn.com.qlutch.app.AuthSession.hasSession()) PracticeHttp(0, "") else first
        }
        return once(method, path, body, fresh, idempotencyKey)
    }

    private fun once(method: String, path: String, body: String?, bearer: String, idempotencyKey: String?): PracticeHttp {
        val connection = (URI(ApiConfig.BASE_URL.trimEnd('/') + path).toURL().openConnection() as HttpURLConnection)
        return try {
            connection.requestMethod = method
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("Authorization", "Bearer $bearer")
            if (!idempotencyKey.isNullOrEmpty()) connection.setRequestProperty("Idempotency-Key", idempotencyKey)
            connection.connectTimeout = 8000
            connection.readTimeout = 8000
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            val stream = if (code >= 400) connection.errorStream else connection.inputStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            PracticeHttp(code, text)
        } catch (_: Exception) {
            PracticeHttp(0, "")
        } finally {
            connection.disconnect()
        }
    }

    fun confirmRewardDayTextShown(accessToken: String, practiceDay: String): Boolean {
        if (accessToken.isEmpty() || practiceDay.isEmpty()) return false
        val call = request(
            "POST",
            "/v1/economy/reward-day-text-shown",
            JSONObject().put("practice_day", practiceDay).toString(),
            accessToken,
            null,
        )
        return call.status in 200..299
    }

    private fun message(text: String): String {
        return runCatching { JSONObject(text).getJSONObject("error").getString("message") }.getOrDefault("服务暂时不可用")
    }

    private fun errorCode(text: String): String {
        return runCatching { JSONObject(text).getJSONObject("error").getString("code") }.getOrDefault("")
    }

    private fun encode(value: String): String = cn.com.qlutch.app.encodeQuery(value)

    private fun key(): String = UUID.randomUUID().toString()
}

internal data class PracticeRewardFlags(
    val checkIn: Boolean = false,
    val yellowDropped: Boolean = false,
    val comboHit3: Boolean = false,
    val eggDropped: Boolean = false,
    val streakDayCount: Int? = null,
    val practiceDay: String = "",
    val streakDayTextShown: Boolean = false,
)

internal sealed class PracticeResult<out T> {
    data class Ready<T>(val value: T, val rewards: PracticeRewardFlags = PracticeRewardFlags()) : PracticeResult<T>()
    data class Failed(val message: String, val code: String = "") : PracticeResult<Nothing>()
}
