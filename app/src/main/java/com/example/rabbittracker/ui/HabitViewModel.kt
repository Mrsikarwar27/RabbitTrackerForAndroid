package com.example.rabbittracker.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.rabbittracker.data.Habit
import com.example.rabbittracker.data.HabitLog
import com.example.rabbittracker.data.HabitRepository
import com.example.rabbittracker.data.UserPreferencesRepository
import com.example.rabbittracker.data.room.AppDatabase
import com.example.rabbittracker.data.room.DayNoteEntity
import com.example.rabbittracker.data.toEntity
import com.example.rabbittracker.data.toHabit
import com.example.rabbittracker.data.toLog
import com.example.rabbittracker.utils.NotificationHelper
import com.example.rabbittracker.utils.IntervalReminderEngine
import com.example.rabbittracker.utils.IntervalReminderScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class IntervalTally(
    val done: Int = 0,
    val missed: Int = 0
)

class HabitViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = HabitRepository(AppDatabase.getDatabase(app))
    private val prefsRepo = UserPreferencesRepository(app)

    val today: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    val onboardingCompleted: StateFlow<Boolean?> = prefsRepo.onboardingCompletedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val userName: StateFlow<String> = prefsRepo.userNameFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val userPhotoPath: StateFlow<String> = prefsRepo.userPhotoPathFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val remindersEnabled: StateFlow<Boolean> = prefsRepo.remindersEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val reminderTime: StateFlow<String> = prefsRepo.reminderTimeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "08:00 AM")

    val themeMode: StateFlow<String> = prefsRepo.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "system")

    val accentColor: StateFlow<String> = prefsRepo.accentColorFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Carrot")

    val notificationSound: StateFlow<String> = prefsRepo.notificationSoundFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "default")

    private val _habits = MutableStateFlow<List<Habit>>(emptyList())
    val habits: StateFlow<List<Habit>> = _habits.asStateFlow()

    private val _logs = MutableStateFlow<Map<Int, HabitLog>>(emptyMap())
    val logs: StateFlow<Map<Int, HabitLog>> = _logs.asStateFlow()

    private val _dayNote = MutableStateFlow("")
    val dayNote: StateFlow<String> = _dayNote.asStateFlow()

    private val _dateLogs = MutableStateFlow<Pair<String, Map<Int, HabitLog>>>("" to emptyMap())
    val dateLogs: StateFlow<Pair<String, Map<Int, HabitLog>>> = _dateLogs.asStateFlow()

    private val _recentLogs = MutableStateFlow<Map<String, Map<Int, HabitLog>>>(emptyMap())
    val recentLogs: StateFlow<Map<String, Map<Int, HabitLog>>> = _recentLogs.asStateFlow()

    private val _allLogs = MutableStateFlow<List<HabitLog>>(emptyList())
    val allLogs: StateFlow<List<HabitLog>> = _allLogs.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private val _totalCompletions = MutableStateFlow(0)
    val totalCompletions: StateFlow<Int> = _totalCompletions.asStateFlow()

    init {
        viewModelScope.launch {
            logs.collect {
                try {
                    val db = AppDatabase.getDatabase(getApplication())
                    val cursor = db.openHelper.readableDatabase.query(
                        androidx.sqlite.db.SimpleSQLiteQuery("SELECT COUNT(*) FROM habit_logs WHERE completed = 1")
                    )
                    if (cursor.moveToFirst()) {
                        _totalCompletions.value = cursor.getInt(0)
                    }
                    cursor.close()
                } catch (_: Exception) {}
            }
        }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setRemindersEnabled(enabled)
            val context = getApplication<Application>()
            if (enabled) {
                rescheduleAllReminders()
                rescheduleIntervalReminders()
            } else {
                for (habit in _habits.value) {
                    NotificationHelper.cancelHabitAlarm(context, habit.id)
                    IntervalReminderScheduler.cancel(context, habit.id)
                }
                NotificationHelper.cancelHabitAlarm(context, 900001)
            }
        }
    }

    fun setReminderTime(time: String) {
        viewModelScope.launch {
            prefsRepo.setReminderTime(time)
            val context = getApplication<Application>()
            if (remindersEnabled.value) {
                val (hour, minute) = NotificationHelper.parseReminderTime(time)
                NotificationHelper.scheduleHabitAlarm(
                    context,
                    900001,
                    "Rabbit Habit Tracker",
                    hour,
                    minute
                )
            } else {
                NotificationHelper.cancelHabitAlarm(context, 900001)
            }
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
        }
    }

    fun setAccentColor(color: String) {
        viewModelScope.launch {
            prefsRepo.setAccentColor(color)
        }
    }

    fun setNotificationSound(resourceName: String) {
        viewModelScope.launch {
            prefsRepo.setNotificationSound(resourceName)
        }
    }

    fun rescheduleAllReminders() {
        val context = getApplication<Application>()
        if (!remindersEnabled.value) return
        for (habit in _habits.value) {
            if (habit.reminderEnabled) {
                val (hour, minute) = NotificationHelper.parseReminderTime(habit.reminderTime)
                NotificationHelper.scheduleHabitAlarm(
                    context,
                    habit.id,
                    habit.name,
                    hour,
                    minute
                )
            } else {
                NotificationHelper.cancelHabitAlarm(context, habit.id)
            }
        }
        val (gHour, gMinute) = NotificationHelper.parseReminderTime(reminderTime.value)
        NotificationHelper.scheduleHabitAlarm(
            context,
            900001,
            "Rabbit Habit Tracker",
            gHour,
            gMinute
        )
    }

    fun setOnboardingCompleted(completed: Boolean) {
        viewModelScope.launch {
            prefsRepo.setOnboardingCompleted(completed)
        }
    }

    fun saveProfile(name: String, photoUri: android.net.Uri?, context: android.content.Context) {
        viewModelScope.launch {
            prefsRepo.setUserName(name.trim())
            if (photoUri != null) {
                try {
                    val file = java.io.File(context.filesDir, "profile.jpg")
                    context.contentResolver.openInputStream(photoUri)?.use { input ->
                        file.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    prefsRepo.setUserPhotoPath(file.absolutePath)
                } catch (_: Exception) {}
            }
        }
    }

    fun setUserName(name: String) {
        viewModelScope.launch {
            prefsRepo.setUserName(name.trim())
        }
    }

    /** Mirrors the onboarding profile (stored in rabbit_prefs) into the app preferences. */
    fun setProfile(name: String, photoPath: String?) {
        viewModelScope.launch {
            prefsRepo.setUserName(name.trim())
            if (!photoPath.isNullOrBlank()) {
                prefsRepo.setUserPhotoPath(photoPath)
            }
        }
    }

    fun saveProfilePhoto(context: android.content.Context, photoUri: android.net.Uri) {
        saveProfile(userName.value, photoUri, context)
    }

    fun removeProfilePhoto(context: android.content.Context) {
        viewModelScope.launch {
            try {
                listOf("profile_photo.jpg", "profile.jpg").forEach { fileName ->
                    val file = java.io.File(context.filesDir, fileName)
                    if (file.exists()) file.delete()
                }
            } catch (_: Exception) {}
            com.example.rabbittracker.ui.components.ProfileStore.notifyPhotoChanged()
            prefsRepo.setUserPhotoPath("")
        }
    }

    fun testNotification(context: android.content.Context) {
        NotificationHelper.showReminderNotification(
            context,
            "Rabbit Tracker Reminder",
            "Time to check your habits and maintain your streak!"
        )
    }

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _habits.value = repo.getAllHabits().map { it.toHabit() }
            _logs.value = repo.getLogsForDate(today).associate { it.habitId to it.toLog() }
            _dayNote.value = repo.getDayNote(today)?.text ?: ""
            _loaded.value = true
            rescheduleAllReminders()
            rescheduleIntervalReminders()
        }
    }

    private suspend fun rescheduleIntervalReminders() {
        val context = getApplication<Application>()
        val enabled = remindersEnabled.value
        for (habit in _habits.value) {
            val entity = habit.toEntity()
            if (enabled && habit.intervalReminderEnabled) {
                IntervalReminderScheduler.reconcileMissed(context, entity)
                IntervalReminderScheduler.scheduleNext(context, entity)
            } else {
                IntervalReminderScheduler.cancel(context, habit.id)
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeIntervalTally(habitId: Int): Flow<IntervalTally> {
        val ticker = flow {
            while (true) {
                emit(System.currentTimeMillis())
                delay(15_000L)
            }
        }
        return ticker
            .map {
                val now = System.currentTimeMillis()
                IntervalReminderEngine.dayStartMillis(now) to
                    IntervalReminderEngine.nextDayStartMillis(now)
            }
            .distinctUntilChanged()
            .flatMapLatest { (from, to) ->
                repo.observeIntervalOccurrences(habitId, from, to).map { records ->
                    IntervalTally(
                        done = records.count { it.status == "done" },
                        missed = records.count { it.status == "missed" }
                    )
                }
            }
    }

    fun loadLogsFor(date: String) {
        viewModelScope.launch {
            _dateLogs.value = date to repo.getLogsForDate(date).associate { it.habitId to it.toLog() }
        }
    }

    fun loadRecentLogs(days: Int = 7) {
        viewModelScope.launch {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = java.util.Calendar.getInstance()
            val map = mutableMapOf<String, Map<Int, HabitLog>>()
            for (i in 0 until days) {
                val key = fmt.format(cal.time)
                map[key] = repo.getLogsForDate(key).associate { it.habitId to it.toLog() }
                cal.add(java.util.Calendar.DAY_OF_MONTH, -1)
            }
            _recentLogs.value = map
        }
    }

    fun loadAllLogs() {
        viewModelScope.launch {
            _allLogs.value = repo.getAllLogs().map { it.toLog() }
        }
    }

    fun addHabit(
        habit: Habit,
        whyText: String = "",
        whyPhotoUri: android.net.Uri? = null
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val entity = habit.toEntity().copy(
                intervalTrackingSince = if (habit.intervalReminderEnabled) now else 0L
            )
            val rowId = repo.insertHabit(entity)
            val newId = rowId.toInt()
            if (newId > 0 && (whyText.isNotBlank() || whyPhotoUri != null)) {
                habitWhyStore.saveWhyText(newId, whyText)
                if (whyPhotoUri != null) {
                    habitWhyStore.saveWhyPhoto(newId, whyPhotoUri)
                }
            }
            refresh()
            val context = getApplication<Application>()
            if (remindersEnabled.value && habit.reminderEnabled && newId > 0) {
                val (hour, minute) = NotificationHelper.parseReminderTime(habit.reminderTime)
                NotificationHelper.scheduleHabitAlarm(
                    context,
                    newId,
                    habit.name,
                    hour,
                    minute
                )
            } else if (newId > 0) {
                NotificationHelper.cancelHabitAlarm(context, newId)
            }
        }
    }

    fun updateHabit(habit: Habit) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val now = System.currentTimeMillis()
            val current = repo.getHabitById(habit.id)
            val windowChanged = current == null ||
                current.intervalStartMinute != habit.intervalStartMinute ||
                current.intervalEndMinute != habit.intervalEndMinute ||
                current.intervalMinutes != habit.intervalMinutes
            val trackingSince = when {
                !habit.intervalReminderEnabled -> current?.intervalTrackingSince ?: 0L
                current?.intervalReminderEnabled != true || windowChanged -> now
                else -> current.intervalTrackingSince
            }
            val entity = habit.toEntity().copy(intervalTrackingSince = trackingSince)
            repo.updateHabit(entity)
            refresh()
            if (remindersEnabled.value && habit.reminderEnabled) {
                val (hour, minute) = NotificationHelper.parseReminderTime(habit.reminderTime)
                NotificationHelper.scheduleHabitAlarm(
                    context,
                    habit.id,
                    habit.name,
                    hour,
                    minute
                )
            } else {
                NotificationHelper.cancelHabitAlarm(context, habit.id)
            }
        }
    }

    private val habitWhyStore by lazy { com.example.rabbittracker.data.HabitWhyStore(getApplication()) }

    fun getWhyTextFlow(habitId: Int): kotlinx.coroutines.flow.Flow<String> = habitWhyStore.getWhyTextFlow(habitId)
    fun getWhyPhotoPathFlow(habitId: Int): kotlinx.coroutines.flow.Flow<String> = habitWhyStore.getWhyPhotoPathFlow(habitId)

    fun saveHabitWhy(habitId: Int, text: String, photoUri: android.net.Uri?) {
        viewModelScope.launch {
            habitWhyStore.saveWhyText(habitId, text)
            if (photoUri != null) {
                habitWhyStore.saveWhyPhoto(habitId, photoUri)
            }
        }
    }

    fun removeHabitWhyPhoto(habitId: Int) {
        viewModelScope.launch {
            habitWhyStore.deleteWhyPhoto(habitId)
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            deleteHabitInternal(habit)
            refresh()
        }
    }

    /** Deletes all [habits] in one batch, reusing the single-habit delete logic. */
    fun deleteHabits(habits: List<Habit>) {
        if (habits.isEmpty()) return
        viewModelScope.launch {
            habits.forEach { deleteHabitInternal(it) }
            refresh()
        }
    }

    private suspend fun deleteHabitInternal(habit: Habit) {
        val context = getApplication<Application>()
        NotificationHelper.cancelHabitAlarm(context, habit.id)
        com.example.rabbittracker.utils.IntervalReminderScheduler.cancel(context, habit.id)
        habitWhyStore.deleteWhy(habit.id)
        repo.deleteIntervalOccurrencesForHabit(habit.id)
        repo.deleteLogsForHabit(habit.id)
        repo.deleteHabit(habit.toEntity())
    }

    private val routinesStore by lazy { com.example.rabbittracker.data.RoutinesStore(getApplication()) }

    val routines: StateFlow<List<com.example.rabbittracker.data.Routine>> = routinesStore.routinesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveRoutine(routine: com.example.rabbittracker.data.Routine) {
        viewModelScope.launch {
            routinesStore.saveRoutine(routine)
        }
    }

    fun deleteRoutine(routineId: String) {
        viewModelScope.launch {
            routinesStore.deleteRoutine(routineId)
        }
    }

    private val adaptiveStore by lazy { com.example.rabbittracker.data.AdaptiveReminderStore(getApplication()) }
    private val eveningReviewStore by lazy { com.example.rabbittracker.data.EveningReviewStore(getApplication()) }

    val firstStepHabitIdFlow: StateFlow<Int> = eveningReviewStore.firstStepHabitIdFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), -1)

    val firstStepDateFlow: StateFlow<String> = eveningReviewStore.firstStepDateFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val lastReviewedDateFlow: StateFlow<String> = eveningReviewStore.lastReviewedDateFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    fun saveEveningReview(firstStepHabitId: Int, tomorrowDate: String, todayDate: String) {
        viewModelScope.launch {
            eveningReviewStore.saveReview(firstStepHabitId, tomorrowDate, todayDate)
        }
    }

    fun dismissAdaptiveSuggestion(habitId: Int) {
        viewModelScope.launch {
            adaptiveStore.dismissSuggestion(habitId)
        }
    }

    fun getAdaptiveSuggestionFlow(habit: Habit): kotlinx.coroutines.flow.Flow<com.example.rabbittracker.utils.AdaptiveSuggestion?> {
        return kotlinx.coroutines.flow.combine(
            adaptiveStore.getCompletionTimesFlow(habit.id),
            adaptiveStore.getDismissalTimestampFlow(habit.id),
            remindersEnabled
        ) { times, dismissedMillis, globalReminders ->
            com.example.rabbittracker.utils.AdaptiveReminderEngine.evaluateSuggestion(
                habit = habit,
                globalRemindersEnabled = globalReminders,
                completionTimes = times,
                lastDismissedMillis = dismissedMillis
            )
        }
    }

    fun applyAdaptiveSuggestion(habit: Habit, suggestedTime: String) {
        viewModelScope.launch {
            adaptiveStore.clearSuggestionData(habit.id)
            updateHabit(habit.copy(reminderTime = suggestedTime))
        }
    }

    fun toggleHabit(habitId: Int) {
        viewModelScope.launch {
            val current = repo.getLog(habitId, today)
            val completed = !(current?.completed ?: false)
            if (completed) {
                adaptiveStore.recordCompletion(habitId)
            }
            repo.saveLog(
                com.example.rabbittracker.data.room.HabitLogEntity(
                    habitId = habitId,
                    date = today,
                    completed = completed,
                    note = current?.note ?: ""
                )
            )
            refresh()
        }
    }

    fun saveDayNote(text: String) {
        viewModelScope.launch {
            repo.saveDayNote(DayNoteEntity(date = today, text = text))
            _dayNote.value = text
        }
    }

    fun habitById(id: Int): Habit? = _habits.value.find { it.id == id }

    fun logFor(habitId: Int): HabitLog? = _logs.value[habitId]
}
