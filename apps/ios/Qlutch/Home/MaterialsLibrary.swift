import SwiftUI
import AVFoundation
import UIKit

struct MaterialsLibraryPane: View {
    let scale: CGFloat
    let accessToken: String
    let packId: String
    let packTitle: String
    let notes: [KnowledgeMaterialItem]
    let imports: [KnowledgeMaterialItem]
    let cards: [KnowledgePracticeCard]
    var onOpenPack: (String) -> Void = { _ in }
    var onOpenCourse: (String) -> Void = { _ in }
    var onStudy: () -> Void = {}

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
    @State private var importOpen = false
    @State private var importStart = "import"
    @State private var subdeckReturn = false
    @State private var menuDeck: LibraryDeck?
    @State private var deckEdit: LibraryDeck?
    @State private var deckEditName = ""
    @State private var deckMove: LibraryDeck?
    @State private var editOptions: [(String, String)] = []
    @State private var editCorrect: [String] = []
    @State private var editMode = "text"
    @State private var recordState = "idle"
    @State private var micDenied = false
    @State private var paste = false
    @State private var pasteText = ""
    @State private var subdeckName = ""
    @State private var extraNames: [String] = []
    @State private var parentId = ""
    @State private var parentTitle = ""
    @State private var deckPickFailed = false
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
                let dirty = edit != nil && (editStem != edit?.stem || editOptions.map(\.1) != edit?.options.map(\.1) || editCorrect != edit?.correct) && !editStem.isEmpty && editOptions.allSatisfy { !$0.1.isEmpty }
                HStack {
                    Button("返回") {
                        let changed = edit != nil && (editStem != edit?.stem || editOptions.map(\.1) != edit?.options.map(\.1) || editCorrect != edit?.correct)
                        if changed { confirmExitEdit = true } else { screen = "home" }
                    }
                    Spacer()
                    Button("✓") { saveEdit() }.disabled(!dirty).foregroundStyle(dirty ? Color.black : Color.gray)
                }
                Text("Edit card")
                if edit?.type == "single_choice" {
                    HStack {
                        Button("Card text") { editMode = "text" }
                        Button("Multiple choice") { editMode = "choice" }
                    }
                }
                Text("Front")
                TextField("", text: $editStem)
                if edit?.type == "single_choice" && editMode == "text" {
                    Text("Back")
                    TextField("", text: Binding(
                        get: { editOptions.first(where: { editCorrect.contains($0.0) })?.1 ?? "" },
                        set: { value in
                            if let id = editCorrect.first, let index = editOptions.firstIndex(where: { $0.0 == id }) {
                                editOptions[index].1 = value
                            }
                        }
                    ))
                } else if edit?.type == "true_false" {
                    HStack {
                        ForEach(editOptions.indices, id: \.self) { index in
                            Button(editOptions[index].1 + (editCorrect.contains(editOptions[index].0) ? " ✓" : "")) {
                                editCorrect = [editOptions[index].0]
                            }
                        }
                    }
                } else {
                    ForEach(editOptions.indices, id: \.self) { index in
                        HStack {
                            Button("−") {
                                guard editOptions.count > 2 else { return }
                                let id = editOptions[index].0
                                editOptions.remove(at: index)
                                editCorrect.removeAll { $0 == id }
                            }.disabled(editOptions.count <= 2)
                            TextField("", text: Binding(
                                get: { editOptions.indices.contains(index) ? editOptions[index].1 : "" },
                                set: { if editOptions.indices.contains(index) { editOptions[index].1 = $0 } }
                            ))
                            if edit?.type != "multiple_choice" && editOptions.indices.contains(index) && editCorrect.contains(editOptions[index].0) { Text("✓") }
                            if edit?.type == "multiple_choice" && editOptions.indices.contains(index) {
                                Text(editCorrect.contains(editOptions[index].0) ? "Does apply" : "Doesn't apply")
                            }
                        }
                    }
                    let canAdd = !editStem.isEmpty && editOptions.allSatisfy { !$0.1.isEmpty }
                    Button("Add option") { editOptions.append(("opt_" + String(editOptions.count + 1), "")) }.disabled(!canAdd)
                }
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
                    Button("Study") { onOpenCourse("") }
                    Button("分享") { ShareFlowCenter.shared.openPackShare(SharePackRequest(title: packTitle, sheets: "", packId: packId)) }
                    Button("更多") { confirmDeleteNote = true }
                }
                Text(noteText)
                if recordState == "idle" {
                    Button("麦克风") {
                        switch AVAudioSession.sharedInstance().recordPermission {
                        case .granted:
                            if NoteRecorder.shared.start() { recordState = "recording" }
                        case .denied:
                            micDenied = true
                            micAsk = true
                        default:
                            micDenied = false
                            micAsk = true
                        }
                    }
                } else {
                    HStack {
                        if recordState == "paused" {
                            Button("麦克风") { NoteRecorder.shared.resume(); recordState = "recording" }
                            Button("删除") { NoteRecorder.shared.discard(); recordState = "idle" }.foregroundStyle(.red)
                        } else {
                            Button("暂停") { NoteRecorder.shared.pause(); recordState = "paused" }
                        }
                        Spacer()
                        Button("Generate notes") { generateNotes() }
                            .disabled(recordState != "paused")
                            .foregroundStyle(recordState == "paused" ? Color.black : Color.gray)
                    }.frame(height: 108).padding(12).background(Color(red: 15/255, green: 23/255, blue: 42/255)).clipShape(RoundedRectangle(cornerRadius: 28))
                }
                Button("AI 润色") { polish() }
            } else if screen == "pick-parent" {
                Button("返回") { screen = "subdeck" }
                Text("Select deck")
                if deckPickFailed { Text("加载失败") }
                else {
                    ForEach(decks) { deck in
                        Button((deck.parent.isEmpty ? "" : "子 ") + deck.title) {
                            parentId = deck.id
                            parentTitle = deck.title
                            screen = "subdeck"
                        }
                    }
                }
            } else if screen == "subdeck" {
                Button("返回") { screen = "home" }
                Text("Add subdeck").font(.system(size: 17, weight: .semibold)).foregroundStyle(Color(red: 18/255, green: 23/255, blue: 38/255))
                Text("Deck name").foregroundStyle(Color(red: 115/255, green: 122/255, blue: 140/255))
                TextField("E.g. Enzymes", text: $subdeckName)
                ForEach(extraNames.indices, id: \.self) { index in
                    TextField("E.g. Enzymes", text: Binding(get: { extraNames.indices.contains(index) ? extraNames[index] : "" }, set: { if extraNames.indices.contains(index) { extraNames[index] = $0 } }))
                }
                let anotherOn = !subdeckName.trimmingCharacters(in: .whitespaces).isEmpty && extraNames.allSatisfy { !$0.trimmingCharacters(in: .whitespaces).isEmpty }
                Button("Add another") { extraNames.append("") }.disabled(!anotherOn)
                Button("In: \(parentTitle.isEmpty ? packTitle : parentTitle)") {
                    screen = "pick-parent"
                    Task {
                        let res = await MaterialsLibraryRemote.request("GET", "/v1/knowledge/catalog/mine", token: accessToken)
                        if (200..<300).contains(res.0) {
                            decks = LibraryParse.decks(res.1)
                            deckPickFailed = false
                        } else {
                            decks = []
                            deckPickFailed = true
                        }
                    }
                }
                .foregroundStyle(Color(red: 115/255, green: 122/255, blue: 140/255))
                Button("Add deck") { addSubdeck() }.disabled(subdeckName.trimmingCharacters(in: .whitespaces).isEmpty || extraNames.contains(where: { $0.trimmingCharacters(in: .whitespaces).isEmpty }))
            } else {
                if loadFailed && empty {
                    Text("加载失败")
                } else if !empty {
                    Button { ShareFlowCenter.shared.openPackShare(SharePackRequest(title: packTitle, sheets: "", packId: packId)) } label: {
                        VStack(alignment: .leading, spacing: 4) { Text("Share deck → earn coins").font(.system(size: 16, weight: .bold)).foregroundStyle(Color(red: 13/255, green: 18/255, blue: 31/255)); Text("+250 coins per save").font(.system(size: 14, weight: .medium)).foregroundStyle(Color(red: 70/255, green: 78/255, blue: 92/255)) }.frame(maxWidth: .infinity, alignment: .leading).frame(height: 83).padding(.horizontal, 18).background(Color(red: 179/255, green: 179/255, blue: 179/255)).clipShape(RoundedRectangle(cornerRadius: 22))
                    }
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack {
                            shortcut("Add import") { importStart = "import"; importOpen = true }
                            shortcut("Add notes") { importStart = "notes"; importOpen = true }
                            shortcut("Add a lesson") { openLesson(hasCourse: !lessons.isEmpty) }
                            shortcut("Add a subdeck") { screen = "subdeck" }
                        }
                    }
                } else {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack {
                            shortcut("Add import") { importStart = "import"; importOpen = true }
                            shortcut("Add PDF") { importStart = "pdf"; importOpen = true }
                            shortcut("Add notes") { importStart = "notes"; importOpen = true }
                            shortcut("Add a lesson") { openLesson(hasCourse: false) }
                        }
                    }
                }
                if !starred.isEmpty {
                    Button("Study starred cards") { onStudy() }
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
                        Button(item.filename?.isEmpty == false ? item.filename! : item.content_type) { importStart = "import"; importOpen = true }
                    }
                }
                if !lessons.isEmpty {
                    Text("Lessons (\(lessons.count))")
                    ForEach(lessons) { lesson in Button(lesson.title.isEmpty ? "未命名" : lesson.title) { onOpenCourse(lesson.nodeId) } }
                }
                if !subdecks.isEmpty {
                    HStack { Text("Subdecks"); Spacer(); Button("+") { screen = "subdeck" } }
                    ForEach(subdecks) { deck in
                        HStack {
                            Button(deck.title) { onOpenPack(deck.id) }
                            Spacer()
                            Button("更多") { menuDeck = deck }
                        }
                    }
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
                }.frame(height: 108).padding(12).background(Color(red: 15/255, green: 23/255, blue: 42/255)).clipShape(RoundedRectangle(cornerRadius: 28))
            }
            if let deck = menuDeck {
                VStack(alignment: .leading) {
                    Button("编辑") { deckEdit = deck; deckEditName = deck.title; menuDeck = nil }
                    Button("分享") { menuDeck = nil; ShareFlowCenter.shared.openPackShare(SharePackRequest(title: deck.title, sheets: "", packId: deck.id)) }
                    Button("移动") { deckMove = deck; menuDeck = nil; loadDecks() }
                    Button("复制") {
                        menuDeck = nil
                        Task {
                            let res = await MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs/\(deck.id)/copies", token: accessToken, body: [:])
                            if (200..<300).contains(res.0) { await reload() }
                        }
                    }
                    Button("归档") {
                        menuDeck = nil
                        Task {
                            let res = await MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs/\(deck.id)/archive", token: accessToken, body: [:])
                            if (200..<300).contains(res.0) { await reload() }
                        }
                    }
                    Button("关闭") { menuDeck = nil }
                }.frame(height: 108).padding(12).background(Color(red: 15/255, green: 23/255, blue: 42/255)).clipShape(RoundedRectangle(cornerRadius: 28))
            }
            if let deck = deckEdit {
                VStack(alignment: .leading) {
                    TextField("Deck name", text: $deckEditName)
                    Button("保存") {
                        Task {
                            let res = await MaterialsLibraryRemote.request("PATCH", "/v1/knowledge/packs/\(deck.id)", token: accessToken, body: ["title": deckEditName.trimmingCharacters(in: .whitespaces)])
                            if (200..<300).contains(res.0) { deckEdit = nil; await reload() }
                        }
                    }
                    Button("关闭") { deckEdit = nil }
                }.frame(height: 108).padding(12).background(Color(red: 15/255, green: 23/255, blue: 42/255)).clipShape(RoundedRectangle(cornerRadius: 28))
            }
            if let deck = deckMove {
                VStack(alignment: .leading) {
                    Text("移动")
                    ForEach(decks.filter { $0.id != deck.id }) { target in
                        Button((target.parent.isEmpty ? "" : "子 ") + target.title) {
                            Task {
                                let res = await MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs/\(deck.id)/moves", token: accessToken, body: ["target_pack_id": target.id])
                                if (200..<300).contains(res.0) { deckMove = nil; await reload() }
                            }
                        }
                    }
                    Button("关闭") { deckMove = nil }
                }.frame(height: 108).padding(12).background(Color(red: 15/255, green: 23/255, blue: 42/255)).clipShape(RoundedRectangle(cornerRadius: 28))
            }
            if importOpen {
                MaterialsImportFlow(
                    accessToken: accessToken,
                    packId: packId,
                    packTitle: packTitle,
                    start: importStart,
                    decks: decks,
                    onNewSubdeck: { importOpen = false; subdeckReturn = true; screen = "subdeck" },
                    onClose: { importOpen = false; ImportDraft.sources = []; ImportDraft.resumeSave = false },
                    onSubmitted: { importOpen = false; Task { await reload() } }
                )
                .task { loadDecks() }
            }
        }
        .padding(.horizontal, 16)
        .padding(.top, 16)
        .task(id: packId) { await reload() }
        .onDisappear { ImportResultCenter.shared.leftPage = true }
        .overlay {
            if confirmExitEdit {
                PublicConfirmDialog(title: "", message: "退出后，已修改内容不会保留", topLabel: "依然退出", bottomLabel: "返回修改", onTop: { confirmExitEdit = false; screen = "home" }, onBottom: { confirmExitEdit = false }, onDismiss: { confirmExitEdit = false }, scale: scale)
            }
            if confirmDeleteNote {
                PublicConfirmDialog(title: "", message: "删除笔记后，不可恢复", topLabel: "返回", bottomLabel: "确认删除", onTop: { confirmDeleteNote = false }, onBottom: { confirmDeleteNote = false; deleteNote() }, onDismiss: { confirmDeleteNote = false }, scale: scale)
            }
            if micAsk && !micDenied {
                PublicConfirmDialog(title: "", message: "Qlutch 需要使用麦克风来录制音频。", topLabel: "继续", bottomLabel: "暂不", onTop: {
                    micAsk = false
                    AVAudioSession.sharedInstance().requestRecordPermission { granted in
                        DispatchQueue.main.async {
                            if granted && NoteRecorder.shared.start() { recordState = "recording" }
                        }
                    }
                }, onBottom: { micAsk = false }, onDismiss: { micAsk = false }, scale: scale)
            }
            if micAsk && micDenied {
                PublicConfirmDialog(title: "", message: "需要麦克风权限才能录音。可以到系统设置里打开。", topLabel: "去设置打开", bottomLabel: "暂不", onTop: {
                    micAsk = false
                    if let url = URL(string: UIApplication.openSettingsURLString) { UIApplication.shared.open(url) }
                }, onBottom: { micAsk = false }, onDismiss: { micAsk = false }, scale: scale)
            }
        }
    }

    private func shortcut(_ label: String, action: @escaping () -> Void) -> some View {
        Button(action: action) { Text(label).font(.system(size: 15, weight: .semibold)).foregroundStyle(Color(red: 15/255, green: 23/255, blue: 42/255)).frame(width: 157, height: 125).background(Color.white).clipShape(RoundedRectangle(cornerRadius: 22)) }
    }

    private func cardRow(_ card: LibraryCard) -> some View {
        HStack {
            Text(card.title)
            Spacer()
            Button("更多") { menuCard = card }
        }.padding(16).background(Color.white).overlay(RoundedRectangle(cornerRadius: 16).stroke(Color(red: 226/255, green: 229/255, blue: 236/255), lineWidth: 1)).clipShape(RoundedRectangle(cornerRadius: 16))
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
            editOptions = detail.options
            editCorrect = detail.correct
            editMode = "text"
            screen = "edit"
        }
    }

    private func saveEdit() {
        guard let edit else { return }
        Task {
            let options = editOptions.map { ["option_id": $0.0, "text": $0.1] }
            let body: [String: Any] = ["card_type": edit.type, "stem": editStem, "options": options, "correct_option_ids": editCorrect]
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
            let res = await MaterialsLibraryRemote.request("GET", "/v1/knowledge/deck-targets", token: accessToken)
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


    private func generateNotes() {
        guard let noteId = note?.material_id else { return }
        NoteRecorder.shared.stop()
        guard let file = NoteRecorder.shared.file else { return }
        Task {
            guard let recId = await uploadRecordingFile(token: accessToken, packId: packId, file: file) else {
                TopToastCenter.shared.show(message: "生成笔记失败，请重试", kind: .error)
                return
            }
            let res = await MaterialsLibraryRemote.request("POST", "/v1/knowledge/materials/\(noteId)/recording-summaries", token: accessToken, body: ["recording_material_id": recId])
            guard (200..<300).contains(res.0), let obj = try? JSONSerialization.jsonObject(with: Data(res.1.utf8)) as? [String: Any], let text = obj["text"] as? String, !text.isEmpty else {
                TopToastCenter.shared.show(message: "生成笔记失败，请重试", kind: .error)
                return
            }
            noteText = text
            recordState = "idle"
            NoteRecorder.shared.discard()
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
            let body: [String: Any] = ["title": subdeckName.trimmingCharacters(in: .whitespaces), "parent_pack_id": parentId.isEmpty ? packId : parentId]
            let res = await MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs", token: accessToken, body: body)
            if (200..<300).contains(res.0) {
                var extraOk = true
                let parent = parentId.isEmpty ? packId : parentId
                for name in extraNames {
                    let extra = await MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs", token: accessToken, body: ["title": name.trimmingCharacters(in: .whitespaces), "parent_pack_id": parent])
                    if !(200..<300).contains(extra.0) { extraOk = false }
                }
                if !extraOk {
                    await reload()
                    return
                }
                let created = ((try? JSONSerialization.jsonObject(with: Data(res.1.utf8)) as? [String: Any])?["pack_id"] as? String) ?? ""
                let createdTitle = subdeckName.trimmingCharacters(in: .whitespaces)
                subdeckName = ""
                screen = "home"
                await reload()
                if subdeckReturn {
                    subdeckReturn = false
                    if !created.isEmpty {
                        ImportDraft.targetId = created
                        ImportDraft.targetTitle = createdTitle
                    }
                    ImportDraft.resumeSave = true
                    importStart = "import"
                    importOpen = true
                }
            }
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

extension Notification.Name {
    static let qlutchOpenMaterialsPack = Notification.Name("qlutch.open.materials.pack")
}
