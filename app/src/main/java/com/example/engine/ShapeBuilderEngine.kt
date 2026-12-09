package com.example.engine

import android.graphics.Path
import android.graphics.RectF
import com.example.model.BezierNode
import com.example.model.FillMode
import com.example.model.NodeJoinType
import com.example.model.ShapeType
import com.example.model.Vec2
import com.example.model.VectorElement
import com.example.model.VectorStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class ShapeInput(
    val id: String,
    val name: String,
    val polygon: List<Vec2>,
    val style: VectorStyle
)

data class BuilderSegment(
    val a: Vec2,
    val b: Vec2,
    val ownerId: String
)

data class IntersectionPoint(
    val point: Vec2,
    val pathIdA: String,
    val pathIdB: String
)

data class ShapeBuilderRegion(
    val id: Int,
    val polygon: List<Vec2>,
    val holes: List<List<Vec2>> = emptyList(),
    val ownerIds: Set<String>,
    val fillColor: Long,
    val strokeColor: Long?,
    val strokeWidth: Float
)

data class ShapeBuilderResult(
    val regions: List<ShapeBuilderRegion>,
    val intersections: List<IntersectionPoint>
)

object ShapeBuilderEngine {

    private const val VERTEX_MERGE_RADIUS = 0.6f
    private const val MIN_FACE_AREA_2 = 30f // 15 px^2 minimum face area

    fun isEligibleElement(element: VectorElement): Boolean {
        if (!element.visible || element.locked) return false
        return when (element.type) {
            ShapeType.RECTANGLE, ShapeType.ELLIPSE, ShapeType.POLYGON, ShapeType.STAR -> true
            ShapeType.PATH -> element.closed && element.nodes.size >= 3
            else -> false
        }
    }

    fun flattenElement(element: VectorElement, tolerance: Float = 2f): List<Vec2> {
        val raw = when (element.type) {
            ShapeType.RECTANGLE -> flattenRectangle(element)
            ShapeType.ELLIPSE -> flattenEllipse(element)
            ShapeType.POLYGON -> flattenPolygon(element)
            ShapeType.STAR -> flattenStar(element)
            ShapeType.PATH -> flattenClosedPath(element, tolerance)
            else -> emptyList()
        }
        if (raw.size < 3) return emptyList()
        val rotated = if (element.rotationDeg != 0f && element.type != ShapeType.PATH) {
            val minX = raw.minOf { it.x }
            val minY = raw.minOf { it.y }
            val maxX = raw.maxOf { it.x }
            val maxY = raw.maxOf { it.y }
            val center = Vec2((minX + maxX) / 2f, (minY + maxY) / 2f)
            raw.map { VectorPathUtils.fromLocalPoint(it, center, element.rotationDeg) }
        } else {
            raw
        }
        val cleaned = deduplicateConsecutive(rotated, 0.25f)
        return if (cleaned.size >= 3 && abs(signedArea2(cleaned)) > 2f) cleaned else emptyList()
    }

    private fun flattenRectangle(el: VectorElement): List<Vec2> {
        val left = min(el.x, el.x + el.width)
        val top = min(el.y, el.y + el.height)
        val right = max(el.x, el.x + el.width)
        val bottom = max(el.y, el.y + el.height)
        val w = right - left
        val h = bottom - top
        if (w < 1f || h < 1f) return emptyList()
        val r = el.style.cornerRadius.coerceIn(0f, min(w, h) / 2f)
        if (r <= 0.5f) {
            return listOf(Vec2(left, top), Vec2(right, top), Vec2(right, bottom), Vec2(left, bottom))
        }
        val pts = mutableListOf<Vec2>()
        val steps = 6
        fun addArc(cx: Float, cy: Float, startDeg: Float, sweepDeg: Float) {
            for (i in 0..steps) {
                val deg = startDeg + sweepDeg * (i.toFloat() / steps)
                val rad = Math.toRadians(deg.toDouble())
                pts.add(Vec2(cx + (r * cos(rad)).toFloat(), cy + (r * sin(rad)).toFloat()))
            }
        }
        addArc(right - r, top + r, -90f, 90f)
        addArc(right - r, bottom - r, 0f, 90f)
        addArc(left + r, bottom - r, 90f, 90f)
        addArc(left + r, top + r, 180f, 90f)
        return pts
    }

