import SwiftUI
import UIKit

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
                if let ringImage = FacetedRingImageCache.image(progress: progress, side: span) {
                    context.draw(Image(uiImage: ringImage), in: CGRect(origin: .zero, size: canvasSize))
                }
            }
            .accessibilityHidden(true)
            if let shown {
                Text(shown)
                    .font(qlutchFont("NotoSansSC-Medium", labelFontSize ?? side * CGFloat(FacetedProgressRingMath.labelFraction)))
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


private final class FacetedRingImageBox {
    let image: UIImage
    init(_ image: UIImage) { self.image = image }
}

/// Renders the faceted ring once per (progress, size). A long knowledge map then
/// composites cached images while scrolling instead of re-projecting the ring every frame.
private enum FacetedRingImageCache {
    nonisolated(unsafe) private static let cache = NSCache<NSString, FacetedRingImageBox>()

    static func image(progress: Int, side: CGFloat) -> UIImage? {
        guard side.isFinite, side > 0 else { return nil }
        let clamped = FacetedProgressRingMath.clampProgress(progress)
        let key = "\(clamped)-\(Int((side * 2).rounded()))" as NSString
        if let hit = cache.object(forKey: key) { return hit.image }
        guard let image = render(progress: clamped, side: side) else { return nil }
        cache.setObject(FacetedRingImageBox(image), forKey: key)
        return image
    }

    private static func render(progress: Int, side: CGFloat) -> UIImage? {
        let model = FacetedProgressRingMath.project(progress: progress, side: Double(side))
        let format = UIGraphicsImageRendererFormat()
        format.opaque = false
        let renderer = UIGraphicsImageRenderer(size: CGSize(width: side, height: side), format: format)
        return renderer.image { _ in
            for face in model.faces where face.points.count >= 3 {
                let path = UIBezierPath()
                path.move(to: CGPoint(x: face.points[0].x, y: face.points[0].y))
                for point in face.points.dropFirst() {
                    path.addLine(to: CGPoint(x: point.x, y: point.y))
                }
                path.close()
                UIColor(
                    red: CGFloat(face.red) / 255.0,
                    green: CGFloat(face.green) / 255.0,
                    blue: CGFloat(face.blue) / 255.0,
                    alpha: 1
                ).setFill()
                path.fill()
            }
        }
    }
}
