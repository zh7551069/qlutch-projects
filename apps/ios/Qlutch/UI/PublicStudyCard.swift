import SwiftUI

/// 「继续学」卡片左侧图形的两种类型。
enum StudyArt: Equatable {
    /// 进度环（代表刷题卡进度）：左侧用立体进度环公共组件 FacetedProgressRing。
    case ring(percent: Int, showsLabel: Bool)
    /// 课程卡片：左侧用知识包详情「知识地图」节点图标（多状态）。
    case node(face: StudyNodeFace, percent: Int?)
}

/// 知识地图节点图标的四种状态（与知识包详情 PathFace 一一对应）。
enum StudyNodeFace: Equatable {
    case done
    case sprout
    case sproutMuted
    case progress
}

/// 「继续学」列表的一条：左侧 art 决定卡片类型，点击回到对应知识包。
struct StudyResumeItem: Identifiable, Equatable {
    var id: String
    var packId: String
    var title: String
    var subtitle: String
    var art: StudyArt
}

/// 把首页「接着学」（study_continue）折成选择课程弹框里的「继续学」卡片：
/// - 刷题卡进行中（half_cleared / dusty，或未给状态时按进度 0<p<100）→ 进度环，带百分比；
/// - mastered → 课程卡片·已完成（对勾）；sprout → 课程卡片·进行中（嫩芽）；unlearned / 空 → 课程卡片·未开始（灰芽）。
/// 最多 maxItems 条。
enum StudyResumeLogic {
    static let title = "继续学"
    static let maxItems = 4

    static func jumpBackIn(_ continues: [ContinueCard]) -> [StudyResumeItem] {
        continues.filter { $0.kind != "course" && !$0.packId.isEmpty }.prefix(maxItems).enumerated().map { index, card in
            let percent = min(max(card.percent, 0), 100)
            return StudyResumeItem(
                id: "\(card.title)#\(index)",
                packId: card.packId,
                title: card.title,
                subtitle: card.activity,
                art: art(state: card.state, percent: percent)
            )
        }
    }

    static func art(state: String?, percent: Int) -> StudyArt {
        switch resolve(state, percent) {
        case "mastered": return .node(face: .done, percent: percent)
        case "sprout": return .node(face: .sprout, percent: percent)
        case "unlearned": return .node(face: .sproutMuted, percent: percent)
        default: return .ring(percent: percent, showsLabel: true)
        }
    }

    /// 选择课程弹框「继续学」的数据：
    /// - 首页快照来自服务端（origin = server）时只用真实「接着学」条目（空则不显示模块）；
    /// - 离线演示 / 快照不可用（无缓存或传输失败）时用 demo() 示例数据，覆盖多种卡片类型与节点状态。
    static func resume(_ presentation: HomePresentation?) -> [StudyResumeItem] {
        let real = jumpBackIn(presentation?.continues ?? [])
        if !real.isEmpty || presentation?.origin == HomeRules.originServer { return real }
        return demo()
    }

    /// 多种卡片类型的示例数据：进度环（4% / 82%）与课程卡片（嫩芽 / 对勾 / 灰芽 / 知识地图进度环节点 62%）。
    static func demo() -> [StudyResumeItem] {
        [
            StudyResumeItem(id: "demo_sprout", packId: "", title: "辅助编程到自主交付", subtitle: "Step-by-step lesson", art: .node(face: .sprout, percent: 40)),
            StudyResumeItem(id: "demo_ring_small", packId: "", title: "辅助编程到自主交付", subtitle: "Step-by-step lesson", art: .ring(percent: 4, showsLabel: true)),
            StudyResumeItem(id: "demo_done", packId: "", title: "量子力学入门", subtitle: "练习 · 力学", art: .node(face: .done, percent: 100)),
            StudyResumeItem(id: "demo_muted", packId: "", title: "英语词汇", subtitle: "练习 · 词汇", art: .node(face: .sproutMuted, percent: 0)),
            StudyResumeItem(id: "demo_node_progress", packId: "", title: "线性代数", subtitle: "练习 · 矩阵", art: .node(face: .progress, percent: 62)),
            StudyResumeItem(id: "demo_ring_large", packId: "", title: "概率论与数理统计", subtitle: "练习 · 随机变量", art: .ring(percent: 82, showsLabel: true)),
        ]
    }

    private static func resolve(_ state: String?, _ percent: Int) -> String {
        switch state {
        case "mastered", "sprout", "unlearned", "half_cleared", "dusty":
            return state ?? ""
        default:
            if percent >= 100 { return "mastered" }
            if percent <= 0 { return "unlearned" }
            if percent < 40 { return "dusty" }
            return "half_cleared"
        }
    }
}

let studyInk = Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255)
let studyLine = Color(red: 228 / 255, green: 229 / 255, blue: 231 / 255)
let studySelected = Color(red: 0, green: 191 / 255, blue: 166 / 255)
/// 进度环中心百分比：原始截图 = 绿色 #17A34A、墨迹高 ≈9 设计 pt（字号 12.5）。
let studyRingLabel = Color(red: 23 / 255, green: 163 / 255, blue: 74 / 255)
let studyRingLabelSize: CGFloat = 12.5

