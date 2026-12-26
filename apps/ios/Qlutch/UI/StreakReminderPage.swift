import SwiftUI

/// Static streak reminder page. Share entry only; no animation.
struct StreakReminderPage: View {
    let streakCount: Int
    let tier: String
    let weekDays: [StreakDayItem]
    let onContinue: () -> Void
    var onShare: () -> Void = {}

    var body: some View {
        GeometryReader { geo in
            let scale = min(geo.size.width, 430) / 390
            VStack(spacing: 16 * scale) {
                Text("\(streakCount) 天连胜！")
                    .font(.system(size: 34 * scale, weight: .heavy))
                    .foregroundStyle(Color(red: 15/255, green: 23/255, blue: 42/255))
                HStack(spacing: 8 * scale) {
                    Image(StreakTierName.imageName(tier)).resizable().scaledToFit().frame(width: 40 * scale, height: 40 * scale)
                    Text(StreakTierName.zh(tier)).font(.system(size: 20 * scale, weight: .semibold))
                }
                StreakWeekStrip(days: weekDays, scale: scale)
                Spacer()
                Image("streak_squirrel").resizable().scaledToFit().frame(width: 180 * scale, height: 180 * scale)
                Button(action: onContinue) {
                    Text("继续").frame(maxWidth: .infinity).padding(.vertical, 14 * scale)
                }
                .buttonStyle(.borderedProminent)
                Button(action: onShare) {
                    Text("分享连胜").frame(maxWidth: .infinity).padding(.vertical, 14 * scale)
                }
                .buttonStyle(.bordered)
            }
            .padding(.horizontal, 16 * scale)
            .padding(.top, 72 * scale)
            .padding(.bottom, 40 * scale)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(Color.white)
        }
    }
}

struct StreakWeekStrip: View {
    let days: [StreakDayItem]
    let scale: CGFloat
    private let labels = ["一", "二", "三", "四", "五", "六", "日"]
    var body: some View {
        HStack {
            ForEach(Array(days.prefix(7).enumerated()), id: \.offset) { index, day in
                VStack(spacing: 8 * scale) {
                    Text(index < labels.count ? labels[index] : "").font(.system(size: 12 * scale)).foregroundStyle(.secondary)
                    ZStack {
                        Circle().fill(connected(day) ? Color(red: 237/255, green: 233/255, blue: 254/255) : Color(red: 241/255, green: 245/255, blue: 249/255))
                        dayContent(day)
                    }
                    .frame(width: 36 * scale, height: 36 * scale)
                }
                .frame(maxWidth: .infinity)
            }
        }
    }
    private func connected(_ day: StreakDayItem) -> Bool { ["streak", "freeze", "repair"].contains(day.kind) }
    @ViewBuilder private func dayContent(_ day: StreakDayItem) -> some View {
        switch day.kind {
        case "streak", "repair":
            Image(StreakTierName.imageName(day.tier.isEmpty ? "basic" : day.tier)).resizable().scaledToFit().frame(width: 28 * scale, height: 28 * scale)
        case "freeze":
            Image("streak_ice").resizable().scaledToFit().frame(width: 28 * scale, height: 28 * scale)
        default:
            Text(dayNumber(day.day)).font(.system(size: 12 * scale)).foregroundStyle(.secondary)
        }
    }
    private func dayNumber(_ day: String) -> String {
        let n = String(day.suffix(2)).trimmingCharacters(in: CharacterSet(charactersIn: "0"))
        return n.isEmpty ? String(day.suffix(2)) : n
    }
}
