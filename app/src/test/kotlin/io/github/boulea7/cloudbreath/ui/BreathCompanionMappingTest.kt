package io.github.boulea7.cloudbreath.ui

import io.github.boulea7.cloudbreath.core.AppLocale
import io.github.boulea7.cloudbreath.core.BreathFrame
import io.github.boulea7.cloudbreath.core.BreathMode
import io.github.boulea7.cloudbreath.core.BreathTimeline
import io.github.boulea7.cloudbreath.core.Phase
import io.github.boulea7.cloudbreath.core.SessionStatus
import io.github.boulea7.cloudbreath.i18n.CloudbreathStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit coverage for the journal-window companion strip's phase mapping:
 * the engine's four [Phase] values collapse to 吸 / 停 / 呼 and the snapshot
 * only exists for RUNNING / PAUSED sessions on the shared controller state.
 */
class BreathCompanionMappingTest {

    @Test
    fun noSessionMapsToHiddenStrip() {
        assertNull(BreathCompanionMapper.snapshot(SessionStatus.READY, null))
        // READY never carries a frame in production, but a stale frame must
        // not resurrect the strip outside an active session.
        assertNull(BreathCompanionMapper.snapshot(SessionStatus.READY, frame(Phase.INHALE)))
        assertNull(BreathCompanionMapper.snapshot(SessionStatus.COMPLETED, frame(Phase.EXHALE)))
    }

    @Test
    fun runningInhaleMapsToInhaleSnapshot() {
        val snapshot = BreathCompanionMapper.snapshot(
            SessionStatus.RUNNING,
            frame(Phase.INHALE, countdown = 2, progress = 0.7),
        )
        requireNotNull(snapshot)
        assertEquals(false, snapshot.paused)
        assertEquals(CompanionPhaseKind.INHALE, snapshot.kind)
        assertEquals(2, snapshot.phaseRemainingSeconds)
        assertEquals(0.7f, snapshot.phaseProgress, 1e-6f)
    }

    @Test
    fun bothHoldPhasesMapToHold() {
        val holdIn = BreathCompanionMapper.snapshot(SessionStatus.RUNNING, frame(Phase.HOLD_IN))
        val holdOut = BreathCompanionMapper.snapshot(SessionStatus.RUNNING, frame(Phase.HOLD_OUT))
        requireNotNull(holdIn)
        requireNotNull(holdOut)
        assertEquals(CompanionPhaseKind.HOLD, holdIn.kind)
        assertEquals(CompanionPhaseKind.HOLD, holdOut.kind)
    }

    @Test
    fun exhaleMapsToExhale() {
        val snapshot = BreathCompanionMapper.snapshot(
            SessionStatus.RUNNING,
            frame(Phase.EXHALE, countdown = 8, progress = 0.25),
        )
        requireNotNull(snapshot)
        assertEquals(CompanionPhaseKind.EXHALE, snapshot.kind)
        assertEquals(8, snapshot.phaseRemainingSeconds)
        assertEquals(0.25f, snapshot.phaseProgress, 1e-6f)
    }

    @Test
    fun pausedSessionKeepsPhaseAndFlagsPaused() {
        val snapshot = BreathCompanionMapper.snapshot(
            SessionStatus.PAUSED,
            frame(Phase.INHALE, countdown = 2),
        )
        requireNotNull(snapshot)
        assertTrue(snapshot.paused)
        assertEquals(CompanionPhaseKind.INHALE, snapshot.kind)
    }

    @Test
    fun realTimelineInhaleFrameMapsToInhaleWithCountdownTwo() {
        // Same fixture geometry as the store companion screenshot: 2.8 s into
        // the 4 s inhale of 4-7-8 -> ceil(1200/1000) = 2.
        val frame = BreathTimeline.frame(
            mode = BreathMode.FOUR_SEVEN_EIGHT,
            activeElapsedMs = 2_800L,
            plannedMs = 5 * 60_000L,
        )
        assertEquals(Phase.INHALE, frame.phase)
        val snapshot = BreathCompanionMapper.snapshot(SessionStatus.RUNNING, frame)
        requireNotNull(snapshot)
        assertEquals(CompanionPhaseKind.INHALE, snapshot.kind)
        assertEquals(2, snapshot.phaseRemainingSeconds)
    }

    @Test
    fun phaseLabelsAreBilingualAndMatchTheMainStage() {
        val zh = CloudbreathStrings.forLocale(AppLocale.ZH_CN)
        val en = CloudbreathStrings.forLocale(AppLocale.EN_US)
        assertEquals("吸气", BreathCompanionMapper.phaseLabel(zh, CompanionPhaseKind.INHALE))
        assertEquals("屏息", BreathCompanionMapper.phaseLabel(zh, CompanionPhaseKind.HOLD))
        assertEquals("呼气", BreathCompanionMapper.phaseLabel(zh, CompanionPhaseKind.EXHALE))
        assertEquals("Inhale", BreathCompanionMapper.phaseLabel(en, CompanionPhaseKind.INHALE))
        assertEquals("Hold", BreathCompanionMapper.phaseLabel(en, CompanionPhaseKind.HOLD))
        assertEquals("Exhale", BreathCompanionMapper.phaseLabel(en, CompanionPhaseKind.EXHALE))
        // The strip must reuse the exact stage copy keys.
        assertEquals(zh.phaseInhale, BreathCompanionMapper.phaseLabel(zh, CompanionPhaseKind.INHALE))
        assertEquals(en.phaseExhale, BreathCompanionMapper.phaseLabel(en, CompanionPhaseKind.EXHALE))
    }

    private fun frame(
        phase: Phase,
        countdown: Int = 3,
        progress: Double = 0.5,
    ): BreathFrame = BreathFrame(
        mode = BreathMode.RESONANT,
        activeElapsedMs = 1_000L,
        plannedMs = 5 * 60_000L,
        phase = phase,
        phaseIndex = 0,
        phaseElapsedMs = 500L,
        phaseRemainingMs = 1_000L,
        phaseProgress = progress,
        phaseCountdownSeconds = countdown,
        cycleCount = 0,
        cycleDurationMs = 10_900L,
        cycleProgress = 0.1,
        sessionRemainingMs = 299_000L,
        sessionProgress = 0.003,
    )
}
