import AVFoundation
import PhotosUI
import SwiftUI
import UniformTypeIdentifiers

enum ImportFrame: Equatable {
    case plus, more, choosePack, photoEmpty, photoReady, photoUploading, record, note, video
}

enum SampleSlot: String, CaseIterable, Hashable {
    case cover, toc, page
}

enum ImportEntry: Equatable, Hashable {
    case plus, file, photo, more, packPlus, note, video
}

enum ImportCommand: Equatable {
    case dismiss
    case toastClosed
    case pickAlbum
    case pickFile
    case capture
    case submit(String)
    case failed
    case openRecording(String, String)
    case openAiChat
}

struct KnownPack: Equatable, Identifiable {
    var id: String
    var title: String
}

enum ImportEvent {
    case start(ImportEntry)
    case plus(String)
    case more(String)
    case close
    case dim
    case dismissMenu
    case add
    case shutter
    case album
    case file
    case picked(String, Bool)
    case focus(String)
    case closeSlot(SampleSlot)
    case continueTap
    case note(String)
    case video(String)
    case saveRecording
    case newPack
    case selectPack(String)
    case usePacks([KnownPack])
    case selectKnown(String)
    case togglePacks
    case search(String)
    case finished(Bool)
    case pickCancelled
}

struct ImportState: Equatable {
    var presented = false
    var frame = ImportFrame.plus
    var menu = false
    var slots: Set<SampleSlot> = Set(SampleSlot.allCases)
    var hasPick = false
    var pickSource = ""
    /// False when the photo-menu file pick is a non-image file (PDF etc.); continue keeps the old upload/mining path.
    var photoChannel = true
    var note = ""
    var videoLink = ""
    var packQuery = ""
    var selectedPack = ImportSheetLogic.samplePacks[0]
    var busy = false
    var pendingFile = false
    var knownPacks: [KnownPack] = []
    var selectedPackId = ""
    var packMenu = false
}

enum ImportSheetLogic {
    static let toastClosed = "功能尚未开放"
    static let toastFailed = "上传没有完成"
    static let titlePhoto = "拍照导入"
    static let continueLabel = "继续"
    static let privacy = "教材不用于训练模型"
    static let sourceCamera = "camera"
    static let sourceFile = "file"
    static let sourceNote = "paste_note"
    static let plusEntries = ["拍照", "PDF", "视频链接", "ISBN", "书名"]
    static let moreEntries = ["视频", "笔记", "录音", "知识包"]

    /// Home plus stays the five entries. The pack page appends 录音 on that same panel.
    static func plusLabels(includeRecording: Bool) -> [String] {
        includeRecording ? plusEntries + ["录音"] : plusEntries
    }

    static let sourceRows = ["相册", "从文件选择"]
    static let samplePacks = ["量子力学入门", "英语词汇", "金字塔原理"]
    static let closedPlus: Set<String> = ["PDF", "ISBN", "书名"]

    static func start(_ entry: ImportEntry) -> ImportState {
        var state = ImportState(presented: true)
        switch entry {
        case .plus, .packPlus: state.frame = .plus
        case .photo: state.frame = .photoEmpty
        case .more: state.frame = .more
        case .file:
            state.frame = .photoEmpty
            state.pendingFile = true
        case .note:
            state.frame = .note
        case .video:
            state.frame = .video
        }
        return state
    }

    /// True while 文件 is waiting on the system file picker, before a file is chosen.
    static func holdsFilePicker(_ state: ImportState) -> Bool {
        state.presented && state.pendingFile && !state.hasPick
    }

    static func showsPhotoPage(_ state: ImportState) -> Bool {
        if holdsFilePicker(state) { return false }
        return state.frame == .photoEmpty || state.frame == .photoReady || state.frame == .photoUploading
    }

    static func continueEnabled(_ state: ImportState) -> Bool {
        switch state.frame {
        case .photoReady: return state.hasPick && !state.slots.isEmpty && !state.busy && !state.menu
        case .note: return !state.note.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty && !state.busy
        default: return false
        }
    }

    static func showShutter(_ state: ImportState) -> Bool {
        if state.busy || state.menu || holdsFilePicker(state) { return false }
        return state.frame == .photoEmpty || state.frame == .photoReady
    }

    static func withPacks(_ state: ImportState, _ packs: [KnownPack]) -> ImportState {
        var next = state
        next.knownPacks = packs
        if packs.contains(where: { $0.id == state.selectedPackId }) {
            next.selectedPackId = state.selectedPackId
        } else {
            next.selectedPackId = packs.first?.id ?? ""
        }
        next.packMenu = false
        return next
    }

    static func recordPackTitle(_ state: ImportState) -> String {
        guard let pack = state.knownPacks.first(where: { $0.id == state.selectedPackId }) else { return "选择知识包" }
        return pack.title.isEmpty ? "未命名知识包" : pack.title
    }

    static func visiblePacks(_ state: ImportState) -> [String] {
        let query = state.packQuery.trimmingCharacters(in: .whitespacesAndNewlines)
        if query.isEmpty { return samplePacks }
        return samplePacks.filter { $0.contains(query) }
    }