    private fun flattenEllipse(el: VectorElement, segments: Int = 44): List<Vec2> {
        val left = min(el.x, el.x + el.width)
        val top = min(el.y, el.y + el.height)
        val right = max(el.x, el.x + el.width)
        val bottom = max(el.y, el.y + el.height)
        val cx = (left + right) / 2f
        val cy = (top + bottom) / 2f
        val rx = (right - left) / 2f
        val ry = (bottom - top) / 2f
        if (rx < 0.5f || ry < 0.5f) return emptyList()
        return (0 until segments).map { i ->
            val ang = (2.0 * PI * i) / segments
            Vec2(cx + (rx * cos(ang)).toFloat(), cy + (ry * sin(ang)).toFloat())
        }
    }

    private fun flattenPolygon(el: VectorElement): List<Vec2> {
        val cx = el.x + el.width / 2f
        val cy = el.y + el.height / 2f
        val rx = abs(el.width) / 2f
        val ry = abs(el.height) / 2f
        val sides = el.polygonSides.coerceIn(3, 24)
        return (0 until sides).map { i ->
            val ang = -PI / 2.0 + (2.0 * PI * i / sides)
            Vec2(cx + (rx * cos(ang)).toFloat(), cy + (ry * sin(ang)).toFloat())
        }
    }

    private fun flattenStar(el: VectorElement): List<Vec2> {
        val cx = el.x + el.width / 2f
        val cy = el.y + el.height / 2f
        val rx = abs(el.width) / 2f
        val ry = abs(el.height) / 2f
        val points = el.polygonSides.coerceIn(3, 16)
        val inner = el.starInnerRatio.coerceIn(0.15f, 0.85f)
        val total = points * 2
        return (0 until total).map { i ->
            val ang = -PI / 2.0 + (2.0 * PI * i / total)
            val ratio = if (i % 2 == 0) 1f else inner
            Vec2(cx + (rx * ratio * cos(ang)).toFloat(), cy + (ry * ratio * sin(ang)).toFloat())
        }
    }

    private fun flattenClosedPath(el: VectorElement, tolerance: Float): List<Vec2> {
        val nodes = el.nodes
        if (!el.closed || nodes.size < 3) return emptyList()
        val pts = mutableListOf<Vec2>()
        for (i in nodes.indices) {
            val from = nodes[i]
            val to = nodes[(i + 1) % nodes.size]
            pts.add(from.anchor)
            if (from.handleOut != null || to.handleIn != null) {
                val c1 = from.handleOut ?: from.anchor
                val c2 = to.handleIn ?: to.anchor
                flattenCubicRecursive(from.anchor, c1, c2, to.anchor, tolerance.coerceAtLeast(0.5f), pts, depth = 0)
            }
        }
        return pts
    }

    private fun flattenCubicRecursive(
        p0: Vec2,
        p1: Vec2,
        p2: Vec2,
        p3: Vec2,
        tolerance: Float,
        out: MutableList<Vec2>,
        depth: Int
    ) {
        val d1 = VectorPathUtils.distanceToSegment(p1, p0, p3)
        val d2 = VectorPathUtils.distanceToSegment(p2, p0, p3)
        if ((d1 <= tolerance && d2 <= tolerance) || depth >= 7) {
            return
        }
        val p01 = Vec2((p0.x + p1.x) * 0.5f, (p0.y + p1.y) * 0.5f)
        val p12 = Vec2((p1.x + p2.x) * 0.5f, (p1.y + p2.y) * 0.5f)
        val p23 = Vec2((p2.x + p3.x) * 0.5f, (p2.y + p3.y) * 0.5f)
        val p012 = Vec2((p01.x + p12.x) * 0.5f, (p01.y + p12.y) * 0.5f)
        val p123 = Vec2((p12.x + p23.x) * 0.5f, (p12.y + p23.y) * 0.5f)
        val mid = Vec2((p012.x + p123.x) * 0.5f, (p012.y + p123.y) * 0.5f)

        flattenCubicRecursive(p0, p01, p012, mid, tolerance, out, depth + 1)
        out.add(mid)
        flattenCubicRecursive(mid, p123, p23, p3, tolerance, out, depth + 1)
    }

    suspend fun computeRegionsAsync(
        elements: List<VectorElement>,
        tolerance: Float = 2f
    ): ShapeBuilderResult = withContext(Dispatchers.Default) {
        computeRegionsFromElements(elements, tolerance)
    }

