import SwiftUI

/// 圆与正五边形来回变形的等待 loading。约 1.5 秒一轮，变成五边形时顺时针摆约 65°，
/// 五边形阶段缩到 0.76。外层 16 设计像素，按调用方传入的内容宽/390 scale 只换算一次。
/// 用 TimelineView(.animation) 按时间驱动，系统「减少动态效果」开启时仍播放。
struct PublicMorphLoading: View {
    let scale: CGFloat
    var color: Color = QlutchDarkTheme.ink(Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255))
    private let period: Double = 1.5
    private let swingDegrees: Double = 65
    private let pentagonScale: Double = 0.76
    private let samples = 180

    var body: some View {
        TimelineView(.animation) { timeline in
            Canvas { context, size in
                let seconds = timeline.date.timeIntervalSinceReferenceDate
                let phase = seconds.truncatingRemainder(dividingBy: period) / period
                // 0 → 圆，0.5 → 五边形，1 → 圆，平滑往返。
                let morph = (1 - cos(2 * Double.pi * phase)) / 2
                let circleR = Double(min(size.width, size.height)) / 2
                let shapeScale = 1 - (1 - pentagonScale) * morph
                // 屏幕坐标 y 向下，角度增大即顺时针。
                let rotation = swingDegrees * morph * Double.pi / 180
                let cx = Double(size.width) / 2
                let cy = Double(size.height) / 2
                var path = Path()
                for i in 0..<samples {
                    let theta = 2 * Double.pi * Double(i) / Double(samples)
                    let pent = Self.pentagonRadius(theta - rotation) * circleR
                    let r = (circleR * (1 - morph) + pent * morph) * shapeScale
                    let point = CGPoint(x: cx + r * cos(theta), y: cy + r * sin(theta))
                    if i == 0 { path.move(to: point) } else { path.addLine(to: point) }
                }
                path.closeSubpath()
                context.fill(path, with: .color(color))
            }
        }
        .frame(width: 16 * scale, height: 16 * scale)
    }

    /// 正五边形（外接圆半径 1，一个顶点朝上）在方向 angle 上的边界半径。
    private static func pentagonRadius(_ angle: Double) -> Double {
        let sector = 2 * Double.pi / 5
        var a = (angle + Double.pi / 2).truncatingRemainder(dividingBy: sector)
        if a < 0 { a += sector }
        let local = a - sector / 2
        return cos(sector / 2) / cos(local)
    }
}
