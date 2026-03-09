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
        composeTestRule.onNodeWithText("START RECORDING").assertIsDisplayed()

        // Start recording
        composeTestRule.onNodeWithText("START RECORDING").performClick()

        // Recording screen: Check if STOP RECORDING button is displayed
        composeTestRule.onNodeWithText("STOP RECORDING").assertIsDisplayed()
        
        // Stop recording
        composeTestRule.onNodeWithText("STOP RECORDING").performClick()
        
        // Return to Home screen: Check if START RECORDING button is displayed again
        composeTestRule.onNodeWithText("START RECORDING").assertIsDisplayed()
    }

    @Test
    fun testSettingsToggleInstructions() {
        // Open Settings
        composeTestRule.onNodeWithContentDescription("Settings").performClick()

        // Toggle "Show Instructions" (it is on by default)
        composeTestRule.onNodeWithText("Show Instructions").assertIsDisplayed()
        
        // Go back
        composeTestRule.onNodeWithContentDescription("Back").performClick()
    }
}
