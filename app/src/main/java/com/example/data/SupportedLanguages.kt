package com.example.data

import com.google.mlkit.nl.translate.TranslateLanguage

data class LanguageInfo(
    val code: String,
    val englishName: String,
    val nativeName: String,
    val bcp47Locale: String,
    val isPopular: Boolean = false,
    val estimatedSizeMb: Int = 30
) {
    val isoDisplay: String
        get() = code.uppercase()
}

object SupportedLanguages {
    const val AUTO_DETECT = "auto"

    val all: List<LanguageInfo> = listOf(
        LanguageInfo(TranslateLanguage.ENGLISH, "English", "English", "en-US", isPopular = true, estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.SPANISH, "Spanish", "Español", "es-ES", isPopular = true, estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.FRENCH, "French", "Français", "fr-FR", isPopular = true, estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.GERMAN, "German", "Deutsch", "de-DE", isPopular = true, estimatedSizeMb = 31),
        LanguageInfo(TranslateLanguage.HINDI, "Hindi", "हिन्दी", "hi-IN", isPopular = true, estimatedSizeMb = 32),
        LanguageInfo(TranslateLanguage.JAPANESE, "Japanese", "日本語", "ja-JP", isPopular = true, estimatedSizeMb = 36),
        LanguageInfo(TranslateLanguage.CHINESE, "Chinese", "中文", "zh-CN", isPopular = true, estimatedSizeMb = 35),
        LanguageInfo(TranslateLanguage.ARABIC, "Arabic", "العربية", "ar-SA", isPopular = true, estimatedSizeMb = 31),
        LanguageInfo(TranslateLanguage.PORTUGUESE, "Portuguese", "Português", "pt-BR", isPopular = true, estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.ITALIAN, "Italian", "Italiano", "it-IT", isPopular = true, estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.KOREAN, "Korean", "한국어", "ko-KR", isPopular = true, estimatedSizeMb = 34),
        LanguageInfo(TranslateLanguage.RUSSIAN, "Russian", "Русский", "ru-RU", isPopular = true, estimatedSizeMb = 33),
        LanguageInfo(TranslateLanguage.AFRIKAANS, "Afrikaans", "Afrikaans", "af-ZA", estimatedSizeMb = 29),
        LanguageInfo(TranslateLanguage.ALBANIAN, "Albanian", "Shqip", "sq-AL", estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.BELARUSIAN, "Belarusian", "Беларуская", "be-BY", estimatedSizeMb = 31),
        LanguageInfo(TranslateLanguage.BENGALI, "Bengali", "বাংলা", "bn-IN", isPopular = true, estimatedSizeMb = 32),
        LanguageInfo(TranslateLanguage.BULGARIAN, "Bulgarian", "Български", "bg-BG", estimatedSizeMb = 31),
        LanguageInfo(TranslateLanguage.CATALAN, "Catalan", "Català", "ca-ES", estimatedSizeMb = 29),
        LanguageInfo(TranslateLanguage.CROATIAN, "Croatian", "Hrvatski", "hr-HR", estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.CZECH, "Czech", "Čeština", "cs-CZ", estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.DANISH, "Danish", "Dansk", "da-DK", estimatedSizeMb = 29),
        LanguageInfo(TranslateLanguage.DUTCH, "Dutch", "Nederlands", "nl-NL", isPopular = true, estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.ESPERANTO, "Esperanto", "Esperanto", "eo", estimatedSizeMb = 28),
        LanguageInfo(TranslateLanguage.ESTONIAN, "Estonian", "Eesti", "et-EE", estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.FINNISH, "Finnish", "Suomi", "fi-FI", estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.GALICIAN, "Galician", "Galego", "gl-ES", estimatedSizeMb = 29),
        LanguageInfo(TranslateLanguage.GEORGIAN, "Georgian", "ქართული", "ka-GE", estimatedSizeMb = 32),
        LanguageInfo(TranslateLanguage.GREEK, "Greek", "Ελληνικά", "el-GR", estimatedSizeMb = 31),
        LanguageInfo(TranslateLanguage.GUJARATI, "Gujarati", "ગુજરાતી", "gu-IN", estimatedSizeMb = 32),
        LanguageInfo(TranslateLanguage.HAITIAN_CREOLE, "Haitian Creole", "Kreyòl ayisyen", "ht-HT", estimatedSizeMb = 28),
        LanguageInfo(TranslateLanguage.HEBREW, "Hebrew", "עברית", "he-IL", estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.HUNGARIAN, "Hungarian", "Magyar", "hu-HU", estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.ICELANDIC, "Icelandic", "Íslenska", "is-IS", estimatedSizeMb = 29),
        LanguageInfo(TranslateLanguage.INDONESIAN, "Indonesian", "Bahasa Indonesia", "id-ID", isPopular = true, estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.IRISH, "Irish", "Gaeilge", "ga-IE", estimatedSizeMb = 29),
        LanguageInfo(TranslateLanguage.KANNADA, "Kannada", "ಕನ್ನಡ", "kn-IN", estimatedSizeMb = 32),
        LanguageInfo(TranslateLanguage.LATVIAN, "Latvian", "Latviešu", "lv-LV", estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.LITHUANIAN, "Lithuanian", "Lietuvių", "lt-LT", estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.MACEDONIAN, "Macedonian", "Македонски", "mk-MK", estimatedSizeMb = 31),
        LanguageInfo(TranslateLanguage.MALAY, "Malay", "Bahasa Melayu", "ms-MY", estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.MALTESE, "Maltese", "Malti", "mt-MT", estimatedSizeMb = 29),
        LanguageInfo(TranslateLanguage.MARATHI, "Marathi", "मराठी", "mr-IN", estimatedSizeMb = 32),
        LanguageInfo(TranslateLanguage.NORWEGIAN, "Norwegian", "Norsk", "nb-NO", estimatedSizeMb = 29),
        LanguageInfo(TranslateLanguage.PERSIAN, "Persian", "فارسی", "fa-IR", estimatedSizeMb = 31),
        LanguageInfo(TranslateLanguage.POLISH, "Polish", "Polski", "pl-PL", estimatedSizeMb = 31),
        LanguageInfo(TranslateLanguage.ROMANIAN, "Romanian", "Română", "ro-RO", estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.SLOVAK, "Slovak", "Slovenčina", "sk-SK", estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.SLOVENIAN, "Slovenian", "Slovenščina", "sl-SI", estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.SWAHILI, "Swahili", "Kiswahili", "sw-KE", estimatedSizeMb = 29),
        LanguageInfo(TranslateLanguage.SWEDISH, "Swedish", "Svenska", "sv-SE", estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.TAGALOG, "Tagalog", "Tagalog", "tl-PH", estimatedSizeMb = 29),
        LanguageInfo(TranslateLanguage.TAMIL, "Tamil", "தமிழ்", "ta-IN", estimatedSizeMb = 32),
        LanguageInfo(TranslateLanguage.TELUGU, "Telugu", "తెలుగు", "te-IN", estimatedSizeMb = 32),
        LanguageInfo(TranslateLanguage.THAI, "Thai", "ไทย", "th-TH", isPopular = true, estimatedSizeMb = 32),
        LanguageInfo(TranslateLanguage.TURKISH, "Turkish", "Türkçe", "tr-TR", isPopular = true, estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.UKRAINIAN, "Ukrainian", "Українська", "uk-UA", estimatedSizeMb = 31),
        LanguageInfo(TranslateLanguage.URDU, "Urdu", "اردو", "ur-PK", estimatedSizeMb = 31),
        LanguageInfo(TranslateLanguage.VIETNAMESE, "Vietnamese", "Tiếng Việt", "vi-VN", isPopular = true, estimatedSizeMb = 30),
        LanguageInfo(TranslateLanguage.WELSH, "Welsh", "Cymraeg", "cy-GB", estimatedSizeMb = 29)
    )

