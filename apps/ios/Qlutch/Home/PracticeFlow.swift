import SwiftUI
import ImageIO
import UIKit

enum PracticeRules {
    static let loading = "加载中"
    static let mode = "强化记忆"
    /// 刷题页顶栏展示名。不改变开局模式，服务端 mode_label 仍是「强化记忆」。
    static let display = "记忆模式"
    static let loadingHold: TimeInterval = 0.8
    static let activeElapsedCapMs = 12 * 60 * 60 * 1000
    static let elapsedSyncSlackMs = 5_000
    static let keyPoints = "核心要点"
    static let solutionAuthor = "Qlutch"
    static let detail = "详解"
    static let share = "分享"
    static let next = "下一题"
    static let submit = "提交"
    static let pending = "即将开放"
    static let cooldown = "专注恢复中，大约每 10 分钟回 1 颗"
    static let focusTitle = "专注心耗尽"
    static let skipCoins = "花费2000金币跳过"
    static let openVip = "✦ 开通VIP"
    static let continueTitle = "继续"
    static let hard = "来一轮艰难模式"
    static let speed = "来一轮竞速模式"
    static let challenge = "用这套卡组挑战好友"
    static let hint = "提示"
    static let answer = "答案"
    static let solution = "解答"
    static let askFriend = "求助好友"
    static let comingSoon = "即将开放"
    static let showOptions = "显示选项"
    static let recallHint = "先想出答案，再看选项"
    static let follow = "追问"
    static let askPlaceholder = "输入你的问题..."
    static let plain = "小白解答"
    static let plainBubble = "用更简单的话说一遍，像讲给小朋友听。"
    static let plainTitle = "用更简单的话来说"
    static let experience = "经验"
    static let alphaFailed = "无法解出奔跑动画的透明通道"
    static let noCurrent = "当前没有要攻克的知识点"

    static func primaryLabel(isLast: Bool) -> String { isLast ? submit : next }
    static func primaryEnabled(selectedCount: Int) -> Bool { selectedCount >= 1 }
    static func showConfetti(reduceMotion: Bool) -> Bool { !reduceMotion }
    static func progress(answered: Int, total: Int) -> String { "\(answered) / \(total)" }
    static func progressFraction(answered: Int, total: Int) -> CGFloat {
        guard total > 0 else { return 0 }
        return CGFloat(min(max(answered, 0), total)) / CGFloat(total)
    }
    static func activeElapsedBase(_ serverMs: Int) -> Int {
        if serverMs <= 0 || serverMs > activeElapsedCapMs { return 0 }
        return serverMs
    }
    static func mergeActiveElapsed(localMs: Int, serverMs: Int) -> Int {
        if serverMs <= 0 || serverMs > activeElapsedCapMs { return localMs }
        if serverMs > localMs + elapsedSyncSlackMs { return localMs }
        return max(localMs, serverMs)
    }
    static func layoutSolution(_ body: String) -> (paragraphs: [String], points: [String], turns: [(question: String, reply: String)]) {
        // 服务端把追问历史追加在解答正文后面。输出解答稿没有这些块，打开时不画出来。
        let main = body.components(separatedBy: "\n\n追问：").first?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        let history = body.contains("\n\n追问：") ? String(body[body.range(of: "\n\n追问：")!.upperBound...]).trimmingCharacters(in: .whitespacesAndNewlines) : ""
        var paragraphs: [String] = []
        var points: [String] = []
        let marker = "小松鼠把这题摊开："
        if let range = main.range(of: marker) {
            let after = String(main[range.upperBound...])
            let clausePart = after.components(separatedBy: "。").first ?? ""
            let tail = after.components(separatedBy: "。").dropFirst().joined(separator: "。").trimmingCharacters(in: .whitespacesAndNewlines)
            points = clausePart.components(separatedBy: "；").map { $0.trimmingCharacters(in: .whitespacesAndNewlines).trimmingCharacters(in: CharacterSet(charactersIn: "。")) }.filter { !$0.isEmpty }
            if !tail.isEmpty { paragraphs.append(tail) }
        }
        if paragraphs.isEmpty && !main.isEmpty { paragraphs.append(main) }
        if points.isEmpty && !main.isEmpty { points.append(main) }
        let turns: [(question: String, reply: String)] = history.isEmpty ? [] : history.components(separatedBy: "\n\n追问：").compactMap { chunk in
            let question = chunk.components(separatedBy: "\n小松鼠：").first?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
            let reply = chunk.contains("\n小松鼠：") ? String(chunk[chunk.range(of: "\n小松鼠：")!.upperBound...]).trimmingCharacters(in: .whitespacesAndNewlines) : ""
            if question.isEmpty && reply.isEmpty { return nil }
            return (question, reply)
        }
        return (paragraphs, points, turns)
    }
    /// 知识点通过：这一组题卡都没有答错过。服务端把这种情况记成 crystal mastered。
    /// 做完但有过答错是 half_cleared，会话同样 completed，但不播 success，也不出完成激励。
    struct LocalOptionClickResult {
        var optionId: String
        var optionCorrect: Bool
        var selectedIds: [String]
        var correctIds: [String]
        var cardComplete: Bool
        var stayOnCard: Bool
        var autoAdvance: Bool
        var progressAdvances: Bool
        var verdicts: [(id: String, ok: Bool)]
    }

