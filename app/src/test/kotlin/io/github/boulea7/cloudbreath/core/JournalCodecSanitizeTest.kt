package io.github.boulea7.cloudbreath.core

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Audit hardening for the 30-minute soak: journal JSON is a disk trust
 * boundary (corruption / hand-editing / a future schema). Numeric timing
 * fields must be clamped to sane non-negative ranges so recovered records can
 * never drive [JournalStats] counters negative or overflow the Int sums in
 * `sumOf { it.actualSeconds }`. Valid app-produced records (3/5/10 minutes,
 * program totals 6/8) pass through unchanged.
 */
class JournalCodecSanitizeTest {

    private fun jsonWith(plannedMinutes: Int, actualSeconds: Int): JSONObject =
        JSONObject()
            .put("id", "ci-sanitize")
            .put("date", "2026-12-04")
            .put("mode", "478")
            .put("plannedMinutes", plannedMinutes)
            .put("actualSeconds", actualSeconds)
            .put("completed", true)
            .put("startedAtEpochMs", 1_796_349_300_000L)
            .put("endedAtEpochMs", 1_796_349_600_000L)

    @Test
    fun negativeTimingFieldsAreClampedToZero() {
        val parsed = JournalCodec.checkInFromJson(jsonWith(plannedMinutes = -5, actualSeconds = -300))
        assertEquals(0, parsed.plannedMinutes)
        assertEquals(0, parsed.actualSeconds)
        // A clamped record does not light the calendar and contributes no minutes.
        assertFalse(parsed.lightsCalendarDay)
        val stats = JournalStats.snapshot(listOf(parsed), 1_796_349_600_000L, CloudbreathCalendar())
        assertEquals(0, stats.totalMinutes)
        assertTrue(stats.streak >= 0)
    }

    @Test
    fun oversizedTimingFieldsAreClampedToSanityCaps() {
        val parsed = JournalCodec.checkInFromJson(
            jsonWith(plannedMinutes = Int.MAX_VALUE, actualSeconds = Int.MAX_VALUE),
        )
        assertEquals(JournalCodec.MAX_PLANNED_MINUTES, parsed.plannedMinutes)
        assertEquals(JournalCodec.MAX_RECORD_ACTIVE_SECONDS, parsed.actualSeconds)
        // The clamped value still aggregates without Int overflow / negative.
        val records = List(5) { parsed.copy(id = "ci-$it") }
        val totalMinutes = JournalStats.totalMinutes(records)
        assertTrue("totalMinutes must stay non-negative, was $totalMinutes", totalMinutes >= 0)
        assertEquals(
            (JournalCodec.MAX_RECORD_ACTIVE_SECONDS * 5) / 60,
            totalMinutes,
        )
    }

    @Test
    fun validAppRecordsPassThroughUnchangedAndRoundTrip() {
        val original = CheckIn(
            id = "ci-valid",
            date = "2026-12-04",
            mode = SessionPrograms.BEDTIME.segments.first().mode.id,
            plannedMinutes = 8,
            actualSeconds = 480,
            completed = true,
            startedAtEpochMs = 1_796_349_120_000L,
            endedAtEpochMs = 1_796_349_600_000L,
            programId = SessionPrograms.BEDTIME_ID,
        )
        val json = JournalCodec.checkInToJson(original)
        val parsed = JournalCodec.checkInFromJson(json)
        assertEquals(original, parsed)
        assertEquals(8, parsed.plannedMinutes)
        assertEquals(480, parsed.actualSeconds)
        // The fixed machine date used by the store fixtures stays consistent.
        assertEquals(LocalDate.of(2026, 12, 4), CloudbreathCalendar().today(1_796_349_600_000L))
    }
}
