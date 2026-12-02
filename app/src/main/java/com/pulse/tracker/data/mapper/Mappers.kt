package com.pulse.tracker.data.mapper

import com.pulse.tracker.data.local.GPSPoint
import com.pulse.tracker.data.local.WorkoutSession
import com.pulse.tracker.domain.model.TrackPoint
import com.pulse.tracker.domain.model.Workout

fun WorkoutSession.toDomain() = Workout(
    id = id,
    startTime = startTime,
    endTime = endTime,
    activityType = activityType,
    distanceMeters = distanceMeters,
    durationMillis = durationMillis,
    avgSpeedMps = avgSpeedMps,
    avgPaceSecPerKm = avgPaceSecPerKm,
    maxSpeedMps = maxSpeedMps,
    isCompleted = isCompleted,
    isSynced = isSynced
)

fun GPSPoint.toDomain() = TrackPoint(
    sessionId = sessionId,
    latitude = latitude,
    longitude = longitude,
    altitude = altitude,
    speedMps = speedMps,
    accuracyMeters = accuracyMeters,
    timestamp = timestamp,
    elapsedMillis = elapsedMillis,
    cumulativeDistanceMeters = cumulativeDistanceMeters
)

fun TrackPoint.toEntity() = GPSPoint(
    sessionId = sessionId,
    latitude = latitude,
    longitude = longitude,
    altitude = altitude,
    speedMps = speedMps,
    accuracyMeters = accuracyMeters,
    timestamp = timestamp,
    elapsedMillis = elapsedMillis,
    cumulativeDistanceMeters = cumulativeDistanceMeters
)
