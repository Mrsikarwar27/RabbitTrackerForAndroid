package com.example.rabbittracker.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rabbittracker.data.Habit
import com.example.rabbittracker.ui.HabitViewModel
import com.example.rabbittracker.ui.components.FloatingBarClearance
import com.example.rabbittracker.ui.components.HabitIconChip
import com.example.rabbittracker.ui.components.PastelCard
import com.example.rabbittracker.ui.components.PastelChoiceChip
import com.example.rabbittracker.ui.components.PastelSectionLabel
import com.example.rabbittracker.ui.components.ProfileAvatar
import com.example.rabbittracker.ui.components.RoundCheckbox
import com.example.rabbittracker.ui.components.WavyProgressRing
import com.example.rabbittracker.ui.components.habitIcon
import com.example.rabbittracker.ui.theme.LocalRabbitColors
import com.example.rabbittracker.ui.theme.Spacing
import com.example.rabbittracker.utils.tickVibrate
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun getGreetingPrefix(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..20 -> "Good evening"
        else -> "Good night"
    }
}

private fun habitTimeLine(habit: Habit): String {
    val time = if (habit.intervalReminderEnabled) {
        "Every ${habit.intervalMinutes} min"
    } else {
        habit.reminderTime.ifBlank { habit.frequency }
    }
    return if (habit.intervalReminderEnabled) {
        "$time · ${habit.frequency}"
    } else {
        "$time · ${habit.frequency}"
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    viewModel: HabitViewModel,
    onNavigateToHabits: () -> Unit,
    onNavigateToCreate: () -> Unit,
    onNavigateToDetail: (Int) -> Unit,
    onNavigateToSettings: () -> Unit = {},
    onNavigateToEveningReview: () -> Unit = {}
) {
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val userPhotoPath by viewModel.userPhotoPath.collectAsStateWithLifecycle()

    val firstStepHabitId by viewModel.firstStepHabitIdFlow.collectAsStateWithLifecycle()
    val firstStepDate by viewModel.firstStepDateFlow.collectAsStateWithLifecycle()
    val lastReviewedDate by viewModel.lastReviewedDateFlow.collectAsStateWithLifecycle()

    val effectiveName = if (userName.isBlank()) "Vijay" else userName
    val tokens = LocalRabbitColors.current

    var greetingPrefix by remember { mutableStateOf(getGreetingPrefix()) }
    LaunchedEffect(Unit) {
        while (true) {
            greetingPrefix = getGreetingPrefix()
            delay(60000L)
        }
    }

    var selectedCategoryFilter by remember { mutableStateOf("All") }
    var selectedStatusFilter by remember { mutableStateOf("All") }
    var showFilterSheet by remember { mutableStateOf(false) }

    val categories = remember(habits) {
        listOf("All") + (habits.map { it.category }.distinct().sorted())
    }

    val filteredHabits = habits.filter { habit ->
        val log = logs[habit.id]
        val isCompleted = log?.completed == true

        val matchesCategory = selectedCategoryFilter == "All" || habit.category == selectedCategoryFilter
        val matchesStatus = when (selectedStatusFilter) {
            "Completed" -> isCompleted
            "Pending" -> !isCompleted
            else -> true
        }
        matchesCategory && matchesStatus
    }

    val sortedHabits = filteredHabits

    val doneCount = habits.count { habit ->
        logs[habit.id]?.completed == true
    }
    val progress = if (habits.isEmpty()) 0f else doneCount.toFloat() / habits.size
    val animatedProgressRing by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(500),
        label = "today_ring"
    )

    val dayLabel = SimpleDateFormat("EEEE, MMM d", Locale.US)
        .format(Date())
        .uppercase(Locale.US)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background)
    ) {
        // Greeting + profile avatar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$greetingPrefix,",
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                    color = tokens.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = effectiveName,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 36.sp,
                        lineHeight = 42.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = tokens.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            ProfileAvatar(
                userName = effectiveName,
                userPhotoPath = userPhotoPath,
                size = 56.dp,
                onClick = onNavigateToSettings
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(Spacing.medium))

            // Hook 2: Morning First Step Line
            val firstStepHabit = remember(habits, firstStepHabitId) {
                habits.find { it.id == firstStepHabitId }
            }
            if (firstStepDate == viewModel.today && firstStepHabit != null) {
                val isFirstStepDone = logs[firstStepHabit.id]?.completed == true
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(tokens.noticeContainer)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isFirstStepDone) Icons.Rounded.Check else Icons.Rounded.Star,
                        contentDescription = "First Step",
                        tint = tokens.accent,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isFirstStepDone) "First step done. Great start." else "First step today: ${firstStepHabit.name}",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.noticeContent
                    )
                }
                Spacer(modifier = Modifier.height(Spacing.sectionGap))
            }

            // Top progress card: date + copy on the left, wavy ring on the right.
            PastelCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = 20.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 20.sp,
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = tokens.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (habits.isEmpty()) {
                                "0 of 0 done · Add a habit"
                            } else {
                                "$doneCount of ${habits.size} done · Keep going"
                            },
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                            color = tokens.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(modifier = Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                        WavyProgressRing(
                            progress = animatedProgressRing,
                            trackColor = tokens.ringTrack,
                            progressColor = tokens.accent,
                            strokeWidth = 8.dp,
                            amplitude = 3.dp,
                            trackGap = 7.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 24.sp,
                                    lineHeight = 28.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = tokens.primaryText
                            )
                            Text(
                                text = "$doneCount of ${habits.size} done",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                color = tokens.secondaryText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(Spacing.sectionGap))

            // Hook 1: Evening Review Card (Visible 19:00+)
            val currentHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
            if (currentHour >= 19) {
                val isReviewedToday = lastReviewedDate == viewModel.today
                val firstStepTomorrowHabit = habits.find { it.id == firstStepHabitId }
                val firstStepTomorrowName = if (firstStepDate != viewModel.today) firstStepTomorrowHabit?.name else null

                com.example.rabbittracker.ui.components.EveningReviewCard(
                    isReviewedToday = isReviewedToday,
                    firstStepTomorrowName = firstStepTomorrowName,
                    onOpenReview = onNavigateToEveningReview
                )
                Spacer(modifier = Modifier.height(Spacing.sectionGap))
            }

            // Section label row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PastelSectionLabel(
                    text = "Today's Habits",
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showFilterSheet = true }
                        .padding(vertical = 4.dp)
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onNavigateToHabits() }
                        .padding(start = 10.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "All habits",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.sp
                        ),
                        color = tokens.primaryText
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "All habits",
                        tint = tokens.primaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(Spacing.compact))

            if (sortedHabits.isEmpty()) {
                PastelCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                    Text(
                        text = if (habits.isEmpty()) "No habits yet. Tap Add to begin." else "No habits match this filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.secondaryText
                    )
                }
                Spacer(modifier = Modifier.height(Spacing.groupGap))
            } else {
                sortedHabits.forEach { habit ->
                    val completed = logs[habit.id]?.completed == true
                    HabitRowCard(
                        habit = habit,
                        completed = completed,
                        onToggle = { viewModel.toggleHabit(habit.id) },
                        onDetail = { onNavigateToDetail(habit.id) }
                    )
                    Spacer(modifier = Modifier.height(Spacing.compact))
                }
            }
            Spacer(modifier = Modifier.height(Spacing.sectionGap))
        }
        FloatingBarClearance()
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = tokens.cardSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text(
                    "Filter Habits",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.primaryText
                )
                Spacer(modifier = Modifier.height(16.dp))

                Text("Category", style = MaterialTheme.typography.labelMedium, color = tokens.secondaryText)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        PastelChoiceChip(
                            label = cat,
                            selected = selectedCategoryFilter == cat,
                            onClick = { selectedCategoryFilter = cat }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))

                Text("Status", style = MaterialTheme.typography.labelMedium, color = tokens.secondaryText)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All", "Completed", "Pending").forEach { status ->
                        PastelChoiceChip(
                            label = status,
                            selected = selectedStatusFilter == status,
                            onClick = { selectedStatusFilter = status }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
                Button(
                    onClick = { showFilterSheet = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Text("Apply Filter", fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun HabitRowCard(
    habit: Habit,
    completed: Boolean,
    onToggle: () -> Unit,
    onDetail: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalRabbitColors.current
    var wasCompleted by remember { mutableStateOf(completed) }
    LaunchedEffect(completed) {
        if (!wasCompleted && completed) {
            context.tickVibrate()
        }
        wasCompleted = completed
    }

    PastelCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 16.dp,
        onClick = onDetail
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HabitIconChip(
                iconName = habit.iconName,
                icon = habitIcon(habit.iconName),
                contentDescription = habit.name,
                size = 52.dp,
                iconSize = 26.dp
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.sp
                    ),
                    color = tokens.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = habitTimeLine(habit),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = tokens.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            RoundCheckbox(
                checked = completed,
                onClick = onToggle,
                size = 30.dp
            )
        }
    }
}
