import SwiftUI
import UIKit

private enum DexPhase { case dex, hatch, reveal, collect, detail }

struct MonsterDexFlow: View {
    let accessToken: String
    var onClose: () -> Void
    var onGoStudy: () -> Void

    @State private var phase: DexPhase = .dex
    @State private var tab = "mine"
    @State private var eggReady = false
    @State private var feedInventory = 0
    @State private var equipSlots = 2
    @State private var items: [MonsterItem] = MonsterCatalog.all()
    @State private var equipped: [MonsterItem] = []
    @State private var hatched: MonsterItem? = nil
    @State private var detailId = 1

    var body: some View {
        Group {
            switch phase {
            case .dex:
                MonsterDexPage(
                    tab: tab, eggReady: eggReady, equipped: equipped, equipSlots: equipSlots, items: items,
                    onTab: { EggSound.play("ui-switch"); tab = $0 },
                    onBack: { EggSound.play("ui-tap"); onClose() },
                    onOpenHatch: { EggSound.play("egg-enter"); phase = .hatch },
                    onStudy: { EggSound.play("ui-tap"); onGoStudy() },
                    onOpenDetail: { id in EggSound.play("ui-tap"); detailId = id; phase = .detail }
                )
            case .hatch:
                EggHatchPage(onClose: { EggSound.play("ui-tap"); phase = .dex }, onCompleted: { Task { await hatch() } })
            case .reveal:
                if let m = hatched {
                    HatchRevealPage(monster: m, onClose: { EggSound.play("ui-tap"); phase = .collect }, onAppear: { EggSound.play("egg-reveal") })
                }
            case .collect:
                MonsterCollectPage(
                    items: items.map { m in
                        if let h = hatched, m.id == h.id { var x = m; x.owned = true; return x }
                        return m
                    },
                    highlightId: hatched?.id ?? 0,
                    onContinue: {
                        EggSound.play("ui-tap")
                        detailId = hatched?.id ?? detailId
                        phase = .detail
                    },
                    onClose: { EggSound.play("ui-tap"); phase = .dex; tab = "mine"; Task { await reload() } },
                    onCell: { id in EggSound.play("ui-tap"); detailId = id; phase = .detail },
                    onLanded: { EggSound.play("egg-collect") }
                )
            case .detail:
                detailBody
            }
        }
        .task { await reload() }
    }

    @ViewBuilder
    private var detailBody: some View {
        let owned = items.filter({ $0.owned }).isEmpty ? [hatched].compactMap({ $0 }) : items.filter({ $0.owned })
        let idx = owned.firstIndex(where: { $0.id == detailId }) ?? 0
        MonsterDetailPage(
            monsters: owned,
            index: idx,
            feedInventory: feedInventory,
            equippedIds: Set(equipped.map({ $0.id })),
            onClose: { EggSound.play("ui-tap"); phase = .dex; tab = "mine"; Task { await reload() } },
            onSwitch: { next in
                EggSound.play("ui-switch")
                guard !owned.isEmpty else { return }
                let n = ((idx + next) % owned.count + owned.count) % owned.count
                detailId = owned[n].id
            }
        )
    }

    private func reload() async {
        let bearer = await AuthSession.shared.validBearer(accessToken)
        var request = URLRequest(url: ApiConfig.baseURL.appendingPathComponent("v1/economy/monsters"))
        request.httpMethod = "GET"
        request.setValue("Bearer " + bearer, forHTTPHeaderField: "Authorization")
        do {
            let (data, response) = try await URLSession.shared.data(for: request)
            guard let http = response as? HTTPURLResponse, http.statusCode == 200,
                  let json = try JSONSerialization.jsonObject(with: data) as? [String: Any] else {
                await MainActor.run { items = MonsterCatalog.all() }
                return
            }
            await MainActor.run { applyMonstersJSON(json) }
        } catch {
            await MainActor.run { items = MonsterCatalog.all() }
        }
    }

