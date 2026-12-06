import SwiftUI

/// Faceted progress ring. `size` is the outer square in logical points and is
/// already converted by the caller. `progress` is an integer percent from 0 to 100.
/// The center percentage is overlaid text, not part of the ring drawing.
struct FacetedProgressRing: View {
    var size: CGFloat
    var progress: Int
    var showsLabel: Bool
    var label: String
    var labelColor: Color
    var labelFontSize: CGFloat?

    init(
        size: CGFloat,
        progress: Int,
        showsLabel: Bool = true,
        label: String = "",
        labelColor: Color = FacetedProgressRing.defaultLabelColor,
        labelFontSize: CGFloat? = nil
    ) {
        self.size = size
        self.progress = progress
        self.showsLabel = showsLabel
        self.label = label
        self.labelColor = labelColor
        self.labelFontSize = labelFontSize
    }

    static let defaultLabelColor = Color(
        red: Double(FacetedProgressRingMath.labelRed) / 255.0,
        green: Double(FacetedProgressRingMath.labelGreen) / 255.0,
        blue: Double(FacetedProgressRingMath.labelBlue) / 255.0
    )

    private var side: CGFloat {
        guard size.isFinite else { return 0 }
        return max(0, size)
    }

    var body: some View {
        let shown = FacetedProgressRingMath.centerLabel(progress: progress, showsLabel: showsLabel, label: label)
        ZStack {
            Canvas { context, canvasSize in
                let span = min(canvasSize.width, canvasSize.height)
                let model = FacetedProgressRingMath.project(progress: progress, side: Double(span))
                for face in model.faces {
                    guard face.points.count >= 3 else { continue }
                    var path = Path()
                    path.move(to: CGPoint(x: CGFloat(face.points[0].x), y: CGFloat(face.points[0].y)))
                    for point in face.points.dropFirst() {
                        path.addLine(to: CGPoint(x: CGFloat(point.x), y: CGFloat(point.y)))
                    }
                    path.closeSubpath()
                    context.fill(
                        path,
                        with: .color(Color(
                            red: Double(face.red) / 255.0,
                            green: Double(face.green) / 255.0,
                            blue: Double(face.blue) / 255.0
                        ))
                    )
                }
            }
            .accessibilityHidden(true)
            if let shown {
                Text(shown)
                    .font(qlutchFont("NotoSansSC-SemiBold", labelFontSize ?? side * CGFloat(FacetedProgressRingMath.labelFraction)))
                    .foregroundStyle(labelColor)
                    .lineLimit(1)
                    .minimumScaleFactor(0.6)
                    .offset(y: side * 0.008)
                    .accessibilityHidden(true)
            }
        }
        .frame(width: side, height: side)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(showsLabel ? FacetedProgressRingMath.accessibilityLabel(progress: progress) : "")
        .accessibilityHidden(!showsLabel)
    }
}
