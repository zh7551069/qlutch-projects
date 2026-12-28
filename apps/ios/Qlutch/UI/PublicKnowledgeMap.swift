import SwiftUI

/// 知识地图节点素材画布边长（check / plus-node 铺满）。
let mapNodeSide: CGFloat = 68.4
/// 立体进度环盒：渲染外径 ≈ 盒 × 60.3/70；与 mapNodeSide 视觉等大 → 68.4×70/60.3 ≈ 79.4。
let mapRingBox: CGFloat = 79.4

struct PublicKnowledgeMap: View {
    let nodes: [PackNodeView]
    var scale: CGFloat = 1
    var showAdd: Bool = true
    var onOpen: (PackNodeView) -> Void = { _ in }
    var onAdd: () -> Void = {}
    var onCurrentNodeBounds: ((CGFloat, CGFloat) -> Void)? = nil
    /// 进行中节点的滚动锚点 id，供详情页「当前进度」滚回该节点。
    var currentNodeScrollId: String? = nil

    var body: some View {
        VStack(alignment: .leading, spacing: px(26, scale)) {
            ForEach(Array(nodes.enumerated()), id: \.element.id) { index, node in
                pathNode(scale, node, PackPageLogic.pathIndent(index), PackPageLogic.nodeTitleGap(index))
            }
            if showAdd {
                addPointNode(scale, PackPageLogic.pathIndent(nodes.count))
            }
        }
        .padding(.horizontal, px(16, scale))
        .padding(.top, px(24, scale))
        .padding(.bottom, px(24, scale))
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    @ViewBuilder private func pathNode(_ scale: CGFloat, _ node: PackNodeView, _ indent: Int, _ titleGap: CGFloat) -> some View {
        let row = Button { onOpen(node) } label: {
            HStack(alignment: .center, spacing: px(titleGap, scale)) {
                MapNodeArt(scale: scale, face: PackPageLogic.pathFace(node.crystal, current: node.isCurrent), percent: node.progress, rippling: node.isCurrent, pulsing: !(node.cardGeneration ?? "").isEmpty)
                VStack(alignment: .leading, spacing: px(4, scale)) {
                    Text(node.title)
                        .font(qlutchFont("NotoSansSC-Medium", px(14, scale)))
                        .foregroundStyle(QlutchDarkTheme.ink(Color(red: 15/255, green: 23/255, blue: 42/255)))
                        .lineLimit(2)
                    Text(PackPageLogic.questionLine(node.cardCount))
                        .font(qlutchFont("NotoSansSC-Regular", px(12, scale)))
                        .foregroundStyle(QlutchDarkTheme.muted(Color(red: 100/255, green: 116/255, blue: 139/255)))
                }
                Spacer(minLength: 0)
            }
        }
        .buttonStyle(.plain)
        .padding(.leading, px(CGFloat(indent), scale))
        .id(node.isCurrent ? (currentNodeScrollId ?? node.id) : node.id)
        if node.isCurrent, let onBounds = onCurrentNodeBounds {
            // 只有当前节点需要量位置；其余节点不再各挂一个 GeometryReader 偏好，避免滚动时每帧刷新布局。
            row
                .background(
                    GeometryReader { geo in
                        Color.clear.preference(
                            key: CurrentNodeBoundsKey.self,
                            value: CurrentNodeBounds(top: geo.frame(in: .global).minY, bottom: geo.frame(in: .global).maxY)
                        )
                    }
                )
                .onPreferenceChange(CurrentNodeBoundsKey.self) { bounds in
                    if let bounds {
                        onBounds(bounds.top, bounds.bottom)
                    }
                }
        } else {
            row
        }
    }

    private func addPointNode(_ scale: CGFloat, _ indent: Int) -> some View {
        Button(action: onAdd) {
            HStack(alignment: .top, spacing: px(PackPageLogic.addPointTitleGap(), scale)) {
                detailImage("plus-node").frame(width: px(mapNodeSide, scale), height: px(mapNodeSide, scale))
                Text(PackPageLogic.addPoint)
                    .font(qlutchFont("NotoSansSC-Medium", px(14, scale)))
                    .foregroundStyle(QlutchDarkTheme.ink(Color(red: 15/255, green: 23/255, blue: 42/255)))
                    .padding(.top, px(PackPageLogic.addPointTitleTopInset(), scale))
                Spacer(minLength: 0)
            }
        }
        .buttonStyle(.plain)
        .padding(.leading, px(CGFloat(indent), scale))
    }

    private func detailImage(_ name: String) -> some View {
        Group {
            if let image = PublicKnowledgeMapArt.image(name) {
                Image(uiImage: image).resizable().scaledToFit()
            } else {
                Color(red: 241/255, green: 244/255, blue: 249/255)
            }
        }
    }

    private func px(_ design: CGFloat, _ scale: CGFloat) -> CGFloat { design * scale }
}

/// Opacity fade in/out for a knowledge-map node icon while practice cards for
/// the point are waiting to be generated or are generating right now.
struct CardGeneratingPulse: ViewModifier {
    let pulsing: Bool
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var dim = false

