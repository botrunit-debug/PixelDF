package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.ShapeLibraryItem
import com.example.data.VectorStickerPreset
import com.example.model.BooleanOp
import com.example.model.CanvasEffects
import com.example.model.InlineInspectorPanel
import com.example.model.VectorElement
import com.example.model.VectorStyle
import com.example.viewmodel.AlignTarget
import com.example.viewmodel.StudioUiState

@Composable
fun InlineInspectorBody(
    uiState: StudioUiState,
    onUpdateStyle: ((VectorStyle) -> VectorStyle) -> Unit,
    onUpdateElement: ((VectorElement) -> VectorElement) -> Unit,
    onUpdateCanvasEffects: ((CanvasEffects) -> CanvasEffects) -> Unit,
    onNudge: (Float, Float) -> Unit,
    onAlign: (AlignTarget) -> Unit,
    onAddShapeItem: (ShapeLibraryItem) -> Unit,
    onAddSticker: (VectorStickerPreset) -> Unit,
    onImportCustomFont: () -> Unit,
    onImportTexture: () -> Unit,
    onResizeArtboard: (Float, Float) -> Unit,
    onSetArtboardBg: (Long, Long?, Boolean, Boolean) -> Unit,
    onSetGridDivisions: (Int) -> Unit,
    onToggleSnap: () -> Unit,
    onApplyBoolean: (BooleanOp) -> Unit,
    onToggleMultiSelect: () -> Unit,
    onFitZoom: () -> Unit,
    onAutoRemoveBg: () -> Unit
) {
    val style = uiState.primarySelectedElement?.style ?: uiState.activeStyle
    val selected = uiState.primarySelectedElement
    val panel = uiState.activeInlinePanel

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (panel) {
            InlineInspectorPanel.TEXT_STYLES,
            InlineInspectorPanel.TEXT_FORMAT,
            InlineInspectorPanel.TEXT_BG,
            InlineInspectorPanel.TEXT_FONT,
            InlineInspectorPanel.TEXT_CURVE,
            InlineInspectorPanel.TEXT_TEXTURE,
            InlineInspectorPanel.TEXT_3D_PERSPECTIVE,
            InlineInspectorPanel.ROTATE_3D,
            InlineInspectorPanel.EMBOSS_INNER,
            InlineInspectorPanel.SHADOW_3D_REFLECT -> {
                TextInspectorContent(
                    panel = panel,
                    uiState = uiState,
                    selected = selected,
                    style = style,
                    onUpdateStyle = onUpdateStyle,
                    onUpdateElement = onUpdateElement,
                    onImportCustomFont = onImportCustomFont,
                    onImportTexture = onImportTexture
                )
            }

            InlineInspectorPanel.COLOR,
            InlineInspectorPanel.GRADIENT,
            InlineInspectorPanel.STROKE,
            InlineInspectorPanel.SHADOW,
            InlineInspectorPanel.OPACITY,
            InlineInspectorPanel.RADIUS_SHAPE,
            InlineInspectorPanel.SHAPE_LIBRARY,
            InlineInspectorPanel.ARROW_PROPS,
            InlineInspectorPanel.IMAGE_ADJUST,
            InlineInspectorPanel.IMAGE_CROP,
            InlineInspectorPanel.ERASE_COLOR,
            InlineInspectorPanel.BLEND_MASK,
            InlineInspectorPanel.STICKERS -> {
                VectorInspectorContent(
                    panel = panel,
                    selected = selected,
                    style = style,
                    onUpdateStyle = onUpdateStyle,
                    onUpdateElement = onUpdateElement,
                    onAddShapeItem = onAddShapeItem,
                    onAddSticker = onAddSticker,
                    onAutoRemoveBg = onAutoRemoveBg
                )
            }

            InlineInspectorPanel.POSITION_NUDGE,
            InlineInspectorPanel.TRANSFORM_NUMERIC,
            InlineInspectorPanel.ALIGN,
            InlineInspectorPanel.ROTATE_FLIP,
            InlineInspectorPanel.CANVAS_SIZE,
            InlineInspectorPanel.CANVAS_BG,
            InlineInspectorPanel.CANVAS_FX,
            InlineInspectorPanel.BOOLEAN_OPS,
            InlineInspectorPanel.GRID_SETTINGS -> {
                CanvasAndTransformInspectorContent(
                    panel = panel,
                    uiState = uiState,
                    selected = selected,
                    style = style,
                    onUpdateStyle = onUpdateStyle,
                    onUpdateElement = onUpdateElement,
                    onUpdateCanvasEffects = onUpdateCanvasEffects,
                    onNudge = onNudge,
                    onAlign = onAlign,
                    onResizeArtboard = onResizeArtboard,
                    onSetArtboardBg = onSetArtboardBg,
                    onSetGridDivisions = onSetGridDivisions,
                    onToggleSnap = onToggleSnap,
                    onApplyBoolean = onApplyBoolean,
                    onToggleMultiSelect = onToggleMultiSelect,
                    onFitZoom = onFitZoom
                )
            }

            InlineInspectorPanel.NONE -> {}
        }
    }
}

