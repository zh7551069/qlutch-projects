package cn.com.qlutch.app.live

import android.content.Context
import android.media.MediaPlayer

/** BGM for live racing. Missing asset must not crash (P38). */
internal object LiveAudio {
    @Volatile private var player: MediaPlayer? = null
    @Volatile private var appContext: Context? = null

    fun ensureLoaded(context: Context? = null) {
        if (context != null) appContext = context.applicationContext
    }

    fun playLoop(answering: Boolean) {
        val ctx = appContext ?: return
        runCatching {
            stop()
            val afd = runCatching { ctx.assets.openFd("live/race-quiz-loop.m4a") }.getOrNull()
                ?: runCatching { ctx.assets.openFd("live/race-quiz-loop.wav") }.getOrNull()
                ?: return
            val mp = MediaPlayer()
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            mp.isLooping = true
            mp.prepare()
            mp.start()
            player = mp
            // answering flag reserved for dual-track when wait BGM is packaged
            if (!answering) {
                // same track until dedicated wait loop ships
            }
        }
    }

    fun stop() {
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
    }
}