    func body(content: Content) -> some View {
        content
            .opacity(pulsing && dim ? 0.25 : 1.0)
            .onAppear { startIfNeeded() }
            .onChange(of: pulsing) { _, _ in startIfNeeded() }
    }

    private func startIfNeeded() {
        guard pulsing, !reduceMotion else {
            dim = false
            return
        }
        dim = false
        DispatchQueue.main.async {
            withAnimation(.easeInOut(duration: 0.65).repeatForever(autoreverses: true)) { dim = true }
        }
    }
}

struct MapNodeArt: View {
    var scale: CGFloat
    var face: PathFace
    var percent: Int?
    var rippling: Bool = false
    var pulsing: Bool = false

    @ViewBuilder var body: some View {
        let imageSide = mapNodeSide * scale
        let ringSide = mapRingBox * scale
        let boxSide = face == .done ? imageSide : ringSide
        let art = ZStack {
            switch face {
            case .done:
                detailImage("check").frame(width: imageSide, height: imageSide)
            case .sprout, .sproutMuted, .progress:
                if rippling {
                    MapRippleHalo(scale: scale)
                        .offset(y: mapRippleDrop * scale)
                }
                FacetedProgressRing(size: ringSide, progress: percent ?? 0, showsLabel: true)
            }
        }
        .frame(width: boxSide, height: boxSide)
        if pulsing {
            art.modifier(CardGeneratingPulse(pulsing: true))
        } else {
            art
        }
    }

    private func detailImage(_ name: String) -> some View {
        Group {
            if let image = PublicKnowledgeMapArt.image(name) {
                Image(uiImage: image).resizable().scaledToFit()
            } else {
                Color(red: 241/255, green: 244/255, blue: 249/255)
            }
        }
    }
}

private enum PublicKnowledgeMapArt {
    nonisolated(unsafe) private static let cache = NSCache<NSString, UIImage>()