/// 卡片尺寸（设计 pt，乘 scale 后使用）：
let studyCardHeight: CGFloat = 92
let studyCardRadius: CGFloat = 24
let studyCardPad: CGFloat = 14
let studyCardGap: CGFloat = 10
/// 左侧图形槽 64；课程卡片图标 60.4（素材铺满盒）；进度环盒 70（渲染外径 ≈ 60.3）。
let studyIconSlot: CGFloat = 64
let studyNodeIcon: CGFloat = 60.4
let studyRingBox: CGFloat = 70
/// 知识地图节点图标的原始画布 68.4（与 PackPage.nodeArt 一致：素材铺满该盒）。
private let studyNodeCanvas: CGFloat = 68.4

/// 「继续学」卡片（Jump back in / 继续学习弹框「接着学」共用）：
/// 白卡高 92、圆角 24、1 设计 px 描边 #E4E5E7 + 柔和投影；左侧 64 图形槽 + 标题 17/24 SemiBold、
/// 副标 14/20 Regular（均 #0F172A），槽与文字间距 10、两行间距 1（Noto 行盒墨迹偏下，按原始截图实测
/// 两行墨迹间距 10.2 校准）、左右内边距 14。
/// 可直接点选时（selectable）选中态为 2 设计 px 薄荷绿描边 #00BFA6（继续学习弹框选中项）。
struct StudyResumeCard: View {
    var art: StudyArt
    var title: String
    var subtitle: String
    var scale: CGFloat
    var selected: Bool = false
    var selectable: Bool = false
    var action: () -> Void = {}

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: studyCardRadius * scale, style: .continuous)
        let active = selectable && selected
        Button(action: action) {
            HStack(spacing: studyCardGap * scale) {
                StudyArtView(art: art, scale: scale)
                    .frame(width: studyIconSlot * scale, height: studyIconSlot * scale)
                VStack(alignment: .leading, spacing: 1 * scale) {
                    Text(title)
                        .font(qlutchFont("NotoSansSC-SemiBold", 17 * scale))
                        .foregroundStyle(QlutchDarkTheme.ink(studyInk))
                        .lineLimit(1)
                    Text(subtitle)
                        .font(qlutchFont("NotoSansSC-Regular", 14 * scale))
                        .foregroundStyle(QlutchDarkTheme.ink(studyInk))
                        .lineLimit(1)
                }
                Spacer(minLength: 0)
            }
            .padding(.horizontal, studyCardPad * scale)
            .frame(maxWidth: .infinity, alignment: .leading)
            .frame(height: studyCardHeight * scale)
            .background(QlutchDarkTheme.surface(PublicTone.white), in: shape)
            .overlay(shape.strokeBorder(active ? studySelected : studyLine, lineWidth: (active ? 2 : 1) * scale))
            .shadow(color: studyInk.opacity(0.06), radius: 9 * scale, x: 0, y: 6 * scale)
        }
        .buttonStyle(.plain)
    }
}

/// 左侧图形槽：按 art 类型画进度环或课程卡片的知识地图节点图标。
struct StudyArtView: View {
    var art: StudyArt
    var scale: CGFloat

    var body: some View {
        switch art {
        case let .ring(percent, showsLabel):
            FacetedProgressRing(
                size: studyRingBox * scale,
                progress: percent,
                showsLabel: showsLabel,
                labelColor: studyRingLabel,
                labelFontSize: studyRingLabelSize * scale
            )
        case let .node(face, percent):
            StudyNodeArt(face: face, percent: percent, scale: scale)
        }
    }
}

/// 知识包详情「知识地图」节点图标的公共组件（多状态）：
/// - done：check（已完成紫晶对勾）；
/// - sprout：ripple（底部涟漪，宽 95/68.4、高 40/68.4 盒）+ sprout（进行中嫩芽绿晶）；
/// - sproutMuted：sprout-muted（未开始灰芽晶）；
/// - progress：FacetedProgressRing（进行中进度环，percent 为 nil 时不显示百分比）。
/// 图标按 studyNodeIcon 绘制并居中于 64 槽内。
struct StudyNodeArt: View {
    var face: StudyNodeFace
    var percent: Int?
    var scale: CGFloat

    var body: some View {
        let icon = studyNodeIcon * scale
        ZStack {
            switch face {
            case .done:
                nodeImage("check")
                    .frame(width: icon, height: icon)
            case .sprout:
                nodeImage("sprout")
                    .frame(width: icon, height: icon)
                // 涟漪底对齐 64 槽底（与知识地图 NodeArt 的 BottomCenter 一致）。
                nodeImage("ripple")
                    .frame(width: icon * (95 / studyNodeCanvas), height: icon * (40 / studyNodeCanvas))
                    .frame(maxHeight: .infinity, alignment: .bottom)
            case .sproutMuted:
                nodeImage("sprout-muted")
                    .frame(width: icon, height: icon)
            case .progress:
                FacetedProgressRing(
                    size: studyRingBox * scale,
                    progress: percent ?? 0,
                    showsLabel: percent != nil,
                    labelColor: studyRingLabel,
                    labelFontSize: studyRingLabelSize * scale
                )
            }
        }
        .frame(width: studyIconSlot * scale, height: studyIconSlot * scale)
    }

    @ViewBuilder
    private func nodeImage(_ name: String) -> some View {
        if let image = StudyNodeArtImage.image(name) {
            Image(uiImage: image).resizable().scaledToFit()
        }
    }
}

private enum StudyNodeArtImage {
    static func image(_ name: String) -> UIImage? {
        if let url = Bundle.main.url(forResource: name, withExtension: "png", subdirectory: "PackDetailAssets") {
            return UIImage(contentsOfFile: url.path)
        }
        return UIImage(named: name)
    }
}
