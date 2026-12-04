package io.github.boulea7.cloudbreath.ui

import android.os.Bundle
import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.withFrameNanos
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.icons.PicoIcons
import com.pico.spatial.ui.design.icons.filled.Gear
import com.pico.spatial.ui.design.icons.filled.Hand
import com.pico.spatial.ui.design.icons.filled.VolumeLoud
import com.pico.spatial.ui.design.icons.outlined.CheckCircle
import com.pico.spatial.ui.design.icons.outlined.Info
import com.pico.spatial.ui.design.icons.outlined.PlayerPause
import com.pico.spatial.ui.design.icons.outlined.PlayerPlay
import com.pico.spatial.ui.design.windows.Subwindow
import com.pico.spatial.ui.design.windows.SubwindowPlacement
import com.pico.spatial.ui.foundation.geometry.DpOffset3D
import com.pico.spatial.ui.foundation.geometry.NormalizedPoint3D
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.foundation.window.Augment
import com.pico.spatial.ui.foundation.window.AugmentContentAlignment
import com.pico.spatial.ui.platform.ViewPoint
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import io.github.boulea7.cloudbreath.core.BreathMode
import io.github.boulea7.cloudbreath.core.BreathPatterns
import io.github.boulea7.cloudbreath.core.CloudbreathSettings
import io.github.boulea7.cloudbreath.core.CloudbreathTime
import io.github.boulea7.cloudbreath.core.JournalStore
import io.github.boulea7.cloudbreath.core.Phase
import io.github.boulea7.cloudbreath.core.SessionProgram
import io.github.boulea7.cloudbreath.core.SessionPrograms
import io.github.boulea7.cloudbreath.core.SessionStatus
import io.github.boulea7.cloudbreath.i18n.CloudbreathCopy
import io.github.boulea7.cloudbreath.i18n.CloudbreathStrings
import io.github.boulea7.cloudbreath.spatial.SpatialAudioCuePlayer
import io.github.boulea7.cloudbreath.spatial.SpatialHapticFeedback
import io.github.boulea7.cloudbreath.spatial.rememberSpatialAudioCuePlayer
import io.github.boulea7.cloudbreath.spatial.rememberSpatialHapticFeedback
import io.github.boulea7.cloudbreath.state.CloudbreathController
import io.github.boulea7.cloudbreath.tokens.CloudbreathTokens
import io.github.boulea7.cloudbreath.tokens.cloudGlassSurface
import io.github.boulea7.cloudbreath.tokens.spatialHitTarget
import kotlin.math.roundToInt

/**
 * The main window single-screen breathing stage (SPEC §5.1): top brand/action
 * bar, left bounded configuration panel (rhythm / duration / soundscape), the
 * central original Canvas cloud with phase text + countdown + session progress,
 * the primary start/pause/resume + end controls, the bottom Augment status
 * pill, the settings Subwindow and all modal cards.
 *
 * All three input channels converge here: gaze+pinch on the cloud / controls,
 * controller ray + trigger (PICO controls), and the keyboard handler
 * (Space toggles only when no focused control consumes it; Enter activates the
 * focused PICO control itself; 1/2/3 modes, C journal, S settings, Esc back).
 */
