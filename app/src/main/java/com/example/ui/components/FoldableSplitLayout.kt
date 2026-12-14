package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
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
 * Returns true when a compact phone is rotated to landscape (wide but too short for foldable split).
 */
fun isCompactLandscapeScreen(maxWidth: Dp, maxHeight: Dp): Boolean {
    return !isFoldableSplitScreen(maxWidth, maxHeight) && maxWidth >= 480.dp && maxHeight < 420.dp
}

/**
 * Computes a vertical density tier (0 = spacious, 1 = medium-compact, 2 = small-screen compact,
 * 3 = ultra-short / multi-window compact) so top cards and tabs always leave generous room
 * for the full 4-row numeric keypad on smaller screens.
 */
fun computeCompactLevel(
    maxHeight: Dp,
    isSplitScreen: Boolean,
    hasExtraBanner: Boolean = false
): Int {
    if (!isSplitScreen && maxHeight < 420.dp) return 3
    val extraAllowance = if (hasExtraBanner) 36.dp else 0.dp
    val spaciousThreshold = (if (isSplitScreen) 660.dp else 730.dp) + extraAllowance
    val mediumThreshold = (if (isSplitScreen) 535.dp else 600.dp) + extraAllowance
    val ultraCompactThreshold = (if (isSplitScreen) 455.dp else 500.dp) + extraAllowance
    return when {
        maxHeight >= spaciousThreshold -> 0
        maxHeight >= mediumThreshold -> 1
        maxHeight >= ultraCompactThreshold -> 2
        else -> 3
    }
}

/**
 * Computes the maximum vertical budget for the top conversion card when the Keypad is active,
 * guaranteeing that all 4 keypad rows always retain a comfortable, usable button height
 * even on small displays, with extra banners active, or under large accessibility font scales.
 */
