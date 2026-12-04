package io.github.boulea7.cloudbreath.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.icons.PicoIcons
import com.pico.spatial.ui.design.icons.outlined.ArrowLeft
import com.pico.spatial.ui.design.icons.outlined.CheckCircle
import com.pico.spatial.ui.design.icons.outlined.PlayerPlay
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import io.github.boulea7.cloudbreath.core.CloudbreathTime
import io.github.boulea7.cloudbreath.core.BreathMode
import io.github.boulea7.cloudbreath.i18n.CloudbreathCopy
import io.github.boulea7.cloudbreath.state.CloudbreathController
import io.github.boulea7.cloudbreath.tokens.CloudbreathTokens
import io.github.boulea7.cloudbreath.tokens.cloudGlassSurface
import io.github.boulea7.cloudbreath.tokens.spatialHitTarget

/**
 * Full-window modal scrim for in-main-window confirmation cards and the
 * completion panel. The scrim consumes touches so gaze/pinch outside the card
 * never reaches the stage behind it; the action performed on scrim click is
 * chosen by the caller. End/Clear confirm cards pass the safe cancel action;
 * the completion panel passes a no-op so its summary can only be dismissed via
 * its three buttons or the Esc back chain (SPEC §4.2 COMPLETED actions).
 */
@Composable
private fun CloudModalScrim(
    onScrimClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CloudbreathTokens.Scrim)
            .clickable(role = Role.Button, onClick = onScrimClick)
            .semantics { },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** END_CONFIRM card (SPEC §4.2 step 8): continue vs end-and-record. */
@Composable
fun EndConfirmCard(
    controller: CloudbreathController,
    copy: CloudbreathCopy,
    onContinue: () -> Unit,
    onConfirmEnd: () -> Unit,
) {
    val ts = controller.settings.textScale
    val opaque = controller.settings.reduceTransparency
    val elapsedMs = controller.frame?.activeElapsedMs ?: 0L
    CloudModalScrim(onScrimClick = onContinue) {
        Column(
            modifier = Modifier
                .width(560.dp)
                .cloudGlassSurface(
                    shape = RoundedCornerShape(CloudbreathTokens.RadiusWindow),
                    fill = CloudbreathTokens.GlassElevated,
                    opaque = opaque,
                )
                .padding(CloudbreathTokens.WindowPadding + 8.dp),
            verticalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
        ) {
            Text(
                text = copy.endConfirmTitle,
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.TitleSize, ts),
                fontWeight = CloudbreathTokens.StrongWeight,
                color = CloudbreathTokens.TextPrimary,
            )
            Text(
                text = copy.endConfirmBody(CloudbreathTime.formatMmSs(elapsedMs)),
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, ts),
                fontWeight = CloudbreathTokens.BodyWeight,
                color = CloudbreathTokens.TextSecondary,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(CloudbreathTokens.DestructiveGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onContinue,
                    modifier = Modifier
                        .weight(1f)
                        .spatialHitTarget(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloudbreathTokens.AccentSurface,
                        contentColor = CloudbreathTokens.TextOnAccent,
                    ),
                ) {
                    Text(
                        text = copy.continuePractice,
                        fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, ts),
                        fontWeight = CloudbreathTokens.StrongWeight,
                    )
                }
                Button(
                    onClick = onConfirmEnd,
                    modifier = Modifier
                        .weight(1f)
                        .spatialHitTarget(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloudbreathTokens.DangerSurface,
                        contentColor = CloudbreathTokens.DangerInk,
                    ),
                ) {
                    Text(
                        text = copy.endAndRecord,
                        fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, ts),
                        fontWeight = CloudbreathTokens.StrongWeight,
                    )
                }
            }
        }
    }
}

/** Clear-all-journal confirmation inside Settings (24dp destructive spacing). */
@Composable
fun ClearDataConfirmCard(
    controller: CloudbreathController,
    copy: CloudbreathCopy,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val ts = controller.settings.textScale
    val opaque = controller.settings.reduceTransparency
    CloudModalScrim(onScrimClick = onCancel) {
        Column(
            modifier = Modifier
                .width(520.dp)
                .cloudGlassSurface(
                    shape = RoundedCornerShape(CloudbreathTokens.RadiusWindow),
                    fill = CloudbreathTokens.GlassElevated,
                    opaque = opaque,
                )
                .padding(CloudbreathTokens.WindowPadding + 8.dp),
            verticalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
        ) {
            Text(
                text = copy.clearConfirmTitle,
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.TitleSize, ts),
                fontWeight = CloudbreathTokens.StrongWeight,
                color = CloudbreathTokens.TextPrimary,
            )
            Text(
                text = copy.clearConfirmBody,
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, ts),
                fontWeight = CloudbreathTokens.BodyWeight,
                color = CloudbreathTokens.TextSecondary,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(CloudbreathTokens.DestructiveGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onCancel,
                    modifier = Modifier
                        .weight(1f)
                        .spatialHitTarget(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloudbreathTokens.GlassControl,
                        contentColor = CloudbreathTokens.TextPrimary,
                    ),
                ) {
                    Text(
                        text = copy.clearConfirmCancel,
                        fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, ts),
                        fontWeight = CloudbreathTokens.StrongWeight,
                    )
                }
                Button(
                    onClick = onConfirm,
                    modifier = Modifier
                        .weight(1f)
                        .spatialHitTarget(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloudbreathTokens.DangerSurface,
                        contentColor = CloudbreathTokens.DangerInk,
                    ),
                ) {
                    Text(
                        text = copy.clearConfirmConfirm,
                        fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, ts),
                        fontWeight = CloudbreathTokens.StrongWeight,
                    )
                }
            }
        }
    }
}

