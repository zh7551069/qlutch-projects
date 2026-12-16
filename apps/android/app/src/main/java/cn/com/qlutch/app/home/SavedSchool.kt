package cn.com.qlutch.app.home

import android.content.Context
import cn.com.qlutch.app.shell.MeHomeRules

/**
 * The school a learner picked in 我的 → 编辑资料 → 学校.
 * The list is the existing settings catalog. A name outside that list is ignored,
 * so the home modules stay hidden until a real selection is stored.
 */
internal object SavedSchoolRules {
    fun keep(name: String): String {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return ""
        return MeHomeRules.schools.firstOrNull { it.name == trimmed }?.name.orEmpty()
    }
}

internal object SavedSchool {
    private const val file = "qlutch.saved.school"

    fun read(context: Context, accessToken: String): String {
        if (accessToken.isEmpty()) return ""
        val raw = context.getSharedPreferences(file, Context.MODE_PRIVATE).getString(key(accessToken), "").orEmpty()
        return SavedSchoolRules.keep(raw)
    }

    fun write(context: Context, accessToken: String, name: String) {
        if (accessToken.isEmpty()) return
        val kept = SavedSchoolRules.keep(name)
        val editor = context.getSharedPreferences(file, Context.MODE_PRIVATE).edit()
        if (kept.isEmpty()) editor.remove(key(accessToken)) else editor.putString(key(accessToken), kept)
        editor.apply()
    }

    fun clear(context: Context, accessToken: String) {
        if (accessToken.isEmpty()) return
        context.getSharedPreferences(file, Context.MODE_PRIVATE).edit().remove(key(accessToken)).apply()
    }

    private fun key(accessToken: String): String = "school." + accessToken.hashCode()
}
