import SwiftUI
import PDFKit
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
    var onCardsListOpen: (Bool) -> Void = { _ in }
    var onNoteDetailOpen: (Bool) -> Void = { _ in }
    @ObservedObject var footer: NoteFooterBridge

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
    @State private var noteMenu = false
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
    private var recordState: String {
        get { footer.recordState }
        nonmutating set { footer.recordState = newValue }
    }
    private var recordSeconds: Int {
        get { footer.recordSeconds }
        nonmutating set { footer.recordSeconds = newValue }
    }
    @State private var micDenied = false
    @State private var paste = false
    @State private var pasteText = ""
    @State private var subdeckName = ""
    @State private var subdeckColour = 0
    @State private var extraNames: [String] = []
    @State private var parentId = ""
    @State private var parentTitle = ""
    @State private var deckPickFailed = false
    @State private var micAsk = false
    @State private var answers: [String: String] = [:]
    @State private var noteBodies: [String: String] = [:]
    @State private var deckQuery = ""
    @State private var pageScreen = "home"
    @State private var firstLoadPending = true

    @State private var practiceCardTotal = 0
    @State private var liveCards: [(String, String)] = []
    @State private var liveNotes: [KnowledgeMaterialItem] = []
    @State private var liveImports: [KnowledgeMaterialItem] = []

    private var cardPairs: [(String, String)] { liveCards }

    private var noteItems: [KnowledgeMaterialItem] { liveNotes }
    private var importItems: [KnowledgeMaterialItem] { liveImports }

    private var cardMenuRows: [(String, String?)] {
        guard let card = menuCard else { return [] }
        return [(card.starred ? "取消收藏" : "收藏", card.starred ? "card-star-filled" : "card-star-outline"), ("编辑", "card-edit"), ("分享", "card-share"), ("移动", "card-move"), ("删除", "card-delete")]
    }

    private var cardItems: [LibraryCard] {
        cardPairs.reversed().map { LibraryCard(id: $0.0, title: $0.1.isEmpty ? "未命名" : $0.1, starred: false) }
    }

    var body: some View {
        let items = cardPairs.reversed().map { card in
            LibraryCard(id: card.0, title: card.1.isEmpty ? "未命名" : card.1, starred: starred.contains(where: { $0.id == card.0 }))
        }
        let empty = items.isEmpty && noteItems.isEmpty && importItems.isEmpty && lessons.isEmpty && subdecks.isEmpty && starred.isEmpty

        VStack(alignment: .leading, spacing: bridgePx(12, scale)) {
            if firstLoadPending {
                MaterialsLibrarySkeleton(scale: scale)
            } else if loadFailed && empty {
                Text("加载失败").font(.system(size: bridgePx(14, scale))).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
            }
            if !firstLoadPending && (screen == "delete" || screen == "move") {
                ForEach(items) { card in
                    BridgeCardFace(question: card.title, answer: answers[card.id], scale: scale, selected: selected.contains(card.id), onToggle: {
                        if selected.contains(card.id) { selected.remove(card.id) } else { selected.insert(card.id) }
                    })
                }
            } else if !firstLoadPending && pageScreen == "cards" {
                HStack(spacing: bridgePx(8, scale)) {
                    BridgeCircleButton(scale: scale, icon: "back", size: 46, elevated: false) { screen = "home" }
                    Text("题卡").font(.system(size: bridgePx(25, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 8/255, green: 16/255, blue: 36/255)))
                    Spacer()
                }
                .padding(.top, 8)
                HStack(spacing: bridgePx(10, scale)) {
                    BridgeArt(name: "search").frame(width: bridgePx(22, scale), height: bridgePx(22, scale))
                    TextField("搜索题卡…", text: $query).font(.system(size: bridgePx(16, scale))).foregroundStyle(QlutchDarkTheme.ink(Color(red: 8/255, green: 16/255, blue: 36/255)))
                }
                .padding(.horizontal, bridgePx(16, scale))
                .frame(height: bridgePx(50, scale))
                .bridgeCard(scale, radius: 25)
                HStack {
                    Text("题卡 (\(practiceCardTotal > 0 ? practiceCardTotal : items.count))").font(.system(size: bridgePx(16, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 16/255, green: 22/255, blue: 40/255)))
                    Spacer()
                    BridgeArt(name: "sort").frame(width: bridgePx(18, scale), height: bridgePx(18, scale))
                }
                ForEach(items.filter { query.isEmpty || $0.title.contains(query) }) { card in
                    BridgeCardFace(question: card.title, answer: answers[card.id], scale: scale, onMore: { menuCard = card }, menuExpanded: menuCard?.id == card.id, onDismissMenu: { menuCard = nil }, menuRows: menuCard?.id == card.id ? cardMenuRows : [], onMenuPick: { index in openCardMenu(card, index) })
                }
            } else if pageScreen == "note" {
                HStack {
                    BridgeCircleButton(scale: scale, icon: "back", elevated: false) { screen = "home"; note = nil; onNoteDetailOpen(false) }
                    Spacer()
                    BridgeCircleButton(scale: scale, icon: "share-arrow") { ShareFlowCenter.shared.openPackShare(SharePackRequest(title: packTitle, sheets: "", packId: packId, materialsClose: true)) }
                    ZStack(alignment: .topTrailing) {
                        BridgeCircleButton(scale: scale, icon: "more", elevated: false) { noteMenu = true }
                        if noteMenu {
                            BridgeMenu(scale: scale, rows: [("删除", "trash")]) { _ in
                                noteMenu = false
                                confirmDeleteNote = true
                            }
                            .offset(y: bridgePx(50, scale))
                        }
                    }
                }
                Text(note?.filename?.isEmpty == false ? note!.filename! : packTitle).font(.system(size: bridgePx(25, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 4/255, green: 10/255, blue: 27/255)))
                Text(noteText).font(.system(size: bridgePx(16, scale), weight: .medium)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 6/255, green: 10/255, blue: 22/255)))
            } else if !firstLoadPending {
                if loadFailed && empty {
                    Text("加载失败").foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                } else if !empty {
                    BridgeShareCard(scale: scale) { ShareFlowCenter.shared.openPackShare(SharePackRequest(title: packTitle, sheets: "", packId: packId, materialsClose: true)) }
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: bridgePx(8, scale)) {
                            BridgeShortcut(label: "添加导入", art: "ill-import", scale: scale, width: 161, height: 126) { importStart = "import"; importOpen = true }
                            BridgeShortcut(label: "添加笔记", art: "ill-notes", scale: scale, width: 161, height: 126) { importStart = "notes"; importOpen = true }
                            BridgeShortcut(label: "添加课程", art: "ill-lesson", scale: scale, width: 161, height: 126) { openLesson(hasCourse: !lessons.isEmpty) }
                            BridgeShortcut(label: "添加子卡组", art: nil, scale: scale, width: 161, height: 126) { screen = "subdeck" }
                        }
                    }
                } else {
                    VStack(spacing: bridgePx(17, scale)) {
                        HStack(spacing: bridgePx(14, scale)) {
                            BridgeShortcut(label: "添加导入", art: "ill-import-empty", scale: scale, width: 173, height: 138) { importStart = "import"; importOpen = true }
                            BridgeShortcut(label: "添加 PDF", art: "ill-pdf", scale: scale, width: 173, height: 138) { importStart = "pdf"; importOpen = true }
                        }
                        HStack(spacing: bridgePx(14, scale)) {
                            BridgeShortcut(label: "添加笔记", art: "ill-notes-empty", scale: scale, width: 173, height: 138) { importStart = "notes"; importOpen = true }
                            BridgeShortcut(label: "添加课程", art: "ill-lesson", scale: scale, width: 173, height: 138) { openLesson(hasCourse: false) }
                        }
                    }
                }
                if !empty {
                    if !subdecks.isEmpty {
                        HStack {
                            Text("子卡组 (\(subdecks.count))").font(.system(size: bridgePx(16, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                            Spacer()
                            Button { screen = "subdeck" } label: { BridgeArt(name: "plus").frame(width: bridgePx(18, scale), height: bridgePx(18, scale)) }
                        }
                        ForEach(subdecks) { deck in
                            HStack(spacing: bridgePx(12, scale)) {
                                BridgeArt(name: "subdeck-cap").frame(width: bridgePx(20, scale), height: bridgePx(28, scale))
                                Button(deck.title) { onOpenPack(deck.id) }.font(.system(size: bridgePx(16, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.black))
                                Spacer()
                                Button { menuDeck = deck } label: { BridgeArt(name: "more").frame(width: bridgePx(18, scale), height: bridgePx(18, scale)) }
                            }
                            .padding(.horizontal, bridgePx(14, scale))
                            .frame(height: bridgePx(55, scale))
                            .bridgeCard(scale, radius: 22)
                        }
                    }
                    if !starred.isEmpty {
                        HStack(spacing: bridgePx(6, scale)) {
                            BridgeTitleFilledStar(scale: scale)
                            Text("收藏题卡 (\(starred.count))").font(.system(size: bridgePx(16, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                        }
                        ForEach(starred) { card in BridgeCardFace(question: card.title, answer: answers[card.id], scale: scale, onMore: { menuCard = card }, menuExpanded: menuCard?.id == card.id, onDismissMenu: { menuCard = nil }, menuRows: menuCard?.id == card.id ? cardMenuRows : [], onMenuPick: { index in openCardMenu(card, index) }) }
                        Button { onStudy() } label: {
                            HStack(spacing: bridgePx(8, scale)) {
                                BridgeArt(name: "gamepad").frame(width: bridgePx(26, scale), height: bridgePx(18, scale))
                                Text("学习收藏题卡").font(.system(size: bridgePx(16, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.black))
                            }
                            .frame(maxWidth: .infinity).frame(height: bridgePx(50, scale))
                            .bridgeCard(scale, radius: 25)
                        }.buttonStyle(.plain)
                    }
                    if !items.isEmpty {
                        Text("题卡 (\(practiceCardTotal > 0 ? practiceCardTotal : items.count))").font(.system(size: bridgePx(16, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                        ForEach(Array(items.prefix(3))) { card in BridgeCardFace(question: card.title, answer: answers[card.id], scale: scale, onMore: { menuCard = card }, menuExpanded: menuCard?.id == card.id, onDismissMenu: { menuCard = nil }, menuRows: menuCard?.id == card.id ? cardMenuRows : [], onMenuPick: { index in openCardMenu(card, index) }) }
                        if items.count > 3 {
                            Button { screen = "cards" } label: {
                                Text("查看全部").font(.system(size: bridgePx(14, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.black))
                                    .padding(.horizontal, bridgePx(22, scale))
                                    .frame(height: bridgePx(40, scale))
                                    .bridgeCard(scale, radius: 20)
                            }.buttonStyle(.plain).frame(maxWidth: .infinity)
                        }
                    }
                    if !noteItems.isEmpty {
                        Text("笔记 (\(noteItems.count))").font(.system(size: bridgePx(16, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: bridgePx(8, scale)) {
                                ForEach(noteItems, id: \.material_id) { item in
                                    Button { openNote(item) } label: {
                                        VStack(alignment: .leading, spacing: bridgePx(8, scale)) {
                                            Text(item.filename?.isEmpty == false ? item.filename! : "未命名").font(.system(size: bridgePx(16, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.black)).lineLimit(2)
                                            Text(noteBodies[item.material_id] ?? "").font(.system(size: bridgePx(12, scale))).foregroundStyle(QlutchDarkTheme.muted(Color(red: 79/255, green: 96/255, blue: 119/255))).lineLimit(4)
                                            Spacer()
                                        }
                                        .padding(bridgePx(13, scale))
                                        .frame(width: bridgePx(234, scale), height: bridgePx(168, scale), alignment: .topLeading)
                                        .bridgeCard(scale, radius: 22)
                                    }.buttonStyle(.plain)
                                }
                            }
                        }
                    }
                    if !importItems.isEmpty {
                        Text("导入 (\(importItems.count))").font(.system(size: bridgePx(16, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: bridgePx(9, scale)) {
                                ForEach(importItems, id: \.material_id) { item in
                                    Button { importStart = "import"; importOpen = true } label: {
                                        VStack(alignment: .leading, spacing: bridgePx(10, scale)) {
                                            ImportThumbView(item: item, accessToken: accessToken, scale: scale)
                                            Text(item.filename?.isEmpty == false ? item.filename! : item.content_type).font(.system(size: bridgePx(16, scale))).foregroundStyle(QlutchDarkTheme.ink(Color(red: 31/255, green: 36/255, blue: 46/255))).lineLimit(1)
                                        }
                                        .padding(bridgePx(12, scale))
                                        .frame(width: bridgePx(233, scale), height: bridgePx(175, scale), alignment: .topLeading)
                                        .bridgeCard(scale, radius: 22)
                                    }.buttonStyle(.plain)
                                }
                            }
                        }
                    }
                    if !lessons.isEmpty {
                        Text("课程 (\(lessons.count))").font(.system(size: bridgePx(16, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: bridgePx(9, scale)) {
                                ForEach(lessons) { lesson in
                                    Button { onOpenCourse(lesson.nodeId) } label: {
                                        VStack(alignment: .leading, spacing: bridgePx(10, scale)) {
                                            BridgeArt(name: "lesson-cover").frame(maxWidth: .infinity).frame(height: bridgePx(118, scale)).clipShape(RoundedRectangle(cornerRadius: bridgePx(16, scale)))
                                            Text(lesson.title.isEmpty ? "未命名" : lesson.title).font(.system(size: bridgePx(16, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.black)).lineLimit(2)
                                        }
                                        .padding(bridgePx(12, scale))
                                        .frame(width: bridgePx(233, scale), height: bridgePx(206, scale), alignment: .topLeading)
                                        .bridgeCard(scale, radius: 22)
                                    }.buttonStyle(.plain)
                                }
                            }
                        }
                    }
                }
            }

            if let deck = menuDeck {
                HStack {
                    Spacer()
                    PublicPackActionMenu(scale: scale) { action in
                        switch action {
                        case .edit: deckEdit = deck; deckEditName = deck.title; menuDeck = nil
                        case .share: menuDeck = nil; ShareFlowCenter.shared.openPackShare(SharePackRequest(title: deck.title, sheets: "", packId: deck.id, materialsClose: true))
                        case .move: deckMove = deck; menuDeck = nil; loadDecks()
                        case .duplicate:
                            menuDeck = nil
                            Task {
                                let res = await MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs/\(deck.id)/copies", token: accessToken, body: [:])
                                if (200..<300).contains(res.0) { await reload() }
                            }
                        case .archive:
                            menuDeck = nil
                            Task {
                                let res = await MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs/\(deck.id)/archive", token: accessToken, body: [:])
                                if (200..<300).contains(res.0) { await reload() }
                            }
                        }
                    }
                }
            }
        }
        .padding(.horizontal, 16)
        .padding(.top, 16)
        .task(id: packId) { await reload() }
        .onAppear { Task { await reload() } }
        .onReceive(Timer.publish(every: 1, on: .main, in: .common).autoconnect()) { _ in
            if recordState == "recording" { recordSeconds += 1 }
        }
        .onDisappear { ImportResultCenter.shared.leftPage = true }
        .fullScreenCover(isPresented: Binding(
            get: { ["edit", "move-target", "pick-parent", "subdeck"].contains(screen) || importOpen || deckEdit != nil || deckMove != nil },
            set: { _ in }
        )) {
            let sheetTop: CGFloat = screen == "edit" ? 134 : ((screen == "delete" || screen == "move" || importOpen) ? 0 : 40)
            ZStack(alignment: .bottom) {
                Color.black.opacity(0.28).ignoresSafeArea()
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
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .ignoresSafeArea(.container)
                    .task { loadDecks() }
                } else {
                ScrollView {
                    VStack(alignment: .leading, spacing: bridgePx(12, scale)) {
            if screen == "edit" {
                let dirty = edit != nil && (editStem != edit?.stem || editOptions.map(\.1) != edit?.options.map(\.1) || editCorrect != edit?.correct) && !editStem.isEmpty && editOptions.allSatisfy { !$0.1.isEmpty }
                VStack(alignment: .leading, spacing: bridgePx(14, scale)) {
                    HStack {
                        BridgeCircleButton(scale: scale, icon: "back", size: 46, elevated: false) {
                            let changed = edit != nil && (editStem != edit?.stem || editOptions.map(\.1) != edit?.options.map(\.1) || editCorrect != edit?.correct)
                            if changed { confirmExitEdit = true } else { screen = "home" }
                        }
                        Text("编辑题卡").font(.system(size: bridgePx(16, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.primary)).frame(maxWidth: .infinity)
                        Button { saveEdit() } label: {
                            BridgeArt(name: "check").frame(width: bridgePx(18, scale), height: bridgePx(18, scale)).frame(width: bridgePx(40, scale), height: bridgePx(40, scale)).background(QlutchDarkTheme.surface(Color.white)).clipShape(Circle())
                        }.disabled(!dirty).opacity(dirty ? 1 : 0.4)
                    }
                    if edit?.type == "single_choice" {
                        HStack(spacing: 0) {
                            ForEach(["text", "choice"], id: \.self) { mode in
                                Button { editMode = mode } label: {
                                    Text(mode == "text" ? "文本题" : "选择题")
                                        .font(.system(size: bridgePx(14, scale), weight: editMode == mode ? .semibold : .regular))
                                        .foregroundStyle(editMode == mode ? QlutchDarkTheme.ink(Color(red: 22/255, green: 30/255, blue: 46/255)) : Color(red: 115/255, green: 128/255, blue: 148/255))
                                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                                        .background(editMode == mode ? QlutchDarkTheme.surface(Color.white) : Color.clear)
                                        .clipShape(RoundedRectangle(cornerRadius: bridgePx(20, scale)))
                                }.buttonStyle(.plain)
                            }
                        }
                        .padding(bridgePx(5, scale))
                        .frame(height: bridgePx(50, scale))
                        .background(QlutchDarkTheme.surface(Color(red: 241/255, green: 244/255, blue: 249/255)))
                        .clipShape(RoundedRectangle(cornerRadius: bridgePx(25, scale)))
                    }
                    Text("正面").font(.system(size: bridgePx(13, scale), weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 15/255, green: 32/255, blue: 52/255)))
                    TextField("", text: $editStem).font(.system(size: bridgePx(16, scale), weight: .medium)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 15/255, green: 32/255, blue: 52/255)))
                    Rectangle().fill(QlutchDarkTheme.border(Color(red: 232/255, green: 235/255, blue: 239/255))).frame(height: 1)
                    Text("背面").font(.system(size: bridgePx(13, scale), weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 15/255, green: 32/255, blue: 52/255)))
                    if edit?.type == "single_choice" && editMode == "text" {
                        TextField("", text: Binding(
                            get: { editOptions.first(where: { editCorrect.contains($0.0) })?.1 ?? "" },
                            set: { value in
                                if let id = editCorrect.first, let index = editOptions.firstIndex(where: { $0.0 == id }) {
                                    editOptions[index].1 = value
                                }
                            }
                        )).font(.system(size: bridgePx(16, scale), weight: .medium)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 15/255, green: 32/255, blue: 52/255)))
                    } else if edit?.type == "true_false" {
                        HStack(spacing: 0) {
                            ForEach(editOptions.indices, id: \.self) { index in
                                let on = editCorrect.contains(editOptions[index].0)
                                Button(editOptions[index].1) { editCorrect = [editOptions[index].0] }
                                    .font(.system(size: bridgePx(16, scale), weight: on ? .semibold : .medium))
                                    .foregroundStyle(on ? Color(red: 41/255, green: 89/255, blue: 214/255) : QlutchDarkTheme.muted(Color(red: 89/255, green: 102/255, blue: 122/255)))
                                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                                    .background(on ? Color(red: 219/255, green: 232/255, blue: 252/255) : Color.clear)
                                    .clipShape(RoundedRectangle(cornerRadius: bridgePx(10, scale)))
                            }
                        }
                        .padding(2)
                        .frame(height: bridgePx(48, scale))
                        .overlay(RoundedRectangle(cornerRadius: bridgePx(12, scale)).stroke(QlutchDarkTheme.border(Color(red: 224/255, green: 229/255, blue: 240/255)), lineWidth: 1))
                    } else {
                        if edit?.type == "multiple_choice" {
                            Text("适用 (\(editOptions.filter { editCorrect.contains($0.0) }.count))").foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                                .font(.system(size: bridgePx(14, scale), weight: .semibold))
                                .padding(.horizontal, bridgePx(16, scale)).padding(.vertical, bridgePx(6, scale))
                                .background(QlutchDarkTheme.surface(Color(red: 237/255, green: 240/255, blue: 247/255)))
                                .clipShape(RoundedRectangle(cornerRadius: bridgePx(16, scale)))
                                .frame(maxWidth: .infinity)
                        } else if edit?.type == "single_choice" {
                            Text("\(editOptions.count) 个选项").foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                                .font(.system(size: bridgePx(14, scale), weight: .semibold))
                                .padding(.horizontal, bridgePx(16, scale)).padding(.vertical, bridgePx(6, scale))
                                .background(QlutchDarkTheme.surface(Color(red: 237/255, green: 240/255, blue: 247/255)))
                                .clipShape(RoundedRectangle(cornerRadius: bridgePx(17, scale)))
                                .frame(maxWidth: .infinity)
                        }
                        VStack(spacing: 0) {
                            ForEach(editOptions.indices, id: \.self) { index in
                                let on = editOptions.indices.contains(index) && editCorrect.contains(editOptions[index].0)
                                if edit?.type != "multiple_choice" || on {
                                    HStack {
                                        TextField("", text: Binding(
                                            get: { editOptions.indices.contains(index) ? editOptions[index].1 : "" },
                                            set: { if editOptions.indices.contains(index) { editOptions[index].1 = $0 } }
                                        )).font(.system(size: bridgePx(15, scale))).foregroundStyle(on && edit?.type == "single_choice" ? Color(red: 56/255, green: 122/255, blue: 87/255) : QlutchDarkTheme.ink(Color(red: 46/255, green: 51/255, blue: 66/255)))
                                        if edit?.type == "single_choice" {
                                            if on {
                                                BridgeArt(name: "check-circle").frame(width: bridgePx(22, scale), height: bridgePx(22, scale))
                                            } else {
                                                Button {
                                                    guard editOptions.count > 2, editOptions.indices.contains(index) else { return }
                                                    let id = editOptions[index].0
                                                    editOptions.remove(at: index)
                                                    editCorrect.removeAll { $0 == id }
                                                } label: {
                                                    BridgeArt(name: "minus").frame(width: bridgePx(22, scale), height: bridgePx(22, scale))
                                                }
                                            }
                                        } else {
                                            Button {
                                                guard editOptions.count > 2, editOptions.indices.contains(index) else { return }
                                                let id = editOptions[index].0
                                                editOptions.remove(at: index)
                                                editCorrect.removeAll { $0 == id }
                                            } label: { BridgeArt(name: "minus").frame(width: bridgePx(22, scale), height: bridgePx(22, scale)) }
                                        }
                                    }
                                    .padding(.horizontal, bridgePx(14, scale))
                                    .frame(height: bridgePx(48, scale))
                                    .background(on && edit?.type == "single_choice" ? Color(red: 223/255, green: 246/255, blue: 232/255) : QlutchDarkTheme.surface(Color.white))
                                }
                            }
                        }
                        .overlay(RoundedRectangle(cornerRadius: bridgePx(18, scale)).stroke(QlutchDarkTheme.border(Color(red: 229/255, green: 235/255, blue: 242/255)), lineWidth: 1))
                        .clipShape(RoundedRectangle(cornerRadius: bridgePx(18, scale)))
                        let canAdd = !editStem.isEmpty && editOptions.allSatisfy { !$0.1.isEmpty }
                        Button("添加选项") { editOptions.append(("opt_" + String(editOptions.count + 1), "")) }
                            .font(.system(size: bridgePx(16, scale), weight: .semibold))
                            .foregroundStyle(canAdd ? QlutchDarkTheme.ink(Color(red: 20/255, green: 26/255, blue: 41/255)) : Color(red: 115/255, green: 128/255, blue: 148/255))
                            .frame(maxWidth: .infinity).frame(height: bridgePx(50, scale))
                            .overlay(RoundedRectangle(cornerRadius: bridgePx(25, scale)).stroke(QlutchDarkTheme.border(Color(red: 224/255, green: 229/255, blue: 240/255)), lineWidth: 1))
                            .disabled(!canAdd)
                        if edit?.type == "multiple_choice" {
                            Text("不适用 (\(editOptions.filter { !editCorrect.contains($0.0) }.count))").foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                                .font(.system(size: bridgePx(14, scale), weight: .semibold))
                                .padding(.horizontal, bridgePx(16, scale)).padding(.vertical, bridgePx(6, scale))
                                .background(QlutchDarkTheme.surface(Color(red: 237/255, green: 240/255, blue: 247/255)))
                                .clipShape(RoundedRectangle(cornerRadius: bridgePx(16, scale)))
                                .frame(maxWidth: .infinity)
                            VStack(spacing: 0) {
                                ForEach(editOptions.indices, id: \.self) { index in
                                    if editOptions.indices.contains(index) && !editCorrect.contains(editOptions[index].0) {
                                        HStack {
                                            TextField("", text: Binding(
                                                get: { editOptions.indices.contains(index) ? editOptions[index].1 : "" },
                                                set: { if editOptions.indices.contains(index) { editOptions[index].1 = $0 } }
                                            )).font(.system(size: bridgePx(15, scale))).foregroundStyle(QlutchDarkTheme.ink(Color(red: 46/255, green: 51/255, blue: 66/255)))
                                            Button {
                                                guard editOptions.count > 2 else { return }
                                                editOptions.remove(at: index)
                                            } label: { BridgeArt(name: "minus").frame(width: bridgePx(22, scale), height: bridgePx(22, scale)) }
                                        }
                                        .padding(.horizontal, bridgePx(14, scale))
                                        .frame(height: bridgePx(48, scale))
                                    }
                                }
                            }
                            .overlay(RoundedRectangle(cornerRadius: bridgePx(18, scale)).stroke(QlutchDarkTheme.border(Color(red: 229/255, green: 235/255, blue: 242/255)), lineWidth: 1))
                        }
                    }
                }
                .padding(bridgePx(16, scale))
                .background(QlutchDarkTheme.surface(Color.white))
                .clipShape(UnevenRoundedRectangle(topLeadingRadius: bridgePx(28, scale), topTrailingRadius: bridgePx(28, scale)))
            }
            if screen == "move-target" {
                BridgeSheetHeaderCloseEndCircle(title: "选择卡组", scale: scale, onClose: { screen = "home"; selected = [] })
                Text("正在移动 \(selected.count) 张").font(.system(size: bridgePx(13, scale), weight: .medium)).foregroundStyle(QlutchDarkTheme.muted(Color(red: 92/255, green: 104/255, blue: 120/255))).frame(maxWidth: .infinity, alignment: .center)
                HStack(spacing: bridgePx(11, scale)) {
                    BridgeArt(name: "search-move-target").frame(width: bridgePx(26, scale), height: bridgePx(26, scale))
                    TextField("搜索我的卡组", text: $deckQuery).font(.system(size: bridgePx(16, scale))).foregroundStyle(QlutchDarkTheme.ink(Color(red: 18/255, green: 23/255, blue: 38/255)))
                }
                .padding(EdgeInsets(top: 0, leading: bridgePx(20, scale), bottom: 0, trailing: bridgePx(16, scale)))
                .frame(height: bridgePx(55, scale))
                .background(QlutchDarkTheme.surface(Color.white))
                .overlay(RoundedRectangle(cornerRadius: bridgePx(27.5, scale)).stroke(QlutchDarkTheme.border(Color(red: 236/255, green: 237/255, blue: 240/255)), lineWidth: 1))
                .clipShape(RoundedRectangle(cornerRadius: bridgePx(27.5, scale)))
                .padding(.leading, bridgePx(15, scale))
                .padding(.trailing, bridgePx(16, scale))
                ForEach(decks.filter { $0.id != packId && (deckQuery.isEmpty || $0.title.contains(deckQuery)) }) { deck in
                    Button { move(to: deck.id) } label: {
                        HStack(spacing: bridgePx(16, scale)) {
                            Group {
                                if deck.parent.isEmpty {
                                    RoundedRectangle(cornerRadius: bridgePx(4, scale)).fill(Color(red: 251/255, green: 147/255, blue: 60/255)).frame(width: bridgePx(16, scale), height: bridgePx(16, scale))
                                } else {
                                    Text("子").font(.system(size: bridgePx(13, scale), weight: .bold)).foregroundStyle(Color(red: 63/255, green: 98/255, blue: 18/255))
                                }
                            }
                            Text(deck.title).font(.system(size: bridgePx(16, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 0, green: 0, blue: 6/255)))
                            Spacer()
                        }.frame(height: bridgePx(40, scale))
                        .padding(.leading, bridgePx(24, scale))
                    }.buttonStyle(.plain)
                }
            }
            if screen == "pick-parent" {
                MaterialsSheetHeaderCloseEnd(title: "选择卡组", scale: scale, contentEndInset: 16, onClose: { screen = "subdeck" })
                .padding(.top, bridgePx(19, scale))
                HStack(spacing: bridgePx(12, scale)) {
                    BridgeArt(name: "folder-plus").frame(width: bridgePx(18, scale), height: bridgePx(18, scale))
                    Text("我的卡组").font(.system(size: bridgePx(16, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                }
                if deckPickFailed { Text("加载失败").foregroundStyle(QlutchDarkTheme.ink(Color.primary)) }
                else {
                    ForEach(decks) { deck in
                        Button {
                            parentId = deck.id
                            parentTitle = deck.title
                            screen = "subdeck"
                        } label: {
                            HStack(spacing: bridgePx(16, scale)) {
                                Group {
                                if deck.parent.isEmpty {
                                    RoundedRectangle(cornerRadius: bridgePx(4, scale)).fill(Color(red: 251/255, green: 147/255, blue: 60/255)).frame(width: bridgePx(16, scale), height: bridgePx(16, scale))
                                } else {
                                    Text("子").font(.system(size: bridgePx(13, scale), weight: .bold)).foregroundStyle(Color(red: 63/255, green: 98/255, blue: 18/255))
                                }
                            }
                                Text(deck.title).font(.system(size: bridgePx(16, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.black))
                                Spacer()
                            }.frame(height: bridgePx(40, scale))
                        }.buttonStyle(.plain)
                    }
                }
            }
            if screen == "subdeck" {
                VStack(alignment: .leading, spacing: bridgePx(12, scale)) {
                    MaterialsSheetHeaderCloseEnd(title: "添加子卡组", scale: scale, contentEndInset: -1, contentTopOffset: 7, onClose: { screen = "home" })
                    Button {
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
                    } label: {
                        HStack(spacing: bridgePx(8, scale)) {
                            Text("位于：").font(.system(size: bridgePx(15, scale))).foregroundStyle(QlutchDarkTheme.muted(Color(red: 115/255, green: 122/255, blue: 140/255)))
                            RoundedRectangle(cornerRadius: bridgePx(4, scale)).fill(Color(red: 250/255, green: 148/255, blue: 61/255)).frame(width: bridgePx(16, scale), height: bridgePx(16, scale))
                            Text(parentTitle.isEmpty ? packTitle : parentTitle).font(.system(size: bridgePx(15, scale), weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 18/255, green: 23/255, blue: 38/255))).lineLimit(1)
                            Spacer()
                            BridgeArt(name: "caret-down").frame(width: bridgePx(16, scale), height: bridgePx(16, scale))
                        }
                        .padding(.horizontal, bridgePx(16, scale))
                        .frame(height: bridgePx(40, scale))
                        .overlay(RoundedRectangle(cornerRadius: bridgePx(20, scale)).stroke(QlutchDarkTheme.border(Color(red: 219/255, green: 224/255, blue: 232/255)), lineWidth: 1))
                    }.buttonStyle(.plain)
                    Text("卡组名称").font(.system(size: bridgePx(14, scale), weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 31/255, green: 36/255, blue: 51/255)))
                    TextField("例如：酶", text: $subdeckName)
                        .font(.system(size: bridgePx(16, scale)))
                        .foregroundStyle(QlutchDarkTheme.ink(Color(red: 18/255, green: 23/255, blue: 38/255)))
                        .padding(.horizontal, bridgePx(20, scale))
                        .frame(height: bridgePx(48, scale))
                        .overlay(RoundedRectangle(cornerRadius: bridgePx(24, scale)).stroke(QlutchDarkTheme.border(Color(red: 224/255, green: 227/255, blue: 232/255)), lineWidth: 1))
                    ForEach(extraNames.indices, id: \.self) { index in
                        TextField("例如：酶", text: Binding(get: { extraNames.indices.contains(index) ? extraNames[index] : "" }, set: { if extraNames.indices.contains(index) { extraNames[index] = $0 } }))
                            .foregroundStyle(QlutchDarkTheme.ink(Color(red: 18/255, green: 23/255, blue: 38/255)))
                            .padding(.horizontal, bridgePx(20, scale))
                            .frame(height: bridgePx(48, scale))
                            .overlay(RoundedRectangle(cornerRadius: bridgePx(24, scale)).stroke(QlutchDarkTheme.border(Color(red: 224/255, green: 227/255, blue: 232/255)), lineWidth: 1))
                    }
                    let anotherOn = !subdeckName.trimmingCharacters(in: .whitespaces).isEmpty && extraNames.allSatisfy { !$0.trimmingCharacters(in: .whitespaces).isEmpty }
                    HStack {
                        Spacer()
                        Button { extraNames.append("") } label: {
                            HStack(spacing: bridgePx(4, scale)) {
                                BridgeArt(name: "plus").frame(width: bridgePx(14, scale), height: bridgePx(14, scale))
                                Text("再添加一个").font(.system(size: bridgePx(15, scale), weight: .semibold)).foregroundStyle(anotherOn ? QlutchDarkTheme.muted(Color(red: 98/255, green: 112/255, blue: 136/255)) : Color.gray)
                            }
                        }.disabled(!anotherOn)
                    }
                    Text("颜色").font(.system(size: bridgePx(14, scale), weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: bridgePx(8, scale)) {
                            ForEach(Array([Color(red: 251/255, green: 147/255, blue: 60/255), Color(red: 251/255, green: 191/255, blue: 35/255), Color(red: 163/255, green: 230/255, blue: 54/255), Color(red: 45/255, green: 212/255, blue: 192/255), Color(red: 56/255, green: 189/255, blue: 248/255), Color(red: 129/255, green: 140/255, blue: 248/255), Color(red: 192/255, green: 133/255, blue: 253/255), Color(red: 244/255, green: 114/255, blue: 182/255)].enumerated()), id: \.offset) { index, color in
                                Button { subdeckColour = index } label: {
                                    ZStack {
                                        if subdeckColour == index {
                                            Circle().stroke(color, lineWidth: bridgePx(3, scale)).frame(width: bridgePx(53, scale), height: bridgePx(53, scale))
                                            Circle().stroke(Color.white, lineWidth: bridgePx(3, scale)).frame(width: bridgePx(45, scale), height: bridgePx(45, scale))
                                        }
                                        Circle().fill(color).frame(width: bridgePx(40, scale), height: bridgePx(40, scale))
                                    }
                                    .frame(width: bridgePx(56, scale), height: bridgePx(56, scale))
                                }.buttonStyle(.plain)
                            }
                        }
                    }
                    let canAdd = !subdeckName.trimmingCharacters(in: .whitespaces).isEmpty && !extraNames.contains(where: { $0.trimmingCharacters(in: .whitespaces).isEmpty })
                    BridgePrimaryButton(label: "添加卡组", scale: scale, enabled: canAdd, color: Color(red: 102/255, green: 117/255, blue: 143/255)) { addSubdeck() }
                }
                .padding(bridgePx(16, scale))
                .background(QlutchDarkTheme.surface(Color.white))
                .clipShape(UnevenRoundedRectangle(topLeadingRadius: bridgePx(28, scale), topTrailingRadius: bridgePx(28, scale)))
            }
            if let deck = deckEdit {
                VStack(alignment: .leading, spacing: bridgePx(12, scale)) {
                    BridgeSheetHeader(title: "编辑", scale: scale, onClose: { deckEdit = nil })
                    TextField("卡组名称", text: $deckEditName).font(.system(size: bridgePx(16, scale))).foregroundStyle(QlutchDarkTheme.ink(Color(red: 18/255, green: 23/255, blue: 38/255))).padding(.horizontal, bridgePx(20, scale)).frame(height: bridgePx(48, scale)).overlay(RoundedRectangle(cornerRadius: bridgePx(24, scale)).stroke(QlutchDarkTheme.border(Color(red: 224/255, green: 227/255, blue: 232/255)), lineWidth: 1))
                    Button {
                        Task {
                            let res = await MaterialsLibraryRemote.request("PATCH", "/v1/knowledge/packs/\(deck.id)", token: accessToken, body: ["title": deckEditName.trimmingCharacters(in: .whitespaces)])
                            if (200..<300).contains(res.0) { deckEdit = nil; await reload() }
                        }
                    } label: {
                        Text("保存").font(.system(size: bridgePx(16, scale), weight: .semibold)).foregroundStyle(QlutchDarkTheme.active ? QlutchDarkTheme.ink : .white).frame(maxWidth: .infinity).frame(height: bridgePx(50, scale)).background(QlutchDarkTheme.active ? QlutchDarkTheme.page : Color(red: 11/255, green: 18/255, blue: 32/255)).clipShape(RoundedRectangle(cornerRadius: bridgePx(25, scale))).overlay(RoundedRectangle(cornerRadius: bridgePx(25, scale)).stroke(QlutchDarkTheme.active ? QlutchDarkTheme.primaryStroke : Color.clear, lineWidth: 1.5))
                    }.buttonStyle(.plain)
                }
                .padding(bridgePx(16, scale))
                .background(QlutchDarkTheme.surface(Color.white))
                .clipShape(UnevenRoundedRectangle(topLeadingRadius: bridgePx(28, scale), topTrailingRadius: bridgePx(28, scale)))
            }
            if let deck = deckMove {
                VStack(alignment: .leading, spacing: bridgePx(10, scale)) {
                    BridgeSheetHeader(title: "选择卡组", scale: scale, onClose: { deckMove = nil })
                    ForEach(decks.filter { $0.id != deck.id }) { target in
                        Button {
                            Task {
                                let res = await MaterialsLibraryRemote.request("POST", "/v1/knowledge/packs/\(deck.id)/moves", token: accessToken, body: ["target_pack_id": target.id])
                                if (200..<300).contains(res.0) { deckMove = nil; await reload() }
                            }
                        } label: {
                            HStack(spacing: bridgePx(16, scale)) {
                                RoundedRectangle(cornerRadius: bridgePx(4, scale)).fill(Color(red: 251/255, green: 147/255, blue: 60/255)).frame(width: bridgePx(16, scale), height: bridgePx(16, scale))
                                Text(target.title).font(.system(size: bridgePx(16, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color.black))
                                Spacer()
                            }.frame(height: bridgePx(40, scale))
                        }.buttonStyle(.plain)
                    }
                }
                .padding(bridgePx(16, scale))
                .background(QlutchDarkTheme.surface(Color.white))
                .clipShape(UnevenRoundedRectangle(topLeadingRadius: bridgePx(28, scale), topTrailingRadius: bridgePx(28, scale)))
            }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
                .background(screen == "delete" || screen == "move" || importOpen ? Color.clear : QlutchDarkTheme.surface(Color.white))
                .clipShape(UnevenRoundedRectangle(topLeadingRadius: bridgePx(28, scale), topTrailingRadius: bridgePx(28, scale)))
                .padding(.top, bridgePx(sheetTop, scale))
                }
            }
            .presentationBackground(.clear)
            .interactiveDismissDisabled()
        .background {
            MaterialsBottomSheetWindow(presented: screen == "delete" || screen == "move") {
                VStack(spacing: 0) {
            if screen == "move" {
                VStack(alignment: .leading, spacing: bridgePx(14, scale)) {
                    BridgeSheetHeaderCloseEnd(title: "移动题卡", scale: scale, onClose: { screen = "home"; selected = [] })
                    HStack {
                        Text("已选 \(selected.count)").font(.system(size: bridgePx(14, scale), weight: .medium)).foregroundStyle(QlutchDarkTheme.muted(Color(red: 89/255, green: 97/255, blue: 112/255)))
                        Spacer()
                        Button("全选") { selected = Set(items.map(\.id)) }.font(.system(size: bridgePx(14, scale), weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 15/255, green: 23/255, blue: 41/255)))
                    }
                    BridgePrimaryButton(label: "移动", scale: scale, enabled: !selected.isEmpty, showsMoveIcon: true) {
                        screen = "move-target"
                        loadDecks()
                    }
                }
                .frame(maxWidth: .infinity, minHeight: bridgePx(245, scale), alignment: .top)
                .padding(bridgePx(16, scale))
                .background(QlutchDarkTheme.surface(Color.white))
                .clipShape(UnevenRoundedRectangle(topLeadingRadius: bridgePx(28, scale), topTrailingRadius: bridgePx(28, scale)))
            }
            if screen == "delete" {
                VStack(alignment: .leading, spacing: bridgePx(14, scale)) {
                    BridgeSheetHeaderCloseEnd(title: "删除题卡", scale: scale, onClose: { screen = "home"; selected = [] })
                    HStack {
                        Text("已选 \(selected.count)").font(.system(size: bridgePx(14, scale), weight: .medium)).foregroundStyle(QlutchDarkTheme.muted(Color(red: 89/255, green: 97/255, blue: 112/255)))
                        Spacer()
                        Button("全选") { selected = Set(items.map(\.id)) }.font(.system(size: bridgePx(14, scale), weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 15/255, green: 23/255, blue: 41/255)))
                    }
                    BridgePrimaryButton(label: "删除", scale: scale, enabled: !selected.isEmpty, color: Color(red: 219/255, green: 38/255, blue: 38/255), icon: "trash") { deleteSelected() }
                }
                .frame(maxWidth: .infinity, minHeight: bridgePx(245, scale), alignment: .top)
                .padding(bridgePx(16, scale))
                .background(QlutchDarkTheme.surface(Color.white))
                .clipShape(UnevenRoundedRectangle(topLeadingRadius: bridgePx(28, scale), topTrailingRadius: bridgePx(28, scale)))
            }
                }
            }
        }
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
                            if granted && NoteRecorder.shared.start() { recordSeconds = 0; recordState = "recording" }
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
        .onChange(of: screen) { _, value in
            if value == "home" || value == "cards" || value == "note" { pageScreen = value }
        }
        .onChange(of: pageScreen) { _, value in
            onCardsListOpen(value == "cards")
        }
        .onDisappear {
            onCardsListOpen(false)
            onNoteDetailOpen(false)
            footer.clearActions()
        }
        .onAppear { bindFooterActions() }
        .onChange(of: confirmDeleteNote) { _, _ in syncConfirmCover() }
        .onChange(of: micAsk) { _, _ in syncConfirmCover() }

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
                            if granted && NoteRecorder.shared.start() { recordSeconds = 0; recordState = "recording" }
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
        Button(action: action) { Text(label).font(.system(size: 15, weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 15/255, green: 23/255, blue: 42/255))).frame(width: 157, height: 125).background(QlutchDarkTheme.surface(Color.white)).clipShape(RoundedRectangle(cornerRadius: 22)) }
    }

    private func cardRow(_ card: LibraryCard) -> some View {
        HStack {
            Text(card.title).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
            Spacer()
            Button("更多") { menuCard = card }
        }.padding(16).background(QlutchDarkTheme.surface(Color.white)).overlay(RoundedRectangle(cornerRadius: 16).stroke(QlutchDarkTheme.border(Color(red: 226/255, green: 229/255, blue: 236/255)), lineWidth: 1)).clipShape(RoundedRectangle(cornerRadius: 16))
    }

    private func openLesson(hasCourse: Bool) {
        NotificationCenter.default.post(name: .qlutchOpenAiChatLesson, object: ["packId": packId, "regen": hasCourse, "courseId": lessons.first?.id ?? ""])
    }

    private func openCardMenu(_ card: LibraryCard, _ index: Int) {
        switch index {
        case 0: toggleStar(card)
        case 1: openEdit(card)
        case 2: menuCard = nil; ShareFlowCenter.shared.openPackShare(SharePackRequest(title: packTitle, sheets: "", packId: packId, materialsClose: true))
        case 3: selected = [card.id]; menuCard = nil; screen = "move"; loadDecks()
        default: selected = [card.id]; menuCard = nil; screen = "delete"
        }
    }

    private func reload() async {
        async let stars = MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/\(packId)/starred-cards", token: accessToken)
        async let subs = MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/\(packId)/subdecks", token: accessToken)
        async let courses = MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/\(packId)/step-courses", token: accessToken)
        async let practice = MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/\(packId)/practice-cards", token: accessToken)
        async let materials = MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/\(packId)/materials", token: accessToken)
        let s = await stars, u = await subs, c = await courses, p = await practice, m = await materials
        if !(200..<300).contains(s.0) || !(200..<300).contains(u.0) || !(200..<300).contains(c.0) || !(200..<300).contains(p.0) || !(200..<300).contains(m.0) {
            loadFailed = true
            firstLoadPending = false
            return
        }
        loadFailed = false
        starred = LibraryParse.cards(s.1)
        subdecks = LibraryParse.decks(u.1)
        lessons = LibraryParse.lessons(c.1)
        let paged = await loadRemainingPracticeCards(firstRaw: p.1)
        liveCards = paged.cards
        practiceCardTotal = LibraryParse.practiceTotal(p.1)
        if paged.laterFailed { loadFailed = true }
        let parsed = LibraryParse.materials(m.1)
        liveNotes = parsed.filter { $0.source == "paste_note" }
        liveImports = parsed.filter { $0.source != "paste_note" }
        firstLoadPending = false
        await loadAnswers()
        await loadNoteBodies()
    }

    /// 第一页之后，has_more 为 true 时带上一页的 next_cursor 继续取，按接口顺序拼接并按 card_id 去重。后续页失败时保留已经拿到的题卡。
    private func loadRemainingPracticeCards(firstRaw: String) async -> (cards: [(String, String)], laterFailed: Bool) {
        var collected = LibraryParse.practicePairs(firstRaw)
        var seen = Set(collected.map(\.0))
        var page = LibraryParse.practicePage(firstRaw)
        var more = page.hasMore
        var cursor = page.nextCursor
        var rounds = 0
        while more && !cursor.isEmpty && rounds < 200 {
            rounds += 1
            let requested = cursor
            var allowed = CharacterSet.urlQueryAllowed
            allowed.remove(charactersIn: "&=+?#")
            let encoded = requested.addingPercentEncoding(withAllowedCharacters: allowed) ?? requested
            let res = await MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/\(packId)/practice-cards?limit=50&cursor=\(encoded)", token: accessToken)
            guard (200..<300).contains(res.0) else { return (collected, true) }
            for item in LibraryParse.practicePairs(res.1) where seen.insert(item.0).inserted {
                collected.append(item)
            }
            page = LibraryParse.practicePage(res.1)
            more = page.hasMore
            cursor = page.nextCursor
            if cursor == requested { break }
        }
        return (collected, false)
    }

    private func loadAnswers() async {
        let ids = Array(Set(cardPairs.map(\.0) + starred.map(\.id)))
        var next: [String: String] = [:]
        for id in ids {
            let res = await MaterialsLibraryRemote.request("GET", "/v1/knowledge/packs/\(packId)/practice-cards/\(id)", token: accessToken)
            guard (200..<300).contains(res.0), let detail = LibraryParse.detail(res.1) else { continue }
            next[id] = detail.options.filter { detail.correct.contains($0.0) }.map(\.1).joined(separator: " / ")
        }
        answers = next
    }

    private func loadNoteBodies() async {
        var next: [String: String] = [:]
        for item in noteItems {
            let res = await MaterialsLibraryRemote.request("GET", "/v1/knowledge/materials/\(item.material_id)/text", token: accessToken)
            if (200..<300).contains(res.0), let data = res.1.data(using: .utf8), let obj = try? JSONSerialization.jsonObject(with: data) as? [String: Any] {
                next[item.material_id] = obj["text"] as? String ?? ""
            }
        }
        noteBodies = next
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


    private func bindFooterActions() {
        footer.onMic = {
            switch AVAudioSession.sharedInstance().recordPermission {
            case .granted:
                if NoteRecorder.shared.start() { recordSeconds = 0; recordState = "recording" }
            case .denied:
                micDenied = true
                micAsk = true
            default:
                micDenied = false
                micAsk = true
            }
        }
        footer.onStudy = { onOpenCourse("") }
        footer.onPolish = { polish() }
        footer.onResume = { NoteRecorder.shared.resume(); recordState = "recording" }
        footer.onDiscard = { NoteRecorder.shared.discard(); recordSeconds = 0; recordState = "idle" }
        footer.onPause = { NoteRecorder.shared.pause(); recordState = "paused" }
        footer.onGenerate = { generateNotes() }
        syncConfirmCover()
    }

    private func syncConfirmCover() {
        footer.confirmCovered = confirmDeleteNote || micAsk
        footer.onConfirmDismiss = {
            if confirmDeleteNote { confirmDeleteNote = false }
            if micAsk { micAsk = false }
        }
    }

    private func openNote(_ item: KnowledgeMaterialItem) {
        note = item
        screen = "note"
        bindFooterActions()
        onNoteDetailOpen(true)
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
            if (200..<300).contains(res.0) { screen = "home"; note = nil; onNoteDetailOpen(false); await reload() }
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
    /// 带登录会话：先取有效 access token（过期先刷新）；401 AUTH_EXPIRED 时再刷新并重试一次（口径同 ShellRemote.send）。
    static func request(_ method: String, _ path: String, token: String, body: [String: Any]? = nil) async -> (Int, String) {
        let effective = await AuthSession.shared.validBearer(token)
        let first = await once(method, path, token: effective, body: body)
        guard first.0 == 401, first.1.contains("AUTH_EXPIRED") else { return first }
        guard let fresh = await AuthSession.shared.refresh(stale: effective) else {
            // 刷新被服务端拒绝（会话已清）→ 交回原 401 走登录失效；仅传输失败（会话仍在）→ 当作网络异常。
            return AuthSession.shared.hasSession ? (0, "") : first
        }
        return await once(method, path, token: fresh, body: body)
    }

    private static func once(_ method: String, _ path: String, token: String, body: [String: Any]?) async -> (Int, String) {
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
    static func practiceTotal(_ raw: String) -> Int {
        guard let obj = try? JSONSerialization.jsonObject(with: Data(raw.utf8)) as? [String: Any] else { return 0 }
        return obj["total"] as? Int ?? 0
    }

    static func practicePage(_ raw: String) -> (hasMore: Bool, nextCursor: String) {
        guard let obj = try? JSONSerialization.jsonObject(with: Data(raw.utf8)) as? [String: Any] else { return (false, "") }
        return (obj["has_more"] as? Bool ?? false, obj["next_cursor"] as? String ?? "")
    }

    static func practicePairs(_ raw: String) -> [(String, String)] {
        items(raw).map { ($0["card_id"] as? String ?? "", $0["title"] as? String ?? "") }
    }
    static func materials(_ raw: String) -> [KnowledgeMaterialItem] {
        guard let data = raw.data(using: .utf8), let list = try? JSONDecoder().decode(KnowledgeMaterialList.self, from: data) else { return [] }
        return list.items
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

private struct ImportThumbView: View {
    let item: KnowledgeMaterialItem
    let accessToken: String
    let scale: CGFloat
    @State private var image: UIImage?
    var body: some View {
        Group {
            if let image {
                Image(uiImage: image).resizable().scaledToFill()
            } else {
                BridgeArt(name: "import-cover")
            }
        }
        .frame(maxWidth: .infinity)
        .frame(height: bridgePx(97, scale))
        .clipShape(RoundedRectangle(cornerRadius: bridgePx(16, scale)))
        .task(id: item.material_id) {
            image = await loadImportThumb(token: accessToken, item: item)
        }
    }
}

private func loadImportThumb(token: String, item: KnowledgeMaterialItem) async -> UIImage? {
    let meta = await MaterialsLibraryRemote.request("GET", "/v1/knowledge/materials/\(item.material_id)/read-url", token: token)
    guard (200..<300).contains(meta.0), let obj = try? JSONSerialization.jsonObject(with: Data(meta.1.utf8)) as? [String: Any] else { return nil }
    let raw = obj["read_url"] as? String ?? ""
    guard let url = URL(string: raw) else { return nil }
    guard let (data, response) = try? await URLSession.shared.data(from: url), let code = (response as? HTTPURLResponse)?.statusCode, (200..<300).contains(code) else { return nil }
    let type = item.content_type.lowercased()
    if type.hasPrefix("image/"), let image = UIImage(data: data) { return image }
    if type.contains("pdf") || (item.filename ?? "").lowercased().hasSuffix(".pdf") {
        guard let doc = PDFDocument(data: data), let page = doc.page(at: 0) else { return nil }
        let bounds = page.bounds(for: .mediaBox)
        let renderer = UIGraphicsImageRenderer(size: bounds.size)
        return renderer.image { ctx in
            UIColor.white.setFill()
            ctx.fill(bounds)
            ctx.cgContext.translateBy(x: 0, y: bounds.height)
            ctx.cgContext.scaleBy(x: 1, y: -1)
            page.draw(with: .mediaBox, to: ctx.cgContext)
        }
    }
    return nil
}


private struct MaterialsLibrarySkeleton: View {
    let scale: CGFloat
    var body: some View {
        VStack(alignment: .leading, spacing: bridgePx(12, scale)) {
            SkeletonBlock(cornerRadius: bridgePx(22, scale)).frame(maxWidth: .infinity).frame(height: bridgePx(72, scale))
            HStack(spacing: bridgePx(8, scale)) {
                ForEach(0..<3, id: \.self) { _ in
                    SkeletonBlock(cornerRadius: bridgePx(22, scale)).frame(width: bridgePx(161, scale), height: bridgePx(126, scale))
                }
            }
            SkeletonBlock(cornerRadius: bridgePx(6, scale)).frame(width: bridgePx(120, scale), height: bridgePx(18, scale))
            ForEach(0..<3, id: \.self) { _ in
                SkeletonBlock(cornerRadius: bridgePx(22, scale)).frame(maxWidth: .infinity).frame(height: bridgePx(89, scale))
            }
        }
    }
}

final class NoteFooterBridge: ObservableObject {
    @Published var recordState = "idle"
    @Published var recordSeconds = 0
    @Published var confirmCovered = false
    var onMic: () -> Void = {}
    var onStudy: () -> Void = {}
    var onPolish: () -> Void = {}
    var onPause: () -> Void = {}
    var onResume: () -> Void = {}
    var onDiscard: () -> Void = {}
    var onGenerate: () -> Void = {}
    var onConfirmDismiss: () -> Void = {}

    func clearActions() {
        onMic = {}
        onStudy = {}
        onPolish = {}
        onPause = {}
        onResume = {}
        onDiscard = {}
        onGenerate = {}
        onConfirmDismiss = {}
    }
}

struct NoteFooter: View {
    let scale: CGFloat
    @ObservedObject var footer: NoteFooterBridge
    @Environment(\.tabSafeBottom) private var tabSafeBottom

    var body: some View {
        let pageColor = QlutchDarkTheme.page(Color(red: 249/255, green: 250/255, blue: 252/255))
        let bottomPad = max(tabSafeBottom + bridgePx(12, scale), bridgePx(69, scale))
        VStack(spacing: bridgePx(12, scale)) {
            if footer.recordState == "idle" {
                HStack(spacing: bridgePx(12, scale)) {
                    if footer.recordState == "idle" {
                        Button { footer.onMic() } label: {
                            BridgeArt(name: "mic").frame(width: bridgePx(24, scale), height: bridgePx(24, scale)).frame(width: bridgePx(50, scale), height: bridgePx(50, scale)).background(QlutchDarkTheme.surface(Color.white)).clipShape(Circle())
                        }.buttonStyle(.plain)
                    }
                    Button { footer.onStudy() } label: {
                        HStack(spacing: bridgePx(8, scale)) {
                            BridgeArt(name: "study-gamepad").frame(width: bridgePx(28, scale), height: bridgePx(21, scale))
                            Text("开始学习").font(.system(size: bridgePx(18, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.active ? QlutchDarkTheme.ink : .white)
                        }
                        .frame(maxWidth: .infinity).frame(height: bridgePx(50, scale))
                        .background(QlutchDarkTheme.active ? QlutchDarkTheme.page : Color(red: 15/255, green: 23/255, blue: 42/255))
                        .clipShape(RoundedRectangle(cornerRadius: bridgePx(25, scale)))
                        .overlay(RoundedRectangle(cornerRadius: bridgePx(25, scale)).stroke(QlutchDarkTheme.active ? QlutchDarkTheme.primaryStroke : Color.clear, lineWidth: QlutchDarkTheme.active ? 2 : 0))
                    }.buttonStyle(.plain)
                    Button { footer.onPolish() } label: {
                        BridgeArt(name: "sparkle").frame(width: bridgePx(26, scale), height: bridgePx(26, scale)).frame(width: bridgePx(50, scale), height: bridgePx(50, scale)).background(QlutchDarkTheme.surface(Color.white)).clipShape(Circle())
                    }.buttonStyle(.plain)
                }
            } else {
                if footer.recordState != "idle" {
                    VStack(alignment: .leading, spacing: bridgePx(8, scale)) {
                        HStack {
                            if footer.recordState == "paused" {
                                Button { footer.onResume() } label: {
                                    BridgeArt(name: "mic").frame(width: bridgePx(20, scale), height: bridgePx(20, scale)).frame(width: bridgePx(40, scale), height: bridgePx(40, scale)).background(QlutchDarkTheme.surface(Color.white)).clipShape(Circle())
                                }
                                Button { footer.onDiscard() } label: {
                                    Group { if let img = MaterialsBridgeArt.image("trash") { Image(uiImage: img).resizable().renderingMode(.template).scaledToFit().foregroundStyle(Color(red: 219/255, green: 38/255, blue: 38/255)).frame(width: bridgePx(20, scale), height: bridgePx(20, scale)) } }.frame(width: bridgePx(40, scale), height: bridgePx(40, scale)).background(QlutchDarkTheme.surface(Color.white)).clipShape(Circle())
                                }
                            } else {
                                Button { footer.onPause() } label: {
                                    HStack(spacing: bridgePx(4, scale)) {
                                        RoundedRectangle(cornerRadius: 1).fill(QlutchDarkTheme.ink(Color(red: 15/255, green: 23/255, blue: 42/255))).frame(width: bridgePx(3, scale), height: bridgePx(14, scale))
                                        RoundedRectangle(cornerRadius: 1).fill(QlutchDarkTheme.ink(Color(red: 15/255, green: 23/255, blue: 42/255))).frame(width: bridgePx(3, scale), height: bridgePx(14, scale))
                                    }
                                    .frame(width: bridgePx(40, scale), height: bridgePx(40, scale)).background(QlutchDarkTheme.surface(Color.white)).clipShape(Circle())
                                }
                            }
                            Spacer()
                            HStack(alignment: .center, spacing: bridgePx(3, scale)) {
                                ForEach([8, 14, 6, 18, 10, 16, 7, 12, 5, 15, 9, 13], id: \.self) { h in
                                    RoundedRectangle(cornerRadius: 1.5).fill(Color(red: 203/255, green: 213/255, blue: 225/255)).frame(width: bridgePx(3, scale), height: bridgePx(CGFloat(h), scale))
                                }
                            }
                            Text(String(format: "%02d:%02d", footer.recordSeconds / 60, footer.recordSeconds % 60))
                                .font(.system(size: bridgePx(14, scale), weight: .medium))
                                .foregroundStyle(.white)
                        }
                        Button { footer.onGenerate() } label: {
                            Text("生成笔记").font(.system(size: bridgePx(16, scale), weight: .semibold)).foregroundStyle(footer.recordState == "paused" ? QlutchDarkTheme.ink(Color(red: 15/255, green: 23/255, blue: 42/255)) : Color(red: 176/255, green: 180/255, blue: 186/255))
                                .frame(maxWidth: .infinity).frame(height: bridgePx(46, scale))
                                .background(footer.recordState == "paused" ? QlutchDarkTheme.surface(Color.white) : Color(red: 229/255, green: 231/255, blue: 235/255))
                                .overlay(RoundedRectangle(cornerRadius: bridgePx(23, scale)).stroke(footer.recordState == "paused" && QlutchDarkTheme.active ? QlutchDarkTheme.border : Color.clear, lineWidth: 1))
                                .clipShape(RoundedRectangle(cornerRadius: bridgePx(23, scale)))
                        }.disabled(footer.recordState != "paused")
                    }
                    .padding(bridgePx(10, scale))
                    .frame(height: bridgePx(108, scale))
                    .background(Color(red: 15/255, green: 23/255, blue: 42/255))
                    .clipShape(RoundedRectangle(cornerRadius: bridgePx(28, scale)))
                    .padding(bridgePx(6, scale))
                    .background(QlutchDarkTheme.surface(Color.white))
                    .clipShape(RoundedRectangle(cornerRadius: bridgePx(16, scale)))
                    .shadow(color: Color.black.opacity(0.08), radius: bridgePx(6, scale), y: bridgePx(2, scale))
                }
            }
        }
        .padding(.horizontal, bridgePx(16, scale))
        .padding(.top, bridgePx(12, scale))
        .padding(.bottom, bottomPad)
        .frame(maxWidth: .infinity)
        .background(pageColor)
        .overlay {
            if footer.confirmCovered {
                (QlutchDarkTheme.active ? QlutchDarkTheme.scrim.opacity(0.72) : Color(red: 15/255, green: 23/255, blue: 42/255).opacity(0.40))
                    .contentShape(Rectangle())
                    .onTapGesture { footer.onConfirmDismiss() }
            }
        }
    }
}


private final class MaterialsPassthroughView: UIView {
    override func hitTest(_ point: CGPoint, with event: UIEvent?) -> UIView? {
        let hit = super.hitTest(point, with: event)
        return hit === self ? nil : hit
    }
}

private final class MaterialsBottomSheetOverlayController: UIViewController {
    let host = UIHostingController(rootView: AnyView(EmptyView()))

    override func loadView() {
        view = MaterialsPassthroughView()
    }

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = .clear
        host.view.backgroundColor = .clear
        host.safeAreaRegions = []
        addChild(host)
        view.addSubview(host.view)
        host.didMove(toParent: self)
    }

    override func viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        let width = view.bounds.width
        let fitted = host.sizeThatFits(in: CGSize(width: width, height: UIView.layoutFittingCompressedSize.height))
        let height = max(fitted.height, 0)
        host.view.frame = CGRect(x: 0, y: view.bounds.height - height, width: width, height: height)
    }
}


private protocol MaterialsBottomSheetCoordinating: AnyObject {
    var presented: Bool { get }
    var content: AnyView { get }
    func update(presented: Bool, content: AnyView, anchor: UIView)
}

private final class MaterialsBottomSheetAnchorView: UIView {
    weak var coordinator: (any MaterialsBottomSheetCoordinating)?

    override func didMoveToWindow() {
        super.didMoveToWindow()
        guard window != nil, let coordinator else { return }
        coordinator.update(presented: coordinator.presented, content: coordinator.content, anchor: self)
    }
}

private struct MaterialsBottomSheetWindow<Content: View>: UIViewRepresentable {
    var presented: Bool
    @ViewBuilder var content: () -> Content

    func makeCoordinator() -> Coordinator { Coordinator() }

    func makeUIView(context: Context) -> MaterialsBottomSheetAnchorView {
        let view = MaterialsBottomSheetAnchorView()
        view.isUserInteractionEnabled = false
        view.backgroundColor = .clear
        view.coordinator = context.coordinator
        return view
    }

    func updateUIView(_ uiView: MaterialsBottomSheetAnchorView, context: Context) {
        uiView.coordinator = context.coordinator
        context.coordinator.presented = presented
        context.coordinator.content = AnyView(content())
        context.coordinator.update(presented: presented, content: AnyView(content()), anchor: uiView)
    }

    static func dismantleUIView(_ uiView: UIView, coordinator: Coordinator) {
        coordinator.teardown()
    }

    final class Coordinator: MaterialsBottomSheetCoordinating {
        var presented = false
        var content = AnyView(EmptyView())
        private var window: UIWindow?
        private var controller: MaterialsBottomSheetOverlayController?

        func update(presented: Bool, content: AnyView, anchor: UIView) {
            guard presented else {
                teardown()
                return
            }
            if window == nil {
                let scene = anchor.window?.windowScene
                    ?? UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first
                guard let scene else { return }
                let overlay = UIWindow(windowScene: scene)
                overlay.backgroundColor = .clear
                overlay.windowLevel = .normal + 1
                let controller = MaterialsBottomSheetOverlayController()
                overlay.rootViewController = controller
                overlay.isHidden = false
                self.window = overlay
                self.controller = controller
            }
            controller?.host.rootView = content
            controller?.view.setNeedsLayout()
            controller?.view.layoutIfNeeded()
        }

        func teardown() {
            window?.isHidden = true
            window?.rootViewController = nil
            window = nil
            controller = nil
        }
    }
}
