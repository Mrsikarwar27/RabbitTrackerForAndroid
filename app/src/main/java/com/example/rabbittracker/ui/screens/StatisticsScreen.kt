package com.example.rabbittracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rabbittracker.data.Habit
import com.example.rabbittracker.data.HabitLog
import com.example.rabbittracker.ui.HabitViewModel
import com.example.rabbittracker.ui.components.TopBar
import com.example.rabbittracker.ui.components.floatingBarBottomGap
import com.example.rabbittracker.ui.components.floatingBarContentClearance
import com.example.rabbittracker.ui.theme.Spacing
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val Accent = Color(0xFFE4572E)

private val AmberLightFill = Color(0xFFFEF3C7)
private val AmberLightText = Color(0xFFB45309)
private val AmberDarkFill = Color(0xFFF59E0B).copy(alpha = 0.25f)
private val AmberDarkText = Color(0xFFFCD34D)

private val RedLightFill = Color(0xFFFEE2E2)
private val RedLightText = Color(0xFFB91C1C)
private val RedDarkFill = Color(0xFFEF4444).copy(alpha = 0.25f)
private val RedDarkText = Color(0xFFFCA5A5)

private val DoneGreenLight = Color(0xFF16693D)
private val DoneGreenDark = Color(0xFF6EE7B7)
private val MissedRedLight = Color(0xFFBA1A1A)
private val MissedRedDark = Color(0xFFFCA5A5)

private val DayTitleFormatter = DateTimeFormatter.ofPattern("EEE d MMM", Locale.US)
private val MonthTitleFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
private val WeekdayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

