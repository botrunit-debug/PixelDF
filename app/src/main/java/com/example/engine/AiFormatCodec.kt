package com.example.engine

import com.example.model.BezierNode
import com.example.model.FillMode
import com.example.model.NodeJoinType
import com.example.model.ShapeType
import com.example.model.Vec2
import com.example.model.VectorDocument
import com.example.model.VectorElement
import com.example.model.VectorStyle
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.Inflater
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

data class AiImportResult(
    val artboardWidth: Float,
    val artboardHeight: Float,
    val elements: List<VectorElement>
)

object AiImporter {

    fun isAiBytes(bytes: ByteArray, fileName: String? = null): Boolean {
        if (fileName != null && fileName.lowercase(Locale.US).endsWith(".ai")) return true
        val head = bytes.take(min(bytes.size, 64)).toByteArray().toString(Charsets.ISO_8859_1)
        return head.contains("%PDF-") || head.contains("%!PS-Adobe")
    }

    fun importFromBytes(bytes: ByteArray): AiImportResult {
        if (bytes.isEmpty()) return AiImportResult(1080f, 1080f, emptyList())
        val latin = bytes.toString(Charsets.ISO_8859_1)
        val trimmedStart = latin.trimStart()
        return when {
            trimmedStart.startsWith("%PDF-") || latin.take(256).contains("%PDF-") -> {
                parsePdfCompatibleAi(bytes, latin)
            }
            trimmedStart.startsWith("%!PS-Adobe") || latin.contains("%%Creator: Adobe Illustrator") -> {
                parsePostScriptAi(latin)
            }
            else -> AiImportResult(1080f, 1080f, emptyList())
        }
    }

    private fun parsePdfCompatibleAi(bytes: ByteArray, latin: String): AiImportResult {
        val box = extractPdfBox(latin)
        val originX = box.x0
        val originY = box.y0
        val width = max(64f, box.x1 - box.x0)
        val height = max(64f, box.y1 - box.y0)

        val streams = extractPdfStreams(bytes, latin)
        val parsedElements = mutableListOf<VectorElement>()
        for (streamText in streams) {
            if (streamText.isBlank()) continue
            parsedElements += parsePdfContentStream(
                content = streamText,
                originX = originX,
                originY = originY,
                artboardHeight = height,
                indexOffset = parsedElements.size
            )
        }

        return AiImportResult(
            artboardWidth = width,
            artboardHeight = height,
            elements = parsedElements
        )
    }

    private data class PdfBox(val x0: Float, val y0: Float, val x1: Float, val y1: Float)

    private fun extractPdfBox(latin: String): PdfBox {
        val boxRegex = Regex("/(?:CropBox|MediaBox|ArtBox)\\s*\\[\\s*(-?[0-9.]+)\\s+(-?[0-9.]+)\\s+(-?[0-9.]+)\\s+(-?[0-9.]+)\\s*]")
        val match = boxRegex.find(latin)
        if (match != null) {
            val x0 = match.groupValues[1].toFloatOrNull() ?: 0f
            val y0 = match.groupValues[2].toFloatOrNull() ?: 0f
            val x1 = match.groupValues[3].toFloatOrNull() ?: 1080f
            val y1 = match.groupValues[4].toFloatOrNull() ?: 1080f
            if (x1 > x0 && y1 > y0) {
                return PdfBox(x0, y0, x1, y1)
            }
        }
        return PdfBox(0f, 0f, 1080f, 1080f)
    }

    private fun extractPdfStreams(bytes: ByteArray, latin: String): List<String> {
        val out = mutableListOf<String>()
        var searchIdx = 0
        while (searchIdx < latin.length) {
            val streamIdx = latin.indexOf("stream", searchIdx)
            if (streamIdx < 0) break

            // Ensure "stream" is an actual token boundary (not "endstream" or inside word)
            val prevChar = if (streamIdx > 0) latin[streamIdx - 1] else ' '
            val afterKeywordIdx = streamIdx + 6
            if (prevChar.isLetter() || afterKeywordIdx >= latin.length) {
                searchIdx = afterKeywordIdx
                continue
            }
            val nextChar = latin[afterKeywordIdx]
            if (nextChar != '\r' && nextChar != '\n' && nextChar != ' ') {
                searchIdx = afterKeywordIdx
                continue
            }

            var dataStart = afterKeywordIdx
            if (dataStart < bytes.size && bytes[dataStart] == '\r'.code.toByte()) dataStart++
            if (dataStart < bytes.size && bytes[dataStart] == '\n'.code.toByte()) dataStart++

            val endStreamIdx = latin.indexOf("endstream", dataStart)
            if (endStreamIdx < 0) break

            var dataEnd = endStreamIdx
            while (dataEnd > dataStart && (bytes[dataEnd - 1] == '\n'.code.toByte() || bytes[dataEnd - 1] == '\r'.code.toByte())) {
                dataEnd--
            }

            val dictLookback = latin.substring(max(0, streamIdx - 400), streamIdx)
            val isFlate = dictLookback.contains("/FlateDecode")
            val slice = bytes.copyOfRange(dataStart, max(dataStart, dataEnd))

            val decodedText = if (isFlate) {
                inflateZlibOrRaw(slice)?.toString(Charsets.ISO_8859_1)
            } else {
                val raw = slice.toString(Charsets.ISO_8859_1)
                if (raw.looksLikeVectorContent()) raw
                else inflateZlibOrRaw(slice)?.toString(Charsets.ISO_8859_1)
            }

            if (!decodedText.isNullOrBlank() && decodedText.looksLikeVectorContent()) {
                out.add(decodedText)
            }
            searchIdx = endStreamIdx + 9
        }
        return out
    }

