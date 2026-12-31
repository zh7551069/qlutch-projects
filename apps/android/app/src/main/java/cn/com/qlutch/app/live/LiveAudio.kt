package cn.com.qlutch.app.live

import android.content.Context
import android.media.MediaPlayer

/**
 * Dual-track Live BGM (P38):
 * - waiting (lobby): challenge-wait-loop
 * - answering (in-race): race-quiz-loop
 * Music toggle stops BGM only. Missing assets must not crash.
 */
internal object LiveAudio {
    @Volatile private var player: MediaPlayer? = null
    @Volatile private var appContext: Context? = null
    @Volatile private var currentTrack: String? = null

    fun ensureLoaded(context: Context? = null) {
        if (context != null) appContext = context.applicationContext
    }

    fun playLoop(answering: Boolean) {
        val ctx = appContext ?: return
        val asset = if (answering) "live/race-quiz-loop.m4a" else "live/challenge-wait-loop.m4a"
        val fallback = if (answering) "live/race-quiz-loop.wav" else "live/challenge-wait-loop.wav"
        if (player?.isPlaying == true && currentTrack == asset) return
        runCatching {
            stop()
            val afd = runCatching { ctx.assets.openFd(asset) }.getOrNull()
                ?: runCatching { ctx.assets.openFd(fallback) }.getOrNull()
                ?: runCatching {
                    // last resort: if wait track missing, do not pretend two tracks exist
                    if (!answering) null else ctx.assets.openFd("live/race-quiz-loop.m4a")
                }.getOrNull()
                ?: return
            val mp = MediaPlayer()
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            mp.isLooping = true
            mp.prepare()
            mp.start()
            player = mp
            currentTrack = asset
        }
    }

    fun stop() {
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
        currentTrack = null
    }
}