    static func reduce(_ state: ImportState, _ event: ImportEvent) -> (ImportState, ImportCommand?) {
        if !state.presented, case .start = event {} else if !state.presented { return (state, nil) }
        switch event {
        case .start(let entry):
            return (start(entry), nil)
        case .plus(let label):
            return onPlus(state, label)
        case .more(let label):
            return onMore(state, label)
        case .close, .dim:
            var next = state
            next.presented = false
            next.busy = false
            next.menu = false
            return (next, .dismiss)
        case .dismissMenu:
            var next = state
            next.menu = false
            return (next, nil)
        case .add:
            guard !state.busy, state.frame == .photoEmpty || state.frame == .photoReady else { return (state, nil) }
            var next = state
            next.menu = true
            return (next, nil)
        case .shutter:
            guard !state.busy, !state.menu, state.frame == .photoEmpty || state.frame == .photoReady else { return (state, nil) }
            return (state, .capture)
        case .album:
            guard state.menu else { return (state, nil) }
            var album = state
            album.menu = false
            return (album, .pickAlbum)
        case .file:
            guard state.menu || state.pendingFile else { return (state, nil) }
            var file = state
            file.menu = false
            return (file, .pickFile)
        case .pickCancelled:
            if state.pendingFile && !state.hasPick {
                var cancelled = state
                cancelled.presented = false
                cancelled.pendingFile = false
                cancelled.menu = false
                cancelled.busy = false
                return (cancelled, .dismiss)
            }
            var closed = state
            closed.menu = false
            return (closed, nil)
        case .picked(let source, let photo):
            guard source == sourceCamera || source == sourceFile else { return (state, .toastClosed) }
            var next = state
            next.frame = .photoReady
            next.menu = false
            next.pendingFile = false
            next.hasPick = true
            next.pickSource = source
            next.photoChannel = source == ImportSheetLogic.sourceCamera || photo
            next.slots = Set(SampleSlot.allCases)
            next.busy = false
            return (next, nil)
        case .focus(let source):
            guard !state.busy, state.hasPick, (state.frame == .photoReady || state.frame == .photoUploading) else { return (state, nil) }
            guard source == sourceCamera || source == sourceFile else { return (state, nil) }
            var next = state
            next.pickSource = source
            return (next, nil)
        case .closeSlot(let slot):
            guard state.frame == .photoReady || state.frame == .photoUploading, !state.busy else { return (state, nil) }
            var next = state
            next.slots.remove(slot)
            if next.slots.isEmpty {
                next.frame = .photoEmpty
                next.menu = false
                next.slots = Set(SampleSlot.allCases)
                next.hasPick = false
                next.pickSource = ""
            }
            return (next, nil)
        case .continueTap:
            return onContinue(state)
        case .note(let text):
            var next = state
            next.note = text
            return (next, nil)
        case .video(let text):
            var next = state
            next.videoLink = text
            return (next, nil)
        case .saveRecording:
            return onSaveRecording(state)
        case .newPack:
            return (state, .toastClosed)
        case .usePacks(let packs):
            return (withPacks(state, packs), nil)
        case .selectKnown(let id):
            guard state.knownPacks.contains(where: { $0.id == id }) else { return (state, nil) }
            var next = state
            next.selectedPackId = id
            next.packMenu = false
            return (next, nil)
        case .togglePacks:
            guard state.frame == .record else { return (state, nil) }
            var next = state
            next.packMenu.toggle()
            return (next, nil)
        case .selectPack(let title):
            guard samplePacks.contains(title) else { return (state, nil) }
            var next = state
            next.selectedPack = title
            return (next, nil)
        case .search(let query):
            var next = state
            next.packQuery = query
            return (next, nil)
        case .finished(let ok):
            var next = state
            if ok {
                next.presented = false
                next.busy = false
                next.menu = false
                return (next, .dismiss)
            }
            if next.frame == .photoUploading { next.frame = .photoReady }
            next.busy = false
            return (next, .failed)
        }
    }

    private static func onPlus(_ state: ImportState, _ label: String) -> (ImportState, ImportCommand?) {
        var next = state
        switch label {
        case "拍照":
            next.frame = .photoEmpty
            next.menu = false
            return (next, nil)
        case "视频链接":
            next.frame = .video
            next.menu = false
            return (next, nil)
        case _ where closedPlus.contains(label):
            return (state, .toastClosed)
        default:
            return (state, nil)
        }
    }

    private static func onMore(_ state: ImportState, _ label: String) -> (ImportState, ImportCommand?) {
        var next = state
        next.menu = false
        switch label {
        case "视频": next.frame = .video
        case "笔记": next.frame = .note
        case "录音":
            next.frame = .record
            if state.knownPacks.contains(where: { $0.id == state.selectedPackId }) {
                next.selectedPackId = state.selectedPackId
            } else {
                next.selectedPackId = state.knownPacks.first?.id ?? ""
            }
            next.packMenu = false
        case "知识包": next.frame = .choosePack
        default: return (state, nil)
        }
        return (next, nil)
    }

    private static func onSaveRecording(_ state: ImportState) -> (ImportState, ImportCommand?) {
        guard let pack = state.knownPacks.first(where: { $0.id == state.selectedPackId && !$0.id.isEmpty }) else { return (state, nil) }
        var next = state
        next.presented = false
        next.packMenu = false
        next.menu = false
        next.busy = false
        let title = pack.title.isEmpty ? "未命名知识包" : pack.title
        return (next, .openRecording(pack.id, title))
    }