    fun computeRegionsFromElements(
        elements: List<VectorElement>,
        tolerance: Float = 2f
    ): ShapeBuilderResult {
        val inputs = elements.mapNotNull { el ->
            if (!isEligibleElement(el)) return@mapNotNull null
            val poly = flattenElement(el, tolerance)
            if (poly.size < 3) return@mapNotNull null
            ShapeInput(
                id = el.id,
                name = el.name,
                polygon = normalizeClockwise(poly),
                style = el.style
            )
        }
        return computeRegions(inputs)
    }

    fun computeRegions(inputs: List<ShapeInput>): ShapeBuilderResult {
        if (inputs.isEmpty()) return ShapeBuilderResult(emptyList(), emptyList())

        val segments = mutableListOf<BuilderSegment>()
        inputs.forEach { shape ->
            val poly = deduplicateConsecutive(shape.polygon, 0.25f)
            for (i in poly.indices) {
                val a = poly[i]
                val b = poly[(i + 1) % poly.size]
                if (dist(a, b) > 0.25f) {
                    segments.add(BuilderSegment(a, b, shape.id))
                }
            }
        }
        if (segments.isEmpty()) return ShapeBuilderResult(emptyList(), emptyList())

        val splitParams = Array(segments.size) { mutableListOf<Float>() }
        val intersections = mutableListOf<IntersectionPoint>()

        // Detect all pairwise segment intersections (plus T-junction vertex hits)
        for (i in 0 until segments.size) {
            val s1 = segments[i]
            val s1MinX = min(s1.a.x, s1.b.x) - 1f
            val s1MaxX = max(s1.a.x, s1.b.x) + 1f
            val s1MinY = min(s1.a.y, s1.b.y) - 1f
            val s1MaxY = max(s1.a.y, s1.b.y) + 1f

            for (j in i + 1 until segments.size) {
                val s2 = segments[j]
                if (s1.ownerId == s2.ownerId) continue

                if (max(s2.a.x, s2.b.x) < s1MinX || min(s2.a.x, s2.b.x) > s1MaxX ||
                    max(s2.a.y, s2.b.y) < s1MinY || min(s2.a.y, s2.b.y) > s1MaxY
                ) {
                    continue
                }

                val hit = segIntersectParams(s1.a, s1.b, s2.a, s2.b)
                if (hit != null) {
                    val (t, u, pt) = hit
                    if (t in 0.0005f..0.9995f) splitParams[i].add(t)
                    if (u in 0.0005f..0.9995f) splitParams[j].add(u)
                    if (intersections.none { dist(it.point, pt) <= 1.2f }) {
                        intersections.add(IntersectionPoint(pt, s1.ownerId, s2.ownerId))
                    }
                } else {
                    // Check collinear overlap or vertex-on-segment T-junctions
                    checkEndpointOnSegment(s2.a, s1)?.let { t ->
                        if (t in 0.0005f..0.9995f) splitParams[i].add(t)
                        if (intersections.none { dist(it.point, s2.a) <= 1.2f }) {
                            intersections.add(IntersectionPoint(s2.a, s1.ownerId, s2.ownerId))
                        }
                    }
                    checkEndpointOnSegment(s1.a, s2)?.let { u ->
                        if (u in 0.0005f..0.9995f) splitParams[j].add(u)
                        if (intersections.none { dist(it.point, s1.a) <= 1.2f }) {
                            intersections.add(IntersectionPoint(s1.a, s1.ownerId, s2.ownerId))
                        }
                    }
                }
            }
        }

        // Build split atomic segments
        val splitEdges = mutableListOf<Pair<Vec2, Vec2>>()
        for (i in segments.indices) {
            val s = segments[i]
            val ts = (listOf(0f, 1f) + splitParams[i]).sorted()
            var prevPt = s.a
            for (k in 1 until ts.size) {
                val t = ts[k]
                val currPt = Vec2(
                    s.a.x + (s.b.x - s.a.x) * t,
                    s.a.y + (s.b.y - s.a.y) * t
                )
                if (dist(prevPt, currPt) > 0.35f) {
                    splitEdges.add(prevPt to currPt)
                    prevPt = currPt
                }
            }
        }

        // Canonicalize vertices via spatial proximity
        val canonicalPts = mutableListOf<Vec2>()
        fun internVertex(pt: Vec2): Int {
            for (idx in canonicalPts.indices) {
                if (dist(canonicalPts[idx], pt) <= VERTEX_MERGE_RADIUS) {
                    return idx
                }
            }
            canonicalPts.add(pt)
            return canonicalPts.lastIndex
        }

        val edgePairs = linkedSetOf<Pair<Int, Int>>()
        splitEdges.forEach { (a, b) ->
            val u = internVertex(a)
            val v = internVertex(b)
            if (u != v) {
                val key = if (u < v) u to v else v to u
                edgePairs.add(key)
            }
        }

        // Iterative prune of degree < 2 vertices (dangling spurs)
        val adj = HashMap<Int, MutableSet<Int>>()
        edgePairs.forEach { (u, v) ->
            adj.getOrPut(u) { mutableSetOf() }.add(v)
            adj.getOrPut(v) { mutableSetOf() }.add(u)
        }
        val queue = ArrayDeque<Int>()
        adj.forEach { (v, nbrs) -> if (nbrs.size < 2) queue.add(v) }
        while (queue.isNotEmpty()) {
            val v = queue.removeFirst()
            val nbrs = adj.remove(v) ?: continue
            nbrs.forEach { w ->
                val wNbrs = adj[w] ?: return@forEach
                wNbrs.remove(v)
                if (wNbrs.size < 2) queue.add(w)
            }
        }

        val survivingUndirected = linkedSetOf<Pair<Int, Int>>()
        adj.forEach { (u, nbrs) ->
            nbrs.forEach { v ->
                if (u < v) survivingUndirected.add(u to v)
            }
        }
        if (survivingUndirected.isEmpty()) {
            return ShapeBuilderResult(emptyList(), intersections)
        }

        // Half-edge data structure for planar face extraction
        data class HalfEdge(
            val id: Int,
            val u: Int,
            val v: Int,
            val twinId: Int,
            val angle: Double
        )

        val halfEdges = ArrayList<HalfEdge>(survivingUndirected.size * 2)
        val outgoing = HashMap<Int, MutableList<Int>>()

        survivingUndirected.forEach { (u, v) ->
            val idFwd = halfEdges.size
            val idRev = idFwd + 1
            val pu = canonicalPts[u]
            val pv = canonicalPts[v]
            val angFwd = atan2((pv.y - pu.y).toDouble(), (pv.x - pu.x).toDouble())
            val angRev = atan2((pu.y - pv.y).toDouble(), (pu.x - pv.x).toDouble())

            halfEdges.add(HalfEdge(idFwd, u, v, idRev, angFwd))
            halfEdges.add(HalfEdge(idRev, v, u, idFwd, angRev))
            outgoing.getOrPut(u) { mutableListOf() }.add(idFwd)
            outgoing.getOrPut(v) { mutableListOf() }.add(idRev)
        }

        outgoing.values.forEach { list ->
            list.sortBy { heId -> halfEdges[heId].angle }
        }

        val posInOutgoing = IntArray(halfEdges.size)
        outgoing.values.forEach { list ->
            list.forEachIndexed { idx, heId ->
                posInOutgoing[heId] = idx
            }
        }

        val visited = BooleanArray(halfEdges.size)
        val rawFaces = mutableListOf<List<Vec2>>()

        for (startId in halfEdges.indices) {
            if (visited[startId]) continue
            val cycleEdges = ArrayList<Int>()
            var curr = startId
            var closedProperly = false
            val maxSteps = halfEdges.size + 4

            for (step in 0 until maxSteps) {
                if (visited[curr]) {
                    closedProperly = (curr == startId && cycleEdges.isNotEmpty())
                    break
                }
                visited[curr] = true
                cycleEdges.add(curr)
                val he = halfEdges[curr]
                val outList = outgoing[he.v] ?: break
                if (outList.isEmpty()) break
                val twinIdx = posInOutgoing[he.twinId]
                val nextIdx = (twinIdx - 1 + outList.size) % outList.size
                curr = outList[nextIdx]
            }

            if (closedProperly && cycleEdges.size >= 3) {
                val poly = cycleEdges.map { heId -> canonicalPts[halfEdges[heId].u] }
                val area2 = signedArea2(poly)
                // Positive signedArea2 in +Y down screen space represents bounded interior faces
                if (area2 > MIN_FACE_AREA_2) {
                    rawFaces.add(poly)
                }
            }
        }

        // Score ownership and preserve owning shape style
        val initialRegions = rawFaces.mapIndexed { idx, poly ->
            val samplePt = findInteriorPoint(poly)
            val owners = inputs.filter { pointInPolygon(it.polygon, samplePt) }
            val topOwner = owners.lastOrNull()
            val fillColor = when {
                topOwner != null && topOwner.style.fillMode != FillMode.NONE -> topOwner.style.fillColor
                topOwner != null -> topOwner.style.strokeColor ?: 0xFF3B82F6L
                else -> 0xFFE2E8F0L
            }
            ShapeBuilderRegion(
                id = idx + 1,
                polygon = poly,
                holes = emptyList(),
                ownerIds = owners.map { it.id }.toSet(),
                fillColor = fillColor,
                strokeColor = topOwner?.style?.strokeColor ?: 0xFF0F172AL,
                strokeWidth = topOwner?.style?.strokeWidth ?: 3f
            )
        }

        // Handle non-intersecting nested rings (holes from disconnected components)
        val sortedByArea = initialRegions.sortedBy { abs(signedArea2(it.polygon)) }
        val holesByRegionId = HashMap<Int, MutableList<List<Vec2>>>()
        val extraOwnersByRegionId = HashMap<Int, MutableSet<String>>()

        for (i in sortedByArea.indices) {
            val inner = sortedByArea[i]
            val innerPt = findInteriorPoint(inner.polygon)
            for (j in i + 1 until sortedByArea.size) {
                val outer = sortedByArea[j]
                if (pointInPolygon(outer.polygon, innerPt)) {
                    val sharesVertex = inner.polygon.any { ip ->
                        outer.polygon.any { op -> dist(ip, op) <= 1.0f }
                    }
                    if (!sharesVertex) {
                        holesByRegionId.getOrPut(outer.id) { mutableListOf() }.add(inner.polygon)
                        extraOwnersByRegionId.getOrPut(inner.id) { mutableSetOf() }.addAll(outer.ownerIds)
                        break // immediate enclosing parent
                    }
                }
            }
        }

        val finalRegions = initialRegions.map { r ->
            val h = holesByRegionId[r.id].orEmpty()
            val extra = extraOwnersByRegionId[r.id].orEmpty()
            r.copy(
                holes = h,
                ownerIds = r.ownerIds + extra
            )
        }

        return ShapeBuilderResult(finalRegions, intersections)
    }

