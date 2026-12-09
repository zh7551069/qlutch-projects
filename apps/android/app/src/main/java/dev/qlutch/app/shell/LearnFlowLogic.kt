package dev.qlutch.app.shell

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
}
