package com.pulse.tracker.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** One workout. Written when tracking starts and finalized when it stops. */
@Entity(tableName = "workout_sessions")
data class WorkoutSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTime: Long,
    val endTime: Long? = null,
    val activityType: String,
    val distanceMeters: Double = 0.0,
    /** Moving time in ms (pauses excluded). */
    val durationMillis: Long = 0,
    val avgSpeedMps: Double = 0.0,
    val avgPaceSecPerKm: Double = 0.0,
    val maxSpeedMps: Double = 0.0,
    val isCompleted: Boolean = false,
    /** Offline-first flag: false until a (future) sync worker uploads it. */
    val isSynced: Boolean = false
)

/** One GPS sample, stored immediately as it arrives so nothing is lost if the app dies. */
@Entity(
    tableName = "gps_points",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSession::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class GPSPoint(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val latitude: Double,
    val longitude: Double,
    val altitude: Double,
    val speedMps: Float,
    val accuracyMeters: Float,
    val timestamp: Long,
    val elapsedMillis: Long,
    val cumulativeDistanceMeters: Double
)
