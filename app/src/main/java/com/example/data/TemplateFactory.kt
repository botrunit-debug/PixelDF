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
}
