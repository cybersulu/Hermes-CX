package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.model.ConversionHistoryEntity
import com.example.data.model.ConversionUnit
import com.example.data.model.CurrencyCatalog
import com.example.data.model.SavedCurrencyPairEntity
import com.example.data.model.UnitCatalog
import com.example.data.model.UnitCategory
import com.example.data.repository.CurrencyRepository
import com.example.data.repository.SyncOutcome
import com.example.receiver.CadenceScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

enum class ActiveInputSource {
    BASE,
    TARGET
}

data class CurrencyUiState(
    val baseCurrency: String = "USD",
    val targetCurrency: String = "EUR",
    val marketBaseCurrency: String = "USD",
    val inputAmount: String = "100",
    val activeInputSource: ActiveInputSource = ActiveInputSource.TARGET,
    val ratesMap: Map<String, Double> = CurrencyCatalog.defaultUsdRates,
    val savedPairs: List<SavedCurrencyPairEntity> = emptyList(),
    val history: List<ConversionHistoryEntity> = emptyList(),
    val lastUpdatedMillis: Long = 0L,
    val isSyncing: Boolean = false,
    val syncStatusMessage: String? = null,
    val isOffline: Boolean = false,
    val themeMode: Int = 0,
    val themeColorId: String = "ocean",
    val customThemeColor: Int = 0xFF7C3AED.toInt(),
    val cadenceMinutes: Int = PreferencesManager.CADENCE_MANUAL,
    val decimalPlaces: Int = 2,
    val feeEnabled: Boolean = false,
    val feePercent: Double = 1.5,
    val searchQuery: String = "",
    val selectedRegion: String = "All",
    val isAmountHighlighted: Boolean = false,
    val pinnedCurrencies: Set<String> = emptySet(),
    val isFoldableKeypadOnRight: Boolean = false
) {
    val enteredCurrency: String
        get() = if (activeInputSource == ActiveInputSource.BASE) baseCurrency else targetCurrency

    fun calculateRate(fromCurrency: String, toCurrency: String): Double {
        if (fromCurrency.equals(toCurrency, ignoreCase = true)) return 1.0
        val fromToUsd = if (fromCurrency == "USD") 1.0 else ratesMap[fromCurrency]
        val toToUsd = if (toCurrency == "USD") 1.0 else ratesMap[toCurrency]
        if (fromToUsd == null || toToUsd == null || fromToUsd == 0.0) {
            val fallbackFrom = CurrencyCatalog.defaultUsdRates[fromCurrency] ?: 1.0
            val fallbackTo = CurrencyCatalog.defaultUsdRates[toCurrency] ?: 1.0
            return if (fallbackFrom != 0.0) fallbackTo / fallbackFrom else 1.0
        }
        return toToUsd / fromToUsd
    }

    val currentRate: Double
        get() = calculateRate(baseCurrency, targetCurrency)

    val numericInput: Double
        get() = inputAmount.toDoubleOrNull() ?: 0.0

    val numericBaseAmount: Double
        get() = if (activeInputSource == ActiveInputSource.BASE) {
            numericInput
        } else {
            numericInput * inverseRate
        }

    val numericTargetAmount: Double
        get() = if (activeInputSource == ActiveInputSource.TARGET) {
            numericInput
        } else {
            numericInput * currentRate
        }

    val convertedAmount: Double
        get() = numericTargetAmount

    val feeAmount: Double
        get() = if (feeEnabled) numericBaseAmount * (feePercent / 100.0) else 0.0

    val recipientGets: Double
        get() {
            val netBase = if (feeEnabled) (numericBaseAmount - feeAmount).coerceAtLeast(0.0) else numericBaseAmount
            return netBase * currentRate
        }

    val inverseRate: Double
        get() = if (currentRate > 0.0) 1.0 / currentRate else 0.0

    val isCurrentPairSaved: Boolean
        get() = savedPairs.any { it.baseCurrency == baseCurrency && it.targetCurrency == targetCurrency }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CurrencyRepository(application)
    private val preferences = repository.preferences

    private val _uiState = MutableStateFlow(
        CurrencyUiState(
            baseCurrency = preferences.getDefaultBase(),
            targetCurrency = preferences.getDefaultTarget(),
            marketBaseCurrency = preferences.getMarketBase(),
            lastUpdatedMillis = preferences.getLastSyncTime(),
            themeMode = preferences.getThemeMode(),
            themeColorId = preferences.getThemeColorId(),
            customThemeColor = preferences.getCustomThemeColor(),
            cadenceMinutes = preferences.getCadenceMinutes(),
            decimalPlaces = preferences.getDecimalPlaces(),
            feeEnabled = preferences.isFeeEnabled(),
            feePercent = preferences.getFeePercent(),
            pinnedCurrencies = preferences.getPinnedCurrencies(),
            isFoldableKeypadOnRight = preferences.isFoldableKeypadOnRight()
        )
    )
    val uiState: StateFlow<CurrencyUiState> = _uiState.asStateFlow()

    private val _unitsState = MutableStateFlow(
        run {
            val category = preferences.getUnitCategory()
            val fromId = preferences.getUnitFrom(category)
            val toId = preferences.getUnitTo(category)
            val (defaultFrom, defaultTo) = UnitCatalog.getDefaultUnitsForCategory(category)
            val from = UnitCatalog.getUnit(fromId)?.takeIf { it.category == category } ?: defaultFrom
            var to = UnitCatalog.getUnit(toId)?.takeIf { it.category == category } ?: defaultTo
            if (from.id == to.id) {
                to = if (from.id == defaultFrom.id) defaultTo else defaultFrom
            }
            UnitsUiState(
                selectedCategory = category,
                categoryOrder = preferences.getUnitCategoryOrder(),
                fromUnit = from,
                toUnit = to
            )
        }
    )
    val unitsState: StateFlow<UnitsUiState> = _unitsState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultPairsExist()
            val latestRefresh = repository.getMostRecentRefreshTimestamp()
            _uiState.value = _uiState.value.copy(lastUpdatedMillis = latestRefresh)
            checkAutoRefreshOnLaunch()
        }

        // Collect rates from Room
        viewModelScope.launch {
            repository.allRatesFlow.collect { entities ->
                if (entities.isNotEmpty()) {
                    val map = entities.associate { it.currencyCode to it.rateToUsd }
                    val prefLastSync = preferences.getLastSyncTime()
                    val hasLiveApiRates = entities.size > CurrencyCatalog.defaultUsdRates.size
                    val dbTimestamp = if (hasLiveApiRates || prefLastSync > 0L) {
                        entities.maxOfOrNull { it.lastUpdatedMillis } ?: 0L
                    } else {
                        0L
                    }
                    val effectiveTimestamp = maxOf(prefLastSync, dbTimestamp)
                    _uiState.value = _uiState.value.copy(
                        ratesMap = map,
                        lastUpdatedMillis = effectiveTimestamp
                    )
                }
            }
        }

        // Collect saved pairs
        viewModelScope.launch {
            repository.savedPairsFlow.collect { pairs ->
                _uiState.value = _uiState.value.copy(savedPairs = pairs)
            }
        }

        // Collect conversion history
        viewModelScope.launch {
            repository.recentHistoryFlow.collect { history ->
                _uiState.value = _uiState.value.copy(history = history)
            }
        }

        // Collect pinned currencies
        viewModelScope.launch {
            preferences.pinnedCurrenciesFlow.collect { pinned ->
                _uiState.value = _uiState.value.copy(pinnedCurrencies = pinned)
            }
        }
    }

    fun togglePinCurrency(code: String) {
        preferences.togglePinCurrency(code)
    }

    private val syncInFlightMutex = kotlinx.coroutines.sync.Mutex()

    fun checkAutoRefreshOnLaunch() {
        viewModelScope.launch {
            val latestRefresh = repository.getMostRecentRefreshTimestamp()
            if (_uiState.value.lastUpdatedMillis != latestRefresh) {
                _uiState.value = _uiState.value.copy(lastUpdatedMillis = latestRefresh)
            }
            if (PreferencesManager.hasRefreshCooldownElapsed(latestRefresh)) {
                performAutoSync()
            } else {
                CadenceScheduler.scheduleRefresh(getApplication())
            }
        }
    }

    private suspend fun performAutoSync() {
        if (!syncInFlightMutex.tryLock()) return
        try {
            _uiState.value = _uiState.value.copy(isSyncing = true, syncStatusMessage = null)
            val result = repository.syncRates()
            result.fold(
                onSuccess = { outcome ->
                    when (outcome) {
                        is SyncOutcome.Synced -> {
                            _uiState.value = _uiState.value.copy(
                                isSyncing = false,
                                isOffline = false,
                                lastUpdatedMillis = outcome.timestampMillis,
                                syncStatusMessage = null
                            )
                            CadenceScheduler.scheduleRefresh(getApplication())
                        }
                        is SyncOutcome.SkippedWithin24Hours -> {
                            _uiState.value = _uiState.value.copy(
                                isSyncing = false,
                                lastUpdatedMillis = outcome.lastRefreshMillis,
                                syncStatusMessage = null
                            )
                            CadenceScheduler.scheduleRefresh(getApplication())
                        }
                    }
                },
                onFailure = {
                    _uiState.value = _uiState.value.copy(
                        isSyncing = false,
                        isOffline = true,
                        syncStatusMessage = "Offline mode. Using cached exchange rates."
                    )
                }
            )
        } finally {
            syncInFlightMutex.unlock()
        }
    }

    fun setBaseCurrency(code: String) {
        if (_uiState.value.baseCurrency == code) return
        if (_uiState.value.targetCurrency == code) {
            // Swap if user picked same as target
            swapCurrencies()
            return
        }
        _uiState.value = _uiState.value.copy(baseCurrency = code)
        preferences.setDefaultBase(code)
    }

    fun setMarketBaseCurrency(code: String) {
        if (_uiState.value.marketBaseCurrency == code) return
        _uiState.value = _uiState.value.copy(marketBaseCurrency = code)
        preferences.setMarketBase(code)
    }

    fun setTargetCurrency(code: String) {
        if (_uiState.value.targetCurrency == code) return
        if (_uiState.value.baseCurrency == code) {
            swapCurrencies()
            return
        }
        _uiState.value = _uiState.value.copy(targetCurrency = code)
        preferences.setDefaultTarget(code)
    }

    fun swapCurrencies() {
        val oldBase = _uiState.value.baseCurrency
        val oldTarget = _uiState.value.targetCurrency
        _uiState.value = _uiState.value.copy(
            baseCurrency = oldTarget,
            targetCurrency = oldBase
        )
        preferences.setDefaultBase(oldTarget)
        preferences.setDefaultTarget(oldBase)
    }

    fun selectPair(base: String, target: String) {
        _uiState.value = _uiState.value.copy(
            baseCurrency = base,
            targetCurrency = target
        )
        preferences.setDefaultBase(base)
        preferences.setDefaultTarget(target)
    }

    fun setInputAmount(amount: String) {
        val cleaned = amount.filter { it.isDigit() || it == '.' }
        // Prevent multiple decimal points
        if (cleaned.count { it == '.' } > 1) return
        // Max 12 chars
        if (cleaned.length > 12) return
        _uiState.value = _uiState.value.copy(inputAmount = cleaned, isAmountHighlighted = false)
    }

    fun pasteBaseAmount(amount: String) {
        if (amount.isBlank()) return
        _uiState.value = _uiState.value.copy(
            activeInputSource = ActiveInputSource.BASE,
            inputAmount = amount,
            isAmountHighlighted = false
        )
    }

    fun pasteTargetAmount(amount: String) {
        if (amount.isBlank()) return
        _uiState.value = _uiState.value.copy(
            activeInputSource = ActiveInputSource.TARGET,
            inputAmount = amount,
            isAmountHighlighted = false
        )
    }

    fun highlightInputAmount() {
        selectTargetInput()
    }

    fun selectBaseInput() {
        if (_uiState.value.activeInputSource == ActiveInputSource.BASE) {
            _uiState.value = _uiState.value.copy(isAmountHighlighted = true)
            return
        }
        val currentBase = _uiState.value.numericBaseAmount
        val formatted = formatNumberForInput(currentBase, _uiState.value.decimalPlaces)
        _uiState.value = _uiState.value.copy(
            activeInputSource = ActiveInputSource.BASE,
            inputAmount = formatted,
            isAmountHighlighted = true
        )
    }

    fun selectTargetInput() {
        if (_uiState.value.activeInputSource == ActiveInputSource.TARGET) {
            _uiState.value = _uiState.value.copy(isAmountHighlighted = true)
            return
        }
        val currentTarget = _uiState.value.numericTargetAmount
        val formatted = formatNumberForInput(currentTarget, _uiState.value.decimalPlaces)
        _uiState.value = _uiState.value.copy(
            activeInputSource = ActiveInputSource.TARGET,
            inputAmount = formatted,
            isAmountHighlighted = true
        )
    }

    private fun formatNumberForInput(value: Double, decimals: Int): String {
        if (value == 0.0 || value.isNaN() || value.isInfinite()) return "0"
        val df = java.text.DecimalFormat("#.####", java.text.DecimalFormatSymbols(Locale.US))
        df.maximumFractionDigits = decimals.coerceIn(2, 4)
        df.isGroupingUsed = false
        return df.format(value)
    }

    fun clearAmountHighlight() {
        _uiState.value = _uiState.value.copy(isAmountHighlighted = false)
    }

    fun appendKeypad(char: String) {
        val isHighlighted = _uiState.value.isAmountHighlighted
        val current = _uiState.value.inputAmount

        if (isHighlighted) {
            when (char) {
                "C", "DEL" -> {
                    _uiState.value = _uiState.value.copy(inputAmount = "0", isAmountHighlighted = false)
                }
                "." -> {
                    _uiState.value = _uiState.value.copy(inputAmount = "0.", isAmountHighlighted = false)
                }
                else -> {
                    // Directly replace the highlighted old entry with the new digit!
                    _uiState.value = _uiState.value.copy(inputAmount = char, isAmountHighlighted = false)
                }
            }
            return
        }

        when (char) {
            "C" -> _uiState.value = _uiState.value.copy(inputAmount = "0")
            "DEL" -> {
                val next = if (current.length <= 1) "0" else current.dropLast(1)
                _uiState.value = _uiState.value.copy(inputAmount = next)
            }
            "." -> {
                if (!current.contains(".")) {
                    _uiState.value = _uiState.value.copy(inputAmount = "$current.")
                }
            }
            else -> {
                val next = if (current == "0") char else current + char
                if (next.length <= 10) {
                    _uiState.value = _uiState.value.copy(inputAmount = next)
                }
            }
        }
    }

    fun quickSetAmount(amount: Double) {
        val str = if (amount % 1.0 == 0.0) {
            amount.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", amount)
        }
        _uiState.value = _uiState.value.copy(inputAmount = str, isAmountHighlighted = false)
    }

    fun toggleSaveCurrentPair() {
        val base = _uiState.value.baseCurrency
        val target = _uiState.value.targetCurrency
        val existing = _uiState.value.savedPairs.find { it.baseCurrency == base && it.targetCurrency == target }

        viewModelScope.launch {
            if (existing != null) {
                repository.deleteSavedPair(existing.id)
            } else {
                repository.saveCurrencyPair(base, target)
            }
        }
    }

    fun deleteSavedPair(id: Long) {
        viewModelScope.launch {
            repository.deleteSavedPair(id)
        }
    }

    fun togglePinSavedPair(pair: SavedCurrencyPairEntity) {
        viewModelScope.launch {
            repository.togglePinSavedPair(pair)
        }
    }

    fun updateSavedPair(id: Long, base: String, target: String) {
        viewModelScope.launch {
            repository.updateSavedPair(id, base, target)
        }
    }

    fun addCustomPair(base: String, target: String) {
        viewModelScope.launch {
            repository.saveCurrencyPair(base, target)
        }
    }

    fun recordConversion() {
        val state = _uiState.value
        val numInput = state.numericInput
        if (numInput <= 0) return
        viewModelScope.launch {
            repository.recordConversion(
                from = state.baseCurrency,
                to = state.targetCurrency,
                fromAmount = numInput,
                toAmount = state.convertedAmount,
                rate = state.currentRate
            )
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun setThemeMode(mode: Int) {
        _uiState.value = _uiState.value.copy(themeMode = mode)
        preferences.setThemeMode(mode)
    }

    fun setThemeColor(colorId: String) {
        _uiState.value = _uiState.value.copy(themeColorId = colorId)
        preferences.setThemeColorId(colorId)
    }

    fun setCustomThemeColor(colorInt: Int) {
        _uiState.value = _uiState.value.copy(customThemeColor = colorInt, themeColorId = "custom")
        preferences.setCustomThemeColor(colorInt)
        preferences.setThemeColorId("custom")
    }

    fun toggleFoldablePaneOrder() {
        val next = !_uiState.value.isFoldableKeypadOnRight
        _uiState.value = _uiState.value.copy(isFoldableKeypadOnRight = next)
        preferences.setFoldableKeypadOnRight(next)
    }

    fun setFoldableKeypadOnRight(onRight: Boolean) {
        if (_uiState.value.isFoldableKeypadOnRight == onRight) return
        _uiState.value = _uiState.value.copy(isFoldableKeypadOnRight = onRight)
        preferences.setFoldableKeypadOnRight(onRight)
    }

    fun setCadenceMinutes(minutes: Int) {
        val normalized = PreferencesManager.normalizeCadenceMinutes(minutes)
        _uiState.value = _uiState.value.copy(cadenceMinutes = normalized)
        preferences.setCadenceMinutes(normalized)
        CadenceScheduler.scheduleRefresh(getApplication())
        if (normalized == PreferencesManager.CADENCE_DAILY) {
            checkAutoRefreshOnLaunch()
        }
    }

    fun setDecimalPlaces(places: Int) {
        _uiState.value = _uiState.value.copy(decimalPlaces = places)
        preferences.setDecimalPlaces(places)
    }

    fun setFeeEnabled(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(feeEnabled = enabled)
        preferences.setFeeEnabled(enabled)
    }

    fun setFeePercent(percent: Double) {
        _uiState.value = _uiState.value.copy(feePercent = percent)
        preferences.setFeePercent(percent)
    }

    fun setSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun setSelectedRegion(region: String) {
        _uiState.value = _uiState.value.copy(selectedRegion = region)
    }

    fun dismissSyncMessage() {
        _uiState.value = _uiState.value.copy(syncStatusMessage = null)
    }

    // --- UNIT CONVERSION ACTIONS ---

    fun setUnitCategory(category: UnitCategory) {
        val (defFrom, defTo) = UnitCatalog.getDefaultUnitsForCategory(category)
        val savedFromId = preferences.getUnitFrom(category)
        val savedToId = preferences.getUnitTo(category)
        val from = UnitCatalog.getUnit(savedFromId)?.takeIf { it.category == category } ?: defFrom
        var to = UnitCatalog.getUnit(savedToId)?.takeIf { it.category == category } ?: defTo
        if (from.id == to.id) {
            to = if (from.id == defFrom.id) defTo else defFrom
        }
        preferences.setUnitPair(category, from.id, to.id)
        _unitsState.value = _unitsState.value.copy(
            selectedCategory = category,
            fromUnit = from,
            toUnit = to,
            inputAmount = "1",
            activeInputSource = ActiveInputSource.BASE,
            isAmountHighlighted = false
        )
    }

    fun setUnitCategoryOrder(order: List<UnitCategory>) {
        val sanitized = (order.distinct() + UnitCatalog.allCategories).distinct()
        preferences.setUnitCategoryOrder(sanitized)
        _unitsState.value = _unitsState.value.copy(categoryOrder = sanitized)
    }

    fun setFromUnit(unit: ConversionUnit) {
        if (_unitsState.value.fromUnit.id == unit.id) return
        if (_unitsState.value.toUnit.id == unit.id) {
            swapUnits()
            return
        }
        _unitsState.value = _unitsState.value.copy(fromUnit = unit)
        preferences.setUnitPair(_unitsState.value.selectedCategory, unit.id, _unitsState.value.toUnit.id)
    }

    fun setToUnit(unit: ConversionUnit) {
        if (_unitsState.value.toUnit.id == unit.id) return
        if (_unitsState.value.fromUnit.id == unit.id) {
            swapUnits()
            return
        }
        _unitsState.value = _unitsState.value.copy(toUnit = unit)
        preferences.setUnitPair(_unitsState.value.selectedCategory, _unitsState.value.fromUnit.id, unit.id)
    }

    fun swapUnits() {
        val curFrom = _unitsState.value.fromUnit
        val curTo = _unitsState.value.toUnit
        _unitsState.value = _unitsState.value.copy(
            fromUnit = curTo,
            toUnit = curFrom
        )
        preferences.setUnitPair(_unitsState.value.selectedCategory, curTo.id, curFrom.id)
    }

    fun selectUnitFromInput() {
        if (_unitsState.value.activeInputSource == ActiveInputSource.BASE) {
            _unitsState.value = _unitsState.value.copy(isAmountHighlighted = true)
            return
        }
        val curFrom = _unitsState.value.numericFromAmount
        val formatted = formatNumberForInput(curFrom, _uiState.value.decimalPlaces)
        _unitsState.value = _unitsState.value.copy(
            activeInputSource = ActiveInputSource.BASE,
            inputAmount = formatted,
            isAmountHighlighted = true
        )
    }

    fun selectUnitToInput() {
        if (_unitsState.value.activeInputSource == ActiveInputSource.TARGET) {
            _unitsState.value = _unitsState.value.copy(isAmountHighlighted = true)
            return
        }
        val curTo = _unitsState.value.numericToAmount
        val formatted = formatNumberForInput(curTo, _uiState.value.decimalPlaces)
        _unitsState.value = _unitsState.value.copy(
            activeInputSource = ActiveInputSource.TARGET,
            inputAmount = formatted,
            isAmountHighlighted = true
        )
    }

    fun pasteUnitFromAmount(amount: String) {
        if (amount.isBlank()) return
        _unitsState.value = _unitsState.value.copy(
            activeInputSource = ActiveInputSource.BASE,
            inputAmount = amount,
            isAmountHighlighted = false
        )
    }

    fun pasteUnitToAmount(amount: String) {
        if (amount.isBlank()) return
        _unitsState.value = _unitsState.value.copy(
            activeInputSource = ActiveInputSource.TARGET,
            inputAmount = amount,
            isAmountHighlighted = false
        )
    }

    fun appendUnitKeypad(char: String) {
        val isHighlighted = _unitsState.value.isAmountHighlighted
        val current = _unitsState.value.inputAmount

        if (isHighlighted) {
            when (char) {
                "C", "DEL" -> {
                    _unitsState.value = _unitsState.value.copy(inputAmount = "0", isAmountHighlighted = false)
                }
                "." -> {
                    _unitsState.value = _unitsState.value.copy(inputAmount = "0.", isAmountHighlighted = false)
                }
                else -> {
                    _unitsState.value = _unitsState.value.copy(inputAmount = char, isAmountHighlighted = false)
                }
            }
            return
        }

        when (char) {
            "C" -> _unitsState.value = _unitsState.value.copy(inputAmount = "0")
            "DEL" -> {
                val next = if (current.length <= 1 || (current.length == 2 && current.startsWith("-"))) {
                    "0"
                } else {
                    current.dropLast(1)
                }
                _unitsState.value = _unitsState.value.copy(inputAmount = next)
            }
            "." -> {
                if (!current.contains(".")) {
                    _unitsState.value = _unitsState.value.copy(inputAmount = "$current.")
                }
            }
            else -> {
                val next = if (current == "0") char else current + char
                if (next.length <= 10) {
                    _unitsState.value = _unitsState.value.copy(inputAmount = next)
                }
            }
        }
    }

    fun quickSetUnitAmount(amount: Double) {
        val str = if (amount % 1.0 == 0.0) {
            amount.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", amount)
        }
        _unitsState.value = _unitsState.value.copy(inputAmount = str, isAmountHighlighted = false)
    }
}