    private static func onContinue(_ state: ImportState) -> (ImportState, ImportCommand?) {
        if state.busy || state.menu { return (state, nil) }
        switch state.frame {
        case .photoReady:
            guard state.hasPick, !state.slots.isEmpty else { return (state, nil) }
            guard state.pickSource == sourceCamera || state.pickSource == sourceFile else { return (state, .toastClosed) }
            if !state.photoChannel && state.pickSource == sourceFile {
                // Non-image file from the photo menu: old upload + mining path, never AI chat.
                var old = state
                old.frame = .photoUploading
                old.busy = true
                old.menu = false
                return (old, .submit(sourceFile))
            }
            var next = state
            next.presented = false
            next.busy = false
            next.menu = false
            return (next, .openAiChat)
        case .note:
            guard !state.note.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else { return (state, nil) }
            var next = state
            next.busy = true
            return (next, .submit(sourceNote))
        case .video:
            return (state, nil)
        default:
            return (state, nil)
        }
    }
}

struct ImportSheetHost: View {
    let accessToken: String
    let entry: ImportEntry
    var knownPacks: [KnownPack] = []
    let onDismiss: () -> Void
    let onToast: (String) -> Void
    var onOpenAiChat: ([URL]) -> Void = { urls in NotificationCenter.default.post(name: .qlutchOpenAiChat, object: urls) }
    var onOpenRecording: (String, String) -> Void = { _, _ in }

    @State private var state: ImportState
    @State private var payload = Data()
    @State private var payloadType = ""
    @State private var payloadName: String?
    @State private var preview: UIImage?
    @State private var session = 0
    @State private var showAlbum = false
    @State private var showFile = false
    @State private var photoItem: PhotosPickerItem?
    @State private var spin = 0.0
    @State private var shots: [ImportShot] = []
    @State private var shotSerial = 0
    @State private var cameraGranted = false
    @State private var capturing = false
    @State private var cameraHandle = ImportCameraHandle()
    @State private var armedFile: Bool
    @Environment(\.tabContentWidth) private var tabContentWidth

    var appendPackId: String = ""
    var includeRecording = false

    init(accessToken: String, entry: ImportEntry, knownPacks: [KnownPack] = [], appendPackId: String = "", includeRecording: Bool = false, onDismiss: @escaping () -> Void, onToast: @escaping (String) -> Void, onOpenRecording: @escaping (String, String) -> Void = { _, _ in }) {
        self.accessToken = accessToken
        self.appendPackId = appendPackId
        self.includeRecording = includeRecording
        self.entry = entry
        self.knownPacks = knownPacks
        self.onDismiss = onDismiss
        self.onToast = onToast
        self.onOpenRecording = onOpenRecording
        _state = State(initialValue: ImportSheetLogic.withPacks(ImportSheetLogic.start(entry), knownPacks))
        _armedFile = State(initialValue: entry == .file)
    }