    static func evaluateOptionClick(
        cardType: PracticeCardType,
        correctIds: [String]?,
        previouslySelected: [String],
        previouslyWrongSettled: Bool,
        clickedId: String
    ) -> LocalOptionClickResult? {
        let answers = Array(Set((correctIds ?? []).map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }.filter { !$0.isEmpty }))
        guard !answers.isEmpty else { return nil }
        let answerSet = Set(answers)
        let optionCorrect = answerSet.contains(clickedId)
        var selected: [String] = []
        for id in previouslySelected where !id.isEmpty {
            if !selected.contains(id) { selected.append(id) }
        }
        if !selected.contains(clickedId) { selected.append(clickedId) }
        let wrongSettled = previouslyWrongSettled || !optionCorrect
        let selectedCorrect = selected.filter { answerSet.contains($0) }.count
        let multi = cardType == PracticeCardTypeMultipleChoice
        let cardComplete: Bool
        let stayOnCard: Bool
        let progressAdvances: Bool
        if multi {
            if !optionCorrect {
                cardComplete = false; stayOnCard = true; progressAdvances = false
            } else if selectedCorrect >= answers.count && !wrongSettled {
                cardComplete = true; stayOnCard = false; progressAdvances = true
            } else {
                cardComplete = false; stayOnCard = true; progressAdvances = false
            }
        } else {
            cardComplete = true
            if optionCorrect {
                stayOnCard = false; progressAdvances = !previouslyWrongSettled
            } else {
                stayOnCard = true; progressAdvances = false
            }
        }
        return LocalOptionClickResult(
            optionId: clickedId,
            optionCorrect: optionCorrect,
            selectedIds: selected,
            correctIds: answers,
            cardComplete: cardComplete,
            stayOnCard: stayOnCard,
            autoAdvance: cardComplete && !stayOnCard,
            progressAdvances: progressAdvances,
            verdicts: selected.map { (id: $0, ok: answerSet.contains($0)) }
        )
    }

    static func knowledgePointPassed(_ crystalState: String?) -> Bool {
        crystalState == "mastered"
    }

    /// 一次答对率：会话内 coins_earned 只累加首答金币（默认 1/题），相对 total_count。
    /// floor 百分比，clamp 0…100；total_count≤0 时为 0。
    static func firstTryRatePercent(coinsEarned: Int, totalCount: Int) -> Int {
        guard totalCount > 0 else { return 0 }
        let raw = coinsEarned * 100 / totalCount
        return min(100, max(0, raw))
    }

    /// 与服务端 practiceSolutionText 同口径。完成页讲解在会话已结束后可作本地回退。
    static func solutionBody(correctOptionTexts: [String]) -> String {
        let parts = correctOptionTexts.map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }.filter { !$0.isEmpty }
        return "小松鼠把这题摊开：" + parts.joined(separator: "；") + "。其余说法把范围说窄、说反，或和这个知识点无关。"
    }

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
    /// 已存选项把知识点名写进了正文。展示时拿掉名称和包着它的引号，判断句留下。判题仍用 option id。
    static func displayOption(_ text: String, pointTitle: String) -> String {
        let raw = text.trimmingCharacters(in: .whitespacesAndNewlines)
        if raw == "正确" || raw == "错误" { return raw }
        let title = pointTitle.trimmingCharacters(in: .whitespacesAndNewlines)
        if title.isEmpty || !raw.contains(title) { return raw }
        var next = raw
        for pair in [("「", "」"), ("“", "”"), ("\"", "\""), ("'", "'")] {
            next = next.replacingOccurrences(of: pair.0 + title + pair.1, with: "")
        }
        next = next.replacingOccurrences(of: title, with: "")
        for empty in ["「」", "“”", "\"\"", "''"] {
            next = next.replacingOccurrences(of: empty, with: "")
        }
        next = next.replacingOccurrences(of: "\\s+", with: "", options: .regularExpression)
        next = next.trimmingCharacters(in: CharacterSet(charactersIn: " 、，,；;：:·"))
        if next.isEmpty { return raw }
        switch next {
        case "要掌握里的": return "要掌握的内容"
        case "和无关": return "和本知识点无关"
        default: return next
        }
    }

    /// 已存题干把同一个知识点名写了两遍。clause 与 title 相同时只留一次，句子仍通顺。两者不同则原样留下。

    /// 提示成功后客户端兜底：旧后端不返回 eliminated_option_ids 时，用题卡正确答案挑一个错误选项置灰。
    /// 已有排除项、没有正确答案、或没有可选的错误选项时不再新增。
    static func hintFallbackElimination(optionIds: [String], correctIds: [String], already: Set<String>) -> Set<String> {
        if !already.isEmpty || correctIds.isEmpty { return [] }
        let correct = Set(correctIds)
        guard let wrong = optionIds.first(where: { !correct.contains($0) }) else { return [] }
        return [wrong]
    }

    static func stripTypePrefix(_ stem: String) -> String {
        var next = stem.trimmingCharacters(in: .whitespacesAndNewlines)
        for prefix in ["单选题：", "多选题：", "判断题：", "单选：", "多选：", "判断："] {
            if next.hasPrefix(prefix) {
                next = String(next.dropFirst(prefix.count)).trimmingCharacters(in: .whitespacesAndNewlines)
            }
        }
        return next
    }

    static func displayStem(_ stem: String, pointTitle: String) -> String {
        let raw = stem.trimmingCharacters(in: .whitespacesAndNewlines).trimmingCharacters(in: .whitespacesAndNewlines)
        let title = pointTitle.trimmingCharacters(in: .whitespacesAndNewlines)
        if title.isEmpty { return stripTypePrefix(raw) }
        let quoted = "「\(title)」"
        switch raw {
        case "多选题：关于\(quoted)的\(quoted)，哪些说法站得住？":
            return stripTypePrefix("多选题：关于\(quoted)，哪些说法站得住？")
        case "关于\(quoted)，哪一项是在考查\(quoted)？":
            return stripTypePrefix("关于\(quoted)，哪一项是在考查这个知识点？")
        case "\(quoted)是\(quoted)里需要掌握的内容。":
            return stripTypePrefix("\(quoted)是需要掌握的内容。")
        case "\(quoted)和\(quoted)毫无关系。":
            return stripTypePrefix("\(quoted)和本知识点毫无关系。")
        default:
            return stripTypePrefix(raw)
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
    struct Body: Decodable {
        let message: String
        let code: String?
    }
    let error: Body
}


/// 答题累计用时容器：引用类型且不发布变更，更新不会让 SwiftUI 视图失效。
private final class PracticeElapsedClock {
    var ms: Int
    init(_ ms: Int = 0) { self.ms = ms }
}

struct PracticeRemoteFailure: Error {
    let message: String
    let code: String
}

private let practiceFocusCooldownCode = ErrorBodyErrorCodePRACTICEFOCUSCOOLDOWN
private let practiceActionMismatchCode = ErrorBodyErrorCodePRACTICEACTIONMISMATCH

enum PracticeRemote {
    static func generate(accessToken: String, packId: String) async -> Bool {
        let body = try? JSONEncoder().encode(PracticeCardGenerationRequest(node_id: nil, target_cards: nil))
        while !Task.isCancelled {
            guard let call = await send("POST", "/v1/knowledge/packs/\(encoded(packId))/practice-card-generations", body, accessToken, "gen-\(packId)") else {
                try? await Task.sleep(nanoseconds: 500_000_000)
                continue
            }
            if call.status == 409 {
                if let activeId = conflictPracticeJobId(call.data) {
                    return await waitPracticeGeneration(accessToken: accessToken, jobId: activeId)
                }
                return false
            }
            guard call.status == 200 || call.status == 202,
                  let job = try? JSONDecoder().decode(PracticeCardGenerationJob.self, from: call.data) else { return false }
            if job.status == "succeeded" { return true }
            if job.status.contains("failed") { return false }
            return await waitPracticeGeneration(accessToken: accessToken, jobId: job.job_id)
        }
        return false
    }

    private static func conflictPracticeJobId(_ data: Data) -> String? {
        guard let root = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
              let error = root["error"] as? [String: Any],
              let details = error["details"] as? [String: Any],
              let jobId = details["job_id"] as? String,
              !jobId.isEmpty else { return nil }
        return jobId
    }

    private static func waitPracticeGeneration(accessToken: String, jobId: String) async -> Bool {
        while !Task.isCancelled {
            try? await Task.sleep(nanoseconds: 500_000_000)
            guard let call = await send("GET", "/v1/knowledge/practice-card-generation-jobs/\(encoded(jobId))", nil, accessToken, nil),
                  call.status == 200,
                  let job = try? JSONDecoder().decode(PracticeCardGenerationJob.self, from: call.data) else { continue }
            if job.status == "succeeded" { return true }
            if job.status.contains("failed") { return false }
        }
        return false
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

    static func answer(accessToken: String, sessionId: String, cardId: String, optionId: String?, action: String) async -> Result<PracticeAnswerResponse, PracticeRemoteFailure> {
        let body = try? JSONEncoder().encode(PracticeAnswerRequest(card_id: cardId, option_id: optionId, action: action))
        guard let call = await send("POST", "/v1/knowledge/practice-sessions/\(encoded(sessionId))/answers", body, accessToken, UUID().uuidString) else {
            return .failure(PracticeRemoteFailure(message: "服务暂时不可用", code: ""))
        }
        guard call.status == 200, let answer = try? JSONDecoder().decode(PracticeAnswerResponse.self, from: call.data) else {
            return .failure(failure(call.data))
        }
        return .success(answer)
    }

    static func judge(accessToken: String, sessionId: String, cardId: String, optionId: String) async -> Result<PracticeAnswerResponse, PracticeRemoteFailure> {
        await answer(accessToken: accessToken, sessionId: sessionId, cardId: cardId, optionId: optionId, action: "judge")
    }

    fileprivate static func judgeBundle(accessToken: String, sessionId: String, cardId: String, optionId: String) async -> Result<PracticeAnswerBundle, PracticeRemoteFailure> {
        let body = try? JSONEncoder().encode(PracticeAnswerRequest(card_id: cardId, option_id: optionId, action: "judge"))
        guard let call = await send("POST", "/v1/knowledge/practice-sessions/\(encoded(sessionId))/answers", body, accessToken, UUID().uuidString) else {
            return .failure(PracticeRemoteFailure(message: "服务暂时不可用", code: ""))
        }
        guard call.status == 200, let answer = try? JSONDecoder().decode(PracticeAnswerResponse.self, from: call.data) else {
            return .failure(failure(call.data))
        }
        var rewards = PracticeRewardFlags.parse(from: call.data)
        if answer.combo_hit_3 { rewards.comboHit3 = true }
        if rewards.streakDayCount == nil, let streak = answer.streak_day_count {
            rewards.streakDayCount = Int(streak)
        }
        return .success(PracticeAnswerBundle(answer: answer, rewards: rewards))
    }

    static func reveal(accessToken: String, sessionId: String, cardId: String) async -> Result<PracticeAnswerResponse, PracticeRemoteFailure> {
        await answer(accessToken: accessToken, sessionId: sessionId, cardId: cardId, optionId: nil, action: "reveal")
    }

    fileprivate static func revealBundle(accessToken: String, sessionId: String, cardId: String) async -> Result<PracticeAnswerBundle, PracticeRemoteFailure> {
        let body = try? JSONEncoder().encode(PracticeAnswerRequest(card_id: cardId, option_id: nil, action: "reveal"))
        guard let call = await send("POST", "/v1/knowledge/practice-sessions/\(encoded(sessionId))/answers", body, accessToken, UUID().uuidString) else {
            return .failure(PracticeRemoteFailure(message: "服务暂时不可用", code: ""))
        }
        guard call.status == 200, let answer = try? JSONDecoder().decode(PracticeAnswerResponse.self, from: call.data) else {
            return .failure(failure(call.data))
        }
        var rewards = PracticeRewardFlags.parse(from: call.data)
        if answer.combo_hit_3 { rewards.comboHit3 = true }
        if rewards.streakDayCount == nil, let streak = answer.streak_day_count {
            rewards.streakDayCount = Int(streak)
        }
        return .success(PracticeAnswerBundle(answer: answer, rewards: rewards))
    }

    static func advance(accessToken: String, sessionId: String, cardId: String) async -> Result<PracticeAnswerResponse, PracticeRemoteFailure> {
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

    static func confirmRewardDayTextShown(accessToken: String, practiceDay: String) async -> Bool {
        guard !accessToken.isEmpty, !practiceDay.isEmpty else { return false }
        let body = try? JSONSerialization.data(withJSONObject: ["practice_day": practiceDay])
        let call = await send("POST", "/v1/economy/reward-day-text-shown", body, accessToken, nil)
        guard let call else { return false }
        return (200...299).contains(call.status)
    }

    private static func failure(_ data: Data) -> PracticeRemoteFailure {
        let body = (try? JSONDecoder().decode(PracticeFailure.self, from: data))?.error
        return PracticeRemoteFailure(message: body?.message ?? "服务暂时不可用", code: body?.code ?? "")
    }

    private static func decode<T: Decodable>(_ call: PracticeHTTP?, as type: T.Type) -> Result<T, String> {
        guard let call else { return .failure("服务暂时不可用") }
        guard call.status == 200, let value = try? JSONDecoder().decode(T.self, from: call.data) else { return .failure(message(call.data)) }
        return .success(value)
    }

    /// 带登录会话：bearer 换成当前有效 access token；401 AUTH_EXPIRED 时用 refresh_token 刷新并重试一次。
    private static func send(_ method: String, _ path: String, _ body: Data?, _ bearer: String, _ idempotencyKey: String?) async -> PracticeHTTP? {
        let root = ApiConfig.baseURL.absoluteString.hasSuffix("/") ? String(ApiConfig.baseURL.absoluteString.dropLast()) : ApiConfig.baseURL.absoluteString
        guard let url = URL(string: root + path) else { return nil }
        let token = await AuthSession.shared.validBearer(bearer)
        guard let first = await sendOnce(method, url, body: body, bearer: token, idempotencyKey: idempotencyKey) else { return nil }
        if first.status != 401 || !(String(data: first.data, encoding: .utf8) ?? "").contains("AUTH_EXPIRED") { return first }
        guard let fresh = await AuthSession.shared.refresh(stale: token) else { return first }
        return await sendOnce(method, url, body: body, bearer: fresh, idempotencyKey: idempotencyKey) ?? first
    }

    private static func sendOnce(_ method: String, _ url: URL, body: Data?, bearer: String, idempotencyKey: String?) async -> PracticeHTTP? {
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

private struct PracticeRewardFlags {
    var checkIn = false
    var yellowDropped = false
    var comboHit3 = false
    var eggDropped = false
    var streakDayCount: Int? = nil
    var practiceDay = ""
    var streakDayTextShown = false

    static func parse(from data: Data) -> PracticeRewardFlags {
        guard let obj = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else { return PracticeRewardFlags() }
        let flags = obj["rewards_flags"] as? [String: Any] ?? [:]
        let streak: Int?
        if let n = obj["streak_day_count"] as? Int {
            streak = n
        } else if let n = obj["streak_day_count"] as? NSNumber {
            streak = n.intValue
        } else {
            streak = nil
        }
        return PracticeRewardFlags(
            checkIn: flags["check_in"] as? Bool ?? false,
            yellowDropped: flags["yellow_dropped"] as? Bool ?? false,
            comboHit3: flags["combo_hit_3"] as? Bool ?? false,
            eggDropped: flags["egg_dropped"] as? Bool ?? false,
            streakDayCount: streak,
            practiceDay: obj["practice_day"] as? String ?? "",
            streakDayTextShown: obj["streak_day_text_shown"] as? Bool ?? false
        )
    }
}


private struct PracticeAnswerBundle {
    let answer: PracticeAnswerResponse
    let rewards: PracticeRewardFlags
}


private struct AnsweredPracticeRow: Identifiable {
    let id: String
    let stem: String
    let answerText: String
}

private enum PracticePhase { case loading, failed, question, result, solution, monsterEgg, streakReminder }

struct PracticeFlow: View {
    let accessToken: String
    let packId: String
    let nodes: [PackNodeView]
    let onLeave: () -> Void

    // t599u：开局请求在知识包页完成，成功后把已拿到的 session 传进来；这里不再 POST 开局，直接进答题。
    let packTitle: String
    let packCardCount: Int

    // t599u：开局请求在知识包页完成，成功后把已拿到的 session 传进来；这里不再 POST 开局，直接进答题。
    init(accessToken: String, packId: String, nodes: [PackNodeView], opened: PracticeSession, packTitle: String = "", packCardCount: Int = 0, onLeave: @escaping () -> Void) {
        self.accessToken = accessToken
        self.packId = packId
        self.nodes = nodes
        self.onLeave = onLeave
        self.packTitle = packTitle
        self.packCardCount = packCardCount
        self._progressAnswered = State(initialValue: opened.answered_count)
        let idx = max(0, opened.cards.firstIndex { $0.card_id == opened.current_card_id } ?? 0)
        var wrong: Set<String> = []
        var elim: [String: Set<String>] = [:]
        var rows: [AnsweredPracticeRow] = []
        for card in opened.cards {
            if card.needs_recall == true { wrong.insert(card.card_id) }
            if let ids = card.eliminated_option_ids { elim[card.card_id] = Set(ids) }
            let prior = card.selected_option_ids ?? []
            if !prior.isEmpty || card.correct != nil {
                let ids = prior.isEmpty ? (card.correct_option_ids ?? []) : prior
                rows.removeAll { $0.id == card.card_id }
                let pointTitle = nodes.first { $0.id == card.node_id }?.title ?? nodes.first { $0.id == opened.node_id }?.title ?? ""
                let label = card.options.filter { ids.contains($0.option_id) }.map { PracticeRules.displayOption($0.text, pointTitle: pointTitle) }.joined(separator: " · ")
                rows.append(AnsweredPracticeRow(id: card.card_id, stem: PracticeRules.displayStem(card.stem, pointTitle: pointTitle), answerText: label))
            }
        }
        var options = true
        if opened.cards.indices.contains(idx) {
            let card = opened.cards[idx]
            options = !(card.needs_recall == true || wrong.contains(card.card_id))
        }
        _phase = State(initialValue: .question)
        _session = State(initialValue: opened)
        _comboNow = State(initialValue: opened.combo)
        _maxComboShown = State(initialValue: max(opened.max_combo, opened.combo))
        _sessionXpEarned = State(initialValue: opened.experience)
        _cardIndex = State(initialValue: idx)
        _answerCursor = State(initialValue: idx)
        _rememberedWrong = State(initialValue: wrong)
        _eliminated = State(initialValue: elim)
        _answeredRows = State(initialValue: rows)
        _showOptions = State(initialValue: options)
        _hintLeft = State(initialValue: opened.hint_remaining_today)
        _hintInventory = State(initialValue: opened.hint_inventory ?? 0)
        _focusLeft = State(initialValue: opened.focus_remaining)
        _yellowHearts = State(initialValue: opened.yellow_heart_count ?? 0)
        _blueHearts = State(initialValue: opened.blue_heart_inventory ?? 0)
        _solutionLeft = State(initialValue: opened.solution_remaining_today)
        _elapsedClock = State(initialValue: PracticeElapsedClock(PracticeRules.activeElapsedBase(opened.elapsed_ms)))
    }

    @State private var phase = PracticePhase.loading
    @State private var failure = ""
    @State private var session: PracticeSession?
    @State private var cardIndex = 0
    @State private var answerCursor = 0
    @State private var browseIndex: Int? = nil
    @State private var selected: Set<String> = []
    @State private var judged: PracticeAnswerResponse?
    @State private var hints: [String: String] = [:]
    @State private var eliminated: [String: Set<String>] = [:]
    @State private var hintLeft = 0
    @State private var hintInventory = 0
    @State private var solutionLeft = 0
    @State private var yellowHearts = 0
    @State private var blueHearts = 0
    @State private var focusLeft = 0
    @State private var xpTotal = 0
    @State private var coinsTotal = 0
    /// 连对数：开局取会话值，之后每次答题/看答案/翻题回包的 combo 写回这里（session 本身不会更新）。
    @State private var comboNow: Int
    /// 本轮最高连对数：只增不减，答题页倍数「永远显示最高倍数」。
    @State private var maxComboShown: Int
    @State private var result: PracticeSessionResult?
    @State private var solutionText = ""
    @State private var solutionCard = ""
    @State private var followup = ""
    @State private var askingFollow = false
    @State private var hiddenTurns = -1
    @State private var focusOpen = false
    @State private var settingsOpen = false
    @State private var cardMenuOpen = false
    @State private var quizStyle = 1
    /// Hide options initially：本轮设置，默认关（保持新题直接显示选项的既有行为）。
    @State private var hideOptionsInitially = false
    @State private var lightningRounds = false
    @State private var spellingAllowed = true
    /// 知识包主题色：详情接口不带 color，取已有目录接口 catalog 里该包的 color；取不到用服务端默认 #6C5CE7。
    @State private var packThemeHex = ""
    private var packTheme: Color { ShellRules.barColor(packThemeHex.isEmpty ? "#6C5CE7" : packThemeHex) }

    private func loadPackTheme() async {
        let lists = [
            await ShellRemote.mine(bearer: accessToken).value,
            await ShellRemote.official(bearer: accessToken).value,
            await ShellRemote.publicCatalog(bearer: accessToken, levelId: "", subjectId: "", schoolId: "").value,
        ]
        for list in lists {
            if let hit = list?.first(where: { $0.pack_id == packId }), !hit.color.isEmpty {
                packThemeHex = hit.color
                return
            }
        }
    }
    @State private var hintShopOpen = false
    @State private var rewardOpen = false
    @State private var rewardSpec: PublicRewardCardSpec? = nil
    @State private var sessionEggDropped = false
    @State private var streakReminderSnap: StreakSnapshot? = nil
    @State private var eggRemaining = 10
    @State private var progressAnswered = 0
    @State private var pendingAfterReward: (() -> Void)? = nil
    @State private var cardFlipDir = 0
    @State private var cardFlipTick = 0
    @State private var flipProgress: CGFloat = 1
    @State private var coverUnderCard: PracticeSessionCard? = nil
    @State private var coverUnderHint: String? = nil
    @State private var coverUnderShowOptions = false
    @State private var coverUnderBrowsing = false
    @State private var coverUnderJudged: PracticeAnswerResponse? = nil
    @State private var coverUnderEliminated: Set<String> = []
    @State private var lastXpDelta = 0
    @State private var sessionXpEarned = 0
    @State private var lastCoinsDelta = 0
    @State private var lastStreakDayCount: Int? = nil
    @State private var lastPracticeDay = ""
    @State private var lastStreakDayTextShown = false
    @State private var motion: PracticeMotionKind? = nil
    @State private var successHeld = false
    // 答题用时只在提交时读取、不在界面展示；放在非观察对象里，避免每秒 +1000 触发整页 body 重算。
    @State private var elapsedClock = PracticeElapsedClock()
    private var elapsed: Int {
        get { elapsedClock.ms }
        nonmutating set { elapsedClock.ms = newValue }
    }
    @State private var ticking = true
    @Environment(\.scenePhase) private var scenePhase
    @State private var glyph = 0
    @State private var rememberedWrong: Set<String> = []
    @State private var showOptions = true
    @State private var answeredRows: [AnsweredPracticeRow] = []
    @State private var solutionFromResult = false
    @State private var busy = false
    // 多选连点：本地判定即时反馈，judge 请求按点击顺序串行发送，避免等回包才能点下一项。
    @State private var judgeGate = AsyncGate()
    @State private var judgePending = 0
    @State private var icons = PracticeIconBag()

    private var nodeId: String? { nodes.first { $0.kind == "point" && $0.isCurrent }?.id }
    private var nodeTitle: String {
        nodes.first { $0.kind == "point" && $0.isCurrent }?.title
            ?? nodes.first { $0.id == (session?.node_id ?? nodeId) }?.title
            ?? "知识点"
    }
    private var reduceMotion: Bool { UIAccessibility.isReduceMotionEnabled }
    private var browsing: Bool { browseIndex != nil && browseIndex != answerCursor }

    var body: some View {
        GeometryReader { geo in
            let scale = min(min(geo.size.width, 430) / 390, 430 / 390)
            ZStack(alignment: .top) {
                (phase == .loading ? QlutchDarkTheme.page(Color(red: 242 / 255, green: 245 / 255, blue: 247 / 255)) : QlutchDarkTheme.page(Color(red: 246 / 255, green: 248 / 255, blue: 1))).ignoresSafeArea()
                switch phase {
                case .loading: loadingPage(scale: scale, screenWidth: geo.size.width)
                case .failed: failedPage
                case .question: questionPage(scale: scale)
                case .result: resultPage(scale: scale)
                case .monsterEgg: MonsterEggPage(remainingQuestions: eggRemaining, holdingEgg: true, onClose: {
                    Task {
                        let roundId = session?.session_id ?? ""
                        let got = await StreakRemote.get(accessToken: accessToken, roundId: roundId)
                        let snap = got?.snapshot
                        if StreakCalendarLayout.shouldShowReminder(snapshot: snap, roundId: roundId) {
                            await MainActor.run {
                                streakReminderSnap = snap
                                phase = .streakReminder
                            }
                        } else {
                            await MainActor.run { onLeave() }
                        }
                    }
                }, onContinue: {
                    Task {
                        let roundId = session?.session_id ?? ""
                        let got = await StreakRemote.get(accessToken: accessToken, roundId: roundId)
                        let snap = got?.snapshot
                        if StreakCalendarLayout.shouldShowReminder(snapshot: snap, roundId: roundId) {
                            await MainActor.run {
                                streakReminderSnap = snap
                                phase = .streakReminder
                            }
                        } else {
                            await MainActor.run { onLeave() }
                        }
                    }
                })
                case .streakReminder:
                    if let snap = streakReminderSnap {
                        StreakReminderPage(
                            streakCount: snap.streakCount,
                            tier: snap.pendingUpgradeTier.isEmpty ? snap.currentTier : snap.pendingUpgradeTier,
                            weekDays: StreakCalendarLayout.utcWeekDays(days: snap.days, practiceDay: snap.practiceDay),
                            practiceDay: snap.practiceDay,
                            onContinue: {
                                Task { await StreakRemote.ackUpgrade(accessToken: accessToken, roundId: session?.session_id ?? "") }
                                onLeave()
                            }
                        )
                        .background(QlutchDarkTheme.page(Color.white).ignoresSafeArea())
                    } else {
                        Color.clear.onAppear { onLeave() }
                    }
                case .solution: solutionPage(scale: scale)
                }
                if focusOpen { focusSheet }
                if settingsOpen { quizSettingsSheet }
                if hintShopOpen { hintShopSheet }
                if motion == .success && phase == .result {
                    PracticeMotionOverlay(kind: .success, fullBleed: true, holdLastFrame: true, startAtEnd: successHeld) {
                        successHeld = true
                    }
                } else if let burst = motion, burst != .success {
                    PracticeMotionOverlay(kind: burst) { motion = nil }
                }
                if rewardOpen { comboCard }
            }
        }
        .task {
            PracticeSound.ensure()
            icons = await Task.detached(priority: .userInitiated) { PracticeIconBag.load() }.value
            await boot()
            await loadWallet()
            await loadPackTheme()
            while !Task.isCancelled {
                let day = RewardDayTextPending.pendingDay(accountKey: accessToken)
                if !day.isEmpty {
                    let ok = await PracticeRemote.confirmRewardDayTextShown(accessToken: accessToken, practiceDay: day)
                    if ok { RewardDayTextPending.clear(accountKey: accessToken, practiceDay: day) }
                }
                try? await Task.sleep(nanoseconds: 3_000_000_000)
            }
        }
        .task(id: phase) { await animate() }
        .task(id: "\(phase)-\(ticking)") { await tickElapsed() }
        .onChange(of: scenePhase) { _, phase in
            ticking = phase == .active
        }
    }

    private func tickElapsed() async {
        guard phase == .question, ticking else { return }
        while !Task.isCancelled && phase == .question && ticking {
            try? await Task.sleep(nanoseconds: 1_000_000_000)
            if Task.isCancelled || !ticking || phase != .question { return }
            elapsed += 1000
        }
    }

    private func boot() async {
        // 进入答题加载改为看书 GIF，不再预载 50 帧奔跑 webp。
    }

    private func loadWallet() async {
        let bearer = await AuthSession.shared.validBearer(accessToken)
        var request = URLRequest(url: ApiConfig.baseURL.appendingPathComponent("v1/economy/wallet"))
        request.httpMethod = "GET"
        request.setValue("Bearer \(bearer)", forHTTPHeaderField: "Authorization")
        do {
            let (data, response) = try await URLSession.shared.data(for: request)
            guard let http = response as? HTTPURLResponse, http.statusCode == 200,
                  let json = try JSONSerialization.jsonObject(with: data) as? [String: Any] else { return }
            if let coins = json["coins"] as? Int { coinsTotal = coins }
            else if let coins = json["coins"] as? NSNumber { coinsTotal = coins.intValue }
            if let xp = json["xp_total"] as? Int { xpTotal = xp }
            else if let xp = json["xp_total"] as? NSNumber { xpTotal = xp.intValue }
        } catch {
            // keep previous totals
        }
    }

    private func syncTop(_ live: PracticeSession, answer: PracticeAnswerResponse? = nil) {
        hintLeft = answer?.hint_remaining_today ?? live.hint_remaining_today
        hintInventory = answer?.hint_inventory ?? live.hint_inventory ?? 0
        focusLeft = answer?.focus_remaining ?? live.focus_remaining
        yellowHearts = answer?.yellow_heart_count ?? live.yellow_heart_count ?? 0
        blueHearts = answer?.blue_heart_inventory ?? live.blue_heart_inventory ?? 0
        solutionLeft = live.solution_remaining_today
        if let answer {
            xpTotal = answer.xp_total ?? answer.experience
            if let wallet = answer.wallet { coinsTotal = wallet.coins }
            comboNow = answer.combo
            maxComboShown = max(maxComboShown, answer.max_combo, answer.combo)
        }
    }

    private func applyGate(_ card: PracticeSessionCard) {
        let needs = card.needs_recall == true || rememberedWrong.contains(card.card_id)
        // 后续题目：Hide options initially 打开时初始隐藏选项；关闭时沿用 needs_recall 规则。
        showOptions = hideOptionsInitially ? false : !needs
        selected = []
        judged = nil
    }

    /// 判对后服务端已收走本题并自动前进：四个辅助按钮不再可用（点了必然 MISMATCH）。
    private func cardSettled(_ card: PracticeSessionCard) -> Bool {
        guard let judged, judged.card_id == card.card_id else { return false }
        return judged.auto_advance == true && judged.stay_on_card != true
    }

    private func animate() async {
        guard phase == .loading else { return }
        while !Task.isCancelled && phase == .loading {
            try? await Task.sleep(nanoseconds: 420_000_000)
            glyph = (glyph + 1) % 3
        }
    }

    private func loadingPage(scale: CGFloat, screenWidth: CGFloat) -> some View {
        VStack {
            HStack { back; Spacer() }
            Spacer()
            // 看书 GIF 宽占屏宽 1/2，高按 540:960 自适应；动画与下方「加载中」作为一组居中。
            ReadingLoadingGifView()
                .frame(width: screenWidth * 0.5, height: screenWidth * 0.5 * (960.0 / 540.0))
            HStack(spacing: 4) {
                ForEach(Array(PracticeRules.loading.enumerated()), id: \.offset) { index, char in
                    Text(String(char)).font(qlutchFont("NotoSansSC-SemiBold", index == glyph ? 28 * scale * 1.28 : 28 * scale)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                }
            }
            .padding(.top, 28 * scale)
            Spacer()
        }.padding(16)
    }
    private var failedPage: some View {
        VStack(alignment: .leading) {
            back
            Text(failure).font(qlutchFont("NotoSansSC-Medium", 18)).foregroundStyle(QlutchDarkTheme.ink(Color.primary)).padding(.top, 28)
            Spacer()
        }.padding(16)
    }

    private func captureCoverUnder(from card: PracticeSessionCard, browsingNow: Bool, showOptionsNow: Bool) {
        if reduceMotion {
            coverUnderCard = nil
            return
        }
        coverUnderCard = card
        coverUnderHint = hints[card.card_id]
        coverUnderShowOptions = showOptionsNow || browsingNow
        coverUnderBrowsing = browsingNow
        coverUnderJudged = judged?.card_id == card.card_id ? judged : nil
        coverUnderEliminated = eliminated[card.card_id] ?? []
    }

    private func clearCoverUnder() {
        coverUnderCard = nil
        coverUnderHint = nil
        coverUnderJudged = nil
        coverUnderEliminated = []
    }

    @ViewBuilder private func questionCoverFace(
        card: PracticeSessionCard,
        hint: String?,
        showOptions: Bool,
        browsing: Bool,
        judged: PracticeAnswerResponse?,
        eliminated: Set<String>,
        scale: CGFloat
    ) -> some View {
        let typeLabel: String = {
            if card.type == PracticeCardTypeMultipleChoice { return "多选题" }
            if let label = card.type_label, !label.isEmpty { return label }
            if card.type == PracticeCardTypeTrueFalse { return "判断题" }
            return "单选题"
        }()
        let hinted = !(hint ?? "").isEmpty
        let shownVerdicts = judged?.card_id == card.card_id ? (judged?.option_verdicts ?? []) : (card.option_verdicts ?? [])
        let badge: String = {
            if browsing { return "翻看" }
            if !showOptions { return "阅题" }
            if judged?.card_id == card.card_id && judged?.correct == false { return "重做" }
            return "新题"
        }()
        VStack(alignment: .leading, spacing: (hinted ? 4 : 12) * scale) {
            HStack(spacing: 6 * scale) {
                // 题卡状态标签组件：新题→New、重做→Retry；翻看、阅题是答题过程阶段，没有对应学习状态，保持原文字。
                if let badgeStatus = CardStatus.forExistingBadge(badge) {
                    CardStatusLabel(status: badgeStatus, scale: scale)
                } else {
                    Text(badge).foregroundStyle(Color(red: 0, green: 191/255, blue: 166/255))
                }
                Spacer()
                PackMoreDots(tint: QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)), dot: 3.8 * scale, pitch: 5.9 * scale)
                    .frame(width: 28 * scale, height: 28 * scale)
            }
            if !showOptions && !browsing {
                Text(PracticeRules.displayStem(card.stem, pointTitle: nodeTitle)).font(qlutchFont("NotoSansSC-SemiBold", 20 * scale)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                if let hint, !hint.isEmpty { Text(hint).foregroundStyle(QlutchDarkTheme.muted(Color.secondary)) }
                VStack(spacing: 0) {
                    VStack(spacing: 14 * scale) {
                        RecallThinkMark(scale: scale)
                        Text(PracticeRules.recallHint).font(qlutchFont("NotoSansSC-Regular", 16 * scale)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)))
                    }
                    .padding(.horizontal, 24 * scale).padding(.top, 24 * scale).padding(.bottom, 8 * scale)
                    Text(PracticeRules.showOptions)
                        .font(qlutchFont("NotoSansSC-Bold", 16 * scale))
                        .foregroundStyle(QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)))
                        .frame(maxWidth: .infinity).frame(height: 56 * scale)
                }
                .frame(maxWidth: .infinity)
                .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: 24 * scale))
                .overlay(RoundedRectangle(cornerRadius: 24 * scale).stroke(QlutchDarkTheme.border(Color(red: 228/255, green: 232/255, blue: 245/255)), lineWidth: 1 * scale))
            } else {
                    let revealMode = judged?.action == PracticeAnswerActionReveal
                    let isTrueFalse = card.type == PracticeCardTypeTrueFalse
                    let userChose = judged?.action == PracticeAnswerActionJudge && shownVerdicts.contains(where: { $0.selected })
                    let trueFalseCenter = isTrueFalse && (revealMode || !userChose)
                    let questionOptions: [PublicQuestionOptionUi] = card.options.enumerated().map { index, option in
                        let verdict = shownVerdicts.first(where: { $0.option_id == option.option_id })
                        let elim = eliminated.contains(option.option_id)
                        let letterCorrect = verdict?.is_correct == true && (verdict?.selected == true || revealMode)
                        let letterWrong = verdict?.selected == true && verdict?.is_correct == false
                        let label = PracticeRules.displayOption(option.text, pointTitle: nodeTitle)
                        let labelColor: Color = {
                            if letterCorrect { return PublicQuestionTone.correct }
                            if letterWrong { return PublicQuestionTone.wrong }
                            return PublicQuestionTone.ink
                        }()
                        return PublicQuestionOptionUi(
                            id: option.option_id,
                            text: label,
                            letter: isTrueFalse ? nil : Character(UnicodeScalar(65 + index)!),
                            background: optionColor(option.option_id, verdict, elim, isTrueFalse: isTrueFalse, revealMode: revealMode),
                            contentColor: labelColor,
                            enabled: false,
                            opacity: elim ? 0.45 : 1,
                            showCorrectMark: !elim && letterCorrect,
                            showWrongMark: !elim && letterWrong,
                            isTrueFalse: isTrueFalse,
                            trueFalseCenter: trueFalseCenter,
                            trueFalseIsTrue: label == "正确" || option.text.contains("正确")
                        )
                    }
                    PublicQuestionCardBody(
                        stem: PracticeRules.displayStem(card.stem, pointTitle: nodeTitle),
                        options: questionOptions,
                        tools: [],
                        scale: scale,
                        hintText: hint,
                        toolsLayout: .twoByTwo,
                        compact: hinted,
                        onOptionClick: { _ in },
                        onToolClick: { _ in }
                    )
            }
        }
        .padding(16 * scale)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: 24 * scale))
        .shadow(color: Color(red: 32/255, green: 36/255, blue: 74/255).opacity(0.06), radius: 12 * scale, x: 0, y: 8 * scale)
    }

    @ViewBuilder private func questionPage(scale: CGFloat) -> some View {
        if let session, session.cards.indices.contains(browseIndex ?? cardIndex) {
            let displayIndex = browseIndex ?? cardIndex
            let card = session.cards[displayIndex]
            let typeLabel: String = {
                if card.type == PracticeCardTypeMultipleChoice { return "多选题" }
                if let label = card.type_label, !label.isEmpty { return label }
                if card.type == PracticeCardTypeTrueFalse { return "判断题" }
                return "单选题"
            }()
            let stay = judged?.card_id == card.card_id && judged?.stay_on_card == true && !browsing
            let hinted = !(hints[card.card_id] ?? "").isEmpty
            let enterAngle: CGFloat = cardFlipDir < 0 ? 135 : 45
            let flipRotation = enterAngle + (90 - enterAngle) * flipProgress
            let cardRotationY = 90 - flipRotation
            let cardOffsetX = (1 - flipProgress) * (cardFlipDir < 0 ? -64 : 64)
            VStack(spacing: (hinted ? 6 : 10) * scale) {
                ZStack {
                    HStack {
                        back
                        Spacer()
                        CircleIconButton(diameter: 36, scale: scale, action: { settingsOpen = true }) {
                            CircleIconMark(kind: .Settings)
                        }
                        .accessibilityLabel("设置")
                    }
                    // 页头中间：题型徽章（卡包主题色）+ 知识包主标题 + 下拉箭头。箭头暂无交互口径，只展示。
                    HStack(spacing: 6 * scale) {
                        Text(typeLabel)
                            .font(qlutchFont("NotoSansSC-SemiBold", 11 * scale))
                            .foregroundStyle(.white)
                            .padding(.horizontal, 8 * scale)
                            .padding(.vertical, 3 * scale)
                            .background(packTheme)
                            .clipShape(RoundedRectangle(cornerRadius: 6 * scale))
                        Text(packTitle.isEmpty ? PracticeRules.display : packTitle)
                            .font(qlutchFont("NotoSansSC-SemiBold", 15 * scale))
                            .foregroundStyle(QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)))
                            .lineLimit(1)
                        Canvas { context, size in phosphorFill(context, .caretDown, QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)), size) }
                            .frame(width: 14 * scale, height: 14 * scale)
                    }
                    .padding(.horizontal, 64 * scale)
                }
                .frame(height: 48 * scale)
                .padding(.horizontal, 16 * scale)
                HStack(spacing: 10 * scale) {
                    GeometryReader { bar in
                        ZStack(alignment: .leading) {
                            Capsule().fill(Color(red: 228/255, green: 232/255, blue: 245/255))
                            Capsule().fill(packTheme)
                                .frame(width: bar.size.width * PracticeRules.progressFraction(answered: progressAnswered, total: session.total_count))
                        }
                    }
                    .frame(height: 6 * scale)
                    Text(PracticeRules.progress(answered: progressAnswered, total: session.total_count))
                        .font(qlutchFont("NotoSansSC-SemiBold", 12 * scale))
                        .foregroundStyle(QlutchDarkTheme.muted(Color(red: 146/255, green: 152/255, blue: 188/255)))
                }
                .padding(.horizontal, 24 * scale)
                HStack(spacing: 12 * scale) {
                    topStat(icons.key, "\(hintLeft + hintInventory)", scale)
                    topStat(icons.redHeart, "\(focusLeft)", scale)
                    if blueHearts > 0 { topStat(icons.blueHeart, "\(blueHearts)", scale) }
                    if yellowHearts > 0 { topStat(icons.yellowHeart, "\(yellowHearts)", scale) }
                    Spacer()
                    if let mul = PublicRewardCardFactory.comboMultiplierLabel(maxComboShown) {
                        HStack(spacing: 4 * scale) {
                            if let target = UIImage(named: "PracticeRun/target-badge") ?? UIImage(contentsOfFile: Bundle.main.path(forResource: "target-badge", ofType: "png", inDirectory: "PracticeRun") ?? "") {
                                Image(uiImage: target).resizable().scaledToFit().frame(width: 22 * scale, height: 22 * scale)
                            }
                            Text(mul)
                                .font(qlutchFont("NotoSansSC-SemiBold", 13 * scale))
                                .foregroundStyle(Color(red: 1, green: 107/255, blue: 53/255))
                        }
                    }
                    topStat(icons.coin, "\(coinsTotal)", scale)
                    topStat(icons.xp, "\(xpTotal)", scale)
                }
                .padding(.horizontal, 24 * scale)
                // 题卡后方背景：知识包主题色，直角（验收：不要圆角）。
                ScrollView {
                    ZStack(alignment: .top) {
                    if let under = coverUnderCard, flipProgress < 1, !reduceMotion {
                        questionCoverFace(
                            card: under,
                            hint: coverUnderHint,
                            showOptions: coverUnderShowOptions,
                            browsing: coverUnderBrowsing,
                            judged: coverUnderJudged,
                            eliminated: coverUnderEliminated,
                            scale: scale
                        )
                    }
                    VStack(alignment: .leading, spacing: (hinted ? 4 : 12) * scale) {
                                                HStack(spacing: 6 * scale) {
                            // 题卡状态标签组件：新题→New、重做→Retry；翻看、阅题是答题过程阶段，没有对应学习状态，保持原文字。
                            if let badgeStatus = CardStatus.forExistingBadge(badgeText(card)) {
                                CardStatusLabel(status: badgeStatus, scale: scale)
                            } else {
                                Text(badgeText(card)).foregroundStyle(Color(red: 0, green: 191/255, blue: 166/255))
                            }
                            Spacer()
                            Button { cardMenuOpen = true } label: {
                                PackMoreDots(tint: QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)), dot: 3.8 * scale, pitch: 5.9 * scale)
                                    .frame(width: 28 * scale, height: 28 * scale)
                            }
                            .buttonStyle(.plain)
                            // 题卡三点弹框：参考知识包卡片三点后的弹框（popover + 白卡 210 / r16 / 行高 44 / 分隔线 / 右侧 24 Phosphor 线性图标）。
                            .popover(isPresented: $cardMenuOpen, attachmentAnchor: .point(.bottom), arrowEdge: .top) {
                                QuizCardActionMenu(scale: scale) { cardMenuOpen = false }
                                    .presentationCompactAdaptation(.popover)
                                    .presentationBackground(.clear)
                            }
                        }
                        if !showOptions && !browsing {
                            Text(PracticeRules.displayStem(card.stem, pointTitle: nodeTitle)).font(qlutchFont("NotoSansSC-SemiBold", 20 * scale)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                            if let hint = hints[card.card_id] { Text(hint).foregroundStyle(QlutchDarkTheme.muted(Color.secondary)) }
                            VStack(spacing: 0) {
                                VStack(spacing: 14 * scale) {
                                    RecallThinkMark(scale: scale)
                                    Text(PracticeRules.recallHint).font(qlutchFont("NotoSansSC-Regular", 16 * scale)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)))
                                }
                                .padding(.horizontal, 24 * scale).padding(.top, 24 * scale).padding(.bottom, 8 * scale)
                                Button(PracticeRules.showOptions) { showOptions = true }
                                    .font(qlutchFont("NotoSansSC-Bold", 16 * scale))
                                    .foregroundStyle(QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)))
                                    .frame(maxWidth: .infinity).frame(height: 56 * scale)
                            }
                            .frame(maxWidth: .infinity)
                            .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: 24 * scale))
                            .overlay(RoundedRectangle(cornerRadius: 24 * scale).stroke(QlutchDarkTheme.border(Color(red: 228/255, green: 232/255, blue: 245/255)), lineWidth: 1 * scale))
                        } else {
                            let shownVerdicts = judged?.card_id == card.card_id ? (judged?.option_verdicts ?? []) : (card.option_verdicts ?? [])
                            let revealMode = judged?.action == PracticeAnswerActionReveal
                            let isTrueFalse = card.type == PracticeCardTypeTrueFalse
                            let userChose = !selected.isEmpty || (judged?.action == PracticeAnswerActionJudge && shownVerdicts.contains(where: { $0.selected }))
                            let trueFalseCenter = isTrueFalse && (revealMode || !userChose)
                            let multi = card.type == PracticeCardTypeMultipleChoice
                            let questionOptions: [PublicQuestionOptionUi] = card.options.enumerated().map { index, option in
                                let verdict = shownVerdicts.first(where: { $0.option_id == option.option_id })
                                let elim = eliminated[card.card_id]?.contains(option.option_id) == true
                                let picked = verdict?.selected == true
                                let letterCorrect = verdict?.is_correct == true && (verdict?.selected == true || revealMode)
                                let letterWrong = verdict?.selected == true && verdict?.is_correct == false
                                let label = PracticeRules.displayOption(option.text, pointTitle: nodeTitle)
                                let labelColor: Color = {
                                    if letterCorrect { return PublicQuestionTone.correct }
                                    if letterWrong { return PublicQuestionTone.wrong }
                                    return PublicQuestionTone.ink
                                }()
                                let clickable = !(browsing || elim || picked || busy || (stay && !multi))
                                return PublicQuestionOptionUi(
                                    id: option.option_id,
                                    text: label,
                                    letter: isTrueFalse ? nil : Character(UnicodeScalar(65 + index)!),
                                    background: optionColor(option.option_id, verdict, elim, isTrueFalse: isTrueFalse, revealMode: revealMode),
                                    contentColor: labelColor,
                                    enabled: clickable,
                                    opacity: elim ? 0.45 : 1,
                                    showCorrectMark: !elim && letterCorrect,
                                    showWrongMark: !elim && letterWrong,
                                    isTrueFalse: isTrueFalse,
                                    trueFalseCenter: trueFalseCenter,
                                    trueFalseIsTrue: label == "正确" || option.text.contains("正确")
                                )
                            }
                            let questionTools: [PublicQuestionToolUi] = (showOptions || browsing) ? [
                                PublicQuestionToolUi(id: "hint", label: PracticeRules.hint, icon: icons.key),
                                PublicQuestionToolUi(id: "answer", label: PracticeRules.answer, icon: icons.answer),
                                PublicQuestionToolUi(id: "solution", label: PracticeRules.solution, icon: icons.explain),
                                PublicQuestionToolUi(id: "askFriend", label: PracticeRules.askFriend, icon: icons.askFriend),
                            ] : []
                            PublicQuestionCardBody(
                                stem: PracticeRules.displayStem(card.stem, pointTitle: nodeTitle),
                                options: questionOptions,
                                tools: questionTools,
                                scale: scale,
                                hintText: hints[card.card_id],
                                toolsLayout: .twoByTwo,
                                compact: hinted,
                                onOptionClick: { id in Task { await toggle(id, card) } },
                                onToolClick: { id in
                                    switch id {
                                    case "hint": Task { await askHint(session, card) }
                                    case "answer": Task { await reveal(session, card) }
                                    case "solution": Task { await openSolution(session, card) }
                                    case "askFriend": TopToastCenter.shared.showCapsule(PracticeRules.comingSoon)
                                    default: break
                                    }
                                }
                            )
                        }
                    }
                    .padding(16 * scale)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: 24 * scale))
                    .shadow(color: Color(red: 32/255, green: 36/255, blue: 74/255).opacity(0.06), radius: 12 * scale, x: 0, y: 8 * scale)
                    .rotation3DEffect(.degrees(Double(cardRotationY)), axis: (x: 0, y: 1, z: 0), perspective: 0.65)
                    .offset(x: cardOffsetX * scale)
                    .padding(.horizontal, 20 * scale)
                    .padding(.vertical, (hinted ? 4 : 14) * scale)
                    .onChange(of: cardFlipTick) { _, _ in
                        if reduceMotion {
                            flipProgress = 1
                            clearCoverUnder()
                        } else {
                            flipProgress = 0
                            withAnimation(.easeOut(duration: 0.42)) {
                                flipProgress = 1
                            }
                            DispatchQueue.main.asyncAfter(deadline: .now() + 0.42) {
                                clearCoverUnder()
                            }
                        }
                    }
                    } // ZStack cover
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(
                    Rectangle().fill(packTheme)
                )
                .padding(.top, 10 * scale)
                HStack(spacing: 12 * scale) {
                    softNav("上一题", enabled: displayIndex > 0, scale: scale, leading: true) {
                        let idx = displayIndex - 1
                        if idx >= 0 {
                            captureCoverUnder(from: card, browsingNow: browsing, showOptionsNow: showOptions)
                            cardFlipDir = -1
                            cardFlipTick += 1
                            browseIndex = idx
                        }
                    }
                    outlineNav("下一题", enabled: stay || displayIndex < session.cards.count - 1, scale: scale, trailing: true) {
                        if stay {
                            Task { await advance(session, card) }
                        } else {
                            let idx = displayIndex + 1
                            if idx == answerCursor {
                                captureCoverUnder(from: card, browsingNow: browsing, showOptionsNow: showOptions)
                                cardFlipDir = 1
                                cardFlipTick += 1
                                browseIndex = nil
                            } else if idx < session.cards.count {
                                captureCoverUnder(from: card, browsingNow: browsing, showOptionsNow: showOptions)
                                cardFlipDir = 1
                                cardFlipTick += 1
                                browseIndex = idx
                            }
                        }
                    }
                }
                .padding(.horizontal, 24 * scale)
            }
            .padding(.vertical, 12 * scale)
        }
    }

    private func badgeText(_ card: PracticeSessionCard) -> String {
        if browsing { return "翻看" }
        if !showOptions { return "阅题" }
        if judged?.card_id == card.card_id && judged?.correct == false { return "重做" }
        return "新题"
    }


    private func answerLabel(for card: PracticeSessionCard, selectedIds: [String], correctIds: [String]?) -> String {
        let ids = selectedIds.isEmpty ? (correctIds ?? []) : selectedIds
        return card.options.filter { ids.contains($0.option_id) }.map { PracticeRules.displayOption($0.text, pointTitle: nodeTitle) }.joined(separator: " · ")
    }

    private func upsertAnswered(_ card: PracticeSessionCard, selectedIds: [String], correctIds: [String]?) {
        let row = AnsweredPracticeRow(
            id: card.card_id,
            stem: PracticeRules.displayStem(card.stem, pointTitle: nodes.first { $0.id == card.node_id }?.title ?? nodeTitle),
            answerText: answerLabel(for: card, selectedIds: selectedIds, correctIds: correctIds)
        )
        answeredRows.removeAll { $0.id == card.card_id }
        answeredRows.append(row)
    }

    private func resultPage(scale: CGFloat) -> some View {
        let titleInk = Color(red: 28/255, green: 31/255, blue: 51/255)
        let page = QlutchDarkTheme.page(Color(red: 249/255, green: 250/255, blue: 252/255))
        return ZStack(alignment: .bottom) {
            ScrollView {
                VStack(spacing: 12 * scale) {
                    Color.clear.frame(height: 48 * scale)
                    VStack(spacing: 2 * scale) {
                        Text("答题").font(qlutchFont("NotoSansSC-Bold", 14 * scale)).foregroundStyle(QlutchDarkTheme.ink(titleInk))
                        Text("完成").font(qlutchFont("NotoSansSC-Bold", 34 * scale)).foregroundStyle(QlutchDarkTheme.ink(titleInk))
                    }
                    HStack(spacing: 8 * scale) {
                        let maxCombo = Int(result?.max_combo ?? session?.max_combo ?? 0)
                        if let mul = PublicRewardCardFactory.comboMultiplierLabel(maxCombo) {
                            // 完成页倍数：与同排经验、金币胶囊同形状、同内边距；底色取倍数橙色的浅色调。
                            resultRewardChip(
                                UIImage(contentsOfFile: Bundle.main.path(forResource: "target-badge", ofType: "png", inDirectory: "PracticeRun") ?? ""),
                                mul,
                                Color(red: 1, green: 237/255, blue: 228/255),
                                Color(red: 1, green: 107/255, blue: 53/255),
                                scale
                            )
                        }
                        resultRewardChip(icons.xp, "+\(sessionXpEarned) XP", Color(red: 220/255, green: 252/255, blue: 231/255), Color(red: 24/255, green: 163/255, blue: 74/255), scale)
                        resultRewardChip(icons.coin, "+\(result?.coins_earned ?? 0)", Color(red: 1, green: 246/255, blue: 217/255), titleInk, scale)
                    }
                    VStack(spacing: 10 * scale) {
                        Text(nodeTitle.isEmpty ? "知识点" : nodeTitle)
                            .font(qlutchFont("NotoSansSC-SemiBold", 16 * scale)).foregroundStyle(QlutchDarkTheme.ink(titleInk))
                        ResultAccuracyRingView(
                            size: 121 * scale,
                            coinsEarned: result?.coins_earned ?? 0,
                            totalCount: result?.total_count ?? 0,
                            passed: PracticeRules.knowledgePointPassed(result?.crystal_state),
                            reduceMotion: reduceMotion,
                            onStartSuccessCelebration: { celebrateIfPassed(result) }
                        )
                        Text("知识点尽入脑海").font(qlutchFont("NotoSansSC-Regular", 13 * scale)).foregroundStyle(QlutchDarkTheme.muted(Color(red: 90/255, green: 96/255, blue: 130/255)))
                        if result?.check_in_feedback == true {
                            Text("今日打卡奖励已发放").foregroundStyle(Color(red: 0, green: 191/255, blue: 166/255))
                        }
                        ActionButton(type: .Secondary, label: "来一轮艰难模式", scale: scale, iconSize: 28, heightPx: 48, action: { TopToastCenter.shared.showCapsule("即将开放") }) {
                            if let img = icons.modeHard { Image(uiImage: img).resizable().scaledToFit() }
                        }
                        ActionButton(type: .Secondary, label: "来一轮竞速模式", scale: scale, iconSize: 28, heightPx: 48, action: { TopToastCenter.shared.showCapsule("即将开放") }) {
                            if let img = icons.modeSpeed { Image(uiImage: img).resizable().scaledToFit() }
                        }
                    }
                    .padding(18 * scale)
                    .frame(maxWidth: .infinity)
                    .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: 22 * scale))
                    if !answeredRows.isEmpty {
                        Text("已作答").font(qlutchFont("NotoSansSC-SemiBold", 14 * scale)).foregroundStyle(QlutchDarkTheme.ink(titleInk)).frame(maxWidth: .infinity, alignment: .leading)
                        ForEach(answeredRows) { row in
                            VStack(alignment: .leading, spacing: 6 * scale) {
                                Text(row.stem).font(qlutchFont("NotoSansSC-Medium", 15 * scale)).foregroundStyle(QlutchDarkTheme.muted(Color(red: 45/255, green: 49/255, blue: 84/255)))
                                if !row.answerText.isEmpty {
                                    Text(row.answerText).font(qlutchFont("NotoSansSC-Regular", 14 * scale)).foregroundStyle(QlutchDarkTheme.muted(Color(red: 90/255, green: 96/255, blue: 140/255)))
                                }
                                ActionButton(type: .Secondary, label: "讲解", scale: scale, heightPx: 40, action: { Task { await openSolutionFromResult(row) } }) {
                                    if let img = icons.explain {
                                        Image(uiImage: img).resizable().scaledToFit()
                                    }
                                }
                            }
                            .padding(.horizontal, 12 * scale).padding(.vertical, 14 * scale)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: 20 * scale))
                            .overlay(RoundedRectangle(cornerRadius: 20 * scale).stroke(QlutchDarkTheme.border(Color(red: 232/255, green: 234/255, blue: 244/255)), lineWidth: 1))
                        }
                    }
                    Color.clear.frame(height: 140 * scale)
                }
                .padding(.horizontal, 24 * scale)
            }
            VStack(spacing: 10 * scale) {
                ActionButton(type: .Secondary, label: "用这套卡组挑战好友", scale: scale, iconSize: 22, heightPx: 50, action: { TopToastCenter.shared.showCapsule("即将开放") }) {
                    if let img = icons.modeChallenge { Image(uiImage: img).resizable().scaledToFit() }
                }
                ActionButton(type: .Primary, label: PracticeRules.continueTitle, scale: scale, heightPx: 50, action: {
                    if sessionEggDropped { phase = .monsterEgg } else {
                    Task {
                        let roundId = session?.session_id ?? ""
                        let got = await StreakRemote.get(accessToken: accessToken, roundId: roundId)
                        let snap = got?.snapshot
                        if StreakCalendarLayout.shouldShowReminder(snapshot: snap, roundId: roundId) {
                            await MainActor.run {
                                streakReminderSnap = snap
                                phase = .streakReminder
                            }
                        } else {
                            await MainActor.run { onLeave() }
                        }
                    }
                }
                })
            }
            .padding(.horizontal, 24 * scale)
            .padding(.top, 24 * scale)
            .padding(.bottom, 16 * scale)
            .frame(maxWidth: .infinity)
            .background(LinearGradient(colors: [page.opacity(0), page, page], startPoint: .top, endPoint: .bottom))
            VStack {
                HStack {
                    Button(action: {
                        // Path 18 / AC27: close leaves original way; egg first if dropped. Close does not decide reminder.
                        if sessionEggDropped {
                            phase = .monsterEgg
                        } else {
                            onLeave()
                        }
                    }) {
                        Text("×").font(qlutchFont("NotoSansSC-SemiBold", 22 * scale)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                            .frame(width: 36 * scale, height: 36 * scale)
                            .background(QlutchDarkTheme.surface(Color.white), in: Circle())
                    }
                    .padding(.leading, 16 * scale)
                    Spacer()
                }
                .frame(height: 48 * scale)
                Spacer(minLength: 0)
            }
            .allowsHitTesting(true)
        }
        .background(page)
        .task(id: result?.check_in_feedback) {
            if result?.check_in_feedback == true { SavedStreak.mark(accessToken: accessToken) }
        }
    }

    @ViewBuilder
    private func resultRewardChip(_ icon: UIImage?, _ label: String, _ bg: Color, _ fg: Color, _ scale: CGFloat) -> some View {
        HStack(spacing: 4 * scale) {
            if let icon {
                Image(uiImage: icon).resizable().scaledToFit().frame(width: 18 * scale, height: 18 * scale)
            }
            Text(label).font(qlutchFont("NotoSansSC-SemiBold", 12 * scale)).foregroundStyle(fg)
        }
        .padding(.horizontal, 10 * scale).padding(.vertical, 6 * scale)
        .background(bg, in: Capsule())
    }

    private func resultModeRow(_ title: String, scale: CGFloat) -> some View {
        Button(title) { TopToastCenter.shared.showCapsule(PracticeRules.comingSoon) }
            .font(qlutchFont("NotoSansSC-Bold", 12 * scale))
            .foregroundStyle(QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)))
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.leading, 14 * scale)
            .frame(height: 48 * scale)
            .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: 12 * scale))
            .overlay(RoundedRectangle(cornerRadius: 12 * scale).stroke(QlutchDarkTheme.border(Color(red: 229/255, green: 231/255, blue: 235/255)), lineWidth: 1))
    }

    private func solutionPage(scale: CGFloat) -> some View {
        let laid = PracticeRules.layoutSolution(solutionText)
        let freshTurns = hiddenTurns < 0 ? [] : Array(laid.turns.dropFirst(hiddenTurns))
        let answered = session?.answered_count ?? 0
        let total = session?.total_count ?? 0
        return VStack(spacing: 0) {
            ZStack {
                HStack {
                    Button(action: {
                        phase = solutionFromResult ? .result : .question
                        solutionFromResult = false
                    }) {
                        Text("×").font(qlutchFont("NotoSansSC-SemiBold", 22 * scale)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)))
                            .frame(width: 36 * scale, height: 36 * scale)
                    }
                    Spacer()
                }
                Text(PracticeRules.display).font(qlutchFont("NotoSansSC-SemiBold", 16 * scale)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)))
            }
            .frame(height: 48 * scale)
            HStack(spacing: 8 * scale) {
                GeometryReader { bar in
                    ZStack(alignment: .leading) {
                        Capsule().fill(Color(red: 229/255, green: 232/255, blue: 245/255))
                        Capsule().fill(Color(red: 108/255, green: 92/255, blue: 231/255))
                            .frame(width: bar.size.width * PracticeRules.progressFraction(answered: answered, total: total))
                    }
                }
                .frame(height: 6 * scale)
                Text(PracticeRules.progress(answered: answered, total: total))
                    .font(qlutchFont("NotoSansSC-Medium", 12 * scale))
                    .foregroundStyle(QlutchDarkTheme.muted(Color(red: 90/255, green: 96/255, blue: 130/255)))
            }
            .frame(height: 20 * scale)
            HStack(spacing: 12 * scale) {
                topStat(icons.key, "\(hintLeft + hintInventory)", scale)
                topStat(icons.redHeart, "\(focusLeft)", scale)
                topStat(icons.blueHeart, "\(blueHearts)", scale)
                Spacer()
                topStat(icons.coin, "\(coinsTotal)", scale)
                topStat(icons.xp, "\(xpTotal)", scale)
                    .font(qlutchFont("NotoSansSC-SemiBold", 12 * scale))
                    .foregroundStyle(Color(red: 32/255, green: 36/255, blue: 74/255))
                    .padding(.horizontal, 10 * scale).padding(.vertical, 6 * scale)
                    .background(Color(red: 255/255, green: 246/255, blue: 219/255), in: Capsule())
            }
            .frame(height: 40 * scale)
            ScrollViewReader { proxy in
            ScrollView {
                VStack(alignment: .leading, spacing: (askingFollow ? 6 : 12) * scale) {
                    if !askingFollow {
                        HStack(spacing: 8 * scale) {
                            if let fox = icons.fox {
                                Image(uiImage: fox).resizable().scaledToFit().frame(width: 36 * scale, height: 36 * scale).clipShape(Circle())
                            }
                            Text(PracticeRules.solutionAuthor).font(qlutchFont("NotoSansSC-SemiBold", 14 * scale)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)))
                        }
                    }
                    Text(nodeTitle.isEmpty ? PracticeRules.solution : nodeTitle)
                        .id("solution-start")
                        .font(qlutchFont("NotoSansSC-SemiBold", (askingFollow ? 16 : 20) * scale))
                        .foregroundStyle(QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)))
                    ForEach(Array(laid.paragraphs.enumerated()), id: \.offset) { _, paragraph in
                        Text(paragraph).font(qlutchFont("NotoSansSC-Regular", 15 * scale)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255))).lineSpacing((askingFollow ? 4 : 8) * scale)
                    }
                    if !askingFollow {
                        VStack(alignment: .leading, spacing: 10 * scale) {
                            Text(PracticeRules.keyPoints).font(qlutchFont("NotoSansSC-SemiBold", 16 * scale)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)))
                            ForEach(Array(laid.points.enumerated()), id: \.offset) { _, point in
                                HStack(alignment: .top, spacing: 8 * scale) {
                                    Circle().fill(Color(red: 108/255, green: 92/255, blue: 231/255)).frame(width: 6 * scale, height: 6 * scale).padding(.top, 6 * scale)
                                    Text(PracticeRules.displayOption(point, pointTitle: nodeTitle)).font(qlutchFont("NotoSansSC-Regular", 13 * scale)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)))
                                }
                            }
                        }
                    }
                    ForEach(Array(freshTurns.enumerated()), id: \.offset) { _, turn in
                        let plain = turn.question == PracticeRules.plain
                        Text(plain ? PracticeRules.plainBubble : turn.question)
                            .font(qlutchFont("NotoSansSC-Medium", 13 * scale))
                            .foregroundStyle(Color(red: 108/255, green: 92/255, blue: 231/255))
                            .padding(.horizontal, 14 * scale).padding(.vertical, 12 * scale)
                            .background(Color(red: 236/255, green: 233/255, blue: 255/255), in: RoundedRectangle(cornerRadius: 16 * scale))
                            .frame(maxWidth: .infinity, alignment: .trailing)
                        HStack(spacing: 8 * scale) {
                            if let fox = icons.fox {
                                Image(uiImage: fox).resizable().scaledToFit().frame(width: 28 * scale, height: 28 * scale).clipShape(Circle())
                            }
                            Text(PracticeRules.solutionAuthor).font(qlutchFont("NotoSansSC-SemiBold", 13 * scale)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                        }
                        if plain {
                            Text(PracticeRules.plainTitle).font(qlutchFont("NotoSansSC-SemiBold", 15 * scale)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                        }
                        if !turn.reply.isEmpty {
                            Text(turn.reply).font(qlutchFont("NotoSansSC-Regular", 15 * scale)).foregroundStyle(QlutchDarkTheme.ink(Color.primary)).lineSpacing(8 * scale)
                        }
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.top, askingFollow ? 0 : 8 * scale)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
            .onChange(of: askingFollow) { _, open in
                if open { proxy.scrollTo("solution-start", anchor: .top) }
            }
            }
            if askingFollow {
                VStack(alignment: .leading, spacing: 6 * scale) {
                    Text(PracticeRules.keyPoints).font(qlutchFont("NotoSansSC-SemiBold", 16 * scale)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)))
                    ForEach(Array(laid.points.enumerated()), id: \.offset) { _, point in
                        HStack(alignment: .top, spacing: 8 * scale) {
                            Circle().fill(Color(red: 108/255, green: 92/255, blue: 231/255)).frame(width: 6 * scale, height: 6 * scale).padding(.top, 6 * scale)
                            Text(PracticeRules.displayOption(point, pointTitle: nodeTitle)).font(qlutchFont("NotoSansSC-Regular", 13 * scale)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)))
                        }
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.bottom, 8 * scale)
            }
            VStack(spacing: 10 * scale) {
                        HStack(spacing: 10 * scale) {
                            explainAction(PracticeRules.plain, .plain, scale) { Task { await ask(PracticeRules.plain) } }
                            explainAction(PracticeRules.follow, .follow, scale, selected: askingFollow) { askingFollow = true }
                        }
                        HStack(spacing: 10 * scale) {
                            explainAction(PracticeRules.detail, .detail, scale) { TopToastCenter.shared.showCapsule(PracticeRules.comingSoon) }
                            explainAction(PracticeRules.share, .share, scale) { TopToastCenter.shared.showCapsule(PracticeRules.comingSoon) }
                        }
            }
            if askingFollow {
                HStack(spacing: 8 * scale) {
                    ZStack(alignment: .leading) {
                        if followup.isEmpty {
                            Text(PracticeRules.askPlaceholder)
                                .font(qlutchFont("NotoSansSC-Regular", 13 * scale))
                                .foregroundStyle(QlutchDarkTheme.muted(Color(red: 90/255, green: 96/255, blue: 130/255)))
                                .padding(.horizontal, 14 * scale)
                        }
                        TextField("", text: $followup)
                            .font(qlutchFont("NotoSansSC-Regular", 13 * scale))
                            .foregroundStyle(QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)))
                            .padding(.horizontal, 14 * scale)
                            .submitLabel(.send)
                            .onSubmit { sendFollow() }
                    }
                    .frame(height: 36 * scale)
                    .background(QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: 18 * scale))
                    .overlay(RoundedRectangle(cornerRadius: 18 * scale).stroke(QlutchDarkTheme.border(Color(red: 224/255, green: 229/255, blue: 242/255)), lineWidth: 1 * scale))
                    Button(action: sendFollow) {
                        Text("↑").font(qlutchFont("NotoSansSC-Medium", 18 * scale)).foregroundStyle(.white)
                            .frame(width: 36 * scale, height: 36 * scale)
                    }
                    .background(Color(red: 124/255, green: 92/255, blue: 252/255), in: RoundedRectangle(cornerRadius: 18 * scale))
                    Button(action: { followup = ""; askingFollow = false }) {
                        Text("×").font(qlutchFont("NotoSansSC-SemiBold", 14 * scale)).foregroundStyle(QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)))
                            .frame(width: 36 * scale, height: 36 * scale)
                    }
                    .background(QlutchDarkTheme.surface(Color.white), in: Circle())
                    .overlay(Circle().stroke(QlutchDarkTheme.border(Color(red: 224/255, green: 229/255, blue: 242/255)), lineWidth: 1 * scale))
                }
                .frame(height: 48 * scale)
                .padding(.horizontal, 16 * scale)
            }
            if !askingFollow {
                Button(PracticeRules.continueTitle) {
                    phase = solutionFromResult ? .result : .question
                    solutionFromResult = false
                }
                .font(qlutchFont("NotoSansSC-SemiBold", 16 * scale)).foregroundStyle(.white)
                .frame(maxWidth: .infinity).frame(height: 52 * scale)
                .background(Color(red: 108/255, green: 92/255, blue: 231/255), in: RoundedRectangle(cornerRadius: 18 * scale))
                .padding(.top, 16 * scale)
            }
        }
        .padding(.horizontal, 20 * scale)
        .background(QlutchDarkTheme.page(Color(red: 246/255, green: 248/255, blue: 255/255)))
    }

    private func sendFollow() {
        let question = followup.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !question.isEmpty else { return }
        followup = ""
        askingFollow = false
        Task { await ask(question) }
    }

    private func explainAction(_ title: String, _ glyph: ExplainGlyph, _ scale: CGFloat, selected: Bool = false, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 6 * scale) {
                ExplainMark(glyph: glyph).frame(width: 16 * scale, height: 16 * scale)
                Text(title).font(qlutchFont("NotoSansSC-SemiBold", 13 * scale))
                    .foregroundStyle(selected ? Color(red: 108/255, green: 92/255, blue: 231/255) : QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)))
            }
            .frame(maxWidth: .infinity).frame(height: 48 * scale)
        }
        .background(selected ? Color(red: 236/255, green: 233/255, blue: 255/255) : QlutchDarkTheme.surface(Color.white), in: RoundedRectangle(cornerRadius: 16 * scale))
        .overlay(RoundedRectangle(cornerRadius: 16 * scale).stroke(selected ? Color(red: 108/255, green: 92/255, blue: 231/255) : QlutchDarkTheme.border(Color(red: 224/255, green: 229/255, blue: 242/255)), lineWidth: (selected ? 1.5 : 1) * scale))
    }

    /// 答题页设置半屏（附件2、附件3）。外壳用公共 PublicSheet；选项与开关目前只在本次打开期间保存，未接后端设置。
    private var quizSettingsSheet: some View {
        let groupInk = Color(red: 63/255, green: 74/255, blue: 90/255)
        let rowInk = Color(red: 31/255, green: 41/255, blue: 55/255)
        let line = Color(red: 229/255, green: 231/255, blue: 235/255)
        let ink = Color(red: 32/255, green: 36/255, blue: 74/255)
        let styles = ["Mixed", "Multiple choice only", "Typing preferred", "Flashcards only"]
        func radio(_ selected: Bool, _ enabled: Bool) -> some View {
            ZStack {
                Circle().strokeBorder(selected ? QlutchDarkTheme.ink(ink) : (enabled ? Color(red: 156/255, green: 163/255, blue: 175/255) : line), lineWidth: 1.5)
                if selected { Circle().fill(QlutchDarkTheme.ink(ink)).frame(width: 12, height: 12) }
            }
            .frame(width: 22, height: 22)
        }
        func choiceRow(_ label: String, selected: Bool, enabled: Bool = true, action: @escaping () -> Void) -> some View {
            Button(action: { if enabled { action() } }) {
                HStack {
                    Text(label).font(qlutchFont("NotoSansSC-Regular", 16)).foregroundStyle(enabled ? QlutchDarkTheme.ink(rowInk) : Color(red: 182/255, green: 188/255, blue: 198/255))
                    Spacer()
                    radio(selected, enabled)
                }
                .padding(.horizontal, 16).padding(.vertical, 12).frame(minHeight: 56)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .disabled(!enabled)
        }
        func toggleRow(_ label: String, on: Binding<Bool>) -> some View {
            HStack {
                Text(label).font(qlutchFont("NotoSansSC-Regular", 16)).foregroundStyle(QlutchDarkTheme.ink(rowInk))
                Spacer()
                ShellToggle(on: on)
            }
            .padding(.horizontal, 16).padding(.vertical, 12).frame(minHeight: 56)
        }
        func groupLabel(_ text: String) -> some View {
            Text(text).font(qlutchFont("NotoSansSC-SemiBold", 15)).foregroundStyle(QlutchDarkTheme.ink(groupInk))
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.top, 20).padding(.bottom, 10)
        }
        let divider = Rectangle().fill(line).frame(height: 1).padding(.horizontal, 16)
        return GeometryReader { proxy in
            let cap = publicSheetScreenCapHeight(viewportHeight: proxy.size.height, fraction: 0.9)
            PublicSheet(
                onDismiss: { settingsOpen = false },
                onClose: { settingsOpen = false },
                title: AnyView(Text("Quiz Settings").font(qlutchFont("NotoSansSC-SemiBold", 18)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))),
                heightCap: cap
            ) {
            VStack(spacing: 0) {
                groupLabel("Preferred question style")
                VStack(spacing: 0) {
                    ForEach(Array(styles.enumerated()), id: \.offset) { index, label in
                        if index > 0 { divider }
                        choiceRow(label, selected: quizStyle == index) { quizStyle = index }
                    }
                }
                .overlay(RoundedRectangle(cornerRadius: 16).stroke(line, lineWidth: 1))
                groupLabel("Spaced repetition")
                VStack(spacing: 0) {
                    choiceRow("All cards (\(packCardCount))", selected: true) {}
                    divider
                    choiceRow("Due cards (0)", selected: false, enabled: false) {}
                }
                .overlay(RoundedRectangle(cornerRadius: 16).stroke(line, lineWidth: 1))
                groupLabel("Settings")
                VStack(spacing: 0) {
                    toggleRow("Hide options initially", on: $hideOptionsInitially)
                    divider
                    toggleRow("Lightning rounds", on: $lightningRounds)
                    divider
                    toggleRow("Spelling mistakes allowed", on: $spellingAllowed)
                }
                .overlay(RoundedRectangle(cornerRadius: 16).stroke(line, lineWidth: 1))
                Button {
                    settingsOpen = false
                    ShareFlowCenter.shared.openPackShare(
                        SharePackRequest(
                            title: packTitle,
                            sheets: PackPageLogic.counted(PackPageLogic.cards, packCardCount),
                            packId: packId
                        )
                    )
                } label: {
                    HStack(spacing: 8) {
                        Canvas { context, size in phosphorFill(context, .uploadSimple, QlutchDarkTheme.ink(ink), size) }.frame(width: 20, height: 20)
                        Text("Share quiz").font(qlutchFont("NotoSansSC-SemiBold", 16)).foregroundStyle(QlutchDarkTheme.ink(rowInk))
                    }
                    .frame(maxWidth: .infinity).frame(height: 52)
                    .overlay(Capsule().stroke(line, lineWidth: 1))
                }
                .buttonStyle(.plain)
                .padding(.top, 16)
            }
            .padding(.bottom, 8)
        }
        }
        .onChange(of: hideOptionsInitially) { _, hide in
            // 打开：当前未作答的题立刻进入先隐藏选项；关掉：立刻显示选项。
            if hide {
                if judged == nil { showOptions = false }
            } else {
                showOptions = true
            }
        }
    }

    private var focusSheet: some View {
        PublicSheet(onDismiss: closeFocus, onClose: closeFocus, title: AnyView(Text(PracticeRules.focusTitle).font(qlutchFont("NotoSansSC-SemiBold", 18)))) {
            VStack(spacing: 12) {
                Text("0").font(qlutchFont("NotoSansSC-SemiBold", 15)).foregroundStyle(QlutchDarkTheme.muted(Color(red: 55/255, green: 65/255, blue: 81/255)))
                Text(PracticeRules.cooldown).font(qlutchFont("NotoSansSC-Regular", 13)).foregroundStyle(QlutchDarkTheme.muted(Color(red: 90/255, green: 96/255, blue: 130/255)))
                ZStack(alignment: .leading) {
                    Capsule().fill(Color(red: 229/255, green: 231/255, blue: 235/255)).frame(height: 8)
                    Capsule().fill(Color(red: 248/255, green: 90/255, blue: 90/255)).frame(width: 100, height: 8)
                }.frame(maxWidth: .infinity).padding(.horizontal, 24)
                Text("开通VIP，进入无限制专注心模式").font(qlutchFont("NotoSansSC-Regular", 12)).foregroundStyle(QlutchDarkTheme.muted(Color(red: 90/255, green: 96/255, blue: 130/255)))
                Button(PracticeRules.skipCoins) {
                    Task {
                        _ = await PracticeRemote.focusSkip(accessToken: accessToken, sessionId: session?.session_id ?? "", method: "coins")
                        TopToastCenter.shared.showCapsule("支付未接通，未扣款")
                    }
                }
                .font(qlutchFont("NotoSansSC-SemiBold", 14))
                .frame(maxWidth: .infinity).frame(height: 52)
                .background(QlutchDarkTheme.surface(Color.white), in: Capsule())
                .overlay(Capsule().stroke(QlutchDarkTheme.border(Color(red: 224/255, green: 229/255, blue: 242/255)), lineWidth: 1.5))
                Button(PracticeRules.openVip) {
                    TopToastCenter.shared.showCapsule("Unlimited 未接通，未开通")
                }
                .font(qlutchFont("NotoSansSC-SemiBold", 14)).foregroundStyle(.white)
                .frame(maxWidth: .infinity).frame(height: 52)
                .background(Color(red: 108/255, green: 92/255, blue: 231/255), in: Capsule())
            }
        }
    }

    private var hintShopSheet: some View {
        PublicSheet(onDismiss: { hintShopOpen = false }, onClose: { hintShopOpen = false }, title: AnyView(Text("补充提示").font(qlutchFont("NotoSansSC-SemiBold", 18)).foregroundStyle(QlutchDarkTheme.ink(Color.primary)))) {
            VStack(alignment: .leading, spacing: 12) {
                Text("今日提示已用完或库存不足。可购买提示包，或开通 Unlimited。")
                    .font(qlutchFont("NotoSansSC-Regular", 13))
                    .foregroundStyle(QlutchDarkTheme.muted(Color(red: 90/255, green: 96/255, blue: 130/255)))
                Button("购买提示包") {
                    TopToastCenter.shared.showCapsule("支付未接通，未扣款")
                    hintShopOpen = false
                }
                .font(qlutchFont("NotoSansSC-SemiBold", 14))
                .frame(maxWidth: .infinity).frame(height: 52)
                .background(QlutchDarkTheme.surface(Color.white), in: Capsule())
                .overlay(Capsule().stroke(QlutchDarkTheme.border(Color(red: 224/255, green: 229/255, blue: 242/255)), lineWidth: 1.5))
                Button(PracticeRules.openVip) {
                    TopToastCenter.shared.showCapsule("Unlimited 未接通，未开通")
                    hintShopOpen = false
                }
                .font(qlutchFont("NotoSansSC-SemiBold", 14)).foregroundStyle(.white)
                .frame(maxWidth: .infinity).frame(height: 52)
                .background(Color(red: 108/255, green: 92/255, blue: 231/255), in: Capsule())
            }
        }
    }

        private var comboCard: some View {
        Group {
            if let spec = rewardSpec {
                PublicRewardCardOverlay(spec: spec, reduceMotion: reduceMotion) {
                    rewardOpen = false
                    rewardSpec = nil
                    lastStreakDayCount = nil
                    let pending = pendingAfterReward
                    pendingAfterReward = nil
                    pending?()
                }
            }
        }
    }


    private var back: some View {
        Button(action: onLeave) {
            Text("×").font(qlutchFont("NotoSansSC-SemiBold", 18)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                .frame(width: 40, height: 40).background(QlutchDarkTheme.surface(Color.white), in: Circle())
        }
    }

    private func topStat(_ image: UIImage?, _ value: String, _ scale: CGFloat) -> some View {
        HStack(spacing: 4) {
            if let image {
                Image(uiImage: image).resizable().scaledToFit().frame(width: 22 * scale, height: 22 * scale)
            }
            Text(value).font(qlutchFont("NotoSansSC-SemiBold", 16 * scale)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
        }
    }

    private func tool(_ title: String, icon: UIImage? = nil, scale: CGFloat = 1, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 6 * scale) {
                if let icon {
                    Image(uiImage: icon).resizable().scaledToFit().frame(width: 20 * scale, height: 20 * scale)
                }
                Text(title).font(qlutchFont("NotoSansSC-Medium", 13 * scale))
            }
            .foregroundStyle(QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)))
            .frame(maxWidth: .infinity)
            .frame(height: 44 * scale)
        }
        .background(QlutchDarkTheme.surface(Color.white), in: Capsule())
        .overlay(Capsule().stroke(QlutchDarkTheme.border(Color(red: 228/255, green: 232/255, blue: 245/255)), lineWidth: 1 * scale))
    }

    private func softNav(_ title: String, enabled: Bool, scale: CGFloat, leading: Bool = false, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Canvas { context, size in
                drawSkipMark(context, previous: leading, color: enabled ? QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)) : Color.secondary.opacity(0.45), size: size)
            }
            .frame(width: 20 * scale, height: 20 * scale)
            .frame(maxWidth: .infinity).frame(height: 44 * scale)
        }
        .disabled(!enabled)
        .background(QlutchDarkTheme.surface(Color.white), in: Capsule())
        .overlay(Capsule().stroke(QlutchDarkTheme.border(Color(red: 230/255, green: 232/255, blue: 240/255)), lineWidth: 1 * scale))
    }

    private func pendingRow(_ title: String, scale: CGFloat) -> some View {
        Button(title) { TopToastCenter.shared.showCapsule(PracticeRules.comingSoon) }
            .font(qlutchFont("NotoSansSC-SemiBold", 15 * scale))
            .frame(maxWidth: .infinity).padding(14 * scale).background(QlutchDarkTheme.surface(Color.white), in: Capsule())
    }

    private func outlineNav(_ title: String, enabled: Bool, scale: CGFloat, trailing: Bool = false, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Canvas { context, size in
                drawSkipMark(context, previous: !trailing, color: enabled ? QlutchDarkTheme.ink(Color(red: 32/255, green: 36/255, blue: 74/255)) : Color.secondary.opacity(0.45), size: size)
            }
            .frame(width: 20 * scale, height: 20 * scale)
            .frame(maxWidth: .infinity).frame(height: 44 * scale)
        }
        .disabled(!enabled)
        .background(QlutchDarkTheme.surface(Color.white), in: Capsule())
        .overlay(Capsule().stroke(QlutchDarkTheme.border(Color(red: 230/255, green: 232/255, blue: 240/255)), lineWidth: 1 * scale))
    }

    private func filledNav(_ title: String, enabled: Bool, scale: CGFloat, action: @escaping () -> Void) -> some View {
        Button(title, action: action).disabled(!enabled)
            .font(qlutchFont("NotoSansSC-SemiBold", 16 * scale)).foregroundStyle(.white)
            .frame(maxWidth: .infinity).frame(height: 52 * scale)
            .background(Color(red: 108/255, green: 92/255, blue: 231/255), in: Capsule())
    }

    private func optionColor(_ id: String, _ verdict: PracticeOptionVerdict?, _ elim: Bool, isTrueFalse: Bool = false, revealMode: Bool = false) -> Color {
        if elim { return Color(red: 232/255, green: 234/255, blue: 242/255) }
        // 判断题：未被选中的正确项只在展示答案时变绿（与 Android 一致）。
        if verdict?.is_correct == true && (!isTrueFalse || verdict?.selected == true || revealMode) { return Color(red: 217/255, green: 247/255, blue: 239/255) }
        if verdict?.selected == true && verdict?.is_correct == false { return Color(red: 255/255, green: 232/255, blue: 232/255) }
        if selected.contains(id) { return Color(red: 228/255, green: 222/255, blue: 1) }
        return Color(red: 243/255, green: 241/255, blue: 250/255)
    }

    private func closeFocus() { focusOpen = false }

    private func toggle(_ optionId: String, _ card: PracticeSessionCard) async {
        guard let session, !busy, !browsing, showOptions else { return }
        if eliminated[card.card_id]?.contains(optionId) == true { return }
        let verdictsNow = judged?.card_id == card.card_id ? (judged?.option_verdicts ?? []) : (card.option_verdicts ?? [])
        if verdictsNow.contains(where: { $0.option_id == optionId && $0.selected }) { return }
        let multi = card.type == PracticeCardTypeMultipleChoice
        if judged?.card_id == card.card_id && judged?.stay_on_card == true && !multi { return }
        if judged?.card_id == card.card_id && judged?.auto_advance == true { return }
        let prevYellow = yellowHearts
        let stayNow = judged?.card_id == card.card_id && judged?.stay_on_card == true
        let wrongSettledNow = (judged?.card_id == card.card_id && judged?.correct == false)
            || rememberedWrong.contains(card.card_id)
            || (judged?.card_id == card.card_id && (judged?.option_verdicts.contains(where: { $0.selected && $0.is_correct == false }) ?? false))
        let local = PracticeRules.evaluateOptionClick(
            cardType: card.type,
            correctIds: card.correct_option_ids,
            previouslySelected: Array(selected),
            previouslyWrongSettled: wrongSettledNow,
            clickedId: optionId
        )
        let queueJudge = multi && local != nil
        if queueJudge { judgePending += 1 } else { busy = true }
        if let local {
            selected = Set(local.selectedIds)
            judged = PracticeAnswerResponse(
                session_id: session.session_id,
                card_id: card.card_id,
                correct: local.optionCorrect,
                card_complete: local.cardComplete,
                stay_on_card: local.stayOnCard,
                auto_advance: local.autoAdvance,
                requeued: !local.optionCorrect,
                selected_option_ids: local.selectedIds,
                correct_option_ids: local.correctIds,
                option_verdicts: local.verdicts.map { PracticeOptionVerdict(option_id: $0.id, selected: true, is_correct: $0.ok) },
                is_last: card.is_last,
                action: PracticeAnswerActionJudge,
                focus_remaining: session.focus_remaining,
                focus_daily_cap: session.focus_daily_cap,
                focus_next_regen_at: nil,
                yellow_heart_count: session.yellow_heart_count,
                blue_heart_inventory: session.blue_heart_inventory,
                hint_inventory: session.hint_inventory,
                hint_remaining_today: session.hint_remaining_today,
                session_free_hints_remaining: session.session_free_hints_remaining,
                combo: session.combo,
                max_combo: session.max_combo,
                combo_hit_3: false,
                streak_day_count: nil,
                xp_total: nil,
                experience: session.experience,
                experience_delta: 0,
                coins_delta: 0,
                answered_count: progressAnswered,
                total_count: session.total_count,
                progress_numerator: nil,
                progress_denominator: nil,
                current_card_id: session.current_card_id,
                session_status: session.status,
                elapsed_ms: elapsed,
                wallet: nil,
                result: nil,
                account: session.account,
                next_step: session.next_step
            )
            if local.optionCorrect {
                let correctSet = Set(local.correctIds)
                let allCorrectPicked = local.selectedIds.filter { correctSet.contains($0) }.count >= local.correctIds.count
                if card.type == PracticeCardTypeMultipleChoice && !allCorrectPicked {
                    PracticeSound.play("multi_partial")
                } else {
                    PracticeSound.play("correct")
                }
            } else {
                PracticeSound.play("wrong")
                await PracticeSound.vibrateWrong()
                rememberedWrong.insert(card.card_id)
            }
            if local.progressAdvances {
                progressAnswered = min(progressAnswered + 1, session.total_count)
            }
        }
        if queueJudge { await judgeGate.acquire() }
        let judgedResult = await PracticeRemote.judgeBundle(accessToken: accessToken, sessionId: session.session_id, cardId: card.card_id, optionId: optionId)
        if queueJudge {
            judgePending -= 1
            await judgeGate.release()
            if judgePending > 0 {
                // 还有后续点击在排队：保留本地乐观选择，等最后一次回包统一落定。
                if case .failure(let failure) = judgedResult { noteAnswerFailure(failure) }
                return
            }
        } else {
            busy = false
        }
        switch judgedResult {
        case .failure(let failure):
            // 契约 §7.2：蓝心用尽后的答错、或会话已 focus_exhausted 后再作答，返回 403 PRACTICE_FOCUS_COOLDOWN → 打开专注耗尽半屏
            // judge / reveal / advance 在离开答题页之后返回的「这一题不能用这个按钮」不再留在完成页和解答页。
            noteAnswerFailure(failure)
        case .success(let bundle):
            let answer = bundle.answer
            let rewards = bundle.rewards
            judged = answer
            syncTop(session, answer: answer)
            progressAnswered = answer.answered_count
            if answer.requeued == true || !answer.correct { rememberedWrong.insert(card.card_id) }
            selected = Set(answer.selected_option_ids ?? [])
            upsertAnswered(card, selectedIds: answer.selected_option_ids ?? [], correctIds: answer.correct_option_ids)
            elapsed = PracticeRules.mergeActiveElapsed(localMs: elapsed, serverMs: answer.elapsed_ms)
            lastXpDelta = answer.experience_delta
            if answer.experience_delta > 0 { sessionXpEarned += answer.experience_delta }
            lastCoinsDelta = answer.coins_delta
            if let incomingStreak = rewards.streakDayCount ?? answer.streak_day_count.map({ Int($0) }) {
                lastStreakDayCount = incomingStreak
            }
            if !rewards.practiceDay.isEmpty {
                lastPracticeDay = rewards.practiceDay
            }
            lastStreakDayTextShown = rewards.streakDayTextShown
            if local == nil {
                let optionOk = answer.option_verdicts.first(where: { $0.option_id == optionId })?.is_correct == true
                if optionOk || answer.correct {
                    let correctSet = Set(answer.correct_option_ids ?? [])
                    let selectedCorrectCount = (answer.selected_option_ids ?? []).filter { correctSet.contains($0) }.count
                    let allCorrectPicked = !correctSet.isEmpty && selectedCorrectCount >= correctSet.count
                    if card.type == PracticeCardTypeMultipleChoice && optionOk && !allCorrectPicked {
                        PracticeSound.play("multi_partial")
                    } else {
                        PracticeSound.play("correct")
                    }
                } else {
                    PracticeSound.play("wrong")
                    await PracticeSound.vibrateWrong()
                }
            }
            if rewards.eggDropped {
                sessionEggDropped = true
                eggRemaining = 10
            }
            if answer.correct {
                let combo = Int(answer.combo)
                if PublicRewardCardFactory.comboBreakpoint(combo) { PracticeSound.play("combo") }
                if (answer.yellow_heart_count ?? 0) > prevYellow || rewards.yellowDropped { motion = .yellowHeart }
                let yellowDropped = rewards.yellowDropped || (answer.yellow_heart_count ?? 0) > prevYellow
                let eggDropped = rewards.eggDropped
                let practiceDay = rewards.practiceDay.isEmpty ? lastPracticeDay : rewards.practiceDay
                let dayTextAlreadyShown = rewards.streakDayTextShown ||
                    RewardDayTextPending.has(accountKey: accessToken, practiceDay: practiceDay)
                if let spec = PublicRewardCardFactory.fromPracticeSignals(
                    combo: combo,
                    yellowDropped: yellowDropped,
                    checkIn: rewards.checkIn,
                    eggDropped: eggDropped,
                    xpDelta: lastXpDelta,
                    coinsDelta: lastCoinsDelta,
                    streakDayCount: lastStreakDayCount,
                    dayTextAlreadyShown: dayTextAlreadyShown
                ) {
                    rewardSpec = spec
                    rewardOpen = true
                    motion = nil
                    let isCheckInCard = !eggDropped && !PublicRewardCardFactory.comboBreakpoint(combo)
                    if isCheckInCard && !practiceDay.isEmpty {
                        if !dayTextAlreadyShown {
                            RewardDayTextPending.save(accountKey: accessToken, practiceDay: practiceDay)
                        }
                        Task {
                            let ok = await PracticeRemote.confirmRewardDayTextShown(accessToken: accessToken, practiceDay: practiceDay)
                            if ok { RewardDayTextPending.clear(accountKey: accessToken, practiceDay: practiceDay) }
                        }
                    }
                }
            }
            focusOpen = answer.session_status == PracticeSessionStatusFocusExhausted
            if answer.session_status == PracticeSessionStatusCompleted {
                result = answer.result
                if result == nil, case .success(let value) = await PracticeRemote.result(accessToken: accessToken, sessionId: session.session_id) {
                    result = value
                }
                if !PracticeRules.knowledgePointPassed(result?.crystal_state) {
                    if motion == .success { motion = nil }
                }
                if rewardOpen {
                    await withCheckedContinuation { (cont: CheckedContinuation<Void, Never>) in
                        pendingAfterReward = { cont.resume() }
                    }
                }
                if !focusOpen { phase = .result }
            } else if answer.auto_advance == true && answer.stay_on_card != true {
                if rewardOpen {
                    await withCheckedContinuation { (cont: CheckedContinuation<Void, Never>) in
                        pendingAfterReward = { cont.resume() }
                    }
                } else {
                    try? await Task.sleep(nanoseconds: UInt64((reduceMotion ? 0.16 : 0.48) * 1_000_000_000))
                }
                let nextId = answer.current_card_id
                let nextIndex = session.cards.firstIndex { $0.card_id == nextId } ?? min(cardIndex + 1, session.cards.count - 1)
                captureCoverUnder(from: card, browsingNow: false, showOptionsNow: showOptions)
                cardFlipDir = 1
                cardFlipTick += 1
                cardIndex = nextIndex
                answerCursor = nextIndex
                browseIndex = nil
                applyGate(session.cards[nextIndex])
            }
        }
    }

    private func advance(_ session: PracticeSession, _ card: PracticeSessionCard) async {
        guard !busy, judgePending == 0, phase == .question else { return }
        busy = true
        switch await PracticeRemote.advance(accessToken: accessToken, sessionId: session.session_id, cardId: card.card_id) {
        case .failure(let failure):
            noteAnswerFailure(failure)
        case .success(let answer):
            elapsed = PracticeRules.mergeActiveElapsed(localMs: elapsed, serverMs: answer.elapsed_ms)
            syncTop(session, answer: answer)
            if answer.session_status == PracticeSessionStatusCompleted {
                result = answer.result
                if result == nil, case .success(let value) = await PracticeRemote.result(accessToken: accessToken, sessionId: session.session_id) {
                    result = value
                }
                if !PracticeRules.knowledgePointPassed(result?.crystal_state) {
                    if motion == .success { motion = nil }
                }
                phase = .result
            } else {
                let nextId = answer.current_card_id
                let nextIndex = session.cards.firstIndex { $0.card_id == nextId } ?? min(cardIndex + 1, session.cards.count - 1)
                captureCoverUnder(from: card, browsingNow: false, showOptionsNow: showOptions)
                cardFlipDir = 1
                cardFlipTick += 1
                cardIndex = nextIndex
                answerCursor = nextIndex
                browseIndex = nil
                applyGate(session.cards[nextIndex])
            }
        }
        busy = false
    }

    private func askHint(_ session: PracticeSession, _ card: PracticeSessionCard) async {
        if browsing || cardSettled(card) { return }
        switch await PracticeRemote.hint(accessToken: accessToken, sessionId: session.session_id, cardId: card.card_id) {
        case .failure(let message):
            if message.contains("提示") || message.contains("HINT") || message.contains("用尽") || message.contains("不足") {
                hintShopOpen = true
            } else {
                TopToastCenter.shared.show(message: message, kind: .error)
            }
        case .success(let value):
            PracticeSound.play("hint_reveal")
            hints[card.card_id] = value.hint_text
            hintLeft = value.hint_remaining_today
            hintInventory = value.hint_inventory ?? 0
            // 服务端有排除结果就用服务端；旧后端（未部署）不返回时，客户端用题卡正确答案自行置灰一个错误选项。
            let serverElim = value.eliminated_option_ids ?? []
            if !serverElim.isEmpty {
                eliminated[card.card_id] = Set(serverElim)
            } else {
                let already = eliminated[card.card_id] ?? []
                let fallback = PracticeRules.hintFallbackElimination(
                    optionIds: card.options.map { $0.option_id },
                    correctIds: card.correct_option_ids ?? [],
                    already: already
                )
                if !fallback.isEmpty { eliminated[card.card_id] = already.union(fallback) }
            }
        }
    }

    private func reveal(_ session: PracticeSession, _ card: PracticeSessionCard) async {
        guard !busy, judgePending == 0, !browsing, !cardSettled(card), phase == .question else { return }
        busy = true
        switch await PracticeRemote.revealBundle(accessToken: accessToken, sessionId: session.session_id, cardId: card.card_id) {
        case .failure(let failure):
            noteAnswerFailure(failure)
        case .success(let bundle):
            let answer = bundle.answer
            // 点「答案」也可能让今日蛋出现；记下本轮获蛋，完成后进入今日蛋页。不出奖励卡。
            if bundle.rewards.eggDropped {
                sessionEggDropped = true
                eggRemaining = 10
            }
            judged = answer
            rememberedWrong.insert(card.card_id)
            selected = Set(answer.selected_option_ids ?? [])
            upsertAnswered(card, selectedIds: answer.selected_option_ids ?? [], correctIds: answer.correct_option_ids)
            syncTop(session, answer: answer)
                    }
        busy = false
    }

    private func openSolution(_ session: PracticeSession, _ card: PracticeSessionCard) async {
        if browsing || cardSettled(card) { return }
        switch await PracticeRemote.solution(accessToken: accessToken, sessionId: session.session_id, cardId: card.card_id) {
        case .failure(let message): TopToastCenter.shared.show(message: message, kind: .error)
        case .success(let value):
            solutionCard = card.card_id
            solutionText = value.body
            solutionLeft = value.solution_remaining_today
            solutionFromResult = false
            hiddenTurns = PracticeRules.layoutSolution(value.body).turns.count
            phase = .solution
        }
    }

    private func openSolutionFromResult(_ row: AnsweredPracticeRow) async {
        guard let session else { return }
        switch await PracticeRemote.solution(accessToken: accessToken, sessionId: session.session_id, cardId: row.id) {
        case .failure(let message):
            let card = session.cards.first(where: { $0.card_id == row.id })
            let correctIds = Set(card?.correct_option_ids ?? [])
            let fromCard = card?.options.filter { correctIds.contains($0.option_id) }.map(\.text) ?? []
            let texts: [String]
            if fromCard.isEmpty {
                texts = row.answerText.split(separator: "·").map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }.filter { !$0.isEmpty }
            } else {
                texts = fromCard
            }
            if !texts.isEmpty {
                solutionCard = row.id
                solutionText = PracticeRules.solutionBody(correctOptionTexts: texts)
                solutionFromResult = true
                hiddenTurns = PracticeRules.layoutSolution(solutionText).turns.count
                phase = .solution
                return
            }
            TopToastCenter.shared.show(message: message, kind: .error)
        case .success(let value):
            solutionCard = row.id
            solutionText = value.body
            solutionLeft = value.solution_remaining_today
            solutionFromResult = true
            hiddenTurns = PracticeRules.layoutSolution(value.body).turns.count
            phase = .solution
        }
    }

    private func noteAnswerFailure(_ failure: PracticeRemoteFailure) {
        guard phase == .question else { return }
        if failure.code == practiceFocusCooldownCode {
            focusOpen = true
            return
        }
        if failure.code == practiceActionMismatchCode {
            // 状态错配（判对后残留的停留态/按钮、重进会话后的漂移）：不弹提示，
            // 按服务端真值重定位当前卡，解除「这一题不能用这个按钮」的流程阻塞。
            resyncAfterMismatch()
            return
        }
        TopToastCenter.shared.show(message: failure.message, kind: .error)
    }

    /// 幂等开局（同知识点 200 返回原会话）拉回服务端真值，把卡片定位到 current_card_id。
    private func resyncAfterMismatch() {
        guard let live = session, let pointId = nodeId else { return }
        Task {
            let result = await PracticeRemote.start(accessToken: accessToken, packId: packId, nodeId: pointId)
            guard case .success(let fresh) = result else { return }
            guard fresh.session_id == live.session_id, fresh.status != PracticeSessionStatusCompleted else { return }
            session = fresh
            progressAnswered = fresh.answered_count
            syncTop(fresh)
            let idx = fresh.cards.firstIndex { $0.card_id == fresh.current_card_id } ?? 0
            cardIndex = idx
            answerCursor = idx
            browseIndex = nil
            applyGate(fresh.cards[idx])
        }
    }

    private struct ResultAccuracyRingView: View {
        let size: CGFloat
        let coinsEarned: Int
        let totalCount: Int
        let passed: Bool
        let reduceMotion: Bool
        let onStartSuccessCelebration: () -> Void
        @State private var shownProgress = 0
        @State private var rotationDegrees: Double = 0
        @State private var ringOpacity: Double = 1
        @State private var celebrationStarted = false
        // 全对时旋转到 180° 后，用紫底打勾图标接替立体进度环继续转完后半圈（同一角度、同一透明度）。
        @State private var showCheck = false
        private static let checkIcon: UIImage? = {
            guard let url = Bundle.main.url(forResource: "purple-check", withExtension: "png", subdirectory: "PracticeRun/icons") else { return nil }
            return UIImage(contentsOfFile: url.path)
        }()

        var body: some View {
            Group {
                if showCheck, let checkIcon = Self.checkIcon {
                    Image(uiImage: checkIcon)
                        .resizable()
                        .scaledToFit()
                        .frame(width: size, height: size)
                } else {
                    FacetedProgressRing(size: size, progress: shownProgress)
                }
            }
                .rotation3DEffect(.degrees(rotationDegrees), axis: (x: 0, y: 1, z: 0), perspective: 0.45)
                .opacity(ringOpacity)
                .task(id: "\(coinsEarned)-\(totalCount)-\(passed)-\(reduceMotion)") {
                    await runAnimation()
                }
        }


        private func animateByClock(duration: Double, update: (Double) -> Void) async {
            let start = Date()
            while true {
                if Task.isCancelled { return }
                let t = Date().timeIntervalSince(start) / duration
                if t >= 1 {
                    update(1)
                    return
                }
                update(max(0, t))
                try? await Task.sleep(nanoseconds: 16_000_000)
            }
        }

        private func runAnimation() async {
            celebrationStarted = false
            showCheck = false
            rotationDegrees = 0
            ringOpacity = 1
            let target = PracticeRules.firstTryRatePercent(coinsEarned: coinsEarned, totalCount: totalCount)
            if reduceMotion {
                shownProgress = target
            } else {
                shownProgress = 0
                await animateByClock(duration: 1.0) { t in
                    shownProgress = Int(Double(target) * t)
                }
                shownProgress = target
            }
            guard passed else { return }
            // 辉 2026-12-18：旋转速度加快一倍（每段 500ms → 250ms）；彩纸在环透明度到 0 时开播。
            await animateByClock(duration: 0.25) { t in
                rotationDegrees = 90 * t
                ringOpacity = max(0, 1 - t)
            }
            rotationDegrees = 90
            ringOpacity = 0
            if !celebrationStarted {
                celebrationStarted = true
                onStartSuccessCelebration()
            }
            showCheck = Self.checkIcon != nil
            if showCheck {
                rotationDegrees = -90
                ringOpacity = 0
                await animateByClock(duration: 0.25) { t in
                    rotationDegrees = -90 + 90 * t
                    ringOpacity = min(1, t)
                }
                rotationDegrees = 0
                ringOpacity = 1
            }
        }
    }

    private func celebrateIfPassed(_ done: PracticeSessionResult?) {
        guard PracticeRules.knowledgePointPassed(done?.crystal_state) else {
            if motion == .success { motion = nil }
            return
        }
        PracticeSound.play("success")
        successHeld = false
        motion = .success
    }

    private func ask(_ question: String) async {
        guard !question.isEmpty, let session else { return }
        switch await PracticeRemote.followup(accessToken: accessToken, sessionId: session.session_id, cardId: solutionCard, question: question) {
        case .failure(let message): TopToastCenter.shared.show(message: message, kind: .error)
        case .success(let value): solutionText = value.body
        }
    }
}

