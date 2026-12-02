package com.pulse.tracker.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Display helpers shared by the notification, dashboard, summary and share card. */
object Formatters {

    fun distanceKm(meters: Double): String =
        String.format(Locale.getDefault(), "%.2f", meters / 1000.0)

    /** Pace in m:ss per km. Returns "--:--" when there is no meaningful pace yet. */
    fun pace(secPerKm: Double): String {
        if (secPerKm <= 0.0 || secPerKm.isNaN() || secPerKm.isInfinite() || secPerKm > 3599.0) return "--:--"
        val total = secPerKm.roundToInt()
        return String.format(Locale.getDefault(), "%d:%02d", total / 60, total % 60)
    }

    fun duration(millis: Long): String {
        val totalSec = (millis / 1000).coerceAtLeast(0)
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        return if (h > 0) String.format(Locale.getDefault(), "%d:%02d:%02d", h, m, s)
        else String.format(Locale.getDefault(), "%02d:%02d", m, s)
    }

    fun speedKmh(mps: Double): String =
        String.format(Locale.getDefault(), "%.1f", mps * 3.6)

    fun date(millis: Long): String =
        SimpleDateFormat("EEE d MMM · HH:mm", Locale.getDefault()).format(Date(millis))

    /** Rough estimate: ~1 kcal per kg per km. Replace with a user-weight based formula later. */
    fun estimateCalories(distanceMeters: Double, weightKg: Double = 70.0): Int =
        (distanceMeters / 1000.0 * weightKg).roundToInt()
}
