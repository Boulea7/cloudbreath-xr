package io.github.boulea7.cloudbreath.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/**
 * JournalStats rules (SPEC 6.2): 60-second lighting threshold, streak with
 * today/yesterday fallback and cross-month boundaries, minute aggregation,
 * five intensity tiers, the 42-cell Monday grid and recent ordering.
 */
class JournalStatsTest {

    private val utc = CloudbreathCalendar(ZoneId.of("UTC"))

    private fun checkIn(
        id: String,
        date: String,
        seconds: Int,
        endedAt: Long = LocalDate.parse(date).atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli() + seconds,
        mode: String = "box",
        completed: Boolean = seconds >= 300,
    ): CheckIn = CheckIn(
        id = id,
        date = date,
        mode = mode,
        plannedMinutes = 5,
        actualSeconds = seconds,
        completed = completed,
        startedAtEpochMs = endedAt - seconds * 1000L,
        endedAtEpochMs = endedAt,
    )

    private fun nowAt(date: String, hour: Int = 12): Long =
        LocalDate.parse(date).atTime(hour, 0).atZone(ZoneId.of("UTC")).toInstant().toEpochMilli()

    @Test
    fun emptyJournalHasZeroMetrics() {
        val snapshot = JournalStats.snapshot(emptyList(), nowAt("2026-12-04"), utc)
        assertEquals(0, snapshot.streak)
        assertEquals(0, snapshot.totalMinutes)
        assertEquals(0, snapshot.sessionCount)
        assertEquals(0, snapshot.monthDays)
        assertEquals(0, snapshot.activeDayCount)
        assertFalse(snapshot.todayChecked)

        val month = JournalStats.monthGrid(2026, 12, emptyList(), LocalDate.of(2026, 12, 4))
        assertEquals(42, month.cells.size)
        assertTrue(month.cells.none { it.checked })
        assertTrue(month.cells.all { it.tier == 0 })
    }

    @Test
    fun streakCountsConsecutiveDaysIncludingToday() {
        val records = listOf(
            checkIn("a", "2026-12-02", 300),
            checkIn("b", "2026-12-03", 300),
            checkIn("c", "2026-12-04", 300),
        )
        assertEquals(3, JournalStats.streak(records, LocalDate.of(2026, 12, 4)))
    }

    @Test
    fun streakStartsFromYesterdayWhenTodayEmpty() {
        // Today 2026-12-04 has no record; 12-03 and 12-02 do -> streak 2.
        val records = listOf(
            checkIn("a", "2026-12-02", 300),
            checkIn("b", "2026-12-03", 300),
        )
        assertEquals(2, JournalStats.streak(records, LocalDate.of(2026, 12, 4)))
    }

    @Test
    fun streakBreaksAfterMissingDay() {
        // Today present, but 12-03 missing and 12-02 present -> streak 1.
        val records = listOf(
            checkIn("a", "2026-12-02", 300),
            checkIn("c", "2026-12-04", 300),
        )
        assertEquals(1, JournalStats.streak(records, LocalDate.of(2026, 12, 4)))
    }

    @Test
    fun streakCrossesMonthAndYearBoundaries() {
        // 2027-01-02, 01-01 and 2026-12-31 all checked -> streak 3.
        val records = listOf(
            checkIn("a", "2026-12-31", 300),
            checkIn("b", "2027-01-01", 300),
            checkIn("c", "2027-01-02", 300),
        )
        assertEquals(3, JournalStats.streak(records, LocalDate.of(2027, 1, 2)))

        // Missing 2026-12-31 breaks the chain across the boundary.
        val broken = listOf(
            checkIn("a", "2026-12-30", 300),
            checkIn("b", "2027-01-01", 300),
            checkIn("c", "2027-01-02", 300),
        )
        assertEquals(2, JournalStats.streak(broken, LocalDate.of(2027, 1, 2)))
    }

