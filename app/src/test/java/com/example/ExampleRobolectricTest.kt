package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.protocol.RemoteAction
import com.example.protocol.Tx20Command
import com.example.protocol.Tx20ServerMessage
import com.example.ui.components.DeveloperContactFooter
import com.example.ui.screens.DeveloperIntroScreen
import com.example.ui.screens.ModeSelectionScreen
import com.example.ui.theme.Tx20ProTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
    fun `read TX20 PRO app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("TX20 PRO", context.getString(R.string.app_name))
        assertEquals("SMART REMOTE & AIR MOUSE", context.getString(R.string.app_subtitle))
        assertEquals("Torikul Islam Tonmoy", context.getString(R.string.developer_name_exact))
    }

    @Test
    fun `developer intro displays exact Torikul Islam Tonmoy and facebook screenshot`() {
        composeRule.setContent {
            Tx20ProTheme {
                DeveloperIntroScreen(onContinue = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("DEVELOPED BY").assertIsDisplayed()
        composeRule.onNodeWithText("Torikul Islam Tonmoy").assertIsDisplayed()
        composeRule.onNodeWithTag("developer_fb_screenshot").assertIsDisplayed()
        composeRule.onNodeWithTag("enter_remote_button").assertIsDisplayed()
    }

    @Test
    fun `mode selection displays both Smartphone Remote and TV Box Receiver options`() {
        composeRule.setContent {
            Tx20ProTheme {
                ModeSelectionScreen(detectedIsTvBox = false, onSelectMode = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("select_remote_mode_card").assertIsDisplayed()
        composeRule.onNodeWithTag("select_receiver_mode_card").assertIsDisplayed()
        composeRule.onNodeWithText("Smartphone Remote Mode").assertIsDisplayed()
        composeRule.onNodeWithText("TV Box Receiver Mode").assertIsDisplayed()
    }

    @Test
    fun `developer footer shows clickable name and whatsapp button`() {
        composeRule.setContent {
            Tx20ProTheme {
                DeveloperContactFooter()
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("developer_facebook_link").assertIsDisplayed()
        composeRule.onNodeWithTag("developer_whatsapp_button").assertIsDisplayed()
    }

    @Test
    fun `unified protocol serializes and parses both client and receiver commands`() {
        val moveJson = Tx20Command.MouseMove(12.5f, -7.25f).toJsonLine()
        val parsedMove = Tx20Command.parseIncoming(moveJson)
        assertTrue(parsedMove is Tx20Command.MouseMove)
        assertEquals(12.5f, (parsedMove as Tx20Command.MouseMove).dx, 0.01f)

        val menuJson = Tx20Command.KeyAction(RemoteAction.MENU).toJsonLine()
        val parsedMenu = Tx20Command.parseIncoming(menuJson)
        assertTrue(parsedMenu is Tx20Command.KeyAction)
        assertEquals(RemoteAction.MENU, (parsedMenu as Tx20Command.KeyAction).action)

        val authJson = Tx20ServerMessage.authOkJson("TX20 Pro", "abc-123", 24, true)
        val authMsg = Tx20ServerMessage.parse(authJson)
        assertTrue(authMsg is Tx20ServerMessage.AuthOk)
        val ok = authMsg as Tx20ServerMessage.AuthOk
        assertEquals("TX20 Pro", ok.deviceName)
        assertEquals(24, ok.androidSdk)
        assertTrue(ok.accessibilityEnabled)
    }
}
