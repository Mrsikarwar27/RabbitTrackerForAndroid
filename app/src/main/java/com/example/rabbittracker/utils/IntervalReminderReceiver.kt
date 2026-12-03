package com.example.rabbittracker.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.rabbittracker.data.UserPreferencesRepository
import com.example.rabbittracker.data.room.AppDatabase
import com.example.rabbittracker.data.room.IntervalOccurrenceEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Receives interval reminder alarms, the "Done" notification action and the
 * 10-minute missed-check alarm. Every fired reminder schedules the next one so
 * only one pending reminder alarm is needed per habit.
 */
class IntervalReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val habitId = intent.getIntExtra(IntervalReminderScheduler.EXTRA_HABIT_ID, -1)
        if (habitId < 0) return
        val scheduledAt = intent.getLongExtra(IntervalReminderScheduler.EXTRA_SCHEDULED_AT, 0L)

        when (action) {
            IntervalReminderScheduler.ACTION_INTERVAL_DONE -> {
                if (scheduledAt <= 0L) return
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        IntervalReminderScheduler.markDone(context, habitId, scheduledAt)
                        val notificationManager =
                            context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                        notificationManager.cancel(IntervalReminderScheduler.notificationId(habitId))
                    } catch (e: Exception) {
                        Log.w("IntervalReminder", "done action failed", e)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            IntervalReminderScheduler.ACTION_INTERVAL_MISSED_CHECK -> {
                if (scheduledAt <= 0L) return
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        IntervalReminderScheduler.markMissed(context, habitId, scheduledAt)
                    } catch (e: Exception) {
                        Log.w("IntervalReminder", "missed check failed", e)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            IntervalReminderScheduler.ACTION_INTERVAL_REMINDER -> {
                if (scheduledAt <= 0L) return
                val habitName = intent.getStringExtra(IntervalReminderScheduler.EXTRA_HABIT_NAME)
                    ?: "Habit Reminder"
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val db = AppDatabase.getDatabase(context)
                        val habit = db.habitDao().getById(habitId)
                        if (habit == null || !habit.intervalReminderEnabled) {
                            IntervalReminderScheduler.cancel(context, habitId)
                            return@launch
                        }

                        val remindersEnabled = try {
                            UserPreferencesRepository(context).remindersEnabledFlow.first()
                        } catch (_: Exception) {
                            true
                        }
                        if (!remindersEnabled) {
                            IntervalReminderScheduler.cancel(context, habitId)
                            return@launch
                        }

                        // The current occurrence is pending until Done or the deadline.
                        db.intervalOccurrenceDao().insertIfAbsent(
                            IntervalOccurrenceEntity(
                                habitId = habitId,
                                scheduledAt = scheduledAt,
                                status = IntervalOccurrenceEntity.STATUS_PENDING
                            )
                        )

                        val dao = db.intervalOccurrenceDao()
                        // The next reminder has arrived, so every earlier unanswered occurrence is missed.
                        dao.markPendingMissedBefore(habitId, scheduledAt - 1)
                        // Repair gaps caused by the phone being off or the process being killed,
                        // and honour the 10-minute grace for the latest occurrence.
                        IntervalReminderScheduler.reconcileMissed(context, habit)

                        IntervalReminderScheduler.showNotification(
                            context,
                            habitId,
                            habit.name.ifBlank { habitName },
                            scheduledAt
                        )
                        IntervalReminderScheduler.scheduleMissedCheck(context, habitId, scheduledAt)
                        IntervalReminderScheduler.scheduleNext(
                            context = context,
                            habit = habit,
                            afterMillis = maxOf(System.currentTimeMillis(), scheduledAt)
                        )
                    } catch (e: Exception) {
                        Log.w("IntervalReminder", "reminder handling failed", e)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