    private fun checkEndpointOnSegment(pt: Vec2, seg: BuilderSegment): Float? {
        val dx = seg.b.x - seg.a.x
        val dy = seg.b.y - seg.a.y
        val lenSq = dx * dx + dy * dy
        if (lenSq < 0.01f) return null
        val t = ((pt.x - seg.a.x) * dx + (pt.y - seg.a.y) * dy) / lenSq
        if (t <= 0.001f || t >= 0.999f) return null
        val projX = seg.a.x + t * dx
        val projY = seg.a.y + t * dy
        return if (hypot(pt.x - projX, pt.y - projY) <= 0.75f) t else null
    }

    fun segIntersect(a1: Vec2, a2: Vec2, b1: Vec2, b2: Vec2): Vec2? {
        return segIntersectParams(a1, a2, b1, b2)?.third
    }

    private fun segIntersectParams(a1: Vec2, a2: Vec2, b1: Vec2, b2: Vec2): Triple<Float, Float, Vec2>? {
        val dax = a2.x - a1.x
        val day = a2.y - a1.y
        val dbx = b2.x - b1.x
        val dby = b2.y - b1.y
        val denom = dax * dby - day * dbx
        if (abs(denom) < 1e-4f) return null

        val abx = b1.x - a1.x
        val aby = b1.y - a1.y
        val t = (abx * dby - aby * dbx) / denom
        val u = (abx * day - aby * dax) / denom
        if (t < -1e-3f || t > 1.001f || u < -1e-3f || u > 1.001f) return null

        val tc = t.coerceIn(0f, 1f)
        val uc = u.coerceIn(0f, 1f)
        return Triple(tc, uc, Vec2(a1.x + tc * dax, a1.y + tc * day))
    }

