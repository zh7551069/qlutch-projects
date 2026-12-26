import SwiftUI

/// Streak calendar half-sheet. Title uses heavy weight (closest available). Share entry only.
struct StreakCalendarSheet: View {
    let snapshot: StreakSnapshot
    let onDismiss: () -> Void
    var onShare: () -> Void = {}
    let onGoLearn: () -> Void
    let onTapMissedDay: (String) -> Void

    private var goLabel: String {
        if snapshot.upgradeCard.isMax { return "去拿缟玛瑙连胜" }
        if !snapshot.upgradeCard.nextTier.isEmpty { return "去拿" + StreakTierName.zh(snapshot.upgradeCard.nextTier) + "连胜" }
        return "去拿下一档连胜"
    }

    var body: some View {
        PublicSheet(
            onDismiss: onDismiss,
            onClose: onDismiss,
            title: AnyView(Text("连胜").font(.system(size: 28, weight: .heavy))),
            footer: AnyView(
                VStack(spacing: 10) {
                    Button(action: onGoLearn) { Text(goLabel).frame(maxWidth: .infinity).padding(.vertical, 14) }.buttonStyle(.borderedProminent)
                    Button(action: onShare) { Text("分享连胜").frame(maxWidth: .infinity).padding(.vertical, 14) }.buttonStyle(.bordered)
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 12)
            )
        ) {
            VStack(alignment: .leading, spacing: 16) {
                HStack {
                    Text("\(snapshot.streakCount) 天")
                        .font(.system(size: 34, weight: .heavy))
                    Spacer()
                    inventory(icon: "streak_ice", count: snapshot.freezeInventory)
                    inventory(icon: "streak_wrench", count: snapshot.repairInventory)
                }
                StreakMonthGrid(days: snapshot.days, practiceDay: snapshot.practiceDay, onTapMissedDay: onTapMissedDay)
                if snapshot.upgradeCard.visible {
                    StreakUpgradeReminderCard(card: snapshot.upgradeCard)
                }
            }
            .padding(.bottom, 8)
        }
    }

    private func inventory(icon: String, count: Int) -> some View {
        HStack(spacing: 4) {
            Image(icon).resizable().scaledToFit().frame(width: 18, height: 18)
            Text("\(count)").font(.system(size: 14, weight: .semibold))
        }
        .padding(.horizontal, 10).padding(.vertical, 6)
        .background(Color(red: 241/255, green: 245/255, blue: 249/255))
        .clipShape(Capsule())
    }
}

struct StreakUpgradeReminderCard: View {
    let card: StreakUpgradeCard
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 8) {
                Image(StreakTierName.imageName(card.currentTier)).resizable().scaledToFit().frame(width: 36, height: 36)
                Text(StreakTierName.zh(card.currentTier)).font(.system(size: 18, weight: .semibold))
                if !card.isMax && !card.nextTier.isEmpty {
                    Text("→").foregroundStyle(.secondary)
                    Image(StreakTierName.imageName(card.nextTier)).resizable().scaledToFit().frame(width: 36, height: 36)
                    Text(StreakTierName.zh(card.nextTier)).font(.system(size: 18, weight: .semibold))
                }
            }
            if card.isMax {
                Text("已到最高等级").foregroundStyle(.secondary)
            } else {
                Text("还差 \(card.questionsToNext) 题").foregroundStyle(.secondary)
                GeometryReader { geo in
                    ZStack(alignment: .leading) {
                        Capsule().fill(Color(red: 226/255, green: 232/255, blue: 240/255))
                        Capsule().fill(Color(red: 139/255, green: 92/255, blue: 246/255))
                            .frame(width: geo.size.width * CGFloat(min(max(card.progress, 0), 1)))
                    }
                }
                .frame(height: 10)
            }
        }
        .padding(16)
        .background(Color(red: 248/255, green: 250/255, blue: 252/255))
        .clipShape(RoundedRectangle(cornerRadius: 16))
    }
}

struct StreakMonthGrid: View {
    let days: [StreakDayItem]
    let practiceDay: String
    let onTapMissedDay: (String) -> Void
    private let labels = ["一", "二", "三", "四", "五", "六", "日"]

    var body: some View {
        let byDay = Dictionary(uniqueKeysWithValues: days.map { ($0.day, $0) })
        let cells: [String?] = {
            guard let firstDay = days.first?.day, let first = dateOnly(firstDay) else {
                return days.map { Optional($0.day) }
            }
            let weekday = Calendar(identifier: .gregorian).component(.weekday, from: first)
            let mondayIndex = (weekday + 5) % 7
            return Array(repeating: nil, count: mondayIndex) + days.map { Optional($0.day) }
        }()
        let rows = stride(from: 0, to: cells.count, by: 7).map { Array(cells[$0..<min($0+7, cells.count)]) }
        return VStack(spacing: 8) {
            HStack {
                ForEach(labels, id: \.self) { Text($0).font(.system(size: 12)).foregroundStyle(.secondary).frame(width: 40) }
                Spacer(minLength: 0)
            }
            ForEach(Array(rows.enumerated()), id: \.offset) { _, row in
                HStack {
                    ForEach(Array(row.enumerated()), id: \.offset) { _, key in
                        cell(key.flatMap { byDay[$0] })
                    }
                    Spacer(minLength: 0)
                }
            }
        }
    }

    private func dateOnly(_ s: String) -> Date? {
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = TimeZone(secondsFromGMT: 0)!
        let parts = s.split(separator: "-").compactMap { Int($0) }
        guard parts.count == 3 else { return nil }
        return cal.date(from: DateComponents(year: parts[0], month: parts[1], day: parts[2]))
    }

    @ViewBuilder private func cell(_ item: StreakDayItem?) -> some View {
        let connected = item.map { ["streak", "freeze", "repair"].contains($0.kind) } ?? false
        ZStack {
            Circle().fill(connected ? Color(red: 237/255, green: 233/255, blue: 254/255) : Color.clear)
            if let item {
                switch item.kind {
                case "streak":
                    Image(StreakTierName.imageName(item.tier.isEmpty ? "basic" : item.tier)).resizable().scaledToFit().frame(width: 32, height: 32)
                case "freeze":
                    Image("streak_ice").resizable().scaledToFit().frame(width: 32, height: 32)
                case "repair":
                    ZStack(alignment: .bottomTrailing) {
                        Image(StreakTierName.imageName(item.tier.isEmpty ? "basic" : item.tier)).resizable().scaledToFit().frame(width: 32, height: 32)
                        Image("streak_repair_hammer").resizable().scaledToFit().frame(width: 18, height: 18)
                    }
                default:
                    Text(dayNumber(item.day)).font(.system(size: 13)).foregroundStyle(.secondary)
                }
            }
        }
        .frame(width: 40, height: 40)
        .onTapGesture {
            if let item, item.kind == "none", item.day < practiceDay {
                onTapMissedDay(item.day)
            }
        }
    }

    private func dayNumber(_ day: String) -> String {
        let n = String(day.suffix(2)).trimmingCharacters(in: CharacterSet(charactersIn: "0"))
        return n.isEmpty ? String(day.suffix(2)) : n
    }
}
