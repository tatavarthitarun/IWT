package com.tatav.iwt.ui

import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tatav.iwt.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Verifies Settings checkbox toggles actually flip state (not just that the row exists).
 * Targets `Modifier.testTag(...)` ids added to the Warm Up / Cool Down checkboxes in
 * SettingsScreen.kt — the toggleable semantics let assertIsOff()/assertIsOn() read real state.
 *
 * Tests do NOT tap "Save", so persisted defaults (both off on a fresh install) are unchanged,
 * keeping this independent of test ordering. Each test also toggles back to leave state clean.
 */
@RunWith(AndroidJUnit4::class)
class SettingsInteractionTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private fun openSettings() {
        composeTestRule.goToHome()
        composeTestRule.onNodeWithContentDescription("Settings").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun warmUpCheckbox_togglesOnAndOff() {
        openSettings()

        val warmUp = composeTestRule.onNodeWithTag("settings_warmup_checkbox")
        warmUp.assertIsOff()
        warmUp.performClick()
        warmUp.assertIsOn()
        warmUp.performClick()
        warmUp.assertIsOff()
    }

    @Test
    fun coolDownCheckbox_togglesOnAndOff() {
        openSettings()

        val coolDown = composeTestRule.onNodeWithTag("settings_cooldown_checkbox")
        coolDown.assertIsOff()
        coolDown.performClick()
        coolDown.assertIsOn()
        coolDown.performClick()
        coolDown.assertIsOff()
    }

    @Test
    fun voiceAndHapticToggles_startOnAndCanBeToggled() {
        openSettings()

        // Both default to ON (UserSettings: voiceEnabled = true, hapticEnabled = true).
        val voice = composeTestRule.onNodeWithTag("settings_voice_checkbox")
        voice.assertIsOn()
        voice.performClick()
        voice.assertIsOff()
        voice.performClick()
        voice.assertIsOn()

        val haptic = composeTestRule.onNodeWithTag("settings_haptic_checkbox")
        haptic.assertIsOn()
        haptic.performClick()
        haptic.assertIsOff()
        haptic.performClick()
        haptic.assertIsOn()
    }

    @Test
    fun themeSelection_movesSelectedStateBetweenModes() {
        openSettings()

        // Selecting Dark marks it selected and unselects the others.
        composeTestRule.onNodeWithTag("theme_dark").performClick()
        composeTestRule.onNodeWithTag("theme_dark").assertIsSelected()
        composeTestRule.onNodeWithTag("theme_light").assertIsNotSelected()
        composeTestRule.onNodeWithTag("theme_system").assertIsNotSelected()

        // Selecting Light moves the selection.
        composeTestRule.onNodeWithTag("theme_light").performClick()
        composeTestRule.onNodeWithTag("theme_light").assertIsSelected()
        composeTestRule.onNodeWithTag("theme_dark").assertIsNotSelected()

        // Restore System so state is left clean.
        composeTestRule.onNodeWithTag("theme_system").performClick()
        composeTestRule.onNodeWithTag("theme_system").assertIsSelected()
    }
}
