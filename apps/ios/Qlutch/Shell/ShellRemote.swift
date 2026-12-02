import Foundation

struct ShellLoad<T> {
    var value: T?
    var ok = false
    var code = ""
    var message = ""
}

enum ShellRemote {
    static func freshKey() -> String { UUID().uuidString }

    static func mine(bearer: String) async -> ShellLoad<[CatalogPack]> {
        await catalog { cursor in
            try await QlutchClient(baseURL: ApiConfig.baseURL).listMyKnowledgeCatalog(cursor: cursor, bearer: bearer)
        }
    }

    static func publicCatalog(bearer: String, levelId: String, subjectId: String, schoolId: String) async -> ShellLoad<[CatalogPack]> {
        await catalog { cursor in
            try await QlutchClient(baseURL: ApiConfig.baseURL).listPublicKnowledgeCatalog(
                cursor: cursor,
                level_id: levelId.isEmpty ? nil : levelId,
                subject_id: subjectId.isEmpty ? nil : subjectId,
                school_id: schoolId.isEmpty ? nil : schoolId,
                bearer: bearer
            )
        }
    }

    static func official(bearer: String) async -> ShellLoad<[CatalogPack]> {
        await catalog { cursor in
            try await QlutchClient(baseURL: ApiConfig.baseURL).listOfficialKnowledgeCatalog(cursor: cursor, bearer: bearer)
        }
    }

    static func filters(bearer: String) async -> ShellLoad<CatalogFilters> {
        do {
            let response = try await QlutchClient(baseURL: ApiConfig.baseURL).listKnowledgeCatalogFilters(bearer: bearer)
            if response.statusCode == 200 { return ShellLoad(value: response.body, ok: true) }
            return ShellLoad(message: "服务暂时不可用")
        } catch {
            return ShellLoad(message: "服务暂时不可用")
        }
    }

    static func coins(bearer: String) async -> ShellLoad<Int> {
        do {
            let response = try await QlutchClient(baseURL: ApiConfig.baseURL).getHome(bearer: bearer)
            if response.statusCode == 200 { return ShellLoad(value: response.body.wallet.coins, ok: true) }
            return ShellLoad(message: "服务暂时不可用")
        } catch {
            return ShellLoad(message: "服务暂时不可用")
        }
    }

    static func chats(bearer: String) async -> ShellLoad<[ChatSummary]> {
        do {
            let response = try await QlutchClient(baseURL: ApiConfig.baseURL).listChats(bearer: bearer)
            if response.statusCode == 200 { return ShellLoad(value: response.body.items, ok: true) }
            return ShellLoad(message: "服务暂时不可用")
        } catch {
            return ShellLoad(message: "服务暂时不可用")
        }
    }

    static func messages(bearer: String, conversationId: String) async -> ShellLoad<[ChatMessage]> {
        do {
            let response = try await QlutchClient(baseURL: ApiConfig.baseURL).listChatMessages(conversation_id: conversationId, bearer: bearer)
            if response.statusCode == 200 { return ShellLoad(value: response.body.items, ok: true) }
            return ShellLoad(message: "服务暂时不可用")
        } catch {
            return ShellLoad(message: "服务暂时不可用")
        }
    }

    static func inviteLink(bearer: String) async -> ShellLoad<SocialInviteLink> {
        do {
            let response = try await QlutchClient(baseURL: ApiConfig.baseURL).getSocialInviteLink(bearer: bearer)
            if response.statusCode == 200 { return ShellLoad(value: response.body, ok: true) }
            return ShellLoad(message: "服务暂时不可用")
        } catch {
            return ShellLoad(message: "服务暂时不可用")
        }
    }

    static func put(_ url: URL, headers: [String: String], data: Data) async -> Bool {
        var request = URLRequest(url: url)
        request.httpMethod = "PUT"
        request.httpBody = data
        headers.forEach { request.setValue($0.value, forHTTPHeaderField: $0.key) }
        do {
            let (_, response) = try await URLSession.shared.data(for: request)
            let status = (response as? HTTPURLResponse)?.statusCode ?? 0
            return (200..<300).contains(status)
        } catch {
            return false
        }
    }

    static func post<T: Encodable>(_ path: String, key: String, bearer: String, body: T) async -> ShellLoad<Data> {
        await send("POST", path, key: key, bearer: bearer, body: body)
    }

    static func patch<T: Encodable>(_ path: String, key: String, bearer: String, body: T) async -> ShellLoad<Data> {
        await send("PATCH", path, key: key, bearer: bearer, body: body)
    }

    private static func catalog(_ load: (String?) async throws -> APIResponse<CatalogPackList>) async -> ShellLoad<[CatalogPack]> {
        var rows: [CatalogPack] = []
        var cursor: String? = nil
        for _ in 0..<5 {
            do {
                let response = try await load(cursor)
                guard response.statusCode == 200 else { return ShellLoad(message: "服务暂时不可用") }
                rows.append(contentsOf: response.body.items)
                if response.body.next_cursor.isEmpty { return ShellLoad(value: rows, ok: true) }
                cursor = response.body.next_cursor
            } catch {
                return ShellLoad(message: "服务暂时不可用")
            }
        }
        return ShellLoad(value: rows, ok: true)
    }

    private static func send<T: Encodable>(_ method: String, _ path: String, key: String, bearer: String, body: T) async -> ShellLoad<Data> {
        let root = ApiConfig.baseURL.absoluteString.trimmingCharacters(in: CharacterSet(charactersIn: "/"))
        guard let url = URL(string: root + path) else { return ShellLoad(message: "服务暂时不可用") }
        var request = URLRequest(url: url)
        request.httpMethod = method
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        if !bearer.isEmpty { request.setValue("Bearer \(bearer)", forHTTPHeaderField: "Authorization") }
        if !key.isEmpty { request.setValue(key, forHTTPHeaderField: "Idempotency-Key") }
        request.httpBody = try? JSONEncoder().encode(body)
        do {
            let (data, response) = try await URLSession.shared.data(for: request)
            let status = (response as? HTTPURLResponse)?.statusCode ?? 0
            if (200..<300).contains(status) { return ShellLoad(value: data, ok: true) }
            let parsed = parseError(data)
            return ShellLoad(ok: false, code: parsed.0, message: parsed.1.isEmpty ? "服务暂时不可用" : parsed.1)
        } catch {
            return ShellLoad(message: "服务暂时不可用")
        }
    }

    private static func parseError(_ data: Data) -> (String, String) {
        guard let root = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
              let error = root["error"] as? [String: Any] else { return ("", "") }
        return (error["code"] as? String ?? "", error["message"] as? String ?? "")
    }
}
