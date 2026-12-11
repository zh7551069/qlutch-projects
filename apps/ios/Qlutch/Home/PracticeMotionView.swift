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
    let onFinished: () -> Void
    @State private var index = 0
    @State private var frames: [UIImage] = []

    var body: some View {
        Group {
            if let kind, !frames.isEmpty {
                Image(uiImage: frames[min(index, frames.count - 1)])
                    .resizable()
                    .scaledToFit()
                    .frame(width: 220, height: 220)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .allowsHitTesting(false)
        .onChange(of: kind?.folder) { _, _ in
            load()
        }
        .onAppear { load() }
    }

    private func load() {
        guard let kind else { return }
        frames = (1...25).compactMap { i in
            let name = String(format: "f-%02d", i)
            guard let url = Bundle.main.url(forResource: name, withExtension: "png", subdirectory: kind.folder) else { return nil }
            return UIImage(contentsOfFile: url.path)
        }
        index = 0
        guard !frames.isEmpty else {
            onFinished()
            return
        }
        Task {
            while index < frames.count - 1 {
                try? await Task.sleep(nanoseconds: 40_000_000)
                index += 1
            }
            try? await Task.sleep(nanoseconds: 40_000_000)
            onFinished()
        }
    }
}
