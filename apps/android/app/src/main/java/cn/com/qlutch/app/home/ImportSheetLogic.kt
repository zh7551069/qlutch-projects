package cn.com.qlutch.app.home

/**
 * Locked import sheet for the logged-in homepage. Ten frames, no new API.
 * Real submit stays on the existing A4 sources: camera, file, paste_note.
 */
internal enum class ImportFrame {
    Plus,
    More,
    ChoosePack,
    PhotoEmpty,
    PhotoReady,
    PhotoUploading,
    Record,
    Note,
    Video,
}

internal enum class SampleSlot { Cover, Toc, Page }

internal enum class ImportEntry { Plus, File, Photo, More, PackPlus, Note, Video }

internal data class KnownPack(val id: String, val title: String)

internal data class ImportState(
    val presented: Boolean = false,
    val frame: ImportFrame = ImportFrame.Plus,
    val menu: Boolean = false,
    val slots: Set<SampleSlot> = SampleSlot.entries.toSet(),
    val hasPick: Boolean = false,
    val pickSource: String = "",
    /** False when the photo-menu file pick is a non-image file (PDF etc.); continue then keeps the old upload/mining path. */
    val photoChannel: Boolean = true,
    val note: String = "",
    val videoLink: String = "",
    val packQuery: String = "",
    val selectedPack: String = ImportSheetLogic.samplePacks.first(),
    val busy: Boolean = false,
    val pendingFile: Boolean = false,
    val knownPacks: List<KnownPack> = emptyList(),
    val selectedPackId: String = "",
    val packMenu: Boolean = false,
)

internal sealed class ImportEvent {
    data class Start(val entry: ImportEntry) : ImportEvent()
    data class Plus(val label: String) : ImportEvent()
    data class More(val label: String) : ImportEvent()
    data object Close : ImportEvent()
    data object Dim : ImportEvent()
    data object DismissMenu : ImportEvent()
    data object Add : ImportEvent()
    data object Shutter : ImportEvent()
    data object Album : ImportEvent()
    data object File : ImportEvent()
    data class Picked(val source: String, val photo: Boolean = true) : ImportEvent()
    data class Focus(val source: String) : ImportEvent()
    data class CloseSlot(val slot: SampleSlot) : ImportEvent()
    data object Continue : ImportEvent()
    data class Note(val text: String) : ImportEvent()
    data class Video(val text: String) : ImportEvent()
    data object SaveRecording : ImportEvent()
    data object NewPack : ImportEvent()
    data class SelectPack(val title: String) : ImportEvent()
    data class UsePacks(val packs: List<KnownPack>) : ImportEvent()
    data class SelectKnown(val id: String) : ImportEvent()
    data object TogglePacks : ImportEvent()
    data class Search(val query: String) : ImportEvent()
    data class Finished(
        val ok: Boolean,
        val jobId: String = "",
        val packId: String = "",
        val materialId: String = "",
    ) : ImportEvent()
    data object PickCancelled : ImportEvent()
}

internal sealed class ImportCommand {
    data object Dismiss : ImportCommand()
    data object ToastClosed : ImportCommand()
    data object PickAlbum : ImportCommand()
    data object PickFile : ImportCommand()
    data object Capture : ImportCommand()
    data class Submit(val source: String) : ImportCommand()
    data object Failed : ImportCommand()
    data class OpenRecording(val packId: String, val title: String) : ImportCommand()
    data class OpenMining(val jobId: String, val packId: String, val materialId: String) : ImportCommand()
    data object OpenAiChat : ImportCommand()
}

internal object ImportSheetLogic {
    const val TOAST_CLOSED = "功能尚未开放"
    const val TOAST_FAILED = "上传没有完成"
    const val TITLE_PHOTO = "拍照导入"
    const val CONTINUE = "继续"
    const val PRIVACY = "教材不用于训练模型"
    const val SOURCE_CAMERA = "camera"
    const val SOURCE_FILE = "file"
    const val SOURCE_NOTE = "paste_note"

    val plusEntries = listOf("拍照", "PDF", "视频链接", "ISBN", "书名")
    val moreEntries = listOf("视频", "笔记", "录音", "知识包")

    /** Home plus stays the five entries. The pack page appends 录音 on that same panel. */
    fun plusLabels(includeRecording: Boolean): List<String> =
        if (includeRecording) plusEntries + "录音" else plusEntries

