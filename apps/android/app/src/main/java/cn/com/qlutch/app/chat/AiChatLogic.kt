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

    fun onMapReady(state: State): State = state.copy(phase = Phase.MapReady)

    fun onFailed(state: State): State = state.copy(phase = Phase.Failed)

    /** True when a pack/job already exists so retry should re-run import, not createPack. */
    fun canRetryExistingJob(state: State): Boolean =
        state.packId.isNotBlank() && state.firstMaterialId.isNotBlank()

    /**
     * Retry after generation/map failure.
     * Existing pack+material → GeneratingCards (caller re-imports).
     * Otherwise → SaveSheet so the user can save again without inventing a pack.
     */
    fun onRetry(state: State): State =
        if (canRetryExistingJob(state)) {
            state.copy(phase = Phase.GeneratingCards, jobId = "", generatedCount = 0, latestCardTitle = "")
        } else {
            state.copy(phase = Phase.SaveSheet)
        }

    fun notesOrStepToast(mode: LearningMode): Boolean =
        mode == LearningMode.Notes || mode == LearningMode.StepByStep

    /**
     * 变更条 v0.1.0（2026-12-18）：注册拍照进入的 AI 聊天页，保存成功即完成首包引导。
     * 只在注册路径（fromFlow）且保存成功时标记；首页照片导入不改首包引导。
     */
    fun shouldMarkFirstPackDone(fromFlow: Boolean, savedSuccessfully: Boolean): Boolean =
        fromFlow && savedSuccessfully

    /** 顶栏返回：注册路径且已保存成功 → 首页；否则回到上一处（注册拍照 / 首页）。 */
    fun backGoesHome(fromFlow: Boolean, savedSuccessfully: Boolean): Boolean =
        fromFlow && savedSuccessfully

    /**
     * 删除聊天确认后返回首页（已确认口径）。注册路径由此进入首页；首页路径保持原行为。
     * 删除本身不标记首包引导完成。
     */
    fun deleteGoesHome(fromFlow: Boolean): Boolean = fromFlow
}
