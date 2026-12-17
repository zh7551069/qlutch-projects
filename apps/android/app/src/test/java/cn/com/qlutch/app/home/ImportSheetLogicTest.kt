package cn.com.qlutch.app.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportSheetLogicTest {
    @Test
    fun homepageEntriesOpenTheLockedFrames() {
        assertEquals(ImportSheetLogic.ID_PLUS, id(ImportEntry.Plus))
        assertEquals(ImportSheetLogic.ID_PLUS, id(ImportEntry.PackPlus))
        assertEquals(ImportFrame.Plus, ImportSheetLogic.start(ImportEntry.Plus).frame)
        assertEquals(ImportFrame.Plus, ImportSheetLogic.start(ImportEntry.PackPlus).frame)
        assertEquals(ImportSheetLogic.ID_PHOTO_EMPTY, id(ImportEntry.Photo))
        assertEquals("", id(ImportEntry.File))
        assertEquals(ImportSheetLogic.ID_MORE, id(ImportEntry.More))
        assertEquals(ImportSheetLogic.plusEntries, listOf("拍照", "PDF", "视频链接", "ISBN", "书名"))
        assertEquals(ImportSheetLogic.moreEntries, listOf("视频", "笔记", "录音", "知识包"))
        assertEquals(10, ImportSheetLogic.lockedIds.size)
        assertTrue(ImportSheetLogic.lockedIds.none { it.startsWith("298:") })
    }

    @Test
    fun closedEntriesToastAndDoNotOpenUnreviewedWizards() {
        val plus = ImportSheetLogic.start(ImportEntry.Plus)
        for (label in listOf("PDF", "ISBN", "书名")) {
            val (next, command) = ImportSheetLogic.reduce(plus, ImportEvent.Plus(label))
            assertEquals(ImportFrame.Plus, next.frame)
            assertTrue(command is ImportCommand.ToastClosed)
        }
        val video = ImportSheetLogic.reduce(plus, ImportEvent.Plus("视频链接"))
        assertEquals(ImportFrame.Video, video.first.frame)
        assertNull(video.second)
        val typed = video.first.copy(videoLink = "https://example.com/watch")
        val (held, submit) = ImportSheetLogic.reduce(typed, ImportEvent.Continue)
        assertEquals(typed, held)
        assertNull(submit)
        assertFalse(ImportSheetLogic.continueEnabled(held))
    }

    @Test
    fun photoStatesFollowTheLockedSequence() {
        var state = ImportSheetLogic.start(ImportEntry.Photo)
        assertEquals(ImportSheetLogic.ID_PHOTO_EMPTY, ImportSheetLogic.frameId(state))
        assertTrue(ImportSheetLogic.showShutter(state))
        assertFalse(ImportSheetLogic.continueEnabled(state))
        val capture = ImportSheetLogic.reduce(state, ImportEvent.Shutter)
        assertEquals(state, capture.first)
        assertTrue(capture.second is ImportCommand.Capture)
        state = ImportSheetLogic.reduce(state, ImportEvent.Add).first
        assertEquals(ImportSheetLogic.ID_PHOTO_MENU, ImportSheetLogic.frameId(state))
        assertFalse(ImportSheetLogic.showShutter(state))
        assertNull(ImportSheetLogic.reduce(state, ImportEvent.Shutter).second)
        assertEquals(listOf("相册", "从文件选择"), ImportSheetLogic.sourceRows)
        val album = ImportSheetLogic.reduce(state, ImportEvent.Album)
        assertTrue(album.second is ImportCommand.PickAlbum)
        assertFalse(album.first.menu)
        assertEquals(ImportSheetLogic.AlbumRoute.SystemPhotoPicker, ImportSheetLogic.albumRoute(true))
        assertEquals(ImportSheetLogic.AlbumRoute.DeviceGallery, ImportSheetLogic.albumRoute(false))
        state = ImportSheetLogic.reduce(state, ImportEvent.Picked(ImportSheetLogic.SOURCE_CAMERA)).first
        assertEquals(ImportSheetLogic.ID_PHOTO_READY, ImportSheetLogic.frameId(state))
        assertTrue(ImportSheetLogic.showShutter(state))
        assertTrue(ImportSheetLogic.reduce(state, ImportEvent.Shutter).second is ImportCommand.Capture)
        assertFalse(ImportSheetLogic.reduce(state, ImportEvent.Shutter).first.menu)
        assertTrue(ImportSheetLogic.continueEnabled(state))
        val opened = ImportSheetLogic.reduce(state, ImportEvent.Continue)
        assertFalse(opened.first.presented)
        assertTrue(opened.second is ImportCommand.OpenAiChat)
        val file = ImportSheetLogic.reduce(
            ImportSheetLogic.start(ImportEntry.File),
            ImportEvent.Picked(ImportSheetLogic.SOURCE_FILE),
        ).first
        val fileOpened = ImportSheetLogic.reduce(file, ImportEvent.Continue)
        assertTrue(fileOpened.second is ImportCommand.OpenAiChat)
        assertFalse(fileOpened.first.presented)
    }

    @Test
    fun focusingTheRemainingShotKeepsReadyAndSubmitsThatSource() {
        val ready = ImportSheetLogic.reduce(
            ImportSheetLogic.start(ImportEntry.Photo),
            ImportEvent.Picked(ImportSheetLogic.SOURCE_CAMERA),
        ).first
        val focused = ImportSheetLogic.reduce(ready, ImportEvent.Focus(ImportSheetLogic.SOURCE_FILE)).first
        assertEquals(ImportFrame.PhotoReady, focused.frame)
        assertEquals(ImportSheetLogic.SOURCE_FILE, focused.pickSource)
        val opened = ImportSheetLogic.reduce(focused, ImportEvent.Continue).second
        assertTrue(opened is ImportCommand.OpenAiChat)
        val rejected = ImportSheetLogic.reduce(ready, ImportEvent.Focus("isbn"))
        assertEquals(ready.pickSource, rejected.first.pickSource)
        assertNull(rejected.second)
    }

    @Test
    fun aSuccessfulNoteImportStillOpensMiningAndAFailureStaysOnTheSheet() {
        val note = ImportSheetLogic.reduce(
            ImportSheetLogic.reduce(
                ImportSheetLogic.start(ImportEntry.More),
                ImportEvent.More("笔记"),
            ).first,
            ImportEvent.Note("一段笔记"),
        ).first
        val uploading = ImportSheetLogic.reduce(note, ImportEvent.Continue).first
        assertTrue(uploading.busy)
        val opened = ImportSheetLogic.reduce(uploading, ImportEvent.Finished(true, "job_1", "pack_1", "mat_1"))
        assertFalse(opened.first.presented)
        val mining = opened.second as ImportCommand.OpenMining
        assertEquals("job_1", mining.jobId)
        assertEquals("pack_1", mining.packId)
        assertEquals("mat_1", mining.materialId)
        val failed = ImportSheetLogic.reduce(uploading, ImportEvent.Finished(false))
        assertTrue(failed.second is ImportCommand.Failed)
        assertTrue(failed.first.presented)
    }

    @Test
    fun closingEveryThumbnailReturnsToTheEmptyPhotoFrame() {
        var state = ImportSheetLogic.reduce(
            ImportSheetLogic.start(ImportEntry.Photo),
            ImportEvent.Picked(ImportSheetLogic.SOURCE_CAMERA),
        ).first
        state = ImportSheetLogic.reduce(state, ImportEvent.CloseSlot(SampleSlot.Cover)).first
        assertEquals(ImportFrame.PhotoReady, state.frame)
        state = ImportSheetLogic.reduce(state, ImportEvent.CloseSlot(SampleSlot.Toc)).first
        state = ImportSheetLogic.reduce(state, ImportEvent.CloseSlot(SampleSlot.Page)).first
        assertEquals(ImportFrame.PhotoEmpty, state.frame)
        assertFalse(state.hasPick)
        assertFalse(ImportSheetLogic.continueEnabled(state))
    }

    @Test
    fun noteSubmitsPasteNoteAndRecordingStaysClosed() {
        val note = ImportSheetLogic.reduce(ImportSheetLogic.start(ImportEntry.More), ImportEvent.More("笔记")).first
        assertEquals(ImportSheetLogic.ID_NOTE, ImportSheetLogic.frameId(note))
        assertFalse(ImportSheetLogic.continueEnabled(note))
        val ready = note.copy(note = "  一段笔记  ")
        val submit = ImportSheetLogic.reduce(ready, ImportEvent.Continue)
        assertTrue(submit.second is ImportCommand.Submit)
        assertEquals(ImportSheetLogic.SOURCE_NOTE, (submit.second as ImportCommand.Submit).source)
        val record = ImportSheetLogic.reduce(ImportSheetLogic.start(ImportEntry.More), ImportEvent.More("录音")).first
        assertEquals(ImportSheetLogic.ID_RECORD, ImportSheetLogic.frameId(record))
        val unsaved = ImportSheetLogic.reduce(record, ImportEvent.SaveRecording)
        assertEquals(record, unsaved.first)
        assertNull(unsaved.second)
        assertTrue(ImportSheetLogic.reduce(record, ImportEvent.NewPack).second is ImportCommand.ToastClosed)
        val packs = listOf(KnownPack("pack_real", "量子力学入门"), KnownPack("pack_other", "英语词汇"))
        val withPacks = ImportSheetLogic.withPacks(record, packs)
        assertEquals("pack_real", withPacks.selectedPackId)
        assertEquals("量子力学入门", ImportSheetLogic.recordPackTitle(withPacks))
        val chosen = ImportSheetLogic.reduce(withPacks, ImportEvent.SelectKnown("pack_other")).first
        val saved = ImportSheetLogic.reduce(chosen, ImportEvent.SaveRecording)
        assertFalse(saved.first.presented)
        val opened = saved.second as ImportCommand.OpenRecording
        assertEquals("pack_other", opened.packId)
        assertEquals("英语词汇", opened.title)
        val choose = ImportSheetLogic.reduce(ImportSheetLogic.start(ImportEntry.More), ImportEvent.More("知识包")).first
        assertEquals(ImportSheetLogic.ID_CHOOSE, ImportSheetLogic.frameId(choose))
        assertEquals(listOf("量子力学入门"), ImportSheetLogic.visiblePacks(choose.copy(packQuery = "量子")))
        val rejected = ImportSheetLogic.reduce(stateOf(ImportFrame.PhotoReady), ImportEvent.Picked("isbn"))
        assertTrue(rejected.second is ImportCommand.ToastClosed)
        assertFalse(rejected.first.hasPick)
    }

    @Test
    fun filesShortcutOpensThePickerAndTheSourceMenuClosesWhenPicking() {
        val opened = ImportSheetLogic.start(ImportEntry.File)
        assertTrue(opened.pendingFile)
        assertFalse(opened.menu)
        assertFalse(ImportSheetLogic.showsPhotoPage(opened))
        assertTrue(ImportSheetLogic.holdsFilePicker(opened))
        assertNotEquals(ImportSheetLogic.ID_PHOTO_MENU, ImportSheetLogic.frameId(opened))
        assertNotEquals(ImportSheetLogic.ID_PHOTO_EMPTY, ImportSheetLogic.frameId(opened))
        val launch = ImportSheetLogic.reduce(opened, ImportEvent.File)
        assertTrue(launch.second is ImportCommand.PickFile)
        assertFalse(launch.first.menu)
        assertTrue(ImportSheetLogic.holdsFilePicker(launch.first))
        val picked = ImportSheetLogic.reduce(launch.first, ImportEvent.Picked(ImportSheetLogic.SOURCE_FILE)).first
        assertEquals(ImportFrame.PhotoReady, picked.frame)
        assertFalse(picked.pendingFile)
        assertFalse(picked.menu)
        assertTrue(ImportSheetLogic.showsPhotoPage(picked))
        val cancelled = ImportSheetLogic.reduce(opened, ImportEvent.PickCancelled)
        assertFalse(cancelled.first.presented)
        assertTrue(cancelled.second is ImportCommand.Dismiss)

        val menu = ImportSheetLogic.reduce(ImportSheetLogic.start(ImportEntry.Photo), ImportEvent.Add).first
        assertTrue(menu.menu)
        val fromFile = ImportSheetLogic.reduce(menu, ImportEvent.File)
        assertTrue(fromFile.second is ImportCommand.PickFile)
        assertFalse(fromFile.first.menu)
        val returned = ImportSheetLogic.reduce(fromFile.first, ImportEvent.DismissMenu).first
        assertFalse(returned.menu)
        assertTrue(returned.presented)
        val afterPhoto = ImportSheetLogic.reduce(fromFile.first, ImportEvent.Picked(ImportSheetLogic.SOURCE_CAMERA)).first
        assertFalse(afterPhoto.menu)
        assertEquals(ImportFrame.PhotoReady, afterPhoto.frame)
        val menuCancel = ImportSheetLogic.reduce(menu, ImportEvent.PickCancelled).first
        assertFalse(menuCancel.menu)
        assertTrue(menuCancel.presented)
        assertEquals(ImportFrame.PhotoEmpty, menuCancel.frame)
    }

    @Test
    fun videoLinkFromMoreKeepsItsOwnWording() {
        val more = ImportSheetLogic.reduce(ImportSheetLogic.start(ImportEntry.More), ImportEvent.More("视频")).first
        assertEquals(ImportFrame.Video, more.frame)
        assertEquals("视频", ImportSheetLogic.moreEntries[0])
        assertEquals("视频链接", ImportSheetLogic.plusEntries[2])
    }

    private fun id(entry: ImportEntry) = ImportSheetLogic.frameId(ImportSheetLogic.start(entry))

    private fun stateOf(frame: ImportFrame) = ImportState(presented = true, frame = frame)

    @Test
    fun nonImageFileFromPhotoMenuKeepsOldUploadPathAndImageFileStaysOnPhotoPath() {
        val menu = ImportSheetLogic.start(ImportEntry.Photo)
        // PDF / non-image chosen via 从文件选择: continue submits on the old upload path, not AI chat.
        val pdf = ImportSheetLogic.reduce(menu, ImportEvent.Picked(ImportSheetLogic.SOURCE_FILE, photo = false)).first
        assertEquals(ImportFrame.PhotoReady, pdf.frame)
        assertFalse(pdf.photoChannel)
        val pdfContinue = ImportSheetLogic.reduce(pdf, ImportEvent.Continue)
        assertEquals(ImportCommand.Submit(ImportSheetLogic.SOURCE_FILE), pdfContinue.second)
        assertEquals(ImportFrame.PhotoUploading, pdfContinue.first.frame)
        assertTrue(pdfContinue.first.presented)
        // Upload success still opens mining (old path).
        val done = ImportSheetLogic.reduce(pdfContinue.first, ImportEvent.Finished(true, "job-1", "pack-1", "mat-1"))
        assertTrue(done.second is ImportCommand.OpenMining)

        // Image chosen via 从文件选择 is 选图: photo path into AI chat.
        val image = ImportSheetLogic.reduce(menu, ImportEvent.Picked(ImportSheetLogic.SOURCE_FILE, photo = true)).first
        assertTrue(image.photoChannel)
        assertTrue(ImportSheetLogic.reduce(image, ImportEvent.Continue).second is ImportCommand.OpenAiChat)

        // Camera shots are always the photo channel.
        val camera = ImportSheetLogic.reduce(menu, ImportEvent.Picked(ImportSheetLogic.SOURCE_CAMERA)).first
        assertTrue(ImportSheetLogic.reduce(camera, ImportEvent.Continue).second is ImportCommand.OpenAiChat)

        // After a non-image file, a later camera shot returns to the photo channel.
        val again = ImportSheetLogic.reduce(pdf, ImportEvent.Picked(ImportSheetLogic.SOURCE_CAMERA)).first
        assertTrue(ImportSheetLogic.reduce(again, ImportEvent.Continue).second is ImportCommand.OpenAiChat)
    }
}
