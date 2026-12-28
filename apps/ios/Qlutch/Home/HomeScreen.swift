import SwiftUI
import UIKit

struct StudyFloat: View {
    var slotWidth: Double = HomeRules.studySlotWidth
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        let place = HomeRules.studyPlacement(slotWidth: slotWidth)
        TimelineView(.animation(minimumInterval: 1.0 / 60.0, paused: reduceMotion)) { timeline in
            let dy = reduceMotion ? 0 : HomeRules.floatOffset(
                elapsed: timeline.date.timeIntervalSinceReferenceDate,
                amplitude: HomeRules.floatAmplitudeForSlot(place.slotWidth)
            )
            ZStack(alignment: .topLeading) {
                HomeAsset(name: HomeArt.map)
                    .frame(width: place.slotWidth, height: place.slotHeight)
                HomeAsset(name: HomeArt.character)
                    .frame(width: place.characterW, height: place.characterH)
                    .offset(x: place.characterX, y: place.characterY + dy)
                HomeAsset(name: HomeArt.lettering)
                    .frame(width: place.letteringW, height: place.letteringH)
                    .offset(x: place.letteringX, y: place.letteringY)
            }
            .frame(width: place.slotWidth, height: place.slotHeight, alignment: .topLeading)
            .background(HomeTone.page)
        }
    }
}

struct HomeAsset: View {
    let name: String
    var crop = false
    var body: some View {
        if let image = HomeImage.uiImage(name) {
            Image(uiImage: image).resizable().aspectRatio(contentMode: crop ? .fill : .fit)
        } else {
            RoundedRectangle(cornerRadius: 8).fill(HomeTone.inviteTrack)
        }
    }
}

enum BridgeSlot {
    case home, practice, center, friends, profile

    var index: Int {
        switch self {
        case .home: return 0
        case .practice: return 1
        case .center: return 2
        case .friends: return 3
        case .profile: return 4
        }
    }
}

struct BridgeTab: View {
    let title: String
    let art: String
    let selected: Bool
    let slot: BridgeSlot
    let contentWidth: CGFloat
    let action: () -> Void

    private func px(_ design: CGFloat) -> CGFloat { TabBarMetrics.px(design, contentWidth) }

    var body: some View {
        if slot == .center {
            // The disc is TabCenterBump, which speaks 知识包. This slot stays in
            // the footer so the five names keep their order, and paints nothing.
            Color.clear.frame(width: 0, height: 0).accessibilityHidden(true)
        } else {
            sideIcon
        }
    }

    private var sideIcon: some View {
        let index = slot.index
        return HomeAsset(name: art)
            .frame(width: px(TabBarMetrics.glyphSize[index]), height: px(TabBarMetrics.glyphSize[index]))
            .contentShape(Rectangle())
            .onTapGesture(perform: action)
            .accessibilityLabel(title)
            .accessibilityAddTraits(.isButton)
            .accessibilityAddTraits(selected ? .isSelected : [])
            .offset(x: px(TabBarMetrics.imageLeft(index)), y: px(TabBarMetrics.glyphY[index]))
    }
}

struct TabBumpShadow: View {
    let contentWidth: CGFloat

    var body: some View {
        Canvas { context, size in
            let s = TabBarMetrics.scale(for: contentWidth)
            func u(_ design: CGFloat) -> CGFloat { design * s }
            let diameter = u(TabBarMetrics.bumpDiameter)
            let circle = Path(ellipseIn: CGRect(
                x: (size.width - diameter) / 2,
                y: u(TabBarMetrics.bumpY),
                width: diameter,
                height: diameter
            ))
            let island = Path(roundedRect: CGRect(
                x: u(TabBarMetrics.islandX),
                y: u(TabBarMetrics.islandY),
                width: u(TabBarMetrics.islandWidth),
                height: u(TabBarMetrics.islandHeight)
            ), cornerRadius: u(TabBarMetrics.islandRadius))
            // Full disc shadow first, then punch out the island so only the
            // part that sticks out above the bar remains.
            context.drawLayer { layer in
                layer.addFilter(.shadow(
                    color: HomeTone.tabShadow,
                    radius: u(TabBarMetrics.bumpShadowRadius),
                    x: 0,
                    y: u(TabBarMetrics.bumpShadowY)
                ))
                layer.fill(circle, with: .color(.white))
            }
            context.blendMode = .destinationOut
            context.fill(island, with: .color(.white))
        }
        .frame(
            width: TabBarMetrics.px(TabBarMetrics.frameWidth, contentWidth),
            height: TabBarMetrics.px(TabBarMetrics.frameHeight, contentWidth)
        )
        .allowsHitTesting(false)
    }
}

struct TabCenterBump: View {
    let contentWidth: CGFloat
    let selected: Bool
    let action: () -> Void

    private func px(_ design: CGFloat) -> CGFloat { TabBarMetrics.px(design, contentWidth) }

    var body: some View {
        Circle()
            .fill(QlutchDarkTheme.surface(Color.white))
            .frame(width: px(TabBarMetrics.bumpDiameter), height: px(TabBarMetrics.bumpDiameter))
            .overlay(alignment: .top) {
                HomeAsset(name: HomeArt.tabPk)
                    .frame(width: px(TabBarMetrics.bumpIcon), height: px(TabBarMetrics.bumpIcon))
                    .offset(y: px(TabBarMetrics.bumpIconTop))
            }
            .offset(y: px(TabBarMetrics.bumpY))
            .contentShape(Circle())
            .onTapGesture(perform: action)
            .accessibilityLabel("知识包")
            .accessibilityAddTraits(.isButton)
            .accessibilityAddTraits(selected ? .isSelected : [])
    }
}

enum HomeTone {
    static let page = Color(red: 242 / 255, green: 245 / 255, blue: 247 / 255)
    static let ink = Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255)
    static let muted = Color(red: 124 / 255, green: 132 / 255, blue: 143 / 255)
    static let slate = Color(red: 100 / 255, green: 116 / 255, blue: 139 / 255)
    static let card = Color.white
    static let brand = Color(red: 108 / 255, green: 92 / 255, blue: 231 / 255)
    static let badge = Color(red: 124 / 255, green: 56 / 255, blue: 232 / 255)
    static let inviteTrack = Color(red: 238 / 255, green: 233 / 255, blue: 254 / 255)
    static let line = Color(red: 225 / 255, green: 232 / 255, blue: 240 / 255)
    static let ringTrack = Color(red: 241 / 255, green: 245 / 255, blue: 249 / 255)
    static let tabShadow = Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255).opacity(0.08)
}
