package cn.com.qlutch.app.ui

import android.content.Context

/**
 * 本机未确认的「天数正文已展示」副本。
 * 只用于确认重试和确认到达前；正式记录在服务端。
 * 同时绑定账号键（本次登录 storageKey）和出现时的 UTC 练习日。
 */
internal object RewardDayTextPending {
    private const val file = "qlutch.reward.day.text.pending"

    fun has(context: Context, accountKey: String, practiceDay: String): Boolean {
        if (accountKey.isEmpty() || practiceDay.isEmpty()) return false
        return pendingDay(context, accountKey) == practiceDay
    }

    fun pendingDay(context: Context, accountKey: String): String {
        if (accountKey.isEmpty()) return ""
        val prefs = context.getSharedPreferences(file, Context.MODE_PRIVATE)
        return prefs.getString(key(accountKey), "").orEmpty()
    }

    fun save(context: Context, accountKey: String, practiceDay: String) {
        if (accountKey.isEmpty() || practiceDay.isEmpty()) return
        context.getSharedPreferences(file, Context.MODE_PRIVATE)
            .edit()
            .putString(key(accountKey), practiceDay)
            .apply()
    }

    fun clear(context: Context, accountKey: String, practiceDay: String) {
        if (accountKey.isEmpty()) return
        val prefs = context.getSharedPreferences(file, Context.MODE_PRIVATE)
        if (prefs.getString(key(accountKey), "").orEmpty() != practiceDay) return
        prefs.edit().remove(key(accountKey)).apply()
    }

    private fun key(accountKey: String): String = "pending." + accountKey.hashCode()
}