private struct PracticeIconBag {
    var key: UIImage?
    var redHeart: UIImage?
    var blueHeart: UIImage?
    var yellowHeart: UIImage?
    var answer: UIImage?
    var explain: UIImage?
    var askFriend: UIImage?
    var fox: UIImage?
    var coin: UIImage?
    var xp: UIImage?
    var modeHard: UIImage?
    var modeSpeed: UIImage?
    var modeChallenge: UIImage?

    static func load() -> PracticeIconBag {
        func one(_ name: String) -> UIImage? {
            guard let url = Bundle.main.url(forResource: name, withExtension: "png", subdirectory: "PracticeRun/icons") else { return nil }
            guard let image = UIImage(contentsOfFile: url.path) else { return nil }
            return image.preparingThumbnail(of: CGSize(width: 160, height: 160)) ?? image
        }
        return PracticeIconBag(
            key: one("key"), redHeart: one("red-heart"), blueHeart: one("blue-heart"), yellowHeart: one("yellow-heart"),
            answer: one("answer"), explain: one("explain"), askFriend: one("ask-friend"), fox: one("fox"),
            coin: one("coin-clean"), xp: one("xp-badge"),
            modeHard: one("mode-hard"), modeSpeed: one("mode-speed"), modeChallenge: one("mode-challenge")
        )
    }
}


