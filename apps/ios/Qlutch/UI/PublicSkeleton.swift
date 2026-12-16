import SwiftUI

enum SkeletonTone {
    static let base = Color(red: 230 / 255, green: 234 / 255, blue: 242 / 255)
    static let highlight = Color(red: 245 / 255, green: 247 / 255, blue: 251 / 255)
}

/// 首屏加载骨架屏的占位块：浅灰蓝底 + 一道斜向高光从左到右扫过（1.3s 线性循环）。
/// 系统开启「减弱动态效果」时高光不动，只留静止底色。
/// 尺寸由调用方的 frame 决定；圆角默认 8，可用 cornerRadius 覆盖（如 999 做胶囊/圆形）。
struct SkeletonBlock: View {
    var cornerRadius: CGFloat = 8
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var phase: CGFloat = 0

    var body: some View {
        GeometryReader { proxy in
            let w = max(proxy.size.width, 1)
            let h = max(proxy.size.height, 1)
            let band = w + h
            let start = -band + phase * 3 * band
            let shape = RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
            if reduceMotion {
                shape.fill(SkeletonTone.base)
            } else {
                shape.fill(
                    LinearGradient(
                        colors: [SkeletonTone.base, SkeletonTone.highlight, SkeletonTone.base],
                        startPoint: UnitPoint(x: start / w, y: 0),
                        endPoint: UnitPoint(x: (start + band) / w, y: 1)
                    )
                )
            }
        }
        .onAppear {
            guard !reduceMotion else { return }
            withAnimation(.linear(duration: 1.3).repeatForever(autoreverses: false)) { phase = 1 }
        }
    }
}
