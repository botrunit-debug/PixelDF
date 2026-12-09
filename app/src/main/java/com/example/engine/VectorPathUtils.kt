package com.example.engine

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RectF
import com.example.model.ArrowCapStyle
import com.example.model.BezierNode
import com.example.model.BooleanOp
import com.example.model.FillMode
import com.example.model.NodeJoinType
import com.example.model.ShapeType
import com.example.model.SmartGuideLine
import com.example.model.Vec2
import com.example.model.VectorElement
import com.example.model.VectorStyle
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class SnapAdjustment(
    val dx: Float,
    val dy: Float,
    val guides: List<SmartGuideLine>
)

data class PathSegmentHit(
    val segmentIndex: Int,
    val t: Float,
    val point: Vec2,
    val distance: Float
)

object VectorPathUtils {

    fun toLocalPoint(docPt: Vec2, center: Vec2, rotationDeg: Float): Vec2 {
        if (abs(rotationDeg) < 0.01f) return docPt
        val rad = Math.toRadians(-rotationDeg.toDouble())
        val dx = docPt.x - center.x
        val dy = docPt.y - center.y
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        return Vec2(
            center.x + dx * cosA - dy * sinA,
            center.y + dx * sinA + dy * cosA
        )
    }

    fun fromLocalPoint(localPt: Vec2, center: Vec2, rotationDeg: Float): Vec2 {
        if (abs(rotationDeg) < 0.01f) return localPt
        val rad = Math.toRadians(rotationDeg.toDouble())
        val dx = localPt.x - center.x
        val dy = localPt.y - center.y
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        return Vec2(
            center.x + dx * cosA - dy * sinA,
            center.y + dx * sinA + dy * cosA
        )
    }

