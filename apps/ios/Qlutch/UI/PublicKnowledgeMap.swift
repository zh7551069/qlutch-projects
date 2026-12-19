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

    private func pathNode(_ scale: CGFloat, _ node: PackNodeView, _ indent: Int, _ titleGap: CGFloat) -> some View {
        Button { onOpen(node) } label: {
            HStack(alignment: .center, spacing: px(titleGap, scale)) {
                MapNodeArt(scale: scale, face: PackPageLogic.pathFace(node.crystal, current: node.isCurrent), percent: node.progress, rippling: node.isCurrent)
                VStack(alignment: .leading, spacing: px(4, scale)) {
                    Text(node.title)
                        .font(qlutchFont("NotoSansSC-Medium", px(14, scale)))
                        .foregroundStyle(Color(red: 15/255, green: 23/255, blue: 42/255))
                        .lineLimit(2)
                    Text(PackPageLogic.questionLine(node.cardCount))
                        .font(qlutchFont("NotoSansSC-Regular", px(12, scale)))
                        .foregroundStyle(Color(red: 100/255, green: 116/255, blue: 139/255))
                }
                Spacer(minLength: 0)
            }
        }
        .buttonStyle(.plain)
        .padding(.leading, px(CGFloat(indent), scale))
        .background(
            GeometryReader { geo in
                Color.clear.preference(
                    key: CurrentNodeBoundsKey.self,
                    value: node.isCurrent ? CurrentNodeBounds(top: geo.frame(in: .global).minY, bottom: geo.frame(in: .global).maxY) : nil
                )
            }
        )
        .onPreferenceChange(CurrentNodeBoundsKey.self) { bounds in
            if let bounds {
                onCurrentNodeBounds?(bounds.top, bounds.bottom)
            }
        }
    }

    private func addPointNode(_ scale: CGFloat, _ indent: Int) -> some View {
        Button(action: onAdd) {
            HStack(alignment: .top, spacing: px(PackPageLogic.addPointTitleGap(), scale)) {
                detailImage("plus-node").frame(width: px(mapNodeSide, scale), height: px(mapNodeSide, scale))
                Text(PackPageLogic.addPoint)
                    .font(qlutchFont("NotoSansSC-Medium", px(14, scale)))
                    .foregroundStyle(Color(red: 15/255, green: 23/255, blue: 42/255))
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

struct MapNodeArt: View {
    var scale: CGFloat
    var face: PathFace
    var percent: Int?
    var rippling: Bool = false

    var body: some View {
        let imageSide = mapNodeSide * scale
        let ringSide = mapRingBox * scale
        let boxSide = face == .done ? imageSide : ringSide
        ZStack {
            switch face {
            case .done:
                detailImage("check").frame(width: imageSide, height: imageSide)
            case .sprout, .sproutMuted, .progress:
                if rippling {
                    MapRippleHalo(scale: scale)
                        .frame(width: 110 * scale, height: 52 * scale)
                        .offset(y: 18 * scale)
                }
                FacetedProgressRing(size: ringSide, progress: percent ?? 0, showsLabel: true)
            }
        }
        .frame(width: boxSide, height: boxSide)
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
    static func image(_ name: String) -> UIImage? {
        if let url = Bundle.main.url(forResource: name, withExtension: "png", subdirectory: "pack-detail-v1"),
           let image = UIImage(contentsOfFile: url.path) {
            return image
        }
        return UIImage(named: name)
    }
}

/// 进行中节点：环下方浅绿六边波纹由内向外荡漾（粗细对齐验收附件 1）。
struct MapRippleHalo: View {
    var scale: CGFloat

    var body: some View {
        TimelineView(.animation(minimumInterval: 1.0 / 30.0, paused: false)) { context in
            let t = context.date.timeIntervalSinceReferenceDate
            let p = CGFloat(t.truncatingRemainder(dividingBy: 1.4) / 1.4)
            Canvas { ctx, size in
                let w = size.width
                let h = size.height
                let cx = w / 2
                let cy = h / 2 + h * 0.06
                let base = Color(red: 139/255, green: 224/255, blue: 168/255)
                let stroke = max(3, 4.2 * scale)
                for i in 0..<3 {
                    let local = (p + CGFloat(i) / 3).truncatingRemainder(dividingBy: 1)
                    let alpha = (1 - local) * 0.55
                    let rx = w * (0.22 + 0.36 * local)
                    let ry = h * (0.28 + 0.36 * local)
                    var path = Path()
                    for j in 0..<6 {
                        let angle = Angle.degrees(-90 + Double(j) * 60).radians
                        let x = cx + rx * CGFloat(cos(angle))
                        let y = cy + ry * CGFloat(sin(angle))
                        if j == 0 { path.move(to: CGPoint(x: x, y: y)) } else { path.addLine(to: CGPoint(x: x, y: y)) }
                    }
                    path.closeSubpath()
                    ctx.stroke(path, with: .color(base.opacity(Double(alpha))), lineWidth: stroke * (1 - 0.18 * local))
                }
            }
        }
    }
}

private struct CurrentNodeBounds: Equatable {
    var top: CGFloat
    var bottom: CGFloat
}

private struct CurrentNodeBoundsKey: PreferenceKey {
    static var defaultValue: CurrentNodeBounds? = nil
    static func reduce(value: inout CurrentNodeBounds?, nextValue: () -> CurrentNodeBounds?) {
        value = nextValue() ?? value
    }
}
