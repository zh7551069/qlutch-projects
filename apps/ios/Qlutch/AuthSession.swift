import Foundation
import Combine

/// 登录会话（A1 身份契约）：access token 15 分钟、refresh token 30 天（刷新时旋转，旧的作废）。
///
/// - 持久化在 UserDefaults（`qlutch.session.*`）：关掉 App 再打开仍判定「已登录」直接进首页；
/// - `storageKey` 是本次登录的「首枚 access token」，页面层一路传的 accessToken 就是它（本地存储 key 不随刷新变化）；
/// - `bearer(_:)` / `validBearer(_:)` 给网络层用：传入非空时换成当前有效的 access token（过期则先用 refresh 换新）；
/// - `refresh(stale:)`：单飞刷新（POST /v1/identity/session/refresh）；400/401 拒绝 → 清空会话；
/// - `logout()`：本地立即清空，后台尽力 `POST /v1/identity/session/revoke`（Bearer access + refresh_token）。
final class AuthSession: ObservableObject, @unchecked Sendable {
    static let shared = AuthSession()

    /// 会话被清空（刷新失败 / 登出）时自增；RootView 监听它回到登录流程。
    @Published private(set) var sessionGeneration = 0

    private let defaults = UserDefaults.standard
    private let keyAccess = "qlutch.session.access_token"
    private let keyRefresh = "qlutch.session.refresh_token"
    private let keyExpiresAt = "qlutch.session.expires_at_ms"
    private let keyStorage = "qlutch.session.storage_key"
    private let refreshPath = "/v1/identity/session/refresh"
    private let revokePath = "/v1/identity/session/revoke"
    /// 到期前 60 秒即视为过期。
    static let skewMs: Double = 60_000

    private let lock = NSLock()
    private var loaded = false
    private var access = ""
    private var refreshToken = ""
    private var expiresAtMs: Double = 0
    private var storage = ""
    private var refreshTask: Task<String?, Never>?

    private init() {}

    // MARK: - 读写（同步、加锁）

    /// 同步加锁入口（锁内不留挂起点）。
    private func locked<T>(_ body: () -> T) -> T {
        lock.lock()
        defer { lock.unlock() }
        if !loaded {
            loaded = true
            access = defaults.string(forKey: keyAccess) ?? ""
            refreshToken = defaults.string(forKey: keyRefresh) ?? ""
            expiresAtMs = defaults.double(forKey: keyExpiresAt)
            storage = defaults.string(forKey: keyStorage) ?? ""
            if storage.isEmpty { storage = access }
        }
        return body()
    }

    private func persistLocked() {
        defaults.set(access, forKey: keyAccess)
        defaults.set(refreshToken, forKey: keyRefresh)
        defaults.set(expiresAtMs, forKey: keyExpiresAt)
        defaults.set(storage, forKey: keyStorage)
    }

    var hasSession: Bool {
        locked { !access.isEmpty || !refreshToken.isEmpty }
    }

    /// 本次登录的首枚 access token（页面层传递 / 本地存储 key）。
    func storageKey() -> String {
        locked { storage.isEmpty ? access : storage }
    }

    func currentAccess() -> String {
        locked { access }
    }

    func currentRefresh() -> String {
        locked { refreshToken }
    }

    /// 纯函数：access token 是否已到（或临近）过期。
    static func isExpired(nowMs: Double, expiresAtMs: Double, skewMs: Double = AuthSession.skewMs) -> Bool {
        expiresAtMs > 0 && nowMs + skewMs >= expiresAtMs
    }

    /// 登录 / 刷新成功：保存新的一对令牌。storageKey 在首次登录时固定，之后刷新轮换保持不变。
    func save(accessToken: String, refreshToken newRefresh: String, expiresIn: TimeInterval) {
        if accessToken.isEmpty { return }
        locked {
            access = accessToken
            refreshToken = newRefresh
            expiresAtMs = Date().timeIntervalSince1970 * 1000 + max(0, expiresIn) * 1000
            if storage.isEmpty { storage = accessToken }
            persistLocked()
        }
    }

    func clear() {
        locked {
            access = ""
            refreshToken = ""
            expiresAtMs = 0
            storage = ""
            defaults.removeObject(forKey: keyAccess)
            defaults.removeObject(forKey: keyRefresh)
            defaults.removeObject(forKey: keyExpiresAt)
            defaults.removeObject(forKey: keyStorage)
        }
    }

