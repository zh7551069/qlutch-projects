import SwiftUI
import UIKit

enum PracticeRules {
    static let loading = "加载中"
    static let mode = "强化记忆"
    static let next = "下一题"
    static let submit = "提交"
    static let pending = "功能待开始"
    static let cooldown = "30 分钟后将恢复专注心"
    static let focusTitle = "专注心耗尽"
    static let skipCoins = "花费 2000 金币跳过"
    static let openVip = "开通 VIP"
    static let continueTitle = "继续"
    static let hard = "来一轮艰难模式"
    static let speed = "来一轮竞速模式"
    static let challenge = "用这套卡组挑战好友"
    static let hint = "提示"
    static let answer = "答案"
    static let solution = "解答"
    static let askFriend = "求助好友"
    static let share = "分享"
    static let follow = "追问"
    static let plain = "小白解答"
    static let experience = "经验"
    static let alphaFailed = "无法解出奔跑动画的透明通道"
    static let noCurrent = "当前没有要攻克的知识点"

    static func primaryLabel(isLast: Bool) -> String { isLast ? submit : next }
    static func primaryEnabled(selectedCount: Int) -> Bool { selectedCount >= 1 }
    static func showConfetti(reduceMotion: Bool) -> Bool { !reduceMotion }
    static func progress(answered: Int, total: Int) -> String { "\(answered) / \(total)" }
    static func elapsedLabel(_ ms: Int) -> String {
        let seconds = max(0, ms / 1000)
        return String(format: "%d:%02d", seconds / 60, seconds % 60)
    }
    static func crystalLabel(_ state: String) -> String {
        switch state {
        case "mastered": return "掌握"
        case "half_cleared": return "擦到一半"
        default: return state
        }
    }
    static func trail(_ nodes: [PackNodeView], nodeId: String) -> String {
        guard let point = nodes.first(where: { $0.id == nodeId }) else { return "" }
        let chapter = nodes.first { $0.id == point.parentId }
        let pack = chapter.flatMap { chapter in nodes.first { $0.id == chapter.parentId } }
        return [pack?.title, chapter?.title, point.title].compactMap { $0 }.filter { !$0.isEmpty }.joined(separator: " · ")
    }
}

private struct PracticeFailure: Decodable {
    struct Body: Decodable { let message: String }
    let error: Body
}

enum PracticeRemote {
    static func generate(accessToken: String, packId: String) async -> Bool {
        let body = try? JSONEncoder().encode(PracticeCardGenerationRequest(node_id: nil))
        guard let call = await send("POST", "/v1/knowledge/packs/\(encoded(packId))/practice-card-generations", body, accessToken, "gen-\(packId)"),
              call.status == 200 || call.status == 202,
              let job = try? JSONDecoder().decode(PracticeCardGenerationJob.self, from: call.data) else { return false }
        return job.status == "succeeded"
    }

    static func start(accessToken: String, packId: String, nodeId: String) async -> Result<PracticeSession, String> {
        let body = try? JSONEncoder().encode(PracticeSessionCreateRequest(node_id: nodeId))
        guard let call = await send("POST", "/v1/knowledge/packs/\(encoded(packId))/practice-sessions", body, accessToken, UUID().uuidString) else {
            return .failure("服务暂时不可用")
        }
        guard call.status == 200 || call.status == 201, let session = try? JSONDecoder().decode(PracticeSession.self, from: call.data) else {
            return .failure(message(call.data))
        }
        return .success(session)
    }

    static func answer(accessToken: String, sessionId: String, cardId: String, optionId: String?, action: String) async -> Result<PracticeAnswerResponse, String> {
        let body = try? JSONEncoder().encode(PracticeAnswerRequest(card_id: cardId, option_id: optionId, action: action))
        return decode(await send("POST", "/v1/knowledge/practice-sessions/\(encoded(sessionId))/answers", body, accessToken, UUID().uuidString), as: PracticeAnswerResponse.self)
    }

    static func judge(accessToken: String, sessionId: String, cardId: String, optionId: String) async -> Result<PracticeAnswerResponse, String> {
        await answer(accessToken: accessToken, sessionId: sessionId, cardId: cardId, optionId: optionId, action: "judge")
    }

    static func reveal(accessToken: String, sessionId: String, cardId: String) async -> Result<PracticeAnswerResponse, String> {
        await answer(accessToken: accessToken, sessionId: sessionId, cardId: cardId, optionId: nil, action: "reveal")
    }

