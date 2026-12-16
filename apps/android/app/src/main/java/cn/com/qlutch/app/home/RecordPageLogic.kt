package cn.com.qlutch.app.home

/**
 * Recording page for an existing knowledge pack. Frames follow the record
 * Bridge snapshot. This flow does not submit imports, quizzes, or deletes.
 */
internal enum class RecordFrame { Permission, Capture, Generating, Insufficient, Saved, Failed }

internal data class RecordDraft(
    val id: String,
    val packId: String,
    val path: String,
    val elapsedSec: Int,
    val phase: String,
    val materialId: String = "",
    val jobId: String = "",
    val failureCode: String = "",
    val filePresent: Boolean = true,
)

internal data class RecordState(
    val packId: String,
    val packTitle: String,
    val frame: RecordFrame,
    val micGranted: Boolean,
    val denied: Boolean = false,
    val paused: Boolean = false,
    val menu: Boolean = false,
    val elapsedSec: Int = 0,
    val draftId: String,
    val jobId: String = "",
    val failureCode: String = "",
    val savedCount: Int = 0,
    val path: String = "",
    val hasAudio: Boolean = false,
    val notice: String = "",
)

internal sealed class RecordCommand {
    data object RequestMic : RecordCommand()
    data object OpenSettings : RecordCommand()
    data object LeaveHome : RecordCommand()
    data object StartCapture : RecordCommand()
    data object PauseCapture : RecordCommand()
    data object ResumeCapture : RecordCommand()
    data object StopAndSubmit : RecordCommand()
    data object ToastClosed : RecordCommand()
}

internal sealed class RecordEvent {
    data object Continue : RecordEvent()
    data object Later : RecordEvent()
    data object Close : RecordEvent()
    data object Dim : RecordEvent()
    data object Back : RecordEvent()
    data class Mic(val granted: Boolean) : RecordEvent()
    data object Pause : RecordEvent()
    data class Tick(val seconds: Int) : RecordEvent()
    data object Generate : RecordEvent()
    data class Submitted(val jobId: String) : RecordEvent()
    data object SubmitFailed : RecordEvent()
    data class Job(val status: String, val notesReady: Boolean, val failureCode: String) : RecordEvent()
    data object Transport : RecordEvent()
    data object OpenMenu : RecordEvent()
    data object DismissMenu : RecordEvent()
    data object Quiz : RecordEvent()
    data object Delete : RecordEvent()
    data class Again(val draftId: String) : RecordEvent()
    data object Settings : RecordEvent()
}

internal object RecordPageLogic {
    const val FRAME_PERMISSION = "237:6"
    const val FRAME_CAPTURE = "237:36"
    const val FRAME_GENERATING = "237:93"
    const val FRAME_INSUFFICIENT = "237:112"
    const val FRAME_MENU = "237:137"
    const val CODE_INSUFFICIENT = "NOTES_CONTENT_INSUFFICIENT"
    const val SOURCE = "recording"
    const val CONTENT_TYPE = "audio/mp4"
    const val COPY_SEGMENT = "1 段录音"
    const val COPY_INSUFFICIENT = "当前内容没有足够的信息来生成学习笔记，请提供具体的学习主题或再录一段。"
    const val COPY_GENERATING = "正在生成学习笔记"
    const val COPY_GENERATE = "生成学习笔记"
    const val COPY_AGAIN = "再录一段"
    const val COPY_QUIZ = "生成刷题卡"
    const val COPY_DELETE = "删除"
    const val COPY_CONTINUE = "继续"
    const val COPY_LATER = "暂不"
    const val COPY_SHEET_TITLE = "开始录音"
    const val COPY_TITLE = "未命名"
    const val COPY_HINT = "准备开始录音…"
    const val COPY_PRIVACY = "教材不用于训练模型"
    const val TOAST_CLOSED = "功能尚未开放"
    const val COPY_FAILED = "这次没有生成学习笔记，请再试一次"
    const val COPY_RESTORE = "没能恢复未上传的录音"
    const val COPY_SETTINGS = "需要麦克风权限才能录音。可以到系统设置里打开。"
    const val PHASE_LOCAL = "local"
    const val PHASE_GENERATING = "generating"
    const val PHASE_READY = "notes_ready"
    const val PHASE_INSUFFICIENT = "insufficient"
    const val PHASE_FAILED = "failed"
    const val POLL_MS = 1_500L

