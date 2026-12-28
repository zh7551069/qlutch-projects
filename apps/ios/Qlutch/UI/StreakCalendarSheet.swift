import SwiftUI

/// Streak calendar half-sheet. Title uses heavy weight (closest available). Share entry only.
struct StreakCalendarSheet: View {
    let snapshot: StreakSnapshot
    let onDismiss: () -> Void
    var onShare: () -> Void = {}
    let onGoLearn: () -> Void
    let onTapMissedDay: (String) -> Void
    var onOpenShop: () -> Void = {}

    private var goLabel: String {
        if snapshot.upgradeCard.isMax { return "去拿缟玛瑙连胜" }
        if !snapshot.upgradeCard.nextTier.isEmpty { return "去拿" + StreakTierName.zh(snapshot.upgradeCard.nextTier) + "连胜" }
        return "去拿下一档连胜"
    }

    var body: some View {
        PublicSheet(
            onDismiss: onDismiss,
            footer: AnyView(
                VStack(spacing: 12) {
                    ActionButton(type: .Secondary, label: "分享连胜", iconSize: 22, heightPx: 52, action: onShare) {
                        Image("streak_share_export_calendar").resizable().scaledToFit()
                    }
                    ActionButton(type: .Primary, label: goLabel, iconSize: 22, heightPx: 52, action: onGoLearn) {
                        Image("streak_share_icon").resizable().scaledToFit().frame(width: 29.41, height: 22)
                    }
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 12)
            )
        ) {
            VStack(alignment: .leading, spacing: 16) {
                HStack(spacing: 10) {
                    Button(action: onOpenShop) {
                        inventory(icon: "streak_ice", count: snapshot.freezeInventory)
                    }
                    .buttonStyle(.plain)
                    inventory(icon: "streak_wrench", count: snapshot.repairInventory)
                    Spacer()
                    CircleIconButton(diameter: 42, action: onDismiss) {
                        CircleIconMark(kind: .Close)
                    }
                }
                VStack(spacing: 4) {
                    Text("\(snapshot.streakCount) 天")
                        .font(qlutchFont("NotoSansSC-ExtraBold", 18))
                        .foregroundStyle(QlutchDarkTheme.ink(Color(red: 22/255, green: 28/255, blue: 42/255)))
                        .frame(maxWidth: .infinity)
                    Text("连胜")
                        .font(qlutchFont("NotoSansSC-ExtraBold", 54))
                        .foregroundStyle(QlutchDarkTheme.ink(Color(red: 15/255, green: 23/255, blue: 42/255)))
                        .frame(maxWidth: .infinity)
                }
                if snapshot.upgradeCard.visible {
                    StreakUpgradeReminderCard(card: snapshot.upgradeCard)
                }
                Text(monthLabel(snapshot.month))
                    .font(qlutchFont("NotoSansSC-ExtraBold", 16))
                    .foregroundStyle(Color(red: 168/255, green: 174/255, blue: 186/255))
                StreakMonthGrid(days: snapshot.days, practiceDay: snapshot.practiceDay, onTapMissedDay: onTapMissedDay)
            }
            .padding(.bottom, 8)
        }
    }


    private func monthLabel(_ month: String) -> String {
        guard month.count >= 7 else { return month }
        let mRaw = String(month.suffix(2))
        let m = mRaw.trimmingCharacters(in: CharacterSet(charactersIn: "0"))
        return (m.isEmpty ? mRaw : m) + "月"
    }

    private func inventory(icon: String, count: Int) -> some View {
        HStack(spacing: 4) {
            Image(icon).resizable().scaledToFit().frame(width: 28, height: 28)
            Text("\(count)")
                .font(qlutchFont("NotoSansSC-ExtraBold", 18))
                .foregroundStyle(QlutchDarkTheme.ink(Color(red: 22/255, green: 28/255, blue: 42/255)))
            Spacer(minLength: 0)
        }
        .padding(.leading, 10)
        .frame(width: 86, height: 42)
        .background(QlutchDarkTheme.surface(Color.white))
        .clipShape(RoundedRectangle(cornerRadius: 21))
        .overlay(
            RoundedRectangle(cornerRadius: 21)
                .stroke(QlutchDarkTheme.border(Color(red: 232/255, green: 233/255, blue: 236/255)), lineWidth: 1.2)
        )
        .shadow(
            color: Color(red: 40/255, green: 48/255, blue: 70/255).opacity(0.07),
            radius: 3,
            x: 0,
            y: 1.5
        )
    }
}

private struct StreakTierPaint {
    let start: Color
    let end: Color
    let pill: Color
}

