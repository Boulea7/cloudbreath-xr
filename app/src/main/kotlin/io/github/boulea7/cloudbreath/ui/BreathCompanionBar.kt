package io.github.boulea7.cloudbreath.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.IconButton
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.icons.PicoIcons
import com.pico.spatial.ui.design.icons.outlined.PlayerPause
import com.pico.spatial.ui.design.icons.outlined.PlayerPlay
import io.github.boulea7.cloudbreath.core.BreathFrame
import io.github.boulea7.cloudbreath.core.Phase
import io.github.boulea7.cloudbreath.core.SessionStatus
import io.github.boulea7.cloudbreath.i18n.CloudbreathCopy
import io.github.boulea7.cloudbreath.tokens.CloudbreathTokens
import io.github.boulea7.cloudbreath.tokens.cloudGlassSurface
import io.github.boulea7.cloudbreath.tokens.spatialHitTarget

/** Coarse three-way phase shown by the cross-window companion strip. */
enum class CompanionPhaseKind { INHALE, HOLD, EXHALE }

/**
 * Immutable companion-strip snapshot mapped from the SAME [BreathFrame] /
 * [SessionStatus] the main window's cloud stage renders (the shared
 * `CloudbreathController` Compose state). Null when no session is active
 * (READY / COMPLETED), so the journal window hides the strip.
 */
data class CompanionSnapshot(
    val paused: Boolean,
    val kind: CompanionPhaseKind,
    /** Ceiling seconds left in the current phase (same digit as the stage countdown). */
    val phaseRemainingSeconds: Int,
    /** 0..1 progress inside the current phase. */
    val phaseProgress: Float,
)

/**
 * Pure phase mapping for the multi-window companion bar; unit-tested in
 * `BreathCompanionMappingTest`. The engine's four [Phase] values collapse to
 * the judge-facing 吸 / 停 / 呼 grouping (both hold phases map to HOLD).
 */
object BreathCompanionMapper {

    fun snapshot(status: SessionStatus, frame: BreathFrame?): CompanionSnapshot? {
        if (frame == null) return null
        return when (status) {
            SessionStatus.RUNNING, SessionStatus.PAUSED -> CompanionSnapshot(
                paused = status == SessionStatus.PAUSED,
                kind = when (frame.phase) {
                    Phase.INHALE -> CompanionPhaseKind.INHALE
                    Phase.EXHALE -> CompanionPhaseKind.EXHALE
                    Phase.HOLD_IN, Phase.HOLD_OUT -> CompanionPhaseKind.HOLD
                },
                phaseRemainingSeconds = frame.phaseCountdownSeconds,
                phaseProgress = frame.phaseProgress.toFloat().coerceIn(0f, 1f),
            )
            // READY (frame null anyway) and COMPLETED (completion panel owns the
            // main window) show no live companion strip.
            SessionStatus.READY, SessionStatus.COMPLETED -> null
        }
    }

    fun phaseLabel(copy: CloudbreathCopy, kind: CompanionPhaseKind): String = when (kind) {
        CompanionPhaseKind.INHALE -> copy.phaseInhale
        CompanionPhaseKind.HOLD -> copy.phaseHold
        CompanionPhaseKind.EXHALE -> copy.phaseExhale
    }
}

/**
 * Slim "实时呼吸伴侣条" pinned at the top of the independent journal /
 * check-in window. It mirrors the live phase of the main window through the
 * shared controller state: a small pulsing cloud dot (static while paused or
 * with reduced motion), the localized phase label (吸气 / 屏息 / 呼气), the
 * remaining phase seconds and a thin phase-progress bar, plus a paused tag.
 * The state cluster is one merged semantics node; when [onToggleSession] is
 * supplied the bar tail renders an independent brand-blue pause/resume
 * IconButton so the calendar window can control the SAME session
 * cross-window (the button is its own focusable semantics node, not swallowed
 * by the row's merged description).
 */
