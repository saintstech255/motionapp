package com.pulse.tracker.tracking

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.Priority
import com.pulse.tracker.MainActivity
import com.pulse.tracker.R
import com.pulse.tracker.domain.ghost.GhostRacer
import com.pulse.tracker.domain.model.GeoPoint
import com.pulse.tracker.domain.model.LiveWorkoutState
import com.pulse.tracker.domain.model.TrackPoint
import com.pulse.tracker.domain.model.TrackingStatus
import com.pulse.tracker.domain.repository.WorkoutRepository
import com.pulse.tracker.domain.usecase.GetGhostRacerUseCase
import com.pulse.tracker.util.Formatters
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import kotlin.math.max

/**
 * Foreground service that records the workout.
 *
 *  - Receives GPS fixes from FusedLocationProviderClient (screen off / app in background is fine
 *    because the service is a foreground service of type "location").
 *  - Filters noisy fixes, accumulates distance, smooths speed, derives pace.
 *  - Saves every accepted point to Room immediately (offline-first).
 *  - Publishes live stats through [TrackingStateHolder] -> ViewModel -> Compose UI.
 *  - Drives the 1 km Audio Coach and the Ghost Mode comparison.
 *
 * Everything except Room I/O runs on the main thread, so the mutable fields below
 * need no extra synchronization.
 */
@AndroidEntryPoint
class LocationService : LifecycleService() {

    @Inject lateinit var fusedClient: FusedLocationProviderClient
    @Inject lateinit var repository: WorkoutRepository
    @Inject lateinit var getGhostRacer: GetGhostRacerUseCase
    @Inject lateinit var stateHolder: TrackingStateHolder

    // ---- Workout state ----
    private var active = false
    private var status = TrackingStatus.IDLE
    private var sessionId = 0L
    private var startTimeMillis = 0L
    private var accumulatedMillis = 0L      // moving time of finished segments
    private var segmentStart = 0L           // elapsedRealtime when the current segment began
    private var distance = 0.0
    private var maxSpeed = 0.0
    private var smoothedSpeed = 0.0
    private var lastLocation: Location? = null
    private var lastFixRealtime = 0L
    private var skipNextDistance = false    // after resume, don't count the gap travelled while paused
    private val path = ArrayList<GeoPoint>()
    private var pathSnapshot: List<GeoPoint> = emptyList()

    // ---- Kilometre milestones / coach / ghost ----
    private var nextKm = 1
    private var lastKmElapsed = 0L
    private var coach: AudioCoach? = null
    private var ghostRacer: GhostRacer? = null
    private var lastGhostDelta: Double? = null

