import SwiftUI

struct AiChatView: View {
    let fromFlow: Bool
    let photoURLs: [URL]
    var onBack: () -> Void
    var onDeletedHome: () -> Void
    var onOpenPack: (String) -> Void

    @State private var state = AiChatState()
    @State private var showDelete = false
    @State private var showMore = false
    @State private var showGear = false
    @State private var draft = ""
    @State private var saving = false
    @State private var toast = ""
    @State private var mapTitles: [String] = []

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Button("返回", action: onBack)
                Text(state.title).font(.headline).lineLimit(1)
                Spacer()
                Button("更多") { showMore = true }
            }
            if !photoURLs.isEmpty {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack {
                        ForEach(Array(photoURLs.prefix(5).enumerated()), id: \.offset) { _, url in
                            if let data = try? Data(contentsOf: url), let ui = UIImage(data: data) {
                                Image(uiImage: ui).resizable().scaledToFill()
                                    .frame(width: 64, height: 64).clipShape(RoundedRectangle(cornerRadius: 12))
                            }
                        }
                    }
                }
            }
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    Text("Qlutch AI").foregroundStyle(.secondary)
                    phaseBody
                }
            }
            HStack {
                TextField("我想学...", text: $draft)
                if !draft.isEmpty {
                    Button("发送") { draft = ""; toast = AiChatLogic.toastClosed }
                }
            }
            if fromFlow {
                Text("来自注册拍照（首包引导完成时机待辉确认）").font(.caption).foregroundStyle(.secondary)
            }
            if !toast.isEmpty { Text(toast).foregroundStyle(.red) }
        }
        .padding(16)
        .background(Color(red: 0.97, green: 0.97, blue: 0.98))
        .task {
            try? await Task.sleep(nanoseconds: 900_000_000)
            state = AiChatLogic.afterFirstThought(state, packName: "未命名知识包")
        }
        .confirmationDialog(AiChatLogic.deleteConfirm, isPresented: $showDelete, titleVisibility: .visible) {
            Button("删除", role: .destructive, action: onDeletedHome)
            Button("取消", role: .cancel) {}
        }
        .confirmationDialog("更多", isPresented: $showMore) {
            Button("删除聊天") { showDelete = true }
            Button("取消", role: .cancel) {}
        }
        .task(id: state.jobId + String(describing: state.phase)) { await pollIfNeeded() }
    }

    @ViewBuilder private var phaseBody: some View {
        switch state.phase {
        case .thinkingFirst: Text("思考中…")
        case .landing:
            Text("学习方式")
            modeButton("记忆模式 / 生成题卡", .memory)
            modeButton("笔记 / 生成笔记", .notes)
            modeButton("逐步讲解", .stepByStep)
            if let label = AiChatLogic.primaryLabel(state.mode) {
                Button(label) {
                    if AiChatLogic.notesOrStepToast(state.mode) { toast = AiChatLogic.toastClosed }
                    else { state = AiChatLogic.onStartMemory(state) }
                }
                .buttonStyle(.borderedProminent)
                .tint(Color(red: 0.06, green: 0.09, blue: 0.16))
            }
        case .saveSheet:
            Text("保存题卡到")
            TextField("新知识包名称", text: Binding(get: { state.packName }, set: { state.packName = $0 }))
            HStack {
                Button(saving ? "保存中…" : "保存") { Task { await save() } }.disabled(saving)
                Button("⚙") { showGear.toggle() }
                Button("关闭") { state = AiChatLogic.onCancelSave(state) }
            }
            if showGear { Text("邀请老师一起改 / 学习提醒 / 分享给好友（默认关）").font(.footnote).foregroundStyle(.secondary) }
        case .generatingCards:
            Text("我们来学习 \(state.packName)！")
            Text("正在生成题卡")
            Text("已生成 \(state.generatedCount) 张题卡")
            if !state.latestCardTitle.isEmpty { Text(state.latestCardTitle) }
        case .mapReady:
            Text("我们来学习 \(state.packName)！")
            PublicKnowledgeMap(titles: mapTitles)
            Button("查看知识包") { if !state.packId.isEmpty { onOpenPack(state.packId) } }
                .buttonStyle(.borderedProminent)
                .tint(Color(red: 0.06, green: 0.09, blue: 0.16))
        case .failed:
            Text(AiChatLogic.failGenerate)
            Button("重试") { state.phase = .saveSheet }
        }
    }

    private func modeButton(_ title: String, _ mode: AiChatLearningMode) -> some View {
        Button(title) {
            state.mode = mode
            if AiChatLogic.notesOrStepToast(mode) { toast = AiChatLogic.toastClosed }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding()
        .background(state.mode == mode ? Color(red: 0.91, green: 0.93, blue: 0.98) : Color.white)
        .clipShape(RoundedRectangle(cornerRadius: 16))
    }

    private func save() async {
        saving = true
        defer { saving = false }
        let name = state.packName.isEmpty ? "未命名知识包" : state.packName
        guard let result = await AiChatSave.save(photoURLs: photoURLs, packName: name) else {
            state = AiChatLogic.onFailed(state); return
        }
        state.packName = name
        state = AiChatLogic.onSaved(state, jobId: result.jobId, packId: result.packId)
    }

    private func pollIfNeeded() async {
        guard state.phase == .generatingCards, !state.jobId.isEmpty else { return }
        while !Task.isCancelled {
            try? await Task.sleep(nanoseconds: 1_200_000_000)
            guard let job = await AiChatSave.getJob(jobId: state.jobId) else { continue }
            state = AiChatLogic.onProgress(state, message: job.progressMessage)
            if job.mapReady || job.status.contains("map_ready") {
                mapTitles = await AiChatSave.mapTitles(packId: job.packId)
                state = AiChatLogic.onMapReady(state)
                return
            }
            if job.status.contains("failed") { state = AiChatLogic.onFailed(state); return }
        }
    }
}
