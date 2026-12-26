import Foundation

struct LocalChatSession: Codable, Equatable {
    var id: String
    var title: String
    var mode: String
    var packId: String
    var courseId: String
    var nodeId: String
    var lastActivityAt: TimeInterval
    var importKey: String
    var hasCourseCard: Bool
    var courseTitle: String
    var courseProgress: Int
    /// JSON snapshot of AiChatState fields needed to restore the timeline.
    var snapshotJson: String

    init(
        id: String,
        title: String,
        mode: String,
        packId: String = "",
        courseId: String = "",
        nodeId: String = "",
        lastActivityAt: TimeInterval,
        importKey: String = "",
        hasCourseCard: Bool = false,
        courseTitle: String = "",
        courseProgress: Int = 0,
        snapshotJson: String = ""
    ) {
        self.id = id
        self.title = title
        self.mode = mode
        self.packId = packId
        self.courseId = courseId
        self.nodeId = nodeId
        self.lastActivityAt = lastActivityAt
        self.importKey = importKey
        self.hasCourseCard = hasCourseCard
        self.courseTitle = courseTitle
        self.courseProgress = courseProgress
        self.snapshotJson = snapshotJson
    }
}

enum LocalChatSessions {
    private static let prefix = "qlutch.local_chat_sessions."

    static func list(userId: String) -> [LocalChatSession] {
        guard !userId.isEmpty,
              let data = UserDefaults.standard.data(forKey: prefix + userId),
              let rows = try? JSONDecoder().decode([LocalChatSession].self, from: data) else { return [] }
        return rows.map { row in
            var next = row
            if usableTitle(next.title).isEmpty { next.title = "对话" }
            return next
        }.sorted { $0.lastActivityAt > $1.lastActivityAt }
    }

    static func get(userId: String, sessionId: String) -> LocalChatSession? {
        list(userId: userId).first { $0.id == sessionId }
    }


    static func listTitle(
        recognizedTitle: String,
        packName: String,
        courseName: String,
        courseMode: Bool
    ) -> String {
        func clean(_ value: String) -> String {
            let trimmed = value.trimmingCharacters(in: .whitespacesAndNewlines)
            if trimmed.isEmpty || trimmed == "Qlutch AI" || trimmed == "对话" { return "" }
            return trimmed
        }
        let recognized = clean(recognizedTitle)
        if !recognized.isEmpty { return recognized }
        func cleanName(_ value: String) -> String {
            let cleaned = clean(value)
            return cleaned == "未命名知识包" ? "" : cleaned
        }
        let pack = cleanName(packName)
        let course = cleanName(courseName)
        if !pack.isEmpty && !course.isEmpty { return courseMode ? course : pack }
        if !pack.isEmpty { return pack }
        if !course.isEmpty { return course }
        return "对话"
    }

    private static func usableTitle(_ title: String) -> String {
        let trimmed = title.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmed.isEmpty || trimmed == "Qlutch AI" || trimmed == "对话" { return "" }
        return trimmed
    }

    /// One photo import creates at most one session; switching mode or retapping keeps it.
    @discardableResult
    static func ensureForImport(
        userId: String,
        importKey: String,
        mode: String,
        title: String,
        packId: String = "",
        now: TimeInterval = Date().timeIntervalSince1970
    ) -> LocalChatSession? {
        guard !userId.isEmpty, !importKey.isEmpty else { return nil }
        guard mode == "memory" || mode == "course" else { return nil }
        var rows = list(userId: userId)
        if let idx = rows.firstIndex(where: { $0.importKey == importKey }) {
            rows[idx].mode = mode
            rows[idx].title = resolveTitle(title, current: rows[idx].title)
            if !packId.isEmpty { rows[idx].packId = packId }
            rows[idx].lastActivityAt = now
            save(userId: userId, rows: rows)
            return rows[idx]
        }
        let created = LocalChatSession(
            id: "ses_\(Int(now))_\(rows.count + 1)",
            title: usableTitle(title).isEmpty ? "对话" : usableTitle(title),
            mode: mode,
            packId: packId,
            lastActivityAt: now,
            importKey: importKey
        )
        save(userId: userId, rows: [created] + rows)
        return created
    }