    fun permissionCopy(packTitle: String): String {
        return "Qlutch 需要使用麦克风来录制音频。录音会先保存在本机，上传后才会归入「$packTitle」的学习笔记。"
    }

    fun packLine(packTitle: String): String = "归入「$packTitle」"

    fun clock(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        return "%02d:%02d".format(safe / 60, safe % 60)
    }

    fun open(packId: String, packTitle: String, micGranted: Boolean, draft: RecordDraft?, freshId: String): Pair<RecordState, RecordCommand?> {
        val fresh = RecordState(packId = packId, packTitle = packTitle, frame = RecordFrame.Permission, micGranted = micGranted, draftId = freshId)
        if (packId.isBlank()) {
            return fresh.copy(frame = RecordFrame.Failed, notice = COPY_FAILED) to null
        }
        if (draft != null && draft.packId == packId) {
            val kept = fresh.copy(draftId = draft.id, path = draft.path, elapsedSec = draft.elapsedSec, jobId = draft.jobId, failureCode = draft.failureCode)
            when (draft.phase) {
                PHASE_READY -> return kept.copy(frame = RecordFrame.Saved, savedCount = 1, failureCode = "", notice = "") to null
                PHASE_GENERATING -> if (draft.jobId.isNotBlank()) {
                    return kept.copy(frame = RecordFrame.Generating, notice = "") to null
                }
                PHASE_INSUFFICIENT -> if (draft.failureCode == CODE_INSUFFICIENT) {
                    return kept.copy(frame = RecordFrame.Insufficient, notice = COPY_INSUFFICIENT) to null
                }
                PHASE_FAILED -> return kept.copy(frame = RecordFrame.Failed, notice = COPY_FAILED) to null
                PHASE_LOCAL -> {
                    if (!draft.filePresent) {
                        return kept.copy(frame = RecordFrame.Failed, notice = COPY_RESTORE, hasAudio = false) to null
                    }
                    val paused = kept.copy(hasAudio = true, paused = true)
                    return if (micGranted) paused.copy(frame = RecordFrame.Capture) to null else paused.copy(frame = RecordFrame.Permission) to null
                }
            }
        }
        return if (micGranted) {
            fresh.copy(frame = RecordFrame.Capture) to RecordCommand.StartCapture
        } else {
            fresh to null
        }
    }

    fun reduce(state: RecordState, event: RecordEvent): Pair<RecordState, RecordCommand?> {
        return when (event) {
            RecordEvent.Continue -> if (state.frame == RecordFrame.Permission) state to RecordCommand.RequestMic else state to null
            RecordEvent.Later, RecordEvent.Close, RecordEvent.Dim ->
                if (state.frame == RecordFrame.Permission) state to RecordCommand.LeaveHome else state to null
            RecordEvent.Back -> if (state.frame == RecordFrame.Permission) state to null else state to RecordCommand.LeaveHome
            is RecordEvent.Mic -> onMic(state, event.granted)
            RecordEvent.Pause -> onPause(state)
            is RecordEvent.Tick -> if (state.frame == RecordFrame.Capture && !state.paused) {
                state.copy(elapsedSec = event.seconds.coerceAtLeast(0), hasAudio = event.seconds > 0 || state.hasAudio) to null
            } else {
                state to null
            }
            RecordEvent.Generate -> if (state.frame == RecordFrame.Capture && state.hasAudio && state.micGranted) {
                state to RecordCommand.StopAndSubmit
            } else {
                state to null
            }
            is RecordEvent.Submitted -> if (event.jobId.isBlank()) {
                failed(state) to null
            } else {
                state.copy(frame = RecordFrame.Generating, jobId = event.jobId, menu = false, notice = "", failureCode = "") to null
            }
            RecordEvent.SubmitFailed, RecordEvent.Transport -> failed(state) to null
            is RecordEvent.Job -> applyJob(state, event.status, event.notesReady, event.failureCode) to null
            RecordEvent.OpenMenu -> if (state.frame == RecordFrame.Saved || state.frame == RecordFrame.Insufficient) {
                state.copy(menu = true) to null
            } else {
                state to null
            }
            RecordEvent.DismissMenu -> state.copy(menu = false) to null
            RecordEvent.Quiz -> if (state.menu) state.copy(menu = false) to RecordCommand.ToastClosed else state to null
            RecordEvent.Delete -> if (state.menu) state.copy(menu = false) to null else state to null
            is RecordEvent.Again -> onAgain(state, event.draftId)
            RecordEvent.Settings -> state to RecordCommand.OpenSettings
        }
    }

