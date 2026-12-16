package cn.com.qlutch.app.home

import android.content.Context
import java.time.LocalDate

/**
 * 连续刷题打卡（顶部资源芯片的火焰两态）。
 * 彩色火焰 = 连续 N 天打卡刷题；灰色火焰 = 连续 N 天没有刷题（可见值归 0）。
 * 服务端当前没有连胜字段，数据存本地：每次答题完成（check_in_feedback）记一天，
 * 同一天重复答题不重复累计，断更（最后打卡日早于昨天）归 0。
 */
internal object StreakRules {
    /** 打卡后落库的 (lastDay, count)。同一天重复打卡不加天，接着昨天则 +1，否则重新起 1。 */
    fun next(lastDay: String, count: Int, today: String): Pair<String, Int> = when {
        today == lastDay -> lastDay to count
        isNextDay(lastDay, today) -> today to count + 1
        else -> today to 1
    }

    /** 芯片显示值：保留到昨天为止的连胜；断了归 0。 */
    fun visible(lastDay: String, count: Int, today: String): Int = when {
        lastDay.isEmpty() -> 0
        today == lastDay || isNextDay(lastDay, today) -> count
        else -> 0
    }

    fun isNextDay(prev: String, next: String): Boolean {
        val date = runCatching { LocalDate.parse(prev) }.getOrNull() ?: return false
        return date.plusDays(1).toString() == next
    }

    fun today(): String = LocalDate.now().toString()
}

internal object SavedStreak {
    private const val file = "qlutch.saved.streak"

    fun read(context: Context, accessToken: String): Int {
        if (accessToken.isEmpty()) return 0
        val prefs = context.getSharedPreferences(file, Context.MODE_PRIVATE)
        val k = "streak." + accessToken.hashCode()
        return StreakRules.visible(
            prefs.getString("$k.day", "").orEmpty(),
            prefs.getInt("$k.days", 0),
            StreakRules.today(),
        )
    }

    /** 答题完成（check_in_feedback）时调用：记录今天打卡并累计连胜。 */
    fun mark(context: Context, accessToken: String) {
        if (accessToken.isEmpty()) return
        val prefs = context.getSharedPreferences(file, Context.MODE_PRIVATE)
        val k = "streak." + accessToken.hashCode()
        val (lastDay, count) = StreakRules.next(
            prefs.getString("$k.day", "").orEmpty(),
            prefs.getInt("$k.days", 0),
            StreakRules.today(),
        )
        prefs.edit().putString("$k.day", lastDay).putInt("$k.days", count).apply()
    }
}
