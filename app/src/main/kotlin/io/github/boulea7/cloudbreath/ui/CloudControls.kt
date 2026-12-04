package io.github.boulea7.cloudbreath.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.Slider
import com.pico.spatial.ui.design.SliderDefaults
import com.pico.spatial.ui.design.Switch
import com.pico.spatial.ui.design.SwitchDefaults
import com.pico.spatial.ui.design.Text
import io.github.boulea7.cloudbreath.tokens.CloudbreathTokens
import io.github.boulea7.cloudbreath.tokens.cloudGlassSurface
import io.github.boulea7.cloudbreath.tokens.spatialHitTarget
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import kotlin.math.roundToInt

/** Section heading used in the config panel and settings Subwindow. */
@Composable
fun CloudSectionLabel(
    text: String,
    textScale: Float,
    modifier: Modifier = Modifier,
    lineHeight: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
) {
    Text(
        text = text,
        modifier = modifier,
        fontSize = CloudbreathTokens.scaled(CloudbreathTokens.SectionSize, textScale),
        lineHeight = lineHeight,
        fontWeight = CloudbreathTokens.StrongWeight,
        color = CloudbreathTokens.TextPrimary,
    )
}

/**
 * Branded colors for the PICO [Switch]. The design library's default checked
 * track is its Azure (#0079FF), which clashes with the single Cloudbreath
 * brand blue [CloudbreathTokens.AccentSurface] (#4A63E8); the off track uses
 * the warm hairline token so no dark/grey solid stroke is introduced.
 */
@Composable
private fun cloudSwitchColors() = SwitchDefaults.switchColors(
    checkedTrackColor = CloudbreathTokens.AccentSurface,
    checkedThumbColor = Color.White,
    uncheckedTrackColor = CloudbreathTokens.HairlineStrong,
    uncheckedThumbColor = Color.White,
)

/**
 * Branded colors for the PICO [Slider]: cloud-blue filled progress over a
 * warm hairline rail and a white thumb. [CloudbreathTokens.AccentSurfacePressed]
 * is the fill while the thumb is hovered / pressed / dragged (the library's
 * `progressHighColor` interaction slot). The blue fill-to-warm-rail contrast
 * is >= 3:1 at every volume value.
 */
@Composable
private fun cloudSliderColors() = SliderDefaults.sliderColors(
    trackColor = CloudbreathTokens.HairlineStrong,
    progressColor = CloudbreathTokens.AccentSurface,
    progressHighColor = CloudbreathTokens.AccentSurfacePressed,
    thumbColor = Color.White,
    thumbHighColor = Color.White,
    segmentDotColor = CloudbreathTokens.HairlineStrong,
)

/** Label + PICO switch row; the switch carries the 60dp hit target. */
@Composable
fun CloudToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    textScale: Float,
    modifier: Modifier = Modifier,
    contentDescription: String = label,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = CloudbreathTokens.HitMin),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, textScale),
            fontWeight = CloudbreathTokens.BodyWeight,
            color = CloudbreathTokens.TextPrimary,
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = cloudSwitchColors(),
            modifier = Modifier
                .spatialHitTarget()
                .semantics { this.contentDescription = contentDescription },
        )
    }
}

/** Label + percentage + PICO volume slider (0..1). */
@Composable
fun CloudVolumeRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    textScale: Float,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    /** Accessible name for the slider, e.g. `copy.channelVolume(name, percent)`. */
    contentDescription: String? = null,
) {
    val percent = (value.coerceIn(0f, 1f) * 100).roundToInt()
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) CloudbreathTokens.AccentInk else CloudbreathTokens.TextMuted,
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                fontWeight = CloudbreathTokens.BodyWeight,
                color = CloudbreathTokens.TextSecondary,
            )
            Text(
                text = "$percent%",
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                fontWeight = CloudbreathTokens.StrongWeight,
                color = CloudbreathTokens.TextMuted,
            )
        }
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            enabled = enabled,
            valueRange = 0f..1f,
            colors = cloudSliderColors(),
            modifier = Modifier
                .fillMaxWidth()
                .spatialHitTarget()
                .semantics {
                    this.contentDescription = contentDescription ?: label
                },
        )
    }
}

/**
 * Compact single-row volume control for the main config panel's segmented
 * soundscape picker: channel icon + short name + percentage share one 60dp-tall
 * row with the slider, so the default rain channel's control fits the
 * first-screen budget at 1120x680 / textScale=1. The slider itself carries
 * [contentDescription] (typically `channelVolume(name, percent)`).
 */
