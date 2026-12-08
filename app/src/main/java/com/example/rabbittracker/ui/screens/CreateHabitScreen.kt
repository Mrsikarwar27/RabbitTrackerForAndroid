package com.example.rabbittracker.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTimeFilled
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rabbittracker.ui.HabitViewModel
import com.example.rabbittracker.ui.components.FloatingBarClearance
import com.example.rabbittracker.ui.components.GlassBackButton
import com.example.rabbittracker.ui.components.PastelCard
import com.example.rabbittracker.ui.components.PastelChoiceChip
import com.example.rabbittracker.ui.components.PastelSectionLabel
import com.example.rabbittracker.ui.components.habitAccentNames
import com.example.rabbittracker.ui.components.habitChipColors
import com.example.rabbittracker.ui.components.habitIcon
import com.example.rabbittracker.ui.components.habitIcons
import com.example.rabbittracker.ui.theme.LocalRabbitColors
import com.example.rabbittracker.ui.theme.Spacing
import com.example.rabbittracker.utils.IntervalReminderEngine
import com.example.rabbittracker.utils.NotificationHelper

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateHabitScreen(
    viewModel: HabitViewModel,
    editHabitId: Int? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val existing = remember(habits, editHabitId) {
        editHabitId?.let { id -> habits.find { it.id == id } }
    }

    var name by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Health") }
    var selectedIconIndex by remember { mutableStateOf(0) }
    var selectedAccentIndex by remember { mutableStateOf(0) }
    var selectedFrequency by remember { mutableStateOf("Daily") }
    var reminderTime by remember { mutableStateOf("08:00 AM") }
    var reminderEnabled by remember { mutableStateOf(true) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var prefilled by remember { mutableStateOf(false) }

    var intervalEnabled by remember { mutableStateOf(false) }
    var intervalStartMinute by remember { mutableStateOf(8 * 60) }
    var intervalEndMinute by remember { mutableStateOf(20 * 60) }
    var intervalMinutes by remember { mutableStateOf(15) }
    var showIntervalStartPicker by remember { mutableStateOf(false) }
    var showIntervalEndPicker by remember { mutableStateOf(false) }
    var showCustomIntervalDialog by remember { mutableStateOf(false) }
    var customIntervalText by remember { mutableStateOf("") }

    var whyText by remember { mutableStateOf("") }
    var whyPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var existingPhotoPath by remember { mutableStateOf("") }

    val whyTextFromStore by remember(existing?.id) {
        if (existing != null) viewModel.getWhyTextFlow(existing.id) else kotlinx.coroutines.flow.flowOf("")
    }.collectAsStateWithLifecycle(initialValue = "")

    val whyPhotoPathFromStore by remember(existing?.id) {
        if (existing != null) viewModel.getWhyPhotoPathFlow(existing.id) else kotlinx.coroutines.flow.flowOf("")
    }.collectAsStateWithLifecycle(initialValue = "")

    LaunchedEffect(whyTextFromStore, whyPhotoPathFromStore) {
        if (existing != null) {
            if (whyText.isBlank() && whyTextFromStore.isNotBlank()) whyText = whyTextFromStore
            if (existingPhotoPath.isBlank() && whyPhotoPathFromStore.isNotBlank()) existingPhotoPath = whyPhotoPathFromStore
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            whyPhotoUri = uri
            existingPhotoPath = ""
        }
    }

    LaunchedEffect(existing) {
        val h = existing ?: return@LaunchedEffect
        if (prefilled) return@LaunchedEffect
        prefilled = true
        name = h.name
        selectedCategory = h.category
        selectedFrequency = h.frequency
        reminderTime = h.reminderTime
        reminderEnabled = h.reminderEnabled
        intervalEnabled = h.intervalReminderEnabled
        intervalStartMinute = h.intervalStartMinute
        intervalEndMinute = h.intervalEndMinute
        intervalMinutes = h.intervalMinutes
        selectedIconIndex = habitIcons.indexOf(h.iconName).takeIf { it >= 0 } ?: 0
        selectedAccentIndex = habitAccentNames.indexOf(h.colorAccent).takeIf { it >= 0 } ?: 0
    }

    val canSave = name.isNotBlank()
    val primaryColor = MaterialTheme.colorScheme.primary
    val tokens = LocalRabbitColors.current

    fun save() {
        if (!canSave) return
        val habit = com.example.rabbittracker.data.Habit(
            id = existing?.id ?: 0,
            name = name.trim(),
            category = selectedCategory,
            frequency = selectedFrequency,
            iconName = habitIcons[selectedIconIndex],
            colorAccent = habitAccentNames[selectedAccentIndex],
            description = existing?.description ?: "",
            reminderTime = reminderTime,
            reminderEnabled = reminderEnabled,
            intervalReminderEnabled = intervalEnabled,
            intervalStartMinute = intervalStartMinute,
            intervalEndMinute = intervalEndMinute,
            intervalMinutes = intervalMinutes
        )
        if (existing != null) {
            viewModel.updateHabit(habit)
            viewModel.saveHabitWhy(existing.id, whyText, whyPhotoUri)
        } else {
            viewModel.addHabit(habit, whyText, whyPhotoUri)
        }
        onBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background)
            .imePadding()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screenHorizontal)
            .padding(top = Spacing.screenTop),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassBackButton(onClick = onBack)
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = if (existing != null) "Edit Habit" else "New Habit",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(20.dp))

        // Name
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Habit Name", color = tokens.secondaryText) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = tokens.cardSurface,
                unfocusedContainerColor = tokens.cardSurface,
                focusedBorderColor = tokens.accent,
                unfocusedBorderColor = if (tokens.isDark) tokens.cardBorder else tokens.subtleBorder,
                focusedTextColor = tokens.primaryText,
                unfocusedTextColor = tokens.primaryText,
                cursorColor = tokens.accent
            ),
            shape = MaterialTheme.shapes.medium
        )
        Spacer(modifier = Modifier.height(Spacing.sectionGap))

        PastelSectionLabel(text = "Category")
        Spacer(modifier = Modifier.height(8.dp))
        val categories = listOf("Health", "Fitness", "Mindset", "Work", "Personal")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { cat ->
                PastelChoiceChip(
                    label = cat,
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat }
                )
            }
        }
        Spacer(modifier = Modifier.height(Spacing.sectionGap))

        PastelSectionLabel(text = "Select Icon")
        Spacer(modifier = Modifier.height(8.dp))

        val iconNames = habitIcons
        val icons = habitIcons.map { habitIcon(it) }
        Column {
            for (row in 0 until 4) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    for (col in 0 until 6) {
                        val index = row * 6 + col
                        if (index < icons.size) {
                            val isSelected = index == selectedIconIndex
                            val iconColors = habitChipColors(iconNames[index])
                            Box(
                                modifier = Modifier
                                    .padding(3.dp)
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(iconColors.background)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) tokens.accent else tokens.subtleBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedIconIndex = index },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icons[index],
                                    contentDescription = iconNames[index],
                                    tint = iconColors.content,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(Spacing.sectionGap))

        PastelSectionLabel(text = "Frequency")
        Spacer(modifier = Modifier.height(8.dp))
        val frequencyOptions = listOf("Daily", "Weekly")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            frequencyOptions.forEach { freq ->
                PastelChoiceChip(
                    label = freq,
                    selected = selectedFrequency == freq,
                    onClick = { selectedFrequency = freq },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(modifier = Modifier.height(Spacing.sectionGap))

        // Notifications card
        PastelCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = 0.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.noticeContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Rounded.Notifications, contentDescription = "Bell", tint = tokens.accent, modifier = Modifier.size(21.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Daily Reminder", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.primaryText)
                        Text("Push notification prompt", style = MaterialTheme.typography.bodyMedium, color = tokens.secondaryText)
                    }
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = tokens.onAccent, checkedTrackColor = tokens.accent)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showTimePicker = true },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Reminder Time", style = MaterialTheme.typography.bodyMedium, color = tokens.secondaryText)
                    Spacer(modifier = Modifier.weight(1f))
                    PastelCard(
                        shape = RoundedCornerShape(50),
                        contentPadding = 7.dp
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Icon(imageVector = Icons.Rounded.AccessTimeFilled, contentDescription = "Clock", tint = tokens.accent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(reminderTime, style = MaterialTheme.typography.bodyMedium, color = tokens.primaryText)
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(Spacing.sectionGap))

        // Repeat reminders (interval) card
        PastelCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = 0.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.noticeContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Rounded.Repeat, contentDescription = "Repeat", tint = tokens.accent, modifier = Modifier.size(21.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Repeat reminders", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.primaryText)
                        Text("Remind me several times a day", style = MaterialTheme.typography.bodyMedium, color = tokens.secondaryText)
                    }
                    Switch(
                        checked = intervalEnabled,
                        onCheckedChange = { intervalEnabled = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = tokens.onAccent, checkedTrackColor = tokens.accent)
                    )
                }

                if (intervalEnabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    IntervalTimeRow(
                        label = "Start time",
                        value = IntervalReminderEngine.formatTime(intervalStartMinute),
                        primaryColor = primaryColor
                    ) { showIntervalStartPicker = true }
                    Spacer(modifier = Modifier.height(8.dp))
                    IntervalTimeRow(
                        label = "End time",
                        value = IntervalReminderEngine.formatTime(intervalEndMinute),
                        primaryColor = primaryColor
                    ) { showIntervalEndPicker = true }

                    Spacer(modifier = Modifier.height(Spacing.sectionGap))
                    PastelSectionLabel(text = "Interval")
                    Spacer(modifier = Modifier.height(8.dp))
                    val presets = listOf(15, 30, 45, 60)
                    val isCustom = intervalMinutes !in presets
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { preset ->
                            PastelChoiceChip(
                                label = "$preset min",
                                selected = intervalMinutes == preset,
                                onClick = { intervalMinutes = preset }
                            )
                        }
                        PastelChoiceChip(
                            label = if (isCustom) "Custom (${intervalMinutes} min)" else "Custom",
                            selected = isCustom,
                            onClick = {
                                customIntervalText = intervalMinutes.toString()
                                showCustomIntervalDialog = true
                            }
                        )
                    }

                    if (intervalEndMinute == intervalStartMinute) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Start and end are the same, so the window covers 24 hours.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (intervalEndMinute < intervalStartMinute) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "End time is before start time, so reminders cross midnight.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(Spacing.sectionGap))

        // Your Why (optional) section
        PastelCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = 0.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.noticeContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Rounded.Favorite, contentDescription = "Why", tint = tokens.accent, modifier = Modifier.size(21.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Your Why (optional)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.primaryText)
                        Text("Personal reason or photo to stay motivated", style = MaterialTheme.typography.bodySmall, color = tokens.secondaryText)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = whyText,
                    onValueChange = { if (it.length <= 120) whyText = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("e.g. I want to control my blood pressure (BP) ", color = tokens.secondaryText) },
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = tokens.subtleFill,
                        unfocusedContainerColor = tokens.subtleFill,
                        focusedBorderColor = tokens.accent,
                        unfocusedBorderColor = if (tokens.isDark) tokens.cardBorder else tokens.subtleBorder,
                        focusedTextColor = tokens.primaryText,
                        unfocusedTextColor = tokens.primaryText,
                        cursorColor = tokens.accent
                    ),
                    supportingText = {
                        Text(
                            "${whyText.length}/120",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.secondaryText,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = androidx.compose.ui.text.style.TextAlign.End
                        )
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))

                val photoBitmap = remember(whyPhotoUri, existingPhotoPath) {
                    when {
                        whyPhotoUri != null -> {
                            try {
                                val stream = context.contentResolver.openInputStream(whyPhotoUri!!)
                                val b = android.graphics.BitmapFactory.decodeStream(stream)
                                stream?.close()
                                b
                            } catch (_: Exception) { null }
                        }
                        existingPhotoPath.isNotBlank() -> {
                            try {
                                val file = java.io.File(existingPhotoPath)
                                if (file.exists()) android.graphics.BitmapFactory.decodeFile(file.absolutePath) else null
                            } catch (_: Exception) { null }
                        }
                        else -> null
                    }
                }

                if (photoBitmap != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(MaterialTheme.shapes.small)
                    ) {
                        Image(
                            bitmap = photoBitmap.asImageBitmap(),
                            contentDescription = "Why photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        IconButton(
                            onClick = {
                                whyPhotoUri = null
                                if (existing != null && existingPhotoPath.isNotBlank()) {
                                    viewModel.removeHabitWhyPhoto(existing.id)
                                }
                                existingPhotoPath = ""
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f), CircleShape)
                        ) {
                            Icon(imageVector = Icons.Rounded.Close, contentDescription = "Remove photo", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.AddAPhoto, contentDescription = "Add photo", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Add Photo")
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        // Save button
        Button(
            onClick = { save() },
            enabled = canSave,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = MaterialTheme.shapes.medium
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Icon(imageVector = Icons.Rounded.CheckCircle, contentDescription = "Save", modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Habit")
            }
        }
        if (existing != null) {
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = { showDeleteDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Delete Habit", color = MaterialTheme.colorScheme.error)
            }
        }
        FloatingBarClearance()
    }

    if (showDeleteDialog && existing != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete habit?") },
            text = {
                Text("Delete '${existing.name}'? Its history and streak data will be permanently deleted and its reminder cancelled. This cannot be undone.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteHabit(existing)
                        onBack()
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showTimePicker) {
        val initialMins = NotificationHelper.parseReminderTime(reminderTime)
        val timePickerState = rememberTimePickerState(
            initialHour = initialMins.first,
            initialMinute = initialMins.second,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Reminder Time") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(onClick = {
                    val cal = java.util.Calendar.getInstance().apply {
                        set(java.util.Calendar.HOUR_OF_DAY, timePickerState.hour)
                        set(java.util.Calendar.MINUTE, timePickerState.minute)
                    }
                    reminderTime = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.US).format(cal.time)
                    showTimePicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showIntervalStartPicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = intervalStartMinute / 60,
            initialMinute = intervalStartMinute % 60,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showIntervalStartPicker = false },
            title = { Text("Select Start Time") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(onClick = {
                    intervalStartMinute = timePickerState.hour * 60 + timePickerState.minute
                    showIntervalStartPicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showIntervalStartPicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showIntervalEndPicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = intervalEndMinute / 60,
            initialMinute = intervalEndMinute % 60,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showIntervalEndPicker = false },
            title = { Text("Select End Time") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(onClick = {
                    intervalEndMinute = timePickerState.hour * 60 + timePickerState.minute
                    showIntervalEndPicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showIntervalEndPicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showCustomIntervalDialog) {
        val customValue = customIntervalText.toIntOrNull()
        val isValid = customValue != null && customValue in 1..1440
        AlertDialog(
            onDismissRequest = { showCustomIntervalDialog = false },
            title = { Text("Custom interval") },
            text = {
                Column {
                    OutlinedTextField(
                        value = customIntervalText,
                        onValueChange = { input ->
                            if (input.length <= 4 && input.all { it.isDigit() }) {
                                customIntervalText = input
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Minutes") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = customIntervalText.isNotEmpty() && !isValid,
                        supportingText = {
                            Text(
                                if (customIntervalText.isNotEmpty() && !isValid) {
                                    "Enter a value between 1 and 1440"
                                } else {
                                    "1 to 1440 minutes"
                                }
                            )
                        },
                        shape = MaterialTheme.shapes.medium
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = isValid,
                    onClick = {
                        intervalMinutes = customValue ?: intervalMinutes
                        showCustomIntervalDialog = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomIntervalDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun IntervalTimeRow(
    label: String,
    value: String,
    primaryColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    val tokens = LocalRabbitColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = tokens.secondaryText)
        Spacer(modifier = Modifier.weight(1f))
        PastelCard(
            shape = RoundedCornerShape(50),
            contentPadding = 7.dp
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp)) {
                Icon(imageVector = Icons.Rounded.AccessTimeFilled, contentDescription = "Clock", tint = primaryColor, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(value, style = MaterialTheme.typography.bodyMedium, color = tokens.primaryText)
            }
        }
    }
}