/// 进入答题加载用的看书 GIF（与 P04 ReadingStage 同源 reading_2s.gif）。
private struct ReadingLoadingGifView: View {
    @State private var image = UIImage()
    @State private var source: CGImageSource?
    @State private var count = 1
    @State private var started = Date()
    @State private var running = false

    var body: some View {
        Image(uiImage: image)
            .resizable()
            .scaledToFit()
            .onAppear {
                guard let url = Bundle.main.url(forResource: "reading_2s", withExtension: "webp"),
                      let src = CGImageSourceCreateWithURL(url as CFURL, nil) else { return }
                source = src
                count = max(1, CGImageSourceGetCount(src))
                started = Date()
                running = true
                tick()
            }
            .onDisappear { running = false }
    }

    private func tick() {
        guard running, let source else { return }
        let elapsed = Date().timeIntervalSince(started)
        let index = Int(elapsed / 0.04) % count
        if let cg = CGImageSourceCreateImageAtIndex(source, index, nil) {
            image = UIImage(cgImage: cg)
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.04) { tick() }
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
            return cropRunToOpaque(images)
        }
    }

    /// 奔跑帧画布是 540×960，50 帧里松鼠不透明区域大约落在 x 40…440、y 240…750。整帧塞进 205pt 时可见高度只有屏高一成。
    private static func cropRunToOpaque(_ images: [UIImage]) -> [UIImage] {
        let rect = CGRect(x: 40, y: 240, width: 400, height: 510)
        return images.map { image in
            guard let cg = image.cgImage, cg.width == 540, cg.height == 960, let cropped = cg.cropping(to: rect) else { return image }
            return UIImage(cgImage: cropped, scale: image.scale, orientation: image.imageOrientation)
        }
    }
}

