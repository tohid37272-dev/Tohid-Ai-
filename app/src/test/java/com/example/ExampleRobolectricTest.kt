package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.ui.TohidAiApp
import com.example.ui.model.tohidDrawerItems
import com.example.ui.theme.TohidAiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun appMetadataAndStringsMatchTohidAi() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Tohid AI", context.getString(R.string.app_name))
        assertEquals("TOHID AI", context.getString(R.string.brand_wordmark))
        assertEquals("আপনার কণ্ঠ, আমার জগৎ", context.getString(R.string.brand_tagline_bn))
        assertEquals("শুরু করুন", context.getString(R.string.status_start_bn))
        assertEquals(
            listOf(
                "Home",
                "AI Chat",
                "Voice Assistant",
                "Camera Vision",
                "Notes",
                "Web Search",
                "Termux Power",
                "Website Builder",
                "Android App Builder",
                "Settings",
                "About Tohid AI"
            ),
            tohidDrawerItems.map { it.title }
        )
    }

    @Test
    fun homeScreenDisplaysCoreBrandingControlsAndStateTransitions() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            TohidAiTheme {
                TohidAiApp()
            }
        }
        composeRule.mainClock.advanceTimeBy(150)

        // Verify Top Header & Tagline
        composeRule.onAllNodesWithText("TOHID AI").onFirst().assertIsDisplayed()
        composeRule.onAllNodesWithText("আপনার কণ্ঠ, আমার জগৎ").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("home_menu_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_mode_switch_button").assertIsDisplayed()

        // Verify Bottom Controls & Bengali Status
        composeRule.onNodeWithTag("home_sleep_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_stop_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_camera_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_voice_mic_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_chat_button").assertIsDisplayed()
        composeRule.onNodeWithText("শুরু করুন").assertIsDisplayed()

        // Toggle Sleep -> Sleeping ("বিশ্রাম মোড") and Stop -> Idle ("শুরু করুন")
        composeRule.onNodeWithTag("home_sleep_button").performClick()
        composeRule.mainClock.advanceTimeBy(150)
        composeRule.onNodeWithText("বিশ্রাম মোড").assertIsDisplayed()

        composeRule.onNodeWithTag("home_stop_button").performClick()
        composeRule.mainClock.advanceTimeBy(150)
        composeRule.onNodeWithText("শুরু করুন").assertIsDisplayed()
    }

    @Test
    fun navigateAcrossAllMainScreensFromHome() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            TohidAiTheme {
                TohidAiApp()
            }
        }
        composeRule.mainClock.advanceTimeBy(150)

        // Home -> Chat -> Send preview message
        composeRule.onNodeWithTag("home_chat_button").performClick()
        composeRule.mainClock.advanceTimeBy(350)
        composeRule.onNodeWithText("TOHID AI Chat").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_message_input").performTextInput("Hello TOHID!")
        composeRule.onNodeWithTag("chat_send_button").performClick()
        composeRule.mainClock.advanceTimeBy(150)
        composeRule.onNodeWithText("Hello TOHID!").assertIsDisplayed()

        // Back -> Home -> Camera Vision
        composeRule.onNodeWithTag("top_bar_back_button").performClick()
        composeRule.mainClock.advanceTimeBy(350)
        composeRule.onNodeWithTag("home_camera_button").performClick()
        composeRule.mainClock.advanceTimeBy(350)
        composeRule.onAllNodesWithText("Camera Vision").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("vision_capture_button").performClick()
        composeRule.mainClock.advanceTimeBy(150)
        composeRule.onNodeWithText("Frame Captured • Ready to Ask").assertIsDisplayed()

        // Back -> Home -> Voice Assistant (live status indicators + language toggle + stop button)
        composeRule.onNodeWithTag("top_bar_back_button").performClick()
        composeRule.mainClock.advanceTimeBy(350)
        composeRule.onNodeWithTag("home_expand_voice_button").performClick()
        composeRule.mainClock.advanceTimeBy(350)
        composeRule.onAllNodesWithText("Voice Assistant").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("voice_state_listening").assertIsDisplayed()
        composeRule.onNodeWithTag("voice_state_processing").assertIsDisplayed()
        composeRule.onNodeWithTag("voice_state_speaking").assertIsDisplayed()
        composeRule.onNodeWithTag("voice_center_orb_button").assertIsDisplayed()
        composeRule.onNodeWithTag("voice_lang_toggle").performClick()
        composeRule.mainClock.advanceTimeBy(150)
        composeRule.onNodeWithText("বাংলা (bn-BD)").assertIsDisplayed()
        composeRule.onNodeWithTag("voice_stop_button").assertIsDisplayed()
    }
}
