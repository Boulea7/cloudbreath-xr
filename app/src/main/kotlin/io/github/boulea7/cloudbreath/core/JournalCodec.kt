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

    /**
     * Strict on identity/timing fields (missing required fields throws so the
     * caller skips the record), lenient on the rest with SPEC defaults.
     */
    fun checkInFromJson(o: JSONObject): CheckIn = CheckIn(
        id = o.getString("id"),
        date = o.getString("date"),
        mode = o.getString("mode"),
        plannedMinutes = o.optInt("plannedMinutes", 0),
        actualSeconds = o.optInt("actualSeconds", 0),
        completed = o.optBoolean("completed", false),
        startedAtEpochMs = o.optLong("startedAtEpochMs", 0L),
        endedAtEpochMs = o.getLong("endedAtEpochMs"),
    )
}