    static func advance(accessToken: String, sessionId: String, cardId: String) async -> Result<PracticeAnswerResponse, String> {
        await answer(accessToken: accessToken, sessionId: sessionId, cardId: cardId, optionId: nil, action: "advance")
    }

    static func hint(accessToken: String, sessionId: String, cardId: String) async -> Result<PracticeHintResponse, String> {
        let body = try? JSONEncoder().encode(PracticeCardRefRequest(card_id: cardId))
        return decode(await send("POST", "/v1/knowledge/practice-sessions/\(encoded(sessionId))/hints", body, accessToken, UUID().uuidString), as: PracticeHintResponse.self)
    }

    static func solution(accessToken: String, sessionId: String, cardId: String) async -> Result<PracticeSolutionResponse, String> {
        let body = try? JSONEncoder().encode(PracticeCardRefRequest(card_id: cardId))
        return decode(await send("POST", "/v1/knowledge/practice-sessions/\(encoded(sessionId))/solutions", body, accessToken, UUID().uuidString), as: PracticeSolutionResponse.self)
    }

    static func followup(accessToken: String, sessionId: String, cardId: String, question: String) async -> Result<PracticeSolutionResponse, String> {
        let body = try? JSONEncoder().encode(PracticeSolutionFollowupRequest(card_id: cardId, question: question))
        return decode(await send("POST", "/v1/knowledge/practice-sessions/\(encoded(sessionId))/solution-followups", body, accessToken, UUID().uuidString), as: PracticeSolutionResponse.self)
    }

    static func result(accessToken: String, sessionId: String) async -> Result<PracticeSessionResult, String> {
        decode(await send("GET", "/v1/knowledge/practice-sessions/\(encoded(sessionId))/result", nil, accessToken, nil), as: PracticeSessionResult.self)
    }

    static func focusSkip(accessToken: String, sessionId: String, method: String) async -> String {
        let body = try? JSONEncoder().encode(PracticeFocusSkipRequest(method: method))
        let call = await send("POST", "/v1/knowledge/practice-sessions/\(encoded(sessionId))/focus-skips", body, accessToken, nil)
        return message(call?.data ?? Data())
    }

    private static func decode<T: Decodable>(_ call: PracticeHTTP?, as type: T.Type) -> Result<T, String> {
        guard let call else { return .failure("服务暂时不可用") }
        guard call.status == 200, let value = try? JSONDecoder().decode(T.self, from: call.data) else { return .failure(message(call.data)) }
        return .success(value)
    }

    private static func send(_ method: String, _ path: String, _ body: Data?, _ bearer: String, _ idempotencyKey: String?) async -> PracticeHTTP? {
        let root = ApiConfig.baseURL.absoluteString.hasSuffix("/") ? String(ApiConfig.baseURL.absoluteString.dropLast()) : ApiConfig.baseURL.absoluteString
        guard let url = URL(string: root + path) else { return nil }
        var request = URLRequest(url: url)
        request.httpMethod = method
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        request.setValue("Bearer \(bearer)", forHTTPHeaderField: "Authorization")
        if let idempotencyKey, !idempotencyKey.isEmpty { request.setValue(idempotencyKey, forHTTPHeaderField: "Idempotency-Key") }
        if let body {
            request.httpBody = body
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        }
        guard let (data, response) = try? await URLSession.shared.data(for: request), let http = response as? HTTPURLResponse else { return nil }
        return PracticeHTTP(status: http.statusCode, data: data)
    }

    private static func message(_ data: Data) -> String {
        (try? JSONDecoder().decode(PracticeFailure.self, from: data))?.error.message ?? "服务暂时不可用"
    }

    private static func encoded(_ value: String) -> String {
        value.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? value
    }
}

private struct PracticeHTTP {
    let status: Int
    let data: Data
}

private enum PracticePhase { case loading, failed, question, result, solution }

struct PracticeFlow: View {
    let accessToken: String
    let packId: String
    let nodes: [PackNodeView]
    let onLeave: () -> Void