@Composable
fun BreathStageScreen(controller: CloudbreathController) {
    val copy = CloudbreathStrings.forLocale(controller.settings.locale)
    val settings = controller.settings
    val ts = settings.textScale
    val opaque = settings.reduceTransparency
    val status = controller.sessionStatus
    val frame = controller.frame

    val haptic: SpatialHapticFeedback = rememberSpatialHapticFeedback()
    val audioCue: SpatialAudioCuePlayer = rememberSpatialAudioCuePlayer()
    val navigator = LocalSpatialNavigator.current

    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val followPoints = remember(isRtl) {
        setOf(ViewPoint.Front, if (isRtl) ViewPoint.Right else ViewPoint.Left)
    }

    // Engine frame pump: the session accumulates RUNNING wall time itself.
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { controller.pump() }
        }
    }
    // Natural completion gets the committed pinch haptic (the CC0 jingle is
    // played by the controller's mixer).
    LaunchedEffect(controller.completionHapticSignal) {
        if (controller.completionHapticSignal > 0 && controller.settings.hapticsEnabled) {
            haptic.commitPinch()
        }
    }

    fun commitFeedback() {
        if (controller.settings.hapticsEnabled) haptic.confirmSelection()
        audioCue.playSelectionCue()
    }

    fun openJournal() {
        commitFeedback()
        controller.markJournalOpened()
        runCatching {
            navigator.openWindowContainer(CLOUDBREATH_JOURNAL_ID, CLOUDBREATH_JOURNAL_ID, Bundle())
        }
    }

    fun openSettings() {
        commitFeedback()
        controller.openSettings()
    }

    fun toggleSession() {
        if (controller.settings.hapticsEnabled) haptic.confirmSelection()
        audioCue.playSelectionCue()
        controller.toggleSession()
    }

    val augmentStatus = when (status) {
        SessionStatus.READY -> copy.augmentReady
        SessionStatus.RUNNING -> copy.augmentRunning(CloudbreathTime.formatMmSs(frame?.sessionRemainingMs ?: 0L))
        SessionStatus.PAUSED -> copy.augmentPaused
        SessionStatus.COMPLETED -> copy.augmentCompleted
    }
    val overlaysOpen = controller.endConfirmOpen ||
        controller.clearConfirmOpen ||
        controller.settingsOpen ||
        controller.completionInfo != null

    Box(
        modifier = Modifier
            .fillMaxSize()
            // Capture-phase shortcuts. Enter is deliberately NOT handled here:
            // the preview chain runs before the focused control, so intercepting
            // Enter would swallow the focused PICO Button/Chip/Switch's own
            // clickable activation (Tab + Enter must drive mode/duration/sound).
            // Mirrors the team-verified wordspace StudyScreen key chain.
            .onPreviewKeyEvent { event ->
                val native = event.nativeKeyEvent
                if (native.action != AndroidKeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                // Ignore auto-repeat: a held key must not toggle the session or
                // repeatedly open windows / walk the back chain.
                if (native.repeatCount != 0) return@onPreviewKeyEvent false
                when (native.keyCode) {
                    AndroidKeyEvent.KEYCODE_ENTER -> false
                    AndroidKeyEvent.KEYCODE_1 -> {
                        if (!overlaysOpen && status == SessionStatus.READY) {
                            controller.selectMode(BreathMode.FOUR_SEVEN_EIGHT)
                            commitFeedback()
                        }
                        true
                    }
                    AndroidKeyEvent.KEYCODE_2 -> {
                        if (!overlaysOpen && status == SessionStatus.READY) {
                            controller.selectMode(BreathMode.BOX)
                            commitFeedback()
                        }
                        true
                    }
                    AndroidKeyEvent.KEYCODE_3 -> {
                        if (!overlaysOpen && status == SessionStatus.READY) {
                            controller.selectMode(BreathMode.RESONANT)
                            commitFeedback()
                        }
                        true
                    }
                    AndroidKeyEvent.KEYCODE_C -> {
                        // Modal confirm / completion surfaces own the chain; C is
                        // only a root shortcut when no overlay is open.
                        if (!overlaysOpen) openJournal()
                        true
                    }
                    AndroidKeyEvent.KEYCODE_S -> {
                        if (!overlaysOpen) openSettings()
                        true
                    }
                    AndroidKeyEvent.KEYCODE_ESCAPE -> {
                        // Esc always goes through the controller's priority chain
                        // (clear confirm -> end confirm -> settings -> session ->
                        // completion -> journal -> activity close).
                        controller.handleBackNavigation()
                        true
                    }
                    else -> false
                }
            }
            // Space lives in the bubble phase: the focused cloud/CTA Button,
            // mode card, chip or Switch consumes Space to activate itself first;
            // only when no focused control handles it does the root toggle the
            // session globally. Repeat and overlay cases are guarded here too.
            .onKeyEvent { event ->
                val native = event.nativeKeyEvent
                if (native.action != AndroidKeyEvent.ACTION_DOWN) return@onKeyEvent false
                if (native.repeatCount != 0) return@onKeyEvent false
                if (native.keyCode != AndroidKeyEvent.KEYCODE_SPACE) return@onKeyEvent false
                if (overlaysOpen) return@onKeyEvent false
                toggleSession()
                true
            },
    ) {
        // The exact window content tree is extracted as [BreathStagePanel] so
        // the JVM Roborazzi screenshot tests render the real panel without the
        // Spatial-only Augment/Subwindow/navigator hosts.
        BreathStagePanel(
            controller = controller,
            copy = copy,
            onOpenJournal = ::openJournal,
            onToggleLocale = {
                commitFeedback()
                controller.toggleLocale()
            },
            onOpenSettings = ::openSettings,
            onCloudToggle = ::toggleSession,
            onEnd = {
                commitFeedback()
                controller.requestEnd()
            },
            onConfigCommit = ::commitFeedback,
        )

        // Bottom Augment glass capsule: status + quick language switch only.
        Augment(
            anchor = NormalizedPoint3D.Bottom,
            alignment = AugmentContentAlignment.TopCenter,
            offset = DpOffset3D(x = 0.dp, y = (-24).dp, z = 24.dp),
            followViewpoints = followPoints,
            cornerRadius = CloudbreathTokens.RadiusPill,
            enableMaterialBackground = !opaque,
        ) {
            // The pill tree is extracted as [BreathStatusPill] so the JVM
            // screenshot tests can render the real Augment content as an
            // ordinary bottom overlay without the Spatial ornament host.
            BreathStatusPill(
                statusText = augmentStatus,
                localeShort = copy.languageShortOther,
                textScale = ts,
                opaque = opaque,
                onToggleLocale = {
                    commitFeedback()
                    controller.toggleLocale()
                },
            )
        }

        // Modal cards + settings Subwindow (back priority is in the controller).
        if (controller.endConfirmOpen) {
            EndConfirmCard(
                controller = controller,
                copy = copy,
                onContinue = {
                    commitFeedback()
                    controller.dismissEndConfirm()
                },
                onConfirmEnd = {
                    if (controller.settings.hapticsEnabled) haptic.confirmSelection()
                    audioCue.playCommitCue()
                    controller.confirmEndEarly()
                },
            )
        }

        if (controller.clearConfirmOpen) {
            ClearDataConfirmCard(
                controller = controller,
                copy = copy,
                onCancel = {
                    commitFeedback()
                    controller.closeClearConfirm()
                },
                onConfirm = {
                    if (controller.settings.hapticsEnabled) haptic.destructiveConfirm()
                    audioCue.playCloseCue()
                    controller.clearJournal()
                },
            )
        }

        controller.completionInfo?.let {
            CompletionPanel(
                controller = controller,
                copy = copy,
                onPlayAgain = {
                    commitFeedback()
                    controller.startSession()
                },
                onViewJournal = ::openJournal,
                onDone = {
                    commitFeedback()
                    controller.backToReady()
                },
            )
        }

        if (controller.settingsOpen) {
            Subwindow(
                followViewpoints = followPoints,
                placement = SubwindowPlacement.Right,
                focusable = true,
            ) {
                SettingsSubwindowContent(
                    controller = controller,
                    copy = copy,
                    onClose = {
                        commitFeedback()
                        controller.closeSettings()
                    },
                    onReplayOnboarding = {
                        // Clear the seen flag and close the settings subwindow;
                        // BreathStagePanel recomposes and shows the guide again
                        // while the stage is READY.
                        controller.updateSettings { it.copy(onboardingSeen = false) }
                        controller.closeSettings()
                    },
                )
            }
        }
    }
}

