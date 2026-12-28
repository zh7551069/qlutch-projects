package cn.com.qlutch.app.shell

import cn.com.qlutch.app.home.HomeV1Cache

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import cn.com.qlutch.app.ApiConfig
import cn.com.qlutch.app.parseApiProblem
import cn.com.qlutch.app.wireRequest
import org.json.JSONObject
import java.util.UUID

internal data class ShopSku(
    val skuId: String,
    val product: String,
    val quantity: Int,
    val price: Int?,
    val listed: Boolean,
)

internal data class ShopQuest(
    val questId: String,
    val title: String,
    val progress: Int,
    val target: Int,
    val rewardCoins: Int,
    val status: String,
    val action: String,
)

internal data class ShopPrize(val kind: String, val item: String, val quantity: Int)

internal data class ShopSnapshot(
    val coins: Int,
    val quests: List<ShopQuest>,
    val chestCount: Int,
    val chestPrice: Int,
    val skus: List<ShopSku>,
    val darkModePrice: Int,
    val darkModePurchased: Boolean,
    val darkModeEnabled: Boolean,
    val prize: ShopPrize? = null,
    val claimedCoins: Int = 0,
)

internal data class ShopResult(
    val ok: Boolean,
    val snapshot: ShopSnapshot? = null,
    val code: String = "",
    val authExpired: Boolean = false,
)

/** 商城接口（本切片新增）。失败不伪造成功。 */
internal object ShopRemote {
    fun freshKey(): String = UUID.randomUUID().toString()

    fun load(bearer: String): ShopResult = call("GET", "/v1/economy/shop", bearer, null, "")

    fun purchase(bearer: String, skuId: String, key: String): ShopResult =
        call("POST", "/v1/economy/shop/purchases", bearer, JSONObject().put("sku_id", skuId).toString(), key)

    fun buyChest(bearer: String, key: String): ShopResult =
        call("POST", "/v1/economy/shop/chests/purchases", bearer, "{}", key)

    fun openChest(bearer: String, key: String): ShopResult =
        call("POST", "/v1/economy/shop/chests/open", bearer, "{}", key)

    fun buyDarkMode(bearer: String, key: String): ShopResult =
        call("POST", "/v1/economy/shop/dark-mode/purchase", bearer, "{}", key)

    fun setDarkMode(bearer: String, enabled: Boolean): ShopResult =
        call("PUT", "/v1/economy/shop/dark-mode", bearer, JSONObject().put("enabled", enabled).toString(), "")

    fun follow(bearer: String, personId: String): ShopResult =
        call("POST", "/v1/economy/shop/quests/follows", bearer, JSONObject().put("person_id", personId).toString(), "")

    fun claim(bearer: String, questId: String): ShopResult =
        call("POST", "/v1/economy/shop/quests/" + questId + "/claim", bearer, "{}", "")

    fun claimAll(bearer: String): ShopResult =
        call("POST", "/v1/economy/shop/quests/claim-all", bearer, "{}", "")

    fun shareOne(bearer: String, packId: String, permission: String, key: String): ShopResult =
        call("POST", "/v1/knowledge/packs/" + packId + "/shares", bearer, JSONObject().put("permission", permission).toString(), key, parse = false)

    fun shareMany(bearer: String, packIds: List<String>, permission: String, key: String): ShopResult {
        val ids = org.json.JSONArray()
        packIds.forEach { ids.put(it) }
        val body = JSONObject().put("pack_ids", ids).put("permission", permission).toString()
        return call("POST", "/v1/knowledge/pack-shares", bearer, body, key, parse = false)
    }

