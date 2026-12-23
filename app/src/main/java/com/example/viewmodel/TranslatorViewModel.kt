package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PreferencesRepository
import com.example.data.SupportedLanguages
import com.example.data.TranslationEntry
import com.example.data.TranslationRepository
import com.example.data.TranslatorPreferences
import com.example.data.VoxBridgeDatabase
import com.example.engine.LiveSpeechManager
import com.example.engine.OfflineTranslationEngine
import com.example.engine.SpeechState
import com.example.engine.TtsSpeakerManager
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LiveMode {
    SINGLE,
    CONVERSATION
}

enum class ActiveSpeaker {
    NONE,
    SINGLE,
    SPEAKER_A,
    SPEAKER_B
}

data class LiveTranscriptState(
    val mode: LiveMode = LiveMode.SINGLE,
    val activeSpeaker: ActiveSpeaker = ActiveSpeaker.NONE,
    val sourceText: String = "",
    val translatedText: String = "",
    val detectedSourceLang: String? = null,
    val detectionConfidence: Float? = null,
    val isTranslating: Boolean = false,
    val isDownloadingNeededPack: Boolean = false,
    val lastSavedEntryId: Long? = null,
    val lastSavedFavorite: Boolean = false,
    val speakerASource: String = "",
    val speakerATranslated: String = "",
    val speakerBSource: String = "",
    val speakerBTranslated: String = "",
    val sessionFeed: List<TranslationEntry> = emptyList(),
    val statusError: String? = null
)

class TranslatorViewModel(application: Application) : AndroidViewModel(application) {
    private val prefsRepo = PreferencesRepository(application)
    private val translationRepo = TranslationRepository(
        VoxBridgeDatabase.getInstance(application).translationDao()
    )
    private val translationEngine = OfflineTranslationEngine()
    private val ttsManager = TtsSpeakerManager(application)

    private val _liveState = MutableStateFlow(LiveTranscriptState())
    val liveState: StateFlow<LiveTranscriptState> = _liveState.asStateFlow()

    private val _uiMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val uiMessages: SharedFlow<String> = _uiMessages.asSharedFlow()

    val preferences: StateFlow<TranslatorPreferences> = prefsRepo.preferences
    val downloadedModels: StateFlow<Set<String>> = translationEngine.downloadedModels
    val downloadingModels: StateFlow<Set<String>> = translationEngine.downloadingModels
    val isRefreshingModels: StateFlow<Boolean> = translationEngine.isRefreshingModels
    val speakingId: StateFlow<String?> = ttsManager.speakingId

    val historyEntries: StateFlow<List<TranslationEntry>> = translationRepo.allEntries
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private var partialTranslateJob: Job? = null

    private val speechManager = LiveSpeechManager(
        context = application,
        onPartialResult = ::handlePartialSpeech,
        onFinalResult = ::handleFinalSpeech,
        onFatalError = { errorMsg ->
            _liveState.update {
                it.copy(
                    activeSpeaker = ActiveSpeaker.NONE,
                    statusError = errorMsg
                )
            }
            _uiMessages.tryEmit(errorMsg)
        }
    )

    val speechState: StateFlow<SpeechState> = speechManager.state

    init {
        viewModelScope.launch {
            translationEngine.refreshDownloadedModels()
        }
    }

    fun refreshPacks() {
        viewModelScope.launch {
            translationEngine.refreshDownloadedModels()
        }
    }

    fun setLiveMode(mode: LiveMode) {
        if (_liveState.value.mode == mode) return
        stopListening()
        _liveState.update { it.copy(mode = mode, statusError = null) }
    }

    fun selectSourceLang(code: String) {
        prefsRepo.update { current ->
            if (code != SupportedLanguages.AUTO_DETECT && code == current.targetLang) {
                val swappedTarget = if (current.sourceLang == SupportedLanguages.AUTO_DETECT) {
                    "en"
                } else {
                    current.sourceLang
                }
                current.copy(sourceLang = code, targetLang = swappedTarget)
            } else {
                current.copy(sourceLang = code)
            }
        }
        retranslateCurrentIfPresent()
    }

    fun selectTargetLang(code: String) {
        prefsRepo.update { current ->
            if (current.sourceLang == code) {
                current.copy(sourceLang = current.targetLang, targetLang = code)
            } else {
                current.copy(targetLang = code)
            }
        }
        retranslateCurrentIfPresent()
    }

