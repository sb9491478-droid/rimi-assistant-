package com.rimi.assistant

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import java.util.Locale

class WakeWordService : Service(), TextToSpeech.OnInitListener {

    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private val handler = Handler(Looper.getMainLooper())
    private var awake = false
    private var nextDelay = 500L

    override fun onCreate() {
        super.onCreate()
        startForeground(1, buildNotification())
        tts = TextToSpeech(this, this)
        startListening()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("bn", "BD"))
            if (result == TextToSpeech.LANG_MISSING_DATA ||
                result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.US)
            }
        }
    }

    private fun buildNotification(): Notification {
        val channelId = "rimi_channel"
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(channelId, "Rimi", NotificationManager.IMPORTANCE_LOW)
        )
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("রিমি শুনছে")
            .setContentText("বলুন: রিমি")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .build()
    }

    private fun startListening() {
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull() ?: ""
                handleSpeech(text)
                restart()
            }
            override fun onError(error: Int) { restart() }
            override fun onReadyForSpeech(p: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rms: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(p: Bundle?) {}
            override fun onEvent(t: Int, p: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale("bn", "BD").toLanguageTag())
        }
        recognizer?.startListening(intent)
    }

    private fun restart() {
        val delay = nextDelay
        nextDelay = 500L
        handler.postDelayed({ startListening() }, delay)
    }

    private fun speak(message: String) {
        nextDelay = 2500L
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "rimi")
    }

    private fun handleSpeech(text: String) {
        Log.d("Rimi", "শুনলাম: $text")
        if (text.isBlank()) return

        if (awake) {
            awake = false
            Toast.makeText(this, "কমান্ড: $text", Toast.LENGTH_LONG).show()
            speak("বুঝেছি, $text")
            // ধাপ ৩: এখানে কমান্ডটা AI-কে পাঠানো হবে
            return
        }

        if (text.contains("রিমি") || text.contains("Rimi", ignoreCase = true)) {
            awake = true
            Toast.makeText(this, "রিমি জেগে উঠেছে", Toast.LENGTH_SHORT).show()
            speak("জি, বলুন")
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        recognizer?.destroy()
        tts?.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