    val sourceRows = listOf("相册", "从文件选择")

    // 相册 opens a gallery: Photo Picker when the device has one, otherwise
    // ACTION_PICK for image content. Not the generic file picker. The photo
    // still submits as SOURCE_CAMERA.
    enum class AlbumRoute { SystemPhotoPicker, DeviceGallery }

    fun albumRoute(photoPickerAvailable: Boolean): AlbumRoute =
        if (photoPickerAvailable) AlbumRoute.SystemPhotoPicker else AlbumRoute.DeviceGallery
    val samplePacks = listOf("量子力学入门", "英语词汇", "金字塔原理")
    val closedPlus = setOf("PDF", "ISBN", "书名")

    const val ID_PLUS = "212:708"
    const val ID_MORE = "223:908"
    const val ID_CHOOSE = "223:978"
    const val ID_PHOTO_EMPTY = "268:932"
    const val ID_PHOTO_MENU = "268:967"
    const val ID_PHOTO_READY = "218:903"
    const val ID_PHOTO_UPLOAD = "268:1002"
    const val ID_RECORD = "223:1048"
    const val ID_NOTE = "223:1118"
    const val ID_VIDEO = "223:1188"

    val lockedIds = listOf(
        ID_PLUS,
        ID_MORE,
        ID_CHOOSE,
        ID_PHOTO_EMPTY,
        ID_PHOTO_MENU,
        ID_PHOTO_READY,
        ID_PHOTO_UPLOAD,
        ID_RECORD,
        ID_NOTE,
        ID_VIDEO,
    )

    fun start(entry: ImportEntry): ImportState {
        val fresh = ImportState(presented = true)
        return when (entry) {
            ImportEntry.Plus, ImportEntry.PackPlus -> fresh.copy(frame = ImportFrame.Plus)
            ImportEntry.Photo -> fresh.copy(frame = ImportFrame.PhotoEmpty)
            ImportEntry.More -> fresh.copy(frame = ImportFrame.More)
            ImportEntry.File -> fresh.copy(frame = ImportFrame.PhotoEmpty, pendingFile = true)
            ImportEntry.Note -> fresh.copy(frame = ImportFrame.Note)
            ImportEntry.Video -> fresh.copy(frame = ImportFrame.Video)
        }
    }

    /** True while 文件 is waiting on the system file picker, before a file is chosen. */
    fun holdsFilePicker(state: ImportState): Boolean = state.presented && state.pendingFile && !state.hasPick

    fun showsPhotoPage(state: ImportState): Boolean {
        if (holdsFilePicker(state)) return false
        return state.frame == ImportFrame.PhotoEmpty ||
            state.frame == ImportFrame.PhotoReady ||
            state.frame == ImportFrame.PhotoUploading
    }

    fun frameId(state: ImportState): String = when {
        !state.presented -> ""
        holdsFilePicker(state) -> ""
        state.frame == ImportFrame.PhotoEmpty && state.menu -> ID_PHOTO_MENU
        state.frame == ImportFrame.PhotoReady && state.menu -> ID_PHOTO_MENU
        else -> when (state.frame) {
            ImportFrame.Plus -> ID_PLUS
            ImportFrame.More -> ID_MORE
            ImportFrame.ChoosePack -> ID_CHOOSE
            ImportFrame.PhotoEmpty -> ID_PHOTO_EMPTY
            ImportFrame.PhotoReady -> ID_PHOTO_READY
            ImportFrame.PhotoUploading -> ID_PHOTO_UPLOAD
            ImportFrame.Record -> ID_RECORD
            ImportFrame.Note -> ID_NOTE
            ImportFrame.Video -> ID_VIDEO
        }
    }

    fun continueEnabled(state: ImportState): Boolean = when (state.frame) {
        ImportFrame.PhotoReady -> state.hasPick && state.slots.isNotEmpty() && !state.busy && !state.menu
        ImportFrame.Note -> state.note.isNotBlank() && !state.busy
        else -> false
    }

    fun showShutter(state: ImportState): Boolean {
        if (state.busy || state.menu || holdsFilePicker(state)) return false
        return state.frame == ImportFrame.PhotoEmpty || state.frame == ImportFrame.PhotoReady
    }

