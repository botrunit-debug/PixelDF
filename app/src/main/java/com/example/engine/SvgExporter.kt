package com.example.engine

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Camera
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.util.Xml
import com.example.model.ArrowCapStyle
import com.example.model.BezierNode
import com.example.model.BlendModeType
import com.example.model.CanvasEffects
import com.example.model.FillMode
import com.example.model.ShapeType
import com.example.model.StrokeCapStyle
import com.example.model.StrokeDashType
import com.example.model.TextAlignment
import com.example.model.Vec2
import com.example.model.VectorDocument
import com.example.model.VectorElement
import com.example.model.VectorStyle
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.io.OutputStream
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

object SvgExporter {

    fun toSvgString(doc: VectorDocument): String {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append(
            String.format(
                Locale.US,
                "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"%.0f\" height=\"%.0f\" viewBox=\"0 0 %.0f %.0f\">\n",
                doc.artboardWidth,
                doc.artboardHeight,
                doc.artboardWidth,
                doc.artboardHeight
            )
        )

        val defs = StringBuilder()
        doc.elements.filter { it.visible }.forEachIndexed { index, el ->
            when (el.style.fillMode) {
                FillMode.LINEAR_GRADIENT -> {
                    val rad = Math.toRadians(el.style.gradientAngle.toDouble())
                    val x2 = (50 + 50 * cos(rad)).roundToInt()
                    val y2 = (50 + 50 * sin(rad)).roundToInt()
                    defs.append(
                        "    <linearGradient id=\"grad_$index\" x1=\"0%\" y1=\"0%\" x2=\"$x2%\" y2=\"$y2%\">\n" +
                            "      <stop offset=\"0%\" stop-color=\"${toHexRgb(el.style.fillColor)}\" />\n" +
                            "      <stop offset=\"100%\" stop-color=\"${toHexRgb(el.style.gradientEndColor)}\" />\n" +
                            "    </linearGradient>\n"
                    )
                }
                FillMode.RADIAL_GRADIENT -> {
                    defs.append(
                        "    <radialGradient id=\"grad_$index\" cx=\"50%\" cy=\"50%\" r=\"50%\">\n" +
                            "      <stop offset=\"0%\" stop-color=\"${toHexRgb(el.style.fillColor)}\" />\n" +
                            "      <stop offset=\"100%\" stop-color=\"${toHexRgb(el.style.gradientEndColor)}\" />\n" +
                            "    </radialGradient>\n"
                    )
                }
                else -> {}
            }
        }
        if (doc.artboardGradientEndArgb != null) {
            defs.append(
                "    <linearGradient id=\"artboard_bg_grad\" x1=\"0%\" y1=\"0%\" x2=\"100%\" y2=\"100%\">\n" +
                    "      <stop offset=\"0%\" stop-color=\"${toHexRgb(doc.artboardBackgroundArgb)}\" />\n" +
                    "      <stop offset=\"100%\" stop-color=\"${toHexRgb(doc.artboardGradientEndArgb)}\" />\n" +
                    "    </linearGradient>\n"
            )
        }
        if (defs.isNotEmpty()) {
            sb.append("  <defs>\n").append(defs).append("  </defs>\n")
        }

        if (!doc.transparentArtboard) {
            val bgFill = if (doc.artboardGradientEndArgb != null) "url(#artboard_bg_grad)" else toHexRgb(doc.artboardBackgroundArgb)
            sb.append(
                String.format(
                    Locale.US,
                    "  <rect width=\"%.0f\" height=\"%.0f\" fill=\"%s\" />\n",
                    doc.artboardWidth,
                    doc.artboardHeight,
                    bgFill
                )
            )
        }

        doc.elements.filter { it.visible }.forEachIndexed { index, el ->
            val fillAttr = when (el.style.fillMode) {
                FillMode.NONE -> "none"
                FillMode.SOLID -> toHexRgb(el.style.fillColor)
                FillMode.LINEAR_GRADIENT, FillMode.RADIAL_GRADIENT -> "url(#grad_$index)"
            }
            val strokeAttr = el.style.strokeColor?.let { toHexRgb(it) } ?: "none"
            val strokeW = if (el.style.strokeColor != null) el.style.strokeWidth else 0f
            val lineCap = when (el.style.strokeCap) {
                StrokeCapStyle.ROUND -> "round"
                StrokeCapStyle.BUTT -> "butt"
                StrokeCapStyle.SQUARE -> "square"
            }
            val dashAttr = when (el.style.strokeDash) {
                StrokeDashType.SOLID -> ""
                StrokeDashType.DASHED -> String.format(Locale.US, " stroke-dasharray=\"%.1f %.1f\"", max(8f, strokeW * 2.5f), max(6f, strokeW * 1.6f))
                StrokeDashType.DOTTED -> String.format(Locale.US, " stroke-dasharray=\"1 %.1f\"", max(8f, strokeW * 2f))
                StrokeDashType.DASH_DOT -> String.format(Locale.US, " stroke-dasharray=\"%.1f %.1f 2 %.1f\"", max(10f, strokeW * 3f), max(6f, strokeW * 1.5f), max(6f, strokeW * 1.5f))
            }
            val bounds = VectorPathUtils.getBounds(el)
            val transformAttr = if (el.rotationDeg != 0f && el.type != ShapeType.PATH) {
                String.format(
                    Locale.US,
                    " transform=\"rotate(%.2f %.2f %.2f)\"",
                    el.rotationDeg,
                    bounds.centerX(),
                    bounds.centerY()
                )
            } else {
                ""
            }
            val common = String.format(
                Locale.US,
                "fill=\"%s\" stroke=\"%s\" stroke-width=\"%.2f\" stroke-linecap=\"%s\"%s opacity=\"%.2f\"%s",
                fillAttr,
                strokeAttr,
                strokeW,
                lineCap,
                dashAttr,
                el.style.opacity,
                transformAttr
            )

            when (el.type) {
                ShapeType.RECTANGLE, ShapeType.IMAGE -> {
                    val left = min(el.x, el.x + el.width)
                    val top = min(el.y, el.y + el.height)
                    val w = abs(el.width)
                    val h = abs(el.height)
                    sb.append(
                        String.format(
                            Locale.US,
                            "  <rect x=\"%.2f\" y=\"%.2f\" width=\"%.2f\" height=\"%.2f\" rx=\"%.2f\" %s />\n",
                            left, top, w, h, el.style.cornerRadius, common
                        )
                    )
                }
                ShapeType.ELLIPSE -> {
                    val cx = el.x + el.width / 2f
                    val cy = el.y + el.height / 2f
                    val rx = abs(el.width) / 2f
                    val ry = abs(el.height) / 2f
                    sb.append(
                        String.format(
                            Locale.US,
                            "  <ellipse cx=\"%.2f\" cy=\"%.2f\" rx=\"%.2f\" ry=\"%.2f\" %s />\n",
                            cx, cy, rx, ry, common
                        )
                    )
                }
                ShapeType.POLYGON -> {
                    val pts = buildPolygonPoints(el, isStar = false)
                    sb.append("  <polygon points=\"$pts\" $common />\n")
                }
                ShapeType.STAR -> {
                    val pts = buildPolygonPoints(el, isStar = true)
                    sb.append("  <polygon points=\"$pts\" $common />\n")
                }
                ShapeType.LINE, ShapeType.ARROW -> {
                    sb.append(
                        String.format(
                            Locale.US,
                            "  <line x1=\"%.2f\" y1=\"%.2f\" x2=\"%.2f\" y2=\"%.2f\" %s />\n",
                            el.x, el.y, el.x + el.width, el.y + el.height, common
                        )
                    )
                }
                ShapeType.DIMENSION -> {
                    val x2 = el.x + el.width
                    val y2 = el.y + el.height
                    val mx = (el.x + x2) / 2f
                    val my = (el.y + y2) / 2f - 10f
                    val label = VectorPathUtils.formatDimensionLabel(el)
                    sb.append(
                        String.format(
                            Locale.US,
                            "  <g opacity=\"%.2f\">\n    <line x1=\"%.2f\" y1=\"%.2f\" x2=\"%.2f\" y2=\"%.2f\" stroke=\"%s\" stroke-width=\"%.2f\" />\n    <text x=\"%.2f\" y=\"%.2f\" fill=\"%s\" font-size=\"22\" text-anchor=\"middle\" font-family=\"monospace\">%s</text>\n  </g>\n",
                            el.style.opacity, el.x, el.y, x2, y2, strokeAttr, max(2f, strokeW), mx, my, strokeAttr, label
                        )
                    )
                }
                ShapeType.TEXT -> {
                    val escaped = el.text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                    val weight = if (el.textBold) "bold" else "normal"
                    val fStyle = if (el.textItalic) "italic" else "normal"
                    val deco = if (el.textUnderline) " text-decoration=\"underline\"" else ""
                    sb.append(
                        String.format(
                            Locale.US,
                            "  <text x=\"%.2f\" y=\"%.2f\" font-size=\"%.2f\" font-family=\"sans-serif\" font-weight=\"%s\" font-style=\"%s\" letter-spacing=\"%.2f\"%s %s>%s</text>\n",
                            el.x, el.y, el.fontSize, weight, fStyle, el.textLetterSpacing, deco, common, escaped
                        )
                    )
                }
                ShapeType.PATH -> {
                    val d = nodesToSvgPathData(el.nodes, el.closed)
                    if (d.isNotBlank()) {
                        sb.append("  <path d=\"$d\" $common />\n")
                    }
                }
            }
        }
        sb.append("</svg>\n")
        return sb.toString()
    }

