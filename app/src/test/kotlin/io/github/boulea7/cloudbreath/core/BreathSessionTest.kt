package io.github.boulea7.cloudbreath.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/** Deterministic clock driven by tests. */
private class FakeClock(var now: Long) : Clock {
    override fun nowMillis(): Long = now
}

/**
 * BreathSession state machine and timing rules:
 * start/pause/resume/tick, paused time excluded, natural completion, early
 * finish with the 60-second rule data, restart/reset and cross-day attribution.
 */
class BreathSessionTest {

    private val utcCalendar = CloudbreathCalendar(ZoneId.of("UTC"))

    private fun session(
        mode: BreathMode = BreathMode.BOX,
        durationMinutes: Int = 5,
        clock: FakeClock = FakeClock(1_700_000_000_000L),
        calendar: CloudbreathCalendar = utcCalendar,
    ): BreathSession = BreathSession(
        config = SessionConfig(mode = mode, durationMinutes = durationMinutes),
        clock = clock,
        calendar = calendar,
    )

    @Test
    fun startsInReadyAndStartEntersRunning() {
        val clock = FakeClock(1_000L)
        val s = session(clock = clock)
        assertEquals(SessionStatus.READY, s.status)
        assertEquals(0L, s.activeElapsedMs)
        assertNull(s.startedAtEpochMs)

        s.start()
        assertEquals(SessionStatus.RUNNING, s.status)
        assertEquals(1_000L, s.startedAtEpochMs)
        assertNull(s.checkIn)
    }

    @Test
    fun startFromNonReadyThrows() {
        val s = session()
        s.start()
        assertThrows(IllegalArgumentException::class.java) { s.start() }
    }

    @Test
    fun tickAccumulatesOnlyRunningDeltasAndDrivesPhase() {
        val clock = FakeClock(0L)
        val s = session(mode = BreathMode.BOX, clock = clock)
        s.start() // t=0, lastTick=0

        clock.now = 1_000L
        s.tick()
        assertEquals(1_000L, s.activeElapsedMs)
        assertEquals(Phase.INHALE, s.frame.phase)

        clock.now = 4_000L
        s.tick() // cumulative 4000 -> exact boundary -> HOLD_IN start
        assertEquals(4_000L, s.activeElapsedMs)
        assertEquals(Phase.HOLD_IN, s.frame.phase)
        assertEquals(0L, s.frame.phaseElapsedMs)
    }

    @Test
    fun pauseFlushesDeltaAndFreezesPhase() {
        val clock = FakeClock(0L)
        val s = session(mode = BreathMode.BOX, clock = clock)
        s.start()

        clock.now = 2_000L
        s.tick() // 2 s into inhale

        clock.now = 2_500L
        s.pause() // flush 500 ms -> 2500 active
        assertEquals(SessionStatus.PAUSED, s.status)
        assertEquals(2_500L, s.activeElapsedMs)
        val frozenFrame = s.frame
        assertEquals(Phase.INHALE, frozenFrame.phase)
        assertEquals(2_500L, frozenFrame.phaseElapsedMs)
        assertEquals(1_500L, frozenFrame.phaseRemainingMs)

        // Wall clock jumps a full minute while paused; ticks are ignored and
        // the frame does not move.
        clock.now = 62_500L
        s.tick()
        assertEquals(SessionStatus.PAUSED, s.status)
        assertEquals(2_500L, s.activeElapsedMs)
        assertEquals(frozenFrame.phaseRemainingMs, s.frame.phaseRemainingMs)
    }

    @Test
    fun resumeReBasesClockSoPausedGapIsNotCounted() {
        val clock = FakeClock(0L)
        val s = session(mode = BreathMode.BOX, clock = clock)
        s.start()

        clock.now = 1_000L
        s.tick() // active 1000

        clock.now = 2_000L
        s.pause() // active 2000, paused at t=2000

        clock.now = 62_000L // 60 s paused gap
        s.resume() // re-base lastTick to 62000
        assertEquals(SessionStatus.RUNNING, s.status)

        clock.now = 63_000L
        s.tick() // only 1000 ms of running time added
        assertEquals(3_000L, s.activeElapsedMs)
        // Phase progress continues seamlessly at 3/4 of the inhale.
        assertEquals(Phase.INHALE, s.frame.phase)
        assertEquals(3_000L, s.frame.phaseElapsedMs)
        assertEquals(1_000L, s.frame.phaseRemainingMs)
        assertEquals(1, s.frame.phaseCountdownSeconds)
    }

