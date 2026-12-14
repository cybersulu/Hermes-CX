package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PreferencesManager
import com.example.data.model.UnitCategory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Hermes CX", appName)
  }

  @Test
  fun `test unit conversion pair recalled between sessions`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = PreferencesManager(context)

    // Session 1: User selects TEMPERATURE, Celsius to Fahrenheit
    prefs.setUnitPair(UnitCategory.TEMPERATURE, "c", "f")

    // Session 2: A new PreferencesManager instance reading stored preferences
    val newSessionPrefs = PreferencesManager(context)
    assertEquals(UnitCategory.TEMPERATURE, newSessionPrefs.getUnitCategory())
    assertEquals("c", newSessionPrefs.getUnitFrom(UnitCategory.TEMPERATURE))
    assertEquals("f", newSessionPrefs.getUnitTo(UnitCategory.TEMPERATURE))

    // User switches to MASS, Kilogram to Pound
    newSessionPrefs.setUnitPair(UnitCategory.MASS, "kg", "lb")

    // Session 3: Check that MASS selection is recalled
    val thirdSessionPrefs = PreferencesManager(context)
    assertEquals(UnitCategory.MASS, thirdSessionPrefs.getUnitCategory())
    assertEquals("kg", thirdSessionPrefs.getUnitFrom(UnitCategory.MASS))
    assertEquals("lb", thirdSessionPrefs.getUnitTo(UnitCategory.MASS))

    // Also verify previous category's pair was preserved
    assertEquals("c", thirdSessionPrefs.getUnitFrom(UnitCategory.TEMPERATURE))
    assertEquals("f", thirdSessionPrefs.getUnitTo(UnitCategory.TEMPERATURE))
  }

  @Test
  fun `main activity disables autorotation with nosensor orientation`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val activityInfo = context.packageManager.getActivityInfo(
      android.content.ComponentName(context, MainActivity::class.java),
      0
    )
    assertEquals(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_NOSENSOR, activityInfo.screenOrientation)
  }

  @get:org.junit.Rule
  val composeTestRule = androidx.compose.ui.test.junit4.createComposeRule()

  @Test
  fun `main activity launches with modern edge-to-edge configuration`() {
    org.robolectric.Robolectric.buildActivity(MainActivity::class.java).use { controller ->
      val activity = controller.setup().get()
      org.junit.Assert.assertFalse(activity.window.isNavigationBarContrastEnforced)
      assertEquals(
        android.content.pm.ActivityInfo.SCREEN_ORIENTATION_NOSENSOR,
        activity.requestedOrientation
      )
    }
  }

  @Test
  fun `theme wrapper applies all preset and custom color schemes consistently in light and dark modes`() {
    var mode by androidx.compose.runtime.mutableIntStateOf(1) // 1 = Light, 2 = Dark
    var colorId by androidx.compose.runtime.mutableStateOf("ocean")
    val customArgb = 0xFFD946EF.toInt()
    var capturedScheme: androidx.compose.material3.ColorScheme? = null

    composeTestRule.setContent {
      com.example.ui.theme.MyApplicationTheme(
        themeMode = mode,
        themeColorId = colorId,
        customThemeColor = customArgb
      ) {
        capturedScheme = androidx.compose.material3.MaterialTheme.colorScheme
      }
    }

    for (preset in com.example.ui.theme.PRESET_THEMES) {
      mode = 1
      colorId = preset.id
      composeTestRule.waitForIdle()
      assertEquals("Light primary mismatch for ${preset.id}", preset.lightScheme.primary, capturedScheme?.primary)
      assertEquals("Light background mismatch for ${preset.id}", preset.lightScheme.background, capturedScheme?.background)
      assertEquals("Light surfaceContainerHigh mismatch for ${preset.id}", preset.lightScheme.surfaceContainerHigh, capturedScheme?.surfaceContainerHigh)
      assertEquals("Light secondaryContainer mismatch for ${preset.id}", preset.lightScheme.secondaryContainer, capturedScheme?.secondaryContainer)

      mode = 2
      composeTestRule.waitForIdle()
      assertEquals("Dark primary mismatch for ${preset.id}", preset.darkScheme.primary, capturedScheme?.primary)
      assertEquals("Dark background mismatch for ${preset.id}", preset.darkScheme.background, capturedScheme?.background)
      assertEquals("Dark surfaceContainerHigh mismatch for ${preset.id}", preset.darkScheme.surfaceContainerHigh, capturedScheme?.surfaceContainerHigh)
      assertEquals("Dark secondaryContainer mismatch for ${preset.id}", preset.darkScheme.secondaryContainer, capturedScheme?.secondaryContainer)
    }

    // Custom theme verification in both Light and Dark modes
    val expectedCustomLight = com.example.ui.theme.generateCustomColorScheme(androidx.compose.ui.graphics.Color(customArgb), isDark = false)
    val expectedCustomDark = com.example.ui.theme.generateCustomColorScheme(androidx.compose.ui.graphics.Color(customArgb), isDark = true)

    mode = 1
    colorId = "custom"
    composeTestRule.waitForIdle()
    assertEquals(expectedCustomLight.primary, capturedScheme?.primary)
    assertEquals(expectedCustomLight.background, capturedScheme?.background)
    assertEquals(expectedCustomLight.secondaryContainer, capturedScheme?.secondaryContainer)

    mode = 2
    composeTestRule.waitForIdle()
    assertEquals(expectedCustomDark.primary, capturedScheme?.primary)
    assertEquals(expectedCustomDark.background, capturedScheme?.background)
    assertEquals(expectedCustomDark.secondaryContainer, capturedScheme?.secondaryContainer)
  }

  @Test
  fun `settings screen shows simplified Keypad and Compare labels in Foldable Inner Screen Layout section`() {
    var keypadOnRight by androidx.compose.runtime.mutableStateOf(false)

    composeTestRule.setContent {
      com.example.ui.theme.MyApplicationTheme {
        com.example.ui.screens.SettingsScreen(
          state = com.example.ui.CurrencyUiState(isFoldableKeypadOnRight = keypadOnRight),
          onCadenceChange = {},
          onThemeModeChange = {},
          onDecimalPlacesChange = {},
          onFeeToggle = {},
          onFeePercentChange = {},
          onFoldableKeypadSideChange = { keypadOnRight = it }
        )
      }
    }

    composeTestRule.waitForIdle()

    val leftChip = composeTestRule.onNode(
      hasTestTag("foldable_chip_keypad_left"),
      useUnmergedTree = false
    )
    val rightChip = composeTestRule.onNode(
      hasTestTag("foldable_chip_keypad_right"),
      useUnmergedTree = false
    )

    leftChip.performScrollTo()
    composeTestRule.waitForIdle()

    leftChip.assertTextEquals("Keypad | Compare")
    rightChip.assertTextEquals("Compare | Keypad")

    // Verify horizontal centering of text within each chip button
    val centeredChips = listOf(
      "theme_chip_System" to "System",
      "theme_chip_Light" to "Light",
      "theme_chip_Dark" to "Dark",
      "foldable_chip_keypad_left" to "Keypad | Compare",
      "foldable_chip_keypad_right" to "Compare | Keypad",
      "decimal_chip_2" to "2 decimals",
      "decimal_chip_3" to "3 decimals",
      "decimal_chip_4" to "4 decimals"
    )
    for ((chipTag, labelText) in centeredChips) {
      val chipNode = composeTestRule.onNode(hasTestTag(chipTag), useUnmergedTree = false)
      chipNode.performScrollTo()
      composeTestRule.waitForIdle()
      val chipBounds = chipNode.getUnclippedBoundsInRoot()
      val textBounds = composeTestRule
        .onNodeWithText(labelText, useUnmergedTree = true)
        .getUnclippedBoundsInRoot()
      val chipCenterX = (chipBounds.left.value + chipBounds.right.value) / 2f
      val textCenterX = (textBounds.left.value + textBounds.right.value) / 2f
      assertEquals(
        "Expected '$labelText' to be horizontally centered in $chipTag",
        chipCenterX,
        textCenterX,
        1.5f
      )
    }

    leftChip.performScrollTo()
    composeTestRule.waitForIdle()
    rightChip.performClick()
    composeTestRule.waitForIdle()
    org.junit.Assert.assertTrue(keypadOnRight)
  }

  @Test
  fun `currency and units input boxes apply appropriate thousand separator from phone locale settings`() {
    var activeLocale by androidx.compose.runtime.mutableStateOf(java.util.Locale.US)
    var showUnits by androidx.compose.runtime.mutableStateOf(false)

    composeTestRule.setContent {
      val baseConfig = androidx.compose.ui.platform.LocalConfiguration.current
      val localizedConfig = androidx.compose.runtime.remember(baseConfig, activeLocale) {
        android.content.res.Configuration(baseConfig).apply {
          setLocale(activeLocale)
        }
      }
      androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalConfiguration provides localizedConfig
      ) {
        com.example.ui.theme.MyApplicationTheme {
          if (!showUnits) {
            com.example.ui.screens.CurrencyScreen(
              state = com.example.ui.CurrencyUiState(
                baseCurrency = "USD",
                targetCurrency = "EUR",
                inputAmount = "1234567",
                activeInputSource = com.example.ui.ActiveInputSource.BASE,
                ratesMap = mapOf("USD" to 1.0, "EUR" to 2.0)
              ),
              onBaseCurrencyChange = {},
              onTargetCurrencyChange = {},
              onSwap = {},
              onKeypadPress = {},
              onToggleSavePair = {}
            )
          } else {
            com.example.ui.screens.UnitsScreen(
              state = com.example.ui.UnitsUiState(
                inputAmount = "1234567"
              ),
              onCategoryChange = {},
              onFromUnitChange = {},
              onToUnitChange = {},
              onSwapUnits = {},
              onKeypadPress = {},
              onFromAmountClick = {},
              onToAmountClick = {}
            )
          }
        }
      }
    }

    composeTestRule.waitForIdle()

    // US phone settings: comma thousand separator on both active and converted Currency boxes
    composeTestRule.onNodeWithText("1,234,567").assertExists()
    composeTestRule.onNodeWithText("2,469,134.00").assertExists()

    // Switch phone configuration locale to Germany: dot thousand separator & comma decimal separator
    activeLocale = java.util.Locale.GERMANY
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("1.234.567").assertExists()
    composeTestRule.onNodeWithText("2.469.134,00").assertExists()

    // Switch to Units screen under German locale: dot thousand separator
    showUnits = true
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("1.234.567").assertExists()

    // Switch Units screen back to US locale: comma thousand separator
    activeLocale = java.util.Locale.US
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("1,234,567").assertExists()
  }

  @Test
  fun `main activity edge to edge window never uses deprecated short edges cutout mode`() {
    org.robolectric.Robolectric.buildActivity(MainActivity::class.java).use { controller ->
      controller.setup()
      val cutoutMode = controller.get().window.attributes.layoutInDisplayCutoutMode
      org.junit.Assert.assertNotEquals(
        android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES,
        cutoutMode
      )
      org.junit.Assert.assertNotEquals(
        android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER,
        cutoutMode
      )
      assertEquals(
        android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS,
        cutoutMode
      )
    }
  }

  @Test
  fun `settings refresh frequency defaults to on app launch and shows updated labels`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.getSharedPreferences("hermescx_prefs", Context.MODE_PRIVATE).edit().clear().commit()

    val freshPrefs = PreferencesManager(context)
    assertEquals(PreferencesManager.CADENCE_MANUAL, freshPrefs.getCadenceMinutes())

    var selectedCadence by androidx.compose.runtime.mutableStateOf(freshPrefs.getCadenceMinutes())
    var openedUrl: String? = null
    val fakeUriHandler = object : androidx.compose.ui.platform.UriHandler {
      override fun openUri(uri: String) {
        openedUrl = uri
      }
    }
    composeTestRule.setContent {
      androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalUriHandler provides fakeUriHandler
      ) {
        com.example.ui.theme.MyApplicationTheme {
          com.example.ui.screens.SettingsScreen(
            state = com.example.ui.CurrencyUiState(cadenceMinutes = selectedCadence),
            onCadenceChange = {
              freshPrefs.setCadenceMinutes(it)
              selectedCadence = freshPrefs.getCadenceMinutes()
            },
            onThemeModeChange = {},
            onDecimalPlacesChange = {},
            onFeeToggle = {},
            onFeePercentChange = {}
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    // Only On app launch (0) and Daily in the background (1440) exist; 1h (60) and 6h (360) are removed
    composeTestRule.onNode(hasTestTag("radio_cadence_0")).assertExists()
    composeTestRule.onNode(hasTestTag("radio_cadence_1440")).assertExists()
    composeTestRule.onNode(hasTestTag("radio_cadence_60")).assertDoesNotExist()
    composeTestRule.onNode(hasTestTag("radio_cadence_360")).assertDoesNotExist()
    composeTestRule.onNodeWithText("On app launch").assertExists()
    composeTestRule.onNodeWithText("Refreshes no more than once per day").assertExists()
    composeTestRule.onNodeWithText("Daily in the background").assertExists()
    composeTestRule.onNodeWithText("Background refresh once per day").assertExists()
    composeTestRule.onNodeWithText("Auto-sync on app launch & daily after 24 hours").assertDoesNotExist()
    composeTestRule.onNodeWithText("Exchange rates refresh at most once in 24 hours").assertDoesNotExist()
    composeTestRule.onNodeWithText("Manual Only").assertDoesNotExist()
    composeTestRule.onNodeWithText("Refresh only when you sync manually").assertDoesNotExist()

    // Manual sync button and Network Mode text are removed
    composeTestRule.onNode(hasTestTag("btn_settings_force_sync")).assertDoesNotExist()
    composeTestRule.onNodeWithText("Sync Market Rates Now").assertDoesNotExist()
    composeTestRule.onNodeWithText("Network Mode: Online (Connected)").assertDoesNotExist()

    // Selecting Daily in the background updates preference to 1440
    composeTestRule.onNode(hasTestTag("radio_cadence_1440")).performClick()
    composeTestRule.waitForIdle()
    assertEquals(PreferencesManager.CADENCE_DAILY, freshPrefs.getCadenceMinutes())

    // Privacy Policy Open button opens https://hermescx.cybersulu.com/PRIVACY_POLICY.html
    val privacyBtn = composeTestRule.onNode(hasTestTag("btn_privacy_policy"))
    privacyBtn.performScrollTo()
    composeTestRule.waitForIdle()
    privacyBtn.assertTextEquals("Open")
    privacyBtn.performClick()
    composeTestRule.waitForIdle()
    assertEquals("https://hermescx.cybersulu.com/PRIVACY_POLICY.html", openedUrl)
  }

  @Test
  fun `currency repository never refreshes more than once per 24 hours and auto syncs on launch after 24 hours`() =
    kotlinx.coroutines.test.runTest {
      val context = ApplicationProvider.getApplicationContext<Context>()
      context.getSharedPreferences("hermescx_prefs", Context.MODE_PRIVATE).edit().clear().commit()
      val prefs = PreferencesManager(context)

      val db = androidx.room.Room.inMemoryDatabaseBuilder(
        context,
        com.example.data.local.AppDatabase::class.java
      ).allowMainThreadQueries().build()

      try {
        var fakeClockMillis = 1_700_000_000_000L
        var apiCallCount = 0
        val fakeApi = object : com.example.data.remote.CurrencyApiService {
          override suspend fun getLatestRates(
            baseCurrency: String
          ): retrofit2.Response<com.example.data.model.ExchangeRateResponse> {
            apiCallCount++
            return retrofit2.Response.success(
              com.example.data.model.ExchangeRateResponse(
                result = "success",
                baseCode = "USD",
                rates = mapOf("USD" to 1.0, "EUR" to 0.91, "GBP" to 0.78, "JPY" to 151.2)
              )
            )
          }
        }

        val repo = com.example.data.repository.CurrencyRepository(
          context = context,
          dao = db.currencyDao(),
          api = fakeApi,
          preferences = prefs,
          networkChecker = { true },
          clock = { fakeClockMillis }
        )

        // 1. Fresh install defaults to "On app launch" (0) and syncs once on first launch
        assertEquals(PreferencesManager.CADENCE_MANUAL, prefs.getCadenceMinutes())
        val firstLaunchSync = repo.syncOnLaunchIfNeeded().getOrThrow()
        org.junit.Assert.assertTrue(firstLaunchSync is com.example.data.repository.SyncOutcome.Synced)
        assertEquals(1, apiCallCount)
        assertEquals(fakeClockMillis, repo.getMostRecentRefreshTimestamp())

        // 2. Attempting manual or launch refreshes within 24 hours (1 min, 6 hours, exact 24h) NEVER refreshes
        fakeClockMillis += 60_000L
        org.junit.Assert.assertTrue(
          repo.syncRates().getOrThrow() is com.example.data.repository.SyncOutcome.SkippedWithin24Hours
        )
        fakeClockMillis = 1_700_000_000_000L + (6L * 60L * 60L * 1000L)
        org.junit.Assert.assertTrue(
          repo.syncOnLaunchIfNeeded().getOrThrow() is com.example.data.repository.SyncOutcome.SkippedWithin24Hours
        )
        fakeClockMillis = 1_700_000_000_000L + PreferencesManager.MIN_REFRESH_INTERVAL_MILLIS
        org.junit.Assert.assertTrue(
          repo.syncOnLaunchIfNeeded().getOrThrow() is com.example.data.repository.SyncOutcome.SkippedWithin24Hours
        )
        assertEquals(1, apiCallCount)

        // 3. Over 24 hours has passed (+1 ms past 24h): app launch automatically syncs!
        fakeClockMillis = 1_700_000_000_000L + PreferencesManager.MIN_REFRESH_INTERVAL_MILLIS + 1L
        val after24hLaunch = repo.syncOnLaunchIfNeeded().getOrThrow()
        org.junit.Assert.assertTrue(
          after24hLaunch is com.example.data.repository.SyncOutcome.Synced
        )
        assertEquals(2, apiCallCount)
        assertEquals(fakeClockMillis, repo.getMostRecentRefreshTimestamp())

        // 4. Immediate repeat launch or manual sync right after auto-sync is blocked for another 24h
        val repeatLaunch = repo.syncOnLaunchIfNeeded().getOrThrow()
        org.junit.Assert.assertTrue(
          repeatLaunch is com.example.data.repository.SyncOutcome.SkippedWithin24Hours
        )
        assertEquals(2, apiCallCount)
      } finally {
        db.close()
      }
    }
}


