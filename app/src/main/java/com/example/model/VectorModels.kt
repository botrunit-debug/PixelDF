package com.example.model

import com.squareup.moshi.JsonClass
import java.util.UUID

@JsonClass(generateAdapter = true)
data class Vec2(
    val x: Float,
    val y: Float
) {
    operator fun plus(other: Vec2) = Vec2(x + other.x, y + other.y)
    operator fun minus(other: Vec2) = Vec2(x - other.x, y - other.y)
    operator fun times(scalar: Float) = Vec2(x * scalar, y * scalar)
}

enum class NodeJoinType(val label: String) {
    CORNER("Corner"),
    SMOOTH("Smooth"),
    SYMMETRIC("Symmetric"),
    ASYMMETRIC("Asymmetric")
}

@JsonClass(generateAdapter = true)
data class BezierNode(
    val id: String = UUID.randomUUID().toString(),
    val anchor: Vec2,
    val handleIn: Vec2? = null,
    val handleOut: Vec2? = null,
    val isSmooth: Boolean = true,
    val joinType: NodeJoinType = if (isSmooth) NodeJoinType.SMOOTH else NodeJoinType.CORNER
)

enum class FillMode {
    NONE,
    SOLID,
    LINEAR_GRADIENT,
    RADIAL_GRADIENT
}

enum class BlendModeType(val label: String) {
    NORMAL("Normal"),
    MULTIPLY("Multiply"),
    SCREEN("Screen"),
    OVERLAY("Overlay"),
    DARKEN("Darken"),
    LIGHTEN("Lighten")
}

enum class StrokeDashType(val label: String) {
    SOLID("Solid"),
    DASHED("Dashed"),
    DOTTED("Dotted"),
    DASH_DOT("Dash-Dot")
}

enum class StrokeCapStyle(val label: String) {
    ROUND("Round"),
    BUTT("Butt"),
    SQUARE("Square")
}