extension String: Error {}


private struct RecallThinkMark: View {
    let scale: CGFloat
    var body: some View {
        ZStack {
            Circle().fill(Color(red: 239/255, green: 235/255, blue: 1))
            Canvas { context, size in
                let s = min(size.width, size.height) / 24
                let purple = Color(red: 108/255, green: 92/255, blue: 231/255)
                func map(_ x: CGFloat, _ y: CGFloat, _ left: CGFloat, _ top: CGFloat, _ w: CGFloat, _ h: CGFloat, _ vw: CGFloat, _ vh: CGFloat) -> CGPoint {
                    CGPoint(x: (left + x / vw * w) * s, y: (top + y / vh * h) * s)
                }
                var diamond = Path()
                let a = map(1, 5.2, 2, 5, 20, 10.4, 20, 11)
                let b = map(10, 1, 2, 5, 20, 10.4, 20, 11)
                let c = map(19, 5.2, 2, 5, 20, 10.4, 20, 11)
                let d = map(10, 9.4, 2, 5, 20, 10.4, 20, 11)
                diamond.move(to: a); diamond.addLine(to: b); diamond.addLine(to: c); diamond.addLine(to: d); diamond.closeSubpath()
                context.stroke(diamond, with: .color(purple), style: StrokeStyle(lineWidth: 2 * s, lineCap: .round, lineJoin: .round))

                func cap(_ x: CGFloat, _ y: CGFloat) -> CGPoint { map(x, y, 6.5, 12, 11, 7.3, 11, 8) }
                var capPath = Path()
                capPath.move(to: cap(1, 1))
                capPath.addLine(to: cap(1, 4.2))
                capPath.addCurve(to: cap(5.5, 6.3), control1: cap(1, 5.4), control2: cap(3, 6.3))
                capPath.addCurve(to: cap(10, 4.2), control1: cap(8, 6.3), control2: cap(10, 5.4))
                capPath.addLine(to: cap(10, 1))
                context.stroke(capPath, with: .color(purple), style: StrokeStyle(lineWidth: 2 * s, lineCap: .round, lineJoin: .round))

                func tas(_ x: CGFloat, _ y: CGFloat) -> CGPoint { map(x, y, 16.2, 10.6, 5.3, 5.2, 6, 6) }
                var tassel = Path()
                tassel.move(to: tas(1.00018, 1.00018))
                tassel.addCurve(to: tas(4.30018, 4.20018), control1: tas(1.40018, 3.00018), control2: tas(2.80018, 4.10018))
                context.stroke(tassel, with: .color(purple), style: StrokeStyle(lineWidth: 2 * s, lineCap: .round, lineJoin: .round))
            }
            .frame(width: 24 * scale, height: 24 * scale)
        }
        .frame(width: 48 * scale, height: 48 * scale)
    }
}

