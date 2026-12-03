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
import io.github.boulea7.cloudbreath.core.CloudbreathCalendar
import io.github.boulea7.cloudbreath.core.CloudbreathSettings
import io.github.boulea7.cloudbreath.core.JournalRepository
import io.github.boulea7.cloudbreath.core.JournalStatsSnapshot
import io.github.boulea7.cloudbreath.core.JournalStore
import io.github.boulea7.cloudbreath.core.SessionConfig
import io.github.boulea7.cloudbreath.core.SessionStatus
import io.github.boulea7.cloudbreath.core.SystemClock
import io.github.boulea7.cloudbreath.platform.SettingsPrefs
import java.io.File
import java.util.concurrent.Executors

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
)

/**
 * The single application state controller shared by the main planar window, the
 * independent `cloudbreath_journal` WindowContainer and the settings Subwindow
 * (SPEC §5.2: same process / singleton, real-time sync).
 *
 * It owns:
 *  - the persisted [CloudbreathSettings] (SharedPreferences, applied live);
 *  - the [JournalRepository] + atomic [JournalStore] under
 *    `filesDir/cloudbreath/journal.json`;
 *  - the [BreathSession] state machine and the per-frame [BreathFrame] the
 *    cloud is a pure function of;
 *  - the [AmbientMixer] (application context only);
 *  - overlay / window flags and the Android 13+ back priority chain.
 *
 * Compose state holders are updated from the frame loop / click handlers; the
 * journal window only reads [journalView] and never writes data itself.
 */
class CloudbreathController {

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

    /** Recovery / error notice key (`journal_data_restored` / … / unknown). */
    var recoveryNoticeKey by mutableStateOf<String?>(null)
        private set

    var journalView by mutableStateOf(JournalView())
        private set

    // ---- Android infrastructure (attached once from SpatialApplication) ----
    private var appContext: Context? = null
    private var prefs: SharedPreferences? = null
    private var repository: JournalRepository? = null
    private var mixer: AmbientMixer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val ioExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "cloudbreath-journal-io").apply { isDaemon = true }
    }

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

        // Startup load + recovery flow on the IO thread; publish on main.
        ioExecutor.execute {
            val notice = try {
                repo.load()
                repo.recoveryMessage
            } catch (_: Throwable) {
                RECOVERY_UNKNOWN_KEY
            }
            mainHandler.post {
                recoveryNoticeKey = notice
                publishJournal()
            }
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
        updateSettings { it.copy(lastMode = mode) }
    }

    fun selectDurationMinutes(minutes: Int) {
        if (configLocked()) return
        if (minutes !in io.github.boulea7.cloudbreath.core.BreathPatterns.DURATION_OPTIONS_MINUTES) return
        updateSettings { it.copy(lastDurationMinutes = minutes) }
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
        ioExecutor.execute {
            runCatching { repo.clear() }
            mainHandler.post { publishJournal() }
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

    /** Start a fresh session with the currently configured mode / duration. */
    fun startSession() {
        val config = SessionConfig(
            mode = settings.lastMode,
            durationMinutes = settings.lastDurationMinutes,
        ).normalized()
        val newSession = BreathSession(config = config, clock = SystemClock, calendar = calendar)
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

    fun pauseSession() {
        val s = session ?: return
        if (s.status != SessionStatus.RUNNING) return
        s.pause()
        sessionStatus = s.status
        frame = s.frame
        mixer?.pauseAll()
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
        val checkIn = s.finishEarly()
        handleCheckIn(checkIn, natural = false)
        mixer?.fadeOutAndResetAll()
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
     */
    fun pump() {
        val s = session ?: return
        if (s.status != SessionStatus.RUNNING) return
        s.tick()
        val current = s.frame
        frame = current
        if (s.status == SessionStatus.COMPLETED) {
            onNaturalCompletion(s)
        } else {
            detectPhaseCue(current)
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

    /** Called from ActivityLifecycleCallbacks.onActivityStopped (best-effort flush). */
    fun onActivityStopped() {
        // Journal writes are synchronous atomic commits per check-in and
        // settings use SharedPreferences.apply(); this barrier just lets any
        // startup/clear IO finish before the process is likely cached.
        ioExecutor.execute { /* barrier */ }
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

    private fun onNaturalCompletion(s: BreathSession) {
        if (completionHandled) return
        completionHandled = true
        val checkIn = s.checkIn ?: return
        handleCheckIn(checkIn, natural = true)
        mixer?.fadeOutAndResetAll()
        mixer?.playComplete()
        completionHapticSignal += 1
        sessionStatus = SessionStatus.COMPLETED
        frame = s.frame
    }

    private fun handleCheckIn(checkIn: CheckIn, natural: Boolean) {
        val repo = repository ?: return
        repo.add(checkIn)
        publishJournal()
        val stats = repo.stats(SystemClock.nowMillis(), calendar)
        completionInfo = CompletionInfo(
            checkIn = checkIn,
            natural = natural,
            streak = stats.streak,
            totalMinutes = stats.totalMinutes,
            monthDays = stats.monthDays,
        )
    }

    private fun publishJournal() {
        val repo = repository ?: return
        journalView = JournalView(
            revision = journalView.revision + 1,
            checkIns = repo.checkIns,
            stats = repo.stats(SystemClock.nowMillis(), calendar),
        )
    }

    companion object {
        const val JOURNAL_DIR: String = "cloudbreath"
        const val JOURNAL_FILE: String = "journal.json"

        /** UI notice key for a newer-schema journal that this build cannot read. */
        const val RECOVERY_UNKNOWN_KEY: String = "journal_data_unknown_version"

        // Locale aliases to keep the toggle expression readable.
        private val AppLocaleZh = io.github.boulea7.cloudbreath.core.AppLocale.ZH_CN
        private val AppLocaleEn = io.github.boulea7.cloudbreath.core.AppLocale.EN_US

        val shared: CloudbreathController = CloudbreathController()
    }
}