    private fun buildPolygonPoints(el: VectorElement, isStar: Boolean): String {
        val cx = el.x + el.width / 2f
        val cy = el.y + el.height / 2f
        val rx = abs(el.width) / 2f
        val ry = abs(el.height) / 2f
        val count = if (isStar) el.polygonSides.coerceIn(3, 16) * 2 else el.polygonSides.coerceIn(3, 24)
        return (0 until count).joinToString(" ") { i ->
            val angle = -PI / 2.0 + (2.0 * PI * i / count)
            val ratio = if (isStar && i % 2 != 0) el.starInnerRatio else 1f
            val px = cx + (rx * ratio * cos(angle)).toFloat()
            val py = cy + (ry * ratio * sin(angle)).toFloat()
            String.format(Locale.US, "%.2f,%.2f", px, py)
        }
    }

    fun nodesToSvgPathData(nodes: List<BezierNode>, closed: Boolean): String {
        if (nodes.isEmpty()) return ""
        val sb = StringBuilder()
        sb.append(String.format(Locale.US, "M %.2f %.2f", nodes[0].anchor.x, nodes[0].anchor.y))
        for (i in 1 until nodes.size) {
            appendSvgSegment(sb, nodes[i - 1], nodes[i])
        }
        if (closed && nodes.size >= 2) {
            appendSvgSegment(sb, nodes.last(), nodes.first())
            sb.append(" Z")
        }
        return sb.toString()
    }

    private fun appendSvgSegment(sb: StringBuilder, from: BezierNode, to: BezierNode) {
        val c1 = from.handleOut
        val c2 = to.handleIn
        if (c1 == null && c2 == null) {
            sb.append(String.format(Locale.US, " L %.2f %.2f", to.anchor.x, to.anchor.y))
        } else {
            val p1 = c1 ?: from.anchor
            val p2 = c2 ?: to.anchor
            sb.append(
                String.format(
                    Locale.US,
                    " C %.2f %.2f, %.2f %.2f, %.2f %.2f",
                    p1.x, p1.y, p2.x, p2.y, to.anchor.x, to.anchor.y
                )
            )
        }
    }

    fun toHexRgb(argb: Long): String {
        return String.format("#%06X", (argb and 0xFFFFFFL))
    }
}

object PngExporter {

    fun renderDocumentToBitmap(doc: VectorDocument, scale: Float = 1f): Bitmap {
        val w = (doc.artboardWidth * scale).roundToInt().coerceIn(64, 4096)
        val h = (doc.artboardHeight * scale).roundToInt().coerceIn(64, 4096)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(scale, scale)
        drawDocumentContent(canvas, doc)
        return bitmap
    }

    fun drawDocumentContent(canvas: Canvas, doc: VectorDocument) {
        val fx = doc.effects
        val colorFilter = buildEffectsColorFilter(fx)
        val needsSceneLayer = colorFilter != null || fx.rotationDeg != 0f

        if (!doc.transparentArtboard) {
            drawArtboardBackground(canvas, doc)
        }

        val sceneLayerId = if (needsSceneLayer) {
            val layerPaint = Paint().apply {
                if (colorFilter != null) this.colorFilter = colorFilter
            }
            canvas.saveLayer(0f, 0f, doc.artboardWidth, doc.artboardHeight, layerPaint)
        } else null

        if (fx.rotationDeg != 0f) {
            canvas.save()
            canvas.rotate(fx.rotationDeg, doc.artboardWidth / 2f, doc.artboardHeight / 2f)
        }

        drawElementListWithMasks(canvas, doc.elements.filter { it.visible }, null)

        if (fx.rotationDeg != 0f) {
            canvas.restore()
        }
        if (sceneLayerId != null) {
            canvas.restoreToCount(sceneLayerId)
        }

        drawCanvasOverlays(canvas, doc.artboardWidth, doc.artboardHeight, fx)
    }