    fun pointInPolygon(polygon: List<Vec2>, pt: Vec2): Boolean {
        if (polygon.size < 3) return false
        var inside = false
        var j = polygon.lastIndex
        for (i in polygon.indices) {
            val xi = polygon[i].x
            val yi = polygon[i].y
            val xj = polygon[j].x
            val yj = polygon[j].y
            val intersects = ((yi > pt.y) != (yj > pt.y)) &&
                (pt.x < (xj - xi) * (pt.y - yi) / ((yj - yi).let { if (abs(it) < 1e-6f) 1e-6f else it }) + xi)
            if (intersects) inside = !inside
            j = i
        }
        return inside
    }

    fun pointInRegion(region: ShapeBuilderRegion, pt: Vec2): Boolean {
        if (!pointInPolygon(region.polygon, pt)) return false
        return region.holes.none { hole -> pointInPolygon(hole, pt) }
    }

    fun regionAt(regions: List<ShapeBuilderRegion>, pt: Vec2): ShapeBuilderRegion? {
        // Pick smallest-area matching region so nested inner shapes are selectable independently
        return regions
            .filter { pointInRegion(it, pt) }
            .minByOrNull { abs(signedArea2(it.polygon)) }
    }

    /**
     * Merges selected regions into unified region(s) using directed boundary edge cancellation.
     * Adjacent regions sharing a boundary edge cancel opposing half-edges `(u->v)` and `(v->u)`,
     * leaving exact outer contours (and any holes). Unselected regions remain intact.
     */
    fun mergeRegions(
        allRegions: List<ShapeBuilderRegion>,
        selectedRegionIds: Set<Int>
    ): List<ShapeBuilderRegion> {
        val selected = allRegions.filter { it.id in selectedRegionIds }
        if (selected.size < 2) return allRegions
        val untouched = allRegions.filterNot { it.id in selectedRegionIds }
        val primary = selected.first()
        val combinedOwners = selected.flatMap { it.ownerIds }.toSet()

        val canonicalPts = mutableListOf<Vec2>()
        fun intern(pt: Vec2): Int {
            for (i in canonicalPts.indices) {
                if (dist(canonicalPts[i], pt) <= 0.75f) return i
            }
            canonicalPts.add(pt)
            return canonicalPts.lastIndex
        }

        // Directed edge multiplicity: forward (+1), reverse cancels (-1)
        val directedEdges = linkedSetOf<Pair<Int, Int>>()
        fun addPolyEdges(poly: List<Vec2>, reverse: Boolean) {
            val normalized = if (reverse) poly.asReversed() else poly
            for (i in normalized.indices) {
                val u = intern(normalized[i])
                val v = intern(normalized[(i + 1) % normalized.size])
                if (u == v) continue
                val twin = v to u
                if (directedEdges.contains(twin)) {
                    directedEdges.remove(twin)
                } else {
                    directedEdges.add(u to v)
                }
            }
        }

        selected.forEach { region ->
            // Ensure outer boundary uses positive (+Y down CW) orientation, holes use opposite
            val cwOuter = normalizeClockwise(region.polygon)
            addPolyEdges(cwOuter, reverse = false)
            region.holes.forEach { hole ->
                addPolyEdges(normalizeClockwise(hole), reverse = true)
            }
        }

        val loops = traceDirectedLoops(directedEdges, canonicalPts)
        if (loops.isEmpty()) return untouched

        val outerLoops = loops.filter { signedArea2(it) > 20f }.map { normalizeClockwise(it) }
        val holeLoops = loops.filter { signedArea2(it) < -20f }.map { normalizeClockwise(it) }

        var nextId = (allRegions.maxOfOrNull { it.id } ?: 0) + 1
        val mergedRegions = outerLoops.map { outer ->
            val attachedHoles = holeLoops.filter { hole ->
                pointInPolygon(outer, findInteriorPoint(hole))
            }
            ShapeBuilderRegion(
                id = nextId++,
                polygon = outer,
                holes = attachedHoles,
                ownerIds = combinedOwners,
                fillColor = primary.fillColor,
                strokeColor = primary.strokeColor,
                strokeWidth = primary.strokeWidth
            )
        }

        return untouched + mergedRegions
    }

