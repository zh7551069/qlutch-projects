import SwiftUI
import UIKit

enum PracticeMotionKind {
    case yellowHeart, bullseye, success
    var folder: String {
        switch self {
        case .yellowHeart: return "PracticeRun/motions/yellow-heart"
        case .bullseye: return "PracticeRun/motions/bullseye"
        case .success: return "PracticeRun/motions/success"
        }
    }
}

struct PracticeMotionOverlay: View {
    let kind: PracticeMotionKind?
    var fullBleed: Bool = false
    var holdLastFrame: Bool = false
    var startAtEnd: Bool = false
    let onFinished: () -> Void
    @State private var frame: UIImage?

    var body: some View {
        Group {
            if let frame {
                if fullBleed {
                    GeometryReader { geo in
                        Image(uiImage: frame)
                            .resizable()
                            .frame(width: geo.size.width, height: geo.size.width * 844.0 / 390.0, alignment: .top)
                            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
                    }
                } else {
                    Image(uiImage: frame)
                        .resizable()
                        .scaledToFit()
                        .frame(width: 220, height: 220)
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .allowsHitTesting(false)
        .task(id: playbackKey) { await play() }
    }

    private var playbackKey: String {
        kind?.folder ?? ""
    }

    private func play() async {
        guard let kind else { return }
        let last = kind == .success ? 50 : 25
        let names = (1...last).map { String(format: "f-%02d", $0) }
        if startAtEnd {
            frame = await decode(kind: kind, name: names[names.count - 1])
            onFinished()
            return
        }
        let start = Date()
        var shown = -1
        let lastIndex = names.count - 1
        while true {
            if Task.isCancelled { return }
            let elapsed = Date().timeIntervalSince(start)
            let index = min(lastIndex, max(0, Int(elapsed / 0.04)))
            if index != shown {
                if let decoded = await decode(kind: kind, name: names[index]) {
                    frame = decoded
                }
                shown = index
            }
            if index >= lastIndex { break }
            try? await Task.sleep(nanoseconds: 16_000_000)
        }
        if frame == nil {
            onFinished()
            return
        }
        if holdLastFrame {
            onFinished()
            return
        }
        let remain = Double(names.count) * 0.04 - Date().timeIntervalSince(start)
        if remain > 0 {
            try? await Task.sleep(nanoseconds: UInt64(remain * 1_000_000_000))
        }
        if Task.isCancelled { return }
        onFinished()
    }

    private func decode(kind: PracticeMotionKind, name: String) async -> UIImage? {
        let folder = kind.folder
        return await Task.detached(priority: .userInitiated) {
            guard let url = Bundle.main.url(forResource: name, withExtension: "png", subdirectory: folder) else { return nil }
            guard let image = UIImage(contentsOfFile: url.path) else { return nil }
            return image.preparingForDisplay() ?? image
        }.value
    }
}
