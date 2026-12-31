import Foundation
import AVFoundation

/// Dual-track Live BGM (P38): waiting = challenge-wait-loop, answering = race-quiz-loop.
enum LiveAudio {
    nonisolated(unsafe) private static var player: AVAudioPlayer?
    nonisolated(unsafe) private static var currentName: String?

    static func playLoop(answering: Bool) {
        let primary = answering ? "race-quiz-loop" : "challenge-wait-loop"
        if player?.isPlaying == true, currentName == primary { return }
        stop()
        let names = answering
            ? ["race-quiz-loop", "race_quiz_loop"]
            : ["challenge-wait-loop", "challenge_wait_loop"]
        for name in names {
            if let url = Bundle.main.url(forResource: name, withExtension: "m4a", subdirectory: "Live")
                ?? Bundle.main.url(forResource: name, withExtension: "m4a", subdirectory: "live")
                ?? Bundle.main.url(forResource: name, withExtension: "wav", subdirectory: "Live")
                ?? Bundle.main.url(forResource: name, withExtension: "wav", subdirectory: "live")
                ?? Bundle.main.url(forResource: name, withExtension: "m4a")
                ?? Bundle.main.url(forResource: name, withExtension: "wav") {
                do {
                    let p = try AVAudioPlayer(contentsOf: url)
                    p.numberOfLoops = -1
                    p.prepareToPlay()
                    p.play()
                    player = p
                    currentName = name
                } catch {
                    player = nil
                    currentName = nil
                }
                return
            }
        }
    }

    static func stop() {
        player?.stop()
        player = nil
        currentName = nil
    }
}