    fun frameId(state: RecordState): String = when {
        state.menu && (state.frame == RecordFrame.Saved || state.frame == RecordFrame.Insufficient) -> FRAME_MENU
        state.frame == RecordFrame.Permission -> FRAME_PERMISSION
        state.frame == RecordFrame.Capture -> FRAME_CAPTURE
        state.frame == RecordFrame.Generating -> FRAME_GENERATING
        state.frame == RecordFrame.Insufficient -> FRAME_INSUFFICIENT
        state.frame == RecordFrame.Saved -> "saved-entry"
        else -> "failed"
    }

    fun showsInsufficient(state: RecordState): Boolean = state.frame == RecordFrame.Insufficient

    fun showsSegment(state: RecordState): Boolean = state.frame == RecordFrame.Saved || state.frame == RecordFrame.Insufficient

    fun snapshot(state: RecordState): RecordDraft {
        val phase = when (state.frame) {
            RecordFrame.Saved -> PHASE_READY
            RecordFrame.Generating -> PHASE_GENERATING
            RecordFrame.Insufficient -> PHASE_INSUFFICIENT
            RecordFrame.Failed -> PHASE_FAILED
            else -> PHASE_LOCAL
        }
        return RecordDraft(
            id = state.draftId,
            packId = state.packId,
            path = state.path,
            elapsedSec = state.elapsedSec,
            phase = phase,
            jobId = state.jobId,
            failureCode = state.failureCode,
            filePresent = state.frame != RecordFrame.Failed || state.notice != COPY_RESTORE,
        )
    }

    private fun onMic(state: RecordState, granted: Boolean): Pair<RecordState, RecordCommand?> {
        if (!granted) {
            return state.copy(micGranted = false, denied = true, frame = RecordFrame.Permission) to null
        }
        val keep = state.hasAudio && state.path.isNotBlank()
        val next = state.copy(micGranted = true, denied = false, frame = RecordFrame.Capture, paused = keep)
        return next to if (keep) null else RecordCommand.StartCapture
    }

    private fun onPause(state: RecordState): Pair<RecordState, RecordCommand?> {
        if (state.frame != RecordFrame.Capture || !state.micGranted) return state to null
        return if (state.paused) {
            state.copy(paused = false) to RecordCommand.ResumeCapture
        } else {
            state.copy(paused = true) to RecordCommand.PauseCapture
        }
    }

    private fun onAgain(state: RecordState, draftId: String): Pair<RecordState, RecordCommand?> {
        if (draftId.isBlank()) return state to null
        if (state.frame != RecordFrame.Insufficient && state.frame != RecordFrame.Saved) return state to null
        val next = state.copy(
            frame = if (state.micGranted) RecordFrame.Capture else RecordFrame.Permission,
            draftId = draftId,
            path = "",
            elapsedSec = 0,
            hasAudio = false,
            paused = false,
            menu = false,
            jobId = "",
            failureCode = "",
            savedCount = 0,
            notice = "",
        )
        return next to if (state.micGranted) RecordCommand.StartCapture else null
    }

    private fun applyJob(state: RecordState, status: String, notesReady: Boolean, code: String): RecordState {
        if (notesReady || status == "notes_ready") {
            return state.copy(frame = RecordFrame.Saved, savedCount = 1, failureCode = "", notice = "", menu = false)
        }
        if (status == "failed_terminal" && code == CODE_INSUFFICIENT) {
            return state.copy(frame = RecordFrame.Insufficient, failureCode = code, notice = COPY_INSUFFICIENT, menu = false)
        }
        if (status == "accepted" || status == "running") {
            return state.copy(frame = RecordFrame.Generating, notice = "", failureCode = "")
        }
        return failed(state).copy(failureCode = code)
    }

    private fun failed(state: RecordState): RecordState {
        return state.copy(frame = RecordFrame.Failed, notice = COPY_FAILED, menu = false, failureCode = "")
    }
}
