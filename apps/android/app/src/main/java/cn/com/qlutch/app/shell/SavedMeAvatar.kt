package cn.com.qlutch.app.shell

import android.content.Context

/**
 * The zoo face already chosen for a login that has no onboarding avatar.
 * Keyed by the access token. The value is only one of the ten slugs.
 */
internal object SavedMeAvatar {
    private const val file = "qlutch.me.avatar"

    fun read(context: Context, accessToken: String): String? {
        if (accessToken.isEmpty()) return null
        val raw = context.getSharedPreferences(file, Context.MODE_PRIVATE).getString(key(accessToken), null)
        return MeHomeRules.knownAvatarSlug(raw)
    }

    fun remember(context: Context, accessToken: String, slug: String) {
        if (accessToken.isEmpty()) return
        val kept = MeHomeRules.knownAvatarSlug(slug) ?: return
        context.getSharedPreferences(file, Context.MODE_PRIVATE).edit().putString(key(accessToken), kept).apply()
    }

    private fun key(accessToken: String): String = "avatar." + accessToken.hashCode()
}
