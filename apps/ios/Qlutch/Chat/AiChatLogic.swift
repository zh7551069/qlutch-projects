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
enum AiChatTimelineKind: Equatable { case landing, generation, retry, bubble }

struct AiChatTimelineEntry: Equatable {
    let kind: AiChatTimelineKind
    let id: String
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
        switch mode {
        case .memory: return "开始记忆"
        case .notes: return "生成笔记"
        case .stepByStep: return nil
        }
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

    static func afterFirstThought(_ state: AiChatState, packName: String, packId: String = "", firstMaterialId: String = "") -> AiChatState {
        var next = state
        next.phase = .landing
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

    static func onSaved(_ state: AiChatState, jobId: String, packId: String, firstMaterialId: String = "") -> AiChatState {
        var next = state
        next.phase = .generatingCards
        next.landingPinned = true
        next.jobId = jobId
        next.practiceJobId = ""
        next.importMapReady = false
        next.packId = packId
        if !firstMaterialId.isEmpty { next.firstMaterialId = firstMaterialId }
        next.generatedCount = 0
        next.failedCount = 0
        next.latestCardTitle = ""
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
        if canRetryExistingJob(next) {
            next.phase = .generatingCards
            // New progress row goes to the end, below the greyed retry card.
            next = withGenerationEntry(next)
        } else {
            next.phase = .thinkingFirst
            next.jobId = ""
            next.importMapReady = false
        }
        return next
    }

    static func showLandingBlock(_ state: AiChatState) -> Bool {
        state.landingPinned || state.phase == .landing || state.phase == .saveSheet
    }

    static func landingInteractive(_ state: AiChatState) -> Bool {
        state.phase == .landing
    }

    static func notesOrStepToast(_ mode: AiChatMode) -> Bool {
        mode == .notes || mode == .stepByStep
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
