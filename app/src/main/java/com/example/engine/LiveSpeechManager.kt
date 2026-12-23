package com.example.engine

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SpeechState(
    val isAvailable: Boolean = true,
    val isListening: Boolean = false,
    val partialText: String = "",
    val rmsLevel: Float = 0f,
    val errorMessage: String? = null
)

class LiveSpeechManager(
    context: Context,
    private val onPartialResult: (String) -> Unit,
    private val onFinalResult: (String) -> Unit,
    private val onFatalError: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null

    private var shouldKeepListening = false
    private var currentLocaleTag: String? = null
    private var preferOffline: Boolean = false
    private var continuousMode: Boolean = true

    private val _state = MutableStateFlow(
        SpeechState(isAvailable = SpeechRecognizer.isRecognitionAvailable(appContext))
    )
    val state: StateFlow<SpeechState> = _state.asStateFlow()

    private val restartRunnable = Runnable {
        if (shouldKeepListening) {
            startInternal()
        }
    }

    fun startListening(
        localeTag: String?,
        preferOffline: Boolean,
        continuousMode: Boolean
    ) {
        this.currentLocaleTag = localeTag
        this.preferOffline = preferOffline
        this.continuousMode = continuousMode
        this.shouldKeepListening = true

        mainHandler.post {
            mainHandler.removeCallbacks(restartRunnable)
            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                _state.value = _state.value.copy(
                    isAvailable = false,
                    isListening = false,
                    errorMessage = "Speech recognition service is unavailable on this device."
                )
                onFatalError("Speech recognition service is unavailable on this device. Use typing instead.")
                return@post
            }
            startInternal()
        }
    }

    fun stopListening() {
        shouldKeepListening = false
        mainHandler.post {
            mainHandler.removeCallbacks(restartRunnable)
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
            } catch (_: Exception) {
            }
            _state.value = _state.value.copy(
                isListening = false,
                rmsLevel = 0f,
                partialText = ""
            )
        }
    }

    private fun startInternal() {
        try {
            if (speechRecognizer == null) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                    setRecognitionListener(listener)
                }
            } else {
                speechRecognizer?.cancel()
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
                if (!currentLocaleTag.isNullOrBlank()) {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLocaleTag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, currentLocaleTag)
                }
                if (preferOffline) {
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                }
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
            }

            _state.value = _state.value.copy(
                isAvailable = true,
                isListening = true,
                errorMessage = null,
                partialText = ""
            )
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            shouldKeepListening = false
            val msg = e.localizedMessage ?: "Could not start voice recognition."
            _state.value = _state.value.copy(isListening = false, rmsLevel = 0f, errorMessage = msg)
            onFatalError(msg)
        }
    }

    private fun scheduleRestart(delayMs: Long) {
        if (shouldKeepListening && continuousMode) {
            mainHandler.removeCallbacks(restartRunnable)
            mainHandler.postDelayed(restartRunnable, delayMs)
        } else {
            shouldKeepListening = false
            _state.value = _state.value.copy(isListening = false, rmsLevel = 0f)
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.value = _state.value.copy(isListening = true, errorMessage = null)
        }

        override fun onBeginningOfSpeech() {
            _state.value = _state.value.copy(isListening = true)
        }

        override fun onRmsChanged(rmsdB: Float) {
            // SpeechRecognizer typically reports -2f .. 10f dB
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            val smoothed = _state.value.rmsLevel * 0.45f + normalized * 0.55f
            _state.value = _state.value.copy(rmsLevel = smoothed)
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            _state.value = _state.value.copy(rmsLevel = 0.08f)
        }

        override fun onError(error: Int) {
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                    scheduleRestart(300L)
                }
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    scheduleRestart(600L)
                }
                SpeechRecognizer.ERROR_CLIENT -> {
                    if (shouldKeepListening) {
                        scheduleRestart(400L)
                    } else {
                        _state.value = _state.value.copy(isListening = false, rmsLevel = 0f)
                    }
                }
                else -> {
                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network needed for speech recognition. Try installing an Android offline voice pack in Settings."
                        SpeechRecognizer.ERROR_SERVER -> "Speech service temporarily unavailable."
                        else -> "Voice recognition stopped (code $error)."
                    }
                    shouldKeepListening = false
                    _state.value = _state.value.copy(
                        isListening = false,
                        rmsLevel = 0f,
                        errorMessage = message
                    )
                    onFatalError(message)
                }
            }
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull()?.trim().orEmpty()
            _state.value = _state.value.copy(partialText = "", rmsLevel = 0f)
            if (text.isNotEmpty()) {
                onFinalResult(text)
            }
            scheduleRestart(260L)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val partial = matches?.firstOrNull()?.trim().orEmpty()
            if (partial.isNotEmpty()) {
                _state.value = _state.value.copy(partialText = partial)
                onPartialResult(partial)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    fun release() {
        shouldKeepListening = false
        mainHandler.post {
            mainHandler.removeCallbacks(restartRunnable)
            try {
                speechRecognizer?.destroy()
            } catch (_: Exception) {
            }
            speechRecognizer = null
        }
    }
}
