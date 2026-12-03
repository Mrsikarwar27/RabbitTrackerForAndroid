package com.example.rabbittracker

import com.example.rabbittracker.utils.IntervalReminderEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class IntervalReminderEngineTest {

    private val zone = ZoneId.of("UTC")
    private val day = LocalDate.of(2026, 5, 10)

    private fun millisAt(hour: Int, minute: Int, date: LocalDate = day): Long =
        date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun generatesInclusiveStepsInsideNormalWindow() {
        val config = IntervalReminderEngine.Config(startMinute = 8 * 60, endMinute = 20 * 60, intervalMinutes = 15)
        val occurrences = IntervalReminderEngine.occurrencesForLogicalDay(day, config, zone)

        assertEquals(49, occurrences.size)
        assertEquals(millisAt(8, 0), occurrences.first())
        assertEquals(millisAt(20, 0), occurrences.last())
    }

    @Test
    fun lastReminderStopsAtOrBeforeEndWhenIntervalDoesNotDivideWindow() {
        val config = IntervalReminderEngine.Config(startMinute = 8 * 60, endMinute = 8 * 60 + 50, intervalMinutes = 20)
        val occurrences = IntervalReminderEngine.occurrencesForLogicalDay(day, config, zone)

        assertEquals(listOf(millisAt(8, 0), millisAt(8, 20), millisAt(8, 40)), occurrences)
    }

    @Test
    fun supportsWindowCrossingMidnight() {
        val config = IntervalReminderEngine.Config(startMinute = 22 * 60, endMinute = 2 * 60, intervalMinutes = 60)
        val occurrences = IntervalReminderEngine.occurrencesForLogicalDay(day, config, zone)

        assertEquals(
            listOf(
                millisAt(22, 0),
                millisAt(23, 0),
                millisAt(0, 0, day.plusDays(1)),
                millisAt(1, 0, day.plusDays(1)),
                millisAt(2, 0, day.plusDays(1))
            ),
            occurrences
        )
    }

    @Test
    fun nextOccurrenceHandlesOvernightWindowAndNextDay() {
        val config = IntervalReminderEngine.Config(startMinute = 22 * 60, endMinute = 2 * 60, intervalMinutes = 60)

        assertEquals(
            millisAt(22, 0),
            IntervalReminderEngine.nextOccurrenceAfter(millisAt(21, 30), config, zone)
        )
        assertEquals(
            millisAt(0, 0, day.plusDays(1)),
            IntervalReminderEngine.nextOccurrenceAfter(millisAt(23, 30), config, zone)
        )
        assertEquals(
            millisAt(22, 0),
            IntervalReminderEngine.nextOccurrenceAfter(millisAt(3, 0), config, zone)
        )
    }

    @Test
    fun occurrencesCoveringDayIncludesTailOfPreviousOvernightWindow() {
        val config = IntervalReminderEngine.Config(startMinute = 22 * 60, endMinute = 2 * 60, intervalMinutes = 120)
        val occurrences = IntervalReminderEngine.occurrencesCoveringDay(day, config, zone)

        // Yesterday's window tail (00:00, 02:00), today's evening start (22:00).
        assertEquals(listOf(millisAt(0, 0), millisAt(2, 0), millisAt(22, 0)), occurrences)
    }

    @Test
    fun overdueListTreatsOnlyLatestOccurrenceAsStillOpen() {
        val config = IntervalReminderEngine.Config(startMinute = 8 * 60, endMinute = 20 * 60, intervalMinutes = 30)
        val now = millisAt(8, 35) // 8:00 and 8:30 have passed
        val overdue = IntervalReminderEngine.overdueOccurrencesToday(
            nowMillis = now,
            config = config,
            graceMillis = 10 * 60 * 1000L,
            zone = zone
        )

        assertEquals(listOf(millisAt(8, 0)), overdue)

        val later = millisAt(8, 45)
        val overdueLater = IntervalReminderEngine.overdueOccurrencesToday(
            nowMillis = later,
            config = config,
            graceMillis = 10 * 60 * 1000L,
            zone = zone
        )
        assertTrue(overdueLater.contains(millisAt(8, 0)))
        assertTrue(overdueLater.contains(millisAt(8, 30)))
    }

    @Test
    fun customSmallIntervalIsSupported() {
        val config = IntervalReminderEngine.Config(startMinute = 10 * 60, endMinute = 10 * 60 + 10, intervalMinutes = 2)
        val occurrences = IntervalReminderEngine.occurrencesForLogicalDay(day, config, zone)

        assertEquals(6, occurrences.size)
        assertEquals(millisAt(10, 0), occurrences.first())
        assertEquals(millisAt(10, 10), occurrences.last())
    }
}
