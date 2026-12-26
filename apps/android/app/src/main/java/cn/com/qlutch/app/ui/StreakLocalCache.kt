package cn.com.qlutch.app.ui

import android.content.Context

/** Local last-success cache for streak calendar, keyed by account token suffix. */
internal object StreakLocalCache {
    private const val PREF = "qlutch_streak_cache_v1"

    fun save(context: Context, userKey: String, rawJson: String) {
        if (userKey.isBlank() || rawJson.isBlank()) return
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(userKey, rawJson).apply()
    }

    fun load(context: Context, userKey: String): StreakSnapshot? {
        if (userKey.isBlank()) return null
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(userKey, null) ?: return null
        return StreakRemote.parse(raw)
    }

    fun userKeyFromToken(accessToken: String): String = accessToken.takeLast(24).ifBlank { "anon" }
}
