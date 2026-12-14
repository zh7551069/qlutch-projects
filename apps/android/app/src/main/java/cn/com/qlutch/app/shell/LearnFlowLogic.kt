package cn.com.qlutch.app.shell

// C 契约 · 开始学习流程（v0.1.0-C · 2026-12-08）纯逻辑。iOS 侧
// LearnFlowLogic.swift 与本文件同名同实现，测试断言双端源码一致。

internal enum class LearnFlowNodeEntry {
    START,
    RESUME,
    PARKED,
}

internal object LearnFlowLogic {
    /** 知识地图节点点击落点：is_current=继续；mastered=占位；half_cleared/dusty（进度环）=继续；其余（灰嫩芽）=开始。 */
    fun nodeEntry(crystal: String?, isCurrent: Boolean): LearnFlowNodeEntry = when {
        isCurrent -> LearnFlowNodeEntry.RESUME
        crystal == "mastered" -> LearnFlowNodeEntry.PARKED
        crystal == "half_cleared" || crystal == "dusty" -> LearnFlowNodeEntry.RESUME
        else -> LearnFlowNodeEntry.START
    }

    /** 弹层B/C 卡片副题：「N 题卡」。 */
    fun cardLine(count: Int): String = "$count 题卡"

    /** 弹层搜索：空串放行全部；其余大小写不敏感包含。 */
    fun matches(title: String, query: String): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return true
        return title.contains(trimmed, ignoreCase = true)
    }

    /**
     * 「我的知识包」只在选择知识包打开、且已登录时拉取。
     * 选择学习方式会在点「开始学习」时关掉，不能当这次请求的宿主。
     */
    fun loadsMyPacks(packPickOpen: Boolean, accessToken: String): Boolean =
        packPickOpen && accessToken.isNotEmpty()

    /**
     * 成功的 mine 结果写进选择知识包：保留已选 id，否则选第一项。
     * 失败返回 null，调用方保持当前列表。
     */
    fun <T> applyMineCatalog(
        ok: Boolean,
        rows: List<T>?,
        idOf: (T) -> String,
        selectedId: String?,
    ): MineCatalogApply<T>? {
        if (!ok) return null
        val list = rows.orEmpty()
        return MineCatalogApply(list, selectedId ?: list.firstOrNull()?.let(idOf))
    }

    /**
     * 选择知识包「开始学习」目标 id：已选非空优先，否则列表第一项；都没有则 null（toast 占位）。
     */
    fun resolveStartPackId(selectedId: String?, firstId: String?): String? {
        val selected = selectedId?.takeIf { it.isNotEmpty() }
        if (selected != null) return selected
        return firstId?.takeIf { it.isNotEmpty() }
    }
}

internal data class MineCatalogApply<T>(val rows: List<T>, val selectedId: String?)