/**
 * The renderable 2D content of the main breathing window inside the Spatial
 * panel: the glass window frame with the top brand/action bar, the left
 * 440dp configuration panel (rhythm / duration / soundscape) and the central
 * cloud stage with phase text, countdown, progress and the primary controls.
 *
 * This tree contains no Spatial SDK panel/scene APIs (no `Augment` /
 * `Subwindow` / navigator / haptic locals / frame pump), so it is the exact
 * composable rendered by the JVM Roborazzi screenshot tests with sample
 * state. The real [BreathStageScreen] hosts it inside the Spatial
 * `DefaultWindowContainer`, adds the engine frame loop / feedback and wraps
 * the status pill in the native [Augment] ornament plus the modal and
 * settings Subwindow layers.
 */
@Composable
internal fun BreathStagePanel(
    controller: CloudbreathController,
    copy: CloudbreathCopy,
    onOpenJournal: () -> Unit,
    onToggleLocale: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloudToggle: () -> Unit,
    onEnd: () -> Unit,
    onConfigCommit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = controller.settings
    val ts = settings.textScale
    val opaque = settings.reduceTransparency
    val reduceMotion = settings.reduceMotion
    val status = controller.sessionStatus
    val frame = controller.frame
    val phaseLabel = phaseLabel(copy, frame?.phase)
    val cloudA11y = when (status) {
        SessionStatus.RUNNING -> copy.cloudA11yRunning(phaseLabel)
        SessionStatus.PAUSED -> copy.cloudA11yPaused
        else -> copy.cloudA11yStart
    }

    // The whole panel tree is wrapped so the first-run onboarding scrim can
    // cover the exact window content (including the 20dp outer inset) while
    // the glass stage stays mounted behind it.
    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = modifier
            .fillMaxSize()
            // 20dp outer inset (token WindowPadding is 24dp and stays used by
            // the journal window): the five-program 3+2 grid added a full chip
            // row, so the stage frame trades 4dp of outer margin for the
            // duration tier row staying above the fold at 1120x680.
            .padding(20.dp)
            .cloudGlassSurface(
                shape = RoundedCornerShape(CloudbreathTokens.RadiusWindow),
                fill = CloudbreathTokens.GlassWindow,
                opaque = opaque,
            )
            // Inner vertical padding tightened after the five-program grid:
            // the first screen must still show the duration tier row above the
            // pinned cue footer.
            .padding(horizontal = CloudbreathTokens.PanelPadding, vertical = 6.dp),
        // Tightened from GapMin(16) / 12 / 8 so the 1120x680 first screen keeps
        // the whole config group stack (five-sequence grid + rhythm + duration)
        // above the pinned cue footer.
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        TopBar(
            copy = copy,
            textScale = ts,
            onOpenJournal = onOpenJournal,
            onToggleLocale = onToggleLocale,
            onOpenSettings = onOpenSettings,
        )

        controller.recoveryNoticeKey?.let { key ->
            RecoveryBanner(
                key = key,
                copy = copy,
                textScale = ts,
                onDismiss = { controller.dismissRecoveryNotice() },
            )
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CloudbreathTokens.SectionGap),
        ) {
            ConfigPanel(
                controller = controller,
                copy = copy,
                textScale = ts,
                opaque = opaque,
                locked = status == SessionStatus.RUNNING || status == SessionStatus.PAUSED,
                onConfigCommit = onConfigCommit,
                modifier = Modifier
                    .width(440.dp)
                    .fillMaxHeight(),
            )

            StagePanel(
                controller = controller,
                copy = copy,
                textScale = ts,
                opaque = opaque,
                reduceMotion = reduceMotion,
                status = status,
                frame = frame,
                phaseLabel = phaseLabel,
                cloudA11y = cloudA11y,
                onCloudToggle = onCloudToggle,
                onEnd = onEnd,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
    }

        // First-run guide: only on a fresh READY controller (onboardingSeen
        // defaults false). Both actions persist the flag via updateSettings,
        // which recomposes this state away; the primary action additionally
        // starts the first breath through the same cloud/CTA toggle path.
        val showOnboarding = !settings.onboardingSeen && status == SessionStatus.READY
        if (showOnboarding) {
            FirstRunOnboardingCard(
                copy = copy,
                textScale = ts,
                opaque = opaque,
                onPrimary = {
                    controller.updateSettings { it.copy(onboardingSeen = true) }
                    onCloudToggle()
                },
                onSecondary = {
                    controller.updateSettings { it.copy(onboardingSeen = true) }
                },
            )
        }
    }
}

/**
 * The bottom Augment status pill content (status line + quick locale switch),
 * extracted from the Spatial [Augment] host so the JVM screenshot tests can
 * render the same tree as an ordinary bottom-aligned overlay.
 */
@Composable
internal fun BreathStatusPill(
    statusText: String,
    localeShort: String,
    textScale: Float,
    opaque: Boolean,
    onToggleLocale: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .cloudGlassSurface(
                shape = RoundedCornerShape(CloudbreathTokens.RadiusPill),
                fill = CloudbreathTokens.GlassPill,
                opaque = opaque,
            )
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
    ) {
        Text(
            text = statusText,
            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
            fontWeight = CloudbreathTokens.BodyWeight,
            color = CloudbreathTokens.TextSecondary,
            maxLines = 1,
        )
        Button(
            onClick = onToggleLocale,
            modifier = Modifier.spatialHitTarget(),
            colors = ButtonDefaults.buttonColors(
                containerColor = CloudbreathTokens.AccentSurface,
                contentColor = CloudbreathTokens.TextOnAccent,
            ),
        ) {
            Text(
                text = localeShort,
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                fontWeight = CloudbreathTokens.StrongWeight,
            )
        }
    }
}

private fun phaseLabel(copy: CloudbreathCopy, phase: Phase?): String = when (phase) {
    Phase.INHALE -> copy.phaseInhale
    Phase.EXHALE -> copy.phaseExhale
    Phase.HOLD_IN, Phase.HOLD_OUT -> copy.phaseHold
    null -> copy.phaseInhale
}

