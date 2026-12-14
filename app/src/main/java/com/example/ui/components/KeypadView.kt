package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DecimalFormatSymbols

private val KEYPAD_KEYS = listOf(
    "1", "2", "3",
    "4", "5", "6",
    "7", "8", "9",
    "0", ".", "DEL"
)

private const val KEYPAD_COLUMNS = 3
private const val KEYPAD_ROWS = 4

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KeypadView(
    onKeyPress: (String) -> Unit,
    modifier: Modifier = Modifier,
    buttonHeight: Dp = 58.dp,
    buttonWidth: Dp? = null,
    spacing: Dp = 8.dp,
    columnSpacing: Dp = spacing,
    horizontalPadding: Dp = 4.dp
) {
    val formatLocale = rememberDeviceFormatLocale()
    val decimalSymbol = remember(formatLocale) {
        DecimalFormatSymbols.getInstance(formatLocale).decimalSeparator.toString()
    }

    Layout(
        modifier = modifier
            .fillMaxWidth()
            .testTag("keypad_view"),
        content = {
            for (key in KEYPAD_KEYS) {
                KeypadButton(
                    key = key,
                    displayLabel = if (key == ".") decimalSymbol else key,
                    buttonHeight = buttonHeight,
                    onClick = { onKeyPress(key) },
                    onLongClick = if (key == "DEL") {
                        { onKeyPress("C") }
                    } else null
                )
            }
        }
    ) { measurables, constraints ->
        val horizPadPx = horizontalPadding.roundToPx().coerceAtLeast(0)
        val colGapPx = columnSpacing.roundToPx().coerceAtLeast(0)
        val rowGapPx = spacing.roundToPx().coerceAtLeast(0)

        val maxInnerWidthPx = (constraints.maxWidth - horizPadPx * 2 - colGapPx * (KEYPAD_COLUMNS - 1))
            .coerceAtLeast(KEYPAD_COLUMNS)
        val maxAllowedButtonWidthPx = (maxInnerWidthPx / KEYPAD_COLUMNS).coerceAtLeast(1)
        val exactButtonWidthPx = if (buttonWidth != null) {
            buttonWidth.roundToPx().coerceIn(1, maxAllowedButtonWidthPx)
        } else {
            maxAllowedButtonWidthPx
        }

        val desiredButtonHeightPx = buttonHeight.roundToPx().coerceAtLeast(1)
        val exactButtonHeightPx: Int
        val exactRowGapPx: Int

        if (constraints.hasBoundedHeight) {
            val totalDesiredHeightPx = desiredButtonHeightPx * KEYPAD_ROWS + rowGapPx * (KEYPAD_ROWS - 1)
            if (totalDesiredHeightPx <= constraints.maxHeight) {
                exactButtonHeightPx = desiredButtonHeightPx
                exactRowGapPx = rowGapPx
            } else if (constraints.maxHeight > rowGapPx * (KEYPAD_ROWS - 1) + KEYPAD_ROWS) {
                exactButtonHeightPx = ((constraints.maxHeight - rowGapPx * (KEYPAD_ROWS - 1)) / KEYPAD_ROWS)
                    .coerceAtLeast(1)
                exactRowGapPx = rowGapPx
            } else {
                exactButtonHeightPx = (constraints.maxHeight / KEYPAD_ROWS).coerceAtLeast(1)
                exactRowGapPx = ((constraints.maxHeight - exactButtonHeightPx * KEYPAD_ROWS)
                    .coerceAtLeast(0)) / (KEYPAD_ROWS - 1)
            }
        } else {
            exactButtonHeightPx = desiredButtonHeightPx
            exactRowGapPx = rowGapPx
        }

        val fixedButtonConstraints = Constraints.fixed(exactButtonWidthPx, exactButtonHeightPx)
        val placeables = measurables.map { it.measure(fixedButtonConstraints) }

        val gridInnerWidthPx = exactButtonWidthPx * KEYPAD_COLUMNS + colGapPx * (KEYPAD_COLUMNS - 1)
        val gridTotalWidthPx = gridInnerWidthPx + horizPadPx * 2
        val gridTotalHeightPx = exactButtonHeightPx * KEYPAD_ROWS + exactRowGapPx * (KEYPAD_ROWS - 1)

        val layoutWidth = constraints.constrainWidth(maxOf(constraints.minWidth, gridTotalWidthPx))
        val layoutHeight = constraints.constrainHeight(maxOf(constraints.minHeight, gridTotalHeightPx))

        val startX = ((layoutWidth - gridInnerWidthPx) / 2).coerceAtLeast(0)
        val startY = ((layoutHeight - gridTotalHeightPx) / 2).coerceAtLeast(0)

        layout(layoutWidth, layoutHeight) {
            placeables.forEachIndexed { index, placeable ->
                val row = index / KEYPAD_COLUMNS
                val col = index % KEYPAD_COLUMNS
                val x = startX + col * (exactButtonWidthPx + colGapPx)
                val y = startY + row * (exactButtonHeightPx + exactRowGapPx)
                placeable.placeRelative(x, y)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeypadButton(
    key: String,
    displayLabel: String,
    buttonHeight: Dp,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val testTagStr = if (key == "DEL") "keypad_del" else "keypad_$key"
    val cornerRadius = (buttonHeight * 0.27f).coerceIn(10.dp, 18.dp)
    val cornerShape = RoundedCornerShape(cornerRadius)

    val digitFontSize = when {
        buttonHeight >= 56.dp -> 24.sp
        buttonHeight >= 48.dp -> 22.sp
        buttonHeight >= 40.dp -> 19.sp
        buttonHeight >= 32.dp -> 16.sp
        else -> 14.sp
    }
    val iconSize = when {
        buttonHeight >= 56.dp -> 26.dp
        buttonHeight >= 48.dp -> 24.dp
        buttonHeight >= 40.dp -> 20.dp
        else -> 17.dp
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clip(cornerShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag(testTagStr),
        shape = cornerShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant
        ),
        shadowElevation = 2.dp,
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (key == "DEL") {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Backspace",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(iconSize)
                )
            } else {
                Text(
                    text = displayLabel,
                    fontSize = digitFontSize,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
