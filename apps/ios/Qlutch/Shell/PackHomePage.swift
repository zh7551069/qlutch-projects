import SwiftUI

private enum ShellPackTab { case mine, publicTab }
private enum PackOverlay { case none, search, menu, edit, share, move, copyPack, archive, plus, level, subject, school }

private struct DemoDeck: Identifiable {
    var id: String { packId ?? title }
    let title: String
    let sheets: String
    let bar: Color
    let packId: String?
    let badges: [String]
}

private func deckOf(_ pack: CatalogPack) -> DemoDeck {
    DemoDeck(title: pack.title, sheets: ShellRules.sheetCount(pack.card_count), bar: ShellRules.barColor(pack.color), packId: pack.pack_id, badges: pack.badges ?? [])
}
private let packPlusRows = [
    (ShellCopy.cardCreate, ShellCopy.cardCreateSub),
    (ShellCopy.noteCreate, ShellCopy.noteCreateSub),
    (ShellCopy.packCreate, ShellCopy.packCreateSub),
]

/// Knowledge pack home frames 01–12 and 14. Does not POST packs or read home knowledge_packs.
struct PackHomePage: View {
    @Environment(\.tabContentWidth) private var tabContentWidth
    var accessToken: String = ""
    var onLive: () -> Void
    var onOpenPack: (String) -> Void
    @State private var tab = ShellPackTab.mine
    @State private var overlay = PackOverlay.none
    @State private var query = ""
    @State private var keyboard = true
    @State private var level = ""
    @State private var subject = ""
    @State private var official = false
    @State private var editName = "金字塔原理"
    @State private var editColor = 0
    @State private var copyName = "「金字塔原理」副本"
    @State private var schoolQuery = ""
    @State private var notice = ""

    private func raise(_ text: String) {
        notice = text
        TopToastCenter.shared.showCapsule(text)
    }

    @State private var loadedMine: [DemoDeck] = []
    @State private var publicRows: [DemoDeck] = []
    @State private var officialRows: [DemoDeck] = []
    @State private var filters: CatalogFilters?
    @State private var levelId = ""
    @State private var subjectId = ""
    @State private var schoolId = ""
    @State private var selectedId = ""
    @State private var allowEdit = false
    @State private var writeKey = ""

    var body: some View {
        ZStack(alignment: .bottomTrailing) {
            ShellTone.page.ignoresSafeArea()
            ScrollView {
                VStack(alignment: .leading, spacing: 0) {
                    header
                    tabs
                    if tab == .mine {
                        let shown = loadedMine.filter { query.isEmpty || overlay != .search || $0.title.localizedCaseInsensitiveContains(query) }
                        ForEach(shown) { deck in minePackRow(deck) }
                    } else {
                        publicBody
                    }
                }
                .padding(.bottom, tab == .mine ? 180 : 120)
            }
            if tab == .mine && overlay != .search {
                PageFab { open(.plus) }.padding(.trailing, 16).padding(.bottom, 120)
            }
            overlays
            if !notice.isEmpty { PendingToast(message: notice).padding(.bottom, 130) }
        }
        .task(id: "\(accessToken)|\(levelId)|\(subjectId)|\(schoolId)") { await reload() }
    }

    private func pending() { raise(ShellCopy.notStarted)}
    private func open(_ next: PackOverlay) { raise(""); overlay = next }

    private func reload() async {
        guard !accessToken.isEmpty else { return }
        let mine = await ShellRemote.mine(bearer: accessToken)
        let publicList = await ShellRemote.publicCatalog(bearer: accessToken, levelId: levelId, subjectId: subjectId, schoolId: schoolId)
        let official = await ShellRemote.official(bearer: accessToken)
        let filterLoad = await ShellRemote.filters(bearer: accessToken)
        if mine.ok { loadedMine = (mine.value ?? []).map(deckOf) } else { raise(mine.message)}
        if publicList.ok { publicRows = (publicList.value ?? []).map(deckOf) } else { raise(publicList.message)}
        if official.ok { officialRows = (official.value ?? []).map(deckOf) } else { raise(official.message)}
        if filterLoad.ok { filters = filterLoad.value }
    }

