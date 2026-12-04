package io.github.boulea7.cloudbreath.core

/**
 * In-app language (SPEC 8: default Simplified Chinese, English toggle).
 * Codes match the SharedPreferences `locale` values `zh-CN` / `en-US`.
 */
enum class AppLocale(val code: String) {
    ZH_CN("zh-CN"),
    EN_US("en-US"),
    ;

    companion object {
        val DEFAULT: AppLocale = ZH_CN

        fun fromCode(code: String?): AppLocale =
            entries.firstOrNull { it.code == code } ?: DEFAULT
    }
}

/** One mixable ambient soundscape channel (SPEC 6.1 / 7.2). */
data class AmbientChannelSettings(
    val enabled: Boolean,
    val volume: Float, // 0f..1f
) {
    fun normalized(): AmbientChannelSettings =
        copy(volume = CloudbreathSettings.clampVolume(volume))
}

/**
 * Pure settings model mirroring the `cloudbreath_settings` SharedPreferences
 * table (SPEC 6.1). The Android layer maps between `SharedPreferences` and this
 * value; normalization keeps corrupted / out-of-range persisted values safe.
 * All defaults here are the single source of truth for first launch.
 */
data class CloudbreathSettings(
    val locale: AppLocale = AppLocale.DEFAULT,
    val reduceTransparency: Boolean = false,
    /** One of 1.0 / 1.15 / 1.3 (three type-size steps). */
    val textScale: Float = TEXT_SCALE_NORMAL,
    val reduceMotion: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val cueSoundEnabled: Boolean = true,
    val cueVolume: Float = DEFAULT_CUE_VOLUME,
    val rain: AmbientChannelSettings = AmbientChannelSettings(enabled = true, volume = DEFAULT_RAIN_VOLUME),
    val birds: AmbientChannelSettings = AmbientChannelSettings(enabled = false, volume = DEFAULT_AMBIENT_VOLUME),
    val wind: AmbientChannelSettings = AmbientChannelSettings(enabled = false, volume = DEFAULT_AMBIENT_VOLUME),
    val lastMode: BreathMode = BreathMode.DEFAULT,
    val lastDurationMinutes: Int = BreathPatterns.DEFAULT_DURATION_MINUTES,
    /** Last selected guided [SessionProgram.id]; null for manual mode/duration. */
    val lastProgramId: String? = null,
    /** Whether the lightweight first-run three-step guide has been dismissed/completed. */
    val onboardingSeen: Boolean = false,
) {
    /** Returns a copy with every numeric / enum value constrained to supported ranges. */
    fun normalized(): CloudbreathSettings = copy(
        locale = AppLocale.fromCode(locale.code),
        textScale = normalizeTextScale(textScale),
        cueVolume = clampVolume(cueVolume),
        rain = rain.normalized(),
        birds = birds.normalized(),
        wind = wind.normalized(),
        lastMode = BreathMode.fromId(lastMode.id),
        lastDurationMinutes = if (lastDurationMinutes in BreathPatterns.DURATION_OPTIONS_MINUTES) {
            lastDurationMinutes
        } else {
            BreathPatterns.DEFAULT_DURATION_MINUTES
        },
        // Unknown / stale program ids normalize to null (manual configuration).
        lastProgramId = SessionPrograms.byId(lastProgramId)?.id,
        onboardingSeen = onboardingSeen,
    )

    companion object {
        const val PREFS_NAME: String = "cloudbreath_settings"

        // SharedPreferences keys (SPEC 6.1 table).
        const val KEY_LOCALE: String = "locale"
        const val KEY_REDUCE_TRANSPARENCY: String = "reduceTransparency"
        const val KEY_TEXT_SCALE: String = "textScale"
        const val KEY_REDUCE_MOTION: String = "reduceMotion"
        const val KEY_HAPTICS_ENABLED: String = "hapticsEnabled"
        const val KEY_CUE_SOUND_ENABLED: String = "cueSoundEnabled"
        const val KEY_CUE_VOLUME: String = "cueVolume"
        const val KEY_AMBIENT_RAIN_ENABLED: String = "ambient_rain_enabled"
        const val KEY_AMBIENT_RAIN_VOLUME: String = "ambient_rain_volume"
        const val KEY_AMBIENT_BIRDS_ENABLED: String = "ambient_birds_enabled"
        const val KEY_AMBIENT_BIRDS_VOLUME: String = "ambient_birds_volume"
        const val KEY_AMBIENT_WIND_ENABLED: String = "ambient_wind_enabled"
        const val KEY_AMBIENT_WIND_VOLUME: String = "ambient_wind_volume"
        const val KEY_LAST_MODE: String = "lastMode"
        const val KEY_LAST_DURATION_MINUTES: String = "lastDurationMinutes"
        const val KEY_LAST_PROGRAM: String = "lastProgramId"
        const val KEY_ONBOARDING_SEEN: String = "onboardingSeen"

        const val TEXT_SCALE_NORMAL: Float = 1.0f
        const val TEXT_SCALE_LARGE: Float = 1.15f
        const val TEXT_SCALE_LARGER: Float = 1.3f
        val TEXT_SCALE_STEPS: List<Float> = listOf(TEXT_SCALE_NORMAL, TEXT_SCALE_LARGE, TEXT_SCALE_LARGER)

        const val DEFAULT_CUE_VOLUME: Float = 0.35f
        const val DEFAULT_RAIN_VOLUME: Float = 0.40f
        const val DEFAULT_AMBIENT_VOLUME: Float = 0.50f

        fun clampVolume(value: Float): Float = value.coerceIn(0f, 1f)

        /** Snap an arbitrary persisted scale to the nearest supported step bucket. */
        fun normalizeTextScale(value: Float): Float = when {
            value <= TEXT_SCALE_NORMAL -> TEXT_SCALE_NORMAL
            value <= TEXT_SCALE_LARGE -> TEXT_SCALE_LARGE
            else -> TEXT_SCALE_LARGER
        }
    }
}
