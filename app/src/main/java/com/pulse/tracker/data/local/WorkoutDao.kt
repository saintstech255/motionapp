package com.pulse.tracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Insert
    suspend fun insertSession(session: WorkoutSession): Long

    @Update
    suspend fun updateSession(session: WorkoutSession)

    @Insert
    suspend fun insertPoint(point: GPSPoint)

    @Insert
    suspend fun insertPoints(points: List<GPSPoint>)

    @Query("SELECT * FROM workout_sessions WHERE id = :id")
    suspend fun getSession(id: Long): WorkoutSession?

    @Query("SELECT * FROM gps_points WHERE sessionId = :sessionId ORDER BY timestamp ASC, id ASC")
    suspend fun getPoints(sessionId: Long): List<GPSPoint>

    @Query("SELECT * FROM workout_sessions WHERE isCompleted = 1 ORDER BY startTime DESC")
    fun observeCompleted(): Flow<List<WorkoutSession>>

    @Query("SELECT * FROM workout_sessions WHERE isCompleted = 1")
    suspend fun getCompleted(): List<WorkoutSession>

    @Query(
        "SELECT * FROM workout_sessions WHERE isCompleted = 1 AND distanceMeters >= :minDistance " +
            "AND avgPaceSecPerKm > 0 ORDER BY avgPaceSecPerKm ASC LIMIT 1"
    )
    suspend fun getBest(minDistance: Double): WorkoutSession?

    @Query("SELECT * FROM workout_sessions WHERE isCompleted = 1 AND isSynced = 0")
    suspend fun getUnsynced(): List<WorkoutSession>

    @Query("UPDATE workout_sessions SET isSynced = 1 WHERE id = :id")
    suspend fun markSynced(id: Long)

    @Query("DELETE FROM workout_sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)
}
