package com.example.engine

import android.util.LruCache
import com.example.data.SupportedLanguages
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.languageid.LanguageIdentificationOptions
import com.google.mlkit.nl.languageid.LanguageIdentifier
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class DetectedLanguage(
    val code: String,
    val confidence: Float
)

data class TranslationResult(
    val translatedText: String,
    val resolvedSourceLang: String,
    val confidence: Float? = null,
    val usedOfflinePair: Boolean = true
)

class OfflineTranslationEngine {
    private val modelManager: RemoteModelManager = RemoteModelManager.getInstance()
    private val languageIdentifier: LanguageIdentifier = LanguageIdentification.getClient(
        LanguageIdentificationOptions.Builder()
            .setConfidenceThreshold(0.35f)
            .build()
    )

    private val translatorCache = object : LruCache<String, Translator>(6) {
        override fun entryRemoved(
            evicted: Boolean,
            key: String,
            oldValue: Translator,
            newValue: Translator?
        ) {
            if (evicted || newValue != oldValue) {
                oldValue.close()
            }
        }
    }
    private val cacheMutex = Mutex()

    private val _downloadedModels = MutableStateFlow<Set<String>>(emptySet())
    val downloadedModels: StateFlow<Set<String>> = _downloadedModels.asStateFlow()

    private val _downloadingModels = MutableStateFlow<Set<String>>(emptySet())
    val downloadingModels: StateFlow<Set<String>> = _downloadingModels.asStateFlow()

    private val _isRefreshingModels = MutableStateFlow(false)
    val isRefreshingModels: StateFlow<Boolean> = _isRefreshingModels.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    suspend fun refreshDownloadedModels() {
        _isRefreshingModels.value = true
        try {
            val models = modelManager.getDownloadedModels(TranslateRemoteModel::class.java).awaitResult()
            _downloadedModels.value = models.map { it.language }.toSet()
        } catch (e: Exception) {
            _lastError.value = e.localizedMessage ?: "Unable to read downloaded language packs."
        } finally {
            _isRefreshingModels.value = false
        }
    }

    suspend fun downloadModel(languageCode: String, wifiOnly: Boolean): Result<Unit> {
        val mlKitCode = SupportedLanguages.toTranslateLanguage(languageCode)
            ?: return Result.failure(IllegalArgumentException("Unsupported language: $languageCode"))
        _downloadingModels.update { it + mlKitCode }
        _lastError.value = null
        return try {
            val model = TranslateRemoteModel.Builder(mlKitCode).build()
            val conditionsBuilder = DownloadConditions.Builder()
            if (wifiOnly) conditionsBuilder.requireWifi()
            modelManager.download(model, conditionsBuilder.build()).awaitResult()
            _downloadedModels.update { it + mlKitCode }
            Result.success(Unit)
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: "Failed to download ${SupportedLanguages.displayName(mlKitCode)} pack."
            _lastError.value = msg
            Result.failure(e)
        } finally {
            _downloadingModels.update { it - mlKitCode }
        }
    }

    suspend fun deleteModel(languageCode: String): Result<Unit> {
        val mlKitCode = SupportedLanguages.toTranslateLanguage(languageCode)
            ?: return Result.failure(IllegalArgumentException("Unsupported language: $languageCode"))
        _lastError.value = null
        return try {
            val model = TranslateRemoteModel.Builder(mlKitCode).build()
            modelManager.deleteDownloadedModel(model).awaitResult()
            _downloadedModels.update { it - mlKitCode }
            cacheMutex.withLock {
                val keysToRemove = translatorCache.snapshot().keys.filter {
                    it.startsWith("${mlKitCode}_") || it.endsWith("_$mlKitCode")
                }
                keysToRemove.forEach { translatorCache.remove(it) }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: "Failed to remove language pack."
            _lastError.value = msg
            Result.failure(e)
        }
    }

    suspend fun detectLanguage(text: String): DetectedLanguage? {
        if (text.trim().length < 2) return null
        return try {
            val candidates = languageIdentifier.identifyPossibleLanguages(text).awaitResult()
            val best = candidates.firstOrNull {
                it.languageTag != "und" && SupportedLanguages.toTranslateLanguage(it.languageTag) != null
            } ?: return null
            val mapped = SupportedLanguages.toTranslateLanguage(best.languageTag) ?: return null
            DetectedLanguage(code = mapped, confidence = best.confidence)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun translate(
        text: String,
        sourceLang: String,
        targetLang: String,
        wifiOnly: Boolean,
        fallbackSourceLang: String = TranslateLanguage.ENGLISH,
        onPackDownloading: (() -> Unit)? = null
    ): Result<TranslationResult> {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Empty text"))
        }

        val targetCode = SupportedLanguages.toTranslateLanguage(targetLang)
            ?: return Result.failure(IllegalArgumentException("Unsupported target language"))

        var confidence: Float? = null
        val resolvedSource: String = if (sourceLang == SupportedLanguages.AUTO_DETECT) {
            val detected = detectLanguage(cleanText)
            confidence = detected?.confidence
            detected?.code ?: SupportedLanguages.toTranslateLanguage(fallbackSourceLang) ?: TranslateLanguage.ENGLISH
        } else {
            SupportedLanguages.toTranslateLanguage(sourceLang) ?: TranslateLanguage.ENGLISH
        }

        if (resolvedSource == targetCode) {
            return Result.success(
                TranslationResult(
                    translatedText = cleanText,
                    resolvedSourceLang = resolvedSource,
                    confidence = confidence,
                    usedOfflinePair = true
                )
            )
        }

        val needsDownload = resolvedSource !in _downloadedModels.value || targetCode !in _downloadedModels.value
        val key = "${resolvedSource}_$targetCode"
        val translator = cacheMutex.withLock {
            translatorCache.get(key) ?: run {
                val options = TranslatorOptions.Builder()
                    .setSourceLanguage(resolvedSource)
                    .setTargetLanguage(targetCode)
                    .build()
                Translation.getClient(options).also { translatorCache.put(key, it) }
            }
        }

        return try {
            if (needsDownload) {
                onPackDownloading?.invoke()
                val toMark = buildSet {
                    if (resolvedSource !in _downloadedModels.value) add(resolvedSource)
                    if (targetCode !in _downloadedModels.value) add(targetCode)
                }
                _downloadingModels.update { it + toMark }
                try {
                    val conditionsBuilder = DownloadConditions.Builder()
                    if (wifiOnly) conditionsBuilder.requireWifi()
                    translator.downloadModelIfNeeded(conditionsBuilder.build()).awaitResult()
                    _downloadedModels.update { it + resolvedSource + targetCode }
                } finally {
                    _downloadingModels.update { it - toMark }
                }
            }
            val output = translator.translate(cleanText).awaitResult()
            Result.success(
                TranslationResult(
                    translatedText = output,
                    resolvedSourceLang = resolvedSource,
                    confidence = confidence,
                    usedOfflinePair = true
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun clearError() {
        _lastError.value = null
    }

    fun close() {
        languageIdentifier.close()
        translatorCache.evictAll()
    }
}
