package io.github.boulea7.cloudbreath.platform

import android.content.SharedPreferences
import io.github.boulea7.cloudbreath.core.AmbientChannelSettings
import io.github.boulea7.cloudbreath.core.AppLocale
import io.github.boulea7.cloudbreath.core.BreathPatterns
import io.github.boulea7.cloudbreath.core.BreathMode
import io.github.boulea7.cloudbreath.core.CloudbreathSettings

/**
 * Maps the `cloudbreath_settings` SharedPreferences table (SPEC §6.1) to the
 * pure [CloudbreathSettings] model and back. Every read is tolerant of missing
 * / out-of-range values and the result is normalized; every write uses
 * `apply()` so slider drags and toggles never block the UI thread.
 */
object SettingsPrefs {

    fun load(prefs: SharedPreferences): CloudbreathSettings {
        val settings = CloudbreathSettings(
            locale = AppLocale.fromCode(prefs.getString(CloudbreathSettings.KEY_LOCALE, AppLocale.ZH_CN.code)),
            reduceTransparency = prefs.getBoolean(CloudbreathSettings.KEY_REDUCE_TRANSPARENCY, false),
            textScale = CloudbreathSettings.normalizeTextScale(
                prefs.getFloat(CloudbreathSettings.KEY_TEXT_SCALE, CloudbreathSettings.TEXT_SCALE_NORMAL),
            ),
            reduceMotion = prefs.getBoolean(CloudbreathSettings.KEY_REDUCE_MOTION, false),
            hapticsEnabled = prefs.getBoolean(CloudbreathSettings.KEY_HAPTICS_ENABLED, true),
            cueSoundEnabled = prefs.getBoolean(CloudbreathSettings.KEY_CUE_SOUND_ENABLED, true),
            cueVolume = CloudbreathSettings.clampVolume(
                prefs.getFloat(CloudbreathSettings.KEY_CUE_VOLUME, CloudbreathSettings.DEFAULT_CUE_VOLUME),
            ),
            rain = AmbientChannelSettings(
                enabled = prefs.getBoolean(CloudbreathSettings.KEY_AMBIENT_RAIN_ENABLED, true),
                volume = CloudbreathSettings.clampVolume(
                    prefs.getFloat(CloudbreathSettings.KEY_AMBIENT_RAIN_VOLUME, CloudbreathSettings.DEFAULT_RAIN_VOLUME),
                ),
            ),
            birds = AmbientChannelSettings(
                enabled = prefs.getBoolean(CloudbreathSettings.KEY_AMBIENT_BIRDS_ENABLED, false),
                volume = CloudbreathSettings.clampVolume(
                    prefs.getFloat(CloudbreathSettings.KEY_AMBIENT_BIRDS_VOLUME, CloudbreathSettings.DEFAULT_AMBIENT_VOLUME),
                ),
            ),
            wind = AmbientChannelSettings(
                enabled = prefs.getBoolean(CloudbreathSettings.KEY_AMBIENT_WIND_ENABLED, false),
                volume = CloudbreathSettings.clampVolume(
                    prefs.getFloat(CloudbreathSettings.KEY_AMBIENT_WIND_VOLUME, CloudbreathSettings.DEFAULT_AMBIENT_VOLUME),
                ),
            ),
            lastMode = BreathMode.fromId(prefs.getString(CloudbreathSettings.KEY_LAST_MODE, BreathMode.RESONANT.id)),
            lastDurationMinutes = prefs.getInt(
                CloudbreathSettings.KEY_LAST_DURATION_MINUTES,
                BreathPatterns.DEFAULT_DURATION_MINUTES,
            ).takeIf { it in BreathPatterns.DURATION_OPTIONS_MINUTES }
                ?: BreathPatterns.DEFAULT_DURATION_MINUTES,
            lastProgramId = prefs.getString(CloudbreathSettings.KEY_LAST_PROGRAM, null),
            onboardingSeen = prefs.getBoolean(CloudbreathSettings.KEY_ONBOARDING_SEEN, false),
        )
        return settings.normalized()
    }

    fun persist(prefs: SharedPreferences, settings: CloudbreathSettings) {
        prefs.edit()
            .putString(CloudbreathSettings.KEY_LOCALE, settings.locale.code)
            .putBoolean(CloudbreathSettings.KEY_REDUCE_TRANSPARENCY, settings.reduceTransparency)
            .putFloat(CloudbreathSettings.KEY_TEXT_SCALE, settings.textScale)
            .putBoolean(CloudbreathSettings.KEY_REDUCE_MOTION, settings.reduceMotion)
            .putBoolean(CloudbreathSettings.KEY_HAPTICS_ENABLED, settings.hapticsEnabled)
            .putBoolean(CloudbreathSettings.KEY_CUE_SOUND_ENABLED, settings.cueSoundEnabled)
            .putFloat(CloudbreathSettings.KEY_CUE_VOLUME, settings.cueVolume)
            .putBoolean(CloudbreathSettings.KEY_AMBIENT_RAIN_ENABLED, settings.rain.enabled)
            .putFloat(CloudbreathSettings.KEY_AMBIENT_RAIN_VOLUME, settings.rain.volume)
            .putBoolean(CloudbreathSettings.KEY_AMBIENT_BIRDS_ENABLED, settings.birds.enabled)
            .putFloat(CloudbreathSettings.KEY_AMBIENT_BIRDS_VOLUME, settings.birds.volume)
            .putBoolean(CloudbreathSettings.KEY_AMBIENT_WIND_ENABLED, settings.wind.enabled)
            .putFloat(CloudbreathSettings.KEY_AMBIENT_WIND_VOLUME, settings.wind.volume)
            .putString(CloudbreathSettings.KEY_LAST_MODE, settings.lastMode.id)
            .putInt(CloudbreathSettings.KEY_LAST_DURATION_MINUTES, settings.lastDurationMinutes)
            // null removes the key (manual mode/duration selection clears the program).
            .putString(CloudbreathSettings.KEY_LAST_PROGRAM, settings.lastProgramId)
            .putBoolean(CloudbreathSettings.KEY_ONBOARDING_SEEN, settings.onboardingSeen)
            .apply()
    }
}
