import Foundation
import AVFoundation

enum LiveAudio {
    nonisolated(unsafe) private static var player: AVAudioPlayer?

    static func playLoop(answering: Bool) {
        stop()
        let names = ["race-quiz-loop", "race_quiz_loop"]
        for name in names {
            if let url = Bundle.main.url(forResource: name, withExtension: "m4a", subdirectory: "live")
                ?? Bundle.main.url(forResource: name, withExtension: "wav", subdirectory: "live")
                ?? Bundle.main.url(forResource: name, withExtension: "m4a")
                ?? Bundle.main.url(forResource: name, withExtension: "wav") {
                do {
                    let p = try AVAudioPlayer(contentsOf: url)
                    p.numberOfLoops = -1
                    p.prepareToPlay()
                    p.play()
                    player = p
                } catch {
                    player = nil
                }
                _ = answering
                return
            }
        }
    }

    static func stop() {
        player?.stop()
        player = nil
    }
}