enum class TextAlignment(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

enum class ArrowCapStyle(val label: String) {
    NONE("None"),
    TRIANGLE("Triangle"),
    BARBED("Barbed"),
    DIAMOND("Diamond"),
    CIRCLE("Circle")
}

@JsonClass(generateAdapter = true)
data class VectorStyle(
    val fillMode: FillMode = FillMode.SOLID,
    val fillColor: Long = 0xFF2563EB,
    val gradientEndColor: Long = 0xFF06D6A0,
    val gradientAngle: Float = 45f,
    val strokeColor: Long? = 0xFF0F172A,
    val strokeWidth: Float = 4f,
    val opacity: Float = 1f,
    val cornerRadius: Float = 24f,
    val dropShadow: Boolean = false,
    val shadowRadius: Float = 18f,
    val shadowColor: Long = 0x88000000,
    val strokeCapRound: Boolean = true,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val blendMode: BlendModeType = BlendModeType.NORMAL,
    // Illustrator & PixelLab Pro Style Extensions (all defaulted for safe Room JSON compatibility)
    val strokeDash: StrokeDashType = StrokeDashType.SOLID,
    val strokeCap: StrokeCapStyle = StrokeCapStyle.ROUND,
    val innerShadow: Boolean = false,
    val innerShadowRadius: Float = 12f,
    val innerShadowColor: Long = 0xAA000000,
    val innerShadowOffsetX: Float = 3f,
    val innerShadowOffsetY: Float = 4f,
    val embossEnabled: Boolean = false,
    val embossLightAngle: Float = 45f,
    val embossIntensity: Float = 0.7f,
    val textureId: String? = null,
    val textureScale: Float = 1f,
    val rotate3dX: Float = 0f,
    val rotate3dY: Float = 0f,
    val shadow3dEnabled: Boolean = false,
    val shadow3dOpacity: Float = 0.5f,
    val shadow3dBlur: Float = 18f,
    val shadow3dOffsetY: Float = 26f,
    val reflectionEnabled: Boolean = false,
    val reflectionOpacity: Float = 0.42f,
    val reflectionGap: Float = 12f
)

enum class ShapeType {
    PATH,
    RECTANGLE,
    ELLIPSE,
    POLYGON,
    STAR,
    LINE,
    ARROW,
    TEXT,
    DIMENSION,
    IMAGE
}

@JsonClass(generateAdapter = true)
data class VectorElement(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: ShapeType,
    val x: Float = 0f,
    val y: Float = 0f,
    val width: Float = 200f,
    val height: Float = 200f,
    val rotationDeg: Float = 0f,
    val nodes: List<BezierNode> = emptyList(),
    val closed: Boolean = false,
    val polygonSides: Int = 6,
    val starInnerRatio: Float = 0.45f,
    val text: String = "New Text",
    val fontSize: Float = 72f,
    val textBold: Boolean = false,
    val textItalic: Boolean = false,
    val textLetterSpacing: Float = 0f,
    val textLineSpacing: Float = 1.15f,
    val textBgColor: Long? = null,
    val textCurveAmount: Float = 0f,
    val textDepth3D: Float = 0f,
    val textDepth3DColor: Long = 0xFF0F172A,
    val textSkewX: Float = 0f,
    val customFontPath: String? = null,
    val customFontName: String? = null,
    val imageFilePath: String? = null,
    val clipToPrevious: Boolean = false,
    val style: VectorStyle = VectorStyle(),
    val visible: Boolean = true,
    val locked: Boolean = false,
    // New PixelLab + Illustrator Properties (safe defaults)
    val textAlign: TextAlignment = TextAlignment.LEFT,
    val textBgPaddingH: Float = 24f,
    val textBgPaddingV: Float = 14f,
    val textBgCornerRadius: Float = 20f,
    val textPaddingH: Float = 0f,
    val arrowBeginStyle: ArrowCapStyle = ArrowCapStyle.NONE,
    val arrowEndStyle: ArrowCapStyle = ArrowCapStyle.TRIANGLE,
    val arrowHeadSize: Float = 38f,
    val eraseColorArgb: Long? = null,
    val eraseTolerance: Float = 0.18f,
    val bgRemoveEdgeFlood: Boolean = true,
    val bgRemoveFeather: Float = 0.35f,
    val layerBrightness: Float = 0f,
    val layerContrast: Float = 1f,
    val layerSaturation: Float = 1f,
    val layerHue: Float = 0f,
    val cropLeft: Float = 0f,
    val cropTop: Float = 0f,
    val cropRight: Float = 1f,
    val cropBottom: Float = 1f,
    val textUnderline: Boolean = false
)

@JsonClass(generateAdapter = true)
data class CanvasEffects(
    val rotationDeg: Float = 0f,
    val vignette: Float = 0f,
    val noise: Float = 0f,
    val stripes: Float = 0f,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f
)

@JsonClass(generateAdapter = true)
data class VectorDocument(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Default",
    val artboardWidth: Float = 1080f,
    val artboardHeight: Float = 1080f,
    val artboardBackgroundArgb: Long = 0xFFFFFFFF,
    val artboardGradientEndArgb: Long? = null,
    val artboardRadialBg: Boolean = false,
    val transparentArtboard: Boolean = false,
    val effects: CanvasEffects = CanvasEffects(),
    val elements: List<VectorElement> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
)

enum class EditorTool(
    val label: String,
    val shortHint: String
) {
    SELECT("Select", "Tap object to edit, double-tap text, drag corners to scale, arc to rotate"),
    NODE_EDIT("Direct Select", "Tap path to move anchors & handles, long-press node for join menu"),
    PEN("Pen", "Tap for corner, tap+drag for smooth handles, double-tap last or tap first to close"),
    CONVERT_ANCHOR("Convert", "Tap node to toggle Corner/Smooth, drag node to pull handles"),
    SMOOTH_PATH("Smooth", "Drag across path nodes to auto-smooth curves"),
    ERASE_PATH("Path Eraser", "Tap or drag over a path segment to erase & split"),
    PENCIL("Draw", "Draw smoothly — auto-fits clean Bezier curves"),
    RECTANGLE("Rect", "Drag or tap to add rounded rectangle"),
    ELLIPSE("Circle", "Drag or tap to add circle or ellipse"),
    POLYGON("Poly", "Drag or tap to add regular polygon"),
    STAR("Star", "Drag or tap to add crisp multi-point star"),
    LINE("Line", "Drag between points for a vector line"),
    ARROW("Arrow", "Drag between two points for a parametric arrow"),
    TEXT("Text", "Tap artboard to place editable typography"),
    DIMENSION("Measure", "Drag between two points for dimension callout"),
    HAND("Pan", "Drag to pan, pinch anywhere to zoom"),
    SHAPE_BUILDER("Shape Builder", "Drag across regions to merge, Delete mode removes, long-press to color")
}

enum class StudioDockTab(val label: String) {
    LAYERS("Layers"),
    TEXT("Text"),
    SHAPES("Shapes"),
    EFFECTS("Effects"),
    PROJECTS("Projects")
}

enum class InlineInspectorPanel {
    NONE,
    COLOR,
    GRADIENT,
    STROKE,
    SHADOW,
    OPACITY,
    RADIUS_SHAPE,
    POSITION_NUDGE,
    ALIGN,
    ROTATE_FLIP,
    TRANSFORM_NUMERIC,
    TEXT_STYLES,
    TEXT_FORMAT,
    TEXT_BG,
    TEXT_FONT,
    TEXT_CURVE,
    TEXT_TEXTURE,
    TEXT_3D_PERSPECTIVE,
    ROTATE_3D,
    EMBOSS_INNER,
    SHADOW_3D_REFLECT,
    BLEND_MASK,
    STICKERS,
    SHAPE_LIBRARY,
    ARROW_PROPS,
    IMAGE_ADJUST,
    IMAGE_CROP,
    ERASE_COLOR,
    CANVAS_SIZE,
    CANVAS_BG,
    CANVAS_FX,
    BOOLEAN_OPS,
    GRID_SETTINGS
}

enum class BooleanOp(val label: String) {
    UNION("Union"),
    SUBTRACT("Subtract"),
    INTERSECT("Intersect"),
    EXCLUDE("Exclude")
}

enum class ActiveSheet {
    NONE,
    PROJECTS,
    EXPORT,
    SVG_PATH_DATA,
    QUOTES,
    SAVE_PROJECT_DIALOG,
    ONLINE_IMAGE,
    FONT_PICKER,
    ABOUT
}

data class SmartGuideLine(
    val vertical: Boolean,
    val position: Float,
    val start: Float,
    val end: Float
)

data class InstalledFont(
    val id: String,
    val displayName: String,
    val category: String = "Basic",
    val boldVariant: Boolean = false,
    val assetFontPath: String? = null,
    val resFontId: Int? = null,
    val isUserFont: Boolean = false,
    val formatLabel: String = "TTF"
)
