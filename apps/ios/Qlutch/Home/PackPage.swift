import SwiftUI

enum PackLink {
    static func parse(_ url: URL) -> String? {
        guard url.scheme == "qlutch", url.host == "pack" else { return nil }
        let id = url.path.trimmingCharacters(in: CharacterSet(charactersIn: "/"))
        if id.isEmpty || id.contains("/") { return nil }
        return id
    }
}

enum PackTab: String, CaseIterable {
    case map = "知识地图"
    case materials = "材料原件"
    case board = "好友排行榜"
}

enum MapMode { case progress, list }

struct PackNodeView: Identifiable {
    let id: String
    let kind: String
    let title: String
    let crystal: String?
    let cardCount: Int
    let isCurrent: Bool
}

enum PackPageLogic {
    static let toastClosed = "功能尚未开放"
    static let owned = "由我创建"
    static let manualTitle = "手动新增知识点"
    static let manualMeta = "加到这条学习路径"
    static let backCurrent = "回到当前"
    static let notesTitle = "把刷题卡生成学习笔记"
    static let notesBody = "用本包里的刷题卡，整理一份可阅读、可编辑的学习笔记。"
    static let generateNotes = "生成学习笔记"
    static let addImport = "添加导入"
    static let addNote = "添加笔记"
    static let share = "分享知识包"
    static let shareHint = "邀请好友一起来练这个知识包"
    static let cardHint = "点按并拖选，可标出关键词"
    static let privacy = "教材不用于训练模型"
    static let pkTitle = "与好友 PK"
    static let pkHint = "邀请好友一起抢答这包"
    static let pkStart = "开始"
    static let inviteTitle = "想让好友也出现在这里？"
    static let inviteBody = "把这个知识包分享给他们"
    static let readingQuota = "阅读原件不消耗练习额度；额度用尽时仍可进入本页。本页不覆盖付费锁。"
    static let prevPage = "上一页"
    static let nextPage = "下一页"
    static let notFound = "找不到对应内容"
    static let progressPads = [4, 48, 86, 104, 64, 12]
    static let listPads = [4, 60, 86, 104, 64, 12]
    static let mark = "49de48c16b816206a89237b46541430db82d6b7e"
    static let gemMastered = "16a7aa4d138db9897ed2b60afe244b6c5f0badbc"
    static let gemHalf = "8fda5b37ab4cea088a3bb278ff101b75efbcfa91"
    static let gemDusty = "8e27e2bc92a59d61ae581f6988f90af1c493646c"
    static let gemUnlearned = "3ea142dc40242a577b46c4465802706f11820e7e"
    static let gemManual = "52078e624ed6385c80d42b9e92cb295efe46ef1a"
    static let cover = "5fbf44f2a55c27fde4cb27d9fe346937efaea3f7"
    static let iconImport = "bfca002b9216dfb7c7d467e84b85deec3abe5be8"
    static let iconNote = "7cbf160fbc17345ed41cec7bc83ba20703b656a2"
    static let iconShare = "39c2e44eaa789c72289aea0e185702ddc750a606"

    static func pad(_ mode: MapMode, _ index: Int) -> Int {
        let table = mode == .progress ? progressPads : listPads
        return table[index % table.count]
    }

    static func gemSize(_ mode: MapMode, current: Bool) -> CGFloat {
        mode == .progress && current ? 80 : 56
    }

    static func currentNode(_ nodes: [PackNodeView]) -> PackNodeView? {
        nodes.first { $0.kind == "point" && $0.isCurrent }
    }

    static func buttonLabel(_ current: PackNodeView?) -> String {
        let title = current?.title.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        if title.isEmpty { return "开始刷题" }
        return "攻克「\(title)」· 开始刷题"
    }

    static func sheetPacks(packId: String, title: String) -> [KnownPack] {
        guard !packId.isEmpty else { return [] }
        return [KnownPack(id: packId, title: title)]
    }

