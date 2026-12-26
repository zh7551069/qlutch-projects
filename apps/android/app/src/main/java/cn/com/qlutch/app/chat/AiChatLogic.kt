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
    enum class TimelineKind { Landing, Generation, Retry, Bubble, CourseCard }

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
        /** 这次导入的照片数，用于「通览 N 张照片」文案。 */
        val photoCount: Int = 0,
        /** 地图里的章节标题（用于「已识别 N 个章节」思考清单）。 */
        val chapterTitles: List<String> = emptyList(),
        /** 知识点 node_id → 标题，顺序与知识地图一致。 */
        val pointTitles: Map<String, String> = emptyMap(),
        /** 已出完题卡的知识点（node_id → 张数），按完成顺序。 */
        val nodeCardCounts: List<Pair<String, Int>> = emptyList(),
        /** 当前正在生成题卡的知识点标题（来自题卡生成作业）。 */
        val currentNodeTitle: String = "",
        val nodeIndex: Int = 0,
        val nodeTotal: Int = 0,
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
    fun withCourseCard(state: State, courseId: String): State {
        if (courseId.isBlank()) return state
        if (state.timeline.any { it.kind == TimelineKind.CourseCard && it.id == courseId }) return state
        return state.copy(timeline = state.timeline + TimelineEntry(TimelineKind.CourseCard, courseId))
    }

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

    fun primaryLabel(mode: LearningMode): String? = primaryLabel(mode, memoryGenerated = false, courseGenerated = false)

    /** 当前模式已经生成过时，主按钮改为「重新生成」。笔记仍是「生成笔记」。 */
    fun primaryLabel(mode: LearningMode, memoryGenerated: Boolean, courseGenerated: Boolean): String? = when (mode) {
        LearningMode.Memory -> if (memoryGenerated) "重新生成" else "开始记忆"
        LearningMode.Notes -> "生成笔记"
        LearningMode.StepByStep -> if (courseGenerated) "重新生成" else "开始课程"
    }

    /** 题卡已经生成完成（地图就绪），或时间线里已有生成行且当前已到地图。生成中不算完成。 */
    fun memoryGenerated(state: State): Boolean =
        state.phase == Phase.MapReady ||
            (state.timeline.any { it.kind == TimelineKind.Generation } && state.phase != Phase.GeneratingCards && state.phase != Phase.Failed)

    fun courseGenerated(state: State, storedCourse: Boolean = false): Boolean =
        storedCourse || state.timeline.any { it.kind == TimelineKind.CourseCard }

    /** AI 消息（含等待中的 loading 和「生成失败，请重试」）上方显示小松鼠和「Qlutch AI」。用户消息不显示。 */
    fun showsAiMarker(fromUser: Boolean): Boolean = !fromUser

    private val versionSuffix = Regex("""_V(\d+)$""")

    fun versionBaseName(name: String): String {
        val trimmed = name.trim().ifBlank { "未命名知识包" }
        return versionSuffix.replace(trimmed, "").ifBlank { trimmed }
    }

    /** 同一基础名称已有的最大序号加 1。基础名称去掉末尾「_V数字」后再比较。 */
    fun nextVersionName(currentName: String, existingNames: Collection<String>): String {
        val base = versionBaseName(currentName)
        var max = 0
        existingNames.forEach { raw ->
            val name = raw.trim()
            if (versionBaseName(name) != base) return@forEach
            val match = versionSuffix.find(name)
            val n = match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            if (n > max) max = n
        }
        return base + "_V" + (max + 1)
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

    /** Pin the learning-method block as soon as title recognition starts. */
    fun beginTitleRecognition(state: State): State =
        withLandingEntry(state.copy(landingPinned = true))

    fun afterFirstThought(
        state: State,
        packName: String,
        packId: String = state.packId,
        firstMaterialId: String = state.firstMaterialId,
    ): State {
        // Title return must not close an already-open save sheet or later phases.
        val nextPhase = when (state.phase) {
            Phase.ThinkingFirst, Phase.Landing -> Phase.Landing
            else -> state.phase
        }
        return withLandingEntry(
            state.copy(
                phase = nextPhase,
                landingPinned = true,
                packName = packName.ifBlank { state.packName },
                packId = packId.ifBlank { state.packId },
                firstMaterialId = firstMaterialId.ifBlank { state.firstMaterialId },
            ),
        )
    }

    fun onStartMemory(state: State): State {
        if (state.mode != LearningMode.Memory) return state
        return state.copy(phase = Phase.SaveSheet)
    }

    fun onCancelSave(state: State): State = state.copy(phase = Phase.Landing)

    fun onSaved(
        state: State,
        jobId: String,
        packId: String,
        firstMaterialId: String = state.firstMaterialId,
        photoCount: Int = state.photoCount,
    ): State =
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
                    photoCount = if (photoCount > 0) photoCount else state.photoCount,
                    chapterTitles = emptyList(),
                    pointTitles = emptyMap(),
                    nodeCardCounts = emptyList(),
                    currentNodeTitle = "",
                    nodeIndex = 0,
                    nodeTotal = 0,
                ),
            ),
        )

    fun onProgress(state: State, message: String?): State {
        val progress = parseProgress(message)
        return state.copy(generatedCount = progress.cards, failedCount = progress.failed, latestCardTitle = progress.latest)
    }

    /** 地图就绪后写入章节与知识点（用于思考清单里的「已识别 N 个章节、M 个知识点」）。 */
    fun onMapLoaded(state: State, chapters: List<String>, pointTitles: Map<String, String>): State =
        state.copy(
            chapterTitles = chapters,
            pointTitles = pointTitles,
            nodeTotal = if (state.nodeTotal > 0) state.nodeTotal else pointTitles.size,
        )

    /** 题卡生成作业每次轮询回填：已完成知识点的张数、当前知识点与序号。 */
    fun onPracticeJob(
        state: State,
        message: String?,
        nodeCounts: List<Pair<String, Int>>,
        currentNodeTitle: String,
        nodeIndex: Int,
        nodeTotal: Int,
    ): State {
        val progressed = onProgress(state, message)
        return progressed.copy(
            nodeCardCounts = nodeCounts,
            currentNodeTitle = currentNodeTitle,
            nodeIndex = nodeIndex,
            nodeTotal = if (nodeTotal > 0) nodeTotal else progressed.nodeTotal,
        )
    }

    data class ThinkingStep(val text: String, val done: Boolean)

    private fun effectiveTotal(state: State): Int =
        if (state.nodeTotal > 0) state.nodeTotal else state.pointTitles.size

    /** 内嵌灰色圆角框里的动态主标题（正在通览照片 / 正在为某知识点生成题卡 / 已生成 N 张题卡）。 */
    fun thinkingHeadline(state: State): String {
        if (!state.importMapReady) {
            return if (state.photoCount > 0) {
                "正在通览 " + state.photoCount + " 张照片，识别大纲章节…"
            } else {
                "正在通览照片，识别大纲章节…"
            }
        }
        if (state.currentNodeTitle.isNotBlank()) {
            val total = effectiveTotal(state)
            return if (state.nodeIndex > 0 && total > 0) {
                "正在为「" + state.currentNodeTitle + "」生成题卡…（第 " + state.nodeIndex + "/" + total + " 个）"
            } else {
                "正在为「" + state.currentNodeTitle + "」生成题卡…"
            }
        }
        if (state.generatedCount > 0) return "已生成 " + state.generatedCount + " 张题卡"
        return if (effectiveTotal(state) > 0 || state.chapterTitles.isNotEmpty()) "正在准备生成题卡…" else "正在整理知识点…"
    }

    /** 灰色圆角框里的思考明细：已完成的步骤（主标题单独显示当前动作）。 */
    fun thinkingDetails(state: State): List<ThinkingStep> = thinkingSteps(state).filter { it.done }

    /** 用户可见的思考过程清单：通览照片 → 识别章节 → 整理知识点 → 逐个知识点出题。 */
    fun thinkingSteps(state: State): List<ThinkingStep> {
        val steps = mutableListOf<ThinkingStep>()
        if (!state.importMapReady) {
            steps += ThinkingStep(
                if (state.photoCount > 0) "正在通览 " + state.photoCount + " 张照片，识别大纲章节…" else "正在通览照片，识别大纲章节…",
                done = false,
            )
            return steps
        }
        steps += ThinkingStep(if (state.photoCount > 0) "已通览 " + state.photoCount + " 张照片" else "已通览照片", done = true)
        if (state.chapterTitles.isNotEmpty()) {
            steps += ThinkingStep("已识别 " + state.chapterTitles.size + " 个章节：" + chapterSummary(state.chapterTitles), done = true)
        }
        val total = effectiveTotal(state)
        if (total > 0) {
            steps += ThinkingStep("已整理 " + total + " 个知识点", done = true)
        }
        for ((nodeId, cards) in state.nodeCardCounts) {
            val title = state.pointTitles[nodeId]?.trim().orEmpty()
            steps += if (cards > 0) {
                ThinkingStep(if (title.isNotEmpty()) "已为「" + title + "」生成 " + cards + " 张题卡" else "已生成 " + cards + " 张题卡", done = true)
            } else {
                ThinkingStep(
                    if (title.isNotEmpty()) "「" + title + "」没有找到可出题的内容，已跳过" else "有知识点没有找到可出题的内容，已跳过",
                    done = true,
                )
            }
        }
        if (state.currentNodeTitle.isNotBlank()) {
            steps += ThinkingStep("正在为「" + state.currentNodeTitle + "」生成题卡…", done = false)
        } else if (state.nodeCardCounts.size < total || (total == 0 && state.generatedCount == 0)) {
            steps += ThinkingStep(if (total > 0) "正在准备生成题卡…" else "正在整理知识点…", done = false)
        }
        return steps
    }

    fun chapterSummary(chapters: List<String>): String {
        val names = chapters.map { it.trim() }.filter { it.isNotEmpty() }
        if (names.isEmpty()) return ""
        val head = names.take(3).joinToString("、")
        return if (names.size > 3) head + " 等" else head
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
                    chapterTitles = if (state.importMapReady) state.chapterTitles else emptyList(),
                    pointTitles = if (state.importMapReady) state.pointTitles else emptyMap(),
                    nodeCardCounts = emptyList(),
                    currentNodeTitle = "",
                    nodeIndex = 0,
                    nodeTotal = if (state.importMapReady) state.nodeTotal else 0,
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
                chapterTitles = emptyList(),
                pointTitles = emptyMap(),
                nodeCardCounts = emptyList(),
                currentNodeTitle = "",
                nodeIndex = 0,
                nodeTotal = 0,
            )
        }
    }

    fun shareNote(packName: String): String {
        val name = packName.trim().ifBlank { "这份材料" }
        return "看起来你分享了关于 " + name + " 的幻灯片！"
    }

    fun notesOrStepToast(mode: LearningMode): Boolean =
        mode == LearningMode.Notes

    fun showLandingBlock(state: State): Boolean =
        state.landingPinned || state.phase == Phase.Landing || state.phase == Phase.SaveSheet

    fun landingInteractive(state: State): Boolean =
        state.phase == Phase.Landing ||
            (state.landingPinned && state.phase == Phase.ThinkingFirst) ||
            (state.landingPinned && (state.phase == Phase.MapReady || state.phase == Phase.GeneratingCards || state.phase == Phase.Failed))

    /** Title recognition still running and summary not yet written. */
    fun titleSummaryPending(state: State, recognizing: Boolean): Boolean =
        recognizing && state.packName.isBlank() && state.phase != Phase.Failed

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

    /** 聊天页入口「删除会话」成功后：清掉这段聊天记录，保留 packId 等以便再次开始课程。 */
    fun clearCourseSession(state: State): State = state.copy(
        timeline = emptyList(),
        bubbles = emptyList(),
        retryCards = emptyList(),
        landingPinned = false,
        importMapReady = false,
        jobId = "",
        practiceJobId = "",
        generatedCount = 0,
        failedCount = 0,
        latestCardTitle = "",
        chapterTitles = emptyList(),
        pointTitles = emptyMap(),
        nodeCardCounts = emptyList(),
        currentNodeTitle = "",
        nodeIndex = 0,
        nodeTotal = 0,
        firstMaterialId = "",
    )
}