/// 附件1 底部左右切换：上一题为竖杠 + 向左三角，下一题为向右三角 + 竖杠。
private func drawSkipMark(_ context: GraphicsContext, previous: Bool, color: Color, size: CGSize) {
    let w = size.width
    let h = size.height
    func tri(_ pts: [(CGFloat, CGFloat)]) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: pts[0].0 * w, y: pts[0].1 * h))
        for pt in pts.dropFirst() { p.addLine(to: CGPoint(x: pt.0 * w, y: pt.1 * h)) }
        p.closeSubpath()
        return p
    }
    func bar(_ x: CGFloat) -> Path {
        Path(roundedRect: CGRect(x: x * w, y: 0.18 * h, width: 0.12 * w, height: 0.64 * h), cornerRadius: 0.04 * w)
    }
    if previous {
        context.fill(bar(0.08), with: .color(color))
        context.fill(tri([(0.28, 0.5), (0.90, 0.16), (0.90, 0.84)]), with: .color(color))
    } else {
        context.fill(tri([(0.10, 0.16), (0.10, 0.84), (0.72, 0.5)]), with: .color(color))
        context.fill(bar(0.80), with: .color(color))
    }
}

/// 选项卡（验收第 7 条，附件 5/6/7）：
/// 单选/多选：字母 + 文案一直左对齐，右侧结果标。
/// 判断题：左侧语义勾/叉 + 「正确/错误」，未作答或展示答案时整体居中；用户选择后左对齐，右侧结果标右对齐。
/// 判断题的语义图标与文案按附件 6/7 保持灰紫色，不随对错变色。
/// 共用最小高 64、左右 16、上下 14、圆角 16。
private struct PracticeOptionRow: View {
    let index: Int
    let label: String
    let rawText: String
    let isTrueFalse: Bool
    let trueFalseCenter: Bool
    let verdict: PracticeOptionVerdict?
    let revealMode: Bool
    let eliminated: Bool
    let background: Color
    let scale: CGFloat

