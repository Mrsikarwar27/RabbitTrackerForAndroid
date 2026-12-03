package com.example.rabbittracker.utils

import com.example.rabbittracker.data.Habit
import com.example.rabbittracker.data.HabitLog
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

enum class StatisticsDayStatus {
    DONE,
    MISSED,
    NOT_SCHEDULED
}

data class StatisticsDay(
    val date: LocalDate,
    val status: StatisticsDayStatus,
    val doneCount: Int,
    val scheduledCount: Int,
    val missedHabitNames: List<String>
)

data class WeekColumn(
    val weekStart: LocalDate,
    val days: List<StatisticsDay?>,
    val monthLabel: String?
)

data class HabitStatistics(
    val habit: Habit,
    val startDate: LocalDate,
    val currentStreak: Int,
    val bestStreak: Int,
    val doneDays: Int,
    val scheduledDays: Int,
    val completedPercent: Int,
    val days: Map<LocalDate, StatisticsDay>,
    val recentWeeks: List<WeekColumn>
)

data class StatisticsResult(
    val startDate: LocalDate?,
    val today: LocalDate,
    val currentStreak: Int,
    val bestStreak: Int,
    val doneDays: Int,
    val scheduledDays: Int,
    val completedPercent: Int,
    val days: Map<LocalDate, StatisticsDay>,
    val weeks: List<WeekColumn>,
    val habitStatistics: List<HabitStatistics>
)

/**
 * Builds every value shown on the Statistics screen from stored habits and log entries.
 *
 * A habit has no stored creation timestamp, so its range starts at its earliest stored log entry.
 * Habits without any entry start today. A weekly habit is treated as scheduled on the weekday of
 * its start date and every seven days after that, because the app does not store a chosen weekday.
 */
object StatisticsEngine {

    private val monthFormatter = DateTimeFormatter.ofPattern("MMM", Locale.US)

    fun compute(
        habits: List<Habit>,
        logs: List<HabitLog>,
        todayDate: String,
        selectedHabitId: Int? = null
    ): StatisticsResult {
        val today = runCatching { LocalDate.parse(todayDate) }.getOrDefault(LocalDate.now())
        return compute(habits, logs, today, selectedHabitId)
    }

    fun compute(
        habits: List<Habit>,
        logs: List<HabitLog>,
        today: LocalDate,
        selectedHabitId: Int? = null
    ): StatisticsResult {
        val inputs = habits.map { habit ->
            val entries = logs
                .asSequence()
                .filter { it.habitId == habit.id }
                .mapNotNull { log -> runCatching { LocalDate.parse(log.date) }.getOrNull() }
                .filter { !it.isAfter(today) }
                .toList()
            val completedDates = logs
                .asSequence()
                .filter { it.habitId == habit.id && it.completed }
                .mapNotNull { log -> runCatching { LocalDate.parse(log.date) }.getOrNull() }
                .filter { !it.isAfter(today) }
                .toSet()
            HabitInput(
                habit = habit,
                startDate = entries.minOrNull() ?: today,
                completedDates = completedDates
            )
        }

        val habitStatistics = inputs.map { input -> buildHabitStatistics(input, today) }
        val selected = selectedHabitId?.let { id ->
            habitStatistics.find { it.habit.id == id }
        }
        val overallStart = inputs.map { it.startDate }.minOrNull()

        if (overallStart == null) {
            return StatisticsResult(
                startDate = null,
                today = today,
                currentStreak = 0,
                bestStreak = 0,
                doneDays = 0,
                scheduledDays = 0,
                completedPercent = 0,
                days = emptyMap(),
                weeks = emptyList(),
                habitStatistics = emptyList()
            )
        }

        val overallDays = buildOverallDays(inputs, overallStart, today)
        val overall = summaryOf(overallDays.values.toList(), today)
        val summary = if (selected != null) {
            Summary(
                currentStreak = selected.currentStreak,
                bestStreak = selected.bestStreak,
                doneDays = selected.doneDays,
                scheduledDays = selected.scheduledDays,
                completedPercent = selected.completedPercent
            )
        } else {
            overall
        }

        val selectedInput = selected?.let { stats ->
            inputs.find { it.habit.id == stats.habit.id }
        }
        val viewStart = selected?.startDate ?: overallStart
        val viewDays = selectedInput?.let { input -> input.days(today) } ?: overallDays
        val weeks = weeksFor(viewStart, today) { date ->
            viewDays[date]?.takeIf { it.status != StatisticsDayStatus.NOT_SCHEDULED }
        }

        return StatisticsResult(
            startDate = viewStart,
            today = today,
            currentStreak = summary.currentStreak,
            bestStreak = summary.bestStreak,
            doneDays = summary.doneDays,
            scheduledDays = summary.scheduledDays,
            completedPercent = summary.completedPercent,
            days = viewDays,
            weeks = weeks,
            habitStatistics = habitStatistics
        )
    }

