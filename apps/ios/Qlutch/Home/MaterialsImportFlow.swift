
import SwiftUI
import PhotosUI
import Photos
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
                GeometryReader { geo in
                    let scale = PublicScale.of(geo.size.width)
                    VStack(alignment: .leading, spacing: bridgePx(10, scale)) {
                        HStack(spacing: bridgePx(9, scale)) {
                            RoundedRectangle(cornerRadius: bridgePx(6, scale)).fill(Color(red: 251/255, green: 147/255, blue: 60/255)).frame(width: bridgePx(24, scale), height: bridgePx(24, scale))
                            Text(center.currentPackTitle).font(.system(size: bridgePx(14, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 18/255, green: 23/255, blue: 38/255))).lineLimit(1)
                            Spacer()
                            Button { center.closeDialog() } label: {
                                BridgeArt(name: "toast-close").frame(width: bridgePx(14, scale), height: bridgePx(14, scale)).frame(width: bridgePx(22, scale), height: bridgePx(22, scale))
                            }.buttonStyle(.plain)
                        }
                        if center.phase == "thinking" {
                            ViewThatFits(in: .vertical) {
                                VStack(alignment: .leading, spacing: bridgePx(10, scale)) {
                                    ForEach(Array(center.steps.enumerated()), id: \.offset) { _, step in
                                        Text(step).font(.system(size: bridgePx(15, scale))).foregroundStyle(QlutchDarkTheme.muted(Color(red: 115/255, green: 120/255, blue: 133/255)))
                                    }
                                }
                                ScrollViewReader { proxy in
                                    ScrollView {
                                        VStack(alignment: .leading, spacing: bridgePx(10, scale)) {
                                            ForEach(Array(center.steps.enumerated()), id: \.offset) { index, step in
                                                Text(step).font(.system(size: bridgePx(15, scale))).foregroundStyle(QlutchDarkTheme.muted(Color(red: 115/255, green: 120/255, blue: 133/255))).id(index)
                                            }
                                        }
                                        .frame(maxWidth: .infinity, alignment: .leading)
                                    }
                                    .onAppear { scrollThinkingToLatest(proxy) }
                                    .onChange(of: center.steps) { _, _ in scrollThinkingToLatest(proxy) }
                                }
                            }
                        } else if center.phase == "success" {
                            ViewThatFits(in: .vertical) {
                                VStack(alignment: .leading, spacing: bridgePx(10, scale)) {
                                    Text("已生成 \(center.cardCount ?? 0) 张题卡，导入完成").font(.system(size: bridgePx(14, scale))).foregroundStyle(QlutchDarkTheme.muted(Color(red: 115/255, green: 120/255, blue: 133/255)))
                                    startLearningButton(scale)
                                }
                                VStack(alignment: .leading, spacing: bridgePx(10, scale)) {
                                    ScrollView {
                                        Text("已生成 \(center.cardCount ?? 0) 张题卡，导入完成").font(.system(size: bridgePx(14, scale))).foregroundStyle(QlutchDarkTheme.muted(Color(red: 115/255, green: 120/255, blue: 133/255)))
                                            .frame(maxWidth: .infinity, alignment: .leading)
                                    }
                                    startLearningButton(scale)
                                }
                            }

                        } else if center.phase == "failed" {
                            ViewThatFits(in: .vertical) {
                                Text(center.fileName.isEmpty ? "上一次导入的材料，生成题卡失败" : "\(center.fileName)，生成题卡失败")
                                    .font(.system(size: bridgePx(14, scale)))
                                    .foregroundStyle(QlutchDarkTheme.muted(Color(red: 115/255, green: 120/255, blue: 133/255)))
                                ScrollView {
                                    Text(center.fileName.isEmpty ? "上一次导入的材料，生成题卡失败" : "\(center.fileName)，生成题卡失败")
                                        .font(.system(size: bridgePx(14, scale)))
                                        .foregroundStyle(QlutchDarkTheme.muted(Color(red: 115/255, green: 120/255, blue: 133/255)))
                                        .frame(maxWidth: .infinity, alignment: .leading)
                                }
                            }
                        }
                    }
                    .padding(.horizontal, bridgePx(16, scale))
                    .padding(.vertical, bridgePx(16, scale))
                    .frame(width: bridgePx(354, scale), height: bridgePx(151, scale), alignment: .topLeading)
                    .background(QlutchDarkTheme.surface(Color.white))
                    .clipShape(RoundedRectangle(cornerRadius: bridgePx(24, scale)))
                    .shadow(color: Color.black.opacity(0.08), radius: bridgePx(8, scale), y: bridgePx(2, scale))
                    .padding(.top, bridgePx(56, scale))
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
                }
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

    private func scrollThinkingToLatest(_ proxy: ScrollViewProxy) {
        guard let last = center.steps.indices.last else { return }
        proxy.scrollTo(last, anchor: .bottom)
    }

    private func startLearningButton(_ scale: CGFloat) -> some View {
        Button {
            center.visible = false
            center.phase = "idle"
            center.quizPackId = center.currentPackId
            onStartQuiz(center.currentPackId)
        } label: {
            HStack(spacing: bridgePx(8, scale)) {
                BridgeArt(name: "quiz-gamepad").frame(width: bridgePx(22, scale), height: bridgePx(22, scale))
                Text("开始学习").font(.system(size: bridgePx(15, scale), weight: .semibold)).foregroundStyle(QlutchDarkTheme.active ? QlutchDarkTheme.ink : .white)
            }
            .frame(maxWidth: .infinity)
            .frame(height: bridgePx(40, scale))
            .background(QlutchDarkTheme.active ? QlutchDarkTheme.page : Color(red: 13/255, green: 20/255, blue: 41/255))
            .clipShape(RoundedRectangle(cornerRadius: bridgePx(20, scale)))
            .overlay(RoundedRectangle(cornerRadius: bridgePx(20, scale)).stroke(QlutchDarkTheme.active ? QlutchDarkTheme.primaryStroke : Color.clear, lineWidth: QlutchDarkTheme.active ? 2 : 0))
        }.buttonStyle(.plain)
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
        let progress = obj["progress_message"] as? String ?? ""
        if status != "map_ready" || !progress.contains("complete=1") { done = false }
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
    let payload = try? JSONSerialization.data(withJSONObject: body)
    // 带登录会话：先取有效 access token（过期先刷新）；401 AUTH_EXPIRED 时再刷新并重试一次（幂等键全程不变）。
    let key = UUID().uuidString
    let effective = await AuthSession.shared.validBearer(token)
    var attempt = await importJobOnce(url, token: effective, payload: payload, key: key)
    if attempt?.0 == 401, let raw = attempt?.1, String(data: raw, encoding: .utf8)?.contains("AUTH_EXPIRED") == true {
        if let fresh = await AuthSession.shared.refresh(stale: effective) {
            attempt = await importJobOnce(url, token: fresh, payload: payload, key: key)
        }
    }
    guard let attempt, (200..<300).contains(attempt.0), let obj = try? JSONSerialization.jsonObject(with: attempt.1) as? [String: Any] else { return nil }
    let job = obj["job_id"] as? String ?? ""
    return job.isEmpty ? nil : job
}