@Composable
private fun TopBar(
    copy: CloudbreathCopy,
    textScale: Float,
    onOpenJournal: () -> Unit,
    onToggleLocale: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = CloudbreathIcons.CloudBrand,
                contentDescription = null,
                tint = CloudbreathTokens.AccentSurface,
                modifier = Modifier.size(34.dp),
            )
            Column {
                Text(
                    text = copy.brandTitle,
                    fontSize = CloudbreathTokens.scaled(CloudbreathTokens.TitleSize, textScale),
                    fontWeight = CloudbreathTokens.StrongWeight,
                    color = CloudbreathTokens.TextPrimary,
                )
                Text(
                    text = copy.brandSubtitle,
                    fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                    fontWeight = CloudbreathTokens.BodyWeight,
                    color = CloudbreathTokens.TextMuted,
                )
            }
        }
        TopBarAction(
            label = copy.openJournal,
            icon = CloudbreathIcons.Calendar,
            textScale = textScale,
            onClick = onOpenJournal,
        )
        TopBarAction(
            label = copy.languageShortOther,
            textScale = textScale,
            // V16: the language toggle is a neutral GlassControl capsule like
            // Journal/Settings, not the single accent CTA — the three top-bar
            // actions share one visual axis.
            accent = false,
            onClick = onToggleLocale,
        )
        TopBarAction(
            label = copy.openSettings,
            icon = PicoIcons.Filled.Gear,
            textScale = textScale,
            onClick = onOpenSettings,
        )
    }
}

@Composable
private fun TopBarAction(
    label: String,
    textScale: Float,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    accent: Boolean = false,
) {
    Button(
        onClick = onClick,
        modifier = Modifier.spatialHitTarget(),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (accent) CloudbreathTokens.AccentSurface else CloudbreathTokens.GlassControl,
            contentColor = if (accent) CloudbreathTokens.TextOnAccent else CloudbreathTokens.TextPrimary,
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (accent) CloudbreathTokens.TextOnAccent else CloudbreathTokens.AccentInk,
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                text = label,
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                fontWeight = CloudbreathTokens.StrongWeight,
            )
        }
    }
}

@Composable
private fun RecoveryBanner(
    key: String,
    copy: CloudbreathCopy,
    textScale: Float,
    onDismiss: () -> Unit,
) {
    val message = when (key) {
        JournalStore.RECOVERY_RESTORED -> copy.recoveryRestored
        JournalStore.RECOVERY_RESET -> copy.recoveryReset
        CloudbreathController.RECOVERY_UNKNOWN_KEY -> copy.recoveryUnknownVersion
        CloudbreathController.RECOVERY_WRITE_FAILED_KEY -> copy.recoveryWriteFailed
        else -> null
    } ?: return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .cloudGlassSurface(
                shape = RoundedCornerShape(CloudbreathTokens.RadiusControl),
                fill = CloudbreathTokens.DangerSurface,
                opaque = false,
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
    ) {
        Icon(
            imageVector = PicoIcons.Outlined.Info,
            contentDescription = null,
            tint = CloudbreathTokens.DangerInk,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = message,
            modifier = Modifier.weight(1f),
            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
            fontWeight = CloudbreathTokens.BodyWeight,
            color = CloudbreathTokens.TextPrimary,
        )
        Button(
            onClick = onDismiss,
            modifier = Modifier.spatialHitTarget(),
            colors = ButtonDefaults.buttonColors(
                containerColor = CloudbreathTokens.GlassControl,
                contentColor = CloudbreathTokens.TextPrimary,
            ),
        ) {
            Text(
                text = copy.noticeDismiss,
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                fontWeight = CloudbreathTokens.StrongWeight,
            )
        }
    }
}

