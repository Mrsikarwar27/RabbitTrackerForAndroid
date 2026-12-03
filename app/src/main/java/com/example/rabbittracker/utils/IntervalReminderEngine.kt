package com.example.rabbittracker.utils

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Pure time-generation logic for interval reminders.
 *
 * A "logical day" window starts at [startMinute] on the selected day and ends at [endMinute]
 * on the same day, or on the following day when the window crosses midnight
 * (endMinute <= startMinute). If start and end are equal the window is treated as 24 hours.
 *
 * Reminder times are generated as start, start + interval, ... while the time is at or before
 * the end of the window, so a window that is not evenly divisible never produces a reminder
 * after the end time.
 */
object IntervalReminderEngine {

    data class Config(
        val startMinute: Int,
        val endMinute: Int,
        val intervalMinutes: Int
    )

    private const val MINUTES_PER_DAY = 24 * 60
    private const val MAX_OCCURRENCES = 2048

    fun occurrencesForLogicalDay(
        day: LocalDate,
        config: Config,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<Long> {
        if (config.intervalMinutes <= 0) return emptyList()
        val startMinute = normalize(config.startMinute)
        val endMinute = normalize(config.endMinute)

        val start = day.atStartOfDay(zone).plusMinutes(startMinute.toLong())
        val endDay = if (endMinute > startMinute) day else day.plusDays(1)
        val end = endDay.atStartOfDay(zone).plusMinutes(endMinute.toLong())

        val result = ArrayList<Long>()
        var current = start
        while (!current.isAfter(end) && result.size < MAX_OCCURRENCES) {
            result.add(current.toInstant().toEpochMilli())
            current = current.plusMinutes(config.intervalMinutes.toLong())
        }
        return result
    }

    /**
     * All generated occurrences that actually fall on [day]'s calendar date.
     * This includes the tail of the previous day's overnight window.
     */
    fun occurrencesCoveringDay(
        day: LocalDate,
        config: Config,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<Long> {
        val dayStart = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val nextDayStart = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return (occurrencesForLogicalDay(day.minusDays(1), config, zone) +
                occurrencesForLogicalDay(day, config, zone))
            .filter { it >= dayStart && it < nextDayStart }
            .distinct()
            .sorted()
    }

    fun occurrencesCoveringDay(
        nowMillis: Long,
        config: Config,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<Long> = occurrencesCoveringDay(toLocalDate(nowMillis, zone), config, zone)

    fun nextOccurrenceAfter(
        nowMillis: Long,
        config: Config,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (config.intervalMinutes <= 0) return null
        val today = toLocalDate(nowMillis, zone)
        var best: Long? = null
        for (offset in -1L..2L) {
            for (occurrence in occurrencesForLogicalDay(today.plusDays(offset), config, zone)) {
                if (occurrence > nowMillis && (best == null || occurrence < best)) {
                    best = occurrence
                }
            }
        }
        return best
    }

    fun dayStartMillis(
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long = toLocalDate(nowMillis, zone).atStartOfDay(zone).toInstant().toEpochMilli()

    fun nextDayStartMillis(
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long = toLocalDate(nowMillis, zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

    /**
     * Occurrences whose time has already arrived and which are considered overdue:
     * any occurrence before the most recent one, and the most recent one only after [graceMillis].
     */
    fun overdueOccurrencesToday(
        nowMillis: Long,
        config: Config,
        graceMillis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<Long> {
        val today = occurrencesCoveringDay(nowMillis, config, zone).filter { it <= nowMillis }
        if (today.isEmpty()) return emptyList()
        val latest = today.last()
        return today.filter { occurrence ->
            occurrence != latest || (nowMillis - occurrence) >= graceMillis
        }
    }

    fun formatTime(totalMinutes: Int): String =
        AdaptiveReminderEngine.formatMinutesTo12Hour(normalize(totalMinutes))

    fun normalize(minutes: Int): Int = ((minutes % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY

    private fun toLocalDate(millis: Long, zone: ZoneId): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    @Suppress("unused")
    private fun toZoned(millis: Long, zone: ZoneId): ZonedDateTime =
        Instant.ofEpochMilli(millis).atZone(zone)
}
