package com.example.data

import com.example.model.BezierNode
import com.example.model.CanvasEffects
import com.example.model.FillMode
import com.example.model.ShapeType
import com.example.model.Vec2
import com.example.model.VectorDocument
import com.example.model.VectorElement
import com.example.model.VectorStyle
import java.util.UUID

object TemplateFactory {

    fun createBlank(title: String, width: Float, height: Float, bgArgb: Long = 0xFFFFFFFF): VectorDocument {
        return VectorDocument(
            id = UUID.randomUUID().toString(),
            title = title,
            artboardWidth = width,
            artboardHeight = height,
            artboardBackgroundArgb = bgArgb,
            elements = emptyList()
        )
    }

    fun starterDocuments(): List<VectorDocument> = listOf(
        defaultStudioCard(),
        thinMinimal(),
        keepCalmPoster(),
        threeDGoldPreset(),
        memePoster(),
        curvedBadgePreset(),
        reflectionShowcase(),
        shinyPoster(),
        simpleTeal(),
        craftEmblem(),
        neonPoster(),
        minimalLandscape()
    )

    fun defaultStudioCard(): VectorDocument = VectorDocument(
        id = "template_pixeldf_default",
        title = "Default",
        artboardWidth = 1080f,
        artboardHeight = 1080f,
        artboardBackgroundArgb = 0xFF9AA756,
        artboardGradientEndArgb = 0xFF284346,
        artboardRadialBg = true,
        effects = CanvasEffects(vignette = 0.25f),
        elements = listOf(
            VectorElement(
                name = "New Text",
                type = ShapeType.TEXT,
                x = 270f,
                y = 570f,
                text = "New Text",
                fontSize = 112f,
                textBold = false,
                style = VectorStyle(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFFF8FAFC,
                    strokeColor = null,
                    strokeWidth = 0f,
                    dropShadow = true,
                    shadowRadius = 12f
                )
            )
        )
    )

    fun thinMinimal(): VectorDocument = VectorDocument(
        id = "template_thin_minimal",
        title = "THIN",
        artboardWidth = 1080f,
        artboardHeight = 1080f,
        artboardBackgroundArgb = 0xFFFFFFFF,
        elements = listOf(
            VectorElement(
                name = "Thin Headline",
                type = ShapeType.TEXT,
                x = 340f,
                y = 580f,
                text = "THIN",
                fontSize = 156f,
                textBold = false,
                textLetterSpacing = 1.4f,
                style = VectorStyle(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFF1E293B,
                    strokeColor = null,
                    strokeWidth = 0f
                )
            )
        )
    )

    fun keepCalmPoster(): VectorDocument = VectorDocument(
        id = "template_keep_calm",
        title = "Keep Calm",
        artboardWidth = 1080f,
        artboardHeight = 1080f,
        artboardBackgroundArgb = 0xFFB91C1C,
        artboardGradientEndArgb = 0xFF7F1D1D,
        artboardRadialBg = true,
        elements = listOf(
            VectorElement(
                name = "Crown Crest",
                type = ShapeType.STAR,
                x = 460f,
                y = 190f,
                width = 160f,
                height = 160f,
                polygonSides = 6,
                starInnerRatio = 0.52f,
                style = VectorStyle(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFFFFFFFF,
                    strokeColor = null
                )
            ),
            VectorElement(
                name = "Keep Calm Text",
                type = ShapeType.TEXT,
                x = 200f,
                y = 500f,
                text = "KEEP\nCALM\nDESIGN ON",
                fontSize = 108f,
                textBold = true,
                textLineSpacing = 1.15f,
                style = VectorStyle(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFFFFFFFF,
                    strokeColor = null
                )
            )
        )
    )

