import UIKit
import SwiftUI

/// Streak reminder page. Share entry only. Middle squirrel is the looping jump animation.
struct StreakReminderPage: View {
    let streakCount: Int
    let tier: String
    let weekDays: [StreakDayItem]
    let practiceDay: String
    let onContinue: () -> Void
    var onShare: () -> Void = {}

    var body: some View {
        GeometryReader { geo in
            let scale = min(min(geo.size.width, 430) / 390, 430.0 / 390.0)
            VStack(spacing: 0) {
                Text("\(streakCount) 天连胜！")
                    .font(.system(size: 34 * scale, weight: .heavy))
                    .foregroundStyle(QlutchDarkTheme.ink(Color(red: 15/255, green: 23/255, blue: 42/255)))
                    .padding(.top, 72 * scale)
                Image(StreakTierName.imageName(tier))
                    .resizable().scaledToFit()
                    .frame(width: 56 * scale, height: 56 * scale)
                    .padding(.top, 16 * scale)
                Text(StreakTierName.zh(tier))
                    .font(.system(size: 15 * scale, weight: .bold))
                    .foregroundStyle(QlutchDarkTheme.ink(Color(red: 15/255, green: 23/255, blue: 42/255)))
                    .padding(.top, 8 * scale)
                StreakJumpAnimation(scale: scale)
                    .padding(.top, 20 * scale)
                StreakWeekStrip(days: weekDays, practiceDay: practiceDay)
                    .padding(.top, 20 * scale)
                    .padding(.horizontal, 16 * scale)
                Spacer(minLength: 0)
                Button(action: onShare) {
                    HStack(spacing: 8 * scale) {
                        Image("streak_share_export_reminder")
                            .resizable().scaledToFit()
                            .frame(width: 24 * scale, height: 24 * scale)
                        Text("分享连胜")
                            .font(.system(size: 16 * scale, weight: .bold))
                            .foregroundStyle(QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)))
                    }
                        .frame(maxWidth: .infinity)
                        .frame(height: 52 * scale)
                        .background(QlutchDarkTheme.surface(Color.white))
                        .overlay(
                            RoundedRectangle(cornerRadius: 26 * scale)
                                .stroke(QlutchDarkTheme.border(Color(red: 228/255, green: 232/255, blue: 245/255)), lineWidth: 1.5)
                        )
                        .clipShape(RoundedRectangle(cornerRadius: 26 * scale))
                }
                .buttonStyle(.plain)
                .padding(.horizontal, 16 * scale)
                Button(action: onContinue) {
                    Text("继续")
                        .font(.system(size: 16 * scale, weight: .bold))
                        .foregroundStyle(QlutchDarkTheme.active ? QlutchDarkTheme.ink : Color.white)
                        .frame(maxWidth: .infinity)
                        .frame(height: 52 * scale)
                        .background(QlutchDarkTheme.active ? QlutchDarkTheme.page : Color(red: 15/255, green: 23/255, blue: 42/255))
                        .clipShape(RoundedRectangle(cornerRadius: 26 * scale))
                        .overlay(RoundedRectangle(cornerRadius: 26 * scale).stroke(QlutchDarkTheme.active ? QlutchDarkTheme.primaryStroke : Color.clear, lineWidth: QlutchDarkTheme.active ? 2 : 0))
                }
                .buttonStyle(.plain)
                .padding(.horizontal, 16 * scale)
                .padding(.top, 12 * scale)
                .padding(.bottom, 40 * scale)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(QlutchDarkTheme.page(Color.white))
        }
    }
}

struct StreakWeekStrip: View {
    let days: [StreakDayItem]
    let practiceDay: String
    private let lavender = Color(red: 244/255, green: 232/255, blue: 255/255)
    private let grayCircle = Color(red: 241/255, green: 245/255, blue: 249/255)
    private let grayNum = Color(red: 120/255, green: 130/255, blue: 148/255)
    private let orangeDot = Color(red: 255/255, green: 138/255, blue: 61/255)

