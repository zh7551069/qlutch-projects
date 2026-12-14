package cn.com.qlutch.app.flow

/**
 * Five light taps. Times are monotonic milliseconds, not the wall clock.
 * A gap longer than [ADJACENT_MILLIS], or a span longer than [SPAN_MILLIS]
 * from the first tap, keeps only the current tap. A swipe is not a tap:
 * the caller clears the count and does not record that gesture.
 */
internal class EnvironmentTapGate(
    private val adjacentMillis: Long = ADJACENT_MILLIS,
    private val spanMillis: Long = SPAN_MILLIS,
    private val required: Int = REQUIRED,
) {
    private val taps = ArrayList<Long>(required)

    fun lightTap(atMillis: Long): Boolean {
        val previous = taps.lastOrNull()
        val first = taps.firstOrNull()
        if (previous != null && atMillis - previous > adjacentMillis) taps.clear()
        else if (first != null && atMillis - first > spanMillis) taps.clear()
        taps.add(atMillis)
        if (taps.size >= required) {
            taps.clear()
            return true
        }
        return false
    }

    fun reset() {
        taps.clear()
    }

    companion object {
        const val ADJACENT_MILLIS = 500L
        const val SPAN_MILLIS = 3_000L
        const val REQUIRED = 5
    }
}