    static func gemAsset(_ crystal: String?) -> String {
        switch crystal {
        case "mastered": return gemMastered
        case "half_cleared": return gemHalf
        case "dusty": return gemDusty
        default: return gemUnlearned
        }
    }
}

private struct PackSnapshot {
    var title = ""
    var owned = false
    var nodes: [PackNodeView] = []
    var materials: [KnowledgeMaterialItem] = []
    var cards: [KnowledgePracticeCard] = []
    var board: [KnowledgePackLeaderboardEntry] = []
    var missing = false
}

struct PackPage: View {
    let accessToken: String
    let packId: String
    let onLeave: () -> Void

    @State private var tab = PackTab.map
    @State private var mode = MapMode.progress
    @State private var menu = false
    @State private var importing = false
    @State private var sheetPacks: [KnownPack] = []
    @State private var recording: KnownPack?
    @State private var reading: KnowledgeMaterialItem?
    @State private var practice = false
    @State private var toast = false
    @State private var snap = PackSnapshot()
    @State private var scrollToken = 0

    var body: some View {
        let current = PackPageLogic.currentNode(snap.nodes)
        let label = PackPageLogic.buttonLabel(current)
        ZStack(alignment: .bottomTrailing) {
            pageColor.ignoresSafeArea()
            if snap.missing {
                VStack(alignment: .leading) {
                    circle("chevron.left", action: onLeave)
                    Text(PackPageLogic.notFound).font(qlutchFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ink).padding(.top, 24)
                    Spacer()
                }
                .padding(16)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            } else {
                VStack(spacing: 0) {
                    nav
                    header
                    tabs
                    Group {
                        switch tab {
                        case .map: mapBody
                        case .materials: materialsBody
                        case .board: boardBody
                        }
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    if mode == .list && tab == .map {
                        Button(PackPageLogic.backCurrent) { scrollToken += 1 }
                            .font(qlutchFont("NotoSansSC-SemiBold", 14))
                            .foregroundStyle(ink)
                            .padding(.horizontal, 16)
                            .padding(.vertical, 10)
                            .background(Color.white, in: RoundedRectangle(cornerRadius: 22))
                            .padding(.bottom, 4)
                    }
                    Button(label) { practice = true }
                        .font(qlutchFont("NotoSansSC-SemiBold", 16))
                        .foregroundStyle(.white)
                        .frame(maxWidth: .infinity)
                        .frame(height: 50)
                        .background(brand, in: RoundedRectangle(cornerRadius: 25))
                        .padding(.horizontal, 16)
                        .padding(.top, 16)
                        .padding(.bottom, 24)
                }
                Button { menu.toggle() } label: {
                    Text("+").font(qlutchFont("NotoSansSC-SemiBold", 24)).foregroundStyle(.white)
                        .frame(width: 56, height: 56)
                        .background(brand, in: Circle())
                }
                .padding(.trailing, 16)
                .padding(.bottom, 96)
            }
            if menu { menuLayer }
            if toast {
                Text(PackPageLogic.toastClosed)
                    .font(qlutchFont("NotoSansSC-SemiBold", 14))
                    .foregroundStyle(.white)
                    .padding(.horizontal, 20)
                    .padding(.vertical, 12)
                    .background(ink, in: Capsule())
                    .frame(maxHeight: .infinity, alignment: .top)
                    .padding(.top, 72)
            }
            if let recording {
                RecordPage(accessToken: accessToken, packId: recording.id, packTitle: recording.title, onLeave: { self.recording = nil }, onToast: { _ in toast = true })
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            } else if importing {
                ImportSheetHost(
                    accessToken: accessToken,
                    entry: .plus,
                    knownPacks: sheetPacks,
                    appendPackId: packId,
                    includeRecording: true,
                    onDismiss: { importing = false },
                    onToast: { _ in toast = true },
                    onOpenRecording: { id, title in
                        self.recording = KnownPack(id: id, title: title)
                        importing = false
                    }
                )
            }
            if let reading {
                ReadingLayer(accessToken: accessToken, item: reading, onLeave: { self.reading = nil })
            }
            if practice {
                PracticeExit(label: label, packId: packId, nodeId: current?.id, onLeave: { practice = false })
            }
        }
        .task(id: packId) { snap = await loadPack(accessToken: accessToken, packId: packId) }
        .onChange(of: toast) { _, shown in
            if shown {
                DispatchQueue.main.asyncAfter(deadline: .now() + 1.6) { toast = false }
            }
        }
    }

    private var nav: some View {
        HStack {
            circle("chevron.left", action: onLeave)
            Spacer()
            circle("square.and.arrow.up", action: { toast = true })
            circle("ellipsis", action: { toast = true })
        }
        .padding(.horizontal, 16)
        .padding(.top, 16)
        .padding(.bottom, 8)
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 10) {
                packImage(PackPageLogic.mark, 32)
                Text(snap.title).font(qlutchFont("NotoSansSC-ExtraBold", 24)).foregroundStyle(ink)
            }
            if snap.owned {
                HStack(spacing: 6) {
                    Circle().fill(brand).frame(width: 8, height: 8)
                    Text(PackPageLogic.owned).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(slate)
                }
                .padding(.leading, 10)
                .padding(.trailing, 12)
                .padding(.vertical, 5)
                .background(Color.white, in: RoundedRectangle(cornerRadius: 16))
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, 16)
        .padding(.vertical, 4)
    }

