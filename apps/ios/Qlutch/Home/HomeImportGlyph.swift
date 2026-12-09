import SwiftUI

/// Home import marks. The slot is already the page scale, so these marks
/// fit the official Phosphor Regular viewBox into that slot and do not scale again.
/// File, photo, and more fill an 18 slot. The plus mark fills the slot it is given;
/// the circle button passes the shared 18 container. plusSlot keeps the earlier 20 measure.

enum HomeQuickIcon { case File, Photo, More }

enum HomeImportGlyph {
    static let quickSlot: CGFloat = 18
    static let plusSlot: CGFloat = 20
}

struct HomeImportPlusMark: View {
    var tint: Color = PublicTone.navy
    var body: some View {
        PhosphorMark(icon: .plus, tint: tint)
    }
}

struct HomeQuickIconMark: View {
    let kind: HomeQuickIcon
    var tint: Color = PublicTone.navy
    var body: some View {
        PhosphorMark(icon: phosphor, tint: tint)
    }

    private var phosphor: PhosphorIcon {
        switch kind {
        case .File: return .trayArrowUp
        case .Photo: return .camera
        case .More: return .caretDown
        }
    }
}
