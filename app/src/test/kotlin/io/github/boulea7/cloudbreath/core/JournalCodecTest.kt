package io.github.boulea7.cloudbreath.core

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Codec tolerance for semantically invalid but structurally valid records
 * (review minor: a JSON document with a non-ISO `date` must not crash stats or
 * the recent-list formatter). A bad-date entry is skipped by [JournalCodec.fromJson]
 * exactly like a missing required field; the good record survives.
 */
class JournalCodecTest {

    private fun recordJson(id: String, date: String, seconds: Int = 300): JSONObject =
        JSONObject()
            .put("id", id)
            .put("date", date)
            .put("mode", "resonant")
            .put("plannedMinutes", 5)
            .put("actualSeconds", seconds)
            .put("completed", true)
            .put("startedAtEpochMs", 1_733_300_000_000L - seconds * 1000L)
            .put("endedAtEpochMs", 1_733_300_000_000L)

    @Test
    fun fromJsonSkipsRecordsWithUnparseableDateButKeepsGoodOnes() {
        val root = JSONObject()
            .put("schemaVersion", JournalData.CURRENT_SCHEMA)
            .put("updatedAtEpochMs", 1_733_300_000_000L)
            .put(
                "checkIns",
                org.json.JSONArray()
                    .put(recordJson("good", "2026-12-04"))
                    .put(recordJson("slash", "2026/12/04"))
                    .put(recordJson("impossible", "2026-13-40")),
            )

        val data = JournalCodec.fromJson(root)

        assertEquals(listOf("good"), data.checkIns.map { it.id })
        assertEquals("2026-12-04", data.checkIns.single().date)
    }

    @Test
    fun checkInFromJsonRejectsBadDate() {
        val bad = recordJson("bad", "not-a-date")
        val thrown = runCatching { JournalCodec.checkInFromJson(bad) }.exceptionOrNull()
        assertTrue("expected IllegalArgumentException for bad date, got $thrown", thrown is IllegalArgumentException)
    }

    @Test
    fun checkInWithProgramIdRoundTripsThroughJson() {
        val original = CheckIn(
            id = "ci-program",
            date = "2026-12-04",
            mode = "478",
            plannedMinutes = 8,
            actualSeconds = 480,
            completed = true,
            startedAtEpochMs = 1_733_300_000_000L - 480_000L,
            endedAtEpochMs = 1_733_300_000_000L,
            programId = SessionPrograms.BEDTIME_ID,
        )

        val json = JournalCodec.checkInToJson(original)
        assertEquals(SessionPrograms.BEDTIME_ID, json.optString("programId"))

        val parsed = JournalCodec.checkInFromJson(json)
        assertEquals(original, parsed)
        assertEquals(SessionPrograms.BEDTIME_ID, parsed.programId)

        // The full document codec keeps the field on the record.
        val data = JournalCodec.fromJson(
            JSONObject().put("checkIns", org.json.JSONArray().put(json)),
        )
        assertEquals(SessionPrograms.BEDTIME_ID, data.checkIns.single().programId)
    }

    @Test
    fun legacyJsonWithoutProgramIdParsesProgramIdAsNull() {
        // Old journal.json records have no programId field at all.
        val legacy = recordJson("legacy", "2026-12-04")
        assertFalse(legacy.has("programId"))
        val parsed = JournalCodec.checkInFromJson(legacy)
        assertNull(parsed.programId)

        // An explicit JSON null must also normalize to null.
        val explicitNull = recordJson("null-program", "2026-12-04")
            .put("programId", JSONObject.NULL)
        assertTrue(explicitNull.isNull("programId"))
        assertNull(JournalCodec.checkInFromJson(explicitNull).programId)

        // Serializing a plain session omits the key entirely (schemaVersion stays 1).
        val plain = CheckIn(
            id = "plain", date = "2026-12-04", mode = "box", plannedMinutes = 5,
            actualSeconds = 300, completed = true,
            startedAtEpochMs = 1L, endedAtEpochMs = 2L,
        )
        assertFalse(JournalCodec.checkInToJson(plain).has("programId"))
    }

    @Test
    fun statsAndRecordDateSurviveInvalidDateKeysInMemory() {
        // Even if a bad key reaches the in-memory list (external migration),
        // streak / month stats filter it instead of throwing DateTimeParseException.
        val records = listOf(
            CheckIn(
                id = "bad-slash",
                date = "2026/12/04",
                mode = "box",
                plannedMinutes = 5,
                actualSeconds = 300,
                completed = true,
                startedAtEpochMs = 0L,
                endedAtEpochMs = 1_733_300_000_000L,
            ),
            CheckIn(
                id = "good",
                date = "2026-12-04",
                mode = "box",
                plannedMinutes = 5,
                actualSeconds = 300,
                completed = true,
                startedAtEpochMs = 0L,
                endedAtEpochMs = 1_733_300_000_000L,
            ),
        )

        val today = java.time.LocalDate.of(2026, 12, 4)
        // The bad key is ignored; the valid today record gives a streak of 1.
        assertEquals(1, JournalStats.streak(records, today))
        assertEquals(1, JournalStats.monthActiveDays(records, 2026, 12))
        // Two 300 s lighting records (one with a bad key) -> floor(600/60) = 10 min.
        assertEquals(10, JournalStats.totalMinutes(records))
        assertNull(JournalStats.parseDayKey("2026/12/04"))
        assertNull(JournalStats.parseDayKey("2026-13-40"))
        assertEquals(today, JournalStats.parseDayKey("2026-12-04"))
    }
}