    var body: some View {
        ZStack(alignment: .bottom) {
            if ImportSheetLogic.showsPhotoPage(state) {
                photoFrame
            } else if !ImportSheetLogic.holdsFilePicker(state) {
                PublicSheet(
                    onDismiss: { dispatch(.dim) },
                    onClose: importClose,
                    title: importSheetTitle.map { label in
                        AnyView(
                            Text(label)
                                .font(qlutchFont("NotoSansSC-SemiBold", 17))
                                .foregroundStyle(QlutchDarkTheme.ink(HomeTone.ink))
                                .frame(maxWidth: .infinity, alignment: .center)
                        )
                    }
                ) {
                    sheet
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .photosPicker(isPresented: $showAlbum, selection: $photoItem, matching: .images)
        .fileImporter(isPresented: $showFile, allowedContentTypes: [.item], allowsMultipleSelection: false) { result in
            guard case .success(let urls) = result, let url = urls.first else {
                Task { @MainActor in dispatch(.pickCancelled) }
                return
            }
            let type = UTType(filenameExtension: url.pathExtension)?.preferredMIMEType ?? "application/octet-stream"
            let name = url.lastPathComponent
            // Read while the picker still grants the security-scoped URL; decode stays off the main actor.
            let scoped = url.startAccessingSecurityScopedResource()
            let data = try? Data(contentsOf: url)
            if scoped { url.stopAccessingSecurityScopedResource() }
            let bytes = data ?? Data()
            Task { @MainActor in
                dispatch(.dismissMenu)
                guard !bytes.isEmpty else {
                    dispatch(.pickCancelled)
                    return
                }
                await processIncoming(bytes, type: type, source: ImportSheetLogic.sourceFile, name: name)
            }
        }
        .onChange(of: photoItem) { _, item in
            guard let item else { return }
            dispatch(.dismissMenu)
            Task {
                let loaded = try? await item.loadTransferable(type: PickedImage.self)
                if let loaded, !loaded.data.isEmpty {
                    await processIncoming(loaded.data, type: "image/jpeg", source: ImportSheetLogic.sourceCamera, name: nil)
                } else {
                    await MainActor.run { dispatch(.pickCancelled) }
                }
                await MainActor.run { photoItem = nil }
            }
        }
        .onChange(of: showAlbum) { _, shown in
            if !shown && photoItem == nil && state.menu {
                dispatch(.dismissMenu)
            }
        }
        .task(id: showsPhoto) {
            guard showsPhoto else { return }
            await refreshCameraAccess()
        }
        .task(id: entry) {
            guard armedFile else { return }
            armedFile = false
            dispatch(.file)
        }
    }

    private var showsPhoto: Bool {
        ImportSheetLogic.showsPhotoPage(state)
    }

    @ViewBuilder private var sheet: some View {
        switch state.frame {
        case .plus: plusSheet
        case .more: moreSheet
        case .choosePack: chooseSheet
        case .record: recordSheet
        case .note: noteSheet
        case .video: videoSheet
        default: EmptyView()
        }
    }

    private var importSheetTitle: String? {
        switch state.frame {
        case .choosePack: return "选择知识包"
        case .record: return "把这段录音放到哪个知识包？"
        case .note: return "从笔记导入"
        case .video: return "从视频链接导入"
        default: return nil
        }
    }

    private var importClose: (() -> Void)? {
        guard importSheetTitle != nil else { return nil }
        return { dispatch(.close) }
    }

    private var plusSheet: some View {
        VStack(alignment: .leading, spacing: 10) {
            ForEach(ImportSheetLogic.plusLabels(includeRecording: includeRecording), id: \.self) { label in
                entryRow(label) { dispatch(label == "录音" ? .more(label) : .plus(label)) }
            }
            privacy(12)
        }
    }

    private var moreSheet: some View {
        VStack(alignment: .leading, spacing: 10) {
            ForEach(ImportSheetLogic.moreEntries, id: \.self) { label in
                entryRow(label) { dispatch(.more(label)) }
            }
        }
    }

    private var chooseSheet: some View {
        VStack(alignment: .leading, spacing: 16) {
            searchField
            ForEach(ImportSheetLogic.visiblePacks(state), id: \.self) { title in
                Button { dispatch(.selectPack(title)) } label: {
                    HStack(spacing: 12) {
                        RoundedRectangle(cornerRadius: 4).fill(packColor(title)).frame(width: 12, height: 12)
                        Text(title).font(qlutchFont("NotoSansSC-Medium", 16)).foregroundStyle(QlutchDarkTheme.ink(HomeTone.ink))
                        Spacer()
                    }
                    .padding(.vertical, 14)
                }
            }
        }
    }

    private var recordSheet: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("选择知识包").font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(QlutchDarkTheme.ink(HomeTone.ink)).frame(maxWidth: .infinity, alignment: .leading)
            let recordTitle = ImportSheetLogic.recordPackTitle(state)
            Button { dispatch(.togglePacks) } label: {
                HStack(spacing: 12) {
                    RoundedRectangle(cornerRadius: 4).fill(packColor(recordTitle)).frame(width: 12, height: 12)
                    Text(recordTitle).font(qlutchFont("NotoSansSC-Medium", 16)).foregroundStyle(QlutchDarkTheme.ink(HomeTone.ink))
                    Spacer()
                    Image(systemName: "chevron.down").font(.system(size: 12, weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(HomeTone.ink))
                }
                .padding(.horizontal, 16)
                .frame(height: 50)
                .overlay(RoundedRectangle(cornerRadius: 25).stroke(HomeTone.line, lineWidth: 1))
            }
            if state.packMenu {
                ForEach(state.knownPacks) { pack in
                    Button { dispatch(.selectKnown(pack.id)) } label: {
                        HStack(spacing: 12) {
                            let title = pack.title.isEmpty ? "未命名知识包" : pack.title
                            RoundedRectangle(cornerRadius: 4).fill(packColor(title)).frame(width: 12, height: 12)
                            Text(title).font(qlutchFont("NotoSansSC-Medium", 16)).foregroundStyle(QlutchDarkTheme.ink(HomeTone.ink))
                            Spacer()
                        }
                        .padding(.vertical, 12)
                    }
                }
            }
            Button { dispatch(.newPack) } label: {
                HStack(spacing: 4) {
                    Spacer()
                    Text("新建知识包").font(qlutchFont("NotoSansSC-Medium", 14)).foregroundStyle(QlutchDarkTheme.ink(HomeTone.ink))
                    Image(systemName: "plus").font(.system(size: 14, weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(HomeTone.ink))
                }
            }
            privacy(12)
            playButton("保存", enabled: true) { dispatch(.saveRecording) }
        }
    }

    private var noteSheet: some View {
        VStack(alignment: .leading, spacing: 16) {
            TextField("在这里粘贴笔记…", text: noteBinding, axis: .vertical)
                .font(qlutchFont("NotoSansSC-Regular", 15))
                .foregroundStyle(QlutchDarkTheme.ink(HomeTone.ink))
                .padding(16)
                .frame(maxWidth: .infinity, minHeight: 420, alignment: .topLeading)
                .overlay(RoundedRectangle(cornerRadius: 22).stroke(HomeTone.line, lineWidth: 1))
            privacy(12)
            playButton(ImportSheetLogic.continueLabel, enabled: ImportSheetLogic.continueEnabled(state)) { dispatch(.continueTap) }
        }
    }

    private var videoSheet: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("视频链接").font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(QlutchDarkTheme.ink(HomeTone.ink)).frame(maxWidth: .infinity, alignment: .leading)
            TextField("粘贴抖音、B 站等视频链接", text: videoBinding)
                .font(qlutchFont("NotoSansSC-Regular", 15))
                .foregroundStyle(QlutchDarkTheme.ink(HomeTone.ink))
                .padding(.horizontal, 20)
                .frame(height: 50)
                .overlay(Capsule().stroke(HomeTone.line, lineWidth: 1))
            privacy(12)
            playButton(ImportSheetLogic.continueLabel, enabled: false) { dispatch(.continueTap) }
        }
    }

    private var photoFrame: some View {
        ZStack(alignment: .bottomLeading) {
            VStack(spacing: 0) {
                HStack {
                    Color.clear.frame(width: 40, height: 40)
                    Spacer()
                    HStack(spacing: 8) {
                        ImportGlyph(name: "拍照").frame(width: 20, height: 20)
                        Text(ImportSheetLogic.titlePhoto).font(qlutchFont("NotoSansSC-SemiBold", 17)).foregroundStyle(QlutchDarkTheme.ink(HomeTone.ink))
                    }
                    Spacer()
                    closeButton { dispatch(.close) }
                }
                .padding(.horizontal, 16)
                .padding(.top, 16)
                .padding(.bottom, 8)
                ZStack(alignment: .bottom) {
                    RoundedRectangle(cornerRadius: 24).fill(QlutchDarkTheme.surface(Color(red: 241 / 255, green: 244 / 255, blue: 249 / 255)))
                    if cameraGranted && (state.frame == .photoEmpty || state.frame == .photoReady) {
                        LiveCameraPreview(handle: cameraHandle)
                    } else if let preview, state.frame != .photoEmpty {
                        Image(uiImage: preview)
                            .resizable()
                            .scaledToFill()
                            .frame(maxWidth: .infinity, maxHeight: .infinity)
                    } else if state.frame == .photoReady || state.frame == .photoUploading {
                        TextbookPage()
                    }
                    if ImportSheetLogic.showShutter(state) && PhotoQualityCompressor.canAddShot(currentCount: shots.count) {
                        Button { dispatch(.shutter) } label: { shutter }
                            .padding(.bottom, 16)
                    }
                    if state.frame == .photoUploading { uploadingOverlay }
                }
                .clipShape(RoundedRectangle(cornerRadius: 24))
                .padding(.horizontal, 16)
                .frame(maxHeight: .infinity)
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 12) {
                        if state.frame != .photoEmpty && !shots.isEmpty {
                            ForEach(shots) { shot in
                                photoThumb(shot.image) { removeShot(shot.id) }
                            }
                        } else if state.frame != .photoEmpty {
                            ForEach([SampleSlot.cover, .toc, .page].filter { state.slots.contains($0) }, id: \.self) { slot in
                                sampleThumb(slot) { dispatch(.closeSlot(slot)) }
                            }
                        }
                        if PhotoQualityCompressor.canAddShot(currentCount: shots.count) {
                            addTile { dispatch(.add) }
                        }
                    }
                    .padding(.horizontal, 16)
                }
                .frame(height: 80)
                .padding(.top, 16)
                VStack(spacing: 12) {
                    privacy(13)
                    playButton(ImportSheetLogic.continueLabel, enabled: ImportSheetLogic.continueEnabled(state)) { dispatch(.continueTap) }
                }
                .padding(.horizontal, 16)
                .padding(.top, 16)
                .padding(.bottom, 24)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(QlutchDarkTheme.page(Color(red: 249 / 255, green: 250 / 255, blue: 252 / 255)).ignoresSafeArea())
            if state.menu {
                Color.clear.contentShape(Rectangle()).onTapGesture { dispatch(.dismissMenu) }
                sourceMenu
                    .padding(.leading, 16)
                    .padding(.bottom, 210)
            }
        }
        .ignoresSafeArea(edges: .bottom)
    }

