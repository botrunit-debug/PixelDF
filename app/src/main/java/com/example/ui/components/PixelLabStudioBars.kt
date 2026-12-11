package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AlignHorizontalCenter
import androidx.compose.material.icons.filled.AlignVerticalCenter
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Hexagon
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Texture
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.Tonality
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Vignette
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.ShapeLibraryItem
import com.example.data.TemplateFactory
import com.example.data.VectorStickerPreset
import com.example.engine.PngExporter
import com.example.model.BooleanOp
import com.example.model.CanvasEffects
import com.example.model.EditorTool
import com.example.model.InlineInspectorPanel
import com.example.model.ShapeType
import com.example.model.StudioDockTab
import com.example.model.VectorDocument
import com.example.model.VectorElement
import com.example.model.VectorStyle
import com.example.ui.theme.PixelBlueHeader
import com.example.viewmodel.AlignTarget
import com.example.viewmodel.StudioUiState
import kotlin.math.min

import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoNotDisturbOn

@Composable
fun PixelLabBottomNavigationDock(
    uiState: StudioUiState,
    onSelectTab: (StudioDockTab) -> Unit,
    onSelectTool: (EditorTool) -> Unit,
    onToggleInlinePanel: (InlineInspectorPanel) -> Unit,
    onConvertToPath: () -> Unit,
    onToggleSnap: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onUndoPenPoint: () -> Unit,
    onFinishPenPath: (Boolean) -> Unit,
    onToggleNodeSmooth: () -> Unit,
    onOpenJoinMenuForSelected: () -> Unit,
    onInsertMidpointNode: () -> Unit,
    onTogglePathClosed: () -> Unit,
    onDeleteNode: () -> Unit,
    onSplitPathAtNode: () -> Unit,
    onJoinOpenPaths: () -> Unit,
    onRevertToPen: () -> Unit,
    onTogglePenDefaultSmooth: () -> Unit,
    onTogglePenConstrainAngle: () -> Unit,
    onTogglePenBreakSymmetry: () -> Unit,
    onTogglePenAutoAddDelete: () -> Unit,
    onOpenSvgPathData: () -> Unit,
    onEnterShapeBuilder: () -> Unit,
    onToggleShapeBuilderDelete: () -> Unit,
    onToggleShapeBuilderIntersections: () -> Unit,
    onApplyShapeBuilder: () -> Unit,
    onCancelShapeBuilder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = uiState.primarySelectedElement
    val hasPenDraft = uiState.penDraftNodes.isNotEmpty()
    val sbActive = uiState.shapeBuilder.isActive
    val isPenToolFamily = uiState.activeTool in setOf(
        EditorTool.PEN,
        EditorTool.NODE_EDIT,
        EditorTool.CONVERT_ANCHOR,
        EditorTool.SMOOTH_PATH,
        EditorTool.ERASE_PATH
    )
    val showBezierBar = !sbActive && (hasPenDraft || isPenToolFamily || selected?.type == ShapeType.PATH)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.Bottom
    ) {
        AnimatedVisibility(
            visible = uiState.settings.showGrid && !hasPenDraft,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = PixelBlueHeader,
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onToggleSnap,
                            shape = RoundedCornerShape(2.dp),
                            color = if (uiState.settings.snapToGrid) Color.White.copy(alpha = 0.24f) else Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = "Magnet snap", tint = Color.White, modifier = Modifier.size(16.dp))
                                Text(
                                    if (uiState.settings.snapToGrid) "Snap ON" else "Snap OFF",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                        Surface(
                            onClick = { onToggleInlinePanel(InlineInspectorPanel.GRID_SETTINGS) },
                            shape = RoundedCornerShape(2.dp),
                            color = Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = "Grid settings", tint = Color.White, modifier = Modifier.size(16.dp))
                                Text("${uiState.settings.gridDivisions}×${uiState.settings.gridDivisions}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = sbActive,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            val sb = uiState.shapeBuilder
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                    .testTag("shape_builder_toolbar"),
                shape = RoundedCornerShape(3.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Hub,
                                contentDescription = "Shape Builder",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Shape Builder",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(2.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${sb.regions.size} regions",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = if (sb.deleteMode) "Tap/drag to remove" else "Drag to merge • Hold for color",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SquareMiniButton(
                            label = "Merge ⊕",
                            icon = Icons.Default.AddCircle,
                            highlighted = !sb.deleteMode,
                            onClick = { if (sb.deleteMode) onToggleShapeBuilderDelete() }
                        )
                        SquareMiniButton(
                            label = "Delete ⊖",
                            icon = Icons.Default.DoNotDisturbOn,
                            highlighted = sb.deleteMode,
                            onClick = { if (!sb.deleteMode) onToggleShapeBuilderDelete() }
                        )
                        SquareMiniButton(
                            label = "Dots (${sb.intersections.size})",
                            icon = Icons.Default.GridOn,
                            highlighted = sb.showIntersections,
                            onClick = onToggleShapeBuilderIntersections
                        )
                        SquareMiniButton(
                            label = "Apply ✓",
                            icon = Icons.Default.Check,
                            highlighted = true,
                            onClick = onApplyShapeBuilder
                        )
                        SquareMiniButton(
                            label = "Cancel ✗",
                            icon = Icons.Default.Close,
                            onClick = onCancelShapeBuilder
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showBezierBar,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                    .testTag("bezier_pen_toolbar"),
                shape = RoundedCornerShape(3.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Row 1: Core Illustrator Pen & Path Tools (Pen | Direct Select | Convert | Smooth | Eraser | Join | Split | Undo | Redo | SVG)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SquareMiniButton(
                            label = "Pen",
                            icon = Icons.Default.Timeline,
                            highlighted = uiState.activeTool == EditorTool.PEN,
                            onClick = { onSelectTool(EditorTool.PEN) }
                        )
                        SquareMiniButton(
                            label = "Direct",
                            icon = Icons.Default.NearMe,
                            highlighted = uiState.activeTool == EditorTool.NODE_EDIT,
                            onClick = { onSelectTool(EditorTool.NODE_EDIT) }
                        )
                        SquareMiniButton(
                            label = "Convert",
                            icon = Icons.Default.SwapHoriz,
                            highlighted = uiState.activeTool == EditorTool.CONVERT_ANCHOR,
                            onClick = { onSelectTool(EditorTool.CONVERT_ANCHOR) }
                        )
                        SquareMiniButton(
                            label = "Smooth",
                            icon = Icons.Default.Gesture,
                            highlighted = uiState.activeTool == EditorTool.SMOOTH_PATH,
                            onClick = { onSelectTool(EditorTool.SMOOTH_PATH) }
                        )
                        SquareMiniButton(
                            label = "Eraser",
                            icon = Icons.Default.Backspace,
                            highlighted = uiState.activeTool == EditorTool.ERASE_PATH,
                            onClick = { onSelectTool(EditorTool.ERASE_PATH) }
                        )
                        SquareMiniButton(
                            label = "Join",
                            icon = Icons.Default.Link,
                            onClick = onJoinOpenPaths
                        )
                        if (uiState.selectedNodeId != null) {
                            SquareMiniButton(
                                label = "Split",
                                icon = Icons.Default.ContentCut,
                                onClick = onSplitPathAtNode
                            )
                        }
                        SquareMiniButton(
                            label = "Undo",
                            icon = Icons.AutoMirrored.Filled.Undo,
                            onClick = if (hasPenDraft) onUndoPenPoint else onUndo
                        )
                        SquareMiniButton(
                            label = "Redo",
                            icon = Icons.AutoMirrored.Filled.Redo,
                            onClick = onRedo
                        )
                        SquareMiniButton(
                            label = "SVG",
                            icon = Icons.Default.Code,
                            onClick = onOpenSvgPathData
                        )
                        SquareMiniButton(
                            label = "Shape Builder",
                            icon = Icons.Default.Hub,
                            highlighted = uiState.shapeBuilder.isActive,
                            onClick = onEnterShapeBuilder
                        )
                    }

                    // Row 2: Modifiers (Corner/Smooth default, 45° Constrain, Break Sym, Snap, Auto +/-) + Node/Draft actions
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasPenDraft) {
                            SquareMiniButton(
                                label = "Close Path",
                                icon = Icons.Default.Check,
                                highlighted = uiState.penDraftNodes.size >= 3,
                                onClick = { onFinishPenPath(true) }
                            )
                            SquareMiniButton(
                                label = "Finish Open",
                                icon = Icons.Default.Timeline,
                                onClick = { onFinishPenPath(false) }
                            )
                        } else if (selected?.type == ShapeType.PATH) {
                            SquareMiniButton(
                                label = "Revert Pen",
                                icon = Icons.Default.Edit,
                                highlighted = true,
                                onClick = onRevertToPen
                            )
                            SquareMiniButton("+ Node", Icons.Default.AddCircleOutline, onClick = onInsertMidpointNode)
                            SquareMiniButton(
                                label = if (selected.closed) "Open Path" else "Close Path",
                                icon = Icons.Default.Timeline,
                                onClick = onTogglePathClosed
                            )
                            if (uiState.selectedNodeId != null) {
                                SquareMiniButton("Join Menu", Icons.Default.SwapHoriz, highlighted = true, onClick = onOpenJoinMenuForSelected)
                                SquareMiniButton("Corner/Smooth", Icons.Default.Gesture, onClick = onToggleNodeSmooth)
                                SquareMiniButton("Del Node", Icons.Default.DeleteOutline, onClick = onDeleteNode)
                            }
                        } else if (selected != null && selected.type != ShapeType.TEXT && selected.type != ShapeType.IMAGE) {
                            SquareMiniButton("Convert to Bezier", Icons.Default.AutoFixHigh, highlighted = true, onClick = onConvertToPath)
                        }

                        SquareMiniButton(
                            label = if (uiState.penConfig.defaultSmooth) "New: Smooth" else "New: Corner",
                            icon = Icons.Default.Gesture,
                            highlighted = uiState.penConfig.defaultSmooth,
                            onClick = onTogglePenDefaultSmooth
                        )
                        SquareMiniButton(
                            label = "45° Lock",
                            icon = Icons.Default.Straighten,
                            highlighted = uiState.penConfig.constrainAngle,
                            onClick = onTogglePenConstrainAngle
                        )
                        SquareMiniButton(
                            label = "Break Sym",
                            icon = Icons.Default.ContentCut,
                            highlighted = uiState.penConfig.breakHandleSymmetry,
                            onClick = onTogglePenBreakSymmetry
                        )
                        SquareMiniButton(
                            label = "Snap",
                            icon = Icons.Default.GridOn,
                            highlighted = uiState.settings.snapToGrid,
                            onClick = onToggleSnap
                        )
                        SquareMiniButton(
                            label = "Auto +/-",
                            icon = Icons.Default.AddCircleOutline,
                            highlighted = uiState.penConfig.autoAddDeleteAnchor,
                            onClick = onTogglePenAutoAddDelete
                        )
                        SquareMiniButton(
                            label = "Stroke",
                            icon = Icons.Default.BorderColor,
                            onClick = { onToggleInlinePanel(InlineInspectorPanel.STROKE) }
                        )
                        SquareMiniButton(
                            label = "Color",
                            icon = Icons.Default.FormatColorFill,
                            onClick = { onToggleInlinePanel(InlineInspectorPanel.COLOR) }
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(0.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StudioDockTab.entries.forEach { tab ->
                    val active = uiState.activeTab == tab && uiState.tabPopupVisible
                    val icon = when (tab) {
                        StudioDockTab.LAYERS -> Icons.Default.Layers
                        StudioDockTab.TEXT -> Icons.Default.Title
                        StudioDockTab.SHAPES -> Icons.Default.Hexagon
                        StudioDockTab.EFFECTS -> Icons.Default.AutoFixHigh
                        StudioDockTab.PROJECTS -> Icons.Default.FolderOpen
                    }
                    Surface(
                        onClick = { onSelectTab(tab) },
                        shape = RoundedCornerShape(3.dp),
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("dock_tab_${tab.name.lowercase()}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                modifier = Modifier.size(20.dp),
                                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PixelLabFloatingPopupOverlay(
    uiState: StudioUiState,
    onClosePopup: () -> Unit,
    onBackToTabTools: () -> Unit,
    onToggleInlinePanel: (InlineInspectorPanel) -> Unit,
    onToggleLayersDrawer: () -> Unit,
    onMergeLayers: () -> Unit,
    onSelectTool: (EditorTool) -> Unit,
    onOpenProjects: () -> Unit,
    onOpenDocument: (VectorDocument) -> Unit,
    onAddText: () -> Unit,
    onEditSelectedText: () -> Unit,
    onAddShapeItem: (ShapeLibraryItem) -> Unit,
    onAddSticker: (VectorStickerPreset) -> Unit,
    onAddImageLayer: () -> Unit,
    onTakeCameraPhoto: () -> Unit,
    onUseGalleryBg: () -> Unit,
    onImportCustomFont: () -> Unit,
    onOpenFontPicker: () -> Unit,
    onImportTexture: () -> Unit,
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
    onConvertToPath: () -> Unit,
    onDuplicateSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onMoveSelectedLayer: (Boolean) -> Unit,
    onToggleGrid: () -> Unit,
    onToggleTheme: () -> Unit,
    onImportSvg: () -> Unit,
    onTracePhoto: () -> Unit,
    onFitZoom: () -> Unit,
    onJoinOpenPaths: () -> Unit,
    onOpenSvgPathData: () -> Unit,
    onEnterShapeBuilder: () -> Unit,
    onOpenOnlineImage: () -> Unit,
    onOpenBgRemove: () -> Unit,
    onAutoRemoveBg: () -> Unit,
    onOpenQuotes: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!uiState.tabPopupVisible && uiState.activeInlinePanel == InlineInspectorPanel.NONE) return

    val showingInspector = uiState.activeInlinePanel != InlineInspectorPanel.NONE
    val title = if (showingInspector) {
        inspectorPanelTitle(uiState.activeInlinePanel)
    } else {
        when (uiState.activeTab) {
            StudioDockTab.LAYERS -> "Layers & Canvas Tools"
            StudioDockTab.TEXT -> "Text Studio Tools"
            StudioDockTab.SHAPES -> "Shapes, Pen & Image Tools"
            StudioDockTab.EFFECTS -> "Effects & Blend Tools"
            StudioDockTab.PROJECTS -> "My Projects (.PLP)"
        }
    }

    DraggableResizablePopup(
        title = title,
        showBackButton = showingInspector,
        onBack = onBackToTabTools,
        onClose = onClosePopup,
        modifier = modifier
    ) { isVertical, _, popupHeight ->
        if (showingInspector) {
            InlineInspectorBody(
                uiState = uiState,
                onUpdateStyle = onUpdateStyle,
                onUpdateElement = onUpdateElement,
                onUpdateCanvasEffects = onUpdateCanvasEffects,
                onNudge = onNudge,
                onAlign = onAlign,
                onAddShapeItem = onAddShapeItem,
                onAddSticker = onAddSticker,
                onImportCustomFont = onImportCustomFont,
                onImportTexture = onImportTexture,
                onResizeArtboard = onResizeArtboard,
                onSetArtboardBg = onSetArtboardBg,
                onSetGridDivisions = onSetGridDivisions,
                onToggleSnap = onToggleSnap,
                onApplyBoolean = onApplyBoolean,
                onToggleMultiSelect = onToggleMultiSelect,
                onFitZoom = onFitZoom,
                onAutoRemoveBg = onAutoRemoveBg
            )
        } else {
            val isTextSelected = uiState.primarySelectedElement?.type == ShapeType.TEXT
            val sel = uiState.primarySelectedElement

            when (uiState.activeTab) {
                StudioDockTab.LAYERS -> {
                    val tools = buildList {
                        add(FloatingToolSpec("Layers List", Icons.Default.Layers, highlighted = true, onClick = onToggleLayersDrawer))
                        add(FloatingToolSpec("Merge Layers", Icons.Default.MergeType, onClick = onMergeLayers))
                        if (uiState.selectedIds.isNotEmpty()) {
                            add(FloatingToolSpec("To Front", Icons.Default.KeyboardArrowUp, onClick = { onMoveSelectedLayer(true) }))
                            add(FloatingToolSpec("To Back", Icons.Default.KeyboardArrowDown, onClick = { onMoveSelectedLayer(false) }))
                            add(FloatingToolSpec("Opacity", Icons.Default.Opacity, onClick = { onToggleInlinePanel(InlineInspectorPanel.OPACITY) }))
                            add(FloatingToolSpec("Copy", Icons.Default.ContentCopy, onClick = onDuplicateSelected))
                            add(FloatingToolSpec("Delete", Icons.Default.DeleteOutline, danger = true, onClick = onDeleteSelected))
                        }
                        add(FloatingToolSpec("Canvas Size", Icons.Default.AspectRatio, onClick = { onToggleInlinePanel(InlineInspectorPanel.CANVAS_SIZE) }))
                        add(FloatingToolSpec("BG Color", Icons.Default.Palette, onClick = { onToggleInlinePanel(InlineInspectorPanel.CANVAS_BG) }))
                        add(FloatingToolSpec("Gallery BG", Icons.Default.PhotoLibrary, onClick = onUseGalleryBg))
                        add(FloatingToolSpec("Grid", Icons.Default.GridOn, active = uiState.settings.showGrid, onClick = onToggleGrid))
                        add(FloatingToolSpec("Snap", Icons.Default.Tune, active = uiState.settings.snapToGrid, onClick = onToggleSnap))
                        add(FloatingToolSpec("Fit View", Icons.Default.FitScreen, onClick = onFitZoom))
                        add(
                            FloatingToolSpec(
                                label = if (uiState.settings.darkChrome) "Light UI" else "Dark UI",
                                icon = if (uiState.settings.darkChrome) Icons.Default.LightMode else Icons.Default.DarkMode,
                                onClick = onToggleTheme
                            )
                        )
                    }
                    AdaptiveFloatingToolsLayout(
                        isVertical = isVertical,
                        popupHeight = popupHeight,
                        tools = tools
                    )
                }

                StudioDockTab.TEXT -> {
                    val tools = buildList {
                        add(FloatingToolSpec("Add Text", Icons.Default.Add, highlighted = true, onClick = onAddText, tag = "ribbon_add_text"))
                        add(FloatingToolSpec("Font", Icons.Default.FontDownload, highlighted = true, onClick = onOpenFontPicker, tag = "ribbon_font_picker"))
                        add(FloatingToolSpec("Quotes", Icons.Default.FormatQuote, onClick = onOpenQuotes, tag = "ribbon_quotes"))
                        if (isTextSelected) {
                            add(FloatingToolSpec("Edit", Icons.Default.Edit, onClick = onEditSelectedText, tag = "ribbon_edit_text"))
                            add(FloatingToolSpec("Styles", Icons.Default.Style, onClick = { onToggleInlinePanel(InlineInspectorPanel.TEXT_STYLES) }))
                            add(FloatingToolSpec("Size/Style", Icons.Default.FormatSize, onClick = { onToggleInlinePanel(InlineInspectorPanel.TEXT_FORMAT) }))
                            add(FloatingToolSpec("Text BG", Icons.Default.Wallpaper, onClick = { onToggleInlinePanel(InlineInspectorPanel.TEXT_BG) }))
                            add(FloatingToolSpec("Curve", Icons.Default.Gesture, onClick = { onToggleInlinePanel(InlineInspectorPanel.TEXT_CURVE) }))
                            add(FloatingToolSpec("3D Text", Icons.Default.ViewInAr, onClick = { onToggleInlinePanel(InlineInspectorPanel.TEXT_3D_PERSPECTIVE) }))
                            add(FloatingToolSpec("3D Rotate", Icons.Default.ViewInAr, onClick = { onToggleInlinePanel(InlineInspectorPanel.ROTATE_3D) }))
                            add(FloatingToolSpec("Emboss", Icons.Default.Tonality, onClick = { onToggleInlinePanel(InlineInspectorPanel.EMBOSS_INNER) }))
                            add(FloatingToolSpec("3D Shadow", Icons.Default.BlurOn, onClick = { onToggleInlinePanel(InlineInspectorPanel.SHADOW_3D_REFLECT) }))
                        }
                        add(FloatingToolSpec("Color", Icons.Default.FormatColorFill, onClick = { onToggleInlinePanel(InlineInspectorPanel.COLOR) }, tag = "ribbon_color"))
                        add(FloatingToolSpec("Gradient", Icons.Default.Gradient, onClick = { onToggleInlinePanel(InlineInspectorPanel.GRADIENT) }))
                        add(FloatingToolSpec("Texture", Icons.Default.Texture, onClick = { onToggleInlinePanel(InlineInspectorPanel.TEXT_TEXTURE) }))
                        add(FloatingToolSpec("Stroke", Icons.Default.BorderColor, onClick = { onToggleInlinePanel(InlineInspectorPanel.STROKE) }))
                        add(FloatingToolSpec("Shadow", Icons.Default.BlurOn, onClick = { onToggleInlinePanel(InlineInspectorPanel.SHADOW) }))
                        add(FloatingToolSpec("Position", Icons.Default.OpenWith, onClick = { onToggleInlinePanel(InlineInspectorPanel.POSITION_NUDGE) }))
                        add(FloatingToolSpec("Align", Icons.Default.AlignHorizontalCenter, onClick = { onToggleInlinePanel(InlineInspectorPanel.ALIGN) }))
                        if (isTextSelected) {
                            add(FloatingToolSpec("Opacity", Icons.Default.Opacity, onClick = { onToggleInlinePanel(InlineInspectorPanel.OPACITY) }))
                            add(FloatingToolSpec("Rotate", Icons.AutoMirrored.Filled.RotateRight, onClick = { onToggleInlinePanel(InlineInspectorPanel.ROTATE_FLIP) }))
                            add(FloatingToolSpec("Mask", Icons.Default.Layers, onClick = { onToggleInlinePanel(InlineInspectorPanel.BLEND_MASK) }))
                            add(FloatingToolSpec("To Front", Icons.Default.KeyboardArrowUp, onClick = { onMoveSelectedLayer(true) }))
                            add(FloatingToolSpec("To Back", Icons.Default.KeyboardArrowDown, onClick = { onMoveSelectedLayer(false) }))
                            add(FloatingToolSpec("Copy", Icons.Default.ContentCopy, onClick = onDuplicateSelected))
                            add(FloatingToolSpec("Delete", Icons.Default.DeleteOutline, danger = true, onClick = onDeleteSelected))
                        }
                    }
                    AdaptiveFloatingToolsLayout(
                        isVertical = isVertical,
                        popupHeight = popupHeight,
                        tools = tools
                    )
                }

                StudioDockTab.SHAPES -> {
                    val tools = buildList {
                        add(FloatingToolSpec("Select", Icons.Default.NearMe, active = uiState.activeTool == EditorTool.SELECT, onClick = { onSelectTool(EditorTool.SELECT) }, tag = "tool_select"))
                        add(FloatingToolSpec("Shapes", Icons.Default.Category, highlighted = true, onClick = { onToggleInlinePanel(InlineInspectorPanel.SHAPE_LIBRARY) }, tag = "ribbon_shapes"))
                        add(FloatingToolSpec("Stickers", Icons.Default.AutoAwesome, onClick = { onToggleInlinePanel(InlineInspectorPanel.STICKERS) }, tag = "ribbon_stickers"))
                        add(FloatingToolSpec("Gallery Img", Icons.Default.PhotoLibrary, highlighted = true, onClick = onAddImageLayer, tag = "ribbon_import_img"))
                        add(FloatingToolSpec("Online Img", Icons.Default.CloudDownload, highlighted = true, onClick = onOpenOnlineImage, tag = "ribbon_online_img"))
                        add(FloatingToolSpec("BG Remove", Icons.Default.AutoFixHigh, highlighted = sel?.type == ShapeType.IMAGE, onClick = onOpenBgRemove, tag = "tool_bg_remove"))
                        add(FloatingToolSpec("Camera", Icons.Default.PhotoCamera, onClick = onTakeCameraPhoto, tag = "ribbon_camera_img"))
                        add(FloatingToolSpec("Pen Tool", Icons.Default.Timeline, active = uiState.activeTool == EditorTool.PEN, onClick = { onSelectTool(EditorTool.PEN) }, tag = "tool_pen"))
                        add(FloatingToolSpec("Direct Sel", Icons.Default.NearMe, active = uiState.activeTool == EditorTool.NODE_EDIT, onClick = { onSelectTool(EditorTool.NODE_EDIT) }, tag = "tool_node_edit"))
                        add(FloatingToolSpec("Convert", Icons.Default.SwapHoriz, active = uiState.activeTool == EditorTool.CONVERT_ANCHOR, onClick = { onSelectTool(EditorTool.CONVERT_ANCHOR) }))
                        add(FloatingToolSpec("Smooth", Icons.Default.Gesture, active = uiState.activeTool == EditorTool.SMOOTH_PATH, onClick = { onSelectTool(EditorTool.SMOOTH_PATH) }))
                        add(FloatingToolSpec("Path Erase", Icons.Default.Backspace, active = uiState.activeTool == EditorTool.ERASE_PATH, onClick = { onSelectTool(EditorTool.ERASE_PATH) }))
                        add(FloatingToolSpec("Join Paths", Icons.Default.Link, onClick = onJoinOpenPaths))
                        add(FloatingToolSpec("SVG Path", Icons.Default.Code, onClick = onOpenSvgPathData))
                        add(FloatingToolSpec("Draw", Icons.Default.Brush, active = uiState.activeTool == EditorTool.PENCIL, onClick = { onSelectTool(EditorTool.PENCIL) }, tag = "tool_pencil"))
                        add(FloatingToolSpec("Arrow", Icons.AutoMirrored.Filled.ArrowForward, active = uiState.activeTool == EditorTool.ARROW, onClick = { onSelectTool(EditorTool.ARROW) }))
                        if (sel?.type == ShapeType.ARROW) {
                            add(FloatingToolSpec("Arrow Caps", Icons.AutoMirrored.Filled.ArrowForward, onClick = { onToggleInlinePanel(InlineInspectorPanel.ARROW_PROPS) }))
                        }
                        if (sel?.type == ShapeType.IMAGE) {
                            add(FloatingToolSpec("Crop", Icons.Default.Crop, onClick = { onToggleInlinePanel(InlineInspectorPanel.IMAGE_CROP) }))
                            add(FloatingToolSpec("Img Filters", Icons.Default.Tune, onClick = { onToggleInlinePanel(InlineInspectorPanel.IMAGE_ADJUST) }))
                        }
                        add(FloatingToolSpec("Color", Icons.Default.FormatColorFill, onClick = { onToggleInlinePanel(InlineInspectorPanel.COLOR) }))
                        add(FloatingToolSpec("Gradient", Icons.Default.Gradient, onClick = { onToggleInlinePanel(InlineInspectorPanel.GRADIENT) }))
                        add(FloatingToolSpec("Stroke", Icons.Default.BorderColor, onClick = { onToggleInlinePanel(InlineInspectorPanel.STROKE) }))
                        add(FloatingToolSpec("Geometry", Icons.Default.RoundedCorner, onClick = { onToggleInlinePanel(InlineInspectorPanel.RADIUS_SHAPE) }))
                        add(FloatingToolSpec("Transform", Icons.Default.Transform, onClick = { onToggleInlinePanel(InlineInspectorPanel.TRANSFORM_NUMERIC) }))
                        add(FloatingToolSpec("Shape Builder", Icons.Default.Hub, active = uiState.shapeBuilder.isActive, highlighted = true, onClick = onEnterShapeBuilder, tag = "tool_shape_builder"))
                        add(FloatingToolSpec("Combine", Icons.Default.MergeType, onClick = { onToggleInlinePanel(InlineInspectorPanel.BOOLEAN_OPS) }))
                        add(FloatingToolSpec("Trace Photo", Icons.Default.AutoAwesome, onClick = onTracePhoto))
                        if (sel != null && sel.type != ShapeType.PATH && sel.type != ShapeType.TEXT && sel.type != ShapeType.IMAGE) {
                            add(FloatingToolSpec("To Nodes", Icons.Default.AutoFixHigh, onClick = onConvertToPath))
                        }
                        if (uiState.selectedIds.isNotEmpty()) {
                            add(FloatingToolSpec("Opacity", Icons.Default.Opacity, onClick = { onToggleInlinePanel(InlineInspectorPanel.OPACITY) }))
                            add(FloatingToolSpec("To Front", Icons.Default.KeyboardArrowUp, onClick = { onMoveSelectedLayer(true) }))
                            add(FloatingToolSpec("To Back", Icons.Default.KeyboardArrowDown, onClick = { onMoveSelectedLayer(false) }))
                            add(FloatingToolSpec("Copy", Icons.Default.ContentCopy, onClick = onDuplicateSelected))
                            add(FloatingToolSpec("Delete", Icons.Default.DeleteOutline, danger = true, onClick = onDeleteSelected))
                        }
                        add(FloatingToolSpec("Pan", Icons.Default.PanTool, active = uiState.activeTool == EditorTool.HAND, onClick = { onSelectTool(EditorTool.HAND) }))
                    }
                    AdaptiveFloatingToolsLayout(
                        isVertical = isVertical,
                        popupHeight = popupHeight,
                        tools = tools
                    )
                }

                StudioDockTab.EFFECTS -> {
                    val tools = buildList {
                        add(FloatingToolSpec("Shadow", Icons.Default.BlurOn, onClick = { onToggleInlinePanel(InlineInspectorPanel.SHADOW) }))
                        add(FloatingToolSpec("BG Remove", Icons.Default.AutoFixHigh, onClick = onOpenBgRemove))
                        if (sel?.type == ShapeType.IMAGE) {
                            add(FloatingToolSpec("Img Filters", Icons.Default.Tune, highlighted = true, onClick = { onToggleInlinePanel(InlineInspectorPanel.IMAGE_ADJUST) }))
                        }
                        add(FloatingToolSpec("Emboss", Icons.Default.Tonality, onClick = { onToggleInlinePanel(InlineInspectorPanel.EMBOSS_INNER) }))
                        add(FloatingToolSpec("3D Rotate", Icons.Default.ViewInAr, onClick = { onToggleInlinePanel(InlineInspectorPanel.ROTATE_3D) }))
                        add(FloatingToolSpec("3D Shadow", Icons.Default.BlurOn, onClick = { onToggleInlinePanel(InlineInspectorPanel.SHADOW_3D_REFLECT) }))
                        add(FloatingToolSpec("Mask/Blend", Icons.Default.Layers, onClick = { onToggleInlinePanel(InlineInspectorPanel.BLEND_MASK) }))
                        add(FloatingToolSpec("Opacity", Icons.Default.Opacity, onClick = { onToggleInlinePanel(InlineInspectorPanel.OPACITY) }))
                        add(FloatingToolSpec("Flip/Rot", Icons.Default.Flip, onClick = { onToggleInlinePanel(InlineInspectorPanel.ROTATE_FLIP) }))
                        add(FloatingToolSpec("Vignette", Icons.Default.Vignette, onClick = { onToggleInlinePanel(InlineInspectorPanel.CANVAS_FX) }))
                        add(FloatingToolSpec("Noise", Icons.Default.Grain, onClick = { onToggleInlinePanel(InlineInspectorPanel.CANVAS_FX) }))
                        add(FloatingToolSpec("Stripes", Icons.Default.Texture, onClick = { onToggleInlinePanel(InlineInspectorPanel.CANVAS_FX) }))
                        add(FloatingToolSpec("Brightness", Icons.Default.Brightness6, onClick = { onToggleInlinePanel(InlineInspectorPanel.CANVAS_FX) }))
                        add(FloatingToolSpec("Contrast", Icons.Default.Contrast, onClick = { onToggleInlinePanel(InlineInspectorPanel.CANVAS_FX) }))
                        if (uiState.selectedIds.isNotEmpty()) {
                            add(
                                FloatingToolSpec("Center", Icons.Default.AlignVerticalCenter, onClick = {
                                    onAlign(AlignTarget.CENTER_H)
                                    onAlign(AlignTarget.CENTER_V)
                                })
                            )
                            add(FloatingToolSpec("Copy", Icons.Default.ContentCopy, onClick = onDuplicateSelected))
                            add(FloatingToolSpec("Delete", Icons.Default.DeleteOutline, danger = true, onClick = onDeleteSelected))
                        }
                    }
                    AdaptiveFloatingToolsLayout(
                        isVertical = isVertical,
                        popupHeight = popupHeight,
                        tools = tools
                    )
                }

                StudioDockTab.PROJECTS -> {
                    val projects = uiState.allProjects.ifEmpty { TemplateFactory.starterDocuments() }
                    if (isVertical) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            VerticalToolTile(
                                FloatingToolSpec(
                                    label = "All .PLP",
                                    icon = Icons.Default.FolderOpen,
                                    highlighted = true,
                                    onClick = onOpenProjects
                                )
                            )
                            VerticalToolTile(
                                FloatingToolSpec(
                                    label = "Import .AI",
                                    icon = Icons.Default.FileOpen,
                                    onClick = onImportSvg
                                )
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            projects.forEach { doc ->
                                ProjectThumbnailCard(
                                    doc = doc,
                                    isCurrent = doc.id == uiState.document.id,
                                    onClick = { onOpenDocument(doc) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(82.dp)
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SquareMiniButton("All .PLP Projects", Icons.Default.FolderOpen, highlighted = true, onClick = onOpenProjects)
                                SquareMiniButton("Import .AI / .PLP / SVG", Icons.Default.FileOpen, onClick = onImportSvg)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                projects.forEach { doc ->
                                    ProjectThumbnailCard(
                                        doc = doc,
                                        isCurrent = doc.id == uiState.document.id,
                                        onClick = { onOpenDocument(doc) },
                                        modifier = Modifier.size(width = 88.dp, height = 74.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class FloatingToolSpec(
    val label: String,
    val icon: ImageVector,
    val active: Boolean = false,
    val highlighted: Boolean = false,
    val danger: Boolean = false,
    val tag: String? = null,
    val onClick: () -> Unit
)

@Composable
private fun AdaptiveFloatingToolsLayout(
    isVertical: Boolean,
    popupHeight: Dp,
    tools: List<FloatingToolSpec>
) {
    if (isVertical) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .testTag("floating_tools_vertical_container"),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tools.forEach { tool ->
                VerticalToolTile(tool)
            }
        }
    } else {
        val desiredRows = when {
            popupHeight >= 225.dp -> 3
            popupHeight >= 165.dp -> 2
            else -> 1
        }.coerceAtMost(tools.size.coerceAtLeast(1))
        val perRow = (tools.size + desiredRows - 1) / desiredRows
        val rows = tools.chunked(perRow)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(rememberScrollState())
                .testTag("floating_tools_horizontal_container")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rows.forEach { rowTools ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowTools.forEach { tool ->
                            HorizontalToolTile(tool)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalToolTile(tool: FloatingToolSpec) {
    val bg = when {
        tool.danger -> MaterialTheme.colorScheme.secondaryContainer
        tool.active || tool.highlighted -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val fg = when {
        tool.danger -> MaterialTheme.colorScheme.onSecondaryContainer
        tool.active || tool.highlighted -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = tool.onClick,
        shape = RoundedCornerShape(3.dp),
        color = bg,
        border = BorderStroke(
            1.dp,
            if (tool.active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .let { if (tool.tag != null) it.testTag(tool.tag) else it }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = tool.icon,
                contentDescription = tool.label,
                modifier = Modifier.size(20.dp),
                tint = fg
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = tool.label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
                fontWeight = if (tool.active || tool.highlighted) FontWeight.SemiBold else FontWeight.Medium,
                color = if (tool.danger) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun HorizontalToolTile(tool: FloatingToolSpec) {
    val bg = when {
        tool.danger -> MaterialTheme.colorScheme.secondaryContainer
        tool.active || tool.highlighted -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val fg = when {
        tool.danger -> MaterialTheme.colorScheme.onSecondaryContainer
        tool.active || tool.highlighted -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = tool.onClick,
        shape = RoundedCornerShape(3.dp),
        color = bg,
        border = BorderStroke(
            1.dp,
            if (tool.active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .height(38.dp)
            .let { if (tool.tag != null) it.testTag(tool.tag) else it }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Icon(
                imageVector = tool.icon,
                contentDescription = tool.label,
                modifier = Modifier.size(18.dp),
                tint = fg
            )
            Text(
                text = tool.label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = if (tool.active || tool.highlighted) FontWeight.SemiBold else FontWeight.Medium,
                color = if (tool.danger) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ProjectThumbnailCard(
    doc: VectorDocument,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(3.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            if (isCurrent) 2.dp else 1.dp,
            if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                drawIntoCanvas { canvas ->
                    val native = canvas.nativeCanvas
                    native.save()
                    val sx = size.width / doc.artboardWidth
                    val sy = size.height / doc.artboardHeight
                    val s = min(sx, sy)
                    native.translate((size.width - doc.artboardWidth * s) / 2f, (size.height - doc.artboardHeight * s) / 2f)
                    native.scale(s, s)
                    PngExporter.drawArtboardBackground(native, doc)
                    native.clipRect(0f, 0f, doc.artboardWidth, doc.artboardHeight)
                    PngExporter.drawElementListWithMasks(native, doc.elements.filter { it.visible }, null)
                    native.restore()
                }
            }
            Text(
                text = doc.title,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun SquareMiniButton(
    label: String,
    icon: ImageVector,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(3.dp),
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.height(38.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}
