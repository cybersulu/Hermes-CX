package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Returns true when the available container dimensions match an unfolded foldable inner screen
 * (e.g., Pixel Fold, Pixel 9 Pro Fold, Galaxy Z Fold) or larger two-pane display, while keeping
 * compact phone portrait, foldable outer cover screens, and short phone landscape in single-pane mode.
 */
fun isFoldableSplitScreen(maxWidth: Dp, maxHeight: Dp): Boolean {
    return maxWidth >= 580.dp && maxHeight >= 420.dp
}

/**
 * Two-pane 50/50 split layout optimized for foldable inner displays with a hinge-safe center gutter.
 * Supports swapping which half displays the Keypad view and which half displays the Compare view.
 */
@Composable
fun FoldableSplitLayout(
    isKeypadOnRight: Boolean,
    keypadPane: @Composable () -> Unit,
    comparePane: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .testTag("foldable_split_layout"),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("foldable_left_pane")
        ) {
            if (isKeypadOnRight) {
                comparePane()
            } else {
                keypadPane()
            }
        }

        // Hinge-safe center gutter (24.dp total) with subtle vertical divider
        Box(
            modifier = Modifier
                .width(24.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            VerticalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 8.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("foldable_right_pane")
        ) {
            if (isKeypadOnRight) {
                keypadPane()
            } else {
                comparePane()
            }
        }
    }
}

/**
 * Sticky top header for the Compare pane in foldable split-screen mode, featuring a contextual
 * summary and an accessible one-tap button to swap left and right halves.
 */
@Composable
fun FoldableCompareHeader(
    title: String,
    subtitle: String,
    isKeypadOnRight: Boolean,
    onSwapSides: () -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    val swapRotation by animateFloatAsState(
        targetValue = if (isKeypadOnRight) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 400f),
        label = "foldable_pane_swap_rotation"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        tonalElevation = 1.dp,
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("${tagPrefix}_foldable_compare_header")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FilledTonalButton(
                onClick = onSwapSides,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("btn_swap_${tagPrefix}_panes")
            ) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = "Swap Keypad and Compare sides",
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(swapRotation)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Swap Sides",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Anchors the selector strip and numeric keypad to the bottom of the Keypad pane while dynamically
 * adapting button height (between 48.dp and 68.dp) to fit landscape foldable inner screens cleanly.
 */
@Composable
fun ColumnScope.AdaptiveBottomKeypadSection(
    hasStrip: Boolean,
    stripContent: @Composable () -> Unit,
    onKeyPress: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .weight(1f),
        contentAlignment = Alignment.BottomCenter
    ) {
        val stripAllowance = if (hasStrip) 48.dp else 0.dp
        val availableForKeypad = (maxHeight - stripAllowance).coerceAtLeast(0.dp)
        val rowSpacing = when {
            availableForKeypad >= 302.dp -> 10.dp
            availableForKeypad >= 240.dp -> 8.dp
            else -> 6.dp
        }
        val minKeypadHeight = 48.dp * 4 + rowSpacing * 3
        val needsScroll = maxHeight < (minKeypadHeight + stripAllowance)
        val buttonHeight = if (needsScroll) {
            48.dp
        } else {
            ((availableForKeypad - rowSpacing * 3) / 4f).coerceIn(48.dp, 68.dp)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (needsScroll) Modifier.verticalScroll(rememberScrollState())
                    else Modifier
                ),
            verticalArrangement = Arrangement.Bottom
        ) {
            if (hasStrip) {
                stripContent()
                Spacer(modifier = Modifier.height(6.dp))
            }
            KeypadView(
                onKeyPress = onKeyPress,
                buttonHeight = buttonHeight,
                spacing = rowSpacing,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