    private fun String.looksLikeVectorContent(): Boolean {
        return contains(" m") || contains(" l") || contains(" c") || contains(" re") ||
            contains("\nm") || contains(" f") || contains(" S") || contains(" B") || contains("BT")
    }

    private fun inflateZlibOrRaw(compressed: ByteArray): ByteArray? {
        if (compressed.isEmpty()) return null
        fun tryInflate(nowrap: Boolean): ByteArray? {
            val inflater = Inflater(nowrap)
            return try {
                inflater.setInput(compressed)
                val out = ByteArrayOutputStream()
                val buf = ByteArray(4096)
                while (!inflater.finished()) {
                    val count = inflater.inflate(buf)
                    if (count <= 0) {
                        if (inflater.needsInput()) break
                        return null
                    }
                    out.write(buf, 0, count)
                    if (out.size() > 8 * 1024 * 1024) break
                }
                val arr = out.toByteArray()
                if (arr.isNotEmpty()) arr else null
            } catch (_: Exception) {
                null
            } finally {
                inflater.end()
            }
        }
        return tryInflate(false) ?: tryInflate(true)
    }

    private data class GraphicsState(
        var ctm: FloatArray = floatArrayOf(1f, 0f, 0f, 1f, 0f, 0f),
        var fillColor: Long = 0xFF2563EBL,
        var strokeColor: Long? = null,
        var strokeWidth: Float = 2f
    ) {
        fun copyState() = GraphicsState(ctm.copyOf(), fillColor, strokeColor, strokeWidth)
    }