/** Compact main-panel soundscape quick pick (SPEC §5.1 wireframe: 无/雨/鸟鸣/风). */
private enum class SoundQuickChoice { NONE, RAIN, BIRDS, WIND }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConfigPanel(
    controller: CloudbreathController,
    copy: CloudbreathCopy,
    textScale: Float,
    opaque: Boolean,
    locked: Boolean,
    onConfigCommit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = controller.settings
    // A selected guided program owns rhythm + duration while it is the active
    // configuration: the three rhythm cards and five duration chips render no
    // manual check in READY (the program chip is the single selection truth),
    // and while locked mid-session the rhythm check follows the live frame's
    // current segment mode (e.g. bedtime segment 2 is 4-7-8).
    val program = settings.lastProgramId?.let { SessionPrograms.byId(it) }
    Column(
        modifier = modifier
            .cloudGlassSurface(
                shape = RoundedCornerShape(CloudbreathTokens.RadiusPanel),
                fill = CloudbreathTokens.GlassCard,
                opaque = opaque,
            )
            // Vertical padding tightened to 2dp so the five-program grid plus
            // the program-driven hint still leaves the duration row above the
            // shortened fade ramp at 1120x680.
            .padding(horizontal = 16.dp, vertical = 2.dp),
        // Tight gap between the scroll column, the fixed locked-hint slot and
        // the pinned cue footer.
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        // The scrollable configuration groups occupy the remaining height; the
        // cue-sound compact row is a pinned footer below this box, so the
        // 提示音 switch + volume are visible at scroll=0 on the default
        // 1120x680 first screen instead of sitting past the fold.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            val configScrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(configScrollState),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
            // Guided sequences: five preset multi-segment programs composed only
            // from the three verified modes. The engine auto-switches rhythm at
            // each cumulative boundary; the stage bottom capsule shows the
            // current segment (序列 i/n · mode). Tapping the selected program
            // again clears the selection and returns to manual configuration.
            // Five two-line chips no longer fit as equal-weight rows (a 4-char
            // Chinese name would be clipped at ~77dp per chip), so they flow
            // in a 3+2 grid with ~32% width each and wrap safely at large text.
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                CloudSectionLabel(
                    copy.sectionPrograms,
                    textScale,
                    lineHeight = CloudbreathTokens.scaled(CloudbreathTokens.SectionSize, textScale) * 1.15f,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    // Tight 4dp row gap keeps the 3+2 grid within the first
                    // screen's vertical budget; horizontal 6dp guards width.
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SessionPrograms.ALL.forEach { program ->
                        ProgramSequenceChip(
                            program = program,
                            copy = copy,
                            textScale = textScale,
                            opaque = opaque,
                            selected = settings.lastProgramId == program.id,
                            enabled = !locked,
                            onClick = {
                                controller.selectProgram(
                                    if (settings.lastProgramId == program.id) null else program.id,
                                )
                                onConfigCommit()
                            },
                            modifier = Modifier.fillMaxWidth(0.32f),
                        )
                    }
                }
                val selectedProgramId = settings.lastProgramId
                if (selectedProgramId != null) {
                    copy.programSequence[selectedProgramId]?.let { sequence ->
                        Text(
                            text = sequence,
                            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                            lineHeight = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale) * 1.2f,
                            fontWeight = CloudbreathTokens.BodyWeight,
                            color = CloudbreathTokens.TextMuted,
                            maxLines = 1,
                        )
                    }
                }
                // Explains why the rhythm/duration groups show no manual
                // selection while a sequence is active (V03 consistency).
                Text(
                    text = copy.programDrivenHint,
                    fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                    fontWeight = CloudbreathTokens.BodyWeight,
                    color = CloudbreathTokens.TextMuted,
                    maxLines = 1,
                )
            }

            // Rhythm: label + three 60dp cards in one tight group.
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                CloudSectionLabel(
                    copy.sectionRhythm,
                    textScale,
                    lineHeight = CloudbreathTokens.scaled(CloudbreathTokens.SectionSize, textScale) * 1.15f,
                )
                BreathMode.entries.forEach { mode ->
                    // With a program active the check follows the live segment
                    // while running/paused; in READY (program chosen but not
                    // started) no rhythm card is checked. Manual mode picks
                    // keep reading lastMode.
                    val liveMode = if (locked) controller.frame?.mode else null
                    ModeCard(
                        mode = mode,
                        copy = copy,
                        selected = if (program != null) liveMode == mode else settings.lastMode == mode,
                        enabled = !locked,
                        textScale = textScale,
                        opaque = opaque,
                        onClick = {
                            controller.selectMode(mode)
                            onConfigCommit()
                        },
                    )
                }
            }

            // Duration: five tiers 3/5/10/15/20 as compact chips. They fit one
            // row at the default scale (~359dp of ~408dp content width); the
            // FlowRow wraps instead of clipping at the 1.3x text scale.
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                CloudSectionLabel(
                    copy.sectionDuration,
                    textScale,
                    lineHeight = CloudbreathTokens.scaled(CloudbreathTokens.SectionSize, textScale) * 1.15f,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BreathPatterns.DURATION_OPTIONS_MINUTES.forEach { minutes ->
                        CloudChoiceChip(
                            label = copy.minutesOption(minutes),
                            // A program's total length is the sequence's own
                            // schedule; the manual duration row must not show a
                            // stale blue check (V03 deep-sleep contradiction).
                            selected = if (program != null) false else settings.lastDurationMinutes == minutes,
                            enabled = !locked,
                            textScale = textScale,
                            opaque = opaque,
                            onClick = {
                                controller.selectDurationMinutes(minutes)
                                onConfigCommit()
                            },
                            compact = true,
                        )
                    }
                }
            }

            // Soundscape: compact 无/雨/鸟鸣/风 segments + one volume slider for
            // the selected channel. The full three-channel independent mix with
            // per-channel toggles/volumes lives in the Settings Subwindow
            // (SPEC §5.1 / §5.2); the default state is Rain on at 40%, so the
            // rain segment + its volume sit near the first-screen fold at
            // 1120x680 / textScale=1. The phase cue switch + cue volume are
            // rendered as the pinned [CueSoundCompactRow] footer of this panel
            // (always visible at scroll=0); a bottom fade marks this column as
            // scrollable when the soundscape block extends past the viewport.
            //
            // The small gap before this last group keeps the scroll edge inside
            // empty spacing at scroll=0 for every fixture state (zh/en, shorter
            // Latin card metrics, program hint line); the shortened 14dp fade
            // ramps only over its last ~4dp so no selected chip is washed.
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CloudSectionLabel(copy.sectionSoundscape, textScale)
                SoundscapeSegmentedRow(
                    settings = settings,
                    copy = copy,
                    textScale = textScale,
                    opaque = opaque,
                    onSelect = { choice ->
                        controller.updateSettings { current ->
                            when (choice) {
                                SoundQuickChoice.NONE -> current.copy(
                                    rain = current.rain.copy(enabled = false),
                                    birds = current.birds.copy(enabled = false),
                                    wind = current.wind.copy(enabled = false),
                                )
                                SoundQuickChoice.RAIN -> current.copy(
                                    rain = current.rain.copy(enabled = true),
                                    birds = current.birds.copy(enabled = false),
                                    wind = current.wind.copy(enabled = false),
                                )
                                SoundQuickChoice.BIRDS -> current.copy(
                                    rain = current.rain.copy(enabled = false),
                                    birds = current.birds.copy(enabled = true),
                                    wind = current.wind.copy(enabled = false),
                                )
                                SoundQuickChoice.WIND -> current.copy(
                                    rain = current.rain.copy(enabled = false),
                                    birds = current.birds.copy(enabled = false),
                                    wind = current.wind.copy(enabled = true),
                                )
                            }
                        }
                        onConfigCommit()
                    },
                )

                // In a multi-channel mix (configured from Settings) no segment is
                // exclusively selected; the volume row then targets Rain, the
                // default/first channel.
                val volumeChoice = quickSoundSelection(settings) ?: SoundQuickChoice.RAIN
                val channelName = when (volumeChoice) {
                    SoundQuickChoice.RAIN -> copy.channelRain
                    SoundQuickChoice.BIRDS -> copy.soundBirdsShort
                    SoundQuickChoice.WIND -> copy.channelWind
                    SoundQuickChoice.NONE -> copy.channelRain
                }
                val channelIcon = when (volumeChoice) {
                    SoundQuickChoice.BIRDS -> CloudbreathIcons.Birds
                    SoundQuickChoice.WIND -> CloudbreathIcons.Wind
                    else -> CloudbreathIcons.Rain
                }
                val channel = when (volumeChoice) {
                    SoundQuickChoice.BIRDS -> settings.birds
                    SoundQuickChoice.WIND -> settings.wind
                    else -> settings.rain
                }
                CompactVolumeRow(
                    label = channelName,
                    value = channel.volume,
                    onValueChange = { value ->
                        controller.updateSettings { current ->
                            when (volumeChoice) {
                                SoundQuickChoice.BIRDS ->
                                    current.copy(birds = current.birds.copy(volume = value))
                                SoundQuickChoice.WIND ->
                                    current.copy(wind = current.wind.copy(volume = value))
                                else ->
                                    current.copy(rain = current.rain.copy(volume = value))
                            }
                        }
                    },
                    textScale = textScale,
                    enabled = volumeChoice != SoundQuickChoice.NONE && channel.enabled,
                    icon = channelIcon,
                    contentDescription = copy.channelVolume(
                        channelName,
                        (channel.volume.coerceIn(0f, 1f) * 100).roundToInt(),
                    ),
                )

                // The phase cue switch + cue volume live in the pinned
                // [CueSoundCompactRow] footer below the scroll box.
            }
            } // scrollable config column

            // Subtle bottom fade: the soundscape block continues below the
            // viewport, so the edge reads as scrollable instead of slicing a
            // control. Non-interactive overlay; scroll gestures pass through.
            ConfigScrollBottomFade(modifier = Modifier.align(Alignment.BottomCenter))
        } // scroll box

        // Locked-config notice in a FIXED slot below the scroll box: it never
        // enters the bottom fade ramp, so the two-line lock sentence stays
        // fully readable on the inhale/paused/program store frames (P1 fix).
        // The 12dp vertical padding (vs the 6dp in the first draft) sizes the
        // fixed slot so the weighted scroll viewport's fold lands around
        // y=1042px on the 2240x1360 render: for manual locked frames it sits
        // in the gap between the 时长 heading and the duration chips, and for
        // the program frame (whose sequence caption shifts content down) it
        // sits after the last rhythm card — no half-cut chip or heading.
        if (locked) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .cloudGlassSurface(
                        shape = RoundedCornerShape(CloudbreathTokens.RadiusControl),
                        fill = CloudbreathTokens.GlassControl,
                        opaque = opaque,
                    )
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            ) {
                Text(
                    text = copy.configLockedHint,
                    fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                    fontWeight = CloudbreathTokens.BodyWeight,
                    color = CloudbreathTokens.TextSecondary,
                    maxLines = 2,
                    lineHeight = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale) * 1.3f,
                )
            }
        }

        // Pinned cue-sound footer: switch + volume in one compact row, always
        // visible at scroll=0 at the default 1120x680 window size.
        CueSoundCompactRow(
            label = copy.cueCompactLabel,
            checked = settings.cueSoundEnabled,
            volume = settings.cueVolume,
            onCheckedChange = { value ->
                controller.updateSettings { it.copy(cueSoundEnabled = value) }
            },
            onVolumeChange = { value ->
                controller.updateSettings { it.copy(cueVolume = value) }
            },
            textScale = textScale,
            opaque = opaque,
            switchContentDescription = copy.cueLabel,
            volumeContentDescription = copy.cueVolumeLabel,
            icon = PicoIcons.Filled.VolumeLoud,
        )
    }
}

