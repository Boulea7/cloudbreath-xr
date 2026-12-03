package io.github.boulea7.cloudbreath.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Device-local calendar for check-in day keys.
 *
 * SPEC 6.2: `date` is the device local timezone `yyyy-MM-dd` (plain calendar
 * day — unlike a study-day rollover, Cloudbreath attributes a session to the
 * local day on which it ends / is recorded). The zone is injectable so tests
 * can pin cross-day behaviour.
 */
class CloudbreathCalendar(
    val zone: ZoneId = ZoneId.systemDefault(),
) {
    fun localDate(epochMs: Long): LocalDate =
        Instant.ofEpochMilli(epochMs).atZone(zone).toLocalDate()

    /** ISO `yyyy-MM-dd` day key for an epoch millisecond instant. */
    fun dateKey(epochMs: Long): String = localDate(epochMs).toString()

    fun dateKey(date: LocalDate): String = date.toString()

    fun today(nowMs: Long): LocalDate = localDate(nowMs)

    fun todayKey(nowMs: Long): String = today(nowMs).toString()

    /** Compact `yyyyMMdd` fragment used in check-in ids, e.g. `20261204`. */
    fun compactDate(epochMs: Long): String =
        localDate(epochMs).format(COMPACT_DATE)

    companion object {
        private val COMPACT_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd")
    }
}
