package io.github.boulea7.cloudbreath.core

/**
 * Immutable per-frame rhythm state. Everything the UI needs to render the cloud,
 * the phase label/countdown and the session progress is a pure function of
 * [activeElapsedMs] (RUNNING-only accumulated time) plus the configured mode
 * and planned duration — there is no independent animation clock, so pausing
 * or returning from background cannot desynchronise the cloud.
 */
data class BreathFrame(
    val mode: BreathMode,
    val activeElapsedMs: Long,
    val plannedMs: Long,
    /** Current phase in the mode's phase table. */
    val phase: Phase,
    /** Index of [phase] inside [BreathPattern.phases]. */
    val phaseIndex: Int,
    /** Milliseconds elapsed inside the current phase. */
    val phaseElapsedMs: Long,
    /** Milliseconds remaining in the current phase (half-open interval). */
    val phaseRemainingMs: Long,
    /** 0..1 progress inside the current phase. */
    val phaseProgress: Double,
    /** Ceiling seconds for the phase countdown digit. */
    val phaseCountdownSeconds: Int,
    /** Number of fully completed cycles (increments at each cycle boundary). */
    val cycleCount: Int,
    val cycleDurationMs: Long,
    /** 0..1 progress inside the current cycle. */
    val cycleProgress: Double,
    /** plannedMs - activeElapsedMs, clamped at 0. */
    val sessionRemainingMs: Long,
    /** 0..1 session progress. */
    val sessionProgress: Double,
    /** Index of the current [PlanSegment] in a multi-segment program (0 for a plain mode). */
    val segmentIndex: Int = 0,
    /** Number of segments in the active program (1 for the legacy single-mode frame). */
    val segmentCount: Int = 1,
)

/** One timed rhythm segment for [BreathTimeline.frameForPlan]. */
data class PlanSegment(
    val mode: BreathMode,
    val durationMs: Long,
) {
    init {
        require(durationMs > 0L) { "PlanSegment duration must be positive: $mode=$durationMs" }
    }
}

/**
 * Pure phase/timing math (SPEC 4.1). Time is split into cycles of
 * [BreathPattern.cycleDurationMs]; within a cycle the phase table is walked
 * with half-open intervals `[segmentStart, segmentEnd)`, so an exact boundary
 * belongs to the next phase at progress 0.
 */
object BreathTimeline {

    fun frame(
        mode: BreathMode,
        activeElapsedMs: Long,
        plannedMs: Long,
    ): BreathFrame = frameForPlan(
        segments = listOf(PlanSegment(mode, plannedMs.coerceAtLeast(1L))),
        activeElapsedMs = activeElapsedMs,
        plannedMs = plannedMs,
    )

    /**
     * Frame for an ordered list of [PlanSegment]s (a [SessionProgram] mapped to
     * millisecond durations, or the single configured mode). Cumulative segment
     * boundaries locate the current segment with the same half-open rule as
     * [SessionProgram.segmentIndexAt]: an exact boundary belongs to the next
     * segment; `elapsed == planned` lands on the last. Inside the segment the
     * mode's own phase table drives all phase/cycle fields; session remaining
     * and progress always use the global elapsed/planned.
     */
    fun frameForPlan(
        segments: List<PlanSegment>,
        activeElapsedMs: Long,
        plannedMs: Long,
    ): BreathFrame {
        require(segments.isNotEmpty()) { "frameForPlan requires at least one segment" }
        val elapsed = activeElapsedMs.coerceAtLeast(0L)
        val planned = plannedMs.coerceAtLeast(1L)

        var segStart = 0L
        var segmentIndex = segments.lastIndex
        var segment = segments.last()
        var cursor = 0L
        for (index in segments.indices) {
            val candidate = segments[index]
            val segEnd = cursor + candidate.durationMs
            if (elapsed < segEnd || index == segments.lastIndex) {
                segmentIndex = index
                segment = candidate
                segStart = cursor
                break
            }
            cursor = segEnd
        }

        // The pattern walk keeps the raw segment-local time (only the lower
        // bound is clamped): the legacy single-segment contract intentionally
        // keeps cycling phase math past the planned duration for direct pure
        // calls; the session engine itself clamps active time at plannedMs.
        val localElapsed = (elapsed - segStart).coerceAtLeast(0L)
        val math = walkPattern(BreathPatterns.pattern(segment.mode), localElapsed)

        val sessionRemaining = (planned - elapsed).coerceAtLeast(0L)
        val sessionProgress = (elapsed.toDouble() / planned).coerceIn(0.0, 1.0)

        return BreathFrame(
            mode = segment.mode,
            activeElapsedMs = elapsed,
            plannedMs = planned,
            phase = math.phase,
            phaseIndex = math.phaseIndex,
            phaseElapsedMs = math.phaseElapsed,
            phaseRemainingMs = math.phaseRemaining,
            phaseProgress = math.phaseProgress,
            phaseCountdownSeconds = math.countdownSeconds,
            cycleCount = math.cycleCount,
            cycleDurationMs = math.cycleDuration,
            cycleProgress = math.cycleProgress,
            sessionRemainingMs = sessionRemaining,
            sessionProgress = sessionProgress,
            segmentIndex = segmentIndex,
            segmentCount = segments.size,
        )
    }

    /** Phase/cycle math for one pattern at a segment-local elapsed time. */
    private fun walkPattern(pattern: BreathPattern, localElapsed: Long): PatternMath {
        val elapsed = localElapsed.coerceAtLeast(0L)
        val cycleMs = pattern.cycleDurationMs
        val completedCycles = (elapsed / cycleMs).toInt()
        val withinCycle = elapsed % cycleMs

        var segmentStart = 0L
        var phaseIndex = 0
        var segment = pattern.phases[0]
        for ((index, candidate) in pattern.phases.withIndex()) {
            val segmentEnd = segmentStart + candidate.durationMs
            if (withinCycle < segmentEnd || index == pattern.phases.lastIndex) {
                phaseIndex = index
                segment = candidate
                break
            }
            segmentStart = segmentEnd
        }

        val phaseElapsed = withinCycle - segmentStart
        val phaseRemaining = segment.durationMs - phaseElapsed
        val phaseProgress = if (segment.durationMs <= 0L) 0.0
        else phaseElapsed.toDouble() / segment.durationMs

        return PatternMath(
            phase = segment.phase,
            phaseIndex = phaseIndex,
            phaseElapsed = phaseElapsed,
            phaseRemaining = phaseRemaining,
            phaseProgress = phaseProgress,
            countdownSeconds = BreathPatterns.countdownSeconds(phaseRemaining),
            cycleCount = completedCycles,
            cycleDuration = cycleMs,
            cycleProgress = withinCycle.toDouble() / cycleMs,
        )
    }

    private data class PatternMath(
        val phase: Phase,
        val phaseIndex: Int,
        val phaseElapsed: Long,
        val phaseRemaining: Long,
        val phaseProgress: Double,
        val countdownSeconds: Int,
        val cycleCount: Int,
        val cycleDuration: Long,
        val cycleProgress: Double,
    )
}