/**
 * Soft bottom fade at the lower edge of the config scroll column. The gradient
 * stays fully transparent through its upper 72% and ramps to the opaque
 * card-interior milk ([CloudbreathTokens.GlassWindowOpaque], matching the
 * composited [CloudbreathTokens.GlassCard] over the window) only over the last
 * ~4dp of the 14dp overlay, so the blue selected chip row above the fold can
 * never be washed by the ramp (the old 22dp / 60% stop let ~9dp of ramp
 * cover the selected 5-minute chip). A row that reaches the viewport edge
 * still dissolves into the panel at the exact clip instead of showing a
 * hard-clipped text line. The overlay carries no pointer-input modifier;
 * scroll gestures pass through.
 */
@Composable
private fun ConfigScrollBottomFade(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
            .background(
                Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.72f to Color.Transparent,
                    1.0f to CloudbreathTokens.GlassWindowOpaque,
                ),
            ),
    )
}

/**
 * Maps the persisted independent channel flags to the mutually-exclusive quick
 * segment selection: exactly one channel on -> that channel; all off -> [SoundQuickChoice.NONE];
 * a multi-channel mix -> null (no segment highlighted; mixing is managed in Settings).
 */
private fun quickSoundSelection(settings: CloudbreathSettings): SoundQuickChoice? = when {
    settings.rain.enabled && !settings.birds.enabled && !settings.wind.enabled -> SoundQuickChoice.RAIN
    settings.birds.enabled && !settings.rain.enabled && !settings.wind.enabled -> SoundQuickChoice.BIRDS
    settings.wind.enabled && !settings.rain.enabled && !settings.birds.enabled -> SoundQuickChoice.WIND
    !settings.rain.enabled && !settings.birds.enabled && !settings.wind.enabled -> SoundQuickChoice.NONE
    else -> null
}

