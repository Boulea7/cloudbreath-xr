package io.github.boulea7.cloudbreath.i18n

import io.github.boulea7.cloudbreath.core.AppLocale
import io.github.boulea7.cloudbreath.core.BreathMode
import io.github.boulea7.cloudbreath.core.SessionPrograms
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bilingual copy completeness for the r3 onboarding / safety rewrite: every
 * new key ships a non-blank value in both locales, and the mode / program maps
 * cover the full enum / five-program id sets so Kotlin compilation and the
 * screenshot fixtures can never render a missing lookup.
 */
class CloudbreathStringsTest {

    private val zh = CloudbreathStrings.forLocale(AppLocale.ZH_CN)
    private val en = CloudbreathStrings.forLocale(AppLocale.EN_US)

    private val newKeysZh: List<String> = listOf(
        zh.sectionSafety,
        zh.safetyNoteFull,
        zh.completedFirstSubtitle,
        zh.completionFootnote,
        zh.programDrivenHint,
        zh.onboardingTitle,
        zh.onboardingStep1,
        zh.onboardingStep2,
        zh.onboardingInputHint,
        zh.onboardingStep3,
        zh.onboardingSafety,
        zh.onboardingPrimary,
        zh.onboardingSecondary,
        zh.replayOnboarding,
    )

    private val newKeysEn: List<String> = listOf(
        en.sectionSafety,
        en.safetyNoteFull,
        en.completedFirstSubtitle,
        en.completionFootnote,
        en.programDrivenHint,
        en.onboardingTitle,
        en.onboardingStep1,
        en.onboardingStep2,
        en.onboardingInputHint,
        en.onboardingStep3,
        en.onboardingSafety,
        en.onboardingPrimary,
        en.onboardingSecondary,
        en.replayOnboarding,
    )

    @Test
    fun newSafetyAndOnboardingKeysAreNonBlankInBothLocales() {
        assertEquals(14, newKeysZh.size)
        assertEquals(14, newKeysEn.size)
        newKeysZh.forEachIndexed { index, value ->
            assertTrue("zh key #$index must be non-blank: '$value'", value.isNotBlank())
        }
        newKeysEn.forEachIndexed { index, value ->
            assertTrue("en key #$index must be non-blank: '$value'", value.isNotBlank())
        }
    }

    @Test
    fun rewrittenCoreCopyIsNonBlankInBothLocales() {
        listOf(
            zh.hintReady, zh.hintReadyModes, zh.configLockedHint, zh.aboutLicense,
            zh.recentEmpty, zh.trendTitle,
            en.hintReady, en.hintReadyModes, en.configLockedHint, en.aboutLicense,
            en.recentEmpty, en.trendTitle,
        ).forEach { assertTrue(it.isNotBlank()) }
    }

    @Test
    fun modeSubtitleMapsCoverEveryBreathModeInBothLocales() {
        assertEquals(BreathMode.entries.toSet(), zh.modeSubtitle.keys)
        assertEquals(BreathMode.entries.toSet(), en.modeSubtitle.keys)
        BreathMode.entries.forEach { mode ->
            assertTrue(zh.modeSubtitle[mode]!!.isNotBlank())
            assertTrue(en.modeSubtitle[mode]!!.isNotBlank())
        }
    }

    @Test
    fun programNameAndSequenceMapsCoverAllFiveProgramIds() {
        val programIds = SessionPrograms.ALL.map { it.id }.toSet()
        assertEquals(5, programIds.size)
        assertEquals(programIds, zh.programName.keys)
        assertEquals(programIds, en.programName.keys)
        assertEquals(programIds, zh.programSequence.keys)
        assertEquals(programIds, en.programSequence.keys)
        SessionPrograms.ALL.forEach { program ->
            assertTrue(zh.programName[program.id]!!.isNotBlank())
            assertTrue(en.programName[program.id]!!.isNotBlank())
            assertTrue(zh.programSequence[program.id]!!.isNotBlank())
            assertTrue(en.programSequence[program.id]!!.isNotBlank())
        }
    }

    @Test
    fun earlySubtitleUsesHumanDurationForShortSessions() {
        // A 30 s early end must use the new seconds-only formatter in both
        // languages (review #9 regression).
        val zhEarly = zh.earlySubtitle("共振呼吸", 3, 30)
        val enEarly = en.earlySubtitle("Resonant", 3, 30)
        assertTrue("zh early subtitle should use 30 秒: $zhEarly", zhEarly.contains("30 秒"))
        assertTrue("zh early subtitle should keep planned minutes: $zhEarly", zhEarly.contains("计划 3 分钟"))
        assertTrue("en early subtitle should use 30 s: $enEarly", enEarly.contains("30 s"))
        assertTrue("en early subtitle should keep planned minutes: $enEarly", enEarly.contains("planned 3 min"))
    }
}
