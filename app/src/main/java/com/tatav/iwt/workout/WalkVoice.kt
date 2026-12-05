package com.tatav.iwt.workout

/** Who speaks the walk cues. PHONE = the phone's own text-to-speech; the others are recorded clips (free for everyone). */
enum class WalkVoice(val storageKey: String, /** Asset folder of the recorded voice; null for the phone voice. */ val assetFolder: String?) {
    PUCK("puck", "puck"),
    SULAFAT("sulafat", "sulafat"),
    PHONE("phone", null);

    val isRecorded: Boolean get() = assetFolder != null

    companion object {
        val DEFAULT = PUCK
        fun fromKey(key: String?): WalkVoice = entries.firstOrNull { it.storageKey == key } ?: DEFAULT
    }
}

/** Where recorded clips live. Pure Kotlin (JVM-tested): voice + language -> asset folder, language fallback. */
object VoiceClips {
    const val ROOT = "voice"
    /** Languages we have recordings for (the app also has these four translations). */
    val LANGUAGES = listOf("en", "hi", "te", "ja")
    const val FALLBACK_LANGUAGE = "en"

    /** Every clip a voice+language folder must hold: one per cue id, plus countdown 3, 2, 1. */
    val CLIP_KEYS: List<String> = CueScheduler.COUNTDOWN_NUMBERS.let { numbers ->
        CueId.entries.flatMap { id ->
            if (id == CueId.COUNTDOWN) numbers.map { SpokenCue(id, it).clipKey } else listOf(SpokenCue(id).clipKey)
        }
    }

    /** The clip language for an app language tag ("hi", "hi-IN", "") : itself when recorded, else English. */
    fun languageFor(tag: String?): String {
        val lang = tag?.substringBefore('-')?.substringBefore('_')?.lowercase().orEmpty()
        return if (lang in LANGUAGES) lang else FALLBACK_LANGUAGE
    }

    /** Asset folder for a recorded voice, or null for the phone voice. */
    fun folder(voice: WalkVoice, languageTag: String?): String? =
        voice.assetFolder?.let { "$ROOT/$it/${languageFor(languageTag)}" }

    fun assetPath(voice: WalkVoice, languageTag: String?, clipKey: String): String? =
        folder(voice, languageTag)?.let { "$it/$clipKey.ogg" }
}
