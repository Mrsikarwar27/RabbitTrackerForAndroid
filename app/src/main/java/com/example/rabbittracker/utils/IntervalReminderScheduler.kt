package com.example.rabbittracker.utils

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.rabbittracker.MainActivity
import com.example.rabbittracker.R
import com.example.rabbittracker.data.room.AppDatabase
import com.example.rabbittracker.data.room.HabitEntity
import com.example.rabbittracker.data.room.IntervalOccurrenceEntity

/**
 * Schedules interval reminders with AlarmManager and keeps the per-occurrence
 * done/missed records up to date.
 *
 * Design: only one pending "next reminder" alarm exists per habit. When it fires,
 * [IntervalReminderReceiver] records the occurrence, posts the notification and
 * schedules the next one. A separate short-lived deadline alarm marks an occurrence
 * missed after 10 minutes if the next reminder is further away.
 */
object IntervalReminderScheduler {

    const val ACTION_INTERVAL_REMINDER = "com.example.rabbittracker.ACTION_INTERVAL_REMINDER"
    const val ACTION_INTERVAL_DONE = "com.example.rabbittracker.ACTION_INTERVAL_DONE"
    const val ACTION_INTERVAL_MISSED_CHECK = "com.example.rabbittracker.ACTION_INTERVAL_MISSED_CHECK"

    const val EXTRA_HABIT_ID = "interval_habit_id"
    const val EXTRA_HABIT_NAME = "interval_habit_name"
    const val EXTRA_SCHEDULED_AT = "interval_scheduled_at"

    const val GRACE_MILLIS = 10 * 60 * 1000L
    private const val NOTIFICATION_ID_BASE = 300000
    private const val REQUEST_DEADLINE_OFFSET = 600000
    private const val REQUEST_DONE_OFFSET = 700000
    private const val REQUEST_CONTENT_OFFSET = 800000

    fun notificationId(habitId: Int): Int = NOTIFICATION_ID_BASE + habitId

