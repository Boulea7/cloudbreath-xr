package io.github.boulea7.cloudbreath.core

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * [CloudbreathTime.formatHumanDuration] covers the review #9 wording fix:
 * sub-minute actual durations must render as seconds-only ("30 秒" / "30 s"),
 * never "0 分 30 秒"; minute values keep a zero-padded remainder.
 */
class CloudbreathTimeTest {

    @Test
    fun chineseDurationUsesSecondsOnlyBelowOneMinute() {
        assertEquals("0 秒", CloudbreathTime.formatHumanDuration(0, english = false))
        assertEquals("30 秒", CloudbreathTime.formatHumanDuration(30, english = false))
    }

    @Test
    fun englishDurationUsesSecondsOnlyBelowOneMinute() {
        assertEquals("0 s", CloudbreathTime.formatHumanDuration(0, english = true))
        assertEquals("30 s", CloudbreathTime.formatHumanDuration(30, english = true))
    }

    @Test
    fun chineseDurationFormatsMinutesWithPaddedSeconds() {
        assertEquals("1 分 00 秒", CloudbreathTime.formatHumanDuration(60, english = false))
        assertEquals("1 分 05 秒", CloudbreathTime.formatHumanDuration(65, english = false))
        assertEquals("5 分 00 秒", CloudbreathTime.formatHumanDuration(300, english = false))
    }

    @Test
    fun englishDurationFormatsMinutesWithPaddedSeconds() {
        assertEquals("1m 00s", CloudbreathTime.formatHumanDuration(60, english = true))
        assertEquals("1m 05s", CloudbreathTime.formatHumanDuration(65, english = true))
        assertEquals("5m 00s", CloudbreathTime.formatHumanDuration(300, english = true))
    }

    @Test
    fun negativeInputClampsToZero() {
        assertEquals("0 秒", CloudbreathTime.formatHumanDuration(-12, english = false))
        assertEquals("0 s", CloudbreathTime.formatHumanDuration(-12, english = true))
    }
}