    @Test
    fun pauseAndResumeNoOpInWrongStates() {
        val s = session()
        s.pause() // READY -> no-op
        assertEquals(SessionStatus.READY, s.status)
        s.resume() // READY -> no-op
        assertEquals(SessionStatus.READY, s.status)

        s.start()
        s.resume() // RUNNING -> no-op
        assertEquals(SessionStatus.RUNNING, s.status)
    }

    @Test
    fun toggleMapsPinchAndSpaceEquivalently() {
        val clock = FakeClock(0L)
        val s = session(clock = clock)
        s.toggle() // READY -> RUNNING
        assertEquals(SessionStatus.RUNNING, s.status)
        clock.now = 500L
        s.toggle() // RUNNING -> PAUSED
        assertEquals(SessionStatus.PAUSED, s.status)
        assertEquals(500L, s.activeElapsedMs)
        clock.now = 10_000L
        s.toggle() // PAUSED -> RUNNING (gap excluded, clock re-based)
        assertEquals(SessionStatus.RUNNING, s.status)
        clock.now = 10_500L
        s.tick() // 500 ms more running time
        assertEquals(1_000L, s.activeElapsedMs) // 500 before pause + 500 after
    }

    @Test
    fun naturalCompletionWritesCompletedCheckInAtPlannedDuration() {
        val clock = FakeClock(0L)
        val s = session(mode = BreathMode.RESONANT, durationMinutes = 3, clock = clock)
        s.start()

        // Six 30-second ticks = exactly 180 s planned.
        repeat(6) {
            clock.now += 30_000L
            s.tick()
        }

        assertEquals(SessionStatus.COMPLETED, s.status)
        assertTrue(s.completedNaturally)
        assertEquals(180_000L, s.activeElapsedMs)
        assertEquals(180_000L, s.endedAtEpochMs)

        val record = s.checkIn
        assertNotNull(record)
        record!!
        assertTrue(record.completed)
        assertEquals("resonant", record.mode)
        assertEquals(3, record.plannedMinutes)
        assertEquals(180, record.actualSeconds)
        assertEquals("1970-01-01", record.date) // epoch 180s in UTC
        assertEquals("ci-19700101-180000", record.id)
        assertTrue(record.lightsCalendarDay)
    }

    @Test
    fun completionCannotBeOverrunByLaterTicks() {
        val clock = FakeClock(0L)
        val s = session(durationMinutes = 3, clock = clock)
        s.start()
        repeat(10) {
            clock.now += 30_000L
            s.tick()
        }
        assertEquals(180_000L, s.activeElapsedMs)
        assertEquals(SessionStatus.COMPLETED, s.status)
        // Ticks after completion are ignored.
        val ended = s.endedAtEpochMs
        clock.now += 60_000L
        s.tick()
        assertEquals(ended, s.endedAtEpochMs)
        assertEquals(180_000L, s.activeElapsedMs)
    }

    @Test
    fun finishEarlyRecordsNotCompletedWithActiveSeconds() {
        val clock = FakeClock(0L)
        val s = session(mode = BreathMode.BOX, durationMinutes = 5, clock = clock)
        s.start()
        repeat(3) {
            clock.now += 30_000L
            s.tick() // 90 s active
        }

        val record = s.finishEarly(clock.now)
        assertEquals(SessionStatus.COMPLETED, s.status)
        assertFalse(s.completedNaturally)
        assertFalse(record.completed)
        assertEquals(90, record.actualSeconds)
        assertEquals(5, record.plannedMinutes)
        assertTrue(record.lightsCalendarDay) // >= 60
        assertEquals("1970-01-01", record.date)
    }

    @Test
    fun finishEarlyUnder60SecondsKeepsRecordButDoesNotLightDay() {
        val clock = FakeClock(0L)
        val s = session(durationMinutes = 5, clock = clock)
        s.start()
        clock.now = 45_000L
        s.tick()

        val record = s.finishEarly(clock.now)
        assertEquals(45, record.actualSeconds)
        assertFalse(record.completed)
        assertFalse(record.lightsCalendarDay)
    }