    fun swapSingleLanguages() {
        val current = preferences.value
        val newSource = current.targetLang
        val newTarget = when {
            current.sourceLang != SupportedLanguages.AUTO_DETECT -> current.sourceLang
            _liveState.value.detectedSourceLang != null &&
                _liveState.value.detectedSourceLang != current.targetLang ->
                _liveState.value.detectedSourceLang!!
            current.targetLang != "en" -> "en"
            else -> "es"
        }
        prefsRepo.update { it.copy(sourceLang = newSource, targetLang = newTarget) }

        val oldSource = _liveState.value.sourceText
        val oldTranslated = _liveState.value.translatedText
        if (oldTranslated.isNotBlank()) {
            _liveState.update {
                it.copy(
                    sourceText = oldTranslated,
                    translatedText = oldSource,
                    detectedSourceLang = newSource,
                    detectionConfidence = null
                )
            }
        }
    }

    fun selectConversationLangA(code: String) {
        prefsRepo.update { current ->
            if (code == current.conversationLangB) {
                current.copy(conversationLangA = code, conversationLangB = current.conversationLangA)
            } else {
                current.copy(conversationLangA = code)
            }
        }
    }

    fun selectConversationLangB(code: String) {
        prefsRepo.update { current ->
            if (code == current.conversationLangA) {
                current.copy(conversationLangB = code, conversationLangA = current.conversationLangB)
            } else {
                current.copy(conversationLangB = code)
            }
        }
    }

    fun swapConversationLanguages() {
        prefsRepo.update {
            it.copy(
                conversationLangA = it.conversationLangB,
                conversationLangB = it.conversationLangA
            )
        }
    }

    fun updatePreferences(transform: (TranslatorPreferences) -> TranslatorPreferences) {
        prefsRepo.update(transform)
    }

    fun toggleSingleListening() {
        if (speechState.value.isListening && _liveState.value.activeSpeaker == ActiveSpeaker.SINGLE) {
            stopListening()
        } else {
            ttsManager.stop()
            val prefs = preferences.value
            val localeTag = if (prefs.sourceLang == SupportedLanguages.AUTO_DETECT) {
                null
            } else {
                SupportedLanguages.toBcp47Locale(prefs.sourceLang)
            }
            _liveState.update { it.copy(activeSpeaker = ActiveSpeaker.SINGLE, statusError = null) }
            speechManager.startListening(
                localeTag = localeTag,
                preferOffline = prefs.preferOfflineSpeech,
                continuousMode = prefs.continuousListening
            )
        }
    }

    fun toggleConversationSpeaker(speaker: ActiveSpeaker) {
        if (speechState.value.isListening && _liveState.value.activeSpeaker == speaker) {
            stopListening()
            return
        }
        ttsManager.stop()
        val prefs = preferences.value
        val langCode = when (speaker) {
            ActiveSpeaker.SPEAKER_A -> prefs.conversationLangA
            ActiveSpeaker.SPEAKER_B -> prefs.conversationLangB
            else -> return
        }
        _liveState.update { it.copy(activeSpeaker = speaker, statusError = null) }
        speechManager.startListening(
            localeTag = SupportedLanguages.toBcp47Locale(langCode),
            preferOffline = prefs.preferOfflineSpeech,
            continuousMode = false
        )
    }

    fun stopListening() {
        speechManager.stopListening()
        _liveState.update { it.copy(activeSpeaker = ActiveSpeaker.NONE) }
    }

    fun submitTypedText(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        stopListening()
        val prefs = preferences.value
        _liveState.update {
            it.copy(
                sourceText = clean,
                isTranslating = true,
                statusError = null
            )
        }
        translateAndPersist(
            text = clean,
            sourceLang = prefs.sourceLang,
            targetLang = prefs.targetLang,
            speaker = ActiveSpeaker.SINGLE,
            mode = "TEXT"
        )
    }

    fun clearLiveStage() {
        partialTranslateJob?.cancel()
        _liveState.update {
            it.copy(
                sourceText = "",
                translatedText = "",
                detectedSourceLang = null,
                detectionConfidence = null,
                isTranslating = false,
                lastSavedEntryId = null,
                lastSavedFavorite = false,
                speakerASource = "",
                speakerATranslated = "",
                speakerBSource = "",
                speakerBTranslated = "",
                statusError = null
            )
        }
    }

