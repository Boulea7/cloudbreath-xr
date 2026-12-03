package io.github.boulea7.cloudbreath.core

import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * In-memory journal aggregate shared by the main window and the journal window
 * (same process / singleton in the Android layer). It holds the record list,
 * derives all statistics through [JournalStats], and optionally persists every
 * mutation through a [JournalStore].
 *
 * Threading (SPEC 6.2): the Android controller commits the in-memory record on
 * the main/frame thread and runs the heavy JSON rewrite / fsync / `.bak` copy on
 * a single-thread IO queue with 300 ms coalescing. Every access to [records] is
 * guarded by [lock] so the IO thread's load/clear/persist can never race the
 * main thread's reads or the frame callback's append. The core keeps IO
 * synchronous and atomic per mutation; the controller's queue only wraps
 * [saveJournalData].
 *
 * A null [store] gives a pure in-memory journal useful for tests and previews.
 */
class JournalRepository(
    private val store: JournalStore? = null,
    private val clock: Clock = SystemClock,
) {
    private val lock = ReentrantLock()
    private val records: MutableList<CheckIn> = mutableListOf()

    /** Defensive copy of all records (insertion order). */
    val checkIns: List<CheckIn> get() = lock.withLock { records.toList() }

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
        lock.withLock {
            records.clear()
            records.addAll(data.checkIns)
        }
    }

    /**
     * Appends one check-in to the in-memory list only. The caller (controller)
     * schedules the coalesced disk persistence via [toJournalData] +
     * [saveJournalData]; this never performs file IO and never throws on disk
     * problems.
     */
    fun append(checkIn: CheckIn) {
        lock.withLock { records.add(checkIn) }
    }

    /** Appends one check-in and persists immediately (synchronous core API). */
    fun add(checkIn: CheckIn) {
        append(checkIn)
        persist()
    }

    /** Appends many records and persists once. */
    fun addAll(checkIns: List<CheckIn>) {
        if (checkIns.isEmpty()) return
        lock.withLock { records.addAll(checkIns) }
        persist()
    }

    /**
     * Clears all records and deletes the journal files ("清空全部打卡数据").
     * Safe to call from the IO thread while main-thread readers take snapshots.
     */
    fun clear() {
        lock.withLock { records.clear() }
        store?.deleteAll()
        recoveryStatus = null
        recoveryMessage = null
    }

    /** Snapshot of the current in-memory document for a coalesced write. */
    fun toJournalData(nowMs: Long = clock.nowMillis()): JournalData =
        lock.withLock {
            JournalData(
                schemaVersion = JournalData.CURRENT_SCHEMA,
                updatedAtEpochMs = nowMs,
                checkIns = records.toList(),
            )
        }

    /** Persists an explicit document through the atomic [JournalStore]. */
    fun saveJournalData(data: JournalData) {
        store?.save(data)
    }

    fun stats(nowMs: Long, calendar: CloudbreathCalendar = CloudbreathCalendar()): JournalStatsSnapshot =
        JournalStats.snapshot(checkIns, nowMs, calendar)

    fun monthGrid(
        year: Int,
        month: Int,
        nowMs: Long,
        calendar: CloudbreathCalendar = CloudbreathCalendar(),
    ): CalendarMonth = JournalStats.monthGrid(
        year = year,
        month = month,
        checkIns = checkIns,
        today = calendar.today(nowMs),
    )

    fun recent(limit: Int = BreathPatterns.MAX_RECENT_RECORDS): List<CheckIn> =
        JournalStats.recent(checkIns, limit)

    private fun persist() {
        val s = store ?: return
        s.save(toJournalData())
    }
}