    private var letterCorrect: Bool {
        verdict?.is_correct == true && (verdict?.selected == true || revealMode)
    }
    private var letterWrong: Bool {
        verdict?.selected == true && verdict?.is_correct == false
    }
    private var labelColor: Color {
        if letterCorrect { return Color(red: 16/255, green: 185/255, blue: 129/255) }
        if letterWrong { return Color(red: 239/255, green: 68/255, blue: 68/255) }
        return Color(red: 32/255, green: 36/255, blue: 74/255)
    }
    private var leadingIsTrue: Bool {
        label == "正确" || rawText.contains("正确")
    }

    var body: some View {
        HStack(alignment: .center, spacing: 12 * scale) {
            if isTrueFalse {
                if trueFalseCenter { Spacer(minLength: 0) }
                TrueFalseLeadingGlyph(isTrue: leadingIsTrue, scale: scale)
                Text(label)
                    .font(qlutchFont("NotoSansSC-SemiBold", 16 * scale))
                    .foregroundStyle(QlutchDarkTheme.muted(Color(red: 91/255, green: 95/255, blue: 122/255)))
                    .fixedSize(horizontal: false, vertical: true)
                if trueFalseCenter {
                    Spacer(minLength: 0)
                } else {
                    Spacer(minLength: 0)
                    if !eliminated {
                        if letterCorrect { OptionVerdictMark(correct: true, scale: scale) }
                        else if letterWrong { OptionVerdictMark(correct: false, scale: scale) }
                    }
                }
            } else {
                Text(String(UnicodeScalar(65 + index)!))
                    .font(qlutchFont("NotoSansSC-SemiBold", 15 * scale))
                    .foregroundStyle(labelColor)
                Text(label)
                    .font(qlutchFont("NotoSansSC-Regular", 14 * scale))
                    .foregroundStyle(labelColor)
                    .fixedSize(horizontal: false, vertical: true)
                    .frame(maxWidth: .infinity, alignment: .leading)
                if !eliminated {
                    if letterCorrect { OptionVerdictMark(correct: true, scale: scale) }
                    else if letterWrong { OptionVerdictMark(correct: false, scale: scale) }
                }
            }
        }
        .padding(.horizontal, 16 * scale)
        .padding(.vertical, 14 * scale)
        .frame(maxWidth: .infinity, minHeight: 64 * scale, alignment: .leading)
        .background(background, in: RoundedRectangle(cornerRadius: 16 * scale))
        .opacity(eliminated ? 0.45 : 1)
    }
}