private func streakTierPaint(_ name: String) -> StreakTierPaint {
    switch name {
    case "basic": return StreakTierPaint(start: Color(red: 255/255, green: 196/255, blue: 140/255), end: Color(red: 232/255, green: 140/255, blue: 78/255), pill: Color(red: 214/255, green: 122/255, blue: 62/255).opacity(0.59))
    case "gold": return StreakTierPaint(start: Color(red: 245/255, green: 176/255, blue: 42/255), end: Color(red: 196/255, green: 104/255, blue: 12/255), pill: Color(red: 176/255, green: 92/255, blue: 16/255).opacity(0.59))
    case "sapphire": return StreakTierPaint(start: Color(red: 78/255, green: 156/255, blue: 246/255), end: Color(red: 28/255, green: 92/255, blue: 206/255), pill: Color(red: 28/255, green: 92/255, blue: 206/255).opacity(0.59))
    case "ruby": return StreakTierPaint(start: Color(red: 244/255, green: 92/255, blue: 78/255), end: Color(red: 196/255, green: 32/255, blue: 36/255), pill: Color(red: 196/255, green: 32/255, blue: 36/255).opacity(0.59))
    case "emerald": return StreakTierPaint(start: Color(red: 62/255, green: 196/255, blue: 112/255), end: Color(red: 16/255, green: 132/255, blue: 72/255), pill: Color(red: 16/255, green: 132/255, blue: 72/255).opacity(0.59))
    case "amethyst": return StreakTierPaint(start: Color(red: 168/255, green: 108/255, blue: 226/255), end: Color(red: 112/255, green: 52/255, blue: 176/255), pill: Color(red: 112/255, green: 52/255, blue: 176/255).opacity(0.59))
    case "pearl": return StreakTierPaint(start: Color(red: 236/255, green: 206/255, blue: 214/255), end: Color(red: 196/255, green: 154/255, blue: 176/255), pill: Color(red: 196/255, green: 154/255, blue: 176/255).opacity(0.59))
    case "diamond": return StreakTierPaint(start: Color(red: 232/255, green: 206/255, blue: 164/255), end: Color(red: 186/255, green: 150/255, blue: 104/255), pill: Color(red: 186/255, green: 150/255, blue: 104/255).opacity(0.59))
    case "onyx": return StreakTierPaint(start: Color(red: 78/255, green: 72/255, blue: 78/255), end: Color(red: 32/255, green: 28/255, blue: 34/255), pill: Color(red: 28/255, green: 24/255, blue: 30/255).opacity(0.59))
    default: return StreakTierPaint(start: Color(red: 245/255, green: 176/255, blue: 42/255), end: Color(red: 196/255, green: 104/255, blue: 12/255), pill: Color(red: 176/255, green: 92/255, blue: 16/255).opacity(0.59))
    }
}

struct StreakUpgradeReminderCard: View {
    let card: StreakUpgradeCard
    var body: some View {
        let current = streakTierPaint(card.currentTier)
        let next = streakTierPaint(card.nextTier.isEmpty ? card.currentTier : card.nextTier)
        HStack(spacing: 0) {
            ZStack(alignment: .top) {
                LinearGradient(colors: [current.start, current.end], startPoint: .topLeading, endPoint: .bottomTrailing)
                Image(StreakTierName.imageName(card.currentTier))
                    .resizable().scaledToFit()
                    .frame(width: 42, height: 52)
                    .padding(.top, 11)
                VStack {
                    Spacer()
                    Text(StreakTierName.zh(card.currentTier))
                        .font(qlutchFont("NotoSansSC-ExtraBold", 13))
                        .foregroundStyle(Color.white)
                        .padding(.horizontal, 8)
                        .padding(.vertical, 3)
                        .background(current.pill)
                        .clipShape(RoundedRectangle(cornerRadius: 12))
                        .padding(.bottom, 6)
                }
            }
            .frame(width: 96, height: 96)
            if card.isMax {
                Text("已到最高等级")
                    .font(qlutchFont("NotoSansSC-ExtraBold", 18))
                    .foregroundStyle(QlutchDarkTheme.ink(Color(red: 18/255, green: 24/255, blue: 40/255)))
                    .frame(maxWidth: .infinity)
            } else if !card.nextTier.isEmpty {
                Text("→")
                    .font(.system(size: 16, weight: .bold))
                    .foregroundStyle(QlutchDarkTheme.muted(Color(red: 92/255, green: 100/255, blue: 116/255)))
                    .frame(width: 30, height: 54)
                    .background(QlutchDarkTheme.surface(Color.white))
                    .overlay(RoundedRectangle(cornerRadius: 15).stroke(QlutchDarkTheme.border(Color(red: 232/255, green: 233/255, blue: 236/255)), lineWidth: 1))
                    .clipShape(RoundedRectangle(cornerRadius: 15))
                    .offset(x: -15)
                ZStack {
                    Circle()
                        .stroke(QlutchDarkTheme.border(Color(red: 232/255, green: 233/255, blue: 236/255)), lineWidth: 6)
                        .frame(width: 68, height: 68)
                    Circle()
                        .trim(from: 0, to: CGFloat(min(max(card.progress, 0), 1)))
                        .stroke(next.start, style: StrokeStyle(lineWidth: 6, lineCap: .round))
                        .rotationEffect(.degrees(-90))
                        .frame(width: 68, height: 68)
                    Image(StreakTierName.imageName(card.nextTier))
                        .resizable().scaledToFit()
                        .frame(width: 30, height: 42)
                }
                .padding(.leading, 8)
                VStack(alignment: .leading, spacing: 4) {
                    Text("还差 \(card.questionsToNext) 题")
                        .font(qlutchFont("NotoSansSC-ExtraBold", 18))
                        .foregroundStyle(QlutchDarkTheme.ink(Color(red: 18/255, green: 24/255, blue: 40/255)))
                    Text("升到" + StreakTierName.zh(card.nextTier))
                        .font(qlutchFont("NotoSansSC-Regular", 14))
                        .foregroundStyle(QlutchDarkTheme.muted(Color(red: 92/255, green: 100/255, blue: 116/255)))
                }
                .padding(.leading, 12)
                Spacer(minLength: 8)
            }
        }
        .frame(maxWidth: .infinity)
        .frame(height: 96)
        .background(QlutchDarkTheme.surface(Color.white))
        .clipShape(RoundedRectangle(cornerRadius: 28))
        .overlay(RoundedRectangle(cornerRadius: 28).stroke(QlutchDarkTheme.border(Color(red: 236/255, green: 237/255, blue: 240/255)), lineWidth: 1.2))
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
        let isPad = key.map { !monthKeys.contains($0) } ?? false // pad days from API keep real kind via byDay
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
