
import SwiftUI
import PhotosUI
import UniformTypeIdentifiers
import AVFoundation
import UIKit

struct ImportSourceItem: Identifiable {
    let id = UUID()
    var kind: String
    var name: String
    var contentType: String
    var bytes: Data
    var source: String
}

@MainActor
final class ImportResultCenter: ObservableObject {
    static let shared = ImportResultCenter()
    @Published var token = ""
    @Published var currentPackId = ""
    @Published var currentPackTitle = ""
    @Published var fileName = ""
    @Published var jobIds: [String] = []
    @Published var steps: [String] = []
    @Published var cardCount: Int?
    @Published var phase = "idle"
    @Published var visible = false
    @Published var dismissed = false
    @Published var leftPage = false
    @Published var quizPackId = ""

    func start(token: String, packId: String, packTitle: String, fileName: String, jobs: [String]) {
        self.token = token
        currentPackId = packId
        currentPackTitle = packTitle
        self.fileName = fileName
        jobIds = jobs
        steps = ["正在整理知识点…"]
        cardCount = nil
        phase = "thinking"
        visible = true
        dismissed = false
        leftPage = false
    }

    func closeDialog() {
        visible = false
        dismissed = true
    }
}

struct ImportResultHost: View {
    @ObservedObject var center = ImportResultCenter.shared
    var onStartQuiz: (String) -> Void

    var body: some View {
        ZStack {
            if center.visible && center.phase != "idle" {
                Color.black.opacity(0.2).ignoresSafeArea()
                VStack(alignment: .leading, spacing: 8) {
                    HStack {
                        Text(center.currentPackTitle).font(.system(size: 16))
                        Spacer()
                        Button("关闭") { center.closeDialog() }
                    }
                    if center.phase == "thinking" {
                        Text("思考中")
                        ForEach(center.steps, id: \.self) { Text($0).font(.system(size: 13)) }
                    } else if center.phase == "success" {
                        Text("\(center.cardCount ?? 0) cards created — import complete")
                        Button("Start quiz") {
                            center.visible = false
                            center.phase = "idle"
                            center.quizPackId = center.currentPackId
                            onStartQuiz(center.currentPackId)
                        }
                    } else if center.phase == "failed" {
                        Text(center.fileName.isEmpty ? "上一次导入的材料，生成题卡失败" : "\(center.fileName)，生成题卡失败")
                    }
                }
                .padding(16)
                .background(Color.white)
                .clipShape(RoundedRectangle(cornerRadius: 24))
                .padding(24)
                .frame(maxHeight: .infinity, alignment: .top)
            }
        }
        .task(id: center.jobIds.joined() + center.phase) {
            guard center.phase == "thinking", !center.jobIds.isEmpty else { return }
            while center.phase == "thinking" {
                let snapshot = await pollJobs(token: center.token, jobs: center.jobIds)
                if !snapshot.steps.isEmpty { center.steps = snapshot.steps }
                if snapshot.failed {
                    let foreground = !center.dismissed && !center.leftPage && center.visible
                    center.phase = "failed"
                    if foreground {
                        center.visible = false
                        TopToastCenter.shared.show(message: "生成失败", kind: .error)
                    } else {
                        center.visible = true
                    }
                    break
                }
                if snapshot.done {
                    center.cardCount = snapshot.cards
                    center.phase = "success"
                    center.visible = true
                    break
                }
                try? await Task.sleep(nanoseconds: 1_200_000_000)
            }
        }
    }
}

private struct JobPoll {
    var done: Bool
    var failed: Bool
    var cards: Int
    var steps: [String]
}

private func pollJobs(token: String, jobs: [String]) async -> JobPoll {
    var cards = 0
    var steps: [String] = []
    var done = true
    for id in jobs {
        let res = await MaterialsLibraryRemote.request("GET", "/v1/knowledge/jobs/\(id)", token: token)
        guard (200..<300).contains(res.0), let obj = try? JSONSerialization.jsonObject(with: Data(res.1.utf8)) as? [String: Any] else {
            return JobPoll(done: false, failed: false, cards: 0, steps: steps)
        }
        let status = obj["status"] as? String ?? ""
        if let arr = obj["thinking_steps"] as? [String] { steps = arr.filter { !$0.isEmpty } }
        if status == "failed_retryable" || status == "failed_terminal" {
            return JobPoll(done: false, failed: true, cards: 0, steps: steps)
        }
        if status != "map_ready" { done = false }
        if let n = obj["card_count"] as? Int { cards += n }
    }
    return JobPoll(done: done, failed: false, cards: cards, steps: steps)
}

@MainActor
enum ImportDraft {
    static var sources: [ImportSourceItem] = []
    static var resumeSave = false
    static var targetId = ""
    static var targetTitle = ""
}