    fun drawArtboardBackground(canvas: Canvas, doc: VectorDocument) {
        if (doc.artboardGradientEndArgb != null) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = if (doc.artboardRadialBg) {
                    RadialGradient(
                        doc.artboardWidth / 2f,
                        doc.artboardHeight / 2f,
                        max(doc.artboardWidth, doc.artboardHeight) * 0.72f,
                        doc.artboardBackgroundArgb.toInt(),
                        doc.artboardGradientEndArgb.toInt(),
                        Shader.TileMode.CLAMP
                    )
                } else {
                    LinearGradient(
                        0f, 0f, doc.artboardWidth, doc.artboardHeight,
                        doc.artboardBackgroundArgb.toInt(),
                        doc.artboardGradientEndArgb.toInt(),
                        Shader.TileMode.CLAMP
                    )
                }
            }
            canvas.drawRect(0f, 0f, doc.artboardWidth, doc.artboardHeight, bgPaint)
        } else {
            val bgPaint = Paint().apply {
                color = doc.artboardBackgroundArgb.toInt()
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, doc.artboardWidth, doc.artboardHeight, bgPaint)
        }
    }

    fun drawElementListWithMasks(
        canvas: Canvas,
        visibleElements: List<VectorElement>,
        draftElement: VectorElement?
    ) {
        var i = 0
        while (i < visibleElements.size) {
            val base = visibleElements[i]
            val nextMasked = visibleElements.getOrNull(i + 1)?.takeIf { it.clipToPrevious }
            if (nextMasked != null) {
                val b1 = VectorPathUtils.getBounds(base)
                val b2 = VectorPathUtils.getBounds(nextMasked)
                val union = RectF(
                    min(b1.left, b2.left) - 48f,
                    min(b1.top, b2.top) - 48f,
                    max(b1.right, b2.right) + 48f,
                    max(b1.bottom, b2.bottom) + 48f
                )
                val maskSave = canvas.saveLayer(union, null)
                drawElementOnAndroidCanvas(canvas, base)
                val srcInPaint = Paint().apply {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
                }
                val innerSave = canvas.saveLayer(union, srcInPaint)
                drawElementOnAndroidCanvas(canvas, nextMasked.copy(clipToPrevious = false))
                canvas.restoreToCount(innerSave)
                canvas.restoreToCount(maskSave)
                i += 2
            } else {
                drawElementOnAndroidCanvas(canvas, base)
                i++
            }
        }
        draftElement?.let { drawElementOnAndroidCanvas(canvas, it) }
    }

    fun drawCanvasOverlays(canvas: Canvas, w: Float, h: Float, fx: CanvasEffects) {
        if (fx.stripes > 0.01f) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFFFFF.toInt()
                alpha = (fx.stripes.coerceIn(0f, 1f) * 42).roundToInt()
                strokeWidth = 6f
            }
            val step = 28f
            var d = -h
            while (d < w + h) {
                canvas.drawLine(d, 0f, d + h, h, p)
                d += step
            }
        }
        if (fx.noise > 0.01f) {
            val p = Paint().apply {
                color = 0xFF000000.toInt()
                alpha = (fx.noise.coerceIn(0f, 1f) * 58).roundToInt()
                strokeWidth = 3f
            }
            var seed = 1337L
            val count = (fx.noise.coerceIn(0f, 1f) * 700).roundToInt()
            for (n in 0 until count) {
                seed = (seed * 1103515245L + 12345L) and 0x7FFFFFFFL
                val nx = (seed % w.toInt().coerceAtLeast(1)).toFloat()
                seed = (seed * 1103515245L + 12345L) and 0x7FFFFFFFL
                val ny = (seed % h.toInt().coerceAtLeast(1)).toFloat()
                canvas.drawPoint(nx, ny, p)
            }
        }
        if (fx.vignette > 0.01f) {
            val strength = (fx.vignette.coerceIn(0f, 1f) * 210).roundToInt()
            val vigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w / 2f, h / 2f, max(w, h) * 0.68f,
                    intArrayOf(0x00000000, (strength shl 24)),
                    floatArrayOf(0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w, h, vigPaint)
        }
    }

    private fun buildEffectsColorFilter(fx: CanvasEffects): ColorMatrixColorFilter? {
        if (abs(fx.brightness) < 0.5f && abs(fx.contrast - 1f) < 0.01f && abs(fx.saturation - 1f) < 0.01f) {
            return null
        }
        val cm = ColorMatrix()
        if (abs(fx.saturation - 1f) >= 0.01f) {
            cm.setSaturation(fx.saturation.coerceIn(0f, 2f))
        }
        val c = fx.contrast.coerceIn(0.4f, 2f)
        val b = fx.brightness.coerceIn(-100f, 100f)
        val translate = (-0.5f * c + 0.5f) * 255f + b
        val bcMatrix = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, translate,
                0f, c, 0f, 0f, translate,
                0f, 0f, c, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.postConcat(bcMatrix)
        return ColorMatrixColorFilter(cm)
    }

    private fun buildElementColorFilter(el: VectorElement): ColorMatrixColorFilter? {
        if (abs(el.layerBrightness) < 0.5f &&
            abs(el.layerContrast - 1f) < 0.01f &&
            abs(el.layerSaturation - 1f) < 0.01f &&
            abs(el.layerHue) < 0.5f
        ) return null

        val cm = ColorMatrix()
        if (abs(el.layerSaturation - 1f) >= 0.01f) {
            cm.setSaturation(el.layerSaturation.coerceIn(0f, 2f))
        }
        if (abs(el.layerHue) >= 0.5f) {
            val angle = el.layerHue * PI.toFloat() / 180f
            val cosVal = cos(angle.toDouble()).toFloat()
            val sinVal = sin(angle.toDouble()).toFloat()
            val lumR = 0.213f
            val lumG = 0.715f
            val lumB = 0.072f
            val hueMat = ColorMatrix(
                floatArrayOf(
                    lumR + cosVal * (1 - lumR) + sinVal * (-lumR), lumG + cosVal * (-lumG) + sinVal * (-lumG), lumB + cosVal * (-lumB) + sinVal * (1 - lumB), 0f, 0f,
                    lumR + cosVal * (-lumR) + sinVal * 0.143f, lumG + cosVal * (1 - lumG) + sinVal * 0.140f, lumB + cosVal * (-lumB) + sinVal * (-0.283f), 0f, 0f,
                    lumR + cosVal * (-lumR) + sinVal * (-(1 - lumR)), lumG + cosVal * (-lumG) + sinVal * lumG, lumB + cosVal * (1 - lumB) + sinVal * lumB, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            cm.postConcat(hueMat)
        }
        val c = el.layerContrast.coerceIn(0.4f, 2f)
        val b = el.layerBrightness.coerceIn(-100f, 100f)
        val translate = (-0.5f * c + 0.5f) * 255f + b
        val bcMatrix = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, translate,
                0f, c, 0f, 0f, translate,
                0f, 0f, c, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.postConcat(bcMatrix)
        return ColorMatrixColorFilter(cm)
    }

    fun drawElementOnAndroidCanvas(canvas: Canvas, el: VectorElement) {
        drawElementInternal(canvas, el, skipSecondaryEffects = false)
    }

    private fun drawElementInternal(canvas: Canvas, el: VectorElement, skipSecondaryEffects: Boolean) {
        val alphaInt = (el.style.opacity.coerceIn(0f, 1f) * 255).roundToInt()
        val bounds = VectorPathUtils.getBounds(el)

        // 1. 3D Ground Shadow beneath object
        if (!skipSecondaryEffects && el.style.shadow3dEnabled) {
            draw3dGroundShadow(canvas, bounds, el.style, alphaInt)
        }

        // 2. Vertical Reflection with smooth linear alpha fade
        if (!skipSecondaryEffects && el.style.reflectionEnabled) {
            drawReflectionPass(canvas, el, bounds)
        }

        val xferMode = toPorterDuffMode(el.style.blendMode)
        val blendLayerId = if (xferMode != null) {
            val layerPaint = Paint().apply {
                xfermode = PorterDuffXfermode(xferMode)
            }
            canvas.saveLayer(
                bounds.left - 80f,
                bounds.top - 80f,
                bounds.right + 80f,
                bounds.bottom + 80f,
                layerPaint
            )
        } else null

        val has3dRotate = abs(el.style.rotate3dX) > 0.2f || abs(el.style.rotate3dY) > 0.2f
        val needsFlip = el.style.flipHorizontal || el.style.flipVertical
        if (has3dRotate || needsFlip) {
            canvas.save()
            if (has3dRotate) {
                val cam = Camera()
                cam.save()
                cam.rotateX(el.style.rotate3dX)
                cam.rotateY(el.style.rotate3dY)
                val mat3d = Matrix()
                cam.getMatrix(mat3d)
                cam.restore()
                mat3d.preTranslate(-bounds.centerX(), -bounds.centerY())
                mat3d.postTranslate(bounds.centerX(), bounds.centerY())
                canvas.concat(mat3d)
            }
            if (needsFlip) {
                canvas.scale(
                    if (el.style.flipHorizontal) -1f else 1f,
                    if (el.style.flipVertical) -1f else 1f,
                    bounds.centerX(),
                    bounds.centerY()
                )
            }
        }

        when (el.type) {
            ShapeType.TEXT -> drawTextElement(canvas, el, bounds, alphaInt)
            ShapeType.IMAGE -> drawImageElement(canvas, el, bounds, alphaInt)
            ShapeType.DIMENSION -> drawDimensionElement(canvas, el, alphaInt)
            ShapeType.ARROW -> drawArrowElement(canvas, el, bounds, alphaInt)
            else -> drawVectorShapeElement(canvas, el, bounds, alphaInt)
        }

        if (has3dRotate || needsFlip) canvas.restore()
        if (blendLayerId != null) canvas.restoreToCount(blendLayerId)
    }

    private fun draw3dGroundShadow(canvas: Canvas, bounds: RectF, style: VectorStyle, alphaInt: Int) {
        val shadowW = max(40f, bounds.width() * 0.92f)
        val shadowH = max(14f, min(64f, bounds.height() * 0.22f))
        val cy = bounds.bottom + style.shadow3dOffsetY
        val cx = bounds.centerX()
        val rect = RectF(cx - shadowW / 2f, cy - shadowH / 2f, cx + shadowW / 2f, cy + shadowH / 2f)
        val opacity = ((style.shadow3dOpacity.coerceIn(0f, 1f) * alphaInt)).roundToInt().coerceIn(0, 255)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, max(shadowW, shadowH) / 2f,
                intArrayOf((opacity shl 24), (opacity / 3 shl 24), 0x00000000),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.save()
        canvas.scale(1f, shadowH / max(1f, shadowW), cx, cy)
        canvas.drawCircle(cx, cy, shadowW / 2f, p)
        canvas.restore()
        if (style.shadow3dBlur > 2f) {
            val soft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x00000000
                setShadowLayer(style.shadow3dBlur, 0f, 4f, (opacity shl 24))
            }
            canvas.drawOval(rect, soft)
        }
    }

    private fun drawReflectionPass(canvas: Canvas, el: VectorElement, bounds: RectF) {
        val reflTop = bounds.bottom + el.style.reflectionGap
        val reflBottom = reflTop + bounds.height()
        val layerRect = RectF(bounds.left - 48f, reflTop - 24f, bounds.right + 48f, reflBottom + 48f)
        val reflLayer = canvas.saveLayer(layerRect, null)
        canvas.save()
        val mirrorPivotY = bounds.bottom + el.style.reflectionGap / 2f
        canvas.scale(1f, -1f, bounds.centerX(), mirrorPivotY)
        val cleanEl = el.copy(
            style = el.style.copy(
                reflectionEnabled = false,
                shadow3dEnabled = false,
                dropShadow = false,
                opacity = el.style.opacity * el.style.reflectionOpacity.coerceIn(0.05f, 1f)
            )
        )
        drawElementInternal(canvas, cleanEl, skipSecondaryEffects = true)
        canvas.restore()

        val fadePaint = Paint().apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            shader = LinearGradient(
                0f, reflTop,
                0f, reflTop + bounds.height() * 0.72f,
                0xCCFFFFFF.toInt(),
                0x00FFFFFF,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(layerRect, fadePaint)
        canvas.restoreToCount(reflLayer)
    }

    private fun applyFillShader(paint: Paint, style: VectorStyle, bounds: RectF) {
        val texBmp = StudioAssetCache.getTextureBitmap(style.textureId)
        if (texBmp != null) {
            val scale = style.textureScale.coerceIn(0.25f, 4f)
            val mat = Matrix().apply {
                setScale(scale, scale)
                postTranslate(bounds.left, bounds.top)
            }
            paint.shader = BitmapShader(texBmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).apply {
                setLocalMatrix(mat)
            }
            return
        }
        when (style.fillMode) {
            FillMode.SOLID -> paint.color = style.fillColor.toInt()
            FillMode.LINEAR_GRADIENT -> {
                val rad = Math.toRadians(style.gradientAngle.toDouble())
                val r = max(bounds.width(), bounds.height()) / 2f
                paint.shader = LinearGradient(
                    bounds.centerX() - (r * cos(rad)).toFloat(),
                    bounds.centerY() - (r * sin(rad)).toFloat(),
                    bounds.centerX() + (r * cos(rad)).toFloat(),
                    bounds.centerY() + (r * sin(rad)).toFloat(),
                    style.fillColor.toInt(),
                    style.gradientEndColor.toInt(),
                    Shader.TileMode.CLAMP
                )
            }
            FillMode.RADIAL_GRADIENT -> {
                paint.shader = RadialGradient(
                    bounds.centerX(),
                    bounds.centerY(),
                    max(10f, max(bounds.width(), bounds.height()) / 2f),
                    style.fillColor.toInt(),
                    style.gradientEndColor.toInt(),
                    Shader.TileMode.CLAMP
                )
            }
            FillMode.NONE -> {}
        }
    }

    private fun buildStrokePaint(style: VectorStyle, alphaInt: Int): Paint {
        val sw = style.strokeWidth
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            color = (style.strokeColor ?: 0xFF0F172A).toInt()
            strokeWidth = sw
            strokeCap = when (style.strokeCap) {
                StrokeCapStyle.ROUND -> Paint.Cap.ROUND
                StrokeCapStyle.BUTT -> Paint.Cap.BUTT
                StrokeCapStyle.SQUARE -> Paint.Cap.SQUARE
            }
            strokeJoin = if (style.strokeCap == StrokeCapStyle.ROUND) Paint.Join.ROUND else Paint.Join.MITER
            alpha = alphaInt
            pathEffect = when (style.strokeDash) {
                StrokeDashType.SOLID -> null
                StrokeDashType.DASHED -> DashPathEffect(floatArrayOf(max(10f, sw * 2.8f), max(8f, sw * 1.6f)), 0f)
                StrokeDashType.DOTTED -> DashPathEffect(floatArrayOf(max(2f, sw * 0.4f), max(8f, sw * 2.1f)), 0f)
                StrokeDashType.DASH_DOT -> DashPathEffect(floatArrayOf(max(12f, sw * 3.2f), max(6f, sw * 1.4f), max(2f, sw * 0.4f), max(6f, sw * 1.4f)), 0f)
            }
        }
    }

    private fun drawInnerShadowClipped(canvas: Canvas, path: Path, style: VectorStyle) {
        if (!style.innerShadow) return
        val inv = Path(path).apply { fillType = Path.FillType.INVERSE_EVEN_ODD }
        canvas.save()
        canvas.clipPath(path)
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.FILL
            color = 0xFF000000.toInt()
            setShadowLayer(
                style.innerShadowRadius.coerceIn(2f, 40f),
                style.innerShadowOffsetX,
                style.innerShadowOffsetY,
                style.innerShadowColor.toInt()
            )
        }
        canvas.drawPath(inv, innerPaint)
        canvas.restore()
    }

    private fun drawEmbossPath(canvas: Canvas, path: Path, style: VectorStyle, alphaInt: Int) {
        if (!style.embossEnabled) return
        val rad = Math.toRadians(style.embossLightAngle.toDouble())
        val offset = 2.5f + style.embossIntensity * 4.5f
        val ox = (cos(rad) * offset).toFloat()
        val oy = (sin(rad) * offset).toFloat()
        val hiAlpha = (alphaInt * 0.48f * style.embossIntensity).roundToInt().coerceIn(0, 220)
        val shAlpha = (alphaInt * 0.45f * style.embossIntensity).roundToInt().coerceIn(0, 220)

        canvas.save()
        canvas.clipPath(path)
        val hiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 5f + style.embossIntensity * 4f
            color = 0xFFFFFFFF.toInt()
            alpha = hiAlpha
        }
        canvas.save()
        canvas.translate(ox, oy)
        canvas.drawPath(path, hiPaint)
        canvas.restore()

        val loPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 5f + style.embossIntensity * 4f
            color = 0xFF000000.toInt()
            alpha = shAlpha
        }
        canvas.save()
        canvas.translate(-ox, -oy)
        canvas.drawPath(path, loPaint)
        canvas.restore()
        canvas.restore()
    }

    private fun drawTextElement(canvas: Canvas, el: VectorElement, bounds: RectF, alphaInt: Int) {
        val resolvedTypeface = StudioAssetCache.resolveTypeface(
            customFontPath = el.customFontPath,
            bold = el.textBold,
            italic = el.textItalic
        )
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = el.fontSize
            typeface = resolvedTypeface
            isUnderlineText = el.textUnderline
            letterSpacing = el.textLetterSpacing * 0.05f
            alpha = alphaInt
            if (el.style.fillMode != FillMode.NONE) {
                applyFillShader(this, el.style, bounds)
            }
            if (el.style.dropShadow) {
                setShadowLayer(el.style.shadowRadius, 0f, 6f, el.style.shadowColor.toInt())
            }
        }

        canvas.save()
        if (el.rotationDeg != 0f) {
            canvas.rotate(el.rotationDeg, bounds.centerX(), bounds.centerY())
        }
        if (abs(el.textSkewX) > 0.01f) {
            canvas.translate(bounds.centerX(), bounds.centerY())
            canvas.skew(el.textSkewX.coerceIn(-0.7f, 0.7f), 0f)
            canvas.translate(-bounds.centerX(), -bounds.centerY())
        }

        val lines = el.text.split("\n").ifEmpty { listOf("") }
        val lineHeight = el.fontSize * el.textLineSpacing.coerceIn(0.8f, 2.2f)
        val maxLineW = max(40f, lines.maxOfOrNull { textPaint.measureText(it) } ?: 80f)

        el.textBgColor?.let { bgCol ->
            val padX = el.textBgPaddingH.coerceAtLeast(8f) + el.textPaddingH
            val padTop = el.fontSize * 0.85f + el.textBgPaddingV
            val padBottom = el.fontSize * 0.25f + el.textBgPaddingV + (lines.size - 1) * lineHeight
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = bgCol.toInt()
                alpha = alphaInt
            }
            canvas.drawRoundRect(
                el.x - padX,
                el.y - padTop,
                el.x + maxLineW + padX,
                el.y + padBottom,
                el.textBgCornerRadius,
                el.textBgCornerRadius,
                bgPaint
            )
        }

        if (abs(el.textCurveAmount) > 1.5f) {
            val singleLine = el.text.replace("\n", " ")
            val textWidth = max(60f, textPaint.measureText(singleLine))
            val sweepDeg = (el.textCurveAmount / 100f) * 220f
            val sweepRad = Math.toRadians(abs(sweepDeg).toDouble()).toFloat().coerceAtLeast(0.15f)
            val radius = (textWidth / sweepRad).coerceIn(80f, 1600f)
            val centerX = el.x + textWidth / 2f
            val centerY = if (sweepDeg > 0f) el.y + radius else el.y - radius
            val arcRect = RectF(centerX - radius, centerY - radius, centerX + radius, centerY + radius)
            val arcPath = Path().apply {
                val startAngle = if (sweepDeg > 0f) -90f - sweepDeg / 2f else 90f - sweepDeg / 2f
                addArc(arcRect, startAngle, sweepDeg)
            }
            val centeredPaint = Paint(textPaint).apply { textAlign = Paint.Align.CENTER }

            drawTextExtrusion(canvas, singleLine, 0f, 0f, centeredPaint, el, arcPath)
            if (el.style.strokeColor != null && el.style.strokeWidth > 0f) {
                val strokePaint = buildStrokePaint(el.style, alphaInt).apply {
                    textSize = el.fontSize
                    typeface = resolvedTypeface
                    letterSpacing = el.textLetterSpacing * 0.05f
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawTextOnPath(singleLine, arcPath, 0f, 0f, strokePaint)
            }
            if (el.style.fillMode != FillMode.NONE) {
                canvas.drawTextOnPath(singleLine, arcPath, 0f, 0f, centeredPaint)
            }
        } else {
            lines.forEachIndexed { idx, line ->
                val lineY = el.y + idx * lineHeight
                val lineW = textPaint.measureText(line)
                val lineX = when (el.textAlign) {
                    TextAlignment.LEFT -> el.x
                    TextAlignment.CENTER -> el.x + (maxLineW - lineW) / 2f
                    TextAlignment.RIGHT -> el.x + (maxLineW - lineW)
                }

                drawTextExtrusion(canvas, line, lineX, lineY, textPaint, el, null)

                if (el.style.strokeColor != null && el.style.strokeWidth > 0f) {
                    val strokePaint = buildStrokePaint(el.style, alphaInt).apply {
                        textSize = el.fontSize
                        typeface = resolvedTypeface
                        isUnderlineText = el.textUnderline
                        letterSpacing = el.textLetterSpacing * 0.05f
                    }
                    canvas.drawText(line, lineX, lineY, strokePaint)
                }
                if (el.style.fillMode != FillMode.NONE) {
                    canvas.drawText(line, lineX, lineY, textPaint)
                }

                if (el.style.innerShadow || el.style.embossEnabled) {
                    val textPath = Path()
                    textPaint.getTextPath(line, 0, line.length, lineX, lineY, textPath)
                    drawInnerShadowClipped(canvas, textPath, el.style)
                    drawEmbossPath(canvas, textPath, el.style, alphaInt)
                }
            }
        }
        canvas.restore()
    }

    private fun drawTextExtrusion(
        canvas: Canvas,
        line: String,
        x: Float,
        y: Float,
        basePaint: Paint,
        el: VectorElement,
        arcPath: Path?
    ) {
        val depthSteps = el.textDepth3D.roundToInt().coerceIn(0, 28)
        if (depthSteps <= 0) return
        val depthPaint = Paint(basePaint).apply {
            shader = null
            clearShadowLayer()
            color = el.textDepth3DColor.toInt()
            alpha = (el.style.opacity.coerceIn(0f, 1f) * 235).roundToInt()
        }
        for (step in depthSteps downTo 1) {
            val offset = step * 1.4f
            if (arcPath != null) {
                canvas.drawTextOnPath(line, arcPath, offset * 0.5f, offset, depthPaint)
            } else {
                canvas.drawText(line, x + offset * 0.5f, y + offset, depthPaint)
            }
        }
    }

    private fun drawImageElement(canvas: Canvas, el: VectorElement, bounds: RectF, alphaInt: Int) {
        val path = VectorPathUtils.buildPath(el)
        val bmp = StudioAssetCache.getProcessedImageBitmap(
            path = el.imageFilePath,
            eraseColorArgb = el.eraseColorArgb,
            tolerance = el.eraseTolerance,
            edgeFlood = el.bgRemoveEdgeFlood,
            feather = el.bgRemoveFeather
        )
        val imgFilter = buildElementColorFilter(el)
        canvas.save()
        if (el.rotationDeg != 0f) {
            canvas.rotate(el.rotationDeg, bounds.centerX(), bounds.centerY())
        }
        canvas.clipPath(path)
        if (bmp != null) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = alphaInt
                if (imgFilter != null) colorFilter = imgFilter
            }
            val cl = el.cropLeft.coerceIn(0f, 0.9f)
            val ct = el.cropTop.coerceIn(0f, 0.9f)
            val cr = el.cropRight.coerceIn(cl + 0.05f, 1f)
            val cb = el.cropBottom.coerceIn(ct + 0.05f, 1f)
            val src = android.graphics.Rect(
                (bmp.width * cl).roundToInt().coerceIn(0, bmp.width - 1),
                (bmp.height * ct).roundToInt().coerceIn(0, bmp.height - 1),
                (bmp.width * cr).roundToInt().coerceIn(1, bmp.width),
                (bmp.height * cb).roundToInt().coerceIn(1, bmp.height)
            )
            val dst = RectF(
                min(el.x, el.x + el.width),
                min(el.y, el.y + el.height),
                max(el.x, el.x + el.width),
                max(el.y, el.y + el.height)
            )
            canvas.drawBitmap(bmp, src, dst, paint)
        } else {
            val fallback = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFCBD5E1.toInt()
                alpha = alphaInt
            }
            canvas.drawPath(path, fallback)
        }
        canvas.restore()

        if (el.style.strokeColor != null && el.style.strokeWidth > 0f) {
            val strokePaint = buildStrokePaint(el.style, alphaInt)
            canvas.drawPath(path, strokePaint)
        }
    }

    private fun drawArrowElement(canvas: Canvas, el: VectorElement, bounds: RectF, alphaInt: Int) {
        val start = Vec2(el.x, el.y)
        val end = Vec2(el.x + el.width, el.y + el.height)
        val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble()).toFloat()

        canvas.save()
        if (el.rotationDeg != 0f) {
            canvas.rotate(el.rotationDeg, bounds.centerX(), bounds.centerY())
        }
        val strokeCol = el.style.strokeColor ?: el.style.fillColor
        val shaftPaint = buildStrokePaint(
            el.style.copy(strokeColor = strokeCol, strokeWidth = max(4f, el.style.strokeWidth)),
            alphaInt
        )
        if (el.style.dropShadow) {
            shaftPaint.setShadowLayer(el.style.shadowRadius, 0f, 6f, el.style.shadowColor.toInt())
        }
        canvas.drawLine(start.x, start.y, end.x, end.y, shaftPaint)

        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = strokeCol.toInt()
            alpha = alphaInt
        }
        if (el.arrowEndStyle != ArrowCapStyle.NONE) {
            val endHead = VectorPathUtils.buildArrowHeadPath(end, angle, el.arrowHeadSize, el.arrowEndStyle)
            canvas.drawPath(endHead, headPaint)
        }
        if (el.arrowBeginStyle != ArrowCapStyle.NONE) {
            val beginHead = VectorPathUtils.buildArrowHeadPath(start, angle + PI.toFloat(), el.arrowHeadSize, el.arrowBeginStyle)
            canvas.drawPath(beginHead, headPaint)
        }
        canvas.restore()
    }

    private fun drawDimensionElement(canvas: Canvas, el: VectorElement, alphaInt: Int) {
        val x1 = el.x
        val y1 = el.y
        val x2 = el.x + el.width
        val y2 = el.y + el.height
        val color = (el.style.strokeColor ?: 0xFF0F172A).toInt()
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(2f, el.style.strokeWidth)
            this.color = color
            alpha = alphaInt
        }
        canvas.drawLine(x1, y1, x2, y2, linePaint)
        val dx = x2 - x1
        val dy = y2 - y1
        val len = hypot(dx, dy).coerceAtLeast(1f)
        val nx = -dy / len * 14f
        val ny = dx / len * 14f
        canvas.drawLine(x1 - nx, y1 - ny, x1 + nx, y1 + ny, linePaint)
        canvas.drawLine(x2 - nx, y2 - ny, x2 + nx, y2 + ny, linePaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 24f
            typeface = Typeface.MONOSPACE
            this.color = color
            textAlign = Paint.Align.CENTER
            alpha = alphaInt
        }
        canvas.drawText(
            VectorPathUtils.formatDimensionLabel(el),
            (x1 + x2) / 2f,
            (y1 + y2) / 2f - 14f,
            labelPaint
        )
    }

    private fun drawVectorShapeElement(canvas: Canvas, el: VectorElement, bounds: RectF, alphaInt: Int) {
        val path = VectorPathUtils.buildPath(el)
        if ((el.style.fillMode != FillMode.NONE || el.style.textureId != null) && el.type != ShapeType.LINE) {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                applyFillShader(this, el.style, bounds)
                alpha = alphaInt
                if (el.style.dropShadow) {
                    setShadowLayer(el.style.shadowRadius, 0f, 8f, el.style.shadowColor.toInt())
                }
            }
            canvas.drawPath(path, fillPaint)
            drawInnerShadowClipped(canvas, path, el.style)
            drawEmbossPath(canvas, path, el.style, alphaInt)
        }

        if (el.style.strokeColor != null && el.style.strokeWidth > 0f) {
            val strokePaint = buildStrokePaint(el.style, alphaInt)
            canvas.drawPath(path, strokePaint)
        }
    }

    private fun toPorterDuffMode(mode: BlendModeType): PorterDuff.Mode? = when (mode) {
        BlendModeType.NORMAL -> null
        BlendModeType.MULTIPLY -> PorterDuff.Mode.MULTIPLY
        BlendModeType.SCREEN -> PorterDuff.Mode.SCREEN
        BlendModeType.OVERLAY -> PorterDuff.Mode.OVERLAY
        BlendModeType.DARKEN -> PorterDuff.Mode.DARKEN
        BlendModeType.LIGHTEN -> PorterDuff.Mode.LIGHTEN
    }
}

