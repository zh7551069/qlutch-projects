import Foundation

/// 首页快照的进程内缓存（单槽，按 accessToken 区分账号）：
/// 首页 tab 切走再切回时页面会重建，先从缓存同步回填上次的展示数据（不再出现骨架屏），
/// 同时照常发请求在后台静态刷新；刷新失败不覆盖已有缓存。
final class HomeV1Cache: @unchecked Sendable {
    static let shared = HomeV1Cache()

    private var token = ""
    private var presentation: HomePresentation?
    private var packs: [KnownPack] = []

    func peek(_ accessToken: String) -> (presentation: HomePresentation, packs: [KnownPack])? {
        guard !accessToken.isEmpty, token == accessToken, let cached = presentation else { return nil }
        return (cached, packs)
    }

    func store(_ accessToken: String, presentation: HomePresentation, packs: [KnownPack]) {
        guard !accessToken.isEmpty else { return }
        token = accessToken
        self.presentation = presentation
        self.packs = packs
    }

    func updateCoins(_ accessToken: String, _ coins: Int) {
        guard !accessToken.isEmpty, token == accessToken else { return }
        guard var current = presentation else { return }
        current.origin = HomeRules.originServer
        current.coins = String(coins)
        presentation = current
    }
}