    fun withPacks(state: ImportState, packs: List<KnownPack>): ImportState {
        val selected = when {
            state.selectedPackId.isNotBlank() && packs.any { it.id == state.selectedPackId } -> state.selectedPackId
            else -> packs.firstOrNull()?.id.orEmpty()
        }
        return state.copy(knownPacks = packs, selectedPackId = selected, packMenu = false)
    }

    fun recordPackTitle(state: ImportState): String {
        val pack = state.knownPacks.firstOrNull { it.id == state.selectedPackId }
        if (pack == null) return "选择知识包"
        return pack.title.ifBlank { "未命名知识包" }
    }

    fun visiblePacks(state: ImportState): List<String> {
        val query = state.packQuery.trim()
        if (query.isEmpty()) return samplePacks
        return samplePacks.filter { it.contains(query) }
    }

    fun reduce(state: ImportState, event: ImportEvent): Pair<ImportState, ImportCommand?> {
        if (!state.presented && event !is ImportEvent.Start) return state to null
        return when (event) {
            is ImportEvent.Start -> start(event.entry) to null
            is ImportEvent.Plus -> onPlus(state, event.label)
            is ImportEvent.More -> onMore(state, event.label)
            ImportEvent.Close, ImportEvent.Dim -> state.copy(presented = false, busy = false, menu = false) to ImportCommand.Dismiss
            ImportEvent.DismissMenu -> state.copy(menu = false) to null
            ImportEvent.Add -> {
                if (state.busy || (state.frame != ImportFrame.PhotoEmpty && state.frame != ImportFrame.PhotoReady)) {
                    state to null
                } else {
                    state.copy(menu = true) to null
                }
            }
            ImportEvent.Shutter -> {
                if (state.busy || state.menu || (state.frame != ImportFrame.PhotoEmpty && state.frame != ImportFrame.PhotoReady)) {
                    state to null
                } else {
                    state to ImportCommand.Capture
                }
            }
            ImportEvent.Album -> if (state.menu) state.copy(menu = false) to ImportCommand.PickAlbum else state to null
            ImportEvent.File -> if (state.menu || state.pendingFile) state.copy(menu = false) to ImportCommand.PickFile else state to null
            ImportEvent.PickCancelled -> onPickCancelled(state)
            is ImportEvent.Picked -> onPicked(state, event.source, event.photo)
            is ImportEvent.Focus -> onFocus(state, event.source)
            is ImportEvent.CloseSlot -> onCloseSlot(state, event.slot)
            ImportEvent.Continue -> onContinue(state)
            is ImportEvent.Note -> state.copy(note = event.text) to null
            is ImportEvent.Video -> state.copy(videoLink = event.text) to null
            ImportEvent.SaveRecording -> onSaveRecording(state)
            ImportEvent.NewPack -> state to ImportCommand.ToastClosed
            is ImportEvent.UsePacks -> withPacks(state, event.packs) to null
            is ImportEvent.SelectKnown -> {
                if (state.knownPacks.none { it.id == event.id }) state to null
                else state.copy(selectedPackId = event.id, packMenu = false) to null
            }
            ImportEvent.TogglePacks -> if (state.frame == ImportFrame.Record) state.copy(packMenu = !state.packMenu) to null else state to null
            is ImportEvent.SelectPack -> {
                if (event.title in samplePacks) state.copy(selectedPack = event.title) to null else state to null
            }
            is ImportEvent.Search -> state.copy(packQuery = event.query) to null
            is ImportEvent.Finished -> onFinished(state, event)
        }
    }

    private fun onPlus(state: ImportState, label: String): Pair<ImportState, ImportCommand?> = when (label) {
        "拍照" -> state.copy(frame = ImportFrame.PhotoEmpty, menu = false) to null
        "视频链接" -> state.copy(frame = ImportFrame.Video, menu = false) to null
        in closedPlus -> state to ImportCommand.ToastClosed
        else -> state to null
    }

    private fun onMore(state: ImportState, label: String): Pair<ImportState, ImportCommand?> = when (label) {
        "视频" -> state.copy(frame = ImportFrame.Video, menu = false) to null
        "笔记" -> state.copy(frame = ImportFrame.Note, menu = false) to null
        "录音" -> {
            val id = if (state.selectedPackId.isNotBlank() && state.knownPacks.any { it.id == state.selectedPackId }) {
                state.selectedPackId
            } else {
                state.knownPacks.firstOrNull()?.id.orEmpty()
            }
            state.copy(frame = ImportFrame.Record, menu = false, selectedPackId = id, packMenu = false) to null
        }
        "知识包" -> state.copy(frame = ImportFrame.ChoosePack, menu = false) to null
        else -> state to null
    }

