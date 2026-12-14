package com.example.ui.components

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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CurrencyCatalog
import com.example.ui.ActiveInputSource
import com.example.ui.CurrencyUiState
import com.example.ui.theme.blendColors
import java.text.SimpleDateFormat
import java.util.Date

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RateDisplayCard(
    state: CurrencyUiState,
    onBaseClick: () -> Unit,
    onTargetClick: () -> Unit,
    onSwap: () -> Unit,
    onToggleSave: () -> Unit = {},
    onAmountClick: () -> Unit = {},
    onBaseAmountClick: () -> Unit = onAmountClick,
    onTargetAmountClick: () -> Unit = {},
    onPasteBaseAmount: (String) -> Unit = {},
    onPasteTargetAmount: (String) -> Unit = {},
    compactLevel: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var showTargetAmountMenu by remember { mutableStateOf(false) }
    var showBaseAmountMenu by remember { mutableStateOf(false) }
    var rotationState by remember { mutableFloatStateOf(0f) }
    val animatedRotation by animateFloatAsState(
        targetValue = rotationState,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
        label = "swap_rotation"
    )

    val baseCurrency = CurrencyCatalog.getCurrency(state.baseCurrency)
    val targetCurrency = CurrencyCatalog.getCurrency(state.targetCurrency)

    val formatLocale = rememberDeviceFormatLocale()
    val decimalCount = state.decimalPlaces.coerceIn(2, 4)
    val formatter = remember(decimalCount, formatLocale) {
        createLocaleNumberFormatter(
            minDecimals = decimalCount,
            maxDecimals = decimalCount,
            locale = formatLocale
        )
    }
    val rateFormatter = remember(formatLocale) {
        createLocaleNumberFormatter(
            minDecimals = 4,
            maxDecimals = 4,
            locale = formatLocale
        )
    }
    val timeFormatter = remember(formatLocale) { SimpleDateFormat("MMM d, HH:mm", formatLocale) }
    val formattedLastUpdate = remember(state.lastUpdatedMillis, timeFormatter) {
        if (state.lastUpdatedMillis > 0L) {
            timeFormatter.format(Date(state.lastUpdatedMillis))
        } else {
            null
        }
    }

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
    val flagFontSize = when (compactLevel) {
        0 -> 28.sp
        1 -> 24.sp
        2 -> 20.sp
        else -> 18.sp
    }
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

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rate_display_card"),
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
            // RATE FORMULA BANNER WITH RIGHT-ALIGNED COPY BUTTON
            Surface(
                shape = RoundedCornerShape(boxCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("current_exchange_rate_container")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = boxHorizPadding, vertical = bannerVertPadding),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Current Exchange Rate & Updated Timestamp (Left)
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
                        val primaryColor = MaterialTheme.colorScheme.primary
                        val onSurfaceColor = MaterialTheme.colorScheme.onSurface
                        Text(
                            text = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = onSurfaceVariantColor
                                    )
                                ) {
                                    append("1 ${targetCurrency.code} = ")
                                }
                                withStyle(
                                    SpanStyle(
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Black,
                                        color = primaryColor
                                    )
                                ) {
                                    append("${rateFormatter.format(state.inverseRate)} ")
                                }
                                withStyle(
                                    SpanStyle(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = onSurfaceColor
                                    )
                                ) {
                                    append(baseCurrency.code)
                                }
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("current_exchange_rate_text")
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val statusLabel = when {
                                formattedLastUpdate == null -> "Offline baseline rates"
                                state.isOffline -> "Offline • Updated $formattedLastUpdate"
                                else -> "Updated $formattedLastUpdate"
                            }
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("updated_timestamp_text")
                            )
                            if (state.isSyncing) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(12.dp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    FilledTonalButton(
                        onClick = {
                            val conversionText = if (state.activeInputSource == ActiveInputSource.BASE) {
                                "${formatter.format(state.numericBaseAmount)} ${baseCurrency.code} = ${formatter.format(state.numericTargetAmount)} ${targetCurrency.code}"
                            } else {
                                "${formatter.format(state.numericTargetAmount)} ${targetCurrency.code} = ${formatter.format(state.numericBaseAmount)} ${baseCurrency.code}"
                            }
                            val resultText = if (state.feeEnabled) {
                                "$conversionText (Net: ${formatter.format(state.recipientGets)} ${targetCurrency.code})"
                            } else {
                                conversionText
                            }
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("Currency Conversion", resultText)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "Copied: $resultText", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(if (compactLevel >= 2) 10.dp else 12.dp),
                        contentPadding = copyBtnPadding,
                        modifier = copyBtnModifier.testTag("btn_copy_currency_result")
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

            // FOREIGN / TARGET CURRENCY ROW (Top Position)
            val isTargetActive = state.activeInputSource == ActiveInputSource.TARGET
            val targetDisplayValue = if (isTargetActive) {
                formatInputAmountForLocale(state.inputAmount.ifEmpty { "0" }, formatLocale)
            } else {
                formatter.format(state.numericTargetAmount)
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val maxAmountWidth = (maxWidth - rowGap) * 0.48f
                var targetRowHeight by remember(minRowHeight) { mutableStateOf(minRowHeight) }
                val baseMaxFont = when (compactLevel) {
                    0 -> 28f
                    1 -> 24f
                    2 -> 20f
                    else -> 18f
                }
                val targetFontSize = when {
                    targetDisplayValue.length > 13 -> (baseMaxFont * 0.56f).sp
                    targetDisplayValue.length > 11 -> (baseMaxFont * 0.65f).sp
                    targetDisplayValue.length > 8 -> (baseMaxFont * 0.75f).sp
                    targetDisplayValue.length > 6 -> (baseMaxFont * 0.86f).sp
                    else -> baseMaxFont.sp
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = minRowHeight),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Target / Foreign Currency Selector Capsule
                    Surface(
                        shape = RoundedCornerShape(boxCornerRadius),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .heightIn(min = targetRowHeight)
                            .clip(RoundedCornerShape(boxCornerRadius))
                            .clickable(onClick = onTargetClick)
                            .testTag("target_currency_selector")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = boxHorizPadding, vertical = boxVertPadding),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = targetCurrency.flag, fontSize = flagFontSize)
                            Spacer(modifier = Modifier.width(if (compactLevel >= 2) 8.dp else 10.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = targetCurrency.code,
                                        style = if (compactLevel >= 2) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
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
                                    text = targetCurrency.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(rowGap))

                    // Target Amount Display Box (Tap to edit, long-press to copy/paste)
                    Box(modifier = Modifier.widthIn(max = maxAmountWidth)) {
                        Surface(
                            shape = RoundedCornerShape(boxCornerRadius),
                            color = if (isTargetActive) {
                                if (state.isAmountHighlighted) {
                                    blendColors(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = if (isTargetActive) {
                                BorderStroke(if (state.isAmountHighlighted) 2.5.dp else 2.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            },
                            modifier = Modifier
                                .heightIn(min = minRowHeight)
                                .onSizeChanged { size ->
                                    val measuredHeight = maxOf(minRowHeight, with(density) { size.height.toDp() })
                                    if (measuredHeight != targetRowHeight) {
                                        targetRowHeight = measuredHeight
                                    }
                                }
                                .clip(RoundedCornerShape(boxCornerRadius))
                                .combinedClickable(
                                    onClick = onTargetAmountClick,
                                    onLongClick = { showTargetAmountMenu = true }
                                )
                                .testTag("to_amount_box")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = boxHorizPadding, vertical = boxVertPadding)
                            ) {
                                AnimatedContent(
                                    targetState = targetDisplayValue,
                                    transitionSpec = {
                                        slideInVertically { it / 2 } togetherWith slideOutVertically { -it / 2 }
                                    },
                                    label = "target_amount_text"
                                ) { text ->
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontSize = targetFontSize,
                                        lineHeight = (targetFontSize.value * 1.12f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isTargetActive) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        textAlign = TextAlign.End,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    if (isTargetActive && state.isAmountHighlighted) {
                                        Text(
                                            text = "Ready to type • ",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else if (!isTargetActive) {
                                        Text(
                                            text = "Tap to edit • ",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.outline,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = targetCurrency.symbol,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isTargetActive) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        AmountContextMenu(
                            expanded = showTargetAmountMenu,
                            onDismiss = { showTargetAmountMenu = false },
                            amountToCopy = targetDisplayValue,
                            clipboardLabel = "${targetCurrency.code} Amount",
                            allowNegative = false,
                            tagPrefix = "target_currency",
                            onPasteAmount = onPasteTargetAmount
                        )
                    }
                }
            }

            // CENTER DIVIDER WITH ROTATING SWAP BUTTON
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
                            rotationState += 180f
                            onSwap()
                        }
                        .testTag("btn_swap_currencies"),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    tonalElevation = 4.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = "Swap Currencies",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .size(swapIconSize)
                                .rotate(animatedRotation)
                        )
                    }
                }
            }

            // BASE CURRENCY ROW (Bottom Position)
            val isBaseActive = state.activeInputSource == ActiveInputSource.BASE
            val baseDisplayValue = if (isBaseActive) {
                formatInputAmountForLocale(state.inputAmount.ifEmpty { "0" }, formatLocale)
            } else {
                formatter.format(state.numericBaseAmount)
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val maxAmountWidth = (maxWidth - rowGap) * 0.48f
                var baseRowHeight by remember(minRowHeight) { mutableStateOf(minRowHeight) }
                val baseMaxFont = when (compactLevel) {
                    0 -> 28f
                    1 -> 24f
                    2 -> 20f
                    else -> 18f
                }
                val baseFontSize = when {
                    baseDisplayValue.length > 13 -> (baseMaxFont * 0.56f).sp
                    baseDisplayValue.length > 11 -> (baseMaxFont * 0.65f).sp
                    baseDisplayValue.length > 8 -> (baseMaxFont * 0.75f).sp
                    baseDisplayValue.length > 6 -> (baseMaxFont * 0.86f).sp
                    else -> baseMaxFont.sp
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = minRowHeight),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Base Currency Selector Capsule
                    Surface(
                        shape = RoundedCornerShape(boxCornerRadius),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .heightIn(min = baseRowHeight)
                            .clip(RoundedCornerShape(boxCornerRadius))
                            .clickable(onClick = onBaseClick)
                            .testTag("base_currency_selector")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = boxHorizPadding, vertical = boxVertPadding),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = baseCurrency.flag, fontSize = flagFontSize)
                            Spacer(modifier = Modifier.width(if (compactLevel >= 2) 8.dp else 10.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = baseCurrency.code,
                                        style = if (compactLevel >= 2) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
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
                                    text = baseCurrency.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(rowGap))

                    // Base Amount Display Box (Tap to edit, long-press to copy/paste)
                    Box(modifier = Modifier.widthIn(max = maxAmountWidth)) {
                        Surface(
                            shape = RoundedCornerShape(boxCornerRadius),
                            color = if (isBaseActive) {
                                if (state.isAmountHighlighted) {
                                    blendColors(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = if (isBaseActive) {
                                BorderStroke(if (state.isAmountHighlighted) 2.5.dp else 2.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            },
                            modifier = Modifier
                                .heightIn(min = minRowHeight)
                                .onSizeChanged { size ->
                                    val measuredHeight = maxOf(minRowHeight, with(density) { size.height.toDp() })
                                    if (measuredHeight != baseRowHeight) {
                                        baseRowHeight = measuredHeight
                                    }
                                }
                                .clip(RoundedCornerShape(boxCornerRadius))
                                .combinedClickable(
                                    onClick = onBaseAmountClick,
                                    onLongClick = { showBaseAmountMenu = true }
                                )
                                .testTag("from_amount_box")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = boxHorizPadding, vertical = boxVertPadding)
                            ) {
                                AnimatedContent(
                                    targetState = baseDisplayValue,
                                    transitionSpec = {
                                        slideInVertically { it / 2 } togetherWith slideOutVertically { -it / 2 }
                                    },
                                    label = "base_amount_text"
                                ) { text ->
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontSize = baseFontSize,
                                        lineHeight = (baseFontSize.value * 1.12f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isBaseActive) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        textAlign = TextAlign.End,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    if (isBaseActive && state.isAmountHighlighted) {
                                        Text(
                                            text = "Ready to type • ",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else if (!isBaseActive) {
                                        Text(
                                            text = "Tap to edit • ",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.outline,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = baseCurrency.symbol,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isBaseActive) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        AmountContextMenu(
                            expanded = showBaseAmountMenu,
                            onDismiss = { showBaseAmountMenu = false },
                            amountToCopy = baseDisplayValue,
                            clipboardLabel = "${baseCurrency.code} Amount",
                            allowNegative = false,
                            tagPrefix = "base_currency",
                            onPasteAmount = onPasteBaseAmount
                        )
                    }
                }
            }

            // OPTIONAL FEE / MARKUP BREAKDOWN
            if (state.feeEnabled) {
                Spacer(modifier = Modifier.height(if (compactLevel >= 2) 5.dp else 8.dp))
                Surface(
                    shape = RoundedCornerShape(if (compactLevel >= 2) 10.dp else 12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (compactLevel >= 2) 10.dp else 12.dp,
                                vertical = if (compactLevel >= 2) 4.dp else 6.dp
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Bank/FX Fee (${state.feePercent}%): -${formatter.format(state.feeAmount)} ${baseCurrency.code}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Net: ${formatter.format(state.recipientGets)} ${targetCurrency.code}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
