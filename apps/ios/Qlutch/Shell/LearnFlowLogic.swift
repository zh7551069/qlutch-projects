import Foundation

// C 契约 · 开始学习流程（v0.1.0-C · 2026-12-08）纯逻辑。Android 侧
// LearnFlowLogic.kt 与本文件同名同实现，测试断言双端源码一致。

enum LearnFlowNodeEntry {
    case start
    case resume
    case parked
}

enum LearnFlowLogic {
    /// 知识地图节点点击落点：is_current=继续；mastered=占位；
    /// half_cleared/dusty（进度环）=继续；其余（灰嫩芽）=开始。
    static func nodeEntry(crystal: String?, isCurrent: Bool) -> LearnFlowNodeEntry {
        if isCurrent { return .resume }
        switch crystal {
        case "mastered":
            return .parked
        case "half_cleared", "dusty":
            return .resume
        default:
            return .start
        }
    }

    /// 弹层B/C 卡片副题：「N 题卡」。
    static func cardLine(_ count: Int) -> String { "\(count) 题卡" }

    /// 弹层搜索：空串放行全部；其余大小写不敏感包含。
    static func matches(_ title: String, query: String) -> Bool {
        let trimmed = query.trimmingCharacters(in: .whitespaces)
        if trimmed.isEmpty { return true }
        return title.localizedCaseInsensitiveContains(trimmed)
    }
}
