package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PreferencesManager
import com.example.ui.CurrencyUiState
import com.example.ui.UnitsUiState
import com.example.ui.screens.CurrencyScreen
import com.example.ui.screens.UnitsScreen
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w841dp-h701dp")
class FoldableSplitLayoutTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `currency screen splits into keypad and compare halves on Pixel Fold inner screen and swaps sides`() {
        var keypadOnRight by mutableStateOf(false)
        val initialState = CurrencyUiState(
            baseCurrency = "USD",
            targetCurrency = "EUR",
            inputAmount = "100",
            pinnedCurrencies = setOf("USD", "EUR", "GBP", "JPY")
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                Box(modifier = Modifier.size(width = 841.dp, height = 597.dp)) {
                    CurrencyScreen(
                        state = initialState.copy(isFoldableKeypadOnRight = keypadOnRight),
                        onBaseCurrencyChange = {},
                        onTargetCurrencyChange = {},
                        onSwap = {},
                        onKeypadPress = {},
                        onToggleSavePair = {},
                        onSyncRates = {},
                        isFoldableKeypadOnRight = keypadOnRight,
                        onToggleFoldablePanes = { keypadOnRight = !keypadOnRight }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()

        // Split layout is active; single-screen sub-tabs are hidden
        composeTestRule.onNodeWithTag("foldable_split_layout").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithTag("tab_keypad").fetchSemanticsNodes().size)

        // Both Keypad and Compare views are displayed simultaneously
        composeTestRule.onNodeWithTag("keypad_5").assertIsDisplayed()
        composeTestRule.onNodeWithTag("compare_item_GBP").assertIsDisplayed()

        val initialKeypadLeft = composeTestRule.onNodeWithTag("rate_display_card").getUnclippedBoundsInRoot().left
        val initialCompareLeft = composeTestRule.onNodeWithTag("currency_foldable_compare_header").getUnclippedBoundsInRoot().left
        assertTrue("Expected Keypad on left and Compare on right initially", initialKeypadLeft < initialCompareLeft)

        // Tap Swap Sides button
        composeTestRule.onNodeWithTag("btn_swap_currency_panes").performClick()
        composeTestRule.waitForIdle()

        assertTrue(keypadOnRight)
        val swappedKeypadLeft = composeTestRule.onNodeWithTag("rate_display_card").getUnclippedBoundsInRoot().left
        val swappedCompareLeft = composeTestRule.onNodeWithTag("currency_foldable_compare_header").getUnclippedBoundsInRoot().left
        assertTrue("Expected Compare on left and Keypad on right after swap", swappedCompareLeft < swappedKeypadLeft)
    }

    @Test
    fun `units screen splits into keypad and compare halves on Pixel Fold inner screen and swaps sides`() {
        var keypadOnRight by mutableStateOf(false)
        val unitsState = UnitsUiState()

        composeTestRule.setContent {
            MyApplicationTheme {
                Box(modifier = Modifier.size(width = 673.dp, height = 737.dp)) {
                    UnitsScreen(
                        state = unitsState,
                        onCategoryChange = {},
                        onFromUnitChange = {},
                        onToUnitChange = {},
                        onSwapUnits = {},
                        onKeypadPress = {},
                        onFromAmountClick = {},
                        onToAmountClick = {},
                        isFoldableKeypadOnRight = keypadOnRight,
                        onToggleFoldablePanes = { keypadOnRight = !keypadOnRight }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("foldable_split_layout").assertIsDisplayed()
        composeTestRule.onNodeWithTag("keypad_5").assertIsDisplayed()
        composeTestRule.onNodeWithTag("all_units_comparison_list").assertIsDisplayed()

        val initialCardLeft = composeTestRule.onNodeWithTag("unit_conversion_card").getUnclippedBoundsInRoot().left
        val initialCompareLeft = composeTestRule.onNodeWithTag("units_foldable_compare_header").getUnclippedBoundsInRoot().left
        assertTrue("Expected Units Keypad on left and Compare on right initially", initialCardLeft < initialCompareLeft)

        composeTestRule.onNodeWithTag("btn_swap_units_panes").performClick()
        composeTestRule.waitForIdle()

        assertTrue(keypadOnRight)
        val swappedCardLeft = composeTestRule.onNodeWithTag("unit_conversion_card").getUnclippedBoundsInRoot().left
        val swappedCompareLeft = composeTestRule.onNodeWithTag("units_foldable_compare_header").getUnclippedBoundsInRoot().left
        assertTrue("Expected Units Compare on left and Keypad on right after swap", swappedCompareLeft < swappedCardLeft)
    }

    @Test
    fun `foldable pane side preference persists across sessions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferencesManager(context)
        assertFalse(prefs.isFoldableKeypadOnRight())

        prefs.setFoldableKeypadOnRight(true)
        assertTrue(PreferencesManager(context).isFoldableKeypadOnRight())

        prefs.setFoldableKeypadOnRight(false)
        assertFalse(PreferencesManager(context).isFoldableKeypadOnRight())
    }
}