object PdfExporter {
    fun exportDocumentToPdf(doc: VectorDocument, out: OutputStream) {
        val pdf = PdfDocument()
        val pageW = doc.artboardWidth.roundToInt().coerceIn(200, 4096)
        val pageH = doc.artboardHeight.roundToInt().coerceIn(200, 4096)
        val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
        val page = pdf.startPage(pageInfo)
        PngExporter.drawDocumentContent(page.canvas, doc)
        pdf.finishPage(page)
        pdf.writeTo(out)
        pdf.close()
    }
}

object SvgImporter {
    fun importFromStream(stream: InputStream): List<VectorElement> {
        val elements = mutableListOf<VectorElement>()
        try {
            val parser = Xml.newPullParser()
            parser.setInput(stream, null)
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    val tag = parser.name?.lowercase(Locale.US)
                    val fillHex = parser.getAttributeValue(null, "fill")
                    val strokeHex = parser.getAttributeValue(null, "stroke")
                    val strokeW = parser.getAttributeValue(null, "stroke-width")?.toFloatOrNull() ?: 3f
                    val fillColor = parseColor(fillHex)
                    val strokeColor = parseColor(strokeHex)
                    val style = VectorStyle(
                        fillMode = if (fillHex == "none") FillMode.NONE else FillMode.SOLID,
                        fillColor = fillColor ?: 0xFF2563EB,
                        strokeColor = if (strokeHex == "none") null else strokeColor,
                        strokeWidth = strokeW
                    )
                    when (tag) {
                        "rect" -> {
                            val x = attrFloat(parser, "x")
                            val y = attrFloat(parser, "y")
                            val w = attrFloat(parser, "width", 120f)
                            val h = attrFloat(parser, "height", 120f)
                            val rx = attrFloat(parser, "rx", 0f)
                            elements.add(
                                VectorElement(
                                    name = "SVG Rect ${elements.size + 1}",
                                    type = ShapeType.RECTANGLE,
                                    x = x, y = y, width = w, height = h,
                                    style = style.copy(cornerRadius = rx)
                                )
                            )
                        }
                        "circle" -> {
                            val cx = attrFloat(parser, "cx")
                            val cy = attrFloat(parser, "cy")
                            val r = attrFloat(parser, "r", 60f)
                            elements.add(
                                VectorElement(
                                    name = "SVG Circle ${elements.size + 1}",
                                    type = ShapeType.ELLIPSE,
                                    x = cx - r, y = cy - r, width = r * 2f, height = r * 2f,
                                    style = style
                                )
                            )
                        }
                        "ellipse" -> {
                            val cx = attrFloat(parser, "cx")
                            val cy = attrFloat(parser, "cy")
                            val rx = attrFloat(parser, "rx", 80f)
                            val ry = attrFloat(parser, "ry", 50f)
                            elements.add(
                                VectorElement(
                                    name = "SVG Ellipse ${elements.size + 1}",
                                    type = ShapeType.ELLIPSE,
                                    x = cx - rx, y = cy - ry, width = rx * 2f, height = ry * 2f,
                                    style = style
                                )
                            )
                        }
                        "line" -> {
                            val x1 = attrFloat(parser, "x1")
                            val y1 = attrFloat(parser, "y1")
                            val x2 = attrFloat(parser, "x2", 100f)
                            val y2 = attrFloat(parser, "y2", 100f)
                            elements.add(
                                VectorElement(
                                    name = "SVG Line ${elements.size + 1}",
                                    type = ShapeType.LINE,
                                    x = x1, y = y1, width = x2 - x1, height = y2 - y1,
                                    style = style.copy(fillMode = FillMode.NONE, strokeColor = strokeColor ?: 0xFF0F172A)
                                )
                            )
                        }
                        "polygon", "polyline" -> {
                            val ptsAttr = parser.getAttributeValue(null, "points") ?: ""
                            val nums = Regex("-?[0-9]+(?:\\.[0-9]+)?").findAll(ptsAttr).mapNotNull { it.value.toFloatOrNull() }.toList()
                            val nodes = mutableListOf<BezierNode>()
                            for (i in 0 until nums.size - 1 step 2) {
                                nodes.add(BezierNode(anchor = Vec2(nums[i], nums[i + 1]), isSmooth = false))
                            }
                            if (nodes.size >= 2) {
                                elements.add(
                                    VectorElement(
                                        name = "SVG Poly ${elements.size + 1}",
                                        type = ShapeType.PATH,
                                        nodes = nodes,
                                        closed = tag == "polygon",
                                        style = style
                                    )
                                )
                            }
                        }
                        "path" -> {
                            val d = parser.getAttributeValue(null, "d") ?: ""
                            val (nodes, closed) = parseSimpleSvgPath(d)
                            if (nodes.isNotEmpty()) {
                                elements.add(
                                    VectorElement(
                                        name = "SVG Path ${elements.size + 1}",
                                        type = ShapeType.PATH,
                                        nodes = nodes,
                                        closed = closed,
                                        style = style
                                    )
                                )
                            }
                        }
                    }
                }
                event = parser.next()
            }
        } catch (_: Exception) {
        }
        return elements
    }

    private fun parseSimpleSvgPath(d: String): Pair<List<BezierNode>, Boolean> {
        val tokens = Regex("[MmLlHhVvCcZz]|-?[0-9]+(?:\\.[0-9]+)?").findAll(d).map { it.value }.toList()
        val nodes = mutableListOf<BezierNode>()
        var closed = false
        var idx = 0
        var cmd = 'M'
        var currX = 0f
        var currY = 0f

        fun nextFloat(): Float? = tokens.getOrNull(idx)?.toFloatOrNull()?.also { idx++ }

        while (idx < tokens.size) {
            val t = tokens[idx]
            if (t.length == 1 && t[0].isLetter()) {
                cmd = t[0]
                idx++
                if (cmd == 'Z' || cmd == 'z') {
                    closed = true
                }
                continue
            }
            when (cmd) {
                'M', 'm' -> {
                    val x = nextFloat() ?: break
                    val y = nextFloat() ?: break
                    currX = if (cmd == 'm') currX + x else x
                    currY = if (cmd == 'm') currY + y else y
                    nodes.add(BezierNode(anchor = Vec2(currX, currY), isSmooth = false))
                    cmd = if (cmd == 'm') 'l' else 'L'
                }
                'L', 'l' -> {
                    val x = nextFloat() ?: break
                    val y = nextFloat() ?: break
                    currX = if (cmd == 'l') currX + x else x
                    currY = if (cmd == 'l') currY + y else y
                    nodes.add(BezierNode(anchor = Vec2(currX, currY), isSmooth = false))
                }
                'H', 'h' -> {
                    val x = nextFloat() ?: break
                    currX = if (cmd == 'h') currX + x else x
                    nodes.add(BezierNode(anchor = Vec2(currX, currY), isSmooth = false))
                }
                'V', 'v' -> {
                    val y = nextFloat() ?: break
                    currY = if (cmd == 'v') currY + y else y
                    nodes.add(BezierNode(anchor = Vec2(currX, currY), isSmooth = false))
                }
                'C', 'c' -> {
                    val x1 = nextFloat() ?: break
                    val y1 = nextFloat() ?: break
                    val x2 = nextFloat() ?: break
                    val y2 = nextFloat() ?: break
                    val x = nextFloat() ?: break
                    val y = nextFloat() ?: break
                    val ax1 = if (cmd == 'c') currX + x1 else x1
                    val ay1 = if (cmd == 'c') currY + y1 else y1
                    val ax2 = if (cmd == 'c') currX + x2 else x2
                    val ay2 = if (cmd == 'c') currY + y2 else y2
                    val ax = if (cmd == 'c') currX + x else x
                    val ay = if (cmd == 'c') currY + y else y
                    if (nodes.isNotEmpty()) {
                        val last = nodes.removeAt(nodes.lastIndex)
                        nodes.add(last.copy(handleOut = Vec2(ax1, ay1)))
                    }
                    nodes.add(BezierNode(anchor = Vec2(ax, ay), handleIn = Vec2(ax2, ay2)))
                    currX = ax
                    currY = ay
                }
                else -> idx++
            }
        }
        return nodes to closed
    }

    private fun attrFloat(parser: XmlPullParser, name: String, default: Float = 0f): Float {
        return parser.getAttributeValue(null, name)?.replace("px", "")?.toFloatOrNull() ?: default
    }

    private fun parseColor(raw: String?): Long? {
        if (raw.isNullOrBlank() || raw == "none" || raw.startsWith("url(")) return null
        return try {
            val parsed = android.graphics.Color.parseColor(raw.trim())
            parsed.toLong() and 0xFFFFFFFFL
        } catch (_: Exception) {
            null
        }
    }
}
