package com.example.data

import com.example.model.BezierNode
import com.example.model.FillMode
import com.example.model.ShapeType
import com.example.model.Vec2
import com.example.model.VectorElement
import com.example.model.VectorStyle

data class VectorStickerPreset(
    val id: String,
    val label: String,
    val createElement: (centerX: Float, centerY: Float, style: VectorStyle) -> VectorElement
)

object StickerLibrary {

    val presets: List<VectorStickerPreset> = listOf(
        VectorStickerPreset("badge_pill", "Badge Pill") { cx, cy, s ->
            VectorElement(
                name = "Badge Pill",
                type = ShapeType.RECTANGLE,
                x = cx - 170f,
                y = cy - 60f,
                width = 340f,
                height = 120f,
                style = s.copy(cornerRadius = 60f)
            )
        },
        VectorStickerPreset("shield", "Shield") { cx, cy, s ->
            VectorElement(
                name = "Shield Crest",
                type = ShapeType.PATH,
                closed = true,
                nodes = listOf(
                    BezierNode(anchor = Vec2(cx, cy - 150f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 130f, cy - 110f), isSmooth = false),
                    BezierNode(
                        anchor = Vec2(cx + 115f, cy + 40f),
                        handleIn = Vec2(cx + 125f, cy - 30f),
                        handleOut = Vec2(cx + 95f, cy + 100f)
                    ),
                    BezierNode(anchor = Vec2(cx, cy + 165f), isSmooth = false),
                    BezierNode(
                        anchor = Vec2(cx - 115f, cy + 40f),
                        handleIn = Vec2(cx - 95f, cy + 100f),
                        handleOut = Vec2(cx - 125f, cy - 30f)
                    ),
                    BezierNode(anchor = Vec2(cx - 130f, cy - 110f), isSmooth = false)
                ),
                style = s
            )
        },
        VectorStickerPreset("burst", "Sunburst") { cx, cy, s ->
            VectorElement(
                name = "Sunburst Sticker",
                type = ShapeType.STAR,
                x = cx - 140f,
                y = cy - 140f,
                width = 280f,
                height = 280f,
                polygonSides = 12,
                starInnerRatio = 0.72f,
                style = s
            )
        },
        VectorStickerPreset("speech", "Speech Bubble") { cx, cy, s ->
            VectorElement(
                name = "Speech Bubble",
                type = ShapeType.PATH,
                closed = true,
                nodes = listOf(
                    BezierNode(anchor = Vec2(cx - 150f, cy - 100f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 150f, cy - 100f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 150f, cy + 60f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - 20f, cy + 60f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - 110f, cy + 130f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - 80f, cy + 60f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - 150f, cy + 60f), isSmooth = false)
                ),
                style = s
            )
        },
        VectorStickerPreset("arrow_right", "Arrow") { cx, cy, s ->
            VectorElement(
                name = "Bold Arrow",
                type = ShapeType.PATH,
                closed = true,
                nodes = listOf(
                    BezierNode(anchor = Vec2(cx - 150f, cy - 45f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 20f, cy - 45f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 20f, cy - 110f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 160f, cy), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 20f, cy + 110f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 20f, cy + 45f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - 150f, cy + 45f), isSmooth = false)
                ),
                style = s
            )
        },
        VectorStickerPreset("bolt", "Lightning") { cx, cy, s ->
            VectorElement(
                name = "Lightning Bolt",
                type = ShapeType.PATH,
                closed = true,
                nodes = listOf(
                    BezierNode(anchor = Vec2(cx + 20f, cy - 155f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - 95f, cy + 15f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - 10f, cy + 15f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - 45f, cy + 155f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 95f, cy - 20f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 5f, cy - 20f), isSmooth = false)
                ),
                style = s.copy(fillMode = FillMode.SOLID, fillColor = 0xFFFFD166)
            )
        },
        VectorStickerPreset("crown", "Crown") { cx, cy, s ->
            VectorElement(
                name = "Crown Badge",
                type = ShapeType.PATH,
                closed = true,
                nodes = listOf(
                    BezierNode(anchor = Vec2(cx - 140f, cy + 80f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - 150f, cy - 60f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - 65f, cy + 5f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx, cy - 105f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 65f, cy + 5f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 150f, cy - 60f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 140f, cy + 80f), isSmooth = false)
                ),
                style = s.copy(fillMode = FillMode.SOLID, fillColor = 0xFFFFB703)
            )
        },
        VectorStickerPreset("ribbon", "Banner") { cx, cy, s ->
            VectorElement(
                name = "Ribbon Banner",
                type = ShapeType.PATH,
                closed = true,
                nodes = listOf(
                    BezierNode(anchor = Vec2(cx - 170f, cy - 55f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 170f, cy - 55f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 135f, cy), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 170f, cy + 55f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - 170f, cy + 55f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - 135f, cy), isSmooth = false)
                ),
                style = s
            )
        }
    )
}