    fun buildPath(element: VectorElement): Path {
        val path = Path()
        when (element.type) {
            ShapeType.RECTANGLE, ShapeType.IMAGE -> {
                val left = min(element.x, element.x + element.width)
                val top = min(element.y, element.y + element.height)
                val right = max(element.x, element.x + element.width)
                val bottom = max(element.y, element.y + element.height)
                val maxR = min(right - left, bottom - top) / 2f
                val r = element.style.cornerRadius.coerceIn(0f, maxR)
                path.addRoundRect(RectF(left, top, right, bottom), r, r, Path.Direction.CW)
            }
            ShapeType.ELLIPSE -> {
                val left = min(element.x, element.x + element.width)
                val top = min(element.y, element.y + element.height)
                val right = max(element.x, element.x + element.width)
                val bottom = max(element.y, element.y + element.height)
                path.addOval(RectF(left, top, right, bottom), Path.Direction.CW)
            }
            ShapeType.POLYGON -> {
                val cx = element.x + element.width / 2f
                val cy = element.y + element.height / 2f
                val rx = abs(element.width) / 2f
                val ry = abs(element.height) / 2f
                val sides = element.polygonSides.coerceIn(3, 24)
                for (i in 0 until sides) {
                    val angle = -PI / 2.0 + (2.0 * PI * i / sides)
                    val px = cx + (rx * cos(angle)).toFloat()
                    val py = cy + (ry * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
            }
            ShapeType.STAR -> {
                val cx = element.x + element.width / 2f
                val cy = element.y + element.height / 2f
                val rx = abs(element.width) / 2f
                val ry = abs(element.height) / 2f
                val points = element.polygonSides.coerceIn(3, 16)
                val inner = element.starInnerRatio.coerceIn(0.15f, 0.85f)
                val total = points * 2
                for (i in 0 until total) {
                    val angle = -PI / 2.0 + (2.0 * PI * i / total)
                    val ratio = if (i % 2 == 0) 1f else inner
                    val px = cx + (rx * ratio * cos(angle)).toFloat()
                    val py = cy + (ry * ratio * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
            }
            ShapeType.LINE, ShapeType.DIMENSION, ShapeType.ARROW -> {
                path.moveTo(element.x, element.y)
                path.lineTo(element.x + element.width, element.y + element.height)
            }
            ShapeType.TEXT -> {
                val bounds = getBounds(element)
                path.addRect(bounds, Path.Direction.CW)
            }
            ShapeType.PATH -> {
                val nodes = element.nodes
                if (nodes.isNotEmpty()) {
                    path.moveTo(nodes[0].anchor.x, nodes[0].anchor.y)
                    for (i in 1 until nodes.size) {
                        val prev = nodes[i - 1]
                        val curr = nodes[i]
                        appendSegment(path, prev, curr)
                    }
                    if (element.closed && nodes.size >= 2) {
                        appendSegment(path, nodes.last(), nodes.first())
                        path.close()
                    }
                }
            }
        }
        if (element.rotationDeg != 0f && element.type != ShapeType.PATH) {
            val bounds = getBounds(element)
            val matrix = Matrix().apply {
                postRotate(element.rotationDeg, bounds.centerX(), bounds.centerY())
            }
            path.transform(matrix)
        }
        return path
    }

    fun buildArrowHeadPath(tip: Vec2, angleRad: Float, size: Float, style: ArrowCapStyle): Path {
        val path = Path()
        val cosA = cos(angleRad.toDouble()).toFloat()
        val sinA = sin(angleRad.toDouble()).toFloat()
        fun rot(lx: Float, ly: Float): Vec2 = Vec2(
            tip.x + lx * cosA - ly * sinA,
            tip.y + lx * sinA + ly * cosA
        )
        when (style) {
            ArrowCapStyle.NONE -> {}
            ArrowCapStyle.TRIANGLE -> {
                val p1 = rot(-size, -size * 0.56f)
                val p2 = rot(-size, size * 0.56f)
                path.moveTo(tip.x, tip.y)
                path.lineTo(p1.x, p1.y)
                path.lineTo(p2.x, p2.y)
                path.close()
            }
            ArrowCapStyle.BARBED -> {
                val p1 = rot(-size * 1.15f, -size * 0.62f)
                val notch = rot(-size * 0.65f, 0f)
                val p2 = rot(-size * 1.15f, size * 0.62f)
                path.moveTo(tip.x, tip.y)
                path.lineTo(p1.x, p1.y)
                path.lineTo(notch.x, notch.y)
                path.lineTo(p2.x, p2.y)
                path.close()
            }
            ArrowCapStyle.DIAMOND -> {
                val p1 = rot(-size * 0.55f, -size * 0.42f)
                val back = rot(-size * 1.1f, 0f)
                val p2 = rot(-size * 0.55f, size * 0.42f)
                path.moveTo(tip.x, tip.y)
                path.lineTo(p1.x, p1.y)
                path.lineTo(back.x, back.y)
                path.lineTo(p2.x, p2.y)
                path.close()
            }
            ArrowCapStyle.CIRCLE -> {
                val center = rot(-size * 0.42f, 0f)
                path.addCircle(center.x, center.y, size * 0.42f, Path.Direction.CW)
            }
        }
        return path
    }

    private fun appendSegment(path: Path, from: BezierNode, to: BezierNode) {
        val c1 = from.handleOut ?: from.anchor
        val c2 = to.handleIn ?: to.anchor
        if (from.handleOut == null && to.handleIn == null) {
            path.lineTo(to.anchor.x, to.anchor.y)
        } else {
            path.cubicTo(c1.x, c1.y, c2.x, c2.y, to.anchor.x, to.anchor.y)
        }
    }

    fun getBounds(element: VectorElement): RectF {
        return when (element.type) {
            ShapeType.PATH -> {
                if (element.nodes.isEmpty()) return RectF(element.x, element.y, element.x, element.y)
                val path = buildPath(element)
                val rect = RectF()
                path.computeBounds(rect, true)
                if (rect.width() < 2f) rect.inset(-4f, 0f)
                if (rect.height() < 2f) rect.inset(0f, -4f)
                rect
            }
            ShapeType.TEXT -> {
                val lines = element.text.split("\n").ifEmpty { listOf(" ") }
                val longest = lines.maxOfOrNull { it.length } ?: 1
                val spacingScale = 1f + (element.textLetterSpacing * 0.04f)
                val approxW = max(90f, longest * element.fontSize * 0.56f * spacingScale) + element.textPaddingH * 2f
                val lineH = element.fontSize * element.textLineSpacing.coerceIn(0.8f, 2.2f)
                val totalH = element.fontSize + (lines.size - 1) * lineH
                val curveExtra = abs(element.textCurveAmount) * 1.4f
                RectF(
                    element.x - 8f - element.textPaddingH,
                    element.y - element.fontSize * 0.85f - if (element.textCurveAmount > 0f) curveExtra else 0f,
                    element.x + approxW + 8f,
                    element.y + totalH - element.fontSize * 0.72f + if (element.textCurveAmount < 0f) curveExtra else 0f
                )
            }
            ShapeType.LINE, ShapeType.DIMENSION, ShapeType.ARROW -> {
                val left = min(element.x, element.x + element.width)
                val top = min(element.y, element.y + element.height)
                val right = max(element.x, element.x + element.width)
                val bottom = max(element.y, element.y + element.height)
                val rect = RectF(left, top, right, bottom)
                val minPad = if (element.type == ShapeType.ARROW) max(20f, element.arrowHeadSize * 0.6f) else 12f
                if (rect.width() < minPad) rect.inset(-minPad, 0f)
                if (rect.height() < minPad) rect.inset(0f, -minPad)
                rect
            }
            else -> {
                val left = min(element.x, element.x + element.width)
                val top = min(element.y, element.y + element.height)
                val right = max(element.x, element.x + element.width)
                val bottom = max(element.y, element.y + element.height)
                RectF(left, top, right, bottom)
            }
        }
    }

    fun computeSmartSnap(
        moving: VectorElement,
        others: List<VectorElement>,
        artboardW: Float,
        artboardH: Float,
        threshold: Float = 12f
    ): SnapAdjustment {
        val b = getBounds(moving)
        val cx = b.centerX()
        val cy = b.centerY()

        val xCandidates = mutableListOf(artboardW / 2f)
        val yCandidates = mutableListOf(artboardH / 2f)
        others.forEach { other ->
            if (other.id != moving.id && other.visible) {
                val ob = getBounds(other)
                xCandidates.add(ob.centerX())
                xCandidates.add(ob.left)
                xCandidates.add(ob.right)
                yCandidates.add(ob.centerY())
                yCandidates.add(ob.top)
                yCandidates.add(ob.bottom)
            }
        }

        var bestDx = 0f
        var bestDistX = threshold
        var snapLineX: Float? = null
        val movingXAnchors = listOf(cx, b.left, b.right)
        for (targetX in xCandidates) {
            for (anchorX in movingXAnchors) {
                val d = targetX - anchorX
                if (abs(d) < bestDistX) {
                    bestDistX = abs(d)
                    bestDx = d
                    snapLineX = targetX
                }
            }
        }

        var bestDy = 0f
        var bestDistY = threshold
        var snapLineY: Float? = null
        val movingYAnchors = listOf(cy, b.top, b.bottom)
        for (targetY in yCandidates) {
            for (anchorY in movingYAnchors) {
                val d = targetY - anchorY
                if (abs(d) < bestDistY) {
                    bestDistY = abs(d)
                    bestDy = d
                    snapLineY = targetY
                }
            }
        }

        val guides = mutableListOf<SmartGuideLine>()
        if (snapLineX != null) {
            guides.add(SmartGuideLine(vertical = true, position = snapLineX, start = 0f, end = artboardH))
        }
        if (snapLineY != null) {
            guides.add(SmartGuideLine(vertical = false, position = snapLineY, start = 0f, end = artboardW))
        }
        return SnapAdjustment(bestDx, bestDy, guides)
    }

    fun hitTestElement(point: Vec2, elements: List<VectorElement>, hitMargin: Float): VectorElement? {
        for (element in elements.asReversed()) {
            if (!element.visible || element.locked) continue
            val bounds = getBounds(element)
            val localPoint = if (element.rotationDeg != 0f && element.type != ShapeType.PATH) {
                toLocalPoint(point, Vec2(bounds.centerX(), bounds.centerY()), element.rotationDeg)
            } else {
                point
            }
            val expanded = RectF(bounds).apply { inset(-hitMargin, -hitMargin) }
            if (!expanded.contains(localPoint.x, localPoint.y)) continue

            if (element.type == ShapeType.LINE || element.type == ShapeType.DIMENSION || element.type == ShapeType.ARROW) {
                val dist = distanceToSegment(
                    localPoint,
                    Vec2(element.x, element.y),
                    Vec2(element.x + element.width, element.y + element.height)
                )
                val extra = if (element.type == ShapeType.ARROW) element.arrowHeadSize * 0.4f else 0f
                if (dist <= hitMargin + element.style.strokeWidth + extra) return element
            } else {
                return element
            }
        }
        return null
    }

    fun distanceToSegment(p: Vec2, a: Vec2, b: Vec2): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val lenSq = dx * dx + dy * dy
        if (lenSq == 0f) return hypot(p.x - a.x, p.y - a.y)
        val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
        val projX = a.x + t * dx
        val projY = a.y + t * dy
        return hypot(p.x - projX, p.y - projY)
    }

    fun translateElement(element: VectorElement, dx: Float, dy: Float): VectorElement {
        return if (element.type == ShapeType.PATH) {
            val movedNodes = element.nodes.map { node ->
                node.copy(
                    anchor = Vec2(node.anchor.x + dx, node.anchor.y + dy),
                    handleIn = node.handleIn?.let { Vec2(it.x + dx, it.y + dy) },
                    handleOut = node.handleOut?.let { Vec2(it.x + dx, it.y + dy) }
                )
            }
            val updated = element.copy(nodes = movedNodes)
            val b = getBounds(updated)
            updated.copy(x = b.left, y = b.top, width = b.width(), height = b.height())
        } else {
            element.copy(x = element.x + dx, y = element.y + dy)
        }
    }

    fun resizeElement(element: VectorElement, newBounds: RectF): VectorElement {
        val safeW = max(16f, newBounds.width())
        val safeH = max(16f, newBounds.height())
        return if (element.type == ShapeType.PATH && element.nodes.isNotEmpty()) {
            val oldBounds = getBounds(element)
            val oldW = max(1f, oldBounds.width())
            val oldH = max(1f, oldBounds.height())
            val sx = safeW / oldW
            val sy = safeH / oldH
            val scaledNodes = element.nodes.map { node ->
                fun scalePt(pt: Vec2) = Vec2(
                    newBounds.left + (pt.x - oldBounds.left) * sx,
                    newBounds.top + (pt.y - oldBounds.top) * sy
                )
                node.copy(
                    anchor = scalePt(node.anchor),
                    handleIn = node.handleIn?.let(::scalePt),
                    handleOut = node.handleOut?.let(::scalePt)
                )
            }
            element.copy(
                x = newBounds.left,
                y = newBounds.top,
                width = safeW,
                height = safeH,
                nodes = scaledNodes
            )
        } else if (element.type == ShapeType.TEXT) {
            val oldBounds = getBounds(element)
            val scale = (safeH / max(24f, oldBounds.height())).coerceIn(0.4f, 4f)
            element.copy(
                x = newBounds.left + 8f + element.textPaddingH,
                y = newBounds.top + (element.fontSize * scale) * 0.85f,
                fontSize = (element.fontSize * scale).coerceIn(14f, 240f)
            )
        } else {
            element.copy(
                x = newBounds.left,
                y = newBounds.top,
                width = safeW,
                height = safeH
            )
        }
    }

    fun insertNodeMidpoint(element: VectorElement, selectedNodeId: String?): VectorElement {
        if (element.type != ShapeType.PATH || element.nodes.size < 2) return element
        val nodes = element.nodes
        val idx = selectedNodeId?.let { id -> nodes.indexOfFirst { it.id == id } }?.takeIf { it >= 0 } ?: 0
        val segIndex = if (idx < nodes.lastIndex) idx else if (element.closed) nodes.lastIndex else idx - 1
        if (segIndex < 0) return element
        return insertNodeOnSegment(element, segIndex, 0.5f)
    }

    fun evalCubic(p0: Vec2, c1: Vec2, c2: Vec2, p3: Vec2, t: Float): Vec2 {
        val u = 1f - t
        val tt = t * t
        val uu = u * u
        val uuu = uu * u
        val ttt = tt * t
        return Vec2(
            uuu * p0.x + 3f * uu * t * c1.x + 3f * u * tt * c2.x + ttt * p3.x,
            uuu * p0.y + 3f * uu * t * c1.y + 3f * u * tt * c2.y + ttt * p3.y
        )
    }

    fun findClosestSegmentHit(element: VectorElement, point: Vec2, maxDist: Float): PathSegmentHit? {
        if (element.type != ShapeType.PATH || element.nodes.size < 2) return null
        val nodes = element.nodes
        val segCount = if (element.closed) nodes.size else nodes.size - 1
        var best: PathSegmentHit? = null
        val samples = 24

        for (segIdx in 0 until segCount) {
            val from = nodes[segIdx]
            val to = nodes[(segIdx + 1) % nodes.size]
            val c1 = from.handleOut ?: from.anchor
            val c2 = to.handleIn ?: to.anchor
            val isLine = from.handleOut == null && to.handleIn == null
            if (isLine) {
                val dx = to.anchor.x - from.anchor.x
                val dy = to.anchor.y - from.anchor.y
                val lenSq = dx * dx + dy * dy
                val t = if (lenSq <= 0.0001f) 0f else (((point.x - from.anchor.x) * dx + (point.y - from.anchor.y) * dy) / lenSq).coerceIn(0f, 1f)
                val proj = Vec2(from.anchor.x + t * dx, from.anchor.y + t * dy)
                val d = distance(point, proj)
                if (d <= maxDist && (best == null || d < best.distance)) {
                    best = PathSegmentHit(segIdx, t, proj, d)
                }
            } else {
                for (s in 0..samples) {
                    val t = s.toFloat() / samples
                    val pt = evalCubic(from.anchor, c1, c2, to.anchor, t)
                    val d = distance(point, pt)
                    if (d <= maxDist && (best == null || d < best.distance)) {
                        best = PathSegmentHit(segIdx, t, pt, d)
                    }
                }
            }
        }
        return best
    }

    fun insertNodeOnSegment(element: VectorElement, segIndex: Int, tRaw: Float): VectorElement {
        if (element.type != ShapeType.PATH || element.nodes.size < 2) return element
        val nodes = element.nodes.toMutableList()
        val segCount = if (element.closed) nodes.size else nodes.size - 1
        if (segIndex !in 0 until segCount) return element

        val t = tRaw.coerceIn(0.05f, 0.95f)
        val idxA = segIndex
        val idxB = (segIndex + 1) % nodes.size
        val a = nodes[idxA]
        val b = nodes[idxB]

        if (a.handleOut == null && b.handleIn == null) {
            val pt = Vec2(
                a.anchor.x + (b.anchor.x - a.anchor.x) * t,
                a.anchor.y + (b.anchor.y - a.anchor.y) * t
            )
            val inserted = BezierNode(anchor = pt, isSmooth = false, joinType = NodeJoinType.CORNER)
            val insertAt = if (idxB == 0) nodes.size else idxB
            nodes.add(insertAt, inserted)
            return element.copy(nodes = nodes)
        }

        // Exact De Casteljau cubic Bezier subdivision
        val p0 = a.anchor
        val p1 = a.handleOut ?: a.anchor
        val p2 = b.handleIn ?: b.anchor
        val p3 = b.anchor

        fun lerp(u: Vec2, v: Vec2) = Vec2(u.x + (v.x - u.x) * t, u.y + (v.y - u.y) * t)
        val p01 = lerp(p0, p1)
        val p12 = lerp(p1, p2)
        val p23 = lerp(p2, p3)
        val p012 = lerp(p01, p12)
        val p123 = lerp(p12, p23)
        val p0123 = lerp(p012, p123)

        nodes[idxA] = a.copy(handleOut = p01)
        nodes[idxB] = b.copy(handleIn = p23)
        val newNode = BezierNode(
            anchor = p0123,
            handleIn = p012,
            handleOut = p123,
            isSmooth = true,
            joinType = NodeJoinType.SMOOTH
        )
        val insertAt = if (idxB == 0) nodes.size else idxB
        nodes.add(insertAt, newNode)
        return element.copy(nodes = nodes)
    }

    fun constrainTo45Deg(anchor: Vec2, target: Vec2): Vec2 {
        val dx = target.x - anchor.x
        val dy = target.y - anchor.y
        val len = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        if (len < 0.001f) return target
        val rawDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
        val snappedDeg = (rawDeg / 45f).roundToInt() * 45f
        val rad = Math.toRadians(snappedDeg.toDouble())
        return Vec2(
            anchor.x + (len * cos(rad)).toFloat(),
            anchor.y + (len * sin(rad)).toFloat()
        )
    }

    fun formatHandleReadout(anchor: Vec2, handlePos: Vec2): String {
        val dx = handlePos.x - anchor.x
        val dy = handlePos.y - anchor.y
        val len = hypot(dx.toDouble(), dy.toDouble()).roundToInt()
        val deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).roundToInt()
        return "$deg° • $len px"
    }

    fun computeHandleMove(
        node: BezierNode,
        isOutHandle: Boolean,
        rawPos: Vec2,
        breakSymmetry: Boolean = false,
        constrain45Deg: Boolean = false,
        snapStep: Float? = null
    ): BezierNode {
        var pos = if (snapStep != null && snapStep > 0f) snapVec2(rawPos, snapStep, true) else rawPos
        if (constrain45Deg) {
            pos = constrainTo45Deg(node.anchor, pos)
        }
        val effectiveJoin = if (breakSymmetry) NodeJoinType.CORNER else node.joinType
        val otherExisting = if (isOutHandle) node.handleIn else node.handleOut
        val dx = pos.x - node.anchor.x
        val dy = pos.y - node.anchor.y
        val draggedLen = hypot(dx.toDouble(), dy.toDouble()).toFloat()

        val updatedOther = when (effectiveJoin) {
            NodeJoinType.CORNER -> otherExisting
            NodeJoinType.SYMMETRIC -> Vec2(node.anchor.x - dx, node.anchor.y - dy)
            NodeJoinType.SMOOTH, NodeJoinType.ASYMMETRIC -> {
                if (draggedLen < 0.01f) otherExisting
                else {
                    val ux = -dx / draggedLen
                    val uy = -dy / draggedLen
                    val otherLen = if (otherExisting != null) {
                        distance(node.anchor, otherExisting).coerceAtLeast(8f)
                    } else {
                        draggedLen
                    }
                    Vec2(node.anchor.x + ux * otherLen, node.anchor.y + uy * otherLen)
                }
            }
        }

        return if (isOutHandle) {
            node.copy(
                handleOut = pos,
                handleIn = updatedOther,
                joinType = effectiveJoin,
                isSmooth = effectiveJoin != NodeJoinType.CORNER
            )
        } else {
            node.copy(
                handleIn = pos,
                handleOut = updatedOther,
                joinType = effectiveJoin,
                isSmooth = effectiveJoin != NodeJoinType.CORNER
            )
        }
    }

    fun setNodeJoinType(node: BezierNode, targetType: NodeJoinType): BezierNode {
        if (targetType == NodeJoinType.CORNER) {
            return node.copy(joinType = NodeJoinType.CORNER, isSmooth = false)
        }
        val outVec = node.handleOut?.let { it - node.anchor }
        val inVec = node.handleIn?.let { it - node.anchor }
        val dirVec = when {
            outVec != null && hypot(outVec.x.toDouble(), outVec.y.toDouble()) > 1.0 -> outVec
            inVec != null && hypot(inVec.x.toDouble(), inVec.y.toDouble()) > 1.0 -> Vec2(-inVec.x, -inVec.y)
            else -> Vec2(45f, 0f)
        }
        val outLen = outVec?.let { hypot(it.x.toDouble(), it.y.toDouble()).toFloat() }?.takeIf { it > 1f } ?: 45f
        val inLen = inVec?.let { hypot(it.x.toDouble(), it.y.toDouble()).toFloat() }?.takeIf { it > 1f } ?: outLen
        val baseLen = hypot(dirVec.x.toDouble(), dirVec.y.toDouble()).toFloat().coerceAtLeast(1f)
        val ux = dirVec.x / baseLen
        val uy = dirVec.y / baseLen

        val finalOutLen = if (targetType == NodeJoinType.SYMMETRIC) max(outLen, inLen) else outLen
        val finalInLen = if (targetType == NodeJoinType.SYMMETRIC) finalOutLen else inLen

        return node.copy(
            handleOut = Vec2(node.anchor.x + ux * finalOutLen, node.anchor.y + uy * finalOutLen),
            handleIn = Vec2(node.anchor.x - ux * finalInLen, node.anchor.y - uy * finalInLen),
            isSmooth = true,
            joinType = targetType
        )
    }

    private fun withPurePathBounds(el: VectorElement): VectorElement {
        if (el.nodes.isEmpty()) return el
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        el.nodes.forEach { n ->
            listOfNotNull(n.anchor, n.handleIn, n.handleOut).forEach { pt ->
                minX = min(minX, pt.x)
                minY = min(minY, pt.y)
                maxX = max(maxX, pt.x)
                maxY = max(maxY, pt.y)
            }
        }
        return el.copy(
            x = minX,
            y = minY,
            width = max(4f, maxX - minX),
            height = max(4f, maxY - minY)
        )
    }

    fun splitPathAtNode(element: VectorElement, nodeId: String): List<VectorElement> {
        if (element.type != ShapeType.PATH || element.nodes.size < 2) return listOf(element)
        val idx = element.nodes.indexOfFirst { it.id == nodeId }
        if (idx !in element.nodes.indices) return listOf(element)

        if (element.closed) {
            val reordered = (element.nodes.drop(idx) + element.nodes.take(idx)).toMutableList()
            val startSplit = reordered.first().copy(handleIn = null, joinType = NodeJoinType.CORNER, isSmooth = false)
            val endSplit = reordered.first().copy(
                id = UUID.randomUUID().toString(),
                handleOut = null,
                joinType = NodeJoinType.CORNER,
                isSmooth = false
            )
            reordered[0] = startSplit
            reordered.add(endSplit)
            val openEl = element.copy(
                nodes = reordered,
                closed = false,
                style = element.style.copy(
                    fillMode = FillMode.NONE,
                    strokeColor = element.style.strokeColor ?: element.style.fillColor,
                    strokeWidth = max(4f, element.style.strokeWidth)
                )
            )
            return listOf(withPurePathBounds(openEl))
        }

        if (idx == 0 || idx == element.nodes.lastIndex) return listOf(element)
        val leftNodes = element.nodes.take(idx + 1).toMutableList()
        leftNodes[leftNodes.lastIndex] = leftNodes.last().copy(handleOut = null, joinType = NodeJoinType.CORNER, isSmooth = false)
        val rightNodes = element.nodes.drop(idx).toMutableList()
        rightNodes[0] = rightNodes.first().copy(id = UUID.randomUUID().toString(), handleIn = null, joinType = NodeJoinType.CORNER, isSmooth = false)

        val elA = withPurePathBounds(element.copy(nodes = leftNodes, closed = false))
        val elB = withPurePathBounds(
            element.copy(
                id = UUID.randomUUID().toString(),
                name = "${element.name} Split",
                nodes = rightNodes,
                closed = false
            )
        )
        return listOf(elA, elB)
    }

    fun erasePathSegment(element: VectorElement, segIndex: Int): List<VectorElement> {
        if (element.type != ShapeType.PATH || element.nodes.size < 2) return listOf(element)
        val nodes = element.nodes
        val openStyle = element.style.copy(
            fillMode = FillMode.NONE,
            strokeColor = element.style.strokeColor ?: element.style.fillColor,
            strokeWidth = max(4f, element.style.strokeWidth)
        )

        if (element.closed) {
            if (segIndex !in nodes.indices) return listOf(element)
            val startIdx = (segIndex + 1) % nodes.size
            val reordered = (nodes.drop(startIdx) + nodes.take(startIdx)).toMutableList()
            reordered[0] = reordered.first().copy(handleIn = null, joinType = NodeJoinType.CORNER, isSmooth = false)
            reordered[reordered.lastIndex] = reordered.last().copy(handleOut = null, joinType = NodeJoinType.CORNER, isSmooth = false)
            if (reordered.size < 2) return emptyList()
            return listOf(withPurePathBounds(element.copy(nodes = reordered, closed = false, style = openStyle)))
        }

        if (segIndex !in 0 until nodes.lastIndex) return listOf(element)
        val result = mutableListOf<VectorElement>()
        val left = nodes.take(segIndex + 1).toMutableList()
        if (left.size >= 2) {
            left[left.lastIndex] = left.last().copy(handleOut = null)
            result.add(withPurePathBounds(element.copy(nodes = left, closed = false, style = openStyle)))
        }
        val right = nodes.drop(segIndex + 1).toMutableList()
        if (right.size >= 2) {
            right[0] = right.first().copy(handleIn = null)
            result.add(
                withPurePathBounds(
                    element.copy(
                        id = if (result.isEmpty()) element.id else UUID.randomUUID().toString(),
                        name = if (result.isEmpty()) element.name else "${element.name} Part",
                        nodes = right,
                        closed = false,
                        style = openStyle
                    )
                )
            )
        }
        return result
    }

    fun joinOpenEndpoints(
        primary: VectorElement,
        secondary: VectorElement? = null,
        selectedNodeIds: Set<String> = emptySet()
    ): VectorElement? {
        if (primary.type != ShapeType.PATH) return null
        if (secondary == null || secondary.id == primary.id) {
            if (primary.closed || primary.nodes.size < 2) return null
            return withPurePathBounds(primary.copy(closed = true))
        }
        if (secondary.type != ShapeType.PATH || primary.closed || secondary.closed) return null
        if (primary.nodes.isEmpty() || secondary.nodes.isEmpty()) return null

        val pStart = primary.nodes.first().anchor
        val pEnd = primary.nodes.last().anchor
        val sStart = secondary.nodes.first().anchor
        val sEnd = secondary.nodes.last().anchor

        val dEndStart = distance(pEnd, sStart)
        val dEndEnd = distance(pEnd, sEnd)
        val dStartStart = distance(pStart, sStart)
        val dStartEnd = distance(pStart, sEnd)

        val mergedNodes = when (minOf(dEndStart, dEndEnd, dStartStart, dStartEnd)) {
            dEndStart -> primary.nodes + secondary.nodes
            dEndEnd -> primary.nodes + reverseNodes(secondary.nodes)
            dStartStart -> reverseNodes(primary.nodes) + secondary.nodes
            else -> secondary.nodes + primary.nodes
        }
        return withPurePathBounds(primary.copy(nodes = mergedNodes, closed = false))
    }

    private fun reverseNodes(nodes: List<BezierNode>): List<BezierNode> {
        return nodes.asReversed().map { n ->
            n.copy(handleIn = n.handleOut, handleOut = n.handleIn)
        }
    }

    fun smoothPathNearPoint(element: VectorElement, docPt: Vec2, radius: Float): VectorElement {
        if (element.type != ShapeType.PATH || element.nodes.size < 3) return element
        val fitted = fitCatmullRomHandles(element.nodes.map { it.anchor }, element.closed, tension = 0.22f)
        val updated = element.nodes.mapIndexed { idx, oldNode ->
            if (distance(oldNode.anchor, docPt) <= radius) {
                val prev = element.nodes[(idx - 1 + element.nodes.size) % element.nodes.size]
                val next = element.nodes[(idx + 1) % element.nodes.size]
                val avgAnchor = if (!element.closed && (idx == 0 || idx == element.nodes.lastIndex)) {
                    oldNode.anchor
                } else {
                    Vec2(
                        oldNode.anchor.x * 0.72f + ((prev.anchor.x + next.anchor.x) / 2f) * 0.28f,
                        oldNode.anchor.y * 0.72f + ((prev.anchor.y + next.anchor.y) / 2f) * 0.28f
                    )
                }
                oldNode.copy(
                    anchor = avgAnchor,
                    handleIn = fitted[idx].handleIn,
                    handleOut = fitted[idx].handleOut,
                    isSmooth = true,
                    joinType = NodeJoinType.SMOOTH
                )
            } else oldNode
        }
        return withPurePathBounds(element.copy(nodes = updated))
    }

    fun convertToEditablePath(element: VectorElement): VectorElement {
        if (element.type == ShapeType.PATH) return element
        val path = buildPath(element)
        val sampled = samplePathToNodes(path, stepPx = 18f, simplifyTolerance = 2.0f)
        val bounds = getBounds(element)
        return element.copy(
            type = ShapeType.PATH,
            x = bounds.left,
            y = bounds.top,
            width = bounds.width(),
            height = bounds.height(),
            rotationDeg = 0f,
            nodes = sampled,
            closed = element.type != ShapeType.LINE && element.type != ShapeType.DIMENSION && element.type != ShapeType.ARROW
        )
    }

    fun performBooleanOp(
        primary: VectorElement,
        secondary: VectorElement,
        op: BooleanOp
    ): VectorElement? {
        val pathA = buildPath(primary)
        val pathB = buildPath(secondary)
        val androidOp = when (op) {
            BooleanOp.UNION -> Path.Op.UNION
            BooleanOp.SUBTRACT -> Path.Op.DIFFERENCE
            BooleanOp.INTERSECT -> Path.Op.INTERSECT
            BooleanOp.EXCLUDE -> Path.Op.XOR
        }
        val result = Path(pathA)
        val success = result.op(pathB, androidOp)
        if (!success || result.isEmpty) return null

        val nodes = samplePathToNodes(result, stepPx = 14f, simplifyTolerance = 1.8f)
        if (nodes.size < 2) return null
        val bounds = RectF()
        result.computeBounds(bounds, true)

        return VectorElement(
            name = "${op.label} Shape",
            type = ShapeType.PATH,
            x = bounds.left,
            y = bounds.top,
            width = bounds.width(),
            height = bounds.height(),
            nodes = nodes,
            closed = true,
            style = primary.style
        )
    }

    fun simplifyAndSmoothStroke(rawPoints: List<Vec2>, tolerance: Float = 8f): List<BezierNode> {
        if (rawPoints.isEmpty()) return emptyList()
        if (rawPoints.size == 1) return listOf(BezierNode(anchor = rawPoints.first()))

        val simplified = rdpSimplify(rawPoints, tolerance)
        return fitCatmullRomHandles(simplified, closed = false, tension = 0.22f)
    }

    private fun samplePathToNodes(path: Path, stepPx: Float, simplifyTolerance: Float): List<BezierNode> {
        val measure = PathMeasure(path, false)
        val pts = mutableListOf<Vec2>()
        val length = measure.length
        if (length <= 1f) return emptyList()

        val pos = FloatArray(2)
        var d = 0f
        while (d < length) {
            measure.getPosTan(d, pos, null)
            pts.add(Vec2(pos[0], pos[1]))
            d += stepPx
        }
        measure.getPosTan(length, pos, null)
        pts.add(Vec2(pos[0], pos[1]))

        val simplified = rdpSimplify(pts, simplifyTolerance)
        return fitCatmullRomHandles(simplified, closed = true, tension = 0.16f)
    }

    fun fitCatmullRomHandles(
        points: List<Vec2>,
        closed: Boolean,
        tension: Float = 0.2f
    ): List<BezierNode> {
        if (points.size < 2) return points.map { BezierNode(anchor = it) }
        return points.mapIndexed { i, curr ->
            val prev = when {
                i > 0 -> points[i - 1]
                closed -> points.last()
                else -> curr
            }
            val next = when {
                i < points.lastIndex -> points[i + 1]
                closed -> points.first()
                else -> curr
            }
            val tangentX = (next.x - prev.x) * tension
            val tangentY = (next.y - prev.y) * tension
            val handleIn = if (i == 0 && !closed) null else Vec2(curr.x - tangentX, curr.y - tangentY)
            val handleOut = if (i == points.lastIndex && !closed) null else Vec2(curr.x + tangentX, curr.y + tangentY)
            BezierNode(
                id = UUID.randomUUID().toString(),
                anchor = curr,
                handleIn = handleIn,
                handleOut = handleOut,
                isSmooth = true
            )
        }
    }

    fun rdpSimplify(points: List<Vec2>, epsilon: Float): List<Vec2> {
        if (points.size < 3) return points
        var maxDist = 0f
        var index = 0
        val start = points.first()
        val end = points.last()
        for (i in 1 until points.lastIndex) {
            val d = distanceToSegment(points[i], start, end)
            if (d > maxDist) {
                maxDist = d
                index = i
            }
        }
        return if (maxDist > epsilon) {
            val left = rdpSimplify(points.subList(0, index + 1), epsilon)
            val right = rdpSimplify(points.subList(index, points.size), epsilon)
            left.dropLast(1) + right
        } else {
            listOf(start, end)
        }
    }

    fun traceBitmapToVectors(
        bitmap: Bitmap,
        artboardW: Float,
        artboardH: Float
    ): List<VectorElement> {
        val cols = 12
        val rows = 12
        val scaled = Bitmap.createScaledBitmap(bitmap, cols, rows, true)
        val cellW = (artboardW * 0.72f) / cols
        val cellH = (artboardH * 0.72f) / rows
        val originX = (artboardW - cols * cellW) / 2f
        val originY = (artboardH - rows * cellH) / 2f

        val visited = Array(rows) { BooleanArray(cols) }
        val result = mutableListOf<VectorElement>()

        fun quantizeColor(pixel: Int): Long {
            val r = ((android.graphics.Color.red(pixel) / 48) * 48).coerceIn(0, 255)
            val g = ((android.graphics.Color.green(pixel) / 48) * 48).coerceIn(0, 255)
            val b = ((android.graphics.Color.blue(pixel) / 48) * 48).coerceIn(0, 255)
            return (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
        }

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (visited[r][c]) continue
                val pixel = scaled.getPixel(c, r)
                if (android.graphics.Color.alpha(pixel) < 60) {
                    visited[r][c] = true
                    continue
                }
                val color = quantizeColor(pixel)
                val red = (color shr 16) and 0xFF
                val green = (color shr 8) and 0xFF
                val blue = color and 0xFF
                if (red > 235 && green > 235 && blue > 235) {
                    visited[r][c] = true
                    continue
                }

                var endC = c
                while (endC + 1 < cols && !visited[r][endC + 1] && quantizeColor(scaled.getPixel(endC + 1, r)) == color) {
                    endC++
                }
                var endR = r
                outer@ while (endR + 1 < rows) {
                    for (cc in c..endC) {
                        if (visited[endR + 1][cc] || quantizeColor(scaled.getPixel(cc, endR + 1)) != color) {
                            break@outer
                        }
                    }
                    endR++
                }

                for (rr in r..endR) {
                    for (cc in c..endC) {
                        visited[rr][cc] = true
                    }
                }

                result.add(
                    VectorElement(
                        name = "Traced Block ${result.size + 1}",
                        type = ShapeType.RECTANGLE,
                        x = originX + c * cellW,
                        y = originY + r * cellH,
                        width = (endC - c + 1) * cellW + 1f,
                        height = (endR - r + 1) * cellH + 1f,
                        style = VectorStyle(
                            fillMode = FillMode.SOLID,
                            fillColor = color,
                            strokeColor = null,
                            strokeWidth = 0f,
                            cornerRadius = min(cellW, cellH) * 0.22f
                        )
                    )
                )
            }
        }
        return result.take(80)
    }

    fun angleBetween(center: Vec2, point: Vec2): Float {
        return Math.toDegrees(atan2((point.y - center.y).toDouble(), (point.x - center.x).toDouble())).toFloat()
    }

    fun formatDimensionLabel(element: VectorElement): String {
        val len = hypot(element.width.toDouble(), element.height.toDouble())
        return "${len.roundToInt()} px"
    }

    fun snapValue(value: Float, step: Float, enabled: Boolean): Float {
        if (!enabled || step <= 0f) return value
        return (value / step).roundToInt() * step
    }

    fun snapVec2(v: Vec2, step: Float, enabled: Boolean): Vec2 {
        return Vec2(snapValue(v.x, step, enabled), snapValue(v.y, step, enabled))
    }

    fun distance(a: Vec2, b: Vec2): Float = sqrt((a.x - b.x) * (a.x - b.x) + (a.y - b.y) * (a.y - b.y))
}
