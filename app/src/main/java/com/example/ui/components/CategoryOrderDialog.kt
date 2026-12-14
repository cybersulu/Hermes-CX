package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.model.UnitCatalog
import com.example.data.model.UnitCategory
import kotlinx.coroutines.isActive

@Composable
fun CategoryOrderDialog(
    currentOrder: List<UnitCategory>,
    selectedCategory: UnitCategory,
    iconForCategory: (UnitCategory) -> ImageVector,
    onDismiss: () -> Unit,
    onSaveOrder: (List<UnitCategory>) -> Unit
) {
    val draftOrder = remember(currentOrder) {
        mutableStateListOf<UnitCategory>().apply { addAll(currentOrder) }
    }
    val listState = rememberLazyListState()
    val density = LocalDensity.current

    var draggedCategory by remember { mutableStateOf<UnitCategory?>(null) }
    var currentPointerY by remember { mutableFloatStateOf(0f) }
    var pointerOffsetInItem by remember { mutableFloatStateOf(0f) }
    var draggedItemHeightPx by remember { mutableFloatStateOf(0f) }

    fun swapKeepingScrollAnchor(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        if (fromIndex !in draftOrder.indices || toIndex !in draftOrder.indices) return
        val firstIndex = listState.firstVisibleItemIndex
        val firstOffset = listState.firstVisibleItemScrollOffset
        val moved = draftOrder.removeAt(fromIndex)
        draftOrder.add(toIndex, moved)
        if (fromIndex == firstIndex || toIndex == firstIndex) {
            listState.requestScrollToItem(firstIndex, firstOffset)
        }
    }

    fun checkAndPerformSwap() {
        val active = draggedCategory ?: return
        val currentIdx = draftOrder.indexOf(active)
        if (currentIdx == -1) return

        val desiredCenterY = (currentPointerY - pointerOffsetInItem) + (draggedItemHeightPx / 2f)
        val visibleItems = listState.layoutInfo.visibleItemsInfo

        if (currentIdx < draftOrder.lastIndex) {
            val nextItem = visibleItems.firstOrNull { it.index == currentIdx + 1 }
            if (nextItem != null && desiredCenterY > nextItem.offset + (nextItem.size / 2f)) {
                swapKeepingScrollAnchor(currentIdx, currentIdx + 1)
                return
            }
        }
        if (currentIdx > 0) {
            val prevItem = visibleItems.firstOrNull { it.index == currentIdx - 1 }
            if (prevItem != null && desiredCenterY < prevItem.offset + (prevItem.size / 2f)) {
                swapKeepingScrollAnchor(currentIdx, currentIdx - 1)
                return
            }
        }
    }

    // Smooth edge auto-scroll while dragging near top or bottom of viewport
    LaunchedEffect(draggedCategory) {
        if (draggedCategory == null) return@LaunchedEffect
        val edgeZonePx = with(density) { 64.dp.toPx() }
        val maxSpeedPxPerFrame = with(density) { 8.dp.toPx() }

        while (isActive && draggedCategory != null) {
            val layoutInfo = listState.layoutInfo
            val viewportStart = layoutInfo.viewportStartOffset.toFloat()
            val viewportEnd = layoutInfo.viewportEndOffset.toFloat()
            val rawTop = currentPointerY - pointerOffsetInItem
            val rawBottom = rawTop + draggedItemHeightPx

            val scrollDelta = when {
                rawTop < viewportStart + edgeZonePx && listState.canScrollBackward -> {
                    val ratio = ((viewportStart + edgeZonePx - rawTop) / edgeZonePx).coerceIn(0f, 1f)
                    -maxSpeedPxPerFrame * ratio
                }
                rawBottom > viewportEnd - edgeZonePx && listState.canScrollForward -> {
                    val ratio = ((rawBottom - (viewportEnd - edgeZonePx)) / edgeZonePx).coerceIn(0f, 1f)
                    maxSpeedPxPerFrame * ratio
                }
                else -> 0f
            }

            if (scrollDelta != 0f) {
                listState.scrollBy(scrollDelta)
                checkAndPerformSwap()
            }
            withFrameNanos { }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        tonalElevation = 0.dp,
        modifier = Modifier.testTag("category_order_dialog"),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Reorder Categories",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )
                TextButton(
                    onClick = {
                        draggedCategory = null
                        draftOrder.clear()
                        draftOrder.addAll(UnitCatalog.allCategories)
                    },
                    modifier = Modifier.testTag("btn_reset_category_order")
                ) {
                    Text("Reset")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Drag handles or tap the arrows to arrange the category strip order:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val handleWidthPx = with(density) { 56.dp.toPx() }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial
                                )
                                // Only hijack drag gestures starting on the left drag handle column;
                                // touches anywhere else fall through cleanly for native list scrolling and arrow taps.
                                if (down.position.x > handleWidthPx) return@awaitEachGesture

                                val hitItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                    down.position.y >= info.offset && down.position.y <= info.offset + info.size
                                } ?: return@awaitEachGesture

                                val category = draftOrder.getOrNull(hitItem.index) ?: return@awaitEachGesture

                                down.consume()
                                draggedCategory = category
                                pointerOffsetInItem = down.position.y - hitItem.offset
                                draggedItemHeightPx = hitItem.size.toFloat()
                                currentPointerY = down.position.y

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                        if (change == null || !change.pressed) {
                                            change?.consume()
                                            break
                                        }
                                        change.consume()
                                        currentPointerY = change.position.y
                                        checkAndPerformSwap()
                                    }
                                } finally {
                                    draggedCategory = null
                                }
                            }
                        }
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("category_order_list"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(
                            items = draftOrder,
                            key = { _, category -> category.id }
                        ) { index, category ->
                            val isDragging = draggedCategory == category
                            val isSelected = category == selectedCategory

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = when {
                                    isDragging || isSelected -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = if (isDragging || isSelected) 1.5.dp else 1.dp,
                                    color = if (isDragging || isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                shadowElevation = if (isDragging) 6.dp else 0.dp,
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(if (isDragging) 1f else 0f)
                                    .graphicsLayer {
                                        if (isDragging) {
                                            val layoutInfo = listState.layoutInfo
                                            val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == category.id }
                                            if (itemInfo != null) {
                                                val viewportStart = layoutInfo.viewportStartOffset.toFloat()
                                                val viewportEnd = layoutInfo.viewportEndOffset.toFloat()
                                                val desiredTop = (currentPointerY - pointerOffsetInItem).coerceIn(
                                                    viewportStart,
                                                    (viewportEnd - itemInfo.size).coerceAtLeast(viewportStart)
                                                )
                                                translationY = desiredTop - itemInfo.offset
                                            }
                                            scaleX = 1.02f
                                            scaleY = 1.02f
                                        }
                                    }
                                    .testTag("reorder_item_${category.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Drag handle (48dp touch area handled by parent stationary viewport pointerInput)
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("drag_handle_${category.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DragHandle,
                                            contentDescription = "Drag to reorder ${category.displayName}",
                                            tint = if (isDragging) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    Icon(
                                        imageVector = iconForCategory(category),
                                        contentDescription = null,
                                        tint = if (isDragging || isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Text(
                                        text = category.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isDragging || isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isDragging || isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )

                                    IconButton(
                                        onClick = {
                                            val idx = draftOrder.indexOf(category)
                                            if (idx > 0) {
                                                swapKeepingScrollAnchor(idx, idx - 1)
                                            }
                                        },
                                        enabled = index > 0,
                                        modifier = Modifier.testTag("move_up_${category.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowUp,
                                            contentDescription = "Move ${category.displayName} up",
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            val idx = draftOrder.indexOf(category)
                                            if (idx in 0 until draftOrder.lastIndex) {
                                                swapKeepingScrollAnchor(idx, idx + 1)
                                            }
                                        },
                                        enabled = index < draftOrder.lastIndex,
                                        modifier = Modifier.testTag("move_down_${category.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Move ${category.displayName} down",
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveOrder(draftOrder.toList()) },
                modifier = Modifier.testTag("btn_save_category_order")
            ) {
                Text("Save Order")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("btn_cancel_category_order")
            ) {
                Text("Cancel")
            }
        }
    )
}
