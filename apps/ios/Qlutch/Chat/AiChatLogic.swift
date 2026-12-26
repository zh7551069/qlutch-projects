import Foundation

enum AiChatPhase { case thinkingFirst, landing, saveSheet, generatingCards, mapReady, failed }
enum AiChatMode { case memory, notes, stepByStep }

struct AiChatBubble: Identifiable {
    let id: String
    let fromUser: Bool
    let text: String
    var thinking: Bool = false
}

struct AiChatRetryCard: Identifiable, Equatable {
    let id: String
    var enabled: Bool
}

/// Message-list rows below the photo row and the avatar, in the order they first appeared.
enum AiChatTimelineKind: Equatable { case landing, generation, retry, bubble, courseCard }

struct AiChatTimelineEntry: Equatable {
    let kind: AiChatTimelineKind
    let id: String
}

struct AiChatNodeProgress: Equatable {
    let nodeId: String
    let cards: Int
}

struct AiChatThinkingStep: Equatable {
    let text: String
    let done: Bool
}

struct AiChatGearSettings {
    var targetCardsOn: Bool = false
    var targetCards: String = ""
    var aiNoteOn: Bool = false
    var aiNote: String = ""
    var keepOriginal: Bool = false
}

struct AiChatState {
    var title: String = "Qlutch AI"
    var phase: AiChatPhase = .thinkingFirst
    var mode: AiChatMode = .memory
    var packName: String = ""
    var packId: String = ""
    var jobId: String = ""
    var practiceJobId: String = ""
    var importMapReady: Bool = false
    var firstMaterialId: String = ""
    var generatedCount: Int = 0
    var failedCount: Int = 0
    var latestCardTitle: String = ""
    /// 这次导入的照片数，用于「通览 N 张照片」文案。
    var photoCount: Int = 0
    /// 地图里的章节标题（用于「已识别 N 个章节」思考清单）。
    var chapterTitles: [String] = []
    /// 知识点 node_id → 标题，顺序与知识地图一致。
    var pointTitles: [String: String] = [:]
    /// 已出完题卡的知识点，按完成顺序。
    var nodeCardCounts: [AiChatNodeProgress] = []
    /// 当前正在生成题卡的知识点标题（来自题卡生成作业）。
    var currentNodeTitle: String = ""
    var nodeIndex: Int = 0
    var nodeTotal: Int = 0
    var bubbles: [AiChatBubble] = []
    var composerThinking: Bool = false
    var gear: AiChatGearSettings = AiChatGearSettings()
    var landingPinned: Bool = false
    var retryCards: [AiChatRetryCard] = []
    /// Ordered rows: landing block, each generation attempt (progress, then its map),
    /// retry cards and text bubbles. Items already shown keep their position; new items
    /// are appended at the end, so content after a retry appears below the old retry card.
    var timeline: [AiChatTimelineEntry] = []
}

enum AiChatLogic {
    static let toastClosed = "暂未开放"
    static let blurToast = "照片模糊，请重新拍照或重新选择"
    static let failGenerate = "生成失败，请重试"
    static let deleteConfirm = "删除这段聊天？删除后无法恢复。"

    /// 聊天页入口「删除会话」成功后：清掉这段聊天记录，保留 packId 等以便再次开始课程。
    
    static func withCourseCard(_ state: AiChatState, courseId: String) -> AiChatState {
        if state.timeline.contains(where: { $0.kind == .courseCard && $0.id == courseId }) { return state }
        var next = state
        next.timeline.append(AiChatTimelineEntry(kind: .courseCard, id: courseId))
        return next
    }

    static func clearCourseSession(_ state: AiChatState) -> AiChatState {
        var next = state
        next.timeline = []
        next.bubbles = []
        next.retryCards = []
        next.landingPinned = false
        next.importMapReady = false
        next.jobId = ""
        next.practiceJobId = ""
        next.generatedCount = 0
        next.failedCount = 0
        next.latestCardTitle = ""
        next.chapterTitles = []
        next.pointTitles = [:]
        next.nodeCardCounts = []
        next.currentNodeTitle = ""
        next.nodeIndex = 0
        next.nodeTotal = 0
        next.firstMaterialId = ""
        return next
    }
    static let recognizeFail = "识别失败，请重试"

    private static func appendEntry(_ timeline: [AiChatTimelineEntry], _ kind: AiChatTimelineKind, _ id: String) -> [AiChatTimelineEntry] {
        if timeline.contains(where: { $0.kind == kind && $0.id == id }) { return timeline }
        return timeline + [AiChatTimelineEntry(kind: kind, id: id)]
    }