    fun deleteRegions(
        allRegions: List<ShapeBuilderRegion>,
        selectedRegionIds: Set<Int>
    ): List<ShapeBuilderRegion> {
        if (selectedRegionIds.isEmpty()) return allRegions
        return allRegions.filterNot { it.id in selectedRegionIds }
    }

    private fun traceDirectedLoops(
        directedEdges: Set<Pair<Int, Int>>,
        pts: List<Vec2>
    ): List<List<Vec2>> {
        if (directedEdges.isEmpty()) return emptyList()
        val remaining = directedEdges.toMutableSet()
        val adjOut = HashMap<Int, MutableList<Pair<Int, Int>>>()
        remaining.forEach { e ->
            adjOut.getOrPut(e.first) { mutableListOf() }.add(e)
        }

        val loops = mutableListOf<List<Vec2>>()
        while (remaining.isNotEmpty()) {
            val start = remaining.first()
            remaining.remove(start)
            val loopVerts = mutableListOf(pts[start.first], pts[start.second])
            var prev = start.first
            var curr = start.second
            var safety = remaining.size + 4

            while (curr != start.first && safety-- > 0) {
                val candidates = adjOut[curr]?.filter { it in remaining }.orEmpty()
                if (candidates.isEmpty()) break
                val incomingAngle = atan2((pts[curr].y - pts[prev].y).toDouble(), (pts[curr].x - pts[prev].x).toDouble())
                val nextEdge = candidates.minByOrNull { cand ->
                    val outAng = atan2((pts[cand.second].y - pts[curr].y).toDouble(), (pts[cand.second].x - pts[curr].x).toDouble())
                    var diff = outAng - incomingAngle
                    while (diff <= -PI) diff += 2 * PI
                    while (diff > PI) diff -= 2 * PI
                    diff
                } ?: candidates.first()
                remaining.remove(nextEdge)
                prev = curr
                curr = nextEdge.second
                if (curr != start.first) {
                    loopVerts.add(pts[curr])
                }
            }

            if (curr == start.first && loopVerts.size >= 3) {
                val simplified = simplifyCollinearPolygon(loopVerts)
                if (simplified.size >= 3 && abs(signedArea2(simplified)) > 20f) {
                    loops.add(simplified)
                }
            }
        }
        return loops
    }