    @Test
    fun sub60SecondRecordsDoNotLightDaysOrCountMinutes() {
        val records = listOf(
            checkIn("quick1", "2026-12-04", 45),
            checkIn("quick2", "2026-12-04", 45),
            checkIn("real", "2026-12-04", 60),
        )
        // Only the 60 s record lights the day.
        assertEquals(setOf("2026-12-04"), JournalStats.activeDayKeys(records))
        // Counted seconds = 60 -> 1 minute; the two 45 s records are excluded
        // per SPEC "不足 60 秒…不计分钟".
        assertEquals(1, JournalStats.totalMinutes(records))
        assertEquals(1, JournalStats.dayMinutes(records, "2026-12-04"))
        // sessionCount still counts every record (recent list keeps them).
        val snapshot = JournalStats.snapshot(records, nowAt("2026-12-04"), utc)
        assertEquals(3, snapshot.sessionCount)
        assertEquals(1, snapshot.streak)
        assertEquals(1, snapshot.monthDays)
    }

    @Test
    fun totalMinutesFloorsAggregatedSeconds() {
        val records = listOf(
            checkIn("a", "2026-12-01", 300), // 5 min
            checkIn("b", "2026-12-02", 180), // 3 min
            checkIn("c", "2026-12-03", 119), // 1 min (floor)
        )
        // 599 counted seconds -> floor 9 minutes.
        assertEquals(9, JournalStats.totalMinutes(records))
    }

    @Test
    fun last7DayMinutesReturnsOldestToTodayWithWindowAlignment() {
        // Window for today 2026-12-04 (Friday): 11-28 .. 12-04.
        val today = LocalDate.of(2026, 12, 4)
        val records = listOf(
            checkIn("d1", "2026-12-01", 300), // 5 min  -> index 3 (Tue)
            checkIn("d2", "2026-12-02", 600), // 10 min -> index 4 (Wed)
            checkIn("d4", "2026-12-04", 300), // 5 min  -> last index 6 (Fri, today)
        )

        val week = JournalStats.last7DayMinutes(records, today)
        assertEquals(7, week.size)
        // 11-28, 11-29, 11-30 empty; 12-01=5; 12-02=10; 12-03 empty; 12-04=5.
        assertEquals(listOf(0, 0, 0, 5, 10, 0, 5), week)
        assertEquals(5, week.last())
        assertEquals(10, week[4])

        // No records -> seven zeros, still aligned to the supplied today.
        assertEquals(List(7) { 0 }, JournalStats.last7DayMinutes(emptyList(), today))

        // Cross-month window: today 2027-01-02 -> 2026-12-27 .. 2027-01-02;
        // the 2026-12-31 record (offset 2) lands at index 4.
        val nextYear = LocalDate.of(2027, 1, 2)
        val crossMonth = JournalStats.last7DayMinutes(
            listOf(checkIn("year-end", "2026-12-31", 300)),
            nextYear,
        )
        assertEquals(listOf(0, 0, 0, 0, 5, 0, 0), crossMonth)
        assertEquals(0, crossMonth.last())
    }

    @Test
    fun monthDaysCountsDistinctLitDaysOnlyInTargetMonth() {
        val records = listOf(
            checkIn("a", "2026-12-04", 300),
            checkIn("b", "2026-12-04", 180), // same day, second session
            checkIn("c", "2026-12-05", 300),
            checkIn("d", "2026-11-30", 300),
            checkIn("e", "2026-12-06", 30), // sub-60: not a lit day
        )
        assertEquals(2, JournalStats.monthActiveDays(records, 2026, 12))
        assertEquals(1, JournalStats.monthActiveDays(records, 2026, 11))
        val snapshot = JournalStats.snapshot(records, nowAt("2026-12-06"), utc)
        assertEquals(2, snapshot.monthDays)
    }

