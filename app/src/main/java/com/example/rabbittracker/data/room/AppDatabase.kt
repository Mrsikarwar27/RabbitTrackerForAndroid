package com.example.rabbittracker.data.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        HabitEntity::class,
        HabitLogEntity::class,
        DayNoteEntity::class,
        IntervalOccurrenceEntity::class
    ],
    version = 5
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun habitLogDao(): HabitLogDao
    abstract fun dayNoteDao(): DayNoteDao
    abstract fun intervalOccurrenceDao(): IntervalOccurrenceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN reminderTime TEXT NOT NULL DEFAULT '08:00 AM'")
                db.execSQL("ALTER TABLE habits ADD COLUMN reminderEnabled INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN intervalReminderEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE habits ADD COLUMN intervalStartMinute INTEGER NOT NULL DEFAULT 480")
                db.execSQL("ALTER TABLE habits ADD COLUMN intervalEndMinute INTEGER NOT NULL DEFAULT 1200")
                db.execSQL("ALTER TABLE habits ADD COLUMN intervalMinutes INTEGER NOT NULL DEFAULT 15")
                db.execSQL("ALTER TABLE habits ADD COLUMN intervalTrackingSince INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS interval_occurrences (" +
                        "habitId INTEGER NOT NULL, " +
                        "scheduledAt INTEGER NOT NULL, " +
                        "status TEXT NOT NULL, " +
                        "respondedAt INTEGER, " +
                        "PRIMARY KEY(habitId, scheduledAt))"
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "rabbit_habit_db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
