package io.github.boulea7.cloudbreath.state

import io.github.boulea7.cloudbreath.core.Clock
import io.github.boulea7.cloudbreath.core.JournalRepository
import io.github.boulea7.cloudbreath.core.SessionStatus
import io.github.boulea7.cloudbreath.ui.BreathCompanionMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Contract coverage for the calendar-window companion bar upgrade (candidate
 * #9): the bar's tail button and the empty-calendar CTA invoke the SAME
 * [CloudbreathController] session actions as the main stage. The icon
 * glyph (PlayerPause / PlayerPlay) and content description (pause / resume)
 * are driven by [BreathCompanionMapper.snapshot]'s `paused` flag, so the
 * tests assert the controller status transitions and the mapped flag together.
 *
 * No Android Context is attached: clock, in-memory repository and synchronous
 * main poster are injected, exactly like [CloudbreathControllerCompletionTest].
 */
class JournalControlWiringTest {

    private class MutableClock(var now: Long) : Clock {
        override fun nowMillis(): Long = now
    }

    private fun newController(): CloudbreathController = CloudbreathController(
        injectedClock = MutableClock(1_764_800_000_000L),
        testRepository = JournalRepository(store = null),
        testMainPoster = { runnable -> runnable.run() },
    )

    @Test
    fun readyToggleStartsAndCompanionReportsRunning() {
        val controller = newController()
        assertEquals(SessionStatus.READY, controller.sessionStatus)

        // Companion bar tail button in READY is only shown while a session is
        // active; the same toggle path starts the session from the journal
        // window's keyboard Space handler / any future wired control.
        controller.toggleSession()

        assertEquals(SessionStatus.RUNNING, controller.sessionStatus)
        assertNotNull(controller.frame)
        val snapshot = BreathCompanionMapper.snapshot(controller.sessionStatus, controller.frame)
        requireNotNull(snapshot)
        assertFalse("running strip must not flag paused", snapshot.paused)
        assertNotNull(snapshot.kind)
    }

    @Test
    fun runningTogglePausesAndSnapshotFlagsPaused() {
        val controller = newController()
        controller.startSession()
        assertEquals(SessionStatus.RUNNING, controller.sessionStatus)

        // First tail-button press while RUNNING -> pause; the bar must switch
        // to the play glyph + resume description via snapshot.paused == true.
        controller.toggleSession()
        assertEquals(SessionStatus.PAUSED, controller.sessionStatus)
        val pausedSnapshot = BreathCompanionMapper.snapshot(controller.sessionStatus, controller.frame)
        requireNotNull(pausedSnapshot)
        assertTrue("paused strip must flag paused for the play glyph", pausedSnapshot.paused)

        // Second press -> resume; the glyph flips back to pause.
        controller.toggleSession()
        assertEquals(SessionStatus.RUNNING, controller.sessionStatus)
        val runningSnapshot = BreathCompanionMapper.snapshot(controller.sessionStatus, controller.frame)
        requireNotNull(runningSnapshot)
        assertFalse(runningSnapshot.paused)
    }

    @Test
    fun emptyCtaStartsSession() {
        val controller = newController()
        assertEquals(SessionStatus.READY, controller.sessionStatus)

        // The empty-calendar "开始第一次呼吸" CTA calls startSession() directly.
        controller.startSession()

        assertEquals(SessionStatus.RUNNING, controller.sessionStatus)
        assertNotNull(controller.frame)
        val snapshot = BreathCompanionMapper.snapshot(controller.sessionStatus, controller.frame)
        requireNotNull(snapshot)
        assertFalse(snapshot.paused)
    }
}