    private fun parsePdfContentStream(
        content: String,
        originX: Float,
        originY: Float,
        artboardHeight: Float,
        indexOffset: Int
    ): List<VectorElement> {
        val tokens = tokenizePostScriptLike(content)
        val elements = mutableListOf<VectorElement>()
        val operands = mutableListOf<String>()
        val stack = ArrayDeque<GraphicsState>()
        var gs = GraphicsState()

        val currentNodes = mutableListOf<BezierNode>()
        var currentClosed = false
        var pendingRect: RectSpec? = null
        var curX = 0f
        var curY = 0f

        fun transformPt(px: Float, py: Float): Vec2 {
            val m = gs.ctm
            val tx = m[0] * px + m[2] * py + m[4]
            val ty = m[1] * px + m[3] * py + m[5]
            return Vec2(tx - originX, artboardHeight - (ty - originY))
        }

        fun popFloats(n: Int): List<Float>? {
            if (operands.size < n) return null
            val slice = operands.takeLast(n).mapNotNull { it.toFloatOrNull() }
            if (slice.size != n) return null
            repeat(n) { operands.removeAt(operands.lastIndex) }
            return slice
        }

        fun flushPath(doFill: Boolean, doStroke: Boolean) {
            val rect = pendingRect
            pendingRect = null
            if (rect != null && (doFill || doStroke)) {
                val p1 = transformPt(rect.x, rect.y)
                val p2 = transformPt(rect.x + rect.w, rect.y)
                val p3 = transformPt(rect.x + rect.w, rect.y + rect.h)
                val p4 = transformPt(rect.x, rect.y + rect.h)
                val minX = min(min(p1.x, p2.x), min(p3.x, p4.x))
                val maxX = max(max(p1.x, p2.x), max(p3.x, p4.x))
                val minY = min(min(p1.y, p2.y), min(p3.y, p4.y))
                val maxY = max(max(p1.y, p2.y), max(p3.y, p4.y))
                val isAxisAligned = abs(p1.y - p2.y) < 0.1f && abs(p1.x - p4.x) < 0.1f
                if (isAxisAligned && maxX - minX > 0.5f && maxY - minY > 0.5f) {
                    elements.add(
                        VectorElement(
                            name = "AI Rect ${indexOffset + elements.size + 1}",
                            type = ShapeType.RECTANGLE,
                            x = minX,
                            y = minY,
                            width = maxX - minX,
                            height = maxY - minY,
                            style = VectorStyle(
                                fillMode = if (doFill) FillMode.SOLID else FillMode.NONE,
                                fillColor = gs.fillColor,
                                strokeColor = if (doStroke) (gs.strokeColor ?: 0xFF0F172AL) else null,
                                strokeWidth = if (doStroke) max(1f, gs.strokeWidth) else 0f,
                                cornerRadius = 0f
                            )
                        )
                    )
                } else if (maxX - minX > 0.5f || maxY - minY > 0.5f) {
                    elements.add(
                        VectorElement(
                            name = "AI Shape ${indexOffset + elements.size + 1}",
                            type = ShapeType.PATH,
                            nodes = listOf(p1, p2, p3, p4).map { BezierNode(anchor = it, isSmooth = false, joinType = NodeJoinType.CORNER) },
                            closed = true,
                            style = VectorStyle(
                                fillMode = if (doFill) FillMode.SOLID else FillMode.NONE,
                                fillColor = gs.fillColor,
                                strokeColor = if (doStroke) (gs.strokeColor ?: 0xFF0F172AL) else null,
                                strokeWidth = if (doStroke) max(1f, gs.strokeWidth) else 0f
                            )
                        )
                    )
                }
                currentNodes.clear()
                currentClosed = false
                return
            }

            if (currentNodes.size >= 2 && (doFill || doStroke)) {
                val cleanNodes = deduplicateClosingNode(currentNodes, currentClosed)
                val style = VectorStyle(
                    fillMode = if (doFill) FillMode.SOLID else FillMode.NONE,
                    fillColor = gs.fillColor,
                    strokeColor = if (doStroke) (gs.strokeColor ?: 0xFF0F172AL) else null,
                    strokeWidth = if (doStroke) max(1f, gs.strokeWidth) else 0f
                )
                val baseEl = VectorElement(
                    name = "AI Path ${indexOffset + elements.size + 1}",
                    type = ShapeType.PATH,
                    nodes = cleanNodes,
                    closed = currentClosed,
                    style = style
                )
                val b = computeNodeBounds(cleanNodes)
                elements.add(baseEl.copy(x = b.left, y = b.top, width = b.width, height = b.height))
            }
            currentNodes.clear()
            currentClosed = false
        }

        for (tok in tokens) {
            if (isNumberToken(tok) || tok.startsWith("/") || tok.startsWith("(") || tok == "true" || tok == "false") {
                operands.add(tok)
                continue
            }

            when (tok) {
                "q" -> {
                    stack.addLast(gs.copyState())
                    operands.clear()
                }
                "Q" -> {
                    if (stack.isNotEmpty()) gs = stack.removeLast()
                    operands.clear()
                }
                "cm" -> {
                    val v = popFloats(6)
                    if (v != null) {
                        gs.ctm = multiplyMatrix(gs.ctm, floatArrayOf(v[0], v[1], v[2], v[3], v[4], v[5]))
                    }
                    operands.clear()
                }
                "rg" -> {
                    val v = popFloats(3)
                    if (v != null) gs.fillColor = rgbFloatsToArgb(v[0], v[1], v[2])
                    operands.clear()
                }
                "RG" -> {
                    val v = popFloats(3)
                    if (v != null) gs.strokeColor = rgbFloatsToArgb(v[0], v[1], v[2])
                    operands.clear()
                }
                "k" -> {
                    val v = popFloats(4)
                    if (v != null) gs.fillColor = cmykToArgb(v[0], v[1], v[2], v[3])
                    operands.clear()
                }
                "K" -> {
                    val v = popFloats(4)
                    if (v != null) gs.strokeColor = cmykToArgb(v[0], v[1], v[2], v[3])
                    operands.clear()
                }
                "g" -> {
                    val v = popFloats(1)
                    if (v != null) gs.fillColor = rgbFloatsToArgb(v[0], v[0], v[0])
                    operands.clear()
                }
                "G" -> {
                    val v = popFloats(1)
                    if (v != null) gs.strokeColor = rgbFloatsToArgb(v[0], v[0], v[0])
                    operands.clear()
                }
                "w" -> {
                    val v = popFloats(1)
                    if (v != null) gs.strokeWidth = max(0.5f, v[0])
                    operands.clear()
                }
                "m" -> {
                    val v = popFloats(2)
                    if (v != null) {
                        if (currentNodes.size >= 2) {
                            flushPath(doFill = false, doStroke = true)
                        } else {
                            currentNodes.clear()
                        }
                        pendingRect = null
                        currentClosed = false
                        curX = v[0]
                        curY = v[1]
                        currentNodes.add(
                            BezierNode(anchor = transformPt(curX, curY), isSmooth = false, joinType = NodeJoinType.CORNER)
                        )
                    }
                    operands.clear()
                }
                "l" -> {
                    val v = popFloats(2)
                    if (v != null) {
                        curX = v[0]
                        curY = v[1]
                        currentNodes.add(
                            BezierNode(anchor = transformPt(curX, curY), isSmooth = false, joinType = NodeJoinType.CORNER)
                        )
                    }
                    operands.clear()
                }
                "c" -> {
                    val v = popFloats(6)
                    if (v != null) {
                        val hOut = transformPt(v[0], v[1])
                        val hIn = transformPt(v[2], v[3])
                        val dest = transformPt(v[4], v[5])
                        if (currentNodes.isNotEmpty()) {
                            val prev = currentNodes.removeAt(currentNodes.lastIndex)
                            currentNodes.add(prev.copy(handleOut = hOut, isSmooth = true, joinType = NodeJoinType.SMOOTH))
                        }
                        currentNodes.add(
                            BezierNode(anchor = dest, handleIn = hIn, isSmooth = true, joinType = NodeJoinType.SMOOTH)
                        )
                        curX = v[4]
                        curY = v[5]
                    }
                    operands.clear()
                }
                "v" -> {
                    val v = popFloats(4)
                    if (v != null) {
                        val hOut = transformPt(curX, curY)
                        val hIn = transformPt(v[0], v[1])
                        val dest = transformPt(v[2], v[3])
                        if (currentNodes.isNotEmpty()) {
                            val prev = currentNodes.removeAt(currentNodes.lastIndex)
                            currentNodes.add(prev.copy(handleOut = hOut, isSmooth = true, joinType = NodeJoinType.SMOOTH))
                        }
                        currentNodes.add(
                            BezierNode(anchor = dest, handleIn = hIn, isSmooth = true, joinType = NodeJoinType.SMOOTH)
                        )
                        curX = v[2]
                        curY = v[3]
                    }
                    operands.clear()
                }
                "y" -> {
                    val v = popFloats(4)
                    if (v != null) {
                        val hOut = transformPt(v[0], v[1])
                        val dest = transformPt(v[2], v[3])
                        if (currentNodes.isNotEmpty()) {
                            val prev = currentNodes.removeAt(currentNodes.lastIndex)
                            currentNodes.add(prev.copy(handleOut = hOut, isSmooth = true, joinType = NodeJoinType.SMOOTH))
                        }
                        currentNodes.add(
                            BezierNode(anchor = dest, handleIn = dest, isSmooth = true, joinType = NodeJoinType.SMOOTH)
                        )
                        curX = v[2]
                        curY = v[3]
                    }
                    operands.clear()
                }
                "re" -> {
                    val v = popFloats(4)
                    if (v != null) {
                        if (currentNodes.isEmpty() && pendingRect == null) {
                            pendingRect = RectSpec(v[0], v[1], v[2], v[3])
                        } else {
                            // Append rectangle sub-path as nodes
                            pendingRect = null
                            val pts = listOf(
                                transformPt(v[0], v[1]),
                                transformPt(v[0] + v[2], v[1]),
                                transformPt(v[0] + v[2], v[1] + v[3]),
                                transformPt(v[0], v[1] + v[3])
                            )
                            pts.forEach { pt ->
                                currentNodes.add(BezierNode(anchor = pt, isSmooth = false, joinType = NodeJoinType.CORNER))
                            }
                            currentClosed = true
                        }
                    }
                    operands.clear()
                }
                "h" -> {
                    currentClosed = true
                    operands.clear()
                }
                "f", "F", "f*" -> {
                    flushPath(doFill = true, doStroke = false)
                    operands.clear()
                }
                "S" -> {
                    flushPath(doFill = false, doStroke = true)
                    operands.clear()
                }
                "s" -> {
                    currentClosed = true
                    flushPath(doFill = false, doStroke = true)
                    operands.clear()
                }
                "B", "B*" -> {
                    flushPath(doFill = true, doStroke = true)
                    operands.clear()
                }
                "b", "b*" -> {
                    currentClosed = true
                    flushPath(doFill = true, doStroke = true)
                    operands.clear()
                }
                "n" -> {
                    pendingRect = null
                    currentNodes.clear()
                    currentClosed = false
                    operands.clear()
                }
                "Tj" -> {
                    val rawTxt = operands.lastOrNull()
                    if (rawTxt != null && rawTxt.startsWith("(") && rawTxt.endsWith(")") && rawTxt.length >= 2) {
                        val decoded = rawTxt.substring(1, rawTxt.length - 1)
                            .replace("\\(", "(")
                            .replace("\\)", ")")
                            .replace("\\\\", "\\")
                        if (decoded.isNotBlank()) {
                            val pt = transformPt(0f, 0f)
                            elements.add(
                                VectorElement(
                                    name = "AI Text ${indexOffset + elements.size + 1}",
                                    type = ShapeType.TEXT,
                                    x = pt.x.coerceIn(0f, 4000f),
                                    y = pt.y.coerceIn(0f, 4000f),
                                    text = decoded,
                                    fontSize = 48f,
                                    style = VectorStyle(fillMode = FillMode.SOLID, fillColor = gs.fillColor, strokeColor = null, strokeWidth = 0f)
                                )
                            )
                        }
                    }
                    operands.clear()
                }
                "Tm" -> {
                    val v = popFloats(6)
                    if (v != null) {
                        // Track text origin via CTM update inside BT..ET cleanly if needed
                        gs.ctm = multiplyMatrix(gs.ctm, floatArrayOf(1f, 0f, 0f, 1f, v[4], v[5]))
                    }
                    operands.clear()
                }
                "BT" -> {
                    stack.addLast(gs.copyState())
                    operands.clear()
                }
                "ET" -> {
                    if (stack.isNotEmpty()) gs = stack.removeLast()
                    operands.clear()
                }
                else -> operands.clear()
            }
        }
        return elements
    }