@Composable
private fun SoundscapeSegmentedRow(
    settings: CloudbreathSettings,
    copy: CloudbreathCopy,
    textScale: Float,
    opaque: Boolean,
    onSelect: (SoundQuickChoice) -> Unit,
) {
    val selection = quickSoundSelection(settings)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SoundQuickChoice.entries.forEach { choice ->
            val label: String
            val icon: ImageVector?
            when (choice) {
                SoundQuickChoice.NONE -> {
                    label = copy.soundNone
                    icon = null
                }
                SoundQuickChoice.RAIN -> {
                    label = copy.channelRain
                    icon = CloudbreathIcons.Rain
                }
                SoundQuickChoice.BIRDS -> {
                    label = copy.soundBirdsShort
                    icon = CloudbreathIcons.Birds
                }
                SoundQuickChoice.WIND -> {
                    label = copy.channelWind
                    icon = CloudbreathIcons.Wind
                }
            }
            CloudChoiceChip(
                label = label,
                selected = selection == choice,
                enabled = true,
                textScale = textScale,
                opaque = opaque,
                onClick = { onSelect(choice) },
                modifier = Modifier.weight(1f),
                compact = true,
                leadingIcon = icon,
                contentDescription = label,
            )
        }
    }
}

/**
 * A guided-sequence choice card: same glass-card language as [ModeCard]
 * (cloud glass surface, 16dp radius, selected blue fill + gradient rim,
 * gaze hover, 60dp minimum hit target and the same locked-state alpha rule).
 * The card shows the bilingual program name and its total minutes; the segment
 * timeline line is rendered by the ConfigPanel below the chip row.
 */
