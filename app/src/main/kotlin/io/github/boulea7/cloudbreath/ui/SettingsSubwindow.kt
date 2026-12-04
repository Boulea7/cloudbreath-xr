package io.github.boulea7.cloudbreath.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.icons.PicoIcons
import com.pico.spatial.ui.design.icons.filled.VolumeLoud
import com.pico.spatial.ui.design.icons.outlined.Delete
import io.github.boulea7.cloudbreath.core.AmbientChannelSettings
import io.github.boulea7.cloudbreath.core.AppLocale
import io.github.boulea7.cloudbreath.i18n.CloudbreathCopy
import io.github.boulea7.cloudbreath.state.CloudbreathController
import io.github.boulea7.cloudbreath.tokens.CloudbreathTokens
import io.github.boulea7.cloudbreath.tokens.cloudGlassSurface
import io.github.boulea7.cloudbreath.tokens.spatialHitTarget
import kotlin.math.roundToInt

/**
 * Right-side native Subwindow (SPEC §5.1): language, reduce transparency,
 * three text-size steps, reduce motion, haptics, cue tone + volume, the three
 * mixable ambient channels with independent volumes, data/privacy, clear data
 * and about / credits. The content scrolls inside a bounded 360dp panel and the
 * header close button is wired to the back-priority chain by the caller.
 */