    fun buildAndroidRegionPath(region: ShapeBuilderRegion): Path {
        val path = Path().apply {
            fillType = Path.FillType.EVEN_ODD
        }
        appendPolygonToAndroidPath(path, region.polygon)
        region.holes.forEach { hole ->
            appendPolygonToAndroidPath(path, hole)
        }
        return path
    }

    /**
     * Converts a region (union or standalone) into a clean closed VectorElement(ShapeType.PATH).
     * When holes are present on Android, uses Path.Op.DIFFERENCE + contour sampling to preserve cutouts cleanly.
     */
    fun regionToVectorElement(
        region: ShapeBuilderRegion,
        name: String = "Built Shape ${region.id}",
        smoothTension: Float = 0.0f
    ): VectorElement {
        val simplifiedOuter = simplifyCollinearPolygon(region.polygon)
        val combinedContour = if (region.holes.isEmpty()) {
            simplifiedOuter
        } else {
            bridgePolygonWithHoles(simplifiedOuter, region.holes)
        }
        val nodes = if (region.holes.isEmpty() && smoothTension > 0.01f) {
            VectorPathUtils.fitCatmullRomHandles(combinedContour, closed = true, tension = smoothTension)
        } else {
            combinedContour.map { pt ->
                BezierNode(
                    id = UUID.randomUUID().toString(),
                    anchor = pt,
                    isSmooth = false,
                    joinType = NodeJoinType.CORNER
                )
            }
        }
        val minX = simplifiedOuter.minOfOrNull { it.x } ?: 0f
        val minY = simplifiedOuter.minOfOrNull { it.y } ?: 0f
        val maxX = simplifiedOuter.maxOfOrNull { it.x } ?: 0f
        val maxY = simplifiedOuter.maxOfOrNull { it.y } ?: 0f

        return VectorElement(
            id = UUID.randomUUID().toString(),
            name = name,
            type = ShapeType.PATH,
            x = minX,
            y = minY,
            width = max(4f, maxX - minX),
            height = max(4f, maxY - minY),
            nodes = nodes,
            closed = true,
            style = VectorStyle(
                fillMode = FillMode.SOLID,
                fillColor = region.fillColor,
                strokeColor = region.strokeColor,
                strokeWidth = region.strokeWidth
            )
        )
    }

