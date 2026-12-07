package com.tatav.iwt.i18n

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

/** Languages the app is translated into. SYSTEM means follow the phone. */
enum class AppLanguage(val tag: String, val nativeName: String?) {
    SYSTEM("", null),
    ENGLISH("en", "English"),
    HINDI("hi", "हिन्दी"),
    TELUGU("te", "తెలుగు"),
    JAPANESE("ja", "日本語");

    companion object {
        private const val PREFS = "iwt_language"
        private const val KEY = "tag"
        const val LOG_TAG = "IwtTts"

        fun fromTag(tag: String?): AppLanguage {
            val lang = tag?.substringBefore('-')?.substringBefore('_').orEmpty()
            return entries.firstOrNull { it != SYSTEM && it.tag == lang } ?: SYSTEM
        }

        /** The four real languages, in the order the onboarding chips show them (everything except SYSTEM). */
        val choices: List<AppLanguage> get() = entries.filter { it != SYSTEM }

        /**
         * Which language chip is selected on onboarding page 1. A language picked in the app wins; with none picked
         * (SYSTEM, "follow the phone") the phone's language if we translate it, else English. Pure, so it is unit-tested.
         */
        fun onboardingChoice(selected: AppLanguage, deviceTag: String?): AppLanguage {
            if (selected != SYSTEM) return selected
            val device = fromTag(deviceTag)
            return if (device == SYSTEM) ENGLISH else device
        }

        /** The language picked in Settings (SYSTEM when none). */
        fun selected(): AppLanguage {
            val list = AppCompatDelegate.getApplicationLocales()
            return if (list.isEmpty) SYSTEM else fromTag(list[0]?.language)
        }

        fun select(context: Context, language: AppLanguage) {
            com.tatav.iwt.growth.IwtAnalytics.event(context, "language_chosen", "language" to language.tag.ifEmpty { "system" })
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, language.tag).apply()
            AppCompatDelegate.setApplicationLocales(
                if (language == SYSTEM) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(language.tag),
            )
        }

        /**
         * The language the app is showing right now (never SYSTEM): the Settings choice, else the phone
         * language when we have a translation for it, else English. On Android 12 and older a service started
         * without the Activity cannot see the AppCompat choice yet, so a copy is kept in preferences.
         */
        fun effective(context: Context): AppLanguage {
            val picked = selected()
            if (picked != SYSTEM) return picked
            if (Build.VERSION.SDK_INT < 33) {
                val saved = fromTag(context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, ""))
                if (saved != SYSTEM) return saved
            }
            val sys = fromTag(Resources.getSystem().configuration.locales[0].language)
            return if (sys == SYSTEM) ENGLISH else sys
        }

        /** A Context whose strings come from [locale] (so spoken cues match the voice language). */
        fun localizedContext(context: Context, locale: Locale): Context {
            val config = Configuration(context.resources.configuration).apply { setLocale(locale) }
            return context.createConfigurationContext(config)
        }

        /**
         * Picks a locale the voice can really speak and sets it. If the engine has no voice for [language],
         * falls back to English (Locale.US) so a Hindi sentence is never read by an English voice.
         */
        fun chooseVoice(tts: TextToSpeech, language: AppLanguage): VoiceChoice {
            val wanted = if (language == SYSTEM || language == ENGLISH) Locale.US else Locale.forLanguageTag(language.tag)
            val result = try { tts.isLanguageAvailable(wanted) } catch (e: Exception) { TextToSpeech.LANG_NOT_SUPPORTED }
            Log.i(LOG_TAG, "isLanguageAvailable(${wanted.toLanguageTag()}) = $result")
            if (result >= TextToSpeech.LANG_AVAILABLE) {
                val set = try { tts.setLanguage(wanted) } catch (e: Exception) { TextToSpeech.LANG_NOT_SUPPORTED }
                Log.i(LOG_TAG, "setLanguage(${wanted.toLanguageTag()}) = $set")
                if (set >= TextToSpeech.LANG_AVAILABLE) return VoiceChoice(wanted, missing = false)
            }
            tts.setLanguage(Locale.US)
            return VoiceChoice(Locale.US, missing = language != ENGLISH && language != SYSTEM)
        }

        /** Asks the phone's voice engine whether [language] has a voice (used by Settings). Calls back on the main thread. */
        fun probeVoice(context: Context, language: AppLanguage, onResult: (VoiceChoice) -> Unit): TextToSpeech {
            var engine: TextToSpeech? = null
            engine = TextToSpeech(context.applicationContext) { status ->
                val t = engine
                if (t != null && status == TextToSpeech.SUCCESS) {
                    onResult(chooseVoice(t, language))
                } else {
                    Log.w(LOG_TAG, "voice probe: engine init failed ($status)")
                    onResult(VoiceChoice(Locale.US, missing = language != ENGLISH && language != SYSTEM))
                }
                t?.shutdown()
            }
            return engine
        }
    }
}

/** [missing] is true when the chosen language has no installed voice and English is used instead. */
data class VoiceChoice(val locale: Locale, val missing: Boolean)
