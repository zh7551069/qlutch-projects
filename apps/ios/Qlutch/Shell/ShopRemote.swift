import Foundation
import SwiftUI
import Combine

struct ShopSku: Equatable {
    var skuId: String
    var product: String
    var quantity: Int
    var price: Int?
    var listed: Bool
}

struct ShopQuest: Equatable, Identifiable {
    var questId: String
    var title: String
    var progress: Int
    var target: Int
    var rewardCoins: Int
    var status: String
    var action: String
    var id: String { questId }
}

struct ShopPrize: Equatable {
    var kind: String
    var item: String
    var quantity: Int
}

struct ShopSnapshot: Equatable {
    var coins: Int
    var quests: [ShopQuest]
    var chestCount: Int
    var chestPrice: Int
    var skus: [ShopSku]
    var darkModePrice: Int
    var darkModePurchased: Bool
    var darkModeEnabled: Bool
    var prize: ShopPrize?
    var claimedCoins: Int
}

struct ShopResult {
    var ok: Bool
    var snapshot: ShopSnapshot?
    var code: String = ""
    var authExpired: Bool = false
}

enum ShopRemote {
    static func freshKey() -> String { UUID().uuidString }

    static func load(bearer: String) async -> ShopResult { await call("GET", "/v1/economy/shop", bearer: bearer, body: nil, key: "") }
    static func purchase(bearer: String, skuId: String, key: String) async -> ShopResult {
        await call("POST", "/v1/economy/shop/purchases", bearer: bearer, body: ["sku_id": skuId], key: key)
    }
    static func buyChest(bearer: String, key: String) async -> ShopResult {
        await call("POST", "/v1/economy/shop/chests/purchases", bearer: bearer, body: [:], key: key)
    }
    static func openChest(bearer: String, key: String) async -> ShopResult {
        await call("POST", "/v1/economy/shop/chests/open", bearer: bearer, body: [:], key: key)
    }
    static func buyDarkMode(bearer: String, key: String) async -> ShopResult {
        await call("POST", "/v1/economy/shop/dark-mode/purchase", bearer: bearer, body: [:], key: key)
    }
    static func setDarkMode(bearer: String, enabled: Bool) async -> ShopResult {
        await call("PUT", "/v1/economy/shop/dark-mode", bearer: bearer, body: ["enabled": enabled], key: "")
    }
    static func follow(bearer: String, personId: String) async -> ShopResult {
        await call("POST", "/v1/economy/shop/quests/follows", bearer: bearer, body: ["person_id": personId], key: "")
    }
    static func claim(bearer: String, questId: String) async -> ShopResult {
        await call("POST", "/v1/economy/shop/quests/\(questId)/claim", bearer: bearer, body: [:], key: "")
    }
    static func claimAll(bearer: String) async -> ShopResult {
        await call("POST", "/v1/economy/shop/quests/claim-all", bearer: bearer, body: [:], key: "")
    }
    static func shareOne(bearer: String, packId: String, permission: String, key: String) async -> ShopResult {
        await call("POST", "/v1/knowledge/packs/\(packId)/shares", bearer: bearer, body: ["permission": permission], key: key, parse: false)
    }
    static func shareMany(bearer: String, packIds: [String], permission: String, key: String) async -> ShopResult {
        await call("POST", "/v1/knowledge/pack-shares", bearer: bearer, body: ["pack_ids": packIds, "permission": permission], key: key, parse: false)
    }

    private static func call(_ method: String, _ path: String, bearer: String, body: [String: Any]?, key: String, parse: Bool = true) async -> ShopResult {
        let root = ApiConfig.baseURL.absoluteString.trimmingCharacters(in: CharacterSet(charactersIn: "/"))
        guard let url = URL(string: root + path) else { return ShopResult(ok: false) }
        var payload: Data? = nil
        if let body { payload = try? JSONSerialization.data(withJSONObject: body) }
        let token = await AuthSession.shared.validBearer(bearer)
        guard let first = await once(method, url, token: token, payload: payload, key: key) else { return ShopResult(ok: false) }
        var status = first.0
        var data = first.1
        if status == 401 {
            let code = problemCode(data)
            if code == "AUTH_EXPIRED", let fresh = await AuthSession.shared.refresh(stale: token) {
                if let retried = await once(method, url, token: fresh, payload: payload, key: key) {
                    status = retried.0
                    data = retried.1
                }
            }
        }
        if !(200..<300).contains(status) {
            let code = problemCode(data)
            let expired = status == 401 && (code == "AUTH_EXPIRED" || code == "AUTH_REQUIRED")
            return ShopResult(ok: false, code: code, authExpired: expired)
        }
        if !parse { return ShopResult(ok: true) }
        guard let snap = parseShop(data) else { return ShopResult(ok: false) }
        return ShopResult(ok: true, snapshot: snap)
    }

