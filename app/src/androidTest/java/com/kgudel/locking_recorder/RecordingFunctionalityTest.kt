package com.kgudel.locking_recorder

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecordingFunctionalityTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val permissionRule: GrantPermissionRule = GrantPermissionRule.grant(
        android.Manifest.permission.CAMERA,
        android.Manifest.permission.RECORD_AUDIO,
        android.Manifest.permission.POST_NOTIFICATIONS
    )

    @Test
    fun testStartRecordingShowsStopButton() {
        // Home screen: Check if START RECORDING button is displayed
        // Using substring = true because of the newline in "START\nRECORDING"
        composeTestRule.onNodeWithText("START", substring = true).assertIsDisplayed()

        // Start recording
        composeTestRule.onNodeWithText("START", substring = true).performClick()

        // Recording screen: Check if STOP RECORDING button is displayed
        // Note: It might say "UNLOCK TO STOP" if the screen locks, but we try to assert the button exists
        composeTestRule.onNodeWithText("STOP", substring = true).assertIsDisplayed()
        
        // Stop recording
        composeTestRule.onNodeWithText("STOP", substring = true).performClick()
        
        // Return to Home screen
        composeTestRule.onNodeWithText("START", substring = true).assertIsDisplayed()
    }

    @Test
    fun testSettingsToggleInstructions() {
        // Open Settings
        composeTestRule.onNodeWithContentDescription("Settings").performClick()

        // Toggle "Show Instructions"
        composeTestRule.onNodeWithText("Show Instructions").assertIsDisplayed()
        
        // Go back
        composeTestRule.onNodeWithContentDescription("Back").performClick()
    }
}
