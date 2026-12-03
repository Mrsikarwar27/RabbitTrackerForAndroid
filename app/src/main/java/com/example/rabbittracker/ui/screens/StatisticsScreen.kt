package com.example.rabbittracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rabbittracker.data.Habit
import com.example.rabbittracker.ui.HabitViewModel
import com.example.rabbittracker.ui.components.TopBar
import com.example.rabbittracker.utils.HabitStatistics
import com.example.rabbittracker.utils.StatisticsDay
import com.example.rabbittracker.utils.StatisticsDayStatus
import com.example.rabbittracker.utils.StatisticsEngine
import com.example.rabbittracker.utils.StatisticsResult
import com.example.rabbittracker.utils.WeekColumn
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.filter

private val gridCellSize = 16.dp
private val gridGap = 3.dp
private val miniCellSize = 6.dp
private val dayLabelFormatter = DateTimeFormatter.ofPattern("EEE d MMM", Locale.US)
private val weekdayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

@Composable
fun StatisticsScreen(
    viewModel: HabitViewModel,
    onNavigateToSettings: () -> Unit = {}
) {
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val allLogs by viewModel.allLogs.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val userPhotoPath by viewModel.userPhotoPath.collectAsStateWithLifecycle()

    var selectedHabitId by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedDateKey by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.loadAllLogs() }

    LaunchedEffect(habits, selectedHabitId) {
        if (selectedHabitId != null && habits.none { it.id == selectedHabitId }) {
            selectedHabitId = null
        }
    }

    val result = remember(habits, allLogs, selectedHabitId, viewModel.today) {
        StatisticsEngine.compute(habits, allLogs, viewModel.today, selectedHabitId)
    }

    LaunchedEffect(selectedHabitId, result.startDate) {
        val today = result.today
        val todayMonth = result.weeks.flatMap { week -> week.days }.filterNotNull().find { it.date == today }
        val lastVisibleDay = result.weeks.flatMap { week -> week.days }.filterNotNull().lastOrNull()
        selectedDateKey = (todayMonth?.date ?: lastVisibleDay?.date ?: today).toString()
    }

    StatisticsContent(
        habits = habits,
        result = result,
        selectedHabitId = selectedHabitId,
        selectedDateKey = selectedDateKey,
        onSelectHabit = { selectedHabitId = it },
        onSelectDate = { selectedDateKey = it.toString() },
        userName = userName,
        userPhotoPath = userPhotoPath,
        onProfileClick = onNavigateToSettings
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsContent(
    habits: List<Habit>,
    result: StatisticsResult,
    selectedHabitId: Int?,
    selectedDateKey: String?,
    onSelectHabit: (Int?) -> Unit,
    onSelectDate: (String) -> Unit,
    userName: String = "",
    userPhotoPath: String = "",
    onProfileClick: () -> Unit = {}
) {
    val selectedDate = selectedDateKey?.let { key ->
        runCatching { LocalDate.parse(key) }.getOrNull()
    }
    val selectedDay = remember(result.weeks, selectedDate) {
        if (selectedDate == null) null else {
            result.weeks.flatMap { week -> week.days }.filterNotNull().find { it.date == selectedDate }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        TopBar(
            title = "Statistics",
            userName = userName,
            userPhotoPath = userPhotoPath,
            onProfileClick = onProfileClick
        )
        Spacer(modifier = Modifier.height(16.dp))

        HabitSelector(
            habits = habits,
            selectedHabitId = selectedHabitId,
            onSelect = onSelectHabit
        )

        Spacer(modifier = Modifier.height(24.dp))

        SummaryRow(result = result)

        Spacer(modifier = Modifier.height(24.dp))

        if (result.weeks.isNotEmpty()) {
            key(selectedHabitId, result.startDate) {
                ConsistencyGrid(
                    weeks = result.weeks,
                    today = result.today,
                    onSelectDate = { onSelectDate(it.toString()) }
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Legend()
        }

        if (selectedDay != null) {
            Spacer(modifier = Modifier.height(8.dp))
            DayDetailLine(
                day = selectedDay,
                showCounts = selectedHabitId == null
            )
        }

        if (selectedHabitId == null && result.habitStatistics.isNotEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            PerHabitList(stats = result.habitStatistics)
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitSelector(
    habits: List<Habit>,
    selectedHabitId: Int?,
    onSelect: (Int?) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "all") {
            FilterChip(
                selected = selectedHabitId == null,
                onClick = { onSelect(null) },
                label = {
                    Text("All habits", style = MaterialTheme.typography.labelLarge)
                }
            )
        }
        items(habits, key = { it.id }) { habit ->
            FilterChip(
                selected = selectedHabitId == habit.id,
                onClick = { onSelect(habit.id) },
                label = {
                    Text(
                        text = habit.name,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    }
}

@Composable
private fun SummaryRow(result: StatisticsResult) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SummaryBlock(
            value = result.currentStreak.toString(),
            label = "Current streak (days)",
            modifier = Modifier.weight(1f)
        )
        SummaryBlock(
            value = result.bestStreak.toString(),
            label = "Best streak (days)",
            modifier = Modifier.weight(1f)
        )
        SummaryBlock(
            value = "${result.completedPercent}%",
            label = "Completed",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SummaryBlock(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ConsistencyGrid(
    weeks: List<WeekColumn>,
    today: LocalDate,
    onSelectDate: (LocalDate) -> Unit
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(weeks.size, weeks.firstOrNull()?.weekStart) {
        snapshotFlow { scrollState.maxValue }
            .filter { it > 0 }
            .collect { scrollState.scrollTo(it) }
    }

    val gridWidth = gridCellSize * weeks.size + gridGap * (weeks.size - 1).coerceAtLeast(0)

    Row(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.width(24.dp)) {
            Spacer(modifier = Modifier.height(16.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(gridGap)) {
                weekdayLabels.forEach { label ->
                    Box(modifier = Modifier.height(gridCellSize)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(scrollState)
        ) {
            MonthHeader(
                weeks = weeks,
                width = gridWidth + 24.dp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(gridGap)) {
                weekdayLabels.indices.forEach { weekday ->
                    Row(horizontalArrangement = Arrangement.spacedBy(gridGap)) {
                        weeks.forEach { week ->
                            val day = week.days[weekday]
                            DayCell(
                                day = day,
                                isToday = day?.date == today,
                                onClick = {
                                    if (day != null) onSelectDate(day.date)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthHeader(weeks: List<WeekColumn>, width: Dp) {
    Box(modifier = Modifier.width(width).height(16.dp)) {
        weeks.forEachIndexed { index, week ->
            val label = week.monthLabel ?: return@forEachIndexed
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.offset(x = (gridCellSize + gridGap) * index)
            )
        }
    }
}

@Composable
private fun DayCell(
    day: StatisticsDay?,
    isToday: Boolean,
    onClick: () -> Unit
) {
    if (day == null) {
        Spacer(modifier = Modifier.size(gridCellSize))
        return
    }

    val shape = RoundedCornerShape(4.dp)
    val done = day.status == StatisticsDayStatus.DONE
    val background = if (done) MaterialTheme.colorScheme.primary else Color.Transparent
    val borderWidth = when {
        isToday -> 2.dp
        !done -> 1.dp
        else -> 0.dp
    }
    val borderColor = when {
        isToday && done -> MaterialTheme.colorScheme.onPrimary
        isToday -> MaterialTheme.colorScheme.onSurface
        !done -> MaterialTheme.colorScheme.outline
        else -> Color.Transparent
    }

    var modifier = Modifier
        .size(gridCellSize)
        .clip(shape)
        .background(background)
    if (borderWidth > 0.dp) {
        modifier = modifier.border(borderWidth, borderColor, shape)
    }
    Box(modifier = modifier.clickable { onClick() })
}

@Composable
private fun Legend() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LegendItem(missed = true, label = "Missed")
        LegendItem(missed = false, label = "Done")
    }
}

@Composable
private fun LegendItem(missed: Boolean, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        val shape = RoundedCornerShape(4.dp)
        val base = Modifier.size(gridCellSize).clip(shape)
        if (missed) {
            Box(
                modifier = base.border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline,
                    shape = shape
                )
            )
        } else {
            Box(
                modifier = base.background(MaterialTheme.colorScheme.primary)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DayDetailLine(day: StatisticsDay, showCounts: Boolean) {
    val dateLabel = day.date.format(dayLabelFormatter)
    val text = if (showCounts) {
        val base = "$dateLabel — ${day.doneCount} of ${day.scheduledCount} done"
        if (day.missedHabitNames.isEmpty()) {
            base
        } else {
            "$base · Missed: ${day.missedHabitNames.joinToString(", ")}"
        }
    } else {
        val state = if (day.status == StatisticsDayStatus.DONE) "Done" else "Missed"
        "$dateLabel — $state"
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun PerHabitList(stats: List<HabitStatistics>) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Habits",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        stats.forEach { habitStats ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = habitStats.habit.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${habitStats.currentStreak} day streak · ${habitStats.completedPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                MiniStrip(weeks = habitStats.recentWeeks)
            }
        }
    }
}

@Composable
private fun MiniStrip(weeks: List<WeekColumn>) {
    val shape = RoundedCornerShape(2.dp)
    Column(verticalArrangement = Arrangement.spacedBy(gridGap)) {
        weekdayLabels.indices.forEach { weekday ->
            Row(horizontalArrangement = Arrangement.spacedBy(gridGap)) {
                weeks.forEach { week ->
                    val day = week.days.getOrNull(weekday)
                    if (day == null) {
                        Spacer(modifier = Modifier.size(miniCellSize))
                    } else {
                        val done = day.status == StatisticsDayStatus.DONE
                        val base = Modifier.size(miniCellSize).clip(shape)
                        if (done) {
                            Box(modifier = base.background(MaterialTheme.colorScheme.primary))
                        } else {
                            Box(
                                modifier = base.border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outline,
                                    shape = shape
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