    private static func once(_ method: String, _ url: URL, token: String, payload: Data?, key: String) async -> (Int, Data)? {
        var request = URLRequest(url: url)
        request.httpMethod = method
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        if !token.isEmpty { request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization") }
        if !key.isEmpty { request.setValue(key, forHTTPHeaderField: "Idempotency-Key") }
        request.httpBody = payload
        do {
            let (data, response) = try await URLSession.shared.data(for: request)
            return ((response as? HTTPURLResponse)?.statusCode ?? 0, data)
        } catch {
            return nil
        }
    }

    private static func problemCode(_ data: Data) -> String {
        guard let obj = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else { return "" }
        if let code = obj["code"] as? String { return code }
        if let err = obj["error"] as? [String: Any], let code = err["code"] as? String { return code }
        return ""
    }

    static func parseShop(_ data: Data) -> ShopSnapshot? {
        guard let obj = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else { return nil }
        let quests = (obj["quests"] as? [[String: Any]] ?? []).map { q in
            ShopQuest(
                questId: q["quest_id"] as? String ?? "",
                title: q["title"] as? String ?? "",
                progress: intValue(q["progress"]),
                target: intValue(q["target"]),
                rewardCoins: intValue(q["reward_coins"]),
                status: q["status"] as? String ?? "",
                action: q["action"] as? String ?? ""
            )
        }
        let skus = (obj["skus"] as? [[String: Any]] ?? []).map { s in
            ShopSku(
                skuId: s["sku_id"] as? String ?? "",
                product: s["product"] as? String ?? "",
                quantity: intValue(s["quantity"]),
                price: s["price"] is NSNull || s["price"] == nil ? nil : intValue(s["price"]),
                listed: s["listed"] as? Bool ?? false
            )
        }
        var prize: ShopPrize? = nil
        if let p = obj["prize"] as? [String: Any] {
            prize = ShopPrize(kind: p["kind"] as? String ?? "", item: p["item"] as? String ?? "", quantity: intValue(p["quantity"]))
        }
        return ShopSnapshot(
            coins: intValue(obj["coins"]),
            quests: quests,
            chestCount: intValue(obj["chest_count"]),
            chestPrice: obj["chest_price"] == nil ? 1000 : intValue(obj["chest_price"]),
            skus: skus,
            darkModePrice: obj["dark_mode_price"] == nil ? 75 : intValue(obj["dark_mode_price"]),
            darkModePurchased: obj["dark_mode_purchased"] as? Bool ?? false,
            darkModeEnabled: obj["dark_mode_enabled"] as? Bool ?? false,
            prize: prize,
            claimedCoins: intValue(obj["claimed_coins"])
        )
    }

    private static func intValue(_ any: Any?) -> Int {
        if let n = any as? Int { return n }
        if let n = any as? Double { return Int(n) }
        if let n = any as? NSNumber { return n.intValue }
        return 0
    }
}

/// 深色模式外观。商城分层稿没有深色色值，开关打开时使用确认的深色主题色值，不再整页反色。
@MainActor
final class DarkModeCenter: ObservableObject {
    static let shared = DarkModeCenter()
    @Published var active = false
    @Published var purchased = false

    func apply(_ snapshot: ShopSnapshot) {
        purchased = snapshot.darkModePurchased
        active = snapshot.darkModePurchased && snapshot.darkModeEnabled
        QlutchDarkTheme.active = active
    }

    func clear() {
        purchased = false
        active = false
        QlutchDarkTheme.active = false
    }
}

@MainActor
final class WalletCoinsCenter: ObservableObject {
    static let shared = WalletCoinsCenter()
    @Published private(set) var coins: Int?
    @Published private(set) var token = ""
    @Published private(set) var revision = 0

    func apply(accessToken: String, value: Int) {
        guard !accessToken.isEmpty else { return }
        token = accessToken
        coins = value
        ShellCache.shared.updateCoins(accessToken, value)
        HomeV1Cache.shared.updateCoins(accessToken, value)
        revision += 1
    }
}

enum ShopRules {
    static let holdMs: Double = 1200

