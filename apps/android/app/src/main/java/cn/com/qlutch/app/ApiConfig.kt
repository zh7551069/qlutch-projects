package cn.com.qlutch.app

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

/**
 * Runtime API root. The address comes from the shared `environments.json`
 * asset. The saved choice is only `test` or `prod`.
 */
object ApiConfig {
    const val PREF = "qlutch.environment"
    const val KEY = "environment"
    const val TEST = "test"
    const val PROD = "prod"
    private const val ASSET = "environments.json"

    @Volatile private var appContext: Context? = null
    @Volatile private var cached: Parsed? = null

    fun install(context: Context) {
        appContext = context.applicationContext
        // 入口处顺带读取落盘的登录会话（AuthSession）。
        AuthSession.install(context.applicationContext)
    }

    val environment: String
        get() {
            val stored = preferences().getString(KEY, null)
            if (stored == TEST || stored == PROD) return stored
            return parsed().defaultEnvironment
        }

    val BASE_URL: String
        get() = parsed().url(environment)

    fun label(id: String): String = parsed().label(id)

    fun select(id: String) {
        if (id != TEST && id != PROD) return
        preferences().edit().putString(KEY, id).commit()
    }

    private fun preferences(): SharedPreferences {
        val context = appContext ?: error("ApiConfig.install was not called")
        return context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
    }

    private fun parsed(): Parsed {
        cached?.let { return it }
        val context = appContext ?: error("ApiConfig.install was not called")
        val text = context.assets.open(ASSET).bufferedReader().use { it.readText() }
        val value = Parsed.read(text)
        cached = value
        return value
    }

    private data class Parsed(
        val defaultEnvironment: String,
        val entries: Map<String, Entry>,
    ) {
        data class Entry(val label: String, val apiBaseUrl: String)

        fun url(id: String): String {
            return entries[id]?.apiBaseUrl ?: error("environments.json has no apiBaseUrl for $id")
        }

        fun label(id: String): String = entries[id]?.label ?: id

        companion object {
            fun read(text: String): Parsed {
                val root = JSONObject(text)
                val defaultEnvironment = root.getString("defaultEnvironment")
                val environments = root.getJSONObject("environments")
                val entries = linkedMapOf<String, Entry>()
                for (key in listOf(TEST, PROD)) {
                    val item = environments.getJSONObject(key)
                    entries[key] = Entry(item.getString("label"), item.getString("apiBaseUrl"))
                }
                if (entries[defaultEnvironment] == null) error("environments.json defaultEnvironment is missing")
                return Parsed(defaultEnvironment, entries)
            }
        }
    }
}