    private fun call(method: String, path: String, bearer: String, body: String?, key: String, parse: Boolean = true): ShopResult {
        val raw = wireRequest(ApiConfig.BASE_URL, method, path, bearer, body, key) ?: return ShopResult(false)
        if (raw.status !in 200..299) {
            val problem = parseApiProblem(raw.status, raw.text)
            val expired = raw.status == 401 && (problem.code == "AUTH_EXPIRED" || problem.code == "AUTH_REQUIRED")
            return ShopResult(false, code = problem.code, authExpired = expired)
        }
        if (!parse) return ShopResult(true)
        val snap = runCatching { parseShop(raw.text) }.getOrNull() ?: return ShopResult(false)
        return ShopResult(true, snap)
    }

    fun parseShop(text: String): ShopSnapshot {
        val o = JSONObject(text)
        val quests = ArrayList<ShopQuest>()
        val qa = o.optJSONArray("quests")
        if (qa != null) for (i in 0 until qa.length()) {
            val q = qa.getJSONObject(i)
            quests += ShopQuest(
                questId = q.optString("quest_id"),
                title = q.optString("title"),
                progress = q.optInt("progress"),
                target = q.optInt("target"),
                rewardCoins = q.optInt("reward_coins"),
                status = q.optString("status"),
                action = q.optString("action"),
            )
        }
        val skus = ArrayList<ShopSku>()
        val sa = o.optJSONArray("skus")
        if (sa != null) for (i in 0 until sa.length()) {
            val s = sa.getJSONObject(i)
            val price = if (s.isNull("price")) null else s.optInt("price")
            skus += ShopSku(s.optString("sku_id"), s.optString("product"), s.optInt("quantity"), price, s.optBoolean("listed"))
        }
        val prizeObj = o.optJSONObject("prize")
        val prize = prizeObj?.let { ShopPrize(it.optString("kind"), it.optString("item"), it.optInt("quantity")) }
        return ShopSnapshot(
            coins = o.optInt("coins"),
            quests = quests,
            chestCount = o.optInt("chest_count"),
            chestPrice = o.optInt("chest_price", 1000),
            skus = skus,
            darkModePrice = o.optInt("dark_mode_price", 75),
            darkModePurchased = o.optBoolean("dark_mode_purchased"),
            darkModeEnabled = o.optBoolean("dark_mode_enabled"),
            prize = prize,
            claimedCoins = o.optInt("claimed_coins"),
        )
    }
}

/**
 * 深色模式外观。商城分层稿没有深色色值，开关打开时使用确认的深色主题色值，不再整页反色。
 */
internal object DarkModeCenter {
    var active by mutableStateOf(false)
    var purchased by mutableStateOf(false)
    var loadedFor by mutableStateOf("")
    var revision by mutableIntStateOf(0)

    fun apply(snapshot: ShopSnapshot) {
        purchased = snapshot.darkModePurchased
        active = snapshot.darkModePurchased && snapshot.darkModeEnabled
        revision += 1
    }

    fun clear() {
        purchased = false
        active = false
        loadedFor = ""
        revision += 1
    }
}

/** 商城成功后把钱包余额同步到仍停留的首页、「我的」和进程内缓存。 */
internal object WalletCoinsCenter {
    var coins by mutableStateOf<Long?>(null)
        private set
    var token by mutableStateOf("")
        private set
    var revision by mutableIntStateOf(0)
        private set

    fun apply(accessToken: String, value: Int) {
        if (accessToken.isEmpty()) return
        token = accessToken
        coins = value.toLong()
        ShellCache.updateCoins(accessToken, value.toLong())
        HomeV1Cache.updateCoins(accessToken, value)
        revision += 1
    }
}

/** 商城页面规则。纯函数，便于单元测试。 */
internal object ShopRules {
    const val HOLD_MS = 1200L

    fun formatCoins(value: Int): String = String.format(java.util.Locale.US, "%,d", value)

    fun visibleQuests(quests: List<ShopQuest>): List<ShopQuest> = quests.filter { it.status != "claimed" }

    fun claimableCount(quests: List<ShopQuest>): Int = quests.count { it.status == "claimable" }

    fun listedSkus(skus: List<ShopSku>, product: String): List<ShopSku> = skus.filter { it.product == product && it.listed }

