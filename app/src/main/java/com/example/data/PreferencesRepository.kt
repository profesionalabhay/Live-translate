package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.google.mlkit.nl.translate.TranslateLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TranslatorPreferences(
    val sourceLang: String = SupportedLanguages.AUTO_DETECT,
    val targetLang: String = TranslateLanguage.SPANISH,
    val conversationLangA: String = TranslateLanguage.ENGLISH,
    val conversationLangB: String = TranslateLanguage.SPANISH,
    val continuousListening: Boolean = true,
    val autoSpeak: Boolean = false,
    val preferOfflineSpeech: Boolean = false,
    val wifiOnlyDownloads: Boolean = false,
    val speechRate: Float = 1.0f,
    val flipTopCard: Boolean = true
)

class PreferencesRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _preferences = MutableStateFlow(load())
    val preferences: StateFlow<TranslatorPreferences> = _preferences.asStateFlow()

    private fun load(): TranslatorPreferences = TranslatorPreferences(
        sourceLang = prefs.getString(KEY_SOURCE, SupportedLanguages.AUTO_DETECT)
            ?: SupportedLanguages.AUTO_DETECT,
        targetLang = prefs.getString(KEY_TARGET, TranslateLanguage.SPANISH)
            ?: TranslateLanguage.SPANISH,
        conversationLangA = prefs.getString(KEY_CONV_A, TranslateLanguage.ENGLISH)
            ?: TranslateLanguage.ENGLISH,
        conversationLangB = prefs.getString(KEY_CONV_B, TranslateLanguage.SPANISH)
            ?: TranslateLanguage.SPANISH,
        continuousListening = prefs.getBoolean(KEY_CONTINUOUS, true),
        autoSpeak = prefs.getBoolean(KEY_AUTO_SPEAK, false),
        preferOfflineSpeech = prefs.getBoolean(KEY_OFFLINE_STT, false),
        wifiOnlyDownloads = prefs.getBoolean(KEY_WIFI_ONLY, false),
        speechRate = prefs.getFloat(KEY_SPEECH_RATE, 1.0f),
        flipTopCard = prefs.getBoolean(KEY_FLIP_TOP, true)
    )

    fun update(transform: (TranslatorPreferences) -> TranslatorPreferences) {
        val next = transform(_preferences.value)
        _preferences.value = next
        prefs.edit()
            .putString(KEY_SOURCE, next.sourceLang)
            .putString(KEY_TARGET, next.targetLang)
            .putString(KEY_CONV_A, next.conversationLangA)
            .putString(KEY_CONV_B, next.conversationLangB)
            .putBoolean(KEY_CONTINUOUS, next.continuousListening)
            .putBoolean(KEY_AUTO_SPEAK, next.autoSpeak)
            .putBoolean(KEY_OFFLINE_STT, next.preferOfflineSpeech)
            .putBoolean(KEY_WIFI_ONLY, next.wifiOnlyDownloads)
            .putFloat(KEY_SPEECH_RATE, next.speechRate)
            .putBoolean(KEY_FLIP_TOP, next.flipTopCard)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "voxbridge_prefs"
        const val KEY_SOURCE = "source_lang"
        const val KEY_TARGET = "target_lang"
        const val KEY_CONV_A = "conv_lang_a"
        const val KEY_CONV_B = "conv_lang_b"
        const val KEY_CONTINUOUS = "continuous_listening"
        const val KEY_AUTO_SPEAK = "auto_speak"
        const val KEY_OFFLINE_STT = "prefer_offline_stt"
        const val KEY_WIFI_ONLY = "wifi_only_downloads"
        const val KEY_SPEECH_RATE = "speech_rate"
        const val KEY_FLIP_TOP = "flip_top_card"
    }
}
