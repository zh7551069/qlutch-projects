package cn.com.qlutch.app.home

import java.io.File

/** Private-sandbox drafts. One line per draft, fields split by a unit separator. */
internal object RecordDrafts {
    private const val SEP = "\u001f"
    private const val FILE = "drafts.txt"

    fun encode(items: List<RecordDraft>): String {
        return items.joinToString("\n") { item ->
            listOf(
                item.id,
                item.packId,
                item.path,
                item.elapsedSec.toString(),
                item.phase,
                item.materialId,
                item.jobId,
                item.failureCode,
                if (item.filePresent) "1" else "0",
            ).joinToString(SEP)
        }
    }

    fun decode(text: String): List<RecordDraft> {
        if (text.isBlank()) return emptyList()
        return text.lineSequence().mapNotNull { line ->
            val parts = line.split(SEP)
            if (parts.size != 9 || parts[0].isBlank() || parts[1].isBlank()) return@mapNotNull null
            RecordDraft(
                id = parts[0],
                packId = parts[1],
                path = parts[2],
                elapsedSec = parts[3].toIntOrNull() ?: 0,
                phase = parts[4],
                materialId = parts[5],
                jobId = parts[6],
                failureCode = parts[7],
                filePresent = parts[8] == "1",
            )
        }.toList()
    }

    fun load(dir: File, packId: String): RecordDraft? {
        val file = File(dir, FILE)
        if (!file.isFile) return null
        val match = decode(file.readText()).lastOrNull { it.packId == packId } ?: return null
        if (match.path.isBlank()) return match
        val audio = File(match.path)
        val present = audio.isFile && audio.length() > 0
        return match.copy(filePresent = present && match.filePresent)
    }

    fun save(dir: File, draft: RecordDraft) {
        if (!dir.exists() && !dir.mkdirs()) return
        val file = File(dir, FILE)
        val kept = decode(if (file.isFile) file.readText() else "").filter { it.id != draft.id && it.packId != draft.packId }
        file.writeText(encode(kept + draft))
    }
}
