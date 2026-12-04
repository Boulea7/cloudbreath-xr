package io.github.boulea7.cloudbreath.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * BreathTimeline: phase walk across exact boundaries, cycle counting and
 * session progress. These lock the millisecond semantics the UI animates from.
 */
class BreathTimelineTest {

    private val planned5Min = 5 * BreathPatterns.DEFAULT_DURATION_MINUTES * CloudbreathTime.MINUTE_MS

    @Test
    fun atZeroStartsAtFirstPhaseWithFullRemaining() {
        val frame = BreathTimeline.frame(BreathMode.FOUR_SEVEN_EIGHT, 0L, planned5Min)
        assertEquals(Phase.INHALE, frame.phase)
        assertEquals(0, frame.phaseIndex)
        assertEquals(0L, frame.phaseElapsedMs)
        assertEquals(4_000L, frame.phaseRemainingMs)
        assertEquals(0.0, frame.phaseProgress, 1e-12)
        assertEquals(4, frame.phaseCountdownSeconds)
        assertEquals(0, frame.cycleCount)
        assertEquals(0.0, frame.cycleProgress, 1e-12)
        assertEquals(planned5Min, frame.sessionRemainingMs)
        assertEquals(0.0, frame.sessionProgress, 1e-12)
    }

    @Test
    fun midInhaleReportsProgressAndRemaining() {
        val frame = BreathTimeline.frame(BreathMode.FOUR_SEVEN_EIGHT, 2_000L, planned5Min)
        assertEquals(Phase.INHALE, frame.phase)
        assertEquals(2_000L, frame.phaseElapsedMs)
        assertEquals(2_000L, frame.phaseRemainingMs)
        assertEquals(0.5, frame.phaseProgress, 1e-12)
        assertEquals(2, frame.phaseCountdownSeconds)
    }

    @Test
    fun exactPhaseBoundaryBelongsToNextPhaseAtStart() {
        // 478: inhale ends at 4000 -> HOLD_IN starts.
        val at4000 = BreathTimeline.frame(BreathMode.FOUR_SEVEN_EIGHT, 4_000L, planned5Min)
        assertEquals(Phase.HOLD_IN, at4000.phase)
        assertEquals(1, at4000.phaseIndex)
        assertEquals(0L, at4000.phaseElapsedMs)
        assertEquals(7_000L, at4000.phaseRemainingMs)
        assertEquals(7, at4000.phaseCountdownSeconds)

        // HOLD_IN ends at 11000 -> EXHALE starts (8000).
        val at11000 = BreathTimeline.frame(BreathMode.FOUR_SEVEN_EIGHT, 11_000L, planned5Min)
        assertEquals(Phase.EXHALE, at11000.phase)
        assertEquals(2, at11000.phaseIndex)
        assertEquals(8_000L, at11000.phaseRemainingMs)
        assertEquals(8, at11000.phaseCountdownSeconds)

        // Just before a boundary stays in the previous phase with 1 ms left.
        val at10999 = BreathTimeline.frame(BreathMode.FOUR_SEVEN_EIGHT, 10_999L, planned5Min)
        assertEquals(Phase.HOLD_IN, at10999.phase)
        assertEquals(6_999L, at10999.phaseElapsedMs)
        assertEquals(1L, at10999.phaseRemainingMs)
        assertEquals(1, at10999.phaseCountdownSeconds)
    }

    @Test
    fun cycleBoundaryIncrementsCycleCountAndRestartsInhale() {
        // Exactly one 19 s cycle completed.
        val atCycleEnd = BreathTimeline.frame(BreathMode.FOUR_SEVEN_EIGHT, 19_000L, planned5Min)
        assertEquals(1, atCycleEnd.cycleCount)
        assertEquals(Phase.INHALE, atCycleEnd.phase)
        assertEquals(0L, atCycleEnd.phaseElapsedMs)
        assertEquals(4_000L, atCycleEnd.phaseRemainingMs)
        assertEquals(0.0, atCycleEnd.cycleProgress, 1e-12)

        // Two cycles + 2 s into the third inhale.
        val twoCyclesPlus = BreathTimeline.frame(BreathMode.FOUR_SEVEN_EIGHT, 38_000L + 2_000L, planned5Min)
        assertEquals(2, twoCyclesPlus.cycleCount)
        assertEquals(Phase.INHALE, twoCyclesPlus.phase)
        assertEquals(2_000L, twoCyclesPlus.phaseElapsedMs)
    }

