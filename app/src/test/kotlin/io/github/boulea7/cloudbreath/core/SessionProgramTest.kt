package io.github.boulea7.cloudbreath.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * SessionProgram model and the half-open cumulative segment boundary lookup
 * that drives automatic rhythm switching during a guided sequence.
 */
class SessionProgramTest {

    @Test
    fun builtInProgramsHaveExpectedTotalsAndSegments() {
        assertEquals("bedtime", SessionPrograms.BEDTIME.id)
        assertEquals(8, SessionPrograms.BEDTIME.totalMinutes)
        assertEquals(480_000L, SessionPrograms.BEDTIME.plannedMs)
        assertEquals(
            listOf(BreathMode.RESONANT, BreathMode.FOUR_SEVEN_EIGHT),
            SessionPrograms.BEDTIME.segments.map { it.mode },
        )
        assertEquals(listOf(3, 5), SessionPrograms.BEDTIME.segments.map { it.minutes })

        assertEquals("reset", SessionPrograms.RESET.id)
        assertEquals(6, SessionPrograms.RESET.totalMinutes)
        assertEquals(360_000L, SessionPrograms.RESET.plannedMs)
        assertEquals(
            listOf(BreathMode.BOX, BreathMode.FOUR_SEVEN_EIGHT),
            SessionPrograms.RESET.segments.map { it.mode },
        )
        assertEquals(listOf(3, 3), SessionPrograms.RESET.segments.map { it.minutes })

        assertEquals("deep_sleep", SessionPrograms.DEEP_SLEEP.id)
        assertEquals(15, SessionPrograms.DEEP_SLEEP.totalMinutes)
        assertEquals(900_000L, SessionPrograms.DEEP_SLEEP.plannedMs)
        assertEquals(
            listOf(BreathMode.RESONANT, BreathMode.FOUR_SEVEN_EIGHT),
            SessionPrograms.DEEP_SLEEP.segments.map { it.mode },
        )
        assertEquals(listOf(5, 10), SessionPrograms.DEEP_SLEEP.segments.map { it.minutes })

        assertEquals("exam_calm", SessionPrograms.EXAM_CALM.id)
        assertEquals(5, SessionPrograms.EXAM_CALM.totalMinutes)
        assertEquals(300_000L, SessionPrograms.EXAM_CALM.plannedMs)
        assertEquals(
            listOf(BreathMode.FOUR_SEVEN_EIGHT, BreathMode.BOX),
            SessionPrograms.EXAM_CALM.segments.map { it.mode },
        )
        assertEquals(listOf(2, 3), SessionPrograms.EXAM_CALM.segments.map { it.minutes })

        assertEquals("focus_box", SessionPrograms.FOCUS_BOX.id)
        assertEquals(5, SessionPrograms.FOCUS_BOX.totalMinutes)
        assertEquals(300_000L, SessionPrograms.FOCUS_BOX.plannedMs)
        assertEquals(
            listOf(BreathMode.BOX),
            SessionPrograms.FOCUS_BOX.segments.map { it.mode },
        )
        assertEquals(listOf(5), SessionPrograms.FOCUS_BOX.segments.map { it.minutes })

        assertEquals(
            listOf(
                SessionPrograms.BEDTIME,
                SessionPrograms.RESET,
                SessionPrograms.DEEP_SLEEP,
                SessionPrograms.EXAM_CALM,
                SessionPrograms.FOCUS_BOX,
            ),
            SessionPrograms.ALL,
        )
    }

