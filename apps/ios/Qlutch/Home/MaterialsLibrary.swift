import SwiftUI

struct MaterialsLibraryPane: View {
    let scale: CGFloat
    let accessToken: String
    let packId: String
    let packTitle: String
    let notes: [KnowledgeMaterialItem]
    let imports: [KnowledgeMaterialItem]
    let cards: [KnowledgePracticeCard]

    @State private var starred: [LibraryCard] = []
    @State private var subdecks: [LibraryDeck] = []
    @State private var lessons: [LibraryLesson] = []
    @State private var loadFailed = false
    @State private var menuCard: LibraryCard?
    @State private var screen = "home"
    @State private var selected: Set<String> = []
    @State private var edit: LibraryCardDetail?
    @State private var editStem = ""
    @State private var note: KnowledgeMaterialItem?
    @State private var noteText = ""
    @State private var confirmDeleteNote = false
    @State private var confirmExitEdit = false
    @State private var decks: [LibraryDeck] = []
    @State private var query = ""
    @State private var magic = false
    @State private var paste = false
    @State private var pasteText = ""
    @State private var subdeckName = ""
    @State private var micAsk = false

    private var cardItems: [LibraryCard] {
        cards.reversed().map { LibraryCard(id: $0.card_id, title: ($0.title ?? "").isEmpty ? "未命名" : ($0.title ?? ""), starred: false) }
    }

