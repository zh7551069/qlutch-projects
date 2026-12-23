package cn.com.qlutch.app.home

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool

/** 开蛋音效：系统静音不播；减少动态效果时仍播。egg-tap 保留但不在现行跨档规则下播放。 */
internal object EggSound {
    private var pool: SoundPool? = null
    private val ids = mutableMapOf<String, Int>()
    private var loaded = false
    private var lastStream = 0
    private var retreatStream = 0

    private val names = listOf(
        "egg-enter",
        "egg-tap",
        "egg-crack-1-light",
        "egg-crack-2-heavy",
        "egg-crack-3-heaviest",
        "egg-ring-retreat",
        "egg-stepback-3to2",
        "egg-stepback-2to1",
        "egg-stepback-1to0",
        "egg-break-100",
        "egg-reveal",
        "egg-collect",
        "ui-tap",
        "ui-switch",
    )

    fun ensure(context: Context) {
        if (loaded) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val created = SoundPool.Builder().setMaxStreams(6).setAudioAttributes(attrs).build()
        names.forEach { name ->
            runCatching {
                context.assets.openFd("practice/audios/egg/$name.wav").use { fd ->
                    ids[name] = created.load(fd, 1)
                }
            }
        }
        pool = created
        loaded = true
    }

    private fun muted(context: Context): Boolean {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        return am.ringerMode != AudioManager.RINGER_MODE_NORMAL || am.getStreamVolume(AudioManager.STREAM_MUSIC) <= 0
    }

    fun play(context: Context, name: String) {
        if (muted(context)) return
        ensure(context)
        val id = ids[name] ?: return
        val soundPool = pool ?: return
        if (lastStream != 0 && name != "egg-ring-retreat") runCatching { soundPool.stop(lastStream) }
        val stream = runCatching { soundPool.play(id, 1f, 1f, 1, 0, 1f) }.getOrDefault(0)
        if (name == "egg-ring-retreat") {
            retreatStream = stream
        } else {
            lastStream = stream
        }
    }

    fun stopRetreat(context: Context) {
        ensure(context)
        val soundPool = pool ?: return
        if (retreatStream != 0) {
            runCatching { soundPool.stop(retreatStream) }
            retreatStream = 0
        }
    }
}