    private func hatch() async {
        let bearer = await AuthSession.shared.validBearer(accessToken)
        var request = URLRequest(url: ApiConfig.baseURL.appendingPathComponent("v1/economy/egg/hatch"))
        request.httpMethod = "POST"
        request.setValue("Bearer " + bearer, forHTTPHeaderField: "Authorization")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.httpBody = Data("{}".utf8)
        do {
            let (data, response) = try await URLSession.shared.data(for: request)
            guard let http = response as? HTTPURLResponse, http.statusCode == 200,
                  let json = try JSONSerialization.jsonObject(with: data) as? [String: Any],
                  let m = json["monster"] as? [String: Any] else {
                await MainActor.run {
                    let pick = items.first(where: { !$0.owned }) ?? items[0]
                    var x = pick; x.owned = true; x.level = 1
                    hatched = x; phase = .reveal
                }
                return
            }
            await MainActor.run {
                hatched = parseMonster(m, ownedDefault: true)
                phase = .reveal
            }
            await reload()
        } catch {
            await MainActor.run {
                let pick = items.first(where: { !$0.owned }) ?? items[0]
                var x = pick; x.owned = true; x.level = 1
                hatched = x; phase = .reveal
            }
        }
    }

    private func applyMonstersJSON(_ json: [String: Any]) {
        eggReady = json["egg_ready"] as? Bool ?? false
        feedInventory = (json["feed_inventory"] as? NSNumber)?.intValue ?? 0
        equipSlots = max(2, (json["equip_slots"] as? NSNumber)?.intValue ?? 2)
        let catalog = Dictionary(uniqueKeysWithValues: MonsterCatalog.all().map { ($0.id, $0) })
        if let arr = json["items"] as? [[String: Any]] {
            items = arr.map { parseMonster($0, ownedDefault: false, catalog: catalog) }
        }
        if let arr = json["equipped"] as? [[String: Any]] {
            equipped = arr.map { parseMonster($0, ownedDefault: true, catalog: catalog) }
        }
    }

    private func parseMonster(_ o: [String: Any], ownedDefault: Bool, catalog: [Int: MonsterItem] = [:]) -> MonsterItem {
        let id = (o["id"] as? NSNumber)?.intValue ?? (o["id"] as? Int ?? 0)
        let base = catalog[id] ?? MonsterCatalog.all().first(where: { $0.id == id })
        return MonsterItem(
            id: id,
            nameZh: o["name_zh"] as? String ?? base?.nameZh ?? "",
            assetKey: o["asset_key"] as? String ?? base?.assetKey ?? "",
            bonusKind: o["bonus_kind"] as? String ?? base?.bonusKind ?? "xp_bonus",
            bonusText: o["bonus_text"] as? String ?? base?.bonusText ?? "",
            rarity: o["rarity"] as? String ?? "common",
            owned: o["owned"] as? Bool ?? ownedDefault,
            level: max(1, (o["level"] as? NSNumber)?.intValue ?? 1)
        )
    }
}


struct MonsterDexPage: View {
    let tab: String
    let eggReady: Bool
    let equipped: [MonsterItem]
    let equipSlots: Int
    let items: [MonsterItem]
    var onTab: (String) -> Void
    var onBack: () -> Void
    var onOpenHatch: () -> Void
    var onStudy: () -> Void
    var onOpenDetail: (Int) -> Void