    fun configOf(habit: HabitEntity): IntervalReminderEngine.Config =
        IntervalReminderEngine.Config(
            startMinute = habit.intervalStartMinute,
            endMinute = habit.intervalEndMinute,
            intervalMinutes = habit.intervalMinutes
        )

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return try {
            alarmManager.canScheduleExactAlarms()
        } catch (_: Exception) {
            false
        }
    }

    /** Schedules the first reminder strictly after [afterMillis]. Returns that time or null. */
    fun scheduleNext(
        context: Context,
        habit: HabitEntity,
        afterMillis: Long = System.currentTimeMillis()
    ): Long? {
        if (!habit.intervalReminderEnabled || habit.intervalMinutes <= 0) return null
        val next = IntervalReminderEngine.nextOccurrenceAfter(afterMillis, configOf(habit)) ?: return null
        scheduleReminder(context, habit.id, habit.name, next)
        return next
    }

    fun scheduleReminder(context: Context, habitId: Int, habitName: String, scheduledAt: Long) {
        val intent = Intent(context, IntervalReminderReceiver::class.java).apply {
            action = ACTION_INTERVAL_REMINDER
            putExtra(EXTRA_HABIT_ID, habitId)
            putExtra(EXTRA_HABIT_NAME, habitName)
            putExtra(EXTRA_SCHEDULED_AT, scheduledAt)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            habitId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarm(context, scheduledAt, pendingIntent)
    }

    fun scheduleMissedCheck(context: Context, habitId: Int, scheduledAt: Long) {
        val triggerAt = scheduledAt + GRACE_MILLIS
        if (triggerAt <= System.currentTimeMillis()) return
        val intent = Intent(context, IntervalReminderReceiver::class.java).apply {
            action = ACTION_INTERVAL_MISSED_CHECK
            putExtra(EXTRA_HABIT_ID, habitId)
            putExtra(EXTRA_SCHEDULED_AT, scheduledAt)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_DEADLINE_OFFSET + habitId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarm(context, triggerAt, pendingIntent)
    }

    fun cancel(context: Context, habitId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            alarmManager.cancel(reminderPendingIntent(context, habitId))
            alarmManager.cancel(deadlinePendingIntent(context, habitId))
        } catch (e: Exception) {
            Log.w("IntervalReminder", "cancel failed", e)
        }
        reminderPendingIntent(context, habitId).cancel()
        deadlinePendingIntent(context, habitId).cancel()
        try {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.cancel(notificationId(habitId))
        } catch (_: Exception) {
        }
    }

    @SuppressLint("MissingPermission")
    fun showNotification(
        context: Context,
        habitId: Int,
        habitName: String,
        scheduledAt: Long
    ) {
        val channelId = NotificationHelper.createChannel(
            context,
            NotificationHelper.selectedSoundResourceName(context)
        )

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_CONTENT_OFFSET + habitId,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val doneIntent = Intent(context, IntervalReminderReceiver::class.java).apply {
            action = ACTION_INTERVAL_DONE
            putExtra(EXTRA_HABIT_ID, habitId)
            putExtra(EXTRA_SCHEDULED_AT, scheduledAt)
        }
        val donePendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_DONE_OFFSET + habitId,
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(habitName)
            .setContentText("Time for your next check-in. Tap Done when complete.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Time for your next check-in. Tap Done when complete.")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(
                NotificationCompat.Action.Builder(
                    R.drawable.ic_notification,
                    "Done",
                    donePendingIntent
                ).build()
            )

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(notificationId(habitId), builder.build())
    }

    /**
     * Records Done for the exact occurrence the notification belongs to. A Done tap must win
     * even when the occurrence was already auto-marked missed, otherwise tapping Done on a
     * notification that outlived the 10-minute grace window would silently be lost.
     */
    suspend fun markDone(
        context: Context,
        habitId: Int,
        scheduledAt: Long,
        respondedAt: Long = System.currentTimeMillis()
    ) {
        val dao = AppDatabase.getDatabase(context).intervalOccurrenceDao()
        val updated = dao.markDoneIfPending(habitId, scheduledAt, respondedAt)
        if (updated == 0) {
            // No stored row yet (or it was inserted concurrently): writing Done for the same
            // habitId/scheduledAt key ensures the tally sees it and later missed checks skip it.
            dao.upsert(
                IntervalOccurrenceEntity(
                    habitId = habitId,
                    scheduledAt = scheduledAt,
                    status = IntervalOccurrenceEntity.STATUS_DONE,
                    respondedAt = respondedAt
                )
            )
        }
    }

    /** Marks an occurrence missed, inserting the record if it was never stored. */
    suspend fun markMissed(context: Context, habitId: Int, scheduledAt: Long) {
        val dao = AppDatabase.getDatabase(context).intervalOccurrenceDao()
        val updated = dao.markMissedIfPending(habitId, scheduledAt)
        if (updated == 0 && dao.get(habitId, scheduledAt) == null) {
            dao.insertIfAbsent(
                IntervalOccurrenceEntity(
                    habitId = habitId,
                    scheduledAt = scheduledAt,
                    status = IntervalOccurrenceEntity.STATUS_MISSED
                )
            )
        }
    }

    /**
     * Corrects today's records for reminders that were never answered. This never posts
     * notifications; it only repairs the tally. Called on app launch/resume, boot and
     * whenever the next reminder fires.
     */
    suspend fun reconcileMissed(
        context: Context,
        habit: HabitEntity,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (!habit.intervalReminderEnabled || habit.intervalMinutes <= 0) return
        val dao = AppDatabase.getDatabase(context).intervalOccurrenceDao()
        val config = configOf(habit)

        // Any pending occurrence whose 10 minute window has fully elapsed.
        dao.markPendingMissedBefore(habit.id, nowMillis - GRACE_MILLIS)

        val todays = IntervalReminderEngine
            .occurrencesCoveringDay(nowMillis, config)
            .filter { it <= nowMillis && it >= habit.intervalTrackingSince }
        if (todays.isEmpty()) return

        val dayStart = IntervalReminderEngine.dayStartMillis(nowMillis)
        val dayEnd = IntervalReminderEngine.nextDayStartMillis(nowMillis)
        val existing = dao.getForRange(habit.id, dayStart, dayEnd).associateBy { it.scheduledAt }
        val overdue = IntervalReminderEngine.overdueOccurrencesToday(
            nowMillis = nowMillis,
            config = config,
            graceMillis = GRACE_MILLIS
        ).toSet()

        for (occurrence in todays) {
            if (occurrence !in overdue) continue
            val record = existing[occurrence]
            if (record == null) {
                dao.insertIfAbsent(
                    IntervalOccurrenceEntity(
                        habitId = habit.id,
                        scheduledAt = occurrence,
                        status = IntervalOccurrenceEntity.STATUS_MISSED
                    )
                )
            } else if (record.status == IntervalOccurrenceEntity.STATUS_PENDING) {
                dao.markMissedIfPending(habit.id, occurrence)
            }
        }

        // Ensure the newest occurrence is corrected even if no further alarm is pending
        // (for example after the phone was off). The deadline check is silent.
        val latest = todays.last()
        val latestRecord = existing[latest]
        val latestStillOpen = latestRecord == null ||
            latestRecord.status == IntervalOccurrenceEntity.STATUS_PENDING
        if (latestStillOpen && nowMillis < latest + GRACE_MILLIS) {
            scheduleMissedCheck(context, habit.id, latest)
        }
    }

    private fun reminderPendingIntent(context: Context, habitId: Int): PendingIntent {
        val intent = Intent(context, IntervalReminderReceiver::class.java).apply {
            action = ACTION_INTERVAL_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            habitId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun deadlinePendingIntent(context: Context, habitId: Int): PendingIntent {
        val intent = Intent(context, IntervalReminderReceiver::class.java).apply {
            action = ACTION_INTERVAL_MISSED_CHECK
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_DEADLINE_OFFSET + habitId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    @SuppressLint("ScheduleExactAlarm")
    private fun setAlarm(context: Context, triggerAt: Long, pendingIntent: PendingIntent) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            if (canScheduleExactAlarms(context)) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            // Exact alarm permission can be revoked between the check and the call.
            try {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            } catch (inner: Exception) {
                Log.w("IntervalReminder", "inexact schedule failed", inner)
            }
        } catch (e: Exception) {
            Log.w("IntervalReminder", "schedule failed", e)
        }
    }
}
