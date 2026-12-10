import QuartzCore
import SwiftUI

/// Five light taps. Times are monotonic seconds from [CACurrentMediaTime].
/// A gap longer than 0.5s, or a span longer than 3s from the first tap, keeps
/// only the current tap. A move of [touchSlop] points or more is a swipe:
/// it clears the count and is not recorded.
@MainActor
final class EnvironmentTapGate {
    static let adjacent: TimeInterval = 0.5
    static let span: TimeInterval = 3
    static let required = 5
    /// UIKit does not publish a touch-slop constant. 10 points is the movement
    /// a tap is still treated as a tap.
    static let touchSlop: CGFloat = 10

    private var taps: [TimeInterval] = []

    func lightTap(at seconds: TimeInterval) -> Bool {
        let previous = taps.last
        let first = taps.first
        if let previous, seconds - previous > Self.adjacent {
            taps.removeAll()
        } else if let first, seconds - first > Self.span {
            taps.removeAll()
        }
        taps.append(seconds)
        if taps.count >= Self.required {
            taps.removeAll()
            return true
        }
        return false
    }

    func reset() {
        taps.removeAll()
    }
}

struct EnvironmentTapCatcher: ViewModifier {
    var onSequence: () -> Void
    @State private var gate = EnvironmentTapGate()
    @State private var swiped = false

    func body(content: Content) -> some View {
        content.simultaneousGesture(
            DragGesture(minimumDistance: 0)
                .onChanged { value in
                    if distance(value.translation) >= EnvironmentTapGate.touchSlop {
                        swiped = true
                        gate.reset()
                    }
                }
                .onEnded { value in
                    let moved = swiped || distance(value.translation) >= EnvironmentTapGate.touchSlop
                    swiped = false
                    if moved {
                        gate.reset()
                        return
                    }
                    if gate.lightTap(at: CACurrentMediaTime()) {
                        onSequence()
                    }
                }
        )
    }

    private func distance(_ translation: CGSize) -> CGFloat {
        hypot(translation.width, translation.height)
    }
}
