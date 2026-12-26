package cc.chenhe.weargallery.watchface

import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

/** A null start keeps the original target-only countdown with elapsed time after the target. */
internal class Countdown(private val start: Int?, private val end: Int) {
    companion object {
        private val timePattern = Regex("""([0-9]{1,2}):([0-9]{2})""")

        fun parseTime(value: String): Int? {
            val match = timePattern.matchEntire(value.trim()) ?: return null
            val hour = match.groupValues[1].toInt()
            val minute = match.groupValues[2].toInt()
            return if (hour < 24 && minute < 60) hour * 60 + minute else null
        }

        fun clockText(minutes: Int) =
            String.format(Locale.US, "%02d:%02d", minutes / 60, minutes % 60)
    }

    // Analog mode can redraw at 20 Hz. Recompute at most once a second per element.
    private var previousSecond = Long.MIN_VALUE
    private var previousZone = ""
    private var previousAmbient = false
    private var previousText = ""

    fun text(now: Calendar, ambient: Boolean): String {
        val second = now.timeInMillis / 1000
        val zone = now.timeZone.id
        if (second == previousSecond && zone == previousZone && ambient == previousAmbient) {
            return previousText
        }
        val delta = remainingMillis(now)
        // Round remaining time up, so zero appears only when the timer has actually ended.
        val unit = if (ambient) 60_000L else 1000L
        val amount = if (delta > 0) (delta + unit - 1) / unit else abs(delta) / unit
        val prefix = if (delta < 0) "+" else ""
        previousText = prefix + if (ambient) {
            String.format(Locale.US, "%d:%02d", amount / 60, amount % 60)
        } else {
            String.format(Locale.US, "%d:%02d:%02d", amount / 3600, amount / 60 % 60, amount % 60)
        }
        previousSecond = second
        previousZone = zone
        previousAmbient = ambient
        return previousText
    }

    private fun remainingMillis(now: Calendar): Long {
        val instant = now.timeInMillis
        if (start == null) {
            // Midnight is the end of this day, not a target already passed all day long.
            return boundary(now, end, if (end == 0) 1 else 0) - instant
        }

        // Anchor the window to the most recent local start. A window crossing midnight
        // continues until its end, including on 23- and 25-hour local days.
        val todayStart = boundary(now, start, 0)
        val day = if (instant < todayStart) -1 else 0
        val endDay = if (end <= start) day + 1 else day
        val finish = boundary(now, end, endDay)
        return (finish - instant).coerceAtLeast(0)
    }

    private fun boundary(now: Calendar, minute: Int, dayOffset: Int): Long {
        val target = now.clone() as Calendar
        target.isLenient = true
        target.set(Calendar.HOUR_OF_DAY, 12)
        target.add(Calendar.DAY_OF_MONTH, dayOffset)
        target.set(Calendar.HOUR_OF_DAY, minute / 60)
        target.set(Calendar.MINUTE, minute % 60)
        target.set(Calendar.SECOND, 0)
        target.set(Calendar.MILLISECOND, 0)
        return target.timeInMillis
    }
}