    static func saveSnapshot(
        userId: String,
        sessionId: String,
        snapshotJson: String,
        title: String = "",
        packId: String = "",
        touchActivity: Bool = true,
        now: TimeInterval = Date().timeIntervalSince1970
    ) {
        guard !userId.isEmpty, !sessionId.isEmpty else { return }
        var rows = list(userId: userId)
        guard let idx = rows.firstIndex(where: { $0.id == sessionId }) else { return }
        rows[idx].snapshotJson = snapshotJson
        let nextTitle = usableTitle(title)
        if !nextTitle.isEmpty {
            rows[idx].title = nextTitle
        } else if usableTitle(rows[idx].title).isEmpty {
            rows[idx].title = "对话"
        }
        if !packId.isEmpty { rows[idx].packId = packId }
        if touchActivity { rows[idx].lastActivityAt = now }
        save(userId: userId, rows: rows)
    }

    static func updateTitle(userId: String, sessionId: String, title: String) {
        guard !userId.isEmpty, !sessionId.isEmpty, !usableTitle(title).isEmpty else { return }
        var rows = list(userId: userId)
        guard let idx = rows.firstIndex(where: { $0.id == sessionId }) else { return }
        rows[idx].title = usableTitle(title)
        save(userId: userId, rows: rows)
    }

    static func attachCourseCard(
        userId: String,
        sessionId: String,
        courseId: String,
        courseTitle: String,
        progress: Int,
        nodeId: String = "",
        now: TimeInterval = Date().timeIntervalSince1970
    ) {
        guard !userId.isEmpty, !sessionId.isEmpty, !courseId.isEmpty else { return }
        var rows = list(userId: userId)
        guard let idx = rows.firstIndex(where: { $0.id == sessionId }) else { return }
        rows[idx].courseId = courseId
        if !nodeId.isEmpty { rows[idx].nodeId = nodeId }
        rows[idx].courseTitle = courseTitle
        rows[idx].courseProgress = max(0, min(100, progress))
        rows[idx].hasCourseCard = true
        if usableTitle(rows[idx].title).isEmpty {
            rows[idx].title = usableTitle(courseTitle).isEmpty ? "对话" : usableTitle(courseTitle)
        }
        rows[idx].lastActivityAt = now
        save(userId: userId, rows: rows)
    }


    struct SessionCourseRef: Codable, Equatable {
        var courseId: String
        var packId: String
        var title: String
    }

    private static func sessionDir(_ sessionId: String) -> URL {
        let safe = sessionId.replacingOccurrences(of: "[^A-Za-z0-9._-]", with: "_", options: .regularExpression)
        let base = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
            ?? FileManager.default.temporaryDirectory
        return base.appendingPathComponent("chat-session-photos", isDirectory: true).appendingPathComponent(safe, isDirectory: true)
    }

    static func sessionPhotoURLs(sessionId: String) -> [URL] {
        guard !sessionId.isEmpty else { return [] }
        let dir = sessionDir(sessionId)
        let files = (try? FileManager.default.contentsOfDirectory(at: dir, includingPropertiesForKeys: nil)) ?? []
        return files.filter { $0.pathExtension.lowercased() == "jpg" }.sorted { $0.lastPathComponent < $1.lastPathComponent }
    }