    @Test
    fun intensityTiersMatchFiveBands() {
        assertEquals(0, JournalStats.intensityTier(0))
        assertEquals(1, JournalStats.intensityTier(1))
        assertEquals(1, JournalStats.intensityTier(4))
        assertEquals(2, JournalStats.intensityTier(5))
        assertEquals(2, JournalStats.intensityTier(9))
        assertEquals(3, JournalStats.intensityTier(10))
        assertEquals(3, JournalStats.intensityTier(19))
        assertEquals(4, JournalStats.intensityTier(20))
        assertEquals(4, JournalStats.intensityTier(25))
    }

    @Test
    fun monthGridStructureAndMarkers() {
        val today = LocalDate.of(2026, 12, 4) // Friday
        val records = listOf(
            checkIn("a", "2026-12-04", 300), // 5 min -> tier 2, checked, today
            checkIn("b", "2026-12-05", 1_200), // 20 min -> tier 4
            checkIn("c", "2026-11-30", 300), // outside month
        )
        val month = JournalStats.monthGrid(2026, 12, records, today)

        assertEquals(2026, month.year)
        assertEquals(12, month.month)
        assertEquals(42, month.cells.size)
        assertEquals(6, month.weeks.size)
        // December 2026 has 31 in-month cells.
        assertEquals(31, month.cells.count { it.inMonth })

        // Grid starts on the Monday on/before 2026-12-01 (Dec 1 is Tuesday ->
        // one leading cell: Monday 2026-11-30). Six Monday-first weeks end
        // Sunday 2027-01-10.
        assertEquals(LocalDate.of(2026, 11, 30), month.cells.first().date)
        assertEquals(false, month.cells.first().inMonth)
        assertEquals(LocalDate.of(2027, 1, 10), month.cells.last().date)

        val todayCell = month.cells.single { it.isToday }
        assertEquals(4, todayCell.dayOfMonth)
        assertTrue(todayCell.checked)
        assertEquals(5, todayCell.minutes)
        assertEquals(2, todayCell.tier)

        val dec5 = month.cells.single { it.date == LocalDate.of(2026, 12, 5) }
        assertTrue(dec5.checked)
        assertEquals(20, dec5.minutes)
        assertEquals(4, dec5.tier)

        // The Nov 30 record must not light the Nov 30 padding cell in the
        // December grid (out-of-month cells are zeroed).
        val paddingNov30 = month.cells.first()
        assertFalse(paddingNov30.inMonth)
        assertEquals(0, paddingNov30.minutes)
        assertFalse(paddingNov30.checked)
    }

    @Test
    fun gridReflectsFourMinuteTierBoundary() {
        // One 240 s session = 4 minutes -> tier 1.
        val records = listOf(checkIn("a", "2026-12-01", 240))
        val month = JournalStats.monthGrid(2026, 12, records, LocalDate.of(2026, 12, 4))
        val cell = month.cells.single { it.date == LocalDate.of(2026, 12, 1) }
        assertEquals(4, cell.minutes)
        assertEquals(1, cell.tier)
        assertTrue(cell.checked)
    }

    @Test
    fun recentReturnsNewestFirstAndCapsAt20() {
        val records = (1..25).map { i ->
            checkIn(
                id = "ci-$i",
                date = "2026-12-${(i % 28) + 1}",
                seconds = 300,
                endedAt = 1_700_000_000_000L + i * 1_000L,
            )
        }
        val recent = JournalStats.recent(records)
        assertEquals(20, recent.size)
        assertEquals("ci-25", recent.first().id)
        assertEquals("ci-6", recent.last().id) // 25..6 after cap
        // Explicit limit.
        assertEquals(3, JournalStats.recent(records, 3).size)
        assertEquals(0, JournalStats.recent(records, 0).size)
    }