    @Test
    fun boxWalksFourEqualPhasesAndCyclesAt16Seconds() {
        assertEquals(Phase.INHALE, BreathTimeline.frame(BreathMode.BOX, 0L, planned5Min).phase)
        assertEquals(Phase.HOLD_IN, BreathTimeline.frame(BreathMode.BOX, 4_000L, planned5Min).phase)
        assertEquals(Phase.EXHALE, BreathTimeline.frame(BreathMode.BOX, 8_000L, planned5Min).phase)
        assertEquals(Phase.HOLD_OUT, BreathTimeline.frame(BreathMode.BOX, 12_000L, planned5Min).phase)

        val atCycle = BreathTimeline.frame(BreathMode.BOX, 16_000L, planned5Min)
        assertEquals(1, atCycle.cycleCount)
        assertEquals(Phase.INHALE, atCycle.phase)
        assertEquals(4_000L, atCycle.phaseRemainingMs)

        // Mid hold-out.
        val midHoldOut = BreathTimeline.frame(BreathMode.BOX, 14_000L, planned5Min)
        assertEquals(Phase.HOLD_OUT, midHoldOut.phase)
        assertEquals(2_000L, midHoldOut.phaseElapsedMs)
        assertEquals(2_000L, midHoldOut.phaseRemainingMs)
    }

    @Test
    fun resonantSwitchesAt5500AndCyclesAt10900() {
        val before = BreathTimeline.frame(BreathMode.RESONANT, 5_499L, planned5Min)
        assertEquals(Phase.INHALE, before.phase)
        assertEquals(1L, before.phaseRemainingMs)

        val atSwitch = BreathTimeline.frame(BreathMode.RESONANT, 5_500L, planned5Min)
        assertEquals(Phase.EXHALE, atSwitch.phase)
        assertEquals(5_400L, atSwitch.phaseRemainingMs)
        // Ceiling of 5.4 s is 6 at the first frame (spec formula).
        assertEquals(6, atSwitch.phaseCountdownSeconds)

        val atCycle = BreathTimeline.frame(BreathMode.RESONANT, 10_900L, planned5Min)
        assertEquals(1, atCycle.cycleCount)
        assertEquals(Phase.INHALE, atCycle.phase)
        assertEquals(5_500L, atCycle.phaseRemainingMs)
    }

    @Test
    fun sessionRemainingAndProgressTrackPlannedDuration() {
        val half = BreathTimeline.frame(BreathMode.BOX, 150_000L, 300_000L)
        assertEquals(150_000L, half.sessionRemainingMs)
        assertEquals(0.5, half.sessionProgress, 1e-12)

        val done = BreathTimeline.frame(BreathMode.BOX, 300_000L, 300_000L)
        assertEquals(0L, done.sessionRemainingMs)
        assertEquals(1.0, done.sessionProgress, 1e-12)

        // Over-run is clamped for session fields but phase math keeps cycling.
        val over = BreathTimeline.frame(BreathMode.BOX, 301_000L, 300_000L)
        assertEquals(0L, over.sessionRemainingMs)
        assertEquals(1.0, over.sessionProgress, 1e-12)
        assertTrue(over.cycleCount >= 18) // 301s / 16s
    }

    @Test
    fun negativeElapsedIsTreatedAsZero() {
        val frame = BreathTimeline.frame(BreathMode.BOX, -100L, planned5Min)
        assertEquals(0L, frame.activeElapsedMs)
        assertEquals(Phase.INHALE, frame.phase)
    }

