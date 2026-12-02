package com.pulse.tracker.domain.ghost

import com.pulse.tracker.domain.model.GeoPoint
import com.pulse.tracker.domain.model.TrackPoint

/**
 * "Race Yourself": replays a previous workout against the clock.
 * Given the current moving time, it tells where the ghost is and how far it has run.
 */
class GhostRacer(private val points: List<TrackPoint>) {

    data class Snapshot(
        val distanceMeters: Double,
        val position: GeoPoint,
        val finished: Boolean
    )

    val isUsable: Boolean get() = points.size >= 2

    fun snapshotAt(elapsedMillis: Long): Snapshot {
        val first = points.first()
        val last = points.last()
        if (elapsedMillis <= first.elapsedMillis) {
            return Snapshot(first.cumulativeDistanceMeters, first.toGeoPoint(), false)
        }
        if (elapsedMillis >= last.elapsedMillis) {
            return Snapshot(last.cumulativeDistanceMeters, last.toGeoPoint(), true)
        }

        // Binary search for the segment [lo, hi] that contains elapsedMillis
        var lo = 0
        var hi = points.lastIndex
        while (hi - lo > 1) {
            val mid = (lo + hi) ushr 1
            if (points[mid].elapsedMillis <= elapsedMillis) lo = mid else hi = mid
        }
        val a = points[lo]
        val b = points[hi]
        val span = (b.elapsedMillis - a.elapsedMillis).coerceAtLeast(1L)
        val f = (elapsedMillis - a.elapsedMillis).toDouble() / span

        return Snapshot(
            distanceMeters = a.cumulativeDistanceMeters + (b.cumulativeDistanceMeters - a.cumulativeDistanceMeters) * f,
            position = GeoPoint(
                a.latitude + (b.latitude - a.latitude) * f,
                a.longitude + (b.longitude - a.longitude) * f
            ),
            finished = false
        )
    }
}