    @State private var phase = PracticePhase.loading
    @State private var failure = ""
    @State private var session: PracticeSession?
    @State private var cardIndex = 0
    @State private var selected: Set<String> = []
    @State private var judged: PracticeAnswerResponse?
    @State private var hints: [String: String] = [:]
    @State private var hintLeft = 0
    @State private var solutionLeft = 0
    @State private var result: PracticeSessionResult?
    @State private var solutionText = ""
    @State private var solutionCard = ""
    @State private var followup = ""
    @State private var focusOpen = false
    @State private var comboOpen = false
    @State private var pending = ""
    @State private var elapsed = 0
    @State private var frame = 0
    @State private var glyph = 0
    @State private var frames: [UIImage] = []

    private var nodeId: String? { nodes.first { $0.kind == "point" && $0.isCurrent }?.id }
    private var reduceMotion: Bool { UIAccessibility.isReduceMotionEnabled }

    var body: some View {
        ZStack(alignment: .top) {
            (phase == .loading ? Color(red: 242 / 255, green: 245 / 255, blue: 247 / 255) : Color(red: 244 / 255, green: 246 / 255, blue: 251 / 255)).ignoresSafeArea()
            switch phase {
            case .loading: loadingPage
            case .failed: failedPage
            case .question: questionPage
            case .result: resultPage
            case .solution: solutionPage
            }
            if focusOpen { focusSheet }
            if comboOpen { comboCard }
            if !pending.isEmpty {
                Text(pending).font(qlutchFont("NotoSansSC-SemiBold", 14)).foregroundStyle(.white)
                    .padding(.horizontal, 16).padding(.vertical, 10).background(Color(red: 30 / 255, green: 36 / 255, blue: 51 / 255), in: Capsule())
                    .padding(.top, 72).onTapGesture { pending = "" }
            }
        }
        .task { await boot() }
        .task(id: phase) { await animate() }
    }

    private func boot() async {
        frames = PracticeFrames.load()
        guard let nodeId else {
            failure = PracticeRules.noCurrent
            phase = .failed
            return
        }
        switch await PracticeRemote.start(accessToken: accessToken, packId: packId, nodeId: nodeId) {
        case .failure(let message):
            failure = message
            phase = .failed
        case .success(let opened):
            session = opened
            cardIndex = max(0, opened.cards.firstIndex { $0.card_id == opened.current_card_id } ?? 0)
            hintLeft = opened.hint_remaining_today
            solutionLeft = opened.solution_remaining_today
            elapsed = opened.elapsed_ms
            phase = .question
        }
    }

    private func animate() async {
        guard phase == .loading else { return }
        while !Task.isCancelled && phase == .loading {
            try? await Task.sleep(nanoseconds: 40_000_000)
            if !frames.isEmpty { frame = (frame + 1) % frames.count }
            if frame % 10 == 0 { glyph = (glyph + 1) % 3 }
        }
    }

    private var loadingPage: some View {
        VStack {
            HStack { back; Spacer() }
            HStack(spacing: 4) {
                ForEach(Array(PracticeRules.loading.enumerated()), id: \.offset) { index, char in
                    Text(String(char)).font(qlutchFont("NotoSansSC-SemiBold", index == glyph ? 36 : 28))
                }
            }.padding(.top, 36)
            if frames.isEmpty {
                Text(PracticeRules.alphaFailed).padding(.top, 24)
            } else {
                Image(uiImage: frames[frame]).resizable().scaledToFit().padding()
            }
            Spacer()
        }.padding(16)
    }

    private var failedPage: some View {
        VStack(alignment: .leading) {
            back
            Text(failure).font(qlutchFont("NotoSansSC-SemiBold", 18)).padding(.top, 28)
            Spacer()
        }.padding(16)
    }

