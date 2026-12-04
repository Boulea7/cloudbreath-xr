package io.github.boulea7.cloudbreath.core

import java.time.LocalDate

/** One cell of the 6x7 Monday-first month calendar (SPEC 5.2 / 6.2). */
data class MonthCell(
    val date: LocalDate,
    val dayOfMonth: Int,
    /** False for leading/trailing padding days from adjacent months. */
    val inMonth: Boolean,
    /** Aggregated counted minutes for the day (0 for out-of-month cells). */
    val minutes: Int,
    /** Intensity tier 0..4 (0 = no minutes; 1: 1-4; 2: 5-9; 3: 10-19; 4: >=20). */
    val tier: Int,
    /** True when the day has at least one record with actualSeconds >= 60. */
    val checked: Boolean,
    val isToday: Boolean,
)

/** A rendered month: exactly 42 cells (6 weeks x 7 days, Monday first). */
data class CalendarMonth(
    val year: Int,
    val month: Int, // 1..12
    val cells: List<MonthCell>,
) {
    val weeks: List<List<MonthCell>> get() = cells.chunked(DAYS_PER_WEEK)

    companion object {
        const val DAYS_PER_WEEK: Int = 7
        const val GRID_CELLS: Int = 42
    }
}

/** Derived metrics for the journal window's four big numbers (SPEC 5.2). */
data class JournalStatsSnapshot(
    /** Consecutive checked days ending today or yesterday (never breaks on today-empty). */
    val streak: Int,
    /** floor(sum(counted actualSeconds) / 60); sub-60s records excluded per SPEC 6.2. */
    val totalMinutes: Int,
    /** Total record count including sub-60s early ends. */
    val sessionCount: Int,
    /** Distinct checked days in the current month. */
    val monthDays: Int,
    /** Distinct checked days across all time. */
    val activeDayCount: Int,
    /** Counted minutes on today's local date. */
    val todayMinutes: Int,
    val todayChecked: Boolean,
    /** day key -> counted minutes, for calendar/UI use. */
    val dayMinutes: Map<String, Int>,
)

/**
 * Pure statistics rules (SPEC 6.2). All functions take plain models and dates
 * so they are directly JVM-testable; the Android layer only supplies the
 * current instant via [CloudbreathCalendar].
 */
object JournalStats {

    private const val SECONDS_PER_MINUTE: Int = 60

    /**
     * Parses the canonical `yyyy-MM-dd` day key. Returns null for structurally
     * valid-but-semantically-invalid values (`2026/12/04`, `2026-13-40`, …) so
     * one bad record can never crash streak / month statistics on the main thread
     * (SPEC 6.2: a single bad entry is skipped, the journal keeps working).
     */
    fun parseDayKey(key: String): LocalDate? =
        runCatching { LocalDate.parse(key) }.getOrNull()

    /** A record lights a calendar day iff its active seconds reach 60. */
    fun isCheckInDay(record: CheckIn): Boolean = record.lightsCalendarDay

    /** Records that contribute minutes / streak / calendar intensity. */
    private fun countedRecords(checkIns: List<CheckIn>): List<CheckIn> =
        checkIns.filter { it.lightsCalendarDay }

    /** Set of local day keys that have at least one lighting record. */
    fun activeDayKeys(checkIns: List<CheckIn>): Set<String> =
        countedRecords(checkIns).map { it.date }.toSet()

    /**
     * Groups ALL check-ins (including sub-60s early ends) by their canonical
     * `yyyy-MM-dd` day key for the calendar day drill-down (interaction
     * P2-10). A cell is drillable whenever its day has any record.
     */
    fun groupByDay(checkIns: List<CheckIn>): Map<String, List<CheckIn>> =
        checkIns.groupBy { it.date }

    /**
     * Every check-in attributed to [dayKey], newest ended-at first (stable id
     * tie-break), for the journal day-detail card. Unlike [recent] this is not
     * capped: a busy day may hold more than the recent list's 20-row bound.
     */
    fun recordsForDay(checkIns: List<CheckIn>, dayKey: String): List<CheckIn> =
        groupByDay(checkIns)[dayKey]
            ?.sortedWith(compareByDescending<CheckIn> { it.endedAtEpochMs }.thenBy { it.id })
            ?: emptyList()

    /** Sum of actual seconds of lighting records on [dayKey]. */
    fun dayActiveSeconds(checkIns: List<CheckIn>, dayKey: String): Int =
        countedRecords(checkIns)
            .filter { it.date == dayKey }
            .sumOf { it.actualSeconds }

    /** Floor minutes for a day; sub-60s records do not contribute. */
    fun dayMinutes(checkIns: List<CheckIn>, dayKey: String): Int =
        dayActiveSeconds(checkIns, dayKey) / SECONDS_PER_MINUTE

    /**
     * Last 7 day minutes in oldest -> today order (today is the LAST element),
     * covering `today.minusDays(6) .. today`. Each value reuses the counted
     * record / floor-minute aggregation of [dayMinutes] keyed by `date.toString()`;
     * days without a lighting record are 0. [LocalDate] arithmetic makes
     * month/year boundaries transparent.
     */
    fun last7DayMinutes(checkIns: List<CheckIn>, today: LocalDate): List<Int> =
        (6 downTo 0).map { offset ->
            dayMinutes(checkIns, today.minusDays(offset.toLong()).toString())
        }

    /** `totalMinutes = floor(sum(counted actualSeconds) / 60)`. */
    fun totalMinutes(checkIns: List<CheckIn>): Int =
        countedRecords(checkIns).sumOf { it.actualSeconds } / SECONDS_PER_MINUTE