    private func clearAndNotify() {
        clear()
        DispatchQueue.main.async { [weak self] in
            guard let self else { return }
            self.sessionGeneration += 1
        }
    }

    // MARK: - 网络层用

    /// 调用方传入的 bearer 非空时，换成当前有效的 access token（刷新后调用方手里可能还是旧值）。
    func bearer(_ passed: String) -> String {
        if passed.isEmpty { return "" }
        return locked { access.isEmpty ? passed : access }
    }

    /// 调接口前取有效 access token：已过期（含 60 秒提前量）且 refresh 有效时先刷新；
    /// 刷新被服务端拒绝则返回原 token（会话已清空，RootView 会回到登录流程）。
    func validBearer(_ passed: String) async -> String {
        if passed.isEmpty { return "" }
        let snapshot = locked { (access: access, expiresAt: expiresAtMs) }
        let effective = snapshot.access.isEmpty ? passed : snapshot.access
        let expiring = AuthSession.isExpired(nowMs: Date().timeIntervalSince1970 * 1000, expiresAtMs: snapshot.expiresAt)
        if expiring, let fresh = await refresh(stale: effective) { return fresh }
        return effective
    }

    /// 用 refresh_token 换新的一对令牌（单飞）。返回新的 access token；失败返回 nil。
    /// - 已有别的请求刚刷新过（当前 access 与 `stale` 不同）：直接返回当前 access；
    /// - 服务端 400/401/403 拒绝 refresh：清空会话并通知（RootView 回登录流程）；
    /// - 传输失败：保留会话，只返回 nil。
    func refresh(stale: String) async -> String? {
        enum Step {
            case done(String)
            case missing
            case wait(Task<String?, Never>)
            case start(Task<String?, Never>)
        }
        let step: Step = locked {
            if !access.isEmpty && access != stale { return .done(access) }
            if let task = refreshTask { return .wait(task) }
            let rt = refreshToken
            if rt.isEmpty { return .missing }
            let task = Task<String?, Never> { [weak self] in
                guard let self else { return nil }
                return await self.performRefresh(rt)
            }
            refreshTask = task
            return .start(task)
        }
        switch step {
        case .done(let value):
            return value
        case .missing:
            return nil
        case .wait(let task), .start(let task):
            let result = await task.value
            locked { refreshTask = nil }
            return result
        }
    }

    private func performRefresh(_ rt: String) async -> String? {
        guard let url = URL(string: ApiConfig.baseURL.absoluteString.trimmingCharacters(in: CharacterSet(charactersIn: "/")) + refreshPath) else {
            return nil
        }
        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.timeoutInterval = 8
        request.httpBody = try? JSONSerialization.data(withJSONObject: ["refresh_token": rt])
        do {
            let (data, response) = try await URLSession.shared.data(for: request)
            let status = (response as? HTTPURLResponse)?.statusCode ?? 0
            if status == 200, let session = try? JSONDecoder().decode(SessionResponse.self, from: data) {
                save(accessToken: session.access_token, refreshToken: session.refresh_token, expiresIn: TimeInterval(session.expires_in))
                return session.access_token
            }
            if status == 400 || status == 401 || status == 403 {
                clearAndNotify()
            }
            return nil
        } catch {
            return nil
        }
    }

    /// 退出登录：本地立即清空并通知 RootView 回登录页；revoke 放后台尽力而为。
    func logout() {
        let old: (access: String, refresh: String) = locked { (access, refreshToken) }
        clearAndNotify()
        if old.access.isEmpty && old.refresh.isEmpty { return }
        let path = revokePath
        Task.detached {
            let base = ApiConfig.baseURL.absoluteString.trimmingCharacters(in: CharacterSet(charactersIn: "/"))
            guard let url = URL(string: base + path) else { return }
            var request = URLRequest(url: url)
            request.httpMethod = "POST"
            request.setValue("application/json", forHTTPHeaderField: "Accept")
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
            request.timeoutInterval = 8
            if !old.access.isEmpty { request.setValue("Bearer \(old.access)", forHTTPHeaderField: "Authorization") }
            request.httpBody = try? JSONSerialization.data(withJSONObject: ["refresh_token": old.refresh])
            _ = try? await URLSession.shared.data(for: request)
        }
    }
}
