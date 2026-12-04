package io.github.boulea7.cloudbreath.screenshot

import io.github.boulea7.cloudbreath.core.AppLocale
import io.github.boulea7.cloudbreath.core.BreathMode
import io.github.boulea7.cloudbreath.core.Clock
import io.github.boulea7.cloudbreath.core.JournalRepository
import io.github.boulea7.cloudbreath.core.Phase
import io.github.boulea7.cloudbreath.core.SessionPrograms
import io.github.boulea7.cloudbreath.core.SessionStatus
import io.github.boulea7.cloudbreath.state.CloudbreathController
import java.time.LocalDate
import java.time.ZoneId

/**
 * Sample-state builders for the JVM store screenshots.
 *
 * The screenshots render the REAL internal Compose content composables with
 * state produced through the app's own [CloudbreathController] / domain
 * engine / [JournalRepository] / [io.github.boulea7.cloudbreath.core.JournalStats]
 * pipeline — no Android Context is attached, so SharedPreferences and the
 * journal file store stay null and every persistence path is a safe no-op.
 *
 *  - [readyController] is the genuine first-launch defaults (Simplified
 *    Chinese, Resonant mode, Rain soundscape on at 40%);
 *  - [inhaleController] drives a real 4-7-8 session with an injected clock
 *    and parks it 2.8 s into the 4 s inhale phase (label 吸气, countdown 2,
 *    cloud expanded);
 *  - [programController] drives the bedtime sequence past its 3-minute
 *    boundary and parks 2.8 s into the 4-7-8 second segment (序列 2/2 capsule);
 *  - [settingsController] configures the three-channel soundscape mix so the
 *    scrolled settings panel shows Rain / Forest birds / Wind with volumes;
 *  - [journalController] runs 22 real sessions across 12 consecutive days
 *    ending today, so the calendar shows a 12-day streak and all five
 *    intensity tiers plus recent records.
 */
object StoreScreenFixtures {

    /** Deterministic clock the controller's session engine reads. */
    class MutableClock(var now: Long) : Clock {
        override fun nowMillis(): Long = now
    }

    private val zone: ZoneId = ZoneId.systemDefault()

    /** Fresh controller with production default settings, optionally English. */
    fun readyController(locale: AppLocale = AppLocale.ZH_CN): CloudbreathController {
        val controller = newController(MutableClock(System.currentTimeMillis()))
        controller.updateSettings { it.copy(locale = locale) }
        return controller
    }

    /**
     * Real RUNNING session mid-inhale. The fake clock starts at 10:00 local
     * and advances [INHALE_ELAPSED_MS] after start; the controller's pump
     * then computes the frame through [io.github.boulea7.cloudbreath.core.BreathTimeline].
     */
    fun inhaleController(): CloudbreathController {
        val startEpoch = LocalDate.now(zone).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val clock = MutableClock(startEpoch)
        val controller = newController(clock)
        controller.updateSettings {
            it.copy(
                lastMode = BreathMode.FOUR_SEVEN_EIGHT,
                lastDurationMinutes = 5,
                reduceMotion = false,
            )
        }
        controller.startSession()
        clock.now = startEpoch + INHALE_ELAPSED_MS
        controller.pump()

        check(controller.sessionStatus == SessionStatus.RUNNING) {
            "fixture inhale session must be RUNNING, was ${controller.sessionStatus}"
        }
        check(controller.frame?.phase == Phase.INHALE) {
            "fixture frame must be INHALE, was ${controller.frame?.phase}"
        }
        return controller
    }

    /**
     * Real RUNNING guided sequence parked 2.8 s into the second segment of
     * the bedtime program (RESONANT 3 min -> 4-7-8 5 min). The fake clock
     * starts at 10:00 local and advances exactly past the 180 s segment
     * boundary plus [PROGRAM_SECOND_SEGMENT_ELAPSED_MS]; the frame must report
     * segmentIndex=1 / FOUR_SEVEN_EIGHT / INHALE (countdown 2) and the stage
     * renders the 序列 2/2 indicator capsule.
     */
    fun programController(): CloudbreathController {
        val startEpoch = LocalDate.now(zone).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val clock = MutableClock(startEpoch)
        val controller = newController(clock)
        controller.updateSettings {
            it.copy(
                lastProgramId = SessionPrograms.BEDTIME_ID,
                lastMode = BreathMode.RESONANT,
                lastDurationMinutes = 5,
            )
        }
        controller.startSession()
        clock.now = startEpoch + PROGRAM_FIRST_SEGMENT_MS + PROGRAM_SECOND_SEGMENT_ELAPSED_MS
        controller.pump()

        check(controller.sessionStatus == SessionStatus.RUNNING) {
            "program fixture session must be RUNNING, was ${controller.sessionStatus}"
        }
        check(controller.frame?.segmentIndex == 1) {
            "program fixture frame must be on segment 1, was ${controller.frame?.segmentIndex}"
        }
        check(controller.frame?.segmentCount == 2) {
            "program fixture frame must report 2 segments, was ${controller.frame?.segmentCount}"
        }
        check(controller.frame?.mode == BreathMode.FOUR_SEVEN_EIGHT) {
            "program fixture frame must be FOUR_SEVEN_EIGHT, was ${controller.frame?.mode}"
        }
        check(controller.frame?.phase == Phase.INHALE) {
            "program fixture frame must be INHALE, was ${controller.frame?.phase}"
        }
        return controller
    }

