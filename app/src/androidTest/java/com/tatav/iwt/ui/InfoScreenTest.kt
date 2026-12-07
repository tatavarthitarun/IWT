package com.tatav.iwt.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tatav.iwt.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Verifies the Info tab's ExpandableInfoCard reveals its content only after the card is tapped.
 * Selectors use visible strings from InfoScreen.kt ("Privacy Policy" title + its content body),
 * so no source changes are needed.
 */
@RunWith(AndroidJUnit4::class)
class InfoScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun privacyPolicyCard_expandsToRevealContentOnTap() {
        composeTestRule.goToHome()
        composeTestRule.onNodeWithText("INFO").performClick()
        composeTestRule.waitForIdle()

        // Collapsed: title visible, content body not yet present.
        composeTestRule.onNodeWithText("Privacy Policy").assertIsDisplayed()
        val contentFragment = "Our app respects your privacy"
        assert(
            composeTestRule.onAllNodesWithText(contentFragment, substring = true)
                .fetchSemanticsNodes().isEmpty()
        ) { "Card content should be hidden before expansion" }

        // Tap to expand -> content body appears.
        composeTestRule.onNodeWithText("Privacy Policy").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText(contentFragment, substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText(contentFragment, substring = true).assertIsDisplayed()
    }
}