    var body: some View {
        VStack(spacing: 0) {
            HStack {
                Button(action: onBack) {
                    HeaderBackChevron(box: 18)
                        .frame(width: 36, height: 36)
                        .background(QlutchDarkTheme.surface(Color.white))
                        .clipShape(Circle())
                }
                .buttonStyle(.plain)
                Spacer()
                Text("怪物图鉴").font(.system(size: 17, weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                Spacer()
                Color.clear.frame(width: 36, height: 36)
            }.padding(.horizontal, 8).frame(height: 48)
            PublicCapsuleTabs(tabs: [PublicCapsuleTabItem(id: "mine", label: "我的怪物"), PublicCapsuleTabItem(id: "all", label: "全部图鉴")], selectedId: tab, onSelect: onTab)
            if tab == "mine" {
                ScrollView {
                    VStack(alignment: .leading, spacing: 12) {
                        if eggReady {
                            Button(action: onOpenHatch) {
                                HStack {
                                    EggImage(name: "egg-intact").frame(width: 64, height: 64)
                                    VStack(alignment: .leading) {
                                        Text("可以开蛋了！").font(.system(size: 16, weight: .semibold))
                                        Text("点击打开恐龙蛋").foregroundStyle(QlutchDarkTheme.muted(Color.secondary))
                                    }
                                    Spacer()
                                    Text("›").font(.system(size: 22, weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                                }.padding(14).background(QlutchDarkTheme.surface(Color.white)).clipShape(RoundedRectangle(cornerRadius: 18))
                            }.buttonStyle(.plain)
                        } else {
                            VStack(spacing: 12) {
                                Text("学习来获得怪物蛋").font(.system(size: 15, weight: .medium))
                                EggImage(name: "egg-intact").frame(width: 88, height: 88)
                                Button("学习", action: onStudy).font(.system(size: 14, weight: .semibold)).foregroundStyle(QlutchDarkTheme.active ? QlutchDarkTheme.ink : .white).padding(.horizontal, 28).padding(.vertical, 10).background(QlutchDarkTheme.active ? QlutchDarkTheme.page : Color(red: 0.11, green: 0.12, blue: 0.2)).clipShape(RoundedRectangle(cornerRadius: 12)).overlay(RoundedRectangle(cornerRadius: 12).stroke(QlutchDarkTheme.active ? QlutchDarkTheme.primaryStroke : Color.clear, lineWidth: QlutchDarkTheme.active ? 2 : 0))
                            }.frame(maxWidth: .infinity).padding(16).background(QlutchDarkTheme.surface(Color.white)).clipShape(RoundedRectangle(cornerRadius: 18))
                        }
                        Text("活跃怪物 (" + String(min(equipped.count, equipSlots)) + ")").font(.system(size: 15, weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                        HStack(spacing: 10) {
                            ForEach(0..<equipSlots, id: \.self) { slot in
                                let m = slot < equipped.count ? equipped[slot] : nil
                                Button(action: { if let m { onOpenDetail(m.id) } }) {
                                    VStack {
                                        if let m {
                                            PetImage(assetKey: m.assetKey, owned: true).frame(width: 72, height: 72)
                                            Text(m.nameZh).font(.system(size: 13, weight: .semibold)).lineLimit(1)
                                            Text(m.bonusText).font(.system(size: 11)).foregroundStyle(QlutchDarkTheme.muted(Color.secondary)).lineLimit(1)
                                        } else {
                                            Text("空槽").foregroundStyle(QlutchDarkTheme.muted(Color.secondary))
                                        }
                                    }.frame(width: 160, height: 150).background(QlutchDarkTheme.surface(Color.white)).overlay(RoundedRectangle(cornerRadius: 16).stroke(m != nil ? Color(red: 0, green: 0.75, blue: 0.65) : .clear, lineWidth: 2)).clipShape(RoundedRectangle(cornerRadius: 16))
                                }.buttonStyle(.plain)
                            }
                        }
                        Text("购买更多槽位 · 500 金币").frame(maxWidth: .infinity).padding(.vertical, 14).background(QlutchDarkTheme.surface(Color(white: 0.91))).clipShape(RoundedRectangle(cornerRadius: 14)).overlay(RoundedRectangle(cornerRadius: 14).stroke(QlutchDarkTheme.active ? QlutchDarkTheme.border : Color.clear, lineWidth: 1)).foregroundStyle(QlutchDarkTheme.muted(Color.secondary))
                    }.padding(16)
                }
            } else {
                let ownedCount = items.filter { $0.owned }.count
                VStack(alignment: .leading) {
                    Text(String(ownedCount) + " / 30").font(.system(size: 28, weight: .bold)).padding(.horizontal, 16)
                    Text("已收集").foregroundStyle(QlutchDarkTheme.muted(Color.secondary)).padding(.horizontal, 16)
                    MonsterGridView(items: items, highlightId: 0, onClick: { if $0.owned { onOpenDetail($0.id) } })
                }
            }
        }.background(QlutchDarkTheme.page(Color(red: 0.97, green: 0.97, blue: 0.97)).ignoresSafeArea()).ignoresSafeArea(edges: .bottom)
    }
}

struct EggImage: View {
    let name: String
    var body: some View {
        if let ui = UIImage(named: "PracticeRun/egg/" + name) ?? UIImage(contentsOfFile: Bundle.main.path(forResource: name, ofType: "png", inDirectory: "PracticeRun/egg") ?? "") {
            Image(uiImage: ui).resizable().scaledToFit()
        } else {
            Color.gray.opacity(0.2)
        }
    }
}

struct PetImage: View {
    let assetKey: String
    let owned: Bool
    var body: some View {
        let dir = owned ? "PublicAssets/pets/color" : "PublicAssets/pets/silhouette"
        let file = owned ? assetKey : (assetKey + "-sil")
        if let path = Bundle.main.path(forResource: file, ofType: "png", inDirectory: dir), let ui = UIImage(contentsOfFile: path) {
            Image(uiImage: ui).resizable().scaledToFit()
        } else if let ui = UIImage(named: file) {
            Image(uiImage: ui).resizable().scaledToFit()
        } else {
            Color(red: 0.79, green: 0.84, blue: 0.88)
        }
    }
}


struct EggHatchPage: View {
    var onClose: () -> Void
    var onCompleted: () -> Void
    @State private var progress: CGFloat = 0
    @State private var hint = "点击恐龙蛋来打开它"
    @State private var lastTap = Date.distantPast
    @State private var finishing = false
    @State private var retreatTask: Task<Void, Never>? = nil

    var body: some View {
        let tier = EggHatchRules.tier(progress)
        VStack {
            HStack { Spacer(); Button(action: onClose) { Text("×").font(.system(size: 18, weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.primary)).frame(width: 36, height: 36).background(QlutchDarkTheme.surface(Color(white: 0.91))).clipShape(Circle()).overlay(Circle().stroke(QlutchDarkTheme.active ? QlutchDarkTheme.border : Color.clear, lineWidth: 1)) } }.padding()
            Spacer()
            Text("打开你的恐龙蛋").font(.system(size: 22, weight: .bold))
            Text(hint).foregroundStyle(QlutchDarkTheme.muted(Color.secondary)).padding(.top, 6)
            ZStack {
                Circle().stroke(Color(white: 0.9), lineWidth: 10)
                Circle().trim(from: 0, to: progress).stroke(Color(red: 0, green: 0.75, blue: 0.65), style: StrokeStyle(lineWidth: 10, lineCap: .round)).rotationEffect(.degrees(-90))
                if !finishing {
                    EggImage(name: EggHatchRules.eggAsset(tier == .broken ? .heaviest : tier)).frame(width: 160, height: 160)
                }
            }.frame(width: 240, height: 240).padding(.top, 28).onTapGesture { tap() }
            if progress <= 0 && !finishing { Text("↑").font(.system(size: 28, weight: .bold)).foregroundStyle(Color(red: 0, green: 0.75, blue: 0.65)) }
            Spacer()
        }.background(QlutchDarkTheme.page(Color(red: 0.97, green: 0.97, blue: 0.97)).ignoresSafeArea())
    }

    private func tap() {
        if finishing { return }
        retreatTask?.cancel(); EggSound.stopRetreat()
        let from = EggHatchRules.tier(progress)
        let next = EggHatchRules.afterTap(progress)
        let to = EggHatchRules.tier(next)
        progress = next
        lastTap = Date()
        hint = "继续点！"
        if to == .broken {
            EggSound.play("egg-break-100")
        } else if from != to, let s = EggHatchRules.advanceSound(from: from, to: to) {
            EggSound.play(s)
        }
        // 到 100% 进入完成流程时不再安排回退
        if next < 1 { scheduleRetreat() }
        if next >= 1 {
            finishing = true
            Task {
                try? await Task.sleep(nanoseconds: 900_000_000)
                onCompleted()
            }
        }
    }

    /// 上一次点击后满 1 秒仍没有下一次点击，开始匀速回退（每秒减 1/3），
    /// 连续退到 0；中途再点（任务被取消）或进入完成流程才停。
    private func scheduleRetreat() {
        retreatTask?.cancel()
        let stamped = lastTap
        retreatTask = Task { @MainActor in
            try? await Task.sleep(nanoseconds: EggHatchRules.idleBeforeRetreatMs)
            guard !Task.isCancelled, !finishing, lastTap == stamped, progress > 0 else { return }
            EggSound.play("egg-ring-retreat")
            let start = progress
            let began = Date()
            while !Task.isCancelled, !finishing, lastTap == stamped {
                try? await Task.sleep(nanoseconds: 16_000_000)
                if Task.isCancelled || finishing || lastTap != stamped { break }
                let elapsed = CGFloat(Date().timeIntervalSince(began))
                let prev = progress
                let value = EggHatchRules.clamp(start - elapsed * EggHatchRules.retreatPerSecond)
                progress = value
                let a = EggHatchRules.tier(prev)
                let b = EggHatchRules.tier(value)
                if a != b, let snd = EggHatchRules.stepbackSound(from: a, to: b) { EggSound.play(snd) }
                if value <= 0 { break }
            }
            EggSound.stopRetreat()
            if Task.isCancelled || lastTap != stamped || finishing { return }
            if progress <= 0 { hint = "点击恐龙蛋来打开它" }
        }
    }
}

struct HatchRevealPage: View {
    let monster: MonsterItem
    var onClose: () -> Void
    var onAppear: () -> Void
    var body: some View {
        VStack(spacing: 12) {
            HStack { Spacer(); Button(action: onClose) { Text("×").font(.system(size: 18, weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.primary)).frame(width: 36, height: 36).background(QlutchDarkTheme.surface(Color(white: 0.91))).clipShape(Circle()).overlay(Circle().stroke(QlutchDarkTheme.active ? QlutchDarkTheme.border : Color.clear, lineWidth: 1)) } }.padding()
            Spacer()
            Text("你发现了").foregroundStyle(QlutchDarkTheme.muted(Color.secondary))
            Text(monster.nameZh).font(.system(size: 32, weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
            Text("普通").foregroundStyle(QlutchDarkTheme.ink(Color.primary)).padding(.horizontal, 10).padding(.vertical, 4).background(QlutchDarkTheme.surface(Color(white: 0.91))).clipShape(RoundedRectangle(cornerRadius: 8)).overlay(RoundedRectangle(cornerRadius: 8).stroke(QlutchDarkTheme.active ? QlutchDarkTheme.border : Color.clear, lineWidth: 1))
            PetImage(assetKey: monster.assetKey, owned: true).frame(width: 200, height: 200)
            HStack { Text("🔥"); Text(monster.bonusText).font(.system(size: 15, weight: .semibold)).foregroundStyle(Color(red: 15/255, green: 23/255, blue: 42/255)) }
                .padding().background(Color(red: 1, green: 0.96, blue: 0.9)).clipShape(RoundedRectangle(cornerRadius: 14))
            Group {
                if QlutchDarkTheme.active {
                    ActionButton(type: .Primary, label: "继续", action: onClose)
                } else {
                    Button("继续", action: onClose).buttonStyle(.borderedProminent)
                }
            }
            Spacer()
        }.background(QlutchDarkTheme.page(Color(red: 0.97, green: 0.97, blue: 0.97)).ignoresSafeArea()).onAppear(perform: onAppear)
    }
}

struct MonsterCollectPage: View {
    let items: [MonsterItem]
    let highlightId: Int
    var onContinue: () -> Void
    var onClose: () -> Void
    var onCell: (Int) -> Void
    var onLanded: () -> Void
    var body: some View {
        VStack {
            HStack { Spacer(); Button(action: onClose) { Text("×").font(.system(size: 18, weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.primary)).frame(width: 36, height: 36).background(QlutchDarkTheme.surface(Color(white: 0.91))).clipShape(Circle()).overlay(Circle().stroke(QlutchDarkTheme.active ? QlutchDarkTheme.border : Color.clear, lineWidth: 1)) } }.padding()
            Text("已加入图鉴").font(.system(size: 18, weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(Color.primary)).frame(maxWidth: .infinity, alignment: .leading).padding(.horizontal)
            MonsterGridView(items: items, highlightId: highlightId, onClick: { onCell($0.id) })
            Group {
                if QlutchDarkTheme.active {
                    ActionButton(type: .Primary, label: "继续", action: onContinue)
                } else {
                    Button("继续", action: onContinue).buttonStyle(.borderedProminent)
                }
            }.padding()
        }.background(QlutchDarkTheme.page(Color(red: 0.97, green: 0.97, blue: 0.97)).ignoresSafeArea()).onAppear {
            Task { try? await Task.sleep(nanoseconds: 400_000_000); onLanded() }
        }
    }
}

struct MonsterDetailPage: View {
    let monsters: [MonsterItem]
    let index: Int
    let feedInventory: Int
    let equippedIds: Set<Int>
    var onClose: () -> Void
    var onSwitch: (Int) -> Void
    var body: some View {
        let monster = monsters[min(max(0, index), max(0, monsters.count - 1))]
        VStack {
            HStack {
                HStack {
                    EggImage(name: "egg-intact").frame(width: 20, height: 20)
                    Text(String(feedInventory)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                }.padding(8).background(QlutchDarkTheme.surface(Color(white: 0.91))).clipShape(RoundedRectangle(cornerRadius: 12)).overlay(RoundedRectangle(cornerRadius: 12).stroke(QlutchDarkTheme.active ? QlutchDarkTheme.border : Color.clear, lineWidth: 1))
                Spacer()
                Button(action: onClose) { Text("×").font(.system(size: 18, weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.primary)).frame(width: 36, height: 36).background(QlutchDarkTheme.surface(Color(white: 0.91))).clipShape(Circle()).overlay(Circle().stroke(QlutchDarkTheme.active ? QlutchDarkTheme.border : Color.clear, lineWidth: 1)) }
            }.padding()
            Text("怪物 #" + String(format: "%02d", monster.id)).foregroundStyle(QlutchDarkTheme.muted(Color.secondary))
            Text(monster.nameZh).font(.system(size: 28, weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
            Text("普通").foregroundStyle(QlutchDarkTheme.ink(Color.primary)).padding(.horizontal, 10).padding(.vertical, 4).background(QlutchDarkTheme.surface(Color(white: 0.91))).clipShape(RoundedRectangle(cornerRadius: 8)).overlay(RoundedRectangle(cornerRadius: 8).stroke(QlutchDarkTheme.active ? QlutchDarkTheme.border : Color.clear, lineWidth: 1))
            HStack {
                Button(action: { onSwitch(-1) }) { Text("‹").font(.system(size: 22, weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.primary)).frame(width: 36, height: 36).background(QlutchDarkTheme.surface(Color(white: 0.91))).clipShape(Circle()).overlay(Circle().stroke(QlutchDarkTheme.active ? QlutchDarkTheme.border : Color.clear, lineWidth: 1)) }
                ZStack(alignment: .bottomTrailing) {
                    PetImage(assetKey: monster.assetKey, owned: true).frame(width: 200, height: 200)
                    Text(String(monster.level)).font(.system(size: 12, weight: .bold)).foregroundStyle(.white).frame(width: 28, height: 28).background(Color.black).clipShape(Circle())
                }
                Button(action: { onSwitch(1) }) { Text("›").font(.system(size: 22, weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.primary)).frame(width: 36, height: 36).background(QlutchDarkTheme.surface(Color(white: 0.91))).clipShape(Circle()).overlay(Circle().stroke(QlutchDarkTheme.active ? QlutchDarkTheme.border : Color.clear, lineWidth: 1)) }
            }
            HStack {
                Text("🔥"); Text(monster.bonusText).font(.system(size: 14, weight: .semibold)); Spacer()
                if equippedIds.contains(monster.id) { Text("已装备").foregroundStyle(Color(red: 0, green: 0.75, blue: 0.65)) }
            }.padding().background(QlutchDarkTheme.surface(Color.white)).clipShape(RoundedRectangle(cornerRadius: 16)).padding(.horizontal)
            Text("喂养以升到 " + String(monster.level + 1) + " 级").frame(maxWidth: .infinity, alignment: .leading).padding().background(QlutchDarkTheme.surface(Color.white)).clipShape(RoundedRectangle(cornerRadius: 16)).padding(.horizontal).foregroundStyle(QlutchDarkTheme.muted(Color.secondary))
            Spacer()
        }.background(QlutchDarkTheme.page(Color(red: 0.97, green: 0.97, blue: 0.97)).ignoresSafeArea())
    }
}

struct MonsterGridView: View {
    let items: [MonsterItem]
    let highlightId: Int
    var onClick: (MonsterItem) -> Void
    private let cols = [GridItem(.flexible()), GridItem(.flexible()), GridItem(.flexible()), GridItem(.flexible())]
    var body: some View {
        ScrollView {
            LazyVGrid(columns: cols, spacing: 8) {
                ForEach(items) { m in
                    Button(action: { onClick(m) }) {
                        VStack {
                            PetImage(assetKey: m.assetKey, owned: m.owned).frame(width: 56, height: 56)
                            Text(m.owned ? m.nameZh : ("#" + String(format: "%02d", m.id))).font(.system(size: 10)).foregroundStyle(QlutchDarkTheme.ink(Color.primary)).lineLimit(1)
                        }.padding(6).background(QlutchDarkTheme.surface(Color.white)).overlay(RoundedRectangle(cornerRadius: 12).stroke(m.id == highlightId ? Color(red: 0, green: 0.75, blue: 0.65) : .clear, lineWidth: 2)).clipShape(RoundedRectangle(cornerRadius: 12))
                    }.buttonStyle(.plain)
                }
            }.padding(12)
        }
    }
}