    private var sourceMenu: some View {
        VStack(spacing: 0) {
            ForEach(Array(ImportSheetLogic.sourceRows.enumerated()), id: \.offset) { index, label in
                if index > 0 { Rectangle().fill(HomeTone.line).frame(height: 1) }
                Button { dispatch(label == "相册" ? .album : .file) } label: {
                    HStack(spacing: 10) {
                        ImportGlyph(name: label).frame(width: 20, height: 20)
                        Text(label).font(qlutchFont("NotoSansSC-Medium", 15)).foregroundStyle(QlutchDarkTheme.ink(HomeTone.ink))
                        Spacer()
                    }
                    .padding(.horizontal, 16)
                    .padding(.vertical, 14)
                }
            }
        }
        .frame(width: 200)
        .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: 16))
        .shadow(color: Color(red: 32 / 255, green: 36 / 255, blue: 74 / 255).opacity(0.2), radius: 10, y: 8)
    }

    private var shutter: some View {
        Circle()
            .fill(QlutchDarkTheme.surface(Color.white))
            .frame(width: 76, height: 76)
            .overlay(Circle().stroke(HomeTone.brand, lineWidth: 4))
            .overlay(Circle().stroke(HomeTone.line, lineWidth: 1.5).padding(9))
            .shadow(color: Color(red: 32 / 255, green: 36 / 255, blue: 74 / 255).opacity(0.22), radius: 8, y: 4)
    }

    private var uploadingOverlay: some View {
        VStack(spacing: 16) {
            ZStack {
                Circle().fill(Color.white.opacity(0.16)).frame(width: 64, height: 64)
                Circle().stroke(Color.white.opacity(0.35), lineWidth: 5).frame(width: 53, height: 53)
                Circle()
                    .trim(from: 0, to: 0.72)
                    .stroke(Color.white, style: StrokeStyle(lineWidth: 5, lineCap: .round))
                    .frame(width: 53, height: 53)
                    .rotationEffect(.degrees(spin))
            }
            Text("上传中").font(qlutchFont("NotoSansSC-Medium", 16)).foregroundStyle(.white)
            ZStack(alignment: .leading) {
                Capsule().fill(Color.white.opacity(0.28)).frame(width: 140, height: 6)
                Capsule().fill(Color.white).frame(width: 92, height: 6)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color(red: 23 / 255, green: 23 / 255, blue: 51 / 255).opacity(0.45))
        .clipShape(RoundedRectangle(cornerRadius: 24))
        .onAppear { withAnimation(.linear(duration: 1.2).repeatForever(autoreverses: false)) { spin = 360 } }
    }

    private func sampleThumb(_ slot: SampleSlot, close: @escaping () -> Void) -> some View {
        ZStack(alignment: .topTrailing) {
            RoundedRectangle(cornerRadius: 16).fill(slot == .cover ? HomeTone.brand : Color.white).frame(width: 80, height: 80)
            VStack(alignment: slot == .cover ? .center : .leading, spacing: slot == .cover ? 4 : 3) {
                switch slot {
                case .cover:
                    Text("示例教材").font(qlutchFont("NotoSansSC-Regular", 7)).foregroundStyle(.white.opacity(0.8))
                    Text("马克思主义\n基本原理").font(qlutchFont("NotoSansSC-SemiBold", 10)).foregroundStyle(.white).multilineTextAlignment(.center)
                case .toc:
                    Text("目录").font(qlutchFont("NotoSansSC-SemiBold", 9)).foregroundStyle(HomeTone.ink)
                    ForEach([54, 64, 48, 58, 42], id: \.self) { width in bar(width) }
                case .page:
                    Rectangle().fill(HomeTone.brand).frame(height: 2)
                    Text("第一章").font(qlutchFont("NotoSansSC-SemiBold", 8)).foregroundStyle(HomeTone.ink)
                    ForEach([64, 58, 62, 44], id: \.self) { width in bar(width) }
                }
            }
            .padding(slot == .cover ? 0 : 8)
            .frame(width: 80, height: 80, alignment: slot == .cover ? .center : .topLeading)
            Button(action: close) {
                Image(systemName: "xmark")
                    .font(.system(size: 8, weight: .bold))
                    .foregroundStyle(QlutchDarkTheme.ink(HomeTone.ink))
                    .frame(width: 20, height: 20)
                    .background(QlutchDarkTheme.surface(Color.white), in: Circle())
            }
            .padding(4)
        }
        .frame(width: 80, height: 80)
    }

    private func bar(_ width: Int) -> some View {
        RoundedRectangle(cornerRadius: 1.5).fill(HomeTone.line).frame(width: CGFloat(width), height: 3)
    }

    private func photoThumb(_ image: UIImage, close: @escaping () -> Void) -> some View {
        ZStack(alignment: .topTrailing) {
            Image(uiImage: image)
                .resizable()
                .scaledToFill()
                .frame(width: 80, height: 80)
                .clipShape(RoundedRectangle(cornerRadius: 16))
            Button(action: close) {
                Image(systemName: "xmark")
                    .font(.system(size: 8, weight: .bold))
                    .foregroundStyle(QlutchDarkTheme.ink(HomeTone.ink))
                    .frame(width: 20, height: 20)
                    .background(QlutchDarkTheme.surface(Color.white), in: Circle())
            }
            .padding(4)
        }
        .frame(width: 80, height: 80)
    }

    private func addTile(action: @escaping () -> Void) -> some View {
        Button(action: action) {
            ZStack {
                RoundedRectangle(cornerRadius: 16).fill(QlutchDarkTheme.surface(Color.white))
                Image(systemName: "plus").font(.system(size: 16, weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(HomeTone.ink))
            }
            .frame(width: 80, height: 80)
        }
    }

    private func entryRow(_ label: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 12) {
                ImportGlyph(name: label)
                    .frame(width: 20, height: 20)
                    .frame(width: 40, height: 40)
                    .background(HomeTone.page, in: Circle())
                Text(label).font(qlutchFont("NotoSansSC-Medium", 16)).foregroundStyle(QlutchDarkTheme.ink(HomeTone.ink))
                Spacer()
            }
            .padding(16)
            .overlay(RoundedRectangle(cornerRadius: 22).stroke(HomeTone.line, lineWidth: 1))
        }
    }

    private var searchField: some View {
        let scale = PublicScale.of(tabContentWidth)
        return SearchCapsule(
            text: state.packQuery,
            placeholder: "搜索知识包",
            onChange: { dispatch(.search($0)) },
            onClear: { dispatch(.search("")) },
            showClear: !state.packQuery.isEmpty,
            scale: scale,
            submitState: true
        )
    }

    private func playButton(_ label: String, enabled: Bool, action: @escaping () -> Void) -> some View {
        Button(action: { if enabled { action() } }) {
            Text(label)
                .font(qlutchFont("NotoSansSC-Medium", 16))
                .foregroundStyle(.white)
                .frame(maxWidth: .infinity)
                .frame(height: 50)
                .background(enabled ? HomeTone.brand : HomeTone.brand.opacity(0.4), in: Capsule())
        }
        .disabled(!enabled)
    }

    private func privacy(_ size: CGFloat) -> some View {
        Text(ImportSheetLogic.privacy)
            .font(qlutchFont("NotoSansSC-Regular", size))
            .foregroundStyle(QlutchDarkTheme.muted(HomeTone.muted))
            .frame(maxWidth: .infinity)
    }

    private func closeButton(_ action: @escaping () -> Void) -> some View {
        CircleIconButton(scale: PublicScale.of(tabContentWidth), action: action) {
            CircleIconMark(kind: .Close)
        }
    }

    private var noteBinding: Binding<String> {
        Binding(get: { state.note }, set: { dispatch(.note($0)) })
    }

    private var videoBinding: Binding<String> {
        Binding(get: { state.videoLink }, set: { dispatch(.video($0)) })
    }

    private var searchBinding: Binding<String> {
        Binding(get: { state.packQuery }, set: { dispatch(.search($0)) })
    }

    private func packColor(_ title: String) -> Color {
        switch title {
        case "英语词汇": return Color(red: 0, green: 191 / 255, blue: 166 / 255)
        case "金字塔原理": return Color(red: 210 / 255, green: 68 / 255, blue: 238 / 255)
        default: return HomeTone.brand
        }
    }

    private func dispatch(_ event: ImportEvent) {
        let (next, command) = ImportSheetLogic.reduce(state, event)
        state = next
        if !next.hasPick {
            payload = Data()
            payloadType = ""
            payloadName = nil
            preview = nil
            shots = []
        }
        guard let command else { return }
        switch command {
        case .dismiss:
            session += 1
            onDismiss()
        case .toastClosed:
            TopToastCenter.shared.showCapsule(ImportSheetLogic.toastClosed)
            onToast(ImportSheetLogic.toastClosed)
        case .pickAlbum:
            guard PhotoQualityCompressor.canAddShot(currentCount: shots.count) else { return }
            showAlbum = true
        case .pickFile:
            showFile = true
        case .capture:
            guard PhotoQualityCompressor.canAddShot(currentCount: shots.count) else { return }
            takePhoto()
        case .submit(let source):
            let captured = session
            let bytes: Data
            let type: String
            let name: String?
            if source == ImportSheetLogic.sourceNote {
                bytes = Data(next.note.trimmingCharacters(in: .whitespacesAndNewlines).utf8)
                type = "text/plain"
                name = nil
            } else {
                bytes = payload
                type = payloadType.isEmpty ? "application/octet-stream" : payloadType
                name = payloadName
            }
            guard !bytes.isEmpty, source == ImportSheetLogic.sourceCamera || source == ImportSheetLogic.sourceFile || source == ImportSheetLogic.sourceNote else {
                dispatch(.finished(false))
                return
            }
            Task {
                let ok = await upload(source: source, type: type, bytes: bytes, name: name)
                await MainActor.run {
                    guard captured == session else { return }
                    dispatch(.finished(ok))
                }
            }
        case .failed:
            TopToastCenter.shared.showCapsule(ImportSheetLogic.toastFailed)
            onToast(ImportSheetLogic.toastFailed)
        case .openAiChat:
            guard !shots.isEmpty else { return }
            let urls: [URL] = shots.prefix(5).compactMap { shot in
                let url = FileManager.default.temporaryDirectory.appendingPathComponent("ai-chat-shot-\(shot.id).jpg")
                do { try shot.data.write(to: url); return url } catch { return nil }
            }
            session += 1
            onOpenAiChat(urls)
            onDismiss()
        case .openRecording(let packId, let title):
            session += 1
            onOpenRecording(packId, title)
            onDismiss()
        }
    }

    private func processIncoming(_ data: Data, type: String, source: String, name: String?) async {
        guard !data.isEmpty else { return }
        let currentCount = await MainActor.run { shots.count }
        let outcome = await Task.detached(priority: .userInitiated) {
            prepareIncoming(data, type: type, source: source, currentCount: currentCount)
        }.value
        await MainActor.run {
            applyIncoming(outcome, source: source, name: name)
        }
    }

    private func applyIncoming(_ outcome: IncomingPhoto, source: String, name: String?) {
        switch outcome {
        case .ignore, .reject:
            return
        case .blurry:
            TopToastCenter.shared.showCapsule(AiChatLogic.blurToast)
        case .file(let bytes, let type):
            accept(bytes: bytes, type: type, source: source, name: name, display: nil, photo: false)
        case .photo(let bytes, let display):
            guard let display, PhotoQualityCompressor.canAddShot(currentCount: shots.count) else { return }
            accept(bytes: bytes, type: "image/jpeg", source: source, name: name, display: display, photo: true)
        }
    }

    /// `accept` only receives already-compressed bytes and a display image. Decode and compress stay off the main actor.
    private func accept(bytes: Data, type: String, source: String, name: String?, display: UIImage?, photo: Bool) {
        guard !bytes.isEmpty else { return }
        payload = bytes
        payloadType = type
        payloadName = name
        preview = display
        if photo, let display {
            shotSerial += 1
            shots.append(ImportShot(id: shotSerial, data: bytes, type: type, name: name, source: source, image: display))
        } else {
            shots = []
        }
        dispatch(.picked(source, photo))
    }

    private func removeShot(_ id: Int) {
        guard !state.busy else { return }
        let remaining = shots.filter { $0.id != id }
        if let last = remaining.last {
            shots = remaining
            payload = last.data
            payloadType = last.type
            payloadName = last.name
            preview = last.image
            dispatch(.focus(last.source))
            return
        }
        shots = []
        for slot in SampleSlot.allCases {
            dispatch(.closeSlot(slot))
        }
    }

    private func takePhoto() {
        guard !capturing else { return }
        switch AVCaptureDevice.authorizationStatus(for: .video) {
        case .authorized:
            cameraGranted = true
            capturing = true
            cameraHandle.capture { data in
                Task { @MainActor in
                    guard !data.isEmpty else {
                        capturing = false
                        return
                    }
                    await processIncoming(data, type: "image/jpeg", source: ImportSheetLogic.sourceCamera, name: nil)
                    capturing = false
                }
            }
        case .notDetermined:
            Task { @MainActor in
                cameraGranted = await AVCaptureDevice.requestAccess(for: .video)
            }
        default:
            cameraGranted = false
        }
    }

    private func refreshCameraAccess() async {
        let status = AVCaptureDevice.authorizationStatus(for: .video)
        if status == .notDetermined {
            cameraGranted = await AVCaptureDevice.requestAccess(for: .video)
        } else {
            cameraGranted = status == .authorized
        }
    }

    private func upload(source: String, type: String, bytes: Data, name: String?) async -> Bool {
        guard !accessToken.isEmpty, !bytes.isEmpty else { return false }
        guard source == ImportSheetLogic.sourceCamera || source == ImportSheetLogic.sourceFile || source == ImportSheetLogic.sourceNote else { return false }
        let api = IdentityClient()
        let packId: String
        if !appendPackId.isEmpty {
            packId = appendPackId
        } else {
            guard case .ok(let pack) = await api.createPack(bearer: accessToken) else { return false }
            packId = pack.pack_id
        }
        guard case .ok(let ticket) = await api.createUploadURL(bearer: accessToken, packId: packId, source: source, contentType: type, byteSize: bytes.count, filename: name),
              let uploadURL = URL(string: ticket.upload_url) else { return false }
        guard case .ok = await api.putMaterial(url: uploadURL, method: ticket.upload_method, headers: ticket.upload_headers, bytes: bytes) else { return false }
        guard case .ok = await api.createImport(key: FlowLogic.newIdempotencyKey(), bearer: accessToken, packId: ticket.pack_id, materialId: ticket.material_id) else { return false }
        return true
    }
}

