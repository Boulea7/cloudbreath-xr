package io.github.boulea7.cloudbreath.state

import io.github.boulea7.cloudbreath.core.AppLocale
import io.github.boulea7.cloudbreath.core.BreathMode
import io.github.boulea7.cloudbreath.core.BreathPatterns
import io.github.boulea7.cloudbreath.core.Clock
import io.github.boulea7.cloudbreath.core.CloudbreathCalendar
import io.github.boulea7.cloudbreath.core.CloudbreathSettings
import io.github.boulea7.cloudbreath.core.JournalCodec
import io.github.boulea7.cloudbreath.core.JournalRepository
import io.github.boulea7.cloudbreath.core.JournalStats
import io.github.boulea7.cloudbreath.core.JournalStore
import io.github.boulea7.cloudbreath.core.SessionPrograms
import io.github.boulea7.cloudbreath.core.SessionStatus
import io.github.boulea7.cloudbreath.i18n.CloudbreathStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Collections
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/**
 * 30-minute contest soak, compressed into a deterministic pure-JVM simulation.
 *
 * The real headset soak is a human-run 30-minute protocol (see
 * `docs/SOAK_CHECKLIST.md`); this test is the automated counterpart that drives
 * the app's actual core/state machines — [CloudbreathController],
 * [io.github.boulea7.cloudbreath.core.BreathSession],
 * [io.github.boulea7.cloudbreath.core.BreathTimeline],
 * [JournalRepository] / [JournalStore] / [JournalCodec] and
 * [JournalWriteQueue] — through **46 simulated minutes** (2 760 one-second
 * steps, >= the required 45) with a fixed-seed action stream:
 *
 *  - seeded user actions roughly every simulated second (config tweaks, mode /
 *    duration / program selection, volume / toggle changes, locale switches);
 *  - session starts, natural completions (clock advanced across the plan),
 *    pauses / resumes (paused wall time excluded), and confirmed early ends;
 *  - periodic forced persistence flushes with save -> reload round-trip
 *    equality through the real atomic [JournalStore] + [JournalCodec];
 *  - one "clear all journal data" mid-soak through the serialized write queue.
 *
 * Every step asserts the state-machine invariants and normalized settings; at
 * checkpoints it asserts every projection stays inside its named cap
 * (recent list [BreathPatterns.MAX_RECENT_RECORDS] = 20, calendar grid 42
 * cells, trend 7 bars, settings ranges) and that counters never go negative.
 * The whole scenario runs in a few seconds on the JVM (well under 20 s).
 *
 * No Android Context / Robolectric is involved: the controller's clock,
 * repository, write queue and main poster are injected seams (the same seams
 * used by [CloudbreathControllerCompletionTest]).
 */
class SoakSimulationTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    /** Deterministic fake clock starting at 2026-12-04 10:00:00 +08:00. */
    private class FakeClock(var now: Long) : Clock {
        override fun nowMillis(): Long = now
    }

    private data class SoakResult(
        val finalRecords: Int,
        val totalCommitted: Int,
        val naturalCompletions: Int,
        val earlyEnds: Int,
        val localeSwitches: Int,
        val pauseCount: Int,
        val resumeCount: Int,
        val playAgainCount: Int,
        val checkpoints: Int,
        val clearPerformed: Boolean,
        val persistErrors: List<Throwable>,
        val elapsedMs: Long,
        val finalRecordIds: List<String>,
    )

    @Test
    fun fortySixMinuteSeededSoakKeepsInvariantsBoundsAndRoundTrips() {
        val startedNano = System.nanoTime()
        val result = simulate(SEED, File(tempFolder.root, "soak-main"))
        val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedNano)

        assertTrue(
            "soak simulation must finish in < 20 s, took ${elapsedMs} ms",
            elapsedMs < 20_000L,
        )
        assertTrue("no persistence errors during soak", result.persistErrors.isEmpty())
        assertTrue("soak must run at least one natural completion", result.naturalCompletions >= 1)
        assertTrue("soak must run at least one early end", result.earlyEnds >= 1)
        assertTrue("soak must switch language", result.localeSwitches >= 10)
        assertTrue("soak must pause sessions", result.pauseCount >= 1)
        assertTrue("soak must resume paused sessions", result.resumeCount >= 1)
        assertTrue("soak must perform persistence checkpoints", result.checkpoints >= 8)
        assertTrue("soak must exercise clear-journal once", result.clearPerformed)
        // The post-clear journal plus every round-trip must agree; ids unique.
        assertEquals(result.finalRecords, result.finalRecordIds.distinct().size)

        println(
            "SOAK_RESULT seed=$SEED simMinutes=46 elapsedMs=$elapsedMs " +
                "committed=${result.totalCommitted} natural=${result.naturalCompletions} " +
                "early=${result.earlyEnds} localeSwitches=${result.localeSwitches} " +
                "pauses=${result.pauseCount}/resumes=${result.resumeCount} " +
                "playAgain=${result.playAgainCount} checkpoints=${result.checkpoints} " +
                "finalRecords=${result.finalRecords} persistErrors=${result.persistErrors.size}",
        )
    }

    @Test
    fun sameSeedProducesIdenticalJournalHistory() {
        // Determinism contract: the fixed seed + fake clock must reproduce the
        // exact record sequence across two independent (shorter) runs.
        val run1 = simulate(SEED, File(tempFolder.root, "soak-det-1"), seconds = 600)
        val run2 = simulate(SEED, File(tempFolder.root, "soak-det-2"), seconds = 600)
        assertEquals(run1.finalRecordIds, run2.finalRecordIds)
        assertEquals(run1.naturalCompletions, run2.naturalCompletions)
        assertEquals(run1.earlyEnds, run2.earlyEnds)
    }

    private fun simulate(seed: Long, rootDir: File, seconds: Int = SIMULATED_SECONDS): SoakResult {
        val rng = Random(seed)
        val clock = FakeClock(START_EPOCH_MS)
        val calendar = CloudbreathCalendar()
        val journalFile = File(rootDir, "cloudbreath/journal.json")
        val store = JournalStore(journalFile, clock)
        val repo = JournalRepository(store, clock)
        val persistErrors = Collections.synchronizedList(mutableListOf<Throwable>())
        val queue = JournalWriteQueue(
            persist = { data -> repo.saveJournalData(data) },
            onPersistError = { t -> persistErrors.add(t) },
            coalesceDelayMs = 1L,
            flushTimeoutMs = 8_000L,
        )
        val controller = CloudbreathController(
            injectedClock = clock,
            testRepository = repo,
            testWriteQueue = queue,
            testMainPoster = { runnable -> runnable.run() },
        )

        var totalCommitted = 0
        var naturalCompletions = 0
        var earlyEnds = 0
        var localeSwitches = 0
        var pauseCount = 0
        var resumeCount = 0
        var playAgainCount = 0
        var checkpoints = 0
        var clearPerformed = false

        var readyUntilStep = 0
        var nextLocaleSwitchStep = 12 + rng.nextInt(20)
        var currentPlanMs = 0L
        var earlyAfterMs = Long.MAX_VALUE
        var endConfirmOpenAt = -1
        var endConfirmWillConfirm = true
        var lastRevision = 0
        var lastStatus = SessionStatus.READY

        fun waitUntil(condition: () -> Boolean): Boolean {
            val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(3_000L)
            while (System.nanoTime() < deadline) {
                if (condition()) return true
                Thread.sleep(2L)
            }
            return condition()
        }

        fun assertSettingsBounded() {
            val s = controller.settings
            assertTrue("cueVolume bounded", s.cueVolume in 0f..1f)
            assertTrue("rain volume bounded", s.rain.volume in 0f..1f)
            assertTrue("birds volume bounded", s.birds.volume in 0f..1f)
            assertTrue("wind volume bounded", s.wind.volume in 0f..1f)
            assertTrue("textScale snapped", s.textScale in CloudbreathSettings.TEXT_SCALE_STEPS)
            assertTrue("locale valid", s.locale in AppLocale.entries)
            assertTrue(
                "duration option or program total",
                s.lastDurationMinutes in BreathPatterns.DURATION_OPTIONS_MINUTES ||
                    SessionPrograms.byId(s.lastProgramId) != null,
            )
        }

        fun assertProjectionBounds() {
            val records = repo.checkIns
            // The UI recent window is capped by the named constant.
            val recent = JournalStats.recent(records)
            assertTrue("recent list capped at ${BreathPatterns.MAX_RECENT_RECORDS}",
                recent.size <= BreathPatterns.MAX_RECENT_RECORDS)
            assertEquals(
                minOf(records.size, BreathPatterns.MAX_RECENT_RECORDS),
                recent.size,
            )
            val today = calendar.today(clock.nowMillis())
            val grid = JournalStats.monthGrid(today.year, today.monthValue, records, today)
            assertEquals("calendar grid is always 42 cells", CalendarMonth_GRID_CELLS, grid.cells.size)
            assertTrue("calendar has 6 weeks", grid.weeks.size == 6)
            grid.cells.forEach { cell ->
                assertTrue("tier in 0..4", cell.tier in 0..4)
            }
            val trend = JournalStats.last7DayMinutes(records, today)
            assertEquals("trend has 7 bars", 7, trend.size)
            assertTrue("trend minutes non-negative", trend.all { it >= 0 })
            val stats = JournalStats.snapshot(records, clock.nowMillis(), calendar)
            assertTrue("streak non-negative", stats.streak >= 0)
            assertTrue("totalMinutes non-negative", stats.totalMinutes >= 0)
            assertEquals("sessionCount equals record count", records.size, stats.sessionCount)
            assertTrue("monthDays non-negative", stats.monthDays >= 0)
            assertTrue("dayMinutes values non-negative", stats.dayMinutes.values.all { it >= 0 })
            records.forEach { record ->
                assertTrue("actualSeconds non-negative", record.actualSeconds >= 0)
                assertTrue(
                    "actualSeconds never exceeds planned minutes",
                    record.actualSeconds <= record.plannedMinutes * 60,
                )
                assertTrue(
                    "plannedMinutes is a supported manual/program length",
                    record.plannedMinutes in SUPPORTED_PLAN_MINUTES,
                )
            }
            // The controller's published snapshot must be the same list.
            assertEquals(records, controller.journalView.checkIns)
            assertTrue("revision monotonic", controller.journalView.revision >= lastRevision)
            lastRevision = controller.journalView.revision
            assertTrue("haptic signal non-negative", controller.completionHapticSignal >= 0)
        }

        fun verifyRoundTrip() {
            val reloadedStore = JournalStore(journalFile, clock)
            val reloadedRepo = JournalRepository(reloadedStore, clock)
            reloadedRepo.load()
            assertEquals(
                "save/load round-trip must preserve every check-in",
                repo.checkIns,
                reloadedRepo.checkIns,
            )
            // Direct codec round-trip of the current document as well.
            val document = repo.toJournalData(clock.nowMillis())
            val codecRoundTrip = JournalCodec.fromJson(JournalCodec.toJson(document))
            assertEquals(document.checkIns, codecRoundTrip.checkIns)
        }

        fun flushAndRoundTrip() {
            // Production onStop path: cancels the coalesce window and waits for
            // the atomic write of the latest document.
            controller.onActivityStopped()
            verifyRoundTrip()
            checkpoints += 1
        }

        // `seconds` one-second steps (the main run is 46 minutes >= 45).
        val stepCount = seconds
        for (step in 0 until stepCount) {
            clock.now += 1_000L
            val statusBefore = controller.sessionStatus

            // Seeded language switches on a jittered cadence, in every state.
            if (step >= nextLocaleSwitchStep) {
                controller.toggleLocale()
                localeSwitches += 1
                nextLocaleSwitchStep = step + 18 + rng.nextInt(42)
                // The bilingual copy must stay resolvable after every switch.
                assertTrue(
                    CloudbreathStrings.forLocale(controller.settings.locale).journalTitle.isNotBlank(),
                )
            }

            when (statusBefore) {
                SessionStatus.READY -> {
                    if (step < readyUntilStep) {
                        // Idle configuration fiddling between sessions.
                        if (rng.nextFloat() < 0.35f) {
                            randomConfigTweak(controller, rng)
                        }
                    } else {
                        // Start a seeded session plan.
                        val roll = rng.nextInt(100)
                        when {
                            roll < 34 -> {
                                val mode = BreathMode.entries[rng.nextInt(BreathMode.entries.size)]
                                val minutes = BreathPatterns.DURATION_OPTIONS_MINUTES[
                                    rng.nextInt(BreathPatterns.DURATION_OPTIONS_MINUTES.size)
                                ]
                                controller.selectMode(mode)
                                controller.selectDurationMinutes(minutes)
                                currentPlanMs = minutes * 60_000L
                                earlyAfterMs = Long.MAX_VALUE // natural run to plan
                            }
                            roll < 68 -> {
                                val mode = BreathMode.entries[rng.nextInt(BreathMode.entries.size)]
                                val minutes = BreathPatterns.DURATION_OPTIONS_MINUTES[
                                    rng.nextInt(BreathPatterns.DURATION_OPTIONS_MINUTES.size)
                                ]
                                controller.selectMode(mode)
                                controller.selectDurationMinutes(minutes)
                                currentPlanMs = minutes * 60_000L
                                earlyAfterMs = (6 + rng.nextInt(90)) * 1_000L // 6..95 active s
                            }
                            else -> {
                                val program = SessionPrograms.ALL[rng.nextInt(SessionPrograms.ALL.size)]
                                controller.selectProgram(program.id)
                                currentPlanMs = program.totalMinutes * 60_000L
                                earlyAfterMs = Long.MAX_VALUE // program runs its full sequence
                            }
                        }
                        controller.startSession()
                        readyUntilStep = step + 1
                    }
                }

                SessionStatus.RUNNING -> {
                    // Live settings tweaks are allowed while locked for mode/duration
                    // but volumes / toggles / locale apply immediately.
                    if (rng.nextFloat() < 0.05f) {
                        randomSoundTweak(controller, rng)
                    }
                    val frame = controller.frame
                    val activeMs = frame?.activeElapsedMs ?: 0L
                    if (endConfirmOpenAt < 0 && earlyAfterMs != Long.MAX_VALUE && activeMs >= earlyAfterMs) {
                        controller.requestEnd()
                        endConfirmOpenAt = step
                        endConfirmWillConfirm = rng.nextFloat() < 0.85f
                    } else if (endConfirmOpenAt < 0 && rng.nextFloat() < 0.02f) {
                        controller.pauseSession()
                        pauseCount += 1
                    }
                }

                SessionStatus.PAUSED -> {
                    if (controller.endConfirmOpen) {
                        // The end-confirm card is up; resolve it after a beat.
                        if (step >= endConfirmOpenAt + 1) {
                            if (endConfirmWillConfirm) {
                                // The terminal COMPLETED transition is counted once
                                // by the edge detector below (natural or early).
                                controller.confirmEndEarly()
                            } else {
                                controller.dismissEndConfirm()
                                resumeCount += 1
                            }
                            endConfirmOpenAt = -1
                        }
                    } else if (rng.nextFloat() < 0.45f) {
                        controller.resumeSession()
                        resumeCount += 1
                    }
                    // Otherwise the user leaves the session paused; the fake clock
                    // keeps advancing but paused wall time is excluded by the engine.
                }

                SessionStatus.COMPLETED -> {
                    endConfirmOpenAt = -1
                    if (rng.nextFloat() < 0.25f) {
                        // "Play again" replays the same configuration immediately.
                        controller.startSession()
                        playAgainCount += 1
                    } else {
                        controller.backToReady()
                        readyUntilStep = step + 2 + rng.nextInt(6)
                    }
                }
            }

            // The frame pump (the production withFrameNanos loop calls this).
            if (controller.sessionStatus == SessionStatus.RUNNING) {
                controller.pump()
            }

            // Count each terminal COMPLETED transition exactly once. The
            // completionInfo.natural flag distinguishes the engine reaching the
            // plan from a confirmed early end (including the defensive
            // boundary convergence inside confirmEndEarly).
            if (lastStatus != SessionStatus.COMPLETED &&
                controller.sessionStatus == SessionStatus.COMPLETED
            ) {
                val info = controller.completionInfo
                if (info?.natural == true) {
                    naturalCompletions += 1
                } else if (info != null) {
                    earlyEnds += 1
                }
                totalCommitted += 1
            }
            lastStatus = controller.sessionStatus

            // Per-step state-machine invariants.
            val status = controller.sessionStatus
            assertTrue("status always a known state", status in SessionStatus.entries)
            val frame = controller.frame
            when (status) {
                SessionStatus.READY -> assertNull("READY has no frame", frame)
                SessionStatus.RUNNING, SessionStatus.PAUSED -> {
                    assertNotNull("active session has a frame", frame)
                    frame!!
                    assertTrue("phaseProgress in 0..1", frame.phaseProgress in 0.0..1.0)
                    assertTrue("sessionProgress in 0..1", frame.sessionProgress in 0.0..1.0)
                    assertTrue("countdown non-negative", frame.phaseCountdownSeconds >= 0)
                    assertTrue("remaining non-negative", frame.sessionRemainingMs >= 0L)
                    assertTrue("active elapsed non-negative", frame.activeElapsedMs >= 0L)
                    assertEquals("frame plannedMs matches the started plan", currentPlanMs, frame.plannedMs)
                }
                SessionStatus.COMPLETED -> Unit
            }
            assertSettingsBounded()
            assertTrue(
                "recent projection stays capped every step",
                JournalStats.recent(repo.checkIns).size <= BreathPatterns.MAX_RECENT_RECORDS,
            )

            // Mid-soak clear-all through the real queue + store deletion.
            if (!clearPerformed && step == CLEAR_STEP && seconds > CLEAR_STEP) {
                controller.clearJournal()
                assertTrue("clear must empty the repository", waitUntil { repo.checkIns.isEmpty() })
                clearPerformed = true
            }

            // Periodic persistence round-trip + full boundedness audit.
            if (step > 0 && step % CHECKPOINT_EVERY_STEPS == 0) {
                flushAndRoundTrip()
                assertProjectionBounds()
            }
        }

        // Final forced flush + round-trip + full audit, then release the queue.
        controller.onActivityStopped()
        verifyRoundTrip()
        assertProjectionBounds()
        queue.shutdown()

        val finalRecords = repo.checkIns
        return SoakResult(
            finalRecords = finalRecords.size,
            totalCommitted = totalCommitted,
            naturalCompletions = naturalCompletions,
            earlyEnds = earlyEnds,
            localeSwitches = localeSwitches,
            pauseCount = pauseCount,
            resumeCount = resumeCount,
            playAgainCount = playAgainCount,
            checkpoints = checkpoints,
            clearPerformed = clearPerformed,
            persistErrors = persistErrors.toList(),
            elapsedMs = 0L,
            finalRecordIds = finalRecords.map { it.id },
        )
    }

    private fun randomConfigTweak(controller: CloudbreathController, rng: Random) {
        controller.updateSettings { current ->
            when (rng.nextInt(5)) {
                0 -> current.copy(cueVolume = rng.nextFloat())
                1 -> current.copy(
                    textScale = CloudbreathSettings.TEXT_SCALE_STEPS[rng.nextInt(CloudbreathSettings.TEXT_SCALE_STEPS.size)],
                )
                2 -> current.copy(cueSoundEnabled = !current.cueSoundEnabled)
                3 -> current.copy(reduceMotion = !current.reduceMotion)
                else -> current.copy(hapticsEnabled = !current.hapticsEnabled)
            }
        }
    }

    private fun randomSoundTweak(controller: CloudbreathController, rng: Random) {
        controller.updateSettings { current ->
            when (rng.nextInt(4)) {
                0 -> current.copy(cueVolume = rng.nextFloat())
                1 -> current.copy(rain = current.rain.copy(volume = rng.nextFloat()))
                2 -> current.copy(birds = current.birds.copy(enabled = !current.birds.enabled, volume = rng.nextFloat()))
                else -> current.copy(wind = current.wind.copy(volume = rng.nextFloat()))
            }
        }
    }

    private companion object {
        const val SEED: Long = 20261204L
        const val SIMULATED_SECONDS: Int = 46 * 60 // 2 760 s >= 45 min
        const val CHECKPOINT_EVERY_STEPS: Int = 240 // every 4 simulated minutes
        const val CLEAR_STEP: Int = 1_440 // 24 simulated minutes in
        const val START_EPOCH_MS: Long = 1_796_349_600_000L // 2026-12-04 10:00 +08:00
        const val CalendarMonth_GRID_CELLS: Int = 42
        // Every recorded planned length must be a real manual duration tier or
        // a guided program total. Derive the oracle from the production
        // whitelists so expanded content (five tiers 3/5/10/15/20 and five
        // programs with totals 5/6/8/15) is covered instead of a hardcoded
        // subset that drifts when content grows.
        val SUPPORTED_PLAN_MINUTES: Set<Int> =
            BreathPatterns.DURATION_OPTIONS_MINUTES.toSet() +
                SessionPrograms.ALL.map { it.totalMinutes }.toSet()
    }
}
