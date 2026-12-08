package com.example.rabbittracker.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NaturePeople
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.rabbittracker.ui.components.RoundCheckbox
import com.example.rabbittracker.ui.components.TopBar
import com.example.rabbittracker.ui.components.habitIcon
import com.example.rabbittracker.ui.theme.LocalRabbitColors
import com.example.rabbittracker.ui.theme.Spacing
import com.example.rabbittracker.utils.tickVibrate

private fun habitFrequencyLine(habit: Habit): String {
    val time = if (habit.intervalReminderEnabled) {
        "Every ${habit.intervalMinutes} min"
    } else {
        habit.reminderTime.ifBlank { habit.frequency }
    }
    return "$time · ${habit.frequency}"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsScreen(
    viewModel: HabitViewModel,
    onNavigateToCreate: () -> Unit,
    onNavigateToDetail: (Int) -> Unit,
    onNavigateToSettings: () -> Unit = {}
) {
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val userPhotoPath by viewModel.userPhotoPath.collectAsStateWithLifecycle()
    val tokens = LocalRabbitColors.current

    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val toggleSelection: (Int) -> Unit = { id ->
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    BackHandler(enabled = selectionMode) {
        selectionMode = false
        selectedIds = emptySet()
    }

    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }

    val categories = remember(habits) {
        listOf("All") + (habits.map { it.category }.distinct().sorted())
    }
    if (selectedFilter !in categories) selectedFilter = "All"

    val filtered = habits.filter { habit ->
        val matchesQuery = query.isBlank() || habit.name.contains(query, ignoreCase = true)
        val matchesFilter = selectedFilter == "All" || habit.category == selectedFilter
        matchesQuery && matchesFilter
    }

    val sortedHabits = filtered

    val doneCount = habits.count { habit ->
        logs[habit.id]?.completed == true
    }
    val momentum = if (habits.isEmpty()) 0f else doneCount.toFloat() / habits.size
    val animatedMomentum by animateFloatAsState(
        targetValue = momentum,
        animationSpec = tween(500),
        label = "momentum"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background)
            .imePadding()
    ) {
        if (selectionMode) {
            SelectionTopBar(
                selectedCount = selectedIds.size,
                onClose = {
                    selectionMode = false
                    selectedIds = emptySet()
                },
                onDelete = { showDeleteDialog = true },
                deleteEnabled = selectedIds.isNotEmpty()
            )
        } else {
            TopBar(
                title = "Habits",
                userName = userName,
                userPhotoPath = userPhotoPath,
                onProfileClick = onNavigateToSettings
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

            val searchShape = RoundedCornerShape(24.dp)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (!tokens.isDark) {
                            Modifier.shadow(
                                elevation = 9.dp,
                                shape = searchShape,
                                ambientColor = tokens.cardShadow,
                                spotColor = tokens.cardShadow
                            )
                        } else {
                            Modifier
                        }
                    ),
                placeholder = { Text("Search habits...", color = tokens.secondaryText) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = tokens.secondaryText
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = tokens.cardSurface,
                    unfocusedContainerColor = tokens.cardSurface,
                    focusedBorderColor = if (tokens.isDark) tokens.cardBorder else androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedBorderColor = if (tokens.isDark) tokens.cardBorder else androidx.compose.ui.graphics.Color.Transparent,
                    focusedTextColor = tokens.primaryText,
                    unfocusedTextColor = tokens.primaryText,
                    cursorColor = tokens.accent
                ),
                shape = searchShape,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(Spacing.groupGap))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val isSelected = selectedFilter == cat
                    PastelChoiceChip(
                        label = cat,
                        selected = isSelected,
                        onClick = { selectedFilter = cat },
                        trailing = if (cat == "All") {
                            {
                                Text(
                                    text = "${habits.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) tokens.onAccent.copy(alpha = 0.85f) else tokens.secondaryText
                                )
                            }
                        } else {
                            null
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(Spacing.sectionGap))

            // Momentum card
            PastelCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.noticeContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NaturePeople,
                            contentDescription = "Leaf",
                            tint = tokens.accent,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Daily Momentum",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.primaryText
                        )
                        Text(
                            "$doneCount of ${habits.size} habits completed",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(modifier = Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 5.dp.toPx()
                            val ringSize = size.minDimension - stroke * 2
                            drawArc(
                                color = tokens.ringTrack,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = androidx.compose.ui.geometry.Offset(stroke, stroke),
                                size = androidx.compose.ui.geometry.Size(ringSize, ringSize),
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = tokens.accent,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedMomentum,
                                useCenter = false,
                                topLeft = androidx.compose.ui.geometry.Offset(stroke, stroke),
                                size = androidx.compose.ui.geometry.Size(ringSize, ringSize),
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(Spacing.sectionGap))

            PastelSectionLabel(text = "Your habits")
            Spacer(modifier = Modifier.height(Spacing.compact))

            sortedHabits.forEach { habit ->
                HabitDetailRow(
                    habit = habit,
                    completed = logs[habit.id]?.completed == true,
                    selectionMode = selectionMode,
                    selected = habit.id in selectedIds,
                    onToggleDone = {
                        if (selectionMode) toggleSelection(habit.id) else viewModel.toggleHabit(habit.id)
                    },
                    onToggleSelected = { toggleSelection(habit.id) },
                    onClick = {
                        if (selectionMode) toggleSelection(habit.id) else onNavigateToDetail(habit.id)
                    },
                    onLongClick = {
                        if (selectionMode) {
                            toggleSelection(habit.id)
                        } else {
                            selectionMode = true
                            selectedIds = setOf(habit.id)
                        }
                    }
                )
                Spacer(modifier = Modifier.height(Spacing.compact))
            }
            Spacer(modifier = Modifier.height(Spacing.sectionGap))
        }
        FloatingBarClearance()
        }
    }

    if (showDeleteDialog) {
        val count = selectedIds.size
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = tokens.cardSurface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(if (count == 1) "Delete 1 habit?" else "Delete $count habits?", color = tokens.primaryText)
            },
            text = { Text("This cannot be undone.", color = tokens.secondaryText) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        val toDelete = habits.filter { it.id in selectedIds }
                        selectionMode = false
                        selectedIds = emptySet()
                        viewModel.deleteHabits(toDelete)
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = tokens.secondaryText)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionTopBar(
    selectedCount: Int,
    onClose: () -> Unit,
    onDelete: () -> Unit,
    deleteEnabled: Boolean
) {
    val tokens = LocalRabbitColors.current
    TopAppBar(
        windowInsets = WindowInsets.statusBars,
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Exit selection mode",
                    tint = tokens.primaryText
                )
            }
        },
        title = {
            Text(
                text = if (selectedCount == 1) "1 selected" else "$selectedCount selected",
                style = MaterialTheme.typography.titleLarge,
                color = tokens.primaryText
            )
        },
        actions = {
            TextButton(onClick = onDelete, enabled = deleteEnabled) {
                Text(
                    text = "Delete",
                    color = if (deleteEnabled) MaterialTheme.colorScheme.error else tokens.secondaryText
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = tokens.background,
            titleContentColor = tokens.primaryText,
            navigationIconContentColor = tokens.primaryText,
            actionIconContentColor = tokens.primaryText
        )
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HabitDetailRow(
    habit: Habit,
    completed: Boolean,
    selectionMode: Boolean,
    selected: Boolean,
    onToggleDone: () -> Unit,
    onToggleSelected: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit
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
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentPadding = 16.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode) {
                RoundCheckbox(
                    checked = selected,
                    onClick = onToggleSelected,
                    size = 26.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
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
                    text = habitFrequencyLine(habit),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = tokens.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            RoundCheckbox(
                checked = completed,
                onClick = onToggleDone,
                size = 30.dp
            )
        }
    }
}