    fun neonPoster(): VectorDocument = VectorDocument(
        id = "template_neon_poster",
        title = "Neon Quote",
        artboardWidth = 1080f,
        artboardHeight = 1080f,
        artboardBackgroundArgb = 0xFF090D16,
        artboardGradientEndArgb = 0xFF1E1B4B,
        elements = listOf(
            VectorElement(
                name = "Glow Halo",
                type = ShapeType.ELLIPSE,
                x = 190f,
                y = 190f,
                width = 700f,
                height = 700f,
                style = VectorStyle(
                    fillMode = FillMode.RADIAL_GRADIENT,
                    fillColor = 0xFF7209B7,
                    gradientEndColor = 0x00090D16,
                    strokeColor = null,
                    opacity = 0.55f
                )
            ),
            VectorElement(
                name = "Center Frame",
                type = ShapeType.RECTANGLE,
                x = 140f,
                y = 240f,
                width = 800f,
                height = 600f,
                style = VectorStyle(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFF111827,
                    strokeColor = 0xFF4CC9F0,
                    strokeWidth = 8f,
                    cornerRadius = 64f,
                    dropShadow = true,
                    shadowRadius = 28f
                )
            ),
            VectorElement(
                name = "Headline",
                type = ShapeType.TEXT,
                x = 240f,
                y = 510f,
                text = "CREATE",
                fontSize = 132f,
                textBold = true,
                textLetterSpacing = 1.6f,
                textDepth3D = 8f,
                textDepth3DColor = 0xFF1E1B4B,
                style = VectorStyle(
                    fillMode = FillMode.LINEAR_GRADIENT,
                    fillColor = 0xFF4CC9F0,
                    gradientEndColor = 0xFFF72585,
                    strokeColor = 0xFFFFFFFF,
                    strokeWidth = 3f,
                    dropShadow = true
                )
            ),
            VectorElement(
                name = "Tag Pill",
                type = ShapeType.TEXT,
                x = 310f,
                y = 650f,
                text = "PIXELDF STUDIO",
                fontSize = 44f,
                textBold = true,
                textLetterSpacing = 2.0f,
                textBgColor = 0xFFF72585,
                style = VectorStyle(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFFFFFFFF,
                    strokeColor = null
                )
            )
        )
    )

    fun craftEmblem(): VectorDocument = VectorDocument(
        id = "template_craft_emblem",
        title = "Craft Emblem",
        artboardWidth = 1080f,
        artboardHeight = 1080f,
        artboardBackgroundArgb = 0xFF0F172A,
        elements = listOf(
            VectorElement(
                name = "Outer Badge",
                type = ShapeType.RECTANGLE,
                x = 180f,
                y = 180f,
                width = 720f,
                height = 720f,
                style = VectorStyle(
                    fillMode = FillMode.LINEAR_GRADIENT,
                    fillColor = 0xFF1E293B,
                    gradientEndColor = 0xFF0B1324,
                    gradientAngle = 135f,
                    strokeColor = 0xFF334155,
                    strokeWidth = 6f,
                    cornerRadius = 160f,
                    dropShadow = true
                )
            ),
            VectorElement(
                name = "Orbit Ring",
                type = ShapeType.ELLIPSE,
                x = 270f,
                y = 270f,
                width = 540f,
                height = 540f,
                style = VectorStyle(
                    fillMode = FillMode.NONE,
                    strokeColor = 0xFF4CC9F0,
                    strokeWidth = 10f
                )
            ),
            VectorElement(
                name = "Bezier Ribbon",
                type = ShapeType.PATH,
                closed = false,
                nodes = listOf(
                    BezierNode(anchor = Vec2(280f, 650f), handleOut = Vec2(360f, 400f)),
                    BezierNode(anchor = Vec2(540f, 520f), handleIn = Vec2(450f, 630f), handleOut = Vec2(640f, 410f)),
                    BezierNode(anchor = Vec2(800f, 380f), handleIn = Vec2(720f, 560f))
                ),
                style = VectorStyle(
                    fillMode = FillMode.NONE,
                    strokeColor = 0xFFFF6B6B,
                    strokeWidth = 22f,
                    strokeCapRound = true
                )
            ),
            VectorElement(
                name = "North Star",
                type = ShapeType.STAR,
                x = 460f,
                y = 290f,
                width = 160f,
                height = 160f,
                polygonSides = 4,
                starInnerRatio = 0.34f,
                style = VectorStyle(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFFFFD166,
                    strokeColor = null,
                    strokeWidth = 0f
                )
            ),
            VectorElement(
                name = "Title Wordmark",
                type = ShapeType.TEXT,
                x = 340f,
                y = 815f,
                text = "PIXELDF",
                fontSize = 68f,
                textBold = true,
                style = VectorStyle(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFFF1F5F9,
                    strokeColor = null
                )
            )
        )
    )

