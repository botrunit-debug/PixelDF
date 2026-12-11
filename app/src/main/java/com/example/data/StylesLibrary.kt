package com.example.data

import com.example.model.ArrowCapStyle
import com.example.model.BezierNode
import com.example.model.FillMode
import com.example.model.ShapeType
import com.example.model.StrokeDashType
import com.example.model.TextAlignment
import com.example.model.Vec2
import com.example.model.VectorElement
import com.example.model.VectorStyle

data class TextStylePreset(
    val id: String,
    val label: String,
    val previewBgArgb: Long,
    val applyTo: (VectorElement) -> VectorElement
)

data class TexturePreset(
    val id: String,
    val label: String,
    val primaryColor: Long,
    val secondaryColor: Long
)

data class StudioBackgroundPreset(
    val id: String,
    val label: String,
    val startArgb: Long,
    val endArgb: Long?,
    val radial: Boolean
)

data class ShapeLibraryItem(
    val id: String,
    val label: String,
    val createElement: (cx: Float, cy: Float, baseStyle: VectorStyle) -> VectorElement
)

object StylesLibrary {

    val textStyles: List<TextStylePreset> = listOf(
        TextStylePreset("clean_white", "Clean White", 0xFF334155L) { el ->
            el.copy(
                textBold = false,
                textItalic = false,
                textDepth3D = 0f,
                textBgColor = null,
                style = el.style.copy(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFFFFFFFFL,
                    strokeColor = null,
                    strokeWidth = 0f,
                    dropShadow = true,
                    shadowRadius = 10f,
                    embossEnabled = false,
                    textureId = null
                )
            )
        },
        TextStylePreset("neon_cyber", "Neon Cyber", 0xFF090D16L) { el ->
            el.copy(
                textBold = true,
                textDepth3D = 6f,
                textDepth3DColor = 0xFF1E1B4BL,
                textBgColor = null,
                style = el.style.copy(
                    fillMode = FillMode.LINEAR_GRADIENT,
                    fillColor = 0xFF4CC9F0L,
                    gradientEndColor = 0xFFF72585L,
                    gradientAngle = 35f,
                    strokeColor = 0xFFFFFFFFL,
                    strokeWidth = 3f,
                    dropShadow = true,
                    shadowRadius = 22f,
                    shadowColor = 0xCC4CC9F0L,
                    textureId = null
                )
            )
        },
        TextStylePreset("gold_3d", "Gold 3D", 0xFF1F160AL) { el ->
            el.copy(
                textBold = true,
                textDepth3D = 12f,
                textDepth3DColor = 0xFF5C3A06L,
                textBgColor = null,
                style = el.style.copy(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFFFFD166L,
                    strokeColor = 0xFFFFF3B0L,
                    strokeWidth = 2f,
                    dropShadow = true,
                    shadowRadius = 18f,
                    embossEnabled = true,
                    embossIntensity = 0.85f,
                    textureId = "preset:gold_foil"
                )
            )
        },
        TextStylePreset("crimson_pop", "Bold Pop", 0xFFFFFFFFL) { el ->
            el.copy(
                textBold = true,
                textDepth3D = 10f,
                textDepth3DColor = 0xFF0F172AL,
                textBgColor = null,
                style = el.style.copy(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFFEF4444L,
                    strokeColor = 0xFFFFFFFFL,
                    strokeWidth = 6f,
                    dropShadow = true,
                    shadowRadius = 14f,
                    textureId = null
                )
            )
        },
        TextStylePreset("badge_pill", "Label Pill", 0xFFF1F5F9L) { el ->
            el.copy(
                textBold = true,
                textDepth3D = 0f,
                textBgColor = 0xFF2563EBL,
                textBgPaddingH = 34f,
                textBgPaddingV = 18f,
                textBgCornerRadius = 32f,
                textAlign = TextAlignment.CENTER,
                style = el.style.copy(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFFFFFFFFL,
                    strokeColor = null,
                    strokeWidth = 0f,
                    dropShadow = false,
                    textureId = null
                )
            )
        },
        TextStylePreset("steel_emboss", "Steel Emboss", 0xFF1E293BL) { el ->
            el.copy(
                textBold = true,
                textDepth3D = 5f,
                textDepth3DColor = 0xFF0F172AL,
                style = el.style.copy(
                    fillMode = FillMode.LINEAR_GRADIENT,
                    fillColor = 0xFFE2E8F0L,
                    gradientEndColor = 0xFF94A3B8L,
                    gradientAngle = 90f,
                    strokeColor = 0xFF334155L,
                    strokeWidth = 2f,
                    embossEnabled = true,
                    embossIntensity = 0.9f,
                    innerShadow = true,
                    textureId = "preset:brushed_metal"
                )
            )
        },
        TextStylePreset("sunset_grad", "Sunset Grad", 0xFF2B2D42L) { el ->
            el.copy(
                textBold = true,
                textDepth3D = 0f,
                style = el.style.copy(
                    fillMode = FillMode.LINEAR_GRADIENT,
                    fillColor = 0xFFFFB703L,
                    gradientEndColor = 0xFFF72585L,
                    gradientAngle = 45f,
                    strokeColor = null,
                    dropShadow = true,
                    shadowRadius = 16f,
                    reflectionEnabled = true,
                    textureId = null
                )
            )
        },
        TextStylePreset("outline_pro", "Hollow Pro", 0xFF0F172AL) { el ->
            el.copy(
                textBold = true,
                textDepth3D = 0f,
                style = el.style.copy(
                    fillMode = FillMode.NONE,
                    strokeColor = 0xFF06D6A0L,
                    strokeWidth = 5f,
                    dropShadow = false,
                    textureId = null
                )
            )
        },
        TextStylePreset("meme_bold", "Meme Bold", 0xFF334155L) { el ->
            el.copy(
                textBold = true,
                textDepth3D = 0f,
                textBgColor = null,
                style = el.style.copy(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFFFFFFFFL,
                    strokeColor = 0xFF000000L,
                    strokeWidth = 8f,
                    dropShadow = true,
                    shadowRadius = 8f,
                    textureId = null
                )
            )
        },
        TextStylePreset("crimson_3d", "3D Crimson", 0xFF18181BL) { el ->
            el.copy(
                textBold = true,
                textDepth3D = 14f,
                textDepth3DColor = 0xFF7F1D1DL,
                style = el.style.copy(
                    fillMode = FillMode.LINEAR_GRADIENT,
                    fillColor = 0xFFFCA5A5L,
                    gradientEndColor = 0xFFDC2626L,
                    gradientAngle = 90f,
                    strokeColor = 0xFFFFFFFFL,
                    strokeWidth = 3f,
                    shadow3dEnabled = true,
                    shadow3dOffsetY = 28f,
                    textureId = null
                )
            )
        },
        TextStylePreset("retro_cream", "Retro Cream", 0xFF2B2D42L) { el ->
            el.copy(
                textBold = true,
                textItalic = true,
                textDepth3D = 8f,
                textDepth3DColor = 0xFF8D99AEL,
                style = el.style.copy(
                    fillMode = FillMode.SOLID,
                    fillColor = 0xFFFDF0D5L,
                    strokeColor = 0xFFD90429L,
                    strokeWidth = 4f,
                    dropShadow = true,
                    shadowRadius = 12f,
                    textureId = null
                )
            )
        },
        TextStylePreset("glass_cyan", "Glass Cyan", 0xFF0B1324L) { el ->
            el.copy(
                textBold = true,
                textDepth3D = 0f,
                style = el.style.copy(
                    fillMode = FillMode.LINEAR_GRADIENT,
                    fillColor = 0xFFE0F2FEL,
                    gradientEndColor = 0xFF38BDF8L,
                    gradientAngle = 120f,
                    strokeColor = 0xFFFFFFFFL,
                    strokeWidth = 2.5f,
                    innerShadow = true,
                    dropShadow = true,
                    shadowRadius = 18f,
                    reflectionEnabled = true,
                    textureId = null
                )
            )
        }
    )