    /// 把当时的照片复制到该会话自己的目录。已有副本时不覆盖。
    static func copyPhotosForSession(sessionId: String, sourceURLs: [URL]) -> [URL] {
        guard !sessionId.isEmpty else { return [] }
        let existing = sessionPhotoURLs(sessionId: sessionId)
        if !existing.isEmpty { return existing }
        let dir = sessionDir(sessionId)
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        var copied: [URL] = []
        for (index, url) in sourceURLs.prefix(5).enumerated() {
            let dest = dir.appendingPathComponent("\(index).jpg")
            if FileManager.default.fileExists(atPath: url.path) {
                try? FileManager.default.copyItem(at: url, to: dest)
            }
            if FileManager.default.fileExists(atPath: dest.path) { copied.append(dest) }
        }
        return copied
    }

    static func saveCourseRefs(sessionId: String, refs: [SessionCourseRef]) {
        guard !sessionId.isEmpty else { return }
        let dir = sessionDir(sessionId)
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        if let data = try? JSONEncoder().encode(refs) {
            try? data.write(to: dir.appendingPathComponent("courses.json"))
        }
    }

    static func loadCourseRefs(sessionId: String) -> [SessionCourseRef] {
        guard !sessionId.isEmpty else { return [] }
        let file = sessionDir(sessionId).appendingPathComponent("courses.json")
        guard let data = try? Data(contentsOf: file) else { return [] }
        return (try? JSONDecoder().decode([SessionCourseRef].self, from: data)) ?? []
    }

    static func saveVersionNames(sessionId: String, names: [String]) {
        guard !sessionId.isEmpty else { return }
        let dir = sessionDir(sessionId)
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        if let data = try? JSONEncoder().encode(names) {
            try? data.write(to: dir.appendingPathComponent("versions.json"))
        }
    }

    static func loadVersionNames(sessionId: String) -> [String] {
        guard !sessionId.isEmpty else { return [] }
        let file = sessionDir(sessionId).appendingPathComponent("versions.json")
        guard let data = try? Data(contentsOf: file) else { return [] }
        return (try? JSONDecoder().decode([String].self, from: data)) ?? []
    }

    static func remove(userId: String, sessionId: String) {
        guard !userId.isEmpty, !sessionId.isEmpty else { return }
        save(userId: userId, rows: list(userId: userId).filter { $0.id != sessionId })
    }

    static func encodeState(_ state: AiChatState) -> String {
        var root: [String: Any] = [
            "title": state.title,
            "phase": phaseName(state.phase),
            "mode": modeName(state.mode),
            "packName": state.packName,
            "packId": state.packId,
            "jobId": state.jobId,
            "practiceJobId": state.practiceJobId,
            "importMapReady": state.importMapReady,
            "firstMaterialId": state.firstMaterialId,
            "generatedCount": state.generatedCount,
            "failedCount": state.failedCount,
            "latestCardTitle": state.latestCardTitle,
            "photoCount": state.photoCount,
            "landingPinned": state.landingPinned,
        ]
        root["timeline"] = state.timeline.map { ["kind": timelineKindName($0.kind), "id": $0.id] }
        root["bubbles"] = state.bubbles.map {
            ["id": $0.id, "fromUser": $0.fromUser, "text": $0.text, "thinking": $0.thinking] as [String: Any]
        }
        root["retryCards"] = state.retryCards.map { ["id": $0.id, "enabled": $0.enabled] as [String: Any] }
        guard let data = try? JSONSerialization.data(withJSONObject: root, options: []),
              let text = String(data: data, encoding: .utf8) else { return "" }
        return text
    }

