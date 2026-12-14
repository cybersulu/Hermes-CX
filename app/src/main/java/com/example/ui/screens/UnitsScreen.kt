package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SquareFoot
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ConversionUnit
import com.example.data.model.UnitCatalog
import com.example.data.model.UnitCategory
import com.example.ui.ActiveInputSource
import com.example.ui.UnitsUiState
import com.example.ui.components.AdaptiveBottomKeypadSection
import com.example.ui.components.AmountContextMenu
import com.example.ui.components.CategoryOrderDialog
import com.example.ui.components.FoldableCompareHeader
import com.example.ui.components.FoldableSplitLayout
import com.example.ui.components.UnitSelectSheet
import com.example.ui.components.computeCompactLevel
import com.example.ui.components.computeMaxConversionCardHeight
import com.example.ui.components.createLocaleNumberFormatter
import com.example.ui.components.formatInputAmountForLocale
import com.example.ui.components.isCompactLandscapeScreen
import com.example.ui.components.isFoldableSplitScreen
import com.example.ui.components.rememberDeviceFormatLocale
import com.example.ui.theme.blendColors
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun UnitsScreen(
    state: UnitsUiState,
    onCategoryChange: (UnitCategory) -> Unit,
    onCategoryOrderChange: (List<UnitCategory>) -> Unit = {},
    onFromUnitChange: (ConversionUnit) -> Unit,
    onToUnitChange: (ConversionUnit) -> Unit,
    onSwapUnits: () -> Unit,
    onKeypadPress: (String) -> Unit,
    onFromAmountClick: () -> Unit,
    onToAmountClick: () -> Unit,
    onPasteFromAmount: (String) -> Unit = {},
    onPasteToAmount: (String) -> Unit = {},
    isFoldableKeypadOnRight: Boolean = false,
    onToggleFoldablePanes: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isSelectingFrom by remember { mutableStateOf(false) }
    var isSelectingTo by remember { mutableStateOf(false) }
    var showCategoryOrderDialog by remember { mutableStateOf(false) }
    var unitsSubTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Keypad, 1 = All Units

    val formatLocale = rememberDeviceFormatLocale()
    val formatter = remember(formatLocale) {
        createLocaleNumberFormatter(
            minDecimals = 0,
            maxDecimals = 6,
            locale = formatLocale
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("units_screen")
    ) {
        val containerMaxWidth = maxWidth
        val containerMaxHeight = maxHeight
        val useFoldableSplit = isFoldableSplitScreen(maxWidth = containerMaxWidth, maxHeight = containerMaxHeight)
        val useCompactLandscape = isCompactLandscapeScreen(maxWidth = containerMaxWidth, maxHeight = containerMaxHeight)
        val compactLevel = computeCompactLevel(
            maxHeight = containerMaxHeight,
            isSplitScreen = useFoldableSplit
        )

        if (useFoldableSplit) {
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
                        hasStrip = true,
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
                            UnitConversionCard(
                                state = state,
                                formatter = formatter,
                                formatLocale = formatLocale,
                                onSelectFromUnit = {
                                    isSelectingFrom = true
                                    coroutineScope.launch { sheetState.show() }
                                },
                                onSelectToUnit = {
                                    isSelectingTo = true
                                    coroutineScope.launch { sheetState.show() }
                                },
                                onSwapUnits = onSwapUnits,
                                onFromAmountClick = onFromAmountClick,
                                onToAmountClick = onToAmountClick,
                                onPasteFromAmount = onPasteFromAmount,
                                onPasteToAmount = onPasteToAmount,
                                compactLevel = compactLevel
                            )
                        }
                        Spacer(modifier = Modifier.height(if (compactLevel >= 2) 4.dp else 8.dp))
                        AdaptiveBottomKeypadSection(
                            hasStrip = true,
                            stripContent = {
                                UnitCategorySelectorStrip(
                                    categories = state.categoryOrder,
                                    selectedCategory = state.selectedCategory,
                                    onCategoryChange = onCategoryChange,
                                    onLongClickCategory = { showCategoryOrderDialog = true },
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
                            subtitle = "${formatter.format(state.numericFromAmount)} ${state.fromUnit.symbol} • ${state.selectedCategory.displayName}",
                            isKeypadOnRight = isFoldableKeypadOnRight,
                            onSwapSides = onToggleFoldablePanes,
                            tagPrefix = "units"
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        UnitsComparisonList(
                            state = state,
                            formatter = formatter,
                            onSelectTargetUnit = { unit ->
                                onToUnitChange(unit)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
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
                    UnitConversionCard(
                        state = state,
                        formatter = formatter,
                        formatLocale = formatLocale,
                        onSelectFromUnit = {
                            isSelectingFrom = true
                            coroutineScope.launch { sheetState.show() }
                        },
                        onSelectToUnit = {
                            isSelectingTo = true
                            coroutineScope.launch { sheetState.show() }
                        },
                        onSwapUnits = onSwapUnits,
                        onFromAmountClick = {
                            unitsSubTab = 0
                            onFromAmountClick()
                        },
                        onToAmountClick = {
                            unitsSubTab = 0
                            onToAmountClick()
                        },
                        onPasteFromAmount = { pasted ->
                            unitsSubTab = 0
                            onPasteFromAmount(pasted)
                        },
                        onPasteToAmount = { pasted ->
                            unitsSubTab = 0
                            onPasteToAmount(pasted)
                        },
                        compactLevel = 2
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    PrimaryTabRow(
                        selectedTabIndex = unitsSubTab,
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
                            selected = unitsSubTab == 0,
                            onClick = { unitsSubTab = 0 },
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .height(34.dp)
                                .background(
                                    if (unitsSubTab == 0) MaterialTheme.colorScheme.surface
                                    else androidx.compose.ui.graphics.Color.Transparent
                                )
                                .testTag("tab_unit_keypad")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "Keypad",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (unitsSubTab == 0) FontWeight.Bold else FontWeight.SemiBold
                                )
                            }
                        }
                        Tab(
                            selected = unitsSubTab == 1,
                            onClick = { unitsSubTab = 1 },
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .height(34.dp)
                                .background(
                                    if (unitsSubTab == 1) MaterialTheme.colorScheme.surface
                                    else androidx.compose.ui.graphics.Color.Transparent
                                )
                                .testTag("tab_unit_compare")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "Compare",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (unitsSubTab == 1) FontWeight.Bold else FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    if (unitsSubTab == 1) {
                        Spacer(modifier = Modifier.height(6.dp))
                        UnitsComparisonList(
                            state = state,
                            formatter = formatter,
                            onSelectTargetUnit = { unit ->
                                onToUnitChange(unit)
                                unitsSubTab = 0
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.height(4.dp))
                        AdaptiveBottomKeypadSection(
                            hasStrip = true,
                            stripContent = {
                                UnitCategorySelectorStrip(
                                    categories = state.categoryOrder,
                                    selectedCategory = state.selectedCategory,
                                    onCategoryChange = onCategoryChange,
                                    onLongClickCategory = { showCategoryOrderDialog = true },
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
                hasStrip = true,
                tabBarHeight = tabHeight,
                compactLevel = compactLevel,
                paneWidth = (containerMaxWidth - horizPadding * 2).coerceAtLeast(120.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = horizPadding, end = horizPadding, top = topPadding, bottom = bottomPadding)
            ) {
                val cardContainerModifier = if (unitsSubTab == 0) {
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = portraitMaxCardHeight)
                        .verticalScroll(rememberScrollState())
                } else {
                    Modifier.fillMaxWidth()
                }
                Box(modifier = cardContainerModifier) {
                    UnitConversionCard(
                        state = state,
                        formatter = formatter,
                        formatLocale = formatLocale,
                        onSelectFromUnit = {
                            isSelectingFrom = true
                            coroutineScope.launch { sheetState.show() }
                        },
                        onSelectToUnit = {
                            isSelectingTo = true
                            coroutineScope.launch { sheetState.show() }
                        },
                        onSwapUnits = onSwapUnits,
                        onFromAmountClick = {
                            unitsSubTab = 0
                            onFromAmountClick()
                        },
                        onToAmountClick = {
                            unitsSubTab = 0
                            onToAmountClick()
                        },
                        onPasteFromAmount = { pasted ->
                            unitsSubTab = 0
                            onPasteFromAmount(pasted)
                        },
                        onPasteToAmount = { pasted ->
                            unitsSubTab = 0
                            onPasteToAmount(pasted)
                        },
                        compactLevel = compactLevel
                    )
                }

                Spacer(modifier = Modifier.height(cardGap))

                // SUB TABS: KEYPAD VS ALL UNITS COMPARISON
                PrimaryTabRow(
                    selectedTabIndex = unitsSubTab,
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
                        selected = unitsSubTab == 0,
                        onClick = { unitsSubTab = 0 },
                        selectedContentColor = MaterialTheme.colorScheme.primary,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .height(tabHeight)
                            .background(
                                if (unitsSubTab == 0) MaterialTheme.colorScheme.surface
                                else androidx.compose.ui.graphics.Color.Transparent
                            )
                            .testTag("tab_unit_keypad")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                "Keypad",
                                fontWeight = if (unitsSubTab == 0) FontWeight.Bold else FontWeight.SemiBold
                            )
                        }
                    }
                    Tab(
                        selected = unitsSubTab == 1,
                        onClick = { unitsSubTab = 1 },
                        selectedContentColor = MaterialTheme.colorScheme.primary,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .height(tabHeight)
                            .background(
                                if (unitsSubTab == 1) MaterialTheme.colorScheme.surface
                                else androidx.compose.ui.graphics.Color.Transparent
                            )
                            .testTag("tab_unit_compare")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                "Compare",
                                fontWeight = if (unitsSubTab == 1) FontWeight.Bold else FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (unitsSubTab == 1) {
                    Spacer(modifier = Modifier.height(10.dp))
                    UnitsComparisonList(
                        state = state,
                        formatter = formatter,
                        onSelectTargetUnit = { unit ->
                            onToUnitChange(unit)
                            unitsSubTab = 0
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }

                // Keypad area anchored consistently at the bottom with proportional height & width scaling
                if (unitsSubTab == 0) {
                    Spacer(modifier = Modifier.height(if (compactLevel >= 2) 4.dp else 6.dp))
                    AdaptiveBottomKeypadSection(
                        hasStrip = true,
                        stripContent = {
                            UnitCategorySelectorStrip(
                                categories = state.categoryOrder,
                                selectedCategory = state.selectedCategory,
                                onCategoryChange = onCategoryChange,
                                onLongClickCategory = { showCategoryOrderDialog = true },
                                compact = compactLevel >= 2
                            )
                        },
                        onKeyPress = onKeypadPress,
                        containerHeight = containerMaxHeight
                    )
                }
            }
        }
    }

    // FROM UNIT SELECT SHEET
    if (isSelectingFrom) {
        UnitSelectSheet(
            sheetState = sheetState,
            title = "Select Source Unit",
            category = state.selectedCategory,
            selectedUnitId = state.fromUnit.id,
            onDismiss = {
                isSelectingFrom = false
                coroutineScope.launch { sheetState.hide() }
            },
            onUnitSelected = { unit ->
                onFromUnitChange(unit)
                isSelectingFrom = false
                coroutineScope.launch { sheetState.hide() }
            }
        )
    }

    // TO UNIT SELECT SHEET
    if (isSelectingTo) {
        UnitSelectSheet(
            sheetState = sheetState,
            title = "Select Target Unit",
            category = state.selectedCategory,
            selectedUnitId = state.toUnit.id,
            onDismiss = {
                isSelectingTo = false
                coroutineScope.launch { sheetState.hide() }
            },
            onUnitSelected = { unit ->
                onToUnitChange(unit)
                isSelectingTo = false
                coroutineScope.launch { sheetState.hide() }
            }
        )
    }

    // REORDER CATEGORIES DIALOG
    if (showCategoryOrderDialog) {
        CategoryOrderDialog(
            currentOrder = state.categoryOrder,
            selectedCategory = state.selectedCategory,
            iconForCategory = ::getCategoryIcon,
            onDismiss = { showCategoryOrderDialog = false },
            onSaveOrder = { newOrder ->
                onCategoryOrderChange(newOrder)
                showCategoryOrderDialog = false
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UnitConversionCard(
    state: UnitsUiState,
    formatter: NumberFormat,
    formatLocale: Locale,
    onSelectFromUnit: () -> Unit,
    onSelectToUnit: () -> Unit,
    onSwapUnits: () -> Unit,
    onFromAmountClick: () -> Unit,
    onToAmountClick: () -> Unit,
    onPasteFromAmount: (String) -> Unit,
    onPasteToAmount: (String) -> Unit,
    compactLevel: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var showFromAmountMenu by remember { mutableStateOf(false) }
    var showToAmountMenu by remember { mutableStateOf(false) }
    var rotationAngle by remember { mutableFloatStateOf(0f) }
    val animatedRotation by animateFloatAsState(
        targetValue = rotationAngle,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
        label = "unit_swap_rotation"
    )

    val cardCornerRadius = when (compactLevel) {
        0 -> 28.dp
        1 -> 24.dp
        2 -> 20.dp
        else -> 18.dp
    }
    val cardHorizPadding = if (compactLevel >= 2) 12.dp else 16.dp
    val cardVertPadding = when (compactLevel) {
        0 -> 14.dp
        1 -> 10.dp
        2 -> 8.dp
        else -> 6.dp
    }
    val bannerVertPadding = when (compactLevel) {
        0 -> 10.dp
        1 -> 7.dp
        2 -> 5.dp
        else -> 4.dp
    }
    val bannerSpacer = when (compactLevel) {
        0 -> 14.dp
        1 -> 8.dp
        2 -> 6.dp
        else -> 4.dp
    }
    val minRowHeight = when (compactLevel) {
        0 -> 72.dp
        1 -> 58.dp
        2 -> 48.dp
        else -> 42.dp
    }
    val boxCornerRadius = when (compactLevel) {
        0 -> 18.dp
        1 -> 16.dp
        2 -> 14.dp
        else -> 12.dp
    }
    val boxHorizPadding = when (compactLevel) {
        0 -> 14.dp
        1 -> 12.dp
        else -> 10.dp
    }
    val boxVertPadding = when (compactLevel) {
        0 -> 10.dp
        1 -> 7.dp
        2 -> 4.dp
        else -> 3.dp
    }
    val rowGap = if (compactLevel >= 2) 8.dp else 12.dp
    val unitBadgeSize = when (compactLevel) {
        0 -> 36.dp
        1 -> 32.dp
        2 -> 28.dp
        else -> 24.dp
    }
    val unitBadgeFontSize = if (compactLevel >= 2) 11.sp else 13.sp
    val swapButtonSize = when (compactLevel) {
        0 -> 48.dp
        1 -> 40.dp
        2 -> 34.dp
        else -> 28.dp
    }
    val swapIconSize = when (compactLevel) {
        0 -> 26.dp
        1 -> 22.dp
        2 -> 19.dp
        else -> 16.dp
    }
    val swapVertPadding = when (compactLevel) {
        0 -> 6.dp
        1 -> 3.dp
        2 -> 2.dp
        else -> 1.dp
    }
    val baseMaxFont = when (compactLevel) {
        0 -> 28f
        1 -> 24f
        2 -> 20f
        else -> 18f
    }
    val copyBtnModifier = when (compactLevel) {
        0 -> Modifier
        1 -> Modifier.height(36.dp)
        else -> Modifier.height(32.dp)
    }
    val copyBtnPadding = if (compactLevel >= 2) {
        PaddingValues(horizontal = 10.dp, vertical = 4.dp)
    } else {
        PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    }

    // HERO UNIT CONVERSION CARD - Non-scrolling
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("unit_conversion_card"),
        shape = RoundedCornerShape(cardCornerRadius),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = cardHorizPadding, vertical = cardVertPadding)
        ) {
            // FORMULA BANNER
            Surface(
                shape = RoundedCornerShape(boxCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("unit_formula_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = boxHorizPadding, vertical = bannerVertPadding),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = "Formula / Rate",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = state.formulaText,
                            style = if (compactLevel >= 2) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("unit_formula_text")
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            val resultText = "${formatter.format(state.numericFromAmount)} ${state.fromUnit.symbol} = ${formatter.format(state.numericToAmount)} ${state.toUnit.symbol}"
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("Unit Conversion", resultText)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "Copied: $resultText", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(if (compactLevel >= 2) 10.dp else 12.dp),
                        contentPadding = copyBtnPadding,
                        modifier = copyBtnModifier.testTag("btn_copy_unit_result")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy result",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Copy",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(bannerSpacer))

            // FROM UNIT ROW (Top Position)
            val isFromActive = state.activeInputSource == ActiveInputSource.BASE
            val fromDisplayValue = if (isFromActive) {
                formatInputAmountForLocale(state.inputAmount.ifEmpty { "0" }, formatLocale)
            } else {
                formatter.format(state.numericFromAmount)
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val maxAmountWidth = (maxWidth - rowGap) * 0.48f
                var fromRowHeight by remember(minRowHeight) { mutableStateOf(minRowHeight) }
                val fromFontSize = when {
                    fromDisplayValue.length > 13 -> (baseMaxFont * 0.56f).sp
                    fromDisplayValue.length > 11 -> (baseMaxFont * 0.65f).sp
                    fromDisplayValue.length > 8 -> (baseMaxFont * 0.75f).sp
                    fromDisplayValue.length > 6 -> (baseMaxFont * 0.86f).sp
                    else -> baseMaxFont.sp
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = minRowHeight),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // From Unit Selector Capsule
                    Surface(
                        shape = RoundedCornerShape(boxCornerRadius),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .heightIn(min = fromRowHeight)
                            .clip(RoundedCornerShape(boxCornerRadius))
                            .clickable(onClick = onSelectFromUnit)
                            .testTag("from_unit_selector")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = boxHorizPadding, vertical = boxVertPadding),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(unitBadgeSize)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = state.fromUnit.symbol.take(3),
                                    fontSize = unitBadgeFontSize,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.width(if (compactLevel >= 2) 8.dp else 10.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = state.fromUnit.name,
                                        style = if (compactLevel >= 2) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = state.fromUnit.symbol,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(rowGap))

                    // From Amount Box (Tap to edit, long-press to copy/paste)
                    Box(modifier = Modifier.widthIn(max = maxAmountWidth)) {
                        Surface(
                            shape = RoundedCornerShape(boxCornerRadius),
                            color = if (isFromActive) {
                                if (state.isAmountHighlighted) {
                                    blendColors(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = if (isFromActive) {
                                BorderStroke(if (state.isAmountHighlighted) 2.5.dp else 2.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            },
                            modifier = Modifier
                                .heightIn(min = minRowHeight)
                                .onSizeChanged { size ->
                                    val measuredHeight = maxOf(minRowHeight, with(density) { size.height.toDp() })
                                    if (measuredHeight != fromRowHeight) {
                                        fromRowHeight = measuredHeight
                                    }
                                }
                                .clip(RoundedCornerShape(boxCornerRadius))
                                .combinedClickable(
                                    onClick = onFromAmountClick,
                                    onLongClick = { showFromAmountMenu = true }
                                )
                                .testTag("from_unit_amount_box")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = boxHorizPadding, vertical = boxVertPadding)
                            ) {
                                AnimatedContent(
                                    targetState = fromDisplayValue,
                                    transitionSpec = {
                                        slideInVertically { it / 2 } togetherWith slideOutVertically { -it / 2 }
                                    },
                                    label = "from_amount_text"
                                ) { text ->
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontSize = fromFontSize,
                                        lineHeight = (fromFontSize.value * 1.12f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isFromActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.End,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = if (isFromActive) "Active • ${state.fromUnit.symbol}" else "Tap to edit • ${state.fromUnit.symbol}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isFromActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        AmountContextMenu(
                            expanded = showFromAmountMenu,
                            onDismiss = { showFromAmountMenu = false },
                            amountToCopy = fromDisplayValue,
                            clipboardLabel = "${state.fromUnit.name} Amount",
                            allowNegative = state.selectedCategory == UnitCategory.TEMPERATURE,
                            tagPrefix = "from_unit",
                            onPasteAmount = onPasteFromAmount
                        )
                    }
                }
            }

            // SWAP BUTTON
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = swapVertPadding),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .size(swapButtonSize)
                        .clip(CircleShape)
                        .clickable {
                            rotationAngle += 180f
                            onSwapUnits()
                        }
                        .testTag("btn_swap_units"),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    tonalElevation = 4.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = "Swap Units",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .size(swapIconSize)
                                .rotate(animatedRotation)
                        )
                    }
                }
            }

            // TO UNIT ROW (Bottom Position)
            val isToActive = state.activeInputSource == ActiveInputSource.TARGET
            val toDisplayValue = if (isToActive) {
                formatInputAmountForLocale(state.inputAmount.ifEmpty { "0" }, formatLocale)
            } else {
                formatter.format(state.numericToAmount)
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val maxAmountWidth = (maxWidth - rowGap) * 0.48f
                var toRowHeight by remember(minRowHeight) { mutableStateOf(minRowHeight) }
                val toFontSize = when {
                    toDisplayValue.length > 13 -> (baseMaxFont * 0.56f).sp
                    toDisplayValue.length > 11 -> (baseMaxFont * 0.65f).sp
                    toDisplayValue.length > 8 -> (baseMaxFont * 0.75f).sp
                    toDisplayValue.length > 6 -> (baseMaxFont * 0.86f).sp
                    else -> baseMaxFont.sp
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = minRowHeight),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // To Unit Selector Capsule
                    Surface(
                        shape = RoundedCornerShape(boxCornerRadius),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .heightIn(min = toRowHeight)
                            .clip(RoundedCornerShape(boxCornerRadius))
                            .clickable(onClick = onSelectToUnit)
                            .testTag("to_unit_selector")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = boxHorizPadding, vertical = boxVertPadding),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(unitBadgeSize)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = state.toUnit.symbol.take(3),
                                    fontSize = unitBadgeFontSize,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.width(if (compactLevel >= 2) 8.dp else 10.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = state.toUnit.name,
                                        style = if (compactLevel >= 2) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = state.toUnit.symbol,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(rowGap))

                    // To Amount Box (Tap to edit, long-press to copy/paste)
                    Box(modifier = Modifier.widthIn(max = maxAmountWidth)) {
                        Surface(
                            shape = RoundedCornerShape(boxCornerRadius),
                            color = if (isToActive) {
                                if (state.isAmountHighlighted) {
                                    blendColors(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = if (isToActive) {
                                BorderStroke(if (state.isAmountHighlighted) 2.5.dp else 2.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            },
                            modifier = Modifier
                                .heightIn(min = minRowHeight)
                                .onSizeChanged { size ->
                                    val measuredHeight = maxOf(minRowHeight, with(density) { size.height.toDp() })
                                    if (measuredHeight != toRowHeight) {
                                        toRowHeight = measuredHeight
                                    }
                                }
                                .clip(RoundedCornerShape(boxCornerRadius))
                                .combinedClickable(
                                    onClick = onToAmountClick,
                                    onLongClick = { showToAmountMenu = true }
                                )
                                .testTag("to_unit_amount_box")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = boxHorizPadding, vertical = boxVertPadding)
                            ) {
                                AnimatedContent(
                                    targetState = toDisplayValue,
                                    transitionSpec = {
                                        slideInVertically { it / 2 } togetherWith slideOutVertically { -it / 2 }
                                    },
                                    label = "to_amount_text"
                                ) { text ->
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontSize = toFontSize,
                                        lineHeight = (toFontSize.value * 1.12f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isToActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.End,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = if (isToActive) "Active • ${state.toUnit.symbol}" else "Tap to edit • ${state.toUnit.symbol}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isToActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        AmountContextMenu(
                            expanded = showToAmountMenu,
                            onDismiss = { showToAmountMenu = false },
                            amountToCopy = toDisplayValue,
                            clipboardLabel = "${state.toUnit.name} Amount",
                            allowNegative = state.selectedCategory == UnitCategory.TEMPERATURE,
                            tagPrefix = "to_unit",
                            onPasteAmount = onPasteToAmount
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UnitsComparisonList(
    state: UnitsUiState,
    formatter: NumberFormat,
    onSelectTargetUnit: (ConversionUnit) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .testTag("all_units_comparison_list"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        state.liveComparisons.forEach { (unit, convertedVal) ->
            val isCurrentTarget = unit.id == state.toUnit.id
            val isCurrentFrom = unit.id == state.fromUnit.id

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = when {
                    isCurrentTarget -> MaterialTheme.colorScheme.primaryContainer
                    isCurrentFrom -> MaterialTheme.colorScheme.secondaryContainer
                    else -> MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    if (isCurrentTarget) 1.5.dp else 1.dp,
                    when {
                        isCurrentTarget -> MaterialTheme.colorScheme.primary
                        isCurrentFrom -> MaterialTheme.colorScheme.outline
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                shadowElevation = if (isCurrentTarget || isCurrentFrom) 0.dp else 1.dp,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        if (!isCurrentFrom) {
                            onSelectTargetUnit(unit)
                        }
                    }
                    .testTag("compare_item_${unit.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = unit.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isCurrentFrom) "Input Unit" else if (isCurrentTarget) "Target Unit" else "Tap to set as target",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCurrentTarget || isCurrentFrom) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = formatter.format(convertedVal),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = unit.symbol,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UnitCategorySelectorStrip(
    categories: List<UnitCategory>,
    selectedCategory: UnitCategory,
    onCategoryChange: (UnitCategory) -> Unit,
    onLongClickCategory: () -> Unit = {},
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val chipShape = RoundedCornerShape(if (compact) 12.dp else 14.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = if (compact) 1.dp else 2.dp),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        categories.forEach { category ->
            val isSelected = category == selectedCategory
            Surface(
                modifier = Modifier
                    .heightIn(
                        min = if (compact) 30.dp else 38.dp,
                        max = if (compact) 34.dp else 42.dp
                    )
                    .clip(chipShape)
                    .combinedClickable(
                        onClick = { onCategoryChange(category) },
                        onLongClick = onLongClickCategory
                    )
                    .testTag("chip_category_${category.id}"),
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
                    Icon(
                        imageVector = getCategoryIcon(category),
                        contentDescription = category.displayName,
                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(if (compact) 16.dp else 18.dp)
                    )
                    Text(
                        text = category.displayName,
                        style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                        lineHeight = if (compact) 18.sp else 24.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun getCategoryIcon(category: UnitCategory): ImageVector {
    return when (category) {
        UnitCategory.LENGTH -> Icons.Default.Straighten
        UnitCategory.MASS -> Icons.Default.Scale
        UnitCategory.TEMPERATURE -> Icons.Default.Thermostat
        UnitCategory.VOLUME -> Icons.Default.WaterDrop
        UnitCategory.AREA -> Icons.Default.SquareFoot
        UnitCategory.SPEED -> Icons.Default.Speed
        UnitCategory.TIME -> Icons.Default.Schedule
        UnitCategory.DIGITAL -> Icons.Default.Storage
        UnitCategory.PRESSURE -> Icons.Default.Compress
        UnitCategory.ENERGY -> Icons.Default.Bolt
    }
}
