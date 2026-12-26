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
    private let lavender = Color(red: 244/255, green: 232/255, blue: 255/255)
    private let grayCircle = Color(red: 241/255, green: 245/255, blue: 249/255)
    private let grayNum = Color(red: 120/255, green: 130/255, blue: 148/255)

    var body: some View {
        let byDay = Dictionary(uniqueKeysWithValues: days.map { ($0.day, $0) })
        let monthKeys = Set(days.map(\.day))
        let cells = StreakCalendarLayout.monthCells(dayKeys: days.map(\.day))
        let rows = stride(from: 0, to: cells.count, by: 7).map { Array(cells[$0..<min($0+7, cells.count)]) }
        return VStack(spacing: 8) {
            HStack(spacing: 0) {
                ForEach(StreakCalendarLayout.weekdayLabelsSundayFirst, id: \.self) { label in
                    Text(label)
                        .font(.system(size: 14, weight: .bold))
                        .foregroundStyle(Color(red: 156/255, green: 164/255, blue: 178/255))
                        .frame(maxWidth: .infinity)
                }
            }
            ForEach(Array(rows.enumerated()), id: \.offset) { _, row in
                let kinds: [String?] = row.map { key in
                    guard let key else { return nil }
                    if let item = byDay[key] { return item.kind }
                    return "none"
                }
                let segments = StreakCalendarLayout.rowSegments(kindsInRow: kinds)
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
                            ForEach(Array(row.enumerated()), id: \.offset) { _, key in
                                dayCell(key: key, byDay: byDay, monthKeys: monthKeys)
                                    .frame(maxWidth: .infinity, minHeight: 48, maxHeight: 48)
                            }
                            ForEach(0..<(7 - row.count), id: \.self) { _ in
                                Color.clear.frame(maxWidth: .infinity, minHeight: 48, maxHeight: 48)
                            }
                        }
                    }
                }
                .frame(height: 48)
            }
        }
    }

    @ViewBuilder private func dayCell(key: String?, byDay: [String: StreakDayItem], monthKeys: Set<String>) -> some View {
        let item = key.flatMap { byDay[$0] }
        let isPad = key.map { !monthKeys.contains($0) } ?? false
        ZStack {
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
                    noneDay(dayKey: item.day)
                }
            } else if let key, isPad {
                noneDay(dayKey: key)
            }
            if let key, key == practiceDay {
                Circle().fill(Color(red: 1, green: 138/255, blue: 61/255)).frame(width: 6, height: 6)
                    .frame(maxHeight: .infinity, alignment: .bottom)
                    .padding(.bottom, 2)
            }
        }
        .contentShape(Rectangle())
        .onTapGesture {
            if let item, !isPad, item.kind == "none", item.day < practiceDay {
                onTapMissedDay(item.day)
            }
        }
    }

    private func noneDay(dayKey: String) -> some View {
        ZStack {
            Circle().fill(grayCircle).frame(width: 36, height: 36)
            Text(dayNumber(dayKey)).font(.system(size: 14, weight: .bold)).foregroundStyle(grayNum)
        }
    }

    private func dayNumber(_ day: String) -> String {
        let n = String(day.suffix(2)).trimmingCharacters(in: CharacterSet(charactersIn: "0"))
        return n.isEmpty ? String(day.suffix(2)) : n
    }
}