    @Test
    fun newProgramsHalfOpenBoundaries() {
        val deepSleep = SessionPrograms.DEEP_SLEEP
        // RESONANT 5 min = [0, 300000); exact 300000 belongs to segment 1.
        assertEquals(0, deepSleep.segmentIndexAt(299_999L))
        assertEquals(1, deepSleep.segmentIndexAt(300_000L))
        // 4-7-8 10 min = [300000, 900000); both near-end and planned land on 1.
        assertEquals(1, deepSleep.segmentIndexAt(899_999L))
        assertEquals(1, deepSleep.segmentIndexAt(900_000L))

        val examCalm = SessionPrograms.EXAM_CALM
        // 4-7-8 2 min = [0, 120000); BOX 3 min = [120000, 300000).
        assertEquals(0, examCalm.segmentIndexAt(119_999L))
        assertEquals(1, examCalm.segmentIndexAt(120_000L))
        assertEquals(1, examCalm.segmentIndexAt(300_000L))

        val focusBox = SessionPrograms.FOCUS_BOX
        // A single segment owns the whole plan including the exact end.
        assertEquals(0, focusBox.segmentIndexAt(0L))
        assertEquals(0, focusBox.segmentIndexAt(299_999L))
        assertEquals(0, focusBox.segmentIndexAt(300_000L))
        assertSame(focusBox.segments[0], focusBox.segmentAt(123_000L))
    }

    @Test
    fun bedtimeBoundariesUseHalfOpenIntervals() {
        val program = SessionPrograms.BEDTIME
        // First segment: RESONANT 3 min = [0, 180000).
        assertEquals(0, program.segmentIndexAt(0L))
        assertEquals(0, program.segmentIndexAt(1L))
        assertEquals(0, program.segmentIndexAt(179_999L))
        // Exact boundary 180000 belongs to the second segment.
        assertEquals(1, program.segmentIndexAt(180_000L))
        // Second segment: 4-7-8 5 min = [180000, 480000).
        assertEquals(1, program.segmentIndexAt(479_999L))
        // elapsed == planned lands on the last segment.
        assertEquals(1, program.segmentIndexAt(480_000L))
        // Over-run keeps the last segment (the engine clamps active time anyway).
        assertEquals(1, program.segmentIndexAt(480_001L))
        // Negative elapsed is treated as zero.
        assertEquals(0, program.segmentIndexAt(-1L))
    }

    @Test
    fun resetBoundariesSwitchAtThreeMinutes() {
        val program = SessionPrograms.RESET
        assertEquals(0, program.segmentIndexAt(179_999L))
        assertEquals(1, program.segmentIndexAt(180_000L))
        assertEquals(1, program.segmentIndexAt(359_999L))
        assertEquals(1, program.segmentIndexAt(360_000L))
    }

    @Test
    fun segmentAtReturnsTheMatchingSegment() {
        assertSame(SessionPrograms.BEDTIME.segments[0], SessionPrograms.BEDTIME.segmentAt(0L))
        assertSame(SessionPrograms.BEDTIME.segments[1], SessionPrograms.BEDTIME.segmentAt(182_800L))
        assertSame(SessionPrograms.RESET.segments[1], SessionPrograms.RESET.segmentAt(200_000L))
    }

    @Test
    fun byIdResolvesKnownIdsAndNullsUnknown() {
        assertSame(SessionPrograms.BEDTIME, SessionPrograms.byId("bedtime"))
        assertSame(SessionPrograms.RESET, SessionPrograms.byId("reset"))
        assertSame(SessionPrograms.DEEP_SLEEP, SessionPrograms.byId("deep_sleep"))
        assertSame(SessionPrograms.EXAM_CALM, SessionPrograms.byId("exam_calm"))
        assertSame(SessionPrograms.FOCUS_BOX, SessionPrograms.byId("focus_box"))
        assertNull(SessionPrograms.byId(""))
        assertNull(SessionPrograms.byId("cal m46"))
        assertNull(SessionPrograms.byId(null))
    }

    @Test
    fun emptySegmentsAndNonPositiveMinutesAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            SessionProgram(id = "empty", segments = emptyList())
        }
        assertThrows(IllegalArgumentException::class.java) {
            ProgramSegment(mode = BreathMode.BOX, minutes = 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            ProgramSegment(mode = BreathMode.BOX, minutes = -3)
        }
    }
}