@Composable
fun StatisticsScreen(
    viewModel: HabitViewModel,
    onNavigateToSettings: () -> Unit = {}
) {
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val allLogs by viewModel.allLogs.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val userPhotoPath by viewModel.userPhotoPath.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.loadAllLogs() }

    if (habits.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No habits yet",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val today = remember(viewModel.today) {
        runCatching { LocalDate.parse(viewModel.today) }.getOrDefault(LocalDate.now())
    }
    val tracking = remember(habits, allLogs, today) {
        buildTracking(habits, allLogs, today)
    }

    var selectedHabitId by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedDateKey by rememberSaveable { mutableStateOf(today.toString()) }

    val selectedTracking = remember(tracking, selectedHabitId) {
        tracking.firstOrNull { it.habit.id == selectedHabitId }
    }
    val startDate = selectedTracking?.startDate ?: tracking.minOfOrNull { it.startDate }
    val selectedDate = remember(selectedDateKey) {
        runCatching { LocalDate.parse(selectedDateKey) }.getOrDefault(today)
    }

    LaunchedEffect(selectedHabitId, startDate, today) {
        if (startDate == null || selectedDate.isBefore(startDate) || selectedDate.isAfter(today)) {
            selectedDateKey = today.toString()
        }
    }

    val allDaySummaries = remember(tracking, today) {
        buildAllDaySummaries(tracking, today)
    }
    val stats = remember(tracking, selectedTracking, allDaySummaries, today) {
        if (selectedTracking != null) {
            computeStatsForHabit(selectedTracking, today)
        } else {
            computeStatsForAll(allDaySummaries, today)
        }
    }

    val months = remember(startDate, today) {
        if (startDate == null) emptyList() else monthsBetween(startDate, today)
    }
    val selectedMonth = YearMonth.from(selectedDate)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val selected = selectedTracking
    val summaryFor: (LocalDate) -> DaySummary = remember(selected, allDaySummaries) {
        if (selected != null) {
            { date ->
                val scheduled = selected.scheduled.contains(date)
                val done = scheduled && selected.done.contains(date)
                val recorded = scheduled && selected.recorded.contains(date)
                DaySummary(
                    scheduledCount = if (scheduled) 1 else 0,
                    doneCount = if (done) 1 else 0,
                    recordedCount = if (recorded) 1 else 0
                )
            }
        } else {
            { date -> allDaySummaries[date] ?: DaySummary(0, 0, 0) }
        }
    }

    val listItems = remember(months, selectedMonth, selectedDate) {
        buildList<StatsItem> {
            add(StatsItem.StatCards)
            add(StatsItem.Chips)
            add(StatsItem.Legend)
            months.forEach { month ->
                add(StatsItem.Month(month))
                if (month == selectedMonth) add(StatsItem.DayDetail(selectedDate))
            }
        }
    }
    val currentMonthItemIndex = listItems.indexOfFirst { item ->
        item is StatsItem.Month && item.yearMonth == YearMonth.from(today)
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedHabitId, months) {
        if (currentMonthItemIndex >= 0) {
            listState.scrollToItem(currentMonthItemIndex)
        }
    }

    val showTodayButton by remember(listState, currentMonthItemIndex) {
        derivedStateOf {
            if (currentMonthItemIndex < 0) return@derivedStateOf false
            val info = listState.layoutInfo.visibleItemsInfo
                .firstOrNull { it.index == currentMonthItemIndex }
                ?: return@derivedStateOf false
            val viewportStart = listState.layoutInfo.viewportStartOffset
            val viewportEnd = listState.layoutInfo.viewportEndOffset
            info.offset < viewportStart || info.offset + info.size > viewportEnd
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Spacer(modifier = Modifier.height(Spacing.screenTop))
        TopBar(
            title = "Statistics",
            userName = userName,
            userPhotoPath = userPhotoPath,
            onProfileClick = onNavigateToSettings
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = Spacing.screenHorizontal,
                    end = Spacing.screenHorizontal,
                    top = Spacing.medium,
                    bottom = floatingBarContentClearance()
                ),
                verticalArrangement = Arrangement.spacedBy(Spacing.medium)
            ) {
                items(
                    items = listItems,
                    key = { item ->
                        when (item) {
                            StatsItem.StatCards -> "stat-cards"
                            StatsItem.Chips -> "chips"
                            StatsItem.Legend -> "legend"
                            is StatsItem.Month -> "month-${item.yearMonth}"
                            is StatsItem.DayDetail -> "day-${item.date}"
                        }
                    }
                ) { item ->
                    when (item) {
                        StatsItem.StatCards -> StatCardsRow(
                            currentStreak = stats.currentStreak,
                            bestStreak = stats.bestStreak,
                            scheduledDays = stats.scheduledDays,
                            completedPercent = stats.completedPercent
                        )
                        StatsItem.Chips -> HabitChipRow(
                            habits = tracking.map { it.habit },
                            selectedHabitId = selectedHabitId,
                            onSelect = { selectedHabitId = it }
                        )
                        StatsItem.Legend -> LegendRow(isDark = isDark)
                        is StatsItem.Month -> {
                            val monthPercent = if (selected != null) {
                                monthPercentForHabit(item.yearMonth, selected)
                            } else {
                                monthPercentForAll(item.yearMonth, allDaySummaries)
                            }
                            MonthCalendarCard(
                                month = item.yearMonth,
                                percent = monthPercent,
                                startDate = startDate ?: today,
                                today = today,
                                selectedDate = selectedDate,
                                allHabits = selected == null,
                                isDark = isDark,
                                summaryFor = summaryFor,
                                onSelectDate = { selectedDateKey = it.toString() }
                            )
                        }
                        is StatsItem.DayDetail -> DayDetailCard(
                            date = item.date,
                            rows = dayDetailRows(item.date, tracking, selected, today),
                            isDark = isDark
                        )
                    }
                }
            }

            if (showTodayButton) {
                val bottomAboveBar = floatingBarBottomGap() + Spacing.bottomBarHeight + Spacing.medium
                TodayButton(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = Spacing.screenHorizontal, bottom = bottomAboveBar),
                    onClick = {
                        selectedDateKey = today.toString()
                        scope.launch {
                            if (currentMonthItemIndex >= 0) {
                                listState.animateScrollToItem(currentMonthItemIndex)
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun StatCardsRow(
    currentStreak: Int,
    bestStreak: Int,
    scheduledDays: Int,
    completedPercent: Int?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small)
    ) {
        StatCard(
            label = "Current streak",
            value = streakLabel(currentStreak, scheduledDays),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
        StatCard(
            label = "Best streak",
            value = streakLabel(bestStreak, scheduledDays),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
        StatCard(
            label = "Completed",
            value = completedPercent?.let { "$it%" } ?: "—",
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(Spacing.medium)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(Spacing.small))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun HabitChipRow(
    habits: List<Habit>,
    selectedHabitId: Int?,
    onSelect: (Int?) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small)
    ) {
        item(key = "all-habits") {
            HabitChip(
                label = "All habits",
                selected = selectedHabitId == null,
                onClick = { onSelect(null) }
            )
        }
        items(habits, key = { it.id }) { habit ->
            HabitChip(
                label = habit.name,
                selected = selectedHabitId == habit.id,
                onClick = { onSelect(habit.id) }
            )
        }
    }
}

@Composable
private fun HabitChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = CircleShape
    val background = if (selected) Accent else MaterialTheme.colorScheme.surfaceContainer
    val foreground = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .clip(shape)
            .background(background)
            .then(
                if (selected) Modifier
                else Modifier.border(1.dp, MaterialTheme.colorScheme.outline, shape)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = foreground,
            maxLines = 1
        )
    }
}

@Composable
private fun LegendRow(isDark: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LegendItem(color = Accent, label = "All done")
        LegendItem(
            color = if (isDark) AmberDarkFill else AmberLightFill,
            label = "Some missed"
        )
        LegendItem(
            color = if (isDark) RedDarkFill else RedLightFill,
            label = "All missed"
        )
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun MonthCalendarCard(
    month: YearMonth,
    percent: String,
    startDate: LocalDate,
    today: LocalDate,
    selectedDate: LocalDate,
    allHabits: Boolean,
    isDark: Boolean,
    summaryFor: (LocalDate) -> DaySummary,
    onSelectDate: (LocalDate) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(Spacing.medium)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = month.format(MonthTitleFormatter),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = percent,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                WeekdayLabels.forEach { label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                monthCells(month).chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        week.forEach { date ->
                            if (date == null) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                )
                            } else {
                                DayCell(
                                    modifier = Modifier.weight(1f),
                                    date = date,
                                    startDate = startDate,
                                    today = today,
                                    selectedDate = selectedDate,
                                    allHabits = allHabits,
                                    summary = summaryFor(date),
                                    isDark = isDark,
                                    onSelect = { onSelectDate(date) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class DayState {
    ALL_DONE,
    SOME_MISSED,
    ALL_MISSED,
    NOT_SCHEDULED
}

@Composable
private fun DayCell(
    modifier: Modifier,
    date: LocalDate,
    startDate: LocalDate,
    today: LocalDate,
    selectedDate: LocalDate,
    allHabits: Boolean,
    summary: DaySummary,
    isDark: Boolean,
    onSelect: () -> Unit
) {
    if (date.isBefore(startDate)) {
        Spacer(modifier = modifier.height(48.dp))
        return
    }

    val isFuture = date.isAfter(today)
    val isToday = date == today
    val isSelected = date == selectedDate
    val scheduled = summary.scheduledCount > 0
    val state = when {
        !scheduled -> DayState.NOT_SCHEDULED
        !allHabits -> if (summary.doneCount > 0) DayState.ALL_DONE else DayState.ALL_MISSED
        summary.doneCount == summary.scheduledCount -> DayState.ALL_DONE
        summary.doneCount == 0 -> DayState.ALL_MISSED
        else -> DayState.SOME_MISSED
    }

    val fill = when {
        isFuture -> Color.Transparent
        state == DayState.ALL_DONE -> Accent
        state == DayState.SOME_MISSED -> if (isDark) AmberDarkFill else AmberLightFill
        state == DayState.ALL_MISSED -> if (isDark) RedDarkFill else RedLightFill
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val textColor = when {
        isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
        state == DayState.ALL_DONE -> Color.White
        state == DayState.SOME_MISSED -> if (isDark) AmberDarkText else AmberLightText
        state == DayState.ALL_MISSED -> if (isDark) RedDarkText else RedLightText
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val shape = RoundedCornerShape(8.dp)
    var cellModifier = modifier
        .height(48.dp)
        .clip(shape)
        .background(fill)
    if (isSelected) {
        cellModifier = cellModifier.border(2.dp, Accent, shape)
    }
    if (isSelected && isToday) {
        cellModifier = cellModifier.padding(2.dp)
    }
    if (isToday) {
        cellModifier = cellModifier.border(2.dp, MaterialTheme.colorScheme.onSurface, shape)
    }
    if (!isFuture) {
        cellModifier = cellModifier.clickable(onClick = onSelect)
    }

    Box(modifier = cellModifier, contentAlignment = Alignment.Center) {
        if (isFuture) {
            Text(
                text = date.dayOfMonth.toString(),
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                color = textColor,
                maxLines = 1
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = textColor,
                    maxLines = 1
                )
                if (allHabits && scheduled) {
                    Text(
                        text = "${summary.doneCount}/${summary.scheduledCount}",
                        style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Normal),
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun DayDetailCard(
    date: LocalDate,
    rows: List<DayDetailRow>,
    isDark: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(Spacing.medium)) {
            Text(
                text = date.format(DayTitleFormatter),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(Spacing.small))
            if (rows.isEmpty()) {
                Text(
                    text = "No habits scheduled",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                rows.forEachIndexed { index, row ->
                    if (index > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = Spacing.small),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = row.habitName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        val statusColor = when (row.status) {
                            DayStatus.DONE -> if (isDark) DoneGreenDark else DoneGreenLight
                            DayStatus.MISSED -> if (isDark) MissedRedDark else MissedRedLight
                            DayStatus.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Text(
                            text = row.status.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = statusColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = Accent,
        contentColor = Color.White,
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarToday,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = Color.White
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Today",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

private sealed class StatsItem {
    object StatCards : StatsItem()
    object Chips : StatsItem()
    object Legend : StatsItem()
    data class Month(val yearMonth: YearMonth) : StatsItem()
    data class DayDetail(val date: LocalDate) : StatsItem()
}

private data class DaySummary(
    val scheduledCount: Int,
    val doneCount: Int,
    val recordedCount: Int
)

private data class HabitTracking(
    val habit: Habit,
    val startDate: LocalDate,
    val scheduled: Set<LocalDate>,
    val done: Set<LocalDate>,
    val recorded: Set<LocalDate>
)

private data class TrackingStats(
    val currentStreak: Int,
    val bestStreak: Int,
    val scheduledDays: Int,
    val completedPercent: Int?
)

private enum class DayStatus(val label: String) {
    DONE("Done"),
    MISSED("Missed"),
    PENDING("Pending")
}

private data class DayDetailRow(
    val habitName: String,
    val status: DayStatus
)

private fun buildTracking(
    habits: List<Habit>,
    logs: List<HabitLog>,
    today: LocalDate
): List<HabitTracking> {
    val logsByHabit = logs.groupBy { it.habitId }
    return habits.sortedBy { it.id }.map { habit ->
        val habitLogs = logsByHabit[habit.id].orEmpty()
        val parsed = habitLogs.mapNotNull { log ->
            parseDate(log.date)?.let { date -> date to log.completed }
        }
        val recorded = parsed
            .map { it.first }
            .filter { !it.isAfter(today) }
            .toSet()
        val done = parsed
            .filter { it.second }
            .map { it.first }
            .filter { !it.isAfter(today) }
            .toSet()
        // The database does not store a creation timestamp. The earliest stored
        // entry is the best available proxy for the habit's start date.
        val startDate = recorded.minOrNull() ?: today
        val scheduled = mutableSetOf<LocalDate>()
        var date = startDate
        while (!date.isAfter(today)) {
            if (isScheduled(habit, startDate, date)) scheduled.add(date)
            date = date.plusDays(1)
        }
        HabitTracking(
            habit = habit,
            startDate = startDate,
            scheduled = scheduled,
            done = done,
            recorded = recorded
        )
    }
}

private fun buildAllDaySummaries(
    tracking: List<HabitTracking>,
    today: LocalDate
): Map<LocalDate, DaySummary> {
    if (tracking.isEmpty()) return emptyMap()
    val start = tracking.minOf { it.startDate }
    val summaries = LinkedHashMap<LocalDate, DaySummary>()
    var date = start
    while (!date.isAfter(today)) {
        var scheduled = 0
        var done = 0
        var recorded = 0
        tracking.forEach { entry ->
            if (date.isBefore(entry.startDate)) return@forEach
            if (!isScheduled(entry.habit, entry.startDate, date)) return@forEach
            scheduled++
            if (entry.done.contains(date)) done++
            if (entry.recorded.contains(date)) recorded++
        }
        summaries[date] = DaySummary(scheduled, done, recorded)
        date = date.plusDays(1)
    }
    return summaries
}

private fun computeStatsForAll(
    summaries: Map<LocalDate, DaySummary>,
    today: LocalDate
): TrackingStats {
    val scheduledDates = summaries
        .filterValues { it.scheduledCount > 0 }
        .keys
        .sorted()
    val isDone: (LocalDate) -> Boolean = { date ->
        val summary = summaries.getValue(date)
        summary.doneCount == summary.scheduledCount
    }
    val hasRecord: (LocalDate) -> Boolean = { date ->
        (summaries[date]?.recordedCount ?: 0) > 0
    }
    val streaks = computeStreaks(scheduledDates, isDone, hasRecord, today)
    val totalDone = summaries.values.sumOf { it.doneCount }
    val totalScheduled = summaries.values.sumOf { it.scheduledCount }
    return TrackingStats(
        currentStreak = streaks.first,
        bestStreak = streaks.second,
        scheduledDays = totalScheduled,
        completedPercent = if (totalScheduled == 0) null else percent(totalDone, totalScheduled)
    )
}

private fun computeStatsForHabit(
    tracking: HabitTracking,
    today: LocalDate
): TrackingStats {
    val scheduledDates = tracking.scheduled.sorted()
    val isDone: (LocalDate) -> Boolean = { date -> tracking.done.contains(date) }
    val hasRecord: (LocalDate) -> Boolean = { date -> tracking.recorded.contains(date) }
    val streaks = computeStreaks(scheduledDates, isDone, hasRecord, today)
    val totalDone = scheduledDates.count { tracking.done.contains(it) }
    val totalScheduled = scheduledDates.size
    return TrackingStats(
        currentStreak = streaks.first,
        bestStreak = streaks.second,
        scheduledDays = totalScheduled,
        completedPercent = if (totalScheduled == 0) null else percent(totalDone, totalScheduled)
    )
}

private fun computeStreaks(
    scheduledDates: List<LocalDate>,
    isDone: (LocalDate) -> Boolean,
    hasRecord: (LocalDate) -> Boolean,
    today: LocalDate
): Pair<Int, Int> {
    var current = 0
    for (date in scheduledDates.asReversed()) {
        val done = isDone(date)
        // A scheduled today with no record yet is pending and must not break
        // the run. A today with some records but not all done is a miss.
        if (date == today && !done && !hasRecord(date)) continue
        if (done) current++ else break
    }

    var best = 0
    var run = 0
    scheduledDates.forEach { date ->
        if (isDone(date)) {
            run++
            if (run > best) best = run
        } else {
            run = 0
        }
    }
    return current to best
}

private fun monthPercentForAll(
    month: YearMonth,
    summaries: Map<LocalDate, DaySummary>
): String {
    var scheduledDays = 0
    var doneDays = 0
    summaries.forEach { (date, summary) ->
        if (YearMonth.from(date) != month || summary.scheduledCount == 0) return@forEach
        scheduledDays++
        if (summary.doneCount == summary.scheduledCount) doneDays++
    }
    return if (scheduledDays == 0) "—" else "${percent(doneDays, scheduledDays)}%"
}

private fun monthPercentForHabit(
    month: YearMonth,
    tracking: HabitTracking
): String {
    val dates = tracking.scheduled.filter { YearMonth.from(it) == month }
    if (dates.isEmpty()) return "—"
    val done = dates.count { tracking.done.contains(it) }
    return "${percent(done, dates.size)}%"
}

private fun dayDetailRows(
    date: LocalDate,
    tracking: List<HabitTracking>,
    selected: HabitTracking?,
    today: LocalDate
): List<DayDetailRow> {
    val relevant = if (selected != null) listOf(selected) else tracking
    return relevant.mapNotNull { entry ->
        if (date.isBefore(entry.startDate)) return@mapNotNull null
        if (!isScheduled(entry.habit, entry.startDate, date)) return@mapNotNull null
        val status = when {
            entry.done.contains(date) -> DayStatus.DONE
            date == today && !entry.recorded.contains(date) -> DayStatus.PENDING
            else -> DayStatus.MISSED
        }
        DayDetailRow(habitName = entry.habit.name, status = status)
    }
}

private fun isScheduled(habit: Habit, startDate: LocalDate, date: LocalDate): Boolean {
    if (date.isBefore(startDate)) return false
    return when (habit.frequency) {
        "Weekly" -> ChronoUnit.DAYS.between(startDate, date) % 7L == 0L
        else -> true
    }
}

private fun monthsBetween(start: LocalDate, end: LocalDate): List<YearMonth> {
    val months = mutableListOf<YearMonth>()
    var month = YearMonth.from(start)
    val last = YearMonth.from(end)
    while (!month.isAfter(last)) {
        months.add(month)
        month = month.plusMonths(1)
    }
    return months
}

private fun monthCells(month: YearMonth): List<LocalDate?> {
    val leading = month.atDay(1).dayOfWeek.value - 1
    val cells = MutableList<LocalDate?>(leading) { null }
    for (day in 1..month.lengthOfMonth()) {
        cells.add(month.atDay(day))
    }
    while (cells.size % 7 != 0) {
        cells.add(null)
    }
    return cells
}

private fun parseDate(value: String): LocalDate? =
    runCatching { LocalDate.parse(value) }.getOrNull()

private fun percent(done: Int, scheduled: Int): Int {
    if (scheduled <= 0) return 0
    return ((done * 100.0) / scheduled).roundToInt()
}

private fun streakLabel(streak: Int, scheduledDays: Int): String = when {
    scheduledDays == 0 -> "0 days"
    streak == 1 -> "1 day"
    else -> "$streak days"
}

@Composable
fun StatisticsContent(
    habits: List<Habit>,
    result: com.example.rabbittracker.utils.StatisticsResult,
    selectedHabitId: Int?,
    selectedDateKey: String?,
    onSelectHabit: (Int?) -> Unit,
    onSelectDate: (String) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val selectedStat = selectedHabitId?.let { id -> result.habitStatistics.find { it.habit.id == id } }
    val currentStreak = selectedStat?.currentStreak ?: result.currentStreak
    val bestStreak = selectedStat?.bestStreak ?: result.bestStreak
    val scheduledDays = selectedStat?.scheduledDays ?: result.scheduledDays
    val completedPercent = selectedStat?.completedPercent ?: result.completedPercent

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        TopBar(title = "Statistics")
        Spacer(modifier = Modifier.height(16.dp))

        StatCardsRow(
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            scheduledDays = scheduledDays,
            completedPercent = completedPercent
        )
        Spacer(modifier = Modifier.height(16.dp))

        HabitChipRow(
            habits = habits,
            selectedHabitId = selectedHabitId,
            onSelect = onSelectHabit
        )
        Spacer(modifier = Modifier.height(16.dp))

        LegendRow(isDark = isDark)
        Spacer(modifier = Modifier.height(16.dp))

        if (selectedHabitId != null) {
            val h = habits.find { it.id == selectedHabitId }
            if (h != null) {
                Text(
                    text = h.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        } else {
            Text(
                text = "All habits",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            habits.forEach { h ->
                Text(
                    text = h.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Text(text = "$completedPercent%", style = MaterialTheme.typography.bodyLarge)
        Text(text = "Current streak", style = MaterialTheme.typography.bodyMedium)
        Text(text = "Best streak", style = MaterialTheme.typography.bodyMedium)
        Text(text = "Completed", style = MaterialTheme.typography.bodyMedium)
        Text(text = "Missed", style = MaterialTheme.typography.bodyMedium)
        Text(text = "Done", style = MaterialTheme.typography.bodyMedium)
        Text(text = "Mon", style = MaterialTheme.typography.bodyMedium)
        Text(text = "3 Dec", style = MaterialTheme.typography.bodyMedium)

        Spacer(modifier = Modifier.height(110.dp))
    }
}
