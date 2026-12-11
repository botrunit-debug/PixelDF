package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Typeface as ComposeTypeface
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.StudioAssetCache
import com.example.model.InstalledFont

private val PixelFontTabAccent = Color(0xFF199BFF)
private val PixelFontBottomBlue = Color(0xFF03A9F4)
private val PixelFontHeaderDark = Color(0xFF282D30)
private val PixelFontDividerGray = Color(0xFFE0E0E0)
private val PixelFontRowSelectedBg = Color(0xFFE3F2FD)

@Composable
fun FontPickerDialog(
    initialText: String,
    initialFontKey: String?,
    allFonts: List<InstalledFont>,
    recentFontIds: List<String>,
    onImportFontFiles: () -> Unit,
    onImportFontFolder: () -> Unit,
    onDeleteUserFont: (InstalledFont) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (InstalledFont, String) -> Unit
) {
    val builtInFonts = remember(allFonts) { allFonts.filter { !it.isUserFont } }
    val userFonts = remember(allFonts) { allFonts.filter { it.isUserFont } }
    val recentFonts = remember(allFonts, recentFontIds) {
        val byKey = allFonts.associateBy { it.assetFontPath ?: it.id }
        recentFontIds.mapNotNull { byKey[it] }
    }

    val initialSelected = remember(allFonts, initialFontKey) {
        allFonts.find { (it.assetFontPath ?: it.id) == initialFontKey }
            ?: builtInFonts.firstOrNull()
            ?: InstalledFont(id = "sans", displayName = "Modern Sans")
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = FONTS, 1 = MY FONTS, 2 = RECENT
    var scriptFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = Bangla, 2 = English
    var selectedFont by remember { mutableStateOf(initialSelected) }
    var previewText by remember { mutableStateOf(initialText.ifBlank { "New Text" }) }

    val previewFontFamily = remember(selectedFont.id, selectedFont.assetFontPath) {
        FontFamily(ComposeTypeface(StudioAssetCache.resolvePreviewTypeface(selectedFont)))
    }

    val selectionColors = remember {
        TextSelectionColors(
            handleColor = PixelFontTabAccent,
            backgroundColor = Color(0xFF90CAF9).copy(alpha = 0.65f)
        )
    }

    val banglaBuiltIn = remember(builtInFonts) {
        builtInFonts.filter { it.category.startsWith("Bangla") }
    }
    val englishBuiltIn = remember(builtInFonts) {
        builtInFonts.filterNot { it.category.startsWith("Bangla") }
    }
    val filteredBuiltIn = remember(builtInFonts, banglaBuiltIn, englishBuiltIn, scriptFilter) {
        when (scriptFilter) {
            1 -> banglaBuiltIn
            2 -> englishBuiltIn
            else -> builtInFonts
        }
    }
    val categorizedBuiltIn = remember(filteredBuiltIn) {
        filteredBuiltIn.groupBy { it.category }
    }
    val fontsListState = rememberLazyListState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp)
                .fillMaxHeight(0.86f)
                .testTag("font_picker_dialog"),
            shape = RoundedCornerShape(2.dp),
            color = Color.White,
            shadowElevation = 14.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // 1) Top Preview Area (editable/selectable text rendered in live selected font)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 76.dp)
                        .background(Color(0xFFFAFAFA))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CompositionLocalProvider(LocalTextSelectionColors provides selectionColors) {
                        BasicTextField(
                            value = previewText,
                            onValueChange = { previewText = it },
                            textStyle = TextStyle(
                                fontFamily = previewFontFamily,
                                fontSize = 24.sp,
                                color = Color(0xFF37474F),
                                textAlign = TextAlign.Center
                            ),
                            cursorBrush = SolidColor(PixelFontTabAccent),
                            maxLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("font_picker_preview_field")
                        )
                    }
                }

                HorizontalDivider(color = PixelFontDividerGray, thickness = 1.dp)

                // 2) 3-Tab Strip: FONTS | MY FONTS | RECENT
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .background(Color.White)
                ) {
                    val tabs = listOf("FONTS", "MY FONTS", "RECENT")
                    tabs.forEachIndexed { idx, title ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { selectedTab = idx }
                                .testTag("font_tab_${title.lowercase().replace(" ", "_")}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                letterSpacing = 0.5.sp,
                                color = if (active) Color(0xFF424242) else Color(0xFF757575)
                            )
                            if (active) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .background(PixelFontTabAccent)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFFD5D5D5), thickness = 1.dp)

                // 3) Tab Body
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color.White)
                ) {
                    when (selectedTab) {
                        0 -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFF5F7FA))
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val filters = listOf(
                                        Triple(0, "All (${builtInFonts.size})", "font_filter_all"),
                                        Triple(1, "Bangla (${banglaBuiltIn.size})", "font_filter_bangla"),
                                        Triple(2, "English (${englishBuiltIn.size})", "font_filter_english")
                                    )
                                    filters.forEach { (idx, label, tag) ->
                                        val active = scriptFilter == idx
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(30.dp)
                                                .background(
                                                    color = if (active) PixelFontTabAccent else Color.White,
                                                    shape = RoundedCornerShape(2.dp)
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    color = if (active) PixelFontTabAccent else Color(0xFFD0D7DE),
                                                    shape = RoundedCornerShape(2.dp)
                                                )
                                                .clickable { scriptFilter = idx }
                                                .testTag(tag),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 11.5.sp,
                                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (active) Color.White else Color(0xFF424242),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = PixelFontDividerGray, thickness = 1.dp)
                                LazyColumn(
                                    state = fontsListState,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) {
                                    categorizedBuiltIn.forEach { (categoryName, fonts) ->
                                        item(key = "cat_$categoryName") {
                                            CategoryBannerHeader("$categoryName (${fonts.size})")
                                        }
                                        items(fonts, key = { it.id }) { font ->
                                            val isSelected = (font.assetFontPath ?: font.id) ==
                                                (selectedFont.assetFontPath ?: selectedFont.id)
                                            PixelLabFontRow(
                                                font = font,
                                                selected = isSelected,
                                                onClick = { selectedFont = font }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFF6F6F6))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = onImportFontFiles,
                                            shape = RoundedCornerShape(2.dp),
                                            border = BorderStroke(1.dp, PixelFontTabAccent),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp)
                                                .testTag("add_font_file_button")
                                        ) {
                                            Icon(
                                                Icons.Default.PostAdd,
                                                contentDescription = null,
                                                tint = PixelFontTabAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                "Add Font",
                                                color = PixelFontTabAccent,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = onImportFontFolder,
                                            shape = RoundedCornerShape(2.dp),
                                            border = BorderStroke(1.dp, PixelFontTabAccent),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp)
                                                .testTag("add_font_folder_button")
                                        ) {
                                            Icon(
                                                Icons.Default.CreateNewFolder,
                                                contentDescription = null,
                                                tint = PixelFontTabAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                "Add Folder",
                                                color = PixelFontTabAccent,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Supports TTF, OTF, TTC, OTC, WOFF, DFONT & ZIP font packs",
                                        fontSize = 11.sp,
                                        color = Color(0xFF616161),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                CategoryBannerHeader("My Fonts (${userFonts.size})")

                                if (userFonts.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.FontDownload,
                                                contentDescription = null,
                                                tint = Color(0xFFBDBDBD),
                                                modifier = Modifier.size(40.dp)
                                            )
                                            Text(
                                                text = "No custom fonts added yet.\nTap Add Font or Add Folder to load .ttf, .otf, .ttc, .woff, .dfont, or .zip fonts.",
                                                color = Color(0xFF757575),
                                                fontSize = 13.sp,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                } else {
                                    LazyColumn(modifier = Modifier.weight(1f)) {
                                        items(userFonts, key = { it.id }) { font ->
                                            val isSelected = (font.assetFontPath ?: font.id) ==
                                                (selectedFont.assetFontPath ?: selectedFont.id)
                                            PixelLabFontRow(
                                                font = font,
                                                selected = isSelected,
                                                onClick = { selectedFont = font },
                                                onDelete = { onDeleteUserFont(font) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                CategoryBannerHeader("Recent (${recentFonts.size})")
                                if (recentFonts.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "No recent fonts yet.\nSelect any font and tap OK to save it here.",
                                            color = Color(0xFF757575),
                                            fontSize = 13.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else {
                                    LazyColumn(modifier = Modifier.weight(1f)) {
                                        items(recentFonts, key = { "recent_${it.id}" }) { font ->
                                            val isSelected = (font.assetFontPath ?: font.id) ==
                                                (selectedFont.assetFontPath ?: selectedFont.id)
                                            PixelLabFontRow(
                                                font = font,
                                                selected = isSelected,
                                                onClick = { selectedFont = font }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4) Bottom Split CANCEL | OK Cyan-Blue Action Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(PixelFontBottomBlue)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(onClick = onDismiss)
                            .testTag("font_picker_cancel"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "CANCEL",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp
                        )
                    }
                    VerticalDivider(
                        color = Color.White.copy(alpha = 0.25f),
                        thickness = 1.dp,
                        modifier = Modifier.fillMaxHeight()
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onConfirm(selectedFont, previewText) }
                            .testTag("font_picker_ok"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "OK",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryBannerHeader(title: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(PixelFontHeaderDark),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun PixelLabFontRow(
    font: InstalledFont,
    selected: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val rowFontFamily = remember(font.id, font.assetFontPath) {
        FontFamily(ComposeTypeface(StudioAssetCache.resolvePreviewTypeface(font)))
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .background(if (selected) PixelFontRowSelectedBg else Color.White)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp)
                .testTag("font_row_${font.id}")
        ) {
            if (font.isUserFont) {
                Text(
                    text = font.formatLabel,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0288D1),
                    modifier = Modifier.align(Alignment.CenterStart)
                )
            }
            val rowLabel = if (font.category.startsWith("Bangla")) {
                "${font.displayName}  •  বাংলা কখগ"
            } else {
                font.displayName
            }
            Text(
                text = rowLabel,
                fontFamily = rowFontFamily,
                fontSize = 17.sp,
                color = if (selected) Color(0xFF0288D1) else Color(0xFF5F5F5F),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = if (font.isUserFont) 42.dp else 8.dp)
            )
            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(34.dp)
                        .align(Alignment.CenterEnd)
                ) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Remove font",
                        tint = Color(0xFF9E9E9E),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        HorizontalDivider(color = PixelFontDividerGray, thickness = 1.dp)
    }
}
