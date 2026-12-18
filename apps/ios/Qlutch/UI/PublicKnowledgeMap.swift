import SwiftUI

struct PublicKnowledgeMap: View {
    let nodes: [PackNodeView]
    var scale: CGFloat = 1
    var showAdd: Bool = true
    var onOpen: (PackNodeView) -> Void = { _ in }
    var onAdd: () -> Void = {}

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
                nodeArt(scale, PackPageLogic.pathFace(node.crystal, current: node.isCurrent), node.progress, rippling: node.isCurrent)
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
    }

    @ViewBuilder
    private func nodeArt(_ scale: CGFloat, _ face: PathFace, _ percent: Int?, rippling: Bool = false) -> some View {
        let side = px(68.4, scale)
        ZStack {
            switch face {
            case .done:
                detailImage("check").frame(width: side, height: side)
            case .sprout, .sproutMuted, .progress:
                if rippling {
                    MapRippleHalo(scale: scale)
                        .frame(width: px(95, scale), height: px(40, scale))
                        .offset(y: px(16, scale))
                }
                FacetedProgressRing(size: side, progress: percent ?? 0, showsLabel: true)
            }
        }
        .frame(width: side, height: side)
    }

    private func addPointNode(_ scale: CGFloat, _ indent: Int) -> some View {
        Button(action: onAdd) {
            HStack(alignment: .top, spacing: px(PackPageLogic.addPointTitleGap(), scale)) {
                detailImage("plus-node").frame(width: px(68.4, scale), height: px(68.4, scale))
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

private enum PublicKnowledgeMapArt {
    static func image(_ name: String) -> UIImage? {
        if let url = Bundle.main.url(forResource: name, withExtension: "png", subdirectory: "pack-detail-v1"),
           let image = UIImage(contentsOfFile: url.path) {
            return image
        }
        return UIImage(named: name)
    }
}

/// 进行中节点：环下方浅绿椭圆由内向外荡漾。
private struct MapRippleHalo: View {
    var scale: CGFloat

    var body: some View {
        TimelineView(.animation(minimumInterval: 1.0 / 30.0, paused: false)) { context in
            let t = context.date.timeIntervalSinceReferenceDate
            let p = CGFloat(t.truncatingRemainder(dividingBy: 1.2) / 1.2)
            Canvas { ctx, size in
                let w = size.width
                let h = size.height
                let base = Color(red: 139/255, green: 224/255, blue: 168/255)
                for i in 0..<3 {
                    let local = (p + CGFloat(i) / 3).truncatingRemainder(dividingBy: 1)
                    let alpha = (1 - local) * 0.45
                    let rx = w * (0.18 + 0.42 * local)
                    let ry = h * (0.18 + 0.42 * local)
                    let rect = CGRect(
                        x: (w - rx * 2) / 2,
                        y: (h - ry * 2) / 2 + h * 0.08,
                        width: rx * 2,
                        height: ry * 2
                    )
                    let path = Path(ellipseIn: rect)
                    ctx.stroke(path, with: .color(base.opacity(Double(alpha))), lineWidth: max(1, 1.6 * scale))
                }
            }
        }
    }
}