    private fun onFocus(state: ImportState, source: String): Pair<ImportState, ImportCommand?> {
        if (state.busy || !state.hasPick) return state to null
        if (state.frame != ImportFrame.PhotoReady && state.frame != ImportFrame.PhotoUploading) return state to null
        if (source != SOURCE_CAMERA && source != SOURCE_FILE) return state to null
        return state.copy(pickSource = source) to null
    }

    private fun onPicked(state: ImportState, source: String, photo: Boolean): Pair<ImportState, ImportCommand?> {
        if (source != SOURCE_CAMERA && source != SOURCE_FILE) return state to ImportCommand.ToastClosed
        return state.copy(
            frame = ImportFrame.PhotoReady,
            menu = false,
            pendingFile = false,
            hasPick = true,
            pickSource = source,
            photoChannel = source == SOURCE_CAMERA || photo,
            slots = SampleSlot.entries.toSet(),
            busy = false,
        ) to null
    }

    private fun onPickCancelled(state: ImportState): Pair<ImportState, ImportCommand?> {
        if (state.pendingFile && !state.hasPick) {
            return state.copy(presented = false, pendingFile = false, menu = false, busy = false) to ImportCommand.Dismiss
        }
        return state.copy(menu = false) to null
    }

    private fun onCloseSlot(state: ImportState, slot: SampleSlot): Pair<ImportState, ImportCommand?> {
        if (state.frame != ImportFrame.PhotoReady && state.frame != ImportFrame.PhotoUploading) return state to null
        if (state.busy) return state to null
        val next = state.slots - slot
        return if (next.isEmpty()) {
            state.copy(
                frame = ImportFrame.PhotoEmpty,
                menu = false,
                slots = SampleSlot.entries.toSet(),
                hasPick = false,
                pickSource = "",
            ) to null
        } else {
            state.copy(slots = next) to null
        }
    }

    private fun onSaveRecording(state: ImportState): Pair<ImportState, ImportCommand?> {
        val pack = state.knownPacks.firstOrNull { it.id == state.selectedPackId && it.id.isNotBlank() } ?: return state to null
        val title = pack.title.ifBlank { "未命名知识包" }
        return state.copy(presented = false, packMenu = false, menu = false, busy = false) to ImportCommand.OpenRecording(pack.id, title)
    }

    private fun onContinue(state: ImportState): Pair<ImportState, ImportCommand?> {
        if (state.busy || state.menu) return state to null
        return when (state.frame) {
            ImportFrame.PhotoReady -> {
                if (!state.hasPick || state.slots.isEmpty()) return state to null
                if (state.pickSource != SOURCE_CAMERA && state.pickSource != SOURCE_FILE) {
                    return state to ImportCommand.ToastClosed
                }
                if (!state.photoChannel && state.pickSource == SOURCE_FILE) {
                    // Non-image file from the photo menu: old upload + mining path, never AI chat.
                    return state.copy(frame = ImportFrame.PhotoUploading, busy = true, menu = false) to ImportCommand.Submit(SOURCE_FILE)
                }
                state.copy(presented = false, busy = false, menu = false) to ImportCommand.OpenAiChat
            }
            ImportFrame.Note -> {
                if (state.note.isBlank()) return state to null
                state.copy(busy = true) to ImportCommand.Submit(SOURCE_NOTE)
            }
            ImportFrame.Video -> state to null
            else -> state to null
        }
    }

    private fun onFinished(state: ImportState, event: ImportEvent.Finished): Pair<ImportState, ImportCommand?> {
        if (event.ok && event.jobId.isNotEmpty()) {
            return state.copy(presented = false, busy = false, menu = false) to ImportCommand.OpenMining(
                event.jobId,
                event.packId,
                event.materialId,
            )
        }
        if (event.ok) return state.copy(presented = false, busy = false, menu = false) to ImportCommand.Dismiss
        val frame = if (state.frame == ImportFrame.PhotoUploading) ImportFrame.PhotoReady else state.frame
        return state.copy(frame = frame, busy = false) to ImportCommand.Failed
    }
}