@Composable
fun SettingsSubwindowContent(
    controller: CloudbreathController,
    copy: CloudbreathCopy,
    onClose: () -> Unit,
    /**
     * Initial scroll offset in pixels for the bounded scroll column. Production
     * always uses the default (top); the JVM store screenshot passes a large
     * value to frame the three-channel soundscape mix instead of the language
     * rows above the fold.
     */
    initialScrollY: Int = 0,
    /** Re-shows the first-run three-step guide (persists onboardingSeen=false). */
    onReplayOnboarding: () -> Unit = {},
    /**
     * Maximum panel height. Production uses the designed 680dp bounded
     * Subwindow with an internal scroll column. The JVM settings-top store
     * frame uses a taller capture frame (w360dp-h830dp-xhdpi) and passes the
     * matching cap so the language / text-size / accessibility switches and
     * the cue-sound + cue-volume rows all fit above the fold with a clean
     * card edge (the 60dp-hit rows make the chain ~820dp tall at the Large
     * text step; the originally suggested 720dp frame still clipped the cue
     * volume row).
     */
    panelMaxHeight: Dp = 680.dp,
) {
    val settings = controller.settings
    val ts = settings.textScale
    val opaque = settings.reduceTransparency

    Column(
        modifier = Modifier
            .width(CloudbreathTokens.SubwindowWidth)
            .heightIn(max = panelMaxHeight)
            .cloudGlassSurface(
                shape = RoundedCornerShape(CloudbreathTokens.RadiusWindow),
                fill = CloudbreathTokens.GlassElevated,
                opaque = opaque,
            )
            .padding(CloudbreathTokens.WindowPadding),
        verticalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = copy.settingsTitle,
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.TitleSize, ts),
                fontWeight = CloudbreathTokens.StrongWeight,
                color = CloudbreathTokens.TextPrimary,
            )
            Button(
                onClick = onClose,
                modifier = Modifier.spatialHitTarget(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CloudbreathTokens.GlassControl,
                    contentColor = CloudbreathTokens.TextPrimary,
                ),
            ) {
                Text(
                    text = copy.settingsClose,
                    fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, ts),
                    fontWeight = CloudbreathTokens.StrongWeight,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState(initial = initialScrollY)),
            verticalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
        ) {
            // Language -------------------------------------------------------
            CloudSectionLabel(copy.settingLanguage, ts)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
            ) {
                CloudChoiceChip(
                    label = copy.localeZhName,
                    selected = settings.locale == AppLocale.ZH_CN,
                    enabled = true,
                    textScale = ts,
                    opaque = opaque,
                    onClick = {
                        if (settings.locale != AppLocale.ZH_CN) {
                            controller.updateSettings { it.copy(locale = AppLocale.ZH_CN) }
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                CloudChoiceChip(
                    label = copy.localeEnName,
                    selected = settings.locale == AppLocale.EN_US,
                    enabled = true,
                    textScale = ts,
                    opaque = opaque,
                    onClick = {
                        if (settings.locale != AppLocale.EN_US) {
                            controller.updateSettings { it.copy(locale = AppLocale.EN_US) }
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            CloudToggleRow(
                label = copy.settingReduceTransparency,
                checked = settings.reduceTransparency,
                onCheckedChange = { value ->
                    controller.updateSettings { it.copy(reduceTransparency = value) }
                },
                textScale = ts,
            )

            // Text size ------------------------------------------------------
            CloudSectionLabel(copy.settingTextSize, ts)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
            ) {
                TextSizeOption(
                    label = copy.textSizeNormal,
                    scale = CloudbreathSettingsTextScale.NORMAL,
                    current = settings.textScale,
                    copy = copy,
                    ts = ts,
                    opaque = opaque,
                    modifier = Modifier.weight(1f),
                    onSelect = { scale ->
                        controller.updateSettings { it.copy(textScale = scale) }
                    },
                )
                TextSizeOption(
                    label = copy.textSizeLarge,
                    scale = CloudbreathSettingsTextScale.LARGE,
                    current = settings.textScale,
                    copy = copy,
                    ts = ts,
                    opaque = opaque,
                    modifier = Modifier.weight(1f),
                    onSelect = { scale ->
                        controller.updateSettings { it.copy(textScale = scale) }
                    },
                )
                TextSizeOption(
                    label = copy.textSizeLarger,
                    scale = CloudbreathSettingsTextScale.LARGER,
                    current = settings.textScale,
                    copy = copy,
                    ts = ts,
                    opaque = opaque,
                    modifier = Modifier.weight(1f),
                    onSelect = { scale ->
                        controller.updateSettings { it.copy(textScale = scale) }
                    },
                )
            }

            CloudToggleRow(
                label = copy.settingReduceMotion,
                checked = settings.reduceMotion,
                onCheckedChange = { value ->
                    controller.updateSettings { it.copy(reduceMotion = value) }
                },
                textScale = ts,
            )
            CloudToggleRow(
                label = copy.settingHaptics,
                checked = settings.hapticsEnabled,
                onCheckedChange = { value ->
                    controller.updateSettings { it.copy(hapticsEnabled = value) }
                },
                textScale = ts,
            )
            // Replay the lightweight first-run guide: the host clears
            // onboardingSeen and closes this subwindow so the card reappears
            // over the READY stage.
            Button(
                onClick = onReplayOnboarding,
                modifier = Modifier
                    .fillMaxWidth()
                    .spatialHitTarget(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CloudbreathTokens.GlassControl,
                    contentColor = CloudbreathTokens.TextPrimary,
                ),
            ) {
                Text(
                    text = copy.replayOnboarding,
                    fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, ts),
                    fontWeight = CloudbreathTokens.StrongWeight,
                )
            }
            CloudToggleRow(
                label = copy.settingCueSound,
                checked = settings.cueSoundEnabled,
                onCheckedChange = { value ->
                    controller.updateSettings { it.copy(cueSoundEnabled = value) }
                },
                textScale = ts,
            )
            CloudVolumeRow(
                label = copy.settingCueVolume,
                value = settings.cueVolume,
                onValueChange = { value ->
                    controller.updateSettings { it.copy(cueVolume = value) }
                },
                textScale = ts,
                enabled = settings.cueSoundEnabled,
                icon = PicoIcons.Filled.VolumeLoud,
                contentDescription = copy.cueVolumeLabel,
            )

            CloudDivider()

            // Ambient mix ----------------------------------------------------
            CloudSectionLabel(copy.sectionAudioMix, ts)
            ChannelControl(
                copy = copy,
                name = copy.channelRain,
                icon = CloudbreathIcons.Rain,
                channel = settings.rain,
                textScale = ts,
                opaque = opaque,
                onEnabled = { enabled ->
                    controller.updateSettings { it.copy(rain = it.rain.copy(enabled = enabled)) }
                },
                onVolume = { volume ->
                    controller.updateSettings { it.copy(rain = it.rain.copy(volume = volume)) }
                },
            )
            ChannelControl(
                copy = copy,
                name = copy.channelBirds,
                icon = CloudbreathIcons.Birds,
                channel = settings.birds,
                textScale = ts,
                opaque = opaque,
                onEnabled = { enabled ->
                    controller.updateSettings { it.copy(birds = it.birds.copy(enabled = enabled)) }
                },
                onVolume = { volume ->
                    controller.updateSettings { it.copy(birds = it.birds.copy(volume = volume)) }
                },
            )
            ChannelControl(
                copy = copy,
                name = copy.channelWind,
                icon = CloudbreathIcons.Wind,
                channel = settings.wind,
                textScale = ts,
                opaque = opaque,
                onEnabled = { enabled ->
                    controller.updateSettings { it.copy(wind = it.wind.copy(enabled = enabled)) }
                },
                onVolume = { volume ->
                    controller.updateSettings { it.copy(wind = it.wind.copy(volume = volume)) }
                },
            )

            CloudDivider()

            // Privacy / data -------------------------------------------------
            CloudSectionLabel(copy.sectionDataPrivacy, ts)
            Text(
                text = copy.privacyBody,
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, ts),
                fontWeight = CloudbreathTokens.BodyWeight,
                color = CloudbreathTokens.TextSecondary,
                lineHeight = (CloudbreathTokens.MetaSize.value * ts * 1.4f).sp,
            )

            // Health / safety disclaimer (onboarding #14 landing point): same
            // full non-medical statement as PRIVACY.md section 9, placed after
            // the data & privacy paragraph and before the clear-data action.
            CloudSectionLabel(copy.sectionSafety, ts)
            Text(
                text = copy.safetyNoteFull,
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, ts),
                fontWeight = CloudbreathTokens.BodyWeight,
                color = CloudbreathTokens.TextSecondary,
                lineHeight = (CloudbreathTokens.MetaSize.value * ts * 1.4f).sp,
            )
            Button(
                onClick = { controller.openClearConfirm() },
                modifier = Modifier
                    .fillMaxWidth()
                    .spatialHitTarget(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CloudbreathTokens.DangerSurface,
                    contentColor = CloudbreathTokens.DangerInk,
                ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = PicoIcons.Outlined.Delete,
                        contentDescription = null,
                        tint = CloudbreathTokens.DangerInk,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = copy.clearData,
                        fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, ts),
                        fontWeight = CloudbreathTokens.StrongWeight,
                    )
                }
            }

            CloudDivider()

            // About ----------------------------------------------------------
            CloudSectionLabel(copy.sectionAbout, ts)
            Text(
                text = copy.aboutVersion,
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, ts),
                fontWeight = CloudbreathTokens.StrongWeight,
                color = CloudbreathTokens.TextPrimary,
            )
            Text(
                text = copy.aboutLicense,
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, ts),
                fontWeight = CloudbreathTokens.BodyWeight,
                color = CloudbreathTokens.TextMuted,
                lineHeight = (CloudbreathTokens.MetaSize.value * ts * 1.35f).sp,
            )
        }
    }
}

