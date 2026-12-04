package io.github.boulea7.cloudbreath.ui

import io.github.boulea7.cloudbreath.core.BreathMode
import io.github.boulea7.cloudbreath.core.CheckIn
import io.github.boulea7.cloudbreath.core.SessionPrograms
import io.github.boulea7.cloudbreath.i18n.CloudbreathStrings
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Regression tests for the journal recent-record subtitle echo (interaction
 * P2-11): a guided-sequence record must echo the localized program name plus
 * the planned duration; a plain mode record echoes the localized mode name.
 * The exact bilingual strings are pinned so the store frames and the day
 * detail card stay truthful.
 */
class JournalRecentRecordCopyTest {

    private val zh = CloudbreathStrings.forLocale(io.github.boulea7.cloudbreath.core.AppLocale.ZH_CN)
    private val en = CloudbreathStrings.forLocale(io.github.boulea7.cloudbreath.core.AppLocale.EN_US)

    private fun record(
        programId: String?,
        plannedMinutes: Int,
        modeId: String = BreathMode.FOUR_SEVEN_EIGHT.id,
    ): CheckIn = CheckIn(
        id = "ci-test-$programId-$plannedMinutes",
        date = "2026-12-04",
        mode = modeId,
        plannedMinutes = plannedMinutes,
        actualSeconds = plannedMinutes * 60,
        completed = true,
        startedAtEpochMs = 1_764_800_000_000L,
        endedAtEpochMs = 1_764_800_000_000L + plannedMinutes * 60_000L,
        programId = programId,
    )

    @Test
    fun programRecordEchoesLocalizedProgramNameAndMinutes() {
        val bedtime = record(programId = SessionPrograms.BEDTIME_ID, plannedMinutes = 8)

        assertEquals("睡前放松 · 8 分钟", recentRecordSubtitle(bedtime, zh))
        assertEquals("Wind-down · 8 min", recentRecordSubtitle(bedtime, en))
    }

    @Test
    fun plainModeRecordEchoesLocalizedModeNameAndMinutes() {
        val plain478 = record(programId = null, plannedMinutes = 5)

        assertEquals("4-7-8 呼吸 · 5 分钟", recentRecordSubtitle(plain478, zh))
        assertEquals("4-7-8 Breathing · 5 min", recentRecordSubtitle(plain478, en))
    }

    @Test
    fun unknownProgramIdFallsBackToModeName() {
        // An old / unknown program id must never render a blank program segment.
        val unknown = record(programId = "retired_program", plannedMinutes = 3)

        assertEquals("4-7-8 呼吸 · 3 分钟", recentRecordSubtitle(unknown, zh))
        assertEquals("4-7-8 Breathing · 3 min", recentRecordSubtitle(unknown, en))
    }
}