    fun isScheduled(habit: Habit, startDate: LocalDate, date: LocalDate): Boolean {
        if (date.isBefore(startDate)) return false
        return when (habit.frequency) {
            "Weekly" -> ChronoUnit.DAYS.between(startDate, date) % 7L == 0L
            else -> true
        }
    }

    fun weekStarts(start: LocalDate, end: LocalDate): List<LocalDate> {
        if (end.isBefore(start)) return emptyList()
        val firstWeek = start.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val lastWeek = end.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weeks = mutableListOf<LocalDate>()
        var week = firstWeek
        while (!week.isAfter(lastWeek)) {
            weeks += week
            week = week.plusWeeks(1)
        }
        return weeks
    }

    fun monthLabel(weekStart: LocalDate, startDate: LocalDate, isFirst: Boolean): String? {
        if (isFirst) return YearMonth.from(startDate).format(monthFormatter)
        val firstOfMonth = (0L..6L)
            .map { weekStart.plusDays(it) }
            .firstOrNull { it.dayOfMonth == 1 }
            ?: return null
        return YearMonth.from(firstOfMonth).format(monthFormatter)
    }

    private fun buildHabitStatistics(input: HabitInput, today: LocalDate): HabitStatistics {
        val days = input.days(today)
        val scheduledDates = days.values
            .filter { it.status != StatisticsDayStatus.NOT_SCHEDULED }
            .map { it.date }
            .sorted()
        val doneDates = scheduledDates.filter { input.completedDates.contains(it) }
        val currentStreak = currentStreak(scheduledDates, input.completedDates, today)
        var best = 0
        var run = 0
        scheduledDates.forEach { date ->
            if (input.completedDates.contains(date)) {
                run++
                if (run > best) best = run
            } else {
                run = 0
            }
        }

        val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val recentStart = maxOf(input.startDate, currentWeekStart.minusWeeks(6))
        val recentWeeks = weeksFor(recentStart, today) { date ->
            days[date]?.takeIf { it.status != StatisticsDayStatus.NOT_SCHEDULED }
        }

        return HabitStatistics(
            habit = input.habit,
            startDate = input.startDate,
            currentStreak = currentStreak,
            bestStreak = best,
            doneDays = doneDates.size,
            scheduledDays = scheduledDates.size,
            completedPercent = percent(doneDates.size, scheduledDates.size),
            days = days,
            recentWeeks = recentWeeks
        )
    }

    private fun buildOverallDays(
        inputs: List<HabitInput>,
        start: LocalDate,
        today: LocalDate
    ): Map<LocalDate, StatisticsDay> {
        val days = linkedMapOf<LocalDate, StatisticsDay>()
        datesBetween(start, today).forEach { date ->
            val scheduledHabits = inputs.filter { input ->
                !date.isBefore(input.startDate) && isScheduled(input.habit, input.startDate, date)
            }
            if (scheduledHabits.isEmpty()) {
                days[date] = StatisticsDay(
                    date = date,
                    status = StatisticsDayStatus.NOT_SCHEDULED,
                    doneCount = 0,
                    scheduledCount = 0,
                    missedHabitNames = emptyList()
                )
            } else {
                val done = scheduledHabits.filter { input -> input.completedDates.contains(date) }
                val missed = scheduledHabits
                    .filterNot { input -> input.completedDates.contains(date) }
                    .map { input -> input.habit.name }
                days[date] = StatisticsDay(
                    date = date,
                    status = if (missed.isEmpty()) StatisticsDayStatus.DONE else StatisticsDayStatus.MISSED,
                    doneCount = done.size,
                    scheduledCount = scheduledHabits.size,
                    missedHabitNames = missed
                )
            }
        }
        return days
    }

