import SwiftUI

enum ProgressRingCap: Equatable {
    case round
    case butt
}

struct ProgressRingArc: Equatable {
    var fraction: Double
    var drawsProgress: Bool
    var cap: ProgressRingCap
    var sweepDegrees: Double { fraction * 360 }
}

struct ProgressRingLayout: Equatable {
    var side: CGFloat
    var stroke: CGFloat
    var radius: CGFloat
    var width: CGFloat { side }
    var height: CGFloat { side }
}

/// Percent and fraction stay separate. 1 on the percent entry is 1% of the ring.
/// 1 on the fraction entry is a full ring. Layout takes one diameter and one
/// stroke, already in logical points, and always returns a square.
enum ProgressRingMath {
    /// 12 o'clock. Partial arcs grow clockwise from here.
    static let startDegrees: Double = -90

    static func arc(percent value: Double) -> ProgressRingArc {
        if value.isNaN { return empty }
        return arc(unit: min(100, max(0, value)) / 100)
    }

    static func arc(fraction value: Double) -> ProgressRingArc {
        if value.isNaN { return empty }
        return arc(unit: min(1, max(0, value)))
    }

    static func layout(diameter: CGFloat, stroke: CGFloat) -> ProgressRingLayout {
        let side: CGFloat = diameter.isFinite ? max(0, diameter) : 0
        let line: CGFloat = stroke.isFinite ? max(0, stroke) : 0
        let radius = max(0, (side - line) / 2)
        return ProgressRingLayout(side: side, stroke: line, radius: radius)
    }

    private static let empty = ProgressRingArc(fraction: 0, drawsProgress: false, cap: .round)
    private static let full = ProgressRingArc(fraction: 1, drawsProgress: true, cap: .butt)

    private static func arc(unit: Double) -> ProgressRingArc {
        if !unit.isFinite || unit <= 0 { return empty }
        if unit >= 1 { return full }
        return ProgressRingArc(fraction: unit, drawsProgress: true, cap: .round)
    }
}

/// Hollow ring. Diameter and stroke width are already logical points.
/// The view draws that size directly and does not apply a page-width factor.
struct ProgressRing: View {
    private let arc: ProgressRingArc
    private let diameter: CGFloat
    private let strokeWidth: CGFloat
    private let trackColor: Color
    private let progressColor: Color

    init(percent: Double, diameter: CGFloat, strokeWidth: CGFloat, trackColor: Color, progressColor: Color) {
        arc = ProgressRingMath.arc(percent: percent)
        self.diameter = diameter
        self.strokeWidth = strokeWidth
        self.trackColor = trackColor
        self.progressColor = progressColor
    }

    init(fraction: Double, diameter: CGFloat, strokeWidth: CGFloat, trackColor: Color, progressColor: Color) {
        arc = ProgressRingMath.arc(fraction: fraction)
        self.diameter = diameter
        self.strokeWidth = strokeWidth
        self.trackColor = trackColor
        self.progressColor = progressColor
    }

    var body: some View {
        let box = ProgressRingMath.layout(diameter: diameter, stroke: strokeWidth)
        let inner = box.radius * 2
        ZStack {
            Circle()
                .stroke(trackColor, style: StrokeStyle(lineWidth: box.stroke, lineCap: .butt))
                .frame(width: inner, height: inner)
            if arc.drawsProgress {
                progressStroke(inner: inner, stroke: box.stroke)
            }
        }
        .frame(width: box.width, height: box.height)
    }

    @ViewBuilder
    private func progressStroke(inner: CGFloat, stroke: CGFloat) -> some View {
        if arc.cap == .butt {
            Circle()
                .stroke(progressColor, style: StrokeStyle(lineWidth: stroke, lineCap: .butt))
                .frame(width: inner, height: inner)
        } else {
            Circle()
                .trim(from: 0, to: CGFloat(arc.fraction))
                .stroke(progressColor, style: StrokeStyle(lineWidth: stroke, lineCap: .round))
                .rotationEffect(.degrees(ProgressRingMath.startDegrees))
                .frame(width: inner, height: inner)
        }
    }
}

/// Home row ring at design width 390. Callers convert with the page scale once.
enum PackRingSpec {
    static let homeDiameter: CGFloat = 28
    static let homeStroke: CGFloat = 3.1
    static let homeTrack = Color(red: 226.0 / 255.0, green: 227.0 / 255.0, blue: 231.0 / 255.0)
    static let homeProgress = Color(red: 108.0 / 255.0, green: 92.0 / 255.0, blue: 231.0 / 255.0)
}