    @Test
    fun finishEarlyFromPausedExcludesPauseGap() {
        val clock = FakeClock(0L)
        val s = session(durationMinutes = 5, clock = clock)
        s.start()
        clock.now = 120_000L
        s.tick() // 120 s
        s.pause(clock.now)

        clock.now = 3_600_000L // paused for an hour
        val record = s.finishEarly(clock.now)
        assertEquals(120, record.actualSeconds)
        assertEquals(3_600_000L, record.endedAtEpochMs)
    }

    @Test
    fun finishEarlyFromReadyThrows() {
        val s = session()
        assertThrows(IllegalStateException::class.java) { s.finishEarly() }
    }

    @Test
    fun finishEarlyFlushReachingPlanBecomesNaturalCompletion() {
        val clock = FakeClock(0L)
        val s = session(durationMinutes = 3, clock = clock)
        s.start()
        // Five 30 s ticks -> 150 s active, still RUNNING.
        repeat(5) {
            clock.now += 30_000L
            s.tick()
        }
        assertEquals(SessionStatus.RUNNING, s.status)
        assertEquals(150_000L, s.activeElapsedMs)

        // The end-confirm action flushes the final 30 s; the timer reaches the
        // planned duration exactly, so the session completes naturally and the
        // returned record is the completed one (not an early record).
        clock.now += 30_000L
        val record = s.finishEarly(clock.now)
        assertEquals(SessionStatus.COMPLETED, s.status)
        assertTrue(s.completedNaturally)
        assertTrue(record.completed)
        assertEquals(180, record.actualSeconds)
        assertEquals(180_000L, s.activeElapsedMs)
    }

    @Test
    fun restartStartsFreshSameConfigAndResetReturnsToReady() {
        val clock = FakeClock(0L)
        val s = session(mode = BreathMode.FOUR_SEVEN_EIGHT, durationMinutes = 10, clock = clock)
        s.start()
        clock.now += 60_000L
        s.tick()
        s.finishEarly(clock.now)
        assertEquals(SessionStatus.COMPLETED, s.status)
        assertNotNull(s.checkIn)

        clock.now += 1_000L
        s.restart(clock.now)
        assertEquals(SessionStatus.RUNNING, s.status)
        assertEquals(0L, s.activeElapsedMs)
        assertNull(s.checkIn)
        assertNull(s.endedAtEpochMs)
        assertEquals(clock.now, s.startedAtEpochMs)
        assertEquals(BreathMode.FOUR_SEVEN_EIGHT, s.config.mode)
        assertEquals(10, s.config.durationMinutes)

        s.pause(clock.now + 5_000L)
        assertEquals(SessionStatus.PAUSED, s.status)
        s.resetToReady()
        assertEquals(SessionStatus.READY, s.status)
        assertEquals(0L, s.activeElapsedMs)
        assertNull(s.startedAtEpochMs)
        assertNull(s.checkIn)
    }

