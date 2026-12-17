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
    @State private var index = 0
    @State private var frames: [UIImage] = []

    var body: some View {
        Group {
            if !frames.isEmpty {
                let frame = frames[min(index, frames.count - 1)]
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
        let loaded = (1...last).compactMap { i -> UIImage? in
            let name = String(format: "f-%02d", i)
            guard let url = Bundle.main.url(forResource: name, withExtension: "png", subdirectory: kind.folder) else { return nil }
            return UIImage(contentsOfFile: url.path)
        }
        frames = loaded
        guard !loaded.isEmpty else {
            onFinished()
            return
        }
        if startAtEnd {
            index = loaded.count - 1
            onFinished()
            return
        }
        index = 0
        while index < loaded.count - 1 {
            try? await Task.sleep(nanoseconds: 40_000_000)
            if Task.isCancelled { return }
            index += 1
        }
        if holdLastFrame {
            onFinished()
            return
        }
        try? await Task.sleep(nanoseconds: 40_000_000)
        if Task.isCancelled { return }
        onFinished()
    }
}
