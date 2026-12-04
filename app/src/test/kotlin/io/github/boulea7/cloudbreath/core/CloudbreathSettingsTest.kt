package io.github.boulea7.cloudbreath.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * CloudbreathSettings defaults match SPEC 6.1 and normalization keeps
 * corrupted / out-of-range persisted values safe.
 */
class CloudbreathSettingsTest {

    @Test
    fun defaultsMatchSpecTable() {
        val s = CloudbreathSettings()
        assertEquals(AppLocale.ZH_CN, s.locale)
        assertFalse(s.reduceTransparency)
        assertEquals(1.0f, s.textScale)
        assertFalse(s.reduceMotion)
        assertTrue(s.hapticsEnabled)
        assertTrue(s.cueSoundEnabled)
        assertEquals(0.35f, s.cueVolume, 1e-6f)

        assertTrue(s.rain.enabled)
        assertEquals(0.40f, s.rain.volume, 1e-6f)
        assertFalse(s.birds.enabled)
        assertEquals(0.50f, s.birds.volume, 1e-6f)
        assertFalse(s.wind.enabled)
        assertEquals(0.50f, s.wind.volume, 1e-6f)

        assertEquals(BreathMode.RESONANT, s.lastMode)
        assertEquals(5, s.lastDurationMinutes)
        assertFalse(s.onboardingSeen)
    }

    @Test
    fun onboardingSeenDefaultsFalseAndSurvivesNormalization() {
        assertFalse(CloudbreathSettings().onboardingSeen)
        val seen = CloudbreathSettings(onboardingSeen = true).normalized()
        assertTrue(seen.onboardingSeen)
        // Normalizing an unrelated corrupted copy must not reset the flag.
        val corrupted = CloudbreathSettings(
            locale = AppLocale.EN_US,
            lastDurationMinutes = 99,
            onboardingSeen = true,
        ).normalized()
        assertTrue(corrupted.onboardingSeen)
        assertEquals(5, corrupted.lastDurationMinutes)
        // Explicit false stays false.
        assertFalse(CloudbreathSettings(onboardingSeen = false).normalized().onboardingSeen)
    }

    @Test
    fun localeParsesCodesTolerantly() {
        assertEquals(AppLocale.EN_US, AppLocale.fromCode("en-US"))
        assertEquals(AppLocale.ZH_CN, AppLocale.fromCode("zh-CN"))
        assertEquals(AppLocale.ZH_CN, AppLocale.fromCode(null))
        assertEquals(AppLocale.ZH_CN, AppLocale.fromCode("fr-FR"))
    }

    @Test
    fun volumesAreClampedToUnitRange() {
        val normalized = CloudbreathSettings(
            cueVolume = 1.7f,
            rain = AmbientChannelSettings(true, -0.4f),
            birds = AmbientChannelSettings(false, 2.0f),
            wind = AmbientChannelSettings(true, 0.0f),
        ).normalized()
        assertEquals(1.0f, normalized.cueVolume, 1e-6f)
        assertEquals(0.0f, normalized.rain.volume, 1e-6f)
        assertEquals(1.0f, normalized.birds.volume, 1e-6f)
        assertEquals(0.0f, normalized.wind.volume, 1e-6f)
        // Enabled flags survive normalization.
        assertTrue(normalized.rain.enabled)
        assertTrue(normalized.wind.enabled)
        assertFalse(normalized.birds.enabled)
    }

    @Test
    fun textScaleSnapsToThreeSteps() {
        assertEquals(1.0f, CloudbreathSettings.normalizeTextScale(0.5f), 1e-6f)
        assertEquals(1.0f, CloudbreathSettings.normalizeTextScale(1.0f), 1e-6f)
        assertEquals(1.15f, CloudbreathSettings.normalizeTextScale(1.05f), 1e-6f)
        assertEquals(1.15f, CloudbreathSettings.normalizeTextScale(1.15f), 1e-6f)
        assertEquals(1.3f, CloudbreathSettings.normalizeTextScale(1.25f), 1e-6f)
        assertEquals(1.3f, CloudbreathSettings.normalizeTextScale(3.0f), 1e-6f)
        assertEquals(
            listOf(1.0f, 1.15f, 1.3f),
            CloudbreathSettings.TEXT_SCALE_STEPS,
        )
    }