private func importJobOnce(_ url: URL, token: String, payload: Data?, key: String) async -> (Int, Data)? {
    var request = URLRequest(url: url)
    request.httpMethod = "POST"
    request.setValue("application/json", forHTTPHeaderField: "Content-Type")
    request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
    request.setValue(key, forHTTPHeaderField: "Idempotency-Key")
    request.httpBody = payload
    guard let (data, response) = try? await URLSession.shared.data(for: request) else { return nil }
    return ((response as? HTTPURLResponse)?.statusCode ?? 0, data)
}

func waitImportJob(token: String, jobId: String) async -> Bool {
    for _ in 0..<90 {
        let res = await MaterialsLibraryRemote.request("GET", "/v1/knowledge/jobs/\(jobId)", token: token)
        if (200..<300).contains(res.0), let obj = try? JSONSerialization.jsonObject(with: Data(res.1.utf8)) as? [String: Any] {
            let status = obj["status"] as? String ?? ""
            let progress = obj["progress_message"] as? String ?? ""
            if status == "map_ready" && progress.contains("complete=1") { return true }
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
        GeometryReader { geo in
            let scale = PublicScale.of(geo.size.width)
            let sheetTop: CGFloat = settings ? 74 : (pickDeck ? 40 : (saveInto ? 496 : (stage == "paste" ? 140 : (stage == "step1" ? (photoMenu ? 417 : 506) : (photoMenu ? 417 : 278)))))
            let isMagicChoices = !settings && !pickDeck && !saveInto && stage != "paste" && stage != "step1" && !photoMenu
            let isStep1Fixed = !settings && !pickDeck && !saveInto && stage == "step1" && !photoMenu
            let maxSheetHeight = max(0, geo.size.height - bridgePx(sheetTop, scale))
            let step1SheetHeight = min(bridgePx(336, scale), maxSheetHeight)
            let magicSheetHeight = min(bridgePx(564, scale), maxSheetHeight)
            // sheetTop 是弹层满高时的顶边上限；弹层贴屏幕底（键盘上方），内容自适应。
            // 魔法导入三行态固定 564，顶边距卡片 93，卡片下留白 237；其他阶段仍贴底自适应。
            let sheetBody = VStack(alignment: .leading, spacing: (isMagicChoices || isStep1Fixed) ? 0 : bridgePx(12, scale)) {
                if settings {
                    settingsPane(scale)
                } else if pickDeck {
                    pickDeckPane(scale)
                } else if saveInto {
                    saveIntoPane(scale)
                } else if stage == "paste" {
                    pastePane(scale)
                } else if stage == "step1" {
                    stepPane(scale)
                } else {
                    magicPane(scale)
                }
                if isMagicChoices {
                    Spacer(minLength: 0)
                }
            }
            .padding(.horizontal, bridgePx(16, scale))
            .padding(.top, bridgePx(isMagicChoices ? 19 : (isStep1Fixed ? 18 : 16), scale))
            .padding(.bottom, bridgePx(isMagicChoices ? 0 : (isStep1Fixed ? 56 : 24), scale))
            .frame(maxWidth: .infinity, maxHeight: isMagicChoices ? magicSheetHeight : nil, alignment: .topLeading)
            .frame(height: isStep1Fixed ? step1SheetHeight : nil, alignment: .top)
            // 弹层从屏幕底部出现（贴底自适应，与 PublicSheet 半弹框同一模型）：内容短时贴底矮卡，
            // 内容长时顶边最多升到设计上限 sheetTop（相对键盘上方的可见高度），再高就在弹层内滚动。
            Group {
                if isMagicChoices {
                    sheetBody
                } else {
                    ViewThatFits(in: .vertical) {
                        sheetBody
                        ScrollView { sheetBody }
                    }
                }
            }
            .frame(maxWidth: .infinity, maxHeight: isMagicChoices ? magicSheetHeight : maxSheetHeight, alignment: .bottom)
            .background(QlutchDarkTheme.surface(Color.white))
            .clipShape(UnevenRoundedRectangle(topLeadingRadius: bridgePx(28, scale), topTrailingRadius: bridgePx(28, scale)))
            .frame(maxHeight: .infinity, alignment: .bottom)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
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
                    let name = photoDisplayName(for: item)
                    add(ImportSourceItem(kind: "photo", name: name, contentType: "image/jpeg", bytes: data, source: "camera"))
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

    private func titleRow(_ title: String, scale: CGFloat, leading: String, onLeading: @escaping () -> Void, trailing: (() -> AnyView)? = nil) -> some View {
        HStack {
            BridgeCircleButton(scale: scale, icon: leading, action: onLeading)
            HStack(spacing: bridgePx(6, scale)) {
                BridgeArt(name: "pencil").frame(width: bridgePx(20, scale), height: bridgePx(20, scale))
                Text(title).font(.system(size: bridgePx(title == "魔法导入" ? 18 : 17, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 16/255, green: 22/255, blue: 40/255)))
            }
            .frame(maxWidth: .infinity)
            if let trailing {
                trailing()
            } else {
                Color.clear.frame(width: bridgePx(42, scale), height: bridgePx(42, scale))
            }
        }
    }

    private func deckField(scale: CGFloat, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: bridgePx(10, scale)) {
                RoundedRectangle(cornerRadius: bridgePx(4, scale)).fill(Color(red: 252/255, green: 146/255, blue: 58/255)).frame(width: bridgePx(15, scale), height: bridgePx(15, scale))
                Text(targetTitle.isEmpty ? packTitle : targetTitle).font(.system(size: bridgePx(16, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 16/255, green: 22/255, blue: 40/255))).lineLimit(1)
                Spacer()
                BridgeArt(name: "caret-down").frame(width: bridgePx(16, scale), height: bridgePx(16, scale))
            }
            .padding(.horizontal, bridgePx(16, scale))
            .frame(height: bridgePx(50, scale))
            .overlay(RoundedRectangle(cornerRadius: bridgePx(16, scale)).stroke(QlutchDarkTheme.border(Color(red: 226/255, green: 234/255, blue: 240/255)), lineWidth: 1))
        }.buttonStyle(.plain)
    }

    private func newDeckLink(scale: CGFloat) -> some View {
        HStack {
            Spacer()
            Button { rememberDraft(); onNewSubdeck() } label: {
                HStack(spacing: bridgePx(6, scale)) {
                    Text("新建卡组").font(.system(size: bridgePx(13, scale), weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 16/255, green: 22/255, blue: 40/255)))
                    BridgeArt(name: "plus").frame(width: bridgePx(15, scale), height: bridgePx(15, scale))
                }
            }.buttonStyle(.plain)
        }
    }

    @ViewBuilder private func settingsPane(_ scale: CGFloat) -> some View {
        titleRow("保存题卡到", scale: scale, leading: "close", onLeading: { settings = false }, trailing: {
            AnyView(BridgeArt(name: "gear").frame(width: bridgePx(20, scale), height: bridgePx(20, scale)).frame(width: bridgePx(42, scale), height: bridgePx(42, scale)))
        })
        Text("选择卡组").font(.system(size: bridgePx(13, scale), weight: .medium)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 28/255, green: 41/255, blue: 55/255)))
        deckField(scale: scale) { settings = false; pickDeck = true }
        newDeckLink(scale: scale)
        Color(red: 223/255, green: 230/255, blue: 235/255).frame(height: bridgePx(1, scale))
        BridgeSettingRow(label: "目标题卡数", on: targetOn, scale: scale) { targetOn.toggle() }
        if targetOn {
            TextField("输入数字", text: $targetCards)
                .keyboardType(.numberPad)
                .font(.system(size: bridgePx(15, scale)))
                .foregroundStyle(QlutchDarkTheme.ink(Color(red: 16/255, green: 22/255, blue: 40/255)))
                .padding(.horizontal, bridgePx(16, scale))
                .frame(height: bridgePx(52, scale))
                .overlay(RoundedRectangle(cornerRadius: bridgePx(18, scale)).stroke(QlutchDarkTheme.border(Color(red: 236/255, green: 238/255, blue: 242/255)), lineWidth: 1))
        }
        BridgeSettingRow(label: "给 AI 添加说明", on: instructionOn, scale: scale) { instructionOn.toggle() }
        if instructionOn {
            TextField("可填写希望关注的主题等补充说明", text: $instruction, axis: .vertical)
                .font(.system(size: bridgePx(15, scale)))
                .foregroundStyle(QlutchDarkTheme.ink(Color(red: 16/255, green: 22/255, blue: 40/255)))
                .padding(bridgePx(16, scale))
                .frame(height: bridgePx(116, scale), alignment: .topLeading)
                .overlay(RoundedRectangle(cornerRadius: bridgePx(18, scale)).stroke(QlutchDarkTheme.border(Color(red: 236/255, green: 238/255, blue: 242/255)), lineWidth: 1))
        }
        BridgeSettingRow(label: "保留原文", on: keepOn, scale: scale) {
            keepOn.toggle()
            keepOriginal = keepOn
        }
        BridgePrimaryButton(label: "保存", scale: scale) { settings = false }
    }

    @ViewBuilder private func pickDeckPane(_ scale: CGFloat) -> some View {
        BridgeSheetHeader(title: "选择卡组", scale: scale, onClose: { pickDeck = false })
        HStack(spacing: bridgePx(12, scale)) {
            BridgeArt(name: "folder-plus").frame(width: bridgePx(18, scale), height: bridgePx(18, scale))
            Text("我的卡组").font(.system(size: bridgePx(16, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 0/255, green: 0/255, blue: 7/255)))
        }
        ForEach(decks) { deck in
            Button {
                targetId = deck.id
                targetTitle = deck.title
                pickDeck = false
            } label: {
                HStack(spacing: bridgePx(16, scale)) {
                    RoundedRectangle(cornerRadius: bridgePx(4, scale)).fill(deck.parent.isEmpty ? Color(red: 251/255, green: 147/255, blue: 60/255) : Color(red: 163/255, green: 230/255, blue: 54/255)).frame(width: bridgePx(16, scale), height: bridgePx(16, scale))
                    Text(deck.title).font(.system(size: bridgePx(16, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 0/255, green: 0/255, blue: 6/255)))
                    Spacer()
                }.frame(height: bridgePx(40, scale))
            }.buttonStyle(.plain)
        }
        newDeckLink(scale: scale)
    }

    @ViewBuilder private func saveIntoPane(_ scale: CGFloat) -> some View {
        titleRow("保存题卡到", scale: scale, leading: "close", onLeading: onClose, trailing: {
            AnyView(Button { settings = true } label: {
                BridgeArt(name: "gear").frame(width: bridgePx(20, scale), height: bridgePx(20, scale)).frame(width: bridgePx(42, scale), height: bridgePx(42, scale))
            }.buttonStyle(.plain))
        })
        Text("选择卡组").font(.system(size: bridgePx(13, scale), weight: .medium)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 28/255, green: 41/255, blue: 55/255)))
        deckField(scale: scale) { pickDeck = true }
        newDeckLink(scale: scale)
        BridgePrimaryButton(label: busy ? "保存中" : "保存", scale: scale, enabled: !busy && !sources.isEmpty, color: Color(red: 16/255, green: 20/255, blue: 40/255)) { submit() }
    }

    @ViewBuilder private func pastePane(_ scale: CGFloat) -> some View {
        BridgeSheetHeader(title: "从笔记导入", scale: scale, onClose: onClose)
        ZStack(alignment: .topLeading) {
            if paste.isEmpty {
                Text("在这里粘贴笔记…").font(.system(size: bridgePx(16, scale))).foregroundStyle(QlutchDarkTheme.muted(Color(red: 128/255, green: 139/255, blue: 156/255))).padding(bridgePx(16, scale))
            }
            TextEditor(text: $paste)
                .font(.system(size: bridgePx(16, scale)))
                .scrollContentBackground(.hidden)
                .padding(bridgePx(10, scale))
        }
        .frame(height: bridgePx(206, scale))
        .background(QlutchDarkTheme.surface(Color(red: 251/255, green: 251/255, blue: 252/255)))
        .clipShape(RoundedRectangle(cornerRadius: bridgePx(22, scale)))
        .overlay(RoundedRectangle(cornerRadius: bridgePx(22, scale)).stroke(QlutchDarkTheme.border(Color(red: 229/255, green: 232/255, blue: 237/255)), lineWidth: 1))
        BridgePrimaryButton(label: "继续", scale: scale, enabled: !paste.isEmpty, color: Color(red: 13/255, green: 20/255, blue: 41/255)) {
            add(ImportSourceItem(kind: "note", name: "note", contentType: "text/plain", bytes: Data(paste.utf8), source: "paste_note"))
        }
    }

    @ViewBuilder private func stepPane(_ scale: CGFloat) -> some View {
        Step1TitleRow(scale: scale, title: "正在导入 \(sources.count) 个来源", onClose: onClose)
        if !photoMenu {
            Color.clear.frame(height: bridgePx(32, scale))
        }
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: bridgePx(8, scale)) {
                ForEach(sources) { source in
                    ZStack(alignment: .topTrailing) {
                        Group {
                            if source.kind == "photo" {
                                if let image = UIImage(data: source.bytes) {
                                    Image(uiImage: image)
                                        .resizable()
                                        .scaledToFill()
                                        .frame(width: bridgePx(98, scale), height: bridgePx(98, scale))
                                        .clipped()
                                } else {
                                    Color.clear
                                        .frame(width: bridgePx(98, scale), height: bridgePx(98, scale))
                                }
                            } else {
                                VStack(spacing: bridgePx(6, scale)) {
                                    BridgeArt(name: source.kind == "pdf" ? "pdf-icon" : (source.kind == "note" ? "ill-notes" : "ill-import"))
                                        .frame(width: bridgePx(source.kind == "pdf" ? 32 : 36, scale), height: bridgePx(source.kind == "pdf" ? 32 : 36, scale))
                                    Text(source.name).font(.system(size: bridgePx(11, scale))).foregroundStyle(QlutchDarkTheme.ink(Color(red: 20/255, green: 26/255, blue: 41/255))).lineLimit(2).multilineTextAlignment(.center)
                                }
                                .padding(bridgePx(8, scale))
                                .frame(width: bridgePx(98, scale), height: bridgePx(98, scale))
                            }
                        }
                        .frame(width: bridgePx(98, scale), height: bridgePx(98, scale))
                        .background(QlutchDarkTheme.surface(Color(red: 247/255, green: 248/255, blue: 250/255)))
                        .clipShape(RoundedRectangle(cornerRadius: bridgePx(22, scale)))
                        Button {
                            sources.removeAll { $0.id == source.id }
                            ImportDraft.sources = sources
                            if sources.isEmpty { stage = "step1" }
                        } label: {
                            BridgeArt(name: "close").frame(width: bridgePx(12, scale), height: bridgePx(12, scale)).frame(width: bridgePx(28, scale), height: bridgePx(28, scale)).background(QlutchDarkTheme.surface(Color.white)).clipShape(Circle())
                        }
                        .buttonStyle(.plain)
                        .padding(bridgePx(6, scale))
                    }
                }
                Button {
                    if sources.last?.kind == "photo" { photoMenu = true } else { stage = "magic" }
                } label: {
                    Text("+").font(.system(size: bridgePx(40, scale))).foregroundStyle(QlutchDarkTheme.ink(Color(red: 20/255, green: 26/255, blue: 41/255)))
                        .frame(width: bridgePx(95, scale), height: bridgePx(98, scale))
                        .overlay(RoundedRectangle(cornerRadius: bridgePx(22, scale)).stroke(QlutchDarkTheme.border(Color(red: 229/255, green: 229/255, blue: 232/255)), lineWidth: 1))
                }.buttonStyle(.plain)
            }
        }
        if photoMenu {
            BridgeOptionList(scale: scale, labels: ["拍照", "相册", "从文件选择"]) { index in
                if index == 0 { showCamera = true }
                else if index == 1 { photoPickerShown = true }
                else { showImageFile = true }
            }
        }
        if !photoMenu {
            Color.clear.frame(height: bridgePx(40, scale))
        }
        BridgePrimaryButton(label: "导入", scale: scale, enabled: !sources.isEmpty) { saveInto = true }
    }

    @ViewBuilder private func magicPane(_ scale: CGFloat) -> some View {
        MagicImportTitleRow(scale: scale, onClose: onClose)
        if photoMenu {
            BridgeOptionList(scale: scale, labels: ["拍照", "相册", "从文件选择"]) { index in
                if index == 0 { showCamera = true }
                else if index == 1 { photoPickerShown = true }
                else { showImageFile = true }
            }
        } else {
            Color.clear.frame(height: bridgePx(32, scale))
            VStack(spacing: 0) {
                MagicImportRow(label: "拍摄你的笔记", icon: "mi-scan", scale: scale, pdfBadge: false) { photoMenu = true }
                Color(red: 233/255, green: 238/255, blue: 242/255).frame(height: bridgePx(1, scale))
                MagicImportRow(label: "PDF", icon: "mi-pdf", scale: scale, pdfBadge: true) { showPDF = true }
                Color(red: 233/255, green: 238/255, blue: 242/255).frame(height: bridgePx(1, scale))
                MagicImportRow(label: "粘贴笔记", icon: "mi-paste", scale: scale, pdfBadge: false) { stage = "paste" }
            }
            .overlay(RoundedRectangle(cornerRadius: bridgePx(18, scale), style: .circular).stroke(QlutchDarkTheme.border(Color(red: 225/255, green: 232/255, blue: 239/255)), lineWidth: bridgePx(1, scale)))
            .clipShape(RoundedRectangle(cornerRadius: bridgePx(18, scale), style: .circular))
        }
    }

    private struct Step1TitleRow: View {
        let scale: CGFloat
        let title: String
        let onClose: () -> Void
        var body: some View {
            ZStack {
                HStack(spacing: bridgePx(6, scale)) {
                    BridgeArt(name: "mi-wand").frame(width: bridgePx(24, scale), height: bridgePx(24, scale))
                    Text(title).font(.system(size: bridgePx(18, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 10/255, green: 15/255, blue: 31/255)))
                }
                HStack {
                    Spacer(minLength: 0)
                    Button(action: onClose) {
                        BridgeArt(name: "mi-close-x")
                            .frame(width: bridgePx(10, scale), height: bridgePx(10, scale))
                            .frame(width: bridgePx(42, scale), height: bridgePx(42, scale))
                            .overlay(Circle().stroke(QlutchDarkTheme.border(Color(red: 230/255, green: 232/255, blue: 237/255)), lineWidth: bridgePx(1, scale)))
                    }
                    .buttonStyle(.plain)
                }
            }
            .frame(height: bridgePx(42, scale))
        }
    }

    private struct MagicImportTitleRow: View {
        let scale: CGFloat
        let onClose: () -> Void
        var body: some View {
            ZStack {
                HStack(spacing: bridgePx(6.1, scale)) {
                    BridgeArt(name: "mi-wand").frame(width: bridgePx(24, scale), height: bridgePx(24, scale))
                    Text("魔法导入").font(.system(size: bridgePx(18, scale), weight: .bold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 5/255, green: 13/255, blue: 31/255)))
                }
                .offset(x: bridgePx(6.95, scale))
                HStack {
                    Spacer(minLength: 0)
                    Button(action: onClose) {
                        BridgeArt(name: "mi-close-x")
                            .frame(width: bridgePx(10, scale), height: bridgePx(10, scale))
                            .frame(width: bridgePx(42, scale), height: bridgePx(42, scale))
                            .overlay(Circle().stroke(QlutchDarkTheme.border(Color(red: 230/255, green: 232/255, blue: 237/255)), lineWidth: bridgePx(1, scale)))
                    }
                    .buttonStyle(.plain)
                }
            }
            .frame(height: bridgePx(42, scale))
        }
    }

    private struct MagicImportRow: View {
        let label: String
        let icon: String
        let scale: CGFloat
        let pdfBadge: Bool
        let action: () -> Void
        var body: some View {
            Button(action: action) {
                HStack(spacing: bridgePx(14, scale)) {
                    if pdfBadge {
                        BridgeArt(name: icon).frame(width: bridgePx(36, scale), height: bridgePx(36, scale))
                    } else {
                        BridgeArt(name: icon)
                            .frame(width: bridgePx(22, scale), height: bridgePx(22, scale))
                            .frame(width: bridgePx(38, scale), height: bridgePx(38, scale))
                            .background(QlutchDarkTheme.surface(Color(red: 244/255, green: 246/255, blue: 248/255)))
                            .clipShape(Circle())
                    }
                    Text(label).font(.system(size: bridgePx(16, scale), weight: .semibold)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 5/255, green: 13/255, blue: 31/255)))
                    Spacer(minLength: 0)
                    BridgeArt(name: "mi-chevron")
                        .frame(width: bridgePx(7, scale), height: bridgePx(12, scale))
                        .padding(.trailing, bridgePx(28, scale))
                }
                .padding(.leading, bridgePx(16, scale))
                .frame(height: bridgePx(232.0 / 3.0, scale))
            }
            .buttonStyle(.plain)
        }
    }

    @State private var photoPickerShown = false

    private var photoChoices: some View {
        VStack(alignment: .leading) {
            Button("拍照") { showCamera = true }
            Button("相册") { photoPickerShown = true }
            Button("从文件选择") { showImageFile = true }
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

    private func photoDisplayName(for item: PhotosPickerItem) -> String {
        if let id = item.itemIdentifier {
            let assets = PHAsset.fetchAssets(withLocalIdentifiers: [id], options: nil)
            if let asset = assets.firstObject {
                let resources = PHAssetResource.assetResources(for: asset)
                if let name = resources.first?.originalFilename, !name.isEmpty {
                    return name
                }
            }
        }
        return "照片"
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
