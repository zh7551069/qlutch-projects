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
                StreakWeekStrip(days: weekDays)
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
    private let lavender = Color(red: 244/255, green: 232/255, blue: 255/255)
    private let grayCircle = Color(red: 241/255, green: 245/255, blue: 249/255)
    private let grayNum = Color(red: 120/255, green: 130/255, blue: 148/255)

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
                                case "streak", "repair":
                                    Image(StreakTierName.imageName(day.tier.isEmpty ? "basic" : day.tier)).resizable().scaledToFit().frame(width: 28, height: 28)
                                case "freeze":
                                    Image("streak_ice").resizable().scaledToFit().frame(width: 28, height: 28)
                                default:
                                    ZStack {
                                        Circle().fill(grayCircle).frame(width: 36, height: 36)
                                        Text(dayNumber(day.day)).font(.system(size: 12, weight: .bold)).foregroundStyle(grayNum)
                                    }
                                }
                            }
                            .frame(maxWidth: .infinity, minHeight: 48, maxHeight: 48)
                        }
                        ForEach(0..<(7 - week.count), id: \.self) { _ in
                            Color.clear.frame(maxWidth: .infinity, minHeight: 48, maxHeight: 48)
                        }
                    }
                }
            }
            .frame(height: 48)
        }
    }

    private func dayNumber(_ day: String) -> String {
        let n = String(day.suffix(2)).trimmingCharacters(in: CharacterSet(charactersIn: "0"))
        return n.isEmpty ? String(day.suffix(2)) : n
    }
}