@Composable
fun BreathCompanionBar(
    snapshot: CompanionSnapshot,
    copy: CloudbreathCopy,
    textScale: Float,
    opaque: Boolean,
    reduceMotion: Boolean,
    onToggleSession: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val phaseLabel = BreathCompanionMapper.phaseLabel(copy, snapshot.kind)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .cloudGlassSurface(
                shape = RoundedCornerShape(CloudbreathTokens.RadiusPill),
                fill = CloudbreathTokens.GlassPill,
                opaque = opaque,
            )
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {
                    this.contentDescription = copy.companionA11y(phaseLabel, snapshot.phaseRemainingSeconds)
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CompanionPulseDot(active = !snapshot.paused && !reduceMotion)
            Text(
                text = phaseLabel,
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                fontWeight = CloudbreathTokens.StrongWeight,
                color = CloudbreathTokens.TextPrimary,
                maxLines = 1,
            )
            Text(
                text = copy.companionSeconds(snapshot.phaseRemainingSeconds),
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                fontWeight = CloudbreathTokens.StrongWeight,
                color = CloudbreathTokens.AccentInk,
                maxLines = 1,
            )
            CompanionPhaseBar(
                progress = snapshot.phaseProgress,
                modifier = Modifier.weight(1f),
            )
            if (snapshot.paused) {
                Text(
                    text = copy.pausedBadge,
                    fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                    fontWeight = CloudbreathTokens.StrongWeight,
                    color = CloudbreathTokens.AccentInk,
                    maxLines = 1,
                    modifier = Modifier
                        .background(
                            color = CloudbreathTokens.AccentSoft,
                            shape = RoundedCornerShape(CloudbreathTokens.RadiusPill),
                        )
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
        }
        IconButton(
            onClick = { onToggleSession?.invoke() },
            enabled = onToggleSession != null,
            modifier = Modifier.spatialHitTarget(),
            colors = ButtonDefaults.buttonColors(
                containerColor = CloudbreathTokens.AccentSurface,
                contentColor = CloudbreathTokens.TextOnAccent,
            ),
            shape = RoundedCornerShape(CloudbreathTokens.RadiusPill),
        ) {
            Icon(
                imageVector = if (snapshot.paused) {
                    PicoIcons.Outlined.PlayerPlay
                } else {
                    PicoIcons.Outlined.PlayerPause
                },
                contentDescription = if (snapshot.paused) copy.resume else copy.pause,
                tint = CloudbreathTokens.TextOnAccent,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/**
 * Small original cloud mark with a gentle scale/alpha pulse while live. The
 * infinite transition is composed only while [active] (live session and
 * motion enabled): a paused or reduced-motion dot renders the static brand
 * mark and must not keep the Compose frame clock pumping. Conditional
 * composition also keeps the JVM Roborazzi captures deterministic and fast
 * under Robolectric's paused looper (an always-composed infinite transition
 * otherwise spins frame dispatch until the worker heap OOMs).
 */
@Composable
private fun CompanionPulseDot(active: Boolean) {
    if (active) {
        val transition = rememberInfiniteTransition(label = "companionPulse")
        val pulse by transition.animateFloat(
            initialValue = 0.82f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "companionPulseScale",
        )
        Icon(
            imageVector = CloudbreathIcons.CloudBrand,
            contentDescription = null,
            tint = CloudbreathTokens.AccentSurface,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                    alpha = 0.75f + 0.25f * ((pulse - 0.82f) / 0.30f).coerceIn(0f, 1f)
                },
        )
    } else {
        Icon(
            imageVector = CloudbreathIcons.CloudBrand,
            contentDescription = null,
            tint = CloudbreathTokens.AccentSurface,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Slim 6dp phase progress bar with the brand cloud-blue gradient fill. */
@Composable
private fun CompanionPhaseBar(progress: Float, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(CloudbreathTokens.RadiusPill)
    val fraction = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .height(6.dp)
            .background(CloudbreathTokens.ProgressTrack, shape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(6.dp)
                .background(
                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                        colors = listOf(CloudbreathTokens.AccentSurface, CloudbreathTokens.CloudBlueLight),
                    ),
                    shape,
                ),
        )
    }
}
