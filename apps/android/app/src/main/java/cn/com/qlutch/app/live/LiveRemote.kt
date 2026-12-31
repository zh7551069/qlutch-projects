package cn.com.qlutch.app.live

import cn.com.qlutch.app.ApiConfig
import cn.com.qlutch.app.AuthSession
import cn.com.qlutch.app.parseApiProblem
import cn.com.qlutch.app.wireRequest
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URI
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import org.json.JSONObject

internal object LiveRemote {
    fun create(accessToken: String, packId: String? = null): LiveCall {
        val body = JSONObject()
        if (!packId.isNullOrBlank()) body.put("pack_id", packId)
        return post("/v1/live/rooms", accessToken, body.toString(), UUID.randomUUID().toString())
    }

    fun join(accessToken: String, code: String): LiveCall {
        val body = JSONObject().put("code", code.trim().uppercase())
        return post("/v1/live/rooms/join", accessToken, body.toString(), UUID.randomUUID().toString())
    }

    fun get(accessToken: String, roomId: String): LiveCall = getCall("/v1/live/rooms/$roomId", accessToken)

    fun patch(accessToken: String, roomId: String, json: JSONObject): LiveCall =
        request("PATCH", "/v1/live/rooms/$roomId", accessToken, json.toString())

    fun start(accessToken: String, roomId: String): LiveCall =
        post("/v1/live/rooms/$roomId/start", accessToken, "{}", UUID.randomUUID().toString())

    fun answer(accessToken: String, roomId: String, choice: Int): LiveCall {
        val body = JSONObject().put("choice", choice)
        return post("/v1/live/rooms/$roomId/answer", accessToken, body.toString(), UUID.randomUUID().toString())
    }

    fun advance(accessToken: String, roomId: String): LiveCall =
        post("/v1/live/rooms/$roomId/advance", accessToken, "{}", UUID.randomUUID().toString())

    fun power(accessToken: String, roomId: String, kind: String, targetUserId: String? = null): LiveCall {
        val body = JSONObject().put("kind", kind)
        if (!targetUserId.isNullOrBlank()) body.put("target_user_id", targetUserId)
        return post("/v1/live/rooms/$roomId/power", accessToken, body.toString(), UUID.randomUUID().toString())
    }

    fun bet(accessToken: String, roomId: String, amount: Int, predictCorrect: Boolean): LiveCall {
        val body = JSONObject().put("amount", amount).put("predict_correct", predictCorrect)
        return post("/v1/live/rooms/$roomId/bet", accessToken, body.toString(), UUID.randomUUID().toString())
    }

    fun postMessage(accessToken: String, roomId: String, text: String): LiveCall =
        post("/v1/live/rooms/$roomId/messages", accessToken, JSONObject().put("text", text).toString(), "live-msg-$roomId-${System.nanoTime()}")

    fun postReaction(accessToken: String, roomId: String, emoji: String): LiveCall =
        post("/v1/live/rooms/$roomId/reactions", accessToken, JSONObject().put("emoji", emoji).toString(), "live-rx-$roomId-${System.nanoTime()}")

    fun leave(accessToken: String, roomId: String): LiveCall =
        post("/v1/live/rooms/$roomId/leave", accessToken, "{}", UUID.randomUUID().toString())

    fun round2(accessToken: String, roomId: String): LiveCall =
        post("/v1/live/rooms/$roomId/round2", accessToken, "{}", UUID.randomUUID().toString())

    fun returnLobby(accessToken: String, roomId: String): LiveCall =
        post("/v1/live/rooms/$roomId/return-lobby", accessToken, "{}", UUID.randomUUID().toString())

    fun openEvents(accessToken: String, roomId: String, onRoom: (LiveRoom) -> Unit, running: AtomicBoolean): Thread {
        val thread = Thread {
            while (running.get()) {
                val ok = runCatching { streamOnce(accessToken, roomId, onRoom, running) }.getOrDefault(false)
                if (!running.get()) break
                if (!ok) {
                    // fallback poll
                    val call = get(accessToken, roomId)
                    call.room?.let(onRoom)
                    try { Thread.sleep(1500) } catch (_: InterruptedException) { break }
                }
            }
        }
        thread.isDaemon = true
        thread.start()
        return thread
    }

    private fun streamOnce(accessToken: String, roomId: String, onRoom: (LiveRoom) -> Unit, running: AtomicBoolean): Boolean {
        val bearer = AuthSession.bearerFor(accessToken)
        val connection = (URI(ApiConfig.BASE_URL.trimEnd('/') + "/v1/live/rooms/$roomId/events").toURL().openConnection() as HttpURLConnection)
        try {
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "text/event-stream")
            if (bearer.isNotEmpty()) connection.setRequestProperty("Authorization", "Bearer $bearer")
            connection.connectTimeout = 8000
            connection.readTimeout = 0
            if (connection.responseCode !in 200..299) return false
            BufferedReader(InputStreamReader(connection.inputStream)).use { reader ->
                val buf = StringBuilder()
                while (running.get()) {
                    val line = reader.readLine() ?: break
                    if (line.startsWith("data:")) {
                        buf.append(line.removePrefix("data:").trim())
                    } else if (line.isEmpty() && buf.isNotEmpty()) {
                        val raw = buf.toString()
                        buf.clear()
                        val root = runCatching { JSONObject(raw) }.getOrNull()
                        val roomObj = root?.optJSONObject("room")
                        if (roomObj != null) {
                            parseLiveRoom(JSONObject().put("room", roomObj).toString())?.let(onRoom)
                        }
                    }
                }
            }
            return true
        } finally {
            connection.disconnect()
        }
    }

    private fun post(path: String, token: String, body: String, idem: String): LiveCall =
        request("POST", path, token, body, idem)

    private fun getCall(path: String, token: String): LiveCall = request("GET", path, token, null)

    private fun request(method: String, path: String, token: String, body: String?, idem: String = ""): LiveCall {
        val raw = wireRequest(ApiConfig.BASE_URL, method, path, token, body, idem) ?: return LiveCall(0, "", message = LiveRules.NETWORK)
        if (raw.status in 200..299) {
            return LiveCall(raw.status, raw.text, room = parseLiveRoom(raw.text))
        }
        val problem = parseApiProblem(raw.status, raw.text)
        return LiveCall(raw.status, raw.text, code = problem.code, message = problem.displayMessage)
    }
}
