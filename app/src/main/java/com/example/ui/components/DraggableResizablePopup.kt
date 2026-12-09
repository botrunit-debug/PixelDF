package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PixelBlueHeader
import kotlin.math.roundToInt

/**
 * Square floating toolbar popup that users can freely drag across the workspace
 * and resize from the bottom-right corner handle so it never blocks the canvas.
 */
@Composable
fun DraggableResizablePopup(
    title: String,
    showBackButton: Boolean = false,
    onBack: () -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    initialWidth: Dp = 336.dp,
    initialHeight: Dp = 168.dp,
    minWidth: Dp = 104.dp,
    minHeight: Dp = 96.dp,
    content: @Composable ColumnScope.(isVertical: Boolean, popupWidth: Dp, popupHeight: Dp) -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxContainerW = maxWidth
        val maxContainerH = maxHeight
        val maxWpx = with(density) { maxContainerW.toPx() }
        val maxHpx = with(density) { maxContainerH.toPx() }

        val clampedMaxW = (maxContainerW - 12.dp).coerceAtLeast(minWidth)
        val clampedMaxH = (maxContainerH - 12.dp).coerceAtLeast(minHeight)

        var widthDp by remember { mutableStateOf(initialWidth.coerceIn(minWidth, clampedMaxW)) }
        var heightDp by remember { mutableStateOf(initialHeight.coerceIn(minHeight, clampedMaxH)) }

        val isVertical = heightDp > widthDp
        val isCompactWidth = widthDp < 165.dp

        val initWpx = with(density) { widthDp.toPx() }
        val initHpx = with(density) { heightDp.toPx() }

        var offsetX by remember {
            mutableFloatStateOf(((maxWpx - initWpx) / 2f).coerceAtLeast(6f))
        }
        var offsetY by remember {
            mutableFloatStateOf((maxHpx - initHpx - 16f).coerceAtLeast(6f))
        }

        // Keep popup inside bounds if container size changes
        LaunchedEffect(maxWpx, maxHpx, widthDp, heightDp) {
            val wPx = with(density) { widthDp.toPx() }
            val hPx = with(density) { heightDp.toPx() }
            offsetX = offsetX.coerceIn(4f, (maxWpx - wPx - 4f).coerceAtLeast(4f))
            offsetY = offsetY.coerceIn(4f, (maxHpx - hPx - 4f).coerceAtLeast(4f))
        }

        Surface(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .width(widthDp)
                .height(heightDp)
                .testTag("draggable_resizable_popup"),
            shape = RoundedCornerShape(3.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
            tonalElevation = 8.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Draggable Blue (#4285F4) Square Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .background(PixelBlueHeader)
                            .pointerInput(maxWpx, maxHpx, widthDp, heightDp) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val wPx = with(density) { widthDp.toPx() }
                                    val hPx = with(density) { heightDp.toPx() }
                                    offsetX = (offsetX + dragAmount.x).coerceIn(4f, (maxWpx - wPx - 4f).coerceAtLeast(4f))
                                    offsetY = (offsetY + dragAmount.y).coerceIn(4f, (maxHpx - hPx - 4f).coerceAtLeast(4f))
                                }
                            }
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val headerButtonSize = if (isCompactWidth) 28.dp else 32.dp
                        if (showBackButton) {
                            IconButton(onClick = onBack, modifier = Modifier.size(headerButtonSize)) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to tools",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else if (!isCompactWidth) {
                            Icon(
                                Icons.Default.DragIndicator,
                                contentDescription = "Drag to move popup",
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .size(18.dp)
                            )
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = if (!showBackButton && isCompactWidth) 4.dp else 0.dp)
                        )
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .size(headerButtonSize)
                                .testTag("popup_close_button")
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Close popup",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Popup Body Content
                    val horizontalPad = if (widthDp < 140.dp) 6.dp else 10.dp
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(start = horizontalPad, end = horizontalPad, top = 6.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        content(isVertical, widthDp, heightDp)
                    }
                }

                // Bottom-Right Corner Resize Handle (Square Grip)
                Surface(
                    shape = RoundedCornerShape(2.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(2.dp)
                        .size(28.dp)
                        .testTag("popup_resize_handle")
                        .pointerInput(maxContainerW, maxContainerH) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val dxDp = with(density) { dragAmount.x.toDp() }
                                val dyDp = with(density) { dragAmount.y.toDp() }
                                widthDp = (widthDp + dxDp).coerceIn(minWidth, (maxContainerW - 12.dp).coerceAtLeast(minWidth))
                                heightDp = (heightDp + dyDp).coerceIn(minHeight, (maxContainerH - 12.dp).coerceAtLeast(minHeight))
                            }
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.OpenInFull,
                            contentDescription = "Drag to resize popup",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}
