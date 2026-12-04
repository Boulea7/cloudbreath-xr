package io.github.boulea7.cloudbreath.state

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.boulea7.cloudbreath.audio.AmbientMixer
import io.github.boulea7.cloudbreath.core.BreathFrame
import io.github.boulea7.cloudbreath.core.BreathMode
import io.github.boulea7.cloudbreath.core.BreathSession
import io.github.boulea7.cloudbreath.core.CheckIn
import io.github.boulea7.cloudbreath.core.Clock
import io.github.boulea7.cloudbreath.core.CloudbreathCalendar
import io.github.boulea7.cloudbreath.core.CloudbreathSettings
import io.github.boulea7.cloudbreath.core.JournalRepository
import io.github.boulea7.cloudbreath.core.JournalStatsSnapshot
import io.github.boulea7.cloudbreath.core.JournalStore
import io.github.boulea7.cloudbreath.core.SessionConfig
import io.github.boulea7.cloudbreath.core.SessionPrograms
import io.github.boulea7.cloudbreath.core.SessionStatus
import io.github.boulea7.cloudbreath.core.SystemClock
import io.github.boulea7.cloudbreath.platform.SettingsPrefs
import java.io.File

/** Immutable journal snapshot consumed by both the main and journal windows. */
data class JournalView(
    val revision: Int = 0,
    val checkIns: List<CheckIn> = emptyList(),
    val stats: JournalStatsSnapshot? = null,
)

/** Data for the main-window completion panel (recomputed from the repository). */
data class CompletionInfo(
    val checkIn: CheckIn,
    val natural: Boolean,
    val streak: Int,
    val totalMinutes: Int,
    val monthDays: Int,
    /** True exactly when this check-in is the user's first recorded session. */
    val firstSession: Boolean = false,
)

/**
 * The single application state controller shared by the main planar window, the
 * independent `cloudbreath_journal` WindowContainer and the settings Subwindow
 * (SPEC §5.2: same process / singleton, real-time sync).
 *
 * It owns:
 *  - the persisted [CloudbreathSettings] (SharedPreferences, applied live);
 *  - the [JournalRepository] + atomic [JournalStore] under
 *    `filesDir/cloudbreath/journal.json`, with all disk writes serialized on
 *    [JournalWriteQueue] (single IO thread, 300 ms coalescing, onStop flush);
 *  - the [BreathSession] state machine and the per-frame [BreathFrame] the
 *    cloud is a pure function of;
 *  - the [AmbientMixer] (application context only);
 *  - overlay / window flags and the Android 13+ back priority chain.
 *
 * Compose state holders are updated from the frame loop / click handlers; the
 * journal window only reads [journalView] and never writes data itself.
 *
 * All terminal session transitions converge on [onNaturalCompletion] /
 * [commitCheckIn]: a pause/end flush that crosses the planned duration settles
 * COMPLETED inside [BreathSession.pause] exactly like the frame tick, so the
 * check-in, completion panel and haptic/audio feedback can never be skipped by
 * the ~one-frame boundary race.
 */