    private fun parsePostScriptAi(latin: String): AiImportResult {
        val bbMatch = Regex("%%(?:HiRes)?BoundingBox:\\s*(-?[0-9.]+)\\s+(-?[0-9.]+)\\s+(-?[0-9.]+)\\s+(-?[0-9.]+)")
            .find(latin)
        val x0 = bbMatch?.groupValues?.get(1)?.toFloatOrNull() ?: 0f
        val y0 = bbMatch?.groupValues?.get(2)?.toFloatOrNull() ?: 0f
        val x1 = bbMatch?.groupValues?.get(3)?.toFloatOrNull() ?: 1080f
        val y1 = bbMatch?.groupValues?.get(4)?.toFloatOrNull() ?: 1080f
        val width = max(64f, x1 - x0)
        val height = max(64f, y1 - y0)

        val elements = mutableListOf<VectorElement>()
        val operands = mutableListOf<String>()
        var fillColor = 0xFF2563EBL
        var strokeColor: Long? = 0xFF0F172AL
        var strokeWidth = 2f
        val nodes = mutableListOf<BezierNode>()
        var closed = false
        var curX = 0f
        var curY = 0f

        fun toDoc(px: Float, py: Float): Vec2 = Vec2(px - x0, height - (py - y0))
        fun popF(n: Int): List<Float>? {
            if (operands.size < n) return null
            val list = operands.takeLast(n).mapNotNull { it.toFloatOrNull() }
            if (list.size != n) return null
            repeat(n) { operands.removeAt(operands.lastIndex) }
            return list
        }

        fun flushPs(doFill: Boolean, doStroke: Boolean) {
            if (nodes.size >= 2 && (doFill || doStroke)) {
                val clean = deduplicateClosingNode(nodes, closed)
                val b = computeNodeBounds(clean)
                elements.add(
                    VectorElement(
                        name = "AI Path ${elements.size + 1}",
                        type = ShapeType.PATH,
                        x = b.left,
                        y = b.top,
                        width = b.width,
                        height = b.height,
                        nodes = clean,
                        closed = closed,
                        style = VectorStyle(
                            fillMode = if (doFill) FillMode.SOLID else FillMode.NONE,
                            fillColor = fillColor,
                            strokeColor = if (doStroke) strokeColor else null,
                            strokeWidth = if (doStroke) strokeWidth else 0f
                        )
                    )
                )
            }
            nodes.clear()
            closed = false
        }

        for (line in latin.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("%")) continue
            val tokens = tokenizePostScriptLike(trimmed)
            for (tok in tokens) {
                if (isNumberToken(tok) || tok.startsWith("/") || tok.startsWith("(")) {
                    operands.add(tok)
                    continue
                }
                when (tok) {
                    "k", "xa" -> {
                        val v = popF(4)
                        if (v != null) fillColor = cmykToArgb(v[0], v[1], v[2], v[3])
                        operands.clear()
                    }
                    "K", "Xk" -> {
                        val v = popF(4)
                        if (v != null) strokeColor = cmykToArgb(v[0], v[1], v[2], v[3])
                        operands.clear()
                    }
                    "Xa" -> {
                        val v = popF(3)
                        if (v != null) fillColor = rgbFloatsToArgb(v[0], v[1], v[2])
                        operands.clear()
                    }
                    "g" -> {
                        val v = popF(1)
                        if (v != null) fillColor = rgbFloatsToArgb(v[0], v[0], v[0])
                        operands.clear()
                    }
                    "G" -> {
                        val v = popF(1)
                        if (v != null) strokeColor = rgbFloatsToArgb(v[0], v[0], v[0])
                        operands.clear()
                    }
                    "w" -> {
                        val v = popF(1)
                        if (v != null) strokeWidth = max(0.5f, v[0])
                        operands.clear()
                    }
                    "m" -> {
                        val v = popF(2)
                        if (v != null) {
                            nodes.clear()
                            closed = false
                            curX = v[0]; curY = v[1]
                            nodes.add(BezierNode(anchor = toDoc(curX, curY), isSmooth = false, joinType = NodeJoinType.CORNER))
                        }
                        operands.clear()
                    }
                    "l", "L" -> {
                        val v = popF(2)
                        if (v != null) {
                            curX = v[0]; curY = v[1]
                            nodes.add(BezierNode(anchor = toDoc(curX, curY), isSmooth = false, joinType = NodeJoinType.CORNER))
                        }
                        operands.clear()
                    }
                    "c", "C" -> {
                        val v = popF(6)
                        if (v != null) {
                            val hOut = toDoc(v[0], v[1])
                            val hIn = toDoc(v[2], v[3])
                            val dest = toDoc(v[4], v[5])
                            if (nodes.isNotEmpty()) {
                                val prev = nodes.removeAt(nodes.lastIndex)
                                nodes.add(prev.copy(handleOut = hOut, isSmooth = true, joinType = NodeJoinType.SMOOTH))
                            }
                            nodes.add(BezierNode(anchor = dest, handleIn = hIn, isSmooth = true, joinType = NodeJoinType.SMOOTH))
                            curX = v[4]; curY = v[5]
                        }
                        operands.clear()
                    }
                    "v", "V" -> {
                        val v = popF(4)
                        if (v != null) {
                            val hOut = toDoc(curX, curY)
                            val hIn = toDoc(v[0], v[1])
                            val dest = toDoc(v[2], v[3])
                            if (nodes.isNotEmpty()) {
                                val prev = nodes.removeAt(nodes.lastIndex)
                                nodes.add(prev.copy(handleOut = hOut, isSmooth = true, joinType = NodeJoinType.SMOOTH))
                            }
                            nodes.add(BezierNode(anchor = dest, handleIn = hIn, isSmooth = true, joinType = NodeJoinType.SMOOTH))
                            curX = v[2]; curY = v[3]
                        }
                        operands.clear()
                    }
                    "y", "Y" -> {
                        val v = popF(4)
                        if (v != null) {
                            val hOut = toDoc(v[0], v[1])
                            val dest = toDoc(v[2], v[3])
                            if (nodes.isNotEmpty()) {
                                val prev = nodes.removeAt(nodes.lastIndex)
                                nodes.add(prev.copy(handleOut = hOut, isSmooth = true, joinType = NodeJoinType.SMOOTH))
                            }
                            nodes.add(BezierNode(anchor = dest, handleIn = dest, isSmooth = true, joinType = NodeJoinType.SMOOTH))
                            curX = v[2]; curY = v[3]
                        }
                        operands.clear()
                    }
                    "f", "F" -> {
                        closed = tok == "f" || closed
                        flushPs(doFill = true, doStroke = false)
                        operands.clear()
                    }
                    "s", "S" -> {
                        closed = tok == "s" || closed
                        flushPs(doFill = false, doStroke = true)
                        operands.clear()
                    }
                    "b", "B" -> {
                        closed = tok == "b" || closed
                        flushPs(doFill = true, doStroke = true)
                        operands.clear()
                    }
                    "n", "N" -> {
                        nodes.clear()
                        closed = false
                        operands.clear()
                    }
                    else -> operands.clear()
                }
            }
        }
        return AiImportResult(width, height, elements)
    }

    private data class RectSpec(val x: Float, val y: Float, val w: Float, val h: Float)
    private data class NodeBounds(val left: Float, val top: Float, val width: Float, val height: Float)

    private fun computeNodeBounds(nodes: List<BezierNode>): NodeBounds {
        if (nodes.isEmpty()) return NodeBounds(0f, 0f, 100f, 100f)
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        nodes.forEach { n ->
            listOfNotNull(n.anchor, n.handleIn, n.handleOut).forEach { p ->
                minX = min(minX, p.x)
                minY = min(minY, p.y)
                maxX = max(maxX, p.x)
                maxY = max(maxY, p.y)
            }
        }
        return NodeBounds(minX, minY, max(1f, maxX - minX), max(1f, maxY - minY))
    }

    private fun deduplicateClosingNode(nodes: List<BezierNode>, closed: Boolean): List<BezierNode> {
        if (!closed || nodes.size < 3) return nodes.toList()
        val first = nodes.first()
        val last = nodes.last()
        val dx = first.anchor.x - last.anchor.x
        val dy = first.anchor.y - last.anchor.y
        return if (dx * dx + dy * dy < 0.25f) {
            val mergedFirst = first.copy(handleIn = last.handleIn ?: first.handleIn)
            listOf(mergedFirst) + nodes.drop(1).dropLast(1)
        } else {
            nodes.toList()
        }
    }

    private fun tokenizePostScriptLike(input: String): List<String> {
        val out = mutableListOf<String>()
        var i = 0
        val n = input.length
        while (i < n) {
            val ch = input[i]
            when {
                ch.isWhitespace() -> i++
                ch == '%' -> {
                    while (i < n && input[i] != '\n' && input[i] != '\r') i++
                }
                ch == '(' -> {
                    val sb = StringBuilder("(")
                    i++
                    var depth = 1
                    while (i < n && depth > 0) {
                        val c = input[i++]
                        if (c == '\\' && i < n) {
                            sb.append(c).append(input[i++])
                        } else {
                            if (c == '(') depth++
                            else if (c == ')') depth--
                            sb.append(c)
                        }
                    }
                    out.add(sb.toString())
                }
                ch == '[' || ch == ']' -> {
                    out.add(ch.toString())
                    i++
                }
                else -> {
                    val start = i
                    while (i < n && !input[i].isWhitespace() && input[i] != '[' && input[i] != ']' && input[i] != '(' && input[i] != '%') {
                        i++
                    }
                    out.add(input.substring(start, i))
                }
            }
        }
        return out
    }

    private fun isNumberToken(tok: String): Boolean {
        if (tok.isEmpty()) return false
        return tok.toFloatOrNull() != null
    }

    private fun multiplyMatrix(a: FloatArray, b: FloatArray): FloatArray = floatArrayOf(
        a[0] * b[0] + a[2] * b[1],
        a[1] * b[0] + a[3] * b[1],
        a[0] * b[2] + a[2] * b[3],
        a[1] * b[2] + a[3] * b[3],
        a[0] * b[4] + a[2] * b[5] + a[4],
        a[1] * b[4] + a[3] * b[5] + a[5]
    )

    private fun rgbFloatsToArgb(r: Float, g: Float, b: Float): Long {
        val ri = (r.coerceIn(0f, 1f) * 255f).roundToInt()
        val gi = (g.coerceIn(0f, 1f) * 255f).roundToInt()
        val bi = (b.coerceIn(0f, 1f) * 255f).roundToInt()
        return 0xFF000000L or (ri.toLong() shl 16) or (gi.toLong() shl 8) or bi.toLong()
    }

    private fun cmykToArgb(c: Float, m: Float, y: Float, k: Float): Long {
        val cc = c.coerceIn(0f, 1f)
        val mm = m.coerceIn(0f, 1f)
        val yy = y.coerceIn(0f, 1f)
        val kk = k.coerceIn(0f, 1f)
        val r = (1f - cc) * (1f - kk)
        val g = (1f - mm) * (1f - kk)
        val b = (1f - yy) * (1f - kk)
        return rgbFloatsToArgb(r, g, b)
    }
}