    @Test
    fun sessionCrossesMidnightAndAttributesCheckInToEndDay() {
        val zone = ZoneId.of("Asia/Shanghai")
        val calendar = CloudbreathCalendar(zone)
        // 2026-12-04 23:59:00 +08:00
        val start = LocalDate.of(2026, 12, 4)
            .atTime(23, 59, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
        val clock = FakeClock(start)
        val s = session(mode = BreathMode.RESONANT, durationMinutes = 3, clock = clock, calendar = calendar)
        s.start()

        // 4 x 30 s = 120 active seconds -> ends 2026-12-05 00:01:00 +08.
        repeat(4) {
            clock.now += 30_000L
            s.tick()
        }
        val endNow = clock.now
        val record = s.finishEarly(endNow)

        assertEquals("2026-12-05", record.date)
        assertEquals("ci-20261205-$endNow", record.id)
        assertEquals(120, record.actualSeconds)
        // The stats snapshot at the end instant counts the new day's streak.
        val stats = JournalStats.snapshot(listOf(record), endNow, calendar)
        assertEquals(1, stats.streak)
        assertEquals(2, stats.totalMinutes)
        assertEquals(1, stats.monthDays)
        assertEquals("2026-12", "${record.date.substring(0, 7)}")
    }

    @Test
    fun naturalSessionStartingBeforeMidnightCompletesOnNextDay() {
        val zone = ZoneId.of("UTC")
        val calendar = CloudbreathCalendar(zone)
        // 2026-12-31 23:58:30 UTC; a 3-minute session ends 2027-01-01 00:01:30.
        val start = LocalDate.of(2026, 12, 31)
            .atTime(23, 58, 30)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
        val clock = FakeClock(start)
        val s = session(durationMinutes = 3, clock = clock, calendar = calendar)
        s.start()
        repeat(6) {
            clock.now += 30_000L
            s.tick()
        }
        assertEquals(SessionStatus.COMPLETED, s.status)
        val record = s.checkIn!!
        assertTrue(record.completed)
        assertEquals("2027-01-01", record.date)
        assertEquals(180, record.actualSeconds)
    }

    @Test
    fun configNormalizationRejectsUnsupportedDuration() {
        assertEquals(5, SessionConfig.fromRaw("box", 7).durationMinutes)
        assertEquals(3, SessionConfig.fromRaw("478", 3).durationMinutes)
        assertEquals(BreathMode.RESONANT, SessionConfig.fromRaw("nope", null).mode)
        assertEquals(5, SessionConfig.fromRaw(null, null).durationMinutes)
        val valid = SessionConfig(mode = BreathMode.BOX, durationMinutes = 10).normalized()
        assertEquals(BreathMode.BOX, valid.mode)
        assertEquals(10, valid.durationMinutes)
        assertEquals(5, SessionConfig(durationMinutes = 99).normalized().durationMinutes)
    }

    @Test
    fun programConfigRunsSegmentsAndCheckInAttributesLastSegment() {
        val clock = FakeClock(0L)
        // The raw config carries the program id plus the placeholder 8 minutes;
        // normalized() resolves the program total and id.
        val config = SessionConfig(
            mode = BreathMode.RESONANT,
            durationMinutes = 8,
            programId = SessionPrograms.BEDTIME_ID,
        ).normalized()
        assertEquals(SessionPrograms.BEDTIME_ID, config.programId)
        assertEquals(SessionPrograms.BEDTIME.totalMinutes, config.durationMinutes)

        val s = BreathSession(config = config, clock = clock, calendar = utcCalendar)
        s.start() // t=0, lastTick=0

        // 182.8 s global: 2.8 s into the second (4-7-8) segment.
        clock.now = 182_800L
        s.tick()
        assertEquals(SessionStatus.RUNNING, s.status)
        assertEquals(182_800L, s.activeElapsedMs)
        assertEquals(1, s.frame.segmentIndex)
        assertEquals(2, s.frame.segmentCount)
        assertEquals(BreathMode.FOUR_SEVEN_EIGHT, s.frame.mode)
        assertEquals(Phase.INHALE, s.frame.phase)
        assertEquals(2, s.frame.phaseCountdownSeconds)

        // Drive the remaining time in 30 s ticks until the 8-minute plan settles.
        while (s.status == SessionStatus.RUNNING) {
            clock.now += 30_000L
            s.tick()
        }

        assertEquals(SessionStatus.COMPLETED, s.status)
        assertTrue(s.completedNaturally)
        assertEquals(480_000L, s.activeElapsedMs)
        val record = s.checkIn
        assertNotNull(record)
        record!!
        assertEquals(SessionPrograms.BEDTIME_ID, record.programId)
        // The finish instant is at the last segment -> 4-7-8.
        assertEquals("478", record.mode)
        assertEquals(8, record.plannedMinutes)
        assertTrue(record.completed)
    }

    @Test
    fun unknownProgramIdNormalizesBackToManualConfig() {
        val config = SessionConfig(
            mode = BreathMode.BOX,
            durationMinutes = 5,
            programId = "cal m46",
        ).normalized()
        assertNull(config.programId)
        assertEquals(BreathMode.BOX, config.mode)
        assertEquals(5, config.durationMinutes)
        // fromRaw passes the program id through untouched (normalization resolves it).
        assertEquals("bedtime", SessionConfig.fromRaw("resonant", 5, "bedtime").programId)
    }
}
