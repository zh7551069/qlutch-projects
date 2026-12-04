import SwiftUI

/// Home-import marks from design/bridge-export/home-20261130/svgs.
/// Numbers are design pixels inside the icon slot. The slot is already
/// multiplied by the page scale, so this file does not scale again.
///
/// The plus is 1loa4ef: stroke 1.45833 on a 14 canvas, fitted into a
/// 13.12 by 13.13 box at offset 3.44 inside the 20 slot. Other circle
/// buttons keep the public plus stroke.

struct HomeImportPlus {
    var slot: CGFloat = 20
    var canvas: CGFloat = 14
    var stroke: CGFloat = 1.45833
    var displayWidth: CGFloat = 13.12
    var displayHeight: CGFloat = 13.13
    var offset: CGFloat = 3.44
    var verticalX: CGFloat = 6.5625
    var verticalStart: CGFloat = 0.729156
    var verticalEnd: CGFloat = 12.3958
    var horizontalY: CGFloat = 6.56249
    var horizontalStart: CGFloat = 0.729166
    var horizontalEnd: CGFloat = 12.3958

    func mapX(_ viewX: CGFloat) -> CGFloat { offset + viewX * displayWidth / canvas }
    func mapY(_ viewY: CGFloat) -> CGFloat { offset + viewY * displayHeight / canvas }
    func strokeInSlot() -> CGFloat { stroke * ((displayWidth / canvas) + (displayHeight / canvas)) / 2 }
}

enum HomeQuickIcon { case File, Photo, More }

enum HomeImportGlyph {
    static let quickSlot: CGFloat = 18
    static let plus = HomeImportPlus()
    static let file = [uploadTray, uploadArrow, uploadStem]
    static let photo = [cameraBody, cameraTop, cameraLens]
    /// Down chevron. The 16 box sits at (0, 0) of the 18 slot, so the graphic offset is already in slot space.
    static let more = [chevronDown]
}

struct HomeImportPlusMark: View {
    var tint: Color = PublicTone.navy
    var body: some View {
        Canvas { context, size in
            let spec = HomeImportGlyph.plus
            let unit = min(size.width, size.height) / spec.slot
            let stroke = StrokeStyle(lineWidth: spec.strokeInSlot() * unit, lineCap: .round, lineJoin: .round)
            var vertical = Path()
            vertical.move(to: CGPoint(x: spec.mapX(spec.verticalX) * unit, y: spec.mapY(spec.verticalStart) * unit))
            vertical.addLine(to: CGPoint(x: spec.mapX(spec.verticalX) * unit, y: spec.mapY(spec.verticalEnd) * unit))
            var horizontal = Path()
            horizontal.move(to: CGPoint(x: spec.mapX(spec.horizontalStart) * unit, y: spec.mapY(spec.horizontalY) * unit))
            horizontal.addLine(to: CGPoint(x: spec.mapX(spec.horizontalEnd) * unit, y: spec.mapY(spec.horizontalY) * unit))
            context.stroke(vertical, with: .color(tint), style: stroke)
            context.stroke(horizontal, with: .color(tint), style: stroke)
        }
    }
}

struct HomeQuickIconMark: View {
    let kind: HomeQuickIcon
    var tint: Color = PublicTone.navy
    var body: some View {
        let pieces: [HomeGlyphPiece] = switch kind {
        case .File: HomeImportGlyph.file
        case .Photo: HomeImportGlyph.photo
        case .More: HomeImportGlyph.more
        }
        Canvas { context, size in
            let unit = min(size.width, size.height) / HomeImportGlyph.quickSlot
            for piece in pieces {
                let sx = piece.width / piece.viewWidth
                let sy = piece.height / piece.viewHeight
                func mx(_ x: CGFloat) -> CGFloat { (piece.left + x * sx) * unit }
                func my(_ y: CGFloat) -> CGFloat { (piece.top + y * sy) * unit }
                let stroke = StrokeStyle(lineWidth: piece.strokeInSlot() * unit, lineCap: .round, lineJoin: .round)
                if let circle = piece.circle {
                    let rx = circle.r * sx * unit
                    let ry = circle.r * sy * unit
                    let cx = mx(circle.cx)
                    let cy = my(circle.cy)
                    let oval = Path(ellipseIn: CGRect(x: cx - rx, y: cy - ry, width: rx * 2, height: ry * 2))
                    context.stroke(oval, with: .color(tint), style: stroke)
                    continue
                }
                var path = Path()
                for op in piece.ops {
                    switch op {
                    case .move(let x, let y):
                        path.move(to: CGPoint(x: mx(x), y: my(y)))
                    case .line(let x, let y):
                        path.addLine(to: CGPoint(x: mx(x), y: my(y)))
                    case .cubic(let c1x, let c1y, let c2x, let c2y, let x, let y):
                        path.addCurve(
                            to: CGPoint(x: mx(x), y: my(y)),
                            control1: CGPoint(x: mx(c1x), y: my(c1y)),
                            control2: CGPoint(x: mx(c2x), y: my(c2y))
                        )
                    case .close:
                        path.closeSubpath()
                    }
                }
                context.stroke(path, with: .color(tint), style: stroke)
            }
        }
    }
}