@Composable
fun CompactVolumeRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    textScale: Float,
    enabled: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    val percent = (value.coerceIn(0f, 1f) * 100).roundToInt()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = CloudbreathTokens.HitMin),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) CloudbreathTokens.AccentInk else CloudbreathTokens.TextMuted,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = label,
            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
            fontWeight = CloudbreathTokens.StrongWeight,
            color = if (enabled) CloudbreathTokens.TextPrimary else CloudbreathTokens.TextMuted,
            maxLines = 1,
        )
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            enabled = enabled,
            valueRange = 0f..1f,
            colors = cloudSliderColors(),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = CloudbreathTokens.HitMin)
                .semantics { this.contentDescription = contentDescription },
        )
        Text(
            text = "$percent%",
            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
            fontWeight = CloudbreathTokens.StrongWeight,
            color = CloudbreathTokens.TextMuted,
            maxLines = 1,
        )
    }
}

/**
 * Compact one-row cue-sound control pinned as the main config panel's fixed
 * footer: speaker icon + short label + branded switch + volume slider +
 * percentage share one 60dp-tall glass row. It keeps the 提示音 switch and its
 * volume visible at scroll=0 in the default 1120x680 main window instead of
 * burying two stacked rows at the end of the scrolling config column. The
 * switch and slider keep their full semantic names ([switchContentDescription]
 * / [volumeContentDescription]); the visible [label] is the short form.
 */
@Composable
fun CueSoundCompactRow(
    label: String,
    checked: Boolean,
    volume: Float,
    onCheckedChange: (Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit,
    textScale: Float,
    opaque: Boolean,
    switchContentDescription: String,
    volumeContentDescription: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
) {
    val percent = (volume.coerceIn(0f, 1f) * 100).roundToInt()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = CloudbreathTokens.HitMin)
            .cloudGlassSurface(
                shape = RoundedCornerShape(CloudbreathTokens.RadiusControl),
                fill = CloudbreathTokens.GlassCard,
                opaque = opaque,
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) CloudbreathTokens.AccentInk else CloudbreathTokens.TextMuted,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
            fontWeight = CloudbreathTokens.StrongWeight,
            color = if (checked) CloudbreathTokens.TextPrimary else CloudbreathTokens.TextMuted,
            maxLines = 1,
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = cloudSwitchColors(),
            modifier = Modifier
                .spatialHitTarget()
                .semantics { this.contentDescription = switchContentDescription },
        )
        Slider(
            value = volume.coerceIn(0f, 1f),
            onValueChange = onVolumeChange,
            enabled = checked,
            valueRange = 0f..1f,
            colors = cloudSliderColors(),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = CloudbreathTokens.HitMin)
                .semantics { this.contentDescription = volumeContentDescription },
        )
        Text(
            text = "$percent%",
            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
            fontWeight = CloudbreathTokens.StrongWeight,
            color = CloudbreathTokens.TextMuted,
            maxLines = 1,
        )
    }
}

/**
 * A selectable glass chip / card with the native gaze-hover treatment and a
 * 60dp minimum hit target. Selected chips use the cloud-blue fill + gradient
 * rim; unselected use the milk-glass surface.
 */
@Composable
fun CloudChoiceChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    textScale: Float,
    opaque: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    contentDescription: String? = null,
    compact: Boolean = false,
) {
    val shape = RoundedCornerShape(CloudbreathTokens.RadiusControl)
    // Unselected chips share the 72% GlassCard of the config panel cards so
    // the chip row reads as one card family against the GlassCard panel; the
    // opaque path early-returns to a solid fill regardless of this alpha.
    val fill = if (selected) CloudbreathTokens.AccentSurface else CloudbreathTokens.GlassCard
    val rim = if (selected) CloudbreathTokens.SelectedRim else CloudbreathTokens.EdgeLight
    Box(
        modifier = modifier
            .heightIn(min = CloudbreathTokens.HitMin)
            .cloudGlassSurface(shape = shape, fill = fill, opaque = opaque, rim = rim)
            .spatialHoverEffect()
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                this.contentDescription = contentDescription ?: label
                this.selected = selected
            }
            // A locked config only recedes the unselected options; the selected
            // chip keeps full opacity so the current choice stays readable at
            // 1-1.5 m during a session (review finding: selected chip was the
            // hardest-to-read element).
            .alpha(if (enabled || selected) 1f else 0.6f)
            .padding(horizontal = if (compact) 8.dp else 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) CloudbreathTokens.TextOnAccent else CloudbreathTokens.AccentInk,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = label,
                fontSize = CloudbreathTokens.scaled(
                    if (compact) CloudbreathTokens.MetaSize else CloudbreathTokens.BodySize,
                    textScale,
                ),
                fontWeight = CloudbreathTokens.StrongWeight,
                color = if (selected) CloudbreathTokens.TextOnAccent else CloudbreathTokens.TextPrimary,
                maxLines = 1,
            )
        }
    }
}

/** Thin warm hairline divider (never a dark stroke). */
@Composable
fun CloudDivider(modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .heightIn(min = 1.dp)
            .background(CloudbreathTokens.Hairline),
    )
}
