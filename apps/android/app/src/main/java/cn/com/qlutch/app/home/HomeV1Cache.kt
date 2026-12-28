package cn.com.qlutch.app.home

/**
 * 首页快照的进程内缓存（单槽，按 accessToken 区分账号）：
 * 首页 tab 切走再切回时页面会重建，先从缓存同步回填上次的展示数据（不再出现骨架屏），
 * 同时照常发请求在后台静态刷新；刷新失败不覆盖已有缓存。
 */
internal object HomeV1Cache {
    private var token: String = ""
    private var presentation: HomePresentation? = null
    private var packs: List<KnownPack> = emptyList()

    fun peek(accessToken: String): Pair<HomePresentation, List<KnownPack>>? {
        if (accessToken.isEmpty() || token != accessToken) return null
        val cached = presentation ?: return null
        return cached to packs
    }

    fun store(accessToken: String, presentation: HomePresentation, packs: List<KnownPack>) {
        if (accessToken.isEmpty()) return
        token = accessToken
        this.presentation = presentation
        this.packs = packs
    }

    fun updateCoins(accessToken: String, coins: Int) {
        if (accessToken.isEmpty() || token != accessToken) return
        val current = presentation ?: return
        presentation = current.copy(origin = HomeRules.ORIGIN_SERVER, coins = coins.toString())
    }
}