    static func decodeState(_ raw: String) -> AiChatState? {
        guard !raw.isEmpty,
              let data = raw.data(using: .utf8),
              let root = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else { return nil }
        var timeline: [AiChatTimelineEntry] = []
        if let arr = root["timeline"] as? [[String: Any]] {
            for o in arr {
                guard let kind = timelineKind(o["kind"] as? String), let id = o["id"] as? String else { continue }
                timeline.append(AiChatTimelineEntry(kind: kind, id: id))
            }
        }
        var bubbles: [AiChatBubble] = []
        if let arr = root["bubbles"] as? [[String: Any]] {
            for o in arr {
                guard let id = o["id"] as? String else { continue }
                bubbles.append(
                    AiChatBubble(
                        id: id,
                        fromUser: o["fromUser"] as? Bool ?? false,
                        text: o["text"] as? String ?? "",
                        thinking: o["thinking"] as? Bool ?? false
                    )
                )
            }
        }
        var retries: [AiChatRetryCard] = []
        if let arr = root["retryCards"] as? [[String: Any]] {
            for o in arr {
                guard let id = o["id"] as? String else { continue }
                retries.append(AiChatRetryCard(id: id, enabled: o["enabled"] as? Bool ?? false))
            }
        }
        var state = AiChatState()
        let title = root["title"] as? String ?? ""
        state.title = title.isEmpty ? "Qlutch AI" : title
        state.phase = phase(root["phase"] as? String) ?? .landing
        state.mode = mode(root["mode"] as? String) ?? .memory
        state.packName = root["packName"] as? String ?? ""
        state.packId = root["packId"] as? String ?? ""
        state.jobId = root["jobId"] as? String ?? ""
        state.practiceJobId = root["practiceJobId"] as? String ?? ""
        state.importMapReady = root["importMapReady"] as? Bool ?? false
        state.firstMaterialId = root["firstMaterialId"] as? String ?? ""
        state.generatedCount = root["generatedCount"] as? Int ?? 0
        state.failedCount = root["failedCount"] as? Int ?? 0
        state.latestCardTitle = root["latestCardTitle"] as? String ?? ""
        state.photoCount = root["photoCount"] as? Int ?? 0
        state.landingPinned = root["landingPinned"] as? Bool ?? false
        state.bubbles = bubbles
        state.retryCards = retries
        state.timeline = timeline
        return state
    }

    private static func resolveTitle(_ incoming: String, current: String) -> String {
        let next = usableTitle(incoming)
        if !next.isEmpty { return next }
        let kept = usableTitle(current)
        if !kept.isEmpty { return kept }
        return "对话"
    }

    private static func save(userId: String, rows: [LocalChatSession]) {
        guard let data = try? JSONEncoder().encode(rows) else { return }
        UserDefaults.standard.set(data, forKey: prefix + userId)
    }

    private static func phaseName(_ p: AiChatPhase) -> String {
        switch p {
        case .thinkingFirst: return "ThinkingFirst"
        case .landing: return "Landing"
        case .saveSheet: return "SaveSheet"
        case .generatingCards: return "GeneratingCards"
        case .mapReady: return "MapReady"
        case .failed: return "Failed"
        }
    }

    private static func phase(_ name: String?) -> AiChatPhase? {
        switch name {
        case "ThinkingFirst": return .thinkingFirst
        case "Landing": return .landing
        case "SaveSheet": return .saveSheet
        case "GeneratingCards": return .generatingCards
        case "MapReady": return .mapReady
        case "Failed": return .failed
        default: return nil
        }
    }

    private static func modeName(_ m: AiChatMode) -> String {
        switch m {
        case .memory: return "Memory"
        case .notes: return "Notes"
        case .stepByStep: return "StepByStep"
        }
    }

    private static func mode(_ name: String?) -> AiChatMode? {
        switch name {
        case "Memory": return .memory
        case "Notes": return .notes
        case "StepByStep": return .stepByStep
        default: return nil
        }
    }

    private static func timelineKindName(_ k: AiChatTimelineKind) -> String {
        switch k {
        case .landing: return "Landing"
        case .generation: return "Generation"
        case .retry: return "Retry"
        case .bubble: return "Bubble"
        case .courseCard: return "CourseCard"
        }
    }

    private static func timelineKind(_ name: String?) -> AiChatTimelineKind? {
        switch name {
        case "Landing": return .landing
        case "Generation": return .generation
        case "Retry": return .retry
        case "Bubble": return .bubble
        case "CourseCard": return .courseCard
        default: return nil
        }
    }
}
