package com.pulse.tracker.domain.repository

import com.pulse.tracker.domain.model.TrackPoint
import com.pulse.tracker.domain.model.Workout
import kotlinx.coroutines.flow.Flow

/** Domain-level contract. The Room implementation lives in the data layer. */
interface WorkoutRepository {
    suspend fun createSession(startTime: Long, activityType: String): Long
    suspend fun savePoint(point: TrackPoint)
    suspend fun finishSession(
        sessionId: Long,
        endTime: Long,
        distanceMeters: Double,
        durationMillis: Long,
        avgSpeedMps: Double,
        avgPaceSecPerKm: Double,
        maxSpeedMps: Double
    )
    suspend fun deleteSession(sessionId: Long)

    suspend fun getWorkout(id: Long): Workout?
    suspend fun getPoints(sessionId: Long): List<TrackPoint>
    suspend fun getCompletedWorkouts(): List<Workout>
    fun observeCompletedWorkouts(): Flow<List<Workout>>

    /** Fastest-pace finished workout of at least [minDistanceMeters] (Ghost Mode opponent). */
    suspend fun getBestWorkout(minDistanceMeters: Double): Workout?

    // Hooks for a future cloud sync worker (offline-first: local data is the source of truth)
    suspend fun getUnsyncedWorkouts(): List<Workout>
    suspend fun markSynced(sessionId: Long)
}
