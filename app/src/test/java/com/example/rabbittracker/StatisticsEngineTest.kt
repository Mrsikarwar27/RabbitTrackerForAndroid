package com.example.rabbittracker

import com.example.rabbittracker.data.Habit
import com.example.rabbittracker.data.HabitLog
import com.example.rabbittracker.utils.StatisticsDayStatus
import com.example.rabbittracker.utils.StatisticsEngine
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatisticsEngineTest {

    private fun habit(
        id: Int,
        name: String,
        frequency: String = "Daily"
    ) = Habit(
        id = id,
        name = name,
        category = "Wellness",
        frequency = frequency,
        iconName = "check_circle",
        colorAccent = "Carrot"
    )

    private fun log(
        habitId: Int,
        date: LocalDate,
        completed: Boolean = true
    ) = HabitLog(
        habitId = habitId,
        date = date.toString(),
        completed = completed
    )

    @Test
    fun dailyHabitStartsAtEarliestLogAndCountsMissedDays() {
        val today = LocalDate.of(2026, 11, 14)
        val start = LocalDate.of(2026, 11, 1)
        val logs = listOf(
            log(1, start),
            log(1, start.plusDays(1)),
            log(1, start.plusDays(2)),
            log(1, start.plusDays(4)),
            log(1, start.plusDays(5)),
            log(1, start.plusDays(9)),
            log(1, start.plusDays(10)),
            log(1, start.plusDays(11)),
            log(1, start.plusDays(12)),
            log(1, today)
        )

        val result = StatisticsEngine.compute(listOf(habit(1, "Water")), logs, today)
        val stats = result.habitStatistics.single()

        assertEquals(start, stats.startDate)
        assertEquals(start, result.startDate)
        assertEquals(start, result.days.keys.minOrNull())
        assertEquals(today, result.days.keys.maxOrNull())
        assertEquals(10, stats.doneDays)
        assertEquals(14, stats.scheduledDays)
        assertEquals(71, stats.completedPercent)
        assertEquals(5, stats.currentStreak)
        assertEquals(5, stats.bestStreak)
        assertEquals(StatisticsDayStatus.MISSED, stats.days[start.plusDays(3)]?.status)
        assertEquals(StatisticsDayStatus.DONE, stats.days[start.plusDays(12)]?.status)
    }

    @Test
    fun weeklyHabitIsScheduledOnlyOnItsStartWeekday() {
        val start = LocalDate.of(2026, 11, 2)
        val today = LocalDate.of(2026, 11, 16)
        val logs = listOf(
            log(1, start),
            log(1, start.plusWeeks(1))
        )

        val result = StatisticsEngine.compute(
            habits = listOf(habit(1, "Weekly review", frequency = "Weekly")),
            logs = logs,
            today = today
        )
        val stats = result.habitStatistics.single()

        assertEquals(start.dayOfWeek, DayOfWeek.MONDAY)
        assertEquals(2, stats.doneDays)
        assertEquals(3, stats.scheduledDays)
        assertEquals(67, stats.completedPercent)
        assertEquals(2, stats.currentStreak)
        assertEquals(StatisticsDayStatus.NOT_SCHEDULED, stats.days[start.plusDays(1)]?.status)
        assertEquals(StatisticsDayStatus.MISSED, stats.days[today]?.status)
    }

    @Test
    fun allHabitsOnlyCountsHabitsThatHaveStarted() {
        val today = LocalDate.of(2026, 11, 14)
        val firstStart = LocalDate.of(2026, 11, 10)
        val secondStart = LocalDate.of(2026, 11, 12)
        val logs = listOf(
            log(1, firstStart),
            log(1, firstStart.plusDays(1)),
            log(1, firstStart.plusDays(2)),
            log(2, secondStart),
            log(2, secondStart.plusDays(1))
        )

        val result = StatisticsEngine.compute(
            habits = listOf(habit(1, "Water"), habit(2, "Walk")),
            logs = logs,
            today = today
        )

        assertEquals(firstStart, result.startDate)
        assertEquals(5, result.doneDays)
        assertEquals(8, result.scheduledDays)
        assertEquals(63, result.completedPercent)
        assertEquals(0, result.currentStreak)
        assertEquals(3, result.bestStreak)

        val firstDay = result.days[firstStart]!!
        assertEquals(StatisticsDayStatus.DONE, firstDay.status)
        assertEquals(1, firstDay.doneCount)
        assertEquals(1, firstDay.scheduledCount)

        val missedDay = result.days[firstStart.plusDays(3)]!!
        assertEquals(StatisticsDayStatus.MISSED, missedDay.status)
        assertEquals(1, missedDay.doneCount)
        assertEquals(2, missedDay.scheduledCount)
        assertEquals(listOf("Water"), missedDay.missedHabitNames)
    }

    @Test
    fun habitWithoutLogsStartsToday() {
        val today = LocalDate.of(2026, 11, 14)

        val result = StatisticsEngine.compute(
            habits = listOf(habit(1, "Read")),
            logs = emptyList(),
            today = today
        )
        val stats = result.habitStatistics.single()

        assertEquals(today, stats.startDate)
        assertEquals(0, stats.completedPercent)
        assertEquals(0, stats.currentStreak)
        assertEquals(0, stats.bestStreak)
        assertEquals(setOf(today), stats.days.keys)
        assertEquals(StatisticsDayStatus.MISSED, stats.days[today]?.status)
    }

    @Test
    fun todayNotYetDoneDoesNotBreakCurrentStreak() {
        val today = LocalDate.of(2026, 11, 14)
        val start = today.minusDays(2)
        val logs = listOf(
            log(1, start),
            log(1, start.plusDays(1))
        )

        val result = StatisticsEngine.compute(listOf(habit(1, "Water")), logs, today)

        assertEquals(2, result.currentStreak)
        assertEquals(2, result.bestStreak)
        assertEquals(StatisticsDayStatus.MISSED, result.days[today]?.status)
    }

    @Test
    fun futureLogsAreIgnoredAndGridEndsToday() {
        val today = LocalDate.of(2026, 11, 14)
        val start = today.minusDays(1)
        val logs = listOf(
            log(1, start),
            log(1, today.plusDays(1))
        )

        val result = StatisticsEngine.compute(listOf(habit(1, "Water")), logs, today)

        assertEquals(start, result.startDate)
        assertFalse(result.days.containsKey(today.plusDays(1)))
        assertEquals(today, result.days.keys.maxOrNull())
    }

    @Test
    fun gridStartsOnTheWeekContainingTheStartDate() {
        val start = LocalDate.of(2026, 11, 20)
        val today = LocalDate.of(2026, 12, 5)

        val weeks = StatisticsEngine.weekStarts(start, today)

        assertEquals(
            start.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
            weeks.first()
        )
        assertEquals(
            today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
            weeks.last()
        )
        assertEquals(3, weeks.size)
        assertEquals("Nov", StatisticsEngine.monthLabel(weeks[0], start, true))
        assertNull(StatisticsEngine.monthLabel(weeks[1], start, false))
        assertEquals("Dec", StatisticsEngine.monthLabel(weeks[2], start, false))
        assertTrue(weeks.all { it.dayOfWeek == DayOfWeek.MONDAY })
    }
}
