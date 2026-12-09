package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ShapeLibraryItem
import com.example.data.StickerLibrary
import com.example.data.StylesLibrary
import com.example.data.VectorStickerPreset
import com.example.model.ArrowCapStyle
import com.example.model.BlendModeType
import com.example.model.FillMode
import com.example.model.InlineInspectorPanel
import com.example.model.ShapeType
import com.example.model.StrokeCapStyle
import com.example.model.StrokeDashType
import com.example.model.VectorElement
import com.example.model.VectorStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun VectorInspectorContent(
    panel: InlineInspectorPanel,
    selected: VectorElement?,
    style: VectorStyle,
    onUpdateStyle: ((VectorStyle) -> VectorStyle) -> Unit,
    onUpdateElement: ((VectorElement) -> VectorElement) -> Unit,
    onAddShapeItem: (ShapeLibraryItem) -> Unit,
    onAddSticker: (VectorStickerPreset) -> Unit,
    onAutoRemoveBg: () -> Unit
) {
    when (panel) {
        InlineInspectorPanel.COLOR -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = style.fillMode == FillMode.SOLID && style.textureId == null,
                    onClick = { onUpdateStyle { it.copy(fillMode = FillMode.SOLID, textureId = null) } },
                    label = { Text("Solid Fill") }
                )
                FilterChip(
                    selected = style.fillMode == FillMode.NONE && style.textureId == null,
                    onClick = { onUpdateStyle { it.copy(fillMode = FillMode.NONE, textureId = null) } },
                    label = { Text("No Fill") }
                )
            }
            InlineSwatchRow(
                selectedArgb = style.fillColor,
                allowNone = false,
                onSelect = { col ->
                    if (col != null) onUpdateStyle { it.copy(fillMode = FillMode.SOLID, fillColor = col, textureId = null) }
                }
            )
        }

        InlineInspectorPanel.GRADIENT -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = style.fillMode == FillMode.LINEAR_GRADIENT,
                        onClick = { onUpdateStyle { it.copy(fillMode = FillMode.LINEAR_GRADIENT, textureId = null) } },
                        label = { Text("Linear") }
                    )
                    FilterChip(
                        selected = style.fillMode == FillMode.RADIAL_GRADIENT,
                        onClick = { onUpdateStyle { it.copy(fillMode = FillMode.RADIAL_GRADIENT, textureId = null) } },
                        label = { Text("Radial") }
                    )
                }
                IconButton(
                    onClick = {
                        onUpdateStyle { it.copy(fillColor = it.gradientEndColor, gradientEndColor = it.fillColor) }
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = "Swap gradient colors")
                }
            }
            val presets = listOf(
                0xFF2563EBL to 0xFF06D6A0L,
                0xFFF72585L to 0xFF7209B7L,
                0xFFFFB703L to 0xFFFB8500L,
                0xFF4CC9F0L to 0xFF4361EEL,
                0xFFFF6B6BL to 0xFFFFD166L,
                0xFF1E293BL to 0xFF0F172AL
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(presets) { (c1, c2) ->
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Brush.linearGradient(listOf(Color(c1), Color(c2))))
                            .border(1.5.dp, Color.White, RoundedCornerShape(3.dp))
                            .clickable {
                                onUpdateStyle {
                                    val mode = if (it.fillMode == FillMode.RADIAL_GRADIENT) FillMode.RADIAL_GRADIENT else FillMode.LINEAR_GRADIENT
                                    it.copy(fillMode = mode, fillColor = c1, gradientEndColor = c2, textureId = null)
                                }
                            }
                    )
                }
            }
            Text("Start Color", style = MaterialTheme.typography.labelSmall)
            InlineSwatchRow(selectedArgb = style.fillColor, allowNone = false) { col ->
                if (col != null) onUpdateStyle {
                    val mode = if (it.fillMode == FillMode.RADIAL_GRADIENT) FillMode.RADIAL_GRADIENT else FillMode.LINEAR_GRADIENT
                    it.copy(fillMode = mode, fillColor = col, textureId = null)
                }
            }
            Text("End Color", style = MaterialTheme.typography.labelSmall)
            InlineSwatchRow(selectedArgb = style.gradientEndColor, allowNone = false) { col ->
                if (col != null) onUpdateStyle {
                    val mode = if (it.fillMode == FillMode.RADIAL_GRADIENT) FillMode.RADIAL_GRADIENT else FillMode.LINEAR_GRADIENT
                    it.copy(fillMode = mode, gradientEndColor = col, textureId = null)
                }
            }
            InlineSlider("Angle", "${style.gradientAngle.roundToInt()}°", style.gradientAngle, 0f..360f) { v ->
                onUpdateStyle { it.copy(gradientAngle = v) }
            }
        }

        InlineInspectorPanel.STROKE -> {
            InlineSwatchRow(
                selectedArgb = style.strokeColor,
                allowNone = true,
                onSelect = { col -> onUpdateStyle { it.copy(strokeColor = col) } }
            )
            if (style.strokeColor != null) {
                InlineSlider("Stroke Width", "${style.strokeWidth.roundToInt()} px", style.strokeWidth, 1f..46f) { v ->
                    onUpdateStyle { it.copy(strokeWidth = v) }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StrokeDashType.entries.forEach { dash ->
                        FilterChip(
                            selected = style.strokeDash == dash,
                            onClick = { onUpdateStyle { it.copy(strokeDash = dash) } },
                            label = { Text(dash.label) }
                        )
                    }
                    StrokeCapStyle.entries.forEach { cap ->
                        FilterChip(
                            selected = style.strokeCap == cap,
                            onClick = { onUpdateStyle { it.copy(strokeCap = cap, strokeCapRound = cap == StrokeCapStyle.ROUND) } },
                            label = { Text("Cap: ${cap.label}") }
                        )
                    }
                }
            }
        }

        InlineInspectorPanel.SHADOW -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Enable Drop Shadow", style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = style.dropShadow,
                    onCheckedChange = { on -> onUpdateStyle { it.copy(dropShadow = on) } }
                )
            }
            if (style.dropShadow) {
                InlineSlider("Blur Radius", "${style.shadowRadius.roundToInt()} px", style.shadowRadius, 2f..48f) { v ->
                    onUpdateStyle { it.copy(shadowRadius = v) }
                }
                InlineSwatchRow(
                    selectedArgb = style.shadowColor,
                    allowNone = false,
                    onSelect = { col -> if (col != null) onUpdateStyle { it.copy(shadowColor = col) } }
                )
            }
        }

        InlineInspectorPanel.OPACITY -> {
            InlineSlider("Opacity", "${(style.opacity * 100).roundToInt()}%", style.opacity, 0.05f..1f) { v ->
                onUpdateStyle { it.copy(opacity = v) }
            }
        }

        InlineInspectorPanel.RADIUS_SHAPE -> {
            if (selected == null || selected.type == ShapeType.RECTANGLE || selected.type == ShapeType.IMAGE) {
                InlineSlider("Corner Radius", "${style.cornerRadius.roundToInt()} px", style.cornerRadius, 0f..180f) { v ->
                    onUpdateStyle { it.copy(cornerRadius = v) }
                }
            }
            if (selected != null && (selected.type == ShapeType.POLYGON || selected.type == ShapeType.STAR)) {
                InlineSlider("Sides / Points", "${selected.polygonSides}", selected.polygonSides.toFloat(), 3f..16f) { v ->
                    onUpdateElement { it.copy(polygonSides = v.roundToInt()) }
                }
            }
            if (selected != null && selected.type == ShapeType.STAR) {
                InlineSlider("Star Inner Ratio", "${(selected.starInnerRatio * 100).roundToInt()}%", selected.starInnerRatio, 0.15f..0.85f) { v ->
                    onUpdateElement { it.copy(starInnerRatio = v) }
                }
            }
        }

        InlineInspectorPanel.SHAPE_LIBRARY -> {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StylesLibrary.shapeCatalog, key = { it.id }) { item ->
                    Surface(
                        onClick = { onAddShapeItem(item) },
                        shape = RoundedCornerShape(3.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Category, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(item.label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        InlineInspectorPanel.ARROW_PROPS -> {
            if (selected != null && selected.type == ShapeType.ARROW) {
                Text("Start Head", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ArrowCapStyle.entries.forEach { cap ->
                        FilterChip(
                            selected = selected.arrowBeginStyle == cap,
                            onClick = { onUpdateElement { it.copy(arrowBeginStyle = cap) } },
                            label = { Text(cap.label) }
                        )
                    }
                }
                Text("End Head", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ArrowCapStyle.entries.forEach { cap ->
                        FilterChip(
                            selected = selected.arrowEndStyle == cap,
                            onClick = { onUpdateElement { it.copy(arrowEndStyle = cap) } },
                            label = { Text(cap.label) }
                        )
                    }
                }
                InlineSlider("Arrow Head Size", "${selected.arrowHeadSize.roundToInt()} px", selected.arrowHeadSize, 16f..96f) { v ->
                    onUpdateElement { it.copy(arrowHeadSize = v) }
                }
                InlineSlider("Shaft Thickness", "${style.strokeWidth.roundToInt()} px", style.strokeWidth, 2f..36f) { v ->
                    onUpdateStyle { it.copy(strokeWidth = v) }
                }
            }
        }

        InlineInspectorPanel.IMAGE_ADJUST -> {
            if (selected != null && selected.type == ShapeType.IMAGE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Color Filters", style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = {
                        onUpdateElement {
                            it.copy(layerBrightness = 0f, layerContrast = 1f, layerSaturation = 1f, layerHue = 0f)
                        }
                    }) {
                        Text("Reset")
                    }
                }
                InlineSlider("Brightness", "${selected.layerBrightness.roundToInt()}", selected.layerBrightness, -90f..90f) { v ->
                    onUpdateElement { it.copy(layerBrightness = v) }
                }
                InlineSlider("Contrast", String.format(Locale.US, "%.2f", selected.layerContrast), selected.layerContrast, 0.4f..2.0f) { v ->
                    onUpdateElement { it.copy(layerContrast = v) }
                }
                InlineSlider("Saturation", String.format(Locale.US, "%.2f", selected.layerSaturation), selected.layerSaturation, 0f..2.0f) { v ->
                    onUpdateElement { it.copy(layerSaturation = v) }
                }
                InlineSlider("Hue Shift", "${selected.layerHue.roundToInt()}°", selected.layerHue, -180f..180f) { v ->
                    onUpdateElement { it.copy(layerHue = v) }
                }
            }
        }

        InlineInspectorPanel.IMAGE_CROP -> {
            if (selected != null && selected.type == ShapeType.IMAGE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Crop & Trim", style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = {
                        onUpdateElement {
                            it.copy(cropLeft = 0f, cropTop = 0f, cropRight = 1f, cropBottom = 1f)
                        }
                    }) {
                        Text("Reset Crop")
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            val side = minOf(selected.width, selected.height)
                            onUpdateElement { it.copy(width = side, height = side, cropLeft = 0.1f, cropTop = 0.1f, cropRight = 0.9f, cropBottom = 0.9f) }
                        },
                        label = { Text("1:1 Square") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            onUpdateElement { it.copy(height = it.width * 0.75f, cropLeft = 0f, cropTop = 0.08f, cropRight = 1f, cropBottom = 0.92f) }
                        },
                        label = { Text("4:3") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            onUpdateElement { it.copy(height = it.width * 9f / 16f, cropLeft = 0f, cropTop = 0.15f, cropRight = 1f, cropBottom = 0.85f) }
                        },
                        label = { Text("16:9") }
                    )
                }
                InlineSlider("Trim Left", "${(selected.cropLeft * 100).roundToInt()}%", selected.cropLeft, 0f..0.45f) { v ->
                    onUpdateElement { it.copy(cropLeft = v.coerceAtMost(it.cropRight - 0.1f)) }
                }
                InlineSlider("Trim Top", "${(selected.cropTop * 100).roundToInt()}%", selected.cropTop, 0f..0.45f) { v ->
                    onUpdateElement { it.copy(cropTop = v.coerceAtMost(it.cropBottom - 0.1f)) }
                }
                InlineSlider("Trim Right", "${((1f - selected.cropRight) * 100).roundToInt()}%", selected.cropRight, 0.55f..1f) { v ->
                    onUpdateElement { it.copy(cropRight = v.coerceAtLeast(it.cropLeft + 0.1f)) }
                }
                InlineSlider("Trim Bottom", "${((1f - selected.cropBottom) * 100).roundToInt()}%", selected.cropBottom, 0.55f..1f) { v ->
                    onUpdateElement { it.copy(cropBottom = v.coerceAtLeast(it.cropTop + 0.1f)) }
                }
            }
        }

        InlineInspectorPanel.ERASE_COLOR -> {
            if (selected != null && selected.type == ShapeType.IMAGE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onAutoRemoveBg,
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("auto_remove_bg_button")
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Auto Remove BG")
                    }
                    if (selected.eraseColorArgb != null) {
                        OutlinedButton(
                            onClick = { onUpdateElement { it.copy(eraseColorArgb = null) } },
                            shape = RoundedCornerShape(3.dp),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Background Cutout", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (selected.bgRemoveEdgeFlood) {
                                "Removes outer connected background, keeping foreground details"
                            } else {
                                "Global Chroma Key: erases matching color across entire image"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = selected.eraseColorArgb != null,
                        onCheckedChange = { on ->
                            if (on) {
                                onAutoRemoveBg()
                            } else {
                                onUpdateElement { it.copy(eraseColorArgb = null) }
                            }
                        }
                    )
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selected.bgRemoveEdgeFlood,
                        onClick = { onUpdateElement { it.copy(bgRemoveEdgeFlood = true) } },
                        label = { Text("Smart Edge Cutout") },
                        shape = RoundedCornerShape(3.dp)
                    )
                    FilterChip(
                        selected = !selected.bgRemoveEdgeFlood,
                        onClick = { onUpdateElement { it.copy(bgRemoveEdgeFlood = false) } },
                        label = { Text("Global Chroma Key") },
                        shape = RoundedCornerShape(3.dp)
                    )
                }

                if (selected.eraseColorArgb != null) {
                    Text("Target Background Color", style = MaterialTheme.typography.labelSmall)
                    InlineSwatchRow(
                        selectedArgb = selected.eraseColorArgb,
                        allowNone = true,
                        onSelect = { col -> onUpdateElement { it.copy(eraseColorArgb = col) } }
                    )
                    InlineSlider("Tolerance", "${(selected.eraseTolerance * 100).roundToInt()}%", selected.eraseTolerance, 0.04f..0.65f) { v ->
                        onUpdateElement { it.copy(eraseTolerance = v) }
                    }
                    InlineSlider("Edge Softness", "${(selected.bgRemoveFeather * 100).roundToInt()}%", selected.bgRemoveFeather, 0f..0.90f) { v ->
                        onUpdateElement { it.copy(bgRemoveFeather = v) }
                    }
                }
            } else {
                Text(
                    "Select an image layer to remove its background.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        InlineInspectorPanel.BLEND_MASK -> {
            if (selected != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Clipping Mask (Clip into layer below)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Masks this image or shape inside the underlying shape/text",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = selected.clipToPrevious,
                        onCheckedChange = { clip -> onUpdateElement { it.copy(clipToPrevious = clip) } }
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BlendModeType.entries) { mode ->
                        FilterChip(
                            selected = style.blendMode == mode,
                            onClick = { onUpdateStyle { it.copy(blendMode = mode) } },
                            label = { Text(mode.label) }
                        )
                    }
                }
            }
        }

        InlineInspectorPanel.STICKERS -> {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StickerLibrary.presets, key = { it.id }) { preset ->
                    Surface(
                        onClick = { onAddSticker(preset) },
                        shape = RoundedCornerShape(3.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(preset.label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        else -> {}
    }
}