class CloudbreathController(
    /** Test seam: deterministic clock for boundary-race tests (production = system). */
    private val injectedClock: Clock? = null,
    /** Test seam: inject an in-memory / temp-file repository without Android Context. */
    private val testRepository: JournalRepository? = null,
    /** Test seam: inject a deterministic write queue; production builds its own. */
    private val testWriteQueue: JournalWriteQueue? = null,
    /** Test seam: run main-thread posts synchronously; production uses the main Handler. */
    private val testMainPoster: ((Runnable) -> Unit)? = null,
) {

    // ---- Settings (Compose-observable) ------------------------------------
    var settings by mutableStateOf(CloudbreathSettings())
        private set

    // ---- Session (Compose-observable) -------------------------------------
    var sessionStatus by mutableStateOf(SessionStatus.READY)
        private set

    /** Latest rhythm frame; null in READY (the cloud renders its idle pose). */
    var frame by mutableStateOf<BreathFrame?>(null)
        private set

    var completionInfo by mutableStateOf<CompletionInfo?>(null)
        private set

    /** Incremented whenever a natural completion needs a UI haptic pulse. */
    var completionHapticSignal by mutableIntStateOf(0)
        private set

    // ---- Overlay / window flags -------------------------------------------
    var settingsOpen by mutableStateOf(false)
        private set

    var endConfirmOpen by mutableStateOf(false)
        private set

    var clearConfirmOpen by mutableStateOf(false)
        private set

    var journalOpen by mutableStateOf(false)
        private set

    /** Recovery / error notice key (`journal_data_restored` / … / write failure). */
    var recoveryNoticeKey by mutableStateOf<String?>(null)
        private set

    var journalView by mutableStateOf(JournalView())
        private set

    // ---- Android infrastructure (attached once from SpatialApplication) ----
    private var appContext: Context? = null
    private var prefs: SharedPreferences? = null
    private var repository: JournalRepository? = testRepository
    private var mixer: AmbientMixer? = null

    // Lazy so JVM unit tests that inject a synchronous poster never touch the
    // Android Looper/Handler stubs.
    private val mainHandler: Handler by lazy { Handler(Looper.getMainLooper()) }
    private val mainPoster: (Runnable) -> Unit =
        testMainPoster ?: { runnable -> mainHandler.post(runnable) }

    private val clock: Clock get() = injectedClock ?: SystemClock

    /**
     * Single-writer journal queue. The persist lambda reads the repository's
     * locked snapshot document; the queue's IO thread is the only thread that
     * touches [JournalStore] file IO (load / clear are also run via [runIo]).
     */
    private val writeQueue: JournalWriteQueue = testWriteQueue ?: JournalWriteQueue(
        persist = { data -> repository?.saveJournalData(data) },
        onPersistError = {
            mainPoster(Runnable { recoveryNoticeKey = RECOVERY_WRITE_FAILED_KEY })
        },
    )

    private val calendar = CloudbreathCalendar()
    private var session: BreathSession? = null
    private var lastPhaseKey: String? = null
    private var completionHandled: Boolean = false
    private var endConfirmWasRunning: Boolean = false

    /** Hook registered by the journal window so the activity back chain can close it. */
    private var journalCloser: (() -> Unit)? = null

    /** Called from [io.github.boulea7.cloudbreath.platform.SpatialApplication]. */
    fun attach(context: Context) {
        if (appContext != null) return
        val app = context.applicationContext
        appContext = app
        val preferences = app.getSharedPreferences(CloudbreathSettings.PREFS_NAME, Context.MODE_PRIVATE)
        prefs = preferences
        settings = SettingsPrefs.load(preferences)

        val journalDir = File(app.filesDir, JOURNAL_DIR)
        val journalFile = File(journalDir, JOURNAL_FILE)
        val store = JournalStore(journalFile, SystemClock)
        val repo = JournalRepository(store, SystemClock)
        repository = repo
        mixer = AmbientMixer(app)

        // Startup load + recovery flow on the single IO thread; publish on main.
        writeQueue.runIo {
            val notice = try {
                repo.load()
                repo.recoveryMessage
            } catch (_: Throwable) {
                RECOVERY_UNKNOWN_KEY
            }
            mainPoster(Runnable {
                recoveryNoticeKey = notice
                publishJournal()
            })
        }
    }

    // ======================================================================
    // Settings
    // ======================================================================

    fun toggleLocale() {
        updateSettings { current ->
            current.copy(
                locale = if (current.locale == AppLocaleZh) AppLocaleEn else AppLocaleZh,
            )
        }
    }

    fun selectMode(mode: BreathMode) {
        if (configLocked()) return
        // Choosing a single rhythm manually exits the guided sequence.
        updateSettings { it.copy(lastMode = mode, lastProgramId = null) }
    }

    fun selectDurationMinutes(minutes: Int) {
        if (configLocked()) return
        if (minutes !in io.github.boulea7.cloudbreath.core.BreathPatterns.DURATION_OPTIONS_MINUTES) return
        // Choosing a manual duration exits the guided sequence.
        updateSettings { it.copy(lastDurationMinutes = minutes, lastProgramId = null) }
    }

    /**
     * Selects (or toggles off when tapping the selected program again) a guided
     * [io.github.boulea7.cloudbreath.core.SessionProgram]. The program's total
     * minutes take effect through [SessionConfig.normalized] at [startSession].
     */
    fun selectProgram(programId: String?) {
        if (configLocked()) return
        updateSettings { it.copy(lastProgramId = SessionPrograms.byId(programId)?.id) }
    }

    /**
     * Applies a settings transformation, normalizes/range-checks it, persists
     * immediately via SharedPreferences `apply()` and pushes live audio changes.
     */
    fun updateSettings(transform: (CloudbreathSettings) -> CloudbreathSettings) {
        val next = transform(settings).normalized()
        settings = next
        prefs?.let { SettingsPrefs.persist(it, next) }
        mixer?.updateSettings(next, sessionActive = sessionStatus == SessionStatus.RUNNING ||
            sessionStatus == SessionStatus.PAUSED)
    }

    fun openSettings() {
        settingsOpen = true
    }

    fun closeSettings() {
        settingsOpen = false
        clearConfirmOpen = false
    }

    fun openClearConfirm() {
        clearConfirmOpen = true
    }

    fun closeClearConfirm() {
        clearConfirmOpen = false
    }

    fun clearJournal() {
        clearConfirmOpen = false
        val repo = repository ?: return
        // Drop any coalesced write of the old journal so it cannot be rewritten
        // after the clear; the clear task itself runs on the same IO thread.
        writeQueue.cancelPending()
        writeQueue.runIo {
            runCatching { repo.clear() }
            mainPoster(Runnable { publishJournal() })
        }
    }

    fun dismissRecoveryNotice() {
        recoveryNoticeKey = null
    }

    // ======================================================================
    // Journal window coordination
    // ======================================================================

    fun markJournalOpened() {
        journalOpen = true
    }

    fun markJournalClosed() {
        journalOpen = false
        journalCloser = null
    }

    fun registerJournalCloser(closer: (() -> Unit)?) {
        journalCloser = closer
    }

    /** Activity-level back: close the journal window if it is the top surface. */
    fun requestCloseJournal(): Boolean {
        val closer = journalCloser ?: return false
        return try {
            closer()
            true
        } catch (_: Throwable) {
            false
        }
    }

    // ======================================================================
    // Session actions (wired to cloud pinch, CTA buttons and keyboard)
    // ======================================================================

    /** Equivalent start / pause / resume for the gaze-on-cloud pinch and Space. */
    fun toggleSession() {
        when (sessionStatus) {
            SessionStatus.READY -> startSession()
            SessionStatus.RUNNING -> pauseSession()
            SessionStatus.PAUSED -> resumeSession()
            SessionStatus.COMPLETED -> Unit
        }
    }

    /** Start a fresh session with the currently configured mode / duration / sequence. */
    fun startSession() {
        val config = SessionConfig(
            mode = settings.lastMode,
            durationMinutes = settings.lastDurationMinutes,
            programId = settings.lastProgramId,
        ).normalized()
        val newSession = BreathSession(config = config, clock = clock, calendar = calendar)
        session = newSession
        lastPhaseKey = null
        completionHandled = false
        completionInfo = null
        endConfirmOpen = false
        clearConfirmOpen = false
        newSession.start()
        sessionStatus = newSession.status
        frame = newSession.frame
        mixer?.startSession(settings)
    }

    /**
     * RUNNING -> PAUSED, flushing the final active delta inside
     * [BreathSession.pause]. If that flush crosses the planned duration the
     * domain settles COMPLETED with a natural check-in; this controller then
     * converges the single completion flow (write + panel + audio + haptic)
     * instead of leaving a COMPLETED stage without a panel or journal record.
     */
    fun pauseSession() {
        val s = session ?: return
        if (s.status != SessionStatus.RUNNING) return
        s.pause()
        sessionStatus = s.status
        frame = s.frame
        if (s.status == SessionStatus.COMPLETED) {
            onNaturalCompletion(s)
        } else {
            mixer?.pauseAll()
        }
    }

    fun resumeSession() {
        val s = session ?: return
        if (s.status != SessionStatus.PAUSED) return
        s.resume()
        sessionStatus = s.status
        frame = s.frame
        mixer?.resumeAll(settings)
    }

    /** "End" button: freeze the clock and open the in-window confirmation card. */
    fun requestEnd() {
        if (sessionStatus != SessionStatus.RUNNING && sessionStatus != SessionStatus.PAUSED) return
        endConfirmWasRunning = sessionStatus == SessionStatus.RUNNING
        if (endConfirmWasRunning) pauseSession()
        // The pause flush may have reached the plan: the natural completion
        // panel owns the UI now; never stack the end-confirm card on top.
        if (sessionStatus == SessionStatus.COMPLETED) return
        endConfirmOpen = true
    }

    /** End-confirm "Continue": return to the pre-confirm running/paused state. */
    fun dismissEndConfirm() {
        if (!endConfirmOpen) return
        endConfirmOpen = false
        if (endConfirmWasRunning) resumeSession()
    }

    /** End-confirm "End & record": write the early (completed=false) check-in. */
    fun confirmEndEarly() {
        val s = session ?: return
        if (!endConfirmOpen) return
        endConfirmOpen = false
        // Defensive convergence: if the pause/finish flush already settled the
        // plan (the ~one-frame boundary race), reuse the natural check-in and
        // completion panel instead of calling finishEarly() on COMPLETED (which
        // throws IllegalStateException).
        if (s.status == SessionStatus.COMPLETED) {
            onNaturalCompletion(s)
            return
        }
        val checkIn = try {
            s.finishEarly()
        } catch (_: Throwable) {
            // Click path must never crash; fall back to any record the flush
            // already produced, otherwise there is nothing to record.
            s.checkIn
        } ?: return
        commitCheckIn(checkIn, natural = false)
        runCatching { mixer?.fadeOutAndResetAll() }
        sessionStatus = s.status
        frame = s.frame
    }

    /** Completion panel "Done" -> READY with cleared timing. */
    fun backToReady() {
        completionInfo = null
        endConfirmOpen = false
        clearConfirmOpen = false
        session = null
        frame = null
        sessionStatus = SessionStatus.READY
    }

    /**
     * Per-frame pump driven by the main screen's `withFrameNanos` loop. The
     * engine accumulates only RUNNING wall time; completion is detected here
     * exactly once and produces the check-in + completion panel + haptic signal.
     * The body is fully guarded so a single frame error can never kill the
     * frame loop coroutine.
     */
    fun pump() {
        runCatching {
            val s = session ?: return@runCatching
            if (s.status != SessionStatus.RUNNING) return@runCatching
            s.tick()
            val current = s.frame
            frame = current
            if (s.status == SessionStatus.COMPLETED) {
                onNaturalCompletion(s)
            } else {
                detectPhaseCue(current)
            }
        }
    }

    // ======================================================================
    // Back navigation (Android 13+ OnBackInvokedCallback + controller Y/B)
    // ======================================================================

    /**
     * Priority chain (SPEC §4.2 step 10):
     * clear-data confirm -> end confirm -> settings Subwindow ->
     * active session end-confirm -> completion panel -> journal window ->
     * READY root (return false so the activity closes).
     *
     * @return true when the back event was consumed.
     */
    fun handleBackNavigation(): Boolean {
        if (clearConfirmOpen) {
            clearConfirmOpen = false
            return true
        }
        if (endConfirmOpen) {
            dismissEndConfirm()
            return true
        }
        if (settingsOpen) {
            closeSettings()
            return true
        }
        when (sessionStatus) {
            SessionStatus.RUNNING, SessionStatus.PAUSED -> {
                requestEnd()
                return true
            }
            SessionStatus.COMPLETED -> {
                backToReady()
                return true
            }
            SessionStatus.READY -> {
                if (journalOpen && requestCloseJournal()) return true
                return false
            }
        }
    }

    /**
     * Called from ActivityLifecycleCallbacks.onActivityStopped (SPEC 6.2):
     * cancel the 300 ms coalescing window and force the latest journal document
     * to disk, waiting for the single IO thread. The journal is a small JSON
     * document, so the bounded wait is safe on the main-thread stop path.
     */
    fun onActivityStopped() {
        val repo = repository ?: return
        writeQueue.flush(repo.toJournalData(clock.nowMillis()))
    }

    // ======================================================================
    // Internals
    // ======================================================================

    private fun configLocked(): Boolean =
        sessionStatus == SessionStatus.RUNNING || sessionStatus == SessionStatus.PAUSED

    private fun detectPhaseCue(f: BreathFrame) {
        val key = "${f.mode.id}:${f.phaseIndex}:${f.phase.name}"
        val previous = lastPhaseKey
        lastPhaseKey = key
        if (previous != null && previous != key && settings.cueSoundEnabled) {
            mixer?.playCue()
        }
    }

    /**
     * Unique natural-completion exit for both the frame pump and the pause /
     * end boundary paths. [completionHandled] guarantees the check-in is
     * committed once; the domain session already owns the [CheckIn].
     */
    private fun onNaturalCompletion(s: BreathSession) {
        if (completionHandled) return
        completionHandled = true
        val checkIn = s.checkIn ?: return
        commitCheckIn(checkIn, natural = true)
        runCatching {
            mixer?.fadeOutAndResetAll()
            mixer?.playComplete()
        }
        completionHapticSignal += 1
        sessionStatus = SessionStatus.COMPLETED
        frame = s.frame
    }

    /**
     * Commits a check-in to the thread-safe in-memory repository on the
     * caller thread (main / frame), computes the completion summary
     * synchronously so the panel can render even if disk persistence later
     * fails, refreshes the journal snapshot, and schedules the coalesced
     * atomic file write on the IO queue. Any persistence failure is reported
     * through [RECOVERY_WRITE_FAILED_KEY] by the queue callback; this method
     * itself never throws.
     */
    private fun commitCheckIn(checkIn: CheckIn, natural: Boolean) {
        val repo = repository ?: return
        runCatching {
            repo.append(checkIn)
            val stats = repo.stats(clock.nowMillis(), calendar)
            completionInfo = CompletionInfo(
                checkIn = checkIn,
                natural = natural,
                streak = stats.streak,
                totalMinutes = stats.totalMinutes,
                monthDays = stats.monthDays,
                // stats.sessionCount is checkIns.size after the append above, so
                // the first committed session yields exactly 1.
                firstSession = stats.sessionCount <= 1,
            )
            publishJournal()
            writeQueue.requestSave(repo.toJournalData(clock.nowMillis()))
        }
    }

    private fun publishJournal() {
        val repo = repository ?: return
        journalView = JournalView(
            revision = journalView.revision + 1,
            checkIns = repo.checkIns,
            stats = runCatching { repo.stats(clock.nowMillis(), calendar) }.getOrNull(),
        )
    }

    companion object {
        const val JOURNAL_DIR: String = "cloudbreath"
        const val JOURNAL_FILE: String = "journal.json"

        /** UI notice key for a newer-schema journal that this build cannot read. */
        const val RECOVERY_UNKNOWN_KEY: String = "journal_data_unknown_version"

        /** UI notice key for a check-in whose disk write failed (memory kept). */
        const val RECOVERY_WRITE_FAILED_KEY: String = "journal_write_failed"

        // Locale aliases to keep the toggle expression readable.
        private val AppLocaleZh = io.github.boulea7.cloudbreath.core.AppLocale.ZH_CN
        private val AppLocaleEn = io.github.boulea7.cloudbreath.core.AppLocale.EN_US

        val shared: CloudbreathController = CloudbreathController()
    }
}
