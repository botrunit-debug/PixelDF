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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AlignHorizontalCenter
import androidx.compose.material.icons.filled.AlignVerticalBottom
import androidx.compose.material.icons.filled.AlignVerticalCenter
import androidx.compose.material.icons.filled.AlignVerticalTop
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.StylesLibrary
import com.example.engine.CanvasPaperFormat
import com.example.engine.CanvasUnit
import com.example.engine.CanvasUnitConverter
import com.example.model.BooleanOp
import com.example.model.CanvasEffects
import com.example.model.InlineInspectorPanel
import com.example.model.ShapeType
import com.example.model.VectorElement
import com.example.model.VectorStyle
import com.example.viewmodel.AlignTarget
import com.example.viewmodel.StudioUiState
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun CanvasAndTransformInspectorContent(
    panel: InlineInspectorPanel,
    uiState: StudioUiState,
    selected: VectorElement?,
    style: VectorStyle,
    onUpdateStyle: ((VectorStyle) -> VectorStyle) -> Unit,
    onUpdateElement: ((VectorElement) -> VectorElement) -> Unit,
    onUpdateCanvasEffects: ((CanvasEffects) -> CanvasEffects) -> Unit,
    onNudge: (Float, Float) -> Unit,
    onAlign: (AlignTarget) -> Unit,
    onResizeArtboard: (Float, Float) -> Unit,
    onSetArtboardBg: (Long, Long?, Boolean, Boolean) -> Unit,
    onSetGridDivisions: (Int) -> Unit,
    onToggleSnap: () -> Unit,
    onApplyBoolean: (BooleanOp) -> Unit,
    onToggleMultiSelect: () -> Unit,
    onFitZoom: () -> Unit
) {
    when (panel) {
        InlineInspectorPanel.POSITION_NUDGE -> {
            var step by remember { mutableFloatStateOf(16f) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(2f to "2px", 16f to "16px", 40f to "40px").forEach { (s, label) ->
                        FilterChip(
                            selected = step == s,
                            onClick = { step = s },
                            label = { Text(label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    NudgeButton(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Left") { onNudge(-step, 0f) }
                    NudgeButton(Icons.Default.KeyboardArrowUp, "Up") { onNudge(0f, -step) }
                    NudgeButton(Icons.Default.KeyboardArrowDown, "Down") { onNudge(0f, step) }
                    NudgeButton(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Right") { onNudge(step, 0f) }
                }
            }
        }

        InlineInspectorPanel.TRANSFORM_NUMERIC -> {
            if (selected != null) {
                Text(
                    "X: ${selected.x.roundToInt()}   Y: ${selected.y.roundToInt()}   W: ${selected.width.roundToInt()}   H: ${selected.height.roundToInt()}   Rot: ${selected.rotationDeg.roundToInt()}°",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(selected = false, onClick = { onNudge(-10f, 0f) }, label = { Text("X -10") })
                    FilterChip(selected = false, onClick = { onNudge(10f, 0f) }, label = { Text("X +10") })
                    FilterChip(selected = false, onClick = { onNudge(0f, -10f) }, label = { Text("Y -10") })
                    FilterChip(selected = false, onClick = { onNudge(0f, 10f) }, label = { Text("Y +10") })
                    if (selected.type != ShapeType.TEXT && selected.type != ShapeType.PATH) {
                        FilterChip(
                            selected = false,
                            onClick = { onUpdateElement { it.copy(width = max(24f, it.width - 20f)) } },
                            label = { Text("W -20") }
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onUpdateElement { it.copy(width = it.width + 20f) } },
                            label = { Text("W +20") }
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onUpdateElement { it.copy(height = max(24f, it.height - 20f)) } },
                            label = { Text("H -20") }
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onUpdateElement { it.copy(height = it.height + 20f) } },
                            label = { Text("H +20") }
                        )
                    }
                }
                InlineSlider("Rotation", "${selected.rotationDeg.roundToInt()}°", selected.rotationDeg, -180f..180f) { v ->
                    onUpdateElement { it.copy(rotationDeg = v) }
                }
            }
        }

        InlineInspectorPanel.ALIGN -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                NudgeButton(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Align Left") { onAlign(AlignTarget.LEFT) }
                NudgeButton(Icons.Default.AlignHorizontalCenter, "Center H") { onAlign(AlignTarget.CENTER_H) }
                NudgeButton(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Align Right") { onAlign(AlignTarget.RIGHT) }
                NudgeButton(Icons.Default.VerticalAlignTop, "Align Top") { onAlign(AlignTarget.TOP) }
                NudgeButton(Icons.Default.AlignVerticalCenter, "Center V") { onAlign(AlignTarget.CENTER_V) }
                NudgeButton(Icons.Default.VerticalAlignBottom, "Align Bottom") { onAlign(AlignTarget.BOTTOM) }
            }
        }

        InlineInspectorPanel.ROTATE_FLIP -> {
            if (selected != null) {
                InlineSlider("Rotation", "${selected.rotationDeg.roundToInt()}°", selected.rotationDeg, -180f..180f) { v ->
                    onUpdateElement { it.copy(rotationDeg = v) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = style.flipHorizontal,
                    onClick = { onUpdateStyle { it.copy(flipHorizontal = !it.flipHorizontal) } },
                    label = { Text("Flip H") }
                )
                FilterChip(
                    selected = style.flipVertical,
                    onClick = { onUpdateStyle { it.copy(flipVertical = !it.flipVertical) } },
                    label = { Text("Flip V") }
                )
                if (selected != null && selected.rotationDeg != 0f) {
                    FilterChip(
                        selected = false,
                        onClick = { onUpdateElement { it.copy(rotationDeg = 0f) } },
                        label = { Text("Reset 0°") }
                    )
                }
            }
        }

        InlineInspectorPanel.CANVAS_SIZE -> {
            var selectedUnit by remember { mutableStateOf(CanvasUnit.PX) }
            var selectedDpi by remember { mutableFloatStateOf(150f) }
            var wText by remember(uiState.document.artboardWidth, selectedUnit, selectedDpi) {
                mutableStateOf(CanvasUnitConverter.formatValue(uiState.document.artboardWidth, selectedUnit, selectedDpi))
            }
            var hText by remember(uiState.document.artboardHeight, selectedUnit, selectedDpi) {
                mutableStateOf(CanvasUnitConverter.formatValue(uiState.document.artboardHeight, selectedUnit, selectedDpi))
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(CanvasPaperFormat.entries.filter { it != CanvasPaperFormat.CUSTOM }) { fmt ->
                    val dims = CanvasUnitConverter.presetPixels(fmt, selectedDpi)
                    val isCurr = dims != null &&
                        uiState.document.artboardWidth.roundToInt() == dims.first.roundToInt() &&
                        uiState.document.artboardHeight.roundToInt() == dims.second.roundToInt()
                    FilterChip(
                        selected = isCurr,
                        onClick = {
                            if (dims != null) {
                                onResizeArtboard(dims.first, dims.second)
                                onFitZoom()
                            }
                        },
                        label = { Text(fmt.label) }
                    )
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CanvasUnit.entries.forEach { unit ->
                    FilterChip(
                        selected = selectedUnit == unit,
                        onClick = { selectedUnit = unit },
                        label = { Text(unit.label) }
                    )
                }
                if (selectedUnit != CanvasUnit.PX) {
                    listOf(96f, 150f, 300f).forEach { dpi ->
                        FilterChip(
                            selected = selectedDpi == dpi,
                            onClick = { selectedDpi = dpi },
                            label = { Text("${dpi.toInt()} DPI") }
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = wText,
                    onValueChange = { raw -> wText = raw.filter { it.isDigit() || it == '.' }.take(7) },
                    label = { Text("Width (${selectedUnit.suffix})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = hText,
                    onValueChange = { raw -> hText = raw.filter { it.isDigit() || it == '.' }.take(7) },
                    label = { Text("Height (${selectedUnit.suffix})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val nw = CanvasUnitConverter.toPixels(wText.toFloatOrNull() ?: 1080f, selectedUnit, selectedDpi)
                        val nh = CanvasUnitConverter.toPixels(hText.toFloatOrNull() ?: 1080f, selectedUnit, selectedDpi)
                        onResizeArtboard(nw, nh)
                        onFitZoom()
                    },
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.height(50.dp)
                ) {
                    Text("Set")
                }
            }
            Text(
                "Canvas: ${uiState.document.artboardWidth.roundToInt()} × ${uiState.document.artboardHeight.roundToInt()} px @ ${selectedDpi.toInt()} DPI",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        InlineInspectorPanel.CANVAS_BG -> {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = uiState.document.transparentArtboard,
                    onClick = { onSetArtboardBg(0xFFFFFFFFL, null, true, false) },
                    label = { Text("Transparent") }
                )
                StylesLibrary.backgroundPresets.forEach { preset ->
                    val isSel = !uiState.document.transparentArtboard &&
                        uiState.document.artboardBackgroundArgb == preset.startArgb &&
                        uiState.document.artboardGradientEndArgb == preset.endArgb
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .border(
                                if (isSel) 2.dp else 1.dp,
                                if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(3.dp)
                            )
                            .clickable { onSetArtboardBg(preset.startArgb, preset.endArgb, false, preset.radial) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(preset.startArgb), Color(preset.endArgb ?: preset.startArgb))
                                    )
                                )
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(preset.label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            InlineSwatchRow(
                selectedArgb = if (uiState.document.transparentArtboard) null else uiState.document.artboardBackgroundArgb,
                allowNone = false,
                onSelect = { col -> if (col != null) onSetArtboardBg(col, null, false, false) }
            )
        }

        InlineInspectorPanel.CANVAS_FX -> {
            val fx = uiState.document.effects
            InlineSlider("Vignette", "${(fx.vignette * 100).roundToInt()}%", fx.vignette, 0f..1f) { v ->
                onUpdateCanvasEffects { it.copy(vignette = v) }
            }
            InlineSlider("Noise / Grain", "${(fx.noise * 100).roundToInt()}%", fx.noise, 0f..1f) { v ->
                onUpdateCanvasEffects { it.copy(noise = v) }
            }
            InlineSlider("Stripes", "${(fx.stripes * 100).roundToInt()}%", fx.stripes, 0f..1f) { v ->
                onUpdateCanvasEffects { it.copy(stripes = v) }
            }
            InlineSlider("Canvas Rotate", "${fx.rotationDeg.roundToInt()}°", fx.rotationDeg, -45f..45f) { v ->
                onUpdateCanvasEffects { it.copy(rotationDeg = v) }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Brightness / Contrast / Sat", style = MaterialTheme.typography.labelLarge)
                TextButton(onClick = { onUpdateCanvasEffects { CanvasEffects() } }) {
                    Text("Reset FX")
                }
            }
            InlineSlider("Brightness", "${fx.brightness.roundToInt()}", fx.brightness, -80f..80f) { v ->
                onUpdateCanvasEffects { it.copy(brightness = v) }
            }
            InlineSlider("Contrast", String.format(Locale.US, "%.2f", fx.contrast), fx.contrast, 0.5f..1.8f) { v ->
                onUpdateCanvasEffects { it.copy(contrast = v) }
            }
            InlineSlider("Saturation", String.format(Locale.US, "%.2f", fx.saturation), fx.saturation, 0f..2f) { v ->
                onUpdateCanvasEffects { it.copy(saturation = v) }
            }
        }

        InlineInspectorPanel.BOOLEAN_OPS -> {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = uiState.multiSelectMode,
                    onClick = onToggleMultiSelect,
                    leadingIcon = {
                        Icon(
                            if (uiState.multiSelectMode) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                            null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Multi (${uiState.selectedIds.size})") }
                )
                BooleanOp.entries.forEach { op ->
                    FilterChip(
                        selected = false,
                        enabled = uiState.selectedIds.size >= 2,
                        onClick = { onApplyBoolean(op) },
                        label = { Text(op.label) }
                    )
                }
            }
        }

        InlineInspectorPanel.GRID_SETTINGS -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Magnet Grid Snap", style = MaterialTheme.typography.titleSmall)
                Switch(checked = uiState.settings.snapToGrid, onCheckedChange = { onToggleSnap() })
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(3, 4, 6, 8, 12)) { divs ->
                    FilterChip(
                        selected = uiState.settings.gridDivisions == divs,
                        onClick = { onSetGridDivisions(divs) },
                        label = { Text("${divs}×${divs}") }
                    )
                }
            }
        }

        else -> {}
    }
}

@Composable
private fun NudgeButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(3.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.size(46.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = MaterialTheme.colorScheme.onSurface)
        }
    }
}
