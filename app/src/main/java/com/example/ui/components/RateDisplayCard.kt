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
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    onSyncRates: () -> Unit = {},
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

    val decimalPattern = when (state.decimalPlaces) {
        3 -> "#,##0.000"
        4 -> "#,##0.0000"
        else -> "#,##0.00"
    }
    val formatter = DecimalFormat(decimalPattern, DecimalFormatSymbols(Locale.US))
    val rateFormatter = DecimalFormat("#,##0.0000", DecimalFormatSymbols(Locale.US))
    val timeFormatter = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
    val formattedLastUpdate = remember(state.lastUpdatedMillis) {
        timeFormatter.format(Date(state.lastUpdatedMillis))
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rate_display_card"),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // RATE FORMULA BANNER WITH RIGHT-ALIGNED COPY BUTTON
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("current_exchange_rate_container")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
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
                            Text(
                                text = if (state.isOffline) "Offline • Updated $formattedLastUpdate" else "Updated $formattedLastUpdate",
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
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("btn_copy_currency_result")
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

            Spacer(modifier = Modifier.height(14.dp))

            // FOREIGN / TARGET CURRENCY ROW (Top Position)
            val isTargetActive = state.activeInputSource == ActiveInputSource.TARGET
            val targetDisplayValue = if (isTargetActive) {
                state.inputAmount.ifEmpty { "0" }
            } else {
                formatter.format(state.numericTargetAmount)
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val rowGap = 12.dp
                val maxAmountWidth = (maxWidth - rowGap) * 0.48f
                var targetRowHeight by remember { mutableStateOf(72.dp) }
                val targetFontSize = when {
                    targetDisplayValue.length > 11 -> 18.sp
                    targetDisplayValue.length > 8 -> 21.sp
                    targetDisplayValue.length > 6 -> 24.sp
                    else -> 28.sp
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Target / Foreign Currency Selector Capsule
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .heightIn(min = targetRowHeight)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onTargetClick)
                            .testTag("target_currency_selector")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = targetCurrency.flag, fontSize = 28.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = targetCurrency.code,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.outline,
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
                            shape = RoundedCornerShape(18.dp),
                            color = if (isTargetActive) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (state.isAmountHighlighted) 0.85f else 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            },
                            border = if (isTargetActive) {
                                BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            },
                            modifier = Modifier
                                .heightIn(min = 72.dp)
                                .onSizeChanged { size ->
                                    val measuredHeight = maxOf(72.dp, with(density) { size.height.toDp() })
                                    if (measuredHeight != targetRowHeight) {
                                        targetRowHeight = measuredHeight
                                    }
                                }
                                .clip(RoundedCornerShape(18.dp))
                                .combinedClickable(
                                    onClick = onTargetAmountClick,
                                    onLongClick = { showTargetAmountMenu = true }
                                )
                                .testTag("to_amount_box")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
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
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .size(48.dp)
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
                                .size(26.dp)
                                .rotate(animatedRotation)
                        )
                    }
                }
            }

            // BASE CURRENCY ROW (Bottom Position)
            val isBaseActive = state.activeInputSource == ActiveInputSource.BASE
            val baseDisplayValue = if (isBaseActive) {
                state.inputAmount.ifEmpty { "0" }
            } else {
                formatter.format(state.numericBaseAmount)
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val rowGap = 12.dp
                val maxAmountWidth = (maxWidth - rowGap) * 0.48f
                var baseRowHeight by remember { mutableStateOf(72.dp) }
                val baseFontSize = when {
                    baseDisplayValue.length > 11 -> 18.sp
                    baseDisplayValue.length > 8 -> 21.sp
                    baseDisplayValue.length > 6 -> 24.sp
                    else -> 28.sp
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Base Currency Selector Capsule
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .heightIn(min = baseRowHeight)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onBaseClick)
                            .testTag("base_currency_selector")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = baseCurrency.flag, fontSize = 28.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = baseCurrency.code,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.outline,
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
                            shape = RoundedCornerShape(18.dp),
                            color = if (isBaseActive) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (state.isAmountHighlighted) 0.85f else 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            },
                            border = if (isBaseActive) {
                                BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            },
                            modifier = Modifier
                                .heightIn(min = 72.dp)
                                .onSizeChanged { size ->
                                    val measuredHeight = maxOf(72.dp, with(density) { size.height.toDp() })
                                    if (measuredHeight != baseRowHeight) {
                                        baseRowHeight = measuredHeight
                                    }
                                }
                                .clip(RoundedCornerShape(18.dp))
                                .combinedClickable(
                                    onClick = onBaseAmountClick,
                                    onLongClick = { showBaseAmountMenu = true }
                                )
                                .testTag("from_amount_box")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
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
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Bank/FX Fee (${state.feePercent}%): -${formatter.format(state.feeAmount)} ${baseCurrency.code}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Net: ${formatter.format(state.recipientGets)} ${targetCurrency.code}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }
}