    fun minimalLandscape(): VectorDocument = VectorDocument(
        id = "template_sunset_peaks",
        title = "Sunset",
        artboardWidth = 1080f,
        artboardHeight = 1080f,
        artboardBackgroundArgb = 0xFFFDF6EC,
        elements = listOf(
            VectorElement(
                name = "Sky Frame",
                type = ShapeType.RECTANGLE,
                x = 110f,
                y = 110f,
                width = 860f,
                height = 860f,
                style = VectorStyle(
                    fillMode = FillMode.LINEAR_GRADIENT,
                    fillColor = 0xFFFFB703,
                    gradientEndColor = 0xFFFB8500,
                    gradientAngle = 90f,
                    strokeColor = null,
                    cornerRadius = 110f
                )
            ),
            VectorElement(
                name = "Sun Disc",
                type = ShapeType.ELLIPSE,
                x = 360f,
                y = 220f,
                width = 360f,
                height = 360f,
                style = VectorStyle(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFFFFF3B0,
                    strokeColor = null
                )
            ),
            VectorElement(
                name = "Back Ridge",
                type = ShapeType.PATH,
                closed = true,
                nodes = listOf(
                    BezierNode(anchor = Vec2(110f, 700f), isSmooth = false),
                    BezierNode(anchor = Vec2(360f, 450f), handleIn = Vec2(250f, 540f), handleOut = Vec2(460f, 410f)),
                    BezierNode(anchor = Vec2(700f, 560f), handleIn = Vec2(580f, 510f), handleOut = Vec2(810f, 480f)),
                    BezierNode(anchor = Vec2(970f, 640f), isSmooth = false),
                    BezierNode(anchor = Vec2(970f, 970f), isSmooth = false),
                    BezierNode(anchor = Vec2(110f, 970f), isSmooth = false)
                ),
                style = VectorStyle(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFF8E4162,
                    strokeColor = null
                )
            ),
            VectorElement(
                name = "Front Peak",
                type = ShapeType.PATH,
                closed = true,
                nodes = listOf(
                    BezierNode(anchor = Vec2(110f, 820f), isSmooth = false),
                    BezierNode(anchor = Vec2(590f, 500f), isSmooth = false),
                    BezierNode(anchor = Vec2(970f, 800f), isSmooth = false),
                    BezierNode(anchor = Vec2(970f, 970f), isSmooth = false),
                    BezierNode(anchor = Vec2(110f, 970f), isSmooth = false)
                ),
                style = VectorStyle(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFF2B2D42,
                    strokeColor = null
                )
            )
        )
    )

    fun threeDGoldPreset(): VectorDocument = VectorDocument(
        id = "template_3d_gold",
        title = "3D Text",
        artboardWidth = 1080f,
        artboardHeight = 1080f,
        artboardBackgroundArgb = 0xFF263238,
        artboardGradientEndArgb = 0xFF0F172A,
        artboardRadialBg = true,
        effects = CanvasEffects(vignette = 0.35f),
        elements = listOf(
            VectorElement(
                name = "3D Text",
                type = ShapeType.TEXT,
                x = 205f,
                y = 565f,
                text = "3D TEXT",
                fontSize = 148f,
                textBold = true,
                customFontPath = "anton",
                customFontName = "Anton-Regular",
                textDepth3D = 16f,
                textDepth3DColor = 0xFF5C3A06,
                style = VectorStyle(
                    fillMode = FillMode.LINEAR_GRADIENT,
                    fillColor = 0xFFFFE082,
                    gradientEndColor = 0xFFD97706,
                    gradientAngle = 90f,
                    strokeColor = 0xFFFFF8E1,
                    strokeWidth = 3f,
                    embossEnabled = true,
                    embossIntensity = 0.85f,
                    shadow3dEnabled = true,
                    shadow3dOffsetY = 34f,
                    dropShadow = true,
                    shadowRadius = 20f
                )
            )
        )
    )

    fun memePoster(): VectorDocument = VectorDocument(
        id = "template_meme_classic",
        title = "Meme",
        artboardWidth = 1080f,
        artboardHeight = 1080f,
        artboardBackgroundArgb = 0xFF334155,
        artboardGradientEndArgb = 0xFF1E293B,
        elements = listOf(
            VectorElement(
                name = "Top Meme Text",
                type = ShapeType.TEXT,
                x = 185f,
                y = 200f,
                text = "TOP TEXT",
                fontSize = 128f,
                textBold = true,
                customFontPath = "anton",
                customFontName = "Anton-Regular",
                style = VectorStyle(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFFFFFFFF,
                    strokeColor = 0xFF000000,
                    strokeWidth = 10f
                )
            ),
            VectorElement(
                name = "Bottom Meme Text",
                type = ShapeType.TEXT,
                x = 125f,
                y = 920f,
                text = "BOTTOM TEXT",
                fontSize = 128f,
                textBold = true,
                customFontPath = "anton",
                customFontName = "Anton-Regular",
                style = VectorStyle(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFFFFFFFF,
                    strokeColor = 0xFF000000,
                    strokeWidth = 10f
                )
            )
        )
    )

