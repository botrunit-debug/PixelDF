package com.example.engine

import kotlin.math.roundToInt

enum class CanvasUnit(val label: String, val suffix: String) {
    PX("Pixels", "px"),
    IN("Inches", "in"),
    CM("CM", "cm"),
    M("Meters", "m")
}

enum class CanvasPaperFormat(
    val label: String,
    val widthInches: Float?,
    val heightInches: Float?,
    val fixedWidthPx: Float? = null,
    val fixedHeightPx: Float? = null
) {
    SQUARE("1:1 Square", null, null, 1080f, 1080f),
    A4("A4", 8.27f, 11.69f),
    A3("A3", 11.69f, 16.54f),
    LETTER("Letter", 8.5f, 11.0f),
    HD_16_9("16:9 HD", null, null, 1280f, 720f),
    STORY_9_16("9:16 Story", null, null, 1080f, 1920f),
    CUSTOM("Custom", null, null)
}

object CanvasUnitConverter {
    private const val CM_PER_INCH = 2.54f
    private const val M_PER_INCH = 0.0254f

    fun toPixels(value: Float, unit: CanvasUnit, dpi: Float = 150f): Float {
        val safeValue = value.coerceAtLeast(0.01f)
        val safeDpi = dpi.coerceIn(72f, 300f)
        val px = when (unit) {
            CanvasUnit.PX -> safeValue
            CanvasUnit.IN -> safeValue * safeDpi
            CanvasUnit.CM -> (safeValue / CM_PER_INCH) * safeDpi
            CanvasUnit.M -> (safeValue / M_PER_INCH) * safeDpi
        }
        return px.coerceIn(128f, 4096f)
    }

    fun fromPixels(px: Float, unit: CanvasUnit, dpi: Float = 150f): Float {
        val safeDpi = dpi.coerceIn(72f, 300f)
        return when (unit) {
            CanvasUnit.PX -> px
            CanvasUnit.IN -> px / safeDpi
            CanvasUnit.CM -> (px / safeDpi) * CM_PER_INCH
            CanvasUnit.M -> (px / safeDpi) * M_PER_INCH
        }
    }

    fun formatValue(px: Float, unit: CanvasUnit, dpi: Float = 150f): String {
        val v = fromPixels(px, unit, dpi)
        return when (unit) {
            CanvasUnit.PX -> v.roundToInt().toString()
            CanvasUnit.IN, CanvasUnit.CM -> String.format(java.util.Locale.US, "%.2f", v)
            CanvasUnit.M -> String.format(java.util.Locale.US, "%.3f", v)
        }
    }

    fun presetPixels(format: CanvasPaperFormat, dpi: Float = 150f): Pair<Float, Float>? {
        if (format.fixedWidthPx != null && format.fixedHeightPx != null) {
            return format.fixedWidthPx to format.fixedHeightPx
        }
        val wi = format.widthInches ?: return null
        val hi = format.heightInches ?: return null
        return toPixels(wi, CanvasUnit.IN, dpi).roundToInt().toFloat() to
            toPixels(hi, CanvasUnit.IN, dpi).roundToInt().toFloat()
    }
}
