package com.pulse.tracker.data.repository

import com.pulse.tracker.data.local.WorkoutDao
import com.pulse.tracker.data.local.WorkoutSession
import com.pulse.tracker.data.mapper.toDomain
import com.pulse.tracker.data.mapper.toEntity
import com.pulse.tracker.domain.model.TrackPoint
import com.pulse.tracker.domain.model.Workout
import com.pulse.tracker.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Room-backed repository. Room's suspend DAOs are already main-safe. */
@Singleton
class WorkoutRepositoryImpl @Inject constructor(
    private val dao: WorkoutDao
) : WorkoutRepository {

    override suspend fun createSession(startTime: Long, activityType: String): Long =
        dao.insertSession(WorkoutSession(startTime = startTime, activityType = activityType))

    override suspend fun savePoint(point: TrackPoint) = dao.insertPoint(point.toEntity())

    override suspend fun finishSession(
        sessionId: Long,
        endTime: Long,
        distanceMeters: Double,
        durationMillis: Long,
        avgSpeedMps: Double,
        avgPaceSecPerKm: Double,
        maxSpeedMps: Double
    ) {
        val session = dao.getSession(sessionId) ?: return
        dao.updateSession(
            session.copy(
                endTime = endTime,
                distanceMeters = distanceMeters,
                durationMillis = durationMillis,
                avgSpeedMps = avgSpeedMps,
                avgPaceSecPerKm = avgPaceSecPerKm,
                maxSpeedMps = maxSpeedMps,
                isCompleted = true
            )
        )
    }

    override suspend fun deleteSession(sessionId: Long) = dao.deleteSession(sessionId)

    override suspend fun getWorkout(id: Long): Workout? = dao.getSession(id)?.toDomain()

    override suspend fun getPoints(sessionId: Long): List<TrackPoint> =
        dao.getPoints(sessionId).map { it.toDomain() }

    override suspend fun getCompletedWorkouts(): List<Workout> =
        dao.getCompleted().map { it.toDomain() }

    override fun observeCompletedWorkouts(): Flow<List<Workout>> =
        dao.observeCompleted().map { list -> list.map { it.toDomain() } }

    override suspend fun getBestWorkout(minDistanceMeters: Double): Workout? =
        dao.getBest(minDistanceMeters)?.toDomain()

    override suspend fun getUnsyncedWorkouts(): List<Workout> =
        dao.getUnsynced().map { it.toDomain() }

    override suspend fun markSynced(sessionId: Long) = dao.markSynced(sessionId)
}
