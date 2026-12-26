import Foundation
import SwiftUI

enum StreakTierName {
    static let order = ["basic", "gold", "sapphire", "ruby", "emerald", "amethyst", "pearl", "diamond", "onyx"]
    static func zh(_ name: String) -> String {
        switch name {
        case "basic": return "基础"
        case "gold": return "黄金"
        case "sapphire": return "蓝宝石"
        case "ruby": return "红宝石"
        case "emerald": return "祖母绿"
        case "amethyst": return "紫水晶"
        case "pearl": return "珍珠"
        case "diamond": return "钻石"
        case "onyx": return "缟玛瑙"
        default: return ""
        }
    }
    static func imageName(_ name: String) -> String {
        switch name {
        case "basic": return "streak_tier_basic"
        case "gold": return "streak_tier_gold"
        case "sapphire": return "streak_tier_sapphire"
        case "ruby": return "streak_tier_ruby"
        case "emerald": return "streak_tier_emerald"
        case "amethyst": return "streak_tier_amethyst"
        case "pearl": return "streak_tier_pearl"
        case "diamond": return "streak_tier_diamond"
        case "onyx": return "streak_tier_onyx"
        default: return "streak_tier_basic"
        }
    }
}

struct StreakDayItem: Equatable {
    let day: String
    let kind: String
    let tier: String
    let questions: Int
}

struct StreakUpgradeCard: Equatable {
    let visible: Bool
    let currentTier: String
    let nextTier: String
    let nextTierMin: Int
    let questionsToday: Int
    let questionsToNext: Int
    let progress: Double
    let isMax: Bool
}

struct StreakSnapshot: Equatable {
    let practiceDay: String
    let streakCount: Int
    let currentTier: String
    let questionsToday: Int
    let freezeInventory: Int
    let repairInventory: Int
    let pendingUpgradeTier: String
    let pendingUpgradeRoundId: String
    let streakBrokenPending: Bool
    let month: String
    let days: [StreakDayItem]
    let upgradeCard: StreakUpgradeCard
}

struct StreakGetResult {
    let snapshot: StreakSnapshot
    let raw: Data
}

enum StreakRemote {
    static func get(accessToken: String, month: String? = nil, roundId: String? = nil) async -> StreakGetResult? {
        let token = await AuthSession.shared.validBearer(accessToken)
        var path = "v1/economy/streak"
        var parts: [String] = []
        if let month, !month.isEmpty { parts.append("month=\(month.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? month)") }
        if let roundId, !roundId.isEmpty { parts.append("round_id=\(roundId.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? roundId)") }
        if !parts.isEmpty { path += "?" + parts.joined(separator: "&") }
        var request = URLRequest(url: ApiConfig.baseURL.appendingPathComponent(path))
        // appendingPathComponent breaks query; build manually
        if let url = URL(string: ApiConfig.baseURL.absoluteString.trimmingCharacters(in: CharacterSet(charactersIn: "/")) + "/" + path) {
            request = URLRequest(url: url)
        }
        request.httpMethod = "GET"
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        do {
            let (data, response) = try await URLSession.shared.data(for: request)
            guard let http = response as? HTTPURLResponse, (200...299).contains(http.statusCode) else { return nil }
            guard let snap = parse(data) else { return nil }
            return StreakGetResult(snapshot: snap, raw: data)
        } catch { return nil }
    }

    static func ackUpgrade(accessToken: String, roundId: String) async {
        let token = await AuthSession.shared.validBearer(accessToken)
        guard let url = URL(string: ApiConfig.baseURL.absoluteString.trimmingCharacters(in: CharacterSet(charactersIn: "/")) + "/v1/economy/streak/ack-upgrade") else { return }
        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.httpBody = try? JSONSerialization.data(withJSONObject: ["round_id": roundId])
        _ = try? await URLSession.shared.data(for: request)
    }

    static func repair(accessToken: String, day: String) async -> (Bool, String?) {
        let token = await AuthSession.shared.validBearer(accessToken)
        guard let url = URL(string: ApiConfig.baseURL.absoluteString.trimmingCharacters(in: CharacterSet(charactersIn: "/")) + "/v1/economy/streak/repair") else { return (false, "network") }
        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.httpBody = try? JSONSerialization.data(withJSONObject: ["day": day])
        do {
            let (data, response) = try await URLSession.shared.data(for: request)
            guard let http = response as? HTTPURLResponse else { return (false, "network") }
            if (200...299).contains(http.statusCode) { return (true, nil) }
            let text = String(data: data, encoding: .utf8) ?? ""
            if text.contains("STREAK_REPAIR_EMPTY") { return (false, "empty") }
            return (false, "network")
        } catch { return (false, "network") }
    }

    static func parse(_ data: Data) -> StreakSnapshot? {
        guard let root = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else { return nil }
        let daysArr = root["days"] as? [[String: Any]] ?? []
        let days = daysArr.map { d in
            StreakDayItem(
                day: d["day"] as? String ?? "",
                kind: d["kind"] as? String ?? "none",
                tier: d["tier"] as? String ?? "",
                questions: d["questions"] as? Int ?? 0
            )
        }
        let card = root["upgrade_card"] as? [String: Any] ?? [:]
        return StreakSnapshot(
            practiceDay: root["practice_day"] as? String ?? "",
            streakCount: root["streak_count"] as? Int ?? 0,
            currentTier: root["current_tier"] as? String ?? "",
            questionsToday: root["questions_today"] as? Int ?? 0,
            freezeInventory: root["freeze_inventory"] as? Int ?? 0,
            repairInventory: root["repair_inventory"] as? Int ?? 0,
            pendingUpgradeTier: root["pending_upgrade_tier"] as? String ?? "",
            pendingUpgradeRoundId: root["pending_upgrade_round_id"] as? String ?? "",
            streakBrokenPending: root["streak_broken_pending"] as? Bool ?? false,
            month: root["month"] as? String ?? "",
            days: days,
            upgradeCard: StreakUpgradeCard(
                visible: card["visible"] as? Bool ?? false,
                currentTier: card["current_tier"] as? String ?? "",
                nextTier: card["next_tier"] as? String ?? "",
                nextTierMin: card["next_tier_min"] as? Int ?? 0,
                questionsToday: card["questions_today"] as? Int ?? 0,
                questionsToNext: card["questions_to_next"] as? Int ?? 0,
                progress: card["progress"] as? Double ?? 0,
                isMax: card["is_max"] as? Bool ?? false
            )
        )
    }
}

enum StreakLocalCache {
    private static let pref = "qlutch_streak_cache_v1"
    static func userKey(from token: String) -> String { String(token.suffix(24)) }
    static func save(userKey: String, data: Data) {
        UserDefaults.standard.set(data, forKey: pref + "." + userKey)
    }
    static func load(userKey: String) -> StreakSnapshot? {
        guard let data = UserDefaults.standard.data(forKey: pref + "." + userKey) else { return nil }
        return StreakRemote.parse(data)
    }
}
