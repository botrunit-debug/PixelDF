package com.example

import com.example.data.QuotesLibrary
import com.example.data.StylesLibrary
import com.example.data.TemplateFactory
import com.example.engine.AiExporter
import com.example.engine.AiImporter
import com.example.engine.CanvasPaperFormat
import com.example.engine.CanvasUnit
import com.example.engine.CanvasUnitConverter
import com.example.engine.StudioAssetCache
import com.example.engine.ShapeBuilderEngine
import com.example.engine.SvgExporter
import com.example.engine.VectorPathUtils
import com.example.model.ArrowCapStyle
import com.example.model.BezierNode
import com.example.model.BlendModeType
import com.example.model.FillMode
import com.example.model.NodeJoinType
import com.example.model.ShapeType
import com.example.model.StrokeCapStyle
import com.example.model.StrokeDashType
import com.example.model.StudioDockTab
import com.example.model.TextAlignment
import com.example.model.Vec2
import com.example.model.VectorDocument
import com.example.model.VectorElement
import com.example.model.VectorStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VectorEngineTest {

    @Test
    fun `hex color formatter outputs 6-digit rgb hex`() {
        assertEquals("#4CC9F0", SvgExporter.toHexRgb(0xFF4CC9F0L))
        assertEquals("#0F172A", SvgExporter.toHexRgb(0xFF0F172AL))
    }

    @Test
    fun `freehand stroke smoothing simplifies points into bezier nodes`() {
        val raw = (0..40).map { i ->
            Vec2(i * 10f, (i % 3) * 1.5f + i * 4f)
        }
        val nodes = VectorPathUtils.simplifyAndSmoothStroke(raw, tolerance = 8f)
        assertTrue(nodes.size in 2..10)
    }

    @Test
    fun `grid snapping aligns coordinates cleanly`() {
        val snapped = VectorPathUtils.snapVec2(Vec2(118f, 243f), step = 40f, enabled = true)
        assertEquals(120f, snapped.x, 0.01f)
        assertEquals(240f, snapped.y, 0.01f)
    }

    @Test
    fun `starter templates contain valid vector elements`() {
        val templates = TemplateFactory.starterDocuments()
        assertEquals(12, templates.size)
        assertTrue(templates.all { it.elements.isNotEmpty() })
        assertEquals("Default", templates.first().title)
    }

    @Test
    fun `quotes library and blend modes are populated`() {
        assertTrue(QuotesLibrary.quotes.size >= 20)
        assertTrue(QuotesLibrary.categories.contains("Bangla"))
        assertTrue(BlendModeType.entries.contains(BlendModeType.MULTIPLY))
        assertEquals("New Text", VectorElement(name = "T", type = ShapeType.TEXT).text)
    }

    @Test
    fun `styles library presets and shape catalog build valid elements`() {
        assertEquals(12, StylesLibrary.textStyles.size)
        assertEquals(6, StylesLibrary.texturePresets.size)
        assertEquals(14, StylesLibrary.backgroundPresets.size)
        assertEquals(14, StylesLibrary.shapeCatalog.size)
        assertEquals(16, com.example.data.StickerLibrary.presets.size)

        val baseText = VectorElement(name = "Sample", type = ShapeType.TEXT)
        val goldText = StylesLibrary.textStyles.first { it.id == "gold_3d" }.applyTo(baseText)
        assertTrue(goldText.style.embossEnabled)
        assertEquals("preset:gold_foil", goldText.style.textureId)
        assertEquals(12f, goldText.textDepth3D, 0.01f)

        val arrowItem = StylesLibrary.shapeCatalog.first { it.id == "arrow" }
        val arrowEl = arrowItem.createElement(540f, 540f, VectorStyle())
        assertEquals(ShapeType.ARROW, arrowEl.type)
        assertEquals(ArrowCapStyle.TRIANGLE, arrowEl.arrowEndStyle)
        assertEquals(ArrowCapStyle.NONE, arrowEl.arrowBeginStyle)
    }

    @Test
    fun `erase color from pixels removes matching chroma and preserves distant pixels`() {
        val greenKey = 0xFF00FF00.toInt()
        val nearGreen = 0xFF06F808.toInt()
        val deepBlue = 0xFF1E3A8A.toInt()
        val pixels = intArrayOf(greenKey, nearGreen, deepBlue)

        StudioAssetCache.eraseColorFromPixels(pixels, targetArgb = 0xFF00FF00L, tolerance = 0.25f)

        assertEquals(0, (pixels[0] ushr 24) and 0xFF)
        assertEquals(0, (pixels[1] ushr 24) and 0xFF)
        assertEquals(255, (pixels[2] ushr 24) and 0xFF)
    }

    @Test
    fun `rotated coordinate round trip restores original document point`() {
        val center = Vec2(500f, 500f)
        val point = Vec2(640f, 410f)

        val local90 = VectorPathUtils.toLocalPoint(point, center, 90f)
        val restored90 = VectorPathUtils.fromLocalPoint(local90, center, 90f)
        assertEquals(point.x, restored90.x, 0.01f)
        assertEquals(point.y, restored90.y, 0.01f)

        val localNeg45 = VectorPathUtils.toLocalPoint(point, center, -45f)
        val restoredNeg45 = VectorPathUtils.fromLocalPoint(localNeg45, center, -45f)
        assertEquals(point.x, restoredNeg45.x, 0.01f)
        assertEquals(point.y, restoredNeg45.y, 0.01f)
    }

    @Test
    fun `insertNodeMidpoint inserts midpoint between selected bezier node and neighbor`() {
        val n1 = BezierNode(id = "n1", anchor = Vec2(100f, 100f))
        val n2 = BezierNode(id = "n2", anchor = Vec2(300f, 200f))
        val pathEl = VectorElement(
            name = "Path",
            type = ShapeType.PATH,
            nodes = listOf(n1, n2),
            closed = false
        )

        val updated = VectorPathUtils.insertNodeMidpoint(pathEl, selectedNodeId = "n1")
        assertEquals(3, updated.nodes.size)
        assertEquals(200f, updated.nodes[1].anchor.x, 0.01f)
        assertEquals(150f, updated.nodes[1].anchor.y, 0.01f)
    }

    @Test
    fun `new vector style and element properties have backwards compatible defaults`() {
        val style = VectorStyle()
        assertEquals(StrokeDashType.SOLID, style.strokeDash)
        assertEquals(StrokeCapStyle.ROUND, style.strokeCap)
        assertFalse(style.innerShadow)
        assertFalse(style.embossEnabled)
        assertNull(style.textureId)
        assertEquals(0f, style.rotate3dX, 0.01f)
        assertEquals(0f, style.rotate3dY, 0.01f)
        assertFalse(style.shadow3dEnabled)
        assertFalse(style.reflectionEnabled)

        val el = VectorElement(name = "Layer", type = ShapeType.RECTANGLE)
        assertEquals(TextAlignment.LEFT, el.textAlign)
        assertEquals(ArrowCapStyle.NONE, el.arrowBeginStyle)
        assertEquals(ArrowCapStyle.TRIANGLE, el.arrowEndStyle)
        assertNull(el.eraseColorArgb)
        assertEquals(0f, el.cropLeft, 0.001f)
        assertEquals(0f, el.cropTop, 0.001f)
        assertEquals(1f, el.cropRight, 0.001f)
        assertEquals(1f, el.cropBottom, 0.001f)
        assertFalse(el.textUnderline)
        assertNotNull(el.id)
    }

    @Test
    fun `canvas unit converter translates inches cm meters and paper formats cleanly`() {
        assertEquals(1500f, CanvasUnitConverter.toPixels(10f, CanvasUnit.IN, dpi = 150f), 0.1f)
        assertEquals(10f, CanvasUnitConverter.fromPixels(1500f, CanvasUnit.IN, dpi = 150f), 0.01f)

        val cmPx = CanvasUnitConverter.toPixels(25.4f, CanvasUnit.CM, dpi = 150f)
        assertEquals(1500f, cmPx, 0.5f)
        assertEquals(25.4f, CanvasUnitConverter.fromPixels(cmPx, CanvasUnit.CM, dpi = 150f), 0.05f)

        val mPx = CanvasUnitConverter.toPixels(0.254f, CanvasUnit.M, dpi = 150f)
        assertEquals(1500f, mPx, 1f)
        assertEquals(0.254f, CanvasUnitConverter.fromPixels(mPx, CanvasUnit.M, dpi = 150f), 0.005f)

        val a4 = CanvasUnitConverter.presetPixels(CanvasPaperFormat.A4, dpi = 150f)
        assertNotNull(a4)
        assertEquals(1241f, a4!!.first, 2f)
        assertEquals(1754f, a4.second, 2f)

        val letter = CanvasUnitConverter.presetPixels(CanvasPaperFormat.LETTER, dpi = 300f)
        assertNotNull(letter)
        assertEquals(2550f, letter!!.first, 2f)
        assertEquals(3300f, letter.second, 2f)
    }

    @Test
    fun `studio dock exposes the 5 required tabs in order`() {
        assertEquals(
            listOf("Layers", "Text", "Shapes", "Effects", "Projects"),
            StudioDockTab.entries.map { it.label }
        )
    }

    @Test
    fun `bezier join types constrain angles and handle symmetry accurately`() {
        val anchor = Vec2(200f, 200f)
        val symmetricNode = BezierNode(
            anchor = anchor,
            handleIn = Vec2(160f, 200f),
            handleOut = Vec2(240f, 200f),
            joinType = NodeJoinType.SYMMETRIC
        )
        val movedSym = VectorPathUtils.computeHandleMove(
            node = symmetricNode,
            isOutHandle = true,
            rawPos = Vec2(260f, 230f)
        )
        assertEquals(140f, movedSym.handleIn!!.x, 0.01f)
        assertEquals(170f, movedSym.handleIn.y, 0.01f)

        val smoothNode = symmetricNode.copy(
            handleIn = Vec2(180f, 200f), // length 20
            joinType = NodeJoinType.ASYMMETRIC
        )
        val movedAsym = VectorPathUtils.computeHandleMove(
            node = smoothNode,
            isOutHandle = true,
            rawPos = Vec2(280f, 200f) // length 80 on out handle
        )
        assertEquals(180f, movedAsym.handleIn!!.x, 0.01f) // preserves 20px length while collinear
        assertEquals(200f, movedAsym.handleIn.y, 0.01f)

        val broken = VectorPathUtils.computeHandleMove(
            node = symmetricNode,
            isOutHandle = true,
            rawPos = Vec2(250f, 260f),
            breakSymmetry = true
        )
        assertEquals(NodeJoinType.CORNER, broken.joinType)
        assertEquals(160f, broken.handleIn!!.x, 0.01f)

        val constrained = VectorPathUtils.constrainTo45Deg(Vec2(100f, 100f), Vec2(142f, 138f))
        assertEquals(constrained.x - 100f, constrained.y - 100f, 0.5f)
    }

    @Test
    fun `split erase join and svg path data produce valid path geometry`() {
        val nodes = listOf(
            BezierNode(id = "a", anchor = Vec2(100f, 100f), handleOut = Vec2(140f, 80f)),
            BezierNode(id = "b", anchor = Vec2(250f, 120f), handleIn = Vec2(210f, 80f), handleOut = Vec2(290f, 160f)),
            BezierNode(id = "c", anchor = Vec2(400f, 100f), handleIn = Vec2(360f, 160f))
        )
        val path = VectorElement(name = "Curve", type = ShapeType.PATH, nodes = nodes, closed = false)

        val split = VectorPathUtils.splitPathAtNode(path, "b")
        assertEquals(2, split.size)
        assertEquals(2, split[0].nodes.size)
        assertEquals(2, split[1].nodes.size)

        val joined = VectorPathUtils.joinOpenEndpoints(split[0], split[1])
        assertNotNull(joined)
        assertEquals(4, joined!!.nodes.size)

        val erased = VectorPathUtils.erasePathSegment(path, segIndex = 0)
        assertEquals(1, erased.size)
        assertEquals(2, erased[0].nodes.size)

        val svgD = SvgExporter.nodesToSvgPathData(nodes, closed = true)
        assertTrue(svgD.startsWith("M 100.00 100.00"))
        assertTrue(svgD.contains("C 140.00 80.00"))
        assertTrue(svgD.endsWith("Z"))
    }

    @Test
    fun `shape builder detects overlapping square regions picks faces merges and deletes cleanly`() {
        val sqA = VectorElement(
            id = "sqA",
            name = "Square A",
            type = ShapeType.RECTANGLE,
            x = 100f,
            y = 100f,
            width = 200f,
            height = 200f,
            style = VectorStyle(fillColor = 0xFFEF4444L, cornerRadius = 0f)
        )
        val sqB = VectorElement(
            id = "sqB",
            name = "Square B",
            type = ShapeType.RECTANGLE,
            x = 200f,
            y = 150f,
            width = 200f,
            height = 200f,
            style = VectorStyle(fillColor = 0xFF3B82F6L, cornerRadius = 0f)
        )

        val result = ShapeBuilderEngine.computeRegionsFromElements(listOf(sqA, sqB))
        assertEquals(2, result.intersections.size)
        assertEquals(3, result.regions.size)

        val onlyA = ShapeBuilderEngine.regionAt(result.regions, Vec2(140f, 140f))
        val overlapAB = ShapeBuilderEngine.regionAt(result.regions, Vec2(250f, 220f))
        val onlyB = ShapeBuilderEngine.regionAt(result.regions, Vec2(350f, 300f))

        assertNotNull(onlyA)
        assertNotNull(overlapAB)
        assertNotNull(onlyB)
        assertEquals(setOf("sqA"), onlyA!!.ownerIds)
        assertEquals(setOf("sqA", "sqB"), overlapAB!!.ownerIds)
        assertEquals(setOf("sqB"), onlyB!!.ownerIds)

        // Merge A-only + overlap -> should produce 2 regions total (merged A and remaining B-only)
        val afterMerge = ShapeBuilderEngine.mergeRegions(result.regions, setOf(onlyA.id, overlapAB.id))
        assertEquals(2, afterMerge.size)

        // Delete B-only -> should leave 1 unified region
        val afterDelete = ShapeBuilderEngine.deleteRegions(afterMerge, setOf(onlyB.id))
        assertEquals(1, afterDelete.size)

        val converted = ShapeBuilderEngine.regionToVectorElement(afterDelete.first())
        assertEquals(ShapeType.PATH, converted.type)
        assertTrue(converted.closed)
        assertTrue(converted.nodes.size >= 4)
    }

    @Test
    fun `shape builder extracts nested ring and inner disk cleanly`() {
        val outer = VectorElement(
            id = "outer",
            name = "Outer Circle",
            type = ShapeType.ELLIPSE,
            x = 100f,
            y = 100f,
            width = 300f,
            height = 300f
        )
        val inner = VectorElement(
            id = "inner",
            name = "Inner Circle",
            type = ShapeType.ELLIPSE,
            x = 180f,
            y = 180f,
            width = 140f,
            height = 140f
        )

        val result = ShapeBuilderEngine.computeRegionsFromElements(listOf(outer, inner))
        assertEquals(2, result.regions.size)

        val ringHit = ShapeBuilderEngine.regionAt(result.regions, Vec2(130f, 250f))
        val centerHit = ShapeBuilderEngine.regionAt(result.regions, Vec2(250f, 250f))
        assertNotNull(ringHit)
        assertNotNull(centerHit)
        assertTrue(ringHit!!.id != centerHit!!.id)
        assertEquals(1, ringHit.holes.size)

        val deletedInner = ShapeBuilderEngine.deleteRegions(result.regions, setOf(centerHit.id))
        assertEquals(1, deletedInner.size)
        val convertedRing = ShapeBuilderEngine.regionToVectorElement(deletedInner.first())
        assertTrue(convertedRing.closed)
        assertTrue(convertedRing.nodes.size > 40)
    }

    @Test
    fun `background remove detects border color and preserves enclosed foreground highlights`() {
        // 7x7 image: outer 1px white border, dark ring inside, enclosed white center highlight (3,3)
        val w = 7
        val h = 7
        val white = 0xFFFFFFFF.toInt()
        val dark = 0xFF1E293B.toInt()
        val pixels = IntArray(w * h) { white }
        for (y in 1..5) {
            for (x in 1..5) {
                pixels[y * w + x] = dark
            }
        }
        pixels[3 * w + 3] = white // enclosed foreground white pixel inside dark shape

        val detected = StudioAssetCache.detectBorderDominantColor(pixels, w, h)
        assertEquals(0xFFFFFFFFL, detected)

        StudioAssetCache.removeBackgroundEdgeFlood(
            pixels = pixels,
            width = w,
            height = h,
            targetArgb = detected,
            tolerance = 0.20f,
            feather = 0.25f
        )

        // Outer corners should be transparent
        assertEquals(0, (pixels[0] ushr 24) and 0xFF)
        assertEquals(0, (pixels[6] ushr 24) and 0xFF)
        // Dark border ring remains opaque
        assertTrue(((pixels[2 * w + 2] ushr 24) and 0xFF) > 200)
        // Enclosed white highlight inside dark ring is preserved!
        assertEquals(255, (pixels[3 * w + 3] ushr 24) and 0xFF)
    }

    @Test
    fun `adobe illustrator ai exporter and importer round-trip vectors and parse legacy postscript`() {
        val doc = VectorDocument(
            title = "LogoTest",
            artboardWidth = 800f,
            artboardHeight = 600f,
            transparentArtboard = true,
            elements = listOf(
                VectorElement(
                    name = "Banner Rect",
                    type = ShapeType.RECTANGLE,
                    x = 100f,
                    y = 80f,
                    width = 300f,
                    height = 140f,
                    style = VectorStyle(fillMode = FillMode.SOLID, fillColor = 0xFFEF4444L, strokeColor = null, strokeWidth = 0f, cornerRadius = 0f)
                ),
                VectorElement(
                    name = "Badge Circle",
                    type = ShapeType.ELLIPSE,
                    x = 450f,
                    y = 150f,
                    width = 160f,
                    height = 160f,
                    style = VectorStyle(fillMode = FillMode.SOLID, fillColor = 0xFF2563EBL, strokeColor = 0xFF0F172AL, strokeWidth = 4f)
                ),
                VectorElement(
                    name = "Curve",
                    type = ShapeType.PATH,
                    closed = false,
                    nodes = listOf(
                        BezierNode(anchor = Vec2(120f, 400f), handleOut = Vec2(200f, 340f)),
                        BezierNode(anchor = Vec2(360f, 420f), handleIn = Vec2(280f, 480f))
                    ),
                    style = VectorStyle(fillMode = FillMode.NONE, strokeColor = 0xFF10B981L, strokeWidth = 5f)
                )
            )
        )

        val aiBytes = AiExporter.exportToAiBytes(doc)
        val header = aiBytes.take(8).toByteArray().toString(Charsets.ISO_8859_1)
        assertTrue(header.startsWith("%PDF-1.4"))
        assertTrue(AiImporter.isAiBytes(aiBytes, "LogoTest.ai"))

        val imported = AiImporter.importFromBytes(aiBytes)
        assertEquals(800f, imported.artboardWidth, 0.5f)
        assertEquals(600f, imported.artboardHeight, 0.5f)
        assertEquals(3, imported.elements.size)
        assertEquals(ShapeType.RECTANGLE, imported.elements[0].type)
        assertEquals(100f, imported.elements[0].x, 1f)
        assertEquals(80f, imported.elements[0].y, 1f)
        assertEquals(ShapeType.PATH, imported.elements[1].type)
        assertTrue(imported.elements[1].nodes.size >= 4)
        assertEquals(ShapeType.PATH, imported.elements[2].type)
        assertEquals(2, imported.elements[2].nodes.size)
        assertNotNull(imported.elements[2].nodes[0].handleOut)

        val legacyPsAi = """
            %!PS-Adobe-3.0
            %%Creator: Adobe Illustrator(R) 8.0
            %%BoundingBox: 0 0 500 400
            0 1 1 0 k
            50 100 m
            250 100 L
            250 300 L
            50 300 L
            f
            %%EOF
        """.trimIndent().toByteArray(Charsets.ISO_8859_1)

        val psImported = AiImporter.importFromBytes(legacyPsAi)
        assertEquals(500f, psImported.artboardWidth, 0.1f)
        assertEquals(400f, psImported.artboardHeight, 0.1f)
        assertEquals(1, psImported.elements.size)
        assertTrue(psImported.elements.first().closed)
        assertEquals(4, psImported.elements.first().nodes.size)
    }
}

