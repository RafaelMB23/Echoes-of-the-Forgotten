package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.game.core.AppLanguage
import com.example.game.core.GameConfig
import com.example.game.core.GameDifficulty
import com.example.game.core.GameSettings
import com.example.game.engine.GameSimulation
import com.example.game.ui.MainMenuScreen
import com.example.game.ui.SettingsOverlay
import com.example.ui.theme.EchoesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w840dp-h440dp-land")
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app name matches Echoes of the Forgotten`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Echoes of the Forgotten", appName)
    }

    @Test
    fun `main menu displays logo centered options and invokes callbacks including exit`() {
        var playClicked = false
        var settingsClicked = false
        var exitClicked = false

        composeTestRule.setContent {
            EchoesTheme {
                MainMenuScreen(
                    hasStartedSession = false,
                    onPlayClick = { playClicked = true },
                    onSettingsClick = { settingsClicked = true },
                    onFoundationClick = {},
                    onExitClick = { exitClicked = true },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("game_logo_image").assertIsDisplayed()
        composeTestRule.onNodeWithTag("play_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("menu_settings_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("foundation_info_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("menu_exit_button").assertIsDisplayed().performClick()

        assertTrue(playClicked)
        assertTrue(settingsClicked)
        assertTrue(exitClicked)
    }

    @Test
    fun `options screen displays all tabs toggles language restores defaults and applies`() {
        var currentSettings = GameSettings()
        var closed = false

        composeTestRule.setContent {
            var state by remember { mutableStateOf(GameSettings()) }
            currentSettings = state
            EchoesTheme {
                SettingsOverlay(
                    settings = state,
                    onUpdateSettings = { transform ->
                        state = transform(state)
                        currentSettings = state
                    },
                    onResetControls = {
                        state = state.copy(controlScale = 1f, controlOpacity = 0.82f, controlBottomOffsetDp = 16f)
                        currentSettings = state
                    },
                    onRestoreDefaults = {
                        state = GameSettings(language = state.language)
                        currentSettings = state
                    },
                    onClose = { closed = true },
                )
            }
        }
        composeTestRule.waitForIdle()

        // Default Audio tab matches reference labels
        composeTestRule.onNodeWithText("OPÇÕES").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("80%").assertCountEquals(3)
        composeTestRule.onNodeWithText("70%").assertIsDisplayed()
        composeTestRule.onNodeWithTag("toggle_night_mode").performClick()
        composeTestRule.waitForIdle()
        assertFalse(currentSettings.nightMode)

        // Restore defaults returns nightMode to true
        composeTestRule.onNodeWithTag("restore_defaults_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(currentSettings.nightMode)
        assertEquals(0.80f, currentSettings.musicVolume, 0.001f)
        assertEquals(0.70f, currentSettings.ambientVolume, 0.001f)

        // Language tab switches to EN immediately
        composeTestRule.onNodeWithTag("settings_tab_language").performClick()
        composeTestRule.onNodeWithTag("lang_en").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppLanguage.EN, currentSettings.language)

        // Game tab changes difficulty
        composeTestRule.onNodeWithTag("settings_tab_game").performClick()
        composeTestRule.onNodeWithTag("difficulty_nightmare").performClick()
        composeTestRule.waitForIdle()
        assertEquals(GameDifficulty.NIGHTMARE, currentSettings.difficulty)

        // Apply button closes modal
        composeTestRule.onNodeWithTag("apply_settings_button").performClick()
        assertTrue(closed)
    }

    @Test
    fun `simulation respects difficulty and camera shake settings`() {
        val sim = GameSimulation()
        val nightmare = GameSettings(difficulty = GameDifficulty.NIGHTMARE, cameraShakeEnabled = false)
        sim.advanceFrame(GameConfig.FIXED_DT, 1140f, GameConfig.VIRTUAL_VIEW_HEIGHT, nightmare)
        assertEquals(GameDifficulty.NIGHTMARE.damageTakenMult, sim.physics.difficultyDamageMult, 0.001f)
        assertEquals(GameDifficulty.NIGHTMARE.echoGainMult, sim.physics.difficultyEchoMult, 0.001f)
        assertFalse(sim.camera.shakeEnabled)
    }
}