    @ViewBuilder private var questionPage: some View {
        if let session, session.cards.indices.contains(cardIndex) {
            let card = session.cards[cardIndex]
            let enabled = PracticeRules.primaryEnabled(selectedCount: selected.count) && judged?.card_id != card.card_id
            VStack(spacing: 10) {
                HStack {
                    back
                    Text(PracticeRules.mode).font(qlutchFont("NotoSansSC-SemiBold", 16))
                    Spacer()
                    Text(PracticeRules.progress(answered: session.answered_count, total: session.total_count)).foregroundStyle(.secondary)
                }
                HStack {
                    chip(PracticeRules.elapsedLabel(elapsed))
                    chip("专注 \(judged?.focus_remaining ?? session.focus_remaining)")
                    chip("连击 \(judged?.combo ?? session.combo)")
                    chip("0 \(PracticeRules.experience)")
                }
                ScrollView {
                    VStack(alignment: .leading, spacing: 10) {
                        Text(PracticeRules.trail(nodes, nodeId: session.node_id)).foregroundStyle(.secondary)
                        HStack {
                            Text("新题").foregroundStyle(Color(red: 31 / 255, green: 169 / 255, blue: 122 / 255))
                            Spacer()
                            Text(card.type_label ?? PracticeRules.mode).padding(.horizontal, 8).padding(.vertical, 4).background(Color(red: 228 / 255, green: 222 / 255, blue: 1), in: Capsule())
                        }
                        Text("提示剩余 \(hintLeft) · 解答剩余 \(solutionLeft)").font(qlutchFont("NotoSansSC-Regular", 12)).foregroundStyle(.secondary)
                        Text(card.stem).font(qlutchFont("NotoSansSC-SemiBold", 22))
                        if let hint = hints[card.card_id] { Text(hint).foregroundStyle(.secondary) }
                        ForEach(card.options, id: \.option_id) { option in
                            let verdict = judged?.option_verdicts.first(where: { $0.option_id == option.option_id })
                            Button { toggle(option.option_id, card) } label: {
                                HStack {
                                    Text(option.text).foregroundStyle(Color(red: 30 / 255, green: 36 / 255, blue: 51 / 255))
                                    Spacer()
                                    if verdict?.is_correct == true { Text("✓").foregroundStyle(.green) }
                                    if verdict?.selected == true && verdict?.is_correct == false { Text("×").foregroundStyle(.red) }
                                }.padding(16).frame(maxWidth: .infinity, alignment: .leading)
                                    .background(optionColor(option.option_id, verdict), in: RoundedRectangle(cornerRadius: 16))
                            }
                        }
                    }
                }
                if judged != nil { Text(judged?.correct == true ? "答对" : "专注 -1") }
                HStack {
                    tool(PracticeRules.hint) { Task { await askHint(session, card) } }
                    tool(PracticeRules.answer) { pending = PracticeRules.pending }
                }
                HStack {
                    tool(PracticeRules.solution) { Task { await openSolution(session, card) } }
                    tool(PracticeRules.askFriend) { pending = PracticeRules.pending }
                }
                Button(PracticeRules.primaryLabel(isLast: card.is_last)) { Task { await submit(session, card) } }
                    .disabled(!enabled)
                    .font(qlutchFont("NotoSansSC-SemiBold", 16)).foregroundStyle(.white)
                    .frame(maxWidth: 240, maxHeight: 205).frame(height: 50)
                    .background(enabled ? Color(red: 108 / 255, green: 92 / 255, blue: 231 / 255) : Color.gray, in: Capsule())
            }.padding(16)
        }
    }

    private var resultPage: some View {
        ScrollView {
            VStack(spacing: 12) {
                Text("答题完成").font(qlutchFont("NotoSansSC-SemiBold", 28)).foregroundStyle(Color(red: 108 / 255, green: 92 / 255, blue: 231 / 255))
                Text("0 \(PracticeRules.experience)")
                if let result {
                    let rate = result.total_count == 0 ? 0 : result.correct_count * 100 / result.total_count
                    Text("\(rate)%").font(qlutchFont("NotoSansSC-SemiBold", 42))
                    Text("答对 \(result.correct_count) · 答错 \(result.wrong_count)")
                    Text("用时 \(PracticeRules.elapsedLabel(result.elapsed_ms))").foregroundStyle(.secondary)
                    Text("金币 \(result.coins_earned) · \(PracticeRules.experience) \(result.experience) · 最高连击 \(result.max_combo)")
                    Text("晶石 \(PracticeRules.crystalLabel(result.crystal_state))")
                    if result.check_in_feedback { Text("打卡奖励 · 0 \(PracticeRules.experience)") }
                    if PracticeRules.showConfetti(reduceMotion: reduceMotion) { Text("✦  ✦  ✦") }
                }
                pendingRow(PracticeRules.hard)
                pendingRow(PracticeRules.speed)
                pendingRow(PracticeRules.challenge)
                Button(PracticeRules.continueTitle, action: onLeave).font(qlutchFont("NotoSansSC-SemiBold", 16)).foregroundStyle(.white)
                    .frame(maxWidth: 240, maxHeight: 205).frame(height: 50).background(Color(red: 108 / 255, green: 92 / 255, blue: 231 / 255), in: Capsule())
            }.padding(16)
        }
    }