    @Test
    fun monthNavigationClampsFutureMonths() {
        val now = nowAt("2026-12-04")
        // From December, +1 would be January 2027 -> clamped to current month.
        assertEquals(2026 to 12, JournalStats.clampToCurrentMonth(2026, 12, now, utc))
        assertEquals(2026 to 12, JournalStats.clampToCurrentMonth(2027, 1, now, utc))
        // Past months are allowed.
        assertEquals(2026 to 11, JournalStats.clampToCurrentMonth(2026, 11, now, utc))
        // Shift arithmetic across year boundary.
        assertEquals(2027 to 1, JournalStats.shiftMonth(2026, 12, 1))
        assertEquals(2025 to 12, JournalStats.shiftMonth(2026, 1, -1))
    }

    @Test
    fun snapshotExposesDayMinutesMap() {
        val records = listOf(
            checkIn("a", "2026-12-04", 300),
            checkIn("b", "2026-12-04", 300),
            checkIn("c", "2026-12-03", 600),
        )
        val snapshot = JournalStats.snapshot(records, nowAt("2026-12-04"), utc)
        assertEquals(mapOf("2026-12-03" to 10, "2026-12-04" to 10), snapshot.dayMinutes)
        assertEquals(10, snapshot.todayMinutes)
        assertTrue(snapshot.todayChecked)
        assertEquals(2, snapshot.streak)
    }

    @Test
    fun groupByDayKeysMatchCanonicalDateKeys() {
        val records = listOf(
            checkIn("a", "2026-12-04", 300),
            checkIn("b", "2026-12-04", 180),
            checkIn("c", "2026-12-03", 300),
        )
        val grouped = JournalStats.groupByDay(records)
        assertEquals(setOf("2026-12-03", "2026-12-04"), grouped.keys)
        assertEquals(2, grouped["2026-12-04"]?.size)
        assertEquals(1, grouped["2026-12-03"]?.size)
    }

    @Test
    fun recordsForDayFiltersOnlyThatDayAndSortsNewestFirst() {
        // Two sessions on 2026-12-04 with distinct end instants; one on 12-03.
        val olderToday = checkIn(
            id = "today-early",
            date = "2026-12-04",
            seconds = 300,
            endedAt = nowAt("2026-12-04", 10),
        )
        val newerToday = checkIn(
            id = "today-late",
            date = "2026-12-04",
            seconds = 600,
            endedAt = nowAt("2026-12-04", 19),
        )
        val yesterday = checkIn("yesterday", "2026-12-03", 300, endedAt = nowAt("2026-12-03", 19))
        val dayRecords = JournalStats.recordsForDay(
            listOf(yesterday, olderToday, newerToday),
            "2026-12-04",
        )
        assertEquals(listOf("today-late", "today-early"), dayRecords.map { it.id })
        // A day with no records returns an empty list (drill-down never opens).
        assertTrue(JournalStats.recordsForDay(listOf(yesterday, olderToday), "2026-12-05").isEmpty())
    }

    @Test
    fun recordsForDayHandlesCrossMonthAndCrossYearKeys() {
        // The December grid's leading padding cell is 2026-11-30 and the
        // January grid's trailing cells are 2027-01-01..10; keys must filter
        // across month/year boundaries without date arithmetic surprises.
        val nov30 = checkIn("nov-end", "2026-11-30", 1_200, endedAt = nowAt("2026-11-30", 19))
        val dec1 = checkIn("dec-start", "2026-12-01", 300, endedAt = nowAt("2026-12-01", 19))
        val jan1 = checkIn("jan-start", "2027-01-01", 300, endedAt = nowAt("2027-01-01", 19))

        assertEquals(listOf("nov-end"), JournalStats.recordsForDay(listOf(nov30, dec1, jan1), "2026-11-30").map { it.id })
        assertEquals(listOf("dec-start"), JournalStats.recordsForDay(listOf(nov30, dec1, jan1), "2026-12-01").map { it.id })
        assertEquals(listOf("jan-start"), JournalStats.recordsForDay(listOf(nov30, dec1, jan1), "2027-01-01").map { it.id })
        // Malformed / unknown keys simply match nothing.
        assertTrue(JournalStats.recordsForDay(listOf(nov30), "2026/11/30").isEmpty())
    }
}