    private static func withLandingEntry(_ state: AiChatState) -> AiChatState {
        var next = state
        if showLandingBlock(next) {
            next.timeline = appendEntry(next.timeline, .landing, "landing")
        }
        return next
    }

    /// Start a new generation attempt row at the end of the list (after any old retry card).
    private static func withGenerationEntry(_ state: AiChatState) -> AiChatState {
        var next = state
        if next.timeline.contains(where: { $0.kind == .generation }) { return next }
        let n = next.timeline.filter { $0.kind == .retry }.count + 1
        next.timeline.append(AiChatTimelineEntry(kind: .generation, id: "gen_\(n)"))
        return next
    }

    /// Append text bubbles (user or AI) at the end of the list, where they were sent.
    static func appendBubbles(_ state: AiChatState, _ bubbles: [AiChatBubble]) -> AiChatState {
        var next = state
        for bubble in bubbles {
            next.timeline = appendEntry(next.timeline, .bubble, bubble.id)
            next.bubbles.append(bubble)
        }
        return next
    }

    /// Replace a bubble (e.g. the thinking placeholder) in place, keeping its position.
    static func replaceBubble(_ state: AiChatState, oldId: String, with replacement: AiChatBubble) -> AiChatState {
        var next = state
        next.bubbles.removeAll { $0.id == oldId }
        next.bubbles.append(replacement)
        if let idx = next.timeline.firstIndex(where: { $0.kind == .bubble && $0.id == oldId }) {
            next.timeline[idx] = AiChatTimelineEntry(kind: .bubble, id: replacement.id)
        } else {
            next.timeline = appendEntry(next.timeline, .bubble, replacement.id)
        }
        return next
    }

    static func primaryLabel(_ mode: AiChatMode) -> String? {
        primaryLabel(mode, memoryGenerated: false, courseGenerated: false)
    }

    static func primaryLabel(_ mode: AiChatMode, memoryGenerated: Bool, courseGenerated: Bool) -> String? {
        switch mode {
        case .memory: return memoryGenerated ? "重新生成" : "开始记忆"
        case .notes: return "生成笔记"
        case .stepByStep: return courseGenerated ? "重新生成" : "开始课程"
        }
    }

    static func memoryGenerated(_ state: AiChatState) -> Bool {
        if state.phase == .mapReady { return true }
        let hasGeneration = state.timeline.contains { $0.kind == .generation }
        return hasGeneration && state.phase != .generatingCards && state.phase != .failed
    }

    static func courseGenerated(_ state: AiChatState, storedCourse: Bool = false) -> Bool {
        storedCourse || state.timeline.contains { $0.kind == .courseCard }
    }

    static func showsAiMarker(fromUser: Bool) -> Bool { !fromUser }

    static func versionBaseName(_ name: String) -> String {
        let trimmed = name.trimmingCharacters(in: .whitespacesAndNewlines)
        let source = trimmed.isEmpty ? "未命名知识包" : trimmed
        guard let regex = try? NSRegularExpression(pattern: "_V\\d+$") else { return source }
        let range = NSRange(source.startIndex..<source.endIndex, in: source)
        let stripped = regex.stringByReplacingMatches(in: source, range: range, withTemplate: "")
        return stripped.isEmpty ? source : stripped
    }

    static func nextVersionName(currentName: String, existingNames: [String]) -> String {
        let base = versionBaseName(currentName)
        var maxN = 0
        let regex = try? NSRegularExpression(pattern: "_V(\\d+)$")
        for raw in existingNames {
            let name = raw.trimmingCharacters(in: .whitespacesAndNewlines)
            if versionBaseName(name) != base { continue }
            guard let regex else { continue }
            let range = NSRange(name.startIndex..<name.endIndex, in: name)
            if let match = regex.firstMatch(in: name, range: range), match.numberOfRanges > 1,
               let swiftRange = Range(match.range(at: 1), in: name),
               let n = Int(name[swiftRange]) {
                if n > maxN { maxN = n }
            }
        }
        return base + "_V" + String(maxN + 1)
    }

    struct Progress {
        let cards: Int
        let failed: Int
        let latest: String
        let complete: Bool
    }