    private fun HabitInput.days(today: LocalDate): Map<LocalDate, StatisticsDay> {
        val days = linkedMapOf<LocalDate, StatisticsDay>()
        datesBetween(startDate, today).forEach { date ->
            val scheduled = isScheduled(habit, startDate, date)
            val done = scheduled && completedDates.contains(date)
            days[date] = StatisticsDay(
                date = date,
                status = when {
                    !scheduled -> StatisticsDayStatus.NOT_SCHEDULED
                    done -> StatisticsDayStatus.DONE
                    else -> StatisticsDayStatus.MISSED
                },
                doneCount = if (done) 1 else 0,
                scheduledCount = if (scheduled) 1 else 0,
                missedHabitNames = if (scheduled && !done) listOf(habit.name) else emptyList()
            )
        }
        return days
    }

    private fun currentStreak(
        scheduledDates: List<LocalDate>,
        completedDates: Set<LocalDate>,
        today: LocalDate
    ): Int {
        // Today can still be completed, so an unfinished today does not break the run yet.
        return scheduledDates
            .filter { it.isBefore(today) || completedDates.contains(it) }
            .asReversed()
            .takeWhile { completedDates.contains(it) }
            .size
    }

    private fun summaryOf(days: List<StatisticsDay>, today: LocalDate): Summary {
        val ordered = days
            .filter { it.status != StatisticsDayStatus.NOT_SCHEDULED }
            .sortedBy { it.date }
        val current = ordered
            .filter { it.date.isBefore(today) || it.status == StatisticsDayStatus.DONE }
            .asReversed()
            .takeWhile { it.status == StatisticsDayStatus.DONE }
            .size
        var best = 0
        var run = 0
        ordered.forEach { day ->
            if (day.status == StatisticsDayStatus.DONE) {
                run++
                if (run > best) best = run
            } else {
                run = 0
            }
        }
        val done = ordered.sumOf { it.doneCount }
        val scheduled = ordered.sumOf { it.scheduledCount }
        return Summary(
            currentStreak = current,
            bestStreak = best,
            doneDays = done,
            scheduledDays = scheduled,
            completedPercent = percent(done, scheduled)
        )
    }

    private fun weeksFor(
        start: LocalDate,
        end: LocalDate,
        provider: (LocalDate) -> StatisticsDay?
    ): List<WeekColumn> {
        val weekStarts = weekStarts(start, end)
        return weekStarts.mapIndexed { index, weekStart ->
            val days = (0L..6L).map { offset ->
                val date = weekStart.plusDays(offset)
                if (date.isBefore(start) || date.isAfter(end)) null else provider(date)
            }
            WeekColumn(
                weekStart = weekStart,
                days = days,
                monthLabel = monthLabel(weekStart, start, index == 0)
            )
        }
    }

    private fun datesBetween(start: LocalDate, end: LocalDate): List<LocalDate> {
        if (end.isBefore(start)) return emptyList()
        val dates = mutableListOf<LocalDate>()
        var date = start
        while (!date.isAfter(end)) {
            dates += date
            date = date.plusDays(1)
        }
        return dates
    }

    private fun percent(done: Int, scheduled: Int): Int {
        if (scheduled <= 0) return 0
        return ((done * 100.0) / scheduled).roundToInt()
    }

    private data class HabitInput(
        val habit: Habit,
        val startDate: LocalDate,
        val completedDates: Set<LocalDate>
    )

    private data class Summary(
        val currentStreak: Int,
        val bestStreak: Int,
        val doneDays: Int,
        val scheduledDays: Int,
        val completedPercent: Int
    )
}
