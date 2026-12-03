package com.example.rabbittracker.data

data class Habit(
    val id: Int = 0,
    val name: String,
    val category: String,
    val frequency: String,
    val iconName: String,
    val colorAccent: String,
    val description: String = "",
    val reminderTime: String = "08:00 AM",
    val reminderEnabled: Boolean = true,
    val intervalReminderEnabled: Boolean = false,
    val intervalStartMinute: Int = 480,
    val intervalEndMinute: Int = 1200,
    val intervalMinutes: Int = 15,
    val intervalTrackingSince: Long = 0L
)

data class HabitLog(
    val habitId: Int,
    val date: String, // "2026-10-21"
    val completed: Boolean = false,
    val note: String = ""
)

data class DayNote(
    val date: String,
    val text: String
)
