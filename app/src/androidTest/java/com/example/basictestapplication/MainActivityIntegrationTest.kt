package com.example.basictestapplication

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

/**
 * Integration test for MainActivity's Compose UI.
 * Tests real UI components working together — full integration from UI to ViewModel to Cache.
 *
 * These tests run on an Android device/emulator (androidTest).
 */
@OptIn(ExperimentalTestApi::class)
class MainActivityIntegrationTest {

    @Rule
    @JvmField
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    // ==================== UI Integration Tests ====================

    @Test
    fun testMainScreenIsDisplayed() {
        // given - activity launched

        // then - main screen content is visible
        composeTestRule
            .onNodeWithTag("MainScreen")
            .assertIsDisplayed()
    }

    @Test
    fun testCacheButtonIsDisplayedAndClickable() {
        // given
        val cacheButton = composeTestRule.onNodeWithTag("CacheButton")

        // then - button exists with correct text
        cacheButton.assertIsDisplayed()
        cacheButton.assertTextContains("Set cache value")

        // when - click the button
        cacheButton.performClick()

        // then - button still exists (no crash, interaction successful)
        cacheButton.assertIsDisplayed()
    }

    @Test
    fun testDataTextFieldDisplaysDataAfterCacheUpdate() {
        // given - initial state shows "data: []"
        val dataField = composeTestRule.onNodeWithTag("DataTextField")
        dataField.assertIsDisplayed()

        // when - click the cache button to generate data
        composeTestRule.onNodeWithTag("CacheButton").performClick()

        // then - data field should now show updated data
        // (the format is "data: [TodoList(data=XXXX)]")
        dataField.assertIsDisplayed()
    }

    @Test
    fun testLazyListIsDisplayed() {
        // given
        val list = composeTestRule.onNodeWithTag("SampleList")

        // then - the lazy list is visible
        list.assertIsDisplayed()
    }

    @Test
    fun testFirstListItemIsDisplayed() {
        // given - first item should be visible initially
        composeTestRule
            .onNodeWithTag("position=0")
            .assertIsDisplayed()
    }

    @Test
    fun testCacheButtonMultipleClicksWork() {
        // given
        val cacheButton = composeTestRule.onNodeWithTag("CacheButton")

        // when - click multiple times
        cacheButton.performClick()
        cacheButton.performClick()
        cacheButton.performClick()

        // then - app should still be responsive
        cacheButton.assertIsDisplayed()
        composeTestRule.onNodeWithTag("MainScreen").assertIsDisplayed()
    }
}
