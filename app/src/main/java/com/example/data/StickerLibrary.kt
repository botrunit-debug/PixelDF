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
        },
        VectorStickerPreset("heart_badge", "Heart") { cx, cy, s ->
            VectorElement(
                name = "Heart Sticker",
                type = ShapeType.PATH,
                closed = true,
                nodes = listOf(
                    BezierNode(anchor = Vec2(cx, cy - 55f), handleIn = Vec2(cx - 45f, cy - 140f), handleOut = Vec2(cx + 45f, cy - 140f)),
                    BezierNode(anchor = Vec2(cx + 135f, cy - 60f), handleIn = Vec2(cx + 125f, cy - 145f), handleOut = Vec2(cx + 145f, cy + 25f)),
                    BezierNode(anchor = Vec2(cx, cy + 145f), handleIn = Vec2(cx + 65f, cy + 90f), handleOut = Vec2(cx - 65f, cy + 90f)),
                    BezierNode(anchor = Vec2(cx - 135f, cy - 60f), handleIn = Vec2(cx - 145f, cy + 25f), handleOut = Vec2(cx - 125f, cy - 145f))
                ),
                style = s.copy(fillMode = FillMode.SOLID, fillColor = 0xFFE11D48L)
            )
        },
        VectorStickerPreset("verified_seal", "Seal") { cx, cy, s ->
            VectorElement(
                name = "Verified Seal",
                type = ShapeType.STAR,
                x = cx - 140f,
                y = cy - 140f,
                width = 280f,
                height = 280f,
                polygonSides = 16,
                starInnerRatio = 0.80f,
                style = s.copy(fillMode = FillMode.SOLID, fillColor = 0xFF0EA5E9L)
            )
        },
        VectorStickerPreset("sale_tag", "Tag") { cx, cy, s ->
            VectorElement(
                name = "Price Tag",
                type = ShapeType.PATH,
                closed = true,
                nodes = listOf(
                    BezierNode(anchor = Vec2(cx - 150f, cy - 75f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 65f, cy - 75f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 160f, cy), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 65f, cy + 75f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - 150f, cy + 75f), isSmooth = false)
                ),
                style = s.copy(fillMode = FillMode.SOLID, fillColor = 0xFF10B981L)
            )
        },
        VectorStickerPreset("cloud_talk", "Cloud") { cx, cy, s ->
            VectorElement(
                name = "Thought Cloud",
                type = ShapeType.PATH,
                closed = true,
                nodes = listOf(
                    BezierNode(anchor = Vec2(cx - 120f, cy + 35f), handleIn = Vec2(cx - 170f, cy + 35f), handleOut = Vec2(cx - 170f, cy - 45f)),
                    BezierNode(anchor = Vec2(cx - 45f, cy - 95f), handleIn = Vec2(cx - 115f, cy - 95f), handleOut = Vec2(cx + 25f, cy - 145f)),
                    BezierNode(anchor = Vec2(cx + 95f, cy - 65f), handleIn = Vec2(cx + 55f, cy - 115f), handleOut = Vec2(cx + 165f, cy - 45f)),
                    BezierNode(anchor = Vec2(cx + 110f, cy + 55f), handleIn = Vec2(cx + 165f, cy + 25f), handleOut = Vec2(cx + 35f, cy + 75f)),
                    BezierNode(anchor = Vec2(cx - 35f, cy + 65f), handleIn = Vec2(cx + 25f, cy + 85f), handleOut = Vec2(cx - 95f, cy + 65f))
                ),
                style = s.copy(fillMode = FillMode.SOLID, fillColor = 0xFFF8FAFC, strokeColor = 0xFF334155L, strokeWidth = 5f)
            )
        },
        VectorStickerPreset("diamond_gem", "Gem") { cx, cy, s ->
            VectorElement(
                name = "Diamond Gem",
                type = ShapeType.PATH,
                closed = true,
                nodes = listOf(
                    BezierNode(anchor = Vec2(cx - 95f, cy - 95f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 95f, cy - 95f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 150f, cy - 15f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx, cy + 145f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - 150f, cy - 15f), isSmooth = false)
                ),
                style = s.copy(fillMode = FillMode.LINEAR_GRADIENT, fillColor = 0xFF38BDF8L, gradientEndColor = 0xFF6366F1L)
            )
        },
        VectorStickerPreset("flame_icon", "Flame") { cx, cy, s ->
            VectorElement(
                name = "Flame Vector",
                type = ShapeType.PATH,
                closed = true,
                nodes = listOf(
                    BezierNode(anchor = Vec2(cx, cy - 155f), handleIn = Vec2(cx - 40f, cy - 95f), handleOut = Vec2(cx + 55f, cy - 65f)),
                    BezierNode(anchor = Vec2(cx + 105f, cy + 35f), handleIn = Vec2(cx + 125f, cy - 35f), handleOut = Vec2(cx + 95f, cy + 125f)),
                    BezierNode(anchor = Vec2(cx, cy + 150f), handleIn = Vec2(cx + 55f, cy + 150f), handleOut = Vec2(cx - 55f, cy + 150f)),
                    BezierNode(anchor = Vec2(cx - 105f, cy + 35f), handleIn = Vec2(cx - 95f, cy + 125f), handleOut = Vec2(cx - 115f, cy - 45f))
                ),
                style = s.copy(fillMode = FillMode.LINEAR_GRADIENT, fillColor = 0xFFFDE047L, gradientEndColor = 0xFFEF4444L, gradientAngle = 90f)
            )
        },
        VectorStickerPreset("award_cup", "Trophy") { cx, cy, s ->
            VectorElement(
                name = "Award Trophy",
                type = ShapeType.PATH,
                closed = true,
                nodes = listOf(
                    BezierNode(anchor = Vec2(cx - 110f, cy - 130f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 110f, cy - 130f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 85f, cy + 10f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 24f, cy + 50f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 24f, cy + 105f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 80f, cy + 105f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx + 80f, cy + 140f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - 80f, cy + 140f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - 80f, cy + 105f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - 24f, cy + 105f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - 24f, cy + 50f), isSmooth = false),
                    BezierNode(anchor = Vec2(cx - 85f, cy + 10f), isSmooth = false)
                ),
                style = s.copy(fillMode = FillMode.SOLID, fillColor = 0xFFFBBF24L)
            )
        },
        VectorStickerPreset("frame_box", "Frame") { cx, cy, s ->
            VectorElement(
                name = "Corner Frame",
                type = ShapeType.RECTANGLE,
                x = cx - 170f,
                y = cy - 170f,
                width = 340f,
                height = 340f,
                style = s.copy(
                    fillMode = FillMode.NONE,
                    strokeColor = 0xFFFFFFFFL,
                    strokeWidth = 14f,
                    cornerRadius = 16f
                )
            )
        }
    )
}
