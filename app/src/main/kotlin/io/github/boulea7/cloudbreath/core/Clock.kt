package io.github.boulea7.cloudbreath.core

/**
 * Injectable clock so the domain core never calls `System.currentTimeMillis()`
 * directly. Production code uses [SystemClock]; JVM tests pass a fake clock or
 * explicit `nowMs` values.
 */
interface Clock {
    fun nowMillis(): Long
}

object SystemClock : Clock {
    override fun nowMillis(): Long = System.currentTimeMillis()
}

/** Millisecond / second formatting constants shared by the timing engine and UI. */
object CloudbreathTime {
    const val SECOND_MS: Long = 1_000L
    const val MINUTE_MS: Long = 60_000L

    /**
     * Ceiling seconds used by the phase countdown (`ceil(remainingMs / 1000)`
     * per SPEC 4.1). Non-positive input yields 0.
     */
    fun ceilSeconds(remainingMs: Long): Int {
        if (remainingMs <= 0L) return 0
        return ((remainingMs + SECOND_MS - 1L) / SECOND_MS).toInt()
    }

    /** `mm:ss` clock label for session remaining time (ceiling seconds). */
    fun formatMmSs(remainingMs: Long): String {
        val totalSeconds = ceilSeconds(remainingMs.coerceAtLeast(0L))
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return "%02d:%02d".format(minutes, seconds)
    }

    /**
     * Human-readable actual-duration label for completion subtitles and
     * records (review finding #9: a 30 s early end must read "30 秒" / "30 s",
     * not "0 分 30 秒"). Under 60 s uses a seconds-only form; at/over 60 s
     * uses minutes plus a zero-padded two-digit remainder.
     */
    fun formatHumanDuration(totalSeconds: Int, english: Boolean): String {
        val seconds = totalSeconds.coerceAtLeast(0)
        if (seconds < 60) {
            return if (english) "$seconds s" else "$seconds 秒"
        }
        val minutes = seconds / 60
        val remainder = (seconds % 60).toString().padStart(2, '0')
        return if (english) "${minutes}m ${remainder}s" else "${minutes} 分 ${remainder} 秒"
    }
}