private enum IncomingPhoto: @unchecked Sendable {
    case ignore
    case reject
    case blurry
    case file(Data, String)
    case photo(Data, UIImage?)
}

/// Heavy image work: sniff, downsample-decode, blur gate, compress, 1400 display image.
private func prepareIncoming(_ data: Data, type: String, source: String, currentCount: Int) -> IncomingPhoto {
    if data.isEmpty { return .ignore }
    let photo = source == ImportSheetLogic.sourceCamera || type.hasPrefix("image/") || PhotoQualityCompressor.isImageData(data)
    if !photo {
        return .file(data, type)
    }
    guard PhotoQualityCompressor.canAddShot(currentCount: currentCount) else { return .ignore }
    let gate = PhotoQualityCompressor.compressOrReject(data)
    guard gate.ok else {
        return gate.reason == .blurry ? .blurry : .reject
    }
    let display = gate.display ?? PhotoQualityCompressor.displayImage(from: gate.bytes)
    return .photo(gate.bytes, display)
}

private struct ImportShot: Identifiable {
    let id: Int
    let data: Data
    let type: String
    let name: String?
    let source: String
    let image: UIImage
}

private struct PickedImage: Transferable, Sendable {
    let data: Data
    static var transferRepresentation: some TransferRepresentation {
        DataRepresentation(importedContentType: .image) { data in
            PickedImage(data: data)
        }
    }
}

