package dev.freenavi.nav

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class VoiceGuidanceManager(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isReady = false
    private var lastSpokenKey: String? = null
    var isMuted: Boolean = false

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.getDefault()
            isReady = true
        }
    }

    fun speakTurn(stepKey: String, text: String) {
        if (isMuted || !isReady || stepKey == lastSpokenKey) return
        lastSpokenKey = stepKey
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, stepKey)
    }

    fun speakAlert(text: String) {
        if (isMuted || !isReady) return
        tts?.speak(text, TextToSpeech.QUEUE_ADD, null, "alert_${System.currentTimeMillis()}")
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
