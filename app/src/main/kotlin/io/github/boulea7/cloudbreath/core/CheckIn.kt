package io.github.boulea7.cloudbreath.core

/**
 * One completed / ended practice session — the unit persisted in
 * `journal.json` and shown in the recent-records list (SPEC 6.2).
 *
 * @param id stable id, e.g. `ci-20261204-1733300000000`
 * @param date device-local `yyyy-MM-dd` day key (attributed to the end instant)
 * @param mode [BreathMode.id]
 * @param plannedMinutes configured duration (3 / 5 / 10)
 * @param actualSeconds accumulated RUNNING active seconds (floor of active ms)
 * @param completed true only when active time reached the planned duration
 *                  (natural completion); false for early "end and record"
 * @param startedAtEpochMs session start (RUNNING entered)
 * @param endedAtEpochMs session end / check-in write instant
 */
data class CheckIn(
    val id: String,
    val date: String,
    val mode: String,
    val plannedMinutes: Int,
    val actualSeconds: Int,
    val completed: Boolean,
    val startedAtEpochMs: Long,
    val endedAtEpochMs: Long,
    /**
     * Stable [SessionProgram.id] when the session ran a guided sequence;
     * null for a plain single-mode session. Additive optional field
     * (schemaVersion stays 1); old journal.json records parse as null.
     */
    val programId: String? = null,
) {
    /** A record lights its calendar day only at >= 60 active seconds (SPEC 6.2). */
    val lightsCalendarDay: Boolean
        get() = actualSeconds >= BreathPatterns.MIN_LIGHTING_ACTIVE_SECONDS
}

/** Top-level `journal.json` document. New fields always get defaults on parse. */
data class JournalData(
    val schemaVersion: Int = CURRENT_SCHEMA,
    val updatedAtEpochMs: Long = 0L,
    val checkIns: List<CheckIn> = emptyList(),
) {
    companion object {
        const val CURRENT_SCHEMA: Int = 1
    }
}

/** Builds [CheckIn] values with the SPEC id / date conventions. */
object CheckInFactory {

    fun idFor(endedAtEpochMs: Long, calendar: CloudbreathCalendar): String =
        "ci-${calendar.compactDate(endedAtEpochMs)}-$endedAtEpochMs"

    fun create(
        mode: BreathMode,
        plannedMinutes: Int,
        activeElapsedMs: Long,
        startedAtEpochMs: Long?,
        endedAtEpochMs: Long,
        completed: Boolean,
        calendar: CloudbreathCalendar,
        programId: String? = null,
    ): CheckIn {
        val actualSeconds = (activeElapsedMs / CloudbreathTime.SECOND_MS).toInt()
        return CheckIn(
            id = idFor(endedAtEpochMs, calendar),
            date = calendar.dateKey(endedAtEpochMs),
            mode = mode.id,
            plannedMinutes = plannedMinutes,
            actualSeconds = actualSeconds,
            completed = completed,
            startedAtEpochMs = startedAtEpochMs ?: endedAtEpochMs,
            endedAtEpochMs = endedAtEpochMs,
            programId = programId,
        )
    }
}
