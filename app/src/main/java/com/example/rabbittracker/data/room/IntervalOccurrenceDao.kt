package com.example.rabbittracker.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface IntervalOccurrenceDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(record: IntervalOccurrenceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: IntervalOccurrenceEntity)

    @Query("SELECT * FROM interval_occurrences WHERE habitId = :habitId AND scheduledAt = :scheduledAt")
    suspend fun get(habitId: Int, scheduledAt: Long): IntervalOccurrenceEntity?

    @Query(
        "SELECT * FROM interval_occurrences WHERE habitId = :habitId " +
            "AND scheduledAt >= :from AND scheduledAt < :to ORDER BY scheduledAt"
    )
    suspend fun getForRange(habitId: Int, from: Long, to: Long): List<IntervalOccurrenceEntity>

    @Query(
        "SELECT * FROM interval_occurrences WHERE habitId = :habitId " +
            "AND scheduledAt >= :from AND scheduledAt < :to ORDER BY scheduledAt"
    )
    fun observeForRange(habitId: Int, from: Long, to: Long): Flow<List<IntervalOccurrenceEntity>>

    /**
     * Records Done for this exact occurrence. An explicit Done tap always wins, even if the
     * occurrence was already auto-marked missed while the notification was still showing.
     */
    @Query(
        "UPDATE interval_occurrences SET status = 'done', respondedAt = :respondedAt " +
            "WHERE habitId = :habitId AND scheduledAt = :scheduledAt"
    )
    suspend fun markDoneIfPending(habitId: Int, scheduledAt: Long, respondedAt: Long): Int

    @Query(
        "UPDATE interval_occurrences SET status = 'missed' " +
            "WHERE habitId = :habitId AND scheduledAt = :scheduledAt AND status = 'pending'"
    )
    suspend fun markMissedIfPending(habitId: Int, scheduledAt: Long): Int

    @Query(
        "UPDATE interval_occurrences SET status = 'missed' " +
            "WHERE habitId = :habitId AND status = 'pending' AND scheduledAt <= :cutoff"
    )
    suspend fun markPendingMissedBefore(habitId: Int, cutoff: Long): Int

    @Query("DELETE FROM interval_occurrences WHERE habitId = :habitId")
    suspend fun deleteForHabit(habitId: Int)
}
