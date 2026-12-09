package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.model.BlendModeType
import com.example.model.VectorElement
import com.example.viewmodel.StudioUiState

@Composable
fun PixelLabLayersDrawer(
    uiState: StudioUiState,
    onDismiss: () -> Unit,
    onSelectLayer: (String) -> Unit,
    onMoveLayer: (String, Boolean) -> Unit,
    onToggleVisibility: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onToggleClipMask: (String) -> Unit,
    onRenameLayer: (String, String) -> Unit,
    onDuplicateLayer: (String) -> Unit,
    onDeleteLayer: (String) -> Unit,
    onSelectAll: () -> Unit,
    onToggleMultiSelect: () -> Unit,
    onMergeLayers: () -> Unit,
    onEnterShapeBuilder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reversedLayers = remember(uiState.document.elements) {
        uiState.document.elements.asReversed()
    }
    val latestReversedLayers by rememberUpdatedState(reversedLayers)
    val latestOnMoveLayer by rememberUpdatedState(onMoveLayer)
    var renameTarget by remember { mutableStateOf<VectorElement?>(null) }
    var draggingLayerId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var lastDragEndedAtMs by remember { mutableLongStateOf(0L) }
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val itemSpacingPx = remember(density) { with(density) { 8.dp.toPx() } }
    val defaultItemHeightPx = remember(density) { with(density) { 82.dp.toPx() } }
    val gridBorderColor = Color.White.copy(alpha = 0.42f)

    LaunchedEffect(uiState.layersDrawerOpen) {
        if (!uiState.layersDrawerOpen) {
            draggingLayerId = null
            dragOffsetY = 0f
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Click outside on right active-canvas side to dismiss
        AnimatedVisibility(
            visible = uiState.layersDrawerOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        // Top-Left Layers Overlay with 30% Black Transparent Background
        AnimatedVisibility(
            visible = uiState.layersDrawerOpen,
            enter = slideInHorizontally { -it },
            exit = slideOutHorizontally { -it },
            modifier = Modifier.align(Alignment.TopStart)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.74f)
                    .widthIn(max = 310.dp)
                    .testTag("layers_drawer_panel"),
                shape = RoundedCornerShape(0.dp),
                color = Color.Black.copy(alpha = 0.30f),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "Layers",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                "${reversedLayers.size} layers • Hold & drag up/down",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.80f)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (reversedLayers.isNotEmpty()) {
                                TextButton(onClick = onSelectAll) {
                                    Text("Select All", color = Color.White)
                                }
                            }
                            IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Close layers drawer", tint = Color.White)
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.32f))

                    if (reversedLayers.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No layers yet.\nTap + or Shapes below to add.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(reversedLayers, key = { it.id }) { el ->
                                val selected = el.id in uiState.selectedIds
                                val isDragging = draggingLayerId == el.id
                                val metaTags = buildList {
                                    if (el.clipToPrevious) add("CLIP MASK")
                                    if (el.style.blendMode != BlendModeType.NORMAL) add(el.style.blendMode.label.uppercase())
                                }.joinToString(" • ")

                                Surface(
                                    onClick = {
                                        if (draggingLayerId == null &&
                                            System.currentTimeMillis() - lastDragEndedAtMs > 250L
                                        ) {
                                            onSelectLayer(el.id)
                                        }
                                    },
                                    shape = RoundedCornerShape(0.dp),
                                    color = when {
                                        isDragging -> Color.Black.copy(alpha = 0.78f)
                                        selected -> Color.Black.copy(alpha = 0.56f)
                                        else -> Color.Black.copy(alpha = 0.42f)
                                    },
                                    border = BorderStroke(
                                        width = when {
                                            isDragging -> 2.dp
                                            selected -> 1.5.dp
                                            else -> 1.dp
                                        },
                                        color = if (isDragging || selected) Color(0xFF4285F4) else Color.White.copy(alpha = 0.40f)
                                    ),
                                    shadowElevation = if (isDragging) 8.dp else 0.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .zIndex(if (isDragging) 10f else 0f)
                                        .graphicsLayer {
                                            translationY = if (isDragging) dragOffsetY else 0f
                                            scaleX = if (isDragging) 1.03f else 1f
                                            scaleY = if (isDragging) 1.03f else 1f
                                        }
                                        .pointerInput(el.id) {
                                            var expectedIndex = -1
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    val idx = latestReversedLayers.indexOfFirst { it.id == el.id }
                                                    if (idx >= 0) {
                                                        expectedIndex = idx
                                                        draggingLayerId = el.id
                                                        dragOffsetY = 0f
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    }
                                                },
                                                onDrag = { change, dragAmount ->
                                                    if (draggingLayerId != el.id || expectedIndex < 0) return@detectDragGesturesAfterLongPress
                                                    change.consume()
                                                    dragOffsetY += dragAmount.y

                                                    val visibleItems = listState.layoutInfo.visibleItemsInfo
                                                    val currentInfo = visibleItems.find { it.key == el.id }
                                                    val currentHeight = currentInfo?.size?.toFloat() ?: defaultItemHeightPx

                                                    if (dragOffsetY < 0f && expectedIndex > 0) {
                                                        val prevHeight = visibleItems
                                                            .find { it.index == expectedIndex - 1 }
                                                            ?.size
                                                            ?.toFloat()
                                                            ?: currentHeight
                                                        val stepPx = prevHeight + itemSpacingPx
                                                        if (dragOffsetY <= -stepPx * 0.5f) {
                                                            latestOnMoveLayer(el.id, true)
                                                            expectedIndex--
                                                            dragOffsetY += stepPx
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                    } else if (dragOffsetY > 0f && expectedIndex < latestReversedLayers.lastIndex) {
                                                        val nextHeight = visibleItems
                                                            .find { it.index == expectedIndex + 1 }
                                                            ?.size
                                                            ?.toFloat()
                                                            ?: currentHeight
                                                        val stepPx = nextHeight + itemSpacingPx
                                                        if (dragOffsetY >= stepPx * 0.5f) {
                                                            latestOnMoveLayer(el.id, false)
                                                            expectedIndex++
                                                            dragOffsetY -= stepPx
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                    }
                                                },
                                                onDragEnd = {
                                                    if (draggingLayerId == el.id) {
                                                        lastDragEndedAtMs = System.currentTimeMillis()
                                                        draggingLayerId = null
                                                        dragOffsetY = 0f
                                                    }
                                                    expectedIndex = -1
                                                },
                                                onDragCancel = {
                                                    if (draggingLayerId == el.id) {
                                                        lastDragEndedAtMs = System.currentTimeMillis()
                                                        draggingLayerId = null
                                                        dragOffsetY = 0f
                                                    }
                                                    expectedIndex = -1
                                                }
                                            )
                                        }
                                        .testTag("layer_item_${el.id}")
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // 6-dot drag handle on left (2x3 dots icon)
                                            Icon(
                                                imageVector = Icons.Default.DragIndicator,
                                                contentDescription = "Hold and drag to reorder layer",
                                                tint = if (isDragging) Color(0xFF60A5FA) else Color.White.copy(alpha = 0.9f),
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = el.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (metaTags.isNotEmpty()) {
                                                    Text(
                                                        text = metaTags,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color(0xFF93C5FD)
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(6.dp))

                                            // Right 2x2 Bordered Table Grid: Lock | Edit / Hide | Delete
                                            Column(
                                                modifier = Modifier
                                                    .width(72.dp)
                                                    .border(1.dp, gridBorderColor, RoundedCornerShape(0.dp))
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(34.dp)
                                                ) {
                                                    LayerGridCellButton(
                                                        icon = if (el.locked) Icons.Default.Lock else Icons.Default.LockOpen,
                                                        contentDescription = "Lock layer",
                                                        active = el.locked,
                                                        onClick = { onToggleLock(el.id) },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    VerticalDivider(color = gridBorderColor, thickness = 1.dp)
                                                    LayerGridCellButton(
                                                        icon = Icons.Default.Edit,
                                                        contentDescription = "Edit layer name",
                                                        onClick = { renameTarget = el },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                HorizontalDivider(color = gridBorderColor, thickness = 1.dp)
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(34.dp)
                                                ) {
                                                    LayerGridCellButton(
                                                        icon = if (el.visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                        contentDescription = "Toggle layer visibility",
                                                        active = !el.visible,
                                                        onClick = { onToggleVisibility(el.id) },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    VerticalDivider(color = gridBorderColor, thickness = 1.dp)
                                                    LayerGridCellButton(
                                                        icon = Icons.Default.Delete,
                                                        contentDescription = "Delete layer",
                                                        onClick = { onDeleteLayer(el.id) },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }

                                        if (selected) {
                                            HorizontalDivider(color = Color.White.copy(alpha = 0.22f))
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                                horizontalArrangement = Arrangement.End,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                IconButton(
                                                    onClick = { onToggleClipMask(el.id) },
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Layers,
                                                        contentDescription = "Toggle Clipping Mask",
                                                        tint = if (el.clipToPrevious) Color(0xFF60A5FA) else Color.White.copy(alpha = 0.85f),
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onDuplicateLayer(el.id) },
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate layer", tint = Color.White, modifier = Modifier.size(15.dp))
                                                }
                                                IconButton(
                                                    onClick = { onMoveLayer(el.id, true) },
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Move up", tint = Color.White, modifier = Modifier.size(15.dp))
                                                }
                                                IconButton(
                                                    onClick = { onMoveLayer(el.id, false) },
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Move down", tint = Color.White, modifier = Modifier.size(15.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.32f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = uiState.multiSelectMode,
                            onClick = onToggleMultiSelect,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.Black.copy(alpha = 0.35f),
                                labelColor = Color.White,
                                iconColor = Color.White,
                                selectedContainerColor = Color(0xFF4285F4).copy(alpha = 0.75f),
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            leadingIcon = {
                                Icon(
                                    if (uiState.multiSelectMode) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                    null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Multi (${uiState.selectedIds.size})") },
                            modifier = Modifier.testTag("drawer_multi_select")
                        )
                        if (reversedLayers.size >= 2) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = onEnterShapeBuilder,
                                    shape = RoundedCornerShape(2.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Icon(Icons.Default.Hub, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Build", color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = onMergeLayers,
                                    shape = RoundedCornerShape(2.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text(if (uiState.selectedIds.size >= 2) "Merge" else "Merge All", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        var draft by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            shape = RoundedCornerShape(3.dp),
            title = { Text("Rename Layer") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Layer Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameLayer(target.id, draft)
                        renameTarget = null
                    },
                    shape = RoundedCornerShape(3.dp)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun LayerGridCellButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(if (active) Color(0xFF4285F4).copy(alpha = 0.45f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(16.dp)
        )
    }
}
