import Foundation
import SwiftUI

enum ShellRules {
    static let swatches = ["#7ED957", "#6C5CE7", "#2F6BFF", "#FF8A3D", "#E255A1", "#20244A"]
    /// Drawn stepper start. It is not a coin price and not the only quantity.
    static let giftStepperStart = 5

    static func sheetCount(_ cardCount: Int) -> String { "\(cardCount) 张" }
    static func canOpenPack(_ packId: String?) -> Bool { packId?.isEmpty == false }
    static func permissionCode(_ label: String) -> String { label == "编辑权限" ? "edit" : "view" }
    static func copyTitle(_ title: String) -> String { "「\(title)」副本" }
    static func insufficientCoins(_ code: String) -> Bool { code == "WALLET_INSUFFICIENT_COINS" }
    static func peerSubmittable(_ accountId: String?) -> Bool { accountId?.isEmpty == false }
    static func colorHex(_ index: Int) -> String { swatches.indices.contains(index) ? swatches[index] : swatches[1] }
    static func giftQuantity(_ current: Int) -> Int { current >= 1 ? current : 1 }
    static func clockLabel(_ updatedAt: String) -> String {
        guard let marker = updatedAt.firstIndex(of: "T") else { return "" }
        let start = updatedAt.index(after: marker)
        guard updatedAt.distance(from: start, to: updatedAt.endIndex) >= 5 else { return "" }
        return String(updatedAt[start..<updatedAt.index(start, offsetBy: 5)])
    }
    static func barColor(_ hex: String) -> Color {
        let value = hex.trimmingCharacters(in: CharacterSet(charactersIn: "#"))
        guard value.count == 6, let number = Int(value, radix: 16) else { return Color(red: 108 / 255, green: 92 / 255, blue: 231 / 255) }
        return Color(
            red: Double((number >> 16) & 0xFF) / 255,
            green: Double((number >> 8) & 0xFF) / 255,
            blue: Double(number & 0xFF) / 255
        )
    }
}