    private func submit<T: Encodable & Sendable>(_ path: String, _ body: T, method: String = "POST") async {
        if writeKey.isEmpty { writeKey = ShellRemote.freshKey() }
        let result = method == "PATCH"
            ? await ShellRemote.patch(path, key: writeKey, bearer: accessToken, body: body)
            : await ShellRemote.post(path, key: writeKey, bearer: accessToken, body: body)
        if result.ok {
            writeKey = ""
            raise("")
            open(.none)
            await reload()
        } else {
            raise(result.message.isEmpty ? "服务暂时不可用" : result.message)
        }
    }

    @ViewBuilder private var header: some View {
        if overlay == .search && tab == .mine {
            HStack {
                ShellSearchField(placeholder: "搜索我的知识包…", text: $query)
                Button("取消") { query = ""; open(.none) }.foregroundStyle(ShellTone.brand)
            }.padding(.horizontal, 16).padding(.vertical, 8)
        } else {
            HStack {
                Text(subject == "生物" && tab == .publicTab ? "生物" : ShellCopy.packTitle)
                    .font(qlutchFont("NotoSansSC-ExtraBold", 26)).foregroundStyle(ShellTone.ink)
                Spacer()
                CooldownChip()
                LiveChip(label: "Live", art: HomeArt.fabGamepad, action: onLive)
                IconButton(mark: "⌕") {
                    if tab == .mine { keyboard = true; open(.search) } else { raise(ShellCopy.pending)}
                }
            }.padding(.horizontal, 16).frame(height: 56)
        }
    }

    private var tabs: some View {
        HStack(spacing: 20) {
            tabLabel(ShellCopy.mineTab, tab == .mine) { tab = .mine }
            tabLabel(ShellCopy.publicTab, tab == .publicTab) {
                tab = .publicTab
                open(.none)
            }
        }.padding(.horizontal, 16)
    }

