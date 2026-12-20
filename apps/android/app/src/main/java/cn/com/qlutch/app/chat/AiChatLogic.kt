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

    /** Message-list rows below the photo row and the avatar, in the order they first appeared. */
    enum class TimelineKind { Landing, Generation, Retry, Bubble }

    data class TimelineEntry(
        val kind: TimelineKind,
        val id: String,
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
        val practiceJobId: String = "",
        val importMapReady: Boolean = false,
        val firstMaterialId: String = "",
        val generatedCount: Int = 0,
        val failedCount: Int = 0,
        val latestCardTitle: String = "",
        val bubbles: List<ChatBubble> = emptyList(),
        val gear: GearSettings = GearSettings(),
        /** Once landing content appears, keep it in the message list across later phases. */
        val landingPinned: Boolean = false,
        /** Retry cards stay in the list; only the latest enabled card is tappable. */
        val retryCards: List<RetryCard> = emptyList(),
        /**
         * Ordered rows: landing block, each generation attempt (progress, then its map),
         * retry cards and text bubbles. Items already shown keep their position; new items
         * are appended at the end, so content after a retry appears below the old retry card.
         */
        val timeline: List<TimelineEntry> = emptyList(),
    )

    private fun appendEntry(timeline: List<TimelineEntry>, kind: TimelineKind, id: String): List<TimelineEntry> =
        if (timeline.any { it.kind == kind && it.id == id }) timeline else timeline + TimelineEntry(kind, id)

    private fun withLandingEntry(state: State): State =
        if (showLandingBlock(state)) {
            state.copy(timeline = appendEntry(state.timeline, TimelineKind.Landing, "landing"))
        } else {
            state
        }

    /** Start a new generation attempt row at the end of the list (after any old retry card). */
    private fun withGenerationEntry(state: State): State {
        if (state.timeline.any { it.kind == TimelineKind.Generation }) return state
        val n = state.timeline.count { it.kind == TimelineKind.Retry } + 1
        return state.copy(timeline = state.timeline + TimelineEntry(TimelineKind.Generation, "gen_" + n))
    }

    /** Append text bubbles (user or AI) at the end of the list, where they were sent. */
    fun appendBubbles(state: State, vararg bubbles: ChatBubble): State {
        var timeline = state.timeline
        bubbles.forEach { timeline = appendEntry(timeline, TimelineKind.Bubble, it.id) }
        return state.copy(bubbles = state.bubbles + bubbles.toList(), timeline = timeline)
    }

    /** Replace a bubble (e.g. the thinking placeholder) in place, keeping its position. */
    fun replaceBubble(state: State, oldId: String, replacement: ChatBubble): State {
        val bubbles = state.bubbles.filterNot { it.id == oldId } + replacement
        var found = false
        val timeline = state.timeline.map {
            if (it.kind == TimelineKind.Bubble && it.id == oldId) {
                found = true
                TimelineEntry(TimelineKind.Bubble, replacement.id)
            } else {
                it
            }
        }
        return state.copy(
            bubbles = bubbles,
            timeline = if (found) timeline else appendEntry(timeline, TimelineKind.Bubble, replacement.id),
        )
    }

    fun primaryLabel(mode: LearningMode): String? = when (mode) {
        LearningMode.Memory -> "开始记忆"
        LearningMode.Notes -> "生成笔记"
        LearningMode.StepByStep -> null
    }

    data class Progress(val cards: Int, val failed: Int, val latest: String, val complete: Boolean)

    fun parseProgress(message: String?): Progress {
        if (message.isNullOrBlank()) return Progress(0, 0, "", false)
        var count = 0
        var failed = 0
        var latest = ""
        var complete = false
        message.split("|").forEach { part ->
            when {
                part.startsWith("cards=") -> count = part.removePrefix("cards=").toIntOrNull() ?: 0
                part.startsWith("failed=") -> failed = part.removePrefix("failed=").toIntOrNull() ?: 0
                part.startsWith("latest=") -> latest = part.removePrefix("latest=")
                part == "complete=1" -> complete = true
            }
        }
        return Progress(count, failed, latest, complete)
    }

    fun progressLabel(cards: Int, failed: Int): String {
        return if (failed > 0) {
            "已生成" + cards + "张卡，失败" + failed + "张"
        } else {
            "已生成 " + cards + " 张题卡"
        }
    }

    fun afterFirstThought(
        state: State,
        packName: String,
        packId: String = state.packId,
        firstMaterialId: String = state.firstMaterialId,
    ): State =
        withLandingEntry(
            state.copy(
                phase = Phase.Landing,
                landingPinned = true,
                packName = packName.ifBlank { state.packName },
                packId = packId.ifBlank { state.packId },
                firstMaterialId = firstMaterialId.ifBlank { state.firstMaterialId },
            ),
        )

    fun onStartMemory(state: State): State {
        if (state.mode != LearningMode.Memory) return state
        return state.copy(phase = Phase.SaveSheet)
    }

    fun onCancelSave(state: State): State = state.copy(phase = Phase.Landing)

    fun onSaved(state: State, jobId: String, packId: String, firstMaterialId: String = state.firstMaterialId): State =
        withGenerationEntry(
            withLandingEntry(
                state.copy(
                    phase = Phase.GeneratingCards,
                    landingPinned = true,
                    jobId = jobId,
                    practiceJobId = "",
                    importMapReady = false,
                    packId = packId,
                    firstMaterialId = firstMaterialId.ifBlank { state.firstMaterialId },
                    generatedCount = 0,
                    failedCount = 0,
                    latestCardTitle = "",
                ),
            ),
        )

    fun onProgress(state: State, message: String?): State {
        val progress = parseProgress(message)
        return state.copy(generatedCount = progress.cards, failedCount = progress.failed, latestCardTitle = progress.latest)
    }

    fun isCardsComplete(message: String?): Boolean = parseProgress(message).complete

    fun isImportMapReady(mapReady: Boolean, status: String?): Boolean =
        mapReady || status == "map_ready"

    fun isPracticeSucceeded(status: String?): Boolean = status == "succeeded"

    fun isPracticeFailed(status: String?): Boolean = status?.contains("failed") == true

    /** 已运行时间：不满 60 秒“已运行xxx秒”，满 60 秒“已运行xx分xx秒”。 */
    fun elapsedLabel(elapsedSeconds: Long): String {
        val seconds = if (elapsedSeconds < 0) 0 else elapsedSeconds
        return if (seconds < 60) {
            "已运行" + seconds + "秒"
        } else {
            "已运行" + (seconds / 60) + "分" + (seconds % 60) + "秒"
        }
    }

    /** 解析服务端 created_at（RFC3339），失败返回 null。 */
    fun parseCreatedAtMs(createdAt: String?): Long? {
        if (createdAt.isNullOrBlank()) return null
        return runCatching { java.time.Instant.parse(createdAt).toEpochMilli() }
            .recoverCatching { java.time.OffsetDateTime.parse(createdAt).toInstant().toEpochMilli() }
            .getOrNull()
    }

    /** Chat shows the map only after the practice-card job succeeds. Import complete=1 is not enough. */
    fun shouldShowMap(practiceStatus: String?): Boolean = isPracticeSucceeded(practiceStatus)

    /** The map replaces this attempt's progress row in place. */
    fun onMapReady(state: State): State =
        withGenerationEntry(withLandingEntry(state.copy(phase = Phase.MapReady, landingPinned = true)))

    /**
     * Failure: the failed attempt's progress row leaves the list (as before), and a new
     * retry card is appended at the last row of whatever is currently shown.
     */
    fun onFailed(state: State): State {
        val disabled = state.retryCards.map { it.copy(enabled = false) }
        val nextId = "retry_" + (state.retryCards.size + 1)
        val base = withLandingEntry(
            state.copy(
                phase = Phase.Failed,
                landingPinned = true,
                retryCards = disabled + RetryCard(id = nextId, enabled = true),
                timeline = state.timeline.filterNot { it.kind == TimelineKind.Generation },
            ),
        )
        return base.copy(timeline = base.timeline + TimelineEntry(TimelineKind.Retry, nextId))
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
            // New progress row goes to the end, below the greyed retry card.
            withGenerationEntry(
                state.copy(
                    phase = Phase.GeneratingCards,
                    jobId = if (state.importMapReady) state.jobId else "",
                    practiceJobId = "",
                    generatedCount = 0,
                    failedCount = 0,
                    latestCardTitle = "",
                    landingPinned = true,
                    retryCards = disabled,
                ),
            )
        } else {
            state.copy(
                phase = Phase.ThinkingFirst,
                jobId = "",
                practiceJobId = "",
                importMapReady = false,
                generatedCount = 0,
                failedCount = 0,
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
