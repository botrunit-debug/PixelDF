package com.example.ui

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ActiveSheet
import com.example.model.InlineInspectorPanel
import com.example.model.StudioDockTab
import com.example.ui.canvas.VectorCanvas
import com.example.ui.components.AboutPixelDFDialog
import com.example.ui.components.CustomColorPickerDialog
import com.example.ui.components.ExportSheet
import com.example.ui.components.FontPickerDialog
import com.example.ui.components.NodeJoinMenuDialog
import com.example.ui.components.OnlineImageDialog
import com.example.ui.components.PixelDFTopBar
import com.example.ui.components.PixelLabBottomNavigationDock
import com.example.ui.components.PixelLabFloatingPopupOverlay
import com.example.ui.components.PixelLabLayersDrawer
import com.example.ui.components.ProjectsPlpModal
import com.example.ui.components.QuotesPickerDialog
import com.example.ui.components.SaveAsProjectDialog
import com.example.ui.components.SvgPathDataDialog
import com.example.ui.components.TextEditorDialog
import com.example.ui.theme.VectorCraftTheme
import com.example.viewmodel.StudioEvent
import com.example.viewmodel.VectorCraftViewModel

private enum class PhotoPickMode {
    IMAGE_LAYER,
    BG_IMAGE,
    TRACE_VECTORS,
    TEXTURE_IMAGE
}