func uploadMaterialBytes(token: String, packId: String, source: ImportSourceItem) async -> String? {
    let body: [String: Any] = [
        "pack_id": packId,
        "source": source.source,
        "content_type": source.contentType,
        "byte_size": source.bytes.count,
        "filename": source.name,
    ]
    let created = await MaterialsLibraryRemote.request("POST", "/v1/knowledge/materials/upload-url", token: token, body: body)
    guard (200..<300).contains(created.0), let obj = try? JSONSerialization.jsonObject(with: Data(created.1.utf8)) as? [String: Any] else { return nil }
    let url = obj["upload_url"] as? String ?? ""
    let materialId = obj["material_id"] as? String ?? ""
    guard !url.isEmpty, !materialId.isEmpty, let putURL = URL(string: url) else { return nil }
    var request = URLRequest(url: putURL)
    request.httpMethod = (obj["upload_method"] as? String).flatMap { $0.isEmpty ? nil : $0 } ?? "PUT"
    if let headers = obj["upload_headers"] as? [String: String] {
        for (key, value) in headers { request.setValue(value, forHTTPHeaderField: key) }
    }
    request.httpBody = source.bytes
    guard let (_, response) = try? await URLSession.shared.data(for: request), let code = (response as? HTTPURLResponse)?.statusCode, (200..<300).contains(code) else { return nil }
    return materialId
}

func startImportJob(token: String, packId: String, materialId: String, targetCards: String, instruction: String, keep: Bool) async -> String? {
    var body: [String: Any] = ["pack_id": packId, "material_id": materialId]
    if let n = Int(targetCards.trimmingCharacters(in: .whitespaces)), n > 0 { body["target_cards"] = n }
    if !instruction.trimmingCharacters(in: .whitespaces).isEmpty { body["ai_instruction"] = instruction.trimmingCharacters(in: .whitespaces) }
    if keep { body["keep_original"] = true }
    let root = ApiConfig.baseURL.absoluteString.hasSuffix("/") ? String(ApiConfig.baseURL.absoluteString.dropLast()) : ApiConfig.baseURL.absoluteString
    guard let url = URL(string: root + "/v1/knowledge/imports") else { return nil }
    var request = URLRequest(url: url)
    request.httpMethod = "POST"
    request.setValue("application/json", forHTTPHeaderField: "Content-Type")
    request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
    request.setValue(UUID().uuidString, forHTTPHeaderField: "Idempotency-Key")
    request.httpBody = try? JSONSerialization.data(withJSONObject: body)
    guard let (data, response) = try? await URLSession.shared.data(for: request) else { return nil }
    let code = (response as? HTTPURLResponse)?.statusCode ?? 0
    guard (200..<300).contains(code), let obj = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else { return nil }
    let job = obj["job_id"] as? String ?? ""
    return job.isEmpty ? nil : job
}

func waitImportJob(token: String, jobId: String) async -> Bool {
    for _ in 0..<90 {
        let res = await MaterialsLibraryRemote.request("GET", "/v1/knowledge/jobs/\(jobId)", token: token)
        if (200..<300).contains(res.0), let obj = try? JSONSerialization.jsonObject(with: Data(res.1.utf8)) as? [String: Any] {
            let status = obj["status"] as? String ?? ""
            if status == "map_ready" { return true }
            if status == "failed_retryable" || status == "failed_terminal" { return false }
        }
        try? await Task.sleep(nanoseconds: 1_000_000_000)
    }
    return false
}

struct MaterialsImportFlow: View {
    let accessToken: String
    let packId: String
    let packTitle: String
    let start: String
    let decks: [LibraryDeck]
    var onNewSubdeck: () -> Void
    var onClose: () -> Void
    var onSubmitted: () -> Void