    private func tabLabel(_ label: String, _ on: Bool, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(spacing: 6) {
                Text(label).font(qlutchFont("NotoSansSC-ExtraBold", 16)).foregroundStyle(on ? ShellTone.ink : ShellTone.muted)
                Capsule().fill(ShellTone.brand).frame(width: on ? 28 : 0, height: 3)
            }
        }.buttonStyle(.plain)
    }

    private func minePackRow(_ deck: DemoDeck) -> some View {
        PublicKnowledgePack(
            layout: .ListRow,
            owner: .Mine,
            title: deck.title,
            meta: deck.sheets,
            accent: deck.bar,
            scale: PublicScale.of(tabContentWidth),
            progressPercent: 0,
            onOpen: {
                if ShellRules.canOpenPack(deck.packId), let id = deck.packId { onOpenPack(id) }
            },
            onMenu: {
                selectedId = deck.packId ?? ""
                editName = deck.title
                copyName = ShellRules.copyTitle(deck.title)
                open(.menu)
            }
        )
        .padding(.horizontal, 16)
        .padding(.vertical, 5)
    }

    private func deckRow(_ deck: DemoDeck) -> some View {
        HStack {
            RoundedRectangle(cornerRadius: 6).fill(deck.bar).frame(width: 6, height: 46)
            VStack(alignment: .leading, spacing: 4) {
                Text(deck.title).font(qlutchFont("NotoSansSC-ExtraBold", 16)).foregroundStyle(ShellTone.ink)
                Text(deck.sheets).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
            }
            Spacer()
            Button {
                selectedId = deck.packId ?? ""
                editName = deck.title
                copyName = ShellRules.copyTitle(deck.title)
                open(.menu)
            } label: { Text("⋯").font(.system(size: 20)).foregroundStyle(ShellTone.muted).frame(width: 40, height: 40) }
                .buttonStyle(.plain)
        }
        .padding(.leading, 0).padding(.trailing, 8)
        .frame(height: 94)
        .background(Color.white)
        .clipShape(RoundedRectangle(cornerRadius: 20))
        .padding(.horizontal, 16)
        .padding(.vertical, 5)
        .contentShape(Rectangle())
        .onTapGesture {
            if ShellRules.canOpenPack(deck.packId), let id = deck.packId { onOpenPack(id) }
        }
    }

    private var publicBody: some View {
        VStack(alignment: .leading, spacing: 8) {
            filterRow
            ForEach(publicRows) { deck in deckRow(deck) }
            if !subject.isEmpty {
                Text("官方知识包").font(qlutchFont("NotoSansSC-ExtraBold", 16)).padding(.horizontal, 16).padding(.top, 8)
                ForEach(officialRows.filter { $0.badges.isEmpty || $0.badges.contains(subject) }) { deck in deckRow(deck) }
            }
        }
    }

    private var filterRow: some View {
        HStack {
            FilterChip(label: level.isEmpty ? "水平" : level) { open(.level) }
            FilterChip(label: subject.isEmpty ? "科目" : subject) { open(.subject) }
            FilterChip(label: "学校") { open(.school) }
        }.padding(.horizontal, 16)
    }

    private var officialBody: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                FilterChip(label: "水平") { open(.level) }
                FilterChip(label: "科目") { open(.subject) }
                FilterChip(label: "学校") { open(.school) }
            }.padding(.horizontal, 16)
            Text("官方知识包").font(qlutchFont("NotoSansSC-ExtraBold", 16)).padding(.horizontal, 16)
            ForEach(officialRows) { deck in
                VStack(alignment: .leading, spacing: 4) {
                    Text(deck.title).font(qlutchFont("NotoSansSC-ExtraBold", 16))
                    Text(deck.sheets).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
                    HStack {
                        ForEach(deck.badges, id: \.self) { badge($0) }
                    }
                }
                .padding(16).frame(maxWidth: .infinity, alignment: .leading)
                .background(Color.white).clipShape(RoundedRectangle(cornerRadius: 20))
                .padding(.horizontal, 16)
            }
        }
    }

    private func badge(_ text: String) -> some View {
        Text(text).font(qlutchFont("NotoSansSC-SemiBold", 12)).foregroundStyle(ShellTone.brand)
            .padding(.horizontal, 8).padding(.vertical, 4).background(ShellTone.mint).clipShape(Capsule())
    }

    @ViewBuilder private var overlays: some View {
        if overlay == .menu {
            ZStack(alignment: .topLeading) {
                Color.black.opacity(0.01).ignoresSafeArea().onTapGesture { open(.none) }
                ShellActionMenu(rows: ["编辑", "分享", "移动", "复制", "归档"]) { item in
                    switch item {
                    case "编辑": open(.edit)
                    case "分享": open(.share)
                    case "移动": open(.move)
                    case "复制": open(.copyPack)
                    default: open(.archive)
                    }
                }.padding(.leading, 158).padding(.top, 200)
            }
        }
        if overlay == .plus {
            ZStack(alignment: .bottomTrailing) {
                Color.black.opacity(0.4).ignoresSafeArea().onTapGesture { open(.none) }
                PlusMenu(rows: packPlusRows) { _ in pending() }
                    .padding(.trailing, 16).padding(.bottom, 180)
            }
        }
        if overlay == .edit { editSheet }
        if overlay == .share { shareSheet }
        if overlay == .move { moveSheet }
        if overlay == .copyPack { copySheet }
        if overlay == .archive { archiveSheet }
        if overlay == .level {
            optionSheet("水平", filters?.levels.map(\.label) ?? [], level) { picked in
                level = picked
                levelId = filters?.levels.first { $0.label == picked }?.id ?? ""
            }
        }
        if overlay == .subject {
            optionSheet("科目", filters?.subjects.map(\.label) ?? [], subject) { picked in
                subject = picked
                subjectId = filters?.subjects.first { $0.label == picked }?.id ?? ""
                official = false
            }
        }
        if overlay == .school { schoolSheet }
        if overlay == .search && tab == .mine && keyboard {
            VStack {
                Spacer()
                ShellKeyboard(onInsert: { query += $0 }, onDelete: { if !query.isEmpty { query.removeLast() } }, onDone: { keyboard = false })
            }
        }
    }

    private var editSheet: some View {
        let swatches: [Color] = [ShellTone.greenBar, ShellTone.brand, .blue, .orange, .pink, ShellTone.ink]
        return ShellSheet(onDismiss: { open(.none) }) {
            SheetTitle(title: "编辑知识包", onClose: { open(.none) })
            Text("知识包名称").font(qlutchFont("NotoSansSC-SemiBold", 13)).foregroundStyle(ShellTone.muted)
            ShellSearchField(placeholder: "知识包名称", text: $editName)
            Text("颜色").font(qlutchFont("NotoSansSC-SemiBold", 13)).foregroundStyle(ShellTone.muted)
            HStack {
                ForEach(Array(swatches.enumerated()), id: \.offset) { index, tint in
                    Button { editColor = index } label: {
                        Circle().fill(tint).frame(width: 32, height: 32).overlay(Circle().stroke(ShellTone.ink, lineWidth: editColor == index ? 2 : 0))
                    }.buttonStyle(.plain)
                }
            }
            ShellPrimaryButton(label: "保存") {
                guard ShellRules.canOpenPack(selectedId) else { return }
                Task {
                    await submit("/v1/knowledge/packs/\(selectedId)", KnowledgePackUpdateRequest(title: editName, color: ShellRules.colorHex(editColor)), method: "PATCH")
                }
            }
        }
    }

    private var shareSheet: some View {
        ShellSheet(tall: true, onDismiss: { open(.none) }) {
            SheetTitle(title: "分享知识包", onClose: { open(.none) })
            Text("金字塔原理").font(qlutchFont("NotoSansSC-ExtraBold", 16))
            Text("71 张").font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
            Text("分享时允许编辑").font(qlutchFont("NotoSansSC-SemiBold", 15))
            HStack {
                ForEach(["复制链接", "显示二维码", "发消息", "分享到…"], id: \.self) { label in
                    Button(label) {
                        guard ShellRules.canOpenPack(selectedId) else { return }
                        Task { await submit("/v1/knowledge/packs/\(selectedId)/shares", KnowledgePackShareRequest(permission: allowEdit ? "edit" : "view")) }
                    }.font(qlutchFont("NotoSansSC-SemiBold", 13)).foregroundStyle(ShellTone.brand).buttonStyle(.plain)
                    if label != "分享到…" { Spacer() }
                }
            }
            Text("搜索好友或群组").foregroundStyle(ShellTone.muted)
            Text("好友").font(qlutchFont("NotoSansSC-SemiBold", 13)).foregroundStyle(ShellTone.muted)
            sharePerson("林小夏", "")
            sharePerson("阿哲", "")
            Text("通讯录").font(qlutchFont("NotoSansSC-SemiBold", 13)).foregroundStyle(ShellTone.muted)
            sharePerson("小周", "7 位共同好友")
            sharePerson("陈默", "")
        }
    }

    private func sharePerson(_ name: String, _ sub: String) -> some View {
        HStack {
            Text(String(name.prefix(1))).frame(width: 40, height: 40).background(ShellTone.chip).clipShape(Circle())
            VStack(alignment: .leading) {
                Text(name).font(qlutchFont("NotoSansSC-ExtraBold", 15))
                if !sub.isEmpty { Text(sub).font(qlutchFont("NotoSansSC-Regular", 12)).foregroundStyle(ShellTone.muted) }
            }
            Spacer()
            Button("分享") { pending() }.foregroundStyle(ShellTone.brand).buttonStyle(.plain)
        }.frame(height: 56)
    }

    private var moveSheet: some View {
        ShellSheet(tall: true, onDismiss: { open(.none) }) {
            SheetTitle(title: "选择知识包", onClose: { open(.none) })
            Text("搜索我的知识包").foregroundStyle(ShellTone.muted)
            ForEach(loadedMine.filter { $0.packId != selectedId }) { deck in
                Button(deck.title) {
                    guard let target = deck.packId else { return }
                    Task { await submit("/v1/knowledge/packs/\(selectedId)/moves", KnowledgePackMoveRequest(target_pack_id: target)) }
                }
                .font(qlutchFont("NotoSansSC-SemiBold", 16)).frame(maxWidth: .infinity, alignment: .leading).buttonStyle(.plain)
            }
        }
    }

    private var copySheet: some View {
        ShellSheet(onDismiss: { open(.none) }) {
            SheetTitle(title: "复制知识包", onClose: { open(.none) })
            HStack(spacing: 0) {
                Text("在：").foregroundStyle(ShellTone.muted)
                Text(ShellCopy.mineTab).font(qlutchFont("NotoSansSC-ExtraBold", 15))
            }
            Text("知识包名称").font(qlutchFont("NotoSansSC-SemiBold", 13)).foregroundStyle(ShellTone.muted)
            ShellSearchField(placeholder: "知识包名称", text: $copyName)
            ShellPrimaryButton(label: "复制知识包") {
                guard ShellRules.canOpenPack(selectedId) else { return }
                Task { await submit("/v1/knowledge/packs/\(selectedId)/copies", Empty()) }
            }
        }
    }

    private var archiveSheet: some View {
        ShellSheet(onDismiss: { open(.none) }) {
            Text("归档「金字塔原理」？").font(qlutchFont("NotoSansSC-ExtraBold", 18)).frame(maxWidth: .infinity).multilineTextAlignment(.center)
            Text("之后不会再给你抽这组题").font(qlutchFont("NotoSansSC-Regular", 14)).foregroundStyle(ShellTone.muted).frame(maxWidth: .infinity).multilineTextAlignment(.center)
            ShellPrimaryButton(label: "归档") {
                guard ShellRules.canOpenPack(selectedId) else { return }
                Task { await submit("/v1/knowledge/packs/\(selectedId)/archive", Empty()) }
            }
        }
    }

    private func optionSheet(_ title: String, _ options: [String], _ picked: String, _ onPick: @escaping (String) -> Void) -> some View {
        ShellSheet(tall: true, onDismiss: { open(.none) }) {
            SheetTitle(title: title, onClose: { open(.none) })
            Text("搜索").foregroundStyle(ShellTone.muted)
            ForEach(options, id: \.self) { option in
                ShellChoiceRow(title: option, selected: option == picked) { onPick(option) }
            }
        }
    }

    private var schoolSheet: some View {
        ShellSheet(tall: true, onDismiss: { open(.none) }) {
            HStack {
                Text(ShellCopy.schoolTitle).font(qlutchFont("NotoSansSC-ExtraBold", 20)).foregroundStyle(ShellTone.ink)
                Spacer()
                Button { open(.none) } label: { Text("×").font(.system(size: 22)).foregroundStyle(ShellTone.ink) }.buttonStyle(.plain)
            }
            ShellSearchField(placeholder: ShellCopy.schoolSearch, text: $schoolQuery)
            ForEach((filters?.schools ?? []).filter { row in
                schoolQuery.isEmpty || row.name.localizedCaseInsensitiveContains(schoolQuery) || (row.street?.localizedCaseInsensitiveContains(schoolQuery) == true)
            }, id: \.id) { row in
                Button {
                    schoolId = row.id
                    open(.none)
                } label: {
                    HStack(alignment: .center) {
                        Text(String(row.name.prefix(1))).font(qlutchFont("NotoSansSC-ExtraBold", 18)).foregroundStyle(.white)
                            .frame(width: 44, height: 44).background(ShellTone.brand).clipShape(RoundedRectangle(cornerRadius: 10))
                        VStack(alignment: .leading, spacing: 2) {
                            Text(row.name).font(qlutchFont("NotoSansSC-ExtraBold", 15)).foregroundStyle(ShellTone.ink)
                            if let street = row.street, !street.isEmpty {
                                Text(street).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(ShellTone.muted)
                            }
                            if let mates = classmateLabel(row.classmate_count) {
                                Text(mates).font(qlutchFont("NotoSansSC-SemiBold", 13)).foregroundStyle(ShellTone.classmate)
                            }
                        }
                        Spacer()
                    }.padding(.vertical, 8)
                }.buttonStyle(.plain)
            }
        }
    }
}
