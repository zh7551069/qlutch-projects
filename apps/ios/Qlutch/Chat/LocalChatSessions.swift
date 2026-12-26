import Foundation

struct LocalChatSession: Codable, Equatable {
    var id: String
    var title: String
    var mode: String
    var packId: String
    var courseId: String
    var lastActivityAt: TimeInterval
    var importKey: String
    var hasCourseCard: Bool
    var courseTitle: String
    var courseProgress: Int
}

enum LocalChatSessions {
    private static let prefix = "qlutch.local_chat_sessions."

    static func list(userId: String) -> [LocalChatSession] {
        guard !userId.isEmpty,
              let data = UserDefaults.standard.data(forKey: prefix + userId),
              let rows = try? JSONDecoder().decode([LocalChatSession].self, from: data) else { return [] }
        return rows.sorted { $0.lastActivityAt > $1.lastActivityAt }
    }

    @discardableResult
    static func ensureForImport(userId: String, importKey: String, mode: String, title: String, packId: String = "", now: TimeInterval = Date().timeIntervalSince1970) -> LocalChatSession? {
        guard !userId.isEmpty, !importKey.isEmpty else { return nil }
        guard mode == "memory" || mode == "course" else { return nil }
        var rows = list(userId: userId)
        if let idx = rows.firstIndex(where: { $0.importKey == importKey }) {
            rows[idx].mode = mode
            if !title.isEmpty && title != "对话" { rows[idx].title = title }
            if !packId.isEmpty { rows[idx].packId = packId }
            rows[idx].lastActivityAt = now
            save(userId: userId, rows: rows)
            return rows[idx]
        }
        let created = LocalChatSession(
            id: "ses_\(Int(now))_\(rows.count + 1)",
            title: title.isEmpty ? "对话" : title,
            mode: mode,
            packId: packId,
            courseId: "",
            lastActivityAt: now,
            importKey: importKey,
            hasCourseCard: false,
            courseTitle: "",
            courseProgress: 0
        )
        save(userId: userId, rows: [created] + rows)
        return created
    }

    static func remove(userId: String, sessionId: String) {
        guard !userId.isEmpty, !sessionId.isEmpty else { return }
        save(userId: userId, rows: list(userId: userId).filter { $0.id != sessionId })
    }

    static func attachCourseCard(userId: String, sessionId: String, courseId: String, courseTitle: String, progress: Int, now: TimeInterval = Date().timeIntervalSince1970) {
        guard !userId.isEmpty, !sessionId.isEmpty, !courseId.isEmpty else { return }
        var rows = list(userId: userId)
        guard let idx = rows.firstIndex(where: { $0.id == sessionId }) else { return }
        rows[idx].courseId = courseId
        rows[idx].courseTitle = courseTitle
        rows[idx].courseProgress = max(0, min(100, progress))
        rows[idx].hasCourseCard = true
        if rows[idx].title.isEmpty || rows[idx].title == "对话", !courseTitle.isEmpty {
            rows[idx].title = courseTitle
        }
        rows[idx].lastActivityAt = now
        save(userId: userId, rows: rows)
    }

    private static func save(userId: String, rows: [LocalChatSession]) {
        guard let data = try? JSONEncoder().encode(rows) else { return }
        UserDefaults.standard.set(data, forKey: prefix + userId)
    }
}
