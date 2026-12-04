package io.github.boulea7.cloudbreath.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.boulea7.cloudbreath.core.AppLocale
import io.github.boulea7.cloudbreath.i18n.CloudbreathStrings
import io.github.boulea7.cloudbreath.state.CloudbreathController
import io.github.boulea7.cloudbreath.ui.BreathStagePanel
import io.github.boulea7.cloudbreath.ui.CompletionPanel
import io.github.boulea7.cloudbreath.ui.JournalWindowContent
import io.github.boulea7.cloudbreath.ui.SettingsSubwindowContent
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.DataInputStream
import java.io.File
import java.io.FileInputStream

/**
 * Renders the app's REAL Compose window content on the JVM (Robolectric NATIVE
 * graphics + Roborazzi) and writes the store screenshots to the directory in
 * the `store.screens.dir` system property (set by the Gradle test tasks):
 *
 *   real-stage-ready-zh.png         main 1120x680dp stage, first-launch READY
 *                                    (Chinese defaults: Resonant mode, Rain)
 *   real-stage-inhale-zh.png        same stage driven mid-INHALE of 4-7-8
 *                                    (吸气 + countdown 2, expanded cloud)
 *   real-stage-program-zh.png        bedtime sequence at segment 2/2
 *                                    (ConfigPanel 练习序列 group with the
 *                                    selected 睡前放松 card + sequence line;
 *                                    stage capsule 序列 2/2 · 4-7-8 呼吸)
 *   real-stage-deep-sleep-zh.png     READY stage with the 15-minute 深度睡眠
 *                                    sequence selected: five program chips in
 *                                    the 3+2 FlowRow grid (deep sleep solid
 *                                    brand blue) + five duration tiers
 *   real-stage-paused-zh.png         mid-inhale 4-7-8 frozen by pause
 *                                    (已暂停 badge + frozen 吸气 / countdown 2)
 *   real-completion-zh.png           CompletionPanel over the stage after
 *                                    three real sessions (3-day streak,
 *                                    13 minutes, month days, 再来一次/查看日历)
 *   real-settings-soundscape-zh.png  360x680dp settings Subwindow scrolled to
 *                                    the three-channel soundscape mix
 *   real-settings-top-zh.png         settings top with Chinese, opaque glass,
 *                                    Large text and reduced motion enabled
 *   real-journal-calendar-zh.png     760x980dp second window with 12
 *                                    consecutive check-in days / 22 sessions,
 *                                    near-7-day trend card and bold checks
 *   real-journal-companion-zh.png    760x1040dp (resized journal container)
 *                                    with the slim top 实时呼吸伴侣条 mirroring
 *                                    a live 4-7-8 INHALE (吸气 + 2 秒 + phase
 *                                    bar + pulse cloud dot) from the shared
 *                                    controller; calendar + first record whole
 *   real-journal-empty-zh.png        760x1040dp journal window with no
 *                                    sessions (empty trend placeholders, empty
 *                                    month calendar, empty recent-state copy
 *                                    plus the centered 开始第一次呼吸 CTA)
 *   real-stage-ready-en.png          main stage in English locale
 *   real-stage-onboarding-zh.png     first-run three-step guide card over the
 *                                    READY stage (onboardingSeen=false): title,
 *                                    three numbered steps, input hint, safety
 *                                    line and primary/secondary actions
 *
 * Thirteen @Test renders in total. The Spatial SDK panel/scene hosts
 * (`DefaultWindowContainer` / `WindowContainer`, the `Subwindow` wrapper,
 * `Augment` ornament, navigator / haptic / audio CompositionLocals and the
 * frame pump) are intentionally not rendered: the tests target the extracted
 * inner content composables ([BreathStagePanel], [CompletionPanel],
 * [SettingsSubwindowContent], [JournalWindowContent]) which are the exact
 * trees inside the Spatial panels. All actions are empty lambdas; sample
 * state comes from [StoreScreenFixtures] through the real controller /
 * session / repository pipeline. Run via `./gradlew :app:recordStoreScreens`
 * to write directly into store/screens/.
 */
@RunWith(RobolectricTestRunner::class)
class StoreScreenScreenshotTest {

    @Test
    @Config(qualifiers = STAGE_QUALIFIERS, application = Application::class)
    fun realStageReadyChinese() {
        val controller = StoreScreenFixtures.readyController(AppLocale.ZH_CN)
        captureStorePng("real-stage-ready-zh.png") { StageCaptureHost(controller) }
    }

    @Test
    @Config(qualifiers = STAGE_QUALIFIERS, application = Application::class)
    fun realStageInhaleChinese() {
        val controller = StoreScreenFixtures.inhaleController()
        captureStorePng("real-stage-inhale-zh.png") { StageCaptureHost(controller) }
    }

    @Test
    @Config(qualifiers = STAGE_QUALIFIERS, application = Application::class)
    fun realStageProgramSequenceChinese() {
        val controller = StoreScreenFixtures.programController()
        captureStorePng("real-stage-program-zh.png") { StageCaptureHost(controller) }
    }

