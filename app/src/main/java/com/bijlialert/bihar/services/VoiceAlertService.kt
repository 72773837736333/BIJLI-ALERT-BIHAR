package com.bijlialert.bihar.services

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import com.bijlialert.bihar.domain.alerts.VoiceAlertController
import java.util.Locale

/**
 * Manages Hindi TextToSpeech announcements with configurable volume, voice selection,
 * reminder interval scheduling, and instant CHUP KAREIN cancellation.
 */
class HindiVoiceEngine(private val context: Context) : VoiceAlertController, TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var initFailed = false
    private var pendingSpeech: Pair<String?, Int>? = null
    private val handler = Handler(Looper.getMainLooper())
    private var reminderRunnable: Runnable? = null

    init {
        initializeTts()
    }

    private fun initializeTts() {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (_: Exception) {
            initFailed = true
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val hiLocale = Locale("hi", "IN")
            val result = tts?.setLanguage(hiLocale)
            isInitialized = result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
            if (!isInitialized) {
                // Fallback to default device locale if Hindi language pack is absent
                tts?.setLanguage(Locale.getDefault())
                isInitialized = true
            }
            pendingSpeech?.let { (voiceName, volume) ->
                pendingSpeech = null
                speakInternal(HINDI_NEGATIVE_ALERT_TEXT, voiceName, volume)
            }
        } else {
            initFailed = true
        }
    }

    fun getAvailableHindiVoices(): List<Voice> {
        if (!isInitialized) return emptyList()
        return runCatching {
            tts?.voices?.filter { it.locale.language.equals("hi", ignoreCase = true) }
                ?.sortedBy { it.name }
                ?: emptyList()
        }.getOrDefault(emptyList())
    }

    fun isTtsAvailable(): Boolean = !initFailed && isInitialized

    override fun speakNegativeAlert(hindiVoiceName: String?, volumePercent: Int) {
        speakText(HINDI_NEGATIVE_ALERT_TEXT, hindiVoiceName, volumePercent)
    }

    fun speakTestVoice(hindiVoiceName: String?, volumePercent: Int) {
        speakText(HINDI_NEGATIVE_ALERT_TEXT, hindiVoiceName, volumePercent)
    }

    private fun speakText(text: String, hindiVoiceName: String?, volumePercent: Int) {
        if (initFailed) return
        if (!isInitialized) {
            pendingSpeech = hindiVoiceName to volumePercent
            return
        }
        speakInternal(text, hindiVoiceName, volumePercent)
    }

    private fun speakInternal(text: String, hindiVoiceName: String?, volumePercent: Int) {
        val engine = tts ?: return
        if (!hindiVoiceName.isNullOrBlank()) {
            engine.voices?.firstOrNull { it.name == hindiVoiceName }?.let {
                engine.voice = it
            }
        }
        val params = Bundle().apply {
            val normalizedVol = (volumePercent.coerceIn(10, 100) / 100f)
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, normalizedVol)
        }
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, "bijli_alert_${System.currentTimeMillis()}")
    }

    override fun stopImmediately() {
        pendingSpeech = null
        cancelPendingReminders()
        runCatching { tts?.stop() }
    }

    override fun scheduleReminder(delayMinutes: Long) {
        cancelPendingReminders()
        val safeDelayMs = delayMinutes.coerceAtLeast(5L) * 60_000L
        val runnable = Runnable {
            val intent = Intent(context, VoiceAlertService::class.java).apply {
                action = VoiceAlertService.ACTION_REMINDER_TICK
            }
            runCatching { context.startService(intent) }
        }
        reminderRunnable = runnable
        handler.postDelayed(runnable, safeDelayMs)
    }

    override fun cancelPendingReminders() {
        reminderRunnable?.let { handler.removeCallbacks(it) }
        reminderRunnable = null
    }

    fun shutdown() {
        stopImmediately()
        runCatching { tts?.shutdown() }
        tts = null
        isInitialized = false
    }

    companion object {
        const val HINDI_NEGATIVE_ALERT_TEXT =
            "सावधान! आपका बिजली बैलेंस माइनस में हो गया है। कृपया जल्द से जल्द रिचार्ज करें।"
    }
}

class VoiceAlertService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as? com.bijlialert.bihar.BijliAlertApp
        when (intent?.action) {
            ACTION_STOP -> {
                app?.container?.voiceEngine?.stopImmediately()
                stopSelf(startId)
            }
            ACTION_REMINDER_TICK -> {
                app?.triggerReminderIfStillNegative()
                stopSelf(startId)
            }
        }
        return START_NOT_STICKY
    }

    companion object {
        const val ACTION_STOP = "com.bijlialert.bihar.VOICE_STOP"
        const val ACTION_REMINDER_TICK = "com.bijlialert.bihar.VOICE_REMINDER_TICK"
    }
}