fun computeMaxConversionCardHeight(
    maxHeight: Dp,
    isSplitScreen: Boolean,
    hasStrip: Boolean,
    tabBarHeight: Dp = 0.dp
): Dp {
    val minUsableKeyHeight = (maxHeight * 0.078f).coerceIn(30.dp, 48.dp)
    val minKeypadHeight = minUsableKeyHeight * 4 + 14.dp
    val stripAllowance = if (hasStrip) 46.dp else 0.dp
    val chromeAllowance = (if (isSplitScreen) 22.dp else 24.dp) + tabBarHeight
    val reservedBottom = minKeypadHeight + stripAllowance + chromeAllowance
    return (maxHeight - reservedBottom).coerceAtLeast(136.dp)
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
 * Anchors the selector strip and numeric keypad to the bottom of the available space, using
 * SubcomposeLayout to measure the exact pixel height left for the keypad and scaling BOTH
 * the keypad's height and width proportionally so all 4 keypad rows are always 100% visible.
 */
@Composable
fun ColumnScope.AdaptiveBottomKeypadSection(
    hasStrip: Boolean,
    stripContent: @Composable () -> Unit,
    onKeyPress: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    SubcomposeLayout(
        modifier = modifier
            .fillMaxWidth()
            .weight(1f)
    ) { constraints ->
        val maxW = constraints.maxWidth
        val maxH = constraints.maxHeight

        val stripPlaceable = if (hasStrip && maxH > 0) {
            subcompose("strip") {
                Box(modifier = Modifier.fillMaxWidth()) {
                    stripContent()
                }
            }.firstOrNull()?.measure(
                Constraints(
                    minWidth = 0,
                    maxWidth = maxW,
                    minHeight = 0,
                    maxHeight = maxH
                )
            )
        } else {
            null
        }

        val stripHeightPx = stripPlaceable?.height ?: 0
        val stripGapPx = if (stripPlaceable != null) {
            val remainingAfterStrip = (maxH - stripHeightPx).coerceAtLeast(0)
            (if (remainingAfterStrip < 220.dp.roundToPx()) 4.dp else 6.dp)
                .roundToPx()
                .coerceAtMost(remainingAfterStrip)
        } else {
            0
        }

        val availKeypadHeightPx = (maxH - stripHeightPx - stripGapPx).coerceAtLeast(0)
        val availKeypadHeightDp = availKeypadHeightPx.toDp()
        val availKeypadWidthDp = maxW.toDp()

        val rowSpacing = when {
            availKeypadHeightDp >= 302.dp -> 10.dp
            availKeypadHeightDp >= 236.dp -> 8.dp
            availKeypadHeightDp >= 176.dp -> 6.dp
            availKeypadHeightDp >= 136.dp -> 4.dp
            else -> 3.dp
        }
        val rowSpacingPx = rowSpacing.roundToPx()

        // Also cap button height relative to narrow widths so keys never become tall skinny towers
        val approxColWidthDp = ((availKeypadWidthDp - 16.dp) / 3f).coerceAtLeast(32.dp)
        val maxHeightFromWidthPx = (approxColWidthDp * 1.05f).coerceIn(36.dp, 68.dp).roundToPx()
        val maxButtonHeightPx = minOf(68.dp.roundToPx(), maxHeightFromWidthPx)

        val safeAvailHeightPx = (availKeypadHeightPx - 2).coerceAtLeast(0)
        val buttonHeightPx = if (safeAvailHeightPx > rowSpacingPx * 3) {
            ((safeAvailHeightPx - rowSpacingPx * 3) / 4)
                .coerceAtLeast(1)
                .coerceAtMost(maxButtonHeightPx)
        } else {
            (safeAvailHeightPx / 4).coerceAtLeast(1)
        }
        val effectiveRowSpacingPx = if (safeAvailHeightPx >= buttonHeightPx * 4 + rowSpacingPx * 3) {
            rowSpacingPx
        } else {
            ((safeAvailHeightPx - buttonHeightPx * 4) / 3).coerceAtLeast(0)
        }

        val buttonHeightDp = buttonHeightPx.toDp()
        val effectiveRowSpacingDp = effectiveRowSpacingPx.toDp()

        val colSpacing = when {
            buttonHeightDp >= 60.dp && availKeypadWidthDp >= 320.dp -> 10.dp
            buttonHeightDp >= 46.dp && availKeypadWidthDp >= 260.dp -> 8.dp
            availKeypadWidthDp >= 210.dp -> 6.dp
            else -> 4.dp
        }
        val horizontalPad = if (availKeypadWidthDp < 300.dp) 0.dp else 4.dp

        // Scale keypad width proportionally with buttonHeight to maintain ergonomic key aspect ratio
        val targetMaxButtonWidth = (buttonHeightDp * 1.82f).coerceAtLeast(56.dp)
        val targetKeypadWidthPx = (targetMaxButtonWidth * 3 + colSpacing * 2 + horizontalPad * 2).roundToPx()
        val keypadWidthPx = minOf(maxW, targetKeypadWidthPx).coerceAtLeast(0)

        val keypadPlaceable = subcompose("keypad") {
            KeypadView(
                onKeyPress = onKeyPress,
                buttonHeight = buttonHeightDp,
                spacing = effectiveRowSpacingDp,
                columnSpacing = colSpacing,
                horizontalPadding = horizontalPad,
                modifier = Modifier.fillMaxWidth()
            )
        }.firstOrNull()?.measure(
            Constraints(
                minWidth = keypadWidthPx,
                maxWidth = keypadWidthPx,
                minHeight = 0,
                maxHeight = availKeypadHeightPx.coerceAtLeast(0)
            )
        )

        val keypadActualHeight = keypadPlaceable?.height ?: 0
        val totalContentHeight = (stripHeightPx + stripGapPx + keypadActualHeight).coerceAtMost(maxH)
        val startY = (maxH - totalContentHeight).coerceAtLeast(0)

        layout(maxW, maxH) {
            var currentY = startY
            if (stripPlaceable != null) {
                val stripX = ((maxW - stripPlaceable.width) / 2).coerceAtLeast(0)
                stripPlaceable.placeRelative(stripX, currentY)
                currentY += stripHeightPx + stripGapPx
            }
            if (keypadPlaceable != null) {
                val keypadX = ((maxW - keypadPlaceable.width) / 2).coerceAtLeast(0)
                keypadPlaceable.placeRelative(keypadX, currentY)
            }
        }
    }
}
