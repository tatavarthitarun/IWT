package com.tatav.iwt.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tatav.iwt.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Compose UI tests for top-level navigation, generated from the explored flows:
 *   Onboarding -> Home, bottom-nav History/Info/Workout, gear -> Settings -> Back.
 */
@RunWith(AndroidJUnit4::class)
class NavigationFlowTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun launch_reachesHomeWorkoutScreen() {
        composeTestRule.goToHome()

        composeTestRule.onNodeWithContentDescription("Start").assertIsDisplayed()
        composeTestRule.onNodeWithText("Total Time Remaining").assertExists()
        composeTestRule.onNodeWithText("CURRENT PHASE").assertExists()
    }

    @Test
    fun bottomNav_switchesBetweenHistoryInfoAndWorkout() {
        composeTestRule.goToHome()

        composeTestRule.onNodeWithText("HISTORY").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("RECENT SESSIONS").assertExists()
        composeTestRule.onNodeWithText("TOTAL WORKOUTS").assertExists()

        composeTestRule.onNodeWithText("INFO").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Privacy Policy").assertExists()
        composeTestRule.onNodeWithText("Send Feedback").assertExists()

        composeTestRule.onNodeWithText("WORKOUT").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Start").assertIsDisplayed()
    }

    @Test
    fun settings_opensFromGear_showsOptions_andBackReturnsHome() {
        composeTestRule.goToHome()

        composeTestRule.onNodeWithContentDescription("Settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Session Length").assertExists()
        composeTestRule.onNodeWithText("Appearance").assertExists()
        composeTestRule.onNodeWithText("Workout Options").assertExists()

        composeTestRule.onNodeWithContentDescription("Back").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Start").assertIsDisplayed()
    }
}
