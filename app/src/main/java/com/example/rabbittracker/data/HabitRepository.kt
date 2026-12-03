package com.example.rabbittracker.data

import com.example.rabbittracker.data.room.AppDatabase
import com.example.rabbittracker.data.room.DayNoteEntity
import com.example.rabbittracker.data.room.HabitEntity
import com.example.rabbittracker.data.room.HabitLogEntity
import com.example.rabbittracker.data.room.IntervalOccurrenceEntity
import kotlinx.coroutines.flow.Flow

class HabitRepository(private val db: AppDatabase) {
    suspend fun getAllHabits(): List<HabitEntity> = db.habitDao().getAll()
    suspend fun getHabitById(id: Int): HabitEntity? = db.habitDao().getById(id)
    suspend fun insertHabit(habit: HabitEntity): Long = db.habitDao().insert(habit)
    suspend fun updateHabit(habit: HabitEntity) = db.habitDao().update(habit)
    suspend fun deleteHabit(habit: HabitEntity) = db.habitDao().delete(habit)
    suspend fun deleteLogsForHabit(habitId: Int) = db.habitLogDao().deleteLogsForHabit(habitId)

    suspend fun getLog(habitId: Int, date: String): HabitLogEntity? =
        db.habitLogDao().getLog(habitId, date)

    suspend fun getLogsForDate(date: String): List<HabitLogEntity> =
        db.habitLogDao().getLogsForDate(date)

    suspend fun getAllLogs(): List<HabitLogEntity> =
        db.habitLogDao().getAllLogs()

    suspend fun saveLog(log: HabitLogEntity) = db.habitLogDao().insert(log)

    suspend fun getDayNote(date: String): DayNoteEntity? = db.dayNoteDao().getNote(date)

    suspend fun saveDayNote(note: DayNoteEntity) = db.dayNoteDao().insert(note)

    suspend fun getIntervalOccurrence(habitId: Int, scheduledAt: Long): IntervalOccurrenceEntity? =
        db.intervalOccurrenceDao().get(habitId, scheduledAt)

    suspend fun getIntervalOccurrences(
        habitId: Int,
        from: Long,
        to: Long
    ): List<IntervalOccurrenceEntity> = db.intervalOccurrenceDao().getForRange(habitId, from, to)

    fun observeIntervalOccurrences(
        habitId: Int,
        from: Long,
        to: Long
    ): Flow<List<IntervalOccurrenceEntity>> =
        db.intervalOccurrenceDao().observeForRange(habitId, from, to)

    suspend fun insertIntervalOccurrenceIfAbsent(record: IntervalOccurrenceEntity) =
        db.intervalOccurrenceDao().insertIfAbsent(record)

    suspend fun upsertIntervalOccurrence(record: IntervalOccurrenceEntity) =
        db.intervalOccurrenceDao().upsert(record)

    suspend fun markIntervalOccurrenceDone(habitId: Int, scheduledAt: Long, respondedAt: Long): Int =
        db.intervalOccurrenceDao().markDoneIfPending(habitId, scheduledAt, respondedAt)

    suspend fun markIntervalOccurrenceMissed(habitId: Int, scheduledAt: Long): Int =
        db.intervalOccurrenceDao().markMissedIfPending(habitId, scheduledAt)

    suspend fun markIntervalOccurrencesMissedBefore(habitId: Int, cutoff: Long): Int =
        db.intervalOccurrenceDao().markPendingMissedBefore(habitId, cutoff)

    suspend fun deleteIntervalOccurrencesForHabit(habitId: Int) =
        db.intervalOccurrenceDao().deleteForHabit(habitId)
}

fun HabitEntity.toHabit(): Habit = Habit(
    id = id,
    name = name,
    category = category,
    frequency = frequency,
    iconName = iconName,
    colorAccent = colorAccent,
    description = description,
    reminderTime = reminderTime,
    reminderEnabled = reminderEnabled,
    intervalReminderEnabled = intervalReminderEnabled,
    intervalStartMinute = intervalStartMinute,
    intervalEndMinute = intervalEndMinute,
    intervalMinutes = intervalMinutes,
    intervalTrackingSince = intervalTrackingSince
)

fun Habit.toEntity(): HabitEntity = HabitEntity(
    id = id,
    name = name,
    category = category,
    frequency = frequency,
    iconName = iconName,
    colorAccent = colorAccent,
    description = description,
    reminderTime = reminderTime,
    reminderEnabled = reminderEnabled,
    intervalReminderEnabled = intervalReminderEnabled,
    intervalStartMinute = intervalStartMinute,
    intervalEndMinute = intervalEndMinute,
    intervalMinutes = intervalMinutes,
    intervalTrackingSince = intervalTrackingSince
)

fun HabitLogEntity.toLog(): HabitLog = HabitLog(
    habitId = habitId,
    date = date,
    completed = completed,
    note = note
)

fun HabitLog.toEntity(): HabitLogEntity = HabitLogEntity(
    habitId = habitId,
    date = date,
    completed = completed,
    note = note
)
