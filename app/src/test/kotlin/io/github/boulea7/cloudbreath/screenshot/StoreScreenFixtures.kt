package io.github.boulea7.cloudbreath.screenshot

import io.github.boulea7.cloudbreath.core.AppLocale
import io.github.boulea7.cloudbreath.core.BreathMode
import io.github.boulea7.cloudbreath.core.Clock
import io.github.boulea7.cloudbreath.core.CloudbreathSettings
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
 *    Chinese, Resonant mode, Rain soundscape on at 40%) with onboardingSeen
 *    pre-set so the regular ready frames stay unobstructed;
 *  - [onboardingController] is the same READY state with onboardingSeen=false
 *    for the three-step first-run guide screenshot;
 *  - [newProgramReadyController] is the same READY stage with the 15-minute
 *    深度睡眠 sequence selected, showcasing the five-chip FlowRow grid and
 *    the five duration tiers;
 *  - [inhaleController] drives a real 4-7-8 session with an injected clock
 *    and parks it 2.8 s into the 4 s inhale phase (label 吸气, countdown 2,
 *    cloud expanded);
 *  - [programController] drives the bedtime sequence past its 3-minute
 *    boundary and parks 2.8 s into the 4-7-8 second segment (序列 2/2 capsule);
 *  - [completedController] runs three real sessions across 2 days and ends on
 *    the natural-completion panel (3-day streak / 13 minutes / month days);
 *  - [pausedController] freezes the mid-inhale 4-7-8 session via pause;
 *  - [accessibilitySettingsController] shows the settings top with Chinese,
 *    opaque glass, large text and reduced motion;
 *  - [settingsSafetyEnController] is the same settings state in English,
 *    scrolled to the full Safety notes paragraph;
 *  - [emptyJournalController] is a fresh controller with no check-ins;
 *  - [emptyJournalEnController] is the same empty journal in English;
 *  - [readyLargeTextZhController] / [journalLargeTextZhController] use the
 *    1.3x largest text step for the large-text matrix frames;
 *  - [settingsController] configures the three-channel soundscape mix so the
 *    scrolled settings panel shows Rain / Forest birds / Wind with volumes;
 *  - [journalController] runs 22 real sessions across 12 consecutive days
 *    ending today, so the calendar shows a 12-day streak and all five
 *    intensity tiers plus recent records; [todayDayKey] feeds the
 *    initialSelectedDayKey seam for the day-detail frame;
 *  - [journalCompanionController] seeds the same journal and then parks a
 *    live 4-7-8 inhale so the journal companion bar mirrors 吸气 / 2 秒;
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
        // Store READY/deep-sleep/onboarding/large-text frames are static JVM
        // renders. reduceMotion removes the READY cloud's infinite preview
        // transition (BreathCloud gates it on status==READY && !reduceMotion).
        // Without it Roborazzi's paused looper keeps pumping Compose frames and
        // the capture only terminates when the worker heap OOM-kills the
        // animation coroutine (several minutes per frame, and fatal in the
        // full-suite fork). The reduced-motion pose is the same resting cloud
        // the 10.9 s preview starts from (READY_SCALE 0.92).
        controller.updateSettings {
            it.copy(locale = locale, onboardingSeen = true, reduceMotion = true)
        }
        return controller
    }

    /**
     * Fresh READY Chinese controller with the first-run guide still unseen:
     * renders [io.github.boulea7.cloudbreath.ui.FirstRunOnboardingCard] over
     * the stage (the card's primary action would start the first session).
     */
    fun onboardingController(): CloudbreathController =
        readyController(AppLocale.ZH_CN).also {
            it.updateSettings { current -> current.copy(onboardingSeen = false) }
        }

    /**
     * READY stage with the new 15-minute 深度睡眠 / Deep sleep sequence
     * selected (RESONANT 5 -> 4-7-8 10): the config grid shows all five
     * program chips with the deep-sleep chip solid brand blue and the
     * sequence caption under the grid.
     */
    fun newProgramReadyController(locale: AppLocale = AppLocale.ZH_CN): CloudbreathController =
        readyController(locale).also { it.selectProgram(SessionPrograms.DEEP_SLEEP_ID) }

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
     * Same settings state as [settingsController] but English locale, scrolled
     * to the bottom 使用提示 / Safety notes section for the EN safety frame.
     */
    fun settingsSafetyEnController(): CloudbreathController =
        settingsController().also { controller ->
            controller.updateSettings { current -> current.copy(locale = AppLocale.EN_US) }
        }

    /** Fresh controller with no sessions and English locale (empty EN journal). */
    fun emptyJournalEnController(): CloudbreathController =
        emptyJournalController().also { controller ->
            controller.updateSettings { current -> current.copy(locale = AppLocale.EN_US) }
        }

    /** READY Chinese stage at the largest text step (1.3x) for the large-text matrix. */
    fun readyLargeTextZhController(): CloudbreathController =
        readyController(AppLocale.ZH_CN).also { controller ->
            controller.updateSettings { current ->
                current.copy(textScale = CloudbreathSettings.TEXT_SCALE_LARGER)
            }
        }

    /** The seeded 12-day journal at the largest text step (1.3x) for the large-text calendar. */
    fun journalLargeTextZhController(): CloudbreathController =
        journalController().also { controller ->
            controller.updateSettings { current ->
                current.copy(textScale = CloudbreathSettings.TEXT_SCALE_LARGER)
            }
        }

    /** Canonical `yyyy-MM-dd` key for the fixture machine's current day (day-detail shot). */
    fun todayDayKey(): String = LocalDate.now(zone).toString()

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
        val controller = newJournalController(clock)
        seedTwelveDayJournal(controller, clock)

        val view = controller.journalView
        check(view.checkIns.size == TOTAL_SESSIONS) {
            "expected $TOTAL_SESSIONS seeded check-ins, got ${view.checkIns.size}"
        }
        check(view.stats?.streak == STREAK_DAYS) {
            "expected streak $STREAK_DAYS, got ${view.stats?.streak}"
        }
        return controller
    }

    /**
     * The same 12-day / 22-session journal as [journalController], followed by
     * a fresh real RUNNING 4-7-8 session parked 2.8 s into the 4 s inhale
     * (label 吸气, countdown 2, phase progress 0.7). The journal window's
     * companion strip reads this controller's live [CloudbreathController.frame]
     * — the exact same state source the main stage renders — while the
     * calendar keeps the full streak / trend / six-week grid.
     */
    fun journalCompanionController(): CloudbreathController {
        val today = LocalDate.now(zone)
        val clock = MutableClock(epochAt(today.minusDays((STREAK_DAYS - 1).toLong()), 19, 0))
        val controller = newJournalController(clock)
        seedTwelveDayJournal(controller, clock)
        check(controller.journalView.checkIns.size == TOTAL_SESSIONS) {
            "companion fixture expected $TOTAL_SESSIONS seeded check-ins"
        }

        // The seeding loop ends at today 19:05:00.250 after the last
        // natural completion; start the companion session from that clock.
        val companionStartMs = clock.now
        controller.updateSettings {
            // reduceMotion makes CompanionPulseDot compose its static branch
            // (the infinite pulse transition is then disposed), so the
            // Roborazzi capture settles instead of spinning the frame pump.
            it.copy(
                lastMode = BreathMode.FOUR_SEVEN_EIGHT,
                lastDurationMinutes = 5,
                reduceMotion = true,
            )
        }
        controller.startSession()
        clock.now = companionStartMs + INHALE_ELAPSED_MS
        controller.pump()

        check(controller.sessionStatus == SessionStatus.RUNNING) {
            "companion fixture session must be RUNNING, was ${controller.sessionStatus}"
        }
        check(controller.frame?.phase == Phase.INHALE) {
            "companion fixture frame must be INHALE, was ${controller.frame?.phase}"
        }
        check(controller.frame?.phaseCountdownSeconds == 2) {
            "companion fixture inhale countdown must be 2, was ${controller.frame?.phaseCountdownSeconds}"
        }
        return controller
    }

    /** In-memory repository + synchronous main poster, shared by journal fixtures. */
    private fun newJournalController(clock: MutableClock): CloudbreathController =
        CloudbreathController(
            injectedClock = clock,
            testRepository = JournalRepository(store = null),
            // Run main-thread posts synchronously (the journal snapshot publish).
            testMainPoster = { runnable -> runnable.run() },
        )

    /**
     * Runs [DAY_PLANS] as real completed sessions through [controller],
     * advancing [clock] deterministically. Shared by the plain calendar shot
     * and the companion-bar shot so both show identical journal data.
     */
    private fun seedTwelveDayJournal(controller: CloudbreathController, clock: MutableClock) {
        val today = LocalDate.now(zone)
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
    }

    /**
     * Three real natural sessions on 2 days ago / yesterday / today through the
     * controller pipeline (RESONANT 3 min, BOX 5 min, FOUR_SEVEN_EIGHT 5 min),
     * ending with the natural-completion panel. With the fixed machine date
     * 2026-12-04 the panel summary is streak 3 / total 13 minutes / month
     * days 3; around a month boundary only `natural` / non-null info is
     * asserted here and the PNG is inspected visually.
     */
    fun completedController(): CloudbreathController {
        val today = LocalDate.now(zone)
        val clock = MutableClock(epochAt(today.minusDays(2), 19, 0))
        val controller = CloudbreathController(
            injectedClock = clock,
            testRepository = JournalRepository(store = null),
            testMainPoster = { runnable -> runnable.run() },
        )

        val plan = listOf(
            Triple(today.minusDays(2), BreathMode.RESONANT, 3),
            Triple(today.minusDays(1), BreathMode.BOX, 5),
            Triple(today, BreathMode.FOUR_SEVEN_EIGHT, 5),
        )
        plan.forEach { (date, mode, minutes) ->
            clock.now = epochAt(date, 19, 0)
            controller.selectMode(mode)
            controller.selectDurationMinutes(minutes)
            controller.startSession()
            // Cross the planned duration with a small overshoot so the
            // half-open timeline settles the natural completion exactly.
            clock.now = clock.now + minutes * 60_000L + COMPLETION_OVERSHOOT_MS
            controller.pump()
            check(controller.sessionStatus == SessionStatus.COMPLETED) {
                "completed fixture $mode/${minutes}min did not complete: ${controller.sessionStatus}"
            }
        }

        check(controller.completionInfo != null && controller.completionInfo!!.natural) {
            "completed fixture must expose a natural completion panel"
        }
        return controller
    }

    /** The [inhaleController] state frozen by a real pause: PAUSED + INHALE. */
    fun pausedController(): CloudbreathController {
        val controller = inhaleController()
        controller.pauseSession()
        check(controller.sessionStatus == SessionStatus.PAUSED) {
            "paused fixture must be PAUSED, was ${controller.sessionStatus}"
        }
        check(controller.frame?.phase == Phase.INHALE) {
            "paused fixture frame must stay INHALE, was ${controller.frame?.phase}"
        }
        return controller
    }

    /** Settings top in the accessibility showcase: Chinese, opaque glass, large text, reduced motion. */
    fun accessibilitySettingsController(): CloudbreathController {
        val controller = settingsController()
        controller.updateSettings { current ->
            current.copy(
                locale = AppLocale.ZH_CN,
                reduceTransparency = true,
                textScale = CloudbreathSettings.TEXT_SCALE_LARGE,
                reduceMotion = true,
            )
        }
        return controller
    }

    /** Fresh controller with no sessions: empty journal state + empty current-month calendar. */
    fun emptyJournalController(): CloudbreathController =
        newController(MutableClock(System.currentTimeMillis()))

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