@Composable
private fun ProgramSequenceChip(
    program: SessionProgram,
    copy: CloudbreathCopy,
    selected: Boolean,
    enabled: Boolean,
    textScale: Float,
    opaque: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(CloudbreathTokens.RadiusControl)
    val name = copy.programName[program.id].orEmpty()
    val sequence = copy.programSequence[program.id].orEmpty()
    Box(
        modifier = modifier
            .heightIn(min = CloudbreathTokens.HitMin)
            .cloudGlassSurface(
                shape = shape,
                fill = if (selected) CloudbreathTokens.AccentSurface else CloudbreathTokens.GlassCard,
                opaque = opaque,
                rim = if (selected) CloudbreathTokens.SelectedRim else CloudbreathTokens.EdgeLight,
            )
            .spatialHoverEffect()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "$name，$sequence"
                this.selected = selected
            }
            // Same readability rule as ModeCard / CloudChoiceChip: the selected
            // card stays fully opaque while a locked config recedes the rest.
            .alpha(if (enabled || selected) 1f else 0.6f)
            // 6dp vertical padding keeps the two-line chip at the 60dp HitMin
            // floor (the heightIn below) instead of growing past it.
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = name,
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, textScale),
                fontWeight = CloudbreathTokens.StrongWeight,
                color = if (selected) CloudbreathTokens.TextOnAccent else CloudbreathTokens.TextPrimary,
                maxLines = 1,
            )
            Text(
                text = copy.minutesOption(program.totalMinutes),
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                fontWeight = CloudbreathTokens.BodyWeight,
                color = if (selected) {
                    CloudbreathTokens.TextOnAccent.copy(alpha = 0.9f)
                } else {
                    CloudbreathTokens.TextMuted
                },
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ModeCard(
    mode: BreathMode,
    copy: CloudbreathCopy,
    selected: Boolean,
    enabled: Boolean,
    textScale: Float,
    opaque: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(CloudbreathTokens.RadiusControl)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = CloudbreathTokens.HitMin)
            .cloudGlassSurface(
                shape = shape,
                fill = if (selected) CloudbreathTokens.AccentSurface else CloudbreathTokens.GlassCard,
                opaque = opaque,
                rim = if (selected) CloudbreathTokens.SelectedRim else CloudbreathTokens.EdgeLight,
            )
            .spatialHoverEffect()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "${copy.modeName[mode]}，${copy.modeSubtitle[mode]}"
                this.selected = selected
            }
            // While the config is locked mid-session the selected mode card
            // stays fully opaque (its white text on brand blue must remain the
            // most readable element); only the unselected cards recede.
            .alpha(if (enabled || selected) 1f else 0.6f)
            // 6dp vertical padding keeps the two-line card at the 60dp HitMin
            // floor so the three-card rhythm group stays compact.
            .padding(horizontal = 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = copy.modeName[mode].orEmpty(),
                    fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, textScale),
                    fontWeight = CloudbreathTokens.StrongWeight,
                    color = if (selected) CloudbreathTokens.TextOnAccent else CloudbreathTokens.TextPrimary,
                )
                Text(
                    text = copy.modeSubtitle[mode].orEmpty(),
                    fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                    fontWeight = CloudbreathTokens.BodyWeight,
                    // Pure white on AccentSurface is ~4.95:1; the old 85% white
                    // measured only ~4.06:1 even at full card opacity.
                    color = if (selected) CloudbreathTokens.TextOnAccent
                    else CloudbreathTokens.TextMuted,
                )
            }
            if (selected) {
                Icon(
                    imageVector = PicoIcons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = CloudbreathTokens.TextOnAccent,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun StagePanel(
    controller: CloudbreathController,
    copy: CloudbreathCopy,
    textScale: Float,
    opaque: Boolean,
    reduceMotion: Boolean,
    status: SessionStatus,
    frame: io.github.boulea7.cloudbreath.core.BreathFrame?,
    phaseLabel: String,
    cloudA11y: String,
    onCloudToggle: () -> Unit,
    onEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = status == SessionStatus.RUNNING || status == SessionStatus.PAUSED
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
    ) {
        // Cloud hero: the large gaze+pinch target (>= 300dp visual stage).
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .spatialHoverEffect()
                .clickable(role = Role.Button, onClick = onCloudToggle)
                .semantics { this.contentDescription = cloudA11y },
            contentAlignment = Alignment.Center,
        ) {
            BreathCloud(
                frame = frame,
                status = status,
                reduceMotion = reduceMotion,
                modifier = Modifier.fillMaxSize(),
            )

            if (status == SessionStatus.PAUSED) {
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .cloudGlassSurface(
                            shape = RoundedCornerShape(CloudbreathTokens.RadiusPill),
                            fill = CloudbreathTokens.GlassPill,
                            opaque = opaque,
                        )
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = PicoIcons.Outlined.PlayerPause,
                        contentDescription = null,
                        tint = CloudbreathTokens.AccentInk,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = copy.pausedBadge,
                        fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, textScale),
                        fontWeight = CloudbreathTokens.StrongWeight,
                        color = CloudbreathTokens.TextPrimary,
                    )
                }
            }

            // Phase / countdown (or READY hint) anchored at the bottom of the hero.
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                // Guided-sequence memory point: the auto-switching segment
                // indicator (序列 i/n · 当前节律). Only multi-segment programs
                // render it; plain mode sessions keep the old phase stack.
                if (active && frame != null && frame.segmentCount > 1) {
                    Text(
                        text = copy.programSegmentIndicator(
                            frame.segmentIndex + 1,
                            frame.segmentCount,
                            copy.modeName[frame.mode].orEmpty(),
                        ),
                        modifier = Modifier
                            .cloudGlassSurface(
                                shape = RoundedCornerShape(CloudbreathTokens.RadiusPill),
                                fill = CloudbreathTokens.GlassPill,
                                opaque = opaque,
                            )
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                        fontWeight = CloudbreathTokens.StrongWeight,
                        color = CloudbreathTokens.AccentInk,
                        maxLines = 1,
                    )
                }
                if (status == SessionStatus.READY) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = PicoIcons.Filled.Hand,
                            contentDescription = null,
                            tint = CloudbreathTokens.AccentInk,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = copy.hintReady,
                            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, textScale),
                            fontWeight = CloudbreathTokens.StrongWeight,
                            color = CloudbreathTokens.TextPrimary,
                        )
                    }
                    Text(
                        text = copy.hintReadyModes,
                        fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                        fontWeight = CloudbreathTokens.BodyWeight,
                        color = CloudbreathTokens.TextMuted,
                    )
                } else if (active && frame != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        AnimatedContent(
                            targetState = phaseLabel,
                            transitionSpec = {
                                fadeIn(tween(CloudbreathTokens.PHASE_FADE_MS)) togetherWith
                                    fadeOut(tween(CloudbreathTokens.PHASE_FADE_MS))
                            },
                            label = "phaseLabel",
                        ) { label ->
                            Text(
                                text = label,
                                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.TitleSize, textScale),
                                fontWeight = CloudbreathTokens.StrongWeight,
                                color = CloudbreathTokens.TextSecondary,
                            )
                        }
                        Text(
                            text = frame.phaseCountdownSeconds.toString(),
                            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.PhaseCountSize, textScale),
                            fontWeight = CloudbreathTokens.StrongWeight,
                            color = CloudbreathTokens.AccentInk,
                        )
                    }
                    if (status == SessionStatus.PAUSED) {
                        Text(
                            text = copy.pausedHint,
                            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                            fontWeight = CloudbreathTokens.BodyWeight,
                            color = CloudbreathTokens.TextMuted,
                        )
                    }
                }
            }
        }

        // Session remaining + total progress.
        if (active && frame != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
            ) {
                CloudProgressBar(
                    progress = frame.sessionProgress,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = copy.remainingLabel(CloudbreathTime.formatMmSs(frame.sessionRemainingMs)),
                    fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                    fontWeight = CloudbreathTokens.StrongWeight,
                    color = CloudbreathTokens.TextSecondary,
                )
                Text(
                    // frame.cycleCount is the number of FULLY completed cycles;
                    // the session is currently inside cycle completed+1, and the
                    // string is ordinal ("第 N 个周期" / "Cycle N"), so show
                    // the in-progress cycle number.
                    text = copy.cycleCount(frame.cycleCount + 1),
                    fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                    fontWeight = CloudbreathTokens.BodyWeight,
                    color = CloudbreathTokens.TextMuted,
                )
            }
        }

        // Primary control row. Center the CTA + end group on the cloud stage
        // axis (V17): spacedBy alone left-packed the pair against the stage's
        // left edge; Alignment.CenterHorizontally keeps the 24dp destructive
        // gap and puts the group on the cloud's vertical centerline.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(
                CloudbreathTokens.DestructiveGap,
                Alignment.CenterHorizontally,
            ),
        ) {
            val (ctaLabel, ctaIcon) = when (status) {
                SessionStatus.RUNNING -> copy.pause to PicoIcons.Outlined.PlayerPause
                SessionStatus.PAUSED -> copy.resume to PicoIcons.Outlined.PlayerPlay
                else -> copy.start to PicoIcons.Outlined.PlayerPlay
            }
            Button(
                onClick = onCloudToggle,
                modifier = Modifier
                    .spatialHitTarget()
                    .heightIn(min = CloudbreathTokens.HitMin),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CloudbreathTokens.AccentSurface,
                    contentColor = CloudbreathTokens.TextOnAccent,
                ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = ctaIcon,
                        contentDescription = null,
                        tint = CloudbreathTokens.TextOnAccent,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = ctaLabel,
                        fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, textScale),
                        fontWeight = CloudbreathTokens.StrongWeight,
                    )
                }
            }
            if (active) {
                Button(
                    onClick = onEnd,
                    modifier = Modifier.spatialHitTarget(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloudbreathTokens.GlassControl,
                        contentColor = CloudbreathTokens.TextPrimary,
                    ),
                ) {
                    Text(
                        text = copy.end,
                        fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, textScale),
                        fontWeight = CloudbreathTokens.StrongWeight,
                    )
                }
            }
        }
    }
}

/** Slim rounded session progress bar with a cloud-blue gradient fill. */
@Composable
private fun CloudProgressBar(progress: Double, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(CloudbreathTokens.RadiusPill)
    val fraction = progress.coerceIn(0.0, 1.0).toFloat()
    Box(
        modifier = modifier
            .height(10.dp)
            .clip(shape)
            .background(CloudbreathTokens.ProgressTrack),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(10.dp)
                .clip(shape)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(CloudbreathTokens.AccentSurface, CloudbreathTokens.CloudBlueLight),
                    ),
                ),
        )
    }
}