    @State private var stage = "magic"
    @State private var sources: [ImportSourceItem] = ImportDraft.sources
    @State private var paste = ""
    @State private var photoMenu = false
    @State private var saveInto = ImportDraft.resumeSave
    @State private var settings = false
    @State private var pickDeck = false
    @State private var targetId = ImportDraft.targetId
    @State private var targetTitle = ImportDraft.targetTitle
    @State private var targetCards = ""
    @State private var instruction = ""
    @State private var keepOriginal = false
    @State private var targetOn = true
    @State private var instructionOn = true
    @State private var keepOn = false
    @State private var busy = false
    @State private var photoItem: PhotosPickerItem?
    @State private var showCamera = false
    @State private var showImageFile = false
    @State private var showPDF = false

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            if settings {
                Button("返回") { settings = false }
                Toggle("Target number of cards", isOn: $targetOn)
                if targetOn { TextField("Enter number", text: $targetCards) }
                Toggle("Add instructions to AI", isOn: $instructionOn)
                if instructionOn { TextField("Add any special instructions e.g. topics to focus on", text: $instruction) }
                Toggle("Preserve exact wording", isOn: $keepOn)
                Button("Save") { settings = false }
            } else if pickDeck {
                Button("返回") { pickDeck = false }
                Text("Select deck")
                ForEach(decks) { deck in
                    Button((deck.parent.isEmpty ? "" : "子 ") + deck.title) {
                        targetId = deck.id
                        targetTitle = deck.title
                        pickDeck = false
                    }
                }
                Button("New deck +") { rememberDraft(); onNewSubdeck() }
            } else if saveInto {
                Text("Save cards into")
                Button("设置") { settings = true }
                Button(targetTitle.isEmpty ? packTitle : targetTitle) { pickDeck = true }
                Button("New deck +") { rememberDraft(); onNewSubdeck() }
                Button(busy ? "保存中" : "Save") { submit() }.disabled(busy || sources.isEmpty)
            } else if stage == "paste" {
                Text("Import from notes")
                TextField("Paste your notes...", text: $paste)
                Button("Continue") {
                    guard !paste.isEmpty else { return }
                    add(ImportSourceItem(kind: "note", name: "note", contentType: "text/plain", bytes: Data(paste.utf8), source: "paste_note"))
                }
                Button("关闭", action: onClose)
            } else if stage == "step1" {
                Text("Importing \(sources.count) source")
                ForEach(sources) { source in
                    HStack {
                        Text(source.kind == "pdf" ? "PDF  \(source.name)" : source.kind == "note" ? "note  \(source.name)" : source.name)
                        Spacer()
                        Button("X") {
                            sources.removeAll { $0.id == source.id }
                            ImportDraft.sources = sources
                            if sources.isEmpty { stage = "magic" }
                        }
                    }
                }
                Button("+") {
                    if sources.last?.kind == "photo" { photoMenu = true } else { stage = "magic" }
                }
                if photoMenu { photoChoices }
                Button("Import") { saveInto = true }.disabled(sources.isEmpty)
                Button("关闭", action: onClose)
            } else {
                Text("Magic Import")
                Button("拍照") { photoMenu = true }
                if photoMenu { photoChoices }
                Button("PDF") { showPDF = true }
                Button("笔记") { stage = "paste" }
                Button("关闭", action: onClose)
            }
        }
        .padding(16)
        .background(Color.white)
        .onAppear {
            if targetId.isEmpty { targetId = packId }
            if targetTitle.isEmpty { targetTitle = packTitle }
            if start == "notes" { stage = "paste" }
            if start == "pdf" { showPDF = true }
        }
        .photosPicker(isPresented: $photoPickerShown, selection: $photoItem, matching: .images)
        .onChange(of: photoItem) { _, item in
            guard let item else { return }
            Task {
                if let data = try? await item.loadTransferable(type: Data.self) {
                    add(ImportSourceItem(kind: "photo", name: "照片", contentType: "image/jpeg", bytes: data, source: "camera"))
                }
            }
        }
        .sheet(isPresented: $showCamera) {
            CameraPicker { data in
                add(ImportSourceItem(kind: "photo", name: "照片", contentType: "image/jpeg", bytes: data, source: "camera"))
            }
        }
        .fileImporter(isPresented: $showImageFile, allowedContentTypes: [.image]) { result in
            if case .success(let url) = result { readFile(url, kind: "photo", source: "file", fallback: "image/jpeg") }
        }
        .fileImporter(isPresented: $showPDF, allowedContentTypes: [.pdf]) { result in
            if case .success(let url) = result { readFile(url, kind: "pdf", source: "file", fallback: "application/pdf") }
        }
    }

    @State private var photoPickerShown = false

    private var photoChoices: some View {
        VStack(alignment: .leading) {
            Button("Camera") { showCamera = true }
            Button("Photos") { photoPickerShown = true }
            Button("Image from files") { showImageFile = true }
        }
    }

    private func add(_ source: ImportSourceItem) {
        sources.append(source)
        ImportDraft.sources = sources
        stage = "step1"
        photoMenu = false
    }

    private func rememberDraft() {
        ImportDraft.sources = sources
        ImportDraft.resumeSave = true
    }

    private func readFile(_ url: URL, kind: String, source: String, fallback: String) {
        let access = url.startAccessingSecurityScopedResource()
        defer { if access { url.stopAccessingSecurityScopedResource() } }
        guard let data = try? Data(contentsOf: url) else { return }
        add(ImportSourceItem(kind: kind, name: url.lastPathComponent, contentType: fallback, bytes: data, source: source))
    }

    private func submit() {
        busy = true
        let chosen = sources
        let dest = targetId.isEmpty ? packId : targetId
        let cards = targetOn ? targetCards : ""
        let note = instructionOn ? instruction : ""
        let keep = keepOn
        let first = chosen.first
        let display = (first?.kind == "photo" || first?.kind == "note") ? "" : (first?.name ?? "")
        Task {
            var jobs: [String] = []
            for source in chosen {
                guard let material = await uploadMaterialBytes(token: accessToken, packId: dest, source: source),
                      let job = await startImportJob(token: accessToken, packId: dest, materialId: material, targetCards: cards, instruction: note, keep: keep) else {
                    if jobs.isEmpty {
                        await MainActor.run {
                            busy = false
                            TopToastCenter.shared.show(message: "生成失败", kind: .error)
                        }
                    }
                    break
                }
                jobs.append(job)
                await MainActor.run {
                    ImportResultCenter.shared.start(token: accessToken, packId: packId, packTitle: packTitle, fileName: display, jobs: jobs)
                    onSubmitted()
                }
                if !(await waitImportJob(token: accessToken, jobId: job)) { break }
            }
        }
    }
}