    fun curvedBadgePreset(): VectorDocument = VectorDocument(
        id = "template_curved_badge",
        title = "Curved",
        artboardWidth = 1080f,
        artboardHeight = 1080f,
        artboardBackgroundArgb = 0xFF1E1B4B,
        artboardGradientEndArgb = 0xFF312E81,
        artboardRadialBg = true,
        elements = listOf(
            VectorElement(
                name = "Badge Ring",
                type = ShapeType.ELLIPSE,
                x = 220f,
                y = 220f,
                width = 640f,
                height = 640f,
                style = VectorStyle(
                    fillMode = FillMode.NONE,
                    strokeColor = 0xFF38BDF8,
                    strokeWidth = 12f
                )
            ),
            VectorElement(
                name = "Curved Headline",
                type = ShapeType.TEXT,
                x = 230f,
                y = 430f,
                text = "PIXELDF STUDIO",
                fontSize = 78f,
                textBold = true,
                textCurveAmount = 68f,
                customFontPath = "righteous",
                customFontName = "Righteous-Regular",
                style = VectorStyle(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFFF8FAFC,
                    strokeColor = null,
                    dropShadow = true
                )
            )
        )
    )

    fun reflectionShowcase(): VectorDocument = VectorDocument(
        id = "template_reflection",
        title = "Reflection",
        artboardWidth = 1080f,
        artboardHeight = 1080f,
        artboardBackgroundArgb = 0xFF0F172A,
        artboardGradientEndArgb = 0xFF1E293B,
        elements = listOf(
            VectorElement(
                name = "Gloss Reflection",
                type = ShapeType.TEXT,
                x = 220f,
                y = 510f,
                text = "REFLECT",
                fontSize = 132f,
                textBold = true,
                customFontPath = "montserrat",
                customFontName = "Montserrat-Regular",
                style = VectorStyle(
                    fillMode = FillMode.LINEAR_GRADIENT,
                    fillColor = 0xFF38BDF8,
                    gradientEndColor = 0xFFA855F7,
                    gradientAngle = 45f,
                    strokeColor = null,
                    reflectionEnabled = true,
                    reflectionOpacity = 0.45f,
                    reflectionGap = 14f
                )
            )
        )
    )

    fun shinyPoster(): VectorDocument = VectorDocument(
        id = "template_shiny_metallic",
        title = "Shiny",
        artboardWidth = 1080f,
        artboardHeight = 1080f,
        artboardBackgroundArgb = 0xFF18181B,
        artboardGradientEndArgb = 0xFF27272A,
        artboardRadialBg = true,
        elements = listOf(
            VectorElement(
                name = "Metallic Shine",
                type = ShapeType.TEXT,
                x = 260f,
                y = 560f,
                text = "SHINY",
                fontSize = 152f,
                textBold = true,
                customFontPath = "cinzel",
                customFontName = "Cinzel-Regular",
                style = VectorStyle(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFFE2E8F0,
                    strokeColor = 0xFF64748B,
                    strokeWidth = 3f,
                    embossEnabled = true,
                    embossIntensity = 0.9f,
                    textureId = "preset:brushed_metal",
                    dropShadow = true,
                    shadowRadius = 22f
                )
            )
        )
    )

    fun simpleTeal(): VectorDocument = VectorDocument(
        id = "template_simple_teal",
        title = "Simple",
        artboardWidth = 1080f,
        artboardHeight = 1080f,
        artboardBackgroundArgb = 0xFF0D9488,
        artboardGradientEndArgb = 0xFF115E59,
        artboardRadialBg = true,
        elements = listOf(
            VectorElement(
                name = "Simple Subtitle",
                type = ShapeType.TEXT,
                x = 300f,
                y = 560f,
                text = "SIMPLE",
                fontSize = 136f,
                textBold = false,
                textLetterSpacing = 1.8f,
                customFontPath = "poppins",
                customFontName = "Poppins-Regular",
                style = VectorStyle(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFFFFFFFF,
                    strokeColor = null,
                    dropShadow = true,
                    shadowRadius = 10f
                )
            )
        )
    )
}
