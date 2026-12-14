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
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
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

    @Test
    fun `full keypad remains completely visible and scaled on small portrait screen with fee banner and saved pairs`() {
        val smallWidth = 320.dp
        val smallHeight = 464.dp
        val state = CurrencyUiState(
            baseCurrency = "USD",
            targetCurrency = "EUR",
            inputAmount = "250",
            feeEnabled = true,
            feePercent = 2.5,
            savedPairs = listOf(
                com.example.data.model.SavedCurrencyPairEntity(id = 1L, baseCurrency = "USD", targetCurrency = "EUR"),
                com.example.data.model.SavedCurrencyPairEntity(id = 2L, baseCurrency = "GBP", targetCurrency = "JPY")
            )
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                Box(modifier = Modifier.size(width = smallWidth, height = smallHeight)) {
                    CurrencyScreen(
                        state = state,
                        onBaseCurrencyChange = {},
                        onTargetCurrencyChange = {},
                        onSwap = {},
                        onKeypadPress = {},
                        onToggleSavePair = {},
                        onSyncRates = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()

        val allKeyTags = listOf(
            "keypad_1", "keypad_2", "keypad_3",
            "keypad_4", "keypad_5", "keypad_6",
            "keypad_7", "keypad_8", "keypad_9",
            "keypad_0", "keypad_.", "keypad_del"
        )
        for (tag in allKeyTags) {
            val node = composeTestRule.onNodeWithTag(tag)
            node.assertIsDisplayed()
            val bounds = node.getUnclippedBoundsInRoot()
            assertTrue("Expected $tag top >= 0dp, got ${bounds.top}", bounds.top >= 0.dp)
            assertTrue("Expected $tag bottom <= $smallHeight, got ${bounds.bottom}", bounds.bottom <= smallHeight + 1.dp)
            assertTrue("Expected $tag left >= 0dp, got ${bounds.left}", bounds.left >= 0.dp)
            assertTrue("Expected $tag right <= $smallWidth, got ${bounds.right}", bounds.right <= smallWidth + 1.dp)
            assertTrue("Expected usable key height (>= 28dp) for $tag, got ${bounds.height}", bounds.height >= 28.dp)
        }

        // Verify width also scaled proportionally when height was constrained on the small display
        val keypadBounds = composeTestRule.onNodeWithTag("keypad_view").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected keypad width (${keypadBounds.width}) to scale proportionally within container (${smallWidth - 24.dp})",
            keypadBounds.width < smallWidth - 24.dp
        )
    }

    @Test
    fun `full keypad remains completely visible on small portrait Units screen and compact landscape Currency screen`() {
        val portraitWidth = 360.dp
        val portraitHeight = 516.dp

        var showLandscape by mutableStateOf(false)

        composeTestRule.setContent {
            MyApplicationTheme {
                if (!showLandscape) {
                    Box(modifier = Modifier.size(width = portraitWidth, height = portraitHeight)) {
                        UnitsScreen(
                            state = UnitsUiState(),
                            onCategoryChange = {},
                            onFromUnitChange = {},
                            onToUnitChange = {},
                            onSwapUnits = {},
                            onKeypadPress = {},
                            onFromAmountClick = {},
                            onToAmountClick = {}
                        )
                    }
                } else {
                    Box(modifier = Modifier.size(width = 640.dp, height = 280.dp)) {
                        CurrencyScreen(
                            state = CurrencyUiState(
                                savedPairs = listOf(
                                    com.example.data.model.SavedCurrencyPairEntity(id = 1L, baseCurrency = "USD", targetCurrency = "EUR")
                                )
                            ),
                            onBaseCurrencyChange = {},
                            onTargetCurrencyChange = {},
                            onSwap = {},
                            onKeypadPress = {},
                            onToggleSavePair = {},
                            onSyncRates = {}
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()

        val bottomRowKeys = listOf("keypad_0", "keypad_.", "keypad_del")
        for (tag in bottomRowKeys) {
            val node = composeTestRule.onNodeWithTag(tag)
            node.assertIsDisplayed()
            val bounds = node.getUnclippedBoundsInRoot()
            assertTrue("Units portrait: expected $tag bottom <= $portraitHeight, got ${bounds.bottom}", bounds.bottom <= portraitHeight + 1.dp)
            assertTrue("Units portrait: expected usable key height (>= 32dp) for $tag, got ${bounds.height}", bounds.height >= 32.dp)
        }

        // Switch to compact phone landscape (640x280dp)
        showLandscape = true
        composeTestRule.waitForIdle()

        for (tag in listOf("keypad_1", "keypad_5", "keypad_9", "keypad_0", "keypad_.", "keypad_del")) {
            val node = composeTestRule.onNodeWithTag(tag)
            node.assertIsDisplayed()
            val bounds = node.getUnclippedBoundsInRoot()
            assertTrue("Compact landscape: expected $tag bottom <= 280dp, got ${bounds.bottom}", bounds.bottom <= 281.dp)
            assertTrue("Compact landscape: expected $tag right <= 640dp, got ${bounds.right}", bounds.right <= 641.dp)
            assertTrue("Compact landscape: expected usable key height (>= 28dp) for $tag, got ${bounds.height}", bounds.height >= 28.dp)
        }
    }
}

