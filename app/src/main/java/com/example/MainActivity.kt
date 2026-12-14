package com.example

import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainViewModel
import com.example.ui.screens.CurrencyScreen
import com.example.ui.screens.MarketRatesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UnitsScreen
import com.example.ui.theme.MyApplicationTheme

enum class Screen(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    CALCULATOR(
        title = "Currency",
        selectedIcon = Icons.Filled.CurrencyExchange,
        unselectedIcon = Icons.Outlined.CurrencyExchange,
        testTag = "nav_calculator"
    ),
    RATES(
        title = "Market",
        selectedIcon = Icons.AutoMirrored.Filled.TrendingUp,
        unselectedIcon = Icons.AutoMirrored.Outlined.TrendingUp,
        testTag = "nav_rates"
    ),
    UNITS(
        title = "Units",
        selectedIcon = Icons.Filled.Straighten,
        unselectedIcon = Icons.Outlined.Straighten,
        testTag = "nav_units"
    ),
    SETTINGS(
        title = "Settings",
        selectedIcon = Icons.Filled.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_settings"
    )
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_MyApplication)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_NOSENSOR

        handleWidgetIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val unitsState by viewModel.unitsState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (uiState.themeMode) {
                1 -> false
                2 -> true
                else -> systemDark
            }

            DisposableEffect(isDark) {
                val barStyle = if (isDark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
                onDispose {}
            }

            MyApplicationTheme(
                themeMode = uiState.themeMode,
                themeColorId = uiState.themeColorId,
                customThemeColor = uiState.customThemeColor
            ) {
                var currentScreenIndex by rememberSaveable { mutableIntStateOf(0) }

                // BackHandler returns to Currency screen if on another tab
                if (currentScreenIndex != 0) {
                    BackHandler {
                        currentScreenIndex = 0
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        CompactBottomNavigationBar(
                            currentScreenIndex = currentScreenIndex,
                            onSelectScreen = { currentScreenIndex = it }
                        )
                    }
                ) { innerPadding ->
                    AnimatedContent(
                        targetState = currentScreenIndex,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "screen_transition",
                        modifier = Modifier
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding)
                    ) { index ->
                        when (Screen.entries[index]) {
                            Screen.CALCULATOR -> {
                                CurrencyScreen(
                                    state = uiState,
                                    onBaseCurrencyChange = viewModel::setBaseCurrency,
                                    onTargetCurrencyChange = viewModel::setTargetCurrency,
                                    onSwap = viewModel::swapCurrencies,
                                    onKeypadPress = viewModel::appendKeypad,
                                    onQuickAmountSelected = viewModel::quickSetAmount,
                                    onToggleSavePair = viewModel::toggleSaveCurrentPair,
                                    onSelectPair = viewModel::selectPair,
                                    onUpdateSavedPair = viewModel::updateSavedPair,
                                    onSyncRates = { viewModel.syncRates(force = true) },
                                    onDismissSyncMessage = viewModel::dismissSyncMessage,
                                    onAmountClick = viewModel::selectBaseInput,
                                    onBaseAmountClick = viewModel::selectBaseInput,
                                    onTargetAmountClick = viewModel::selectTargetInput,
                                    onPasteBaseAmount = viewModel::pasteBaseAmount,
                                    onPasteTargetAmount = viewModel::pasteTargetAmount,
                                    isFoldableKeypadOnRight = uiState.isFoldableKeypadOnRight,
                                    onToggleFoldablePanes = viewModel::toggleFoldablePaneOrder
                                )
                            }
                            Screen.RATES -> {
                                MarketRatesScreen(
                                    state = uiState,
                                    onSelectBase = viewModel::setMarketBaseCurrency,
                                    onSelectTargetAndOpen = { targetCode ->
                                        viewModel.setTargetCurrency(targetCode)
                                        currentScreenIndex = 0 // Switch to calculator
                                    },
                                    onTogglePin = viewModel::togglePinCurrency,
                                    onSyncRates = { viewModel.syncRates(force = true) }
                                )
                            }
                            Screen.UNITS -> {
                                UnitsScreen(
                                    state = unitsState,
                                    onCategoryChange = viewModel::setUnitCategory,
                                    onCategoryOrderChange = viewModel::setUnitCategoryOrder,
                                    onFromUnitChange = viewModel::setFromUnit,
                                    onToUnitChange = viewModel::setToUnit,
                                    onSwapUnits = viewModel::swapUnits,
                                    onKeypadPress = viewModel::appendUnitKeypad,
                                    onFromAmountClick = viewModel::selectUnitFromInput,
                                    onToAmountClick = viewModel::selectUnitToInput,
                                    onPasteFromAmount = viewModel::pasteUnitFromAmount,
                                    onPasteToAmount = viewModel::pasteUnitToAmount,
                                    isFoldableKeypadOnRight = uiState.isFoldableKeypadOnRight,
                                    onToggleFoldablePanes = viewModel::toggleFoldablePaneOrder
                                )
                            }
                            Screen.SETTINGS -> {
                                SettingsScreen(
                                    state = uiState,
                                    onCadenceChange = viewModel::setCadenceMinutes,
                                    onThemeModeChange = viewModel::setThemeMode,
                                    onThemeColorChange = viewModel::setThemeColor,
                                    onCustomThemeColorChange = viewModel::setCustomThemeColor,
                                    onDecimalPlacesChange = viewModel::setDecimalPlaces,
                                    onFeeToggle = viewModel::setFeeEnabled,
                                    onFeePercentChange = viewModel::setFeePercent,
                                    onForceSync = { viewModel.syncRates(force = true) },
                                    onFoldableKeypadSideChange = viewModel::setFoldableKeypadOnRight
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        val base = intent?.getStringExtra("EXTRA_BASE_CURRENCY")
        val target = intent?.getStringExtra("EXTRA_TARGET_CURRENCY")
        if (!base.isNullOrBlank() && !target.isNullOrBlank()) {
            viewModel.selectPair(base, target)
        }
    }
}

internal val COMPACT_BOTTOM_BAR_CONTENT_HEIGHT = 54.dp

@Composable
internal fun CompactBottomNavigationBar(
    currentScreenIndex: Int,
    onSelectScreen: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("bottom_nav_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                    .height(COMPACT_BOTTOM_BAR_CONTENT_HEIGHT)
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Screen.entries.forEachIndexed { index, screen ->
                    val isSelected = currentScreenIndex == index
                    val iconTint = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val labelColor = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .minimumInteractiveComponentSize()
                            .selectable(
                                selected = isSelected,
                                onClick = { onSelectScreen(index) },
                                role = Role.Tab
                            )
                            .testTag(screen.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(50.dp)
                                .height(24.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        androidx.compose.ui.graphics.Color.Transparent
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) screen.selectedIcon else screen.unselectedIcon,
                                contentDescription = screen.title,
                                tint = iconTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = screen.title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