    private var tabs: some View {
        HStack(spacing: 20) {
            ForEach(PackTab.allCases, id: \.self) { item in
                Button {
                    if item == .map && tab == .map {
                        mode = mode == .progress ? .list : .progress
                    }
                    tab = item
                    menu = false
                } label: {
                    VStack(spacing: 8) {
                        Text(item.rawValue)
                            .font(qlutchFont(item == tab ? "NotoSansSC-SemiBold" : "NotoSansSC-Regular", 15))
                            .foregroundStyle(item == tab ? ink : muted)
                        Rectangle().fill(item == tab ? brand : Color.clear).frame(width: item == tab ? 64 : 24, height: 2)
                    }
                }
            }
            Spacer()
        }
        .padding(.horizontal, 16)
        .padding(.top, 4)
    }

    private var mapBody: some View {
        let points = snap.nodes.filter { $0.kind == "point" }
        return ScrollViewReader { proxy in
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    ForEach(Array(points.enumerated()), id: \.element.id) { index, node in
                        nodeRow(node.title, "\(node.cardCount) 张刷题卡", PackPageLogic.gemAsset(node.crystal), PackPageLogic.pad(mode, index), PackPageLogic.gemSize(mode, current: node.isCurrent), node.isCurrent && mode == .progress, node.crystal == "mastered" || node.isCurrent)
                            .id(node.id)
                    }
                    nodeRow(PackPageLogic.manualTitle, PackPageLogic.manualMeta, PackPageLogic.gemManual, PackPageLogic.pad(mode, points.count), 56, false, false)
                        .onTapGesture { toast = true }
                }
                .padding(.horizontal, 16)
                .padding(.top, 12)
            }
            .onChange(of: scrollToken) { _, _ in
                if let id = PackPageLogic.currentNode(snap.nodes)?.id {
                    proxy.scrollTo(id, anchor: .center)
                }
            }
        }
    }

    private var materialsBody: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                VStack(alignment: .leading, spacing: 8) {
                    Text(PackPageLogic.notesTitle).font(qlutchFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ink)
                    Text(PackPageLogic.notesBody).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(slate)
                    Button(PackPageLogic.generateNotes) { toast = true }
                        .font(qlutchFont("NotoSansSC-SemiBold", 16))
                        .foregroundStyle(ink)
                        .frame(maxWidth: .infinity)
                        .frame(height: 50)
                        .background(Color.white, in: RoundedRectangle(cornerRadius: 25))
                        .overlay(RoundedRectangle(cornerRadius: 25).stroke(line, lineWidth: 1))
                }
                .padding(16)
                .background(Color.white, in: RoundedRectangle(cornerRadius: 20))
                Text("导入（\(snap.materials.count)）").font(qlutchFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ink)
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 12) {
                        ForEach(snap.materials, id: \.material_id) { item in
                            Button { reading = item } label: {
                                VStack(alignment: .leading, spacing: 8) {
                                    VStack(alignment: .leading) {
                                        packImage(PackPageLogic.cover, 36)
                                        Spacer()
                                        Text(item.filename ?? item.content_type).font(qlutchFont("NotoSansSC-ExtraBold", 14)).foregroundStyle(ink)
                                    }
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 16)
                                    .frame(width: 140, height: 176, alignment: .topLeading)
                                    .background(Color(red: 239 / 255, green: 235 / 255, blue: 1), in: RoundedRectangle(cornerRadius: 16))
                                    Text(item.filename ?? item.material_id).font(qlutchFont("NotoSansSC-SemiBold", 14)).foregroundStyle(ink)
                                }
                            }
                        }
                    }
                }
                Text(PackPageLogic.privacy).font(qlutchFont("NotoSansSC-Regular", 12)).foregroundStyle(muted)
                Button { toast = true } label: {
                    HStack(spacing: 12) {
                        packImage(PackPageLogic.iconShare, 36)
                        VStack(alignment: .leading, spacing: 2) {
                            Text(PackPageLogic.share).font(qlutchFont("NotoSansSC-SemiBold", 15)).foregroundStyle(ink)
                            Text(PackPageLogic.shareHint).font(qlutchFont("NotoSansSC-Regular", 12)).foregroundStyle(slate)
                        }
                        Spacer()
                    }
                    .padding(16)
                    .background(Color.white, in: RoundedRectangle(cornerRadius: 20))
                }
                HStack(spacing: 12) {
                    actionTile(PackPageLogic.iconImport, PackPageLogic.addImport) { openImport() }
                    actionTile(PackPageLogic.iconNote, PackPageLogic.addNote) { toast = true }
                }
                Text("刷题卡（\(snap.cards.count)）").font(qlutchFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ink)
                Text(PackPageLogic.cardHint).font(qlutchFont("NotoSansSC-Regular", 12)).foregroundStyle(muted)
                ForEach(snap.cards, id: \.card_id) { card in
                    Text(card.title ?? card.card_id)
                        .font(qlutchFont("NotoSansSC-Medium", 15))
                        .foregroundStyle(ink)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(16)
                        .background(Color.white, in: RoundedRectangle(cornerRadius: 16))
                }
            }
            .padding(16)
        }
    }

    private var boardBody: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                VStack(alignment: .leading, spacing: 8) {
                    Text(PackPageLogic.pkTitle).font(qlutchFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ink)
                    Text(PackPageLogic.pkHint).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(slate)
                    Button(PackPageLogic.pkStart) { toast = true }
                        .font(qlutchFont("NotoSansSC-SemiBold", 14))
                        .foregroundStyle(.white)
                        .padding(.horizontal, 16)
                        .padding(.vertical, 8)
                        .background(brand, in: RoundedRectangle(cornerRadius: 22))
                }
                .padding(16)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(Color.white, in: RoundedRectangle(cornerRadius: 20))
                ForEach(snap.board, id: \.user_id) { item in
                    HStack {
                        Text("\(item.rank)").font(qlutchFont("NotoSansSC-SemiBold", 15)).foregroundStyle(muted).frame(width: 28)
                        Text(item.is_self ? "我" : item.display_name).font(qlutchFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ink)
                        Spacer()
                        Text("\(item.experience) 经验").font(qlutchFont("NotoSansSC-Medium", 14)).foregroundStyle(slate)
                    }
                    .padding(16)
                    .background(Color.white, in: RoundedRectangle(cornerRadius: 16))
                }
                if snap.board.allSatisfy(\.is_self) {
                    VStack(spacing: 6) {
                        Text(PackPageLogic.inviteTitle).font(qlutchFont("NotoSansSC-SemiBold", 16)).foregroundStyle(ink)
                        Text(PackPageLogic.inviteBody).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(slate)
                        Button(PackPageLogic.share) { toast = true }
                            .font(qlutchFont("NotoSansSC-SemiBold", 15))
                            .foregroundStyle(brand)
                    }
                    .frame(maxWidth: .infinity)
                }
            }
            .padding(16)
        }
    }

    private var menuLayer: some View {
        ZStack(alignment: .bottomTrailing) {
            Color(red: 23 / 255, green: 23 / 255, blue: 51 / 255).opacity(0.45).ignoresSafeArea().onTapGesture { menu = false }
            VStack(spacing: 0) {
                menuRow(PackPageLogic.iconImport, PackPageLogic.addImport) { openImport() }
                menuRow(PackPageLogic.iconNote, PackPageLogic.addNote) { menu = false; toast = true }
                menuRow(PackPageLogic.iconShare, PackPageLogic.share) { menu = false; toast = true }
            }
            .frame(width: 200)
            .background(Color.white, in: RoundedRectangle(cornerRadius: 20))
            .padding(.trailing, 16)
            .padding(.bottom, 164)
        }
    }

    private func nodeRow(_ title: String, _ meta: String, _ asset: String, _ pad: Int, _ gem: CGFloat, _ glow: Bool, _ strong: Bool) -> some View {
        HStack(spacing: 12) {
            ZStack {
                if glow { Circle().fill(brand.opacity(0.18)).frame(width: gem, height: gem) }
                packImage(asset, glow ? gem - 16 : gem)
            }
            .frame(width: gem, height: gem)
            VStack(alignment: .leading, spacing: 2) {
                Text(title).font(qlutchFont(glow ? "NotoSansSC-SemiBold" : "NotoSansSC-Medium", glow ? 16 : 15)).foregroundStyle(strong ? ink : slate)
                Text(meta).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(muted)
            }
            Spacer()
        }
        .padding(.leading, CGFloat(pad))
    }

    private func actionTile(_ asset: String, _ label: String, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(spacing: 10) {
                packImage(asset, 48)
                Text(label).font(qlutchFont("NotoSansSC-SemiBold", 14)).foregroundStyle(ink)
            }
            .frame(width: 150, height: 132)
            .background(Color.white, in: RoundedRectangle(cornerRadius: 20))
        }
    }

    private func menuRow(_ asset: String, _ label: String, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 12) {
                packImage(asset, 28)
                Text(label).font(qlutchFont("NotoSansSC-Medium", 15)).foregroundStyle(ink)
                Spacer()
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 12)
        }
    }

    private func circle(_ symbol: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: symbol).foregroundStyle(ink).frame(width: 40, height: 40).background(Color.white, in: Circle())
        }
    }

    private func packImage(_ name: String, _ side: CGFloat) -> some View {
        Group {
            if let image = PackImage.uiImage(name) {
                Image(uiImage: image).resizable().scaledToFit()
            } else {
                Color(red: 228 / 255, green: 232 / 255, blue: 245 / 255)
            }
        }
        .frame(width: side, height: side)
    }

    private func openImport() {
        sheetPacks = PackPageLogic.sheetPacks(packId: packId, title: snap.title)
        menu = false
        importing = true
    }

    private var pageColor: Color { Color(red: 246 / 255, green: 248 / 255, blue: 1) }
    private var ink: Color { Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255) }
    private var slate: Color { Color(red: 100 / 255, green: 116 / 255, blue: 139 / 255) }
    private var muted: Color { Color(red: 146 / 255, green: 152 / 255, blue: 188 / 255) }
    private var brand: Color { Color(red: 108 / 255, green: 92 / 255, blue: 231 / 255) }
    private var line: Color { Color(red: 228 / 255, green: 232 / 255, blue: 245 / 255) }
}

