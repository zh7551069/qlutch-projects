import SwiftUI

struct AiChatView: View {
    let fromFlow: Bool
    let photoURLs: [URL]
    var onBack: () -> Void
    var onDeletedHome: () -> Void
    var onOpenPack: (String) -> Void

    @State private var state = AiChatState()
    @State private var draft = ""
    @State private var toast = ""
    @State private var showDelete = false
    @State private var showMore = false
    @State private var saving = false
    @State private var mapNodes: [PackNodeView] = []

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Button("返回", action: onBack)
                Text(state.title).font(.headline)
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
                    ForEach(state.bubbles) { bubble in
                        HStack {
                            if bubble.fromUser { Spacer(minLength: 40) }
                            Text(bubble.thinking ? "思考中…" : bubble.text)
                                .padding(12)
                                .background(bubble.fromUser ? Color(red: 0.06, green: 0.09, blue: 0.14) : Color.white)
                                .foregroundStyle(bubble.fromUser ? Color.white : Color.primary)
                                .clipShape(RoundedRectangle(cornerRadius: 12))
                            if !bubble.fromUser { Spacer(minLength: 40) }
                        }
                    }
                }
            }
            HStack {
                TextField("我想学...", text: $draft)
                if !draft.isEmpty {
                    Button("发送") { Task { await sendDraft() } }
                        .disabled(state.composerThinking)
                }
            }
            if !toast.isEmpty { Text(toast).foregroundStyle(.red) }
        }
        .padding(16)
        .background(Color(red: 0.97, green: 0.97, blue: 0.98))
        .task { await recognizeOnEnter() }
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
        case .thinkingFirst:
            Text("思考中…")
        case .landing:
            Text("学习方式")
            modeButton("记忆模式", "生成题卡", .memory)
            modeButton("笔记", "生成笔记", .notes)
            modeButton("逐步讲解", nil, .stepByStep)
            if let label = AiChatLogic.primaryLabel(state.mode) {
                Button(label) {
                    if AiChatLogic.notesOrStepToast(state.mode) {
                        toast = AiChatLogic.toastClosed
                    } else {
                        state = AiChatLogic.onStartMemory(state)
                    }
                }
                .buttonStyle(.borderedProminent)
            }
            if !state.packName.isEmpty {
                Text(state.packName).font(.footnote).foregroundStyle(.secondary)
            }
        case .saveSheet:
            Text("保存题卡到")
            TextField("新知识包名称", text: Binding(
                get: { state.packName },
                set: { state.packName = $0 }
            ))
            HStack {
                Button(saving ? "保存中…" : "保存") { Task { await save() } }.disabled(saving)
                Button("取消") { state = AiChatLogic.onCancelSave(state) }
            }
        case .generatingCards:
            Text("我们来学习 \(state.packName)！")
            Text("正在生成题卡…")
            Text("已生成 \(state.generatedCount) 张题卡")
            if !state.latestCardTitle.isEmpty { Text("最新：\(state.latestCardTitle)") }
        case .mapReady:
            Text("我们来学习 \(state.packName)！")
            PublicKnowledgeMap(nodes: mapNodes, scale: 1, showAdd: false, onOpen: { _ in })
            Button("查看知识包") { onOpenPack(state.packId) }
                .buttonStyle(.borderedProminent)
        case .failed:
            Text(AiChatLogic.failGenerate)
            Button("重试") { state.phase = .saveSheet }
        }
    }

    private func modeButton(_ title: String, _ subtitle: String?, _ mode: AiChatLearningMode) -> some View {
        Button {
            state.mode = mode
            if AiChatLogic.notesOrStepToast(mode) { toast = AiChatLogic.toastClosed }
        } label: {
            VStack(alignment: .leading) {
                Text(title)
                if let subtitle { Text(subtitle).font(.footnote).foregroundStyle(.secondary) }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(12)
            .background(Color.white)
            .overlay(RoundedRectangle(cornerRadius: 12).stroke(state.mode == mode ? Color.primary : Color.gray.opacity(0.3)))
        }
        .buttonStyle(.plain)
    }

    private func recognizeOnEnter() async {
        guard let prepared = await AiChatSave.prepareAndRecognize(photoURLs: photoURLs) else {
            toast = AiChatLogic.recognizeFail
            state = AiChatLogic.onFailed(state)
            return
        }
        state = AiChatLogic.afterFirstThought(
            state,
            packName: prepared.title,
            packId: prepared.packId,
            firstMaterialId: prepared.firstMaterialId
        )
    }

    private func save() async {
        saving = true
        defer { saving = false }
        let name = state.packName.isEmpty ? "未命名知识包" : state.packName
        guard let result = await AiChatSave.save(
            photoURLs: photoURLs,
            packName: name,
            packId: state.packId,
            firstMaterialId: state.firstMaterialId
        ) else {
            state = AiChatLogic.onFailed(state)
            return
        }
        state.packName = name
        state = AiChatLogic.onSaved(state, jobId: result.jobId, packId: result.packId)
    }

    private func pollIfNeeded() async {
        guard state.phase == .generatingCards, !state.jobId.isEmpty else { return }
        while !Task.isCancelled {
            try? await Task.sleep(nanoseconds: 1_200_000_000)
            guard let job = await AiChatSave.pollJob(jobId: state.jobId) else { continue }
            state = AiChatLogic.onProgress(state, message: job.progressMessage)
            if AiChatLogic.isCardsComplete(job.progressMessage) {
                mapNodes = await AiChatSave.loadMapNodes(packId: job.packId)
                state = AiChatLogic.onMapReady(state)
                return
            }
            if job.status.contains("failed") {
                state = AiChatLogic.onFailed(state)
                return
            }
        }
    }

    private func sendDraft() async {
        let text = draft.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !text.isEmpty else { return }
        draft = ""
        state.bubbles.append(AiChatBubble(id: UUID().uuidString, fromUser: true, text: text))
        state.composerThinking = true
        let reply = await AiChatSave.aiReply(message: text, packId: state.packId)
        state.composerThinking = false
        state.bubbles.append(AiChatBubble(id: UUID().uuidString, fromUser: false, text: reply ?? AiChatLogic.failGenerate))
    }
}
