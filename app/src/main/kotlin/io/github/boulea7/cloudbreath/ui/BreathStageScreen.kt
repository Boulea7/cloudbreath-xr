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
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import io.github.boulea7.cloudbreath.core.CloudbreathTime
import io.github.boulea7.cloudbreath.core.JournalStore
import io.github.boulea7.cloudbreath.core.Phase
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

/**
 * The main window single-screen breathing stage (SPEC §5.1): top brand/action
 * bar, left bounded configuration panel (rhythm / duration / soundscape), the
 * central original Canvas cloud with phase text + countdown + session progress,
 * the primary start/pause/resume + end controls, the bottom Augment status
 * pill, the settings Subwindow and all modal cards.
 *
 * All three input channels converge here: gaze+pinch on the cloud / controls,
 * controller ray + trigger (PICO controls), and the keyboard handler
 * (Space/Enter toggle, 1/2/3 modes, C journal, S settings, Esc back).
 */
@Composable
fun BreathStageScreen(controller: CloudbreathController) {
    val copy = CloudbreathStrings.forLocale(controller.settings.locale)
    val settings = controller.settings
    val ts = settings.textScale
    val opaque = settings.reduceTransparency
    val reduceMotion = settings.reduceMotion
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

    val phaseLabel = phaseLabel(copy, frame?.phase)
    val cloudA11y = when (status) {
        SessionStatus.RUNNING -> copy.cloudA11yRunning(phaseLabel)
        SessionStatus.PAUSED -> copy.cloudA11yPaused
        else -> copy.cloudA11yStart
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
            .onPreviewKeyEvent { event ->
                val native = event.nativeKeyEvent
                if (native.action != AndroidKeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                when (native.keyCode) {
                    AndroidKeyEvent.KEYCODE_SPACE, AndroidKeyEvent.KEYCODE_ENTER -> {
                        if (overlaysOpen) false else {
                            toggleSession()
                            true
                        }
                    }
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
                        openJournal()
                        true
                    }
                    AndroidKeyEvent.KEYCODE_S -> {
                        openSettings()
                        true
                    }
                    AndroidKeyEvent.KEYCODE_ESCAPE -> {
                        controller.handleBackNavigation()
                        true
                    }
                    else -> false
                }
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(CloudbreathTokens.WindowPadding)
                .cloudGlassSurface(
                    shape = RoundedCornerShape(CloudbreathTokens.RadiusWindow),
                    fill = CloudbreathTokens.GlassWindow,
                    opaque = opaque,
                )
                .padding(CloudbreathTokens.WindowPadding),
            verticalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
        ) {
            TopBar(
                copy = copy,
                textScale = ts,
                onOpenJournal = ::openJournal,
                onToggleLocale = {
                    commitFeedback()
                    controller.toggleLocale()
                },
                onOpenSettings = ::openSettings,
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
                    onConfigCommit = ::commitFeedback,
                    modifier = Modifier
                        .width(400.dp)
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
                    onCloudToggle = ::toggleSession,
                    onEnd = {
                        commitFeedback()
                        controller.requestEnd()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        }

        // Bottom Augment glass capsule: status + quick language switch only.
        Augment(
            anchor = NormalizedPoint3D.Bottom,
            alignment = AugmentContentAlignment.TopCenter,
            offset = DpOffset3D(x = 0.dp, y = (-24).dp, z = 24.dp),
            followViewpoints = followPoints,
            cornerRadius = CloudbreathTokens.RadiusPill,
            enableMaterialBackground = !opaque,
        ) {
            Row(
                modifier = Modifier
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
                    text = augmentStatus,
                    fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, ts),
                    fontWeight = CloudbreathTokens.BodyWeight,
                    color = CloudbreathTokens.TextSecondary,
                    maxLines = 1,
                )
                Button(
                    onClick = {
                        commitFeedback()
                        controller.toggleLocale()
                    },
                    modifier = Modifier.spatialHitTarget(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloudbreathTokens.AccentSurface,
                        contentColor = CloudbreathTokens.TextOnAccent,
                    ),
                ) {
                    Text(
                        text = copy.languageShortOther,
                        fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, ts),
                        fontWeight = CloudbreathTokens.StrongWeight,
                    )
                }
            }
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
                )
            }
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
            accent = true,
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
    Column(
        modifier = modifier
            .cloudGlassSurface(
                shape = RoundedCornerShape(CloudbreathTokens.RadiusPanel),
                fill = CloudbreathTokens.GlassCard,
                opaque = opaque,
            )
            .padding(CloudbreathTokens.CardPadding),
        verticalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
        ) {
            CloudSectionLabel(copy.sectionRhythm, textScale)
            BreathMode.entries.forEach { mode ->
                ModeCard(
                    mode = mode,
                    copy = copy,
                    selected = settings.lastMode == mode,
                    enabled = !locked,
                    textScale = textScale,
                    opaque = opaque,
                    onClick = {
                        controller.selectMode(mode)
                        onConfigCommit()
                    },
                )
            }

            CloudSectionLabel(copy.sectionDuration, textScale)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
            ) {
                BreathPatterns.DURATION_OPTIONS_MINUTES.forEach { minutes ->
                    CloudChoiceChip(
                        label = copy.minutesOption(minutes),
                        selected = settings.lastDurationMinutes == minutes,
                        enabled = !locked,
                        textScale = textScale,
                        opaque = opaque,
                        onClick = {
                            controller.selectDurationMinutes(minutes)
                            onConfigCommit()
                        },
                        modifier = Modifier.weight(1f),
                        compact = true,
                    )
                }
            }
            if (locked) {
                Text(
                    text = copy.configLockedHint,
                    fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                    fontWeight = CloudbreathTokens.BodyWeight,
                    color = CloudbreathTokens.TextMuted,
                )
            }

            CloudDivider()

            CloudSectionLabel(copy.sectionSoundscape, textScale)
            CloudToggleRow(
                label = copy.channelRain,
                checked = settings.rain.enabled,
                onCheckedChange = { value ->
                    controller.updateSettings { it.copy(rain = it.rain.copy(enabled = value)) }
                },
                textScale = textScale,
            )
            CloudVolumeRow(
                label = "",
                value = settings.rain.volume,
                onValueChange = { value ->
                    controller.updateSettings { it.copy(rain = it.rain.copy(volume = value)) }
                },
                textScale = textScale,
                enabled = settings.rain.enabled,
                icon = CloudbreathIcons.Rain,
            )
            CloudToggleRow(
                label = copy.channelBirds,
                checked = settings.birds.enabled,
                onCheckedChange = { value ->
                    controller.updateSettings { it.copy(birds = it.birds.copy(enabled = value)) }
                },
                textScale = textScale,
            )
            CloudVolumeRow(
                label = "",
                value = settings.birds.volume,
                onValueChange = { value ->
                    controller.updateSettings { it.copy(birds = it.birds.copy(volume = value)) }
                },
                textScale = textScale,
                enabled = settings.birds.enabled,
                icon = CloudbreathIcons.Birds,
            )
            CloudToggleRow(
                label = copy.channelWind,
                checked = settings.wind.enabled,
                onCheckedChange = { value ->
                    controller.updateSettings { it.copy(wind = it.wind.copy(enabled = value)) }
                },
                textScale = textScale,
            )
            CloudVolumeRow(
                label = "",
                value = settings.wind.volume,
                onValueChange = { value ->
                    controller.updateSettings { it.copy(wind = it.wind.copy(volume = value)) }
                },
                textScale = textScale,
                enabled = settings.wind.enabled,
                icon = CloudbreathIcons.Wind,
            )

            CloudToggleRow(
                label = copy.cueLabel,
                checked = settings.cueSoundEnabled,
                onCheckedChange = { value ->
                    controller.updateSettings { it.copy(cueSoundEnabled = value) }
                },
                textScale = textScale,
            )
            CloudVolumeRow(
                label = copy.cueVolumeLabel,
                value = settings.cueVolume,
                onValueChange = { value ->
                    controller.updateSettings { it.copy(cueVolume = value) }
                },
                textScale = textScale,
                enabled = settings.cueSoundEnabled,
                icon = PicoIcons.Filled.VolumeLoud,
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
                fill = if (selected) CloudbreathTokens.AccentSurface else CloudbreathTokens.GlassSurface,
                opaque = opaque,
                rim = if (selected) CloudbreathTokens.SelectedRim else CloudbreathTokens.EdgeLight,
            )
            .spatialHoverEffect()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "${copy.modeName[mode]}，${copy.modeSubtitle[mode]}"
                this.selected = selected
            }
            .alpha(if (enabled) 1f else 0.55f)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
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
                    color = if (selected) CloudbreathTokens.TextOnAccent.copy(alpha = 0.85f)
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
                    text = copy.cycleCount(frame.cycleCount),
                    fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                    fontWeight = CloudbreathTokens.BodyWeight,
                    color = CloudbreathTokens.TextMuted,
                )
            }
        }

        // Primary control row.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CloudbreathTokens.DestructiveGap),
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