object AiExporter {

    fun exportToAiBytes(doc: VectorDocument): ByteArray {
        val w = max(64f, doc.artboardWidth)
        val h = max(64f, doc.artboardHeight)
        val stream = buildPdfVectorStream(doc, w, h)
        val streamBytes = stream.toByteArray(Charsets.ISO_8859_1)

        val baos = ByteArrayOutputStream()
        val offsets = mutableListOf<Int>()

        fun writeRaw(s: String) {
            baos.write(s.toByteArray(Charsets.ISO_8859_1))
        }

        writeRaw("%PDF-1.4\n")
        baos.write(byteArrayOf('%'.code.toByte(), 0xE2.toByte(), 0xE3.toByte(), 0xCF.toByte(), 0xD3.toByte(), '\n'.code.toByte()))
        writeRaw("%%Creator: Adobe Illustrator / PixelDF v1.0.1\n")
        writeRaw("%%Title: ${doc.title.replace("\n", " ")}\n")

        // Obj 1: Catalog
        offsets.add(baos.size())
        writeRaw("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

        // Obj 2: Pages
        offsets.add(baos.size())
        writeRaw("2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n")

        // Obj 3: Page
        offsets.add(baos.size())
        writeRaw(
            "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${fmt(w)} ${fmt(h)}] " +
                "/CropBox [0 0 ${fmt(w)} ${fmt(h)}] /Contents 4 0 R " +
                "/Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n"
        )

        // Obj 4: Vector Stream
        offsets.add(baos.size())
        writeRaw("4 0 obj\n<< /Length ${streamBytes.size} >>\nstream\n")
        baos.write(streamBytes)
        writeRaw("\nendstream\nendobj\n")

        // Obj 5: Font
        offsets.add(baos.size())
        writeRaw("5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n")

        val xrefOffset = baos.size()
        writeRaw("xref\n0 ${offsets.size + 1}\n")
        writeRaw("0000000000 65535 f \n")
        for (off in offsets) {
            writeRaw(String.format(Locale.US, "%010d 00000 n \n", off))
        }
        writeRaw("trailer\n<< /Size ${offsets.size + 1} /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n")
        return baos.toByteArray()
    }

    private fun buildPdfVectorStream(doc: VectorDocument, w: Float, h: Float): String {
        val sb = StringBuilder()
        fun py(docY: Float) = h - docY

        if (!doc.transparentArtboard) {
            val (r, g, b) = argbToRgbFloats(doc.artboardBackgroundArgb)
            sb.append("q\n")
            sb.append("${fmt(r)} ${fmt(g)} ${fmt(b)} rg\n")
            sb.append("0 0 ${fmt(w)} ${fmt(h)} re f\n")
            sb.append("Q\n")
        }

        for (el in doc.elements) {
            if (!el.visible) continue
            sb.append("q\n")

            val hasFill = el.style.fillMode != FillMode.NONE && el.type != ShapeType.LINE
            val hasStroke = el.style.strokeColor != null && el.style.strokeWidth > 0f

            if (hasFill) {
                val (r, g, b) = argbToRgbFloats(el.style.fillColor)
                sb.append("${fmt(r)} ${fmt(g)} ${fmt(b)} rg\n")
            }
            if (hasStroke) {
                val (r, g, b) = argbToRgbFloats(el.style.strokeColor ?: 0xFF0F172AL)
                sb.append("${fmt(r)} ${fmt(g)} ${fmt(b)} RG\n")
                sb.append("${fmt(max(0.5f, el.style.strokeWidth))} w\n")
            }

            when (el.type) {
                ShapeType.RECTANGLE, ShapeType.IMAGE -> {
                    val left = min(el.x, el.x + el.width)
                    val top = min(el.y, el.y + el.height)
                    val rw = abs(el.width)
                    val rh = abs(el.height)
                    val bottom = h - (top + rh)
                    sb.append("${fmt(left)} ${fmt(bottom)} ${fmt(rw)} ${fmt(rh)} re\n")
                    sb.append(paintOp(hasFill, hasStroke, close = false)).append("\n")
                }

                ShapeType.ELLIPSE -> {
                    val left = min(el.x, el.x + el.width)
                    val top = min(el.y, el.y + el.height)
                    val rw = abs(el.width)
                    val rh = abs(el.height)
                    val rx = rw / 2f
                    val ry = rh / 2f
                    val cx = left + rx
                    val cy = py(top + ry)
                    val k = 0.55228475f
                    val kx = rx * k
                    val ky = ry * k
                    sb.append("${fmt(cx + rx)} ${fmt(cy)} m\n")
                    sb.append("${fmt(cx + rx)} ${fmt(cy + ky)} ${fmt(cx + kx)} ${fmt(cy + ry)} ${fmt(cx)} ${fmt(cy + ry)} c\n")
                    sb.append("${fmt(cx - kx)} ${fmt(cy + ry)} ${fmt(cx - rx)} ${fmt(cy + ky)} ${fmt(cx - rx)} ${fmt(cy)} c\n")
                    sb.append("${fmt(cx - rx)} ${fmt(cy - ky)} ${fmt(cx - kx)} ${fmt(cy - ry)} ${fmt(cx)} ${fmt(cy - ry)} c\n")
                    sb.append("${fmt(cx + kx)} ${fmt(cy - ry)} ${fmt(cx + rx)} ${fmt(cy - ky)} ${fmt(cx + rx)} ${fmt(cy)} c\n")
                    sb.append(paintOp(hasFill, hasStroke, close = true)).append("\n")
                }

                ShapeType.POLYGON, ShapeType.STAR -> {
                    val pts = buildPolyPoints(el)
                    if (pts.isNotEmpty()) {
                        sb.append("${fmt(pts[0].x)} ${fmt(py(pts[0].y))} m\n")
                        for (i in 1 until pts.size) {
                            sb.append("${fmt(pts[i].x)} ${fmt(py(pts[i].y))} l\n")
                        }
                        sb.append(paintOp(hasFill, hasStroke, close = true)).append("\n")
                    }
                }

                ShapeType.LINE, ShapeType.ARROW, ShapeType.DIMENSION -> {
                    sb.append("${fmt(el.x)} ${fmt(py(el.y))} m\n")
                    sb.append("${fmt(el.x + el.width)} ${fmt(py(el.y + el.height))} l\n")
                    sb.append("S\n")
                }

                ShapeType.PATH -> {
                    val nodes = el.nodes
                    if (nodes.size >= 2) {
                        sb.append("${fmt(nodes[0].anchor.x)} ${fmt(py(nodes[0].anchor.y))} m\n")
                        for (i in 1 until nodes.size) {
                            appendSegment(sb, nodes[i - 1], nodes[i], h)
                        }
                        if (el.closed) {
                            appendSegment(sb, nodes.last(), nodes.first(), h)
                        }
                        sb.append(paintOp(hasFill && el.closed, hasStroke || !hasFill, close = el.closed)).append("\n")
                    }
                }

                ShapeType.TEXT -> {
                    val (r, g, b) = argbToRgbFloats(el.style.fillColor)
                    val safeText = el.text
                        .replace("\\", "\\\\")
                        .replace("(", "\\(")
                        .replace(")", "\\)")
                        .lines()
                        .firstOrNull()
                        .orEmpty()
                    sb.append("BT\n")
                    sb.append("${fmt(r)} ${fmt(g)} ${fmt(b)} rg\n")
                    sb.append("/F1 ${fmt(el.fontSize)} Tf\n")
                    sb.append("1 0 0 1 ${fmt(el.x)} ${fmt(py(el.y + el.fontSize * 0.8f))} Tm\n")
                    sb.append("($safeText) Tj\n")
                    sb.append("ET\n")
                }
            }
            sb.append("Q\n")
        }
        return sb.toString()
    }

    private fun appendSegment(sb: StringBuilder, from: BezierNode, to: BezierNode, h: Float) {
        val c1 = from.handleOut
        val c2 = to.handleIn
        if (c1 == null && c2 == null) {
            sb.append("${fmt(to.anchor.x)} ${fmt(h - to.anchor.y)} l\n")
        } else {
            val p1 = c1 ?: from.anchor
            val p2 = c2 ?: to.anchor
            sb.append("${fmt(p1.x)} ${fmt(h - p1.y)} ${fmt(p2.x)} ${fmt(h - p2.y)} ${fmt(to.anchor.x)} ${fmt(h - to.anchor.y)} c\n")
        }
    }

    private fun buildPolyPoints(el: VectorElement): List<Vec2> {
        val left = min(el.x, el.x + el.width)
        val top = min(el.y, el.y + el.height)
        val rw = abs(el.width)
        val rh = abs(el.height)
        val cx = left + rw / 2f
        val cy = top + rh / 2f
        val rx = rw / 2f
        val ry = rh / 2f
        val pts = mutableListOf<Vec2>()
        if (el.type == ShapeType.POLYGON) {
            val sides = el.polygonSides.coerceIn(3, 24)
            for (i in 0 until sides) {
                val angle = -PI / 2.0 + (2.0 * PI * i / sides)
                pts.add(Vec2(cx + (rx * cos(angle)).toFloat(), cy + (ry * sin(angle)).toFloat()))
            }
        } else {
            val points = el.polygonSides.coerceIn(3, 24)
            val total = points * 2
            val innerRatio = el.starInnerRatio.coerceIn(0.15f, 0.85f)
            for (i in 0 until total) {
                val rScale = if (i % 2 == 0) 1f else innerRatio
                val angle = -PI / 2.0 + (2.0 * PI * i / total)
                pts.add(Vec2(cx + (rx * rScale * cos(angle)).toFloat(), cy + (ry * rScale * sin(angle)).toFloat()))
            }
        }
        return pts
    }

    private fun paintOp(fill: Boolean, stroke: Boolean, close: Boolean): String = when {
        fill && stroke -> if (close) "b" else "B"
        fill -> if (close) "h f" else "f"
        stroke -> if (close) "s" else "S"
        else -> "n"
    }

    private fun argbToRgbFloats(argb: Long): Triple<Float, Float, Float> {
        val r = ((argb shr 16) and 0xFFL).toFloat() / 255f
        val g = ((argb shr 8) and 0xFFL).toFloat() / 255f
        val b = (argb and 0xFFL).toFloat() / 255f
        return Triple(r, g, b)
    }

    private fun fmt(v: Float): String = String.format(Locale.US, "%.2f", v)
}