    var body: some View {
        let items = cards.reversed().map { card in
            LibraryCard(id: card.card_id, title: (card.title ?? "").isEmpty ? "未命名" : (card.title ?? ""), starred: starred.contains(where: { $0.id == card.card_id }))
        }
        let empty = items.isEmpty && notes.isEmpty && imports.isEmpty && lessons.isEmpty && subdecks.isEmpty && starred.isEmpty
        VStack(alignment: .leading, spacing: 12) {
            if loadFailed { Text("加载失败") }
            if screen == "cards" {
                Button("返回") { screen = "home" }
                TextField("搜索", text: $query)
                ForEach(items.filter { query.isEmpty || $0.title.contains(query) }) { card in cardRow(card) }
            } else if screen == "edit" {
                HStack {
                    Button("返回") {
                        if let edit, editStem != edit.stem { confirmExitEdit = true } else { screen = "home" }
                    }
                    Spacer()
                    let dirty = edit != nil && editStem != edit?.stem && !editStem.isEmpty
                    Button("✓") { saveEdit() }.disabled(!dirty).foregroundStyle(dirty ? Color.black : Color.gray)
                }
                TextField("", text: $editStem)
                ForEach(edit?.options ?? [], id: \.0) { option in Text(option.1) }
            } else if screen == "move" {
                Button("返回") { screen = "home"; selected = [] }
                Text("Move cards")
                ForEach(decks.filter { $0.id != packId }) { deck in
                    Button((deck.parent.isEmpty ? "" : "子 ") + deck.title) { move(to: deck.id) }
                }
            } else if screen == "delete" {
                Button("返回") { screen = "home"; selected = [] }
                Text("Delete cards")
                Button("Select all") { selected = Set(items.map(\.id)) }
                ForEach(items) { card in
                    Button((selected.contains(card.id) ? "✓ " : "") + card.title) {
                        if selected.contains(card.id) { selected.remove(card.id) } else { selected.insert(card.id) }
                    }
                }
                Button("Delete") { deleteSelected() }.foregroundStyle(.red)
            } else if screen == "note" {
                Button("返回") { screen = "home"; note = nil }
                HStack {
                    Text("Study")
                    Button("分享") { ShareFlowCenter.shared.openPackShare(SharePackRequest(title: packTitle, sheets: "", packId: packId)) }
                    Button("更多") { confirmDeleteNote = true }
                }
                Text(noteText)
                Button("麦克风") { micAsk = true }
                Button("AI 润色") { polish() }
            } else if screen == "subdeck" {
                Button("返回") { screen = "home" }
                Text("Add subdeck")
                TextField("Deck name", text: $subdeckName)
                Text("In: \(packTitle)")
                Button("Add deck") { addSubdeck() }.disabled(subdeckName.trimmingCharacters(in: .whitespaces).isEmpty)
            } else {
                if !empty {
                    Button { ShareFlowCenter.shared.openPackShare(SharePackRequest(title: packTitle, sheets: "", packId: packId)) } label: {
                        Text("Share deck → earn coins").frame(maxWidth: .infinity, alignment: .leading).padding(16).background(Color.white).clipShape(RoundedRectangle(cornerRadius: 16))
                    }
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack {
                            shortcut("Add import") { magic = true }
                            shortcut("Add notes") { paste = true }
                            shortcut("Add a lesson") { openLesson(hasCourse: !lessons.isEmpty) }
                            shortcut("Add a subdeck") { screen = "subdeck" }
                        }
                    }
                } else {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack {
                            shortcut("Add import") { magic = true }
                            shortcut("Add PDF") { magic = true }
                            shortcut("Add notes") { paste = true }
                            shortcut("Add a lesson") { openLesson(hasCourse: false) }
                        }
                    }
                }
                if !starred.isEmpty {
                    Text("Starred cards (\(starred.count))")
                    ForEach(starred) { card in cardRow(card) }
                }
                if !items.isEmpty {
                    HStack { Text("Cards (\(items.count))"); Spacer(); Button("View all") { screen = "cards" } }
                    ForEach(Array(items.prefix(3))) { card in cardRow(card) }
                }
                if !notes.isEmpty {
                    Text("Notes (\(notes.count))")
                    ForEach(notes, id: \.material_id) { item in
                        Button(item.filename?.isEmpty == false ? item.filename! : "未命名") { openNote(item) }
                    }
                }
                if !imports.isEmpty {
                    Text("Imports (\(imports.count))")
                    ForEach(imports, id: \.material_id) { item in
                        Button(item.filename?.isEmpty == false ? item.filename! : item.content_type) { magic = true }
                    }
                }
                if !lessons.isEmpty {
                    Text("Lessons (\(lessons.count))")
                    ForEach(lessons) { lesson in Text(lesson.title.isEmpty ? "未命名" : lesson.title) }
                }
                if !subdecks.isEmpty {
                    HStack { Text("Subdecks"); Spacer(); Button("+") { screen = "subdeck" } }
                    ForEach(subdecks) { deck in Text(deck.title) }
                }
            }
            if let card = menuCard {
                VStack(alignment: .leading) {
                    Button(card.starred ? "取消收藏" : "收藏") { toggleStar(card) }
                    Button("编辑") { openEdit(card) }
                    Button("分享") { menuCard = nil; ShareFlowCenter.shared.openPackShare(SharePackRequest(title: packTitle, sheets: "", packId: packId)) }
                    Button("移动") { selected = [card.id]; menuCard = nil; screen = "move"; loadDecks() }
                    Button("删除") { selected = [card.id]; menuCard = nil; screen = "delete" }
                    Button("关闭") { menuCard = nil }
                }.padding(12).background(Color.white)
            }
            if magic {
                VStack(alignment: .leading) {
                    Text("Magic Import")
                    Text("拍照")
                    Text("PDF")
                    Button("笔记") { magic = false; paste = true }
                    Button("关闭") { magic = false }
                }.padding(12).background(Color.white)
            }
            if paste {
                VStack(alignment: .leading) {
                    Text("Import from notes")
                    TextField("Paste your notes...", text: $pasteText)
                    Button("Continue") { paste = false }
                    Button("关闭") { paste = false; pasteText = "" }
                }.padding(12).background(Color.white)
            }
        }
        .padding(.horizontal, 16)
        .padding(.top, 16)
        .task(id: packId) { await reload() }
        .overlay {
            if confirmExitEdit {
                PublicConfirmDialog(title: "", message: "退出后，已修改内容不会保留", topLabel: "依然退出", bottomLabel: "返回修改", onTop: { confirmExitEdit = false; screen = "home" }, onBottom: { confirmExitEdit = false }, onDismiss: { confirmExitEdit = false }, scale: scale)
            }
            if confirmDeleteNote {
                PublicConfirmDialog(title: "", message: "删除笔记后，不可恢复", topLabel: "返回", bottomLabel: "确认删除", onTop: { confirmDeleteNote = false }, onBottom: { confirmDeleteNote = false; deleteNote() }, onDismiss: { confirmDeleteNote = false }, scale: scale)
            }
            if micAsk {
                PublicConfirmDialog(title: "", message: "Qlutch 需要使用麦克风来录制音频。", topLabel: "继续", bottomLabel: "暂不", onTop: { micAsk = false }, onBottom: { micAsk = false }, onDismiss: { micAsk = false }, scale: scale)
            }
        }
    }

    private func shortcut(_ label: String, action: @escaping () -> Void) -> some View {
        Button(action: action) { Text(label).frame(width: 108, height: 88).background(Color.white).clipShape(RoundedRectangle(cornerRadius: 16)) }
    }

    private func cardRow(_ card: LibraryCard) -> some View {
        HStack {
            Text(card.title)
            Spacer()
            Button("更多") { menuCard = card }
        }.padding(16).background(Color.white).clipShape(RoundedRectangle(cornerRadius: 16))
    }

    private func openLesson(hasCourse: Bool) {
        NotificationCenter.default.post(name: .qlutchOpenAiChatLesson, object: ["packId": packId, "regen": hasCourse])
    }

    private func reload() async {
        async let stars = MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/\(packId)/starred-cards", token: accessToken)
        async let subs = MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/\(packId)/subdecks", token: accessToken)
        async let courses = MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/\(packId)/step-courses", token: accessToken)
        let s = await stars, u = await subs, c = await courses
        if !(200..<300).contains(s.0) || !(200..<300).contains(u.0) || !(200..<300).contains(c.0) {
            loadFailed = true
            return
        }
        loadFailed = false
        starred = LibraryParse.cards(s.1)
        subdecks = LibraryParse.decks(u.1)
        lessons = LibraryParse.lessons(c.1)
    }

    private func toggleStar(_ card: LibraryCard) {
        menuCard = nil
        Task {
            let method = card.starred ? "DELETE" : "PUT"
            let res = await MaterialsLibraryRemote.request(method, "/v1/knowledge/packs/\(packId)/practice-cards/\(card.id)/star", token: accessToken)
            if (200..<300).contains(res.0) { await reload() }
        }
    }

    private func openEdit(_ card: LibraryCard) {
        menuCard = nil
        Task {
            let res = await MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/\(packId)/practice-cards/\(card.id)", token: accessToken)
            guard (200..<300).contains(res.0), let detail = LibraryParse.detail(res.1) else { return }
            edit = detail
            editStem = detail.stem
            screen = "edit"
        }
    }

    private func saveEdit() {
        guard let edit else { return }
        Task {
            let options = edit.options.map { ["option_id": $0.0, "text": $0.1] }
            let body: [String: Any] = ["card_type": edit.type, "stem": editStem, "options": options, "correct_option_ids": edit.correct]
            let res = await MaterialsLibraryRemote.request("PUT", "/v1/knowledge/packs/\(packId)/practice-cards/\(edit.id)", token: accessToken, body: body)
            if (200..<300).contains(res.0) { screen = "home"; await reload() }
        }
    }

    private func move(to target: String) {
        Task {
            let body: [String: Any] = ["card_ids": Array(selected), "target_pack_id": target]
            let res = await MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs/\(packId)/practice-cards/moves", token: accessToken, body: body)
            if (200..<300).contains(res.0) { screen = "home"; selected = []; await reload() }
        }
    }

    private func deleteSelected() {
        Task {
            let body: [String: Any] = ["card_ids": Array(selected)]
            let res = await MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs/\(packId)/practice-cards/deletes", token: accessToken, body: body)
            if (200..<300).contains(res.0) { screen = "home"; selected = []; await reload() }
        }
    }

    private func loadDecks() {
        Task {
            let res = await MaterialsLibraryRemote.request("GET", "/v1/knowledge/catalog/mine", token: accessToken)
            decks = (200..<300).contains(res.0) ? LibraryParse.decks(res.1) : []
        }
    }

    private func openNote(_ item: KnowledgeMaterialItem) {
        note = item
        screen = "note"
        Task {
            let res = await MaterialsLibraryRemote.request("GET", "/v1/knowledge/materials/\(item.material_id)/text", token: accessToken)
            if (200..<300).contains(res.0), let obj = try? JSONSerialization.jsonObject(with: Data(res.1.utf8)) as? [String: Any] {
                noteText = obj["text"] as? String ?? ""
            } else {
                noteText = ""
                TopToastCenter.shared.show(message: "加载失败", kind: .error)
            }
        }
    }

    private func polish() {
        guard let id = note?.material_id else { return }
        Task {
            let res = await MaterialsLibraryRemote.request("POST", "/v1/knowledge/materials/\(id)/polish", token: accessToken, body: [:])
            if (200..<300).contains(res.0), let obj = try? JSONSerialization.jsonObject(with: Data(res.1.utf8)) as? [String: Any] {
                noteText = obj["text"] as? String ?? noteText
            } else {
                TopToastCenter.shared.show(message: "AI润色失败，请重试", kind: .error)
            }
        }
    }

    private func deleteNote() {
        guard let id = note?.material_id else { return }
        Task {
            let res = await MaterialsLibraryRemote.request("DELETE", "/v1/knowledge/materials/\(id)", token: accessToken)
            if (200..<300).contains(res.0) { screen = "home"; note = nil; await reload() }
        }
    }

    private func addSubdeck() {
        Task {
            let body: [String: Any] = ["title": subdeckName.trimmingCharacters(in: .whitespaces), "parent_pack_id": packId]
            let res = await MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs", token: accessToken, body: body)
            if (200..<300).contains(res.0) { subdeckName = ""; screen = "home"; await reload() }
        }
    }
}