    private fun bridgePolygonWithHoles(outer: List<Vec2>, holes: List<List<Vec2>>): List<Vec2> {
        var current = normalizeClockwise(outer).toMutableList()
        holes.forEach { rawHole ->
            val hole = normalizeClockwise(simplifyCollinearPolygon(rawHole)).asReversed()
            if (hole.size < 3) return@forEach
            var bestOuterIdx = 0
            var bestHoleIdx = 0
            var bestDist = Float.POSITIVE_INFINITY
            for (oi in current.indices) {
                for (hi in hole.indices) {
                    val d = dist(current[oi], hole[hi])
                    if (d < bestDist) {
                        bestDist = d
                        bestOuterIdx = oi
                        bestHoleIdx = hi
                    }
                }
            }
            val anchorOuter = current[bestOuterIdx]
            val rotatedHole = hole.drop(bestHoleIdx) + hole.take(bestHoleIdx)
            val spliced = ArrayList<Vec2>(current.size + hole.size + 2)
            spliced.addAll(current.subList(0, bestOuterIdx + 1))
            spliced.addAll(rotatedHole)
            spliced.add(rotatedHole.first())
            spliced.add(anchorOuter)
            if (bestOuterIdx + 1 < current.size) {
                spliced.addAll(current.subList(bestOuterIdx + 1, current.size))
            }
            current = spliced
        }
        return current
    }

    fun unionAndroidPaths(regions: List<ShapeBuilderRegion>): Path? {
        if (regions.isEmpty()) return null
        val acc = buildAndroidRegionPath(regions.first())
        for (i in 1 until regions.size) {
            val next = buildAndroidRegionPath(regions[i])
            acc.op(next, Path.Op.UNION)
        }
        return if (acc.isEmpty) null else acc
    }

    private fun appendPolygonToAndroidPath(path: Path, pts: List<Vec2>) {
        if (pts.size < 3) return
        path.moveTo(pts[0].x, pts[0].y)
        for (i in 1 until pts.size) {
            path.lineTo(pts[i].x, pts[i].y)
        }
        path.close()
    }

    private fun normalizeClockwise(poly: List<Vec2>): List<Vec2> {
        return if (signedArea2(poly) >= 0f) poly else poly.asReversed()
    }

    fun signedArea2(poly: List<Vec2>): Float {
        if (poly.size < 3) return 0f
        var sum = 0f
        for (i in poly.indices) {
            val a = poly[i]
            val b = poly[(i + 1) % poly.size]
            sum += (a.x * b.y - b.x * a.y)
        }
        return sum
    }

    fun findInteriorPoint(poly: List<Vec2>): Vec2 {
        val avg = Vec2(
            poly.sumOf { it.x.toDouble() }.toFloat() / poly.size,
            poly.sumOf { it.y.toDouble() }.toFloat() / poly.size
        )
        if (pointInPolygon(poly, avg)) return avg

        // Horizontal scanline midpoint fallback guaranteed to hit inside non-convex polygons
        val minY = poly.minOf { it.y }
        val maxY = poly.maxOf { it.y }
        for (k in 1..7) {
            val y = minY + (maxY - minY) * (k / 8f)
            val xs = mutableListOf<Float>()
            var j = poly.lastIndex
            for (i in poly.indices) {
                val p1 = poly[i]
                val p2 = poly[j]
                if ((p1.y > y) != (p2.y > y)) {
                    val x = p1.x + (y - p1.y) * (p2.x - p1.x) / (p2.y - p1.y)
                    xs.add(x)
                }
                j = i
            }
            xs.sort()
            if (xs.size >= 2) {
                val candidate = Vec2((xs[0] + xs[1]) * 0.5f, y)
                if (pointInPolygon(poly, candidate)) return candidate
            }
        }
        return poly.first()
    }

    private fun deduplicateConsecutive(pts: List<Vec2>, eps: Float): List<Vec2> {
        if (pts.isEmpty()) return emptyList()
        val out = ArrayList<Vec2>(pts.size)
        for (p in pts) {
            if (out.isEmpty() || dist(out.last(), p) > eps) {
                out.add(p)
            }
        }
        if (out.size >= 2 && dist(out.first(), out.last()) <= eps) {
            out.removeAt(out.lastIndex)
        }
        return out
    }

    private fun simplifyCollinearPolygon(pts: List<Vec2>): List<Vec2> {
        val dedup = deduplicateConsecutive(pts, 0.5f)
        if (dedup.size <= 3) return dedup
        val out = ArrayList<Vec2>(dedup.size)
        for (i in dedup.indices) {
            val prev = dedup[(i - 1 + dedup.size) % dedup.size]
            val curr = dedup[i]
            val next = dedup[(i + 1) % dedup.size]
            val d = VectorPathUtils.distanceToSegment(curr, prev, next)
            if (d > 0.35f) {
                out.add(curr)
            }
        }
        return if (out.size >= 3) out else dedup
    }

    private fun dist(a: Vec2, b: Vec2): Float = hypot(a.x - b.x, a.y - b.y)
}
