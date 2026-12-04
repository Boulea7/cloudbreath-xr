package io.github.boulea7.cloudbreath.state

import io.github.boulea7.cloudbreath.core.Clock
import io.github.boulea7.cloudbreath.core.JournalRepository
import io.github.boulea7.cloudbreath.core.JournalStore
import io.github.boulea7.cloudbreath.core.SessionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Controller-level coverage for the completion-boundary race (review major):
 * when the final pause/end flush crosses the planned duration inside
 * [io.github.boulea7.cloudbreath.core.BreathSession.pause], the controller must
 * converge the natural completion exactly once — check-in persisted to the
 * in-memory repository, CompletionInfo + COMPLETED state set synchronously, and
 * no end-confirm card stacked on top. The early-end click path and the
 * write-failure resilience are covered too.
 *
 * No Android Context is attached: the controller's clock, repository and main
 * poster are injected; the journal write queue runs its real daemon IO thread
 * with an in-memory (or deliberately failing) store.
 */
class CloudbreathControllerCompletionTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private class MutableClock(var now: Long) : Clock {
        override fun nowMillis(): Long = now
    }

    private val t0 = 1_764_800_000_000L // 2025-12-03-ish, deterministic

    private fun waitUntil(timeoutMs: Long = 3_000L, condition: () -> Boolean): Boolean {
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs)
        while (System.nanoTime() < deadline) {
            if (condition()) return true
            Thread.sleep(5L)
        }
        return condition()
    }

    private fun newController(
        clock: MutableClock,
        repo: JournalRepository = JournalRepository(store = null),
    ): CloudbreathController = CloudbreathController(
        injectedClock = clock,
        testRepository = repo,
        testMainPoster = { runnable -> runnable.run() },
    )

    /** Advance the fake clock past the configured 3-minute plan. */
    private fun crossPlan(clock: MutableClock, overshootMs: Long = 100L) {
        clock.now = t0 + 3L * 60_000L + overshootMs
    }

    @Test
    fun pauseFlushReachingPlanConvergesNaturalCompletionAndSavesCheckIn() {
        val clock = MutableClock(t0)
        val repo = JournalRepository(store = null)
        val controller = newController(clock, repo)
        controller.selectDurationMinutes(3)
        controller.startSession()
        assertEquals(SessionStatus.RUNNING, controller.sessionStatus)

        crossPlan(clock)
        // The user pinches pause / presses Space exactly at the plan boundary:
        // BreathSession.pause() settles COMPLETED inside the flush.
        controller.pauseSession()

        assertEquals(SessionStatus.COMPLETED, controller.sessionStatus)
        assertFalse("end-confirm must not open on the pause path", controller.endConfirmOpen)
        val info = controller.completionInfo
        assertNotNull("completion panel data must be produced synchronously", info)
        assertTrue(info!!.natural)
        assertEquals(1, repo.checkIns.size)
        assertTrue(repo.checkIns.single().completed)
        assertEquals(180, repo.checkIns.single().actualSeconds)
    }

    @Test
    fun requestEndAtBoundaryDoesNotOpenConfirmAndStillRecords() {
        val clock = MutableClock(t0)
        val repo = JournalRepository(store = null)
        val controller = newController(clock, repo)
        controller.selectDurationMinutes(3)
        controller.startSession()

        crossPlan(clock, overshootMs = 50L)
        // Esc / End button / controller B all route through requestEnd.
        controller.requestEnd()

        assertEquals(SessionStatus.COMPLETED, controller.sessionStatus)
        assertFalse(controller.endConfirmOpen)
        assertNotNull(controller.completionInfo)
        assertTrue(controller.completionInfo!!.natural)
        assertEquals(1, repo.checkIns.size)
    }

    @Test
    fun confirmEndEarlyBeforePlanRecordsNonNaturalCheckIn() {
        val clock = MutableClock(t0)
        val repo = JournalRepository(store = null)
        val controller = newController(clock, repo)
        controller.selectDurationMinutes(3)
        controller.startSession()

        clock.now = t0 + 30_000L
        controller.requestEnd() // pauses at 30 s and opens the confirm card
        assertTrue(controller.endConfirmOpen)
        assertEquals(SessionStatus.PAUSED, controller.sessionStatus)

        controller.confirmEndEarly()

        assertFalse(controller.endConfirmOpen)
        assertEquals(SessionStatus.COMPLETED, controller.sessionStatus)
        val info = controller.completionInfo
        assertNotNull(info)
        assertFalse(info!!.natural)
        val record = repo.checkIns.single()
        assertFalse(record.completed)
        assertEquals(30, record.actualSeconds)
    }

    @Test
    fun diskWriteFailureStillCompletesPanelAndRaisesNotice() {
        val clock = MutableClock(t0)
        // A regular file as the journal parent directory makes every tmp write
        // fail with IOException (wrapped to JournalStorageException by the store).
        val blocker = tempFolder.newFile("not-a-directory")
        val store = JournalStore(File(blocker, "journal.json"), clock)
        val repo = JournalRepository(store, clock)
        val controller = newController(clock, repo)
        controller.selectDurationMinutes(3)
        controller.startSession()

        crossPlan(clock)
        controller.pauseSession()

        // Core experience does not depend on disk success: panel + COMPLETED +
        // in-memory check-in are all present synchronously.
        assertEquals(SessionStatus.COMPLETED, controller.sessionStatus)
        assertNotNull(controller.completionInfo)
        assertEquals(1, repo.checkIns.size)

        // The coalesced IO write fails and the controller posts the recovery key.
        assertTrue(
            "write-failure notice should be published",
            waitUntil { controller.recoveryNoticeKey == CloudbreathController.RECOVERY_WRITE_FAILED_KEY },
        )
    }

    @Test
    fun backToReadyClearsCompletionAfterBoundaryCompletion() {
        val clock = MutableClock(t0)
        val controller = newController(clock)
        controller.selectDurationMinutes(3)
        controller.startSession()
        crossPlan(clock)
        controller.pauseSession()
        assertEquals(SessionStatus.COMPLETED, controller.sessionStatus)

        controller.backToReady()
        assertEquals(SessionStatus.READY, controller.sessionStatus)
        assertEquals(null, controller.completionInfo)
        assertEquals(null, controller.frame)
    }

    @Test
    fun firstSessionFlagIsTrueOnlyForTheFirstCommittedCheckIn() {
        val clock = MutableClock(t0)
        val repo = JournalRepository(store = null)
        val controller = newController(clock, repo)
        controller.selectDurationMinutes(3)

        // First real 3-minute session crosses the plan via the frame pump.
        controller.startSession()
        clock.now = t0 + 3L * 60_000L + 250L
        controller.pump()

        assertEquals(SessionStatus.COMPLETED, controller.sessionStatus)
        assertEquals(1, repo.checkIns.size)
        val firstInfo = controller.completionInfo
        assertNotNull(firstInfo)
        assertTrue("first completion must flag firstSession", firstInfo!!.firstSession)

        // Second session on a later clock instant; the flag must flip false.
        clock.now = t0 + 30L * 60_000L
        controller.startSession()
        clock.now = t0 + 30L * 60_000L + 3L * 60_000L + 250L
        controller.pump()

        assertEquals(SessionStatus.COMPLETED, controller.sessionStatus)
        assertEquals(2, repo.checkIns.size)
        val secondInfo = controller.completionInfo
        assertNotNull(secondInfo)
        assertFalse("second completion must not flag firstSession", secondInfo!!.firstSession)
    }
}
