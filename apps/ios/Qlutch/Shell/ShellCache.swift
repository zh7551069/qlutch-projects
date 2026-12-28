import SwiftUI

struct PackCache {
    var mine: [DemoDeck]
    var publicRows: [DemoDeck]
    var officialRows: [DemoDeck]
    var filters: CatalogFilters?
}

/// tab 首页共用的进程内首屏缓存（单槽，按 accessToken 区分账号）：
/// 切 tab 后页面状态被重建，先从缓存同步回填上次内容（不再出现骨架屏），
/// 同时各页仍照常发请求在后台静态刷新；刷新失败不覆盖已有缓存。
final class ShellCache: @unchecked Sendable {
    static let shared = ShellCache()

    private var token = ""
    private var account: ShellAccount?
    private var packs: PackCache?

    func account(for accessToken: String) -> ShellAccount? {
        guard !accessToken.isEmpty, token == accessToken else { return nil }
        return account
    }

    /// 存账号快照并返回页面应展示的账号：空壳（userId / 昵称 / 头像 / 金币都没有，通常是传输失败）不覆盖已有内容。
    @discardableResult
    func storeAccount(_ accessToken: String, _ next: ShellAccount) -> ShellAccount {
        guard !accessToken.isEmpty else { return next }
        switchToken(accessToken)
        if next.isEmptyShell, let existing = account { return existing }
        account = next
        return next
    }

    func updateCoins(_ accessToken: String, _ coins: Int) {
        guard !accessToken.isEmpty else { return }
        switchToken(accessToken)
        guard var existing = account else { return }
        existing.coins = coins
        account = existing
    }

    func packs(for accessToken: String) -> PackCache? {
        guard !accessToken.isEmpty, token == accessToken else { return nil }
        return packs
    }

    func storePacks(_ accessToken: String, _ snapshot: PackCache) {
        guard !accessToken.isEmpty else { return }
        switchToken(accessToken)
        packs = snapshot
    }

    private func switchToken(_ next: String) {
        if next != token {
            token = next
            account = nil
            packs = nil
        }
    }
}

private extension ShellAccount {
    var isEmptyShell: Bool { userId.isEmpty && nickname.isEmpty && coins == nil && avatarSlug == nil }
}
