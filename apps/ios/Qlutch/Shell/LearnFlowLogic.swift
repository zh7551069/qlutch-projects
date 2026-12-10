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

    /// 「我的知识包」只在选择知识包打开、且已登录时拉取。
    /// 选择学习方式会在点「开始学习」时关掉，不能当这次请求的宿主。
    static func loadsMyPacks(packPickOpen: Bool, accessToken: String) -> Bool {
        packPickOpen && !accessToken.isEmpty
    }

    /// 成功的 mine 结果写进选择知识包：保留已选 id，否则选第一项。
    /// 失败返回 nil，调用方保持当前列表。
    static func applyMineCatalog<Row>(
        ok: Bool,
        rows: [Row]?,
        id: (Row) -> String,
        selectedId: String?
    ) -> MineCatalogApply<Row>? {
        guard ok else { return nil }
        let list = rows ?? []
        return MineCatalogApply(rows: list, selectedId: selectedId ?? list.first.map(id))
    }

    /// 选择知识包「开始学习」目标 id：已选非空优先，否则列表第一项；都没有则 nil（toast 占位）。
    static func resolveStartPackId(selectedId: String?, firstId: String?) -> String? {
        if let selectedId, !selectedId.isEmpty { return selectedId }
        if let firstId, !firstId.isEmpty { return firstId }
        return nil
    }
}

struct MineCatalogApply<Row> {
    let rows: [Row]
    let selectedId: String?
}