private struct TextbookPage: View {
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Text("马克思主义基本原理").font(qlutchFont("NotoSansSC-Medium", 11)).foregroundStyle(HomeTone.muted)
                Spacer()
                Text("12").font(qlutchFont("NotoSansSC-Regular", 11)).foregroundStyle(HomeTone.muted)
            }
            Rectangle().fill(HomeTone.line).frame(height: 1)
            Text("第一章  世界的物质性及发展规律").font(qlutchFont("NotoSansSC-SemiBold", 16)).foregroundStyle(HomeTone.ink)
            Text("一、世界的物质性").font(qlutchFont("NotoSansSC-Medium", 14)).foregroundStyle(HomeTone.ink)
            Text("认识世界，首先要搞清楚物质与意识的关系。本节以短例说明：物质是不依赖于意识、又能为意识所反映的客观实在。这段文字仅作拍照占位，不代表实际课程内容。\n\n学习时可先对照目录里的章节标题，看清整体提纲，再进入各篇论述。")
                .font(qlutchFont("NotoSansSC-Regular", 13))
                .foregroundStyle(HomeTone.ink)
            Text("二、物质的存在方式").font(qlutchFont("NotoSansSC-Medium", 14)).foregroundStyle(HomeTone.ink)
            Text("运动是物质的存在方式和固有属性。下面的例句只用来填充书页版式，帮助识别这是一张已拍下的教材内页。")
                .font(qlutchFont("NotoSansSC-Regular", 13))
                .foregroundStyle(HomeTone.ink)
            Spacer(minLength: 0)
            Text("·  12  ·").font(qlutchFont("NotoSansSC-Regular", 11)).foregroundStyle(HomeTone.muted).frame(maxWidth: .infinity)
        }
        .padding(22)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .background(Color.white, in: RoundedRectangle(cornerRadius: 4))
        .padding(16)
        .shadow(color: Color(red: 32 / 255, green: 36 / 255, blue: 74 / 255).opacity(0.14), radius: 6, y: 4)
    }
}

private struct ImportGlyph: View {
    let name: String
    var body: some View {
        Image(systemName: symbol)
            .font(.system(size: 16, weight: .semibold))
            .foregroundStyle(HomeTone.ink)
    }

    private var symbol: String {
        switch name {
        case "拍照", "相册": return "camera"
        case "PDF", "从文件选择": return "doc"
        case "视频链接", "视频": return "play.rectangle"
        case "ISBN": return "barcode"
        case "书名": return "book"
        case "笔记": return "note.text"
        case "录音": return "mic"
        case "知识包": return "square.stack"
        default: return "plus"
        }
    }
}
