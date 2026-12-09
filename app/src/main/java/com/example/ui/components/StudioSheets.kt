package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.QuotesLibrary
import com.example.model.NodeJoinType
import com.example.model.VectorElement
import com.example.ui.theme.PixelBlueHeader


private enum class ExportFormatOption(val label: String) {
    JPG("jpg (no transparency)"),
    PNG("png (transparency)"),
    WEBP("webp (modern)"),
    PDF("pdf (print)"),
    SVG("svg (vector)"),
    AI("adobe .ai"),
    PLP(".plp (archive)")
}

private enum class ExportQualityOption(val label: String, val scale: Float) {
    DEFAULT("default", 1f),
    LOW("low (0.5×)", 0.5f),
    MEDIUM("medium (1×)", 1f),
    HIGH("high (1.5×)", 1.5f),
    ULTRA("ultra (2×)", 2f)
}

@Composable
fun ExportSheet(
    svgPreview: String,
    onDismiss: () -> Unit,
    onShareSvg: () -> Unit,
    onSaveSvgFile: () -> Unit,
    onShareAi: () -> Unit,
    onSaveAiFile: () -> Unit,
    onSharePng: (Float) -> Unit,
    onSavePngFile: (Float) -> Unit,
    onShareJpg: (Float) -> Unit,
    onSaveJpgFile: (Float) -> Unit,
    onShareWebp: (Float) -> Unit,
    onSaveWebpFile: (Float) -> Unit,
    onSharePdf: () -> Unit,
    onSavePdfFile: () -> Unit,
    onShareZip: () -> Unit,
    onSaveZipFile: () -> Unit,
    onCopiedSvg: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var format by remember { mutableStateOf(ExportFormatOption.JPG) }
    var quality by remember { mutableStateOf(ExportQualityOption.DEFAULT) }
    var formatDropdownExpanded by remember { mutableStateOf(false) }
    var qualityDropdownExpanded by remember { mutableStateOf(false) }

    val darkPink = Color(0xFFC2185B)
    val exportTeal = Color(0xFF1ABC9C)
    val socialBlue = Color(0xFF2196F3)

    fun performSave() {
        when (format) {
            ExportFormatOption.PNG -> onSavePngFile(quality.scale)
            ExportFormatOption.JPG -> onSaveJpgFile(quality.scale)
            ExportFormatOption.WEBP -> onSaveWebpFile(quality.scale)
            ExportFormatOption.PDF -> onSavePdfFile()
            ExportFormatOption.SVG -> onSaveSvgFile()
            ExportFormatOption.AI -> onSaveAiFile()
            ExportFormatOption.PLP -> onSaveZipFile()
        }
    }

    fun performShare() {
        when (format) {
            ExportFormatOption.PNG -> onSharePng(quality.scale)
            ExportFormatOption.JPG -> onShareJpg(quality.scale)
            ExportFormatOption.WEBP -> onShareWebp(quality.scale)
            ExportFormatOption.PDF -> onSharePdf()
            ExportFormatOption.SVG -> onShareSvg()
            ExportFormatOption.AI -> onShareAi()
            ExportFormatOption.PLP -> onShareZip()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(0.dp),
                color = Color.White,
                border = BorderStroke(1.5.dp, Color(0xFF333333)),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .testTag("export_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Quick share
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExportSectionTitle(title = "Quick share", accentColor = darkPink)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SocialCircleButton(badgeText = "f", label = "Share on Facebook", color = socialBlue, onClick = ::performShare)
                            SocialCircleButton(icon = Icons.Default.Chat, label = "Share on WhatsApp", color = socialBlue, onClick = ::performShare)
                            SocialCircleButton(icon = Icons.Default.PhotoCamera, label = "Share on Instagram", color = socialBlue, onClick = ::performShare)
                            SocialCircleButton(badgeText = "𝕏", label = "Share on X", color = socialBlue, onClick = ::performShare)
                            SocialCircleButton(icon = Icons.Default.AutoAwesome, label = "Share on Snapchat", color = socialBlue, onClick = ::performShare)
                            SocialCircleButton(icon = Icons.Default.Inventory2, label = "Share to Dropbox", color = socialBlue, onClick = ::performShare)
                        }
                    }

                    // 2. Image format
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExportSectionTitle(title = "Image format", accentColor = darkPink)
                        Box {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { formatDropdownExpanded = true }
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(color = Color(0xFF888888))) {
                                            append("format :  ")
                                        }
                                        withStyle(SpanStyle(color = Color(0xFF111111), fontWeight = FontWeight.Medium)) {
                                            append(format.label)
                                        }
                                    },
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Choose format",
                                    tint = Color(0xFF555555)
                                )
                            }
                            DropdownMenu(
                                expanded = formatDropdownExpanded,
                                onDismissRequest = { formatDropdownExpanded = false }
                            ) {
                                ExportFormatOption.entries.forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text(opt.label) },
                                        onClick = {
                                            format = opt
                                            formatDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // 3. Quality
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExportSectionTitle(title = "Quality", accentColor = darkPink)
                        Box {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { qualityDropdownExpanded = true }
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(color = Color(0xFF888888))) {
                                            append("dimensions :  ")
                                        }
                                        withStyle(SpanStyle(color = Color(0xFF111111), fontWeight = FontWeight.Medium)) {
                                            append(quality.label)
                                        }
                                    },
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Choose dimensions quality",
                                    tint = Color(0xFF555555)
                                )
                            }
                            DropdownMenu(
                                expanded = qualityDropdownExpanded,
                                onDismissRequest = { qualityDropdownExpanded = false }
                            ) {
                                ExportQualityOption.entries.forEach { qOpt ->
                                    DropdownMenuItem(
                                        text = { Text(qOpt.label) },
                                        onClick = {
                                            quality = qOpt
                                            qualityDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        if (format == ExportFormatOption.SVG) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(svgPreview))
                                    onCopiedSvg()
                                },
                                shape = RoundedCornerShape(2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy SVG XML")
                            }
                        }
                    }

                    // 4. Export image
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ExportSectionTitle(title = "Export image", accentColor = darkPink)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = ::performSave,
                                shape = RoundedCornerShape(2.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = exportTeal,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_save_button")
                            ) {
                                Text("SAVE", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = ::performShare,
                                shape = RoundedCornerShape(2.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = exportTeal,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_share_button")
                            ) {
                                Text("SHARE", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportSectionTitle(title: String, accentColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            color = accentColor,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium
        )
        HorizontalDivider(
            thickness = 1.5.dp,
            color = accentColor,
            modifier = Modifier.fillMaxWidth(0.68f)
        )
    }
}

@Composable
private fun SocialCircleButton(
    label: String,
    color: Color,
    onClick: () -> Unit,
    badgeText: String? = null,
    icon: ImageVector? = null
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        when {
            icon != null -> Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            badgeText != null -> Text(
                text = badgeText,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SaveAsProjectDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var projectName by remember(initialName) { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(4.dp),
        title = { Text("Save as Project", color = MaterialTheme.colorScheme.primary) },
        text = {
            OutlinedTextField(
                value = projectName,
                onValueChange = { projectName = it },
                placeholder = { Text("Project name...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(projectName) },
                shape = RoundedCornerShape(3.dp)
            ) {
                Text("OK", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL")
            }
        }
    )
}

@Composable
fun QuotesPickerDialog(
    onDismiss: () -> Unit,
    onSelectQuote: (String, String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf("All") }
    val filtered = remember(selectedCategory) {
        if (selectedCategory == "All") QuotesLibrary.quotes
        else QuotesLibrary.quotes.filter { it.category == selectedCategory }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(4.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.FormatQuote, null, tint = MaterialTheme.colorScheme.primary)
                Text("Quotes Studio")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuotesLibrary.categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            shape = RoundedCornerShape(3.dp),
                            label = { Text(cat) }
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered) { item ->
                        Surface(
                            onClick = { onSelectQuote(item.text, item.author) },
                            shape = RoundedCornerShape(3.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(item.text, style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "— ${item.author}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun AboutPixelDFDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(4.dp),
        title = { Text("PixelDF Studio", color = PixelBlueHeader, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Version: v1.0.1", fontWeight = FontWeight.SemiBold)
                Text("Package: com.khcloudfile.pixeldf")
                Text(
                    "Professional mobile graphic design, Bezier vector editing, Shape Builder, Background Remove Tool, Online Image import, Adobe Illustrator (.ai), .PLP projects, and SVG/PNG/JPG/PDF export.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = RoundedCornerShape(3.dp)) {
                Text("OK")
            }
        }
    )
}

@Composable
fun TextEditorDialog(
    element: VectorElement,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var textValue by remember(element.id) { mutableStateOf(element.text) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(4.dp),
        title = { Text("Edit Text") },
        text = {
            OutlinedTextField(
                value = textValue,
                onValueChange = { textValue = it },
                label = { Text("Text Content (multi-line supported)") },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("text_editor_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(textValue) },
                shape = RoundedCornerShape(3.dp)
            ) {
                Text("OK")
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
fun NodeJoinMenuDialog(
    currentJoinType: NodeJoinType?,
    onSelectJoinType: (NodeJoinType) -> Unit,
    onSplitPath: () -> Unit,
    onDeleteNode: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(4.dp),
        title = { Text("Anchor Join Type", color = PixelBlueHeader, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Choose how Bezier handles behave on this anchor node:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                NodeJoinType.entries.forEach { joinType ->
                    val selected = joinType == currentJoinType
                    Surface(
                        onClick = { onSelectJoinType(joinType) },
                        shape = RoundedCornerShape(3.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("join_option_${joinType.name.lowercase()}")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(
                                joinType.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            val desc = when (joinType) {
                                NodeJoinType.CORNER -> "Independent handles, sharp angle"
                                NodeJoinType.SMOOTH -> "Collinear opposite handles, preserves opposite length"
                                NodeJoinType.SYMMETRIC -> "Equal-length mirrored handles"
                                NodeJoinType.ASYMMETRIC -> "Collinear angle with independent lengths"
                            }
                            Text(
                                desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSplitPath,
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Split Path")
                    }
                    OutlinedButton(
                        onClick = onDeleteNode,
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Delete Node")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = RoundedCornerShape(3.dp)) {
                Text("Done")
            }
        }
    )
}

@Composable
fun SvgPathDataDialog(
    pathData: String,
    onDismiss: () -> Unit,
    onShareSvg: () -> Unit,
    onSaveSvgFile: () -> Unit,
    onCopied: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(4.dp),
        title = { Text("SVG Path Data", color = PixelBlueHeader, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = pathData.ifBlank { "No Bezier path data yet" },
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .padding(10.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString(pathData))
                            onCopied()
                        },
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy d=")
                    }
                    OutlinedButton(
                        onClick = onShareSvg,
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.IosShare, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share")
                    }
                }
                OutlinedButton(
                    onClick = onSaveSvgFile,
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save .SVG File")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