    private fun handlePartialSpeech(partial: String) {
        val speaker = _liveState.value.activeSpeaker
        val prefs = preferences.value
        when (speaker) {
            ActiveSpeaker.SPEAKER_A -> _liveState.update { it.copy(speakerASource = partial) }
            ActiveSpeaker.SPEAKER_B -> _liveState.update { it.copy(speakerBSource = partial) }
            else -> _liveState.update { it.copy(sourceText = partial) }
        }

        // Throttle live interim translation for fluid real-time updates
        partialTranslateJob?.cancel()
        partialTranslateJob = viewModelScope.launch {
            delay(280L)
            val srcLang = when (speaker) {
                ActiveSpeaker.SPEAKER_A -> prefs.conversationLangA
                ActiveSpeaker.SPEAKER_B -> prefs.conversationLangB
                else -> prefs.sourceLang
            }
            val tgtLang = when (speaker) {
                ActiveSpeaker.SPEAKER_A -> prefs.conversationLangB
                ActiveSpeaker.SPEAKER_B -> prefs.conversationLangA
                else -> prefs.targetLang
            }

            val resolvedSourceKnown = if (srcLang == SupportedLanguages.AUTO_DETECT) {
                translationEngine.detectLanguage(partial)?.code
            } else {
                srcLang
            }

            // Only run interim translation automatically if packs are already on device
            val modelsReady = resolvedSourceKnown != null &&
                resolvedSourceKnown in downloadedModels.value &&
                tgtLang in downloadedModels.value
            if (!modelsReady) return@launch

            val result = translationEngine.translate(
                text = partial,
                sourceLang = srcLang,
                targetLang = tgtLang,
                wifiOnly = prefs.wifiOnlyDownloads
            )
            result.onSuccess { res ->
                when (speaker) {
                    ActiveSpeaker.SPEAKER_A -> _liveState.update {
                        it.copy(speakerATranslated = res.translatedText)
                    }
                    ActiveSpeaker.SPEAKER_B -> _liveState.update {
                        it.copy(speakerBTranslated = res.translatedText)
                    }
                    else -> _liveState.update {
                        it.copy(
                            translatedText = res.translatedText,
                            detectedSourceLang = res.resolvedSourceLang,
                            detectionConfidence = res.confidence
                        )
                    }
                }
            }
        }
    }

    private fun handleFinalSpeech(finalText: String) {
        partialTranslateJob?.cancel()
        val speaker = _liveState.value.activeSpeaker
        val prefs = preferences.value
        val srcLang = when (speaker) {
            ActiveSpeaker.SPEAKER_A -> prefs.conversationLangA
            ActiveSpeaker.SPEAKER_B -> prefs.conversationLangB
            else -> prefs.sourceLang
        }
        val tgtLang = when (speaker) {
            ActiveSpeaker.SPEAKER_A -> prefs.conversationLangB
            ActiveSpeaker.SPEAKER_B -> prefs.conversationLangA
            else -> prefs.targetLang
        }
        val mode = if (speaker == ActiveSpeaker.SPEAKER_A || speaker == ActiveSpeaker.SPEAKER_B) {
            "CONVERSATION"
        } else {
            "LIVE"
        }
        if (speaker == ActiveSpeaker.SPEAKER_A || speaker == ActiveSpeaker.SPEAKER_B) {
            _liveState.update { it.copy(activeSpeaker = ActiveSpeaker.NONE) }
        }
        translateAndPersist(
            text = finalText,
            sourceLang = srcLang,
            targetLang = tgtLang,
            speaker = speaker,
            mode = mode
        )
    }

    private fun translateAndPersist(
        text: String,
        sourceLang: String,
        targetLang: String,
        speaker: ActiveSpeaker,
        mode: String
    ) {
        val prefs = preferences.value
        viewModelScope.launch {
            _liveState.update { it.copy(isTranslating = true, statusError = null) }
            val result = translationEngine.translate(
                text = text,
                sourceLang = sourceLang,
                targetLang = targetLang,
                wifiOnly = prefs.wifiOnlyDownloads,
                onPackDownloading = {
                    _liveState.update { it.copy(isDownloadingNeededPack = true) }
                }
            )
            _liveState.update { it.copy(isTranslating = false, isDownloadingNeededPack = false) }
            result.onSuccess { res ->
                val entry = TranslationEntry(
                    sourceText = text,
                    translatedText = res.translatedText,
                    sourceLang = res.resolvedSourceLang,
                    targetLang = targetLang,
                    confidence = res.confidence,
                    mode = mode,
                    timestamp = System.currentTimeMillis()
                )
                val insertedId = translationRepo.saveTranslation(entry)
                val saved = entry.copy(id = insertedId)

                when (speaker) {
                    ActiveSpeaker.SPEAKER_A -> _liveState.update {
                        it.copy(
                            speakerASource = text,
                            speakerATranslated = res.translatedText,
                            sessionFeed = (listOf(saved) + it.sessionFeed).take(12)
                        )
                    }
                    ActiveSpeaker.SPEAKER_B -> _liveState.update {
                        it.copy(
                            speakerBSource = text,
                            speakerBTranslated = res.translatedText,
                            sessionFeed = (listOf(saved) + it.sessionFeed).take(12)
                        )
                    }
                    else -> _liveState.update {
                        it.copy(
                            sourceText = text,
                            translatedText = res.translatedText,
                            detectedSourceLang = res.resolvedSourceLang,
                            detectionConfidence = res.confidence,
                            lastSavedEntryId = insertedId,
                            lastSavedFavorite = false,
                            sessionFeed = (listOf(saved) + it.sessionFeed).take(12)
                        )
                    }
                }

                if (prefs.autoSpeak) {
                    speakText(res.translatedText, targetLang, "auto_${insertedId}")
                }
            }.onFailure { error ->
                val msg = error.localizedMessage ?: "Translation failed. Check language pack availability."
                _liveState.update { it.copy(statusError = msg) }
                _uiMessages.tryEmit(msg)
            }
        }
    }