    val texturePresets: List<TexturePreset> = listOf(
        TexturePreset("preset:gold_foil", "Gold Foil", 0xFFFFD166L, 0xFFB45309L),
        TexturePreset("preset:brushed_metal", "Brushed Metal", 0xFFCBD5E1L, 0xFF475569L),
        TexturePreset("preset:carbon", "Carbon Fiber", 0xFF1E293BL, 0xFF090D16L),
        TexturePreset("preset:marble", "Marble Vein", 0xFFF8FAFC, 0xFF94A3B8L),
        TexturePreset("preset:wood", "Warm Wood", 0xFFB45309L, 0xFF78350FL),
        TexturePreset("preset:neon_mesh", "Neon Mesh", 0xFF7209B7L, 0xFF4CC9F0L)
    )

    val backgroundPresets: List<StudioBackgroundPreset> = listOf(
        StudioBackgroundPreset("pure_white", "Pure White", 0xFFFFFFFFL, null, false),
        StudioBackgroundPreset("studio_olive", "Studio Olive", 0xFF9AA756L, 0xFF284346L, true),
        StudioBackgroundPreset("midnight", "Midnight", 0xFF0F172AL, 0xFF1E1B4BL, false),
        StudioBackgroundPreset("sunset_amber", "Sunset Glow", 0xFFFFB703L, 0xFFF72585L, false),
        StudioBackgroundPreset("ocean_deep", "Ocean Teal", 0xFF06D6A0L, 0xFF1D3557L, true),
        StudioBackgroundPreset("parchment", "Warm Paper", 0xFFFDF6ECL, 0xFFF5E6CAL, true),
        StudioBackgroundPreset("royal_purple", "Royal Velvet", 0xFF7209B7L, 0xFF1E1B4BL, true),
        StudioBackgroundPreset("obsidian", "Obsidian", 0xFF090D16L, null, false),
        StudioBackgroundPreset("carbon_dark", "Carbon Dark", 0xFF263238L, 0xFF10171AL, true),
        StudioBackgroundPreset("bokeh_amber", "Bokeh Gold", 0xFFF59E0BL, 0xFF78350FL, true),
        StudioBackgroundPreset("emerald_mist", "Emerald Mist", 0xFF10B981L, 0xFF064E3BL, true),
        StudioBackgroundPreset("crimson_night", "Crimson Night", 0xFFE11D48L, 0xFF4C0519L, true),
        StudioBackgroundPreset("cool_slate", "Cool Slate", 0xFF64748BL, 0xFF1E293BL, false),
        StudioBackgroundPreset("soft_sky", "Soft Sky", 0xFFBAE6FDL, 0xFF0284C7L, true)
    )