private struct ReadingLayer: View {
    let accessToken: String
    let item: KnowledgeMaterialItem
    let onLeave: () -> Void
    @State private var pageNo = 1

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Button(action: onLeave) {
                    Image(systemName: "chevron.left").foregroundStyle(Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255)).frame(width: 40, height: 40).background(Color.white, in: Circle())
                }
                Spacer()
            }
            Text(item.filename ?? item.content_type).font(qlutchFont("NotoSansSC-ExtraBold", 20))
            Text("\(pageNo)").font(qlutchFont("NotoSansSC-Medium", 13)).foregroundStyle(Color(red: 146 / 255, green: 152 / 255, blue: 188 / 255))
            Text(PackPageLogic.readingQuota).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(Color(red: 100 / 255, green: 116 / 255, blue: 139 / 255))
            Text(PackPageLogic.privacy).font(qlutchFont("NotoSansSC-Regular", 12)).foregroundStyle(Color(red: 146 / 255, green: 152 / 255, blue: 188 / 255))
            HStack(spacing: 12) {
                Button(PackPageLogic.prevPage) { if pageNo > 1 { pageNo -= 1 } }
                Button(PackPageLogic.nextPage) { pageNo += 1 }
            }
            .font(qlutchFont("NotoSansSC-SemiBold", 15))
            Spacer()
        }
        .padding(16)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .background(Color(red: 246 / 255, green: 248 / 255, blue: 1).ignoresSafeArea())
        .task { _ = try? await QlutchClient(baseURL: ApiConfig.baseURL).getKnowledgeMaterialReadUrl(material_id: item.material_id, bearer: accessToken) }
    }
}

