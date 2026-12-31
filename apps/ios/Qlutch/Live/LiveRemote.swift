import Foundation

enum LiveRemote {
    static func create(accessToken: String, packId: String? = nil) async -> LiveCall {
        var body: [String: Any] = [:]
        if let packId, !packId.isEmpty { body["pack_id"] = packId }
        return await request("POST", "/v1/live/rooms", token: accessToken, body: body)
    }

    static func join(accessToken: String, code: String) async -> LiveCall {
        await request("POST", "/v1/live/rooms/join", token: accessToken, body: ["code": code.trimmingCharacters(in: .whitespacesAndNewlines).uppercased()])
    }

    static func get(accessToken: String, roomId: String) async -> LiveCall {
        await request("GET", "/v1/live/rooms/" + roomId, token: accessToken, body: nil)
    }

    static func patch(accessToken: String, roomId: String, body: [String: Any]) async -> LiveCall {
        await request("PATCH", "/v1/live/rooms/" + roomId, token: accessToken, body: body)
    }

    static func start(accessToken: String, roomId: String) async -> LiveCall {
        await request("POST", "/v1/live/rooms/" + roomId + "/start", token: accessToken, body: [:])
    }

    static func answer(accessToken: String, roomId: String, choice: Int) async -> LiveCall {
        await request("POST", "/v1/live/rooms/" + roomId + "/answer", token: accessToken, body: ["choice": choice])
    }

    static func advance(accessToken: String, roomId: String) async -> LiveCall {
        await request("POST", "/v1/live/rooms/" + roomId + "/advance", token: accessToken, body: [:])
    }

    static func power(accessToken: String, roomId: String, kind: String, targetUserId: String? = nil) async -> LiveCall {
        var body: [String: Any] = ["kind": kind]
        if let targetUserId, !targetUserId.isEmpty { body["target_user_id"] = targetUserId }
        return await request("POST", "/v1/live/rooms/" + roomId + "/power", token: accessToken, body: body)
    }

    static func bet(accessToken: String, roomId: String, amount: Int, predictCorrect: Bool) async -> LiveCall {
        await request("POST", "/v1/live/rooms/" + roomId + "/bet", token: accessToken, body: ["amount": amount, "predict_correct": predictCorrect])
    }

    static func postMessage(accessToken: String, roomId: String, text: String) async -> LiveCall {
        await request("POST", "/v1/live/rooms/" + roomId + "/messages", token: accessToken, body: ["text": text])
    }

    static func postReaction(accessToken: String, roomId: String, emoji: String) async -> LiveCall {
        await request("POST", "/v1/live/rooms/" + roomId + "/reactions", token: accessToken, body: ["emoji": emoji])
    }

    static func leave(accessToken: String, roomId: String) async -> LiveCall {
        await request("POST", "/v1/live/rooms/" + roomId + "/leave", token: accessToken, body: [:])
    }

    static func returnLobby(accessToken: String, roomId: String) async -> LiveCall {
        await request("POST", "/v1/live/rooms/" + roomId + "/return-lobby", token: accessToken, body: [:])
    }

    static func round2(accessToken: String, roomId: String) async -> LiveCall {
        await request("POST", "/v1/live/rooms/" + roomId + "/round2", token: accessToken, body: [:])
    }

    static func pollEvents(accessToken: String, roomId: String, running: LockedFlag, onRoom: @escaping @MainActor (LiveRoom) -> Void) {
        Task { @MainActor in
            while running.value {
                let call = await LiveRemote.get(accessToken: accessToken, roomId: roomId)
                if let room = call.room {
                    onRoom(room)
                }
                try? await Task.sleep(nanoseconds: 1_500_000_000)
            }
        }
    }

    private static func request(_ method: String, _ path: String, token: String, body: [String: Any]?) async -> LiveCall {
        let effective = await AuthSession.shared.validBearer(token)
        let first = await once(method, path, token: effective, body: body)
        if first.status == 401 && first.code == "AUTH_EXPIRED" {
            if let fresh = await AuthSession.shared.refresh(stale: effective) {
                return await once(method, path, token: fresh, body: body)
            }
            if AuthSession.shared.hasSession {
                return LiveCall(status: 0, text: "", message: LiveRules.network)
            }
        }
        return first
    }

    private static func once(_ method: String, _ path: String, token: String, body: [String: Any]?) async -> LiveCall {
        let root = ApiConfig.baseURL.absoluteString.hasSuffix("/") ? String(ApiConfig.baseURL.absoluteString.dropLast()) : ApiConfig.baseURL.absoluteString
        guard let url = URL(string: root + path) else {
            return LiveCall(status: 0, text: "", message: LiveRules.network)
        }
        var req = URLRequest(url: url)
        req.httpMethod = method
        req.setValue("application/json", forHTTPHeaderField: "Accept")
        if !token.isEmpty {
            req.setValue("Bearer " + token, forHTTPHeaderField: "Authorization")
        }
        if let body {
            req.httpBody = try? JSONSerialization.data(withJSONObject: body)
            req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        }
        do {
            let (data, response) = try await URLSession.shared.data(for: req)
            let status = (response as? HTTPURLResponse)?.statusCode ?? 0
            let text = String(data: data, encoding: .utf8) ?? ""
            if (200...299).contains(status) {
                return LiveCall(status: status, text: text, room: LiveJSON.room(from: text))
            }
            let err = ((try? JSONSerialization.jsonObject(with: data) as? [String: Any])?["error"] as? [String: Any])
            let code = err?["code"] as? String ?? ""
            let message = err?["message"] as? String ?? ""
            return LiveCall(status: status, text: text, code: code, message: message)
        } catch {
            return LiveCall(status: 0, text: "", message: LiveRules.network)
        }
    }
}

final class LockedFlag: @unchecked Sendable {
    private let lock = NSLock()
    private var _value = true
    var value: Bool {
        get { lock.lock(); defer { lock.unlock() }; return _value }
        set { lock.lock(); _value = newValue; lock.unlock() }
    }
}
