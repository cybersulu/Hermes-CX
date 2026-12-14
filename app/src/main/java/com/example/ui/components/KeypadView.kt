package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KeypadView(
    onKeyPress: (String) -> Unit,
    modifier: Modifier = Modifier,
    buttonHeight: Dp = 68.dp,
    spacing: Dp = 10.dp,
    columnSpacing: Dp = spacing,
    horizontalPadding: Dp = 4.dp
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("0", ".", "DEL")
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .testTag("keypad_view"),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        for (row in rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(columnSpacing)
            ) {
                for (key in row) {
                    KeypadButton(
                        label = key,
                        buttonHeight = buttonHeight,
                        modifier = Modifier.weight(1f),
                        onClick = { onKeyPress(key) },
                        onLongClick = if (key == "DEL") {
                            { onKeyPress("C") }
                        } else null
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeypadButton(
    label: String,
    buttonHeight: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val isAction = label == "." || label == "DEL"
    val testTagStr = if (label == "DEL") "keypad_del" else "keypad_$label"
    val cornerRadius = (buttonHeight * 0.27f).coerceIn(10.dp, 18.dp)
    val cornerShape = RoundedCornerShape(cornerRadius)

    val digitFontSize = when {
        buttonHeight >= 60.dp -> 25.sp
        buttonHeight >= 50.dp -> 22.sp
        buttonHeight >= 40.dp -> 19.sp
        buttonHeight >= 32.dp -> 16.sp
        else -> 14.sp
    }
    val iconSize = when {
        buttonHeight >= 60.dp -> 28.dp
        buttonHeight >= 50.dp -> 24.dp
        buttonHeight >= 40.dp -> 20.dp
        else -> 17.dp
    }

    Surface(
        modifier = modifier
            .height(buttonHeight)
            .clip(cornerShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag(testTagStr),
        shape = cornerShape,
        color = if (isAction) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            if (isAction) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
        ),
        shadowElevation = if (isAction) 0.dp else 1.5.dp,
        tonalElevation = if (isAction) 0.dp else 2.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (label == "DEL") {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Backspace",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(iconSize)
                )
            } else {
                Text(
                    text = label,
                    fontSize = digitFontSize,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
