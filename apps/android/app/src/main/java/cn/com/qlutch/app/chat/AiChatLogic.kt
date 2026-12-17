package cn.com.qlutch.app.chat

internal object AiChatLogic {
    const val TOAST_CLOSED = "暂未开放"
    const val BLUR_TOAST = "照片模糊，请重新拍照或重新选择"
    const val FAIL_GENERATE = "生成失败，请重试"
    const val DELETE_CONFIRM = "删除这段聊天？删除后无法恢复。"

    enum class LearningMode { Memory, Notes, StepByStep }

    enum class Phase {
        ThinkingFirst,
        Landing,
        SaveSheet,
        GeneratingCards,
        MapReady,
        Failed,
    }

    data class State(
        val title: String = "",
        val phase: Phase = Phase.ThinkingFirst,
        val mode: LearningMode = LearningMode.Memory,
        val packName: String = "",
        val draft: String = "",
        val generatedCount: Int = 0,
        val latestCardTitle: String = "",
        val jobId: String = "",
        val packId: String = "",
        val conversationId: String = "",
    )

    fun primaryLabel(mode: LearningMode): String? = when (mode) {
        LearningMode.Memory -> "开始记忆"
        LearningMode.Notes -> "生成笔记"
        LearningMode.StepByStep -> null
    }

    fun parseProgress(message: String?): Pair<Int, String> {
        if (message.isNullOrBlank()) return 0 to ""
        var count = 0
        var latest = ""
        message.split("|").forEach { part ->
            when {
                part.startsWith("cards=") -> count = part.removePrefix("cards=").toIntOrNull() ?: 0
                part.startsWith("latest=") -> latest = part.removePrefix("latest=")
            }
        }
        return count to latest
    }

    fun afterFirstThought(state: State, packName: String): State =
        state.copy(phase = Phase.Landing, packName = packName.ifBlank { state.packName })

    fun onStartMemory(state: State): State {
        if (state.mode != LearningMode.Memory) return state
        return state.copy(phase = Phase.SaveSheet)
    }

    fun onCancelSave(state: State): State = state.copy(phase = Phase.Landing)

    fun onSaved(state: State, jobId: String, packId: String): State =
        state.copy(
            phase = Phase.GeneratingCards,
            jobId = jobId,
            packId = packId,
            generatedCount = 0,
            latestCardTitle = "",
        )

    fun onProgress(state: State, message: String?): State {
        val (count, latest) = parseProgress(message)
        return state.copy(generatedCount = count, latestCardTitle = latest)
    }

    fun onMapReady(state: State): State = state.copy(phase = Phase.MapReady)

    fun onFailed(state: State): State = state.copy(phase = Phase.Failed)

    fun notesOrStepToast(mode: LearningMode): Boolean =
        mode == LearningMode.Notes || mode == LearningMode.StepByStep
}