    static func formatCoins(_ value: Int) -> String {
        let f = NumberFormatter()
        f.numberStyle = .decimal
        f.locale = Foundation.Locale(identifier: "en_US")
        return f.string(from: NSNumber(value: value)) ?? String(value)
    }

    static func visibleQuests(_ quests: [ShopQuest]) -> [ShopQuest] { quests.filter { $0.status != "claimed" } }
    static func claimableCount(_ quests: [ShopQuest]) -> Int { quests.filter { $0.status == "claimable" }.count }
    static func listedSkus(_ skus: [ShopSku], product: String) -> [ShopSku] { skus.filter { $0.product == product && $0.listed } }
    static func showsNotEnough(coins: Int, sku: ShopSku) -> Bool { sku.price == nil || coins < (sku.price ?? 0) }

    static func productTitle(_ product: String) -> String {
        switch product {
        case "hint": return "提示"
        case "blue_heart": return "超级爱心"
        case "freeze": return "连胜冻结"
        case "repair": return "连胜修复"
        case "egg_common", "egg_rare": return "蛋"
        case "essence_common": return "普通精华"
        case "essence_rare": return "稀有精华"
        case "essence_legendary": return "传说精华"
        case "monster_slot": return "怪兽栏位"
        default: return ""
        }
    }

    static func productImage(_ product: String) -> String {
        switch product {
        case "hint": return "shop_hint"
        case "blue_heart": return "shop_heart"
        case "freeze": return "shop_freeze"
        case "repair": return "shop_repair"
        case "egg_common": return "shop_egg_common"
        case "egg_rare": return "shop_egg_rare"
        case "essence_common": return "shop_essence_common"
        case "essence_rare": return "shop_essence_rare"
        case "essence_legendary": return "shop_essence_legendary"
        case "monster_slot": return "shop_slot"
        default: return "shop_coin"
        }
    }

    static func productBlurb(_ product: String) -> String {
        switch product {
        case "hint": return "答题卡住时可以使用提示"
        case "blue_heart": return "生命用完时可以获得额外生命"
        case "freeze": return "漏学一天时保护你的连胜"
        case "repair": return "补回漏学的一天，恢复连胜"
        case "egg_common": return "孵化一枚普通蛋"
        case "egg_rare": return "孵化一枚稀有蛋"
        case "essence_common": return "喂给你的普通怪兽，帮助它们升级"
        case "essence_rare": return "喂给你的稀有怪兽，帮助它们升级"
        case "essence_legendary": return "喂给你的传说怪兽，帮助它们升级"
        case "monster_slot": return "为你的怪兽解锁一个新栏位"
        default: return ""
        }
    }

    static func eggLabel(_ product: String) -> String {
        switch product {
        case "egg_common": return "普通"
        case "egg_rare": return "稀有"
        default: return ""
        }
    }

    static func questButton(_ quest: ShopQuest) -> String {
        if quest.status == "claimable" { return "领取" }
        switch quest.action {
        case "live": return "开始直播"
        case "find_friends": return "查找好友"
        case "share_deck": return "分享卡组"
        case "start_quiz": return "开始学习"
        case "study_today": return quest.questId == "streak_5" ? "" : "今天学习"
        default: return ""
        }
    }

    static func chestButtonOpens(_ count: Int) -> Bool { count > 0 }
    static func nextChestStep(_ step: Int) -> Int { step >= 3 ? 3 : step + 1 }
    static func shareTitle(_ names: [String]) -> String { names.joined(separator: " + ") }
    static func shareSheets(_ counts: [Int]) -> String { String(counts.reduce(0, +)) + " 张" }
    static func shareEnabled(_ selected: Int) -> Bool { selected > 0 }
    static func matchesQuery(_ title: String, _ query: String) -> Bool {
        let q = query.trimmingCharacters(in: .whitespacesAndNewlines)
        return q.isEmpty || title.localizedCaseInsensitiveContains(q)
    }
    static func prizeText(_ prize: ShopPrize?) -> String {
        guard let prize else { return "" }
        if prize.kind == "coins" { return "+\(prize.quantity)" }
        let name = productTitle(prize.item).isEmpty ? prize.item : productTitle(prize.item)
        return name + " ×\(prize.quantity)"
    }
}

func shopImage(_ name: String) -> UIImage? {
    if let path = Bundle.main.path(forResource: name, ofType: "png", inDirectory: "ShopAssets") {
        return UIImage(contentsOfFile: path)
    }
    if let path = Bundle.main.path(forResource: name, ofType: "png") {
        return UIImage(contentsOfFile: path)
    }
    return UIImage(named: name)
}