@Composable
fun VectorCraftStudioScreen(viewModel: VectorCraftViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var fitTrigger by remember { mutableIntStateOf(0) }
    var pendingPngScale by remember { mutableFloatStateOf(1f) }
    var photoPickMode by remember { mutableStateOf(PhotoPickMode.IMAGE_LAYER) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    BackHandler(
        enabled = uiState.shapeBuilder.stylePickerRegionId != null ||
            uiState.shapeBuilder.isActive ||
            uiState.penConfig.joinMenuNodeId != null ||
            uiState.layersDrawerOpen ||
            uiState.activeSheet != ActiveSheet.NONE ||
            uiState.activeInlinePanel != InlineInspectorPanel.NONE ||
            uiState.tabPopupVisible
    ) {
        when {
            uiState.shapeBuilder.stylePickerRegionId != null -> viewModel.openShapeBuilderRegionStylePicker(null)
            uiState.shapeBuilder.isActive -> viewModel.cancelShapeBuilderSession()
            uiState.penConfig.joinMenuNodeId != null -> viewModel.openNodeJoinMenu(null)
            uiState.layersDrawerOpen -> viewModel.closeLayersDrawer()
            uiState.activeSheet != ActiveSheet.NONE -> viewModel.closeSheet()
            uiState.activeInlinePanel != InlineInspectorPanel.NONE -> viewModel.closeInlinePanel()
            else -> viewModel.closeTabPopup()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            when (photoPickMode) {
                PhotoPickMode.IMAGE_LAYER -> viewModel.importImageLayerFromUri(uri, fillArtboard = false)
                PhotoPickMode.BG_IMAGE -> viewModel.importImageLayerFromUri(uri, fillArtboard = true)
                PhotoPickMode.TRACE_VECTORS -> viewModel.tracePhotoFromUri(uri)
                PhotoPickMode.TEXTURE_IMAGE -> viewModel.importTextureFromUri(uri)
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            viewModel.importImageLayerFromUri(uri, fillArtboard = false)
        }
    }

    fun launchCameraCapture() {
        val uri = viewModel.createCameraCaptureUri()
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    val openSvgOrZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importSvgOrZipFromUri(uri)
        }
    }

    val openFontLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importCustomFontFromUri(uri)
        }
    }

    val openFontsMultiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importCustomFontsFromUris(uris)
        }
    }

    val openFontsFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            viewModel.importCustomFontsFromFolder(treeUri)
        }
    }

    val createSvgLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/svg+xml")
    ) { uri ->
        if (uri != null) viewModel.writeSvgToUri(uri)
    }

    val createPngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) viewModel.writePngToUri(uri, pendingPngScale)
    }

    val createJpgLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/jpeg")
    ) { uri ->
        if (uri != null) viewModel.writeJpgToUri(uri, pendingPngScale)
    }

    val createWebpLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/webp")
    ) { uri ->
        if (uri != null) viewModel.writeWebpToUri(uri, pendingPngScale)
    }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) viewModel.writePdfToUri(uri)
    }

    val createZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) viewModel.writeZipToUri(uri)
    }

    val createAiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/postscript")
    ) { uri ->
        if (uri != null) viewModel.writeAiToUri(uri)
    }

    val safeTitle = uiState.document.title
        .replace(Regex("[^a-zA-Z0-9_-]"), "_")
        .ifBlank { "pixeldf" }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is StudioEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.text)
                }
                is StudioEvent.LaunchShareIntent -> {
                    try {
                        context.startActivity(event.intent)
                    } catch (_: ActivityNotFoundException) {
                        snackbarHostState.showSnackbar("No app available to share file")
                    }
                }
            }
        }
    }

    VectorCraftTheme(darkTheme = uiState.settings.darkChrome) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    PixelDFTopBar(
                        uiState = uiState,
                        onAddText = { viewModel.addQuickText() },
                        onAddDate = viewModel::addQuickDate,
                        onOpenStickers = {
                            viewModel.selectDockTab(StudioDockTab.SHAPES)
                            viewModel.toggleInlinePanel(InlineInspectorPanel.STICKERS)
                        },
                        onAddShape = {
                            viewModel.selectDockTab(StudioDockTab.SHAPES)
                            viewModel.toggleInlinePanel(InlineInspectorPanel.SHAPE_LIBRARY)
                        },
                        onAddImageLayer = {
                            photoPickMode = PhotoPickMode.IMAGE_LAYER
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onTakeCameraPhoto = ::launchCameraCapture,
                        onUseGalleryBg = {
                            photoPickMode = PhotoPickMode.BG_IMAGE
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onSelectTool = viewModel::selectTool,
                        onSaveProjectAs = { viewModel.openSheet(ActiveSheet.SAVE_PROJECT_DIALOG) },
                        onSaveImage = { viewModel.openSheet(ActiveSheet.EXPORT) },
                        onOpenProjects = { viewModel.openSheet(ActiveSheet.PROJECTS) },
                        onOpenExport = { viewModel.openSheet(ActiveSheet.EXPORT) },
                        onOpenQuotes = { viewModel.openSheet(ActiveSheet.QUOTES) },
                        onExportPdf = { createPdfLauncher.launch("$safeTitle.pdf") },
                        onExportSvg = { createSvgLauncher.launch("$safeTitle.svg") },
                        onExportAi = { createAiLauncher.launch("$safeTitle.ai") },
                        onImportSvgOrPlp = {
                            openSvgOrZipLauncher.launch(arrayOf("*/*"))
                        },
                        onOpenOnlineImage = { viewModel.openSheet(ActiveSheet.ONLINE_IMAGE) },
                        onOpenBgRemove = viewModel::openBackgroundRemoveTool,
                        onOpenCanvasSize = {
                            viewModel.selectDockTab(StudioDockTab.LAYERS)
                            viewModel.toggleInlinePanel(InlineInspectorPanel.CANVAS_SIZE)
                        },
                        onToggleTheme = { viewModel.setDarkChrome(!uiState.settings.darkChrome) },
                        onOpenAbout = { viewModel.openSheet(ActiveSheet.ABOUT) },
                        onEditSelectedText = viewModel::openTextEditorForSelected,
                        onDuplicateSelected = viewModel::duplicateSelected,
                        onDeleteSelected = viewModel::deleteSelected,
                        onToggleInlinePanel = viewModel::toggleInlinePanel,
                        onMoveSelectedLayer = { moveUp ->
                            uiState.primarySelectedElement?.let { viewModel.moveLayer(it.id, moveUp) }
                        },
                        onUndo = viewModel::undo,
                        onRedo = viewModel::redo,
                        onFitZoom = { fitTrigger++ },
                        onToggleZoomLock = viewModel::toggleZoomLock,
                        onToggleGrid = { viewModel.setShowGrid(!uiState.settings.showGrid) },
                        onToggleLayersDrawer = viewModel::toggleLayersDrawer,
                        modifier = Modifier.zIndex(2f)
                    )
                },
                bottomBar = {
                    PixelLabBottomNavigationDock(
                        uiState = uiState,
                        onSelectTab = viewModel::selectDockTab,
                        onSelectTool = viewModel::selectTool,
                        onToggleInlinePanel = viewModel::toggleInlinePanel,
                        onConvertToPath = viewModel::convertSelectedToPath,
                        onToggleSnap = { viewModel.setSnapToGrid(!uiState.settings.snapToGrid) },
                        onUndo = viewModel::undo,
                        onRedo = viewModel::redo,
                        onUndoPenPoint = viewModel::undoLastPenNode,
                        onFinishPenPath = viewModel::finishPenPath,
                        onToggleNodeSmooth = { viewModel.toggleSelectedNodeSmooth() },
                        onOpenJoinMenuForSelected = {
                            uiState.selectedNodeId?.let { viewModel.openNodeJoinMenu(it) }
                        },
                        onInsertMidpointNode = viewModel::insertMidpointNode,
                        onTogglePathClosed = viewModel::toggleSelectedPathClosed,
                        onDeleteNode = { viewModel.deleteSelectedNode() },
                        onSplitPathAtNode = { viewModel.splitSelectedPathAtNode() },
                        onJoinOpenPaths = viewModel::joinSelectedOpenPaths,
                        onRevertToPen = viewModel::revertSelectedPathToPen,
                        onTogglePenDefaultSmooth = viewModel::togglePenDefaultSmooth,
                        onTogglePenConstrainAngle = viewModel::togglePenConstrainAngle,
                        onTogglePenBreakSymmetry = viewModel::togglePenBreakSymmetry,
                        onTogglePenAutoAddDelete = viewModel::togglePenAutoAddDelete,
                        onOpenSvgPathData = { viewModel.openSheet(ActiveSheet.SVG_PATH_DATA) },
                        onEnterShapeBuilder = viewModel::enterShapeBuilder,
                        onToggleShapeBuilderDelete = viewModel::toggleShapeBuilderDeleteMode,
                        onToggleShapeBuilderIntersections = viewModel::toggleShapeBuilderIntersections,
                        onApplyShapeBuilder = viewModel::applyShapeBuilderSession,
                        onCancelShapeBuilder = viewModel::cancelShapeBuilderSession,
                        modifier = Modifier.zIndex(2f)
                    )
                },
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.navigationBarsPadding()
                    )
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .clipToBounds()
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clipToBounds()
                    ) {
                        VectorCanvas(
                            uiState = uiState,
                            viewModel = viewModel,
                            fitTrigger = fitTrigger,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                                .clipToBounds()
                        )

                        // Draggable & Resizable Square Popup for Bottom Navigation Tabs & Inspectors
                        PixelLabFloatingPopupOverlay(
                            uiState = uiState,
                            onClosePopup = viewModel::closeTabPopup,
                            onBackToTabTools = viewModel::closeInlinePanel,
                            onToggleInlinePanel = viewModel::toggleInlinePanel,
                            onToggleLayersDrawer = viewModel::toggleLayersDrawer,
                            onMergeLayers = viewModel::mergeSelectedOrVisibleLayers,
                            onSelectTool = viewModel::selectTool,
                            onOpenProjects = { viewModel.openSheet(ActiveSheet.PROJECTS) },
                            onOpenDocument = { doc ->
                                viewModel.openDocument(doc)
                                viewModel.closeTabPopup()
                                fitTrigger++
                            },
                            onAddText = { viewModel.addQuickText() },
                            onEditSelectedText = viewModel::openTextEditorForSelected,
                            onAddShapeItem = viewModel::addShapeLibraryItem,
                            onAddSticker = viewModel::addSticker,
                            onAddImageLayer = {
                                photoPickMode = PhotoPickMode.IMAGE_LAYER
                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onTakeCameraPhoto = ::launchCameraCapture,
                            onUseGalleryBg = {
                                photoPickMode = PhotoPickMode.BG_IMAGE
                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onImportCustomFont = {
                                openFontLauncher.launch(arrayOf("*/*"))
                            },
                            onOpenFontPicker = viewModel::openFontPicker,
                            onImportTexture = {
                                photoPickMode = PhotoPickMode.TEXTURE_IMAGE
                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onUpdateStyle = viewModel::updateSelectedStyle,
                            onUpdateElement = viewModel::updateSelectedElementProps,
                            onUpdateCanvasEffects = viewModel::updateCanvasEffects,
                            onNudge = viewModel::nudgeSelected,
                            onAlign = viewModel::alignSelected,
                            onResizeArtboard = viewModel::resizeArtboard,
                            onSetArtboardBg = viewModel::updateArtboardBackground,
                            onSetGridDivisions = viewModel::setGridDivisions,
                            onToggleSnap = { viewModel.setSnapToGrid(!uiState.settings.snapToGrid) },
                            onApplyBoolean = viewModel::applyBooleanOp,
                            onToggleMultiSelect = viewModel::toggleMultiSelectMode,
                            onConvertToPath = viewModel::convertSelectedToPath,
                            onDuplicateSelected = viewModel::duplicateSelected,
                            onDeleteSelected = viewModel::deleteSelected,
                            onMoveSelectedLayer = { moveUp ->
                                uiState.primarySelectedElement?.let { el -> viewModel.moveLayer(el.id, moveUp) }
                            },
                            onToggleGrid = { viewModel.setShowGrid(!uiState.settings.showGrid) },
                            onToggleTheme = { viewModel.setDarkChrome(!uiState.settings.darkChrome) },
                            onImportSvg = {
                                openSvgOrZipLauncher.launch(arrayOf("*/*"))
                            },
                            onTracePhoto = {
                                photoPickMode = PhotoPickMode.TRACE_VECTORS
                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onFitZoom = { fitTrigger++ },
                            onJoinOpenPaths = viewModel::joinSelectedOpenPaths,
                            onOpenSvgPathData = { viewModel.openSheet(ActiveSheet.SVG_PATH_DATA) },
                            onEnterShapeBuilder = viewModel::enterShapeBuilder,
                            onOpenOnlineImage = { viewModel.openSheet(ActiveSheet.ONLINE_IMAGE) },
                            onOpenBgRemove = viewModel::openBackgroundRemoveTool,
                            onAutoRemoveBg = viewModel::autoRemoveBackgroundForSelected,
                            onOpenQuotes = { viewModel.openSheet(ActiveSheet.QUOTES) },
                            modifier = Modifier.fillMaxSize()
                        )

                        // Layers panel anchored on top-left strictly below TopBar at 30% black opacity
                        PixelLabLayersDrawer(
                            uiState = uiState,
                            onDismiss = viewModel::closeLayersDrawer,
                            onSelectLayer = { id -> viewModel.selectElementById(id) },
                            onMoveLayer = viewModel::moveLayer,
                            onToggleVisibility = viewModel::toggleLayerVisibility,
                            onToggleLock = viewModel::toggleLayerLock,
                            onToggleClipMask = viewModel::toggleLayerClipMask,
                            onRenameLayer = viewModel::renameLayer,
                            onDuplicateLayer = viewModel::duplicateLayerById,
                            onDeleteLayer = viewModel::deleteLayer,
                            onSelectAll = viewModel::selectAllLayers,
                            onToggleMultiSelect = viewModel::toggleMultiSelectMode,
                            onMergeLayers = viewModel::mergeSelectedOrVisibleLayers,
                            onEnterShapeBuilder = viewModel::enterShapeBuilder,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {

                when (uiState.activeSheet) {
                    ActiveSheet.PROJECTS -> {
                        ProjectsPlpModal(
                            uiState = uiState,
                            onDismiss = viewModel::closeSheet,
                            onOpenDocument = { doc ->
                                viewModel.openDocument(doc)
                                fitTrigger++
                            },
                            onRenameProject = viewModel::renameProjectById,
                            onShareProject = { doc -> viewModel.shareZipBundle(doc) },
                            onDeleteProject = viewModel::deleteProject,
                            onCreateBlank = { title, w, h, bg ->
                                viewModel.createNewProject(title, w, h, bg)
                                fitTrigger++
                            },
                            onImportPlpOrSvg = {
                                openSvgOrZipLauncher.launch(arrayOf("*/*"))
                            }
                        )
                    }
                    ActiveSheet.EXPORT -> {
                        ExportSheet(
                            svgPreview = viewModel.getCurrentSvgContent(),
                            onDismiss = viewModel::closeSheet,
                            onShareSvg = viewModel::shareSvg,
                            onSaveSvgFile = { createSvgLauncher.launch("$safeTitle.svg") },
                            onShareAi = viewModel::shareAi,
                            onSaveAiFile = { createAiLauncher.launch("$safeTitle.ai") },
                            onSharePng = { scale -> viewModel.sharePng(scale) },
                            onSavePngFile = { scale ->
                                pendingPngScale = scale
                                createPngLauncher.launch("$safeTitle.png")
                            },
                            onShareJpg = { scale -> viewModel.shareJpg(scale) },
                            onSaveJpgFile = { scale ->
                                pendingPngScale = scale
                                createJpgLauncher.launch("$safeTitle.jpg")
                            },
                            onShareWebp = { scale -> viewModel.shareWebp(scale) },
                            onSaveWebpFile = { scale ->
                                pendingPngScale = scale
                                createWebpLauncher.launch("$safeTitle.webp")
                            },
                            onSharePdf = viewModel::sharePdf,
                            onSavePdfFile = { createPdfLauncher.launch("$safeTitle.pdf") },
                            onShareZip = { viewModel.shareZipBundle() },
                            onSaveZipFile = { createZipLauncher.launch("$safeTitle.plp.zip") },
                            onCopiedSvg = { viewModel.closeSheet() }
                        )
                    }
                    ActiveSheet.SVG_PATH_DATA -> {
                        SvgPathDataDialog(
                            pathData = viewModel.getSelectedOrDocumentSvgPathData(),
                            onDismiss = viewModel::closeSheet,
                            onShareSvg = viewModel::shareSvg,
                            onSaveSvgFile = { createSvgLauncher.launch("$safeTitle.svg") },
                            onCopied = viewModel::closeSheet
                        )
                    }
                    ActiveSheet.QUOTES -> {
                        QuotesPickerDialog(
                            onDismiss = viewModel::closeSheet,
                            onSelectQuote = viewModel::insertQuote
                        )
                    }
                    ActiveSheet.SAVE_PROJECT_DIALOG -> {
                        SaveAsProjectDialog(
                            initialName = if (uiState.document.title == "Default") "" else uiState.document.title,
                            onDismiss = viewModel::closeSheet,
                            onConfirm = viewModel::saveProjectAs
                        )
                    }
                    ActiveSheet.ONLINE_IMAGE -> {
                        OnlineImageDialog(
                            onDismiss = viewModel::closeSheet,
                            onImportImageUrl = { url, fillArtboard ->
                                viewModel.importImageFromUrl(url, fillArtboard)
                            }
                        )
                    }
                    ActiveSheet.FONT_PICKER -> {
                        val targetTextEl = uiState.primarySelectedElement
                            ?.takeIf { it.type == com.example.model.ShapeType.TEXT }
                            ?: uiState.document.elements.lastOrNull { it.type == com.example.model.ShapeType.TEXT }
                        FontPickerDialog(
                            initialText = targetTextEl?.text ?: "New Text",
                            initialFontKey = targetTextEl?.customFontPath,
                            allFonts = uiState.installedFonts,
                            recentFontIds = uiState.settings.recentFontIds,
                            onImportFontFiles = {
                                openFontsMultiLauncher.launch(arrayOf("*/*"))
                            },
                            onImportFontFolder = {
                                openFontsFolderLauncher.launch(null)
                            },
                            onDeleteUserFont = viewModel::deleteCustomFont,
                            onDismiss = viewModel::closeSheet,
                            onConfirm = { pickedFont, editedText ->
                                viewModel.applyFontSelection(pickedFont, editedText)
                            }
                        )
                    }
                    ActiveSheet.ABOUT -> {
                        AboutPixelDFDialog(onDismiss = viewModel::closeSheet)
                    }
                    ActiveSheet.NONE -> {}
                }

                uiState.penConfig.joinMenuNodeId?.let { joinNodeId ->
                    val currentJoin = uiState.primarySelectedElement?.nodes?.find { it.id == joinNodeId }?.joinType
                    NodeJoinMenuDialog(
                        currentJoinType = currentJoin,
                        onSelectJoinType = { jt -> viewModel.setSelectedNodeJoinType(jt, joinNodeId) },
                        onSplitPath = { viewModel.splitSelectedPathAtNode(joinNodeId) },
                        onDeleteNode = { viewModel.deleteSelectedNode(joinNodeId) },
                        onDismiss = { viewModel.openNodeJoinMenu(null) }
                    )
                }

                uiState.editingTextElement?.let { textEl ->
                    TextEditorDialog(
                        element = textEl,
                        onDismiss = viewModel::dismissTextEditor,
                        onSave = { newText ->
                            viewModel.saveTextEdit(textEl.id, newText)
                        }
                    )
                }

                uiState.shapeBuilder.stylePickerRegionId?.let { regionId ->
                    val targetRegion = uiState.shapeBuilder.regions.find { it.id == regionId }
                    if (targetRegion != null) {
                        CustomColorPickerDialog(
                            initialArgb = targetRegion.fillColor,
                            onDismiss = { viewModel.openShapeBuilderRegionStylePicker(null) },
                            onConfirm = { pickedArgb ->
                                viewModel.setShapeBuilderRegionColor(regionId, pickedArgb)
                            }
                        )
                    }
                }
            }
        }
    }
}
