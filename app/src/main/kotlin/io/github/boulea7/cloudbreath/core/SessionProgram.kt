package io.github.boulea7.cloudbreath.core

/**
 * One verified rhythm segment inside a guided sequence. Every segment reuses
 * one of the three millisecond-verified [BreathMode] patterns (SPEC 4.1);
 * sequences never introduce a fourth mode.
 */
data class ProgramSegment(
    val mode: BreathMode,
    val minutes: Int,
) {
    init {
        require(minutes > 0) { "ProgramSegment minutes must be positive: $minutes" }
    }
}

/**
 * A voice-free practice sequence: an ordered list of [ProgramSegment]s whose
 * rhythms switch automatically at cumulative time boundaries while the session
 * runs. The total planned duration is the sum of segment minutes, so a sequence
 * may legitimately be 6 / 8 / 15 minutes even though the manual duration picker
 * offers 3 / 5 / 10 / 15 / 20.
 *
 * Segment lookup uses half-open cumulative boundaries: an exact boundary
 * belongs to the NEXT segment (at that segment's phase progress 0), while
 * `activeElapsedMs == plannedMs` lands on the last segment.
 */
data class SessionProgram(
    val id: String,
    val segments: List<ProgramSegment>,
) {
    init {
        require(segments.isNotEmpty()) { "SessionProgram requires at least one segment: $id" }
    }

    val totalMinutes: Int = segments.sumOf { it.minutes }

    val plannedMs: Long = totalMinutes * CloudbreathTime.MINUTE_MS

    /**
     * Index of the segment active at [activeElapsedMs]. Boundaries are the
     * cumulative segment durations; the last index is the fallback for any
     * elapsed at/beyond the total plan.
     */
    fun segmentIndexAt(activeElapsedMs: Long): Int {
        val elapsed = activeElapsedMs.coerceAtLeast(0L)
        var boundary = 0L
        segments.forEachIndexed { index, segment ->
            boundary += segment.minutes * CloudbreathTime.MINUTE_MS
            if (elapsed < boundary || index == segments.lastIndex) {
                return index
            }
        }
        return segments.lastIndex
    }

    fun segmentAt(activeElapsedMs: Long): ProgramSegment =
        segments[segmentIndexAt(activeElapsedMs)]
}

/** The five built-in guided sequences (bilingual copy lives in CloudbreathStrings). */
object SessionPrograms {
    const val BEDTIME_ID: String = "bedtime"
    const val RESET_ID: String = "reset"
    const val DEEP_SLEEP_ID: String = "deep_sleep"
    const val EXAM_CALM_ID: String = "exam_calm"
    const val FOCUS_BOX_ID: String = "focus_box"

    /** 睡前放松 / Wind-down: resonant 3 min -> 4-7-8 5 min (8 min total). */
    val BEDTIME: SessionProgram = SessionProgram(
        id = BEDTIME_ID,
        segments = listOf(
            ProgramSegment(BreathMode.RESONANT, 3),
            ProgramSegment(BreathMode.FOUR_SEVEN_EIGHT, 5),
        ),
    )

    /** 快速重置 / Quick reset: box 3 min -> 4-7-8 3 min (6 min total). */
    val RESET: SessionProgram = SessionProgram(
        id = RESET_ID,
        segments = listOf(
            ProgramSegment(BreathMode.BOX, 3),
            ProgramSegment(BreathMode.FOUR_SEVEN_EIGHT, 3),
        ),
    )

    /** 深度睡眠 / Deep sleep: resonant 5 min -> 4-7-8 10 min (15 min total). */
    val DEEP_SLEEP: SessionProgram = SessionProgram(
        id = DEEP_SLEEP_ID,
        segments = listOf(
            ProgramSegment(BreathMode.RESONANT, 5),
            ProgramSegment(BreathMode.FOUR_SEVEN_EIGHT, 10),
        ),
    )

    /** 考前镇定 / Exam calm: 4-7-8 2 min -> box 3 min (5 min total). */
    val EXAM_CALM: SessionProgram = SessionProgram(
        id = EXAM_CALM_ID,
        segments = listOf(
            ProgramSegment(BreathMode.FOUR_SEVEN_EIGHT, 2),
            ProgramSegment(BreathMode.BOX, 3),
        ),
    )

    /** 专注准备 / Focus prep: a single 5 min box segment. */
    val FOCUS_BOX: SessionProgram = SessionProgram(
        id = FOCUS_BOX_ID,
        segments = listOf(
            ProgramSegment(BreathMode.BOX, 5),
        ),
    )

    val ALL: List<SessionProgram> = listOf(BEDTIME, RESET, DEEP_SLEEP, EXAM_CALM, FOCUS_BOX)

    fun byId(id: String?): SessionProgram? = ALL.firstOrNull { it.id == id }
}