    @Test
    @Config(qualifiers = STAGE_QUALIFIERS, application = Application::class)
    fun realStageDeepSleepReadyChinese() {
        val controller = StoreScreenFixtures.newProgramReadyController(AppLocale.ZH_CN)
        captureStorePng("real-stage-deep-sleep-zh.png") { StageCaptureHost(controller) }
    }

    @Test
    @Config(qualifiers = SETTINGS_QUALIFIERS, application = Application::class)
    fun realSettingsSoundscapeChinese() {
        val controller = StoreScreenFixtures.settingsController()
        captureStorePng("real-settings-soundscape-zh.png") {
            SettingsCaptureHost(controller, initialScrollPx = SETTINGS_MIX_SCROLL_PX)
        }
    }

    @Test
    @Config(qualifiers = JOURNAL_QUALIFIERS, application = Application::class)
    fun realJournalCalendarWithStreakChinese() {
        val controller = StoreScreenFixtures.journalController()
        captureStorePng("real-journal-calendar-zh.png") { JournalCaptureHost(controller) }
    }

    @Test
    @Config(qualifiers = JOURNAL_COMPANION_QUALIFIERS, application = Application::class)
    fun realJournalCompanionDuringSessionChinese() {
        val controller = StoreScreenFixtures.journalCompanionController()
        captureStorePng("real-journal-companion-zh.png") { JournalCaptureHost(controller) }
    }

    @Test
    @Config(qualifiers = STAGE_QUALIFIERS, application = Application::class)
    fun realStageReadyEnglish() {
        val controller = StoreScreenFixtures.readyController(AppLocale.EN_US)
        captureStorePng("real-stage-ready-en.png") { StageCaptureHost(controller) }
    }

    @Test
    @Config(qualifiers = STAGE_QUALIFIERS, application = Application::class)
    fun realStageOnboardingChinese() {
        val controller = StoreScreenFixtures.onboardingController()
        captureStorePng("real-stage-onboarding-zh.png") { StageCaptureHost(controller) }
    }

    @Test
    @Config(qualifiers = STAGE_QUALIFIERS, application = Application::class)
    fun realCompletionPanelChinese() {
        val controller = StoreScreenFixtures.completedController()
        captureStorePng("real-completion-zh.png") { CompletionCaptureHost(controller) }
    }

    @Test
    @Config(qualifiers = STAGE_QUALIFIERS, application = Application::class)
    fun realStagePausedChinese() {
        val controller = StoreScreenFixtures.pausedController()
        captureStorePng("real-stage-paused-zh.png") { StageCaptureHost(controller) }
    }

    @Test
    @Config(qualifiers = SETTINGS_QUALIFIERS, application = Application::class)
    fun realSettingsTopChinese() {
        val controller = StoreScreenFixtures.accessibilitySettingsController()
        captureStorePng("real-settings-top-zh.png") {
            SettingsCaptureHost(controller, initialScrollPx = 0)
        }
    }

    @Test
    @Config(qualifiers = JOURNAL_EMPTY_QUALIFIERS, application = Application::class)
    fun realJournalEmptyChinese() {
        val controller = StoreScreenFixtures.emptyJournalController()
        captureStorePng("real-journal-empty-zh.png") { JournalCaptureHost(controller) }
    }

    private fun captureStorePng(fileName: String, content: @Composable () -> Unit) {
        val dir = File(System.getProperty("store.screens.dir") ?: "build/store-screens")
        dir.mkdirs()
        val out = File(dir, fileName)
        // roborazzi.test.record=true is set by the Gradle Test tasks; without
        // it Roborazzi defaults to task type None and silently no-ops.
        captureRoboImage(out.absolutePath) { content() }

        assertTrue("screenshot was not written: ${out.absolutePath}", out.exists())
        assertTrue("screenshot too small: ${out.absolutePath} (${out.length()} bytes)", out.length() > 30_000)
        // Read dimensions straight from the PNG IHDR chunk. BitmapFactory.decodeFile
        // trips Robolectric's FileDescriptor interceptor on JDK 21 module access.
        val (width, height) = readPngDimensions(out)
        assertTrue("screenshot has no decodable dimensions: ${out.absolutePath}", width > 0 && height > 0)
        println("STORE_SCREEN $fileName ${width}x${height} ${out.length()}B -> ${out.absolutePath}")
    }