private struct HomeGlyphCircle {
    let cx: CGFloat
    let cy: CGFloat
    let r: CGFloat
}

private enum HomeGlyphOp {
    case move(CGFloat, CGFloat)
    case line(CGFloat, CGFloat)
    case cubic(CGFloat, CGFloat, CGFloat, CGFloat, CGFloat, CGFloat)
    case close
}

private struct HomeGlyphPiece {
    let left: CGFloat
    let top: CGFloat
    let width: CGFloat
    let height: CGFloat
    let viewWidth: CGFloat
    let viewHeight: CGFloat
    let stroke: CGFloat
    var ops: [HomeGlyphOp] = []
    var circle: HomeGlyphCircle? = nil

    func strokeInSlot() -> CGFloat { stroke * ((width / viewWidth) + (height / viewHeight)) / 2 }
}

private func homePiece(
    _ left: CGFloat,
    _ top: CGFloat,
    _ width: CGFloat,
    _ height: CGFloat,
    _ viewWidth: CGFloat,
    _ viewHeight: CGFloat,
    _ stroke: CGFloat,
    _ ops: [HomeGlyphOp] = [],
    circle: HomeGlyphCircle? = nil
) -> HomeGlyphPiece {
    HomeGlyphPiece(
        left: left,
        top: top,
        width: width,
        height: height,
        viewWidth: viewWidth,
        viewHeight: viewHeight,
        stroke: stroke,
        ops: ops,
        circle: circle
    )
}

private let uploadTray = homePiece(1.08, 10.08, 15.83, 6.83, 16, 7, 2.33333, [
    .move(14.6667, 1.16666),
    .line(14.6667, 4.16666),
    .cubic(14.6667, 4.56448, 14.5086, 4.94601, 14.2273, 5.22732),
    .cubic(13.946, 5.50862, 13.5645, 5.66666, 13.1667, 5.66666),
    .line(2.66667, 5.66666),
    .cubic(2.26884, 5.66666, 1.88731, 5.50862, 1.60601, 5.22732),
    .cubic(1.3247, 4.94601, 1.16667, 4.56448, 1.16667, 4.16666),
    .line(1.16667, 1.16666),
])

private let uploadArrow = homePiece(4.08, 1.08, 9.83, 6.08, 10, 7, 2.33333, [
    .move(8.66667, 4.91666),
    .line(4.91667, 1.16666),
    .line(1.16667, 4.91666),
])

private let uploadStem = homePiece(7.83, 1.08, 2.33, 11.33, 3, 12, 2.33333, [
    .move(1.16667, 1.16666),
    .line(1.16667, 10.1667),
])

private let cameraBody = homePiece(1.9, 4.6, 14.2, 10.6, 15, 11, 1.6, [
    .move(2.6, 0.799988),
    .line(11.6, 0.799988),
    .cubic(12.5941, 0.799988, 13.4, 1.60588, 13.4, 2.59999),
    .line(13.4, 7.99999),
    .cubic(13.4, 8.9941, 12.5941, 9.79999, 11.6, 9.79999),
    .line(2.6, 9.79999),
    .cubic(1.60589, 9.79999, 0.800003, 8.9941, 0.800003, 7.99999),
    .line(0.800003, 2.59999),
    .cubic(0.800003, 1.60588, 1.60589, 0.799988, 2.6, 0.799988),
    .close,
])

private let cameraTop = homePiece(5.95, 2.8, 6.1, 3.4, 7, 4, 1.6, [
    .move(0.800201, 2.60419),
    .line(1.4302, 1.16419),
    .cubic(1.52267, 1.03939, 1.64587, 0.940642, 1.78781, 0.877558),
    .cubic(1.92975, 0.814473, 2.0856, 0.789198, 2.2402, 0.80419),
    .line(3.8602, 0.80419),
    .cubic(4.03278, 0.807051, 4.2009, 0.859478, 4.34451, 0.955221),
    .cubic(4.48813, 1.05096, 4.60118, 1.18599, 4.6702, 1.34419),
    .line(5.3002, 2.60419),
])

private let cameraLens = homePiece(
    6.04, 6.94, 5.92, 5.92, 6, 6, 1.6,
    circle: HomeGlyphCircle(cx: 2.96, cy: 2.96, r: 2.16)
)

private let chevronDown = homePiece(3.2, 5.4, 9.6, 5.6, 10, 6, 1.6, [
    .move(0.799988, 0.799988),
    .line(4.79999, 4.79999),
    .line(8.79999, 0.799988),
])
