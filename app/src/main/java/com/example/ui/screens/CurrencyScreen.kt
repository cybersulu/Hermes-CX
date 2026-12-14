package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import com.example.data.model.CurrencyCatalog
import com.example.data.model.SavedCurrencyPairEntity
import com.example.ui.ActiveInputSource
import com.example.ui.CurrencyUiState
import com.example.ui.components.AdaptiveBottomKeypadSection
import com.example.ui.components.CurrencySelectSheet
import com.example.ui.components.FoldableCompareHeader
import com.example.ui.components.FoldableSplitLayout
import com.example.ui.components.MultiCompareSection
import com.example.ui.components.RateDisplayCard
import com.example.ui.components.computeCompactLevel
import com.example.ui.components.computeMaxConversionCardHeight
import com.example.ui.components.formatInputAmountForLocale
import com.example.ui.components.isCompactLandscapeScreen
import com.example.ui.components.isFoldableSplitScreen
import com.example.ui.components.rememberDeviceFormatLocale
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyScreen(
    state: CurrencyUiState,
    onBaseCurrencyChange: (String) -> Unit,
    onTargetCurrencyChange: (String) -> Unit,
    onSwap: () -> Unit,
    onKeypadPress: (String) -> Unit,
    onQuickAmountSelected: (Double) -> Unit = {},
    onToggleSavePair: () -> Unit,
    onSelectPair: (String, String) -> Unit = { base, target ->
        onBaseCurrencyChange(base)
        onTargetCurrencyChange(target)
    },
    onUpdateSavedPair: (Long, String, String) -> Unit = { _, _, _ -> },
    onSyncRates: () -> Unit,
    onDismissSyncMessage: () -> Unit = {},
    onAmountClick: () -> Unit = {},
    onBaseAmountClick: () -> Unit = onAmountClick,
    onTargetAmountClick: () -> Unit = {},
    onPasteBaseAmount: (String) -> Unit = {},
    onPasteTargetAmount: (String) -> Unit = {},
    isFoldableKeypadOnRight: Boolean = false,
    onToggleFoldablePanes: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    var isSelectingBase by remember { mutableStateOf(false) }
    var isSelectingTarget by remember { mutableStateOf(false) }
    var calculatorSubTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Keypad, 1 = Multi-Compare

    // Edit favorite pair state
    var pairToEdit by remember { mutableStateOf<SavedCurrencyPairEntity?>(null) }
    var editBase by remember { mutableStateOf("") }
    var editTarget by remember { mutableStateOf("") }
    var isEditingPickBase by remember { mutableStateOf(false) }
    var isEditingPickTarget by remember { mutableStateOf(false) }

    val editSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val formatLocale = rememberDeviceFormatLocale()
    val timeFormatter = remember(formatLocale) { SimpleDateFormat("MMM d, HH:mm", formatLocale) }
    val formattedLastUpdate = remember(state.lastUpdatedMillis, timeFormatter) {
        timeFormatter.format(Date(state.lastUpdatedMillis))
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val containerMaxWidth = maxWidth
        val containerMaxHeight = maxHeight
        val useFoldableSplit = isFoldableSplitScreen(maxWidth = containerMaxWidth, maxHeight = containerMaxHeight)
        val useCompactLandscape = isCompactLandscapeScreen(maxWidth = containerMaxWidth, maxHeight = containerMaxHeight)
        val compactLevel = computeCompactLevel(
            maxHeight = containerMaxHeight,
            isSplitScreen = useFoldableSplit,
            hasExtraBanner = state.feeEnabled
        )

        PullToRefreshBox(
            isRefreshing = state.isSyncing,
            onRefresh = onSyncRates,
            modifier = Modifier.fillMaxSize()
        ) {
            if (useFoldableSplit) {
                val enteredAmountStr = formatInputAmountForLocale(state.inputAmount.ifEmpty { "0" }, formatLocale)
                val enteredCurrencyCode = state.enteredCurrency

                FoldableSplitLayout(
                    isKeypadOnRight = isFoldableKeypadOnRight,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = if (compactLevel >= 1) 6.dp else 8.dp,
                            bottom = if (compactLevel >= 1) 8.dp else 10.dp
                        ),
                    keypadPane = {
                        val splitPaneWidth = ((containerMaxWidth - 56.dp) / 2f).coerceAtLeast(120.dp)
                        val splitMaxCardHeight = computeMaxConversionCardHeight(
                            maxHeight = containerMaxHeight,
                            isSplitScreen = true,
                            hasStrip = state.savedPairs.isNotEmpty(),
                            compactLevel = compactLevel,
                            paneWidth = splitPaneWidth
                        )
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = splitMaxCardHeight)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                RateDisplayCard(
                                    state = state,
                                    onBaseClick = {
                                        isSelectingBase = true
                                        coroutineScope.launch { sheetState.show() }
                                    },
                                    onTargetClick = {
                                        isSelectingTarget = true
                                        coroutineScope.launch { sheetState.show() }
                                    },
                                    onSwap = onSwap,
                                    onToggleSave = onToggleSavePair,
                                    onBaseAmountClick = onBaseAmountClick,
                                    onTargetAmountClick = onTargetAmountClick,
                                    onPasteBaseAmount = onPasteBaseAmount,
                                    onPasteTargetAmount = onPasteTargetAmount,
                                    onSyncRates = onSyncRates,
                                    compactLevel = compactLevel
                                )
                            }
                            Spacer(modifier = Modifier.height(if (compactLevel >= 2) 4.dp else 8.dp))
                            AdaptiveBottomKeypadSection(
                                hasStrip = state.savedPairs.isNotEmpty(),
                                stripContent = {
                                    FavoritePairsSelectorStrip(
                                        savedPairs = state.savedPairs,
                                        currentBase = state.baseCurrency,
                                        currentTarget = state.targetCurrency,
                                        onSelectPair = onSelectPair,
                                        onLongClickPair = { pair ->
                                            pairToEdit = pair
                                            editBase = pair.baseCurrency
                                            editTarget = pair.targetCurrency
                                        },
                                        compact = compactLevel >= 2
                                    )
                                },
                                onKeyPress = onKeypadPress,
                                containerHeight = containerMaxHeight,
                                isSplitScreen = true
                            )
                        }
                    },
                    comparePane = {
                        Column(modifier = Modifier.fillMaxSize()) {
                            FoldableCompareHeader(
                                title = "Compare",
                                subtitle = "$enteredAmountStr $enteredCurrencyCode • Pinned currencies",
                                isKeypadOnRight = isFoldableKeypadOnRight,
                                onSwapSides = onToggleFoldablePanes,
                                tagPrefix = "currency"
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                MultiCompareSection(
                                    state = state,
                                    showHeader = false,
                                    onSelectTarget = { code ->
                                        if (state.activeInputSource == ActiveInputSource.BASE) {
                                            onTargetCurrencyChange(code)
                                        } else {
                                            onBaseCurrencyChange(code)
                                        }
                                    }
                                )
                            }
                        }
                    }
                )
            } else if (useCompactLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        RateDisplayCard(
                            state = state,
                            onBaseClick = {
                                isSelectingBase = true
                                coroutineScope.launch { sheetState.show() }
                            },
                            onTargetClick = {
                                isSelectingTarget = true
                                coroutineScope.launch { sheetState.show() }
                            },
                            onSwap = onSwap,
                            onToggleSave = onToggleSavePair,
                            onBaseAmountClick = {
                                calculatorSubTab = 0
                                onBaseAmountClick()
                            },
                            onTargetAmountClick = {
                                calculatorSubTab = 0
                                onTargetAmountClick()
                            },
                            onPasteBaseAmount = { pasted ->
                                calculatorSubTab = 0
                                onPasteBaseAmount(pasted)
                            },
                            onPasteTargetAmount = { pasted ->
                                calculatorSubTab = 0
                                onPasteTargetAmount(pasted)
                            },
                            onSyncRates = onSyncRates,
                            compactLevel = 2
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        PrimaryTabRow(
                            selectedTabIndex = calculatorSubTab,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.primary,
                            divider = {},
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                        ) {
                            Tab(
                                selected = calculatorSubTab == 0,
                                onClick = { calculatorSubTab = 0 },
                                selectedContentColor = MaterialTheme.colorScheme.primary,
                                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .height(34.dp)
                                    .background(
                                        if (calculatorSubTab == 0) MaterialTheme.colorScheme.surface
                                        else androidx.compose.ui.graphics.Color.Transparent
                                    )
                                    .testTag("tab_keypad")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        "Keypad",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (calculatorSubTab == 0) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                }
                            }
                            Tab(
                                selected = calculatorSubTab == 1,
                                onClick = { calculatorSubTab = 1 },
                                selectedContentColor = MaterialTheme.colorScheme.primary,
                                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .height(34.dp)
                                    .background(
                                        if (calculatorSubTab == 1) MaterialTheme.colorScheme.surface
                                        else androidx.compose.ui.graphics.Color.Transparent
                                    )
                                    .testTag("tab_compare")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        "Compare",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (calculatorSubTab == 1) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        if (calculatorSubTab == 1) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                MultiCompareSection(
                                    state = state,
                                    onSelectTarget = { code ->
                                        if (state.activeInputSource == ActiveInputSource.BASE) {
                                            onTargetCurrencyChange(code)
                                        } else {
                                            onBaseCurrencyChange(code)
                                        }
                                        calculatorSubTab = 0
                                    }
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.height(4.dp))
                            AdaptiveBottomKeypadSection(
                                hasStrip = state.savedPairs.isNotEmpty(),
                                stripContent = {
                                    FavoritePairsSelectorStrip(
                                        savedPairs = state.savedPairs,
                                        currentBase = state.baseCurrency,
                                        currentTarget = state.targetCurrency,
                                        onSelectPair = onSelectPair,
                                        onLongClickPair = { pair ->
                                            pairToEdit = pair
                                            editBase = pair.baseCurrency
                                            editTarget = pair.targetCurrency
                                        },
                                        compact = true
                                    )
                                },
                                onKeyPress = onKeypadPress,
                                containerHeight = containerMaxHeight,
                                isCompactLandscape = true
                            )
                        }
                    }
                }
            } else {
                val horizPadding = if (containerMaxHeight < 560.dp || containerMaxWidth < 350.dp) 12.dp else 16.dp
                val topPadding = when {
                    compactLevel >= 3 -> 4.dp
                    compactLevel >= 1 -> 6.dp
                    else -> 8.dp
                }
                val bottomPadding = when {
                    compactLevel >= 3 -> 6.dp
                    compactLevel >= 1 -> 8.dp
                    else -> 12.dp
                }
                val cardGap = when (compactLevel) {
                    0 -> 10.dp
                    1 -> 8.dp
                    2 -> 6.dp
                    else -> 4.dp
                }
                val tabHeight = when (compactLevel) {
                    0 -> 46.dp
                    1 -> 40.dp
                    2 -> 35.dp
                    else -> 32.dp
                }
                val portraitMaxCardHeight = computeMaxConversionCardHeight(
                    maxHeight = containerMaxHeight,
                    isSplitScreen = false,
                    hasStrip = state.savedPairs.isNotEmpty(),
                    tabBarHeight = tabHeight,
                    compactLevel = compactLevel,
                    paneWidth = (containerMaxWidth - horizPadding * 2).coerceAtLeast(120.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = horizPadding, end = horizPadding, top = topPadding, bottom = bottomPadding)
                ) {
                    // Hero Rate Card - Capped only on ultra-short displays / large font scales to preserve usable keypad
                    val cardContainerModifier = if (calculatorSubTab == 0) {
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = portraitMaxCardHeight)
                            .verticalScroll(rememberScrollState())
                    } else {
                        Modifier.fillMaxWidth()
                    }
                    Box(modifier = cardContainerModifier) {
                        RateDisplayCard(
                            state = state,
                            onBaseClick = {
                                isSelectingBase = true
                                coroutineScope.launch { sheetState.show() }
                            },
                            onTargetClick = {
                                isSelectingTarget = true
                                coroutineScope.launch { sheetState.show() }
                            },
                            onSwap = onSwap,
                            onToggleSave = onToggleSavePair,
                            onBaseAmountClick = {
                                calculatorSubTab = 0
                                onBaseAmountClick()
                            },
                            onTargetAmountClick = {
                                calculatorSubTab = 0
                                onTargetAmountClick()
                            },
                            onPasteBaseAmount = { pasted ->
                                calculatorSubTab = 0
                                onPasteBaseAmount(pasted)
                            },
                            onPasteTargetAmount = { pasted ->
                                calculatorSubTab = 0
                                onPasteTargetAmount(pasted)
                            },
                            onSyncRates = onSyncRates,
                            compactLevel = compactLevel
                        )
                    }

                    Spacer(modifier = Modifier.height(cardGap))

                    // Sub Tab Row: Keypad vs Compare - Non-scrolling
                    PrimaryTabRow(
                        selectedTabIndex = calculatorSubTab,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.primary,
                        divider = {},
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(tabHeight)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    ) {
                        Tab(
                            selected = calculatorSubTab == 0,
                            onClick = { calculatorSubTab = 0 },
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .height(tabHeight)
                                .background(
                                    if (calculatorSubTab == 0) MaterialTheme.colorScheme.surface
                                    else androidx.compose.ui.graphics.Color.Transparent
                                )
                                .testTag("tab_keypad")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "Keypad",
                                    fontWeight = if (calculatorSubTab == 0) FontWeight.Bold else FontWeight.SemiBold
                                )
                            }
                        }
                        Tab(
                            selected = calculatorSubTab == 1,
                            onClick = { calculatorSubTab = 1 },
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .height(tabHeight)
                                .background(
                                    if (calculatorSubTab == 1) MaterialTheme.colorScheme.surface
                                    else androidx.compose.ui.graphics.Color.Transparent
                                )
                                .testTag("tab_compare")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "Compare",
                                    fontWeight = if (calculatorSubTab == 1) FontWeight.Bold else FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Only the Compare sub-tab is scrollable
                    if (calculatorSubTab == 1) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                        ) {
                            MultiCompareSection(
                                state = state,
                                onSelectTarget = { code ->
                                    if (state.activeInputSource == ActiveInputSource.BASE) {
                                        onTargetCurrencyChange(code)
                                    } else {
                                        onBaseCurrencyChange(code)
                                    }
                                    calculatorSubTab = 0
                                }
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.height(if (compactLevel >= 2) 4.dp else 6.dp))
                        AdaptiveBottomKeypadSection(
                            hasStrip = state.savedPairs.isNotEmpty(),
                            stripContent = {
                                FavoritePairsSelectorStrip(
                                    savedPairs = state.savedPairs,
                                    currentBase = state.baseCurrency,
                                    currentTarget = state.targetCurrency,
                                    onSelectPair = onSelectPair,
                                    onLongClickPair = { pair ->
                                        pairToEdit = pair
                                        editBase = pair.baseCurrency
                                        editTarget = pair.targetCurrency
                                    },
                                    compact = compactLevel >= 2
                                )
                            },
                            onKeyPress = onKeypadPress,
                            containerHeight = containerMaxHeight
                        )
                    }
                }
            }

        // Base Currency Selector Sheet
        if (isSelectingBase) {
            CurrencySelectSheet(
                sheetState = sheetState,
                title = "Select Base Currency (You Send)",
                selectedCode = state.baseCurrency,
                pinnedCurrencies = state.pinnedCurrencies,
                onDismiss = {
                    isSelectingBase = false
                    coroutineScope.launch { sheetState.hide() }
                },
                onCurrencySelected = { code ->
                    onBaseCurrencyChange(code)
                    isSelectingBase = false
                    coroutineScope.launch { sheetState.hide() }
                }
            )
        }

        // Target Currency Selector Sheet
        if (isSelectingTarget) {
            CurrencySelectSheet(
                sheetState = sheetState,
                title = "Select Target Currency (You Receive)",
                selectedCode = state.targetCurrency,
                pinnedCurrencies = state.pinnedCurrencies,
                onDismiss = {
                    isSelectingTarget = false
                    coroutineScope.launch { sheetState.hide() }
                },
                onCurrencySelected = { code ->
                    onTargetCurrencyChange(code)
                    isSelectingTarget = false
                    coroutineScope.launch { sheetState.hide() }
                }
            )
        }

        // Edit Favorite Pair Dialog
        pairToEdit?.let { targetPair ->
            AlertDialog(
                onDismissRequest = { pairToEdit = null },
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                tonalElevation = 0.dp,
                title = { Text("Edit Favorite Pair", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Choose the currencies for this favorite pair slot:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // From Currency picker button
                        val baseCurr = CurrencyCatalog.getCurrency(editBase)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    isEditingPickBase = true
                                    coroutineScope.launch { editSheetState.show() }
                                }
                                .testTag("edit_pair_from_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("From: ", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                Text("${baseCurr.flag} ${baseCurr.code} - ${baseCurr.name}", color = MaterialTheme.colorScheme.onSurface)
                            }
                        }

                        // To Currency picker button
                        val targetCurr = CurrencyCatalog.getCurrency(editTarget)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    isEditingPickTarget = true
                                    coroutineScope.launch { editSheetState.show() }
                                }
                                .testTag("edit_pair_to_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("To: ", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                Text("${targetCurr.flag} ${targetCurr.code} - ${targetCurr.name}", color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (editBase.isNotEmpty() && editTarget.isNotEmpty() && editBase != editTarget) {
                                onUpdateSavedPair(targetPair.id, editBase, editTarget)
                            }
                            pairToEdit = null
                        },
                        modifier = Modifier.testTag("edit_pair_save_btn")
                    ) {
                        Text("Save Changes")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pairToEdit = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Sheet to pick Base Currency while editing pair
        if (isEditingPickBase) {
            CurrencySelectSheet(
                sheetState = editSheetState,
                title = "Select From Currency",
                selectedCode = editBase,
                pinnedCurrencies = state.pinnedCurrencies,
                onDismiss = {
                    isEditingPickBase = false
                    coroutineScope.launch { editSheetState.hide() }
                },
                onCurrencySelected = { code ->
                    editBase = code
                    isEditingPickBase = false
                    coroutineScope.launch { editSheetState.hide() }
                }
            )
        }

        // Sheet to pick Target Currency while editing pair
        if (isEditingPickTarget) {
            CurrencySelectSheet(
                sheetState = editSheetState,
                title = "Select To Currency",
                selectedCode = editTarget,
                pinnedCurrencies = state.pinnedCurrencies,
                onDismiss = {
                    isEditingPickTarget = false
                    coroutineScope.launch { editSheetState.hide() }
                },
                onCurrencySelected = { code ->
                    editTarget = code
                    isEditingPickTarget = false
                    coroutineScope.launch { editSheetState.hide() }
                }
            )
        }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoritePairsSelectorStrip(
    savedPairs: List<SavedCurrencyPairEntity>,
    currentBase: String,
    currentTarget: String,
    onSelectPair: (String, String) -> Unit,
    onLongClickPair: (SavedCurrencyPairEntity) -> Unit = {},
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (savedPairs.isEmpty()) return

    // Limit to 5 favorite currency pairs
    val displayPairs = remember(savedPairs) { savedPairs.take(5) }
    val chipShape = RoundedCornerShape(if (compact) 12.dp else 14.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = if (compact) 1.dp else 2.dp),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        displayPairs.forEach { pair ->
            val isSelected = pair.baseCurrency == currentBase && pair.targetCurrency == currentTarget
            val baseCurrency = CurrencyCatalog.getCurrency(pair.baseCurrency)
            val targetCurrency = CurrencyCatalog.getCurrency(pair.targetCurrency)

            Surface(
                modifier = Modifier
                    .heightIn(
                        min = if (compact) 30.dp else 38.dp,
                        max = if (compact) 34.dp else 42.dp
                    )
                    .clip(chipShape)
                    .combinedClickable(
                        onClick = { onSelectPair(pair.baseCurrency, pair.targetCurrency) },
                        onLongClick = { onLongClickPair(pair) }
                    )
                    .testTag("chip_favorite_pair_${pair.baseCurrency}_${pair.targetCurrency}"),
                shape = chipShape,
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    if (isSelected) 1.5.dp else 1.dp,
                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                shadowElevation = if (isSelected) 0.dp else 1.dp,
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = if (compact) 10.dp else 12.dp,
                        vertical = if (compact) 4.dp else 7.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 6.dp)
                ) {
                    Text(
                        text = "${baseCurrency.flag}${targetCurrency.flag}",
                        style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                        fontSize = if (compact) 13.sp else 14.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "${pair.baseCurrency} / ${pair.targetCurrency}",
                        style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
