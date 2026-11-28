package com.tawfiq.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class TawfiqUiAndNavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun dashboardDisplaysBrandingAndNavigatesBetweenTabs() {
        composeRule.onNodeWithText("TAWFIQ").assertIsDisplayed()
        composeRule.onNodeWithText("Quick Actions").assertIsDisplayed()

        composeRule.onNodeWithText("Terminal").performClick()
        composeRule.onNodeWithText("Terminal Integration").assertIsDisplayed()

        composeRule.onNodeWithText("Desktop").performClick()
        composeRule.onNodeWithText("Graphical Linux Desktop (XFCE + KeX)").assertIsDisplayed()

        composeRule.onNodeWithText("Settings").performClick()
        composeRule.onNodeWithText("Settings & Security Audit").assertIsDisplayed()

        composeRule.onNodeWithText("Dashboard").performClick()
        composeRule.onNodeWithText("Rooted & NetHunter").performClick()
        composeRule.onNodeWithText("Mode B · Rooted Compatibility").assertIsDisplayed()

        composeRule.onNodeWithText("Dashboard").performClick()
        composeRule.onNodeWithText("Native OS Research").performClick()
        composeRule.onNodeWithText("Mode C · Native Linux OS Research").assertIsDisplayed()

        composeRule.onNodeWithText("Dashboard").performClick()
        composeRule.onNodeWithText("File Manager (SAF)").performClick()
        composeRule.onNodeWithText("Safe File Management (SAF)").assertIsDisplayed()
    }
}