    static func parseProgress(_ message: String?) -> Progress {
        guard let message, !message.isEmpty else { return Progress(cards: 0, failed: 0, latest: "", complete: false) }
        var count = 0
        var failed = 0
        var latest = ""
        var complete = false
        for part in message.split(separator: "|") {
            let p = String(part)
            if p.hasPrefix("cards=") {
                count = Int(p.replacingOccurrences(of: "cards=", with: "")) ?? 0
            } else if p.hasPrefix("failed=") {
                failed = Int(p.replacingOccurrences(of: "failed=", with: "")) ?? 0
            } else if p.hasPrefix("latest=") {
                latest = p.replacingOccurrences(of: "latest=", with: "")
            } else if p == "complete=1" {
                complete = true
            }
        }
        return Progress(cards: count, failed: failed, latest: latest, complete: complete)
    }

    static func progressLabel(cards: Int, failed: Int) -> String {
        if failed > 0 {
            return "已生成" + String(cards) + "张卡，失败" + String(failed) + "张"
        }
        return "已生成 " + String(cards) + " 张题卡"
    }

    /// Pin the learning-method block as soon as title recognition starts.
    static func beginTitleRecognition(_ state: AiChatState) -> AiChatState {
        var next = state
        next.landingPinned = true
        return withLandingEntry(next)
    }

    static func afterFirstThought(_ state: AiChatState, packName: String, packId: String = "", firstMaterialId: String = "") -> AiChatState {
        var next = state
        // Title return must not close an already-open save sheet or later phases.
        switch state.phase {
        case .thinkingFirst, .landing:
            next.phase = .landing
        default:
            break
        }
        next.landingPinned = true
        if !packName.isEmpty { next.packName = packName }
        if !packId.isEmpty { next.packId = packId }
        if !firstMaterialId.isEmpty { next.firstMaterialId = firstMaterialId }
        return withLandingEntry(next)
    }

    static func onStartMemory(_ state: AiChatState) -> AiChatState {
        guard state.mode == .memory else { return state }
        var next = state
        next.phase = .saveSheet
        return next
    }

    static func onCancelSave(_ state: AiChatState) -> AiChatState {
        var next = state
        next.phase = .landing
        return next
    }

    static func onSaved(
        _ state: AiChatState,
        jobId: String,
        packId: String,
        firstMaterialId: String = "",
        photoCount: Int = 0
    ) -> AiChatState {
        var next = state
        next.phase = .generatingCards
        next.landingPinned = true
        next.jobId = jobId
        next.practiceJobId = ""
        next.importMapReady = false
        next.packId = packId
        if !firstMaterialId.isEmpty { next.firstMaterialId = firstMaterialId }
        if photoCount > 0 { next.photoCount = photoCount }
        next.generatedCount = 0
        next.failedCount = 0
        next.latestCardTitle = ""
        next.chapterTitles = []
        next.pointTitles = [:]
        next.nodeCardCounts = []
        next.currentNodeTitle = ""
        next.nodeIndex = 0
        next.nodeTotal = 0
        return withGenerationEntry(withLandingEntry(next))
    }

    static func onProgress(_ state: AiChatState, message: String?) -> AiChatState {
        let progress = parseProgress(message)
        var next = state
        next.generatedCount = progress.cards
        next.failedCount = progress.failed
        next.latestCardTitle = progress.latest
        return next
    }

    /// 地图就绪后写入章节与知识点（用于思考清单里的「已识别 N 个章节、M 个知识点」）。
    static func onMapLoaded(_ state: AiChatState, chapters: [String], pointTitles: [String: String]) -> AiChatState {
        var next = state
        next.chapterTitles = chapters
        next.pointTitles = pointTitles
        if next.nodeTotal <= 0 { next.nodeTotal = pointTitles.count }
        return next
    }

    /// 题卡生成作业每次轮询回填：已完成知识点的张数、当前知识点与序号。
    static func onPracticeJob(
        _ state: AiChatState,
        message: String?,
        nodeCounts: [AiChatNodeProgress],
        currentNodeTitle: String,
        nodeIndex: Int,
        nodeTotal: Int
    ) -> AiChatState {
        var next = onProgress(state, message: message)
        next.nodeCardCounts = nodeCounts
        next.currentNodeTitle = currentNodeTitle
        next.nodeIndex = nodeIndex
        if nodeTotal > 0 { next.nodeTotal = nodeTotal }
        return next
    }

    private static func effectiveTotal(_ state: AiChatState) -> Int {
        state.nodeTotal > 0 ? state.nodeTotal : state.pointTitles.count
    }