    /** Settings state showcasing the full three-channel ambient mix. */
    fun settingsController(): CloudbreathController {
        val controller = newController(MutableClock(System.currentTimeMillis()))
        controller.updateSettings {
            it.copy(
                locale = AppLocale.ZH_CN,
                reduceTransparency = false,
                rain = it.rain.copy(enabled = true, volume = 0.45f),
                birds = it.birds.copy(enabled = true, volume = 0.60f),
                wind = it.wind.copy(enabled = true, volume = 0.35f),
                cueSoundEnabled = true,
                cueVolume = 0.35f,
            )
        }
        return controller
    }

    /**
     * Journal with [STREAK_DAYS] consecutive checked days ending today. Each
     * entry in [DAY_PLANS] is one natural session whose planned duration in
     * minutes is run to completion through the controller (fake-clock advance
     * + pump), producing real [io.github.boulea7.cloudbreath.core.CheckIn]
     * records, repository snapshots and stats. Day totals span the calendar
     * tiers 1..4 (1 / 5-9 / 10-19 / >=20 counted minutes).
     */
    fun journalController(): CloudbreathController {
        val today = LocalDate.now(zone)
        val clock = MutableClock(epochAt(today.minusDays((STREAK_DAYS - 1).toLong()), 19, 0))
        val repo = JournalRepository(store = null)
        val controller = CloudbreathController(
            injectedClock = clock,
            testRepository = repo,
            // Run main-thread posts synchronously (the journal snapshot publish).
            testMainPoster = { runnable -> runnable.run() },
        )

        var sessionOrdinal = 0
        DAY_PLANS.forEachIndexed { dayIndex, plannedMinutesList ->
            val dayOffset = (STREAK_DAYS - 1 - dayIndex).toLong()
            val date = today.minusDays(dayOffset)
            plannedMinutesList.forEachIndexed { sessionIndex, minutes ->
                // Stagger sessions within the day so recent-record ordering and
                // ids are deterministic and each end instant is distinct.
                clock.now = epochAt(date, 19, 0) + sessionIndex * 3_600_000L
                val mode = BREATH_MODES[sessionOrdinal % BREATH_MODES.size]
                controller.selectMode(mode)
                controller.selectDurationMinutes(minutes)
                controller.startSession()
                // Cross the planned duration with a small overshoot so the
                // half-open timeline settles the natural completion exactly.
                clock.now = clock.now + minutes * 60_000L + COMPLETION_OVERSHOOT_MS
                controller.pump()
                check(controller.sessionStatus == SessionStatus.COMPLETED) {
                    "fixture session $sessionOrdinal ($minutes min) did not complete: ${controller.sessionStatus}"
                }
                sessionOrdinal += 1
            }
        }

        val view = controller.journalView
        check(view.checkIns.size == TOTAL_SESSIONS) {
            "expected $TOTAL_SESSIONS seeded check-ins, got ${view.checkIns.size}"
        }
        check(view.stats?.streak == STREAK_DAYS) {
            "expected streak $STREAK_DAYS, got ${view.stats?.streak}"
        }
        return controller
    }

    private fun newController(clock: MutableClock): CloudbreathController =
        CloudbreathController(
            injectedClock = clock,
            testRepository = JournalRepository(store = null),
            testMainPoster = { runnable -> runnable.run() },
        )

    private fun epochAt(date: LocalDate, hour: Int, minute: Int): Long =
        date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

    /** 2.8 s into the 4 s 4-7-8 inhale: countdown ceil(1200/1000) = 2. */
    private const val INHALE_ELAPSED_MS: Long = 2_800L

    /** Bedtime program first segment (RESONANT 3 min) boundary. */
    private const val PROGRAM_FIRST_SEGMENT_MS: Long = 180_000L

    /** 2.8 s into the bedtime program's second 4-7-8 segment (inhale countdown 2). */
    private const val PROGRAM_SECOND_SEGMENT_ELAPSED_MS: Long = 2_800L

    private const val COMPLETION_OVERSHOOT_MS: Long = 250L
    const val STREAK_DAYS: Int = 12
    const val TOTAL_SESSIONS: Int = 22

    /** Oldest day (offset 11) -> today (offset 0); values are planned minutes per session. */
    private val DAY_PLANS: List<List<Int>> = listOf(
        listOf(3),            // 11 days ago: 3 min  -> tier 1
        listOf(5),            // 10 days ago: 5 min  -> tier 2
        listOf(3, 3),         // 9 days ago: 6 min   -> tier 2
        listOf(5, 5),         // 8 days ago: 10 min  -> tier 3
        listOf(3, 5),         // 7 days ago: 8 min   -> tier 2
        listOf(10),           // 6 days ago: 10 min  -> tier 3
        listOf(5, 5, 5),      // 5 days ago: 15 min  -> tier 3
        listOf(10, 10),       // 4 days ago: 20 min  -> tier 4
        listOf(5, 10),        // 3 days ago: 15 min  -> tier 3
        listOf(10, 10, 10),   // 2 days ago: 30 min  -> tier 4
        listOf(5, 5),         // yesterday: 10 min   -> tier 3
        listOf(5),            // today: 5 min        -> tier 2 (streak includes today)
    )

    private val BREATH_MODES: List<BreathMode> = listOf(
        BreathMode.FOUR_SEVEN_EIGHT,
        BreathMode.BOX,
        BreathMode.RESONANT,
    )
}
