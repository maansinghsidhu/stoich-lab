package com.northfield.stoichlab

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StoichLabUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun coldLaunchWorkbenchNavigationAndProPreviewFlow() {
        // Stoich Workbench initial populated state
        composeRule.onNodeWithTag("tag_rail_formula_mass").assertIsDisplayed()
        composeRule.onNodeWithTag("tag_molar_mass_value").assertIsDisplayed()
        composeRule.onNodeWithTag("tag_balanced_equation").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tag_limiting_badge").performScrollTo().assertIsDisplayed()

        // Titration Lab navigation + interactive Canvas
        composeRule.onNodeWithTag("tag_nav_titration").performClick()
        composeRule.onNodeWithTag("tag_titration_eq_summary").assertIsDisplayed()
        composeRule.onNodeWithTag("tag_titration_canvas").assertIsDisplayed()

        // Orbital Lab navigation + Bohr Canvas
        composeRule.onNodeWithTag("tag_nav_orbitals").performClick()
        composeRule.onNodeWithTag("tag_selected_element_title").assertIsDisplayed()
        composeRule.onNodeWithTag("tag_bohr_canvas").assertIsDisplayed()

        // Workbooks + Debug Pro Preview + Pro Paywall Sheet
        composeRule.onNodeWithTag("tag_nav_workbooks").performClick()
        composeRule.onNodeWithTag("tag_debug_pro_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("tag_open_pro_sheet_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("tag_pro_sheet_title").assertIsDisplayed()
    }
}
