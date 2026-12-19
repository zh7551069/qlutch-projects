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
    var firstMaterialId: String = ""
    var generatedCount: Int = 0
    var latestCardTitle: String = ""
    var bubbles: [AiChatBubble] = []
    var composerThinking: Bool = false
    var gear: AiChatGearSettings = AiChatGearSettings()
    var landingPinned: Bool = false
    var retryCards: [AiChatRetryCard] = []
}

enum AiChatLogic {
    static let toastClosed = "暂未开放"
    static let blurToast = "照片模糊，请重新拍照或重新选择"
    static let failGenerate = "生成失败，请重试"
    static let deleteConfirm = "删除这段聊天？删除后无法恢复。"
    static let recognizeFail = "识别失败，请重试"

    static func primaryLabel(_ mode: AiChatMode) -> String? {
        switch mode {
        case .memory: return "开始记忆"
        case .notes: return "生成笔记"
        case .stepByStep: return nil
        }
    }

    static func parseProgress(_ message: String?) -> (Int, String, Bool) {
        guard let message, !message.isEmpty else { return (0, "", false) }
        var count = 0
        var latest = ""
        var complete = false
        for part in message.split(separator: "|") {
            let p = String(part)
            if p.hasPrefix("cards=") {
                count = Int(p.replacingOccurrences(of: "cards=", with: "")) ?? 0
            } else if p.hasPrefix("latest=") {
                latest = p.replacingOccurrences(of: "latest=", with: "")
            } else if p == "complete=1" {
                complete = true
            }
        }
        return (count, latest, complete)
    }

    static func afterFirstThought(_ state: AiChatState, packName: String, packId: String = "", firstMaterialId: String = "") -> AiChatState {
        var next = state
        next.phase = .landing
        next.landingPinned = true
        if !packName.isEmpty { next.packName = packName }
        if !packId.isEmpty { next.packId = packId }
        if !firstMaterialId.isEmpty { next.firstMaterialId = firstMaterialId }
        return next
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
        next.packId = packId
        if !firstMaterialId.isEmpty { next.firstMaterialId = firstMaterialId }
        next.generatedCount = 0
        next.latestCardTitle = ""
        return next
    }

    static func onProgress(_ state: AiChatState, message: String?) -> AiChatState {
        let (count, latest, _) = parseProgress(message)
        var next = state
        next.generatedCount = count
        next.latestCardTitle = latest
        return next
    }

    static func isCardsComplete(_ message: String?) -> Bool { parseProgress(message).2 }

    static func onMapReady(_ state: AiChatState) -> AiChatState {
        var next = state
        next.phase = .mapReady
        next.landingPinned = true
        return next
    }

    static func onFailed(_ state: AiChatState) -> AiChatState {
        var next = state
        next.phase = .failed
        next.landingPinned = true
        next.retryCards = next.retryCards.map { AiChatRetryCard(id: $0.id, enabled: false) }
        let nextId = "retry_\(next.retryCards.count + 1)"
        next.retryCards.append(AiChatRetryCard(id: nextId, enabled: true))
        return next
    }

    static func canRetryExistingJob(_ state: AiChatState) -> Bool {
        !state.packId.isEmpty && !state.firstMaterialId.isEmpty
    }

    static func onRetry(_ state: AiChatState) -> AiChatState {
        var next = state
        next.retryCards = next.retryCards.map { AiChatRetryCard(id: $0.id, enabled: false) }
        next.landingPinned = true
        next.jobId = ""
        next.generatedCount = 0
        next.latestCardTitle = ""
        if canRetryExistingJob(next) {
            next.phase = .generatingCards
        } else {
            next.phase = .thinkingFirst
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
}
