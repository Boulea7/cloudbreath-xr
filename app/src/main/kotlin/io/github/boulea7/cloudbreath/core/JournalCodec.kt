package io.github.boulea7.cloudbreath.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * org.json codec for the `journal.json` document (SPEC 6.2).
 *
 * The project deliberately does not add kotlinx-serialization/Room (offline
 * cloud-build contract). Parsing is tolerant: unknown top-level fields and new
 * record fields get defaults, and a single malformed check-in entry is skipped
 * instead of discarding the whole journal (structural file corruption is
 * handled by [JournalStore] via `.bak` / quarantine).
 */
object JournalCodec {

    fun toJson(data: JournalData): JSONObject {
        val records = JSONArray()
        data.checkIns.forEach { records.put(checkInToJson(it)) }
        return JSONObject()
            .put("schemaVersion", data.schemaVersion)
            .put("updatedAtEpochMs", data.updatedAtEpochMs)
            .put("checkIns", records)
    }

    fun fromJson(root: JSONObject): JournalData {
        val version = root.optInt("schemaVersion", JournalData.CURRENT_SCHEMA)
        val array = root.optJSONArray("checkIns")
        val records = if (array == null) {
            emptyList()
        } else {
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                runCatching { checkInFromJson(item) }.getOrNull()
            }
        }
        return JournalData(
            schemaVersion = version,
            updatedAtEpochMs = root.optLong("updatedAtEpochMs", 0L),
            checkIns = records,
        )
    }

    fun checkInToJson(c: CheckIn): JSONObject = JSONObject()
        .put("id", c.id)
        .put("date", c.date)
        .put("mode", c.mode)
        .put("plannedMinutes", c.plannedMinutes)
        .put("actualSeconds", c.actualSeconds)
        .put("completed", c.completed)
        .put("startedAtEpochMs", c.startedAtEpochMs)
        .put("endedAtEpochMs", c.endedAtEpochMs)
        // Null is omitted by org.json, so plain-session records stay byte-shaped.
        .put("programId", c.programId)

    /**
     * Strict on identity/timing fields (missing required fields throws so the
     * caller skips the record), lenient on the rest with SPEC defaults. The
     * `date` day key must be a parseable ISO `yyyy-MM-dd`; a semantically bad
     * date (`2026/12/04`, `2026-13-40`) makes the entry skip so stats and the
     * recent-list date formatter can never crash on recovered data.
     */
    fun checkInFromJson(o: JSONObject): CheckIn {
        val date = o.getString("date")
        require(JournalStats.parseDayKey(date) != null) { "invalid check-in date: $date" }
        // Additive optional field: journals written before sequences have no
        // programId (or an explicit JSON null) and must parse as null.
        val programId = if (o.has("programId") && !o.isNull("programId")) {
            o.optString("programId")
        } else {
            null
        }
        return CheckIn(
            id = o.getString("id"),
            date = date,
            mode = o.getString("mode"),
            // Numeric fields cross the disk trust boundary: a corrupt or
            // hand-edited journal must not inject negative / overflowing
            // counters into JournalStats.sumOf (which can go negative or wrap
            // Int). Real sessions are <= 10 planned minutes and <= that active
            // seconds; the caps below are generous sanity bounds.
            plannedMinutes = o.optInt("plannedMinutes", 0).coerceIn(0, MAX_PLANNED_MINUTES),
            actualSeconds = o.optInt("actualSeconds", 0).coerceIn(0, MAX_RECORD_ACTIVE_SECONDS),
            completed = o.optBoolean("completed", false),
            startedAtEpochMs = o.optLong("startedAtEpochMs", 0L),
            endedAtEpochMs = o.getLong("endedAtEpochMs"),
            programId = programId,
        )
    }

    /** Sanity cap for a parsed planned duration (minutes); real max is 10. */
    const val MAX_PLANNED_MINUTES: Int = 120

    /** Sanity cap for a parsed active duration (seconds); real max is ~600. */
    const val MAX_RECORD_ACTIVE_SECONDS: Int = 24 * 60 * 60
}
