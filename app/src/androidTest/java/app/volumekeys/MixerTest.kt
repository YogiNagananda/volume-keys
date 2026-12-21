package app.volumekeys

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class MixerTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    @Test fun mixerAvailableWithoutSetup() {
        ui.onNodeWithText("Media").assertIsDisplayed()
        ui.onNodeWithContentDescription("Media volume").assertExists()
        ui.onNodeWithText("In-call").performScrollTo().assertExists()
    }
    @Test fun settingsAndPrivacy() {
        ui.onNodeWithContentDescription("Settings").performClick()
        ui.onNodeWithText("Privacy").performScrollTo().performClick()
        ui.onNodeWithText("No tracking").performScrollTo().assertIsDisplayed()
        ui.onNodeWithContentDescription("Back").performClick()
        ui.onNodeWithText("Screen edge").performScrollTo().assertIsDisplayed()
    }
    @Test fun permissionExplanationCanBeDeclined() {
        org.junit.Assume.assumeFalse(android.provider.Settings.canDrawOverlays(ui.activity))
        ui.onNodeWithText("Enable").performScrollTo().performClick()
        ui.onNodeWithText("Use without floating buttons").performClick()
        ui.onNodeWithText("Media").assertIsDisplayed()
        assertFalse(KeysService.running.value)
    }
    @Test fun recreateKeepsSettingsAndDoesNotStartService() {
        ui.onNodeWithContentDescription("Settings").performClick()
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Screen edge").performScrollTo().assertIsDisplayed()
        assertFalse(KeysService.running.value)
    }
}
