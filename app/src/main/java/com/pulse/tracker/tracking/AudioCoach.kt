package com.pulse.tracker.tracking

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Smart Audio Coach: speaks a short update every kilometre using Android's built-in
 * Text-to-Speech (works offline once the device voice data is installed).
 * Music is ducked while speaking and restored afterwards.
 */
class AudioCoach(context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var tts: TextToSpeech? = TextToSpeech(appContext, this)
    private var ready = false
    private var focusRequest: AudioFocusRequest? = null

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    override fun onInit(status: Int) {
        val engine = tts ?: return
        if (status != TextToSpeech.SUCCESS) return
        val result = engine.setLanguage(Locale.getDefault())
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.US)
        }
        engine.setAudioAttributes(attributes)
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) = abandonFocus()

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) = abandonFocus()
        })
        ready = true
    }

    /** Called each time the runner crosses a whole kilometre. */
    fun announceKilometer(
        km: Int,
        totalMillis: Long,
        splitMillis: Long,
        paceSecPerKm: Double,
        ghostDeltaMeters: Double?
    ) {
        val sb = StringBuilder()
        sb.append("Kilometer $km. ")
        sb.append("Total time ${spokenDuration(totalMillis)}. ")
        sb.append("Last kilometer ${spokenDuration(splitMillis)}. ")
        if (paceSecPerKm > 0) sb.append("Current pace ${spokenDuration((paceSecPerKm * 1000).toLong())} per kilometer. ")
        if (ghostDeltaMeters != null) {
            val meters = abs(ghostDeltaMeters).roundToInt()
            sb.append(
                if (ghostDeltaMeters >= 0) "You are $meters meters ahead of your best. "
                else "You are $meters meters behind your best. "
            )
        }
        speak(sb.toString())
    }

    fun speak(text: String) {
        val engine = tts ?: return
        if (!ready) return
        requestFocus()
        engine.speak(text, TextToSpeech.QUEUE_ADD, null, "pulse_coach_${System.nanoTime()}")
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
        abandonFocus()
    }

    private fun requestFocus() {
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attributes)
            .build()
        focusRequest = request
        audioManager.requestAudioFocus(request)
    }

    private fun abandonFocus() {
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        focusRequest = null
    }

    private fun spokenDuration(millis: Long): String {
        val totalSec = (millis / 1000).toInt().coerceAtLeast(0)
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        val parts = mutableListOf<String>()
        if (h > 0) parts += "$h ${if (h == 1) "hour" else "hours"}"
        if (m > 0) parts += "$m ${if (m == 1) "minute" else "minutes"}"
        if (s > 0 || parts.isEmpty()) parts += "$s ${if (s == 1) "second" else "seconds"}"
        return parts.joinToString(" ")
    }
}