    /** Parses the PNG IHDR width/height (big-endian uint32 at bytes 16..23). */
    private fun readPngDimensions(png: File): Pair<Int, Int> {
        DataInputStream(FileInputStream(png)).use { input ->
            val signature = ByteArray(8)
            input.readFully(signature)
            check(signature.contentEquals(
                byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A),
            )) {
                "not a PNG: ${png.absolutePath}"
            }
            input.readInt() // IHDR chunk length
            val type = ByteArray(4)
            input.readFully(type)
            check(type.contentEquals("IHDR".toByteArray())) { "missing IHDR: ${png.absolutePath}" }
            val width = input.readInt()
            val height = input.readInt()
            return width to height
        }
    }

    /**
     * Soft pale cloud-blue -> warm milk backdrop standing in for the Spatial
     * window material / passthrough environment behind the translucent glass
     * panel. Test-only host decoration; the rendered tree itself is the real
     * [BreathStagePanel].
     */
    @Composable
    private fun StoreBackdrop(modifier: Modifier = Modifier) {
        Box(
            modifier = modifier.background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFE6ECFF),
                        Color(0xFFF4F1E9),
                        Color(0xFFE7ECFB),
                    ),
                ),
            ),
        )
    }

    @Composable
    private fun StageCaptureHost(controller: CloudbreathController) {
        val copy = CloudbreathStrings.forLocale(controller.settings.locale)
        Box(modifier = Modifier.fillMaxSize()) {
            StoreBackdrop(modifier = Modifier.fillMaxSize())
            // Exact window content tree used inside the MainPlanarWindow panel
            // (manifest default size 1120x680dp, material background on).
            BreathStagePanel(
                controller = controller,
                copy = copy,
                onOpenJournal = { },
                onToggleLocale = { },
                onOpenSettings = { },
                onCloudToggle = { },
                onEnd = { },
                onConfigCommit = { },
            )
        }
    }

    /**
     * The exact main-window tree for the completion shot: the real
     * [BreathStagePanel] behind the same [CompletionPanel] (with its own scrim)
     * that [io.github.boulea7.cloudbreath.ui.BreathStageScreen] mounts when
     * `controller.completionInfo != null`.
     */
    @Composable
    private fun CompletionCaptureHost(controller: CloudbreathController) {
        val copy = CloudbreathStrings.forLocale(controller.settings.locale)
        Box(modifier = Modifier.fillMaxSize()) {
            StoreBackdrop(modifier = Modifier.fillMaxSize())
            BreathStagePanel(
                controller = controller,
                copy = copy,
                onOpenJournal = { },
                onToggleLocale = { },
                onOpenSettings = { },
                onCloudToggle = { },
                onEnd = { },
                onConfigCommit = { },
            )
            CompletionPanel(
                controller = controller,
                copy = copy,
                onPlayAgain = { },
                onViewJournal = { },
                onDone = { },
            )
        }
    }

    @Composable
    private fun SettingsCaptureHost(controller: CloudbreathController, initialScrollPx: Int) {
        val copy = CloudbreathStrings.forLocale(controller.settings.locale)
        Box(modifier = Modifier.fillMaxSize()) {
            StoreBackdrop(modifier = Modifier.fillMaxSize())
            // The real Settings Subwindow content: 360dp wide, bounded 680dp
            // tall, scrolled to the ambient three-channel mix.
            SettingsSubwindowContent(
                controller = controller,
                copy = copy,
                onClose = { },
                initialScrollY = initialScrollPx,
            )
        }
    }

    @Composable
    private fun JournalCaptureHost(controller: CloudbreathController) {
        val copy = CloudbreathStrings.forLocale(controller.settings.locale)
        Box(modifier = Modifier.fillMaxSize()) {
            StoreBackdrop(modifier = Modifier.fillMaxSize())
            // Exact content tree used inside the independent cloudbreath_journal
            // WindowContainer (defaultSize 760x980dp in Main.kt). The control
            // callbacks drive the real shared controller, matching the Spatial
            // host's JournalWindow wiring (haptic/audio wrappers are host-only).
            JournalWindowContent(
                controller = controller,
                copy = copy,
                onClose = { },
                onToggleSession = { controller.toggleSession() },
                onStartFirst = { controller.startSession() },
            )
        }
    }

    companion object {
        // Panel default sizes from AndroidManifest metadata / Main.kt /
        // CloudbreathTokens, at xhdpi (density 2.0 -> dp sizes render 2x px).
        private const val STAGE_QUALIFIERS = "w1120dp-h680dp-xhdpi"
        private const val SETTINGS_QUALIFIERS = "w360dp-h680dp-xhdpi"
        private const val JOURNAL_QUALIFIERS = "w760dp-h980dp-xhdpi"
        // The companion shot adds the fixed top strip; the journal container
        // is resizeType=Automatic, so a 1040dp-tall frame keeps the strip,
        // full six-week calendar and one complete recent row unclipped.
        private const val JOURNAL_COMPANION_QUALIFIERS = "w760dp-h1040dp-xhdpi"
        // The empty shot's card now stacks the empty copy + the primary
        // 开始第一次呼吸 CTA; the 980dp frame clipped the button, so it uses
        // the same 1040dp height as the companion frame (1520x2080 PNG).
        private const val JOURNAL_EMPTY_QUALIFIERS = "w760dp-h1040dp-xhdpi"

        // Scroll the settings column down to the 音景混音 section so all three
        // channel blocks (Rain / Forest birds / Wind) including the Wind
        // volume slider are fully inside the 680dp panel. px at xhdpi density
        // 2.0. The Item 3 replay-onboarding row was inserted above the cue
        // rows, shifting the mix block ~150px down in scroll content, so the
        // offset was retuned from 1240 to 1430 against the rendered PNG.
        private const val SETTINGS_MIX_SCROLL_PX = 1_430
    }
}
