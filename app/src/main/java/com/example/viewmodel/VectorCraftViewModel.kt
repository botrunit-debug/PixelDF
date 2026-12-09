package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.OnlineImageRepository
import com.example.data.ProjectRepository
import com.example.data.ShapeLibraryItem
import com.example.data.StudioPreferences
import com.example.data.StudioSettings
import com.example.data.TemplateFactory
import com.example.data.VectorCraftDatabase
import com.example.data.VectorStickerPreset
import com.example.engine.AiExporter
import com.example.engine.AiImporter
import com.example.engine.FontFormatImporter
import com.example.engine.IntersectionPoint
import com.example.engine.PdfExporter
import com.example.engine.PngExporter
import com.example.engine.ShapeBuilderEngine
import com.example.engine.ShapeBuilderRegion
import com.example.engine.StudioAssetCache
import com.example.engine.SvgExporter
import com.example.engine.SvgImporter
import com.example.engine.VectorPathUtils
import com.example.model.ActiveSheet
import com.example.model.BezierNode
import com.example.model.BooleanOp
import com.example.model.CanvasEffects
import com.example.model.EditorTool
import com.example.model.FillMode
import com.example.model.InlineInspectorPanel
import com.example.model.InstalledFont
import com.example.model.NodeJoinType
import com.example.model.ShapeType
import com.example.model.SmartGuideLine
import com.example.model.StudioDockTab
import com.example.model.Vec2
import com.example.model.VectorDocument
import com.example.model.VectorElement
import com.example.model.VectorStyle
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class CanvasViewport(
    val scale: Float = 0.65f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
)

enum class AlignTarget {
    LEFT, CENTER_H, RIGHT, TOP, CENTER_V, BOTTOM
}

data class PenToolConfig(
    val defaultSmooth: Boolean = false,
    val constrainAngle: Boolean = false,
    val breakHandleSymmetry: Boolean = false,
    val autoAddDeleteAnchor: Boolean = true,
    val hoverCursorDoc: Vec2? = null,
    val joinMenuNodeId: String? = null,
    val editingExistingPathId: String? = null
)

data class ShapeBuilderState(
    val isActive: Boolean = false,
    val isComputing: Boolean = false,
    val deleteMode: Boolean = false,
    val showIntersections: Boolean = true,
    val sourceElementIds: Set<String> = emptySet(),
    val regions: List<ShapeBuilderRegion> = emptyList(),
    val intersections: List<IntersectionPoint> = emptyList(),
    val activeSelectedRegionIds: Set<Int> = emptySet(),
    val hoveredRegionId: Int? = null,
    val stylePickerRegionId: Int? = null
)

data class StudioUiState(
    val document: VectorDocument = TemplateFactory.defaultStudioCard(),
    val allProjects: List<VectorDocument> = emptyList(),
    val activeTool: EditorTool = EditorTool.SELECT,
    val activeTab: StudioDockTab = StudioDockTab.TEXT,
    val tabPopupVisible: Boolean = false,
    val activeInlinePanel: InlineInspectorPanel = InlineInspectorPanel.NONE,
    val layersDrawerOpen: Boolean = false,
    val zoomLocked: Boolean = false,
    val smartGuides: List<SmartGuideLine> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
    val selectedNodeId: String? = null,
    val selectedNodeIds: Set<String> = emptySet(),
    val multiSelectMode: Boolean = false,
    val activeStyle: VectorStyle = VectorStyle(),
    val activeSheet: ActiveSheet = ActiveSheet.NONE,
    val penDraftNodes: List<BezierNode> = emptyList(),
    val penConfig: PenToolConfig = PenToolConfig(),
    val freehandDraft: List<Vec2> = emptyList(),
    val shapeDraft: VectorElement? = null,
    val shapeBuilder: ShapeBuilderState = ShapeBuilderState(),
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val viewport: CanvasViewport = CanvasViewport(),
    val settings: StudioSettings = StudioSettings(),
    val editingTextElement: VectorElement? = null,
    val installedFonts: List<InstalledFont> = emptyList()
) {
    val primarySelectedElement: VectorElement?
        get() = selectedIds.lastOrNull()?.let { id -> document.elements.find { it.id == id } }
}

sealed class StudioEvent {
    data class ShowMessage(val text: String) : StudioEvent()
    data class LaunchShareIntent(val intent: Intent) : StudioEvent()
}

class VectorCraftViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = VectorCraftDatabase.getInstance(application).projectDao()
    private val repository = ProjectRepository(dao)
    private val preferences = StudioPreferences(application)

    private val _doc = MutableStateFlow(TemplateFactory.defaultStudioCard())
    private val _activeTool = MutableStateFlow(EditorTool.SELECT)
    private val _activeTab = MutableStateFlow(StudioDockTab.TEXT)
    private val _tabPopupVisible = MutableStateFlow(false)
    private val _activeInlinePanel = MutableStateFlow(InlineInspectorPanel.NONE)
    private val _layersDrawerOpen = MutableStateFlow(false)
    private val _zoomLocked = MutableStateFlow(false)
    private val _smartGuides = MutableStateFlow<List<SmartGuideLine>>(emptyList())
    private val _selectedIds = MutableStateFlow<Set<String>>(emptySet())
    private val _selectedNodeIds = MutableStateFlow<Set<String>>(emptySet())
    private val _multiSelectMode = MutableStateFlow(false)
    private val _activeStyle = MutableStateFlow(
        VectorStyle(
            fillMode = FillMode.SOLID,
            fillColor = 0xFF2563EB,
            gradientEndColor = 0xFF06D6A0,
            strokeColor = 0xFF0F172A,
            strokeWidth = 5f,
            cornerRadius = 24f
        )
    )
    private val _activeSheet = MutableStateFlow(ActiveSheet.NONE)
    private val _penDraft = MutableStateFlow<List<BezierNode>>(emptyList())
    private val _penConfig = MutableStateFlow(PenToolConfig())
    private val _freehandDraft = MutableStateFlow<List<Vec2>>(emptyList())
    private val _shapeDraft = MutableStateFlow<VectorElement?>(null)
    private val _shapeBuilder = MutableStateFlow(ShapeBuilderState())
    private val _viewport = MutableStateFlow(CanvasViewport())
    private val _editingTextElement = MutableStateFlow<VectorElement?>(null)
    private val _installedFonts = MutableStateFlow<List<InstalledFont>>(emptyList())

    private val undoStack = ArrayDeque<VectorDocument>()
    private val redoStack = ArrayDeque<VectorDocument>()
    private val _historyFlags = MutableStateFlow(false to false)

    private val _events = MutableSharedFlow<StudioEvent>()
    val events: SharedFlow<StudioEvent> = _events.asSharedFlow()

    private val uiChromeFlow = combine(
        _activeTool,
        _activeTab,
        _tabPopupVisible,
        _activeInlinePanel,
        _layersDrawerOpen,
        _zoomLocked,
        _smartGuides
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        ChromeSnapshot(
            tool = arr[0] as EditorTool,
            tab = arr[1] as StudioDockTab,
            tabPopupVisible = arr[2] as Boolean,
            inlinePanel = arr[3] as InlineInspectorPanel,
            layersOpen = arr[4] as Boolean,
            zoomLocked = arr[5] as Boolean,
            guides = arr[6] as List<SmartGuideLine>
        )
    }

    private val selectionFlow = combine(
        _selectedIds,
        _selectedNodeIds,
        _multiSelectMode,
        _activeStyle,
        _activeSheet,
        _editingTextElement
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val nodeIds = arr[1] as Set<String>
        SelectionSnapshot(
            selectedIds = arr[0] as Set<String>,
            selectedNodeIds = nodeIds,
            multiSelect = arr[2] as Boolean,
            style = arr[3] as VectorStyle,
            sheet = arr[4] as ActiveSheet,
            editingText = arr[5] as VectorElement?
        )
    }

    private val draftFlow = combine(
        _penDraft,
        _penConfig,
        _freehandDraft,
        _shapeDraft,
        _shapeBuilder,
        _historyFlags,
        _viewport,
        _installedFonts
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val hist = arr[5] as Pair<Boolean, Boolean>
        @Suppress("UNCHECKED_CAST")
        DraftSnapshot(
            pen = arr[0] as List<BezierNode>,
            penConfig = arr[1] as PenToolConfig,
            freehand = arr[2] as List<Vec2>,
            shape = arr[3] as VectorElement?,
            shapeBuilder = arr[4] as ShapeBuilderState,
            canUndo = hist.first,
            canRedo = hist.second,
            viewport = arr[6] as CanvasViewport,
            fonts = arr[7] as List<InstalledFont>
        )
    }

    val uiState: StateFlow<StudioUiState> = combine(
        _doc,
        repository.allDocuments,
        uiChromeFlow,
        selectionFlow,
        draftFlow,
        preferences.settingsFlow
    ) { arr ->
        val doc = arr[0] as VectorDocument
        @Suppress("UNCHECKED_CAST")
        val projects = arr[1] as List<VectorDocument>
        val chrome = arr[2] as ChromeSnapshot
        val sel = arr[3] as SelectionSnapshot
        val draft = arr[4] as DraftSnapshot
        val settings = arr[5] as StudioSettings

        StudioUiState(
            document = doc,
            allProjects = projects,
            activeTool = chrome.tool,
            activeTab = chrome.tab,
            tabPopupVisible = chrome.tabPopupVisible,
            activeInlinePanel = chrome.inlinePanel,
            layersDrawerOpen = chrome.layersOpen,
            zoomLocked = chrome.zoomLocked,
            smartGuides = chrome.guides,
            selectedIds = sel.selectedIds,
            selectedNodeId = sel.selectedNodeIds.lastOrNull(),
            selectedNodeIds = sel.selectedNodeIds,
            multiSelectMode = sel.multiSelect,
            activeStyle = sel.style,
            activeSheet = sel.sheet,
            penDraftNodes = draft.pen,
            penConfig = draft.penConfig,
            freehandDraft = draft.freehand,
            shapeDraft = draft.shape,
            shapeBuilder = draft.shapeBuilder,
            canUndo = draft.canUndo,
            canRedo = draft.canRedo,
            viewport = draft.viewport,
            settings = settings,
            editingTextElement = sel.editingText,
            installedFonts = draft.fonts
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StudioUiState()
    )

    init {
        StudioAssetCache.init(application)
        _installedFonts.value = StudioAssetCache.listAllFonts(application)
        viewModelScope.launch {
            repository.ensureSeedTemplates()
            val savedDefault = repository.getDocument("template_pixeldf_default")
                ?: repository.getDocument("template_craft_emblem")
            if (savedDefault != null) {
                _doc.value = savedDefault
                savedDefault.elements.firstOrNull()?.let { first ->
                    _selectedIds.value = setOf(first.id)
                }
            }
        }
    }

    private fun refreshHistoryFlags() {
        _historyFlags.value = undoStack.isNotEmpty() to redoStack.isNotEmpty()
    }

    fun pushUndoCheckpoint() {
        undoStack.addLast(_doc.value)
        if (undoStack.size > 40) undoStack.removeFirst()
        redoStack.clear()
        refreshHistoryFlags()
    }

    private fun persistCurrentDocument() {
        val snapshot = _doc.value
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveDocument(snapshot)
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.addLast(_doc.value)
        _doc.value = undoStack.removeLast()
        _selectedIds.value = emptySet()
        _selectedNodeIds.value = emptySet()
        _shapeBuilder.value = ShapeBuilderState()
        _penConfig.update { it.copy(joinMenuNodeId = null, editingExistingPathId = null) }
        refreshHistoryFlags()
        persistCurrentDocument()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.addLast(_doc.value)
        _doc.value = redoStack.removeLast()
        _selectedIds.value = emptySet()
        _selectedNodeIds.value = emptySet()
        _shapeBuilder.value = ShapeBuilderState()
        _penConfig.update { it.copy(joinMenuNodeId = null, editingExistingPathId = null) }
        refreshHistoryFlags()
        persistCurrentDocument()
    }

    fun selectDockTab(tab: StudioDockTab) {
        if (_activeTab.value == tab && _tabPopupVisible.value && _activeInlinePanel.value == InlineInspectorPanel.NONE) {
            _tabPopupVisible.value = false
        } else {
            _activeTab.value = tab
            _tabPopupVisible.value = true
            _activeInlinePanel.value = InlineInspectorPanel.NONE
        }
        val pathEditing = _activeTool.value in setOf(
            EditorTool.SELECT,
            EditorTool.NODE_EDIT,
            EditorTool.CONVERT_ANCHOR,
            EditorTool.SMOOTH_PATH,
            EditorTool.ERASE_PATH
        )
        if (tab != StudioDockTab.SHAPES && !pathEditing) {
            selectTool(EditorTool.SELECT)
        }
    }

    fun closeTabPopup() {
        _tabPopupVisible.value = false
        _activeInlinePanel.value = InlineInspectorPanel.NONE
    }

    fun toggleInlinePanel(panel: InlineInspectorPanel) {
        _activeInlinePanel.update { current ->
            val next = if (current == panel) InlineInspectorPanel.NONE else panel
            if (next != InlineInspectorPanel.NONE) {
                _tabPopupVisible.value = true
            }
            next
        }
    }

    fun closeInlinePanel() {
        _activeInlinePanel.value = InlineInspectorPanel.NONE
    }

    fun toggleLayersDrawer() {
        _layersDrawerOpen.update { !it }
    }

    fun closeLayersDrawer() {
        _layersDrawerOpen.value = false
    }

    fun toggleZoomLock() {
        _zoomLocked.update { !it }
    }

    fun selectTool(tool: EditorTool) {
        if (tool == EditorTool.SHAPE_BUILDER) {
            enterShapeBuilder()
            return
        }
        if (_shapeBuilder.value.isActive) {
            _shapeBuilder.value = ShapeBuilderState()
        }
        if (_activeTool.value == EditorTool.PEN && tool != EditorTool.PEN && _penDraft.value.size >= 2) {
            finishPenPath(closed = false)
        } else if (tool != EditorTool.PEN) {
            _penDraft.value = emptyList()
            _penConfig.update { it.copy(hoverCursorDoc = null, editingExistingPathId = null) }
        }
        _activeTool.value = tool
        val keepInline = tool in setOf(
            EditorTool.SELECT,
            EditorTool.NODE_EDIT,
            EditorTool.CONVERT_ANCHOR,
            EditorTool.SMOOTH_PATH,
            EditorTool.ERASE_PATH
        )
        if (!keepInline) {
            _activeInlinePanel.value = InlineInspectorPanel.NONE
        }
    }

    fun enterShapeBuilder() {
        val doc = _doc.value
        val selectedTargets = doc.elements.filter {
            it.id in _selectedIds.value && ShapeBuilderEngine.isEligibleElement(it)
        }
        val targets = if (selectedTargets.size >= 2) {
            selectedTargets
        } else {
            doc.elements.filter { ShapeBuilderEngine.isEligibleElement(it) }
        }
        if (targets.size < 2) {
            emitMessage("Need 2+ closed shapes or paths to use Shape Builder")
            return
        }
        val targetIds = targets.map { it.id }.toSet()
        _tabPopupVisible.value = false
        _activeInlinePanel.value = InlineInspectorPanel.NONE
        _layersDrawerOpen.value = false
        _penDraft.value = emptyList()
        _penConfig.update { it.copy(hoverCursorDoc = null, editingExistingPathId = null, joinMenuNodeId = null) }
        _activeTool.value = EditorTool.SHAPE_BUILDER
        _shapeBuilder.value = ShapeBuilderState(
            isActive = true,
            isComputing = true,
            sourceElementIds = targetIds
        )
        viewModelScope.launch {
            val result = ShapeBuilderEngine.computeRegionsAsync(targets)
            _shapeBuilder.update { current ->
                if (!current.isActive || current.sourceElementIds != targetIds) current
                else current.copy(
                    isComputing = false,
                    regions = result.regions,
                    intersections = result.intersections
                )
            }
            if (result.regions.isEmpty()) {
                emitMessage("No closed regions detected from selected shapes")
            }
        }
    }

    fun toggleShapeBuilderDeleteMode() {
        _shapeBuilder.update { it.copy(deleteMode = !it.deleteMode, activeSelectedRegionIds = emptySet()) }
    }

    fun toggleShapeBuilderIntersections() {
        _shapeBuilder.update { it.copy(showIntersections = !it.showIntersections) }
    }

    fun hoverShapeBuilderAt(docPt: Vec2?) {
        val st = _shapeBuilder.value
        if (!st.isActive || st.isComputing) return
        val hitId = if (docPt != null) ShapeBuilderEngine.regionAt(st.regions, docPt)?.id else null
        if (hitId != st.hoveredRegionId) {
            _shapeBuilder.update { it.copy(hoveredRegionId = hitId) }
        }
    }

    fun touchShapeBuilderRegionAt(docPt: Vec2): Int? {
        val st = _shapeBuilder.value
        if (!st.isActive || st.isComputing) return null
        val region = ShapeBuilderEngine.regionAt(st.regions, docPt) ?: return null
        if (region.id !in st.activeSelectedRegionIds) {
            _shapeBuilder.update {
                it.copy(
                    activeSelectedRegionIds = it.activeSelectedRegionIds + region.id,
                    hoveredRegionId = region.id
                )
            }
        }
        return region.id
    }

    fun clearShapeBuilderTouchSelection() {
        _shapeBuilder.update { it.copy(activeSelectedRegionIds = emptySet()) }
    }

    fun commitShapeBuilderStroke() {
        val st = _shapeBuilder.value
        if (!st.isActive || st.activeSelectedRegionIds.isEmpty()) return
        if (st.deleteMode) {
            val remaining = ShapeBuilderEngine.deleteRegions(st.regions, st.activeSelectedRegionIds)
            val deletedCount = st.activeSelectedRegionIds.size
            _shapeBuilder.update {
                it.copy(
                    regions = remaining,
                    activeSelectedRegionIds = emptySet(),
                    hoveredRegionId = null
                )
            }
            emitMessage("Removed $deletedCount region${if (deletedCount == 1) "" else "s"}")
        } else if (st.activeSelectedRegionIds.size >= 2) {
            val merged = ShapeBuilderEngine.mergeRegions(st.regions, st.activeSelectedRegionIds)
            val mergedCount = st.activeSelectedRegionIds.size
            _shapeBuilder.update {
                it.copy(
                    regions = merged,
                    activeSelectedRegionIds = emptySet(),
                    hoveredRegionId = null
                )
            }
            emitMessage("Merged $mergedCount regions")
        } else {
            _shapeBuilder.update { it.copy(activeSelectedRegionIds = emptySet()) }
        }
    }

    fun openShapeBuilderRegionStylePicker(regionId: Int?) {
        _shapeBuilder.update {
            it.copy(
                stylePickerRegionId = regionId,
                activeSelectedRegionIds = emptySet()
            )
        }
    }

    fun setShapeBuilderRegionColor(regionId: Int, colorArgb: Long) {
        _shapeBuilder.update { st ->
            st.copy(
                regions = st.regions.map { r ->
                    if (r.id == regionId) r.copy(fillColor = colorArgb) else r
                },
                stylePickerRegionId = null
            )
        }
    }

    fun applyShapeBuilderSession() {
        val st = _shapeBuilder.value
        if (!st.isActive) return
        val builtElements = st.regions.mapIndexed { idx, region ->
            ShapeBuilderEngine.regionToVectorElement(region, name = "Built Shape ${idx + 1}")
        }
        pushUndoCheckpoint()
        _doc.update { doc ->
            val firstIdx = doc.elements.indexOfFirst { it.id in st.sourceElementIds }.takeIf { it >= 0 }
                ?: doc.elements.size
            val prefix = doc.elements.take(firstIdx).filterNot { it.id in st.sourceElementIds }
            val suffix = doc.elements.drop(firstIdx).filterNot { it.id in st.sourceElementIds }
            doc.copy(elements = prefix + builtElements + suffix)
        }
        _selectedIds.value = builtElements.map { it.id }.toSet()
        _shapeBuilder.value = ShapeBuilderState()
        _activeTool.value = EditorTool.SELECT
        persistCurrentDocument()
        emitMessage("Applied Shape Builder: ${builtElements.size} shape${if (builtElements.size == 1) "" else "s"}")
    }

    fun cancelShapeBuilderSession() {
        _shapeBuilder.value = ShapeBuilderState()
        _activeTool.value = EditorTool.SELECT
    }

    fun openSheet(sheet: ActiveSheet) {
        _activeSheet.value = sheet
    }

    fun closeSheet() {
        _activeSheet.value = ActiveSheet.NONE
    }

    fun toggleMultiSelectMode() {
        _multiSelectMode.update { !it }
    }

    fun updateViewport(scale: Float, offsetX: Float, offsetY: Float) {
        if (_zoomLocked.value) return
        _viewport.value = CanvasViewport(
            scale = scale.coerceIn(0.18f, 6.0f),
            offsetX = offsetX,
            offsetY = offsetY
        )
    }

    fun fitArtboardToViewport(canvasWidthPx: Float, canvasHeightPx: Float) {
        if (canvasWidthPx <= 0f || canvasHeightPx <= 0f) return
        val doc = _doc.value
        val pad = 0.80f
        val sx = (canvasWidthPx * pad) / doc.artboardWidth
        val sy = (canvasHeightPx * pad) / doc.artboardHeight
        val scale = min(sx, sy).coerceIn(0.2f, 2.5f)
        val cx = (canvasWidthPx - doc.artboardWidth * scale) / 2f
        val cy = (canvasHeightPx - doc.artboardHeight * scale) / 2f
        _viewport.value = CanvasViewport(scale = scale, offsetX = cx, offsetY = cy)
    }

    fun selectElementAt(docPoint: Vec2, hitMargin: Float) {
        val hit = VectorPathUtils.hitTestElement(docPoint, _doc.value.elements, hitMargin)
        if (hit == null) {
            if (!_multiSelectMode.value) {
                _selectedIds.value = emptySet()
                _selectedNodeIds.value = emptySet()
                _activeInlinePanel.value = InlineInspectorPanel.NONE
            }
            return
        }
        if (_multiSelectMode.value) {
            _selectedIds.update { current ->
                if (hit.id in current) current - hit.id else current + hit.id
            }
        } else {
            _selectedIds.value = setOf(hit.id)
        }
        _activeStyle.value = hit.style
        _selectedNodeIds.value = emptySet()
        if (hit.type == ShapeType.TEXT) {
            _activeTab.value = StudioDockTab.TEXT
        } else {
            _activeTab.value = StudioDockTab.SHAPES
        }
    }

    fun selectElementById(id: String, toggle: Boolean = false) {
        val el = _doc.value.elements.find { it.id == id } ?: return
        if (toggle || _multiSelectMode.value) {
            _selectedIds.update { if (id in it) it - id else it + id }
        } else {
            _selectedIds.value = setOf(id)
        }
        _activeStyle.value = el.style
        _selectedNodeIds.value = emptySet()
        if (el.type == ShapeType.TEXT) {
            _activeTab.value = StudioDockTab.TEXT
        }
    }

    fun translateSelectedLive(dx: Float, dy: Float) {
        val ids = _selectedIds.value
        if (ids.isEmpty()) return
        val doc = _doc.value
        var activeGuides: List<SmartGuideLine> = emptyList()

        _doc.update { current ->
            val updatedElements = current.elements.map { el ->
                if (el.id in ids && !el.locked) {
                    var moved = VectorPathUtils.translateElement(el, dx, dy)
                    if (ids.size == 1) {
                        val snap = VectorPathUtils.computeSmartSnap(
                            moving = moved,
                            others = current.elements,
                            artboardW = doc.artboardWidth,
                            artboardH = doc.artboardHeight,
                            threshold = 12f
                        )
                        if (snap.dx != 0f || snap.dy != 0f) {
                            moved = VectorPathUtils.translateElement(moved, snap.dx, snap.dy)
                        }
                        activeGuides = snap.guides
                    }
                    moved
                } else el
            }
            current.copy(elements = updatedElements)
        }
        _smartGuides.value = activeGuides
    }

    fun clearSmartGuides() {
        _smartGuides.value = emptyList()
    }

    fun updateElementLive(element: VectorElement) {
        _doc.update { doc ->
            doc.copy(elements = doc.elements.map { if (it.id == element.id) element else it })
        }
    }

    fun commitLiveTransform() {
        clearSmartGuides()
        persistCurrentDocument()
    }

    fun nudgeSelected(dx: Float, dy: Float) {
        val ids = _selectedIds.value
        if (ids.isEmpty()) return
        pushUndoCheckpoint()
        _doc.update { doc ->
            doc.copy(
                elements = doc.elements.map { el ->
                    if (el.id in ids && !el.locked) VectorPathUtils.translateElement(el, dx, dy) else el
                }
            )
        }
        persistCurrentDocument()
    }

    fun alignSelected(target: AlignTarget) {
        val ids = _selectedIds.value
        if (ids.isEmpty()) return
        val doc = _doc.value
        pushUndoCheckpoint()
        _doc.update { current ->
            current.copy(
                elements = current.elements.map { el ->
                    if (el.id !in ids || el.locked) el
                    else {
                        val b = VectorPathUtils.getBounds(el)
                        val dx = when (target) {
                            AlignTarget.LEFT -> -b.left
                            AlignTarget.CENTER_H -> (doc.artboardWidth / 2f) - b.centerX()
                            AlignTarget.RIGHT -> doc.artboardWidth - b.right
                            else -> 0f
                        }
                        val dy = when (target) {
                            AlignTarget.TOP -> -b.top
                            AlignTarget.CENTER_V -> (doc.artboardHeight / 2f) - b.centerY()
                            AlignTarget.BOTTOM -> doc.artboardHeight - b.bottom
                            else -> 0f
                        }
                        VectorPathUtils.translateElement(el, dx, dy)
                    }
                }
            )
        }
        persistCurrentDocument()
    }

    fun addQuickText(text: String = "New Text", openEditor: Boolean = true) {
        val doc = _doc.value
        val el = VectorElement(
            name = "Text ${_doc.value.elements.size + 1}",
            type = ShapeType.TEXT,
            x = doc.artboardWidth * 0.24f,
            y = doc.artboardHeight * 0.52f,
            text = text,
            fontSize = 86f,
            textBold = true,
            style = _activeStyle.value.copy(
                fillMode = FillMode.SOLID,
                fillColor = 0xFFFFFFFF,
                strokeColor = null,
                strokeWidth = 0f,
                dropShadow = true
            )
        )
        pushUndoCheckpoint()
        _doc.update { it.copy(elements = it.elements + el) }
        _selectedIds.value = setOf(el.id)
        _activeTool.value = EditorTool.SELECT
        _activeTab.value = StudioDockTab.TEXT
        if (openEditor) {
            _editingTextElement.value = el
        }
        persistCurrentDocument()
    }

    fun addQuickDate() {
        val formatted = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
        addQuickText(text = formatted, openEditor = false)
        emitMessage("Added date: $formatted")
    }

    fun insertQuote(quoteText: String, author: String) {
        val combined = "\"$quoteText\"\n— $author"
        val doc = _doc.value
        val el = VectorElement(
            name = "Quote ${_doc.value.elements.size + 1}",
            type = ShapeType.TEXT,
            x = doc.artboardWidth * 0.12f,
            y = doc.artboardHeight * 0.44f,
            text = combined,
            fontSize = 48f,
            textBold = true,
            textLineSpacing = 1.25f,
            style = VectorStyle(
                fillMode = FillMode.SOLID,
                fillColor = 0xFFFFFFFF,
                strokeColor = null,
                strokeWidth = 0f,
                dropShadow = true
            )
        )
        pushUndoCheckpoint()
        _doc.update { it.copy(elements = it.elements + el) }
        _selectedIds.value = setOf(el.id)
        _activeTab.value = StudioDockTab.TEXT
        _activeSheet.value = ActiveSheet.NONE
        persistCurrentDocument()
    }

    fun addQuickShape(type: ShapeType) {
        val doc = _doc.value
        val size = min(doc.artboardWidth, doc.artboardHeight) * 0.34f
        val cx = doc.artboardWidth / 2f - size / 2f
        val cy = doc.artboardHeight / 2f - size / 2f
        val el = VectorElement(
            name = "${type.name.lowercase().replaceFirstChar { it.uppercase() }} ${doc.elements.size + 1}",
            type = type,
            x = cx,
            y = cy,
            width = size,
            height = if (type == ShapeType.LINE || type == ShapeType.DIMENSION) 0f else size,
            style = if (type == ShapeType.LINE || type == ShapeType.DIMENSION) {
                _activeStyle.value.copy(
                    fillMode = FillMode.NONE,
                    strokeColor = if (type == ShapeType.DIMENSION) 0xFFEF4444 else (_activeStyle.value.strokeColor ?: 0xFF2563EB),
                    strokeWidth = 6f
                )
            } else {
                _activeStyle.value
            }
        )
        pushUndoCheckpoint()
        _doc.update { it.copy(elements = it.elements + el) }
        _selectedIds.value = setOf(el.id)
        _activeTool.value = EditorTool.SELECT
        _activeTab.value = StudioDockTab.SHAPES
        persistCurrentDocument()
    }

    fun addShapeLibraryItem(item: ShapeLibraryItem) {
        val doc = _doc.value
        val el = item.createElement(doc.artboardWidth / 2f, doc.artboardHeight / 2f, _activeStyle.value)
        pushUndoCheckpoint()
        _doc.update { it.copy(elements = it.elements + el) }
        _selectedIds.value = setOf(el.id)
        _activeTool.value = EditorTool.SELECT
        _activeTab.value = StudioDockTab.SHAPES
        _activeInlinePanel.value = InlineInspectorPanel.NONE
        persistCurrentDocument()
        emitMessage("Added ${item.label}")
    }

    fun addSticker(preset: VectorStickerPreset) {
        val doc = _doc.value
        val el = preset.createElement(doc.artboardWidth / 2f, doc.artboardHeight / 2f, _activeStyle.value)
        pushUndoCheckpoint()
        _doc.update { it.copy(elements = it.elements + el) }
        _selectedIds.value = setOf(el.id)
        _activeTool.value = EditorTool.SELECT
        _activeInlinePanel.value = InlineInspectorPanel.NONE
        persistCurrentDocument()
        emitMessage("Added ${preset.label}")
    }

    fun startShapeDraft(docStart: Vec2, tool: EditorTool) {
        val snapped = snapIfEnabled(docStart)
        val type = when (tool) {
            EditorTool.RECTANGLE -> ShapeType.RECTANGLE
            EditorTool.ELLIPSE -> ShapeType.ELLIPSE
            EditorTool.POLYGON -> ShapeType.POLYGON
            EditorTool.STAR -> ShapeType.STAR
            EditorTool.LINE -> ShapeType.LINE
            EditorTool.ARROW -> ShapeType.ARROW
            EditorTool.DIMENSION -> ShapeType.DIMENSION
            else -> return
        }
        val count = _doc.value.elements.size + 1
        val baseStyle = when (type) {
            ShapeType.LINE, ShapeType.ARROW -> _activeStyle.value.copy(
                fillMode = FillMode.NONE,
                strokeColor = _activeStyle.value.strokeColor ?: _activeStyle.value.fillColor,
                strokeWidth = max(6f, _activeStyle.value.strokeWidth)
            )
            ShapeType.DIMENSION -> VectorStyle(
                fillMode = FillMode.NONE,
                strokeColor = 0xFFEF4444,
                strokeWidth = 4f
            )
            else -> _activeStyle.value
        }
        _shapeDraft.value = VectorElement(
            name = "${tool.label} $count",
            type = type,
            x = snapped.x,
            y = snapped.y,
            width = 1f,
            height = 1f,
            style = baseStyle
        )
    }

    fun updateShapeDraft(docCurrent: Vec2) {
        val draft = _shapeDraft.value ?: return
        val snapped = snapIfEnabled(docCurrent)
        _shapeDraft.value = draft.copy(
            width = snapped.x - draft.x,
            height = snapped.y - draft.y
        )
    }

    fun finishShapeDraft() {
        val draft = _shapeDraft.value ?: return
        _shapeDraft.value = null
        val isLineOrDim = draft.type == ShapeType.LINE || draft.type == ShapeType.DIMENSION || draft.type == ShapeType.ARROW
        val normalized = if (isLineOrDim) {
            if (abs(draft.width) < 12f && abs(draft.height) < 12f) {
                draft.copy(width = 280f, height = 0f)
            } else draft
        } else {
            val left = min(draft.x, draft.x + draft.width)
            val top = min(draft.y, draft.y + draft.height)
            val w = abs(draft.width)
            val h = abs(draft.height)
            if (w < 16f && h < 16f) {
                draft.copy(x = draft.x - 100f, y = draft.y - 100f, width = 200f, height = 200f)
            } else {
                draft.copy(x = left, y = top, width = max(20f, w), height = max(20f, h))
            }
        }

        pushUndoCheckpoint()
        _doc.update { it.copy(elements = it.elements + normalized) }
        _selectedIds.value = setOf(normalized.id)
        persistCurrentDocument()
    }

    fun startFreehand(docPt: Vec2) {
        _freehandDraft.value = listOf(docPt)
    }

    fun appendFreehand(docPt: Vec2) {
        val list = _freehandDraft.value
        if (list.isEmpty() || VectorPathUtils.distance(list.last(), docPt) > 6f) {
            _freehandDraft.value = list + docPt
        }
    }

    fun finishFreehand() {
        val pts = _freehandDraft.value
        _freehandDraft.value = emptyList()
        if (pts.size < 2) return
        val nodes = VectorPathUtils.simplifyAndSmoothStroke(pts, tolerance = 8f)
        if (nodes.size < 2) return

        val strokeCol = _activeStyle.value.strokeColor ?: _activeStyle.value.fillColor
        val el = VectorElement(
            name = "Stroke ${_doc.value.elements.size + 1}",
            type = ShapeType.PATH,
            nodes = nodes,
            closed = false,
            style = _activeStyle.value.copy(
                fillMode = FillMode.NONE,
                strokeColor = strokeCol,
                strokeWidth = max(5f, _activeStyle.value.strokeWidth),
                strokeCapRound = true
            )
        )
        val b = VectorPathUtils.getBounds(el)
        val finalEl = el.copy(x = b.left, y = b.top, width = b.width(), height = b.height())
        pushUndoCheckpoint()
        _doc.update { it.copy(elements = it.elements + finalEl) }
        _selectedIds.value = setOf(finalEl.id)
        persistCurrentDocument()
    }

    fun togglePenDefaultSmooth() {
        _penConfig.update { it.copy(defaultSmooth = !it.defaultSmooth) }
    }

    fun togglePenConstrainAngle() {
        _penConfig.update { it.copy(constrainAngle = !it.constrainAngle) }
    }

    fun togglePenBreakSymmetry() {
        _penConfig.update { it.copy(breakHandleSymmetry = !it.breakHandleSymmetry) }
    }

    fun togglePenAutoAddDelete() {
        _penConfig.update { it.copy(autoAddDeleteAnchor = !it.autoAddDeleteAnchor) }
    }

    fun updatePenHoverCursor(pt: Vec2?) {
        _penConfig.update { it.copy(hoverCursorDoc = pt) }
    }

    fun openNodeJoinMenu(nodeId: String?) {
        _penConfig.update { it.copy(joinMenuNodeId = nodeId) }
        if (nodeId != null) {
            _selectedNodeIds.update { it + nodeId }
        }
    }

    fun addPenNode(docPt: Vec2, dragHandleOut: Vec2? = null, hitCloseRadius: Float = 26f) {
        val cfg = _penConfig.value
        val current = _penDraft.value
        var target = snapIfEnabled(docPt)
        if (cfg.constrainAngle && current.isNotEmpty()) {
            target = VectorPathUtils.constrainTo45Deg(current.last().anchor, target)
        }
        // Double-tap last node or tap first node to close
        if (current.size >= 3 && VectorPathUtils.distance(target, current.first().anchor) <= hitCloseRadius) {
            finishPenPath(closed = true)
            return
        }
        if (current.size >= 3 && VectorPathUtils.distance(target, current.last().anchor) <= hitCloseRadius * 0.72f) {
            finishPenPath(closed = true)
            return
        }

        val effectiveOut = dragHandleOut ?: if (cfg.defaultSmooth) {
            Vec2(target.x + 36f, target.y)
        } else null
        val handleIn = effectiveOut?.let { outPt ->
            Vec2(target.x - (outPt.x - target.x), target.y - (outPt.y - target.y))
        }
        val join = if (effectiveOut != null) NodeJoinType.SYMMETRIC else NodeJoinType.CORNER
        val newNode = BezierNode(
            anchor = target,
            handleIn = handleIn,
            handleOut = effectiveOut,
            isSmooth = join != NodeJoinType.CORNER,
            joinType = join
        )
        _penDraft.value = current + newNode
    }

    fun updateLastPenHandle(dragPt: Vec2) {
        val current = _penDraft.value
        if (current.isEmpty()) return
        val last = current.last()
        val cfg = _penConfig.value
        var pos = snapIfEnabled(dragPt)
        if (cfg.constrainAngle) {
            pos = VectorPathUtils.constrainTo45Deg(last.anchor, pos)
        }
        if (VectorPathUtils.distance(last.anchor, pos) < 10f) return
        val outHandle = pos
        val inHandle = if (cfg.breakHandleSymmetry) {
            last.handleIn
        } else {
            Vec2(
                last.anchor.x - (pos.x - last.anchor.x),
                last.anchor.y - (pos.y - last.anchor.y)
            )
        }
        val join = if (cfg.breakHandleSymmetry) NodeJoinType.CORNER else NodeJoinType.SYMMETRIC
        _penDraft.value = current.dropLast(1) + last.copy(
            handleIn = inHandle,
            handleOut = outHandle,
            isSmooth = join != NodeJoinType.CORNER,
            joinType = join
        )
    }

    fun undoLastPenNode() {
        val current = _penDraft.value
        if (current.isNotEmpty()) {
            _penDraft.value = current.dropLast(1)
        }
    }

    fun finishPenPath(closed: Boolean) {
        val nodes = _penDraft.value
        val existingId = _penConfig.value.editingExistingPathId
        _penDraft.value = emptyList()
        _penConfig.update { it.copy(hoverCursorDoc = null, editingExistingPathId = null) }
        if (nodes.size < 2) return

        val existingEl = existingId?.let { id -> _doc.value.elements.find { it.id == id } }
        val baseStyle = existingEl?.style ?: _activeStyle.value
        val style = if (closed) {
            if (baseStyle.fillMode == FillMode.NONE) baseStyle.copy(fillMode = FillMode.SOLID) else baseStyle
        } else {
            baseStyle.copy(
                fillMode = FillMode.NONE,
                strokeColor = baseStyle.strokeColor ?: baseStyle.fillColor,
                strokeWidth = max(4f, baseStyle.strokeWidth)
            )
        }

        if (existingEl != null) {
            val updatedBase = existingEl.copy(nodes = nodes, closed = closed, style = style)
            val b = VectorPathUtils.getBounds(updatedBase)
            val finalEl = updatedBase.copy(x = b.left, y = b.top, width = b.width(), height = b.height())
            pushUndoCheckpoint()
            _doc.update { doc ->
                doc.copy(elements = doc.elements.map { if (it.id == existingEl.id) finalEl else it })
            }
            _selectedIds.value = setOf(finalEl.id)
            persistCurrentDocument()
            emitMessage(if (closed) "Closed Bezier path" else "Updated Bezier path")
            return
        }

        val el = VectorElement(
            name = "Bezier Path ${_doc.value.elements.size + 1}",
            type = ShapeType.PATH,
            nodes = nodes,
            closed = closed,
            style = style
        )
        val b = VectorPathUtils.getBounds(el)
        val finalEl = el.copy(x = b.left, y = b.top, width = b.width(), height = b.height())
        pushUndoCheckpoint()
        _doc.update { it.copy(elements = it.elements + finalEl) }
        _selectedIds.value = setOf(finalEl.id)
        persistCurrentDocument()
    }

    fun revertSelectedPathToPen() {
        val el = uiState.value.primarySelectedElement
        if (el == null || el.type != ShapeType.PATH || el.nodes.isEmpty()) {
            emitMessage("Select a Bezier path first to continue drawing")
            return
        }
        _penDraft.value = el.nodes
        _penConfig.update { it.copy(editingExistingPathId = el.id, hoverCursorDoc = null) }
        _activeTool.value = EditorTool.PEN
        emitMessage("Reverted to Pen — tap to continue path")
    }

    fun selectNode(nodeId: String?, toggle: Boolean = false) {
        if (nodeId == null) {
            _selectedNodeIds.value = emptySet()
            return
        }
        if (toggle || _multiSelectMode.value) {
            _selectedNodeIds.update { if (nodeId in it) it - nodeId else it + nodeId }
        } else {
            _selectedNodeIds.value = setOf(nodeId)
        }
    }

    fun moveNodeAnchorLive(elementId: String, nodeId: String, newAnchor: Vec2) {
        val snapped = snapIfEnabled(newAnchor)
        _doc.update { doc ->
            doc.copy(
                elements = doc.elements.map { el ->
                    if (el.id != elementId || el.type != ShapeType.PATH) el
                    else {
                        val updatedNodes = el.nodes.map { node ->
                            if (node.id != nodeId) node
                            else {
                                val dx = snapped.x - node.anchor.x
                                val dy = snapped.y - node.anchor.y
                                node.copy(
                                    anchor = snapped,
                                    handleIn = node.handleIn?.let { Vec2(it.x + dx, it.y + dy) },
                                    handleOut = node.handleOut?.let { Vec2(it.x + dx, it.y + dy) }
                                )
                            }
                        }
                        el.copy(nodes = updatedNodes)
                    }
                }
            )
        }
    }

    fun moveNodeHandleLive(elementId: String, nodeId: String, isOutHandle: Boolean, newPos: Vec2) {
        val cfg = _penConfig.value
        val s = uiState.value.settings
        val snapStep = if (s.snapToGrid) s.gridSize else null
        _doc.update { doc ->
            doc.copy(
                elements = doc.elements.map { el ->
                    if (el.id != elementId || el.type != ShapeType.PATH) el
                    else {
                        val updatedNodes = el.nodes.map { node ->
                            if (node.id != nodeId) node
                            else VectorPathUtils.computeHandleMove(
                                node = node,
                                isOutHandle = isOutHandle,
                                rawPos = newPos,
                                breakSymmetry = cfg.breakHandleSymmetry,
                                constrain45Deg = cfg.constrainAngle,
                                snapStep = snapStep
                            )
                        }
                        el.copy(nodes = updatedNodes)
                    }
                }
            )
        }
    }

    fun setSelectedNodeJoinType(joinType: NodeJoinType, nodeIdOverride: String? = null) {
        val el = uiState.value.primarySelectedElement ?: return
        val nodeId = nodeIdOverride ?: _selectedNodeIds.value.lastOrNull() ?: return
        if (el.type != ShapeType.PATH) return
        pushUndoCheckpoint()
        _doc.update { doc ->
            doc.copy(
                elements = doc.elements.map { item ->
                    if (item.id != el.id) item
                    else {
                        item.copy(
                            nodes = item.nodes.map { node ->
                                if (node.id != nodeId) node
                                else VectorPathUtils.setNodeJoinType(node, joinType)
                            }
                        )
                    }
                }
            )
        }
        _penConfig.update { it.copy(joinMenuNodeId = null) }
        persistCurrentDocument()
        emitMessage("Node join: ${joinType.label}")
    }

    fun toggleSelectedNodeSmooth(nodeIdOverride: String? = null) {
        val el = uiState.value.primarySelectedElement ?: return
        val nodeId = nodeIdOverride ?: _selectedNodeIds.value.lastOrNull() ?: return
        if (el.type != ShapeType.PATH) return
        val targetNode = el.nodes.find { it.id == nodeId } ?: return
        val nextType = if (targetNode.joinType == NodeJoinType.CORNER) {
            NodeJoinType.SYMMETRIC
        } else {
            NodeJoinType.CORNER
        }
        setSelectedNodeJoinType(nextType, nodeId)
    }

    fun deleteSelectedNode(nodeIdOverride: String? = null) {
        val el = uiState.value.primarySelectedElement ?: return
        val nodeId = nodeIdOverride ?: _selectedNodeIds.value.lastOrNull() ?: return
        if (el.type != ShapeType.PATH || el.nodes.size <= 2) return
        pushUndoCheckpoint()
        _doc.update { doc ->
            doc.copy(
                elements = doc.elements.map { item ->
                    if (item.id != el.id) item else item.copy(nodes = item.nodes.filterNot { it.id == nodeId })
                }
            )
        }
        _selectedNodeIds.update { it - nodeId }
        _penConfig.update { it.copy(joinMenuNodeId = null) }
        persistCurrentDocument()
    }

    fun insertMidpointNode() {
        val el = uiState.value.primarySelectedElement ?: return
        if (el.type != ShapeType.PATH || el.nodes.size < 2) return
        pushUndoCheckpoint()
        val updated = VectorPathUtils.insertNodeMidpoint(el, _selectedNodeIds.value.lastOrNull())
        _doc.update { doc ->
            doc.copy(elements = doc.elements.map { if (it.id == el.id) updated else it })
        }
        persistCurrentDocument()
    }

    fun insertNodeAtSegment(elementId: String, segIndex: Int, t: Float) {
        val el = _doc.value.elements.find { it.id == elementId } ?: return
        if (el.type != ShapeType.PATH) return
        pushUndoCheckpoint()
        val updated = VectorPathUtils.insertNodeOnSegment(el, segIndex, t)
        _doc.update { doc ->
            doc.copy(elements = doc.elements.map { if (it.id == elementId) updated else it })
        }
        persistCurrentDocument()
        emitMessage("Inserted Bezier anchor on segment")
    }

    fun splitSelectedPathAtNode(nodeIdOverride: String? = null) {
        val el = uiState.value.primarySelectedElement ?: return
        val nodeId = nodeIdOverride ?: _selectedNodeIds.value.lastOrNull() ?: return
        if (el.type != ShapeType.PATH) return
        val parts = VectorPathUtils.splitPathAtNode(el, nodeId)
        if (parts.size == 1 && parts[0] == el) {
            emitMessage("Pick an interior node or closed path node to split")
            return
        }
        pushUndoCheckpoint()
        _doc.update { doc ->
            val idx = doc.elements.indexOfFirst { it.id == el.id }
            if (idx < 0) doc else {
                val list = doc.elements.toMutableList()
                list.removeAt(idx)
                list.addAll(idx, parts)
                doc.copy(elements = list)
            }
        }
        _selectedIds.value = parts.map { it.id }.toSet()
        _selectedNodeIds.value = emptySet()
        _penConfig.update { it.copy(joinMenuNodeId = null) }
        persistCurrentDocument()
        emitMessage("Split path at anchor")
    }

    fun erasePathSegmentAt(elementId: String, segIndex: Int) {
        val el = _doc.value.elements.find { it.id == elementId } ?: return
        if (el.type != ShapeType.PATH) return
        val parts = VectorPathUtils.erasePathSegment(el, segIndex)
        pushUndoCheckpoint()
        _doc.update { doc ->
            val idx = doc.elements.indexOfFirst { it.id == el.id }
            if (idx < 0) doc else {
                val list = doc.elements.toMutableList()
                list.removeAt(idx)
                list.addAll(idx, parts)
                doc.copy(elements = list)
            }
        }
        _selectedIds.value = parts.firstOrNull()?.let { setOf(it.id) } ?: emptySet()
        _selectedNodeIds.value = emptySet()
        persistCurrentDocument()
        emitMessage("Erased segment")
    }

    fun joinSelectedOpenPaths() {
        val selectedPaths = _doc.value.elements.filter { it.id in _selectedIds.value && it.type == ShapeType.PATH }
        if (selectedPaths.isEmpty()) {
            emitMessage("Select 1 open path (to close) or 2 open paths (to join)")
            return
        }
        val primary = selectedPaths.first()
        val secondary = selectedPaths.getOrNull(1)
        val joined = VectorPathUtils.joinOpenEndpoints(primary, secondary, _selectedNodeIds.value)
        if (joined == null) {
            emitMessage("Select open Bezier paths with open endpoints to join")
            return
        }
        pushUndoCheckpoint()
        _doc.update { doc ->
            val dropIds = listOfNotNull(primary.id, secondary?.id).toSet()
            val idx = doc.elements.indexOfFirst { it.id == primary.id }.coerceAtLeast(0)
            val remaining = doc.elements.filterNot { it.id in dropIds }.toMutableList()
            remaining.add(min(idx, remaining.size), joined)
            doc.copy(elements = remaining)
        }
        _selectedIds.value = setOf(joined.id)
        _selectedNodeIds.value = emptySet()
        persistCurrentDocument()
        emitMessage(if (secondary == null) "Joined open endpoints into closed path" else "Joined two open paths")
    }

    fun smoothPathLive(elementId: String, docPt: Vec2, radius: Float) {
        _doc.update { doc ->
            doc.copy(
                elements = doc.elements.map { el ->
                    if (el.id != elementId || el.type != ShapeType.PATH) el
                    else VectorPathUtils.smoothPathNearPoint(el, docPt, radius)
                }
            )
        }
    }

    fun getSelectedOrDocumentSvgPathData(): String {
        val sel = uiState.value.primarySelectedElement
        if (sel != null && sel.type == ShapeType.PATH) {
            return SvgExporter.nodesToSvgPathData(sel.nodes, sel.closed)
        }
        val pathLayers = _doc.value.elements.filter { it.visible && it.type == ShapeType.PATH }
        return if (pathLayers.isNotEmpty()) {
            pathLayers.joinToString("\n") {
                "${it.name}: ${SvgExporter.nodesToSvgPathData(it.nodes, it.closed)}"
            }
        } else {
            SvgExporter.toSvgString(_doc.value)
        }
    }

    fun toggleSelectedPathClosed() {
        val el = uiState.value.primarySelectedElement ?: return
        if (el.type != ShapeType.PATH) return
        pushUndoCheckpoint()
        _doc.update { doc ->
            doc.copy(elements = doc.elements.map { if (it.id == el.id) it.copy(closed = !it.closed) else it })
        }
        persistCurrentDocument()
    }

    fun convertSelectedToPath() {
        val el = uiState.value.primarySelectedElement ?: return
        if (el.type == ShapeType.PATH || el.type == ShapeType.TEXT || el.type == ShapeType.IMAGE) return
        pushUndoCheckpoint()
        val converted = VectorPathUtils.convertToEditablePath(el)
        _doc.update { doc ->
            doc.copy(elements = doc.elements.map { if (it.id == el.id) converted else it })
        }
        _activeTool.value = EditorTool.NODE_EDIT
        persistCurrentDocument()
        emitMessage("Converted to editable Bezier nodes")
    }

    fun placeNewTextAt(docPt: Vec2) {
        val snapped = snapIfEnabled(docPt)
        val el = VectorElement(
            name = "Text ${_doc.value.elements.size + 1}",
            type = ShapeType.TEXT,
            x = snapped.x,
            y = snapped.y,
            text = "New Text",
            fontSize = 72f,
            style = _activeStyle.value.copy(
                fillMode = FillMode.SOLID,
                strokeColor = null,
                strokeWidth = 0f
            )
        )
        pushUndoCheckpoint()
        _doc.update { it.copy(elements = it.elements + el) }
        _selectedIds.value = setOf(el.id)
        _activeTab.value = StudioDockTab.TEXT
        _editingTextElement.value = el
        persistCurrentDocument()
    }

    fun openTextEditorForSelected() {
        val sel = uiState.value.primarySelectedElement
        if (sel != null && sel.type == ShapeType.TEXT) {
            _editingTextElement.value = sel
        }
    }

    fun dismissTextEditor() {
        _editingTextElement.value = null
    }

    fun saveTextEdit(elementId: String, newText: String, newFontSize: Float? = null) {
        if (newText.isBlank()) {
            _editingTextElement.value = null
            return
        }
        pushUndoCheckpoint()
        _doc.update { doc ->
            doc.copy(
                elements = doc.elements.map {
                    if (it.id == elementId) {
                        it.copy(
                            text = newText,
                            fontSize = newFontSize?.coerceIn(16f, 240f) ?: it.fontSize
                        )
                    } else it
                }
            )
        }
        _editingTextElement.value = null
        persistCurrentDocument()
    }

    fun updateSelectedStyle(transform: (VectorStyle) -> VectorStyle) {
        val nextStyle = transform(_activeStyle.value)
        _activeStyle.value = nextStyle
        val ids = _selectedIds.value
        if (ids.isEmpty()) return
        pushUndoCheckpoint()
        _doc.update { doc ->
            doc.copy(
                elements = doc.elements.map { el ->
                    if (el.id in ids) el.copy(style = transform(el.style)) else el
                }
            )
        }
        persistCurrentDocument()
    }

    fun updateSelectedElementProps(transform: (VectorElement) -> VectorElement) {
        val ids = _selectedIds.value
        if (ids.isEmpty()) return
        pushUndoCheckpoint()
        _doc.update { doc ->
            doc.copy(
                elements = doc.elements.map { el ->
                    if (el.id in ids) transform(el) else el
                }
            )
        }
        persistCurrentDocument()
    }

    fun updateCanvasEffects(transform: (CanvasEffects) -> CanvasEffects) {
        pushUndoCheckpoint()
        _doc.update { doc ->
            doc.copy(effects = transform(doc.effects))
        }
        persistCurrentDocument()
    }

    fun duplicateSelected() {
        val ids = _selectedIds.value
        if (ids.isEmpty()) return
        pushUndoCheckpoint()
        val clones = _doc.value.elements.filter { it.id in ids }.map { el ->
            VectorPathUtils.translateElement(el, 36f, 36f).copy(
                id = UUID.randomUUID().toString(),
                name = "${el.name} Copy"
            )
        }
        _doc.update { it.copy(elements = it.elements + clones) }
        _selectedIds.value = clones.map { it.id }.toSet()
        persistCurrentDocument()
    }

    fun deleteSelected() {
        val ids = _selectedIds.value
        if (ids.isEmpty()) return
        pushUndoCheckpoint()
        _doc.update { doc ->
            doc.copy(elements = doc.elements.filterNot { it.id in ids })
        }
        _selectedIds.value = emptySet()
        _selectedNodeIds.value = emptySet()
        _penConfig.update { it.copy(joinMenuNodeId = null) }
        _activeInlinePanel.value = InlineInspectorPanel.NONE
        persistCurrentDocument()
    }

    fun applyBooleanOp(op: BooleanOp) {
        val selected = _doc.value.elements.filter { it.id in _selectedIds.value }
        if (selected.size < 2) {
            emitMessage("Tap Multi-Select in Layers and pick 2 shapes")
            return
        }
        val first = selected[0]
        val second = selected[1]
        val combined = VectorPathUtils.performBooleanOp(first, second, op)
        if (combined == null) {
            emitMessage("Shapes do not produce a valid ${op.label} path")
            return
        }
        pushUndoCheckpoint()
        _doc.update { doc ->
            val remaining = doc.elements.filterNot { it.id == first.id || it.id == second.id }
            doc.copy(elements = remaining + combined)
        }
        _selectedIds.value = setOf(combined.id)
        _multiSelectMode.value = false
        persistCurrentDocument()
        emitMessage("${op.label} applied")
    }

    fun moveLayer(id: String, moveUp: Boolean) {
        val list = _doc.value.elements.toMutableList()
        val index = list.indexOfFirst { it.id == id }
        if (index == -1) return
        val target = if (moveUp) index + 1 else index - 1
        if (target !in list.indices) return
        pushUndoCheckpoint()
        val item = list.removeAt(index)
        list.add(target, item)
        _doc.update { it.copy(elements = list) }
        persistCurrentDocument()
    }

    fun toggleLayerVisibility(id: String) {
        pushUndoCheckpoint()
        _doc.update { doc ->
            doc.copy(elements = doc.elements.map { if (it.id == id) it.copy(visible = !it.visible) else it })
        }
        persistCurrentDocument()
    }

    fun toggleLayerLock(id: String) {
        pushUndoCheckpoint()
        _doc.update { doc ->
            doc.copy(elements = doc.elements.map { if (it.id == id) it.copy(locked = !it.locked) else it })
        }
        persistCurrentDocument()
    }

    fun deleteLayer(id: String) {
        pushUndoCheckpoint()
        _doc.update { doc ->
            doc.copy(elements = doc.elements.filterNot { it.id == id })
        }
        _selectedIds.update { it - id }
        persistCurrentDocument()
    }

    fun renameLayer(id: String, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        pushUndoCheckpoint()
        _doc.update { doc ->
            doc.copy(elements = doc.elements.map { if (it.id == id) it.copy(name = clean) else it })
        }
        persistCurrentDocument()
    }

    fun duplicateLayerById(id: String) {
        val el = _doc.value.elements.find { it.id == id } ?: return
        pushUndoCheckpoint()
        val clone = VectorPathUtils.translateElement(el, 32f, 32f).copy(
            id = UUID.randomUUID().toString(),
            name = "${el.name} Copy"
        )
        _doc.update { it.copy(elements = it.elements + clone) }
        _selectedIds.value = setOf(clone.id)
        persistCurrentDocument()
    }

    fun toggleLayerClipMask(id: String) {
        pushUndoCheckpoint()
        _doc.update { doc ->
            doc.copy(elements = doc.elements.map { if (it.id == id) it.copy(clipToPrevious = !it.clipToPrevious) else it })
        }
        persistCurrentDocument()
    }

    fun selectAllLayers() {
        val allIds = _doc.value.elements.filter { !it.locked }.map { it.id }.toSet()
        _selectedIds.value = allIds
        if (allIds.size > 1) _multiSelectMode.value = true
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
        _multiSelectMode.value = false
    }

    fun mergeSelectedOrVisibleLayers() {
        val doc = _doc.value
        val targets = if (_selectedIds.value.size >= 2) {
            doc.elements.filter { it.id in _selectedIds.value && it.visible }
        } else {
            doc.elements.filter { it.visible }
        }
        if (targets.size < 2) {
            emitMessage("Select 2+ layers or have 2+ visible layers to merge")
            return
        }
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                val mergedDoc = doc.copy(
                    transparentArtboard = true,
                    elements = targets
                )
                val bmp = PngExporter.renderDocumentToBitmap(mergedDoc, 1f)
                val mediaDir = File(ctx.filesDir, "media").apply { mkdirs() }
                val outFile = File(mediaDir, "merged_${UUID.randomUUID()}.png")
                FileOutputStream(outFile).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                bmp.recycle()
                outFile.absolutePath
            }
            val mergedLayer = VectorElement(
                name = "Merged (${targets.size} layers)",
                type = ShapeType.IMAGE,
                x = 0f,
                y = 0f,
                width = doc.artboardWidth,
                height = doc.artboardHeight,
                imageFilePath = savedPath,
                style = VectorStyle(fillMode = FillMode.NONE, strokeColor = null, strokeWidth = 0f, cornerRadius = 0f)
            )
            val targetIds = targets.map { it.id }.toSet()
            pushUndoCheckpoint()
            _doc.update { current ->
                val remaining = current.elements.filterNot { it.id in targetIds }
                current.copy(elements = remaining + mergedLayer)
            }
            _selectedIds.value = setOf(mergedLayer.id)
            _multiSelectMode.value = false
            persistCurrentDocument()
            emitMessage("Merged ${targets.size} layers into composite layer")
        }
    }

    fun renameDocument(newTitle: String) {
        if (newTitle.isBlank()) return
        _doc.update { it.copy(title = newTitle.trim()) }
        persistCurrentDocument()
    }

    fun saveProjectAs(newTitle: String) {
        val clean = newTitle.trim().ifBlank { "PixelDF Project" }
        val isTemplate = _doc.value.id.startsWith("template_")
        val savedDoc = if (isTemplate) {
            _doc.value.copy(id = UUID.randomUUID().toString(), title = clean, updatedAt = System.currentTimeMillis())
        } else {
            _doc.value.copy(title = clean, updatedAt = System.currentTimeMillis())
        }
        _doc.value = savedDoc
        _activeSheet.value = ActiveSheet.NONE
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveDocument(savedDoc)
        }
        emitMessage("Saved \"$clean\" to .PLP Projects")
    }

    fun renameProjectById(id: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isBlank()) return
        if (_doc.value.id == id) {
            _doc.update { it.copy(title = clean) }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val target = repository.getDocument(id) ?: return@launch
            repository.saveDocument(target.copy(title = clean))
        }
    }

    fun resizeArtboard(width: Float, height: Float) {
        pushUndoCheckpoint()
        _doc.update { it.copy(artboardWidth = width, artboardHeight = height) }
        persistCurrentDocument()
    }

    fun updateArtboardBackground(argb: Long, gradientEndArgb: Long? = null, transparent: Boolean = false, radial: Boolean = false) {
        pushUndoCheckpoint()
        _doc.update {
            it.copy(
                artboardBackgroundArgb = argb,
                artboardGradientEndArgb = gradientEndArgb,
                artboardRadialBg = radial,
                transparentArtboard = transparent
            )
        }
        persistCurrentDocument()
    }

    fun openDocument(doc: VectorDocument) {
        undoStack.clear()
        redoStack.clear()
        refreshHistoryFlags()
        _selectedIds.value = doc.elements.firstOrNull()?.let { setOf(it.id) } ?: emptySet()
        _selectedNodeIds.value = emptySet()
        _penDraft.value = emptyList()
        _shapeBuilder.value = ShapeBuilderState()
        _penConfig.update { it.copy(joinMenuNodeId = null, editingExistingPathId = null, hoverCursorDoc = null) }
        _doc.value = doc
        _activeSheet.value = ActiveSheet.NONE
        _activeInlinePanel.value = InlineInspectorPanel.NONE
    }

    fun createNewProject(title: String, width: Float, height: Float, bgArgb: Long = 0xFFFFFFFF) {
        val newDoc = TemplateFactory.createBlank(title, width, height, bgArgb)
        undoStack.clear()
        redoStack.clear()
        refreshHistoryFlags()
        _selectedIds.value = emptySet()
        _shapeBuilder.value = ShapeBuilderState()
        _doc.value = newDoc
        _activeSheet.value = ActiveSheet.NONE
        persistCurrentDocument()
    }

    fun deleteProject(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteDocument(id)
        }
    }

    fun setDarkChrome(enabled: Boolean) {
        viewModelScope.launch { preferences.setDarkChrome(enabled) }
    }

    fun setShowGrid(enabled: Boolean) {
        viewModelScope.launch { preferences.setShowGrid(enabled) }
    }

    fun setSnapToGrid(enabled: Boolean) {
        viewModelScope.launch { preferences.setSnapToGrid(enabled) }
    }

    fun setGridDivisions(divisions: Int) {
        viewModelScope.launch { preferences.setGridDivisions(divisions) }
    }

    // --- Gallery Photo Layer, Custom Fonts, Trace, Import & Multi-Format Exports ---

    fun importImageLayerFromUri(uri: Uri, fillArtboard: Boolean = false) {
        viewModelScope.launch {
            val savedInfo = withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                val bitmap = ctx.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it)
                } ?: return@withContext null

                // Downscale oversized photos smoothly for fast mobile canvas rendering
                val maxDim = 1400f
                val ratio = min(1f, maxDim / max(bitmap.width, bitmap.height).toFloat())
                val targetW = max(1, (bitmap.width * ratio).toInt())
                val targetH = max(1, (bitmap.height * ratio).toInt())
                val resized = if (ratio < 1f) {
                    Bitmap.createScaledBitmap(bitmap, targetW, targetH, true).also { bitmap.recycle() }
                } else bitmap

                val mediaDir = File(ctx.filesDir, "media").apply { mkdirs() }
                val outFile = File(mediaDir, "img_${UUID.randomUUID()}.png")
                FileOutputStream(outFile).use { out ->
                    resized.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                val aspect = targetW.toFloat() / targetH.toFloat()
                resized.recycle()
                outFile.absolutePath to aspect
            }

            if (savedInfo == null) {
                emitMessage("Could not load selected image")
                return@launch
            }
            val (filePath, aspect) = savedInfo
            val doc = _doc.value
            val el = if (fillArtboard) {
                VectorElement(
                    name = "Background Photo",
                    type = ShapeType.IMAGE,
                    x = 0f,
                    y = 0f,
                    width = doc.artboardWidth,
                    height = doc.artboardHeight,
                    imageFilePath = filePath,
                    style = VectorStyle(fillMode = FillMode.NONE, strokeColor = null, strokeWidth = 0f, cornerRadius = 0f)
                )
            } else {
                val w = doc.artboardWidth * 0.56f
                val h = (w / aspect).coerceIn(120f, doc.artboardHeight * 0.72f)
                VectorElement(
                    name = "Image ${_doc.value.elements.size + 1}",
                    type = ShapeType.IMAGE,
                    x = (doc.artboardWidth - w) / 2f,
                    y = (doc.artboardHeight - h) / 2f,
                    width = w,
                    height = h,
                    imageFilePath = filePath,
                    style = VectorStyle(fillMode = FillMode.NONE, strokeColor = null, strokeWidth = 0f, cornerRadius = 18f)
                )
            }
            pushUndoCheckpoint()
            _doc.update {
                if (fillArtboard) it.copy(elements = listOf(el) + it.elements)
                else it.copy(elements = it.elements + el)
            }
            _selectedIds.value = setOf(el.id)
            _activeTab.value = StudioDockTab.SHAPES
            persistCurrentDocument()
            emitMessage(if (fillArtboard) "Set image as canvas background" else "Added image layer")
        }
    }

    fun openBackgroundRemoveTool() {
        val current = uiState.value.primarySelectedElement
        if (current?.type == ShapeType.IMAGE) {
            _activeTab.value = StudioDockTab.SHAPES
            _tabPopupVisible.value = true
            _activeInlinePanel.value = InlineInspectorPanel.ERASE_COLOR
            return
        }
        val imageLayer = _doc.value.elements.lastOrNull { it.type == ShapeType.IMAGE }
        if (imageLayer != null) {
            _selectedIds.value = setOf(imageLayer.id)
            _activeStyle.value = imageLayer.style
            _activeTab.value = StudioDockTab.SHAPES
            _tabPopupVisible.value = true
            _activeInlinePanel.value = InlineInspectorPanel.ERASE_COLOR
        } else {
            emitMessage("Add or import an image layer first to remove background")
        }
    }

    fun autoRemoveBackgroundForSelected() {
        val target = uiState.value.primarySelectedElement?.takeIf { it.type == ShapeType.IMAGE }
            ?: _doc.value.elements.lastOrNull { it.type == ShapeType.IMAGE }
        if (target == null) {
            emitMessage("Add or import an image layer first to remove background")
            return
        }
        viewModelScope.launch {
            val detected = withContext(Dispatchers.IO) {
                StudioAssetCache.autoDetectImageBgColor(target.imageFilePath)
            }
            if (detected == null) {
                emitMessage("Could not analyze image background")
                return@launch
            }
            pushUndoCheckpoint()
            _doc.update { doc ->
                doc.copy(
                    elements = doc.elements.map { el ->
                        if (el.id != target.id) el
                        else el.copy(
                            eraseColorArgb = detected,
                            bgRemoveEdgeFlood = true,
                            eraseTolerance = el.eraseTolerance.coerceAtLeast(0.22f)
                        )
                    }
                )
            }
            _selectedIds.value = setOf(target.id)
            persistCurrentDocument()
            emitMessage("Auto removed outer background")
        }
    }

    fun importImageFromUrl(url: String, fillArtboard: Boolean = false) {
        viewModelScope.launch {
            val downloaded = OnlineImageRepository.downloadImageBytes(url)
            val bytes = downloaded.getOrElse { err ->
                emitMessage(err.message ?: "Failed to download online image")
                return@launch
            }
            val savedInfo = withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
                val maxDim = 1400f
                val ratio = min(1f, maxDim / max(bitmap.width, bitmap.height).toFloat())
                val targetW = max(1, (bitmap.width * ratio).toInt())
                val targetH = max(1, (bitmap.height * ratio).toInt())
                val resized = if (ratio < 1f) {
                    Bitmap.createScaledBitmap(bitmap, targetW, targetH, true).also { bitmap.recycle() }
                } else bitmap

                val mediaDir = File(ctx.filesDir, "media").apply { mkdirs() }
                val outFile = File(mediaDir, "online_${UUID.randomUUID()}.png")
                FileOutputStream(outFile).use { out ->
                    resized.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                val aspect = targetW.toFloat() / targetH.toFloat()
                resized.recycle()
                outFile.absolutePath to aspect
            }
            if (savedInfo == null) {
                emitMessage("URL is not a supported PNG, JPG, or WebP image")
                return@launch
            }
            val (filePath, aspect) = savedInfo
            val doc = _doc.value
            val el = if (fillArtboard) {
                VectorElement(
                    name = "Online Background",
                    type = ShapeType.IMAGE,
                    x = 0f,
                    y = 0f,
                    width = doc.artboardWidth,
                    height = doc.artboardHeight,
                    imageFilePath = filePath,
                    style = VectorStyle(fillMode = FillMode.NONE, strokeColor = null, strokeWidth = 0f, cornerRadius = 0f)
                )
            } else {
                val w = doc.artboardWidth * 0.58f
                val h = (w / aspect).coerceIn(120f, doc.artboardHeight * 0.72f)
                VectorElement(
                    name = "Online Image ${_doc.value.elements.size + 1}",
                    type = ShapeType.IMAGE,
                    x = (doc.artboardWidth - w) / 2f,
                    y = (doc.artboardHeight - h) / 2f,
                    width = w,
                    height = h,
                    imageFilePath = filePath,
                    style = VectorStyle(fillMode = FillMode.NONE, strokeColor = null, strokeWidth = 0f, cornerRadius = 18f)
                )
            }
            pushUndoCheckpoint()
            _doc.update {
                if (fillArtboard) it.copy(elements = listOf(el) + it.elements)
                else it.copy(elements = it.elements + el)
            }
            _selectedIds.value = setOf(el.id)
            _activeTab.value = StudioDockTab.SHAPES
            _activeSheet.value = ActiveSheet.NONE
            persistCurrentDocument()
            emitMessage(if (fillArtboard) "Set online image as background" else "Added online image layer")
        }
    }

    fun createCameraCaptureUri(): Uri {
        val ctx = getApplication<Application>()
        val dir = File(ctx.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "cam_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
    }

    fun importTextureFromUri(uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                val bitmap = ctx.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it)
                } ?: return@withContext null
                val target = 512f
                val ratio = min(1f, target / max(bitmap.width, bitmap.height).toFloat())
                val resized = if (ratio < 1f) {
                    Bitmap.createScaledBitmap(bitmap, max(1, (bitmap.width * ratio).toInt()), max(1, (bitmap.height * ratio).toInt()), true).also { bitmap.recycle() }
                } else bitmap
                val texDir = File(ctx.filesDir, "textures").apply { mkdirs() }
                val outFile = File(texDir, "tex_${UUID.randomUUID()}.png")
                FileOutputStream(outFile).use { out ->
                    resized.compress(Bitmap.CompressFormat.PNG, 92, out)
                }
                resized.recycle()
                outFile.absolutePath
            }
            if (savedPath == null) {
                emitMessage("Could not load selected texture")
                return@launch
            }
            updateSelectedStyle { it.copy(textureId = savedPath, fillMode = FillMode.SOLID) }
            emitMessage("Applied custom texture")
        }
    }

    fun openFontPicker() {
        val currentText = uiState.value.primarySelectedElement?.takeIf { it.type == ShapeType.TEXT }
        if (currentText == null) {
            val fallbackText = _doc.value.elements.lastOrNull { it.type == ShapeType.TEXT }
            if (fallbackText != null) {
                _selectedIds.value = setOf(fallbackText.id)
                _activeStyle.value = fallbackText.style
            } else {
                addQuickText()
            }
        }
        _activeSheet.value = ActiveSheet.FONT_PICKER
    }

    fun applyFontSelection(font: InstalledFont, editedPreviewText: String? = null) {
        val fontKey = font.assetFontPath ?: font.id
        val currentText = uiState.value.primarySelectedElement?.takeIf { it.type == ShapeType.TEXT }
            ?: _doc.value.elements.lastOrNull { it.type == ShapeType.TEXT }
        if (currentText != null) {
            val cleanedText = editedPreviewText?.trim()?.takeIf { it.isNotEmpty() }
            pushUndoCheckpoint()
            _doc.update { doc ->
                doc.copy(
                    elements = doc.elements.map { el ->
                        if (el.id == currentText.id) {
                            el.copy(
                                text = cleanedText ?: el.text,
                                name = cleanedText?.take(18) ?: el.name,
                                customFontPath = fontKey,
                                customFontName = font.displayName
                            )
                        } else {
                            el
                        }
                    }
                )
            }
            _selectedIds.value = setOf(currentText.id)
            persistCurrentDocument()
        }
        viewModelScope.launch {
            preferences.recordRecentFont(fontKey)
        }
        _activeSheet.value = ActiveSheet.NONE
        emitMessage("Font: ${font.displayName}")
    }

    fun deleteCustomFont(font: InstalledFont) {
        val path = font.assetFontPath ?: return
        viewModelScope.launch {
            val removed = withContext(Dispatchers.IO) {
                runCatching { File(path).delete() }.getOrDefault(false)
            }
            if (removed) {
                val app = getApplication<Application>()
                _installedFonts.value = StudioAssetCache.listAllFonts(app)
                emitMessage("Removed font: ${font.displayName}")
            }
        }
    }

    fun importCustomFontFromUri(uri: Uri) {
        importCustomFontsFromUris(listOf(uri))
    }

    fun importCustomFontsFromUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val app = getApplication<Application>()
            val (imported, unsupported) = withContext(Dispatchers.IO) {
                val allImported = mutableListOf<File>()
                val allUnsupported = mutableListOf<String>()
                uris.forEach { uri ->
                    val res = FontFormatImporter.importFromUri(app, uri)
                    allImported.addAll(res.importedFiles)
                    allUnsupported.addAll(res.unsupportedFormats)
                }
                allImported to allUnsupported
            }
            _installedFonts.value = StudioAssetCache.listAllFonts(app)
            if (imported.isEmpty()) {
                val hint = unsupported.firstOrNull()?.let { ": $it" } ?: ""
                emitMessage("Could not import font$hint (supports TTF, OTF, TTC, OTC, WOFF, DFONT, ZIP)")
                return@launch
            }
            val first = imported.first()
            val display = first.nameWithoutExtension.replace("_", " ")
            if (_activeSheet.value != ActiveSheet.FONT_PICKER) {
                updateSelectedElementProps {
                    it.copy(customFontPath = first.absolutePath, customFontName = display)
                }
                preferences.recordRecentFont(first.absolutePath)
            }
            val msg = if (imported.size == 1) {
                "Imported font: $display"
            } else {
                "Imported ${imported.size} fonts"
            }
            emitMessage(msg)
        }
    }

    fun importCustomFontsFromFolder(treeUri: Uri) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val result = withContext(Dispatchers.IO) {
                FontFormatImporter.importFromFolderTree(app, treeUri)
            }
            _installedFonts.value = StudioAssetCache.listAllFonts(app)
            if (result.importedFiles.isEmpty()) {
                emitMessage("No supported fonts found in selected folder")
            } else {
                emitMessage("Imported ${result.importedFiles.size} fonts from folder")
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        val resolver = getApplication<Application>().contentResolver
        return resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    fun importSvgOrZipFromUri(uri: Uri) {
        viewModelScope.launch {
            val displayName = withContext(Dispatchers.IO) { queryDisplayName(uri) }
            val result = withContext(Dispatchers.IO) {
                val bytes = getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                    stream.readBytes()
                } ?: return@withContext null

                val isZip = bytes.size >= 4 &&
                    bytes[0] == 0x50.toByte() &&
                    bytes[1] == 0x4B.toByte()

                if (isZip) {
                    val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
                    val docAdapter = moshi.adapter(VectorDocument::class.java)
                    var loadedDoc: VectorDocument? = null
                    val collectedShapes = mutableListOf<VectorElement>()

                    ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                        var entry = zis.nextEntry
                        var count = 0
                        while (entry != null && count < 50) {
                            count++
                            val name = entry.name.lowercase()
                            if (!entry.isDirectory && (name.endsWith(".svg") || name.endsWith(".ai") || name.endsWith("project.json"))) {
                                val entryBytes = readLimitedEntry(zis, 8 * 1024 * 1024)
                                if (name.endsWith("project.json")) {
                                    loadedDoc = runCatching {
                                        docAdapter.fromJson(entryBytes.toString(Charsets.UTF_8))
                                    }.getOrNull()
                                } else if (name.endsWith(".ai")) {
                                    collectedShapes += AiImporter.importFromBytes(entryBytes).elements
                                } else if (name.endsWith(".svg")) {
                                    collectedShapes += SvgImporter.importFromStream(ByteArrayInputStream(entryBytes))
                                }
                            }
                            zis.closeEntry()
                            entry = zis.nextEntry
                        }
                    }
                    Triple(loadedDoc, collectedShapes, null as Pair<Float, Float>?)
                } else if (AiImporter.isAiBytes(bytes, displayName)) {
                    val aiRes = AiImporter.importFromBytes(bytes)
                    Triple(null, aiRes.elements, aiRes.artboardWidth to aiRes.artboardHeight)
                } else {
                    Triple(null, SvgImporter.importFromStream(ByteArrayInputStream(bytes)), null)
                }
            }

            if (result == null) {
                emitMessage("Could not read selected file")
                return@launch
            }
            val (loadedDoc, importedShapes, aiSize) = result
            if (loadedDoc != null) {
                openDocument(loadedDoc.copy(id = UUID.randomUUID().toString()))
                persistCurrentDocument()
                emitMessage("Loaded .PLP project archive")
                return@launch
            }
            if (importedShapes.isEmpty()) {
                emitMessage("No supported .AI, SVG, or .PLP artwork found")
                return@launch
            }
            pushUndoCheckpoint()
            _doc.update { cur ->
                val updated = cur.copy(elements = cur.elements + importedShapes)
                if (aiSize != null && cur.elements.isEmpty()) {
                    updated.copy(artboardWidth = aiSize.first, artboardHeight = aiSize.second)
                } else updated
            }
            _selectedIds.value = importedShapes.map { it.id }.toSet()
            _activeSheet.value = ActiveSheet.NONE
            persistCurrentDocument()
            val kindLabel = if (aiSize != null) "Adobe Illustrator (.ai)" else "vector"
            emitMessage("Imported ${importedShapes.size} $kindLabel layers")
        }
    }

    private fun readLimitedEntry(zis: ZipInputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (total < maxBytes) {
            val read = zis.read(buf, 0, min(buf.size, maxBytes - total))
            if (read <= 0) break
            out.write(buf, 0, read)
            total += read
        }
        return out.toByteArray()
    }

    fun tracePhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            val traced = withContext(Dispatchers.IO) {
                val bitmap = getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it)
                } ?: return@withContext emptyList()
                val doc = _doc.value
                val elements = VectorPathUtils.traceBitmapToVectors(bitmap, doc.artboardWidth, doc.artboardHeight)
                bitmap.recycle()
                elements
            }
            if (traced.isEmpty()) {
                emitMessage("Could not trace shapes from selected image")
                return@launch
            }
            pushUndoCheckpoint()
            _doc.update { it.copy(elements = it.elements + traced) }
            _activeSheet.value = ActiveSheet.NONE
            persistCurrentDocument()
            emitMessage("Auto-traced ${traced.size} vector blocks")
        }
    }

    fun getCurrentSvgContent(): String = SvgExporter.toSvgString(_doc.value)

    fun writeSvgToUri(uri: Uri) {
        viewModelScope.launch {
            val svg = getCurrentSvgContent()
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(svg.toByteArray(Charsets.UTF_8))
                    }
                }.isSuccess
            }
            emitMessage(if (ok) "Saved SVG file" else "Failed to save SVG")
        }
    }

    fun writePngToUri(uri: Uri, scale: Float = 1f) {
        viewModelScope.launch {
            val doc = _doc.value
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val bmp = PngExporter.renderDocumentToBitmap(doc, scale)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    bmp.recycle()
                }.isSuccess
            }
            emitMessage(if (ok) "Saved PNG image" else "Failed to save PNG")
        }
    }

    fun writeJpgToUri(uri: Uri, scale: Float = 1f, quality: Int = 95) {
        viewModelScope.launch {
            val doc = _doc.value.copy(transparentArtboard = false)
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val bmp = PngExporter.renderDocumentToBitmap(doc, scale)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(40, 100), out)
                    }
                    bmp.recycle()
                }.isSuccess
            }
            emitMessage(if (ok) "Saved JPG image" else "Failed to save JPG")
        }
    }

    fun writePdfToUri(uri: Uri) {
        viewModelScope.launch {
            val doc = _doc.value
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        PdfExporter.exportDocumentToPdf(doc, out)
                    }
                }.isSuccess
            }
            emitMessage(if (ok) "Saved PDF document" else "Failed to save PDF")
        }
    }

    fun writeWebpToUri(uri: Uri, scale: Float = 1f, quality: Int = 90) {
        viewModelScope.launch {
            val doc = _doc.value
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val bmp = PngExporter.renderDocumentToBitmap(doc, scale)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        @Suppress("DEPRECATION")
                        val fmt = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                            Bitmap.CompressFormat.WEBP_LOSSY
                        } else {
                            Bitmap.CompressFormat.WEBP
                        }
                        bmp.compress(fmt, quality.coerceIn(40, 100), out)
                    }
                    bmp.recycle()
                }.isSuccess
            }
            emitMessage(if (ok) "Saved WebP image" else "Failed to save WebP")
        }
    }

    fun shareSvg() {
        viewModelScope.launch {
            val doc = _doc.value
            val svg = SvgExporter.toSvgString(doc)
            val uri = withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
                val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "pixeldf" }
                val file = File(dir, "$safeName.svg")
                file.writeText(svg, Charsets.UTF_8)
                FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/svg+xml"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            _events.emit(StudioEvent.LaunchShareIntent(Intent.createChooser(intent, "Share SVG")))
        }
    }

    fun sharePng(scale: Float = 1f) {
        viewModelScope.launch {
            val doc = _doc.value
            val uri = withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
                val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "pixeldf" }
                val file = File(dir, "$safeName.png")
                val bmp = PngExporter.renderDocumentToBitmap(doc, scale)
                FileOutputStream(file).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                bmp.recycle()
                FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            _events.emit(StudioEvent.LaunchShareIntent(Intent.createChooser(intent, "Share PNG")))
        }
    }

    fun shareJpg(scale: Float = 1f, quality: Int = 95) {
        viewModelScope.launch {
            val doc = _doc.value.copy(transparentArtboard = false)
            val uri = withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
                val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "pixeldf" }
                val file = File(dir, "$safeName.jpg")
                val bmp = PngExporter.renderDocumentToBitmap(doc, scale)
                FileOutputStream(file).use { out ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(40, 100), out)
                }
                bmp.recycle()
                FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            _events.emit(StudioEvent.LaunchShareIntent(Intent.createChooser(intent, "Share JPG")))
        }
    }

    fun sharePdf() {
        viewModelScope.launch {
            val doc = _doc.value
            val uri = withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
                val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "pixeldf" }
                val file = File(dir, "$safeName.pdf")
                FileOutputStream(file).use { out ->
                    PdfExporter.exportDocumentToPdf(doc, out)
                }
                FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            _events.emit(StudioEvent.LaunchShareIntent(Intent.createChooser(intent, "Share PDF")))
        }
    }

    fun shareWebp(scale: Float = 1f, quality: Int = 90) {
        viewModelScope.launch {
            val doc = _doc.value
            val uri = withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
                val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "pixeldf" }
                val file = File(dir, "$safeName.webp")
                val bmp = PngExporter.renderDocumentToBitmap(doc, scale)
                FileOutputStream(file).use { out ->
                    @Suppress("DEPRECATION")
                    val fmt = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                        Bitmap.CompressFormat.WEBP_LOSSY
                    } else {
                        Bitmap.CompressFormat.WEBP
                    }
                    bmp.compress(fmt, quality.coerceIn(40, 100), out)
                }
                bmp.recycle()
                FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/webp"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            _events.emit(StudioEvent.LaunchShareIntent(Intent.createChooser(intent, "Share WebP")))
        }
    }

    fun writeAiToUri(uri: Uri) {
        viewModelScope.launch {
            val doc = _doc.value
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val aiBytes = AiExporter.exportToAiBytes(doc)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(aiBytes)
                    }
                }.isSuccess
            }
            emitMessage(if (ok) "Saved Adobe Illustrator (.ai) file" else "Failed to save .ai file")
        }
    }

    fun shareAi() {
        viewModelScope.launch {
            val doc = _doc.value
            val uri = withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
                val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "pixeldf" }
                val file = File(dir, "$safeName.ai")
                file.writeBytes(AiExporter.exportToAiBytes(doc))
                FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/postscript"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            _events.emit(StudioEvent.LaunchShareIntent(Intent.createChooser(intent, "Share Adobe Illustrator (.ai)")))
        }
    }

    fun writeZipToUri(uri: Uri) {
        viewModelScope.launch {
            val doc = _doc.value
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val zipBytes = buildZipBundleBytes(doc)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(zipBytes)
                    }
                }.isSuccess
            }
            emitMessage(if (ok) "Saved .PLP ZIP project" else "Failed to save archive")
        }
    }

    fun shareZipBundle(targetDoc: VectorDocument = _doc.value) {
        viewModelScope.launch {
            val uri = withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
                val safeName = targetDoc.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "pixeldf" }
                val file = File(dir, "$safeName.plp.zip")
                file.writeBytes(buildZipBundleBytes(targetDoc))
                FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            _events.emit(StudioEvent.LaunchShareIntent(Intent.createChooser(intent, "Share .PLP Project")))
        }
    }

    private fun buildZipBundleBytes(doc: VectorDocument): ByteArray {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val docJson = moshi.adapter(VectorDocument::class.java).toJson(doc)
        val svg = SvgExporter.toSvgString(doc)
        val bmp = PngExporter.renderDocumentToBitmap(doc, 1f)
        val pngBytes = ByteArrayOutputStream().use { pngOut ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, pngOut)
            bmp.recycle()
            pngOut.toByteArray()
        }
        return ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(ZipEntry("artwork.svg"))
                zos.write(svg.toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("artwork.png"))
                zos.write(pngBytes)
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("project.json"))
                zos.write(docJson.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            baos.toByteArray()
        }
    }

    private fun snapIfEnabled(pt: Vec2): Vec2 {
        val s = uiState.value.settings
        return VectorPathUtils.snapVec2(pt, s.gridSize, s.snapToGrid)
    }

    private fun emitMessage(msg: String) {
        viewModelScope.launch {
            _events.emit(StudioEvent.ShowMessage(msg))
        }
    }

    private data class ChromeSnapshot(
        val tool: EditorTool,
        val tab: StudioDockTab,
        val tabPopupVisible: Boolean,
        val inlinePanel: InlineInspectorPanel,
        val layersOpen: Boolean,
        val zoomLocked: Boolean,
        val guides: List<SmartGuideLine>
    )

    private data class SelectionSnapshot(
        val selectedIds: Set<String>,
        val selectedNodeIds: Set<String>,
        val multiSelect: Boolean,
        val style: VectorStyle,
        val sheet: ActiveSheet,
        val editingText: VectorElement?
    )

    private data class DraftSnapshot(
        val pen: List<BezierNode>,
        val penConfig: PenToolConfig,
        val freehand: List<Vec2>,
        val shape: VectorElement?,
        val shapeBuilder: ShapeBuilderState,
        val canUndo: Boolean,
        val canRedo: Boolean,
        val viewport: CanvasViewport,
        val fonts: List<InstalledFont>
    )
}
