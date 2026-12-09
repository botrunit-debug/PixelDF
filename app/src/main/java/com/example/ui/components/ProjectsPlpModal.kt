package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.text.input.KeyboardType
import com.example.data.TemplateFactory
import com.example.engine.CanvasPaperFormat
import com.example.engine.CanvasUnit
import com.example.engine.CanvasUnitConverter
import com.example.engine.PngExporter
import com.example.model.VectorDocument
import com.example.ui.theme.PixelBlueHeader
import com.example.viewmodel.StudioUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min

@Composable
fun ProjectsPlpModal(
    uiState: StudioUiState,
    onDismiss: () -> Unit,
    onOpenDocument: (VectorDocument) -> Unit,
    onRenameProject: (String, String) -> Unit,
    onShareProject: (VectorDocument) -> Unit,
    onDeleteProject: (String) -> Unit,
    onCreateBlank: (String, Float, Float, Long) -> Unit,
    onImportPlpOrSvg: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<VectorDocument?>(null) }
    var customNewDialogOpen by remember { mutableStateOf(false) }
    var sortAsc by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }

    val baseList = uiState.allProjects.ifEmpty { TemplateFactory.starterDocuments() }
    val displayProjects = remember(baseList, sortAsc) {
        if (sortAsc) baseList.sortedBy { it.title.lowercase() } else baseList
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(0.dp),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Iconic PixelLab .PLP Blue Header Bar
                Surface(
                    color = PixelBlueHeader,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .height(56.dp)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // .PLP Badge Logo (Square)
                        Surface(
                            shape = RoundedCornerShape(2.dp),
                            color = Color.White,
                            modifier = Modifier.padding(end = 10.dp)
                        ) {
                            Text(
                                text = ".PLP",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = PixelBlueHeader,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "My Projects",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )

                        // Hamburger Menu (+ New Blank, Import .PLP, Sort)
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Menu, contentDescription = "Project menu", tint = Color.White)
                            }
                            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                DropdownMenuItem(
                                    text = { Text("New Canvas (A4 / A3 / Custom...)") },
                                    leadingIcon = { Icon(Icons.Default.Add, null) },
                                    onClick = {
                                        menuExpanded = false
                                        customNewDialogOpen = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("New Square Canvas (1080×1080)") },
                                    leadingIcon = { Icon(Icons.Default.Add, null) },
                                    onClick = {
                                        menuExpanded = false
                                        onCreateBlank("Untitled Design", 1080f, 1080f, 0xFFFFFFFF)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("New Story (1080×1920)") },
                                    leadingIcon = { Icon(Icons.Default.Add, null) },
                                    onClick = {
                                        menuExpanded = false
                                        onCreateBlank("Story Art", 1080f, 1920f, 0xFFFFFFFF)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Open .AI / .PLP / SVG file") },
                                    leadingIcon = { Icon(Icons.Default.FileOpen, null) },
                                    onClick = {
                                        menuExpanded = false
                                        onImportPlpOrSvg()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (sortAsc) "Sort: Recent" else "Sort: Name (A–Z)") },
                                    onClick = {
                                        menuExpanded = false
                                        sortAsc = !sortAsc
                                    }
                                )
                            }
                        }

                        // Checkmark Done Button
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("plp_done_button")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Done", tint = Color.White)
                        }
                    }
                }

                // Saved .PLP Projects List
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    items(displayProjects, key = { it.id }) { proj ->
                        val isCurrent = proj.id == uiState.document.id
                        Surface(
                            onClick = { onOpenDocument(proj) },
                            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Live Canvas Thumbnail Preview (Square)
                                    Canvas(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(3.dp))
                                    ) {
                                        drawIntoCanvas { canvas ->
                                            val native = canvas.nativeCanvas
                                            native.save()
                                            val sx = size.width / proj.artboardWidth
                                            val sy = size.height / proj.artboardHeight
                                            val s = min(sx, sy)
                                            native.translate((size.width - docWidthScaleOffset(size.width, proj.artboardWidth, s)), (size.height - proj.artboardHeight * s) / 2f)
                                            native.scale(s, s)
                                            PngExporter.drawArtboardBackground(native, proj)
                                            native.clipRect(0f, 0f, proj.artboardWidth, proj.artboardHeight)
                                            PngExporter.drawElementListWithMasks(native, proj.elements.filter { it.visible }, null)
                                            native.restore()
                                        }
                                    }

                                    Spacer(Modifier.width(14.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = proj.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            IconButton(
                                                onClick = { renameTarget = proj },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Edit,
                                                    contentDescription = "Rename project",
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${proj.artboardWidth.toInt()}×${proj.artboardHeight.toInt()} px • ${proj.elements.size} layers",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = dateFmt.format(Date(proj.updatedAt)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    IconButton(
                                        onClick = { onShareProject(proj) },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Share,
                                            contentDescription = "Share project",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    if (displayProjects.size > 1 && !isCurrent) {
                                        IconButton(
                                            onClick = { onDeleteProject(proj.id) },
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete project",
                                                tint = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        var draft by remember(target.id) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename .PLP Project") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Project Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRenameProject(target.id, draft)
                    renameTarget = null
                }) {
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

    if (customNewDialogOpen) {
        NewCustomProjectDialog(
            onDismiss = { customNewDialogOpen = false },
            onCreate = { title, wPx, hPx ->
                customNewDialogOpen = false
                onCreateBlank(title, wPx, hPx, 0xFFFFFFFF)
            }
        )
    }
}

private fun docWidthScaleOffset(boxW: Float, docW: Float, s: Float): Float = (boxW - docW * s) / 2f

@Composable
private fun NewCustomProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (String, Float, Float) -> Unit
) {
    var title by remember { mutableStateOf("New Project") }
    var unit by remember { mutableStateOf(CanvasUnit.PX) }
    var dpi by remember { mutableFloatStateOf(150f) }
    var wText by remember { mutableStateOf("1080") }
    var hText by remember { mutableStateOf("1080") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(4.dp),
        title = { Text("New Canvas & Paper Size") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Project Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CanvasPaperFormat.entries.filter { it != CanvasPaperFormat.CUSTOM }.forEach { fmt ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                val px = CanvasUnitConverter.presetPixels(fmt, dpi)
                                if (px != null) {
                                    wText = CanvasUnitConverter.formatValue(px.first, unit, dpi)
                                    hText = CanvasUnitConverter.formatValue(px.second, unit, dpi)
                                }
                            },
                            label = { Text(fmt.label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CanvasUnit.entries.forEach { u ->
                        FilterChip(
                            selected = unit == u,
                            onClick = {
                                val curW = CanvasUnitConverter.toPixels(wText.toFloatOrNull() ?: 1080f, unit, dpi)
                                val curH = CanvasUnitConverter.toPixels(hText.toFloatOrNull() ?: 1080f, unit, dpi)
                                unit = u
                                wText = CanvasUnitConverter.formatValue(curW, u, dpi)
                                hText = CanvasUnitConverter.formatValue(curH, u, dpi)
                            },
                            label = { Text(u.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = wText,
                        onValueChange = { raw -> wText = raw.filter { it.isDigit() || it == '.' }.take(7) },
                        label = { Text("Width (${unit.suffix})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = hText,
                        onValueChange = { raw -> hText = raw.filter { it.isDigit() || it == '.' }.take(7) },
                        label = { Text("Height (${unit.suffix})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val nw = CanvasUnitConverter.toPixels(wText.toFloatOrNull() ?: 1080f, unit, dpi)
                    val nh = CanvasUnitConverter.toPixels(hText.toFloatOrNull() ?: 1080f, unit, dpi)
                    onCreate(title.ifBlank { "New Project" }, nw, nh)
                },
                shape = RoundedCornerShape(3.dp)
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
