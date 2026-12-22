import AVFoundation
import UIKit

enum PracticeSound {
    private nonisolated(unsafe) static var players: [String: AVAudioPlayer] = [:]

    static func ensure() {
        if !players.isEmpty { return }
        for name in ["correct", "combo", "wrong", "success", "multi_partial", "hint_reveal"] {
            guard let url = Bundle.main.url(forResource: name, withExtension: "wav", subdirectory: "PracticeRun/audios") else { continue }
            players[name] = try? AVAudioPlayer(contentsOf: url)
            players[name]?.prepareToPlay()
        }
        try? AVAudioSession.sharedInstance().setCategory(.ambient, options: [.mixWithOthers])
        try? AVAudioSession.sharedInstance().setActive(true)
    }

    static func play(_ name: String) {
        ensure()
        // 新反馈音立刻打断上一条，连续点选时不会叠音。
        for (key, player) in players where key != name {
            if player.isPlaying {
                player.stop()
                player.currentTime = 0
            }
        }
        players[name]?.currentTime = 0
        players[name]?.play()
    }

    @MainActor
    static func vibrateWrong() {
        UIImpactFeedbackGenerator(style: .medium).impactOccurred()
    }
}
