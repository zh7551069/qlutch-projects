import SwiftUI

enum QlutchDarkTheme {
    static let page = Color(red: 23 / 255, green: 29 / 255, blue: 50 / 255)
    static let border = Color(red: 85 / 255, green: 98 / 255, blue: 138 / 255)
    static let ink = Color(red: 247 / 255, green: 248 / 255, blue: 255 / 255)
    static let muted = Color(red: 194 / 255, green: 199 / 255, blue: 232 / 255)
    static let primaryStroke = Color(red: 194 / 255, green: 199 / 255, blue: 232 / 255)
    static let scrim = Color(red: 11 / 255, green: 16 / 255, blue: 28 / 255)

    /// Mirrored from DarkModeCenter.apply so Color helpers stay nonisolated-safe.
    nonisolated(unsafe) static var active = false

    static func page(_ light: Color) -> Color { active ? Self.page : light }
    static func surface(_ light: Color = PublicTone.white) -> Color { active ? Self.page : light }
    static func border(_ light: Color = PublicTone.line) -> Color { active ? Self.border : light }
    static func ink(_ light: Color = PublicTone.ink) -> Color { active ? Self.ink : light }
    static func muted(_ light: Color = PublicTone.muted) -> Color { active ? Self.muted : light }
}
