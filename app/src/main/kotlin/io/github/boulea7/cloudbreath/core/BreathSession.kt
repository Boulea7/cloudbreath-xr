package io.github.boulea7.cloudbreath.core

/**
 * Immutable session configuration chosen in READY: one [BreathMode] and a
 * duration from [BreathPatterns.DURATION_OPTIONS_MINUTES].
 */
data class SessionConfig(
    val mode: BreathMode = BreathMode.DEFAULT,
    val durationMinutes: Int = BreathPatterns.DEFAULT_DURATION_MINUTES,
) {
    val plannedMs: Long
        get() = durationMinutes.toLong() * CloudbreathTime.MINUTE_MS

    /** Coerce persisted / external values into the supported option set. */
    fun normalized(): SessionConfig = SessionConfig(
        mode = BreathMode.fromId(mode.id),
        durationMinutes = if (durationMinutes in BreathPatterns.DURATION_OPTIONS_MINUTES) {
            durationMinutes
        } else {
            BreathPatterns.DEFAULT_DURATION_MINUTES
        },
    )

    companion object {
        /** Build from SharedPreferences-style raw values with safe defaults. */
        fun fromRaw(modeId: String?, durationMinutes: Int?): SessionConfig =
            SessionConfig(
                mode = BreathMode.fromId(modeId),
                durationMinutes = durationMinutes
                    ?.takeIf { it in BreathPatterns.DURATION_OPTIONS_MINUTES }
                    ?: BreathPatterns.DEFAULT_DURATION_MINUTES,
            )
    }
}

/**
 * Practice session state machine (SPEC 4.2 core timing part).
 *
 * States: [SessionStatus.READY] (configuration) -> [SessionStatus.RUNNING]
 * <-> [SessionStatus.PAUSED] -> [SessionStatus.COMPLETED] (natural or early).
 * The END_CONFIRM dialog itself is UI-layer; the controller calls
 * [finishEarly] when the user confirms "end and record".
 *
 * Timing rule (SPEC 4.1): only RUNNING wall-clock deltas accumulate into
 * [activeElapsedMs]. [pause] flushes the delta up to the pause instant and
 * [resume] re-bases the tick clock, so the entire paused interval is excluded
 * and phase progress freezes without a jump. All time entry points accept an
 * explicit `nowMs` and default to the injected [clock]; tests drive a fake
 * clock deterministically.
 */
