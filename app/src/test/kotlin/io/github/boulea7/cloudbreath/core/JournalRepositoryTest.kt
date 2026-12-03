package io.github.boulea7.cloudbreath.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

/**
 * JournalRepository: in-memory aggregate wired to [JournalStore], including an
 * end-to-end BreathSession -> CheckIn -> persist -> reload -> stats path and
 * clear-data behaviour.
 */
class JournalRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val fixedNow = 1_733_300_000_000L
    private val clock = object : Clock {
        override fun nowMillis(): Long = fixedNow
    }
    private val calendar = CloudbreathCalendar(ZoneId.of("UTC"))

    private fun newFile(): File = File(tempFolder.newFolder("journal-repo"), "journal.json")

    private fun repository(file: File = newFile()): JournalRepository =
        JournalRepository(JournalStore(file, clock), clock)

    private fun record(id: String, date: String, seconds: Int): CheckIn = CheckIn(
        id = id,
        date = date,
        mode = "box",
        plannedMinutes = 5,
        actualSeconds = seconds,
        completed = seconds >= 300,
        startedAtEpochMs = fixedNow - seconds * 1000L,
        endedAtEpochMs = fixedNow,
    )

    @Test
    fun addPersistsAndNewRepositoryReloads() {
        val file = newFile()
        val repo = repository(file)
        repo.load()
        assertEquals(JournalRecoveryStatus.EMPTY, repo.recoveryStatus)

        repo.add(record("ci-1", "2026-12-04", 300))
        repo.add(record("ci-2", "2026-12-05", 180))
        assertEquals(2, repo.checkIns.size)
        assertTrue(file.exists())

        // Simulate process restart: new repository over the same file.
        val reopened = repository(file)
        reopened.load()
        assertEquals(JournalRecoveryStatus.LOADED_MAIN, reopened.recoveryStatus)
        assertEquals(listOf("ci-1", "ci-2"), reopened.checkIns.map { it.id })

        // 300 + 180 counted seconds -> floor(480/60) = 8 minutes.
        assertEquals(8, JournalStats.totalMinutes(reopened.checkIns))
        assertEquals(2, reopened.stats(fixedNow, calendar).sessionCount)
    }

    @Test
    fun endToEndSessionCheckInFlowsIntoStatsAndReload() {
        val file = newFile()
        val repo = repository(file)
        repo.load()

        // Drive a real 5-minute box session with a fake clock.
        val sessionClock = object : Clock {
            var now: Long = 1_764_800_000_000L // 2025-12-03 ~22:13 UTC
            override fun nowMillis(): Long = now
        }
        val session = BreathSession(
            config = SessionConfig(BreathMode.BOX, 5),
            clock = sessionClock,
            calendar = calendar,
        )
        session.start()
        repeat(10) {
            sessionClock.now += 30_000L
            session.tick() // 10 * 30 s = 300 s -> natural completion
        }
        assertEquals(SessionStatus.COMPLETED, session.status)
        val checkIn = session.checkIn!!
        assertTrue(checkIn.completed)
        assertEquals(300, checkIn.actualSeconds)

        repo.add(checkIn)

        // Stats for the session's end day.
        val stats = repo.stats(checkIn.endedAtEpochMs, calendar)
        assertEquals(1, stats.sessionCount)
        assertEquals(5, stats.totalMinutes)
        assertEquals(1, stats.streak)
        assertEquals(1, stats.monthDays)
        assertTrue(stats.todayChecked)
        assertEquals(5, stats.todayMinutes)

        // Journal window month grid lights the end day with tier 2 (5 min).
        val endDate = calendar.localDate(checkIn.endedAtEpochMs)
        val month = repo.monthGrid(endDate.year, endDate.monthValue, checkIn.endedAtEpochMs, calendar)
        val cell = month.cells.single { it.date == endDate }
        assertTrue(cell.checked)
        assertEquals(5, cell.minutes)
        assertEquals(2, cell.tier)

        // Restart reload sees the same check-in and recent list.
        val reopened = repository(file)
        reopened.load()
        assertEquals(1, reopened.checkIns.size)
        assertEquals(checkIn, reopened.checkIns.single())
        assertEquals(1, reopened.recent().size)
    }

    @Test
    fun clearEmptiesMemoryAndDeletesFiles() {
        val file = newFile()
        val repo = repository(file)
        repo.load()
        repo.add(record("ci-1", "2026-12-04", 300))
        assertTrue(file.exists())

        repo.clear()
        assertTrue(repo.checkIns.isEmpty())
        assertNull(repo.recoveryStatus)
        assertFalse(file.exists())
        assertFalse(File(file.parentFile, "journal.json.bak").exists())

        // Reload after clear starts empty (no backup resurrection).
        val reopened = repository(file)
        reopened.load()
        assertEquals(JournalRecoveryStatus.EMPTY, reopened.recoveryStatus)
        assertTrue(reopened.checkIns.isEmpty())
    }

    @Test
    fun inMemoryRepositoryWithoutStoreWorksForPreviewsAndTests() {
        val repo = JournalRepository(store = null, clock = clock)
        repo.add(record("ci-1", "2026-12-04", 300))
        assertEquals(1, repo.checkIns.size)
        assertNull(repo.recoveryStatus)
        val todayMs = LocalDate.of(2026, 12, 4)
            .atStartOfDay(ZoneId.of("UTC"))
            .toInstant()
            .toEpochMilli()
        val stats = repo.stats(todayMs, calendar)
        assertEquals(1, stats.streak)
        assertEquals(5, stats.totalMinutes)
        repo.clear()
        assertTrue(repo.checkIns.isEmpty())
    }

    @Test
    fun addAllPersistsOnceWithAllRecords() {
        val file = newFile()
        val repo = repository(file)
        repo.load()
        repo.addAll(
            listOf(
                record("ci-1", "2026-12-01", 300),
                record("ci-2", "2026-12-02", 300),
                record("ci-3", "2026-12-03", 300),
            ),
        )
        assertEquals(3, repo.checkIns.size)
        val reopened = repository(file)
        reopened.load()
        assertEquals(3, reopened.checkIns.size)
        // Equal endedAt in this synthetic helper -> deterministic id tie-break.
        assertEquals(
            listOf("ci-1", "ci-2", "ci-3"),
            reopened.recent(10).map { it.id },
        )
    }
}
