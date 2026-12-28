package cn.com.qlutch.app.shell

import dev.qlutch.contract.CatalogFilters

internal data class PackCache(
    val mine: List<DemoDeck>,
    val publicRows: List<DemoDeck>,
    val officialRows: List<DemoDeck>,
    val filters: CatalogFilters?,
)

/**
 * tab 首页共用的进程内首屏缓存（单槽，按 accessToken 区分账号）：
 * 切 tab 后页面状态被重建，先从缓存同步回填上次内容（不再出现骨架屏），
 * 同时各页仍照常发请求在后台静态刷新；刷新失败不覆盖已有缓存。
 */
internal object ShellCache {
    private var token: String = ""
    private var account: ShellAccount? = null
    private var packs: PackCache? = null

    fun accountFor(accessToken: String): ShellAccount? =
        if (accessToken.isNotEmpty() && token == accessToken) account else null

    /**
     * 存账号快照并返回页面应展示的账号：
     * - 带 authMessage 的失效结果不写缓存（保留已有内容，交给登录过期流程）；
     * - 空壳（userId / 昵称 / 头像 / 金币都没有，通常是传输失败）不覆盖已有内容。
     */
    fun updateCoins(accessToken: String, coins: Long) {
        if (accessToken.isEmpty()) return
        switchToken(accessToken)
        val existing = account ?: return
        account = existing.copy(coins = coins)
    }

    fun storeAccount(accessToken: String, next: ShellAccount): ShellAccount {
        switchToken(accessToken)
        val existing = account
        if (next.authMessage != null) return existing ?: next
        if (next.isEmptyShell() && existing != null) return existing
        account = next
        return next
    }

    fun packsFor(accessToken: String): PackCache? =
        if (accessToken.isNotEmpty() && token == accessToken) packs else null

    fun storePacks(accessToken: String, snapshot: PackCache) {
        switchToken(accessToken)
        packs = snapshot
    }

    private fun switchToken(next: String) {
        if (next != token) {
            token = next
            account = null
            packs = null
        }
    }

    private fun ShellAccount.isEmptyShell(): Boolean =
        userId.isEmpty() && nickname.isEmpty() && avatarSlug == null && coins == null
}