class BreathSession(
    val config: SessionConfig,
    private val clock: Clock = SystemClock,
    private val calendar: CloudbreathCalendar = CloudbreathCalendar(),
) {
    var status: SessionStatus = SessionStatus.READY
        private set

    /** Accumulated RUNNING active milliseconds (the only rhythm clock). */
    var activeElapsedMs: Long = 0L
        private set

    var startedAtEpochMs: Long? = null
        private set

    var endedAtEpochMs: Long? = null
        private set

    /** True for timer-reached-plan completion; false for early recorded end. */
    var completedNaturally: Boolean = false
        private set

    /** Check-in produced at completion / early end; null while active or READY. */
    var checkIn: CheckIn? = null
        private set

    private var lastTickMs: Long = 0L

    val plannedMs: Long get() = config.plannedMs

    /** Current rhythm frame derived from the frozen-or-running active time. */
    val frame: BreathFrame
        get() = BreathTimeline.frame(config.mode, activeElapsedMs, plannedMs)

    /** READY -> RUNNING (gaze-pinch / Start / Space). */
    fun start(nowMs: Long = clock.nowMillis()) {
        require(status == SessionStatus.READY) { "start() requires READY, was $status" }
        beginRun(nowMs)
    }

    /**
     * "Play again" from COMPLETED (or any state): same configuration, fresh
     * timing, immediately RUNNING (SPEC 4.2 「再来一次」).
     */
    fun restart(nowMs: Long = clock.nowMillis()) {
        resetTiming()
        beginRun(nowMs)
    }

    /** "Done" on the completion panel -> back to READY with cleared timing. */
    fun resetToReady() {
        status = SessionStatus.READY
        resetTiming()
    }

    /** RUNNING -> PAUSED, flushing the final active delta. No-op otherwise. */
    fun pause(nowMs: Long = clock.nowMillis()) {
        if (status != SessionStatus.RUNNING) return
        val delta = nowMs - lastTickMs
        lastTickMs = nowMs
        if (delta > 0L) applyActiveDelta(delta, nowMs)
        // applyActiveDelta may have reached the plan and completed naturally.
        if (status == SessionStatus.RUNNING) {
            status = SessionStatus.PAUSED
        }
    }

    /** PAUSED -> RUNNING; the paused wall gap is deliberately not counted. */
    fun resume(nowMs: Long = clock.nowMillis()) {
        if (status != SessionStatus.PAUSED) return
        lastTickMs = nowMs
        status = SessionStatus.RUNNING
    }

    /**
     * Frame tick while RUNNING. The UI loop calls this with the frame
     * timestamp; deltas are clamped by the planned duration. Ticks in any
     * other state are ignored (paused clock stays frozen).
     */
    fun tick(nowMs: Long = clock.nowMillis()) {
        if (status != SessionStatus.RUNNING) return
        val delta = nowMs - lastTickMs
        lastTickMs = nowMs
        if (delta > 0L) applyActiveDelta(delta, nowMs)
    }

    /**
     * Equivalent start/pause/resume action for the gaze-on-cloud pinch and
     * the Space/Enter key path. COMPLETED is a terminal panel state here.
     */
    fun toggle(nowMs: Long = clock.nowMillis()) {
        when (status) {
            SessionStatus.READY -> start(nowMs)
            SessionStatus.RUNNING -> pause(nowMs)
            SessionStatus.PAUSED -> resume(nowMs)
            SessionStatus.COMPLETED -> Unit
        }
    }

    /**
     * End-confirmed early finish ("结束并记录"). Produces a
     * [CheckIn] with `completed=false` and the current active duration.
     * If the flush happens to reach the planned duration first, the session
     * completes naturally and that record is returned instead.
     *
     * @throws IllegalStateException when called from READY / COMPLETED.
     */
    fun finishEarly(nowMs: Long = clock.nowMillis()): CheckIn {
        if (status != SessionStatus.RUNNING && status != SessionStatus.PAUSED) {
            throw IllegalStateException("finishEarly() requires RUNNING/PAUSED, was $status")
        }
        if (status == SessionStatus.RUNNING) {
            val delta = nowMs - lastTickMs
            lastTickMs = nowMs
            if (delta > 0L) applyActiveDelta(delta, nowMs)
        }
        checkIn?.let { return it }
        return finish(nowMs, natural = false)
    }

    private fun beginRun(nowMs: Long) {
        startedAtEpochMs = nowMs
        lastTickMs = nowMs
        status = SessionStatus.RUNNING
    }

    private fun resetTiming() {
        activeElapsedMs = 0L
        startedAtEpochMs = null
        endedAtEpochMs = null
        completedNaturally = false
        checkIn = null
        lastTickMs = 0L
    }

    private fun applyActiveDelta(deltaMs: Long, nowMs: Long) {
        val next = activeElapsedMs + deltaMs
        if (next >= plannedMs) {
            activeElapsedMs = plannedMs
            finish(nowMs, natural = true)
        } else {
            activeElapsedMs = next
        }
    }

    private fun finish(nowMs: Long, natural: Boolean): CheckIn {
        status = SessionStatus.COMPLETED
        completedNaturally = natural
        endedAtEpochMs = nowMs
        val record = CheckInFactory.create(
            mode = config.mode,
            plannedMinutes = config.durationMinutes,
            activeElapsedMs = activeElapsedMs,
            startedAtEpochMs = startedAtEpochMs,
            endedAtEpochMs = nowMs,
            completed = natural,
            calendar = calendar,
        )
        checkIn = record
        return record
    }
}

/** UI-facing session status (SPEC 4.2 state diagram minus the confirm overlay). */
enum class SessionStatus {
    READY,
    RUNNING,
    PAUSED,
    COMPLETED,
}