/** COMPLETED panel (SPEC §4.2 step 7): summary + streak/minutes + actions. */
@Composable
fun CompletionPanel(
    controller: CloudbreathController,
    copy: CloudbreathCopy,
    onPlayAgain: () -> Unit,
    onViewJournal: () -> Unit,
    onDone: () -> Unit,
) {
    val info = controller.completionInfo ?: return
    val ts = controller.settings.textScale
    val opaque = controller.settings.reduceTransparency
    val modeName = copy.modeName[BreathMode.fromId(info.checkIn.mode)] ?: info.checkIn.mode

    // The completion panel is intentionally non-dismissable via its scrim:
    // after natural completion the cloud remains visible beside the card and a
    // habitual pinch on it must not close the summary (SPEC §4.2 defines only
    // play-again / view-journal / done + Esc). The scrim still consumes input.
    CloudModalScrim(onScrimClick = { }) {
        Column(
            modifier = Modifier
                .width(620.dp)
                .cloudGlassSurface(
                    shape = RoundedCornerShape(CloudbreathTokens.RadiusWindow),
                    fill = CloudbreathTokens.GlassElevated,
                    opaque = opaque,
                )
                .padding(CloudbreathTokens.WindowPadding + 8.dp),
            verticalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(CloudbreathTokens.OkSurface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = PicoIcons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = CloudbreathTokens.OkInk,
                    modifier = Modifier.size(44.dp),
                )
            }
            Text(
                text = if (info.natural) copy.completedTitle else copy.endedTitle,
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.DisplaySize, ts),
                fontWeight = CloudbreathTokens.StrongWeight,
                color = CloudbreathTokens.TextPrimary,
            )
            Text(
                text = when {
                    // First-ever session gets the dedicated saved-check-in line
                    // (onboarding report §7); later natural completions keep the
                    // mode + planned-minutes summary.
                    info.natural && info.firstSession -> copy.completedFirstSubtitle
                    info.natural -> copy.completedSubtitle(modeName, info.checkIn.plannedMinutes)
                    else -> copy.earlySubtitle(modeName, info.checkIn.plannedMinutes, info.checkIn.actualSeconds)
                },
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, ts),
                fontWeight = CloudbreathTokens.BodyWeight,
                color = CloudbreathTokens.TextSecondary,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
            ) {
                CompletionStat(value = info.streak, label = copy.statStreak, textScale = ts, opaque = opaque, modifier = Modifier.weight(1f))
                CompletionStat(value = info.totalMinutes, label = copy.statTotalMinutes, textScale = ts, opaque = opaque, modifier = Modifier.weight(1f))
                CompletionStat(value = info.monthDays, label = copy.statMonthDays, textScale = ts, opaque = opaque, modifier = Modifier.weight(1f))
            }

            Button(
                onClick = onPlayAgain,
                modifier = Modifier
                    .fillMaxWidth()
                    .spatialHitTarget(),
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
                        imageVector = PicoIcons.Outlined.PlayerPlay,
                        contentDescription = null,
                        tint = CloudbreathTokens.TextOnAccent,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = copy.playAgain,
                        fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, ts),
                        fontWeight = CloudbreathTokens.StrongWeight,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
            ) {
                Button(
                    onClick = onViewJournal,
                    modifier = Modifier
                        .weight(1f)
                        .spatialHitTarget(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloudbreathTokens.GlassControl,
                        contentColor = CloudbreathTokens.TextPrimary,
                    ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = CloudbreathIcons.Calendar,
                            contentDescription = null,
                            tint = CloudbreathTokens.AccentInk,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = copy.viewJournal,
                            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, ts),
                            fontWeight = CloudbreathTokens.StrongWeight,
                        )
                    }
                }
                Button(
                    onClick = onDone,
                    modifier = Modifier
                        .weight(1f)
                        .spatialHitTarget(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        contentColor = CloudbreathTokens.TextSecondary,
                    ),
                ) {
                    Icon(
                        imageVector = PicoIcons.Outlined.ArrowLeft,
                        contentDescription = null,
                        tint = CloudbreathTokens.TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = copy.backToReady,
                        fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, ts),
                        fontWeight = CloudbreathTokens.StrongWeight,
                    )
                }
            }

            // Non-medical safety footnote pinned under the action row so every
            // completion frame carries the disclaimer (r3 safety productization).
            Text(
                text = copy.completionFootnote,
                modifier = Modifier.fillMaxWidth(),
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, ts),
                fontWeight = CloudbreathTokens.BodyWeight,
                color = CloudbreathTokens.TextMuted,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun CompletionStat(
    value: Int,
    label: String,
    textScale: Float,
    opaque: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .cloudGlassSurface(
                shape = RoundedCornerShape(CloudbreathTokens.RadiusPanel),
                fill = CloudbreathTokens.GlassCard,
                opaque = opaque,
            )
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value.toString(),
            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetricNumberSize, textScale),
            fontWeight = CloudbreathTokens.StrongWeight,
            color = CloudbreathTokens.AccentInk,
        )
        Text(
            text = label,
            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
            fontWeight = CloudbreathTokens.BodyWeight,
            color = CloudbreathTokens.TextMuted,
        )
    }
}
