package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

val StudioSwatches = listOf(
    0xFFFFFFFFL, 0xFF0F172AL, 0xFF2563EBL, 0xFF4CC9F0L,
    0xFF7209B7L, 0xFFF72585L, 0xFFEF4444L, 0xFFFB8500L,
    0xFFFFD166L, 0xFF06D6A0L, 0xFF10B981L, 0xFF64748BL,
    0xFFFDF6ECL, 0xFF1E1B4BL
)

@Composable
fun InlineSwatchRow(
    selectedArgb: Long?,
    allowNone: Boolean,
    onSelect: (Long?) -> Unit
) {
    var pickerOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Custom HSV + Hex Color Picker button (Square)
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(
                    Brush.sweepGradient(
                        listOf(
                            Color.Red, Color.Yellow, Color.Green,
                            Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                        )
                    )
                )
                .border(2.dp, MaterialTheme.colorScheme.surface, RoundedCornerShape(3.dp))
                .clickable { pickerOpen = true },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(2.dp),
                color = Color.Black.copy(alpha = 0.45f),
                modifier = Modifier.size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Colorize,
                        contentDescription = "Custom Color Picker",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        if (allowNone) {
            val isNone = selectedArgb == null
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        if (isNone) 2.5.dp else 1.dp,
                        if (isNone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        RoundedCornerShape(3.dp)
                    )
                    .clickable { onSelect(null) },
                contentAlignment = Alignment.Center
            ) {
                Text("∅", style = MaterialTheme.typography.titleSmall)
            }
        }
        StudioSwatches.forEach { argb ->
            val selected = selectedArgb == argb
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(argb))
                    .border(
                        if (selected) 3.dp else 1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        RoundedCornerShape(3.dp)
                    )
                    .clickable { onSelect(argb) },
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = if (argb == 0xFFFFFFFFL || argb == 0xFFFFD166L || argb == 0xFFFDF6ECL) Color.Black else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }

    if (pickerOpen) {
        CustomColorPickerDialog(
            initialArgb = selectedArgb ?: 0xFF2563EBL,
            onDismiss = { pickerOpen = false },
            onConfirm = { picked ->
                pickerOpen = false
                onSelect(picked)
            }
        )
    }
}

@Composable
fun CustomColorPickerDialog(
    initialArgb: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val initHsv = remember(initialArgb) {
        val arr = FloatArray(3)
        android.graphics.Color.colorToHSV(initialArgb.toInt(), arr)
        arr
    }
    var hue by remember(initialArgb) { mutableFloatStateOf(initHsv[0]) }
    var sat by remember(initialArgb) { mutableFloatStateOf(initHsv[1]) }
    var value by remember(initialArgb) { mutableFloatStateOf(initHsv[2]) }
    var alpha by remember(initialArgb) { mutableFloatStateOf(((initialArgb ushr 24) and 0xFFL) / 255f) }

    val currentColorInt = remember(hue, sat, value, alpha) {
        val aInt = (alpha.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
        android.graphics.Color.HSVToColor(aInt, floatArrayOf(hue, sat, value))
    }
    val currentArgb = currentColorInt.toLong() and 0xFFFFFFFFL
    var hexInput by remember(currentArgb) {
        mutableStateOf(String.format("#%08X", currentArgb))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Color Spectrum & Hex") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // 2D Saturation / Value square
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(3.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                sat = (pos.x / size.width).coerceIn(0f, 1f)
                                value = 1f - (pos.y / size.height).coerceIn(0f, 1f)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                sat = (change.position.x / size.width).coerceIn(0f, 1f)
                                value = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
                            }
                        }
                ) {
                    val hueColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f)))
                    drawRect(brush = Brush.horizontalGradient(listOf(Color.White, hueColor)))
                    drawRect(brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                    val cx = sat * size.width
                    val cy = (1f - value) * size.height
                    drawRect(Color.White, topLeft = Offset(cx - 6.dp.toPx(), cy - 6.dp.toPx()), size = androidx.compose.ui.geometry.Size(12.dp.toPx(), 12.dp.toPx()), style = Stroke(2.dp.toPx()))
                    drawRect(Color.Black, topLeft = Offset(cx - 7.dp.toPx(), cy - 7.dp.toPx()), size = androidx.compose.ui.geometry.Size(14.dp.toPx(), 14.dp.toPx()), style = Stroke(1.dp.toPx()))
                }

                // Hue Rainbow Bar (Square)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                hue = ((pos.x / size.width).coerceIn(0f, 1f)) * 360f
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                hue = ((change.position.x / size.width).coerceIn(0f, 1f)) * 360f
                            }
                        }
                ) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Red, Color.Yellow, Color.Green,
                                Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                            )
                        )
                    )
                    val hx = (hue / 360f) * size.width
                    drawRect(Color.White, topLeft = Offset(hx - 4.dp.toPx(), 1.dp.toPx()), size = androidx.compose.ui.geometry.Size(8.dp.toPx(), size.height - 2.dp.toPx()), style = Stroke(2.dp.toPx()))
                }

                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Alpha", style = MaterialTheme.typography.labelMedium)
                        Text("${(alpha * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                    }
                    Slider(value = alpha, onValueChange = { alpha = it }, valueRange = 0f..1f)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(currentColorInt))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(3.dp))
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            hexInput = raw
                            val clean = raw.trim()
                            if (clean.matches(Regex("^#([0-9a-fA-F]{6}|[0-9a-fA-F]{8})$"))) {
                                runCatching {
                                    val parsed = android.graphics.Color.parseColor(clean)
                                    val hsv = FloatArray(3)
                                    android.graphics.Color.colorToHSV(parsed, hsv)
                                    hue = hsv[0]
                                    sat = hsv[1]
                                    value = hsv[2]
                                    alpha = android.graphics.Color.alpha(parsed) / 255f
                                }
                            }
                        },
                        label = { Text("Hex (#AARRGGBB)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(currentArgb) }) {
                Text("Apply Color")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun InlineSlider(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(valueLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range
        )
    }
}
