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
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.StylesLibrary
import com.example.model.InlineInspectorPanel
import com.example.model.ShapeType
import com.example.model.TextAlignment
import com.example.model.VectorElement
import com.example.model.VectorStyle
import com.example.viewmodel.StudioUiState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun TextInspectorContent(
    panel: InlineInspectorPanel,
    uiState: StudioUiState,
    selected: VectorElement?,
    style: VectorStyle,
    onUpdateStyle: ((VectorStyle) -> VectorStyle) -> Unit,
    onUpdateElement: ((VectorElement) -> VectorElement) -> Unit,
    onImportCustomFont: () -> Unit,
    onImportTexture: () -> Unit
) {
    when (panel) {
        InlineInspectorPanel.TEXT_STYLES -> {
            if (selected != null && selected.type == ShapeType.TEXT) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StylesLibrary.textStyles, key = { it.id }) { preset ->
                        Surface(
                            onClick = { onUpdateElement { preset.applyTo(it) } },
                            shape = RoundedCornerShape(3.dp),
                            color = Color(preset.previewBgArgb),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.size(width = 96.dp, height = 56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (preset.previewBgArgb == 0xFFFFFFFFL || preset.previewBgArgb == 0xFFF1F5F9L) Color(0xFF0F172AL) else Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        InlineInspectorPanel.TEXT_FORMAT -> {
            if (selected != null && selected.type == ShapeType.TEXT) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selected.textBold,
                        onClick = { onUpdateElement { it.copy(textBold = !it.textBold) } },
                        leadingIcon = { Icon(Icons.Default.FormatBold, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("B") }
                    )
                    FilterChip(
                        selected = selected.textItalic,
                        onClick = { onUpdateElement { it.copy(textItalic = !it.textItalic) } },
                        leadingIcon = { Icon(Icons.Default.FormatItalic, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("I") }
                    )
                    FilterChip(
                        selected = selected.textUnderline,
                        onClick = { onUpdateElement { it.copy(textUnderline = !it.textUnderline) } },
                        leadingIcon = { Icon(Icons.Default.FormatUnderlined, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("U") }
                    )
                    TextAlignment.entries.forEach { align ->
                        val icon = when (align) {
                            TextAlignment.LEFT -> Icons.AutoMirrored.Filled.FormatAlignLeft
                            TextAlignment.CENTER -> Icons.Default.FormatAlignCenter
                            TextAlignment.RIGHT -> Icons.AutoMirrored.Filled.FormatAlignRight
                        }
                        FilterChip(
                            selected = selected.textAlign == align,
                            onClick = { onUpdateElement { it.copy(textAlign = align) } },
                            leadingIcon = { Icon(icon, null, modifier = Modifier.size(16.dp)) },
                            label = { Text(align.label) }
                        )
                    }
                }
                InlineSlider("Font Size", "${selected.fontSize.roundToInt()} px", selected.fontSize, 16f..220f) { v ->
                    onUpdateElement { it.copy(fontSize = v) }
                }
                InlineSlider("Text Padding", "${selected.textPaddingH.roundToInt()} px", selected.textPaddingH, 0f..140f) { v ->
                    onUpdateElement { it.copy(textPaddingH = v) }
                }
                InlineSlider("Kerning (Letter Space)", String.format(Locale.US, "%.1f", selected.textLetterSpacing), selected.textLetterSpacing, -1f..6f) { v ->
                    onUpdateElement { it.copy(textLetterSpacing = v) }
                }
                InlineSlider("Leading (Line Space)", String.format(Locale.US, "%.2f", selected.textLineSpacing), selected.textLineSpacing, 0.8f..2.1f) { v ->
                    onUpdateElement { it.copy(textLineSpacing = v) }
                }
            }
        }

        InlineInspectorPanel.TEXT_BG -> {
            if (selected != null && selected.type == ShapeType.TEXT) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable Text Background", style = MaterialTheme.typography.titleSmall)
                    Switch(
                        checked = selected.textBgColor != null,
                        onCheckedChange = { enabled ->
                            onUpdateElement { it.copy(textBgColor = if (enabled) 0xFF2563EBL else null) }
                        }
                    )
                }
                if (selected.textBgColor != null) {
                    InlineSwatchRow(
                        selectedArgb = selected.textBgColor,
                        allowNone = true,
                        onSelect = { col -> onUpdateElement { it.copy(textBgColor = col) } }
                    )
                    InlineSlider("Left/Right Padding", "${selected.textBgPaddingH.roundToInt()} px", selected.textBgPaddingH, 4f..90f) { v ->
                        onUpdateElement { it.copy(textBgPaddingH = v) }
                    }
                    InlineSlider("Top/Bottom Padding", "${selected.textBgPaddingV.roundToInt()} px", selected.textBgPaddingV, 2f..60f) { v ->
                        onUpdateElement { it.copy(textBgPaddingV = v) }
                    }
                    InlineSlider("Corner Radius", "${selected.textBgCornerRadius.roundToInt()} px", selected.textBgCornerRadius, 0f..80f) { v ->
                        onUpdateElement { it.copy(textBgCornerRadius = v) }
                    }
                }
            }
        }

        InlineInspectorPanel.TEXT_FONT -> {
            if (selected != null && selected.type == ShapeType.TEXT) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Font Family", style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = onImportCustomFont, modifier = Modifier.height(36.dp)) {
                        Icon(Icons.Default.FileUpload, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Upload Font")
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.installedFonts, key = { it.id }) { font ->
                        val key = font.assetFontPath ?: font.id
                        val isSelected = (selected.customFontPath ?: "sans") == key
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                onUpdateElement { it.copy(customFontPath = key, customFontName = font.displayName) }
                            },
                            label = { Text(font.displayName) }
                        )
                    }
                }
            }
        }

        InlineInspectorPanel.TEXT_CURVE -> {
            if (selected != null && selected.type == ShapeType.TEXT) {
                InlineSlider(
                    label = "Bending / Curve",
                    valueLabel = "${selected.textCurveAmount.roundToInt()}%",
                    value = selected.textCurveAmount,
                    range = -100f..100f
                ) { v ->
                    onUpdateElement { it.copy(textCurveAmount = v) }
                }
                if (selected.textCurveAmount != 0f) {
                    TextButton(onClick = { onUpdateElement { it.copy(textCurveAmount = 0f) } }) {
                        Text("Straighten Text")
                    }
                }
            }
        }

        InlineInspectorPanel.TEXT_TEXTURE -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Fill Texture", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (style.textureId != null) {
                        TextButton(onClick = { onUpdateStyle { it.copy(textureId = null) } }) {
                            Text("Clear")
                        }
                    }
                    OutlinedButton(onClick = onImportTexture, modifier = Modifier.height(36.dp)) {
                        Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Gallery Tex")
                    }
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StylesLibrary.texturePresets, key = { it.id }) { tex ->
                    val isSel = style.textureId == tex.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .clickable { onUpdateStyle { it.copy(textureId = tex.id) } }
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Brush.linearGradient(listOf(Color(tex.primaryColor), Color(tex.secondaryColor))))
                                .border(
                                    if (isSel) 2.5.dp else 1.dp,
                                    if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    RoundedCornerShape(3.dp)
                                )
                        )
                        Text(tex.label, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            if (style.textureId != null) {
                InlineSlider("Texture Scale", String.format(Locale.US, "%.2fx", style.textureScale), style.textureScale, 0.3f..3f) { v ->
                    onUpdateStyle { it.copy(textureScale = v) }
                }
            }
        }

        InlineInspectorPanel.TEXT_3D_PERSPECTIVE -> {
            if (selected != null && selected.type == ShapeType.TEXT) {
                InlineSlider("3D Extrude Depth", "${selected.textDepth3D.roundToInt()} px", selected.textDepth3D, 0f..26f) { v ->
                    onUpdateElement { it.copy(textDepth3D = v) }
                }
                InlineSlider("Perspective Skew", String.format(Locale.US, "%.2f", selected.textSkewX), selected.textSkewX, -0.6f..0.6f) { v ->
                    onUpdateElement { it.copy(textSkewX = v) }
                }
                if (selected.textDepth3D > 0f) {
                    Text("3D Extrude Color", style = MaterialTheme.typography.labelMedium)
                    InlineSwatchRow(
                        selectedArgb = selected.textDepth3DColor,
                        allowNone = false,
                        onSelect = { col -> if (col != null) onUpdateElement { it.copy(textDepth3DColor = col) } }
                    )
                }
            }
        }

        InlineInspectorPanel.ROTATE_3D -> {
            InlineSlider("3D X-Axis Tilt", "${style.rotate3dX.roundToInt()}°", style.rotate3dX, -55f..55f) { v ->
                onUpdateStyle { it.copy(rotate3dX = v) }
            }
            InlineSlider("3D Y-Axis Tilt", "${style.rotate3dY.roundToInt()}°", style.rotate3dY, -55f..55f) { v ->
                onUpdateStyle { it.copy(rotate3dY = v) }
            }
            if (style.rotate3dX != 0f || style.rotate3dY != 0f) {
                TextButton(onClick = { onUpdateStyle { it.copy(rotate3dX = 0f, rotate3dY = 0f) } }) {
                    Text("Reset 3D Angles")
                }
            }
        }

        InlineInspectorPanel.EMBOSS_INNER -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Bevel / Emboss Lighting", style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = style.embossEnabled,
                    onCheckedChange = { on -> onUpdateStyle { it.copy(embossEnabled = on) } }
                )
            }
            if (style.embossEnabled) {
                InlineSlider("Light Angle", "${style.embossLightAngle.roundToInt()}°", style.embossLightAngle, 0f..360f) { v ->
                    onUpdateStyle { it.copy(embossLightAngle = v) }
                }
                InlineSlider("Emboss Intensity", "${(style.embossIntensity * 100).roundToInt()}%", style.embossIntensity, 0.1f..1f) { v ->
                    onUpdateStyle { it.copy(embossIntensity = v) }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Inner Shadow", style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = style.innerShadow,
                    onCheckedChange = { on -> onUpdateStyle { it.copy(innerShadow = on) } }
                )
            }
            if (style.innerShadow) {
                InlineSlider("Inner Blur", "${style.innerShadowRadius.roundToInt()} px", style.innerShadowRadius, 2f..36f) { v ->
                    onUpdateStyle { it.copy(innerShadowRadius = v) }
                }
                InlineSwatchRow(
                    selectedArgb = style.innerShadowColor,
                    allowNone = false,
                    onSelect = { col -> if (col != null) onUpdateStyle { it.copy(innerShadowColor = col) } }
                )
            }
        }

        InlineInspectorPanel.SHADOW_3D_REFLECT -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("3D Floor Shadow", style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = style.shadow3dEnabled,
                    onCheckedChange = { on -> onUpdateStyle { it.copy(shadow3dEnabled = on) } }
                )
            }
            if (style.shadow3dEnabled) {
                InlineSlider("Floor Offset Y", "${style.shadow3dOffsetY.roundToInt()} px", style.shadow3dOffsetY, 0f..90f) { v ->
                    onUpdateStyle { it.copy(shadow3dOffsetY = v) }
                }
                InlineSlider("Floor Opacity", "${(style.shadow3dOpacity * 100).roundToInt()}%", style.shadow3dOpacity, 0.1f..1f) { v ->
                    onUpdateStyle { it.copy(shadow3dOpacity = v) }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Mirror Reflection", style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = style.reflectionEnabled,
                    onCheckedChange = { on -> onUpdateStyle { it.copy(reflectionEnabled = on) } }
                )
            }
            if (style.reflectionEnabled) {
                InlineSlider("Reflection Gap", "${style.reflectionGap.roundToInt()} px", style.reflectionGap, 0f..60f) { v ->
                    onUpdateStyle { it.copy(reflectionGap = v) }
                }
                InlineSlider("Reflection Opacity", "${(style.reflectionOpacity * 100).roundToInt()}%", style.reflectionOpacity, 0.1f..0.9f) { v ->
                    onUpdateStyle { it.copy(reflectionOpacity = v) }
                }
            }
        }

        else -> {}
    }
}