    fun affordable(coins: Int, price: Int?): Boolean = price != null && coins >= price

    /** 没有价格的规格（传说精华 ×75）不补价格，按金币不足弹层展示。 */
    fun showsNotEnough(coins: Int, sku: ShopSku): Boolean = sku.price == null || coins < sku.price

    fun productTitle(product: String): String = when (product) {
        "hint" -> "提示"
        "blue_heart" -> "超级爱心"
        "freeze" -> "连胜冻结"
        "repair" -> "连胜修复"
        "egg_common", "egg_rare" -> "蛋"
        "essence_common" -> "普通精华"
        "essence_rare" -> "稀有精华"
        "essence_legendary" -> "传说精华"
        "monster_slot" -> "怪兽栏位"
        else -> ""
    }

    fun productImage(product: String): String = when (product) {
        "hint" -> "shop_hint"
        "blue_heart" -> "shop_heart"
        "freeze" -> "shop_freeze"
        "repair" -> "shop_repair"
        "egg_common" -> "shop_egg_common"
        "egg_rare" -> "shop_egg_rare"
        "essence_common" -> "shop_essence_common"
        "essence_rare" -> "shop_essence_rare"
        "essence_legendary" -> "shop_essence_legendary"
        "monster_slot" -> "shop_slot"
        else -> "shop_coin"
    }

    fun productBlurb(product: String): String = when (product) {
        "hint" -> "答题卡住时可以使用提示"
        "blue_heart" -> "生命用完时可以获得额外生命"
        "freeze" -> "漏学一天时保护你的连胜"
        "repair" -> "补回漏学的一天，恢复连胜"
        "egg_common" -> "孵化一枚普通蛋"
        "egg_rare" -> "孵化一枚稀有蛋"
        "essence_common" -> "喂给你的普通怪兽，帮助它们升级"
        "essence_rare" -> "喂给你的稀有怪兽，帮助它们升级"
        "essence_legendary" -> "喂给你的传说怪兽，帮助它们升级"
        "monster_slot" -> "为你的怪兽解锁一个新栏位"
        else -> ""
    }

    fun eggLabel(product: String): String = when (product) {
        "egg_common" -> "普通"
        "egg_rare" -> "稀有"
        else -> ""
    }

    val productOrder = listOf("hint", "blue_heart", "freeze", "repair", "egg_common", "egg_rare", "essence_common", "essence_rare", "essence_legendary", "monster_slot")

    fun questButton(quest: ShopQuest): String = when {
        quest.status == "claimable" -> "领取"
        quest.action == "live" -> "开始直播"
        quest.action == "find_friends" -> "查找好友"
        quest.action == "share_deck" -> "分享卡组"
        quest.action == "start_quiz" -> "开始学习"
        quest.action == "study_today" -> if (quest.questId == "streak_5") "" else "今天学习"
        else -> ""
    }

    fun chestButtonOpens(chestCount: Int): Boolean = chestCount > 0

    fun holdCompleted(elapsedMs: Long): Boolean = elapsedMs >= HOLD_MS

    /** 三次点击只推进表现，不发请求。 */
    fun nextChestStep(step: Int): Int = if (step >= 3) 3 else step + 1

    fun chestSound(step: Int): String = "chest_tap"

    fun shareTitle(names: List<String>): String = names.joinToString(" + ")

    fun shareSheets(counts: List<Int>): String = counts.sum().toString() + " 张"

    fun shareEnabled(selected: Int): Boolean = selected > 0

    fun matchesQuery(title: String, query: String): Boolean = query.isBlank() || title.contains(query.trim(), ignoreCase = true)

    fun prizeText(prize: ShopPrize?): String {
        if (prize == null) return ""
        if (prize.kind == "coins") return "+" + prize.quantity
        val name = productTitle(prize.item).ifEmpty { prize.item }
        return name + " ×" + prize.quantity
    }
}