    /// 内嵌灰色圆角框里的动态主标题（正在通览照片 / 正在为某知识点生成题卡 / 已生成 N 张题卡）。
    static func thinkingHeadline(_ state: AiChatState) -> String {
        if !state.importMapReady {
            return state.photoCount > 0
                ? "正在通览 \(state.photoCount) 张照片，识别大纲章节…"
                : "正在通览照片，识别大纲章节…"
        }
        if !state.currentNodeTitle.isEmpty {
            let total = effectiveTotal(state)
            if state.nodeIndex > 0 && total > 0 {
                return "正在为「\(state.currentNodeTitle)」生成题卡…（第 \(state.nodeIndex)/\(total) 个）"
            }
            return "正在为「\(state.currentNodeTitle)」生成题卡…"
        }
        if state.generatedCount > 0 { return "已生成 \(state.generatedCount) 张题卡" }
        return effectiveTotal(state) > 0 || !state.chapterTitles.isEmpty ? "正在准备生成题卡…" : "正在整理知识点…"
    }

    /// 灰色圆角框里的思考明细：已完成的步骤（主标题单独显示当前动作）。
    static func thinkingDetails(_ state: AiChatState) -> [AiChatThinkingStep] {
        thinkingSteps(state).filter { $0.done }
    }

    /// 用户可见的思考过程清单：通览照片 → 识别章节 → 整理知识点 → 逐个知识点出题。
    static func thinkingSteps(_ state: AiChatState) -> [AiChatThinkingStep] {
        var steps: [AiChatThinkingStep] = []
        if !state.importMapReady {
            steps.append(AiChatThinkingStep(
                text: state.photoCount > 0 ? "正在通览 \(state.photoCount) 张照片，识别大纲章节…" : "正在通览照片，识别大纲章节…",
                done: false
            ))
            return steps
        }
        steps.append(AiChatThinkingStep(text: state.photoCount > 0 ? "已通览 \(state.photoCount) 张照片" : "已通览照片", done: true))
        if !state.chapterTitles.isEmpty {
            steps.append(AiChatThinkingStep(
                text: "已识别 \(state.chapterTitles.count) 个章节：\(chapterSummary(state.chapterTitles))",
                done: true
            ))
        }
        let total = effectiveTotal(state)
        if total > 0 {
            steps.append(AiChatThinkingStep(text: "已整理 \(total) 个知识点", done: true))
        }
        for item in state.nodeCardCounts {
            let title = (state.pointTitles[item.nodeId] ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
            if item.cards > 0 {
                steps.append(AiChatThinkingStep(
                    text: !title.isEmpty ? "已为「\(title)」生成 \(item.cards) 张题卡" : "已生成 \(item.cards) 张题卡",
                    done: true
                ))
            } else {
                steps.append(AiChatThinkingStep(
                    text: !title.isEmpty ? "「\(title)」没有找到可出题的内容，已跳过" : "有知识点没有找到可出题的内容，已跳过",
                    done: true
                ))
            }
        }
        if !state.currentNodeTitle.isEmpty {
            steps.append(AiChatThinkingStep(text: "正在为「\(state.currentNodeTitle)」生成题卡…", done: false))
        } else if state.nodeCardCounts.count < total || (total == 0 && state.generatedCount == 0) {
            steps.append(AiChatThinkingStep(text: total > 0 ? "正在准备生成题卡…" : "正在整理知识点…", done: false))
        }
        return steps
    }

    static func chapterSummary(_ chapters: [String]) -> String {
        let names = chapters.map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }.filter { !$0.isEmpty }
        if names.isEmpty { return "" }
        let head = names.prefix(3).joined(separator: "、")
        return names.count > 3 ? head + " 等" : head
    }

    static func isCardsComplete(_ message: String?) -> Bool { parseProgress(message).complete }

    static func isImportMapReady(mapReady: Bool, status: String?) -> Bool {
        mapReady || status == "map_ready"
    }

    static func isPracticeSucceeded(_ status: String?) -> Bool { status == "succeeded" }

    static func isPracticeFailed(_ status: String?) -> Bool { status?.contains("failed") == true }

    /// 已运行时间：不满 60 秒“已运行xxx秒”，满 60 秒“已运行xx分xx秒”。
    static func elapsedLabel(_ elapsedSeconds: Int) -> String {
        let seconds = max(0, elapsedSeconds)
        if seconds < 60 { return "已运行\(seconds)秒" }
        return "已运行\(seconds / 60)分\(seconds % 60)秒"
    }

