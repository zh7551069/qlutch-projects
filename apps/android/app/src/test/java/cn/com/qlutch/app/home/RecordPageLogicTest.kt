package cn.com.qlutch.app.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RecordPageLogicTest {
    @Test
    fun unauthorizedEntryShowsPermissionAndCannotRecord() {
        val (state, command) = RecordPageLogic.open("pack_1", "量子力学入门", false, null, "draft-1")
        assertEquals(RecordFrame.Permission, state.frame)
        assertEquals(RecordPageLogic.FRAME_PERMISSION, RecordPageLogic.frameId(state))
        assertNull(command)
        val held = RecordPageLogic.reduce(state, RecordEvent.Generate)
        assertEquals(state, held.first)
        assertNull(held.second)
        assertTrue(RecordPageLogic.reduce(state, RecordEvent.Continue).second is RecordCommand.RequestMic)
        val denied = RecordPageLogic.reduce(state, RecordEvent.Mic(false)).first
        assertEquals(RecordFrame.Permission, denied.frame)
        assertTrue(denied.denied)
        assertFalse(denied.micGranted)
        for (event in listOf(RecordEvent.Later, RecordEvent.Close, RecordEvent.Dim)) {
            assertTrue(RecordPageLogic.reduce(state, event).second is RecordCommand.LeaveHome)
        }
        assertNull(RecordPageLogic.reduce(state, RecordEvent.Back).second)
    }

    @Test
    fun grantedMicSkipsPermissionAndStartsCapture() {
        val (state, command) = RecordPageLogic.open("pack_1", "量子力学入门", true, null, "draft-1")
        assertEquals(RecordFrame.Capture, state.frame)
        assertEquals(RecordPageLogic.FRAME_CAPTURE, RecordPageLogic.frameId(state))
        assertTrue(command is RecordCommand.StartCapture)
        val ticking = RecordPageLogic.reduce(state, RecordEvent.Tick(4)).first
        assertEquals("00:04", RecordPageLogic.clock(ticking.elapsedSec))
        assertTrue(ticking.hasAudio)
        assertTrue(RecordPageLogic.reduce(ticking, RecordEvent.Generate).second is RecordCommand.StopAndSubmit)
        val paused = RecordPageLogic.reduce(ticking, RecordEvent.Pause)
        assertTrue(paused.first.paused)
        assertTrue(paused.second is RecordCommand.PauseCapture)
        assertTrue(RecordPageLogic.reduce(paused.first, RecordEvent.Pause).second is RecordCommand.ResumeCapture)
    }

    @Test
    fun onlyTheExactInsufficientCodeOpensThatFrame() {
        val generating = RecordPageLogic.reduce(
            RecordPageLogic.open("pack_1", "量子力学入门", true, null, "draft-1").first.copy(hasAudio = true),
            RecordEvent.Submitted("rjob_1"),
        ).first
        assertEquals(RecordFrame.Generating, generating.frame)
        assertEquals(RecordPageLogic.FRAME_GENERATING, RecordPageLogic.frameId(generating))
        val short = RecordPageLogic.reduce(
            generating,
            RecordEvent.Job("failed_terminal", false, RecordPageLogic.CODE_INSUFFICIENT),
        ).first
        assertEquals(RecordFrame.Insufficient, short.frame)
        assertEquals(RecordPageLogic.FRAME_INSUFFICIENT, RecordPageLogic.frameId(short))
        assertTrue(RecordPageLogic.showsInsufficient(short))
        assertEquals(RecordPageLogic.COPY_INSUFFICIENT, short.notice)
        val other = RecordPageLogic.reduce(generating, RecordEvent.Job("failed_terminal", false, "OTHER")).first
        assertEquals(RecordFrame.Failed, other.frame)
        assertFalse(RecordPageLogic.showsInsufficient(other))
        assertEquals(RecordPageLogic.COPY_FAILED, other.notice)
        val retry = RecordPageLogic.reduce(generating, RecordEvent.Job("failed_retryable", false, RecordPageLogic.CODE_INSUFFICIENT)).first
        assertEquals(RecordFrame.Failed, retry.frame)
        assertFalse(RecordPageLogic.showsInsufficient(retry))
        val offline = RecordPageLogic.reduce(generating, RecordEvent.Transport).first
        assertEquals(RecordFrame.Failed, offline.frame)
        assertFalse(offline.notice.contains("没有足够"))
    }

    @Test
    fun successStaysOnTheSegmentAndTheMenuDoesNotSubmit() {
        val generating = RecordPageLogic.open("pack_1", "量子力学入门", true, null, "draft-1").first.copy(frame = RecordFrame.Generating, jobId = "rjob_1")
        val saved = RecordPageLogic.reduce(generating, RecordEvent.Job("notes_ready", true, "")).first
        assertEquals(RecordFrame.Saved, saved.frame)
        assertEquals(1, saved.savedCount)
        assertEquals("saved-entry", RecordPageLogic.frameId(saved))
        assertFalse(RecordPageLogic.frameId(saved).startsWith("298:"))
        assertTrue(RecordPageLogic.showsSegment(saved))
        assertEquals(RecordPageLogic.COPY_SEGMENT, "1 段录音")
        val menu = RecordPageLogic.reduce(saved, RecordEvent.OpenMenu).first
        assertEquals(RecordPageLogic.FRAME_MENU, RecordPageLogic.frameId(menu))
        val quiz = RecordPageLogic.reduce(menu, RecordEvent.Quiz)
        assertTrue(quiz.second is RecordCommand.ToastClosed)
        assertEquals(saved.draftId, quiz.first.draftId)
        assertEquals(RecordFrame.Saved, quiz.first.frame)
        val deleted = RecordPageLogic.reduce(menu, RecordEvent.Delete)
        assertNull(deleted.second)
        assertEquals(menu.draftId, deleted.first.draftId)
        assertEquals(menu.path, deleted.first.path)
        assertEquals(1, deleted.first.savedCount)
        val again = RecordPageLogic.reduce(saved, RecordEvent.Again("draft-2"))
        assertEquals("draft-2", again.first.draftId)
        assertEquals(RecordFrame.Capture, again.first.frame)
        assertEquals(0, again.first.elapsedSec)
        assertTrue(again.second is RecordCommand.StartCapture)
    }

    @Test
    fun aMissingLocalFileDoesNotPretendTheNotesExist() {
        val draft = RecordDraft("draft-1", "pack_1", "/tmp/missing.m4a", 3, RecordPageLogic.PHASE_LOCAL, filePresent = false)
        val (state, command) = RecordPageLogic.open("pack_1", "量子力学入门", true, draft, "fresh")
        assertEquals(RecordFrame.Failed, state.frame)
        assertEquals(RecordPageLogic.COPY_RESTORE, state.notice)
        assertNull(command)
        assertEquals(0, state.savedCount)
    }

    @Test
    fun draftsRoundTripWithoutLeavingTheSandboxIndex() {
        val dir = File.createTempFile("record-drafts", "").apply {
            delete()
            mkdirs()
        }
        val draft = RecordDraft("draft-1", "pack_1", File(dir, "draft-1.m4a").absolutePath, 4, RecordPageLogic.PHASE_LOCAL)
        File(draft.path).writeBytes(byteArrayOf(1, 2, 3, 4))
        RecordDrafts.save(dir, draft)
        val loaded = RecordDrafts.load(dir, "pack_1")
        assertEquals(draft.id, loaded?.id)
        assertEquals(true, loaded?.filePresent)
        val encoded = RecordDrafts.encode(listOf(draft))
        assertEquals(draft, RecordDrafts.decode(encoded).single())
        dir.deleteRecursively()
    }
}
