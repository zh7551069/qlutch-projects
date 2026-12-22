package cn.com.qlutch.app.home

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

internal object PracticeSound {
    private var pool: SoundPool? = null
    private val ids = mutableMapOf<String, Int>()
    private var loaded = false
    private var lastStream = 0

    fun ensure(context: Context) {
        if (loaded) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val created = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attrs).build()
        listOf("correct", "combo", "wrong", "success", "multi_partial", "hint_reveal").forEach { name ->
            runCatching {
                context.assets.openFd("practice/audios/$name.wav").use { fd ->
                    ids[name] = created.load(fd, 1)
                }
            }
        }
        pool = created
        loaded = true
    }

    fun play(context: Context, name: String) {
        ensure(context)
        val id = ids[name] ?: return
        val soundPool = pool ?: return
        // 新反馈音立刻打断上一条，连续点选时不会叠音。
        if (lastStream != 0) runCatching { soundPool.stop(lastStream) }
        lastStream = runCatching { soundPool.play(id, 1f, 1f, 1, 0, 1f) }.getOrDefault(0)
    }

    fun vibrateWrong(context: Context) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= 31) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (Build.VERSION.SDK_INT >= 26) {
                vibrator.vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(40)
            }
        }
    }
}