    @Test
    fun largeDeltaWalksManyCyclesWithoutState() {
        // A single 30-minute active delta must resolve deterministically.
        val elapsed = 30 * 60_000L
        val frame = BreathTimeline.frame(BreathMode.FOUR_SEVEN_EIGHT, elapsed, 10 * 60_000L)
        // 1_800_000 = 94 * 19_000 + 14_000 -> 94 completed cycles, 14 s into cycle:
        // INHALE [0,4s) HOLD_IN [4,11s) EXHALE [11,19s) -> EXHALE at 3 s elapsed.
        assertEquals(94, frame.cycleCount)
        assertEquals(14_000L, elapsed % frame.cycleDurationMs)
        assertEquals(Phase.EXHALE, frame.phase)
        assertEquals(3_000L, frame.phaseElapsedMs)
        assertEquals(5_000L, frame.phaseRemainingMs)
        // Session fields clamp at the 10-minute plan.
        assertEquals(0L, frame.sessionRemainingMs)
        assertEquals(1.0, frame.sessionProgress, 1e-12)
    }

    @Test
    fun frameForPlanSwitchesModeAtCumulativeBoundaryAndReportsSegment() {
        // Bedtime-shaped plan: RESONANT 3 min [0,180000) -> 4-7-8 5 min.
        val segments = listOf(
            PlanSegment(BreathMode.RESONANT, 180_000L),
            PlanSegment(BreathMode.FOUR_SEVEN_EIGHT, 300_000L),
        )

        // 182.8 s global = 2.8 s into the 4-7-8 segment: still its 4 s inhale,
        // 1.2 s remaining -> countdown ceiling 2.
        val midSecond = BreathTimeline.frameForPlan(
            segments = segments,
            activeElapsedMs = 182_800L,
            plannedMs = 480_000L,
        )
        assertEquals(BreathMode.FOUR_SEVEN_EIGHT, midSecond.mode)
        assertEquals(1, midSecond.segmentIndex)
        assertEquals(2, midSecond.segmentCount)
        assertEquals(Phase.INHALE, midSecond.phase)
        assertEquals(2_800L, midSecond.phaseElapsedMs)
        assertEquals(1_200L, midSecond.phaseRemainingMs)
        assertEquals(2, midSecond.phaseCountdownSeconds)
        // Session fields stay global.
        assertEquals(297_200L, midSecond.sessionRemainingMs)
        assertEquals(182_800.0 / 480_000.0, midSecond.sessionProgress, 1e-12)

        // At global zero the first segment owns the frame.
        val atZero = BreathTimeline.frameForPlan(segments, 0L, 480_000L)
        assertEquals(0, atZero.segmentIndex)
        assertEquals(2, atZero.segmentCount)
        assertEquals(BreathMode.RESONANT, atZero.mode)
        assertEquals(Phase.INHALE, atZero.phase)
        // Resonant inhale is 5500 ms -> ceiling countdown starts at 6.
        assertEquals(5_500L, atZero.phaseRemainingMs)
        assertEquals(6, atZero.phaseCountdownSeconds)

        // Exact cumulative boundary belongs to the next segment at phase 0.
        val atBoundary = BreathTimeline.frameForPlan(segments, 180_000L, 480_000L)
        assertEquals(1, atBoundary.segmentIndex)
        assertEquals(BreathMode.FOUR_SEVEN_EIGHT, atBoundary.mode)
        assertEquals(Phase.INHALE, atBoundary.phase)
        assertEquals(0L, atBoundary.phaseElapsedMs)
        assertEquals(4_000L, atBoundary.phaseRemainingMs)

        // At the total plan the last segment is selected.
        val atPlanEnd = BreathTimeline.frameForPlan(segments, 480_000L, 480_000L)
        assertEquals(1, atPlanEnd.segmentIndex)
        assertEquals(0L, atPlanEnd.sessionRemainingMs)
        assertEquals(1.0, atPlanEnd.sessionProgress, 1e-12)
    }

    @Test
    fun legacyFrameDefaultsToSingleSegmentAndKeepsOverRunCycleMath() {
        // The delegated legacy frame reports segmentCount=1 / index=0 and keeps
        // the raw over-run phase math locked by largeDeltaWalksManyCycles.
        val frame = BreathTimeline.frame(BreathMode.FOUR_SEVEN_EIGHT, 1_800_000L, 600_000L)
        assertEquals(0, frame.segmentIndex)
        assertEquals(1, frame.segmentCount)
        assertEquals(94, frame.cycleCount)
        assertEquals(Phase.EXHALE, frame.phase)
        assertEquals(3_000L, frame.phaseElapsedMs)
        assertEquals(5_000L, frame.phaseRemainingMs)
    }
}
