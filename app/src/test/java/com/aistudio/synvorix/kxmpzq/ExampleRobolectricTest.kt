package com.aistudio.synvorix.kxmpzq

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import java.util.Calendar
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
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("APEX", appName)
    }

    @Test
    fun `app opens directly to command center and all 7 tabs, music subtabs, vault, and back navigation work`() {
        composeTestRule.waitForIdle()
        // App must open straight to Command Center with zero login wall & live 12-hour AM/PM clock + full date
        composeTestRule.onNodeWithText("APEX COMMAND").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_clock_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_clock_time")
            .assertIsDisplayed()
            .assert(
                SemanticsMatcher("12-hour AM/PM time with 00-59 seconds") { node ->
                    val txt = node.config[SemanticsProperties.Text].joinToString("") { it.text }
                    Regex("^(0[1-9]|1[0-2]):[0-5][0-9]:[0-5][0-9] (AM|PM)$").matches(txt)
                }
            )
        val currentYear = Calendar.getInstance().get(Calendar.YEAR).toString()
        composeTestRule.onNodeWithTag("live_clock_date")
            .assertIsDisplayed()
            .assert(
                SemanticsMatcher("Full Day, Date, Month, Year") { node ->
                    val txt = node.config[SemanticsProperties.Text].joinToString("") { it.text }
                    txt.contains(currentYear) && txt.contains(",")
                }
            )
        composeTestRule.onNodeWithTag("music_love_muse_card").assertDoesNotExist()

        // Tap Control pill in Home, verify Control Center + 10 tabs + BackHandler back to Command
        composeTestRule.onNodeWithTag("home_mode_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("📊 Control Center").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cc_tab_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("cc_save_api_key_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("music_love_muse_card").assertDoesNotExist()
        composeTestRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("APEX COMMAND").assertIsDisplayed()

        // Tap JARVIS pill in Home, verify JARVIS VOICE & AUTO + command input + BackHandler back to Command
        composeTestRule.onNodeWithTag("home_mode_2").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("JARVIS VOICE & AUTO").assertIsDisplayed()
        composeTestRule.onNodeWithTag("music_love_muse_card").assertDoesNotExist()
        composeTestRule.onAllNodes(hasScrollToIndexAction())[0].performScrollToIndex(2)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("jarvis_command_input").performScrollTo().performTextInput("YouTube खोलो")
        composeTestRule.onNodeWithTag("jarvis_run_button").performScrollTo().assertIsDisplayed()
        composeTestRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("APEX COMMAND").assertIsDisplayed()

        // Tap AI Key banner -> dialog opens -> close dialog
        composeTestRule.onNodeWithTag("command_ai_key_banner").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dialog_ai_studio_key_input").assertIsDisplayed()
        composeTestRule.onNodeWithText("Close").performClick()
        composeTestRule.waitForIdle()

        // Switch to Eye tab & toggle YouTube Radar subtab + test BackHandler returning to Vision subtab 0
        composeTestRule.onNodeWithTag("nav_tab_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("AI Eyes & Future Radar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("subtab_youtube_radar").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("scan_youtube_radar_button").performScrollTo().assertIsDisplayed()
        composeTestRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()

        // Switch to Army tab
        composeTestRule.onNodeWithTag("nav_tab_2").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("MULTI-AI ARMY").assertIsDisplayed()

        // Switch to Earn tab & tap Link A/C to jump directly to Vault Payments section
        composeTestRule.onNodeWithTag("nav_tab_3").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("AUTO-EARN ENGINE ∞").assertIsDisplayed()
        composeTestRule.onNodeWithTag("link_payout_account_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("save_payout_account_button").performScrollTo().assertIsDisplayed()

        // Switch to Music tab & verify Love Theme Studio + 3D Muse + Create, Link AI, and SEO Rank subtabs
        composeTestRule.onNodeWithTag("nav_tab_4").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("APEX LOVE MUSIC STUDIO 💕").assertIsDisplayed()
        composeTestRule.onNodeWithTag("music_love_muse_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("music_subtab_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("analyze_youtube_link_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("music_subtab_2").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("run_seo_optimizer_button").performScrollTo().assertIsDisplayed()

        // Switch to Voice tab (tab index 5)
        composeTestRule.onNodeWithTag("nav_tab_5").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("APEX VOICE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("music_love_muse_card").assertDoesNotExist()

        // Switch to Vault tab (tab index 6) & check Theme & Backup section + async export
        composeTestRule.onNodeWithTag("nav_tab_6").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("vault_tab_3").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("export_backup_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Back once returns to Vault API section (subtab 0), Back again returns to Home Command Center
        composeTestRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()
        composeTestRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("APEX COMMAND").assertIsDisplayed()

        // Scroll Command Center LazyColumn to ThemeSelectorStrip item (index 4), tap MAYA chip, then scroll back to top
        composeTestRule.onAllNodes(hasScrollToIndexAction())[0].performScrollToIndex(4)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("theme_chip_MAYA").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodes(hasScrollToIndexAction())[0].performScrollToIndex(0)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("APEX COMMAND").assertIsDisplayed()
    }
}
