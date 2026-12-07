package com.tatav.iwt.ui

import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick

/**
 * Drives the app to the Home/Workout screen regardless of whether onboarding is showing.
 * Onboarding persistence (DataStore `onboardingComplete`) makes the start destination
 * state-dependent, so each test normalises to Home before asserting.
 *
 * Selectors are grounded in the live UI hierarchy captured during exploration:
 *   onboarding page 1 -> "Next", page 2 -> "Get Started", Home -> contentDescription "Start".
 */
fun ComposeTestRule.goToHome() {
    waitForIdle()
    if (onAllNodesWithText("Next").fetchSemanticsNodes().isNotEmpty()) {
        onNodeWithText("Next").performClick()
        waitForIdle()
    }
    if (onAllNodesWithText("Get Started").fetchSemanticsNodes().isNotEmpty()) {
        onNodeWithText("Get Started").performClick()
        waitForIdle()
    }
    waitUntil(timeoutMillis = 5_000) {
        onAllNodesWithContentDescription("Start").fetchSemanticsNodes().isNotEmpty()
    }
}