private struct PracticeExit: View {
    let label: String
    let packId: String
    let nodeId: String?
    let onLeave: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Button(action: onLeave) {
                Image(systemName: "chevron.left").frame(width: 40, height: 40).background(Color.white, in: Circle())
            }
            Text(label).font(qlutchFont("NotoSansSC-SemiBold", 18)).padding(.top, 24)
            Text(packId).font(qlutchFont("NotoSansSC-Regular", 12)).foregroundStyle(Color(red: 146 / 255, green: 152 / 255, blue: 188 / 255))
            if let nodeId, !nodeId.isEmpty {
                Text(nodeId).font(qlutchFont("NotoSansSC-Regular", 12)).foregroundStyle(Color(red: 146 / 255, green: 152 / 255, blue: 188 / 255))
            }
            Spacer()
        }
        .padding(16)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .background(Color(red: 246 / 255, green: 248 / 255, blue: 1).ignoresSafeArea())
    }
}

private enum PackImage {
    static func uiImage(_ name: String) -> UIImage? {
        if let url = Bundle.main.url(forResource: name, withExtension: "png", subdirectory: "PackAssets") {
            return UIImage(contentsOfFile: url.path)
        }
        return UIImage(named: name)
    }
}

private func loadPack(accessToken: String, packId: String) async -> PackSnapshot {
    let api = QlutchClient(baseURL: ApiConfig.baseURL)
    guard let detail = try? await api.getKnowledgePack(pack_id: packId, bearer: accessToken), detail.statusCode == 200, detail.body.owned_by_me else {
        return PackSnapshot(missing: true)
    }
    let map = try? await api.getKnowledgePackMap(pack_id: packId, bearer: accessToken)
    let nodes = (map?.body.nodes ?? []).map { node in
        PackNodeView(id: node.node_id, kind: node.kind, title: node.title, crystal: node.crystal_state, cardCount: node.practice_card_count ?? 0, isCurrent: node.is_current == true)
    }
    let materials = (try? await api.listKnowledgePackMaterials(pack_id: packId, bearer: accessToken))?.body.items ?? []
    let cards = (try? await api.listKnowledgePackPracticeCards(pack_id: packId, bearer: accessToken))?.body.items ?? []
    let board = (try? await api.getKnowledgePackLeaderboard(pack_id: packId, bearer: accessToken))?.body.items ?? []
    return PackSnapshot(title: detail.body.title, owned: true, nodes: nodes, materials: materials, cards: cards, board: board, missing: false)
}