    static func image(_ name: String) -> UIImage? {
        let key = name as NSString
        if let hit = cache.object(forKey: key) { return hit }
        var loaded: UIImage?
        if let url = Bundle.main.url(forResource: name, withExtension: "png", subdirectory: "pack-detail-v1") {
            loaded = UIImage(contentsOfFile: url.path)
        }
        if loaded == nil { loaded = UIImage(named: name) }
        if let loaded { cache.setObject(loaded, forKey: key) }
        return loaded
    }
}

/// 进行中节点：环下方浅绿波纹由内向外荡漾。
/// 形态按验收附件 1：尖顶 / 左右尖角 / 下半两个折角 / 尖底的扁六边带（非椭圆），
/// 带宽约 6.2（环径 68.4 的约 9%），最大外带宽约为环径 1.3 倍，左右尖角处相邻带净间距约 13.8（约两个带宽）。
/// 视频：新生间隔约 1.19s，单段寿命约 2.67s。通常 2 段，交接时短暂 3 段。
/// 3 个相位槽，槽周期 3.57s；每段只在寿命占比内可见。扩散匀速，透明度先升后保持再渐隐。
let mapRipplePeriod: TimeInterval = 3.57
let mapRippleBands = 3
let mapRippleVisible: CGFloat = 0.748
let mapRippleWidth: CGFloat = 110
let mapRippleHeight: CGFloat = 64
/// 画布中心相对节点盒中心向下的偏移，使左右尖角落在环底附近。
let mapRippleDrop: CGFloat = 38

func rippleBandPath(cx: CGFloat, cy: CGFloat, rx: CGFloat, ry: CGFloat) -> Path {
    var path = Path()
    path.move(to: CGPoint(x: cx, y: cy - ry))
    path.addLine(to: CGPoint(x: cx + rx, y: cy))
    path.addLine(to: CGPoint(x: cx + 0.72 * rx, y: cy + 0.70 * ry))
    path.addLine(to: CGPoint(x: cx, y: cy + ry))
    path.addLine(to: CGPoint(x: cx - 0.72 * rx, y: cy + 0.70 * ry))
    path.addLine(to: CGPoint(x: cx - rx, y: cy))
    path.closeSubpath()
    return path
}


private func rippleAlpha(_ age: CGFloat) -> CGFloat {
    let rel: CGFloat
    if age <= 0 {
        rel = 0
    } else if age < 0.14 {
        rel = age / 0.14
    } else if age < 0.48 {
        rel = 1
    } else if age < 0.93 {
        rel = 1 - (age - 0.48) / (0.93 - 0.48) * (1 - 0.26)
    } else if age < 1 {
        rel = 0.26 * (1 - (age - 0.93) / 0.07)
    } else {
        rel = 0
    }
    return min(0.92, max(0, 0.92 * rel))
}

struct MapRippleHalo: View {
    var scale: CGFloat

    var body: some View {
        TimelineView(.animation(minimumInterval: 1.0 / 30.0, paused: false)) { context in
            let t = context.date.timeIntervalSinceReferenceDate
            let p = CGFloat(t.truncatingRemainder(dividingBy: mapRipplePeriod) / mapRipplePeriod)
            Canvas { ctx, size in
                let w = size.width
                let h = size.height
                let cx = w / 2
                let cy = h * 0.42
                let unit = w / mapRippleWidth
                let stroke = 6.2 * unit
                let bands = mapRippleBands
                for i in 0..<bands {
                    let raw = (p + CGFloat(i) / CGFloat(bands)).truncatingRemainder(dividingBy: 1)
                    if raw >= mapRippleVisible { continue }
                    let age = min(1, max(0, raw / mapRippleVisible))
                    let local = age
                    let rx = (4 + 40 * local) * unit
                    let ry = (1.5 + 17.5 * local) * unit
                    let alpha = rippleAlpha(age)
                    if alpha < 0.02 { continue }
                    let path = rippleBandPath(cx: cx, cy: cy, rx: rx, ry: ry)
                    ctx.stroke(
                        path,
                        with: .color(Color(red: 139/255, green: 224/255, blue: 168/255).opacity(Double(alpha))),
                        style: StrokeStyle(lineWidth: stroke, lineJoin: .round)
                    )
                }
            }
        }
        .frame(width: mapRippleWidth * scale, height: mapRippleHeight * scale)
    }
}

private struct CurrentNodeBounds: Equatable {
    var top: CGFloat
    var bottom: CGFloat
}

private struct CurrentNodeBoundsKey: PreferenceKey {
    static let defaultValue: CurrentNodeBounds? = nil
    static func reduce(value: inout CurrentNodeBounds?, nextValue: () -> CurrentNodeBounds?) {
        value = nextValue() ?? value
    }
}