    var body: some View {
        let week = Array(days.prefix(7))
        let kinds = week.map { Optional($0.kind) }
        let segments = StreakCalendarLayout.rowSegments(kindsInRow: kinds)
        return VStack(spacing: 8) {
            HStack(spacing: 0) {
                ForEach(StreakCalendarLayout.weekdayLabelsSundayFirst, id: \.self) { label in
                    Text(label).font(.system(size: 12, weight: .bold))
                        .foregroundStyle(Color(red: 156/255, green: 164/255, blue: 178/255))
                        .frame(maxWidth: .infinity)
                }
            }
            GeometryReader { geo in
                let cellW = geo.size.width / 7
                ZStack(alignment: .topLeading) {
                    ForEach(Array(segments.enumerated()), id: \.offset) { _, seg in
                        RoundedRectangle(cornerRadius: 24)
                            .fill(lavender)
                            .frame(width: cellW * CGFloat(seg.count), height: 48)
                            .offset(x: cellW * CGFloat(seg.lowerBound))
                    }
                    HStack(spacing: 0) {
                        ForEach(Array(week.enumerated()), id: \.offset) { _, day in
                            ZStack {
                                switch day.kind {
                                case "streak":
                                    Image(StreakTierName.imageName(day.tier.isEmpty ? "basic" : day.tier))
                                        .resizable().scaledToFit().frame(width: 28, height: 28)
                                case "repair":
                                    ZStack(alignment: .bottomTrailing) {
                                        Image(StreakTierName.imageName(day.tier.isEmpty ? "basic" : day.tier))
                                            .resizable().scaledToFit().frame(width: 28, height: 28)
                                        Image("streak_repair_hammer")
                                            .resizable().scaledToFit().frame(width: 16, height: 16)
                                    }
                                    .frame(width: 32, height: 32)
                                case "freeze":
                                    Image("streak_ice").resizable().scaledToFit().frame(width: 28, height: 28)
                                default:
                                    ZStack {
                                        Circle().fill(grayCircle).frame(width: 36, height: 36)
                                        Text(dayNumber(day.day))
                                            .font(.system(size: 12, weight: .bold))
                                            .foregroundStyle(grayNum)
                                    }
                                }
                            }
                            .frame(maxWidth: .infinity, minHeight: 48, maxHeight: 48)
                        }
                        ForEach(0..<(7 - week.count), id: \.self) { _ in
                            Color.clear.frame(maxWidth: .infinity, minHeight: 48, maxHeight: 48)
                        }
                    }
                    HStack(spacing: 0) {
                        ForEach(Array(week.enumerated()), id: \.offset) { _, day in
                            Group {
                                if day.day == practiceDay {
                                    Circle().fill(orangeDot).frame(width: 6, height: 6)
                                } else {
                                    Color.clear.frame(width: 6, height: 6)
                                }
                            }
                            .frame(maxWidth: .infinity)
                        }
                        ForEach(0..<(7 - week.count), id: \.self) { _ in
                            Color.clear.frame(maxWidth: .infinity)
                        }
                    }
                    .offset(y: 52)
                }
            }
            .frame(height: 68)
        }
    }

    private func dayNumber(_ day: String) -> String {
        let n = String(day.suffix(2)).trimmingCharacters(in: CharacterSet(charactersIn: "0"))
        return n.isEmpty ? String(day.suffix(2)) : n
    }
}

private struct StreakJumpAnimation: View {
    let scale: CGFloat
    @State private var frames: [UIImage] = []
    @State private var index = 0

    var body: some View {
        Group {
            if frames.indices.contains(index) {
                Image(uiImage: frames[index])
                    .resizable()
                    .scaledToFit()
            } else {
                Color.clear
            }
        }
        .frame(width: 220 * scale, height: 280 * scale)
        .task {
            let loaded = await Task.detached(priority: .userInitiated) {
                StreakJumpFrames.load()
            }.value
            frames = loaded
            index = 0
            guard !loaded.isEmpty else { return }
            while !Task.isCancelled {
                try? await Task.sleep(nanoseconds: 40_000_000)
                if Task.isCancelled { break }
                index = (index + 1) % loaded.count
            }
        }
    }
}

private enum StreakJumpFrames {
    static func load() -> [UIImage] {
        let frames = (1...50).compactMap { i -> UIImage? in
            let name = String(format: "frame-%03d", i)
            let url = Bundle.main.url(forResource: name, withExtension: "png", subdirectory: "StreakJump")
                ?? Bundle.main.url(forResource: name, withExtension: "png")
            guard let url else { return nil }
            return thumbnail(url)
        }
        return frames.count == 50 ? frames : []
    }

    /// 50 帧不透明范围的并集，含抬手和脚下接触影。所有帧用同一范围裁掉透明边。
    private static let crop = CGRect(x: 66, y: 177, width: 803, height: 1289)

    private static func thumbnail(_ url: URL) -> UIImage? {
        guard let source = CGImageSourceCreateWithURL(url as CFURL, nil) else { return nil }
        guard let cg = CGImageSourceCreateImageAtIndex(source, 0, nil) else { return nil }
        guard cg.width == 1080, cg.height == 1920 else { return nil }
        guard let cropped = cg.cropping(to: crop) else { return nil }
        return scaled(cropped, maxHeight: 840)
    }

    private static func scaled(_ image: CGImage, maxHeight: Int) -> UIImage? {
        let targetH = min(maxHeight, image.height)
        let targetW = max(1, Int((CGFloat(image.width) * CGFloat(targetH) / CGFloat(image.height)).rounded()))
        guard let ctx = CGContext(
            data: nil,
            width: targetW,
            height: targetH,
            bitsPerComponent: 8,
            bytesPerRow: 0,
            space: CGColorSpaceCreateDeviceRGB(),
            bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
        ) else { return nil }
        ctx.interpolationQuality = .high
        ctx.clear(CGRect(x: 0, y: 0, width: targetW, height: targetH))
        ctx.draw(image, in: CGRect(x: 0, y: 0, width: targetW, height: targetH))
        guard let out = ctx.makeImage() else { return nil }
        return UIImage(cgImage: out)
    }
}