    /**
     * Streak in days: walk backwards from today while the day is a check-in
     * day. If today has no record but yesterday does, the streak starts at
     * yesterday ("今天无记录但昨天有则从昨天起算（不断签）"). Cross-month and
     * cross-year boundaries are handled by [LocalDate] arithmetic.
     */
    fun streak(checkIns: List<CheckIn>, today: LocalDate): Int {
        val activeDays = activeDayKeys(checkIns)
            .mapNotNull { parseDayKey(it) }
            .toHashSet()
        var cursor = if (today in activeDays) today else today.minusDays(1)
        var streak = 0
        while (cursor in activeDays) {
            streak += 1
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    /** Distinct check-in days within the given month (1..12). */
    fun monthActiveDays(checkIns: List<CheckIn>, year: Int, month: Int): Int =
        activeDayKeys(checkIns).count { key ->
            val date = parseDayKey(key) ?: return@count false
            date.year == year && date.monthValue == month
        }

    /**
     * Calendar fill intensity tier from accumulated day minutes:
     * 0 = 0; 1 = 1..4; 2 = 5..9; 3 = 10..19; 4 = >=20 (SPEC 6.2 five bands).
     */
    fun intensityTier(dayMinutes: Int): Int = when {
        dayMinutes <= 0 -> 0
        dayMinutes <= 4 -> 1
        dayMinutes <= 9 -> 2
        dayMinutes <= 19 -> 3
        else -> 4
    }

    /**
     * Builds the fixed 42-cell Monday-first grid for [year]/[month].
     * Out-of-month padding cells carry zero minutes and `inMonth=false`.
     */
    fun monthGrid(
        year: Int,
        month: Int,
        checkIns: List<CheckIn>,
        today: LocalDate,
    ): CalendarMonth {
        require(month in 1..12) { "month must be 1..12, was $month" }
        val firstOfMonth = LocalDate.of(year, month, 1)
        // ISO day-of-week: Monday=1 ... Sunday=7 -> leading padding count.
        val leadingBlanks = firstOfMonth.dayOfWeek.value - 1
        val gridStart = firstOfMonth.minusDays(leadingBlanks.toLong())

        val minutesByDay = countedRecords(checkIns)
            .groupBy { it.date }
            .mapValues { (_, records) ->
                records.sumOf { it.actualSeconds } / SECONDS_PER_MINUTE
            }
        val checkedDays = activeDayKeys(checkIns)

        val cells = (0 until CalendarMonth.GRID_CELLS).map { index ->
            val date = gridStart.plusDays(index.toLong())
            val inMonth = date.year == year && date.monthValue == month
            val key = date.toString()
            val minutes = if (inMonth) minutesByDay[key] ?: 0 else 0
            MonthCell(
                date = date,
                dayOfMonth = date.dayOfMonth,
                inMonth = inMonth,
                minutes = minutes,
                tier = intensityTier(minutes),
                // Padding days from adjacent months are muted context only.
                checked = inMonth && key in checkedDays,
                isToday = date == today,
            )
        }
        return CalendarMonth(year = year, month = month, cells = cells)
    }

    /** Most recent records first, capped at [limit] (SPEC: max 20). */
    fun recent(checkIns: List<CheckIn>, limit: Int = BreathPatterns.MAX_RECENT_RECORDS): List<CheckIn> =
        checkIns
            .sortedWith(compareByDescending<CheckIn> { it.endedAtEpochMs }.thenBy { it.id })
            .take(limit.coerceAtLeast(0))

    /** One-shot snapshot for the journal window metrics. */
    fun snapshot(
        checkIns: List<CheckIn>,
        nowMs: Long,
        calendar: CloudbreathCalendar = CloudbreathCalendar(),
    ): JournalStatsSnapshot {
        val today = calendar.today(nowMs)
        val todayKey = today.toString()
        val minutesByDay = countedRecords(checkIns)
            .groupBy { it.date }
            .mapValues { (_, records) ->
                records.sumOf { it.actualSeconds } / SECONDS_PER_MINUTE
            }
        val activeKeys = activeDayKeys(checkIns)
        return JournalStatsSnapshot(
            streak = streak(checkIns, today),
            totalMinutes = totalMinutes(checkIns),
            sessionCount = checkIns.size,
            monthDays = monthActiveDays(checkIns, today.year, today.monthValue),
            activeDayCount = activeKeys.size,
            todayMinutes = minutesByDay[todayKey] ?: 0,
            todayChecked = todayKey in activeKeys,
            dayMinutes = minutesByDay,
        )
    }

    /** Shift a year/month pair by [delta] months (calendar arithmetic). */
    fun shiftMonth(year: Int, month: Int, delta: Int): Pair<Int, Int> {
        val shifted = LocalDate.of(year, month, 1).plusMonths(delta.toLong())
        return shifted.year to shifted.monthValue
    }    /**
     * Journal months may not navigate past the current month (SPEC 5.2).
     * Clamps a requested future month to the current one; past months pass.
     */
    fun clampToCurrentMonth(
        year: Int,
        month: Int,
        nowMs: Long,
        calendar: CloudbreathCalendar = CloudbreathCalendar(),
    ): Pair<Int, Int> {
        val today = calendar.today(nowMs)
        val currentYear = today.year
        val currentMonth = today.monthValue
        val isFuture = year > currentYear || (year == currentYear && month > currentMonth)
        return if (isFuture) currentYear to currentMonth else year to month
    }
}