struct CameraPicker: UIViewControllerRepresentable {
    var onImage: (Data) -> Void
    func makeUIViewController(context: Context) -> UIImagePickerController {
        let picker = UIImagePickerController()
        picker.sourceType = UIImagePickerController.isSourceTypeAvailable(.camera) ? .camera : .photoLibrary
        picker.delegate = context.coordinator
        return picker
    }
    func updateUIViewController(_ uiViewController: UIImagePickerController, context: Context) {}
    func makeCoordinator() -> Coordinator { Coordinator(onImage: onImage) }
    final class Coordinator: NSObject, UINavigationControllerDelegate, UIImagePickerControllerDelegate {
        let onImage: (Data) -> Void
        init(onImage: @escaping (Data) -> Void) { self.onImage = onImage }
        func imagePickerController(_ picker: UIImagePickerController, didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey: Any]) {
            if let image = info[.originalImage] as? UIImage, let data = image.jpegData(compressionQuality: 0.9) {
                onImage(data)
            }
            picker.dismiss(animated: true)
        }
    }
}

@MainActor
final class NoteRecorder {
    static let shared = NoteRecorder()
    private var recorder: AVAudioRecorder?
    var file: URL?

    func start() -> Bool {
        let url = FileManager.default.temporaryDirectory.appendingPathComponent("note-record.m4a")
        let settings: [String: Any] = [
            AVFormatIDKey: Int(kAudioFormatMPEG4AAC),
            AVSampleRateKey: 44100,
            AVNumberOfChannelsKey: 1,
            AVEncoderAudioQualityKey: AVAudioQuality.high.rawValue,
        ]
        do {
            try AVAudioSession.sharedInstance().setCategory(.playAndRecord, mode: .default)
            try AVAudioSession.sharedInstance().setActive(true)
            let rec = try AVAudioRecorder(url: url, settings: settings)
            rec.record()
            recorder = rec
            file = url
            return true
        } catch {
            return false
        }
    }

    func pause() { recorder?.pause() }
    func resume() { recorder?.record() }
    func stop() { recorder?.stop() }
    func discard() {
        recorder?.stop()
        recorder = nil
        if let file { try? FileManager.default.removeItem(at: file) }
        file = nil
    }
}

func uploadRecordingFile(token: String, packId: String, file: URL) async -> String? {
    guard let bytes = try? Data(contentsOf: file) else { return nil }
    let body: [String: Any] = [
        "pack_id": packId,
        "source": "recording",
        "content_type": "audio/mp4",
        "byte_size": bytes.count,
        "filename": file.lastPathComponent,
    ]
    let created = await MaterialsLibraryRemote.request("POST", "/v1/knowledge/recordings/upload-url", token: token, body: body)
    guard (200..<300).contains(created.0), let obj = try? JSONSerialization.jsonObject(with: Data(created.1.utf8)) as? [String: Any] else { return nil }
    let url = obj["upload_url"] as? String ?? ""
    let id = obj["material_id"] as? String ?? ""
    guard !url.isEmpty, !id.isEmpty, let putURL = URL(string: url) else { return nil }
    var request = URLRequest(url: putURL)
    request.httpMethod = (obj["upload_method"] as? String).flatMap { $0.isEmpty ? nil : $0 } ?? "PUT"
    if let headers = obj["upload_headers"] as? [String: String] {
        for (key, value) in headers { request.setValue(value, forHTTPHeaderField: key) }
    }
    request.httpBody = bytes
    guard let (_, response) = try? await URLSession.shared.data(for: request), let code = (response as? HTTPURLResponse)?.statusCode, (200..<300).contains(code) else { return nil }
    return id
}