    // ---- Plumbing ----
    private val locationChannel = Channel<Location>(Channel.UNLIMITED)
    private val workMutex = Mutex()
    private var tickerJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.locations.forEach { locationChannel.trySend(it) }
        }
    }

    // =====================================================================================
    // Service lifecycle
    // =====================================================================================

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_START -> startWorkout(
                ghostMode = intent.getBooleanExtra(EXTRA_GHOST, false),
                audioCoach = intent.getBooleanExtra(EXTRA_COACH, true)
            )
            ACTION_PAUSE -> pauseWorkout()
            ACTION_RESUME -> resumeWorkout()
            ACTION_STOP -> stopWorkout()
            else -> if (!active) stopSelf()
        }
        if (!active) stopSelf()
        // If Android kills us mid-workout the points are already in Room; we do not auto-restart.
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }

    override fun onDestroy() {
        fusedClient.removeLocationUpdates(locationCallback)
        tickerJob?.cancel()
        locationChannel.close()
        coach?.shutdown()
        coach = null
        if (wakeLock?.isHeld == true) wakeLock?.release()
        if (active) stateHolder.reset() // service died while recording
        super.onDestroy()
    }

    // =====================================================================================
    // Start / pause / resume / stop
    // =====================================================================================

    private fun startWorkout(ghostMode: Boolean, audioCoach: Boolean) {
        if (active) return
        active = true
        createNotificationChannel()

        // Must be called quickly after startForegroundService(). Android 14 throws a
        // SecurityException here if location permission was not granted first.
        try {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                buildNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } catch (e: Exception) {
            Log.e(TAG, "Could not start foreground service", e)
            active = false
            stopSelf()
            return
        }

        acquireWakeLock()
        if (audioCoach) coach = AudioCoach(this)

        lifecycleScope.launch {
            if (ghostMode) ghostRacer = getGhostRacer()

            startTimeMillis = System.currentTimeMillis()
            sessionId = repository.createSession(startTimeMillis, ACTIVITY_RUN)
            accumulatedMillis = 0L
            segmentStart = SystemClock.elapsedRealtime()
            lastFixRealtime = segmentStart
            status = TrackingStatus.RUNNING

            publish()
            refreshNotification()
            startLocationUpdates()

            // 1 Hz ticker: keeps the clock, ghost and notification moving even when GPS is quiet
            tickerJob = launch {
                while (true) {
                    delay(1000)
                    if (status == TrackingStatus.RUNNING) {
                        if (SystemClock.elapsedRealtime() - lastFixRealtime > STALE_FIX_MS) smoothedSpeed = 0.0
                        publish()
                        refreshNotification()
                    }
                }
            }

            // Sequentially consume GPS fixes (keeps point order = DB order)
            for (location in locationChannel) processLocation(location)
        }
    }

    private fun pauseWorkout() {
        if (!active || status != TrackingStatus.RUNNING) return
        accumulatedMillis += SystemClock.elapsedRealtime() - segmentStart
        status = TrackingStatus.PAUSED
        smoothedSpeed = 0.0
        fusedClient.removeLocationUpdates(locationCallback) // save battery while paused
        publish()
        refreshNotification()
    }

    private fun resumeWorkout() {
        if (!active || status != TrackingStatus.PAUSED) return
        segmentStart = SystemClock.elapsedRealtime()
        lastFixRealtime = segmentStart
        skipNextDistance = true
        status = TrackingStatus.RUNNING
        startLocationUpdates()
        publish()
        refreshNotification()
    }

    private fun stopWorkout() {
        if (!active || status == TrackingStatus.IDLE) return
        if (status == TrackingStatus.RUNNING) {
            accumulatedMillis += SystemClock.elapsedRealtime() - segmentStart
        }
        status = TrackingStatus.IDLE // later fixes are ignored
        fusedClient.removeLocationUpdates(locationCallback)
        tickerJob?.cancel()
        val savedSession = sessionId

        lifecycleScope.launch {
            workMutex.withLock {
                val durationMs = accumulatedMillis
                val distanceM = distance
                val keep = distanceM >= MIN_SAVE_DISTANCE_METERS

                if (keep) {
                    val avgSpeed = if (durationMs > 0) distanceM / (durationMs / 1000.0) else 0.0
                    val avgPace = if (distanceM > 10) (durationMs / 1000.0) / (distanceM / 1000.0) else 0.0
                    repository.finishSession(
                        sessionId = savedSession,
                        endTime = System.currentTimeMillis(),
                        distanceMeters = distanceM,
                        durationMillis = durationMs,
                        avgSpeedMps = avgSpeed,
                        avgPaceSecPerKm = avgPace,
                        maxSpeedMps = maxSpeed
                    )
                } else {
                    repository.deleteSession(savedSession) // accidental start: nothing worth keeping
                }

                stateHolder.update {
                    LiveWorkoutState(finishedSessionId = if (keep) savedSession else null)
                }
            }

            stopForeground(STOP_FOREGROUND_REMOVE)
            coach?.let {
                it.speak("Workout saved. Great job.")
                delay(3500) // let the TTS finish before the service is destroyed
            }
            active = false
            stopSelf()
        }
    }

    // =====================================================================================
    // GPS processing
    // =====================================================================================

    @SuppressLint("MissingPermission") // permission is requested by the UI before the service starts
    private fun startLocationUpdates() {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
            .setMinUpdateIntervalMillis(1000L)
            .setMinUpdateDistanceMeters(2f)
            .setWaitForAccurateLocation(false)
            .build()
        fusedClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
    }

    private suspend fun processLocation(location: Location) = workMutex.withLock {
        if (status != TrackingStatus.RUNNING) return@withLock
        if (location.hasAccuracy() && location.accuracy > MAX_ACCURACY_METERS) return@withLock // too noisy

        val prev = lastLocation
        var segmentMeters = 0.0
        var instantSpeed = if (location.hasSpeed()) location.speed.toDouble() else 0.0

        if (prev != null) {
            val dtSec = (location.elapsedRealtimeNanos - prev.elapsedRealtimeNanos) / 1e9
            if (dtSec <= 0.0) return@withLock
            val d = prev.distanceTo(location).toDouble()
            if (!skipNextDistance) {
                if (d < MIN_MOVE_METERS) return@withLock         // GPS jitter while standing still
                if (d / dtSec > MAX_SPEED_MPS) return@withLock   // impossible jump -> bad fix
                segmentMeters = d
            }
            if (!location.hasSpeed()) instantSpeed = d / dtSec
        }
        skipNextDistance = false

        lastLocation = location
        lastFixRealtime = SystemClock.elapsedRealtime()
        distance += segmentMeters
        smoothedSpeed =
            if (smoothedSpeed == 0.0) instantSpeed
            else SPEED_SMOOTHING * instantSpeed + (1 - SPEED_SMOOTHING) * smoothedSpeed
        maxSpeed = max(maxSpeed, instantSpeed)

        val elapsed = currentElapsed()

        // 1) Persist first (offline-first)
        repository.savePoint(
            TrackPoint(
                sessionId = sessionId,
                latitude = location.latitude,
                longitude = location.longitude,
                altitude = location.altitude,
                speedMps = location.speed,
                accuracyMeters = location.accuracy,
                timestamp = System.currentTimeMillis(),
                elapsedMillis = elapsed,
                cumulativeDistanceMeters = distance
            )
        )

        // 2) Update live UI state
        path.add(GeoPoint(location.latitude, location.longitude))
        pathSnapshot = ArrayList(path)
        publish()

        // 3) Audio coach every full kilometre
        if (distance >= nextKm * 1000.0) {
            coach?.announceKilometer(nextKm, elapsed, elapsed - lastKmElapsed, currentPace(), lastGhostDelta)
            lastKmElapsed = elapsed
            nextKm = (distance / 1000.0).toInt() + 1
        }
    }

    // =====================================================================================
    // Derived values + state publishing
    // =====================================================================================

    private fun currentElapsed(): Long =
        accumulatedMillis +
            if (status == TrackingStatus.RUNNING) SystemClock.elapsedRealtime() - segmentStart else 0L

    private fun currentPace(): Double =
        if (smoothedSpeed > MIN_PACE_SPEED_MPS) 1000.0 / smoothedSpeed else 0.0

    private fun publish() {
        val elapsed = currentElapsed()
        val avgPace = if (distance > 10.0) (elapsed / 1000.0) / (distance / 1000.0) else 0.0

        var ghostPosition: GeoPoint? = null
        var ghostDelta: Double? = null
        ghostRacer?.let { racer ->
            val snap = racer.snapshotAt(elapsed)
            ghostPosition = snap.position
            ghostDelta = distance - snap.distanceMeters
        }
        lastGhostDelta = ghostDelta

        stateHolder.update {
            it.copy(
                status = status,
                sessionId = sessionId,
                distanceMeters = distance,
                elapsedMillis = elapsed,
                speedMps = smoothedSpeed,
                paceSecPerKm = currentPace(),
                avgPaceSecPerKm = avgPace,
                path = pathSnapshot,
                ghostActive = ghostRacer != null,
                ghostPosition = ghostPosition,
                ghostDeltaMeters = ghostDelta
            )
        }
    }

    // =====================================================================================
    // Notification
    // =====================================================================================

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW // no sound/vibration on every update
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun refreshNotification() {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val title = when (status) {
            TrackingStatus.RUNNING -> "Workout in progress"
            TrackingStatus.PAUSED -> "Workout paused"
            TrackingStatus.IDLE -> "Starting workout…"
        }
        val text = "${Formatters.distanceKm(distance)} km  •  ${Formatters.duration(currentElapsed())}" +
            "  •  ${Formatters.pace(currentPace())} /km"

        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_pulse_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setColor(0xFF39FF14.toInt())
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

        if (status == TrackingStatus.PAUSED) {
            builder.addAction(0, "Resume", actionIntent(ACTION_RESUME, 1))
        } else {
            builder.addAction(0, "Pause", actionIntent(ACTION_PAUSE, 1))
        }
        builder.addAction(0, "Stop", actionIntent(ACTION_STOP, 2))
        return builder.build()
    }

    private fun actionIntent(action: String, requestCode: Int): PendingIntent =
        PendingIntent.getService(
            this, requestCode,
            Intent(this, LocationService::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    private fun acquireWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PulseTrack:Tracking").apply {
            setReferenceCounted(false)
            acquire(WAKE_LOCK_TIMEOUT_MS) // safety net: released automatically after 12 h
        }
    }

    // =====================================================================================

    companion object {
        private const val TAG = "LocationService"
        private const val CHANNEL_ID = "pulse_tracking"
        private const val NOTIFICATION_ID = 1001
        private const val ACTIVITY_RUN = "RUN"

        const val ACTION_START = "com.pulse.tracker.action.START"
        const val ACTION_PAUSE = "com.pulse.tracker.action.PAUSE"
        const val ACTION_RESUME = "com.pulse.tracker.action.RESUME"
        const val ACTION_STOP = "com.pulse.tracker.action.STOP"
        private const val EXTRA_GHOST = "extra_ghost"
        private const val EXTRA_COACH = "extra_coach"

        // GPS filtering / smoothing tuning
        private const val MAX_ACCURACY_METERS = 35f
        private const val MIN_MOVE_METERS = 3.0
        private const val MAX_SPEED_MPS = 12.0          // ~43 km/h; raise for cycling
        private const val SPEED_SMOOTHING = 0.3
        private const val MIN_PACE_SPEED_MPS = 0.5
        private const val STALE_FIX_MS = 6000L
        private const val MIN_SAVE_DISTANCE_METERS = 20.0
        private const val WAKE_LOCK_TIMEOUT_MS = 12 * 60 * 60 * 1000L

        fun start(context: Context, ghostMode: Boolean, audioCoach: Boolean) {
            val intent = Intent(context, LocationService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_GHOST, ghostMode)
                .putExtra(EXTRA_COACH, audioCoach)
            ContextCompat.startForegroundService(context, intent)
        }

        fun pause(context: Context) = send(context, ACTION_PAUSE)
        fun resume(context: Context) = send(context, ACTION_RESUME)
        fun stop(context: Context) = send(context, ACTION_STOP)

        private fun send(context: Context, action: String) {
            context.startService(Intent(context, LocationService::class.java).setAction(action))
        }
    }
}
