package com.example.ui.canvas

import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import com.example.engine.PngExporter
import com.example.engine.ShapeBuilderEngine
import com.example.engine.VectorPathUtils
import com.example.model.EditorTool
import com.example.model.NodeJoinType
import com.example.model.ShapeType
import com.example.model.Vec2
import com.example.model.VectorElement
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.PixelBlueAccent
import com.example.ui.theme.PixelBlueHeaderDeep
import com.example.viewmodel.StudioUiState
import com.example.viewmodel.VectorCraftViewModel
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class ActiveDragMode {
    NONE,
    PAN_CANVAS,
    MOVE_SELECTION,
    RESIZE_HANDLE,
    SIDE_WIDTH_HANDLE,
    ROTATE_HANDLE,
    NODE_ANCHOR,
    NODE_HANDLE_IN,
    NODE_HANDLE_OUT,
    CONVERT_PULL_HANDLES,
    SHAPE_DRAFT,
    FREEHAND_DRAFT,
    PEN_HANDLE_PULL,
    SMOOTH_BRUSH,
    PATH_ERASER,
    SHAPE_BUILDER_STROKE
}

private enum class ResizeCorner {
    TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT
}

@Composable
fun VectorCanvas(
    uiState: StudioUiState,
    viewModel: VectorCraftViewModel,
    fitTrigger: Int,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val currentUiState by rememberUpdatedState(uiState)
    var didInitialFit by remember { mutableStateOf(false) }
    var hudStatus by remember { mutableStateOf<String?>(null) }
    var lastTapTimeMs by remember { mutableLongStateOf(0L) }
    var lastTapElementId by remember { mutableStateOf<String?>(null) }
    var lastSegmentTapMs by remember { mutableLongStateOf(0L) }
    var lastSegmentHitKey by remember { mutableStateOf<String?>(null) }
    var shapeBuilderTrail by remember { mutableStateOf<List<Vec2>>(emptyList()) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        LaunchedEffect(fitTrigger, widthPx, heightPx) {
            if (widthPx > 0f && heightPx > 0f && (!didInitialFit || fitTrigger > 0)) {
                viewModel.fitArtboardToViewport(widthPx, heightPx)
                didInitialFit = true
            }
        }

        val handleHitRadiusPx = with(density) { 28.dp.toPx() }
        val rotHandleOffsetPx = with(density) { 30.dp.toPx() }
        val selectionOutlineColor = PixelBlueAccent
        val bgGridColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.06f)

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .testTag("vector_canvas")
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                            val st = currentUiState
                            val pt = event.changes.firstOrNull()?.position
                            if (pt != null) {
                                val vp = st.viewport
                                val docPt = Vec2((pt.x - vp.offsetX) / vp.scale, (pt.y - vp.offsetY) / vp.scale)
                                if (st.activeTool == EditorTool.PEN && st.penDraftNodes.isNotEmpty()) {
                                    viewModel.updatePenHoverCursor(docPt)
                                } else if (st.shapeBuilder.isActive) {
                                    viewModel.hoverShapeBuilderAt(docPt)
                                }
                            }
                        }
                    }
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        val startState = currentUiState
                        val vpStart = startState.viewport

                        fun screenToDoc(pos: Offset, vpScale: Float, vpX: Float, vpY: Float): Vec2 {
                            return Vec2((pos.x - vpX) / vpScale, (pos.y - vpY) / vpScale)
                        }

                        val startDocPt = screenToDoc(firstDown.position, vpStart.scale, vpStart.offsetX, vpStart.offsetY)
                        val hitMarginDoc = handleHitRadiusPx / vpStart.scale

                        var dragMode = ActiveDragMode.NONE
                        var activeCorner = ResizeCorner.BOTTOM_RIGHT
                        var originalBounds = RectF()
                        var originalElement: VectorElement? = null
                        var activeNodeId: String? = null
                        val lastDocPos = StartDocPosHolder(startDocPt)
                        var movedPastSlop = false
                        var pushedCheckpoint = false
                        var tappedElementId: String? = null
                        var tappedNodeForTapToggle = false
                        var longPressTriggered = false
                        var sbRegionOnDown: Int? = null
                        val downTimeMs = System.currentTimeMillis()

                        when (startState.activeTool) {
                            EditorTool.SHAPE_BUILDER -> {
                                dragMode = ActiveDragMode.SHAPE_BUILDER_STROKE
                                sbRegionOnDown = viewModel.touchShapeBuilderRegionAt(startDocPt)
                                shapeBuilderTrail = listOf(startDocPt)
                            }
                            EditorTool.HAND -> dragMode = ActiveDragMode.PAN_CANVAS
                            EditorTool.RECTANGLE, EditorTool.ELLIPSE, EditorTool.POLYGON,
                            EditorTool.STAR, EditorTool.LINE, EditorTool.ARROW, EditorTool.DIMENSION -> {
                                dragMode = ActiveDragMode.SHAPE_DRAFT
                                viewModel.startShapeDraft(startDocPt, startState.activeTool)
                            }
                            EditorTool.PENCIL -> {
                                dragMode = ActiveDragMode.FREEHAND_DRAFT
                                viewModel.startFreehand(startDocPt)
                            }
                            EditorTool.PEN -> {
                                val sel = startState.primarySelectedElement
                                var handledAuto = false
                                if (startState.penDraftNodes.isEmpty() && startState.penConfig.autoAddDeleteAnchor && sel != null && sel.type == ShapeType.PATH) {
                                    val hitNode = sel.nodes.firstOrNull {
                                        VectorPathUtils.distance(startDocPt, it.anchor) <= hitMarginDoc
                                    }
                                    if (hitNode != null && sel.nodes.size > 2) {
                                        viewModel.selectNode(hitNode.id)
                                        viewModel.deleteSelectedNode(hitNode.id)
                                        handledAuto = true
                                    } else {
                                        val segHit = VectorPathUtils.findClosestSegmentHit(sel, startDocPt, hitMarginDoc)
                                        if (segHit != null) {
                                            viewModel.insertNodeAtSegment(sel.id, segHit.segmentIndex, segHit.t)
                                            handledAuto = true
                                        }
                                    }
                                }
                                if (!handledAuto) {
                                    dragMode = ActiveDragMode.PEN_HANDLE_PULL
                                    viewModel.addPenNode(startDocPt, hitCloseRadius = hitMarginDoc)
                                    viewModel.updatePenHoverCursor(startDocPt)
                                }
                            }
                            EditorTool.CONVERT_ANCHOR -> {
                                val sel = startState.primarySelectedElement
                                if (sel != null && sel.type == ShapeType.PATH) {
                                    val hitOut = sel.nodes.firstOrNull {
                                        it.handleOut != null && VectorPathUtils.distance(startDocPt, it.handleOut) <= hitMarginDoc
                                    }
                                    val hitIn = if (hitOut == null) sel.nodes.firstOrNull {
                                        it.handleIn != null && VectorPathUtils.distance(startDocPt, it.handleIn) <= hitMarginDoc
                                    } else null
                                    if (hitOut != null || hitIn != null) {
                                        val node = hitOut ?: hitIn!!
                                        activeNodeId = node.id
                                        viewModel.selectNode(node.id)
                                        viewModel.setSelectedNodeJoinType(NodeJoinType.CORNER, node.id)
                                        dragMode = if (hitOut != null) ActiveDragMode.NODE_HANDLE_OUT else ActiveDragMode.NODE_HANDLE_IN
                                    } else {
                                        val hitNode = sel.nodes.firstOrNull {
                                            VectorPathUtils.distance(startDocPt, it.anchor) <= hitMarginDoc
                                        }
                                        if (hitNode != null) {
                                            activeNodeId = hitNode.id
                                            viewModel.selectNode(hitNode.id)
                                            dragMode = ActiveDragMode.CONVERT_PULL_HANDLES
                                        } else {
                                            viewModel.selectElementAt(startDocPt, hitMarginDoc)
                                        }
                                    }
                                } else {
                                    viewModel.selectElementAt(startDocPt, hitMarginDoc)
                                }
                            }
                            EditorTool.SMOOTH_PATH -> {
                                val sel = startState.primarySelectedElement
                                val targetPath = if (sel != null && sel.type == ShapeType.PATH) sel
                                else startState.document.elements.lastOrNull { it.type == ShapeType.PATH && it.visible }
                                if (targetPath != null) {
                                    viewModel.selectElementById(targetPath.id)
                                    dragMode = ActiveDragMode.SMOOTH_BRUSH
                                } else {
                                    viewModel.selectElementAt(startDocPt, hitMarginDoc)
                                }
                            }
                            EditorTool.ERASE_PATH -> {
                                val sel = startState.primarySelectedElement
                                val candidatePaths = if (sel != null && sel.type == ShapeType.PATH) {
                                    listOf(sel)
                                } else {
                                    startState.document.elements.filter { it.type == ShapeType.PATH && it.visible && !it.locked }.asReversed()
                                }
                                var erased = false
                                for (pathEl in candidatePaths) {
                                    val segHit = VectorPathUtils.findClosestSegmentHit(pathEl, startDocPt, hitMarginDoc)
                                    if (segHit != null) {
                                        viewModel.erasePathSegmentAt(pathEl.id, segHit.segmentIndex)
                                        erased = true
                                        break
                                    }
                                }
                                if (!erased) dragMode = ActiveDragMode.PATH_ERASER
                            }
                            EditorTool.TEXT -> {}
                            EditorTool.NODE_EDIT -> {
                                val sel = startState.primarySelectedElement
                                if (sel != null && sel.type == ShapeType.PATH) {
                                    var foundHandle = false
                                    for (node in sel.nodes) {
                                        if (node.handleOut != null && VectorPathUtils.distance(startDocPt, node.handleOut) <= hitMarginDoc) {
                                            dragMode = ActiveDragMode.NODE_HANDLE_OUT
                                            activeNodeId = node.id
                                            viewModel.selectNode(node.id)
                                            foundHandle = true
                                            break
                                        }
                                        if (node.handleIn != null && VectorPathUtils.distance(startDocPt, node.handleIn) <= hitMarginDoc) {
                                            dragMode = ActiveDragMode.NODE_HANDLE_IN
                                            activeNodeId = node.id
                                            viewModel.selectNode(node.id)
                                            foundHandle = true
                                            break
                                        }
                                    }
                                    if (!foundHandle) {
                                        for (node in sel.nodes) {
                                            if (VectorPathUtils.distance(startDocPt, node.anchor) <= hitMarginDoc) {
                                                dragMode = ActiveDragMode.NODE_ANCHOR
                                                activeNodeId = node.id
                                                tappedNodeForTapToggle = true
                                                viewModel.selectNode(node.id, toggle = startState.multiSelectMode)
                                                foundHandle = true
                                                break
                                            }
                                        }
                                    }
                                    if (!foundHandle) {
                                        val segHit = VectorPathUtils.findClosestSegmentHit(sel, startDocPt, hitMarginDoc)
                                        if (segHit != null) {
                                            val now = System.currentTimeMillis()
                                            val segKey = "${sel.id}:${segHit.segmentIndex}"
                                            if (segKey == lastSegmentHitKey && (now - lastSegmentTapMs) < 380L) {
                                                viewModel.insertNodeAtSegment(sel.id, segHit.segmentIndex, segHit.t)
                                                lastSegmentTapMs = 0L
                                                lastSegmentHitKey = null
                                            } else {
                                                lastSegmentTapMs = now
                                                lastSegmentHitKey = segKey
                                            }
                                        } else {
                                            viewModel.selectElementAt(startDocPt, hitMarginDoc)
                                        }
                                    }
                                } else {
                                    viewModel.selectElementAt(startDocPt, hitMarginDoc)
                                }
                            }
                            EditorTool.SELECT -> {
                                val sel = startState.primarySelectedElement
                                if (sel != null && startState.selectedIds.size == 1 && !sel.locked) {
                                    val b = VectorPathUtils.getBounds(sel)
                                    val center = Vec2(b.centerX(), b.centerY())
                                    val localStart = if (sel.rotationDeg != 0f && sel.type != ShapeType.PATH) {
                                        VectorPathUtils.toLocalPoint(startDocPt, center, sel.rotationDeg)
                                    } else startDocPt

                                    val rotHandleBottom = Vec2(b.centerX(), b.bottom + rotHandleOffsetPx / vpStart.scale)
                                    val sideWidthHandle = Vec2(b.right, b.centerY())
                                    val corners = listOf(
                                        ResizeCorner.TOP_LEFT to Vec2(b.left, b.top),
                                        ResizeCorner.TOP_RIGHT to Vec2(b.right, b.top),
                                        ResizeCorner.BOTTOM_LEFT to Vec2(b.left, b.bottom),
                                        ResizeCorner.BOTTOM_RIGHT to Vec2(b.right, b.bottom)
                                    )
                                    val matchedCorner = corners.firstOrNull {
                                        VectorPathUtils.distance(localStart, it.second) <= hitMarginDoc
                                    }
                                    if (matchedCorner != null) {
                                        dragMode = ActiveDragMode.RESIZE_HANDLE
                                        activeCorner = matchedCorner.first
                                        originalBounds = b
                                        originalElement = sel
                                    } else if (sel.type != ShapeType.PATH && VectorPathUtils.distance(localStart, rotHandleBottom) <= hitMarginDoc) {
                                        dragMode = ActiveDragMode.ROTATE_HANDLE
                                        originalBounds = b
                                        originalElement = sel
                                    } else if (sel.type != ShapeType.LINE && sel.type != ShapeType.DIMENSION && VectorPathUtils.distance(localStart, sideWidthHandle) <= hitMarginDoc) {
                                        dragMode = ActiveDragMode.SIDE_WIDTH_HANDLE
                                        originalBounds = b
                                        originalElement = sel
                                    }
                                }
                                if (dragMode == ActiveDragMode.NONE) {
                                    val hit = VectorPathUtils.hitTestElement(startDocPt, startState.document.elements, hitMarginDoc)
                                    if (hit != null) {
                                        tappedElementId = hit.id
                                        if (hit.id !in startState.selectedIds && !startState.multiSelectMode) {
                                            viewModel.selectElementById(hit.id)
                                        } else if (startState.multiSelectMode) {
                                            viewModel.selectElementById(hit.id, toggle = true)
                                        }
                                        dragMode = ActiveDragMode.MOVE_SELECTION
                                    } else {
                                        if (!startState.multiSelectMode) {
                                            viewModel.selectElementAt(startDocPt, hitMarginDoc)
                                        }
                                        dragMode = ActiveDragMode.PAN_CANVAS
                                    }
                                }
                            }
                        }

                        var wasMultiTouch = false
                        do {
                            val event = awaitPointerEvent()
                            val pressedCount = event.changes.count { it.pressed }

                            if (pressedCount >= 2) {
                                if (!wasMultiTouch) {
                                    wasMultiTouch = true
                                    if (dragMode == ActiveDragMode.SHAPE_DRAFT) viewModel.finishShapeDraft()
                                    if (dragMode == ActiveDragMode.FREEHAND_DRAFT) viewModel.finishFreehand()
                                    if (dragMode == ActiveDragMode.SHAPE_BUILDER_STROKE) {
                                        viewModel.clearShapeBuilderTouchSelection()
                                        shapeBuilderTrail = emptyList()
                                    }
                                }
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val centroid = event.calculateCentroid(useCurrent = true)
                                val vp = currentUiState.viewport
                                val newScale = (vp.scale * zoomChange).coerceIn(0.18f, 6.0f)
                                val ratio = newScale / vp.scale
                                val newOffX = centroid.x - (centroid.x - vp.offsetX) * ratio + panChange.x
                                val newOffY = centroid.y - (centroid.y - vp.offsetY) * ratio + panChange.y
                                viewModel.updateViewport(newScale, newOffX, newOffY)
                                hudStatus = "Zoom ${(newScale * 100).roundToInt()}%"
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                                continue
                            }

                            if (wasMultiTouch) {
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                                continue
                            }

                            val change: PointerInputChange = event.changes.firstOrNull() ?: continue
                            if (!change.pressed) continue

                            val moveDist = hypot(
                                change.position.x - firstDown.position.x,
                                change.position.y - firstDown.position.y
                            )
                            if (moveDist > 6f) movedPastSlop = true

                            val vp = currentUiState.viewport
                            val currDoc = screenToDoc(change.position, vp.scale, vp.offsetX, vp.offsetY)

                            when (dragMode) {
                                ActiveDragMode.PAN_CANVAS -> {
                                    val delta = change.position - change.previousPosition
                                    viewModel.updateViewport(vp.scale, vp.offsetX + delta.x, vp.offsetY + delta.y)
                                }
                                ActiveDragMode.MOVE_SELECTION -> {
                                    if (movedPastSlop) {
                                        if (!pushedCheckpoint) {
                                            viewModel.pushUndoCheckpoint()
                                            pushedCheckpoint = true
                                        }
                                        val dx = currDoc.x - lastDocPos.pt.x
                                        val dy = currDoc.y - lastDocPos.pt.y
                                        viewModel.translateSelectedLive(dx, dy)
                                        currentUiState.primarySelectedElement?.let { moved ->
                                            hudStatus = "X: ${moved.x.roundToInt()}  Y: ${moved.y.roundToInt()}"
                                        }
                                    }
                                }
                                ActiveDragMode.RESIZE_HANDLE -> {
                                    val el = originalElement
                                    if (el != null && movedPastSlop) {
                                        if (!pushedCheckpoint) {
                                            viewModel.pushUndoCheckpoint()
                                            pushedCheckpoint = true
                                        }
                                        val center = Vec2(originalBounds.centerX(), originalBounds.centerY())
                                        val localCurr = if (el.rotationDeg != 0f && el.type != ShapeType.PATH) {
                                            VectorPathUtils.toLocalPoint(currDoc, center, el.rotationDeg)
                                        } else currDoc

                                        val nextRect = RectF(originalBounds)
                                        when (activeCorner) {
                                            ResizeCorner.TOP_LEFT -> {
                                                nextRect.left = min(localCurr.x, originalBounds.right - 24f)
                                                nextRect.top = min(localCurr.y, originalBounds.bottom - 24f)
                                            }
                                            ResizeCorner.TOP_RIGHT -> {
                                                nextRect.right = max(localCurr.x, originalBounds.left + 24f)
                                                nextRect.top = min(localCurr.y, originalBounds.bottom - 24f)
                                            }
                                            ResizeCorner.BOTTOM_LEFT -> {
                                                nextRect.left = min(localCurr.x, originalBounds.right - 24f)
                                                nextRect.bottom = max(localCurr.y, originalBounds.top + 24f)
                                            }
                                            ResizeCorner.BOTTOM_RIGHT -> {
                                                nextRect.right = max(localCurr.x, originalBounds.left + 24f)
                                                nextRect.bottom = max(localCurr.y, originalBounds.top + 24f)
                                            }
                                        }
                                        val resized = VectorPathUtils.resizeElement(el, nextRect)
                                        viewModel.updateElementLive(resized)
                                        hudStatus = "${nextRect.width().roundToInt()} × ${nextRect.height().roundToInt()} px"
                                    }
                                }
                                ActiveDragMode.SIDE_WIDTH_HANDLE -> {
                                    val el = originalElement
                                    if (el != null && movedPastSlop) {
                                        if (!pushedCheckpoint) {
                                            viewModel.pushUndoCheckpoint()
                                            pushedCheckpoint = true
                                        }
                                        val center = Vec2(originalBounds.centerX(), originalBounds.centerY())
                                        val localCurr = if (el.rotationDeg != 0f && el.type != ShapeType.PATH) {
                                            VectorPathUtils.toLocalPoint(currDoc, center, el.rotationDeg)
                                        } else currDoc
                                        if (el.type == ShapeType.TEXT) {
                                            val extra = ((localCurr.x - originalBounds.right) * 0.5f).coerceIn(0f, 180f)
                                            val updated = el.copy(textPaddingH = (el.textPaddingH + extra).coerceIn(0f, 180f))
                                            viewModel.updateElementLive(updated)
                                            hudStatus = "Pad: ${updated.textPaddingH.roundToInt()} px"
                                        } else {
                                            val nextRect = RectF(originalBounds).apply {
                                                right = max(localCurr.x, originalBounds.left + 24f)
                                            }
                                            val resized = VectorPathUtils.resizeElement(el, nextRect)
                                            viewModel.updateElementLive(resized)
                                            hudStatus = "W: ${nextRect.width().roundToInt()} px"
                                        }
                                    }
                                }
                                ActiveDragMode.ROTATE_HANDLE -> {
                                    val el = originalElement
                                    if (el != null && movedPastSlop) {
                                        if (!pushedCheckpoint) {
                                            viewModel.pushUndoCheckpoint()
                                            pushedCheckpoint = true
                                        }
                                        val center = Vec2(originalBounds.centerX(), originalBounds.centerY())
                                        val rawAngle = VectorPathUtils.angleBetween(center, currDoc) - 90f
                                        val snappedAngle = if (currentUiState.settings.snapToGrid) {
                                            VectorPathUtils.snapValue(rawAngle, 15f, true)
                                        } else rawAngle
                                        viewModel.updateElementLive(el.copy(rotationDeg = snappedAngle))
                                        hudStatus = "Rot: ${snappedAngle.roundToInt()}°"
                                    }
                                }
                                ActiveDragMode.NODE_ANCHOR -> {
                                    val el = currentUiState.primarySelectedElement
                                    val nid = activeNodeId
                                    if (el != null && nid != null && movedPastSlop) {
                                        if (!pushedCheckpoint) {
                                            viewModel.pushUndoCheckpoint()
                                            pushedCheckpoint = true
                                        }
                                        viewModel.moveNodeAnchorLive(el.id, nid, currDoc)
                                        hudStatus = "Node X: ${currDoc.x.roundToInt()}  Y: ${currDoc.y.roundToInt()}"
                                    }
                                }
                                ActiveDragMode.NODE_HANDLE_IN, ActiveDragMode.NODE_HANDLE_OUT -> {
                                    val el = currentUiState.primarySelectedElement
                                    val nid = activeNodeId
                                    if (el != null && nid != null && movedPastSlop) {
                                        if (!pushedCheckpoint) {
                                            viewModel.pushUndoCheckpoint()
                                            pushedCheckpoint = true
                                        }
                                        viewModel.moveNodeHandleLive(
                                            el.id,
                                            nid,
                                            isOutHandle = dragMode == ActiveDragMode.NODE_HANDLE_OUT,
                                            newPos = currDoc
                                        )
                                        el.nodes.find { it.id == nid }?.let { node ->
                                            val hPt = if (dragMode == ActiveDragMode.NODE_HANDLE_OUT) node.handleOut else node.handleIn
                                            if (hPt != null) {
                                                hudStatus = VectorPathUtils.formatHandleReadout(node.anchor, hPt)
                                            }
                                        }
                                    }
                                }
                                ActiveDragMode.CONVERT_PULL_HANDLES -> {
                                    val el = currentUiState.primarySelectedElement
                                    val nid = activeNodeId
                                    if (el != null && nid != null && movedPastSlop) {
                                        if (!pushedCheckpoint) {
                                            viewModel.pushUndoCheckpoint()
                                            pushedCheckpoint = true
                                            viewModel.setSelectedNodeJoinType(NodeJoinType.SYMMETRIC, nid)
                                        }
                                        viewModel.moveNodeHandleLive(el.id, nid, isOutHandle = true, newPos = currDoc)
                                        el.nodes.find { it.id == nid }?.let { node ->
                                            hudStatus = VectorPathUtils.formatHandleReadout(node.anchor, currDoc)
                                        }
                                    }
                                }
                                ActiveDragMode.SMOOTH_BRUSH -> {
                                    val el = currentUiState.primarySelectedElement
                                    if (el != null && el.type == ShapeType.PATH) {
                                        if (!pushedCheckpoint) {
                                            viewModel.pushUndoCheckpoint()
                                            pushedCheckpoint = true
                                        }
                                        viewModel.smoothPathLive(el.id, currDoc, radius = hitMarginDoc * 1.9f)
                                        hudStatus = "Smoothing path..."
                                    }
                                }
                                ActiveDragMode.PATH_ERASER -> {
                                    val candidate = currentUiState.primarySelectedElement?.takeIf { it.type == ShapeType.PATH }
                                    if (candidate != null) {
                                        val segHit = VectorPathUtils.findClosestSegmentHit(candidate, currDoc, hitMarginDoc)
                                        if (segHit != null) {
                                            viewModel.erasePathSegmentAt(candidate.id, segHit.segmentIndex)
                                            dragMode = ActiveDragMode.NONE
                                        }
                                    }
                                }
                                ActiveDragMode.SHAPE_DRAFT -> viewModel.updateShapeDraft(currDoc)
                                ActiveDragMode.FREEHAND_DRAFT -> viewModel.appendFreehand(currDoc)
                                ActiveDragMode.PEN_HANDLE_PULL -> {
                                    viewModel.updatePenHoverCursor(currDoc)
                                    if (movedPastSlop) {
                                        viewModel.updateLastPenHandle(currDoc)
                                        currentUiState.penDraftNodes.lastOrNull()?.let { lastNode ->
                                            hudStatus = VectorPathUtils.formatHandleReadout(lastNode.anchor, currDoc)
                                        }
                                    }
                                }
                                ActiveDragMode.SHAPE_BUILDER_STROKE -> {
                                    viewModel.touchShapeBuilderRegionAt(currDoc)
                                    shapeBuilderTrail = shapeBuilderTrail + currDoc
                                    val sb = currentUiState.shapeBuilder
                                    val cnt = sb.activeSelectedRegionIds.size
                                    if (cnt > 0) {
                                        hudStatus = if (sb.deleteMode) "Delete $cnt region(s)" else "Merge $cnt region(s)"
                                    }
                                }
                                ActiveDragMode.NONE -> {}
                            }
                            lastDocPos.pt = currDoc
                            if (change.positionChanged()) change.consume()
                        } while (event.changes.any { it.pressed })

                        val elapsedMs = System.currentTimeMillis() - downTimeMs
                        if (!wasMultiTouch && !movedPastSlop && tappedNodeForTapToggle && activeNodeId != null && elapsedMs >= 420L) {
                            viewModel.openNodeJoinMenu(activeNodeId)
                            longPressTriggered = true
                        } else if (!wasMultiTouch && !movedPastSlop && dragMode == ActiveDragMode.SHAPE_BUILDER_STROKE && sbRegionOnDown != null && elapsedMs >= 420L) {
                            viewModel.openShapeBuilderRegionStylePicker(sbRegionOnDown)
                            longPressTriggered = true
                        }

                        hudStatus = null
                        shapeBuilderTrail = emptyList()

                        if (!wasMultiTouch && !longPressTriggered) {
                            when (dragMode) {
                                ActiveDragMode.SHAPE_BUILDER_STROKE -> {
                                    if (sbRegionOnDown == null && !movedPastSlop) {
                                        viewModel.clearShapeBuilderTouchSelection()
                                    } else {
                                        viewModel.commitShapeBuilderStroke()
                                    }
                                }
                                ActiveDragMode.SHAPE_DRAFT -> viewModel.finishShapeDraft()
                                ActiveDragMode.FREEHAND_DRAFT -> viewModel.finishFreehand()
                                ActiveDragMode.CONVERT_PULL_HANDLES -> {
                                    if (!movedPastSlop && activeNodeId != null) {
                                        viewModel.toggleSelectedNodeSmooth(activeNodeId)
                                    } else if (pushedCheckpoint) {
                                        viewModel.commitLiveTransform()
                                    }
                                }
                                ActiveDragMode.SMOOTH_BRUSH -> {
                                    if (pushedCheckpoint) viewModel.commitLiveTransform()
                                }
                                ActiveDragMode.MOVE_SELECTION -> {
                                    if (pushedCheckpoint) {
                                        viewModel.commitLiveTransform()
                                    } else {
                                        viewModel.clearSmartGuides()
                                        // Double-tap on text element opens Text Editor directly!
                                        val now = System.currentTimeMillis()
                                        if (!movedPastSlop && tappedElementId != null) {
                                            if (tappedElementId == lastTapElementId && (now - lastTapTimeMs) < 350L) {
                                                viewModel.openTextEditorForSelected()
                                                lastTapTimeMs = 0L
                                                lastTapElementId = null
                                            } else {
                                                lastTapTimeMs = now
                                                lastTapElementId = tappedElementId
                                            }
                                        }
                                    }
                                }
                                ActiveDragMode.RESIZE_HANDLE,
                                ActiveDragMode.SIDE_WIDTH_HANDLE,
                                ActiveDragMode.ROTATE_HANDLE,
                                ActiveDragMode.NODE_ANCHOR,
                                ActiveDragMode.NODE_HANDLE_IN,
                                ActiveDragMode.NODE_HANDLE_OUT -> {
                                    if (pushedCheckpoint) viewModel.commitLiveTransform()
                                    else viewModel.clearSmartGuides()
                                }
                                ActiveDragMode.NONE -> {
                                    if (currentUiState.activeTool == EditorTool.TEXT && !movedPastSlop) {
                                        viewModel.placeNewTextAt(startDocPt)
                                    }
                                }
                                else -> {}
                            }
                        }
                    }
                }
        ) {
            val vp = uiState.viewport
            val doc = uiState.document

            drawWorkspaceDots(vp.scale, vp.offsetX, vp.offsetY, bgGridColor)

            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                native.save()
                native.translate(vp.offsetX, vp.offsetY)
                native.scale(vp.scale, vp.scale)

                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x22000000
                    setShadowLayer(20f / vp.scale, 0f, 6f / vp.scale, 0x33000000)
                }
                native.drawRect(0f, 0f, doc.artboardWidth, doc.artboardHeight, shadowPaint)

                if (doc.transparentArtboard) {
                    val tile = 40f
                    val lightP = Paint().apply { color = 0xFFE2E8F0.toInt() }
                    val darkP = Paint().apply { color = 0xFFCBD5E1.toInt() }
                    var cy = 0f
                    var row = 0
                    while (cy < doc.artboardHeight) {
                        var cx = 0f
                        var col = 0
                        while (cx < doc.artboardWidth) {
                            val p = if ((row + col) % 2 == 0) lightP else darkP
                            native.drawRect(
                                cx, cy,
                                min(doc.artboardWidth, cx + tile),
                                min(doc.artboardHeight, cy + tile),
                                p
                            )
                            cx += tile
                            col++
                        }
                        cy += tile
                        row++
                    }
                } else {
                    PngExporter.drawArtboardBackground(native, doc)
                }

                native.save()
                native.clipRect(0f, 0f, doc.artboardWidth, doc.artboardHeight)
                if (doc.effects.rotationDeg != 0f) {
                    native.save()
                    native.rotate(doc.effects.rotationDeg, doc.artboardWidth / 2f, doc.artboardHeight / 2f)
                }
                val elementsToDraw = if (uiState.shapeBuilder.isActive) {
                    doc.elements.filter { it.visible && it.id !in uiState.shapeBuilder.sourceElementIds }
                } else {
                    doc.elements.filter { it.visible }
                }
                PngExporter.drawElementListWithMasks(native, elementsToDraw, uiState.shapeDraft)

                if (uiState.shapeBuilder.isActive) {
                    val sb = uiState.shapeBuilder
                    val dashEffect = android.graphics.DashPathEffect(floatArrayOf(12f / vp.scale, 8f / vp.scale), 0f)
                    sb.regions.forEach { region ->
                        val rPath = ShapeBuilderEngine.buildAndroidRegionPath(region)
                        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.FILL
                            color = region.fillColor.toInt()
                            alpha = 215
                        }
                        native.drawPath(rPath, fillPaint)

                        region.strokeColor?.let { sc ->
                            if (region.strokeWidth > 0f) {
                                val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    style = Paint.Style.STROKE
                                    color = sc.toInt()
                                    strokeWidth = region.strokeWidth
                                }
                                native.drawPath(rPath, sp)
                            }
                        }

                        val isSelected = region.id in sb.activeSelectedRegionIds
                        val isHovered = region.id == sb.hoveredRegionId
                        if (isSelected || isHovered) {
                            val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                style = Paint.Style.FILL
                                color = when {
                                    isSelected && sb.deleteMode -> 0x7AEF4444
                                    isSelected -> 0x802196F3.toInt() // #2196F3 50%
                                    sb.deleteMode -> 0x44EF4444
                                    else -> 0x4D3366CC // #3366CC 30%
                                }
                            }
                            native.drawPath(rPath, overlayPaint)
                        }

                        val meshBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = if (isSelected) 3f / vp.scale else 1.4f / vp.scale
                            color = when {
                                isSelected && sb.deleteMode -> 0xFFDC2626.toInt()
                                isSelected -> 0xFF2196F3.toInt()
                                isHovered -> 0xFF3366CC.toInt()
                                else -> 0xBB0F172A.toInt()
                            }
                            if (isSelected) pathEffect = dashEffect
                        }
                        native.drawPath(rPath, meshBorderPaint)
                    }

                    if (sb.showIntersections) {
                        val dotFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.FILL
                            color = 0xFFFFFFFF.toInt()
                        }
                        val dotStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            color = 0xFFF59E0B.toInt()
                            strokeWidth = 2.2f / vp.scale
                        }
                        val radius = 5f / vp.scale
                        sb.intersections.forEach { ix ->
                            native.drawCircle(ix.point.x, ix.point.y, radius, dotFill)
                            native.drawCircle(ix.point.x, ix.point.y, radius, dotStroke)
                        }
                    }
                }
                if (doc.effects.rotationDeg != 0f) {
                    native.restore()
                }
                PngExporter.drawCanvasOverlays(native, doc.artboardWidth, doc.artboardHeight, doc.effects)
                native.restore()

                if (uiState.smartGuides.isNotEmpty()) {
                    val guidePaint = Paint().apply {
                        color = 0xFFF43F5E.toInt()
                        strokeWidth = 2f / vp.scale
                    }
                    uiState.smartGuides.forEach { g ->
                        if (g.vertical) {
                            native.drawLine(g.position, g.start, g.position, g.end, guidePaint)
                        } else {
                            native.drawLine(g.start, g.position, g.end, g.position, guidePaint)
                        }
                    }
                }

                if (uiState.settings.showGrid) {
                    val divs = uiState.settings.gridDivisions.coerceIn(2, 16)
                    val gridPaint = Paint().apply {
                        color = 0xAA334155.toInt()
                        strokeWidth = 1.3f / vp.scale
                    }
                    for (i in 1 until divs) {
                        val gx = (doc.artboardWidth / divs) * i
                        native.drawLine(gx, 0f, gx, doc.artboardHeight, gridPaint)
                        val gy = (doc.artboardHeight / divs) * i
                        native.drawLine(0f, gy, doc.artboardWidth, gy, gridPaint)
                    }
                }

                val borderPaint = Paint().apply {
                    color = 0x6694A3B8
                    style = Paint.Style.STROKE
                    strokeWidth = 1.5f / vp.scale
                }
                native.drawRect(0f, 0f, doc.artboardWidth, doc.artboardHeight, borderPaint)

                val artLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF64748B.toInt()
                    textSize = 11f * (density.density / vp.scale)
                    typeface = Typeface.MONOSPACE
                }
                native.drawText(
                    "${doc.artboardWidth.toInt()} × ${doc.artboardHeight.toInt()}",
                    0f,
                    -10f / vp.scale,
                    artLabelPaint
                )

                native.restore()
            }

            if (uiState.freehandDraft.size >= 2) {
                val path = androidx.compose.ui.graphics.Path().apply {
                    val first = uiState.freehandDraft.first()
                    moveTo(vp.offsetX + first.x * vp.scale, vp.offsetY + first.y * vp.scale)
                    for (pt in uiState.freehandDraft.drop(1)) {
                        lineTo(vp.offsetX + pt.x * vp.scale, vp.offsetY + pt.y * vp.scale)
                    }
                }
                drawPath(path = path, color = selectionOutlineColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            }

            if (uiState.penDraftNodes.isNotEmpty()) {
                val nodes = uiState.penDraftNodes
                val draftPath = androidx.compose.ui.graphics.Path().apply {
                    val p0 = nodes[0].anchor
                    moveTo(vp.offsetX + p0.x * vp.scale, vp.offsetY + p0.y * vp.scale)
                    for (i in 1 until nodes.size) {
                        val prev = nodes[i - 1]
                        val curr = nodes[i]
                        val c1 = prev.handleOut ?: prev.anchor
                        val c2 = curr.handleIn ?: curr.anchor
                        cubicTo(
                            vp.offsetX + c1.x * vp.scale, vp.offsetY + c1.y * vp.scale,
                            vp.offsetX + c2.x * vp.scale, vp.offsetY + c2.y * vp.scale,
                            vp.offsetX + curr.anchor.x * vp.scale, vp.offsetY + curr.anchor.y * vp.scale
                        )
                    }
                }
                drawPath(path = draftPath, color = selectionOutlineColor, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))

                // Live Rubber-Band Guide from last anchor to current cursor/touch position
                uiState.penConfig.hoverCursorDoc?.let { hoverPt ->
                    val last = nodes.last()
                    val previewTarget = if (uiState.penConfig.constrainAngle) {
                        VectorPathUtils.constrainTo45Deg(last.anchor, hoverPt)
                    } else hoverPt
                    val rubberPath = androidx.compose.ui.graphics.Path().apply {
                        moveTo(vp.offsetX + last.anchor.x * vp.scale, vp.offsetY + last.anchor.y * vp.scale)
                        val c1 = last.handleOut ?: last.anchor
                        cubicTo(
                            vp.offsetX + c1.x * vp.scale, vp.offsetY + c1.y * vp.scale,
                            vp.offsetX + previewTarget.x * vp.scale, vp.offsetY + previewTarget.y * vp.scale,
                            vp.offsetX + previewTarget.x * vp.scale, vp.offsetY + previewTarget.y * vp.scale
                        )
                    }
                    drawPath(
                        path = rubberPath,
                        color = selectionOutlineColor.copy(alpha = 0.65f),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                        )
                    )
                }

                nodes.forEachIndexed { idx, node ->
                    val ax = vp.offsetX + node.anchor.x * vp.scale
                    val ay = vp.offsetY + node.anchor.y * vp.scale
                    node.handleIn?.let { hIn ->
                        val hx = vp.offsetX + hIn.x * vp.scale
                        val hy = vp.offsetY + hIn.y * vp.scale
                        drawLine(AmberHighlight.copy(alpha = 0.85f), Offset(ax, ay), Offset(hx, hy), 1.5.dp.toPx())
                        drawCircle(AmberHighlight, radius = 5.dp.toPx(), center = Offset(hx, hy))
                    }
                    node.handleOut?.let { hOut ->
                        val hx = vp.offsetX + hOut.x * vp.scale
                        val hy = vp.offsetY + hOut.y * vp.scale
                        drawLine(AmberHighlight.copy(alpha = 0.85f), Offset(ax, ay), Offset(hx, hy), 1.5.dp.toPx())
                        drawCircle(AmberHighlight, radius = 5.dp.toPx(), center = Offset(hx, hy))
                    }
                    if (idx == 0 && nodes.size >= 3) {
                        drawCircle(AmberHighlight.copy(alpha = 0.3f), radius = 16.dp.toPx(), center = Offset(ax, ay))
                    }
                    if (node.joinType == NodeJoinType.CORNER) {
                        val s = 12.dp.toPx()
                        drawRect(Color.White, topLeft = Offset(ax - s / 2f, ay - s / 2f), size = Size(s, s))
                        drawRect(selectionOutlineColor, topLeft = Offset(ax - s / 2f, ay - s / 2f), size = Size(s, s), style = Stroke(2.2.dp.toPx()))
                    } else {
                        drawCircle(Color.White, radius = 7.dp.toPx(), center = Offset(ax, ay))
                        drawCircle(selectionOutlineColor, radius = 7.dp.toPx(), center = Offset(ax, ay), style = Stroke(2.5.dp.toPx()))
                    }
                }
            }

            if (shapeBuilderTrail.size >= 2 && uiState.shapeBuilder.isActive) {
                val trailPath = androidx.compose.ui.graphics.Path().apply {
                    val first = shapeBuilderTrail.first()
                    moveTo(vp.offsetX + first.x * vp.scale, vp.offsetY + first.y * vp.scale)
                    for (pt in shapeBuilderTrail.drop(1)) {
                        lineTo(vp.offsetX + pt.x * vp.scale, vp.offsetY + pt.y * vp.scale)
                    }
                }
                drawPath(
                    path = trailPath,
                    color = if (uiState.shapeBuilder.deleteMode) Color(0xFFEF4444) else Color(0xFF2196F3),
                    style = Stroke(
                        width = 3.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                    )
                )
            }

            // Rotated Selection Frame + Corner Scale Circles + Right Width Pill + Curved Rotate Arc
            val selectedElements = if (uiState.shapeBuilder.isActive) {
                emptyList()
            } else {
                doc.elements.filter { it.id in uiState.selectedIds }
            }
            selectedElements.forEach { sel ->
                val b = VectorPathUtils.getBounds(sel)
                val left = vp.offsetX + b.left * vp.scale
                val top = vp.offsetY + b.top * vp.scale
                val right = vp.offsetX + b.right * vp.scale
                val bottom = vp.offsetY + b.bottom * vp.scale
                val centerPx = Offset((left + right) / 2f, (top + bottom) / 2f)
                val boxRot = if (sel.type == ShapeType.PATH) 0f else sel.rotationDeg

                rotate(degrees = boxRot, pivot = centerPx) {
                    drawRect(
                        color = Color.White.copy(alpha = 0.9f),
                        topLeft = Offset(left, top),
                        size = Size(max(2f, right - left), max(2f, bottom - top)),
                        style = Stroke(
                            width = 1.8.dp.toPx(),
                            pathEffect = if (sel.locked) PathEffect.dashPathEffect(floatArrayOf(10f, 10f)) else null
                        )
                    )
                    drawRect(
                        color = selectionOutlineColor.copy(alpha = 0.65f),
                        topLeft = Offset(left, top),
                        size = Size(max(2f, right - left), max(2f, bottom - top)),
                        style = Stroke(width = 1.dp.toPx())
                    )

                    if (selectedElements.size == 1 && !sel.locked && uiState.activeTool == EditorTool.SELECT) {
                        val corners = listOf(
                            Offset(left, top),
                            Offset(right, top),
                            Offset(left, bottom),
                            Offset(right, bottom)
                        )
                        corners.forEach { c ->
                            drawCircle(Color.White, radius = 7.dp.toPx(), center = c)
                            drawCircle(selectionOutlineColor, radius = 7.dp.toPx(), center = c, style = Stroke(2.dp.toPx()))
                        }

                        // Side Width Pill Handle (PixelLab style)
                        if (sel.type != ShapeType.LINE && sel.type != ShapeType.DIMENSION) {
                            val pillW = 6.dp.toPx()
                            val pillH = 20.dp.toPx()
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(right - pillW / 2f, centerPx.y - pillH / 2f),
                                size = Size(pillW, pillH),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(pillW / 2f, pillW / 2f)
                            )
                            drawRoundRect(
                                color = selectionOutlineColor,
                                topLeft = Offset(right - pillW / 2f, centerPx.y - pillH / 2f),
                                size = Size(pillW, pillH),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(pillW / 2f, pillW / 2f),
                                style = Stroke(1.5.dp.toPx())
                            )
                        }

                        // Curved bottom rotation arc handle (`∪`)
                        if (sel.type != ShapeType.PATH) {
                            val arcCenterX = (left + right) / 2f
                            val arcW = 28.dp.toPx()
                            val arcH = 14.dp.toPx()
                            val arcTop = bottom + 12.dp.toPx()
                            drawArc(
                                color = Color.Black.copy(alpha = 0.35f),
                                startAngle = 15f,
                                sweepAngle = 150f,
                                useCenter = false,
                                topLeft = Offset(arcCenterX - arcW / 2f, arcTop + 1.dp.toPx()),
                                size = Size(arcW, arcH),
                                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = Color.White,
                                startAngle = 15f,
                                sweepAngle = 150f,
                                useCenter = false,
                                topLeft = Offset(arcCenterX - arcW / 2f, arcTop),
                                size = Size(arcW, arcH),
                                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                }

                val isPathInspectMode = uiState.activeTool in setOf(
                    EditorTool.NODE_EDIT,
                    EditorTool.CONVERT_ANCHOR,
                    EditorTool.SMOOTH_PATH,
                    EditorTool.ERASE_PATH
                )
                if (selectedElements.size == 1 && !sel.locked && isPathInspectMode && sel.type == ShapeType.PATH) {
                    sel.nodes.forEach { node ->
                        val ax = vp.offsetX + node.anchor.x * vp.scale
                        val ay = vp.offsetY + node.anchor.y * vp.scale
                        val isSelectedNode = node.id in uiState.selectedNodeIds || node.id == uiState.selectedNodeId

                        node.handleIn?.let { hIn ->
                            val hx = vp.offsetX + hIn.x * vp.scale
                            val hy = vp.offsetY + hIn.y * vp.scale
                            drawLine(AmberHighlight, Offset(ax, ay), Offset(hx, hy), 1.5.dp.toPx())
                            drawCircle(AmberHighlight, radius = 5.5.dp.toPx(), center = Offset(hx, hy))
                        }
                        node.handleOut?.let { hOut ->
                            val hx = vp.offsetX + hOut.x * vp.scale
                            val hy = vp.offsetY + hOut.y * vp.scale
                            drawLine(AmberHighlight, Offset(ax, ay), Offset(hx, hy), 1.5.dp.toPx())
                            drawCircle(AmberHighlight, radius = 5.5.dp.toPx(), center = Offset(hx, hy))
                        }
                        if (isSelectedNode) {
                            drawCircle(selectionOutlineColor.copy(alpha = 0.25f), radius = 16.dp.toPx(), center = Offset(ax, ay))
                        }
                        if (node.joinType == NodeJoinType.CORNER) {
                            val s = 13.dp.toPx()
                            drawRect(
                                color = if (isSelectedNode) selectionOutlineColor else Color.White,
                                topLeft = Offset(ax - s / 2f, ay - s / 2f),
                                size = Size(s, s)
                            )
                            drawRect(
                                color = if (isSelectedNode) Color.White else selectionOutlineColor,
                                topLeft = Offset(ax - s / 2f, ay - s / 2f),
                                size = Size(s, s),
                                style = Stroke(2.2.dp.toPx())
                            )
                        } else {
                            drawCircle(if (isSelectedNode) selectionOutlineColor else Color.White, radius = 7.dp.toPx(), center = Offset(ax, ay))
                            drawCircle(if (isSelectedNode) Color.White else selectionOutlineColor, radius = 7.dp.toPx(), center = Offset(ax, ay), style = Stroke(2.5.dp.toPx()))
                        }
                    }
                }
            }
        }

        // Live Precision Transform HUD during Drag / Resize / Rotate or Shape Builder computation
        val activeHud = when {
            uiState.shapeBuilder.isActive && uiState.shapeBuilder.isComputing -> "Computing Shape Builder regions..."
            else -> hudStatus
        }
        activeHud?.let { status ->
            Surface(
                shape = RoundedCornerShape(3.dp),
                color = PixelBlueHeaderDeep.copy(alpha = 0.92f),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (uiState.shapeBuilder.isActive && uiState.shapeBuilder.isComputing) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = status,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

private class StartDocPosHolder(var pt: Vec2)

private fun DrawScope.drawWorkspaceDots(
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    color: Color
) {
    val spacing = (80f * scale).coerceIn(28f, 120f)
    val startX = ((offsetX % spacing) + spacing) % spacing
    val startY = ((offsetY % spacing) + spacing) % spacing
    var x = startX
    while (x < size.width) {
        var y = startY
        while (y < size.height) {
            drawCircle(color = color, radius = 1.2.dp.toPx(), center = Offset(x, y))
            y += spacing
        }
        x += spacing
    }
}
