package cn.com.qlutch.app.home

import cn.com.qlutch.app.flow.FlowLogic
import dev.qlutch.contract.QlutchClient
import dev.qlutch.contract.RecordingNotesRequest
import dev.qlutch.contract.RecordingSourceValues
import dev.qlutch.contract.RecordingUploadUrlRequest
import java.io.File
import java.net.HttpURLConnection
import java.net.URI

internal sealed class RecordRemote {
    data class Accepted(val jobId: String) : RecordRemote()
    data object Failed : RecordRemote()
}

internal data class RecordJobSnapshot(
    val status: String = "",
    val notesReady: Boolean = false,
    val failureCode: String = "",
    val transport: Boolean = false,
)

/**
 * Recording upload and the notes job. Import paths are not called.
 * A transport or HTTP failure is not the content-insufficient code.
 */
internal object RecordRemoteClient {
    fun submit(baseUrl: String, bearer: String, packId: String, file: File): RecordRemote {
        if (bearer.isBlank() || packId.isBlank() || !file.isFile) return RecordRemote.Failed
        val bytes = try {
            file.readBytes()
        } catch (_: Exception) {
            return RecordRemote.Failed
        }
        if (bytes.isEmpty()) return RecordRemote.Failed
        return try {
            val api = QlutchClient(baseUrl)
            val upload = api.createKnowledgeRecordingUploadUrl(
                RecordingUploadUrlRequest(
                    packId,
                    RecordingSourceValues.RecordingSourceRecording,
                    RecordPageLogic.CONTENT_TYPE,
                    bytes.size.toLong(),
                    file.name,
                ),
                bearer = cn.com.qlutch.app.AuthSession.bearerFor(bearer),
            )
            if (upload.statusCode !in 200..299 || upload.body.upload_url.isBlank()) return RecordRemote.Failed
            if (!put(upload.body.upload_url, upload.body.upload_method, upload.body.upload_headers, bytes)) {
                return RecordRemote.Failed
            }
            val notes = api.createKnowledgeRecordingNotes(
                FlowLogic.newIdempotencyKey(),
                RecordingNotesRequest(upload.body.pack_id, upload.body.material_id),
                bearer = cn.com.qlutch.app.AuthSession.bearerFor(bearer),
            )
            val jobId = notes.body.job_id
            if (notes.statusCode != 202 || jobId.isBlank()) RecordRemote.Failed else RecordRemote.Accepted(jobId)
        } catch (_: Exception) {
            RecordRemote.Failed
        }
    }

    fun poll(baseUrl: String, bearer: String, jobId: String): RecordJobSnapshot {
        if (bearer.isBlank() || jobId.isBlank()) return RecordJobSnapshot(transport = true)
        return try {
            val job = QlutchClient(baseUrl).getKnowledgeRecordingJob(jobId, bearer = cn.com.qlutch.app.AuthSession.bearerFor(bearer))
            if (job.statusCode !in 200..299) return RecordJobSnapshot()
            RecordJobSnapshot(
                status = job.body.status,
                notesReady = job.body.notes_ready,
                failureCode = job.body.failure_code.orEmpty(),
            )
        } catch (_: Exception) {
            RecordJobSnapshot(transport = true)
        }
    }

    private fun put(url: String, method: String, headers: Map<String, String>, bytes: ByteArray): Boolean {
        val connection = URI(url).toURL().openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = method.ifBlank { "PUT" }
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            for ((name, value) in headers) {
                if (value.isNotEmpty()) connection.setRequestProperty(name, value)
            }
            connection.doOutput = true
            connection.outputStream.use { it.write(bytes) }
            connection.responseCode in 200..299
        } catch (_: Exception) {
            false
        } finally {
            connection.disconnect()
        }
    }
}