    val shapeCatalog: List<ShapeLibraryItem> = listOf(
        ShapeLibraryItem("rect", "Square") { cx, cy, s ->
            VectorElement(name = "Rectangle", type = ShapeType.RECTANGLE, x = cx - 140f, y = cy - 140f, width = 280f, height = 280f, style = s.copy(cornerRadius = 0f))
        },
        ShapeLibraryItem("rounded", "Rounded") { cx, cy, s ->
            VectorElement(name = "Rounded Card", type = ShapeType.RECTANGLE, x = cx - 160f, y = cy - 110f, width = 320f, height = 220f, style = s.copy(cornerRadius = 40f))
        },
        ShapeLibraryItem("pill", "Pill") { cx, cy, s ->
            VectorElement(name = "Pill", type = ShapeType.RECTANGLE, x = cx - 180f, y = cy - 70f, width = 360f, height = 140f, style = s.copy(cornerRadius = 70f))
        },
        ShapeLibraryItem("circle", "Circle") { cx, cy, s ->
            VectorElement(name = "Circle", type = ShapeType.ELLIPSE, x = cx - 140f, y = cy - 140f, width = 280f, height = 280f, style = s)
        },
        ShapeLibraryItem("triangle", "Triangle") { cx, cy, s ->
            VectorElement(name = "Triangle", type = ShapeType.POLYGON, x = cx - 140f, y = cy - 140f, width = 280f, height = 280f, polygonSides = 3, style = s)
        },
        ShapeLibraryItem("diamond", "Diamond") { cx, cy, s ->
            VectorElement(name = "Diamond", type = ShapeType.POLYGON, x = cx - 140f, y = cy - 160f, width = 280f, height = 320f, polygonSides = 4, style = s)
        },
        ShapeLibraryItem("pentagon", "Pentagon") { cx, cy, s ->
            VectorElement(name = "Pentagon", type = ShapeType.POLYGON, x = cx - 140f, y = cy - 140f, width = 280f, height = 280f, polygonSides = 5, style = s)
        },
        ShapeLibraryItem("hexagon", "Hexagon") { cx, cy, s ->
            VectorElement(name = "Hexagon", type = ShapeType.POLYGON, x = cx - 140f, y = cy - 140f, width = 280f, height = 280f, polygonSides = 6, style = s)
        },
        ShapeLibraryItem("star5", "Star") { cx, cy, s ->
            VectorElement(name = "5-Point Star", type = ShapeType.STAR, x = cx - 150f, y = cy - 150f, width = 300f, height = 300f, polygonSides = 5, starInnerRatio = 0.45f, style = s)
        },
        ShapeLibraryItem("burst", "Burst") { cx, cy, s ->
            VectorElement(name = "Sunburst", type = ShapeType.STAR, x = cx - 150f, y = cy - 150f, width = 300f, height = 300f, polygonSides = 12, starInnerRatio = 0.72f, style = s)
        },
        ShapeLibraryItem("heart", "Heart") { cx, cy, s ->
            VectorElement(
                name = "Heart",
                type = ShapeType.PATH,
                closed = true,
                nodes = listOf(
                    BezierNode(anchor = Vec2(cx, cy - 55f), handleIn = Vec2(cx - 45f, cy - 140f), handleOut = Vec2(cx + 45f, cy - 140f)),
                    BezierNode(anchor = Vec2(cx + 135f, cy - 60f), handleIn = Vec2(cx + 125f, cy - 145f), handleOut = Vec2(cx + 145f, cy + 25f)),
                    BezierNode(anchor = Vec2(cx, cy + 145f), handleIn = Vec2(cx + 65f, cy + 90f), handleOut = Vec2(cx - 65f, cy + 90f)),
                    BezierNode(anchor = Vec2(cx - 135f, cy - 60f), handleIn = Vec2(cx - 145f, cy + 25f), handleOut = Vec2(cx - 125f, cy - 145f))
                ),
                style = s
            )
        },
        ShapeLibraryItem("cross", "Plus") { cx, cy, s ->
            val t = 46f
            val r = 135f
            VectorElement(
                name = "Plus Cross",
                type = ShapeType.PATH,
                closed = true,
                nodes = listOf(
                    BezierNode(anchor = Vec2(cx - t, cy - r), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + t, cy - r), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + t, cy - t), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + r, cy - t), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + r, cy + t), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + t, cy + t), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + t, cy + r), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - t, cy + r), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - t, cy + t), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - r, cy + t), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - r, cy - t), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - t, cy - t), isSmooth = false)
                ),
                style = s
            )
        },
        ShapeLibraryItem("ring", "Ring") { cx, cy, s ->
            VectorElement(
                name = "Ring",
                type = ShapeType.ELLIPSE,
                x = cx - 135f,
                y = cy - 135f,
                width = 270f,
                height = 270f,
                style = s.copy(
                    fillMode = FillMode.NONE,
                    strokeColor = s.fillColor,
                    strokeWidth = 26f,
                    strokeDash = StrokeDashType.SOLID
                )
            )
        },
        ShapeLibraryItem("arrow", "Arrow") { cx, cy, s ->
            VectorElement(
                name = "Arrow",
                type = ShapeType.ARROW,
                x = cx - 170f,
                y = cy,
                width = 340f,
                height = 0f,
                arrowBeginStyle = ArrowCapStyle.NONE,
                arrowEndStyle = ArrowCapStyle.TRIANGLE,
                arrowHeadSize = 44f,
                style = s.copy(
                    fillMode = FillMode.SOLID,
                    fillColor = s.fillColor,
                    strokeColor = s.strokeColor ?: s.fillColor,
                    strokeWidth = 14f
                )
            )
        }
    )
}
