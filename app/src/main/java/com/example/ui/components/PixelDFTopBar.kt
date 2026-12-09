package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.EditorTool
import com.example.model.InlineInspectorPanel
import com.example.model.ShapeType
import com.example.ui.theme.PixelBlueHeader
import com.example.ui.theme.PixelBlueHeaderDeep
import com.example.viewmodel.StudioUiState
import kotlin.math.roundToInt

@Composable
fun PixelDFTopBar(
    uiState: StudioUiState,
    onAddText: () -> Unit,
    onAddDate: () -> Unit,
    onOpenStickers: () -> Unit,
    onAddShape: (ShapeType) -> Unit,
    onAddImageLayer: () -> Unit,
    onTakeCameraPhoto: () -> Unit,
    onUseGalleryBg: () -> Unit,
    onSelectTool: (EditorTool) -> Unit,
    onSaveProjectAs: () -> Unit,
    onSaveImage: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenExport: () -> Unit,
    onOpenQuotes: () -> Unit,
    onExportPdf: () -> Unit,
    onExportSvg: () -> Unit,
    onExportAi: () -> Unit,
    onImportSvgOrPlp: () -> Unit,
    onOpenOnlineImage: () -> Unit,
    onOpenBgRemove: () -> Unit,
    onOpenCanvasSize: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenAbout: () -> Unit,
    onEditSelectedText: () -> Unit,
    onDuplicateSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onToggleInlinePanel: (InlineInspectorPanel) -> Unit,
    onMoveSelectedLayer: (Boolean) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onFitZoom: () -> Unit,
    onToggleZoomLock: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleLayersDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    var addMenuExpanded by remember { mutableStateOf(false) }
    var saveMenuExpanded by remember { mutableStateOf(false) }
    var overflowExpanded by remember { mutableStateOf(false) }
    var editPopupExpanded by remember { mutableStateOf(false) }
    var zoomMenuExpanded by remember { mutableStateOf(false) }

    val hasSelection = uiState.selectedIds.isNotEmpty()
    val headerBg = if (uiState.settings.darkChrome) Color(0xFF1A3673) else PixelBlueHeader

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = headerBg,
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            // Row 1: PixelLab Signature 5-Icon Blue Top Bar (+, Floppy Save, Share, Quote ", 3-dot Menu)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // + Add Menu
                Box {
                    IconButton(
                        onClick = { addMenuExpanded = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("top_add_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add element", tint = Color.White)
                    }
                    DropdownMenu(expanded = addMenuExpanded, onDismissRequest = { addMenuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Text") },
                            leadingIcon = { Icon(Icons.Default.Title, null) },
                            onClick = { addMenuExpanded = false; onAddText() }
                        )
                        DropdownMenuItem(
                            text = { Text("Current date") },
                            leadingIcon = { Icon(Icons.Default.CalendarToday, null) },
                            onClick = { addMenuExpanded = false; onAddDate() }
                        )
                        DropdownMenuItem(
                            text = { Text("Sticker") },
                            leadingIcon = { Icon(Icons.Default.AutoAwesome, null) },
                            onClick = { addMenuExpanded = false; onOpenStickers() }
                        )
                        DropdownMenuItem(
                            text = { Text("Shapes") },
                            leadingIcon = { Icon(Icons.Default.Category, null) },
                            onClick = { addMenuExpanded = false; onAddShape(ShapeType.RECTANGLE) }
                        )
                        DropdownMenuItem(
                            text = { Text("From gallery") },
                            leadingIcon = { Icon(Icons.Default.PhotoLibrary, null) },
                            onClick = { addMenuExpanded = false; onAddImageLayer() }
                        )
                        DropdownMenuItem(
                            text = { Text("Online image (Search / URL)") },
                            leadingIcon = { Icon(Icons.Default.CloudDownload, null) },
                            onClick = { addMenuExpanded = false; onOpenOnlineImage() }
                        )
                        DropdownMenuItem(
                            text = { Text("From camera") },
                            leadingIcon = { Icon(Icons.Default.PhotoCamera, null) },
                            onClick = { addMenuExpanded = false; onTakeCameraPhoto() }
                        )
                        DropdownMenuItem(
                            text = { Text("Draw (Freehand)") },
                            leadingIcon = { Icon(Icons.Default.Brush, null) },
                            onClick = { addMenuExpanded = false; onSelectTool(EditorTool.PENCIL) }
                        )
                        DropdownMenuItem(
                            text = { Text("Bezier Pen Tool") },
                            leadingIcon = { Icon(Icons.Default.Timeline, null) },
                            onClick = { addMenuExpanded = false; onSelectTool(EditorTool.PEN) }
                        )
                    }
                }

                // Floppy Save Menu (Save as Project / Save as Image)
                Box {
                    IconButton(
                        onClick = { saveMenuExpanded = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("save_menu_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = "Save options", tint = Color.White)
                    }
                    DropdownMenu(
                        expanded = saveMenuExpanded,
                        onDismissRequest = { saveMenuExpanded = false },
                        shape = RoundedCornerShape(2.dp),
                        containerColor = Color(0xFFF2F2F2),
                        tonalElevation = 0.dp,
                        shadowElevation = 6.dp,
                        border = BorderStroke(1.dp, Color(0xFFBDBDBD)),
                        modifier = Modifier.testTag("save_dropdown_menu")
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "save as project",
                                    color = Color(0xFF333333),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            onClick = { saveMenuExpanded = false; onSaveProjectAs() },
                            modifier = Modifier.testTag("save_as_project_item")
                        )
                        HorizontalDivider(color = Color(0xFFDADADA))
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "save as image",
                                    color = Color(0xFF333333),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            onClick = { saveMenuExpanded = false; onSaveImage() },
                            modifier = Modifier.testTag("save_as_image_item")
                        )
                    }
                }

                // Quick Share / Export
                IconButton(
                    onClick = onOpenExport,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("export_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Share and Export", tint = Color.White)
                }

                // Quotes Generator (")
                IconButton(
                    onClick = onOpenQuotes,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("quotes_button")
                ) {
                    Icon(Icons.Default.FormatQuote, contentDescription = "Insert quote", tint = Color.White)
                }

                // 3-Dot Overflow Menu
                Box {
                    IconButton(
                        onClick = { overflowExpanded = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("overflow_menu_button")
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More options", tint = Color.White)
                    }
                    DropdownMenu(expanded = overflowExpanded, onDismissRequest = { overflowExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Use image from gallery") },
                            leadingIcon = { Icon(Icons.Default.PhotoLibrary, null) },
                            onClick = { overflowExpanded = false; onUseGalleryBg() }
                        )
                        DropdownMenuItem(
                            text = { Text("Online image (Search / URL)") },
                            leadingIcon = { Icon(Icons.Default.CloudDownload, null) },
                            onClick = { overflowExpanded = false; onOpenOnlineImage() }
                        )
                        DropdownMenuItem(
                            text = { Text("Export image (PNG / JPG)") },
                            leadingIcon = { Icon(Icons.Default.Share, null) },
                            onClick = { overflowExpanded = false; onOpenExport() }
                        )
                        DropdownMenuItem(
                            text = { Text("Export PDF document") },
                            leadingIcon = { Icon(Icons.Default.PictureAsPdf, null) },
                            onClick = { overflowExpanded = false; onExportPdf() }
                        )
                        DropdownMenuItem(
                            text = { Text("Export SVG vector") },
                            leadingIcon = { Icon(Icons.Default.Timeline, null) },
                            onClick = { overflowExpanded = false; onExportSvg() }
                        )
                        DropdownMenuItem(
                            text = { Text("Export Adobe Illustrator (.ai)") },
                            leadingIcon = { Icon(Icons.Default.Timeline, null) },
                            onClick = { overflowExpanded = false; onExportAi() }
                        )
                        DropdownMenuItem(
                            text = { Text("Image size") },
                            leadingIcon = { Icon(Icons.Default.AspectRatio, null) },
                            onClick = { overflowExpanded = false; onOpenCanvasSize() }
                        )
                        DropdownMenuItem(
                            text = { Text("My Projects (.PLP)") },
                            leadingIcon = { Icon(Icons.Default.FolderOpen, null) },
                            onClick = { overflowExpanded = false; onOpenProjects() }
                        )
                        DropdownMenuItem(
                            text = { Text("Open .AI / .PLP / SVG file") },
                            leadingIcon = { Icon(Icons.Default.FileOpen, null) },
                            onClick = { overflowExpanded = false; onImportSvgOrPlp() }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(if (uiState.settings.darkChrome) "Light Studio UI" else "Dark Studio UI") },
                            leadingIcon = {
                                Icon(if (uiState.settings.darkChrome) Icons.Default.LightMode else Icons.Default.DarkMode, null)
                            },
                            onClick = { overflowExpanded = false; onToggleTheme() }
                        )
                        DropdownMenuItem(
                            text = { Text("About PixelDF v1.0.1") },
                            leadingIcon = { Icon(Icons.Default.Info, null) },
                            onClick = { overflowExpanded = false; onOpenAbout() }
                        )
                    }
                }
            }

            // Row 2: Floating Circular White Edit + Delete buttons on Left, Undo / Redo / Zoom / Grid / Layers on Right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left PixelDF text logo (idle) or floating white Pencil & Trash pills when object is selected
                if (!hasSelection) {
                    Text(
                        text = "PixelDF",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                if (hasSelection) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            Surface(
                                onClick = { editPopupExpanded = true },
                                shape = RoundedCornerShape(3.dp),
                                color = Color.White,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("floating_edit_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Quick edit actions",
                                        tint = PixelBlueHeaderDeep,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            // 2-column PixelLab Quick Edit Grid Popup!
                            DropdownMenu(
                                expanded = editPopupExpanded,
                                onDismissRequest = { editPopupExpanded = false }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        QuickPopupTile(Icons.Default.Edit, "Edit") {
                                            editPopupExpanded = false
                                            if (uiState.primarySelectedElement?.type == ShapeType.TEXT) onEditSelectedText()
                                            else onToggleInlinePanel(InlineInspectorPanel.COLOR)
                                        }
                                        QuickPopupTile(Icons.Default.ContentCopy, "Copy") {
                                            editPopupExpanded = false; onDuplicateSelected()
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        QuickPopupTile(Icons.Default.FormatSize, "Size") {
                                            editPopupExpanded = false
                                            val panel = if (uiState.primarySelectedElement?.type == ShapeType.TEXT) {
                                                InlineInspectorPanel.TEXT_FORMAT
                                            } else {
                                                InlineInspectorPanel.RADIUS_SHAPE
                                            }
                                            onToggleInlinePanel(panel)
                                        }
                                        QuickPopupTile(Icons.Default.RotateRight, "Rotate") {
                                            editPopupExpanded = false; onToggleInlinePanel(InlineInspectorPanel.ROTATE_FLIP)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        QuickPopupTile(Icons.Default.OpenWith, "Position") {
                                            editPopupExpanded = false; onToggleInlinePanel(InlineInspectorPanel.POSITION_NUDGE)
                                        }
                                        QuickPopupTile(Icons.Default.FormatColorFill, "Color") {
                                            editPopupExpanded = false; onToggleInlinePanel(InlineInspectorPanel.COLOR)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        QuickPopupTile(Icons.Default.KeyboardArrowUp, "To Front") {
                                            editPopupExpanded = false; onMoveSelectedLayer(true)
                                        }
                                        QuickPopupTile(Icons.Default.KeyboardArrowDown, "To Back") {
                                            editPopupExpanded = false; onMoveSelectedLayer(false)
                                        }
                                    }
                                    if (uiState.primarySelectedElement?.type == ShapeType.IMAGE) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            QuickPopupTile(Icons.Default.AutoFixHigh, "BG Remove") {
                                                editPopupExpanded = false; onOpenBgRemove()
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Surface(
                            onClick = onDeleteSelected,
                            shape = RoundedCornerShape(3.dp),
                            color = Color.White,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("floating_delete_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete selected",
                                    tint = PixelBlueHeaderDeep,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val undoInteraction = remember { MutableInteractionSource() }
                    val undoPressed by undoInteraction.collectIsPressedAsState()
                    val redoInteraction = remember { MutableInteractionSource() }
                    val redoPressed by redoInteraction.collectIsPressedAsState()
                    val zoomInteraction = remember { MutableInteractionSource() }
                    val zoomPressed by zoomInteraction.collectIsPressedAsState()
                    val gridInteraction = remember { MutableInteractionSource() }
                    val gridPressed by gridInteraction.collectIsPressedAsState()
                    val layersInteraction = remember { MutableInteractionSource() }
                    val layersPressed by layersInteraction.collectIsPressedAsState()

                    // Undo (no resting shadow; highlight on click/press)
                    Surface(
                        onClick = onUndo,
                        enabled = uiState.canUndo,
                        interactionSource = undoInteraction,
                        shape = RoundedCornerShape(3.dp),
                        color = if (undoPressed) Color.White.copy(alpha = 0.26f) else Color.Transparent,
                        shadowElevation = if (undoPressed) 2.dp else 0.dp,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("undo_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo",
                                tint = if (uiState.canUndo) Color.White else Color.White.copy(alpha = 0.42f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Redo (no resting shadow; highlight on click/press)
                    Surface(
                        onClick = onRedo,
                        enabled = uiState.canRedo,
                        interactionSource = redoInteraction,
                        shape = RoundedCornerShape(3.dp),
                        color = if (redoPressed) Color.White.copy(alpha = 0.26f) else Color.Transparent,
                        shadowElevation = if (redoPressed) 2.dp else 0.dp,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("redo_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Filled.Redo,
                                contentDescription = "Redo",
                                tint = if (uiState.canRedo) Color.White else Color.White.copy(alpha = 0.42f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Zoom Indicator + Magnifier Menu (no resting shadow; highlight on click/active)
                    Box {
                        val zoomActive = zoomPressed || zoomMenuExpanded
                        Surface(
                            onClick = { zoomMenuExpanded = true },
                            interactionSource = zoomInteraction,
                            shape = RoundedCornerShape(3.dp),
                            color = if (zoomActive) Color.White.copy(alpha = 0.24f) else Color.Transparent,
                            shadowElevation = if (zoomActive) 2.dp else 0.dp,
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("zoom_fit_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    Icons.Default.ZoomIn,
                                    contentDescription = "Zoom controls",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${(uiState.viewport.scale * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                        DropdownMenu(expanded = zoomMenuExpanded, onDismissRequest = { zoomMenuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("Fit Canvas to Screen") },
                                onClick = { zoomMenuExpanded = false; onFitZoom() }
                            )
                            DropdownMenuItem(
                                text = { Text(if (uiState.zoomLocked) "Unlock Zoom / Pan" else "Lock Zoom / Pan") },
                                leadingIcon = {
                                    Icon(if (uiState.zoomLocked) Icons.Default.Lock else Icons.Default.LockOpen, null)
                                },
                                onClick = { zoomMenuExpanded = false; onToggleZoomLock() }
                            )
                        }
                    }

                    // Grid Toggle (no resting shadow; highlight on click or when grid is active)
                    val gridActive = gridPressed || uiState.settings.showGrid
                    Surface(
                        onClick = onToggleGrid,
                        interactionSource = gridInteraction,
                        shape = RoundedCornerShape(3.dp),
                        color = if (gridActive) Color.White.copy(alpha = 0.24f) else Color.Transparent,
                        shadowElevation = if (gridActive) 2.dp else 0.dp,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("grid_toggle_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.GridOn,
                                contentDescription = "Toggle grid",
                                tint = if (uiState.settings.showGrid) Color(0xFFFFE082) else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Layers Stack Toggle (no resting shadow; circular highlight on click or when drawer open)
                    val layersActive = layersPressed || uiState.layersDrawerOpen
                    Surface(
                        onClick = onToggleLayersDrawer,
                        interactionSource = layersInteraction,
                        shape = CircleShape,
                        color = if (layersActive) Color.White.copy(alpha = 0.28f) else Color.Transparent,
                        shadowElevation = if (layersActive) 2.dp else 0.dp,
                        border = if (uiState.layersDrawerOpen) BorderStroke(1.2.dp, Color.White) else null,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("layers_drawer_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Layers,
                                contentDescription = "Layers Drawer",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickPopupTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(3.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.size(width = 78.dp, height = 52.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurface)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}
