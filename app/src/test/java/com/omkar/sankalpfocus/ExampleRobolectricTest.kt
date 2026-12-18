package com.omkar.sankalpfocus

import android.content.Context
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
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
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertTrue("Expected non-blank app_name", appName.isNotBlank())
    }

    @Test
    fun `launch main activity and navigate across all 4 tabs without crash`() {
        composeTestRule.waitForIdle()
        runCatching {
            composeTestRule.onNodeWithText("Later").performClick()
            composeTestRule.waitForIdle()
        }

        composeTestRule.onNodeWithTag("tab_focus").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Focus Command").assertExists()

        composeTestRule.onNodeWithTag("tab_dashboard").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Semester Dashboard").assertExists()

        composeTestRule.onNodeWithTag("tab_cabinet").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Cabinet & Rank").assertExists()

        composeTestRule.onNodeWithTag("tab_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Settings & Shield").assertExists()
    }
}