    /// 解析服务端 created_at（RFC3339，可带小数秒）。
    static func parseCreatedAt(_ createdAt: String?) -> Date? {
        guard let createdAt, !createdAt.isEmpty else { return nil }
        let fractional = ISO8601DateFormatter()
        fractional.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        if let date = fractional.date(from: createdAt) { return date }
        return ISO8601DateFormatter().date(from: createdAt)
    }

    /// Chat shows the map only after the practice-card job succeeds. Import complete=1 is not enough.
    static func shouldShowMap(_ practiceStatus: String?) -> Bool { isPracticeSucceeded(practiceStatus) }

    /// The map replaces this attempt's progress row in place.
    static func onMapReady(_ state: AiChatState) -> AiChatState {
        var next = state
        next.phase = .mapReady
        next.landingPinned = true
        return withGenerationEntry(withLandingEntry(next))
    }

    /// Failure: the failed attempt's progress row leaves the list (as before), and a new
    /// retry card is appended at the last row of whatever is currently shown.
    static func onFailed(_ state: AiChatState) -> AiChatState {
        var next = state
        next.phase = .failed
        next.landingPinned = true
        next.retryCards = next.retryCards.map { AiChatRetryCard(id: $0.id, enabled: false) }
        let nextId = "retry_\(next.retryCards.count + 1)"
        next.retryCards.append(AiChatRetryCard(id: nextId, enabled: true))
        next.timeline.removeAll { $0.kind == .generation }
        next = withLandingEntry(next)
        next.timeline.append(AiChatTimelineEntry(kind: .retry, id: nextId))
        return next
    }

    static func canRetryExistingJob(_ state: AiChatState) -> Bool {
        !state.packId.isEmpty && !state.firstMaterialId.isEmpty
    }

    static func onRetry(_ state: AiChatState) -> AiChatState {
        var next = state
        next.retryCards = next.retryCards.map { AiChatRetryCard(id: $0.id, enabled: false) }
        next.landingPinned = true
        if !next.importMapReady { next.jobId = "" }
        next.practiceJobId = ""
        next.generatedCount = 0
        next.failedCount = 0
        next.latestCardTitle = ""
        next.nodeCardCounts = []
        next.currentNodeTitle = ""
        next.nodeIndex = 0
        if canRetryExistingJob(next) {
            if !next.importMapReady {
                next.chapterTitles = []
                next.pointTitles = [:]
                next.nodeTotal = 0
            }
            next.phase = .generatingCards
            // New progress row goes to the end, below the greyed retry card.
            next = withGenerationEntry(next)
        } else {
            next.phase = .thinkingFirst
            next.jobId = ""
            next.importMapReady = false
            next.chapterTitles = []
            next.pointTitles = [:]
            next.nodeTotal = 0
        }
        return next
    }

    static func showLandingBlock(_ state: AiChatState) -> Bool {
        state.landingPinned || state.phase == .landing || state.phase == .saveSheet
    }

    static func landingInteractive(_ state: AiChatState) -> Bool {
        state.phase == .landing ||
            (state.landingPinned && state.phase == .thinkingFirst) ||
            (state.landingPinned && (state.phase == .mapReady || state.phase == .generatingCards || state.phase == .failed))
    }

    /// Title recognition still running and summary not yet written.
    static func titleSummaryPending(_ state: AiChatState, recognizing: Bool) -> Bool {
        recognizing && state.packName.isEmpty && state.phase != .failed
    }

    static func notesOrStepToast(_ mode: AiChatMode) -> Bool {
        mode == .notes
    }

    /// 变更条 v0.1.0（2026-12-18）：注册拍照进入的 AI 聊天页，保存成功即完成首包引导。
    /// 只在注册路径（fromFlow）且保存成功时标记；首页照片导入不改首包引导。
    static func shouldMarkFirstPackDone(fromFlow: Bool, savedSuccessfully: Bool) -> Bool {
        fromFlow && savedSuccessfully
    }

    /// 顶栏返回：注册路径且已保存成功 → 首页；否则回到上一处（注册拍照 / 首页）。
    static func backGoesHome(fromFlow: Bool, savedSuccessfully: Bool) -> Bool {
        fromFlow && savedSuccessfully
    }

    /// 删除聊天确认后返回首页（已确认口径）。注册路径由此进入首页；首页路径保持原行为。删除本身不标记首包引导完成。
    static func deleteGoesHome(fromFlow: Bool) -> Bool {
        fromFlow
    }
}
