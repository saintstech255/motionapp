package com.pulse.tracker.domain.model

/** Plain lat/lng pair so the domain layer has no dependency on Google Maps. */
data class GeoPoint(val latitude: Double, val longitude: Double)

/** One recorded GPS sample of a workout. */
data class TrackPoint(
    val sessionId: Long,
    val latitude: Double,
    val longitude: Double,
    val altitude: Double,
    val speedMps: Float,
    val accuracyMeters: Float,
    val timestamp: Long,
    /** Moving time (pauses excluded) at the moment of this sample. Used by Ghost Mode. */
    val elapsedMillis: Long,
    /** Distance covered up to this sample. Used by Ghost Mode. */
    val cumulativeDistanceMeters: Double
) {
    fun toGeoPoint() = GeoPoint(latitude, longitude)
}

/** A (finished or in-progress) workout. */
data class Workout(
    val id: Long,
    val startTime: Long,
    val endTime: Long?,
    val activityType: String,
    val distanceMeters: Double,
    val durationMillis: Long,
    val avgSpeedMps: Double,
    val avgPaceSecPerKm: Double,
    val maxSpeedMps: Double,
    val isCompleted: Boolean,
    val isSynced: Boolean
)

enum class TrackingStatus { IDLE, RUNNING, PAUSED }

/** Live snapshot pushed by LocationService and observed by the dashboard ViewModel. */
data class LiveWorkoutState(
    val status: TrackingStatus = TrackingStatus.IDLE,
    val sessionId: Long = 0L,
    val distanceMeters: Double = 0.0,
    val elapsedMillis: Long = 0L,
    val speedMps: Double = 0.0,
    val paceSecPerKm: Double = 0.0,
    val avgPaceSecPerKm: Double = 0.0,
    val path: List<GeoPoint> = emptyList(),
    val ghostActive: Boolean = false,
    val ghostPosition: GeoPoint? = null,
    /** Positive = you are ahead of your best run, negative = behind. */
    val ghostDeltaMeters: Double? = null,
    /** Set once when a workout has been saved so the UI can open the summary. */
    val finishedSessionId: Long? = null
)

data class Badge(val emoji: String, val title: String, val description: String)

data class WorkoutSummary(
    val workout: Workout,
    val points: List<TrackPoint>,
    val badges: List<Badge>
)