@Composable
private fun TextSizeOption(
    label: String,
    scale: Float,
    current: Float,
    copy: CloudbreathCopy,
    ts: Float,
    opaque: Boolean,
    modifier: Modifier = Modifier,
    onSelect: (Float) -> Unit,
) {
    // Snap comparison to the supported steps.
    val selected = kotlin.math.abs(current - scale) < 0.01f
    CloudChoiceChip(
        label = label,
        selected = selected,
        enabled = true,
        textScale = ts,
        opaque = opaque,
        onClick = { onSelect(scale) },
        modifier = modifier,
        compact = true,
        contentDescription = "$copy.settingTextSize: $label",
    )
}

@Composable
private fun ChannelControl(
    copy: CloudbreathCopy,
    name: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    channel: AmbientChannelSettings,
    textScale: Float,
    opaque: Boolean,
    onEnabled: (Boolean) -> Unit,
    onVolume: (Float) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        CloudToggleRow(
            label = name,
            checked = channel.enabled,
            onCheckedChange = onEnabled,
            textScale = textScale,
            contentDescription = name,
        )
        CloudVolumeRow(
            label = "",
            value = channel.volume,
            onValueChange = onVolume,
            textScale = textScale,
            enabled = channel.enabled,
            icon = icon,
            contentDescription = copy.channelVolume(
                name,
                (channel.volume.coerceIn(0f, 1f) * 100).roundToInt(),
            ),
        )
    }
}

/** Local alias so the settings file references the canonical scale constants. */
private object CloudbreathSettingsTextScale {
    const val NORMAL: Float = 1.0f
    const val LARGE: Float = 1.15f
    const val LARGER: Float = 1.3f
}