    private fun retranslateCurrentIfPresent() {
        val text = _liveState.value.sourceText.trim()
        if (text.isEmpty()) return
        val prefs = preferences.value
        viewModelScope.launch {
            _liveState.update { it.copy(isTranslating = true) }
            val result = translationEngine.translate(
                text = text,
                sourceLang = prefs.sourceLang,
                targetLang = prefs.targetLang,
                wifiOnly = prefs.wifiOnlyDownloads,
                onPackDownloading = {
                    _liveState.update { it.copy(isDownloadingNeededPack = true) }
                }
            )
            _liveState.update { it.copy(isTranslating = false, isDownloadingNeededPack = false) }
            result.onSuccess { res ->
                _liveState.update {
                    it.copy(
                        translatedText = res.translatedText,
                        detectedSourceLang = res.resolvedSourceLang,
                        detectionConfidence = res.confidence,
                        statusError = null
                    )
                }
            }.onFailure { e ->
                _uiMessages.tryEmit(e.localizedMessage ?: "Unable to translate right now.")
            }
        }
    }

    fun downloadPack(code: String) {
        viewModelScope.launch {
            val res = translationEngine.downloadModel(code, preferences.value.wifiOnlyDownloads)
            res.onSuccess {
                _uiMessages.tryEmit("${SupportedLanguages.displayName(code)} pack ready offline.")
            }.onFailure { e ->
                _uiMessages.tryEmit(e.localizedMessage ?: "Download failed. Check your connection.")
            }
        }
    }

    fun deletePack(code: String) {
        viewModelScope.launch {
            val res = translationEngine.deleteModel(code)
            res.onSuccess {
                _uiMessages.tryEmit("${SupportedLanguages.displayName(code)} pack removed.")
            }.onFailure { e ->
                _uiMessages.tryEmit(e.localizedMessage ?: "Could not remove pack.")
            }
        }
    }

    fun speakText(text: String, languageCode: String, utteranceId: String = UUID.randomUUID().toString()) {
        if (speakingId.value == utteranceId) {
            ttsManager.stop()
            return
        }
        ttsManager.speak(
            text = text,
            languageCode = languageCode,
            utteranceId = utteranceId,
            speechRate = preferences.value.speechRate,
            onError = { msg -> _uiMessages.tryEmit(msg) }
        )
    }

    fun stopSpeaking() {
        ttsManager.stop()
    }

    fun toggleCurrentFavorite() {
        val id = _liveState.value.lastSavedEntryId ?: return
        val nextFav = !_liveState.value.lastSavedFavorite
        _liveState.update { it.copy(lastSavedFavorite = nextFav) }
        viewModelScope.launch {
            translationRepo.toggleFavorite(id, nextFav)
            _liveState.update { state ->
                state.copy(
                    sessionFeed = state.sessionFeed.map {
                        if (it.id == id) it.copy(isFavorite = nextFav) else it
                    }
                )
            }
        }
    }

    fun toggleEntryFavorite(entry: TranslationEntry) {
        val nextFav = !entry.isFavorite
        viewModelScope.launch {
            translationRepo.toggleFavorite(entry.id, nextFav)
            _liveState.update { state ->
                state.copy(
                    lastSavedFavorite = if (state.lastSavedEntryId == entry.id) nextFav else state.lastSavedFavorite,
                    sessionFeed = state.sessionFeed.map {
                        if (it.id == entry.id) it.copy(isFavorite = nextFav) else it
                    }
                )
            }
        }
    }

    fun deleteHistoryEntry(id: Long) {
        viewModelScope.launch {
            translationRepo.delete(id)
            _liveState.update { state ->
                state.copy(
                    sessionFeed = state.sessionFeed.filterNot { it.id == id },
                    lastSavedEntryId = if (state.lastSavedEntryId == id) null else state.lastSavedEntryId
                )
            }
        }
    }

    fun clearNonFavoriteHistory() {
        viewModelScope.launch {
            translationRepo.clearNonFavorites()
            _liveState.update { state ->
                state.copy(sessionFeed = state.sessionFeed.filter { it.isFavorite })
            }
            _uiMessages.tryEmit("History cleared (favorites kept).")
        }
    }

    fun notifyMessage(msg: String) {
        _uiMessages.tryEmit(msg)
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.release()
        ttsManager.release()
        translationEngine.close()
    }
}