/// 判断题选项左侧语义图标：正确 = 勾，错误 = 叉；灰紫 #6D72A0（附件 6/7）。
private struct TrueFalseLeadingGlyph: View {
    let isTrue: Bool
    let scale: CGFloat
    var body: some View {
        let color = Color(red: 109/255, green: 114/255, blue: 160/255)
        Canvas { context, size in
            let w = size.width
            let h = size.height
            let style = StrokeStyle(lineWidth: w * 0.12, lineCap: .round, lineJoin: .round)
            if isTrue {
                var p = Path()
                p.move(to: CGPoint(x: w * 0.12, y: h * 0.52))
                p.addLine(to: CGPoint(x: w * 0.40, y: h * 0.78))
                p.addLine(to: CGPoint(x: w * 0.88, y: h * 0.22))
                context.stroke(p, with: .color(color), style: style)
            } else {
                var a = Path()
                a.move(to: CGPoint(x: w * 0.18, y: h * 0.18))
                a.addLine(to: CGPoint(x: w * 0.82, y: h * 0.82))
                var b = Path()
                b.move(to: CGPoint(x: w * 0.82, y: h * 0.18))
                b.addLine(to: CGPoint(x: w * 0.18, y: h * 0.82))
                context.stroke(a, with: .color(color), style: style)
                context.stroke(b, with: .color(color), style: style)
            }
        }
        .frame(width: 18 * scale, height: 18 * scale)
    }
}

/// 题卡三点弹框（参考知识包卡片 ⋮ 弹框 PublicPackActionMenu 的样式，不改公共组件菜单项）：
/// 白卡 210 宽 r16 + 阴影，行高 44，行间 1pt 分隔线（#EDEEF2）；左侧 16 regular 英文原文，右侧 24 盒 Phosphor regular 线性图标。
private struct QuizCardActionMenu: View {
    var scale: CGFloat = 1
    let onPick: () -> Void

    private let rows: [(String, PhosphorIcon)] = [
        ("Star card", .star),
        ("Edit card", .pencilSimple),
        ("Delete card", .trash),
    ]

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 16 * scale)
        VStack(spacing: 0) {
            ForEach(Array(rows.enumerated()), id: \.offset) { index, row in
                if index > 0 {
                    QlutchDarkTheme.border(Color(red: 237 / 255, green: 238 / 255, blue: 242 / 255))
                        .frame(height: 1 * scale)
                }
                Button { onPick() } label: {
                    HStack(spacing: 0) {
                        Text(row.0)
                            .font(qlutchFont("NotoSansSC-Regular", 16 * scale))
                            .foregroundStyle(QlutchDarkTheme.ink(PublicTone.ink))
                            .lineLimit(1)
                            .frame(maxWidth: .infinity, alignment: .leading)
                        Canvas { context, size in
                            phosphorFill(context, row.1, QlutchDarkTheme.ink(PublicTone.ink), size)
                        }
                        .frame(width: 24 * scale, height: 24 * scale)
                    }
                    .padding(.horizontal, 16 * scale)
                    .frame(height: 44 * scale)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }
        }
        .frame(width: 210 * scale)
        .background(QlutchDarkTheme.surface(Color.white))
        .clipShape(shape)
        .shadow(color: Color(red: 15 / 255, green: 23 / 255, blue: 42 / 255).opacity(0.16), radius: 18 * scale, x: 0, y: 6 * scale)
    }
}

/// 结果标（附件 6/7）：白色圆底 Ø24，内勾/叉约为圆径的 0.36，笔画细。
private struct OptionVerdictMark: View {
    let correct: Bool
    let scale: CGFloat
    var body: some View {
        ZStack {
            Circle().fill(.white)
            Canvas { context, size in
                let w = size.width
                let h = size.height
                if correct {
                    var path = Path()
                    path.move(to: CGPoint(x: 0.06 * w, y: 0.55 * h))
                    path.addLine(to: CGPoint(x: 0.36 * w, y: 0.86 * h))
                    path.addLine(to: CGPoint(x: 0.94 * w, y: 0.14 * h))
                    context.stroke(path, with: .color(Color(red: 16/255, green: 185/255, blue: 129/255)), style: StrokeStyle(lineWidth: 0.16 * w, lineCap: .round, lineJoin: .round))
                } else {
                    var a = Path()
                    a.move(to: CGPoint(x: 0.1 * w, y: 0.1 * h))
                    a.addLine(to: CGPoint(x: 0.9 * w, y: 0.9 * h))
                    var b = Path()
                    b.move(to: CGPoint(x: 0.9 * w, y: 0.1 * h))
                    b.addLine(to: CGPoint(x: 0.1 * w, y: 0.9 * h))
                    let style = StrokeStyle(lineWidth: 0.16 * w, lineCap: .round, lineJoin: .round)
                    context.stroke(a, with: .color(Color(red: 239/255, green: 68/255, blue: 68/255)), style: style)
                    context.stroke(b, with: .color(Color(red: 239/255, green: 68/255, blue: 68/255)), style: style)
                }
            }
            .frame(width: 9 * scale, height: 9 * scale)
        }
        .frame(width: 24 * scale, height: 24 * scale)
    }
}


struct PracticeLoadingCover: View {
    let onLeave: () -> Void
    @State private var glyph = 0

    var body: some View {
        GeometryReader { geo in
            let scale = min(geo.size.width, 430) / 390
            ZStack {
                QlutchDarkTheme.page(Color(red: 242 / 255, green: 245 / 255, blue: 247 / 255)).ignoresSafeArea()
                VStack {
                    HStack {
                        Button(action: onLeave) {
                            Text("×").font(qlutchFont("NotoSansSC-SemiBold", 18)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                                .frame(width: 40, height: 40).background(QlutchDarkTheme.surface(Color.white), in: Circle())
                        }
                        Spacer()
                    }
                    Spacer()
                    // 看书 GIF 宽占屏宽 1/2，高按 540:960 自适应；动画与下方「加载中」作为一组居中。
                    ReadingLoadingGifView()
                        .frame(width: geo.size.width * 0.5, height: geo.size.width * 0.5 * (960.0 / 540.0))
                    HStack(spacing: 4) {
                        ForEach(Array(PracticeRules.loading.enumerated()), id: \.offset) { index, char in
                            Text(String(char)).font(qlutchFont("NotoSansSC-SemiBold", index == glyph ? 28 * scale * 1.28 : 28 * scale)).foregroundStyle(QlutchDarkTheme.ink(Color.primary))
                        }
                    }
                    .padding(.top, 28 * scale)
                    Spacer()
                }
                .padding(16)
            }
        }
        .task {
            while !Task.isCancelled {
                try? await Task.sleep(nanoseconds: 420_000_000)
                glyph = (glyph + 1) % 3
            }
        }
    }
}

/// Serializes multi-choice judge requests so rapid taps keep click order without
/// blocking the next tap on the previous network round-trip.
private actor AsyncGate {
    private var held = false
    private var waiters: [CheckedContinuation<Void, Never>] = []

    func acquire() async {
        if !held {
            held = true
            return
        }
        await withCheckedContinuation { (continuation: CheckedContinuation<Void, Never>) in
            waiters.append(continuation)
        }
    }

    func release() {
        if waiters.isEmpty {
            held = false
        } else {
            let next = waiters.removeFirst()
            next.resume()
        }
    }
}
