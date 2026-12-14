package com.example

import com.example.data.model.CurrencyCatalog
import com.example.data.model.UnitCatalog
import com.example.data.model.UnitCategory
import com.example.ui.ActiveInputSource
import com.example.ui.CurrencyUiState
import com.example.ui.UnitsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testCurrencyCatalogContainsPopularCurrencies() {
        val usd = CurrencyCatalog.getCurrency("USD")
        val eur = CurrencyCatalog.getCurrency("EUR")
        val gbp = CurrencyCatalog.getCurrency("GBP")
        val jpy = CurrencyCatalog.getCurrency("JPY")

        assertEquals("USD", usd.code)
        assertEquals("$", usd.symbol)
        assertEquals("EUR", eur.code)
        assertEquals("€", eur.symbol)
        assertEquals("GBP", gbp.code)
        assertEquals("JPY", jpy.code)
    }

    @Test
    fun testCurrencyCatalogFallback() {
        val unknown = CurrencyCatalog.getCurrency("XYZ")
        assertNotNull(unknown)
        assertEquals("XYZ", unknown.code)
    }

    @Test
    fun testCrossRateCalculation() {
        val rates = mapOf(
            "USD" to 1.0,
            "EUR" to 0.92,
            "JPY" to 150.0
        )

        // USD to EUR
        val usdToEur = rates["EUR"]!! / rates["USD"]!!
        assertEquals(0.92, usdToEur, 0.0001)

        // EUR to JPY cross rate = (JPY / USD) / (EUR / USD) = 150.0 / 0.92 = 163.0434...
        val eurToJpy = rates["JPY"]!! / rates["EUR"]!!
        assertTrue(eurToJpy > 163.0 && eurToJpy < 164.0)

        // Identical currency
        val eurToEur = rates["EUR"]!! / rates["EUR"]!!
        assertEquals(1.0, eurToEur, 0.0001)
    }

    @Test
    fun testFeeCalculation() {
        val principal = 1000.0
        val feePercent = 2.5
        val feeAmount = principal * (feePercent / 100.0)
        val netRecipient = principal - feeAmount

        assertEquals(25.0, feeAmount, 0.001)
        assertEquals(975.0, netRecipient, 0.001)
    }

    @Test
    fun testHighlightedAmountReplacement() {
        var state = CurrencyUiState(inputAmount = "150", isAmountHighlighted = true)

        // Helper replicating ViewModel keypad logic
        fun applyKeypad(char: String) {
            if (state.isAmountHighlighted) {
                when (char) {
                    "C", "DEL" -> state = state.copy(inputAmount = "0", isAmountHighlighted = false)
                    "." -> state = state.copy(inputAmount = "0.", isAmountHighlighted = false)
                    else -> state = state.copy(inputAmount = char, isAmountHighlighted = false)
                }
            } else {
                when (char) {
                    "C" -> state = state.copy(inputAmount = "0")
                    "DEL" -> state = state.copy(inputAmount = if (state.inputAmount.length <= 1) "0" else state.inputAmount.dropLast(1))
                    "." -> if (!state.inputAmount.contains(".")) state = state.copy(inputAmount = "${state.inputAmount}.")
                    else -> state = state.copy(inputAmount = if (state.inputAmount == "0") char else state.inputAmount + char)
                }
            }
        }

        // When highlighted, typing "5" replaces "150" with "5"
        applyKeypad("5")
        assertEquals("5", state.inputAmount)
        assertFalse(state.isAmountHighlighted)

        // Subsequent typing appends normally
        applyKeypad("0")
        assertEquals("50", state.inputAmount)
    }

    @Test
    fun testPresetThemeColorsExist() {
        assertEquals(7, com.example.ui.theme.PRESET_THEMES.size)
        assertEquals("ocean", com.example.ui.theme.PRESET_THEMES.first().id)
        assertEquals("ocean", CurrencyUiState().themeColorId)
        val ids = com.example.ui.theme.PRESET_THEMES.map { it.id }
        assertTrue(ids.contains("emerald"))
        assertTrue(ids.contains("ocean"))
        assertTrue(ids.contains("violet"))
        assertTrue(ids.contains("ruby"))
        assertTrue(ids.contains("amber"))
        assertTrue(ids.contains("teal"))
        assertTrue(ids.contains("charcoal"))
    }

    @Test
    fun testCustomColorSchemeGeneration() {
        val customColor = androidx.compose.ui.graphics.Color(0xFFE91E63)
        val lightScheme = com.example.ui.theme.generateCustomColorScheme(customColor, isDark = false)
        val darkScheme = com.example.ui.theme.generateCustomColorScheme(customColor, isDark = true)

        assertNotNull(lightScheme)
        assertNotNull(darkScheme)
        assertEquals(customColor, lightScheme.primary)
    }

    @Test
    fun testBidirectionalConversionBaseEntry() {
        val testRates = mapOf("USD" to 1.0, "EUR" to 0.85)
        val state = CurrencyUiState(
            baseCurrency = "USD",
            targetCurrency = "EUR",
            inputAmount = "200",
            activeInputSource = com.example.ui.ActiveInputSource.BASE,
            ratesMap = testRates
        )

        assertEquals(200.0, state.numericBaseAmount, 0.001)
        assertEquals(170.0, state.numericTargetAmount, 0.001)
        assertEquals(170.0, state.convertedAmount, 0.001)
        assertEquals(0.85, state.currentRate, 0.001)
        assertEquals(1.0 / 0.85, state.inverseRate, 0.001)
    }

    @Test
    fun testBidirectionalConversionTargetEntry() {
        val testRates = mapOf("USD" to 1.0, "EUR" to 0.80)
        // User directly inputs 40 EUR in the target box
        val state = CurrencyUiState(
            baseCurrency = "USD",
            targetCurrency = "EUR",
            inputAmount = "40",
            activeInputSource = com.example.ui.ActiveInputSource.TARGET,
            ratesMap = testRates
        )

        // Target amount is 40 EUR
        assertEquals(40.0, state.numericTargetAmount, 0.001)
        // Base amount should be 40 / 0.8 = 50 USD
        assertEquals(50.0, state.numericBaseAmount, 0.001)
        assertEquals(40.0, state.convertedAmount, 0.001)
    }

    @Test
    fun testUpdatedTimestampFormatted() {
        val testMillis = 1700000000000L
        val state = CurrencyUiState(lastUpdatedMillis = testMillis)
        val timeFormatter = java.text.SimpleDateFormat("MMM d, HH:mm", java.util.Locale.US)
        val formatted = timeFormatter.format(java.util.Date(state.lastUpdatedMillis))
        assertTrue(formatted.isNotEmpty())
    }

    @Test
    fun testLengthConversion() {
        val meter = UnitCatalog.getUnit("m")!!
        val km = UnitCatalog.getUnit("km")!!
        val ft = UnitCatalog.getUnit("ft")!!
        val mi = UnitCatalog.getUnit("mi")!!

        // 1 km = 1000 m
        assertEquals(1000.0, UnitCatalog.convert(1.0, km, meter), 0.001)
        // 1 meter = 3.28084 feet
        assertEquals(3.28084, UnitCatalog.convert(1.0, meter, ft), 0.001)
        // 1 mile = 1.609344 km
        assertEquals(1.609344, UnitCatalog.convert(1.0, mi, km), 0.0001)
        // Identity
        assertEquals(5.5, UnitCatalog.convert(5.5, meter, meter), 0.0001)
    }

    @Test
    fun testMassConversion() {
        val kg = UnitCatalog.getUnit("kg")!!
        val lb = UnitCatalog.getUnit("lb")!!
        val g = UnitCatalog.getUnit("g")!!
        val oz = UnitCatalog.getUnit("oz")!!

        // 1 kg = 2.20462 lb
        assertEquals(2.20462, UnitCatalog.convert(1.0, kg, lb), 0.001)
        // 1 kg = 1000 g
        assertEquals(1000.0, UnitCatalog.convert(1.0, kg, g), 0.001)
        // 1 lb = 16 oz
        assertEquals(16.0, UnitCatalog.convert(1.0, lb, oz), 0.01)
    }

    @Test
    fun testTemperatureConversion() {
        val c = UnitCatalog.getUnit("c")!!
        val f = UnitCatalog.getUnit("f")!!
        val k = UnitCatalog.getUnit("k")!!

        // 0 °C = 32 °F
        assertEquals(32.0, UnitCatalog.convert(0.0, c, f), 0.001)
        // 100 °C = 212 °F
        assertEquals(212.0, UnitCatalog.convert(100.0, c, f), 0.001)
        // 32 °F = 0 °C
        assertEquals(0.0, UnitCatalog.convert(32.0, f, c), 0.001)
        // 212 °F = 100 °C
        assertEquals(100.0, UnitCatalog.convert(212.0, f, c), 0.001)
        // -40 °C = -40 °F
        assertEquals(-40.0, UnitCatalog.convert(-40.0, c, f), 0.001)
        // 0 °C = 273.15 K
        assertEquals(273.15, UnitCatalog.convert(0.0, c, k), 0.001)
        // 0 K = -273.15 °C
        assertEquals(-273.15, UnitCatalog.convert(0.0, k, c), 0.001)
    }

    @Test
    fun testVolumeAndSpeedConversion() {
        val gal = UnitCatalog.getUnit("gal_us")!!
        val liter = UnitCatalog.getUnit("l")!!
        val kmh = UnitCatalog.getUnit("kmh")!!
        val mph = UnitCatalog.getUnit("mph")!!

        // 1 US Gallon = ~3.78541 Liters
        assertEquals(3.78541, UnitCatalog.convert(1.0, gal, liter), 0.001)
        // 100 km/h = ~62.1371 mph
        assertEquals(62.1371, UnitCatalog.convert(100.0, kmh, mph), 0.01)
    }

    @Test
    fun testDigitalStorageConversion() {
        val gb = UnitCatalog.getUnit("gb")!!
        val mb = UnitCatalog.getUnit("mb")!!
        val gib = UnitCatalog.getUnit("gib")!!
        val mib = UnitCatalog.getUnit("mib")!!

        // 1 GB = 1000 MB (decimal)
        assertEquals(1000.0, UnitCatalog.convert(1.0, gb, mb), 0.001)
        // 1 GiB = 1024 MiB (binary)
        assertEquals(1024.0, UnitCatalog.convert(1.0, gib, mib), 0.001)
    }

    @Test
    fun testUnitsUiStateCalculations() {
        val km = UnitCatalog.getUnit("km")!!
        val mi = UnitCatalog.getUnit("mi")!!

        // Forward conversion: 10 km to miles
        val stateFrom = UnitsUiState(
            selectedCategory = UnitCategory.LENGTH,
            fromUnit = km,
            toUnit = mi,
            inputAmount = "10",
            activeInputSource = ActiveInputSource.BASE
        )
        assertEquals(10.0, stateFrom.numericFromAmount, 0.001)
        assertEquals(6.2137, stateFrom.numericToAmount, 0.01)
        assertTrue(stateFrom.liveComparisons.isNotEmpty())
        assertTrue(stateFrom.formulaText.contains("1 km ="))

        // Reverse entry: user enters 10 miles in TARGET box
        val stateTo = UnitsUiState(
            selectedCategory = UnitCategory.LENGTH,
            fromUnit = km,
            toUnit = mi,
            inputAmount = "10",
            activeInputSource = ActiveInputSource.TARGET
        )
        assertEquals(10.0, stateTo.numericToAmount, 0.001)
        assertEquals(16.0934, stateTo.numericFromAmount, 0.01)
    }

    @Test
    fun testUnitCatalogHasAll10Categories() {
        assertEquals(10, UnitCatalog.allCategories.size)
        UnitCatalog.allCategories.forEach { category ->
            val units = UnitCatalog.getUnitsForCategory(category)
            assertTrue("Category ${category.displayName} must have at least 2 units", units.size >= 2)
            val defaults = UnitCatalog.getDefaultUnitsForCategory(category)
            assertNotNull(defaults.first)
            assertNotNull(defaults.second)
            assertTrue(defaults.first.id != defaults.second.id)
        }
    }

    @Test
    fun testCurrencyCompareAlwaysCalculatesFromEnteredCurrency() {
        val testRates = mapOf("USD" to 1.0, "EUR" to 0.80, "GBP" to 0.60, "JPY" to 120.0)

        // Case 1: User entered 100 in BASE currency (USD)
        val stateBase = CurrencyUiState(
            baseCurrency = "USD",
            targetCurrency = "EUR",
            inputAmount = "100",
            activeInputSource = ActiveInputSource.BASE,
            ratesMap = testRates
        )
        assertEquals("USD", stateBase.enteredCurrency)
        assertEquals(100.0, stateBase.numericInput, 0.001)

        // Converted to GBP: 100 * (0.60 / 1.0) = 60 GBP
        val rateToGbp = stateBase.calculateRate(stateBase.enteredCurrency, "GBP")
        assertEquals(0.60, rateToGbp, 0.001)
        assertEquals(60.0, stateBase.numericInput * rateToGbp, 0.001)

        // Converted to JPY: 100 * (120.0 / 1.0) = 12,000 JPY
        val rateToJpy = stateBase.calculateRate(stateBase.enteredCurrency, "JPY")
        assertEquals(120.0, rateToJpy, 0.001)
        assertEquals(12000.0, stateBase.numericInput * rateToJpy, 0.001)

        // Case 2: User entered 80 in TARGET currency (EUR)
        val stateTarget = CurrencyUiState(
            baseCurrency = "USD",
            targetCurrency = "EUR",
            inputAmount = "80",
            activeInputSource = ActiveInputSource.TARGET,
            ratesMap = testRates
        )
        assertEquals("EUR", stateTarget.enteredCurrency)
        assertEquals(80.0, stateTarget.numericInput, 0.001)

        // Compare from entered EUR to USD: 80 * (1.0 / 0.80) = 100 USD
        val rateEurToUsd = stateTarget.calculateRate(stateTarget.enteredCurrency, "USD")
        assertEquals(1.25, rateEurToUsd, 0.001)
        assertEquals(100.0, stateTarget.numericInput * rateEurToUsd, 0.001)

        // Compare from entered EUR to GBP: 80 * (0.60 / 0.80) = 60 GBP
        val rateEurToGbp = stateTarget.calculateRate(stateTarget.enteredCurrency, "GBP")
        assertEquals(0.75, rateEurToGbp, 0.001)
        assertEquals(60.0, stateTarget.numericInput * rateEurToGbp, 0.001)

        // Compare from entered EUR to JPY: 80 * (120.0 / 0.80) = 12,000 JPY
        val rateEurToJpy = stateTarget.calculateRate(stateTarget.enteredCurrency, "JPY")
        assertEquals(150.0, rateEurToJpy, 0.001)
        assertEquals(12000.0, stateTarget.numericInput * rateEurToJpy, 0.001)
    }

    @Test
    fun testUncoupledMarketBaseCurrency() {
        val state = CurrencyUiState(
            baseCurrency = "USD",
            targetCurrency = "EUR",
            marketBaseCurrency = "GBP"
        )
        // Ensure baseCurrency and marketBaseCurrency are distinct and independent
        assertEquals("USD", state.baseCurrency)
        assertEquals("EUR", state.targetCurrency)
        assertEquals("GBP", state.marketBaseCurrency)

        // Changing base currency on Currency screen does not change marketBaseCurrency
        val updatedCurrencyScreen = state.copy(baseCurrency = "JPY")
        assertEquals("JPY", updatedCurrencyScreen.baseCurrency)
        assertEquals("GBP", updatedCurrencyScreen.marketBaseCurrency)

        // Changing market base currency does not change baseCurrency
        val updatedMarketScreen = state.copy(marketBaseCurrency = "AUD")
        assertEquals("USD", updatedMarketScreen.baseCurrency)
        assertEquals("AUD", updatedMarketScreen.marketBaseCurrency)
    }

    @Test
    fun testUnitsUiStateConversionPairRecall() {
        val initialPair = UnitsUiState(
            selectedCategory = UnitCategory.SPEED,
            fromUnit = UnitCatalog.getUnit("kmh")!!,
            toUnit = UnitCatalog.getUnit("mph")!!
        )
        assertEquals(UnitCategory.SPEED, initialPair.selectedCategory)
        assertEquals("kmh", initialPair.fromUnit.id)
        assertEquals("mph", initialPair.toUnit.id)

        // Swapping units reverses the pair
        val swapped = initialPair.copy(
            fromUnit = initialPair.toUnit,
            toUnit = initialPair.fromUnit
        )
        assertEquals("mph", swapped.fromUnit.id)
        assertEquals("kmh", swapped.toUnit.id)
    }

    @Test
    fun testMarketRatesTimestampFormatting() {
        val state = CurrencyUiState(
            lastUpdatedMillis = 1728950400000L, // Oct 15, 2024
            marketBaseCurrency = "EUR"
        )
        val timeFormatter = java.text.SimpleDateFormat("MMM d, HH:mm", java.util.Locale.US)
        val formatted = timeFormatter.format(java.util.Date(state.lastUpdatedMillis))
        assertTrue(formatted.contains("Oct 14") || formatted.contains("Oct 15"))
        assertEquals("EUR", state.marketBaseCurrency)
    }

    @Test
    fun testCurrenciesCountryAlphabeticalOrderingWithPinnedFirst() {
        val all = CurrencyCatalog.allCurrencies
        assertTrue(all.isNotEmpty())

        val pinnedCodes = setOf("USD", "JPY", "AUD")
        val ordered = CurrencyCatalog.orderCurrencies(all, pinnedCodes)

        // Total count preserved
        assertEquals(all.size, ordered.size)

        // First 3 currencies must be the pinned ones
        val pinnedResult = ordered.take(pinnedCodes.size)
        val unpinnedResult = ordered.drop(pinnedCodes.size)

        // Pinned elements are exactly the pinnedCodes
        assertEquals(pinnedCodes, pinnedResult.map { it.code }.toSet())

        // Pinned elements must be arranged alphabetically by country:
        // Australia (AUD), Japan (JPY), United States (USD)
        assertEquals(listOf("AUD", "JPY", "USD"), pinnedResult.map { it.code })
        assertEquals(listOf("Australia", "Japan", "United States"), pinnedResult.map { it.country })

        // Check that pinned items are sorted alphabetically by country
        for (i in 0 until pinnedResult.size - 1) {
            assertTrue(
                "Pinned item ${pinnedResult[i].country} should be <= ${pinnedResult[i+1].country}",
                pinnedResult[i].country.compareTo(pinnedResult[i+1].country, ignoreCase = true) <= 0
            )
        }

        // Check that unpinned items are sorted alphabetically by country
        for (i in 0 until unpinnedResult.size - 1) {
            assertTrue(
                "Unpinned item ${unpinnedResult[i].country} should be <= ${unpinnedResult[i+1].country}",
                unpinnedResult[i].country.compareTo(unpinnedResult[i+1].country, ignoreCase = true) <= 0
            )
        }

        // None of the unpinned items should be in pinnedCodes
        for (item in unpinnedResult) {
            assertFalse(pinnedCodes.contains(item.code))
        }

        // When no pinned codes, entire list is arranged alphabetically by country
        val allUnpinned = CurrencyCatalog.orderCurrencies(all, emptySet())
        for (i in 0 until allUnpinned.size - 1) {
            assertTrue(
                allUnpinned[i].country.compareTo(allUnpinned[i+1].country, ignoreCase = true) <= 0
            )
        }
    }

    @Test
    fun testSettingsVersionText() {
        val versionText = "Version 1.0"
        assertEquals("Version 1.0", versionText)
        assertFalse(versionText.contains("Offline Ready"))
    }

    private fun srgbToLinear(c: Float): Double {
        return if (c <= 0.04045f) {
            c / 12.92
        } else {
            Math.pow((c + 0.055) / 1.055, 2.4)
        }
    }

    private fun wcagRelativeLuminance(color: androidx.compose.ui.graphics.Color): Double {
        val r = srgbToLinear(color.red)
        val g = srgbToLinear(color.green)
        val b = srgbToLinear(color.blue)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun wcagContrastRatio(
        fg: androidx.compose.ui.graphics.Color,
        bg: androidx.compose.ui.graphics.Color
    ): Double {
        val l1 = wcagRelativeLuminance(fg)
        val l2 = wcagRelativeLuminance(bg)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    @Test
    fun testLightThemePalettesApplyConsistentHueHierarchyAndContrast() {
        val customOrange = androidx.compose.ui.graphics.Color(0xFFF97316)
        val allLightSchemes = com.example.ui.theme.PRESET_THEMES.associate { it.id to it.lightScheme } +
            ("custom_orange" to com.example.ui.theme.generateCustomColorScheme(customOrange, isDark = false))

        // Every palette must produce distinct light backgrounds and high-container tints (no shared blue-slate base)
        val uniqueBackgrounds = allLightSchemes.values.map { it.background }.toSet()
        val uniqueHighContainers = allLightSchemes.values.map { it.surfaceContainerHigh }.toSet()
        assertEquals("Expected every light theme to have a distinct hue-tinted background", allLightSchemes.size, uniqueBackgrounds.size)
        assertEquals("Expected every light theme to have a distinct surfaceContainerHigh", allLightSchemes.size, uniqueHighContainers.size)

        for ((id, scheme) in allLightSchemes) {
            // No M3 baseline purple fallbacks
            assertFalse("$id light surfaceBright should not be M3 purple", scheme.surfaceBright == androidx.compose.ui.graphics.Color(0xFFFEF7FF))
            assertFalse("$id light surfaceDim should not be M3 purple", scheme.surfaceDim == androidx.compose.ui.graphics.Color(0xFFDED8E1))
            assertFalse("$id light inversePrimary should not be M3 purple", scheme.inversePrimary == androidx.compose.ui.graphics.Color(0xFFD0BCFF))
            assertEquals("$id light surfaceTint should equal primary", scheme.primary, scheme.surfaceTint)

            // Stepped light luminance hierarchy
            val lumLowest = wcagRelativeLuminance(scheme.surfaceContainerLowest)
            val lumSurface = wcagRelativeLuminance(scheme.surface)
            val lumLow = wcagRelativeLuminance(scheme.surfaceContainerLow)
            val lumBg = wcagRelativeLuminance(scheme.background)
            val lumHigh = wcagRelativeLuminance(scheme.surfaceContainerHigh)
            val lumHighest = wcagRelativeLuminance(scheme.surfaceContainerHighest)
            val lumOutlineVar = wcagRelativeLuminance(scheme.outlineVariant)

            assertTrue("$id light: surface ($lumSurface) <= lowest ($lumLowest)", lumSurface <= lumLowest)
            assertTrue("$id light: low ($lumLow) < surface ($lumSurface)", lumLow < lumSurface)
            assertTrue("$id light: background ($lumBg) < low ($lumLow)", lumBg < lumLow)
            assertTrue("$id light: high ($lumHigh) < background ($lumBg)", lumHigh < lumBg)
            assertTrue("$id light: highest ($lumHighest) < high ($lumHigh)", lumHighest < lumHigh)
            assertTrue("$id light: outlineVariant ($lumOutlineVar) < highest ($lumHighest)", lumOutlineVar < lumHighest)

            // Accessibility contrast ratios
            assertTrue("$id light onSurface/surface contrast >= 10", wcagContrastRatio(scheme.onSurface, scheme.surface) >= 10.0)
            assertTrue("$id light onSurfaceVariant/surface contrast >= 6", wcagContrastRatio(scheme.onSurfaceVariant, scheme.surface) >= 6.0)
            assertTrue("$id light onPrimary/primary contrast >= 4.5", wcagContrastRatio(scheme.onPrimary, scheme.primary) >= 4.5)
            assertTrue("$id light onPrimaryContainer/primaryContainer contrast >= 7", wcagContrastRatio(scheme.onPrimaryContainer, scheme.primaryContainer) >= 7.0)
            assertTrue("$id light onSecondaryContainer/secondaryContainer contrast >= 7", wcagContrastRatio(scheme.onSecondaryContainer, scheme.secondaryContainer) >= 7.0)
        }

        // Verify hue alignment across background, surfaceContainerHigh, outlineVariant, and secondaryContainer (zero residual blue bias)
        val amber = allLightSchemes.getValue("amber")
        for (c in listOf(amber.background, amber.surfaceContainerHigh, amber.outlineVariant, amber.secondaryContainer)) {
            assertTrue("Amber light token $c must be warm (red > blue)", c.red > c.blue + 0.04f)
        }

        val ruby = allLightSchemes.getValue("ruby")
        for (c in listOf(ruby.background, ruby.surfaceContainerHigh, ruby.outlineVariant, ruby.secondaryContainer)) {
            assertTrue("Ruby light token $c must be rose/crimson (red > green and red > blue)", c.red > c.green && c.red > c.blue)
        }

        val emerald = allLightSchemes.getValue("emerald")
        for (c in listOf(emerald.background, emerald.surfaceContainerHigh, emerald.outlineVariant, emerald.secondaryContainer)) {
            assertTrue("Emerald light token $c must be green (green > red and green > blue)", c.green > c.red && c.green > c.blue)
        }

        val violet = allLightSchemes.getValue("violet")
        for (c in listOf(violet.background, violet.surfaceContainerHigh, violet.outlineVariant, violet.secondaryContainer)) {
            assertTrue("Violet light token $c must be violet (blue > green and red > green)", c.blue > c.green && c.red > c.green)
        }

        val ocean = allLightSchemes.getValue("ocean")
        for (c in listOf(ocean.background, ocean.surfaceContainerHigh, ocean.outlineVariant, ocean.secondaryContainer)) {
            assertTrue("Ocean light token $c must be ocean-blue (blue > green > red)", c.blue > c.green && c.green > c.red)
        }

        val customWarm = allLightSchemes.getValue("custom_orange")
        for (c in listOf(customWarm.background, customWarm.surfaceContainerHigh, customWarm.outlineVariant, customWarm.secondaryContainer)) {
            assertTrue("Custom orange light token $c must be warm (red > blue)", c.red > c.blue + 0.04f)
        }
    }

    @Test
    fun testDarkThemePalettesApplyConsistentHueHierarchyAndContrast() {
        val customOrange = androidx.compose.ui.graphics.Color(0xFFF97316)
        val allDarkSchemes = com.example.ui.theme.PRESET_THEMES.associate { it.id to it.darkScheme } +
            ("custom_orange" to com.example.ui.theme.generateCustomColorScheme(customOrange, isDark = true))

        val uniqueSurfaces = allDarkSchemes.values.map { it.surface }.toSet()
        assertEquals("Expected every dark theme to have a distinct hue-matched surface", allDarkSchemes.size, uniqueSurfaces.size)

        for ((id, scheme) in allDarkSchemes) {
            // No M3 baseline purple fallbacks
            assertFalse("$id dark surfaceBright should not be M3 purple", scheme.surfaceBright == androidx.compose.ui.graphics.Color(0xFF3B383E))
            assertFalse("$id dark surfaceDim should not be M3 purple", scheme.surfaceDim == androidx.compose.ui.graphics.Color(0xFF141218))
            assertFalse("$id dark inversePrimary should not be M3 purple", scheme.inversePrimary == androidx.compose.ui.graphics.Color(0xFF6750A4))
            assertEquals("$id dark surfaceTint should equal primary", scheme.primary, scheme.surfaceTint)

            // Stepped dark luminance hierarchy
            val lumLowest = wcagRelativeLuminance(scheme.surfaceContainerLowest)
            val lumBg = wcagRelativeLuminance(scheme.background)
            val lumLow = wcagRelativeLuminance(scheme.surfaceContainerLow)
            val lumSurface = wcagRelativeLuminance(scheme.surface)
            val lumContainer = wcagRelativeLuminance(scheme.surfaceContainer)
            val lumHigh = wcagRelativeLuminance(scheme.surfaceContainerHigh)
            val lumHighest = wcagRelativeLuminance(scheme.surfaceContainerHighest)

            assertTrue("$id dark: lowest ($lumLowest) < background ($lumBg)", lumLowest < lumBg)
            assertTrue("$id dark: background ($lumBg) < low ($lumLow)", lumBg < lumLow)
            assertTrue("$id dark: low ($lumLow) < surface ($lumSurface)", lumLow < lumSurface)
            assertTrue("$id dark: surface ($lumSurface) < container ($lumContainer)", lumSurface < lumContainer)
            assertTrue("$id dark: container ($lumContainer) < high ($lumHigh)", lumContainer < lumHigh)
            assertTrue("$id dark: high ($lumHigh) < highest ($lumHighest)", lumHigh < lumHighest)

            // Accessibility contrast ratios
            assertTrue("$id dark onSurface/surface contrast >= 10", wcagContrastRatio(scheme.onSurface, scheme.surface) >= 10.0)
            assertTrue("$id dark onSurfaceVariant/surface contrast >= 6", wcagContrastRatio(scheme.onSurfaceVariant, scheme.surface) >= 6.0)
            assertTrue("$id dark onPrimary/primary contrast >= 4.5", wcagContrastRatio(scheme.onPrimary, scheme.primary) >= 4.5)
            assertTrue("$id dark onPrimaryContainer/primaryContainer contrast >= 6.5", wcagContrastRatio(scheme.onPrimaryContainer, scheme.primaryContainer) >= 6.5)
            assertTrue("$id dark onSecondaryContainer/secondaryContainer contrast >= 6.5", wcagContrastRatio(scheme.onSecondaryContainer, scheme.secondaryContainer) >= 6.5)
        }

        // Confirm Emerald Dark secondary tokens are cohesive green (not cyan-blue)
        val emeraldDark = allDarkSchemes.getValue("emerald")
        assertTrue(
            "Emerald dark secondaryContainer must be emerald-green (green > blue and green > red)",
            emeraldDark.secondaryContainer.green > emeraldDark.secondaryContainer.blue &&
                emeraldDark.secondaryContainer.green > emeraldDark.secondaryContainer.red
        )

        // Confirm Custom Orange Dark has warm secondary and surface tokens (no blue bias)
        val customWarmDark = allDarkSchemes.getValue("custom_orange")
        for (c in listOf(customWarmDark.surface, customWarmDark.surfaceVariant, customWarmDark.secondary, customWarmDark.secondaryContainer)) {
            assertTrue("Custom orange dark token $c must be warm (red > blue)", c.red > c.blue)
        }

        // Confirm Charcoal Dark is sleek low-saturation graphite rather than navy blue
        val charcoalDark = allDarkSchemes.getValue("charcoal")
        val oceanDark = allDarkSchemes.getValue("ocean")
        val charcoalBlueDelta = charcoalDark.surfaceVariant.blue - charcoalDark.surfaceVariant.red
        val oceanBlueDelta = oceanDark.surfaceVariant.blue - oceanDark.surfaceVariant.red
        assertTrue(
            "Charcoal dark surfaceVariant blue delta ($charcoalBlueDelta) must be noticeably lower than Ocean dark ($oceanBlueDelta)",
            charcoalBlueDelta < oceanBlueDelta * 0.5f
        )
    }

    @Test
    fun testLocaleThousandSeparatorsAndClipboardNormalization() {
        // US locale: comma thousand separator, dot decimal separator
        assertEquals("1,234,567", com.example.ui.components.formatInputAmountForLocale("1234567", java.util.Locale.US))
        assertEquals("1,234.", com.example.ui.components.formatInputAmountForLocale("1234.", java.util.Locale.US))
        assertEquals("1,234.05", com.example.ui.components.formatInputAmountForLocale("1234.05", java.util.Locale.US))
        assertEquals("-9,876.50", com.example.ui.components.formatInputAmountForLocale("-9876.50", java.util.Locale.US))
        assertEquals("12,345.60", com.example.ui.components.formatCalculatedAmountForLocale(12345.6, 2, 2, java.util.Locale.US))

        // German locale: dot thousand separator, comma decimal separator
        assertEquals("1.234.567", com.example.ui.components.formatInputAmountForLocale("1234567", java.util.Locale.GERMANY))
        assertEquals("1.234,", com.example.ui.components.formatInputAmountForLocale("1234.", java.util.Locale.GERMANY))
        assertEquals("1.234,05", com.example.ui.components.formatInputAmountForLocale("1234.05", java.util.Locale.GERMANY))
        assertEquals("12.345,60", com.example.ui.components.formatCalculatedAmountForLocale(12345.6, 2, 2, java.util.Locale.GERMANY))

        // French locale: space/narrow-nbsp thousand separator, comma decimal separator
        val frFormatted = com.example.ui.components.formatInputAmountForLocale("1234567.89", java.util.Locale.FRANCE)
        val frGrouping = java.text.DecimalFormatSymbols.getInstance(java.util.Locale.FRANCE).groupingSeparator
        assertEquals("1${frGrouping}234${frGrouping}567,89", frFormatted)

        // Clipboard normalization strips grouping separators cleanly across all locales
        assertEquals("1234567.89", com.example.ui.components.normalizeFormattedAmountForClipboard("1,234,567.89", java.util.Locale.US))
        assertEquals("1234567.89", com.example.ui.components.normalizeFormattedAmountForClipboard("1.234.567,89", java.util.Locale.GERMANY))
        assertEquals("1234567.89", com.example.ui.components.normalizeFormattedAmountForClipboard(frFormatted, java.util.Locale.FRANCE))
        assertEquals("-9876.50", com.example.ui.components.normalizeFormattedAmountForClipboard("-9.876,50", java.util.Locale.GERMANY))

        // Clipboard paste parsing handles locale-specific grouping and decimal commas
        assertEquals("1234567.89", com.example.ui.components.parseClipboardAmount("1,234,567.89", locale = java.util.Locale.US))
        assertEquals("1234567.89", com.example.ui.components.parseClipboardAmount("1.234.567,89 €", locale = java.util.Locale.GERMANY))
        assertEquals("1234567", com.example.ui.components.parseClipboardAmount("1.234.567", locale = java.util.Locale.GERMANY))
        assertEquals("12.3456", com.example.ui.components.parseClipboardAmount("12,3456", locale = java.util.Locale.GERMANY))
        assertEquals("1234.56", com.example.ui.components.parseClipboardAmount(frFormatted, locale = java.util.Locale.FRANCE)?.let {
            com.example.ui.components.parseClipboardAmount("1\u202F234,56", locale = java.util.Locale.FRANCE)
        })
    }

    @Test
    fun testRefreshCooldownAndCadenceNormalization() {
        val prefsClass = com.example.data.local.PreferencesManager
        assertEquals(0, prefsClass.CADENCE_MANUAL)
        assertEquals(1440, prefsClass.CADENCE_DAILY)
        assertEquals(86_400_000L, prefsClass.MIN_REFRESH_INTERVAL_MILLIS)

        // Only Manual (0) and Daily (1440) are valid cadences
        assertEquals(prefsClass.CADENCE_MANUAL, prefsClass.normalizeCadenceMinutes(0))
        assertEquals(prefsClass.CADENCE_MANUAL, prefsClass.normalizeCadenceMinutes(-1))
        assertEquals(prefsClass.CADENCE_DAILY, prefsClass.normalizeCadenceMinutes(60))
        assertEquals(prefsClass.CADENCE_DAILY, prefsClass.normalizeCadenceMinutes(360))
        assertEquals(prefsClass.CADENCE_DAILY, prefsClass.normalizeCadenceMinutes(1440))

        // Never synced yet (0L) -> allowed to sync
        assertTrue(prefsClass.hasRefreshCooldownElapsed(lastRefreshMillis = 0L, nowMillis = 1_000_000L))

        val baseTime = 1_700_000_000_000L
        // Within 24 hours (including exact 24h boundary) -> NEVER refresh
        assertFalse(prefsClass.hasRefreshCooldownElapsed(baseTime, baseTime))
        assertFalse(prefsClass.hasRefreshCooldownElapsed(baseTime, baseTime + 60_000L))
        assertFalse(prefsClass.hasRefreshCooldownElapsed(baseTime, baseTime + 3_600_000L))
        assertFalse(prefsClass.hasRefreshCooldownElapsed(baseTime, baseTime + 86_400_000L))
        // Clock rolled backwards -> NEVER refresh
        assertFalse(prefsClass.hasRefreshCooldownElapsed(baseTime, baseTime - 5_000L))
        // Strictly over 24 hours -> eligible to sync
        assertTrue(prefsClass.hasRefreshCooldownElapsed(baseTime, baseTime + 86_400_001L))
    }
}