fun inspectorPanelTitle(panel: InlineInspectorPanel): String = when (panel) {
    InlineInspectorPanel.NONE -> ""
    InlineInspectorPanel.COLOR -> "Fill Color & Spectrum"
    InlineInspectorPanel.GRADIENT -> "2-Stop Gradient"
    InlineInspectorPanel.STROKE -> "Outline Stroke & Dashes"
    InlineInspectorPanel.SHADOW -> "Drop Shadow"
    InlineInspectorPanel.OPACITY -> "Object Opacity"
    InlineInspectorPanel.RADIUS_SHAPE -> "Shape Geometry"
    InlineInspectorPanel.POSITION_NUDGE -> "Precision Position"
    InlineInspectorPanel.ALIGN -> "Relative Alignment"
    InlineInspectorPanel.ROTATE_FLIP -> "Rotate & Mirror"
    InlineInspectorPanel.TRANSFORM_NUMERIC -> "Illustrator Transform (X/Y/W/H)"
    InlineInspectorPanel.TEXT_STYLES -> "1-Tap Text Styles"
    InlineInspectorPanel.TEXT_FORMAT -> "Typography, Align & Spacing"
    InlineInspectorPanel.TEXT_BG -> "Text Background & Padding"
    InlineInspectorPanel.TEXT_FONT -> "Font Family & Custom .TTF"
    InlineInspectorPanel.TEXT_CURVE -> "Curved Text Path"
    InlineInspectorPanel.TEXT_TEXTURE -> "Fill Texture Shader"
    InlineInspectorPanel.TEXT_3D_PERSPECTIVE -> "3D Extrusion & Perspective"
    InlineInspectorPanel.ROTATE_3D -> "3D Perspective Rotate (X / Y)"
    InlineInspectorPanel.EMBOSS_INNER -> "Emboss & Inner Shadow"
    InlineInspectorPanel.SHADOW_3D_REFLECT -> "3D Floor Shadow & Reflection"
    InlineInspectorPanel.BLEND_MASK -> "Blend Mode & Clipping Mask"
    InlineInspectorPanel.STICKERS -> "Vector Stickers"
    InlineInspectorPanel.SHAPE_LIBRARY -> "Shapes Library"
    InlineInspectorPanel.ARROW_PROPS -> "Parametric Arrow"
    InlineInspectorPanel.IMAGE_ADJUST -> "Image Color Adjustments"
    InlineInspectorPanel.IMAGE_CROP -> "Crop & Trim Image"
    InlineInspectorPanel.ERASE_COLOR -> "Background Remove Tool"
    InlineInspectorPanel.CANVAS_SIZE -> "Canvas Size & Physical Units"
    InlineInspectorPanel.CANVAS_BG -> "Canvas Background"
    InlineInspectorPanel.CANVAS_FX -> "Canvas Color & FX"
    InlineInspectorPanel.BOOLEAN_OPS -> "Pathfinder Combine"
    InlineInspectorPanel.GRID_SETTINGS -> "Grid & Magnet Snap"
}
