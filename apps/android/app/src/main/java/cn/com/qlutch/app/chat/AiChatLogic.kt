package cn.com.qlutch.app.chat

internal object AiChatLogic {
    const val TOAST_CLOSED = "暂未开放"
    const val BLUR_TOAST = "照片模糊，请重新拍照或重新选择"
    const val FAIL_GENERATE = "生成失败，请重试"
    const val DELETE_CONFIRM = "删除这段聊天？删除后无法恢复。"
    const val RECOGNIZE_FAIL = "识别失败，请重试"

    enum class Phase {
        ThinkingFirst,
        Landing,
        SaveSheet,
        GeneratingCards,
        MapReady,
        Failed,
    }

    enum class LearningMode { Memory, Notes, StepByStep }

    data class ChatBubble(
        val id: String,
        val fromUser: Boolean,
        val text: String,
        val thinking: Boolean = false,
    )

    data class RetryCard(
        val id: String,
        val enabled: Boolean,
    )

    data class GearSettings(
        val targetCardsOn: Boolean = false,
        val targetCards: String = "",
        val aiNoteOn: Boolean = false,
        val aiNote: String = "",
        val keepOriginal: Boolean = false,
    )

    data class State(
        val title: String = "Qlutch AI",
        val phase: Phase = Phase.ThinkingFirst,
        val mode: LearningMode = LearningMode.Memory,
        val packName: String = "",
        val packId: String = "",
        val jobId: String = "",
        val firstMaterialId: String = "",
        val generatedCount: Int = 0,
        val latestCardTitle: String = "",
        val bubbles: List<ChatBubble> = emptyList(),
        val gear: GearSettings = GearSettings(),
        /** Once landing content appears, keep it in the message list across later phases. */
        val landingPinned: Boolean = false,
        /** Retry cards stay in the list; only the latest enabled card is tappable. */
        val retryCards: List<RetryCard> = emptyList(),
    )

    fun primaryLabel(mode: LearningMode): String? = when (mode) {
        LearningMode.Memory -> "开始记忆"
        LearningMode.Notes -> "生成笔记"
        LearningMode.StepByStep -> null
    }

    fun parseProgress(message: String?): Triple<Int, String, Boolean> {
        if (message.isNullOrBlank()) return Triple(0, "", false)
        var count = 0
        var latest = ""
        var complete = false
        message.split("|").forEach { part ->
            when {
                part.startsWith("cards=") -> count = part.removePrefix("cards=").toIntOrNull() ?: 0
                part.startsWith("latest=") -> latest = part.removePrefix("latest=")
                part == "complete=1" -> complete = true
            }
        }
        return Triple(count, latest, complete)
    }

    fun afterFirstThought(
        state: State,
        packName: String,
        packId: String = state.packId,
        firstMaterialId: String = state.firstMaterialId,
    ): State =
        state.copy(
            phase = Phase.Landing,
            landingPinned = true,
            packName = packName.ifBlank { state.packName },
            packId = packId.ifBlank { state.packId },
            firstMaterialId = firstMaterialId.ifBlank { state.firstMaterialId },
        )

    fun onStartMemory(state: State): State {
        if (state.mode != LearningMode.Memory) return state
        return state.copy(phase = Phase.SaveSheet)
    }

    fun onCancelSave(state: State): State = state.copy(phase = Phase.Landing)

    fun onSaved(state: State, jobId: String, packId: String, firstMaterialId: String = state.firstMaterialId): State =
        state.copy(
            phase = Phase.GeneratingCards,
            landingPinned = true,
            jobId = jobId,
            packId = packId,
            firstMaterialId = firstMaterialId.ifBlank { state.firstMaterialId },
            generatedCount = 0,
            latestCardTitle = "",
        )

    fun onProgress(state: State, message: String?): State {
        val (count, latest, _) = parseProgress(message)
        return state.copy(generatedCount = count, latestCardTitle = latest)
    }

    fun isCardsComplete(message: String?): Boolean = parseProgress(message).third

    fun onMapReady(state: State): State = state.copy(phase = Phase.MapReady, landingPinned = true)

    fun onFailed(state: State): State {
        val disabled = state.retryCards.map { it.copy(enabled = false) }
        val nextId = "retry_" + (state.retryCards.size + 1)
        return state.copy(
            phase = Phase.Failed,
            landingPinned = true,
            retryCards = disabled + RetryCard(id = nextId, enabled = true),
        )
    }

    /** True when a pack/job already exists so retry should re-run import, not createPack. */
    fun canRetryExistingJob(state: State): Boolean =
        state.packId.isNotBlank() && state.firstMaterialId.isNotBlank()

    /**
     * Retry after generation/map failure.
     * Existing pack+material → GeneratingCards (caller re-imports).
     * Otherwise → ThinkingFirst so the host re-runs title recognition.
     * Previous retry cards stay in the list but all become disabled/grey.
     */
    fun onRetry(state: State): State {
        val disabled = state.retryCards.map { it.copy(enabled = false) }
        return if (canRetryExistingJob(state)) {
            state.copy(
                phase = Phase.GeneratingCards,
                jobId = "",
                generatedCount = 0,
                latestCardTitle = "",
                landingPinned = true,
                retryCards = disabled,
            )
        } else {
            state.copy(
                phase = Phase.ThinkingFirst,
                jobId = "",
                generatedCount = 0,
                latestCardTitle = "",
                landingPinned = true,
                retryCards = disabled,
            )
        }
    }

    fun shareNote(packName: String): String {
        val name = packName.trim().ifBlank { "这份材料" }
        return "看起来你分享了关于 " + name + " 的幻灯片！"
    }

    fun notesOrStepToast(mode: LearningMode): Boolean =
        mode == LearningMode.Notes || mode == LearningMode.StepByStep

    fun showLandingBlock(state: State): Boolean =
        state.landingPinned || state.phase == Phase.Landing || state.phase == Phase.SaveSheet

    fun landingInteractive(state: State): Boolean = state.phase == Phase.Landing
}