    @Test
    fun invalidModeAndDurationFallBackToDefaults() {
        val corrupted = CloudbreathSettings(
            locale = AppLocale.EN_US,
            lastMode = BreathMode.fromId("deleted-mode"), // -> RESONANT
            lastDurationMinutes = 42,
        ).normalized()
        assertEquals(AppLocale.EN_US, corrupted.locale)
        assertEquals(BreathMode.RESONANT, corrupted.lastMode)
        assertEquals(5, corrupted.lastDurationMinutes)

        val valid = CloudbreathSettings(
            lastMode = BreathMode.BOX,
            lastDurationMinutes = 10,
        ).normalized()
        assertEquals(BreathMode.BOX, valid.lastMode)
        assertEquals(10, valid.lastDurationMinutes)
    }

    @Test
    fun lastProgramIdKeepsKnownIdsAndNormalizesUnknownToNull() {
        assertNull(CloudbreathSettings().lastProgramId)

        val bedtime = CloudbreathSettings(lastProgramId = SessionPrograms.BEDTIME_ID).normalized()
        assertEquals(SessionPrograms.BEDTIME_ID, bedtime.lastProgramId)

        val reset = CloudbreathSettings(lastProgramId = SessionPrograms.RESET_ID).normalized()
        assertEquals(SessionPrograms.RESET_ID, reset.lastProgramId)

        val corrupted = CloudbreathSettings(lastProgramId = "cal m46").normalized()
        assertNull(corrupted.lastProgramId)
    }

    @Test
    fun prefsKeyConstantsMatchSpec() {
        assertEquals("cloudbreath_settings", CloudbreathSettings.PREFS_NAME)
        assertEquals("locale", CloudbreathSettings.KEY_LOCALE)
        assertEquals("reduceTransparency", CloudbreathSettings.KEY_REDUCE_TRANSPARENCY)
        assertEquals("textScale", CloudbreathSettings.KEY_TEXT_SCALE)
        assertEquals("reduceMotion", CloudbreathSettings.KEY_REDUCE_MOTION)
        assertEquals("hapticsEnabled", CloudbreathSettings.KEY_HAPTICS_ENABLED)
        assertEquals("cueSoundEnabled", CloudbreathSettings.KEY_CUE_SOUND_ENABLED)
        assertEquals("cueVolume", CloudbreathSettings.KEY_CUE_VOLUME)
        assertEquals("ambient_rain_enabled", CloudbreathSettings.KEY_AMBIENT_RAIN_ENABLED)
        assertEquals("ambient_rain_volume", CloudbreathSettings.KEY_AMBIENT_RAIN_VOLUME)
        assertEquals("ambient_birds_enabled", CloudbreathSettings.KEY_AMBIENT_BIRDS_ENABLED)
        assertEquals("ambient_birds_volume", CloudbreathSettings.KEY_AMBIENT_BIRDS_VOLUME)
        assertEquals("ambient_wind_enabled", CloudbreathSettings.KEY_AMBIENT_WIND_ENABLED)
        assertEquals("ambient_wind_volume", CloudbreathSettings.KEY_AMBIENT_WIND_VOLUME)
        assertEquals("lastMode", CloudbreathSettings.KEY_LAST_MODE)
        assertEquals("lastDurationMinutes", CloudbreathSettings.KEY_LAST_DURATION_MINUTES)
        assertEquals("lastProgramId", CloudbreathSettings.KEY_LAST_PROGRAM)
        assertEquals("onboardingSeen", CloudbreathSettings.KEY_ONBOARDING_SEEN)
    }
}