struct LibraryCard: Identifiable { let id: String; let title: String; let starred: Bool }
struct LibraryDeck: Identifiable { let id: String; let title: String; let parent: String }
struct LibraryLesson: Identifiable { let id: String; let title: String; let nodeId: String }
struct LibraryCardDetail { let id: String; let type: String; let stem: String; let options: [(String, String)]; let correct: [String] }

enum MaterialsLibraryRemote {
    static func request(_ method: String, _ path: String, token: String, body: [String: Any]? = nil) async -> (Int, String) {
        let root = ApiConfig.baseURL.absoluteString.hasSuffix("/") ? String(ApiConfig.baseURL.absoluteString.dropLast()) : ApiConfig.baseURL.absoluteString
        guard let url = URL(string: root + path) else { return (0, "") }
        var request = URLRequest(url: url)
        request.httpMethod = method
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        if let body {
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
            request.httpBody = try? JSONSerialization.data(withJSONObject: body)
        }
        do {
            let (data, response) = try await URLSession.shared.data(for: request)
            let code = (response as? HTTPURLResponse)?.statusCode ?? 0
            return (code, String(data: data, encoding: .utf8) ?? "")
        } catch {
            return (0, "")
        }
    }
}

enum LibraryParse {
    static func items(_ raw: String) -> [[String: Any]] {
        guard let obj = try? JSONSerialization.jsonObject(with: Data(raw.utf8)) as? [String: Any] else { return [] }
        return (obj["items"] as? [[String: Any]]) ?? (obj["packs"] as? [[String: Any]]) ?? []
    }
    static func cards(_ raw: String) -> [LibraryCard] {
        items(raw).map { LibraryCard(id: $0["card_id"] as? String ?? "", title: ($0["title"] as? String).flatMap { $0.isEmpty ? nil : $0 } ?? "未命名", starred: true) }
    }
    static func decks(_ raw: String) -> [LibraryDeck] {
        items(raw).map { LibraryDeck(id: $0["pack_id"] as? String ?? "", title: ($0["title"] as? String).flatMap { $0.isEmpty ? nil : $0 } ?? "未命名", parent: $0["parent_pack_id"] as? String ?? "") }
    }
    static func lessons(_ raw: String) -> [LibraryLesson] {
        items(raw).map { LibraryLesson(id: $0["course_id"] as? String ?? "", title: $0["course_title"] as? String ?? "", nodeId: $0["node_id"] as? String ?? "") }
    }
    static func detail(_ raw: String) -> LibraryCardDetail? {
        guard let obj = try? JSONSerialization.jsonObject(with: Data(raw.utf8)) as? [String: Any] else { return nil }
        let options = (obj["options"] as? [[String: Any]] ?? []).map { ($0["option_id"] as? String ?? "", $0["text"] as? String ?? "") }
        let correct = obj["correct_option_ids"] as? [String] ?? []
        return LibraryCardDetail(id: obj["card_id"] as? String ?? "", type: obj["card_type"] as? String ?? "", stem: obj["stem"] as? String ?? "", options: options, correct: correct)
    }
}

extension Notification.Name {
    static let qlutchOpenAiChatLesson = Notification.Name("qlutch.open.ai.chat.lesson")
}
