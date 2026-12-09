package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.OnlineImageRepository
import com.example.data.OnlineImageResult
import com.example.ui.theme.PixelBlueHeader
import com.example.ui.theme.PixelTealAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun OnlineImageDialog(
    onDismiss: () -> Unit,
    onImportImageUrl: (url: String, fillArtboard: Boolean) -> Unit
) {
    val scope = rememberCoroutineScope()
    var modeTab by remember { mutableIntStateOf(0) } // 0 = Search, 1 = Direct URL
    var searchQuery by remember { mutableStateOf("abstract texture") }
    var searchResults by remember { mutableStateOf<List<OnlineImageResult>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    var directUrl by remember { mutableStateOf("") }
    var previewUrl by remember { mutableStateOf<String?>(null) }
    val bitmapCache = remember { mutableStateMapOf<String, ImageBitmap>() }

    fun performSearch(query: String) {
        scope.launch {
            isLoading = true
            errorText = null
            val res = OnlineImageRepository.searchOnlineImages(query)
            res.onSuccess { list ->
                searchResults = list
                if (list.isEmpty()) {
                    errorText = "No matching images found. Try another keyword."
                }
            }.onFailure { err ->
                errorText = err.message ?: "Unable to reach online image catalog"
            }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        performSearch(searchQuery)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            shape = RoundedCornerShape(4.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Blue Square Top Header
                Surface(
                    color = PixelBlueHeader,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, tint = Color.White)
                            Text(
                                text = "Online Image Importer",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close online image importer", tint = Color.White)
                        }
                    }
                }

                // Mode Switcher (Search vs Direct URL)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = modeTab == 0,
                        onClick = { modeTab = 0 },
                        leadingIcon = { Icon(Icons.Default.Search, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Search Online") },
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.testTag("online_tab_search")
                    )
                    FilterChip(
                        selected = modeTab == 1,
                        onClick = { modeTab = 1 },
                        leadingIcon = { Icon(Icons.Default.Link, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Direct URL") },
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.testTag("online_tab_url")
                    )
                }

                if (modeTab == 0) {
                    val quickTopics = listOf("Abstract", "Gold Foil", "Neon", "Nature", "Landscape", "Texture", "Sky")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search online images...") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { performSearch(searchQuery) }),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("online_search_input")
                        )
                        Button(
                            onClick = { performSearch(searchQuery) },
                            shape = RoundedCornerShape(3.dp),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = "Search")
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickTopics.forEach { topic ->
                            FilterChip(
                                selected = searchQuery.equals(topic, ignoreCase = true),
                                onClick = {
                                    searchQuery = topic
                                    performSearch(topic)
                                },
                                label = { Text(topic) },
                                shape = RoundedCornerShape(3.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        when {
                            isLoading -> {
                                Column(
                                    modifier = Modifier.align(Alignment.Center),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(color = PixelBlueHeader)
                                    Text("Searching online images...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            errorText != null && searchResults.isEmpty() -> {
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        errorText ?: "",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(
                                        onClick = { performSearch(searchQuery) },
                                        shape = RoundedCornerShape(3.dp)
                                    ) {
                                        Text("Retry")
                                    }
                                }
                            }
                            else -> {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    contentPadding = PaddingValues(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(searchResults, key = { it.id }) { item ->
                                        OnlineImageCard(
                                            item = item,
                                            cachedBitmap = bitmapCache[item.thumbnailUrl],
                                            onBitmapLoaded = { bmp -> bitmapCache[item.thumbnailUrl] = bmp },
                                            onAddLayer = { onImportImageUrl(item.fullImageUrl, false) },
                                            onSetBackground = { onImportImageUrl(item.fullImageUrl, true) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Paste any direct PNG, JPG, or WebP image link to import directly onto your canvas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = directUrl,
                            onValueChange = { directUrl = it },
                            label = { Text("Image URL (https://...)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("online_direct_url_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { previewUrl = directUrl.trim().takeIf { it.isNotBlank() } },
                                shape = RoundedCornerShape(3.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Preview")
                            }
                            Button(
                                onClick = {
                                    val clean = directUrl.trim()
                                    if (clean.isNotBlank()) onImportImageUrl(clean, false)
                                },
                                shape = RoundedCornerShape(3.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PixelBlueHeader),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Layer")
                            }
                            Button(
                                onClick = {
                                    val clean = directUrl.trim()
                                    if (clean.isNotBlank()) onImportImageUrl(clean, true)
                                },
                                shape = RoundedCornerShape(3.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PixelTealAction),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Default.Wallpaper, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Set BG")
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            shape = RoundedCornerShape(3.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            val activePreview = previewUrl
                            if (activePreview == null) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        "Tap Preview to inspect remote image",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                RemotePreviewImage(
                                    url = activePreview,
                                    cached = bitmapCache[activePreview],
                                    onLoaded = { bmp -> bitmapCache[activePreview] = bmp },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineImageCard(
    item: OnlineImageResult,
    cachedBitmap: ImageBitmap?,
    onBitmapLoaded: (ImageBitmap) -> Unit,
    onAddLayer: () -> Unit,
    onSetBackground: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(3.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                RemotePreviewImage(
                    url = item.thumbnailUrl,
                    cached = cachedBitmap,
                    onLoaded = onBitmapLoaded,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Button(
                    onClick = onAddLayer,
                    shape = RoundedCornerShape(2.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                ) {
                    Text("Layer", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onSetBackground,
                    shape = RoundedCornerShape(2.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                ) {
                    Text("Set BG", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun RemotePreviewImage(
    url: String,
    cached: ImageBitmap?,
    onLoaded: (ImageBitmap) -> Unit,
    modifier: Modifier = Modifier
) {
    val bmp by produceState<ImageBitmap?>(initialValue = cached, key1 = url) {
        if (cached != null) {
            value = cached
            return@produceState
        }
        val bytes = OnlineImageRepository.downloadImageBytes(url).getOrNull()
        if (bytes != null) {
            val decoded = withContext(Dispatchers.IO) {
                val opts = BitmapFactory.Options().apply { inSampleSize = 1 }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
            }
            if (decoded != null) {
                onLoaded(decoded)
                value = decoded
            }
        }
    }

    if (bmp != null) {
        Image(
            bitmap = bmp!!,
            contentDescription = "Online image preview",
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
        }
    }
}
