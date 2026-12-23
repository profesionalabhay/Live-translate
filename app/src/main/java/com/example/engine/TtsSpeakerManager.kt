package com.example.engine

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.data.SupportedLanguages
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TtsSpeakerManager(context: Context) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isReady = false

    private val _speakingId = MutableStateFlow<String?>(null)
    val speakingId: StateFlow<String?> = _speakingId.asStateFlow()

    init {
        try {
            tts = TextToSpeech(appContext, this)
        } catch (_: Exception) {
            isReady = false
        }
    }

    override fun onInit(status: Int) {
        isReady = status == TextToSpeech.SUCCESS
        if (isReady) {
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _speakingId.value = utteranceId
                }

                override fun onDone(utteranceId: String?) {
                    if (_speakingId.value == utteranceId) {
                        _speakingId.value = null
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (_speakingId.value == utteranceId) {
                        _speakingId.value = null
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    if (_speakingId.value == utteranceId) {
                        _speakingId.value = null
                    }
                }
            })
        }
    }

    fun speak(
        text: String,
        languageCode: String,
        utteranceId: String,
        speechRate: Float = 1.0f,
        onError: ((String) -> Unit)? = null
    ) {
        if (!isReady || text.isBlank()) {
            onError?.invoke("Text-to-speech engine is not ready on this device.")
            return
        }
        val engine = tts ?: return
        val bcp47 = SupportedLanguages.toBcp47Locale(languageCode)
        val locale = Locale.forLanguageTag(bcp47)
        val langResult = engine.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            // Try base language tag before warning
            val fallbackLocale = Locale.forLanguageTag(languageCode)
            val fallbackRes = engine.setLanguage(fallbackLocale)
            if (fallbackRes == TextToSpeech.LANG_MISSING_DATA || fallbackRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                onError?.invoke("Install ${SupportedLanguages.displayName(languageCode)} voice data in Android TTS Settings for audio playback.")
                return
            }
        }
        engine.setSpeechRate(speechRate.coerceIn(0.5f, 2.0f))
        _speakingId.value = utteranceId
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _speakingId.value = null
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        isReady = false
        _speakingId.value = null
    }
}
