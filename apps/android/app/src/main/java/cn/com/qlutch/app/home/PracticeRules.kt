package cn.com.qlutch.app.home

internal object PracticeRules {
    const val LOADING = "加载中"
    const val MODE = "强化记忆"
    const val NEXT = "下一题"
    const val REVEAL = "答案"
    const val ASK_FRIEND_TOAST = "即将开放"
    const val SUBMIT = "提交"
    const val PENDING = "功能待开始"
    const val COOLDOWN = "专注恢复中，大约每 10 分钟回 1 颗"
    const val FOCUS_TITLE = "专注心耗尽"
    const val SKIP_COINS = "花费2000金币跳过"
    const val OPEN_VIP = "✦ 开通VIP"
    const val CONTINUE = "继续"
    const val HARD = "来一轮艰难模式"
    const val SPEED = "来一轮竞速模式"
    const val CHALLENGE = "用这套卡组挑战好友"
    const val HINT = "提示"
    const val ANSWER = "答案"
    const val SOLUTION = "解答"
    const val ASK_FRIEND = "求助好友"
    const val SHARE = "分享"
    const val FOLLOW = "追问"
    const val PLAIN = "小白解答"
    const val EXPERIENCE = "经验"
    const val ALPHA_FAILED = "无法解出奔跑动画的透明通道"
    const val NO_CURRENT = "当前没有要攻克的知识点"

    fun cardLine(count: Int): String = "$count 张题卡"

    fun primaryLabel(isLast: Boolean): String = NEXT

    fun primaryEnabled(selectedCount: Int): Boolean = true

    fun showConfetti(reduceMotion: Boolean): Boolean = !reduceMotion

    fun progress(answered: Int, total: Int): String = "$answered / $total"

    fun elapsedLabel(ms: Long): String {
        val seconds = (ms / 1000L).coerceAtLeast(0L)
        return "%d:%02d".format(seconds / 60L, seconds % 60L)
    }

    fun crystalLabel(state: String): String = when (state) {
        "mastered" -> "掌握"
        "half_cleared" -> "擦到一半"
        else -> state
    }

    fun breadcrumb(pack: String, chapter: String, point: String): String {
        return listOf(pack, chapter, point).filter { it.isNotBlank() }.joinToString(" · ")
    }

    fun trail(nodes: List<PackNodeView>, nodeId: String): String {
        val point = nodes.firstOrNull { it.id == nodeId } ?: return ""
        val chapter = nodes.firstOrNull { it.id == point.parentId }
        val pack = chapter?.let { node -> nodes.firstOrNull { it.id == node.parentId } }
        return breadcrumb(pack?.title.orEmpty(), chapter?.title.orEmpty(), point.title)
    }
}
