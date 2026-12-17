import Foundation

enum AiChatLearningMode: String { case memory, notes, stepByStep = "step_by_step" }
enum AiChatPhase { case thinkingFirst, landing, saveSheet, generatingCards, mapReady, failed }
struct AiChatState {
    var title = "Qlutch AI"
    var phase: AiChatPhase = .thinkingFirst
    var mode: AiChatLearningMode = .memory
    var packName = ""
    var generatedCount = 0
    var latestCardTitle = ""
    var jobId = ""
    var packId = ""
}
enum AiChatLogic {
    static let toastClosed = "暂未开放"
    static let blurToast = "照片模糊，请重新拍照或重新选择"
    static let failGenerate = "生成失败，请重试"
    static let deleteConfirm = "删除这段聊天？删除后无法恢复。"
    static func primaryLabel(_ mode: AiChatLearningMode) -> String? {
        switch mode { case .memory: return "开始记忆"; case .notes: return "生成笔记"; case .stepByStep: return nil }
    }
    static func parseProgress(_ message: String?) -> (Int, String) {
        guard let message, !message.isEmpty else { return (0, "") }
        var count = 0; var latest = ""
        for part in message.split(separator: "|") {
            let p = String(part)
            if p.hasPrefix("cards=") { count = Int(p.dropFirst(6)) ?? 0 }
            else if p.hasPrefix("latest=") { latest = String(p.dropFirst(7)) }
        }
        return (count, latest)
    }
    static func afterFirstThought(_ state: AiChatState, packName: String) -> AiChatState {
        var next = state; next.phase = .landing; if !packName.isEmpty { next.packName = packName }; return next
    }
    static func onStartMemory(_ state: AiChatState) -> AiChatState {
        guard state.mode == .memory else { return state }; var next = state; next.phase = .saveSheet; return next
    }
    static func onCancelSave(_ state: AiChatState) -> AiChatState { var next = state; next.phase = .landing; return next }
    static func onSaved(_ state: AiChatState, jobId: String, packId: String) -> AiChatState {
        var next = state; next.phase = .generatingCards; next.jobId = jobId; next.packId = packId; next.generatedCount = 0; next.latestCardTitle = ""; return next
    }
    static func onProgress(_ state: AiChatState, message: String?) -> AiChatState {
        let p = parseProgress(message); var next = state; next.generatedCount = p.0; next.latestCardTitle = p.1; return next
    }
    static func onMapReady(_ state: AiChatState) -> AiChatState { var next = state; next.phase = .mapReady; return next }
    static func onFailed(_ state: AiChatState) -> AiChatState { var next = state; next.phase = .failed; return next }
    static func notesOrStepToast(_ mode: AiChatLearningMode) -> Bool { mode == .notes || mode == .stepByStep }
}
