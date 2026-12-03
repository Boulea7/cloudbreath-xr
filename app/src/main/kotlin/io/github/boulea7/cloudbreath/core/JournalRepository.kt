package io.github.boulea7.cloudbreath.core

/**
 * In-memory journal aggregate shared by the main window and the journal window
 * (same process / singleton in the Android layer). It holds the record list,
 * derives all statistics through [JournalStats], and optionally persists every
 * mutation through a [JournalStore].
 *
 * The core keeps IO synchronous and atomic per mutation; the Android
 * `CloudbreathController` may wrap [JournalStore] writes on a single-thread
 * executor with 300 ms coalescing (SPEC 6.2) without changing this API.
 *
 * A null [store] gives a pure in-memory journal useful for tests and previews.
 */
class JournalRepository(
    private val store: JournalStore? = null,
    private val clock: Clock = SystemClock,
) {
    private val records: MutableList<CheckIn> = mutableListOf()

    /** Defensive copy of all records (insertion order). */
    val checkIns: List<CheckIn> get() = records.toList()

    /** Recovery outcome from the last [load] (null when no store is attached). */
    var recoveryStatus: JournalRecoveryStatus? = null
        private set

    var recoveryMessage: String? = null
        private set

    /** Loads from the attached store using the SPEC recovery flow. */
    fun load() {
        val s = store ?: return
        val data = s.load()
        recoveryStatus = s.recoveryStatus
        recoveryMessage = s.recoveryMessage
        records.clear()
        records.addAll(data.checkIns)
    }

    /** Appends one check-in and persists immediately. */
    fun add(checkIn: CheckIn) {
        records.add(checkIn)
        persist()
    }

    /** Appends many records and persists once. */
    fun addAll(checkIns: List<CheckIn>) {
        if (checkIns.isEmpty()) return
        records.addAll(checkIns)
        persist()
    }

    /**
     * Clears all records and deletes the journal files ("清空全部打卡数据").
     */
    fun clear() {
        records.clear()
        store?.deleteAll()
        recoveryStatus = null
        recoveryMessage = null
    }

    fun stats(nowMs: Long, calendar: CloudbreathCalendar = CloudbreathCalendar()): JournalStatsSnapshot =
        JournalStats.snapshot(records, nowMs, calendar)

    fun monthGrid(
        year: Int,
        month: Int,
        nowMs: Long,
        calendar: CloudbreathCalendar = CloudbreathCalendar(),
    ): CalendarMonth = JournalStats.monthGrid(
        year = year,
        month = month,
        checkIns = records,
        today = calendar.today(nowMs),
    )

    fun recent(limit: Int = BreathPatterns.MAX_RECENT_RECORDS): List<CheckIn> =
        JournalStats.recent(records, limit)

    private fun persist() {
        val s = store ?: return
        s.save(
            JournalData(
                schemaVersion = JournalData.CURRENT_SCHEMA,
                updatedAtEpochMs = clock.nowMillis(),
                checkIns = records.toList(),
            ),
        )
    }
}