    private var solutionPage: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Qlutch").font(qlutchFont("NotoSansSC-SemiBold", 16))
            ScrollView { Text(solutionText).frame(maxWidth: .infinity, alignment: .leading) }
            TextField("追问", text: $followup).textFieldStyle(.roundedBorder)
            HStack {
                tool(PracticeRules.plain) { Task { await ask("请用更直白的话再讲一遍") } }
                tool(PracticeRules.follow) { Task { await ask(followup) } }
            }
            HStack {
                tool(PracticeRules.share) { pending = PracticeRules.pending }
                tool(PracticeRules.askFriend) { pending = PracticeRules.pending }
            }
            Button(PracticeRules.continueTitle) { phase = .question }.font(qlutchFont("NotoSansSC-SemiBold", 16)).foregroundStyle(.white)
                .frame(maxWidth: 240, maxHeight: 205).frame(height: 50).background(Color(red: 108 / 255, green: 92 / 255, blue: 231 / 255), in: Capsule())
        }.padding(16)
    }

    private var focusSheet: some View {
        PublicSheet(onDismiss: closeFocus, onClose: closeFocus) {
            VStack(spacing: 12) {
                Text(PracticeRules.focusTitle).font(qlutchFont("NotoSansSC-SemiBold", 20))
                Text("0").font(qlutchFont("NotoSansSC-SemiBold", 28))
                Text(PracticeRules.cooldown).foregroundStyle(.secondary)
                Button(PracticeRules.skipCoins) { Task { pending = await PracticeRemote.focusSkip(accessToken: accessToken, sessionId: session?.session_id ?? "", method: "coins") } }
                Button(PracticeRules.openVip) { Task { pending = await PracticeRemote.focusSkip(accessToken: accessToken, sessionId: session?.session_id ?? "", method: "vip") } }
                    .foregroundStyle(.white).frame(maxWidth: 240, maxHeight: 205).padding().background(Color(red: 108 / 255, green: 92 / 255, blue: 231 / 255), in: Capsule())
            }
            .frame(maxWidth: 240, maxHeight: 205)
        }
    }

    private func closeFocus() {
        focusOpen = false
        if result != nil { phase = .result } else { onLeave() }
    }

    private var comboCard: some View {
        VStack {
            Text("3连命中").foregroundStyle(.white).padding(8).background(Color(red: 1, green: 107 / 255, blue: 74 / 255), in: Capsule())
            if let image = PracticeFrames.illustration("chick") {
                Image(uiImage: image).resizable().scaledToFit().frame(width: 120, height: 120)
            }
            Text("0 \(PracticeRules.experience)")
            if PracticeRules.showConfetti(reduceMotion: reduceMotion) { Text("✦") }
        }.padding(24).background(.white, in: RoundedRectangle(cornerRadius: 24)).onTapGesture { comboOpen = false }
    }

    private var back: some View {
        CircleIconButton(action: onLeave) { CircleIconMark(kind: .Close) }
    }

    private func chip(_ text: String) -> some View {
        Text(text).font(qlutchFont("NotoSansSC-Regular", 12)).padding(.horizontal, 8).padding(.vertical, 6).background(.white, in: Capsule())
    }

    private func tool(_ title: String, action: @escaping () -> Void) -> some View {
        Button(title, action: action).padding(.horizontal, 16).padding(.vertical, 10).background(.white, in: Capsule())
    }

    private func pendingRow(_ title: String) -> some View {
        Button(title) { pending = PracticeRules.pending }.frame(maxWidth: 240, maxHeight: 205).padding().background(.white, in: Capsule())
    }

    private func toggle(_ id: String, _ card: PracticeSessionCard) {
        if judged?.card_id == card.card_id && judged?.stay_on_card == true { return }
        Task { await judgeOption(id, card) }
    }

    private func judgeOption(_ id: String, _ card: PracticeSessionCard) async {
        guard let session else { return }
        let response = await PracticeRemote.judge(accessToken: accessToken, sessionId: session.session_id, cardId: card.card_id, optionId: id)
        switch response {
        case .failure(let message):
            pending = message
        case .success(let answer):
            judged = answer
            selected = Set(answer.selected_option_ids ?? [])
            elapsed = answer.elapsed_ms
            comboOpen = answer.combo_hit_3
            focusOpen = answer.session_status == "focus_exhausted"
            if answer.session_status == "completed" {
                if let inline = answer.result {
                    result = inline
                } else {
                    result = try? await PracticeRemote.result(accessToken: accessToken, sessionId: session.session_id).get()
                }
                if !focusOpen { phase = .result }
                return
            }
            if answer.auto_advance == true && answer.stay_on_card != true {
                try? await Task.sleep(nanoseconds: 480_000_000)
                if let nextId = answer.current_card_id, let idx = session.cards.firstIndex(where: { $0.card_id == nextId }) {
                    cardIndex = idx
                } else {
                    cardIndex = min(cardIndex + 1, session.cards.count - 1)
                }
                selected = []
                judged = nil
            }
        }
    }

    private func optionColor(_ id: String, _ verdict: PracticeOptionVerdict?) -> Color {
        if verdict?.is_correct == true { return Color(red: 217 / 255, green: 247 / 255, blue: 239 / 255) }
        if verdict?.selected == true && verdict?.is_correct == false { return Color(red: 253 / 255, green: 232 / 255, blue: 228 / 255) }
        if selected.contains(id) { return Color(red: 228 / 255, green: 222 / 255, blue: 1) }
        return Color(red: 243 / 255, green: 241 / 255, blue: 250 / 255)
    }

    private func submit(_ session: PracticeSession, _ card: PracticeSessionCard) async {
        guard judged?.card_id == card.card_id, judged?.stay_on_card == true else { return }
        let response = await PracticeRemote.advance(accessToken: accessToken, sessionId: session.session_id, cardId: card.card_id)
        switch response {
        case .failure(let message):
            pending = message
        case .success(let answer):
            elapsed = answer.elapsed_ms
            if answer.session_status == "completed" {
                if let inline = answer.result {
                    result = inline
                } else {
                    result = try? await PracticeRemote.result(accessToken: accessToken, sessionId: session.session_id).get()
                }
                phase = .result
                return
            }
            if let nextId = answer.current_card_id, let idx = session.cards.firstIndex(where: { $0.card_id == nextId }) {
                cardIndex = idx
            } else {
                cardIndex = min(cardIndex + 1, session.cards.count - 1)
            }
            selected = []
            judged = nil
        }
    }

    private func askHint(_ session: PracticeSession, _ card: PracticeSessionCard) async {
        switch await PracticeRemote.hint(accessToken: accessToken, sessionId: session.session_id, cardId: card.card_id) {
        case .failure(let message): pending = message
        case .success(let value):
            hints[card.card_id] = value.hint_text
            hintLeft = value.hint_remaining_today
        }
    }

    private func openSolution(_ session: PracticeSession, _ card: PracticeSessionCard) async {
        switch await PracticeRemote.solution(accessToken: accessToken, sessionId: session.session_id, cardId: card.card_id) {
        case .failure(let message): pending = message
        case .success(let value):
            solutionCard = card.card_id
            solutionText = value.body
            solutionLeft = value.solution_remaining_today
            phase = .solution
        }
    }

    private func ask(_ question: String) async {
        guard !question.isEmpty, let session else { return }
        switch await PracticeRemote.followup(accessToken: accessToken, sessionId: session.session_id, cardId: solutionCard, question: question) {
        case .failure(let message): pending = message
        case .success(let value): solutionText = value.body
        }
    }
}

private enum PracticeFrames {
    static func load() -> [UIImage] {
        let images = (1...50).compactMap { index -> UIImage? in
            let name = String(format: "frame-%02d", index)
            guard let url = Bundle.main.url(forResource: name, withExtension: "webp", subdirectory: "PracticeRun") else { return nil }
            return UIImage(contentsOfFile: url.path)
        }
        guard let first = images.first, let info = first.cgImage?.alphaInfo else { return [] }
        switch info {
        case .none, .noneSkipLast, .noneSkipFirst:
            return []
        default:
            return images
        }
    }

    static func illustration(_ name: String) -> UIImage? {
        guard let url = Bundle.main.url(forResource: name, withExtension: "png", subdirectory: "PracticeRun") else { return nil }
        return UIImage(contentsOfFile: url.path)
    }
}

/// 让 `Result<_, String>` 的失败分支可编译（该文件内部约定：字符串即错误信息）。
extension String: Error {}