    private val byCode: Map<String, LanguageInfo> = all.associateBy { it.code.lowercase() }

    fun findByCode(code: String): LanguageInfo? {
        val normalized = code.lowercase()
        byCode[normalized]?.let { return it }
        val base = normalized.substringBefore('-').substringBefore('_')
        if (base == "fil") return byCode[TranslateLanguage.TAGALOG]
        if (base == "iw") return byCode[TranslateLanguage.HEBREW]
        if (base == "in") return byCode[TranslateLanguage.INDONESIAN]
        if (base == "nb" || base == "nn") return byCode[TranslateLanguage.NORWEGIAN]
        return byCode[base]
    }

    fun displayName(code: String): String {
        if (code == AUTO_DETECT) return "Auto-detect"
        return findByCode(code)?.englishName ?: code.uppercase()
    }

    fun isoLabel(code: String): String {
        if (code == AUTO_DETECT) return "AUTO"
        return findByCode(code)?.isoDisplay ?: code.take(2).uppercase()
    }

    fun toTranslateLanguage(code: String): String? {
        val info = findByCode(code) ?: return null
        return TranslateLanguage.fromLanguageTag(info.code)
    }

    fun toBcp47Locale(code: String): String {
        return findByCode(code)?.bcp47Locale ?: code
    }
}
