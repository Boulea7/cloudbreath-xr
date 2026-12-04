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

        assertEquals(listOf(SessionPrograms.BEDTIME, SessionPrograms.RESET), SessionPrograms.ALL)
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
