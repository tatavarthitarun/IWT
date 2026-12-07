package com.tatav.iwt.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import com.tatav.iwt.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Verifies the core workout control state transition observed during exploration:
 *   idle (Start) -> running (Pause + End Workout) -> idle (Start).
 * This asserts the *correct resulting state*, not merely that a tap did not crash.
 */
@RunWith(AndroidJUnit4::class)
class WorkoutControlTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    // Starting a workout requests POST_NOTIFICATIONS; granting it up-front stops the system
    // permission dialog from stealing the window mid-test (which otherwise makes the Compose
    // hierarchy unreachable). Self-contained — no external `adb grant` needed.
    @get:Rule
    val permissionRule: GrantPermissionRule =
        GrantPermissionRule.grant(android.Manifest.permission.POST_NOTIFICATIONS)

    @Test
    fun startingWorkout_showsPauseAndEnd_thenEndingReturnsToIdle() {
        composeTestRule.goToHome()

        // Start the workout.
        composeTestRule.onNodeWithContentDescription("Start").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithContentDescription("End Workout")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Running state: Pause + End Workout controls are present.
        composeTestRule.onNodeWithContentDescription("Pause").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("End Workout").assertIsDisplayed()

        // End the workout.
        composeTestRule.onNodeWithContentDescription("End Workout").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithContentDescription("Start")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Back to idle.
        composeTestRule.onNodeWithContentDescription("Start").assertIsDisplayed()
    }

    @Test
    fun pausingWorkout_swapsToResume_andResumingSwapsBackToPause() {
        composeTestRule.goToHome()

        composeTestRule.onNodeWithContentDescription("Start").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithContentDescription("Pause")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Pause -> control becomes "Resume" (End Workout stays available).
        composeTestRule.onNodeWithContentDescription("Pause").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithContentDescription("Resume")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithContentDescription("Resume").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("End Workout").assertIsDisplayed()

        // Resume -> control swaps back to "Pause".
        composeTestRule.onNodeWithContentDescription("Resume").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithContentDescription("Pause")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithContentDescription("Pause").assertIsDisplayed()

        // Clean up: end the workout so the next test starts idle.
        composeTestRule.onNodeWithContentDescription("End Workout").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithContentDescription("Start")
                .fetchSemanticsNodes().isNotEmpty()
        }
    }
}
