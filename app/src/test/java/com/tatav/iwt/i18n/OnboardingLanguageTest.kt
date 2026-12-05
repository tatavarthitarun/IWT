package com.tatav.iwt.i18n

import org.junit.Assert.assertEquals
import org.junit.Test

class OnboardingLanguageTest {
    @Test fun phoneLanguageWeTranslateIsSelectedWhenNothingPicked() {
        assertEquals(AppLanguage.HINDI, AppLanguage.onboardingChoice(AppLanguage.SYSTEM, "hi"))
        assertEquals(AppLanguage.TELUGU, AppLanguage.onboardingChoice(AppLanguage.SYSTEM, "te"))
        assertEquals(AppLanguage.JAPANESE, AppLanguage.onboardingChoice(AppLanguage.SYSTEM, "ja-JP"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.onboardingChoice(AppLanguage.SYSTEM, "en"))
    }

    @Test fun untranslatedOrMissingPhoneLanguageFallsBackToEnglish() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.onboardingChoice(AppLanguage.SYSTEM, "fr"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.onboardingChoice(AppLanguage.SYSTEM, ""))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.onboardingChoice(AppLanguage.SYSTEM, null))
    }

    @Test fun languagePickedInTheAppWinsOverThePhone() {
        assertEquals(AppLanguage.JAPANESE, AppLanguage.onboardingChoice(AppLanguage.JAPANESE, "hi"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.onboardingChoice(AppLanguage.ENGLISH, "te"))
    }

    @Test fun chipsAreTheFourRealLanguagesInOrder() {
        assertEquals(
            listOf(AppLanguage.ENGLISH, AppLanguage.HINDI, AppLanguage.TELUGU, AppLanguage.JAPANESE),
            AppLanguage.choices,
        )
        assertEquals(listOf("English", "हिन्दी", "తెలుగు", "日本語"), AppLanguage.choices.map { it.nativeName })
    }
}
